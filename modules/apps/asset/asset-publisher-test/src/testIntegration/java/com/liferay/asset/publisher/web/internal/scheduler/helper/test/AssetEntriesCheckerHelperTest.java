/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.publisher.web.internal.scheduler.helper.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.list.asset.entry.provider.AssetListAssetEntryProvider;
import com.liferay.asset.list.constants.AssetListEntryTypeConstants;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.model.AssetListEntrySegmentsEntryRel;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalService;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.asset.publisher.test.util.AssetPublisherTestUtil;
import com.liferay.asset.publisher.util.AssetPublisherHelper;
import com.liferay.asset.util.AssetHelper;
import com.liferay.audiences.model.AudiencesEntry;
import com.liferay.audiences.service.AudiencesEntryLocalService;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.blogs.service.BlogsEntryLocalService;
import com.liferay.info.collection.provider.CollectionQuery;
import com.liferay.info.collection.provider.InfoCollectionProvider;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.pagination.InfoPage;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.configuration.provider.SegmentsConfigurationProvider;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.test.util.SegmentsTestUtil;

import jakarta.portlet.PortletPreferences;

import java.lang.reflect.Constructor;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author István András Dézsi
 * @author Roberto Díaz
 */
@RunWith(Arquillian.class)
public class AssetEntriesCheckerHelperTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_layout = LayoutTestUtil.addTypePortletLayout(_group.getGroupId());

		_portletId = LayoutTestUtil.addPortletToLayout(
			_layout, AssetPublisherPortletKeys.ASSET_PUBLISHER);

		_setUpAssetEntriesCheckerHelper();
	}

	@Test
	public void testGetAssetEntriesFromAssetListSelectionAssetPublisher()
		throws Exception {

		AssetEntry assetEntry1 = _addAssetEntry();
		AssetEntry assetEntry2 = _addAssetEntry();

		_setAssetListSelectionStylePreference(assetEntry1, assetEntry2);

		_assertAssetEntries(
			Arrays.asList(assetEntry1, assetEntry2),
			ReflectionTestUtil.invoke(
				_assetEntriesCheckerHelper, "_getAssetEntries",
				new Class<?>[] {PortletPreferences.class, Layout.class},
				LayoutTestUtil.getPortletPreferences(_layout, _portletId),
				_layout));
	}

	@FeatureFlag(enable = false, value = "LPD-109242")
	@Test
	public void testGetAssetEntriesFromAssetListSelectionAssetPublisherWithVariationsWhenFeatureFlagIsDisabled()
		throws Exception {

		AssetEntry assetEntry = _addAssetEntry();

		_setAssetListSelectionStylePreference(
			_addAssetEntry(), _addAssetEntry(), assetEntry);

		_assertAssetEntries(
			Arrays.asList(assetEntry),
			ReflectionTestUtil.invoke(
				_assetEntriesCheckerHelper, "_getAssetEntries",
				new Class<?>[] {PortletPreferences.class, Layout.class},
				LayoutTestUtil.getPortletPreferences(_layout, _portletId),
				_layout));
	}

	@FeatureFlags(
		featureFlags = {
			@FeatureFlag("LPD-109242"),
			@FeatureFlag(enable = false, value = "LPD-78863")
		}
	)
	@Test
	public void testGetAssetEntriesFromAssetListSelectionAssetPublisherWithVariationsWhenFeatureFlagIsEnabled()
		throws Exception {

		AssetEntry assetEntry = _addAssetEntry();

		_setAssetListSelectionStylePreference(
			assetEntry, _addAssetEntry(), _addAssetEntry());

		_assertAssetEntries(
			Arrays.asList(assetEntry),
			ReflectionTestUtil.invoke(
				_assetEntriesCheckerHelper, "_getAssetEntries",
				new Class<?>[] {PortletPreferences.class, Layout.class},
				LayoutTestUtil.getPortletPreferences(_layout, _portletId),
				_layout));
	}

	@Test
	public void testGetAssetEntriesFromDynamicSelectionAssetPublisher()
		throws Exception {

		_setDynamicSelectionStylePreference();

		_assertAssetEntries(
			Arrays.asList(_addAssetEntry(), _addAssetEntry(), _addAssetEntry()),
			ReflectionTestUtil.invoke(
				_assetEntriesCheckerHelper, "_getAssetEntries",
				new Class<?>[] {PortletPreferences.class, Layout.class},
				LayoutTestUtil.getPortletPreferences(_layout, _portletId),
				_layout));
	}

	@Test
	public void testGetAssetEntriesFromDynamicSelectionAssetPublisherWithoutDynamicSubscriptionLimit()
		throws Exception {

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.asset.publisher.web.internal.configuration." +
						"AssetPublisherWebConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"dynamicSubscriptionLimit", 0
					).build())) {

			_setDynamicSelectionStylePreference();

			_assertAssetEntries(
				Arrays.asList(
					_addAssetEntry(), _addAssetEntry(), _addAssetEntry()),
				ReflectionTestUtil.invoke(
					_assetEntriesCheckerHelper, "_getAssetEntries",
					new Class<?>[] {PortletPreferences.class, Layout.class},
					LayoutTestUtil.getPortletPreferences(_layout, _portletId),
					_layout));
		}
	}

	@Test
	public void testGetAssetEntriesFromInfoCollectionProviderSelectionAssetPublisher()
		throws Exception {

		AssetEntry assetEntry1 = _addAssetEntry();
		AssetEntry assetEntry2 = _addAssetEntry();

		Bundle bundle = FrameworkUtil.getBundle(
			AssetEntriesCheckerHelperTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		TestInfoCollectionProvider testInfoCollectionProvider =
			new TestInfoCollectionProvider(
				Arrays.asList(assetEntry1, assetEntry2));

		ServiceRegistration<InfoCollectionProvider<?>> serviceRegistration =
			bundleContext.registerService(
				(Class<InfoCollectionProvider<?>>)
					(Class<?>)InfoCollectionProvider.class,
				testInfoCollectionProvider, null);

		try {
			_setInfoCollectionProviderSelectionStylePreference(
				TestInfoCollectionProvider.class.getName());

			_assertAssetEntries(
				Arrays.asList(assetEntry1, assetEntry2),
				ReflectionTestUtil.invoke(
					_assetEntriesCheckerHelper, "_getAssetEntries",
					new Class<?>[] {PortletPreferences.class, Layout.class},
					LayoutTestUtil.getPortletPreferences(_layout, _portletId),
					_layout));

			PermissionChecker permissionChecker =
				testInfoCollectionProvider.getPermissionChecker();

			Assert.assertTrue(permissionChecker.isCompanyAdmin());

			ServiceContext serviceContext =
				testInfoCollectionProvider.getServiceContext();

			Assert.assertEquals(
				_layout.getCompanyId(), serviceContext.getCompanyId());
			Assert.assertEquals(
				_layout.getGroupId(), serviceContext.getScopeGroupId());
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	@Test
	public void testGetAssetEntriesFromManualSelectionAssetPublisher()
		throws Exception {

		AssetEntry assetEntry1 = _addAssetEntry();
		AssetEntry assetEntry2 = _addAssetEntry();
		AssetEntry assetEntry3 = _addAssetEntry();
		AssetEntry assetEntry4 = _addAssetEntry();

		_setPortletManualSelectionStylePreference(
			assetEntry1, assetEntry2, assetEntry3, assetEntry4);

		_assertAssetEntries(
			Arrays.asList(assetEntry1, assetEntry2, assetEntry3, assetEntry4),
			ReflectionTestUtil.invoke(
				_assetEntriesCheckerHelper, "_getAssetEntries",
				new Class<?>[] {PortletPreferences.class, Layout.class},
				LayoutTestUtil.getPortletPreferences(_layout, _portletId),
				_layout));
	}

	private AssetEntry _addAssetEntry() throws Exception {
		BlogsEntry blogsEntry = _blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			StringPool.BLANK, StringPool.BLANK, RandomTestUtil.randomString(),
			1, 1, 1965, 0, 0, true, true, null, StringPool.BLANK, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		return _assetEntryLocalService.getEntry(
			_group.getGroupId(), blogsEntry.getUuid());
	}

	private AudiencesEntry _addAudiencesEntry() throws Exception {
		return _audiencesEntryLocalService.addAudiencesEntry(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			"{\"conjunction\": \"AND\", \"rules\": []}",
			RandomTestUtil.randomString(), null);
	}

	private void _assertAssetEntries(
		List<AssetEntry> expectedAssetEntries,
		List<AssetEntry> actualAssetEntries) {

		Assert.assertEquals(
			actualAssetEntries.toString(), expectedAssetEntries.size(),
			actualAssetEntries.size());

		Iterator<AssetEntry> expectedAssetEntriesIterator =
			expectedAssetEntries.iterator();

		while (expectedAssetEntriesIterator.hasNext()) {
			AssetEntry expectedAssetEntry = expectedAssetEntriesIterator.next();

			Assert.assertTrue(
				ListUtil.exists(
					actualAssetEntries,
					actualAssetEntry ->
						Objects.equals(
							expectedAssetEntry.getClassName(),
							actualAssetEntry.getClassName()) &&
						Objects.equals(
							expectedAssetEntry.getClassUuid(),
							actualAssetEntry.getClassUuid())));
		}
	}

	private void _setAssetListSelectionStylePreference(
			AssetEntry... assetEntries)
		throws Exception {

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(_layout, _portletId);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		AssetListEntry assetListEntry =
			_assetListEntryLocalService.addAssetListEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(),
				AssetListEntryTypeConstants.TYPE_MANUAL, serviceContext);

		for (AssetEntry assetEntry : assetEntries) {
			_assetListEntryLocalService.addAssetEntrySelection(
				assetListEntry.getAssetListEntryId(), assetEntry.getEntryId(),
				0, serviceContext);
		}

		portletPreferences.setValue(
			"assetListEntryExternalReferenceCode",
			assetListEntry.getExternalReferenceCode());
		portletPreferences.setValue("selectionStyle", "asset-list");

		portletPreferences.store();
	}

	private void _setAssetListSelectionStylePreference(
			AssetEntry assetEntry, AssetEntry audienceAssetEntry,
			AssetEntry segmentsAssetEntry)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		AssetListEntry assetListEntry =
			_assetListEntryLocalService.addAssetListEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(),
				AssetListEntryTypeConstants.TYPE_MANUAL, serviceContext);

		_assetListEntryLocalService.addAssetEntrySelection(
			assetListEntry.getAssetListEntryId(), assetEntry.getEntryId(),
			SegmentsEntryConstants.ID_DEFAULT, serviceContext);

		AudiencesEntry audiencesEntry = _addAudiencesEntry();

		String audienceEntryERC = audiencesEntry.getExternalReferenceCode();

		_assetListEntryAudienceEntryRelLocalService.
			addAssetListEntryAudienceEntryRel(
				TestPropsValues.getUserId(), _group.getGroupId(), true,
				assetListEntry.getAssetListEntryId(), audienceEntryERC, 0, null,
				serviceContext);

		_assetListEntryLocalService.addAssetEntrySelections(
			assetListEntry.getAssetListEntryId(),
			new long[] {audienceAssetEntry.getEntryId()}, audienceEntryERC,
			serviceContext);

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		_assetListEntryLocalService.addAssetEntrySelection(
			assetListEntry.getAssetListEntryId(),
			segmentsAssetEntry.getEntryId(), segmentsEntry.getSegmentsEntryId(),
			serviceContext);

		AssetListEntrySegmentsEntryRel assetListEntrySegmentsEntryRel =
			_assetListEntrySegmentsEntryRelLocalService.
				fetchAssetListEntrySegmentsEntryRel(
					assetListEntry.getAssetListEntryId(),
					segmentsEntry.getSegmentsEntryId());

		AssetListEntrySegmentsEntryRel defaultAssetListEntrySegmentsEntryRel =
			_assetListEntrySegmentsEntryRelLocalService.
				fetchAssetListEntrySegmentsEntryRel(
					assetListEntry.getAssetListEntryId(),
					SegmentsEntryConstants.ID_DEFAULT);

		_assetListEntrySegmentsEntryRelLocalService.updateVariationsPriority(
			new long[] {
				assetListEntrySegmentsEntryRel.
					getAssetListEntrySegmentsEntryRelId(),
				defaultAssetListEntrySegmentsEntryRel.
					getAssetListEntrySegmentsEntryRelId()
			});

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(_layout, _portletId);

		portletPreferences.setValue(
			"assetListEntryExternalReferenceCode",
			assetListEntry.getExternalReferenceCode());
		portletPreferences.setValue("selectionStyle", "asset-list");

		portletPreferences.store();
	}

	private void _setDynamicSelectionStylePreference() throws Exception {
		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(_layout, _portletId);

		portletPreferences.setValue("selectionStyle", "dynamic");

		portletPreferences.store();
	}

	private void _setInfoCollectionProviderSelectionStylePreference(
			String infoListProviderKey)
		throws Exception {

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(_layout, _portletId);

		portletPreferences.setValue("infoListProviderKey", infoListProviderKey);
		portletPreferences.setValue("selectionStyle", "asset-list");

		portletPreferences.store();
	}

	private void _setPortletManualSelectionStylePreference(
			AssetEntry... assetEntries)
		throws Exception {

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(_layout, _portletId);

		portletPreferences.setValue("selectionStyle", "manual");

		String[] assetEntryXmls = portletPreferences.getValues(
			"assetEntryXml", new String[0]);

		for (AssetEntry assetEntry : assetEntries) {
			String assetEntryXml = AssetPublisherTestUtil.getAssetEntryXml(
				assetEntry);

			if (ArrayUtil.contains(assetEntryXmls, assetEntryXml)) {
				continue;
			}

			assetEntryXmls = ArrayUtil.append(assetEntryXmls, assetEntryXml);
		}

		portletPreferences.setValues("assetEntryXml", assetEntryXmls);

		portletPreferences.store();
	}

	private void _setUpAssetEntriesCheckerHelper() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(
			_assetPublisherHelper.getClass());

		Class<?> clazz = bundle.loadClass(
			"com.liferay.asset.publisher.web.internal.scheduler.helper." +
				"AssetEntriesCheckerHelper");

		Constructor<?> constructor = clazz.getConstructor();

		_assetEntriesCheckerHelper = constructor.newInstance();

		ReflectionTestUtil.setFieldValue(
			_assetEntriesCheckerHelper, "_assetEntryLocalService",
			_assetEntryLocalService);
		ReflectionTestUtil.setFieldValue(
			_assetEntriesCheckerHelper, "_assetHelper", _assetHelper);
		ReflectionTestUtil.setFieldValue(
			_assetEntriesCheckerHelper, "_assetListAssetEntryProvider",
			_assetListAssetEntryProvider);
		ReflectionTestUtil.setFieldValue(
			_assetEntriesCheckerHelper,
			"_assetListEntrySegmentsEntryRelLocalService",
			_assetListEntrySegmentsEntryRelLocalService);
		ReflectionTestUtil.setFieldValue(
			_assetEntriesCheckerHelper, "_assetPublisherHelper",
			_assetPublisherHelper);
		ReflectionTestUtil.setFieldValue(
			_assetEntriesCheckerHelper, "_configurationProvider",
			_configurationProvider);
		ReflectionTestUtil.setFieldValue(
			_assetEntriesCheckerHelper, "_groupLocalService",
			_groupLocalService);
		ReflectionTestUtil.setFieldValue(
			_assetEntriesCheckerHelper, "_infoItemServiceRegistry",
			_infoItemServiceRegistry);
		ReflectionTestUtil.setFieldValue(
			_assetEntriesCheckerHelper, "_roleLocalService", _roleLocalService);
		ReflectionTestUtil.setFieldValue(
			_assetEntriesCheckerHelper, "_segmentsConfigurationProvider",
			_segmentsConfigurationProvider);
		ReflectionTestUtil.setFieldValue(
			_assetEntriesCheckerHelper, "_userLocalService", _userLocalService);
	}

	private Object _assetEntriesCheckerHelper;

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private AssetHelper _assetHelper;

	@Inject
	private AssetListAssetEntryProvider _assetListAssetEntryProvider;

	@Inject
	private AssetListEntryAudienceEntryRelLocalService
		_assetListEntryAudienceEntryRelLocalService;

	@Inject
	private AssetListEntryLocalService _assetListEntryLocalService;

	@Inject
	private AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService;

	@Inject
	private AssetPublisherHelper _assetPublisherHelper;

	@Inject
	private AudiencesEntryLocalService _audiencesEntryLocalService;

	@Inject
	private BlogsEntryLocalService _blogsEntryLocalService;

	@Inject
	private ConfigurationProvider _configurationProvider;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	private Layout _layout;
	private String _portletId;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SegmentsConfigurationProvider _segmentsConfigurationProvider;

	@Inject
	private UserLocalService _userLocalService;

	private static class TestInfoCollectionProvider
		implements InfoCollectionProvider<AssetEntry> {

		public TestInfoCollectionProvider(List<AssetEntry> assetEntries) {
			_assetEntries = assetEntries;
		}

		@Override
		public InfoPage<AssetEntry> getCollectionInfoPage(
			CollectionQuery collectionQuery) {

			_permissionChecker = PermissionThreadLocal.getPermissionChecker();
			_serviceContext = ServiceContextThreadLocal.getServiceContext();

			return InfoPage.of(_assetEntries);
		}

		@Override
		public String getLabel(Locale locale) {
			return StringPool.BLANK;
		}

		public PermissionChecker getPermissionChecker() {
			return _permissionChecker;
		}

		public ServiceContext getServiceContext() {
			return _serviceContext;
		}

		private final List<AssetEntry> _assetEntries;
		private PermissionChecker _permissionChecker;
		private ServiceContext _serviceContext;

	}

}