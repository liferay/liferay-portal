/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.channel.resource.v1_0.test;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.headless.commerce.admin.channel.client.dto.v1_0.ShippingMethod;
import com.liferay.headless.commerce.admin.channel.client.http.HttpInvoker;
import com.liferay.headless.commerce.admin.channel.client.pagination.Page;
import com.liferay.headless.commerce.admin.channel.client.pagination.Pagination;
import com.liferay.headless.commerce.admin.channel.client.resource.v1_0.ShippingMethodResource;
import com.liferay.headless.commerce.admin.channel.client.serdes.v1_0.ShippingMethodSerDes;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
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
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.odata.entity.EntityModel;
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
 * @author Andrea Sbarra
 * @generated
 */
@Generated("")
public abstract class BaseShippingMethodResourceTestCase {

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

		_shippingMethodResource.setContextCompany(testCompany);

		_testCompanyAdminUser = UserTestUtil.getAdminUser(
			testCompany.getCompanyId());

		shippingMethodResource = ShippingMethodResource.builder(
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

		ShippingMethod shippingMethod1 = randomShippingMethod();

		String json = objectMapper.writeValueAsString(shippingMethod1);

		ShippingMethod shippingMethod2 = ShippingMethodSerDes.toDTO(json);

		Assert.assertTrue(equals(shippingMethod1, shippingMethod2));
	}

	@Test
	public void testClientSerDesToJSON() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		ShippingMethod shippingMethod = randomShippingMethod();

		String json1 = objectMapper.writeValueAsString(shippingMethod);
		String json2 = ShippingMethodSerDes.toJSON(shippingMethod);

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

		ShippingMethod shippingMethod = randomShippingMethod();

		shippingMethod.setEngineKey(regex);
		shippingMethod.setExternalReferenceCode(regex);
		shippingMethod.setTrackingURL(regex);

		String json = ShippingMethodSerDes.toJSON(shippingMethod);

		Assert.assertFalse(json.contains(regex));

		shippingMethod = ShippingMethodSerDes.toDTO(json);

		Assert.assertEquals(regex, shippingMethod.getEngineKey());
		Assert.assertEquals(regex, shippingMethod.getExternalReferenceCode());
		Assert.assertEquals(regex, shippingMethod.getTrackingURL());
	}

	@Test
	public void testGetChannelByExternalReferenceCodeShippingMethodsPage()
		throws Exception {

		String externalReferenceCode =
			testGetChannelByExternalReferenceCodeShippingMethodsPage_getExternalReferenceCode();
		String irrelevantExternalReferenceCode =
			testGetChannelByExternalReferenceCodeShippingMethodsPage_getIrrelevantExternalReferenceCode();

		Page<ShippingMethod> page =
			shippingMethodResource.
				getChannelByExternalReferenceCodeShippingMethodsPage(
					externalReferenceCode, Pagination.of(1, 10));

		long totalCount = page.getTotalCount();

		if (irrelevantExternalReferenceCode != null) {
			ShippingMethod irrelevantShippingMethod =
				testGetChannelByExternalReferenceCodeShippingMethodsPage_addShippingMethod(
					irrelevantExternalReferenceCode,
					randomIrrelevantShippingMethod());

			page =
				shippingMethodResource.
					getChannelByExternalReferenceCodeShippingMethodsPage(
						irrelevantExternalReferenceCode,
						Pagination.of(1, (int)totalCount + 1));

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantShippingMethod,
				(List<ShippingMethod>)page.getItems());
			assertValid(
				page,
				testGetChannelByExternalReferenceCodeShippingMethodsPage_getExpectedActions(
					irrelevantExternalReferenceCode));
		}

		ShippingMethod shippingMethod1 =
			testGetChannelByExternalReferenceCodeShippingMethodsPage_addShippingMethod(
				externalReferenceCode, randomShippingMethod());

		ShippingMethod shippingMethod2 =
			testGetChannelByExternalReferenceCodeShippingMethodsPage_addShippingMethod(
				externalReferenceCode, randomShippingMethod());

		page =
			shippingMethodResource.
				getChannelByExternalReferenceCodeShippingMethodsPage(
					externalReferenceCode,
					Pagination.of(1, (int)totalCount + 2));

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(shippingMethod1, (List<ShippingMethod>)page.getItems());
		assertContains(shippingMethod2, (List<ShippingMethod>)page.getItems());
		assertValid(
			page,
			testGetChannelByExternalReferenceCodeShippingMethodsPage_getExpectedActions(
				externalReferenceCode));
	}

	protected Map<String, Map<String, String>>
			testGetChannelByExternalReferenceCodeShippingMethodsPage_getExpectedActions(
				String externalReferenceCode)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetChannelByExternalReferenceCodeShippingMethodsPageWithPagination()
		throws Exception {

		String externalReferenceCode =
			testGetChannelByExternalReferenceCodeShippingMethodsPage_getExternalReferenceCode();

		Page<ShippingMethod> shippingMethodsPage =
			shippingMethodResource.
				getChannelByExternalReferenceCodeShippingMethodsPage(
					externalReferenceCode, null);

		int totalCount = GetterUtil.getInteger(
			shippingMethodsPage.getTotalCount());

		ShippingMethod shippingMethod1 =
			testGetChannelByExternalReferenceCodeShippingMethodsPage_addShippingMethod(
				externalReferenceCode, randomShippingMethod());

		ShippingMethod shippingMethod2 =
			testGetChannelByExternalReferenceCodeShippingMethodsPage_addShippingMethod(
				externalReferenceCode, randomShippingMethod());

		ShippingMethod shippingMethod3 =
			testGetChannelByExternalReferenceCodeShippingMethodsPage_addShippingMethod(
				externalReferenceCode, randomShippingMethod());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<ShippingMethod> page1 =
				shippingMethodResource.
					getChannelByExternalReferenceCodeShippingMethodsPage(
						externalReferenceCode,
						Pagination.of(
							(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
							pageSizeLimit));

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				shippingMethod1, (List<ShippingMethod>)page1.getItems());

			Page<ShippingMethod> page2 =
				shippingMethodResource.
					getChannelByExternalReferenceCodeShippingMethodsPage(
						externalReferenceCode,
						Pagination.of(
							(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
							pageSizeLimit));

			assertContains(
				shippingMethod2, (List<ShippingMethod>)page2.getItems());

			Page<ShippingMethod> page3 =
				shippingMethodResource.
					getChannelByExternalReferenceCodeShippingMethodsPage(
						externalReferenceCode,
						Pagination.of(
							(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
							pageSizeLimit));

			assertContains(
				shippingMethod3, (List<ShippingMethod>)page3.getItems());
		}
		else {
			Page<ShippingMethod> page1 =
				shippingMethodResource.
					getChannelByExternalReferenceCodeShippingMethodsPage(
						externalReferenceCode,
						Pagination.of(1, totalCount + 2));

			List<ShippingMethod> shippingMethods1 =
				(List<ShippingMethod>)page1.getItems();

			Assert.assertEquals(
				shippingMethods1.toString(), totalCount + 2,
				shippingMethods1.size());

			Page<ShippingMethod> page2 =
				shippingMethodResource.
					getChannelByExternalReferenceCodeShippingMethodsPage(
						externalReferenceCode,
						Pagination.of(2, totalCount + 2));

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<ShippingMethod> shippingMethods2 =
				(List<ShippingMethod>)page2.getItems();

			Assert.assertEquals(
				shippingMethods2.toString(), 1, shippingMethods2.size());

			Page<ShippingMethod> page3 =
				shippingMethodResource.
					getChannelByExternalReferenceCodeShippingMethodsPage(
						externalReferenceCode,
						Pagination.of(1, (int)totalCount + 3));

			assertContains(
				shippingMethod1, (List<ShippingMethod>)page3.getItems());
			assertContains(
				shippingMethod2, (List<ShippingMethod>)page3.getItems());
			assertContains(
				shippingMethod3, (List<ShippingMethod>)page3.getItems());
		}
	}

	protected ShippingMethod
			testGetChannelByExternalReferenceCodeShippingMethodsPage_addShippingMethod(
				String externalReferenceCode, ShippingMethod shippingMethod)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected String
			testGetChannelByExternalReferenceCodeShippingMethodsPage_getExternalReferenceCode()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected String
			testGetChannelByExternalReferenceCodeShippingMethodsPage_getIrrelevantExternalReferenceCode()
		throws Exception {

		return null;
	}

	@Test
	public void testGraphQLGetChannelByExternalReferenceCodeShippingMethodsPage()
		throws Exception {

		String externalReferenceCode =
			testGetChannelByExternalReferenceCodeShippingMethodsPage_getExternalReferenceCode();

		GraphQLField graphQLField =
			testGraphQLGetChannelByExternalReferenceCodeShippingMethodsPageChannelShippingMethod_getGraphQLField(
				externalReferenceCode);

		// No namespace

		JSONObject channelByExternalReferenceCodeShippingMethodsJSONObject =
			JSONUtil.getValueAsJSONObject(
				invokeGraphQLQuery(graphQLField), "JSONObject/data",
				"JSONObject/channelByExternalReferenceCodeShippingMethods");

		long totalCount =
			channelByExternalReferenceCodeShippingMethodsJSONObject.getLong(
				"totalCount");

		ShippingMethod shippingMethod1 =
			testGraphQLGetChannelByExternalReferenceCodeShippingMethodsPageChannelShippingMethod_addShippingMethod(
				externalReferenceCode, randomShippingMethod());

		ShippingMethod shippingMethod2 =
			testGraphQLGetChannelByExternalReferenceCodeShippingMethodsPageChannelShippingMethod_addShippingMethod(
				externalReferenceCode, randomShippingMethod());

		channelByExternalReferenceCodeShippingMethodsJSONObject =
			JSONUtil.getValueAsJSONObject(
				invokeGraphQLQuery(graphQLField), "JSONObject/data",
				"JSONObject/channelByExternalReferenceCodeShippingMethods");

		Assert.assertEquals(
			totalCount + 2,
			channelByExternalReferenceCodeShippingMethodsJSONObject.getLong(
				"totalCount"));

		assertContains(
			shippingMethod1,
			Arrays.asList(
				ShippingMethodSerDes.toDTOs(
					channelByExternalReferenceCodeShippingMethodsJSONObject.
						getString("items"))));
		assertContains(
			shippingMethod2,
			Arrays.asList(
				ShippingMethodSerDes.toDTOs(
					channelByExternalReferenceCodeShippingMethodsJSONObject.
						getString("items"))));

		// Using the namespace headlessCommerceAdminChannel_v1_0

		channelByExternalReferenceCodeShippingMethodsJSONObject =
			JSONUtil.getValueAsJSONObject(
				invokeGraphQLQuery(
					new GraphQLField(
						"headlessCommerceAdminChannel_v1_0", graphQLField)),
				"JSONObject/data",
				"JSONObject/headlessCommerceAdminChannel_v1_0",
				"JSONObject/channelByExternalReferenceCodeShippingMethods");

		Assert.assertEquals(
			totalCount + 2,
			channelByExternalReferenceCodeShippingMethodsJSONObject.getLong(
				"totalCount"));

		assertContains(
			shippingMethod1,
			Arrays.asList(
				ShippingMethodSerDes.toDTOs(
					channelByExternalReferenceCodeShippingMethodsJSONObject.
						getString("items"))));
		assertContains(
			shippingMethod2,
			Arrays.asList(
				ShippingMethodSerDes.toDTOs(
					channelByExternalReferenceCodeShippingMethodsJSONObject.
						getString("items"))));
	}

	protected GraphQLField
			testGraphQLGetChannelByExternalReferenceCodeShippingMethodsPageChannelShippingMethod_getGraphQLField(
				String externalReferenceCode)
		throws Exception {

		return new GraphQLField(
			"channelByExternalReferenceCodeShippingMethods",
			new HashMap<String, Object>() {
				{
					put(
						"externalReferenceCode",
						"\"" + externalReferenceCode + "\"");
					put("page", 1);
					put("pageSize", 10);
				}
			},
			new GraphQLField("items", getGraphQLFields()),
			new GraphQLField("page"), new GraphQLField("totalCount"));
	}

	protected ShippingMethod
			testGraphQLGetChannelByExternalReferenceCodeShippingMethodsPageChannelShippingMethod_addShippingMethod(
				String externalReferenceCode, ShippingMethod shippingMethod)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGetChannelShippingMethodsPage() throws Exception {
		Long channelId = testGetChannelShippingMethodsPage_getChannelId();
		Long irrelevantChannelId =
			testGetChannelShippingMethodsPage_getIrrelevantChannelId();

		Page<ShippingMethod> page =
			shippingMethodResource.getChannelShippingMethodsPage(
				channelId, Pagination.of(1, 10));

		long totalCount = page.getTotalCount();

		if (irrelevantChannelId != null) {
			ShippingMethod irrelevantShippingMethod =
				testGetChannelShippingMethodsPage_addShippingMethod(
					irrelevantChannelId, randomIrrelevantShippingMethod());

			page = shippingMethodResource.getChannelShippingMethodsPage(
				irrelevantChannelId, Pagination.of(1, (int)totalCount + 1));

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantShippingMethod,
				(List<ShippingMethod>)page.getItems());
			assertValid(
				page,
				testGetChannelShippingMethodsPage_getExpectedActions(
					irrelevantChannelId));
		}

		ShippingMethod shippingMethod1 =
			testGetChannelShippingMethodsPage_addShippingMethod(
				channelId, randomShippingMethod());

		ShippingMethod shippingMethod2 =
			testGetChannelShippingMethodsPage_addShippingMethod(
				channelId, randomShippingMethod());

		page = shippingMethodResource.getChannelShippingMethodsPage(
			channelId, Pagination.of(1, (int)totalCount + 2));

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(shippingMethod1, (List<ShippingMethod>)page.getItems());
		assertContains(shippingMethod2, (List<ShippingMethod>)page.getItems());
		assertValid(
			page,
			testGetChannelShippingMethodsPage_getExpectedActions(channelId));
	}

	protected Map<String, Map<String, String>>
			testGetChannelShippingMethodsPage_getExpectedActions(Long channelId)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		Map createBatchAction = new HashMap<>();
		createBatchAction.put("method", "POST");
		createBatchAction.put(
			"href",
			("http://localhost:" + PortalUtil.getPortalServerPort(false) +
				"/o/headless-commerce-admin-channel/v1.0/channels/{channelId}/shipping-methods/batch").
					replace("{channelId}", String.valueOf(channelId)));

		expectedActions.put("createBatch", createBatchAction);

		return expectedActions;
	}

	@Test
	public void testGetChannelShippingMethodsPageWithPagination()
		throws Exception {

		Long channelId = testGetChannelShippingMethodsPage_getChannelId();

		Page<ShippingMethod> shippingMethodsPage =
			shippingMethodResource.getChannelShippingMethodsPage(
				channelId, null);

		int totalCount = GetterUtil.getInteger(
			shippingMethodsPage.getTotalCount());

		ShippingMethod shippingMethod1 =
			testGetChannelShippingMethodsPage_addShippingMethod(
				channelId, randomShippingMethod());

		ShippingMethod shippingMethod2 =
			testGetChannelShippingMethodsPage_addShippingMethod(
				channelId, randomShippingMethod());

		ShippingMethod shippingMethod3 =
			testGetChannelShippingMethodsPage_addShippingMethod(
				channelId, randomShippingMethod());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<ShippingMethod> page1 =
				shippingMethodResource.getChannelShippingMethodsPage(
					channelId,
					Pagination.of(
						(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
						pageSizeLimit));

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				shippingMethod1, (List<ShippingMethod>)page1.getItems());

			Page<ShippingMethod> page2 =
				shippingMethodResource.getChannelShippingMethodsPage(
					channelId,
					Pagination.of(
						(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
						pageSizeLimit));

			assertContains(
				shippingMethod2, (List<ShippingMethod>)page2.getItems());

			Page<ShippingMethod> page3 =
				shippingMethodResource.getChannelShippingMethodsPage(
					channelId,
					Pagination.of(
						(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
						pageSizeLimit));

			assertContains(
				shippingMethod3, (List<ShippingMethod>)page3.getItems());
		}
		else {
			Page<ShippingMethod> page1 =
				shippingMethodResource.getChannelShippingMethodsPage(
					channelId, Pagination.of(1, totalCount + 2));

			List<ShippingMethod> shippingMethods1 =
				(List<ShippingMethod>)page1.getItems();

			Assert.assertEquals(
				shippingMethods1.toString(), totalCount + 2,
				shippingMethods1.size());

			Page<ShippingMethod> page2 =
				shippingMethodResource.getChannelShippingMethodsPage(
					channelId, Pagination.of(2, totalCount + 2));

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<ShippingMethod> shippingMethods2 =
				(List<ShippingMethod>)page2.getItems();

			Assert.assertEquals(
				shippingMethods2.toString(), 1, shippingMethods2.size());

			Page<ShippingMethod> page3 =
				shippingMethodResource.getChannelShippingMethodsPage(
					channelId, Pagination.of(1, (int)totalCount + 3));

			assertContains(
				shippingMethod1, (List<ShippingMethod>)page3.getItems());
			assertContains(
				shippingMethod2, (List<ShippingMethod>)page3.getItems());
			assertContains(
				shippingMethod3, (List<ShippingMethod>)page3.getItems());
		}
	}

	protected ShippingMethod
			testGetChannelShippingMethodsPage_addShippingMethod(
				Long channelId, ShippingMethod shippingMethod)
		throws Exception {

		return shippingMethodResource.postChannelShippingMethod(
			channelId, shippingMethod);
	}

	protected Long testGetChannelShippingMethodsPage_getChannelId()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected Long testGetChannelShippingMethodsPage_getIrrelevantChannelId()
		throws Exception {

		return null;
	}

	@Test
	public void testGraphQLGetChannelShippingMethodsPage() throws Exception {
		Long channelId = testGetChannelShippingMethodsPage_getChannelId();

		GraphQLField graphQLField =
			testGraphQLGetChannelShippingMethodsPageChannelShippingMethod_getGraphQLField(
				channelId);

		// No namespace

		JSONObject channelShippingMethodsJSONObject =
			JSONUtil.getValueAsJSONObject(
				invokeGraphQLQuery(graphQLField), "JSONObject/data",
				"JSONObject/channelShippingMethods");

		long totalCount = channelShippingMethodsJSONObject.getLong(
			"totalCount");

		ShippingMethod shippingMethod1 =
			testGraphQLChannelShippingMethod_addShippingMethod(
				channelId, randomShippingMethod());

		ShippingMethod shippingMethod2 =
			testGraphQLChannelShippingMethod_addShippingMethod(
				channelId, randomShippingMethod());

		channelShippingMethodsJSONObject = JSONUtil.getValueAsJSONObject(
			invokeGraphQLQuery(graphQLField), "JSONObject/data",
			"JSONObject/channelShippingMethods");

		Assert.assertEquals(
			totalCount + 2,
			channelShippingMethodsJSONObject.getLong("totalCount"));

		assertContains(
			shippingMethod1,
			Arrays.asList(
				ShippingMethodSerDes.toDTOs(
					channelShippingMethodsJSONObject.getString("items"))));
		assertContains(
			shippingMethod2,
			Arrays.asList(
				ShippingMethodSerDes.toDTOs(
					channelShippingMethodsJSONObject.getString("items"))));

		// Using the namespace headlessCommerceAdminChannel_v1_0

		channelShippingMethodsJSONObject = JSONUtil.getValueAsJSONObject(
			invokeGraphQLQuery(
				new GraphQLField(
					"headlessCommerceAdminChannel_v1_0", graphQLField)),
			"JSONObject/data", "JSONObject/headlessCommerceAdminChannel_v1_0",
			"JSONObject/channelShippingMethods");

		Assert.assertEquals(
			totalCount + 2,
			channelShippingMethodsJSONObject.getLong("totalCount"));

		assertContains(
			shippingMethod1,
			Arrays.asList(
				ShippingMethodSerDes.toDTOs(
					channelShippingMethodsJSONObject.getString("items"))));
		assertContains(
			shippingMethod2,
			Arrays.asList(
				ShippingMethodSerDes.toDTOs(
					channelShippingMethodsJSONObject.getString("items"))));
	}

	protected GraphQLField
			testGraphQLGetChannelShippingMethodsPageChannelShippingMethod_getGraphQLField(
				Long channelId)
		throws Exception {

		return new GraphQLField(
			"channelShippingMethods",
			new HashMap<String, Object>() {
				{
					put("channelId", channelId);
					put("page", 1);
					put("pageSize", 10);
				}
			},
			new GraphQLField("items", getGraphQLFields()),
			new GraphQLField("page"), new GraphQLField("totalCount"));
	}

	@Test
	public void testGetShippingMethodByExternalReferenceCode()
		throws Exception {

		ShippingMethod postShippingMethod =
			testGetShippingMethodByExternalReferenceCode_addShippingMethod();

		ShippingMethod getShippingMethod =
			shippingMethodResource.getShippingMethodByExternalReferenceCode(
				postShippingMethod.getExternalReferenceCode());

		assertEquals(postShippingMethod, getShippingMethod);
		assertValid(getShippingMethod);
	}

	protected ShippingMethod
			testGetShippingMethodByExternalReferenceCode_addShippingMethod()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLGetShippingMethodByExternalReferenceCode()
		throws Exception {

		ShippingMethod shippingMethod =
			testGraphQLGetShippingMethodByExternalReferenceCode_addShippingMethod();

		// No namespace

		Assert.assertTrue(
			equals(
				shippingMethod,
				ShippingMethodSerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"shippingMethodByExternalReferenceCode",
								new HashMap<String, Object>() {
									{
										put(
											"externalReferenceCode",
											"\"" +
												shippingMethod.
													getExternalReferenceCode() +
														"\"");
									}
								},
								getGraphQLFields())),
						"JSONObject/data",
						"Object/shippingMethodByExternalReferenceCode"))));

		// Using the namespace headlessCommerceAdminChannel_v1_0

		Assert.assertTrue(
			equals(
				shippingMethod,
				ShippingMethodSerDes.toDTO(
					JSONUtil.getValueAsString(
						invokeGraphQLQuery(
							new GraphQLField(
								"headlessCommerceAdminChannel_v1_0",
								new GraphQLField(
									"shippingMethodByExternalReferenceCode",
									new HashMap<String, Object>() {
										{
											put(
												"externalReferenceCode",
												"\"" +
													shippingMethod.
														getExternalReferenceCode() +
															"\"");
										}
									},
									getGraphQLFields()))),
						"JSONObject/data",
						"JSONObject/headlessCommerceAdminChannel_v1_0",
						"Object/shippingMethodByExternalReferenceCode"))));
	}

	@Test
	public void testGraphQLGetShippingMethodByExternalReferenceCodeNotFound()
		throws Exception {

		String irrelevantExternalReferenceCode =
			"\"" + RandomTestUtil.randomString() + "\"";

		// No namespace

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"shippingMethodByExternalReferenceCode",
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

		// Using the namespace headlessCommerceAdminChannel_v1_0

		Assert.assertEquals(
			"Not Found",
			JSONUtil.getValueAsString(
				invokeGraphQLQuery(
					new GraphQLField(
						"headlessCommerceAdminChannel_v1_0",
						new GraphQLField(
							"shippingMethodByExternalReferenceCode",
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

	protected ShippingMethod
			testGraphQLGetShippingMethodByExternalReferenceCode_addShippingMethod()
		throws Exception {

		return testGraphQLShippingMethod_addShippingMethod();
	}

	@Test
	public void testPatchShippingMethodByExternalReferenceCode()
		throws Exception {

		ShippingMethod postShippingMethod =
			testPatchShippingMethodByExternalReferenceCode_addShippingMethod();

		ShippingMethod randomPatchShippingMethod = randomPatchShippingMethod();

		@SuppressWarnings("PMD.UnusedLocalVariable")
		ShippingMethod patchShippingMethod =
			shippingMethodResource.patchShippingMethodByExternalReferenceCode(
				postShippingMethod.getExternalReferenceCode(),
				randomPatchShippingMethod);

		ShippingMethod expectedPatchShippingMethod = postShippingMethod.clone();

		BeanTestUtil.copyProperties(
			randomPatchShippingMethod, expectedPatchShippingMethod);

		ShippingMethod getShippingMethod =
			shippingMethodResource.getShippingMethodByExternalReferenceCode(
				patchShippingMethod.getExternalReferenceCode());

		assertEquals(expectedPatchShippingMethod, getShippingMethod);
		assertValid(getShippingMethod);
	}

	protected ShippingMethod
			testPatchShippingMethodByExternalReferenceCode_addShippingMethod()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testPostChannelByExternalReferenceCodeShippingMethod()
		throws Exception {

		ShippingMethod randomShippingMethod = randomShippingMethod();

		ShippingMethod postShippingMethod =
			testPostChannelByExternalReferenceCodeShippingMethod_addShippingMethod(
				randomShippingMethod);

		assertEquals(randomShippingMethod, postShippingMethod);
		assertValid(postShippingMethod);
	}

	protected ShippingMethod
			testPostChannelByExternalReferenceCodeShippingMethod_addShippingMethod(
				ShippingMethod shippingMethod)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLPostChannelByExternalReferenceCodeShippingMethod()
		throws Exception {

		ShippingMethod randomShippingMethod = randomShippingMethod();

		ShippingMethod shippingMethod =
			testGraphQLChannelShippingMethod_addShippingMethod(
				testGraphQLPostChannelByExternalReferenceCodeShippingMethod_getChannelId(),
				randomShippingMethod);

		Assert.assertTrue(equals(randomShippingMethod, shippingMethod));
	}

	protected Long
			testGraphQLPostChannelByExternalReferenceCodeShippingMethod_getChannelId()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testPostChannelShippingMethod() throws Exception {
		ShippingMethod randomShippingMethod = randomShippingMethod();

		ShippingMethod postShippingMethod =
			testPostChannelShippingMethod_addShippingMethod(
				randomShippingMethod);

		assertEquals(randomShippingMethod, postShippingMethod);
		assertValid(postShippingMethod);
	}

	protected ShippingMethod testPostChannelShippingMethod_addShippingMethod(
			ShippingMethod shippingMethod)
		throws Exception {

		return shippingMethodResource.postChannelShippingMethod(
			testGetChannelShippingMethodsPage_getChannelId(), shippingMethod);
	}

	@Test
	public void testGraphQLPostChannelShippingMethod() throws Exception {
		ShippingMethod randomShippingMethod = randomShippingMethod();

		ShippingMethod shippingMethod =
			testGraphQLChannelShippingMethod_addShippingMethod(
				testGraphQLPostChannelShippingMethod_getChannelId(),
				randomShippingMethod);

		Assert.assertTrue(equals(randomShippingMethod, shippingMethod));
	}

	protected Long testGraphQLPostChannelShippingMethod_getChannelId()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		Assert.assertTrue(true);
	}

	protected ShippingMethod
			testGraphQLChannelShippingMethod_addShippingMethod()
		throws Exception {

		return testGraphQLChannelShippingMethod_addShippingMethod(
			testGraphQLChannelShippingMethod_getChannelId(),
			randomShippingMethod());
	}

	protected Long testGraphQLChannelShippingMethod_getChannelId()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected ShippingMethod testGraphQLChannelShippingMethod_addShippingMethod(
			Long channelId, ShippingMethod shippingMethod)
		throws Exception {

		JSONDeserializer<ShippingMethod> jsonDeserializer =
			JSONFactoryUtil.createJSONDeserializer();

		StringBuilder sb = new StringBuilder("{");

		for (java.lang.reflect.Field field :
				getDeclaredFields(ShippingMethod.class)) {

			if (getGraphQLValue(field.get(shippingMethod)) != null) {
				if (sb.length() > 1) {
					sb.append(", ");
				}

				sb.append(field.getName());
				sb.append(": ");
				sb.append(getGraphQLValue(field.get(shippingMethod)));
			}
		}

		sb.append("}");

		List<GraphQLField> graphQLFields = getGraphQLFields();

		return jsonDeserializer.deserialize(
			JSONUtil.getValueAsString(
				invokeGraphQLMutation(
					new GraphQLField(
						"createChannelShippingMethod",
						new HashMap<String, Object>() {
							{
								put("channelId", channelId);
								put("shippingMethod", sb.toString());
							}
						},
						graphQLFields)),
				"JSONObject/data", "JSONObject/createChannelShippingMethod"),
			ShippingMethod.class);
	}

	protected ShippingMethod testGraphQLShippingMethod_addShippingMethod()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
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
		ShippingMethod shippingMethod, List<ShippingMethod> shippingMethods) {

		boolean contains = false;

		for (ShippingMethod item : shippingMethods) {
			if (equals(shippingMethod, item)) {
				contains = true;

				break;
			}
		}

		Assert.assertTrue(
			shippingMethods + " does not contain " + shippingMethod, contains);
	}

	protected void assertHttpResponseStatusCode(
		int expectedHttpResponseStatusCode,
		HttpInvoker.HttpResponse actualHttpResponse) {

		Assert.assertEquals(
			expectedHttpResponseStatusCode, actualHttpResponse.getStatusCode());
	}

	protected void assertEquals(
		ShippingMethod shippingMethod1, ShippingMethod shippingMethod2) {

		Assert.assertTrue(
			shippingMethod1 + " does not equal " + shippingMethod2,
			equals(shippingMethod1, shippingMethod2));
	}

	protected void assertEquals(
		List<ShippingMethod> shippingMethods1,
		List<ShippingMethod> shippingMethods2) {

		Assert.assertEquals(shippingMethods1.size(), shippingMethods2.size());

		for (int i = 0; i < shippingMethods1.size(); i++) {
			ShippingMethod shippingMethod1 = shippingMethods1.get(i);
			ShippingMethod shippingMethod2 = shippingMethods2.get(i);

			assertEquals(shippingMethod1, shippingMethod2);
		}
	}

	protected void assertEqualsIgnoringOrder(
		List<ShippingMethod> shippingMethods1,
		List<ShippingMethod> shippingMethods2) {

		Assert.assertEquals(shippingMethods1.size(), shippingMethods2.size());

		for (ShippingMethod shippingMethod1 : shippingMethods1) {
			boolean contains = false;

			for (ShippingMethod shippingMethod2 : shippingMethods2) {
				if (equals(shippingMethod1, shippingMethod2)) {
					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				shippingMethods2 + " does not contain " + shippingMethod1,
				contains);
		}
	}

	protected void assertValid(ShippingMethod shippingMethod) throws Exception {
		boolean valid = true;

		if (shippingMethod.getId() == null) {
			valid = false;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("active", additionalAssertFieldName)) {
				if (shippingMethod.getActive() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("description", additionalAssertFieldName)) {
				if (shippingMethod.getDescription() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("engineKey", additionalAssertFieldName)) {
				if (shippingMethod.getEngineKey() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (shippingMethod.getExternalReferenceCode() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("name", additionalAssertFieldName)) {
				if (shippingMethod.getName() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("priority", additionalAssertFieldName)) {
				if (shippingMethod.getPriority() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("shippingOptions", additionalAssertFieldName)) {
				if (shippingMethod.getShippingOptions() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("trackingURL", additionalAssertFieldName)) {
				if (shippingMethod.getTrackingURL() == null) {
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

	protected void assertValid(Page<ShippingMethod> page) {
		assertValid(page, Collections.emptyMap());
	}

	protected void assertValid(
		Page<ShippingMethod> page,
		Map<String, Map<String, String>> expectedActions) {

		boolean valid = false;

		java.util.Collection<ShippingMethod> shippingMethods = page.getItems();

		int size = shippingMethods.size();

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
					com.liferay.headless.commerce.admin.channel.dto.v1_0.
						ShippingMethod.class)) {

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
		ShippingMethod shippingMethod1, ShippingMethod shippingMethod2) {

		if (shippingMethod1 == shippingMethod2) {
			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("active", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						shippingMethod1.getActive(),
						shippingMethod2.getActive())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("description", additionalAssertFieldName)) {
				if (!equals(
						(Map)shippingMethod1.getDescription(),
						(Map)shippingMethod2.getDescription())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("engineKey", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						shippingMethod1.getEngineKey(),
						shippingMethod2.getEngineKey())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						shippingMethod1.getExternalReferenceCode(),
						shippingMethod2.getExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("id", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						shippingMethod1.getId(), shippingMethod2.getId())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("name", additionalAssertFieldName)) {
				if (!equals(
						(Map)shippingMethod1.getName(),
						(Map)shippingMethod2.getName())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("priority", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						shippingMethod1.getPriority(),
						shippingMethod2.getPriority())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("shippingOptions", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						shippingMethod1.getShippingOptions(),
						shippingMethod2.getShippingOptions())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("trackingURL", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						shippingMethod1.getTrackingURL(),
						shippingMethod2.getTrackingURL())) {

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

		if (!(_shippingMethodResource instanceof EntityModelResource)) {
			throw new UnsupportedOperationException(
				"Resource is not an instance of EntityModelResource");
		}

		EntityModelResource entityModelResource =
			(EntityModelResource)_shippingMethodResource;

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
		ShippingMethod shippingMethod) {

		StringBundler sb = new StringBundler();

		String entityFieldName = entityField.getName();

		sb.append(entityFieldName);

		sb.append(" ");
		sb.append(operator);
		sb.append(" ");

		if (entityFieldName.equals("active")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("description")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("engineKey")) {
			Object object = shippingMethod.getEngineKey();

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

		if (entityFieldName.equals("externalReferenceCode")) {
			Object object = shippingMethod.getExternalReferenceCode();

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
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("priority")) {
			sb.append(String.valueOf(shippingMethod.getPriority()));

			return sb.toString();
		}

		if (entityFieldName.equals("shippingOptions")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("trackingURL")) {
			Object object = shippingMethod.getTrackingURL();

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

	protected ShippingMethod randomShippingMethod() throws Exception {
		return new ShippingMethod() {
			{
				active = RandomTestUtil.randomBoolean();
				engineKey = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				id = RandomTestUtil.randomLong();
				priority = RandomTestUtil.randomDouble();
				trackingURL = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
			}
		};
	}

	protected ShippingMethod randomIrrelevantShippingMethod() throws Exception {
		ShippingMethod randomIrrelevantShippingMethod = randomShippingMethod();

		return randomIrrelevantShippingMethod;
	}

	protected ShippingMethod randomPatchShippingMethod() throws Exception {
		return randomShippingMethod();
	}

	protected ShippingMethodResource shippingMethodResource;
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
		LogFactoryUtil.getLog(BaseShippingMethodResourceTestCase.class);

	private static Format _format;

	private com.liferay.portal.kernel.model.User _testCompanyAdminUser;

	@Inject
	private com.liferay.headless.commerce.admin.channel.resource.v1_0.
		ShippingMethodResource _shippingMethodResource;

}
// LIFERAY-REST-BUILDER-HASH:958833647