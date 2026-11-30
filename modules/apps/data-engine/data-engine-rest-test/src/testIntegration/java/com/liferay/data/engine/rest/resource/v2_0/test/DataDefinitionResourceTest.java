/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.data.engine.rest.resource.v2_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.data.engine.content.type.DataDefinitionContentType;
import com.liferay.data.engine.rest.client.dto.v2_0.DataDefinition;
import com.liferay.data.engine.rest.client.dto.v2_0.DataDefinitionField;
import com.liferay.data.engine.rest.client.dto.v2_0.DataLayout;
import com.liferay.data.engine.rest.client.dto.v2_0.DataLayoutColumn;
import com.liferay.data.engine.rest.client.dto.v2_0.DataLayoutPage;
import com.liferay.data.engine.rest.client.dto.v2_0.DataLayoutRow;
import com.liferay.data.engine.rest.client.pagination.Page;
import com.liferay.data.engine.rest.client.pagination.Pagination;
import com.liferay.data.engine.rest.client.permission.Permission;
import com.liferay.data.engine.rest.client.problem.Problem;
import com.liferay.data.engine.rest.client.resource.v2_0.DataDefinitionResource;
import com.liferay.data.engine.rest.resource.v2_0.test.util.DataDefinitionTestUtil;
import com.liferay.data.engine.rest.resource.v2_0.test.util.DataLayoutTestUtil;
import com.liferay.data.engine.rest.resource.v2_0.test.util.content.type.TestDataDefinitionContentType;
import com.liferay.data.engine.rest.resource.v2_0.test.util.content.type.test.util.ModelResourceActionTestUtil;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.service.DDMStructureLocalService;
import com.liferay.dynamic.data.mapping.service.DDMStructureLocalServiceWrapper;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.ResourceActions;
import com.liferay.portal.kernel.security.permission.ResourceActionsUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceWrapper;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.BundleContextTestUtil;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.search.test.rule.SearchTestRule;
import com.liferay.portal.test.rule.Inject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Jeyvison Nascimento
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class DataDefinitionResourceTest
	extends BaseDataDefinitionResourceTestCase {

	@BeforeClass
	public static void setUpClass() throws Exception {
		BaseDataDefinitionResourceTestCase.setUpClass();

		ModelResourceActionTestUtil.populateModelResourceAction(
			_resourceActions);
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		ModelResourceActionTestUtil.deleteModelResourceAction(_resourceActions);
	}

	@Override
	@Test
	public void testDeleteDataDefinition() throws Exception {
		super.testDeleteDataDefinition();

		DataDefinition parentDataDefinition =
			dataDefinitionResource.postSiteDataDefinitionByContentType(
				testGroup.getGroupId(), _CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-parent.json")));

		DataDefinition childDataDefinition = DataDefinition.toDTO(
			DataDefinitionTestUtil.read("data-definition-child.json"));

		DataDefinitionField[] dataDefinitionFields =
			childDataDefinition.getDataDefinitionFields();

		for (DataDefinitionField dataDefinitionField : dataDefinitionFields) {
			dataDefinitionField.setCustomProperties(
				HashMapBuilder.<String, Object>put(
					"collapsible", true
				).put(
					"ddmStructureId", parentDataDefinition.getId()
				).put(
					"ddmStructureLayoutId", ""
				).build());
		}

		dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, childDataDefinition);

		assertHttpResponseStatusCode(
			204,
			dataDefinitionResource.deleteDataDefinitionHttpResponse(
				parentDataDefinition.getId()));
		assertHttpResponseStatusCode(
			404,
			dataDefinitionResource.getDataDefinitionHttpResponse(
				parentDataDefinition.getId()));
	}

	@Override
	@Test
	public DataDefinition
			testDeleteSiteDataDefinitionByContentTypeByExternalReferenceCode_addDataDefinition()
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());
	}

	@Override
	@Test
	public void testGetDataDefinitionDataDefinitionFieldFieldTypes()
		throws Exception {

		String fieldTypes =
			dataDefinitionResource.
				getDataDefinitionDataDefinitionFieldFieldTypes();

		Assert.assertTrue(Validator.isNotNull(fieldTypes));
	}

	@Override
	@Test
	public void testGetDataDefinitionPermissionsPage() throws Exception {
		DataDefinition postDataDefinition =
			testGetDataDefinition_addDataDefinition();

		Page<Permission> page =
			dataDefinitionResource.getDataDefinitionPermissionsPage(
				postDataDefinition.getId(), RoleConstants.GUEST);

		Assert.assertNotNull(page);
	}

	@Override
	@Test
	public DataDefinition
			testGetSiteDataDefinitionByContentTypeByExternalReferenceCode_addDataDefinition()
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());
	}

	@Override
	@Test
	public void testGetSiteDataDefinitionByContentTypeContentTypePage()
		throws Exception {

		super.testGetSiteDataDefinitionByContentTypeContentTypePage();

		Page<DataDefinition> page =
			dataDefinitionResource.
				getSiteDataDefinitionByContentTypeContentTypePage(
					testGetSiteDataDefinitionByContentTypeContentTypePage_getSiteId(),
					testGetSiteDataDefinitionByContentTypeContentTypePage_getContentType(),
					"definition", Pagination.of(1, 2), null);

		Assert.assertEquals(0, page.getTotalCount());

		_testGetSiteDataDefinitionsPage(
			"DeFiNiTiON dEsCrIpTiOn", "DEFINITION", "name");
		_testGetSiteDataDefinitionsPage(
			"abcdefghijklmnopqrstuvwxyz0123456789",
			"abcdefghijklmnopqrstuvwxyz0123456789", "definition");
		_testGetSiteDataDefinitionsPage(
			"description name", "description name", "definition");
		_testGetSiteDataDefinitionsPage(
			"description", "DEFINITION", "DeFiNiTiON NaMe");
		_testGetSiteDataDefinitionsPage(
			"description", "definition name", "definition name");
		_testGetSiteDataDefinitionsPage(
			"description", "nam", "definition name");

		dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(),
			testGetSiteDataDefinitionByContentTypeContentTypePage_getContentType(),
			randomDataDefinition());

		page =
			dataDefinitionResource.
				getSiteDataDefinitionByContentTypeContentTypePage(
					testGetSiteDataDefinitionByContentTypeContentTypePage_getSiteId(),
					testGetSiteDataDefinitionByContentTypeContentTypePage_getContentType(),
					null, Pagination.of(1, 2), null);

		Assert.assertEquals(1, page.getTotalCount());

		List<DataDefinition> dataDefinitions = ListUtil.fromCollection(
			page.getItems());

		DataDefinition dataDefinition = dataDefinitions.get(0);

		Map<String, DataDefinitionField> dataDefinitionFields = new HashMap<>();

		ListUtil.isNotEmptyForEach(
			ListUtil.fromArray(dataDefinition.getDataDefinitionFields()),
			dataDefinitionField -> dataDefinitionFields.put(
				dataDefinitionField.getName(), dataDefinitionField));

		DataDefinitionField richTextDataDefinitionField =
			dataDefinitionFields.get("RichText");

		Map<String, Object> customProperties =
			richTextDataDefinitionField.getCustomProperties();

		Assert.assertTrue(customProperties.containsKey("editorConfig"));

		_testGetSiteDataDefinitionByContentTypeContentTypePageWithoutViewPermission();
		_testGetSiteDataDefinitionByContentTypeContentTypePageWithViewPermission();
	}

	@Override
	@Test
	public void testGraphQLGetDataDefinition() throws Exception {
		DataDefinition dataDefinition =
			testGraphQLDataDefinition_addDataDefinition();

		Assert.assertEquals(
			MapUtil.getString(dataDefinition.getName(), "en_US"),
			JSONUtil.getValue(
				invokeGraphQLQuery(
					new GraphQLField(
						"dataDefinition",
						HashMapBuilder.<String, Object>put(
							"dataDefinitionId", dataDefinition.getId()
						).build(),
						getGraphQLFields())),
				"JSONObject/data", "JSONObject/dataDefinition",
				"JSONObject/name", "Object/en_US"));
	}

	@Override
	@Test
	public void testGraphQLGetSiteDataDefinitionByContentTypeByDataDefinitionKey()
		throws Exception {

		DataDefinition dataDefinition =
			dataDefinitionResource.postSiteDataDefinitionByContentType(
				testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());

		Assert.assertEquals(
			MapUtil.getString(dataDefinition.getName(), "en_US"),
			JSONUtil.getValue(
				invokeGraphQLQuery(
					new GraphQLField(
						"dataDefinitionByContentTypeByDataDefinitionKey",
						HashMapBuilder.<String, Object>put(
							"contentType",
							StringBundler.concat(
								StringPool.QUOTE, _CONTENT_TYPE,
								StringPool.QUOTE)
						).put(
							"dataDefinitionKey",
							StringBundler.concat(
								StringPool.QUOTE,
								dataDefinition.getDataDefinitionKey(),
								StringPool.QUOTE)
						).put(
							"siteKey",
							StringBundler.concat(
								StringPool.QUOTE, dataDefinition.getSiteId(),
								StringPool.QUOTE)
						).build(),
						getGraphQLFields())),
				"JSONObject/data",
				"JSONObject/dataDefinitionByContentTypeByDataDefinitionKey",
				"JSONObject/name", "Object/en_US"));
	}

	@Override
	@Test
	public void testGraphQLGetSiteDataDefinitionByContentTypeByDataDefinitionKeyNotFound()
		throws Exception {

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"dataDefinitionByContentTypeByDataDefinitionKey",
						HashMapBuilder.<String, Object>put(
							"contentType", "\"" + _CONTENT_TYPE + "\""
						).put(
							"dataDefinitionKey",
							"\"" + RandomTestUtil.randomString() + "\""
						).put(
							"siteKey",
							"\"" + irrelevantGroup.getGroupId() + "\""
						).build(),
						getGraphQLFields())),
				"JSONArray/errors", "Object/0", "JSONObject/extensions",
				"Object/code"));
	}

	@Override
	@Test
	public void testGraphQLGetSiteDataDefinitionByContentTypeByExternalReferenceCodeNotFound()
		throws Exception {

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"dataDefinitionByContentTypeByExternalReferenceCode",
						HashMapBuilder.<String, Object>put(
							"contentType", "\"" + _CONTENT_TYPE + "\""
						).put(
							"externalReferenceCode",
							"\"" + RandomTestUtil.randomString() + "\""
						).put(
							"siteKey",
							"\"" + irrelevantGroup.getGroupId() + "\""
						).build(),
						getGraphQLFields())),
				"JSONArray/errors", "Object/0", "JSONObject/extensions",
				"Object/code"));
	}

	@Override
	@Test
	public DataDefinition testGraphQLSiteDataDefinition_addDataDefinition()
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());
	}

	@Override
	@Test
	public void testPostDataDefinitionByContentType() throws Exception {
		super.testPostDataDefinitionByContentType();

		// Allow invalid field languages

		assertValid(
			DataDefinitionTestUtil.addDataDefinitionWithFieldset(
				testGroup.getGroupId()));

		// MustNotDuplicateFieldName

		try {
			dataDefinitionResource.postDataDefinitionByContentType(
				_CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-must-not-duplicate-field-name.json")));

			Assert.fail("An exception must be thrown");
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("text2", problem.getDetail());
			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"DataDefinitionValidationException.MustNotDuplicateFieldName",
				problem.getType());
		}

		// MustSetAvailableLocales

		try {
			dataDefinitionResource.postDataDefinitionByContentType(
				_CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-must-set-available-locales.json")));

			Assert.fail("An exception must be thrown");
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"DataDefinitionValidationException.MustSetAvailableLocales",
				problem.getType());
		}

		// MustSetDefaultLocaleAsAvailableLocale

		try {
			dataDefinitionResource.postDataDefinitionByContentType(
				_CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-must-set-default-locale-as-" +
							"available-locale.json")));

			Assert.fail("An exception must be thrown");
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("es_ES", problem.getDetail());
			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"DataDefinitionValidationException." +
					"MustSetDefaultLocaleAsAvailableLocale",
				problem.getType());
		}

		// MustSetFields

		_testDataDefinitionContentType.setAllowEmptyDataDefinition(false);

		try {
			dataDefinitionResource.postDataDefinitionByContentType(
				"test",
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-must-set-fields.json")));

			Assert.fail("An exception must be thrown");
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"DataDefinitionValidationException.MustSetFields",
				problem.getType());
		}

		_testDataDefinitionContentType.setAllowEmptyDataDefinition(true);

		dataDefinitionResource.postDataDefinitionByContentType(
			"test",
			DataDefinition.toDTO(
				DataDefinitionTestUtil.read(
					"data-definition-must-set-fields.json")));

		// MustSetFieldType

		try {
			dataDefinitionResource.postDataDefinitionByContentType(
				_CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-must-set-field-type.json")));

			Assert.fail("An exception must be thrown");
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("text1", problem.getDetail());
			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"DataDefinitionValidationException.MustSetFieldType",
				problem.getType());
		}

		// MustSetOptionsForField

		try {
			dataDefinitionResource.postDataDefinitionByContentType(
				_CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-must-set-field-options-for-" +
							"field.json")));

			Assert.fail("An exception must be thrown");
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("select1", problem.getDetail());
			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"DataDefinitionValidationException.MustSetOptionsForField",
				problem.getType());
		}

		// MustSetValidCharactersForFieldName

		try {
			dataDefinitionResource.postDataDefinitionByContentType(
				_CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-must-set-valid-characters-for-field-" +
							"name.json")));

			Assert.fail("An exception must be thrown");
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("#name*", problem.getDetail());
			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"DataDefinitionValidationException." +
					"MustSetValidCharactersForFieldName",
				problem.getType());
		}

		// MustSetValidCharactersForFieldType

		try {
			dataDefinitionResource.postDataDefinitionByContentType(
				_CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-must-set-valid-characters-for-field-" +
							"type.json")));

			Assert.fail("An exception must be thrown");
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("text$#", problem.getDetail());
			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"DataDefinitionValidationException." +
					"MustSetValidCharactersForFieldType",
				problem.getType());
		}

		// MustSetValidContentType

		try {
			dataDefinitionResource.postDataDefinitionByContentType(
				"INVALID",
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"localized-data-definition.json")));

			Assert.fail("An exception must be thrown");
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("INVALID", problem.getDetail());
			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"DataDefinitionValidationException.MustSetValidContentType",
				problem.getType());
		}

		// MustSetValidName

		try {
			dataDefinitionResource.postDataDefinitionByContentType(
				_CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-must-set-valid-name.json")));

			Assert.fail("An exception must be thrown");
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"DataDefinitionValidationException.MustSetValidName",
				problem.getType());
		}

		// MustSetValidType

		try {
			dataDefinitionResource.postDataDefinitionByContentType(
				_CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-must-set-valid-field-type.json")));

			Assert.fail("An exception must be thrown");
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("string", problem.getDetail());
			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"DataDefinitionValidationException.MustSetValidType",
				problem.getType());
		}

		// Provide default data layout name when no name is provided

		DataDefinition dataDefinition =
			dataDefinitionResource.postSiteDataDefinitionByContentType(
				testGroup.getGroupId(), _CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-empty-data-layout-name.json")));

		DataLayout dataLayout = dataDefinition.getDefaultDataLayout();

		Assert.assertEquals(dataDefinition.getName(), dataLayout.getName());

		dataDefinitionResource.deleteDataDefinition(dataDefinition.getId());

		// Provide empty string as the data definition field default value when
		// no default value is provided

		dataDefinition = DataDefinition.toDTO(
			DataDefinitionTestUtil.read("data-definition-basic.json"));

		DataDefinitionField[] dataDefinitionFields =
			dataDefinition.getDataDefinitionFields();

		DataDefinitionField dataDefinitionField = dataDefinitionFields[0];

		Assert.assertNull(dataDefinitionField.getDefaultValue());

		Assert.assertEquals(
			Arrays.toString(dataDefinitionFields), 1,
			dataDefinitionFields.length);

		dataDefinition =
			dataDefinitionResource.postSiteDataDefinitionByContentType(
				testGroup.getGroupId(), _CONTENT_TYPE, dataDefinition);

		dataDefinitionFields = dataDefinition.getDataDefinitionFields();

		dataDefinitionField = dataDefinitionFields[0];

		Assert.assertEquals(
			HashMapBuilder.<String, Object>put(
				"en_US", StringPool.BLANK
			).build(),
			dataDefinitionField.getDefaultValue());

		dataDefinitionResource.deleteDataDefinition(dataDefinition.getId());
	}

	@Override
	@Test
	public void testPostDataDefinitionCopy() throws Exception {
		DataDefinition randomDataDefinition =
			testGetDataDefinition_addDataDefinition();

		DataDefinition copiedDataDefinition =
			testPostDataDefinitionCopy_addDataDefinition(randomDataDefinition);

		_testCopiedDataDefinitionDataLayout(
			randomDataDefinition.getDefaultDataLayout(),
			copiedDataDefinition.getDefaultDataLayout());
		_testCopiedDataDefinitionFields(
			randomDataDefinition.getDataDefinitionFields(),
			copiedDataDefinition.getDataDefinitionFields());

		assertValid(copiedDataDefinition);
	}

	@Override
	@Test
	public void testPostSiteDataDefinitionByContentType() throws Exception {
		super.testPostSiteDataDefinitionByContentType();

		Group group = GroupTestUtil.addGroup();

		try {
			dataDefinitionResource.postSiteDataDefinitionByContentType(
				group.getGroupId(), _CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-invalid-row-size.json")));

			Assert.fail("An exception must be thrown");
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals("BAD_REQUEST", problem.getStatus());
			Assert.assertEquals(
				"DataLayoutValidationException.InvalidRowSize",
				problem.getType());

			Assert.assertEquals(
				0,
				_ddmStructureLocalService.getStructuresCount(
					group.getGroupId(),
					_portal.getClassNameId(
						TestDataDefinitionContentType.class)));
		}

		_testPostSiteDataDefinitionByContentTypeWithNestedFieldsets();
	}

	@Override
	@Test
	public void testPutDataDefinition() throws Exception {
		_testPutDataDefinitionPropagatesToLinkedDataDefinitions();
		_testPutDataDefinitionWithDefaultDataLayout();
		_testPutDataDefinitionWithFieldsetDefaultValues();
	}

	@Override
	@Test
	public DataDefinition
			testPutSiteDataDefinitionByContentTypeByExternalReferenceCode_addDataDefinition()
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());
	}

	@Override
	@Test
	public DataDefinition
			testPutSiteDataDefinitionByContentTypeByExternalReferenceCode_createDataDefinition()
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());
	}

	@Rule
	public SearchTestRule searchTestRule = new SearchTestRule();

	@Override
	protected void assertValid(DataDefinition dataDefinition) throws Exception {
		super.assertValid(dataDefinition);

		boolean valid = true;

		if (dataDefinition.getDataDefinitionFields() != null) {
			for (DataDefinitionField dataDefinitionField :
					dataDefinition.getDataDefinitionFields()) {

				if (Validator.isNotNull(dataDefinitionField.getFieldType()) &&
					Validator.isNotNull(dataDefinitionField.getLabel()) &&
					Validator.isNotNull(dataDefinitionField.getName()) &&
					Validator.isNotNull(dataDefinitionField.getTip())) {

					continue;
				}

				valid = false;
			}
		}
		else {
			valid = false;
		}

		Assert.assertTrue(valid);
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {"name"};
	}

	@Override
	protected String[] getIgnoredEntityFieldNames() {
		return new String[] {"name"};
	}

	@Override
	protected DataDefinition randomDataDefinition() throws Exception {
		return _createDataDefinition(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());
	}

	@Override
	protected DataDefinition testDeleteDataDefinition_addDataDefinition()
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());
	}

	@Override
	protected DataDefinition testGetDataDefinition_addDataDefinition()
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());
	}

	@Override
	protected DataDefinition
			testGetDataDefinitionByContentTypeContentTypePage_addDataDefinition(
				String contentType, DataDefinition dataDefinition)
		throws Exception {

		return dataDefinitionResource.postDataDefinitionByContentType(
			contentType, dataDefinition);
	}

	@Override
	protected String
			testGetDataDefinitionByContentTypeContentTypePage_getContentType()
		throws Exception {

		return _CONTENT_TYPE;
	}

	@Override
	protected DataDefinition
			testGetSiteDataDefinitionByContentTypeByDataDefinitionKey_addDataDefinition()
		throws Exception {

		DataDefinition dataDefinition =
			dataDefinitionResource.postSiteDataDefinitionByContentType(
				testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());

		dataDefinition.setContentType(_CONTENT_TYPE);

		return dataDefinition;
	}

	@Override
	protected DataDefinition
			testGetSiteDataDefinitionByContentTypeContentTypePage_addDataDefinition(
				Long siteId, String contentType, DataDefinition dataDefinition)
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			siteId, contentType, dataDefinition);
	}

	@Override
	protected String
			testGetSiteDataDefinitionByContentTypeContentTypePage_getContentType()
		throws Exception {

		return _CONTENT_TYPE;
	}

	@Override
	protected Long
			testGetSiteDataDefinitionByContentTypeContentTypePage_getSiteId()
		throws Exception {

		return testGroup.getGroupId();
	}

	@Override
	protected DataDefinition testGraphQLDataDefinition_addDataDefinition()
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());
	}

	@Override
	protected DataDefinition testPatchDataDefinition_addDataDefinition()
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());
	}

	@Override
	protected DataDefinition
			testPostDataDefinitionByContentType_addDataDefinition(
				DataDefinition dataDefinition)
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, dataDefinition);
	}

	@Override
	protected DataDefinition testPostDataDefinitionCopy_addDataDefinition(
			DataDefinition dataDefinition)
		throws Exception {

		return dataDefinitionResource.postDataDefinitionCopy(
			dataDefinition.getId());
	}

	@Override
	protected DataDefinition
			testPostSiteDataDefinitionByContentType_addDataDefinition(
				DataDefinition dataDefinition)
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, dataDefinition);
	}

	@Override
	protected DataDefinition testPutDataDefinition_addDataDefinition()
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());
	}

	@Override
	protected DataDefinition
			testPutDataDefinitionPermissionsPage_addDataDefinition()
		throws Exception {

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, randomDataDefinition());
	}

	private DataDefinition _addDataDefinitionWithFieldsets(
			String fileName, DataDefinition... fieldsetDataDefinitions)
		throws Exception {

		DataDefinition dataDefinition = DataDefinition.toDTO(
			DataDefinitionTestUtil.read(fileName));

		DataDefinitionField[] dataDefinitionFields =
			dataDefinition.getDataDefinitionFields();

		for (int i = 0; i < fieldsetDataDefinitions.length; i++) {
			Map<String, Object> customProperties =
				dataDefinitionFields[i].getCustomProperties();

			customProperties.put(
				"ddmStructureId", fieldsetDataDefinitions[i].getId());
		}

		return dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), _CONTENT_TYPE, dataDefinition);
	}

	private DataDefinition _createDataDefinition(
			String description, String name)
		throws Exception {

		DataDefinition dataDefinition = DataDefinition.toDTO(
			DataDefinitionTestUtil.read(
				"data-definition-with-fields-group.json"));

		dataDefinition.setDescription(
			HashMapBuilder.<String, Object>put(
				"en_US", description
			).put(
				"pt_BR", description
			).build());
		dataDefinition.setName(
			HashMapBuilder.<String, Object>put(
				"en_US", name
			).put(
				"pt_BR", name
			).build());
		dataDefinition.setSiteId(testGroup.getGroupId());

		return dataDefinition;
	}

	private List<DataDefinitionField> _getAllDataDefinitionFields(
		DataDefinitionField[] dataDefinitionFields) {

		List<DataDefinitionField> allDataDefinitionFields = new ArrayList<>();

		for (DataDefinitionField dataDefinitionField : dataDefinitionFields) {
			allDataDefinitionFields.add(dataDefinitionField);

			DataDefinitionField[] nestedDataDefinitionFields =
				dataDefinitionField.getNestedDataDefinitionFields();

			if (nestedDataDefinitionFields == null) {
				continue;
			}

			allDataDefinitionFields.addAll(
				_getAllDataDefinitionFields(nestedDataDefinitionFields));
		}

		return allDataDefinitionFields;
	}

	private DataDefinitionField _getDataDefinitionField(
		DataDefinition dataDefinition, String name) {

		for (DataDefinitionField dataDefinitionField :
				_getAllDataDefinitionFields(
					dataDefinition.getDataDefinitionFields())) {

			if (Objects.equals(dataDefinitionField.getName(), name)) {
				return dataDefinitionField;
			}
		}

		throw new AssertionError("No data definition field named " + name);
	}

	private List<String> _getDataLayoutColumnFieldNames(DataLayout dataLayout) {
		List<String> dataLayoutColumnFieldNames = new ArrayList<>();

		for (DataLayoutPage dataLayoutPage : dataLayout.getDataLayoutPages()) {
			for (DataLayoutRow dataLayoutRow :
					dataLayoutPage.getDataLayoutRows()) {

				for (DataLayoutColumn dataLayoutColumn :
						dataLayoutRow.getDataLayoutColumns()) {

					Collections.addAll(
						dataLayoutColumnFieldNames,
						dataLayoutColumn.getFieldNames());
				}
			}
		}

		return dataLayoutColumnFieldNames;
	}

	private DataDefinitionResource _getUserDataDefinitionResource(User user)
		throws Exception {

		return DataDefinitionResource.builder(
		).authentication(
			user.getEmailAddress(), user.getPasswordUnencrypted()
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	private void _testCopiedDataDefinitionDataLayout(
		DataLayout dataLayout1, DataLayout dataLayout2) {

		List<String> dataLayoutColumnFieldNames1 =
			_getDataLayoutColumnFieldNames(dataLayout1);

		List<String> dataLayoutColumnFieldNames2 =
			_getDataLayoutColumnFieldNames(dataLayout2);

		for (int i = 0; i < dataLayoutColumnFieldNames1.size(); i++) {
			Assert.assertEquals(
				"CopyOf" + dataLayoutColumnFieldNames1.get(i),
				dataLayoutColumnFieldNames2.get(i));
		}

		Assert.assertEquals(
			dataLayoutColumnFieldNames2.toString(),
			dataLayoutColumnFieldNames1.size(),
			dataLayoutColumnFieldNames2.size());
	}

	private void _testCopiedDataDefinitionFields(
		DataDefinitionField[] dataDefinitionFields1,
		DataDefinitionField[] dataDefinitionFields2) {

		for (int i = 0; i < dataDefinitionFields1.length; i++) {
			Assert.assertEquals(
				"CopyOf" + dataDefinitionFields1[i].getName(),
				dataDefinitionFields2[i].getName());

			Map<String, Object> customProperties1 =
				dataDefinitionFields1[i].getCustomProperties();
			Map<String, Object> customProperties2 =
				dataDefinitionFields2[i].getCustomProperties();

			Assert.assertEquals(
				customProperties1.containsKey("fieldReference"),
				customProperties2.containsKey("fieldReference"));

			Object fieldReference = customProperties1.get("fieldReference");

			if (fieldReference != null) {
				Assert.assertEquals(
					"CopyOf" + fieldReference,
					customProperties2.get("fieldReference"));
			}

			if (customProperties1.containsKey("structureId") ||
				Objects.equals(
					dataDefinitionFields1[i].getFieldType(), "fieldset")) {

				continue;
			}

			_testCopiedDataDefinitionFields(
				dataDefinitionFields1[i].getNestedDataDefinitionFields(),
				dataDefinitionFields2[i].getNestedDataDefinitionFields());
		}

		Assert.assertEquals(
			Arrays.toString(dataDefinitionFields2),
			dataDefinitionFields1.length, dataDefinitionFields2.length);
	}

	private void _testGetSiteDataDefinitionByContentTypeContentTypePageWithViewPermission()
		throws Exception {

		dataDefinitionResource.postSiteDataDefinitionByContentType(
			testGroup.getGroupId(), "journal", randomDataDefinition());

		DataDefinition dataDefinition =
			dataDefinitionResource.postSiteDataDefinitionByContentType(
				testGroup.getGroupId(), "journal", randomDataDefinition());

		DDMStructure ddmStructure = _ddmStructureLocalService.getStructure(
			dataDefinition.getId());

		Role role = _roleLocalService.getRole(
			testCompany.getCompanyId(), RoleConstants.USER);

		_resourcePermissionLocalService.setResourcePermissions(
			testCompany.getCompanyId(),
			ResourceActionsUtil.getCompositeModelName(
				_portal.getClassName(ddmStructure.getClassNameId()),
				DDMStructure.class.getName()),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(dataDefinition.getId()), role.getRoleId(),
			new String[] {ActionKeys.VIEW});

		DataDefinitionResource userDataDefinitionResource =
			_getUserDataDefinitionResource(
				UserTestUtil.addUser(
					testCompany, RandomTestUtil.randomString()));

		Page<DataDefinition> page =
			userDataDefinitionResource.
				getSiteDataDefinitionByContentTypeContentTypePage(
					testGroup.getGroupId(), "journal", null,
					Pagination.of(1, 10), null);

		assertEqualsIgnoringOrder(
			Arrays.asList(dataDefinition),
			(List<DataDefinition>)page.getItems());

		page =
			userDataDefinitionResource.
				getSiteDataDefinitionByContentTypeContentTypePage(
					testGroup.getGroupId(), "journal",
					MapUtil.getString(dataDefinition.getName(), "en_US"),
					Pagination.of(1, 10), null);

		assertEqualsIgnoringOrder(
			Arrays.asList(dataDefinition),
			(List<DataDefinition>)page.getItems());

		dataDefinitionResource.deleteDataDefinition(dataDefinition.getId());
	}

	private void _testGetSiteDataDefinitionByContentTypeContentTypePageWithoutViewPermission()
		throws Exception {

		DataDefinition dataDefinition =
			dataDefinitionResource.postSiteDataDefinitionByContentType(
				testGroup.getGroupId(), "journal", randomDataDefinition());

		DataDefinitionResource userDataDefinitionResource =
			_getUserDataDefinitionResource(
				UserTestUtil.addUser(
					testCompany, RandomTestUtil.randomString()));

		Page<DataDefinition> page =
			userDataDefinitionResource.
				getSiteDataDefinitionByContentTypeContentTypePage(
					testGroup.getGroupId(), "journal", null,
					Pagination.of(1, 10), null);

		Assert.assertEquals(0, page.getTotalCount());

		page =
			userDataDefinitionResource.
				getSiteDataDefinitionByContentTypeContentTypePage(
					testGroup.getGroupId(), "journal",
					MapUtil.getString(dataDefinition.getName(), "en_US"),
					Pagination.of(1, 10), null);

		Assert.assertEquals(0, page.getTotalCount());
	}

	private void _testGetSiteDataDefinitionsPage(
			String description, String keywords, String name)
		throws Exception {

		Long siteId =
			testGetSiteDataDefinitionByContentTypeContentTypePage_getSiteId();

		DataDefinition dataDefinition =
			testGetSiteDataDefinitionByContentTypeContentTypePage_addDataDefinition(
				siteId,
				testGetSiteDataDefinitionByContentTypeContentTypePage_getContentType(),
				_createDataDefinition(description, name));

		Page<DataDefinition> page =
			dataDefinitionResource.
				getSiteDataDefinitionByContentTypeContentTypePage(
					siteId,
					testGetSiteDataDefinitionByContentTypeContentTypePage_getContentType(),
					keywords, Pagination.of(1, 2), null);

		Assert.assertEquals(1, page.getTotalCount());

		assertEqualsIgnoringOrder(
			Arrays.asList(dataDefinition),
			(List<DataDefinition>)page.getItems());
		assertValid(page);

		dataDefinitionResource.deleteDataDefinition(dataDefinition.getId());
	}

	private void _testPostSiteDataDefinitionByContentTypeWithNestedFieldsets()
		throws Exception {

		DataDefinition fieldsetDataDefinition =
			dataDefinitionResource.postSiteDataDefinitionByContentType(
				testGroup.getGroupId(), _CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-fieldset-structure.json")));

		DataDefinition dataDefinition = _addDataDefinitionWithFieldsets(
			"data-definition-with-nested-fieldsets.json",
			fieldsetDataDefinition,
			_addDataDefinitionWithFieldsets(
				"data-definition-with-fieldset.json", fieldsetDataDefinition));

		List<DataDefinitionField> allDataDefinitionFields =
			_getAllDataDefinitionFields(
				dataDefinition.getDataDefinitionFields());

		Assert.assertEquals(
			allDataDefinitionFields.toString(), 5,
			allDataDefinitionFields.size());

		List<String> names = TransformUtil.transform(
			allDataDefinitionFields, DataDefinitionField::getName);

		Set<String> namesSet = SetUtil.fromCollection(names);

		Assert.assertEquals(names.toString(), names.size(), namesSet.size());

		List<String> fieldReferences = TransformUtil.transform(
			allDataDefinitionFields,
			dataDefinitionField -> MapUtil.getString(
				dataDefinitionField.getCustomProperties(), "fieldReference"));

		Set<String> fieldReferencesSet = SetUtil.fromCollection(
			fieldReferences);

		Assert.assertEquals(
			fieldReferences.toString(), fieldReferences.size(),
			fieldReferencesSet.size());

		DataDefinitionField fieldsetDataDefinitionField =
			fieldsetDataDefinition.getDataDefinitionFields()[0];

		Assert.assertTrue(
			names.toString(),
			names.contains(fieldsetDataDefinitionField.getName()));
		Assert.assertTrue(
			names.toString(),
			names.contains(fieldsetDataDefinitionField.getName() + "_1"));
	}

	private void _testPutDataDefinitionPropagatesToLinkedDataDefinitions()
		throws Exception {

		Queue<Long> queue = new LinkedList<>();

		BundleContext bundleContext = BundleContextTestUtil.getBundleContext(
			DataDefinitionResourceTest.class);

		ServiceRegistration<?> serviceRegistration =
			bundleContext.registerService(
				ServiceWrapper.class,
				new DDMStructureLocalServiceWrapper(_ddmStructureLocalService) {

					@Override
					public DDMStructure updateStructure(
							String externalReferenceCode, long userId,
							long structureId, long groupId,
							long parentStructureId, long classNameId,
							String structureKey, Map<Locale, String> nameMap,
							Map<Locale, String> descriptionMap,
							String definition, ServiceContext serviceContext)
						throws PortalException {

						queue.add(structureId);

						return super.updateStructure(
							externalReferenceCode, userId, structureId, groupId,
							parentStructureId, classNameId, structureKey,
							nameMap, descriptionMap, definition,
							serviceContext);
					}

				},
				HashMapDictionaryBuilder.<String, Object>put(
					"service.ranking", Integer.MAX_VALUE
				).put(
					"service.wrapper.class",
					DDMStructureLocalService.class.getName()
				).build());

		try {
			DataDefinition dataDefinition1 =
				dataDefinitionResource.postSiteDataDefinitionByContentType(
					testGroup.getGroupId(), _CONTENT_TYPE,
					DataDefinition.toDTO(
						DataDefinitionTestUtil.read("data-definition-1.json")));
			DataDefinition dataDefinition2 =
				dataDefinitionResource.postSiteDataDefinitionByContentType(
					testGroup.getGroupId(), _CONTENT_TYPE,
					DataDefinition.toDTO(
						DataDefinitionTestUtil.read(
							"data-definition-2-linked-to-data-definition-1." +
								"json")));
			DataDefinition dataDefinition3 =
				dataDefinitionResource.postSiteDataDefinitionByContentType(
					testGroup.getGroupId(), _CONTENT_TYPE,
					DataDefinition.toDTO(
						DataDefinitionTestUtil.read(
							"data-definition-3-linked-to-data-definition-2." +
								"json")));

			dataDefinitionResource.putDataDefinition(
				dataDefinition1.getId(), dataDefinition1);

			Assert.assertEquals(3, queue.size());

			dataDefinitionResource.deleteDataDefinition(
				dataDefinition2.getId());
			dataDefinitionResource.deleteDataDefinition(
				dataDefinition3.getId());

			queue.clear();

			Company company = CompanyTestUtil.addCompanyWithWebId(
				"www.able.com");

			long companyId = company.getCompanyId();

			try (SafeCloseable safeCloseable =
					CompanyThreadLocal.setCompanyIdWithSafeCloseable(
						companyId)) {

				User user = UserTestUtil.getAdminUser(companyId);

				Group group = GroupTestUtil.addGroup(
					companyId, user.getUserId(), 0);

				DataDefinitionField dataDefinitionField =
					dataDefinition2.getDataDefinitionFields()[0];

				Map<String, Object> customProperties =
					dataDefinitionField.getCustomProperties();

				customProperties.put("ddmStructureId", dataDefinition1.getId());

				DataDefinitionResource dataDefinitionResource =
					DataDefinitionResource.builder(
					).authentication(
						user.getEmailAddress(),
						PropsValues.DEFAULT_ADMIN_PASSWORD
					).endpoint(
						company.getVirtualHostname(),
						PortalUtil.getPortalServerPort(false), "http"
					).locale(
						LocaleUtil.getDefault()
					).build();

				dataDefinitionResource.postSiteDataDefinitionByContentType(
					group.getGroupId(), _CONTENT_TYPE, dataDefinition2);
			}

			dataDefinitionResource.putDataDefinition(
				dataDefinition1.getId(), dataDefinition1);

			Assert.assertEquals(1, queue.size());
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	private void _testPutDataDefinitionWithDefaultDataLayout()
		throws Exception {

		DataDefinition postDataDefinition =
			testPutDataDefinition_addDataDefinition();

		DataDefinition randomDataDefinition = randomDataDefinition();

		DataLayout newDataLayout = DataLayoutTestUtil.createDataLayout(
			postDataDefinition.getId(), "Data Layout Updated",
			postDataDefinition.getSiteId());

		randomDataDefinition.setDefaultDataLayout(newDataLayout);

		DataDefinition putDataDefinition =
			dataDefinitionResource.putDataDefinition(
				postDataDefinition.getId(), randomDataDefinition);

		assertEquals(randomDataDefinition, putDataDefinition);
		assertValid(putDataDefinition);

		DataDefinition getDataDefinition =
			dataDefinitionResource.getDataDefinition(putDataDefinition.getId());

		assertEquals(randomDataDefinition, getDataDefinition);
		assertValid(getDataDefinition);
	}

	private void _testPutDataDefinitionWithFieldsetDefaultValues()
		throws Exception {

		DataDefinition fieldsetDataDefinition =
			dataDefinitionResource.postSiteDataDefinitionByContentType(
				testGroup.getGroupId(), _CONTENT_TYPE,
				DataDefinition.toDTO(
					DataDefinitionTestUtil.read(
						"data-definition-fieldset-structure.json")));

		DataDefinition dataDefinition = _addDataDefinitionWithFieldsets(
			"data-definition-with-fieldset.json", fieldsetDataDefinition);

		DataDefinitionField[] fieldsetDataDefinitionFields =
			fieldsetDataDefinition.getDataDefinitionFields();

		String name = fieldsetDataDefinitionFields[0].getName();

		DataDefinitionField dataDefinitionField = _getDataDefinitionField(
			dataDefinition, name);

		String defaultValue = RandomTestUtil.randomString();

		dataDefinitionField.setDefaultValue(
			HashMapBuilder.<String, Object>put(
				"en_US", defaultValue
			).build());

		dataDefinitionResource.putDataDefinition(
			dataDefinition.getId(), dataDefinition);

		Assert.assertEquals(
			defaultValue,
			MapUtil.getString(
				_getDataDefinitionField(
					dataDefinitionResource.getDataDefinition(
						dataDefinition.getId()),
					name
				).getDefaultValue(),
				"en_US"));
	}

	private static final String _CONTENT_TYPE = "test";

	@Inject
	private static ResourceActions _resourceActions;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DDMStructureLocalService _ddmStructureLocalService;

	@Inject(type = Portal.class)
	private Portal _portal;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject(
		filter = "content.type=test", type = DataDefinitionContentType.class
	)
	private TestDataDefinitionContentType _testDataDefinitionContentType;

}