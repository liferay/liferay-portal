/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.manager;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.CDNCacheTagsContributor;
import com.liferay.cdn.cache.tag.provider.ClassedModelCDNCacheTagProvider;
import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.cdn.internal.cache.tag.provider.ClassedModelCDNCacheTagProviderRegistry;
import com.liferay.cdn.internal.provider.CDNProviderRegistryImpl;
import com.liferay.cdn.manager.CDNPurgeMode;
import com.liferay.cdn.provider.CDNProvider;
import com.liferay.cdn.provider.CDNPurgeResponse;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.model.DepotEntryGroupRel;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.petra.concurrent.DCLSingleton;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.model.BaseModel;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.IOException;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/**
 * @author Gianmarco Brunialti Masera
 */
@FeatureFlag("LPD-107638")
public class CDNPurgeManagerImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_setUpCDNConfiguration();
		_setUpCDNProvider();

		Mockito.when(
			_cdnCacheTagsContributorServiceTrackerMap.getService(
				Layout.class.getName())
		).thenReturn(
			Collections.singletonList(_cdnCacheTagsContributor)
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
			_cdnPurgeManagerImpl, "_depotEntryGroupRelLocalService",
			_depotEntryGroupRelLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_depotEntryLocalService",
			_depotEntryLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_classedModelCDNCacheTagProviderRegistry",
			_mockClassedModelCDNCacheTagProviderRegistry());
		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_groupLocalService", _groupLocalService);
		ReflectionTestUtil.setFieldValue(
			_cdnPurgeManagerImpl, "_serviceTrackerMap",
			_cdnCacheTagsContributorServiceTrackerMap);

		DCLSingleton<ScheduledExecutorService>
			scheduledExecutorServiceDCLSingleton =
				ReflectionTestUtil.getFieldValue(
					_cdnPurgeManagerImpl,
					"_scheduledExecutorServiceDCLSingleton");

		scheduledExecutorServiceDCLSingleton.getSingleton(
			() -> _scheduledExecutorService);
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
			_cdnConfiguration.enabled()
		).thenReturn(
			false
		);

		Mockito.when(
			_cdnConfiguration.providerKey()
		).thenReturn(
			_PROVIDER_KEY
		);

		Assert.assertFalse(_cdnPurgeManagerImpl.isEnabled(_COMPANY_ID));
	}

	@FeatureFlag(enable = false, value = "LPD-107638")
	@Test
	@TestInfo("LPD-118900")
	public void testIsEnabledWithFeatureFlagDisabled() {
		Assert.assertFalse(_cdnPurgeManagerImpl.isEnabled(_COMPANY_ID));
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurge() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.eq(_COMPANY_ID), Mockito.eq(true))
		).thenReturn(
			new CDNPurgeResponse(0, 200)
		);

		long plid = RandomTestUtil.randomLong();

		BaseModel<?> baseModel = _mockBaseModel(
			RandomTestUtil.randomLong(), plid);

		BaseModel<?> originalBaseModel = Mockito.mock(BaseModel.class);

		_cdnPurgeManagerImpl.purge(baseModel, originalBaseModel);

		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.verify(
			_cdnCacheTagsContributor
		).contribute(
			Mockito.any(), Mockito.eq(baseModel), Mockito.eq(originalBaseModel)
		);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(_NAMESPACE + "layout" + plid), _COMPANY_ID, true
		);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeAboveMaxCacheTagsPerRequest() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.eq(_COMPANY_ID), Mockito.eq(true))
		).thenReturn(
			new CDNPurgeResponse(0, 200)
		);

		long groupId = RandomTestUtil.randomLong();

		_cdnPurgeManagerImpl.purge(
			_mockBaseModel(
				groupId, RandomTestUtil.randomLong(),
				RandomTestUtil.randomLong(), RandomTestUtil.randomLong()),
			null);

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

		_cdnPurgeManagerImpl.purge(depotGroupBaseModel, null);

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

		_cdnPurgeManagerImpl.purge(companyGroupBaseModel, null);

		String cacheTag1 = RandomTestUtil.randomString();
		String cacheTag2 = RandomTestUtil.randomString();
		String cacheTag3 = RandomTestUtil.randomString();

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag1, cacheTag2, cacheTag3), _COMPANY_ID);

		long plid = RandomTestUtil.randomLong();

		_cdnPurgeManagerImpl.purge(
			_mockBaseModel(RandomTestUtil.randomLong(), plid), null);

		_flushScheduledPurge(_COALESCE_WINDOW);
		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(cacheTag1, cacheTag2), _COMPANY_ID, true
		);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(cacheTag3, _NAMESPACE + "layout" + plid), _COMPANY_ID,
			true
		);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(
				_NAMESPACE + "group" + groupId,
				_NAMESPACE + "company" + _COMPANY_ID),
			_COMPANY_ID, true
		);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeAboveMaxCacheTagsPerRequestWithDepot()
		throws Exception {

		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.eq(_COMPANY_ID), Mockito.eq(true))
		).thenReturn(
			new CDNPurgeResponse(0, 200)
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

		DepotEntry depotEntry = Mockito.mock(DepotEntry.class);

		Mockito.when(
			_depotEntryLocalService.fetchGroupDepotEntry(depotGroupId)
		).thenReturn(
			depotEntry
		);

		DepotEntryGroupRel depotEntryGroupRel1 = _mockDepotEntryGroupRel();
		DepotEntryGroupRel depotEntryGroupRel2 = _mockDepotEntryGroupRel();

		Mockito.when(
			_depotEntryGroupRelLocalService.getDepotEntryGroupRels(depotEntry)
		).thenReturn(
			Arrays.asList(depotEntryGroupRel1, depotEntryGroupRel2)
		);

		_cdnPurgeManagerImpl.purge(depotGroupBaseModel, null);

		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(
				_NAMESPACE + "group" + depotEntryGroupRel1.getToGroupId(),
				_NAMESPACE + "group" + depotEntryGroupRel2.getToGroupId()),
			_COMPANY_ID, true
		);

		Mockito.clearInvocations(_cdnProvider);

		long otherDepotGroupId = RandomTestUtil.randomLong();

		BaseModel<?> otherDepotGroupBaseModel = _mockBaseModel(
			otherDepotGroupId, RandomTestUtil.randomLong(),
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong());

		Group otherDepotGroup = _groupLocalService.fetchGroup(
			otherDepotGroupId);

		Mockito.when(
			otherDepotGroup.isDepot()
		).thenReturn(
			true
		);

		DepotEntry otherDepotEntry = Mockito.mock(DepotEntry.class);

		Mockito.when(
			_depotEntryLocalService.fetchGroupDepotEntry(otherDepotGroupId)
		).thenReturn(
			otherDepotEntry
		);

		DepotEntryGroupRel otherDepotEntryGroupRel1 = _mockDepotEntryGroupRel();
		DepotEntryGroupRel otherDepotEntryGroupRel2 = _mockDepotEntryGroupRel();
		DepotEntryGroupRel otherDepotEntryGroupRel3 = _mockDepotEntryGroupRel();

		Mockito.when(
			_depotEntryGroupRelLocalService.getDepotEntryGroupRels(
				otherDepotEntry)
		).thenReturn(
			Arrays.asList(
				otherDepotEntryGroupRel1, otherDepotEntryGroupRel2,
				otherDepotEntryGroupRel3)
		);

		_cdnPurgeManagerImpl.purge(otherDepotGroupBaseModel, null);

		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(_NAMESPACE + "company" + _COMPANY_ID), _COMPANY_ID,
			true
		);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeByCacheTags() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.eq(_COMPANY_ID), Mockito.eq(true))
		).thenReturn(
			new CDNPurgeResponse(0, 200)
		);

		String cacheTag1 = RandomTestUtil.randomString();
		String cacheTag2 = RandomTestUtil.randomString();

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag1, cacheTag2), _COMPANY_ID);

		String cacheTag3 = RandomTestUtil.randomString();

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag2, cacheTag3), _COMPANY_ID);

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Collections.emptyList(), _COMPANY_ID);

		Mockito.verifyNoInteractions(_cdnProvider);

		_flushScheduledPurge(_COALESCE_WINDOW);
		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(cacheTag1, cacheTag2), _COMPANY_ID, true
		);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(cacheTag3), _COMPANY_ID, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);

		String cacheTag4 = RandomTestUtil.randomString();

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag4), _COMPANY_ID);

		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(cacheTag4), _COMPANY_ID, true
		);
	}

	@Test
	@TestInfo({"LPD-118900", "LPD-119586"})
	public void testPurgeByCacheTagsWithFailure() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.anyLong(), Mockito.anyBoolean())
		).thenReturn(
			new CDNPurgeResponse(0, 503)
		);

		String cacheTag1 = RandomTestUtil.randomString();

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag1), _COMPANY_ID);

		_flushScheduledPurge(_COALESCE_WINDOW);
		_flushScheduledPurge(1000, true);
		_flushScheduledPurge(2000, true);
		_flushScheduledPurge(4000, true);

		Mockito.verify(
			_cdnProvider, Mockito.times(4)
		).purgeByCacheTags(
			Arrays.asList(cacheTag1), _COMPANY_ID, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);

		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.anyLong(), Mockito.anyBoolean())
		).thenThrow(
			new IOException()
		).thenReturn(
			new CDNPurgeResponse(0, 429)
		).thenReturn(
			new CDNPurgeResponse(0, 403)
		);

		String cacheTag2 = RandomTestUtil.randomString();

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag2), _COMPANY_ID);

		_flushScheduledPurge(_COALESCE_WINDOW);
		_flushScheduledPurge(1000, true);
		_flushScheduledPurge(2000, true);

		Mockito.verify(
			_cdnProvider, Mockito.times(3)
		).purgeByCacheTags(
			Arrays.asList(cacheTag2), _COMPANY_ID, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);

		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.anyLong(), Mockito.anyBoolean())
		).thenReturn(
			new CDNPurgeResponse(0, 503)
		);

		String cacheTag3 = RandomTestUtil.randomString();

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag3), _COMPANY_ID);

		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.when(
			_cdnProvider.getKey()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		_flushScheduledPurge(1000, true);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(cacheTag3), _COMPANY_ID, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);

		Mockito.when(
			_cdnProvider.getKey()
		).thenReturn(
			_PROVIDER_KEY
		);

		long retryAfterMillis = RandomTestUtil.randomInt(1, 60) * 1000L;

		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.anyLong(), Mockito.anyBoolean())
		).thenReturn(
			new CDNPurgeResponse(retryAfterMillis, 503)
		);

		String cacheTag4 = RandomTestUtil.randomString();

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag4), _COMPANY_ID);

		_flushScheduledPurge(_COALESCE_WINDOW);
		_flushScheduledPurge(retryAfterMillis, true);

		Mockito.verify(
			_cdnProvider, Mockito.times(2)
		).purgeByCacheTags(
			Arrays.asList(cacheTag4), _COMPANY_ID, true
		);
	}

	@FeatureFlag(enable = false, value = "LPD-107638")
	@Test
	@TestInfo("LPD-118900")
	public void testPurgeByCacheTagsWithFeatureFlagDisabled() {
		_cdnPurgeManagerImpl.purge(_COMPANY_ID);
		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()),
			_COMPANY_ID);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeByCacheTagsWithLaterChanges() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.eq(_COMPANY_ID), Mockito.eq(true))
		).thenReturn(
			new CDNPurgeResponse(0, 200)
		);

		String cacheTag1 = RandomTestUtil.randomString();

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag1), _COMPANY_ID);

		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(cacheTag1), _COMPANY_ID, true
		);

		String cacheTag2 = RandomTestUtil.randomString();

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag2), _COMPANY_ID);

		Mockito.clearInvocations(_cdnProvider);

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag1), _COMPANY_ID);

		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.verifyNoInteractions(_cdnProvider);

		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(cacheTag2, cacheTag1), _COMPANY_ID, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);

		Mockito.when(
			_cdnConfiguration.coalesceWindow()
		).thenReturn(
			0L
		);

		String cacheTag3 = RandomTestUtil.randomString();

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag3), _COMPANY_ID);

		String cacheTag4 = RandomTestUtil.randomString();

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(cacheTag4), _COMPANY_ID);

		_flushScheduledPurge(0);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(cacheTag3, cacheTag4), _COMPANY_ID, true
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeByCacheTagsWithOverlappingPurge() throws Exception {
		Mockito.when(
			_cdnProvider.purge(_COMPANY_ID)
		).thenReturn(
			new CDNPurgeResponse(0, 200)
		);

		_cdnPurgeManagerImpl.purgeByCacheTags(
			Arrays.asList(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()),
			_COMPANY_ID);
		_cdnPurgeManagerImpl.purge(_COMPANY_ID);

		_flushScheduledPurge(_COALESCE_WINDOW);
		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.verify(
			_cdnProvider
		).purge(
			_COMPANY_ID
		);

		Mockito.verify(
			_cdnProvider, Mockito.never()
		).purgeByCacheTags(
			Mockito.any(), Mockito.anyLong(), Mockito.anyBoolean()
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeSkipsOutsideProductionMode() throws Exception {
		BaseModel<?> baseModel = _mockBaseModel(
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong());

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					RandomTestUtil.randomLong())) {

			_cdnPurgeManagerImpl.purge(baseModel, null);
		}

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeSkipsStagingGroups() throws Exception {
		long groupId = RandomTestUtil.randomLong();

		BaseModel<?> baseModel = _mockBaseModel(
			groupId, RandomTestUtil.randomLong());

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
	public void testPurgeSkipsWhenBothModelsAreNull() throws Exception {
		_cdnPurgeManagerImpl.purge(null, null);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeSkipsWhenNoContributorIsRegisteredForModelClass()
		throws Exception {

		BaseModel<?> userBaseModel = Mockito.mock(BaseModel.class);

		Mockito.doReturn(
			User.class
		).when(
			userBaseModel
		).getModelClass();

		_cdnPurgeManagerImpl.purge(userBaseModel, null);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeSkipsWhenTheContributorEmitsNoCacheTags()
		throws Exception {

		BaseModel<?> baseModel = _mockBaseModel(RandomTestUtil.randomLong());

		_cdnPurgeManagerImpl.purge(baseModel, null);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeWithContributorCompanyIdFailure() throws Exception {
		BaseModel<?> baseModel = _mockBaseModel(RandomTestUtil.randomLong());

		Mockito.when(
			_cdnCacheTagsContributor.getCompanyId(baseModel)
		).thenThrow(
			new RuntimeException()
		);

		_cdnPurgeManagerImpl.purge(baseModel, null);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeWithContributorFailure() throws Exception {
		BaseModel<?> baseModel = _mockBaseModel(RandomTestUtil.randomLong());

		Mockito.doThrow(
			new RuntimeException()
		).when(
			_cdnCacheTagsContributor
		).contribute(
			Mockito.any(), Mockito.eq(baseModel), Mockito.any()
		);

		_cdnPurgeManagerImpl.purge(baseModel, null);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeWithHardMode() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.eq(_COMPANY_ID), Mockito.anyBoolean())
		).thenReturn(
			new CDNPurgeResponse(0, 200)
		);

		long groupId = RandomTestUtil.randomLong();
		long plid = RandomTestUtil.randomLong();

		BaseModel<?> baseModel = _mockBaseModel(groupId, plid);

		_cdnPurgeManagerImpl.purge(baseModel, null);

		long hardPurgePlid = RandomTestUtil.randomLong();

		BaseModel<?> hardPurgeBaseModel = _mockBaseModel(
			groupId, hardPurgePlid);

		Mockito.when(
			_cdnCacheTagsContributor.getCDNPurgeMode(hardPurgeBaseModel, null)
		).thenReturn(
			CDNPurgeMode.HARD
		);

		_cdnPurgeManagerImpl.purge(hardPurgeBaseModel, null);

		_cdnPurgeManagerImpl.purge(
			_mockBaseModel(groupId, hardPurgePlid), null);

		_flushScheduledPurge(_COALESCE_WINDOW);
		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(_NAMESPACE + "layout" + hardPurgePlid), _COMPANY_ID,
			false
		);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(_NAMESPACE + "layout" + plid), _COMPANY_ID, true
		);

		Mockito.verify(
			_cdnProvider, Mockito.times(2)
		).purgeByCacheTags(
			Mockito.any(), Mockito.anyLong(), Mockito.anyBoolean()
		);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeWithPurgeModeOverride() throws Exception {
		Mockito.when(
			_cdnProvider.purgeByCacheTags(
				Mockito.any(), Mockito.eq(_COMPANY_ID), Mockito.eq(false))
		).thenReturn(
			new CDNPurgeResponse(0, 200)
		);

		long plid = RandomTestUtil.randomLong();

		BaseModel<?> baseModel = _mockBaseModel(
			RandomTestUtil.randomLong(), plid);

		_cdnPurgeManagerImpl.purge(baseModel, CDNPurgeMode.HARD, null);

		_flushScheduledPurge(_COALESCE_WINDOW);

		Mockito.verify(
			_cdnProvider
		).purgeByCacheTags(
			Arrays.asList(_NAMESPACE + "layout" + plid), _COMPANY_ID, false
		);

		Mockito.verify(
			_cdnCacheTagsContributor, Mockito.never()
		).getCDNPurgeMode(
			Mockito.any(), Mockito.any()
		);
	}

	@Test
	@TestInfo("LPD-118900")
	public void testPurgeWithSkipMode() throws Exception {
		BaseModel<?> baseModel = _mockBaseModel(RandomTestUtil.randomLong());

		Mockito.when(
			_cdnCacheTagsContributor.getCDNPurgeMode(baseModel, null)
		).thenReturn(
			CDNPurgeMode.SKIP
		);

		_cdnPurgeManagerImpl.purge(baseModel, null);

		Mockito.verify(
			_cdnCacheTagsContributor, Mockito.never()
		).contribute(
			Mockito.any(), Mockito.any(), Mockito.any()
		);

		Mockito.verifyNoInteractions(_scheduledExecutorService);
	}

	private void _flushScheduledPurge(long delay) {
		_flushScheduledPurge(delay, false);
	}

	private void _flushScheduledPurge(long delay, boolean jittered) {
		ArgumentCaptor<Long> delayArgumentCaptor = ArgumentCaptor.forClass(
			Long.class);
		ArgumentCaptor<Runnable> runnableArgumentCaptor =
			ArgumentCaptor.forClass(Runnable.class);

		Mockito.verify(
			_scheduledExecutorService
		).schedule(
			runnableArgumentCaptor.capture(), delayArgumentCaptor.capture(),
			Mockito.eq(TimeUnit.MILLISECONDS)
		);

		long actualDelay = delayArgumentCaptor.getValue();

		long maxDelay = jittered ? delay + (delay / 2) : delay;

		Assert.assertTrue((actualDelay >= delay) && (actualDelay <= maxDelay));

		Mockito.clearInvocations(_scheduledExecutorService);

		Runnable runnable = runnableArgumentCaptor.getValue();

		runnable.run();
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
			_cdnCacheTagsContributor
		).contribute(
			Mockito.any(), Mockito.eq(baseModel), Mockito.any()
		);

		Mockito.when(
			_cdnCacheTagsContributor.getCompanyId(baseModel)
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			_cdnCacheTagsContributor.getGroupId(baseModel)
		).thenReturn(
			groupId
		);

		Mockito.when(
			_cdnCacheTagsContributor.getCDNPurgeMode(
				Mockito.eq(baseModel), Mockito.any())
		).thenReturn(
			CDNPurgeMode.SOFT
		);

		Mockito.when(
			_groupLocalService.fetchGroup(groupId)
		).thenReturn(
			Mockito.mock(Group.class)
		);

		return baseModel;
	}

	private ClassedModelCDNCacheTagProviderRegistry
		_mockClassedModelCDNCacheTagProviderRegistry() {

		ClassedModelCDNCacheTagProviderRegistry
			classedModelCDNCacheTagProviderRegistry = Mockito.mock(
				ClassedModelCDNCacheTagProviderRegistry.class);

		Mockito.when(
			classedModelCDNCacheTagProviderRegistry.
				getClassedModelCDNCacheTagProvider(Layout.class.getName())
		).thenAnswer(
			invocation -> (ClassedModelCDNCacheTagProvider)() -> "layout"
		);

		return classedModelCDNCacheTagProviderRegistry;
	}

	private DepotEntryGroupRel _mockDepotEntryGroupRel() {
		DepotEntryGroupRel depotEntryGroupRel = Mockito.mock(
			DepotEntryGroupRel.class);

		Mockito.when(
			depotEntryGroupRel.getToGroupId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		return depotEntryGroupRel;
	}

	private void _setUpCDNConfiguration() throws Exception {
		Mockito.when(
			_cdnConfiguration.coalesceWindow()
		).thenReturn(
			_COALESCE_WINDOW
		);

		Mockito.when(
			_cdnConfiguration.enabled()
		).thenReturn(
			true
		);

		Mockito.when(
			_cdnConfiguration.namespace()
		).thenReturn(
			_NAMESPACE
		);

		Mockito.when(
			_cdnConfiguration.providerKey()
		).thenReturn(
			_PROVIDER_KEY
		);

		Mockito.when(
			_cdnConfiguration.softPurge()
		).thenReturn(
			true
		);

		Mockito.when(
			_configurationProvider.getCompanyConfiguration(
				CDNConfiguration.class, _COMPANY_ID)
		).thenReturn(
			_cdnConfiguration
		);
	}

	private void _setUpCDNProvider() throws Exception {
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
			_serviceTrackerMap.getService(_PROVIDER_KEY)
		).thenReturn(
			_cdnProvider
		);
	}

	private static final long _COALESCE_WINDOW = RandomTestUtil.randomInt(
		1000, 10000);

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _NAMESPACE = RandomTestUtil.randomString();

	private static final String _PROVIDER_KEY = RandomTestUtil.randomString();

	private final CDNCacheTagsContributor _cdnCacheTagsContributor =
		Mockito.mock(CDNCacheTagsContributor.class);
	private final ServiceTrackerMap<String, List<CDNCacheTagsContributor>>
		_cdnCacheTagsContributorServiceTrackerMap = Mockito.mock(
			ServiceTrackerMap.class);
	private final CDNConfiguration _cdnConfiguration = Mockito.mock(
		CDNConfiguration.class);
	private final CDNProvider _cdnProvider = Mockito.mock(CDNProvider.class);
	private final CDNPurgeManagerImpl _cdnPurgeManagerImpl =
		new CDNPurgeManagerImpl();
	private final ConfigurationProvider _configurationProvider = Mockito.mock(
		ConfigurationProvider.class);
	private final DepotEntryGroupRelLocalService
		_depotEntryGroupRelLocalService = Mockito.mock(
			DepotEntryGroupRelLocalService.class);
	private final DepotEntryLocalService _depotEntryLocalService = Mockito.mock(
		DepotEntryLocalService.class);
	private final GroupLocalService _groupLocalService = Mockito.mock(
		GroupLocalService.class);
	private final ScheduledExecutorService _scheduledExecutorService =
		Mockito.mock(ScheduledExecutorService.class);
	private final ServiceTrackerMap<String, CDNProvider> _serviceTrackerMap =
		Mockito.mock(ServiceTrackerMap.class);

}