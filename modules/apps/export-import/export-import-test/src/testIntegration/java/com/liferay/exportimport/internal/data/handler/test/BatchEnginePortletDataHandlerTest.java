/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.data.handler.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountRole;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountRoleLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.categories.admin.web.constants.AssetCategoriesAdminPortletKeys;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.batch.engine.BatchEngineTaskExecuteStatus;
import com.liferay.batch.engine.service.BatchEngineImportTaskLocalService;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.constants.DLPortletKeys;
import com.liferay.document.library.helper.DLURLHelper;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.document.library.test.util.DLTestUtil;
import com.liferay.exportimport.data.handler.base.BaseStagedModelDataHandler;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationSettingsMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.constants.ExportImportConfigurationConstants;
import com.liferay.exportimport.kernel.exception.MissingPortletDataHandlerException;
import com.liferay.exportimport.kernel.lar.ExportImportDateUtil;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.kernel.lar.ManifestSummary;
import com.liferay.exportimport.kernel.lar.PortletDataContext;
import com.liferay.exportimport.kernel.lar.PortletDataContextFactoryUtil;
import com.liferay.exportimport.kernel.lar.PortletDataException;
import com.liferay.exportimport.kernel.lar.PortletDataHandler;
import com.liferay.exportimport.kernel.lar.PortletDataHandlerControl;
import com.liferay.exportimport.kernel.lar.PortletDataHandlerKeys;
import com.liferay.exportimport.kernel.lar.StagedModelDataHandler;
import com.liferay.exportimport.kernel.lar.UserIdStrategy;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalService;
import com.liferay.exportimport.kernel.service.ExportImportLocalService;
import com.liferay.exportimport.kernel.service.StagingLocalService;
import com.liferay.exportimport.portlet.data.handler.provider.PortletDataHandlerProvider;
import com.liferay.exportimport.report.constants.ExportImportReportEntryConstants;
import com.liferay.exportimport.report.model.ExportImportReportEntry;
import com.liferay.exportimport.report.service.ExportImportReportEntryLocalService;
import com.liferay.exportimport.test.util.ExportImportTestUtil;
import com.liferay.exportimport.vulcan.batch.engine.ExportImportVulcanBatchEngineTaskItemDelegate;
import com.liferay.friendly.url.model.FriendlyURLEntry;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.layout.page.template.admin.constants.LayoutPageTemplateAdminPortletKeys;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.service.ListTypeDefinitionLocalService;
import com.liferay.list.type.service.ListTypeEntryLocalService;
import com.liferay.notification.constants.NotificationConstants;
import com.liferay.notification.constants.NotificationPortletKeys;
import com.liferay.notification.constants.NotificationRecipientConstants;
import com.liferay.notification.constants.NotificationRecipientSettingConstants;
import com.liferay.notification.constants.NotificationTemplateConstants;
import com.liferay.notification.context.NotificationContext;
import com.liferay.notification.model.NotificationRecipient;
import com.liferay.notification.model.NotificationRecipientSetting;
import com.liferay.notification.model.NotificationTemplate;
import com.liferay.notification.model.NotificationTemplateAttachment;
import com.liferay.notification.service.NotificationTemplateAttachmentLocalService;
import com.liferay.notification.service.NotificationTemplateLocalService;
import com.liferay.notification.test.util.NotificationTemplateUtil;
import com.liferay.notification.util.NotificationRecipientSettingUtil;
import com.liferay.object.comment.ObjectEntryComment;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectPortletKeys;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.definition.notification.term.util.ObjectDefinitionNotificationTermUtil;
import com.liferay.object.exception.NoSuchObjectEntryException;
import com.liferay.object.field.builder.EmailAddressObjectFieldBuilder;
import com.liferay.object.field.builder.PicklistObjectFieldBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.setting.builder.ObjectFieldSettingBuilder;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectDefinitionSetting;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectDefinitionSettingLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectEntryTestUtil;
import com.liferay.object.test.util.ObjectRelationshipTestUtil;
import com.liferay.object.test.util.TreeTestUtil;
import com.liferay.object.tree.Tree;
import com.liferay.petra.function.UnsafeBiConsumer;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.backgroundtask.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskManagerUtil;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.comment.Comment;
import com.liferay.portal.kernel.comment.CommentManager;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.SystemEvent;
import com.liferay.portal.kernel.model.SystemEventConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.model.WorkflowDefinitionLink;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.sanitizer.SanitizerUtil;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.search.filter.Filter;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.ResourceActionsUtil;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.SystemEventLocalService;
import com.liferay.portal.kernel.service.UserGroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserGroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.CalendarFactoryUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LinkedHashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.ObjectValuePair;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.TempFileEntryUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowDefinition;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.kernel.xml.SAXReader;
import com.liferay.portal.language.override.constants.PLOPortletKeys;
import com.liferay.portal.language.override.model.PLOEntry;
import com.liferay.portal.language.override.service.PLOEntryLocalService;
import com.liferay.portal.odata.entity.DateTimeEntityField;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.batch.engine.VulcanBatchEngineTaskItemDelegate;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;
import com.liferay.portal.vulcan.resource.EntityModelResource;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;
import com.liferay.portal.workflow.constants.WorkflowDefinitionConstants;
import com.liferay.portal.workflow.constants.WorkflowPortletKeys;
import com.liferay.portal.workflow.kaleo.model.KaleoDefinition;
import com.liferay.portal.workflow.kaleo.model.KaleoDefinitionVersion;
import com.liferay.portal.workflow.kaleo.model.KaleoNode;
import com.liferay.portal.workflow.kaleo.model.KaleoNotification;
import com.liferay.portal.workflow.kaleo.model.KaleoNotificationRecipient;
import com.liferay.portal.workflow.kaleo.model.KaleoTask;
import com.liferay.portal.workflow.kaleo.model.KaleoTaskAssignment;
import com.liferay.portal.workflow.kaleo.service.KaleoDefinitionLocalService;
import com.liferay.portal.workflow.kaleo.service.KaleoDefinitionVersionLocalService;
import com.liferay.portal.workflow.kaleo.service.KaleoNotificationLocalService;
import com.liferay.portal.workflow.kaleo.service.KaleoNotificationRecipientLocalService;
import com.liferay.portal.workflow.kaleo.service.KaleoTaskAssignmentLocalService;
import com.liferay.portal.workflow.kaleo.service.KaleoTaskLocalService;
import com.liferay.portal.workflow.manager.WorkflowDefinitionManager;
import com.liferay.staging.StagingGroupHelper;

import jakarta.portlet.GenericPortlet;
import jakarta.portlet.Portlet;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.UriInfo;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.Serializable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.Dictionary;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.junit.After;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

/**
 * @author Vendel Toreki
 * @author Petteri Karttunen
 */
@RunWith(Arquillian.class)
public class BatchEnginePortletDataHandlerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule liferayIntegrationTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@BeforeClass
	public static void setUpClass() throws PortalException {
		Bundle bundle = FrameworkUtil.getBundle(
			BatchEnginePortletDataHandlerTest.class);

		_bundleContext = bundle.getBundleContext();
	}

	@After
	public void tearDown() throws Exception {
		for (WorkflowDefinition workflowDefinition : _workflowDefinitions) {
			_deleteWorkflowDefinition(
				_fetchWorkflowDefinition(
					workflowDefinition.getExternalReferenceCode()));
		}

		_workflowDefinitions.clear();

		for (ObjectDefinition objectDefinition : _objectDefinitions) {
			ObjectDefinition existingObjectDefinition =
				_objectDefinitionLocalService.fetchObjectDefinition(
					objectDefinition.getObjectDefinitionId());

			if (existingObjectDefinition == null) {
				continue;
			}

			_objectDefinitionLocalService.deleteObjectDefinition(
				existingObjectDefinition);
		}

		_objectDefinitions.clear();
	}

	@Test
	@TestInfo("LPD-51604")
	public void testEnableLocalStaging() throws Exception {
		Group group = GroupTestUtil.addGroup();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.exportimport.internal.lifecycle." +
					"LoggerExportImportLifecycleListener",
				LoggerTestUtil.ERROR)) {

			_stagingLocalService.enableLocalStaging(
				TestPropsValues.getUserId(), group, false, false,
				ServiceContextTestUtil.getServiceContext(
					group.getGroupId(), TestPropsValues.getUserId()));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			for (LogEntry logEntry : logEntries) {
				String message = logEntry.getMessage();

				Assert.assertFalse(
					message,
					message.contains(
						"Portlet export failed for portlet com_liferay_object" +
							"_web_internal_object_definitions_portlet" +
								"_ObjectDefinitionsPortlet"));
			}

			Assert.assertTrue(logEntries.toString(), logEntries.isEmpty());
		}
	}

	@Test
	@TestInfo("LPD-82310")
	public void testEnableLocalStagingWithDeletedLayout() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		_layoutLocalService.deleteLayout(
			layout,
			ServiceContextTestUtil.getServiceContext(
				group.getGroupId(), TestPropsValues.getUserId()));

		SystemEvent systemEvent = _systemEventLocalService.fetchSystemEvent(
			group.getGroupId(),
			_classNameLocalService.getClassNameId(Layout.class),
			layout.getPlid(), SystemEventConstants.TYPE_DELETE);

		Assert.assertNotNull(systemEvent);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.batch.engine.internal." +
					"BatchEngineImportTaskExecutorImpl",
				LoggerTestUtil.ERROR)) {

			_stagingLocalService.enableLocalStaging(
				TestPropsValues.getUserId(), group, false, false,
				ServiceContextTestUtil.getServiceContext(
					group.getGroupId(), TestPropsValues.getUserId()));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertTrue(logEntries.toString(), logEntries.isEmpty());
		}

		Assert.assertNull(
			_systemEventLocalService.fetchSystemEvent(
				group.getGroupId(),
				_classNameLocalService.getClassNameId(Layout.class),
				layout.getPlid(), SystemEventConstants.TYPE_DELETE));
	}

	@Test
	@TestInfo("LPD-61995")
	public void testEnableLocalStagingWithSiteScopedObjectDefinition()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		_addObjectDefinition(ObjectDefinitionConstants.SCOPE_SITE);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.exportimport.internal.lifecycle." +
					"ExportImportProcessCallbackLifecycleListener",
				LoggerTestUtil.ERROR)) {

			_stagingLocalService.enableLocalStaging(
				TestPropsValues.getUserId(), group, false, false,
				ServiceContextTestUtil.getServiceContext(
					group.getGroupId(), TestPropsValues.getUserId()));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertTrue(logEntries.toString(), logEntries.isEmpty());
		}
	}

	@Test
	@TestInfo("LPD-50142")
	public void testExportImportCompanyObjectEntries() throws Exception {
		_testExportImportObjectEntriesToSameGroup(
			_stagingGroupHelper.fetchCompanyGroup(
				TestPropsValues.getCompanyId()),
			ObjectDefinitionConstants.SCOPE_COMPANY);
	}

	@Test
	@TestInfo("LPD-66540")
	public void testExportImportCompanyObjectEntriesWithAccountEntryRestriction()
		throws Exception {

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService,
				_objectDefinitionLocalService.fetchObjectDefinition(
					TestPropsValues.getCompanyId(),
					AccountEntry.class.getSimpleName()),
				objectDefinition);

		ObjectField accountObjectField =
			_objectFieldLocalService.fetchObjectField(
				objectRelationship.getObjectFieldId2());

		objectDefinition.setAccountEntryRestrictedObjectFieldId(
			accountObjectField.getObjectFieldId());

		objectDefinition.setAccountEntryRestricted(true);

		objectDefinition = _objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		String accountEntryName = RandomTestUtil.randomString();

		AccountEntry accountEntry = _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, TestPropsValues.getUserId(),
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT, accountEntryName,
			null, null, null, null, null,
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext());

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			GroupConstants.DEFAULT_PARENT_GROUP_ID, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				accountObjectField.getName(), accountEntry.getAccountEntryId()
			).put(
				"textField", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_objectEntryLocalService.deleteObjectEntry(objectEntry);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).executeImport();

		ObjectEntry importedObjectEntry =
			_objectEntryLocalService.getObjectEntry(
				objectEntry.getExternalReferenceCode(),
				objectEntry.getGroupId(),
				objectDefinition.getObjectDefinitionId());

		AccountEntry importedAccountEntry =
			_accountEntryLocalService.fetchAccountEntry(
				GetterUtil.getLong(
					importedObjectEntry.getValues(
					).get(
						accountObjectField.getName()
					)));

		Assert.assertNotNull(importedAccountEntry);
		Assert.assertEquals(
			accountEntry.getAccountEntryId(),
			importedAccountEntry.getAccountEntryId());

		_objectEntryLocalService.deleteObjectEntry(importedObjectEntry);

		_accountEntryLocalService.deleteAccountEntry(accountEntry);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).executeImport();

		importedObjectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getExternalReferenceCode(), objectEntry.getGroupId(),
			objectDefinition.getObjectDefinitionId());

		importedAccountEntry = _accountEntryLocalService.fetchAccountEntry(
			GetterUtil.getLong(
				importedObjectEntry.getValues(
				).get(
					accountObjectField.getName()
				)));

		Assert.assertEquals(accountEntryName, importedAccountEntry.getName());
	}

	@Test
	@TestInfo("LPD-43217")
	public void testExportImportCompanyObjectEntriesWithAlwaysCurrentUser()
		throws Exception {

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		User user = UserTestUtil.addUser();

		_users.add(user);

		ObjectEntry objectEntry = _addTextObjectEntry(
			GroupConstants.DEFAULT_PARENT_GROUP_ID, user.getUserId(),
			objectDefinition);

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_objectEntryLocalService.deleteObjectEntry(objectEntry);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).withUserIdStrategy(
			UserIdStrategy.ALWAYS_CURRENT_USER_ID
		).executeImport();

		ObjectEntry importedObjectEntry =
			_objectEntryLocalService.getObjectEntry(
				objectEntry.getExternalReferenceCode(),
				objectEntry.getGroupId(),
				objectDefinition.getObjectDefinitionId());

		Assert.assertEquals(
			TestPropsValues.getUserId(), importedObjectEntry.getUserId());
	}

	@Test
	@TestInfo("LPD-65043")
	public void testExportImportCompanyObjectEntriesWithDateRange()
		throws Exception {

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry objectEntry = _addTextObjectEntry(
			GroupConstants.DEFAULT_PARENT_GROUP_ID, TestPropsValues.getUserId(),
			objectDefinition);

		ObjectDefinition systemObjectDefinition =
			_objectDefinitionLocalService.fetchSystemObjectDefinition(
				TestPropsValues.getCompanyId(), "FunctionalCookieEntry");

		ObjectEntry systemObjectEntry = _addSystemObjectEntry(
			systemObjectDefinition);

		Date date = new Date();

		File larFile = new ExportImportExecutor(
		).withDateRange(
			new Date(date.getTime() - (2 * Time.DAY)),
			new Date(date.getTime() - Time.DAY)
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).withObjectEntries(
			systemObjectDefinition
		).executeExport();

		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_objectEntryLocalService.deleteObjectEntry(systemObjectEntry);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).withObjectEntries(
			systemObjectDefinition
		).executeImport();

		Assert.assertEquals(
			0,
			_objectEntryLocalService.getObjectEntriesCount(
				objectDefinition.getObjectDefinitionId()));

		_assertNull(
			systemObjectDefinition.getObjectDefinitionId(), systemObjectEntry);

		objectEntry = _addTextObjectEntry(
			GroupConstants.DEFAULT_PARENT_GROUP_ID, TestPropsValues.getUserId(),
			objectDefinition);
		systemObjectEntry = _addSystemObjectEntry(systemObjectDefinition);

		larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLastHours(
			12
		).withObjectEntries(
			objectDefinition
		).withObjectEntries(
			systemObjectDefinition
		).executeExport();

		_objectEntryLocalService.deleteObjectEntry(objectEntry);
		_objectEntryLocalService.deleteObjectEntry(systemObjectEntry);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).withObjectEntries(
			systemObjectDefinition
		).executeImport();

		Assert.assertEquals(
			1,
			_objectEntryLocalService.getObjectEntriesCount(
				objectDefinition.getObjectDefinitionId()));

		ObjectEntry importedSystemObjectEntry =
			_objectEntryLocalService.fetchObjectEntry(
				systemObjectEntry.getExternalReferenceCode(),
				systemObjectEntry.getGroupId(),
				systemObjectDefinition.getObjectDefinitionId());

		Assert.assertNotNull(importedSystemObjectEntry);

		_objectEntryLocalService.deleteObjectEntry(importedSystemObjectEntry);
	}

	@Test
	public void testExportImportCompanyObjectEntriesWithError()
		throws Exception {

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry[] objectEntries = _addObjectEntries(
			DLTestUtil.randomTextFileBytes(), 3, 0L, objectDefinition);

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_deleteObjectEntries(objectEntries);

		ObjectEntry objectEntry = objectEntries[1];

		Map<String, Serializable> values = objectEntry.getValues();

		ObjectEntry duplicateObjectEntry = _addObjectEntry(
			DLTestUtil.randomTextFileBytes(),
			GroupConstants.DEFAULT_PARENT_GROUP_ID, objectDefinition,
			values.get(_OBJECT_FIELD_NAME_TEXT));

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.batch.engine.internal." +
					"BatchEngineImportTaskExecutorImpl",
				LoggerTestUtil.OFF)) {

			new ExportImportExecutor(
			).withGroupId(
				group.getGroupId()
			).withLARFile(
				larFile
			).withObjectEntries(
				objectDefinition
			).executeImport();
		}

		List<ObjectEntry> objectEntriesList =
			_objectEntryLocalService.getObjectEntries(
				GroupConstants.DEFAULT_PARENT_GROUP_ID,
				objectDefinition.getObjectDefinitionId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS);

		Assert.assertEquals(
			objectEntriesList.toString(), 3, objectEntriesList.size());

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(
				objectEntry.getExternalReferenceCode(),
				objectEntry.getGroupId(),
				objectDefinition.getObjectDefinitionId()));
		Assert.assertNotEquals(
			objectEntry.getExternalReferenceCode(),
			duplicateObjectEntry.getExternalReferenceCode());
		Assert.assertTrue(
			ListUtil.exists(
				_batchEngineImportTaskLocalService.getBatchEngineImportTasks(
					BatchEngineTaskExecuteStatus.COMPLETED.toString()),
				batchEngineImportTask -> Objects.equals(
					batchEngineImportTask.getTaskItemDelegateName(),
					objectDefinition.getName())));
	}

	@Test
	@TestInfo("LPD-43217")
	public void testExportImportCompanyObjectEntriesWithExistingOriginalCreator()
		throws Exception {

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		User user = UserTestUtil.addUser();

		_users.add(user);

		ObjectEntry objectEntry = _addTextObjectEntry(
			GroupConstants.DEFAULT_PARENT_GROUP_ID, user.getUserId(),
			objectDefinition);

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_objectEntryLocalService.deleteObjectEntry(objectEntry);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).withUserIdStrategy(
			UserIdStrategy.CURRENT_USER_ID
		).executeImport();

		ObjectEntry importedObjectEntry =
			_objectEntryLocalService.getObjectEntry(
				objectEntry.getExternalReferenceCode(),
				objectEntry.getGroupId(),
				objectDefinition.getObjectDefinitionId());

		Assert.assertEquals(user.getUserId(), importedObjectEntry.getUserId());
	}

	@Test
	@TestInfo({"LPD-49421", "LPD-50142", "LPD-77963"})
	public void testExportImportCompanyObjectEntriesWithIndividualDeletions()
		throws Exception {

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		byte[] bytes = DLTestUtil.randomTextFileBytes();

		ObjectEntry[] objectEntries = _addObjectEntries(
			bytes, 3, GroupConstants.DEFAULT_PARENT_GROUP_ID, objectDefinition);

		File larFile1 = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_deleteObjectEntries(objectEntries[0], objectEntries[1]);

		File larFile2 = new ExportImportExecutor(
		).withDeletions(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				objectEntries[0].getExternalReferenceCode(),
				objectEntries[1].getExternalReferenceCode()
			).toString(),
			_getExternalReferenceCodesJSONArray(
				objectDefinition.getExternalReferenceCode() +
					_FILE_NAME_SUFFIX_DELETIONS,
				larFile2, group.getGroupId()
			).toString(),
			JSONCompareMode.LENIENT);
		JSONAssert.assertEquals(
			JSONUtil.putAll(
			).toString(),
			_getClassExternalReferenceCodesJSONArray(
				larFile2, group.getGroupId()
			).toString(),
			JSONCompareMode.STRICT);

		_deleteObjectEntries(objectEntries[2]);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile1
		).withObjectEntries(
			objectDefinition
		).executeImport();

		_assertObjectEntries(
			bytes, false, objectDefinition.getObjectDefinitionId(),
			objectEntries);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile2
		).withObjectEntries(
			objectDefinition
		).executeImport();

		_assertObjectEntries(
			bytes, false, objectDefinition.getObjectDefinitionId(),
			objectEntries);

		new ExportImportExecutor(
		).withDeletions(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile2
		).withObjectEntries(
			objectDefinition
		).executeImport();

		_assertObjectEntries(
			bytes, false, objectDefinition.getObjectDefinitionId(),
			objectEntries[2]);
		_assertNull(
			objectDefinition.getObjectDefinitionId(), objectEntries[0],
			objectEntries[1]);

		_testExportImportObjectEntriesWithIndividualDeletionsAndMissingPortlet(
			_stagingGroupHelper.fetchCompanyGroup(
				TestPropsValues.getCompanyId()),
			ObjectDefinitionConstants.SCOPE_COMPANY);
	}

	@Test
	@TestInfo("LPD-43217")
	public void testExportImportCompanyObjectEntriesWithMissingOriginalCreator()
		throws Exception {

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		User user = UserTestUtil.addUser();

		_users.add(user);

		ObjectEntry objectEntry = _addTextObjectEntry(
			GroupConstants.DEFAULT_PARENT_GROUP_ID, user.getUserId(),
			objectDefinition);

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_objectEntryLocalService.deleteObjectEntry(objectEntry);

		_userLocalService.deleteUser(user);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).withUserIdStrategy(
			UserIdStrategy.CURRENT_USER_ID
		).executeImport();

		ObjectEntry importedObjectEntry =
			_objectEntryLocalService.getObjectEntry(
				objectEntry.getExternalReferenceCode(),
				objectEntry.getGroupId(),
				objectDefinition.getObjectDefinitionId());

		Assert.assertEquals(
			TestPropsValues.getUserId(), importedObjectEntry.getUserId());
	}

	@Test
	@TestInfo({"LPD-76327", "LPD-77963"})
	public void testExportImportCompanyObjectEntriesWithMissingPortlet()
		throws Exception {

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		List<ObjectField> objectFields = Collections.singletonList(
			ObjectFieldUtil.createObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT,
				ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
				RandomTestUtil.randomString(), "textField", false));

		ObjectDefinition objectDefinition1 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				ObjectDefinitionTestUtil.getRandomName(), objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		_objectEntryLocalService.addObjectEntry(
			GroupConstants.DEFAULT_PARENT_GROUP_ID, TestPropsValues.getUserId(),
			objectDefinition1.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"textField", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		ObjectDefinition objectDefinition2 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				ObjectDefinitionTestUtil.getRandomName(), objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		_objectEntryLocalService.addObjectEntry(
			GroupConstants.DEFAULT_PARENT_GROUP_ID, TestPropsValues.getUserId(),
			objectDefinition2.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"textField", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeObjectDefinitions(
		).withObjectEntries(
			objectDefinition1
		).withObjectEntries(
			objectDefinition2
		).executeExport();

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition1);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition2);

		ObjectDefinition targetObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				ObjectDefinitionTestUtil.getRandomName(), objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		targetObjectDefinition.setExternalReferenceCode(
			objectDefinition1.getExternalReferenceCode());

		targetObjectDefinition =
			_objectDefinitionLocalService.updateObjectDefinition(
				targetObjectDefinition);

		_objectDefinitionLocalService.deployObjectDefinition(
			targetObjectDefinition);

		ExportImportConfiguration exportImportConfiguration =
			new ExportImportExecutor(
			).withExpectError(
			).withGroupId(
				group.getGroupId()
			).withLARFile(
				larFile
			).withObjectEntries(
				objectDefinition1
			).withObjectEntries(
				objectDefinition2
			).executeImport();

		Assert.assertEquals(
			1,
			_objectEntryLocalService.getObjectEntriesCount(
				targetObjectDefinition.getObjectDefinitionId()));

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		Assert.assertEquals(
			"The data handler for the \"" +
				objectDefinition2.getPluralLabel(LocaleUtil.getDefault()) +
					"\" portlet is missing from the system.",
			exportImportReportEntries.get(
				0
			).getErrorMessage());

		Assert.assertEquals(
			exportImportReportEntries.toString(), 1,
			exportImportReportEntries.size());

		_objectDefinitionLocalService.deleteObjectDefinition(
			targetObjectDefinition);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeObjectDefinitions(
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition1
		).withObjectEntries(
			objectDefinition2
		).executeImport();

		objectDefinition1 =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinition1.getExternalReferenceCode(),
					TestPropsValues.getCompanyId());

		Assert.assertEquals(
			1,
			_objectEntryLocalService.getObjectEntriesCount(
				objectDefinition1.getObjectDefinitionId()));

		objectDefinition2 =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinition2.getExternalReferenceCode(),
					TestPropsValues.getCompanyId());

		Assert.assertEquals(
			1,
			_objectEntryLocalService.getObjectEntriesCount(
				objectDefinition2.getObjectDefinitionId()));
	}

	@Test
	@TestInfo("LPD-45733")
	public void testExportImportCompanyObjectEntriesWithPermissions()
		throws Exception {

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectEntry objectEntry = _addTextObjectEntry(
			GroupConstants.DEFAULT_PARENT_GROUP_ID, TestPropsValues.getUserId(),
			objectDefinition);

		long guestRoleId = _getGuestRoleId();

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry.getObjectEntryId()), guestRoleId,
			new String[] {ActionKeys.VIEW});

		// Import with permissions

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).withPermissions(
		).executeExport();

		_objectEntryLocalService.deleteObjectEntry(objectEntry);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).withPermissions(
		).executeImport();

		ObjectEntry importedObjectEntry =
			_objectEntryLocalService.getObjectEntry(
				objectEntry.getExternalReferenceCode(),
				objectEntry.getGroupId(),
				objectDefinition.getObjectDefinitionId());

		Assert.assertTrue(
			_resourcePermissionLocalService.hasResourcePermission(
				TestPropsValues.getCompanyId(), objectDefinition.getClassName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(importedObjectEntry.getObjectEntryId()),
				guestRoleId, ActionKeys.VIEW));

		// Import without permissions

		_objectEntryLocalService.deleteObjectEntry(importedObjectEntry);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).executeImport();

		importedObjectEntry = _objectEntryLocalService.getObjectEntry(
			objectEntry.getExternalReferenceCode(), objectEntry.getGroupId(),
			objectDefinition.getObjectDefinitionId());

		Assert.assertFalse(
			_resourcePermissionLocalService.hasResourcePermission(
				TestPropsValues.getCompanyId(), objectDefinition.getClassName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(importedObjectEntry.getObjectEntryId()),
				guestRoleId, ActionKeys.VIEW));
	}

	@Test
	@TestInfo("LPD-61997")
	public void testExportImportCompanyObjectEntriesWithRelatedObjectEntries()
		throws Exception {

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		_testExportImportObjectEntriesWithRelatedObjectEntries(
			group, ObjectDefinitionConstants.SCOPE_COMPANY,
			ObjectRelationshipConstants.TYPE_ONE_TO_MANY);
		_testExportImportObjectEntriesWithRelatedObjectEntries(
			group, ObjectDefinitionConstants.SCOPE_COMPANY,
			ObjectRelationshipConstants.TYPE_MANY_TO_MANY);
	}

	@Test
	@TestInfo("LPD-72635")
	public void testExportImportCompanyObjectEntriesWithRichTextAndURLs()
		throws Exception {

		// File entry from a depot entry

		Company company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		DepotEntry depotEntry = _addDepotEntry();

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			company.getCompanyId());

		ObjectDefinition objectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			null, null, false, false,
			_addImageFileEntry(depotEntry.getGroupId()), false,
			objectDefinition, group);
		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(depotEntry.getGroupId()), false,
			objectDefinition, group);
		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(depotEntry.getGroupId()), true, objectDefinition,
			group);

		// File entry from a depot entry, deleted before exporting

		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_EXPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				"", fileEntry.getGroupId()),
			false, false, _addImageFileEntry(depotEntry.getGroupId()), false,
			objectDefinition, group);

		// File entry from a depot entry, deleted before importing

		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			false, _addImageFileEntry(depotEntry.getGroupId()), false,
			objectDefinition, group);
		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(depotEntry.getGroupId()), false,
			objectDefinition, group);
		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(depotEntry.getGroupId()), true,
			objectDefinition, group);

		// File entry from a group

		Group testGroup = GroupTestUtil.addGroup();

		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			null, null, false, false,
			_addImageFileEntry(testGroup.getGroupId()), false, objectDefinition,
			group);
		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			null, null, false, true, _addImageFileEntry(testGroup.getGroupId()),
			false, objectDefinition, group);
		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			null, null, false, true, _addImageFileEntry(testGroup.getGroupId()),
			true, objectDefinition, group);

		// File entry from a group, deleted before exporting

		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_EXPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				"", fileEntry.getGroupId()),
			false, false, _addImageFileEntry(testGroup.getGroupId()), false,
			objectDefinition, group);

		// File entry from a group, deleted before importing

		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			false, _addImageFileEntry(testGroup.getGroupId()), false,
			objectDefinition, group);
		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(testGroup.getGroupId()), false,
			objectDefinition, group);
		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(testGroup.getGroupId()), true,
			objectDefinition, group);

		// File entry from the company group

		Group companyGroup = company.getGroup();

		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			null, null, false, false,
			_addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, group);
		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, group);
		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(companyGroup.getGroupId()), true,
			objectDefinition, group);

		// File entry from the company group, deleted before exporting

		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_EXPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				"", fileEntry.getGroupId()),
			false, false, _addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, group);

		// File entry from the company group, deleted before importing

		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			false, _addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, group);
		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, group);
		_testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(companyGroup.getGroupId()), true,
			objectDefinition, group);
	}

	@Test
	@TestInfo("LPD-72635")
	public void testExportImportDepotObjectEntriesWithRichTextAndURLs()
		throws Exception {

		// File entry from a different depot entry

		DepotEntry differentDepotEntry = _addDepotEntry();

		ObjectDefinition objectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_DEPOT);

		DepotEntry sourceDepotEntry = _addDepotEntry();

		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			null, null, false, false,
			_addImageFileEntry(differentDepotEntry.getGroupId()), false,
			objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(differentDepotEntry.getGroupId()), false,
			objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(differentDepotEntry.getGroupId()), true,
			objectDefinition, sourceDepotEntry.getGroup());

		// File entry from a different depot entry, deleted before exporting

		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_EXPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				"", fileEntry.getGroupId()),
			false, false, _addImageFileEntry(differentDepotEntry.getGroupId()),
			false, objectDefinition, sourceDepotEntry.getGroup());

		// File entry from a different depot entry, deleted before importing

		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			false, _addImageFileEntry(differentDepotEntry.getGroupId()), false,
			objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(differentDepotEntry.getGroupId()), false,
			objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(differentDepotEntry.getGroupId()), true,
			objectDefinition, sourceDepotEntry.getGroup());

		// File entry from a group

		Group group = GroupTestUtil.addGroup();

		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			null, null, false, false, _addImageFileEntry(group.getGroupId()),
			false, objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			null, null, false, true, _addImageFileEntry(group.getGroupId()),
			false, objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			null, null, false, true, _addImageFileEntry(group.getGroupId()),
			true, objectDefinition, sourceDepotEntry.getGroup());

		// File entry from a group, deleted before exporting

		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_EXPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				"", fileEntry.getGroupId()),
			false, false, _addImageFileEntry(group.getGroupId()), false,
			objectDefinition, sourceDepotEntry.getGroup());

		// File entry from a group, deleted before importing

		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			false, _addImageFileEntry(group.getGroupId()), false,
			objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(group.getGroupId()), false,
			objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(group.getGroupId()), true,
			objectDefinition, sourceDepotEntry.getGroup());

		// File entry from the company group

		Company company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		Group companyGroup = company.getGroup();

		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			null, null, false, false,
			_addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(companyGroup.getGroupId()), true,
			objectDefinition, sourceDepotEntry.getGroup());

		// File entry from the company group, deleted before exporting

		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_EXPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				"", fileEntry.getGroupId()),
			false, false, _addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, sourceDepotEntry.getGroup());

		// File entry from the company group, deleted before importing

		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			false, _addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(companyGroup.getGroupId()), true,
			objectDefinition, sourceDepotEntry.getGroup());

		// File entry from the same depot entry

		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			null,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				fileEntry.getExternalReferenceCode(), targetGroup.getGroupId()),
			true, false, _addImageFileEntry(sourceDepotEntry.getGroupId()),
			false, objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			null,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				fileEntry.getExternalReferenceCode(), targetGroup.getGroupId()),
			true, true, _addImageFileEntry(sourceDepotEntry.getGroupId()),
			false, objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			null, null, true, true,
			_addImageFileEntry(sourceDepotEntry.getGroupId()), true,
			objectDefinition, sourceDepotEntry.getGroup());

		// File entry from the same depot entry, deleted before exporting

		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_EXPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				"", targetGroup.getGroupId()),
			true, false, _addImageFileEntry(sourceDepotEntry.getGroupId()),
			false, objectDefinition, sourceDepotEntry.getGroup());

		// File entry from the same depot entry, deleted before importing

		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				fileEntry.getExternalReferenceCode(), targetGroup.getGroupId()),
			true, false, _addImageFileEntry(sourceDepotEntry.getGroupId()),
			false, objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				fileEntry.getExternalReferenceCode(), targetGroup.getGroupId()),
			true, true, _addImageFileEntry(sourceDepotEntry.getGroupId()),
			false, objectDefinition, sourceDepotEntry.getGroup());
		_testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, null, true, true,
			_addImageFileEntry(sourceDepotEntry.getGroupId()), true,
			objectDefinition, sourceDepotEntry.getGroup());
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49852"))
	@Test
	public void testExportImportLanguageOverrides() throws Exception {
		PLOEntry ploEntry1 = _addPLOEntry(TestPropsValues.getUserId(), "en_US");
		PLOEntry ploEntry2 = _addPLOEntry(TestPropsValues.getUserId(), "en_CA");

		File larFile = _exportLanguageOverrides();

		_ploEntryLocalService.deletePLOEntry(ploEntry1);
		_ploEntryLocalService.deletePLOEntry(ploEntry2);

		_importLanguageOverrides(larFile, null);

		_assertPLOEntry(ploEntry1, TestPropsValues.getUserId());
		_assertPLOEntry(ploEntry2, TestPropsValues.getUserId());
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49852"))
	@Test
	public void testExportImportLanguageOverridesWithAlwaysCurrentUser()
		throws Exception {

		User user = UserTestUtil.addUser();

		_users.add(user);

		PLOEntry ploEntry = _addPLOEntry(user.getUserId(), "en_US");

		File larFile = _exportLanguageOverrides();

		_ploEntryLocalService.deletePLOEntry(ploEntry);

		_importLanguageOverrides(
			larFile, UserIdStrategy.ALWAYS_CURRENT_USER_ID);

		_assertPLOEntry(ploEntry, TestPropsValues.getUserId());
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49852"))
	@Test
	public void testExportImportLanguageOverridesWithDifferentExistingCreator()
		throws Exception {

		User user1 = UserTestUtil.addUser();

		_users.add(user1);

		PLOEntry ploEntry = _addPLOEntry(user1.getUserId(), "en_US");

		File larFile = _exportLanguageOverrides();

		_ploEntryLocalService.deletePLOEntry(ploEntry);

		User user2 = UserTestUtil.addUser();

		_users.add(user2);

		_ploEntryLocalService.addOrUpdatePLOEntry(
			ploEntry.getExternalReferenceCode(), TestPropsValues.getCompanyId(),
			user2.getUserId(), ploEntry.getKey(), ploEntry.getLanguageId(),
			RandomTestUtil.randomString());

		_importLanguageOverrides(larFile, UserIdStrategy.CURRENT_USER_ID);

		_assertPLOEntry(ploEntry, user2.getUserId());
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49852"))
	@Test
	public void testExportImportLanguageOverridesWithExistingOriginalCreator()
		throws Exception {

		User user = UserTestUtil.addUser();

		_users.add(user);

		PLOEntry ploEntry = _addPLOEntry(user.getUserId(), "en_US");

		File larFile = _exportLanguageOverrides();

		_ploEntryLocalService.deletePLOEntry(ploEntry);

		_importLanguageOverrides(larFile, UserIdStrategy.CURRENT_USER_ID);

		_assertPLOEntry(ploEntry, user.getUserId());
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49852"))
	@Test
	public void testExportImportLanguageOverridesWithMissingOriginalCreator()
		throws Exception {

		User user = UserTestUtil.addUser();

		_users.add(user);

		PLOEntry ploEntry = _addPLOEntry(user.getUserId(), "en_US");

		File larFile = _exportLanguageOverrides();

		_ploEntryLocalService.deletePLOEntry(ploEntry);

		_userLocalService.deleteUser(user);

		_importLanguageOverrides(larFile, UserIdStrategy.CURRENT_USER_ID);

		_assertPLOEntry(ploEntry, TestPropsValues.getUserId());
	}

	@Test
	@TestInfo("LPD-64365")
	public void testExportImportLayoutsToOtherSite() throws Exception {
		Group group1 = GroupTestUtil.addGroup();

		Layout layout1 = LayoutTestUtil.addTypePortletLayout(group1);
		Layout layout2 = LayoutTestUtil.addTypePortletLayout(group1);

		Layout childLayout = LayoutTestUtil.addTypePortletLayout(
			group1, layout1.getPlid());

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group1.getGroupId()
		).withIncludeLayoutSetLayouts(
		).withLayoutId(
			childLayout.getLayoutId()
		).withLayoutId(
			layout1.getLayoutId()
		).executeExport();

		Group group2 = GroupTestUtil.addGroup();

		new ExportImportExecutor(
		).withGroupId(
			group2.getGroupId()
		).withIncludeLayoutSetLayouts(
		).withLARFile(
			larFile
		).executeImport();

		layout1 = _layoutLocalService.fetchLayoutByExternalReferenceCode(
			layout1.getExternalReferenceCode(), group2.getGroupId());

		Assert.assertNotNull(layout1);

		childLayout = _layoutLocalService.fetchLayoutByExternalReferenceCode(
			childLayout.getExternalReferenceCode(), group2.getGroupId());

		Assert.assertEquals(layout1.getPlid(), childLayout.getParentPlid());

		layout2 = _layoutLocalService.fetchLayoutByExternalReferenceCode(
			layout2.getExternalReferenceCode(), group2.getGroupId());

		Assert.assertNull(layout2);
	}

	@Test
	public void testExportImportLayoutsWithDateRange() throws Exception {
		Group group1 = GroupTestUtil.addGroup();

		Date date = new Date();

		Layout layout1 = _updateModifiedDate(
			LayoutTestUtil.addTypePortletLayout(group1),
			new Date(date.getTime() - (4 * Time.DAY)));
		Layout layout2 = _updateModifiedDate(
			LayoutTestUtil.addTypePortletLayout(group1),
			new Date(date.getTime() - (2 * Time.DAY)));

		Layout layout3 = LayoutTestUtil.addTypePortletLayout(group1);

		File larFile = new ExportImportExecutor(
		).withDateRange(
			new Date(date.getTime() - (3 * Time.DAY)),
			new Date(date.getTime() - Time.DAY)
		).withGroupId(
			group1.getGroupId()
		).withIncludeLayoutSetLayouts(
		).withLayoutId(
			layout1.getLayoutId()
		).withLayoutId(
			layout2.getLayoutId()
		).withLayoutId(
			layout3.getLayoutId()
		).executeExport();

		Group group2 = GroupTestUtil.addGroup();

		new ExportImportExecutor(
		).withGroupId(
			group2.getGroupId()
		).withIncludeLayoutSetLayouts(
		).withLARFile(
			larFile
		).executeImport();

		Assert.assertNull(
			_layoutLocalService.fetchLayoutByExternalReferenceCode(
				layout1.getExternalReferenceCode(), group2.getGroupId()));
		Assert.assertNotNull(
			_layoutLocalService.fetchLayoutByExternalReferenceCode(
				layout2.getExternalReferenceCode(), group2.getGroupId()));
		Assert.assertNull(
			_layoutLocalService.fetchLayoutByExternalReferenceCode(
				layout3.getExternalReferenceCode(), group2.getGroupId()));
	}

	@Test
	public void testExportImportListTypeDefinitions() throws Exception {
		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		ListTypeDefinition listTypeDefinition = _addListTypeDefinition();

		ListTypeEntry[] listTypeEntries = _addListTypeEntries(
			3, listTypeDefinition);

		File larFile1 = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeListTypeDefinitions(
		).executeExport();

		_listTypeEntryLocalService.deleteListTypeEntry(listTypeEntries[0]);
		_listTypeEntryLocalService.deleteListTypeEntry(listTypeEntries[1]);

		File larFile2 = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeListTypeDefinitions(
		).executeExport();

		_listTypeDefinitionLocalService.deleteListTypeDefinition(
			listTypeDefinition);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeListTypeDefinitions(
		).withLARFile(
			larFile1
		).executeImport();

		_assertListTypeDefinition(
			listTypeDefinition, listTypeEntries.length, listTypeEntries);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeListTypeDefinitions(
		).withLARFile(
			larFile2
		).executeImport();

		_assertListTypeDefinition(listTypeDefinition, 1, listTypeEntries[2]);

		_testExportImportListTypeDefinitionsWithPriority();
	}

	@Test
	public void testExportImportNotificationTemplates() throws Exception {
		NotificationTemplate notificationTemplate = _addNotificationTemplate(
			TestPropsValues.getUserId());
		NotificationTemplate systemNotificationTemplate =
			_addSystemNotificationTemplate();

		Map<String, Object> notificationRecipientSettingsMap =
			_getNotificationRecipientSettingsMap(notificationTemplate);

		File larFile = _exportNotificationTemplates();

		List<String> externalReferenceCodes = JSONUtil.toStringList(
			_getExternalReferenceCodesJSONArray(
				_FILE_NAME_PREFIX_NOTIFICATION_TEMPLATES, larFile,
				_getCompanyGroupId()));

		Assert.assertTrue(
			externalReferenceCodes.toString(),
			externalReferenceCodes.contains(
				notificationTemplate.getExternalReferenceCode()));
		Assert.assertFalse(
			externalReferenceCodes.toString(),
			externalReferenceCodes.contains(
				systemNotificationTemplate.getExternalReferenceCode()));

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate);

		_importNotificationTemplates(larFile, null);

		NotificationTemplate importedNotificationTemplate =
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode());

		_notificationTemplates.add(importedNotificationTemplate);

		_assertNotificationRecipientSettings(
			notificationRecipientSettingsMap, importedNotificationTemplate);
		_assertNotificationTemplate(
			notificationTemplate, importedNotificationTemplate);
	}

	@Test
	public void testExportImportNotificationTemplatesWithAlwaysCurrentUser()
		throws Exception {

		User user = UserTestUtil.addUser();

		_users.add(user);

		NotificationTemplate notificationTemplate = _addNotificationTemplate(
			user.getUserId());

		File larFile = _exportNotificationTemplates();

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate);

		_importNotificationTemplates(
			larFile, UserIdStrategy.ALWAYS_CURRENT_USER_ID);

		NotificationTemplate importedNotificationTemplate =
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode());

		_notificationTemplates.add(importedNotificationTemplate);

		Assert.assertEquals(
			TestPropsValues.getUserId(),
			importedNotificationTemplate.getUserId());
	}

	@Test
	public void testExportImportNotificationTemplatesWithDifferentExistingCreator()
		throws Exception {

		User user1 = UserTestUtil.addUser();

		_users.add(user1);

		NotificationTemplate notificationTemplate = _addNotificationTemplate(
			user1.getUserId());

		File larFile = _exportNotificationTemplates();

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate);

		User user2 = UserTestUtil.addUser();

		_users.add(user2);

		_notificationTemplates.add(
			_notificationTemplateLocalService.addNotificationTemplate(
				notificationTemplate.getExternalReferenceCode(),
				user2.getUserId(), NotificationConstants.TYPE_EMAIL));

		_importNotificationTemplates(larFile, UserIdStrategy.CURRENT_USER_ID);

		NotificationTemplate importedNotificationTemplate =
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode());

		Assert.assertEquals(
			user2.getUserId(), importedNotificationTemplate.getUserId());
	}

	@Test
	public void testExportImportNotificationTemplatesWithExistingOriginalCreator()
		throws Exception {

		User user = UserTestUtil.addUser();

		_users.add(user);

		NotificationTemplate notificationTemplate = _addNotificationTemplate(
			user.getUserId());

		File larFile = _exportNotificationTemplates();

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate);

		_importNotificationTemplates(larFile, UserIdStrategy.CURRENT_USER_ID);

		NotificationTemplate importedNotificationTemplate =
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode());

		_notificationTemplates.add(importedNotificationTemplate);

		Assert.assertEquals(
			user.getUserId(), importedNotificationTemplate.getUserId());
	}

	@Test
	public void testExportImportNotificationTemplatesWithIndividualDeletions()
		throws Exception {

		NotificationTemplate notificationTemplate1 = _addNotificationTemplate(
			TestPropsValues.getUserId());
		NotificationTemplate notificationTemplate2 = _addNotificationTemplate(
			TestPropsValues.getUserId());

		File larFile1 = _exportNotificationTemplates();

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate1);

		File larFile2 = new ExportImportExecutor(
		).withDeletions(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeNotificationTemplates(
		).executeExport();

		List<String> externalReferenceCodes = JSONUtil.toStringList(
			_getExternalReferenceCodesJSONArray(
				_FILE_NAME_PREFIX_NOTIFICATION_TEMPLATES +
					_FILE_NAME_SUFFIX_DELETIONS,
				larFile2, _getCompanyGroupId()));

		Assert.assertTrue(
			externalReferenceCodes.toString(),
			externalReferenceCodes.contains(
				notificationTemplate1.getExternalReferenceCode()));
		Assert.assertFalse(
			externalReferenceCodes.toString(),
			externalReferenceCodes.contains(
				notificationTemplate2.getExternalReferenceCode()));

		_importNotificationTemplates(larFile1, null);

		NotificationTemplate importedNotificationTemplate =
			_fetchNotificationTemplate(
				notificationTemplate1.getExternalReferenceCode());

		Assert.assertNotNull(importedNotificationTemplate);

		_notificationTemplates.add(importedNotificationTemplate);

		_importNotificationTemplates(larFile2, null);

		Assert.assertNotNull(
			_fetchNotificationTemplate(
				notificationTemplate1.getExternalReferenceCode()));

		new ExportImportExecutor(
		).withDeletions(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeNotificationTemplates(
		).withLARFile(
			larFile2
		).executeImport();

		Assert.assertNull(
			_fetchNotificationTemplate(
				notificationTemplate1.getExternalReferenceCode()));
		Assert.assertNotNull(
			_fetchNotificationTemplate(
				notificationTemplate2.getExternalReferenceCode()));

		ExportImportConfiguration exportImportConfiguration =
			new ExportImportExecutor(
			).withDeletions(
			).withGroupId(
				_getCompanyGroupId()
			).withIncludeNotificationTemplates(
			).withLARFile(
				larFile2
			).executeImport();

		for (ExportImportReportEntry exportImportReportEntry :
				_exportImportReportEntryLocalService.
					getExportImportReportEntries(
						TestPropsValues.getCompanyId(),
						exportImportConfiguration.
							getExportImportConfigurationId())) {

			Assert.assertNotEquals(
				notificationTemplate1.getExternalReferenceCode(),
				exportImportReportEntry.getClassExternalReferenceCode());
		}

		Assert.assertNotNull(
			_fetchNotificationTemplate(
				notificationTemplate2.getExternalReferenceCode()));
	}

	@Test
	public void testExportImportNotificationTemplatesWithMissingAttachmentObjectField()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		User user = UserTestUtil.addUser();

		_users.add(user);

		NotificationContext notificationContext =
			NotificationTemplateUtil.createNotificationContext(
				TestPropsValues.getUser(),
				objectDefinition.getObjectDefinitionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				NotificationTemplateConstants.EDITOR_TYPE_RICH_TEXT,
				Collections.singletonList(
					NotificationRecipientSettingUtil.
						createNotificationRecipientSetting(
							NotificationRecipientSettingConstants.
								NAME_USER_SCREEN_NAME,
							user.getScreenName())),
				RandomTestUtil.randomString(),
				NotificationConstants.TYPE_USER_NOTIFICATION,
				TransformUtil.transform(
					_getAttachmentObjectFields(objectDefinition),
					ObjectField::getObjectFieldId));

		NotificationTemplate notificationTemplate =
			notificationContext.getNotificationTemplate();

		notificationTemplate.setRecipientType(
			NotificationRecipientConstants.TYPE_USER);

		notificationTemplate =
			_notificationTemplateLocalService.addNotificationTemplate(
				notificationContext);

		File larFile = _exportNotificationTemplates();

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate);

		_userLocalService.deleteUser(user);

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectDefinition.getObjectDefinitionId(),
			_OBJECT_FIELD_NAME_ATTACHMENT_DOCS_AND_MEDIA);

		String objectFieldExternalReferenceCode =
			objectField.getExternalReferenceCode();

		objectField.setExternalReferenceCode(RandomTestUtil.randomString());

		_objectFieldLocalService.updateObjectField(objectField);

		ExportImportConfiguration exportImportConfiguration =
			_importNotificationTemplates(larFile, null);

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		Assert.assertEquals(
			exportImportReportEntries.toString(), 1,
			exportImportReportEntries.size());

		NotificationTemplate importedNotificationTemplate =
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode());

		_notificationTemplates.add(importedNotificationTemplate);

		_assertNotificationRecipientSettings(importedNotificationTemplate);
		_assertObjectNotificationTemplate(
			objectDefinition,
			Collections.singletonList(
				_objectFieldLocalService.getObjectField(
					objectDefinition.getObjectDefinitionId(),
					_OBJECT_FIELD_NAME_ATTACHMENT_USER_COMPUTER)),
			importedNotificationTemplate);

		ExportImportReportEntry exportImportReportEntry =
			_getExportImportReportEntry(
				notificationTemplate.getExternalReferenceCode(),
				exportImportConfiguration);

		_assertExportImportReportEntry(
			_portal.getClassNameId(NotificationTemplate.class), 0,
			notificationTemplate.getExternalReferenceCode(), 0,
			"notification-template",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_WARNING,
			exportImportReportEntry);

		Assert.assertEquals(
			StringBundler.concat(
				LanguageUtil.format(
					LocaleUtil.getDefault(),
					"the-following-object-fields-do-not-exist-and-were-" +
						"removed-from-the-attachments-of-the-notification-" +
							"template-x-x",
					new Object[] {
						objectFieldExternalReferenceCode,
						notificationTemplate.getName(LocaleUtil.getDefault())
					}),
				StringPool.SPACE,
				LanguageUtil.format(
					LocaleUtil.getDefault(),
					"the-following-users-do-not-exist-and-were-removed-from-" +
						"the-recipients-of-notification-template-x-x",
					new Object[] {
						user.getScreenName(),
						notificationTemplate.getName(LocaleUtil.getDefault())
					})),
			exportImportReportEntry.getErrorMessage());
	}

	@Test
	public void testExportImportNotificationTemplatesWithMissingObjectDefinition()
		throws Exception {

		// First: import without the object definition

		ObjectDefinition objectDefinition1 = _addEmailObjectDefinition();

		NotificationTemplate notificationTemplate =
			_addObjectNotificationTemplate(objectDefinition1);

		Map<String, Object> notificationRecipientSettingsMap =
			_getNotificationRecipientSettingsMap(notificationTemplate);

		File larFile1 = _exportNotificationTemplates();
		File larFile2 = new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeObjectDefinitions(
		).executeExport();

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate);

		String objectDefinitionExternalReferenceCode =
			objectDefinition1.getExternalReferenceCode();

		objectDefinition1.setExternalReferenceCode(
			RandomTestUtil.randomString());

		objectDefinition1 =
			_objectDefinitionLocalService.updateObjectDefinition(
				objectDefinition1);

		ExportImportConfiguration exportImportConfiguration =
			_importNotificationTemplates(larFile1, null);

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		Assert.assertEquals(
			exportImportReportEntries.toString(), 2,
			exportImportReportEntries.size());

		ObjectDefinition objectDefinition2 =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinitionExternalReferenceCode,
					TestPropsValues.getCompanyId());

		_objectDefinitions.add(objectDefinition2);

		Assert.assertEquals(
			WorkflowConstants.STATUS_EMPTY, objectDefinition2.getStatus());

		NotificationTemplate importedNotificationTemplate =
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode());

		_notificationTemplates.add(importedNotificationTemplate);

		_assertNotificationRecipientSettings(
			notificationRecipientSettingsMap, importedNotificationTemplate);
		_assertObjectNotificationTemplate(
			objectDefinition2, Collections.emptyList(),
			importedNotificationTemplate);

		ExportImportReportEntry exportImportReportEntry1 =
			_getExportImportReportEntry(
				objectDefinitionExternalReferenceCode,
				exportImportConfiguration);

		_assertExportImportReportEntry(
			_portal.getClassNameId(ObjectDefinition.class), 0,
			objectDefinitionExternalReferenceCode, 0,
			ObjectDefinition.class.getName(),
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_EMPTY,
			exportImportReportEntry1);

		ExportImportReportEntry exportImportReportEntry2 =
			_getExportImportReportEntry(
				notificationTemplate.getExternalReferenceCode(),
				exportImportConfiguration);

		_assertExportImportReportEntry(
			_portal.getClassNameId(NotificationTemplate.class), 0,
			notificationTemplate.getExternalReferenceCode(), 0,
			"notification-template",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_WARNING,
			exportImportReportEntry2);

		Assert.assertEquals(
			LanguageUtil.format(
				LocaleUtil.getDefault(),
				"the-following-object-fields-do-not-exist-and-were-removed-" +
					"from-the-attachments-of-the-notification-template-x-x",
				new Object[] {
					StringUtil.merge(
						TransformUtil.transform(
							_getAttachmentObjectFields(objectDefinition1),
							ObjectField::getExternalReferenceCode),
						StringPool.COMMA_AND_SPACE),
					notificationTemplate.getName(LocaleUtil.getDefault())
				}),
			exportImportReportEntry2.getErrorMessage());

		// Second: import of the object definition

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition1);

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeObjectDefinitions(
		).withLARFile(
			larFile2
		).executeImport();

		objectDefinition2 = _objectDefinitionLocalService.getObjectDefinition(
			objectDefinition2.getObjectDefinitionId());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, objectDefinition2.getStatus());

		exportImportReportEntry1 =
			_exportImportReportEntryLocalService.getExportImportReportEntry(
				exportImportReportEntry1.getExportImportReportEntryId());

		Assert.assertEquals(
			ExportImportReportEntryConstants.STATUS_RESOLVED,
			exportImportReportEntry1.getStatus());

		_assertObjectNotificationTemplate(
			objectDefinition2, Collections.emptyList(),
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode()));

		// Third: reimport of the notification templates

		_importNotificationTemplates(larFile1, null);

		importedNotificationTemplate = _getNotificationTemplate(
			notificationTemplate.getExternalReferenceCode());

		_assertNotificationTemplate(
			notificationTemplate, importedNotificationTemplate);
		_assertObjectNotificationTemplate(
			objectDefinition2, _getAttachmentObjectFields(objectDefinition2),
			importedNotificationTemplate);
	}

	@Test
	public void testExportImportNotificationTemplatesWithMissingOriginalCreator()
		throws Exception {

		User user = UserTestUtil.addUser();

		_users.add(user);

		NotificationTemplate notificationTemplate = _addNotificationTemplate(
			user.getUserId());

		File larFile = _exportNotificationTemplates();

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate);

		_userLocalService.deleteUser(user);

		_importNotificationTemplates(larFile, UserIdStrategy.CURRENT_USER_ID);

		NotificationTemplate importedNotificationTemplate =
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode());

		_notificationTemplates.add(importedNotificationTemplate);

		Assert.assertEquals(
			TestPropsValues.getUserId(),
			importedNotificationTemplate.getUserId());
	}

	@Test
	public void testExportImportNotificationTemplatesWithMissingRoleAndUserGroup()
		throws Exception {

		String from = RandomTestUtil.randomString() + "@liferay.com";
		String fromName = RandomTestUtil.randomString();

		Role organizationRole = RoleTestUtil.addRole(
			RoleConstants.TYPE_ORGANIZATION);

		String roleName = organizationRole.getName();

		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		String userGroupName = userGroup.getName();

		NotificationTemplate notificationTemplate1 =
			_addEmailNotificationTemplate(
				from, fromName, roleName, userGroupName);

		NotificationTemplate notificationTemplate2 = _addNotificationTemplate(
			NotificationRecipientConstants.TYPE_ROLE,
			NotificationConstants.TYPE_USER_NOTIFICATION,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_ROLE_NAME,
				roleName));
		NotificationTemplate notificationTemplate3 = _addNotificationTemplate(
			NotificationRecipientConstants.TYPE_USER_GROUP,
			NotificationConstants.TYPE_USER_NOTIFICATION,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_USER_GROUP_NAME,
				userGroupName));

		AccountRole accountRole = _accountRoleLocalService.addAccountRole(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			AccountConstants.ACCOUNT_ENTRY_ID_DEFAULT,
			RandomTestUtil.randomString(), null, null);

		Role role = accountRole.getRole();

		NotificationTemplate notificationTemplate4 = _addNotificationTemplate(
			NotificationRecipientConstants.TYPE_ROLE,
			NotificationConstants.TYPE_USER_NOTIFICATION,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_ROLE_NAME,
				role.getName()));

		File larFile = _exportNotificationTemplates();

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate1);
		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate2);
		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate3);
		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate4);

		_accountRoleLocalService.deleteAccountRole(accountRole);
		_roleLocalService.deleteRole(organizationRole);
		_userGroupLocalService.deleteUserGroup(userGroup);

		ExportImportConfiguration exportImportConfiguration =
			_importNotificationTemplates(larFile, null);

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		Assert.assertEquals(
			exportImportReportEntries.toString(), 3,
			exportImportReportEntries.size());

		NotificationTemplate importedNotificationTemplate1 =
			_getNotificationTemplate(
				notificationTemplate1.getExternalReferenceCode());
		NotificationTemplate importedNotificationTemplate2 =
			_getNotificationTemplate(
				notificationTemplate2.getExternalReferenceCode());
		NotificationTemplate importedNotificationTemplate3 =
			_getNotificationTemplate(
				notificationTemplate3.getExternalReferenceCode());
		NotificationTemplate importedNotificationTemplate4 =
			_getNotificationTemplate(
				notificationTemplate4.getExternalReferenceCode());

		_notificationTemplates.add(importedNotificationTemplate1);
		_notificationTemplates.add(importedNotificationTemplate2);
		_notificationTemplates.add(importedNotificationTemplate3);
		_notificationTemplates.add(importedNotificationTemplate4);

		role = _roleLocalService.getRoleByExternalReferenceCode(
			role.getExternalReferenceCode(), TestPropsValues.getCompanyId());

		Assert.assertEquals(WorkflowConstants.STATUS_EMPTY, role.getStatus());
		Assert.assertEquals(RoleConstants.TYPE_ACCOUNT, role.getType());

		organizationRole = _roleLocalService.getRoleByExternalReferenceCode(
			organizationRole.getExternalReferenceCode(),
			TestPropsValues.getCompanyId());

		Assert.assertEquals(
			WorkflowConstants.STATUS_EMPTY, organizationRole.getStatus());
		Assert.assertEquals(
			RoleConstants.TYPE_ORGANIZATION, organizationRole.getType());

		userGroup = _userGroupLocalService.getUserGroupByExternalReferenceCode(
			userGroup.getExternalReferenceCode(),
			TestPropsValues.getCompanyId());

		Assert.assertEquals(
			WorkflowConstants.STATUS_EMPTY, userGroup.getStatus());

		_assertNotificationRecipientSettings(
			importedNotificationTemplate1,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_BCC, userGroupName),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_BCC_TYPE,
				NotificationRecipientConstants.TYPE_USER_GROUP),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_FROM, from),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_FROM_NAME,
				LocalizedMapUtil.getLocalizedMap(fromName)),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_TO, roleName),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_TO_TYPE,
				NotificationRecipientConstants.TYPE_ROLE));
		_assertNotificationRecipientSettings(
			importedNotificationTemplate2,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_ROLE_NAME,
				roleName));
		_assertNotificationRecipientSettings(
			importedNotificationTemplate3,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_USER_GROUP_NAME,
				userGroupName));
		_assertNotificationRecipientSettings(
			importedNotificationTemplate4,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_ROLE_NAME,
				role.getName()));

		_assertExportImportReportEntry(
			_portal.getClassNameId(Role.class), 0,
			role.getExternalReferenceCode(), 0, "role",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_EMPTY,
			_getExportImportReportEntry(
				role.getExternalReferenceCode(), exportImportConfiguration));
		_assertExportImportReportEntry(
			_portal.getClassNameId(Role.class), 0,
			organizationRole.getExternalReferenceCode(), 0, "role",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_EMPTY,
			_getExportImportReportEntry(
				organizationRole.getExternalReferenceCode(),
				exportImportConfiguration));
		_assertExportImportReportEntry(
			_portal.getClassNameId(UserGroup.class), 0,
			userGroup.getExternalReferenceCode(), 0, "user-group",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_EMPTY,
			_getExportImportReportEntry(
				userGroup.getExternalReferenceCode(),
				exportImportConfiguration));

		Long originalExportImportConfigurationId =
			ExportImportThreadLocal.getExportImportConfigurationId();

		ExportImportThreadLocal.setExportImportConfigurationId(0);

		accountRole = _accountRoleLocalService.getOrAddEmptyAccountRole(
			role.getExternalReferenceCode(), TestPropsValues.getCompanyId(),
			TestPropsValues.getUserId(),
			AccountConstants.ACCOUNT_ENTRY_ID_DEFAULT, role.getName());

		Assert.assertEquals(role.getRoleId(), accountRole.getRoleId());

		role = _roleLocalService.updateRole(
			role.getExternalReferenceCode(), role.getRoleId(), role.getName(),
			role.getTitleMap(), role.getDescriptionMap(), role.getSubtype(),
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, role.getStatus());

		_assertExportImportReportEntry(
			_portal.getClassNameId(Role.class), 0,
			role.getExternalReferenceCode(), 0, "role",
			ExportImportReportEntryConstants.STATUS_RESOLVED,
			ExportImportReportEntryConstants.TYPE_EMPTY,
			_getExportImportReportEntry(
				role.getExternalReferenceCode(), exportImportConfiguration));

		organizationRole = _roleLocalService.updateRole(
			organizationRole.getExternalReferenceCode(),
			organizationRole.getRoleId(), roleName,
			organizationRole.getTitleMap(),
			organizationRole.getDescriptionMap(), organizationRole.getSubtype(),
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, organizationRole.getStatus());

		_assertExportImportReportEntry(
			_portal.getClassNameId(Role.class), 0,
			organizationRole.getExternalReferenceCode(), 0, "role",
			ExportImportReportEntryConstants.STATUS_RESOLVED,
			ExportImportReportEntryConstants.TYPE_EMPTY,
			_getExportImportReportEntry(
				organizationRole.getExternalReferenceCode(),
				exportImportConfiguration));

		userGroup = _userGroupLocalService.addOrUpdateUserGroup(
			userGroup.getExternalReferenceCode(), TestPropsValues.getUserId(),
			TestPropsValues.getCompanyId(), userGroupName,
			userGroup.getDescription(),
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, userGroup.getStatus());

		_assertExportImportReportEntry(
			_portal.getClassNameId(UserGroup.class), 0,
			userGroup.getExternalReferenceCode(), 0, "user-group",
			ExportImportReportEntryConstants.STATUS_RESOLVED,
			ExportImportReportEntryConstants.TYPE_EMPTY,
			_getExportImportReportEntry(
				userGroup.getExternalReferenceCode(),
				exportImportConfiguration));

		ExportImportThreadLocal.setExportImportConfigurationId(
			originalExportImportConfigurationId);

		_accountRoleLocalService.deleteAccountRole(accountRole);
		_roleLocalService.deleteRole(organizationRole);
		_userGroupLocalService.deleteUserGroup(userGroup);
	}

	@Test
	public void testExportImportNotificationTemplatesWithMissingUsers()
		throws Exception {

		User user1 = UserTestUtil.addUser();

		_users.add(user1);

		User user2 = UserTestUtil.addUser();

		_users.add(user2);

		User user3 = UserTestUtil.addUser();

		_users.add(user3);

		NotificationTemplate notificationTemplate1 = _addNotificationTemplate(
			NotificationRecipientConstants.TYPE_USER,
			NotificationConstants.TYPE_USER_NOTIFICATION,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_USER_SCREEN_NAME,
				user1.getScreenName()),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_USER_SCREEN_NAME,
				user2.getScreenName()),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_USER_SCREEN_NAME,
				user3.getScreenName()));

		NotificationTemplate notificationTemplate2 = _addNotificationTemplate(
			NotificationRecipientConstants.TYPE_USER,
			NotificationConstants.TYPE_USER_NOTIFICATION,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_USER_SCREEN_NAME,
				user2.getScreenName()));

		File larFile = _exportNotificationTemplates();

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate1);

		_userLocalService.deleteUser(user2);
		_userLocalService.deleteUser(user3);

		long backgroundTaskId = new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeNotificationTemplates(
		).withLARFile(
			larFile
		).executeImportInBackground();

		ExportImportTestUtil.retryAssert(
			1, TimeUnit.SECONDS, 5, TimeUnit.SECONDS,
			() -> {
				BackgroundTask backgroundTask =
					BackgroundTaskManagerUtil.getBackgroundTask(
						backgroundTaskId);

				Assert.assertEquals(
					BackgroundTaskConstants.STATUS_COMPLETED_WITH_ERRORS,
					backgroundTask.getStatus());
			});

		ExportImportConfiguration exportImportConfiguration =
			_getExportImportConfiguration(backgroundTaskId);

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		Assert.assertEquals(
			exportImportReportEntries.toString(), 2,
			exportImportReportEntries.size());

		NotificationTemplate importedNotificationTemplate1 =
			_getNotificationTemplate(
				notificationTemplate1.getExternalReferenceCode());
		NotificationTemplate importedNotificationTemplate2 =
			_getNotificationTemplate(
				notificationTemplate2.getExternalReferenceCode());

		_notificationTemplates.add(importedNotificationTemplate1);

		Assert.assertEquals(
			notificationTemplate2.getNotificationTemplateId(),
			importedNotificationTemplate2.getNotificationTemplateId());

		_assertNotificationRecipientSettings(
			importedNotificationTemplate1,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_USER_SCREEN_NAME,
				user1.getScreenName()));
		_assertNotificationRecipientSettings(importedNotificationTemplate2);

		ExportImportReportEntry exportImportReportEntry1 =
			_getExportImportReportEntry(
				notificationTemplate1.getExternalReferenceCode(),
				exportImportConfiguration);

		_assertExportImportReportEntry(
			_portal.getClassNameId(NotificationTemplate.class), 0,
			notificationTemplate1.getExternalReferenceCode(), 0,
			"notification-template",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_WARNING,
			exportImportReportEntry1);

		Assert.assertEquals(
			LanguageUtil.format(
				LocaleUtil.getDefault(),
				"the-following-users-do-not-exist-and-were-removed-from-the-" +
					"recipients-of-notification-template-x-x",
				new Object[] {
					user2.getScreenName() + StringPool.COMMA_AND_SPACE +
						user3.getScreenName(),
					notificationTemplate1.getName(LocaleUtil.getDefault())
				}),
			exportImportReportEntry1.getErrorMessage());

		ExportImportReportEntry exportImportReportEntry2 =
			_getExportImportReportEntry(
				notificationTemplate2.getExternalReferenceCode(),
				exportImportConfiguration);

		_assertExportImportReportEntry(
			_portal.getClassNameId(NotificationTemplate.class),
			notificationTemplate2.getNotificationTemplateId(),
			notificationTemplate2.getExternalReferenceCode(), 0,
			"notification-template",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_WARNING,
			exportImportReportEntry2);

		Assert.assertEquals(
			LanguageUtil.format(
				LocaleUtil.getDefault(),
				"the-following-users-do-not-exist-and-were-removed-from-the-" +
					"recipients-of-notification-template-x-x",
				new Object[] {
					user2.getScreenName(),
					notificationTemplate2.getName(LocaleUtil.getDefault())
				}),
			exportImportReportEntry2.getErrorMessage());
	}

	@Test
	public void testExportImportNotificationTemplatesWithObjectDefinition()
		throws Exception {

		ObjectDefinition objectDefinition = _addEmailObjectDefinition();

		NotificationTemplate notificationTemplate =
			_addObjectNotificationTemplate(objectDefinition);

		Map<String, Object> notificationRecipientSettingsMap =
			_getNotificationRecipientSettingsMap(notificationTemplate);

		File larFile = new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeNotificationTemplates(
		).withIncludeObjectDefinitions(
		).executeExport();

		List<JSONObject> notificationTemplateJSONObjects = ListUtil.filter(
			JSONUtil.toList(
				_getExportedObjectEntriesJSONArray(
					_FILE_NAME_PREFIX_NOTIFICATION_TEMPLATES, larFile,
					_getCompanyGroupId()),
				notificationTemplateJSONObject ->
					notificationTemplateJSONObject),
			notificationTemplateJSONObject -> Objects.equals(
				notificationTemplate.getExternalReferenceCode(),
				notificationTemplateJSONObject.getString(
					"externalReferenceCode")));

		JSONObject notificationTemplateJSONObject =
			notificationTemplateJSONObjects.get(0);

		Assert.assertEquals(
			TransformUtil.transform(
				_getAttachmentObjectFields(objectDefinition),
				ObjectField::getExternalReferenceCode),
			JSONUtil.toStringList(
				notificationTemplateJSONObject.getJSONArray(
					"attachmentObjectFieldExternalReferenceCodes")));
		Assert.assertEquals(
			objectDefinition.getExternalReferenceCode(),
			notificationTemplateJSONObject.getString(
				"objectDefinitionExternalReferenceCode"));

		Assert.assertEquals(
			notificationTemplateJSONObjects.toString(), 1,
			notificationTemplateJSONObjects.size());

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeNotificationTemplates(
		).withIncludeObjectDefinitions(
		).withLARFile(
			larFile
		).executeImport();

		ObjectDefinition importedObjectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinition.getExternalReferenceCode(),
					TestPropsValues.getCompanyId());

		_objectDefinitions.add(importedObjectDefinition);

		NotificationTemplate importedNotificationTemplate =
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode());

		_notificationTemplates.add(importedNotificationTemplate);

		_assertNotificationRecipientSettings(
			notificationRecipientSettingsMap, importedNotificationTemplate);
		_assertNotificationTemplate(
			notificationTemplate, importedNotificationTemplate);
		_assertObjectNotificationTemplate(
			importedObjectDefinition,
			_getAttachmentObjectFields(importedObjectDefinition),
			importedNotificationTemplate);
	}

	@Test
	public void testExportImportNotificationTemplatesWithPermissions()
		throws Exception {

		// Import with permissions over a deleted notification template

		NotificationTemplate notificationTemplate = _addNotificationTemplate(
			TestPropsValues.getUserId());

		long guestRoleId = _getGuestRoleId();

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(),
			NotificationTemplate.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(notificationTemplate.getNotificationTemplateId()),
			guestRoleId, new String[] {ActionKeys.VIEW});

		File larFile = new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeNotificationTemplates(
		).withPermissions(
		).executeExport();

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate);

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeNotificationTemplates(
		).withLARFile(
			larFile
		).withPermissions(
		).executeImport();

		_assertNotificationTemplateRoleNames(
			notificationTemplate.getExternalReferenceCode(),
			RoleConstants.OWNER, RoleConstants.GUEST);

		// Import with permissions over an existing notification template

		NotificationTemplate importedNotificationTemplate =
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode());

		_notificationTemplates.add(importedNotificationTemplate);

		_resourcePermissionLocalService.removeResourcePermission(
			TestPropsValues.getCompanyId(),
			NotificationTemplate.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(
				importedNotificationTemplate.getNotificationTemplateId()),
			guestRoleId, ActionKeys.VIEW);

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeNotificationTemplates(
		).withLARFile(
			larFile
		).withPermissions(
		).executeImport();

		_assertNotificationTemplateRoleNames(
			notificationTemplate.getExternalReferenceCode(),
			RoleConstants.OWNER, RoleConstants.GUEST);

		// Import without permissions over a deleted notification template

		_notificationTemplateLocalService.deleteNotificationTemplate(
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode()));

		_importNotificationTemplates(larFile, null);

		_assertNotificationTemplateRoleNames(
			notificationTemplate.getExternalReferenceCode(),
			RoleConstants.OWNER);

		// Import without permissions over an existing notification template

		NotificationTemplate existingNotificationTemplate =
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode());

		_notificationTemplates.add(existingNotificationTemplate);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(),
			NotificationTemplate.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(
				existingNotificationTemplate.getNotificationTemplateId()),
			_getSiteMemberRoleId(), new String[] {ActionKeys.VIEW});

		_importNotificationTemplates(larFile, null);

		_assertNotificationTemplateRoleNames(
			notificationTemplate.getExternalReferenceCode(),
			RoleConstants.OWNER, RoleConstants.SITE_MEMBER);
	}

	@Test
	public void testExportImportNotificationTemplatesWithRecipients()
		throws Exception {

		String from = RandomTestUtil.randomString() + "@liferay.com";
		String fromName = RandomTestUtil.randomString();
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		NotificationTemplate notificationTemplate1 =
			_addEmailNotificationTemplate(
				from, fromName, role.getName(), userGroup.getName());

		NotificationTemplate notificationTemplate2 = _addNotificationTemplate(
			NotificationRecipientConstants.TYPE_ROLE,
			NotificationConstants.TYPE_USER_NOTIFICATION,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_ROLE_NAME,
				role.getName()));
		NotificationTemplate notificationTemplate3 = _addNotificationTemplate(
			NotificationRecipientConstants.TYPE_USER_GROUP,
			NotificationConstants.TYPE_USER_NOTIFICATION,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_USER_GROUP_NAME,
				userGroup.getName()));

		User user = UserTestUtil.addUser();

		_users.add(user);

		NotificationTemplate notificationTemplate4 = _addNotificationTemplate(
			NotificationRecipientConstants.TYPE_USER,
			NotificationConstants.TYPE_USER_NOTIFICATION,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_USER_SCREEN_NAME,
				user.getScreenName()));

		File larFile = _exportNotificationTemplates();

		String roleName = RandomTestUtil.randomString();

		role = _roleLocalService.updateRole(
			role.getExternalReferenceCode(), role.getRoleId(), roleName,
			role.getTitleMap(), role.getDescriptionMap(), role.getSubtype(),
			ServiceContextTestUtil.getServiceContext());

		String userGroupName = RandomTestUtil.randomString();

		userGroup = _userGroupLocalService.updateUserGroup(
			userGroup.getExternalReferenceCode(),
			TestPropsValues.getCompanyId(), userGroup.getUserGroupId(),
			userGroupName, userGroup.getDescription(),
			ServiceContextTestUtil.getServiceContext());

		user = _userLocalService.updateScreenName(
			user.getUserId(), RandomTestUtil.randomString());

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate1);
		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate2);
		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate3);
		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate4);

		_importNotificationTemplates(larFile, null);

		NotificationTemplate importedNotificationTemplate1 =
			_getNotificationTemplate(
				notificationTemplate1.getExternalReferenceCode());
		NotificationTemplate importedNotificationTemplate2 =
			_getNotificationTemplate(
				notificationTemplate2.getExternalReferenceCode());
		NotificationTemplate importedNotificationTemplate3 =
			_getNotificationTemplate(
				notificationTemplate3.getExternalReferenceCode());
		NotificationTemplate importedNotificationTemplate4 =
			_getNotificationTemplate(
				notificationTemplate4.getExternalReferenceCode());

		_notificationTemplates.add(importedNotificationTemplate1);
		_notificationTemplates.add(importedNotificationTemplate2);
		_notificationTemplates.add(importedNotificationTemplate3);
		_notificationTemplates.add(importedNotificationTemplate4);

		_assertNotificationRecipientSettings(
			importedNotificationTemplate1,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_BCC, userGroupName),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_BCC_TYPE,
				NotificationRecipientConstants.TYPE_USER_GROUP),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_FROM, from),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_FROM_NAME,
				LocalizedMapUtil.getLocalizedMap(fromName)),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_TO, roleName),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_TO_TYPE,
				NotificationRecipientConstants.TYPE_ROLE));
		_assertNotificationRecipientSettings(
			importedNotificationTemplate2,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_ROLE_NAME,
				roleName));
		_assertNotificationRecipientSettings(
			importedNotificationTemplate3,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_USER_GROUP_NAME,
				userGroupName));
		_assertNotificationRecipientSettings(
			importedNotificationTemplate4,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_USER_SCREEN_NAME,
				user.getScreenName()));

		_roleLocalService.deleteRole(role);
		_userGroupLocalService.deleteUserGroup(userGroup);
	}

	@Test
	public void testExportImportNotificationTemplatesWithSystemDeletions()
		throws Exception {

		NotificationTemplate systemNotificationTemplate =
			_addSystemNotificationTemplate();

		String externalReferenceCode =
			systemNotificationTemplate.getExternalReferenceCode();

		_notificationTemplateLocalService.deleteNotificationTemplate(
			systemNotificationTemplate);

		File larFile = new ExportImportExecutor(
		).withDeletions(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeNotificationTemplates(
		).executeExport();

		_notificationTemplates.add(
			_notificationTemplateLocalService.addAssigneeNotificationTemplate(
				externalReferenceCode, TestPropsValues.getUserId(),
				RandomTestUtil.randomString()));

		new ExportImportExecutor(
		).withDeletions(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeNotificationTemplates(
		).withLARFile(
			larFile
		).executeImport();

		Assert.assertNotNull(_fetchNotificationTemplate(externalReferenceCode));
	}

	@Test
	public void testExportImportNotificationTemplatesWithUserNotificationType()
		throws Exception {

		NotificationTemplate notificationTemplate =
			_addUserNotificationTemplate(TestPropsValues.getUserId());

		Map<String, Object> notificationRecipientSettingsMap =
			_getNotificationRecipientSettingsMap(notificationTemplate);

		File larFile = _exportNotificationTemplates();

		_notificationTemplateLocalService.deleteNotificationTemplate(
			notificationTemplate);

		_importNotificationTemplates(larFile, null);

		NotificationTemplate importedNotificationTemplate =
			_getNotificationTemplate(
				notificationTemplate.getExternalReferenceCode());

		_notificationTemplates.add(importedNotificationTemplate);

		_assertNotificationRecipientSettings(
			notificationRecipientSettingsMap, importedNotificationTemplate);
		_assertNotificationTemplate(
			notificationTemplate, importedNotificationTemplate);
	}

	@Test
	public void testExportImportObjectDefinitions() throws Exception {
		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		ObjectField[] objectFields = _addObjectFields(3, objectDefinition);

		File larFile1 = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeObjectDefinitions(
		).executeExport();

		_objectFieldLocalService.deleteObjectField(objectFields[0]);
		_objectFieldLocalService.deleteObjectField(objectFields[1]);

		File larFile2 = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeObjectDefinitions(
		).executeExport();

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeObjectDefinitions(
		).withLARFile(
			larFile1
		).executeImport();

		_assertObjectDefinition(
			objectDefinition, objectFields.length, objectFields);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeObjectDefinitions(
		).withLARFile(
			larFile2
		).executeImport();

		_assertObjectDefinition(objectDefinition, 1, objectFields[2]);
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-114638")
	public void testExportImportObjectDefinitionsWithWorkflowDefinitionLinks()
		throws Exception {

		// Published workflow definition

		ObjectDefinition objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);
		WorkflowDefinition workflowDefinition1 = _addWorkflowDefinition(true);

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition,
			HashMapBuilder.put(
				0L, workflowDefinition1.getName()
			).build());

		objectDefinition = _updateModifiedDate(objectDefinition);

		File larFile1 = _exportObjectDefinitions(
			objectDefinition.getModifiedDate());

		File larFile2 = _exportWorkflowDefinitions();

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		_deleteWorkflowDefinition(workflowDefinition1);

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeWorkflowDefinitions(
		).withLARFile(
			larFile2
		).executeImport();

		_importObjectDefinitions(larFile1);

		objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinition.getExternalReferenceCode(),
					TestPropsValues.getCompanyId());

		_assertWorkflowDefinitionLinks(
			HashMapBuilder.put(
				0L, workflowDefinition1.getName()
			).build(),
			objectDefinition);

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectDefinition);

		Assert.assertEquals(
			WorkflowConstants.STATUS_PENDING, objectEntry.getStatus());

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		// Workflow definition with a different external reference code

		objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);
		WorkflowDefinition workflowDefinition2 = _addWorkflowDefinition(true);

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition,
			HashMapBuilder.put(
				0L, workflowDefinition2.getName()
			).build());

		objectDefinition = _updateModifiedDate(objectDefinition);

		larFile1 = _exportObjectDefinitions(objectDefinition.getModifiedDate());

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		_updateWorkflowDefinitionExternalReferenceCode(
			RandomTestUtil.randomString(), workflowDefinition2);

		_importObjectDefinitions(larFile1);

		objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinition.getExternalReferenceCode(),
					TestPropsValues.getCompanyId());

		_assertWorkflowDefinitionLinks(
			HashMapBuilder.put(
				0L, workflowDefinition2.getName()
			).build(),
			objectDefinition);

		Assert.assertNull(
			_kaleoDefinitionLocalService.
				fetchKaleoDefinitionByExternalReferenceCode(
					workflowDefinition2.getExternalReferenceCode(),
					TestPropsValues.getCompanyId()));

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		_deleteWorkflowDefinition(workflowDefinition2);

		// Workflow definition with a different name

		objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);
		WorkflowDefinition workflowDefinition3 = _addWorkflowDefinition(true);

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition,
			HashMapBuilder.put(
				0L, workflowDefinition3.getName()
			).build());

		objectDefinition = _updateModifiedDate(objectDefinition);

		larFile1 = _exportObjectDefinitions(objectDefinition.getModifiedDate());

		_updateWorkflowDefinitionExternalReferenceCode(
			RandomTestUtil.randomString(), workflowDefinition3);

		WorkflowDefinition workflowDefinition4 = _addWorkflowDefinition(true);

		_updateWorkflowDefinitionExternalReferenceCode(
			workflowDefinition3.getExternalReferenceCode(),
			workflowDefinition4);

		_importObjectDefinitions(larFile1);

		_assertWorkflowDefinitionLinks(
			HashMapBuilder.put(
				0L, workflowDefinition4.getName()
			).build(),
			objectDefinition);

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		_deleteWorkflowDefinition(workflowDefinition3);
		_deleteWorkflowDefinition(workflowDefinition4);

		// Workflow definition without an external reference code

		objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition,
			HashMapBuilder.put(
				0L, WorkflowDefinitionConstants.NAME_SINGLE_APPROVER
			).build());

		objectDefinition = _updateModifiedDate(objectDefinition);

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-49856")) {

			larFile1 = _exportObjectDefinitions(
				objectDefinition.getModifiedDate());
		}

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		_importObjectDefinitions(larFile1);

		objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinition.getExternalReferenceCode(),
					TestPropsValues.getCompanyId());

		_objectDefinitions.add(objectDefinition);

		_assertWorkflowDefinitionLinks(
			HashMapBuilder.put(
				0L, WorkflowDefinitionConstants.NAME_SINGLE_APPROVER
			).build(),
			objectDefinition);
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-114638")
	public void testExportImportObjectDefinitionsWithWorkflowDefinitionLinksWithInvalidGroupAndMissingGroup()
		throws Exception {

		// Invalid group

		ObjectDefinition objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_DEPOT);

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			objectDefinition.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
			StringPool.TRUE);

		objectDefinition = _objectDefinitionLocalService.getObjectDefinition(
			objectDefinition.getObjectDefinitionId());

		DepotEntry depotEntry = _addDepotEntry();

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition,
			HashMapBuilder.put(
				depotEntry.getGroupId(),
				WorkflowDefinitionConstants.NAME_SINGLE_APPROVER
			).build());

		objectDefinition = _updateModifiedDate(objectDefinition);

		File larFile = _exportObjectDefinitions(
			objectDefinition.getModifiedDate());

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		Group group1 = depotEntry.getGroup();

		_depotEntryLocalService.deleteDepotEntry(depotEntry);

		Group group2 = GroupTestUtil.addGroup();

		group2.setExternalReferenceCode(group1.getExternalReferenceCode());

		group2 = _groupLocalService.updateGroup(group2);

		ExportImportConfiguration exportImportConfiguration =
			_importObjectDefinitions(larFile);

		objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinition.getExternalReferenceCode(),
					TestPropsValues.getCompanyId());

		_objectDefinitions.add(objectDefinition);

		_assertWorkflowDefinitionLinks(
			Collections.emptyMap(), objectDefinition);

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		Assert.assertEquals(
			exportImportReportEntries.toString(), 1,
			exportImportReportEntries.size());

		ExportImportReportEntry exportImportReportEntry =
			_getExportImportReportEntry(
				objectDefinition.getExternalReferenceCode(),
				exportImportConfiguration);

		_assertExportImportReportEntry(
			_portal.getClassNameId(ObjectDefinition.class), 0,
			objectDefinition.getExternalReferenceCode(), 0, "object-definition",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_WARNING,
			exportImportReportEntry);

		Assert.assertEquals(
			LanguageUtil.format(
				LocaleUtil.getDefault(),
				StringBundler.concat(
					"the-following-sites-or-asset-libraries-are-not-valid-for-",
					"the-object-definition-scope-and-their-workflow-",
					"definition-links-were-removed-from-the-object-definition-",
					"x-x"),
				new Object[] {
					group2.getExternalReferenceCode(),
					objectDefinition.getLabel(LocaleUtil.getDefault())
				}),
			exportImportReportEntry.getErrorMessage());

		// Missing group

		objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_SITE);

		Group group3 = GroupTestUtil.addGroup();

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition,
			HashMapBuilder.put(
				0L, WorkflowDefinitionConstants.NAME_SINGLE_APPROVER
			).put(
				group3.getGroupId(),
				WorkflowDefinitionConstants.NAME_SINGLE_APPROVER
			).build());

		objectDefinition = _updateModifiedDate(objectDefinition);

		larFile = _exportObjectDefinitions(objectDefinition.getModifiedDate());

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		_groupLocalService.deleteGroup(group3);

		exportImportConfiguration = _importObjectDefinitions(larFile);

		objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinition.getExternalReferenceCode(),
					TestPropsValues.getCompanyId());

		_objectDefinitions.add(objectDefinition);

		_assertWorkflowDefinitionLinks(
			HashMapBuilder.put(
				0L, WorkflowDefinitionConstants.NAME_SINGLE_APPROVER
			).build(),
			objectDefinition);

		exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		Assert.assertEquals(
			exportImportReportEntries.toString(), 1,
			exportImportReportEntries.size());

		exportImportReportEntry = _getExportImportReportEntry(
			objectDefinition.getExternalReferenceCode(),
			exportImportConfiguration);

		_assertExportImportReportEntry(
			_portal.getClassNameId(ObjectDefinition.class), 0,
			objectDefinition.getExternalReferenceCode(), 0, "object-definition",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_WARNING,
			exportImportReportEntry);

		Assert.assertEquals(
			LanguageUtil.format(
				LocaleUtil.getDefault(),
				"the-following-sites-or-asset-libraries-do-not-exist-and-" +
					"were-removed-from-the-workflow-definition-links-of-the-" +
						"object-definition-x-x",
				new Object[] {
					group3.getExternalReferenceCode(),
					objectDefinition.getLabel(LocaleUtil.getDefault())
				}),
			exportImportReportEntry.getErrorMessage());
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-114638")
	public void testExportImportObjectDefinitionsWithWorkflowDefinitionLinksWithMissingWorkflowDefinition()
		throws Exception {

		// Missing workflow definition

		ObjectDefinition objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);
		WorkflowDefinition workflowDefinition1 = _addWorkflowDefinition(true);

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition,
			HashMapBuilder.put(
				0L, workflowDefinition1.getName()
			).build());

		objectDefinition = _updateModifiedDate(objectDefinition);

		File larFile1 = _exportObjectDefinitions(
			objectDefinition.getModifiedDate());

		File larFile2 = _exportWorkflowDefinitions();

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		_deleteWorkflowDefinition(workflowDefinition1);

		ExportImportConfiguration exportImportConfiguration =
			_importObjectDefinitions(larFile1);

		KaleoDefinition kaleoDefinition =
			_kaleoDefinitionLocalService.
				getKaleoDefinitionByExternalReferenceCode(
					workflowDefinition1.getExternalReferenceCode(),
					TestPropsValues.getCompanyId());

		Assert.assertEquals(
			workflowDefinition1.getName(), kaleoDefinition.getName());
		Assert.assertEquals(
			WorkflowConstants.STATUS_EMPTY, kaleoDefinition.getStatus());

		objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinition.getExternalReferenceCode(),
					TestPropsValues.getCompanyId());

		_assertWorkflowDefinitionLinks(
			HashMapBuilder.put(
				0L, workflowDefinition1.getName()
			).build(),
			objectDefinition);

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		_assertExportImportReportEntry(
			_portal.getClassNameId(KaleoDefinition.class), 0,
			workflowDefinition1.getExternalReferenceCode(), 0,
			KaleoDefinition.class.getName(),
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_EMPTY,
			exportImportReportEntries.get(0));

		Assert.assertEquals(
			exportImportReportEntries.toString(), 1,
			exportImportReportEntries.size());

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeWorkflowDefinitions(
		).withLARFile(
			larFile2
		).executeImport();

		kaleoDefinition =
			_kaleoDefinitionLocalService.
				getKaleoDefinitionByExternalReferenceCode(
					workflowDefinition1.getExternalReferenceCode(),
					TestPropsValues.getCompanyId());

		Assert.assertEquals(
			workflowDefinition1.getContent(), kaleoDefinition.getContent());
		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, kaleoDefinition.getStatus());

		_assertWorkflowDefinitionLinks(
			HashMapBuilder.put(
				0L, workflowDefinition1.getName()
			).build(),
			objectDefinition);

		ExportImportReportEntry exportImportReportEntry =
			_getExportImportReportEntry(
				workflowDefinition1.getExternalReferenceCode(),
				exportImportConfiguration);

		Assert.assertEquals(
			ExportImportReportEntryConstants.STATUS_RESOLVED,
			exportImportReportEntry.getStatus());

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		// Missing workflow definition without an external reference code

		objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);
		WorkflowDefinition workflowDefinition2 = _addWorkflowDefinition(true);

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition,
			HashMapBuilder.put(
				0L, workflowDefinition2.getName()
			).build());

		objectDefinition = _updateModifiedDate(objectDefinition);

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-49856")) {

			larFile1 = _exportObjectDefinitions(
				objectDefinition.getModifiedDate());
		}

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		_deleteWorkflowDefinition(workflowDefinition2);

		exportImportConfiguration = _importObjectDefinitions(larFile1);

		objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinition.getExternalReferenceCode(),
					TestPropsValues.getCompanyId());

		_objectDefinitions.add(objectDefinition);

		_assertWorkflowDefinitionLinks(
			Collections.emptyMap(), objectDefinition);

		Assert.assertNull(
			_kaleoDefinitionLocalService.fetchKaleoDefinition(
				workflowDefinition2.getName(),
				ServiceContextTestUtil.getServiceContext()));

		exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		Assert.assertEquals(
			exportImportReportEntries.toString(), 1,
			exportImportReportEntries.size());

		exportImportReportEntry = _getExportImportReportEntry(
			objectDefinition.getExternalReferenceCode(),
			exportImportConfiguration);

		_assertExportImportReportEntry(
			_portal.getClassNameId(ObjectDefinition.class), 0,
			objectDefinition.getExternalReferenceCode(), 0, "object-definition",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_WARNING,
			exportImportReportEntry);

		Assert.assertEquals(
			LanguageUtil.format(
				LocaleUtil.getDefault(),
				"the-following-workflow-definitions-do-not-exist-and-were-" +
					"removed-from-the-workflow-definition-links-of-the-" +
						"object-definition-x-x",
				new Object[] {
					workflowDefinition2.getName(),
					objectDefinition.getLabel(LocaleUtil.getDefault())
				}),
			exportImportReportEntry.getErrorMessage());
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-114638")
	public void testExportImportObjectDefinitionsWithoutWorkflowDefinitionLinks()
		throws Exception {

		ObjectDefinition objectDefinition = _addTextObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		objectDefinition = _updateModifiedDate(objectDefinition);

		File larFile = _exportObjectDefinitions(
			objectDefinition.getModifiedDate());

		_addOrUpdateWorkflowDefinitionLinks(
			objectDefinition,
			HashMapBuilder.put(
				0L, WorkflowDefinitionConstants.NAME_SINGLE_APPROVER
			).build());

		_importObjectDefinitions(larFile);

		_assertWorkflowDefinitionLinks(
			Collections.emptyMap(), objectDefinition);
	}

	@FeatureFlag("LPD-43996")
	@Test
	public void testExportImportObjectEntriesWithComments() throws Exception {

		// Company scope

		_testExportImportObjectEntriesWithComments(
			_stagingGroupHelper.fetchCompanyGroup(
				TestPropsValues.getCompanyId()),
			ObjectDefinitionConstants.SCOPE_COMPANY);

		// Site scope

		PropsUtil.set("feature.flag.LPD-43996", "false");

		try {
			_testExportImportObjectEntriesWithComments(
				GroupTestUtil.addGroup(), ObjectDefinitionConstants.SCOPE_SITE);
		}
		finally {
			PropsUtil.set("feature.flag.LPD-43996", "true");
		}
	}

	@Test
	@TestInfo("LPD-54863")
	public void testExportImportObjectEntriesWithErrorReport()
		throws Exception {

		_testExportImportObjectEntriesWithErrorReport(
			_stagingGroupHelper.fetchCompanyGroup(
				TestPropsValues.getCompanyId()),
			ObjectDefinitionConstants.SCOPE_COMPANY);
		_testExportImportObjectEntriesWithErrorReport(
			GroupTestUtil.addGroup(), ObjectDefinitionConstants.SCOPE_SITE);
	}

	@Ignore("LPD-40798")
	@Test
	@TestInfo("LPD-57756")
	public void testExportImportPriorityWithSiteScopeObjectEntries()
		throws Exception {

		Group group1 = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group1);

		LayoutTestUtil.addPortletToLayout(
			layout, JournalContentPortletKeys.JOURNAL_CONTENT);

		ObjectDefinition objectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_SITE);

		ObjectEntry[] objectEntries = _addObjectEntries(
			DLTestUtil.randomTextFileBytes(), 3, group1.getGroupId(),
			objectDefinition);

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group1.getGroupId()
		).withLayoutId(
			layout.getLayoutId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		Group group2 = GroupTestUtil.addGroup();

		ServiceRegistration<?> serviceRegistration =
			_bundleContext.registerService(
				StagedModelDataHandler.class,
				new BaseStagedModelDataHandler<Layout>() {

					@Override
					public String[] getClassNames() {
						return new String[] {Layout.class.getName()};
					}

					@Override
					protected void doExportStagedModel(
							PortletDataContext portletDataContext,
							Layout layout)
						throws Exception {
					}

					@Override
					protected void doImportStagedModel(
							PortletDataContext portletDataContext,
							Layout layout)
						throws Exception {

						throw new PortletDataException();
					}

				},
				HashMapDictionaryBuilder.<String, Object>put(
					"model.class.name", Layout.class.getName()
				).put(
					"service.ranking", Integer.MAX_VALUE
				).build());

		try {
			new ExportImportExecutor(
			).withExpectError(
			).withGroupId(
				group2.getGroupId()
			).withLARFile(
				larFile
			).withObjectEntries(
				objectDefinition
			).executeImport();

			Assert.fail();
		}
		catch (PortletDataException portletDataException) {
			List<ObjectEntry> objectEntriesList =
				_objectEntryLocalService.getObjectEntries(
					group2.getGroupId(),
					objectDefinition.getObjectDefinitionId(), QueryUtil.ALL_POS,
					QueryUtil.ALL_POS);

			Assert.assertEquals(
				Arrays.toString(objectEntries), objectEntries.length,
				objectEntriesList.size());
		}
		finally {
			if (serviceRegistration != null) {
				serviceRegistration.unregister();
			}
		}
	}

	@Test
	@TestInfo("LPD-64361")
	public void testExportImportPrivateLayoutsToOtherSite() throws Exception {
		Group group1 = GroupTestUtil.addGroup();

		Layout layout1 = LayoutTestUtil.addTypePortletLayout(group1, true);
		Layout layout2 = LayoutTestUtil.addTypePortletLayout(group1, true);

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group1.getGroupId()
		).withLayoutId(
			layout1.getLayoutId()
		).withPrivateLayouts(
		).executeExport();

		Group group2 = GroupTestUtil.addGroup();

		new ExportImportExecutor(
		).withGroupId(
			group2.getGroupId()
		).withIncludeLayoutSetLayouts(
		).withLARFile(
			larFile
		).withPrivateLayouts(
		).executeImport();

		layout1 = _layoutLocalService.fetchLayoutByExternalReferenceCode(
			layout1.getExternalReferenceCode(), group2.getGroupId());

		Assert.assertNotNull(layout1);

		layout2 = _layoutLocalService.fetchLayoutByExternalReferenceCode(
			layout2.getExternalReferenceCode(), group2.getGroupId());

		Assert.assertNull(layout2);
	}

	@Test
	public void testExportImportSiteObjectEntriesToOtherSite()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_SITE);

		Group group1 = GroupTestUtil.addGroup();

		ObjectEntry[] objectEntries = _addObjectEntries(
			DLTestUtil.randomTextFileBytes(), 3, group1.getGroupId(),
			objectDefinition);

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group1.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		Group group2 = GroupTestUtil.addGroup();

		new ExportImportExecutor(
		).withGroupId(
			group2.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).executeImport();

		List<ObjectEntry> objectEntriesList =
			_objectEntryLocalService.getObjectEntries(
				group2.getGroupId(), objectDefinition.getObjectDefinitionId(),
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		Assert.assertEquals(
			Arrays.toString(objectEntries), objectEntriesList.size(),
			objectEntries.length);
	}

	@Test
	public void testExportImportSiteObjectEntriesToSameSite() throws Exception {
		_testExportImportObjectEntriesToSameGroup(
			GroupTestUtil.addGroup(), ObjectDefinitionConstants.SCOPE_SITE);
	}

	@Test
	@TestInfo("LPD-77099")
	public void testExportImportSiteObjectEntriesWithIndividualDeletions()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		ObjectDefinition objectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_SITE);

		byte[] bytes = DLTestUtil.randomTextFileBytes();

		ObjectEntry[] objectEntries = _addObjectEntries(
			bytes, 3, group.getGroupId(), objectDefinition);

		File larFile1 = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_deleteObjectEntries(objectEntries[0], objectEntries[1]);

		File larFile2 = new ExportImportExecutor(
		).withDeletions(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				objectEntries[0].getExternalReferenceCode(),
				objectEntries[1].getExternalReferenceCode()
			).toString(),
			_getExternalReferenceCodesJSONArray(
				objectDefinition.getExternalReferenceCode() +
					_FILE_NAME_SUFFIX_DELETIONS,
				larFile2, group.getGroupId()
			).toString(),
			JSONCompareMode.LENIENT);
		JSONAssert.assertEquals(
			JSONUtil.putAll(
			).toString(),
			_getClassExternalReferenceCodesJSONArray(
				larFile2, group.getGroupId()
			).toString(),
			JSONCompareMode.STRICT);

		_deleteObjectEntries(objectEntries[2]);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile1
		).withObjectEntries(
			objectDefinition
		).executeImport();

		_assertObjectEntries(
			bytes, false, objectDefinition.getObjectDefinitionId(),
			objectEntries);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile2
		).withObjectEntries(
			objectDefinition
		).executeImport();

		_assertObjectEntries(
			bytes, false, objectDefinition.getObjectDefinitionId(),
			objectEntries);

		new ExportImportExecutor(
		).withDeletions(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile2
		).withObjectEntries(
			objectDefinition
		).executeImport();

		_assertObjectEntries(
			bytes, false, objectDefinition.getObjectDefinitionId(),
			objectEntries[2]);
		_assertNull(
			objectDefinition.getObjectDefinitionId(), objectEntries[0],
			objectEntries[1]);

		ExportImportConfiguration exportImportConfiguration =
			new ExportImportExecutor(
			).withDeletions(
			).withGroupId(
				group.getGroupId()
			).withLARFile(
				larFile2
			).withObjectEntries(
				objectDefinition
			).executeImport();

		for (ExportImportReportEntry exportImportReportEntry :
				_exportImportReportEntryLocalService.
					getExportImportReportEntries(
						TestPropsValues.getCompanyId(),
						exportImportConfiguration.
							getExportImportConfigurationId())) {

			Assert.assertNotEquals(
				objectEntries[0].getExternalReferenceCode(),
				exportImportReportEntry.getClassExternalReferenceCode());
			Assert.assertNotEquals(
				objectEntries[1].getExternalReferenceCode(),
				exportImportReportEntry.getClassExternalReferenceCode());
		}

		_assertObjectEntries(
			bytes, false, objectDefinition.getObjectDefinitionId(),
			objectEntries[2]);

		_testExportImportObjectEntriesWithIndividualDeletionsAndMissingPortlet(
			GroupTestUtil.addGroup(), ObjectDefinitionConstants.SCOPE_SITE);
	}

	@Test
	@TestInfo("LPD-77963")
	public void testExportImportSiteObjectEntriesWithMissingPortlet()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		List<ObjectField> objectFields = Collections.singletonList(
			ObjectFieldUtil.createObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT,
				ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
				RandomTestUtil.randomString(), "textField", false));

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				ObjectDefinitionTestUtil.getRandomName(), objectFields,
				ObjectDefinitionConstants.SCOPE_SITE);

		_objectEntryLocalService.addObjectEntry(
			group.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"textField", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.exportimport.internal.lifecycle." +
					"LoggerExportImportLifecycleListener",
				LoggerTestUtil.ERROR)) {

			Assert.assertThrows(
				MissingPortletDataHandlerException.class,
				() -> new ExportImportExecutor(
				).withGroupId(
					group.getGroupId()
				).withLARFile(
					larFile
				).withObjectEntries(
					objectDefinition
				).executeImport());
		}

		ObjectDefinition targetObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				ObjectDefinitionTestUtil.getRandomName(), objectFields,
				ObjectDefinitionConstants.SCOPE_COMPANY);

		targetObjectDefinition.setExternalReferenceCode(
			objectDefinition.getExternalReferenceCode());

		targetObjectDefinition =
			_objectDefinitionLocalService.updateObjectDefinition(
				targetObjectDefinition);

		_objectDefinitionLocalService.deployObjectDefinition(
			targetObjectDefinition);

		new ExportImportExecutor(
		).withExpectError(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).executeImport();

		Assert.assertEquals(
			1,
			_objectEntryLocalService.getObjectEntriesCount(
				targetObjectDefinition.getObjectDefinitionId()));
	}

	@Test
	@TestInfo("LPD-61997")
	public void testExportImportSiteObjectEntriesWithRelatedObjectEntries()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		_testExportImportObjectEntriesWithRelatedObjectEntries(
			group, ObjectDefinitionConstants.SCOPE_SITE,
			ObjectRelationshipConstants.TYPE_ONE_TO_MANY);
		_testExportImportObjectEntriesWithRelatedObjectEntries(
			group, ObjectDefinitionConstants.SCOPE_SITE,
			ObjectRelationshipConstants.TYPE_MANY_TO_MANY);
	}

	@Test
	@TestInfo("LPD-72635")
	public void testExportImportSiteObjectEntriesWithRichTextAndURLs()
		throws Exception {

		// File entry from a depot entry

		DepotEntry depotEntry = _addDepotEntry();

		ObjectDefinition objectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_SITE);

		Group sourceGroup = GroupTestUtil.addGroup();

		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			null, null, false, false,
			_addImageFileEntry(depotEntry.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(depotEntry.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(depotEntry.getGroupId()), true, objectDefinition,
			sourceGroup);

		// File entry from a depot entry, deleted before exporting

		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_EXPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				"", fileEntry.getGroupId()),
			false, false, _addImageFileEntry(depotEntry.getGroupId()), false,
			objectDefinition, sourceGroup);

		// File entry from a depot entry, deleted before importing

		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			false, _addImageFileEntry(depotEntry.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(depotEntry.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(depotEntry.getGroupId()), true,
			objectDefinition, sourceGroup);

		// File entry from a different group

		Group differentGroup = GroupTestUtil.addGroup();

		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			null, null, false, false,
			_addImageFileEntry(differentGroup.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(differentGroup.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(differentGroup.getGroupId()), true,
			objectDefinition, sourceGroup);

		// File entry from a different group, deleted before exporting

		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_EXPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				"", fileEntry.getGroupId()),
			false, false, _addImageFileEntry(differentGroup.getGroupId()),
			false, objectDefinition, sourceGroup);

		// File entry from a different group, deleted before importing

		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			false, _addImageFileEntry(differentGroup.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(differentGroup.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(differentGroup.getGroupId()), true,
			objectDefinition, sourceGroup);

		// File entry from the company group

		Company company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		Group companyGroup = company.getGroup();

		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			null, null, false, false,
			_addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			null, null, false, true,
			_addImageFileEntry(companyGroup.getGroupId()), true,
			objectDefinition, sourceGroup);

		// File entry from the company group, deleted before exporting

		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_EXPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				"", fileEntry.getGroupId()),
			false, false, _addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, sourceGroup);

		// File entry from the company group, deleted before importing

		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			false, _addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(companyGroup.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, _defaultReportEntryBiFunction, false,
			true, _addImageFileEntry(companyGroup.getGroupId()), true,
			objectDefinition, sourceGroup);

		// File entry from the same group

		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			null,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				fileEntry.getExternalReferenceCode(), targetGroup.getGroupId()),
			true, false, _addImageFileEntry(sourceGroup.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			null,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				fileEntry.getExternalReferenceCode(), targetGroup.getGroupId()),
			true, true, _addImageFileEntry(sourceGroup.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			null, null, true, true,
			_addImageFileEntry(sourceGroup.getGroupId()), true,
			objectDefinition, sourceGroup);

		// File entry from the same group, deleted before exporting

		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_EXPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				"", targetGroup.getGroupId()),
			true, false, _addImageFileEntry(sourceGroup.getGroupId()), false,
			objectDefinition, sourceGroup);

		// File entry from the same group, deleted before importing

		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				fileEntry.getExternalReferenceCode(), targetGroup.getGroupId()),
			true, false, _addImageFileEntry(sourceGroup.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT,
			(fileEntry, targetGroup) -> new ObjectValuePair<>(
				fileEntry.getExternalReferenceCode(), targetGroup.getGroupId()),
			true, true, _addImageFileEntry(sourceGroup.getGroupId()), false,
			objectDefinition, sourceGroup);
		_testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry.BEFORE_IMPORT, null, true, true,
			_addImageFileEntry(sourceGroup.getGroupId()), true,
			objectDefinition, sourceGroup);
	}

	@Test
	@TestInfo("LPD-75473")
	public void testExportImportTaxonomyVocabulariesAndCategories()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			group.getGroupId());

		AssetTestUtil.addCategory(
			group.getGroupId(), assetVocabulary.getVocabularyId());
		AssetTestUtil.addCategory(
			group.getGroupId(), assetVocabulary.getVocabularyId());

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeTaxonomies(
		).executeExport();

		JSONArray taxonomyVocabularyObjectEntriesJSONArray =
			_getExportedObjectEntriesJSONArray(
				"com.liferay.headless.admin.taxonomy.internal.resource.v1_0." +
					"TaxonomyVocabularyResourceImpl",
				larFile, group.getGroupId());

		Assert.assertEquals(
			taxonomyVocabularyObjectEntriesJSONArray.toString(), 1,
			taxonomyVocabularyObjectEntriesJSONArray.length());

		JSONArray taxonomyCategoryObjectEntriesJSONArray =
			_getExportedObjectEntriesJSONArray(
				"com.liferay.headless.admin.taxonomy.internal.resource.v1_0." +
					"TaxonomyCategoryResourceImpl",
				larFile, group.getGroupId());

		Assert.assertEquals(
			taxonomyCategoryObjectEntriesJSONArray.toString(), 2,
			taxonomyCategoryObjectEntriesJSONArray.length());

		_assetVocabularyLocalService.deleteVocabulary(assetVocabulary);

		Assert.assertNull(
			_assetVocabularyLocalService.fetchGroupVocabulary(
				group.getGroupId(), assetVocabulary.getName()));

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeTaxonomies(
		).withLARFile(
			larFile
		).executeImport();

		AssetVocabulary importedAssetVocabulary =
			_assetVocabularyLocalService.fetchGroupVocabulary(
				group.getGroupId(), assetVocabulary.getName());

		Assert.assertEquals(
			2,
			_assetCategoryLocalService.getVocabularyCategoriesCount(
				importedAssetVocabulary.getVocabularyId()));
	}

	@Test
	@TestInfo("LPD-58645")
	public void testExportImportWithDifferentScopedObjectEntries()
		throws Exception {

		Group group1 = GroupTestUtil.addGroupWithType(
			GroupConstants.TYPE_DEPOT);

		Layout layout = LayoutTestUtil.addTypePortletLayout(group1);

		ObjectDefinition objectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_SITE);

		_addObjectEntries(
			DLTestUtil.randomTextFileBytes(), 3, group1.getGroupId(),
			objectDefinition);

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group1.getGroupId()
		).withLayoutId(
			layout.getLayoutId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		Group group2 = GroupTestUtil.addGroupWithType(
			GroupConstants.TYPE_DEPOT);

		new ExportImportExecutor(
		).withExpectError(
		).withGroupId(
			group2.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).executeImport();

		List<ObjectEntry> objectEntries =
			_objectEntryLocalService.getObjectEntries(
				group2.getGroupId(), objectDefinition.getObjectDefinitionId(),
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		Assert.assertEquals(objectEntries.toString(), 0, objectEntries.size());
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-103799")
	public void testExportImportWorkflowDefinitions() throws Exception {
		WorkflowDefinition workflowDefinition1 = _addWorkflowDefinition(false);
		WorkflowDefinition workflowDefinition2 = _addWorkflowDefinition(true);
		WorkflowDefinition workflowDefinition3 = _fetchWorkflowDefinition(
			WorkflowDefinitionConstants.
				EXTERNAL_REFERENCE_CODE_SINGLE_APPROVER);

		WorkflowDefinition workflowDefinition4 = _addWorkflowDefinition(true);

		workflowDefinition4 = _workflowDefinitionManager.saveWorkflowDefinition(
			_getWorkflowDefinitionBytes(
				workflowDefinition4.getDescription(),
				workflowDefinition4.getName()),
			TestPropsValues.getCompanyId(),
			workflowDefinition4.getExternalReferenceCode(), 0,
			workflowDefinition4.getName(),
			WorkflowDefinitionConstants.SCOPE_ALL, false,
			workflowDefinition4.getTitle(), TestPropsValues.getUserId());

		WorkflowDefinition workflowDefinition5 = _addWorkflowDefinition(true);

		workflowDefinition5 = _workflowDefinitionManager.updateActive(
			false, TestPropsValues.getCompanyId(),
			workflowDefinition5.getName(), TestPropsValues.getUserId(),
			workflowDefinition5.getVersion());

		File larFile = _exportWorkflowDefinitions();

		_deleteWorkflowDefinition(workflowDefinition2);
		_deleteWorkflowDefinition(workflowDefinition5);

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeWorkflowDefinitions(
		).withLARFile(
			larFile
		).executeImport();

		_assertWorkflowDefinition(2, workflowDefinition1);
		_assertWorkflowDefinition(1, workflowDefinition2);
		_assertWorkflowDefinition(
			workflowDefinition3.getVersion() + 1, workflowDefinition3);
		_assertWorkflowDefinition(3, workflowDefinition4);
		_assertWorkflowDefinition(1, workflowDefinition5);
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-103799")
	public void testExportImportWorkflowDefinitionsWithAlwaysCurrentUser()
		throws Exception {

		User user = UserTestUtil.addUser();

		WorkflowDefinition workflowDefinition = _addWorkflowDefinition(
			true, user.getUserId());

		File larFile = _exportWorkflowDefinitions();

		_deleteWorkflowDefinition(workflowDefinition);

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeWorkflowDefinitions(
		).withLARFile(
			larFile
		).withUserIdStrategy(
			UserIdStrategy.ALWAYS_CURRENT_USER_ID
		).executeImport();

		WorkflowDefinition importedWorkflowDefinition =
			_fetchWorkflowDefinition(
				workflowDefinition.getExternalReferenceCode());

		Assert.assertEquals(
			TestPropsValues.getUserId(),
			importedWorkflowDefinition.getUserId());
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-103799")
	public void testExportImportWorkflowDefinitionsWithExistingOriginalCreator()
		throws Exception {

		User user = UserTestUtil.addUser();

		WorkflowDefinition workflowDefinition = _addWorkflowDefinition(
			true, user.getUserId());

		File larFile = _exportWorkflowDefinitions();

		_deleteWorkflowDefinition(workflowDefinition);

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeWorkflowDefinitions(
		).withLARFile(
			larFile
		).withUserIdStrategy(
			UserIdStrategy.CURRENT_USER_ID
		).executeImport();

		WorkflowDefinition importedWorkflowDefinition =
			_fetchWorkflowDefinition(
				workflowDefinition.getExternalReferenceCode());

		Assert.assertEquals(
			user.getUserId(), importedWorkflowDefinition.getUserId());
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-103799")
	public void testExportImportWorkflowDefinitionsWithIndividualDeletions()
		throws Exception {

		WorkflowDefinition workflowDefinition = _addWorkflowDefinition(true);

		File larFile1 = _exportWorkflowDefinitions();

		_deleteWorkflowDefinition(workflowDefinition);

		File larFile2 = new ExportImportExecutor(
		).withDeletions(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeWorkflowDefinitions(
		).executeExport();

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeWorkflowDefinitions(
		).withLARFile(
			larFile1
		).executeImport();

		Assert.assertNotNull(
			_fetchWorkflowDefinition(
				workflowDefinition.getExternalReferenceCode()));

		new ExportImportExecutor(
		).withDeletions(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeWorkflowDefinitions(
		).withLARFile(
			larFile2
		).executeImport();

		Assert.assertNull(
			_fetchWorkflowDefinition(
				workflowDefinition.getExternalReferenceCode()));
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-109013")
	public void testExportImportWorkflowDefinitionsWithMissingKaleoNotificationRecipients()
		throws Exception {

		User user1 = UserTestUtil.addUser();
		User user2 = UserTestUtil.addUser();
		User user3 = UserTestUtil.addUser();
		User user4 = UserTestUtil.addUser();

		WorkflowDefinition workflowDefinition = _addWorkflowDefinition(
			user1, user2, user3, user4);

		File larFile = _exportWorkflowDefinitions();

		_deleteWorkflowDefinition(workflowDefinition);

		_userLocalService.deleteUser(user3);
		_userLocalService.deleteUser(user4);

		ExportImportConfiguration exportImportConfiguration =
			new ExportImportExecutor(
			).withGroupId(
				_getCompanyGroupId()
			).withIncludeWorkflowDefinitions(
			).withLARFile(
				larFile
			).executeImport();

		KaleoNotification kaleoNotification = _getKaleoNotification(
			workflowDefinition);

		Assert.assertEquals(
			Collections.emptyList(),
			_kaleoNotificationRecipientLocalService.
				getKaleoNotificationRecipients(
					kaleoNotification.getKaleoNotificationId()));

		KaleoTask kaleoTask = _kaleoTaskLocalService.getKaleoNodeKaleoTask(
			kaleoNotification.getKaleoClassPK());

		Assert.assertEquals(
			List.of(user1.getUserId(), user2.getUserId()),
			ListUtil.sort(
				TransformUtil.transform(
					_kaleoTaskAssignmentLocalService.getKaleoTaskAssignments(
						kaleoTask.getKaleoTaskId()),
					KaleoTaskAssignment::getAssigneeClassPK)));

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		_assertExportImportReportEntry(
			_classNameLocalService.getClassNameId(KaleoDefinition.class), 0,
			workflowDefinition.getExternalReferenceCode(), 0,
			"workflow-definitions",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_WARNING,
			exportImportReportEntries.get(0));

		Assert.assertEquals(
			exportImportReportEntries.toString(), 1,
			exportImportReportEntries.size());

		_userLocalService.deleteUser(user1);
		_userLocalService.deleteUser(user2);
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-109013")
	public void testExportImportWorkflowDefinitionsWithMissingKaleoTaskAssignees()
		throws Exception {

		User user1 = UserTestUtil.addUser();
		User user2 = UserTestUtil.addUser();
		User user3 = UserTestUtil.addUser();
		User user4 = UserTestUtil.addUser();

		WorkflowDefinition workflowDefinition = _addWorkflowDefinition(
			user1, user2, user3, user4);

		File larFile = _exportWorkflowDefinitions();

		_deleteWorkflowDefinition(workflowDefinition);

		_userLocalService.deleteUser(user1);
		_userLocalService.deleteUser(user2);

		ExportImportConfiguration exportImportConfiguration = null;

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.batch.engine.internal." +
					"BatchEngineImportTaskExecutorImpl",
				LoggerTestUtil.ERROR)) {

			exportImportConfiguration = new ExportImportExecutor(
			).withGroupId(
				_getCompanyGroupId()
			).withIncludeWorkflowDefinitions(
			).withLARFile(
				larFile
			).executeImport();

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Specify at least one assignment for the review task node",
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Assert.assertNull(
			_fetchWorkflowDefinition(
				workflowDefinition.getExternalReferenceCode()));

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		_assertExportImportReportEntry(
			_classNameLocalService.getClassNameId(KaleoDefinition.class), 0,
			workflowDefinition.getExternalReferenceCode(), 0,
			"workflow-definitions",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_WARNING,
			exportImportReportEntries.get(0));
		_assertExportImportReportEntry(
			_classNameLocalService.getClassNameId(KaleoDefinition.class),
			workflowDefinition.getWorkflowDefinitionId(),
			workflowDefinition.getExternalReferenceCode(), 0,
			"workflow-definitions",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_ERROR,
			exportImportReportEntries.get(1));

		Assert.assertEquals(
			exportImportReportEntries.toString(), 2,
			exportImportReportEntries.size());

		_userLocalService.deleteUser(user3);
		_userLocalService.deleteUser(user4);
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-103799")
	public void testExportImportWorkflowDefinitionsWithMissingOriginalCreator()
		throws Exception {

		User user = UserTestUtil.addUser();

		WorkflowDefinition workflowDefinition = _addWorkflowDefinition(
			true, user.getUserId());

		File larFile = _exportWorkflowDefinitions();

		_deleteWorkflowDefinition(workflowDefinition);

		_userLocalService.deleteUser(user);

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeWorkflowDefinitions(
		).withLARFile(
			larFile
		).withUserIdStrategy(
			UserIdStrategy.CURRENT_USER_ID
		).executeImport();

		WorkflowDefinition importedWorkflowDefinition =
			_fetchWorkflowDefinition(
				workflowDefinition.getExternalReferenceCode());

		Assert.assertEquals(
			TestPropsValues.getUserId(),
			importedWorkflowDefinition.getUserId());
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-109012")
	public void testExportImportWorkflowDefinitionsWithMissingRole()
		throws Exception {

		Role role1 = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		Role role2 = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		WorkflowDefinition workflowDefinition = _addWorkflowDefinition(
			role1, role2);

		File larFile = _exportWorkflowDefinitions();

		_deleteWorkflowDefinition(workflowDefinition);

		_roleLocalService.deleteRole(role1);
		_roleLocalService.deleteRole(role2);

		ExportImportConfiguration exportImportConfiguration =
			new ExportImportExecutor(
			).withGroupId(
				_getCompanyGroupId()
			).withIncludeWorkflowDefinitions(
			).withLARFile(
				larFile
			).executeImport();

		Role importedRole1 = _roleLocalService.getRoleByExternalReferenceCode(
			role1.getExternalReferenceCode(), TestPropsValues.getCompanyId());

		KaleoDefinitionVersion kaleoDefinitionVersion =
			_kaleoDefinitionVersionLocalService.
				fetchLatestKaleoDefinitionVersion(
					TestPropsValues.getCompanyId(),
					workflowDefinition.getName());

		List<KaleoNotification> kaleoNotifications =
			_kaleoNotificationLocalService.
				getKaleoDefinitionVersionKaleoNotifications(
					KaleoNode.class.getName(),
					kaleoDefinitionVersion.getKaleoDefinitionVersionId());

		KaleoNotification kaleoNotification = kaleoNotifications.get(0);

		Assert.assertEquals(
			List.of(importedRole1.getClassPK()),
			TransformUtil.transform(
				_kaleoNotificationRecipientLocalService.
					getKaleoNotificationRecipients(
						kaleoNotification.getKaleoNotificationId()),
				KaleoNotificationRecipient::getRecipientClassPK));

		Assert.assertEquals(
			kaleoNotifications.toString(), 1, kaleoNotifications.size());

		Role importedRole2 = _roleLocalService.getRoleByExternalReferenceCode(
			role2.getExternalReferenceCode(), TestPropsValues.getCompanyId());
		KaleoTask kaleoTask = _kaleoTaskLocalService.getKaleoNodeKaleoTask(
			kaleoNotification.getKaleoClassPK());

		Assert.assertEquals(
			List.of(importedRole2.getRoleId()),
			TransformUtil.transform(
				_kaleoTaskAssignmentLocalService.getKaleoTaskAssignments(
					kaleoTask.getKaleoTaskId()),
				KaleoTaskAssignment::getAssigneeClassPK));

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		_assertExportImportReportEntry(
			_classNameLocalService.getClassNameId(Role.class), 0L,
			role1.getExternalReferenceCode(), 0L, "role",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_EMPTY,
			exportImportReportEntries.get(0));
		_assertExportImportReportEntry(
			_classNameLocalService.getClassNameId(Role.class), 0L,
			role2.getExternalReferenceCode(), 0L, "role",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_EMPTY,
			exportImportReportEntries.get(1));

		Assert.assertEquals(
			exportImportReportEntries.toString(), 2,
			exportImportReportEntries.size());

		_roleLocalService.deleteRole(importedRole1);
		_roleLocalService.deleteRole(importedRole2);
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-109013")
	public void testExportImportWorkflowDefinitionsWithMissingUsers()
		throws Exception {

		User user1 = UserTestUtil.addUser();
		User user2 = UserTestUtil.addUser();
		User user3 = UserTestUtil.addUser();
		User user4 = UserTestUtil.addUser();

		WorkflowDefinition workflowDefinition = _addWorkflowDefinition(
			user1, user2, user3, user4);

		File larFile = _exportWorkflowDefinitions();

		_deleteWorkflowDefinition(workflowDefinition);

		_userLocalService.deleteUser(user2);
		_userLocalService.deleteUser(user4);

		ExportImportConfiguration exportImportConfiguration =
			new ExportImportExecutor(
			).withGroupId(
				_getCompanyGroupId()
			).withIncludeWorkflowDefinitions(
			).withLARFile(
				larFile
			).executeImport();

		KaleoNotification kaleoNotification = _getKaleoNotification(
			workflowDefinition);

		Assert.assertEquals(
			List.of(user3.getUserId()),
			TransformUtil.transform(
				_kaleoNotificationRecipientLocalService.
					getKaleoNotificationRecipients(
						kaleoNotification.getKaleoNotificationId()),
				KaleoNotificationRecipient::getRecipientClassPK));

		KaleoTask kaleoTask = _kaleoTaskLocalService.getKaleoNodeKaleoTask(
			kaleoNotification.getKaleoClassPK());

		Assert.assertEquals(
			List.of(user1.getUserId()),
			TransformUtil.transform(
				_kaleoTaskAssignmentLocalService.getKaleoTaskAssignments(
					kaleoTask.getKaleoTaskId()),
				KaleoTaskAssignment::getAssigneeClassPK));

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		_assertExportImportReportEntry(
			_classNameLocalService.getClassNameId(KaleoDefinition.class), 0,
			workflowDefinition.getExternalReferenceCode(), 0,
			"workflow-definitions",
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_WARNING,
			exportImportReportEntries.get(0));

		Assert.assertEquals(
			exportImportReportEntries.toString(), 1,
			exportImportReportEntries.size());

		_userLocalService.deleteUser(user1);
		_userLocalService.deleteUser(user3);
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-49856"))
	@Test
	@TestInfo("LPD-103799")
	public void testExportImportWorkflowDefinitionsWithPermissions()
		throws Exception {

		WorkflowDefinition workflowDefinition = _addWorkflowDefinition(true);

		KaleoDefinitionVersion kaleoDefinitionVersion =
			_kaleoDefinitionVersionLocalService.
				fetchLatestKaleoDefinitionVersion(
					TestPropsValues.getCompanyId(),
					workflowDefinition.getName());

		Role userRole = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.USER);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(),
			KaleoDefinitionVersion.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(
				kaleoDefinitionVersion.getKaleoDefinitionVersionId()),
			userRole.getRoleId(), new String[] {ActionKeys.VIEW});

		File larFile = new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeWorkflowDefinitions(
		).withPermissions(
		).executeExport();

		_deleteWorkflowDefinition(workflowDefinition);

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeWorkflowDefinitions(
		).withLARFile(
			larFile
		).withPermissions(
		).executeImport();

		kaleoDefinitionVersion =
			_kaleoDefinitionVersionLocalService.
				fetchLatestKaleoDefinitionVersion(
					TestPropsValues.getCompanyId(),
					workflowDefinition.getName());

		AssertUtils.assertEquals(
			Arrays.asList(RoleConstants.USER, RoleConstants.OWNER),
			TransformUtil.transform(
				_resourcePermissionLocalService.getResourcePermissions(
					TestPropsValues.getCompanyId(),
					KaleoDefinitionVersion.class.getName(),
					ResourceConstants.SCOPE_INDIVIDUAL,
					String.valueOf(
						kaleoDefinitionVersion.getKaleoDefinitionVersionId())),
				resourcePermission -> {
					Role role = _roleLocalService.fetchRole(
						resourcePermission.getRoleId());

					return role.getName();
				}));
	}

	@Test
	@TestInfo("LPD-118551")
	public void testExportLayoutPageTemplateEntriesWithDeletions()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		_layoutPageTemplateEntryLocalService.deleteLayoutPageTemplateEntry(
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE,
				WorkflowConstants.STATUS_APPROVED));

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		_layoutPageTemplateEntryLocalService.deleteLayoutPageTemplateEntry(
			layoutPageTemplateEntry);

		Map<String, String[]> parameterMap = _getExportImportParameterMap(
			true, false, false, false, false, false, false, false,
			Collections.emptyList());

		parameterMap.put(
			PortletDataHandlerControl.getNamespacedName(
				LayoutPageTemplateAdminPortletKeys.LAYOUT_PAGE_TEMPLATES,
				LayoutPageTemplateEntry.class.getName() + "-" +
					LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE),
			new String[] {Boolean.FALSE.toString()});
		parameterMap.put(
			PortletDataHandlerKeys.PORTLET_DATA + "_" +
				LayoutPageTemplateAdminPortletKeys.LAYOUT_PAGE_TEMPLATES,
			new String[] {Boolean.TRUE.toString()});

		File file = _exportImportLocalService.exportLayoutsAsFile(
			_exportImportConfigurationLocalService.
				addDraftExportImportConfiguration(
					TestPropsValues.getUserId(),
					ExportImportConfigurationConstants.TYPE_EXPORT_LAYOUT,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildExportLayoutSettingsMap(
							TestPropsValues.getUser(), group.getGroupId(),
							false, new long[0], parameterMap)));

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				layoutPageTemplateEntry.getExternalReferenceCode()
			).toString(),
			String.valueOf(
				_getExternalReferenceCodesJSONArray(
					StringBundler.concat(
						LayoutPageTemplateEntry.class.getName(), "-",
						LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
						_FILE_NAME_SUFFIX_DELETIONS),
					file, group.getGroupId())),
			JSONCompareMode.STRICT);

		Assert.assertEquals(
			"1",
			_getModelDeletionCount(
				file, LayoutPageTemplateEntry.class.getName()));
	}

	@Test
	@TestInfo("LPD-104572")
	public void testExportObjectDefinitionsWithUnserializableObjectField()
		throws Exception {

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		try {
			ObjectField objectField = _addObjectFields(1, objectDefinition)[0];

			objectField.setReadOnly("1");

			_objectFieldLocalService.updateObjectField(objectField);

			try (LogCapture logCapture1 = LoggerTestUtil.configureLog4JLogger(
					"com.liferay.batch.engine.internal." +
						"BatchEngineExportTaskExecutorImpl",
					LoggerTestUtil.ERROR);
				LogCapture logCapture2 = LoggerTestUtil.configureLog4JLogger(
					"com.liferay.exportimport.internal.lifecycle." +
						"LoggerExportImportLifecycleListener",
					LoggerTestUtil.ERROR)) {

				new ExportImportExecutor(
				).withGroupId(
					group.getGroupId()
				).withIncludeObjectDefinitions(
				).executeExport();

				Assert.fail();
			}
			catch (PortletDataException portletDataException) {
				String message = portletDataException.getMessage();

				Assert.assertTrue(
					message,
					message.startsWith("Unable to export batch data for "));
			}
		}
		finally {
			_objectDefinitionLocalService.deleteObjectDefinition(
				objectDefinition);
		}
	}

	@Test
	@TestInfo("LPD-99059")
	public void testExportSiteObjectEntriesExceedingExportBatchSize()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				ObjectDefinitionTestUtil.getRandomName(),
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						RandomTestUtil.randomString(), "textField", false)),
				ObjectDefinitionConstants.SCOPE_SITE);

		Group group = GroupTestUtil.addGroup();

		int objectEntriesCount = 150;

		for (int i = 0; i < objectEntriesCount; i++) {
			_objectEntryLocalService.addObjectEntry(
				group.getGroupId(), TestPropsValues.getUserId(),
				objectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null,
				HashMapBuilder.<String, Serializable>put(
					"textField", RandomTestUtil.randomString()
				).build(),
				ServiceContextTestUtil.getServiceContext());
		}

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		JSONArray jsonArray = _getExportedObjectEntriesJSONArray(
			objectDefinition.getExternalReferenceCode(), larFile,
			group.getGroupId());

		Assert.assertEquals(objectEntriesCount, jsonArray.length());
	}

	@Test
	@TestInfo("LPD-118551")
	public void testExportSiteObjectEntriesWithDeletionWithoutExternalReferenceCode()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		ObjectDefinition objectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_SITE);

		ObjectEntry[] objectEntries = _addObjectEntries(
			DLTestUtil.randomTextFileBytes(), 1, group.getGroupId(),
			objectDefinition);

		_deleteObjectEntries(objectEntries);

		_systemEventLocalService.addSystemEvent(
			0, group.getGroupId(), null, objectDefinition.getClassName(),
			RandomTestUtil.randomLong(), RandomTestUtil.randomString(), null,
			SystemEventConstants.TYPE_DELETE, StringPool.BLANK);

		File file = new ExportImportExecutor(
		).withDeletions(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				objectEntries[0].getExternalReferenceCode()
			).toString(),
			String.valueOf(
				_getExternalReferenceCodesJSONArray(
					objectDefinition.getExternalReferenceCode() +
						_FILE_NAME_SUFFIX_DELETIONS,
					file, group.getGroupId())),
			JSONCompareMode.STRICT);

		Assert.assertEquals(
			"1", _getModelDeletionCount(file, objectDefinition.getClassName()));
	}

	@Test
	public void testGetDescriptionAndTagWithObjectDefinitionHierarchy()
		throws Exception {

		Tree tree = TreeTestUtil.createObjectDefinitionTree(
			_objectDefinitionLocalService, _objectRelationshipLocalService,
			true,
			LinkedHashMapBuilder.put(
				"A", new String[] {"AA"}
			).put(
				"AA", new String[] {"AAA"}
			).put(
				"AAA", new String[0]
			).build());

		ObjectDefinition objectDefinitionA =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "C_A");

		PortletDataHandler portletDataHandler =
			_portletDataHandlerProvider.provide(
				TestPropsValues.getCompanyId(),
				objectDefinitionA.getPortletId());

		String description = portletDataHandler.getDescription(
			LocaleUtil.getDefault());

		TreeTestUtil.forEachNodeObjectDefinition(
			tree.iterator(), _objectDefinitionLocalService,
			nodeObjectDefinition -> {
				if (nodeObjectDefinition.isRootNode()) {
					return;
				}

				String modelResourceNamePrefix =
					ResourceActionsUtil.getModelResourceNamePrefix();

				Assert.assertTrue(
					description.contains(
						LanguageUtil.get(
							LocaleUtil.getDefault(),
							modelResourceNamePrefix +
								nodeObjectDefinition.getResourceName())));
			});

		Assert.assertEquals(
			LanguageUtil.get(LocaleUtil.getDefault(), "root-object"),
			portletDataHandler.getTag(LocaleUtil.getDefault()));

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			_objectDefinitionLocalService,
			new String[] {"C_A", "C_AA", "C_AAA"}, _objectEntryLocalService,
			_objectRelationshipLocalService);
	}

	@Test
	@TestInfo("LPD-65748")
	public void testGetExportModelCount() throws Exception {
		String portletId = RandomTestUtil.randomString();

		Assert.assertNull(
			_portletDataHandlerProvider.provide(
				TestPropsValues.getCompanyId(), portletId));

		try (SafeCloseable safeCloseable = _register(
				new TestExportImportVulcanBatchEngineTaskItemDelegateBuilder(
				).withFunction(
					filter -> {
						if (filter != null) {
							return Page.of(Arrays.asList(new TestItem(1)));
						}

						return Page.of(
							Arrays.asList(
								new TestItem(1), new TestItem(2),
								new TestItem(3)));
					}
				).withPortletId(
					portletId
				).build())) {

			PortletDataHandler portletDataHandler =
				_portletDataHandlerProvider.provide(
					TestPropsValues.getCompanyId(), portletId);

			Assert.assertEquals(
				1,
				portletDataHandler.getExportModelCount(
					_getManifestSummary(
						PortletDataContextFactoryUtil.
							createExportPortletDataContext(
								TestPropsValues.getCompanyId(), 0L,
								new HashMap<>(),
								new Date(System.currentTimeMillis() - 10000),
								new Date(System.currentTimeMillis() - 5000),
								null),
						portletDataHandler)));

			// Filter is null

			Assert.assertEquals(
				3,
				portletDataHandler.getExportModelCount(
					_getManifestSummary(
						PortletDataContextFactoryUtil.
							createExportPortletDataContext(
								TestPropsValues.getCompanyId(), 0L,
								new HashMap<>(), null, null, null),
						portletDataHandler)));
		}
	}

	@Test
	public void testGetExportModelCountWithObjectEntries() throws Exception {
		_testGetExportModelCount(
			GroupConstants.DEFAULT_PARENT_GROUP_ID,
			_addObjectDefinition(ObjectDefinitionConstants.SCOPE_COMPANY));
		_testGetExportModelCount(
			TestPropsValues.getGroupId(),
			_addObjectDefinition(ObjectDefinitionConstants.SCOPE_SITE));
	}

	@Test
	@TestInfo("LPD-75687")
	public void testGetRank() throws Exception {
		String portletId = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable = _register(
				new TestExportImportVulcanBatchEngineTaskItemDelegateBuilder(
				).withPortletId(
					portletId
				).build())) {

			PortletDataHandler portletDataHandler =
				_portletDataHandlerProvider.provide(
					TestPropsValues.getCompanyId(), portletId);

			Assert.assertEquals(100, portletDataHandler.getRank());
		}

		int rank1 = 101;

		try (SafeCloseable safeCloseable = _register(
				new TestExportImportVulcanBatchEngineTaskItemDelegateBuilder(
				).withPortletId(
					portletId
				).withRank(
					rank1
				).build())) {

			PortletDataHandler portletDataHandler =
				_portletDataHandlerProvider.provide(
					TestPropsValues.getCompanyId(), portletId);

			Assert.assertEquals(rank1, portletDataHandler.getRank());
		}

		int rank2 = 99;

		try (SafeCloseable safeCloseable = _register(
				new TestExportImportVulcanBatchEngineTaskItemDelegateBuilder(
				).withPortletId(
					portletId
				).withRank(
					rank2
				).build())) {

			PortletDataHandler portletDataHandler =
				_portletDataHandlerProvider.provide(
					TestPropsValues.getCompanyId(), portletId);

			Assert.assertEquals(rank2, portletDataHandler.getRank());
		}

		try (SafeCloseable safeCloseable1 = _register(
				new TestExportImportVulcanBatchEngineTaskItemDelegateBuilder(
				).withPortletId(
					portletId
				).build())) {

			try (SafeCloseable safeCloseable2 = _register(
					new TestExportImportVulcanBatchEngineTaskItemDelegateBuilder(
					).withPortletId(
						portletId
					).withRank(
						rank1
					).build())) {

				PortletDataHandler portletDataHandler =
					_portletDataHandlerProvider.provide(
						TestPropsValues.getCompanyId(), portletId);

				Assert.assertEquals(100, portletDataHandler.getRank());
			}

			try (SafeCloseable safeCloseable2 = _register(
					new TestExportImportVulcanBatchEngineTaskItemDelegateBuilder(
					).withPortletId(
						portletId
					).withRank(
						rank2
					).build())) {

				PortletDataHandler portletDataHandler =
					_portletDataHandlerProvider.provide(
						TestPropsValues.getCompanyId(), portletId);

				Assert.assertEquals(rank2, portletDataHandler.getRank());
			}

			try (SafeCloseable safeCloseable3 = _register(
					new TestExportImportVulcanBatchEngineTaskItemDelegateBuilder(
					).withPortletId(
						portletId
					).withRank(
						rank1
					).build());
				SafeCloseable safeCloseable4 = _register(
					new TestExportImportVulcanBatchEngineTaskItemDelegateBuilder(
					).withPortletId(
						portletId
					).withRank(
						rank2
					).build())) {

				PortletDataHandler portletDataHandler =
					_portletDataHandlerProvider.provide(
						TestPropsValues.getCompanyId(), portletId);

				Assert.assertEquals(rank2, portletDataHandler.getRank());
			}
		}
	}

	@Test
	@TestInfo("LPD-75687")
	public void testImportOrderByRank() throws Exception {

		// First: list type definition

		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		ListTypeDefinition listTypeDefinition = _addListTypeDefinition();

		ListTypeEntry[] listTypeEntries = _addListTypeEntries(
			3, listTypeDefinition);

		// Second: object definition

		String picklistName = StringUtil.randomId();
		String textFieldName = StringUtil.randomId();

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Arrays.asList(
					new PicklistObjectFieldBuilder(
					).externalReferenceCode(
						picklistName
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						picklistName
					).listTypeDefinitionId(
						listTypeDefinition.getListTypeDefinitionId()
					).build(),
					new TextObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						StringUtil.randomId()
					).required(
						false
					).build()));

		// Third: object entries

		ObjectEntry objectEntry = _addObjectEntry(
			GroupConstants.DEFAULT_PARENT_GROUP_ID, objectDefinition,
			(Map)HashMapBuilder.<String, Serializable>put(
				picklistName, listTypeEntries[0].getKey()
			).put(
				textFieldName, RandomTestUtil.randomString()
			).build());

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeListTypeDefinitions(
		).withIncludeObjectDefinitions(
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_objectEntryLocalService.deleteObjectEntry(objectEntry);

		_objectFieldLocalService.deleteObjectField(
			_objectFieldLocalService.fetchObjectField(
				picklistName, objectDefinition.getObjectDefinitionId()));

		_listTypeDefinitionLocalService.deleteListTypeDefinition(
			listTypeDefinition);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeListTypeDefinitions(
		).withIncludeObjectDefinitions(
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).executeImport();

		_assertListTypeDefinition(
			listTypeDefinition, listTypeEntries.length, listTypeEntries);

		Assert.assertNotNull(
			_objectFieldLocalService.fetchObjectField(
				picklistName, objectDefinition.getObjectDefinitionId()));

		List<ObjectEntry> importedObjectEntries =
			_objectEntryLocalService.getObjectEntries(
				GroupConstants.DEFAULT_PARENT_GROUP_ID,
				objectDefinition.getObjectDefinitionId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS);

		ObjectEntry importedObjectEntry = importedObjectEntries.get(0);

		Assert.assertEquals(
			listTypeEntries[0].getKey(),
			MapUtil.getString(importedObjectEntry.getValues(), picklistName));

		Assert.assertEquals(
			importedObjectEntries.toString(), 1, importedObjectEntries.size());
	}

	@Test
	@TestInfo("LPD-70661")
	public void testIsConfigurationEnabled() throws Exception {
		_testIsConfigurationEnabled(false);
		_testIsConfigurationEnabled(true);
	}

	@Test
	public void testIsHiddenWithObjectDefinitionHierarchy() throws Exception {

		// Allow standalone object entry setting is disabled

		TreeTestUtil.createObjectDefinitionTree(
			_objectDefinitionLocalService, _objectRelationshipLocalService,
			true,
			LinkedHashMapBuilder.put(
				"A", new String[] {"AA"}
			).put(
				"AA", new String[] {"AAA"}
			).put(
				"AAA", new String[0]
			).build());

		ObjectDefinition objectDefinitionA =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "C_A");

		PortletDataHandler portletDataHandler =
			_portletDataHandlerProvider.provide(
				TestPropsValues.getCompanyId(),
				objectDefinitionA.getPortletId());

		Assert.assertFalse(portletDataHandler.isHidden());

		ObjectDefinition objectDefinitionAA =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "C_AA");

		ObjectDefinitionSetting objectDefinitionSetting =
			_objectDefinitionSettingLocalService.fetchObjectDefinitionSetting(
				objectDefinitionAA.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.
					NAME_ALLOW_STANDALONE_OBJECT_ENTRY);

		objectDefinitionSetting.setValue(StringPool.FALSE);

		objectDefinitionSetting =
			_objectDefinitionSettingLocalService.updateObjectDefinitionSetting(
				objectDefinitionSetting);

		_objectDefinitionLocalService.deployObjectDefinition(
			_objectDefinitionLocalService.getObjectDefinition(
				objectDefinitionAA.getObjectDefinitionId()));

		portletDataHandler = _portletDataHandlerProvider.provide(
			TestPropsValues.getCompanyId(), objectDefinitionAA.getPortletId());

		Assert.assertTrue(portletDataHandler.isHidden());

		// Allow standalone object entry setting is enabled

		objectDefinitionSetting.setValue(StringPool.TRUE);

		_objectDefinitionSettingLocalService.updateObjectDefinitionSetting(
			objectDefinitionSetting);

		_objectDefinitionLocalService.deployObjectDefinition(
			_objectDefinitionLocalService.getObjectDefinition(
				objectDefinitionAA.getObjectDefinitionId()));

		portletDataHandler = _portletDataHandlerProvider.provide(
			TestPropsValues.getCompanyId(), objectDefinitionAA.getPortletId());

		Assert.assertFalse(portletDataHandler.isHidden());

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			_objectDefinitionLocalService,
			new String[] {"C_A", "C_AA", "C_AAA"}, _objectEntryLocalService,
			_objectRelationshipLocalService);
	}

	@Test
	@TestInfo("LPD-109747")
	public void testIsStaged() throws Exception {
		_testIsStaged(false);
		_testIsStaged(true);
	}

	@Test
	@TestInfo("LPD-73132")
	public void testIsStagedWithObjectDefinitions() throws Exception {
		String portletId = StringBundler.concat(
			ObjectPortletKeys.OBJECT_DEFINITIONS, StringPool.POUND,
			RandomTestUtil.randomString());

		Assert.assertNull(
			_portletDataHandlerProvider.provide(
				TestPropsValues.getCompanyId(), portletId));

		try (SafeCloseable safeCloseable = _register(
				new TestExportImportVulcanBatchEngineTaskItemDelegateBuilder(
				).withPortletId(
					portletId
				).build())) {

			PortletDataHandler portletDataHandler =
				_portletDataHandlerProvider.provide(
					TestPropsValues.getCompanyId(), portletId);

			Assert.assertFalse(portletDataHandler.isStaged());
		}
	}

	public static class TestItem implements Serializable {

		public TestItem(long id) {
			this.id = id;
		}

		public long getId() {
			return id;
		}

		public void setId(long id) {
			this.id = id;
		}

		protected long id;

	}

	private DLFileEntry _addDLFileEntry(byte[] content, long groupId)
		throws Exception {

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), groupId, 0,
			TempFileEntryUtil.getTempFileName(
				RandomTestUtil.randomString() + ".txt"),
			ContentTypes.TEXT_PLAIN, RandomTestUtil.randomString(),
			StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
			new ByteArrayInputStream(content), 0, null, null, null,
			ServiceContextTestUtil.getServiceContext());

		return _dlFileEntryLocalService.getFileEntry(
			fileEntry.getFileEntryId());
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());
	}

	private NotificationTemplate _addEmailNotificationTemplate(
			String from, String fromName, String roleName, String userGroupName)
		throws Exception {

		return _addNotificationTemplate(
			NotificationRecipientConstants.TYPE_EMAIL,
			NotificationConstants.TYPE_EMAIL,
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_BCC, userGroupName),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_BCC_TYPE,
				NotificationRecipientConstants.TYPE_USER_GROUP),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_FROM, from),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_FROM_NAME,
				LocalizedMapUtil.getLocalizedMap(fromName)),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_TO, roleName),
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_TO_TYPE,
				NotificationRecipientConstants.TYPE_ROLE));
	}

	private ObjectDefinition _addEmailObjectDefinition() throws Exception {
		ObjectDefinition objectDefinition = _addObjectDefinition(
			ObjectDefinitionConstants.SCOPE_COMPANY);

		ObjectFieldUtil.addCustomObjectField(
			new EmailAddressObjectFieldBuilder(
			).labelMap(
				RandomTestUtil.randomLocaleStringMap()
			).name(
				_OBJECT_FIELD_NAME_EMAIL
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).userId(
				TestPropsValues.getUserId()
			).build());

		return objectDefinition;
	}

	private FileEntry _addImageFileEntry(long groupId) throws Exception {
		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), groupId,
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			StringUtil.randomString(), ContentTypes.IMAGE_JPEG,
			FileUtil.getBytes(getClass(), "dependencies/image.jpg"), null, null,
			null, ServiceContextTestUtil.getServiceContext());
	}

	private ListTypeDefinition _addListTypeDefinition() throws Exception {
		return _listTypeDefinitionLocalService.addListTypeDefinition(
			null, TestPropsValues.getUserId(),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			false, Collections.emptyList(), new ServiceContext());
	}

	private ListTypeEntry[] _addListTypeEntries(
			int count, ListTypeDefinition listTypeDefinition)
		throws Exception {

		ListTypeEntry[] listTypeEntries = new ListTypeEntry[count];

		for (int i = 0; i < count; i++) {
			listTypeEntries[i] = _listTypeEntryLocalService.addListTypeEntry(
				null, TestPropsValues.getUserId(),
				listTypeDefinition.getListTypeDefinitionId(),
				RandomTestUtil.randomString(),
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				0, listTypeDefinition.isSystem());
		}

		return listTypeEntries;
	}

	private NotificationTemplate _addNotificationTemplate(long userId)
		throws Exception {

		NotificationContext notificationContext =
			NotificationTemplateUtil.createNotificationContext(
				_userLocalService.getUser(userId),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(),
				NotificationConstants.TYPE_EMAIL);

		List<NotificationRecipientSetting> notificationRecipientSettings =
			new ArrayList<>(
				notificationContext.getNotificationRecipientSettings());

		notificationRecipientSettings.add(
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_BCC,
				RandomTestUtil.randomString() + "@liferay.com"));
		notificationRecipientSettings.add(
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_BCC_TYPE,
				NotificationRecipientConstants.TYPE_EMAIL));
		notificationRecipientSettings.add(
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_CC,
				RandomTestUtil.randomString() + "@liferay.com"));
		notificationRecipientSettings.add(
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_CC_TYPE,
				NotificationRecipientConstants.TYPE_EMAIL));
		notificationRecipientSettings.add(
			NotificationRecipientSettingUtil.createNotificationRecipientSetting(
				NotificationRecipientSettingConstants.NAME_TO_TYPE,
				NotificationRecipientConstants.TYPE_EMAIL));

		notificationContext.setNotificationRecipientSettings(
			notificationRecipientSettings);

		NotificationTemplate notificationTemplate =
			notificationContext.getNotificationTemplate();

		notificationTemplate.setBodyMap(_getRandomLocalizedMap());
		notificationTemplate.setNameMap(_getRandomLocalizedMap());
		notificationTemplate.setRecipientType(
			NotificationRecipientConstants.TYPE_EMAIL);
		notificationTemplate.setSubjectMap(_getRandomLocalizedMap());

		notificationTemplate =
			_notificationTemplateLocalService.addNotificationTemplate(
				notificationContext);

		_notificationTemplates.add(notificationTemplate);

		return notificationTemplate;
	}

	private NotificationTemplate _addNotificationTemplate(
			String recipientType, String type,
			NotificationRecipientSetting... notificationRecipientSettings)
		throws Exception {

		NotificationContext notificationContext =
			NotificationTemplateUtil.createNotificationContext(
				Arrays.asList(notificationRecipientSettings), type);

		NotificationTemplate notificationTemplate =
			notificationContext.getNotificationTemplate();

		notificationTemplate.setBodyMap(_getRandomLocalizedMap());
		notificationTemplate.setNameMap(_getRandomLocalizedMap());
		notificationTemplate.setRecipientType(recipientType);
		notificationTemplate.setSubjectMap(_getRandomLocalizedMap());

		notificationTemplate =
			_notificationTemplateLocalService.addNotificationTemplate(
				notificationContext);

		_notificationTemplates.add(notificationTemplate);

		return notificationTemplate;
	}

	private ObjectDefinition _addObjectDefinition(String scope)
		throws Exception {

		String objectDefinitionName = ObjectDefinitionTestUtil.getRandomName();

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				objectDefinitionName,
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT,
						ObjectFieldConstants.DB_TYPE_LONG, true, false, null,
						RandomTestUtil.randomString(),
						_OBJECT_FIELD_NAME_ATTACHMENT_DOCS_AND_MEDIA,
						Arrays.asList(
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_ACCEPTED_FILE_EXTENSIONS
							).value(
								"txt"
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.NAME_FILE_SOURCE
							).value(
								ObjectFieldSettingConstants.VALUE_DOCS_AND_MEDIA
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
							).value(
								"100"
							).build()),
						false),
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT,
						ObjectFieldConstants.DB_TYPE_LONG, true, false, null,
						RandomTestUtil.randomString(),
						_OBJECT_FIELD_NAME_ATTACHMENT_SHOW_FILES_IN_DOCS_AND_MEDIA,
						Arrays.asList(
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_ACCEPTED_FILE_EXTENSIONS
							).value(
								"txt"
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.NAME_FILE_SOURCE
							).value(
								ObjectFieldSettingConstants.
									VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
							).value(
								"100"
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_SHOW_FILES_IN_LIBRARY
							).value(
								Boolean.TRUE.toString()
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_STORAGE_DL_FOLDER_PATH
							).value(
								StringPool.SLASH + objectDefinitionName
							).build()),
						false),
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT,
						ObjectFieldConstants.DB_TYPE_LONG, true, false, null,
						RandomTestUtil.randomString(),
						_OBJECT_FIELD_NAME_ATTACHMENT_USER_COMPUTER,
						Arrays.asList(
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_ACCEPTED_FILE_EXTENSIONS
							).value(
								"txt"
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.NAME_FILE_SOURCE
							).value(
								ObjectFieldSettingConstants.
									VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
							).value(
								"100"
							).build()),
						false),
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_RICH_TEXT,
						ObjectFieldConstants.DB_TYPE_CLOB, false, false, null,
						RandomTestUtil.randomString(),
						_OBJECT_FIELD_NAME_RICH_TEXT, false),
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						RandomTestUtil.randomString(), _OBJECT_FIELD_NAME_TEXT,
						Arrays.asList(
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.NAME_UNIQUE_VALUES
							).value(
								Boolean.TRUE.toString()
							).build()),
						false)),
				scope);

		if (Objects.equals(ObjectDefinitionConstants.SCOPE_DEPOT, scope)) {
			_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
				objectDefinition.getUserId(),
				objectDefinition.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS,
				StringPool.TRUE);
		}

		_objectDefinitions.add(objectDefinition);

		return objectDefinition;
	}

	private ObjectEntry[] _addObjectEntries(
			byte[] bytes, int count, long groupId,
			ObjectDefinition objectDefinition)
		throws Exception {

		ObjectEntry[] objectEntries = new ObjectEntry[count];

		for (int i = 0; i < count; i++) {
			objectEntries[i] = _addObjectEntry(
				bytes, groupId, objectDefinition,
				RandomTestUtil.randomString());
		}

		return objectEntries;
	}

	private ObjectEntry _addObjectEntry(
			byte[] bytes, long groupId, ObjectDefinition objectDefinition,
			Serializable objectFieldValue)
		throws Exception {

		Company company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		DLFileEntry dlFileEntry = _addDLFileEntry(
			DLTestUtil.randomTextFileBytes(), company.getGroupId());

		FileEntry tempFileEntry1 = _addTempFileEntry(
			DLTestUtil.randomTextFileBytes(), objectDefinition);
		FileEntry tempFileEntry2 = _addTempFileEntry(bytes, objectDefinition);

		return _addObjectEntry(
			groupId, objectDefinition,
			(Map)HashMapBuilder.<String, Serializable>put(
				_OBJECT_FIELD_NAME_ATTACHMENT_DOCS_AND_MEDIA,
				dlFileEntry.getFileEntryId()
			).put(
				_OBJECT_FIELD_NAME_ATTACHMENT_SHOW_FILES_IN_DOCS_AND_MEDIA,
				tempFileEntry1.getFileEntryId()
			).put(
				_OBJECT_FIELD_NAME_ATTACHMENT_USER_COMPUTER,
				tempFileEntry2.getFileEntryId()
			).put(
				_OBJECT_FIELD_NAME_TEXT, objectFieldValue
			).build());
	}

	private ObjectEntry _addObjectEntry(
			long groupId, ObjectDefinition objectDefinition,
			Map<String, Serializable> values)
		throws Exception {

		return _objectEntryLocalService.addObjectEntry(
			groupId, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null, values, ServiceContextTestUtil.getServiceContext());
	}

	private ObjectEntry _addObjectEntry(
			long groupId, ObjectDefinition objectDefinition,
			ObjectEntryComment[] objectEntryComments,
			Map<String, Serializable> values)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setAttribute(
			"objectEntryComments",
			(Serializable)ListUtil.fromArray(objectEntryComments));

		return _objectEntryLocalService.addObjectEntry(
			groupId, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null, values, serviceContext);
	}

	private ObjectField[] _addObjectFields(
			int count, ObjectDefinition objectDefinition)
		throws Exception {

		ObjectField[] objectFields = new ObjectField[count];

		for (int i = 0; i < count; i++) {
			objectFields[i] = ObjectFieldUtil.addCustomObjectField(
				new TextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					StringUtil.randomId()
				).objectDefinitionId(
					objectDefinition.getObjectDefinitionId()
				).required(
					false
				).userId(
					TestPropsValues.getUserId()
				).build());
		}

		return objectFields;
	}

	private NotificationTemplate _addObjectNotificationTemplate(
			ObjectDefinition objectDefinition)
		throws Exception {

		String objectFieldTermName1 =
			ObjectDefinitionNotificationTermUtil.getObjectFieldTermName(
				objectDefinition.getShortName(), _OBJECT_FIELD_NAME_TEXT);
		String objectFieldTermName2 =
			ObjectDefinitionNotificationTermUtil.getObjectFieldTermName(
				objectDefinition.getShortName(), _OBJECT_FIELD_NAME_EMAIL);

		NotificationTemplate notificationTemplate =
			_notificationTemplateLocalService.addNotificationTemplate(
				NotificationTemplateUtil.createNotificationContext(
					TestPropsValues.getUser(),
					objectDefinition.getObjectDefinitionId(),
					objectFieldTermName1 + " [%UNKNOWN_BODY_TERM%]",
					RandomTestUtil.randomString(),
					NotificationTemplateConstants.EDITOR_TYPE_RICH_TEXT,
					Arrays.asList(
						NotificationRecipientSettingUtil.
							createNotificationRecipientSetting(
								NotificationRecipientSettingConstants.NAME_FROM,
								"[%CURRENT_USER_EMAIL_ADDRESS%]"),
						NotificationRecipientSettingUtil.
							createNotificationRecipientSetting(
								NotificationRecipientSettingConstants.
									NAME_FROM_NAME,
								LocalizedMapUtil.getLocalizedMap(
									"[%CURRENT_USER_FIRST_NAME%]")),
						NotificationRecipientSettingUtil.
							createNotificationRecipientSetting(
								NotificationRecipientSettingConstants.NAME_TO,
								LocalizedMapUtil.getLocalizedMap(
									objectFieldTermName2 +
										", [%UNKNOWN_RECIPIENT_TERM%]")),
						NotificationRecipientSettingUtil.
							createNotificationRecipientSetting(
								NotificationRecipientSettingConstants.
									NAME_TO_TYPE,
								NotificationRecipientConstants.TYPE_TERM)),
					"[%UNKNOWN_SUBJECT_TERM%]",
					NotificationConstants.TYPE_EMAIL,
					TransformUtil.transform(
						_getAttachmentObjectFields(objectDefinition),
						ObjectField::getObjectFieldId)));

		_notificationTemplates.add(notificationTemplate);

		return notificationTemplate;
	}

	private void _addOrUpdateWorkflowDefinitionLinks(
			ObjectDefinition objectDefinition,
			Map<Long, String> workflowDefinitionNames)
		throws Exception {

		_objectDefinitionLocalService.addOrUpdateWorkflowDefinitionLinks(
			objectDefinition,
			TransformUtil.transform(
				workflowDefinitionNames.entrySet(),
				entry -> {
					WorkflowDefinitionLink workflowDefinitionLink =
						_workflowDefinitionLinkLocalService.
							createWorkflowDefinitionLink(0);

					workflowDefinitionLink.setGroupId(entry.getKey());
					workflowDefinitionLink.setUserId(
						TestPropsValues.getUserId());
					workflowDefinitionLink.setWorkflowDefinitionName(
						entry.getValue());

					return workflowDefinitionLink;
				}));
	}

	private PLOEntry _addPLOEntry(long userId, String languageId)
		throws Exception {

		return _ploEntryLocalService.addOrUpdatePLOEntry(
			RandomTestUtil.randomString(), TestPropsValues.getCompanyId(),
			userId, RandomTestUtil.randomString(), languageId,
			RandomTestUtil.randomString());
	}

	private NotificationTemplate _addSystemNotificationTemplate()
		throws Exception {

		NotificationTemplate notificationTemplate =
			_notificationTemplateLocalService.addAssigneeNotificationTemplate(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString());

		_notificationTemplates.add(notificationTemplate);

		return notificationTemplate;
	}

	private ObjectEntry _addSystemObjectEntry(ObjectDefinition objectDefinition)
		throws Exception {

		return _objectEntryLocalService.addObjectEntry(
			GroupConstants.DEFAULT_PARENT_GROUP_ID, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"name", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	private FileEntry _addTempFileEntry(
			byte[] content, ObjectDefinition objectDefinition)
		throws Exception {

		return TempFileEntryUtil.addTempFileEntry(
			TestPropsValues.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getPortletId(),
			TempFileEntryUtil.getTempFileName(
				RandomTestUtil.randomString() + ".txt"),
			FileUtil.createTempFile(content), ContentTypes.TEXT_PLAIN);
	}

	private ObjectDefinition _addTextObjectDefinition(String scope)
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

		_objectDefinitions.add(objectDefinition);

		return objectDefinition;
	}

	private ObjectEntry _addTextObjectEntry(
			long groupId, long userId, ObjectDefinition objectDefinition)
		throws Exception {

		return _objectEntryLocalService.addObjectEntry(
			groupId, userId, objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"textField", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	private NotificationTemplate _addUserNotificationTemplate(long userId)
		throws Exception {

		NotificationTemplate notificationTemplate =
			_notificationTemplateLocalService.addNotificationTemplate(
				NotificationTemplateUtil.createNotificationContext(
					_userLocalService.getUser(userId),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					NotificationConstants.TYPE_USER_NOTIFICATION));

		_notificationTemplates.add(notificationTemplate);

		return notificationTemplate;
	}

	private WorkflowDefinition _addWorkflowDefinition(boolean active)
		throws Exception {

		return _addWorkflowDefinition(active, TestPropsValues.getUserId());
	}

	private WorkflowDefinition _addWorkflowDefinition(
			boolean active, long userId)
		throws Exception {

		WorkflowDefinition workflowDefinition = null;

		String name = RandomTestUtil.randomString();

		byte[] bytes = _getWorkflowDefinitionBytes(
			RandomTestUtil.randomString(), name);

		if (active) {
			workflowDefinition =
				_workflowDefinitionManager.deployWorkflowDefinition(
					bytes, TestPropsValues.getCompanyId(),
					RandomTestUtil.randomString(), 0, name,
					WorkflowDefinitionConstants.SCOPE_ALL, false,
					RandomTestUtil.randomString(), userId);
		}
		else {
			workflowDefinition =
				_workflowDefinitionManager.saveWorkflowDefinition(
					bytes, TestPropsValues.getCompanyId(),
					RandomTestUtil.randomString(), 0, name,
					WorkflowDefinitionConstants.SCOPE_ALL, false,
					RandomTestUtil.randomString(), userId);
		}

		_workflowDefinitions.add(workflowDefinition);

		return workflowDefinition;
	}

	private WorkflowDefinition _addWorkflowDefinition(Role role1, Role role2)
		throws Exception {

		String name = RandomTestUtil.randomString();

		String content = StringUtil.replace(
			new String(
				FileUtil.getBytes(
					getClass(),
					"dependencies/role-recipients-and-assignments-workflow-" +
						"definition.json")),
			new String[] {
				"[$ROLE_ID_1$]", "[$ROLE_ID_2$]", "[$WORKFLOW_DEFINITION_NAME$]"
			},
			new String[] {
				String.valueOf(role1.getRoleId()),
				String.valueOf(role2.getRoleId()), name
			});

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				content.getBytes(), TestPropsValues.getCompanyId(),
				RandomTestUtil.randomString(), 0, name,
				WorkflowDefinitionConstants.SCOPE_ALL, false,
				RandomTestUtil.randomString(), TestPropsValues.getUserId());

		_workflowDefinitions.add(workflowDefinition);

		return workflowDefinition;
	}

	private WorkflowDefinition _addWorkflowDefinition(
			User user1, User user2, User user3, User user4)
		throws Exception {

		String name = RandomTestUtil.randomString();

		String content = StringUtil.replace(
			new String(
				FileUtil.getBytes(
					getClass(),
					"dependencies/user-recipients-and-assignments-workflow-" +
						"definition.json")),
			new String[] {
				"[$EMAIL_ADDRESS_1$]", "[$EMAIL_ADDRESS_2$]", "[$USER_ID_1$]",
				"[$USER_ID_2$]", "[$WORKFLOW_DEFINITION_NAME$]"
			},
			new String[] {
				user1.getEmailAddress(), user2.getEmailAddress(),
				String.valueOf(user3.getUserId()),
				String.valueOf(user4.getUserId()), name
			});

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				content.getBytes(), TestPropsValues.getCompanyId(),
				RandomTestUtil.randomString(), 0, name,
				WorkflowDefinitionConstants.SCOPE_ALL, false,
				RandomTestUtil.randomString(), TestPropsValues.getUserId());

		_workflowDefinitions.add(workflowDefinition);

		return workflowDefinition;
	}

	private void _assertComments(
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			ObjectEntryComment... objectEntryComments)
		throws Exception {

		ObjectEntry importedObjectEntry =
			_objectEntryLocalService.getObjectEntry(
				objectEntry.getExternalReferenceCode(),
				objectEntry.getGroupId(),
				objectDefinition.getObjectDefinitionId());

		long groupId = importedObjectEntry.getGroupId();

		if (groupId == 0) {
			groupId = objectEntry.getNonzeroGroupId();
		}

		for (ObjectEntryComment objectEntryComment : objectEntryComments) {
			Comment importedComment = _commentManager.getComment(
				groupId, objectEntryComment.getExternalReferenceCode());

			Assert.assertEquals(
				objectEntryComment.getExternalReferenceCode(),
				importedComment.getExternalReferenceCode());
			Assert.assertEquals(
				objectEntryComment.getText(), importedComment.getBody());

			if (Validator.isNull(
					objectEntryComment.
						getParentCommentExternalReferenceCode())) {

				continue;
			}

			Comment importedParentComment = _commentManager.getComment(
				groupId,
				objectEntryComment.getParentCommentExternalReferenceCode());

			Assert.assertEquals(
				importedParentComment.getCommentId(),
				importedComment.getParentCommentId());
		}
	}

	private void _assertExportImportReportEntry(
		long expectedClassNameId, long expectedClassPK,
		String expectedExternalReferenceCode, long expectedGroupId,
		String expectedModelNameLanguageKey, int expectedStatus,
		int expectedType, ExportImportReportEntry exportImportReportEntry) {

		Assert.assertEquals(
			expectedExternalReferenceCode,
			exportImportReportEntry.getClassExternalReferenceCode());
		Assert.assertEquals(
			expectedClassNameId, exportImportReportEntry.getClassNameId());
		Assert.assertEquals(
			expectedClassPK, exportImportReportEntry.getClassPK());
		Assert.assertEquals(
			expectedGroupId, exportImportReportEntry.getGroupId());
		Assert.assertEquals(
			expectedModelNameLanguageKey,
			exportImportReportEntry.getModelNameLanguageKey());
		Assert.assertEquals(
			expectedStatus, exportImportReportEntry.getStatus());
		Assert.assertEquals(expectedType, exportImportReportEntry.getType());
	}

	private void _assertListTypeDefinition(
			ListTypeDefinition listTypeDefinition, int listTypeEntriesCount,
			ListTypeEntry... listTypeEntries)
		throws Exception {

		ListTypeDefinition importedListTypeDefinition =
			_listTypeDefinitionLocalService.
				getListTypeDefinitionByExternalReferenceCode(
					listTypeDefinition.getExternalReferenceCode(),
					listTypeDefinition.getCompanyId());

		Assert.assertEquals(
			listTypeDefinition.getName(LocaleUtil.getDefault()),
			importedListTypeDefinition.getName(LocaleUtil.getDefault()));
		Assert.assertEquals(
			listTypeEntriesCount,
			_listTypeEntryLocalService.getListTypeEntriesCount(
				importedListTypeDefinition.getListTypeDefinitionId()));

		for (ListTypeEntry listTypeEntry : listTypeEntries) {
			ListTypeEntry importedListTypeEntry =
				_listTypeEntryLocalService.
					fetchListTypeEntryByExternalReferenceCode(
						listTypeEntry.getExternalReferenceCode(),
						listTypeEntry.getCompanyId(),
						importedListTypeDefinition.getListTypeDefinitionId());

			Assert.assertEquals(
				listTypeEntry.getKey(), importedListTypeEntry.getKey());
			Assert.assertEquals(
				listTypeEntry.getPriority(),
				importedListTypeEntry.getPriority());
		}
	}

	private void _assertNotificationRecipientSettings(
			Map<String, Object> expectedNotificationRecipientSettingsMap,
			NotificationTemplate notificationTemplate)
		throws Exception {

		Assert.assertEquals(
			expectedNotificationRecipientSettingsMap,
			_getNotificationRecipientSettingsMap(notificationTemplate));
	}

	private void _assertNotificationRecipientSettings(
			NotificationTemplate notificationTemplate,
			NotificationRecipientSetting...
				expectedNotificationRecipientSettings)
		throws Exception {

		NotificationRecipient notificationRecipient =
			notificationTemplate.getNotificationRecipient();

		Assert.assertEquals(
			ListUtil.sort(
				TransformUtil.transformToList(
					expectedNotificationRecipientSettings, this::_toString)),
			ListUtil.sort(
				TransformUtil.transform(
					notificationRecipient.getNotificationRecipientSettings(),
					this::_toString)));
	}

	private void _assertNotificationTemplate(
		NotificationTemplate expectedNotificationTemplate,
		NotificationTemplate notificationTemplate) {

		Assert.assertEquals(
			expectedNotificationTemplate.getBodyMap(),
			notificationTemplate.getBodyMap());
		Assert.assertEquals(
			expectedNotificationTemplate.getEditorType(),
			notificationTemplate.getEditorType());
		Assert.assertEquals(
			expectedNotificationTemplate.getNameMap(),
			notificationTemplate.getNameMap());
		Assert.assertEquals(
			expectedNotificationTemplate.getRecipientType(),
			notificationTemplate.getRecipientType());
		Assert.assertEquals(
			expectedNotificationTemplate.getSubjectMap(),
			notificationTemplate.getSubjectMap());
		Assert.assertEquals(
			expectedNotificationTemplate.getType(),
			notificationTemplate.getType());
		Assert.assertEquals(
			expectedNotificationTemplate.getUserId(),
			notificationTemplate.getUserId());
	}

	private void _assertNotificationTemplateRoleNames(
			String externalReferenceCode, String... expectedRoleNames)
		throws Exception {

		NotificationTemplate notificationTemplate = _getNotificationTemplate(
			externalReferenceCode);

		List<String> roleNames = TransformUtil.transform(
			_resourcePermissionLocalService.getResourcePermissions(
				TestPropsValues.getCompanyId(),
				NotificationTemplate.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(
					notificationTemplate.getNotificationTemplateId())),
			resourcePermission -> {
				Role role = _roleLocalService.fetchRole(
					resourcePermission.getRoleId());

				return (role == null) ? null : role.getName();
			});

		Assert.assertEquals(
			ListUtil.sort(Arrays.asList(expectedRoleNames)),
			ListUtil.sort(roleNames));
	}

	private void _assertNull(
		long objectDefinitionId, ObjectEntry... objectEntries) {

		for (ObjectEntry objectEntry : objectEntries) {
			Assert.assertNull(
				_objectEntryLocalService.fetchObjectEntry(
					objectEntry.getExternalReferenceCode(),
					objectEntry.getGroupId(), objectDefinitionId));
		}
	}

	private void _assertObjectDefinition(
			ObjectDefinition objectDefinition, int objectFieldsCount,
			ObjectField... objectFields)
		throws Exception {

		ObjectDefinition importedObjectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					objectDefinition.getExternalReferenceCode(),
					objectDefinition.getCompanyId());

		Assert.assertEquals(
			objectDefinition.getLabel(LocaleUtil.getDefault()),
			importedObjectDefinition.getLabel(LocaleUtil.getDefault()));
		Assert.assertEquals(
			objectDefinition.getName(), importedObjectDefinition.getName());
		Assert.assertEquals(
			objectFieldsCount,
			_objectFieldLocalService.getObjectFieldsCount(
				importedObjectDefinition.getObjectDefinitionId(), false));

		for (ObjectField objectField : objectFields) {
			ObjectField importedObjectField =
				_objectFieldLocalService.getObjectField(
					objectField.getExternalReferenceCode(),
					importedObjectDefinition.getObjectDefinitionId());

			Assert.assertEquals(
				objectField.getLabel(LocaleUtil.getDefault()),
				importedObjectField.getLabel(LocaleUtil.getDefault()));
			Assert.assertEquals(
				objectField.getName(), importedObjectField.getName());
		}
	}

	private void _assertObjectEntries(
			byte[] bytes, boolean empty, long objectDefinitionId,
			ObjectEntry... objectEntries)
		throws Exception {

		for (ObjectEntry objectEntry : objectEntries) {
			ObjectEntry importedObjectEntry =
				_objectEntryLocalService.getObjectEntry(
					objectEntry.getExternalReferenceCode(),
					objectEntry.getGroupId(), objectDefinitionId);

			if (empty) {
				Assert.assertEquals(
					WorkflowConstants.STATUS_EMPTY,
					importedObjectEntry.getStatus());

				return;
			}

			DLFileEntry dlFileEntry = _dlFileEntryLocalService.getFileEntry(
				MapUtil.getLong(
					importedObjectEntry.getValues(),
					_OBJECT_FIELD_NAME_ATTACHMENT_DOCS_AND_MEDIA));

			Assert.assertEquals(
				StringPool.BLANK,
				StringUtil.read(dlFileEntry.getContentStream()));

			dlFileEntry = _dlFileEntryLocalService.getFileEntry(
				MapUtil.getLong(
					importedObjectEntry.getValues(),
					_OBJECT_FIELD_NAME_ATTACHMENT_SHOW_FILES_IN_DOCS_AND_MEDIA));

			Assert.assertEquals(
				StringPool.BLANK,
				StringUtil.read(dlFileEntry.getContentStream()));

			dlFileEntry = _dlFileEntryLocalService.getFileEntry(
				MapUtil.getLong(
					importedObjectEntry.getValues(),
					_OBJECT_FIELD_NAME_ATTACHMENT_USER_COMPUTER));

			String content = StringUtil.read(dlFileEntry.getContentStream());

			Assert.assertArrayEquals(bytes, content.getBytes());
		}
	}

	private void _assertObjectNotificationTemplate(
		ObjectDefinition expectedObjectDefinition,
		List<ObjectField> expectedObjectFields,
		NotificationTemplate notificationTemplate) {

		Assert.assertEquals(
			expectedObjectDefinition.getObjectDefinitionId(),
			notificationTemplate.getObjectDefinitionId());
		Assert.assertEquals(
			TransformUtil.transform(
				expectedObjectFields, ObjectField::getObjectFieldId),
			TransformUtil.transform(
				_notificationTemplateAttachmentLocalService.
					getNotificationTemplateAttachments(
						notificationTemplate.getNotificationTemplateId()),
				NotificationTemplateAttachment::getObjectFieldId));
	}

	private void _assertPLOEntry(PLOEntry ploEntry, long userId)
		throws Exception {

		PLOEntry importedPLOEntry =
			_ploEntryLocalService.getPLOEntryByExternalReferenceCode(
				ploEntry.getExternalReferenceCode(),
				TestPropsValues.getCompanyId());

		Assert.assertEquals(ploEntry.getKey(), importedPLOEntry.getKey());
		Assert.assertEquals(
			ploEntry.getLanguageId(), importedPLOEntry.getLanguageId());
		Assert.assertEquals(ploEntry.getValue(), importedPLOEntry.getValue());
		Assert.assertEquals(userId, importedPLOEntry.getUserId());
	}

	private void _assertWorkflowDefinition(
			int version, WorkflowDefinition workflowDefinition)
		throws Exception {

		WorkflowDefinition importedWorkflowDefinition =
			_fetchWorkflowDefinition(
				workflowDefinition.getExternalReferenceCode());

		Assert.assertEquals(
			workflowDefinition.isActive(),
			importedWorkflowDefinition.isActive());
		Assert.assertEquals(
			workflowDefinition.getContent(),
			importedWorkflowDefinition.getContent());
		Assert.assertEquals(
			workflowDefinition.getDescription(),
			importedWorkflowDefinition.getDescription());
		Assert.assertEquals(
			workflowDefinition.getExternalReferenceCode(),
			importedWorkflowDefinition.getExternalReferenceCode());
		Assert.assertEquals(
			workflowDefinition.getName(), importedWorkflowDefinition.getName());
		Assert.assertEquals(
			workflowDefinition.getScope(),
			importedWorkflowDefinition.getScope());
		Assert.assertEquals(version, importedWorkflowDefinition.getVersion());
	}

	private void _assertWorkflowDefinitionLinks(
		Map<Long, String> expectedWorkflowDefinitionNames,
		ObjectDefinition objectDefinition) {

		Map<Long, String> workflowDefinitionNames = new HashMap<>();

		for (WorkflowDefinitionLink workflowDefinitionLink :
				_workflowDefinitionLinkLocalService.getWorkflowDefinitionLinks(
					objectDefinition.getCompanyId(),
					objectDefinition.getClassName())) {

			workflowDefinitionNames.put(
				workflowDefinitionLink.getGroupId(),
				workflowDefinitionLink.getWorkflowDefinitionName());
		}

		Assert.assertEquals(
			expectedWorkflowDefinitionNames, workflowDefinitionNames);
	}

	private void _deleteObjectEntries(ObjectEntry... objectEntries)
		throws Exception {

		for (ObjectEntry objectEntry : objectEntries) {
			_objectEntryLocalService.deleteObjectEntry(objectEntry);

			long fileEntryId = MapUtil.getLong(
				objectEntry.getValues(),
				_OBJECT_FIELD_NAME_ATTACHMENT_DOCS_AND_MEDIA);

			if (fileEntryId != 0) {
				_dlFileEntryLocalService.deleteFileEntry(fileEntryId);
			}

			fileEntryId = MapUtil.getLong(
				objectEntry.getValues(),
				_OBJECT_FIELD_NAME_ATTACHMENT_SHOW_FILES_IN_DOCS_AND_MEDIA);

			if (fileEntryId == 0) {
				continue;
			}

			_dlFileEntryLocalService.deleteFileEntry(fileEntryId);
		}
	}

	private void _deleteWorkflowDefinition(
			WorkflowDefinition workflowDefinition)
		throws Exception {

		if (workflowDefinition == null) {
			return;
		}

		_workflowDefinitionManager.updateActive(
			false, TestPropsValues.getCompanyId(), workflowDefinition.getName(),
			TestPropsValues.getUserId(), workflowDefinition.getVersion());

		_workflowDefinitionManager.undeployWorkflowDefinition(
			TestPropsValues.getCompanyId(), workflowDefinition.getName(),
			TestPropsValues.getUserId(), workflowDefinition.getVersion());
	}

	private File _exportLanguageOverrides() throws Exception {
		return new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeLanguageOverrides(
		).executeExport();
	}

	private File _exportNotificationTemplates() throws Exception {
		return new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeNotificationTemplates(
		).executeExport();
	}

	private File _exportObjectDefinitions(Date modifiedDate) throws Exception {
		return new ExportImportExecutor(
		).withDateRange(
			new Date(modifiedDate.getTime() - Time.DAY),
			new Date(modifiedDate.getTime() + Time.DAY)
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeObjectDefinitions(
		).executeExport();
	}

	private File _exportWorkflowDefinitions() throws Exception {
		return new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeWorkflowDefinitions(
		).executeExport();
	}

	private NotificationTemplate _fetchNotificationTemplate(
			String externalReferenceCode)
		throws Exception {

		return _notificationTemplateLocalService.
			fetchNotificationTemplateByExternalReferenceCode(
				externalReferenceCode, TestPropsValues.getCompanyId());
	}

	private WorkflowDefinition _fetchWorkflowDefinition(
			String externalReferenceCode)
		throws Exception {

		KaleoDefinition kaleoDefinition =
			_kaleoDefinitionLocalService.
				fetchKaleoDefinitionByExternalReferenceCode(
					externalReferenceCode, TestPropsValues.getCompanyId());

		if (kaleoDefinition == null) {
			return null;
		}

		return _workflowDefinitionManager.getWorkflowDefinition(
			kaleoDefinition.getKaleoDefinitionId());
	}

	private List<ObjectField> _getAttachmentObjectFields(
			ObjectDefinition objectDefinition)
		throws Exception {

		return Arrays.asList(
			_objectFieldLocalService.getObjectField(
				objectDefinition.getObjectDefinitionId(),
				_OBJECT_FIELD_NAME_ATTACHMENT_DOCS_AND_MEDIA),
			_objectFieldLocalService.getObjectField(
				objectDefinition.getObjectDefinitionId(),
				_OBJECT_FIELD_NAME_ATTACHMENT_USER_COMPUTER));
	}

	private JSONArray _getClassExternalReferenceCodesJSONArray(
			File file, long groupId)
		throws Exception {

		try (ZipFile zipFile = new ZipFile(file)) {
			ZipEntry zipEntry = zipFile.getEntry(
				ExportImportTestUtil.getBatchFileNameWithPath(
					"deletion-system-events.xml", groupId));

			if (zipEntry == null) {
				throw new FileNotFoundException();
			}

			Document document = _saxReader.read(
				zipFile.getInputStream(zipEntry));

			Element rootElement = document.getRootElement();

			return JSONUtil.toJSONArray(
				rootElement.elements("deletion-system-event"),
				deletionSystemEventElement ->
					deletionSystemEventElement.attributeValue(
						"class-external-reference-code"),
				exception -> {
					throw new RuntimeException(exception);
				});
		}
	}

	private long _getCompanyGroupId() throws Exception {
		Group group = _stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		return group.getGroupId();
	}

	private ExportImportConfiguration _getExportImportConfiguration(
			long backgroundTaskId)
		throws Exception {

		BackgroundTask backgroundTask =
			BackgroundTaskManagerUtil.getBackgroundTask(backgroundTaskId);

		return _exportImportConfigurationLocalService.
			getExportImportConfiguration(
				MapUtil.getLong(
					backgroundTask.getTaskContextMap(),
					"exportImportConfigurationId"));
	}

	private Map<String, String[]> _getExportImportParameterMap(
		boolean deletions, boolean includeDocumentLibrary,
		boolean includeLanguageOverrides,
		boolean includeLayoutSetLayoutsPortlet,
		boolean includeListTypeDefinitions,
		boolean includeNotificationTemplates, boolean includeObjectDefinitions,
		boolean includeWorkflowDefinitions,
		List<ObjectDefinition> objectDefinitions) {

		Map<String, String[]> parameterMap = HashMapBuilder.put(
			PortletDataHandlerKeys.DELETIONS,
			new String[] {Boolean.toString(deletions)}
		).put(
			PortletDataHandlerKeys.PERMISSIONS,
			new String[] {Boolean.FALSE.toString()}
		).put(
			PortletDataHandlerKeys.PERMISSIONS,
			new String[] {Boolean.FALSE.toString()}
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
			PortletDataHandlerKeys.PORTLET_DATA + "_" +
				DLPortletKeys.DOCUMENT_LIBRARY_ADMIN,
			() -> {
				if (includeDocumentLibrary) {
					return new String[] {Boolean.TRUE.toString()};
				}

				return null;
			}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA + "_" +
				NotificationPortletKeys.NOTIFICATION_TEMPLATES,
			() -> {
				if (includeNotificationTemplates) {
					return new String[] {Boolean.TRUE.toString()};
				}

				return null;
			}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA + "_" +
				ObjectPortletKeys.LIST_TYPE_DEFINITIONS,
			() -> {
				if (includeListTypeDefinitions) {
					return new String[] {Boolean.TRUE.toString()};
				}

				return null;
			}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA + "_" +
				ObjectPortletKeys.OBJECT_DEFINITIONS,
			() -> {
				if (includeObjectDefinitions) {
					return new String[] {Boolean.TRUE.toString()};
				}

				return null;
			}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA + "_" +
				PLOPortletKeys.PORTAL_LANGUAGE_OVERRIDE,
			() -> {
				if (includeLanguageOverrides) {
					return new String[] {Boolean.TRUE.toString()};
				}

				return null;
			}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA + "_" +
				WorkflowPortletKeys.CONTROL_PANEL_WORKFLOW,
			() -> {
				if (includeWorkflowDefinitions) {
					return new String[] {Boolean.TRUE.toString()};
				}

				return null;
			}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA_CONTROL_DEFAULT,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_SETUP_ALL,
			new String[] {Boolean.TRUE.toString()}
		).put(
			"PORTLET_DATA_com_liferay_layout_admin_web_portlet_" +
				"LayoutSetLayoutsPortlet",
			() -> {
				if (includeLayoutSetLayoutsPortlet) {
					return new String[] {Boolean.TRUE.toString()};
				}

				return null;
			}
		).build();

		for (ObjectDefinition objectDefinition : objectDefinitions) {
			if (objectDefinition.isEnableComments()) {
				parameterMap.put(
					PortletDataHandlerKeys.COMMENTS,
					new String[] {Boolean.TRUE.toString()});
			}

			parameterMap.put(
				PortletDataHandlerKeys.PORTLET_DATA + "_" +
					objectDefinition.getPortletId(),
				new String[] {Boolean.TRUE.toString()});
		}

		return parameterMap;
	}

	private ExportImportReportEntry _getExportImportReportEntry(
			String classExternalReferenceCode,
			ExportImportConfiguration exportImportConfiguration)
		throws Exception {

		List<ExportImportReportEntry> exportImportReportEntries =
			ListUtil.filter(
				_exportImportReportEntryLocalService.
					getExportImportReportEntries(
						TestPropsValues.getCompanyId(),
						exportImportConfiguration.
							getExportImportConfigurationId()),
				exportImportReportEntry -> Objects.equals(
					exportImportReportEntry.getClassExternalReferenceCode(),
					classExternalReferenceCode));

		Assert.assertEquals(
			exportImportReportEntries.toString(), 1,
			exportImportReportEntries.size());

		return exportImportReportEntries.get(0);
	}

	private JSONArray _getExportedObjectEntriesJSONArray(
			String fileNamePrefix, File file, long groupId)
		throws Exception {

		try (InputStream inputStream = new FileInputStream(file)) {
			return ExportImportTestUtil.getExportedJSONArray(
				fileNamePrefix, groupId, inputStream);
		}
	}

	private JSONArray _getExternalReferenceCodesJSONArray(
			String fileNamePrefix, File file, long groupId)
		throws Exception {

		JSONArray exportedJSONArray;

		try (InputStream inputStream = new FileInputStream(file)) {
			exportedJSONArray = ExportImportTestUtil.getExportedJSONArray(
				fileNamePrefix, groupId, inputStream);
		}

		if (exportedJSONArray == null) {
			throw new FileNotFoundException();
		}

		JSONArray externalReferenceCodesJSONArray =
			JSONFactoryUtil.createJSONArray();

		for (int i = 0; i < exportedJSONArray.length(); i++) {
			JSONObject jsonObject = exportedJSONArray.getJSONObject(i);

			externalReferenceCodesJSONArray.put(
				jsonObject.getString("externalReferenceCode"));
		}

		return externalReferenceCodesJSONArray;
	}

	private String _getFriendlyURL(FileEntry fileEntry) throws Exception {
		FriendlyURLEntry friendlyURLEntry =
			_friendlyURLEntryLocalService.getMainFriendlyURLEntry(
				_portal.getClassNameId(FileEntry.class),
				fileEntry.getFileEntryId());

		return friendlyURLEntry.getUrlTitle();
	}

	private long _getGuestRoleId() throws Exception {
		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.GUEST);

		return role.getRoleId();
	}

	private String _getImgTag(String previewURL) {
		return String.format("<p><img alt=\"\" src=\"%s\" /></p>", previewURL);
	}

	private KaleoNotification _getKaleoNotification(
			WorkflowDefinition workflowDefinition)
		throws Exception {

		KaleoDefinitionVersion kaleoDefinitionVersion =
			_kaleoDefinitionVersionLocalService.
				fetchLatestKaleoDefinitionVersion(
					TestPropsValues.getCompanyId(),
					workflowDefinition.getName());

		List<KaleoNotification> kaleoNotifications =
			_kaleoNotificationLocalService.
				getKaleoDefinitionVersionKaleoNotifications(
					KaleoNode.class.getName(),
					kaleoDefinitionVersion.getKaleoDefinitionVersionId());

		Assert.assertEquals(
			kaleoNotifications.toString(), 1, kaleoNotifications.size());

		return kaleoNotifications.get(0);
	}

	private LogCapture _getLogCapture(boolean expectError) {
		LogCapture logCapture = null;

		if (expectError) {
			logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.batch.engine.internal." +
					"BatchEngineImportTaskExecutorImpl",
				LoggerTestUtil.ERROR);
		}

		return logCapture;
	}

	private ManifestSummary _getManifestSummary(
			PortletDataContext portletDataContext,
			PortletDataHandler portletDataHandler)
		throws Exception {

		portletDataContext.setManifestSummary(new ManifestSummary());

		portletDataHandler.prepareManifestSummary(portletDataContext);

		return portletDataContext.getManifestSummary();
	}

	private String _getModelDeletionCount(File file, String manifestSummaryKey)
		throws Exception {

		try (ZipFile zipFile = new ZipFile(file)) {
			Document document = _saxReader.read(
				zipFile.getInputStream(zipFile.getEntry("manifest.xml")));

			Element rootElement = document.getRootElement();

			Element manifestSummaryElement = rootElement.element(
				"manifest-summary");

			for (Element element :
					manifestSummaryElement.elements("staged-model")) {

				if (Objects.equals(
						manifestSummaryKey,
						element.attributeValue("manifest-summary-key"))) {

					return element.attributeValue("deletion-count");
				}
			}
		}

		return null;
	}

	private Map<String, Object> _getNotificationRecipientSettingsMap(
			NotificationTemplate notificationTemplate)
		throws Exception {

		NotificationRecipient notificationRecipient =
			notificationTemplate.getNotificationRecipient();

		return NotificationRecipientSettingUtil.toMap(
			notificationRecipient.getNotificationRecipientSettings());
	}

	private NotificationTemplate _getNotificationTemplate(
			String externalReferenceCode)
		throws Exception {

		return _notificationTemplateLocalService.
			getNotificationTemplateByExternalReferenceCode(
				externalReferenceCode, TestPropsValues.getCompanyId());
	}

	private long _getObjectEntryGroupId(long groupId, String scope) {
		if (Objects.equals(ObjectDefinitionConstants.SCOPE_COMPANY, scope)) {
			return GroupConstants.DEFAULT_PARENT_GROUP_ID;
		}

		return groupId;
	}

	private String _getObjectEntryScopeKey(Group group, String scope) {
		if (Objects.equals(ObjectDefinitionConstants.SCOPE_COMPANY, scope)) {
			return null;
		}

		return group.getGroupKey();
	}

	private String _getPreviewURL(FileEntry fileEntry) throws Exception {
		return _dlURLHelper.getPreviewURL(
			fileEntry, fileEntry.getFileVersion(), null, null, false, false);
	}

	private String _getPreviewURL(String fileEntryFriendlyURL, Group group)
		throws Exception {

		return _dlURLHelper.getPreviewURL(
			fileEntryFriendlyURL, group.getFriendlyURL());
	}

	private Map<Locale, String> _getRandomLocalizedMap() {
		return HashMapBuilder.put(
			LocaleUtil.BRAZIL, RandomTestUtil.randomString()
		).put(
			LocaleUtil.getDefault(), RandomTestUtil.randomString()
		).build();
	}

	private long _getSiteMemberRoleId() throws Exception {
		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.SITE_MEMBER);

		return role.getRoleId();
	}

	private byte[] _getWorkflowDefinitionBytes(String description, String name)
		throws Exception {

		String content = new String(
			FileUtil.getBytes(
				getClass(), "dependencies/workflow-definition.json"));

		content = StringUtil.replace(
			content,
			new String[] {
				"[$WORKFLOW_DEFINITION_DESCRIPTION$]",
				"[$WORKFLOW_DEFINITION_NAME$]"
			},
			new String[] {description, name});

		return content.getBytes();
	}

	private void _importLanguageOverrides(File larFile, String userIdStrategy)
		throws Exception {

		new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeLanguageOverrides(
		).withLARFile(
			larFile
		).withUserIdStrategy(
			userIdStrategy
		).executeImport();
	}

	private ExportImportConfiguration _importNotificationTemplates(
			File larFile, String userIdStrategy)
		throws Exception {

		return new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeNotificationTemplates(
		).withLARFile(
			larFile
		).withUserIdStrategy(
			userIdStrategy
		).executeImport();
	}

	private ExportImportConfiguration _importObjectDefinitions(File larFile)
		throws Exception {

		return new ExportImportExecutor(
		).withGroupId(
			_getCompanyGroupId()
		).withIncludeObjectDefinitions(
		).withLARFile(
			larFile
		).executeImport();
	}

	private SafeCloseable _register(
			TestExportImportVulcanBatchEngineTaskItemDelegate
				testExportImportVulcanBatchEngineTaskItemDelegate)
		throws Exception {

		String portletId =
			testExportImportVulcanBatchEngineTaskItemDelegate._portletId;

		SafeCloseable safeCloseable1 = SafeCloseable.EMPTY;

		if (ArrayUtil.isEmpty(
				_bundleContext.getServiceReferences(
					Portlet.class.getName(),
					StringBundler.concat(
						"(jakarta.portlet.name=", portletId, ")")))) {

			safeCloseable1 = _registerServiceWithSafeCloseable(
				Portlet.class,
				new GenericPortlet() {
				},
				MapUtil.singletonDictionary("jakarta.portlet.name", portletId));
		}

		SafeCloseable safeCloseable2 = _registerServiceWithSafeCloseable(
			VulcanBatchEngineTaskItemDelegate.class,
			testExportImportVulcanBatchEngineTaskItemDelegate,
			HashMapDictionaryBuilder.put(
				"batch.engine.task.item.delegate", "true"
			).put(
				"batch.engine.task.item.delegate.class.name",
				TestItem.class.getName()
			).put(
				"batch.engine.task.item.delegate.name",
				RandomTestUtil.randomString()
			).put(
				"companyId", String.valueOf(TestPropsValues.getCompanyId())
			).put(
				"export.import.vulcan.batch.engine.task.item.delegate", "true"
			).build());

		SafeCloseable finalSafeCloseable = safeCloseable1;

		return () -> {
			try {
				safeCloseable2.close();
			}
			finally {
				finalSafeCloseable.close();
			}
		};
	}

	private <S> SafeCloseable _registerServiceWithSafeCloseable(
		Class<S> clazz, S service, Dictionary<String, ?> properties) {

		ServiceRegistration<S> serviceRegistration =
			_bundleContext.registerService(clazz, service, properties);

		return serviceRegistration::unregister;
	}

	private String _sanitize(
			String content, Group group, ObjectDefinition objectDefinition)
		throws Exception {

		return SanitizerUtil.sanitize(
			objectDefinition.getCompanyId(), group.getGroupId(),
			TestPropsValues.getUserId(), objectDefinition.getClassName(), 0L,
			ContentTypes.TEXT_HTML, content);
	}

	private void _testExportImportCompanyObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry deleteFileEntry,
			BiFunction<FileEntry, Group, ObjectValuePair<String, Long>>
				expectedReportEntryGroupIdExternalReferenceCodeBiFunction,
			boolean expectedRecalculateURL, boolean exportFileEntries,
			FileEntry fileEntry, boolean importFileEntries,
			ObjectDefinition objectDefinition, Group sourceGroup)
		throws Exception {

		_testExportImportObjectEntriesWithRichTextAndURLs(
			deleteFileEntry,
			expectedReportEntryGroupIdExternalReferenceCodeBiFunction,
			expectedRecalculateURL, exportFileEntries, fileEntry,
			importFileEntries, objectDefinition, sourceGroup, sourceGroup);
	}

	private void _testExportImportDepotObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry deleteFileEntry,
			BiFunction<FileEntry, Group, ObjectValuePair<String, Long>>
				expectedReportEntryGroupIdExternalReferenceCodeBiFunction,
			boolean expectedRecalculateURL, boolean exportFileEntries,
			FileEntry fileEntry, boolean importFileEntries,
			ObjectDefinition objectDefinition, Group sourceGroup)
		throws Exception {

		DepotEntry targetDepotEntry = _addDepotEntry();

		_testExportImportObjectEntriesWithRichTextAndURLs(
			deleteFileEntry,
			expectedReportEntryGroupIdExternalReferenceCodeBiFunction,
			expectedRecalculateURL, exportFileEntries, fileEntry,
			importFileEntries, objectDefinition, sourceGroup,
			targetDepotEntry.getGroup());
	}

	private void _testExportImportListTypeDefinitionsWithPriority()
		throws Exception {

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					true, "LPD-106273")) {

			ListTypeDefinition listTypeDefinition = _addListTypeDefinition();

			ListTypeEntry[] listTypeEntries = _addListTypeEntries(
				3, listTypeDefinition);

			listTypeEntries[0] = _listTypeEntryLocalService.updateListTypeEntry(
				listTypeEntries[0].getExternalReferenceCode(),
				listTypeEntries[0].getListTypeEntryId(),
				listTypeEntries[0].getNameMap(), 5000);

			Group group = _stagingGroupHelper.fetchCompanyGroup(
				TestPropsValues.getCompanyId());

			File larFile = new ExportImportExecutor(
			).withGroupId(
				group.getGroupId()
			).withIncludeListTypeDefinitions(
			).executeExport();

			_listTypeDefinitionLocalService.deleteListTypeDefinition(
				listTypeDefinition);

			new ExportImportExecutor(
			).withGroupId(
				group.getGroupId()
			).withIncludeListTypeDefinitions(
			).withLARFile(
				larFile
			).executeImport();

			_assertListTypeDefinition(
				listTypeDefinition, listTypeEntries.length, listTypeEntries);
		}
	}

	private void _testExportImportObjectEntriesToSameGroup(
			Group group, String scope)
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition(scope);

		byte[] bytes = DLTestUtil.randomTextFileBytes();

		ObjectEntry[] objectEntries = _addObjectEntries(
			bytes, 3, _getObjectEntryGroupId(group.getGroupId(), scope),
			objectDefinition);

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_deleteObjectEntries(objectEntries);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile
		).withObjectEntries(
			objectDefinition
		).executeImport();

		_assertObjectEntries(
			bytes, false, objectDefinition.getObjectDefinitionId(),
			objectEntries);
	}

	private void _testExportImportObjectEntriesWithComments(
			Group group, String scope)
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition(scope);

		objectDefinition.setEnableComments(true);

		objectDefinition = _objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		String objectEntryCommentExternalReferenceCode =
			RandomTestUtil.randomString();

		ObjectEntryComment objectEntryComment1 = new ObjectEntryComment(
			objectEntryCommentExternalReferenceCode, null,
			RandomTestUtil.randomString());

		ObjectEntryComment objectEntryComment2 = new ObjectEntryComment(
			RandomTestUtil.randomString(),
			objectEntryCommentExternalReferenceCode,
			RandomTestUtil.randomString());

		ObjectEntryComment objectEntryComment3 = new ObjectEntryComment(
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString());

		ObjectEntryComment[] objectEntryComments = {
			objectEntryComment1, objectEntryComment2, objectEntryComment3
		};

		String objectEntryExternalReferenceCode = RandomTestUtil.randomString();

		ObjectEntry objectEntry = _addObjectEntry(
			_getObjectEntryGroupId(
				group.getGroupId(), objectDefinition.getScope()),
			objectDefinition, objectEntryComments,
			(Map)HashMapBuilder.<String, Serializable>put(
				"externalReferenceCode", objectEntryExternalReferenceCode
			).build());

		File larFile1 = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_objectEntryLocalService.deleteObjectEntry(
			objectEntry.getObjectEntryId());

		objectEntry = _addObjectEntry(
			_getObjectEntryGroupId(
				group.getGroupId(), objectDefinition.getScope()),
			objectDefinition, new ObjectEntryComment[] {objectEntryComment3},
			(Map)HashMapBuilder.<String, Serializable>put(
				"externalReferenceCode", objectEntryExternalReferenceCode
			).build());

		File larFile2 = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_objectEntryLocalService.deleteObjectEntry(
			objectEntry.getObjectEntryId());

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile1
		).withObjectEntries(
			objectDefinition
		).executeImport();

		_assertComments(objectDefinition, objectEntry, objectEntryComments);

		new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile2
		).withObjectEntries(
			objectDefinition
		).executeImport();

		_assertComments(objectDefinition, objectEntry, objectEntryComments[2]);
	}

	private void _testExportImportObjectEntriesWithErrorReport(
			Group group, String scope)
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition(scope);

		ObjectEntry objectEntry = _addObjectEntry(
			DLTestUtil.randomTextFileBytes(),
			_getObjectEntryGroupId(group.getGroupId(), scope), objectDefinition,
			StringUtil.randomString());

		String originalExternalReferenceCode =
			objectEntry.getExternalReferenceCode();

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition
		).executeExport();

		objectEntry.setExternalReferenceCode(StringUtil.randomString());

		objectEntry = _objectEntryLocalService.updateObjectEntry(objectEntry);

		ExportImportConfiguration exportImportConfiguration =
			new ExportImportExecutor(
			).withExpectError(
			).withGroupId(
				group.getGroupId()
			).withLARFile(
				larFile
			).withObjectEntries(
				objectDefinition
			).executeImport();

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		ExportImportReportEntry exportImportReportEntry =
			exportImportReportEntries.get(0);

		_assertExportImportReportEntry(
			_portal.getClassNameId(objectDefinition.getClassName()),
			objectEntry.getPrimaryKey(), originalExternalReferenceCode,
			objectEntry.getGroupId(),
			"model.resource." + objectDefinition.getResourceName(),
			ExportImportReportEntryConstants.STATUS_UNRESOLVED,
			ExportImportReportEntryConstants.TYPE_ERROR,
			exportImportReportEntry);

		Assert.assertEquals(
			exportImportReportEntries.toString(), 1,
			exportImportReportEntries.size());
	}

	private void
			_testExportImportObjectEntriesWithIndividualDeletionsAndMissingPortlet(
				Group group, String scope)
		throws Exception {

		List<ObjectField> objectFields = Collections.singletonList(
			ObjectFieldUtil.createObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT,
				ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
				RandomTestUtil.randomString(), "textField", false));

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				ObjectDefinitionTestUtil.getRandomName(), objectFields, scope);

		ObjectEntry[] objectEntries = new ObjectEntry[2];

		for (int i = 0; i < 2; i++) {
			objectEntries[i] = _addObjectEntry(
				_getObjectEntryGroupId(group.getGroupId(), scope),
				objectDefinition,
				(Map)HashMapBuilder.<String, Serializable>put(
					"textField", RandomTestUtil.randomString()
				).build());
		}

		File larFile1 = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withIncludeObjectDefinitions(
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_objectEntryLocalService.deleteObjectEntry(objectEntries[0]);

		File larFile2 = new ExportImportExecutor(
		).withDeletions(
		).withGroupId(
			group.getGroupId()
		).withIncludeObjectDefinitions(
		).withObjectEntries(
			objectDefinition
		).executeExport();

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		ObjectDefinition targetObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				ObjectDefinitionTestUtil.getRandomName(), objectFields, scope);

		targetObjectDefinition.setExternalReferenceCode(
			objectDefinition.getExternalReferenceCode());

		targetObjectDefinition =
			_objectDefinitionLocalService.updateObjectDefinition(
				targetObjectDefinition);

		_objectDefinitionLocalService.deployObjectDefinition(
			targetObjectDefinition);

		new ExportImportExecutor(
		).withExpectError(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile1
		).withObjectEntries(
			objectDefinition
		).executeImport();

		Assert.assertEquals(
			2,
			_objectEntryLocalService.getObjectEntriesCount(
				targetObjectDefinition.getObjectDefinitionId()));

		new ExportImportExecutor(
		).withDeletions(
		).withExpectError(
		).withGroupId(
			group.getGroupId()
		).withLARFile(
			larFile2
		).withObjectEntries(
			objectDefinition
		).executeImport();

		Assert.assertEquals(
			1,
			_objectEntryLocalService.getObjectEntriesCount(
				targetObjectDefinition.getObjectDefinitionId()));

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(
				objectEntries[0].getExternalReferenceCode(),
				objectEntries[0].getGroupId(),
				objectDefinition.getObjectDefinitionId()));
	}

	private void _testExportImportObjectEntriesWithRelatedObjectEntries(
			boolean childFirst, Group group, String scope, String type)
		throws Exception {

		ObjectDefinition objectDefinition1 = _addObjectDefinition(scope);

		byte[] bytes = DLTestUtil.randomTextFileBytes();

		ObjectEntry[] objectEntries1 = _addObjectEntries(
			bytes, 3, _getObjectEntryGroupId(group.getGroupId(), scope),
			objectDefinition1);

		ObjectDefinition objectDefinition2 = _addObjectDefinition(scope);

		ObjectEntry[] objectEntries2 = _addObjectEntries(
			bytes, 3, _getObjectEntryGroupId(group.getGroupId(), scope),
			objectDefinition2);

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, objectDefinition1,
				objectDefinition2,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
				StringUtil.randomId(), type);

		for (int i = 0; i < objectEntries1.length; i++) {
			ObjectRelationshipTestUtil.relateObjectEntries(
				objectEntries1[i].getPrimaryKey(),
				objectEntries2[i].getPrimaryKey(), objectRelationship,
				TestPropsValues.getUserId());
		}

		File larFile = new ExportImportExecutor(
		).withGroupId(
			group.getGroupId()
		).withObjectEntries(
			objectDefinition1
		).withObjectEntries(
			objectDefinition2
		).executeExport();

		JSONArray exportedObjectEntriesJSONArray =
			_getExportedObjectEntriesJSONArray(
				objectDefinition2.getExternalReferenceCode(), larFile,
				group.getGroupId());

		if (Objects.equals(
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY, type)) {

			JSONAssert.assertEquals(
				JSONUtil.toJSONArray(
					objectEntries1,
					objectEntry -> JSONUtil.put(
						_toSimplifiedObjectEntryJSONObject(
							group, objectEntry, scope))
				).toString(),
				JSONUtil.toJSONArray(
					JSONUtil.toList(
						exportedObjectEntriesJSONArray,
						objectEntry -> objectEntry),
					exportedObjectEntry -> exportedObjectEntry.getJSONArray(
						objectRelationship.getName())
				).toString(),
				JSONCompareMode.NON_EXTENSIBLE);

			exportedObjectEntriesJSONArray = _getExportedObjectEntriesJSONArray(
				objectDefinition1.getExternalReferenceCode(), larFile,
				group.getGroupId());

			JSONAssert.assertEquals(
				JSONUtil.toJSONArray(
					objectEntries2,
					objectEntry -> JSONUtil.put(
						_toSimplifiedObjectEntryJSONObject(
							group, objectEntry, scope))
				).toString(),
				JSONUtil.toJSONArray(
					JSONUtil.toList(
						exportedObjectEntriesJSONArray,
						objectEntry -> objectEntry),
					exportedObjectEntry -> exportedObjectEntry.getJSONArray(
						objectRelationship.getName())
				).toString(),
				JSONCompareMode.NON_EXTENSIBLE);
		}
		else {
			JSONAssert.assertEquals(
				JSONUtil.toJSONArray(
					objectEntries1,
					objectEntry -> _toSimplifiedObjectEntryJSONObject(
						group, objectEntry, scope)
				).toString(),
				JSONUtil.toJSONArray(
					JSONUtil.toList(
						exportedObjectEntriesJSONArray,
						objectEntry -> objectEntry),
					exportedObjectEntry -> exportedObjectEntry.getJSONObject(
						objectRelationship.getName())
				).toString(),
				JSONCompareMode.NON_EXTENSIBLE);
		}

		_deleteObjectEntries(objectEntries1);
		_deleteObjectEntries(objectEntries2);

		if (childFirst) {
			new ExportImportExecutor(
			).withGroupId(
				group.getGroupId()
			).withLARFile(
				larFile
			).withObjectEntries(
				objectDefinition2
			).executeImport();

			_assertObjectEntries(
				bytes, true, objectDefinition1.getObjectDefinitionId(),
				objectEntries1);
			_assertObjectEntries(
				bytes, false, objectDefinition2.getObjectDefinitionId(),
				objectEntries2);

			new ExportImportExecutor(
			).withGroupId(
				group.getGroupId()
			).withLARFile(
				larFile
			).withObjectEntries(
				objectDefinition1
			).executeImport();

			_assertObjectEntries(
				bytes, false, objectDefinition1.getObjectDefinitionId(),
				objectEntries1);
		}
		else {
			new ExportImportExecutor(
			).withGroupId(
				group.getGroupId()
			).withLARFile(
				larFile
			).withObjectEntries(
				objectDefinition1
			).executeImport();

			_assertObjectEntries(
				bytes, false, objectDefinition1.getObjectDefinitionId(),
				objectEntries1);

			if (Objects.equals(
					ObjectRelationshipConstants.TYPE_MANY_TO_MANY, type)) {

				_assertObjectEntries(
					bytes, true, objectDefinition2.getObjectDefinitionId(),
					objectEntries2);
			}
			else if (Objects.equals(
						ObjectRelationshipConstants.TYPE_ONE_TO_MANY, type)) {

				for (ObjectEntry objectEntry : objectEntries2) {
					AssertUtils.assertFailure(
						NoSuchObjectEntryException.class,
						String.format(
							"No ObjectEntry exists with the key {" +
								"externalReferenceCode=%s, groupId=%s, " +
									"companyId=%s, objectDefinitionId=%s}",
							objectEntry.getExternalReferenceCode(),
							objectEntry.getGroupId(),
							objectEntry.getCompanyId(),
							objectDefinition2.getObjectDefinitionId()),
						() -> _objectEntryLocalService.getObjectEntry(
							objectEntry.getExternalReferenceCode(),
							objectEntry.getGroupId(),
							objectDefinition2.getObjectDefinitionId()));
				}
			}

			new ExportImportExecutor(
			).withGroupId(
				group.getGroupId()
			).withLARFile(
				larFile
			).withObjectEntries(
				objectDefinition2
			).executeImport();

			_assertObjectEntries(
				bytes, false, objectDefinition2.getObjectDefinitionId(),
				objectEntries2);
		}
	}

	private void _testExportImportObjectEntriesWithRelatedObjectEntries(
			Group group, String scope, String type)
		throws Exception {

		_testExportImportObjectEntriesWithRelatedObjectEntries(
			false, group, scope, type);
		_testExportImportObjectEntriesWithRelatedObjectEntries(
			true, group, scope, type);
	}

	private void _testExportImportObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry deleteFileEntry,
			BiFunction<FileEntry, Group, ObjectValuePair<String, Long>>
				expectedReportEntryGroupIdExternalReferenceCodeBiFunction,
			boolean expectedRecalculateURL, boolean exportFileEntries,
			FileEntry fileEntry, boolean importFileEntries,
			ObjectDefinition objectDefinition, Group sourceGroup,
			Group targetGroup)
		throws Exception {

		String imgTag = _getImgTag(_getPreviewURL(fileEntry));

		ObjectEntry objectEntry = _addObjectEntry(
			_getObjectEntryGroupId(
				sourceGroup.getGroupId(), objectDefinition.getScope()),
			objectDefinition,
			(Map)HashMapBuilder.put(
				_OBJECT_FIELD_NAME_RICH_TEXT,
				_sanitize(imgTag, sourceGroup, objectDefinition)
			).build());

		// Keep it before removing the file entry

		String fileEntryFriendlyURL = _getFriendlyURL(fileEntry);

		if (deleteFileEntry == DeleteFileEntry.BEFORE_EXPORT) {
			_dlAppLocalService.deleteFileEntry(fileEntry.getFileEntryId());
		}

		File larFile = new ExportImportExecutor(
		).withGroupId(
			sourceGroup.getGroupId()
		).withIncludeDocumentLibrary(
			exportFileEntries
		).withObjectEntries(
			objectDefinition
		).executeExport();

		if (deleteFileEntry == DeleteFileEntry.BEFORE_IMPORT) {
			_dlAppLocalService.deleteFileEntry(fileEntry.getFileEntryId());
		}

		_objectEntryLocalService.deleteObjectEntry(
			objectEntry.getObjectEntryId());

		ExportImportConfiguration exportImportConfiguration =
			new ExportImportExecutor(
			).withGroupId(
				targetGroup.getGroupId()
			).withIncludeDocumentLibrary(
				importFileEntries
			).withLARFile(
				larFile
			).withObjectEntries(
				objectDefinition
			).executeImport();

		List<ObjectEntry> objectEntriesList =
			_objectEntryLocalService.getObjectEntries(
				_getObjectEntryGroupId(
					targetGroup.getGroupId(), objectDefinition.getScope()),
				objectDefinition.getObjectDefinitionId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS);

		ObjectEntry importedObjectEntry = objectEntriesList.get(0);

		String importedRichTextValue = MapUtil.getString(
			importedObjectEntry.getValues(), _OBJECT_FIELD_NAME_RICH_TEXT);

		Assert.assertEquals(
			objectEntriesList.toString(), 1, objectEntriesList.size());

		String expectedImgTag = null;

		if (expectedRecalculateURL) {
			expectedImgTag = _getImgTag(
				_getPreviewURL(fileEntryFriendlyURL, targetGroup));
		}
		else {
			expectedImgTag = imgTag;
		}

		Assert.assertTrue(
			importedRichTextValue.contains(
				_sanitize(expectedImgTag, targetGroup, objectDefinition)));

		List<ExportImportReportEntry> exportImportReportEntries =
			_exportImportReportEntryLocalService.getExportImportReportEntries(
				TestPropsValues.getCompanyId(),
				exportImportConfiguration.getExportImportConfigurationId());

		if (expectedReportEntryGroupIdExternalReferenceCodeBiFunction == null) {
			Assert.assertTrue(exportImportReportEntries.isEmpty());
		}
		else {
			Assert.assertEquals(
				exportImportReportEntries.toString(), 1,
				exportImportReportEntries.size());

			long classNameId = _classNameLocalService.getClassNameId(
				FileEntry.class);

			ObjectValuePair<String, Long> objectValuePair =
				expectedReportEntryGroupIdExternalReferenceCodeBiFunction.apply(
					fileEntry, targetGroup);

			_assertExportImportReportEntry(
				classNameId, 0L, objectValuePair.getKey(),
				objectValuePair.getValue(), FileEntry.class.getName(),
				ExportImportReportEntryConstants.STATUS_UNRESOLVED,
				ExportImportReportEntryConstants.TYPE_EMPTY,
				exportImportReportEntries.get(0));
		}

		_deleteObjectEntries(importedObjectEntry);
	}

	private void _testExportImportSiteObjectEntriesWithRichTextAndURLs(
			DeleteFileEntry deleteFileEntry,
			BiFunction<FileEntry, Group, ObjectValuePair<String, Long>>
				expectedReportEntryGroupIdExternalReferenceCodeBiFunction,
			boolean expectedRecalculateURL, boolean exportFileEntries,
			FileEntry fileEntry, boolean importFileEntries,
			ObjectDefinition objectDefinition, Group sourceGroup)
		throws Exception {

		_testExportImportObjectEntriesWithRichTextAndURLs(
			deleteFileEntry,
			expectedReportEntryGroupIdExternalReferenceCodeBiFunction,
			expectedRecalculateURL, exportFileEntries, fileEntry,
			importFileEntries, objectDefinition, sourceGroup,
			GroupTestUtil.addGroup());
	}

	private void _testGetExportModelCount(
			long groupId, ObjectDefinition objectDefinition)
		throws Exception {

		PortletDataHandler portletDataHandler =
			_portletDataHandlerProvider.provide(
				objectDefinition.getPortletId());

		Assert.assertEquals(
			0,
			portletDataHandler.getExportModelCount(
				_getManifestSummary(
					PortletDataContextFactoryUtil.
						createExportPortletDataContext(
							objectDefinition.getCompanyId(), groupId,
							new HashMap<>(), null, null, null),
					portletDataHandler)));

		ObjectEntry[] siteScopedObjectEntries = _addObjectEntries(
			DLTestUtil.randomTextFileBytes(), 3, groupId, objectDefinition);

		Assert.assertEquals(
			siteScopedObjectEntries.length,
			portletDataHandler.getExportModelCount(
				_getManifestSummary(
					PortletDataContextFactoryUtil.
						createExportPortletDataContext(
							objectDefinition.getCompanyId(), groupId,
							new HashMap<>(), null, null, null),
					portletDataHandler)));

		Assert.assertEquals(
			0,
			portletDataHandler.getExportModelCount(
				_getManifestSummary(
					PortletDataContextFactoryUtil.
						createExportPortletDataContext(
							objectDefinition.getCompanyId(), groupId,
							new HashMap<>(),
							new Date(System.currentTimeMillis() - 10000),
							new Date(System.currentTimeMillis() - 5000), null),
					portletDataHandler)));
	}

	private void _testIsConfigurationEnabled(boolean stagingSupported)
		throws Exception {

		String portletId = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable = _register(
				new TestExportImportVulcanBatchEngineTaskItemDelegateBuilder(
				).withPortletId(
					portletId
				).withStagingSupported(
					stagingSupported
				).build())) {

			Thread.sleep(1000);

			PortletDataHandler portletDataHandler =
				_portletDataHandlerProvider.provide(
					TestPropsValues.getCompanyId(), portletId);

			Assert.assertEquals(
				stagingSupported, portletDataHandler.isConfigurationEnabled());
		}
	}

	private void _testIsStaged(boolean stagingSupported) throws Exception {
		String portletId = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable = _register(
				new TestExportImportVulcanBatchEngineTaskItemDelegateBuilder(
				).withPortletId(
					portletId
				).withStagingSupported(
					stagingSupported
				).build())) {

			PortletDataHandler portletDataHandler =
				_portletDataHandlerProvider.provide(
					TestPropsValues.getCompanyId(), portletId);

			Assert.assertEquals(
				stagingSupported, portletDataHandler.isStaged());
		}
	}

	/**
	 * @see com.liferay.object.rest.internal.dto.v1_0.converter.ObjectEntryDTOConverter#_toSimplifiedObjectEntry(
	 *      com.liferay.object.rest.dto.v1_0.ObjectEntry, ObjectDefinition,
	 *      ObjectEntryVersion, ObjectEntry)
	 */
	private JSONObject _toSimplifiedObjectEntryJSONObject(
		Group group, ObjectEntry objectEntry, String scope) {

		return JSONUtil.put(
			"externalReferenceCode", objectEntry.getExternalReferenceCode()
		).put(
			"scopeId", (Long)_getObjectEntryGroupId(group.getGroupId(), scope)
		).put(
			"scopeKey", _getObjectEntryScopeKey(group, scope)
		);
	}

	private String _toString(
		NotificationRecipientSetting notificationRecipientSetting) {

		return notificationRecipientSetting.getName() + StringPool.EQUAL +
			notificationRecipientSetting.getValue(LocaleUtil.getDefault());
	}

	private Layout _updateModifiedDate(Layout layout, Date modifiedDate) {
		layout.setModifiedDate(modifiedDate);

		return _layoutLocalService.updateLayout(layout);
	}

	private ObjectDefinition _updateModifiedDate(
		ObjectDefinition objectDefinition) {

		objectDefinition.setModifiedDate(
			new Date(System.currentTimeMillis() - (2 * Time.DAY)));

		return _objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);
	}

	private void _updateWorkflowDefinitionExternalReferenceCode(
			String externalReferenceCode, WorkflowDefinition workflowDefinition)
		throws Exception {

		KaleoDefinition kaleoDefinition =
			_kaleoDefinitionLocalService.getKaleoDefinition(
				workflowDefinition.getWorkflowDefinitionId());

		kaleoDefinition.setExternalReferenceCode(externalReferenceCode);

		_kaleoDefinitionLocalService.updateKaleoDefinition(kaleoDefinition);
	}

	private static final String _FILE_NAME_PREFIX_NOTIFICATION_TEMPLATES =
		"com.liferay.notification.rest.internal.resource.v1_0." +
			"NotificationTemplateResourceImpl";

	private static final String _FILE_NAME_SUFFIX_DELETIONS = "_deletions";

	private static final String _OBJECT_FIELD_NAME_ATTACHMENT_DOCS_AND_MEDIA =
		"xAttachment1" + RandomTestUtil.randomString();

	private static final String
		_OBJECT_FIELD_NAME_ATTACHMENT_SHOW_FILES_IN_DOCS_AND_MEDIA =
			"xAttachment2" + RandomTestUtil.randomString();

	private static final String _OBJECT_FIELD_NAME_ATTACHMENT_USER_COMPUTER =
		"xAttachment3" + RandomTestUtil.randomString();

	private static final String _OBJECT_FIELD_NAME_EMAIL =
		"xEmail" + RandomTestUtil.randomString();

	private static final String _OBJECT_FIELD_NAME_RICH_TEXT =
		"xRichText" + RandomTestUtil.randomString();

	private static final String _OBJECT_FIELD_NAME_TEXT =
		"xText" + RandomTestUtil.randomString();

	private static BundleContext _bundleContext;
	private static final BiFunction
		<FileEntry, Group, ObjectValuePair<String, Long>>
			_defaultReportEntryBiFunction =
				(fileEntry, targetGroup) -> new ObjectValuePair<>(
					fileEntry.getExternalReferenceCode(),
					fileEntry.getGroupId());

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AccountRoleLocalService _accountRoleLocalService;

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Inject
	private BatchEngineImportTaskLocalService
		_batchEngineImportTaskLocalService;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@Inject
	private CommentManager _commentManager;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DLFileEntryLocalService _dlFileEntryLocalService;

	@Inject
	private DLURLHelper _dlURLHelper;

	@Inject
	private ExportImportConfigurationLocalService
		_exportImportConfigurationLocalService;

	@Inject
	private ExportImportLocalService _exportImportLocalService;

	@Inject
	private ExportImportReportEntryLocalService
		_exportImportReportEntryLocalService;

	@Inject
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private KaleoDefinitionLocalService _kaleoDefinitionLocalService;

	@Inject
	private KaleoDefinitionVersionLocalService
		_kaleoDefinitionVersionLocalService;

	@Inject
	private KaleoNotificationLocalService _kaleoNotificationLocalService;

	@Inject
	private KaleoNotificationRecipientLocalService
		_kaleoNotificationRecipientLocalService;

	@Inject
	private KaleoTaskAssignmentLocalService _kaleoTaskAssignmentLocalService;

	@Inject
	private KaleoTaskLocalService _kaleoTaskLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private ListTypeDefinitionLocalService _listTypeDefinitionLocalService;

	@Inject
	private ListTypeEntryLocalService _listTypeEntryLocalService;

	@Inject
	private NotificationTemplateAttachmentLocalService
		_notificationTemplateAttachmentLocalService;

	@Inject
	private NotificationTemplateLocalService _notificationTemplateLocalService;

	@DeleteAfterTestRun
	private List<NotificationTemplate> _notificationTemplates =
		new ArrayList<>();

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectDefinitionSettingLocalService
		_objectDefinitionSettingLocalService;

	private final List<ObjectDefinition> _objectDefinitions = new ArrayList<>();

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectFieldLocalService _objectFieldLocalService;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	@Inject
	private PLOEntryLocalService _ploEntryLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private PortletDataHandlerProvider _portletDataHandlerProvider;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SAXReader _saxReader;

	@Inject
	private StagingGroupHelper _stagingGroupHelper;

	@Inject
	private StagingLocalService _stagingLocalService;

	@Inject
	private SystemEventLocalService _systemEventLocalService;

	@Inject
	private UserGroupLocalService _userGroupLocalService;

	@Inject
	private UserLocalService _userLocalService;

	@DeleteAfterTestRun
	private List<User> _users = new ArrayList<>();

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

	@Inject
	private WorkflowDefinitionManager _workflowDefinitionManager;

	private final List<WorkflowDefinition> _workflowDefinitions =
		new ArrayList<>();

	private static class TestExportImportVulcanBatchEngineTaskItemDelegate
		implements EntityModelResource,
				   ExportImportVulcanBatchEngineTaskItemDelegate<TestItem>,
				   VulcanBatchEngineTaskItemDelegate<TestItem> {

		public TestExportImportVulcanBatchEngineTaskItemDelegate(
			Function<Filter, Page<TestItem>> function, String portletId,
			Integer rank, boolean stagingSupported) {

			_function = function;
			_portletId = portletId;
			_rank = rank;
			_stagingSupported = stagingSupported;
		}

		@Override
		public void create(
			Collection<TestItem> items, Map<String, Serializable> parameters) {
		}

		@Override
		public void delete(
			Collection<TestItem> items, Map<String, Serializable> parameters) {
		}

		@Override
		public EntityModel getEntityModel(
			Map<String, List<String>> multivaluedMap) {

			return _getEntityModel();
		}

		@Override
		public EntityModel getEntityModel(MultivaluedMap<?, ?> multivaluedMap)
			throws Exception {

			return _getEntityModel();
		}

		@Override
		public ExportImportDescriptor getExportImportDescriptor() {
			return new ExportImportDescriptor() {

				@Override
				public String getKey() {
					return _resourceClassName;
				}

				@Override
				public String getLabelLanguageKey() {
					return _modelClassName;
				}

				@Override
				public Class getModelClass() {
					return null;
				}

				@Override
				public String getModelClassName() {
					return _modelClassName;
				}

				@Override
				public String getPortletId() {
					return _portletId;
				}

				@Override
				public int getRank() {
					if (_rank != null) {
						return _rank;
					}

					return ExportImportDescriptor.super.getRank();
				}

				@Override
				public Scope getScope() {
					return Scope.COMPANY;
				}

				@Override
				public boolean isStagingSupported() {
					return _stagingSupported;
				}

			};
		}

		@Override
		public Page<TestItem> read(
			Filter filter, Pagination pagination, Sort[] sorts,
			Map<String, Serializable> parameters, String search) {

			return _function.apply(filter);
		}

		@Override
		public void setContextBatchUnsafeBiConsumer(
			UnsafeBiConsumer
				<Collection<TestItem>,
				 UnsafeFunction<TestItem, TestItem, Exception>, Exception>
					contextBatchUnsafeBiConsumer) {
		}

		@Override
		public void setContextCompany(Company contextCompany) {
		}

		@Override
		public void setContextUriInfo(UriInfo uriInfo) {
		}

		@Override
		public void setContextUser(User contextUser) {
		}

		@Override
		public void setGroupLocalService(GroupLocalService groupLocalService) {
		}

		@Override
		public void setLanguageId(String languageId) {
		}

		@Override
		public void setResourceActionLocalService(
			ResourceActionLocalService resourceActionLocalService) {
		}

		@Override
		public void setResourcePermissionLocalService(
			ResourcePermissionLocalService resourcePermissionLocalService) {
		}

		@Override
		public void setRoleLocalService(RoleLocalService roleLocalService) {
		}

		@Override
		public void update(
			Collection<TestItem> testItems,
			Map<String, Serializable> parameters) {
		}

		private EntityModel _getEntityModel() {
			return new EntityModel() {

				@Override
				public Map<String, EntityField> getEntityFieldsMap() {
					return HashMapBuilder.<String, EntityField>put(
						"dateModified",
						new DateTimeEntityField(
							"dateModified", locale -> "dateModified",
							locale -> "dateModified")
					).build();
				}

				@Override
				public String getName() {
					return "TestEntityModel";
				}

			};
		}

		private final Function<Filter, Page<TestItem>> _function;
		private final String _modelClassName = RandomTestUtil.randomString();
		private final String _portletId;
		private final Integer _rank;
		private final String _resourceClassName = RandomTestUtil.randomString();
		private final boolean _stagingSupported;

	}

	private static class
		TestExportImportVulcanBatchEngineTaskItemDelegateBuilder {

		public TestExportImportVulcanBatchEngineTaskItemDelegate build() {
			if (_portletId == null) {
				throw new IllegalArgumentException("Portlet ID is null");
			}

			return new TestExportImportVulcanBatchEngineTaskItemDelegate(
				_function, _portletId, _rank, _stagingSupported);
		}

		public TestExportImportVulcanBatchEngineTaskItemDelegateBuilder
			withFunction(Function<Filter, Page<TestItem>> function) {

			_function = function;

			return this;
		}

		public TestExportImportVulcanBatchEngineTaskItemDelegateBuilder
			withPortletId(String portletId) {

			_portletId = portletId;

			return this;
		}

		public TestExportImportVulcanBatchEngineTaskItemDelegateBuilder
			withRank(int rank) {

			_rank = rank;

			return this;
		}

		public TestExportImportVulcanBatchEngineTaskItemDelegateBuilder
			withStagingSupported(boolean stagingSupported) {

			_stagingSupported = stagingSupported;

			return this;
		}

		private Function<Filter, Page<TestItem>> _function;
		private String _portletId;
		private Integer _rank;
		private boolean _stagingSupported;

	}

	private enum DeleteFileEntry {

		BEFORE_EXPORT, BEFORE_IMPORT

	}

	private class ExportImportExecutor {

		public File executeExport() throws Exception {
			return _exportImportLocalService.exportLayoutsAsFile(
				_exportImportConfigurationLocalService.
					addDraftExportImportConfiguration(
						TestPropsValues.getUserId(),
						ExportImportConfigurationConstants.TYPE_EXPORT_LAYOUT,
						ExportImportConfigurationSettingsMapFactoryUtil.
							buildExportLayoutSettingsMap(
								TestPropsValues.getUser(), _groupId,
								_privateLayouts,
								ArrayUtil.toLongArray(_layoutIds),
								_getParameterMap())));
		}

		public ExportImportConfiguration executeImport() throws Exception {
			try (LogCapture logCapture = _getLogCapture(_expectError)) {
				ExportImportConfiguration exportImportConfiguration =
					_addDraftExportImportConfiguration();

				if (_deletions) {
					_exportImportLocalService.importLayoutsDataDeletions(
						exportImportConfiguration, _larFile);
				}

				_exportImportLocalService.importLayouts(
					exportImportConfiguration, _larFile);

				return exportImportConfiguration;
			}
		}

		public long executeImportInBackground() throws Exception {
			return _exportImportLocalService.importLayoutsInBackground(
				TestPropsValues.getUserId(),
				_addDraftExportImportConfiguration(), _larFile);
		}

		public ExportImportExecutor withDateRange(
			Date startDate, Date endDate) {

			_startDate = startDate;
			_endDate = endDate;

			return this;
		}

		public ExportImportExecutor withDeletions() {
			_deletions = true;

			return this;
		}

		public ExportImportExecutor withExpectError() {
			_expectError = true;

			return this;
		}

		public ExportImportExecutor withGroupId(long groupId) {
			_groupId = groupId;

			return this;
		}

		public ExportImportExecutor withIncludeDocumentLibrary(
			boolean includeDocumentLibrary) {

			_includeDocumentLibrary = includeDocumentLibrary;

			return this;
		}

		public ExportImportExecutor withIncludeLanguageOverrides() {
			_includeLanguageOverrides = true;

			return this;
		}

		public ExportImportExecutor withIncludeLayoutSetLayouts() {
			_includeLayoutSetLayouts = true;

			return this;
		}

		public ExportImportExecutor withIncludeListTypeDefinitions() {
			_includeListTypeDefinitions = true;

			return this;
		}

		public ExportImportExecutor withIncludeNotificationTemplates() {
			_includeNotificationTemplates = true;

			return this;
		}

		public ExportImportExecutor withIncludeObjectDefinitions() {
			_includeObjectDefinitions = true;

			return this;
		}

		public ExportImportExecutor withIncludeTaxonomies() {
			_includeTaxonomies = true;

			return this;
		}

		public ExportImportExecutor withIncludeWorkflowDefinitions() {
			_includeWorkflowDefinitions = true;

			return this;
		}

		public ExportImportExecutor withLARFile(File larFile) {
			_larFile = larFile;

			return this;
		}

		public ExportImportExecutor withLastHours(int lastHours) {
			_lastHours = lastHours;

			return this;
		}

		public ExportImportExecutor withLayoutId(long layoutId) {
			_layoutIds.add(layoutId);

			return this;
		}

		public ExportImportExecutor withObjectEntries(
			ObjectDefinition objectDefinition) {

			_objectDefinitions.add(objectDefinition);

			return this;
		}

		public ExportImportExecutor withPermissions() {
			_permissions = true;

			return this;
		}

		public ExportImportExecutor withPrivateLayouts() {
			_privateLayouts = true;

			return this;
		}

		public ExportImportExecutor withUserIdStrategy(String userIdStrategy) {
			_userIdStrategy = userIdStrategy;

			return this;
		}

		private ExportImportConfiguration _addDraftExportImportConfiguration()
			throws Exception {

			return _exportImportConfigurationLocalService.
				addDraftExportImportConfiguration(
					TestPropsValues.getUserId(),
					ExportImportConfigurationConstants.TYPE_IMPORT_LAYOUT,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildImportLayoutSettingsMap(
							TestPropsValues.getUser(), _groupId,
							_privateLayouts, null, _getParameterMap()));
		}

		private Map<String, String[]> _getParameterMap() throws Exception {
			Map<String, String[]> parameterMap = _getExportImportParameterMap(
				_deletions, _includeDocumentLibrary, _includeLanguageOverrides,
				_includeLayoutSetLayouts, _includeListTypeDefinitions,
				_includeNotificationTemplates, _includeObjectDefinitions,
				_includeWorkflowDefinitions, _objectDefinitions);

			if (_includeTaxonomies) {
				parameterMap.put(
					PortletDataHandlerKeys.PORTLET_DATA + "_" +
						AssetCategoriesAdminPortletKeys.ASSET_CATEGORIES_ADMIN,
					new String[] {Boolean.TRUE.toString()});
			}

			if (_permissions) {
				parameterMap.put(
					PortletDataHandlerKeys.PERMISSIONS,
					new String[] {Boolean.TRUE.toString()});
			}

			if (_userIdStrategy != null) {
				parameterMap.put(
					PortletDataHandlerKeys.USER_ID_STRATEGY,
					new String[] {_userIdStrategy});
			}

			if (_lastHours > 0) {
				parameterMap.put(
					ExportImportDateUtil.RANGE,
					new String[] {ExportImportDateUtil.RANGE_LAST});
				parameterMap.put(
					"last", new String[] {String.valueOf(_lastHours)});
			}
			else if (_startDate != null) {
				parameterMap.put(
					ExportImportDateUtil.RANGE,
					new String[] {ExportImportDateUtil.RANGE_DATE_RANGE});

				_putDateParameters(parameterMap, "startDate", _startDate);
				_putDateParameters(parameterMap, "endDate", _endDate);
			}

			return parameterMap;
		}

		private void _putDateParameters(
				Map<String, String[]> parameterMap, String prefix, Date date)
			throws Exception {

			User user = TestPropsValues.getUser();

			Calendar calendar = CalendarFactoryUtil.getCalendar(
				user.getTimeZone(), user.getLocale());

			calendar.setTime(date);

			int hour = calendar.get(Calendar.HOUR_OF_DAY);

			parameterMap.put(
				prefix + "AmPm",
				new String[] {
					String.valueOf((hour < 12) ? Calendar.AM : Calendar.PM)
				});
			parameterMap.put(
				prefix + "Hour", new String[] {String.valueOf(hour % 12)});

			parameterMap.put(
				prefix + "Day",
				new String[] {
					String.valueOf(calendar.get(Calendar.DAY_OF_MONTH))
				});
			parameterMap.put(
				prefix + "Minute",
				new String[] {String.valueOf(calendar.get(Calendar.MINUTE))});
			parameterMap.put(
				prefix + "Month",
				new String[] {String.valueOf(calendar.get(Calendar.MONTH))});
			parameterMap.put(
				prefix + "Year",
				new String[] {String.valueOf(calendar.get(Calendar.YEAR))});
		}

		private boolean _deletions;
		private Date _endDate;
		private boolean _expectError;
		private long _groupId;
		private boolean _includeDocumentLibrary;
		private boolean _includeLanguageOverrides;
		private boolean _includeLayoutSetLayouts;
		private boolean _includeListTypeDefinitions;
		private boolean _includeNotificationTemplates;
		private boolean _includeObjectDefinitions;
		private boolean _includeTaxonomies;
		private boolean _includeWorkflowDefinitions;
		private File _larFile;
		private int _lastHours;
		private final List<Long> _layoutIds = new ArrayList<>();
		private final List<ObjectDefinition> _objectDefinitions =
			new ArrayList<>();
		private boolean _permissions;
		private boolean _privateLayouts;
		private Date _startDate;
		private String _userIdStrategy;

	}

}