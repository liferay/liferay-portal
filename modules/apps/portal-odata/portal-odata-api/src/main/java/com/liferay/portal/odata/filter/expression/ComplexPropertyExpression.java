/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.odata.filter.expression;

import com.liferay.petra.string.StringBundler;

/**
 * Models a complex {@code PropertyExpression}.
 *
 * @author Rubén Pulido
 * @review
 */
public class ComplexPropertyExpression implements PropertyExpression {

	public ComplexPropertyExpression(
		String name, PropertyExpression propertyExpression) {

		_name = name;
		_propertyExpression = propertyExpression;
	}

	@Override
	public <T> T accept(ExpressionVisitor<T> expressionVisitor)
		throws ExpressionVisitException {

		return expressionVisitor.visitComplexPropertyExpression(this);
	}

	@Override
	public String getName() {
		return _name;
	}

	/**
	 * Gets the primitive property expression.
	 *
	 * @return the primitive property expression
	 */
	public PropertyExpression getPropertyExpression() {
		return _propertyExpression;
	}

	@Override
	public String toString() {
		return StringBundler.concat(_name, "/", _propertyExpression);
	}

	private final String _name;
	private final PropertyExpression _propertyExpression;

}