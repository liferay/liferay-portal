/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.categories.admin.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.display.page.constants.AssetDisplayPageConstants;
import com.liferay.asset.display.page.model.AssetDisplayPageEntry;
import com.liferay.asset.display.page.service.AssetDisplayPageEntryLocalService;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletException;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class SetAssetCategoryDisplayPageTemplateMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group1 = GroupTestUtil.addGroup();
		_group2 = GroupTestUtil.addGroup();
	}

	@Test
	@TestInfo("LPD-121526")
	public void testProcessAction() throws Exception {

		// With permission

		User user = UserTestUtil.addGroupAdminUser(_group1);

		AssetCategory assetCategory = _addAssetCategory(_group1);

		_mvcActionCommand.processAction(
			_getMockLiferayPortletActionRequest(user, assetCategory),
			new MockLiferayPortletActionResponse());

		Assert.assertNotNull(_fetchAssetDisplayPageEntry(assetCategory));

		// Without permission

		AssetCategory group1AssetCategory = _addAssetCategory(_group1);
		AssetCategory group2AssetCategory = _addAssetCategory(_group2);

		AssertUtils.assertFailure(
			PortletException.class,
			StringBundler.concat(
				PrincipalException.MustHavePermission.class.getName(),
				": User ", user.getUserId(), " must have UPDATE permission ",
				"for ", AssetCategory.class.getName(), " ",
				group2AssetCategory.getCategoryId()),
			() -> _mvcActionCommand.processAction(
				_getMockLiferayPortletActionRequest(
					user, group1AssetCategory, group2AssetCategory),
				new MockLiferayPortletActionResponse()));

		Assert.assertNull(_fetchAssetDisplayPageEntry(group1AssetCategory));
		Assert.assertNull(_fetchAssetDisplayPageEntry(group2AssetCategory));

		_assertModifiedDate(group1AssetCategory);
		_assertModifiedDate(group2AssetCategory);
	}

	private AssetCategory _addAssetCategory(Group group) throws Exception {
		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			group.getGroupId());

		AssetCategory assetCategory = AssetTestUtil.addCategory(
			group.getGroupId(), assetVocabulary.getVocabularyId());

		return _assetCategoryLocalService.getCategory(
			assetCategory.getCategoryId());
	}

	private void _assertModifiedDate(AssetCategory assetCategory)
		throws Exception {

		AssetCategory persistedAssetCategory =
			_assetCategoryLocalService.getCategory(
				assetCategory.getCategoryId());

		Assert.assertEquals(
			assetCategory.getModifiedDate(),
			persistedAssetCategory.getModifiedDate());
	}

	private AssetDisplayPageEntry _fetchAssetDisplayPageEntry(
		AssetCategory assetCategory) {

		return _assetDisplayPageEntryLocalService.fetchAssetDisplayPageEntry(
			_group1.getGroupId(),
			_portal.getClassNameId(AssetCategory.class.getName()),
			assetCategory.getCategoryId());
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
			User user, AssetCategory... assetCategories)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		for (AssetCategory assetCategory : assetCategories) {
			mockLiferayPortletActionRequest.addParameter(
				"categoryIds", String.valueOf(assetCategory.getCategoryId()));
		}

		mockLiferayPortletActionRequest.addParameter(
			"displayPageType",
			String.valueOf(AssetDisplayPageConstants.TYPE_NONE));

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group1.getCompanyId()));
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setScopeGroupId(_group1.getGroupId());
		themeDisplay.setUser(user);

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockLiferayPortletActionRequest;
	}

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetDisplayPageEntryLocalService
		_assetDisplayPageEntryLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group1;

	@DeleteAfterTestRun
	private Group _group2;

	@Inject(
		filter = "mvc.command.name=/asset_categories_admin/set_asset_category_display_page_template"
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private Portal _portal;

}