/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.rest.internal.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.list.type.entry.util.ListTypeEntryUtil;
import com.liferay.list.type.model.ListTypeDefinition;
import com.liferay.list.type.service.ListTypeDefinitionLocalService;
import com.liferay.object.constants.ObjectActionExecutorConstants;
import com.liferay.object.constants.ObjectActionTriggerConstants;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFieldSettingConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.field.builder.MultiselectPicklistObjectFieldBuilder;
import com.liferay.object.field.builder.PicklistObjectFieldBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.setting.builder.ObjectFieldSettingBuilder;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.rest.test.util.ObjectRelationshipTestUtil;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectRelationshipLocalServiceUtil;
import com.liferay.object.system.JaxRsApplicationDescriptor;
import com.liferay.object.system.SystemObjectDefinitionManager;
import com.liferay.object.system.SystemObjectDefinitionManagerRegistry;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.HTTPTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

/**
 * @author Carlos Correa
 */
@RunWith(Arquillian.class)
public class OpenAPIResourceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_objectDefinition = ObjectDefinitionTestUtil.publishObjectDefinition(
			"Object1",
			Arrays.asList(
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT,
					ObjectFieldConstants.DB_TYPE_LONG, true, true, null,
					"field1", "field1",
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
							String.valueOf(1)
						).build()),
					false),
				ObjectFieldUtil.createObjectField(
					ObjectFieldConstants.BUSINESS_TYPE_TEXT,
					ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
					"field2", "field2", false)),
			ObjectDefinitionConstants.SCOPE_COMPANY);
	}

	@Test
	public void testGetOpenAPI() throws Exception {
		ListTypeDefinition listTypeDefinition = _addListTypeDefinition();

		ObjectDefinition relatedObjectDefinition1 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"Object2",
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						"field1", "field1", false),
					new MultiselectPicklistObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap("field2")
					).listTypeDefinitionId(
						listTypeDefinition.getListTypeDefinitionId()
					).name(
						"multiselectPicklistField"
					).build()),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		_objectDefinitions.add(relatedObjectDefinition1);

		ObjectDefinition relatedObjectDefinition2 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"Object3",
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						"field1", "field1", false),
					new MultiselectPicklistObjectFieldBuilder(
					).labelMap(
						LocalizedMapUtil.getLocalizedMap("field2")
					).listTypeDefinitionId(
						listTypeDefinition.getListTypeDefinitionId()
					).name(
						"multiselectPicklistField"
					).build()),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		_objectDefinitions.add(relatedObjectDefinition2);

		ObjectDefinition relatedObjectDefinition3 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"Object4",
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						"field1", "field1", false)),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		_objectDefinitions.add(relatedObjectDefinition3);

		ObjectDefinition relatedObjectDefinition4 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"Object5",
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						"field1", "field1", false)),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		_objectDefinitions.add(relatedObjectDefinition4);

		ObjectDefinition relatedObjectDefinition5 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"Object6",
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						"field1", "field1", false)),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		_objectDefinitions.add(relatedObjectDefinition5);

		ObjectDefinition relatedObjectDefinition6 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"Object7",
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						"field1", "field1", false)),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		_objectDefinitions.add(relatedObjectDefinition6);

		ObjectRelationshipLocalServiceUtil.addObjectRelationship(
			null, TestPropsValues.getUserId(),
			_objectDefinition.getObjectDefinitionId(),
			relatedObjectDefinition1.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			LocalizedMapUtil.getLocalizedMap("relationship1"), "relationship1",
			false, ObjectRelationshipConstants.TYPE_MANY_TO_MANY, null);
		ObjectRelationshipLocalServiceUtil.addObjectRelationship(
			null, TestPropsValues.getUserId(),
			_objectDefinition.getObjectDefinitionId(),
			relatedObjectDefinition1.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			LocalizedMapUtil.getLocalizedMap("relationship2"), "relationship2",
			false, ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);
		ObjectRelationshipLocalServiceUtil.addObjectRelationship(
			null, TestPropsValues.getUserId(),
			relatedObjectDefinition1.getObjectDefinitionId(),
			relatedObjectDefinition2.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			LocalizedMapUtil.getLocalizedMap("relationship3"), "relationship3",
			false, ObjectRelationshipConstants.TYPE_MANY_TO_MANY, null);
		ObjectRelationshipLocalServiceUtil.addObjectRelationship(
			null, TestPropsValues.getUserId(),
			relatedObjectDefinition1.getObjectDefinitionId(),
			relatedObjectDefinition2.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			LocalizedMapUtil.getLocalizedMap("relationship4"), "relationship4",
			false, ObjectRelationshipConstants.TYPE_ONE_TO_MANY, null);
		ObjectRelationshipLocalServiceUtil.addObjectRelationship(
			null, TestPropsValues.getUserId(),
			relatedObjectDefinition2.getObjectDefinitionId(),
			relatedObjectDefinition3.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			LocalizedMapUtil.getLocalizedMap("relationship5"), "relationship5",
			false, ObjectRelationshipConstants.TYPE_MANY_TO_MANY, null);
		ObjectRelationshipLocalServiceUtil.addObjectRelationship(
			null, TestPropsValues.getUserId(),
			relatedObjectDefinition3.getObjectDefinitionId(),
			relatedObjectDefinition4.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			LocalizedMapUtil.getLocalizedMap("relationship6"), "relationship6",
			false, ObjectRelationshipConstants.TYPE_MANY_TO_MANY, null);
		ObjectRelationshipLocalServiceUtil.addObjectRelationship(
			null, TestPropsValues.getUserId(),
			relatedObjectDefinition4.getObjectDefinitionId(),
			relatedObjectDefinition5.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			LocalizedMapUtil.getLocalizedMap("relationship7"), "relationship7",
			false, ObjectRelationshipConstants.TYPE_MANY_TO_MANY, null);
		ObjectRelationshipLocalServiceUtil.addObjectRelationship(
			null, TestPropsValues.getUserId(),
			relatedObjectDefinition5.getObjectDefinitionId(),
			relatedObjectDefinition6.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			LocalizedMapUtil.getLocalizedMap("relationship8"), "relationship8",
			false, ObjectRelationshipConstants.TYPE_MANY_TO_MANY, null);

		ObjectFieldUtil.createObjectField(
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
			"externalReferenceCode", "externalReferenceCode", false);

		_assertOpenAPI("expected_openapi.json", _objectDefinition);
		_assertOpenAPI(
			"expected_openapi_related.json", relatedObjectDefinition1);
		_assertOpenAPI(
			"expected_openapi_site.json",
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"Object8",
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						"field", "field", false)),
				ObjectDefinitionConstants.SCOPE_SITE));

		ObjectDefinition categorizationDisabledObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"Object9",
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						"field", "field", false)),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		categorizationDisabledObjectDefinition.setEnableCategorization(false);

		categorizationDisabledObjectDefinition =
			_objectDefinitionLocalService.updateObjectDefinition(
				categorizationDisabledObjectDefinition);

		_assertOpenAPI(
			"expected_openapi_categorization_disabled.json",
			categorizationDisabledObjectDefinition);
	}

	@Test
	public void testGetOpenAPIInDifferentCompany() throws Exception {
		Company company = CompanyTestUtil.addCompanyWithWebId("www.able.com");

		long companyId = company.getCompanyId();

		try {
			HTTPTestUtil.customize(
			).withBaseURL(
				"http://www.able.com:" + PortalUtil.getPortalServerPort(false)
			).withCredentials(
				"test@www.able.com", PropsValues.DEFAULT_ADMIN_PASSWORD
			).apply(
				() -> {
					User user = UserTestUtil.addUser(company);

					ObjectDefinition companyObjectDefinition =
						ObjectDefinitionTestUtil.publishObjectDefinition(
							ObjectDefinitionTestUtil.getRandomName(),
							Collections.singletonList(
								ObjectFieldUtil.createObjectField(
									ObjectFieldConstants.BUSINESS_TYPE_TEXT,
									ObjectFieldConstants.DB_TYPE_STRING, true,
									true, null, "field", "field", false)),
							ObjectDefinitionConstants.SCOPE_COMPANY,
							user.getUserId());

					Assert.assertEquals(
						200,
						HTTPTestUtil.invokeToHttpCode(
							null, companyObjectDefinition.getRESTContextPath(),
							Http.Method.GET));

					JSONObject openAPIJSONObject =
						HTTPTestUtil.invokeToJSONObject(
							null, "/openapi", Http.Method.GET);

					JSONArray jsonArray = openAPIJSONObject.getJSONArray(
						companyObjectDefinition.getRESTContextPath());

					Assert.assertEquals(
						StringBundler.concat(
							"http://www.able.com:",
							PortalUtil.getPortalServerPort(false), "/o",
							companyObjectDefinition.getRESTContextPath(),
							"/openapi.yaml"),
						jsonArray.get(0));

					Assert.assertEquals(1, jsonArray.length());
				}
			);
		}
		finally {
			if (companyId != 0) {
				_companyLocalService.deleteCompany(companyId);
			}
		}
	}

	@FeatureFlag("LPS-180090")
	@Test
	public void testGetOpenAPIWithActions() throws Exception {
		_assertOpenAPI("expected_openapi_actions.json", _objectDefinition);

		_addObjectAction(
			LocalizedMapUtil.getLocalizedMap(
				"This is the description of an object action."));

		_assertOpenAPI(
			"expected_openapi_actions_object_action.json", _objectDefinition);
	}

	@FeatureFlag("LPD-43996")
	@Test
	public void testGetOpenAPIWithComments() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				ObjectDefinitionTestUtil.getRandomName(),
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						"field", "field", false)),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		objectDefinition.setEnableComments(true);

		objectDefinition = _objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		_objectDefinitions.add(objectDefinition);

		JSONObject openAPIJSONObject = HTTPTestUtil.invokeToJSONObject(
			null, objectDefinition.getRESTContextPath() + "/openapi.json",
			Http.Method.GET);

		JSONObject componentsJSONObject = openAPIJSONObject.getJSONObject(
			"components");

		JSONObject schemasJSONObject = componentsJSONObject.getJSONObject(
			"schemas");

		JSONObject systemPropertiesJSONObject = schemasJSONObject.getJSONObject(
			"SystemProperties");

		JSONObject propertiesJSONObject =
			systemPropertiesJSONObject.getJSONObject("properties");

		Assert.assertNotNull(propertiesJSONObject.opt("comments"));
		Assert.assertNull(propertiesJSONObject.opt("version"));
	}

	@Test
	public void testGetOpenAPIWithDescriptions() throws Exception {
		ListTypeDefinition listTypeDefinition = _addListTypeDefinition();

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				HashMapBuilder.put(
					LocaleUtil.US,
					"This is the description of an object definition."
				).build(),
				"Object5",
				Arrays.asList(
					new TextObjectFieldBuilder(
					).descriptionMap(
						HashMapBuilder.put(
							LocaleUtil.US,
							"This is the description of an object field."
						).build()
					).labelMap(
						LocalizedMapUtil.getLocalizedMap("field5")
					).name(
						"field5"
					).build(),
					new MultiselectPicklistObjectFieldBuilder(
					).descriptionMap(
						HashMapBuilder.put(
							LocaleUtil.US,
							"This is the description of a multiselect field."
						).build()
					).labelMap(
						LocalizedMapUtil.getLocalizedMap("field6")
					).listTypeDefinitionId(
						listTypeDefinition.getListTypeDefinitionId()
					).name(
						"field6"
					).build(),
					new PicklistObjectFieldBuilder(
					).descriptionMap(
						HashMapBuilder.put(
							LocaleUtil.US,
							"This is the description of a picklist field."
						).build()
					).labelMap(
						LocalizedMapUtil.getLocalizedMap("field7")
					).listTypeDefinitionId(
						listTypeDefinition.getListTypeDefinitionId()
					).name(
						"field7"
					).build()),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		_objectDefinitions.add(objectDefinition);

		ObjectRelationshipTestUtil.addObjectRelationship(
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
			HashMapBuilder.put(
				LocaleUtil.US,
				"This is the description of an object relationship."
			).build(),
			_objectDefinition, objectDefinition, TestPropsValues.getUserId(),
			"relationship5", ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

		JSONObject openAPIJSONObject = HTTPTestUtil.invokeToJSONObject(
			null, objectDefinition.getRESTContextPath() + "/openapi.json",
			Http.Method.GET);

		JSONObject componentsJSONObject = openAPIJSONObject.getJSONObject(
			"components");

		JSONObject schemasJSONObject = componentsJSONObject.getJSONObject(
			"schemas");

		JSONObject objectDefinitionSchemaJSONObject =
			schemasJSONObject.getJSONObject(objectDefinition.getShortName());

		Assert.assertEquals(
			"This is the description of an object definition.",
			objectDefinitionSchemaJSONObject.getString("description"));

		JSONObject propertiesJSONObject =
			objectDefinitionSchemaJSONObject.getJSONObject("properties");

		JSONObject textFieldJSONObject = propertiesJSONObject.getJSONObject(
			"field5");

		Assert.assertEquals(
			"This is the description of an object field.",
			textFieldJSONObject.getString("description"));

		JSONObject multiselectPicklistFieldJSONObject =
			propertiesJSONObject.getJSONObject("field6");

		Assert.assertEquals(
			"This is the description of a multiselect field.",
			multiselectPicklistFieldJSONObject.getString("description"));

		JSONObject itemsJSONObject =
			multiselectPicklistFieldJSONObject.getJSONObject("items");

		Assert.assertEquals(
			"#/components/schemas/ListEntry",
			itemsJSONObject.getString("$ref"));

		JSONObject picklistFieldJSONObject = propertiesJSONObject.getJSONObject(
			"field7");

		Assert.assertEquals(
			"This is the description of a picklist field.",
			picklistFieldJSONObject.getString("description"));

		JSONArray picklistAllOfJSONArray = picklistFieldJSONObject.getJSONArray(
			"allOf");

		JSONObject picklistAllOfJSONObject =
			picklistAllOfJSONArray.getJSONObject(0);

		Assert.assertEquals(
			"#/components/schemas/ListEntry",
			picklistAllOfJSONObject.getString("$ref"));

		Assert.assertEquals(
			"properties", picklistFieldJSONObject.getString("x-parent-map"));

		JSONObject relationshipJSONObject = propertiesJSONObject.getJSONObject(
			"relationship5");

		Assert.assertEquals(
			"This is the description of an object relationship.",
			relationshipJSONObject.getString("description"));

		JSONArray relationshipAllOfJSONArray =
			relationshipJSONObject.getJSONArray("allOf");

		JSONObject relationshipAllOfJSONObject =
			relationshipAllOfJSONArray.getJSONObject(0);

		Assert.assertEquals(
			"#/components/schemas/" + _objectDefinition.getShortName(),
			relationshipAllOfJSONObject.getString("$ref"));
	}

	@Test
	public void testGetOpenAPIWithNullActionDescription() throws Exception {
		_addObjectAction(null);

		JSONObject openAPIJSONObject = HTTPTestUtil.invokeToJSONObject(
			null, _objectDefinition.getRESTContextPath() + "/openapi.json",
			Http.Method.GET);

		JSONObject pathsJSONObject = openAPIJSONObject.getJSONObject("paths");

		JSONObject pathItemJSONObject = pathsJSONObject.getJSONObject(
			"/{object1Id}/object-actions/objectAction");

		JSONObject operationJSONObject = pathItemJSONObject.getJSONObject(
			"put");

		Assert.assertFalse(operationJSONObject.has("description"));
	}

	@FeatureFlag("LPD-108620")
	@Test
	public void testGetOpenAPIWithOneToOneObjectRelationship()
		throws Exception {

		ObjectDefinition childObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				"Object2",
				Arrays.asList(
					new TextObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"a" + RandomTestUtil.randomString()
					).build()),
				ObjectDefinitionConstants.SCOPE_COMPANY);

		_objectDefinitions.add(childObjectDefinition);

		ObjectRelationshipTestUtil.addObjectRelationship(
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
			_objectDefinition, childObjectDefinition,
			TestPropsValues.getUserId(), "oneToOneRelationship",
			ObjectRelationshipConstants.TYPE_ONE_TO_ONE);

		JSONObject jsonObject = HTTPTestUtil.invokeToJSONObject(
			null, _objectDefinition.getRESTContextPath() + "/openapi.json",
			Http.Method.GET);

		JSONObject oneToOneRelationshipJSONObject =
			JSONUtil.getValueAsJSONObject(
				jsonObject, "JSONObject/components", "JSONObject/schemas",
				"JSONObject/Object1", "JSONObject/properties",
				"JSONObject/oneToOneRelationship");

		Assert.assertEquals(
			"#/components/schemas/" + childObjectDefinition.getShortName(),
			oneToOneRelationshipJSONObject.getString("$ref"));
		Assert.assertNotEquals(
			"array", oneToOneRelationshipJSONObject.getString("type"));

		JSONObject pathsJSONObject = jsonObject.getJSONObject("paths");

		Assert.assertTrue(
			pathsJSONObject.has(
				"/{object1Id}/oneToOneRelationship/{object2Id}"));
	}

	@Test
	public void testGetOpenAPIWithSystemObjectRelationship() throws Exception {
		_user = TestPropsValues.getUser();

		SystemObjectDefinitionManager userSystemObjectDefinitionManager =
			_systemObjectDefinitionManagerRegistry.
				getSystemObjectDefinitionManager("User");

		_userSystemObjectDefinition =
			_objectDefinitionLocalService.fetchSystemObjectDefinition(
				TestPropsValues.getCompanyId(),
				userSystemObjectDefinitionManager.getName());

		JaxRsApplicationDescriptor jaxRsApplicationDescriptor =
			userSystemObjectDefinitionManager.getJaxRsApplicationDescriptor();

		ObjectRelationshipLocalServiceUtil.addObjectRelationship(
			null, _user.getUserId(),
			_userSystemObjectDefinition.getObjectDefinitionId(),
			_objectDefinition.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			"relation1ToM", false, ObjectRelationshipConstants.TYPE_ONE_TO_MANY,
			null);
		ObjectRelationshipLocalServiceUtil.addObjectRelationship(
			null, _user.getUserId(), _objectDefinition.getObjectDefinitionId(),
			_userSystemObjectDefinition.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			"relationMTo1", false, ObjectRelationshipConstants.TYPE_ONE_TO_MANY,
			null);
		ObjectRelationshipLocalServiceUtil.addObjectRelationship(
			null, _user.getUserId(),
			_userSystemObjectDefinition.getObjectDefinitionId(),
			_objectDefinition.getObjectDefinitionId(), 0,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			"relationMToM", false,
			ObjectRelationshipConstants.TYPE_MANY_TO_MANY, null);

		JSONAssert.assertEquals(
			new String(
				FileUtil.getBytes(
					getClass(),
					"dependencies" +
						"/expected_openapi_system_object_relationship.json")),
			HTTPTestUtil.invokeToJSONObject(
				null,
				StringBundler.concat(
					jaxRsApplicationDescriptor.getApplicationPath(),
					StringPool.SLASH, jaxRsApplicationDescriptor.getVersion(),
					"/openapi.json"),
				Http.Method.GET
			).toString(),
			JSONCompareMode.LENIENT);

		JSONObject userAccountsJSONObject = JSONUtil.put(
			"items", JSONUtil.put("$ref", "#/components/schemas/UserAccount")
		).put(
			"type", "array"
		);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"relationMTo1", userAccountsJSONObject
			).put(
				"relationMToM", userAccountsJSONObject
			).toString(),
			JSONUtil.getValueAsJSONObject(
				HTTPTestUtil.invokeToJSONObject(
					null,
					_objectDefinition.getRESTContextPath() + "/openapi.json",
					Http.Method.GET),
				"JSONObject/components", "JSONObject/schemas",
				"JSONObject/Object1", "JSONObject/properties"
			).toString(),
			JSONCompareMode.LENIENT);

		String name = ObjectDefinitionTestUtil.getRandomName();

		ObjectDefinition unmodifiableSystemObjectDefinition =
			ObjectDefinitionTestUtil.addUnmodifiableSystemObjectDefinition(
				null, TestPropsValues.getUserId(), name, null,
				RandomTestUtil.randomLocaleStringMap(), name, null, null,
				RandomTestUtil.randomLocaleStringMap(),
				ObjectDefinitionConstants.SCOPE_COMPANY, null, 1,
				Collections.emptyList());

		try {
			ObjectRelationship objectRelationship =
				ObjectRelationshipTestUtil.addObjectRelationship(
					_objectDefinition, unmodifiableSystemObjectDefinition,
					TestPropsValues.getUserId(),
					ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

			JSONObject propertiesJSONObject = JSONUtil.getValueAsJSONObject(
				HTTPTestUtil.invokeToJSONObject(
					null,
					_objectDefinition.getRESTContextPath() + "/openapi.json",
					Http.Method.GET),
				"JSONObject/components", "JSONObject/schemas",
				"JSONObject/Object1", "JSONObject/properties");

			Assert.assertFalse(
				propertiesJSONObject.has(objectRelationship.getName()));
		}
		finally {
			_objectDefinitionLocalService.deleteObjectDefinition(
				unmodifiableSystemObjectDefinition);
		}
	}

	@Test
	public void testGetOpenAPIWithUnpublishedObjectRelationship()
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.addCustomObjectDefinition();

		_objectDefinitions.add(objectDefinition);

		ObjectRelationship objectRelationship =
			ObjectRelationshipTestUtil.addObjectRelationship(
				_objectDefinition, objectDefinition,
				TestPropsValues.getUserId(),
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY);

		JSONObject propertiesJSONObject = JSONUtil.getValueAsJSONObject(
			HTTPTestUtil.invokeToJSONObject(
				null, _objectDefinition.getRESTContextPath() + "/openapi.json",
				Http.Method.GET),
			"JSONObject/components", "JSONObject/schemas", "JSONObject/Object1",
			"JSONObject/properties");

		Assert.assertFalse(
			propertiesJSONObject.has(objectRelationship.getName()));
	}

	private ListTypeDefinition _addListTypeDefinition() throws Exception {
		return _listTypeDefinitionLocalService.addListTypeDefinition(
			null, TestPropsValues.getUserId(),
			Collections.singletonMap(
				LocaleUtil.US, RandomTestUtil.randomString()),
			false,
			TransformUtil.transformToList(
				new String[] {"value1", "value2"},
				listTypeValue -> ListTypeEntryUtil.createListTypeEntry(
					listTypeValue,
					Collections.singletonMap(LocaleUtil.US, listTypeValue))),
			new ServiceContext());
	}

	private void _addObjectAction(Map<Locale, String> descriptionMap)
		throws Exception {

		_objectActionLocalService.addObjectAction(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			_objectDefinition.getObjectDefinitionId(), true, StringPool.BLANK,
			descriptionMap,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			"objectAction", ObjectActionExecutorConstants.KEY_WEBHOOK,
			ObjectActionTriggerConstants.KEY_STANDALONE,
			UnicodePropertiesBuilder.put(
				"secret", "standalone"
			).put(
				"url", "https://standalone.com"
			).build(),
			false);
	}

	private void _assertOpenAPI(
			String fileName, ObjectDefinition objectDefinition)
		throws Exception {

		JSONAssert.assertEquals(
			StringUtil.replace(
				new String(
					FileUtil.getBytes(getClass(), "dependencies/" + fileName)),
				"[$SERVER_PORT$]",
				String.valueOf(PortalUtil.getPortalServerPort(false))),
			HTTPTestUtil.invokeToJSONObject(
				null, objectDefinition.getRESTContextPath() + "/openapi.json",
				Http.Method.GET
			).toString(),
			JSONCompareMode.STRICT);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private ListTypeDefinitionLocalService _listTypeDefinitionLocalService;

	@Inject
	private ObjectActionLocalService _objectActionLocalService;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@DeleteAfterTestRun
	private final List<ObjectDefinition> _objectDefinitions = new ArrayList<>();

	@Inject
	private SystemObjectDefinitionManagerRegistry
		_systemObjectDefinitionManagerRegistry;

	private User _user;
	private ObjectDefinition _userSystemObjectDefinition;

	@DeleteAfterTestRun
	private ObjectField _userSystemObjectField;

}