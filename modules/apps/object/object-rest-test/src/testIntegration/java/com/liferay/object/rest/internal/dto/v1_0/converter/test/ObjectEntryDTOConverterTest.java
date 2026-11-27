/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.rest.internal.dto.v1_0.converter.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.list.type.entry.util.ListTypeEntryUtil;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.service.ListTypeDefinitionLocalService;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.field.builder.MultiselectPicklistObjectFieldBuilder;
import com.liferay.object.field.builder.PicklistObjectFieldBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.setting.util.ObjectFieldSettingUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntryVersion;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.rest.dto.v1_0.ListEntry;
import com.liferay.object.rest.dto.v1_0.ObjectEntry;
import com.liferay.object.rest.dto.v1_0.SystemProperties;
import com.liferay.object.rest.test.util.ObjectEntryTestUtil;
import com.liferay.object.rest.test.util.ObjectRelationshipTestUtil;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryVersionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DTOConverterRegistry;
import com.liferay.portal.vulcan.dto.converter.DefaultDTOConverterContext;
import com.liferay.portal.vulcan.fields.NestedFieldsContext;
import com.liferay.portal.vulcan.fields.NestedFieldsContextThreadLocal;
import com.liferay.portal.vulcan.scope.Scope;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Adolfo Pérez
 */
@RunWith(Arquillian.class)
public class ObjectEntryDTOConverterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-116074")
	public void testToDTO() throws Exception {
		_testToDTOWithObjectRelationship(
			ObjectRelationshipConstants.TYPE_ONE_TO_MANY);
		_testToDTOWithObjectRelationship(
			ObjectRelationshipConstants.TYPE_ONE_TO_ONE);
		_testToDTOWithPicklistObjectFields();
		_testToDTOWithTaxonomyCategoryWithoutViewPermission();
	}

	private void _testToDTOWithObjectRelationship(String type)
		throws Exception {

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					true, "LPD-108620")) {

			ObjectDefinition parentObjectDefinition =
				ObjectDefinitionTestUtil.publishObjectDefinition();

			com.liferay.object.model.ObjectEntry
				parentServiceBuilderObjectEntry =
					ObjectEntryTestUtil.addObjectEntry(
						parentObjectDefinition, Collections.emptyMap());

			ObjectDefinition childObjectDefinition =
				ObjectDefinitionTestUtil.publishObjectDefinition();

			ObjectRelationship objectRelationship =
				ObjectRelationshipTestUtil.addObjectRelationship(
					parentObjectDefinition, childObjectDefinition,
					TestPropsValues.getUserId(), type);

			ObjectField objectField = _objectFieldLocalService.getObjectField(
				objectRelationship.getObjectFieldId2());

			com.liferay.object.model.ObjectEntry
				childServiceBuilderObjectEntry =
					ObjectEntryTestUtil.addObjectEntry(
						childObjectDefinition,
						HashMapBuilder.<String, Serializable>put(
							objectField.getName(),
							parentServiceBuilderObjectEntry.getObjectEntryId()
						).build());

			NestedFieldsContext originalNestedFieldsContext =
				NestedFieldsContextThreadLocal.getNestedFieldsContext();

			try {
				NestedFieldsContextThreadLocal.setNestedFieldsContext(null);

				ObjectEntry childObjectEntry = _toDTO(
					childObjectDefinition, childServiceBuilderObjectEntry);

				Map<String, Object> properties =
					childObjectEntry.getProperties();

				Assert.assertEquals(
					parentServiceBuilderObjectEntry.getExternalReferenceCode(),
					properties.get(
						ObjectFieldSettingUtil.getValue(
							ObjectFieldSettingConstants.
								NAME_OBJECT_RELATIONSHIP_ERC_OBJECT_FIELD_NAME,
							objectField)));
				Assert.assertEquals(
					parentServiceBuilderObjectEntry.getObjectEntryId(),
					GetterUtil.getLong(properties.get(objectField.getName())));

				NestedFieldsContextThreadLocal.setNestedFieldsContext(
					new NestedFieldsContext(
						1, null,
						Collections.singletonList(objectRelationship.getName()),
						null, null, null));

				childObjectEntry = _toDTO(
					childObjectDefinition, childServiceBuilderObjectEntry);

				properties = childObjectEntry.getProperties();

				ObjectEntry parentObjectEntry = (ObjectEntry)properties.get(
					objectRelationship.getName());

				Assert.assertEquals(
					parentServiceBuilderObjectEntry.getExternalReferenceCode(),
					parentObjectEntry.getExternalReferenceCode());
			}
			finally {
				NestedFieldsContextThreadLocal.setNestedFieldsContext(
					originalNestedFieldsContext);
			}
		}
	}

	private void _testToDTOWithPicklistObjectFields() throws Exception {
		ListTypeDefinition listTypeDefinition =
			_listTypeDefinitionLocalService.addListTypeDefinition(
				null, TestPropsValues.getUserId(),
				RandomTestUtil.randomLocaleStringMap(), false,
				Arrays.asList(
					ListTypeEntryUtil.createListTypeEntry("listTypeEntryKey1"),
					ListTypeEntryUtil.createListTypeEntry("listTypeEntryKey2")),
				new ServiceContext());

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, true,
				ListUtil.fromArray(
					new MultiselectPicklistObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).listTypeDefinitionId(
						listTypeDefinition.getListTypeDefinitionId()
					).name(
						"multiselectPicklist"
					).build(),
					new PicklistObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).listTypeDefinitionId(
						listTypeDefinition.getListTypeDefinitionId()
					).name(
						"picklist"
					).build()),
				ObjectDefinitionConstants.SCOPE_SITE);

		_objectDefinitions.add(objectDefinition);

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryLocalService.addObjectEntry(
				TestPropsValues.getGroupId(), TestPropsValues.getUserId(),
				objectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null,
				HashMapBuilder.<String, Serializable>put(
					"multiselectPicklist",
					"listTypeEntryKey1, listTypeEntryKey2"
				).put(
					"picklist", "listTypeEntryKey1"
				).build(),
				ServiceContextTestUtil.getServiceContext(
					TestPropsValues.getGroupId()));

		ObjectEntry objectEntry = _toDTO(
			objectDefinition, serviceBuilderObjectEntry);

		Map<String, Object> properties = objectEntry.getProperties();

		List<ListEntry> listEntries = (List<ListEntry>)properties.get(
			"multiselectPicklist");

		Assert.assertEquals(
			"listTypeEntryKey1",
			listEntries.get(
				0
			).getKey());
		Assert.assertEquals(
			"listTypeEntryKey2",
			listEntries.get(
				1
			).getKey());

		Assert.assertEquals(listEntries.toString(), 2, listEntries.size());

		ListEntry listEntry = (ListEntry)properties.get("picklist");

		Assert.assertEquals("listTypeEntryKey1", listEntry.getKey());

		Group group = _groupLocalService.getGroup(
			serviceBuilderObjectEntry.getGroupId());

		Assert.assertEquals(
			group.getGroupId(), GetterUtil.getLong(objectEntry.getScopeId()));
		Assert.assertEquals(group.getGroupKey(), objectEntry.getScopeKey());

		SystemProperties systemProperties = objectEntry.getSystemProperties();

		Scope scope = systemProperties.getScope();

		Assert.assertEquals(
			group.getExternalReferenceCode(), scope.getExternalReferenceCode());
		Assert.assertEquals(Scope.Type.SITE, scope.getType());
	}

	private void _testToDTOWithTaxonomyCategoryWithoutViewPermission()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, false,
				ListUtil.fromArray(
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"text"
					).build()),
				ObjectDefinitionConstants.SCOPE_SITE);

		_objectDefinitions.add(objectDefinition);

		_group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(), serviceContext);

		AssetCategory assetCategory = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(), assetVocabulary.getVocabularyId(),
			serviceContext);

		serviceContext.setAssetCategoryIds(
			new long[] {assetCategory.getCategoryId()});

		com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry =
			_objectEntryLocalService.addObjectEntry(
				_group.getGroupId(), TestPropsValues.getUserId(),
				objectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, new HashMap<String, Serializable>(), serviceContext);

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			_user = UserTestUtil.addUser();

			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(_user));

			ObjectEntry objectEntry = _toDTO(
				objectDefinition, serviceBuilderObjectEntry);

			Assert.assertEquals(
				Arrays.toString(objectEntry.getTaxonomyCategoryBriefs()), 0,
				objectEntry.getTaxonomyCategoryBriefs().length);
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}

		ObjectEntry objectEntry = _toDTO(
			objectDefinition, serviceBuilderObjectEntry);

		Assert.assertEquals(
			Arrays.toString(objectEntry.getTaxonomyCategoryBriefs()), 1,
			objectEntry.getTaxonomyCategoryBriefs().length);
	}

	private ObjectEntry _toDTO(
			ObjectDefinition objectDefinition,
			com.liferay.object.model.ObjectEntry serviceBuilderObjectEntry)
		throws Exception {

		DTOConverter<com.liferay.object.model.ObjectEntry, ObjectEntry>
			dtoConverter =
				(DTOConverter
					<com.liferay.object.model.ObjectEntry, ObjectEntry>)
						_dtoConverterRegistry.getDTOConverter(
							com.liferay.object.model.ObjectEntry.class.
								getName());

		DefaultDTOConverterContext dtoConverterContext =
			new DefaultDTOConverterContext(
				_dtoConverterRegistry,
				serviceBuilderObjectEntry.getObjectEntryId(),
				LocaleUtil.getDefault(), null, null);

		dtoConverterContext.setAttribute("objectDefinition", objectDefinition);

		ObjectEntryVersion objectEntryVersion =
			_objectEntryVersionLocalService.fetchObjectEntryVersion(
				serviceBuilderObjectEntry.getObjectEntryId(), 1);

		if (objectEntryVersion != null) {
			dtoConverterContext.setAttribute(
				"objectEntryVersion", objectEntryVersion);
		}

		return dtoConverter.toDTO(
			dtoConverterContext, serviceBuilderObjectEntry);
	}

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Inject
	private DTOConverterRegistry _dtoConverterRegistry;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private ListTypeDefinitionLocalService _listTypeDefinitionLocalService;

	@DeleteAfterTestRun
	private final List<ObjectDefinition> _objectDefinitions = new ArrayList<>();

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectEntryVersionLocalService _objectEntryVersionLocalService;

	@Inject
	private ObjectFieldLocalService _objectFieldLocalService;

	@DeleteAfterTestRun
	private User _user;

}