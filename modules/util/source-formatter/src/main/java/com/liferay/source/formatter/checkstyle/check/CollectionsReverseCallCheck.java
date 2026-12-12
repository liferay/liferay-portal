/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.checkstyle.check;

import com.liferay.source.formatter.check.util.GradleSourceUtil;

import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.FullIdent;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;
import com.puppycrawl.tools.checkstyle.utils.TokenUtil;

/**
 * @author Alan Huang
 */
public class CollectionsReverseCallCheck extends BaseCheck {

	@Override
	public int[] getDefaultTokens() {
		return new int[] {TokenTypes.METHOD_CALL};
	}

	@Override
	protected void doVisitToken(DetailAST detailAST) {
		String absolutePath = getAbsolutePath();

		if (absolutePath.contains("/workspaces/") ||
			!GradleSourceUtil.isJava21SourceCompatibility(
				getBuildGradleContent(absolutePath))) {

			return;
		}

		DetailAST dotDetailAST = detailAST.findFirstToken(TokenTypes.DOT);

		if (dotDetailAST == null) {
			return;
		}

		FullIdent fullIdent = FullIdent.createFullIdent(dotDetailAST);

		String methodCall = fullIdent.getText();

		if (!methodCall.equals("Collections.reverse")) {
			return;
		}

		DetailAST parentDetailAST = detailAST.getParent();

		if (parentDetailAST.getType() != TokenTypes.EXPR) {
			return;
		}

		DetailAST grandParentDetailAST = parentDetailAST.getParent();

		if (grandParentDetailAST.getType() != TokenTypes.SLIST) {
			return;
		}

		DetailAST identDetailAST = _getIdentDetailAST(
			getFirstParameterExprDetailAST(detailAST));

		if (identDetailAST == null) {
			return;
		}

		DetailAST nextSiblingDetailAST = parentDetailAST.getNextSibling();

		nextSiblingDetailAST = nextSiblingDetailAST.getNextSibling();

		if ((nextSiblingDetailAST == null) ||
			(nextSiblingDetailAST.getType() != TokenTypes.LITERAL_FOR)) {

			return;
		}

		DetailAST forEachClauseDetailAST = nextSiblingDetailAST.findFirstToken(
			TokenTypes.FOR_EACH_CLAUSE);

		if (forEachClauseDetailAST == null) {
			return;
		}

		DetailAST iterableIdentDetailAST = _getIdentDetailAST(
			forEachClauseDetailAST.getLastChild());
		String variableName = identDetailAST.getText();

		if ((iterableIdentDetailAST == null) ||
			!variableName.equals(iterableIdentDetailAST.getText()) ||
			_isReferencedAfter(
				detailAST, iterableIdentDetailAST, variableName) ||
			_isReversedAgain(detailAST, variableName)) {

			return;
		}

		log(detailAST, _MSG_USE_REVERSED, variableName);
	}

	private DetailAST _getIdentDetailAST(DetailAST exprDetailAST) {
		if ((exprDetailAST == null) ||
			(exprDetailAST.getType() != TokenTypes.EXPR)) {

			return null;
		}

		DetailAST firstChildDetailAST = exprDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.IDENT) {
			return null;
		}

		return firstChildDetailAST;
	}

	private boolean _hasParent(DetailAST detailAST, DetailAST parentDetailAST) {
		while (detailAST != null) {
			if (equals(detailAST, parentDetailAST)) {
				return true;
			}

			detailAST = detailAST.getParent();
		}

		return false;
	}

	private boolean _isReferencedAfter(
		DetailAST detailAST, DetailAST iterableIdentDetailAST,
		String variableName) {

		DetailAST methodOrLambdaDetailAST = getParentWithTokenType(
			detailAST, TokenTypes.CTOR_DEF, TokenTypes.LAMBDA,
			TokenTypes.METHOD_DEF);

		if (methodOrLambdaDetailAST == null) {
			return true;
		}

		int endLineNumber = getEndLineNumber(detailAST);

		for (DetailAST identDetailAST :
				getAllChildTokens(
					methodOrLambdaDetailAST, true, TokenTypes.IDENT)) {

			if (!variableName.equals(identDetailAST.getText()) ||
				(identDetailAST.getLineNo() <= endLineNumber) ||
				equals(identDetailAST, iterableIdentDetailAST)) {

				continue;
			}

			DetailAST parentDetailAST = identDetailAST.getParent();

			if (parentDetailAST.getType() != TokenTypes.DOT) {
				return true;
			}

			DetailAST firstChildDetailAST = parentDetailAST.getFirstChild();

			if (equals(firstChildDetailAST, identDetailAST) ||
				TokenUtil.isOfType(
					firstChildDetailAST, TokenTypes.LITERAL_SUPER,
					TokenTypes.LITERAL_THIS)) {

				return true;
			}
		}

		return false;
	}

	private boolean _isReversedAgain(DetailAST detailAST, String variableName) {
		DetailAST parentDetailAST = detailAST.getParent();
		DetailAST variableDefinitionDetailAST = getVariableDefinitionDetailAST(
			detailAST, variableName);

		while (parentDetailAST != null) {
			if (_hasParent(variableDefinitionDetailAST, parentDetailAST)) {
				parentDetailAST = variableDefinitionDetailAST.getParent();

				if (parentDetailAST.getType() == TokenTypes.FOR_INIT) {
					return true;
				}

				return false;
			}

			if (TokenUtil.isOfType(
					parentDetailAST, TokenTypes.CTOR_DEF,
					TokenTypes.METHOD_DEF)) {

				if (variableDefinitionDetailAST == null) {
					return false;
				}

				parentDetailAST = variableDefinitionDetailAST.getParent();

				if (parentDetailAST.getType() == TokenTypes.OBJBLOCK) {
					return false;
				}

				return true;
			}

			if (TokenUtil.isOfType(
					parentDetailAST, TokenTypes.LAMBDA, TokenTypes.LITERAL_DO,
					TokenTypes.LITERAL_FOR, TokenTypes.LITERAL_WHILE)) {

				return true;
			}

			parentDetailAST = parentDetailAST.getParent();
		}

		return false;
	}

	private static final String _MSG_USE_REVERSED = "reversed.use";

}