/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.servlet.filters.invoker;

import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.ProxyFactory;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Dictionary;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

import org.springframework.mock.web.MockFilterConfig;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;

/**
 * @author Shuyang Zhou
 */
public class InvokerFilterHelperTest {

	@Before
	public void setUp() throws Exception {
		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(ProxyFactory.newDummyInstance(Portal.class));

		MockServletContext mockServletContext = new MockServletContext();

		mockServletContext.setServletContextName(_SERVLET_CONTEXT_NAME);

		_invokerFilterHelper.init(new MockFilterConfig(mockServletContext));
	}

	@After
	public void tearDown() {
		_invokerFilterHelper.destroy();
	}

	@Test
	public void testCreateInvokerFilterChain() throws Exception {
		_testCreateInvokerFilterChainWithModifiedProperties();
	}

	private Dictionary<String, Object> _getProperties(String filterName) {
		return HashMapDictionaryBuilder.<String, Object>put(
			"dispatcher", "REQUEST"
		).put(
			"servlet-context-name", _SERVLET_CONTEXT_NAME
		).put(
			"servlet-filter-name", filterName
		).put(
			"url-pattern", "/*"
		).build();
	}

	private void _testCreateInvokerFilterChainWithModifiedProperties()
		throws Exception {

		TestFilter testFilter = new TestFilter();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				InvokerFilterHelper.class.getName(), LoggerTestUtil.OFF)) {

			ServiceRegistration<Filter> serviceRegistration =
				_bundleContext.registerService(
					Filter.class, testFilter,
					_getProperties(RandomTestUtil.randomString()));

			Assert.assertEquals(
				Collections.singletonList("init"), testFilter._events);

			serviceRegistration.setProperties(
				_getProperties(RandomTestUtil.randomString()));

			Assert.assertEquals(
				Collections.singletonList("init"), testFilter._events);

			serviceRegistration.unregister();
		}

		Assert.assertEquals(
			Arrays.asList("init", "destroy"), testFilter._events);

		InvokerFilterChain invokerFilterChain =
			_invokerFilterHelper.createInvokerFilterChain(
				new MockHttpServletRequest(), Dispatcher.REQUEST,
				"/" + RandomTestUtil.randomString(),
				(servletRequest, servletResponse) -> {
				});

		invokerFilterChain.doFilter(
			new MockHttpServletRequest(), new MockHttpServletResponse());

		Assert.assertEquals(
			Arrays.asList("init", "destroy"), testFilter._events);
	}

	private static final String _SERVLET_CONTEXT_NAME =
		InvokerFilterHelperTest.class.getName();

	private final BundleContext _bundleContext =
		SystemBundleUtil.getBundleContext();
	private final InvokerFilterHelper _invokerFilterHelper =
		new InvokerFilterHelper();

	private static class TestFilter implements Filter {

		@Override
		public void destroy() {
			_events.add("destroy");
		}

		@Override
		public void doFilter(
			ServletRequest servletRequest, ServletResponse servletResponse,
			FilterChain filterChain) {

			_events.add("doFilter");
		}

		@Override
		public void init(FilterConfig filterConfig) {
			_events.add("init");
		}

		private final List<String> _events = new ArrayList<>();

	}

}