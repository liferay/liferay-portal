/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.web.internal.info.item.updater.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.model.CommerceOrderItem;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.test.util.DLTestUtil;
import com.liferay.info.exception.InfoFormValidationException;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.field.RelatedInfoFieldValue;
import com.liferay.info.field.type.DateTimeInfoFieldType;
import com.liferay.info.field.type.FileInfoFieldType;
import com.liferay.info.field.type.RelationshipInfoFieldType;
import com.liferay.info.field.type.TextInfoFieldType;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.info.item.updater.InfoItemFieldValuesUpdater;
import com.liferay.info.localized.InfoLocalizedValue;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.definition.setting.builder.ObjectDefinitionSettingBuilder;
import com.liferay.object.field.builder.AttachmentObjectFieldBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.setting.builder.ObjectFieldSettingBuilder;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.info.item.util.ObjectEntryInfoItemUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFieldSetting;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.related.models.ObjectRelatedModelsProvider;
import com.liferay.object.related.models.ObjectRelatedModelsProviderRegistry;
import com.liferay.object.related.models.test.util.ObjectEntryTestUtil;
import com.liferay.object.rest.manager.v1_0.ObjectEntryManager;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryVersionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.object.test.util.ObjectRelationshipTestUtil;
import com.liferay.object.test.util.TreeTestUtil;
import com.liferay.object.tree.Node;
import com.liferay.object.tree.ObjectEntryTreeFactory;
import com.liferay.object.tree.Tree;
import com.liferay.object.web.internal.info.item.BaseObjectEntryInfoItemTestCase;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.InfoFormException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.OrganizationTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LinkedHashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.TempFileEntryUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.vulcan.aggregation.Aggregation;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.Serializable;

import java.math.BigDecimal;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Carolina Barbosa
 */
@RunWith(Arquillian.class)
public class ObjectEntryInfoItemFieldValuesUpdaterTest
	extends BaseObjectEntryInfoItemTestCase {

	@Test
	public void testUpdateFromInfoItemFieldValues() throws Exception {
		String name1 = RandomTestUtil.randomString();
		String name2 = RandomTestUtil.randomString();

		_updateFromInfoItemFieldValues(
			geInfoItemFieldValues(name1, name2), objectDefinition2,
			objectEntry2);

		assertObjectEntryValues(name1, name2);

		ObjectFieldUtil.addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"baker"
			).objectDefinitionId(
				objectDefinition2.getObjectDefinitionId()
			).userId(
				TestPropsValues.getUserId()
			).build());

		String value = RandomTestUtil.randomString();

		objectEntryLocalService.partialUpdateObjectEntry(
			TestPropsValues.getUserId(), objectEntry2.getObjectEntryId(),
			objectEntry2.getObjectEntryFolderId(),
			HashMapBuilder.<String, Serializable>put(
				"baker", value
			).build(),
			ServiceContextTestUtil.getServiceContext());

		_updateFromInfoItemFieldValues(
			geInfoItemFieldValues(name1, name2), objectDefinition2,
			objectEntryLocalService.getObjectEntry(
				objectEntry2.getObjectEntryId()));

		Map<String, Serializable> values = objectEntryLocalService.getValues(
			objectEntry2.getObjectEntryId());

		Assert.assertEquals(values.toString(), value, values.get("baker"));

		_testUpdateFromInfoItemFieldValuesWithDisplayDate();
	}

	@Test
	public void testUpdateFromInfoItemFieldValuesWithAssetCategorization()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"name"
					).build()),
				ObjectDefinitionConstants.SCOPE_SITE);

		long groupId = TestPropsValues.getGroupId();

		_assetVocabulary = _assetVocabularyLocalService.addVocabulary(
			TestPropsValues.getUserId(), groupId, RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(groupId));

		AssetCategory assetCategory = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), groupId, RandomTestUtil.randomString(),
			_assetVocabulary.getVocabularyId(),
			ServiceContextTestUtil.getServiceContext(groupId));

		String assetTagName = RandomTestUtil.randomString();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(groupId);

		serviceContext.setAssetCategoryIds(
			new long[] {assetCategory.getCategoryId()});
		serviceContext.setAssetTagNames(new String[] {assetTagName});

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			groupId, objectDefinition.getObjectDefinitionId(), serviceContext,
			HashMapBuilder.<String, Serializable>put(
				"name", RandomTestUtil.randomString()
			).build());

		String name = RandomTestUtil.randomString();

		_updateFromInfoItemFieldValues(
			InfoItemFieldValues.builder(
			).infoFieldValue(
				new InfoFieldValue<>(
					InfoField.builder(
					).infoFieldType(
						TextInfoFieldType.INSTANCE
					).namespace(
						ObjectField.class.getSimpleName()
					).name(
						"name"
					).build(),
					name)
			).build(),
			objectDefinition, objectEntry);

		Assert.assertEquals(
			name,
			MapUtil.getString(
				objectEntryLocalService.getValues(
					objectEntry.getObjectEntryId()),
				"name"));

		AssetEntry assetEntry = _assetEntryLocalService.getEntry(
			objectDefinition.getClassName(), objectEntry.getObjectEntryId());

		Assert.assertArrayEquals(
			new long[] {assetCategory.getCategoryId()},
			assetEntry.getCategoryIds());
		Assert.assertArrayEquals(
			new String[] {assetTagName}, assetEntry.getTagNames());

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@Test
	public void testUpdateFromInfoItemFieldValuesWithAttachmentField()
		throws Exception {

		_testUpdateFromInfoItemFieldValuesWithAttachmentObjectField(
			false, null);
		_testUpdateFromInfoItemFieldValuesWithAttachmentObjectField(
			true, StringPool.FORWARD_SLASH);
		_testUpdateFromInfoItemFieldValuesWithAttachmentObjectField(
			true, "/new/folder");
	}

	@FeatureFlag("LPD-116183")
	@Test
	public void testUpdateFromInfoItemFieldValuesWithHierarchy()
		throws Exception {

		Tree objectDefinitionTree = TreeTestUtil.createObjectDefinitionTree(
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

		Node objectDefinitionRootNode = objectDefinitionTree.getRootNode();

		ObjectDefinition objectDefinitionA =
			_objectDefinitionLocalService.getObjectDefinition(
				objectDefinitionRootNode.getPrimaryKey());

		objectDefinitionA.setEnableObjectEntryVersioning(true);

		_objectDefinitionLocalService.updateObjectDefinition(objectDefinitionA);

		TreeTestUtil.createObjectEntryTree(
			"1", _objectDefinitionLocalService, objectEntryLocalService,
			_objectFieldLocalService, _objectRelationshipLocalService,
			objectDefinitionRootNode.getPrimaryKey());

		ObjectDefinition objectDefinitionAA =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "C_AA");

		ObjectField objectFieldAA = ObjectFieldUtil.addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				RandomTestUtil.randomLocaleStringMap()
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				objectDefinitionAA.getObjectDefinitionId()
			).userId(
				TestPropsValues.getUserId()
			).build());

		ObjectRelationship objectRelationship =
			TreeTestUtil.getEdgeObjectRelationship(
				objectDefinitionAA, _objectRelationshipLocalService,
				objectDefinitionTree);

		ObjectField relationshipObjectField =
			_objectFieldLocalService.getObjectField(
				objectRelationship.getObjectFieldId2());

		ObjectEntry rootObjectEntry = _getObjectEntry("A1", "C_A");

		ObjectEntry siblingObjectEntryAA1 = ObjectEntryTestUtil.addObjectEntry(
			0, objectDefinitionAA.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				relationshipObjectField.getName(),
				rootObjectEntry.getObjectEntryId()
			).build());

		InfoField<TextInfoFieldType> infoField = InfoField.builder(
		).infoFieldType(
			TextInfoFieldType.INSTANCE
		).namespace(
			ObjectEntryInfoItemUtil.getInfoFieldNamespace(
				objectDefinitionAA, objectRelationship)
		).name(
			objectFieldAA.getName()
		).build();
		String value = RandomTestUtil.randomString();

		ObjectField objectFieldA = ObjectFieldUtil.addCustomObjectField(
			new TextObjectFieldBuilder(
			).labelMap(
				RandomTestUtil.randomLocaleStringMap()
			).name(
				"a" + RandomTestUtil.randomString()
			).objectDefinitionId(
				rootObjectEntry.getObjectDefinitionId()
			).userId(
				TestPropsValues.getUserId()
			).build());

		AssertUtils.assertFailure(
			InfoFormException.class, null,
			() -> _updateFromInfoItemFieldValues(
				InfoItemFieldValues.builder(
				).infoFieldValue(
					new InfoFieldValue<>(
						InfoField.builder(
						).infoFieldType(
							TextInfoFieldType.INSTANCE
						).namespace(
							ObjectField.class.getSimpleName()
						).name(
							objectFieldA.getName()
						).build(),
						RandomTestUtil.randomString(281))
				).infoFieldValue(
					new InfoFieldValue<>(
						infoField,
						new RelatedInfoFieldValue<>(
							HashMapBuilder.
								<RelatedInfoFieldValue.
									RelatedInfoFieldValueIdentifier,
								 InfoFieldValue<Object>>put(
									new RelatedInfoFieldValue.
										RelatedInfoFieldValueIdentifier(
											"AA1", "A1"),
									new InfoFieldValue<>(infoField, value)
								).build()))
				).build(),
				rootObjectEntry.getObjectDefinition(), rootObjectEntry));

		Assert.assertNotNull(
			objectEntryLocalService.fetchObjectEntry(
				siblingObjectEntryAA1.getObjectEntryId()));

		int objectEntryVersionsCount =
			_objectEntryVersionLocalService.getObjectEntryVersionsCount(
				rootObjectEntry.getObjectEntryId());

		_updateFromInfoItemFieldValues(
			InfoItemFieldValues.builder(
			).infoFieldValue(
				new InfoFieldValue<>(
					infoField,
					new RelatedInfoFieldValue<>(
						HashMapBuilder.
							<RelatedInfoFieldValue.
								RelatedInfoFieldValueIdentifier,
							 InfoFieldValue<Object>>put(
								new RelatedInfoFieldValue.
									RelatedInfoFieldValueIdentifier(
										"AA1", "A1"),
								new InfoFieldValue<>(infoField, value)
							).build()))
			).build(),
			rootObjectEntry.getObjectDefinition(), rootObjectEntry);

		Assert.assertNull(
			objectEntryLocalService.fetchObjectEntry(
				siblingObjectEntryAA1.getObjectEntryId()));
		Assert.assertEquals(
			objectEntryVersionsCount + 1,
			_objectEntryVersionLocalService.getObjectEntryVersionsCount(
				rootObjectEntry.getObjectEntryId()));

		ObjectEntryTreeFactory objectEntryTreeFactory =
			new ObjectEntryTreeFactory(
				objectEntryLocalService, _objectRelationshipLocalService);

		TreeTestUtil.assertObjectEntryTree(
			LinkedHashMapBuilder.put(
				"A1", new String[] {"AA1", "AB1"}
			).put(
				"AA1", new String[] {"AAA1", "AAB1"}
			).put(
				"AB1", new String[0]
			).put(
				"AAA1", new String[0]
			).put(
				"AAB1", new String[0]
			).build(),
			objectEntryTreeFactory.create(rootObjectEntry.getObjectEntryId()),
			objectEntryLocalService);

		ObjectEntry objectEntryAA1 = _getObjectEntry("AA1", "C_AA");

		Assert.assertEquals(
			value,
			MapUtil.getString(
				objectEntryAA1.getValues(), objectFieldAA.getName()));

		TreeTestUtil.deleteObjectDefinitionHierarchy(
			_objectDefinitionLocalService,
			new String[] {"C_A", "C_AA", "C_AB", "C_AAA", "C_AAB"},
			objectEntryLocalService, _objectRelationshipLocalService);
	}

	@Test
	public void testUpdateFromInfoItemFieldValuesWithLocalizedObjectField()
		throws Exception {

		String enValue = RandomTestUtil.randomString();

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).localized(
						true
					).name(
						"name"
					).build()));

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			0, objectDefinition.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"name_i18n",
				HashMapBuilder.put(
					"en_US", enValue
				).build()
			).build());

		String ptValue = RandomTestUtil.randomString();

		_updateFromInfoItemFieldValues(
			InfoItemFieldValues.builder(
			).infoFieldValue(
				new InfoFieldValue<>(
					InfoField.builder(
					).infoFieldType(
						TextInfoFieldType.INSTANCE
					).namespace(
						ObjectField.class.getSimpleName()
					).name(
						"name"
					).localizable(
						true
					).build(),
					InfoLocalizedValue.builder(
					).value(
						LocaleUtil.BRAZIL, ptValue
					).build())
			).build(),
			objectDefinition, objectEntry);

		Map<String, Serializable> values = objectEntryLocalService.getValues(
			objectEntry.getObjectEntryId());

		Map<String, Object> localizedValues = (Map<String, Object>)values.get(
			"name_i18n");

		Assert.assertEquals(enValue, localizedValues.get("en_US"));
		Assert.assertEquals(ptValue, localizedValues.get("pt_BR"));

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@Test
	public void testUpdateFromInfoItemFieldValuesWithManyToManyObjectRelationship()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"name"
					).build()));

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, objectDefinition2,
				objectDefinition,
				ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE,
				StringUtil.randomId(),
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY);

		ObjectEntry relatedObjectEntry1 = ObjectEntryTestUtil.addObjectEntry(
			0, objectDefinition.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"name", RandomTestUtil.randomString()
			).build());

		_objectRelationshipLocalService.addObjectRelationshipMappingTableValues(
			TestPropsValues.getUserId(),
			objectRelationship.getObjectRelationshipId(),
			objectEntry2.getObjectEntryId(),
			relatedObjectEntry1.getObjectEntryId(),
			ServiceContextTestUtil.getServiceContext());

		_updateFromInfoItemFieldValues(
			_getInfoItemFieldValues(objectRelationship, null),
			objectDefinition2, objectEntry2);

		_assertManyToManyObjectEntries(
			objectRelationship, relatedObjectEntry1.getObjectEntryId());

		ObjectEntry relatedObjectEntry2 = ObjectEntryTestUtil.addObjectEntry(
			0, objectDefinition.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"name", RandomTestUtil.randomString()
			).build());

		_updateFromInfoItemFieldValues(
			_getInfoItemFieldValues(
				objectRelationship,
				Collections.singletonList(
					String.valueOf(relatedObjectEntry2.getObjectEntryId()))),
			objectDefinition2, objectEntry2);

		_assertManyToManyObjectEntries(
			objectRelationship, relatedObjectEntry2.getObjectEntryId());

		AssertUtils.assertFailure(
			InfoFormValidationException.InvalidInfoFieldValue.class, null,
			() -> _updateFromInfoItemFieldValues(
				_getInfoItemFieldValues(
					objectRelationship,
					Collections.singletonList(
						String.valueOf(RandomTestUtil.randomLong()))),
				objectDefinition2, objectEntry2));

		_updateFromInfoItemFieldValues(
			_getInfoItemFieldValues(
				objectRelationship, Collections.emptyList()),
			objectDefinition2, objectEntry2);

		_assertManyToManyObjectEntries(objectRelationship);

		_objectRelationshipLocalService.addObjectRelationshipMappingTableValues(
			TestPropsValues.getUserId(),
			objectRelationship.getObjectRelationshipId(),
			objectEntry2.getObjectEntryId(),
			relatedObjectEntry1.getObjectEntryId(),
			ServiceContextTestUtil.getServiceContext());

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.USER);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), objectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(relatedObjectEntry1.getObjectEntryId()),
			role.getRoleId(), new String[] {ActionKeys.VIEW});
		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), objectDefinition2.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry2.getObjectEntryId()), role.getRoleId(),
			new String[] {ActionKeys.UPDATE, ActionKeys.VIEW});

		_user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			AssertUtils.assertFailure(
				InfoFormValidationException.InvalidInfoFieldValue.class, null,
				() -> _updateFromInfoItemFieldValues(
					_getInfoItemFieldValues(
						objectRelationship,
						Collections.singletonList(
							String.valueOf(
								relatedObjectEntry2.getObjectEntryId()))),
					objectDefinition2, objectEntry2));

			_assertManyToManyObjectEntries(
				objectRelationship, relatedObjectEntry1.getObjectEntryId());

			_resourcePermissionLocalService.setResourcePermissions(
				TestPropsValues.getCompanyId(), objectDefinition.getClassName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(relatedObjectEntry2.getObjectEntryId()),
				role.getRoleId(), new String[] {ActionKeys.VIEW});

			_updateFromInfoItemFieldValues(
				_getInfoItemFieldValues(
					objectRelationship,
					Collections.singletonList(
						String.valueOf(
							relatedObjectEntry2.getObjectEntryId()))),
				objectDefinition2, objectEntry2);
		}

		_assertManyToManyObjectEntries(
			objectRelationship, relatedObjectEntry2.getObjectEntryId());

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	@Test
	public void testUpdateFromInfoItemFieldValuesWithManyToManySystemObjectRelationship()
		throws Exception {

		// Commerce order item

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.USER);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), objectDefinition2.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry2.getObjectEntryId()), role.getRoleId(),
			new String[] {ActionKeys.UPDATE, ActionKeys.VIEW});

		_user = UserTestUtil.addUser();

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(
				TestPropsValues.getCompanyId());

		CommerceChannel commerceChannel = CommerceTestUtil.addCommerceChannel(
			TestPropsValues.getGroupId(), commerceCurrency.getCode());

		CPInstance cpInstance = CPTestUtil.addCPInstance(
			TestPropsValues.getGroupId());

		CommerceTestUtil.updateBackOrderCPDefinitionInventory(
			cpInstance.getCPDefinition());

		CommerceOrder commerceOrder1 = CommerceTestUtil.addB2CCommerceOrder(
			TestPropsValues.getUserId(), commerceChannel.getGroupId(),
			commerceCurrency);

		CommerceOrderItem commerceOrderItem1 =
			CommerceTestUtil.addCommerceOrderItem(
				commerceOrder1.getCommerceOrderId(),
				cpInstance.getCPInstanceId(), BigDecimal.ONE);

		CommerceOrder commerceOrder2 = CommerceTestUtil.addB2CCommerceOrder(
			_user.getUserId(), commerceChannel.getGroupId(), commerceCurrency);

		CommerceOrderItem commerceOrderItem2 =
			CommerceTestUtil.addCommerceOrderItem(
				commerceOrder2.getCommerceOrderId(),
				cpInstance.getCPInstanceId(), BigDecimal.ONE);

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.fetchSystemObjectDefinition(
				TestPropsValues.getCompanyId(), "CommerceOrderItem");

		ObjectRelationship objectRelationship1 =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, objectDefinition2,
				objectDefinition,
				ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE,
				StringUtil.randomId(),
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			AssertUtils.assertFailure(
				InfoFormValidationException.InvalidInfoFieldValue.class, null,
				() -> _updateFromInfoItemFieldValues(
					_getInfoItemFieldValues(
						objectRelationship1,
						Collections.singletonList(
							String.valueOf(
								commerceOrderItem1.getCommerceOrderItemId()))),
					objectDefinition2, objectEntry2));

			_updateFromInfoItemFieldValues(
				_getInfoItemFieldValues(
					objectRelationship1,
					Collections.singletonList(
						String.valueOf(
							commerceOrderItem2.getCommerceOrderItemId()))),
				objectDefinition2, objectEntry2);
		}

		ObjectRelatedModelsProvider<CommerceOrderItem>
			objectRelatedModelsProvider1 =
				_objectRelatedModelsProviderRegistry.
					getObjectRelatedModelsProvider(
						objectDefinition.getClassName(),
						TestPropsValues.getCompanyId(),
						ObjectRelationshipConstants.TYPE_MANY_TO_MANY);

		List<CommerceOrderItem> commerceOrderItems =
			objectRelatedModelsProvider1.getRelatedModels(
				0, objectRelationship1.getObjectRelationshipId(), null, false,
				objectEntry2.getObjectEntryId(), null, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, null);

		CommerceOrderItem commerceOrderItem3 = commerceOrderItems.get(0);

		Assert.assertEquals(
			commerceOrderItem2.getCommerceOrderItemId(),
			commerceOrderItem3.getCommerceOrderItemId());

		Assert.assertEquals(
			commerceOrderItems.toString(), 1, commerceOrderItems.size());

		// Organization

		_organization = OrganizationTestUtil.addOrganization();

		objectDefinition =
			_objectDefinitionLocalService.fetchSystemObjectDefinition(
				TestPropsValues.getCompanyId(), "Organization");

		ObjectRelationship objectRelationship2 =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, objectDefinition2,
				objectDefinition,
				ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE,
				StringUtil.randomId(),
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			AssertUtils.assertFailure(
				InfoFormValidationException.InvalidInfoFieldValue.class, null,
				() -> _updateFromInfoItemFieldValues(
					_getInfoItemFieldValues(
						objectRelationship2,
						Collections.singletonList(
							String.valueOf(_organization.getOrganizationId()))),
					objectDefinition2, objectEntry2));

			_resourcePermissionLocalService.setResourcePermissions(
				TestPropsValues.getCompanyId(), Organization.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(_organization.getOrganizationId()),
				role.getRoleId(), new String[] {ActionKeys.VIEW});

			_updateFromInfoItemFieldValues(
				_getInfoItemFieldValues(
					objectRelationship2,
					Collections.singletonList(
						String.valueOf(_organization.getOrganizationId()))),
				objectDefinition2, objectEntry2);
		}

		ObjectRelatedModelsProvider<Organization> objectRelatedModelsProvider2 =
			_objectRelatedModelsProviderRegistry.getObjectRelatedModelsProvider(
				objectDefinition.getClassName(), TestPropsValues.getCompanyId(),
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY);

		List<Organization> organizations =
			objectRelatedModelsProvider2.getRelatedModels(
				0, objectRelationship2.getObjectRelationshipId(), null, false,
				objectEntry2.getObjectEntryId(), null, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, null);

		Organization organization = organizations.get(0);

		Assert.assertEquals(
			_organization.getOrganizationId(),
			organization.getOrganizationId());

		Assert.assertEquals(organizations.toString(), 1, organizations.size());
	}

	@Test
	public void testUpdateFromInfoItemFieldValuesWithNestedManyToManyObjectRelationship()
		throws Exception {

		_testUpdateFromInfoItemFieldValuesWithNestedManyToManyObjectRelationship(
			ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT);
		_testUpdateFromInfoItemFieldValuesWithNestedManyToManyObjectRelationship(
			TestObjectEntryManager.STORAGE_TYPE);
	}

	@Test
	public void testUpdateFromInfoItemFieldValuesWithNondefaultStorageType()
		throws Exception {

		TestObjectEntryManager testObjectEntryManager =
			new TestObjectEntryManager();

		ServiceRegistration<ObjectEntryManager> serviceRegistration = _register(
			testObjectEntryManager);

		ObjectDefinition objectDefinition = _publishObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"name"
				).build()),
			TestObjectEntryManager.STORAGE_TYPE);

		ObjectEntry objectEntry = objectEntryLocalService.createObjectEntry(0);

		objectEntry.setExternalReferenceCode(RandomTestUtil.randomString());
		objectEntry.setCompanyId(TestPropsValues.getCompanyId());
		objectEntry.setObjectDefinitionId(
			objectDefinition.getObjectDefinitionId());
		objectEntry.setValues(new HashMap<>());

		String value = RandomTestUtil.randomString();

		_updateFromInfoItemFieldValues(
			InfoItemFieldValues.builder(
			).infoFieldValue(
				new InfoFieldValue<>(
					InfoField.builder(
					).infoFieldType(
						TextInfoFieldType.INSTANCE
					).namespace(
						ObjectField.class.getSimpleName()
					).name(
						"name"
					).build(),
					value)
			).build(),
			objectDefinition, objectEntry);

		com.liferay.object.rest.dto.v1_0.ObjectEntry dtoObjectEntry =
			testObjectEntryManager.getDTOObjectEntry();

		Assert.assertEquals(
			objectEntry.getExternalReferenceCode(),
			dtoObjectEntry.getExternalReferenceCode());

		Map<String, Object> properties = dtoObjectEntry.getProperties();

		Assert.assertEquals(value, properties.get("name"));

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);

		serviceRegistration.unregister();
	}

	@Test
	public void testUpdateFromInfoItemFieldValuesWithObjectRelationship()
		throws Exception {

		ObjectDefinition childObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"text"
					).build()));
		String childTextValue = RandomTestUtil.randomString();
		String enValue = RandomTestUtil.randomString();
		String externalReferenceCode = StringUtil.randomId();
		ObjectDefinition parentObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).localized(
						true
					).name(
						"text"
					).build()));
		String ptValue = RandomTestUtil.randomString();

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.addObjectRelationship(
				null, TestPropsValues.getUserId(),
				parentObjectDefinition.getObjectDefinitionId(),
				childObjectDefinition.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, true,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				StringUtil.randomId(), false,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);
		ObjectEntry parentObjectEntry = ObjectEntryTestUtil.addObjectEntry(
			0, parentObjectDefinition.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"text_i18n",
				HashMapBuilder.put(
					"en_US", enValue
				).build()
			).build());

		String namespace = ObjectEntryInfoItemUtil.getInfoFieldNamespace(
			childObjectDefinition, objectRelationship);

		_updateFromInfoItemFieldValues(
			InfoItemFieldValues.builder(
			).infoFieldValue(
				new InfoFieldValue<>(
					InfoField.builder(
					).infoFieldType(
						TextInfoFieldType.INSTANCE
					).namespace(
						ObjectField.class.getSimpleName()
					).name(
						"text"
					).localizable(
						true
					).build(),
					InfoLocalizedValue.builder(
					).value(
						LocaleUtil.BRAZIL, ptValue
					).value(
						LocaleUtil.US, enValue
					).build())
			).infoFieldValue(
				new InfoFieldValue<>(
					InfoField.builder(
					).infoFieldType(
						TextInfoFieldType.INSTANCE
					).namespace(
						namespace
					).name(
						"text"
					).build(),
					new RelatedInfoFieldValue<>(
						HashMapBuilder.
							<RelatedInfoFieldValue.
								RelatedInfoFieldValueIdentifier,
							 InfoFieldValue<Object>>put(
								new RelatedInfoFieldValue.
									RelatedInfoFieldValueIdentifier(
										externalReferenceCode,
										parentObjectEntry.
											getExternalReferenceCode()),
								new InfoFieldValue<>(
									InfoField.builder(
									).infoFieldType(
										TextInfoFieldType.INSTANCE
									).namespace(
										namespace
									).name(
										"text"
									).build(),
									childTextValue)
							).build()))
			).build(),
			parentObjectDefinition, parentObjectEntry);

		Map<String, Serializable> values = objectEntryLocalService.getValues(
			parentObjectEntry.getObjectEntryId());

		Map<String, Object> localizedValues = (Map<String, Object>)values.get(
			"text_i18n");

		Assert.assertEquals(enValue, localizedValues.get("en_US"));
		Assert.assertEquals(ptValue, localizedValues.get("pt_BR"));

		List<ObjectEntry> objectEntries =
			objectEntryLocalService.getObjectEntries(
				0, childObjectDefinition.getObjectDefinitionId(),
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		ObjectEntry childObjectEntry = objectEntries.get(0);

		Assert.assertEquals(
			childTextValue,
			MapUtil.getString(childObjectEntry.getValues(), "text"));

		Assert.assertEquals(objectEntries.toString(), 1, objectEntries.size());

		objectRelationship =
			_objectRelationshipLocalService.updateObjectRelationship(
				objectRelationship.getExternalReferenceCode(),
				objectRelationship.getObjectRelationshipId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_CASCADE, null, false,
				objectRelationship.getLabelMap(), null);

		_objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship);

		_objectDefinitionLocalService.deleteObjectDefinition(
			childObjectDefinition);
		_objectDefinitionLocalService.deleteObjectDefinition(
			parentObjectDefinition);
	}

	private ObjectDefinition _addCMSObjectDefinition(
			long storageDepotGroupId, boolean showFilesInLibrary,
			String storageDLFolderPath)
		throws Exception {

		Group group = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		List<ObjectFieldSetting> objectFieldSettings = new ArrayList<>();

		objectFieldSettings.add(
			new ObjectFieldSettingBuilder(
			).name(
				ObjectFieldSettingConstants.NAME_ACCEPTED_FILE_EXTENSIONS
			).value(
				"txt"
			).build());
		objectFieldSettings.add(
			new ObjectFieldSettingBuilder(
			).name(
				ObjectFieldSettingConstants.NAME_FILE_SOURCE
			).value(
				ObjectFieldSettingConstants.
					VALUE_USER_COMPUTER_TO_CMS_BASIC_DOCUMENT
			).build());
		objectFieldSettings.add(
			new ObjectFieldSettingBuilder(
			).name(
				ObjectFieldSettingConstants.NAME_MAX_FILE_SIZE
			).value(
				"100"
			).build());
		objectFieldSettings.add(
			new ObjectFieldSettingBuilder(
			).name(
				ObjectFieldSettingConstants.NAME_SHOW_FILES_IN_LIBRARY
			).value(
				String.valueOf(showFilesInLibrary)
			).build());

		if (showFilesInLibrary) {
			objectFieldSettings.add(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_STORAGE_DEPOT_GROUP
				).value(
					String.valueOf(storageDepotGroupId)
				).build());
			objectFieldSettings.add(
				new ObjectFieldSettingBuilder(
				).name(
					ObjectFieldSettingConstants.NAME_STORAGE_DL_FOLDER_PATH
				).value(
					storageDLFolderPath
				).build());
		}

		ObjectFolder objectFolder =
			_objectFolderLocalService.getObjectFolderByExternalReferenceCode(
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
				group.getCompanyId());

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.addCustomObjectDefinition(
				null, TestPropsValues.getUserId(),
				objectFolder.getObjectFolderId(), null, null, true, false, true,
				false, true, false, false, false, false, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.getRandomName(), null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				true, ObjectDefinitionConstants.SCOPE_DEPOT,
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
				Collections.singletonList(
					new ObjectDefinitionSettingBuilder(
					).name(
						ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS
					).value(
						StringPool.TRUE
					).build()),
				Arrays.asList(
					new AttachmentObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"attachment"
					).objectFieldSettings(
						objectFieldSettings
					).build(),
					new TextObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap(
							RandomTestUtil.randomString())
					).name(
						"title"
					).build()),
				Collections.emptyList(),
				ServiceContextTestUtil.getServiceContext());

		return _objectDefinitionLocalService.publishCustomObjectDefinition(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId());
	}

	private FileEntry _addTempFileEntry(long groupId) throws Exception {
		return TempFileEntryUtil.addTempFileEntry(
			groupId, TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			TempFileEntryUtil.getTempFileName("document.txt"),
			FileUtil.createTempFile(DLTestUtil.randomTextFileBytes()),
			ContentTypes.TEXT_PLAIN);
	}

	private void _assertManyToManyObjectEntries(
			ObjectRelationship objectRelationship, long... objectEntryIds)
		throws Exception {

		List<ObjectEntry> objectEntries =
			objectEntryLocalService.getManyToManyObjectEntries(
				0, objectRelationship.getObjectRelationshipId(),
				objectEntry2.getObjectEntryId(), true, false, null,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		for (int i = 0; i < objectEntryIds.length; i++) {
			ObjectEntry objectEntry = objectEntries.get(i);

			Assert.assertEquals(
				objectEntryIds[i], objectEntry.getObjectEntryId());
		}

		Assert.assertEquals(
			objectEntries.toString(), objectEntryIds.length,
			objectEntries.size());
	}

	private List<ObjectEntry> _getCMSBasicDocumentObjectEntries(
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			String title)
		throws Exception {

		return ListUtil.filter(
			objectEntryLocalService.getObjectEntries(
				objectEntry.getGroupId(),
				objectDefinition.getObjectDefinitionId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS),
			curObjectEntry -> StringUtil.equals(
				title, MapUtil.getString(curObjectEntry.getValues(), "title")));
	}

	private ObjectEntryFolder _getExpectedObjectEntryFolder(
			ObjectEntry objectEntry, String storageDLFolderPath)
		throws Exception {

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				getObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES,
					objectEntry.getGroupId(), objectEntry.getCompanyId());

		for (String name :
				StringUtil.split(storageDLFolderPath, CharPool.FORWARD_SLASH)) {

			if (Validator.isNull(name)) {
				continue;
			}

			objectEntryFolder =
				_objectEntryFolderLocalService.fetchObjectEntryFolder(
					objectEntry.getGroupId(), objectEntry.getCompanyId(),
					objectEntryFolder.getObjectEntryFolderId(), name);

			Assert.assertNotNull(name, objectEntryFolder);
		}

		return objectEntryFolder;
	}

	private InfoItemFieldValues _getInfoItemFieldValues(
		ObjectRelationship objectRelationship,
		List<String> relatedObjectEntryIds) {

		InfoItemFieldValues.Builder builder = InfoItemFieldValues.builder(
		).infoFieldValue(
			new InfoFieldValue<>(
				InfoField.builder(
				).infoFieldType(
					TextInfoFieldType.INSTANCE
				).namespace(
					ObjectField.class.getSimpleName()
				).name(
					"name"
				).build(),
				RandomTestUtil.randomString())
		);

		if (relatedObjectEntryIds == null) {
			return builder.build();
		}

		builder.infoFieldValue(
			new InfoFieldValue<>(
				InfoField.builder(
				).infoFieldType(
					RelationshipInfoFieldType.INSTANCE
				).namespace(
					ObjectField.class.getSimpleName()
				).name(
					ObjectRelationshipConstants.
						OBJECT_RELATIONSHIP_FIELD_NAME_PREFIX +
							objectRelationship.getName()
				).attribute(
					RelationshipInfoFieldType.MULTIPLE, true
				).build(),
				relatedObjectEntryIds));

		return builder.build();
	}

	private ObjectEntry _getObjectEntry(
			String externalReferenceCode, String objectDefinitionName)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), objectDefinitionName);

		return objectEntryLocalService.getObjectEntry(
			externalReferenceCode, 0, objectDefinition.getObjectDefinitionId());
	}

	private int _getObjectEntryFoldersCount(
		ObjectEntryFolder objectEntryFolder) {

		return _objectEntryFolderLocalService.getObjectEntryFoldersCount(
			objectEntryFolder.getGroupId(), objectEntryFolder.getCompanyId(),
			objectEntryFolder.getObjectEntryFolderId());
	}

	private ObjectDefinition _publishObjectDefinition(
			List<ObjectField> objectFields, String storageType)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.addCustomObjectDefinition(
				null, TestPropsValues.getUserId(), 0, null, null, false, false,
				true, false, true, false, false, false, false, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.getRandomName(), null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				true, ObjectDefinitionConstants.SCOPE_COMPANY, storageType,
				Collections.emptyList(), objectFields, Collections.emptyList(),
				ServiceContextTestUtil.getServiceContext());

		return _objectDefinitionLocalService.publishCustomObjectDefinition(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId());
	}

	private ServiceRegistration<ObjectEntryManager> _register(
		ObjectEntryManager objectEntryManager) {

		Bundle bundle = FrameworkUtil.getBundle(
			ObjectEntryInfoItemFieldValuesUpdaterTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		return bundleContext.registerService(
			ObjectEntryManager.class, objectEntryManager, null);
	}

	private void _testUpdateFromInfoItemFieldValuesWithAttachmentObjectField(
			boolean showFilesInLibrary, String storageDLFolderPath)
		throws Exception {

		Group group = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());

		ObjectDefinition objectDefinition = _addCMSObjectDefinition(
			depotEntry.getGroupId(), showFilesInLibrary, storageDLFolderPath);

		ObjectDefinition cmsBasicDocumentObjectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_DOCUMENT", group.getCompanyId());

		FileEntry tempFileEntry = _addTempFileEntry(depotEntry.getGroupId());

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			depotEntry.getGroupId(), objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			HashMapBuilder.<String, Serializable>put(
				"title", RandomTestUtil.randomString()
			).build());

		int objectEntriesCount = objectEntryLocalService.getObjectEntriesCount(
			cmsBasicDocumentObjectDefinition.getObjectDefinitionId());

		_updateFromInfoItemFieldValues(
			InfoItemFieldValues.builder(
			).infoFieldValue(
				new InfoFieldValue<>(
					InfoField.builder(
					).infoFieldType(
						FileInfoFieldType.INSTANCE
					).namespace(
						ObjectField.class.getSimpleName()
					).name(
						"attachment"
					).build(),
					tempFileEntry.getFileEntryId())
			).build(),
			objectDefinition, objectEntry);

		objectEntry = objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		if (showFilesInLibrary) {
			long expectedObjectEntryFolderId = 0;

			String expectedTitle = TempFileEntryUtil.getOriginalTempFileName(
				tempFileEntry.getFileName());

			List<ObjectEntry> cmsBasicDocumentObjectEntries =
				_getCMSBasicDocumentObjectEntries(
					cmsBasicDocumentObjectDefinition, objectEntry,
					expectedTitle);

			long fileEntryId = MapUtil.getLong(
				objectEntry.getValues(), "attachment");

			Assert.assertNotEquals(tempFileEntry.getFileEntryId(), fileEntryId);

			Assert.assertEquals(
				objectEntriesCount + 1,
				objectEntryLocalService.getObjectEntriesCount(
					cmsBasicDocumentObjectDefinition.getObjectDefinitionId()));

			ObjectEntry cmsBasicDocumentObjectEntry =
				cmsBasicDocumentObjectEntries.get(0);

			Assert.assertEquals(
				cmsBasicDocumentObjectDefinition.getObjectDefinitionId(),
				cmsBasicDocumentObjectEntry.getObjectDefinitionId());
			Assert.assertEquals(
				expectedTitle,
				MapUtil.getString(
					cmsBasicDocumentObjectEntry.getValues(), "title"));

			if (Validator.isNotNull(storageDLFolderPath)) {
				ObjectEntryFolder filesObjectEntryFolder =
					_objectEntryFolderLocalService.
						getObjectEntryFolderByExternalReferenceCode(
							ObjectEntryFolderConstants.
								EXTERNAL_REFERENCE_CODE_FILES,
							objectEntry.getGroupId(),
							objectEntry.getCompanyId());

				ObjectEntryFolder expectedObjectEntryFolder =
					_getExpectedObjectEntryFolder(
						objectEntry, storageDLFolderPath);

				expectedObjectEntryFolderId =
					expectedObjectEntryFolder.getObjectEntryFolderId();

				Assert.assertEquals(
					expectedObjectEntryFolderId,
					cmsBasicDocumentObjectEntry.getObjectEntryFolderId());

				if (StringUtil.equals(
						storageDLFolderPath, StringPool.FORWARD_SLASH)) {

					int objectEntryFoldersCount = _getObjectEntryFoldersCount(
						filesObjectEntryFolder);

					Assert.assertEquals(
						expectedObjectEntryFolderId,
						filesObjectEntryFolder.getObjectEntryFolderId());
					Assert.assertEquals(0, objectEntryFoldersCount);
				}
			}

			Assert.assertEquals(
				cmsBasicDocumentObjectEntries.toString(), 1,
				cmsBasicDocumentObjectEntries.size());

			_updateFromInfoItemFieldValues(
				InfoItemFieldValues.builder(
				).infoFieldValue(
					new InfoFieldValue<>(
						InfoField.builder(
						).infoFieldType(
							FileInfoFieldType.INSTANCE
						).namespace(
							ObjectField.class.getSimpleName()
						).name(
							"attachment"
						).build(),
						fileEntryId)
				).build(),
				objectDefinition, objectEntry);

			Assert.assertEquals(
				objectEntriesCount + 1,
				objectEntryLocalService.getObjectEntriesCount(
					cmsBasicDocumentObjectDefinition.getObjectDefinitionId()));

			if (Validator.isNotNull(storageDLFolderPath)) {
				ObjectEntryFolder expectedObjectEntryFolder =
					_getExpectedObjectEntryFolder(
						objectEntry, storageDLFolderPath);

				Assert.assertEquals(
					expectedObjectEntryFolderId,
					expectedObjectEntryFolder.getObjectEntryFolderId());

				if (StringUtil.equals(
						storageDLFolderPath, StringPool.FORWARD_SLASH)) {

					ObjectEntryFolder filesObjectEntryFolder =
						_objectEntryFolderLocalService.
							getObjectEntryFolderByExternalReferenceCode(
								ObjectEntryFolderConstants.
									EXTERNAL_REFERENCE_CODE_FILES,
								objectEntry.getGroupId(),
								objectEntry.getCompanyId());

					Assert.assertEquals(
						expectedObjectEntryFolderId,
						filesObjectEntryFolder.getObjectEntryFolderId());
					Assert.assertEquals(
						0, _getObjectEntryFoldersCount(filesObjectEntryFolder));
				}
			}
		}
		else {
			Assert.assertEquals(
				objectEntriesCount,
				objectEntryLocalService.getObjectEntriesCount(
					cmsBasicDocumentObjectDefinition.getObjectDefinitionId()));
		}

		_objectDefinitionLocalService.deleteObjectDefinition(objectDefinition);
	}

	private void _testUpdateFromInfoItemFieldValuesWithDisplayDate()
		throws Exception {

		_user = UserTestUtil.addUser();

		_user.setTimeZoneId("America/Sao_Paulo");

		_user = _userLocalService.updateUser(_user);

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		ThemeDisplay themeDisplay = serviceContext.getThemeDisplay();

		themeDisplay.setTimeZone(_user.getTimeZone());
		themeDisplay.setUser(_user);

		// Display date

		LocalDateTime localDateTime = LocalDateTime.now(
		).minusDays(
			1
		).truncatedTo(
			ChronoUnit.MINUTES
		);

		_updateFromInfoItemFieldValues(
			InfoItemFieldValues.builder(
			).infoFieldValue(
				new InfoFieldValue<>(
					InfoField.builder(
					).infoFieldType(
						DateTimeInfoFieldType.INSTANCE
					).namespace(
						ObjectField.class.getSimpleName()
					).name(
						"displayDate"
					).build(),
					localDateTime)
			).build(),
			objectDefinition2, objectEntry2);

		objectEntry2 = objectEntryLocalService.getObjectEntry(
			objectEntry2.getObjectEntryId());

		ZonedDateTime zonedDateTime = localDateTime.atZone(
			ZoneId.of(_user.getTimeZoneId()));

		Date displayDate = objectEntry2.getDisplayDate();

		Assert.assertEquals(zonedDateTime.toInstant(), displayDate.toInstant());

		// No display date

		_updateFromInfoItemFieldValues(
			geInfoItemFieldValues(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()),
			objectDefinition2, objectEntry2);

		objectEntry2 = objectEntryLocalService.getObjectEntry(
			objectEntry2.getObjectEntryId());

		displayDate = objectEntry2.getDisplayDate();

		Assert.assertEquals(zonedDateTime.toInstant(), displayDate.toInstant());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, objectEntry2.getStatus());
	}

	private void
			_testUpdateFromInfoItemFieldValuesWithNestedManyToManyObjectRelationship(
				String storageType)
		throws Exception {

		TestObjectEntryManager testObjectEntryManager =
			new TestObjectEntryManager();

		ServiceRegistration<ObjectEntryManager> serviceRegistration = _register(
			testObjectEntryManager);

		ObjectDefinition childObjectDefinition = _publishObjectDefinition(
			Collections.singletonList(
				new TextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"text"
				).build()),
			storageType);
		ObjectDefinition parentObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"text"
					).build()));

		String namespace = ObjectEntryInfoItemUtil.getInfoFieldNamespace(
			childObjectDefinition,
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, parentObjectDefinition,
				childObjectDefinition,
				ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE,
				StringUtil.randomId(),
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY));

		ObjectDefinition relatedObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					new TextObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"text"
					).build()));

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectRelationshipLocalService, childObjectDefinition,
				relatedObjectDefinition,
				ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE,
				StringUtil.randomId(),
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY);

		InfoField<RelationshipInfoFieldType> relationshipInfoField =
			InfoField.builder(
			).infoFieldType(
				RelationshipInfoFieldType.INSTANCE
			).namespace(
				namespace
			).name(
				ObjectRelationshipConstants.
					OBJECT_RELATIONSHIP_FIELD_NAME_PREFIX +
						objectRelationship.getName()
			).attribute(
				RelationshipInfoFieldType.MULTIPLE, true
			).build();

		ObjectEntry parentObjectEntry = ObjectEntryTestUtil.addObjectEntry(
			0, parentObjectDefinition.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"text", RandomTestUtil.randomString()
			).build());

		RelatedInfoFieldValue.RelatedInfoFieldValueIdentifier
			relatedInfoFieldValueIdentifier =
				new RelatedInfoFieldValue.RelatedInfoFieldValueIdentifier(
					StringUtil.randomId(),
					parentObjectEntry.getExternalReferenceCode());

		ObjectEntry relatedObjectEntry = ObjectEntryTestUtil.addObjectEntry(
			0, relatedObjectDefinition.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				"text", RandomTestUtil.randomString()
			).build());

		InfoField<TextInfoFieldType> textInfoField = InfoField.builder(
		).infoFieldType(
			TextInfoFieldType.INSTANCE
		).namespace(
			namespace
		).name(
			"text"
		).build();

		_updateFromInfoItemFieldValues(
			InfoItemFieldValues.builder(
			).infoFieldValue(
				new InfoFieldValue<>(
					InfoField.builder(
					).infoFieldType(
						TextInfoFieldType.INSTANCE
					).namespace(
						ObjectField.class.getSimpleName()
					).name(
						"text"
					).build(),
					RandomTestUtil.randomString())
			).infoFieldValue(
				new InfoFieldValue<>(
					relationshipInfoField,
					new RelatedInfoFieldValue<>(
						HashMapBuilder.
							<RelatedInfoFieldValue.
								RelatedInfoFieldValueIdentifier,
							 InfoFieldValue<Object>>put(
								relatedInfoFieldValueIdentifier,
								new InfoFieldValue<>(
									relationshipInfoField,
									Collections.singletonList(
										String.valueOf(
											relatedObjectEntry.
												getObjectEntryId())))
							).build()))
			).infoFieldValue(
				new InfoFieldValue<>(
					textInfoField,
					new RelatedInfoFieldValue<>(
						HashMapBuilder.
							<RelatedInfoFieldValue.
								RelatedInfoFieldValueIdentifier,
							 InfoFieldValue<Object>>put(
								relatedInfoFieldValueIdentifier,
								new InfoFieldValue<>(
									textInfoField,
									RandomTestUtil.randomString())
							).build()))
			).build(),
			parentObjectDefinition, parentObjectEntry);

		if (childObjectDefinition.isDefaultStorageType()) {
			ObjectEntry childObjectEntry = _getObjectEntry(
				relatedInfoFieldValueIdentifier.getExternalReferenceCode(),
				childObjectDefinition.getName());

			List<ObjectEntry> objectEntries =
				objectEntryLocalService.getManyToManyObjectEntries(
					childObjectEntry.getGroupId(),
					objectRelationship.getObjectRelationshipId(),
					childObjectEntry.getObjectEntryId(), true, false, null,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS);

			ObjectEntry objectEntry = objectEntries.get(0);

			Assert.assertEquals(
				relatedObjectEntry.getObjectEntryId(),
				objectEntry.getObjectEntryId());

			Assert.assertEquals(
				objectEntries.toString(), 1, objectEntries.size());
		}
		else {
			com.liferay.object.rest.dto.v1_0.ObjectEntry dtoObjectEntry =
				testObjectEntryManager.getDTOObjectEntry();

			Assert.assertEquals(
				relatedInfoFieldValueIdentifier.getExternalReferenceCode(),
				dtoObjectEntry.getExternalReferenceCode());
		}

		_objectDefinitionLocalService.deleteObjectDefinition(
			childObjectDefinition);
		_objectDefinitionLocalService.deleteObjectDefinition(
			parentObjectDefinition);
		_objectDefinitionLocalService.deleteObjectDefinition(
			relatedObjectDefinition);

		serviceRegistration.unregister();
	}

	private void _updateFromInfoItemFieldValues(
			InfoItemFieldValues infoItemFieldValues,
			ObjectDefinition objectDefinition, ObjectEntry objectEntry)
		throws Exception {

		InfoItemFieldValuesUpdater<ObjectEntry> infoItemFieldValuesUpdater =
			infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemFieldValuesUpdater.class,
				objectDefinition.getClassName());

		infoItemFieldValuesUpdater.updateFromInfoItemFieldValues(
			objectEntry, infoItemFieldValues);
	}

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@DeleteAfterTestRun
	private AssetVocabulary _assetVocabulary;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryVersionLocalService _objectEntryVersionLocalService;

	@Inject
	private ObjectFieldLocalService _objectFieldLocalService;

	@Inject
	private ObjectFolderLocalService _objectFolderLocalService;

	@Inject
	private ObjectRelatedModelsProviderRegistry
		_objectRelatedModelsProviderRegistry;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	@DeleteAfterTestRun
	private Organization _organization;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

	private static class TestObjectEntryManager implements ObjectEntryManager {

		public static final String STORAGE_TYPE = RandomTestUtil.randomString();

		@Override
		public com.liferay.object.rest.dto.v1_0.ObjectEntry addObjectEntry(
			DTOConverterContext dtoConverterContext,
			ObjectDefinition objectDefinition,
			com.liferay.object.rest.dto.v1_0.ObjectEntry objectEntry,
			String scopeKey) {

			return objectEntry;
		}

		@Override
		public void deleteObjectEntry(
			long companyId, DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey) {
		}

		public com.liferay.object.rest.dto.v1_0.ObjectEntry
			getDTOObjectEntry() {

			return _dtoObjectEntry;
		}

		@Override
		public Page<com.liferay.object.rest.dto.v1_0.ObjectEntry>
			getObjectEntries(
				long companyId, ObjectDefinition objectDefinition,
				String scopeKey, Aggregation aggregation,
				DTOConverterContext dtoConverterContext, String filterString,
				Pagination pagination, String search, Sort[] sorts) {

			return Page.of(Collections.emptyList());
		}

		@Override
		public com.liferay.object.rest.dto.v1_0.ObjectEntry getObjectEntry(
			long companyId, DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			String scopeKey) {

			com.liferay.object.rest.dto.v1_0.ObjectEntry objectEntry =
				new com.liferay.object.rest.dto.v1_0.ObjectEntry();

			objectEntry.setExternalReferenceCode(externalReferenceCode);
			objectEntry.setProperties(new HashMap<>());

			return objectEntry;
		}

		@Override
		public String getStorageLabel(Locale locale) {
			return RandomTestUtil.randomString();
		}

		@Override
		public String getStorageType() {
			return STORAGE_TYPE;
		}

		@Override
		public com.liferay.object.rest.dto.v1_0.ObjectEntry updateObjectEntry(
			long companyId, DTOConverterContext dtoConverterContext,
			String externalReferenceCode, ObjectDefinition objectDefinition,
			com.liferay.object.rest.dto.v1_0.ObjectEntry objectEntry,
			String scopeKey) {

			_dtoObjectEntry = objectEntry;

			return objectEntry;
		}

		private com.liferay.object.rest.dto.v1_0.ObjectEntry _dtoObjectEntry;

	}

}