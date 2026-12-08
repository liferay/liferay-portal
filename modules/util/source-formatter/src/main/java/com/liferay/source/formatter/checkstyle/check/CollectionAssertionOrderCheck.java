/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.checkstyle.check;

import com.liferay.petra.string.StringBundler;

import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * @author Alan Huang
 */
public class CollectionAssertionOrderCheck extends BaseCheck {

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

		if ((parentDetailAST.getType() != TokenTypes.EXPR) ||
			!Objects.equals(getClassOrVariableName(detailAST), "Assert")) {

			return;
		}

		String variableName = _getCollectionVariableName(detailAST);

		if ((variableName == null) ||
			Character.isUpperCase(variableName.charAt(0))) {

			return;
		}

		int lastLineNumber = _getLastLineNumber(parentDetailAST, variableName);

		if ((lastLineNumber == -1) ||
			_isMutated(parentDetailAST, variableName, lastLineNumber)) {

			return;
		}

		log(
			detailAST, _MSG_MOVE_COLLECTION_ASSERTION,
			_getCollectionExpression(detailAST, variableName),
			getStartLineNumber(parentDetailAST), lastLineNumber);
	}

	private DetailAST _getAssignedValueDetailAST(DetailAST detailAST) {
		if (detailAST.getType() == TokenTypes.VARIABLE_DEF) {
			return detailAST.findFirstToken(TokenTypes.ASSIGN);
		}

		DetailAST assignDetailAST = detailAST.getFirstChild();

		return assignDetailAST.getLastChild();
	}

	private String _getAssignedVariableName(DetailAST detailAST) {
		if (detailAST.getType() == TokenTypes.VARIABLE_DEF) {
			return getName(detailAST);
		}

		if (detailAST.getType() != TokenTypes.EXPR) {
			return null;
		}

		DetailAST firstChildDetailAST = detailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.ASSIGN) {
			return null;
		}

		firstChildDetailAST = firstChildDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.IDENT) {
			return null;
		}

		return firstChildDetailAST.getText();
	}

	private String _getCollectionExpression(
		DetailAST detailAST, String variableName) {

		DetailAST elistDetailAST = detailAST.findFirstToken(TokenTypes.ELIST);

		DetailAST childDetailAST = elistDetailAST.getLastChild();

		childDetailAST = childDetailAST.getFirstChild();

		if (childDetailAST.getType() == TokenTypes.DOT) {
			return variableName + ".length";
		}

		return StringBundler.concat(
			variableName, ".", getMethodName(childDetailAST), "()");
	}

	private String _getCollectionVariableName(DetailAST detailAST) {
		DetailAST elistDetailAST = detailAST.findFirstToken(TokenTypes.ELIST);

		DetailAST childDetailAST = elistDetailAST.getLastChild();

		if (childDetailAST == null) {
			return null;
		}

		childDetailAST = childDetailAST.getFirstChild();

		if (childDetailAST.getType() == TokenTypes.DOT) {
			DetailAST firstChildDetailAST = childDetailAST.getFirstChild();
			DetailAST lastChildDetailAST = childDetailAST.getLastChild();

			if ((firstChildDetailAST.getType() == TokenTypes.IDENT) &&
				Objects.equals(lastChildDetailAST.getText(), "length")) {

				return firstChildDetailAST.getText();
			}
		}
		else if (childDetailAST.getType() == TokenTypes.METHOD_CALL) {
			String methodName = getMethodName(childDetailAST);

			if (methodName.equals("keySet") || methodName.equals("length") ||
				methodName.equals("size")) {

				return getClassOrVariableName(childDetailAST);
			}
		}

		return null;
	}

	private int _getLastLineNumber(DetailAST detailAST, String variableName) {
		Set<String> elementVariableNames = new HashSet<>();

		boolean afterAssertion = false;
		int lastLineNumber = -1;

		DetailAST parentDetailAST = detailAST.getParent();

		DetailAST childDetailAST = parentDetailAST.getFirstChild();

		while (childDetailAST != null) {
			if (equals(childDetailAST, detailAST)) {
				afterAssertion = true;
				childDetailAST = childDetailAST.getNextSibling();

				continue;
			}

			if (afterAssertion && _isReassigned(childDetailAST, variableName)) {
				break;
			}

			String assignedVariableName = _getAssignedVariableName(
				childDetailAST);

			DetailAST valueDetailAST = childDetailAST;

			if (assignedVariableName != null) {
				valueDetailAST = _getAssignedValueDetailAST(childDetailAST);
			}

			boolean usesElements = false;

			if (valueDetailAST != null) {
				usesElements = _usesElements(
					valueDetailAST, variableName, elementVariableNames);
			}

			if ((assignedVariableName != null) && !usesElements) {
				elementVariableNames.remove(assignedVariableName);
			}

			if (usesElements) {
				if (afterAssertion) {
					if (childDetailAST.getType() == TokenTypes.LITERAL_RETURN) {
						return -1;
					}

					lastLineNumber = getEndLineNumber(childDetailAST);
				}

				if (assignedVariableName != null) {
					elementVariableNames.add(assignedVariableName);
				}
			}
			else if (afterAssertion &&
					 (childDetailAST.getType() != TokenTypes.SEMI)) {

				if (lastLineNumber == -1) {
					return -1;
				}

				if (!_isAssertion(childDetailAST)) {
					break;
				}
			}

			childDetailAST = childDetailAST.getNextSibling();
		}

		return lastLineNumber;
	}

	private List<DetailAST> _getTokens(DetailAST detailAST, int tokenType) {
		List<DetailAST> detailASTs = getAllChildTokens(
			detailAST, true, tokenType);

		if (detailAST.getType() == tokenType) {
			detailASTs.add(detailAST);
		}

		return detailASTs;
	}

	private boolean _isAssertion(DetailAST detailAST) {
		if (detailAST.getType() != TokenTypes.EXPR) {
			return false;
		}

		DetailAST firstChildDetailAST = detailAST.getFirstChild();

		if ((firstChildDetailAST.getType() == TokenTypes.METHOD_CALL) &&
			Objects.equals(
				getClassOrVariableName(firstChildDetailAST), "Assert")) {

			return true;
		}

		return false;
	}

	private boolean _isMutated(
		DetailAST detailAST, String variableName, int lastLineNumber) {

		DetailAST nextSiblingDetailAST = detailAST.getNextSibling();

		while ((nextSiblingDetailAST != null) &&
			   (getStartLineNumber(nextSiblingDetailAST) <= lastLineNumber)) {

			if (_isAssertion(nextSiblingDetailAST)) {
				nextSiblingDetailAST = nextSiblingDetailAST.getNextSibling();

				continue;
			}

			List<DetailAST> identDetailASTs = getAllChildTokens(
				nextSiblingDetailAST, true, TokenTypes.IDENT);

			for (DetailAST identDetailAST : identDetailASTs) {
				if (variableName.equals(identDetailAST.getText()) &&
					!_isReadOnlyCall(identDetailAST)) {

					return true;
				}
			}

			nextSiblingDetailAST = nextSiblingDetailAST.getNextSibling();
		}

		return false;
	}

	private boolean _isReadOnlyCall(DetailAST identDetailAST) {
		DetailAST parentDetailAST = identDetailAST.getParent();

		if ((parentDetailAST.getType() == TokenTypes.INDEX_OP) &&
			equals(parentDetailAST.getFirstChild(), identDetailAST)) {

			return true;
		}

		if ((parentDetailAST.getType() != TokenTypes.DOT) ||
			!equals(parentDetailAST.getFirstChild(), identDetailAST)) {

			return false;
		}

		DetailAST methodNameDetailAST = parentDetailAST.getLastChild();

		String methodName = methodNameDetailAST.getText();

		if (methodName.equals("length") || methodName.equals("size") ||
			methodName.equals("toString") ||
			methodName.startsWith("contains") || methodName.startsWith("get") ||
			methodName.startsWith("is")) {

			return true;
		}

		return false;
	}

	private boolean _isReassigned(DetailAST detailAST, String variableName) {
		if ((detailAST.getType() == TokenTypes.EXPR) &&
			variableName.equals(_getAssignedVariableName(detailAST))) {

			return true;
		}

		return false;
	}

	private boolean _usesElements(
		DetailAST detailAST, String variableName,
		Set<String> elementVariableNames) {

		List<DetailAST> identDetailASTs = _getTokens(
			detailAST, TokenTypes.IDENT);

		for (DetailAST identDetailAST : identDetailASTs) {
			if (elementVariableNames.contains(identDetailAST.getText())) {
				return true;
			}
		}

		List<DetailAST> methodCallDetailASTs = _getTokens(
			detailAST, TokenTypes.METHOD_CALL);

		for (DetailAST methodCallDetailAST : methodCallDetailASTs) {
			String methodName = getMethodName(methodCallDetailAST);

			if ((methodName.startsWith("contains") ||
				 methodName.startsWith("get")) &&
				variableName.equals(
					getClassOrVariableName(methodCallDetailAST))) {

				return true;
			}
		}

		List<DetailAST> indexOpDetailASTs = _getTokens(
			detailAST, TokenTypes.INDEX_OP);

		for (DetailAST indexOpDetailAST : indexOpDetailASTs) {
			DetailAST firstChildDetailAST = indexOpDetailAST.getFirstChild();

			if ((firstChildDetailAST.getType() == TokenTypes.IDENT) &&
				variableName.equals(firstChildDetailAST.getText())) {

				return true;
			}
		}

		return false;
	}

	private static final String _MSG_MOVE_COLLECTION_ASSERTION =
		"collection.assertion.move";

}