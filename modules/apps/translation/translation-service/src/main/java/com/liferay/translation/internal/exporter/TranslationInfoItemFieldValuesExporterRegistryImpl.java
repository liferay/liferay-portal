/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.translation.internal.exporter;

import com.liferay.translation.exporter.TranslationInfoItemFieldValuesExporter;
import com.liferay.translation.exporter.TranslationInfoItemFieldValuesExporterRegistry;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;

/**
 * @author Alejandro Tardín
 */
@Component(service = TranslationInfoItemFieldValuesExporterRegistry.class)
public class TranslationInfoItemFieldValuesExporterRegistryImpl
	implements TranslationInfoItemFieldValuesExporterRegistry {

	@Override
	public TranslationInfoItemFieldValuesExporter
		getTranslationInfoItemFieldValuesExporter(String mimeType) {

		for (TranslationInfoItemFieldValuesExporter
				translationInfoItemFieldValuesExporter :
					_translationInfoItemFieldValuesExporters) {

			if (Objects.equals(
					translationInfoItemFieldValuesExporter.getMimeType(),
					mimeType)) {

				return translationInfoItemFieldValuesExporter;
			}
		}

		return null;
	}

	@Override
	public Collection<TranslationInfoItemFieldValuesExporter>
		getTranslationInfoItemFieldValuesExporters() {

		return _translationInfoItemFieldValuesExporters;
	}

	private final List<TranslationInfoItemFieldValuesExporter>
		_translationInfoItemFieldValuesExporters = List.of(
			new XLIFF12InfoFormTranslationExporter(),
			new XLIFF20InfoFormTranslationExporter());

}