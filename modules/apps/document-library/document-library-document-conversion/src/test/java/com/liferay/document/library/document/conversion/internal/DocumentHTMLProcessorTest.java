/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.document.conversion.internal;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.FastDateFormatFactoryUtil;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.util.FastDateFormatFactoryImpl;
import com.liferay.portal.util.FileImpl;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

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
		FastDateFormatFactoryUtil fastDateFormatFactoryUtil =
			new FastDateFormatFactoryUtil();

		fastDateFormatFactoryUtil.setFastDateFormatFactory(
			new FastDateFormatFactoryImpl());

		FileUtil fileUtil = new FileUtil();

		fileUtil.setFile(new FileImpl());

		Mockito.when(
			ImageRequestTokenUtil.createToken(Mockito.anyLong())
		).thenReturn(
			"authtoken"
		);
	}

	@After
	public void tearDown() {
		_imageRequestTokenUtilMockedStatic.close();
	}

	@Test
	public void testProcessDocumentURLWithThumbnailParameter()
		throws Exception {

		DocumentHTMLProcessor documentHTMLProcessor =
			new DocumentHTMLProcessor();

		String originalHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body><img src=\"",
			"/documents/29543/100903188/how-long/4e69-b2cc-e6ef21c10?t=1513212",
			"&imageThumbnail=1\"/></body></html>");

		InputStream originalInputStream = new ByteArrayInputStream(
			originalHTML.getBytes());

		InputStream processedInputStream = documentHTMLProcessor.process(
			originalInputStream);

		String processedHTML = IOUtils.toString(processedInputStream, "UTF-8");

		String expectedHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body><img src=\"",
			"/documents/29543/100903188/how-long/4e69-b2cc-e6ef21c10?t=1513212",
			"&imageThumbnail=1&auth_token=authtoken\"/></body></html>");

		Assert.assertEquals(expectedHTML, processedHTML);
	}

	@Test
	public void testProcessImageURLWithThumbnailParameter() throws Exception {
		DocumentHTMLProcessor documentHTMLProcessor =
			new DocumentHTMLProcessor();

		String originalHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body><img src=\"",
			"/image/image_gallery?uuid=f17b2a6b-70ee-4121-ae6e-61c22ff47",
			"&groupId=807138&t=12798459506&imageThumbnail=1\"/></body></html>");

		InputStream originalInputStream = new ByteArrayInputStream(
			originalHTML.getBytes());

		InputStream processedInputStream = documentHTMLProcessor.process(
			originalInputStream);

		String processedHTML = IOUtils.toString(processedInputStream, "UTF-8");

		String expectedHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body><img src=\"",
			"/image/image_gallery?uuid=f17b2a6b-70ee-4121-ae6e-61c22ff47",
			"&groupId=807138&t=12798459506&imageThumbnail=1",
			"&auth_token=authtoken\"/></body></html>");

		Assert.assertEquals(expectedHTML, processedHTML);
	}

	@Test
	public void testProcessImgTagWithAttributesAndSimpleDocumentURL()
		throws Exception {

		DocumentHTMLProcessor documentHTMLProcessor =
			new DocumentHTMLProcessor();

		String originalHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body>",
			"<img class=\"test\" src=\"/documents/29543/100903188/how-long",
			"/4e69-b2cc-e6ef21c10?t=1513212\"/></body></html>");

		InputStream originalInputStream = new ByteArrayInputStream(
			originalHTML.getBytes());

		InputStream processedInputStream = documentHTMLProcessor.process(
			originalInputStream);

		String processedHTML = IOUtils.toString(processedInputStream, "UTF-8");

		String expectedHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body>",
			"<img class=\"test\" src=\"/documents/29543/100903188/how-long",
			"/4e69-b2cc-e6ef21c10?t=1513212&auth_token=authtoken\"/></body>",
			"</html>");

		Assert.assertEquals(expectedHTML, processedHTML);
	}

	@Test
	public void testProcessImgTagWithAttributesAndSimpleImageURL()
		throws Exception {

		DocumentHTMLProcessor documentHTMLProcessor =
			new DocumentHTMLProcessor();

		String originalHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body>",
			"<img class=\"test\" src=\"/image",
			"/image_gallery?uuid=f17b2a6b-70ee-4121-ae6e-61c22ff47",
			"&groupId=807138&t=12798459506\"/></body></html>");

		InputStream originalInputStream = new ByteArrayInputStream(
			originalHTML.getBytes());

		InputStream processedInputStream = documentHTMLProcessor.process(
			originalInputStream);

		String processedHTML = IOUtils.toString(processedInputStream, "UTF-8");

		String expectedHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body>",
			"<img class=\"test\" src=\"/image",
			"/image_gallery?uuid=f17b2a6b-70ee-4121-ae6e-61c22ff47",
			"&groupId=807138&t=12798459506&auth_token=authtoken\"/>",
			"</body></html>");

		Assert.assertEquals(expectedHTML, processedHTML);
	}

	@Test
	public void testProcessImgTagWithAttributesAndSimplePortletFileEntryURL()
		throws Exception {

		DocumentHTMLProcessor documentHTMLProcessor =
			new DocumentHTMLProcessor();

		String originalHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body>",
			"<img class=\"test\" src=\"/documents/portlet_file_entry/10766",
			"/test-title/f17b2a6b-ae6e-61cf\"/></body></html>");

		InputStream originalInputStream = new ByteArrayInputStream(
			originalHTML.getBytes());

		InputStream processedInputStream = documentHTMLProcessor.process(
			originalInputStream);

		String processedHTML = IOUtils.toString(processedInputStream, "UTF-8");

		String expectedHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body>",
			"<img class=\"test\" src=\"/documents/portlet_file_entry/10766",
			"/test-title/f17b2a6b-ae6e-61cf?auth_token=authtoken\"/></body>",
			"</html>");

		Assert.assertEquals(expectedHTML, processedHTML);
	}

	@Test
	public void testProcessImgTagWithSecondSrcAttribute() throws Exception {
		_assertProcessImgTagWithSecondSrcAttribute(
			"/c/wiki/get_page_attachment?p_l_id=1");
		_assertProcessImgTagWithSecondSrcAttribute(
			"/documents/29543/100903188/how-long/4e69-b2cc-e6ef21c10");
		_assertProcessImgTagWithSecondSrcAttribute(
			"/documents/portlet_file_entry/10766/test-title/f17b2a6b");
		_assertProcessImgTagWithSecondSrcAttribute(
			"/image/image_gallery?uuid=f17b2a6b-70ee-4121");
	}

	@Test
	public void testProcessSimpleDocumentURL() throws Exception {
		DocumentHTMLProcessor documentHTMLProcessor =
			new DocumentHTMLProcessor();

		String originalHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body><img src=\"",
			"/documents/29543/100903188/how-long/4e69-b2cc-e6ef21c10?t=1513212",
			"\"/></body></html>");

		InputStream originalInputStream = new ByteArrayInputStream(
			originalHTML.getBytes());

		InputStream processedInputStream = documentHTMLProcessor.process(
			originalInputStream);

		String processedHTML = IOUtils.toString(processedInputStream, "UTF-8");

		String expectedHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body><img src=\"",
			"/documents/29543/100903188/how-long/4e69-b2cc-e6ef21c10?t=1513212",
			"&auth_token=authtoken\"/></body></html>");

		Assert.assertEquals(expectedHTML, processedHTML);
	}

	@Test
	public void testProcessSimpleImageURL() throws Exception {
		DocumentHTMLProcessor documentHTMLProcessor =
			new DocumentHTMLProcessor();

		String originalHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body><img src=\"",
			"/image/image_gallery?uuid=f17b2a6b-70ee-4121-ae6e-61c22ff47",
			"&groupId=807138&t=12798459506\"/></body></html>");

		InputStream originalInputStream = new ByteArrayInputStream(
			originalHTML.getBytes());

		InputStream processedInputStream = documentHTMLProcessor.process(
			originalInputStream);

		String processedHTML = IOUtils.toString(processedInputStream, "UTF-8");

		String expectedHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body><img src=\"",
			"/image/image_gallery?uuid=f17b2a6b-70ee-4121-ae6e-61c22ff47",
			"&groupId=807138&t=12798459506&auth_token=authtoken\"/>",
			"</body></html>");

		Assert.assertEquals(expectedHTML, processedHTML);
	}

	@Test
	public void testProcessSimplePortletFileEntryURL() throws Exception {
		DocumentHTMLProcessor documentHTMLProcessor =
			new DocumentHTMLProcessor();

		String originalHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body><img src=\"",
			"/documents/portlet_file_entry/10766/test-title/f17b2a6b-ae6e-61cf",
			"\"/></body></html>");

		InputStream originalInputStream = new ByteArrayInputStream(
			originalHTML.getBytes());

		InputStream processedInputStream = documentHTMLProcessor.process(
			originalInputStream);

		String processedHTML = IOUtils.toString(processedInputStream, "UTF-8");

		String expectedHTML = StringBundler.concat(
			"<html><head><title>test-title</title></head><body><img src=\"",
			"/documents/portlet_file_entry/10766/test-title/f17b2a6b-ae6e-61cf",
			"?auth_token=authtoken\"/></body></html>");

		Assert.assertEquals(expectedHTML, processedHTML);
	}

	@Test
	public void testProcessWikiPageAttachmentURL() throws Exception {
		_assertProcessWikiPageAttachmentURL("");
		_assertProcessWikiPageAttachmentURL(
			"/" + RandomTestUtil.randomString());
	}

	@Test
	public void testProcessWikiPageAttachmentURLOnAnotherHost()
		throws Exception {

		_assertProcessWikiPageAttachmentURLOnAnotherHost(
			"/&#47;" + RandomTestUtil.randomString());
		_assertProcessWikiPageAttachmentURLOnAnotherHost(
			"//" + RandomTestUtil.randomString());
		_assertProcessWikiPageAttachmentURLOnAnotherHost(
			"/\\" + RandomTestUtil.randomString());
		_assertProcessWikiPageAttachmentURLOnAnotherHost(
			"http://" + RandomTestUtil.randomString() + "/report");
	}

	private void _assertProcessImgTagWithSecondSrcAttribute(String path)
		throws Exception {

		String host = RandomTestUtil.randomString();

		String processedHTML = _process(
			StringBundler.concat(
				"<html><body><img src=\"", path, "\"src=\"http://", host,
				"/chart.png?a=1&b=2\"/></body></html>"));

		Assert.assertTrue(
			processedHTML.contains(
				StringBundler.concat(
					"auth_token=authtoken\"src=\"http://", host,
					"/chart.png?a=1&b=2\"/>")));
	}

	private void _assertProcessWikiPageAttachmentURL(String contextPath)
		throws Exception {

		Assert.assertEquals(
			StringBundler.concat(
				"<html><body><img alt=\"chart\" src=\"", contextPath,
				"/c/wiki/get_page_attachment?p_l_id=1&auth_token=authtoken",
				"&nodeId=2&title=test&fileName=chart.png\" width=\"10\"/>",
				"</body></html>"),
			_process(
				StringBundler.concat(
					"<html><body><img alt=\"chart\" src=\"", contextPath,
					"/c/wiki/get_page_attachment?p_l_id=1&nodeId=2",
					"&title=test&fileName=chart.png\" width=\"10\"/>",
					"</body></html>")));
	}

	private void _assertProcessWikiPageAttachmentURLOnAnotherHost(String prefix)
		throws Exception {

		String html = StringBundler.concat(
			"<html><body><img src=\"", prefix,
			"/c/wiki/get_page_attachment?p_l_id=1&fileName=chart.png\" ",
			"width=\"10\"/></body></html>");

		Assert.assertEquals(html, _process(html));
	}

	private String _process(String html) throws Exception {
		DocumentHTMLProcessor documentHTMLProcessor =
			new DocumentHTMLProcessor();

		InputStream processedInputStream = documentHTMLProcessor.process(
			new ByteArrayInputStream(html.getBytes()));

		return IOUtils.toString(processedInputStream, "UTF-8");
	}

	private final MockedStatic<ImageRequestTokenUtil>
		_imageRequestTokenUtilMockedStatic = Mockito.mockStatic(
			ImageRequestTokenUtil.class);

}