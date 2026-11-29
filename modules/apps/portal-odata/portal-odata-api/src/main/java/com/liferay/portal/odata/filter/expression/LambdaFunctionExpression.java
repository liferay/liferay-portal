/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.odata.filter.expression;

import com.liferay.petra.string.StringBundler;

/**
 * Represents a lambda function expression in the expression tree
 *
 * @author Rubén Pulido
 * @review
 */
public class LambdaFunctionExpression implements Expression {

	public LambdaFunctionExpression(
		Type type, String variableName, Expression expression) {

		_type = type;
		_variableName = variableName;
		_expression = expression;
	}

	@Override
	public <T> T accept(ExpressionVisitor<T> expressionVisitor)
		throws ExpressionVisitException {

		return expressionVisitor.visitLambdaFunctionExpression(
			_type, _variableName, _expression);
	}

	/**
	 * Returns the child expression
	 *
	 * @return The child expression
	 * @review
	 */
	public Expression getExpression() {
		return _expression;
	}

	/**
	 * Returns the type of the lambda function expression
	 *
	 * @return The type
	 * @review
	 */
	public Type getType() {
		return _type;
	}

	/**
	 * @return The name of the lambda variable
	 * @review
	 */
	public String getVariableName() {
		return _variableName;
	}

	@Override
	public String toString() {
		return StringBundler.concat(
			_type, "(", _variableName, " -> ", _expression, ")");
	}

	public static enum Type {

		ANY

	}

	private final Expression _expression;
	private final Type _type;
	private final String _variableName;

}