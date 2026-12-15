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
public abstract class BaseTestClassCallsOrderCheck extends BaseCheck {

	protected String getMethodNameSuffix(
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

	protected boolean hasDifferentKeys(
		DetailAST methodCallDetailAST1, DetailAST methodCallDetailAST2) {

		String key1 = _getKey(methodCallDetailAST1);
		String key2 = _getKey(methodCallDetailAST2);

		if ((key1 != null) && (key2 != null) && !key1.equals(key2)) {
			return true;
		}

		return false;
	}

	protected boolean isMockRequestTypeName(String variableTypeName) {
		if (variableTypeName.startsWith("Mock") &&
			variableTypeName.endsWith("Request")) {

			return true;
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

}