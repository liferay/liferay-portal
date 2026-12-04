/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.adaptive.media.blogs.web.fragment.internal.content.transformer;

import com.liferay.adaptive.media.content.transformer.ContentTransformerHandler;
import com.liferay.portal.kernel.module.service.Snapshot;

/**
 * @author Alejandro Tardín
 */
public class ContentTransformerUtil {

	public static ContentTransformerHandler getContentTransformerHandler() {
		return _contentTransformerHandlerSnapshot.get();
	}

	private static final Snapshot<ContentTransformerHandler>
		_contentTransformerHandlerSnapshot = new Snapshot<>(
			ContentTransformerUtil.class, ContentTransformerHandler.class);

}