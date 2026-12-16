/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.avalara.tax.engine.fixed.web.internal.frontend.taglib.servlet.taglib.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.avalara.connector.CommerceAvalaraConnector;
import com.liferay.commerce.avalara.connector.configuration.CommerceAvalaraConnectorConfiguration;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.tax.model.CommerceTaxMethod;
import com.liferay.commerce.tax.service.CommerceTaxMethodLocalService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.frontend.taglib.servlet.taglib.ScreenNavigationEntry;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.servlet.ServletContext;

import java.util.Collections;
import java.util.Objects;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class CommerceTaxMethodAvalaraScreenNavigationEntryTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_commerceAvalaraConnector = ReflectionTestUtil.getAndSetFieldValue(
			_screenNavigationEntry, "_commerceAvalaraConnector",
			(CommerceAvalaraConnector)ProxyUtil.newProxyInstance(
				CommerceAvalaraConnector.class.getClassLoader(),
				new Class<?>[] {CommerceAvalaraConnector.class},
				(proxy, method, arguments) -> {
					if (Objects.equals(method.getName(), "verifyConnection")) {
						_serviceURL = (String)arguments[2];
					}

					return Collections.emptyMap();
				}));
		_servletContext = ReflectionTestUtil.getAndSetFieldValue(
			_screenNavigationEntry, "_servletContext",
			new MockServletContext());
	}

	@After
	public void tearDown() {
		ReflectionTestUtil.setFieldValue(
			_screenNavigationEntry, "_commerceAvalaraConnector",
			_commerceAvalaraConnector);
		ReflectionTestUtil.setFieldValue(
			_screenNavigationEntry, "_servletContext", _servletContext);
	}

	@Test
	public void testRender() throws Exception {
		Group group = GroupTestUtil.addGroup();

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(group.getCompanyId());

		CommerceChannel commerceChannel = CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency.getCode());

		CommerceTaxMethod commerceTaxMethod =
			_commerceTaxMethodLocalService.addCommerceTaxMethod(
				TestPropsValues.getUserId(), commerceChannel.getGroupId(),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				"avalara", false, true);

		String serviceURL = RandomTestUtil.randomString();

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						CommerceAvalaraConnectorConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"serviceURL", serviceURL
						).build())) {

			MockHttpServletRequest mockHttpServletRequest =
				new MockHttpServletRequest();

			mockHttpServletRequest.setParameter(
				"commerceTaxMethodId",
				String.valueOf(commerceTaxMethod.getCommerceTaxMethodId()));
			mockHttpServletRequest.setParameter(
				"serviceURL", RandomTestUtil.randomString());

			_screenNavigationEntry.render(
				mockHttpServletRequest, new MockHttpServletResponse());

			Assert.assertEquals(serviceURL, _serviceURL);
		}
	}

	private CommerceAvalaraConnector _commerceAvalaraConnector;

	@Inject
	private CommerceTaxMethodLocalService _commerceTaxMethodLocalService;

	@Inject(
		filter = "component.name=com.liferay.commerce.avalara.tax.engine.fixed.web.internal.frontend.taglib.servlet.taglib.CommerceTaxMethodAvalaraScreenNavigationEntry"
	)
	private ScreenNavigationEntry<CommerceTaxMethod> _screenNavigationEntry;

	private String _serviceURL;
	private ServletContext _servletContext;

}