/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.internal.executor;

import com.liferay.osgi.service.tracker.collections.EagerServiceTrackerCustomizer;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.db.index.IndexUpdaterUtil;
import com.liferay.portal.events.StartupHelperUtil;
import com.liferay.portal.kernel.cache.CacheRegistryUtil;
import com.liferay.portal.kernel.dao.jdbc.DataAccess;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Release;
import com.liferay.portal.kernel.model.ReleaseConstants;
import com.liferay.portal.kernel.module.util.BundleUtil;
import com.liferay.portal.kernel.service.ReleaseLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeException;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.version.Version;
import com.liferay.portal.tools.DBUpgrader;
import com.liferay.portal.upgrade.PortalUpgradeProcess;
import com.liferay.portal.upgrade.internal.graph.ReleaseGraphManager;
import com.liferay.portal.upgrade.internal.registry.UpgradeInfo;
import com.liferay.portal.upgrade.internal.registry.UpgradeStepRegistry;
import com.liferay.portal.upgrade.internal.release.ReleasePublisher;
import com.liferay.portal.upgrade.internal.release.util.ReleaseManagerUtil;
import com.liferay.portal.upgrade.log.UpgradeLogContext;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;

import java.sql.Connection;
import java.sql.SQLException;

import java.util.Collections;
import java.util.Dictionary;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Preston Crary
 */
@Component(service = UpgradeExecutor.class)
public class UpgradeExecutor {

	public void execute(Bundle bundle, List<UpgradeInfo> upgradeInfos) {
		_execute(bundle, _getUpgradePlan(bundle, upgradeInfos));
	}

	public Release executeUpgradeInfos(
		Bundle bundle, List<UpgradeInfo> upgradeInfos) {

		return _executeUpgradePlan(
			bundle,
			new UpgradePlan(
				bundle.getSymbolicName(),
				_releaseLocalService.fetchRelease(bundle.getSymbolicName()),
				_isSchemaBundle(bundle), upgradeInfos));
	}

	public Set<String> getBundleSymbolicNames() {
		return _serviceTrackerMap.keySet();
	}

	public Set<String> getFailedBundleSymbolicNames() {
		return _failedBundleSymbolicNames;
	}

	public List<UpgradeInfo> getUpgradeInfos(String bundleSymbolicName) {
		UpgradeStepRegistry upgradeStepRegistry = _serviceTrackerMap.getService(
			bundleSymbolicName);

		if (upgradeStepRegistry == null) {
			return null;
		}

		try {
			return upgradeStepRegistry.getUpgradeInfos();
		}
		catch (Throwable throwable) {
			if (_failedBundleSymbolicNames.add(bundleSymbolicName)) {
				_log.error(
					ReleaseManagerUtil.getFailedModuleMessage(
						bundleSymbolicName),
					throwable);
			}

			return ReflectionUtil.throwException(throwable);
		}
	}

	public UpgradePlan getUpgradePlan(String bundleSymbolicName) {
		List<UpgradeInfo> upgradeInfos = getUpgradeInfos(bundleSymbolicName);

		if (upgradeInfos == null) {
			return null;
		}

		return _getUpgradePlan(
			BundleUtil.getBundle(_bundleContext, bundleSymbolicName),
			upgradeInfos);
	}

	public UpgradeStepRegistry getUpgradeStepRegistry(
		String bundleSymbolicName) {

		return _serviceTrackerMap.getService(bundleSymbolicName);
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_bundleContext = bundleContext;

		try (Connection connection = DataAccess.getConnection()) {
			_portalUpgraded = PortalUpgradeProcess.isInCompatibleSchemaVersion(
				connection);
		}
		catch (SQLException sqlException) {
			throw new RuntimeException(sqlException);
		}

		_serviceTrackerMap = ServiceTrackerMapFactory.openSingleValueMap(
			bundleContext, UpgradeStepRegistrator.class, null,
			(serviceReference, emitter) -> {
				Bundle bundle = serviceReference.getBundle();

				emitter.emit(bundle.getSymbolicName());
			},
			new UpgradeStepRegistratorServiceTrackerCustomizer());
	}

	@Deactivate
	protected void deactivate() {
		_serviceTrackerMap.close();
	}

	private void _execute(Bundle bundle, UpgradePlan upgradePlan) {
		List<UpgradeInfo> upgradeInfos = upgradePlan.getUpgradeInfos();
		String schemaVersion = upgradePlan.getSchemaVersion();

		if (!upgradeInfos.isEmpty()) {
			Release release = _executeUpgradePlan(bundle, upgradePlan);

			schemaVersion = null;

			if (release != null) {
				schemaVersion = release.getSchemaVersion();
			}
		}

		_failedBundleSymbolicNames.remove(bundle.getSymbolicName());

		if (Validator.isNull(schemaVersion)) {
			return;
		}

		Dictionary<String, String> headers = bundle.getHeaders(
			StringPool.BLANK);

		Version requiredVersion = Version.parseVersion(
			headers.get("Liferay-Require-SchemaVersion"));

		if (requiredVersion == null) {
			return;
		}

		if (requiredVersion.compareTo(Version.parseVersion(schemaVersion)) >
				0) {

			throw new IllegalStateException(
				StringBundler.concat(
					"Unable to upgrade ", bundle.getSymbolicName(), " to ",
					requiredVersion, " from ", schemaVersion));
		}
	}

	private Release _executeUpgradePlan(
		Bundle bundle, UpgradePlan upgradePlan) {

		String bundleSymbolicName = bundle.getSymbolicName();

		try {
			UpgradeLogContext.setContext(bundleSymbolicName);

			_runUpgradePlan(bundle, upgradePlan);

			_failedBundleSymbolicNames.remove(bundleSymbolicName);

			Release release = _releaseLocalService.fetchRelease(
				bundleSymbolicName);

			if (release != null) {
				_releasePublisher.publish(
					release, upgradePlan.isInitialRelease());
			}

			return release;
		}
		catch (Exception exception) {
			Release release = _releaseLocalService.fetchRelease(
				bundleSymbolicName);

			if (release != null) {
				_releasePublisher.unpublish(release);
			}

			return ReflectionUtil.throwException(exception);
		}
		finally {
			UpgradeLogContext.clearContext();
		}
	}

	private UpgradePlan _getUpgradePlan(
		Bundle bundle, List<UpgradeInfo> upgradeInfos) {

		Release release = _releaseLocalService.fetchRelease(
			bundle.getSymbolicName());

		ReleaseGraphManager releaseGraphManager = new ReleaseGraphManager(
			upgradeInfos);

		return new UpgradePlan(
			bundle.getSymbolicName(), release, _isSchemaBundle(bundle),
			releaseGraphManager.getUpgradeInfos(
				ReleaseManagerUtil.getSchemaVersionString(release)));
	}

	private boolean _isSchemaBundle(Bundle bundle) {
		if (BundleUtil.isLiferayRequireSchemaVersionBundle(bundle) ||
			BundleUtil.isLiferayServiceBundle(bundle)) {

			return true;
		}

		return false;
	}

	private void _runUpgradePlan(Bundle bundle, UpgradePlan upgradePlan) {
		int state = ReleaseConstants.STATE_GOOD;

		String bundleSymbolicName = bundle.getSymbolicName();

		try {
			Release release = _releaseLocalService.fetchRelease(
				bundleSymbolicName);

			if (release != null) {
				if ((release.getState() ==
						ReleaseConstants.STATE_IN_PROGRESS) &&
					_log.isWarnEnabled()) {

					_log.warn(
						StringBundler.concat(
							"Resuming the upgrade of ", bundleSymbolicName,
							" from schema version ", release.getSchemaVersion(),
							" after an interruption"));
				}

				release.setState(ReleaseConstants.STATE_IN_PROGRESS);

				_releaseLocalService.updateRelease(release);

				StartupHelperUtil.setRunOnPortalUpgradeVerifiers(true);
			}

			for (UpgradeInfo upgradeInfo : upgradePlan.getUpgradeInfos()) {
				for (UpgradeStep upgradeStep : upgradeInfo.getUpgradeSteps()) {
					upgradeStep.upgrade();
				}

				_releaseLocalService.updateRelease(
					bundleSymbolicName, upgradeInfo.getToSchemaVersionString(),
					upgradeInfo.getFromSchemaVersionString());
			}
		}
		catch (Exception exception) {
			state = ReleaseConstants.STATE_UPGRADE_FAILURE;

			ReflectionUtil.throwException(exception);
		}
		finally {
			Release release = _releaseLocalService.fetchRelease(
				bundleSymbolicName);

			if (release != null) {
				release.setVerified(false);
				release.setState(state);

				_releaseLocalService.updateRelease(release);
			}
		}

		if (upgradePlan.isUpdateIndexes()) {
			try {
				IndexUpdaterUtil.updateIndexes(bundle);
			}
			catch (Exception exception) {
				_log.error(exception);
			}
		}

		CacheRegistryUtil.clear();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		UpgradeExecutor.class);

	private BundleContext _bundleContext;
	private final Set<String> _failedBundleSymbolicNames =
		Collections.newSetFromMap(new ConcurrentHashMap<>());
	private boolean _portalUpgraded;

	@Reference
	private ReleaseLocalService _releaseLocalService;

	@Reference
	private ReleasePublisher _releasePublisher;

	private ServiceTrackerMap<String, UpgradeStepRegistry> _serviceTrackerMap;

	private class UpgradeStepRegistratorServiceTrackerCustomizer
		implements EagerServiceTrackerCustomizer
			<UpgradeStepRegistrator, UpgradeStepRegistry> {

		@Override
		public UpgradeStepRegistry addingService(
			ServiceReference<UpgradeStepRegistrator> serviceReference) {

			UpgradeStepRegistry upgradeStepRegistry = new UpgradeStepRegistry(
				_bundleContext, _portalUpgraded, serviceReference);

			Bundle bundle = serviceReference.getBundle();

			String bundleSymbolicName = bundle.getSymbolicName();

			try {
				Release release = _releaseLocalService.fetchRelease(
					bundleSymbolicName);

				if (release == null) {
					for (UpgradeStep releaseUpgradeStep :
							upgradeStepRegistry.
								getReleaseCreationUpgradeSteps()) {

						try {
							UpgradeLogContext.setContext(bundleSymbolicName);

							releaseUpgradeStep.upgrade();
						}
						catch (UpgradeException upgradeException) {
							_log.error(upgradeException);
						}
						finally {
							UpgradeLogContext.clearContext();
						}
					}
				}

				if (DBUpgrader.isUpgradeDatabaseAutoRunEnabled() ||
					(release == null)) {

					UpgradePlan upgradePlan = _getUpgradePlan(
						bundle, upgradeStepRegistry.getUpgradeInfos());

					_execute(bundle, upgradePlan);
				}
			}
			catch (Throwable throwable) {
				_failedBundleSymbolicNames.add(bundleSymbolicName);

				_log.error(
					ReleaseManagerUtil.getFailedModuleMessage(
						bundleSymbolicName),
					throwable);
			}

			return upgradeStepRegistry;
		}

		@Override
		public void modifiedService(
			ServiceReference<UpgradeStepRegistrator> serviceReference,
			UpgradeStepRegistry upgradeStepRegistry) {
		}

		@Override
		public void removedService(
			ServiceReference<UpgradeStepRegistrator> serviceReference,
			UpgradeStepRegistry upgradeStepRegistry) {

			Bundle bundle = serviceReference.getBundle();

			_failedBundleSymbolicNames.remove(bundle.getSymbolicName());

			upgradeStepRegistry.destroy();
		}

	}

}