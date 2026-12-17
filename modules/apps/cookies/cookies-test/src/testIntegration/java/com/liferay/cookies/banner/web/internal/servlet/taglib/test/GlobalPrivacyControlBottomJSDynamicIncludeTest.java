/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cookies.banner.web.internal.servlet.taglib.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.cookies.configuration.CookiesPreferenceHandlingConfiguration;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.configuration.test.util.GroupConfigurationTemporarySwapper;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.servlet.taglib.DynamicInclude;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Christian Moura
 */
@RunWith(Arquillian.class)
public class GlobalPrivacyControlBottomJSDynamicIncludeTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testInclude() throws Exception {
		_assertDisabled(_createMockHttpServletRequest(false, "1"));

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						CookiesPreferenceHandlingConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).put(
							"globalPrivacyControlEnabled", false
						).build())) {

			_assertDisabled(_createMockHttpServletRequest(false, "1"));
		}

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						CookiesPreferenceHandlingConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).put(
							"globalPrivacyControlEnabled", true
						).build())) {

			_assertSignalActive(
				false, _createMockHttpServletRequest(false, "0"));
			_assertSignalActive(
				false, _createMockHttpServletRequest(false, "0, 1"));
			_assertSignalActive(
				false, _createMockHttpServletRequest(false, "true"));
			_assertSignalActive(
				false, _createMockHttpServletRequest(false, null));
			_assertSignalActive(
				true, _createMockHttpServletRequest(false, " 1 "));

			MockHttpServletRequest mockHttpServletRequest =
				_createMockHttpServletRequest(false, "0");

			mockHttpServletRequest.addHeader("Sec-GPC", "1");

			_assertSignalActive(true, mockHttpServletRequest);

			_assertSignalActive(true, _createMockHttpServletRequest(true, "1"));
		}

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						CookiesPreferenceHandlingConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).put(
							"globalPrivacyControlEnabled", false
						).build());
			GroupConfigurationTemporarySwapper
				groupConfigurationTemporarySwapper =
					new GroupConfigurationTemporarySwapper(
						_group.getGroupId(),
						CookiesPreferenceHandlingConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).put(
							"globalPrivacyControlEnabled", true
						).build())) {

			_assertSignalActive(true, _createMockHttpServletRequest(true, "1"));
		}

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						CookiesPreferenceHandlingConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).put(
							"globalPrivacyControlEnabled", true
						).build());
			GroupConfigurationTemporarySwapper
				groupConfigurationTemporarySwapper =
					new GroupConfigurationTemporarySwapper(
						_group.getGroupId(),
						CookiesPreferenceHandlingConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).put(
							"globalPrivacyControlEnabled", false
						).build())) {

			_assertDisabled(_createMockHttpServletRequest(true, "1"));
		}
	}

	private void _assertDisabled(MockHttpServletRequest mockHttpServletRequest)
		throws Exception {

		Assert.assertEquals(StringPool.BLANK, _include(mockHttpServletRequest));
	}

	private void _assertSignalActive(
			boolean expectedSignalActive,
			MockHttpServletRequest mockHttpServletRequest)
		throws Exception {

		String content = _include(mockHttpServletRequest);

		Assert.assertTrue(
			content.contains(
				"initGlobalPrivacyControl(" + expectedSignalActive + ");"));
	}

	private MockHttpServletRequest _createMockHttpServletRequest(
			boolean includeLayout, String secGPCHeader)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		if (secGPCHeader != null) {
			mockHttpServletRequest.addHeader("Sec-GPC", secGPCHeader);
		}

		mockHttpServletRequest.setAttribute(
			WebKeys.COMPANY_ID, TestPropsValues.getCompanyId());

		if (includeLayout) {
			if (_group == null) {
				_group = GroupTestUtil.addGroup();

				_layout = LayoutTestUtil.addTypePortletLayout(_group);
			}

			mockHttpServletRequest.setAttribute(WebKeys.LAYOUT, _layout);
		}

		return mockHttpServletRequest;
	}

	private String _include(MockHttpServletRequest mockHttpServletRequest)
		throws Exception {

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_dynamicInclude.include(
			mockHttpServletRequest, mockHttpServletResponse, StringPool.BLANK);

		return mockHttpServletResponse.getContentAsString();
	}

	@Inject(
		filter = "component.name=com.liferay.cookies.banner.web.internal.servlet.taglib.GlobalPrivacyControlBottomJSDynamicInclude"
	)
	private DynamicInclude _dynamicInclude;

	@DeleteAfterTestRun
	private Group _group;

	private Layout _layout;

}