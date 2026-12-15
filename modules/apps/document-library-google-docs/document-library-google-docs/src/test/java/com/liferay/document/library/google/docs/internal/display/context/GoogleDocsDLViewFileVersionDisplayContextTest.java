/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.google.docs.internal.display.context;

import com.liferay.document.library.display.context.DLViewFileVersionDisplayContext;
import com.liferay.document.library.google.docs.internal.helper.GoogleDocsMetadataHelper;
import com.liferay.document.library.google.docs.internal.util.constants.GoogleDocsConstants;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.repository.model.FileVersion;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.ResourceBundleUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.PrintWriter;
import java.io.StringWriter;

import java.util.ResourceBundle;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Tejesh Boggavarapu
 */
public class GoogleDocsDLViewFileVersionDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		LanguageUtil languageUtil = new LanguageUtil();

		Language language = Mockito.mock(Language.class);

		Mockito.when(
			language.get(
				Mockito.nullable(ResourceBundle.class),
				Mockito.eq(
					"google-docs-does-not-provide-a-preview-for-this-document"))
		).thenReturn(
			_NO_PREVIEW_MESSAGE
		);

		languageUtil.setLanguage(language);
	}

	@After
	public void tearDown() {
		_resourceBundleUtilMockedStatic.close();
	}

	@Test
	@TestInfo("LPD-119365")
	public void testRenderPreview() throws Exception {
		String id = RandomTestUtil.randomString();

		_testRenderPreview(false, null, false);
		_testRenderPreview(true, "", false);
		_testRenderPreview(true, "//docs.google.com/document/d/" + id, false);
		_testRenderPreview(true, "/document/d/" + id, false);
		_testRenderPreview(
			true, "HTTPS://DOCS.GOOGLE.COM/spreadsheets/d/" + id + "/preview",
			true);
		_testRenderPreview(
			true, "ftp://docs.google.com/document/d/" + id, false);
		_testRenderPreview(
			true, "http://docs.google.com/document/d/" + id, false);
		_testRenderPreview(
			true, "https://docs.google.com.example.com/document/d/" + id,
			false);
		_testRenderPreview(
			true, "https://docs.google.com/document/d/" + id + "/preview",
			true);
		_testRenderPreview(
			true,
			"https://docs.google.com/document/d/" + id + "/preview?a=1&b=2",
			true);
		_testRenderPreview(
			true, "https://docs.google.com/document/d/" + id + "\"", false);
		_testRenderPreview(
			true, "https://docs.google.com@example.com/" + id, false);
		_testRenderPreview(
			true, "https://drive.google.com/file/d/" + id + "/preview", true);
		_testRenderPreview(
			true, "https://example.com/docs.google.com/" + id, false);
		_testRenderPreview(true, "https://google.com/document/d/" + id, false);
	}

	private void _testRenderPreview(
			boolean containsEmbeddableURL, String embeddableURL,
			boolean preview)
		throws Exception {

		GoogleDocsMetadataHelper googleDocsMetadataHelper = Mockito.mock(
			GoogleDocsMetadataHelper.class);

		Mockito.when(
			googleDocsMetadataHelper.containsField(
				GoogleDocsConstants.DDM_FIELD_NAME_EMBEDDABLE_URL)
		).thenReturn(
			containsEmbeddableURL
		);

		Mockito.when(
			googleDocsMetadataHelper.getFieldValue(
				GoogleDocsConstants.DDM_FIELD_NAME_EMBEDDABLE_URL)
		).thenReturn(
			embeddableURL
		);

		HttpServletResponse httpServletResponse = Mockito.mock(
			HttpServletResponse.class);

		StringWriter stringWriter = new StringWriter();

		Mockito.when(
			httpServletResponse.getWriter()
		).thenReturn(
			new PrintWriter(stringWriter)
		);

		HttpServletRequest httpServletRequest = Mockito.mock(
			HttpServletRequest.class);

		GoogleDocsDLViewFileVersionDisplayContext
			googleDocsDLViewFileVersionDisplayContext =
				new GoogleDocsDLViewFileVersionDisplayContext(
					Mockito.mock(DLViewFileVersionDisplayContext.class),
					httpServletRequest, httpServletResponse,
					Mockito.mock(FileVersion.class), googleDocsMetadataHelper);

		googleDocsDLViewFileVersionDisplayContext.renderPreview(
			httpServletRequest, httpServletResponse);

		if (preview) {
			Assert.assertEquals(
				"<iframe frameborder=\"0\" height=\"664px\" src=\"" +
					HtmlUtil.escapeAttribute(embeddableURL) +
						"\" width=\"100%\"></iframe>",
				stringWriter.toString());
		}
		else {
			Assert.assertEquals(
				"<div class=\"alert alert-info\">" + _NO_PREVIEW_MESSAGE +
					"</div>",
				stringWriter.toString());
		}
	}

	private static final String _NO_PREVIEW_MESSAGE =
		RandomTestUtil.randomString();

	private final MockedStatic<ResourceBundleUtil>
		_resourceBundleUtilMockedStatic = Mockito.mockStatic(
			ResourceBundleUtil.class);

}