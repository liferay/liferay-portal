/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.checkstyle.check;

import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.FullIdent;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;

/**
 * @author Alan Huang
 */
public class TestClassGetterSetterCallOrderCheck extends BaseCheck {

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

		String getterMethodNameSuffix = _getMethodNameSuffix(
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

		DetailAST previousSiblingDetailAST = _getPreviousStatementDetailAST(
			detailAST);

		while (previousSiblingDetailAST != null) {
			String setterMethodNameSuffix = _getSetterMethodNameSuffix(
				previousSiblingDetailAST, variableName);

			if (setterMethodNameSuffix == null) {
				break;
			}

			if (setterMethodNameSuffix.equals(getterMethodNameSuffix) &&
				!_hasDifferentKeys(
					methodCallDetailAST,
					previousSiblingDetailAST.getFirstChild())) {

				return;
			}

			firstSetterCallDetailAST = previousSiblingDetailAST;

			previousSiblingDetailAST = _getPreviousStatementDetailAST(
				previousSiblingDetailAST);
		}

		if (firstSetterCallDetailAST == null) {
			return;
		}

		log(
			detailAST, _MSG_MOVE_GETTER_CALL,
			variableName + ".get" + getterMethodNameSuffix,
			String.valueOf(getStartLineNumber(detailAST)),
			String.valueOf(getStartLineNumber(firstSetterCallDetailAST)));
	}

	private String _getKey(DetailAST methodCallDetailAST) {
		DetailAST elistDetailAST = methodCallDetailAST.findFirstToken(
			TokenTypes.ELIST);

		DetailAST firstChildDetailAST = elistDetailAST.getFirstChild();

		if ((firstChildDetailAST == null) ||
			(firstChildDetailAST.getType() != TokenTypes.EXPR)) {

			return null;
		}

		firstChildDetailAST = firstChildDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() == TokenTypes.STRING_LITERAL) {
			return firstChildDetailAST.getText();
		}

		if (firstChildDetailAST.getType() != TokenTypes.DOT) {
			return null;
		}

		FullIdent fullIdent = FullIdent.createFullIdent(firstChildDetailAST);

		String key = fullIdent.getText();

		if (key.matches("([A-Z]\\w*\\.)+[A-Z][A-Z0-9_]*")) {
			return key;
		}

		return null;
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

	private String _getMethodNameSuffix(
		DetailAST methodCallDetailAST, String prefix) {

		DetailAST dotDetailAST = methodCallDetailAST.findFirstToken(
			TokenTypes.DOT);

		if (dotDetailAST == null) {
			return null;
		}

		DetailAST firstChildDetailAST = dotDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.IDENT) {
			return null;
		}

		String methodName = getMethodName(methodCallDetailAST);

		if ((methodName.length() <= prefix.length()) ||
			!methodName.startsWith(prefix) ||
			!Character.isUpperCase(methodName.charAt(prefix.length()))) {

			return null;
		}

		return methodName.substring(prefix.length());
	}

	private DetailAST _getPreviousStatementDetailAST(DetailAST detailAST) {
		DetailAST previousSiblingDetailAST = detailAST.getPreviousSibling();

		if ((previousSiblingDetailAST == null) ||
			(previousSiblingDetailAST.getType() != TokenTypes.SEMI)) {

			return null;
		}

		return previousSiblingDetailAST.getPreviousSibling();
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

		return _getMethodNameSuffix(firstChildDetailAST, "set");
	}

	private boolean _hasDifferentKeys(
		DetailAST methodCallDetailAST1, DetailAST methodCallDetailAST2) {

		String key1 = _getKey(methodCallDetailAST1);
		String key2 = _getKey(methodCallDetailAST2);

		if ((key1 != null) && (key2 != null) && !key1.equals(key2)) {
			return true;
		}

		return false;
	}

	private boolean _isEnforcedTypeName(String variableTypeName) {
		if (variableTypeName.equals("ThemeDisplay") ||
			(variableTypeName.startsWith("Mock") &&
			 variableTypeName.endsWith("Request"))) {

			return true;
		}

		return false;
	}

	private static final String _MSG_MOVE_GETTER_CALL = "getter.call.move";

}