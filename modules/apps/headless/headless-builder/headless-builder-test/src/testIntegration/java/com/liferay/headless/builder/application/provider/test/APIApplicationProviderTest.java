/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.builder.application.provider.test;

import com.liferay.headless.builder.application.APIApplication;
import com.liferay.headless.builder.application.provider.APIApplicationProvider;
import com.liferay.headless.builder.test.BaseTestCase;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.HTTPTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Alejandro Tardín
 */
@FeatureFlag("LPS-178642")
public class APIApplicationProviderTest extends BaseTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void test() throws Exception {
		HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				"apiApplicationToAPIEndpoints",
				JSONUtil.put(
					JSONUtil.put(
						"description", "description"
					).put(
						"externalReferenceCode", _API_ENDPOINT_ERC
					).put(
						"httpMethod", "get"
					).put(
						"name", "name"
					).put(
						"path", "/path"
					).put(
						"retrieveType",
						APIApplication.Endpoint.RetrieveType.COLLECTION.
							getValue()
					).put(
						"scope",
						APIApplication.Endpoint.Scope.COMPANY.getValue()
					))
			).put(
				"apiApplicationToAPISchemas",
				JSONUtil.put(
					JSONUtil.put(
						"apiSchemaToAPIProperties",
						JSONUtil.put(
							JSONUtil.put(
								"description", "description"
							).put(
								"name", "name"
							).put(
								"objectFieldERC", "APPLICATION_STATUS"
							))
					).put(
						"description", "description"
					).put(
						"externalReferenceCode", _API_SCHEMA_ERC
					).put(
						"mainObjectDefinitionERC", "L_API_APPLICATION"
					).put(
						"name", "name"
					))
			).put(
				"applicationStatus", "unpublished"
			).put(
				"baseURL", "test"
			).put(
				"externalReferenceCode", _API_APPLICATION_ERC
			).put(
				"title", "title"
			).toString(),
			"headless-builder/applications", Http.Method.POST);

		HTTPTestUtil.invokeToJSONObject(
			null,
			StringBundler.concat(
				"headless-builder/schemas/by-external-reference-code/",
				_API_SCHEMA_ERC, "/requestAPISchemaToAPIEndpoints/",
				_API_ENDPOINT_ERC),
			Http.Method.PUT);
		HTTPTestUtil.invokeToJSONObject(
			null,
			StringBundler.concat(
				"headless-builder/schemas/by-external-reference-code/",
				_API_SCHEMA_ERC, "/responseAPISchemaToAPIEndpoints/",
				_API_ENDPOINT_ERC),
			Http.Method.PUT);

		APIApplication apiApplication =
			_apiApplicationProvider.fetchAPIApplication(
				"test", TestPropsValues.getCompanyId());

		Assert.assertEquals("test", apiApplication.getBaseURL());

		List<APIApplication.Schema> schemas = apiApplication.getSchemas();

		APIApplication.Schema schema = schemas.get(0);

		Assert.assertEquals("description", schema.getDescription());
		Assert.assertNotNull(schema.getExternalReferenceCode());
		Assert.assertEquals("name", schema.getName());

		Assert.assertEquals(schemas.toString(), 1, schemas.size());

		List<APIApplication.Endpoint> endpoints = apiApplication.getEndpoints();

		APIApplication.Endpoint endpoint = endpoints.get(0);

		Assert.assertNull(endpoint.getFilter());
		Assert.assertEquals(Http.Method.GET, endpoint.getMethod());
		Assert.assertEquals("/path", endpoint.getPath());
		Assert.assertEquals(schema, endpoint.getRequestSchema());
		Assert.assertEquals(schema, endpoint.getResponseSchema());
		Assert.assertEquals(
			APIApplication.Endpoint.RetrieveType.COLLECTION,
			endpoint.getRetrieveType());
		Assert.assertEquals(
			APIApplication.Endpoint.Scope.COMPANY, endpoint.getScope());

		Assert.assertEquals(endpoints.toString(), 1, endpoints.size());

		List<APIApplication.Property> properties = schema.getProperties();

		APIApplication.Property property = properties.get(0);

		Assert.assertEquals("description", property.getDescription());
		Assert.assertEquals("name", property.getName());
		Assert.assertEquals(
			APIApplication.Property.Type.PICKLIST, property.getType());

		Assert.assertEquals(properties.toString(), 1, properties.size());

		HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				"apiEndpointToAPIFilters",
				JSONUtil.put(
					JSONUtil.put(
						"externalReferenceCode", _API_ENDPOINT_FILTER_ERC
					).put(
						"oDataFilter", "name ne 'testName'"
					))
			).put(
				"externalReferenceCode", _API_ENDPOINT_ERC
			).toString(),
			"headless-builder/endpoints/by-external-reference-code/" +
				_API_ENDPOINT_ERC,
			Http.Method.PATCH);

		apiApplication = _apiApplicationProvider.fetchAPIApplication(
			"test", TestPropsValues.getCompanyId());

		endpoints = apiApplication.getEndpoints();

		endpoint = endpoints.get(0);

		APIApplication.Filter filter = endpoint.getFilter();

		Assert.assertEquals(
			"name ne 'testName'", filter.getODataFilterString());

		HTTPTestUtil.invokeToJSONObject(
			JSONUtil.put(
				"apiEndpointToAPISorts",
				JSONUtil.put(
					JSONUtil.put(
						"externalReferenceCode", _API_ENDPOINT_SORT_ERC
					).put(
						"oDataSort", "name:asc"
					))
			).put(
				"externalReferenceCode", _API_ENDPOINT_ERC
			).toString(),
			"headless-builder/endpoints/by-external-reference-code/" +
				_API_ENDPOINT_ERC,
			Http.Method.PATCH);

		apiApplication = _apiApplicationProvider.fetchAPIApplication(
			"test", TestPropsValues.getCompanyId());

		endpoints = apiApplication.getEndpoints();

		endpoint = endpoints.get(0);

		APIApplication.Sort sort = endpoint.getSort();

		Assert.assertEquals("name:asc", sort.getODataSortString());
	}

	private static final String _API_APPLICATION_ERC =
		RandomTestUtil.randomString();

	private static final String _API_ENDPOINT_ERC =
		RandomTestUtil.randomString();

	private static final String _API_ENDPOINT_FILTER_ERC =
		RandomTestUtil.randomString();

	private static final String _API_ENDPOINT_SORT_ERC =
		RandomTestUtil.randomString();

	private static final String _API_SCHEMA_ERC = RandomTestUtil.randomString();

	@Inject
	private APIApplicationProvider _apiApplicationProvider;

}