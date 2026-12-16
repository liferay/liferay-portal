/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.taglib.clay.servlet.taglib;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.jsp.JspWriter;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockPageContext;
import org.springframework.mock.web.MockServletContext;

/**
 * @author Brian Wulbern
 */
public class VerticalCardTagTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(Mockito.mock(Language.class));

		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(Mockito.mock(Portal.class));
	}

	@Test
	public void testDoStartTag() throws Exception {
		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		MockPageContext mockPageContext = new MockPageContext(
			new MockServletContext(), new MockHttpServletRequest(),
			mockHttpServletResponse);

		VerticalCardTag verticalCardTag = new VerticalCardTag();

		String imageAlt = RandomTestUtil.randomString() + "<>\"'&";

		verticalCardTag.setImageAlt(imageAlt);

		String imageSrc = StringBundler.concat(
			"/image/journal/article?img_id=", RandomTestUtil.randomString(),
			"&t=", RandomTestUtil.randomString(), "<>\"'");

		verticalCardTag.setImageSrc(imageSrc);

		verticalCardTag.setPageContext(mockPageContext);
		verticalCardTag.setTitle(RandomTestUtil.randomString());

		verticalCardTag.doStartTag();

		JspWriter jspWriter = mockPageContext.getOut();

		jspWriter.flush();

		String content = mockHttpServletResponse.getContentAsString();

		Assert.assertTrue(
			content.contains(
				" alt=\"" + HtmlUtil.escapeAttribute(imageAlt) + "\""));
		Assert.assertTrue(
			content.contains(
				" src=\"" + HtmlUtil.escapeAttribute(imageSrc) + "\""));
		Assert.assertFalse(content.contains("&amp;amp;"));
		Assert.assertTrue(content.contains("&amp;t="));
		Assert.assertFalse(content.contains(imageAlt));
		Assert.assertFalse(content.contains(imageSrc));
	}

}