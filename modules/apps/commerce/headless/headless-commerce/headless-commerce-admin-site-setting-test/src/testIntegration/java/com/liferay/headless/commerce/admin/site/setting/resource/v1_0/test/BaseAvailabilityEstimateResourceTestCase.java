/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.site.setting.resource.v1_0.test;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.headless.batch.engine.client.dto.v1_0.ImportTask;
import com.liferay.headless.batch.engine.client.resource.v1_0.ImportTaskResource;
import com.liferay.headless.commerce.admin.site.setting.client.dto.v1_0.AvailabilityEstimate;
import com.liferay.headless.commerce.admin.site.setting.client.http.HttpInvoker;
import com.liferay.headless.commerce.admin.site.setting.client.pagination.Page;
import com.liferay.headless.commerce.admin.site.setting.client.pagination.Pagination;
import com.liferay.headless.commerce.admin.site.setting.client.permission.Permission;
import com.liferay.headless.commerce.admin.site.setting.client.resource.v1_0.AvailabilityEstimateResource;
import com.liferay.headless.commerce.admin.site.setting.client.serdes.v1_0.AvailabilityEstimateSerDes;
import com.liferay.oauth2.provider.scope.ScopeChecker;
import com.liferay.petra.function.UnsafeTriConsumer;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.RoleConstants;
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
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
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
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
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
 * @author Zoltán Takács
 * @generated
 */
@Generated("")
public abstract class BaseAvailabilityEstimateResourceTestCase {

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

		_availabilityEstimateResource.setContextCompany(testCompany);

		_testCompanyAdminUser = UserTestUtil.getAdminUser(
			testCompany.getCompanyId());

		availabilityEstimateResource = AvailabilityEstimateResource.builder(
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

		permissionsAvailabilityEstimateResource =
			AvailabilityEstimateResource.builder(
			).authentication(
				_testCompanyAdminUser.getEmailAddress(),
				PropsValues.DEFAULT_ADMIN_PASSWORD
			).endpoint(
				testCompany.getVirtualHostname(),
				PortalUtil.getPortalServerPort(false), "http"
			).locale(
				LocaleUtil.getDefault()
			).parameter(
				"nestedFields", "permissions"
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

		AvailabilityEstimate availabilityEstimate1 =
			randomAvailabilityEstimate();

		String json = objectMapper.writeValueAsString(availabilityEstimate1);

		AvailabilityEstimate availabilityEstimate2 =
			AvailabilityEstimateSerDes.toDTO(json);

		Assert.assertTrue(equals(availabilityEstimate1, availabilityEstimate2));
	}

	@Test
	public void testClientSerDesToJSON() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		AvailabilityEstimate availabilityEstimate =
			randomAvailabilityEstimate();

		String json1 = objectMapper.writeValueAsString(availabilityEstimate);
		String json2 = AvailabilityEstimateSerDes.toJSON(availabilityEstimate);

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

		AvailabilityEstimate availabilityEstimate =
			randomAvailabilityEstimate();

		availabilityEstimate.setExternalReferenceCode(regex);

		String json = AvailabilityEstimateSerDes.toJSON(availabilityEstimate);

		Assert.assertFalse(json.contains(regex));

		availabilityEstimate = AvailabilityEstimateSerDes.toDTO(json);

		Assert.assertEquals(
			regex, availabilityEstimate.getExternalReferenceCode());
	}

	@Test
	public void testDeleteAvailabilityEstimate() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		AvailabilityEstimate availabilityEstimate =
			testDeleteAvailabilityEstimate_addAvailabilityEstimate();

		assertHttpResponseStatusCode(
			204,
			availabilityEstimateResource.deleteAvailabilityEstimateHttpResponse(
				availabilityEstimate.getId()));

		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.getAvailabilityEstimateHttpResponse(
				availabilityEstimate.getId()));
		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.getAvailabilityEstimateHttpResponse(
				0L));
	}

	protected AvailabilityEstimate
			testDeleteAvailabilityEstimate_addAvailabilityEstimate()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLDeleteAvailabilityEstimate() throws Exception {

		// No namespace

		@SuppressWarnings("PMD.UnusedLocalVariable")
		AvailabilityEstimate availabilityEstimate1 =
			testGraphQLDeleteAvailabilityEstimate_addAvailabilityEstimate();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"deleteAvailabilityEstimate",
						new HashMap<String, Object>() {
							{
								put("id", availabilityEstimate1.getId());
							}
						})),
				"JSONObject/data", "Object/deleteAvailabilityEstimate"));

		JSONArray errorsJSONArray1 = JSONUtil.getValueAsJSONArray(
			invokeGraphQLQuery(
				new GraphQLField(
					"availabilityEstimate",
					new HashMap<String, Object>() {
						{
							put("id", availabilityEstimate1.getId());
						}
					},
					getGraphQLFields())),
			"JSONArray/errors");

		Assert.assertTrue(errorsJSONArray1.length() > 0);

		// Using the namespace headlessCommerceAdminSiteSetting_v1_0

		@SuppressWarnings("PMD.UnusedLocalVariable")
		AvailabilityEstimate availabilityEstimate2 =
			testGraphQLDeleteAvailabilityEstimate_addAvailabilityEstimate();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"headlessCommerceAdminSiteSetting_v1_0",
						new GraphQLField(
							"deleteAvailabilityEstimate",
							new HashMap<String, Object>() {
								{
									put("id", availabilityEstimate2.getId());
								}
							}))),
				"JSONObject/data",
				"JSONObject/headlessCommerceAdminSiteSetting_v1_0",
				"Object/deleteAvailabilityEstimate"));

		JSONArray errorsJSONArray2 = JSONUtil.getValueAsJSONArray(
			invokeGraphQLQuery(
				new GraphQLField(
					"headlessCommerceAdminSiteSetting_v1_0",
					new GraphQLField(
						"availabilityEstimate",
						new HashMap<String, Object>() {
							{
								put("id", availabilityEstimate2.getId());
							}
						},
						getGraphQLFields()))),
			"JSONArray/errors");

		Assert.assertTrue(errorsJSONArray2.length() > 0);
	}

	protected AvailabilityEstimate
			testGraphQLDeleteAvailabilityEstimate_addAvailabilityEstimate()
		throws Exception {

		return testGraphQLAvailabilityEstimate_addAvailabilityEstimate();
	}

	@Test
	public void testDeleteAvailabilityEstimateBatch() throws Exception {
		AvailabilityEstimate availabilityEstimate1 =
			testDeleteAvailabilityEstimateBatch_addAvailabilityEstimate();

		testDeleteAvailabilityEstimateBatch_deleteAvailabilityEstimate(
			202, availabilityEstimate1.getExternalReferenceCode(), null);

		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.getAvailabilityEstimateHttpResponse(
				availabilityEstimate1.getId()));

		availabilityEstimate1 =
			testDeleteAvailabilityEstimateBatch_addAvailabilityEstimate();

		testDeleteAvailabilityEstimateBatch_deleteAvailabilityEstimate(
			202, null, availabilityEstimate1.getId());

		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.getAvailabilityEstimateHttpResponse(
				availabilityEstimate1.getId()));

		availabilityEstimate1 =
			testDeleteAvailabilityEstimateBatch_addAvailabilityEstimate();
		AvailabilityEstimate availabilityEstimate2 =
			testDeleteAvailabilityEstimateBatch_addAvailabilityEstimate();

		testDeleteAvailabilityEstimateBatch_deleteAvailabilityEstimate(
			202, availabilityEstimate2.getExternalReferenceCode(),
			availabilityEstimate1.getId());

		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.getAvailabilityEstimateHttpResponse(
				availabilityEstimate1.getId()));
		assertHttpResponseStatusCode(
			200,
			availabilityEstimateResource.getAvailabilityEstimateHttpResponse(
				availabilityEstimate2.getId()));

		testDeleteAvailabilityEstimateBatch_deleteAvailabilityEstimate(
			202, availabilityEstimate2.getExternalReferenceCode(),
			availabilityEstimate1.getId());

		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.getAvailabilityEstimateHttpResponse(
				availabilityEstimate2.getId()));
	}

	protected AvailabilityEstimate
			testDeleteAvailabilityEstimateBatch_addAvailabilityEstimate()
		throws Exception {

		return testDeleteAvailabilityEstimate_addAvailabilityEstimate();
	}

	protected void
			testDeleteAvailabilityEstimateBatch_deleteAvailabilityEstimate(
				int expectedStatusCode, String externalReferenceCode, Long id)
		throws Exception {

		HttpInvoker.HttpResponse httpResponse =
			availabilityEstimateResource.
				deleteAvailabilityEstimateBatchHttpResponse(
					null,
					JSONUtil.putAll(
						JSONUtil.put(
							"externalReferenceCode", () -> externalReferenceCode
						).put(
							"id", () -> id
						)));

		Assert.assertEquals(expectedStatusCode, httpResponse.getStatusCode());

		waitForFinish(
			"COMPLETED",
			JSONFactoryUtil.createJSONObject(httpResponse.getContent()));
	}

	@Test
	public void testDeleteAvailabilityEstimateByExternalReferenceCode()
		throws Exception {

		@SuppressWarnings("PMD.UnusedLocalVariable")
		AvailabilityEstimate availabilityEstimate =
			testDeleteAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate();

		assertHttpResponseStatusCode(
			204,
			availabilityEstimateResource.
				deleteAvailabilityEstimateByExternalReferenceCodeHttpResponse(
					availabilityEstimate.getExternalReferenceCode()));

		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.
				getAvailabilityEstimateByExternalReferenceCodeHttpResponse(
					availabilityEstimate.getExternalReferenceCode()));
		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.
				getAvailabilityEstimateByExternalReferenceCodeHttpResponse(
					"-"));
	}

	protected AvailabilityEstimate
			testDeleteAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLDeleteAvailabilityEstimateByExternalReferenceCode()
		throws Exception {

		// No namespace

		@SuppressWarnings("PMD.UnusedLocalVariable")
		AvailabilityEstimate availabilityEstimate1 =
			testGraphQLDeleteAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"deleteAvailabilityEstimateByExternalReferenceCode",
						new HashMap<String, Object>() {
							{
								put(
									"externalReferenceCode",
									"\"" +
										availabilityEstimate1.
											getExternalReferenceCode() + "\"");
							}
						})),
				"JSONObject/data",
				"Object/deleteAvailabilityEstimateByExternalReferenceCode"));

		JSONArray errorsJSONArray1 = JSONUtil.getValueAsJSONArray(
			invokeGraphQLQuery(
				new GraphQLField(
					"availabilityEstimateByExternalReferenceCode",
					new HashMap<String, Object>() {
						{
							put(
								"externalReferenceCode",
								"\"" +
									availabilityEstimate1.
										getExternalReferenceCode() + "\"");
						}
					},
					getGraphQLFields())),
			"JSONArray/errors");

		Assert.assertTrue(errorsJSONArray1.length() > 0);

		// Using the namespace headlessCommerceAdminSiteSetting_v1_0

		@SuppressWarnings("PMD.UnusedLocalVariable")
		AvailabilityEstimate availabilityEstimate2 =
			testGraphQLDeleteAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"headlessCommerceAdminSiteSetting_v1_0",
						new GraphQLField(
							"deleteAvailabilityEstimateByExternalReferenceCode",
							new HashMap<String, Object>() {
								{
									put(
										"externalReferenceCode",
										"\"" +
											availabilityEstimate2.
												getExternalReferenceCode() +
													"\"");
								}
							}))),
				"JSONObject/data",
				"JSONObject/headlessCommerceAdminSiteSetting_v1_0",
				"Object/deleteAvailabilityEstimateByExternalReferenceCode"));

		JSONArray errorsJSONArray2 = JSONUtil.getValueAsJSONArray(
			invokeGraphQLQuery(
				new GraphQLField(
					"headlessCommerceAdminSiteSetting_v1_0",
					new GraphQLField(
						"availabilityEstimateByExternalReferenceCode",
						new HashMap<String, Object>() {
							{
								put(
									"externalReferenceCode",
									"\"" +
										availabilityEstimate2.
											getExternalReferenceCode() + "\"");
							}
						},
						getGraphQLFields()))),
			"JSONArray/errors");

		Assert.assertTrue(errorsJSONArray2.length() > 0);
	}

	protected AvailabilityEstimate
			testGraphQLDeleteAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate()
		throws Exception {

		return testGraphQLAvailabilityEstimate_addAvailabilityEstimate();
	}

	@Test
	public void testGetAvailabilityEstimate() throws Exception {
		AvailabilityEstimate postAvailabilityEstimate =
			testGetAvailabilityEstimate_addAvailabilityEstimate();

		AvailabilityEstimate getAvailabilityEstimate =
			availabilityEstimateResource.getAvailabilityEstimate(
				postAvailabilityEstimate.getId());

		assertEquals(postAvailabilityEstimate, getAvailabilityEstimate);
		assertValid(getAvailabilityEstimate);

		Assert.assertNull(getAvailabilityEstimate.getPermissions());

		getAvailabilityEstimate =
			permissionsAvailabilityEstimateResource.getAvailabilityEstimate(
				postAvailabilityEstimate.getId());

		Assert.assertNotNull(getAvailabilityEstimate.getPermissions());
	}

	@Test
	public void testVulcanCRUDItemDelegateGetItem() throws Exception {
		AvailabilityEstimate postAvailabilityEstimate =
			testGetAvailabilityEstimate_addAvailabilityEstimate();

		AvailabilityEstimate getAvailabilityEstimate =
			availabilityEstimateResource.getAvailabilityEstimate(
				postAvailabilityEstimate.getId());

		try (VulcanCRUDItemDelegateSafeCloseable<?>
				vulcanCRUDItemDelegateSafeCloseable =
					_vulcanCRUDItemDelegateBuilderRegistry.builder(
						testCompany,
						"com.liferay.headless.commerce.admin.site.setting.dto.v1_0.AvailabilityEstimate"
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
				postAvailabilityEstimate.getId());

			assertEquals(
				getAvailabilityEstimate,
				AvailabilityEstimateSerDes.toDTO(item.toString()));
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

	protected AvailabilityEstimate
			testGetAvailabilityEstimate_addAvailabilityEstimate()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLGetAvailabilityEstimate() throws Exception {
		AvailabilityEstimate availabilityEstimate =
			testGraphQLGetAvailabilityEstimate_addAvailabilityEstimate();

		// No namespace

		Assert.assertTrue(
			equals(
				availabilityEstimate,
				AvailabilityEstimateSerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"availabilityEstimate",
								new HashMap<String, Object>() {
									{
										put("id", availabilityEstimate.getId());
									}
								},
								getGraphQLFields())),
						"JSONObject/data", "Object/availabilityEstimate"))));

		// Using the namespace headlessCommerceAdminSiteSetting_v1_0

		Assert.assertTrue(
			equals(
				availabilityEstimate,
				AvailabilityEstimateSerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"headlessCommerceAdminSiteSetting_v1_0",
								new GraphQLField(
									"availabilityEstimate",
									new HashMap<String, Object>() {
										{
											put(
												"id",
												availabilityEstimate.getId());
										}
									},
									getGraphQLFields()))),
						"JSONObject/data",
						"JSONObject/headlessCommerceAdminSiteSetting_v1_0",
						"Object/availabilityEstimate"))));
	}

	@Test
	public void testGraphQLGetAvailabilityEstimateNotFound() throws Exception {
		Long irrelevantId = RandomTestUtil.randomLong();

		// No namespace

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"availabilityEstimate",
						new HashMap<String, Object>() {
							{
								put("id", irrelevantId);
							}
						},
						getGraphQLFields())),
				"JSONArray/errors", "Object/0", "JSONObject/extensions",
				"Object/code"));

		// Using the namespace headlessCommerceAdminSiteSetting_v1_0

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"headlessCommerceAdminSiteSetting_v1_0",
						new GraphQLField(
							"availabilityEstimate",
							new HashMap<String, Object>() {
								{
									put("id", irrelevantId);
								}
							},
							getGraphQLFields()))),
				"JSONArray/errors", "Object/0", "JSONObject/extensions",
				"Object/code"));
	}

	protected AvailabilityEstimate
			testGraphQLGetAvailabilityEstimate_addAvailabilityEstimate()
		throws Exception {

		return testGraphQLAvailabilityEstimate_addAvailabilityEstimate();
	}

	@Test
	public void testGetAvailabilityEstimateByExternalReferenceCode()
		throws Exception {

		AvailabilityEstimate postAvailabilityEstimate =
			testGetAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate();

		AvailabilityEstimate getAvailabilityEstimate =
			availabilityEstimateResource.
				getAvailabilityEstimateByExternalReferenceCode(
					postAvailabilityEstimate.getExternalReferenceCode());

		assertEquals(postAvailabilityEstimate, getAvailabilityEstimate);
		assertValid(getAvailabilityEstimate);

		Assert.assertNull(getAvailabilityEstimate.getPermissions());

		getAvailabilityEstimate =
			permissionsAvailabilityEstimateResource.
				getAvailabilityEstimateByExternalReferenceCode(
					postAvailabilityEstimate.getExternalReferenceCode());

		Assert.assertNotNull(getAvailabilityEstimate.getPermissions());
	}

	protected AvailabilityEstimate
			testGetAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLGetAvailabilityEstimateByExternalReferenceCode()
		throws Exception {

		AvailabilityEstimate availabilityEstimate =
			testGraphQLGetAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate();

		// No namespace

		Assert.assertTrue(
			equals(
				availabilityEstimate,
				AvailabilityEstimateSerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"availabilityEstimateByExternalReferenceCode",
								new HashMap<String, Object>() {
									{
										put(
											"externalReferenceCode",
											"\"" +
												availabilityEstimate.
													getExternalReferenceCode() +
														"\"");
									}
								},
								getGraphQLFields())),
						"JSONObject/data",
						"Object/availabilityEstimateByExternalReferenceCode"))));

		// Using the namespace headlessCommerceAdminSiteSetting_v1_0

		Assert.assertTrue(
			equals(
				availabilityEstimate,
				AvailabilityEstimateSerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"headlessCommerceAdminSiteSetting_v1_0",
								new GraphQLField(
									"availabilityEstimateByExternalReferenceCode",
									new HashMap<String, Object>() {
										{
											put(
												"externalReferenceCode",
												"\"" +
													availabilityEstimate.
														getExternalReferenceCode() +
															"\"");
										}
									},
									getGraphQLFields()))),
						"JSONObject/data",
						"JSONObject/headlessCommerceAdminSiteSetting_v1_0",
						"Object/availabilityEstimateByExternalReferenceCode"))));
	}

	@Test
	public void testGraphQLGetAvailabilityEstimateByExternalReferenceCodeNotFound()
		throws Exception {

		String irrelevantExternalReferenceCode =
			"\"" + RandomTestUtil.randomString() + "\"";

		// No namespace

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"availabilityEstimateByExternalReferenceCode",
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

		// Using the namespace headlessCommerceAdminSiteSetting_v1_0

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"headlessCommerceAdminSiteSetting_v1_0",
						new GraphQLField(
							"availabilityEstimateByExternalReferenceCode",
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

	protected AvailabilityEstimate
			testGraphQLGetAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate()
		throws Exception {

		return testGraphQLAvailabilityEstimate_addAvailabilityEstimate();
	}

	@Test
	public void testGetAvailabilityEstimatePermissionsPage() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		AvailabilityEstimate postAvailabilityEstimate =
			testGetAvailabilityEstimatePermissionsPage_addAvailabilityEstimate();

		Page<Permission> page =
			availabilityEstimateResource.getAvailabilityEstimatePermissionsPage(
				postAvailabilityEstimate.getId(), RoleConstants.GUEST);

		Assert.assertNotNull(page);
	}

	protected AvailabilityEstimate
			testGetAvailabilityEstimatePermissionsPage_addAvailabilityEstimate()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGetAvailabilityEstimatesPage() throws Exception {
		Page<AvailabilityEstimate> page =
			availabilityEstimateResource.getAvailabilityEstimatesPage(
				null, Pagination.of(1, 10), null);

		long totalCount = page.getTotalCount();

		AvailabilityEstimate availabilityEstimate1 =
			testGetAvailabilityEstimatesPage_addAvailabilityEstimate(
				randomAvailabilityEstimate());

		AvailabilityEstimate availabilityEstimate2 =
			testGetAvailabilityEstimatesPage_addAvailabilityEstimate(
				randomAvailabilityEstimate());

		page = availabilityEstimateResource.getAvailabilityEstimatesPage(
			null, Pagination.of(1, (int)totalCount + 2), null);

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			availabilityEstimate1, (List<AvailabilityEstimate>)page.getItems());
		assertContains(
			availabilityEstimate2, (List<AvailabilityEstimate>)page.getItems());
		assertValid(
			page, testGetAvailabilityEstimatesPage_getExpectedActions());

		for (AvailabilityEstimate availabilityEstimate : page.getItems()) {
			Assert.assertNull(availabilityEstimate.getPermissions());
		}

		page =
			permissionsAvailabilityEstimateResource.
				getAvailabilityEstimatesPage(null, Pagination.of(1, 10), null);

		for (AvailabilityEstimate availabilityEstimate : page.getItems()) {
			Assert.assertNotNull(availabilityEstimate.getPermissions());
		}

		availabilityEstimateResource.deleteAvailabilityEstimate(
			availabilityEstimate1.getId());

		availabilityEstimateResource.deleteAvailabilityEstimate(
			availabilityEstimate2.getId());
	}

	protected Map<String, Map<String, String>>
			testGetAvailabilityEstimatesPage_getExpectedActions()
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetAvailabilityEstimatesPageWithFilterDateTimeEquals()
		throws Exception {

		List<EntityField> entityFields = getEntityFields(
			EntityField.Type.DATE_TIME);

		if (entityFields.isEmpty()) {
			return;
		}

		AvailabilityEstimate availabilityEstimate1 =
			randomAvailabilityEstimate();

		availabilityEstimate1 =
			testGetAvailabilityEstimatesPage_addAvailabilityEstimate(
				availabilityEstimate1);

		for (EntityField entityField : entityFields) {
			Page<AvailabilityEstimate> page =
				availabilityEstimateResource.getAvailabilityEstimatesPage(
					getFilterString(
						entityField, "between", availabilityEstimate1),
					Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(availabilityEstimate1),
				(List<AvailabilityEstimate>)page.getItems());
		}
	}

	@Test
	public void testGetAvailabilityEstimatesPageWithFilterDoubleEquals()
		throws Exception {

		testGetAvailabilityEstimatesPageWithFilter(
			"eq", EntityField.Type.DOUBLE);
	}

	@Test
	public void testGetAvailabilityEstimatesPageWithFilterStringContains()
		throws Exception {

		testGetAvailabilityEstimatesPageWithFilter(
			"contains", EntityField.Type.STRING);
	}

	@Test
	public void testGetAvailabilityEstimatesPageWithFilterStringEquals()
		throws Exception {

		testGetAvailabilityEstimatesPageWithFilter(
			"eq", EntityField.Type.STRING);
	}

	@Test
	public void testGetAvailabilityEstimatesPageWithFilterStringStartsWith()
		throws Exception {

		testGetAvailabilityEstimatesPageWithFilter(
			"startswith", EntityField.Type.STRING);
	}

	protected void testGetAvailabilityEstimatesPageWithFilter(
			String operator, EntityField.Type type)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		AvailabilityEstimate availabilityEstimate1 =
			testGetAvailabilityEstimatesPage_addAvailabilityEstimate(
				randomAvailabilityEstimate());

		@SuppressWarnings("PMD.UnusedLocalVariable")
		AvailabilityEstimate availabilityEstimate2 =
			testGetAvailabilityEstimatesPage_addAvailabilityEstimate(
				randomAvailabilityEstimate());

		for (EntityField entityField : entityFields) {
			Page<AvailabilityEstimate> page =
				availabilityEstimateResource.getAvailabilityEstimatesPage(
					getFilterString(
						entityField, operator, availabilityEstimate1),
					Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(availabilityEstimate1),
				(List<AvailabilityEstimate>)page.getItems());
		}
	}

	@Test
	public void testGetAvailabilityEstimatesPageWithPagination()
		throws Exception {

		Page<AvailabilityEstimate> availabilityEstimatesPage =
			availabilityEstimateResource.getAvailabilityEstimatesPage(
				null, null, null);

		int totalCount = GetterUtil.getInteger(
			availabilityEstimatesPage.getTotalCount());

		AvailabilityEstimate availabilityEstimate1 =
			testGetAvailabilityEstimatesPage_addAvailabilityEstimate(
				randomAvailabilityEstimate());

		AvailabilityEstimate availabilityEstimate2 =
			testGetAvailabilityEstimatesPage_addAvailabilityEstimate(
				randomAvailabilityEstimate());

		AvailabilityEstimate availabilityEstimate3 =
			testGetAvailabilityEstimatesPage_addAvailabilityEstimate(
				randomAvailabilityEstimate());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<AvailabilityEstimate> page1 =
				availabilityEstimateResource.getAvailabilityEstimatesPage(
					null,
					Pagination.of(
						(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				availabilityEstimate1,
				(List<AvailabilityEstimate>)page1.getItems());

			Page<AvailabilityEstimate> page2 =
				availabilityEstimateResource.getAvailabilityEstimatesPage(
					null,
					Pagination.of(
						(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			assertContains(
				availabilityEstimate2,
				(List<AvailabilityEstimate>)page2.getItems());

			Page<AvailabilityEstimate> page3 =
				availabilityEstimateResource.getAvailabilityEstimatesPage(
					null,
					Pagination.of(
						(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			assertContains(
				availabilityEstimate3,
				(List<AvailabilityEstimate>)page3.getItems());
		}
		else {
			Page<AvailabilityEstimate> page1 =
				availabilityEstimateResource.getAvailabilityEstimatesPage(
					null, Pagination.of(1, totalCount + 2), null);

			List<AvailabilityEstimate> availabilityEstimates1 =
				(List<AvailabilityEstimate>)page1.getItems();

			Assert.assertEquals(
				availabilityEstimates1.toString(), totalCount + 2,
				availabilityEstimates1.size());

			Page<AvailabilityEstimate> page2 =
				availabilityEstimateResource.getAvailabilityEstimatesPage(
					null, Pagination.of(2, totalCount + 2), null);

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<AvailabilityEstimate> availabilityEstimates2 =
				(List<AvailabilityEstimate>)page2.getItems();

			Assert.assertEquals(
				availabilityEstimates2.toString(), 1,
				availabilityEstimates2.size());

			Page<AvailabilityEstimate> page3 =
				availabilityEstimateResource.getAvailabilityEstimatesPage(
					null, Pagination.of(1, (int)totalCount + 3), null);

			assertContains(
				availabilityEstimate1,
				(List<AvailabilityEstimate>)page3.getItems());
			assertContains(
				availabilityEstimate2,
				(List<AvailabilityEstimate>)page3.getItems());
			assertContains(
				availabilityEstimate3,
				(List<AvailabilityEstimate>)page3.getItems());
		}
	}

	@Test
	public void testGetAvailabilityEstimatesPageWithSortDateTime()
		throws Exception {

		testGetAvailabilityEstimatesPageWithSort(
			EntityField.Type.DATE_TIME,
			(entityField, availabilityEstimate1, availabilityEstimate2) -> {
				BeanTestUtil.setProperty(
					availabilityEstimate1, entityField.getName(),
					new Date(System.currentTimeMillis() - (2 * Time.MINUTE)));
			});
	}

	@Test
	public void testGetAvailabilityEstimatesPageWithSortDouble()
		throws Exception {

		testGetAvailabilityEstimatesPageWithSort(
			EntityField.Type.DOUBLE,
			(entityField, availabilityEstimate1, availabilityEstimate2) -> {
				BeanTestUtil.setProperty(
					availabilityEstimate1, entityField.getName(), 0.1);
				BeanTestUtil.setProperty(
					availabilityEstimate2, entityField.getName(), 0.5);
			});
	}

	@Test
	public void testGetAvailabilityEstimatesPageWithSortInteger()
		throws Exception {

		testGetAvailabilityEstimatesPageWithSort(
			EntityField.Type.INTEGER,
			(entityField, availabilityEstimate1, availabilityEstimate2) -> {
				BeanTestUtil.setProperty(
					availabilityEstimate1, entityField.getName(), 0);
				BeanTestUtil.setProperty(
					availabilityEstimate2, entityField.getName(), 1);
			});
	}

	@Test
	public void testGetAvailabilityEstimatesPageWithSortString()
		throws Exception {

		testGetAvailabilityEstimatesPageWithSort(
			EntityField.Type.STRING,
			(entityField, availabilityEstimate1, availabilityEstimate2) -> {
				Class<?> clazz = availabilityEstimate1.getClass();

				String entityFieldName = entityField.getName();

				Method method = clazz.getMethod(
					"get" + StringUtil.upperCaseFirstLetter(entityFieldName));

				Class<?> returnType = method.getReturnType();

				if (returnType.isAssignableFrom(Map.class)) {
					BeanTestUtil.setProperty(
						availabilityEstimate1, entityFieldName,
						Collections.singletonMap("Aaa", "Aaa"));
					BeanTestUtil.setProperty(
						availabilityEstimate2, entityFieldName,
						Collections.singletonMap("Bbb", "Bbb"));
				}
				else if (entityFieldName.contains("email")) {
					BeanTestUtil.setProperty(
						availabilityEstimate1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
					BeanTestUtil.setProperty(
						availabilityEstimate2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
				}
				else {
					BeanTestUtil.setProperty(
						availabilityEstimate1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
					BeanTestUtil.setProperty(
						availabilityEstimate2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
				}
			});
	}

	protected void testGetAvailabilityEstimatesPageWithSort(
			EntityField.Type type,
			UnsafeTriConsumer
				<EntityField, AvailabilityEstimate, AvailabilityEstimate,
				 Exception> unsafeTriConsumer)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		AvailabilityEstimate availabilityEstimate1 =
			randomAvailabilityEstimate();
		AvailabilityEstimate availabilityEstimate2 =
			randomAvailabilityEstimate();

		for (EntityField entityField : entityFields) {
			unsafeTriConsumer.accept(
				entityField, availabilityEstimate1, availabilityEstimate2);
		}

		availabilityEstimate1 =
			testGetAvailabilityEstimatesPage_addAvailabilityEstimate(
				availabilityEstimate1);

		availabilityEstimate2 =
			testGetAvailabilityEstimatesPage_addAvailabilityEstimate(
				availabilityEstimate2);

		Page<AvailabilityEstimate> page =
			availabilityEstimateResource.getAvailabilityEstimatesPage(
				null, null, null);

		for (EntityField entityField : entityFields) {
			Page<AvailabilityEstimate> ascPage =
				availabilityEstimateResource.getAvailabilityEstimatesPage(
					null, Pagination.of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":asc");

			assertContains(
				availabilityEstimate1,
				(List<AvailabilityEstimate>)ascPage.getItems());
			assertContains(
				availabilityEstimate2,
				(List<AvailabilityEstimate>)ascPage.getItems());

			Page<AvailabilityEstimate> descPage =
				availabilityEstimateResource.getAvailabilityEstimatesPage(
					null, Pagination.of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":desc");

			assertContains(
				availabilityEstimate2,
				(List<AvailabilityEstimate>)descPage.getItems());
			assertContains(
				availabilityEstimate1,
				(List<AvailabilityEstimate>)descPage.getItems());
		}
	}

	protected AvailabilityEstimate
			testGetAvailabilityEstimatesPage_addAvailabilityEstimate(
				AvailabilityEstimate availabilityEstimate)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage()
		throws Exception {

		Long groupId =
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_getGroupId();
		Long irrelevantGroupId =
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_getIrrelevantGroupId();

		Page<AvailabilityEstimate> page =
			availabilityEstimateResource.
				getCommerceAdminSiteSettingGroupAvailabilityEstimatePage(
					groupId, Pagination.of(1, 10));

		long totalCount = page.getTotalCount();

		if (irrelevantGroupId != null) {
			AvailabilityEstimate irrelevantAvailabilityEstimate =
				testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_addAvailabilityEstimate(
					irrelevantGroupId, randomIrrelevantAvailabilityEstimate());

			page =
				availabilityEstimateResource.
					getCommerceAdminSiteSettingGroupAvailabilityEstimatePage(
						irrelevantGroupId,
						Pagination.of(1, (int)totalCount + 1));

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantAvailabilityEstimate,
				(List<AvailabilityEstimate>)page.getItems());
			assertValid(
				page,
				testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_getExpectedActions(
					irrelevantGroupId));
		}

		AvailabilityEstimate availabilityEstimate1 =
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_addAvailabilityEstimate(
				groupId, randomAvailabilityEstimate());

		AvailabilityEstimate availabilityEstimate2 =
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_addAvailabilityEstimate(
				groupId, randomAvailabilityEstimate());

		page =
			availabilityEstimateResource.
				getCommerceAdminSiteSettingGroupAvailabilityEstimatePage(
					groupId, Pagination.of(1, (int)totalCount + 2));

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			availabilityEstimate1, (List<AvailabilityEstimate>)page.getItems());
		assertContains(
			availabilityEstimate2, (List<AvailabilityEstimate>)page.getItems());
		assertValid(
			page,
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_getExpectedActions(
				groupId));

		availabilityEstimateResource.deleteAvailabilityEstimate(
			availabilityEstimate1.getId());

		availabilityEstimateResource.deleteAvailabilityEstimate(
			availabilityEstimate2.getId());
	}

	protected Map<String, Map<String, String>>
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_getExpectedActions(
				Long groupId)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePageWithPagination()
		throws Exception {

		Long groupId =
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_getGroupId();

		Page<AvailabilityEstimate> availabilityEstimatesPage =
			availabilityEstimateResource.
				getCommerceAdminSiteSettingGroupAvailabilityEstimatePage(
					groupId, null);

		int totalCount = GetterUtil.getInteger(
			availabilityEstimatesPage.getTotalCount());

		AvailabilityEstimate availabilityEstimate1 =
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_addAvailabilityEstimate(
				groupId, randomAvailabilityEstimate());

		AvailabilityEstimate availabilityEstimate2 =
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_addAvailabilityEstimate(
				groupId, randomAvailabilityEstimate());

		AvailabilityEstimate availabilityEstimate3 =
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_addAvailabilityEstimate(
				groupId, randomAvailabilityEstimate());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<AvailabilityEstimate> page1 =
				availabilityEstimateResource.
					getCommerceAdminSiteSettingGroupAvailabilityEstimatePage(
						groupId,
						Pagination.of(
							(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
							pageSizeLimit));

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				availabilityEstimate1,
				(List<AvailabilityEstimate>)page1.getItems());

			Page<AvailabilityEstimate> page2 =
				availabilityEstimateResource.
					getCommerceAdminSiteSettingGroupAvailabilityEstimatePage(
						groupId,
						Pagination.of(
							(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
							pageSizeLimit));

			assertContains(
				availabilityEstimate2,
				(List<AvailabilityEstimate>)page2.getItems());

			Page<AvailabilityEstimate> page3 =
				availabilityEstimateResource.
					getCommerceAdminSiteSettingGroupAvailabilityEstimatePage(
						groupId,
						Pagination.of(
							(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
							pageSizeLimit));

			assertContains(
				availabilityEstimate3,
				(List<AvailabilityEstimate>)page3.getItems());
		}
		else {
			Page<AvailabilityEstimate> page1 =
				availabilityEstimateResource.
					getCommerceAdminSiteSettingGroupAvailabilityEstimatePage(
						groupId, Pagination.of(1, totalCount + 2));

			List<AvailabilityEstimate> availabilityEstimates1 =
				(List<AvailabilityEstimate>)page1.getItems();

			Assert.assertEquals(
				availabilityEstimates1.toString(), totalCount + 2,
				availabilityEstimates1.size());

			Page<AvailabilityEstimate> page2 =
				availabilityEstimateResource.
					getCommerceAdminSiteSettingGroupAvailabilityEstimatePage(
						groupId, Pagination.of(2, totalCount + 2));

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<AvailabilityEstimate> availabilityEstimates2 =
				(List<AvailabilityEstimate>)page2.getItems();

			Assert.assertEquals(
				availabilityEstimates2.toString(), 1,
				availabilityEstimates2.size());

			Page<AvailabilityEstimate> page3 =
				availabilityEstimateResource.
					getCommerceAdminSiteSettingGroupAvailabilityEstimatePage(
						groupId, Pagination.of(1, (int)totalCount + 3));

			assertContains(
				availabilityEstimate1,
				(List<AvailabilityEstimate>)page3.getItems());
			assertContains(
				availabilityEstimate2,
				(List<AvailabilityEstimate>)page3.getItems());
			assertContains(
				availabilityEstimate3,
				(List<AvailabilityEstimate>)page3.getItems());
		}
	}

	protected AvailabilityEstimate
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_addAvailabilityEstimate(
				Long groupId, AvailabilityEstimate availabilityEstimate)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected Long
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_getGroupId()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected Long
			testGetCommerceAdminSiteSettingGroupAvailabilityEstimatePage_getIrrelevantGroupId()
		throws Exception {

		return null;
	}

	@Test
	public void testPatchAvailabilityEstimateByExternalReferenceCode()
		throws Exception {

		AvailabilityEstimate postAvailabilityEstimate =
			testPatchAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate();

		AvailabilityEstimate randomPatchAvailabilityEstimate =
			randomPatchAvailabilityEstimate();

		@SuppressWarnings("PMD.UnusedLocalVariable")
		AvailabilityEstimate patchAvailabilityEstimate =
			availabilityEstimateResource.
				patchAvailabilityEstimateByExternalReferenceCode(
					postAvailabilityEstimate.getExternalReferenceCode(),
					randomPatchAvailabilityEstimate);

		AvailabilityEstimate expectedPatchAvailabilityEstimate =
			postAvailabilityEstimate.clone();

		BeanTestUtil.copyProperties(
			randomPatchAvailabilityEstimate, expectedPatchAvailabilityEstimate);

		AvailabilityEstimate getAvailabilityEstimate =
			availabilityEstimateResource.
				getAvailabilityEstimateByExternalReferenceCode(
					patchAvailabilityEstimate.getExternalReferenceCode());

		assertEquals(
			expectedPatchAvailabilityEstimate, getAvailabilityEstimate);
		assertValid(getAvailabilityEstimate);
	}

	protected AvailabilityEstimate
			testPatchAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testPostCommerceAdminSiteSettingGroupAvailabilityEstimate()
		throws Exception {

		AvailabilityEstimate randomAvailabilityEstimate =
			randomAvailabilityEstimate();

		AvailabilityEstimate postAvailabilityEstimate =
			testPostCommerceAdminSiteSettingGroupAvailabilityEstimate_addAvailabilityEstimate(
				randomAvailabilityEstimate);

		assertEquals(randomAvailabilityEstimate, postAvailabilityEstimate);
		assertValid(postAvailabilityEstimate);
	}

	protected AvailabilityEstimate
			testPostCommerceAdminSiteSettingGroupAvailabilityEstimate_addAvailabilityEstimate(
				AvailabilityEstimate availabilityEstimate)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testPutAvailabilityEstimate() throws Exception {
		AvailabilityEstimate postAvailabilityEstimate =
			testPutAvailabilityEstimate_addAvailabilityEstimate();

		AvailabilityEstimate randomAvailabilityEstimate =
			randomAvailabilityEstimate();

		AvailabilityEstimate putAvailabilityEstimate =
			availabilityEstimateResource.putAvailabilityEstimate(
				postAvailabilityEstimate.getId(), randomAvailabilityEstimate);

		assertEquals(randomAvailabilityEstimate, putAvailabilityEstimate);
		assertValid(putAvailabilityEstimate);

		Assert.assertNull(putAvailabilityEstimate.getPermissions());

		AvailabilityEstimate getAvailabilityEstimate =
			availabilityEstimateResource.getAvailabilityEstimate(
				putAvailabilityEstimate.getId());

		assertEquals(randomAvailabilityEstimate, getAvailabilityEstimate);
		assertValid(getAvailabilityEstimate);

		AvailabilityEstimate randomPermissionsAvailabilityEstimate =
			randomPermissionsAvailabilityEstimate();

		putAvailabilityEstimate =
			availabilityEstimateResource.putAvailabilityEstimate(
				postAvailabilityEstimate.getId(),
				randomPermissionsAvailabilityEstimate);

		assertEquals(
			randomPermissionsAvailabilityEstimate, putAvailabilityEstimate);
		assertValid(putAvailabilityEstimate);

		Assert.assertNull(putAvailabilityEstimate.getPermissions());

		putAvailabilityEstimate =
			permissionsAvailabilityEstimateResource.putAvailabilityEstimate(
				postAvailabilityEstimate.getId(),
				randomPermissionsAvailabilityEstimate);

		Assert.assertNotNull(putAvailabilityEstimate.getPermissions());
	}

	protected AvailabilityEstimate
			testPutAvailabilityEstimate_addAvailabilityEstimate()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testPutAvailabilityEstimateByExternalReferenceCode()
		throws Exception {

		AvailabilityEstimate postAvailabilityEstimate =
			testPutAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate();

		AvailabilityEstimate randomAvailabilityEstimate =
			randomAvailabilityEstimate();

		AvailabilityEstimate putAvailabilityEstimate =
			availabilityEstimateResource.
				putAvailabilityEstimateByExternalReferenceCode(
					postAvailabilityEstimate.getExternalReferenceCode(),
					randomAvailabilityEstimate);

		assertEquals(randomAvailabilityEstimate, putAvailabilityEstimate);
		assertValid(putAvailabilityEstimate);

		Assert.assertNull(putAvailabilityEstimate.getPermissions());

		AvailabilityEstimate getAvailabilityEstimate =
			availabilityEstimateResource.
				getAvailabilityEstimateByExternalReferenceCode(
					putAvailabilityEstimate.getExternalReferenceCode());

		assertEquals(randomAvailabilityEstimate, getAvailabilityEstimate);
		assertValid(getAvailabilityEstimate);

		AvailabilityEstimate randomPermissionsAvailabilityEstimate =
			randomPermissionsAvailabilityEstimate();

		putAvailabilityEstimate =
			availabilityEstimateResource.
				putAvailabilityEstimateByExternalReferenceCode(
					postAvailabilityEstimate.getExternalReferenceCode(),
					randomPermissionsAvailabilityEstimate);

		assertEquals(
			randomPermissionsAvailabilityEstimate, putAvailabilityEstimate);
		assertValid(putAvailabilityEstimate);

		Assert.assertNull(putAvailabilityEstimate.getPermissions());

		putAvailabilityEstimate =
			permissionsAvailabilityEstimateResource.
				putAvailabilityEstimateByExternalReferenceCode(
					postAvailabilityEstimate.getExternalReferenceCode(),
					randomPermissionsAvailabilityEstimate);

		Assert.assertNotNull(putAvailabilityEstimate.getPermissions());

		AvailabilityEstimate newAvailabilityEstimate =
			testPutAvailabilityEstimateByExternalReferenceCode_createAvailabilityEstimate();

		putAvailabilityEstimate =
			availabilityEstimateResource.
				putAvailabilityEstimateByExternalReferenceCode(
					newAvailabilityEstimate.getExternalReferenceCode(),
					newAvailabilityEstimate);

		assertEquals(newAvailabilityEstimate, putAvailabilityEstimate);
		assertValid(putAvailabilityEstimate);

		getAvailabilityEstimate =
			availabilityEstimateResource.
				getAvailabilityEstimateByExternalReferenceCode(
					putAvailabilityEstimate.getExternalReferenceCode());

		assertEquals(newAvailabilityEstimate, getAvailabilityEstimate);

		Assert.assertEquals(
			newAvailabilityEstimate.getExternalReferenceCode(),
			putAvailabilityEstimate.getExternalReferenceCode());
	}

	protected AvailabilityEstimate
			testPutAvailabilityEstimateByExternalReferenceCode_addAvailabilityEstimate()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected AvailabilityEstimate
			testPutAvailabilityEstimateByExternalReferenceCode_createAvailabilityEstimate()
		throws Exception {

		return randomAvailabilityEstimate();
	}

	@Test
	public void testPutAvailabilityEstimatePermissionsPage() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		AvailabilityEstimate availabilityEstimate =
			testPutAvailabilityEstimatePermissionsPage_addAvailabilityEstimate();

		@SuppressWarnings("PMD.UnusedLocalVariable")
		com.liferay.portal.kernel.model.Role role = RoleTestUtil.addRole(
			RoleConstants.TYPE_REGULAR);

		assertHttpResponseStatusCode(
			200,
			availabilityEstimateResource.
				putAvailabilityEstimatePermissionsPageHttpResponse(
					availabilityEstimate.getId(),
					new Permission[] {
						new Permission() {
							{
								setActionIds(new String[] {"VIEW"});
								setRoleName(role.getName());
							}
						}
					}));

		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.
				putAvailabilityEstimatePermissionsPageHttpResponse(
					0L,
					new Permission[] {
						new Permission() {
							{
								setActionIds(new String[] {"-"});
								setRoleName("-");
							}
						}
					}));
	}

	protected AvailabilityEstimate
			testPutAvailabilityEstimatePermissionsPage_addAvailabilityEstimate()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		AvailabilityEstimate availabilityEstimate1 =
			testBatchEngineDeleteImportTask_addAvailabilityEstimate();

		testBatchEngineDeleteImportTask_deleteAvailabilityEstimate(
			200, availabilityEstimate1.getExternalReferenceCode(), null);

		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.getAvailabilityEstimateHttpResponse(
				availabilityEstimate1.getId()));

		availabilityEstimate1 =
			testBatchEngineDeleteImportTask_addAvailabilityEstimate();

		testBatchEngineDeleteImportTask_deleteAvailabilityEstimate(
			200, null, availabilityEstimate1.getId());

		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.getAvailabilityEstimateHttpResponse(
				availabilityEstimate1.getId()));

		availabilityEstimate1 =
			testBatchEngineDeleteImportTask_addAvailabilityEstimate();
		AvailabilityEstimate availabilityEstimate2 =
			testBatchEngineDeleteImportTask_addAvailabilityEstimate();

		testBatchEngineDeleteImportTask_deleteAvailabilityEstimate(
			200, availabilityEstimate2.getExternalReferenceCode(),
			availabilityEstimate1.getId());

		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.getAvailabilityEstimateHttpResponse(
				availabilityEstimate1.getId()));
		assertHttpResponseStatusCode(
			200,
			availabilityEstimateResource.getAvailabilityEstimateHttpResponse(
				availabilityEstimate2.getId()));

		testBatchEngineDeleteImportTask_deleteAvailabilityEstimate(
			200, availabilityEstimate2.getExternalReferenceCode(),
			availabilityEstimate1.getId());

		assertHttpResponseStatusCode(
			404,
			availabilityEstimateResource.getAvailabilityEstimateHttpResponse(
				availabilityEstimate2.getId()));
	}

	protected AvailabilityEstimate
			testBatchEngineDeleteImportTask_addAvailabilityEstimate()
		throws Exception {

		return testDeleteAvailabilityEstimate_addAvailabilityEstimate();
	}

	protected void testBatchEngineDeleteImportTask_deleteAvailabilityEstimate(
			int expectedStatusCode, String externalReferenceCode, Long id,
			String... parameters)
		throws Exception {

		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		httpInvoker.body(
			JSONUtil.putAll(
				JSONUtil.put(
					"externalReferenceCode", () -> externalReferenceCode
				).put(
					"id", () -> id
				)
			).toString(),
			"application/json");
		httpInvoker.httpMethod(HttpInvoker.HttpMethod.DELETE);

		for (int i = 0; i < parameters.length; i += 2) {
			httpInvoker.parameter(parameters[i], parameters[i + 1]);
		}

		httpInvoker.path(
			"http://" + testCompany.getVirtualHostname() + ":" +
				PortalUtil.getPortalServerPort(false) +
					"/o/headless-batch-engine/v1.0/import-task/com.liferay.headless.commerce.admin.site.setting.dto.v1_0.AvailabilityEstimate");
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

	protected AvailabilityEstimate
			testGraphQLAvailabilityEstimate_addAvailabilityEstimate()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected void assertContains(
		AvailabilityEstimate availabilityEstimate,
		List<AvailabilityEstimate> availabilityEstimates) {

		boolean contains = false;

		for (AvailabilityEstimate item : availabilityEstimates) {
			if (equals(availabilityEstimate, item)) {
				contains = true;

				break;
			}
		}

		Assert.assertTrue(
			availabilityEstimates + " does not contain " + availabilityEstimate,
			contains);
	}

	protected void assertHttpResponseStatusCode(
		int expectedHttpResponseStatusCode,
		HttpInvoker.HttpResponse actualHttpResponse) {

		Assert.assertEquals(
			expectedHttpResponseStatusCode, actualHttpResponse.getStatusCode());
	}

	protected void assertEquals(
		AvailabilityEstimate availabilityEstimate1,
		AvailabilityEstimate availabilityEstimate2) {

		Assert.assertTrue(
			availabilityEstimate1 + " does not equal " + availabilityEstimate2,
			equals(availabilityEstimate1, availabilityEstimate2));
	}

	protected void assertEquals(
		List<AvailabilityEstimate> availabilityEstimates1,
		List<AvailabilityEstimate> availabilityEstimates2) {

		Assert.assertEquals(
			availabilityEstimates1.size(), availabilityEstimates2.size());

		for (int i = 0; i < availabilityEstimates1.size(); i++) {
			AvailabilityEstimate availabilityEstimate1 =
				availabilityEstimates1.get(i);
			AvailabilityEstimate availabilityEstimate2 =
				availabilityEstimates2.get(i);

			assertEquals(availabilityEstimate1, availabilityEstimate2);
		}
	}

	protected void assertEqualsIgnoringOrder(
		List<AvailabilityEstimate> availabilityEstimates1,
		List<AvailabilityEstimate> availabilityEstimates2) {

		Assert.assertEquals(
			availabilityEstimates1.size(), availabilityEstimates2.size());

		for (AvailabilityEstimate availabilityEstimate1 :
				availabilityEstimates1) {

			boolean contains = false;

			for (AvailabilityEstimate availabilityEstimate2 :
					availabilityEstimates2) {

				if (equals(availabilityEstimate1, availabilityEstimate2)) {
					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				availabilityEstimates2 + " does not contain " +
					availabilityEstimate1,
				contains);
		}
	}

	protected void assertValid(AvailabilityEstimate availabilityEstimate)
		throws Exception {

		boolean valid = true;

		if (availabilityEstimate.getDateCreated() == null) {
			valid = false;
		}

		if (availabilityEstimate.getDateModified() == null) {
			valid = false;
		}

		if (availabilityEstimate.getId() == null) {
			valid = false;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("creator", additionalAssertFieldName)) {
				if (availabilityEstimate.getCreator() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (availabilityEstimate.getExternalReferenceCode() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("groupId", additionalAssertFieldName)) {
				if (availabilityEstimate.getGroupId() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("permissions", additionalAssertFieldName)) {
				if (availabilityEstimate.getPermissions() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("priority", additionalAssertFieldName)) {
				if (availabilityEstimate.getPriority() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("title", additionalAssertFieldName)) {
				if (availabilityEstimate.getTitle() == null) {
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

	protected void assertValid(Page<AvailabilityEstimate> page) {
		assertValid(page, Collections.emptyMap());
	}

	protected void assertValid(
		Page<AvailabilityEstimate> page,
		Map<String, Map<String, String>> expectedActions) {

		boolean valid = false;

		java.util.Collection<AvailabilityEstimate> availabilityEstimates =
			page.getItems();

		int size = availabilityEstimates.size();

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
					com.liferay.headless.commerce.admin.site.setting.dto.v1_0.
						AvailabilityEstimate.class)) {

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
		AvailabilityEstimate availabilityEstimate1,
		AvailabilityEstimate availabilityEstimate2) {

		if (availabilityEstimate1 == availabilityEstimate2) {
			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("creator", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						availabilityEstimate1.getCreator(),
						availabilityEstimate2.getCreator())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("dateCreated", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						availabilityEstimate1.getDateCreated(),
						availabilityEstimate2.getDateCreated())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("dateModified", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						availabilityEstimate1.getDateModified(),
						availabilityEstimate2.getDateModified())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						availabilityEstimate1.getExternalReferenceCode(),
						availabilityEstimate2.getExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("groupId", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						availabilityEstimate1.getGroupId(),
						availabilityEstimate2.getGroupId())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("id", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						availabilityEstimate1.getId(),
						availabilityEstimate2.getId())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("permissions", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						availabilityEstimate1.getPermissions(),
						availabilityEstimate2.getPermissions())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("priority", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						availabilityEstimate1.getPriority(),
						availabilityEstimate2.getPriority())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("title", additionalAssertFieldName)) {
				if (!equals(
						(Map)availabilityEstimate1.getTitle(),
						(Map)availabilityEstimate2.getTitle())) {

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

		if (!(_availabilityEstimateResource instanceof EntityModelResource)) {
			throw new UnsupportedOperationException(
				"Resource is not an instance of EntityModelResource");
		}

		EntityModelResource entityModelResource =
			(EntityModelResource)_availabilityEstimateResource;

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
		AvailabilityEstimate availabilityEstimate) {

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
				Date date = availabilityEstimate.getDateCreated();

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

				sb.append(
					_format.format(availabilityEstimate.getDateCreated()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("dateModified")) {
			if (operator.equals("between")) {
				Date date = availabilityEstimate.getDateModified();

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

				sb.append(
					_format.format(availabilityEstimate.getDateModified()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("externalReferenceCode")) {
			Object object = availabilityEstimate.getExternalReferenceCode();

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

		if (entityFieldName.equals("groupId")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("id")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("permissions")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("priority")) {
			sb.append(String.valueOf(availabilityEstimate.getPriority()));

			return sb.toString();
		}

		if (entityFieldName.equals("title")) {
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

	protected AvailabilityEstimate randomAvailabilityEstimate()
		throws Exception {

		return new AvailabilityEstimate() {
			{
				dateCreated = RandomTestUtil.nextDate();
				dateModified = RandomTestUtil.nextDate();
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				groupId = RandomTestUtil.randomLong();
				id = RandomTestUtil.randomLong();
				priority = RandomTestUtil.randomDouble();
			}
		};
	}

	protected AvailabilityEstimate randomIrrelevantAvailabilityEstimate()
		throws Exception {

		AvailabilityEstimate randomIrrelevantAvailabilityEstimate =
			randomAvailabilityEstimate();

		return randomIrrelevantAvailabilityEstimate;
	}

	protected AvailabilityEstimate randomPatchAvailabilityEstimate()
		throws Exception {

		return randomAvailabilityEstimate();
	}

	protected AvailabilityEstimate randomPermissionsAvailabilityEstimate()
		throws Exception {

		AvailabilityEstimate availabilityEstimate =
			randomAvailabilityEstimate();

		com.liferay.portal.kernel.model.Role role = RoleTestUtil.addRole(
			RoleConstants.TYPE_REGULAR);

		availabilityEstimate.setPermissions(
			new Permission[] {
				new Permission() {
					{
						setActionIds(new String[] {"VIEW"});
						setRoleName(role.getName());
					}
				}
			});

		return availabilityEstimate;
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

	protected AvailabilityEstimateResource availabilityEstimateResource;
	protected ImportTaskResource importTaskResource;
	protected com.liferay.portal.kernel.model.Group irrelevantGroup;
	protected AvailabilityEstimateResource
		permissionsAvailabilityEstimateResource;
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
		LogFactoryUtil.getLog(BaseAvailabilityEstimateResourceTestCase.class);

	private static Format _format;

	private com.liferay.portal.kernel.model.User _testCompanyAdminUser;

	@Inject
	private com.liferay.headless.commerce.admin.site.setting.resource.v1_0.
		AvailabilityEstimateResource _availabilityEstimateResource;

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
// LIFERAY-REST-BUILDER-HASH:-1854998644