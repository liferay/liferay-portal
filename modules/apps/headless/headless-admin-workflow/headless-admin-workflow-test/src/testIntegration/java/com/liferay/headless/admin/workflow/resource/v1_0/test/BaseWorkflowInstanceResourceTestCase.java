/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.workflow.resource.v1_0.test;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.headless.admin.workflow.client.dto.v1_0.WorkflowInstance;
import com.liferay.headless.admin.workflow.client.http.HttpInvoker;
import com.liferay.headless.admin.workflow.client.pagination.Page;
import com.liferay.headless.admin.workflow.client.pagination.Pagination;
import com.liferay.headless.admin.workflow.client.resource.v1_0.WorkflowInstanceResource;
import com.liferay.headless.admin.workflow.client.serdes.v1_0.WorkflowInstanceSerDes;
import com.liferay.headless.batch.engine.client.dto.v1_0.ImportTask;
import com.liferay.headless.batch.engine.client.resource.v1_0.ImportTaskResource;
import com.liferay.oauth2.provider.scope.ScopeChecker;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONArray;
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
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.odata.entity.EntityModel;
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
 * @author Javier Gamarra
 * @generated
 */
@Generated("")
public abstract class BaseWorkflowInstanceResourceTestCase {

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

		_workflowInstanceResource.setContextCompany(testCompany);

		_testCompanyAdminUser = UserTestUtil.getAdminUser(
			testCompany.getCompanyId());

		workflowInstanceResource = WorkflowInstanceResource.builder(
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

		WorkflowInstance workflowInstance1 = randomWorkflowInstance();

		String json = objectMapper.writeValueAsString(workflowInstance1);

		WorkflowInstance workflowInstance2 = WorkflowInstanceSerDes.toDTO(json);

		Assert.assertTrue(equals(workflowInstance1, workflowInstance2));
	}

	@Test
	public void testClientSerDesToJSON() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		WorkflowInstance workflowInstance = randomWorkflowInstance();

		String json1 = objectMapper.writeValueAsString(workflowInstance);
		String json2 = WorkflowInstanceSerDes.toJSON(workflowInstance);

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

		WorkflowInstance workflowInstance = randomWorkflowInstance();

		workflowInstance.setWorkflowDefinitionName(regex);
		workflowInstance.setWorkflowDefinitionVersion(regex);

		String json = WorkflowInstanceSerDes.toJSON(workflowInstance);

		Assert.assertFalse(json.contains(regex));

		workflowInstance = WorkflowInstanceSerDes.toDTO(json);

		Assert.assertEquals(
			regex, workflowInstance.getWorkflowDefinitionName());
		Assert.assertEquals(
			regex, workflowInstance.getWorkflowDefinitionVersion());
	}

	@Test
	public void testDeleteWorkflowInstance() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		WorkflowInstance workflowInstance =
			testDeleteWorkflowInstance_addWorkflowInstance();

		assertHttpResponseStatusCode(
			204,
			workflowInstanceResource.deleteWorkflowInstanceHttpResponse(
				workflowInstance.getId()));

		assertHttpResponseStatusCode(
			404,
			workflowInstanceResource.getWorkflowInstanceHttpResponse(
				workflowInstance.getId()));
		assertHttpResponseStatusCode(
			404, workflowInstanceResource.getWorkflowInstanceHttpResponse(0L));
	}

	protected WorkflowInstance testDeleteWorkflowInstance_addWorkflowInstance()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLDeleteWorkflowInstance() throws Exception {

		// No namespace

		@SuppressWarnings("PMD.UnusedLocalVariable")
		WorkflowInstance workflowInstance1 =
			testGraphQLDeleteWorkflowInstance_addWorkflowInstance();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"deleteWorkflowInstance",
						new HashMap<String, Object>() {
							{
								put(
									"workflowInstanceId",
									workflowInstance1.getId());
							}
						})),
				"JSONObject/data", "Object/deleteWorkflowInstance"));

		JSONArray errorsJSONArray1 = JSONUtil.getValueAsJSONArray(
			invokeGraphQLQuery(
				new GraphQLField(
					"workflowInstance",
					new HashMap<String, Object>() {
						{
							put(
								"workflowInstanceId",
								workflowInstance1.getId());
						}
					},
					getGraphQLFields())),
			"JSONArray/errors");

		Assert.assertTrue(errorsJSONArray1.length() > 0);

		// Using the namespace headlessAdminWorkflow_v1_0

		@SuppressWarnings("PMD.UnusedLocalVariable")
		WorkflowInstance workflowInstance2 =
			testGraphQLDeleteWorkflowInstance_addWorkflowInstance();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"headlessAdminWorkflow_v1_0",
						new GraphQLField(
							"deleteWorkflowInstance",
							new HashMap<String, Object>() {
								{
									put(
										"workflowInstanceId",
										workflowInstance2.getId());
								}
							}))),
				"JSONObject/data", "JSONObject/headlessAdminWorkflow_v1_0",
				"Object/deleteWorkflowInstance"));

		JSONArray errorsJSONArray2 = JSONUtil.getValueAsJSONArray(
			invokeGraphQLQuery(
				new GraphQLField(
					"headlessAdminWorkflow_v1_0",
					new GraphQLField(
						"workflowInstance",
						new HashMap<String, Object>() {
							{
								put(
									"workflowInstanceId",
									workflowInstance2.getId());
							}
						},
						getGraphQLFields()))),
			"JSONArray/errors");

		Assert.assertTrue(errorsJSONArray2.length() > 0);
	}

	protected WorkflowInstance
			testGraphQLDeleteWorkflowInstance_addWorkflowInstance()
		throws Exception {

		return testGraphQLWorkflowInstance_addWorkflowInstance();
	}

	@Test
	public void testDeleteWorkflowInstanceBatch() throws Exception {
		WorkflowInstance workflowInstance1 =
			testDeleteWorkflowInstanceBatch_addWorkflowInstance();

		testDeleteWorkflowInstanceBatch_deleteWorkflowInstance(
			202, null, workflowInstance1.getId());

		assertHttpResponseStatusCode(
			404,
			workflowInstanceResource.getWorkflowInstanceHttpResponse(
				workflowInstance1.getId()));
	}

	protected WorkflowInstance
			testDeleteWorkflowInstanceBatch_addWorkflowInstance()
		throws Exception {

		return testDeleteWorkflowInstance_addWorkflowInstance();
	}

	protected void testDeleteWorkflowInstanceBatch_deleteWorkflowInstance(
			int expectedStatusCode, String externalReferenceCode, Long id)
		throws Exception {

		HttpInvoker.HttpResponse httpResponse =
			workflowInstanceResource.deleteWorkflowInstanceBatchHttpResponse(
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
	public void testGetWorkflowInstance() throws Exception {
		WorkflowInstance postWorkflowInstance =
			testGetWorkflowInstance_addWorkflowInstance();

		WorkflowInstance getWorkflowInstance =
			workflowInstanceResource.getWorkflowInstance(
				postWorkflowInstance.getId());

		assertEquals(postWorkflowInstance, getWorkflowInstance);
		assertValid(getWorkflowInstance);
	}

	@Test
	public void testVulcanCRUDItemDelegateGetItem() throws Exception {
		WorkflowInstance postWorkflowInstance =
			testGetWorkflowInstance_addWorkflowInstance();

		WorkflowInstance getWorkflowInstance =
			workflowInstanceResource.getWorkflowInstance(
				postWorkflowInstance.getId());

		try (VulcanCRUDItemDelegateSafeCloseable<?>
				vulcanCRUDItemDelegateSafeCloseable =
					_vulcanCRUDItemDelegateBuilderRegistry.builder(
						testCompany,
						"com.liferay.headless.admin.workflow.dto.v1_0.WorkflowInstance"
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
				postWorkflowInstance.getId());

			assertEquals(
				getWorkflowInstance,
				WorkflowInstanceSerDes.toDTO(item.toString()));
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

	protected WorkflowInstance testGetWorkflowInstance_addWorkflowInstance()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLGetWorkflowInstance() throws Exception {
		WorkflowInstance workflowInstance =
			testGraphQLGetWorkflowInstance_addWorkflowInstance();

		// No namespace

		Assert.assertTrue(
			equals(
				workflowInstance,
				WorkflowInstanceSerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"workflowInstance",
								new HashMap<String, Object>() {
									{
										put(
											"workflowInstanceId",
											workflowInstance.getId());
									}
								},
								getGraphQLFields())),
						"JSONObject/data", "Object/workflowInstance"))));

		// Using the namespace headlessAdminWorkflow_v1_0

		Assert.assertTrue(
			equals(
				workflowInstance,
				WorkflowInstanceSerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"headlessAdminWorkflow_v1_0",
								new GraphQLField(
									"workflowInstance",
									new HashMap<String, Object>() {
										{
											put(
												"workflowInstanceId",
												workflowInstance.getId());
										}
									},
									getGraphQLFields()))),
						"JSONObject/data",
						"JSONObject/headlessAdminWorkflow_v1_0",
						"Object/workflowInstance"))));
	}

	@Test
	public void testGraphQLGetWorkflowInstanceNotFound() throws Exception {
		Long irrelevantWorkflowInstanceId = RandomTestUtil.randomLong();

		// No namespace

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"workflowInstance",
						new HashMap<String, Object>() {
							{
								put(
									"workflowInstanceId",
									irrelevantWorkflowInstanceId);
							}
						},
						getGraphQLFields())),
				"JSONArray/errors", "Object/0", "JSONObject/extensions",
				"Object/code"));

		// Using the namespace headlessAdminWorkflow_v1_0

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"headlessAdminWorkflow_v1_0",
						new GraphQLField(
							"workflowInstance",
							new HashMap<String, Object>() {
								{
									put(
										"workflowInstanceId",
										irrelevantWorkflowInstanceId);
								}
							},
							getGraphQLFields()))),
				"JSONArray/errors", "Object/0", "JSONObject/extensions",
				"Object/code"));
	}

	protected WorkflowInstance
			testGraphQLGetWorkflowInstance_addWorkflowInstance()
		throws Exception {

		return testGraphQLWorkflowInstance_addWorkflowInstance();
	}

	@Test
	public void testGetWorkflowInstancesPage() throws Exception {
		Page<WorkflowInstance> page =
			workflowInstanceResource.getWorkflowInstancesPage(
				RandomTestUtil.randomString(), null, null,
				Pagination.of(1, 10));

		long totalCount = page.getTotalCount();

		WorkflowInstance workflowInstance1 =
			testGetWorkflowInstancesPage_addWorkflowInstance(
				randomWorkflowInstance());

		WorkflowInstance workflowInstance2 =
			testGetWorkflowInstancesPage_addWorkflowInstance(
				randomWorkflowInstance());

		page = workflowInstanceResource.getWorkflowInstancesPage(
			null, null, null, Pagination.of(1, (int)totalCount + 2));

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			workflowInstance1, (List<WorkflowInstance>)page.getItems());
		assertContains(
			workflowInstance2, (List<WorkflowInstance>)page.getItems());
		assertValid(page, testGetWorkflowInstancesPage_getExpectedActions());

		workflowInstanceResource.deleteWorkflowInstance(
			workflowInstance1.getId());

		workflowInstanceResource.deleteWorkflowInstance(
			workflowInstance2.getId());
	}

	protected Map<String, Map<String, String>>
			testGetWorkflowInstancesPage_getExpectedActions()
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetWorkflowInstancesPageWithPagination() throws Exception {
		Page<WorkflowInstance> workflowInstancesPage =
			workflowInstanceResource.getWorkflowInstancesPage(
				null, null, null, null);

		int totalCount = GetterUtil.getInteger(
			workflowInstancesPage.getTotalCount());

		WorkflowInstance workflowInstance1 =
			testGetWorkflowInstancesPage_addWorkflowInstance(
				randomWorkflowInstance());

		WorkflowInstance workflowInstance2 =
			testGetWorkflowInstancesPage_addWorkflowInstance(
				randomWorkflowInstance());

		WorkflowInstance workflowInstance3 =
			testGetWorkflowInstancesPage_addWorkflowInstance(
				randomWorkflowInstance());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<WorkflowInstance> page1 =
				workflowInstanceResource.getWorkflowInstancesPage(
					null, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
						pageSizeLimit));

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				workflowInstance1, (List<WorkflowInstance>)page1.getItems());

			Page<WorkflowInstance> page2 =
				workflowInstanceResource.getWorkflowInstancesPage(
					null, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
						pageSizeLimit));

			assertContains(
				workflowInstance2, (List<WorkflowInstance>)page2.getItems());

			Page<WorkflowInstance> page3 =
				workflowInstanceResource.getWorkflowInstancesPage(
					null, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
						pageSizeLimit));

			assertContains(
				workflowInstance3, (List<WorkflowInstance>)page3.getItems());
		}
		else {
			Page<WorkflowInstance> page1 =
				workflowInstanceResource.getWorkflowInstancesPage(
					null, null, null, Pagination.of(1, totalCount + 2));

			List<WorkflowInstance> workflowInstances1 =
				(List<WorkflowInstance>)page1.getItems();

			Assert.assertEquals(
				workflowInstances1.toString(), totalCount + 2,
				workflowInstances1.size());

			Page<WorkflowInstance> page2 =
				workflowInstanceResource.getWorkflowInstancesPage(
					null, null, null, Pagination.of(2, totalCount + 2));

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<WorkflowInstance> workflowInstances2 =
				(List<WorkflowInstance>)page2.getItems();

			Assert.assertEquals(
				workflowInstances2.toString(), 1, workflowInstances2.size());

			Page<WorkflowInstance> page3 =
				workflowInstanceResource.getWorkflowInstancesPage(
					null, null, null, Pagination.of(1, (int)totalCount + 3));

			assertContains(
				workflowInstance1, (List<WorkflowInstance>)page3.getItems());
			assertContains(
				workflowInstance2, (List<WorkflowInstance>)page3.getItems());
			assertContains(
				workflowInstance3, (List<WorkflowInstance>)page3.getItems());
		}
	}

	protected WorkflowInstance testGetWorkflowInstancesPage_addWorkflowInstance(
			WorkflowInstance workflowInstance)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testPatchWorkflowInstance() throws Exception {
		WorkflowInstance postWorkflowInstance =
			testPatchWorkflowInstance_addWorkflowInstance();

		WorkflowInstance randomPatchWorkflowInstance =
			randomPatchWorkflowInstance();

		@SuppressWarnings("PMD.UnusedLocalVariable")
		WorkflowInstance patchWorkflowInstance =
			workflowInstanceResource.patchWorkflowInstance(
				postWorkflowInstance.getId(), randomPatchWorkflowInstance);

		WorkflowInstance expectedPatchWorkflowInstance =
			postWorkflowInstance.clone();

		BeanTestUtil.copyProperties(
			randomPatchWorkflowInstance, expectedPatchWorkflowInstance);

		WorkflowInstance getWorkflowInstance =
			workflowInstanceResource.getWorkflowInstance(
				patchWorkflowInstance.getId());

		assertEquals(expectedPatchWorkflowInstance, getWorkflowInstance);
		assertValid(getWorkflowInstance);
	}

	protected WorkflowInstance testPatchWorkflowInstance_addWorkflowInstance()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testPostWorkflowInstanceChangeTransition() throws Exception {
		WorkflowInstance randomWorkflowInstance = randomWorkflowInstance();

		WorkflowInstance postWorkflowInstance =
			testPostWorkflowInstanceChangeTransition_addWorkflowInstance(
				randomWorkflowInstance);

		assertEquals(randomWorkflowInstance, postWorkflowInstance);
		assertValid(postWorkflowInstance);
	}

	protected WorkflowInstance
			testPostWorkflowInstanceChangeTransition_addWorkflowInstance(
				WorkflowInstance workflowInstance)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testPostWorkflowInstanceSubmit() throws Exception {
		WorkflowInstance randomWorkflowInstance = randomWorkflowInstance();

		WorkflowInstance postWorkflowInstance =
			testPostWorkflowInstanceSubmit_addWorkflowInstance(
				randomWorkflowInstance);

		assertEquals(randomWorkflowInstance, postWorkflowInstance);
		assertValid(postWorkflowInstance);
	}

	protected WorkflowInstance
			testPostWorkflowInstanceSubmit_addWorkflowInstance(
				WorkflowInstance workflowInstance)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		WorkflowInstance workflowInstance1 =
			testBatchEngineDeleteImportTask_addWorkflowInstance();

		testBatchEngineDeleteImportTask_deleteWorkflowInstance(
			200, null, workflowInstance1.getId());

		assertHttpResponseStatusCode(
			404,
			workflowInstanceResource.getWorkflowInstanceHttpResponse(
				workflowInstance1.getId()));
	}

	protected WorkflowInstance
			testBatchEngineDeleteImportTask_addWorkflowInstance()
		throws Exception {

		return testDeleteWorkflowInstance_addWorkflowInstance();
	}

	protected void testBatchEngineDeleteImportTask_deleteWorkflowInstance(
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
					"/o/headless-batch-engine/v1.0/import-task/com.liferay.headless.admin.workflow.dto.v1_0.WorkflowInstance");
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

	protected WorkflowInstance testGraphQLWorkflowInstance_addWorkflowInstance()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected void assertContains(
		WorkflowInstance workflowInstance,
		List<WorkflowInstance> workflowInstances) {

		boolean contains = false;

		for (WorkflowInstance item : workflowInstances) {
			if (equals(workflowInstance, item)) {
				contains = true;

				break;
			}
		}

		Assert.assertTrue(
			workflowInstances + " does not contain " + workflowInstance,
			contains);
	}

	protected void assertHttpResponseStatusCode(
		int expectedHttpResponseStatusCode,
		HttpInvoker.HttpResponse actualHttpResponse) {

		Assert.assertEquals(
			expectedHttpResponseStatusCode, actualHttpResponse.getStatusCode());
	}

	protected void assertEquals(
		WorkflowInstance workflowInstance1,
		WorkflowInstance workflowInstance2) {

		Assert.assertTrue(
			workflowInstance1 + " does not equal " + workflowInstance2,
			equals(workflowInstance1, workflowInstance2));
	}

	protected void assertEquals(
		List<WorkflowInstance> workflowInstances1,
		List<WorkflowInstance> workflowInstances2) {

		Assert.assertEquals(
			workflowInstances1.size(), workflowInstances2.size());

		for (int i = 0; i < workflowInstances1.size(); i++) {
			WorkflowInstance workflowInstance1 = workflowInstances1.get(i);
			WorkflowInstance workflowInstance2 = workflowInstances2.get(i);

			assertEquals(workflowInstance1, workflowInstance2);
		}
	}

	protected void assertEqualsIgnoringOrder(
		List<WorkflowInstance> workflowInstances1,
		List<WorkflowInstance> workflowInstances2) {

		Assert.assertEquals(
			workflowInstances1.size(), workflowInstances2.size());

		for (WorkflowInstance workflowInstance1 : workflowInstances1) {
			boolean contains = false;

			for (WorkflowInstance workflowInstance2 : workflowInstances2) {
				if (equals(workflowInstance1, workflowInstance2)) {
					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				workflowInstances2 + " does not contain " + workflowInstance1,
				contains);
		}
	}

	protected void assertValid(WorkflowInstance workflowInstance)
		throws Exception {

		boolean valid = true;

		if (workflowInstance.getDateCreated() == null) {
			valid = false;
		}

		if (workflowInstance.getId() == null) {
			valid = false;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("actions", additionalAssertFieldName)) {
				if (workflowInstance.getActions() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("completed", additionalAssertFieldName)) {
				if (workflowInstance.getCompleted() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("context", additionalAssertFieldName)) {
				if (workflowInstance.getContext() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("currentNodeNames", additionalAssertFieldName)) {
				if (workflowInstance.getCurrentNodeNames() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("dateCompletion", additionalAssertFieldName)) {
				if (workflowInstance.getDateCompletion() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("objectReviewed", additionalAssertFieldName)) {
				if (workflowInstance.getObjectReviewed() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"workflowDefinitionName", additionalAssertFieldName)) {

				if (workflowInstance.getWorkflowDefinitionName() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"workflowDefinitionVersion", additionalAssertFieldName)) {

				if (workflowInstance.getWorkflowDefinitionVersion() == null) {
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

	protected void assertValid(Page<WorkflowInstance> page) {
		assertValid(page, Collections.emptyMap());
	}

	protected void assertValid(
		Page<WorkflowInstance> page,
		Map<String, Map<String, String>> expectedActions) {

		boolean valid = false;

		java.util.Collection<WorkflowInstance> workflowInstances =
			page.getItems();

		int size = workflowInstances.size();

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

		graphQLFields.add(new GraphQLField("id"));

		for (java.lang.reflect.Field field :
				getDeclaredFields(
					com.liferay.headless.admin.workflow.dto.v1_0.
						WorkflowInstance.class)) {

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
		WorkflowInstance workflowInstance1,
		WorkflowInstance workflowInstance2) {

		if (workflowInstance1 == workflowInstance2) {
			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("actions", additionalAssertFieldName)) {
				if (!equals(
						(Map)workflowInstance1.getActions(),
						(Map)workflowInstance2.getActions())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("completed", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						workflowInstance1.getCompleted(),
						workflowInstance2.getCompleted())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("context", additionalAssertFieldName)) {
				if (!equals(
						(Map)workflowInstance1.getContext(),
						(Map)workflowInstance2.getContext())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("currentNodeNames", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						workflowInstance1.getCurrentNodeNames(),
						workflowInstance2.getCurrentNodeNames())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("dateCompletion", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						workflowInstance1.getDateCompletion(),
						workflowInstance2.getDateCompletion())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("dateCreated", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						workflowInstance1.getDateCreated(),
						workflowInstance2.getDateCreated())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("id", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						workflowInstance1.getId(), workflowInstance2.getId())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("objectReviewed", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						workflowInstance1.getObjectReviewed(),
						workflowInstance2.getObjectReviewed())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"workflowDefinitionName", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						workflowInstance1.getWorkflowDefinitionName(),
						workflowInstance2.getWorkflowDefinitionName())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"workflowDefinitionVersion", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						workflowInstance1.getWorkflowDefinitionVersion(),
						workflowInstance2.getWorkflowDefinitionVersion())) {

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

		if (!(_workflowInstanceResource instanceof EntityModelResource)) {
			throw new UnsupportedOperationException(
				"Resource is not an instance of EntityModelResource");
		}

		EntityModelResource entityModelResource =
			(EntityModelResource)_workflowInstanceResource;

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
		WorkflowInstance workflowInstance) {

		StringBundler sb = new StringBundler();

		String entityFieldName = entityField.getName();

		sb.append(entityFieldName);

		sb.append(" ");
		sb.append(operator);
		sb.append(" ");

		if (entityFieldName.equals("actions")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("completed")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("context")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("currentNodeNames")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("dateCompletion")) {
			if (operator.equals("between")) {
				Date date = workflowInstance.getDateCompletion();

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

				sb.append(_format.format(workflowInstance.getDateCompletion()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("dateCreated")) {
			if (operator.equals("between")) {
				Date date = workflowInstance.getDateCreated();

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

				sb.append(_format.format(workflowInstance.getDateCreated()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("id")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("objectReviewed")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("workflowDefinitionName")) {
			Object object = workflowInstance.getWorkflowDefinitionName();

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

		if (entityFieldName.equals("workflowDefinitionVersion")) {
			Object object = workflowInstance.getWorkflowDefinitionVersion();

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

	protected WorkflowInstance randomWorkflowInstance() throws Exception {
		return new WorkflowInstance() {
			{
				completed = RandomTestUtil.randomBoolean();
				dateCompletion = RandomTestUtil.nextDate();
				dateCreated = RandomTestUtil.nextDate();
				id = RandomTestUtil.randomLong();
				workflowDefinitionName = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				workflowDefinitionVersion = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
			}
		};
	}

	protected WorkflowInstance randomIrrelevantWorkflowInstance()
		throws Exception {

		WorkflowInstance randomIrrelevantWorkflowInstance =
			randomWorkflowInstance();

		return randomIrrelevantWorkflowInstance;
	}

	protected WorkflowInstance randomPatchWorkflowInstance() throws Exception {
		return randomWorkflowInstance();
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

	protected WorkflowInstanceResource workflowInstanceResource;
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
		LogFactoryUtil.getLog(BaseWorkflowInstanceResourceTestCase.class);

	private static Format _format;

	private com.liferay.portal.kernel.model.User _testCompanyAdminUser;

	@Inject
	private
		com.liferay.headless.admin.workflow.resource.v1_0.
			WorkflowInstanceResource _workflowInstanceResource;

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
// LIFERAY-REST-BUILDER-HASH:-1582396306