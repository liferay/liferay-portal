/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.odata.filter.expression;

import com.liferay.portal.kernel.util.Validator;

/**
 * Represents a literal expression node in the expression tree. This expression
 * is not validated by default.
 *
 * @author Cristina González
 * @review
 */
public class LiteralExpression implements Expression {

	public LiteralExpression(String text, Type type) {
		_text = text;
		_type = type;
	}

	@Override
	public <T> T accept(ExpressionVisitor<T> expressionVisitor)
		throws ExpressionVisitException {

		return expressionVisitor.visitLiteralExpression(this);
	}

	/**
	 * Returns the literal expression's text value.
	 *
	 * @return the text value
	 * @review
	 */
	public String getText() {
		return _text;
	}

	/**
	 * Returns the literal expression's type.
	 *
	 * @return the type
	 * @review
	 */
	public Type getType() {
		return _type;
	}

	@Override
	public String toString() {
		if (Validator.isNull(_text)) {
			return "";
		}

		return _text;
	}

	public static enum Type {

		BOOLEAN, DATE, DATE_TIME, DOUBLE, DURATION, INTEGER, NULL, STRING

	}

	private final String _text;
	private final Type _type;

}