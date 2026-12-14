/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.list.constants.AssetListEntryTypeConstants;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.model.AssetListEntryAudienceEntryRel;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalService;
import com.liferay.audiences.model.AudiencesEntry;
import com.liferay.audiences.service.AudiencesEntryLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.test.util.SegmentsTestUtil;

import jakarta.portlet.ResourceRequest;
import jakarta.portlet.ResourceResponse;

import java.io.ByteArrayOutputStream;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Víctor Galán
 */
@RunWith(Arquillian.class)
public class GetCollectionVariationsMVCResourceCommandTest {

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

		_assetListEntry = _addAssetListEntry();
	}

	@FeatureFlags(
		featureFlags = {
			@FeatureFlag("LPD-109242"),
			@FeatureFlag(enable = false, value = "LPD-78863")
		}
	)
	@Test
	public void testDoServeResource() throws Exception {
		_testDoServeResourceWithAudienceVariations();
		_testDoServeResourceWithoutAudienceVariations();
	}

	@FeatureFlag(enable = false, value = "LPD-109242")
	@Test
	public void testDoServeResourceWithSegmentsVariations() throws Exception {
		AudiencesEntry audiencesEntry = _addAudiencesEntry();

		_addAssetListEntryAudienceEntryRel(
			audiencesEntry.getExternalReferenceCode(), 0);

		SegmentsEntry segmentsEntry = _addAssetListEntrySegmentsEntryRel();

		JSONArray jsonArray = _getCollectionVariationsJSONArray();

		Assert.assertEquals(
			SegmentsEntryConstants.getDefaultSegmentsEntryName(LocaleUtil.US),
			jsonArray.getString(0));
		Assert.assertEquals(
			segmentsEntry.getName(LocaleUtil.US), jsonArray.getString(1));

		Assert.assertEquals(2, jsonArray.length());
	}

	@FeatureFlags(
		featureFlags = {@FeatureFlag("LPD-109242"), @FeatureFlag("LPD-78863")}
	)
	@Test
	public void testDoServeResourceWithSegmentsVariationsAndAudienceVariationsFeatureFlag()
		throws Exception {

		AudiencesEntry audiencesEntry = _addAudiencesEntry();

		_addAssetListEntryAudienceEntryRel(
			audiencesEntry.getExternalReferenceCode(), 0);

		SegmentsEntry segmentsEntry = _addAssetListEntrySegmentsEntryRel();

		JSONArray jsonArray = _getCollectionVariationsJSONArray();

		Assert.assertEquals(
			SegmentsEntryConstants.getDefaultSegmentsEntryName(LocaleUtil.US),
			jsonArray.getString(0));
		Assert.assertEquals(
			segmentsEntry.getName(LocaleUtil.US), jsonArray.getString(1));

		Assert.assertEquals(2, jsonArray.length());
	}

	@Test
	@TestInfo("LPD-117790")
	public void testDoServeResourceWithoutViewPermission() throws Exception {
		AudiencesEntry audiencesEntry = _addAudiencesEntry();

		_addAssetListEntryAudienceEntryRel(
			audiencesEntry.getExternalReferenceCode(), 0);

		_addAssetListEntrySegmentsEntryRel();

		JSONArray jsonArray = _getCollectionVariationsJSONArray();

		Assert.assertEquals(2, jsonArray.length());

		_removeResourcePermission(
			_assetListEntry, RoleConstants.GUEST, RoleConstants.SITE_MEMBER);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupUser(_group, RoleConstants.SITE_MEMBER))) {

			jsonArray = _getCollectionVariationsJSONArray();

			Assert.assertEquals(0, jsonArray.length());
		}
	}

	private AssetListEntry _addAssetListEntry() throws Exception {
		return _assetListEntryLocalService.addAssetListEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(),
			AssetListEntryTypeConstants.TYPE_MANUAL, _serviceContext);
	}

	private AssetListEntryAudienceEntryRel _addAssetListEntryAudienceEntryRel(
			String audienceEntryERC, int priority)
		throws Exception {

		return _assetListEntryAudienceEntryRelLocalService.
			addAssetListEntryAudienceEntryRel(
				TestPropsValues.getUserId(), _group.getGroupId(), true,
				_assetListEntry.getAssetListEntryId(), audienceEntryERC,
				priority, StringPool.BLANK, _serviceContext);
	}

	private SegmentsEntry _addAssetListEntrySegmentsEntryRel()
		throws Exception {

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			_group.getGroupId());

		_assetListEntrySegmentsEntryRelLocalService.
			addAssetListEntrySegmentsEntryRel(
				TestPropsValues.getUserId(), _group.getGroupId(),
				_assetListEntry.getAssetListEntryId(),
				segmentsEntry.getSegmentsEntryId(), StringPool.BLANK,
				_serviceContext);

		return segmentsEntry;
	}

	private AudiencesEntry _addAudiencesEntry() throws Exception {
		return _audiencesEntryLocalService.addAudiencesEntry(
			null, TestPropsValues.getUserId(), StringPool.BLANK,
			RandomTestUtil.randomString(), null);
	}

	private JSONArray _getCollectionVariationsJSONArray() throws Exception {
		MockLiferayResourceRequest resourceRequest =
			new MockLiferayResourceRequest();

		resourceRequest.addParameter(
			"classPK", String.valueOf(_assetListEntry.getAssetListEntryId()));

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.US);
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());

		resourceRequest.setAttribute(WebKeys.THEME_DISPLAY, themeDisplay);

		MockLiferayResourceResponse resourceResponse =
			new MockLiferayResourceResponse();

		ReflectionTestUtil.invoke(
			_mvcResourceCommand, "doServeResource",
			new Class<?>[] {ResourceRequest.class, ResourceResponse.class},
			resourceRequest, resourceResponse);

		ByteArrayOutputStream byteArrayOutputStream =
			(ByteArrayOutputStream)resourceResponse.getPortletOutputStream();

		return JSONFactoryUtil.createJSONArray(
			byteArrayOutputStream.toString());
	}

	private void _removeResourcePermission(
			AssetListEntry assetListEntry, String... roleNames)
		throws Exception {

		for (String roleName : roleNames) {
			Role role = _roleLocalService.getRole(
				_group.getCompanyId(), roleName);

			_resourcePermissionLocalService.removeResourcePermission(
				_group.getCompanyId(), AssetListEntry.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(assetListEntry.getAssetListEntryId()),
				role.getRoleId(), ActionKeys.VIEW);
		}
	}

	private void _testDoServeResourceWithAudienceVariations() throws Exception {
		AudiencesEntry audiencesEntry1 = _addAudiencesEntry();

		AudiencesEntry audiencesEntry2 = _addAudiencesEntry();

		_addAssetListEntryAudienceEntryRel(
			audiencesEntry2.getExternalReferenceCode(), 1);

		_addAssetListEntryAudienceEntryRel(
			audiencesEntry1.getExternalReferenceCode(), 0);

		AudiencesEntry audiencesEntry3 = _addAudiencesEntry();

		AssetListEntryAudienceEntryRel assetListEntryAudienceEntryRel =
			_addAssetListEntryAudienceEntryRel(
				audiencesEntry3.getExternalReferenceCode(), 2);

		String audienceEntryERC = RandomTestUtil.randomString();

		assetListEntryAudienceEntryRel.setAudienceEntryERC(audienceEntryERC);

		_assetListEntryAudienceEntryRelLocalService.
			updateAssetListEntryAudienceEntryRel(
				assetListEntryAudienceEntryRel);

		AudiencesEntry audiencesEntry4 = _addAudiencesEntry();

		_addAssetListEntryAudienceEntryRel(
			audiencesEntry4.getExternalReferenceCode(), 3);

		_assetListEntryAudienceEntryRelLocalService.
			updateAssetListEntryAudienceEntryRel(
				_assetListEntry.getAssetListEntryId(),
				audiencesEntry4.getExternalReferenceCode(), false);

		JSONArray jsonArray = _getCollectionVariationsJSONArray();

		Assert.assertEquals(audiencesEntry1.getName(), jsonArray.getString(0));
		Assert.assertEquals(audiencesEntry2.getName(), jsonArray.getString(1));
		Assert.assertEquals(audienceEntryERC, jsonArray.getString(2));
		Assert.assertEquals(
			SegmentsEntryConstants.getDefaultSegmentsEntryName(LocaleUtil.US),
			jsonArray.getString(3));

		Assert.assertEquals(4, jsonArray.length());
	}

	private void _testDoServeResourceWithoutAudienceVariations()
		throws Exception {

		_assetListEntry = _addAssetListEntry();

		_addAssetListEntrySegmentsEntryRel();

		JSONArray jsonArray = _getCollectionVariationsJSONArray();

		Assert.assertEquals(0, jsonArray.length());
	}

	private AssetListEntry _assetListEntry;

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
		filter = "mvc.command.name=/layout_content_page_editor/get_collection_variations"
	)
	private MVCResourceCommand _mvcResourceCommand;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	private ServiceContext _serviceContext;

}