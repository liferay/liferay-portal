/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.list.constants.AssetListEntryTypeConstants;
import com.liferay.asset.list.constants.AssetListPortletKeys;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.model.AssetListEntryAssetEntryRel;
import com.liferay.asset.list.model.AssetListEntryAudienceEntryRel;
import com.liferay.asset.list.service.AssetListEntryAssetEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalService;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.asset.test.util.asset.renderer.factory.TestAssetRendererFactory;
import com.liferay.audiences.model.AudiencesEntry;
import com.liferay.audiences.service.AudiencesEntryLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.Sync;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.test.util.SegmentsTestUtil;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Víctor Galán
 */
@FeatureFlags(
	featureFlags = {
		@FeatureFlag("LPD-109242"),
		@FeatureFlag(enable = false, value = "LPD-78863")
	}
)
@RunWith(Arquillian.class)
@Sync
public class CopyAssetListEntrySegmentsEntryRelMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_group.getGroupId(), TestPropsValues.getUserId());
	}

	@Test
	public void testDoProcessAction() throws Exception {
		_testDoProcessActionWithDynamicAssetListEntry();
		_testDoProcessActionWithExistingAssetListEntryAudienceEntryRel();
		_testDoProcessActionWithManualAssetListEntry();
	}

	private AssetEntry _addAssetEntry() {
		return AssetTestUtil.addAssetEntry(
			_group.getGroupId(), null,
			TestAssetRendererFactory.class.getName());
	}

	private AudiencesEntry _addAudiencesEntry() throws Exception {
		return _audiencesEntryLocalService.addAudiencesEntry(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			"{\"conjunction\": \"AND\", \"rules\": []}",
			RandomTestUtil.randomString(), new String[0]);
	}

	private ThemeDisplay _getThemeDisplay() throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group.getCompanyId()));

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		themeDisplay.setLayout(layout);
		themeDisplay.setLayoutSet(layout.getLayoutSet());
		themeDisplay.setLayoutTypePortlet(
			(LayoutTypePortlet)layout.getLayoutType());

		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		return themeDisplay;
	}

	private String _getTypeSettings() {
		return UnicodePropertiesBuilder.put(
			"anyAssetType",
			PortalUtil.getClassNameId(RandomTestUtil.randomString())
		).buildString();
	}

	private void _processAction(
			AssetListEntry assetListEntry, String audienceEntryERC,
			long segmentsEntryId)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(
			"assetListEntryId",
			String.valueOf(assetListEntry.getAssetListEntryId()));
		mockLiferayPortletActionRequest.addParameter(
			"audienceEntryERC", audienceEntryERC);
		mockLiferayPortletActionRequest.addParameter(
			"segmentsEntryId", String.valueOf(segmentsEntryId));
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.PORTLET_ID, AssetListPortletKeys.ASSET_LIST);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay());

		ReflectionTestUtil.invoke(
			_mvcActionCommand, "doProcessAction",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());
	}

	private void _testDoProcessActionWithDynamicAssetListEntry()
		throws Exception {

		AssetListEntry assetListEntry =
			_assetListEntryLocalService.addDynamicAssetListEntry(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				_group.getGroupId(), RandomTestUtil.randomString(),
				_getTypeSettings(), _serviceContext);

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		long segmentsEntryId = segmentsEntry.getSegmentsEntryId();

		String typeSettings = _getTypeSettings();

		_assetListEntryLocalService.updateAssetListEntry(
			assetListEntry.getAssetListEntryId(), segmentsEntryId, typeSettings,
			_serviceContext);

		AudiencesEntry audiencesEntry = _addAudiencesEntry();

		_processAction(
			assetListEntry, audiencesEntry.getExternalReferenceCode(),
			segmentsEntryId);

		AssetListEntryAudienceEntryRel assetListEntryAudienceEntryRel =
			_assetListEntryAudienceEntryRelLocalService.
				fetchAssetListEntryAudienceEntryRel(
					assetListEntry.getAssetListEntryId(),
					audiencesEntry.getExternalReferenceCode());

		Assert.assertEquals(
			typeSettings, assetListEntryAudienceEntryRel.getTypeSettings());

		Assert.assertNotNull(
			_assetListEntrySegmentsEntryRelLocalService.
				fetchAssetListEntrySegmentsEntryRel(
					assetListEntry.getAssetListEntryId(), segmentsEntryId));
	}

	private void _testDoProcessActionWithExistingAssetListEntryAudienceEntryRel()
		throws Exception {

		AssetListEntry assetListEntry =
			_assetListEntryLocalService.addDynamicAssetListEntry(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				_group.getGroupId(), RandomTestUtil.randomString(),
				_getTypeSettings(), _serviceContext);

		AudiencesEntry audiencesEntry = _addAudiencesEntry();
		String audienceTypeSettings = _getTypeSettings();

		_assetListEntryLocalService.updateAssetListEntry(
			assetListEntry.getAssetListEntryId(),
			audiencesEntry.getExternalReferenceCode(), audienceTypeSettings,
			_serviceContext);

		long segmentsEntryId = RandomTestUtil.randomLong();

		_assetListEntryLocalService.updateAssetListEntry(
			assetListEntry.getAssetListEntryId(), segmentsEntryId,
			_getTypeSettings(), _serviceContext);

		_processAction(
			assetListEntry, audiencesEntry.getExternalReferenceCode(),
			segmentsEntryId);

		AssetListEntryAudienceEntryRel assetListEntryAudienceEntryRel =
			_assetListEntryAudienceEntryRelLocalService.
				fetchAssetListEntryAudienceEntryRel(
					assetListEntry.getAssetListEntryId(),
					audiencesEntry.getExternalReferenceCode());

		Assert.assertEquals(
			audienceTypeSettings,
			assetListEntryAudienceEntryRel.getTypeSettings());

		Assert.assertNotNull(
			_assetListEntrySegmentsEntryRelLocalService.
				fetchAssetListEntrySegmentsEntryRel(
					assetListEntry.getAssetListEntryId(), segmentsEntryId));
	}

	private void _testDoProcessActionWithManualAssetListEntry()
		throws Exception {

		AssetListEntry assetListEntry =
			_assetListEntryLocalService.addAssetListEntry(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				_group.getGroupId(), RandomTestUtil.randomString(),
				AssetListEntryTypeConstants.TYPE_MANUAL, null, _serviceContext);

		AssetEntry assetEntry1 = _addAssetEntry();
		AssetEntry assetEntry2 = _addAssetEntry();

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		long segmentsEntryId = segmentsEntry.getSegmentsEntryId();

		_assetListEntryLocalService.addAssetEntrySelections(
			assetListEntry.getAssetListEntryId(),
			new long[] {assetEntry2.getEntryId(), assetEntry1.getEntryId()},
			segmentsEntryId, _serviceContext);

		AudiencesEntry audiencesEntry = _addAudiencesEntry();

		_processAction(
			assetListEntry, audiencesEntry.getExternalReferenceCode(),
			segmentsEntryId);

		Assert.assertArrayEquals(
			new long[] {assetEntry2.getEntryId(), assetEntry1.getEntryId()},
			TransformUtil.transformToLongArray(
				_assetListEntryAssetEntryRelLocalService.
					getAssetListEntryAssetEntryRels(
						assetListEntry.getAssetListEntryId(),
						audiencesEntry.getExternalReferenceCode(),
						SegmentsEntryConstants.ID_DEFAULT, QueryUtil.ALL_POS,
						QueryUtil.ALL_POS),
				AssetListEntryAssetEntryRel::getAssetEntryId));

		Assert.assertEquals(
			2,
			_assetListEntryAssetEntryRelLocalService.
				getAssetListEntryAssetEntryRelsCount(
					assetListEntry.getAssetListEntryId(), StringPool.BLANK,
					segmentsEntryId));
		Assert.assertNotNull(
			_assetListEntrySegmentsEntryRelLocalService.
				fetchAssetListEntrySegmentsEntryRel(
					assetListEntry.getAssetListEntryId(), segmentsEntryId));
	}

	@Inject
	private AssetListEntryAssetEntryRelLocalService
		_assetListEntryAssetEntryRelLocalService;

	@Inject
	private AssetListEntryAudienceEntryRelLocalService
		_assetListEntryAudienceEntryRelLocalService;

	@Inject
	private AssetListEntryLocalService _assetListEntryLocalService;

	@Inject
	private AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService;

	@Inject
	private AudiencesEntryLocalService _audiencesEntryLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	private Group _group;

	@Inject(
		filter = "mvc.command.name=/asset_list/copy_asset_list_entry_segments_entry_rel"
	)
	private MVCActionCommand _mvcActionCommand;

	private ServiceContext _serviceContext;

}