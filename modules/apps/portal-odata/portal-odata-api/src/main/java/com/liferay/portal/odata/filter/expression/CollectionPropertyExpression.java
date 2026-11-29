/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.odata.filter.expression;

import com.liferay.petra.string.StringBundler;

/**
 * Models a collection {@code PropertyExpression}.
 *
 * @author Rubén Pulido
 * @review
 */
public class CollectionPropertyExpression implements PropertyExpression {

	public CollectionPropertyExpression(
		LambdaFunctionExpression lambdaFunctionExpression,
		PropertyExpression propertyExpression) {

		_lambdaFunctionExpression = lambdaFunctionExpression;
		_propertyExpression = propertyExpression;
	}

	@Override
	public <T> T accept(ExpressionVisitor<T> expressionVisitor)
		throws ExpressionVisitException {

		return expressionVisitor.visitCollectionPropertyExpression(this);
	}

	/**
	 * Gets the lambda function expression.
	 *
	 * @return the lambda function expression
	 * @review
	 */
	public LambdaFunctionExpression getLambdaFunctionExpression() {
		return _lambdaFunctionExpression;
	}

	@Override
	public String getName() {
		return _propertyExpression.getName();
	}

	/**
	 * Gets the property expression.
	 *
	 * @return the property expression
	 * @review
	 */
	public PropertyExpression getPropertyExpression() {
		return _propertyExpression;
	}

	@Override
	public String toString() {
		String string = _propertyExpression.toString();

		return StringBundler.concat(string, "/", _lambdaFunctionExpression);
	}

	private final LambdaFunctionExpression _lambdaFunctionExpression;
	private final PropertyExpression _propertyExpression;

}