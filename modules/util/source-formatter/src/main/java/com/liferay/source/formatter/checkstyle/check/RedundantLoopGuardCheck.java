/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.checkstyle.check;

import com.liferay.portal.kernel.util.ArrayUtil;

import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;
import com.puppycrawl.tools.checkstyle.utils.TokenUtil;

import java.util.Objects;

/**
 * @author Alan Huang
 */
public class RedundantLoopGuardCheck extends BaseCheck {

	@Override
	public int[] getDefaultTokens() {
		return new int[] {TokenTypes.LITERAL_IF};
	}

	@Override
	protected void doVisitToken(DetailAST detailAST) {
		if (detailAST.findFirstToken(TokenTypes.LITERAL_ELSE) != null) {
			return;
		}

		DetailAST parentDetailAST = detailAST.getParent();

		if (parentDetailAST.getType() != TokenTypes.SLIST) {
			return;
		}

		DetailAST slistDetailAST = detailAST.findFirstToken(TokenTypes.SLIST);

		if ((slistDetailAST == null) || (slistDetailAST.getChildCount() != 2)) {
			return;
		}

		DetailAST firstChildDetailAST = slistDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() == TokenTypes.LITERAL_FOR) {
			_checkLoopGuard(detailAST, firstChildDetailAST, false);

			return;
		}

		DetailAST nextSiblingDetailAST = detailAST.getNextSibling();

		if ((nextSiblingDetailAST.getType() != TokenTypes.LITERAL_FOR) ||
			!TokenUtil.isOfType(
				firstChildDetailAST, TokenTypes.LITERAL_CONTINUE,
				TokenTypes.LITERAL_RETURN) ||
			(firstChildDetailAST.getChildCount() != 1) ||
			(getHiddenBefore(firstChildDetailAST) != null)) {

			return;
		}

		DetailAST blockOwnerDetailAST = _getBlockOwnerDetailAST(
			nextSiblingDetailAST);

		if (blockOwnerDetailAST == null) {
			return;
		}

		if (firstChildDetailAST.getType() == TokenTypes.LITERAL_CONTINUE) {
			if (!TokenUtil.isOfType(
					blockOwnerDetailAST, TokenTypes.LITERAL_DO,
					TokenTypes.LITERAL_FOR, TokenTypes.LITERAL_WHILE)) {

				return;
			}
		}
		else if (!TokenUtil.isOfType(
					blockOwnerDetailAST, TokenTypes.CTOR_DEF, TokenTypes.LAMBDA,
					TokenTypes.METHOD_DEF)) {

			return;
		}

		_checkLoopGuard(detailAST, nextSiblingDetailAST, true);
	}

	private void _checkLoopGuard(
		DetailAST literalIfDetailAST, DetailAST literalForDetailAST,
		boolean empty) {

		String variableName = _getEmptyCheckVariableName(
			literalIfDetailAST.findFirstToken(TokenTypes.EXPR), empty);

		if ((variableName != null) &&
			variableName.equals(_getLoopVariableName(literalForDetailAST))) {

			log(literalIfDetailAST, _MSG_REDUNDANT_LOOP_GUARD, variableName);
		}
	}

	private DetailAST _getBlockOwnerDetailAST(DetailAST detailAST) {
		while (true) {
			DetailAST nextSiblingDetailAST = detailAST.getNextSibling();

			if ((nextSiblingDetailAST == null) ||
				(nextSiblingDetailAST.getType() != TokenTypes.RCURLY)) {

				return null;
			}

			DetailAST slistDetailAST = detailAST.getParent();

			DetailAST parentDetailAST = slistDetailAST.getParent();

			if (TokenUtil.isOfType(
					parentDetailAST, TokenTypes.CTOR_DEF, TokenTypes.LAMBDA,
					TokenTypes.LITERAL_DO, TokenTypes.LITERAL_FOR,
					TokenTypes.LITERAL_WHILE, TokenTypes.METHOD_DEF)) {

				return parentDetailAST;
			}

			if (TokenUtil.isOfType(
					parentDetailAST, TokenTypes.LITERAL_CATCH,
					TokenTypes.LITERAL_ELSE)) {

				parentDetailAST = parentDetailAST.getParent();
			}
			else if (!TokenUtil.isOfType(
						parentDetailAST, TokenTypes.LITERAL_IF,
						TokenTypes.LITERAL_TRY)) {

				return null;
			}

			while (true) {
				DetailAST grandparentDetailAST = parentDetailAST.getParent();

				if (grandparentDetailAST.getType() != TokenTypes.LITERAL_ELSE) {
					break;
				}

				parentDetailAST = grandparentDetailAST.getParent();
			}

			detailAST = parentDetailAST;
		}
	}

	private String _getEmptyCheckVariableName(
		DetailAST exprDetailAST, boolean empty) {

		DetailAST firstChildDetailAST = exprDetailAST.getFirstChild();

		if (empty) {
			if (firstChildDetailAST.getType() == TokenTypes.METHOD_CALL) {
				return _getVariableName(firstChildDetailAST, "isEmpty");
			}

			if (firstChildDetailAST.getType() != TokenTypes.EQUAL) {
				return null;
			}
		}
		else {
			if (firstChildDetailAST.getType() == TokenTypes.LNOT) {
				return _getVariableName(
					firstChildDetailAST.getFirstChild(), "isEmpty");
			}

			if (!TokenUtil.isOfType(
					firstChildDetailAST, TokenTypes.GT, TokenTypes.NOT_EQUAL)) {

				return null;
			}
		}

		DetailAST lastChildDetailAST = firstChildDetailAST.getLastChild();

		if ((lastChildDetailAST.getType() != TokenTypes.NUM_INT) ||
			!Objects.equals(lastChildDetailAST.getText(), "0")) {

			return null;
		}

		return _getSizeVariableName(firstChildDetailAST.getFirstChild());
	}

	private String _getLoopVariableName(DetailAST literalForDetailAST) {
		DetailAST forEachClauseDetailAST = literalForDetailAST.findFirstToken(
			TokenTypes.FOR_EACH_CLAUSE);

		if (forEachClauseDetailAST == null) {
			return null;
		}

		DetailAST exprDetailAST = forEachClauseDetailAST.findFirstToken(
			TokenTypes.EXPR);

		DetailAST firstChildDetailAST = exprDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() == TokenTypes.IDENT) {
			return firstChildDetailAST.getText();
		}

		return _getVariableName(
			firstChildDetailAST, "entrySet", "keySet", "values");
	}

	private String _getSizeVariableName(DetailAST detailAST) {
		if (detailAST.getType() == TokenTypes.METHOD_CALL) {
			return _getVariableName(detailAST, "size");
		}

		if (detailAST.getType() != TokenTypes.DOT) {
			return null;
		}

		DetailAST fieldNameDetailAST = detailAST.getLastChild();
		DetailAST variableNameDetailAST = detailAST.getFirstChild();

		if (!Objects.equals(fieldNameDetailAST.getText(), "length") ||
			(variableNameDetailAST.getType() != TokenTypes.IDENT)) {

			return null;
		}

		return variableNameDetailAST.getText();
	}

	private String _getVariableName(
		DetailAST detailAST, String... methodNames) {

		if (detailAST.getType() != TokenTypes.METHOD_CALL) {
			return null;
		}

		DetailAST elistDetailAST = detailAST.findFirstToken(TokenTypes.ELIST);

		if (elistDetailAST.getChildCount() != 0) {
			return null;
		}

		DetailAST dotDetailAST = detailAST.findFirstToken(TokenTypes.DOT);

		if (dotDetailAST == null) {
			return null;
		}

		DetailAST methodNameDetailAST = dotDetailAST.getLastChild();
		DetailAST variableNameDetailAST = dotDetailAST.getFirstChild();

		if (!ArrayUtil.contains(methodNames, methodNameDetailAST.getText()) ||
			(variableNameDetailAST.getType() != TokenTypes.IDENT)) {

			return null;
		}

		return variableNameDetailAST.getText();
	}

	private static final String _MSG_REDUNDANT_LOOP_GUARD =
		"loop.guard.redundant";

}