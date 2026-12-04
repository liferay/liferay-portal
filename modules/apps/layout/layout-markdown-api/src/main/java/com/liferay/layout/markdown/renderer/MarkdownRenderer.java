/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.renderer;

import com.liferay.info.item.InfoItemReference;

import java.util.Locale;

/**
 * @author Balázs Sáfrány-Kovalik
 */
public interface MarkdownRenderer {

	public String render(InfoItemReference infoItemReference, Locale locale)
		throws Exception;

}