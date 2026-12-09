/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.taglib.clay.servlet.taglib;

import com.liferay.frontend.taglib.clay.servlet.taglib.util.SelectOption;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;
import java.util.ResourceBundle;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockPageContext;

/**
 * @author Brian Wulbern
 */
public class SelectTagTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-120057")
	public void testDoStartTag() throws Exception {
		LanguageUtil languageUtil = new LanguageUtil();

		Language language = Mockito.mock(Language.class);

		Mockito.when(
			language.get(Mockito.any(ResourceBundle.class), Mockito.anyString())
		).thenAnswer(
			invocation -> invocation.getArgument(1)
		);

		languageUtil.setLanguage(language);

		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(Mockito.mock(Portal.class));

		MockPageContext mockPageContext = new MockPageContext();

		mockPageContext.setAttribute(
			"resourceBundle", Mockito.mock(ResourceBundle.class));

		SelectTag selectTag = new SelectTag();

		selectTag.setLabel("A & B");
		selectTag.setOptions(
			Arrays.asList(
				new SelectOption("C < D", "E \"F\""),
				new SelectOption("G", "g")));
		selectTag.setPageContext(mockPageContext);
		selectTag.setUseNamespace(false);

		selectTag.doStartTag();

		MockHttpServletResponse mockHttpServletResponse =
			(MockHttpServletResponse)mockPageContext.getResponse();

		Assert.assertEquals(
			StringBundler.concat(
				"<div class=\"form-group \"><label>A &amp; B</label><select  ",
				"aria-label=\"A &amp; B\"  class=\"form-control\"><option ",
				"value=\"E &quot;F&quot;\">C &lt; D</option><option ",
				"value=\"g\">G</option></select>"),
			mockHttpServletResponse.getContentAsString());
	}

}