/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.internal.util;

import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.ColorScheme;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Image;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.model.Theme;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ImageLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.ThemeLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.LayoutPermission;
import com.liferay.portal.kernel.servlet.DirectRequestDispatcherFactoryUtil;
import com.liferay.portal.kernel.servlet.DummyHttpServletResponse;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.servlet.ServletContextPool;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.ConcurrentHashMapBuilder;
import com.liferay.portal.kernel.util.FriendlyURLNormalizer;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.ProxyFactory;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.webserver.WebServerServletToken;
import com.liferay.portal.theme.ThemeDisplayFactory;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Function;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = LayoutServiceContextHelper.class)
public class LayoutServiceContextHelperImpl
	implements LayoutServiceContextHelper {

	@Override
	public AutoCloseable getServiceContextAutoCloseable(Company company)
		throws PortalException {

		return new ServiceContextTemporarySwapper(company);
	}

	@Override
	public AutoCloseable getServiceContextAutoCloseable(
			Company company, User user)
		throws PortalException {

		return new ServiceContextTemporarySwapper(company, user);
	}

	@Override
	public AutoCloseable getServiceContextAutoCloseable(Group group)
		throws PortalException {

		return new ServiceContextTemporarySwapper(
			_companyLocalService.getCompany(group.getCompanyId()), group, null,
			null);
	}

	@Override
	public AutoCloseable getServiceContextAutoCloseable(Group group, User user)
		throws PortalException {

		return new ServiceContextTemporarySwapper(
			_companyLocalService.getCompany(group.getCompanyId()), group, null,
			user);
	}

	@Override
	public AutoCloseable getServiceContextAutoCloseable(Layout layout)
		throws PortalException {

		return new ServiceContextTemporarySwapper(
			_companyLocalService.getCompany(layout.getCompanyId()), layout);
	}

	@Override
	public AutoCloseable getServiceContextAutoCloseable(
			Layout layout, User user)
		throws PortalException {

		return new ServiceContextTemporarySwapper(
			_companyLocalService.getCompany(layout.getCompanyId()), null,
			layout, user);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutServiceContextHelperImpl.class);

	@Reference
	private CompanyLocalService _companyLocalService;

	@Reference
	private FriendlyURLNormalizer _friendlyURLNormalizer;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private ImageLocalService _imageLocalService;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutPermission _layoutPermission;

	@Reference
	private Portal _portal;

	@Reference
	private ThemeLocalService _themeLocalService;

	@Reference
	private UserLocalService _userLocalService;

	@Reference
	private WebServerServletToken _webServerServletToken;

	private class ServiceContextTemporarySwapper implements AutoCloseable {

		public ServiceContextTemporarySwapper(Company company)
			throws PortalException {

			this(company, null, null, null);
		}

		public ServiceContextTemporarySwapper(
				Company company, Group group, Layout layout, User user)
			throws PortalException {

			_company = company;

			_attributes = ConcurrentHashMapBuilder.<String, Object>put(
				WebKeys.CTX,
				ServletContextPool.get(_portal.getServletContextName())
			).build();

			ServiceContext originalServiceContext =
				ServiceContextThreadLocal.getServiceContext();

			if ((originalServiceContext != null) &&
				(originalServiceContext.getRequest() != null)) {

				_copyHttpServletRequest(originalServiceContext.getRequest());
			}

			_httpServletRequest = _createMockHttpServletRequest();
			_httpServletResponse = new DummyHttpServletResponse();
			_originalPermissionChecker =
				PermissionThreadLocal.getPermissionChecker();
			_originalName = PrincipalThreadLocal.getName();

			if (user == null) {
				_user = _userLocalService.fetchGuestUser(
					company.getCompanyId());
			}
			else {
				_user = user;
			}

			_permissionChecker = PermissionCheckerFactoryUtil.create(_user);

			if (layout != null) {
				_group = _groupLocalService.getGroup(layout.getGroupId());
			}
			else if (group != null) {
				_group = group;

				layout = _fetchFirstLayout(_group);

				if ((layout == null) ||
					!_layoutPermission.contains(
						PermissionCheckerFactoryUtil.create(
							_userLocalService.fetchGuestUser(
								company.getCompanyId())),
						layout, ActionKeys.VIEW)) {

					layout = _fetchGuestLayout(company);
				}
			}
			else {
				_group = _groupLocalService.getGroup(
					company.getCompanyId(), GroupConstants.GUEST);

				layout = _fetchGuestLayout(_group);
			}

			_layout = layout;

			_setHttpServletRequestAttributes(
				originalServiceContext, _permissionChecker, _user);

			_setCompanyServiceContext();
		}

		public ServiceContextTemporarySwapper(Company company, Layout layout)
			throws PortalException {

			this(company, null, layout, null);
		}

		public ServiceContextTemporarySwapper(Company company, User user)
			throws PortalException {

			this(company, null, null, user);
		}

		@Override
		public void close() {
			PermissionThreadLocal.setPermissionChecker(
				_originalPermissionChecker);
			PrincipalThreadLocal.setName(_originalName, false);
			ServiceContextThreadLocal.popServiceContext();
		}

		private void _copyHttpServletRequest(
			HttpServletRequest httpServletRequest) {

			Cookie[] cookies = httpServletRequest.getCookies();

			if (cookies != null) {
				_cookies = new Cookie[cookies.length];

				for (int i = 0; i < cookies.length; i++) {
					_cookies[i] = (Cookie)cookies[i].clone();
				}
			}

			Enumeration<String> enumeration =
				httpServletRequest.getHeaderNames();

			if (enumeration != null) {
				_headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

				while (enumeration.hasMoreElements()) {
					String name = enumeration.nextElement();

					_headers.put(
						name,
						Collections.list(httpServletRequest.getHeaders(name)));
				}
			}

			Map<String, String[]> originalParameterMap =
				httpServletRequest.getParameterMap();
			Map<String, String[]> parameterMap = new LinkedHashMap<>();

			for (Map.Entry<String, String[]> entry :
					originalParameterMap.entrySet()) {

				String[] values = entry.getValue();

				if (values == null) {
					continue;
				}

				parameterMap.put(entry.getKey(), values.clone());
			}

			_defaultParameterValues = null;
			_parameterMap = Collections.unmodifiableMap(parameterMap);
			_queryString = httpServletRequest.getQueryString();
			_remoteAddr = httpServletRequest.getRemoteAddr();
			_remoteHost = httpServletRequest.getRemoteHost();

			StringBuffer requestURL = httpServletRequest.getRequestURL();

			if (requestURL != null) {
				_requestURL = requestURL.toString();
			}
		}

		private HttpServletRequest _createMockHttpServletRequest() {
			return ProxyUtil.newDelegateProxyInstance(
				HttpServletRequest.class.getClassLoader(),
				HttpServletRequest.class,
				new Object() {

					public Object getAttribute(String name) {
						return _attributes.get(name);
					}

					public Enumeration<String> getAttributeNames() {
						return Collections.enumeration(_attributes.keySet());
					}

					public String getContextPath() {
						return _portal.getPathContext();
					}

					public Cookie[] getCookies() {
						return _cookies;
					}

					public String getHeader(String name) {
						List<String> values = _headers.get(name);

						if (ListUtil.isEmpty(values)) {
							return null;
						}

						return values.get(0);
					}

					public Enumeration<String> getHeaderNames() {
						return Collections.enumeration(_headers.keySet());
					}

					public Enumeration<String> getHeaders(String name) {
						List<String> values = _headers.get(name);

						if (values == null) {
							return Collections.emptyEnumeration();
						}

						return Collections.enumeration(values);
					}

					public Locale getLocale() {
						return _getThemeDisplayValue(
							LocaleUtil.getDefault(), ThemeDisplay::getLocale);
					}

					public Enumeration<Locale> getLocales() {
						return Collections.enumeration(
							Collections.singletonList(getLocale()));
					}

					public String getMethod() {
						return HttpMethods.GET;
					}

					public String getParameter(String name) {
						String[] values = _parameterMap.get(name);

						if (ArrayUtil.isEmpty(values)) {
							return null;
						}

						return values[0];
					}

					public Map<String, String[]> getParameterMap() {
						return _parameterMap;
					}

					public Enumeration<String> getParameterNames() {
						return Collections.enumeration(_parameterMap.keySet());
					}

					public String[] getParameterValues(String name) {
						String[] values = _parameterMap.get(name);

						if (values == null) {
							return _defaultParameterValues;
						}

						return values;
					}

					public String getQueryString() {
						return _queryString;
					}

					public String getRemoteAddr() {
						return _remoteAddr;
					}

					public String getRemoteHost() {
						return _remoteHost;
					}

					public RequestDispatcher getRequestDispatcher(String path) {
						return DirectRequestDispatcherFactoryUtil.
							getRequestDispatcher(
								ServletContextPool.get(
									_portal.getServletContextName()),
								path);
					}

					public String getRequestURI() {
						return StringPool.SLASH;
					}

					public StringBuffer getRequestURL() {
						if (_requestURL == null) {
							return null;
						}

						return new StringBuffer(_requestURL);
					}

					public String getScheme() {
						if (isSecure()) {
							return Http.HTTPS;
						}

						return Http.HTTP;
					}

					public String getServerName() {
						return _getThemeDisplayValue(
							null, ThemeDisplay::getServerName);
					}

					public int getServerPort() {
						return _getThemeDisplayValue(
							0, ThemeDisplay::getServerPort);
					}

					public ServletContext getServletContext() {
						return ServletContextPool.get(
							_portal.getServletContextName());
					}

					public HttpSession getSession() {
						return _httpSession;
					}

					public HttpSession getSession(boolean create) {
						return _httpSession;
					}

					public boolean isSecure() {
						return _getThemeDisplayValue(
							false, ThemeDisplay::isSecure);
					}

					public void removeAttribute(String name) {
						_attributes.remove(name);
					}

					public void setAttribute(String name, Object value) {
						_setAttribute(name, value);
					}

					private <T> T _getThemeDisplayValue(
						T defaultValue, Function<ThemeDisplay, T> function) {

						ThemeDisplay themeDisplay =
							(ThemeDisplay)_attributes.get(
								WebKeys.THEME_DISPLAY);

						if (themeDisplay == null) {
							return defaultValue;
						}

						return function.apply(themeDisplay);
					}

				},
				ProxyFactory.newDummyInstance(HttpServletRequest.class));
		}

		private Layout _fetchFirstLayout(Group group) {
			Layout layout = _layoutLocalService.fetchFirstLayout(
				group.getGroupId(), false,
				LayoutConstants.DEFAULT_PARENT_LAYOUT_ID, false);

			if (layout != null) {
				return layout;
			}

			return _layoutLocalService.fetchFirstLayout(
				group.getGroupId(), false,
				LayoutConstants.DEFAULT_PARENT_LAYOUT_ID);
		}

		private Layout _fetchGuestLayout(Company company)
			throws PortalException {

			return _fetchGuestLayout(
				_groupLocalService.getGroup(
					company.getCompanyId(), GroupConstants.GUEST));
		}

		private Layout _fetchGuestLayout(Group group) {
			Layout layout = _layoutLocalService.fetchLayoutByFriendlyURL(
				group.getGroupId(), false,
				_friendlyURLNormalizer.normalizeWithEncoding(
					PropsValues.DEFAULT_GUEST_PUBLIC_LAYOUT_FRIENDLY_URL));

			if (layout != null) {
				return layout;
			}

			return _fetchFirstLayout(group);
		}

		private ThemeDisplay _getThemeDisplay(
				Company company, ServiceContext originalServiceContext,
				PermissionChecker permissionChecker, User user)
			throws PortalException {

			ThemeDisplay themeDisplay = ThemeDisplayFactory.create();

			themeDisplay.setCompany(company);

			themeDisplay.setPathContext(_portal.getPathContext());
			themeDisplay.setPathFriendlyURLPrivateGroup(
				_portal.getPathFriendlyURLPrivateGroup());
			themeDisplay.setPathFriendlyURLPrivateUser(
				_portal.getPathFriendlyURLPrivateUser());
			themeDisplay.setPathFriendlyURLPublic(
				_portal.getPathFriendlyURLPublic());
			themeDisplay.setPathImage(_portal.getPathImage());
			themeDisplay.setPathMain(_portal.getPathMain());
			themeDisplay.setPermissionChecker(permissionChecker);
			themeDisplay.setRealUser(user);
			themeDisplay.setScopeGroupId(_group.getGroupId());
			themeDisplay.setSignedIn(!user.isGuestUser());
			themeDisplay.setSiteGroupId(_group.getGroupId());
			themeDisplay.setThemeCssFastLoad(PropsValues.THEME_CSS_FAST_LOAD);
			themeDisplay.setThemeJsFastLoad(PropsValues.JAVASCRIPT_FAST_LOAD);
			themeDisplay.setTimeZone(user.getTimeZone());
			themeDisplay.setUser(user);

			_setCompanyLogo(themeDisplay, company);
			_setPortalURL(company, originalServiceContext, themeDisplay);

			if (_layout != null) {
				themeDisplay.setLanguageId(_layout.getDefaultLanguageId());
				themeDisplay.setLayout(_layout);

				LayoutSet layoutSet = _layout.getLayoutSet();

				themeDisplay.setLayoutSet(layoutSet);

				themeDisplay.setLayoutTypePortlet(
					(LayoutTypePortlet)_layout.getLayoutType());
				themeDisplay.setLocale(
					LocaleUtil.fromLanguageId(_layout.getDefaultLanguageId()));

				ColorScheme colorScheme = _layout.getColorScheme();

				Theme theme = _layout.getTheme();

				if (theme == null) {
					if (_log.isDebugEnabled()) {
						_log.debug(_layout.getThemeId() + " is not registered");
					}

					colorScheme = _themeLocalService.getColorScheme(
						company.getCompanyId(), layoutSet.getThemeId(),
						layoutSet.getColorSchemeId());
					theme = _themeLocalService.getTheme(
						company.getCompanyId(), layoutSet.getThemeId());
				}

				if (theme != null) {
					themeDisplay.setLookAndFeel(theme, colorScheme);
				}
				else if (_log.isDebugEnabled()) {
					_log.debug(
						"Unable to get theme for layout PLID " +
							_layout.getPlid());
				}

				themeDisplay.setPlid(_layout.getPlid());
				themeDisplay.setSiteDefaultLocale(
					_portal.getSiteDefaultLocale(_group.getGroupId()));
			}
			else {
				Locale locale = _portal.getSiteDefaultLocale(
					_group.getGroupId());

				themeDisplay.setLanguageId(LocaleUtil.toLanguageId(locale));
				themeDisplay.setLocale(locale);
				themeDisplay.setSiteDefaultLocale(locale);
			}

			return themeDisplay;
		}

		private boolean _isSecure() {
			if (Objects.equals(
					Http.HTTPS,
					PropsUtil.get(PropsKeys.PORTAL_INSTANCE_PROTOCOL)) ||
				Objects.equals(
					Http.HTTPS, PropsUtil.get(PropsKeys.WEB_SERVER_PROTOCOL))) {

				return true;
			}

			return false;
		}

		private void _setAttribute(String name, Object value) {
			if ((name != null) && (value != null)) {
				_attributes.put(name, value);
			}
			else if (name != null) {
				_attributes.remove(name);
			}
		}

		private void _setCompanyLogo(
			ThemeDisplay themeDisplay, Company company) {

			String companyLogo = _portal.getPathImage() + "/company_logo";

			long companyLogoId = company.getLogoId();

			if (companyLogoId <= 0) {
				themeDisplay.setCompanyLogo(companyLogo);

				return;
			}

			themeDisplay.setCompanyLogo(
				StringBundler.concat(
					companyLogo, "?img_id=", companyLogoId, "&t=",
					_webServerServletToken.getToken(companyLogoId)));

			Image companyLogoImage = _imageLocalService.getCompanyLogo(
				companyLogoId);

			if (companyLogoImage != null) {
				themeDisplay.setCompanyLogoHeight(companyLogoImage.getHeight());
				themeDisplay.setCompanyLogoWidth(companyLogoImage.getWidth());
			}
		}

		private void _setCompanyServiceContext() throws PortalException {
			PermissionThreadLocal.setPermissionChecker(_permissionChecker);

			PrincipalThreadLocal.setName(_user.getUserId(), false);

			ServiceContext serviceContext = new ServiceContext();

			serviceContext.setCompanyId(_company.getCompanyId());

			serviceContext.setRequest(_httpServletRequest);
			serviceContext.setScopeGroupId(_group.getGroupId());
			serviceContext.setUserId(_user.getUserId());

			ServiceContextThreadLocal.pushServiceContext(serviceContext);
		}

		private void _setHttpServletRequestAttributes(
				ServiceContext originalServiceContext,
				PermissionChecker permissionChecker, User user)
			throws PortalException {

			_httpServletRequest.setAttribute(
				WebKeys.COMPANY_ID, _company.getCompanyId());
			_httpServletRequest.setAttribute(
				WebKeys.CTX,
				ServletContextPool.get(_portal.getServletContextName()));

			ThemeDisplay themeDisplay = _getThemeDisplay(
				_company, originalServiceContext, permissionChecker, user);

			_httpServletRequest.setAttribute(
				WebKeys.LAYOUT, themeDisplay.getLayout());
			_httpServletRequest.setAttribute(
				WebKeys.LOCALE, themeDisplay.getLocale());
			_httpServletRequest.setAttribute(
				WebKeys.THEME_DISPLAY, themeDisplay);

			_httpServletRequest.setAttribute(WebKeys.USER, user);
			_httpServletRequest.setAttribute(
				WebKeys.USER_ID, _user.getUserId());

			themeDisplay.setRequest(_httpServletRequest);

			themeDisplay.setResponse(_httpServletResponse);
		}

		private void _setPortalURL(
			Company company, ServiceContext originalServiceContext,
			ThemeDisplay themeDisplay) {

			HttpServletRequest originalHttpServletRequest = null;
			ThemeDisplay originalThemeDisplay = null;

			if (originalServiceContext != null) {
				originalHttpServletRequest =
					originalServiceContext.getRequest();
				originalThemeDisplay = originalServiceContext.getThemeDisplay();
			}

			if ((originalThemeDisplay != null) &&
				Validator.isNotNull(originalThemeDisplay.getPortalURL())) {

				themeDisplay.setPortalDomain(
					originalThemeDisplay.getPortalDomain());
				themeDisplay.setPortalURL(originalThemeDisplay.getPortalURL());
				themeDisplay.setSecure(originalThemeDisplay.isSecure());
				themeDisplay.setServerName(
					originalThemeDisplay.getServerName());
				themeDisplay.setServerPort(
					originalThemeDisplay.getServerPort());
			}
			else if (originalHttpServletRequest != null) {
				boolean secure = _portal.isForwardedSecure(
					originalHttpServletRequest);

				String portalURL = _portal.getPortalURL(
					originalHttpServletRequest, secure);

				themeDisplay.setPortalDomain(
					HttpComponentsUtil.getDomain(portalURL));
				themeDisplay.setPortalURL(portalURL);

				themeDisplay.setSecure(secure);
				themeDisplay.setServerName(
					_portal.getForwardedHost(originalHttpServletRequest));
				themeDisplay.setServerPort(
					_portal.getForwardedPort(originalHttpServletRequest));
			}
			else {
				themeDisplay.setPortalDomain(company.getVirtualHostname());

				boolean secure = _isSecure();

				int portalServerPort = _portal.getPortalServerPort(secure);

				themeDisplay.setPortalURL(
					_portal.getPortalURL(
						company.getVirtualHostname(), portalServerPort,
						secure));

				themeDisplay.setSecure(secure);

				themeDisplay.setServerName(company.getVirtualHostname());
				themeDisplay.setServerPort(portalServerPort);
			}

			themeDisplay.setURLPortal(
				themeDisplay.getPortalURL() + _portal.getPathContext());
		}

		private final Map<String, Object> _attributes;
		private final Company _company;
		private Cookie[] _cookies = new Cookie[0];
		private String[] _defaultParameterValues = new String[0];
		private final Group _group;
		private Map<String, List<String>> _headers = Collections.emptyMap();
		private final HttpServletRequest _httpServletRequest;
		private final HttpServletResponse _httpServletResponse;

		private final HttpSession _httpSession =
			ProxyUtil.newDelegateProxyInstance(
				HttpSession.class.getClassLoader(), HttpSession.class,
				new Object() {

					public Object getAttribute(String name) {
						return _attributes.get(name);
					}

					public Enumeration<String> getAttributeNames() {
						return Collections.enumeration(_attributes.keySet());
					}

					public String getId() {
						return StringPool.BLANK;
					}

					public boolean isNew() {
						return true;
					}

					public void setAttribute(String name, Object value) {
						_setAttribute(name, value);
					}

				},
				ProxyFactory.newDummyInstance(HttpSession.class));

		private final Layout _layout;
		private final String _originalName;
		private final PermissionChecker _originalPermissionChecker;
		private Map<String, String[]> _parameterMap = Collections.emptyMap();
		private final PermissionChecker _permissionChecker;
		private String _queryString;
		private String _remoteAddr;
		private String _remoteHost;
		private String _requestURL;
		private final User _user;

	}

}