/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.internal.renderer;

import com.liferay.info.item.ClassPKInfoItemIdentifier;
import com.liferay.info.item.InfoItemIdentifier;
import com.liferay.info.item.InfoItemReference;
import com.liferay.layout.markdown.converter.LayoutMarkdownConverter;
import com.liferay.layout.markdown.renderer.MarkdownRenderer;
import com.liferay.layout.renderer.LayoutPreviewRenderer;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Balázs Sáfrány-Kovalik
 */
@Component(service = MarkdownRenderer.class)
public class LayoutMarkdownRenderer implements MarkdownRenderer {

	@Override
	public String render(InfoItemReference infoItemReference, Locale locale)
		throws Exception {

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setProductionModeWithSafeCloseable()) {

			long classPK = _getClassPK(infoItemReference);

			return _layoutMarkdownConverter.convert(
				_layoutPreviewRenderer.renderContent(
					_layoutLocalService.getLayout(classPK), locale,
					_segmentsExperienceLocalService.
						fetchDefaultSegmentsExperienceId(classPK)));
		}
	}

	private long _getClassPK(InfoItemReference infoItemReference) {
		InfoItemIdentifier infoItemIdentifier =
			infoItemReference.getInfoItemIdentifier();

		if (!(infoItemIdentifier instanceof ClassPKInfoItemIdentifier)) {
			throw new IllegalArgumentException(
				"Unsupported info item identifier " + infoItemIdentifier);
		}

		ClassPKInfoItemIdentifier classPKInfoItemIdentifier =
			(ClassPKInfoItemIdentifier)infoItemIdentifier;

		return classPKInfoItemIdentifier.getClassPK();
	}

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutMarkdownConverter _layoutMarkdownConverter;

	@Reference
	private LayoutPreviewRenderer _layoutPreviewRenderer;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}