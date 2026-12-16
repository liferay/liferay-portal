/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.service.builder.test.model;

import com.liferay.portal.kernel.annotation.ImplementationClassName;
import com.liferay.portal.kernel.util.Accessor;

import org.osgi.annotation.versioning.ProviderType;

/**
 * The extended model interface for the ToStringMaskedEntry service. Represents a row in the &quot;ToStringMaskedEntry&quot; database table, with each column mapped to a property of this class.
 *
 * @author Brian Wing Shun Chan
 * @see ToStringMaskedEntryModel
 * @generated
 */
@ImplementationClassName(
	"com.liferay.portal.tools.service.builder.test.model.impl.ToStringMaskedEntryImpl"
)
@ProviderType
public interface ToStringMaskedEntry extends ToStringMaskedEntryModel {

	/*
	 * NOTE FOR DEVELOPERS:
	 *
	 * Never modify this interface directly. Add methods to <code>com.liferay.portal.tools.service.builder.test.model.impl.ToStringMaskedEntryImpl</code> and rerun ServiceBuilder to automatically copy the method declarations to this interface.
	 */
	public static final Accessor<ToStringMaskedEntry, Long>
		TO_STRING_MASKED_ENTRY_ID_ACCESSOR =
			new Accessor<ToStringMaskedEntry, Long>() {

				@Override
				public Long get(ToStringMaskedEntry toStringMaskedEntry) {
					return toStringMaskedEntry.getToStringMaskedEntryId();
				}

				@Override
				public Class<Long> getAttributeClass() {
					return Long.class;
				}

				@Override
				public Class<ToStringMaskedEntry> getTypeClass() {
					return ToStringMaskedEntry.class;
				}

			};

}
// LIFERAY-SERVICE-BUILDER-HASH:-420687454