/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.odata.filter.expression;

import com.liferay.petra.string.StringBundler;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a list expression node in the expression tree.
 *
 * @author Cristina González
 * @review
 */
public class ListExpression implements Expression {

	public ListExpression(
		Expression leftOperationExpression, Operation operation,
		List<Expression> rightOperationExpressions) {

		_leftOperationExpression = leftOperationExpression;
		_operation = operation;
		_rightOperationExpressions = rightOperationExpressions;
	}

	@Override
	public <T> T accept(ExpressionVisitor<T> expressionVisitor)
		throws ExpressionVisitException {

		List<T> visitedRightOperationExpressions = new ArrayList<>();

		for (Expression rightOperationExpression : _rightOperationExpressions) {
			visitedRightOperationExpressions.add(
				rightOperationExpression.accept(expressionVisitor));
		}

		return expressionVisitor.visitListExpressionOperation(
			_operation, _leftOperationExpression.accept(expressionVisitor),
			visitedRightOperationExpressions);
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
	 * Returns the list expression's operation.
	 *
	 * @return the operation of the list Expression
	 * @review
	 */
	public Operation getOperation() {
		return _operation;
	}

	/**
	 * Returns a list of the right {@link Expression} operations.
	 *
	 * @return the expression list
	 * @review
	 */
	public List<Expression> getRightOperationExpressions() {
		return _rightOperationExpressions;
	}

	@Override
	public String toString() {
		return StringBundler.concat(
			"{", _leftOperationExpression, " ", _operation.name(), " ",
			_rightOperationExpressions, '}');
	}

	public static enum Operation {

		IN

	}

	private final Expression _leftOperationExpression;
	private final Operation _operation;
	private final List<Expression> _rightOperationExpressions;

}