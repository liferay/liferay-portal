/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.service.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.test.util.DLTestUtil;
import com.liferay.list.type.entry.util.ListTypeEntryUtil;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.service.ListTypeDefinitionLocalService;
import com.liferay.object.configuration.ObjectConfiguration;
import com.liferay.object.constants.ObjectActionKeys;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.exception.NoSuchObjectEntryException;
import com.liferay.object.exception.ObjectEntryCountException;
import com.liferay.object.field.builder.AttachmentObjectFieldBuilder;
import com.liferay.object.field.builder.PicklistObjectFieldBuilder;
import com.liferay.object.field.setting.builder.ObjectFieldSettingBuilder;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectRelationshipTestUtil;
import com.liferay.object.test.util.TreeTestUtil;
import com.liferay.object.tree.Edge;
import com.liferay.object.tree.Node;
import com.liferay.object.tree.Tree;
import com.liferay.object.tree.constants.TreeConstants;
import com.liferay.petra.function.UnsafeBiFunction;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserNotificationEvent;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.search.BaseModelSearchResult;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.service.UserNotificationEventLocalService;
import com.liferay.portal.kernel.service.permission.ModelPermissionsFactory;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LinkedHashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.Serializable;

import java.time.LocalDate;
import java.time.ZoneId;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.lang3.RandomStringUtils;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Marco Leo
 */
@RunWith(Arquillian.class)
public class ObjectEntryServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_adminUser = TestPropsValues.getUser();
		_group = GroupTestUtil.addGroup();
		_guestUser = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		_objectField = ObjectFieldUtil.createObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT,
			ObjectFieldConstants.DB_TYPE_LONG, true, false, null, "file",
			"file",
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS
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
			false);

		_objectDefinition = ObjectDefinitionTestUtil.publishObjectDefinition(
			ObjectDefinitionTestUtil.getRandomName(),
			Arrays.asList(
				_objectField,
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING, true, false, null,
					"First Name", "firstName", false),
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING, true, false, null,
					"Last Name", "lastName", false),
				new AttachmentObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).localized(
					true
				).name(
					"localizedFile"
				).objectFieldSettings(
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
						).build())
				).build()),
			ObjectDefinitionConstants.SCOPE_SITE, TestPropsValues.getUserId());

		_originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();
		_tree = TreeTestUtil.createObjectDefinitionTree(
			_objectDefinitionLocalService, _objectRelationshipLocalService,
			true,
			LinkedHashMapBuilder.put(
				"A", new String[] {"AA", "AB"}
			).put(
				"AA", new String[] {"AAA", "AAB"}
			).put(
				"AB", new String[0]
			).put(
				"AAA", new String[0]
			).put(
				"AAB", new String[0]
			).build());

		_rootObjectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "C_A");

		_user = UserTestUtil.addUser();
	}

	@After
	public void tearDown() throws Exception {
		_setUser(_adminUser);

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			_objectDefinitionLocalService,
			new String[] {"C_A", "C_AA", "C_AB", "C_AAA", "C_AAB"},
			_objectEntryLocalService, _objectRelationshipLocalService);
	}

	@Test
	public void testAddObjectEntry() throws Exception {

		// Can add object entry with permission

		_setResourcePermissions(
			_objectDefinition.getResourceName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.GUEST,
			new String[] {ObjectActionKeys.ADD_OBJECT_ENTRY});

		_testAddObjectEntry(0, _guestUser);
		_testAddObjectEntry(0, _user);

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.addObjectEntryFolder(
				null, _group.getGroupId(), TestPropsValues.getUserId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				RandomTestUtil.randomString(),
				RandomTestUtil.randomLocaleStringMap(),
				StringUtil.randomString(),
				ServiceContextTestUtil.getServiceContext());

		_setResourcePermissions(
			ObjectEntryFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntryFolder.getObjectEntryFolderId()),
			RoleConstants.USER, new String[] {ActionKeys.ADD_ENTRY});

		_testAddObjectEntry(objectEntryFolder.getObjectEntryFolderId(), _user);

		// Cannot add object entry without permission

		_removeResourcePermission(
			ObjectEntryFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntryFolder.getObjectEntryFolderId()),
			RoleConstants.USER, ActionKeys.ADD_ENTRY);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.ADD_ENTRY,
				" permission for ", ObjectEntryFolder.class.getName(),
				StringPool.SPACE, objectEntryFolder.getObjectEntryFolderId()),
			() -> _testAddObjectEntry(
				objectEntryFolder.getObjectEntryFolderId(), _user));

		_removeResourcePermission(
			_objectDefinition.getResourceName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.GUEST,
			ObjectActionKeys.ADD_OBJECT_ENTRY);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _guestUser.getUserId(), " must have ",
				ObjectActionKeys.ADD_OBJECT_ENTRY, " permission for ",
				_objectDefinition.getResourceName(), StringPool.SPACE,
				_group.getGroupId()),
			() -> _testAddObjectEntry(0, _guestUser));
		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ",
				ObjectActionKeys.ADD_OBJECT_ENTRY, " permission for ",
				_objectDefinition.getResourceName(), StringPool.SPACE,
				_group.getGroupId()),
			() -> _testAddObjectEntry(0, _user));
	}

	@Test
	public void testAddObjectEntryHierarchy() throws Exception {

		// Root company permissions must be inherited

		_setUser(_user);

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.USER);

		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(),
			_rootObjectDefinition.getResourceName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			ObjectActionKeys.ADD_OBJECT_ENTRY);

		Iterator<Node> iterator = _tree.iterator();

		Node rootNode = iterator.next();

		Map<Long, ObjectEntry> objectEntries =
			HashMapBuilder.<Long, ObjectEntry>put(
				rootNode.getPrimaryKey(),
				_objectEntryService.addObjectEntry(
					0, rootNode.getPrimaryKey(),
					ObjectEntryFolderConstants.
						PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
					null, Collections.emptyMap(),
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId(), _adminUser.getUserId()))
			).build();

		while (iterator.hasNext()) {
			Node node = iterator.next();

			objectEntries.put(
				node.getPrimaryKey(),
				_objectEntryService.addObjectEntry(
					0, node.getPrimaryKey(),
					ObjectEntryFolderConstants.
						PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
					null,
					HashMapBuilder.<String, Serializable>put(
						() -> {
							Edge edge = node.getEdge();

							ObjectRelationship objectRelationship =
								_objectRelationshipLocalService.
									getObjectRelationship(
										edge.getObjectRelationshipId());

							ObjectField objectField =
								_objectFieldLocalService.getObjectField(
									objectRelationship.getObjectFieldId2());

							return objectField.getName();
						},
						() -> {
							Node parentNode = node.getParentNode();

							ObjectEntry objectEntry = objectEntries.get(
								parentNode.getPrimaryKey());

							return objectEntry.getObjectEntryId();
						}
					).build(),
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId(), _adminUser.getUserId())));
		}

		// User can add an object entry to descendant object definitions
		// with the update permission

		_setUser(_adminUser);

		_resourcePermissionLocalService.removeResourcePermission(
			TestPropsValues.getCompanyId(),
			_rootObjectDefinition.getResourceName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			ObjectActionKeys.ADD_OBJECT_ENTRY);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(),
			_rootObjectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_rootObjectDefinition.getObjectDefinitionId()),
			role.getRoleId(), new String[] {ActionKeys.UPDATE});

		_setUser(_user);

		iterator = _tree.iterator();

		while (iterator.hasNext()) {
			Node node = iterator.next();

			if (node.isRoot()) {
				continue;
			}

			Assert.assertNotNull(
				_objectEntryService.addObjectEntry(
					0, node.getPrimaryKey(),
					ObjectEntryFolderConstants.
						PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
					null,
					HashMapBuilder.<String, Serializable>put(
						() -> {
							Edge edge = node.getEdge();

							ObjectRelationship objectRelationship =
								_objectRelationshipLocalService.
									getObjectRelationship(
										edge.getObjectRelationshipId());

							ObjectField objectField =
								_objectFieldLocalService.getObjectField(
									objectRelationship.getObjectFieldId2());

							return objectField.getName();
						},
						() -> {
							Node parentNode = node.getParentNode();

							ObjectEntry objectEntry = objectEntries.get(
								parentNode.getPrimaryKey());

							return objectEntry.getObjectEntryId();
						}
					).build(),
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId(), _user.getUserId())));
		}

		// User cannot add an object entry to a root object definition
		// with the update permission

		AssertUtils.assertFailure(
			PortalException.class,
			StringBundler.concat(
				"User ", _user.getUserId(),
				" must have ADD_OBJECT_ENTRY permission for ",
				_rootObjectDefinition.getResourceName(), " "),
			() -> _objectEntryService.addObjectEntry(
				0, _rootObjectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, Collections.emptyMap(),
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId(), _user.getUserId())));
	}

	@Test
	@TestInfo("LPD-110139")
	public void testAddObjectEntryWithAttachmentObjectField() throws Exception {
		_setResourcePermissions(
			_objectDefinition.getResourceName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.USER,
			new String[] {ObjectActionKeys.ADD_OBJECT_ENTRY});

		FileEntry fileEntry1 = _addFileEntry();

		_setUser(_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", DLFileEntry.class.getName(),
				StringPool.SPACE, fileEntry1.getFileEntryId()),
			() -> _objectEntryService.addObjectEntry(
				_group.getGroupId(), _objectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null,
				HashMapBuilder.<String, Serializable>put(
					"file", fileEntry1.getFileEntryId()
				).build(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), _user.getUserId())));
		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", DLFileEntry.class.getName(),
				StringPool.SPACE, fileEntry1.getFileEntryId()),
			() -> _objectEntryService.addObjectEntry(
				_group.getGroupId(), _objectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null,
				HashMapBuilder.<String, Serializable>put(
					"localizedFile_i18n",
					(Serializable)HashMapBuilder.<String, Serializable>put(
						LocaleUtil.toLanguageId(LocaleUtil.US),
						fileEntry1.getFileEntryId()
					).build()
				).build(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), _user.getUserId())));

		FileEntry fileEntry2 = _addFileEntry();

		_setResourcePermissions(
			DLFileEntry.class.getName(), ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(fileEntry2.getFileEntryId()), RoleConstants.USER,
			new String[] {ActionKeys.VIEW});

		ObjectEntry objectEntry = _objectEntryService.addObjectEntry(
			_group.getGroupId(), _objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"file", fileEntry2.getFileEntryId()
			).put(
				"localizedFile_i18n",
				(Serializable)HashMapBuilder.<String, Serializable>put(
					LocaleUtil.toLanguageId(LocaleUtil.US),
					fileEntry2.getFileEntryId()
				).build()
			).build(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), _user.getUserId()));

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(
			fileEntry2.getFileEntryId(), MapUtil.getLong(values, "file"));
		Assert.assertEquals(
			fileEntry2.getFileEntryId(),
			MapUtil.getLong(
				(Map<String, Serializable>)values.get("localizedFile_i18n"),
				LocaleUtil.toLanguageId(LocaleUtil.US)));
	}

	@Test
	public void testAddObjectEntryWithPicklistObjectField() throws Exception {
		String key = RandomTestUtil.randomString();

		ListTypeDefinition listTypeDefinition =
			_listTypeDefinitionLocalService.addListTypeDefinition(
				null, TestPropsValues.getUserId(),
				Collections.singletonMap(
					LocaleUtil.getDefault(), RandomTestUtil.randomString()),
				false,
				ListUtil.fromArray(
					ListTypeEntryUtil.createListTypeEntry(
						key, Collections.singletonMap(LocaleUtil.US, key))),
				new ServiceContext());

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new PicklistObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).listTypeDefinitionId(
						listTypeDefinition.getListTypeDefinitionId()
					).name(
						"picklistObjectField"
					).build()),
				false);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(), objectDefinition.getResourceName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			ObjectActionKeys.ADD_OBJECT_ENTRY);

		_userLocalService.addRoleUser(role.getRoleId(), _user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			_objectEntryService.addObjectEntry(
				0, objectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null,
				HashMapBuilder.<String, Serializable>put(
					"picklistObjectField", key
				).build(),
				new ServiceContext());
		}
	}

	@Test
	@TestInfo({"LPD-110139", "LPD-119789"})
	public void testAddOrUpdateObjectEntryWithAttachmentObjectField()
		throws Exception {

		_setResourcePermissions(
			_objectDefinition.getResourceName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.USER,
			new String[] {ObjectActionKeys.ADD_OBJECT_ENTRY});

		FileEntry fileEntry = _addFileEntry();

		_setUser(_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", DLFileEntry.class.getName(),
				StringPool.SPACE, fileEntry.getFileEntryId()),
			() -> _objectEntryService.addOrUpdateObjectEntry(
				RandomTestUtil.randomString(), _group.getGroupId(),
				_objectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				HashMapBuilder.<String, Serializable>put(
					"file", fileEntry.getFileEntryId()
				).build(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), _user.getUserId())));

		ObjectEntry objectEntry1 = _addObjectEntry(_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", DLFileEntry.class.getName(),
				StringPool.SPACE, fileEntry.getFileEntryId()),
			() -> _objectEntryService.addOrUpdateObjectEntry(
				objectEntry1.getExternalReferenceCode(), _group.getGroupId(),
				_objectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				HashMapBuilder.<String, Serializable>put(
					"file", fileEntry.getFileEntryId()
				).build(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), _user.getUserId())));

		ObjectEntry objectEntry2 = _addObjectEntry(_adminUser);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), _user.getUserId());

		serviceContext.setCompanyId(RandomTestUtil.randomLong());

		PrincipalException.MustHavePermission principalException =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _objectEntryService.addOrUpdateObjectEntry(
					objectEntry2.getExternalReferenceCode(),
					_group.getGroupId(),
					_objectDefinition.getObjectDefinitionId(),
					ObjectEntryFolderConstants.
						PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
					HashMapBuilder.<String, Serializable>put(
						"firstName", RandomTestUtil.randomString()
					).build(),
					serviceContext));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.UPDATE}, principalException.actionId);
	}

	@Test
	@TestInfo("LPD-110139")
	public void testCopyObjectEntryWithAttachmentObjectField()
		throws Exception {

		FileEntry fileEntry = _addFileEntry();
		ObjectEntry objectEntry = _addObjectEntry(_user);

		_setUser(_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", DLFileEntry.class.getName(),
				StringPool.SPACE, fileEntry.getFileEntryId()),
			() -> _objectEntryService.copyObjectEntry(
				objectEntry.getObjectEntryId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				HashMapBuilder.<String, Serializable>put(
					"file", fileEntry.getFileEntryId()
				).build(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), _user.getUserId())));
	}

	@Test
	public void testDeleteObjectEntry() throws Exception {

		// Can delete object entry with individual model permission

		ObjectEntry objectEntry1 = _addObjectEntry(_adminUser);

		_setResourcePermissions(
			_objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry1.getObjectEntryId()), RoleConstants.USER,
			new String[] {ActionKeys.DELETE});

		_testDeleteObjectEntry(objectEntry1, _user);

		// Can delete object entry with model permission

		_setResourcePermissions(
			_objectDefinition.getClassName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.USER,
			new String[] {ActionKeys.DELETE});

		_testDeleteObjectEntry(_addObjectEntry(_adminUser), _user);

		_removeResourcePermission(
			_objectDefinition.getClassName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.USER,
			ActionKeys.DELETE);

		// Can delete object entry with owner permission

		_testDeleteObjectEntry(_addObjectEntry(_user), _user);

		// Cannot delete object entry without model permission

		ObjectEntry objectEntry2 = _addObjectEntry(_adminUser);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.DELETE,
				" permission for ", _objectDefinition.getClassName(),
				StringPool.SPACE, objectEntry2.getObjectEntryId()),
			() -> _testDeleteObjectEntry(objectEntry2, _user));

		// Cannot delete object entry without owner permission

		ObjectEntry objectEntry3 = _addObjectEntry(_user);

		_removeResourcePermission(
			_objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry3.getObjectEntryId()),
			RoleConstants.OWNER, ActionKeys.DELETE);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.DELETE,
				" permission for ", _objectDefinition.getClassName(),
				StringPool.SPACE, objectEntry3.getObjectEntryId()),
			() -> _testDeleteObjectEntry(objectEntry3, _user));
	}

	@Test
	public void testDeleteObjectEntryHierarchy() throws Exception {

		// Root company permissions must be inherited

		Node objectDefinitionRootNode = _tree.getRootNode();

		Tree tree = TreeTestUtil.createObjectEntryTree(
			"1", _objectDefinitionLocalService, _objectEntryLocalService,
			_objectFieldLocalService, _objectRelationshipLocalService,
			objectDefinitionRootNode.getPrimaryKey());

		_setUser(_user);

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.USER);

		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(),
			_rootObjectDefinition.getClassName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			ActionKeys.DELETE);

		TreeTestUtil.forEachNodeObjectEntry(
			tree.iterator(TreeConstants.ITERATOR_TYPE_POST_ORDER),
			_objectEntryLocalService,
			objectEntry -> Assert.assertNotNull(
				_objectEntryService.deleteObjectEntry(
					objectEntry.getObjectEntryId())));

		_resourcePermissionLocalService.removeResourcePermission(
			TestPropsValues.getCompanyId(),
			_rootObjectDefinition.getClassName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			ActionKeys.DELETE);

		// Root individual permissions must be inherited

		tree = TreeTestUtil.createObjectEntryTree(
			"1", _objectDefinitionLocalService, _objectEntryLocalService,
			_objectFieldLocalService, _objectRelationshipLocalService,
			objectDefinitionRootNode.getPrimaryKey());

		Node objectEntryRootNode = tree.getRootNode();

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(),
			_rootObjectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntryRootNode.getPrimaryKey()),
			role.getRoleId(), new String[] {ActionKeys.DELETE});

		TreeTestUtil.forEachNodeObjectEntry(
			tree.iterator(TreeConstants.ITERATOR_TYPE_POST_ORDER),
			_objectEntryLocalService,
			objectEntry -> Assert.assertNotNull(
				_objectEntryService.deleteObjectEntry(
					objectEntry.getObjectEntryId())));

		// User can delete an object entry of a descendant object definition
		// with the update permission

		_setUser(_adminUser);

		tree = TreeTestUtil.createObjectEntryTree(
			"1", _objectDefinitionLocalService, _objectEntryLocalService,
			_objectFieldLocalService, _objectRelationshipLocalService,
			_rootObjectDefinition.getObjectDefinitionId());

		objectEntryRootNode = tree.getRootNode();

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(),
			_rootObjectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntryRootNode.getPrimaryKey()),
			role.getRoleId(), new String[] {ActionKeys.UPDATE});

		_setUser(_user);

		TreeTestUtil.forEachNodeObjectEntry(
			tree.iterator(TreeConstants.ITERATOR_TYPE_POST_ORDER),
			_objectEntryLocalService,
			objectEntry -> {
				if (objectEntry.isRootDescendantNode()) {
					Assert.assertNotNull(
						_objectEntryService.deleteObjectEntry(
							objectEntry.getObjectEntryId()));
				}
			});

		long rootObjectEntryId = objectEntryRootNode.getPrimaryKey();

		// User cannot delete an object entry of a root object definition
		// with the update permission

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have DELETE permission for ",
				_rootObjectDefinition.getClassName(), " ", rootObjectEntryId),
			() -> _objectEntryService.deleteObjectEntry(rootObjectEntryId));
	}

	@FeatureFlag("LPD-108620")
	@Test
	public void testFetchRelatedObjectEntry() throws Exception {
		_testFetchRelatedObjectEntry(
			ObjectRelationshipConstants.TYPE_ONE_TO_MANY);
		_testFetchRelatedObjectEntry(
			ObjectRelationshipConstants.TYPE_ONE_TO_ONE);
	}

	@Test
	public void testGetManyToManyObjectEntries() throws Exception {
		UnsafeBiFunction<Long, Long, List<ObjectEntry>, PortalException>
			unsafeBiFunction = (objectRelationshipId, primaryKey) ->
				_objectEntryService.getManyToManyObjectEntries(
					_group.getGroupId(), objectRelationshipId, primaryKey, true,
					false, null, QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		_testGetObjectEntries(
			false, false, ObjectRelationshipConstants.TYPE_MANY_TO_MANY,
			unsafeBiFunction);
		_testGetObjectEntries(
			false, true, ObjectRelationshipConstants.TYPE_MANY_TO_MANY,
			unsafeBiFunction);
		_testGetObjectEntries(
			true, false, ObjectRelationshipConstants.TYPE_MANY_TO_MANY,
			unsafeBiFunction);
		_testGetObjectEntries(
			true, true, ObjectRelationshipConstants.TYPE_MANY_TO_MANY,
			unsafeBiFunction);
	}

	@Test
	@TestInfo("LPD-112318")
	public void testGetObjectEntriesCount() throws Exception {

		// Can count object entries as company administrator

		ObjectEntry objectEntry1 = _addObjectEntry(_adminUser);

		_assertObjectEntriesCount(1, WorkflowConstants.STATUS_ANY);

		// Can count object entries as site administrator

		_setUser(UserTestUtil.addGroupAdminUser(_group));

		_assertObjectEntriesCount(1, WorkflowConstants.STATUS_ANY);

		// Can count object entries with individual model permission

		_setUser(_user);

		_setResourcePermissions(
			_objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry1.getObjectEntryId()), RoleConstants.USER,
			new String[] {ActionKeys.VIEW});

		_assertObjectEntriesCount(0, WorkflowConstants.STATUS_DRAFT);
		_assertObjectEntriesCount(1, WorkflowConstants.STATUS_ANY);
		_assertObjectEntriesCount(1, WorkflowConstants.STATUS_APPROVED);

		// Cannot count object entries in the trash

		ObjectEntry objectEntry2 = _addObjectEntry(_adminUser);

		_setResourcePermissions(
			_objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry2.getObjectEntryId()), RoleConstants.USER,
			new String[] {ActionKeys.VIEW});

		_objectEntryLocalService.moveObjectEntryToTrash(
			_adminUser.getUserId(), objectEntry2,
			ServiceContextTestUtil.getServiceContext());

		_assertObjectEntriesCount(1, WorkflowConstants.STATUS_ANY);

		// Cannot count object entries of a deleted object definition

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		Assert.assertEquals(
			0,
			_objectEntryService.getObjectEntriesCount(
				_group.getGroupId(), objectDefinition.getObjectDefinitionId(),
				WorkflowConstants.STATUS_ANY));

		// Cannot count object entries without model permission

		_addObjectEntry(_adminUser);

		_assertObjectEntriesCount(1, WorkflowConstants.STATUS_ANY);
	}

	@Test
	public void testGetObjectEntry() throws Exception {

		// Can get object entry with individual model permission

		ObjectEntry objectEntry1 = _addObjectEntry(_adminUser);

		_setResourcePermissions(
			_objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry1.getObjectEntryId()),
			RoleConstants.GUEST, new String[] {ActionKeys.VIEW});

		_testGetObjectEntry(objectEntry1, _guestUser);
		_testGetObjectEntry(objectEntry1, _user);

		// Can get object entry with model permission

		_setResourcePermissions(
			_objectDefinition.getClassName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.GUEST,
			new String[] {ActionKeys.VIEW});

		_testGetObjectEntry(_addObjectEntry(_adminUser), _guestUser);
		_testGetObjectEntry(_addObjectEntry(_guestUser), _guestUser);
		_testGetObjectEntry(_addObjectEntry(_user), _guestUser);

		_removeResourcePermission(
			_objectDefinition.getClassName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.GUEST,
			ActionKeys.VIEW);

		_setResourcePermissions(
			_objectDefinition.getClassName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.USER,
			new String[] {ActionKeys.VIEW});

		_testGetObjectEntry(_addObjectEntry(_adminUser), _user);
		_testGetObjectEntry(_addObjectEntry(_guestUser), _user);

		_removeResourcePermission(
			_objectDefinition.getClassName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.USER,
			ActionKeys.VIEW);

		// Can get object entry with owner permission

		_testGetObjectEntry(_addObjectEntry(_user), _user);

		// Cannot get object entry without model permission

		ObjectEntry objectEntry2 = _addObjectEntry(_adminUser);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _guestUser.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", _objectDefinition.getClassName(),
				StringPool.SPACE, objectEntry2.getObjectEntryId()),
			() -> _testGetObjectEntry(objectEntry2, _guestUser));
		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", _objectDefinition.getClassName(),
				StringPool.SPACE, objectEntry2.getObjectEntryId()),
			() -> _testGetObjectEntry(objectEntry2, _user));

		ObjectEntry objectEntry3 = _addObjectEntry(_guestUser);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _guestUser.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", _objectDefinition.getClassName(),
				StringPool.SPACE, objectEntry3.getObjectEntryId()),
			() -> _testGetObjectEntry(objectEntry3, _guestUser));

		// Cannot get object entry without owner permission

		ObjectEntry objectEntry4 = _addObjectEntry(_user);

		_removeResourcePermission(
			_objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry4.getObjectEntryId()),
			RoleConstants.OWNER, ActionKeys.VIEW);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", _objectDefinition.getClassName(),
				StringPool.SPACE, objectEntry4.getObjectEntryId()),
			() -> _testGetObjectEntry(objectEntry4, _user));
	}

	@Test
	public void testGetObjectEntryHierarchy() throws Exception {

		// Root company permissions must be inherited

		Node objectDefinitionRootNode = _tree.getRootNode();

		Tree tree = TreeTestUtil.createObjectEntryTree(
			"1", _objectDefinitionLocalService, _objectEntryLocalService,
			_objectFieldLocalService, _objectRelationshipLocalService,
			objectDefinitionRootNode.getPrimaryKey());

		_setUser(_user);

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.USER);

		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(),
			_rootObjectDefinition.getClassName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			ActionKeys.VIEW);

		TreeTestUtil.forEachNodeObjectEntry(
			tree.iterator(), _objectEntryLocalService,
			objectEntry -> Assert.assertNotNull(
				_objectEntryService.getObjectEntry(
					objectEntry.getObjectEntryId())));

		_resourcePermissionLocalService.removeResourcePermission(
			TestPropsValues.getCompanyId(),
			_rootObjectDefinition.getClassName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), role.getRoleId(),
			ActionKeys.VIEW);

		// Root individual permissions must be inherited

		Node objectEntryRootNode = tree.getRootNode();

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(),
			_rootObjectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntryRootNode.getPrimaryKey()),
			role.getRoleId(), new String[] {ActionKeys.VIEW});

		TreeTestUtil.forEachNodeObjectEntry(
			tree.iterator(), _objectEntryLocalService,
			objectEntry -> Assert.assertNotNull(
				_objectEntryService.getObjectEntry(
					objectEntry.getObjectEntryId())));

		// Unrelated object entry must not inherit permissions

		ObjectDefinition objectDefinitionAA =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "C_AA");

		ObjectEntry unrelatedObjectEntry =
			_objectEntryLocalService.addObjectEntry(
				0, TestPropsValues.getUserId(),
				objectDefinitionAA.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, Collections.emptyMap(),
				ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(0, unrelatedObjectEntry.getRootObjectEntryId());

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have VIEW permission for ",
				objectDefinitionAA.getClassName(), " ",
				unrelatedObjectEntry.getObjectEntryId()),
			() -> _objectEntryService.getObjectEntry(
				unrelatedObjectEntry.getObjectEntryId()));

		// User can view an object entry of a descendant object definition
		// with the update permission

		_setUser(_adminUser);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(),
			_rootObjectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntryRootNode.getPrimaryKey()),
			role.getRoleId(), new String[] {ActionKeys.UPDATE});

		_setUser(_user);

		TreeTestUtil.forEachNodeObjectEntry(
			tree.iterator(), _objectEntryLocalService,
			objectEntry -> {
				if (objectEntry.isRootDescendantNode()) {
					Assert.assertNotNull(
						_objectEntryService.getObjectEntry(
							objectEntry.getObjectEntryId()));
				}
			});

		long rootObjectEntryId = objectEntryRootNode.getPrimaryKey();

		// User cannot view an object entry of a root object definition
		// with the update permission

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have VIEW permission for ",
				_rootObjectDefinition.getClassName(), " ", rootObjectEntryId),
			() -> _objectEntryService.getObjectEntry(rootObjectEntryId));
	}

	@Test
	public void testGetObjectEntryWithAccountEntryRestrictedAndHierarchy()
		throws Exception {

		ObjectDefinition accountEntryObjectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinition(
				TestPropsValues.getCompanyId(),
				AccountEntry.class.getSimpleName());

		ObjectDefinition objectDefinitionAA =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "C_AA");

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, TestPropsValues.getUserId(),
				accountEntryObjectDefinition.getObjectDefinitionId(),
				objectDefinitionAA.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				"relationship", false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		objectDefinitionAA.setAccountEntryRestrictedObjectFieldId(
			objectRelationship.getObjectFieldId2());

		objectDefinitionAA.setAccountEntryRestricted(true);

		objectDefinitionAA =
			_objectDefinitionLocalService.updateObjectDefinition(
				objectDefinitionAA);

		AccountEntry accountEntry = _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, TestPropsValues.getUserId(),
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT, "account", null,
			null, null, null, null,
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext());

		Tree tree = TreeTestUtil.createObjectEntryTree(
			"1", _objectDefinitionLocalService, _objectEntryLocalService,
			_objectFieldLocalService, _objectRelationshipLocalService,
			_rootObjectDefinition.getObjectDefinitionId());

		ObjectEntry relatedObjectEntry =
			_objectEntryLocalService.getObjectEntry(
				"AA1", ObjectDefinitionConstants.GROUP_ID_DEFAULT,
				objectDefinitionAA.getObjectDefinitionId());

		Assert.assertNotEquals(0, relatedObjectEntry.getRootObjectEntryId());

		ObjectEntry unrelatedObjectEntry =
			_objectEntryLocalService.addObjectEntry(
				0, TestPropsValues.getUserId(),
				objectDefinitionAA.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null,
				HashMapBuilder.<String, Serializable>put(
					"r_relationship_accountEntryId",
					accountEntry.getAccountEntryId()
				).build(),
				ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(0, unrelatedObjectEntry.getRootObjectEntryId());

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry.getAccountEntryId(), _user.getUserId());

		_setUser(_user);

		Node rootNode = tree.getRootNode();

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have VIEW permission for ",
				_rootObjectDefinition.getClassName(), " ",
				rootNode.getPrimaryKey()),
			() -> _objectEntryService.getObjectEntry(
				relatedObjectEntry.getObjectEntryId()));

		Assert.assertNotNull(
			_objectEntryService.getObjectEntry(
				unrelatedObjectEntry.getObjectEntryId()));

		_setUser(_adminUser);

		_objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship);

		_accountEntryLocalService.deleteAccountEntry(accountEntry);
	}

	@FeatureFlag("LPD-72278")
	@Test
	@TestInfo("LPD-116825")
	public void testGetObjectEntryWithDraftObjectEntry() throws Exception {
		_objectDefinition.setEnableObjectEntryDraft(true);
		_objectDefinition.setEnableObjectEntryVersioning(true);

		_objectDefinition =
			_objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition);

		ObjectEntry headObjectEntry = _addObjectEntry(_adminUser);

		ObjectEntry draftObjectEntry =
			_objectEntryLocalService.addDraftObjectEntry(
				_adminUser.getUserId(), headObjectEntry.getObjectEntryId(),
				RandomTestUtil.randomInt(), Collections.emptyMap(),
				ServiceContextTestUtil.getServiceContext());

		_setResourcePermissions(
			_objectDefinition.getClassName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.USER,
			new String[] {ActionKeys.VIEW});

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", _objectDefinition.getClassName(),
				StringPool.SPACE, headObjectEntry.getObjectEntryId()),
			() -> _testGetObjectEntry(draftObjectEntry, _user));

		_setResourcePermissions(
			_objectDefinition.getClassName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.USER,
			new String[] {ActionKeys.UPDATE, ActionKeys.VIEW});

		_testGetObjectEntry(draftObjectEntry, _user);
	}

	@Test
	public void testGetOrAddEmptyObjectEntry() throws Exception {

		// Lazy referencing disabled

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, _objectDefinition.getResourceName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			ObjectActionKeys.ADD_OBJECT_ENTRY);

		User user = UserTestUtil.addUser();

		UserLocalServiceUtil.addRoleUser(role.getRoleId(), user.getUserId());

		_setUser(user);

		String externalReferenceCode = RandomTestUtil.randomString();

		AssertUtils.assertFailure(
			NoSuchObjectEntryException.class,
			StringBundler.concat(
				"No ObjectEntry exists with the key {externalReferenceCode=",
				externalReferenceCode, ", groupId=", _group.getGroupId(),
				", companyId=", _group.getCompanyId(), ", objectDefinitionId=",
				_objectDefinition.getObjectDefinitionId(), "}"),
			() -> _objectEntryService.getOrAddEmptyObjectEntry(
				externalReferenceCode, _group.getGroupId(),
				_objectDefinition.getObjectDefinitionId()));

		// Lazy referencing enabled

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			// With permissions

			ObjectEntry objectEntry =
				_objectEntryService.getOrAddEmptyObjectEntry(
					RandomTestUtil.randomString(), _group.getGroupId(),
					_objectDefinition.getObjectDefinitionId());

			// Without permissions

			user = UserTestUtil.addUser();

			_setUser(user);

			long userId = user.getUserId();

			AssertUtils.assertFailure(
				PrincipalException.MustHavePermission.class,
				StringBundler.concat(
					"User ", userId,
					" must have ADD_OBJECT_ENTRY permission for ",
					_objectDefinition.getResourceName(), " ",
					_group.getGroupId()),
				() -> _objectEntryService.getOrAddEmptyObjectEntry(
					RandomTestUtil.randomString(), _group.getGroupId(),
					_objectDefinition.getObjectDefinitionId()));

			// Without permissions, existing object entry

			AssertUtils.assertFailure(
				PrincipalException.MustHavePermission.class,
				StringBundler.concat(
					"User ", userId, " must have VIEW permission for ",
					objectEntry.getModelClassName(), " ",
					objectEntry.getObjectEntryId()),
				() -> _objectEntryService.getOrAddEmptyObjectEntry(
					objectEntry.getExternalReferenceCode(),
					objectEntry.getGroupId(),
					objectEntry.getObjectDefinitionId()));
		}
	}

	@Test
	public void testGetOrDeleteObjectEntryWithAccountEntryRestricted()
		throws Exception {

		_objectDefinition.setAccountEntryRestricted(true);

		ObjectDefinition accountEntryObjectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinition(
				TestPropsValues.getCompanyId(),
				AccountEntry.class.getSimpleName());

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, TestPropsValues.getUserId(),
				accountEntryObjectDefinition.getObjectDefinitionId(),
				_objectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				"relationship", false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		_objectDefinition.setAccountEntryRestrictedObjectFieldId(
			objectRelationship.getObjectFieldId2());

		_objectDefinition =
			_objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition);

		AccountEntry accountEntry = _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, TestPropsValues.getUserId(),
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT, "account", null,
			null, null, null, null,
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext());

		ObjectEntry objectEntry1 = _objectEntryLocalService.addObjectEntry(
			_group.getGroupId(), TestPropsValues.getUserId(),
			_objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"r_relationship_accountEntryId",
				accountEntry.getAccountEntryId()
			).build(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId(), TestPropsValues.getUserId()));

		_setUser(_user);

		_resourcePermissionLocalService.addModelResourcePermissions(
			TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
			_user.getUserId(), _objectDefinition.getClassName(),
			String.valueOf(objectEntry1.getObjectEntryId()),
			ModelPermissionsFactory.create(
				HashMapBuilder.put(
					RoleConstants.USER,
					new String[] {ActionKeys.DELETE, ActionKeys.VIEW}
				).build(),
				_objectDefinition.getClassName()));

		Assert.assertNotNull(
			_objectEntryService.getObjectEntry(
				objectEntry1.getObjectEntryId()));

		_objectEntryService.deleteObjectEntry(objectEntry1.getObjectEntryId());

		_accountEntryLocalService.deleteAccountEntry(accountEntry);

		ObjectEntry objectEntry2 = _addObjectEntry(_adminUser);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.DELETE,
				" permission for ", _objectDefinition.getClassName(),
				StringPool.SPACE, objectEntry2.getObjectEntryId()),
			() -> _testDeleteObjectEntry(objectEntry2, _user));
		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", _objectDefinition.getClassName(),
				StringPool.SPACE, objectEntry2.getObjectEntryId()),
			() -> _testGetObjectEntry(objectEntry2, _user));
	}

	@FeatureFlag("LPD-108620")
	@Test
	public void testGetRelatedObjectEntries() throws Exception {
		UnsafeBiFunction<Long, Long, List<ObjectEntry>, PortalException>
			unsafeBiFunction = (objectRelationshipId, primaryKey) ->
				_objectEntryService.getRelatedObjectEntries(
					_group.getGroupId(), objectRelationshipId, null, false,
					primaryKey, true, null, QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, null);

		_testGetObjectEntries(
			false, false, ObjectRelationshipConstants.TYPE_ONE_TO_MANY,
			unsafeBiFunction);
		_testGetObjectEntries(
			false, false, ObjectRelationshipConstants.TYPE_ONE_TO_ONE,
			unsafeBiFunction);
		_testGetObjectEntries(
			false, true, ObjectRelationshipConstants.TYPE_ONE_TO_MANY,
			unsafeBiFunction);
		_testGetObjectEntries(
			false, true, ObjectRelationshipConstants.TYPE_ONE_TO_ONE,
			unsafeBiFunction);
		_testGetObjectEntries(
			true, false, ObjectRelationshipConstants.TYPE_ONE_TO_MANY,
			unsafeBiFunction);
		_testGetObjectEntries(
			true, false, ObjectRelationshipConstants.TYPE_ONE_TO_ONE,
			unsafeBiFunction);
		_testGetObjectEntries(
			true, true, ObjectRelationshipConstants.TYPE_ONE_TO_MANY,
			unsafeBiFunction);
		_testGetObjectEntries(
			true, true, ObjectRelationshipConstants.TYPE_ONE_TO_ONE,
			unsafeBiFunction);
	}

	@FeatureFlag("LPD-108620")
	@Test
	public void testGetRelatedObjectEntriesCount() throws Exception {
		_testGetRelatedObjectEntriesCount(
			1, ObjectRelationshipConstants.TYPE_ONE_TO_ONE);
		_testGetRelatedObjectEntriesCount(
			2, ObjectRelationshipConstants.TYPE_ONE_TO_MANY);
	}

	@Test
	@TestInfo("LPD-118757")
	public void testGetRelatedObjectEntriesWithAccountEntryRestricted()
		throws Exception {

		ObjectDefinition accountEntryObjectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinition(
				TestPropsValues.getCompanyId(),
				AccountEntry.class.getSimpleName());
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		ObjectRelationship objectRelationship1 =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, accountEntryObjectDefinition,
				objectDefinition);

		_objectDefinitionLocalService.enableAccountEntryRestricted(
			objectRelationship1);

		ObjectRelationship objectRelationship2 =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, _rootObjectDefinition,
				objectDefinition);

		Tree tree = TreeTestUtil.createObjectEntryTree(
			"1", _objectDefinitionLocalService, _objectEntryLocalService,
			_objectFieldLocalService, _objectRelationshipLocalService,
			_rootObjectDefinition.getObjectDefinitionId());

		Node rootNode = tree.getRootNode();

		ObjectEntry rootObjectEntry = _objectEntryLocalService.getObjectEntry(
			rootNode.getPrimaryKey());

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				() -> {
					ObjectField objectField =
						_objectFieldLocalService.getObjectField(
							objectRelationship1.getObjectFieldId2());

					return objectField.getName();
				},
				() -> {
					AccountEntry accountEntry =
						_accountEntryLocalService.addAccountEntry(
							StringPool.BLANK, TestPropsValues.getUserId(),
							AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT,
							RandomTestUtil.randomString(), null, null, null,
							null, null,
							AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
							WorkflowConstants.STATUS_APPROVED,
							ServiceContextTestUtil.getServiceContext());

					_accountEntryUserRelLocalService.addAccountEntryUserRel(
						accountEntry.getAccountEntryId(), _user.getUserId());

					return accountEntry.getAccountEntryId();
				}
			).put(
				() -> {
					ObjectField objectField =
						_objectFieldLocalService.getObjectField(
							objectRelationship2.getObjectFieldId2());

					return objectField.getName();
				},
				rootObjectEntry.getObjectEntryId()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertEquals(
				Collections.singletonList(objectEntry),
				_objectEntryService.getRelatedObjectEntries(
					ObjectDefinitionConstants.GROUP_ID_DEFAULT,
					objectRelationship2.getObjectRelationshipId(), null, false,
					rootObjectEntry.getObjectEntryId(), true, null,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
		}

		_objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship1);
		_objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship2);
	}

	@Test
	@TestInfo("LPD-83632")
	public void testHasModelResourcePermission() throws Exception {
		ObjectEntry objectEntry = null;

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_adminUser)) {

			objectEntry = _objectEntryService.addObjectEntry(
				_group.getGroupId(), _objectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null,
				HashMapBuilder.<String, Serializable>put(
					"firstName", RandomTestUtil.randomString()
				).build(),
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId(), _adminUser.getUserId()));
		}

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.security.permission." +
					"AdvancedPermissionChecker",
				LoggerTestUtil.ERROR)) {

			try (ContextUserReplace contextUserReplace = new ContextUserReplace(
					_user)) {

				Assert.assertFalse(
					_objectEntryService.hasModelResourcePermission(
						objectEntry,
						_objectField.getAttachmentDownloadActionKey()));
			}

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertEquals(logEntries.toString(), 0, logEntries.size());
		}
	}

	@Test
	@TestInfo("LPD-110139")
	public void testMoveObjectEntryWithAttachmentObjectField()
		throws Exception {

		FileEntry fileEntry = _addFileEntry();
		ObjectEntry objectEntry = _addObjectEntry(_user);

		_setUser(_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", DLFileEntry.class.getName(),
				StringPool.SPACE, fileEntry.getFileEntryId()),
			() -> _objectEntryService.moveObjectEntry(
				objectEntry.getObjectEntryId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				HashMapBuilder.<String, Serializable>put(
					"file", fileEntry.getFileEntryId()
				).build(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), _user.getUserId())));
	}

	@Test
	@TestInfo("LPD-110139")
	public void testPartialUpdateObjectEntryWithAttachmentObjectField()
		throws Exception {

		FileEntry fileEntry = _addFileEntry();
		ObjectEntry objectEntry = _addObjectEntry(_user);

		_setUser(_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", DLFileEntry.class.getName(),
				StringPool.SPACE, fileEntry.getFileEntryId()),
			() -> _objectEntryService.partialUpdateObjectEntry(
				objectEntry.getObjectEntryId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				HashMapBuilder.<String, Serializable>put(
					"file", fileEntry.getFileEntryId()
				).build(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), _user.getUserId())));
	}

	@Test
	public void testRestoreObjectEntryFromTrash() throws Exception {
		try {
			_testRestoreObjectEntryFromTrash(_adminUser, _user);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			Assert.assertTrue(
				StringUtil.startsWith(
					principalException.getMessage(),
					"User " + _user.getUserId() +
						" must have DELETE permission for"));
		}

		_testRestoreObjectEntryFromTrash(_adminUser, _adminUser);
		_testRestoreObjectEntryFromTrash(_user, _user);
	}

	@Test
	public void testSearchObjectEntries() throws Exception {
		_setUser(_adminUser);

		ObjectEntry objectEntry1 = _addObjectEntry(_adminUser);
		ObjectEntry objectEntry2 = _addObjectEntry(_adminUser);

		BaseModelSearchResult<ObjectEntry> baseModelSearchResult =
			_objectEntryLocalService.searchObjectEntries(
				0, _objectDefinition.getObjectDefinitionId(), null, 0, 20);

		Assert.assertEquals(2, baseModelSearchResult.getLength());

		_setUser(_user);

		baseModelSearchResult = _objectEntryLocalService.searchObjectEntries(
			0, _objectDefinition.getObjectDefinitionId(), null, 0, 20);

		Assert.assertEquals(0, baseModelSearchResult.getLength());

		_objectEntryLocalService.deleteObjectEntry(objectEntry1);
		_objectEntryLocalService.deleteObjectEntry(objectEntry2);
	}

	@Test
	public void testUpdateObjectEntry() throws Exception {

		// Can update object entry with individual model permission

		ObjectEntry objectEntry1 = _addObjectEntry(_adminUser);

		_setResourcePermissions(
			_objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry1.getObjectEntryId()), RoleConstants.USER,
			new String[] {ActionKeys.UPDATE});

		_testUpdateObjectEntry(objectEntry1, _user);

		// Can update object entry with model permission

		_setResourcePermissions(
			_objectDefinition.getClassName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.USER,
			new String[] {ActionKeys.UPDATE});

		_testUpdateObjectEntry(_addObjectEntry(_adminUser), _user);

		_removeResourcePermission(
			_objectDefinition.getClassName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), RoleConstants.USER,
			ActionKeys.UPDATE);

		// Can update object entry with owner permission

		_testUpdateObjectEntry(_addObjectEntry(_user), _user);

		// Cannot update object entry without model permission

		ObjectEntry objectEntry2 = _addObjectEntry(_adminUser);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.UPDATE,
				" permission for ", _objectDefinition.getClassName(),
				StringPool.SPACE, objectEntry2.getObjectEntryId()),
			() -> _testUpdateObjectEntry(objectEntry2, _user));

		// Cannot update object entry without owner permission

		ObjectEntry objectEntry3 = _addObjectEntry(_user);

		_removeResourcePermission(
			_objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry3.getObjectEntryId()),
			RoleConstants.OWNER, ActionKeys.UPDATE);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.UPDATE,
				" permission for ", _objectDefinition.getClassName(),
				StringPool.SPACE, objectEntry3.getObjectEntryId()),
			() -> _testUpdateObjectEntry(objectEntry3, _user));
	}

	@Test
	@TestInfo("LPD-110139")
	public void testUpdateObjectEntryWithAttachmentObjectField()
		throws Exception {

		FileEntry fileEntry1 = _addFileEntry();
		ObjectEntry objectEntry1 = _addObjectEntry(_user);

		_setUser(_user);

		AssertUtils.assertFailure(
			PrincipalException.MustHavePermission.class,
			StringBundler.concat(
				"User ", _user.getUserId(), " must have ", ActionKeys.VIEW,
				" permission for ", DLFileEntry.class.getName(),
				StringPool.SPACE, fileEntry1.getFileEntryId()),
			() -> _objectEntryService.updateObjectEntry(
				objectEntry1.getObjectEntryId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				HashMapBuilder.<String, Serializable>put(
					"file", fileEntry1.getFileEntryId()
				).build(),
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), _user.getUserId())));

		FileEntry fileEntry2 = _addFileEntry();

		ObjectEntry objectEntry2 = _objectEntryLocalService.addObjectEntry(
			_group.getGroupId(), _user.getUserId(),
			_objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"file", fileEntry2.getFileEntryId()
			).build(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), _user.getUserId()));

		objectEntry2 = _objectEntryService.updateObjectEntry(
			objectEntry2.getObjectEntryId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			HashMapBuilder.<String, Serializable>put(
				"file", fileEntry2.getFileEntryId()
			).build(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), _user.getUserId()));

		Assert.assertEquals(
			fileEntry2.getFileEntryId(),
			MapUtil.getLong(objectEntry2.getValues(), "file"));
	}

	@Test
	public void testValidateMaximumNumberOfGuestUserObjectEntriesPerObjectDefinitionPerDay()
		throws Exception {

		_configurationProvider.saveCompanyConfiguration(
			ObjectConfiguration.class, TestPropsValues.getCompanyId(),
			HashMapDictionaryBuilder.<String, Object>put(
				"duration", 1
			).put(
				"maximumFileSizeForGuestUsers", 25
			).put(
				"maximumNumberOfGuestUserObjectEntriesPerObjectDefinition", 1
			).put(
				"timeScale", "days"
			).build());

		_configurationProvider.saveSystemConfiguration(
			ObjectConfiguration.class,
			HashMapDictionaryBuilder.<String, Object>put(
				"duration", 1
			).put(
				"maximumFileSizeForGuestUsers", 25
			).put(
				"maximumNumberOfGuestUserObjectEntriesPerObjectDefinition", 10
			).put(
				"timeScale", "days"
			).build());

		_setUser(_adminUser);

		_objectEntryService.addObjectEntry(
			_group.getGroupId(), _objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null, Collections.emptyMap(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId(), _adminUser.getUserId()));

		_setUser(_guestUser);

		_addResourcePermissionToGuestUser();

		try {
			ObjectEntry objectEntry = _objectEntryService.addObjectEntry(
				_group.getGroupId(), _objectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, Collections.emptyMap(),
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId(), _guestUser.getUserId()));

			Assert.assertNotNull(objectEntry);

			AssertUtils.assertFailure(
				ObjectEntryCountException.class,
				StringBundler.concat(
					"The limit of guest entries for ",
					_objectDefinition.getLabel(
						_objectDefinition.getDefaultLanguageId()),
					" has been reached and will no longer be accepted"),
				() -> _objectEntryService.addObjectEntry(
					_group.getGroupId(),
					_objectDefinition.getObjectDefinitionId(),
					ObjectEntryFolderConstants.
						PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
					null, Collections.emptyMap(),
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId(), _guestUser.getUserId())));

			_assertUserNotificationEventsCount();

			objectEntry.setCreateDate(
				Date.from(
					LocalDate.now(
					).minusDays(
						1
					).atStartOfDay(
						ZoneId.systemDefault()
					).toInstant()));

			_objectEntryLocalService.updateObjectEntry(objectEntry);

			Assert.assertNotNull(
				_objectEntryService.addObjectEntry(
					_group.getGroupId(),
					_objectDefinition.getObjectDefinitionId(),
					ObjectEntryFolderConstants.
						PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
					null, Collections.emptyMap(),
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId(), _guestUser.getUserId())));

			AssertUtils.assertFailure(
				ObjectEntryCountException.class,
				StringBundler.concat(
					"The limit of guest entries for ",
					_objectDefinition.getLabel(
						_objectDefinition.getDefaultLanguageId()),
					" has been reached and will no longer be accepted"),
				() -> _objectEntryService.addObjectEntry(
					_group.getGroupId(),
					_objectDefinition.getObjectDefinitionId(),
					ObjectEntryFolderConstants.
						PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
					null, Collections.emptyMap(),
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId(), _guestUser.getUserId())));

			_assertUserNotificationEventsCount();
		}
		finally {
			_configurationProvider.deleteCompanyConfiguration(
				ObjectConfiguration.class, TestPropsValues.getCompanyId());
			_configurationProvider.deleteSystemConfiguration(
				ObjectConfiguration.class);
		}
	}

	@Test
	public void testValidateMaximumNumberOfGuestUserObjectEntriesPerObjectDefinitionPerWeek()
		throws Exception {

		_setUser(_guestUser);

		_configurationProvider.saveSystemConfiguration(
			ObjectConfiguration.class,
			HashMapDictionaryBuilder.<String, Object>put(
				"duration", 2
			).put(
				"maximumFileSizeForGuestUsers", 25
			).put(
				"maximumNumberOfGuestUserObjectEntriesPerObjectDefinition", 1
			).put(
				"timeScale", "weeks"
			).build());

		_addResourcePermissionToGuestUser();

		ObjectEntry objectEntry = _objectEntryService.addObjectEntry(
			_group.getGroupId(), _objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null, Collections.emptyMap(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId(), _guestUser.getUserId()));

		objectEntry.setCreateDate(
			Date.from(
				LocalDate.now(
				).minusDays(
					14
				).atStartOfDay(
					ZoneId.systemDefault()
				).toInstant()));

		_objectEntryLocalService.updateObjectEntry(objectEntry);

		try {
			Assert.assertNotNull(
				_objectEntryService.addObjectEntry(
					_group.getGroupId(),
					_objectDefinition.getObjectDefinitionId(),
					ObjectEntryFolderConstants.
						PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
					null, Collections.emptyMap(),
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId(), _guestUser.getUserId())));

			AssertUtils.assertFailure(
				ObjectEntryCountException.class,
				StringBundler.concat(
					"The limit of guest entries for ",
					_objectDefinition.getLabel(
						_objectDefinition.getDefaultLanguageId()),
					" has been reached and will no longer be accepted"),
				() -> _objectEntryService.addObjectEntry(
					_group.getGroupId(),
					_objectDefinition.getObjectDefinitionId(),
					ObjectEntryFolderConstants.
						PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
					null, Collections.emptyMap(),
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId(), _guestUser.getUserId())));

			_assertUserNotificationEventsCount();
		}
		finally {
			_configurationProvider.deleteSystemConfiguration(
				ObjectConfiguration.class);
		}
	}

	private FileEntry _addFileEntry() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), _adminUser.getUserId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		return _dlAppLocalService.addFileEntry(
			null, _adminUser.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".txt", ContentTypes.TEXT_PLAIN,
			DLTestUtil.randomTextFileBytes(), null, null, null, serviceContext);
	}

	private ObjectEntry _addObjectEntry(User user) throws Exception {
		return _objectEntryLocalService.addObjectEntry(
			_group.getGroupId(), user.getUserId(),
			_objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"firstName", RandomStringUtils.randomAlphabetic(5)
			).put(
				"LastName", RandomStringUtils.randomAlphabetic(5)
			).build(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId(), user.getUserId()));
	}

	private void _addResourcePermissionToGuestUser() throws Exception {
		Role guestRole = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.GUEST);

		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(), _objectDefinition.getResourceName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			guestRole.getRoleId(), ObjectActionKeys.ADD_OBJECT_ENTRY);
	}

	private void _assertObjectEntriesCount(int count, int status) {
		Assert.assertEquals(
			count,
			_objectEntryService.getObjectEntriesCount(
				_group.getGroupId(), _objectDefinition.getObjectDefinitionId(),
				status));
	}

	private void _assertUserNotificationEventsCount() throws PortalException {
		String portletId =
			_objectDefinition.isUnmodifiableSystemObject() ? StringPool.BLANK :
				_objectDefinition.getPortletId();

		Role role = _roleLocalService.getRole(
			_objectDefinition.getCompanyId(), RoleConstants.ADMINISTRATOR);

		long[] userIds = _userLocalService.getRoleUserIds(role.getRoleId());

		for (long userId : userIds) {
			int count = 0;

			List<UserNotificationEvent> userNotificationEvents =
				_userNotificationLocalService.getUserNotificationEvents(
					userId, portletId,
					LocalDate.now(
					).atStartOfDay(
						ZoneId.systemDefault()
					).toInstant(
					).getEpochSecond(),
					true);

			for (UserNotificationEvent userNotificationEvent :
					userNotificationEvents) {

				JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
					userNotificationEvent.getPayload());

				if (!jsonObject.has("exceedsObjectEntryLimit")) {
					continue;
				}

				count++;
			}

			Assert.assertEquals(1, count);
		}
	}

	private long _getRoleId(String roleName) throws Exception {
		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), roleName);

		return role.getRoleId();
	}

	private void _removeResourcePermission(
			String name, int scope, String primKey, String roleName,
			String actionId)
		throws Exception {

		_resourcePermissionLocalService.removeResourcePermission(
			TestPropsValues.getCompanyId(), name, scope, primKey,
			_getRoleId(roleName), actionId);
	}

	private void _setResourcePermissions(
			String name, int scope, String primKey, String roleName,
			String[] actionIds)
		throws Exception {

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), name, scope, primKey,
			_getRoleId(roleName), actionIds);
	}

	private void _setUser(User user) throws Exception {
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		PrincipalThreadLocal.setName(user.getUserId());
	}

	private void _testAddObjectEntry(long objectEntryFolderId, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_objectEntryService.addObjectEntry(
				_group.getGroupId(), _objectDefinition.getObjectDefinitionId(),
				objectEntryFolderId, null,
				HashMapBuilder.<String, Serializable>put(
					"firstName", RandomTestUtil.randomString()
				).build(),
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId(), user.getUserId()));
		}
	}

	private void _testDeleteObjectEntry(ObjectEntry objectEntry, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_objectEntryService.deleteObjectEntry(
				objectEntry.getObjectEntryId());
		}
	}

	private void _testFetchRelatedObjectEntry(String type) throws Exception {
		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, _objectDefinition,
				_objectDefinition,
				ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
				StringUtil.randomId(), type);

		ObjectEntry objectEntry1 = _addObjectEntry(_adminUser);
		ObjectEntry objectEntry2 = _addObjectEntry(_adminUser);

		ObjectRelationshipTestUtil.relateObjectEntries(
			objectEntry1.getObjectEntryId(), objectEntry2.getObjectEntryId(),
			objectRelationship, TestPropsValues.getUserId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_adminUser)) {

			ObjectEntry relatedObjectEntry =
				_objectEntryService.fetchRelatedObjectEntry(
					_group.getGroupId(),
					objectRelationship.getObjectRelationshipId(),
					objectEntry2.getObjectEntryId());

			Assert.assertEquals(
				objectEntry1.getObjectEntryId(),
				relatedObjectEntry.getObjectEntryId());
		}
		finally {
			_objectRelationshipLocalService.deleteObjectRelationship(
				objectRelationship);
		}
	}

	private void _testGetObjectEntries(
			boolean hasPermission, boolean sqlCheckEnabled, String type,
			UnsafeBiFunction<Long, Long, List<ObjectEntry>, PortalException>
				unsafeBiFunction)
		throws Exception {

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, TestPropsValues.getUserId(),
				_objectDefinition.getObjectDefinitionId(),
				_objectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				"relationship", false, type, null);

		ObjectEntry objectEntry = _addObjectEntry(_adminUser);
		ObjectEntry relatedObjectEntry1 = _addObjectEntry(_adminUser);
		ObjectEntry relatedObjectEntry2 = _addObjectEntry(_adminUser);

		ObjectRelationshipTestUtil.relateObjectEntries(
			objectEntry.getObjectEntryId(),
			relatedObjectEntry1.getObjectEntryId(), objectRelationship,
			TestPropsValues.getUserId());

		boolean oneToOne = StringUtil.equals(
			type, ObjectRelationshipConstants.TYPE_ONE_TO_ONE);

		if (!oneToOne) {
			ObjectRelationshipTestUtil.relateObjectEntries(
				objectEntry.getObjectEntryId(),
				relatedObjectEntry2.getObjectEntryId(), objectRelationship,
				TestPropsValues.getUserId());
		}

		Set<ObjectEntry> expectedObjectEntries = new HashSet<>();

		if (hasPermission || !oneToOne) {
			_setResourcePermissions(
				_objectDefinition.getClassName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(relatedObjectEntry1.getObjectEntryId()),
				RoleConstants.USER, new String[] {ActionKeys.VIEW});

			expectedObjectEntries.add(relatedObjectEntry1);
		}

		if (hasPermission && !oneToOne) {
			_setResourcePermissions(
				_objectDefinition.getClassName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(relatedObjectEntry2.getObjectEntryId()),
				RoleConstants.USER, new String[] {ActionKeys.VIEW});

			expectedObjectEntries.add(relatedObjectEntry2);
		}

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.portal.security.permission.internal." +
						"configuration.InlinePermissionConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"sqlCheckEnabled", sqlCheckEnabled
					).build());
			ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertEquals(
				expectedObjectEntries,
				SetUtil.fromList(
					unsafeBiFunction.apply(
						objectRelationship.getObjectRelationshipId(),
						objectEntry.getObjectEntryId())));
		}
		finally {
			_objectRelationshipLocalService.deleteObjectRelationship(
				objectRelationship);
		}
	}

	private void _testGetObjectEntry(ObjectEntry objectEntry, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_objectEntryService.getObjectEntry(objectEntry.getObjectEntryId());
		}
	}

	private void _testGetRelatedObjectEntriesCount(
			int expectedRelatedObjectEntriesCount, String type)
		throws Exception {

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, _objectDefinition,
				_objectDefinition,
				ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
				StringUtil.randomId(), type);

		ObjectEntry objectEntry1 = _addObjectEntry(_adminUser);

		for (int i = 0; i < expectedRelatedObjectEntriesCount; i++) {
			ObjectEntry objectEntry2 = _addObjectEntry(_adminUser);

			ObjectRelationshipTestUtil.relateObjectEntries(
				objectEntry1.getObjectEntryId(),
				objectEntry2.getObjectEntryId(), objectRelationship,
				TestPropsValues.getUserId());
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_adminUser)) {

			Assert.assertEquals(
				expectedRelatedObjectEntriesCount,
				_objectEntryService.getRelatedObjectEntriesCount(
					_group.getGroupId(),
					objectRelationship.getObjectRelationshipId(), null,
					objectEntry1.getObjectEntryId(), true, null));
		}
		finally {
			_objectRelationshipLocalService.deleteObjectRelationship(
				objectRelationship);
		}
	}

	private void _testRestoreObjectEntryFromTrash(User ownerUser, User user)
		throws Exception {

		_setUser(ownerUser);

		ObjectEntry objectEntry = _addObjectEntry(ownerUser);

		objectEntry = _objectEntryLocalService.moveObjectEntryToTrash(
			ownerUser.getUserId(), objectEntry,
			ServiceContextTestUtil.getServiceContext());

		_setUser(user);

		_objectEntryService.restoreObjectEntryFromTrash(
			objectEntry, ServiceContextTestUtil.getServiceContext());
	}

	private void _testUpdateObjectEntry(ObjectEntry objectEntry, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_objectEntryService.updateObjectEntry(
				objectEntry.getObjectEntryId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				Collections.emptyMap(),
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId(), user.getUserId()));
		}
	}

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	private User _adminUser;

	@Inject
	private ConfigurationProvider _configurationProvider;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@DeleteAfterTestRun
	private Group _group;

	private User _guestUser;

	@Inject
	private ListTypeDefinitionLocalService _listTypeDefinitionLocalService;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectEntryService _objectEntryService;

	private ObjectField _objectField;

	@Inject
	private ObjectFieldLocalService _objectFieldLocalService;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	private PermissionChecker _originalPermissionChecker;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	private ObjectDefinition _rootObjectDefinition;
	private Tree _tree;
	private User _user;

	@Inject(type = UserLocalService.class)
	private UserLocalService _userLocalService;

	@Inject
	private UserNotificationEventLocalService _userNotificationLocalService;

}