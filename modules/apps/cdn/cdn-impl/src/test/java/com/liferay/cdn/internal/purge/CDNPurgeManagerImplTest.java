/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.purge;

import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.internal.cache.tag.CDNCacheTagBuilderTestUtil;
import com.liferay.cdn.internal.provider.CDNProviderRegistryImpl;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.IOException;

import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNPurgeManagerImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_cdnConfiguration.namespace()
		).thenReturn(
			_NAMESPACE
		);

		Mockito.when(
			_cdnConfiguration.coalesceWindowMs()
		).thenReturn(
			_COALESCE_WINDOW_MS
		);

		Mockito.when(
			_cdnConfiguration.credential()
		).thenReturn(
			_CREDENTIAL
		);

		Mockito.when(
			_cdnConfiguration.enabled()
		).thenReturn(
			true
		);

		Mockito.when(
			_cdnConfiguration.softPurge()
		).thenReturn(
			true
		);

		Mockito.when(
			_cdnConfiguration.providerKey()
		).thenReturn(
			_PROVIDER_KEY
		);

		Mockito.when(
			_cdnProvider.getKey()
		).thenReturn(
			_PROVIDER_KEY
		);

		Mockito.when(
			_cdnProvider.getMaxCacheTagsPerRequest()
		).thenReturn(
			2
		);

		Mockito.when(
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, _COMPANY_ID)
		).thenReturn(
			_cdnConfiguration
		);

		Mockito.when(
			_cdnPurgeCacheTagsContributorServiceTrackerMap.getService(
				Layout.class.getName())
		).thenReturn(
			_cdnPurgeCacheTagsContributor
		);

		Mockito.when(
			_serviceTrackerMap.getService(_PROVIDER_KEY)
		).thenReturn(
			_cdnProvider
		);

		_featureFlagManagerUtilMockedStatic.when(
			() -> FeatureFlagManagerUtil.isEnabled(_COMPANY_ID, "LPD-107638")
		).thenReturn(
			true
		);

		CDNProviderRegistryImpl cdnProviderRegistryImpl =
			new CDNProviderRegistryImpl();

		ReflectionTestUtil.setFieldValue(
			cdnProviderRegistryImpl, "_configurationProvider",
			_configurationProvider);
		ReflectionTestUtil.setFieldValue(
			cdnProviderRegistryImpl, "_serviceTrackerMap", _serviceTrackerMap);

		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_cdnProviderRegistry",
			cdnProviderRegistryImpl);

		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_configurationProvider",
			_configurationProvider);
		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_groupLocalService", _groupLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_infoItemServiceRegistry",
			CDNCacheTagBuilderTestUtil.mockInfoItemServiceRegistry());
		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_infoSearchClassMapperRegistry",
			CDNCacheTagBuilderTestUtil.mockInfoSearchClassMapperRegistry());
		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_scheduledExecutorService",
			_scheduledExecutorService);
		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_serviceTrackerMap",
			_cdnPurgeCacheTagsContributorServiceTrackerMap);
	}

	@After
	public void tearDown() {
		_featureFlagManagerUtilMockedStatic.close();
	}

	@Test
	@TestInfo("LPD-118900")
	public void testIsEnabled() {
		Assert.assertTrue(_cdnPurgeManagerImpl.isEnabled(_COMPANY_ID));

		Mockito.when(
			_cdnConfiguration.providerKey()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Assert.assertFalse(_cdnPurgeManagerImpl.isEnabled(_COMPANY_ID));

		Mockito.when(
			_cdnConfiguration.providerKey()
		).thenReturn(
			_PROVIDER_KEY
		);

		Mockito.when(
			_cdnConfiguration.enabled()
		).thenReturn(
			false
		);

		Assert.assertFalse(_cdnPurgeManagerImpl.isEnabled(_COMPANY_ID));

		Mockito.when(
			_cdnConfiguration.enabled()
		).thenReturn(
			true
		);

		_featureFlagManagerUtilMockedStatic.when(
			() -> FeatureFlagManagerUtil.isEnabled(_COMPANY_ID, "LPD-107638")
		).thenReturn(
			false
		);

		Assert.assertFalse(_cdnPurgeManagerImpl.isEnabled(_COMPANY_ID));
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurge() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.eq(_cdnConfiguration),
				Mockito.eq(_CREDENTIAL), Mockito.eq(true))
		).thenReturn(
			200
		);

		long groupId = RandomTestUtil.randomLong();
		long plid = RandomTestUtil.randomLong();

		BaseModel<?> baseModel = _mockBaseModel(groupId, plid);

		BaseModel<?> originalBaseModel = Mockito.mock(BaseModel.class);

		_cdnPurgeManagerImpl.purge(originalBaseModel, baseModel);

		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnPurgeCacheTagsContributor
		).contribute(
			Mockito.any(), Mockito.eq(originalBaseModel), Mockito.eq(baseModel)
		);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(_NAMESPACE + "layout" + plid), _cdnConfiguration,
			_CREDENTIAL, true
		);

		_cdnPurgeManagerImpl.purge(null, null);

		BaseModel<?> userBaseModel = Mockito.mock(BaseModel.class);

		Mockito.doReturn(
			User.class
		).when(
			userBaseModel
		).getModelClass();

		_cdnPurgeManagerImpl.purge(userBaseModel, userBaseModel);

		_cdnPurgeManagerImpl.purge(null, _mockBaseModel(groupId));

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					RandomTestUtil.randomLong())) {

			_cdnPurgeManagerImpl.purge(originalBaseModel, baseModel);
		}

		Group group = _groupLocalService.fetchGroup(groupId);

		Mockito.when(
			group.isStagingGroup()
		).thenReturn(
			true
		);

		_cdnPurgeManagerImpl.purge(baseModel, null);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeAboveMaxCacheTagsPerRequest() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.eq(_cdnConfiguration),
				Mockito.eq(_CREDENTIAL), Mockito.eq(true))
		).thenReturn(
			200
		);

		long companyGroupId = RandomTestUtil.randomLong();

		BaseModel<?> companyGroupBaseModel = _mockBaseModel(
			companyGroupId, RandomTestUtil.randomLong(),
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong());

		Group companyGroup = _groupLocalService.fetchGroup(companyGroupId);

		Mockito.when(
			companyGroup.isCompany()
		).thenReturn(
			true
		);

		long depotGroupId = RandomTestUtil.randomLong();

		BaseModel<?> depotGroupBaseModel = _mockBaseModel(
			depotGroupId, RandomTestUtil.randomLong(),
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong());

		Group depotGroup = _groupLocalService.fetchGroup(depotGroupId);

		Mockito.when(
			depotGroup.isDepot()
		).thenReturn(
			true
		);

		long groupId = RandomTestUtil.randomLong();
		long plid = RandomTestUtil.randomLong();

		_cdnPurgeManagerImpl.purge(
			null,
			_mockBaseModel(
				groupId, RandomTestUtil.randomLong(),
				RandomTestUtil.randomLong(), RandomTestUtil.randomLong()));
		_cdnPurgeManagerImpl.purge(null, depotGroupBaseModel);
		_cdnPurgeManagerImpl.purge(null, companyGroupBaseModel);
		_cdnPurgeManagerImpl.purgeByCacheTags(
			_COMPANY_ID, Arrays.asList("a", "b", "c"));

		long otherGroupId = RandomTestUtil.randomLong();

		_cdnPurgeManagerImpl.purge(null, _mockBaseModel(otherGroupId, plid));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);
		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList("a", "b"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList("c", _NAMESPACE + "layout" + plid), _cdnConfiguration,
			_CREDENTIAL, true
		);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(
				_NAMESPACE + "group" + groupId,
				_NAMESPACE + "company" + _COMPANY_ID),
			_cdnConfiguration, _CREDENTIAL, true
		);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeAll() throws Exception {
		Mockito.when(
			_cdnProvider.purgeAll(_cdnConfiguration, _CREDENTIAL)
		).thenReturn(
			200
		);

		_cdnPurgeManagerImpl.purgeByCacheTags(
			_COMPANY_ID, Arrays.asList("a", "b"));
		_cdnPurgeManagerImpl.purgeAll(_COMPANY_ID);

		_runScheduledRunnable(_COALESCE_WINDOW_MS);
		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnProvider
		).purgeAll(
			_cdnConfiguration, _CREDENTIAL
		);

		Mockito.verify(
			_cdnProvider, Mockito.never()
		).purgeByCacheTags(
			Mockito.any(), Mockito.any(), Mockito.any(), Mockito.anyBoolean()
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeCacheTags() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.eq(_cdnConfiguration),
				Mockito.eq(_CREDENTIAL), Mockito.eq(true))
		).thenReturn(
			200
		);

		_cdnPurgeManagerImpl.purgeByCacheTags(
			_COMPANY_ID, Arrays.asList("a", "b"));
		_cdnPurgeManagerImpl.purgeByCacheTags(
			_COMPANY_ID, Arrays.asList("b", "c"));
		_cdnPurgeManagerImpl.purgeByCacheTags(
			_COMPANY_ID, Collections.emptyList());

		Mockito.verifyNoInteractions(_cdnProvider);

		_runScheduledRunnable(_COALESCE_WINDOW_MS);
		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList("a", "b"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList("c"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);

		_cdnPurgeManagerImpl.purgeByCacheTags(_COMPANY_ID, Arrays.asList("d"));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList("d"), _cdnConfiguration, _CREDENTIAL, true
		);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeCacheTagsWithFailure() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.any(), Mockito.any(),
				Mockito.anyBoolean())
		).thenReturn(
			503
		);

		_cdnPurgeManagerImpl.purgeByCacheTags(_COMPANY_ID, Arrays.asList("a"));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);
		_runScheduledRunnable(1000);
		_runScheduledRunnable(2000);
		_runScheduledRunnable(4000);

		Mockito.verify(
			_cdnProvider, Mockito.times(4)
		).purgeByCacheTags(
			Arrays.asList("a"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);

		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.any(), Mockito.any(),
				Mockito.anyBoolean())
		).thenThrow(
			new IOException()
		).thenReturn(
			429
		).thenReturn(
			403
		);

		_cdnPurgeManagerImpl.purgeByCacheTags(_COMPANY_ID, Arrays.asList("b"));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);
		_runScheduledRunnable(1000);
		_runScheduledRunnable(2000);

		Mockito.verify(
			_cdnProvider, Mockito.times(3)
		).purgeByCacheTags(
			Arrays.asList("b"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);

		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.any(), Mockito.any(),
				Mockito.anyBoolean())
		).thenReturn(
			503
		);

		_cdnPurgeManagerImpl.purgeByCacheTags(_COMPANY_ID, Arrays.asList("c"));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.when(
			_cdnProvider.getKey()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		_runScheduledRunnable(1000);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList("c"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeCacheTagsWithFeatureFlagDisabled() {
		_featureFlagManagerUtilMockedStatic.when(
			() -> FeatureFlagManagerUtil.isEnabled(_COMPANY_ID, "LPD-107638")
		).thenReturn(
			false
		);

		_cdnPurgeManagerImpl.purgeAll(_COMPANY_ID);
		_cdnPurgeManagerImpl.purgeByCacheTags(
			_COMPANY_ID, Arrays.asList("a", "b"));

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeCacheTagsWithLaterChanges() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.eq(_cdnConfiguration),
				Mockito.eq(_CREDENTIAL), Mockito.eq(true))
		).thenReturn(
			200
		);

		_cdnPurgeManagerImpl.purgeByCacheTags(_COMPANY_ID, Arrays.asList("a"));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList("a"), _cdnConfiguration, _CREDENTIAL, true
		);

		_cdnPurgeManagerImpl.purgeByCacheTags(_COMPANY_ID, Arrays.asList("b"));

		Mockito.clearInvocations(_cdnProvider);

		_cdnPurgeManagerImpl.purgeByCacheTags(_COMPANY_ID, Arrays.asList("a"));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verifyNoInteractions(_cdnProvider);

		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList("b", "a"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);

		Mockito.when(
			_cdnConfiguration.coalesceWindowMs()
		).thenReturn(
			0L
		);

		_cdnPurgeManagerImpl.purgeByCacheTags(_COMPANY_ID, Arrays.asList("c"));
		_cdnPurgeManagerImpl.purgeByCacheTags(_COMPANY_ID, Arrays.asList("d"));

		_runScheduledRunnable(0);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList("c", "d"), _cdnConfiguration, _CREDENTIAL, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeHard() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.eq(_cdnConfiguration),
				Mockito.eq(_CREDENTIAL), Mockito.anyBoolean())
		).thenReturn(
			200
		);

		long groupId = RandomTestUtil.randomLong();
		long plid = RandomTestUtil.randomLong();

		BaseModel<?> baseModel = _mockBaseModel(groupId, plid);

		_cdnPurgeManagerImpl.purge(null, baseModel);

		long hardPurgePlid = RandomTestUtil.randomLong();

		BaseModel<?> hardPurgeBaseModel = _mockBaseModel(
			groupId, hardPurgePlid);

		Mockito.when(
			_cdnPurgeCacheTagsContributor.isHardPurge(null, hardPurgeBaseModel)
		).thenReturn(
			true
		);

		_cdnPurgeManagerImpl.purge(null, hardPurgeBaseModel);

		_cdnPurgeManagerImpl.purge(
			null, _mockBaseModel(groupId, hardPurgePlid));

		_runScheduledRunnable(_COALESCE_WINDOW_MS);
		_runScheduledRunnable(_COALESCE_WINDOW_MS);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(_NAMESPACE + "layout" + hardPurgePlid),
			_cdnConfiguration, _CREDENTIAL, false
		);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(_NAMESPACE + "layout" + plid), _cdnConfiguration,
			_CREDENTIAL, true
		);

		Mockito.verify(
			_cdnProvider, Mockito.times(2)
		).purgeByCacheTags(
			Mockito.any(), Mockito.any(), Mockito.any(), Mockito.anyBoolean()
		);
	}

	private BaseModel<?> _mockBaseModel(long groupId, long... plids)
		throws Exception {

		BaseModel<?> baseModel = Mockito.mock(BaseModel.class);

		Mockito.doReturn(
			Layout.class
		).when(
			baseModel
		).getModelClass();

		Mockito.doAnswer(
			invocation -> {
				CDNCacheTagBuilder cdnCacheTagBuilder = invocation.getArgument(
					0);

				for (long plid : plids) {
					cdnCacheTagBuilder.add(Layout.class.getName(), plid);
				}

				return null;
			}
		).when(
			_cdnPurgeCacheTagsContributor
		).contribute(
			Mockito.any(), Mockito.any(), Mockito.eq(baseModel)
		);

		Mockito.when(
			_cdnPurgeCacheTagsContributor.getCompanyId(baseModel)
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			_cdnPurgeCacheTagsContributor.getGroupId(baseModel)
		).thenReturn(
			groupId
		);

		Mockito.when(
			_groupLocalService.fetchGroup(groupId)
		).thenReturn(
			Mockito.mock(Group.class)
		);

		return baseModel;
	}

	private void _runScheduledRunnable(long delay) {
		ArgumentCaptor<Runnable> argumentCaptor = ArgumentCaptor.forClass(
			Runnable.class);

		Mockito.verify(
			_scheduledExecutorService
		).schedule(
			argumentCaptor.capture(), Mockito.eq(delay),
			Mockito.eq(TimeUnit.MILLISECONDS)
		);

		Mockito.clearInvocations(_scheduledExecutorService);

		Runnable runnable = argumentCaptor.getValue();

		runnable.run();
	}

	private static final long _COALESCE_WINDOW_MS = RandomTestUtil.randomInt(
		1000, 10000);

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _CREDENTIAL = RandomTestUtil.randomString();

	private static final String _NAMESPACE = RandomTestUtil.randomString();

	private static final String _PROVIDER_KEY = RandomTestUtil.randomString();

	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private final CDNProvider _cdnProvider = Mockito.mock(CDNProvider.class);
	private final CDNPurgeCacheTagsContributor<BaseModel<?>>
		_cdnPurgeCacheTagsContributor = Mockito.mock(
			CDNPurgeCacheTagsContributor.class);
	private final ServiceTrackerMap
		<String, CDNPurgeCacheTagsContributor<BaseModel<?>>>
			_cdnPurgeCacheTagsContributorServiceTrackerMap = Mockito.mock(
				ServiceTrackerMap.class);
	private final CDNPurgeManagerImpl _cdnPurgeManagerImpl =
		new CDNPurgeManagerImpl();
	private final ConfigurationProvider _configurationProvider = Mockito.mock(
		ConfigurationProvider.class);
	private final MockedStatic<FeatureFlagManagerUtil>
		_featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
			FeatureFlagManagerUtil.class);
	private final GroupLocalService _groupLocalService = Mockito.mock(
		GroupLocalService.class);
	private final ScheduledExecutorService _scheduledExecutorService =
		Mockito.mock(ScheduledExecutorService.class);
	private final ServiceTrackerMap<String, CDNProvider> _serviceTrackerMap =
		Mockito.mock(ServiceTrackerMap.class);

}