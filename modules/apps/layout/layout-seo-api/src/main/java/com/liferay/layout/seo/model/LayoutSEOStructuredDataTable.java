/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.model;

import com.liferay.petra.sql.dsl.Column;
import com.liferay.petra.sql.dsl.base.BaseTable;

import java.sql.Clob;
import java.sql.Types;

import java.util.Date;

/**
 * The table class for the &quot;LayoutSEOStructuredData&quot; database table.
 *
 * @author Brian Wing Shun Chan
 * @see LayoutSEOStructuredData
 * @generated
 */
public class LayoutSEOStructuredDataTable
	extends BaseTable<LayoutSEOStructuredDataTable> {

	public static final LayoutSEOStructuredDataTable INSTANCE =
		new LayoutSEOStructuredDataTable();

	public final Column<LayoutSEOStructuredDataTable, Long> mvccVersion =
		createColumn(
			"mvccVersion", Long.class, Types.BIGINT, Column.FLAG_NULLITY);
	public final Column<LayoutSEOStructuredDataTable, Long> ctCollectionId =
		createColumn(
			"ctCollectionId", Long.class, Types.BIGINT, Column.FLAG_PRIMARY);
	public final Column<LayoutSEOStructuredDataTable, Long>
		layoutSEOStructuredDataId = createColumn(
			"layoutSEOStructuredDataId", Long.class, Types.BIGINT,
			Column.FLAG_PRIMARY);
	public final Column<LayoutSEOStructuredDataTable, Long> groupId =
		createColumn("groupId", Long.class, Types.BIGINT, Column.FLAG_DEFAULT);
	public final Column<LayoutSEOStructuredDataTable, Long> companyId =
		createColumn(
			"companyId", Long.class, Types.BIGINT, Column.FLAG_DEFAULT);
	public final Column<LayoutSEOStructuredDataTable, Long> userId =
		createColumn("userId", Long.class, Types.BIGINT, Column.FLAG_DEFAULT);
	public final Column<LayoutSEOStructuredDataTable, String> userName =
		createColumn(
			"userName", String.class, Types.VARCHAR, Column.FLAG_DEFAULT);
	public final Column<LayoutSEOStructuredDataTable, Date> createDate =
		createColumn(
			"createDate", Date.class, Types.TIMESTAMP, Column.FLAG_DEFAULT);
	public final Column<LayoutSEOStructuredDataTable, Date> modifiedDate =
		createColumn(
			"modifiedDate", Date.class, Types.TIMESTAMP, Column.FLAG_DEFAULT);
	public final Column<LayoutSEOStructuredDataTable, Long> classNameId =
		createColumn(
			"classNameId", Long.class, Types.BIGINT, Column.FLAG_DEFAULT);
	public final Column<LayoutSEOStructuredDataTable, Long> classPK =
		createColumn("classPK", Long.class, Types.BIGINT, Column.FLAG_DEFAULT);
	public final Column<LayoutSEOStructuredDataTable, Clob> data = createColumn(
		"data_", Clob.class, Types.CLOB, Column.FLAG_DEFAULT);

	private LayoutSEOStructuredDataTable() {
		super("LayoutSEOStructuredData", LayoutSEOStructuredDataTable::new);
	}

}
// LIFERAY-SERVICE-BUILDER-HASH:-1122080626