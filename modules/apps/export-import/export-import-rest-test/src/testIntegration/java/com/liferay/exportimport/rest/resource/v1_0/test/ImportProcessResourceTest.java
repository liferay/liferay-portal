/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.rest.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.blogs.constants.BlogsPortletKeys;
import com.liferay.exportimport.constants.ExportImportBackgroundTaskExecutorNames;
import com.liferay.exportimport.kernel.background.task.BackgroundTaskExecutorNames;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationSettingsMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.constants.ExportImportConfigurationConstants;
import com.liferay.exportimport.kernel.lar.PortletDataHandlerKeys;
import com.liferay.exportimport.kernel.lar.UserIdStrategy;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalServiceUtil;
import com.liferay.exportimport.kernel.service.ExportImportLocalServiceUtil;
import com.liferay.exportimport.rest.client.dto.v1_0.AssetLibrary;
import com.liferay.exportimport.rest.client.dto.v1_0.ImportPreview;
import com.liferay.exportimport.rest.client.dto.v1_0.ImportProcess;
import com.liferay.exportimport.rest.client.dto.v1_0.ImportProcessRequest;
import com.liferay.exportimport.rest.client.dto.v1_0.ImportUpload;
import com.liferay.exportimport.rest.client.dto.v1_0.ImportUploadRequest;
import com.liferay.exportimport.rest.client.dto.v1_0.InstanceImportProcessRequest;
import com.liferay.exportimport.rest.client.dto.v1_0.PortletDataHandler;
import com.liferay.exportimport.rest.client.dto.v1_0.PortletDataHandlerControl;
import com.liferay.exportimport.rest.client.dto.v1_0.PortletDataHandlerTreeSelection;
import com.liferay.exportimport.rest.client.dto.v1_0.ProcessProgress;
import com.liferay.exportimport.rest.client.dto.v1_0.Site;
import com.liferay.exportimport.rest.client.http.HttpInvoker;
import com.liferay.exportimport.rest.client.pagination.Page;
import com.liferay.exportimport.rest.client.pagination.Pagination;
import com.liferay.exportimport.rest.client.resource.v1_0.ImportPreviewResource;
import com.liferay.exportimport.rest.client.resource.v1_0.ImportProcessResource;
import com.liferay.exportimport.rest.client.resource.v1_0.ImportUploadResource;
import com.liferay.exportimport.test.util.ExportImportTestUtil;
import com.liferay.layout.admin.constants.LayoutAdminPortletKeys;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.rest.test.util.ObjectEntryTestUtil;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectDefinitionSettingLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.function.UnsafeBiFunction;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.petra.function.UnsafeSupplier;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.background.task.service.BackgroundTaskLocalService;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskStatus;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskStatusRegistryUtil;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutSetPrototype;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.DigesterUtil;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.TempFileEntryUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.staging.StagingGroupHelper;

import java.io.File;
import java.io.Serializable;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Petteri Karttunen
 * @author Daniel Raposo
 */
@RunWith(Arquillian.class)
public class ImportProcessResourceTest
	extends BaseImportProcessResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_adminUser = UserTestUtil.getAdminUser(testCompany.getCompanyId());

		_importPreviewResource = ImportPreviewResource.builder(
		).authentication(
			_adminUser.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();

		String password = RandomTestUtil.randomString();

		_user = UserTestUtil.addUser(testCompany, password);

		_importProcessResource = ImportProcessResource.builder(
		).authentication(
			_user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();

		_importUploadResource = ImportUploadResource.builder(
		).authentication(
			_adminUser.getEmailAddress(), PropsValues.DEFAULT_ADMIN_PASSWORD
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
	@TestInfo("LPD-118559")
	public void testDeleteImportProcess() throws Exception {
		super.testDeleteImportProcess();

		ImportProcess importProcess =
			testDeleteImportProcess_addImportProcess();

		ExportImportTestUtil.updateBackgroundTaskInProgress(
			importProcess.getId());

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.vulcan.internal.jaxrs.exception.mapper." +
					"WebApplicationExceptionMapper",
				LoggerTestUtil.WARN)) {

			assertHttpResponseStatusCode(
				400,
				importProcessResource.deleteImportProcessHttpResponse(
					importProcess.getId()));
		}

		_backgroundTaskLocalService.deleteBackgroundTask(importProcess.getId());
	}

	@Override
	@Test
	public void testGetImportProcess() throws Exception {
		super.testGetImportProcess();

		_testGetImportProcessErrorMessageWhenStatusIsSuccessful();
		_testGetImportProcessErrorMessageWhenStatusMessageIsNotJSON();
	}

	@Override
	@Test
	public void testGetImportProcessesPage() throws Exception {
		Page<ImportProcess> page = importProcessResource.getImportProcessesPage(
			null, null, null, null, Pagination.of(1, 10), null);

		long totalCount = page.getTotalCount();

		ImportProcess importProcess1 =
			testGetImportProcessesPage_addImportProcess(randomImportProcess());

		ImportProcess importProcess2 =
			testGetImportProcessesPage_addImportProcess(randomImportProcess());

		String portletId = RandomTestUtil.randomString();

		ImportProcess portletImportProcess = _addImportProcess(
			_getCompanyGroupId(), portletId,
			BackgroundTaskExecutorNames.
				PORTLET_IMPORT_BACKGROUND_TASK_EXECUTOR);

		page = importProcessResource.getImportProcessesPage(
			null, null, null, null, Pagination.of(1, (int)totalCount + 2),
			null);

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(importProcess1, (List<ImportProcess>)page.getItems());
		assertContains(importProcess2, (List<ImportProcess>)page.getItems());
		assertValid(page, testGetImportProcessesPage_getExpectedActions());

		page = importProcessResource.getImportProcessesPage(
			null, portletId, null, null, Pagination.of(1, 10), null);

		Assert.assertEquals(1, page.getTotalCount());

		assertContains(
			portletImportProcess, (List<ImportProcess>)page.getItems());

		page = importProcessResource.getImportProcessesPage(
			null, RandomTestUtil.randomString(), null, null,
			Pagination.of(1, 10), null);

		Assert.assertEquals(0, page.getTotalCount());

		importProcessResource.deleteImportProcess(importProcess1.getId());
		importProcessResource.deleteImportProcess(importProcess2.getId());
		importProcessResource.deleteImportProcess(portletImportProcess.getId());

		_testGetImportProcessesPageWithPortletNames();
	}

	@Override
	@Test
	public void testPostAssetLibraryImportProcess() throws Exception {
		String externalReferenceCode =
			testDepotEntryGroup.getExternalReferenceCode();

		assertHttpResponseStatusCode(
			403,
			_importProcessResource.postAssetLibraryImportProcessHttpResponse(
				externalReferenceCode, null, new ImportProcessRequest()));

		ObjectDefinition objectDefinition = _publishObjectDefinition(
			ObjectDefinitionConstants.SCOPE_DEPOT);

		_testPostImportProcessWithObjectDefinition(
			() -> _exportLayoutAsFile(testDepotEntryGroup.getGroupId()),
			objectDefinition, testDepotEntryGroup.getGroupId(),
			file -> _importPreviewResource.postAssetLibraryImportPreview(
				externalReferenceCode, null, null,
				HashMapBuilder.put(
					"file", file
				).build()),
			importProcessRequest ->
				importProcessResource.postAssetLibraryImportProcess(
					externalReferenceCode, null, importProcessRequest));

		String portletId = objectDefinition.getPortletId();

		Layout layout = _addLayoutWithPortlet(testDepotEntryGroup, portletId);

		_testPostImportProcessWithObjectDefinition(
			() -> _exportPortletAsFile(
				testDepotEntryGroup.getGroupId(), layout.getPlid(), portletId),
			objectDefinition, testDepotEntryGroup.getGroupId(),
			file -> _importPreviewResource.postAssetLibraryImportPreview(
				externalReferenceCode, portletId, null,
				HashMapBuilder.put(
					"file", file
				).build()),
			importProcessRequest ->
				importProcessResource.postAssetLibraryImportProcess(
					externalReferenceCode, portletId, importProcessRequest));

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@FeatureFlags(
		featureFlags = {@FeatureFlag("LPD-57655"), @FeatureFlag("LPD-85946")}
	)
	@Override
	@Test
	public void testPostImportProcess() throws Exception {
		assertHttpResponseStatusCode(
			403,
			_importProcessResource.postImportProcessHttpResponse(
				null, new InstanceImportProcessRequest()));

		Group companyGroup = _stagingGroupHelper.fetchCompanyGroup(
			testCompany.getCompanyId());

		ObjectDefinition objectDefinition = _publishObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		try {
			_testPostImportProcessWithObjectDefinition(
				() -> _exportLayoutAsFile(companyGroup.getGroupId()),
				objectDefinition, GroupConstants.DEFAULT_PARENT_GROUP_ID,
				file -> _importPreviewResource.postImportPreview(
					null, null,
					HashMapBuilder.put(
						"file", file
					).build()),
				importProcessRequest -> importProcessResource.postImportProcess(
					null,
					_toInstanceImportProcessRequest(importProcessRequest)));

			String portletId = objectDefinition.getPortletId();

			Layout layout = _addLayoutWithPortlet(testGroup, portletId);

			_testPostImportProcessWithObjectDefinition(
				() -> _exportPortletAsFile(
					companyGroup.getGroupId(), layout.getPlid(), portletId),
				objectDefinition, GroupConstants.DEFAULT_PARENT_GROUP_ID,
				file -> _importPreviewResource.postImportPreview(
					portletId, null,
					HashMapBuilder.put(
						"file", file
					).build()),
				importProcessRequest -> importProcessResource.postImportProcess(
					portletId,
					_toInstanceImportProcessRequest(importProcessRequest)));
		}
		finally {
			_objectDefinitionLocalService.deleteObjectDefinition(
				objectDefinition);
		}

		_testPostImportProcessWithoutObjectDefinition(
			() -> _exportLayoutAsFile(companyGroup.getGroupId()),
			_publishObjectDefinition(ObjectDefinitionConstants.SCOPE_COMPANY),
			GroupConstants.DEFAULT_PARENT_GROUP_ID,
			file -> _importPreviewResource.postImportPreview(
				null, null,
				HashMapBuilder.put(
					"file", file
				).build()),
			importProcessRequest -> importProcessResource.postImportProcess(
				null, _toInstanceImportProcessRequest(importProcessRequest)));

		_testPostImportProcessWithAssetLibrariesAndSites(
			companyGroup.getGroupId());
		_testPostImportProcessWithImportPreviewId(
			companyGroup.getGroupId(),
			file -> _importPreviewResource.postImportPreview(
				null, null,
				HashMapBuilder.put(
					"file", file
				).build()),
			importProcessRequest ->
				importProcessResource.postImportProcessHttpResponse(
					null,
					_toInstanceImportProcessRequest(importProcessRequest)));
		_testPostImportProcessWithPreviewForOtherGroup(
			testGroup.getGroupId(),
			file -> _importPreviewResource.postSiteImportPreview(
				testGroup.getExternalReferenceCode(), null, null, null,
				HashMapBuilder.put(
					"file", file
				).build()),
			importProcessRequest ->
				importProcessResource.postImportProcessHttpResponse(
					null,
					_toInstanceImportProcessRequest(importProcessRequest)));
		_testPostImportProcessWithSettings(
			companyGroup.getGroupId(),
			file -> _importPreviewResource.postImportPreview(
				null, null,
				HashMapBuilder.put(
					"file", file
				).build()),
			importProcessRequest -> importProcessResource.postImportProcess(
				null, _toInstanceImportProcessRequest(importProcessRequest)));
		_testPostImportProcessWithoutPreview(
			importProcessRequest ->
				importProcessResource.postImportProcessHttpResponse(
					null,
					_toInstanceImportProcessRequest(importProcessRequest)));
		_testPostImportProcessWithImportUpload(
			contentLayout -> _exportLayoutAsFile(
				companyGroup.getGroupId(), false, null,
				testGroup.getExternalReferenceCode()),
			_importUploadResource::getImportUploadHttpResponse, testGroup,
			"/o/export-import/v1.0/import-uploads",
			(targetPortletId, importProcessRequest) -> {
				InstanceImportProcessRequest instanceImportProcessRequest =
					_toInstanceImportProcessRequest(importProcessRequest);

				instanceImportProcessRequest.setSites(
					new Site[] {
						new Site() {
							{
								externalReferenceCode =
									testGroup.getExternalReferenceCode();
							}
						}
					});

				return importProcessResource.postImportProcessHttpResponse(
					targetPortletId, instanceImportProcessRequest);
			},
			importUploadRequest -> _importUploadResource.postImportUpload(
				null, importUploadRequest));
	}

	@Override
	@Test
	public void testPostSiteImportProcess() throws Exception {
		String externalReferenceCode = testGroup.getExternalReferenceCode();

		assertHttpResponseStatusCode(
			403,
			_importProcessResource.postSiteImportProcessHttpResponse(
				externalReferenceCode, null, null, new ImportProcessRequest()));

		ObjectDefinition objectDefinition = _publishObjectDefinition(
			ObjectDefinitionConstants.SCOPE_SITE);

		_testPostImportProcessWithObjectDefinition(
			() -> _exportLayoutAsFile(testGroup.getGroupId()), objectDefinition,
			testGroup.getGroupId(),
			file -> _importPreviewResource.postSiteImportPreview(
				externalReferenceCode, null, null, null,
				HashMapBuilder.put(
					"file", file
				).build()),
			importProcessRequest -> importProcessResource.postSiteImportProcess(
				externalReferenceCode, null, null, importProcessRequest));

		String portletId = objectDefinition.getPortletId();

		Layout layout = _addLayoutWithPortlet(testGroup, portletId);

		_testPostImportProcessWithObjectDefinition(
			() -> _exportPortletAsFile(
				testGroup.getGroupId(), layout.getPlid(), portletId),
			objectDefinition, testGroup.getGroupId(),
			file -> _importPreviewResource.postSiteImportPreview(
				externalReferenceCode, portletId,
				layout.getExternalReferenceCode(), null,
				HashMapBuilder.put(
					"file", file
				).build()),
			importProcessRequest -> importProcessResource.postSiteImportProcess(
				externalReferenceCode, portletId,
				layout.getExternalReferenceCode(), importProcessRequest));
		_testPostImportProcessWithObjectDefinition(
			() -> _exportPortletAsFile(
				testGroup.getGroupId(), layout.getPlid(), portletId),
			objectDefinition, testGroup.getGroupId(),
			file -> _importPreviewResource.postSiteImportPreview(
				externalReferenceCode, portletId, null, null,
				HashMapBuilder.put(
					"file", file
				).build()),
			importProcessRequest -> importProcessResource.postSiteImportProcess(
				externalReferenceCode, portletId, null, importProcessRequest));

		_testPostSiteImportProcessWithScope(
			externalReferenceCode, BlogsPortletKeys.BLOGS);

		_testPostSiteImportProcessWithSitePage(
			externalReferenceCode, portletId);

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		_testPostImportProcessWithPreviewForOtherGroup(
			testDepotEntryGroup.getGroupId(),
			file -> _importPreviewResource.postAssetLibraryImportPreview(
				testDepotEntryGroup.getExternalReferenceCode(), null, null,
				HashMapBuilder.put(
					"file", file
				).build()),
			importProcessRequest ->
				importProcessResource.postSiteImportProcessHttpResponse(
					externalReferenceCode, null, null, importProcessRequest));
		_testPostImportProcessWithSettings(
			testGroup.getGroupId(),
			file -> _importPreviewResource.postSiteImportPreview(
				externalReferenceCode, null, null, null,
				HashMapBuilder.put(
					"file", file
				).build()),
			importProcessRequest -> importProcessResource.postSiteImportProcess(
				externalReferenceCode, null, null, importProcessRequest));
		_testPostImportProcessWithoutPreview(
			importProcessRequest ->
				importProcessResource.postSiteImportProcessHttpResponse(
					externalReferenceCode, null, null, importProcessRequest));
		_testPostImportProcessWithLayoutSet(
			file -> _importPreviewResource.postSiteImportPreview(
				externalReferenceCode, null, null, null,
				HashMapBuilder.put(
					"file", file
				).build()),
			importProcessRequest -> importProcessResource.postSiteImportProcess(
				externalReferenceCode, null, null, importProcessRequest));
		_testPostImportProcessWithImportUpload(
			contentLayout -> _exportLayoutAsFile(
				testGroup.getGroupId(), false,
				new long[] {contentLayout.getLayoutId()}),
			importUploadId ->
				_importUploadResource.getSiteImportUploadHttpResponse(
					externalReferenceCode, importUploadId),
			testGroup,
			"/o/export-import/v1.0/sites/" + externalReferenceCode +
				"/import-uploads",
			(targetPortletId, importProcessRequest) ->
				importProcessResource.postSiteImportProcessHttpResponse(
					externalReferenceCode, targetPortletId, null,
					importProcessRequest),
			importUploadRequest -> _importUploadResource.postSiteImportUpload(
				externalReferenceCode, null, null, importUploadRequest));
		_testPostSiteImportProcessWithLayoutSetPrototypeGroup();
	}

	@Override
	protected ImportProcess testBatchEngineDeleteImportTask_addImportProcess()
		throws Exception {

		return _addImportProcess(_getCompanyGroupId(), randomImportProcess());
	}

	@Override
	protected ImportProcess testDeleteImportProcess_addImportProcess()
		throws Exception {

		return _addImportProcess(_getCompanyGroupId(), randomImportProcess());
	}

	@Override
	protected ImportProcess testDeleteImportProcessBatch_addImportProcess()
		throws Exception {

		return _addImportProcess(_getCompanyGroupId(), randomImportProcess());
	}

	@Override
	protected ImportProcess
			testGetAssetLibraryImportProcessesPage_addImportProcess(
				String assetLibraryExternalReferenceCode,
				ImportProcess importProcess)
		throws Exception {

		return _addImportProcess(
			_getGroupId(assetLibraryExternalReferenceCode),
			randomImportProcess());
	}

	@Override
	protected Map<String, Map<String, String>>
			testGetAssetLibraryImportProcessesPage_getExpectedActions(
				String assetLibraryExternalReferenceCode)
		throws Exception {

		return new HashMap<>();
	}

	@Override
	protected ImportProcess testGetImportProcess_addImportProcess()
		throws Exception {

		return _addImportProcess(_getCompanyGroupId(), randomImportProcess());
	}

	@Override
	protected ProcessProgress testGetImportProcessProgress_addProcessProgress(
			long importProcessId, ProcessProgress processProgress)
		throws Exception {

		BackgroundTaskStatus backgroundTaskStatus =
			BackgroundTaskStatusRegistryUtil.registerBackgroundTaskStatus(
				importProcessId, null);

		backgroundTaskStatus.setAttribute(
			"allModelAdditionCountersTotal", 100L);
		backgroundTaskStatus.setAttribute(
			"currentModelAdditionCountersTotal", 50L);
		backgroundTaskStatus.setAttribute("phaseIndex", 1);
		backgroundTaskStatus.setAttribute("phasesTotal", 2);

		return new ProcessProgress() {
			{
				percentage = 75;
			}
		};
	}

	@Override
	protected ImportProcess testGetImportProcessesPage_addImportProcess(
			ImportProcess importProcess)
		throws Exception {

		return _addImportProcess(_getCompanyGroupId(), randomImportProcess());
	}

	@Override
	protected ImportProcess testGetSiteImportProcessesPage_addImportProcess(
			String siteExternalReferenceCode, ImportProcess importProcess)
		throws Exception {

		return _addImportProcess(
			_getGroupId(siteExternalReferenceCode), randomImportProcess());
	}

	@Override
	protected Map<String, Map<String, String>>
			testGetSiteImportProcessesPage_getExpectedActions(
				String siteExternalReferenceCode)
		throws Exception {

		return new HashMap<>();
	}

	private ImportProcess _addImportProcess(
			long groupId, ImportProcess importProcess)
		throws Exception {

		return _addImportProcess(
			groupId, importProcess.getName(),
			BackgroundTaskExecutorNames.LAYOUT_IMPORT_BACKGROUND_TASK_EXECUTOR);
	}

	private ImportProcess _addImportProcess(
			long exportImportConfigurationId, long groupId, String name,
			String taskExecutorClassName)
		throws Exception {

		try (LogCapture logCapture1 = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.exportimport.internal.staging.StagingImpl",
				LoggerTestUtil.WARN);
			LogCapture logCapture2 = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.background.task.internal.messaging." +
					"BackgroundTaskMessageListener",
				LoggerTestUtil.WARN)) {

			BackgroundTask backgroundTask =
				_backgroundTaskLocalService.addBackgroundTask(
					TestPropsValues.getUserId(), groupId, name,
					taskExecutorClassName,
					HashMapBuilder.<String, Serializable>put(
						"exportImportConfigurationId",
						exportImportConfigurationId
					).build(),
					null);

			return new ImportProcess() {
				{
					setDateCreated(backgroundTask.getCreateDate());
					setDateModified(backgroundTask.getModifiedDate());
					setId(backgroundTask.getBackgroundTaskId());
					setName(backgroundTask.getName());
				}
			};
		}
	}

	private ImportProcess _addImportProcess(
			long groupId, String name, String taskExecutorClassName)
		throws Exception {

		return _addImportProcess(
			RandomTestUtil.randomLong(), groupId, name, taskExecutorClassName);
	}

	private Layout _addLayoutWithPortlet(Group group, String portletId)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		LayoutTestUtil.addPortletToLayout(layout, portletId);

		return layout;
	}

	private ImportProcess _addPortletImportProcess(
			String name, String portletId)
		throws Exception {

		ExportImportConfiguration exportImportConfiguration =
			ExportImportConfigurationLocalServiceUtil.
				addDraftExportImportConfiguration(
					TestPropsValues.getUserId(),
					ExportImportConfigurationConstants.TYPE_IMPORT_PORTLET,
					HashMapBuilder.<String, Serializable>put(
						"name", name
					).build());

		return _addImportProcess(
			exportImportConfiguration.getExportImportConfigurationId(),
			_getCompanyGroupId(), portletId,
			BackgroundTaskExecutorNames.
				PORTLET_IMPORT_BACKGROUND_TASK_EXECUTOR);
	}

	private void _assertTempFileEntryId(
			long expectedTempFileEntryId, HttpInvoker.HttpResponse httpResponse)
		throws Exception {

		assertHttpResponseStatusCode(200, httpResponse);

		ImportProcess importProcess = ImportProcess.toDTO(
			httpResponse.getContent());

		BackgroundTask backgroundTask =
			_backgroundTaskLocalService.getBackgroundTask(
				importProcess.getId());

		Assert.assertEquals(
			expectedTempFileEntryId,
			MapUtil.getLong(
				backgroundTask.getTaskContextMap(), "tempFileEntryId"));
	}

	private void _deleteTempFileEntries(long groupId) throws Exception {
		String folderName = DigesterUtil.digestHex(
			DigesterUtil.SHA_256,
			"com.liferay.exportimport.rest.resource.v1_0." +
				"ImportPreviewResource");

		long userId = _adminUser.getUserId();

		for (String tempFileName :
				TempFileEntryUtil.getTempFileNames(
					groupId, userId, folderName)) {

			TempFileEntryUtil.deleteTempFileEntry(
				groupId, userId, folderName, tempFileName);
		}
	}

	private File _exportLayoutAsFile(long groupId) throws Exception {
		return _exportLayoutAsFile(groupId, false, null);
	}

	private File _exportLayoutAsFile(
			long groupId, boolean privateLayout, long[] layoutIds,
			String... groupExternalReferenceCodes)
		throws Exception {

		Map<String, Serializable> parameterMap =
			ExportImportConfigurationSettingsMapFactoryUtil.
				buildExportLayoutSettingsMap(
					TestPropsValues.getUser(), groupId, privateLayout,
					layoutIds,
					HashMapBuilder.put(
						PortletDataHandlerKeys.GROUP_EXTERNAL_REFERENCE_CODES,
						() -> {
							if (ArrayUtil.isNotEmpty(
									groupExternalReferenceCodes)) {

								return groupExternalReferenceCodes;
							}

							return null;
						}
					).put(
						PortletDataHandlerKeys.PORTLET_DATA,
						new String[] {Boolean.TRUE.toString()}
					).put(
						PortletDataHandlerKeys.PORTLET_DATA_ALL,
						new String[] {Boolean.TRUE.toString()}
					).build());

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

	private long _getCompanyGroupId() throws Exception {
		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		return group.getGroupId();
	}

	private long _getGroupId(String externalReferenceCode) throws Exception {
		Group group = _groupLocalService.getGroupByExternalReferenceCode(
			externalReferenceCode, TestPropsValues.getCompanyId());

		return group.getGroupId();
	}

	private void _importLayoutSet(
			UnsafeFunction<File, ImportPreview, Exception>
				postImportPreviewUnsafeFunction,
			UnsafeFunction<ImportProcessRequest, ImportProcess, Exception>
				postImportProcessUnsafeFunction,
			boolean privateLayout)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			testGroup, privateLayout, false);

		File file = _exportLayoutAsFile(
			testGroup.getGroupId(), privateLayout,
			new long[] {layout.getLayoutId()});

		_layoutLocalService.deleteLayout(
			layout, ServiceContextTestUtil.getServiceContext());

		postImportPreviewUnsafeFunction.apply(file);

		ImportProcess importProcess = postImportProcessUnsafeFunction.apply(
			new ImportProcessRequest() {
				{
					portletDataHandlers = new PortletDataHandler[] {
						new PortletDataHandler() {
							{
								name =
									"PORTLET_DATA_" +
										LayoutAdminPortletKeys.
											LAYOUT_SET_LAYOUTS;
								portletDataHandlerControls =
									new PortletDataHandlerControl[] {
										new PortletDataHandlerTreeSelection() {
											{
												name = "_layout_set_pages";
												selected = true;
												type =
													PortletDataHandlerControl.
														Type.TREE_SELECTION;
											}
										}
									};
							}
						}
					};
				}
			});

		assertValid(importProcess);

		ExportImportTestUtil.retryAssert(
			1, TimeUnit.SECONDS, 30, TimeUnit.SECONDS,
			() -> {
				BackgroundTask backgroundTask =
					_backgroundTaskLocalService.getBackgroundTask(
						importProcess.getId());

				Assert.assertEquals(
					BackgroundTaskConstants.STATUS_SUCCESSFUL,
					backgroundTask.getStatus());
			});

		Assert.assertNotNull(
			_layoutLocalService.fetchLayoutByUuidAndGroupId(
				layout.getUuid(), testGroup.getGroupId(), privateLayout));
	}

	private ObjectDefinition _publishObjectDefinition(String scope)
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

		return objectDefinition;
	}

	@TestInfo("LPD-102315")
	private void _testGetImportProcessErrorMessageWhenStatusIsSuccessful()
		throws Exception {

		ImportProcess importProcess = _addImportProcess(
			testGroup.getGroupId(), RandomTestUtil.randomString(),
			BackgroundTaskExecutorNames.LAYOUT_IMPORT_BACKGROUND_TASK_EXECUTOR);

		_backgroundTaskLocalService.amendBackgroundTask(
			importProcess.getId(), null, null,
			BackgroundTaskConstants.STATUS_SUCCESSFUL, null, null);

		ImportProcess successfulImportProcess =
			importProcessResource.getImportProcess(importProcess.getId());

		Assert.assertNull(successfulImportProcess.getErrorMessage());
	}

	@TestInfo("LPD-102315")
	private void _testGetImportProcessErrorMessageWhenStatusMessageIsNotJSON()
		throws Exception {

		ImportProcess importProcess = _addImportProcess(
			testGroup.getGroupId(), RandomTestUtil.randomString(),
			BackgroundTaskExecutorNames.LAYOUT_IMPORT_BACKGROUND_TASK_EXECUTOR);

		_backgroundTaskLocalService.amendBackgroundTask(
			importProcess.getId(), null, null,
			BackgroundTaskConstants.STATUS_FAILED, _STATUS_MESSAGE, null);

		ImportProcess failedImportProcess =
			importProcessResource.getImportProcess(importProcess.getId());

		String errorMessage = failedImportProcess.getErrorMessage();

		Assert.assertNotEquals(_STATUS_MESSAGE, errorMessage);
		Assert.assertFalse(errorMessage, errorMessage.contains(".java:"));
		Assert.assertFalse(errorMessage, errorMessage.contains("\tat "));
		Assert.assertFalse(errorMessage, errorMessage.contains("java.lang."));
	}

	@TestInfo("LPD-117648")
	private void _testGetImportProcessesPageWithPortletNames()
		throws Exception {

		String name = "A" + RandomTestUtil.randomString();
		String portletId = RandomTestUtil.randomString();

		ImportProcess importProcess1 = _addPortletImportProcess(
			name, portletId);
		ImportProcess importProcess2 = _addPortletImportProcess(
			"b" + RandomTestUtil.randomString(), portletId);

		Page<ImportProcess> page = importProcessResource.getImportProcessesPage(
			null, portletId, null, null, Pagination.of(1, 10), "name:asc");

		Assert.assertEquals(2, page.getTotalCount());
		Assert.assertEquals(
			Arrays.asList(importProcess1.getId(), importProcess2.getId()),
			TransformUtil.transform(page.getItems(), ImportProcess::getId));

		page = importProcessResource.getImportProcessesPage(
			null, portletId, null, null, Pagination.of(1, 10), "name:desc");

		Assert.assertEquals(
			Arrays.asList(importProcess2.getId(), importProcess1.getId()),
			TransformUtil.transform(page.getItems(), ImportProcess::getId));

		page = importProcessResource.getImportProcessesPage(
			null, portletId, StringUtil.toLowerCase(name), null,
			Pagination.of(1, 10), null);

		Assert.assertEquals(
			Collections.singletonList(importProcess1.getId()),
			TransformUtil.transform(page.getItems(), ImportProcess::getId));

		page = importProcessResource.getImportProcessesPage(
			null, portletId, portletId, null, Pagination.of(1, 10), null);

		Assert.assertEquals(0, page.getTotalCount());

		assertHttpResponseStatusCode(
			404,
			_importProcessResource.getImportProcessesPageHttpResponse(
				null, portletId, null, null, Pagination.of(1, 10), null));

		importProcessResource.deleteImportProcess(importProcess1.getId());
		importProcessResource.deleteImportProcess(importProcess2.getId());
	}

	private void _testPostImportProcessWhenFeatureFlagIsDisabled(
			String featureFlagKey,
			InstanceImportProcessRequest instanceImportProcessRequest)
		throws Exception {

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.vulcan.internal.jaxrs.exception.mapper." +
					"WebApplicationExceptionMapper",
				LoggerTestUtil.WARN);
			SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, featureFlagKey)) {

			assertHttpResponseStatusCode(
				400,
				importProcessResource.postImportProcessHttpResponse(
					null, instanceImportProcessRequest));
		}
	}

	private void _testPostImportProcessWithAssetLibrariesAndSites(
			long exportImportGroupId)
		throws Exception {

		_importPreviewResource.postImportPreview(
			null, null,
			HashMapBuilder.put(
				"file", _exportLayoutAsFile(exportImportGroupId)
			).build());

		InstanceImportProcessRequest instanceImportProcessRequest =
			new InstanceImportProcessRequest() {
				{
					assetLibraries = new AssetLibrary[] {
						new AssetLibrary() {
							{
								externalReferenceCode =
									testDepotEntryGroup.
										getExternalReferenceCode();
							}
						}
					};
					sites = new Site[] {
						new Site() {
							{
								externalReferenceCode =
									testGroup.getExternalReferenceCode();
							}
						}
					};
				}
			};

		ImportProcess importProcess = importProcessResource.postImportProcess(
			null, instanceImportProcessRequest);

		BackgroundTask backgroundTask =
			_backgroundTaskLocalService.getBackgroundTask(
				importProcess.getId());

		ExportImportConfiguration exportImportConfiguration =
			ExportImportConfigurationLocalServiceUtil.
				getExportImportConfiguration(
					MapUtil.getLong(
						backgroundTask.getTaskContextMap(),
						"exportImportConfigurationId"));

		Map<String, Serializable> settingsMap =
			exportImportConfiguration.getSettingsMap();

		Map<String, String[]> parameterMap =
			(Map<String, String[]>)settingsMap.get("parameterMap");

		Assert.assertArrayEquals(
			new String[] {
				testDepotEntryGroup.getExternalReferenceCode(),
				testGroup.getExternalReferenceCode()
			},
			parameterMap.get(
				PortletDataHandlerKeys.GROUP_EXTERNAL_REFERENCE_CODES));

		_testPostImportProcessWhenFeatureFlagIsDisabled(
			"LPD-57655", instanceImportProcessRequest);
		_testPostImportProcessWhenFeatureFlagIsDisabled(
			"LPD-85946", instanceImportProcessRequest);
	}

	@TestInfo("LPD-117620")
	private void _testPostImportProcessWithImportPreviewId(
			long exportImportGroupId,
			UnsafeFunction<File, ImportPreview, Exception>
				postImportPreviewUnsafeFunction,
			UnsafeFunction
				<ImportProcessRequest, HttpInvoker.HttpResponse, Exception>
					postImportProcessUnsafeFunction)
		throws Exception {

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.vulcan.internal.jaxrs.exception.mapper." +
					"WebApplicationExceptionMapper",
				LoggerTestUtil.WARN)) {

			try {
				ImportPreview importPreview1 =
					postImportPreviewUnsafeFunction.apply(
						_exportLayoutAsFile(exportImportGroupId));
				ImportPreview importPreview2 =
					postImportPreviewUnsafeFunction.apply(
						_exportLayoutAsFile(exportImportGroupId));

				Assert.assertNotEquals(
					importPreview1.getId(), importPreview2.getId());

				_assertTempFileEntryId(
					importPreview2.getId(),
					postImportProcessUnsafeFunction.apply(
						new ImportProcessRequest()));

				_assertTempFileEntryId(
					importPreview1.getId(),
					postImportProcessUnsafeFunction.apply(
						new ImportProcessRequest() {
							{
								importPreviewId = importPreview1.getId();
							}
						}));

				assertHttpResponseStatusCode(
					404,
					postImportProcessUnsafeFunction.apply(
						new ImportProcessRequest() {
							{
								importPreviewId = importPreview2.getId();
							}
						}));
			}
			finally {
				_deleteTempFileEntries(exportImportGroupId);
			}
		}
	}

	private void _testPostImportProcessWithImportUpload(
			UnsafeFunction<Layout, File, Exception> exportLayoutUnsafeFunction,
			UnsafeFunction<String, HttpInvoker.HttpResponse, Exception>
				getImportUploadUnsafeFunction,
			Group group, String importUploadsPath,
			UnsafeBiFunction
				<String, ImportProcessRequest, HttpInvoker.HttpResponse,
				 Exception> postImportProcessUnsafeBiFunction,
			UnsafeFunction<ImportUploadRequest, ImportUpload, Exception>
				postImportUploadUnsafeFunction)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		File file = exportLayoutUnsafeFunction.apply(layout);

		_layoutLocalService.deleteLayout(
			layout, ServiceContextTestUtil.getServiceContext());

		byte[] bytes = FileUtil.getBytes(file);

		FileUtil.delete(file);

		ImportUpload importUpload = postImportUploadUnsafeFunction.apply(
			new ImportUploadRequest() {
				{
					setFileName(RandomTestUtil.randomString());
					setSize((long)bytes.length);
				}
			});

		ImportProcessRequest importProcessRequest = new ImportProcessRequest() {
			{
				setImportUploadId(importUpload.getId());
			}
		};

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.vulcan.internal.jaxrs.exception.mapper." +
					"WebApplicationExceptionMapper",
				LoggerTestUtil.WARN)) {

			assertHttpResponseStatusCode(
				400,
				postImportProcessUnsafeBiFunction.apply(
					null, importProcessRequest));
		}

		Assert.assertEquals(
			200,
			ExportImportTestUtil.putImportUploadChunk(
				bytes, _adminUser.getEmailAddress(),
				PropsValues.DEFAULT_ADMIN_PASSWORD,
				StringBundler.concat(
					"http://", testCompany.getVirtualHostname(), ":",
					PortalUtil.getPortalServerPort(false), importUploadsPath,
					"/", importUpload.getId(), "/chunks/0")));

		ExportImportTestUtil.retryAssert(
			1, TimeUnit.SECONDS, 30, TimeUnit.SECONDS,
			() -> {
				HttpInvoker.HttpResponse httpResponse =
					getImportUploadUnsafeFunction.apply(importUpload.getId());

				ImportUpload validatingImportUpload = ImportUpload.toDTO(
					httpResponse.getContent());

				Assert.assertEquals(
					ImportUpload.Status.READY,
					validatingImportUpload.getStatus());
			});

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.vulcan.internal.jaxrs.exception.mapper." +
					"WebApplicationExceptionMapper",
				LoggerTestUtil.WARN)) {

			assertHttpResponseStatusCode(
				400,
				postImportProcessUnsafeBiFunction.apply(
					BlogsPortletKeys.BLOGS, importProcessRequest));
		}

		HttpInvoker.HttpResponse httpResponse =
			postImportProcessUnsafeBiFunction.apply(null, importProcessRequest);

		assertHttpResponseStatusCode(200, httpResponse);

		ImportProcess importProcess = ImportProcess.toDTO(
			httpResponse.getContent());

		Assert.assertEquals(
			importUpload.getFileName(), importProcess.getName());

		ExportImportTestUtil.retryAssert(
			1, TimeUnit.SECONDS, 30, TimeUnit.SECONDS,
			() -> {
				BackgroundTask backgroundTask =
					_backgroundTaskLocalService.getBackgroundTask(
						importProcess.getId());

				Assert.assertEquals(
					BackgroundTaskConstants.STATUS_SUCCESSFUL,
					backgroundTask.getStatus());
			});

		Assert.assertEquals(
			0,
			_backgroundTaskLocalService.getBackgroundTasksCount(
				group.getGroupId(), importUpload.getId(),
				ExportImportBackgroundTaskExecutorNames.
					IMPORT_PREVIEW_BACKGROUND_TASK_EXECUTOR));
		Assert.assertNotNull(
			_layoutLocalService.fetchLayoutByUuidAndGroupId(
				layout.getUuid(), group.getGroupId(), false));
		assertHttpResponseStatusCode(
			404, getImportUploadUnsafeFunction.apply(importUpload.getId()));
	}

	private void _testPostImportProcessWithLayoutSet(
			UnsafeFunction<File, ImportPreview, Exception>
				postImportPreviewUnsafeFunction,
			UnsafeFunction<ImportProcessRequest, ImportProcess, Exception>
				postImportProcessUnsafeFunction)
		throws Exception {

		_importLayoutSet(
			postImportPreviewUnsafeFunction, postImportProcessUnsafeFunction,
			false);
		_importLayoutSet(
			postImportPreviewUnsafeFunction, postImportProcessUnsafeFunction,
			true);
	}

	@TestInfo("LPD-45048")
	private void _testPostImportProcessWithObjectDefinition(
			UnsafeSupplier<File, Exception> exportFileUnsafeSupplier,
			ObjectDefinition objectDefinition, long objectEntryGroupId,
			UnsafeFunction<File, ImportPreview, Exception>
				postImportPreviewUnsafeFunction,
			UnsafeFunction<ImportProcessRequest, ImportProcess, Exception>
				postImportProcessUnsafeFunction)
		throws Exception {

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectEntryGroupId, objectDefinition,
			HashMapBuilder.<String, Serializable>put(
				"textField", RandomTestUtil.randomString()
			).build());

		File file = exportFileUnsafeSupplier.get();

		_objectEntryLocalService.deleteObjectEntry(
			objectEntry.getObjectEntryId());

		postImportPreviewUnsafeFunction.apply(file);

		ImportProcessRequest importProcessRequest = new ImportProcessRequest();

		importProcessRequest.setPortletDataHandlers(
			new PortletDataHandler[] {
				new PortletDataHandler() {
					{
						name =
							"PORTLET_DATA_" + objectDefinition.getPortletId();
					}
				}
			});

		ImportProcess importProcess = postImportProcessUnsafeFunction.apply(
			importProcessRequest);

		assertValid(importProcess);

		ExportImportTestUtil.retryAssert(
			1, TimeUnit.SECONDS, 30, TimeUnit.SECONDS,
			() -> {
				BackgroundTask backgroundTask =
					_backgroundTaskLocalService.getBackgroundTask(
						importProcess.getId());

				Assert.assertEquals(
					BackgroundTaskConstants.STATUS_SUCCESSFUL,
					backgroundTask.getStatus());
			});

		Assert.assertNotNull(
			_objectEntryLocalService.fetchObjectEntry(
				objectEntry.getExternalReferenceCode(), objectEntryGroupId,
				objectDefinition.getObjectDefinitionId()));
	}

	private void _testPostImportProcessWithPreviewForOtherGroup(
			long exportImportGroupId,
			UnsafeFunction<File, ImportPreview, Exception>
				postImportPreviewUnsafeFunction,
			UnsafeFunction
				<ImportProcessRequest, HttpInvoker.HttpResponse, Exception>
					postImportProcessUnsafeFunction)
		throws Exception {

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.vulcan.internal.jaxrs.exception.mapper." +
					"WebApplicationExceptionMapper",
				LoggerTestUtil.WARN)) {

			try {
				ImportPreview importPreview =
					postImportPreviewUnsafeFunction.apply(
						_exportLayoutAsFile(exportImportGroupId));

				assertHttpResponseStatusCode(
					404,
					postImportProcessUnsafeFunction.apply(
						new ImportProcessRequest()));
				assertHttpResponseStatusCode(
					404,
					postImportProcessUnsafeFunction.apply(
						new ImportProcessRequest() {
							{
								importPreviewId = importPreview.getId();
							}
						}));
			}
			finally {
				_deleteTempFileEntries(exportImportGroupId);
			}
		}
	}

	private void _testPostImportProcessWithSettings(
			long exportImportGroupId,
			UnsafeFunction<File, ImportPreview, Exception>
				postImportPreviewUnsafeFunction,
			UnsafeFunction<ImportProcessRequest, ImportProcess, Exception>
				postImportProcessUnsafeFunction)
		throws Exception {

		File file = _exportLayoutAsFile(exportImportGroupId);

		postImportPreviewUnsafeFunction.apply(file);

		ImportProcessRequest importProcessRequest = new ImportProcessRequest() {
			{
				dataStrategy = DataStrategy.COPY_AS_NEW;
				deletions = true;
				permissions = true;
				userIdStrategy = UserIdStrategy.ALWAYS_CURRENT_USER_ID;
			}
		};

		ImportProcess importProcess = postImportProcessUnsafeFunction.apply(
			importProcessRequest);

		BackgroundTask backgroundTask =
			_backgroundTaskLocalService.getBackgroundTask(
				importProcess.getId());

		long exportImportConfigurationId = MapUtil.getLong(
			backgroundTask.getTaskContextMap(), "exportImportConfigurationId");

		ExportImportConfiguration exportImportConfiguration =
			ExportImportConfigurationLocalServiceUtil.
				getExportImportConfiguration(exportImportConfigurationId);

		Map<String, Serializable> settingsMap =
			exportImportConfiguration.getSettingsMap();

		Map<String, String[]> parameterMap =
			(Map<String, String[]>)settingsMap.get("parameterMap");

		Assert.assertEquals(
			PortletDataHandlerKeys.DATA_STRATEGY_COPY_AS_NEW,
			MapUtil.getString(
				parameterMap, PortletDataHandlerKeys.DATA_STRATEGY));
		Assert.assertTrue(
			MapUtil.getBoolean(parameterMap, PortletDataHandlerKeys.DELETIONS));
		Assert.assertTrue(
			MapUtil.getBoolean(
				parameterMap, PortletDataHandlerKeys.PERMISSIONS));
		Assert.assertEquals(
			UserIdStrategy.ALWAYS_CURRENT_USER_ID,
			MapUtil.getString(
				parameterMap, PortletDataHandlerKeys.USER_ID_STRATEGY));
	}

	@TestInfo("LPD-76327")
	private void _testPostImportProcessWithoutObjectDefinition(
			UnsafeSupplier<File, Exception> exportFileUnsafeSupplier,
			ObjectDefinition objectDefinition, long objectEntryGroupId,
			UnsafeFunction<File, ImportPreview, Exception>
				postImportPreviewUnsafeFunction,
			UnsafeFunction<ImportProcessRequest, ImportProcess, Exception>
				postImportProcessUnsafeFunction)
		throws Exception {

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectEntryGroupId, objectDefinition,
			HashMapBuilder.<String, Serializable>put(
				"textField", RandomTestUtil.randomString()
			).build());

		File file = exportFileUnsafeSupplier.get();

		String portletId = objectDefinition.getPortletId();

		_objectEntryLocalService.deleteObjectEntry(
			objectEntry.getObjectEntryId());

		_objectDefinitionLocalService.deleteObjectDefinition(
			objectDefinition.getObjectDefinitionId());

		postImportPreviewUnsafeFunction.apply(file);

		ImportProcessRequest importProcessRequest = new ImportProcessRequest();

		importProcessRequest.setPortletDataHandlers(
			new PortletDataHandler[] {
				new PortletDataHandler() {
					{
						name = "PORTLET_DATA_" + portletId;
					}
				}
			});

		ImportProcess importProcess = postImportProcessUnsafeFunction.apply(
			importProcessRequest);

		assertValid(importProcess);

		ExportImportTestUtil.retryAssert(
			1, TimeUnit.SECONDS, 30, TimeUnit.SECONDS,
			() -> {
				BackgroundTask backgroundTask =
					_backgroundTaskLocalService.getBackgroundTask(
						importProcess.getId());

				Assert.assertEquals(
					BackgroundTaskConstants.STATUS_COMPLETED_WITH_ERRORS,
					backgroundTask.getStatus());
			});
	}

	private void _testPostImportProcessWithoutPreview(
			UnsafeFunction
				<ImportProcessRequest, HttpInvoker.HttpResponse, Exception>
					unsafeFunction)
		throws Exception {

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.vulcan.internal.jaxrs.exception.mapper." +
					"WebApplicationExceptionMapper",
				LoggerTestUtil.WARN)) {

			assertHttpResponseStatusCode(
				404, unsafeFunction.apply(new ImportProcessRequest()));
		}
	}

	private void _testPostSiteImportProcessWithLayoutSetPrototypeGroup()
		throws Exception {

		_layoutSetPrototype = LayoutTestUtil.addLayoutSetPrototype(
			RandomTestUtil.randomString());

		Group group = _layoutSetPrototype.getGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			group, false, false);

		File file = _exportLayoutAsFile(
			group.getGroupId(), false, new long[] {layout.getLayoutId()});

		_layoutLocalService.deleteLayout(
			layout, ServiceContextTestUtil.getServiceContext());

		String externalReferenceCode = group.getExternalReferenceCode();

		_importPreviewResource.postSiteImportPreview(
			externalReferenceCode, null, null, null,
			HashMapBuilder.put(
				"file", file
			).build());

		ImportProcess importProcess =
			importProcessResource.postSiteImportProcess(
				externalReferenceCode, null, null, new ImportProcessRequest());

		ExportImportTestUtil.retryAssert(
			1, TimeUnit.SECONDS, 30, TimeUnit.SECONDS,
			() -> {
				BackgroundTask backgroundTask =
					_backgroundTaskLocalService.getBackgroundTask(
						importProcess.getId());

				Assert.assertEquals(
					BackgroundTaskConstants.STATUS_SUCCESSFUL,
					backgroundTask.getStatus());
			});

		Assert.assertNotNull(
			_layoutLocalService.fetchLayoutByUuidAndGroupId(
				layout.getUuid(), group.getGroupId(), true));
		Assert.assertNull(
			_layoutLocalService.fetchLayoutByUuidAndGroupId(
				layout.getUuid(), group.getGroupId(), false));
	}

	private void _testPostSiteImportProcessWithScope(
			String externalReferenceCode, String portletId)
		throws Exception {

		Layout layout = _addLayoutWithPortlet(testGroup, portletId);

		File file = _exportPortletAsFile(
			testGroup.getGroupId(), layout.getPlid(), portletId);

		layout = LayoutTestUtil.addTypePortletLayout(testGroup);

		Group scopeGroup = GroupTestUtil.addGroup(
			TestPropsValues.getUserId(), testGroup.getGroupId(), layout);

		LayoutTestUtil.addPortletToLayout(
			layout, portletId,
			HashMapBuilder.put(
				"lfrScopeLayoutUuid", new String[] {layout.getUuid()}
			).put(
				"lfrScopeType", new String[] {"layout"}
			).build());

		_importPreviewResource.postSiteImportPreview(
			externalReferenceCode, portletId, layout.getExternalReferenceCode(),
			null,
			HashMapBuilder.put(
				"file", file
			).build());

		ImportProcess importProcess =
			importProcessResource.postSiteImportProcess(
				externalReferenceCode, portletId,
				layout.getExternalReferenceCode(), new ImportProcessRequest());

		ExportImportTestUtil.assertBackgroundTaskSuccessful(
			importProcess.getId());

		BackgroundTask backgroundTask =
			_backgroundTaskLocalService.getBackgroundTask(
				importProcess.getId());

		Assert.assertEquals(
			scopeGroup.getGroupId(), backgroundTask.getGroupId());

		Page<ImportProcess> page =
			importProcessResource.getSiteImportProcessesPage(
				externalReferenceCode, null, portletId, null,
				layout.getExternalReferenceCode(), null, Pagination.of(1, 10),
				null);

		assertContains(importProcess, (List<ImportProcess>)page.getItems());

		Layout globalLayout = LayoutTestUtil.addTypePortletLayout(testGroup);

		LayoutTestUtil.addPortletToLayout(
			globalLayout, portletId,
			HashMapBuilder.put(
				"lfrScopeType", new String[] {"company"}
			).build());

		_importPreviewResource.postSiteImportPreview(
			externalReferenceCode, portletId,
			globalLayout.getExternalReferenceCode(), null,
			HashMapBuilder.put(
				"file", file
			).build());

		importProcess = importProcessResource.postSiteImportProcess(
			externalReferenceCode, portletId,
			globalLayout.getExternalReferenceCode(),
			new ImportProcessRequest());

		backgroundTask = _backgroundTaskLocalService.getBackgroundTask(
			importProcess.getId());

		Group companyGroup = _groupLocalService.getCompanyGroup(
			testCompany.getCompanyId());

		Assert.assertEquals(
			companyGroup.getGroupId(), backgroundTask.getGroupId());
	}

	private void _testPostSiteImportProcessWithSitePage(
			String externalReferenceCode, String portletId)
		throws Exception {

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.vulcan.internal.jaxrs.exception.mapper." +
					"WebApplicationExceptionMapper",
				LoggerTestUtil.WARN)) {

			assertHttpResponseStatusCode(
				400,
				importProcessResource.postSiteImportProcessHttpResponse(
					externalReferenceCode, null, RandomTestUtil.randomString(),
					new ImportProcessRequest()));
			assertHttpResponseStatusCode(
				400,
				importProcessResource.postSiteImportProcessHttpResponse(
					externalReferenceCode, portletId,
					RandomTestUtil.randomString(), new ImportProcessRequest()));
		}
	}

	private InstanceImportProcessRequest _toInstanceImportProcessRequest(
		ImportProcessRequest importProcessRequest) {

		return InstanceImportProcessRequest.toDTO(
			importProcessRequest.toString());
	}

	private static final String _STATUS_MESSAGE =
		"java.lang.NullPointerException\n\tat com.liferay.exportimport." +
			"internal.controller.LayoutImportController.importFile(" +
				"LayoutImportController.java:181)";

	private User _adminUser;

	@Inject
	private BackgroundTaskLocalService _backgroundTaskLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	private ImportPreviewResource _importPreviewResource;
	private ImportProcessResource _importProcessResource;
	private ImportUploadResource _importUploadResource;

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
	private UserLocalService _userLocalService;

}