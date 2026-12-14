/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.util;

import com.liferay.portal.kernel.util.StringUtil;

import java.io.Serializable;

/**
 * @author Shinn Lok
 */
public class OrderByField implements Serializable {

	public OrderByField() {
		this(null, (OrderBy)null, false);
	}

	public OrderByField(String fieldName, String orderBy) {
		this(fieldName, orderBy, false);
	}

	public OrderByField(String fieldName, String orderBy, boolean system) {
		this(
			fieldName, OrderBy.valueOf(StringUtil.toLowerCase(orderBy)),
			system);
	}

	public String getFieldName() {
		return _fieldName;
	}

	public OrderBy getOrderBy() {
		return _orderBy;
	}

	public boolean isSystem() {
		return _system;
	}

	public enum OrderBy {

		asc, desc

	}

	private OrderByField(String fieldName, OrderBy orderBy, boolean system) {
		_fieldName = fieldName;
		_orderBy = orderBy;
		_system = system;
	}

	private final String _fieldName;
	private final OrderBy _orderBy;
	private final boolean _system;

}