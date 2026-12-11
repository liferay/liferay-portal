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
import java.util.Objects;

/**
 * @author Alan Huang
 */
public class ListLastElementCheck extends BaseCheck {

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

		DetailAST firstChildDetailAST = dotDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.IDENT) {
			return;
		}

		String methodName = getMethodName(detailAST);

		if (!methodName.equals("get") && !methodName.equals("remove")) {
			return;
		}

		String variableName = firstChildDetailAST.getText();

		if (!_hasSizeMinusOneArgument(detailAST, variableName) ||
			!_isListVariable(detailAST, variableName) ||
			_isIndexOutOfBoundsExceptionExpected(detailAST)) {

			return;
		}

		log(detailAST, _MSG_USE_LIST_LAST_ELEMENT, variableName, methodName);
	}

	private boolean _containsIndexOutOfBoundsException(DetailAST detailAST) {
		if (detailAST == null) {
			return false;
		}

		for (DetailAST identDetailAST :
				getAllChildTokens(detailAST, true, TokenTypes.IDENT)) {

			String name = identDetailAST.getText();

			if (name.endsWith("IndexOutOfBoundsException")) {
				return true;
			}
		}

		return false;
	}

	private boolean _hasSizeMinusOneArgument(
		DetailAST methodCallDetailAST, String variableName) {

		List<DetailAST> parameterExprDetailASTs = getParameterExprDetailASTs(
			methodCallDetailAST);

		if (parameterExprDetailASTs.size() != 1) {
			return false;
		}

		DetailAST parameterExprDetailAST = parameterExprDetailASTs.get(0);

		DetailAST minusDetailAST = parameterExprDetailAST.getFirstChild();

		if (minusDetailAST.getType() != TokenTypes.MINUS) {
			return false;
		}

		DetailAST numIntDetailAST = minusDetailAST.getLastChild();

		if ((numIntDetailAST.getType() != TokenTypes.NUM_INT) ||
			!Objects.equals(numIntDetailAST.getText(), "1")) {

			return false;
		}

		DetailAST sizeMethodCallDetailAST = minusDetailAST.getFirstChild();

		if (sizeMethodCallDetailAST.getType() != TokenTypes.METHOD_CALL) {
			return false;
		}

		FullIdent fullIdent = FullIdent.createFullIdentBelow(
			sizeMethodCallDetailAST);

		String methodCall = fullIdent.getText();

		if (!methodCall.equals(variableName + ".size")) {
			return false;
		}

		DetailAST elistDetailAST = sizeMethodCallDetailAST.findFirstToken(
			TokenTypes.ELIST);

		if (elistDetailAST.getChildCount() > 0) {
			return false;
		}

		return true;
	}

	private boolean _isIndexOutOfBoundsExceptionExpected(DetailAST detailAST) {
		DetailAST childDetailAST = detailAST;

		DetailAST parentDetailAST = detailAST.getParent();

		while (parentDetailAST != null) {
			if ((parentDetailAST.getType() == TokenTypes.LITERAL_TRY) &&
				!TokenUtil.isOfType(
					childDetailAST, TokenTypes.LITERAL_CATCH,
					TokenTypes.LITERAL_FINALLY)) {

				for (DetailAST literalCatchDetailAST :
						getAllChildTokens(
							parentDetailAST, false, TokenTypes.LITERAL_CATCH)) {

					if (_containsIndexOutOfBoundsException(
							literalCatchDetailAST.findFirstToken(
								TokenTypes.PARAMETER_DEF))) {

						return true;
					}
				}
			}
			else if ((parentDetailAST.getType() == TokenTypes.METHOD_CALL) &&
					 (childDetailAST.getType() == TokenTypes.ELIST)) {

				if (_containsIndexOutOfBoundsException(childDetailAST)) {
					return true;
				}
			}
			else if (TokenUtil.isOfType(
						parentDetailAST, TokenTypes.CTOR_DEF,
						TokenTypes.METHOD_DEF)) {

				if (_containsIndexOutOfBoundsException(
						parentDetailAST.findFirstToken(TokenTypes.MODIFIERS)) ||
					_containsIndexOutOfBoundsException(
						parentDetailAST.findFirstToken(
							TokenTypes.LITERAL_THROWS))) {

					return true;
				}
			}

			childDetailAST = parentDetailAST;

			parentDetailAST = parentDetailAST.getParent();
		}

		return false;
	}

	private boolean _isListVariable(DetailAST detailAST, String variableName) {
		String variableTypeName = getVariableTypeName(
			detailAST, variableName, false, false, true);

		if (variableTypeName.equals("java.util.ArrayList") ||
			variableTypeName.equals("java.util.LinkedList") ||
			variableTypeName.equals("java.util.List") ||
			variableTypeName.equals(
				"java.util.concurrent.CopyOnWriteArrayList")) {

			return true;
		}

		return false;
	}

	private static final String _MSG_USE_LIST_LAST_ELEMENT =
		"list.last.element.use";

}