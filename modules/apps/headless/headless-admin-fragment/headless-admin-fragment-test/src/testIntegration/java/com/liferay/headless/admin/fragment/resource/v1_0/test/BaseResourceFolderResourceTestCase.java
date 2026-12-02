/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.fragment.resource.v1_0.test;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.util.ISO8601DateFormat;

import com.liferay.headless.admin.fragment.client.dto.v1_0.Field;
import com.liferay.headless.admin.fragment.client.dto.v1_0.ResourceFolder;
import com.liferay.headless.admin.fragment.client.http.HttpInvoker;
import com.liferay.headless.admin.fragment.client.pagination.Page;
import com.liferay.headless.admin.fragment.client.pagination.Pagination;
import com.liferay.headless.admin.fragment.client.resource.v1_0.ResourceFolderResource;
import com.liferay.headless.admin.fragment.client.serdes.v1_0.ResourceFolderSerDes;
import com.liferay.headless.batch.engine.client.dto.v1_0.ImportTask;
import com.liferay.headless.batch.engine.client.resource.v1_0.ImportTaskResource;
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
 * @author Rubén Pulido
 * @generated
 */
@Generated("")
public abstract class BaseResourceFolderResourceTestCase {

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

		_resourceFolderResource.setContextCompany(testCompany);

		_testCompanyAdminUser = UserTestUtil.getAdminUser(
			testCompany.getCompanyId());

		resourceFolderResource = ResourceFolderResource.builder(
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

		ResourceFolder resourceFolder1 = randomResourceFolder();

		String json = objectMapper.writeValueAsString(resourceFolder1);

		ResourceFolder resourceFolder2 = ResourceFolderSerDes.toDTO(json);

		Assert.assertTrue(equals(resourceFolder1, resourceFolder2));
	}

	@Test
	public void testClientSerDesToJSON() throws Exception {
		ObjectMapper objectMapper = getClientSerDesObjectMapper();

		ResourceFolder resourceFolder = randomResourceFolder();

		String json1 = objectMapper.writeValueAsString(resourceFolder);
		String json2 = ResourceFolderSerDes.toJSON(resourceFolder);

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

		ResourceFolder resourceFolder = randomResourceFolder();

		resourceFolder.setExternalReferenceCode(regex);
		resourceFolder.setFragmentSetExternalReferenceCode(regex);
		resourceFolder.setName(regex);
		resourceFolder.setParentResourceFolderExternalReferenceCode(regex);

		String json = ResourceFolderSerDes.toJSON(resourceFolder);

		Assert.assertFalse(json.contains(regex));

		resourceFolder = ResourceFolderSerDes.toDTO(json);

		Assert.assertEquals(regex, resourceFolder.getExternalReferenceCode());
		Assert.assertEquals(
			regex, resourceFolder.getFragmentSetExternalReferenceCode());
		Assert.assertEquals(regex, resourceFolder.getName());
		Assert.assertEquals(
			regex,
			resourceFolder.getParentResourceFolderExternalReferenceCode());
	}

	@Test
	public void testDeleteSiteResourceFolder() throws Exception {
		@SuppressWarnings("PMD.UnusedLocalVariable")
		ResourceFolder resourceFolder =
			testDeleteSiteResourceFolder_addResourceFolder();

		assertHttpResponseStatusCode(
			204,
			resourceFolderResource.deleteSiteResourceFolderHttpResponse(
				testDeleteSiteResourceFolder_getSiteExternalReferenceCode(),
				resourceFolder.getExternalReferenceCode()));

		assertHttpResponseStatusCode(
			404,
			resourceFolderResource.getSiteResourceFolderHttpResponse(
				testDeleteSiteResourceFolder_getSiteExternalReferenceCode(),
				resourceFolder.getExternalReferenceCode()));
		assertHttpResponseStatusCode(
			404,
			resourceFolderResource.getSiteResourceFolderHttpResponse(
				testDeleteSiteResourceFolder_getSiteExternalReferenceCode(),
				"-"));
	}

	protected ResourceFolder testDeleteSiteResourceFolder_addResourceFolder()
		throws Exception {

		return resourceFolderResource.postSiteResourceFolder(
			testGroup.getExternalReferenceCode(), randomResourceFolder());
	}

	protected String testDeleteSiteResourceFolder_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	@Test
	public void testGetSiteFragmentSetResourceFoldersPage() throws Exception {
		String siteExternalReferenceCode =
			testGetSiteFragmentSetResourceFoldersPage_getSiteExternalReferenceCode();
		String irrelevantSiteExternalReferenceCode =
			testGetSiteFragmentSetResourceFoldersPage_getIrrelevantSiteExternalReferenceCode();
		String fragmentSetExternalReferenceCode =
			testGetSiteFragmentSetResourceFoldersPage_getFragmentSetExternalReferenceCode();
		String irrelevantFragmentSetExternalReferenceCode =
			testGetSiteFragmentSetResourceFoldersPage_getIrrelevantFragmentSetExternalReferenceCode();

		Page<ResourceFolder> page =
			resourceFolderResource.getSiteFragmentSetResourceFoldersPage(
				siteExternalReferenceCode, fragmentSetExternalReferenceCode,
				Pagination.of(1, 10));

		long totalCount = page.getTotalCount();

		if ((irrelevantSiteExternalReferenceCode != null) &&
			(irrelevantFragmentSetExternalReferenceCode != null)) {

			ResourceFolder irrelevantResourceFolder =
				testGetSiteFragmentSetResourceFoldersPage_addResourceFolder(
					irrelevantSiteExternalReferenceCode,
					irrelevantFragmentSetExternalReferenceCode,
					randomIrrelevantResourceFolder());

			page = resourceFolderResource.getSiteFragmentSetResourceFoldersPage(
				irrelevantSiteExternalReferenceCode,
				irrelevantFragmentSetExternalReferenceCode,
				Pagination.of(1, (int)totalCount + 1));

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantResourceFolder,
				(List<ResourceFolder>)page.getItems());
			assertValid(
				page,
				testGetSiteFragmentSetResourceFoldersPage_getExpectedActions(
					irrelevantSiteExternalReferenceCode,
					irrelevantFragmentSetExternalReferenceCode));
		}

		ResourceFolder resourceFolder1 =
			testGetSiteFragmentSetResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, fragmentSetExternalReferenceCode,
				randomResourceFolder());

		ResourceFolder resourceFolder2 =
			testGetSiteFragmentSetResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, fragmentSetExternalReferenceCode,
				randomResourceFolder());

		page = resourceFolderResource.getSiteFragmentSetResourceFoldersPage(
			siteExternalReferenceCode, fragmentSetExternalReferenceCode,
			Pagination.of(1, (int)totalCount + 2));

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(resourceFolder1, (List<ResourceFolder>)page.getItems());
		assertContains(resourceFolder2, (List<ResourceFolder>)page.getItems());
		assertValid(
			page,
			testGetSiteFragmentSetResourceFoldersPage_getExpectedActions(
				siteExternalReferenceCode, fragmentSetExternalReferenceCode));
	}

	protected Map<String, Map<String, String>>
			testGetSiteFragmentSetResourceFoldersPage_getExpectedActions(
				String siteExternalReferenceCode,
				String fragmentSetExternalReferenceCode)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetSiteFragmentSetResourceFoldersPageWithPagination()
		throws Exception {

		String siteExternalReferenceCode =
			testGetSiteFragmentSetResourceFoldersPage_getSiteExternalReferenceCode();
		String fragmentSetExternalReferenceCode =
			testGetSiteFragmentSetResourceFoldersPage_getFragmentSetExternalReferenceCode();

		Page<ResourceFolder> resourceFoldersPage =
			resourceFolderResource.getSiteFragmentSetResourceFoldersPage(
				siteExternalReferenceCode, fragmentSetExternalReferenceCode,
				null);

		int totalCount = GetterUtil.getInteger(
			resourceFoldersPage.getTotalCount());

		ResourceFolder resourceFolder1 =
			testGetSiteFragmentSetResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, fragmentSetExternalReferenceCode,
				randomResourceFolder());

		ResourceFolder resourceFolder2 =
			testGetSiteFragmentSetResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, fragmentSetExternalReferenceCode,
				randomResourceFolder());

		ResourceFolder resourceFolder3 =
			testGetSiteFragmentSetResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, fragmentSetExternalReferenceCode,
				randomResourceFolder());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<ResourceFolder> page1 =
				resourceFolderResource.getSiteFragmentSetResourceFoldersPage(
					siteExternalReferenceCode, fragmentSetExternalReferenceCode,
					Pagination.of(
						(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
						pageSizeLimit));

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				resourceFolder1, (List<ResourceFolder>)page1.getItems());

			Page<ResourceFolder> page2 =
				resourceFolderResource.getSiteFragmentSetResourceFoldersPage(
					siteExternalReferenceCode, fragmentSetExternalReferenceCode,
					Pagination.of(
						(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
						pageSizeLimit));

			assertContains(
				resourceFolder2, (List<ResourceFolder>)page2.getItems());

			Page<ResourceFolder> page3 =
				resourceFolderResource.getSiteFragmentSetResourceFoldersPage(
					siteExternalReferenceCode, fragmentSetExternalReferenceCode,
					Pagination.of(
						(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
						pageSizeLimit));

			assertContains(
				resourceFolder3, (List<ResourceFolder>)page3.getItems());
		}
		else {
			Page<ResourceFolder> page1 =
				resourceFolderResource.getSiteFragmentSetResourceFoldersPage(
					siteExternalReferenceCode, fragmentSetExternalReferenceCode,
					Pagination.of(1, totalCount + 2));

			List<ResourceFolder> resourceFolders1 =
				(List<ResourceFolder>)page1.getItems();

			Assert.assertEquals(
				resourceFolders1.toString(), totalCount + 2,
				resourceFolders1.size());

			Page<ResourceFolder> page2 =
				resourceFolderResource.getSiteFragmentSetResourceFoldersPage(
					siteExternalReferenceCode, fragmentSetExternalReferenceCode,
					Pagination.of(2, totalCount + 2));

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<ResourceFolder> resourceFolders2 =
				(List<ResourceFolder>)page2.getItems();

			Assert.assertEquals(
				resourceFolders2.toString(), 1, resourceFolders2.size());

			Page<ResourceFolder> page3 =
				resourceFolderResource.getSiteFragmentSetResourceFoldersPage(
					siteExternalReferenceCode, fragmentSetExternalReferenceCode,
					Pagination.of(1, (int)totalCount + 3));

			assertContains(
				resourceFolder1, (List<ResourceFolder>)page3.getItems());
			assertContains(
				resourceFolder2, (List<ResourceFolder>)page3.getItems());
			assertContains(
				resourceFolder3, (List<ResourceFolder>)page3.getItems());
		}
	}

	protected ResourceFolder
			testGetSiteFragmentSetResourceFoldersPage_addResourceFolder(
				String siteExternalReferenceCode,
				String fragmentSetExternalReferenceCode,
				ResourceFolder resourceFolder)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected String
			testGetSiteFragmentSetResourceFoldersPage_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	protected String
			testGetSiteFragmentSetResourceFoldersPage_getIrrelevantSiteExternalReferenceCode()
		throws Exception {

		return irrelevantGroup.getExternalReferenceCode();
	}

	protected String
			testGetSiteFragmentSetResourceFoldersPage_getFragmentSetExternalReferenceCode()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected String
			testGetSiteFragmentSetResourceFoldersPage_getIrrelevantFragmentSetExternalReferenceCode()
		throws Exception {

		return null;
	}

	@Test
	public void testGetSiteResourceFolder() throws Exception {
		ResourceFolder postResourceFolder =
			testGetSiteResourceFolder_addResourceFolder();

		ResourceFolder getResourceFolder =
			resourceFolderResource.getSiteResourceFolder(
				testGetSiteResourceFolder_getSiteExternalReferenceCode(),
				postResourceFolder.getExternalReferenceCode());

		assertEquals(postResourceFolder, getResourceFolder);
		assertValid(getResourceFolder);
	}

	protected ResourceFolder testGetSiteResourceFolder_addResourceFolder()
		throws Exception {

		return resourceFolderResource.postSiteResourceFolder(
			testGroup.getExternalReferenceCode(), randomResourceFolder());
	}

	protected String testGetSiteResourceFolder_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	@Test
	public void testGetSiteResourceFolderResourceFoldersPage()
		throws Exception {

		String siteExternalReferenceCode =
			testGetSiteResourceFolderResourceFoldersPage_getSiteExternalReferenceCode();
		String irrelevantSiteExternalReferenceCode =
			testGetSiteResourceFolderResourceFoldersPage_getIrrelevantSiteExternalReferenceCode();
		String resourceFolderExternalReferenceCode =
			testGetSiteResourceFolderResourceFoldersPage_getResourceFolderExternalReferenceCode();
		String irrelevantResourceFolderExternalReferenceCode =
			testGetSiteResourceFolderResourceFoldersPage_getIrrelevantResourceFolderExternalReferenceCode();

		Page<ResourceFolder> page =
			resourceFolderResource.getSiteResourceFolderResourceFoldersPage(
				siteExternalReferenceCode, resourceFolderExternalReferenceCode,
				Pagination.of(1, 10));

		long totalCount = page.getTotalCount();

		if ((irrelevantSiteExternalReferenceCode != null) &&
			(irrelevantResourceFolderExternalReferenceCode != null)) {

			ResourceFolder irrelevantResourceFolder =
				testGetSiteResourceFolderResourceFoldersPage_addResourceFolder(
					irrelevantSiteExternalReferenceCode,
					irrelevantResourceFolderExternalReferenceCode,
					randomIrrelevantResourceFolder());

			page =
				resourceFolderResource.getSiteResourceFolderResourceFoldersPage(
					irrelevantSiteExternalReferenceCode,
					irrelevantResourceFolderExternalReferenceCode,
					Pagination.of(1, (int)totalCount + 1));

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantResourceFolder,
				(List<ResourceFolder>)page.getItems());
			assertValid(
				page,
				testGetSiteResourceFolderResourceFoldersPage_getExpectedActions(
					irrelevantSiteExternalReferenceCode,
					irrelevantResourceFolderExternalReferenceCode));
		}

		ResourceFolder resourceFolder1 =
			testGetSiteResourceFolderResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, resourceFolderExternalReferenceCode,
				randomResourceFolder());

		ResourceFolder resourceFolder2 =
			testGetSiteResourceFolderResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, resourceFolderExternalReferenceCode,
				randomResourceFolder());

		page = resourceFolderResource.getSiteResourceFolderResourceFoldersPage(
			siteExternalReferenceCode, resourceFolderExternalReferenceCode,
			Pagination.of(1, (int)totalCount + 2));

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(resourceFolder1, (List<ResourceFolder>)page.getItems());
		assertContains(resourceFolder2, (List<ResourceFolder>)page.getItems());
		assertValid(
			page,
			testGetSiteResourceFolderResourceFoldersPage_getExpectedActions(
				siteExternalReferenceCode,
				resourceFolderExternalReferenceCode));
	}

	protected Map<String, Map<String, String>>
			testGetSiteResourceFolderResourceFoldersPage_getExpectedActions(
				String siteExternalReferenceCode,
				String resourceFolderExternalReferenceCode)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		return expectedActions;
	}

	@Test
	public void testGetSiteResourceFolderResourceFoldersPageWithPagination()
		throws Exception {

		String siteExternalReferenceCode =
			testGetSiteResourceFolderResourceFoldersPage_getSiteExternalReferenceCode();
		String resourceFolderExternalReferenceCode =
			testGetSiteResourceFolderResourceFoldersPage_getResourceFolderExternalReferenceCode();

		Page<ResourceFolder> resourceFoldersPage =
			resourceFolderResource.getSiteResourceFolderResourceFoldersPage(
				siteExternalReferenceCode, resourceFolderExternalReferenceCode,
				null);

		int totalCount = GetterUtil.getInteger(
			resourceFoldersPage.getTotalCount());

		ResourceFolder resourceFolder1 =
			testGetSiteResourceFolderResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, resourceFolderExternalReferenceCode,
				randomResourceFolder());

		ResourceFolder resourceFolder2 =
			testGetSiteResourceFolderResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, resourceFolderExternalReferenceCode,
				randomResourceFolder());

		ResourceFolder resourceFolder3 =
			testGetSiteResourceFolderResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, resourceFolderExternalReferenceCode,
				randomResourceFolder());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<ResourceFolder> page1 =
				resourceFolderResource.getSiteResourceFolderResourceFoldersPage(
					siteExternalReferenceCode,
					resourceFolderExternalReferenceCode,
					Pagination.of(
						(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
						pageSizeLimit));

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				resourceFolder1, (List<ResourceFolder>)page1.getItems());

			Page<ResourceFolder> page2 =
				resourceFolderResource.getSiteResourceFolderResourceFoldersPage(
					siteExternalReferenceCode,
					resourceFolderExternalReferenceCode,
					Pagination.of(
						(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
						pageSizeLimit));

			assertContains(
				resourceFolder2, (List<ResourceFolder>)page2.getItems());

			Page<ResourceFolder> page3 =
				resourceFolderResource.getSiteResourceFolderResourceFoldersPage(
					siteExternalReferenceCode,
					resourceFolderExternalReferenceCode,
					Pagination.of(
						(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
						pageSizeLimit));

			assertContains(
				resourceFolder3, (List<ResourceFolder>)page3.getItems());
		}
		else {
			Page<ResourceFolder> page1 =
				resourceFolderResource.getSiteResourceFolderResourceFoldersPage(
					siteExternalReferenceCode,
					resourceFolderExternalReferenceCode,
					Pagination.of(1, totalCount + 2));

			List<ResourceFolder> resourceFolders1 =
				(List<ResourceFolder>)page1.getItems();

			Assert.assertEquals(
				resourceFolders1.toString(), totalCount + 2,
				resourceFolders1.size());

			Page<ResourceFolder> page2 =
				resourceFolderResource.getSiteResourceFolderResourceFoldersPage(
					siteExternalReferenceCode,
					resourceFolderExternalReferenceCode,
					Pagination.of(2, totalCount + 2));

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<ResourceFolder> resourceFolders2 =
				(List<ResourceFolder>)page2.getItems();

			Assert.assertEquals(
				resourceFolders2.toString(), 1, resourceFolders2.size());

			Page<ResourceFolder> page3 =
				resourceFolderResource.getSiteResourceFolderResourceFoldersPage(
					siteExternalReferenceCode,
					resourceFolderExternalReferenceCode,
					Pagination.of(1, (int)totalCount + 3));

			assertContains(
				resourceFolder1, (List<ResourceFolder>)page3.getItems());
			assertContains(
				resourceFolder2, (List<ResourceFolder>)page3.getItems());
			assertContains(
				resourceFolder3, (List<ResourceFolder>)page3.getItems());
		}
	}

	protected ResourceFolder
			testGetSiteResourceFolderResourceFoldersPage_addResourceFolder(
				String siteExternalReferenceCode,
				String resourceFolderExternalReferenceCode,
				ResourceFolder resourceFolder)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected String
			testGetSiteResourceFolderResourceFoldersPage_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	protected String
			testGetSiteResourceFolderResourceFoldersPage_getIrrelevantSiteExternalReferenceCode()
		throws Exception {

		return irrelevantGroup.getExternalReferenceCode();
	}

	protected String
			testGetSiteResourceFolderResourceFoldersPage_getResourceFolderExternalReferenceCode()
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	protected String
			testGetSiteResourceFolderResourceFoldersPage_getIrrelevantResourceFolderExternalReferenceCode()
		throws Exception {

		return null;
	}

	@Test
	public void testGetSiteResourceFoldersPage() throws Exception {
		String siteExternalReferenceCode =
			testGetSiteResourceFoldersPage_getSiteExternalReferenceCode();
		String irrelevantSiteExternalReferenceCode =
			testGetSiteResourceFoldersPage_getIrrelevantSiteExternalReferenceCode();

		Page<ResourceFolder> page =
			resourceFolderResource.getSiteResourceFoldersPage(
				siteExternalReferenceCode, null, Pagination.of(1, 10));

		long totalCount = page.getTotalCount();

		if (irrelevantSiteExternalReferenceCode != null) {
			ResourceFolder irrelevantResourceFolder =
				testGetSiteResourceFoldersPage_addResourceFolder(
					irrelevantSiteExternalReferenceCode,
					randomIrrelevantResourceFolder());

			page = resourceFolderResource.getSiteResourceFoldersPage(
				irrelevantSiteExternalReferenceCode, null,
				Pagination.of(1, (int)totalCount + 1));

			Assert.assertEquals(totalCount + 1, page.getTotalCount());

			assertContains(
				irrelevantResourceFolder,
				(List<ResourceFolder>)page.getItems());
			assertValid(
				page,
				testGetSiteResourceFoldersPage_getExpectedActions(
					irrelevantSiteExternalReferenceCode));
		}

		ResourceFolder resourceFolder1 =
			testGetSiteResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, randomResourceFolder());

		ResourceFolder resourceFolder2 =
			testGetSiteResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, randomResourceFolder());

		page = resourceFolderResource.getSiteResourceFoldersPage(
			siteExternalReferenceCode, null,
			Pagination.of(1, (int)totalCount + 2));

		Assert.assertEquals(totalCount + 2, page.getTotalCount());

		assertContains(resourceFolder1, (List<ResourceFolder>)page.getItems());
		assertContains(resourceFolder2, (List<ResourceFolder>)page.getItems());
		assertValid(
			page,
			testGetSiteResourceFoldersPage_getExpectedActions(
				siteExternalReferenceCode));
	}

	protected Map<String, Map<String, String>>
			testGetSiteResourceFoldersPage_getExpectedActions(
				String siteExternalReferenceCode)
		throws Exception {

		Map<String, Map<String, String>> expectedActions = new HashMap<>();

		Map createBatchAction = new HashMap<>();
		createBatchAction.put("method", "POST");
		createBatchAction.put(
			"href",
			("http://localhost:" + PortalUtil.getPortalServerPort(false) +
				"/o/headless-admin-fragment/v1.0/sites/{siteExternalReferenceCode}/resource-folders/batch").
					replace(
						"{siteExternalReferenceCode}",
						String.valueOf(siteExternalReferenceCode)));

		expectedActions.put("createBatch", createBatchAction);

		return expectedActions;
	}

	@Test
	public void testGetSiteResourceFoldersPageWithFilterDateTimeEquals()
		throws Exception {

		List<EntityField> entityFields = getEntityFields(
			EntityField.Type.DATE_TIME);

		if (entityFields.isEmpty()) {
			return;
		}

		String siteExternalReferenceCode =
			testGetSiteResourceFoldersPage_getSiteExternalReferenceCode();

		ResourceFolder resourceFolder1 = randomResourceFolder();

		resourceFolder1 = testGetSiteResourceFoldersPage_addResourceFolder(
			siteExternalReferenceCode, resourceFolder1);

		for (EntityField entityField : entityFields) {
			Page<ResourceFolder> page =
				resourceFolderResource.getSiteResourceFoldersPage(
					siteExternalReferenceCode,
					getFilterString(entityField, "between", resourceFolder1),
					Pagination.of(1, 2));

			assertEquals(
				Collections.singletonList(resourceFolder1),
				(List<ResourceFolder>)page.getItems());
		}
	}

	@Test
	public void testGetSiteResourceFoldersPageWithFilterDoubleEquals()
		throws Exception {

		testGetSiteResourceFoldersPageWithFilter("eq", EntityField.Type.DOUBLE);
	}

	@Test
	public void testGetSiteResourceFoldersPageWithFilterStringContains()
		throws Exception {

		testGetSiteResourceFoldersPageWithFilter(
			"contains", EntityField.Type.STRING);
	}

	@Test
	public void testGetSiteResourceFoldersPageWithFilterStringEquals()
		throws Exception {

		testGetSiteResourceFoldersPageWithFilter("eq", EntityField.Type.STRING);
	}

	@Test
	public void testGetSiteResourceFoldersPageWithFilterStringStartsWith()
		throws Exception {

		testGetSiteResourceFoldersPageWithFilter(
			"startswith", EntityField.Type.STRING);
	}

	protected void testGetSiteResourceFoldersPageWithFilter(
			String operator, EntityField.Type type)
		throws Exception {

		List<EntityField> entityFields = getEntityFields(type);

		if (entityFields.isEmpty()) {
			return;
		}

		String siteExternalReferenceCode =
			testGetSiteResourceFoldersPage_getSiteExternalReferenceCode();

		ResourceFolder resourceFolder1 =
			testGetSiteResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, randomResourceFolder());

		@SuppressWarnings("PMD.UnusedLocalVariable")
		ResourceFolder resourceFolder2 =
			testGetSiteResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, randomResourceFolder());

		for (EntityField entityField : entityFields) {
			Page<ResourceFolder> page =
				resourceFolderResource.getSiteResourceFoldersPage(
					siteExternalReferenceCode,
					getFilterString(entityField, operator, resourceFolder1),
					Pagination.of(1, 2));

			assertEquals(
				Collections.singletonList(resourceFolder1),
				(List<ResourceFolder>)page.getItems());
		}
	}

	@Test
	public void testGetSiteResourceFoldersPageWithPagination()
		throws Exception {

		String siteExternalReferenceCode =
			testGetSiteResourceFoldersPage_getSiteExternalReferenceCode();

		Page<ResourceFolder> resourceFoldersPage =
			resourceFolderResource.getSiteResourceFoldersPage(
				siteExternalReferenceCode, null, null);

		int totalCount = GetterUtil.getInteger(
			resourceFoldersPage.getTotalCount());

		ResourceFolder resourceFolder1 =
			testGetSiteResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, randomResourceFolder());

		ResourceFolder resourceFolder2 =
			testGetSiteResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, randomResourceFolder());

		ResourceFolder resourceFolder3 =
			testGetSiteResourceFoldersPage_addResourceFolder(
				siteExternalReferenceCode, randomResourceFolder());

		// See com.liferay.portal.vulcan.internal.configuration.HeadlessAPICompanyConfiguration#pageSizeLimit

		int pageSizeLimit = 500;

		if (totalCount >= (pageSizeLimit - 2)) {
			Page<ResourceFolder> page1 =
				resourceFolderResource.getSiteResourceFoldersPage(
					siteExternalReferenceCode, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 1.0) / pageSizeLimit),
						pageSizeLimit));

			Assert.assertEquals(totalCount + 3, page1.getTotalCount());

			assertContains(
				resourceFolder1, (List<ResourceFolder>)page1.getItems());

			Page<ResourceFolder> page2 =
				resourceFolderResource.getSiteResourceFoldersPage(
					siteExternalReferenceCode, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 2.0) / pageSizeLimit),
						pageSizeLimit));

			assertContains(
				resourceFolder2, (List<ResourceFolder>)page2.getItems());

			Page<ResourceFolder> page3 =
				resourceFolderResource.getSiteResourceFoldersPage(
					siteExternalReferenceCode, null,
					Pagination.of(
						(int)Math.ceil((totalCount + 3.0) / pageSizeLimit),
						pageSizeLimit));

			assertContains(
				resourceFolder3, (List<ResourceFolder>)page3.getItems());
		}
		else {
			Page<ResourceFolder> page1 =
				resourceFolderResource.getSiteResourceFoldersPage(
					siteExternalReferenceCode, null,
					Pagination.of(1, totalCount + 2));

			List<ResourceFolder> resourceFolders1 =
				(List<ResourceFolder>)page1.getItems();

			Assert.assertEquals(
				resourceFolders1.toString(), totalCount + 2,
				resourceFolders1.size());

			Page<ResourceFolder> page2 =
				resourceFolderResource.getSiteResourceFoldersPage(
					siteExternalReferenceCode, null,
					Pagination.of(2, totalCount + 2));

			Assert.assertEquals(totalCount + 3, page2.getTotalCount());

			List<ResourceFolder> resourceFolders2 =
				(List<ResourceFolder>)page2.getItems();

			Assert.assertEquals(
				resourceFolders2.toString(), 1, resourceFolders2.size());

			Page<ResourceFolder> page3 =
				resourceFolderResource.getSiteResourceFoldersPage(
					siteExternalReferenceCode, null,
					Pagination.of(1, (int)totalCount + 3));

			assertContains(
				resourceFolder1, (List<ResourceFolder>)page3.getItems());
			assertContains(
				resourceFolder2, (List<ResourceFolder>)page3.getItems());
			assertContains(
				resourceFolder3, (List<ResourceFolder>)page3.getItems());
		}
	}

	protected ResourceFolder testGetSiteResourceFoldersPage_addResourceFolder(
			String siteExternalReferenceCode, ResourceFolder resourceFolder)
		throws Exception {

		return resourceFolderResource.postSiteResourceFolder(
			siteExternalReferenceCode, resourceFolder);
	}

	protected String
			testGetSiteResourceFoldersPage_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	protected String
			testGetSiteResourceFoldersPage_getIrrelevantSiteExternalReferenceCode()
		throws Exception {

		return irrelevantGroup.getExternalReferenceCode();
	}

	@Test
	public void testPostSiteFragmentSetResourceFolder() throws Exception {
		ResourceFolder randomResourceFolder = randomResourceFolder();

		ResourceFolder postResourceFolder =
			testPostSiteFragmentSetResourceFolder_addResourceFolder(
				randomResourceFolder);

		assertEquals(randomResourceFolder, postResourceFolder);
		assertValid(postResourceFolder);
	}

	protected ResourceFolder
			testPostSiteFragmentSetResourceFolder_addResourceFolder(
				ResourceFolder resourceFolder)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testPostSiteResourceFolder() throws Exception {
		ResourceFolder randomResourceFolder = randomResourceFolder();

		ResourceFolder postResourceFolder =
			testPostSiteResourceFolder_addResourceFolder(randomResourceFolder);

		assertEquals(randomResourceFolder, postResourceFolder);
		assertValid(postResourceFolder);
	}

	protected ResourceFolder testPostSiteResourceFolder_addResourceFolder(
			ResourceFolder resourceFolder)
		throws Exception {

		throw new UnsupportedOperationException(
			"This method needs to be implemented");
	}

	@Test
	public void testPutSiteResourceFolder() throws Exception {
		ResourceFolder postResourceFolder =
			testPutSiteResourceFolder_addResourceFolder();

		ResourceFolder randomResourceFolder = randomResourceFolder();

		ResourceFolder putResourceFolder =
			resourceFolderResource.putSiteResourceFolder(
				testPutSiteResourceFolder_getSiteExternalReferenceCode(),
				postResourceFolder.getExternalReferenceCode(),
				randomResourceFolder);

		assertEquals(randomResourceFolder, putResourceFolder);
		assertValid(putResourceFolder);

		ResourceFolder getResourceFolder =
			resourceFolderResource.getSiteResourceFolder(
				testPutSiteResourceFolder_getSiteExternalReferenceCode(),
				putResourceFolder.getExternalReferenceCode());

		assertEquals(randomResourceFolder, getResourceFolder);
		assertValid(getResourceFolder);
	}

	protected ResourceFolder testPutSiteResourceFolder_addResourceFolder()
		throws Exception {

		return resourceFolderResource.postSiteResourceFolder(
			testGroup.getExternalReferenceCode(), randomResourceFolder());
	}

	protected String testPutSiteResourceFolder_getSiteExternalReferenceCode()
		throws Exception {

		return testGroup.getExternalReferenceCode();
	}

	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		ResourceFolder resourceFolder1 =
			testBatchEngineDeleteImportTask_addSiteResourceFolder();

		testBatchEngineDeleteImportTask_deleteResourceFolder(
			200, resourceFolder1.getExternalReferenceCode(),
			"siteExternalReferenceCode", testGroup.getExternalReferenceCode());

		assertHttpResponseStatusCode(
			404,
			resourceFolderResource.getSiteResourceFolderHttpResponse(
				testBatchEngineDeleteImportTask_getSiteExternalReferenceCode(),
				resourceFolder1.getExternalReferenceCode()));
	}

	protected ResourceFolder
			testBatchEngineDeleteImportTask_addSiteResourceFolder()
		throws Exception {

		return testDeleteSiteResourceFolder_addResourceFolder();
	}

	protected void testBatchEngineDeleteImportTask_deleteResourceFolder(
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
					"/o/headless-batch-engine/v1.0/import-task/com.liferay.headless.admin.fragment.dto.v1_0.ResourceFolder");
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
		ResourceFolder resourceFolder, List<ResourceFolder> resourceFolders) {

		boolean contains = false;

		for (ResourceFolder item : resourceFolders) {
			if (equals(resourceFolder, item)) {
				contains = true;

				break;
			}
		}

		Assert.assertTrue(
			resourceFolders + " does not contain " + resourceFolder, contains);
	}

	protected void assertHttpResponseStatusCode(
		int expectedHttpResponseStatusCode,
		HttpInvoker.HttpResponse actualHttpResponse) {

		Assert.assertEquals(
			expectedHttpResponseStatusCode, actualHttpResponse.getStatusCode());
	}

	protected void assertEquals(
		ResourceFolder resourceFolder1, ResourceFolder resourceFolder2) {

		Assert.assertTrue(
			resourceFolder1 + " does not equal " + resourceFolder2,
			equals(resourceFolder1, resourceFolder2));
	}

	protected void assertEquals(
		List<ResourceFolder> resourceFolders1,
		List<ResourceFolder> resourceFolders2) {

		Assert.assertEquals(resourceFolders1.size(), resourceFolders2.size());

		for (int i = 0; i < resourceFolders1.size(); i++) {
			ResourceFolder resourceFolder1 = resourceFolders1.get(i);
			ResourceFolder resourceFolder2 = resourceFolders2.get(i);

			assertEquals(resourceFolder1, resourceFolder2);
		}
	}

	protected void assertEqualsIgnoringOrder(
		List<ResourceFolder> resourceFolders1,
		List<ResourceFolder> resourceFolders2) {

		Assert.assertEquals(resourceFolders1.size(), resourceFolders2.size());

		for (ResourceFolder resourceFolder1 : resourceFolders1) {
			boolean contains = false;

			for (ResourceFolder resourceFolder2 : resourceFolders2) {
				if (equals(resourceFolder1, resourceFolder2)) {
					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				resourceFolders2 + " does not contain " + resourceFolder1,
				contains);
		}
	}

	protected void assertValid(ResourceFolder resourceFolder) throws Exception {
		boolean valid = true;

		if (resourceFolder.getDateCreated() == null) {
			valid = false;
		}

		if (resourceFolder.getDateModified() == null) {
			valid = false;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("creator", additionalAssertFieldName)) {
				if (resourceFolder.getCreator() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (resourceFolder.getExternalReferenceCode() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals("fragmentSet", additionalAssertFieldName)) {
				if (resourceFolder.getFragmentSet() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"fragmentSetExternalReferenceCode",
					additionalAssertFieldName)) {

				if (resourceFolder.getFragmentSetExternalReferenceCode() ==
						null) {

					valid = false;
				}

				continue;
			}

			if (Objects.equals("name", additionalAssertFieldName)) {
				if (resourceFolder.getName() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"parentResourceFolder", additionalAssertFieldName)) {

				if (resourceFolder.getParentResourceFolder() == null) {
					valid = false;
				}

				continue;
			}

			if (Objects.equals(
					"parentResourceFolderExternalReferenceCode",
					additionalAssertFieldName)) {

				if (resourceFolder.
						getParentResourceFolderExternalReferenceCode() ==
							null) {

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

	protected void assertValid(Page<ResourceFolder> page) {
		assertValid(page, Collections.emptyMap());
	}

	protected void assertValid(
		Page<ResourceFolder> page,
		Map<String, Map<String, String>> expectedActions) {

		boolean valid = false;

		java.util.Collection<ResourceFolder> resourceFolders = page.getItems();

		int size = resourceFolders.size();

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
					com.liferay.headless.admin.fragment.dto.v1_0.ResourceFolder.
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
		ResourceFolder resourceFolder1, ResourceFolder resourceFolder2) {

		if (resourceFolder1 == resourceFolder2) {
			return true;
		}

		for (String additionalAssertFieldName :
				getAdditionalAssertFieldNames()) {

			if (Objects.equals("creator", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						resourceFolder1.getCreator(),
						resourceFolder2.getCreator())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("dateCreated", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						resourceFolder1.getDateCreated(),
						resourceFolder2.getDateCreated())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("dateModified", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						resourceFolder1.getDateModified(),
						resourceFolder2.getDateModified())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"externalReferenceCode", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						resourceFolder1.getExternalReferenceCode(),
						resourceFolder2.getExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("fragmentSet", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						resourceFolder1.getFragmentSet(),
						resourceFolder2.getFragmentSet())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"fragmentSetExternalReferenceCode",
					additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						resourceFolder1.getFragmentSetExternalReferenceCode(),
						resourceFolder2.
							getFragmentSetExternalReferenceCode())) {

					return false;
				}

				continue;
			}

			if (Objects.equals("name", additionalAssertFieldName)) {
				if (!Objects.deepEquals(
						resourceFolder1.getName(), resourceFolder2.getName())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"parentResourceFolder", additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						resourceFolder1.getParentResourceFolder(),
						resourceFolder2.getParentResourceFolder())) {

					return false;
				}

				continue;
			}

			if (Objects.equals(
					"parentResourceFolderExternalReferenceCode",
					additionalAssertFieldName)) {

				if (!Objects.deepEquals(
						resourceFolder1.
							getParentResourceFolderExternalReferenceCode(),
						resourceFolder2.
							getParentResourceFolderExternalReferenceCode())) {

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

		if (!(_resourceFolderResource instanceof EntityModelResource)) {
			throw new UnsupportedOperationException(
				"Resource is not an instance of EntityModelResource");
		}

		EntityModelResource entityModelResource =
			(EntityModelResource)_resourceFolderResource;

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
		ResourceFolder resourceFolder) {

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
				Date date = resourceFolder.getDateCreated();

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

				sb.append(_format.format(resourceFolder.getDateCreated()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("dateModified")) {
			if (operator.equals("between")) {
				Date date = resourceFolder.getDateModified();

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

				sb.append(_format.format(resourceFolder.getDateModified()));
			}

			return sb.toString();
		}

		if (entityFieldName.equals("externalReferenceCode")) {
			Object object = resourceFolder.getExternalReferenceCode();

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

		if (entityFieldName.equals("fragmentSet")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals("fragmentSetExternalReferenceCode")) {
			Object object =
				resourceFolder.getFragmentSetExternalReferenceCode();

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
			Object object = resourceFolder.getName();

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

		if (entityFieldName.equals("parentResourceFolder")) {
			throw new IllegalArgumentException(
				"Invalid entity field " + entityFieldName);
		}

		if (entityFieldName.equals(
				"parentResourceFolderExternalReferenceCode")) {

			Object object =
				resourceFolder.getParentResourceFolderExternalReferenceCode();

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

	protected ResourceFolder randomResourceFolder() throws Exception {
		return new ResourceFolder() {
			{
				dateCreated = RandomTestUtil.nextDate();
				dateModified = RandomTestUtil.nextDate();
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				fragmentSetExternalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				name = StringUtil.toLowerCase(RandomTestUtil.randomString());
				parentResourceFolderExternalReferenceCode =
					StringUtil.toLowerCase(RandomTestUtil.randomString());
			}
		};
	}

	protected ResourceFolder randomIrrelevantResourceFolder() throws Exception {
		ResourceFolder randomIrrelevantResourceFolder = randomResourceFolder();

		return randomIrrelevantResourceFolder;
	}

	protected ResourceFolder randomPatchResourceFolder() throws Exception {
		return randomResourceFolder();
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

	protected ResourceFolderResource resourceFolderResource;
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
		LogFactoryUtil.getLog(BaseResourceFolderResourceTestCase.class);

	private static Format _format;

	private com.liferay.portal.kernel.model.User _testCompanyAdminUser;

	@Inject
	private
		com.liferay.headless.admin.fragment.resource.v1_0.ResourceFolderResource
			_resourceFolderResource;

}
// LIFERAY-REST-BUILDER-HASH:1568591368