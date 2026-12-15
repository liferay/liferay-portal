/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.admin.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.constants.DDMStructureConstants;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.service.DDMStructureLocalService;
import com.liferay.dynamic.data.mapping.storage.StorageType;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.dynamic.data.mapping.util.DDMUtil;
import com.liferay.journal.model.JournalArticle;
import com.liferay.layout.page.template.constants.LayoutPageTemplateCollectionTypeConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateCollection;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.portal.kernel.dao.search.SearchContainer;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCPortlet;
import com.liferay.portal.kernel.portlet.bridges.mvc.constants.MVCRenderConstants;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portlet.test.MockLiferayPortletContext;

import jakarta.portlet.Portlet;

import java.util.Collections;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class DisplayPageDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		DDMForm ddmForm = DDMStructureTestUtil.getSampleDDMForm();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		_ddmStructureLocalService.addStructure(
			null, TestPropsValues.getUserId(), _group.getGroupId(), 0,
			_portal.getClassNameId(JournalArticle.class), null,
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()
			).build(),
			null, ddmForm, DDMUtil.getDefaultDDMFormLayout(ddmForm),
			StorageType.DEFAULT.toString(), DDMStructureConstants.TYPE_DEFAULT,
			serviceContext);
	}

	@Test
	@TestInfo("LPS-192722")
	public void testCannotViewContentTypeAsUserWithViewPermission()
		throws Exception {

		JSONArray mappingTypesJSONArray = ReflectionTestUtil.invoke(
			_getDisplayPageDisplayContext(), "getMappingTypesJSONArray",
			new Class<?>[0]);

		JSONArray mappingSubtypesJSONArray = _getMappingSubtypesJSONArray(
			mappingTypesJSONArray);

		Assert.assertEquals(2, mappingSubtypesJSONArray.length());
	}

	@Test
	@TestInfo("LPS-192722")
	public void testCannotViewContentTypeAsUserWithoutViewPermission()
		throws Exception {

		User user = UserTestUtil.addUser(_group.getGroupId());

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(user));

			JSONArray mappingTypesJSONArray = ReflectionTestUtil.invoke(
				_getDisplayPageDisplayContext(), "getMappingTypesJSONArray",
				new Class<?>[0]);

			JSONArray mappingSubtypesJSONArray = _getMappingSubtypesJSONArray(
				mappingTypesJSONArray);

			Assert.assertEquals(1, mappingSubtypesJSONArray.length());
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}
	}

	@Test
	@TestInfo("LPD-122286")
	public void testGetDisplayPagesSearchContainerFromFolderIncludesTemplatesOutsideTheFolder()
		throws Exception {

		LayoutPageTemplateCollection layoutPageTemplateCollection =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateCollection(
				_group.getGroupId(),
				LayoutPageTemplateCollectionTypeConstants.DISPLAY_PAGE);

		String keywords = RandomTestUtil.randomString();

		_addDisplayPageLayoutPageTemplateEntry(0, keywords + "1");
		_addDisplayPageLayoutPageTemplateEntry(
			layoutPageTemplateCollection.getLayoutPageTemplateCollectionId(),
			keywords + "2");

		SearchContainer<?> searchContainer = ReflectionTestUtil.invoke(
			_getDisplayPageDisplayContext(
				HashMapBuilder.put(
					"keywords", keywords
				).put(
					"layoutPageTemplateCollectionId",
					String.valueOf(
						layoutPageTemplateCollection.
							getLayoutPageTemplateCollectionId())
				).build()),
			"getDisplayPagesSearchContainer", new Class<?>[0]);

		Assert.assertEquals(2, searchContainer.getTotal());
	}

	private void _addDisplayPageLayoutPageTemplateEntry(
			long layoutPageTemplateCollectionId, String name)
		throws Exception {

		_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			layoutPageTemplateCollectionId, null, name,
			LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private Object _getDisplayPageDisplayContext() throws Exception {
		return _getDisplayPageDisplayContext(Collections.emptyMap());
	}

	private Object _getDisplayPageDisplayContext(Map<String, String> parameters)
		throws Exception {

		MVCPortlet mvcPortlet = (MVCPortlet)_portlet;

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		String path = "/view.jsp";

		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX + path,
			new MockLiferayPortletContext(path));

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay());
		mockLiferayPortletRenderRequest.setParameter("mvcPath", path);

		for (Map.Entry<String, String> entry : parameters.entrySet()) {
			mockLiferayPortletRenderRequest.setParameter(
				entry.getKey(), entry.getValue());
		}

		mvcPortlet.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return mockLiferayPortletRenderRequest.getAttribute(
			"com.liferay.layout.page.template.admin.web.internal.display." +
				"context.DisplayPageDisplayContext");
	}

	private JSONArray _getMappingSubtypesJSONArray(
		JSONArray mappingTypesJSONArray) {

		for (int i = 0; i < mappingTypesJSONArray.length(); i++) {
			JSONObject mappingTypeJSONObject =
				mappingTypesJSONArray.getJSONObject(i);

			if (_portal.getClassNameId(JournalArticle.class) ==
					mappingTypeJSONObject.getLong("id")) {

				return mappingTypeJSONObject.getJSONArray("subtypes");
			}
		}

		return JSONFactoryUtil.createJSONArray();
	}

	private ThemeDisplay _getThemeDisplay() throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.getSiteDefault());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		return themeDisplay;
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DDMStructureLocalService _ddmStructureLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private Portal _portal;

	@Inject(
		filter = "component.name=com.liferay.layout.page.template.admin.web.internal.portlet.LayoutPageTemplatesPortlet"
	)
	private Portlet _portlet;

}