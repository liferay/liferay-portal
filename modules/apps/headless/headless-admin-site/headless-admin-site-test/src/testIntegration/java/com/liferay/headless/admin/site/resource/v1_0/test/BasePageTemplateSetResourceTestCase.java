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

import com.liferay.headless.admin.site.client.dto.v1_0.PageTemplateSet;
import com.liferay.headless.admin.site.client.http.HttpInvoker;
import com.liferay.headless.admin.site.client.pagination.Page;
import com.liferay.headless.admin.site.client.pagination.Pagination;
import com.liferay.headless.admin.site.client.permission.Permission;
import com.liferay.headless.admin.site.client.resource.v1_0.PageTemplateSetResource;
import com.liferay.headless.admin.site.client.serdes.v1_0.PageTemplateSetSerDes;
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
public abstract class BasePageTemplateSetResourceTestCase {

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

		_pageTemplateSetResource.setContextCompany(testCompany);

		_testCompanyAdminUser = UserTestUtil.getAdminUser(
			testCompany.getCompanyId());

		pageTemplateSetResource = PageTemplateSetResource.builder(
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

		permissionsPageTemplateSetResource = PageTemplateSetResource.builder(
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

		PageTemplateSet pageTemplateSet1 = randomPageTemplateSet();

		String json = objectMapper.writeValueAsString(pageTemplateSet1);

		PageTemplateSet pageTemplateSet2 = PageTemplateSetSerDes.toDTO(json);

		Assert.assertTrue(equals(pageTemplateSet1, pageTemplateSet2));
	}

	@Test
	public void testClientSerDesToJSON() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		PageTemplateSet pageTemplateSet = randomPageTemplateSet();

		String json1 = objectMapper.writeValueAsString(pageTemplateSet);
		String json2 = PageTemplateSetSerDes.toJSON(pageTemplateSet);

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

		PageTemplateSet pageTemplateSet = randomPageTemplateSet();

		pageTemplateSet.setDescription(regex);
		pageTemplateSet.setExternalReferenceCode(regex);
		pageTemplateSet.setKey(regex);
		pageTemplateSet.setName(regex);
		pageTemplateSet.setUuid(regex);

		String json = PageTemplateSetSerDes.toJSON(pageTemplateSet);

		Assert.assertFalse(json.contains(regex));

		pageTemplateSet = PageTemplateSetSerDes.toDTO(json);

		Assert.assertEquals(regex, pageTemplateSet.getDescription());
		Assert.assertEquals(regex, pageTemplateSet.getExternalReferenceCode());
		Assert.assertEquals(regex, pageTemplateSet.getKey());
		Assert.assertEquals(regex, pageTemplateSet.getName());
		Assert.assertEquals(regex, pageTemplateSet.getUuid());
	}

	@Test
	public void testDeleteDesignLibraryPageTemplateSet() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		PageTemplateSet pageTemplateSet =
			testDeleteDesignLibraryPageTemplateSet_addPageTemplateSet();

		assertHttpResponseStatusCode(
			204,
			pageTemplateSetResource.
				deleteDesignLibraryPageTemplateSetHttpResponse(
					testDeleteDesignLibraryPageTemplateSet_getDesignLibraryExternalReferenceCode(),
					pageTemplateSet.getExternalReferenceCode()));

		assertHttpResponseStatusCode(
			404,
			pageTemplateSetResource.getDesignLibraryPageTemplateSetHttpResponse(
				testDeleteDesignLibraryPageTemplateSet_getDesignLibraryExternalReferenceCode(),
				pageTemplateSet.getExternalReferenceCode()));
		assertHttpResponseStatusCode(
			404,
			pageTemplateSetResource.getDesignLibraryPageTemplateSetHttpResponse(
				testDeleteDesignLibraryPageTemplateSet_getDesignLibraryExternalReferenceCode(),
				"-"));
	}

	protected PageTemplateSet
			testDeleteDesignLibraryPageTemplateSet_addPageTemplateSet()
		throws Exception {

		return pageTemplateSetResource.postSitePageTemplateSet(
			testGroup.getExternalReferenceCode(), randomPageTemplateSet());
	}

	protected String
			testDeleteDesignLibraryPageTemplateSet_getDesignLibraryExternalReferenceCode()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testDeleteSitePageTemplateSet() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		PageTemplateSet pageTemplateSet =
			testDeleteSitePageTemplateSet_addPageTemplateSet();

		assertHttpResponseStatusCode(
			204,
			pageTemplateSetResource.deleteSitePageTemplateSetHttpResponse(
				testDeleteSitePageTemplateSet_getSiteExternalReferenceCode(),
				pageTemplateSet.getExternalReferenceCode()));

		assertHttpResponseStatusCode(
			404,
			pageTemplateSetResource.getSitePageTemplateSetHttpResponse(
				testDeleteSitePageTemplateSet_getSiteExternalReferenceCode(),
				pageTemplateSet.getExternalReferenceCode()));
		assertHttpResponseStatusCode(
			404,
			pageTemplateSetResource.getSitePageTemplateSetHttpResponse(
				testDeleteSitePageTemplateSet_getSiteExternalReferenceCode(),
				"-"));
	}

	protected PageTemplateSet testDeleteSitePageTemplateSet_addPageTemplateSet()
		throws Exception {

		return pageTemplateSetResource.postSitePageTemplateSet(
			testGroup.getExternalReferenceCode(), randomPageTemplateSet());
	}

	protected String
			testDeleteSitePageTemplateSet_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	@Test
	public void testGetDesignLibraryPageTemplateSet() throws Exception {
		PageTemplateSet postPageTemplateSet =
			testGetDesignLibraryPageTemplateSet_addPageTemplateSet();

		PageTemplateSet getPageTemplateSet =
			pageTemplateSetResource.getDesignLibraryPageTemplateSet(
				testGetDesignLibraryPageTemplateSet_getDesignLibraryExternalReferenceCode(),
				postPageTemplateSet.getExternalReferenceCode());

		assertEquals(postPageTemplateSet, getPageTemplateSet);
		assertValid(getPageTemplateSet);
	}

	protected PageTemplateSet
			testGetDesignLibraryPageTemplateSet_addPageTemplateSet()
		throws Exception {

		return pageTemplateSetResource.postSitePageTemplateSet(
			testGroup.getExternalReferenceCode(), randomPageTemplateSet());
	}

	protected String
			testGetDesignLibraryPageTemplateSet_getDesignLibraryExternalReferenceCode()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testGetDesignLibraryPageTemplateSetPermissionsPage()
		throws Exception {

		@SuppressWarnings("PMD.UnusedLocalVariable")
		PageTemplateSet postPageTemplateSet =
			testGetDesignLibraryPageTemplateSetPermissionsPage_addPageTemplateSet();

		Page<Permission> page =
			pageTemplateSetResource.
				getDesignLibraryPageTemplateSetPermissionsPage(
					null, postPageTemplateSet.getExternalReferenceCode(),
					RoleConstants.GUEST);

		Assert.assertNotNull(page);
	}

	protected PageTemplateSet
			testGetDesignLibraryPageTemplateSetPermissionsPage_addPageTemplateSet()
		throws Exception {

		return pageTemplateSetResource.postSitePageTemplateSet(
			testGroup.getExternalReferenceCode(), randomPageTemplateSet());
	}

	@Test
	public void testGetDesignLibraryPageTemplateSetsPage() throws Exception {
		String designLibraryExternalReferenceCode =
			testGetDesignLibraryPageTemplateSetsPage_getDesignLibraryExternalReferenceCode();
		String irrelevantDesignLibraryExternalReferenceCode =
			testGetDesignLibraryPageTemplateSetsPage_getIrrelevantDesignLibraryExternalReferenceCode();

		Page<PageTemplateSet> page =
			pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
				designLibraryExternalReferenceCode, null, null, null,
				Pagination.of(1, 10), null);

		long totalCount = page.getTotalCount();

		if (irrelevantDesignLibraryExternalReferenceCode != null) {
			PageTemplateSet irrelevantPageTemplateSet =
				testGetDesignLibraryPageTemplateSetsPage_addPageTemplateSet(
					irrelevantDesignLibraryExternalReferenceCode,
					randomIrrelevantPageTemplateSet());

			page = pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
				irrelevantDesignLibraryExternalReferenceCode, null, null, null,
				Pagination.of(1, (int)totalCount + 1), null);

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantPageTemplateSet,
				(List<PageTemplateSet>)page.getItems());
			assertValid(
				page,
				testGetDesignLibraryPageTemplateSetsPage_getExpectedActions(
					irrelevantDesignLibraryExternalReferenceCode));
		}

		PageTemplateSet pageTemplateSet1 =
			testGetDesignLibraryPageTemplateSetsPage_addPageTemplateSet(
				designLibraryExternalReferenceCode, randomPageTemplateSet());

		PageTemplateSet pageTemplateSet2 =
			testGetDesignLibraryPageTemplateSetsPage_addPageTemplateSet(
				designLibraryExternalReferenceCode, randomPageTemplateSet());

		page = pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
			designLibraryExternalReferenceCode, null, null, null,
			Pagination.of(1, (int)totalCount + 2), null);

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			pageTemplateSet1, (List<PageTemplateSet>)page.getItems());
		assertContains(
			pageTemplateSet2, (List<PageTemplateSet>)page.getItems());
		assertValid(
			page,
			testGetDesignLibraryPageTemplateSetsPage_getExpectedActions(
				designLibraryExternalReferenceCode));
	}

	protected Map<String, Map<String, String>>
			testGetDesignLibraryPageTemplateSetsPage_getExpectedActions(
				String designLibraryExternalReferenceCode)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetDesignLibraryPageTemplateSetsPageWithFilterDateTimeEquals()
		throws Exception {

		List<EntityField> entityFields = getEntityFields(
			EntityField.Type.DATE_TIME);

		if (entityFields.isEmpty()) {
			return;
		}

		String designLibraryExternalReferenceCode =
			testGetDesignLibraryPageTemplateSetsPage_getDesignLibraryExternalReferenceCode();

		PageTemplateSet pageTemplateSet1 = randomPageTemplateSet();

		pageTemplateSet1 =
			testGetDesignLibraryPageTemplateSetsPage_addPageTemplateSet(
				designLibraryExternalReferenceCode, pageTemplateSet1);

		for (EntityField entityField : entityFields) {
			Page<PageTemplateSet> page =
				pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
					designLibraryExternalReferenceCode, null, null,
					getFilterString(entityField, "between", pageTemplateSet1),
					Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(pageTemplateSet1),
				(List<PageTemplateSet>)page.getItems());
		}
	}

	@Test
	public void testGetDesignLibraryPageTemplateSetsPageWithFilterDoubleEquals()
		throws Exception {

		testGetDesignLibraryPageTemplateSetsPageWithFilter(
			"eq", EntityField.Type.DOUBLE);
	}

	@Test
	public void testGetDesignLibraryPageTemplateSetsPageWithFilterStringContains()
		throws Exception {

		testGetDesignLibraryPageTemplateSetsPageWithFilter(
			"contains", EntityField.Type.STRING);
	}

	@Test
	public void testGetDesignLibraryPageTemplateSetsPageWithFilterStringEquals()
		throws Exception {

		testGetDesignLibraryPageTemplateSetsPageWithFilter(
			"eq", EntityField.Type.STRING);
	}

	@Test
	public void testGetDesignLibraryPageTemplateSetsPageWithFilterStringStartsWith()
		throws Exception {

		testGetDesignLibraryPageTemplateSetsPageWithFilter(
			"startswith", EntityField.Type.STRING);
	}

	protected void testGetDesignLibraryPageTemplateSetsPageWithFilter(
			String operator, EntityField.Type type)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		String designLibraryExternalReferenceCode =
			testGetDesignLibraryPageTemplateSetsPage_getDesignLibraryExternalReferenceCode();

		PageTemplateSet pageTemplateSet1 =
			testGetDesignLibraryPageTemplateSetsPage_addPageTemplateSet(
				designLibraryExternalReferenceCode, randomPageTemplateSet());

		@SuppressWarnings("PMD.UnusedLocalVariable")
		PageTemplateSet pageTemplateSet2 =
			testGetDesignLibraryPageTemplateSetsPage_addPageTemplateSet(
				designLibraryExternalReferenceCode, randomPageTemplateSet());

		for (EntityField entityField : entityFields) {
			Page<PageTemplateSet> page =
				pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
					designLibraryExternalReferenceCode, null, null,
					getFilterString(entityField, operator, pageTemplateSet1),
					Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(pageTemplateSet1),
				(List<PageTemplateSet>)page.getItems());
		}
	}

	@Test
	public void testGetDesignLibraryPageTemplateSetsPageWithPagination()
		throws Exception {

		String designLibraryExternalReferenceCode =
			testGetDesignLibraryPageTemplateSetsPage_getDesignLibraryExternalReferenceCode();

		Page<PageTemplateSet> pageTemplateSetsPage =
			pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
				designLibraryExternalReferenceCode, null, null, null, null,
				null);

		int totalCount = GetterUtil.getInteger(
			pageTemplateSetsPage.getTotalCount());

		PageTemplateSet pageTemplateSet1 =
			testGetDesignLibraryPageTemplateSetsPage_addPageTemplateSet(
				designLibraryExternalReferenceCode, randomPageTemplateSet());

		PageTemplateSet pageTemplateSet2 =
			testGetDesignLibraryPageTemplateSetsPage_addPageTemplateSet(
				designLibraryExternalReferenceCode, randomPageTemplateSet());

		PageTemplateSet pageTemplateSet3 =
			testGetDesignLibraryPageTemplateSetsPage_addPageTemplateSet(
				designLibraryExternalReferenceCode, randomPageTemplateSet());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<PageTemplateSet> page1 =
				pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
					designLibraryExternalReferenceCode, null, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				pageTemplateSet1, (List<PageTemplateSet>)page1.getItems());

			Page<PageTemplateSet> page2 =
				pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
					designLibraryExternalReferenceCode, null, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			assertContains(
				pageTemplateSet2, (List<PageTemplateSet>)page2.getItems());

			Page<PageTemplateSet> page3 =
				pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
					designLibraryExternalReferenceCode, null, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			assertContains(
				pageTemplateSet3, (List<PageTemplateSet>)page3.getItems());
		}
		else {
			Page<PageTemplateSet> page1 =
				pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
					designLibraryExternalReferenceCode, null, null, null,
					Pagination.of(1, totalCount + 2), null);

			List<PageTemplateSet> pageTemplateSets1 =
				(List<PageTemplateSet>)page1.getItems();

			Assert.assertEquals(
				pageTemplateSets1.toString(), totalCount + 2,
				pageTemplateSets1.size());

			Page<PageTemplateSet> page2 =
				pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
					designLibraryExternalReferenceCode, null, null, null,
					Pagination.of(2, totalCount + 2), null);

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<PageTemplateSet> pageTemplateSets2 =
				(List<PageTemplateSet>)page2.getItems();

			Assert.assertEquals(
				pageTemplateSets2.toString(), 1, pageTemplateSets2.size());

			Page<PageTemplateSet> page3 =
				pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
					designLibraryExternalReferenceCode, null, null, null,
					Pagination.of(1, (int)totalCount + 3), null);

			assertContains(
				pageTemplateSet1, (List<PageTemplateSet>)page3.getItems());
			assertContains(
				pageTemplateSet2, (List<PageTemplateSet>)page3.getItems());
			assertContains(
				pageTemplateSet3, (List<PageTemplateSet>)page3.getItems());
		}
	}

	@Test
	public void testGetDesignLibraryPageTemplateSetsPageWithSortDateTime()
		throws Exception {

		testGetDesignLibraryPageTemplateSetsPageWithSort(
			EntityField.Type.DATE_TIME,
			(entityField, pageTemplateSet1, pageTemplateSet2) -> {
				BeanTestUtil.setProperty(
					pageTemplateSet1, entityField.getName(),
					new Date(System.currentTimeMillis() - (2 * Time.MINUTE)));
			});
	}

	@Test
	public void testGetDesignLibraryPageTemplateSetsPageWithSortDouble()
		throws Exception {

		testGetDesignLibraryPageTemplateSetsPageWithSort(
			EntityField.Type.DOUBLE,
			(entityField, pageTemplateSet1, pageTemplateSet2) -> {
				BeanTestUtil.setProperty(
					pageTemplateSet1, entityField.getName(), 0.1);
				BeanTestUtil.setProperty(
					pageTemplateSet2, entityField.getName(), 0.5);
			});
	}

	@Test
	public void testGetDesignLibraryPageTemplateSetsPageWithSortInteger()
		throws Exception {

		testGetDesignLibraryPageTemplateSetsPageWithSort(
			EntityField.Type.INTEGER,
			(entityField, pageTemplateSet1, pageTemplateSet2) -> {
				BeanTestUtil.setProperty(
					pageTemplateSet1, entityField.getName(), 0);
				BeanTestUtil.setProperty(
					pageTemplateSet2, entityField.getName(), 1);
			});
	}

	@Test
	public void testGetDesignLibraryPageTemplateSetsPageWithSortString()
		throws Exception {

		testGetDesignLibraryPageTemplateSetsPageWithSort(
			EntityField.Type.STRING,
			(entityField, pageTemplateSet1, pageTemplateSet2) -> {
				Class<?> clazz = pageTemplateSet1.getClass();

				String entityFieldName = entityField.getName();

				Method method = clazz.getMethod(
					"get" + StringUtil.upperCaseFirstLetter(entityFieldName));

				Class<?> returnType = method.getReturnType();

				if (returnType.isAssignableFrom(Map.class)) {
					BeanTestUtil.setProperty(
						pageTemplateSet1, entityFieldName,
						Collections.singletonMap("Aaa", "Aaa"));
					BeanTestUtil.setProperty(
						pageTemplateSet2, entityFieldName,
						Collections.singletonMap("Bbb", "Bbb"));
				}
				else if (entityFieldName.contains("email")) {
					BeanTestUtil.setProperty(
						pageTemplateSet1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
					BeanTestUtil.setProperty(
						pageTemplateSet2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
				}
				else {
					BeanTestUtil.setProperty(
						pageTemplateSet1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
					BeanTestUtil.setProperty(
						pageTemplateSet2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
				}
			});
	}

	protected void testGetDesignLibraryPageTemplateSetsPageWithSort(
			EntityField.Type type,
			UnsafeTriConsumer
				<EntityField, PageTemplateSet, PageTemplateSet, Exception>
					unsafeTriConsumer)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		String designLibraryExternalReferenceCode =
			testGetDesignLibraryPageTemplateSetsPage_getDesignLibraryExternalReferenceCode();

		PageTemplateSet pageTemplateSet1 = randomPageTemplateSet();
		PageTemplateSet pageTemplateSet2 = randomPageTemplateSet();

		for (EntityField entityField : entityFields) {
			unsafeTriConsumer.accept(
				entityField, pageTemplateSet1, pageTemplateSet2);
		}

		pageTemplateSet1 =
			testGetDesignLibraryPageTemplateSetsPage_addPageTemplateSet(
				designLibraryExternalReferenceCode, pageTemplateSet1);

		pageTemplateSet2 =
			testGetDesignLibraryPageTemplateSetsPage_addPageTemplateSet(
				designLibraryExternalReferenceCode, pageTemplateSet2);

		Page<PageTemplateSet> page =
			pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
				designLibraryExternalReferenceCode, null, null, null, null,
				null);

		for (EntityField entityField : entityFields) {
			Page<PageTemplateSet> ascPage =
				pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
					designLibraryExternalReferenceCode, null, null, null,
					Pagination.of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":asc");

			assertContains(
				pageTemplateSet1, (List<PageTemplateSet>)ascPage.getItems());
			assertContains(
				pageTemplateSet2, (List<PageTemplateSet>)ascPage.getItems());

			Page<PageTemplateSet> descPage =
				pageTemplateSetResource.getDesignLibraryPageTemplateSetsPage(
					designLibraryExternalReferenceCode, null, null, null,
					Pagination.of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":desc");

			assertContains(
				pageTemplateSet2, (List<PageTemplateSet>)descPage.getItems());
			assertContains(
				pageTemplateSet1, (List<PageTemplateSet>)descPage.getItems());
		}
	}

	protected PageTemplateSet
			testGetDesignLibraryPageTemplateSetsPage_addPageTemplateSet(
				String designLibraryExternalReferenceCode,
				PageTemplateSet pageTemplateSet)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected String
			testGetDesignLibraryPageTemplateSetsPage_getDesignLibraryExternalReferenceCode()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected String
			testGetDesignLibraryPageTemplateSetsPage_getIrrelevantDesignLibraryExternalReferenceCode()
		throws Exception {

		return null;
	}

	@Test
	public void testGetSitePageTemplateSet() throws Exception {
		PageTemplateSet postPageTemplateSet =
			testGetSitePageTemplateSet_addPageTemplateSet();

		PageTemplateSet getPageTemplateSet =
			pageTemplateSetResource.getSitePageTemplateSet(
				testGetSitePageTemplateSet_getSiteExternalReferenceCode(),
				postPageTemplateSet.getExternalReferenceCode());

		assertEquals(postPageTemplateSet, getPageTemplateSet);
		assertValid(getPageTemplateSet);

		Assert.assertNull(getPageTemplateSet.getPermissions());

		getPageTemplateSet =
			permissionsPageTemplateSetResource.getSitePageTemplateSet(
				testGetSitePageTemplateSet_getSiteExternalReferenceCode(),
				postPageTemplateSet.getExternalReferenceCode());

		Assert.assertNotNull(getPageTemplateSet.getPermissions());
	}

	protected PageTemplateSet testGetSitePageTemplateSet_addPageTemplateSet()
		throws Exception {

		return pageTemplateSetResource.postSitePageTemplateSet(
			testGroup.getExternalReferenceCode(), randomPageTemplateSet());
	}

	protected String testGetSitePageTemplateSet_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	@Test
	public void testGetSitePageTemplateSetPermissionsPage() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		PageTemplateSet postPageTemplateSet =
			testGetSitePageTemplateSetPermissionsPage_addPageTemplateSet();

		Page<Permission> page =
			pageTemplateSetResource.getSitePageTemplateSetPermissionsPage(
				testGroup.getExternalReferenceCode(),
				postPageTemplateSet.getExternalReferenceCode(),
				RoleConstants.GUEST);

		Assert.assertNotNull(page);
	}

	protected PageTemplateSet
			testGetSitePageTemplateSetPermissionsPage_addPageTemplateSet()
		throws Exception {

		return pageTemplateSetResource.postSitePageTemplateSet(
			testGroup.getExternalReferenceCode(), randomPageTemplateSet());
	}

	@Test
	public void testGetSitePageTemplateSetsPage() throws Exception {
		String siteExternalReferenceCode =
			testGetSitePageTemplateSetsPage_getSiteExternalReferenceCode();
		String irrelevantSiteExternalReferenceCode =
			testGetSitePageTemplateSetsPage_getIrrelevantSiteExternalReferenceCode();

		Page<PageTemplateSet> page =
			pageTemplateSetResource.getSitePageTemplateSetsPage(
				siteExternalReferenceCode, null, null, null,
				Pagination.of(1, 10), null);

		long totalCount = page.getTotalCount();

		if (irrelevantSiteExternalReferenceCode != null) {
			PageTemplateSet irrelevantPageTemplateSet =
				testGetSitePageTemplateSetsPage_addPageTemplateSet(
					irrelevantSiteExternalReferenceCode,
					randomIrrelevantPageTemplateSet());

			page = pageTemplateSetResource.getSitePageTemplateSetsPage(
				irrelevantSiteExternalReferenceCode, null, null, null,
				Pagination.of(1, (int)totalCount + 1), null);

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantPageTemplateSet,
				(List<PageTemplateSet>)page.getItems());
			assertValid(
				page,
				testGetSitePageTemplateSetsPage_getExpectedActions(
					irrelevantSiteExternalReferenceCode));
		}

		PageTemplateSet pageTemplateSet1 =
			testGetSitePageTemplateSetsPage_addPageTemplateSet(
				siteExternalReferenceCode, randomPageTemplateSet());

		PageTemplateSet pageTemplateSet2 =
			testGetSitePageTemplateSetsPage_addPageTemplateSet(
				siteExternalReferenceCode, randomPageTemplateSet());

		page = pageTemplateSetResource.getSitePageTemplateSetsPage(
			siteExternalReferenceCode, null, null, null,
			Pagination.of(1, (int)totalCount + 2), null);

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(
			pageTemplateSet1, (List<PageTemplateSet>)page.getItems());
		assertContains(
			pageTemplateSet2, (List<PageTemplateSet>)page.getItems());
		assertValid(
			page,
			testGetSitePageTemplateSetsPage_getExpectedActions(
				siteExternalReferenceCode));

		for (PageTemplateSet pageTemplateSet : page.getItems()) {
			Assert.assertNull(pageTemplateSet.getPermissions());
		}

		page = permissionsPageTemplateSetResource.getSitePageTemplateSetsPage(
			siteExternalReferenceCode, null, null, null, Pagination.of(1, 10),
			null);

		for (PageTemplateSet pageTemplateSet : page.getItems()) {
			Assert.assertNotNull(pageTemplateSet.getPermissions());
		}
	}

	protected Map<String, Map<String, String>>
			testGetSitePageTemplateSetsPage_getExpectedActions(
				String siteExternalReferenceCode)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		Map createBatchAction = new HashMap<>();
		createBatchAction.put("method", "POST");
		createBatchAction.put(
			"href",
			("http://localhost:" + PortalUtil.getPortalServerPort(false) +
				"/o/headless-admin-site/v1.0/sites/{siteExternalReferenceCode}/page-template-sets/batch").
					replace(
						"{siteExternalReferenceCode}",
						String.valueOf(siteExternalReferenceCode)));

		expectedActions.put("createBatch", createBatchAction);

		return expectedActions;
	}

	@Test
	public void testGetSitePageTemplateSetsPageWithFilterDateTimeEquals()
		throws Exception {

		List<EntityField> entityFields = getEntityFields(
			EntityField.Type.DATE_TIME);

		if (entityFields.isEmpty()) {
			return;
		}

		String siteExternalReferenceCode =
			testGetSitePageTemplateSetsPage_getSiteExternalReferenceCode();

		PageTemplateSet pageTemplateSet1 = randomPageTemplateSet();

		pageTemplateSet1 = testGetSitePageTemplateSetsPage_addPageTemplateSet(
			siteExternalReferenceCode, pageTemplateSet1);

		for (EntityField entityField : entityFields) {
			Page<PageTemplateSet> page =
				pageTemplateSetResource.getSitePageTemplateSetsPage(
					siteExternalReferenceCode, null, null,
					getFilterString(entityField, "between", pageTemplateSet1),
					Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(pageTemplateSet1),
				(List<PageTemplateSet>)page.getItems());
		}
	}

	@Test
	public void testGetSitePageTemplateSetsPageWithFilterDoubleEquals()
		throws Exception {

		testGetSitePageTemplateSetsPageWithFilter(
			"eq", EntityField.Type.DOUBLE);
	}

	@Test
	public void testGetSitePageTemplateSetsPageWithFilterStringContains()
		throws Exception {

		testGetSitePageTemplateSetsPageWithFilter(
			"contains", EntityField.Type.STRING);
	}

	@Test
	public void testGetSitePageTemplateSetsPageWithFilterStringEquals()
		throws Exception {

		testGetSitePageTemplateSetsPageWithFilter(
			"eq", EntityField.Type.STRING);
	}

	@Test
	public void testGetSitePageTemplateSetsPageWithFilterStringStartsWith()
		throws Exception {

		testGetSitePageTemplateSetsPageWithFilter(
			"startswith", EntityField.Type.STRING);
	}

	protected void testGetSitePageTemplateSetsPageWithFilter(
			String operator, EntityField.Type type)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		String siteExternalReferenceCode =
			testGetSitePageTemplateSetsPage_getSiteExternalReferenceCode();

		PageTemplateSet pageTemplateSet1 =
			testGetSitePageTemplateSetsPage_addPageTemplateSet(
				siteExternalReferenceCode, randomPageTemplateSet());

		@SuppressWarnings("PMD.UnusedLocalVariable")
		PageTemplateSet pageTemplateSet2 =
			testGetSitePageTemplateSetsPage_addPageTemplateSet(
				siteExternalReferenceCode, randomPageTemplateSet());

		for (EntityField entityField : entityFields) {
			Page<PageTemplateSet> page =
				pageTemplateSetResource.getSitePageTemplateSetsPage(
					siteExternalReferenceCode, null, null,
					getFilterString(entityField, operator, pageTemplateSet1),
					Pagination.of(1, 2), null);

			assertEquals(
				Collections.singletonList(pageTemplateSet1),
				(List<PageTemplateSet>)page.getItems());
		}
	}

	@Test
	public void testGetSitePageTemplateSetsPageWithPagination()
		throws Exception {

		String siteExternalReferenceCode =
			testGetSitePageTemplateSetsPage_getSiteExternalReferenceCode();

		Page<PageTemplateSet> pageTemplateSetsPage =
			pageTemplateSetResource.getSitePageTemplateSetsPage(
				siteExternalReferenceCode, null, null, null, null, null);

		int totalCount = GetterUtil.getInteger(
			pageTemplateSetsPage.getTotalCount());

		PageTemplateSet pageTemplateSet1 =
			testGetSitePageTemplateSetsPage_addPageTemplateSet(
				siteExternalReferenceCode, randomPageTemplateSet());

		PageTemplateSet pageTemplateSet2 =
			testGetSitePageTemplateSetsPage_addPageTemplateSet(
				siteExternalReferenceCode, randomPageTemplateSet());

		PageTemplateSet pageTemplateSet3 =
			testGetSitePageTemplateSetsPage_addPageTemplateSet(
				siteExternalReferenceCode, randomPageTemplateSet());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<PageTemplateSet> page1 =
				pageTemplateSetResource.getSitePageTemplateSetsPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				pageTemplateSet1, (List<PageTemplateSet>)page1.getItems());

			Page<PageTemplateSet> page2 =
				pageTemplateSetResource.getSitePageTemplateSetsPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			assertContains(
				pageTemplateSet2, (List<PageTemplateSet>)page2.getItems());

			Page<PageTemplateSet> page3 =
				pageTemplateSetResource.getSitePageTemplateSetsPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
						pageSizeLimit),
					null);

			assertContains(
				pageTemplateSet3, (List<PageTemplateSet>)page3.getItems());
		}
		else {
			Page<PageTemplateSet> page1 =
				pageTemplateSetResource.getSitePageTemplateSetsPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(1, totalCount + 2), null);

			List<PageTemplateSet> pageTemplateSets1 =
				(List<PageTemplateSet>)page1.getItems();

			Assert.assertEquals(
				pageTemplateSets1.toString(), totalCount + 2,
				pageTemplateSets1.size());

			Page<PageTemplateSet> page2 =
				pageTemplateSetResource.getSitePageTemplateSetsPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(2, totalCount + 2), null);

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<PageTemplateSet> pageTemplateSets2 =
				(List<PageTemplateSet>)page2.getItems();

			Assert.assertEquals(
				pageTemplateSets2.toString(), 1, pageTemplateSets2.size());

			Page<PageTemplateSet> page3 =
				pageTemplateSetResource.getSitePageTemplateSetsPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(1, (int)totalCount + 3), null);

			assertContains(
				pageTemplateSet1, (List<PageTemplateSet>)page3.getItems());
			assertContains(
				pageTemplateSet2, (List<PageTemplateSet>)page3.getItems());
			assertContains(
				pageTemplateSet3, (List<PageTemplateSet>)page3.getItems());
		}
	}

	@Test
	public void testGetSitePageTemplateSetsPageWithSortDateTime()
		throws Exception {

		testGetSitePageTemplateSetsPageWithSort(
			EntityField.Type.DATE_TIME,
			(entityField, pageTemplateSet1, pageTemplateSet2) -> {
				BeanTestUtil.setProperty(
					pageTemplateSet1, entityField.getName(),
					new Date(System.currentTimeMillis() - (2 * Time.MINUTE)));
			});
	}

	@Test
	public void testGetSitePageTemplateSetsPageWithSortDouble()
		throws Exception {

		testGetSitePageTemplateSetsPageWithSort(
			EntityField.Type.DOUBLE,
			(entityField, pageTemplateSet1, pageTemplateSet2) -> {
				BeanTestUtil.setProperty(
					pageTemplateSet1, entityField.getName(), 0.1);
				BeanTestUtil.setProperty(
					pageTemplateSet2, entityField.getName(), 0.5);
			});
	}

	@Test
	public void testGetSitePageTemplateSetsPageWithSortInteger()
		throws Exception {

		testGetSitePageTemplateSetsPageWithSort(
			EntityField.Type.INTEGER,
			(entityField, pageTemplateSet1, pageTemplateSet2) -> {
				BeanTestUtil.setProperty(
					pageTemplateSet1, entityField.getName(), 0);
				BeanTestUtil.setProperty(
					pageTemplateSet2, entityField.getName(), 1);
			});
	}

	@Test
	public void testGetSitePageTemplateSetsPageWithSortString()
		throws Exception {

		testGetSitePageTemplateSetsPageWithSort(
			EntityField.Type.STRING,
			(entityField, pageTemplateSet1, pageTemplateSet2) -> {
				Class<?> clazz = pageTemplateSet1.getClass();

				String entityFieldName = entityField.getName();

				Method method = clazz.getMethod(
					"get" + StringUtil.upperCaseFirstLetter(entityFieldName));

				Class<?> returnType = method.getReturnType();

				if (returnType.isAssignableFrom(Map.class)) {
					BeanTestUtil.setProperty(
						pageTemplateSet1, entityFieldName,
						Collections.singletonMap("Aaa", "Aaa"));
					BeanTestUtil.setProperty(
						pageTemplateSet2, entityFieldName,
						Collections.singletonMap("Bbb", "Bbb"));
				}
				else if (entityFieldName.contains("email")) {
					BeanTestUtil.setProperty(
						pageTemplateSet1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
					BeanTestUtil.setProperty(
						pageTemplateSet2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()) +
									"@liferay.com");
				}
				else {
					BeanTestUtil.setProperty(
						pageTemplateSet1, entityFieldName,
						"aaa" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
					BeanTestUtil.setProperty(
						pageTemplateSet2, entityFieldName,
						"bbb" +
							StringUtil.toLowerCase(
								RandomTestUtil.randomString()));
				}
			});
	}

	protected void testGetSitePageTemplateSetsPageWithSort(
			EntityField.Type type,
			UnsafeTriConsumer
				<EntityField, PageTemplateSet, PageTemplateSet, Exception>
					unsafeTriConsumer)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		String siteExternalReferenceCode =
			testGetSitePageTemplateSetsPage_getSiteExternalReferenceCode();

		PageTemplateSet pageTemplateSet1 = randomPageTemplateSet();
		PageTemplateSet pageTemplateSet2 = randomPageTemplateSet();

		for (EntityField entityField : entityFields) {
			unsafeTriConsumer.accept(
				entityField, pageTemplateSet1, pageTemplateSet2);
		}

		pageTemplateSet1 = testGetSitePageTemplateSetsPage_addPageTemplateSet(
			siteExternalReferenceCode, pageTemplateSet1);

		pageTemplateSet2 = testGetSitePageTemplateSetsPage_addPageTemplateSet(
			siteExternalReferenceCode, pageTemplateSet2);

		Page<PageTemplateSet> page =
			pageTemplateSetResource.getSitePageTemplateSetsPage(
				siteExternalReferenceCode, null, null, null, null, null);

		for (EntityField entityField : entityFields) {
			Page<PageTemplateSet> ascPage =
				pageTemplateSetResource.getSitePageTemplateSetsPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":asc");

			assertContains(
				pageTemplateSet1, (List<PageTemplateSet>)ascPage.getItems());
			assertContains(
				pageTemplateSet2, (List<PageTemplateSet>)ascPage.getItems());

			Page<PageTemplateSet> descPage =
				pageTemplateSetResource.getSitePageTemplateSetsPage(
					siteExternalReferenceCode, null, null, null,
					Pagination.of(1, (int)page.getTotalCount() + 1),
					entityField.getName() + ":desc");

			assertContains(
				pageTemplateSet2, (List<PageTemplateSet>)descPage.getItems());
			assertContains(
				pageTemplateSet1, (List<PageTemplateSet>)descPage.getItems());
		}
	}

	protected PageTemplateSet
			testGetSitePageTemplateSetsPage_addPageTemplateSet(
				String siteExternalReferenceCode,
				PageTemplateSet pageTemplateSet)
		throws Exception {

		return pageTemplateSetResource.postSitePageTemplateSet(
			siteExternalReferenceCode, pageTemplateSet);
	}

	protected String
			testGetSitePageTemplateSetsPage_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	protected String
			testGetSitePageTemplateSetsPage_getIrrelevantSiteExternalReferenceCode()
		throws Exception {

		return irrelevantGroup.getExternalReferenceCode();
	}

	@Test
	public void testPatchSitePageTemplateSet() throws Exception {
		PageTemplateSet postPageTemplateSet =
			testPatchSitePageTemplateSet_addPageTemplateSet();

		PageTemplateSet randomPatchPageTemplateSet =
			randomPatchPageTemplateSet();

		@SuppressWarnings("PMD.UnusedLocalVariable")
		PageTemplateSet patchPageTemplateSet =
			pageTemplateSetResource.patchSitePageTemplateSet(
				null, postPageTemplateSet.getExternalReferenceCode(),
				randomPatchPageTemplateSet);

		PageTemplateSet expectedPatchPageTemplateSet =
			postPageTemplateSet.clone();

		BeanTestUtil.copyProperties(
			randomPatchPageTemplateSet, expectedPatchPageTemplateSet);

		PageTemplateSet getPageTemplateSet =
			pageTemplateSetResource.getSitePageTemplateSet(
				null, patchPageTemplateSet.getExternalReferenceCode());

		assertEquals(expectedPatchPageTemplateSet, getPageTemplateSet);
		assertValid(getPageTemplateSet);
	}

	protected PageTemplateSet testPatchSitePageTemplateSet_addPageTemplateSet()
		throws Exception {

		return pageTemplateSetResource.postSitePageTemplateSet(
			testGroup.getExternalReferenceCode(), randomPageTemplateSet());
	}

	@Test
	public void testPostSitePageTemplateSet() throws Exception {
		PageTemplateSet randomPageTemplateSet = randomPageTemplateSet();

		PageTemplateSet postPageTemplateSet =
			testPostSitePageTemplateSet_addPageTemplateSet(
				randomPageTemplateSet);

		assertEquals(randomPageTemplateSet, postPageTemplateSet);
		assertValid(postPageTemplateSet);

		PageTemplateSet randomPermissionsPageTemplateSet1 =
			randomPermissionsPageTemplateSet();

		PageTemplateSet postPermissionsPageTemplateSet1 =
			testPostSitePageTemplateSet_addPageTemplateSet(
				randomPermissionsPageTemplateSet1);

		Assert.assertNull(postPermissionsPageTemplateSet1.getPermissions());

		PageTemplateSet randomPermissionsPageTemplateSet2 =
			randomPermissionsPageTemplateSet();

		PageTemplateSet postPermissionsPageTemplateSet2 =
			testPostSitePageTemplateSet_addPermissionsPageTemplateSet(
				randomPermissionsPageTemplateSet2);

		Assert.assertNotNull(postPermissionsPageTemplateSet2.getPermissions());
	}

	protected PageTemplateSet testPostSitePageTemplateSet_addPageTemplateSet(
			PageTemplateSet pageTemplateSet)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected PageTemplateSet
			testPostSitePageTemplateSet_addPermissionsPageTemplateSet(
				PageTemplateSet pageTemplateSet)
		throws Exception {

		return permissionsPageTemplateSetResource.postSitePageTemplateSet(
			testGetSitePageTemplateSetsPage_getSiteExternalReferenceCode(),
			pageTemplateSet);
	}

	@Test
	public void testPutDesignLibraryPageTemplateSetPermissionsPage()
		throws Exception {

		@SuppressWarnings("PMD.UnusedLocalVariable")
		PageTemplateSet pageTemplateSet =
			testPutDesignLibraryPageTemplateSetPermissionsPage_addPageTemplateSet();

		@SuppressWarnings("PMD.UnusedLocalVariable")
		com.liferay.portal.kernel.model.Role role = RoleTestUtil.addRole(
			RoleConstants.TYPE_REGULAR);

		assertHttpResponseStatusCode(
			200,
			pageTemplateSetResource.
				putDesignLibraryPageTemplateSetPermissionsPageHttpResponse(
					null, pageTemplateSet.getExternalReferenceCode(),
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
			pageTemplateSetResource.
				putDesignLibraryPageTemplateSetPermissionsPageHttpResponse(
					null, pageTemplateSet.getExternalReferenceCode(),
					new Permission[] {
						new Permission() {
							{
								setActionIds(new String[] {"-"});
								setRoleName("-");
							}
						}
					}));
	}

	protected PageTemplateSet
			testPutDesignLibraryPageTemplateSetPermissionsPage_addPageTemplateSet()
		throws Exception {

		return pageTemplateSetResource.postSitePageTemplateSet(
			testGroup.getExternalReferenceCode(), randomPageTemplateSet());
	}

	@Test
	public void testPutSitePageTemplateSet() throws Exception {
		PageTemplateSet postPageTemplateSet =
			testPutSitePageTemplateSet_addPageTemplateSet();

		PageTemplateSet randomPageTemplateSet = randomPageTemplateSet();

		PageTemplateSet putPageTemplateSet =
			pageTemplateSetResource.putSitePageTemplateSet(
				testPutSitePageTemplateSet_getSiteExternalReferenceCode(),
				postPageTemplateSet.getExternalReferenceCode(),
				randomPageTemplateSet);

		assertEquals(randomPageTemplateSet, putPageTemplateSet);
		assertValid(putPageTemplateSet);

		Assert.assertNull(putPageTemplateSet.getPermissions());

		PageTemplateSet getPageTemplateSet =
			pageTemplateSetResource.getSitePageTemplateSet(
				testPutSitePageTemplateSet_getSiteExternalReferenceCode(),
				putPageTemplateSet.getExternalReferenceCode());

		assertEquals(randomPageTemplateSet, getPageTemplateSet);
		assertValid(getPageTemplateSet);

		PageTemplateSet randomPermissionsPageTemplateSet =
			randomPermissionsPageTemplateSet();

		putPageTemplateSet = pageTemplateSetResource.putSitePageTemplateSet(
			testPutSitePageTemplateSet_getSiteExternalReferenceCode(),
			postPageTemplateSet.getExternalReferenceCode(),
			randomPermissionsPageTemplateSet);

		assertEquals(randomPermissionsPageTemplateSet, putPageTemplateSet);
		assertValid(putPageTemplateSet);

		Assert.assertNull(putPageTemplateSet.getPermissions());

		putPageTemplateSet =
			permissionsPageTemplateSetResource.putSitePageTemplateSet(
				testPutSitePageTemplateSet_getSiteExternalReferenceCode(),
				postPageTemplateSet.getExternalReferenceCode(),
				randomPermissionsPageTemplateSet);

		Assert.assertNotNull(putPageTemplateSet.getPermissions());
	}

	protected PageTemplateSet testPutSitePageTemplateSet_addPageTemplateSet()
		throws Exception {

		return pageTemplateSetResource.postSitePageTemplateSet(
			testGroup.getExternalReferenceCode(), randomPageTemplateSet());
	}

	protected String testPutSitePageTemplateSet_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	@Test
	public void testPutSitePageTemplateSetPermissionsPage() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		PageTemplateSet pageTemplateSet =
			testPutSitePageTemplateSetPermissionsPage_addPageTemplateSet();

		@SuppressWarnings("PMD.UnusedLocalVariable")
		com.liferay.portal.kernel.model.Role role = RoleTestUtil.addRole(
			RoleConstants.TYPE_REGULAR);

		assertHttpResponseStatusCode(
			200,
			pageTemplateSetResource.
				putSitePageTemplateSetPermissionsPageHttpResponse(
					testGroup.getExternalReferenceCode(),
					pageTemplateSet.getExternalReferenceCode(),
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
			pageTemplateSetResource.
				putSitePageTemplateSetPermissionsPageHttpResponse(
					testGroup.getExternalReferenceCode(),
					pageTemplateSet.getExternalReferenceCode(),
					new Permission[] {
						new Permission() {
							{
								setActionIds(new String[] {"-"});
								setRoleName("-");
							}
						}
					}));
	}

	protected PageTemplateSet
			testPutSitePageTemplateSetPermissionsPage_addPageTemplateSet()
		throws Exception {

		return pageTemplateSetResource.postSitePageTemplateSet(
			testGroup.getExternalReferenceCode(), randomPageTemplateSet());
	}

	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		PageTemplateSet pageTemplateSet1 =
			testBatchEngineDeleteImportTask_addSitePageTemplateSet();

		testBatchEngineDeleteImportTask_deletePageTemplateSet(
			200, pageTemplateSet1.getExternalReferenceCode(),
			"siteExternalReferenceCode", testGroup.getExternalReferenceCode());

		assertHttpResponseStatusCode(
			404,
			pageTemplateSetResource.getSitePageTemplateSetHttpResponse(
				testBatchEngineDeleteImportTask_getSiteExternalReferenceCode(),
				pageTemplateSet1.getExternalReferenceCode()));
	}

	protected PageTemplateSet
			testBatchEngineDeleteImportTask_addSitePageTemplateSet()
		throws Exception {

		return testDeleteSitePageTemplateSet_addPageTemplateSet();
	}

	protected void testBatchEngineDeleteImportTask_deletePageTemplateSet(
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
					"/o/headless-batch-engine/v1.0/import-task/com.liferay.headless.admin.site.dto.v1_0.PageTemplateSet");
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

	protected void assertContains(
		PageTemplateSet pageTemplateSet,
		List<PageTemplateSet> pageTemplateSets) {

		boolean contains = false;

		for (PageTemplateSet item : pageTemplateSets) {
			if (equals(pageTemplateSet, item)) {
				contains = true;

				break;
			}
		}

		Assert.assertTrue(
			pageTemplateSets + " does not contain " + pageTemplateSet,
			contains);
	}

	protected void assertHttpResponseStatusCode(
		int expectedHttpResponseStatusCode,
		HttpInvoker.HttpResponse actualHttpResponse) {

		Assert.assertEquals(
			expectedHttpResponseStatusCode, actualHttpResponse.getStatusCode());
	}

	protected void assertEquals(
		PageTemplateSet pageTemplateSet1, PageTemplateSet pageTemplateSet2) {

		Assert.assertTrue(
			pageTemplateSet1 + " does not equal " + pageTemplateSet2,
			equals(pageTemplateSet1, pageTemplateSet2));
	}

	protected void assertEquals(
		List<PageTemplateSet> pageTemplateSets1,
		List<PageTemplateSet> pageTemplateSets2) {

		Assert.assertEquals(pageTemplateSets1.size(), pageTemplateSets2.size());

		for (int i = 0; i < pageTemplateSets1.size(); i++) {
			PageTemplateSet pageTemplateSet1 = pageTemplateSets1.get(i);
			PageTemplateSet pageTemplateSet2 = pageTemplateSets2.get(i);

			assertEquals(pageTemplateSet1, pageTemplateSet2);
		}
	}

	protected void assertEqualsIgnoringOrder(
		List<PageTemplateSet> pageTemplateSets1,
		List<PageTemplateSet> pageTemplateSets2) {

		Assert.assertEquals(pageTemplateSets1.size(), pageTemplateSets2.size());

		for (PageTemplateSet pageTemplateSet1 : pageTemplateSets1) {
			boolean contains = false;

			for (PageTemplateSet pageTemplateSet2 : pageTemplateSets2) {
				if (equals(pageTemplateSet1, pageTemplateSet2)) {
					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				pageTemplateSets2 + " does not contain " + pageTemplateSet1,
				contains);
		}
	}

	protected void assertValid(PageTemplateSet pageTemplateSet)
		throws Exception {

		boolean valid = true;

		if (pageTemplateSet.getDateCreated() == null) {
			valid = false;
		}

		if (pageTemplateSet.getDateModified() == null) {
			valid = false;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("actions", additionalAssertFieldName)) {
				if (pageTemplateSet.getActions() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("creator", additionalAssertFieldName)) {
				if (pageTemplateSet.getCreator() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("description", additionalAssertFieldName)) {
				if (pageTemplateSet.getDescription() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (pageTemplateSet.getExternalReferenceCode() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("key", additionalAssertFieldName)) {
				if (pageTemplateSet.getKey() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("name", additionalAssertFieldName)) {
				if (pageTemplateSet.getName() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("permissions", additionalAssertFieldName)) {
				if (pageTemplateSet.getPermissions() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("uuid", additionalAssertFieldName)) {
				if (pageTemplateSet.getUuid() == null) {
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

	protected void assertValid(Page<PageTemplateSet> page) {
		assertValid(page, Collections.emptyMap());
	}

	protected void assertValid(
		Page<PageTemplateSet> page,
		Map<String, Map<String, String>> expectedActions) {

		boolean valid = false;

		java.util.Collection<PageTemplateSet> pageTemplateSets =
			page.getItems();

		int size = pageTemplateSets.size();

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

		for (java.lang.reflect.Field field :
				getDeclaredFields(
					com.liferay.headless.admin.site.dto.v1_0.PageTemplateSet.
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
		PageTemplateSet pageTemplateSet1, PageTemplateSet pageTemplateSet2) {

		if (pageTemplateSet1 == pageTemplateSet2) {
			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("actions", additionalAssertFieldName)) {
				if (!equals(
						(Map)pageTemplateSet1.getActions(),
						(Map)pageTemplateSet2.getActions())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("creator", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						pageTemplateSet1.getCreator(),
						pageTemplateSet2.getCreator())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("dateCreated", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						pageTemplateSet1.getDateCreated(),
						pageTemplateSet2.getDateCreated())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("dateModified", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						pageTemplateSet1.getDateModified(),
						pageTemplateSet2.getDateModified())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("description", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						pageTemplateSet1.getDescription(),
						pageTemplateSet2.getDescription())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						pageTemplateSet1.getExternalReferenceCode(),
						pageTemplateSet2.getExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("key", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						pageTemplateSet1.getKey(), pageTemplateSet2.getKey())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("name", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						pageTemplateSet1.getName(),
						pageTemplateSet2.getName())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("permissions", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						pageTemplateSet1.getPermissions(),
						pageTemplateSet2.getPermissions())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("uuid", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						pageTemplateSet1.getUuid(),
						pageTemplateSet2.getUuid())) {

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

		if (!(_pageTemplateSetResource instanceof EntityModelResource)) {
			throw new UnsupportedOperationException(
				"Resource is not an instance of EntityModelResource");
		}

		EntityModelResource entityModelResource =
			(EntityModelResource)_pageTemplateSetResource;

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
		PageTemplateSet pageTemplateSet) {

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

		if (entityFieldName.equals("creator")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("dateCreated")) {
			if (operator.equals("between")) {
				Date date = pageTemplateSet.getDateCreated();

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

				sb.append(_format.format(pageTemplateSet.getDateCreated()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("dateModified")) {
			if (operator.equals("between")) {
				Date date = pageTemplateSet.getDateModified();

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

				sb.append(_format.format(pageTemplateSet.getDateModified()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("description")) {
			Object object = pageTemplateSet.getDescription();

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
			Object object = pageTemplateSet.getExternalReferenceCode();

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

		if (entityFieldName.equals("key")) {
			Object object = pageTemplateSet.getKey();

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

		if (entityFieldName.equals("name")) {
			Object object = pageTemplateSet.getName();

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

		if (entityFieldName.equals("permissions")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("uuid")) {
			Object object = pageTemplateSet.getUuid();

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

	protected PageTemplateSet randomPageTemplateSet() throws Exception {
		return new PageTemplateSet() {
			{
				dateCreated = RandomTestUtil.nextDate();
				dateModified = RandomTestUtil.nextDate();
				description = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				key = StringUtil.toLowerCase(RandomTestUtil.randomString());
				name = StringUtil.toLowerCase(RandomTestUtil.randomString());
				uuid = StringUtil.toLowerCase(RandomTestUtil.randomString());
			}
		};
	}

	protected PageTemplateSet randomIrrelevantPageTemplateSet()
		throws Exception {

		PageTemplateSet randomIrrelevantPageTemplateSet =
			randomPageTemplateSet();

		return randomIrrelevantPageTemplateSet;
	}

	protected PageTemplateSet randomPatchPageTemplateSet() throws Exception {
		return randomPageTemplateSet();
	}

	protected PageTemplateSet randomPermissionsPageTemplateSet()
		throws Exception {

		PageTemplateSet pageTemplateSet = randomPageTemplateSet();

		com.liferay.portal.kernel.model.Role role = RoleTestUtil.addRole(
			RoleConstants.TYPE_REGULAR);

		pageTemplateSet.setPermissions(
			new Permission[] {
				new Permission() {
					{
						setActionIds(new String[] {"VIEW"});
						setRoleName(role.getName());
					}
				}
			});

		return pageTemplateSet;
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

	protected PageTemplateSetResource pageTemplateSetResource;
	protected ImportTaskResource importTaskResource;
	protected com.liferay.portal.kernel.model.Group irrelevantGroup;
	protected PageTemplateSetResource permissionsPageTemplateSetResource;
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
		LogFactoryUtil.getLog(BasePageTemplateSetResourceTestCase.class);

	private static Format _format;

	private com.liferay.portal.kernel.model.User _testCompanyAdminUser;

	@Inject
	private
		com.liferay.headless.admin.site.resource.v1_0.PageTemplateSetResource
			_pageTemplateSetResource;

}
// LIFERAY-REST-BUILDER-HASH:-1667073065