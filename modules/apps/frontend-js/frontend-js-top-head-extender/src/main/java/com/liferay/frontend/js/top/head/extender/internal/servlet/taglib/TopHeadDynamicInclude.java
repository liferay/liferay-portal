/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.js.top.head.extender.internal.servlet.taglib;

import com.liferay.osgi.util.ServiceTrackerFactory;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.content.security.policy.ContentSecurityPolicyNonceProviderUtil;
import com.liferay.portal.kernel.servlet.PortalWebResourceConstants;
import com.liferay.portal.kernel.servlet.PortalWebResources;
import com.liferay.portal.kernel.servlet.PortalWebResourcesUtil;
import com.liferay.portal.kernel.servlet.taglib.DynamicInclude;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.url.builder.AbsolutePortalURLBuilder;
import com.liferay.portal.url.builder.AbsolutePortalURLBuilderFactory;
import com.liferay.portal.url.builder.ComboRequestAbsolutePortalURLBuilder;
import com.liferay.portal.util.JavaScriptBundleUtil;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Dictionary;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.util.tracker.ServiceTracker;
import org.osgi.util.tracker.ServiceTrackerCustomizer;

/**
 * @author Iván Zaera Avellón
 */
@Component(
	property = "dynamic.include.key=/html/common/themes/top_js.jspf#resources",
	service = DynamicInclude.class
)
public class TopHeadDynamicInclude implements DynamicInclude {

	@Override
	public void include(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, String key)
		throws IOException {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		ResourceURLsHolder resourceURLsHolder = _getResourceURLsHolder();

		if (themeDisplay.isThemeJsFastLoad()) {
			if (themeDisplay.isThemeJsBarebone()) {
				_renderBundleComboURLs(
					httpServletRequest, httpServletResponse,
					resourceURLsHolder._jsResourceURLs);
			}
			else {
				_renderBundleComboURLs(
					httpServletRequest, httpServletResponse,
					resourceURLsHolder._allJsResourceURLs);
			}
		}
		else {
			if (themeDisplay.isThemeJsBarebone()) {
				_renderBundleURLs(
					httpServletRequest, httpServletResponse,
					resourceURLsHolder._jsResourceURLs);
			}
			else {
				_renderBundleURLs(
					httpServletRequest, httpServletResponse,
					resourceURLsHolder._allJsResourceURLs);
			}
		}
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_serviceTracker = ServiceTrackerFactory.open(
			bundleContext,
			StringBundler.concat(
				"(&(objectClass=", ServletContext.class.getName(),
				")(osgi.web.symbolicname=*))"),
			new ServiceTrackerCustomizer<ServletContext, TopHeadResources>() {

				@Override
				public TopHeadResources addingService(
					ServiceReference<ServletContext> serviceReference) {

					Bundle bundle = serviceReference.getBundle();

					Dictionary<String, String> headers = bundle.getHeaders(
						StringPool.BLANK);

					String authenticatedJsResourcePaths = headers.get(
						"Liferay-JS-Resources-Top-Head-Authenticated");
					String jsResourcePaths = headers.get(
						"Liferay-JS-Resources-Top-Head");

					if (Validator.isBlank(authenticatedJsResourcePaths) &&
						Validator.isBlank(jsResourcePaths)) {

						return null;
					}

					ServletContext servletContext = bundleContext.getService(
						serviceReference);

					TopHeadResources topHeadResources = new TopHeadResources(
						_split(authenticatedJsResourcePaths),
						_split(jsResourcePaths),
						(Long)serviceReference.getProperty(
							Constants.SERVICE_ID),
						servletContext.getContextPath(),
						GetterUtil.getInteger(
							headers.get("Liferay-Top-Head-Weight")));

					synchronized (_topHeadResourcesSet) {
						_topHeadResourcesSet.add(topHeadResources);

						_resourceURLsHolder = null;
					}

					return topHeadResources;
				}

				@Override
				public void modifiedService(
					ServiceReference<ServletContext> serviceReference,
					TopHeadResources topHeadResources) {
				}

				@Override
				public void removedService(
					ServiceReference<ServletContext> serviceReference,
					TopHeadResources topHeadResources) {

					synchronized (_topHeadResourcesSet) {
						_topHeadResourcesSet.remove(topHeadResources);

						_resourceURLsHolder = null;
					}

					bundleContext.ungetService(serviceReference);
				}

			});
	}

	@Deactivate
	protected void deactivate() {
		_serviceTracker.close();
	}

	private ResourceURLsHolder _getResourceURLsHolder() {
		ResourceURLsHolder resourceURLsHolder = _resourceURLsHolder;

		if (resourceURLsHolder != null) {
			return resourceURLsHolder;
		}

		synchronized (_topHeadResourcesSet) {
			if (_resourceURLsHolder != null) {
				return _resourceURLsHolder;
			}

			_resourceURLsHolder = _rebuild();

			return _resourceURLsHolder;
		}
	}

	private ResourceURLsHolder _rebuild() {
		PortalWebResources portalWebResources =
			PortalWebResourcesUtil.getPortalWebResources(
				PortalWebResourceConstants.RESOURCE_TYPE_JS);

		if (portalWebResources == null) {
			return null;
		}

		List<String> allJsResourceURLs = new ArrayList<>();
		List<String> jsResourceURLs = new ArrayList<>();

		Collections.addAll(
			allJsResourceURLs,
			JavaScriptBundleUtil.getFileNames(
				PropsKeys.JAVASCRIPT_EVERYTHING_FILES));

		Collections.addAll(
			jsResourceURLs,
			JavaScriptBundleUtil.getFileNames(
				PropsKeys.JAVASCRIPT_BAREBONE_FILES));

		for (TopHeadResources topHeadResources : _topHeadResourcesSet) {
			String bundleContextPath = _portal.getPathContext(
				topHeadResources._servletContextPath);

			for (String jsResourcePath : topHeadResources._jsResourcePaths) {
				String url = bundleContextPath + jsResourcePath;

				allJsResourceURLs.add(url);
				jsResourceURLs.add(url);
			}

			for (String jsResourcePath :
					topHeadResources._authenticatedJsResourcePaths) {

				allJsResourceURLs.add(bundleContextPath + jsResourcePath);
			}
		}

		return new ResourceURLsHolder(allJsResourceURLs, jsResourceURLs);
	}

	private void _renderBundleComboURLs(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, List<String> urls)
		throws IOException {

		AbsolutePortalURLBuilder absolutePortalURLBuilder =
			_absolutePortalURLBuilderFactory.getAbsolutePortalURLBuilder(
				httpServletRequest);

		ComboRequestAbsolutePortalURLBuilder
			comboRequestAbsolutePortalURLBuilder =
				absolutePortalURLBuilder.forComboRequest();

		comboRequestAbsolutePortalURLBuilder.setTimestamp(
			PortalWebResourcesUtil.getLastModified(
				PortalWebResourceConstants.RESOURCE_TYPE_JS));

		String comboURL = comboRequestAbsolutePortalURLBuilder.build();

		PrintWriter printWriter = httpServletResponse.getWriter();

		StringBundler sb = new StringBundler();

		for (String url : urls) {
			if ((sb.length() + url.length() + 1) >= 2000) {
				_renderScriptURL(
					httpServletRequest, printWriter, sb.toString());

				sb = new StringBundler();
			}

			if (sb.length() == 0) {
				sb.append(comboURL);
			}

			sb.append(StringPool.AMPERSAND);
			sb.append(url);
		}

		if (sb.length() > 0) {
			_renderScriptURL(httpServletRequest, printWriter, sb.toString());
		}
	}

	private void _renderBundleURLs(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse, List<String> urls)
		throws IOException {

		PrintWriter printWriter = httpServletResponse.getWriter();

		for (String url : urls) {
			_renderScriptURL(httpServletRequest, printWriter, url);
		}
	}

	private void _renderScriptURL(
		HttpServletRequest httpServletRequest, PrintWriter printWriter,
		String url) {

		printWriter.print("<script");
		printWriter.write(
			ContentSecurityPolicyNonceProviderUtil.getNonceAttribute(
				httpServletRequest));
		printWriter.print(" data-senna-track=\"permanent\" src=\"");
		printWriter.print(url);
		printWriter.println("\" type=\"text/javascript\"></script>");
	}

	private List<String> _split(String paths) {
		if (Validator.isNull(paths)) {
			return Collections.emptyList();
		}

		return Arrays.asList(paths.split(StringPool.COMMA));
	}

	@Reference
	private AbsolutePortalURLBuilderFactory _absolutePortalURLBuilderFactory;

	@Reference
	private Portal _portal;

	private volatile ResourceURLsHolder _resourceURLsHolder;
	private ServiceTracker<ServletContext, TopHeadResources> _serviceTracker;
	private final Set<TopHeadResources> _topHeadResourcesSet = new TreeSet<>();

	private static class ResourceURLsHolder {

		private ResourceURLsHolder(
			List<String> allJsResourceURLs, List<String> jsResourceURLs) {

			_allJsResourceURLs = allJsResourceURLs;
			_jsResourceURLs = jsResourceURLs;
		}

		private final List<String> _allJsResourceURLs;
		private final List<String> _jsResourceURLs;

	}

	private static class TopHeadResources
		implements Comparable<TopHeadResources> {

		@Override
		public int compareTo(TopHeadResources topHeadResources) {
			if (_weight != topHeadResources._weight) {
				return Integer.compare(_weight, topHeadResources._weight);
			}

			return Long.compare(topHeadResources._serviceId, _serviceId);
		}

		private TopHeadResources(
			List<String> authenticatedJsResourcePaths,
			List<String> jsResourcePaths, long serviceId,
			String servletContextPath, int weight) {

			_authenticatedJsResourcePaths = authenticatedJsResourcePaths;
			_jsResourcePaths = jsResourcePaths;
			_serviceId = serviceId;
			_servletContextPath = servletContextPath;
			_weight = weight;
		}

		private final List<String> _authenticatedJsResourcePaths;
		private final List<String> _jsResourcePaths;
		private final long _serviceId;
		private final String _servletContextPath;
		private final int _weight;

	}

}