/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.odata.filter.expression;

/**
 * Represents a lambda variable expression in the expression tree
 *
 * @author Rubén Pulido
 * @review
 */
public class LambdaVariableExpression implements Expression {

	public LambdaVariableExpression(String variable) {
		_variable = variable;
	}

	@Override
	public <T> T accept(ExpressionVisitor<T> expressionVisitor)
		throws ExpressionVisitException {

		return expressionVisitor.visitLambdaVariableExpression(this);
	}

	/**
	 * Returns the name of the lambda variable
	 *
	 * @return The name of the lambda variable
	 * @review
	 */
	public String getVariableName() {
		return _variable;
	}

	@Override
	public String toString() {
		return _variable;
	}

	private final String _variable;

}