/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.checkstyle.check;

import com.liferay.portal.kernel.util.ListUtil;

import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;

import java.util.List;

/**
 * @author Alan Huang
 */
public class TestClassMockRequestAddSetCallsOrderCheck
	extends BaseTestClassCallsOrderCheck {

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

		String methodNameSuffix = getMethodNameSuffix(detailAST, "add");

		if ((methodNameSuffix == null) || methodNameSuffix.equals("Header")) {
			return;
		}

		String variableName = getClassOrVariableName(detailAST);

		if ((variableName == null) ||
			!Character.isLowerCase(variableName.charAt(0)) ||
			!isMockRequestTypeName(
				getVariableTypeName(detailAST, variableName, false))) {

			return;
		}

		List<String> dependentNames = _getDependentNames(
			detailAST, grandparentDetailAST, variableName);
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
				if (!_hasName(previousSiblingDetailAST, dependentNames)) {
					continue;
				}

				if ((previousSiblingDetailAST.getType() ==
						TokenTypes.VARIABLE_DEF) &&
					variableName.equals(getName(previousSiblingDetailAST))) {

					variableDefinitionDetailAST = previousSiblingDetailAST;
				}

				break;
			}

			String previousMethodNameSuffix = getMethodNameSuffix(
				previousMethodCallDetailAST, "add");

			if (previousMethodNameSuffix != null) {
				if (_isOrderDependent(
						detailAST, methodNameSuffix,
						previousMethodCallDetailAST,
						previousMethodNameSuffix)) {

					break;
				}

				continue;
			}

			previousMethodNameSuffix = getMethodNameSuffix(
				previousMethodCallDetailAST, "set");

			if ((previousMethodNameSuffix == null) ||
				_isOrderDependent(
					detailAST, methodNameSuffix, previousMethodCallDetailAST,
					previousMethodNameSuffix)) {

				break;
			}

			firstSetCallDetailAST = previousSiblingDetailAST;
		}

		if (firstSetCallDetailAST == null) {
			return;
		}

		if (variableDefinitionDetailAST != null) {
			log(
				detailAST, _MSG_MOVE_ADD_CALL_AFTER_VARIABLE_DEFINITION,
				variableName + "." + getMethodName(detailAST),
				getStartLineNumber(detailAST), variableName,
				getStartLineNumber(variableDefinitionDetailAST));

			return;
		}

		log(
			detailAST, _MSG_MOVE_ADD_CALL_BEFORE_SETTER_CALL,
			variableName + "." + getMethodName(detailAST),
			getStartLineNumber(detailAST),
			getStartLineNumber(firstSetCallDetailAST));
	}

	private List<String> _getDependentNames(
		DetailAST methodCallDetailAST, DetailAST slistDetailAST,
		String variableName) {

		List<String> dependentNames = getNames(
			methodCallDetailAST.findFirstToken(TokenTypes.ELIST), true);

		dependentNames.add(variableName);

		for (DetailAST variableDefinitionDetailAST :
				getAllChildTokens(
					slistDetailAST, false, TokenTypes.VARIABLE_DEF)) {

			List<String> names = getNames(variableDefinitionDetailAST, true);

			if (!names.contains(variableName)) {
				continue;
			}

			dependentNames.add(getName(variableDefinitionDetailAST));
		}

		ListUtil.distinct(dependentNames);

		return dependentNames;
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

	private boolean _hasName(DetailAST detailAST, List<String> names) {
		List<DetailAST> identDetailASTs = getAllChildTokens(
			detailAST, true, TokenTypes.IDENT);

		for (DetailAST identDetailAST : identDetailASTs) {
			if (names.contains(identDetailAST.getText())) {
				return true;
			}
		}

		return false;
	}

	private boolean _isOrderDependent(
		DetailAST methodCallDetailAST1, String methodNameSuffix1,
		DetailAST methodCallDetailAST2, String methodNameSuffix2) {

		if (!methodNameSuffix1.startsWith(methodNameSuffix2) &&
			!methodNameSuffix2.startsWith(methodNameSuffix1)) {

			return false;
		}

		return !hasDifferentKeys(methodCallDetailAST1, methodCallDetailAST2);
	}

	private static final String _MSG_MOVE_ADD_CALL_AFTER_VARIABLE_DEFINITION =
		"add.call.move.after.variable.definition";

	private static final String _MSG_MOVE_ADD_CALL_BEFORE_SETTER_CALL =
		"add.call.move.before.setter.call";

}