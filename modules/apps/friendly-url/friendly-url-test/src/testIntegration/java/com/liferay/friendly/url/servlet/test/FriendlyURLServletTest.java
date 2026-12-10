/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.friendly.url.servlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationParameterMapFactoryUtil;
import com.liferay.exportimport.kernel.service.StagingLocalServiceUtil;
import com.liferay.exportimport.kernel.staging.StagingUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.utility.page.kernel.constants.LayoutUtilityPageEntryConstants;
import com.liferay.layout.utility.page.model.LayoutUtilityPageEntry;
import com.liferay.layout.utility.page.service.LayoutUtilityPageEntryLocalService;
import com.liferay.petra.io.BigEndianCodec;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.GroupConfigurationTemporarySwapper;
import com.liferay.portal.kernel.encryptor.Encryptor;
import com.liferay.portal.kernel.exception.NoSuchGroupException;
import com.liferay.portal.kernel.exception.NoSuchLayoutException;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.model.VirtualLayoutConstants;
import com.liferay.portal.kernel.model.impl.VirtualLayout;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.ChecksumUtil;
import com.liferay.portal.kernel.security.auth.GuestOrUserUtil;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserGroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserGroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.servlet.I18nServlet;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LanguageIds;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.redirect.constants.RedirectEntryConstants;
import com.liferay.redirect.model.RedirectEntry;
import com.liferay.redirect.service.RedirectEntryLocalService;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.Servlet;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletConfig;
import org.springframework.mock.web.MockServletContext;

/**
 * @author László Csontos
 */
@LanguageIds(
	availableLanguageIds = {"en_GB", "en_US", "hu_HU", "pt_BR"},
	defaultLanguageId = "en_US"
)
@RunWith(Arquillian.class)
public class FriendlyURLServletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		PropsValues.LOCALE_USE_DEFAULT_IF_NOT_AVAILABLE = true;

		LanguageUtil.init();

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext());

		_group = GroupTestUtil.addGroup();

		_layout = LayoutTestUtil.addTypePortletLayout(_group);

		List<Locale> availableLocales = Arrays.asList(
			LocaleUtil.US, LocaleUtil.UK, LocaleUtil.HUNGARY,
			LocaleUtil.BRAZIL);

		_group = GroupTestUtil.updateDisplaySettings(
			_group.getGroupId(), availableLocales, LocaleUtil.US);

		Class<?> clazz = _servlet.getClass();

		ClassLoader classLoader = clazz.getClassLoader();

		clazz = classLoader.loadClass(
			"com.liferay.friendly.url.internal.servlet.FriendlyURLServlet");

		_getRedirectMethod = clazz.getDeclaredMethod(
			"getRedirect", HttpServletRequest.class, HttpServletResponse.class,
			String.class);

		clazz = classLoader.loadClass(
			"com.liferay.friendly.url.internal.servlet.FriendlyURLServlet" +
				"$Redirect");

		_redirectConstructor1 = clazz.getConstructor(String.class);

		_redirectConstructor2 = clazz.getConstructor(
			String.class, Boolean.TYPE, Boolean.TYPE);
	}

	@After
	public void tearDown() throws Exception {
		ServiceContextThreadLocal.popServiceContext();

		PropsValues.LOCALE_USE_DEFAULT_IF_NOT_AVAILABLE = GetterUtil.getBoolean(
			PropsUtil.get(PropsKeys.LOCALE_USE_DEFAULT_IF_NOT_AVAILABLE));
	}

	@Test
	public void testCanAccessOldFriendlyURLAfterPublishLayouts()
		throws Exception {

		StagingLocalServiceUtil.enableLocalStaging(
			TestPropsValues.getUserId(), _group, false, false,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Group stagingGroup = _group.getStagingGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			stagingGroup.getGroupId(), false,
			HashMapBuilder.put(
				_portal.getSiteDefaultLocale(stagingGroup), "test"
			).build(),
			HashMapBuilder.put(
				_portal.getSiteDefaultLocale(stagingGroup), "/test"
			).build());

		String oldPath = getPath(_group, layout);

		Map<String, String[]> parameters =
			ExportImportConfigurationParameterMapFactoryUtil.
				buildFullPublishParameterMap();

		StagingUtil.publishLayouts(
			TestPropsValues.getUserId(), stagingGroup.getGroupId(),
			_group.getGroupId(), false, parameters);

		layout = LayoutTestUtil.updateFriendlyURL(
			layout,
			HashMapBuilder.put(
				_portal.getSiteDefaultLocale(stagingGroup), "/new-test"
			).build());

		StagingUtil.publishLayouts(
			TestPropsValues.getUserId(), stagingGroup.getGroupId(),
			_group.getGroupId(), false, parameters);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setPathInfo(oldPath);
		mockHttpServletRequest.setRequestURI(
			PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING + oldPath);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_servlet.service(mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING +
				getPath(_group, layout),
			mockHttpServletResponse.getRedirectedUrl());
	}

	@Test
	public void testCanAccessOldLocalizedFriendlyURLAfterPublishLayouts()
		throws Exception {

		StagingLocalServiceUtil.enableLocalStaging(
			TestPropsValues.getUserId(), _group, false, false,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Group stagingGroup = _group.getStagingGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			stagingGroup.getGroupId(), false,
			HashMapBuilder.put(
				_portal.getSiteDefaultLocale(stagingGroup), "test"
			).build(),
			HashMapBuilder.put(
				_portal.getSiteDefaultLocale(stagingGroup), "/test"
			).put(
				LocaleUtil.BRAZIL, "/teste"
			).build());

		String oldPath = _getLocalizedPath(_group, layout, LocaleUtil.BRAZIL);

		Map<String, String[]> parameters =
			ExportImportConfigurationParameterMapFactoryUtil.
				buildFullPublishParameterMap();

		StagingUtil.publishLayouts(
			TestPropsValues.getUserId(), stagingGroup.getGroupId(),
			_group.getGroupId(), false, parameters);

		layout = LayoutTestUtil.updateFriendlyURL(
			layout,
			HashMapBuilder.put(
				_portal.getSiteDefaultLocale(stagingGroup), "/new-test"
			).put(
				LocaleUtil.BRAZIL, "/novo-teste"
			).build());

		StagingUtil.publishLayouts(
			TestPropsValues.getUserId(), stagingGroup.getGroupId(),
			_group.getGroupId(), false, parameters);

		String i18nLanguageId = "pt_BR";

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.I18N_LANGUAGE_ID, i18nLanguageId);
		mockHttpServletRequest.setPathInfo(oldPath);
		mockHttpServletRequest.setRequestURI(
			PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING + oldPath);
		mockHttpServletRequest.setServletPath(i18nLanguageId);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_servlet.service(mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			"/pt" + PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING +
				_getLocalizedPath(_group, layout, LocaleUtil.BRAZIL),
			mockHttpServletResponse.getRedirectedUrl());
	}

	@Test
	public void testGetRedirectForAlternativeSite() throws Throwable {
		Layout layout = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), false,
			HashMapBuilder.put(
				LocaleUtil.US, "home"
			).build(),
			HashMapBuilder.put(
				LocaleUtil.HUNGARY, "/home-hu"
			).put(
				LocaleUtil.UK, "/home-gb"
			).put(
				LocaleUtil.US, "/home"
			).build());

		_testGetRedirectForAlternativeSite(
			_redirectConstructor2.newInstance("/home", true, false),
			"/home-gb");
		_testGetRedirectForAlternativeSite(
			_redirectConstructor2.newInstance("/home", true, true),
			"/en/home-gb");
		_testGetRedirectForAlternativeSite(
			_redirectConstructor2.newInstance("/home", true, true),
			"/en-US/home-gb");
		_testGetRedirectForAlternativeSite(
			_redirectConstructor2.newInstance("/hu/home-hu", true, true),
			"/hu/home-gb");
		_testGetRedirectForAlternativeSite(
			_redirectConstructor2.newInstance("/en-GB/home-gb", true, true),
			"/en-GB/home");

		String publicGroupFriendlyURL =
			PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING +
				_group.getFriendlyURL();

		_testGetRedirectForAlternativeSite(
			_redirectConstructor2.newInstance(
				publicGroupFriendlyURL + "/home", true, false),
			publicGroupFriendlyURL + "/home-gb");
		_testGetRedirectForAlternativeSite(
			_redirectConstructor2.newInstance(
				publicGroupFriendlyURL + "/home", true, true),
			StringBundler.concat("/en", publicGroupFriendlyURL, "/home-gb"));
		_testGetRedirectForAlternativeSite(
			_redirectConstructor2.newInstance(
				publicGroupFriendlyURL + "/home", true, true),
			StringBundler.concat("/en-US", publicGroupFriendlyURL, "/home-gb"));
		_testGetRedirectForAlternativeSite(
			_redirectConstructor2.newInstance(
				StringBundler.concat("/hu", publicGroupFriendlyURL, "/home-hu"),
				true, true),
			StringBundler.concat("/hu", publicGroupFriendlyURL, "/home-gb"));
		_testGetRedirectForAlternativeSite(
			_redirectConstructor2.newInstance(
				StringBundler.concat(
					"/en-GB", publicGroupFriendlyURL, "/home-gb"),
				true, true),
			StringBundler.concat("/en-GB", publicGroupFriendlyURL, "/home"));

		_testGetRedirectForAlternativeSite(
			_redirectConstructor2.newInstance(getURL(layout), false, false),
			"/fr/home");
		_testGetRedirectForAlternativeSite(
			_redirectConstructor2.newInstance("/home", true, true),
			"/fr/home-gb");

		PropsValues.LOCALE_USE_DEFAULT_IF_NOT_AVAILABLE = false;

		_testGetRedirectForAlternativeSite(null, "/fr/home");
		_testGetRedirectForAlternativeSite(null, "/fr/home-gb");
	}

	@Test
	public void testGetRedirectForUserGroup() throws Throwable {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setPathInfo(StringPool.SLASH);

		User user = UserTestUtil.addUser(_group.getGroupId());

		UserGroup userGroup = UserGroupTestUtil.addUserGroup(
			_group.getGroupId());

		_userGroupLocalService.addUserUserGroup(
			user.getUserId(), userGroup.getUserGroupId());

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			userGroup.getGroupId());

		testGetRedirect(
			mockHttpServletRequest, getPath(user.getGroup(), layout),
			_redirectConstructor1.newInstance(
				_portal.getLayoutActualURL(
					new VirtualLayout(layout, user.getGroup()),
					Portal.PATH_MAIN)));
	}

	@Test
	public void testGetRedirectOnHiddenLayout() throws Throwable {
		Group group = GroupTestUtil.addGroup();

		Layout layout1 = LayoutTestUtil.addTypePortletLayout(group);

		layout1.setHidden(true);

		layout1 = _layoutLocalService.updateLayout(layout1);

		Role guestRole = RoleLocalServiceUtil.getRole(
			group.getCompanyId(), RoleConstants.GUEST);

		ResourcePermission resourcePermission =
			_resourcePermissionLocalService.fetchResourcePermission(
				group.getCompanyId(), Layout.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(layout1.getPrimaryKey()), guestRole.getRoleId());

		resourcePermission.setActionIds(0);
		resourcePermission.setViewActionId(false);

		_resourcePermissionLocalService.updateResourcePermission(
			resourcePermission);

		_user = UserTestUtil.addUser(group.getGroupId());

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(_user));

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setPathInfo(StringPool.SLASH);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		try (GroupConfigurationTemporarySwapper
				groupConfigurationTemporarySwapper =
					new GroupConfigurationTemporarySwapper(
						group.getGroupId(), _PID,
						HashMapDictionaryBuilder.<String, Object>put(
							"promptEnabled", false
						).build())) {

			testGetRedirect(
				mockHttpServletRequest, mockHttpServletResponse,
				group.getFriendlyURL(),
				_redirectConstructor1.newInstance(getURL(layout1)));
			Assert.assertEquals(404, mockHttpServletResponse.getStatus());
		}
	}

	@Test
	@TestInfo("LPD-110209")
	public void testGetRedirectOnLinkLayoutWithoutViewPermission()
		throws Throwable {

		_testGetRedirectOnLinkLayoutWithoutViewPermission(
			LayoutTestUtil.addTypeLinkToLayoutLayout(
				_group.getGroupId(), _layout.getLayoutId()));
		_testGetRedirectOnLinkLayoutWithoutViewPermission(
			LayoutTestUtil.addTypeLinkToURLLayout(
				_group.getGroupId(),
				"https://" + RandomTestUtil.randomString() + ".com"));
	}

	@Test
	public void testGetRedirectOnLinkToURLLayoutWithDoAsUserId()
		throws Throwable {

		Layout linkToURLLayout = LayoutTestUtil.addTypeLinkToURLLayout(
			_group.getGroupId(), _layout.getFriendlyURL());

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		String path = getPath(_group, linkToURLLayout);

		String encryptedDoAsUserId = _getEncryptedDoAsUserId(
			mockHttpServletRequest);

		Object expectedRedirect = _redirectConstructor1.newInstance(
			HttpComponentsUtil.setParameter(
				_layout.getFriendlyURL(), "doAsUserId", encryptedDoAsUserId));

		testGetRedirect(mockHttpServletRequest, path, expectedRedirect);

		mockHttpServletRequest.setParameter("doAsUserId", encryptedDoAsUserId);

		testGetRedirect(mockHttpServletRequest, path, expectedRedirect);
	}

	@Test
	public void testGetRedirectOnUtilityPageGuestViewable() throws Throwable {
		_testGetRedirectOnUtilityPage(true);
	}

	@Test
	public void testGetRedirectOnUtilityPageNonguestViewable()
		throws Throwable {

		_testGetRedirectOnUtilityPage(false);
	}

	@Test
	public void testGetRedirectWithExistentSite() throws Throwable {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setPathInfo(StringPool.SLASH);

		testGetRedirect(
			mockHttpServletRequest, getPath(_group, _layout),
			_redirectConstructor1.newInstance(getURL(_layout)));
	}

	@Test(expected = NoSuchGroupException.class)
	public void testGetRedirectWithGroupId() throws Throwable {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setPathInfo(StringPool.SLASH);

		String path = "/" + _group.getGroupId() + _layout.getFriendlyURL();

		testGetRedirect(
			mockHttpServletRequest, path,
			_redirectConstructor1.newInstance(getURL(_layout)));
	}

	@Test
	public void testGetRedirectWithGroupInRequestAttributes() throws Throwable {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.FRIENDLY_URL_GROUP, _group);
		mockHttpServletRequest.setAttribute(
			WebKeys.GROUP_FRIENDLY_URL, _group.getFriendlyURL());
		mockHttpServletRequest.setPathInfo(StringPool.SLASH);

		testGetRedirect(
			mockHttpServletRequest,
			StringPool.SLASH + RandomTestUtil.randomString() +
				_layout.getFriendlyURL(),
			_redirectConstructor1.newInstance(getURL(_layout)));
	}

	@Test
	public void testGetRedirectWithI18nPath() throws Throwable {
		testGetI18nRedirect("/fr");
		testGetI18nRedirect("/hu");
		testGetI18nRedirect("/en");
		testGetI18nRedirect("/en_GB");
		testGetI18nRedirect("/en_US");
	}

	@Test
	public void testGetRedirectWithInvalidLocaleAndQueryString()
		throws Throwable {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.I18N_LANGUAGE_ID, "ja_JP");
		mockHttpServletRequest.setQueryString("p_p_id=123");

		String path = getPath(_group, _layout);

		mockHttpServletRequest.setRequestURI(
			PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING + path);

		testGetRedirect(
			mockHttpServletRequest, path,
			_redirectConstructor1.newInstance(getURL(_layout)));
	}

	@Test
	public void testGetRedirectWithLocaleDisabledInCompany() throws Throwable {
		Group group = GroupTestUtil.addGroup();

		LayoutTestUtil.addTypePortletLayout(
			group.getGroupId(), false,
			HashMapBuilder.put(
				LocaleUtil.US, RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.UK, "/home-gb"
			).put(
				LocaleUtil.US, "/home"
			).build());

		Set<Locale> availableLocales = LanguageUtil.getAvailableLocales();

		try {
			CompanyTestUtil.resetCompanyLocales(
				TestPropsValues.getCompanyId(),
				Arrays.asList(
					LocaleUtil.BRAZIL, LocaleUtil.HUNGARY, LocaleUtil.US),
				LocaleUtil.getDefault());

			MockHttpServletRequest mockHttpServletRequest =
				new MockHttpServletRequest(
					"GET",
					StringBundler.concat(
						PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING,
						group.getFriendlyURL(), "/home-gb"));

			mockHttpServletRequest.setPathInfo(
				group.getFriendlyURL() + "/home-gb");

			testGetRedirect(
				mockHttpServletRequest, group.getFriendlyURL() + "/home-gb",
				_redirectConstructor2.newInstance(
					StringBundler.concat(
						PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING,
						group.getFriendlyURL(), "/home"),
					true, false));
		}
		finally {
			CompanyTestUtil.resetCompanyLocales(
				TestPropsValues.getCompanyId(), availableLocales,
				LocaleUtil.getDefault());
		}
	}

	@Test
	public void testGetRedirectWithLocaleDisabledInSite() throws Throwable {
		LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), false,
			HashMapBuilder.put(
				LocaleUtil.US, RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.UK, "/home-gb"
			).put(
				LocaleUtil.US, "/home"
			).build());

		GroupTestUtil.updateDisplaySettings(
			_group.getGroupId(),
			Arrays.asList(LocaleUtil.BRAZIL, LocaleUtil.HUNGARY, LocaleUtil.US),
			LocaleUtil.US);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(
				"GET",
				StringBundler.concat(
					PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING,
					_group.getFriendlyURL(), "/home-gb"));

		mockHttpServletRequest.setPathInfo(
			_group.getFriendlyURL() + "/home-gb");

		testGetRedirect(
			mockHttpServletRequest, _group.getFriendlyURL() + "/home-gb",
			_redirectConstructor2.newInstance(
				StringBundler.concat(
					PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING,
					_group.getFriendlyURL(), "/home"),
				true, false));
	}

	@Test(expected = NoSuchGroupException.class)
	public void testGetRedirectWithNonexistentSite() throws Throwable {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setPathInfo(StringPool.SLASH);

		testGetRedirect(mockHttpServletRequest, "/nonexistent-site/home", null);
	}

	@Test
	public void testGetRedirectWithNumericUserScreenName() throws Throwable {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setPathInfo(StringPool.SLASH);

		long numericScreenName = RandomTestUtil.nextLong();

		_user = UserTestUtil.addUser(String.valueOf(numericScreenName));

		Group userGroup = _user.getGroup();

		_layout = LayoutTestUtil.addTypePortletLayout(userGroup);

		testGetRedirect(
			mockHttpServletRequest, getPath(userGroup, _layout),
			_redirectConstructor1.newInstance(getURL(_layout)));
	}

	@Test
	public void testGetRedirectWithRedirectEntryAndDoAsUserId()
		throws Throwable {

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String sourceURL = RandomTestUtil.randomString();

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), layout.getName(LocaleUtil.US), null, false,
			sourceURL, RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setPathInfo(CharPool.SLASH + sourceURL);

		String encryptedDoAsUserId = _getEncryptedDoAsUserId(
			mockHttpServletRequest);

		mockHttpServletRequest.setParameter("doAsUserId", encryptedDoAsUserId);

		Object expectedRedirect = _redirectConstructor2.newInstance(
			HttpComponentsUtil.setParameter(
				layout.getName(LocaleUtil.US), "doAsUserId",
				encryptedDoAsUserId),
			true, false);

		testGetRedirect(
			mockHttpServletRequest,
			_group.getFriendlyURL() + CharPool.SLASH + sourceURL,
			expectedRedirect);
	}

	@Test
	public void testGetRedirectWithRedirectEntryLayoutViewAction()
		throws Throwable {

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), layout.getName(LocaleUtil.US), null, false,
			_layout.getName(LocaleUtil.US), RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.addHeader(
			HttpHeaders.REFERER,
			StringBundler.concat(
				_group.getFriendlyURL(),
				PropsValues.LAYOUT_FRIENDLY_URL_PRIVATE_GROUP_SERVLET_MAPPING,
				VirtualLayoutConstants.CANONICAL_URL_SEPARATOR,
				GroupConstants.CONTROL_PANEL_FRIENDLY_URL));

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			_role, Layout.class.getName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(_group.getCompanyId()), ActionKeys.UPDATE);

		_user = UserTestUtil.addUser();

		RoleLocalServiceUtil.addUserRole(_user.getUserId(), _role);

		mockHttpServletRequest.setAttribute(WebKeys.USER, _user);

		mockHttpServletRequest.setPathInfo(_layout.getFriendlyURL());

		testGetRedirect(
			mockHttpServletRequest, getPath(_group, _layout),
			_redirectConstructor1.newInstance(getURL(_layout)));
	}

	@Test
	public void testGetRedirectWithUnavailableI18nLanguageId()
		throws Throwable {

		GroupTestUtil.updateDisplaySettings(
			_group.getGroupId(), Arrays.asList(LocaleUtil.UK), LocaleUtil.UK);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(
				"GET",
				PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING +
					_group.getFriendlyURL());

		mockHttpServletRequest.setAttribute(
			JavaConstants.JAKARTA_SERVLET_FORWARD_REQUEST_URI,
			StringBundler.concat(
				"/en-US",
				PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING,
				_group.getFriendlyURL()));
		mockHttpServletRequest.setAttribute(WebKeys.I18N_LANGUAGE_ID, "en_US");
		mockHttpServletRequest.setAttribute(WebKeys.I18N_PATH, "/en-US");
		mockHttpServletRequest.setPathInfo(_group.getFriendlyURL());

		testGetRedirect(
			mockHttpServletRequest, _group.getFriendlyURL(),
			_redirectConstructor2.newInstance(
				StringBundler.concat(
					"/en-GB",
					PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING,
					_group.getFriendlyURL()),
				true, true));
	}

	@Test
	public void testGetRedirectWithUpperCaseAccentedSourceURLRedirectEntry()
		throws Throwable {

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), layout.getName(LocaleUtil.US), null, false,
			"TÉSTREDIRECT", RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setPathInfo("/TÉSTREDIRECT");

		testGetRedirect(
			mockHttpServletRequest, _group.getFriendlyURL() + "/TÉSTREDIRECT",
			_redirectConstructor2.newInstance(
				layout.getName(LocaleUtil.US), true, false));
	}

	@Test
	public void testGetRedirectWithUpperCaseSourceURLRedirectEntry()
		throws Throwable {

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		_redirectEntryLocalService.addRedirectEntry(
			_group.getGroupId(), layout.getName(LocaleUtil.US), null, false,
			"TESTREDIRECT", RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setPathInfo("/TESTREDIRECT");

		testGetRedirect(
			mockHttpServletRequest, _group.getFriendlyURL() + "/TESTREDIRECT",
			_redirectConstructor2.newInstance(
				layout.getName(LocaleUtil.US), true, false));
	}

	@FeatureFlag("LPD-82960")
	@Test
	public void testMaintenanceModeCompanyAdminBypass() throws Exception {
		_enableMaintenanceMode(_group);

		MockHttpServletResponse mockHttpServletResponse =
			_serviceMaintenanceModeRequest(TestPropsValues.getUser());

		Assert.assertNotEquals(
			HttpServletResponse.SC_SERVICE_UNAVAILABLE,
			mockHttpServletResponse.getStatus());
	}

	@FeatureFlag("LPD-82960")
	@Test
	public void testMaintenanceModeGuestUserGets503() throws Exception {
		_enableMaintenanceMode(_group);

		MockHttpServletResponse mockHttpServletResponse =
			_serviceMaintenanceModeRequest(null);

		Assert.assertEquals(
			HttpServletResponse.SC_SERVICE_UNAVAILABLE,
			mockHttpServletResponse.getStatus());
	}

	@FeatureFlag("LPD-82960")
	@Test
	public void testMaintenanceModeGuestUserGets503WithUtilityPage()
		throws Exception {

		_enableMaintenanceMode(_group);

		_layoutUtilityPageEntryLocalService.addLayoutUtilityPageEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(), 0, 0, true,
			"Maintenance Page",
			LayoutUtilityPageEntryConstants.TYPE_SC_SERVICE_UNAVAILABLE, null,
			null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		MockHttpServletResponse mockHttpServletResponse =
			_serviceMaintenanceModeRequest(null);

		Assert.assertEquals(
			HttpServletResponse.SC_SERVICE_UNAVAILABLE,
			mockHttpServletResponse.getStatus());
	}

	@Test
	public void testMaintenanceModeInactiveSiteWithoutMaintenanceReturns404()
		throws Exception {

		_deactivateGroup(_group);

		MockHttpServletResponse mockHttpServletResponse =
			_serviceMaintenanceModeRequest(null);

		Assert.assertEquals(
			HttpServletResponse.SC_NOT_FOUND,
			mockHttpServletResponse.getStatus());
	}

	@FeatureFlag("LPD-82960")
	@Test
	public void testMaintenanceModeRegularUserGets503() throws Exception {
		_enableMaintenanceMode(_group);

		_user = UserTestUtil.addUser();

		MockHttpServletResponse mockHttpServletResponse =
			_serviceMaintenanceModeRequest(_user);

		Assert.assertEquals(
			HttpServletResponse.SC_SERVICE_UNAVAILABLE,
			mockHttpServletResponse.getStatus());
	}

	@FeatureFlag("LPD-82960")
	@Test
	public void testMaintenanceModeSiteAdminBypass() throws Exception {
		_enableMaintenanceMode(_group);

		_user = UserTestUtil.addGroupAdminUser(_group);

		MockHttpServletResponse mockHttpServletResponse =
			_serviceMaintenanceModeRequest(_user);

		Assert.assertNotEquals(
			HttpServletResponse.SC_SERVICE_UNAVAILABLE,
			mockHttpServletResponse.getStatus());
	}

	@Test
	public void testServiceForward() throws Throwable {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		long groupId = _group.getGroupId();

		Locale locale = LocaleUtil.getSiteDefault();

		Map<Locale, String> nameMap = HashMapBuilder.put(
			locale, "careers"
		).build();

		Map<Locale, String> friendlyURLMap = HashMapBuilder.put(
			locale, "/careers"
		).build();

		Layout careerLayout = LayoutTestUtil.addTypePortletLayout(
			groupId, false, nameMap, friendlyURLMap);

		nameMap.put(locale, "friendly");
		friendlyURLMap.put(locale, "/friendly");

		UnicodeProperties typeSettingsUnicodeProperties =
			_group.getTypeSettingsProperties();

		typeSettingsUnicodeProperties.put("url", careerLayout.getFriendlyURL());

		String typeSettings = typeSettingsUnicodeProperties.toString();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(groupId);

		Layout redirectLayout = _layoutLocalService.addLayout(
			null, serviceContext.getUserId(), groupId, false,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID, nameMap,
			RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(), LayoutConstants.TYPE_URL,
			typeSettings, false, friendlyURLMap, serviceContext);

		mockHttpServletRequest.setPathInfo(StringPool.SLASH);

		String requestURI =
			PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING +
				getPath(_group, redirectLayout);

		mockHttpServletRequest.setRequestURI(requestURI);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_servlet.service(mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			"/careers", mockHttpServletResponse.getHeader("Location"));
		Assert.assertEquals(302, mockHttpServletResponse.getStatus());
		Assert.assertTrue(mockHttpServletResponse.isCommitted());
	}

	@Test
	public void testServiceForwardToDefaultLayoutWith404OnMissingLayout()
		throws Throwable {

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		testGetRedirect(
			new MockHttpServletRequest(
				"GET",
				StringBundler.concat(
					PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING,
					_group.getFriendlyURL(), "/path")),
			mockHttpServletResponse, getPath(_group, _layout) + "/path",
			_redirectConstructor1.newInstance(getURL(_layout)));

		Assert.assertEquals(404, mockHttpServletResponse.getStatus());
	}

	@Test
	public void testServiceForwardToPageNotFoundWith404OnMissingPrincipalName()
		throws Exception {

		ServletContext servletContext = _createServletContext();

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(servletContext, "GET", "/missing.png");

		mockHttpServletRequest.setAttribute(
			WebKeys.USER_ID, TestPropsValues.getUserId());

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		ServletConfig originalServletConfig =
			ReflectionTestUtil.getAndSetFieldValue(
				_servlet, "config", new MockServletConfig(servletContext));

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"LAYOUT_FRIENDLY_URL_PAGE_NOT_FOUND",
					StringBundler.concat(
						PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING,
						_group.getFriendlyURL(), _layout.getFriendlyURL()))) {

			PrincipalThreadLocal.setName(null);

			_portal.sendError(
				HttpServletResponse.SC_NOT_FOUND,
				new NoSuchLayoutException(
					mockHttpServletRequest.getRequestURI()),
				mockHttpServletRequest, mockHttpServletResponse);
		}
		finally {
			ReflectionTestUtil.setFieldValue(
				_servlet, "config", originalServletConfig);
		}

		Assert.assertEquals(
			getURL(_layout), mockHttpServletResponse.getForwardedUrl());
		Assert.assertEquals(
			HttpServletResponse.SC_NOT_FOUND,
			mockHttpServletResponse.getStatus());
	}

	@Test
	public void testServiceLinkToURLRedirect() throws Throwable {
		_testServiceLinkToURLRedirect("/c/%2e%2e/", null, "/c/%2e%2e/");
		_testServiceLinkToURLRedirect("/c/../", null, "/c/../");
		_testServiceLinkToURLRedirect("/c/..;/", null, "/c/..;/");
		_testServiceLinkToURLRedirect(
			"?param=true",
			HashMapBuilder.put(
				"param", "true"
			).build(),
			_layout.getFriendlyURL());

		String targetURL = _layout.getFriendlyURL() + "?tenantId=123";

		_testServiceLinkToURLRedirect(
			targetURL + "&param=true",
			HashMapBuilder.put(
				"param", "true"
			).build(),
			targetURL);
	}

	@Test
	public void testServiceRedirect() throws Throwable {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		Layout redirectLayout = LayoutTestUtil.addTypePortletLayout(_group);

		redirectLayout.setType(LayoutConstants.TYPE_URL);

		UnicodeProperties typeSettingsUnicodeProperties =
			_group.getTypeSettingsProperties();

		typeSettingsUnicodeProperties.put("url", _layout.getFriendlyURL());

		redirectLayout.setTypeSettingsProperties(typeSettingsUnicodeProperties);

		redirectLayout = _layoutLocalService.updateLayout(redirectLayout);

		mockHttpServletRequest.setPathInfo(StringPool.SLASH);

		String requestURI =
			PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING +
				getPath(_group, redirectLayout);

		mockHttpServletRequest.setRequestURI(requestURI);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_servlet.service(mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			_layout.getFriendlyURL(),
			mockHttpServletResponse.getRedirectedUrl());

		Assert.assertEquals(302, mockHttpServletResponse.getStatus());
	}

	@Test
	public void testServiceRedirectWithForwardedRequest() throws Throwable {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String oldFriendlyURL = layout.getFriendlyURL();

		String oldPath = getPath(_group, layout);

		layout = _layoutLocalService.updateLayout(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			layout.getParentLayoutId(), layout.getNameMap(),
			layout.getTitleMap(), layout.getDescriptionMap(),
			layout.getKeywordsMap(), layout.getRobotsMap(), layout.getType(),
			layout.isHidden(),
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(),
				StringPool.SLASH + RandomTestUtil.randomString()
			).build(),
			layout.isIconImage(), null, layout.getStyleBookEntryERC(),
			layout.getStyleBookEntryScopeERC(), layout.getFaviconFileEntryERC(),
			layout.getFaviconFileEntryScopeERC(),
			layout.getMasterLayoutPageTemplateEntryERC(),
			layout.getMasterLayoutPageTemplateEntryScopeERC(),
			ServiceContextTestUtil.getServiceContext());

		mockHttpServletRequest.setAttribute(
			JavaConstants.JAKARTA_SERVLET_FORWARD_REQUEST_URI, oldFriendlyURL);
		mockHttpServletRequest.setPathInfo(oldPath);
		mockHttpServletRequest.setRequestURI(
			PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING + oldPath);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_servlet.service(mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			layout.getFriendlyURL(),
			mockHttpServletResponse.getRedirectedUrl());

		Assert.assertEquals(302, mockHttpServletResponse.getStatus());
	}

	@Test
	public void testServiceRedirectWithRedirectEntry() throws Exception {
		_testServiceRedirectWithRedirectEntry("path", true, 301);
		_testServiceRedirectWithRedirectEntry("path", false, 302);
	}

	protected String getI18nLanguageId(HttpServletRequest httpServletRequest) {
		String path = GetterUtil.getString(httpServletRequest.getPathInfo());

		if (Validator.isNull(path)) {
			return null;
		}

		String i18nLanguageId = httpServletRequest.getServletPath();

		int pos = i18nLanguageId.lastIndexOf(CharPool.SLASH);

		i18nLanguageId = i18nLanguageId.substring(pos + 1);

		if (Validator.isNull(i18nLanguageId)) {
			return null;
		}

		Locale locale = LocaleUtil.fromLanguageId(i18nLanguageId, true, false);

		if ((locale == null) || Validator.isNull(locale.getCountry())) {
			locale = LanguageUtil.getLocale(i18nLanguageId);
		}

		if (locale != null) {
			i18nLanguageId = LocaleUtil.toLanguageId(locale);
		}

		if (!PropsValues.LOCALE_USE_DEFAULT_IF_NOT_AVAILABLE &&
			!LanguageUtil.isAvailableLocale(i18nLanguageId)) {

			return null;
		}

		return i18nLanguageId;
	}

	protected String getPath(Group group, Layout layout) {
		return group.getFriendlyURL() + layout.getFriendlyURL();
	}

	protected String getURL(Layout layout) {
		return "/c/portal/layout?p_l_id=" + layout.getPlid() +
			"&p_v_l_s_g_id=0";
	}

	protected void testGetI18nRedirect(String i18nPath) throws Throwable {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setPathInfo(StringPool.SLASH);
		mockHttpServletRequest.setServletPath(i18nPath);

		String i18nLanguageId = getI18nLanguageId(mockHttpServletRequest);

		mockHttpServletRequest.setAttribute(
			WebKeys.I18N_LANGUAGE_ID, i18nLanguageId);

		String requestURI =
			PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING +
				getPath(_group, _layout);

		mockHttpServletRequest.setRequestURI(requestURI);

		Object expectedRedirect = _redirectConstructor1.newInstance(
			getURL(_layout));

		testGetRedirect(
			mockHttpServletRequest, _group.getFriendlyURL(), expectedRedirect);
		testGetRedirect(
			mockHttpServletRequest, getPath(_group, _layout), expectedRedirect);
	}

	protected void testGetRedirect(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, String path,
			Object expectedRedirect)
		throws Throwable {

		try {
			Assert.assertEquals(
				expectedRedirect,
				_getRedirectMethod.invoke(
					_servlet, httpServletRequest, httpServletResponse, path));
		}
		catch (InvocationTargetException invocationTargetException) {
			throw invocationTargetException.getCause();
		}
	}

	protected void testGetRedirect(
			HttpServletRequest httpServletRequest, String path,
			Object expectedRedirect)
		throws Throwable {

		testGetRedirect(
			httpServletRequest, new MockHttpServletResponse(), path,
			expectedRedirect);
	}

	private ServletContext _createServletContext() {
		return new MockServletContext() {

			@Override
			public RequestDispatcher getRequestDispatcher(String path) {
				return new RequestDispatcher() {

					@Override
					public void forward(
							ServletRequest servletRequest,
							ServletResponse servletResponse)
						throws IOException, ServletException {

						MockHttpServletResponse mockHttpServletResponse =
							(MockHttpServletResponse)servletResponse;

						mockHttpServletResponse.setForwardedUrl(path);

						if (!path.startsWith(Portal.PATH_MAIN)) {
							MockHttpServletRequest mockHttpServletRequest =
								(MockHttpServletRequest)servletRequest;

							mockHttpServletRequest.setRequestURI(path);

							_servlet.service(
								mockHttpServletRequest,
								mockHttpServletResponse);

							return;
						}

						try {
							GuestOrUserUtil.getUserId();
						}
						catch (PrincipalException principalException) {
							mockHttpServletResponse.setStatus(
								HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
						}
					}

					@Override
					public void include(
						ServletRequest servletRequest,
						ServletResponse servletResponse) {
					}

				};
			}

		};
	}

	private void _deactivateGroup(Group group) throws Exception {
		_groupLocalService.updateGroup(
			group.getGroupId(), group.getParentGroupId(), group.getNameMap(),
			group.getDescriptionMap(), group.getType(), group.getTypeSettings(),
			group.isManualMembership(), group.getMembershipRestriction(),
			group.getFriendlyURL(), group.isInheritContent(), false,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private void _enableMaintenanceMode(Group group) throws Exception {
		UnicodeProperties typeSettingsUnicodeProperties =
			group.getTypeSettingsProperties();

		typeSettingsUnicodeProperties.setProperty(
			GroupConstants.TYPE_SETTINGS_KEY_MAINTENANCE_MODE,
			Boolean.TRUE.toString());

		_groupLocalService.updateGroup(
			group.getGroupId(), group.getParentGroupId(), group.getNameMap(),
			group.getDescriptionMap(), group.getType(),
			typeSettingsUnicodeProperties.toString(),
			group.isManualMembership(), group.getMembershipRestriction(),
			group.getFriendlyURL(), group.isInheritContent(), false,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private String _getEncryptedDoAsUserId(
			MockHttpServletRequest mockHttpServletRequest)
		throws Exception {

		_doAsUser = UserTestUtil.addUser();
		_user = UserTestUtil.addUser();

		HttpSession httpSession = mockHttpServletRequest.getSession();

		httpSession.setAttribute(WebKeys.USER_ID, _user.getUserId());

		mockHttpServletRequest.setAttribute(
			WebKeys.USER_ID, _doAsUser.getUserId());

		Company company = _companyLocalService.getCompany(
			_doAsUser.getCompanyId());

		byte[] doAsUserIdBytes = new byte[Long.BYTES];

		BigEndianCodec.putLong(doAsUserIdBytes, 0, _doAsUser.getUserId());

		return StringUtil.bytesToHexString(
			ChecksumUtil.appendChecksum(
				_encryptor.encryptUnencoded(
					company.getKeyObj(), doAsUserIdBytes)));
	}

	private String _getLocalizedPath(
		Group group, Layout layout, Locale locale) {

		return group.getFriendlyURL() + layout.getFriendlyURL(locale);
	}

	private MockHttpServletResponse _serviceMaintenanceModeRequest(User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest(
				"GET",
				StringBundler.concat(
					PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING,
					_group.getFriendlyURL(), _layout.getFriendlyURL()));

		if (user != null) {
			mockHttpServletRequest.setAttribute(WebKeys.USER, user);
		}

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_servlet.service(mockHttpServletRequest, mockHttpServletResponse);

		return mockHttpServletResponse;
	}

	private void _testGetRedirectForAlternativeSite(
			Object expectedRedirect, String requestURI)
		throws Throwable {

		MockHttpServletRequest originalMockHttpServletRequest =
			new MockHttpServletRequest("GET", requestURI);

		int pos = requestURI.indexOf(StringPool.SLASH, 1);

		if (pos > 0) {
			originalMockHttpServletRequest.setPathInfo(
				requestURI.substring(pos));

			Map<String, String> languageIds = I18nServlet.getLanguageIdsMap();

			String servletPath = languageIds.get(
				StringUtil.toLowerCase(
					StringUtil.replace(
						requestURI.substring(0, pos), CharPool.DASH,
						CharPool.UNDERLINE)));

			if (servletPath != null) {
				originalMockHttpServletRequest.setServletPath(servletPath);
			}
		}
		else {
			originalMockHttpServletRequest.setPathInfo(StringPool.SLASH);
		}

		String layoutFriendlyURL = requestURI.substring(
			requestURI.lastIndexOf(StringPool.SLASH));

		String publicFriendlyURL = StringBundler.concat(
			PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING,
			_group.getFriendlyURL(), layoutFriendlyURL);

		HttpServletRequest virtualHostFilterProcessedHttpServletRequest =
			new HttpServletRequestWrapper(originalMockHttpServletRequest) {

				@Override
				public String getPathInfo() {
					String requestURI = getRequestURI();

					int pos = requestURI.indexOf(StringPool.SLASH, 1);

					if (pos != -1) {
						return requestURI.substring(pos);
					}

					return StringPool.SLASH;
				}

				@Override
				public String getRequestURI() {
					return super.getServletPath() + publicFriendlyURL;
				}

			};

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		if (!Validator.isBlank(
				originalMockHttpServletRequest.getServletPath())) {

			ReflectionTestUtil.invoke(
				_i18nServlet, "service",
				new Class<?>[] {
					HttpServletRequest.class, HttpServletResponse.class
				},
				virtualHostFilterProcessedHttpServletRequest,
				mockHttpServletResponse);
		}

		if (mockHttpServletResponse.getStatus() == 404) {
			Assert.assertNull(expectedRedirect);
		}
		else {
			HttpServletRequest
				virtualHostFilterAndI18nServletProcessedHttpServletRequest =
					new HttpServletRequestWrapper(
						virtualHostFilterProcessedHttpServletRequest) {

						@Override
						public String getPathInfo() {
							String requestURI = getRequestURI();

							int pos = requestURI.indexOf(StringPool.SLASH, 1);

							if (pos != -1) {
								return requestURI.substring(pos);
							}

							return StringPool.SLASH;
						}

						@Override
						public String getRequestURI() {
							return publicFriendlyURL;
						}

					};

			testGetRedirect(
				virtualHostFilterAndI18nServletProcessedHttpServletRequest,
				virtualHostFilterAndI18nServletProcessedHttpServletRequest.
					getPathInfo(),
				expectedRedirect);
		}
	}

	private void _testGetRedirectForUser(
			Object expectedRedirect, int expectedStatus, String path,
			boolean promptEnabled, User user)
		throws Throwable {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, user);
		mockHttpServletRequest.setPathInfo(path);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		try (GroupConfigurationTemporarySwapper
				groupConfigurationTemporarySwapper =
					new GroupConfigurationTemporarySwapper(
						_group.getGroupId(), _PID,
						HashMapDictionaryBuilder.<String, Object>put(
							"promptEnabled", promptEnabled
						).build())) {

			testGetRedirect(
				mockHttpServletRequest, mockHttpServletResponse, path,
				expectedRedirect);
		}

		Assert.assertEquals(
			expectedStatus, mockHttpServletResponse.getStatus());
	}

	private void _testGetRedirectOnLinkLayoutWithoutViewPermission(
			Layout layout)
		throws Throwable {

		Object expectedRedirect = _redirectConstructor1.newInstance(
			_portal.getLayoutActualURL(layout, Portal.PATH_MAIN));
		String friendlyURLPath = getPath(_group, layout);
		User guestUser = _userLocalService.getGuestUser(_group.getCompanyId());

		_testGetRedirectForUser(
			expectedRedirect, HttpServletResponse.SC_OK, friendlyURLPath, false,
			guestUser);
		_testGetRedirectForUser(
			expectedRedirect, HttpServletResponse.SC_OK, friendlyURLPath, true,
			guestUser);

		RoleTestUtil.removeResourcePermission(
			RoleConstants.GUEST, Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(layout.getPlid()), ActionKeys.VIEW);

		expectedRedirect = _redirectConstructor1.newInstance(getURL(_layout));

		_testGetRedirectForUser(
			expectedRedirect, HttpServletResponse.SC_NOT_FOUND, friendlyURLPath,
			false, guestUser);

		String layoutIdPath =
			_group.getFriendlyURL() + StringPool.SLASH + layout.getLayoutId();

		_testGetRedirectForUser(
			expectedRedirect, HttpServletResponse.SC_NOT_FOUND, layoutIdPath,
			false, guestUser);

		expectedRedirect = _redirectConstructor1.newInstance(getURL(layout));

		_testGetRedirectForUser(
			expectedRedirect, HttpServletResponse.SC_OK, friendlyURLPath, true,
			guestUser);
		_testGetRedirectForUser(
			expectedRedirect, HttpServletResponse.SC_OK, layoutIdPath, true,
			guestUser);
	}

	private void _testGetRedirectOnUtilityPage(boolean guestViewable)
		throws Throwable {

		Group group = GroupTestUtil.addGroup();

		LayoutUtilityPageEntry layoutUtilityPageEntry =
			_layoutUtilityPageEntryLocalService.addLayoutUtilityPageEntry(
				null, TestPropsValues.getUserId(), group.getGroupId(), 0, 0,
				true, "Create Account",
				LayoutUtilityPageEntryConstants.TYPE_CREATE_ACCOUNT, null, null,
				ServiceContextTestUtil.getServiceContext());

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		Layout layoutUtilityPageEntryLayout = _layoutLocalService.getLayout(
			layoutUtilityPageEntry.getPlid());

		_user = UserTestUtil.addUser();

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, _user);
		mockHttpServletRequest.setPathInfo(StringPool.SLASH);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(_user));

		int expectedStatus = 200;
		String expectedURL = getURL(layoutUtilityPageEntryLayout);

		if (!guestViewable) {
			Role guestRole = RoleLocalServiceUtil.getRole(
				group.getCompanyId(), RoleConstants.GUEST);

			ResourcePermission resourcePermission =
				_resourcePermissionLocalService.fetchResourcePermission(
					group.getCompanyId(),
					LayoutUtilityPageEntry.class.getName(),
					ResourceConstants.SCOPE_INDIVIDUAL,
					String.valueOf(layoutUtilityPageEntry.getPrimaryKey()),
					guestRole.getRoleId());

			resourcePermission.setActionIds(0);
			resourcePermission.setViewActionId(false);

			_resourcePermissionLocalService.updateResourcePermission(
				resourcePermission);

			expectedStatus = 404;
			expectedURL = getURL(layout);
		}

		try (GroupConfigurationTemporarySwapper
				groupConfigurationTemporarySwapper =
					new GroupConfigurationTemporarySwapper(
						group.getGroupId(), _PID,
						HashMapDictionaryBuilder.<String, Object>put(
							"promptEnabled", false
						).build())) {

			testGetRedirect(
				mockHttpServletRequest, mockHttpServletResponse,
				getPath(group, layoutUtilityPageEntryLayout),
				_redirectConstructor1.newInstance(expectedURL));

			Assert.assertEquals(
				expectedStatus, mockHttpServletResponse.getStatus());
		}
	}

	private void _testServiceLinkToURLRedirect(
			String expectedURL, Map<String, String> params, String targetURL)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		Layout redirectLayout = LayoutTestUtil.addTypePortletLayout(_group);

		redirectLayout.setType(LayoutConstants.TYPE_URL);

		UnicodeProperties typeSettingsUnicodeProperties =
			_group.getTypeSettingsProperties();

		typeSettingsUnicodeProperties.put("url", targetURL);

		redirectLayout.setTypeSettingsProperties(typeSettingsUnicodeProperties);

		redirectLayout = _layoutLocalService.updateLayout(redirectLayout);

		if (params != null) {
			for (Map.Entry<String, String> entry : params.entrySet()) {
				mockHttpServletRequest.setParameter(
					entry.getKey(), entry.getValue());
			}
		}

		mockHttpServletRequest.setPathInfo(StringPool.SLASH);

		String requestURI =
			PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING +
				getPath(_group, redirectLayout);

		mockHttpServletRequest.setRequestURI(requestURI);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_servlet.service(mockHttpServletRequest, mockHttpServletResponse);

		String redirectedURL = mockHttpServletResponse.getRedirectedUrl();

		Assert.assertTrue(redirectedURL.contains(expectedURL));
	}

	private void _testServiceRedirectWithRedirectEntry(
			String sourceURL, boolean permanent, int expectedStatus)
		throws Exception {

		RedirectEntry redirectEntry =
			_redirectEntryLocalService.addRedirectEntry(
				_group.getGroupId(), "http://www.liferay.com", null, permanent,
				sourceURL, RedirectEntryConstants.TYPE_ALIAS,
				RedirectEntryConstants.USER_AGENT_ALL,
				ServiceContextTestUtil.getServiceContext());

		try {
			MockHttpServletResponse mockHttpServletResponse =
				new MockHttpServletResponse();

			_servlet.service(
				new MockHttpServletRequest(
					"GET",
					StringBundler.concat(
						PropsValues.LAYOUT_FRIENDLY_URL_PUBLIC_SERVLET_MAPPING,
						_group.getFriendlyURL(), CharPool.SLASH, sourceURL)),
				mockHttpServletResponse);

			Assert.assertEquals(
				expectedStatus, mockHttpServletResponse.getStatus());
			Assert.assertEquals(
				"http://www.liferay.com",
				mockHttpServletResponse.getHeader("Location"));

			redirectEntry = _redirectEntryLocalService.fetchRedirectEntry(
				_group.getGroupId(), sourceURL);

			Assert.assertNotNull(redirectEntry.getLastOccurrenceDate());
		}
		finally {
			_redirectEntryLocalService.deleteRedirectEntry(redirectEntry);
		}
	}

	private static final String _PID =
		"com.liferay.login.web.internal.configuration.AuthLoginConfiguration";

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private User _doAsUser;

	@Inject
	private Encryptor _encryptor;

	private Method _getRedirectMethod;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	private final I18nServlet _i18nServlet = new I18nServlet() {

		@Override
		public ServletContext getServletContext() {
			return _servletContext;
		}

		private final ServletContext _servletContext = new MockServletContext();

	};

	private Layout _layout;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutUtilityPageEntryLocalService
		_layoutUtilityPageEntryLocalService;

	@Inject
	private Portal _portal;

	private Constructor<?> _redirectConstructor1;
	private Constructor<?> _redirectConstructor2;

	@Inject
	private RedirectEntryLocalService _redirectEntryLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@DeleteAfterTestRun
	private Role _role;

	@Inject(
		filter = "(&(servlet.type=friendly-url)(servlet.init.private=false))"
	)
	private Servlet _servlet;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserGroupLocalService _userGroupLocalService;

	@Inject
	private UserLocalService _userLocalService;

}