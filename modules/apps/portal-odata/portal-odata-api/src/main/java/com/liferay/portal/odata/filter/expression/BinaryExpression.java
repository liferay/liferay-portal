/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.odata.filter.expression;

import com.liferay.petra.string.StringBundler;

/**
 * Represents a binary expression node in the expression tree.
 *
 * @author Cristina González
 * @review
 */
public class BinaryExpression implements Expression {

	public BinaryExpression(
		Expression leftOperationExpression, Operation operation,
		Expression rightOperationExpression) {

		_leftOperationExpression = leftOperationExpression;
		_operation = operation;
		_rightOperationExpression = rightOperationExpression;
	}

	@Override
	public <T> T accept(ExpressionVisitor<T> expressionVisitor)
		throws ExpressionVisitException {

		return expressionVisitor.visitBinaryExpressionOperation(
			_operation, _leftOperationExpression.accept(expressionVisitor),
			_rightOperationExpression.accept(expressionVisitor));
	}

	/**
	 * Returns an {@link Expression} subtree of the left operation.
	 *
	 * @return Expression sub tree of the left operation
	 * @review
	 */
	public Expression getLeftOperationExpression() {
		return _leftOperationExpression;
	}

	/**
	 * Returns the binary expression's operation.
	 *
	 * @return the operation of the binary Expression
	 * @review
	 */
	public Operation getOperation() {
		return _operation;
	}

	/**
	 * Returns an {@link Expression} subtree of the right operation.
	 *
	 * @return the expression subtree
	 * @review
	 */
	public Expression getRightOperationExpression() {
		return _rightOperationExpression;
	}

	@Override
	public String toString() {
		return StringBundler.concat(
			"{", _leftOperationExpression, " ", _operation.name(), " ",
			_rightOperationExpression, '}');
	}

	public static enum Operation {

		AND, EQ, GE, GT, LE, LT, NE, OR, SUB

	}

	private final Expression _leftOperationExpression;
	private final Operation _operation;
	private final Expression _rightOperationExpression;

}