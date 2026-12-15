/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.kernel.exception.NoSuchFileEntryException;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.test.util.DLTestUtil;
import com.liferay.list.type.entry.util.ListTypeEntryUtil;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.service.ListTypeDefinitionLocalService;
import com.liferay.notification.service.NotificationTemplateLocalService;
import com.liferay.object.constants.ObjectActionNameConstants;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectFilterConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.exception.ObjectFieldBusinessTypeException;
import com.liferay.object.exception.ObjectFieldDBTypeException;
import com.liferay.object.exception.ObjectFieldLabelException;
import com.liferay.object.exception.ObjectFieldListTypeDefinitionIdException;
import com.liferay.object.exception.ObjectFieldLocalizedException;
import com.liferay.object.exception.ObjectFieldNameException;
import com.liferay.object.exception.ObjectFieldReadOnlyConditionExpressionException;
import com.liferay.object.exception.ObjectFieldReadOnlyException;
import com.liferay.object.exception.ObjectFieldRelationshipTypeException;
import com.liferay.object.exception.ObjectFieldRequiredException;
import com.liferay.object.exception.ObjectFieldSettingNameException;
import com.liferay.object.exception.ObjectFieldSettingValueException;
import com.liferay.object.exception.ObjectFieldStateException;
import com.liferay.object.exception.ObjectFieldSystemException;
import com.liferay.object.exception.RequiredObjectFieldException;
import com.liferay.object.field.builder.AggregationObjectFieldBuilder;
import com.liferay.object.field.builder.AssigneeObjectFieldBuilder;
import com.liferay.object.field.builder.AttachmentObjectFieldBuilder;
import com.liferay.object.field.builder.AutoIncrementObjectFieldBuilder;
import com.liferay.object.field.builder.BooleanObjectFieldBuilder;
import com.liferay.object.field.builder.DateObjectFieldBuilder;
import com.liferay.object.field.builder.DateTimeObjectFieldBuilder;
import com.liferay.object.field.builder.EmailAddressObjectFieldBuilder;
import com.liferay.object.field.builder.EncryptedObjectFieldBuilder;
import com.liferay.object.field.builder.FormulaObjectFieldBuilder;
import com.liferay.object.field.builder.IntegerObjectFieldBuilder;
import com.liferay.object.field.builder.LongIntegerObjectFieldBuilder;
import com.liferay.object.field.builder.MultiselectPicklistObjectFieldBuilder;
import com.liferay.object.field.builder.ObjectFieldBuilder;
import com.liferay.object.field.builder.PhoneNumberObjectFieldBuilder;
import com.liferay.object.field.builder.PicklistObjectFieldBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.business.type.ObjectFieldBusinessType;
import com.liferay.object.field.business.type.ObjectFieldBusinessTypeRegistry;
import com.liferay.object.field.setting.builder.ObjectFieldSettingBuilder;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFieldSetting;
import com.liferay.object.model.ObjectFilter;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectFieldSettingLocalService;
import com.liferay.object.service.ObjectFilterLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.test.util.EncryptedObjectFieldTestUtil;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectRelationshipTestUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.db.DBInspector;
import com.liferay.portal.kernel.dao.jdbc.DataAccess;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.DateFormatFactoryUtil;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.SystemProperties;
import com.liferay.portal.kernel.util.TempFileEntryUtil;
import com.liferay.portal.kernel.util.TextFormatter;
import com.liferay.portal.language.override.service.PLOEntryLocalService;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.Serializable;

import java.sql.Connection;

import java.text.DateFormat;

import java.time.LocalDate;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Marco Leo
 * @author Brian Wing Shun Chan
 */
@RunWith(Arquillian.class)
public class ObjectFieldLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_listTypeEntryKey = RandomTestUtil.randomString();

		_listTypeDefinition =
			_listTypeDefinitionLocalService.addListTypeDefinition(
				null, TestPropsValues.getUserId(),
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				false,
				Collections.singletonList(
					ListTypeEntryUtil.createListTypeEntry(_listTypeEntryKey)),
				new ServiceContext());
	}

	@Test
	public void testAddCustomObjectField() throws Exception {
		AssertUtils.assertFailure(
			ObjectFieldBusinessTypeException.class,
			ObjectFieldConstants.BUSINESS_TYPE_AGGREGATION +
				" business type is not indexable",
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					new AggregationObjectFieldBuilder(
					).indexed(
						true
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"a" + RandomTestUtil.randomString()
					).objectFieldSettings(
						Arrays.asList(
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.NAME_FUNCTION
							).value(
								ObjectFieldSettingConstants.VALUE_MAX
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_OBJECT_FIELD_NAME
							).value(
								"integer"
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_OBJECT_RELATIONSHIP_NAME
							).value(
								"oneToManyRelationshipName"
							).build())
					).build())));
		AssertUtils.assertFailure(
			ObjectFieldBusinessTypeException.class,
			ObjectFieldConstants.BUSINESS_TYPE_ENCRYPTED +
				" business type is not indexable",
			() ->
				EncryptedObjectFieldTestUtil.withEncryptedObjectFieldProperties(
					"AES", true,
					EncryptedObjectFieldTestUtil.generateKey("AES"),
					() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
						Arrays.asList(
							new EncryptedObjectFieldBuilder(
							).indexed(
								true
							).labelMap(
								LocalizedMapUtil.getLocalizedMap(
									RandomTestUtil.randomString())
							).name(
								"a" + RandomTestUtil.randomString()
							).build()))));
		AssertUtils.assertFailure(
			ObjectFieldBusinessTypeException.class,
			ObjectFieldConstants.BUSINESS_TYPE_FORMULA +
				" business type is not indexable",
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					new FormulaObjectFieldBuilder(
					).indexed(
						true
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"a" + RandomTestUtil.randomString()
					).objectFieldSettings(
						Arrays.asList(
							new ObjectFieldSettingBuilder(
							).name(
								"script"
							).value(
								"weight + 10"
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								"output"
							).value(
								ObjectFieldConstants.BUSINESS_TYPE_DECIMAL
							).build())
					).build())));

		ObjectDefinition objectDefinition1 =
			ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Collections.singletonList(
					new AssigneeObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"a" + RandomTestUtil.randomString()
					).build()));

		AssertUtils.assertFailure(
			ObjectFieldBusinessTypeException.class,
			"An object definition can only have one assignee field",
			() -> ObjectFieldUtil.addCustomObjectField(
				new AssigneeObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"a" + RandomTestUtil.randomString()
				).objectDefinitionId(
					objectDefinition1.getObjectDefinitionId()
				).userId(
					TestPropsValues.getUserId()
				).build()));

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition1);

		AssertUtils.assertFailure(
			ObjectFieldBusinessTypeException.class,
			"Business type encrypted can only be used in object definitions " +
				"with a default storage type",
			() -> _addCustomObjectDefinitionWithEncryptedObjectField(
				"AES", true, EncryptedObjectFieldTestUtil.generateKey("AES"),
				ObjectDefinitionConstants.STORAGE_TYPE_SALESFORCE));
		AssertUtils.assertFailure(
			ObjectFieldBusinessTypeException.class,
			"Business type encrypted is disabled",
			() -> _addCustomObjectDefinitionWithEncryptedObjectField(
				"", false, "", ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT));
		AssertUtils.assertFailure(
			ObjectFieldBusinessTypeException.class,
			"Encryption algorithm is required for business type encrypted",
			() -> _addCustomObjectDefinitionWithEncryptedObjectField(
				"", true, EncryptedObjectFieldTestUtil.generateKey("AES"),
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT));
		AssertUtils.assertFailure(
			ObjectFieldBusinessTypeException.class,
			"Encryption key is required for business type encrypted",
			() -> _addCustomObjectDefinitionWithEncryptedObjectField(
				"AES", true, "",
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT));
		AssertUtils.assertFailure(
			ObjectFieldBusinessTypeException.class,
			"Salesforce storage type does not support aggregation and " +
				"attachment business types",
			() -> _objectDefinitionLocalService.addCustomObjectDefinition(
				null, TestPropsValues.getUserId(), 0, null, null, false, false,
				true, false, true, false, false, false, false, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.getRandomName(), null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				true, ObjectDefinitionConstants.SCOPE_COMPANY,
				ObjectDefinitionConstants.STORAGE_TYPE_SALESFORCE,
				Collections.emptyList(),
				Arrays.asList(
					new AggregationObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"a" + RandomTestUtil.randomString()
					).objectFieldSettings(
						Arrays.asList(
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.NAME_FUNCTION
							).value(
								"MAX"
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_OBJECT_FIELD_NAME
							).value(
								"integer"
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_OBJECT_RELATIONSHIP_NAME
							).value(
								"oneToManyRelationshipName"
							).build())
					).build()),
				Collections.emptyList(), new ServiceContext()));
		AssertUtils.assertFailure(
			ObjectFieldBusinessTypeException.class,
			"Salesforce storage type does not support aggregation and " +
				"attachment business types",
			() -> _objectDefinitionLocalService.addCustomObjectDefinition(
				null, TestPropsValues.getUserId(), 0, null, null, false, false,
				true, false, true, false, false, false, false, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.getRandomName(), null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				true, ObjectDefinitionConstants.SCOPE_COMPANY,
				ObjectDefinitionConstants.STORAGE_TYPE_SALESFORCE,
				Collections.emptyList(),
				Arrays.asList(
					new AttachmentObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).listTypeDefinitionId(
						_listTypeDefinition.getListTypeDefinitionId()
					).name(
						"a" + RandomTestUtil.randomString()
					).build()),
				Collections.emptyList(), new ServiceContext()));
		AssertUtils.assertFailure(
			ObjectFieldListTypeDefinitionIdException.class,
			"List type definition ID is 0",
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					new MultiselectPicklistObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"a" + RandomTestUtil.randomString()
					).build())));
		AssertUtils.assertFailure(
			ObjectFieldLocalizedException.class,
			StringBundler.concat(
				"Only Attachment,Boolean,Date,DateTime,Decimal,Integer,",
				"Location,LongInteger,LongText,MultiselectPicklist,Picklist,",
				"PrecisionDecimal,RichText and Text business types support ",
				"localization"),
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					new AutoIncrementObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"a" + RandomTestUtil.randomString()
					).localized(
						true
					).build())));

		ObjectDefinition objectDefinition2 =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();
		ObjectDefinition objectDefinition3 =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		String objectRelationshipName = "a" + RandomTestUtil.randomString();

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, TestPropsValues.getUserId(),
				objectDefinition2.getObjectDefinitionId(),
				objectDefinition3.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				objectRelationshipName, false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		AssertUtils.assertFailure(
			ObjectFieldNameException.MustNotBeEqualToObjectRelationshipName.
				class,
			StringBundler.concat(
				"There is already an object relationship with this name in ",
				"the object definition \"", objectDefinition2.getShortName(),
				".\" Object fields and object relationships cannot have the ",
				"same name."),
			() -> _addCustomObjectField(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					objectRelationshipName
				).objectDefinitionId(
					objectDefinition2.getObjectDefinitionId()
				).build()));
		AssertUtils.assertFailure(
			ObjectFieldNameException.MustNotBeEqualToObjectRelationshipName.
				class,
			StringBundler.concat(
				"There is already an object relationship with this name in ",
				"the object definition \"", objectDefinition2.getShortName(),
				".\" Object fields and object relationships cannot have the ",
				"same name."),
			() -> _addCustomObjectField(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					objectRelationshipName
				).objectDefinitionId(
					objectDefinition3.getObjectDefinitionId()
				).build()));

		ObjectFilter objectFilter =
			_objectFilterLocalService.createObjectFilter(0L);

		objectFilter.setFilterBy(RandomTestUtil.randomString());
		objectFilter.setFilterType(ObjectFilterConstants.TYPE_EQUALS);
		objectFilter.setJSON(
			JSONUtil.put(
				ObjectFilterConstants.TYPE_EQUALS, RandomTestUtil.randomInt()
			).toString());

		Assert.assertNotNull(
			_addCustomObjectField(
				new AggregationObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"a" + RandomTestUtil.randomString()
				).objectDefinitionId(
					objectDefinition2.getObjectDefinitionId()
				).objectFieldSettings(
					Arrays.asList(
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_FILTERS
						).objectFilters(
							Arrays.asList(objectFilter)
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_FUNCTION
						).value(
							ObjectFieldSettingConstants.VALUE_MAX
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_OBJECT_FIELD_NAME
						).value(
							"a" + RandomTestUtil.randomString()
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.
								NAME_OBJECT_RELATIONSHIP_NAME
						).value(
							objectRelationshipName
						).build())
				).build()));

		_objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship);

		objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, TestPropsValues.getUserId(),
				objectDefinition2.getObjectDefinitionId(),
				objectDefinition3.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				objectRelationshipName, false,
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY, null);

		AssertUtils.assertFailure(
			ObjectFieldNameException.MustNotBeEqualToObjectRelationshipName.
				class,
			StringBundler.concat(
				"There is already an object relationship with this name in ",
				"the object definition \"", objectDefinition2.getShortName(),
				".\" Object fields and object relationships cannot have the ",
				"same name."),
			() -> _addCustomObjectField(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					objectRelationshipName
				).objectDefinitionId(
					objectDefinition2.getObjectDefinitionId()
				).build()));
		AssertUtils.assertFailure(
			ObjectFieldNameException.MustNotBeEqualToObjectRelationshipName.
				class,
			StringBundler.concat(
				"There is already an object relationship with this name in ",
				"the object definition \"", objectDefinition2.getShortName(),
				".\" Object fields and object relationships cannot have the ",
				"same name."),
			() -> _addCustomObjectField(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					objectRelationshipName
				).objectDefinitionId(
					objectDefinition3.getObjectDefinitionId()
				).build()));

		_objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship);

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition2);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition3);

		String[] reservedNames = {
			"actions", "companyId", "createDate", "creator", "dateCreated",
			"dateModified", "externalReferenceCode", "groupId", "id",
			"keywords", "lastPublishDate", "modifiedDate", "statusByUserId",
			"statusByUserName", "statusDate", "taxonomycategoryids", "userId",
			"userName"
		};

		for (String reservedName : reservedNames) {
			AssertUtils.assertFailure(
				ObjectFieldNameException.MustNotBeReserved.class,
				"Reserved name " + reservedName,
				() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
					Arrays.asList(
						new TextObjectFieldBuilder(
						).labelMap(
							LocalizedMapUtil.getLocalizedMap(
								RandomTestUtil.randomString())
						).name(
							reservedName
						).build())));
		}

		AssertUtils.assertFailure(
			ObjectFieldSettingNameException.NotAllowedNames.class,
			String.format(
				"The settings %s are not allowed for object field upload",
				StringUtil.merge(
					SetUtil.fromArray(
						ObjectFieldSettingConstants.NAME_SHOW_FILES_IN_LIBRARY,
						ObjectFieldSettingConstants.NAME_STORAGE_DEPOT_GROUP,
						ObjectFieldSettingConstants.
							NAME_STORAGE_DL_FOLDER_PATH),
					StringPool.COMMA_AND_SPACE)),
			() -> _addCustomObjectDefinitionWithAttachmentObjectField(
				ObjectFieldSettingConstants.VALUE_CMS_BASIC_DOCUMENT));
		AssertUtils.assertFailure(
			ObjectFieldSettingNameException.NotAllowedNames.class,
			String.format(
				"The settings %s are not allowed for object field upload",
				StringUtil.merge(
					SetUtil.fromArray(
						ObjectFieldSettingConstants.NAME_SHOW_FILES_IN_LIBRARY,
						ObjectFieldSettingConstants.NAME_STORAGE_DEPOT_GROUP,
						ObjectFieldSettingConstants.
							NAME_STORAGE_DL_FOLDER_PATH),
					StringPool.COMMA_AND_SPACE)),
			() -> _addCustomObjectDefinitionWithAttachmentObjectField(
				ObjectFieldSettingConstants.VALUE_DOCS_AND_MEDIA));
		AssertUtils.assertFailure(
			ObjectFieldSettingNameException.NotAllowedNames.class,
			String.format(
				"The settings %s are not allowed for object field upload",
				ObjectFieldSettingConstants.NAME_STORAGE_DEPOT_GROUP),
			() -> _addCustomObjectDefinitionWithAttachmentObjectField(
				ObjectFieldSettingConstants.
					VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA));
		AssertUtils.assertFailure(
			ObjectFieldSettingNameException.NotAllowedNames.class,
			"The settings anySetting are not allowed for object field text",
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"text"
					).objectFieldSettings(
						Arrays.asList(
							new ObjectFieldSettingBuilder(
							).name(
								"anySetting"
							).value(
								"10"
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.NAME_SHOW_COUNTER
							).value(
								"true"
							).build())
					).build())));
		AssertUtils.assertFailure(
			ObjectFieldSettingNameException.NotAllowedNames.class,
			"The settings maxLength are not allowed for object field text",
			() -> _addCustomObjectDefinitionWithTextObjectField(
				RandomTestUtil.randomString(), null, null));
		AssertUtils.assertFailure(
			ObjectFieldSettingNameException.NotAllowedNames.class,
			"The settings maxLength are not allowed for object field text",
			() -> _addCustomObjectDefinitionWithTextObjectField(
				"10", "false", null));
		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.ExceedsMaxLength.class,
			"The setting \"prefix\" exceeds the maximum length of 50",
			() -> _addCustomObjectDefinitionWithAutoIncrementObjectField(
				RandomTestUtil.randomString(), RandomTestUtil.randomString(51),
				null, false, StringPool.BLANK));
		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.ExceedsMaxLength.class,
			"The setting \"suffix\" exceeds the maximum length of 50",
			() -> _addCustomObjectDefinitionWithAutoIncrementObjectField(
				RandomTestUtil.randomString(), StringPool.BLANK, null, false,
				RandomTestUtil.randomString(51)));

		String defaultValue = RandomTestUtil.randomString();

		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.InvalidValue.class,
			StringBundler.concat(
				"The value ", defaultValue,
				" of setting \"defaultValue\" is invalid for object field ",
				"\"boolean\""),
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Collections.singletonList(
					new BooleanObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"boolean"
					).objectFieldSettings(
						Arrays.asList(
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
							).value(
								defaultValue
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_DEFAULT_VALUE_TYPE
							).value(
								ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
							).build())
					).build())));
		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.InvalidValue.class,
			StringBundler.concat(
				"The value ", defaultValue,
				" of setting \"defaultValue\" is invalid for object field ",
				"\"picklist\""),
			() -> _addCustomObjectDefinitionWithPicklistObjectField(
				defaultValue, ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE,
				false, false));

		long initialValue = RandomTestUtil.randomLong(Long.MIN_VALUE, 0);

		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.InvalidValue.class,
			StringBundler.concat(
				"The value ", initialValue,
				" of setting \"initialValue\" is invalid for object field ",
				"\"autoIncrement\""),
			() -> _addCustomObjectDefinitionWithAutoIncrementObjectField(
				String.valueOf(initialValue), null, null, false,
				StringPool.BLANK));

		Group group = GroupTestUtil.addGroup();

		String groupExternalReferenceCode = group.getExternalReferenceCode();

		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.InvalidValue.class,
			String.format(
				"The value %s of setting \"%s\" is invalid for object field " +
					"\"upload\"",
				groupExternalReferenceCode,
				ObjectFieldSettingConstants.NAME_STORAGE_DEPOT_GROUP),
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Collections.singletonList(
					new AttachmentObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"upload"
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
								ObjectFieldSettingConstants.
									VALUE_USER_COMPUTER_TO_CMS_BASIC_DOCUMENT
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
								StringPool.TRUE
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_STORAGE_DEPOT_GROUP
							).value(
								groupExternalReferenceCode
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_STORAGE_DL_FOLDER_PATH
							).value(
								RandomTestUtil.randomString()
							).build())
					).build())));

		String uniqueValues = RandomTestUtil.randomString();

		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.InvalidValue.class,
			StringBundler.concat(
				"The value ", uniqueValues,
				" of setting \"uniqueValues\" is invalid for object field ",
				"\"text\""),
			() -> _addCustomObjectDefinitionWithTextObjectField(
				null, null, uniqueValues));

		_assertFailureObjectFieldSettingInvalidDefaultValueType(
			ObjectFieldConstants.BUSINESS_TYPE_DECIMAL);
		_assertFailureObjectFieldSettingInvalidDefaultValueType(
			ObjectFieldConstants.BUSINESS_TYPE_INTEGER);
		_assertFailureObjectFieldSettingInvalidDefaultValueType(
			ObjectFieldConstants.BUSINESS_TYPE_LONG_INTEGER);
		_assertFailureObjectFieldSettingInvalidDefaultValueType(
			ObjectFieldConstants.BUSINESS_TYPE_LONG_TEXT);
		_assertFailureObjectFieldSettingInvalidDefaultValueType(
			ObjectFieldConstants.BUSINESS_TYPE_PICKLIST);
		_assertFailureObjectFieldSettingInvalidDefaultValueType(
			ObjectFieldConstants.BUSINESS_TYPE_PRECISION_DECIMAL);
		_assertFailureObjectFieldSettingInvalidDefaultValueType(
			ObjectFieldConstants.BUSINESS_TYPE_RICH_TEXT);
		_assertFailureObjectFieldSettingInvalidDefaultValueType(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT);

		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.InvalidValue.class,
			"The value LPS@ of setting \"prefix\" is invalid for object " +
				"field \"autoIncrement\"",
			() -> _addCustomObjectDefinitionWithAutoIncrementObjectField(
				RandomTestUtil.randomString(), "LPS@", null, false, null));
		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.InvalidValue.class,
			"The value ^private of setting \"suffix\" is invalid for object " +
				"field \"autoIncrement\"",
			() -> _addCustomObjectDefinitionWithAutoIncrementObjectField(
				RandomTestUtil.randomString(), null, null, false, "^private"));
		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.MissingRequiredValues.class,
			"The settings \"acceptedFileExtensions, fileSource, " +
				"maximumFileSize\" are required for object field \"upload\"",
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					new AttachmentObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"upload"
					).build())));
		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.MissingRequiredValues.class,
			"The settings \"defaultValue, defaultValueType\" are required " +
				"for object field \"picklist\"",
			() -> _addCustomObjectDefinitionWithPicklistObjectField(
				null, null, true, true));
		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.MissingRequiredValues.class,
			"The settings \"initialValue\" are required for object field " +
				"\"autoIncrement\"",
			() -> _addCustomObjectDefinitionWithAutoIncrementObjectField(
				StringPool.BLANK, null, null, false, null));
		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.MissingRequiredValues.class,
			"The settings \"maxLength\" are required for object field \"text\"",
			() -> _addCustomObjectDefinitionWithTextObjectField(
				null, "true", null));
		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.MissingRequiredValues.class,
			"The settings \"storageDLFolderPath\" are required for object " +
				"field \"upload\"",
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Collections.singletonList(
					new AttachmentObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"upload"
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
								StringPool.TRUE
							).build(),
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_STORAGE_DL_FOLDER_PATH
							).value(
								StringPool.BLANK
							).build())
					).build())));
		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.MissingRequiredValues.class,
			"The settings \"timeStorage\" are required for object field " +
				"\"datetime\"",
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Collections.singletonList(
					new DateTimeObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"datetime"
					).build())));
		AssertUtils.assertFailure(
			ObjectFieldReadOnlyException.class, null,
			() -> _addCustomObjectDefinitionWithAutoIncrementObjectField(
				"0123", null, ObjectFieldConstants.READ_ONLY_TRUE, false,
				null));
		AssertUtils.assertFailure(
			ObjectFieldRequiredException.class, null,
			() -> _addCustomObjectDefinitionWithAutoIncrementObjectField(
				"0123", null, ObjectFieldConstants.READ_ONLY_FALSE, true,
				null));
		AssertUtils.assertFailure(
			ObjectFieldStateException.class,
			"Object field must be required when the state is true",
			() -> _addCustomObjectDefinitionWithPicklistObjectField(
				_listTypeEntryKey,
				ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE, false, true));

		_testAddCustomObjectFieldReadOnly();
		_testAddCustomObjectFieldWithDescription();
		_testAddCustomObjectFieldWithPriority();
	}

	@Test
	public void testAddOrUpdateCustomObjectField() throws Exception {
		ObjectFieldBuilder objectFieldBuilder =
			new LongIntegerObjectFieldBuilder();

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					objectFieldBuilder.userId(
						TestPropsValues.getUserId()
					).indexedAsKeyword(
						true
					).indexedLanguageId(
						StringPool.BLANK
					).labelMap(
						LocalizedMapUtil.getLocalizedMap("able")
					).name(
						"able"
					).build()));

		ObjectField objectField1 = _objectFieldLocalService.fetchObjectField(
			objectDefinition.getObjectDefinitionId(), "able");

		Assert.assertEquals("able_", objectField1.getDBColumnName());
		Assert.assertEquals(
			ObjectFieldConstants.DB_TYPE_LONG, objectField1.getDBType());
		Assert.assertFalse(objectField1.isIndexed());
		Assert.assertTrue(objectField1.isIndexedAsKeyword());
		Assert.assertEquals("", objectField1.getIndexedLanguageId());
		Assert.assertEquals(
			LocalizedMapUtil.getLocalizedMap("able"),
			objectField1.getLabelMap());
		Assert.assertEquals("able", objectField1.getName());
		Assert.assertFalse(objectField1.isRequired());

		_testAddOrUpdateCustomObjectField(
			objectFieldBuilder.dbColumnName(
				objectField1.getDBColumnName()
			).objectFieldId(
				objectField1.getObjectFieldId()
			).externalReferenceCode(
				objectField1.getExternalReferenceCode()
			).build());

		_testAddOrUpdateCustomObjectField(
			objectFieldBuilder.businessType(
				ObjectFieldConstants.BUSINESS_TYPE_PICKLIST
			).dbType(
				ObjectFieldConstants.DB_TYPE_STRING
			).indexedAsKeyword(
				false
			).listTypeDefinitionId(
				_listTypeDefinition.getListTypeDefinitionId()
			).build());

		_testAddOrUpdateCustomObjectField(
			objectFieldBuilder.objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
					).value(
						_listTypeEntryKey
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
					).value(
						ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
					).build())
			).required(
				true
			).state(
				true
			).build());

		_testAddOrUpdateCustomObjectField(
			objectFieldBuilder.businessType(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT
			).dbColumnName(
				"baker_"
			).indexed(
				true
			).indexedLanguageId(
				LanguageUtil.getLanguageId(LocaleUtil.getDefault())
			).labelMap(
				LocalizedMapUtil.getLocalizedMap("baker")
			).listTypeDefinitionId(
				0
			).name(
				"baker"
			).objectFieldSettings(
				Collections.emptyList()
			).state(
				false
			).build());

		_objectDefinitionLocalService.publishCustomObjectDefinition(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId());

		objectField1 = _addOrUpdateCustomObjectField(
			objectFieldBuilder.businessType(
				ObjectFieldConstants.BUSINESS_TYPE_INTEGER
			).dbType(
				ObjectFieldConstants.DB_TYPE_INTEGER
			).indexed(
				false
			).indexedAsKeyword(
				true
			).indexedLanguageId(
				StringPool.BLANK
			).labelMap(
				LocalizedMapUtil.getLocalizedMap("charlie")
			).name(
				"charlie"
			).build());

		Assert.assertEquals("baker_", objectField1.getDBColumnName());
		Assert.assertEquals(
			ObjectFieldConstants.DB_TYPE_STRING, objectField1.getDBType());
		Assert.assertFalse(objectField1.isIndexed());
		Assert.assertTrue(objectField1.isIndexedAsKeyword());
		Assert.assertEquals(
			StringPool.BLANK, objectField1.getIndexedLanguageId());
		Assert.assertEquals(
			objectField1.getLabelMap(),
			LocalizedMapUtil.getLocalizedMap("charlie"));
		Assert.assertEquals("baker", objectField1.getName());
		Assert.assertTrue(objectField1.isRequired());

		// Object field business type assignee

		objectField1 = ObjectFieldUtil.addCustomObjectField(
			new AssigneeObjectFieldBuilder(
			).labelMap(
				RandomTestUtil.randomLocaleStringMap()
			).name(
				"assignee"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).userId(
				TestPropsValues.getUserId()
			).build());

		Assert.assertNotNull(
			_notificationTemplateLocalService.
				fetchNotificationTemplateByExternalReferenceCode(
					objectField1.getExternalReferenceCode() +
						"_ASSIGNEE_NOTIFICATION_TEMPLATE",
					objectField1.getCompanyId()));

		Assert.assertNotNull(
			_objectActionLocalService.fetchObjectAction(
				objectDefinition.getObjectDefinitionId(),
				ObjectActionNameConstants.NAME_ASSIGN_TO_ME));
		Assert.assertNotNull(
			_objectActionLocalService.fetchObjectAction(
				objectDefinition.getObjectDefinitionId(),
				ObjectActionNameConstants.NAME_NOTIFY_ASSIGNEE_ON_AFTER_ADD));
		Assert.assertNotNull(
			_objectActionLocalService.fetchObjectAction(
				objectDefinition.getObjectDefinitionId(),
				ObjectActionNameConstants.
					NAME_NOTIFY_ASSIGNEE_ON_AFTER_UPDATE));

		objectField1.setBusinessType(ObjectFieldConstants.BUSINESS_TYPE_TEXT);

		objectField1 = _objectFieldLocalService.updateObjectField(objectField1);

		Assert.assertNull(
			_notificationTemplateLocalService.
				fetchNotificationTemplateByExternalReferenceCode(
					objectField1.getExternalReferenceCode() +
						"_ASSIGNEE_NOTIFICATION_TEMPLATE",
					objectField1.getCompanyId()));

		Assert.assertNull(
			_objectActionLocalService.fetchObjectAction(
				objectDefinition.getObjectDefinitionId(),
				ObjectActionNameConstants.NAME_ASSIGN_TO_ME));
		Assert.assertNull(
			_objectActionLocalService.fetchObjectAction(
				objectDefinition.getObjectDefinitionId(),
				ObjectActionNameConstants.NAME_NOTIFY_ASSIGNEE_ON_AFTER_ADD));
		Assert.assertNull(
			_objectActionLocalService.fetchObjectAction(
				objectDefinition.getObjectDefinitionId(),
				ObjectActionNameConstants.
					NAME_NOTIFY_ASSIGNEE_ON_AFTER_UPDATE));

		// Object field indexed language id

		objectField1 = _addCustomObjectField(
			new TextObjectFieldBuilder(
			).indexed(
				false
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).build());

		Assert.assertEquals(
			StringPool.BLANK, objectField1.getIndexedLanguageId());

		objectField1.setIndexed(true);

		objectField1 = _addOrUpdateCustomObjectField(objectField1);

		Assert.assertEquals(
			LanguageUtil.getLanguageId(LocaleUtil.getDefault()),
			objectField1.getIndexedLanguageId());

		// Object field label needs to be replicated when there is an update
		// with another default language

		Locale defaultLocale = LocaleUtil.getDefault();

		LocaleUtil.setDefault(
			LocaleUtil.GERMANY.getLanguage(), LocaleUtil.GERMANY.getCountry(),
			LocaleUtil.GERMANY.getVariant());

		objectField1 = _addOrUpdateCustomObjectField(
			objectField1, objectField1.getObjectFieldSettings());

		Map<Locale, String> labelMap = objectField1.getLabelMap();

		Assert.assertEquals(
			labelMap.get(LocaleUtil.GERMANY), labelMap.get(LocaleUtil.US));

		LocaleUtil.setDefault(
			defaultLocale.getLanguage(), defaultLocale.getCountry(),
			defaultLocale.getVariant());

		// Object field read only

		objectDefinition = ObjectDefinitionTestUtil.addCustomObjectDefinition(
			Collections.emptyList());

		objectField1 = _addCustomObjectField(
			_getReadOnlyTextObjectField(
				objectDefinition.getObjectDefinitionId(), null, null));

		ObjectField finalObjectField1 = objectField1;

		AssertUtils.assertFailure(
			ObjectFieldReadOnlyConditionExpressionException.class,
			"Read only condition expression is required",
			() -> _updateReadOnlyObjectField(
				finalObjectField1, ObjectFieldConstants.READ_ONLY_CONDITIONAL,
				null));

		String invalidDDMScript = RandomTestUtil.randomString() + "()";

		AssertUtils.assertFailure(
			ObjectFieldReadOnlyConditionExpressionException.class,
			"Syntax error in: " + invalidDDMScript,
			() -> _updateReadOnlyObjectField(
				finalObjectField1, ObjectFieldConstants.READ_ONLY_CONDITIONAL,
				invalidDDMScript));

		String invalidReadOnly = RandomTestUtil.randomString();

		AssertUtils.assertFailure(
			ObjectFieldReadOnlyException.class,
			"Unknown read only: " + invalidReadOnly,
			() -> _updateReadOnlyObjectField(
				finalObjectField1, invalidReadOnly, null));

		ObjectDefinition relatedObjectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					_getIntegerObjectField(0, Collections.emptyList())));

		_objectRelationshipLocalService.addObjectRelationship(
			null, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			relatedObjectDefinition.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			"oneToManyRelationshipName", false,
			ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		_assertReadOnly(
			invalidDDMScript, invalidReadOnly,
			_addReadOnlyAggregationObjectField(
				objectDefinition.getObjectDefinitionId(), null, null));
		_assertReadOnly(
			invalidDDMScript, invalidReadOnly,
			_addReadOnlyFormulaObjectField(
				objectDefinition.getObjectDefinitionId(), null, null));

		// Object field relationship

		relatedObjectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, TestPropsValues.getUserId(),
				objectDefinition.getObjectDefinitionId(),
				relatedObjectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				"relationship", false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		ObjectField relationshipObjectField =
			_objectFieldLocalService.fetchObjectField(
				relatedObjectDefinition.getObjectDefinitionId(),
				"r_relationship_" + objectDefinition.getPKObjectFieldName());

		long relationshipObjectFieldId =
			relationshipObjectField.getObjectFieldId();

		relationshipObjectField = _addOrUpdateCustomObjectField(
			relationshipObjectField,
			Arrays.asList(
				_objectFieldSettingLocalService.fetchObjectFieldSetting(
					relationshipObjectFieldId,
					ObjectFieldSettingConstants.
						NAME_OBJECT_DEFINITION_1_SHORT_NAME),
				_objectFieldSettingLocalService.fetchObjectFieldSetting(
					relationshipObjectFieldId,
					ObjectFieldSettingConstants.
						NAME_OBJECT_RELATIONSHIP_ERC_OBJECT_FIELD_NAME)));

		String relationshipObjectFieldDBColumnName =
			relationshipObjectField.getDBColumnName();

		Assert.assertNotEquals(
			StringPool.UNDERLINE,
			relationshipObjectFieldDBColumnName.charAt(
				relationshipObjectFieldDBColumnName.length() - 1));

		AssertUtils.assertFailure(
			ObjectFieldRelationshipTypeException.class,
			"Object field relationship name and DB type cannot be changed",
			() -> _addOrUpdateCustomObjectField(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"able"
				).objectFieldId(
					relationshipObjectFieldId
				).build()));

		_objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship);

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
		_objectDefinitionLocalService.deleteObjectDefinition(
			relatedObjectDefinition);

		// Object field required

		objectDefinition = ObjectDefinitionTestUtil.addCustomObjectDefinition();

		ObjectField objectField3 = _addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).required(
				true
			).build());

		Assert.assertTrue(objectField3.isRequired());

		_objectDefinitionLocalService.publishCustomObjectDefinition(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId());

		objectField3.setRequired(false);

		objectField3 = _addOrUpdateCustomObjectField(objectField3);

		Assert.assertFalse(objectField3.isRequired());

		objectField3.setRequired(true);

		ObjectField finalObjectField2 = objectField3;

		AssertUtils.assertFailure(
			ObjectFieldRequiredException.class, null,
			() -> _addOrUpdateCustomObjectField(finalObjectField2));

		_testAddOrUpdateCustomObjectFieldWithUnmodifiableSystemObjectDefinition();
	}

	@Test
	public void testAddOrUpdateSystemObjectField() throws Exception {
		ObjectDefinition modifiableSystemObjectDefinition =
			ObjectDefinitionTestUtil.addModifiableSystemObjectDefinition(
				TestPropsValues.getUserId(), null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.
					getRandomModifiableSystemObjectDefinitionName(),
				null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionConstants.SCOPE_SITE, null, 1,
				Collections.emptyList());

		Map<Locale, String> descriptionMap = LocalizedMapUtil.getLocalizedMap(
			RandomTestUtil.randomString());

		ObjectField systemObjectField = _addOrUpdateSystemObjectField(
			null, modifiableSystemObjectDefinition.getObjectDefinitionId(),
			ObjectFieldConstants.BUSINESS_TYPE_TEXT, null, null,
			ObjectFieldConstants.DB_TYPE_STRING, descriptionMap, false, false,
			LocalizedMapUtil.getLocalizedMap("Able"), false, "able", false);

		Assert.assertEquals(
			descriptionMap, systemObjectField.getDescriptionMap());

		_assertSystemObjectField(
			"able_", false, false, LocalizedMapUtil.getLocalizedMap("Able"),
			false, systemObjectField);
		_assertSystemObjectField(
			"able_", true, true, LocalizedMapUtil.getLocalizedMap("Baker"),
			true,
			_addOrUpdateSystemObjectField(
				systemObjectField.getExternalReferenceCode(),
				modifiableSystemObjectDefinition.getObjectDefinitionId(),
				ObjectFieldConstants.BUSINESS_TYPE_TEXT, null, null,
				ObjectFieldConstants.DB_TYPE_STRING, null, true, true,
				LocalizedMapUtil.getLocalizedMap("Baker"), false, "able",
				true));

		ObjectField localizedSystemObjectField = _addOrUpdateSystemObjectField(
			null, modifiableSystemObjectDefinition.getObjectDefinitionId(),
			ObjectFieldConstants.BUSINESS_TYPE_TEXT, null, null,
			ObjectFieldConstants.DB_TYPE_STRING, null, false, false,
			LocalizedMapUtil.getLocalizedMap("Charlie"), true, "charlie",
			false);

		Assert.assertTrue(localizedSystemObjectField.isLocalized());

		_objectDefinitionLocalService.publishSystemObjectDefinition(
			TestPropsValues.getUserId(),
			modifiableSystemObjectDefinition.getObjectDefinitionId());

		// Requests from forbidden bundles can only update the label

		String liferayMode = SystemProperties.get("liferay.mode");

		SystemProperties.clear("liferay.mode");

		try {
			_assertSystemObjectField(
				"able_", true, false, LocalizedMapUtil.getLocalizedMap("Dog"),
				true,
				_addOrUpdateSystemObjectField(
					systemObjectField.getExternalReferenceCode(),
					modifiableSystemObjectDefinition.getObjectDefinitionId(),
					ObjectFieldConstants.BUSINESS_TYPE_TEXT, null, null,
					ObjectFieldConstants.DB_TYPE_STRING, null, false, false,
					LocalizedMapUtil.getLocalizedMap("Dog"), false, "able",
					false));
		}
		finally {
			SystemProperties.set("liferay.mode", liferayMode);
		}

		_objectDefinitionLocalService.deleteObjectDefinition(
			modifiableSystemObjectDefinition.getObjectDefinitionId());

		_testAddOrUpdateSystemObjectFieldWithUnmodifiableSystemObjectDefinition();
	}

	@Test
	public void testAddSystemObjectField() throws Exception {
		List<ObjectFieldBusinessType> objectFieldBusinessTypes =
			_objectFieldBusinessTypeRegistry.getObjectFieldBusinessTypes();

		for (ObjectFieldBusinessType objectFieldBusinessType :
				objectFieldBusinessTypes) {

			if (Objects.equals(
					objectFieldBusinessType.getName(),
					ObjectFieldConstants.BUSINESS_TYPE_ASSIGNEE) ||
				Objects.equals(
					objectFieldBusinessType.getName(),
					ObjectFieldConstants.BUSINESS_TYPE_ENCRYPTED) ||
				Objects.equals(
					objectFieldBusinessType.getName(),
					ObjectFieldConstants.BUSINESS_TYPE_MULTISELECT_PICKLIST) ||
				Objects.equals(
					objectFieldBusinessType.getName(),
					ObjectFieldConstants.BUSINESS_TYPE_PICKLIST)) {

				continue;
			}

			_addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					objectFieldBusinessType.getName(), StringPool.BLANK, "Able",
					"able"));
		}

		AssertUtils.assertFailure(
			ObjectFieldBusinessTypeException.class,
			"Invalid business type businessType",
			() -> _addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					"businessType", StringPool.BLANK, "Able", "able")));

		for (String dbType :
				_objectFieldBusinessTypeRegistry.getObjectFieldDBTypes()) {

			_addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					StringPool.BLANK, dbType, "Able", "able"));
		}

		AssertUtils.assertFailure(
			ObjectFieldDBTypeException.class, "Blob type is not indexable",
			() -> _addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					0, ObjectFieldConstants.BUSINESS_TYPE_LARGE_FILE, null,
					ObjectFieldConstants.DB_TYPE_BLOB, true, false, "", "",
					"able", false, true)));

		String errorMessage =
			"Indexed language ID can only be applied with type \"Clob\" or " +
				"\"String\" that is not indexed as a keyword";

		AssertUtils.assertFailure(
			ObjectFieldDBTypeException.class, errorMessage,
			() -> _addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					0, ObjectFieldConstants.BUSINESS_TYPE_LONG_INTEGER, null,
					ObjectFieldConstants.DB_TYPE_LONG, true, false, "en_US", "",
					"able", false, true)));
		AssertUtils.assertFailure(
			ObjectFieldDBTypeException.class, errorMessage,
			() -> _addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					0, ObjectFieldConstants.BUSINESS_TYPE_LONG_INTEGER, null,
					ObjectFieldConstants.DB_TYPE_LONG, true, true, "en_US", "",
					"able", false, true)));
		AssertUtils.assertFailure(
			ObjectFieldDBTypeException.class, errorMessage,
			() -> _addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT, null,
					ObjectFieldConstants.DB_TYPE_STRING, true, true, "en_US",
					"", 0, "able", Collections.emptyList(),
					ObjectFieldConstants.READ_ONLY_FALSE, null, false, true)));

		AssertUtils.assertFailure(
			ObjectFieldDBTypeException.class, "Invalid DB type STRING",
			() -> _addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					StringPool.BLANK, "STRING", "Able", "able")));
		AssertUtils.assertFailure(
			ObjectFieldLabelException.class,
			"Label is null for locale " + LocaleUtil.US.getDisplayName(),
			() -> _addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING, "", "able")));

		_addUnmodifiableSystemObjectDefinition(
			ObjectFieldUtil.createObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT,
				ObjectFieldConstants.DB_TYPE_STRING, " able "));
		_addUnmodifiableSystemObjectDefinition(
			ObjectFieldUtil.createObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT,
				ObjectFieldConstants.DB_TYPE_STRING,
				"a123456789a123456789a123456789a1234567891"));

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, "Able", "able")));

		AssertUtils.assertFailure(
			ObjectFieldNameException.MustBeLessThan41Characters.class,
			"Name must be less than 41 characters",
			() -> _addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING,
					"a123456789a123456789a123456789a12345678912")));
		AssertUtils.assertFailure(
			ObjectFieldNameException.MustBeginWithLowerCaseLetter.class,
			"The first character of a name must be a lower case letter",
			() -> _addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING, "Able")));
		AssertUtils.assertFailure(
			ObjectFieldNameException.MustNotBeDuplicate.class,
			"Duplicate name able",
			() -> _addSystemObjectField(
				objectDefinition.getObjectDefinitionId(), "able", null));
		AssertUtils.assertFailure(
			ObjectFieldNameException.MustNotBeNull.class, "Name is null",
			() -> _addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING, "Able", "")));

		String objectDefinitionName = ObjectDefinitionTestUtil.getRandomName();

		String pkObjectFieldName = TextFormatter.format(
			objectDefinitionName + "Id", TextFormatter.I);

		AssertUtils.assertFailure(
			ObjectFieldNameException.MustNotBeReserved.class,
			"Reserved name " + pkObjectFieldName,
			() -> _addUnmodifiableSystemObjectDefinition(
				objectDefinitionName,
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING, pkObjectFieldName)));

		AssertUtils.assertFailure(
			ObjectFieldNameException.MustOnlyContainLettersAndDigits.class,
			"Name must only contain letters and digits",
			() -> _addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING, "abl e")));
		AssertUtils.assertFailure(
			ObjectFieldNameException.MustOnlyContainLettersAndDigits.class,
			"Name must only contain letters and digits",
			() -> _addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING, "abl-e")));

		ObjectDefinition modifiableSystemObjectDefinition =
			ObjectDefinitionTestUtil.addModifiableSystemObjectDefinition(
				TestPropsValues.getUserId(), null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.
					getRandomModifiableSystemObjectDefinitionName(),
				null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionConstants.SCOPE_SITE, null, 1,
				Collections.emptyList());

		AssertUtils.assertFailure(
			ObjectFieldSystemException.class, false,
			"Only allowed bundles can add system object fields",
			() -> _addSystemObjectField(
				modifiableSystemObjectDefinition.getObjectDefinitionId(),
				"able", Collections.emptyList()));

		_objectDefinitionLocalService.deleteObjectDefinition(
			modifiableSystemObjectDefinition);
	}

	@Test
	public void testDeleteObjectField() throws Exception {

		// Delete metadata object field

		ObjectDefinition customObjectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, "able")));

		ObjectField externalReferenceCodeObjectField =
			_objectFieldLocalService.fetchObjectField(
				customObjectDefinition.getObjectDefinitionId(),
				"externalReferenceCode");

		AssertUtils.assertFailure(
			RequiredObjectFieldException.class,
			String.format(
				"The object field \"%s\" cannot be deleted",
				externalReferenceCodeObjectField.getName()),
			() -> _objectFieldLocalService.deleteObjectField(
				externalReferenceCodeObjectField));

		// Delete object field from custom object definition

		_assertDeleteObjectField(false, customObjectDefinition, "able");

		ObjectField ableObjectField = _addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"able"
			).objectDefinitionId(
				customObjectDefinition.getObjectDefinitionId()
			).build());

		Assert.assertFalse(
			_hasColumn(customObjectDefinition.getDBTableName(), "able_"));

		customObjectDefinition =
			_objectDefinitionLocalService.publishCustomObjectDefinition(
				TestPropsValues.getUserId(),
				customObjectDefinition.getObjectDefinitionId());

		AssertUtils.assertFailure(
			RequiredObjectFieldException.class,
			String.format(
				"The object field \"%s\" cannot be deleted because it is the " +
					"only custom object field of the published object " +
						"definition",
				ableObjectField.getName()),
			() -> _objectFieldLocalService.deleteObjectField(ableObjectField));

		Assert.assertTrue(
			_hasColumn(ableObjectField.getDBTableName(), "able_"));

		_addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"baker"
			).objectDefinitionId(
				customObjectDefinition.getObjectDefinitionId()
			).build());

		_assertDeleteObjectField(true, customObjectDefinition, "able");

		_addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"charlie"
			).objectDefinitionId(
				customObjectDefinition.getObjectDefinitionId()
			).objectFieldSettings(
				Collections.emptyList()
			).build());

		_assertDeleteObjectField(true, customObjectDefinition, "charlie");

		// Delete object field business type assignee

		ObjectField assigneeObjectField = ObjectFieldUtil.addCustomObjectField(
			new AssigneeObjectFieldBuilder(
			).labelMap(
				RandomTestUtil.randomLocaleStringMap()
			).name(
				"assignee"
			).objectDefinitionId(
				customObjectDefinition.getObjectDefinitionId()
			).userId(
				TestPropsValues.getUserId()
			).build());

		_objectFieldLocalService.deleteObjectField(
			assigneeObjectField.getObjectFieldId());

		Assert.assertNull(
			_objectActionLocalService.fetchObjectAction(
				customObjectDefinition.getObjectDefinitionId(),
				ObjectActionNameConstants.NAME_ASSIGN_TO_ME));

		// Delete object field business type attachment

		ObjectField attachmentObjectField = _addCustomObjectField(
			new AttachmentObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"upload"
			).objectDefinitionId(
				customObjectDefinition.getObjectDefinitionId()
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
						ObjectFieldSettingConstants.
							VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
					).value(
						"100"
					).build())
			).build());

		String attachmentDownloadActionKey =
			attachmentObjectField.getAttachmentDownloadActionKey();

		ObjectDefinition objectDefinition =
			attachmentObjectField.getObjectDefinition();

		Assert.assertNotNull(
			_resourceActionLocalService.fetchResourceAction(
				objectDefinition.getClassName(), attachmentDownloadActionKey));
		Assert.assertNotNull(
			_ploEntryLocalService.fetchPLOEntry(
				objectDefinition.getCompanyId(),
				"action." + attachmentDownloadActionKey,
				attachmentObjectField.getDefaultLanguageId()));

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			customObjectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"upload",
				() -> {
					FileEntry fileEntry = TempFileEntryUtil.addTempFileEntry(
						TestPropsValues.getGroupId(),
						TestPropsValues.getUserId(), StringUtil.randomString(),
						TempFileEntryUtil.getTempFileName(
							StringUtil.randomString() + ".txt"),
						FileUtil.createTempFile(
							DLTestUtil.randomTextFileBytes()),
						ContentTypes.TEXT_PLAIN);

					return fileEntry.getFileEntryId();
				}
			).build(),
			ServiceContextTestUtil.getServiceContext());

		long persistedFileEntryId = MapUtil.getLong(
			objectEntry.getValues(), "upload");

		Assert.assertNotNull(
			_dlAppLocalService.getFileEntry(persistedFileEntryId));

		_objectFieldLocalService.deleteObjectField(
			attachmentObjectField.getObjectFieldId());

		AssertUtils.assertFailure(
			NoSuchFileEntryException.class,
			StringBundler.concat(
				"No FileEntry exists with the key {fileEntryId=",
				persistedFileEntryId, "}"),
			() -> _dlAppLocalService.getFileEntry(persistedFileEntryId));
		Assert.assertNull(
			_ploEntryLocalService.fetchPLOEntry(
				objectDefinition.getCompanyId(),
				"action." + attachmentDownloadActionKey,
				attachmentObjectField.getDefaultLanguageId()));
		Assert.assertNull(
			_resourceActionLocalService.fetchResourceAction(
				objectDefinition.getClassName(), attachmentDownloadActionKey));

		// Delete object field business type auto increment

		ObjectField autoIncrementObjectField = _addCustomObjectField(
			new AutoIncrementObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"autoIncrement"
			).objectDefinitionId(
				customObjectDefinition.getObjectDefinitionId()
			).objectFieldSettings(
				Collections.singletonList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_INITIAL_VALUE
					).value(
						"0123"
					).build())
			).build());

		Assert.assertTrue(
			_hasColumn(
				autoIncrementObjectField.getDBTableName(),
				autoIncrementObjectField.getDBColumnName()));
		Assert.assertTrue(
			_hasColumn(
				autoIncrementObjectField.getDBTableName(),
				autoIncrementObjectField.getSortableDBColumnName()));

		_objectFieldLocalService.deleteObjectField(
			autoIncrementObjectField.getObjectFieldId());

		Assert.assertFalse(
			_hasColumn(
				autoIncrementObjectField.getDBTableName(),
				autoIncrementObjectField.getDBColumnName()));
		Assert.assertFalse(
			_hasColumn(
				autoIncrementObjectField.getDBTableName(),
				autoIncrementObjectField.getSortableDBColumnName()));

		//  Delete object field from system object definition

		ObjectDefinition systemObjectDefinition =
			_addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING, "able",
					Collections.emptyList()));

		ObjectField ableSystemObjectField =
			_objectFieldLocalService.fetchObjectField(
				systemObjectDefinition.getObjectDefinitionId(), "able");

		Assert.assertFalse(
			_hasColumn(ableSystemObjectField.getDBTableName(), "able_"));

		AssertUtils.assertFailure(
			RequiredObjectFieldException.class,
			String.format(
				"The object field \"%s\" cannot be deleted",
				ableSystemObjectField.getName()),
			() -> _objectFieldLocalService.deleteObjectField(
				ableSystemObjectField));

		_addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"baker"
			).objectDefinitionId(
				systemObjectDefinition.getObjectDefinitionId()
			).build());

		_assertDeleteObjectField(true, systemObjectDefinition, "baker");

		_objectDefinitionLocalService.deleteObjectDefinition(
			customObjectDefinition);
		_objectDefinitionLocalService.deleteObjectDefinition(
			systemObjectDefinition);

		// Delete system object field from modifiable system object definition

		ObjectDefinition modifiableSystemObjectDefinition =
			ObjectDefinitionTestUtil.addModifiableSystemObjectDefinition(
				TestPropsValues.getUserId(), null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.
					getRandomModifiableSystemObjectDefinitionName(),
				null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionConstants.SCOPE_SITE, null, 1,
				Collections.emptyList());

		ObjectField systemObjectField1 = _addSystemObjectField(
			modifiableSystemObjectDefinition.getObjectDefinitionId(),
			StringUtil.randomId(), Collections.emptyList());

		AssertUtils.assertFailure(
			ObjectFieldSystemException.class, false,
			"Only allowed bundles can delete system object fields",
			() -> _objectFieldLocalService.deleteObjectField(
				systemObjectField1));

		_assertDeleteObjectField(
			false, modifiableSystemObjectDefinition,
			systemObjectField1.getName());

		ObjectField systemObjectField2 = _addSystemObjectField(
			modifiableSystemObjectDefinition.getObjectDefinitionId(),
			StringUtil.randomId(), Collections.emptyList());

		modifiableSystemObjectDefinition =
			_objectDefinitionLocalService.publishSystemObjectDefinition(
				TestPropsValues.getUserId(),
				modifiableSystemObjectDefinition.getObjectDefinitionId());

		AssertUtils.assertFailure(
			RequiredObjectFieldException.class,
			String.format(
				"The object field \"%s\" cannot be deleted because it is the " +
					"only custom object field of the published object " +
						"definition",
				systemObjectField2.getName()),
			() -> _objectFieldLocalService.deleteObjectField(
				systemObjectField2));

		_addSystemObjectField(
			modifiableSystemObjectDefinition.getObjectDefinitionId(), "able",
			Collections.emptyList());

		_assertDeleteObjectField(
			true, modifiableSystemObjectDefinition, "able");

		_objectDefinitionLocalService.deleteObjectDefinition(
			modifiableSystemObjectDefinition);
	}

	@Test
	public void testObjectFieldSettings() throws Exception {

		// Business type attachment

		String originalName = PrincipalThreadLocal.getName();

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(TestPropsValues.getUser()));

		PrincipalThreadLocal.setName(TestPropsValues.getUserId());

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, "text",
						StringUtil.randomId())));

		ObjectField attachmentObjectField = _addCustomObjectField(
			new AttachmentObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"upload"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.
							NAME_ACCEPTED_FILE_EXTENSIONS
					).value(
						"jpg, png"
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
						ObjectFieldSettingConstants.NAME_SHOW_FILES_IN_LIBRARY
					).value(
						StringPool.FALSE
					).build())
			).build());

		_assertObjectFieldSettingsValues(
			attachmentObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS,
				"jpg, png"
			).put(
				ObjectFieldSettingConstants.NAME_FILE_SOURCE,
				ObjectFieldSettingConstants.
					VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA
			).put(
				ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE, "100"
			).put(
				ObjectFieldSettingConstants.NAME_SHOW_FILES_IN_LIBRARY,
				StringPool.FALSE
			).build());

		_addOrUpdateCustomObjectField(
			attachmentObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS
				).value(
					"jpg"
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
					"10"
				).build()));

		_assertObjectFieldSettingsValues(
			attachmentObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS, "jpg"
			).put(
				ObjectFieldSettingConstants.NAME_FILE_SOURCE,
				ObjectFieldSettingConstants.VALUE_DOCS_AND_MEDIA
			).put(
				ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE, "10"
			).build());

		_addOrUpdateCustomObjectField(
			attachmentObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS
				).value(
					"png"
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
					"10"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_SHOW_FILES_IN_LIBRARY
				).value(
					StringPool.TRUE
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_STORAGE_DL_FOLDER_PATH
				).value(
					objectDefinition.getLabel(LocaleUtil.US)
				).build()));

		_assertObjectFieldSettingsValues(
			attachmentObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS, "png"
			).put(
				ObjectFieldSettingConstants.NAME_FILE_SOURCE,
				ObjectFieldSettingConstants.
					VALUE_USER_COMPUTER_TO_DOCS_AND_MEDIA
			).put(
				ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE, "10"
			).put(
				ObjectFieldSettingConstants.NAME_SHOW_FILES_IN_LIBRARY,
				StringPool.TRUE
			).put(
				ObjectFieldSettingConstants.NAME_STORAGE_DL_FOLDER_PATH,
				objectDefinition.getLabel(LocaleUtil.US)
			).build());

		_addOrUpdateCustomObjectField(
			attachmentObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS
				).value(
					"png"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_FILE_SOURCE
				).value(
					ObjectFieldSettingConstants.
						VALUE_USER_COMPUTER_TO_CMS_BASIC_DOCUMENT
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
				).value(
					"10"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_SHOW_FILES_IN_LIBRARY
				).value(
					StringPool.FALSE
				).build()));

		_assertObjectFieldSettingsValues(
			attachmentObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS, "png"
			).put(
				ObjectFieldSettingConstants.NAME_FILE_SOURCE,
				ObjectFieldSettingConstants.
					VALUE_USER_COMPUTER_TO_CMS_BASIC_DOCUMENT
			).put(
				ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE, "10"
			).put(
				ObjectFieldSettingConstants.NAME_SHOW_FILES_IN_LIBRARY,
				StringPool.FALSE
			).build());

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());

		Group group = depotEntry.getGroup();

		_addOrUpdateCustomObjectField(
			attachmentObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS
				).value(
					"png"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_FILE_SOURCE
				).value(
					ObjectFieldSettingConstants.
						VALUE_USER_COMPUTER_TO_CMS_BASIC_DOCUMENT
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
				).value(
					"10"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_SHOW_FILES_IN_LIBRARY
				).value(
					StringPool.TRUE
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_STORAGE_DEPOT_GROUP
				).value(
					String.valueOf(group.getGroupId())
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_STORAGE_DL_FOLDER_PATH
				).value(
					objectDefinition.getLabel(LocaleUtil.US)
				).build()));

		_assertObjectFieldSettingsValues(
			attachmentObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS, "png"
			).put(
				ObjectFieldSettingConstants.NAME_FILE_SOURCE,
				ObjectFieldSettingConstants.
					VALUE_USER_COMPUTER_TO_CMS_BASIC_DOCUMENT
			).put(
				ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE, "10"
			).put(
				ObjectFieldSettingConstants.NAME_SHOW_FILES_IN_LIBRARY,
				StringPool.TRUE
			).put(
				ObjectFieldSettingConstants.NAME_STORAGE_DEPOT_GROUP,
				String.valueOf(group.getGroupId())
			).put(
				ObjectFieldSettingConstants.NAME_STORAGE_DL_FOLDER_PATH,
				objectDefinition.getLabel(LocaleUtil.US)
			).build());

		_addOrUpdateCustomObjectField(
			attachmentObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS
				).value(
					"png"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_FILE_SOURCE
				).value(
					ObjectFieldSettingConstants.VALUE_CMS_BASIC_DOCUMENT
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
				).value(
					"10"
				).build()));

		_assertObjectFieldSettingsValues(
			attachmentObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS, "png"
			).put(
				ObjectFieldSettingConstants.NAME_FILE_SOURCE,
				ObjectFieldSettingConstants.VALUE_CMS_BASIC_DOCUMENT
			).put(
				ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE, "10"
			).build());

		// Business type auto increment

		ObjectField autoIncrementObjectField = _addCustomObjectField(
			_getAutoIncrementObjectField(
				"1", objectDefinition.getObjectDefinitionId(), "LPS-", null,
				false, "-private"));

		_assertObjectFieldSettingsValues(
			autoIncrementObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_INITIAL_VALUE, "1"
			).put(
				ObjectFieldSettingConstants.NAME_PREFIX, "LPS-"
			).put(
				ObjectFieldSettingConstants.NAME_SUFFIX, "-private"
			).build());

		_addOrUpdateCustomObjectField(
			autoIncrementObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_INITIAL_VALUE
				).value(
					"2"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_PREFIX
				).value(
					"PTR-"
				).build()));

		_assertObjectFieldSettingsValues(
			autoIncrementObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_INITIAL_VALUE, "2"
			).put(
				ObjectFieldSettingConstants.NAME_PREFIX, "PTR-"
			).build());

		Assert.assertNull(
			_objectFieldSettingLocalService.fetchObjectFieldSetting(
				autoIncrementObjectField.getObjectFieldId(),
				ObjectFieldSettingConstants.NAME_SUFFIX));

		_objectDefinitionLocalService.publishCustomObjectDefinition(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId());

		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.UnmodifiableValue.class,
			"The value of setting \"initialValue\" is unmodifiable when " +
				"object definition is published",
			() -> _addOrUpdateCustomObjectField(
				autoIncrementObjectField,
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_INITIAL_VALUE
					).value(
						"3"
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_PREFIX
					).value(
						"PTR-"
					).build())));
		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.UnmodifiableValue.class,
			"The value of setting \"prefix\" is unmodifiable when object " +
				"definition is published",
			() -> _addOrUpdateCustomObjectField(
				autoIncrementObjectField,
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_INITIAL_VALUE
					).value(
						"2"
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_PREFIX
					).value(
						"LPP-"
					).build())));
		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.UnmodifiableValue.class,
			"The value of setting \"suffix\" is unmodifiable when object " +
				"definition is published",
			() -> _addOrUpdateCustomObjectField(
				autoIncrementObjectField,
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_INITIAL_VALUE
					).value(
						"2"
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_PREFIX
					).value(
						"PTR-"
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_SUFFIX
					).value(
						"-private"
					).build())));

		// Business type boolean

		ObjectField booleanObjectField = _addCustomObjectField(
			new BooleanObjectFieldBuilder(
			).labelMap(
				RandomTestUtil.randomLocaleStringMap()
			).name(
				"boolean"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
					).value(
						"isEmailAddress(text)"
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
					).value(
						ObjectFieldSettingConstants.VALUE_EXPRESSION_BUILDER
					).build())
			).build());

		_assertObjectFieldSettingsValues(
			booleanObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE,
				"isEmailAddress(text)"
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_EXPRESSION_BUILDER
			).build());

		_assertObjectEntryDefaultValue(
			Boolean.FALSE.toString(), booleanObjectField,
			HashMapBuilder.<String, Serializable>put(
				"text", RandomTestUtil.randomString()
			).build());
		_assertObjectEntryDefaultValue(
			Boolean.TRUE.toString(), booleanObjectField,
			HashMapBuilder.<String, Serializable>put(
				"text", "john@liferay.com"
			).build());

		// Business type date

		String defaultValue = _format(new Date());

		ObjectField dateObjectField = _addCustomObjectField(
			new DateObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"date"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
					).value(
						defaultValue
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
					).value(
						ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
					).build())
			).build());

		_assertObjectFieldSettingsValues(
			dateObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE, defaultValue
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
			).build());

		_assertObjectEntryDefaultValue(
			defaultValue, dateObjectField, new HashMap<>());

		_addOrUpdateCustomObjectField(
			dateObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
				).value(
					"addDays(currentDate, 1)"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
				).value(
					ObjectFieldSettingConstants.VALUE_EXPRESSION_BUILDER
				).build()));

		_assertObjectFieldSettingsValues(
			dateObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE,
				"addDays(currentDate, 1)"
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_EXPRESSION_BUILDER
			).build());

		LocalDate localDate = LocalDate.now();

		localDate = localDate.plusDays(1);

		_assertObjectEntryDefaultValue(
			localDate.toString(), dateObjectField, new HashMap<>());

		// Business type date time

		ObjectField dateTimeObjectField = _addCustomObjectField(
			new DateTimeObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"dateTime"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
					).value(
						defaultValue
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
					).value(
						ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_TIME_STORAGE
					).value(
						ObjectFieldSettingConstants.VALUE_USE_INPUT_AS_ENTERED
					).build())
			).build());

		_assertObjectFieldSettingsValues(
			dateTimeObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE, defaultValue
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
			).build());

		_assertObjectEntryDefaultValue(
			defaultValue, dateTimeObjectField, new HashMap<>());

		_addOrUpdateCustomObjectField(
			dateTimeObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
				).value(
					"addMonths(date, 2)"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
				).value(
					ObjectFieldSettingConstants.VALUE_EXPRESSION_BUILDER
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_TIME_STORAGE
				).value(
					ObjectFieldSettingConstants.VALUE_USE_INPUT_AS_ENTERED
				).build()));

		_assertObjectFieldSettingsValues(
			dateTimeObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE,
				"addMonths(date, 2)"
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_EXPRESSION_BUILDER
			).build());

		_assertObjectEntryDefaultValue(
			"2026-02-01", dateTimeObjectField,
			HashMapBuilder.<String, Serializable>put(
				"date", "2025-12-01"
			).build());

		// Business type email address

		defaultValue = StringBundler.concat(
			RandomTestUtil.randomString(), CharPool.AT,
			RandomTestUtil.randomString(), ".com");

		ObjectField emailAddressObjectField = _addCustomObjectField(
			new EmailAddressObjectFieldBuilder(
			).labelMap(
				RandomTestUtil.randomLocaleStringMap()
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_AUTOCOMPLETE_DOMAINS
					).value(
						"@LIFERAY.COM,@Gmail.com"
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_AUTOCOMPLETE_ENABLED
					).value(
						StringPool.TRUE
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_BLOCKED_DOMAINS
					).value(
						"@example.com,@TEST.COM"
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
					).value(
						defaultValue
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
					).value(
						ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
					).build())
			).build());

		_assertObjectEntryDefaultValue(
			StringUtil.toLowerCase(defaultValue), emailAddressObjectField,
			new HashMap<>());
		_assertObjectFieldSettingsValues(
			emailAddressObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_AUTOCOMPLETE_DOMAINS,
				"@liferay.com,@gmail.com"
			).put(
				ObjectFieldSettingConstants.NAME_AUTOCOMPLETE_ENABLED,
				StringPool.TRUE
			).put(
				ObjectFieldSettingConstants.NAME_BLOCKED_DOMAINS,
				"@example.com,@test.com"
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE,
				StringUtil.toLowerCase(defaultValue)
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
			).build());

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		// Business type integer

		defaultValue = String.valueOf(RandomTestUtil.randomInt(0, 10));

		objectDefinition = ObjectDefinitionTestUtil.addCustomObjectDefinition(
			Collections.emptyList());

		ObjectField integerObjectField = _addCustomObjectField(
			_getIntegerObjectField(
				objectDefinition.getObjectDefinitionId(),
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
					).value(
						defaultValue
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
					).value(
						ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_UNIQUE_VALUES
					).value(
						"TRUE"
					).build())));

		_assertObjectFieldSettingsValues(
			integerObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE, defaultValue
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
			).build());
		_assertObjectFieldSettingsValues(
			integerObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_UNIQUE_VALUES, "TRUE"
			).build());

		_addOrUpdateCustomObjectField(
			integerObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_UNIQUE_VALUES
				).value(
					"False"
				).build()));

		_assertObjectFieldSettingsValues(
			integerObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_UNIQUE_VALUES, "False"
			).build());

		_objectDefinitionLocalService.publishCustomObjectDefinition(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId());

		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.UnmodifiableValue.class,
			"The value of setting \"uniqueValues\" is unmodifiable when " +
				"object definition is published",
			() -> _addOrUpdateCustomObjectField(
				integerObjectField,
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_UNIQUE_VALUES
					).value(
						"true"
					).build())));

		// Business type phone number

		defaultValue = "+1 (555) 123-4567";

		ObjectField phoneNumberObjectField = _addCustomObjectField(
			new PhoneNumberObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_COUNTRY_SOURCE
					).value(
						ObjectFieldSettingConstants.VALUE_DEFINED_BY_USER
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
					).value(
						defaultValue
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
					).value(
						ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
					).build())
			).build());

		_assertObjectFieldSettingsValues(
			phoneNumberObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_COUNTRY_SOURCE,
				ObjectFieldSettingConstants.VALUE_DEFINED_BY_USER
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE, defaultValue
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
			).build());

		_assertObjectEntryDefaultValue(
			"+15551234567", phoneNumberObjectField, new HashMap<>());

		_addOrUpdateCustomObjectField(
			phoneNumberObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_COUNTRY
				).value(
					"US"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_COUNTRY_SOURCE
				).value(
					ObjectFieldSettingConstants.VALUE_FIXED
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
				).value(
					"5551234567"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
				).value(
					ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
				).build()));

		_assertObjectFieldSettingsValues(
			phoneNumberObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_COUNTRY, "US"
			).put(
				ObjectFieldSettingConstants.NAME_COUNTRY_SOURCE,
				ObjectFieldSettingConstants.VALUE_FIXED
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE, "5551234567"
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
			).build());

		_assertObjectEntryDefaultValue(
			"+15551234567", phoneNumberObjectField, new HashMap<>());

		// Business type picklist

		ObjectField picklistObjectField = _addPicklistObjectField(
			objectDefinition, false, false);

		_assertObjectFieldSettingsValues(
			picklistObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE,
				_listTypeEntryKey
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
			).build());

		_assertObjectEntryDefaultValue(
			_listTypeEntryKey, picklistObjectField, new HashMap<>());

		_addOrUpdateCustomObjectField(
			picklistObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
				).value(
					"text"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
				).value(
					ObjectFieldSettingConstants.VALUE_EXPRESSION_BUILDER
				).build()));

		_assertObjectFieldSettingsValues(
			picklistObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE, "text"
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_EXPRESSION_BUILDER
			).build());

		_assertObjectEntryDefaultValue(
			_listTypeEntryKey, picklistObjectField,
			HashMapBuilder.<String, Serializable>put(
				"text", _listTypeEntryKey
			).build());

		picklistObjectField = _addPicklistObjectField(
			objectDefinition, true, true);

		_assertObjectFieldSettingsValues(
			picklistObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE,
				_listTypeEntryKey
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
			).build());

		_assertObjectEntryDefaultValue(
			_listTypeEntryKey, picklistObjectField, new HashMap<>());

		// Business type text

		defaultValue = RandomTestUtil.randomString();

		ObjectField textObjectField = _addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
					).value(
						defaultValue
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
					).value(
						ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_SHOW_COUNTER
					).value(
						"false"
					).build())
			).build());

		_assertObjectFieldSettingsValues(
			textObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE, defaultValue
			).put(
				ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE,
				ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
			).build());

		_assertObjectEntryDefaultValue(
			defaultValue, textObjectField, new HashMap<>());

		Assert.assertNull(
			_objectFieldSettingLocalService.fetchObjectFieldSetting(
				textObjectField.getObjectFieldId(),
				ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS));
		Assert.assertNull(
			_objectFieldSettingLocalService.fetchObjectFieldSetting(
				textObjectField.getObjectFieldId(),
				ObjectFieldSettingConstants.NAME_FILE_SOURCE));
		Assert.assertNull(
			_objectFieldSettingLocalService.fetchObjectFieldSetting(
				textObjectField.getObjectFieldId(),
				ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE));

		_addOrUpdateCustomObjectField(
			textObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_MAX_LENGTH
				).value(
					"10"
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_SHOW_COUNTER
				).value(
					"true"
				).build()));

		_assertObjectFieldSettingsValues(
			textObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_MAX_LENGTH, "10"
			).put(
				ObjectFieldSettingConstants.NAME_SHOW_COUNTER, "true"
			).build());

		_addOrUpdateCustomObjectField(
			textObjectField,
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_SHOW_COUNTER
				).value(
					"false"
				).build()));

		Assert.assertNull(
			_objectFieldSettingLocalService.fetchObjectFieldSetting(
				textObjectField.getObjectFieldId(),
				ObjectFieldSettingConstants.NAME_MAX_LENGTH));

		_assertObjectFieldSettingsValues(
			textObjectField.getObjectFieldId(),
			HashMapBuilder.put(
				ObjectFieldSettingConstants.NAME_SHOW_COUNTER, "false"
			).build());

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		PermissionThreadLocal.setPermissionChecker(originalPermissionChecker);

		PrincipalThreadLocal.setName(originalName);
	}

	@Test
	public void testUpdateObjectField() throws Exception {
		_testUpdateObjectFieldDescriptionMap(Collections.emptyMap());
		_testUpdateObjectFieldDescriptionMap(null);
		_testUpdateObjectFieldLabelMap();
		_testUpdateObjectFieldWithObjectFieldMetadata();
	}

	@Test
	public void testUpdateRequired() throws Exception {

		// Deletion type cascade

		ObjectDefinition objectDefinition1 = _publishCustomObjectDefinition();
		ObjectDefinition objectDefinition2 = _publishCustomObjectDefinition();

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, TestPropsValues.getUserId(),
				objectDefinition1.getObjectDefinitionId(),
				objectDefinition2.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				StringUtil.randomId(), false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		ObjectField objectField = _objectFieldLocalService.updateRequired(
			objectRelationship.getObjectFieldId2(), true);

		Assert.assertTrue(objectField.isRequired());

		// Deletion type disassociate

		_objectRelationshipLocalService.updateObjectRelationship(
			objectRelationship.getExternalReferenceCode(),
			objectRelationship.getObjectRelationshipId(),
			objectRelationship.getParameterObjectFieldId(),
			ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE, null, false,
			objectRelationship.getLabelMap(), null);

		objectField = _objectFieldLocalService.fetchObjectField(
			objectRelationship.getObjectFieldId2());

		Assert.assertFalse(objectField.isRequired());

		AssertUtils.assertFailure(
			PortalException.class,
			"Object field cannot be required because the relationship " +
				"deletion type is disassociate",
			() -> _objectFieldLocalService.updateRequired(
				objectRelationship.getObjectFieldId2(), true));

		// Deletion type prevent

		_objectRelationshipLocalService.updateObjectRelationship(
			objectRelationship.getExternalReferenceCode(),
			objectRelationship.getObjectRelationshipId(),
			objectRelationship.getParameterObjectFieldId(),
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			objectRelationship.getLabelMap(), null);

		objectField = _objectFieldLocalService.updateRequired(
			objectRelationship.getObjectFieldId2(), true);

		Assert.assertTrue(objectField.isRequired());

		_objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship);

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition1);
		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition2);
	}

	private void _addCustomObjectDefinitionWithAttachmentObjectField(
			String fileSource)
		throws Exception {

		ObjectDefinitionTestUtil.addCustomObjectDefinition(
			Collections.singletonList(
				new AttachmentObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"upload"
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
							fileSource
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
							String.valueOf(RandomTestUtil.randomBoolean())
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_STORAGE_DEPOT_GROUP
						).value(
							RandomTestUtil.randomString()
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.
								NAME_STORAGE_DL_FOLDER_PATH
						).value(
							RandomTestUtil.randomString()
						).build())
				).build()));
	}

	private void _addCustomObjectDefinitionWithAutoIncrementObjectField(
			String initialValue, String prefix, String readOnly,
			boolean required, String suffix)
		throws Exception {

		ObjectDefinitionTestUtil.addCustomObjectDefinition(
			Collections.singletonList(
				_getAutoIncrementObjectField(
					initialValue, 0, prefix, readOnly, required, suffix)));
	}

	private void _addCustomObjectDefinitionWithEncryptedObjectField(
			String algorithm, boolean enabled, String key, String storageType)
		throws Exception {

		EncryptedObjectFieldTestUtil.withEncryptedObjectFieldProperties(
			algorithm, enabled, key,
			() -> {
				boolean enableCategorization = true;

				if (!StringUtil.equals(
						storageType,
						ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT)) {

					enableCategorization = false;
				}

				_objectDefinitionLocalService.addCustomObjectDefinition(
					null, TestPropsValues.getUserId(), 0, null, null,
					enableCategorization, false, true, false, true, false,
					false, false, false, null,
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString()),
					ObjectDefinitionTestUtil.getRandomName(), null, null,
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString()),
					true, ObjectDefinitionConstants.SCOPE_COMPANY, storageType,
					Collections.emptyList(),
					Arrays.asList(
						new EncryptedObjectFieldBuilder(
						).labelMap(
							LocalizedMapUtil.getLocalizedMap(
								RandomTestUtil.randomString())
						).name(
							"a" + RandomTestUtil.randomString()
						).build()),
					Collections.emptyList(), new ServiceContext());
			});
	}

	private void _addCustomObjectDefinitionWithPicklistObjectField(
			String defaultValue, String defaultValueType, boolean required,
			boolean state)
		throws Exception {

		ObjectDefinitionTestUtil.addCustomObjectDefinition(
			Collections.singletonList(
				new PicklistObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).listTypeDefinitionId(
					_listTypeDefinition.getListTypeDefinitionId()
				).name(
					"picklist"
				).objectFieldSettings(
					Arrays.asList(
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
						).value(
							defaultValue
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
						).value(
							defaultValueType
						).build())
				).required(
					required
				).state(
					state
				).build()));
	}

	private void _addCustomObjectDefinitionWithTextObjectField(
			String maxLength, String showCounter, String uniqueValues)
		throws Exception {

		ObjectDefinitionTestUtil.addCustomObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString())
				).name(
					"text"
				).objectFieldSettings(
					Arrays.asList(
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_MAX_LENGTH
						).value(
							maxLength
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_SHOW_COUNTER
						).value(
							showCounter
						).build(),
						new ObjectFieldSettingBuilder(
						).name(
							ObjectFieldSettingConstants.NAME_UNIQUE_VALUES
						).value(
							uniqueValues
						).build())
				).build()));
	}

	private ObjectField _addCustomObjectField(ObjectField objectField)
		throws Exception {

		return _objectFieldLocalService.addCustomObjectField(
			objectField.getExternalReferenceCode(), TestPropsValues.getUserId(),
			objectField.getListTypeDefinitionId(),
			objectField.getObjectDefinitionId(), objectField.getBusinessType(),
			objectField.getDBType(), objectField.getDescriptionMap(),
			objectField.isIndexed(), objectField.isIndexedAsKeyword(),
			objectField.getIndexedLanguageId(), objectField.getLabelMap(),
			objectField.isLocalized(), objectField.getName(),
			objectField.getReadOnly(),
			objectField.getReadOnlyConditionExpression(),
			objectField.isRequired(), objectField.isState(),
			objectField.getObjectFieldSettings());
	}

	private ObjectField _addOrUpdateCustomObjectField(ObjectField objectField)
		throws Exception {

		return _addOrUpdateCustomObjectField(
			objectField, Collections.emptyList());
	}

	private ObjectField _addOrUpdateCustomObjectField(
			ObjectField objectField,
			List<ObjectFieldSetting> objectFieldSettings)
		throws Exception {

		return _objectFieldLocalService.addOrUpdateCustomObjectField(
			objectField.getExternalReferenceCode(),
			objectField.getObjectFieldId(), TestPropsValues.getUserId(),
			objectField.getListTypeDefinitionId(),
			objectField.getObjectDefinitionId(), objectField.getBusinessType(),
			objectField.getDBType(), objectField.getDescriptionMap(),
			objectField.isIndexed(), objectField.isIndexedAsKeyword(),
			objectField.getIndexedLanguageId(), objectField.getLabelMap(),
			objectField.isLocalized(), objectField.getName(),
			objectField.getReadOnly(),
			objectField.getReadOnlyConditionExpression(),
			objectField.isRequired(), objectField.isState(),
			objectFieldSettings);
	}

	private ObjectField _addOrUpdateSystemObjectField(
			String externalReferenceCode, long objectDefinitionId,
			String businessType, String dbColumnName, String dbTableName,
			String dbType, Map<Locale, String> descriptionMap, boolean indexed,
			boolean indexedAsKeyword, Map<Locale, String> labelMap,
			boolean localized, String name, boolean required)
		throws Exception {

		return _objectFieldLocalService.addOrUpdateSystemObjectField(
			externalReferenceCode, TestPropsValues.getUserId(), 0L,
			objectDefinitionId, businessType, dbColumnName, dbTableName, dbType,
			descriptionMap, indexed, indexedAsKeyword, "", labelMap, localized,
			name, ObjectFieldConstants.READ_ONLY_FALSE, null, required, false,
			Collections.emptyList());
	}

	private ObjectField _addPicklistObjectField(
			ObjectDefinition objectDefinition, boolean required, boolean state)
		throws Exception {

		return _addCustomObjectField(
			new PicklistObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).listTypeDefinitionId(
				_listTypeDefinition.getListTypeDefinitionId()
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE
					).value(
						_listTypeEntryKey
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_DEFAULT_VALUE_TYPE
					).value(
						ObjectFieldSettingConstants.VALUE_INPUT_AS_VALUE
					).build())
			).required(
				required
			).state(
				state
			).build());
	}

	private ObjectField _addReadOnlyAggregationObjectField(
			long objectDefinitionId, String readOnly,
			String readOnlyConditionExpression)
		throws Exception {

		return _addCustomObjectField(
			new AggregationObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinitionId
			).objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_FUNCTION
					).value(
						"MAX"
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.NAME_OBJECT_FIELD_NAME
					).value(
						"integer"
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						ObjectFieldSettingConstants.
							NAME_OBJECT_RELATIONSHIP_NAME
					).value(
						"oneToManyRelationshipName"
					).build())
			).readOnly(
				readOnly
			).readOnlyConditionExpression(
				readOnlyConditionExpression
			).build());
	}

	private ObjectField _addReadOnlyFormulaObjectField(
			long objectDefinitionId, String readOnly,
			String readOnlyConditionExpression)
		throws Exception {

		return _addCustomObjectField(
			new FormulaObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinitionId
			).objectFieldSettings(
				Arrays.asList(
					new ObjectFieldSettingBuilder(
					).name(
						"script"
					).value(
						"weight + 10"
					).build(),
					new ObjectFieldSettingBuilder(
					).name(
						"output"
					).value(
						ObjectFieldConstants.BUSINESS_TYPE_DECIMAL
					).build())
			).readOnly(
				readOnly
			).readOnlyConditionExpression(
				readOnlyConditionExpression
			).build());
	}

	private ObjectField _addSystemObjectField(
			long objectDefinitionId, String name,
			List<ObjectFieldSetting> objectFieldSettings)
		throws Exception {

		return _objectFieldLocalService.addSystemObjectField(
			null, TestPropsValues.getUserId(), 0L, objectDefinitionId,
			ObjectFieldConstants.BUSINESS_TYPE_TEXT, null, null,
			ObjectFieldConstants.DB_TYPE_STRING, null, false, true, "",
			LocalizedMapUtil.getLocalizedMap(name), false, name,
			ObjectFieldConstants.READ_ONLY_FALSE, null, false, false,
			objectFieldSettings);
	}

	private ObjectDefinition _addUnmodifiableSystemObjectDefinition(
			ObjectField... objectFields)
		throws Exception {

		return _addUnmodifiableSystemObjectDefinition(
			ObjectDefinitionTestUtil.getRandomName(), objectFields);
	}

	private ObjectDefinition _addUnmodifiableSystemObjectDefinition(
			String objectDefinitionName, ObjectField... objectFields)
		throws Exception {

		return ObjectDefinitionTestUtil.addUnmodifiableSystemObjectDefinition(
			null, TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			null,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			objectDefinitionName, null, null,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			ObjectDefinitionConstants.SCOPE_COMPANY, null, 1,
			Arrays.asList(objectFields));
	}

	private void _assertDeleteObjectField(
			boolean hasColumn, ObjectDefinition objectDefinition,
			String objectFieldName)
		throws Exception {

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			objectDefinition.getObjectDefinitionId(), objectFieldName);

		Assert.assertEquals(
			hasColumn,
			_hasColumn(
				objectField.getDBTableName(), objectField.getDBColumnName()));

		_objectFieldLocalService.deleteObjectField(
			objectField.getObjectFieldId());

		Assert.assertNull(
			_objectFieldLocalService.fetchObjectField(
				objectDefinition.getObjectDefinitionId(), objectFieldName));

		Assert.assertFalse(
			_hasColumn(
				objectField.getDBTableName(), objectField.getDBColumnName()));
	}

	private void _assertFailureObjectFieldSettingInvalidDefaultValueType(
			String businessType)
		throws Exception {

		if (businessType.equals(ObjectFieldConstants.BUSINESS_TYPE_PICKLIST)) {
			AssertUtils.assertFailure(
				ObjectFieldSettingValueException.InvalidValue.class,
				"The value expressionBuilder of setting \"defaultValueType\" " +
					"is invalid for object field \"picklist\"",
				() -> _addCustomObjectDefinitionWithPicklistObjectField(
					_listTypeEntryKey,
					ObjectFieldSettingConstants.VALUE_EXPRESSION_BUILDER, true,
					true));

			return;
		}

		AssertUtils.assertFailure(
			ObjectFieldSettingValueException.InvalidValue.class,
			StringBundler.concat(
				"The value expressionBuilder of setting \"defaultValueType\" ",
				"is invalid for object field \"",
				StringUtil.toLowerCase(businessType), "\""),
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Collections.singletonList(
					new ObjectFieldBuilder(
					).businessType(
						businessType
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						StringUtil.toLowerCase(businessType)
					).objectFieldSettings(
						Collections.singletonList(
							new ObjectFieldSettingBuilder(
							).name(
								ObjectFieldSettingConstants.
									NAME_DEFAULT_VALUE_TYPE
							).value(
								ObjectFieldSettingConstants.
									VALUE_EXPRESSION_BUILDER
							).build())
					).build())));
	}

	private void _assertObjectEntryDefaultValue(
			String expectedDefaultValue, ObjectField objectField,
			Map<String, Serializable> values)
		throws Exception {

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(), objectField.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null, values, ServiceContextTestUtil.getServiceContext());

		values = objectEntry.getValues();

		Object value = values.get(objectField.getName());

		if (value instanceof Boolean) {
			Assert.assertEquals(expectedDefaultValue, value.toString());
		}
		else if (value instanceof Date) {
			Assert.assertEquals(expectedDefaultValue, _format((Date)value));
		}
		else {
			Assert.assertEquals(expectedDefaultValue, value);
		}
	}

	private void _assertObjectFieldSettingsValues(
			long objectFieldId, Map<String, String> objectFieldSettingsValues)
		throws Exception {

		for (Map.Entry<String, String> entry :
				objectFieldSettingsValues.entrySet()) {

			ObjectFieldSetting objectFieldSetting =
				_objectFieldSettingLocalService.fetchObjectFieldSetting(
					objectFieldId, entry.getKey());

			Assert.assertEquals(
				entry.getValue(), objectFieldSetting.getValue());
		}
	}

	private void _assertReadOnly(
			String invalidDDMScript, String invalidReadOnly,
			ObjectField objectField)
		throws Exception {

		_updateReadOnlyObjectField(objectField, invalidReadOnly, null);

		_assertReadOnlyTrue(objectField);

		_updateReadOnlyObjectField(
			objectField, ObjectFieldConstants.READ_ONLY_CONDITIONAL,
			invalidDDMScript);

		_assertReadOnlyTrue(objectField);

		String validDDMScript = "isEmpty(able)";

		_updateReadOnlyObjectField(
			objectField, ObjectFieldConstants.READ_ONLY_CONDITIONAL,
			validDDMScript);

		_assertReadOnlyTrue(objectField);

		_updateReadOnlyObjectField(
			objectField, ObjectFieldConstants.READ_ONLY_FALSE, null);

		_assertReadOnlyTrue(objectField);
	}

	private void _assertReadOnlyFalse(ObjectField objectField) {
		Assert.assertEquals(
			ObjectFieldConstants.READ_ONLY_FALSE, objectField.getReadOnly());
		Assert.assertEquals(
			StringPool.BLANK, objectField.getReadOnlyConditionExpression());
	}

	private void _assertReadOnlyTrue(ObjectField objectField) {
		Assert.assertEquals(
			ObjectFieldConstants.READ_ONLY_TRUE, objectField.getReadOnly());
		Assert.assertEquals(
			StringPool.BLANK, objectField.getReadOnlyConditionExpression());
	}

	private void _assertSystemObjectField(
		String expectedDBColumnName, boolean expectedIndexed,
		boolean expectedIndexedAsKeyword, Map<Locale, String> expectedLabelMap,
		boolean expectedRequired, ObjectField systemObjectField) {

		Assert.assertEquals(
			expectedDBColumnName, systemObjectField.getDBColumnName());
		Assert.assertEquals(
			ObjectFieldConstants.DB_TYPE_STRING, systemObjectField.getDBType());
		Assert.assertEquals(expectedIndexed, systemObjectField.isIndexed());
		Assert.assertEquals(
			expectedIndexedAsKeyword, systemObjectField.isIndexedAsKeyword());
		Assert.assertEquals(
			StringPool.BLANK, systemObjectField.getIndexedLanguageId());
		Assert.assertEquals(expectedLabelMap, systemObjectField.getLabelMap());
		Assert.assertEquals("able", systemObjectField.getName());
		Assert.assertEquals(expectedRequired, systemObjectField.isRequired());
		Assert.assertTrue(systemObjectField.isSystem());
	}

	private String _format(Date date) {
		DateFormat dateFormat = DateFormatFactoryUtil.getSimpleDateFormat(
			"yyyy-MM-dd");

		return dateFormat.format(date);
	}

	private ObjectField _getAutoIncrementObjectField(
		String initialValue, long objectDefinitionId, String prefix,
		String readOnly, boolean required, String suffix) {

		return new AutoIncrementObjectFieldBuilder(
		).labelMap(
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
		).name(
			"autoIncrement"
		).objectDefinitionId(
			objectDefinitionId
		).objectFieldSettings(
			Arrays.asList(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_INITIAL_VALUE
				).value(
					initialValue
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_PREFIX
				).value(
					prefix
				).build(),
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_SUFFIX
				).value(
					suffix
				).build())
		).readOnly(
			readOnly
		).required(
			required
		).build();
	}

	private ObjectField _getIntegerObjectField(
		long objectDefinitionId, List<ObjectFieldSetting> objectFieldSettings) {

		return new IntegerObjectFieldBuilder(
		).labelMap(
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
		).name(
			"integer"
		).objectDefinitionId(
			objectDefinitionId
		).objectFieldSettings(
			objectFieldSettings
		).build();
	}

	private ObjectField _getReadOnlyTextObjectField(
		long objectDefinitionId, String readOnly,
		String readOnlyConditionExpression) {

		return _getReadOnlyTextObjectField(
			objectDefinitionId, readOnly, readOnlyConditionExpression, false);
	}

	private ObjectField _getReadOnlyTextObjectField(
		long objectDefinitionId, String readOnly,
		String readOnlyConditionExpression, boolean required) {

		return new TextObjectFieldBuilder(
		).labelMap(
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
		).name(
			"a" + RandomTestUtil.randomString()
		).objectDefinitionId(
			objectDefinitionId
		).readOnly(
			readOnly
		).readOnlyConditionExpression(
			readOnlyConditionExpression
		).required(
			required
		).build();
	}

	private boolean _hasColumn(String tableName, String columnName)
		throws Exception {

		try (Connection connection = DataAccess.getConnection()) {
			DBInspector dbInspector = new DBInspector(connection);

			return dbInspector.hasColumn(tableName, columnName);
		}
	}

	private ObjectDefinition _publishCustomObjectDefinition() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING,
						RandomTestUtil.randomString(), StringUtil.randomId())));

		return _objectDefinitionLocalService.publishCustomObjectDefinition(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId());
	}

	private void _testAddCustomObjectFieldReadOnly() throws Exception {
		AssertUtils.assertFailure(
			ObjectFieldReadOnlyConditionExpressionException.class,
			"Read only condition expression is required",
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					_getReadOnlyTextObjectField(
						0, ObjectFieldConstants.READ_ONLY_CONDITIONAL, null))));

		String invalidDDMScript = RandomTestUtil.randomString() + "()";

		AssertUtils.assertFailure(
			ObjectFieldReadOnlyConditionExpressionException.class,
			"Syntax error in: " + invalidDDMScript,
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					_getReadOnlyTextObjectField(
						0, ObjectFieldConstants.READ_ONLY_CONDITIONAL,
						invalidDDMScript))));

		AssertUtils.assertFailure(
			ObjectFieldReadOnlyException.class,
			"Required object field cannot be conditionally read only",
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					_getReadOnlyTextObjectField(
						0, ObjectFieldConstants.READ_ONLY_CONDITIONAL,
						"isEmpty(able)", true))));

		String invalidReadOnly = RandomTestUtil.randomString();

		AssertUtils.assertFailure(
			ObjectFieldReadOnlyException.class,
			"Unknown read only: " + invalidReadOnly,
			() -> ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					_getReadOnlyTextObjectField(0, invalidReadOnly, null))));

		ObjectDefinition objectDefinition1 =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		for (Map.Entry<String, String> entry :
				_readOnlyObjectFieldDBTypes.entrySet()) {

			_assertReadOnlyTrue(
				_objectFieldLocalService.getObjectField(
					objectDefinition1.getObjectDefinitionId(), entry.getKey()));

			ObjectField objectField = _objectFieldLocalService.getObjectField(
				objectDefinition1.getObjectDefinitionId(), entry.getKey());

			Assert.assertEquals(entry.getValue(), objectField.getDBType());
		}

		_assertReadOnlyFalse(
			_objectFieldLocalService.getObjectField(
				objectDefinition1.getObjectDefinitionId(),
				"externalReferenceCode"));
		_assertReadOnlyFalse(
			_addCustomObjectField(
				_getReadOnlyTextObjectField(
					objectDefinition1.getObjectDefinitionId(), null, null)));

		String validDDMScript = "isEmpty(able)";

		ObjectField objectField = _addCustomObjectField(
			_getReadOnlyTextObjectField(
				objectDefinition1.getObjectDefinitionId(),
				ObjectFieldConstants.READ_ONLY_CONDITIONAL, validDDMScript));

		Assert.assertEquals(
			objectField.getReadOnly(),
			ObjectFieldConstants.READ_ONLY_CONDITIONAL);
		Assert.assertEquals(
			validDDMScript, objectField.getReadOnlyConditionExpression());

		_assertReadOnlyFalse(
			_addCustomObjectField(
				_getReadOnlyTextObjectField(
					objectDefinition1.getObjectDefinitionId(),
					ObjectFieldConstants.READ_ONLY_FALSE, null)));
		_assertReadOnlyTrue(
			_addCustomObjectField(
				_getReadOnlyTextObjectField(
					objectDefinition1.getObjectDefinitionId(),
					ObjectFieldConstants.READ_ONLY_TRUE, null)));

		objectField = _addCustomObjectField(
			_getReadOnlyTextObjectField(
				objectDefinition1.getObjectDefinitionId(),
				ObjectFieldConstants.READ_ONLY_TRUE, null, true));

		_assertReadOnlyTrue(objectField);
		Assert.assertTrue(objectField.isRequired());

		_assertReadOnlyTrue(
			_addReadOnlyFormulaObjectField(
				objectDefinition1.getObjectDefinitionId(),
				ObjectFieldConstants.READ_ONLY_CONDITIONAL, null));
		_assertReadOnlyTrue(
			_addReadOnlyFormulaObjectField(
				objectDefinition1.getObjectDefinitionId(),
				ObjectFieldConstants.READ_ONLY_CONDITIONAL, invalidDDMScript));
		_assertReadOnlyTrue(
			_addReadOnlyFormulaObjectField(
				objectDefinition1.getObjectDefinitionId(),
				ObjectFieldConstants.READ_ONLY_CONDITIONAL, validDDMScript));
		_assertReadOnlyTrue(
			_addReadOnlyFormulaObjectField(
				objectDefinition1.getObjectDefinitionId(),
				ObjectFieldConstants.READ_ONLY_FALSE, null));
		_assertReadOnlyTrue(
			_addReadOnlyFormulaObjectField(
				objectDefinition1.getObjectDefinitionId(),
				RandomTestUtil.randomString(), null));

		ObjectDefinition objectDefinition2 =
			ObjectDefinitionTestUtil.addCustomObjectDefinition(
				Arrays.asList(
					_getIntegerObjectField(0, Collections.emptyList())));

		_objectRelationshipLocalService.addObjectRelationship(
			null, TestPropsValues.getUserId(),
			objectDefinition1.getObjectDefinitionId(),
			objectDefinition2.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			"oneToManyRelationshipName", false,
			ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);

		_assertReadOnlyTrue(
			_addReadOnlyAggregationObjectField(
				objectDefinition1.getObjectDefinitionId(),
				ObjectFieldConstants.READ_ONLY_CONDITIONAL, null));
		_assertReadOnlyTrue(
			_addReadOnlyAggregationObjectField(
				objectDefinition1.getObjectDefinitionId(),
				ObjectFieldConstants.READ_ONLY_CONDITIONAL, invalidDDMScript));
		_assertReadOnlyTrue(
			_addReadOnlyAggregationObjectField(
				objectDefinition1.getObjectDefinitionId(),
				ObjectFieldConstants.READ_ONLY_CONDITIONAL, validDDMScript));
		_assertReadOnlyTrue(
			_addReadOnlyAggregationObjectField(
				objectDefinition1.getObjectDefinitionId(),
				ObjectFieldConstants.READ_ONLY_FALSE, null));
		_assertReadOnlyTrue(
			_addReadOnlyAggregationObjectField(
				objectDefinition1.getObjectDefinitionId(),
				RandomTestUtil.randomString(), null));

		objectDefinition1 =
			_objectDefinitionLocalService.addCustomObjectDefinition(
				null, TestPropsValues.getUserId(), 0, null, null, false, false,
				true, false, true, false, false, false, false, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				"Test", null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				true, ObjectDefinitionConstants.SCOPE_COMPANY,
				ObjectDefinitionConstants.STORAGE_TYPE_SALESFORCE,
				Collections.emptyList(), Collections.emptyList(),
				Collections.emptyList(), new ServiceContext());

		_assertReadOnlyFalse(
			_addCustomObjectField(
				_getReadOnlyTextObjectField(
					objectDefinition1.getObjectDefinitionId(),
					ObjectFieldConstants.READ_ONLY_CONDITIONAL,
					validDDMScript)));
		_assertReadOnlyFalse(
			_addCustomObjectField(
				_getReadOnlyTextObjectField(
					objectDefinition1.getObjectDefinitionId(),
					ObjectFieldConstants.READ_ONLY_TRUE, null)));

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition1);
	}

	private void _testAddCustomObjectFieldWithDescription() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		ObjectField objectField = _addCustomObjectField(
			new TextObjectFieldBuilder(
			).descriptionMap(
				HashMapBuilder.put(
					LocaleUtil.SPAIN,
					"Esta es la descripción de un campo de objeto."
				).put(
					LocaleUtil.US, "This is the description of an object field."
				).build()
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).build());

		Assert.assertEquals(
			"Esta es la descripción de un campo de objeto.",
			objectField.getDescription(LocaleUtil.SPAIN));
		Assert.assertEquals(
			"This is the description of an object field.",
			objectField.getDescription(LocaleUtil.US));
	}

	private void _testAddCustomObjectFieldWithPriority() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		ObjectField objectField1 = _addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).build());
		ObjectField objectField2 = _addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).build());

		Assert.assertEquals(
			objectField1.getPriority() + 1000, objectField2.getPriority());

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, objectDefinition,
				ObjectDefinitionTestUtil.addCustomObjectDefinition());

		Assert.assertEquals(
			objectField2.getPriority() + 1000,
			objectRelationship.getPriority());

		ObjectField objectField3 = _addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).build());

		Assert.assertEquals(
			objectRelationship.getPriority() + 1000,
			objectField3.getPriority());
	}

	private void _testAddOrUpdateCustomObjectField(
			ObjectField expectedObjectField)
		throws Exception {

		ObjectField objectField = _addOrUpdateCustomObjectField(
			expectedObjectField, expectedObjectField.getObjectFieldSettings());

		Assert.assertEquals(
			expectedObjectField.getExternalReferenceCode(),
			objectField.getExternalReferenceCode());
		Assert.assertEquals(
			expectedObjectField.getDBColumnName(),
			objectField.getDBColumnName());
		Assert.assertEquals(
			expectedObjectField.getDBType(), objectField.getDBType());
		Assert.assertEquals(
			expectedObjectField.isIndexed(), objectField.isIndexed());
		Assert.assertEquals(
			expectedObjectField.isIndexedAsKeyword(),
			objectField.isIndexedAsKeyword());
		Assert.assertEquals(
			expectedObjectField.getIndexedLanguageId(),
			objectField.getIndexedLanguageId());
		Assert.assertEquals(
			expectedObjectField.getLabelMap(), objectField.getLabelMap());
		Assert.assertEquals(
			expectedObjectField.getName(), objectField.getName());
		Assert.assertNotNull(objectField.getObjectFieldSettings());
		Assert.assertEquals(
			expectedObjectField.isRequired(), objectField.isRequired());
		Assert.assertEquals(
			expectedObjectField.isState(), objectField.isState());
	}

	private void _testAddOrUpdateCustomObjectFieldWithUnmodifiableSystemObjectDefinition()
		throws Exception {

		ObjectDefinition objectDefinition =
			_addUnmodifiableSystemObjectDefinition(
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING, "able",
					Collections.emptyList()));

		List<ObjectFieldSetting> objectFieldSettings = Arrays.asList(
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
			).build());

		Map<Locale, String> descriptionMap = LocalizedMapUtil.getLocalizedMap(
			RandomTestUtil.randomString());

		ObjectField objectField = _addCustomObjectField(
			new AttachmentObjectFieldBuilder(
			).descriptionMap(
				descriptionMap
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"upload"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).objectFieldSettings(
				objectFieldSettings
			).build());

		Map<Locale, String> labelMap = LocalizedMapUtil.getLocalizedMap(
			RandomTestUtil.randomString());

		objectField.setLabelMap(labelMap, LocaleUtil.getSiteDefault());

		objectField = _addOrUpdateCustomObjectField(
			objectField, objectFieldSettings);

		Assert.assertEquals(descriptionMap, objectField.getDescriptionMap());
		Assert.assertEquals(labelMap, objectField.getLabelMap());

		String attachmentDownloadActionKey =
			objectField.getAttachmentDownloadActionKey();

		Assert.assertNull(
			_resourceActionLocalService.fetchResourceAction(
				objectDefinition.getClassName(), attachmentDownloadActionKey));
		Assert.assertNull(
			_ploEntryLocalService.fetchPLOEntry(
				objectDefinition.getCompanyId(),
				"action." + attachmentDownloadActionKey,
				objectField.getDefaultLanguageId()));

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	private void _testAddOrUpdateSystemObjectFieldWithUnmodifiableSystemObjectDefinition()
		throws Exception {

		ObjectDefinition objectDefinition =
			_addUnmodifiableSystemObjectDefinition();

		String name = StringUtil.randomId();

		ObjectField objectField = _addOrUpdateSystemObjectField(
			null, objectDefinition.getObjectDefinitionId(),
			ObjectFieldConstants.BUSINESS_TYPE_TEXT, null, null,
			ObjectFieldConstants.DB_TYPE_STRING,
			HashMapBuilder.put(
				LocaleUtil.US, RandomTestUtil.randomString()
			).build(),
			false, false, LocalizedMapUtil.getLocalizedMap(name), false, name,
			false);

		Assert.assertEquals(
			StringPool.BLANK, objectField.getDescription(LocaleUtil.US));

		_objectDefinitionLocalService.deleteObjectDefinition(
			objectDefinition.getObjectDefinitionId());
	}

	private void _testUpdateObjectFieldDescriptionMap(
			Map<Locale, String> descriptionMap)
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		ObjectField objectField = _addCustomObjectField(
			new TextObjectFieldBuilder(
			).descriptionMap(
				HashMapBuilder.put(
					LocaleUtil.US, "This is the description of an object field."
				).build()
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).build());

		objectField = _objectFieldLocalService.updateObjectField(
			objectField.getExternalReferenceCode(),
			objectField.getObjectFieldId(), TestPropsValues.getUserId(), 0,
			objectDefinition.getObjectDefinitionId(),
			objectField.getBusinessType(), objectField.getDBColumnName(),
			objectField.getDBTableName(), objectField.getDBType(),
			descriptionMap, false, false, null, objectField.getLabelMap(),
			false, objectField.getName(), objectField.getReadOnly(), null,
			false, false, false, Collections.emptyList());

		Assert.assertEquals(
			"This is the description of an object field.",
			objectField.getDescription(LocaleUtil.US));
	}

	private void _testUpdateObjectFieldLabelMap() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		ObjectField objectField = _addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).build());

		Map<Locale, String> labelMap = LocalizedMapUtil.getLocalizedMap(
			RandomTestUtil.randomString(4001));

		objectField = _objectFieldLocalService.updateObjectField(
			objectField.getExternalReferenceCode(),
			objectField.getObjectFieldId(), TestPropsValues.getUserId(), 0,
			objectDefinition.getObjectDefinitionId(),
			objectField.getBusinessType(), objectField.getDBColumnName(),
			objectField.getDBTableName(), objectField.getDBType(),
			objectField.getDescriptionMap(), false, false, null, labelMap,
			false, objectField.getName(), objectField.getReadOnly(), null,
			false, false, false, Collections.emptyList());

		Assert.assertEquals(labelMap, objectField.getLabelMap());
	}

	private void _testUpdateObjectFieldWithObjectFieldMetadata()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		ObjectField objectField = _objectFieldLocalService.fetchObjectField(
			objectDefinition.getObjectDefinitionId(), "createDate");

		objectField = _objectFieldLocalService.updateObjectField(
			objectField.getExternalReferenceCode(),
			objectField.getObjectFieldId(), TestPropsValues.getUserId(),
			objectField.getListTypeDefinitionId(),
			objectDefinition.getObjectDefinitionId(),
			objectField.getBusinessType(), objectField.getDBColumnName(),
			objectField.getDBTableName(), objectField.getDBType(),
			HashMapBuilder.put(
				LocaleUtil.US, RandomTestUtil.randomString()
			).build(),
			objectField.isIndexed(), objectField.isIndexedAsKeyword(),
			objectField.getIndexedLanguageId(), objectField.getLabelMap(),
			objectField.isLocalized(), objectField.getName(),
			objectField.getReadOnly(),
			objectField.getReadOnlyConditionExpression(),
			objectField.isRequired(), objectField.isState(), true,
			objectField.getObjectFieldSettings());

		Assert.assertEquals(
			StringPool.BLANK, objectField.getDescription(LocaleUtil.US));
	}

	private ObjectField _updateReadOnlyObjectField(
			ObjectField objectField, String readOnly,
			String readOnlyConditionExpression)
		throws PortalException {

		return _objectFieldLocalService.addOrUpdateCustomObjectField(
			objectField.getExternalReferenceCode(),
			objectField.getObjectFieldId(), TestPropsValues.getUserId(),
			objectField.getListTypeDefinitionId(),
			objectField.getObjectDefinitionId(), objectField.getBusinessType(),
			objectField.getDBType(), objectField.getDescriptionMap(),
			objectField.isIndexed(), objectField.isIndexedAsKeyword(),
			objectField.getIndexedLanguageId(), objectField.getLabelMap(),
			objectField.isLocalized(), objectField.getName(), readOnly,
			readOnlyConditionExpression, objectField.isRequired(),
			objectField.isState(), objectField.getObjectFieldSettings());
	}

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@DeleteAfterTestRun
	private ListTypeDefinition _listTypeDefinition;

	@Inject
	private ListTypeDefinitionLocalService _listTypeDefinitionLocalService;

	private String _listTypeEntryKey;

	@Inject
	private NotificationTemplateLocalService _notificationTemplateLocalService;

	@Inject
	private ObjectActionLocalService _objectActionLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectFieldBusinessTypeRegistry _objectFieldBusinessTypeRegistry;

	@Inject
	private ObjectFieldLocalService _objectFieldLocalService;

	@Inject
	private ObjectFieldSettingLocalService _objectFieldSettingLocalService;

	@Inject
	private ObjectFilterLocalService _objectFilterLocalService;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	@Inject
	private PLOEntryLocalService _ploEntryLocalService;

	private final Map<String, String> _readOnlyObjectFieldDBTypes =
		HashMapBuilder.put(
			"createDate", ObjectFieldConstants.DB_TYPE_DATE
		).put(
			"creator", ObjectFieldConstants.DB_TYPE_STRING
		).put(
			"id", ObjectFieldConstants.DB_TYPE_LONG
		).put(
			"modifiedDate", ObjectFieldConstants.DB_TYPE_DATE
		).put(
			"status", ObjectFieldConstants.DB_TYPE_INTEGER
		).build();

	@Inject
	private ResourceActionLocalService _resourceActionLocalService;

}