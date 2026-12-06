/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.util;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.BaseModel;

import java.util.Date;
import java.util.Map;
import java.util.function.Function;

/**
 * @author Brian Wing Shun Chan
 */
public class OrderByComparatorFactoryUtil {

	public static <T extends BaseModel<T>> OrderByComparator<T> create(
		String tableName, Object... columns) {

		if ((columns.length == 0) || ((columns.length % 2) != 0)) {
			throw new IllegalArgumentException(
				"Columns length is not an even number");
		}

		return new DefaultOrderByComparator<>(tableName, columns);
	}

	protected static class DefaultOrderByComparator<T extends BaseModel<T>>
		extends OrderByComparator<T> {

		@Override
		public int compare(T object1, T object2) {
			Map<String, Function<T, Object>> attributeGetterFunctions =
				object1.getAttributeGetterFunctions();

			for (int i = 0; i < _columns.length; i += 2) {
				Function<T, Object> attributeGetterFunction =
					attributeGetterFunctions.get(String.valueOf(_columns[i]));

				Object columnValue1 = attributeGetterFunction.apply(object1);
				Object columnValue2 = attributeGetterFunction.apply(object2);

				int value = 0;

				if ((columnValue1 instanceof Date) ||
					(columnValue2 instanceof Date)) {

					value = DateUtil.compareTo(
						(Date)columnValue1, (Date)columnValue2);
				}
				else if (columnValue1 instanceof Comparable<?>) {
					Comparable<Object> columnValueComparable1 =
						(Comparable<Object>)columnValue1;

					value = columnValueComparable1.compareTo(columnValue2);
				}

				if (value == 0) {
					continue;
				}

				boolean columnAscending = Boolean.valueOf(
					String.valueOf(_columns[i + 1]));

				if (columnAscending) {
					return value;
				}

				return -value;
			}

			return 0;
		}

		@Override
		public String getOrderBy() {
			StringBundler sb = new StringBundler((5 * _columns.length) - 1);

			for (int i = 0; i < _columns.length; i += 2) {
				if (i != 0) {
					sb.append(StringPool.COMMA);
				}

				sb.append(_tableName);
				sb.append(StringPool.PERIOD);

				String columnName = String.valueOf(_columns[i]);
				boolean columnAscending = Boolean.valueOf(
					String.valueOf(_columns[i + 1]));

				sb.append(columnName);

				if (columnAscending) {
					sb.append(_ORDER_BY_ASC);
				}
				else {
					sb.append(_ORDER_BY_DESC);
				}
			}

			return sb.toString();
		}

		@Override
		public boolean isAscending(String field) {
			String orderBy = getOrderBy();

			if (orderBy == null) {
				return false;
			}

			int x = orderBy.indexOf(
				StringPool.PERIOD + field + StringPool.SPACE);

			if (x == -1) {
				return false;
			}

			int y = orderBy.indexOf(_ORDER_BY_ASC, x);

			if (y == -1) {
				return false;
			}

			int z = orderBy.indexOf(_ORDER_BY_DESC, x);

			if ((z >= 0) && (z < y)) {
				return false;
			}

			return true;
		}

		private DefaultOrderByComparator(String tableName, Object... columns) {
			_tableName = tableName;
			_columns = columns;
		}

		private static final String _ORDER_BY_ASC = " ASC";

		private static final String _ORDER_BY_DESC = " DESC";

		private final Object[] _columns;
		private final String _tableName;

	}

}