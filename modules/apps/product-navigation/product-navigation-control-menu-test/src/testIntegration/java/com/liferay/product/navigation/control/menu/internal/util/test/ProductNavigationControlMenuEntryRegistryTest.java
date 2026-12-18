/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.control.menu.internal.util.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.product.navigation.control.menu.BaseProductNavigationControlMenuEntry;
import com.liferay.product.navigation.control.menu.ProductNavigationControlMenuCategory;
import com.liferay.product.navigation.control.menu.ProductNavigationControlMenuEntry;
import com.liferay.product.navigation.control.menu.util.ProductNavigationControlMenuEntryRegistry;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;

import org.junit.After;
import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Mario Leandro
 */
@RunWith(Arquillian.class)
public class ProductNavigationControlMenuEntryRegistryTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@After
	public void tearDown() {
		_cmsServiceRegistration.unregister();
		_serviceRegistration.unregister();
	}

	@FeatureFlag("LPD-88120")
	@Test
	public void testGetProductNavigationControlMenuEntries() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(
			ProductNavigationControlMenuEntryRegistryTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		String categoryKey = RandomTestUtil.randomString();

		ProductNavigationControlMenuEntry cmsProductNavigationControlMenuEntry =
			new TestProductNavigationControlMenuEntry(
				RandomTestUtil.randomString());

		_cmsServiceRegistration = bundleContext.registerService(
			ProductNavigationControlMenuEntry.class,
			cmsProductNavigationControlMenuEntry,
			HashMapDictionaryBuilder.<String, Object>put(
				"product.navigation.control.menu.category.key", categoryKey
			).put(
				"product.navigation.control.menu.entry.cms", true
			).put(
				"product.navigation.control.menu.entry.order", 100
			).build());

		_layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(
				TestPropsValues.getCompanyId(), GroupConstants.CMS));

		ProductNavigationControlMenuEntry productNavigationControlMenuEntry =
			new TestProductNavigationControlMenuEntry(
				RandomTestUtil.randomString());

		_serviceRegistration = bundleContext.registerService(
			ProductNavigationControlMenuEntry.class,
			productNavigationControlMenuEntry,
			HashMapDictionaryBuilder.<String, Object>put(
				"product.navigation.control.menu.category.key", categoryKey
			).put(
				"product.navigation.control.menu.entry.order", 200
			).build());

		ProductNavigationControlMenuCategory
			productNavigationControlMenuCategory =
				new ProductNavigationControlMenuCategory() {

					@Override
					public String getKey() {
						return categoryKey;
					}

					@Override
					public boolean hasAccessPermission(
						HttpServletRequest httpServletRequest) {

						return true;
					}

				};

		Assert.assertEquals(
			Arrays.asList(
				cmsProductNavigationControlMenuEntry,
				productNavigationControlMenuEntry),
			_productNavigationControlMenuEntryRegistry.
				getProductNavigationControlMenuEntries(
					productNavigationControlMenuCategory,
					_getHttpServletRequest()));

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.fetchLayoutPageTemplateEntry(
				_layout.getGroupId(), "cms-master");

		_layout = LayoutTestUtil.updateMasterLayoutPageTemplateEntryERC(
			_layout, layoutPageTemplateEntry.getExternalReferenceCode(), null);

		Assert.assertEquals(
			Collections.singletonList(cmsProductNavigationControlMenuEntry),
			_productNavigationControlMenuEntryRegistry.
				getProductNavigationControlMenuEntries(
					productNavigationControlMenuCategory,
					_getHttpServletRequest()));
	}

	private HttpServletRequest _getHttpServletRequest() {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setLayout(_layout);
		themeDisplay.setScopeGroupId(_layout.getGroupId());

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockHttpServletRequest;
	}

	private ServiceRegistration<ProductNavigationControlMenuEntry>
		_cmsServiceRegistration;

	@Inject
	private GroupLocalService _groupLocalService;

	@DeleteAfterTestRun
	private Layout _layout;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private ProductNavigationControlMenuEntryRegistry
		_productNavigationControlMenuEntryRegistry;

	private ServiceRegistration<ProductNavigationControlMenuEntry>
		_serviceRegistration;

	private static class TestProductNavigationControlMenuEntry
		extends BaseProductNavigationControlMenuEntry {

		@Override
		public String getKey() {
			return _key;
		}

		@Override
		public String getLabel(Locale locale) {
			return null;
		}

		@Override
		public String getURL(HttpServletRequest httpServletRequest) {
			return null;
		}

		private TestProductNavigationControlMenuEntry(String key) {
			_key = key;
		}

		private final String _key;

	}

}