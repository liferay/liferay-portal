/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.document.conversion.internal;

import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.PortalUtil;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

import java.nio.charset.StandardCharsets;

import java.util.List;
import java.util.Map;

import net.htmlparser.jericho.HTMLElementName;
import net.htmlparser.jericho.OutputDocument;
import net.htmlparser.jericho.Source;
import net.htmlparser.jericho.StartTag;

/**
 * @author Daniel Sanz
 * @author István András Dézsi
 */
public class DocumentHTMLProcessor {

	public InputStream process(InputStream inputStream) throws IOException {
		Source source = new Source(
			new InputStreamReader(inputStream, StandardCharsets.UTF_8));

		OutputDocument outputDocument = new OutputDocument(source);

		List<StartTag> baseStartTags = source.getAllStartTags(
			HTMLElementName.BASE);

		if (baseStartTags.size() == 1) {
			StartTag baseStartTag = baseStartTags.get(0);

			if (PortalUtil.isValidPortalDomain(
					CompanyThreadLocal.getCompanyId(),
					HttpComponentsUtil.getDomain(
						baseStartTag.getAttributeValue("href")))) {

				String imageRequestToken = ImageRequestTokenUtil.createToken(
					PrincipalThreadLocal.getUserId());
				String pathContext = PortalUtil.getPathContext();

				for (StartTag startTag :
						source.getAllStartTags(HTMLElementName.IMG)) {

					Map<String, String> attributes = outputDocument.replace(
						startTag.getAttributes(), true);

					String src = attributes.get("src");

					if ((src == null) ||
						(!src.startsWith(
							pathContext + "/c/wiki/get_page_attachment?") &&
						 !src.startsWith(pathContext + "/documents/") &&
						 !src.startsWith(pathContext + "/image/"))) {

						continue;
					}

					if (src.indexOf(CharPool.QUESTION) == -1) {
						src += StringPool.QUESTION;
					}
					else {
						src += StringPool.AMPERSAND;
					}

					attributes.put(
						"src", src + "auth_token=" + imageRequestToken);
				}
			}
		}

		String html = outputDocument.toString();

		return new UnsyncByteArrayInputStream(
			html.getBytes(StandardCharsets.UTF_8));
	}

}