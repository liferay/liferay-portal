/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.checkstyle.check;

import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;

/**
 * @author Alan Huang
 */
public class TestClassGetterSetterCallsOrderCheck
	extends BaseTestClassCallsOrderCheck {

	@Override
	public int[] getDefaultTokens() {
		return new int[] {TokenTypes.VARIABLE_DEF};
	}

	@Override
	protected void doVisitToken(DetailAST detailAST) {
		String absolutePath = getAbsolutePath();

		if (!absolutePath.endsWith("Test.java")) {
			return;
		}

		DetailAST parentDetailAST = detailAST.getParent();

		if (parentDetailAST.getType() != TokenTypes.SLIST) {
			return;
		}

		DetailAST methodCallDetailAST = _getMethodCallDetailAST(detailAST);

		if (methodCallDetailAST == null) {
			return;
		}

		String getterMethodNameSuffix = getMethodNameSuffix(
			methodCallDetailAST, "get");

		if (getterMethodNameSuffix == null) {
			return;
		}

		String variableName = getClassOrVariableName(methodCallDetailAST);

		if ((variableName == null) ||
			!Character.isLowerCase(variableName.charAt(0)) ||
			!_isEnforcedTypeName(
				getVariableTypeName(detailAST, variableName, false))) {

			return;
		}

		DetailAST firstSetterCallDetailAST = null;
		DetailAST previousSiblingDetailAST = detailAST;

		while (true) {
			previousSiblingDetailAST =
				previousSiblingDetailAST.getPreviousSibling();

			if ((previousSiblingDetailAST == null) ||
				(previousSiblingDetailAST.getType() != TokenTypes.SEMI)) {

				break;
			}

			previousSiblingDetailAST =
				previousSiblingDetailAST.getPreviousSibling();

			String setterMethodNameSuffix = _getSetterMethodNameSuffix(
				previousSiblingDetailAST, variableName);

			if (setterMethodNameSuffix == null) {
				break;
			}

			if (setterMethodNameSuffix.equals(getterMethodNameSuffix) &&
				!hasDifferentKeys(
					methodCallDetailAST,
					previousSiblingDetailAST.getFirstChild())) {

				return;
			}

			firstSetterCallDetailAST = previousSiblingDetailAST;
		}

		if (firstSetterCallDetailAST == null) {
			return;
		}

		log(
			detailAST, _MSG_MOVE_GETTER_CALL,
			variableName + ".get" + getterMethodNameSuffix,
			getStartLineNumber(detailAST),
			getStartLineNumber(firstSetterCallDetailAST));
	}

	private DetailAST _getMethodCallDetailAST(DetailAST detailAST) {
		DetailAST assignDetailAST = detailAST.findFirstToken(TokenTypes.ASSIGN);

		if (assignDetailAST == null) {
			return null;
		}

		DetailAST childDetailAST = assignDetailAST.getFirstChild();

		if (childDetailAST.getType() != TokenTypes.EXPR) {
			return null;
		}

		childDetailAST = childDetailAST.getFirstChild();

		if (childDetailAST.getType() == TokenTypes.TYPECAST) {
			childDetailAST = childDetailAST.getLastChild();
		}

		if (childDetailAST.getType() != TokenTypes.METHOD_CALL) {
			return null;
		}

		return childDetailAST;
	}

	private String _getSetterMethodNameSuffix(
		DetailAST detailAST, String variableName) {

		if (detailAST.getType() != TokenTypes.EXPR) {
			return null;
		}

		DetailAST firstChildDetailAST = detailAST.getFirstChild();

		if ((firstChildDetailAST.getType() != TokenTypes.METHOD_CALL) ||
			!variableName.equals(getClassOrVariableName(firstChildDetailAST))) {

			return null;
		}

		return getMethodNameSuffix(firstChildDetailAST, "set");
	}

	private boolean _isEnforcedTypeName(String variableTypeName) {
		if (variableTypeName.equals("ThemeDisplay") ||
			isMockRequestTypeName(variableTypeName)) {

			return true;
		}

		return false;
	}

	private static final String _MSG_MOVE_GETTER_CALL = "getter.call.move";

}