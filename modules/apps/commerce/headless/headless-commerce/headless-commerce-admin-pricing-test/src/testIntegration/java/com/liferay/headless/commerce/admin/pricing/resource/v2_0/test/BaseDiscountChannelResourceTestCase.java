/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.pricing.resource.v2_0.test;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.headless.batch.engine.client.dto.v1_0.ImportTask;
import com.liferay.headless.batch.engine.client.resource.v1_0.ImportTaskResource;
import com.liferay.headless.commerce.admin.pricing.client.dto.v2_0.DiscountChannel;
import com.liferay.headless.commerce.admin.pricing.client.http.HttpInvoker;
import com.liferay.headless.commerce.admin.pricing.client.pagination.Page;
import com.liferay.headless.commerce.admin.pricing.client.pagination.Pagination;
import com.liferay.headless.commerce.admin.pricing.client.resource.v2_0.DiscountChannelResource;
import com.liferay.headless.commerce.admin.pricing.client.serdes.v2_0.DiscountChannelSerDes;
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
public abstract class BaseDiscountChannelResourceTestCase {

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

		_discountChannelResource.setContextCompany(testCompany);

		_testCompanyAdminUser = UserTestUtil.getAdminUser(
			testCompany.getCompanyId());

		discountChannelResource = DiscountChannelResource.builder(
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

		DiscountChannel discountChannel1 = randomDiscountChannel();

		String json = objectMapper.writeValueAsString(discountChannel1);

		DiscountChannel discountChannel2 = DiscountChannelSerDes.toDTO(json);

		Assert.assertTrue(equals(discountChannel1, discountChannel2));
	}

	@Test
	public void testClientSerDesToJSON() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		DiscountChannel discountChannel = randomDiscountChannel();

		String json1 = objectMapper.writeValueAsString(discountChannel);
		String json2 = DiscountChannelSerDes.toJSON(discountChannel);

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

		DiscountChannel discountChannel = randomDiscountChannel();

		discountChannel.setChannelExternalReferenceCode(regex);
		discountChannel.setDiscountExternalReferenceCode(regex);

		String json = DiscountChannelSerDes.toJSON(discountChannel);

		Assert.assertFalse(json.contains(regex));

		discountChannel = DiscountChannelSerDes.toDTO(json);

		Assert.assertEquals(
			regex, discountChannel.getChannelExternalReferenceCode());
		Assert.assertEquals(
			regex, discountChannel.getDiscountExternalReferenceCode());
	}

	@Test
	public void testDeleteDiscountChannel() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		DiscountChannel discountChannel =
			testDeleteDiscountChannel_addDiscountChannel();

		assertHttpResponseStatusCode(
			204,
			discountChannelResource.deleteDiscountChannelHttpResponse(
				discountChannel.getDiscountChannelId()));
	}

	protected DiscountChannel testDeleteDiscountChannel_addDiscountChannel()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGraphQLDeleteDiscountChannel() throws Exception {

		// No namespace

		@SuppressWarnings("PMD.UnusedLocalVariable")
		DiscountChannel discountChannel1 =
			testGraphQLDeleteDiscountChannel_addDiscountChannel();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"deleteDiscountChannel",
						new HashMap<String, Object>() {
							{
								put(
									"discountChannelId",
									discountChannel1.getDiscountChannelId());
							}
						})),
				"JSONObject/data", "Object/deleteDiscountChannel"));

		// Using the namespace headlessCommerceAdminPricing_v2_0

		@SuppressWarnings("PMD.UnusedLocalVariable")
		DiscountChannel discountChannel2 =
			testGraphQLDeleteDiscountChannel_addDiscountChannel();

		Assert.assertTrue(
			JSONUtil.getValueAsBoolean(
				invokeGraphQLMutation(
					new GraphQLField(
						"headlessCommerceAdminPricing_v2_0",
						new GraphQLField(
							"deleteDiscountChannel",
							new HashMap<String, Object>() {
								{
									put(
										"discountChannelId",
										discountChannel2.
											getDiscountChannelId());
								}
							}))),
				"JSONObject/data",
				"JSONObject/headlessCommerceAdminPricing_v2_0",
				"Object/deleteDiscountChannel"));
	}

	protected DiscountChannel
			testGraphQLDeleteDiscountChannel_addDiscountChannel()
		throws Exception {

		return testGraphQLDiscountChannel_addDiscountChannel();
	}

	@Test
	public void testDeleteDiscountChannelBatch() throws Exception {
		DiscountChannel discountChannel1 =
			testDeleteDiscountChannelBatch_addDiscountChannel();

		testDeleteDiscountChannelBatch_deleteDiscountChannel(
			202, null, discountChannel1.getDiscountChannelId());
	}

	protected DiscountChannel
			testDeleteDiscountChannelBatch_addDiscountChannel()
		throws Exception {

		return testDeleteDiscountChannel_addDiscountChannel();
	}

	protected void testDeleteDiscountChannelBatch_deleteDiscountChannel(
			int expectedStatusCode, String externalReferenceCode, Long id)
		throws Exception {

		HttpInvoker.HttpResponse httpResponse =
			discountChannelResource.deleteDiscountChannelBatchHttpResponse(
				null,
				JSONUtil.putAll(
					JSONUtil.put(
						"externalReferenceCode", () -> externalReferenceCode
					).put(
						"discountChannelId", () -> id
					)));

		Assert.assertEquals(expectedStatusCode, httpResponse.getStatusCode());

		waitForFinish(
			"COMPLETED",
			JSONFactoryUtil.createJSONObject(httpResponse.getContent()));
	}

	@Test
	public void testGetDiscountByExternalReferenceCodeDiscountChannelsPage()
		throws Exception {

		String externalReferenceCode =
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_getExternalReferenceCode();
		String irrelevantExternalReferenceCode =
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_getIrrelevantExternalReferenceCode();

		Page<DiscountChannel> page =
			discountChannelResource.
				getDiscountByExternalReferenceCodeDiscountChannelsPage(
					externalReferenceCode, Pagination.of(1, 10));

		long totalCount = page.getTotalCount();

		if (irrelevantExternalReferenceCode != null) {
			DiscountChannel irrelevantDiscountChannel =
				testGetDiscountByExternalReferenceCodeDiscountChannelsPage_addDiscountChannel(
					irrelevantExternalReferenceCode,
					randomIrrelevantDiscountChannel());

			page =
				discountChannelResource.
					getDiscountByExternalReferenceCodeDiscountChannelsPage(
						irrelevantExternalReferenceCode,
						Pagination.of(1, (int)totalCount + 1));

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantDiscountChannel,
				(List<DiscountChannel>)page.getItems());
			assertValid(
				page,
				testGetDiscountByExternalReferenceCodeDiscountChannelsPage_getExpectedActions(
					irrelevantExternalReferenceCode));
		}

		DiscountChannel discountChannel1 =
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_addDiscountChannel(
				externalReferenceCode, randomDiscountChannel());

		DiscountChannel discountChannel2 =
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_addDiscountChannel(
				externalReferenceCode, randomDiscountChannel());

		page =
			discountChannelResource.
				getDiscountByExternalReferenceCodeDiscountChannelsPage(
					externalReferenceCode,
					Pagination.of(1, (int)totalCount + 2));

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			discountChannel1, (List<DiscountChannel>)page.getItems());
		assertContains(
			discountChannel2, (List<DiscountChannel>)page.getItems());
		assertValid(
			page,
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_getExpectedActions(
				externalReferenceCode));

		discountChannelResource.deleteDiscountChannel(
			discountChannel1.getDiscountChannelId());

		discountChannelResource.deleteDiscountChannel(
			discountChannel2.getDiscountChannelId());
	}

	protected Map<String, Map<String, String>>
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_getExpectedActions(
				String externalReferenceCode)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetDiscountByExternalReferenceCodeDiscountChannelsPageWithPagination()
		throws Exception {

		String externalReferenceCode =
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_getExternalReferenceCode();

		Page<DiscountChannel> discountChannelsPage =
			discountChannelResource.
				getDiscountByExternalReferenceCodeDiscountChannelsPage(
					externalReferenceCode, null);

		int totalCount = GetterUtil.getInteger(
			discountChannelsPage.getTotalCount());

		DiscountChannel discountChannel1 =
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_addDiscountChannel(
				externalReferenceCode, randomDiscountChannel());

		DiscountChannel discountChannel2 =
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_addDiscountChannel(
				externalReferenceCode, randomDiscountChannel());

		DiscountChannel discountChannel3 =
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_addDiscountChannel(
				externalReferenceCode, randomDiscountChannel());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<DiscountChannel> page1 =
				discountChannelResource.
					getDiscountByExternalReferenceCodeDiscountChannelsPage(
						externalReferenceCode,
						Pagination.of(
							(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
							pageSizeLimit));

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				discountChannel1, (List<DiscountChannel>)page1.getItems());

			Page<DiscountChannel> page2 =
				discountChannelResource.
					getDiscountByExternalReferenceCodeDiscountChannelsPage(
						externalReferenceCode,
						Pagination.of(
							(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
							pageSizeLimit));

			assertContains(
				discountChannel2, (List<DiscountChannel>)page2.getItems());

			Page<DiscountChannel> page3 =
				discountChannelResource.
					getDiscountByExternalReferenceCodeDiscountChannelsPage(
						externalReferenceCode,
						Pagination.of(
							(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
							pageSizeLimit));

			assertContains(
				discountChannel3, (List<DiscountChannel>)page3.getItems());
		}
		else {
			Page<DiscountChannel> page1 =
				discountChannelResource.
					getDiscountByExternalReferenceCodeDiscountChannelsPage(
						externalReferenceCode,
						Pagination.of(1, totalCount + 2));

			List<DiscountChannel> discountChannels1 =
				(List<DiscountChannel>)page1.getItems();

			Assert.assertEquals(
				discountChannels1.toString(), totalCount + 2,
				discountChannels1.size());

			Page<DiscountChannel> page2 =
				discountChannelResource.
					getDiscountByExternalReferenceCodeDiscountChannelsPage(
						externalReferenceCode,
						Pagination.of(2, totalCount + 2));

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<DiscountChannel> discountChannels2 =
				(List<DiscountChannel>)page2.getItems();

			Assert.assertEquals(
				discountChannels2.toString(), 1, discountChannels2.size());

			Page<DiscountChannel> page3 =
				discountChannelResource.
					getDiscountByExternalReferenceCodeDiscountChannelsPage(
						externalReferenceCode,
						Pagination.of(1, (int)totalCount + 3));

			assertContains(
				discountChannel1, (List<DiscountChannel>)page3.getItems());
			assertContains(
				discountChannel2, (List<DiscountChannel>)page3.getItems());
			assertContains(
				discountChannel3, (List<DiscountChannel>)page3.getItems());
		}
	}

	protected DiscountChannel
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_addDiscountChannel(
				String externalReferenceCode, DiscountChannel discountChannel)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected String
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_getExternalReferenceCode()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected String
			testGetDiscountByExternalReferenceCodeDiscountChannelsPage_getIrrelevantExternalReferenceCode()
		throws Exception {

		return null;
	}

	@Test
	public void testGetDiscountIdDiscountChannelsPage() throws Exception {
		Long id = testGetDiscountIdDiscountChannelsPage_getId();
		Long irrelevantId =
			testGetDiscountIdDiscountChannelsPage_getIrrelevantId();

		Page<DiscountChannel> page =
			discountChannelResource.getDiscountIdDiscountChannelsPage(
				id, null, null, Pagination.of(1, 10), null);

		long totalCount = page.getTotalCount();

		if (irrelevantId != null) {
			DiscountChannel irrelevantDiscountChannel =
				testGetDiscountIdDiscountChannelsPage_addDiscountChannel(
					irrelevantId, randomIrrelevantDiscountChannel());

			page = discountChannelResource.getDiscountIdDiscountChannelsPage(
				irrelevantId, null, null, Pagination.of(1, (int)totalCount + 1),
				null);

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantDiscountChannel,
				(List<DiscountChannel>)page.getItems());
			assertValid(
				page,
				testGetDiscountIdDiscountChannelsPage_getExpectedActions(
					irrelevantId));
		}

		DiscountChannel discountChannel1 =
			testGetDiscountIdDiscountChannelsPage_addDiscountChannel(
				id, randomDiscountChannel());

		DiscountChannel discountChannel2 =
			testGetDiscountIdDiscountChannelsPage_addDiscountChannel(
				id, randomDiscountChannel());

		page = discountChannelResource.getDiscountIdDiscountChannelsPage(
			id, null, null, Pagination.of(1, (int)totalCount + 2), null);

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			discountChannel1, (List<DiscountChannel>)page.getItems());
		assertContains(
			discountChannel2, (List<DiscountChannel>)page.getItems());
		assertValid(
			page, testGetDiscountIdDiscountChannelsPage_getExpectedActions(id));

		discountChannelResource.deleteDiscountChannel(
			discountChannel1.getDiscountChannelId());

		discountChannelResource.deleteDiscountChannel(
			discountChannel2.getDiscountChannelId());
	}

	protected Map<String, Map<String, String>>
			testGetDiscountIdDiscountChannelsPage_getExpectedActions(Long id)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetDiscountIdDiscountChannelsPageWithFilterDateTimeEquals()
		throws Exception {

		List<EntityField> entityFields = getEntityFields(
			EntityField.Type.DATE_TIME);

		if (entityFields.isEmpty()) {
			return;
		}

		Long id = testGetDiscountIdDiscountChannelsPage_getId();

		DiscountChannel discountChannel1 = randomDiscountChannel();

		discountChannel1 =
			testGetDiscountIdDiscountChannelsPage_addDiscountChannel(
				id, discountChannel1);

		for (EntityField entityField : entityFields) {
			Page<DiscountChannel> page =
				discountChannelResource.getDiscountIdDiscountChannelsPage(
					id, null,
					getFilterString(entityField, "between", discountChannel1),
					Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(discountChannel1),
				(List<DiscountChannel>)page.getItems());
		}
	}

	@Test
	public void testGetDiscountIdDiscountChannelsPageWithFilterDoubleEquals()
		throws Exception {

		testGetDiscountIdDiscountChannelsPageWithFilter(
			"eq", EntityField.Type.DOUBLE);
	}

	@Test
	public void testGetDiscountIdDiscountChannelsPageWithFilterStringContains()
		throws Exception {

		testGetDiscountIdDiscountChannelsPageWithFilter(
			"contains", EntityField.Type.STRING);
	}

	@Test
	public void testGetDiscountIdDiscountChannelsPageWithFilterStringEquals()
		throws Exception {

		testGetDiscountIdDiscountChannelsPageWithFilter(
			"eq", EntityField.Type.STRING);
	}

	@Test
	public void testGetDiscountIdDiscountChannelsPageWithFilterStringStartsWith()
		throws Exception {

		testGetDiscountIdDiscountChannelsPageWithFilter(
			"startswith", EntityField.Type.STRING);
	}

	protected void testGetDiscountIdDiscountChannelsPageWithFilter(
			String operator, EntityField.Type type)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		Long id = testGetDiscountIdDiscountChannelsPage_getId();

		DiscountChannel discountChannel1 =
			testGetDiscountIdDiscountChannelsPage_addDiscountChannel(
				id, randomDiscountChannel());

		@SuppressWarnings("PMD.UnusedLocalVariable")
		DiscountChannel discountChannel2 =
			testGetDiscountIdDiscountChannelsPage_addDiscountChannel(
				id, randomDiscountChannel());

		for (EntityField entityField : entityFields) {
			Page<DiscountChannel> page =
				discountChannelResource.getDiscountIdDiscountChannelsPage(
					id, null,
					getFilterString(entityField, operator, discountChannel1),
					Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(discountChannel1),
				(List<DiscountChannel>)page.getItems());
		}
	}

	@Test
	public void testGetDiscountIdDiscountChannelsPageWithPagination()
		throws Exception {

		Long id = testGetDiscountIdDiscountChannelsPage_getId();

		Page<DiscountChannel> discountChannelsPage =
			discountChannelResource.getDiscountIdDiscountChannelsPage(
				id, null, null, null, null);

		int totalCount = GetterUtil.getInteger(
			discountChannelsPage.getTotalCount());

		DiscountChannel discountChannel1 =
			testGetDiscountIdDiscountChannelsPage_addDiscountChannel(
				id, randomDiscountChannel());

		DiscountChannel discountChannel2 =
			testGetDiscountIdDiscountChannelsPage_addDiscountChannel(
				id, randomDiscountChannel());

		DiscountChannel discountChannel3 =
			testGetDiscountIdDiscountChannelsPage_addDiscountChannel(
				id, randomDiscountChannel());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<DiscountChannel> page1 =
				discountChannelResource.getDiscountIdDiscountChannelsPage(
					id, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				discountChannel1, (List<DiscountChannel>)page1.getItems());

			Page<DiscountChannel> page2 =
				discountChannelResource.getDiscountIdDiscountChannelsPage(
					id, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			assertContains(
				discountChannel2, (List<DiscountChannel>)page2.getItems());

			Page<DiscountChannel> page3 =
				discountChannelResource.getDiscountIdDiscountChannelsPage(
					id, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			assertContains(
				discountChannel3, (List<DiscountChannel>)page3.getItems());
		}
		else {
			Page<DiscountChannel> page1 =
				discountChannelResource.getDiscountIdDiscountChannelsPage(
					id, null, null, Pagination.of(1, totalCount + 2), null);

			List<DiscountChannel> discountChannels1 =
				(List<DiscountChannel>)page1.getItems();

			Assert.assertEquals(
				discountChannels1.toString(), totalCount + 2,
				discountChannels1.size());

			Page<DiscountChannel> page2 =
				discountChannelResource.getDiscountIdDiscountChannelsPage(
					id, null, null, Pagination.of(2, totalCount + 2), null);

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<DiscountChannel> discountChannels2 =
				(List<DiscountChannel>)page2.getItems();

			Assert.assertEquals(
				discountChannels2.toString(), 1, discountChannels2.size());

			Page<DiscountChannel> page3 =
				discountChannelResource.getDiscountIdDiscountChannelsPage(
					id, null, null, Pagination.of(1, (int)totalCount + 3),
					null);

			assertContains(
				discountChannel1, (List<DiscountChannel>)page3.getItems());
			assertContains(
				discountChannel2, (List<DiscountChannel>)page3.getItems());
			assertContains(
				discountChannel3, (List<DiscountChannel>)page3.getItems());
		}
	}

	@Test
	public void testGetDiscountIdDiscountChannelsPageWithSortDateTime()
		throws Exception {

		testGetDiscountIdDiscountChannelsPageWithSort(
			EntityField.Type.DATE_TIME,
			(entityField, discountChannel1, discountChannel2) -> {
				BeanTestUtil.setProperty(
					discountChannel1, entityField.getName(),
					new Date(System.currentTimeMillis() - (2 * Time.MINUTE)));
			});
	}

	@Test
	public void testGetDiscountIdDiscountChannelsPageWithSortDouble()
		throws Exception {

		testGetDiscountIdDiscountChannelsPageWithSort(
			EntityField.Type.DOUBLE,
			(entityField, discountChannel1, discountChannel2) -> {
				BeanTestUtil.setProperty(
					discountChannel1, entityField.getName(), 0.1);
				BeanTestUtil.setProperty(
					discountChannel2, entityField.getName(), 0.5);
			});
	}

	@Test
	public void testGetDiscountIdDiscountChannelsPageWithSortInteger()
		throws Exception {

		testGetDiscountIdDiscountChannelsPageWithSort(
			EntityField.Type.INTEGER,
			(entityField, discountChannel1, discountChannel2) -> {
				BeanTestUtil.setProperty(
					discountChannel1, entityField.getName(), 0);
				BeanTestUtil.setProperty(
					discountChannel2, entityField.getName(), 1);
			});
	}

	@Test
	public void testGetDiscountIdDiscountChannelsPageWithSortString()
		throws Exception {

		testGetDiscountIdDiscountChannelsPageWithSort(
			EntityField.Type.STRING,
			(entityField, discountChannel1, discountChannel2) -> {
				Class<?> clazz = discountChannel1.getClass();

				String entityFieldName = entityField.getName();

				Method method = clazz.getMethod(
					"get" + StringUtil.upperCaseFirstLetter(entityFieldName));

				Class<?> returnType = method.getReturnType();

				if (returnType.isAssignableFrom(Map.class)) {
					BeanTestUtil.setProperty(
						discountChannel1, entityFieldName,
						Collections.singletonMap("Aaa", "Aaa"));
					BeanTestUtil.setProperty(
						discountChannel2, entityFieldName,
						Collections.singletonMap("Bbb", "Bbb"));
				}
				else if (entityFieldName.contains("email")) {
					BeanTestUtil.setProperty(
						discountChannel1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
					BeanTestUtil.setProperty(
						discountChannel2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
				}
				else {
					BeanTestUtil.setProperty(
						discountChannel1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
					BeanTestUtil.setProperty(
						discountChannel2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
				}
			});
	}

	protected void testGetDiscountIdDiscountChannelsPageWithSort(
			EntityField.Type type,
			UnsafeTriConsumer
				<EntityField, DiscountChannel, DiscountChannel, Exception>
					unsafeTriConsumer)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		Long id = testGetDiscountIdDiscountChannelsPage_getId();

		DiscountChannel discountChannel1 = randomDiscountChannel();
		DiscountChannel discountChannel2 = randomDiscountChannel();

		for (EntityField entityField : entityFields) {
			unsafeTriConsumer.accept(
				entityField, discountChannel1, discountChannel2);
		}

		discountChannel1 =
			testGetDiscountIdDiscountChannelsPage_addDiscountChannel(
				id, discountChannel1);

		discountChannel2 =
			testGetDiscountIdDiscountChannelsPage_addDiscountChannel(
				id, discountChannel2);

		Page<DiscountChannel> page =
			discountChannelResource.getDiscountIdDiscountChannelsPage(
				id, null, null, null, null);

		for (EntityField entityField : entityFields) {
			Page<DiscountChannel> ascPage =
				discountChannelResource.getDiscountIdDiscountChannelsPage(
					id, null, null,
					Pagination.of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":asc");

			assertContains(
				discountChannel1, (List<DiscountChannel>)ascPage.getItems());
			assertContains(
				discountChannel2, (List<DiscountChannel>)ascPage.getItems());

			Page<DiscountChannel> descPage =
				discountChannelResource.getDiscountIdDiscountChannelsPage(
					id, null, null,
					Pagination.of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":desc");

			assertContains(
				discountChannel2, (List<DiscountChannel>)descPage.getItems());
			assertContains(
				discountChannel1, (List<DiscountChannel>)descPage.getItems());
		}
	}

	protected DiscountChannel
			testGetDiscountIdDiscountChannelsPage_addDiscountChannel(
				Long id, DiscountChannel discountChannel)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected Long testGetDiscountIdDiscountChannelsPage_getId()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected Long testGetDiscountIdDiscountChannelsPage_getIrrelevantId()
		throws Exception {

		return null;
	}

	@Test
	public void testPostDiscountByExternalReferenceCodeDiscountChannel()
		throws Exception {

		DiscountChannel randomDiscountChannel = randomDiscountChannel();

		DiscountChannel postDiscountChannel =
			testPostDiscountByExternalReferenceCodeDiscountChannel_addDiscountChannel(
				randomDiscountChannel);

		assertEquals(randomDiscountChannel, postDiscountChannel);
		assertValid(postDiscountChannel);
	}

	protected DiscountChannel
			testPostDiscountByExternalReferenceCodeDiscountChannel_addDiscountChannel(
				DiscountChannel discountChannel)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testPostDiscountIdDiscountChannel() throws Exception {
		DiscountChannel randomDiscountChannel = randomDiscountChannel();

		DiscountChannel postDiscountChannel =
			testPostDiscountIdDiscountChannel_addDiscountChannel(
				randomDiscountChannel);

		assertEquals(randomDiscountChannel, postDiscountChannel);
		assertValid(postDiscountChannel);
	}

	protected DiscountChannel
			testPostDiscountIdDiscountChannel_addDiscountChannel(
				DiscountChannel discountChannel)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		DiscountChannel discountChannel1 =
			testBatchEngineDeleteImportTask_addDiscountChannel();

		testBatchEngineDeleteImportTask_deleteDiscountChannel(
			200, null, discountChannel1.getDiscountChannelId());
	}

	protected DiscountChannel
			testBatchEngineDeleteImportTask_addDiscountChannel()
		throws Exception {

		return testDeleteDiscountChannel_addDiscountChannel();
	}

	protected void testBatchEngineDeleteImportTask_deleteDiscountChannel(
			int expectedStatusCode, String externalReferenceCode, Long id,
			String... parameters)
		throws Exception {

		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		httpInvoker.body(
			JSONUtil.putAll(
				JSONUtil.put(
					"externalReferenceCode", () -> externalReferenceCode
				).put(
					"discountChannelId", () -> id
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
					"/o/headless-batch-engine/v1.0/import-task/com.liferay.headless.commerce.admin.pricing.dto.v2_0.DiscountChannel");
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

	protected DiscountChannel testGraphQLDiscountChannel_addDiscountChannel()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected void assertContains(
		DiscountChannel discountChannel,
		List<DiscountChannel> discountChannels) {

		boolean contains = false;

		for (DiscountChannel item : discountChannels) {
			if (equals(discountChannel, item)) {
				contains = true;

				break;
			}
		}

		Assert.assertTrue(
			discountChannels + " does not contain " + discountChannel,
			contains);
	}

	protected void assertHttpResponseStatusCode(
		int expectedHttpResponseStatusCode,
		HttpInvoker.HttpResponse actualHttpResponse) {

		Assert.assertEquals(
			expectedHttpResponseStatusCode, actualHttpResponse.getStatusCode());
	}

	protected void assertEquals(
		DiscountChannel discountChannel1, DiscountChannel discountChannel2) {

		Assert.assertTrue(
			discountChannel1 + " does not equal " + discountChannel2,
			equals(discountChannel1, discountChannel2));
	}

	protected void assertEquals(
		List<DiscountChannel> discountChannels1,
		List<DiscountChannel> discountChannels2) {

		Assert.assertEquals(discountChannels1.size(), discountChannels2.size());

		for (int i = 0; i < discountChannels1.size(); i++) {
			DiscountChannel discountChannel1 = discountChannels1.get(i);
			DiscountChannel discountChannel2 = discountChannels2.get(i);

			assertEquals(discountChannel1, discountChannel2);
		}
	}

	protected void assertEqualsIgnoringOrder(
		List<DiscountChannel> discountChannels1,
		List<DiscountChannel> discountChannels2) {

		Assert.assertEquals(discountChannels1.size(), discountChannels2.size());

		for (DiscountChannel discountChannel1 : discountChannels1) {
			boolean contains = false;

			for (DiscountChannel discountChannel2 : discountChannels2) {
				if (equals(discountChannel1, discountChannel2)) {
					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				discountChannels2 + " does not contain " + discountChannel1,
				contains);
		}
	}

	protected void assertValid(DiscountChannel discountChannel)
		throws Exception {

		boolean valid = true;

		if (discountChannel.getDiscountChannelId() == null) {
			valid = false;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("actions", additionalAssertFieldName)) {
				if (discountChannel.getActions() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("channel", additionalAssertFieldName)) {
				if (discountChannel.getChannel() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"channelExternalReferenceCode",
					additionalAssertFieldName)) {

				if (discountChannel.getChannelExternalReferenceCode() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("channelId", additionalAssertFieldName)) {
				if (discountChannel.getChannelId() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"discountChannelId", additionalAssertFieldName)) {

				if (discountChannel.getDiscountChannelId() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"discountExternalReferenceCode",
					additionalAssertFieldName)) {

				if (discountChannel.getDiscountExternalReferenceCode() ==
						null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals("discountId", additionalAssertFieldName)) {
				if (discountChannel.getDiscountId() == null) {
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

	protected void assertValid(Page<DiscountChannel> page) {
		assertValid(page, Collections.emptyMap());
	}

	protected void assertValid(
		Page<DiscountChannel> page,
		Map<String, Map<String, String>> expectedActions) {

		boolean valid = false;

		java.util.Collection<DiscountChannel> discountChannels =
			page.getItems();

		int size = discountChannels.size();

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

		graphQLFields.add(new GraphQLField("discountChannelId"));

		for (java.lang.reflect.Field field :
				getDeclaredFields(
					com.liferay.headless.commerce.admin.pricing.dto.v2_0.
						DiscountChannel.class)) {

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
		DiscountChannel discountChannel1, DiscountChannel discountChannel2) {

		if (discountChannel1 == discountChannel2) {
			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("actions", additionalAssertFieldName)) {
				if (!equals(
						(Map)discountChannel1.getActions(),
						(Map)discountChannel2.getActions())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("channel", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						discountChannel1.getChannel(),
						discountChannel2.getChannel())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"channelExternalReferenceCode",
					additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						discountChannel1.getChannelExternalReferenceCode(),
						discountChannel2.getChannelExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("channelId", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						discountChannel1.getChannelId(),
						discountChannel2.getChannelId())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"discountChannelId", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						discountChannel1.getDiscountChannelId(),
						discountChannel2.getDiscountChannelId())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"discountExternalReferenceCode",
					additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						discountChannel1.getDiscountExternalReferenceCode(),
						discountChannel2.getDiscountExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("discountId", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						discountChannel1.getDiscountId(),
						discountChannel2.getDiscountId())) {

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

		if (!(_discountChannelResource instanceof EntityModelResource)) {
			throw new UnsupportedOperationException(
				"Resource is not an instance of EntityModelResource");
		}

		EntityModelResource entityModelResource =
			(EntityModelResource)_discountChannelResource;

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
		DiscountChannel discountChannel) {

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
			Object object = discountChannel.getChannelExternalReferenceCode();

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

		if (entityFieldName.equals("discountChannelId")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("discountExternalReferenceCode")) {
			Object object = discountChannel.getDiscountExternalReferenceCode();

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

		if (entityFieldName.equals("discountId")) {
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

	protected DiscountChannel randomDiscountChannel() throws Exception {
		return new DiscountChannel() {
			{
				channelExternalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				channelId = RandomTestUtil.randomLong();
				discountChannelId = RandomTestUtil.randomLong();
				discountExternalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				discountId = RandomTestUtil.randomLong();
			}
		};
	}

	protected DiscountChannel randomIrrelevantDiscountChannel()
		throws Exception {

		DiscountChannel randomIrrelevantDiscountChannel =
			randomDiscountChannel();

		return randomIrrelevantDiscountChannel;
	}

	protected DiscountChannel randomPatchDiscountChannel() throws Exception {
		return randomDiscountChannel();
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

	protected DiscountChannelResource discountChannelResource;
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
		LogFactoryUtil.getLog(BaseDiscountChannelResourceTestCase.class);

	private static Format _format;

	private com.liferay.portal.kernel.model.User _testCompanyAdminUser;

	@Inject
	private com.liferay.headless.commerce.admin.pricing.resource.v2_0.
		DiscountChannelResource _discountChannelResource;

}
// LIFERAY-REST-BUILDER-HASH:-1025234704