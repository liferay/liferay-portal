/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.checkstyle.check;

import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;

import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Shuyang Zhou
 */
public class AppendReplacementCheck extends BaseCheck {

	@Override
	public int[] getDefaultTokens() {
		return new int[] {TokenTypes.LITERAL_WHILE};
	}

	@Override
	protected void doVisitToken(DetailAST detailAST) {
		DetailAST slistDetailAST = detailAST.findFirstToken(TokenTypes.SLIST);

		if (slistDetailAST == null) {
			return;
		}

		DetailAST matcherIdentDetailAST = _getMatcherIdentDetailAST(detailAST);

		if (matcherIdentDetailAST == null) {
			return;
		}

		String matcherName = matcherIdentDetailAST.getText();

		DetailAST appendReplacementDetailAST = _getAppendReplacementDetailAST(
			slistDetailAST, matcherName);

		if (appendReplacementDetailAST == null) {
			return;
		}

		DetailAST identDetailAST = _getIdentDetailAST(
			getFirstParameterExprDetailAST(appendReplacementDetailAST));

		if (identDetailAST == null) {
			return;
		}

		DetailAST appendTailIdentDetailAST = _getAppendTailIdentDetailAST(
			detailAST, identDetailAST.getText(), matcherName);

		if ((appendTailIdentDetailAST == null) ||
			!_isBuilderUsedOnlyByLoop(
				appendTailIdentDetailAST, identDetailAST, detailAST) ||
			_hasThrows(detailAST) ||
			!_isMatcherFirstUsedByLoop(detailAST, matcherIdentDetailAST) ||
			_isBelowJava9()) {

			return;
		}

		log(appendReplacementDetailAST, _MSG_USE_REPLACE_ALL);
	}

	private DetailAST _getAppendReplacementDetailAST(
		DetailAST slistDetailAST, String matcherName) {

		List<DetailAST> childDetailASTs = getAllChildTokens(
			slistDetailAST, true, TokenTypes.LITERAL_BREAK,
			TokenTypes.LITERAL_CONTINUE, TokenTypes.LITERAL_RETURN,
			TokenTypes.LITERAL_THROW);

		if (!childDetailASTs.isEmpty()) {
			return null;
		}

		for (DetailAST assignDetailAST :
				getAllChildTokens(slistDetailAST, true, TokenTypes.ASSIGN)) {

			DetailAST firstChildDetailAST = assignDetailAST.getFirstChild();

			if ((firstChildDetailAST.getType() == TokenTypes.IDENT) &&
				matcherName.equals(firstChildDetailAST.getText())) {

				return null;
			}
		}

		List<DetailAST> methodCallDetailASTs = getMethodCalls(
			slistDetailAST, matcherName,
			new String[] {
				"appendReplacement", "appendTail", "find", "region", "reset",
				"usePattern"
			});

		if (methodCallDetailASTs.size() != 1) {
			return null;
		}

		DetailAST methodCallDetailAST = methodCallDetailASTs.get(0);

		if (!Objects.equals(
				getMethodName(methodCallDetailAST), "appendReplacement")) {

			return null;
		}

		DetailAST lastChildDetailAST = slistDetailAST.getLastChild();

		DetailAST previousSiblingDetailAST =
			lastChildDetailAST.getPreviousSibling();

		if ((previousSiblingDetailAST == null) ||
			(previousSiblingDetailAST.getType() != TokenTypes.SEMI)) {

			return null;
		}

		previousSiblingDetailAST =
			previousSiblingDetailAST.getPreviousSibling();

		if ((previousSiblingDetailAST.getType() != TokenTypes.EXPR) ||
			!equals(
				previousSiblingDetailAST.getFirstChild(),
				methodCallDetailAST)) {

			return null;
		}

		return methodCallDetailAST;
	}

	private DetailAST _getAppendTailIdentDetailAST(
		DetailAST detailAST, String builderName, String matcherName) {

		DetailAST nextSiblingDetailAST = detailAST.getNextSibling();

		if ((nextSiblingDetailAST == null) ||
			(nextSiblingDetailAST.getType() != TokenTypes.EXPR)) {

			return null;
		}

		DetailAST firstChildDetailAST = nextSiblingDetailAST.getFirstChild();

		if ((firstChildDetailAST.getType() != TokenTypes.METHOD_CALL) ||
			!Objects.equals(getMethodName(firstChildDetailAST), "appendTail") ||
			!Objects.equals(
				getVariableName(firstChildDetailAST), matcherName)) {

			return null;
		}

		DetailAST identDetailAST = _getIdentDetailAST(
			getFirstParameterExprDetailAST(firstChildDetailAST));

		if ((identDetailAST == null) ||
			!builderName.equals(identDetailAST.getText())) {

			return null;
		}

		return identDetailAST;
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

	private DetailAST _getMatcherIdentDetailAST(DetailAST detailAST) {
		DetailAST exprDetailAST = detailAST.findFirstToken(TokenTypes.EXPR);

		DetailAST firstChildDetailAST = exprDetailAST.getFirstChild();

		if ((firstChildDetailAST.getType() != TokenTypes.METHOD_CALL) ||
			!Objects.equals(getMethodName(firstChildDetailAST), "find")) {

			return null;
		}

		List<DetailAST> parameterExprDetailASTs = getParameterExprDetailASTs(
			firstChildDetailAST);

		if (!parameterExprDetailASTs.isEmpty()) {
			return null;
		}

		DetailAST dotDetailAST = firstChildDetailAST.findFirstToken(
			TokenTypes.DOT);

		if (dotDetailAST == null) {
			return null;
		}

		firstChildDetailAST = dotDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.IDENT) {
			return null;
		}

		return firstChildDetailAST;
	}

	private boolean _hasThrows(DetailAST detailAST) {
		DetailAST parentDetailAST = getParentWithTokenType(
			detailAST, TokenTypes.CTOR_DEF, TokenTypes.METHOD_DEF);

		if ((parentDetailAST != null) &&
			(parentDetailAST.findFirstToken(TokenTypes.LITERAL_THROWS) !=
				null)) {

			return true;
		}

		return false;
	}

	private boolean _isBelowJava9() {
		String buildGradleContent = getBuildGradleContent(getAbsolutePath());

		if (buildGradleContent == null) {
			return false;
		}

		Matcher matcher = _sourceCompatibilityPattern.matcher(
			buildGradleContent);

		return matcher.find();
	}

	private boolean _isBuilderUsedOnlyByLoop(
		DetailAST appendTailIdentDetailAST, DetailAST builderIdentDetailAST,
		DetailAST detailAST) {

		String builderName = builderIdentDetailAST.getText();

		DetailAST variableDefinitionDetailAST = getVariableDefinitionDetailAST(
			detailAST, builderName, false);

		if ((variableDefinitionDetailAST == null) ||
			!equals(
				variableDefinitionDetailAST.getParent(),
				detailAST.getParent()) ||
			!_isNewEmptyBuilder(variableDefinitionDetailAST)) {

			return false;
		}

		DetailAST slistDetailAST = detailAST.findFirstToken(TokenTypes.SLIST);

		DetailAST lastChildDetailAST = slistDetailAST.getLastChild();

		int endLineNumber = lastChildDetailAST.getLineNo();

		for (DetailAST variableCallerDetailAST :
				getVariableCallerDetailASTs(
					variableDefinitionDetailAST, builderName)) {

			if (equals(variableCallerDetailAST, appendTailIdentDetailAST) ||
				equals(variableCallerDetailAST, builderIdentDetailAST)) {

				continue;
			}

			if ((variableCallerDetailAST.getLineNo() <= endLineNumber) ||
				!_isToStringCall(variableCallerDetailAST)) {

				return false;
			}
		}

		return true;
	}

	private boolean _isMatcherFirstUsedByLoop(
		DetailAST detailAST, DetailAST matcherIdentDetailAST) {

		String matcherName = matcherIdentDetailAST.getText();

		DetailAST variableDefinitionDetailAST = getVariableDefinitionDetailAST(
			detailAST, matcherName, false);

		if ((variableDefinitionDetailAST == null) ||
			(variableDefinitionDetailAST.getType() !=
				TokenTypes.VARIABLE_DEF)) {

			return false;
		}

		DetailAST parentDetailAST = variableDefinitionDetailAST.getParent();

		if (parentDetailAST.getType() != TokenTypes.SLIST) {
			return false;
		}

		List<DetailAST> variableCallerDetailASTs = getVariableCallerDetailASTs(
			variableDefinitionDetailAST, matcherName);

		if (variableCallerDetailASTs.isEmpty()) {
			return false;
		}

		return equals(variableCallerDetailASTs.get(0), matcherIdentDetailAST);
	}

	private boolean _isNewEmptyBuilder(DetailAST variableDefinitionDetailAST) {
		DetailAST assignDetailAST = variableDefinitionDetailAST.findFirstToken(
			TokenTypes.ASSIGN);

		if (assignDetailAST == null) {
			return false;
		}

		DetailAST firstChildDetailAST = assignDetailAST.getFirstChild();

		firstChildDetailAST = firstChildDetailAST.getFirstChild();

		if ((firstChildDetailAST == null) ||
			(firstChildDetailAST.getType() != TokenTypes.LITERAL_NEW)) {

			return false;
		}

		String typeName = getName(firstChildDetailAST);

		if ((!Objects.equals(typeName, "StringBuffer") &&
			 !Objects.equals(typeName, "StringBuilder")) ||
			(firstChildDetailAST.findFirstToken(TokenTypes.ELIST) == null)) {

			return false;
		}

		List<DetailAST> parameterExprDetailASTs = getParameterExprDetailASTs(
			firstChildDetailAST);

		if (parameterExprDetailASTs.isEmpty()) {
			return true;
		}

		if (parameterExprDetailASTs.size() > 1) {
			return false;
		}

		DetailAST parameterExprDetailAST = parameterExprDetailASTs.get(0);

		firstChildDetailAST = parameterExprDetailAST.getFirstChild();

		if ((firstChildDetailAST.getType() == TokenTypes.NUM_INT) ||
			((firstChildDetailAST.getType() == TokenTypes.METHOD_CALL) &&
			 Objects.equals(getMethodName(firstChildDetailAST), "length"))) {

			return true;
		}

		return false;
	}

	private boolean _isToStringCall(DetailAST identDetailAST) {
		DetailAST parentDetailAST = identDetailAST.getParent();

		if (parentDetailAST.getType() != TokenTypes.DOT) {
			return false;
		}

		DetailAST nextSiblingDetailAST = identDetailAST.getNextSibling();

		if (!Objects.equals(nextSiblingDetailAST.getText(), "toString")) {
			return false;
		}

		List<DetailAST> parameterExprDetailASTs = getParameterExprDetailASTs(
			parentDetailAST.getParent());

		return parameterExprDetailASTs.isEmpty();
	}

	private static final String _MSG_USE_REPLACE_ALL = "replace.all.use";

	private static final Pattern _sourceCompatibilityPattern = Pattern.compile(
		"sourceCompatibility\\s*=\\s*(?:[\"']1\\.\\d+[\"']|" +
			"JavaVersion\\.VERSION_1_\\d+\\b)");

}