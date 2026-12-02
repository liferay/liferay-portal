/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.catalog.resource.v1_0.test;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.headless.batch.engine.client.dto.v1_0.ImportTask;
import com.liferay.headless.batch.engine.client.resource.v1_0.ImportTaskResource;
import com.liferay.headless.commerce.admin.catalog.client.dto.v1_0.ProductConfigurationListChannel;
import com.liferay.headless.commerce.admin.catalog.client.http.HttpInvoker;
import com.liferay.headless.commerce.admin.catalog.client.pagination.Page;
import com.liferay.headless.commerce.admin.catalog.client.pagination.Pagination;
import com.liferay.headless.commerce.admin.catalog.client.resource.v1_0.ProductConfigurationListChannelResource;
import com.liferay.headless.commerce.admin.catalog.client.serdes.v1_0.ProductConfigurationListChannelSerDes;
import com.liferay.petra.function.UnsafeTriConsumer;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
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

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Zoltán Takács
 * @generated
 */
@Generated("")
public abstract class BaseProductConfigurationListChannelResourceTestCase {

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

		_productConfigurationListChannelResource.setContextCompany(testCompany);

		_testCompanyAdminUser = UserTestUtil.getAdminUser(
			testCompany.getCompanyId());

		productConfigurationListChannelResource =
			ProductConfigurationListChannelResource.builder(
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

		ProductConfigurationListChannel productConfigurationListChannel1 =
			randomProductConfigurationListChannel();

		String json = objectMapper.writeValueAsString(
			productConfigurationListChannel1);

		ProductConfigurationListChannel productConfigurationListChannel2 =
			ProductConfigurationListChannelSerDes.toDTO(json);

		Assert.assertTrue(
			equals(
				productConfigurationListChannel1,
				productConfigurationListChannel2));
	}

	@Test
	public void testClientSerDesToJSON() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		ProductConfigurationListChannel productConfigurationListChannel =
			randomProductConfigurationListChannel();

		String json1 = objectMapper.writeValueAsString(
			productConfigurationListChannel);
		String json2 = ProductConfigurationListChannelSerDes.toJSON(
			productConfigurationListChannel);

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

		ProductConfigurationListChannel productConfigurationListChannel =
			randomProductConfigurationListChannel();

		productConfigurationListChannel.setChannelExternalReferenceCode(regex);
		productConfigurationListChannel.
			setProductConfigurationListExternalReferenceCode(regex);

		String json = ProductConfigurationListChannelSerDes.toJSON(
			productConfigurationListChannel);

		Assert.assertFalse(json.contains(regex));

		productConfigurationListChannel =
			ProductConfigurationListChannelSerDes.toDTO(json);

		Assert.assertEquals(
			regex,
			productConfigurationListChannel.getChannelExternalReferenceCode());
		Assert.assertEquals(
			regex,
			productConfigurationListChannel.
				getProductConfigurationListExternalReferenceCode());
	}

	@Test
	public void testDeleteProductConfigurationListChannel() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		ProductConfigurationListChannel productConfigurationListChannel =
			testDeleteProductConfigurationListChannel_addProductConfigurationListChannel();

		assertHttpResponseStatusCode(
			204,
			productConfigurationListChannelResource.
				deleteProductConfigurationListChannelHttpResponse(
					productConfigurationListChannel.
						getProductConfigurationListChannelId()));
	}

	protected ProductConfigurationListChannel
			testDeleteProductConfigurationListChannel_addProductConfigurationListChannel()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLDeleteProductConfigurationListChannel()
		throws Exception {

		// No namespace

		@SuppressWarnings("PMD.UnusedLocalVariable")
		ProductConfigurationListChannel productConfigurationListChannel1 =
			testGraphQLDeleteProductConfigurationListChannel_addProductConfigurationListChannel();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"deleteProductConfigurationListChannel",
						new HashMap<String, Object>() {
							{
								put(
									"productConfigurationListChannelId",
									productConfigurationListChannel1.
										getProductConfigurationListChannelId());
							}
						})),
				"JSONObject/data",
				"Object/deleteProductConfigurationListChannel"));

		// Using the namespace headlessCommerceAdminCatalog_v1_0

		@SuppressWarnings("PMD.UnusedLocalVariable")
		ProductConfigurationListChannel productConfigurationListChannel2 =
			testGraphQLDeleteProductConfigurationListChannel_addProductConfigurationListChannel();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"headlessCommerceAdminCatalog_v1_0",
						new GraphQLField(
							"deleteProductConfigurationListChannel",
							new HashMap<String, Object>() {
								{
									put(
										"productConfigurationListChannelId",
										productConfigurationListChannel2.
											getProductConfigurationListChannelId());
								}
							}))),
				"JSONObject/data",
				"JSONObject/headlessCommerceAdminCatalog_v1_0",
				"Object/deleteProductConfigurationListChannel"));
	}

	protected ProductConfigurationListChannel
			testGraphQLDeleteProductConfigurationListChannel_addProductConfigurationListChannel()
		throws Exception {

		return testGraphQLProductConfigurationListChannel_addProductConfigurationListChannel();
	}

	@Test
	public void testDeleteProductConfigurationListChannelBatch()
		throws Exception {

		ProductConfigurationListChannel productConfigurationListChannel1 =
			testDeleteProductConfigurationListChannelBatch_addProductConfigurationListChannel();

		testDeleteProductConfigurationListChannelBatch_deleteProductConfigurationListChannel(
			202, null,
			productConfigurationListChannel1.
				getProductConfigurationListChannelId());
	}

	protected ProductConfigurationListChannel
			testDeleteProductConfigurationListChannelBatch_addProductConfigurationListChannel()
		throws Exception {

		return testDeleteProductConfigurationListChannel_addProductConfigurationListChannel();
	}

	protected void
			testDeleteProductConfigurationListChannelBatch_deleteProductConfigurationListChannel(
				int expectedStatusCode, String externalReferenceCode, Long id)
		throws Exception {

		HttpInvoker.HttpResponse httpResponse =
			productConfigurationListChannelResource.
				deleteProductConfigurationListChannelBatchHttpResponse(
					null,
					JSONUtil.putAll(
						JSONUtil.put(
							"externalReferenceCode", () -> externalReferenceCode
						).put(
							"productConfigurationListChannelId", () -> id
						)));

		Assert.assertEquals(expectedStatusCode, httpResponse.getStatusCode());

		waitForFinish(
			"COMPLETED",
			JSONFactoryUtil.createJSONObject(httpResponse.getContent()));
	}

	@Test
	public void testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage()
		throws Exception {

		String externalReferenceCode =
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_getExternalReferenceCode();
		String irrelevantExternalReferenceCode =
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_getIrrelevantExternalReferenceCode();

		Page<ProductConfigurationListChannel> page =
			productConfigurationListChannelResource.
				getProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage(
					externalReferenceCode, Pagination.of(1, 10));

		long totalCount = page.getTotalCount();

		if (irrelevantExternalReferenceCode != null) {
			ProductConfigurationListChannel
				irrelevantProductConfigurationListChannel =
					testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_addProductConfigurationListChannel(
						irrelevantExternalReferenceCode,
						randomIrrelevantProductConfigurationListChannel());

			page =
				productConfigurationListChannelResource.
					getProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage(
						irrelevantExternalReferenceCode,
						Pagination.of(1, (int)totalCount + 1));

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantProductConfigurationListChannel,
				(List<ProductConfigurationListChannel>)page.getItems());
			assertValid(
				page,
				testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_getExpectedActions(
					irrelevantExternalReferenceCode));
		}

		ProductConfigurationListChannel productConfigurationListChannel1 =
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				externalReferenceCode, randomProductConfigurationListChannel());

		ProductConfigurationListChannel productConfigurationListChannel2 =
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				externalReferenceCode, randomProductConfigurationListChannel());

		page =
			productConfigurationListChannelResource.
				getProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage(
					externalReferenceCode,
					Pagination.of(1, (int)totalCount + 2));

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			productConfigurationListChannel1,
			(List<ProductConfigurationListChannel>)page.getItems());
		assertContains(
			productConfigurationListChannel2,
			(List<ProductConfigurationListChannel>)page.getItems());
		assertValid(
			page,
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_getExpectedActions(
				externalReferenceCode));

		productConfigurationListChannelResource.
			deleteProductConfigurationListChannel(
				productConfigurationListChannel1.
					getProductConfigurationListChannelId());

		productConfigurationListChannelResource.
			deleteProductConfigurationListChannel(
				productConfigurationListChannel2.
					getProductConfigurationListChannelId());
	}

	protected Map<String, Map<String, String>>
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_getExpectedActions(
				String externalReferenceCode)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPageWithPagination()
		throws Exception {

		String externalReferenceCode =
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_getExternalReferenceCode();

		Page<ProductConfigurationListChannel>
			productConfigurationListChannelsPage =
				productConfigurationListChannelResource.
					getProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage(
						externalReferenceCode, null);

		int totalCount = GetterUtil.getInteger(
			productConfigurationListChannelsPage.getTotalCount());

		ProductConfigurationListChannel productConfigurationListChannel1 =
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				externalReferenceCode, randomProductConfigurationListChannel());

		ProductConfigurationListChannel productConfigurationListChannel2 =
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				externalReferenceCode, randomProductConfigurationListChannel());

		ProductConfigurationListChannel productConfigurationListChannel3 =
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				externalReferenceCode, randomProductConfigurationListChannel());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<ProductConfigurationListChannel> page1 =
				productConfigurationListChannelResource.
					getProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage(
						externalReferenceCode,
						Pagination.of(
							(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
							pageSizeLimit));

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				productConfigurationListChannel1,
				(List<ProductConfigurationListChannel>)page1.getItems());

			Page<ProductConfigurationListChannel> page2 =
				productConfigurationListChannelResource.
					getProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage(
						externalReferenceCode,
						Pagination.of(
							(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
							pageSizeLimit));

			assertContains(
				productConfigurationListChannel2,
				(List<ProductConfigurationListChannel>)page2.getItems());

			Page<ProductConfigurationListChannel> page3 =
				productConfigurationListChannelResource.
					getProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage(
						externalReferenceCode,
						Pagination.of(
							(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
							pageSizeLimit));

			assertContains(
				productConfigurationListChannel3,
				(List<ProductConfigurationListChannel>)page3.getItems());
		}
		else {
			Page<ProductConfigurationListChannel> page1 =
				productConfigurationListChannelResource.
					getProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage(
						externalReferenceCode,
						Pagination.of(1, totalCount + 2));

			List<ProductConfigurationListChannel>
				productConfigurationListChannels1 =
					(List<ProductConfigurationListChannel>)page1.getItems();

			Assert.assertEquals(
				productConfigurationListChannels1.toString(), totalCount + 2,
				productConfigurationListChannels1.size());

			Page<ProductConfigurationListChannel> page2 =
				productConfigurationListChannelResource.
					getProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage(
						externalReferenceCode,
						Pagination.of(2, totalCount + 2));

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<ProductConfigurationListChannel>
				productConfigurationListChannels2 =
					(List<ProductConfigurationListChannel>)page2.getItems();

			Assert.assertEquals(
				productConfigurationListChannels2.toString(), 1,
				productConfigurationListChannels2.size());

			Page<ProductConfigurationListChannel> page3 =
				productConfigurationListChannelResource.
					getProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage(
						externalReferenceCode,
						Pagination.of(1, (int)totalCount + 3));

			assertContains(
				productConfigurationListChannel1,
				(List<ProductConfigurationListChannel>)page3.getItems());
			assertContains(
				productConfigurationListChannel2,
				(List<ProductConfigurationListChannel>)page3.getItems());
			assertContains(
				productConfigurationListChannel3,
				(List<ProductConfigurationListChannel>)page3.getItems());
		}
	}

	protected ProductConfigurationListChannel
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				String externalReferenceCode,
				ProductConfigurationListChannel productConfigurationListChannel)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected String
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_getExternalReferenceCode()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected String
			testGetProductConfigurationListByExternalReferenceCodeProductConfigurationListChannelsPage_getIrrelevantExternalReferenceCode()
		throws Exception {

		return null;
	}

	@Test
	public void testGetProductConfigurationListIdProductConfigurationListChannelsPage()
		throws Exception {

		Long id =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_getId();
		Long irrelevantId =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_getIrrelevantId();

		Page<ProductConfigurationListChannel> page =
			productConfigurationListChannelResource.
				getProductConfigurationListIdProductConfigurationListChannelsPage(
					id, null, null, Pagination.of(1, 10), null);

		long totalCount = page.getTotalCount();

		if (irrelevantId != null) {
			ProductConfigurationListChannel
				irrelevantProductConfigurationListChannel =
					testGetProductConfigurationListIdProductConfigurationListChannelsPage_addProductConfigurationListChannel(
						irrelevantId,
						randomIrrelevantProductConfigurationListChannel());

			page =
				productConfigurationListChannelResource.
					getProductConfigurationListIdProductConfigurationListChannelsPage(
						irrelevantId, null, null,
						Pagination.of(1, (int)totalCount + 1), null);

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantProductConfigurationListChannel,
				(List<ProductConfigurationListChannel>)page.getItems());
			assertValid(
				page,
				testGetProductConfigurationListIdProductConfigurationListChannelsPage_getExpectedActions(
					irrelevantId));
		}

		ProductConfigurationListChannel productConfigurationListChannel1 =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				id, randomProductConfigurationListChannel());

		ProductConfigurationListChannel productConfigurationListChannel2 =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				id, randomProductConfigurationListChannel());

		page =
			productConfigurationListChannelResource.
				getProductConfigurationListIdProductConfigurationListChannelsPage(
					id, null, null, Pagination.of(1, (int)totalCount + 2),
					null);

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			productConfigurationListChannel1,
			(List<ProductConfigurationListChannel>)page.getItems());
		assertContains(
			productConfigurationListChannel2,
			(List<ProductConfigurationListChannel>)page.getItems());
		assertValid(
			page,
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_getExpectedActions(
				id));

		productConfigurationListChannelResource.
			deleteProductConfigurationListChannel(
				productConfigurationListChannel1.
					getProductConfigurationListChannelId());

		productConfigurationListChannelResource.
			deleteProductConfigurationListChannel(
				productConfigurationListChannel2.
					getProductConfigurationListChannelId());
	}

	protected Map<String, Map<String, String>>
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_getExpectedActions(
				Long id)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetProductConfigurationListIdProductConfigurationListChannelsPageWithFilterDateTimeEquals()
		throws Exception {

		List<EntityField> entityFields = getEntityFields(
			EntityField.Type.DATE_TIME);

		if (entityFields.isEmpty()) {
			return;
		}

		Long id =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_getId();

		ProductConfigurationListChannel productConfigurationListChannel1 =
			randomProductConfigurationListChannel();

		productConfigurationListChannel1 =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				id, productConfigurationListChannel1);

		for (EntityField entityField : entityFields) {
			Page<ProductConfigurationListChannel> page =
				productConfigurationListChannelResource.
					getProductConfigurationListIdProductConfigurationListChannelsPage(
						id, null,
						getFilterString(
							entityField, "between",
							productConfigurationListChannel1),
						Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(productConfigurationListChannel1),
				(List<ProductConfigurationListChannel>)page.getItems());
		}
	}

	@Test
	public void testGetProductConfigurationListIdProductConfigurationListChannelsPageWithFilterDoubleEquals()
		throws Exception {

		testGetProductConfigurationListIdProductConfigurationListChannelsPageWithFilter(
			"eq", EntityField.Type.DOUBLE);
	}

	@Test
	public void testGetProductConfigurationListIdProductConfigurationListChannelsPageWithFilterStringContains()
		throws Exception {

		testGetProductConfigurationListIdProductConfigurationListChannelsPageWithFilter(
			"contains", EntityField.Type.STRING);
	}

	@Test
	public void testGetProductConfigurationListIdProductConfigurationListChannelsPageWithFilterStringEquals()
		throws Exception {

		testGetProductConfigurationListIdProductConfigurationListChannelsPageWithFilter(
			"eq", EntityField.Type.STRING);
	}

	@Test
	public void testGetProductConfigurationListIdProductConfigurationListChannelsPageWithFilterStringStartsWith()
		throws Exception {

		testGetProductConfigurationListIdProductConfigurationListChannelsPageWithFilter(
			"startswith", EntityField.Type.STRING);
	}

	protected void
			testGetProductConfigurationListIdProductConfigurationListChannelsPageWithFilter(
				String operator, EntityField.Type type)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		Long id =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_getId();

		ProductConfigurationListChannel productConfigurationListChannel1 =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				id, randomProductConfigurationListChannel());

		@SuppressWarnings("PMD.UnusedLocalVariable")
		ProductConfigurationListChannel productConfigurationListChannel2 =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				id, randomProductConfigurationListChannel());

		for (EntityField entityField : entityFields) {
			Page<ProductConfigurationListChannel> page =
				productConfigurationListChannelResource.
					getProductConfigurationListIdProductConfigurationListChannelsPage(
						id, null,
						getFilterString(
							entityField, operator,
							productConfigurationListChannel1),
						Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(productConfigurationListChannel1),
				(List<ProductConfigurationListChannel>)page.getItems());
		}
	}

	@Test
	public void testGetProductConfigurationListIdProductConfigurationListChannelsPageWithPagination()
		throws Exception {

		Long id =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_getId();

		Page<ProductConfigurationListChannel>
			productConfigurationListChannelsPage =
				productConfigurationListChannelResource.
					getProductConfigurationListIdProductConfigurationListChannelsPage(
						id, null, null, null, null);

		int totalCount = GetterUtil.getInteger(
			productConfigurationListChannelsPage.getTotalCount());

		ProductConfigurationListChannel productConfigurationListChannel1 =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				id, randomProductConfigurationListChannel());

		ProductConfigurationListChannel productConfigurationListChannel2 =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				id, randomProductConfigurationListChannel());

		ProductConfigurationListChannel productConfigurationListChannel3 =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				id, randomProductConfigurationListChannel());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<ProductConfigurationListChannel> page1 =
				productConfigurationListChannelResource.
					getProductConfigurationListIdProductConfigurationListChannelsPage(
						id, null, null,
						Pagination.of(
							(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
							pageSizeLimit),
						null);

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				productConfigurationListChannel1,
				(List<ProductConfigurationListChannel>)page1.getItems());

			Page<ProductConfigurationListChannel> page2 =
				productConfigurationListChannelResource.
					getProductConfigurationListIdProductConfigurationListChannelsPage(
						id, null, null,
						Pagination.of(
							(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
							pageSizeLimit),
						null);

			assertContains(
				productConfigurationListChannel2,
				(List<ProductConfigurationListChannel>)page2.getItems());

			Page<ProductConfigurationListChannel> page3 =
				productConfigurationListChannelResource.
					getProductConfigurationListIdProductConfigurationListChannelsPage(
						id, null, null,
						Pagination.of(
							(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
							pageSizeLimit),
						null);

			assertContains(
				productConfigurationListChannel3,
				(List<ProductConfigurationListChannel>)page3.getItems());
		}
		else {
			Page<ProductConfigurationListChannel> page1 =
				productConfigurationListChannelResource.
					getProductConfigurationListIdProductConfigurationListChannelsPage(
						id, null, null, Pagination.of(1, totalCount + 2), null);

			List<ProductConfigurationListChannel>
				productConfigurationListChannels1 =
					(List<ProductConfigurationListChannel>)page1.getItems();

			Assert.assertEquals(
				productConfigurationListChannels1.toString(), totalCount + 2,
				productConfigurationListChannels1.size());

			Page<ProductConfigurationListChannel> page2 =
				productConfigurationListChannelResource.
					getProductConfigurationListIdProductConfigurationListChannelsPage(
						id, null, null, Pagination.of(2, totalCount + 2), null);

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<ProductConfigurationListChannel>
				productConfigurationListChannels2 =
					(List<ProductConfigurationListChannel>)page2.getItems();

			Assert.assertEquals(
				productConfigurationListChannels2.toString(), 1,
				productConfigurationListChannels2.size());

			Page<ProductConfigurationListChannel> page3 =
				productConfigurationListChannelResource.
					getProductConfigurationListIdProductConfigurationListChannelsPage(
						id, null, null, Pagination.of(1, (int)totalCount + 3),
						null);

			assertContains(
				productConfigurationListChannel1,
				(List<ProductConfigurationListChannel>)page3.getItems());
			assertContains(
				productConfigurationListChannel2,
				(List<ProductConfigurationListChannel>)page3.getItems());
			assertContains(
				productConfigurationListChannel3,
				(List<ProductConfigurationListChannel>)page3.getItems());
		}
	}

	@Test
	public void testGetProductConfigurationListIdProductConfigurationListChannelsPageWithSortDateTime()
		throws Exception {

		testGetProductConfigurationListIdProductConfigurationListChannelsPageWithSort(
			EntityField.Type.DATE_TIME,
			(entityField, productConfigurationListChannel1,
			 productConfigurationListChannel2) -> {

				BeanTestUtil.setProperty(
					productConfigurationListChannel1, entityField.getName(),
					new Date(System.currentTimeMillis() - (2 * Time.MINUTE)));
			});
	}

	@Test
	public void testGetProductConfigurationListIdProductConfigurationListChannelsPageWithSortDouble()
		throws Exception {

		testGetProductConfigurationListIdProductConfigurationListChannelsPageWithSort(
			EntityField.Type.DOUBLE,
			(entityField, productConfigurationListChannel1,
			 productConfigurationListChannel2) -> {

				BeanTestUtil.setProperty(
					productConfigurationListChannel1, entityField.getName(),
					0.1);
				BeanTestUtil.setProperty(
					productConfigurationListChannel2, entityField.getName(),
					0.5);
			});
	}

	@Test
	public void testGetProductConfigurationListIdProductConfigurationListChannelsPageWithSortInteger()
		throws Exception {

		testGetProductConfigurationListIdProductConfigurationListChannelsPageWithSort(
			EntityField.Type.INTEGER,
			(entityField, productConfigurationListChannel1,
			 productConfigurationListChannel2) -> {

				BeanTestUtil.setProperty(
					productConfigurationListChannel1, entityField.getName(), 0);
				BeanTestUtil.setProperty(
					productConfigurationListChannel2, entityField.getName(), 1);
			});
	}

	@Test
	public void testGetProductConfigurationListIdProductConfigurationListChannelsPageWithSortString()
		throws Exception {

		testGetProductConfigurationListIdProductConfigurationListChannelsPageWithSort(
			EntityField.Type.STRING,
			(entityField, productConfigurationListChannel1,
			 productConfigurationListChannel2) -> {

				Class<?> clazz = productConfigurationListChannel1.getClass();

				String entityFieldName = entityField.getName();

				Method method = clazz.getMethod(
					"get" + StringUtil.upperCaseFirstLetter(entityFieldName));

				Class<?> returnType = method.getReturnType();

				if (returnType.isAssignableFrom(Map.class)) {
					BeanTestUtil.setProperty(
						productConfigurationListChannel1, entityFieldName,
						Collections.singletonMap("Aaa", "Aaa"));
					BeanTestUtil.setProperty(
						productConfigurationListChannel2, entityFieldName,
						Collections.singletonMap("Bbb", "Bbb"));
				}
				else if (entityFieldName.contains("email")) {
					BeanTestUtil.setProperty(
						productConfigurationListChannel1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
					BeanTestUtil.setProperty(
						productConfigurationListChannel2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
				}
				else {
					BeanTestUtil.setProperty(
						productConfigurationListChannel1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
					BeanTestUtil.setProperty(
						productConfigurationListChannel2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
				}
			});
	}

	protected void
			testGetProductConfigurationListIdProductConfigurationListChannelsPageWithSort(
				EntityField.Type type,
				UnsafeTriConsumer
					<EntityField, ProductConfigurationListChannel,
					 ProductConfigurationListChannel, Exception>
						unsafeTriConsumer)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		Long id =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_getId();

		ProductConfigurationListChannel productConfigurationListChannel1 =
			randomProductConfigurationListChannel();
		ProductConfigurationListChannel productConfigurationListChannel2 =
			randomProductConfigurationListChannel();

		for (EntityField entityField : entityFields) {
			unsafeTriConsumer.accept(
				entityField, productConfigurationListChannel1,
				productConfigurationListChannel2);
		}

		productConfigurationListChannel1 =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				id, productConfigurationListChannel1);

		productConfigurationListChannel2 =
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				id, productConfigurationListChannel2);

		Page<ProductConfigurationListChannel> page =
			productConfigurationListChannelResource.
				getProductConfigurationListIdProductConfigurationListChannelsPage(
					id, null, null, null, null);

		for (EntityField entityField : entityFields) {
			Page<ProductConfigurationListChannel> ascPage =
				productConfigurationListChannelResource.
					getProductConfigurationListIdProductConfigurationListChannelsPage(
						id, null, null,
						Pagination.of(1, (int)page.getTotalCount() + 1),
						entityField.getName() + ":asc");

			assertContains(
				productConfigurationListChannel1,
				(List<ProductConfigurationListChannel>)ascPage.getItems());
			assertContains(
				productConfigurationListChannel2,
				(List<ProductConfigurationListChannel>)ascPage.getItems());

			Page<ProductConfigurationListChannel> descPage =
				productConfigurationListChannelResource.
					getProductConfigurationListIdProductConfigurationListChannelsPage(
						id, null, null,
						Pagination.of(1, (int)page.getTotalCount() + 1),
						entityField.getName() + ":desc");

			assertContains(
				productConfigurationListChannel2,
				(List<ProductConfigurationListChannel>)descPage.getItems());
			assertContains(
				productConfigurationListChannel1,
				(List<ProductConfigurationListChannel>)descPage.getItems());
		}
	}

	protected ProductConfigurationListChannel
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_addProductConfigurationListChannel(
				Long id,
				ProductConfigurationListChannel productConfigurationListChannel)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected Long
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_getId()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected Long
			testGetProductConfigurationListIdProductConfigurationListChannelsPage_getIrrelevantId()
		throws Exception {

		return null;
	}

	@Test
	public void testPostProductConfigurationListByExternalReferenceCodeProductConfigurationListChannel()
		throws Exception {

		ProductConfigurationListChannel randomProductConfigurationListChannel =
			randomProductConfigurationListChannel();

		ProductConfigurationListChannel postProductConfigurationListChannel =
			testPostProductConfigurationListByExternalReferenceCodeProductConfigurationListChannel_addProductConfigurationListChannel(
				randomProductConfigurationListChannel);

		assertEquals(
			randomProductConfigurationListChannel,
			postProductConfigurationListChannel);
		assertValid(postProductConfigurationListChannel);
	}

	protected ProductConfigurationListChannel
			testPostProductConfigurationListByExternalReferenceCodeProductConfigurationListChannel_addProductConfigurationListChannel(
				ProductConfigurationListChannel productConfigurationListChannel)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testPostProductConfigurationListIdProductConfigurationListChannel()
		throws Exception {

		ProductConfigurationListChannel randomProductConfigurationListChannel =
			randomProductConfigurationListChannel();

		ProductConfigurationListChannel postProductConfigurationListChannel =
			testPostProductConfigurationListIdProductConfigurationListChannel_addProductConfigurationListChannel(
				randomProductConfigurationListChannel);

		assertEquals(
			randomProductConfigurationListChannel,
			postProductConfigurationListChannel);
		assertValid(postProductConfigurationListChannel);
	}

	protected ProductConfigurationListChannel
			testPostProductConfigurationListIdProductConfigurationListChannel_addProductConfigurationListChannel(
				ProductConfigurationListChannel productConfigurationListChannel)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		ProductConfigurationListChannel productConfigurationListChannel1 =
			testBatchEngineDeleteImportTask_addProductConfigurationListChannel();

		testBatchEngineDeleteImportTask_deleteProductConfigurationListChannel(
			200, null,
			productConfigurationListChannel1.
				getProductConfigurationListChannelId());
	}

	protected ProductConfigurationListChannel
			testBatchEngineDeleteImportTask_addProductConfigurationListChannel()
		throws Exception {

		return testDeleteProductConfigurationListChannel_addProductConfigurationListChannel();
	}

	protected void
			testBatchEngineDeleteImportTask_deleteProductConfigurationListChannel(
				int expectedStatusCode, String externalReferenceCode, Long id,
				String... parameters)
		throws Exception {

		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		httpInvoker.body(
			JSONUtil.putAll(
				JSONUtil.put(
					"externalReferenceCode", () -> externalReferenceCode
				).put(
					"productConfigurationListChannelId", () -> id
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
					"/o/headless-batch-engine/v1.0/import-task/com.liferay.headless.commerce.admin.catalog.dto.v1_0.ProductConfigurationListChannel");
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

	protected ProductConfigurationListChannel
			testGraphQLProductConfigurationListChannel_addProductConfigurationListChannel()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected void assertContains(
		ProductConfigurationListChannel productConfigurationListChannel,
		List<ProductConfigurationListChannel>
			productConfigurationListChannels) {

		boolean contains = false;

		for (ProductConfigurationListChannel item :
				productConfigurationListChannels) {

			if (equals(productConfigurationListChannel, item)) {
				contains = true;

				break;
			}
		}

		Assert.assertTrue(
			productConfigurationListChannels + " does not contain " +
				productConfigurationListChannel,
			contains);
	}

	protected void assertHttpResponseStatusCode(
		int expectedHttpResponseStatusCode,
		HttpInvoker.HttpResponse actualHttpResponse) {

		Assert.assertEquals(
			expectedHttpResponseStatusCode, actualHttpResponse.getStatusCode());
	}

	protected void assertEquals(
		ProductConfigurationListChannel productConfigurationListChannel1,
		ProductConfigurationListChannel productConfigurationListChannel2) {

		Assert.assertTrue(
			productConfigurationListChannel1 + " does not equal " +
				productConfigurationListChannel2,
			equals(
				productConfigurationListChannel1,
				productConfigurationListChannel2));
	}

	protected void assertEquals(
		List<ProductConfigurationListChannel> productConfigurationListChannels1,
		List<ProductConfigurationListChannel>
			productConfigurationListChannels2) {

		Assert.assertEquals(
			productConfigurationListChannels1.size(),
			productConfigurationListChannels2.size());

		for (int i = 0; i < productConfigurationListChannels1.size(); i++) {
			ProductConfigurationListChannel productConfigurationListChannel1 =
				productConfigurationListChannels1.get(i);
			ProductConfigurationListChannel productConfigurationListChannel2 =
				productConfigurationListChannels2.get(i);

			assertEquals(
				productConfigurationListChannel1,
				productConfigurationListChannel2);
		}
	}

	protected void assertEqualsIgnoringOrder(
		List<ProductConfigurationListChannel> productConfigurationListChannels1,
		List<ProductConfigurationListChannel>
			productConfigurationListChannels2) {

		Assert.assertEquals(
			productConfigurationListChannels1.size(),
			productConfigurationListChannels2.size());

		for (ProductConfigurationListChannel productConfigurationListChannel1 :
				productConfigurationListChannels1) {

			boolean contains = false;

			for (ProductConfigurationListChannel
					productConfigurationListChannel2 :
						productConfigurationListChannels2) {

				if (equals(
						productConfigurationListChannel1,
						productConfigurationListChannel2)) {

					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				productConfigurationListChannels2 + " does not contain " +
					productConfigurationListChannel1,
				contains);
		}
	}

	protected void assertValid(
			ProductConfigurationListChannel productConfigurationListChannel)
		throws Exception {

		boolean valid = true;

		if (productConfigurationListChannel.
				getProductConfigurationListChannelId() == null) {

			valid = false;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("actions", additionalAssertFieldName)) {
				if (productConfigurationListChannel.getActions() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("channel", additionalAssertFieldName)) {
				if (productConfigurationListChannel.getChannel() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"channelExternalReferenceCode",
					additionalAssertFieldName)) {

				if (productConfigurationListChannel.
						getChannelExternalReferenceCode() == null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals("channelId", additionalAssertFieldName)) {
				if (productConfigurationListChannel.getChannelId() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("order", additionalAssertFieldName)) {
				if (productConfigurationListChannel.getOrder() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"productConfigurationListChannelId",
					additionalAssertFieldName)) {

				if (productConfigurationListChannel.
						getProductConfigurationListChannelId() == null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"productConfigurationListExternalReferenceCode",
					additionalAssertFieldName)) {

				if (productConfigurationListChannel.
						getProductConfigurationListExternalReferenceCode() ==
							null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"productConfigurationListId", additionalAssertFieldName)) {

				if (productConfigurationListChannel.
						getProductConfigurationListId() == null) {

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

	protected void assertValid(Page<ProductConfigurationListChannel> page) {
		assertValid(page, Collections.emptyMap());
	}

	protected void assertValid(
		Page<ProductConfigurationListChannel> page,
		Map<String, Map<String, String>> expectedActions) {

		boolean valid = false;

		java.util.Collection<ProductConfigurationListChannel>
			productConfigurationListChannels = page.getItems();

		int size = productConfigurationListChannels.size();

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

		graphQLFields.add(
			new GraphQLField("productConfigurationListChannelId"));

		for (java.lang.reflect.Field field :
				getDeclaredFields(
					com.liferay.headless.commerce.admin.catalog.dto.v1_0.
						ProductConfigurationListChannel.class)) {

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
		ProductConfigurationListChannel productConfigurationListChannel1,
		ProductConfigurationListChannel productConfigurationListChannel2) {

		if (productConfigurationListChannel1 ==
				productConfigurationListChannel2) {

			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("actions", additionalAssertFieldName)) {
				if (!equals(
						(Map)productConfigurationListChannel1.getActions(),
						(Map)productConfigurationListChannel2.getActions())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("channel", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						productConfigurationListChannel1.getChannel(),
						productConfigurationListChannel2.getChannel())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"channelExternalReferenceCode",
					additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						productConfigurationListChannel1.
							getChannelExternalReferenceCode(),
						productConfigurationListChannel2.
							getChannelExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("channelId", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						productConfigurationListChannel1.getChannelId(),
						productConfigurationListChannel2.getChannelId())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("order", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						productConfigurationListChannel1.getOrder(),
						productConfigurationListChannel2.getOrder())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"productConfigurationListChannelId",
					additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						productConfigurationListChannel1.
							getProductConfigurationListChannelId(),
						productConfigurationListChannel2.
							getProductConfigurationListChannelId())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"productConfigurationListExternalReferenceCode",
					additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						productConfigurationListChannel1.
							getProductConfigurationListExternalReferenceCode(),
						productConfigurationListChannel2.
							getProductConfigurationListExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"productConfigurationListId", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						productConfigurationListChannel1.
							getProductConfigurationListId(),
						productConfigurationListChannel2.
							getProductConfigurationListId())) {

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

		if (!(_productConfigurationListChannelResource instanceof
				EntityModelResource)) {

			throw new UnsupportedOperationException(
				"Resource is not an instance of EntityModelResource");
		}

		EntityModelResource entityModelResource =
			(EntityModelResource)_productConfigurationListChannelResource;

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
		ProductConfigurationListChannel productConfigurationListChannel) {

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

		if (entityFieldName.equals("channel")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("channelExternalReferenceCode")) {
			Object object =
				productConfigurationListChannel.
					getChannelExternalReferenceCode();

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

		if (entityFieldName.equals("channelId")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("order")) {
			sb.append(
				String.valueOf(productConfigurationListChannel.getOrder()));

			return sb.toString();
		}

		if (entityFieldName.equals("productConfigurationListChannelId")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals(
				"productConfigurationListExternalReferenceCode")) {

			Object object =
				productConfigurationListChannel.
					getProductConfigurationListExternalReferenceCode();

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

		if (entityFieldName.equals("productConfigurationListId")) {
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

	protected ProductConfigurationListChannel
			randomProductConfigurationListChannel()
		throws Exception {

		return new ProductConfigurationListChannel() {
			{
				channelExternalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				channelId = RandomTestUtil.randomLong();
				order = RandomTestUtil.randomInt();
				productConfigurationListChannelId = RandomTestUtil.randomLong();
				productConfigurationListExternalReferenceCode =
					StringUtil.toLowerCase(RandomTestUtil.randomString());
				productConfigurationListId = RandomTestUtil.randomLong();
			}
		};
	}

	protected ProductConfigurationListChannel
			randomIrrelevantProductConfigurationListChannel()
		throws Exception {

		ProductConfigurationListChannel
			randomIrrelevantProductConfigurationListChannel =
				randomProductConfigurationListChannel();

		return randomIrrelevantProductConfigurationListChannel;
	}

	protected ProductConfigurationListChannel
			randomPatchProductConfigurationListChannel()
		throws Exception {

		return randomProductConfigurationListChannel();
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

	protected ProductConfigurationListChannelResource
		productConfigurationListChannelResource;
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
		LogFactoryUtil.getLog(
			BaseProductConfigurationListChannelResourceTestCase.class);

	private static Format _format;

	private com.liferay.portal.kernel.model.User _testCompanyAdminUser;

	@Inject
	private com.liferay.headless.commerce.admin.catalog.resource.v1_0.
		ProductConfigurationListChannelResource
			_productConfigurationListChannelResource;

}
// LIFERAY-REST-BUILDER-HASH:-1482103721