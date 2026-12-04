/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.model;

import com.liferay.portal.kernel.annotation.ImplementationClassName;
import com.liferay.portal.kernel.model.PersistedModel;
import com.liferay.portal.kernel.util.Accessor;

import org.osgi.annotation.versioning.ProviderType;

/**
 * The extended model interface for the LayoutSEOStructuredData service. Represents a row in the &quot;LayoutSEOStructuredData&quot; database table, with each column mapped to a property of this class.
 *
 * @author Brian Wing Shun Chan
 * @see LayoutSEOStructuredDataModel
 * @generated
 */
@ImplementationClassName(
	"com.liferay.layout.seo.model.impl.LayoutSEOStructuredDataImpl"
)
@ProviderType
public interface LayoutSEOStructuredData
	extends LayoutSEOStructuredDataModel, PersistedModel {

	/*
	 * NOTE FOR DEVELOPERS:
	 *
	 * Never modify this interface directly. Add methods to <code>com.liferay.layout.seo.model.impl.LayoutSEOStructuredDataImpl</code> and rerun ServiceBuilder to automatically copy the method declarations to this interface.
	 */
	public static final Accessor<LayoutSEOStructuredData, Long>
		LAYOUT_SEO_STRUCTURED_DATA_ID_ACCESSOR =
			new Accessor<LayoutSEOStructuredData, Long>() {

				@Override
				public Long get(
					LayoutSEOStructuredData layoutSEOStructuredData) {

					return layoutSEOStructuredData.
						getLayoutSEOStructuredDataId();
				}

				@Override
				public Class<Long> getAttributeClass() {
					return Long.class;
				}

				@Override
				public Class<LayoutSEOStructuredData> getTypeClass() {
					return LayoutSEOStructuredData.class;
				}

			};

}
// LIFERAY-SERVICE-BUILDER-HASH:-700015261