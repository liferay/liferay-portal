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

		String matcherName = _getFindMatcherName(detailAST);

		if (matcherName == null) {
			return;
		}

		DetailAST appendReplacementDetailAST = _getAppendReplacementDetailAST(
			slistDetailAST, matcherName);

		if (appendReplacementDetailAST == null) {
			return;
		}

		DetailAST builderIdentDetailAST = _getIdentDetailAST(
			getFirstParameterExprDetailAST(appendReplacementDetailAST));

		if (builderIdentDetailAST == null) {
			return;
		}

		DetailAST appendTailIdentDetailAST = _getAppendTailIdentDetailAST(
			detailAST, builderIdentDetailAST.getText(), matcherName);

		if ((appendTailIdentDetailAST == null) ||
			!_isBuilderUsedOnlyByLoop(
				appendTailIdentDetailAST, builderIdentDetailAST, detailAST) ||
			_hasThrows(detailAST) || !_isFreshMatcher(detailAST, matcherName) ||
			_isBelowJava9()) {

			return;
		}

		log(appendReplacementDetailAST, _MSG_USE_REPLACE_ALL);
	}

	private DetailAST _getAppendReplacementDetailAST(
		DetailAST slistDetailAST, String matcherName) {

		List<DetailAST> loopControlDetailASTs = getAllChildTokens(
			slistDetailAST, true, TokenTypes.LITERAL_BREAK,
			TokenTypes.LITERAL_CONTINUE, TokenTypes.LITERAL_RETURN,
			TokenTypes.LITERAL_THROW);

		if (!loopControlDetailASTs.isEmpty()) {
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

		DetailAST rcurlyDetailAST = slistDetailAST.getLastChild();

		DetailAST semiDetailAST = rcurlyDetailAST.getPreviousSibling();

		if ((semiDetailAST == null) ||
			(semiDetailAST.getType() != TokenTypes.SEMI)) {

			return null;
		}

		DetailAST exprDetailAST = semiDetailAST.getPreviousSibling();

		if ((exprDetailAST.getType() != TokenTypes.EXPR) ||
			!equals(exprDetailAST.getFirstChild(), methodCallDetailAST)) {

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

		DetailAST methodCallDetailAST = nextSiblingDetailAST.getFirstChild();

		if ((methodCallDetailAST.getType() != TokenTypes.METHOD_CALL) ||
			!Objects.equals(getMethodName(methodCallDetailAST), "appendTail") ||
			!Objects.equals(
				getVariableName(methodCallDetailAST), matcherName)) {

			return null;
		}

		DetailAST identDetailAST = _getIdentDetailAST(
			getFirstParameterExprDetailAST(methodCallDetailAST));

		if ((identDetailAST == null) ||
			!builderName.equals(identDetailAST.getText())) {

			return null;
		}

		return identDetailAST;
	}

	private String _getFindMatcherName(DetailAST detailAST) {
		DetailAST exprDetailAST = detailAST.findFirstToken(TokenTypes.EXPR);

		DetailAST methodCallDetailAST = exprDetailAST.getFirstChild();

		if ((methodCallDetailAST.getType() != TokenTypes.METHOD_CALL) ||
			!Objects.equals(getMethodName(methodCallDetailAST), "find")) {

			return null;
		}

		List<DetailAST> parameterExprDetailASTs = getParameterExprDetailASTs(
			methodCallDetailAST);

		if (!parameterExprDetailASTs.isEmpty()) {
			return null;
		}

		DetailAST dotDetailAST = methodCallDetailAST.findFirstToken(
			TokenTypes.DOT);

		if (dotDetailAST == null) {
			return null;
		}

		DetailAST firstChildDetailAST = dotDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.IDENT) {
			return null;
		}

		return firstChildDetailAST.getText();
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

		DetailAST rcurlyDetailAST = slistDetailAST.getLastChild();

		int endLineNumber = rcurlyDetailAST.getLineNo();

		for (DetailAST identDetailAST :
				getVariableCallerDetailASTs(
					variableDefinitionDetailAST, builderName)) {

			if (equals(identDetailAST, appendTailIdentDetailAST) ||
				equals(identDetailAST, builderIdentDetailAST)) {

				continue;
			}

			if ((identDetailAST.getLineNo() <= endLineNumber) ||
				!_isToStringCall(identDetailAST)) {

				return false;
			}
		}

		return true;
	}

	private boolean _isFreshMatcher(DetailAST detailAST, String matcherName) {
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

		for (DetailAST identDetailAST :
				getVariableCallerDetailASTs(
					variableDefinitionDetailAST, matcherName)) {

			if (identDetailAST.getLineNo() < detailAST.getLineNo()) {
				return false;
			}
		}

		return true;
	}

	private boolean _isNewEmptyBuilder(DetailAST variableDefinitionDetailAST) {
		DetailAST assignDetailAST = variableDefinitionDetailAST.findFirstToken(
			TokenTypes.ASSIGN);

		if (assignDetailAST == null) {
			return false;
		}

		DetailAST exprDetailAST = assignDetailAST.getFirstChild();

		DetailAST literalNewDetailAST = exprDetailAST.getFirstChild();

		if ((literalNewDetailAST == null) ||
			(literalNewDetailAST.getType() != TokenTypes.LITERAL_NEW)) {

			return false;
		}

		String typeName = getName(literalNewDetailAST);

		if ((!Objects.equals(typeName, "StringBuffer") &&
			 !Objects.equals(typeName, "StringBuilder")) ||
			(literalNewDetailAST.findFirstToken(TokenTypes.ELIST) == null)) {

			return false;
		}

		List<DetailAST> parameterExprDetailASTs = getParameterExprDetailASTs(
			literalNewDetailAST);

		if (parameterExprDetailASTs.isEmpty()) {
			return true;
		}

		if (parameterExprDetailASTs.size() > 1) {
			return false;
		}

		DetailAST parameterExprDetailAST = parameterExprDetailASTs.get(0);

		DetailAST firstChildDetailAST = parameterExprDetailAST.getFirstChild();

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