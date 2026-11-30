/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.language.override.resource.v1_0.test;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.headless.admin.language.override.client.dto.v1_0.LanguageOverride;
import com.liferay.headless.admin.language.override.client.http.HttpInvoker;
import com.liferay.headless.admin.language.override.client.pagination.Page;
import com.liferay.headless.admin.language.override.client.pagination.Pagination;
import com.liferay.headless.admin.language.override.client.resource.v1_0.LanguageOverrideResource;
import com.liferay.headless.admin.language.override.client.serdes.v1_0.LanguageOverrideSerDes;
import com.liferay.headless.batch.engine.client.dto.v1_0.ImportTask;
import com.liferay.headless.batch.engine.client.resource.v1_0.ImportTaskResource;
import com.liferay.petra.function.UnsafeTriConsumer;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONDeserializer;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.JAXRSWhiteboardTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.search.test.rule.SearchTestRule;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.vulcan.resource.EntityModelResource;

import jakarta.annotation.Generated;

import jakarta.ws.rs.core.MultivaluedHashMap;

import java.lang.reflect.Method;

import java.text.Format;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TimeZone;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Thiago Buarque
 * @generated
 */
@Generated("")
public abstract class BaseLanguageOverrideResourceTestCase {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@BeforeClass
	public static void setUpClass() throws Exception {
		_format = FastDateFormatFactoryUtil.getSimpleDateFormat(
			"yyyy-MM-dd'T'HH:mm:ss'Z'");

		JAXRSWhiteboardTestUtil.ensureReady();
	}

	@Before
	public void setUp() throws Exception {
		irrelevantGroup = GroupTestUtil.addGroup();
		testGroup = GroupTestUtil.addGroup();

		testCompany = CompanyLocalServiceUtil.getCompany(
			testGroup.getCompanyId());

		_languageOverrideResource.setContextCompany(testCompany);

		_testCompanyAdminUser = UserTestUtil.getAdminUser(
			testCompany.getCompanyId());

		languageOverrideResource = LanguageOverrideResource.builder(
		).authentication(
			_testCompanyAdminUser.getEmailAddress(),
			PropsValues.DEFAULT_ADMIN_PASSWORD
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();

		importTaskResource = ImportTaskResource.builder(
		).authentication(
			_testCompanyAdminUser.getEmailAddress(),
			PropsValues.DEFAULT_ADMIN_PASSWORD
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	@After
	public void tearDown() throws Exception {
		GroupTestUtil.deleteGroup(irrelevantGroup);
		GroupTestUtil.deleteGroup(testGroup);
	}

	@Test
	public void testClientSerDesToDTO() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		LanguageOverride languageOverride1 = randomLanguageOverride();

		String json = objectMapper.writeValueAsString(languageOverride1);

		LanguageOverride languageOverride2 = LanguageOverrideSerDes.toDTO(json);

		Assert.assertTrue(equals(languageOverride1, languageOverride2));
	}

	@Test
	public void testClientSerDesToJSON() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		LanguageOverride languageOverride = randomLanguageOverride();

		String json1 = objectMapper.writeValueAsString(languageOverride);
		String json2 = LanguageOverrideSerDes.toJSON(languageOverride);

		Assert.assertEquals(
			objectMapper.readTree(json1), objectMapper.readTree(json2));
	}

	protected ObjectMapper getClientSerDesObjectMapper() {
		return new ObjectMapper() {
			{
				configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true);
				configure(
					SerializationFeature.WRITE_ENUMS_USING_TO_STRING, true);
				enable(SerializationFeature.INDENT_OUTPUT);
				setDateFormat(new ISO8601DateFormat());
				setSerializationInclusion(JsonInclude.Include.NON_EMPTY);
				setSerializationInclusion(JsonInclude.Include.NON_NULL);
				setVisibility(
					PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
				setVisibility(
					PropertyAccessor.GETTER, JsonAutoDetect.Visibility.NONE);
			}
		};
	}

	@Test
	public void testEscapeRegexInStringFields() throws Exception {
		String regex = "^[0-9]+(\\.[0-9]{1,2})\"?";

		LanguageOverride languageOverride = randomLanguageOverride();

		languageOverride.setExternalReferenceCode(regex);
		languageOverride.setKey(regex);
		languageOverride.setLanguageId(regex);
		languageOverride.setValue(regex);

		String json = LanguageOverrideSerDes.toJSON(languageOverride);

		Assert.assertFalse(json.contains(regex));

		languageOverride = LanguageOverrideSerDes.toDTO(json);

		Assert.assertEquals(regex, languageOverride.getExternalReferenceCode());
		Assert.assertEquals(regex, languageOverride.getKey());
		Assert.assertEquals(regex, languageOverride.getLanguageId());
		Assert.assertEquals(regex, languageOverride.getValue());
	}

	@Test
	public void testDeleteLanguageOverrideByExternalReferenceCode()
		throws Exception {

		@SuppressWarnings("PMD.UnusedLocalVariable")
		LanguageOverride languageOverride =
			testDeleteLanguageOverrideByExternalReferenceCode_addLanguageOverride();

		assertHttpResponseStatusCode(
			204,
			languageOverrideResource.
				deleteLanguageOverrideByExternalReferenceCodeHttpResponse(
					languageOverride.getExternalReferenceCode()));

		assertHttpResponseStatusCode(
			404,
			languageOverrideResource.
				getLanguageOverrideByExternalReferenceCodeHttpResponse(
					languageOverride.getExternalReferenceCode()));
		assertHttpResponseStatusCode(
			404,
			languageOverrideResource.
				getLanguageOverrideByExternalReferenceCodeHttpResponse("-"));
	}

	protected LanguageOverride
			testDeleteLanguageOverrideByExternalReferenceCode_addLanguageOverride()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLDeleteLanguageOverrideByExternalReferenceCode()
		throws Exception {

		// No namespace

		@SuppressWarnings("PMD.UnusedLocalVariable")
		LanguageOverride languageOverride1 =
			testGraphQLDeleteLanguageOverrideByExternalReferenceCode_addLanguageOverride();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"deleteLanguageOverrideByExternalReferenceCode",
						new HashMap<String, Object>() {
							{
								put(
									"externalReferenceCode",
									"\"" +
										languageOverride1.
											getExternalReferenceCode() + "\"");
							}
						})),
				"JSONObject/data",
				"Object/deleteLanguageOverrideByExternalReferenceCode"));

		JSONArray errorsJSONArray1 = JSONUtil.getValueAsJSONArray(
			invokeGraphQLQuery(
				new GraphQLField(
					"languageOverrideByExternalReferenceCode",
					new HashMap<String, Object>() {
						{
							put(
								"externalReferenceCode",
								"\"" +
									languageOverride1.
										getExternalReferenceCode() + "\"");
						}
					},
					getGraphQLFields())),
			"JSONArray/errors");

		Assert.assertTrue(errorsJSONArray1.length() > 0);

		// Using the namespace headlessAdminLanguageOverride_v1_0

		@SuppressWarnings("PMD.UnusedLocalVariable")
		LanguageOverride languageOverride2 =
			testGraphQLDeleteLanguageOverrideByExternalReferenceCode_addLanguageOverride();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"headlessAdminLanguageOverride_v1_0",
						new GraphQLField(
							"deleteLanguageOverrideByExternalReferenceCode",
							new HashMap<String, Object>() {
								{
									put(
										"externalReferenceCode",
										"\"" +
											languageOverride2.
												getExternalReferenceCode() +
													"\"");
								}
							}))),
				"JSONObject/data",
				"JSONObject/headlessAdminLanguageOverride_v1_0",
				"Object/deleteLanguageOverrideByExternalReferenceCode"));

		JSONArray errorsJSONArray2 = JSONUtil.getValueAsJSONArray(
			invokeGraphQLQuery(
				new GraphQLField(
					"headlessAdminLanguageOverride_v1_0",
					new GraphQLField(
						"languageOverrideByExternalReferenceCode",
						new HashMap<String, Object>() {
							{
								put(
									"externalReferenceCode",
									"\"" +
										languageOverride2.
											getExternalReferenceCode() + "\"");
							}
						},
						getGraphQLFields()))),
			"JSONArray/errors");

		Assert.assertTrue(errorsJSONArray2.length() > 0);
	}

	protected LanguageOverride
			testGraphQLDeleteLanguageOverrideByExternalReferenceCode_addLanguageOverride()
		throws Exception {

		return testGraphQLLanguageOverride_addLanguageOverride();
	}

	@Test
	public void testGetLanguageOverrideByExternalReferenceCode()
		throws Exception {

		LanguageOverride postLanguageOverride =
			testGetLanguageOverrideByExternalReferenceCode_addLanguageOverride();

		LanguageOverride getLanguageOverride =
			languageOverrideResource.getLanguageOverrideByExternalReferenceCode(
				postLanguageOverride.getExternalReferenceCode());

		assertEquals(postLanguageOverride, getLanguageOverride);
		assertValid(getLanguageOverride);
	}

	protected LanguageOverride
			testGetLanguageOverrideByExternalReferenceCode_addLanguageOverride()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLGetLanguageOverrideByExternalReferenceCode()
		throws Exception {

		LanguageOverride languageOverride =
			testGraphQLGetLanguageOverrideByExternalReferenceCode_addLanguageOverride();

		// No namespace

		Assert.assertTrue(
			equals(
				languageOverride,
				LanguageOverrideSerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"languageOverrideByExternalReferenceCode",
								new HashMap<String, Object>() {
									{
										put(
											"externalReferenceCode",
											"\"" +
												languageOverride.
													getExternalReferenceCode() +
														"\"");
									}
								},
								getGraphQLFields())),
						"JSONObject/data",
						"Object/languageOverrideByExternalReferenceCode"))));

		// Using the namespace headlessAdminLanguageOverride_v1_0

		Assert.assertTrue(
			equals(
				languageOverride,
				LanguageOverrideSerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"headlessAdminLanguageOverride_v1_0",
								new GraphQLField(
									"languageOverrideByExternalReferenceCode",
									new HashMap<String, Object>() {
										{
											put(
												"externalReferenceCode",
												"\"" +
													languageOverride.
														getExternalReferenceCode() +
															"\"");
										}
									},
									getGraphQLFields()))),
						"JSONObject/data",
						"JSONObject/headlessAdminLanguageOverride_v1_0",
						"Object/languageOverrideByExternalReferenceCode"))));
	}

	@Test
	public void testGraphQLGetLanguageOverrideByExternalReferenceCodeNotFound()
		throws Exception {

		String irrelevantExternalReferenceCode =
			"\"" + RandomTestUtil.randomString() + "\"";

		// No namespace

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"languageOverrideByExternalReferenceCode",
						new HashMap<String, Object>() {
							{
								put(
									"externalReferenceCode",
									irrelevantExternalReferenceCode);
							}
						},
						getGraphQLFields())),
				"JSONArray/errors", "Object/0", "JSONObject/extensions",
				"Object/code"));

		// Using the namespace headlessAdminLanguageOverride_v1_0

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"headlessAdminLanguageOverride_v1_0",
						new GraphQLField(
							"languageOverrideByExternalReferenceCode",
							new HashMap<String, Object>() {
								{
									put(
										"externalReferenceCode",
										irrelevantExternalReferenceCode);
								}
							},
							getGraphQLFields()))),
				"JSONArray/errors", "Object/0", "JSONObject/extensions",
				"Object/code"));
	}

	protected LanguageOverride
			testGraphQLGetLanguageOverrideByExternalReferenceCode_addLanguageOverride()
		throws Exception {

		return testGraphQLLanguageOverride_addLanguageOverride();
	}

	@Test
	public void testGetLanguageOverridesPage() throws Exception {
		Page<LanguageOverride> page =
			languageOverrideResource.getLanguageOverridesPage(
				null, null, Pagination.of(1, 10), null);

		long totalCount = page.getTotalCount();

		LanguageOverride languageOverride1 =
			testGetLanguageOverridesPage_addLanguageOverride(
				randomLanguageOverride());

		LanguageOverride languageOverride2 =
			testGetLanguageOverridesPage_addLanguageOverride(
				randomLanguageOverride());

		page = languageOverrideResource.getLanguageOverridesPage(
			null, null, Pagination.of(1, (int)totalCount + 2), null);

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			languageOverride1, (List<LanguageOverride>)page.getItems());
		assertContains(
			languageOverride2, (List<LanguageOverride>)page.getItems());
		assertValid(page, testGetLanguageOverridesPage_getExpectedActions());
	}

	protected Map<String, Map<String, String>>
			testGetLanguageOverridesPage_getExpectedActions()
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetLanguageOverridesPageWithFilterDateTimeEquals()
		throws Exception {

		List<EntityField> entityFields = getEntityFields(
			EntityField.Type.DATE_TIME);

		if (entityFields.isEmpty()) {
			return;
		}

		LanguageOverride languageOverride1 = randomLanguageOverride();

		languageOverride1 = testGetLanguageOverridesPage_addLanguageOverride(
			languageOverride1);

		for (EntityField entityField : entityFields) {
			Page<LanguageOverride> page =
				languageOverrideResource.getLanguageOverridesPage(
					null,
					getFilterString(entityField, "between", languageOverride1),
					Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(languageOverride1),
				(List<LanguageOverride>)page.getItems());
		}
	}

	@Test
	public void testGetLanguageOverridesPageWithFilterDoubleEquals()
		throws Exception {

		testGetLanguageOverridesPageWithFilter("eq", EntityField.Type.DOUBLE);
	}

	@Test
	public void testGetLanguageOverridesPageWithFilterStringContains()
		throws Exception {

		testGetLanguageOverridesPageWithFilter(
			"contains", EntityField.Type.STRING);
	}

	@Test
	public void testGetLanguageOverridesPageWithFilterStringEquals()
		throws Exception {

		testGetLanguageOverridesPageWithFilter("eq", EntityField.Type.STRING);
	}

	@Test
	public void testGetLanguageOverridesPageWithFilterStringStartsWith()
		throws Exception {

		testGetLanguageOverridesPageWithFilter(
			"startswith", EntityField.Type.STRING);
	}

	protected void testGetLanguageOverridesPageWithFilter(
			String operator, EntityField.Type type)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		LanguageOverride languageOverride1 =
			testGetLanguageOverridesPage_addLanguageOverride(
				randomLanguageOverride());

		@SuppressWarnings("PMD.UnusedLocalVariable")
		LanguageOverride languageOverride2 =
			testGetLanguageOverridesPage_addLanguageOverride(
				randomLanguageOverride());

		for (EntityField entityField : entityFields) {
			Page<LanguageOverride> page =
				languageOverrideResource.getLanguageOverridesPage(
					null,
					getFilterString(entityField, operator, languageOverride1),
					Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(languageOverride1),
				(List<LanguageOverride>)page.getItems());
		}
	}

	@Test
	public void testGetLanguageOverridesPageWithPagination() throws Exception {
		Page<LanguageOverride> languageOverridesPage =
			languageOverrideResource.getLanguageOverridesPage(
				null, null, null, null);

		int totalCount = GetterUtil.getInteger(
			languageOverridesPage.getTotalCount());

		LanguageOverride languageOverride1 =
			testGetLanguageOverridesPage_addLanguageOverride(
				randomLanguageOverride());

		LanguageOverride languageOverride2 =
			testGetLanguageOverridesPage_addLanguageOverride(
				randomLanguageOverride());

		LanguageOverride languageOverride3 =
			testGetLanguageOverridesPage_addLanguageOverride(
				randomLanguageOverride());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<LanguageOverride> page1 =
				languageOverrideResource.getLanguageOverridesPage(
					null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				languageOverride1, (List<LanguageOverride>)page1.getItems());

			Page<LanguageOverride> page2 =
				languageOverrideResource.getLanguageOverridesPage(
					null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			assertContains(
				languageOverride2, (List<LanguageOverride>)page2.getItems());

			Page<LanguageOverride> page3 =
				languageOverrideResource.getLanguageOverridesPage(
					null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			assertContains(
				languageOverride3, (List<LanguageOverride>)page3.getItems());
		}
		else {
			Page<LanguageOverride> page1 =
				languageOverrideResource.getLanguageOverridesPage(
					null, null, Pagination.of(1, totalCount + 2), null);

			List<LanguageOverride> languageOverrides1 =
				(List<LanguageOverride>)page1.getItems();

			Assert.assertEquals(
				languageOverrides1.toString(), totalCount + 2,
				languageOverrides1.size());

			Page<LanguageOverride> page2 =
				languageOverrideResource.getLanguageOverridesPage(
					null, null, Pagination.of(2, totalCount + 2), null);

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<LanguageOverride> languageOverrides2 =
				(List<LanguageOverride>)page2.getItems();

			Assert.assertEquals(
				languageOverrides2.toString(), 1, languageOverrides2.size());

			Page<LanguageOverride> page3 =
				languageOverrideResource.getLanguageOverridesPage(
					null, null, Pagination.of(1, (int)totalCount + 3), null);

			assertContains(
				languageOverride1, (List<LanguageOverride>)page3.getItems());
			assertContains(
				languageOverride2, (List<LanguageOverride>)page3.getItems());
			assertContains(
				languageOverride3, (List<LanguageOverride>)page3.getItems());
		}
	}

	@Test
	public void testGetLanguageOverridesPageWithSortDateTime()
		throws Exception {

		testGetLanguageOverridesPageWithSort(
			EntityField.Type.DATE_TIME,
			(entityField, languageOverride1, languageOverride2) -> {
				BeanTestUtil.setProperty(
					languageOverride1, entityField.getName(),
					new Date(System.currentTimeMillis() - (2 * Time.MINUTE)));
			});
	}

	@Test
	public void testGetLanguageOverridesPageWithSortDouble() throws Exception {
		testGetLanguageOverridesPageWithSort(
			EntityField.Type.DOUBLE,
			(entityField, languageOverride1, languageOverride2) -> {
				BeanTestUtil.setProperty(
					languageOverride1, entityField.getName(), 0.1);
				BeanTestUtil.setProperty(
					languageOverride2, entityField.getName(), 0.5);
			});
	}

	@Test
	public void testGetLanguageOverridesPageWithSortInteger() throws Exception {
		testGetLanguageOverridesPageWithSort(
			EntityField.Type.INTEGER,
			(entityField, languageOverride1, languageOverride2) -> {
				BeanTestUtil.setProperty(
					languageOverride1, entityField.getName(), 0);
				BeanTestUtil.setProperty(
					languageOverride2, entityField.getName(), 1);
			});
	}

	@Test
	public void testGetLanguageOverridesPageWithSortString() throws Exception {
		testGetLanguageOverridesPageWithSort(
			EntityField.Type.STRING,
			(entityField, languageOverride1, languageOverride2) -> {
				Class<?> clazz = languageOverride1.getClass();

				String entityFieldName = entityField.getName();

				Method method = clazz.getMethod(
					"get" + StringUtil.upperCaseFirstLetter(entityFieldName));

				Class<?> returnType = method.getReturnType();

				if (returnType.isAssignableFrom(Map.class)) {
					BeanTestUtil.setProperty(
						languageOverride1, entityFieldName,
						Collections.singletonMap("Aaa", "Aaa"));
					BeanTestUtil.setProperty(
						languageOverride2, entityFieldName,
						Collections.singletonMap("Bbb", "Bbb"));
				}
				else if (entityFieldName.contains("email")) {
					BeanTestUtil.setProperty(
						languageOverride1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
					BeanTestUtil.setProperty(
						languageOverride2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
				}
				else {
					BeanTestUtil.setProperty(
						languageOverride1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
					BeanTestUtil.setProperty(
						languageOverride2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
				}
			});
	}

	protected void testGetLanguageOverridesPageWithSort(
			EntityField.Type type,
			UnsafeTriConsumer
				<EntityField, LanguageOverride, LanguageOverride, Exception>
					unsafeTriConsumer)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		LanguageOverride languageOverride1 = randomLanguageOverride();
		LanguageOverride languageOverride2 = randomLanguageOverride();

		for (EntityField entityField : entityFields) {
			unsafeTriConsumer.accept(
				entityField, languageOverride1, languageOverride2);
		}

		languageOverride1 = testGetLanguageOverridesPage_addLanguageOverride(
			languageOverride1);

		languageOverride2 = testGetLanguageOverridesPage_addLanguageOverride(
			languageOverride2);

		Page<LanguageOverride> page =
			languageOverrideResource.getLanguageOverridesPage(
				null, null, null, null);

		for (EntityField entityField : entityFields) {
			Page<LanguageOverride> ascPage =
				languageOverrideResource.getLanguageOverridesPage(
					null, null, Pagination.of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":asc");

			assertContains(
				languageOverride1, (List<LanguageOverride>)ascPage.getItems());
			assertContains(
				languageOverride2, (List<LanguageOverride>)ascPage.getItems());

			Page<LanguageOverride> descPage =
				languageOverrideResource.getLanguageOverridesPage(
					null, null, Pagination.of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":desc");

			assertContains(
				languageOverride2, (List<LanguageOverride>)descPage.getItems());
			assertContains(
				languageOverride1, (List<LanguageOverride>)descPage.getItems());
		}
	}

	protected LanguageOverride testGetLanguageOverridesPage_addLanguageOverride(
			LanguageOverride languageOverride)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLGetLanguageOverridesPage() throws Exception {
		GraphQLField graphQLField =
			testGraphQLGetLanguageOverridesPageLanguageOverride_getGraphQLField();

		// No namespace

		JSONObject languageOverridesJSONObject = JSONUtil.getValueAsJSONObject(
			invokeGraphQLQuery(graphQLField), "JSONObject/data",
			"JSONObject/languageOverrides");

		long totalCount = languageOverridesJSONObject.getLong("totalCount");

		LanguageOverride languageOverride1 =
			testGraphQLLanguageOverride_addLanguageOverride(
				randomLanguageOverride());

		LanguageOverride languageOverride2 =
			testGraphQLLanguageOverride_addLanguageOverride(
				randomLanguageOverride());

		languageOverridesJSONObject = JSONUtil.getValueAsJSONObject(
			invokeGraphQLQuery(graphQLField), "JSONObject/data",
			"JSONObject/languageOverrides");

		Assert.assertEquals(
			totalCount + 2, languageOverridesJSONObject.getLong("totalCount"));

		assertContains(
			languageOverride1,
			Arrays.asList(
				LanguageOverrideSerDes.toDTOs(
					languageOverridesJSONObject.getString("items"))));
		assertContains(
			languageOverride2,
			Arrays.asList(
				LanguageOverrideSerDes.toDTOs(
					languageOverridesJSONObject.getString("items"))));

		// Using the namespace headlessAdminLanguageOverride_v1_0

		languageOverridesJSONObject = JSONUtil.getValueAsJSONObject(
			invokeGraphQLQuery(
				new GraphQLField(
					"headlessAdminLanguageOverride_v1_0", graphQLField)),
			"JSONObject/data", "JSONObject/headlessAdminLanguageOverride_v1_0",
			"JSONObject/languageOverrides");

		Assert.assertEquals(
			totalCount + 2, languageOverridesJSONObject.getLong("totalCount"));

		assertContains(
			languageOverride1,
			Arrays.asList(
				LanguageOverrideSerDes.toDTOs(
					languageOverridesJSONObject.getString("items"))));
		assertContains(
			languageOverride2,
			Arrays.asList(
				LanguageOverrideSerDes.toDTOs(
					languageOverridesJSONObject.getString("items"))));
	}

	protected GraphQLField
			testGraphQLGetLanguageOverridesPageLanguageOverride_getGraphQLField()
		throws Exception {

		return new GraphQLField(
			"languageOverrides",
			new HashMap<String, Object>() {
				{
					put("search", null);
					put("page", 1);
					put("pageSize", 10);
				}
			},
			new GraphQLField("items", getGraphQLFields()),
			new GraphQLField("page"), new GraphQLField("totalCount"));
	}

	@Test
	public void testPostLanguageOverride() throws Exception {
		LanguageOverride randomLanguageOverride = randomLanguageOverride();

		LanguageOverride postLanguageOverride =
			testPostLanguageOverride_addLanguageOverride(
				randomLanguageOverride);

		assertEquals(randomLanguageOverride, postLanguageOverride);
		assertValid(postLanguageOverride);
	}

	protected LanguageOverride testPostLanguageOverride_addLanguageOverride(
			LanguageOverride languageOverride)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLPostLanguageOverride() throws Exception {
		LanguageOverride randomLanguageOverride = randomLanguageOverride();

		LanguageOverride languageOverride =
			testGraphQLLanguageOverride_addLanguageOverride(
				randomLanguageOverride);

		Assert.assertTrue(equals(randomLanguageOverride, languageOverride));
	}

	@Test
	public void testPutLanguageOverrideByExternalReferenceCode()
		throws Exception {

		LanguageOverride postLanguageOverride =
			testPutLanguageOverrideByExternalReferenceCode_addLanguageOverride();

		LanguageOverride randomLanguageOverride = randomLanguageOverride();

		LanguageOverride putLanguageOverride =
			languageOverrideResource.putLanguageOverrideByExternalReferenceCode(
				postLanguageOverride.getExternalReferenceCode(),
				randomLanguageOverride);

		assertEquals(randomLanguageOverride, putLanguageOverride);
		assertValid(putLanguageOverride);

		LanguageOverride getLanguageOverride =
			languageOverrideResource.getLanguageOverrideByExternalReferenceCode(
				putLanguageOverride.getExternalReferenceCode());

		assertEquals(randomLanguageOverride, getLanguageOverride);
		assertValid(getLanguageOverride);

		LanguageOverride newLanguageOverride =
			testPutLanguageOverrideByExternalReferenceCode_createLanguageOverride();

		putLanguageOverride =
			languageOverrideResource.putLanguageOverrideByExternalReferenceCode(
				newLanguageOverride.getExternalReferenceCode(),
				newLanguageOverride);

		assertEquals(newLanguageOverride, putLanguageOverride);
		assertValid(putLanguageOverride);

		getLanguageOverride =
			languageOverrideResource.getLanguageOverrideByExternalReferenceCode(
				putLanguageOverride.getExternalReferenceCode());

		assertEquals(newLanguageOverride, getLanguageOverride);

		Assert.assertEquals(
			newLanguageOverride.getExternalReferenceCode(),
			putLanguageOverride.getExternalReferenceCode());
	}

	protected LanguageOverride
			testPutLanguageOverrideByExternalReferenceCode_addLanguageOverride()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected LanguageOverride
			testPutLanguageOverrideByExternalReferenceCode_createLanguageOverride()
		throws Exception {

		return randomLanguageOverride();
	}

	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		LanguageOverride languageOverride1 =
			testBatchEngineDeleteImportTask_addLanguageOverride();

		testBatchEngineDeleteImportTask_deleteLanguageOverride(
			200, languageOverride1.getExternalReferenceCode());
	}

	protected LanguageOverride
			testBatchEngineDeleteImportTask_addLanguageOverride()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected void testBatchEngineDeleteImportTask_deleteLanguageOverride(
			int expectedStatusCode, String externalReferenceCode,
			String... parameters)
		throws Exception {

		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		httpInvoker.body(
			JSONUtil.putAll(
				JSONUtil.put(
					"externalReferenceCode", () -> externalReferenceCode)
			).toString(),
			"application/json");
		httpInvoker.httpMethod(HttpInvoker.HttpMethod.DELETE);

		for (int i = 0; i < parameters.length; i += 2) {
			httpInvoker.parameter(parameters[i], parameters[i + 1]);
		}

		httpInvoker.path(
			"http://" + testCompany.getVirtualHostname() + ":" +
				PortalUtil.getPortalServerPort(false) +
					"/o/headless-batch-engine/v1.0/import-task/com.liferay.headless.admin.language.override.dto.v1_0.LanguageOverride");
		httpInvoker.userNameAndPassword(
			_testCompanyAdminUser.getEmailAddress() + ":" +
				PropsValues.DEFAULT_ADMIN_PASSWORD);

		HttpInvoker.HttpResponse httpResponse = httpInvoker.invoke();

		Assert.assertEquals(expectedStatusCode, httpResponse.getStatusCode());

		if (expectedStatusCode == 200) {
			waitForFinish(
				"COMPLETED",
				JSONFactoryUtil.createJSONObject(httpResponse.getContent()));
		}
	}

	@Rule
	public SearchTestRule searchTestRule = new SearchTestRule();

	protected LanguageOverride testGraphQLLanguageOverride_addLanguageOverride()
		throws Exception {

		return testGraphQLLanguageOverride_addLanguageOverride(
			randomLanguageOverride());
	}

	protected LanguageOverride testGraphQLLanguageOverride_addLanguageOverride(
			LanguageOverride languageOverride)
		throws Exception {

		JSONDeserializer<LanguageOverride> jsonDeserializer =
			JSONFactoryUtil.createJSONDeserializer();

		StringBuilder sb = new StringBuilder("{");

		for (java.lang.reflect.Field field :
				getDeclaredFields(LanguageOverride.class)) {

			if (getGraphQLValue(field.get(languageOverride)) != null) {
				if (sb.length() > 1) {
					sb.append(", ");
				}

				sb.append(field.getName());
				sb.append(": ");
				sb.append(getGraphQLValue(field.get(languageOverride)));
			}
		}

		sb.append("}");

		List<GraphQLField> graphQLFields = getGraphQLFields();

		return jsonDeserializer.deserialize(
			JSONUtil.getValueAsString(
				invokeGraphQLMutation(
					new GraphQLField(
						"createLanguageOverride",
						new HashMap<String, Object>() {
							{
								put("languageOverride", sb.toString());
							}
						},
						graphQLFields)),
				"JSONObject/data", "JSONObject/createLanguageOverride"),
			LanguageOverride.class);
	}

	protected String getGraphQLValue(Object value) throws Exception {
		if (value == null) {
			return null;
		}
		else if (value instanceof Boolean || value instanceof Number) {
			return value.toString();
		}
		else if (value instanceof Date) {
			Date date = (Date)value;

			return "\"" +
				DateUtil.getDate(
					date, "yyyy-MM-dd'T'HH:mm:ss'Z'", LocaleUtil.getDefault(),
					TimeZone.getTimeZone("UTC")) + "\"";
		}
		else if (value instanceof Enum) {
			Enum<?> enm = (Enum<?>)value;

			return enm.name();
		}
		else if (value instanceof Map) {
			Map<?, ?> map = (Map<?, ?>)value;

			List<String> entries = new ArrayList<>();

			for (Map.Entry<?, ?> entry : map.entrySet()) {
				String graphQLValue = getGraphQLValue(entry.getValue());

				if (graphQLValue != null) {
					entries.add(entry.getKey() + ": " + graphQLValue);
				}
			}

			return "{" + String.join(", ", entries) + "}";
		}
		else if (value instanceof Object[]) {
			Object[] array = (Object[])value;

			List<String> entries = new ArrayList<>();

			for (Object entry : array) {
				String graphQLValue = getGraphQLValue(entry);

				if (graphQLValue != null) {
					entries.add(graphQLValue);
				}
			}

			return "[" + String.join(", ", entries) + "]";
		}
		else if (value instanceof String) {
			return "\"" + value + "\"";
		}
		else {
			List<String> entries = new ArrayList<>();

			Class<?> clazz = value.getClass();
			java.lang.reflect.Field[] declaredFields = getDeclaredFields(clazz);

			if (declaredFields.length == 0) {
				declaredFields = getDeclaredFields(clazz.getSuperclass());
			}

			for (java.lang.reflect.Field field : declaredFields) {
				String graphQLValue = getGraphQLValue(field.get(value));

				if (graphQLValue != null) {
					entries.add(field.getName() + ": " + graphQLValue);
				}
			}

			return "{" + String.join(", ", entries) + "}";
		}
	}

	protected void assertContains(
		LanguageOverride languageOverride,
		List<LanguageOverride> languageOverrides) {

		boolean contains = false;

		for (LanguageOverride item : languageOverrides) {
			if (equals(languageOverride, item)) {
				contains = true;

				break;
			}
		}

		Assert.assertTrue(
			languageOverrides + " does not contain " + languageOverride,
			contains);
	}

	protected void assertHttpResponseStatusCode(
		int expectedHttpResponseStatusCode,
		HttpInvoker.HttpResponse actualHttpResponse) {

		Assert.assertEquals(
			expectedHttpResponseStatusCode, actualHttpResponse.getStatusCode());
	}

	protected void assertEquals(
		LanguageOverride languageOverride1,
		LanguageOverride languageOverride2) {

		Assert.assertTrue(
			languageOverride1 + " does not equal " + languageOverride2,
			equals(languageOverride1, languageOverride2));
	}

	protected void assertEquals(
		List<LanguageOverride> languageOverrides1,
		List<LanguageOverride> languageOverrides2) {

		Assert.assertEquals(
			languageOverrides1.size(), languageOverrides2.size());

		for (int i = 0; i < languageOverrides1.size(); i++) {
			LanguageOverride languageOverride1 = languageOverrides1.get(i);
			LanguageOverride languageOverride2 = languageOverrides2.get(i);

			assertEquals(languageOverride1, languageOverride2);
		}
	}

	protected void assertEqualsIgnoringOrder(
		List<LanguageOverride> languageOverrides1,
		List<LanguageOverride> languageOverrides2) {

		Assert.assertEquals(
			languageOverrides1.size(), languageOverrides2.size());

		for (LanguageOverride languageOverride1 : languageOverrides1) {
			boolean contains = false;

			for (LanguageOverride languageOverride2 : languageOverrides2) {
				if (equals(languageOverride1, languageOverride2)) {
					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				languageOverrides2 + " does not contain " + languageOverride1,
				contains);
		}
	}

	protected void assertValid(LanguageOverride languageOverride)
		throws Exception {

		boolean valid = true;

		if (languageOverride.getDateCreated() == null) {
			valid = false;
		}

		if (languageOverride.getDateModified() == null) {
			valid = false;
		}

		if (languageOverride.getId() == null) {
			valid = false;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("creator", additionalAssertFieldName)) {
				if (languageOverride.getCreator() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (languageOverride.getExternalReferenceCode() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("key", additionalAssertFieldName)) {
				if (languageOverride.getKey() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("languageId", additionalAssertFieldName)) {
				if (languageOverride.getLanguageId() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("value", additionalAssertFieldName)) {
				if (languageOverride.getValue() == null) {
					valid = false;
				}

				continue;
			}

			throw new IllegalArgumentException(
				"Invalid additional assert field name " +
					additionalAssertFieldName);
		}

		Assert.assertTrue(valid);
	}

	protected void assertValid(Page<LanguageOverride> page) {
		assertValid(page, Collections.emptyMap());
	}

	protected void assertValid(
		Page<LanguageOverride> page,
		Map<String, Map<String, String>> expectedActions) {

		boolean valid = false;

		java.util.Collection<LanguageOverride> languageOverrides =
			page.getItems();

		int size = languageOverrides.size();

		if ((page.getLastPage() > 0) && (page.getPage() > 0) &&
			(page.getPageSize() > 0) && (page.getTotalCount() > 0) &&
			(size > 0)) {

			valid = true;
		}

		Assert.assertTrue(valid);

		assertValid(page.getActions(), expectedActions);
	}

	protected void assertValid(
		Map<String, Map<String, String>> actions1,
		Map<String, Map<String, String>> actions2) {

		for (String key : actions2.keySet()) {
			Map action = actions1.get(key);

			Assert.assertNotNull(key + " does not contain an action", action);

			Map<String, String> expectedAction = actions2.get(key);

			Assert.assertEquals(
				expectedAction.get("method"), action.get("method"));
			Assert.assertEquals(expectedAction.get("href"), action.get("href"));
		}
	}

	protected String[] getAdditionalAssertFieldNames() {
		return new String[0];
	}

	protected List<GraphQLField> getGraphQLFields() throws Exception {
		List<GraphQLField> graphQLFields = new ArrayList<>();

		graphQLFields.add(new GraphQLField("externalReferenceCode"));

		graphQLFields.add(new GraphQLField("id"));

		for (java.lang.reflect.Field field :
				getDeclaredFields(
					com.liferay.headless.admin.language.override.dto.v1_0.
						LanguageOverride.class)) {

			if (!ArrayUtil.contains(
					getAdditionalAssertFieldNames(), field.getName())) {

				continue;
			}

			graphQLFields.addAll(getGraphQLFields(field));
		}

		return graphQLFields;
	}

	protected List<GraphQLField> getGraphQLFields(
			java.lang.reflect.Field... fields)
		throws Exception {

		List<GraphQLField> graphQLFields = new ArrayList<>();

		for (java.lang.reflect.Field field : fields) {
			com.liferay.portal.vulcan.graphql.annotation.GraphQLField
				vulcanGraphQLField = field.getAnnotation(
					com.liferay.portal.vulcan.graphql.annotation.GraphQLField.
						class);

			if (vulcanGraphQLField != null) {
				Class<?> clazz = field.getType();

				if (clazz.isArray()) {
					clazz = clazz.getComponentType();
				}

				List<GraphQLField> childrenGraphQLFields = getGraphQLFields(
					getDeclaredFields(clazz));

				graphQLFields.add(
					new GraphQLField(field.getName(), childrenGraphQLFields));
			}
		}

		return graphQLFields;
	}

	protected String[] getIgnoredEntityFieldNames() {
		return new String[0];
	}

	protected boolean equals(
		LanguageOverride languageOverride1,
		LanguageOverride languageOverride2) {

		if (languageOverride1 == languageOverride2) {
			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("creator", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						languageOverride1.getCreator(),
						languageOverride2.getCreator())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("dateCreated", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						languageOverride1.getDateCreated(),
						languageOverride2.getDateCreated())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("dateModified", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						languageOverride1.getDateModified(),
						languageOverride2.getDateModified())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						languageOverride1.getExternalReferenceCode(),
						languageOverride2.getExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("id", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						languageOverride1.getId(), languageOverride2.getId())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("key", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						languageOverride1.getKey(),
						languageOverride2.getKey())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("languageId", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						languageOverride1.getLanguageId(),
						languageOverride2.getLanguageId())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("value", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						languageOverride1.getValue(),
						languageOverride2.getValue())) {

					return false;
				}

				continue;
			}

			throw new IllegalArgumentException(
				"Invalid additional assert field name " +
					additionalAssertFieldName);
		}

		return true;
	}

	protected boolean equals(
		Map<String, Object> map1, Map<String, Object> map2) {

		if (Objects.equals(map1.keySet(), map2.keySet())) {
			for (Map.Entry<String, Object> entry : map1.entrySet()) {
				if (entry.getValue() instanceof Map) {
					if (!equals(
							(Map)entry.getValue(),
							(Map)map2.get(entry.getKey()))) {

						return false;
					}
				}
				else if (!Objects.deepEquals(
							entry.getValue(), map2.get(entry.getKey()))) {

					return false;
				}
			}

			return true;
		}

		return false;
	}

	protected java.lang.reflect.Field[] getDeclaredFields(Class clazz)
		throws Exception {

		if (clazz.getClassLoader() == null) {
			return new java.lang.reflect.Field[0];
		}

		return TransformUtil.transform(
			ReflectionUtil.getDeclaredFields(clazz),
			field -> {
				if (field.isSynthetic()) {
					return null;
				}

				return field;
			},
			java.lang.reflect.Field.class);
	}

	protected java.util.Collection<EntityField> getEntityFields()
		throws Exception {

		if (!(_languageOverrideResource instanceof EntityModelResource)) {
			throw new UnsupportedOperationException(
				"Resource is not an instance of EntityModelResource");
		}

		EntityModelResource entityModelResource =
			(EntityModelResource)_languageOverrideResource;

		EntityModel entityModel = entityModelResource.getEntityModel(
			new MultivaluedHashMap());

		if (entityModel == null) {
			return Collections.emptyList();
		}

		Map<String, EntityField> entityFieldsMap =
			entityModel.getEntityFieldsMap();

		return entityFieldsMap.values();
	}

	protected List<EntityField> getEntityFields(EntityField.Type type)
		throws Exception {

		return TransformUtil.transform(
			getEntityFields(),
			entityField -> {
				if (!Objects.equals(entityField.getType(), type) ||
					ArrayUtil.contains(
						getIgnoredEntityFieldNames(), entityField.getName())) {

					return null;
				}

				return entityField;
			});
	}

	protected String getFilterString(
		EntityField entityField, String operator,
		LanguageOverride languageOverride) {

		StringBundler sb = new StringBundler();

		String entityFieldName = entityField.getName();

		sb.append(entityFieldName);

		sb.append(" ");
		sb.append(operator);
		sb.append(" ");

		if (entityFieldName.equals("creator")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("dateCreated")) {
			if (operator.equals("between")) {
				Date date = languageOverride.getDateCreated();

				sb = new StringBundler();

				sb.append("(");
				sb.append(entityFieldName);
				sb.append(" gt ");
				sb.append(_format.format(date.getTime() - (2 * Time.SECOND)));
				sb.append(" and ");
				sb.append(entityFieldName);
				sb.append(" lt ");
				sb.append(_format.format(date.getTime() + (2 * Time.SECOND)));
				sb.append(")");
			}
			else {
				sb.append(entityFieldName);

				sb.append(" ");
				sb.append(operator);
				sb.append(" ");

				sb.append(_format.format(languageOverride.getDateCreated()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("dateModified")) {
			if (operator.equals("between")) {
				Date date = languageOverride.getDateModified();

				sb = new StringBundler();

				sb.append("(");
				sb.append(entityFieldName);
				sb.append(" gt ");
				sb.append(_format.format(date.getTime() - (2 * Time.SECOND)));
				sb.append(" and ");
				sb.append(entityFieldName);
				sb.append(" lt ");
				sb.append(_format.format(date.getTime() + (2 * Time.SECOND)));
				sb.append(")");
			}
			else {
				sb.append(entityFieldName);

				sb.append(" ");
				sb.append(operator);
				sb.append(" ");

				sb.append(_format.format(languageOverride.getDateModified()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("externalReferenceCode")) {
			Object object = languageOverride.getExternalReferenceCode();

			String value = String.valueOf(object);

			if (operator.equals("contains")) {
				sb = new StringBundler();

				sb.append("contains(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 2)) {
					sb.append(value.substring(1, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else if (operator.equals("startswith")) {
				sb = new StringBundler();

				sb.append("startswith(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 1)) {
					sb.append(value.substring(0, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else {
				sb.append("'");
				sb.append(value);
				sb.append("'");
			}

			return sb.toString();
		}

		if (entityFieldName.equals("id")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("key")) {
			Object object = languageOverride.getKey();

			String value = String.valueOf(object);

			if (operator.equals("contains")) {
				sb = new StringBundler();

				sb.append("contains(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 2)) {
					sb.append(value.substring(1, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else if (operator.equals("startswith")) {
				sb = new StringBundler();

				sb.append("startswith(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 1)) {
					sb.append(value.substring(0, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else {
				sb.append("'");
				sb.append(value);
				sb.append("'");
			}

			return sb.toString();
		}

		if (entityFieldName.equals("languageId")) {
			Object object = languageOverride.getLanguageId();

			String value = String.valueOf(object);

			if (operator.equals("contains")) {
				sb = new StringBundler();

				sb.append("contains(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 2)) {
					sb.append(value.substring(1, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else if (operator.equals("startswith")) {
				sb = new StringBundler();

				sb.append("startswith(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 1)) {
					sb.append(value.substring(0, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else {
				sb.append("'");
				sb.append(value);
				sb.append("'");
			}

			return sb.toString();
		}

		if (entityFieldName.equals("value")) {
			Object object = languageOverride.getValue();

			String value = String.valueOf(object);

			if (operator.equals("contains")) {
				sb = new StringBundler();

				sb.append("contains(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 2)) {
					sb.append(value.substring(1, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else if (operator.equals("startswith")) {
				sb = new StringBundler();

				sb.append("startswith(");
				sb.append(entityFieldName);
				sb.append(",'");

				if ((object != null) && (value.length() > 1)) {
					sb.append(value.substring(0, value.length() - 1));
				}
				else {
					sb.append(value);
				}

				sb.append("')");
			}
			else {
				sb.append("'");
				sb.append(value);
				sb.append("'");
			}

			return sb.toString();
		}

		throw new IllegalArgumentException(
			"Invalid entity field " + entityFieldName);
	}

	protected String invoke(String query) throws Exception {
		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		httpInvoker.body(
			JSONUtil.put(
				"query", query
			).toString(),
			"application/json");
		httpInvoker.httpMethod(HttpInvoker.HttpMethod.POST);
		httpInvoker.path(
			"http://localhost:" + PortalUtil.getPortalServerPort(false) +
				"/o/graphql");
		httpInvoker.userNameAndPassword(
			"test@liferay.com:" + PropsValues.DEFAULT_ADMIN_PASSWORD);

		HttpInvoker.HttpResponse httpResponse = httpInvoker.invoke();

		return httpResponse.getContent();
	}

	protected JSONObject invokeGraphQLMutation(GraphQLField graphQLField)
		throws Exception {

		GraphQLField mutationGraphQLField = new GraphQLField(
			"mutation", graphQLField);

		return JSONFactoryUtil.createJSONObject(
			invoke(mutationGraphQLField.toString()));
	}

	protected JSONObject invokeGraphQLQuery(GraphQLField graphQLField)
		throws Exception {

		GraphQLField queryGraphQLField = new GraphQLField(
			"query", graphQLField);

		return JSONFactoryUtil.createJSONObject(
			invoke(queryGraphQLField.toString()));
	}

	protected LanguageOverride randomLanguageOverride() throws Exception {
		return new LanguageOverride() {
			{
				dateCreated = RandomTestUtil.nextDate();
				dateModified = RandomTestUtil.nextDate();
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				id = RandomTestUtil.randomLong();
				key = StringUtil.toLowerCase(RandomTestUtil.randomString());
				languageId = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				value = StringUtil.toLowerCase(RandomTestUtil.randomString());
			}
		};
	}

	protected LanguageOverride randomIrrelevantLanguageOverride()
		throws Exception {

		LanguageOverride randomIrrelevantLanguageOverride =
			randomLanguageOverride();

		return randomIrrelevantLanguageOverride;
	}

	protected LanguageOverride randomPatchLanguageOverride() throws Exception {
		return randomLanguageOverride();
	}

	protected final JSONObject waitForFinish(
			String expectedExecuteStatus, JSONObject jsonObject)
		throws Exception {

		while (true) {
			ImportTask importTask = importTaskResource.getImportTask(
				jsonObject.getLong("id"));

			ImportTask.ExecuteStatus executeStatus =
				importTask.getExecuteStatus();

			if (StringUtil.equals(executeStatus.getValue(), "COMPLETED") ||
				StringUtil.equals(executeStatus.getValue(), "FAILED")) {

				Assert.assertEquals(
					expectedExecuteStatus, executeStatus.getValue());

				return jsonObject;
			}
		}
	}

	protected LanguageOverrideResource languageOverrideResource;
	protected ImportTaskResource importTaskResource;
	protected com.liferay.portal.kernel.model.Group irrelevantGroup;
	protected com.liferay.portal.kernel.model.Company testCompany;
	protected com.liferay.portal.kernel.model.Group testGroup;

	protected static class BeanTestUtil {

		public static void copyProperties(Object source, Object target)
			throws Exception {

			Class<?> sourceClass = source.getClass();

			Class<?> targetClass = target.getClass();

			for (java.lang.reflect.Field field :
					_getAllDeclaredFields(sourceClass)) {

				if (field.isSynthetic()) {
					continue;
				}

				Method getMethod = _getMethod(
					sourceClass, field.getName(), "get");

				try {
					Method setMethod = _getMethod(
						targetClass, field.getName(), "set",
						getMethod.getReturnType());

					setMethod.invoke(target, getMethod.invoke(source));
				}
				catch (Exception e) {
					continue;
				}
			}
		}

		public static boolean hasProperty(Object bean, String name) {
			Method setMethod = _getMethod(
				bean.getClass(), "set" + StringUtil.upperCaseFirstLetter(name));

			if (setMethod != null) {
				return true;
			}

			return false;
		}

		public static void setProperty(Object bean, String name, Object value)
			throws Exception {

			Class<?> clazz = bean.getClass();

			Method setMethod = _getMethod(
				clazz, "set" + StringUtil.upperCaseFirstLetter(name));

			if (setMethod == null) {
				throw new NoSuchMethodException();
			}

			Class<?>[] parameterTypes = setMethod.getParameterTypes();

			setMethod.invoke(bean, _translateValue(parameterTypes[0], value));
		}

		private static List<java.lang.reflect.Field> _getAllDeclaredFields(
			Class<?> clazz) {

			List<java.lang.reflect.Field> fields = new ArrayList<>();

			while ((clazz != null) && (clazz != Object.class)) {
				for (java.lang.reflect.Field field :
						clazz.getDeclaredFields()) {

					fields.add(field);
				}

				clazz = clazz.getSuperclass();
			}

			return fields;
		}

		private static Method _getMethod(Class<?> clazz, String name) {
			for (Method method : clazz.getMethods()) {
				if (name.equals(method.getName()) &&
					(method.getParameterCount() == 1) &&
					_parameterTypes.contains(method.getParameterTypes()[0])) {

					return method;
				}
			}

			return null;
		}

		private static Method _getMethod(
				Class<?> clazz, String fieldName, String prefix,
				Class<?>... parameterTypes)
			throws Exception {

			return clazz.getMethod(
				prefix + StringUtil.upperCaseFirstLetter(fieldName),
				parameterTypes);
		}

		private static Object _translateValue(
			Class<?> parameterType, Object value) {

			if ((value instanceof Integer) &&
				parameterType.equals(Long.class)) {

				Integer intValue = (Integer)value;

				return intValue.longValue();
			}

			return value;
		}

		private static final Set<Class<?>> _parameterTypes = new HashSet<>(
			Arrays.asList(
				Boolean.class, Date.class, Double.class, Integer.class,
				Long.class, Map.class, String.class));

	}

	protected class GraphQLField {

		public GraphQLField(String key, GraphQLField... graphQLFields) {
			this(key, new HashMap<>(), graphQLFields);
		}

		public GraphQLField(String key, List<GraphQLField> graphQLFields) {
			this(key, new HashMap<>(), graphQLFields);
		}

		public GraphQLField(
			String key, Map<String, Object> parameterMap,
			GraphQLField... graphQLFields) {

			_key = key;
			_parameterMap = parameterMap;
			_graphQLFields = Arrays.asList(graphQLFields);
		}

		public GraphQLField(
			String key, Map<String, Object> parameterMap,
			List<GraphQLField> graphQLFields) {

			_key = key;
			_parameterMap = parameterMap;
			_graphQLFields = graphQLFields;
		}

		@Override
		public String toString() {
			StringBuilder sb = new StringBuilder(_key);

			if (!_parameterMap.isEmpty()) {
				sb.append("(");

				for (Map.Entry<String, Object> entry :
						_parameterMap.entrySet()) {

					sb.append(entry.getKey());
					sb.append(": ");
					sb.append(entry.getValue());
					sb.append(", ");
				}

				sb.setLength(sb.length() - 2);

				sb.append(")");
			}

			if (!_graphQLFields.isEmpty()) {
				sb.append("{");

				for (GraphQLField graphQLField : _graphQLFields) {
					sb.append(graphQLField.toString());
					sb.append(", ");
				}

				sb.setLength(sb.length() - 2);

				sb.append("}");
			}

			return sb.toString();
		}

		private final List<GraphQLField> _graphQLFields;
		private final String _key;
		private final Map<String, Object> _parameterMap;

	}

	private static final com.liferay.portal.kernel.log.Log _log =
		LogFactoryUtil.getLog(BaseLanguageOverrideResourceTestCase.class);

	private static Format _format;

	private com.liferay.portal.kernel.model.User _testCompanyAdminUser;

	@Inject
	private com.liferay.headless.admin.language.override.resource.v1_0.
		LanguageOverrideResource _languageOverrideResource;

}
// LIFERAY-REST-BUILDER-HASH:-1943382558