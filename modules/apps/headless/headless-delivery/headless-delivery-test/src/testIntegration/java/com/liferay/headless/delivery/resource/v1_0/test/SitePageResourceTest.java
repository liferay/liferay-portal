/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.resource.v1_0.test;

import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.entry.rel.service.AssetEntryAssetCategoryRelLocalService;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetTag;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.kernel.service.AssetTagLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.client.extension.constants.ClientExtensionEntryConstants;
import com.liferay.client.extension.model.ClientExtensionEntry;
import com.liferay.client.extension.model.ClientExtensionEntryRel;
import com.liferay.client.extension.service.ClientExtensionEntryLocalService;
import com.liferay.client.extension.service.ClientExtensionEntryRelLocalService;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.model.DepotEntryGroupRel;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.test.util.DLTestUtil;
import com.liferay.expando.kernel.model.ExpandoBridge;
import com.liferay.expando.kernel.model.ExpandoColumnConstants;
import com.liferay.expando.kernel.model.ExpandoTable;
import com.liferay.expando.kernel.service.ExpandoColumnLocalService;
import com.liferay.expando.kernel.service.ExpandoTableLocalService;
import com.liferay.expando.kernel.service.ExpandoTableLocalServiceUtil;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.headless.delivery.client.custom.field.CustomField;
import com.liferay.headless.delivery.client.custom.field.CustomValue;
import com.liferay.headless.delivery.client.dto.v1_0.ClientExtension;
import com.liferay.headless.delivery.client.dto.v1_0.ContentDocument;
import com.liferay.headless.delivery.client.dto.v1_0.OpenGraphSettings;
import com.liferay.headless.delivery.client.dto.v1_0.PageDefinition;
import com.liferay.headless.delivery.client.dto.v1_0.PageElement;
import com.liferay.headless.delivery.client.dto.v1_0.PagePermission;
import com.liferay.headless.delivery.client.dto.v1_0.PageSettings;
import com.liferay.headless.delivery.client.dto.v1_0.ParentSitePage;
import com.liferay.headless.delivery.client.dto.v1_0.RenderedPage;
import com.liferay.headless.delivery.client.dto.v1_0.SEOSettings;
import com.liferay.headless.delivery.client.dto.v1_0.Settings;
import com.liferay.headless.delivery.client.dto.v1_0.SiteMapSettings;
import com.liferay.headless.delivery.client.dto.v1_0.SitePage;
import com.liferay.headless.delivery.client.dto.v1_0.SitePageNavigationMenuSettings;
import com.liferay.headless.delivery.client.dto.v1_0.TaxonomyCategoryBrief;
import com.liferay.headless.delivery.client.dto.v1_0.TaxonomyCategoryReference;
import com.liferay.headless.delivery.client.pagination.Page;
import com.liferay.headless.delivery.client.problem.Problem;
import com.liferay.headless.delivery.client.resource.v1_0.SitePageResource;
import com.liferay.headless.delivery.client.serdes.v1_0.SitePageSerDes;
import com.liferay.headless.delivery.resource.v1_0.test.util.TaxonomyCategoryTestUtil;
import com.liferay.layout.admin.kernel.model.LayoutTypePortletConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutFriendlyURLRandomizerBumper;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.oauth2.provider.scope.ScopeChecker;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.ModelHintsUtil;
import com.liferay.portal.kernel.model.ResourceAction;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactory;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.VirtualHostLocalService;
import com.liferay.portal.kernel.service.permission.LayoutPermission;
import com.liferay.portal.kernel.servlet.ServletContextPool;
import com.liferay.portal.kernel.servlet.taglib.DynamicInclude;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleThreadLocal;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PrefsPropsUtil;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.TreeMapBuilder;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.accept.language.AcceptLanguage;
import com.liferay.portal.vulcan.crud.VulcanCRUDItemDelegateBuilder.VulcanCRUDItemDelegateSafeCloseable;
import com.liferay.portal.vulcan.crud.VulcanCRUDItemDelegateBuilderRegistry;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.constants.SegmentsExperienceConstants;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.segments.test.util.SegmentsTestUtil;

import jakarta.portlet.PortletPreferences;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.PathSegment;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.core.UriInfo;

import java.io.Serializable;

import java.net.URI;
import java.net.URLEncoder;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Javier Gamarra
 */
@FeatureFlag("LPS-178052")
@RunWith(Arquillian.class)
public class SitePageResourceTest extends BaseSitePageResourceTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			testGroup.getCompanyId(), true, "LPS-178052");

		_originalName = PrincipalThreadLocal.getName();

		PrincipalThreadLocal.setName(TestPropsValues.getUserId());

		SitePageResource.Builder builder = SitePageResource.builder();

		sitePageResource = builder.authentication(
			"test@liferay.com", PropsValues.DEFAULT_ADMIN_PASSWORD
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).header(
			"X-Liferay-Accept-All-Languages", "true"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	@After
	@Override
	public void tearDown() throws Exception {
		super.tearDown();

		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			testGroup.getCompanyId(), false, "LPS-178052");

		PrincipalThreadLocal.setName(_originalName);
	}

	@FeatureFlag("LPD-57283")
	@Override
	@Test
	@TestInfo(
		{"LPD-67244", "LPD-75168", "LPD-75364", "LPD-108819", "LPD-116117"}
	)
	public void testGetSiteSitePage() throws Exception {
		super.testGetSiteSitePage();

		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			testGroup.getCompanyId(), true, "LPD-57283");

		_testGetSiteSitePageTaxonomyCategoryBriefsWithoutViewPermission();
		_testGetSiteSitePageWithContentPage();
		_testGetSiteSitePageWithDesignLibraryMasterPage();
		_testGetSiteSitePageWithInvalidFriendlyURL();
		_testGetSiteSitePageWithLocalization();
		_testGetSiteSitePageWithMasterPage();
		_testGetSiteSitePageWithPagePermissions();
		_testGetSiteSitePageWithoutPermissions();
	}

	@Override
	@Test
	public void testGetSiteSitePageExperienceExperienceKey() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(testGroup);

		String friendlyURL = layout.getFriendlyURL();

		SitePage sitePage =
			sitePageResource.getSiteSitePageExperienceExperienceKey(
				testGroup.getGroupId(), friendlyURL.substring(1),
				SegmentsExperienceConstants.KEY_DEFAULT);

		Assert.assertNotNull(sitePage);
		Assert.assertNotNull(sitePage.getExperience());
	}

	@Override
	@Test
	public void testGetSiteSitePageExperienceExperienceKeyRenderedPage()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(testGroup);

		Layout draftLayout = layout.fetchDraftLayout();

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		String friendlyURL = layout.getFriendlyURL();

		SegmentsExperience segmentsExperience =
			SegmentsTestUtil.addSegmentsExperience(
				testGroup.getGroupId(), draftLayout.getPlid());

		Assert.assertNotNull(
			sitePageResource.getSiteSitePageExperienceExperienceKeyRenderedPage(
				testGroup.getGroupId(), friendlyURL.substring(1),
				segmentsExperience.getSegmentsExperienceKey()));
	}

	@Override
	@Test
	@TestInfo({"LPD-56213", "LPD-94135", "LPD-99363", "LPD-103697"})
	public void testGetSiteSitePageRenderedPage() throws Exception {
		_testGetSiteSitePageRenderedPage();
		_testGetSiteSitePageRenderedPageInRequestedLocale();
		_testGetSiteSitePageRenderedPagePortalURL();
	}

	@Test
	@TestInfo("LPD-80347")
	public void testGetSiteSitePageRenderedPageWithDynamicInclude()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(testGroup);

		Layout draftLayout = layout.fetchDraftLayout();

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		Bundle bundle = FrameworkUtil.getBundle(SitePageResourceTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		String dynamicIncludeContent =
			"<!-- " + RandomTestUtil.randomString() + " -->";

		DynamicInclude dynamicInclude = new DynamicInclude() {

			@Override
			public void include(
				HttpServletRequest httpServletRequest,
				HttpServletResponse httpServletResponse, String key) {

				if (key.equals("/html/common/themes/bottom.jsp#pre")) {
					ServletContext servletContext = ServletContextPool.get(
						StringPool.BLANK);

					if (servletContext == null) {
						return;
					}

					RequestDispatcher requestDispatcher =
						servletContext.getRequestDispatcher(
							"/html/common/themes/body_top.jsp");

					if (requestDispatcher == null) {
						return;
					}

					try {
						requestDispatcher.include(
							httpServletRequest, httpServletResponse);
					}
					catch (Exception exception) {
						throw new RuntimeException(exception);
					}
				}
				else if (key.equals("/html/common/themes/top_head.jsp#post")) {
					try {
						httpServletResponse.getWriter(
						).write(
							dynamicIncludeContent
						);
					}
					catch (Exception exception) {
						throw new RuntimeException(exception);
					}
				}
			}

		};

		ServiceRegistration<DynamicInclude> serviceRegistration =
			bundleContext.registerService(
				DynamicInclude.class, dynamicInclude,
				MapUtil.singletonDictionary(
					"dynamic.include.key",
					new String[] {
						"/html/common/themes/bottom.jsp#pre",
						"/html/common/themes/top_head.jsp#post"
					}));

		try {
			String friendlyURL = layout.getFriendlyURL();

			String pageHTML = sitePageResource.getSiteSitePageRenderedPage(
				layout.getGroupId(), friendlyURL.substring(1));

			Assert.assertTrue(
				pageHTML, pageHTML.contains(dynamicIncludeContent));
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	@Ignore
	@Override
	@Test
	public void testGetSiteSitePagesExperiencesPage() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(testGroup);

		String friendlyURL = layout.getFriendlyURL();

		Page<SitePage> page = sitePageResource.getSiteSitePagesExperiencesPage(
			testGroup.getGroupId(), friendlyURL.substring(1));

		long originalPageCount = page.getTotalCount();

		Layout draftLayout = layout.fetchDraftLayout();

		SegmentsTestUtil.addSegmentsExperience(
			testGroup.getGroupId(), draftLayout.getPlid());

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		page = sitePageResource.getSiteSitePagesExperiencesPage(
			testGroup.getGroupId(), friendlyURL.substring(1));

		Assert.assertEquals(originalPageCount + 1, page.getTotalCount());
	}

	@Override
	@Test
	@TestInfo({"LPD-35928", "LPD-116117"})
	public void testGetSiteSitePagesPage() throws Exception {
		Page<SitePage> sitePagePage = sitePageResource.getSiteSitePagesPage(
			testGroup.getGroupId(), null, null, null, null, null);

		Assert.assertEquals(
			_layoutLocalService.getLayoutsCount(testGroup.getGroupId(), false),
			sitePagePage.getTotalCount());

		_testGetSiteSitePagesPagePageSet();
		_testGetSiteSitePagesPageWithPagePermissions();
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetSiteSitePagesExperiencesPage() throws Exception {
		super.testGraphQLGetSiteSitePagesExperiencesPage();
	}

	@Override
	@Test
	public void testGraphQLGetSiteSitePagesPage() throws Exception {
		Long siteId = testGetSiteSitePagesPage_getSiteId();

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.fetchGroup(siteId));

		ContentLayoutTestUtil.publishLayout(layout.fetchDraftLayout(), layout);

		BaseSitePageResourceTestCase.GraphQLField graphQLField =
			new BaseSitePageResourceTestCase.GraphQLField(
				"sitePages",
				HashMapBuilder.<String, Object>put(
					"siteKey", "\"" + siteId + "\""
				).build(),
				new BaseSitePageResourceTestCase.GraphQLField(
					"items", getGraphQLFields()),
				new BaseSitePageResourceTestCase.GraphQLField("page"),
				new BaseSitePageResourceTestCase.GraphQLField("totalCount"));

		JSONObject sitePagesJSONObject = JSONUtil.getValueAsJSONObject(
			invokeGraphQLQuery(graphQLField), "JSONObject/data",
			"JSONObject/sitePages");

		Assert.assertEquals(
			_layoutLocalService.getLayoutsCount(testGroup.getGroupId(), false),
			sitePagesJSONObject.get("totalCount"));
	}

	@FeatureFlag("LPS-178052")
	@Override
	@Test
	public void testPostSiteSitePage() throws Exception {
		super.testPostSiteSitePage();

		_testPostSiteSitePageFailureDuplicateFriendlyURL();
		_testPostSiteSitePageFailureInvalidTitle();
		_testPostSiteSitePageFailureFriendlyURLContainsDoubleSlash();
		_testPostSiteSitePageFailureFriendlyURLContainsInvalidCharacters();
		_testPostSiteSitePageFailureFriendlyURLEndsWithSlash();
		_testPostSiteSitePageFailureFriendlyURLTooLong();
		_testPostSiteSitePageFailureFriendlyURLTooShort();
		_testPostSiteSitePageFailurePageDefinitionSettingsClientExtensions();
		_testPostSiteSitePageFailurePagePermissionsActionKeyNonexisting();
		_testPostSiteSitePageSuccessCustomFields();
		_testPostSiteSitePageSuccessInvalidParentSitePage();
		_testPostSiteSitePageSuccessKeywords();
		_testPostSiteSitePageSuccessPageDefinition();
		_testPostSiteSitePageSuccessPageDefinitionSettingsClientExtensionEntries();
		_testPostSiteSitePageSuccessPageDefinitionSettingsFaviconFromClientExtensionEntry();
		_testPostSiteSitePageSuccessPageDefinitionSettingsFaviconFromDocument();
		_testPostSiteSitePageSuccessPagePermissions();
		_testPostSiteSitePageSuccessPagePermissionsActionKeysEmpty();
		_testPostSiteSitePageSuccessPagePermissionsEmpty();
		_testPostSiteSitePageSuccessPagePermissionsNull();
		_testPostSiteSitePageSuccessPagePermissionsRoleNonexisting();
		_testPostSiteSitePageSuccessPagePermissionsRoleOwnerMissing();
		_testPostSiteSitePageSuccessPageSettingsOpenGraphSettings();
		_testPostSiteSitePageSuccessPageSettingsSeoSettings();
		_testPostSiteSitePageSuccessPageSettingsSiteNavigationMenuSettings();
		_testPostSiteSitePageSuccessParentSitePage();
		_testPostSiteSitePageSuccessParentSitePageNonexisting();
		_testPostSiteSitePageSuccessTaxonomyCategoryBriefNonexisting();
		_testPostSiteSitePageSuccessTaxonomyCategoryBriefSitePageSiteSiteKeyNull();
		_testPostSiteSitePageSuccessTaxonomyCategoryBriefSitePageSiteSiteKeyNonnull();
		_testPostSiteSitePageSuccessTaxonomyCategoryBriefNonsitePage();
	}

	@Test
	@TestInfo("LPD-57341")
	public void testVulcanCRUDItemDelegateGetItem() throws Exception {

		// Default locale

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage());

		try (VulcanCRUDItemDelegateSafeCloseable<?>
				vulcanCRUDItemDelegateSafeCloseable =
					_getVulcanCRUDItemDelegateWithSafeCloseable(
						LocaleUtil.getDefault())) {

			assertEquals(
				sitePageResource.getSiteSitePage(
					testGroup.getGroupId(), postSitePage.getFriendlyUrlPath()),
				SitePageSerDes.toDTO(
					String.valueOf(
						vulcanCRUDItemDelegateSafeCloseable.getItem(
							postSitePage.getId()))));
		}

		// Different locale

		SitePage randomSitePage = randomSitePage();

		randomSitePage.setFriendlyUrlPath_i18n(
			HashMapBuilder.put(
				"en-US", randomSitePage.getFriendlyUrlPath()
			).put(
				"es-ES", _getRandomFriendlyURL()
			).build());

		postSitePage = testPostSiteSitePage_addSitePage(randomSitePage);

		SitePageResource spainSitePageResource = SitePageResource.builder(
		).authentication(
			"test@liferay.com", PropsValues.DEFAULT_ADMIN_PASSWORD
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.SPAIN
		).build();

		try (VulcanCRUDItemDelegateSafeCloseable<?>
				vulcanCRUDItemDelegateSafeCloseable =
					_getVulcanCRUDItemDelegateWithSafeCloseable(
						LocaleUtil.SPAIN)) {

			assertEquals(
				spainSitePageResource.getSiteSitePage(
					testGroup.getGroupId(), postSitePage.getFriendlyUrlPath()),
				SitePageSerDes.toDTO(
					String.valueOf(
						vulcanCRUDItemDelegateSafeCloseable.getItem(
							postSitePage.getId()))));
		}
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {"friendlyUrlPath", "title"};
	}

	@Override
	protected Collection<EntityField> getEntityFields() throws Exception {
		return super.getEntityFields();
	}

	@Override
	protected SitePage randomSitePage() {
		return new SitePage() {
			{
				dateCreated = RandomTestUtil.nextDate();
				dateModified = RandomTestUtil.nextDate();
				datePublished = RandomTestUtil.nextDate();
				friendlyUrlPath = _getRandomFriendlyURL();
				id = RandomTestUtil.randomLong();
				pageType = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				siteId = testGroup.getGroupId();
				title = StringUtil.toLowerCase(RandomTestUtil.randomString());
				uuid = StringUtil.toLowerCase(RandomTestUtil.randomString());
			}
		};
	}

	@Override
	protected String
			testGraphQLGetSiteSitePageExperienceExperienceKey_getExperienceKey()
		throws Exception {

		return SegmentsEntryConstants.KEY_DEFAULT;
	}

	private ClientExtensionEntry _addClientExtension(String type)
		throws Exception {

		return _clientExtensionEntryLocalService.addClientExtensionEntry(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			StringPool.BLANK,
			Collections.singletonMap(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()),
			StringPool.BLANK, StringPool.BLANK, type,
			UnicodePropertiesBuilder.create(
				true
			).put(
				"url", "http://localhost"
			).buildString());
	}

	private LayoutPageTemplateEntry _addMasterLayoutPageTemplateEntry(
			long groupId)
		throws Exception {

		return LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
			groupId, LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
			WorkflowConstants.STATUS_APPROVED);
	}

	private void _assertEqualsIgnoringOrder(
		TaxonomyCategoryBrief[] taxonomyCategoryBriefs1,
		TaxonomyCategoryBrief[] taxonomyCategoryBriefs2) {

		Assert.assertEquals(
			Arrays.toString(taxonomyCategoryBriefs2),
			taxonomyCategoryBriefs1.length, taxonomyCategoryBriefs2.length);

		for (TaxonomyCategoryBrief taxonomyCategoryBrief1 :
				taxonomyCategoryBriefs1) {

			boolean contains = false;

			for (TaxonomyCategoryBrief taxonomyCategoryBrief2 :
					taxonomyCategoryBriefs2) {

				if (taxonomyCategoryBrief1.equals(taxonomyCategoryBrief2)) {
					contains = true;

					break;
				}
			}

			Assert.assertTrue(
				Arrays.toString(taxonomyCategoryBriefs2) +
					" does not contain " + taxonomyCategoryBrief1,
				contains);
		}
	}

	private void _assertMasterPage(
			String friendlyURL, String masterPageId, String masterPageName)
		throws Exception {

		SitePage sitePage = sitePageResource.getSiteSitePage(
			testGroup.getGroupId(), friendlyURL.substring(1));

		RenderedPage renderedPage = sitePage.getRenderedPage();

		Assert.assertEquals(masterPageId, renderedPage.getMasterPageId());
		Assert.assertEquals(masterPageName, renderedPage.getMasterPageName());
	}

	private void _assertProblemException(
			String expectedStatus, String expectedType,
			UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		try {
			unsafeRunnable.run();

			Assert.fail();
		}
		catch (Problem.ProblemException problemException) {
			Problem problem = problemException.getProblem();

			Assert.assertEquals(expectedStatus, problem.getStatus());
			Assert.assertEquals(expectedType, problem.getType());
		}
	}

	private String _getRandomFriendlyURL() {
		String urlTitle = StringUtil.toLowerCase(
			RandomTestUtil.randomString(
				LayoutFriendlyURLRandomizerBumper.INSTANCE));

		return StringPool.FORWARD_SLASH + urlTitle;
	}

	private SitePageResource _getSitePageResource(String password, User user) {
		return SitePageResource.builder(
		).authentication(
			user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	private VulcanCRUDItemDelegateSafeCloseable<?>
			_getVulcanCRUDItemDelegateWithSafeCloseable(Locale locale)
		throws Exception {

		return _vulcanCRUDItemDelegateBuilderRegistry.builder(
			testCompany, "com.liferay.headless.delivery.dto.v1_0.SitePage"
		).acceptLanguage(
			new AcceptLanguage() {

				@Override
				public List<Locale> getLocales() {
					return Arrays.asList(locale);
				}

				@Override
				public String getPreferredLanguageId() {
					return LocaleUtil.toLanguageId(locale);
				}

				@Override
				public Locale getPreferredLocale() {
					return locale;
				}

			}
		).groupLocalService(
			_groupLocalService
		).httpServletRequest(
			new MockHttpServletRequest() {

				@Override
				public StringBuffer getRequestURL() {
					return new StringBuffer(
						StringBundler.concat(
							"http://localhost:",
							PortalUtil.getPortalServerPort(false), "/o/v1.0/",
							RandomTestUtil.randomString(), "/",
							RandomTestUtil.randomString()));
				}

			}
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
			new UriInfo() {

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
							_applicationPath));
				}

				@Override
				public UriBuilder getBaseUriBuilder() {
					return UriBuilder.fromUri(getBaseUri());
				}

				@Override
				public List<Object> getMatchedResources() {
					return Collections.emptyList();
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
				public String getPath() {
					return _resourcePath;
				}

				@Override
				public String getPath(boolean decode) {
					return getPath();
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
				public List<PathSegment> getPathSegments() {
					return Collections.emptyList();
				}

				@Override
				public List<PathSegment> getPathSegments(boolean decode) {
					return getPathSegments();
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
				public URI getRequestUri() {
					return URI.create(
						StringBundler.concat(
							"http://localhost:",
							PortalUtil.getPortalServerPort(false), "/o/",
							_applicationPath, _resourcePath));
				}

				@Override
				public UriBuilder getRequestUriBuilder() {
					return UriBuilder.fromUri(getRequestUri());
				}

				@Override
				public URI relativize(URI uri) {
					return getBaseUri().relativize(uri);
				}

				@Override
				public URI resolve(URI requestURI) {
					return getBaseUri().resolve(requestURI);
				}

				private final String _applicationPath =
					RandomTestUtil.randomString() + "/";
				private final String _resourcePath =
					RandomTestUtil.randomString();

			}
		).user(
			UserTestUtil.getAdminUser(testCompany.getCompanyId())
		).buildWithSafeCloseable();
	}

	private void _testGetSiteSitePageRenderedPage() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(testGroup);

		Layout draftLayout = layout.fetchDraftLayout();

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			"{}", layout.fetchDraftLayout(),
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid()));

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		String friendlyURL = layout.getFriendlyURL();

		String pageHTML = sitePageResource.getSiteSitePageRenderedPage(
			testGroup.getGroupId(), friendlyURL.substring(1));

		Assert.assertTrue(pageHTML, pageHTML.contains("<html"));
		Assert.assertTrue(pageHTML, pageHTML.contains("<head>"));
		Assert.assertTrue(pageHTML, pageHTML.contains("<title>"));
		Assert.assertTrue(pageHTML, pageHTML.contains("</title>"));
		Assert.assertTrue(
			pageHTML, pageHTML.contains("<script type=\"importmap\">"));
		Assert.assertTrue(pageHTML, pageHTML.contains("</head>"));
		Assert.assertTrue(pageHTML, pageHTML.contains("<body"));
		Assert.assertTrue(pageHTML, pageHTML.contains("</body>"));
		Assert.assertTrue(pageHTML, pageHTML.contains("</html>"));
		Assert.assertFalse(pageHTML, pageHTML.contains("http://null:0"));
	}

	private void _testGetSiteSitePageRenderedPageInRequestedLocale()
		throws Exception {

		String esName = RandomTestUtil.randomString();
		String usName = RandomTestUtil.randomString();

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			testGroup,
			HashMapBuilder.put(
				LocaleUtil.SPAIN, esName
			).put(
				LocaleUtil.US, usName
			).build());

		String friendlyURL = layout.getFriendlyURL();

		_testGetSiteSitePageRenderedPageInRequestedLocale(
			esName, friendlyURL.substring(1), LocaleUtil.SPAIN);
		_testGetSiteSitePageRenderedPageInRequestedLocale(
			usName, friendlyURL.substring(1), LocaleUtil.US);
	}

	private void _testGetSiteSitePageRenderedPageInRequestedLocale(
			String expectedTitle, String friendlyURL, Locale locale)
		throws Exception {

		SitePageResource sitePageResource = SitePageResource.builder(
		).authentication(
			"test@liferay.com", PropsValues.DEFAULT_ADMIN_PASSWORD
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			locale
		).build();

		String pageHTML = sitePageResource.getSiteSitePageRenderedPage(
			testGroup.getGroupId(), friendlyURL);

		Assert.assertTrue(
			pageHTML,
			pageHTML.contains(
				" lang=\"" + LocaleUtil.toW3cLanguageId(locale) + "\""));
		Assert.assertTrue(pageHTML, pageHTML.contains(expectedTitle));
	}

	private void _testGetSiteSitePageRenderedPagePortalURL() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(testGroup);

		LayoutSet layoutSet = layout.getLayoutSet();

		_virtualHostLocalService.updateVirtualHosts(
			layout.getCompanyId(), layoutSet.getLayoutSetId(),
			TreeMapBuilder.put(
				"127.0.0.1", StringPool.BLANK
			).build());

		String friendlyURL = StringUtil.removeFirst(
			layout.getFriendlyURL(), StringPool.SLASH);

		_testGetSiteSitePageRenderedPagePortalURL(friendlyURL, "127.0.0.1");
		_testGetSiteSitePageRenderedPagePortalURL(
			friendlyURL, testCompany.getVirtualHostname());

		_virtualHostLocalService.updateVirtualHosts(
			layout.getCompanyId(), layoutSet.getLayoutSetId(), new TreeMap<>());

		Group group = GroupTestUtil.addGroup();

		layoutSet = group.getPublicLayoutSet();

		_virtualHostLocalService.updateVirtualHosts(
			group.getCompanyId(), layoutSet.getLayoutSetId(),
			TreeMapBuilder.put(
				"127.0.0.1", StringPool.BLANK
			).build());

		_testGetSiteSitePageRenderedPagePortalURL(friendlyURL, "127.0.0.1");

		GroupTestUtil.deleteGroup(group);
	}

	private void _testGetSiteSitePageRenderedPagePortalURL(
			String friendlyURL, String virtualHostname)
		throws Exception {

		int port = PortalUtil.getPortalServerPort(false);

		SitePageResource sitePageResource = SitePageResource.builder(
		).authentication(
			"test@liferay.com", PropsValues.DEFAULT_ADMIN_PASSWORD
		).endpoint(
			virtualHostname, port, "http"
		).build();

		String pageHTML = sitePageResource.getSiteSitePageRenderedPage(
			testGroup.getGroupId(), friendlyURL);

		Assert.assertTrue(
			pageHTML,
			pageHTML.contains(
				StringBundler.concat(
					"getPortalURL: () => 'http://", virtualHostname, ":", port,
					"'")));
	}

	private void _testGetSiteSitePageTaxonomyCategoryBriefsWithoutViewPermission()
		throws Exception {

		AssetCategory assetCategory = TaxonomyCategoryTestUtil.addAssetCategory(
			testGroup.getGroupId());
		AssetCategory ownerAssetCategory =
			TaxonomyCategoryTestUtil.addOwnerAssetCategory(
				testGroup.getGroupId());

		Layout layout = LayoutTestUtil.addTypePortletLayout(testGroup);

		_layoutLocalService.updateAsset(
			TestPropsValues.getUserId(), layout,
			new long[] {
				assetCategory.getCategoryId(),
				ownerAssetCategory.getCategoryId()
			},
			new String[0]);

		String friendlyURL = layout.getFriendlyURL();

		SitePage sitePage = sitePageResource.getSiteSitePage(
			testGroup.getGroupId(), friendlyURL.substring(1));

		TaxonomyCategoryTestUtil.assertTaxonomyCategoryBriefs(
			new AssetCategory[] {assetCategory, ownerAssetCategory},
			sitePage.getTaxonomyCategoryBriefs());

		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(testCompany, password);

		SitePageResource userWithoutPermissionsSitePageResource =
			SitePageResource.builder(
			).authentication(
				user.getEmailAddress(), password
			).endpoint(
				testCompany.getVirtualHostname(),
				PortalUtil.getPortalServerPort(false), "http"
			).locale(
				LocaleUtil.getDefault()
			).build();

		sitePage = userWithoutPermissionsSitePageResource.getSiteSitePage(
			testGroup.getGroupId(), friendlyURL.substring(1));

		TaxonomyCategoryTestUtil.assertTaxonomyCategoryBriefs(
			new AssetCategory[] {assetCategory},
			sitePage.getTaxonomyCategoryBriefs());
	}

	private void _testGetSiteSitePageWithContentPage() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(testGroup);

		String friendlyURL = layout.getFriendlyURL();

		SitePage sitePage = sitePageResource.getSiteSitePage(
			testGroup.getGroupId(), friendlyURL.substring(1));

		Assert.assertEquals(
			layout.getName(LocaleUtil.getDefault()), sitePage.getTitle());
	}

	private void _testGetSiteSitePageWithDesignLibraryMasterPage()
		throws Exception {

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(),
			DepotConstants.TYPE_DESIGN_LIBRARY,
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));

		DepotEntryGroupRel depotEntryGroupRel =
			_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
				depotEntry.getDepotEntryId(), testGroup.getGroupId());

		Group group = depotEntry.getGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(testGroup);
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addMasterLayoutPageTemplateEntry(depotEntry.getGroupId());

		LayoutTestUtil.updateMasterLayoutPageTemplateEntryERC(
			layout, layoutPageTemplateEntry.getExternalReferenceCode(),
			group.getExternalReferenceCode());

		_assertMasterPage(
			layout.getFriendlyURL(),
			layoutPageTemplateEntry.getLayoutPageTemplateEntryKey(),
			layoutPageTemplateEntry.getName());

		_depotEntryGroupRelLocalService.deleteDepotEntryGroupRel(
			depotEntryGroupRel);

		_assertMasterPage(layout.getFriendlyURL(), null, null);
	}

	private void _testGetSiteSitePageWithInvalidFriendlyURL() throws Exception {
		_assertProblemException(
			"400", null,
			() -> sitePageResource.getSiteSitePage(
				testGroup.getGroupId(), URLEncoder.encode("aaa/bbb")));
	}

	private void _testGetSiteSitePageWithLocalization() throws Exception {
		User user = testCompany.getGuestUser();

		String originalLanguageId = user.getLanguageId();

		PortletPreferences portletPreferences = PrefsPropsUtil.getPreferences(
			testCompany.getCompanyId());

		String originalLanguageIds = portletPreferences.getValue(
			PropsKeys.LOCALES,
			StringUtil.merge(
				LocaleUtil.toLanguageIds(
					LanguageUtil.getCompanyAvailableLocales(
						testCompany.getCompanyId())),
				StringPool.COMMA));

		Locale originalDefaultLocale = LocaleUtil.getDefault();
		Locale originalSiteDefaultLocale =
			LocaleThreadLocal.getSiteDefaultLocale();

		try {
			_companyLocalService.updateDisplay(
				testCompany.getCompanyId(),
				LocaleUtil.toLanguageId(LocaleUtil.SPAIN),
				user.getTimeZoneId());
			_companyLocalService.updatePreferences(
				testCompany.getCompanyId(),
				UnicodePropertiesBuilder.put(
					PropsKeys.LOCALES,
					StringUtil.merge(
						LocaleUtil.toLanguageIds(
							new Locale[] {
								LocaleUtil.SPAIN, LocaleUtil.UK, LocaleUtil.US
							}),
						StringPool.COMMA)
				).build());

			LocaleUtil.setDefault(
				LocaleUtil.SPAIN.getLanguage(), LocaleUtil.SPAIN.getCountry(),
				LocaleUtil.SPAIN.getVariant());

			testGroup = GroupTestUtil.updateDisplaySettings(
				testGroup.getGroupId(),
				ListUtil.fromArray(
					LocaleUtil.SPAIN, LocaleUtil.UK, LocaleUtil.US),
				LocaleUtil.US);

			LocaleThreadLocal.setSiteDefaultLocale(LocaleUtil.US);

			Layout layout = LayoutTestUtil.addTypeContentLayout(testGroup);

			String esFriendlyURL = _getRandomFriendlyURL();
			String usFriendlyURL = _getRandomFriendlyURL();

			LayoutTestUtil.updateFriendlyURL(
				layout,
				HashMapBuilder.put(
					LocaleUtil.SPAIN, esFriendlyURL
				).put(
					LocaleUtil.US, usFriendlyURL
				).build());

			_testGetSiteSitePageWithLocalization(
				esFriendlyURL, layout.getPlid(), LocaleUtil.SPAIN);
			_testGetSiteSitePageWithLocalization(
				usFriendlyURL, layout.getPlid(), LocaleUtil.UK);
			_testGetSiteSitePageWithLocalization(
				usFriendlyURL, layout.getPlid(), LocaleUtil.US);
		}
		finally {
			_companyLocalService.updateDisplay(
				testCompany.getCompanyId(), originalLanguageId,
				user.getTimeZoneId());
			_companyLocalService.updatePreferences(
				testCompany.getCompanyId(),
				UnicodePropertiesBuilder.put(
					PropsKeys.LOCALES, originalLanguageIds
				).build());
			LocaleUtil.setDefault(
				originalDefaultLocale.getLanguage(),
				originalDefaultLocale.getCountry(),
				originalDefaultLocale.getVariant());
			LocaleThreadLocal.setSiteDefaultLocale(originalSiteDefaultLocale);
		}
	}

	private void _testGetSiteSitePageWithLocalization(
			String friendlyUrlPath, Long id, Locale locale)
		throws Exception {

		SitePageResource sitePageResource = SitePageResource.builder(
		).authentication(
			"test@liferay.com", PropsValues.DEFAULT_ADMIN_PASSWORD
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).header(
			"X-Liferay-Accept-All-Languages", "true"
		).locale(
			locale
		).build();

		SitePage sitePage = sitePageResource.getSiteSitePage(
			testGroup.getGroupId(), friendlyUrlPath);

		Assert.assertEquals(friendlyUrlPath, sitePage.getFriendlyUrlPath());
		Assert.assertEquals(id, sitePage.getId());
	}

	private void _testGetSiteSitePageWithMasterPage() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(testGroup);
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addMasterLayoutPageTemplateEntry(testGroup.getGroupId());

		_layoutLocalService.updateMasterLayoutPageTemplateEntryERC(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			layoutPageTemplateEntry.getExternalReferenceCode());

		_assertMasterPage(
			layout.getFriendlyURL(),
			layoutPageTemplateEntry.getLayoutPageTemplateEntryKey(),
			layoutPageTemplateEntry.getName());
	}

	private void _testGetSiteSitePageWithPagePermissions() throws Exception {
		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(testCompany, password);

		SitePageResource userSitePageResource = _getSitePageResource(
			password, user);

		Layout layout = LayoutTestUtil.addTypePortletLayout(testGroup);

		String friendlyURL = layout.getFriendlyURL();

		SitePage sitePage = userSitePageResource.getSiteSitePage(
			testGroup.getGroupId(), friendlyURL.substring(1));

		Assert.assertNull(sitePage.getPagePermissions());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			layout.getCompanyId(), Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(layout.getPlid()), role.getRoleId(),
			new String[] {ActionKeys.PERMISSIONS});

		_roleLocalService.addUserRole(user.getUserId(), role.getRoleId());

		sitePage = userSitePageResource.getSiteSitePage(
			testGroup.getGroupId(), friendlyURL.substring(1));

		Assert.assertFalse(ArrayUtil.isEmpty(sitePage.getPagePermissions()));
	}

	private void _testGetSiteSitePageWithoutPermissions() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(testGroup);

		Role guestRole = _roleLocalService.getRole(
			layout.getCompanyId(), RoleConstants.GUEST);
		Role siteMemberRole = _roleLocalService.getRole(
			layout.getCompanyId(), RoleConstants.SITE_MEMBER);

		long[] roleIds = {guestRole.getRoleId(), siteMemberRole.getRoleId()};

		for (long roleId : roleIds) {
			_resourcePermissionLocalService.removeResourcePermission(
				layout.getCompanyId(), Layout.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(layout.getPlid()), roleId, ActionKeys.VIEW);
		}

		User user = UserTestUtil.addUser(
			testGroup.getCompanyId(), TestPropsValues.getUserId(),
			RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + RandomTestUtil.nextLong() +
				"@liferay.com",
			RandomTestUtil.randomString(), LocaleUtil.getDefault(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			new long[] {TestPropsValues.getGroupId()},
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));

		PermissionChecker permissionChecker = _permissionCheckerFactory.create(
			user);

		Assert.assertFalse(
			_layoutPermission.contains(
				permissionChecker, layout, ActionKeys.VIEW));

		SitePageResource.Builder builder = SitePageResource.builder();

		SitePageResource noPermissionsSitePageResource = builder.authentication(
			user.getEmailAddress(), user.getPasswordUnencrypted()
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).header(
			"X-Liferay-Accept-All-Languages", "true"
		).locale(
			LocaleUtil.getDefault()
		).build();

		String friendlyURL = layout.getFriendlyURL();

		_assertProblemException(
			"NOT_FOUND", null,
			() -> noPermissionsSitePageResource.getSiteSitePage(
				testGroup.getGroupId(), friendlyURL.substring(1)));
	}

	private void _testGetSiteSitePagesPagePageSet() throws Exception {
		LayoutTestUtil.addTypeContentLayout(testGroup);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				testGroup.getGroupId(), TestPropsValues.getUserId());

		Layout layout = _layoutLocalService.addLayout(
			null, serviceContext.getUserId(), testGroup.getGroupId(), false,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
			RandomTestUtil.randomString(), StringPool.BLANK, StringPool.BLANK,
			LayoutConstants.TYPE_NODE, false, StringPool.BLANK, serviceContext);

		_layoutLocalService.addLayout(
			null, serviceContext.getUserId(), testGroup.getGroupId(), false,
			layout.getLayoutId(), RandomTestUtil.randomString(),
			StringPool.BLANK, StringPool.BLANK, LayoutConstants.TYPE_PORTLET,
			false, StringPool.BLANK, serviceContext);

		Page<SitePage> sitePagePage = sitePageResource.getSiteSitePagesPage(
			testGroup.getGroupId(), null, null, null, null, null);

		List<String> pageTypes = TransformUtil.transform(
			sitePagePage.getItems(), SitePage::getPageType);

		Assert.assertTrue(pageTypes.contains("Page Set"));
	}

	private void _testGetSiteSitePagesPageWithPagePermissions()
		throws Exception {

		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(testCompany, password);

		SitePageResource userSitePageResource = _getSitePageResource(
			password, user);

		Layout layout = LayoutTestUtil.addTypePortletLayout(testGroup);

		Page<SitePage> sitePagesPage =
			userSitePageResource.getSiteSitePagesPage(
				testGroup.getGroupId(), layout.getName(LocaleUtil.getDefault()),
				null, null, null, null);

		SitePage sitePage = sitePagesPage.fetchFirstItem();

		Assert.assertNull(sitePage.getPagePermissions());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			layout.getCompanyId(), Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(layout.getPlid()), role.getRoleId(),
			new String[] {ActionKeys.PERMISSIONS});

		_roleLocalService.addUserRole(user.getUserId(), role.getRoleId());

		sitePagesPage = userSitePageResource.getSiteSitePagesPage(
			testGroup.getGroupId(), layout.getName(LocaleUtil.getDefault()),
			null, null, null, null);

		sitePage = sitePagesPage.fetchFirstItem();

		Assert.assertFalse(ArrayUtil.isEmpty(sitePage.getPagePermissions()));
	}

	private void _testPostSiteSitePageFailureDuplicateFriendlyURL()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		testPostSiteSitePage_addSitePage(randomSitePage);

		_assertProblemException(
			"BAD_REQUEST", "LayoutFriendlyURLsException",
			() -> testPostSiteSitePage_addSitePage(randomSitePage));
	}

	private void _testPostSiteSitePageFailureFriendlyURLContainsDoubleSlash()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		randomSitePage.setFriendlyUrlPath(
			RandomTestUtil.randomString() + StringPool.DOUBLE_SLASH +
				RandomTestUtil.randomString());

		_assertProblemException(
			"BAD_REQUEST", "LayoutFriendlyURLsException",
			() -> testPostSiteSitePage_addSitePage(randomSitePage));
	}

	private void _testPostSiteSitePageFailureFriendlyURLContainsInvalidCharacters()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		randomSitePage.setFriendlyUrlPath("-%.+\\*_");

		_assertProblemException(
			"BAD_REQUEST", "LayoutFriendlyURLsException",
			() -> testPostSiteSitePage_addSitePage(randomSitePage));
	}

	private void _testPostSiteSitePageFailureFriendlyURLEndsWithSlash()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		randomSitePage.setFriendlyUrlPath(
			RandomTestUtil.randomString() + StringPool.FORWARD_SLASH);

		_assertProblemException(
			"BAD_REQUEST", "LayoutFriendlyURLsException",
			() -> testPostSiteSitePage_addSitePage(randomSitePage));
	}

	private void _testPostSiteSitePageFailureFriendlyURLTooLong()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		randomSitePage.setFriendlyUrlPath(
			RandomTestUtil.randomString(
				LayoutConstants.FRIENDLY_URL_MAX_LENGTH + 1));

		_assertProblemException(
			"BAD_REQUEST", "LayoutFriendlyURLsException",
			() -> testPostSiteSitePage_addSitePage(randomSitePage));
	}

	private void _testPostSiteSitePageFailureFriendlyURLTooShort()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		randomSitePage.setFriendlyUrlPath("a");

		_assertProblemException(
			"BAD_REQUEST", "LayoutFriendlyURLsException",
			() -> testPostSiteSitePage_addSitePage(randomSitePage));
	}

	private void _testPostSiteSitePageFailureInvalidTitle() throws Exception {
		SitePage randomSitePage = randomSitePage();

		int maxLength = ModelHintsUtil.getMaxLength(
			Layout.class.getName(), "friendlyURL");

		randomSitePage.setTitle(RandomTestUtil.randomString(maxLength + 1));

		_assertProblemException(
			"BAD_REQUEST", "LayoutNameException",
			() -> testPostSiteSitePage_addSitePage(randomSitePage));
	}

	private void _testPostSiteSitePageFailurePageDefinitionSettingsClientExtensions()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		ClientExtensionEntry globalCSSClientExtensionEntry =
			_addClientExtension(ClientExtensionEntryConstants.TYPE_GLOBAL_CSS);

		randomSitePage.setPageDefinition(
			new PageDefinition() {
				{
					settings = new Settings() {
						{
							globalJSClientExtensions = new ClientExtension[] {
								new ClientExtension() {
									{
										externalReferenceCode =
											globalCSSClientExtensionEntry.
												getExternalReferenceCode();
									}
								}
							};
						}
					};
				}
			});

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		Layout layout = _layoutLocalService.fetchLayout(postSitePage.getId());

		Assert.assertNotNull(layout);

		Assert.assertNull(
			_clientExtensionEntryRelLocalService.fetchClientExtensionEntryRel(
				_portal.getClassNameId(Layout.class.getName()),
				layout.getPlid(),
				ClientExtensionEntryConstants.TYPE_GLOBAL_CSS));
		Assert.assertNull(
			_clientExtensionEntryRelLocalService.fetchClientExtensionEntryRel(
				_portal.getClassNameId(Layout.class.getName()),
				layout.getPlid(),
				ClientExtensionEntryConstants.TYPE_GLOBAL_JS));
	}

	private void _testPostSiteSitePageFailurePagePermissionsActionKeyNonexisting()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		PagePermission[] inputPagePermissions = {
			new PagePermission() {
				{
					actionKeys = new String[] {RandomTestUtil.randomString()};
					roleKey = RoleConstants.OWNER;
				}
			}
		};

		randomSitePage.setPagePermissions(inputPagePermissions);

		_assertProblemException(
			"NOT_FOUND", null,
			() -> testPostSiteSitePage_addSitePage(randomSitePage));
	}

	private void _testPostSiteSitePageSuccessCustomFields() throws Exception {
		SitePage randomSitePage = randomSitePage();

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionThreadLocal.setPermissionChecker(
				_permissionCheckerFactory.create(TestPropsValues.getUser()));

			ExpandoTable expandoTable =
				_expandoTableLocalService.addDefaultTable(
					_portal.getDefaultCompanyId(), Layout.class.getName());

			String randomExpandoAttributeName = RandomTestUtil.randomString();

			_expandoColumnLocalService.addColumn(
				expandoTable.getTableId(), randomExpandoAttributeName,
				ExpandoColumnConstants.STRING, StringPool.BLANK);

			try {
				String randomCustomValue = RandomTestUtil.randomString();

				randomSitePage.setCustomFields(
					new CustomField[] {
						new CustomField() {
							{
								customValue = new CustomValue() {
									{
										data = randomCustomValue;
									}
								};
								name = randomExpandoAttributeName;
							}
						}
					});

				SitePage postSitePage = testPostSiteSitePage_addSitePage(
					randomSitePage);

				Layout layout = _layoutLocalService.fetchLayout(
					postSitePage.getId());

				Assert.assertNotNull(layout);

				ExpandoBridge expandoBridge = layout.getExpandoBridge();

				Assert.assertNotNull(expandoBridge);

				Map<String, Serializable> attributes =
					expandoBridge.getAttributes();

				Assert.assertEquals(
					attributes.get(randomExpandoAttributeName),
					randomCustomValue);
			}
			finally {
				ExpandoTableLocalServiceUtil.deleteTable(expandoTable);
			}
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
		}
	}

	private void _testPostSiteSitePageSuccessInvalidParentSitePage()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		randomSitePage.setParentSitePage(
			new ParentSitePage() {
				{
					friendlyUrlPath = RandomTestUtil.randomString();
				}
			});

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				_CLASS_NAME_EXCEPTION_MAPPER, LoggerTestUtil.WARN)) {

			SitePage postSitePage = testPostSiteSitePage_addSitePage(
				randomSitePage);

			Layout layout = _layoutLocalService.fetchLayout(
				postSitePage.getId());

			Assert.assertNotNull(layout);

			Assert.assertEquals(0, layout.getParentPlid());

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Unable to get parent layout", logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	private void _testPostSiteSitePageSuccessKeywords() throws Exception {
		SitePage randomSitePage = randomSitePage();

		String[] keywords = {
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		};

		randomSitePage.setKeywords(keywords);

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		Layout layout = _layoutLocalService.fetchLayout(postSitePage.getId());

		Assert.assertNotNull(layout);

		String[] tags = ListUtil.toArray(
			_assetTagLocalService.getTags(
				Layout.class.getName(), layout.getPlid()),
			AssetTag.NAME_ACCESSOR);

		Assert.assertEquals(Arrays.toString(tags), 2, tags.length);

		for (String keyword : keywords) {
			Assert.assertTrue(ArrayUtil.contains(tags, keyword));
		}
	}

	private void _testPostSiteSitePageSuccessPageDefinition() throws Exception {
		SitePage randomSitePage = randomSitePage();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId());

		FragmentCollection fragmentCollection =
			_fragmentCollectionLocalService.addFragmentCollection(
				null, testGroup.getCreatorUserId(), testGroup.getGroupId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				serviceContext);

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), testGroup.getGroupId(),
				fragmentCollection.getFragmentCollectionId(), null,
				RandomTestUtil.randomString(), StringPool.BLANK,
				"<lfr-editable id=\"fragmentEditableId\" type=\"text\">" +
					"Default Fragment Text</lfr-editable>",
				StringPool.BLANK, false, null, null, 0, false, false,
				FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED, serviceContext);

		PageElement originalFragmentPageElement = new PageElement() {
			{
				definition = JSONUtil.put(
					"fragment",
					JSONUtil.put(
						"key", fragmentEntry.getFragmentEntryKey()
					).put(
						"siteKey", testGroup.getGroupKey()
					)
				).put(
					"fragmentConfig", JSONFactoryUtil.createJSONObject()
				).put(
					"fragmentFields",
					JSONUtil.put(
						JSONUtil.put(
							"id", "fragmentEditableId"
						).put(
							"value",
							JSONUtil.put(
								"fragmentLink",
								JSONFactoryUtil.createJSONObject()
							).put(
								"text",
								JSONUtil.put(
									"value_i18n",
									JSONUtil.put(
										"en_US", "English Text"
									).put(
										"es_ES", "Spanish Text"
									))
							)
						))
				).put(
					"indexed", true
				);
				type = Type.FRAGMENT;
			}
		};

		randomSitePage.setPageDefinition(
			new PageDefinition() {
				{
					pageElement = new PageElement() {
						{
							type = Type.ROOT;

							setPageElements(
								() -> new PageElement[] {
									originalFragmentPageElement
								});
						}
					};
				}
			});

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		PageDefinition pageDefinition = postSitePage.getPageDefinition();

		Assert.assertNotNull(pageDefinition);

		PageElement rootPageElement = pageDefinition.getPageElement();

		Assert.assertNotNull(rootPageElement);

		Assert.assertEquals(PageElement.Type.ROOT, rootPageElement.getType());

		PageElement[] pageElements = rootPageElement.getPageElements();

		Assert.assertNotNull(pageElements);

		PageElement actualFragmentPageElement = pageElements[0];

		Assert.assertEquals(pageElements.toString(), 1, pageElements.length);

		JSONObject originalDefinitionJSONObject =
			(JSONObject)originalFragmentPageElement.getDefinition();

		Assert.assertEquals(
			_objectMapper.readTree(originalDefinitionJSONObject.toString()),
			_objectMapper.readTree(
				(String)actualFragmentPageElement.getDefinition()));
	}

	private void _testPostSiteSitePageSuccessPageDefinitionSettingsClientExtensionEntries()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		ClientExtensionEntry globalCSSClientExtensionEntry =
			_addClientExtension(ClientExtensionEntryConstants.TYPE_GLOBAL_CSS);

		ClientExtensionEntry globalJSClientExtensionEntry = _addClientExtension(
			ClientExtensionEntryConstants.TYPE_GLOBAL_JS);

		randomSitePage.setPageDefinition(
			new PageDefinition() {
				{
					settings = new Settings() {
						{
							globalCSSClientExtensions = new ClientExtension[] {
								new ClientExtension() {
									{
										externalReferenceCode =
											globalCSSClientExtensionEntry.
												getExternalReferenceCode();
									}
								}
							};
							globalJSClientExtensions = new ClientExtension[] {
								new ClientExtension() {
									{
										externalReferenceCode =
											globalJSClientExtensionEntry.
												getExternalReferenceCode();
									}
								}
							};
						}
					};
				}
			});

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		Layout layout = _layoutLocalService.fetchLayout(postSitePage.getId());

		Assert.assertNotNull(layout);

		ClientExtensionEntryRel globalCSSClientExtensionEntryRel =
			_clientExtensionEntryRelLocalService.fetchClientExtensionEntryRel(
				_portal.getClassNameId(Layout.class.getName()),
				layout.getPlid(),
				ClientExtensionEntryConstants.TYPE_GLOBAL_CSS);

		Assert.assertNotNull(globalCSSClientExtensionEntryRel);

		Assert.assertEquals(
			globalCSSClientExtensionEntry.getExternalReferenceCode(),
			globalCSSClientExtensionEntryRel.getCETExternalReferenceCode());

		ClientExtensionEntryRel globalJSClientExtensionEntryRel =
			_clientExtensionEntryRelLocalService.fetchClientExtensionEntryRel(
				_portal.getClassNameId(Layout.class.getName()),
				layout.getPlid(), ClientExtensionEntryConstants.TYPE_GLOBAL_JS);

		Assert.assertNotNull(globalJSClientExtensionEntryRel);

		Assert.assertEquals(
			globalJSClientExtensionEntry.getExternalReferenceCode(),
			globalJSClientExtensionEntryRel.getCETExternalReferenceCode());
	}

	private void _testPostSiteSitePageSuccessPageDefinitionSettingsFaviconFromClientExtensionEntry()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		ClientExtensionEntry clientExtensionEntry = _addClientExtension(
			ClientExtensionEntryConstants.TYPE_THEME_FAVICON);

		randomSitePage.setPageDefinition(
			new PageDefinition() {
				{
					settings = new Settings() {
						{
							favIcon = JSONUtil.put(
								"externalReferenceCode",
								clientExtensionEntry.
									getExternalReferenceCode());
						}
					};
				}
			});

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		Layout layout = _layoutLocalService.fetchLayout(postSitePage.getId());

		Assert.assertNotNull(layout);

		ClientExtensionEntryRel clientExtensionEntryRel =
			_clientExtensionEntryRelLocalService.fetchClientExtensionEntryRel(
				_portal.getClassNameId(Layout.class.getName()),
				layout.getPlid(),
				ClientExtensionEntryConstants.TYPE_THEME_FAVICON);

		Assert.assertNotNull(clientExtensionEntryRel);

		Assert.assertEquals(
			clientExtensionEntry.getExternalReferenceCode(),
			clientExtensionEntryRel.getCETExternalReferenceCode());
	}

	private void _testPostSiteSitePageSuccessPageDefinitionSettingsFaviconFromDocument()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		DLFolder dlFolder = DLTestUtil.addDLFolder(testGroup.getGroupId());

		DLFileEntry dlFileEntry = DLTestUtil.addDLFileEntry(
			dlFolder.getFolderId());

		randomSitePage.setPageDefinition(
			new PageDefinition() {
				{
					settings = new Settings() {
						{
							favIcon = JSONUtil.put(
								"contentType", "Document"
							).put(
								"id", dlFileEntry.getFileEntryId()
							);
						}
					};
				}
			});

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		Layout layout = _layoutLocalService.fetchLayout(postSitePage.getId());

		Assert.assertNotNull(layout);

		Assert.assertEquals(
			dlFileEntry.getExternalReferenceCode(),
			layout.getFaviconFileEntryERC());
		Assert.assertTrue(
			Validator.isNull(layout.getFaviconFileEntryScopeERC()));
	}

	private void _testPostSiteSitePageSuccessPagePermissions()
		throws Exception {

		PagePermission[] expectedPagePermissions = {
			new PagePermission() {
				{
					actionKeys = new String[] {
						ActionKeys.DELETE_DISCUSSION,
						ActionKeys.UPDATE_LAYOUT_LIMITED
					};
					roleKey = RoleConstants.OWNER;
				}
			},
			new PagePermission() {
				{
					actionKeys = new String[] {ActionKeys.VIEW};
					roleKey = RoleConstants.SITE_MEMBER;
				}
			}
		};

		_testPostSiteSitePageSuccessPagePermissions(
			expectedPagePermissions, expectedPagePermissions);
	}

	private void _testPostSiteSitePageSuccessPagePermissions(
			PagePermission[] expectedPagePermissions,
			PagePermission[] inputPagePermissions)
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		randomSitePage.setPagePermissions(inputPagePermissions);

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		Layout layout = _layoutLocalService.fetchLayout(postSitePage.getId());

		Assert.assertNotNull(layout);

		List<ResourcePermission> resourcePermissions =
			_resourcePermissionLocalService.getResourcePermissions(
				layout.getCompanyId(), Layout.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(layout.getPlid()));

		Assert.assertEquals(
			resourcePermissions.toString(), expectedPagePermissions.length,
			resourcePermissions.size());

		List<ResourceAction> resourceActions =
			_resourceActionLocalService.getResourceActions(
				Layout.class.getName());

		for (PagePermission pagePermission : expectedPagePermissions) {
			Role role = _roleLocalService.getRole(
				testGroup.getCompanyId(), pagePermission.getRoleKey());

			ResourcePermission resourcePermission =
				_resourcePermissionLocalService.fetchResourcePermission(
					testGroup.getCompanyId(), Layout.class.getName(),
					ResourceConstants.SCOPE_INDIVIDUAL,
					String.valueOf(layout.getPlid()), role.getRoleId());

			Set<String> actionIdsSet = new HashSet<>();

			long actionIds = resourcePermission.getActionIds();

			for (ResourceAction resourceAction : resourceActions) {
				long bitwiseValue = resourceAction.getBitwiseValue();

				if ((actionIds & bitwiseValue) != bitwiseValue) {
					continue;
				}

				actionIdsSet.add(resourceAction.getActionId());
			}

			String[] actionKeys = pagePermission.getActionKeys();

			for (String actionKey : actionKeys) {
				Assert.assertTrue(actionIdsSet.contains(actionKey));
			}

			Assert.assertEquals(
				actionIdsSet.toString(), actionKeys.length,
				actionIdsSet.size());
		}
	}

	private void _testPostSiteSitePageSuccessPagePermissionsActionKeysEmpty()
		throws Exception {

		PagePermission[] expectedPagePermissions = {
			new PagePermission() {
				{
					actionKeys = new String[] {
						ActionKeys.DELETE_DISCUSSION,
						ActionKeys.UPDATE_LAYOUT_LIMITED
					};
					roleKey = RoleConstants.OWNER;
				}
			}
		};
		PagePermission[] inputPagePermissions = {
			new PagePermission() {
				{
					actionKeys = new String[] {
						ActionKeys.DELETE_DISCUSSION,
						ActionKeys.UPDATE_LAYOUT_LIMITED
					};
					roleKey = RoleConstants.OWNER;
				}
			},
			new PagePermission() {
				{
					actionKeys = new String[0];
					roleKey = RoleConstants.SITE_MEMBER;
				}
			}
		};

		_testPostSiteSitePageSuccessPagePermissions(
			expectedPagePermissions, inputPagePermissions);
	}

	private void _testPostSiteSitePageSuccessPagePermissionsEmpty()
		throws Exception {

		PagePermission[] expectedPagePermissions = {_PAGE_PERMISSIONS};
		PagePermission[] inputPagePermissions = {};

		_testPostSiteSitePageSuccessPagePermissions(
			expectedPagePermissions, inputPagePermissions);
	}

	private void _testPostSiteSitePageSuccessPagePermissionsNull()
		throws Exception {

		PagePermission[] expectedPagePermissions = {
			_PAGE_PERMISSIONS,
			new PagePermission() {
				{
					actionKeys = new String[] {
						ActionKeys.CUSTOMIZE, ActionKeys.VIEW,
						ActionKeys.ADD_DISCUSSION
					};
					roleKey = RoleConstants.SITE_MEMBER;
				}
			},
			new PagePermission() {
				{
					actionKeys = new String[] {ActionKeys.VIEW};
					roleKey = RoleConstants.GUEST;
				}
			}
		};

		_testPostSiteSitePageSuccessPagePermissions(
			expectedPagePermissions, null);
	}

	private void _testPostSiteSitePageSuccessPagePermissionsRoleNonexisting()
		throws Exception {

		PagePermission[] expectedPagePermissions = {
			new PagePermission() {
				{
					actionKeys = new String[] {ActionKeys.UPDATE};
					roleKey = RoleConstants.OWNER;
				}
			}
		};
		PagePermission[] inputPagePermissions = {
			new PagePermission() {
				{
					actionKeys = new String[] {ActionKeys.UPDATE};
					roleKey = RoleConstants.OWNER;
				}
			},
			new PagePermission() {
				{
					actionKeys = new String[] {ActionKeys.VIEW};
					roleKey = RandomTestUtil.randomString();
				}
			}
		};

		_testPostSiteSitePageSuccessPagePermissions(
			expectedPagePermissions, inputPagePermissions);
	}

	private void _testPostSiteSitePageSuccessPagePermissionsRoleOwnerMissing()
		throws Exception {

		PagePermission[] expectedPagePermissions = {
			_PAGE_PERMISSIONS,
			new PagePermission() {
				{
					actionKeys = new String[] {ActionKeys.VIEW};
					roleKey = RoleConstants.GUEST;
				}
			}
		};
		PagePermission[] inputPagePermissions = {
			new PagePermission() {
				{
					actionKeys = new String[] {ActionKeys.VIEW};
					roleKey = RoleConstants.GUEST;
				}
			}
		};

		_testPostSiteSitePageSuccessPagePermissions(
			expectedPagePermissions, inputPagePermissions);
	}

	private void _testPostSiteSitePageSuccessPageSettingsOpenGraphSettings()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		String randomDescription = RandomTestUtil.randomString();
		String randomImageAlt = RandomTestUtil.randomString();
		String randomTitle = RandomTestUtil.randomString();

		OpenGraphSettings randomOpenGraphSettings = new OpenGraphSettings() {
			{
				description = randomDescription;
				description_i18n = HashMapBuilder.put(
					"en-US", randomDescription
				).put(
					"es-ES", RandomTestUtil.randomString()
				).build();
				imageAlt = randomImageAlt;
				imageAlt_i18n = HashMapBuilder.put(
					"en-US", randomImageAlt
				).put(
					"es-ES", RandomTestUtil.randomString()
				).build();
				title = randomTitle;
				title_i18n = HashMapBuilder.put(
					"en-US", randomTitle
				).put(
					"es-ES", RandomTestUtil.randomString()
				).build();

				setImage(
					() -> {
						DLFolder dlFolder = DLTestUtil.addDLFolder(
							testGroup.getGroupId());

						DLFileEntry dlFileEntry = DLTestUtil.addDLFileEntry(
							dlFolder.getFolderId());

						return new ContentDocument() {
							{
								externalReferenceCode =
									dlFileEntry.getExternalReferenceCode();
								id = dlFileEntry.getPrimaryKey();
							}
						};
					});
			}
		};

		randomSitePage.setPageSettings(
			new PageSettings() {
				{
					openGraphSettings = randomOpenGraphSettings;
				}
			});

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		PageSettings postPageSettings = postSitePage.getPageSettings();

		OpenGraphSettings postOpenGraphSettings =
			postPageSettings.getOpenGraphSettings();

		Assert.assertEquals(
			randomOpenGraphSettings.getDescription(),
			postOpenGraphSettings.getDescription());
		Assert.assertEquals(
			randomOpenGraphSettings.getDescription_i18n(),
			postOpenGraphSettings.getDescription_i18n());

		ContentDocument randomContentDocument =
			randomOpenGraphSettings.getImage();
		ContentDocument contentDocument = postOpenGraphSettings.getImage();

		Assert.assertEquals(
			randomContentDocument.getId(), contentDocument.getId());

		Assert.assertEquals(
			randomOpenGraphSettings.getImageAlt(),
			postOpenGraphSettings.getImageAlt());
		Assert.assertEquals(
			randomOpenGraphSettings.getImageAlt_i18n(),
			postOpenGraphSettings.getImageAlt_i18n());
		Assert.assertEquals(
			randomOpenGraphSettings.getTitle(),
			postOpenGraphSettings.getTitle());
		Assert.assertEquals(
			randomOpenGraphSettings.getTitle_i18n(),
			postOpenGraphSettings.getTitle_i18n());
	}

	private void _testPostSiteSitePageSuccessPageSettingsSeoSettings()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		String randomCustomCanonicalURL = RandomTestUtil.randomString();
		String randomDescription = RandomTestUtil.randomString();
		String randomHtmlTitle = RandomTestUtil.randomString();
		String randomRobots = RandomTestUtil.randomString();
		String randomSeoKeywords = RandomTestUtil.randomString();

		PageSettings pageSettings = new PageSettings() {
			{
				seoSettings = new SEOSettings() {
					{
						customCanonicalURL = randomCustomCanonicalURL;
						customCanonicalURL_i18n = HashMapBuilder.put(
							"en-US", randomCustomCanonicalURL
						).put(
							"es-ES", RandomTestUtil.randomString()
						).build();
						description = randomDescription;
						description_i18n = HashMapBuilder.put(
							"en-US", randomDescription
						).put(
							"es-ES", RandomTestUtil.randomString()
						).build();
						htmlTitle = randomHtmlTitle;
						htmlTitle_i18n = HashMapBuilder.put(
							"en-US", randomHtmlTitle
						).put(
							"es-ES", RandomTestUtil.randomString()
						).build();
						robots = randomRobots;
						robots_i18n = HashMapBuilder.put(
							"en-US", randomRobots
						).put(
							"es-ES", RandomTestUtil.randomString()
						).build();
						seoKeywords = randomSeoKeywords;
						seoKeywords_i18n = HashMapBuilder.put(
							"en-US", randomSeoKeywords
						).put(
							"es-ES", RandomTestUtil.randomString()
						).build();
						siteMapSettings = new SiteMapSettings() {
							{
								changeFrequency = ChangeFrequency.ALWAYS;
								include = RandomTestUtil.randomBoolean();
								includeChildSitePages =
									RandomTestUtil.randomBoolean();
								pagePriority = RandomTestUtil.randomDouble();
							}
						};
					}
				};
			}
		};

		randomSitePage.setPageSettings(pageSettings);

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		PageSettings postPageSettings = postSitePage.getPageSettings();

		Assert.assertEquals(
			pageSettings.getSeoSettings(), postPageSettings.getSeoSettings());
	}

	private void _testPostSiteSitePageSuccessPageSettingsSiteNavigationMenuSettings()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		String randomQueryString = RandomTestUtil.randomString();
		String randomTarget = RandomTestUtil.randomString();

		PageSettings pageSettings = new PageSettings() {
			{
				sitePageNavigationMenuSettings =
					new SitePageNavigationMenuSettings() {
						{
							queryString = randomQueryString;
							target = randomTarget;
						}
					};
			}
		};

		randomSitePage.setPageSettings(pageSettings);

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		Layout layout = _layoutLocalService.fetchLayout(postSitePage.getId());

		Assert.assertNotNull(layout);

		UnicodeProperties typeSettingsUnicodeProperties =
			layout.getTypeSettingsProperties();

		Assert.assertEquals(
			typeSettingsUnicodeProperties.get(
				LayoutTypePortletConstants.QUERY_STRING),
			randomQueryString);
		Assert.assertEquals(
			typeSettingsUnicodeProperties.get(
				LayoutTypePortletConstants.TARGET),
			randomTarget);

		Assert.assertNull(typeSettingsUnicodeProperties.get("targetType"));
	}

	private void _testPostSiteSitePageSuccessParentSitePage() throws Exception {
		SitePage parentPostSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage());

		SitePage randomSitePage = randomSitePage();

		randomSitePage.setParentSitePage(
			new ParentSitePage() {
				{
					friendlyUrlPath = parentPostSitePage.getFriendlyUrlPath();
				}
			});

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		ParentSitePage parentSitePage = postSitePage.getParentSitePage();

		Assert.assertEquals(
			parentPostSitePage.getFriendlyUrlPath(),
			parentSitePage.getFriendlyUrlPath());

		Layout layout = _layoutLocalService.fetchLayout(postSitePage.getId());

		Assert.assertNotNull(layout);

		Layout parentLayout = _layoutLocalService.fetchLayout(
			layout.getParentPlid());

		Assert.assertEquals(
			parentPostSitePage.getFriendlyUrlPath(),
			parentLayout.getFriendlyURL());
	}

	private void _testPostSiteSitePageSuccessParentSitePageNonexisting()
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		randomSitePage.setParentSitePage(
			new ParentSitePage() {
				{
					friendlyUrlPath =
						StringPool.FORWARD_SLASH +
							RandomTestUtil.randomString();
				}
			});

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		Assert.assertNull(postSitePage.getParentSitePage());

		Layout layout = _layoutLocalService.fetchLayout(postSitePage.getId());

		Assert.assertNotNull(layout);

		Assert.assertEquals(
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
			layout.getParentLayoutId());
	}

	private void _testPostSiteSitePageSuccessTaxonomyCategoryBriefNonexisting()
		throws Exception {

		TaxonomyCategoryBrief[] inputTaxonomyCategoryBriefs = {
			new TaxonomyCategoryBrief() {
				{
					taxonomyCategoryReference =
						new TaxonomyCategoryReference() {
							{
								externalReferenceCode =
									RandomTestUtil.randomString();
							}
						};
				}
			}
		};

		_testPostSiteSitePageSuccessTaxonomyCategoryBriefs(
			new TaxonomyCategoryBrief[0], inputTaxonomyCategoryBriefs);
	}

	private void _testPostSiteSitePageSuccessTaxonomyCategoryBriefNonsitePage()
		throws Exception {

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.addVocabulary(
				irrelevantGroup.getCreatorUserId(),
				irrelevantGroup.getGroupId(), RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext(
					irrelevantGroup.getGroupId()));

		AssetCategory assetCategory = _assetCategoryLocalService.addCategory(
			RandomTestUtil.randomString(), irrelevantGroup.getCreatorUserId(),
			irrelevantGroup.getGroupId(), 0,
			RandomTestUtil.randomLocaleStringMap(), null,
			assetVocabulary.getVocabularyId(), false, null,
			ServiceContextTestUtil.getServiceContext(
				irrelevantGroup.getGroupId()));

		TaxonomyCategoryBrief[] expectedTaxonomyCategoryBriefs = {
			new TaxonomyCategoryBrief() {
				{
					taxonomyCategoryId = assetCategory.getCategoryId();
					taxonomyCategoryName = assetCategory.getName();
					taxonomyCategoryName_i18n = HashMapBuilder.put(
						"en-US", assetCategory.getName()
					).build();
					taxonomyCategoryReference =
						new TaxonomyCategoryReference() {
							{
								externalReferenceCode =
									assetCategory.getExternalReferenceCode();
								siteKey = irrelevantGroup.getGroupKey();
							}
						};
				}
			}
		};

		TaxonomyCategoryBrief[] inputTaxonomyCategoryBriefs = {
			new TaxonomyCategoryBrief() {
				{
					taxonomyCategoryReference =
						new TaxonomyCategoryReference() {
							{
								externalReferenceCode =
									assetCategory.getExternalReferenceCode();
								siteKey = irrelevantGroup.getGroupKey();
							}
						};
				}
			}
		};

		_testPostSiteSitePageSuccessTaxonomyCategoryBriefs(
			expectedTaxonomyCategoryBriefs, inputTaxonomyCategoryBriefs);
	}

	private void _testPostSiteSitePageSuccessTaxonomyCategoryBriefSitePageSiteSiteKeyNonnull()
		throws Exception {

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.addVocabulary(
				testGroup.getCreatorUserId(), testGroup.getGroupId(),
				RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext(
					testGroup.getGroupId()));

		AssetCategory assetCategory = _assetCategoryLocalService.addCategory(
			RandomTestUtil.randomString(), testGroup.getCreatorUserId(),
			testGroup.getGroupId(), 0, RandomTestUtil.randomLocaleStringMap(),
			null, assetVocabulary.getVocabularyId(), false, null,
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));

		TaxonomyCategoryBrief[] expectedTaxonomyCategoryBriefs = {
			new TaxonomyCategoryBrief() {
				{
					taxonomyCategoryId = assetCategory.getCategoryId();
					taxonomyCategoryName = assetCategory.getName();
					taxonomyCategoryName_i18n = HashMapBuilder.put(
						"en-US", assetCategory.getName()
					).build();
					taxonomyCategoryReference =
						new TaxonomyCategoryReference() {
							{
								externalReferenceCode =
									assetCategory.getExternalReferenceCode();
							}
						};
				}
			}
		};

		TaxonomyCategoryBrief[] inputTaxonomyCategoryBriefs = {
			new TaxonomyCategoryBrief() {
				{
					taxonomyCategoryReference =
						new TaxonomyCategoryReference() {
							{
								externalReferenceCode =
									assetCategory.getExternalReferenceCode();
								siteKey = testGroup.getGroupKey();
							}
						};
				}
			}
		};

		_testPostSiteSitePageSuccessTaxonomyCategoryBriefs(
			expectedTaxonomyCategoryBriefs, inputTaxonomyCategoryBriefs);
	}

	private void _testPostSiteSitePageSuccessTaxonomyCategoryBriefSitePageSiteSiteKeyNull()
		throws Exception {

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.addVocabulary(
				testGroup.getCreatorUserId(), testGroup.getGroupId(),
				RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext(
					testGroup.getGroupId()));

		AssetCategory assetCategory = _assetCategoryLocalService.addCategory(
			RandomTestUtil.randomString(), testGroup.getCreatorUserId(),
			testGroup.getGroupId(), 0, RandomTestUtil.randomLocaleStringMap(),
			null, assetVocabulary.getVocabularyId(), false, null,
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));

		TaxonomyCategoryBrief[] expectedTaxonomyCategoryBriefs = {
			new TaxonomyCategoryBrief() {
				{
					taxonomyCategoryId = assetCategory.getCategoryId();
					taxonomyCategoryName = assetCategory.getName();
					taxonomyCategoryName_i18n = HashMapBuilder.put(
						"en-US", assetCategory.getName()
					).build();
					taxonomyCategoryReference =
						new TaxonomyCategoryReference() {
							{
								externalReferenceCode =
									assetCategory.getExternalReferenceCode();
							}
						};
				}
			}
		};

		TaxonomyCategoryBrief[] inputTaxonomyCategoryBriefs = {
			new TaxonomyCategoryBrief() {
				{
					taxonomyCategoryReference =
						new TaxonomyCategoryReference() {
							{
								externalReferenceCode =
									assetCategory.getExternalReferenceCode();
							}
						};
				}
			}
		};

		_testPostSiteSitePageSuccessTaxonomyCategoryBriefs(
			expectedTaxonomyCategoryBriefs, inputTaxonomyCategoryBriefs);
	}

	private void _testPostSiteSitePageSuccessTaxonomyCategoryBriefs(
			TaxonomyCategoryBrief[] expectedTaxonomyCategoryBriefs,
			TaxonomyCategoryBrief[] inputTaxonomyCategoryBriefs)
		throws Exception {

		SitePage randomSitePage = randomSitePage();

		randomSitePage.setTaxonomyCategoryBriefs(inputTaxonomyCategoryBriefs);

		SitePage postSitePage = testPostSiteSitePage_addSitePage(
			randomSitePage);

		Layout layout = _layoutLocalService.fetchLayout(postSitePage.getId());

		Assert.assertNotNull(layout);

		AssetEntry assetEntry = _assetEntryLocalService.fetchEntry(
			Layout.class.getName(), layout.getPlid());

		long[] assetCategoryIds =
			_assetEntryAssetCategoryRelLocalService.getAssetCategoryPrimaryKeys(
				assetEntry.getEntryId());

		Assert.assertEquals(
			Arrays.toString(assetCategoryIds),
			expectedTaxonomyCategoryBriefs.length, assetCategoryIds.length);

		for (long assetCategoryId : assetCategoryIds) {
			AssetCategory assetCategory =
				_assetCategoryLocalService.fetchAssetCategory(assetCategoryId);

			TaxonomyCategoryBrief[] filteredTaxonomyCategoryBriefs =
				ArrayUtil.filter(
					expectedTaxonomyCategoryBriefs,
					taxonomyCategoryBrief -> {
						TaxonomyCategoryReference taxonomyCategoryReference =
							taxonomyCategoryBrief.
								getTaxonomyCategoryReference();

						Group group = _groupLocalService.fetchGroup(
							assetCategory.getGroupId());

						if (Objects.equals(
								taxonomyCategoryReference.
									getExternalReferenceCode(),
								assetCategory.getExternalReferenceCode()) &&
							(((taxonomyCategoryReference.getSiteKey() ==
								null) &&
							  (layout.getGroupId() ==
								  assetCategory.getGroupId())) ||
							 ((taxonomyCategoryReference.getSiteKey() !=
								 null) &&
							  Objects.equals(
								  taxonomyCategoryReference.getSiteKey(),
								  group.getGroupKey())))) {

							return true;
						}

						return false;
					});

			Assert.assertEquals(
				Arrays.toString(filteredTaxonomyCategoryBriefs), 1,
				filteredTaxonomyCategoryBriefs.length);
		}

		_assertEqualsIgnoringOrder(
			expectedTaxonomyCategoryBriefs,
			postSitePage.getTaxonomyCategoryBriefs());
	}

	private static final String _CLASS_NAME_EXCEPTION_MAPPER =
		"com.liferay.headless.delivery.internal.resource.v1_0." +
			"SitePageResourceImpl";

	private static final PagePermission _PAGE_PERMISSIONS =
		new PagePermission() {
			{
				actionKeys = new String[] {
					ActionKeys.ADD_DISCUSSION, ActionKeys.ADD_LAYOUT,
					ActionKeys.CONFIGURE_PORTLETS, ActionKeys.CUSTOMIZE,
					ActionKeys.DELETE, ActionKeys.DELETE_DISCUSSION,
					ActionKeys.LAYOUT_RULE_BUILDER, ActionKeys.PREVIEW_DRAFT,
					ActionKeys.UPDATE, ActionKeys.UPDATE_DISCUSSION,
					ActionKeys.UPDATE_LAYOUT_ADVANCED_OPTIONS,
					ActionKeys.UPDATE_LAYOUT_BASIC,
					ActionKeys.UPDATE_LAYOUT_CONTENT,
					ActionKeys.UPDATE_LAYOUT_LIMITED, ActionKeys.PERMISSIONS,
					ActionKeys.VIEW
				};
				roleKey = RoleConstants.OWNER;
			}
		};

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetEntryAssetCategoryRelLocalService
		_assetEntryAssetCategoryRelLocalService;

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private AssetTagLocalService _assetTagLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Inject
	private ClientExtensionEntryLocalService _clientExtensionEntryLocalService;

	@Inject
	private ClientExtensionEntryRelLocalService
		_clientExtensionEntryRelLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private ExpandoColumnLocalService _expandoColumnLocalService;

	@Inject
	private ExpandoTableLocalService _expandoTableLocalService;

	@Inject
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutPermission _layoutPermission;

	private final ObjectMapper _objectMapper = new ObjectMapper() {
		{
			configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true);
		}
	};
	private String _originalName;

	@Inject
	private PermissionCheckerFactory _permissionCheckerFactory;

	@Inject
	private Portal _portal;

	@Inject
	private ResourceActionLocalService _resourceActionLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private ScopeChecker _scopeChecker;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject
	private VirtualHostLocalService _virtualHostLocalService;

	@Inject
	private VulcanCRUDItemDelegateBuilderRegistry
		_vulcanCRUDItemDelegateBuilderRegistry;

}