/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.odata.filter.expression;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;

/**
 * Represents a unary expression node in the expression tree.
 *
 * @author Cristina González
 * @review
 */
public class UnaryExpression implements Expression {

	public UnaryExpression(Expression expression, Operation operation) {
		_expression = expression;
		_operation = operation;
	}

	@Override
	public <T> T accept(ExpressionVisitor<T> expressionVisitor)
		throws ExpressionVisitException {

		return expressionVisitor.visitUnaryExpressionOperation(
			_operation, _expression.accept(expressionVisitor));
	}

	/**
	 * Returns an {@link Expression} subtree of the operation.
	 *
	 * @return Expression sub tree of the operation
	 * @review
	 */
	public Expression getExpression() {
		return _expression;
	}

	/**
	 * Returns the unary expression's operation.
	 *
	 * @return the operation of the unary Expression
	 * @review
	 */
	public Operation getOperation() {
		return _operation;
	}

	@Override
	public String toString() {
		return StringBundler.concat(
			StringPool.OPEN_CURLY_BRACE, _operation.name(),
			StringPool.OPEN_PARENTHESIS, _expression,
			StringPool.CLOSE_PARENTHESIS, StringPool.CLOSE_CURLY_BRACE);
	}

	public static enum Operation {

		NOT

	}

	private final Expression _expression;
	private final Operation _operation;

}