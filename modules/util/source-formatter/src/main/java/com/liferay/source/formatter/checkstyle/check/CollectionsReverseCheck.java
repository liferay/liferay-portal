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

import java.util.List;

/**
 * @author Alan Huang
 */
public class CollectionsReverseCheck extends BaseCheck {

	@Override
	public int[] getDefaultTokens() {
		return new int[] {TokenTypes.METHOD_CALL};
	}

	@Override
	protected void doVisitToken(DetailAST detailAST) {
		DetailAST dotDetailAST = detailAST.findFirstToken(TokenTypes.DOT);

		if (dotDetailAST == null) {
			return;
		}

		FullIdent fullIdent = FullIdent.createFullIdent(dotDetailAST);

		String methodCall = fullIdent.getText();

		if (!methodCall.equals("Collections.reverse")) {
			return;
		}

		List<String> importNames = getImportNames(detailAST);

		if (!importNames.contains("java.util.Collections")) {
			return;
		}

		DetailAST exprDetailAST = detailAST.getParent();

		DetailAST slistDetailAST = exprDetailAST.getParent();

		if ((exprDetailAST.getType() != TokenTypes.EXPR) ||
			(slistDetailAST.getType() != TokenTypes.SLIST)) {

			return;
		}

		DetailAST identDetailAST = _getIdentDetailAST(
			getFirstParameterExprDetailAST(detailAST));

		if (identDetailAST == null) {
			return;
		}

		DetailAST semiDetailAST = exprDetailAST.getNextSibling();

		DetailAST literalForDetailAST = semiDetailAST.getNextSibling();

		if ((literalForDetailAST == null) ||
			(literalForDetailAST.getType() != TokenTypes.LITERAL_FOR)) {

			return;
		}

		DetailAST forEachClauseDetailAST = literalForDetailAST.findFirstToken(
			TokenTypes.FOR_EACH_CLAUSE);

		if (forEachClauseDetailAST == null) {
			return;
		}

		String variableName = identDetailAST.getText();

		DetailAST iterableIdentDetailAST = _getIdentDetailAST(
			forEachClauseDetailAST.getLastChild());

		if ((iterableIdentDetailAST == null) ||
			!variableName.equals(iterableIdentDetailAST.getText()) ||
			_isReferencedLater(
				detailAST, iterableIdentDetailAST, variableName) ||
			_isReversedAgain(detailAST, variableName) ||
			!GradleSourceUtil.isJava21SourceCompatibility(
				getBuildGradleContent(getAbsolutePath()))) {

			return;
		}

		log(detailAST, _MSG_USE_REVERSED, variableName);
	}

	private DetailAST _getBodyDetailAST(DetailAST detailAST) {
		DetailAST parentDetailAST = detailAST.getParent();

		while (parentDetailAST != null) {
			if (TokenUtil.isOfType(
					parentDetailAST, TokenTypes.CTOR_DEF, TokenTypes.LAMBDA,
					TokenTypes.METHOD_DEF)) {

				return parentDetailAST;
			}

			parentDetailAST = parentDetailAST.getParent();
		}

		return null;
	}

	private DetailAST _getIdentDetailAST(DetailAST exprDetailAST) {
		if ((exprDetailAST == null) ||
			(exprDetailAST.getType() != TokenTypes.EXPR)) {

			return null;
		}

		DetailAST firstChildDetailAST = exprDetailAST.getFirstChild();

		if ((firstChildDetailAST.getType() != TokenTypes.IDENT) ||
			(firstChildDetailAST.getNextSibling() != null)) {

			return null;
		}

		return firstChildDetailAST;
	}

	private boolean _isAncestor(
		DetailAST ancestorDetailAST, DetailAST detailAST) {

		while (detailAST != null) {
			if (equals(detailAST, ancestorDetailAST)) {
				return true;
			}

			detailAST = detailAST.getParent();
		}

		return false;
	}

	private boolean _isReferencedLater(
		DetailAST detailAST, DetailAST iterableIdentDetailAST,
		String variableName) {

		DetailAST bodyDetailAST = _getBodyDetailAST(detailAST);

		if (bodyDetailAST == null) {
			return true;
		}

		for (DetailAST identDetailAST :
				getAllChildTokens(bodyDetailAST, true, TokenTypes.IDENT)) {

			if (!variableName.equals(identDetailAST.getText()) ||
				(identDetailAST.getLineNo() <= detailAST.getLineNo()) ||
				equals(identDetailAST, iterableIdentDetailAST)) {

				continue;
			}

			DetailAST parentDetailAST = identDetailAST.getParent();

			if (parentDetailAST.getType() == TokenTypes.METHOD_CALL) {
				continue;
			}

			if (parentDetailAST.getType() == TokenTypes.DOT) {
				DetailAST firstChildDetailAST = parentDetailAST.getFirstChild();

				if (!equals(firstChildDetailAST, identDetailAST) &&
					(firstChildDetailAST.getType() !=
						TokenTypes.LITERAL_THIS)) {

					continue;
				}
			}

			return true;
		}

		return false;
	}

	private boolean _isReversedAgain(DetailAST detailAST, String variableName) {
		DetailAST variableDefinitionDetailAST = getVariableDefinitionDetailAST(
			detailAST, variableName);

		DetailAST parentDetailAST = detailAST.getParent();

		while (parentDetailAST != null) {
			if (_isAncestor(parentDetailAST, variableDefinitionDetailAST)) {
				parentDetailAST = variableDefinitionDetailAST.getParent();

				if (parentDetailAST.getType() == TokenTypes.FOR_INIT) {
					return true;
				}

				return false;
			}

			if (TokenUtil.isOfType(
					parentDetailAST, TokenTypes.LAMBDA, TokenTypes.LITERAL_DO,
					TokenTypes.LITERAL_FOR, TokenTypes.LITERAL_WHILE)) {

				return true;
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

			parentDetailAST = parentDetailAST.getParent();
		}

		return false;
	}

	private static final String _MSG_USE_REVERSED = "reversed.use";

}