/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.exportimport.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationParameterMapFactory;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationSettingsMapFactory;
import com.liferay.exportimport.kernel.configuration.constants.ExportImportConfigurationConstants;
import com.liferay.exportimport.kernel.lar.PortletDataHandlerKeys;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalService;
import com.liferay.exportimport.kernel.service.ExportImportLocalService;
import com.liferay.friendly.url.constants.FriendlyURLEntryConstants;
import com.liferay.friendly.url.model.FriendlyURLEntry;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.layout.friendly.url.LayoutFriendlyURLEntryHelper;
import com.liferay.layout.page.template.constants.LayoutPageTemplateCollectionTypeConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateCollection;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateCollectionLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.test.constants.LayoutPortletKeys;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.FriendlyURLNormalizerUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.sites.kernel.util.Sites;

import java.io.File;
import java.io.Serializable;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lourdes Fernández Besada
 */
@RunWith(Arquillian.class)
public class ExportImportLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testExportImportLayoutsCreatedFromLayoutPrototypeWithSameName()
		throws Exception {

		Group group1 = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				group1, TestPropsValues.getUserId());

		LayoutPageTemplateCollection layoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), group1.getGroupId(),
					LayoutPageTemplateConstants.
						PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
					null, RandomTestUtil.randomString(), StringPool.BLANK,
					LayoutPageTemplateCollectionTypeConstants.BASIC,
					serviceContext);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, serviceContext.getUserId(),
				serviceContext.getScopeGroupId(),
				layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE, 0,
				WorkflowConstants.STATUS_APPROVED, serviceContext);

		Layout templateLayout = LayoutLocalServiceUtil.getLayout(
			layoutPageTemplateEntry.getPlid());

		LayoutTestUtil.addPortletToLayout(
			templateLayout, LayoutPortletKeys.LAYOUT_TEST_PORTLET);

		serviceContext.setAttribute(
			"portletLayoutPageTemplateEntryERC",
			layoutPageTemplateEntry.getExternalReferenceCode());

		String layoutName = RandomTestUtil.randomString();

		_addLayoutFromLayoutPrototypeAndChangeFriendlyURL(
			group1, layoutName, serviceContext);

		_addLayoutFromLayoutPrototypeAndChangeFriendlyURL(
			group1, layoutName, serviceContext);

		long[] layoutIds = ListUtil.toLongArray(
			_layoutLocalService.getLayouts(group1.getGroupId(), false),
			Layout::getLayoutId);

		Map<String, Serializable> exportLayoutSettingsMap =
			_exportImportConfigurationSettingsMapFactory.
				buildExportLayoutSettingsMap(
					TestPropsValues.getUser(), group1.getGroupId(), false,
					layoutIds, _getExportParameterMap());

		_exportImportConfiguration =
			_exportImportConfigurationLocalService.
				addDraftExportImportConfiguration(
					TestPropsValues.getUserId(), RandomTestUtil.randomString(),
					ExportImportConfigurationConstants.TYPE_EXPORT_LAYOUT,
					exportLayoutSettingsMap);

		File file = _exportImportLocalService.exportLayoutsAsFile(
			_exportImportConfiguration);

		GroupTestUtil.deleteGroup(group1);

		Group group2 = GroupTestUtil.addGroup();

		try {
			Map<String, Serializable> importLayoutSettingsMap =
				_exportImportConfigurationSettingsMapFactory.
					buildImportLayoutSettingsMap(
						TestPropsValues.getUser(), group2.getGroupId(), false,
						layoutIds, _getImportParameterMap());

			_exportImportConfiguration =
				_exportImportConfigurationLocalService.
					addDraftExportImportConfiguration(
						TestPropsValues.getUserId(),
						RandomTestUtil.randomString(),
						ExportImportConfigurationConstants.TYPE_IMPORT_LAYOUT,
						importLayoutSettingsMap);

			_exportImportLocalService.importLayouts(
				_exportImportConfiguration, file);

			for (long layoutId : layoutIds) {
				Assert.assertNotNull(
					_layoutLocalService.getLayout(
						group2.getGroupId(), false, layoutId));
			}
		}
		catch (PortalException portalException) {
			throw new RuntimeException(portalException);
		}
	}

	@Test
	@TestInfo("LPD-85259")
	public void testExportImportParentContentLayoutWithNonpermissionCreatorUser()
		throws Exception {

		Group group1 = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group1);

		Company company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		User user = UserTestUtil.addUser(company);

		Role role = _roleLocalService.getRole(
			company.getCompanyId(), RoleConstants.ADMINISTRATOR);

		_userLocalService.addRoleUser(role.getRoleId(), user);

		Layout parentLayout = LayoutTestUtil.addTypeContentLayout(
			user.getUserId(), group1);

		_userLocalService.deleteRoleUser(role.getRoleId(), user);

		Layout childLayout = LayoutTestUtil.addTypePortletLayout(
			group1, parentLayout.getPlid());

		Group group2 = GroupTestUtil.addGroup();

		_exportImportLayouts(
			group1.getGroupId(), group2.getGroupId(), childLayout.getLayoutId(),
			layout.getLayoutId(), parentLayout.getLayoutId());

		Layout importedLayout =
			_layoutLocalService.getLayoutByExternalReferenceCode(
				layout.getExternalReferenceCode(), group2.getGroupId());

		Assert.assertEquals(0, importedLayout.getParentPlid());
		Assert.assertEquals(0, importedLayout.getPriority());
		Assert.assertTrue(importedLayout.isTypePortlet());

		Layout importedParentLayout =
			_layoutLocalService.getLayoutByExternalReferenceCode(
				parentLayout.getExternalReferenceCode(), group2.getGroupId());

		Assert.assertEquals(0, importedParentLayout.getParentPlid());
		Assert.assertEquals(1, importedParentLayout.getPriority());
		Assert.assertTrue(
			importedParentLayout.getType(),
			importedParentLayout.isTypeContent());

		Layout importedChildLayout =
			_layoutLocalService.getLayoutByExternalReferenceCode(
				childLayout.getExternalReferenceCode(), group2.getGroupId());

		Assert.assertEquals(
			importedParentLayout.getPlid(),
			importedChildLayout.getParentPlid());
		Assert.assertEquals(0, importedChildLayout.getPriority());
		Assert.assertTrue(importedChildLayout.isTypePortlet());
	}

	private Layout _addLayoutFromLayoutPrototypeAndChangeFriendlyURL(
			Group group, String name, ServiceContext serviceContext)
		throws Exception {

		Layout layout = _layoutLocalService.addLayout(
			null, TestPropsValues.getUserId(), group.getGroupId(), false,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
			HashMapBuilder.put(
				_portal.getSiteDefaultLocale(group.getGroupId()), name
			).build(),
			Collections.emptyMap(), Collections.emptyMap(),
			Collections.emptyMap(), Collections.emptyMap(),
			LayoutConstants.TYPE_PORTLET, StringPool.BLANK, false,
			Collections.emptyMap(), serviceContext);

		_sites.mergeLayoutPrototypeLayout(layout);

		String newFriendlyURL = FriendlyURLNormalizerUtil.normalize(
			RandomTestUtil.randomString());

		layout = _layoutLocalService.updateFriendlyURL(
			layout.getUserId(), layout.getPlid(),
			StringPool.SLASH + newFriendlyURL, layout.getDefaultLanguageId());

		long classNameId = _layoutFriendlyURLEntryHelper.getClassNameId(false);

		String oldFriendlyURL = FriendlyURLNormalizerUtil.normalize(name);

		FriendlyURLEntry oldFriendlyURLEntry =
			_friendlyURLEntryLocalService.fetchFriendlyURLEntry(
				layout.getGroupId(), classNameId,
				FriendlyURLEntryConstants.
					FRIENDLY_URL_ENTRY_PARENT_CLASS_PK_DEFAULT,
				StringPool.SLASH + oldFriendlyURL);

		Assert.assertNotNull(oldFriendlyURLEntry);

		_friendlyURLEntryLocalService.deleteFriendlyURLLocalizationEntry(
			oldFriendlyURLEntry.getFriendlyURLEntryId(),
			layout.getDefaultLanguageId());
		_friendlyURLEntryLocalService.deleteFriendlyURLEntry(
			oldFriendlyURLEntry);

		List<FriendlyURLEntry> friendlyURLEntries =
			_friendlyURLEntryLocalService.getFriendlyURLEntries(
				layout.getGroupId(), classNameId, layout.getPlid());

		Assert.assertEquals(
			friendlyURLEntries.toString(), 1, friendlyURLEntries.size());

		return layout;
	}

	private void _exportImportLayouts(
			long exportGroupId, long importGroupId, long... layoutIds)
		throws Exception {

		Map<String, String[]> parameterMap =
			_exportImportConfigurationParameterMapFactory.buildParameterMap();

		Map<String, Serializable> exportLayoutSettingsMap =
			_exportImportConfigurationSettingsMapFactory.
				buildExportLayoutSettingsMap(
					TestPropsValues.getUser(), exportGroupId, false, layoutIds,
					parameterMap);

		ExportImportConfiguration exportImportConfiguration1 =
			_exportImportConfigurationLocalService.
				addDraftExportImportConfiguration(
					TestPropsValues.getUserId(), "export-group",
					ExportImportConfigurationConstants.TYPE_EXPORT_LAYOUT,
					exportLayoutSettingsMap);

		File file = _exportImportLocalService.exportLayoutsAsFile(
			exportImportConfiguration1);

		Map<String, Serializable> importLayoutSettingsMap =
			_exportImportConfigurationSettingsMapFactory.
				buildImportLayoutSettingsMap(
					TestPropsValues.getUser(), importGroupId, false, layoutIds,
					parameterMap);

		ExportImportConfiguration exportImportConfiguration2 =
			_exportImportConfigurationLocalService.
				addDraftExportImportConfiguration(
					TestPropsValues.getUserId(), "import-group",
					ExportImportConfigurationConstants.TYPE_IMPORT_LAYOUT,
					importLayoutSettingsMap);

		_exportImportLocalService.importLayouts(
			exportImportConfiguration2, file);
	}

	private Map<String, String[]> _getExportParameterMap() throws Exception {
		return HashMapBuilder.put(
			Constants.CMD, new String[] {Constants.EXPORT}
		).put(
			PortletDataHandlerKeys.LAYOUT_SET_PROTOTYPE_SETTINGS,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.LAYOUT_SET_SETTINGS,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_CONFIGURATION,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_CONFIGURATION_ALL,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA_ALL,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_SETUP_ALL,
			new String[] {Boolean.TRUE.toString()}
		).put(
			"_page-templates_page-template-sets",
			new String[] {Boolean.TRUE.toString()}
		).put(
			"_page-templates_page-template-setsDisplay",
			new String[] {Boolean.TRUE.toString()}
		).put(
			"_page-templates_page-templates",
			new String[] {Boolean.TRUE.toString()}
		).build();
	}

	private Map<String, String[]> _getImportParameterMap() throws Exception {
		return HashMapBuilder.put(
			Constants.CMD, new String[] {Constants.IMPORT}
		).put(
			PortletDataHandlerKeys.LAYOUT_SET_PROTOTYPE_SETTINGS,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.LAYOUT_SET_SETTINGS,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_CONFIGURATION_ALL,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA_ALL,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_SETUP_ALL,
			new String[] {Boolean.TRUE.toString()}
		).put(
			"_page-templates_page-template-sets",
			new String[] {Boolean.FALSE.toString()}
		).put(
			"_page-templates_page-templates",
			new String[] {Boolean.TRUE.toString()}
		).build();
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	private ExportImportConfiguration _exportImportConfiguration;

	@Inject
	private ExportImportConfigurationLocalService
		_exportImportConfigurationLocalService;

	@Inject
	private ExportImportConfigurationParameterMapFactory
		_exportImportConfigurationParameterMapFactory;

	@Inject
	private ExportImportConfigurationSettingsMapFactory
		_exportImportConfigurationSettingsMapFactory;

	@Inject
	private ExportImportLocalService _exportImportLocalService;

	@Inject
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

	@Inject
	private LayoutFriendlyURLEntryHelper _layoutFriendlyURLEntryHelper;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutPageTemplateCollectionLocalService
		_layoutPageTemplateCollectionLocalService;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private Sites _sites;

	@Inject
	private UserLocalService _userLocalService;

}