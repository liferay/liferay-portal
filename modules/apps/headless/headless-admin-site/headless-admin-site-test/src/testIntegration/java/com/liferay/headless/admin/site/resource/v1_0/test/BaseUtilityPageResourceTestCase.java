/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.site.resource.v1_0.test;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.headless.admin.site.client.dto.v1_0.ContentPageSpecification;
import com.liferay.headless.admin.site.client.dto.v1_0.UtilityPage;
import com.liferay.headless.admin.site.client.http.HttpInvoker;
import com.liferay.headless.admin.site.client.pagination.Page;
import com.liferay.headless.admin.site.client.pagination.Pagination;
import com.liferay.headless.admin.site.client.permission.Permission;
import com.liferay.headless.admin.site.client.resource.v1_0.UtilityPageResource;
import com.liferay.headless.admin.site.client.serdes.v1_0.UtilityPageSerDes;
import com.liferay.headless.batch.engine.client.dto.v1_0.ImportTask;
import com.liferay.headless.batch.engine.client.resource.v1_0.ImportTaskResource;
import com.liferay.petra.function.UnsafeTriConsumer;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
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
 * @author Rubén Pulido
 * @generated
 */
@Generated("")
public abstract class BaseUtilityPageResourceTestCase {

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

		_utilityPageResource.setContextCompany(testCompany);

		_testCompanyAdminUser = UserTestUtil.getAdminUser(
			testCompany.getCompanyId());

		utilityPageResource = UtilityPageResource.builder(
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

		permissionsUtilityPageResource = UtilityPageResource.builder(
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

		UtilityPage utilityPage1 = randomUtilityPage();

		String json = objectMapper.writeValueAsString(utilityPage1);

		UtilityPage utilityPage2 = UtilityPageSerDes.toDTO(json);

		Assert.assertTrue(equals(utilityPage1, utilityPage2));
	}

	@Test
	public void testClientSerDesToJSON() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		UtilityPage utilityPage = randomUtilityPage();

		String json1 = objectMapper.writeValueAsString(utilityPage);
		String json2 = UtilityPageSerDes.toJSON(utilityPage);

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

		UtilityPage utilityPage = randomUtilityPage();

		utilityPage.setExternalReferenceCode(regex);
		utilityPage.setName(regex);
		utilityPage.setUuid(regex);

		String json = UtilityPageSerDes.toJSON(utilityPage);

		Assert.assertFalse(json.contains(regex));

		utilityPage = UtilityPageSerDes.toDTO(json);

		Assert.assertEquals(regex, utilityPage.getExternalReferenceCode());
		Assert.assertEquals(regex, utilityPage.getName());
		Assert.assertEquals(regex, utilityPage.getUuid());
	}

	@Test
	public void testDeleteSiteUtilityPage() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		UtilityPage utilityPage = testDeleteSiteUtilityPage_addUtilityPage();

		assertHttpResponseStatusCode(
			204,
			utilityPageResource.deleteSiteUtilityPageHttpResponse(
				testDeleteSiteUtilityPage_getSiteExternalReferenceCode(),
				utilityPage.getExternalReferenceCode()));

		assertHttpResponseStatusCode(
			404,
			utilityPageResource.getSiteUtilityPageHttpResponse(
				testDeleteSiteUtilityPage_getSiteExternalReferenceCode(),
				utilityPage.getExternalReferenceCode()));
		assertHttpResponseStatusCode(
			404,
			utilityPageResource.getSiteUtilityPageHttpResponse(
				testDeleteSiteUtilityPage_getSiteExternalReferenceCode(), "-"));
	}

	protected UtilityPage testDeleteSiteUtilityPage_addUtilityPage()
		throws Exception {

		return utilityPageResource.postSiteUtilityPage(
			testGroup.getExternalReferenceCode(), randomUtilityPage());
	}

	protected String testDeleteSiteUtilityPage_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	@Test
	public void testGetSiteUtilityPage() throws Exception {
		UtilityPage postUtilityPage = testGetSiteUtilityPage_addUtilityPage();

		UtilityPage getUtilityPage = utilityPageResource.getSiteUtilityPage(
			testGetSiteUtilityPage_getSiteExternalReferenceCode(),
			postUtilityPage.getExternalReferenceCode());

		assertEquals(postUtilityPage, getUtilityPage);
		assertValid(getUtilityPage);

		Assert.assertNull(getUtilityPage.getPermissions());

		getUtilityPage = permissionsUtilityPageResource.getSiteUtilityPage(
			testGetSiteUtilityPage_getSiteExternalReferenceCode(),
			postUtilityPage.getExternalReferenceCode());

		Assert.assertNotNull(getUtilityPage.getPermissions());
	}

	protected UtilityPage testGetSiteUtilityPage_addUtilityPage()
		throws Exception {

		return utilityPageResource.postSiteUtilityPage(
			testGroup.getExternalReferenceCode(), randomUtilityPage());
	}

	protected String testGetSiteUtilityPage_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	@Test
	public void testGetSiteUtilityPagePermissionsPage() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		UtilityPage postUtilityPage =
			testGetSiteUtilityPagePermissionsPage_addUtilityPage();

		Page<Permission> page =
			utilityPageResource.getSiteUtilityPagePermissionsPage(
				testGroup.getExternalReferenceCode(),
				postUtilityPage.getExternalReferenceCode(),
				RoleConstants.GUEST);

		Assert.assertNotNull(page);
	}

	protected UtilityPage testGetSiteUtilityPagePermissionsPage_addUtilityPage()
		throws Exception {

		return utilityPageResource.postSiteUtilityPage(
			testGroup.getExternalReferenceCode(), randomUtilityPage());
	}

	@Test
	public void testGetSiteUtilityPagesPage() throws Exception {
		String siteExternalReferenceCode =
			testGetSiteUtilityPagesPage_getSiteExternalReferenceCode();
		String irrelevantSiteExternalReferenceCode =
			testGetSiteUtilityPagesPage_getIrrelevantSiteExternalReferenceCode();

		Page<UtilityPage> page = utilityPageResource.getSiteUtilityPagesPage(
			siteExternalReferenceCode, null, null, null, Pagination.of(1, 10),
			null);

		long totalCount = page.getTotalCount();

		if (irrelevantSiteExternalReferenceCode != null) {
			UtilityPage irrelevantUtilityPage =
				testGetSiteUtilityPagesPage_addUtilityPage(
					irrelevantSiteExternalReferenceCode,
					randomIrrelevantUtilityPage());

			page = utilityPageResource.getSiteUtilityPagesPage(
				irrelevantSiteExternalReferenceCode, null, null, null,
				Pagination.of(1, (int)totalCount + 1), null);

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantUtilityPage, (List<UtilityPage>)page.getItems());
			assertValid(
				page,
				testGetSiteUtilityPagesPage_getExpectedActions(
					irrelevantSiteExternalReferenceCode));
		}

		UtilityPage utilityPage1 = testGetSiteUtilityPagesPage_addUtilityPage(
			siteExternalReferenceCode, randomUtilityPage());

		UtilityPage utilityPage2 = testGetSiteUtilityPagesPage_addUtilityPage(
			siteExternalReferenceCode, randomUtilityPage());

		page = utilityPageResource.getSiteUtilityPagesPage(
			siteExternalReferenceCode, null, null, null,
			Pagination.of(1, (int)totalCount + 2), null);

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(utilityPage1, (List<UtilityPage>)page.getItems());
		assertContains(utilityPage2, (List<UtilityPage>)page.getItems());
		assertValid(
			page,
			testGetSiteUtilityPagesPage_getExpectedActions(
				siteExternalReferenceCode));

		for (UtilityPage utilityPage : page.getItems()) {
			Assert.assertNull(utilityPage.getPermissions());
		}

		page = permissionsUtilityPageResource.getSiteUtilityPagesPage(
			siteExternalReferenceCode, null, null, null, Pagination.of(1, 10),
			null);

		for (UtilityPage utilityPage : page.getItems()) {
			Assert.assertNotNull(utilityPage.getPermissions());
		}
	}

	protected Map<String, Map<String, String>>
			testGetSiteUtilityPagesPage_getExpectedActions(
				String siteExternalReferenceCode)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		Map createBatchAction = new HashMap<>();
		createBatchAction.put("method", "POST");
		createBatchAction.put(
			"href",
			("http://localhost:" + PortalUtil.getPortalServerPort(false) +
				"/o/headless-admin-site/v1.0/sites/{siteExternalReferenceCode}/utility-pages/batch").
					replace(
						"{siteExternalReferenceCode}",
						String.valueOf(siteExternalReferenceCode)));

		expectedActions.put("createBatch", createBatchAction);

		return expectedActions;
	}

	@Test
	public void testGetSiteUtilityPagesPageWithFilterDateTimeEquals()
		throws Exception {

		List<EntityField> entityFields = getEntityFields(
			EntityField.Type.DATE_TIME);

		if (entityFields.isEmpty()) {
			return;
		}

		String siteExternalReferenceCode =
			testGetSiteUtilityPagesPage_getSiteExternalReferenceCode();

		UtilityPage utilityPage1 = randomUtilityPage();

		utilityPage1 = testGetSiteUtilityPagesPage_addUtilityPage(
			siteExternalReferenceCode, utilityPage1);

		for (EntityField entityField : entityFields) {
			Page<UtilityPage> page =
				utilityPageResource.getSiteUtilityPagesPage(
					siteExternalReferenceCode, null, null,
					getFilterString(entityField, "between", utilityPage1),
					Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(utilityPage1),
				(List<UtilityPage>)page.getItems());
		}
	}

	@Test
	public void testGetSiteUtilityPagesPageWithFilterDoubleEquals()
		throws Exception {

		testGetSiteUtilityPagesPageWithFilter("eq", EntityField.Type.DOUBLE);
	}

	@Test
	public void testGetSiteUtilityPagesPageWithFilterStringContains()
		throws Exception {

		testGetSiteUtilityPagesPageWithFilter(
			"contains", EntityField.Type.STRING);
	}

	@Test
	public void testGetSiteUtilityPagesPageWithFilterStringEquals()
		throws Exception {

		testGetSiteUtilityPagesPageWithFilter("eq", EntityField.Type.STRING);
	}

	@Test
	public void testGetSiteUtilityPagesPageWithFilterStringStartsWith()
		throws Exception {

		testGetSiteUtilityPagesPageWithFilter(
			"startswith", EntityField.Type.STRING);
	}

	protected void testGetSiteUtilityPagesPageWithFilter(
			String operator, EntityField.Type type)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		String siteExternalReferenceCode =
			testGetSiteUtilityPagesPage_getSiteExternalReferenceCode();

		UtilityPage utilityPage1 = testGetSiteUtilityPagesPage_addUtilityPage(
			siteExternalReferenceCode, randomUtilityPage());

		@SuppressWarnings("PMD.UnusedLocalVariable")
		UtilityPage utilityPage2 = testGetSiteUtilityPagesPage_addUtilityPage(
			siteExternalReferenceCode, randomUtilityPage());

		for (EntityField entityField : entityFields) {
			Page<UtilityPage> page =
				utilityPageResource.getSiteUtilityPagesPage(
					siteExternalReferenceCode, null, null,
					getFilterString(entityField, operator, utilityPage1),
					Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(utilityPage1),
				(List<UtilityPage>)page.getItems());
		}
	}

	@Test
	public void testGetSiteUtilityPagesPageWithPagination() throws Exception {
		String siteExternalReferenceCode =
			testGetSiteUtilityPagesPage_getSiteExternalReferenceCode();

		Page<UtilityPage> utilityPagesPage =
			utilityPageResource.getSiteUtilityPagesPage(
				siteExternalReferenceCode, null, null, null, null, null);

		int totalCount = GetterUtil.getInteger(
			utilityPagesPage.getTotalCount());

		UtilityPage utilityPage1 = testGetSiteUtilityPagesPage_addUtilityPage(
			siteExternalReferenceCode, randomUtilityPage());

		UtilityPage utilityPage2 = testGetSiteUtilityPagesPage_addUtilityPage(
			siteExternalReferenceCode, randomUtilityPage());

		UtilityPage utilityPage3 = testGetSiteUtilityPagesPage_addUtilityPage(
			siteExternalReferenceCode, randomUtilityPage());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<UtilityPage> page1 =
				utilityPageResource.getSiteUtilityPagesPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(utilityPage1, (List<UtilityPage>)page1.getItems());

			Page<UtilityPage> page2 =
				utilityPageResource.getSiteUtilityPagesPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			assertContains(utilityPage2, (List<UtilityPage>)page2.getItems());

			Page<UtilityPage> page3 =
				utilityPageResource.getSiteUtilityPagesPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			assertContains(utilityPage3, (List<UtilityPage>)page3.getItems());
		}
		else {
			Page<UtilityPage> page1 =
				utilityPageResource.getSiteUtilityPagesPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(1, totalCount + 2), null);

			List<UtilityPage> utilityPages1 =
				(List<UtilityPage>)page1.getItems();

			Assert.assertEquals(
				utilityPages1.toString(), totalCount + 2, utilityPages1.size());

			Page<UtilityPage> page2 =
				utilityPageResource.getSiteUtilityPagesPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(2, totalCount + 2), null);

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<UtilityPage> utilityPages2 =
				(List<UtilityPage>)page2.getItems();

			Assert.assertEquals(
				utilityPages2.toString(), 1, utilityPages2.size());

			Page<UtilityPage> page3 =
				utilityPageResource.getSiteUtilityPagesPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(1, (int)totalCount + 3), null);

			assertContains(utilityPage1, (List<UtilityPage>)page3.getItems());
			assertContains(utilityPage2, (List<UtilityPage>)page3.getItems());
			assertContains(utilityPage3, (List<UtilityPage>)page3.getItems());
		}
	}

	@Test
	public void testGetSiteUtilityPagesPageWithSortDateTime() throws Exception {
		testGetSiteUtilityPagesPageWithSort(
			EntityField.Type.DATE_TIME,
			(entityField, utilityPage1, utilityPage2) -> {
				BeanTestUtil.setProperty(
					utilityPage1, entityField.getName(),
					new Date(System.currentTimeMillis() - (2 * Time.MINUTE)));
			});
	}

	@Test
	public void testGetSiteUtilityPagesPageWithSortDouble() throws Exception {
		testGetSiteUtilityPagesPageWithSort(
			EntityField.Type.DOUBLE,
			(entityField, utilityPage1, utilityPage2) -> {
				BeanTestUtil.setProperty(
					utilityPage1, entityField.getName(), 0.1);
				BeanTestUtil.setProperty(
					utilityPage2, entityField.getName(), 0.5);
			});
	}

	@Test
	public void testGetSiteUtilityPagesPageWithSortInteger() throws Exception {
		testGetSiteUtilityPagesPageWithSort(
			EntityField.Type.INTEGER,
			(entityField, utilityPage1, utilityPage2) -> {
				BeanTestUtil.setProperty(
					utilityPage1, entityField.getName(), 0);
				BeanTestUtil.setProperty(
					utilityPage2, entityField.getName(), 1);
			});
	}

	@Test
	public void testGetSiteUtilityPagesPageWithSortString() throws Exception {
		testGetSiteUtilityPagesPageWithSort(
			EntityField.Type.STRING,
			(entityField, utilityPage1, utilityPage2) -> {
				Class<?> clazz = utilityPage1.getClass();

				String entityFieldName = entityField.getName();

				Method method = clazz.getMethod(
					"get" + StringUtil.upperCaseFirstLetter(entityFieldName));

				Class<?> returnType = method.getReturnType();

				if (returnType.isAssignableFrom(Map.class)) {
					BeanTestUtil.setProperty(
						utilityPage1, entityFieldName,
						Collections.singletonMap("Aaa", "Aaa"));
					BeanTestUtil.setProperty(
						utilityPage2, entityFieldName,
						Collections.singletonMap("Bbb", "Bbb"));
				}
				else if (entityFieldName.contains("email")) {
					BeanTestUtil.setProperty(
						utilityPage1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
					BeanTestUtil.setProperty(
						utilityPage2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
				}
				else {
					BeanTestUtil.setProperty(
						utilityPage1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
					BeanTestUtil.setProperty(
						utilityPage2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
				}
			});
	}

	protected void testGetSiteUtilityPagesPageWithSort(
			EntityField.Type type,
			UnsafeTriConsumer<EntityField, UtilityPage, UtilityPage, Exception>
				unsafeTriConsumer)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		String siteExternalReferenceCode =
			testGetSiteUtilityPagesPage_getSiteExternalReferenceCode();

		UtilityPage utilityPage1 = randomUtilityPage();
		UtilityPage utilityPage2 = randomUtilityPage();

		for (EntityField entityField : entityFields) {
			unsafeTriConsumer.accept(entityField, utilityPage1, utilityPage2);
		}

		utilityPage1 = testGetSiteUtilityPagesPage_addUtilityPage(
			siteExternalReferenceCode, utilityPage1);

		utilityPage2 = testGetSiteUtilityPagesPage_addUtilityPage(
			siteExternalReferenceCode, utilityPage2);

		Page<UtilityPage> page = utilityPageResource.getSiteUtilityPagesPage(
			siteExternalReferenceCode, null, null, null, null, null);

		for (EntityField entityField : entityFields) {
			Page<UtilityPage> ascPage =
				utilityPageResource.getSiteUtilityPagesPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":asc");

			assertContains(utilityPage1, (List<UtilityPage>)ascPage.getItems());
			assertContains(utilityPage2, (List<UtilityPage>)ascPage.getItems());

			Page<UtilityPage> descPage =
				utilityPageResource.getSiteUtilityPagesPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":desc");

			assertContains(
				utilityPage2, (List<UtilityPage>)descPage.getItems());
			assertContains(
				utilityPage1, (List<UtilityPage>)descPage.getItems());
		}
	}

	protected UtilityPage testGetSiteUtilityPagesPage_addUtilityPage(
			String siteExternalReferenceCode, UtilityPage utilityPage)
		throws Exception {

		return utilityPageResource.postSiteUtilityPage(
			siteExternalReferenceCode, utilityPage);
	}

	protected String testGetSiteUtilityPagesPage_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	protected String
			testGetSiteUtilityPagesPage_getIrrelevantSiteExternalReferenceCode()
		throws Exception {

		return irrelevantGroup.getExternalReferenceCode();
	}

	@Test
	public void testPatchSiteUtilityPage() throws Exception {
		UtilityPage postUtilityPage = testPatchSiteUtilityPage_addUtilityPage();

		UtilityPage randomPatchUtilityPage = randomPatchUtilityPage();

		@SuppressWarnings("PMD.UnusedLocalVariable")
		UtilityPage patchUtilityPage = utilityPageResource.patchSiteUtilityPage(
			null, postUtilityPage.getExternalReferenceCode(),
			randomPatchUtilityPage);

		UtilityPage expectedPatchUtilityPage = postUtilityPage.clone();

		BeanTestUtil.copyProperties(
			randomPatchUtilityPage, expectedPatchUtilityPage);

		UtilityPage getUtilityPage = utilityPageResource.getSiteUtilityPage(
			null, patchUtilityPage.getExternalReferenceCode());

		assertEquals(expectedPatchUtilityPage, getUtilityPage);
		assertValid(getUtilityPage);
	}

	protected UtilityPage testPatchSiteUtilityPage_addUtilityPage()
		throws Exception {

		return utilityPageResource.postSiteUtilityPage(
			testGroup.getExternalReferenceCode(), randomUtilityPage());
	}

	@Test
	public void testPostSiteUtilityPage() throws Exception {
		UtilityPage randomUtilityPage = randomUtilityPage();

		UtilityPage postUtilityPage = testPostSiteUtilityPage_addUtilityPage(
			randomUtilityPage);

		assertEquals(randomUtilityPage, postUtilityPage);
		assertValid(postUtilityPage);

		UtilityPage randomPermissionsUtilityPage1 =
			randomPermissionsUtilityPage();

		UtilityPage postPermissionsUtilityPage1 =
			testPostSiteUtilityPage_addUtilityPage(
				randomPermissionsUtilityPage1);

		Assert.assertNull(postPermissionsUtilityPage1.getPermissions());

		UtilityPage randomPermissionsUtilityPage2 =
			randomPermissionsUtilityPage();

		UtilityPage postPermissionsUtilityPage2 =
			testPostSiteUtilityPage_addPermissionsUtilityPage(
				randomPermissionsUtilityPage2);

		Assert.assertNotNull(postPermissionsUtilityPage2.getPermissions());
	}

	protected UtilityPage testPostSiteUtilityPage_addUtilityPage(
			UtilityPage utilityPage)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected UtilityPage testPostSiteUtilityPage_addPermissionsUtilityPage(
			UtilityPage utilityPage)
		throws Exception {

		return permissionsUtilityPageResource.postSiteUtilityPage(
			testGetSiteUtilityPagesPage_getSiteExternalReferenceCode(),
			utilityPage);
	}

	@Test
	public void testPutSiteUtilityPage() throws Exception {
		UtilityPage postUtilityPage = testPutSiteUtilityPage_addUtilityPage();

		UtilityPage randomUtilityPage = randomUtilityPage();

		UtilityPage putUtilityPage = utilityPageResource.putSiteUtilityPage(
			testPutSiteUtilityPage_getSiteExternalReferenceCode(),
			postUtilityPage.getExternalReferenceCode(), randomUtilityPage);

		assertEquals(randomUtilityPage, putUtilityPage);
		assertValid(putUtilityPage);

		Assert.assertNull(putUtilityPage.getPermissions());

		UtilityPage getUtilityPage = utilityPageResource.getSiteUtilityPage(
			testPutSiteUtilityPage_getSiteExternalReferenceCode(),
			putUtilityPage.getExternalReferenceCode());

		assertEquals(randomUtilityPage, getUtilityPage);
		assertValid(getUtilityPage);

		UtilityPage randomPermissionsUtilityPage =
			randomPermissionsUtilityPage();

		putUtilityPage = utilityPageResource.putSiteUtilityPage(
			testPutSiteUtilityPage_getSiteExternalReferenceCode(),
			postUtilityPage.getExternalReferenceCode(),
			randomPermissionsUtilityPage);

		assertEquals(randomPermissionsUtilityPage, putUtilityPage);
		assertValid(putUtilityPage);

		Assert.assertNull(putUtilityPage.getPermissions());

		putUtilityPage = permissionsUtilityPageResource.putSiteUtilityPage(
			testPutSiteUtilityPage_getSiteExternalReferenceCode(),
			postUtilityPage.getExternalReferenceCode(),
			randomPermissionsUtilityPage);

		Assert.assertNotNull(putUtilityPage.getPermissions());
	}

	protected UtilityPage testPutSiteUtilityPage_addUtilityPage()
		throws Exception {

		return utilityPageResource.postSiteUtilityPage(
			testGroup.getExternalReferenceCode(), randomUtilityPage());
	}

	protected String testPutSiteUtilityPage_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	@Test
	public void testPutSiteUtilityPagePermissionsPage() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		UtilityPage utilityPage =
			testPutSiteUtilityPagePermissionsPage_addUtilityPage();

		@SuppressWarnings("PMD.UnusedLocalVariable")
		com.liferay.portal.kernel.model.Role role = RoleTestUtil.addRole(
			RoleConstants.TYPE_REGULAR);

		assertHttpResponseStatusCode(
			200,
			utilityPageResource.putSiteUtilityPagePermissionsPageHttpResponse(
				testGroup.getExternalReferenceCode(),
				utilityPage.getExternalReferenceCode(),
				new Permission[] {
					new Permission() {
						{
							setActionIds(new String[] {"PERMISSIONS"});
							setRoleName(role.getName());
						}
					}
				}));

		assertHttpResponseStatusCode(
			404,
			utilityPageResource.putSiteUtilityPagePermissionsPageHttpResponse(
				testGroup.getExternalReferenceCode(),
				utilityPage.getExternalReferenceCode(),
				new Permission[] {
					new Permission() {
						{
							setActionIds(new String[] {"-"});
							setRoleName("-");
						}
					}
				}));
	}

	protected UtilityPage testPutSiteUtilityPagePermissionsPage_addUtilityPage()
		throws Exception {

		return utilityPageResource.postSiteUtilityPage(
			testGroup.getExternalReferenceCode(), randomUtilityPage());
	}

	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		UtilityPage utilityPage1 =
			testBatchEngineDeleteImportTask_addSiteUtilityPage();

		testBatchEngineDeleteImportTask_deleteUtilityPage(
			200, utilityPage1.getExternalReferenceCode(),
			"siteExternalReferenceCode", testGroup.getExternalReferenceCode());

		assertHttpResponseStatusCode(
			404,
			utilityPageResource.getSiteUtilityPageHttpResponse(
				testBatchEngineDeleteImportTask_getSiteExternalReferenceCode(),
				utilityPage1.getExternalReferenceCode()));
	}

	protected UtilityPage testBatchEngineDeleteImportTask_addSiteUtilityPage()
		throws Exception {

		return testDeleteSiteUtilityPage_addUtilityPage();
	}

	protected void testBatchEngineDeleteImportTask_deleteUtilityPage(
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
					"/o/headless-batch-engine/v1.0/import-task/com.liferay.headless.admin.site.dto.v1_0.UtilityPage");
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

	protected String
			testBatchEngineDeleteImportTask_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	@Rule
	public SearchTestRule searchTestRule = new SearchTestRule();

	@Test
	public void testPostSiteUtilityPagePageSpecification() throws Exception {
		Assert.assertTrue(true);
	}

	protected void assertContains(
		UtilityPage utilityPage, List<UtilityPage> utilityPages) {

		boolean contains = false;

		for (UtilityPage item : utilityPages) {
			if (equals(utilityPage, item)) {
				contains = true;

				break;
			}
		}

		Assert.assertTrue(
			utilityPages + " does not contain " + utilityPage, contains);
	}

	protected void assertHttpResponseStatusCode(
		int expectedHttpResponseStatusCode,
		HttpInvoker.HttpResponse actualHttpResponse) {

		Assert.assertEquals(
			expectedHttpResponseStatusCode, actualHttpResponse.getStatusCode());
	}

	protected void assertEquals(
		UtilityPage utilityPage1, UtilityPage utilityPage2) {

		Assert.assertTrue(
			utilityPage1 + " does not equal " + utilityPage2,
			equals(utilityPage1, utilityPage2));
	}

	protected void assertEquals(
		List<UtilityPage> utilityPages1, List<UtilityPage> utilityPages2) {

		Assert.assertEquals(utilityPages1.size(), utilityPages2.size());

		for (int i = 0; i < utilityPages1.size(); i++) {
			UtilityPage utilityPage1 = utilityPages1.get(i);
			UtilityPage utilityPage2 = utilityPages2.get(i);

			assertEquals(utilityPage1, utilityPage2);
		}
	}

	protected void assertEquals(
		ContentPageSpecification contentPageSpecification1,
		ContentPageSpecification contentPageSpecification2) {

		Assert.assertTrue(
			contentPageSpecification1 + " does not equal " +
				contentPageSpecification2,
			equals(contentPageSpecification1, contentPageSpecification2));
	}

	protected void assertEqualsIgnoringOrder(
		List<UtilityPage> utilityPages1, List<UtilityPage> utilityPages2) {

		Assert.assertEquals(utilityPages1.size(), utilityPages2.size());

		for (UtilityPage utilityPage1 : utilityPages1) {
			boolean contains = false;

			for (UtilityPage utilityPage2 : utilityPages2) {
				if (equals(utilityPage1, utilityPage2)) {
					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				utilityPages2 + " does not contain " + utilityPage1, contains);
		}
	}

	protected void assertValid(UtilityPage utilityPage) throws Exception {
		boolean valid = true;

		if (utilityPage.getDateCreated() == null) {
			valid = false;
		}

		if (utilityPage.getDateModified() == null) {
			valid = false;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("creator", additionalAssertFieldName)) {
				if (utilityPage.getCreator() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("datePublished", additionalAssertFieldName)) {
				if (utilityPage.getDatePublished() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (utilityPage.getExternalReferenceCode() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"friendlyUrlHistory", additionalAssertFieldName)) {

				if (utilityPage.getFriendlyUrlHistory() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"friendlyUrlPath_i18n", additionalAssertFieldName)) {

				if (utilityPage.getFriendlyUrlPath_i18n() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("markedAsDefault", additionalAssertFieldName)) {
				if (utilityPage.getMarkedAsDefault() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("name", additionalAssertFieldName)) {
				if (utilityPage.getName() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"pageSpecifications", additionalAssertFieldName)) {

				if (utilityPage.getPageSpecifications() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("permissions", additionalAssertFieldName)) {
				if (utilityPage.getPermissions() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("status", additionalAssertFieldName)) {
				if (utilityPage.getStatus() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"thumbnailURLReference", additionalAssertFieldName)) {

				if (utilityPage.getThumbnailURLReference() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("type", additionalAssertFieldName)) {
				if (utilityPage.getType() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"utilityPageSettings", additionalAssertFieldName)) {

				if (utilityPage.getUtilityPageSettings() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("uuid", additionalAssertFieldName)) {
				if (utilityPage.getUuid() == null) {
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

	protected void assertValid(Page<UtilityPage> page) {
		assertValid(page, Collections.emptyMap());
	}

	protected void assertValid(
		Page<UtilityPage> page,
		Map<String, Map<String, String>> expectedActions) {

		boolean valid = false;

		java.util.Collection<UtilityPage> utilityPages = page.getItems();

		int size = utilityPages.size();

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

	protected void assertValid(
		ContentPageSpecification contentPageSpecification) {

		boolean valid = true;

		for (String additionalAssertFieldName :
				getAdditionalContentPageSpecificationAssertFieldNames()) {

			if (Objects.equals(
					"draftContentPageSpecificationExternalReferenceCode",
					additionalAssertFieldName)) {

				if (contentPageSpecification.
						getDraftContentPageSpecificationExternalReferenceCode() ==
							null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals("pageExperiences", additionalAssertFieldName)) {
				if (contentPageSpecification.getPageExperiences() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("settings", additionalAssertFieldName)) {
				if (contentPageSpecification.getSettings() == null) {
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

	protected String[] getAdditionalAssertFieldNames() {
		return new String[0];
	}

	protected String[] getAdditionalContentPageSpecificationAssertFieldNames() {
		return new String[0];
	}

	protected List<GraphQLField> getGraphQLFields() throws Exception {
		List<GraphQLField> graphQLFields = new ArrayList<>();

		graphQLFields.add(new GraphQLField("externalReferenceCode"));

		for (java.lang.reflect.Field field :
				getDeclaredFields(
					com.liferay.headless.admin.site.dto.v1_0.UtilityPage.
						class)) {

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
		UtilityPage utilityPage1, UtilityPage utilityPage2) {

		if (utilityPage1 == utilityPage2) {
			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("creator", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						utilityPage1.getCreator(), utilityPage2.getCreator())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("dateCreated", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						utilityPage1.getDateCreated(),
						utilityPage2.getDateCreated())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("dateModified", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						utilityPage1.getDateModified(),
						utilityPage2.getDateModified())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("datePublished", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						utilityPage1.getDatePublished(),
						utilityPage2.getDatePublished())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						utilityPage1.getExternalReferenceCode(),
						utilityPage2.getExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"friendlyUrlHistory", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						utilityPage1.getFriendlyUrlHistory(),
						utilityPage2.getFriendlyUrlHistory())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"friendlyUrlPath_i18n", additionalAssertFieldName)) {

				if (!equals(
						(Map)utilityPage1.getFriendlyUrlPath_i18n(),
						(Map)utilityPage2.getFriendlyUrlPath_i18n())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("markedAsDefault", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						utilityPage1.getMarkedAsDefault(),
						utilityPage2.getMarkedAsDefault())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("name", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						utilityPage1.getName(), utilityPage2.getName())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"pageSpecifications", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						utilityPage1.getPageSpecifications(),
						utilityPage2.getPageSpecifications())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("permissions", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						utilityPage1.getPermissions(),
						utilityPage2.getPermissions())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("status", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						utilityPage1.getStatus(), utilityPage2.getStatus())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"thumbnailURLReference", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						utilityPage1.getThumbnailURLReference(),
						utilityPage2.getThumbnailURLReference())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("type", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						utilityPage1.getType(), utilityPage2.getType())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"utilityPageSettings", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						utilityPage1.getUtilityPageSettings(),
						utilityPage2.getUtilityPageSettings())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("uuid", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						utilityPage1.getUuid(), utilityPage2.getUuid())) {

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

	protected boolean equals(
		ContentPageSpecification contentPageSpecification1,
		ContentPageSpecification contentPageSpecification2) {

		if (contentPageSpecification1 == contentPageSpecification2) {
			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalContentPageSpecificationAssertFieldNames()) {

			if (Objects.equals(
					"draftContentPageSpecificationExternalReferenceCode",
					additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						contentPageSpecification1.
							getDraftContentPageSpecificationExternalReferenceCode(),
						contentPageSpecification2.
							getDraftContentPageSpecificationExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("pageExperiences", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						contentPageSpecification1.getPageExperiences(),
						contentPageSpecification2.getPageExperiences())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("settings", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						contentPageSpecification1.getSettings(),
						contentPageSpecification2.getSettings())) {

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

		if (!(_utilityPageResource instanceof EntityModelResource)) {
			throw new UnsupportedOperationException(
				"Resource is not an instance of EntityModelResource");
		}

		EntityModelResource entityModelResource =
			(EntityModelResource)_utilityPageResource;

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
		EntityField entityField, String operator, UtilityPage utilityPage) {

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
				Date date = utilityPage.getDateCreated();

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

				sb.append(_format.format(utilityPage.getDateCreated()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("dateModified")) {
			if (operator.equals("between")) {
				Date date = utilityPage.getDateModified();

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

				sb.append(_format.format(utilityPage.getDateModified()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("datePublished")) {
			if (operator.equals("between")) {
				Date date = utilityPage.getDatePublished();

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

				sb.append(_format.format(utilityPage.getDatePublished()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("externalReferenceCode")) {
			Object object = utilityPage.getExternalReferenceCode();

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

		if (entityFieldName.equals("friendlyUrlHistory")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("friendlyUrlPath_i18n")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("markedAsDefault")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("name")) {
			Object object = utilityPage.getName();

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

		if (entityFieldName.equals("pageSpecifications")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("permissions")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("status")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("thumbnailURLReference")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("type")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("utilityPageSettings")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("uuid")) {
			Object object = utilityPage.getUuid();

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

	protected UtilityPage randomUtilityPage() throws Exception {
		return new UtilityPage() {
			{
				dateCreated = RandomTestUtil.nextDate();
				dateModified = RandomTestUtil.nextDate();
				datePublished = RandomTestUtil.nextDate();
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				markedAsDefault = RandomTestUtil.randomBoolean();
				name = StringUtil.toLowerCase(RandomTestUtil.randomString());
				uuid = StringUtil.toLowerCase(RandomTestUtil.randomString());
			}
		};
	}

	protected UtilityPage randomIrrelevantUtilityPage() throws Exception {
		UtilityPage randomIrrelevantUtilityPage = randomUtilityPage();

		return randomIrrelevantUtilityPage;
	}

	protected UtilityPage randomPatchUtilityPage() throws Exception {
		return randomUtilityPage();
	}

	protected UtilityPage randomPermissionsUtilityPage() throws Exception {
		UtilityPage utilityPage = randomUtilityPage();

		com.liferay.portal.kernel.model.Role role = RoleTestUtil.addRole(
			RoleConstants.TYPE_REGULAR);

		utilityPage.setPermissions(
			new Permission[] {
				new Permission() {
					{
						setActionIds(new String[] {"VIEW"});
						setRoleName(role.getName());
					}
				}
			});

		return utilityPage;
	}

	protected ContentPageSpecification randomContentPageSpecification()
		throws Exception {

		return new ContentPageSpecification() {
			{
				draftContentPageSpecificationExternalReferenceCode =
					RandomTestUtil.randomString();
			}
		};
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

	protected UtilityPageResource utilityPageResource;
	protected ImportTaskResource importTaskResource;
	protected com.liferay.portal.kernel.model.Group irrelevantGroup;
	protected UtilityPageResource permissionsUtilityPageResource;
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
		LogFactoryUtil.getLog(BaseUtilityPageResourceTestCase.class);

	private static Format _format;

	private com.liferay.portal.kernel.model.User _testCompanyAdminUser;

	@Inject
	private com.liferay.headless.admin.site.resource.v1_0.UtilityPageResource
		_utilityPageResource;

}
// LIFERAY-REST-BUILDER-HASH:-1204096208