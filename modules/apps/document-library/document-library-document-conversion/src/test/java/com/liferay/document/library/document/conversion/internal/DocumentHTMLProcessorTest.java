/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.document.conversion.internal;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import java.nio.charset.StandardCharsets;

import net.htmlparser.jericho.HTMLElementName;
import net.htmlparser.jericho.Source;
import net.htmlparser.jericho.StartTag;

import org.apache.commons.io.IOUtils;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Sergio González
 */
public class DocumentHTMLProcessorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		Mockito.when(
			ImageRequestTokenUtil.createToken(Mockito.anyLong())
		).thenReturn(
			"authtoken"
		);

		PortalUtil portalUtil = new PortalUtil();

		Mockito.when(
			_portal.isValidPortalDomain(
				Mockito.anyLong(), Mockito.eq("localhost"))
		).thenReturn(
			true
		);

		Mockito.when(
			_portal.getPathContext()
		).thenReturn(
			""
		);

		portalUtil.setPortal(_portal);
	}

	@After
	public void tearDown() {
		_imageRequestTokenUtilMockedStatic.close();
	}

	@Test
	public void testProcess() throws Exception {
		_testProcess(
			"//example.com/documents/1/2/a",
			_BASE_HTML + "<img src=\"//example.com/documents/1/2/a\">");
		_testProcess(
			"/c/wiki/get_page_attachment?p_l_id=1&auth_token=authtoken",
			_BASE_HTML + "<img src=\"/c/wiki/get_page_attachment?p_l_id=1\">");
		_testProcess(
			"/documents/1/2/a",
			"<base href=\"http://example.com\">" + _BASE_HTML +
				"<img src=\"/documents/1/2/a\">");
		_testProcess(
			"/documents/1/2/a",
			"<base href=\"http://example.com\"><img src=\"/documents/1/2/a\">");
		_testProcess("/documents/1/2/a", "<img src=\"/documents/1/2/a\">");
		_testProcess(
			"/documents/1/2/a?auth_token=authtoken",
			_BASE_HTML + "<img src=\"/documents/1/2/a\">");
		_testProcess(
			"/documents/1/2/a?auth_token=authtoken",
			_BASE_HTML +
				"<img src=\"http://example.com/a\" src=\"/documents/1/2/a\">");
		_testProcess(
			"/image/image_gallery?uuid=1&t=2&auth_token=authtoken",
			_BASE_HTML + "<img src=\"/image/image_gallery?uuid=1&t=2\">");
		_testProcess("/o/a.png", _BASE_HTML + "<img src=\"/o/a.png\">");
		_testProcess(
			"http://example.com/?src=\"/documents/1/2/a\"",
			_BASE_HTML +
				"<img src='http://example.com/?src=\"/documents/1/2/a\"'>");
		_testProcess(
			"http://example.com/?src=\"/documents/1/2/a\"",
			_BASE_HTML +
				"<img src=http://example.com/?src=\"/documents/1/2/a\">");
		_testProcess(
			"http://example.com/a",
			_BASE_HTML +
				"<img src=\"/documents/1/2/a\" src=\"http://example.com/a\">");
		_testProcess(
			"http://example.com/c/wiki/get_page_attachment",
			_BASE_HTML +
				"<img src=\"http://example.com/c/wiki/get_page_attachment\">");

		// Path context

		Mockito.when(
			_portal.getPathContext()
		).thenReturn(
			"/context"
		);

		_testProcess(
			"/context/documents/1/2/a?auth_token=authtoken",
			_BASE_HTML + "<img src=\"/context/documents/1/2/a\">");
		_testProcess(
			"/documents/1/2/a", _BASE_HTML + "<img src=\"/documents/1/2/a\">");

		// Document

		String html = StringBundler.concat(
			"<html><head>", _BASE_HTML,
			"<title>a</title></head><body><p>\u00e1</p><img alt=\"c\" src=\"",
			"/context/documents/1/2/a\"/></body></html>");

		DocumentHTMLProcessor documentHTMLProcessor =
			new DocumentHTMLProcessor();

		InputStream inputStream = documentHTMLProcessor.process(
			new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)));

		Assert.assertEquals(
			StringBundler.concat(
				"<html><head>", _BASE_HTML, "<title>a</title></head><body><p>",
				"\u00e1</p><img alt=\"c\" src=\"/context/documents/1/2/a?",
				"auth_token=authtoken\"/></body></html>"),
			IOUtils.toString(inputStream, StandardCharsets.UTF_8));
	}

	private void _testProcess(String expectedSrc, String html)
		throws Exception {

		DocumentHTMLProcessor documentHTMLProcessor =
			new DocumentHTMLProcessor();

		Source source = new Source(
			IOUtils.toString(
				documentHTMLProcessor.process(
					new ByteArrayInputStream(
						html.getBytes(StandardCharsets.UTF_8))),
				StandardCharsets.UTF_8));

		StartTag startTag = source.getFirstStartTag(HTMLElementName.IMG);

		Assert.assertEquals(expectedSrc, startTag.getAttributeValue("src"));
	}

	private static final String _BASE_HTML = "<base href=\"http://localhost\">";

	private final MockedStatic<ImageRequestTokenUtil>
		_imageRequestTokenUtilMockedStatic = Mockito.mockStatic(
			ImageRequestTokenUtil.class);
	private final Portal _portal = Mockito.mock(Portal.class);

}