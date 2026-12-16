/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.service.builder.test.model;

import com.liferay.petra.sql.dsl.Column;
import com.liferay.petra.sql.dsl.base.BaseTable;

import java.sql.Types;

/**
 * The table class for the &quot;ToStringMaskedEntry&quot; database table.
 *
 * @author Brian Wing Shun Chan
 * @see ToStringMaskedEntry
 * @generated
 */
public class ToStringMaskedEntryTable
	extends BaseTable<ToStringMaskedEntryTable> {

	public static final ToStringMaskedEntryTable INSTANCE =
		new ToStringMaskedEntryTable();

	public final Column<ToStringMaskedEntryTable, Long> toStringMaskedEntryId =
		createColumn(
			"toStringMaskedEntryId", Long.class, Types.BIGINT,
			Column.FLAG_PRIMARY);
	public final Column<ToStringMaskedEntryTable, String> toStringMaskedColumn =
		createColumn(
			"toStringMaskedColumn", String.class, Types.VARCHAR,
			Column.FLAG_DEFAULT);
	public final Column<ToStringMaskedEntryTable, String>
		toStringUnmaskedColumn = createColumn(
			"toStringUnmaskedColumn", String.class, Types.VARCHAR,
			Column.FLAG_DEFAULT);

	private ToStringMaskedEntryTable() {
		super("ToStringMaskedEntry", ToStringMaskedEntryTable::new);
	}

}
// LIFERAY-SERVICE-BUILDER-HASH:-1417140433