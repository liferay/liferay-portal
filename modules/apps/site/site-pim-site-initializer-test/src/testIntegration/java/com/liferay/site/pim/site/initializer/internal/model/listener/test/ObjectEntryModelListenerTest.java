/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.pim.site.initializer.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.model.DepotEntry;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.entry.folder.util.ObjectEntryFolderThreadLocal;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.HTTPTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.uuid.PortalUUIDUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.site.pim.site.initializer.constants.PIMObjectDefinitionConstants;
import com.liferay.site.pim.site.initializer.test.util.PIMBasicProductTestUtil;
import com.liferay.site.pim.site.initializer.test.util.PIMTestUtil;

import java.io.Serializable;

import java.util.List;
import java.util.Map;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Andrea Sbarra
 * @author Stefano Motta
 */
@FeatureFlag("LPD-96666")
@RunWith(Arquillian.class)
public class ObjectEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@AfterClass
	public static void tearDownClass() throws Exception {
		PIMTestUtil.deleteBasicProductObjectDefinitionTree();
	}

	@Before
	public void setUp() throws Exception {
		PIMTestUtil.getOrAddGroup();
	}

	@Test
	public void testOnAfterRemove() throws Exception {
		DepotEntry depotEntry = PIMTestUtil.addSpaceDepotEntry();

		ObjectEntry objectEntry1 =
			PIMBasicProductTestUtil.addPIMBasicProductObjectEntry(
				depotEntry.getGroupId());

		objectEntry1.setExternalReferenceCode(
			StringBundler.concat(
				RandomTestUtil.randomString(),
				"' or sourceClassExternalReferenceCode ne '",
				RandomTestUtil.randomString()));

		objectEntry1 = _objectEntryLocalService.updateObjectEntry(objectEntry1);

		_addPIMLinkObjectEntry(
			depotEntry.getGroupId(), objectEntry1.getModelClassName(),
			objectEntry1.getExternalReferenceCode());

		ObjectEntry objectEntry2 =
			PIMBasicProductTestUtil.addPIMBasicProductObjectEntry(
				depotEntry.getGroupId());

		_addPIMLinkObjectEntry(
			depotEntry.getGroupId(), objectEntry2.getModelClassName(),
			objectEntry2.getExternalReferenceCode());

		_objectEntryLocalService.deleteObjectEntry(
			objectEntry1.getObjectEntryId());

		Assert.assertEquals(
			0,
			_getValuesListCount(
				objectEntry1.getExternalReferenceCode(),
				objectEntry1.getModelClassName(), depotEntry.getGroupId()));
		Assert.assertEquals(
			1,
			_getValuesListCount(
				objectEntry2.getExternalReferenceCode(),
				objectEntry2.getModelClassName(), depotEntry.getGroupId()));
	}

	@Test
	public void testOnAfterUpdate() throws Exception {
		DepotEntry depotEntry = PIMTestUtil.addSpaceDepotEntry();

		ObjectEntry objectEntry =
			PIMBasicProductTestUtil.addPIMBasicProductObjectEntry(
				depotEntry.getGroupId());

		String externalReferenceCode = objectEntry.getExternalReferenceCode();

		_addPIMLinkObjectEntry(
			depotEntry.getGroupId(), objectEntry.getModelClassName(),
			externalReferenceCode);

		String newExternalReferenceCode = RandomTestUtil.randomString();

		objectEntry.setExternalReferenceCode(newExternalReferenceCode);

		objectEntry = _objectEntryLocalService.updateObjectEntry(objectEntry);

		Assert.assertEquals(
			0,
			_getValuesListCount(
				externalReferenceCode, objectEntry.getModelClassName(),
				depotEntry.getGroupId()));
		Assert.assertEquals(
			1,
			_getValuesListCount(
				newExternalReferenceCode, objectEntry.getModelClassName(),
				depotEntry.getGroupId()));
	}

	@Test
	public void testOnBeforeCreate() throws Exception {
		_testOnBeforeCreateMovesEntryToProductsFolder();
		_testOnBeforeCreateRecreatesMissingProductsFolder();
		_testOnBeforeCreateWithDuplicatePIMConnectorFieldMappingRule();
		_testOnBeforeCreateWithDuplicatePIMLinkException();
		_testOnBeforeCreateWithInvalidExternalReferenceCode();
		_testOnBeforeCreateWithInvalidPIMConnectorFieldMapping();
		_testOnBeforeCreateWithInvalidPIMConnectorFieldMappingRule();
	}

	@Test
	public void testOnBeforeUpdate() throws Exception {
		ObjectEntry pimConnectorObjectEntry1 = _addPIMConnectorObjectEntry();

		ObjectEntry pimConnectorFieldMappingRuleObjectEntry =
			_addPIMConnectorFieldMappingRuleObjectEntry(
				"name", "useFirstNonemptySource",
				RandomTestUtil.randomBoolean(), pimConnectorObjectEntry1);

		_assertInvalidObjectField(
			"\"r_pimConnectorToPIMFieldMappingRules_l_pimConnectorId\" is " +
				"invalid",
			() -> _objectEntryLocalService.partialUpdateObjectEntry(
				TestPropsValues.getUserId(),
				pimConnectorFieldMappingRuleObjectEntry.getObjectEntryId(), 0,
				HashMapBuilder.<String, Serializable>put(
					"r_pimConnectorToPIMFieldMappingRules_l_pimConnectorId",
					() -> {
						ObjectEntry pimConnectorObjectEntry2 =
							_addPIMConnectorObjectEntry();

						return pimConnectorObjectEntry2.getObjectEntryId();
					}
				).build(),
				ServiceContextTestUtil.getServiceContext()));

		String objectFieldName =
			"r_pimConnectorToPIMConnectorFieldMappings_l_pimConnectorId";
		ObjectEntry pimConnectorFieldMappingObjectEntry =
			_addPIMConnectorFieldMappingObjectEntry(
				"name", pimConnectorObjectEntry1, "fixedValue");

		_assertInvalidObjectField(
			"\"" + objectFieldName + "\" is invalid",
			() -> _objectEntryLocalService.partialUpdateObjectEntry(
				TestPropsValues.getUserId(),
				pimConnectorFieldMappingObjectEntry.getObjectEntryId(), 0,
				HashMapBuilder.<String, Serializable>put(
					objectFieldName,
					() -> {
						ObjectEntry pimConnectorObjectEntry2 =
							_addPIMConnectorObjectEntry();

						return pimConnectorObjectEntry2.getObjectEntryId();
					}
				).build(),
				ServiceContextTestUtil.getServiceContext()));

		_objectEntryLocalService.deleteObjectEntry(
			pimConnectorObjectEntry1.getObjectEntryId());
	}

	private ObjectEntry _addPIMConnectorFieldMappingObjectEntry(
			String channelFieldName, ObjectEntry pimConnectorObjectEntry,
			String type)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					PIMObjectDefinitionConstants.
						EXTERNAL_REFERENCE_CODE_CONNECTOR_FIELD_MAPPING,
					TestPropsValues.getCompanyId());

		return _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0, null,
			HashMapBuilder.<String, Serializable>put(
				"channelFieldName", channelFieldName
			).put(
				"r_pimConnectorToPIMConnectorFieldMappings_l_pimConnectorId",
				pimConnectorObjectEntry.getObjectEntryId()
			).put(
				"type", type
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	private ObjectEntry _addPIMConnectorFieldMappingRuleObjectEntry(
			String channelFieldName, String objectFieldName,
			Serializable objectFieldValue, ObjectEntry pimConnectorObjectEntry)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					PIMObjectDefinitionConstants.
						EXTERNAL_REFERENCE_CODE_CONNECTOR_FIELD_MAPPING_RULE,
					TestPropsValues.getCompanyId());

		return _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0, null,
			HashMapBuilder.<String, Serializable>put(
				objectFieldName, objectFieldValue
			).put(
				"channelFieldName", channelFieldName
			).put(
				"r_pimConnectorToPIMFieldMappingRules_l_pimConnectorId",
				pimConnectorObjectEntry.getObjectEntryId()
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	private ObjectEntry _addPIMConnectorObjectEntry() throws Exception {
		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					PIMObjectDefinitionConstants.
						EXTERNAL_REFERENCE_CODE_CONNECTOR,
					TestPropsValues.getCompanyId());

		return _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0, null,
			HashMapBuilder.<String, Serializable>put(
				"key", "liferay-commerce"
			).put(
				"name", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	private void _addPIMLinkObjectEntry(
			long groupId, String className, String externalReferenceCode)
		throws Exception {

		ObjectDefinition objectDefinition = _getPIMLinkObjectDefinition();

		_objectEntryLocalService.addObjectEntry(
			groupId, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0, null,
			HashMapBuilder.<String, Serializable>put(
				"clusterKey", PortalUUIDUtil.generate()
			).put(
				"sourceClassExternalReferenceCode", externalReferenceCode
			).put(
				"sourceClassName", className
			).put(
				"type", "variant"
			).build(),
			ServiceContextTestUtil.getServiceContext(groupId));
	}

	private void _assertInvalidObjectField(
		String message, UnsafeRunnable<Exception> unsafeRunnable) {

		AssertUtils.assertFailure(
			ModelListenerException.class,
			"com.liferay.object.exception.ObjectEntryValuesException$" +
				"InvalidObjectField: " + message,
			unsafeRunnable);
	}

	private ObjectDefinition _getPIMLinkObjectDefinition() throws Exception {
		return _objectDefinitionLocalService.
			fetchObjectDefinitionByExternalReferenceCode(
				PIMObjectDefinitionConstants.EXTERNAL_REFERENCE_CODE_LINK,
				TestPropsValues.getCompanyId());
	}

	private int _getValuesListCount(
			String classExternalReferenceCode, String className, long groupId)
		throws Exception {

		ObjectDefinition objectDefinition = _getPIMLinkObjectDefinition();

		List<Map<String, Serializable>> valuesList =
			_objectEntryLocalService.getValuesList(
				groupId, TestPropsValues.getCompanyId(), 0,
				objectDefinition.getObjectDefinitionId(),
				_filterFactory.create(
					StringBundler.concat(
						"(sourceClassExternalReferenceCode eq '",
						StringUtil.replace(
							classExternalReferenceCode, '\'', "''"),
						"' and sourceClassName eq '", className,
						"') or (targetClassExternalReferenceCode eq '",
						StringUtil.replace(
							classExternalReferenceCode, '\'', "''"),
						"' and targetClassName eq '", className, "')"),
					objectDefinition),
				null, QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		return valuesList.size();
	}

	private void _testOnBeforeCreateMovesEntryToProductsFolder()
		throws Exception {

		DepotEntry depotEntry = PIMTestUtil.addSpaceDepotEntry();

		ObjectEntry objectEntry =
			PIMBasicProductTestUtil.addPIMBasicProductObjectEntry(
				depotEntry.getGroupId(), null,
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
				RandomTestUtil.randomString(), RandomTestUtil.randomString());

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				fetchObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_PRODUCTS,
					depotEntry.getGroupId(), TestPropsValues.getCompanyId());

		Assert.assertEquals(
			objectEntryFolder.getObjectEntryFolderId(),
			objectEntry.getObjectEntryFolderId());
	}

	private void _testOnBeforeCreateRecreatesMissingProductsFolder()
		throws Exception {

		DepotEntry depotEntry = PIMTestUtil.addSpaceDepotEntry();

		try (SafeCloseable safeCloseable =
				ObjectEntryFolderThreadLocal.
					setForceDeleteSystemObjectEntryFolderWithSafeCloseable(
						true)) {

			_objectEntryFolderLocalService.
				deleteObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_PRODUCTS,
					depotEntry.getGroupId(), TestPropsValues.getCompanyId());
		}

		Assert.assertNull(
			_objectEntryFolderLocalService.
				fetchObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_PRODUCTS,
					depotEntry.getGroupId(), TestPropsValues.getCompanyId()));

		ObjectEntry objectEntry =
			PIMBasicProductTestUtil.addPIMBasicProductObjectEntry(
				depotEntry.getGroupId(), null,
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
				RandomTestUtil.randomString(), RandomTestUtil.randomString());

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				fetchObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_PRODUCTS,
					depotEntry.getGroupId(), TestPropsValues.getCompanyId());

		Assert.assertEquals(
			objectEntryFolder.getObjectEntryFolderId(),
			objectEntry.getObjectEntryFolderId());
	}

	private void _testOnBeforeCreateWithDuplicatePIMConnectorFieldMappingRule()
		throws Exception {

		String externalReferenceCode = RandomTestUtil.randomString();
		ObjectEntry pimConnectorObjectEntry = _addPIMConnectorObjectEntry();

		JSONObject jsonObject1 = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				"channelFieldName", "name"
			).put(
				"r_pimConnectorToPIMFieldMappingRules_l_pimConnectorId",
				pimConnectorObjectEntry.getObjectEntryId()
			).toString(),
			"pim/connector-field-mapping-rules/by-external-reference-code/" +
				externalReferenceCode,
			Http.Method.PUT);
		JSONObject jsonObject2 = HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				"channelFieldName", "name"
			).put(
				"r_pimConnectorToPIMFieldMappingRules_l_pimConnectorId",
				pimConnectorObjectEntry.getObjectEntryId()
			).put(
				"useFirstNonemptySource", true
			).toString(),
			"pim/connector-field-mapping-rules/by-external-reference-code/" +
				externalReferenceCode,
			Http.Method.PUT);

		Assert.assertEquals(
			jsonObject1.getLong("id"), jsonObject2.getLong("id"));
		Assert.assertTrue(jsonObject2.getBoolean("useFirstNonemptySource"));

		_assertInvalidObjectField(
			"\"channelFieldName\" is invalid",
			() -> _addPIMConnectorFieldMappingRuleObjectEntry(
				"name", "useFirstNonemptySource",
				RandomTestUtil.randomBoolean(), pimConnectorObjectEntry));

		Assert.assertEquals(
			204,
			HTTPTestUtil.invokeToHttpCode(
				null,
				"pim/connector-field-mapping-rules/by-external-reference-" +
					"code/" + externalReferenceCode,
				Http.Method.DELETE));
	}

	private void _testOnBeforeCreateWithDuplicatePIMLinkException()
		throws Exception {

		DepotEntry depotEntry = PIMTestUtil.addSpaceDepotEntry();

		ObjectEntry objectEntry =
			PIMBasicProductTestUtil.addPIMBasicProductObjectEntry(
				depotEntry.getGroupId());

		_addPIMLinkObjectEntry(
			depotEntry.getGroupId(), objectEntry.getModelClassName(),
			objectEntry.getExternalReferenceCode());

		Assert.assertThrows(
			ModelListenerException.class,
			() -> _addPIMLinkObjectEntry(
				depotEntry.getGroupId(), objectEntry.getModelClassName(),
				objectEntry.getExternalReferenceCode()));
	}

	private void _testOnBeforeCreateWithInvalidExternalReferenceCode()
		throws Exception {

		DepotEntry depotEntry = PIMTestUtil.addSpaceDepotEntry();

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					PIMObjectDefinitionConstants.
						EXTERNAL_REFERENCE_CODE_BASIC_PRODUCT,
					TestPropsValues.getCompanyId());

		Assert.assertThrows(
			ModelListenerException.class,
			() -> _addPIMLinkObjectEntry(
				depotEntry.getGroupId(), objectDefinition.getClassName(),
				RandomTestUtil.randomString()));
	}

	private void _testOnBeforeCreateWithInvalidPIMConnectorFieldMapping()
		throws Exception {

		ObjectEntry pimConnectorObjectEntry = _addPIMConnectorObjectEntry();

		_assertInvalidObjectField(
			"\"channelFieldName\" is invalid",
			() -> _addPIMConnectorFieldMappingObjectEntry(
				"catalogId", pimConnectorObjectEntry, "fixedValue"));
		_assertInvalidObjectField(
			"\"type\" is invalid",
			() -> _addPIMConnectorFieldMappingObjectEntry(
				"name", pimConnectorObjectEntry, "tags"));

		_addPIMConnectorFieldMappingObjectEntry(
			"categories", pimConnectorObjectEntry, "categories");

		_objectEntryLocalService.deleteObjectEntry(
			pimConnectorObjectEntry.getObjectEntryId());
	}

	private void _testOnBeforeCreateWithInvalidPIMConnectorFieldMappingRule()
		throws Exception {

		ObjectEntry pimConnectorObjectEntry = _addPIMConnectorObjectEntry();

		_assertInvalidObjectField(
			"\"channelFieldName\" is invalid",
			() -> _addPIMConnectorFieldMappingRuleObjectEntry(
				"catalogId", "useFirstNonemptySource",
				RandomTestUtil.randomBoolean(), pimConnectorObjectEntry));
		_assertInvalidObjectField(
			"\"channelFieldName\" is invalid",
			() -> _addPIMConnectorFieldMappingRuleObjectEntry(
				RandomTestUtil.randomString(), "useFirstNonemptySource",
				RandomTestUtil.randomBoolean(), pimConnectorObjectEntry));
		_assertInvalidObjectField(
			"\"textCase\" is invalid",
			() -> _addPIMConnectorFieldMappingRuleObjectEntry(
				"name", "textCase", RandomTestUtil.randomString(),
				pimConnectorObjectEntry));
		_assertInvalidObjectField(
			"\"useFirstNonemptySource\" is invalid",
			() -> _addPIMConnectorFieldMappingRuleObjectEntry(
				"productOptions", "useFirstNonemptySource", true,
				pimConnectorObjectEntry));

		Assert.assertEquals(
			400,
			HTTPTestUtil.invokeToHttpCode(
				JSONUtil.put(
					"channelFieldName", "name"
				).put(
					"r_pimConnectorToPIMFieldMappingRules_l_pimConnectorId",
					pimConnectorObjectEntry.getObjectEntryId()
				).put(
					"truncateLength", 50
				).toString(),
				"pim/connector-field-mapping-rules", Http.Method.POST));

		_addPIMConnectorFieldMappingRuleObjectEntry(
			"categories", "useFirstNonemptySource", true,
			pimConnectorObjectEntry);

		_objectEntryLocalService.deleteObjectEntry(
			pimConnectorObjectEntry.getObjectEntryId());
	}

	@Inject(
		filter = "filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT
	)
	private FilterFactory<Predicate> _filterFactory;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

}