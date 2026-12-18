/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.manager;

import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.configuration.CDNPurgeManagerConfiguration;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderImpl;
import com.liferay.cdn.internal.cache.tag.provider.ClassedModelCDNCacheTagProviderRegistry;
import com.liferay.cdn.manager.CDNPurgeManager;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.cdn.provider.CDNPurgeResponse;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.model.DepotEntryGroupRel;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.osgi.service.tracker.collections.map.ServiceReferenceMapper;
import com.liferay.osgi.service.tracker.collections.map.ServiceReferenceMapperFactory;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.concurrent.DCLSingleton;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.lang.CentralizedThreadLocal;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.cache.thread.local.Lifecycle;
import com.liferay.portal.kernel.cache.thread.local.ThreadLocalCacheManager;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.module.configuration.ConfigurationException;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.transaction.TransactionCallbackUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.NamedThreadFactory;

import jakarta.servlet.http.HttpServletResponse;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(service = CDNPurgeManager.class)
public class CDNPurgeManagerImpl implements CDNPurgeManager {

	@Override
	public boolean isEnabled(long companyId) {
		if (_cdnProviderRegistry.fetchCDNProvider(companyId) != null) {
			return true;
		}

		return false;
	}

	@Override
	public void purge(BaseModel<?> baseModel, BaseModel<?> originalBaseModel) {
		_purge(baseModel, null, originalBaseModel);
	}

	@Override
	public void purge(
		BaseModel<?> baseModel, CDNPurgeMode cdnPurgeMode,
		BaseModel<?> originalBaseModel) {

		_purge(baseModel, cdnPurgeMode, originalBaseModel);
	}

	@Override
	public void purge(long companyId) {
		_purge(Collections.emptySet(), companyId, true, 0, false);
	}

	@Override
	public void purgeByCacheTags(Collection<String> cacheTags, long companyId) {
		if (cacheTags.isEmpty()) {
			return;
		}

		_purge(new LinkedHashSet<>(cacheTags), companyId, false, 0, false);
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_serviceTrackerMap =
			(ServiceTrackerMap<String, List<CDNCacheTagsContributor>>)
				(ServiceTrackerMap)ServiceTrackerMapFactory.openMultiValueMap(
					bundleContext, CDNCacheTagsContributor.class, null,
					ServiceReferenceMapperFactory.create(
						bundleContext,
						(CDNCacheTagsContributor<?> cdnCacheTagsContributor,
						 ServiceReferenceMapper.Emitter<String> emitter) -> {

							Class<?> modelClass =
								cdnCacheTagsContributor.getModelClass();

							if (modelClass != null) {
								emitter.emit(modelClass.getName());
							}
						}));
	}

	@Deactivate
	protected void deactivate() {
		_scheduledExecutorServiceDCLSingleton.destroy(
			ScheduledExecutorService::shutdownNow);

		_serviceTrackerMap.close();
	}

	private synchronized void _add(
		Set<String> cacheTags, long coalesceWindow, long companyId,
		boolean fullPurge, long groupId, boolean hardPurge) {

		long changesCount = _changesCounts.merge(companyId, 1L, Long::sum);

		Map<Long, Set<String>> cacheTagsMap = _cacheTagsMaps.get(companyId);

		if (cacheTagsMap == null) {
			cacheTagsMap = new LinkedHashMap<>();

			_cacheTagsMaps.put(companyId, cacheTagsMap);

			_coalesceStartTimes.put(companyId, System.currentTimeMillis());

			_schedule(
				coalesceWindow,
				() -> _flush(coalesceWindow, companyId, changesCount));
		}

		if (hardPurge) {
			cacheTagsMap = _hardPurgeCacheTagsMaps.computeIfAbsent(
				companyId, key -> new LinkedHashMap<>());
		}

		Set<String> pendingCacheTags = cacheTagsMap.computeIfAbsent(
			groupId, key -> new LinkedHashSet<>());

		pendingCacheTags.addAll(cacheTags);

		if (fullPurge) {
			_fullPurgeCompanyIds.add(companyId);
		}
	}

	private void _addDepotCacheTags(
		CDNCacheTagBuilderImpl cdnCacheTagBuilderImpl, long companyId,
		long depotGroupId, int maxCacheTagsPerRequest) {

		DepotEntry depotEntry = _depotEntryLocalService.fetchGroupDepotEntry(
			depotGroupId);

		if (depotEntry == null) {
			cdnCacheTagBuilderImpl.add(Company.class.getName(), companyId);

			return;
		}

		List<DepotEntryGroupRel> depotEntryGroupRels =
			_depotEntryGroupRelLocalService.getDepotEntryGroupRels(depotEntry);

		if (depotEntryGroupRels.size() > maxCacheTagsPerRequest) {
			cdnCacheTagBuilderImpl.add(Company.class.getName(), companyId);

			return;
		}

		for (DepotEntryGroupRel depotEntryGroupRel : depotEntryGroupRels) {
			cdnCacheTagBuilderImpl.add(
				Group.class.getName(), depotEntryGroupRel.getToGroupId());
		}
	}

	private ScheduledExecutorService _createScheduledExecutorService() {
		int purgeThreadPoolSize = 1;

		try {
			CDNPurgeManagerConfiguration cdnPurgeManagerConfiguration =
				_configurationProvider.getSystemConfiguration(
					CDNPurgeManagerConfiguration.class);

			purgeThreadPoolSize = Math.max(
				1, cdnPurgeManagerConfiguration.purgeThreadPoolSize());
		}
		catch (ConfigurationException configurationException) {
			_log.error(configurationException);
		}

		return new ScheduledThreadPoolExecutor(
			purgeThreadPoolSize,
			new NamedThreadFactory(
				CDNPurgeManagerImpl.class.getName(), Thread.NORM_PRIORITY,
				CDNPurgeManagerImpl.class.getClassLoader()));
	}

	private void _flush(
			long coalesceWindow, long companyId, long scheduledChangesCount)
		throws ConfigurationException {

		Map<Long, Set<String>> cacheTagsMap = null;
		boolean fullPurge = false;
		Map<Long, Set<String>> hardPurgeCacheTagsMap = null;

		synchronized (this) {
			long changesCount = _changesCounts.get(companyId);
			long coalesceTime =
				System.currentTimeMillis() - _coalesceStartTimes.get(companyId);

			if ((changesCount != scheduledChangesCount) &&
				(coalesceTime <
					(coalesceWindow * _COALESCE_WINDOWS_COUNT_MAX))) {

				_schedule(
					coalesceWindow,
					() -> _flush(coalesceWindow, companyId, changesCount));

				return;
			}

			cacheTagsMap = _cacheTagsMaps.remove(companyId);
			_changesCounts.remove(companyId);
			_coalesceStartTimes.remove(companyId);
			fullPurge = _fullPurgeCompanyIds.remove(companyId);
			hardPurgeCacheTagsMap = _hardPurgeCacheTagsMaps.remove(companyId);
		}

		CDNProvider cdnProvider = _cdnProviderRegistry.fetchCDNProvider(
			companyId);

		if (cdnProvider == null) {
			return;
		}

		if (fullPurge) {
			_send(
				0, Collections.emptyList(), cdnProvider, companyId, true,
				cdnProvider.getKey(), false);

			return;
		}

		int maxCacheTagsPerRequest = cdnProvider.getMaxCacheTagsPerRequest();

		List<String> hardPurgeCacheTags = _getCacheTags(
			hardPurgeCacheTagsMap, companyId, maxCacheTagsPerRequest);

		_send(
			hardPurgeCacheTags, cdnProvider, companyId, maxCacheTagsPerRequest,
			false);

		List<String> cacheTags = _getCacheTags(
			cacheTagsMap, companyId, maxCacheTagsPerRequest);

		cacheTags.removeAll(new HashSet<>(hardPurgeCacheTags));

		CDNConfiguration cdnConfiguration = _getCDNConfiguration(companyId);

		_send(
			cacheTags, cdnProvider, companyId, maxCacheTagsPerRequest,
			cdnConfiguration.softPurge());
	}

	private CDNConfiguration _getCDNConfiguration(long companyId)
		throws ConfigurationException {

		return _configurationProvider.getCompanyConfiguration(
			CDNConfiguration.class, companyId);
	}

	private List<String> _getCacheTags(
			Map<Long, Set<String>> cacheTagsMap, long companyId,
			int maxCacheTagsPerRequest)
		throws ConfigurationException {

		if (cacheTagsMap == null) {
			return new ArrayList<>();
		}

		Set<String> cacheTags = new LinkedHashSet<>();

		CDNConfiguration cdnConfiguration = _getCDNConfiguration(companyId);

		CDNCacheTagBuilderImpl cdnCacheTagBuilderImpl =
			new CDNCacheTagBuilderImpl(
				_classedModelCDNCacheTagProviderRegistry::
					getClassedModelCDNCacheTagProvider,
				cdnConfiguration.namespace());

		for (Map.Entry<Long, Set<String>> entry : cacheTagsMap.entrySet()) {
			long key = entry.getKey();
			Set<String> value = entry.getValue();

			if ((key == 0) || (value.size() <= maxCacheTagsPerRequest)) {
				cacheTags.addAll(value);

				continue;
			}

			if (_log.isDebugEnabled()) {
				_log.debug(
					StringBundler.concat(
						"Purging group ", key, " instead of ", value.size(),
						" cache tags"));
			}

			Group group = _groupLocalService.fetchGroup(key);

			if ((group != null) && group.isCompany()) {
				cdnCacheTagBuilderImpl.add(Company.class.getName(), companyId);
			}
			else if ((group != null) && group.isDepot()) {
				_addDepotCacheTags(
					cdnCacheTagBuilderImpl, companyId, key,
					maxCacheTagsPerRequest);
			}
			else {
				cdnCacheTagBuilderImpl.add(Group.class.getName(), key);
			}
		}

		cacheTags.addAll(cdnCacheTagBuilderImpl.build());

		return new ArrayList<>(cacheTags);
	}

	private boolean _isStagingGroup(long groupId) {
		if (groupId <= 0) {
			return false;
		}

		Group group = _groupLocalService.fetchGroup(groupId);

		if ((group != null) && group.isStagingGroup()) {
			return true;
		}

		return false;
	}

	private void _purge(
			BaseModel<?> baseModel,
			CDNCacheTagsContributor cdnCacheTagsContributor,
			CDNPurgeMode cdnPurgeModeOverride, BaseModel<?> currentBaseModel,
			BaseModel<?> originalBaseModel)
		throws Exception {

		long companyId = cdnCacheTagsContributor.getCompanyId(currentBaseModel);

		if (_cdnProviderRegistry.fetchCDNProvider(companyId) == null) {
			return;
		}

		long groupId = cdnCacheTagsContributor.getGroupId(currentBaseModel);

		if (_isStagingGroup(groupId)) {
			return;
		}

		CDNPurgeMode cdnPurgeMode = cdnPurgeModeOverride;

		if (cdnPurgeMode == null) {
			cdnPurgeMode = cdnCacheTagsContributor.getCDNPurgeMode(
				baseModel, originalBaseModel);
		}

		if (cdnPurgeMode == CDNPurgeMode.SKIP) {
			return;
		}

		CDNConfiguration cdnConfiguration = _getCDNConfiguration(companyId);

		CDNCacheTagBuilderImpl cdnCacheTagBuilderImpl =
			new CDNCacheTagBuilderImpl(
				_classedModelCDNCacheTagProviderRegistry::
					getClassedModelCDNCacheTagProvider,
				cdnConfiguration.namespace());

		cdnCacheTagsContributor.contribute(
			cdnCacheTagBuilderImpl, baseModel, originalBaseModel);

		Set<String> cacheTags = cdnCacheTagBuilderImpl.build();

		if (cacheTags.isEmpty()) {
			return;
		}

		boolean hardPurge = false;

		if (cdnPurgeMode == CDNPurgeMode.HARD) {
			hardPurge = true;
		}

		_purge(
			cacheTags, cdnConfiguration, companyId, false, groupId, hardPurge);
	}

	private void _purge(
		BaseModel<?> baseModel, CDNPurgeMode cdnPurgeModeOverride,
		BaseModel<?> originalBaseModel) {

		if (cdnPurgeModeOverride == CDNPurgeMode.SKIP) {
			return;
		}

		BaseModel<?> currentBaseModel = baseModel;

		if (currentBaseModel == null) {
			currentBaseModel = originalBaseModel;
		}

		if ((currentBaseModel == null) ||
			!CTCollectionThreadLocal.isProductionMode()) {

			return;
		}

		try {
			Class<?> modelClass = currentBaseModel.getModelClass();

			List<CDNCacheTagsContributor> cdnCacheTagsContributors =
				_serviceTrackerMap.getService(modelClass.getName());

			if (cdnCacheTagsContributors == null) {
				if (_log.isDebugEnabled()) {
					_log.debug(
						StringBundler.concat(
							"Skipping the CDN purge of ",
							currentBaseModel.getModelClassName(), " ",
							currentBaseModel.getPrimaryKeyObj(),
							" because no CDN cache tags contributor is ",
							"registered for its model class"));
				}

				return;
			}

			for (CDNCacheTagsContributor cdnCacheTagsContributor :
					cdnCacheTagsContributors) {

				try {
					_purge(
						baseModel, cdnCacheTagsContributor,
						cdnPurgeModeOverride, currentBaseModel,
						originalBaseModel);
				}
				catch (Exception exception) {
					_log.error(
						StringBundler.concat(
							"Unable to purge the CDN cache tags of ",
							currentBaseModel.getModelClassName(), " ",
							currentBaseModel.getPrimaryKeyObj()),
						exception);
				}
			}
		}
		catch (Exception exception) {
			_log.error(exception);
		}
	}

	private void _purge(
		Set<String> cacheTags, CDNConfiguration cdnConfiguration,
		long companyId, boolean fullPurge, long groupId, boolean hardPurge) {

		TransactionCallbackUtil.registerCommitCallback(
			() -> {
				_add(
					cacheTags, cdnConfiguration.coalesceWindow(), companyId,
					fullPurge, groupId, hardPurge);

				return null;
			});
	}

	private void _purge(
		Set<String> cacheTags, long companyId, boolean fullPurge, long groupId,
		boolean hardPurge) {

		if (_cdnProviderRegistry.fetchCDNProvider(companyId) == null) {
			return;
		}

		try {
			_purge(
				cacheTags, _getCDNConfiguration(companyId), companyId,
				fullPurge, groupId, hardPurge);
		}
		catch (ConfigurationException configurationException) {
			_log.error(configurationException);
		}
	}

	private void _schedule(
		long delay, UnsafeRunnable<Exception> unsafeRunnable) {

		ScheduledExecutorService scheduledExecutorService =
			_scheduledExecutorServiceDCLSingleton.getSingleton(
				this::_createScheduledExecutorService);

		scheduledExecutorService.schedule(
			() -> {
				try {
					unsafeRunnable.run();
				}
				catch (Exception exception) {
					_log.error(exception);
				}
				finally {
					ThreadLocalCacheManager.clearAll(Lifecycle.REQUEST);

					CentralizedThreadLocal.
						clearShortLivedCentralizedThreadLocals();
				}
			},
			delay, TimeUnit.MILLISECONDS);
	}

	private void _send(
			int attempt, List<String> cacheTags, CDNProvider cdnProvider,
			long companyId, boolean fullPurge, String providerKey,
			boolean softPurge)
		throws ConfigurationException {

		CDNProvider currentCDNProvider = cdnProvider;

		if (currentCDNProvider == null) {
			currentCDNProvider = _cdnProviderRegistry.fetchCDNProvider(
				companyId);

			if ((currentCDNProvider == null) ||
				!Objects.equals(currentCDNProvider.getKey(), providerKey)) {

				if (_log.isDebugEnabled()) {
					_log.debug(
						StringBundler.concat(
							"Skipping the CDN purge because the CDN ",
							"configuration changed for company ", companyId));
				}

				return;
			}
		}

		String message = StringBundler.concat(
			"Unable to purge ", fullPurge ? "everything" : cacheTags,
			" from the CDN of company ", companyId);

		Exception exception1 = null;
		long retryAfterMillis = 0;

		try {
			CDNPurgeResponse cdnPurgeResponse = null;

			if (fullPurge) {
				cdnPurgeResponse = currentCDNProvider.purge(companyId);
			}
			else {
				cdnPurgeResponse = currentCDNProvider.purgeByCacheTags(
					cacheTags, companyId, softPurge);
			}

			int statusCode = cdnPurgeResponse.getStatusCode();

			if ((statusCode >= HttpServletResponse.SC_OK) &&
				(statusCode < HttpServletResponse.SC_MULTIPLE_CHOICES)) {

				return;
			}

			message = StringBundler.concat(
				message, " with status ", statusCode);

			if ((statusCode != _STATUS_CODE_TOO_MANY_REQUESTS) &&
				(statusCode < HttpServletResponse.SC_INTERNAL_SERVER_ERROR)) {

				_log.error(message);

				return;
			}

			retryAfterMillis = cdnPurgeResponse.getRetryAfterMillis();
		}
		catch (Exception exception2) {
			exception1 = exception2;
		}

		if (attempt >= _RETRY_COUNT_MAX) {
			if (exception1 != null) {
				_log.error(message, exception1);
			}
			else {
				_log.error(message);
			}

			return;
		}

		long delay = 0;

		if (retryAfterMillis > 0) {
			delay = Math.min(retryAfterMillis, 60000);
		}
		else {
			delay = _RETRY_DELAY_MS << attempt;
		}

		ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();

		delay += threadLocalRandom.nextLong((delay / 2) + 1);

		if (_log.isWarnEnabled()) {
			String retryMessage = StringBundler.concat(
				message, ". Retrying in ", delay, " ms.");

			if (exception1 != null) {
				_log.warn(retryMessage, exception1);
			}
			else {
				_log.warn(retryMessage);
			}
		}

		_schedule(
			delay,
			() -> _send(
				attempt + 1, cacheTags, null, companyId, fullPurge, providerKey,
				softPurge));
	}

	private void _send(
			List<String> cacheTags, CDNProvider cdnProvider, long companyId,
			int maxCacheTagsPerRequest, boolean softPurge)
		throws ConfigurationException {

		for (int i = 0; i < cacheTags.size(); i += maxCacheTagsPerRequest) {
			_send(
				0, ListUtil.subList(cacheTags, i, i + maxCacheTagsPerRequest),
				cdnProvider, companyId, false, cdnProvider.getKey(), softPurge);
		}
	}

	private static final int _COALESCE_WINDOWS_COUNT_MAX = 5;

	private static final int _RETRY_COUNT_MAX = 3;

	private static final long _RETRY_DELAY_MS = 1000;

	private static final int _STATUS_CODE_TOO_MANY_REQUESTS = 429;

	private static final Log _log = LogFactoryUtil.getLog(
		CDNPurgeManagerImpl.class);

	private final Map<Long, Map<Long, Set<String>>> _cacheTagsMaps =
		new HashMap<>();

	@Reference
	private CDNProviderRegistry _cdnProviderRegistry;

	private final Map<Long, Long> _changesCounts = new HashMap<>();

	@Reference
	private ClassedModelCDNCacheTagProviderRegistry
		_classedModelCDNCacheTagProviderRegistry;

	private final Map<Long, Long> _coalesceStartTimes = new HashMap<>();

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Reference
	private DepotEntryLocalService _depotEntryLocalService;

	private final Set<Long> _fullPurgeCompanyIds = new HashSet<>();

	@Reference
	private GroupLocalService _groupLocalService;

	private final Map<Long, Map<Long, Set<String>>> _hardPurgeCacheTagsMaps =
		new HashMap<>();
	private final DCLSingleton<ScheduledExecutorService>
		_scheduledExecutorServiceDCLSingleton = new DCLSingleton<>();
	private ServiceTrackerMap<String, List<CDNCacheTagsContributor>>
		_serviceTrackerMap;

}