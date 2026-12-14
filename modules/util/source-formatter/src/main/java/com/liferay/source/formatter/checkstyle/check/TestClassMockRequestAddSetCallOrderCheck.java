/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.checkstyle.check;

import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.FullIdent;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * @author Alan Huang
 */
public class TestClassMockRequestAddSetCallOrderCheck extends BaseCheck {

	@Override
	public int[] getDefaultTokens() {
		return new int[] {TokenTypes.METHOD_CALL};
	}

	@Override
	protected void doVisitToken(DetailAST detailAST) {
		String absolutePath = getAbsolutePath();

		if (!absolutePath.endsWith("Test.java")) {
			return;
		}

		DetailAST parentDetailAST = detailAST.getParent();

		if (parentDetailAST.getType() != TokenTypes.EXPR) {
			return;
		}

		DetailAST grandparentDetailAST = parentDetailAST.getParent();

		if (grandparentDetailAST.getType() != TokenTypes.SLIST) {
			return;
		}

		String addMethodNameSuffix = _getMethodNameSuffix(detailAST, "add");

		if ((addMethodNameSuffix == null) ||
			addMethodNameSuffix.equals("Header")) {

			return;
		}

		String variableName = getClassOrVariableName(detailAST);

		if ((variableName == null) ||
			!Character.isLowerCase(variableName.charAt(0))) {

			return;
		}

		String variableTypeName = getVariableTypeName(
			detailAST, variableName, false);

		if (!variableTypeName.startsWith("Mock") ||
			!variableTypeName.endsWith("Request")) {

			return;
		}

		Set<String> names = _getNames(
			detailAST.findFirstToken(TokenTypes.ELIST));

		names.add(variableName);

		DetailAST firstSetCallDetailAST = null;
		DetailAST previousSiblingDetailAST = parentDetailAST;
		DetailAST variableDefinitionDetailAST = null;

		while (true) {
			previousSiblingDetailAST =
				previousSiblingDetailAST.getPreviousSibling();

			if (previousSiblingDetailAST == null) {
				break;
			}

			if (previousSiblingDetailAST.getType() == TokenTypes.SEMI) {
				continue;
			}

			DetailAST previousMethodCallDetailAST = _getMethodCallDetailAST(
				previousSiblingDetailAST, variableName);

			if (previousMethodCallDetailAST == null) {
				if (_containsName(previousSiblingDetailAST, names)) {
					if (_isVariableDefinition(
							previousSiblingDetailAST, variableName)) {

						variableDefinitionDetailAST = previousSiblingDetailAST;
					}

					break;
				}

				continue;
			}

			if (_getMethodNameSuffix(previousMethodCallDetailAST, "add") !=
					null) {

				continue;
			}

			String setMethodNameSuffix = _getMethodNameSuffix(
				previousMethodCallDetailAST, "set");

			if ((setMethodNameSuffix == null) ||
				(setMethodNameSuffix.startsWith(addMethodNameSuffix) &&
				 !_hasDifferentKeys(detailAST, previousMethodCallDetailAST))) {

				break;
			}

			firstSetCallDetailAST = previousSiblingDetailAST;
		}

		if (firstSetCallDetailAST == null) {
			return;
		}

		if (variableDefinitionDetailAST != null) {
			log(
				detailAST, _MSG_MOVE_ADD_CALL_BELOW_VARIABLE_DEFINITION,
				variableName + "." + getMethodName(detailAST),
				getStartLineNumber(detailAST), variableName,
				getStartLineNumber(variableDefinitionDetailAST));

			return;
		}

		log(
			detailAST, _MSG_MOVE_ADD_CALL,
			variableName + "." + getMethodName(detailAST),
			getStartLineNumber(detailAST),
			getStartLineNumber(firstSetCallDetailAST));
	}

	private boolean _containsName(DetailAST detailAST, Set<String> names) {
		List<DetailAST> identDetailASTs = getAllChildTokens(
			detailAST, true, TokenTypes.IDENT);

		for (DetailAST identDetailAST : identDetailASTs) {
			if (names.contains(identDetailAST.getText())) {
				return true;
			}
		}

		return false;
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

	private DetailAST _getMethodCallDetailAST(
		DetailAST detailAST, String variableName) {

		if (detailAST.getType() != TokenTypes.EXPR) {
			return null;
		}

		DetailAST firstChildDetailAST = detailAST.getFirstChild();

		if ((firstChildDetailAST.getType() != TokenTypes.METHOD_CALL) ||
			!variableName.equals(getClassOrVariableName(firstChildDetailAST))) {

			return null;
		}

		return firstChildDetailAST;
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

	private Set<String> _getNames(DetailAST detailAST) {
		Set<String> names = new HashSet<>();

		List<DetailAST> identDetailASTs = getAllChildTokens(
			detailAST, true, TokenTypes.IDENT);

		for (DetailAST identDetailAST : identDetailASTs) {
			names.add(identDetailAST.getText());
		}

		return names;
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

	private boolean _isVariableDefinition(
		DetailAST detailAST, String variableName) {

		if (detailAST.getType() != TokenTypes.VARIABLE_DEF) {
			return false;
		}

		DetailAST identDetailAST = detailAST.findFirstToken(TokenTypes.IDENT);

		return variableName.equals(identDetailAST.getText());
	}

	private static final String _MSG_MOVE_ADD_CALL = "add.call.move";

	private static final String _MSG_MOVE_ADD_CALL_BELOW_VARIABLE_DEFINITION =
		"add.call.move.below.variable.definition";

}