/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.rest.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.blogs.constants.BlogsPortletKeys;
import com.liferay.blogs.test.util.BlogsTestUtil;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.constants.DLPortletKeys;
import com.liferay.document.library.test.util.DLAppTestUtil;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationSettingsMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.constants.ExportImportConfigurationConstants;
import com.liferay.exportimport.kernel.lar.PortletDataHandlerKeys;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalServiceUtil;
import com.liferay.exportimport.kernel.service.ExportImportLocalServiceUtil;
import com.liferay.exportimport.rest.client.dto.v1_0.AssetLibrary;
import com.liferay.exportimport.rest.client.dto.v1_0.ImportPreview;
import com.liferay.exportimport.rest.client.dto.v1_0.PortletDataHandler;
import com.liferay.exportimport.rest.client.dto.v1_0.PortletDataHandlerControl;
import com.liferay.exportimport.rest.client.dto.v1_0.Site;
import com.liferay.exportimport.rest.client.http.HttpInvoker;
import com.liferay.exportimport.rest.client.resource.v1_0.ImportPreviewResource;
import com.liferay.layout.admin.constants.LayoutAdminPortletKeys;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectDefinitionSettingLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutSetPrototype;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.zip.ZipReader;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.staging.StagingGroupHelper;

import java.io.File;
import java.io.Serializable;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Daniel Raposo
 */
@RunWith(Arquillian.class)
public class ImportPreviewResourceTest
	extends BaseImportPreviewResourceTestCase {

	@ClassRule
	@Rule
	public static final PermissionCheckerMethodTestRule
		permissionCheckerMethodTestRule =
			PermissionCheckerMethodTestRule.INSTANCE;

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		String password = RandomTestUtil.randomString();

		_user = UserTestUtil.addUser(testCompany, password);

		_importPreviewResource = ImportPreviewResource.builder(
		).authentication(
			_user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	@After
	@Override
	public void tearDown() throws Exception {
		super.tearDown();

		_userLocalService.deleteUser(_user);
	}

	@Override
	@Test
	@TestInfo("LPD-118550")
	public void testPostAssetLibraryImportPreview() throws Exception {
		String externalReferenceCode =
			testDepotEntryGroup.getExternalReferenceCode();

		assertHttpResponseStatusCode(
			403,
			_importPreviewResource.postAssetLibraryImportPreviewHttpResponse(
				externalReferenceCode, null, null,
				HashMapBuilder.put(
					"file",
					_exportLayoutAsFile(testDepotEntryGroup.getGroupId())
				).build()));

		_testPostImportPreviewWithInvalidFile(
			file ->
				importPreviewResource.postAssetLibraryImportPreviewHttpResponse(
					externalReferenceCode, null, null,
					HashMapBuilder.put(
						"file", file
					).build()));

		ObjectDefinition objectDefinition = _publishObjectDefinitionWithEntries(
			testDepotEntryGroup.getGroupId(),
			ObjectDefinitionConstants.SCOPE_DEPOT);

		try {
			String portletId = objectDefinition.getPortletId();

			Layout layout = _addLayoutWithPortlet(
				testDepotEntryGroup, portletId);

			_testPostImportPreviewWithObjectEntries(
				testDepotEntryGroup.getGroupId(), objectDefinition,
				file -> importPreviewResource.postAssetLibraryImportPreview(
					externalReferenceCode, null, null,
					HashMapBuilder.put(
						"file", file
					).build()));
			_testPostPortletImportPreviewWithObjectEntries(
				testDepotEntryGroup.getGroupId(), objectDefinition,
				layout.getPlid(),
				file -> importPreviewResource.postAssetLibraryImportPreview(
					externalReferenceCode, portletId, null,
					HashMapBuilder.put(
						"file", file
					).build()));
		}
		finally {
			_objectDefinitionLocalService.deleteObjectDefinition(
				objectDefinition);
		}

		_testPostAssetLibraryImportPreviewWithSiteFile();
	}

	@FeatureFlags(
		featureFlags = {@FeatureFlag("LPD-57655"), @FeatureFlag("LPD-85946")}
	)
	@Override
	@Test
	public void testPostImportPreview() throws Exception {
		Group group = _stagingGroupHelper.fetchCompanyGroup(
			testCompany.getCompanyId());

		assertHttpResponseStatusCode(
			403,
			_importPreviewResource.postImportPreviewHttpResponse(
				null, null,
				HashMapBuilder.put(
					"file", _exportLayoutAsFile(group.getGroupId())
				).build()));

		_testPostImportPreviewWithInvalidFile(
			file -> importPreviewResource.postImportPreviewHttpResponse(
				null, null,
				HashMapBuilder.put(
					"file", file
				).build()));

		ObjectDefinition objectDefinition = _publishObjectDefinitionWithEntries(
			GroupConstants.DEFAULT_PARENT_GROUP_ID,
			ObjectDefinitionConstants.SCOPE_COMPANY);

		try {
			String portletId = objectDefinition.getPortletId();

			Layout layout = _addLayoutWithPortlet(testGroup, portletId);

			_testPostImportPreviewWithObjectEntries(
				group.getGroupId(), objectDefinition,
				file -> importPreviewResource.postImportPreview(
					null, null,
					HashMapBuilder.put(
						"file", file
					).build()));
			_testPostPortletImportPreviewWithObjectEntries(
				group.getGroupId(), objectDefinition, layout.getPlid(),
				file -> importPreviewResource.postImportPreview(
					portletId, null,
					HashMapBuilder.put(
						"file", file
					).build()));
		}
		finally {
			_objectDefinitionLocalService.deleteObjectDefinition(
				objectDefinition);
		}

		_testPostImportPreviewWithAssetLibraries();
		_testPostImportPreviewWithoutSites();
		_testPostImportPreviewWithSiteMissingFromInstance();
		_testPostImportPreviewWithSites();
	}

	@Override
	@Test
	@TestInfo({"LPD-118551", "LPD-118555"})
	public void testPostSiteImportPreview() throws Exception {
		String externalReferenceCode = testGroup.getExternalReferenceCode();

		assertHttpResponseStatusCode(
			403,
			_importPreviewResource.postSiteImportPreviewHttpResponse(
				externalReferenceCode, null, null, null,
				HashMapBuilder.put(
					"file", _exportLayoutAsFile(testGroup.getGroupId())
				).build()));

		_testPostImportPreviewWithInvalidFile(
			file -> importPreviewResource.postSiteImportPreviewHttpResponse(
				externalReferenceCode, null, null, null,
				HashMapBuilder.put(
					"file", file
				).build()));

		ObjectDefinition objectDefinition = _publishObjectDefinitionWithEntries(
			testGroup.getGroupId(), ObjectDefinitionConstants.SCOPE_SITE);

		try {
			String portletId = objectDefinition.getPortletId();

			Layout layout = _addLayoutWithPortlet(testGroup, portletId);

			_testPostImportPreviewWithObjectEntries(
				testGroup.getGroupId(), objectDefinition,
				file -> importPreviewResource.postSiteImportPreview(
					externalReferenceCode, null, null, null,
					HashMapBuilder.put(
						"file", file
					).build()));
			_testPostPortletImportPreviewWithObjectEntries(
				testGroup.getGroupId(), objectDefinition, layout.getPlid(),
				file -> importPreviewResource.postSiteImportPreview(
					externalReferenceCode, portletId,
					layout.getExternalReferenceCode(), null,
					HashMapBuilder.put(
						"file", file
					).build()));
			_testPostPortletImportPreviewWithObjectEntries(
				testGroup.getGroupId(), objectDefinition, layout.getPlid(),
				file -> importPreviewResource.postSiteImportPreview(
					externalReferenceCode, portletId, null, null,
					HashMapBuilder.put(
						"file", file
					).build()));
			_testPostSiteImportPreviewWithPortletImportPermission(
				layout, portletId);
		}
		finally {
			_objectDefinitionLocalService.deleteObjectDefinition(
				objectDefinition);
		}

		_testPostSiteImportPreviewWithDeletedLayout();
		_testPostSiteImportPreviewWithLayoutSet();
		_testPostSiteImportPreviewWithLayoutSetPrototypeGroup();
	}

	private Layout _addLayoutWithPortlet(Group group, String portletId)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		LayoutTestUtil.addPortletToLayout(layout, portletId);

		return layout;
	}

	private void _addObjectEntry(
			long groupId, ObjectDefinition objectDefinition)
		throws Exception {

		_objectEntryLocalService.addObjectEntry(
			groupId, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"textField", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	private File _exportLayoutAsFile(long groupId, Group... groups)
		throws Exception {

		return _exportLayoutAsFile(groupId, null, groups);
	}

	private File _exportLayoutAsFile(
			long groupId, long[] layoutIds, Group... groups)
		throws Exception {

		return _exportLayoutAsFile(
			_getExportLayoutParameterMap(groups), groupId, layoutIds);
	}

	private File _exportLayoutAsFile(
			Map<String, String[]> exportLayoutParameterMap, long groupId,
			long[] layoutIds)
		throws Exception {

		Map<String, Serializable> parameterMap =
			ExportImportConfigurationSettingsMapFactoryUtil.
				buildExportLayoutSettingsMap(
					TestPropsValues.getUser(), groupId, false, layoutIds,
					exportLayoutParameterMap);

		ExportImportConfiguration exportImportConfiguration =
			ExportImportConfigurationLocalServiceUtil.
				addExportImportConfiguration(
					TestPropsValues.getUserId(), groupId,
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					ExportImportConfigurationConstants.TYPE_EXPORT_LAYOUT,
					parameterMap, new ServiceContext());

		return ExportImportLocalServiceUtil.exportLayoutsAsFile(
			exportImportConfiguration);
	}

	private File _exportPortletAsFile(long groupId, long plid, String portletId)
		throws Exception {

		Map<String, Serializable> parameterMap =
			ExportImportConfigurationSettingsMapFactoryUtil.
				buildExportPortletSettingsMap(
					TestPropsValues.getUser(), plid, groupId, portletId,
					HashMapBuilder.put(
						PortletDataHandlerKeys.PORTLET_DATA,
						new String[] {Boolean.TRUE.toString()}
					).put(
						PortletDataHandlerKeys.PORTLET_DATA_ALL,
						new String[] {Boolean.TRUE.toString()}
					).build(),
					StringPool.BLANK);

		ExportImportConfiguration exportImportConfiguration =
			ExportImportConfigurationLocalServiceUtil.
				addExportImportConfiguration(
					TestPropsValues.getUserId(), groupId,
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					ExportImportConfigurationConstants.TYPE_EXPORT_PORTLET,
					parameterMap, new ServiceContext());

		return ExportImportLocalServiceUtil.exportPortletInfoAsFile(
			exportImportConfiguration);
	}

	private long _getAdditionCount(
		ImportPreview importPreview, String portletId) {

		PortletDataHandler portletDataHandler = _getPortletDataHandler(
			importPreview, portletId);

		if (portletDataHandler == null) {
			return 0L;
		}

		return portletDataHandler.getAdditionCount();
	}

	private AssetLibrary _getAssetLibrary(
		ImportPreview importPreview, String externalReferenceCode) {

		AssetLibrary[] assetLibraries = importPreview.getAssetLibraries();

		if (assetLibraries == null) {
			return null;
		}

		for (AssetLibrary assetLibrary : assetLibraries) {
			if (externalReferenceCode.equals(
					assetLibrary.getExternalReferenceCode())) {

				return assetLibrary;
			}
		}

		return null;
	}

	private Map<String, String[]> _getExportLayoutParameterMap(
		Group... groups) {

		Map<String, String[]> parameterMap = HashMapBuilder.put(
			PortletDataHandlerKeys.PORTLET_DATA,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA_ALL,
			new String[] {Boolean.TRUE.toString()}
		).build();

		if (groups.length == 0) {
			return parameterMap;
		}

		String[] groupExternalReferenceCodes = new String[groups.length];

		for (int i = 0; i < groups.length; i++) {
			groupExternalReferenceCodes[i] =
				groups[i].getExternalReferenceCode();
		}

		parameterMap.put(
			PortletDataHandlerKeys.GROUP_EXTERNAL_REFERENCE_CODES,
			groupExternalReferenceCodes);

		return parameterMap;
	}

	private PortletDataHandler _getPortletDataHandler(
		ImportPreview importPreview, String portletId) {

		for (PortletDataHandler portletDataHandler :
				importPreview.getPortletDataHandlers()) {

			if (Objects.equals(
					"PORTLET_DATA_" + portletId,
					portletDataHandler.getName())) {

				return portletDataHandler;
			}
		}

		return null;
	}

	private Site _getSite(
		ImportPreview importPreview, String externalReferenceCode) {

		Site[] sites = importPreview.getSites();

		if (sites == null) {
			return null;
		}

		for (Site site : sites) {
			if (externalReferenceCode.equals(site.getExternalReferenceCode())) {
				return site;
			}
		}

		return null;
	}

	private ImportPreview _postImportPreview(File file) throws Exception {
		return importPreviewResource.postImportPreview(
			null, null,
			HashMapBuilder.put(
				"file", file
			).build());
	}

	private ObjectDefinition _publishObjectDefinitionWithEntries(
			long groupId, String scope)
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				ObjectDefinitionTestUtil.getRandomName(),
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						RandomTestUtil.randomString(), "textField", false)),
				scope);

		if (Objects.equals(scope, ObjectDefinitionConstants.SCOPE_DEPOT)) {
			_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
				objectDefinition.getUserId(),
				objectDefinition.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
				StringPool.TRUE);
		}

		_addObjectEntry(groupId, objectDefinition);

		return objectDefinition;
	}

	private void _testPostAssetLibraryImportPreviewWithSiteFile()
		throws Exception {

		BlogsTestUtil.addEntryWithWorkflow(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(), true,
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));
		DLAppTestUtil.addFileEntry(testGroup.getGroupId());

		Layout layout = LayoutTestUtil.addTypePortletLayout(testGroup);

		File file = _exportLayoutAsFile(
			testGroup.getGroupId(), new long[] {layout.getLayoutId()});

		ImportPreview siteImportPreview =
			importPreviewResource.postSiteImportPreview(
				testGroup.getExternalReferenceCode(), null, null, null,
				HashMapBuilder.put(
					"file", file
				).build());

		Assert.assertNotNull(
			_getPortletDataHandler(
				siteImportPreview, BlogsPortletKeys.BLOGS_ADMIN));
		Assert.assertNotNull(
			_getPortletDataHandler(
				siteImportPreview, LayoutAdminPortletKeys.LAYOUT_SET_LAYOUTS));

		ImportPreview assetLibraryImportPreview =
			importPreviewResource.postAssetLibraryImportPreview(
				testDepotEntryGroup.getExternalReferenceCode(), null, null,
				HashMapBuilder.put(
					"file", file
				).build());

		Assert.assertNull(
			_getPortletDataHandler(
				assetLibraryImportPreview, BlogsPortletKeys.BLOGS_ADMIN));
		Assert.assertNotNull(
			_getPortletDataHandler(
				assetLibraryImportPreview,
				DLPortletKeys.DOCUMENT_LIBRARY_ADMIN));
		Assert.assertNull(
			_getPortletDataHandler(
				assetLibraryImportPreview,
				LayoutAdminPortletKeys.LAYOUT_SET_LAYOUTS));
	}

	private void _testPostImportPreviewWithAssetLibraries() throws Exception {
		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());

		_depotGroup = depotEntry.getGroup();

		Group companyGroup = _stagingGroupHelper.fetchCompanyGroup(
			testCompany.getCompanyId());
		Group group = GroupTestUtil.addGroup();

		File file = _exportLayoutAsFile(
			companyGroup.getGroupId(), _depotGroup, group);

		ImportPreview importPreview = _postImportPreview(file);

		AssetLibrary assetLibrary = _getAssetLibrary(
			importPreview, _depotGroup.getExternalReferenceCode());

		Assert.assertEquals(
			_depotGroup.getDescriptiveName(),
			assetLibrary.getDescriptiveName());
		Assert.assertTrue(assetLibrary.getExistsInInstance());
		Assert.assertEquals(AssetLibrary.Type.SPACE, assetLibrary.getType());

		Assert.assertNull(
			_getAssetLibrary(importPreview, group.getExternalReferenceCode()));
		Assert.assertNull(
			_getSite(importPreview, _depotGroup.getExternalReferenceCode()));
		Assert.assertNotNull(
			_getSite(importPreview, group.getExternalReferenceCode()));

		String externalReferenceCode = _depotGroup.getExternalReferenceCode();

		_depotGroup.setExternalReferenceCode(RandomTestUtil.randomString());

		_depotGroup = _groupLocalService.updateGroup(_depotGroup);

		group.setExternalReferenceCode(externalReferenceCode);

		group = _groupLocalService.updateGroup(group);

		assetLibrary = _getAssetLibrary(
			_postImportPreview(file), externalReferenceCode);

		Assert.assertFalse(assetLibrary.getExistsInInstance());

		_groupLocalService.deleteGroup(group);
	}

	private void _testPostImportPreviewWithInvalidFile(
			UnsafeFunction<File, HttpInvoker.HttpResponse, Exception>
				unsafeFunction)
		throws Exception {

		File file = File.createTempFile(RandomTestUtil.randomString(), ".lar");

		FileUtil.write(file, RandomTestUtil.randomBytes());

		try (LogCapture logCapture1 = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.vulcan.internal.jaxrs.exception.mapper." +
					"WebApplicationExceptionMapper",
				LoggerTestUtil.WARN);
			LogCapture logCapture2 = LoggerTestUtil.configureLog4JLogger(
				ZipReader.class.getName(), LoggerTestUtil.WARN)) {

			assertHttpResponseStatusCode(400, unsafeFunction.apply(file));
		}
	}

	private void _testPostImportPreviewWithObjectEntries(
			long groupId, ObjectDefinition objectDefinition,
			UnsafeFunction<File, ImportPreview, Exception> unsafeFunction)
		throws Exception {

		File file = _exportLayoutAsFile(groupId);

		ImportPreview importPreview = unsafeFunction.apply(file);

		Assert.assertEquals(file.getName(), importPreview.getFileName());
		Assert.assertEquals(
			Long.valueOf(file.length()), importPreview.getFileSize());
		Assert.assertNotNull(importPreview.getId());
		Assert.assertTrue(
			_getAdditionCount(importPreview, objectDefinition.getPortletId()) >
				0);
	}

	private void _testPostImportPreviewWithSiteMissingFromInstance()
		throws Exception {

		Group companyGroup = _stagingGroupHelper.fetchCompanyGroup(
			testCompany.getCompanyId());

		Group group = GroupTestUtil.addGroup();

		File file = _exportLayoutAsFile(companyGroup.getGroupId(), group);

		_groupLocalService.deleteGroup(group);

		Site site = _getSite(
			_postImportPreview(file), group.getExternalReferenceCode());

		Assert.assertFalse(site.getExistsInInstance());
	}

	private void _testPostImportPreviewWithSites() throws Exception {
		Group companyGroup = _stagingGroupHelper.fetchCompanyGroup(
			testCompany.getCompanyId());

		Group group = GroupTestUtil.addGroup();

		Group childGroup = GroupTestUtil.addGroup(group.getGroupId());

		ImportPreview importPreview = _postImportPreview(
			_exportLayoutAsFile(companyGroup.getGroupId(), group, childGroup));

		Site site = _getSite(importPreview, group.getExternalReferenceCode());

		Assert.assertEquals(Integer.valueOf(1), site.getChildSitesCount());
		Assert.assertEquals(
			group.getDescriptiveName(), site.getDescriptiveName());
		Assert.assertTrue(site.getExistsInInstance());

		Site childSite = _getSite(
			importPreview, childGroup.getExternalReferenceCode());

		Assert.assertEquals(
			site.getPath() + " / " + childGroup.getDescriptiveName(),
			childSite.getPath());
	}

	private void _testPostImportPreviewWithoutSites() throws Exception {
		Group companyGroup = _stagingGroupHelper.fetchCompanyGroup(
			testCompany.getCompanyId());

		ImportPreview importPreview = _postImportPreview(
			_exportLayoutAsFile(companyGroup.getGroupId()));

		Assert.assertTrue(ArrayUtil.isEmpty(importPreview.getAssetLibraries()));
		Assert.assertTrue(ArrayUtil.isEmpty(importPreview.getSites()));
	}

	private void _testPostPortletImportPreviewWithObjectEntries(
			long groupId, ObjectDefinition objectDefinition, long plid,
			UnsafeFunction<File, ImportPreview, Exception> unsafeFunction)
		throws Exception {

		ImportPreview importPreview = unsafeFunction.apply(
			_exportPortletAsFile(
				groupId, plid, objectDefinition.getPortletId()));

		long additionCount = _getAdditionCount(
			importPreview, objectDefinition.getPortletId());

		Assert.assertTrue(additionCount > 0);
	}

	private void _testPostSiteImportPreviewWithDeletedLayout()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(testGroup);

		_layoutLocalService.deleteLayout(
			testGroup.getGroupId(), false, layout.getLayoutId(),
			new ServiceContext());

		Map<String, String[]> parameterMap = _getExportLayoutParameterMap();

		parameterMap.put(
			PortletDataHandlerKeys.DELETE_LAYOUTS,
			new String[] {Boolean.TRUE.toString()});
		parameterMap.put(
			PortletDataHandlerKeys.DELETIONS,
			new String[] {Boolean.TRUE.toString()});

		ImportPreview importPreview =
			importPreviewResource.postSiteImportPreview(
				testGroup.getExternalReferenceCode(), null, null, null,
				HashMapBuilder.put(
					"file",
					_exportLayoutAsFile(
						parameterMap, testGroup.getGroupId(), null)
				).build());

		PortletDataHandler portletDataHandler = _getPortletDataHandler(
			importPreview, LayoutAdminPortletKeys.LAYOUT_SET_LAYOUTS);

		Assert.assertEquals(
			Long.valueOf(1), portletDataHandler.getDeletionCount());
	}

	private void _testPostSiteImportPreviewWithLayoutSet() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(testGroup);

		ImportPreview importPreview =
			importPreviewResource.postSiteImportPreview(
				testGroup.getExternalReferenceCode(), null, null, null,
				HashMapBuilder.put(
					"file",
					_exportLayoutAsFile(
						testGroup.getGroupId(),
						new long[] {layout.getLayoutId()})
				).build());

		long additionCount = _getAdditionCount(
			importPreview, LayoutAdminPortletKeys.LAYOUT_SET_LAYOUTS);

		Assert.assertTrue(additionCount > 0);

		PortletDataHandler portletDataHandler = _getPortletDataHandler(
			importPreview, LayoutAdminPortletKeys.LAYOUT_SET_LAYOUTS);

		PortletDataHandlerControl[] portletDataHandlerControls =
			portletDataHandler.getPortletDataHandlerControls();

		Assert.assertEquals(
			"_layout_set_pages", portletDataHandlerControls[0].getName());
		Assert.assertEquals(
			PortletDataHandlerControl.Type.TREE_SELECTION,
			portletDataHandlerControls[0].getType());
	}

	private void _testPostSiteImportPreviewWithLayoutSetPrototypeGroup()
		throws Exception {

		_layoutSetPrototype = LayoutTestUtil.addLayoutSetPrototype(
			RandomTestUtil.randomString());

		Group group = _layoutSetPrototype.getGroup();

		ObjectDefinition objectDefinition = _publishObjectDefinitionWithEntries(
			group.getGroupId(), ObjectDefinitionConstants.SCOPE_SITE);

		_testPostImportPreviewWithObjectEntries(
			group.getGroupId(), objectDefinition,
			file -> importPreviewResource.postSiteImportPreview(
				group.getExternalReferenceCode(), null, null, null,
				HashMapBuilder.put(
					"file", file
				).build()));

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	private void _testPostSiteImportPreviewWithPortletImportPermission(
			Layout layout, String portletId)
		throws Exception {

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_SITE,
			Group.class.getName(), ResourceConstants.SCOPE_GROUP_TEMPLATE,
			String.valueOf(GroupConstants.DEFAULT_PARENT_GROUP_ID),
			ActionKeys.EXPORT_IMPORT_PORTLET_INFO);

		_userLocalService.addGroupUser(
			testGroup.getGroupId(), _user.getUserId());

		_userGroupRoleLocalService.addUserGroupRoles(
			_user.getUserId(), testGroup.getGroupId(),
			new long[] {role.getRoleId()});

		assertHttpResponseStatusCode(
			200,
			_importPreviewResource.postSiteImportPreviewHttpResponse(
				testGroup.getExternalReferenceCode(), portletId,
				layout.getExternalReferenceCode(), null,
				HashMapBuilder.put(
					"file",
					_exportPortletAsFile(
						testGroup.getGroupId(), layout.getPlid(), portletId)
				).build()));
		assertHttpResponseStatusCode(
			403,
			_importPreviewResource.postSiteImportPreviewHttpResponse(
				testGroup.getExternalReferenceCode(), null, null, null,
				HashMapBuilder.put(
					"file", _exportLayoutAsFile(testGroup.getGroupId())
				).build()));
	}

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@DeleteAfterTestRun
	private Group _depotGroup;

	@Inject
	private GroupLocalService _groupLocalService;

	private ImportPreviewResource _importPreviewResource;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@DeleteAfterTestRun
	private LayoutSetPrototype _layoutSetPrototype;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectDefinitionSettingLocalService
		_objectDefinitionSettingLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private StagingGroupHelper _stagingGroupHelper;

	private User _user;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}