/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.rest.builder.test.resource.v1_0.test;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.headless.batch.engine.client.dto.v1_0.ImportTask;
import com.liferay.headless.batch.engine.client.resource.v1_0.ImportTaskResource;
import com.liferay.oauth2.provider.scope.ScopeChecker;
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
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.JAXRSWhiteboardTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.odata.entity.EntityModel;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.tools.rest.builder.test.client.dto.v1_0.BatchTestEntity;
import com.liferay.portal.tools.rest.builder.test.client.http.HttpInvoker;
import com.liferay.portal.tools.rest.builder.test.client.pagination.Page;
import com.liferay.portal.tools.rest.builder.test.client.resource.v1_0.BatchTestEntityResource;
import com.liferay.portal.tools.rest.builder.test.client.serdes.v1_0.BatchTestEntitySerDes;
import com.liferay.portal.vulcan.accept.language.AcceptLanguage;
import com.liferay.portal.vulcan.crud.VulcanCRUDItemDelegateBuilder.VulcanCRUDItemDelegateSafeCloseable;
import com.liferay.portal.vulcan.crud.VulcanCRUDItemDelegateBuilderRegistry;
import com.liferay.portal.vulcan.resource.EntityModelResource;

import jakarta.annotation.Generated;

import jakarta.servlet.http.HttpServletRequest;

import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.PathSegment;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.core.UriInfo;

import java.lang.reflect.Method;

import java.net.URI;

import java.text.Format;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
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

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Alejandro Tardín
 * @generated
 */
@Generated("")
public abstract class BaseBatchTestEntityResourceTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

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

		_batchTestEntityResource.setContextCompany(testCompany);

		_testCompanyAdminUser = UserTestUtil.getAdminUser(
			testCompany.getCompanyId());

		batchTestEntityResource = BatchTestEntityResource.builder(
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

		BatchTestEntity batchTestEntity1 = randomBatchTestEntity();

		String json = objectMapper.writeValueAsString(batchTestEntity1);

		BatchTestEntity batchTestEntity2 = BatchTestEntitySerDes.toDTO(json);

		Assert.assertTrue(equals(batchTestEntity1, batchTestEntity2));
	}

	@Test
	public void testClientSerDesToJSON() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		BatchTestEntity batchTestEntity = randomBatchTestEntity();

		String json1 = objectMapper.writeValueAsString(batchTestEntity);
		String json2 = BatchTestEntitySerDes.toJSON(batchTestEntity);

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

		BatchTestEntity batchTestEntity = randomBatchTestEntity();

		batchTestEntity.setExternalReferenceCode(regex);
		batchTestEntity.setName(regex);
		batchTestEntity.setNestedField1(regex);
		batchTestEntity.setNestedField2(regex);

		String json = BatchTestEntitySerDes.toJSON(batchTestEntity);

		Assert.assertFalse(json.contains(regex));

		batchTestEntity = BatchTestEntitySerDes.toDTO(json);

		Assert.assertEquals(regex, batchTestEntity.getExternalReferenceCode());
		Assert.assertEquals(regex, batchTestEntity.getName());
		Assert.assertEquals(regex, batchTestEntity.getNestedField1());
		Assert.assertEquals(regex, batchTestEntity.getNestedField2());
	}

	@Test
	public void testDeleteBatchTestEntityByExternalReferenceCode()
		throws Exception {

		@SuppressWarnings("PMD.UnusedLocalVariable")
		BatchTestEntity batchTestEntity =
			testDeleteBatchTestEntityByExternalReferenceCode_addBatchTestEntity();

		assertHttpResponseStatusCode(
			204,
			batchTestEntityResource.
				deleteBatchTestEntityByExternalReferenceCodeHttpResponse(
					batchTestEntity.getExternalReferenceCode()));

		assertHttpResponseStatusCode(
			404,
			batchTestEntityResource.
				getBatchTestEntityByExternalReferenceCodeHttpResponse(
					batchTestEntity.getExternalReferenceCode()));
		assertHttpResponseStatusCode(
			404,
			batchTestEntityResource.
				getBatchTestEntityByExternalReferenceCodeHttpResponse("-"));
	}

	protected BatchTestEntity
			testDeleteBatchTestEntityByExternalReferenceCode_addBatchTestEntity()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLDeleteBatchTestEntityByExternalReferenceCode()
		throws Exception {

		// No namespace

		@SuppressWarnings("PMD.UnusedLocalVariable")
		BatchTestEntity batchTestEntity1 =
			testGraphQLDeleteBatchTestEntityByExternalReferenceCode_addBatchTestEntity();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"deleteBatchTestEntityByExternalReferenceCode",
						new HashMap<String, Object>() {
							{
								put(
									"externalReferenceCode",
									"\"" +
										batchTestEntity1.
											getExternalReferenceCode() + "\"");
							}
						})),
				"JSONObject/data",
				"Object/deleteBatchTestEntityByExternalReferenceCode"));

		JSONArray errorsJSONArray1 = JSONUtil.getValueAsJSONArray(
			invokeGraphQLQuery(
				new GraphQLField(
					"batchTestEntityByExternalReferenceCode",
					new HashMap<String, Object>() {
						{
							put(
								"externalReferenceCode",
								"\"" +
									batchTestEntity1.
										getExternalReferenceCode() + "\"");
						}
					},
					getGraphQLFields())),
			"JSONArray/errors");

		Assert.assertTrue(errorsJSONArray1.length() > 0);

		// Using the namespace portalTools_v1_0

		@SuppressWarnings("PMD.UnusedLocalVariable")
		BatchTestEntity batchTestEntity2 =
			testGraphQLDeleteBatchTestEntityByExternalReferenceCode_addBatchTestEntity();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"portalTools_v1_0",
						new GraphQLField(
							"deleteBatchTestEntityByExternalReferenceCode",
							new HashMap<String, Object>() {
								{
									put(
										"externalReferenceCode",
										"\"" +
											batchTestEntity2.
												getExternalReferenceCode() +
													"\"");
								}
							}))),
				"JSONObject/data", "JSONObject/portalTools_v1_0",
				"Object/deleteBatchTestEntityByExternalReferenceCode"));

		JSONArray errorsJSONArray2 = JSONUtil.getValueAsJSONArray(
			invokeGraphQLQuery(
				new GraphQLField(
					"portalTools_v1_0",
					new GraphQLField(
						"batchTestEntityByExternalReferenceCode",
						new HashMap<String, Object>() {
							{
								put(
									"externalReferenceCode",
									"\"" +
										batchTestEntity2.
											getExternalReferenceCode() + "\"");
							}
						},
						getGraphQLFields()))),
			"JSONArray/errors");

		Assert.assertTrue(errorsJSONArray2.length() > 0);
	}

	protected BatchTestEntity
			testGraphQLDeleteBatchTestEntityByExternalReferenceCode_addBatchTestEntity()
		throws Exception {

		return testGraphQLBatchTestEntity_addBatchTestEntity();
	}

	@Test
	public void testGetBatchTestEntitiesPage() throws Exception {
		Page<BatchTestEntity> page =
			batchTestEntityResource.getBatchTestEntitiesPage();

		long totalCount = page.getTotalCount();

		BatchTestEntity batchTestEntity1 =
			testGetBatchTestEntitiesPage_addBatchTestEntity(
				randomBatchTestEntity());

		BatchTestEntity batchTestEntity2 =
			testGetBatchTestEntitiesPage_addBatchTestEntity(
				randomBatchTestEntity());

		page = batchTestEntityResource.getBatchTestEntitiesPage();

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			batchTestEntity1, (List<BatchTestEntity>)page.getItems());
		assertContains(
			batchTestEntity2, (List<BatchTestEntity>)page.getItems());
		assertValid(page, testGetBatchTestEntitiesPage_getExpectedActions());
	}

	protected Map<String, Map<String, String>>
			testGetBatchTestEntitiesPage_getExpectedActions()
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	protected BatchTestEntity testGetBatchTestEntitiesPage_addBatchTestEntity(
			BatchTestEntity batchTestEntity)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLGetBatchTestEntitiesPage() throws Exception {
		GraphQLField graphQLField =
			testGraphQLGetBatchTestEntitiesPageBatchTestEntity_getGraphQLField();

		// No namespace

		JSONObject batchTestEntitiesJSONObject = JSONUtil.getValueAsJSONObject(
			invokeGraphQLQuery(graphQLField), "JSONObject/data",
			"JSONObject/batchTestEntities");

		long totalCount = batchTestEntitiesJSONObject.getLong("totalCount");

		BatchTestEntity batchTestEntity1 =
			testGraphQLBatchTestEntity_addBatchTestEntity(
				randomBatchTestEntity());

		BatchTestEntity batchTestEntity2 =
			testGraphQLBatchTestEntity_addBatchTestEntity(
				randomBatchTestEntity());

		batchTestEntitiesJSONObject = JSONUtil.getValueAsJSONObject(
			invokeGraphQLQuery(graphQLField), "JSONObject/data",
			"JSONObject/batchTestEntities");

		Assert.assertEquals(
			totalCount + 2, batchTestEntitiesJSONObject.getLong("totalCount"));

		assertContains(
			batchTestEntity1,
			Arrays.asList(
				BatchTestEntitySerDes.toDTOs(
					batchTestEntitiesJSONObject.getString("items"))));
		assertContains(
			batchTestEntity2,
			Arrays.asList(
				BatchTestEntitySerDes.toDTOs(
					batchTestEntitiesJSONObject.getString("items"))));

		// Using the namespace portalTools_v1_0

		batchTestEntitiesJSONObject = JSONUtil.getValueAsJSONObject(
			invokeGraphQLQuery(
				new GraphQLField("portalTools_v1_0", graphQLField)),
			"JSONObject/data", "JSONObject/portalTools_v1_0",
			"JSONObject/batchTestEntities");

		Assert.assertEquals(
			totalCount + 2, batchTestEntitiesJSONObject.getLong("totalCount"));

		assertContains(
			batchTestEntity1,
			Arrays.asList(
				BatchTestEntitySerDes.toDTOs(
					batchTestEntitiesJSONObject.getString("items"))));
		assertContains(
			batchTestEntity2,
			Arrays.asList(
				BatchTestEntitySerDes.toDTOs(
					batchTestEntitiesJSONObject.getString("items"))));
	}

	protected GraphQLField
			testGraphQLGetBatchTestEntitiesPageBatchTestEntity_getGraphQLField()
		throws Exception {

		return new GraphQLField(
			"batchTestEntities",
			new HashMap<String, Object>() {
				{
				}
			},
			new GraphQLField("items", getGraphQLFields()),
			new GraphQLField("page"), new GraphQLField("totalCount"));
	}

	@Test
	public void testGetBatchTestEntity() throws Exception {
		BatchTestEntity postBatchTestEntity =
			testGetBatchTestEntity_addBatchTestEntity();

		BatchTestEntity getBatchTestEntity =
			batchTestEntityResource.getBatchTestEntity(
				postBatchTestEntity.getId());

		assertEquals(postBatchTestEntity, getBatchTestEntity);
		assertValid(getBatchTestEntity);
	}

	@Test
	public void testVulcanCRUDItemDelegateGetItem() throws Exception {
		BatchTestEntity postBatchTestEntity =
			testGetBatchTestEntity_addBatchTestEntity();

		BatchTestEntity getBatchTestEntity =
			batchTestEntityResource.getBatchTestEntity(
				postBatchTestEntity.getId());

		try (VulcanCRUDItemDelegateSafeCloseable<?>
				vulcanCRUDItemDelegateSafeCloseable =
					_vulcanCRUDItemDelegateBuilderRegistry.builder(
						testCompany,
						"com.liferay.portal.tools.rest.builder.test.dto.v1_0.BatchTestEntity"
					).acceptLanguage(
						new AcceptLanguage() {

							@Override
							public List<Locale> getLocales() {
								return Arrays.asList(LocaleUtil.getDefault());
							}

							@Override
							public String getPreferredLanguageId() {
								return LocaleUtil.toLanguageId(
									LocaleUtil.getDefault());
							}

							@Override
							public Locale getPreferredLocale() {
								return LocaleUtil.getDefault();
							}

						}
					).groupLocalService(
						_groupLocalService
					).httpServletRequest(
						testVulcanCRUDItemDelegate_getHttpServletRequest()
					).httpServletResponse(
						new MockHttpServletResponse()
					).resourceActionLocalService(
						_resourceActionLocalService
					).resourcePermissionLocalService(
						_resourcePermissionLocalService
					).roleLocalService(
						_roleLocalService
					).scopeChecker(
						_scopeChecker
					).uriInfo(
						testVulcanCRUDItemDelegate_getUriInfo()
					).user(
						testVulcanCRUDItemDelegate_getUser()
					).buildWithSafeCloseable()) {

			Object item = vulcanCRUDItemDelegateSafeCloseable.getItem(
				postBatchTestEntity.getId());

			assertEquals(
				getBatchTestEntity,
				BatchTestEntitySerDes.toDTO(item.toString()));
		}
	}

	protected HttpServletRequest
		testVulcanCRUDItemDelegate_getHttpServletRequest() {

		return new MockHttpServletRequest() {

			@Override
			public StringBuffer getRequestURL() {
				return new StringBuffer(
					StringBundler.concat(
						"http://localhost:",
						String.valueOf(PortalUtil.getPortalServerPort(false)),
						"/o/v1.0/", RandomTestUtil.randomString(), "/",
						RandomTestUtil.randomString()));
			}

		};
	}

	protected UriInfo testVulcanCRUDItemDelegate_getUriInfo() {
		String applicationPath = RandomTestUtil.randomString() + "/";
		String resourcePath = RandomTestUtil.randomString();

		return new UriInfo() {

			@Override
			public String getPath() {
				return resourcePath;
			}

			@Override
			public String getPath(boolean decode) {
				return getPath();
			}

			@Override
			public List<PathSegment> getPathSegments() {
				return Collections.emptyList();
			}

			@Override
			public List<PathSegment> getPathSegments(boolean decode) {
				return getPathSegments();
			}

			@Override
			public URI getRequestUri() {
				return URI.create(
					StringBundler.concat(
						"http://localhost:",
						PortalUtil.getPortalServerPort(false), "/o/",
						applicationPath, resourcePath));
			}

			@Override
			public UriBuilder getRequestUriBuilder() {
				return UriBuilder.fromUri(getRequestUri());
			}

			@Override
			public URI getAbsolutePath() {
				return getRequestUri();
			}

			@Override
			public UriBuilder getAbsolutePathBuilder() {
				return getRequestUriBuilder();
			}

			@Override
			public URI getBaseUri() {
				return URI.create(
					StringBundler.concat(
						"http://localhost:",
						PortalUtil.getPortalServerPort(false), "/o/",
						applicationPath));
			}

			@Override
			public UriBuilder getBaseUriBuilder() {
				return UriBuilder.fromUri(getBaseUri());
			}

			@Override
			public MultivaluedMap<String, String> getPathParameters() {
				return new MultivaluedHashMap<>();
			}

			@Override
			public MultivaluedMap<String, String> getPathParameters(
				boolean decode) {

				return getPathParameters();
			}

			@Override
			public MultivaluedMap<String, String> getQueryParameters() {
				return new MultivaluedHashMap<>();
			}

			@Override
			public MultivaluedMap<String, String> getQueryParameters(
				boolean decode) {

				return getQueryParameters();
			}

			@Override
			public List<String> getMatchedURIs() {
				return Collections.emptyList();
			}

			@Override
			public List<String> getMatchedURIs(boolean decode) {
				return getMatchedURIs();
			}

			@Override
			public List<Object> getMatchedResources() {
				return Collections.emptyList();
			}

			@Override
			public URI resolve(URI requestUri) {
				return getBaseUri().resolve(requestUri);
			}

			@Override
			public URI relativize(URI uri) {
				return getBaseUri().relativize(uri);
			}

		};
	}

	protected com.liferay.portal.kernel.model.User
		testVulcanCRUDItemDelegate_getUser() {

		return _testCompanyAdminUser;
	}

	protected BatchTestEntity testGetBatchTestEntity_addBatchTestEntity()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLGetBatchTestEntity() throws Exception {
		BatchTestEntity batchTestEntity =
			testGraphQLGetBatchTestEntity_addBatchTestEntity();

		// No namespace

		Assert.assertTrue(
			equals(
				batchTestEntity,
				BatchTestEntitySerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"batchTestEntity",
								new HashMap<String, Object>() {
									{
										put(
											"batchTestEntityId",
											batchTestEntity.getId());
									}
								},
								getGraphQLFields())),
						"JSONObject/data", "Object/batchTestEntity"))));

		// Using the namespace portalTools_v1_0

		Assert.assertTrue(
			equals(
				batchTestEntity,
				BatchTestEntitySerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"portalTools_v1_0",
								new GraphQLField(
									"batchTestEntity",
									new HashMap<String, Object>() {
										{
											put(
												"batchTestEntityId",
												batchTestEntity.getId());
										}
									},
									getGraphQLFields()))),
						"JSONObject/data", "JSONObject/portalTools_v1_0",
						"Object/batchTestEntity"))));
	}

	@Test
	public void testGraphQLGetBatchTestEntityNotFound() throws Exception {
		Long irrelevantBatchTestEntityId = RandomTestUtil.randomLong();

		// No namespace

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"batchTestEntity",
						new HashMap<String, Object>() {
							{
								put(
									"batchTestEntityId",
									irrelevantBatchTestEntityId);
							}
						},
						getGraphQLFields())),
				"JSONArray/errors", "Object/0", "JSONObject/extensions",
				"Object/code"));

		// Using the namespace portalTools_v1_0

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"portalTools_v1_0",
						new GraphQLField(
							"batchTestEntity",
							new HashMap<String, Object>() {
								{
									put(
										"batchTestEntityId",
										irrelevantBatchTestEntityId);
								}
							},
							getGraphQLFields()))),
				"JSONArray/errors", "Object/0", "JSONObject/extensions",
				"Object/code"));
	}

	protected BatchTestEntity testGraphQLGetBatchTestEntity_addBatchTestEntity()
		throws Exception {

		return testGraphQLBatchTestEntity_addBatchTestEntity();
	}

	@Test
	public void testGetBatchTestEntityByExternalReferenceCode()
		throws Exception {

		BatchTestEntity postBatchTestEntity =
			testGetBatchTestEntityByExternalReferenceCode_addBatchTestEntity();

		BatchTestEntity getBatchTestEntity =
			batchTestEntityResource.getBatchTestEntityByExternalReferenceCode(
				postBatchTestEntity.getExternalReferenceCode());

		assertEquals(postBatchTestEntity, getBatchTestEntity);
		assertValid(getBatchTestEntity);
	}

	protected BatchTestEntity
			testGetBatchTestEntityByExternalReferenceCode_addBatchTestEntity()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLGetBatchTestEntityByExternalReferenceCode()
		throws Exception {

		BatchTestEntity batchTestEntity =
			testGraphQLGetBatchTestEntityByExternalReferenceCode_addBatchTestEntity();

		// No namespace

		Assert.assertTrue(
			equals(
				batchTestEntity,
				BatchTestEntitySerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"batchTestEntityByExternalReferenceCode",
								new HashMap<String, Object>() {
									{
										put(
											"externalReferenceCode",
											"\"" +
												batchTestEntity.
													getExternalReferenceCode() +
														"\"");
									}
								},
								getGraphQLFields())),
						"JSONObject/data",
						"Object/batchTestEntityByExternalReferenceCode"))));

		// Using the namespace portalTools_v1_0

		Assert.assertTrue(
			equals(
				batchTestEntity,
				BatchTestEntitySerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"portalTools_v1_0",
								new GraphQLField(
									"batchTestEntityByExternalReferenceCode",
									new HashMap<String, Object>() {
										{
											put(
												"externalReferenceCode",
												"\"" +
													batchTestEntity.
														getExternalReferenceCode() +
															"\"");
										}
									},
									getGraphQLFields()))),
						"JSONObject/data", "JSONObject/portalTools_v1_0",
						"Object/batchTestEntityByExternalReferenceCode"))));
	}

	@Test
	public void testGraphQLGetBatchTestEntityByExternalReferenceCodeNotFound()
		throws Exception {

		String irrelevantExternalReferenceCode =
			"\"" + RandomTestUtil.randomString() + "\"";

		// No namespace

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"batchTestEntityByExternalReferenceCode",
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

		// Using the namespace portalTools_v1_0

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"portalTools_v1_0",
						new GraphQLField(
							"batchTestEntityByExternalReferenceCode",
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

	protected BatchTestEntity
			testGraphQLGetBatchTestEntityByExternalReferenceCode_addBatchTestEntity()
		throws Exception {

		return testGraphQLBatchTestEntity_addBatchTestEntity();
	}

	@Test
	public void testPostBatchTestEntity() throws Exception {
		BatchTestEntity randomBatchTestEntity = randomBatchTestEntity();

		BatchTestEntity postBatchTestEntity =
			testPostBatchTestEntity_addBatchTestEntity(randomBatchTestEntity);

		assertEquals(randomBatchTestEntity, postBatchTestEntity);
		assertValid(postBatchTestEntity);
	}

	protected BatchTestEntity testPostBatchTestEntity_addBatchTestEntity(
			BatchTestEntity batchTestEntity)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLPostBatchTestEntity() throws Exception {
		BatchTestEntity randomBatchTestEntity = randomBatchTestEntity();

		BatchTestEntity batchTestEntity =
			testGraphQLBatchTestEntity_addBatchTestEntity(
				randomBatchTestEntity);

		Assert.assertTrue(equals(randomBatchTestEntity, batchTestEntity));
	}

	@Test
	public void testPutBatchTestEntityByExternalReferenceCode()
		throws Exception {

		BatchTestEntity postBatchTestEntity =
			testPutBatchTestEntityByExternalReferenceCode_addBatchTestEntity();

		BatchTestEntity randomBatchTestEntity = randomBatchTestEntity();

		BatchTestEntity putBatchTestEntity =
			batchTestEntityResource.putBatchTestEntityByExternalReferenceCode(
				postBatchTestEntity.getExternalReferenceCode(),
				randomBatchTestEntity);

		assertEquals(randomBatchTestEntity, putBatchTestEntity);
		assertValid(putBatchTestEntity);

		BatchTestEntity getBatchTestEntity =
			batchTestEntityResource.getBatchTestEntityByExternalReferenceCode(
				putBatchTestEntity.getExternalReferenceCode());

		assertEquals(randomBatchTestEntity, getBatchTestEntity);
		assertValid(getBatchTestEntity);

		BatchTestEntity newBatchTestEntity =
			testPutBatchTestEntityByExternalReferenceCode_createBatchTestEntity();

		putBatchTestEntity =
			batchTestEntityResource.putBatchTestEntityByExternalReferenceCode(
				newBatchTestEntity.getExternalReferenceCode(),
				newBatchTestEntity);

		assertEquals(newBatchTestEntity, putBatchTestEntity);
		assertValid(putBatchTestEntity);

		getBatchTestEntity =
			batchTestEntityResource.getBatchTestEntityByExternalReferenceCode(
				putBatchTestEntity.getExternalReferenceCode());

		assertEquals(newBatchTestEntity, getBatchTestEntity);

		Assert.assertEquals(
			newBatchTestEntity.getExternalReferenceCode(),
			putBatchTestEntity.getExternalReferenceCode());
	}

	protected BatchTestEntity
			testPutBatchTestEntityByExternalReferenceCode_addBatchTestEntity()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected BatchTestEntity
			testPutBatchTestEntityByExternalReferenceCode_createBatchTestEntity()
		throws Exception {

		return randomBatchTestEntity();
	}

	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		BatchTestEntity batchTestEntity1 =
			testBatchEngineDeleteImportTask_addBatchTestEntity();

		testBatchEngineDeleteImportTask_deleteBatchTestEntity(
			200, batchTestEntity1.getExternalReferenceCode());

		assertHttpResponseStatusCode(
			404,
			batchTestEntityResource.getBatchTestEntityHttpResponse(
				batchTestEntity1.getId()));
	}

	protected BatchTestEntity
			testBatchEngineDeleteImportTask_addBatchTestEntity()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected void testBatchEngineDeleteImportTask_deleteBatchTestEntity(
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
					"/o/headless-batch-engine/v1.0/import-task/com.liferay.portal.tools.rest.builder.test.dto.v1_0.BatchTestEntity");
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

	protected BatchTestEntity testGraphQLBatchTestEntity_addBatchTestEntity()
		throws Exception {

		return testGraphQLBatchTestEntity_addBatchTestEntity(
			randomBatchTestEntity());
	}

	protected BatchTestEntity testGraphQLBatchTestEntity_addBatchTestEntity(
			BatchTestEntity batchTestEntity)
		throws Exception {

		JSONDeserializer<BatchTestEntity> jsonDeserializer =
			JSONFactoryUtil.createJSONDeserializer();

		StringBuilder sb = new StringBuilder("{");

		for (java.lang.reflect.Field field :
				getDeclaredFields(BatchTestEntity.class)) {

			if (getGraphQLValue(field.get(batchTestEntity)) != null) {
				if (sb.length() > 1) {
					sb.append(", ");
				}

				sb.append(field.getName());
				sb.append(": ");
				sb.append(getGraphQLValue(field.get(batchTestEntity)));
			}
		}

		sb.append("}");

		List<GraphQLField> graphQLFields = getGraphQLFields();

		return jsonDeserializer.deserialize(
			JSONUtil.getValueAsString(
				invokeGraphQLMutation(
					new GraphQLField(
						"createBatchTestEntity",
						new HashMap<String, Object>() {
							{
								put("batchTestEntity", sb.toString());
							}
						},
						graphQLFields)),
				"JSONObject/data", "JSONObject/createBatchTestEntity"),
			BatchTestEntity.class);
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
		BatchTestEntity batchTestEntity,
		List<BatchTestEntity> batchTestEntities) {

		boolean contains = false;

		for (BatchTestEntity item : batchTestEntities) {
			if (equals(batchTestEntity, item)) {
				contains = true;

				break;
			}
		}

		Assert.assertTrue(
			batchTestEntities + " does not contain " + batchTestEntity,
			contains);
	}

	protected void assertHttpResponseStatusCode(
		int expectedHttpResponseStatusCode,
		HttpInvoker.HttpResponse actualHttpResponse) {

		Assert.assertEquals(
			expectedHttpResponseStatusCode, actualHttpResponse.getStatusCode());
	}

	protected void assertEquals(
		BatchTestEntity batchTestEntity1, BatchTestEntity batchTestEntity2) {

		Assert.assertTrue(
			batchTestEntity1 + " does not equal " + batchTestEntity2,
			equals(batchTestEntity1, batchTestEntity2));
	}

	protected void assertEquals(
		List<BatchTestEntity> batchTestEntities1,
		List<BatchTestEntity> batchTestEntities2) {

		Assert.assertEquals(
			batchTestEntities1.size(), batchTestEntities2.size());

		for (int i = 0; i < batchTestEntities1.size(); i++) {
			BatchTestEntity batchTestEntity1 = batchTestEntities1.get(i);
			BatchTestEntity batchTestEntity2 = batchTestEntities2.get(i);

			assertEquals(batchTestEntity1, batchTestEntity2);
		}
	}

	protected void assertEqualsIgnoringOrder(
		List<BatchTestEntity> batchTestEntities1,
		List<BatchTestEntity> batchTestEntities2) {

		Assert.assertEquals(
			batchTestEntities1.size(), batchTestEntities2.size());

		for (BatchTestEntity batchTestEntity1 : batchTestEntities1) {
			boolean contains = false;

			for (BatchTestEntity batchTestEntity2 : batchTestEntities2) {
				if (equals(batchTestEntity1, batchTestEntity2)) {
					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				batchTestEntities2 + " does not contain " + batchTestEntity1,
				contains);
		}
	}

	protected void assertValid(BatchTestEntity batchTestEntity)
		throws Exception {

		boolean valid = true;

		if (batchTestEntity.getId() == null) {
			valid = false;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals(
					"acceptAllLanguages", additionalAssertFieldName)) {

				if (batchTestEntity.getAcceptAllLanguages() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("customFields", additionalAssertFieldName)) {
				if (batchTestEntity.getCustomFields() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"embeddedNestedField", additionalAssertFieldName)) {

				if (batchTestEntity.getEmbeddedNestedField() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (batchTestEntity.getExternalReferenceCode() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("name", additionalAssertFieldName)) {
				if (batchTestEntity.getName() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("nestedField1", additionalAssertFieldName)) {
				if (batchTestEntity.getNestedField1() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("nestedField2", additionalAssertFieldName)) {
				if (batchTestEntity.getNestedField2() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"relatedCompanyTestEntity", additionalAssertFieldName)) {

				if (batchTestEntity.getRelatedCompanyTestEntity() == null) {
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

	protected void assertValid(Page<BatchTestEntity> page) {
		assertValid(page, Collections.emptyMap());
	}

	protected void assertValid(
		Page<BatchTestEntity> page,
		Map<String, Map<String, String>> expectedActions) {

		boolean valid = false;

		java.util.Collection<BatchTestEntity> batchTestEntities =
			page.getItems();

		int size = batchTestEntities.size();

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
					com.liferay.portal.tools.rest.builder.test.dto.v1_0.
						BatchTestEntity.class)) {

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
		BatchTestEntity batchTestEntity1, BatchTestEntity batchTestEntity2) {

		if (batchTestEntity1 == batchTestEntity2) {
			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals(
					"acceptAllLanguages", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						batchTestEntity1.getAcceptAllLanguages(),
						batchTestEntity2.getAcceptAllLanguages())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("customFields", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						batchTestEntity1.getCustomFields(),
						batchTestEntity2.getCustomFields())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"embeddedNestedField", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						batchTestEntity1.getEmbeddedNestedField(),
						batchTestEntity2.getEmbeddedNestedField())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						batchTestEntity1.getExternalReferenceCode(),
						batchTestEntity2.getExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("id", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						batchTestEntity1.getId(), batchTestEntity2.getId())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("name", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						batchTestEntity1.getName(),
						batchTestEntity2.getName())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("nestedField1", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						batchTestEntity1.getNestedField1(),
						batchTestEntity2.getNestedField1())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("nestedField2", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						batchTestEntity1.getNestedField2(),
						batchTestEntity2.getNestedField2())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"relatedCompanyTestEntity", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						batchTestEntity1.getRelatedCompanyTestEntity(),
						batchTestEntity2.getRelatedCompanyTestEntity())) {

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

		if (!(_batchTestEntityResource instanceof EntityModelResource)) {
			throw new UnsupportedOperationException(
				"Resource is not an instance of EntityModelResource");
		}

		EntityModelResource entityModelResource =
			(EntityModelResource)_batchTestEntityResource;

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
		BatchTestEntity batchTestEntity) {

		StringBundler sb = new StringBundler();

		String entityFieldName = entityField.getName();

		sb.append(entityFieldName);

		sb.append(" ");
		sb.append(operator);
		sb.append(" ");

		if (entityFieldName.equals("acceptAllLanguages")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("customFields")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("embeddedNestedField")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("externalReferenceCode")) {
			Object object = batchTestEntity.getExternalReferenceCode();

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

		if (entityFieldName.equals("name")) {
			Object object = batchTestEntity.getName();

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

		if (entityFieldName.equals("nestedField1")) {
			Object object = batchTestEntity.getNestedField1();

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

		if (entityFieldName.equals("nestedField2")) {
			Object object = batchTestEntity.getNestedField2();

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

		if (entityFieldName.equals("relatedCompanyTestEntity")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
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

	protected BatchTestEntity randomBatchTestEntity() throws Exception {
		return new BatchTestEntity() {
			{
				acceptAllLanguages = RandomTestUtil.randomBoolean();
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				id = RandomTestUtil.randomLong();
				name = StringUtil.toLowerCase(RandomTestUtil.randomString());
				nestedField1 = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				nestedField2 = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
			}
		};
	}

	protected BatchTestEntity randomIrrelevantBatchTestEntity()
		throws Exception {

		BatchTestEntity randomIrrelevantBatchTestEntity =
			randomBatchTestEntity();

		return randomIrrelevantBatchTestEntity;
	}

	protected BatchTestEntity randomPatchBatchTestEntity() throws Exception {
		return randomBatchTestEntity();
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

	protected BatchTestEntityResource batchTestEntityResource;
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
		LogFactoryUtil.getLog(BaseBatchTestEntityResourceTestCase.class);

	private static Format _format;

	private com.liferay.portal.kernel.model.User _testCompanyAdminUser;

	@Inject
	private com.liferay.portal.tools.rest.builder.test.resource.v1_0.
		BatchTestEntityResource _batchTestEntityResource;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private ResourceActionLocalService _resourceActionLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private ScopeChecker _scopeChecker;

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private VulcanCRUDItemDelegateBuilderRegistry
		_vulcanCRUDItemDelegateBuilderRegistry;

}
// LIFERAY-REST-BUILDER-HASH:262429798