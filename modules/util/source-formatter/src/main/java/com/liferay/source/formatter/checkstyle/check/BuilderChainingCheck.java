/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.checkstyle.check;

import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.source.formatter.checkstyle.util.DetailASTUtil;
import com.liferay.source.formatter.parser.JavaClass;
import com.liferay.source.formatter.parser.JavaMethod;
import com.liferay.source.formatter.parser.JavaSignature;
import com.liferay.source.formatter.parser.JavaTerm;

import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;
import com.puppycrawl.tools.checkstyle.utils.TokenUtil;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * @author Alan Huang
 */
public class BuilderChainingCheck extends BaseCheck {

	@Override
	public int[] getDefaultTokens() {
		return new int[] {TokenTypes.VARIABLE_DEF};
	}

	@Override
	protected void doVisitToken(DetailAST detailAST) {
		DetailAST parentDetailAST = detailAST.getParent();

		if (parentDetailAST.getType() != TokenTypes.SLIST) {
			return;
		}

		String typeName = getTypeName(detailAST, false);

		if (!typeName.equals("Builder") && !typeName.endsWith(".Builder")) {
			return;
		}

		DetailAST assignDetailAST = detailAST.findFirstToken(TokenTypes.ASSIGN);

		if ((assignDetailAST == null) ||
			!typeName.equals(
				_getNewInstanceTypeName(assignDetailAST.getFirstChild()))) {

			return;
		}

		Set<String> chainableMethodNames = _getChainableMethodNames(
			detailAST, typeName);

		if (chainableMethodNames.isEmpty()) {
			return;
		}

		String variableName = getName(detailAST);

		List<DetailAST> variableCallerDetailASTs = getVariableCallerDetailASTs(
			detailAST, variableName);

		int count = 0;

		DetailAST nextSiblingDetailAST = detailAST.getNextSibling();

		while (true) {
			nextSiblingDetailAST = nextSiblingDetailAST.getNextSibling();

			if ((nextSiblingDetailAST == null) ||
				(nextSiblingDetailAST.getType() == TokenTypes.RCURLY)) {

				return;
			}

			if (nextSiblingDetailAST.getType() == TokenTypes.SEMI) {
				continue;
			}

			DetailAST statementDetailAST = nextSiblingDetailAST;

			List<DetailAST> statementVariableCallerDetailASTs = ListUtil.filter(
				variableCallerDetailASTs,
				variableCallerDetailAST -> _isDescendant(
					variableCallerDetailAST, statementDetailAST));

			if (statementVariableCallerDetailASTs.size() != 1) {
				return;
			}

			count++;

			DetailAST variableCallerDetailAST =
				statementVariableCallerDetailASTs.get(0);

			if (_isMethodCallStatement(
					chainableMethodNames, statementDetailAST,
					variableCallerDetailAST)) {

				continue;
			}

			if ((count == 1) || (count != variableCallerDetailASTs.size()) ||
				!_isBuildMethodCall(variableCallerDetailAST) ||
				_hasConditionalExecution(
					variableCallerDetailAST, statementDetailAST)) {

				return;
			}

			log(
				detailAST, _MSG_CHAIN_METHOD_CALLS, variableName,
				detailAST.getLineNo(), variableCallerDetailAST.getLineNo());

			return;
		}
	}

	private DetailAST _getBuilderClassDefinitionDetailAST(
		DetailAST classDefinitionDetailAST) {

		DetailAST objBlockDetailAST = classDefinitionDetailAST.findFirstToken(
			TokenTypes.OBJBLOCK);

		if (objBlockDetailAST == null) {
			return null;
		}

		List<DetailAST> childClassDefinitionDetailASTs = getAllChildTokens(
			objBlockDetailAST, false, TokenTypes.CLASS_DEF);

		for (DetailAST childClassDefinitionDetailAST :
				childClassDefinitionDetailASTs) {

			if (Objects.equals(
					getName(childClassDefinitionDetailAST), "Builder")) {

				return childClassDefinitionDetailAST;
			}
		}

		return null;
	}

	private DetailAST _getBuilderClassDefinitionDetailAST(
		DetailAST detailAST, String typeName) {

		if (typeName.equals("Builder")) {
			DetailAST parentDetailAST = detailAST.getParent();

			while (parentDetailAST != null) {
				if (TokenUtil.isOfType(
						parentDetailAST, TokenTypes.CLASS_DEF,
						TokenTypes.ENUM_DEF, TokenTypes.INTERFACE_DEF)) {

					if (Objects.equals(getName(parentDetailAST), "Builder")) {
						return parentDetailAST;
					}

					DetailAST builderClassDefinitionDetailAST =
						_getBuilderClassDefinitionDetailAST(parentDetailAST);

					if (builderClassDefinitionDetailAST != null) {
						return builderClassDefinitionDetailAST;
					}
				}

				parentDetailAST = parentDetailAST.getParent();
			}

			return null;
		}

		String outerTypeName = StringUtil.removeLast(typeName, ".Builder");

		int x = outerTypeName.lastIndexOf(".");

		if (x != -1) {
			outerTypeName = outerTypeName.substring(x + 1);
		}

		DetailAST rootDetailAST = detailAST;

		while (rootDetailAST.getParent() != null) {
			rootDetailAST = rootDetailAST.getParent();
		}

		List<DetailAST> classDefinitionDetailASTs = getAllChildTokens(
			rootDetailAST, true, TokenTypes.CLASS_DEF, TokenTypes.ENUM_DEF,
			TokenTypes.INTERFACE_DEF);

		for (DetailAST classDefinitionDetailAST : classDefinitionDetailASTs) {
			if (Objects.equals(
					getName(classDefinitionDetailAST), outerTypeName)) {

				return _getBuilderClassDefinitionDetailAST(
					classDefinitionDetailAST);
			}
		}

		return null;
	}

	private Set<String> _getChainableMethodNames(
		DetailAST builderClassDefinitionDetailAST) {

		Set<String> chainableMethodNames = new HashSet<>();

		Set<String> unchainableMethodNames = new HashSet<>();

		DetailAST objBlockDetailAST =
			builderClassDefinitionDetailAST.findFirstToken(TokenTypes.OBJBLOCK);

		List<DetailAST> methodDefinitionDetailASTs = getAllChildTokens(
			objBlockDetailAST, false, TokenTypes.METHOD_DEF);

		for (DetailAST methodDefinitionDetailAST : methodDefinitionDetailASTs) {
			String returnTypeName = getTypeName(
				methodDefinitionDetailAST, false);

			if (returnTypeName.equals("Builder") ||
				returnTypeName.endsWith(".Builder")) {

				chainableMethodNames.add(getName(methodDefinitionDetailAST));
			}
			else {
				unchainableMethodNames.add(getName(methodDefinitionDetailAST));
			}
		}

		chainableMethodNames.removeAll(unchainableMethodNames);

		return chainableMethodNames;
	}

	private Set<String> _getChainableMethodNames(
		DetailAST detailAST, String typeName) {

		DetailAST builderClassDefinitionDetailAST =
			_getBuilderClassDefinitionDetailAST(detailAST, typeName);

		if (builderClassDefinitionDetailAST != null) {
			return _getChainableMethodNames(builderClassDefinitionDetailAST);
		}

		Set<String> chainableMethodNames = new HashSet<>();

		String fullyQualifiedTypeName = getFullyQualifiedTypeName(
			typeName, detailAST, true);

		if (fullyQualifiedTypeName == null) {
			return chainableMethodNames;
		}

		JavaClass javaClass = getJavaClass(
			getAbsolutePath(),
			StringUtil.removeLast(fullyQualifiedTypeName, ".Builder"));

		if (javaClass == null) {
			return chainableMethodNames;
		}

		Set<String> unchainableMethodNames = new HashSet<>();

		for (JavaTerm javaTerm : javaClass.getChildJavaTerms()) {
			if (!(javaTerm instanceof JavaClass) ||
				!Objects.equals(javaTerm.getName(), "Builder")) {

				continue;
			}

			JavaClass builderJavaClass = (JavaClass)javaTerm;

			for (JavaTerm builderJavaTerm :
					builderJavaClass.getChildJavaTerms()) {

				if (!(builderJavaTerm instanceof JavaMethod) ||
					!builderJavaTerm.isPublic()) {

					continue;
				}

				JavaMethod javaMethod = (JavaMethod)builderJavaTerm;

				JavaSignature javaSignature = javaMethod.getSignature();

				String returnType = javaSignature.getReturnType();

				if (returnType.matches("Builder(<.*>)?")) {
					chainableMethodNames.add(javaMethod.getName());
				}
				else {
					unchainableMethodNames.add(javaMethod.getName());
				}
			}
		}

		chainableMethodNames.removeAll(unchainableMethodNames);

		return chainableMethodNames;
	}

	private String _getNewInstanceTypeName(DetailAST detailAST) {
		while (detailAST.getType() != TokenTypes.LITERAL_NEW) {
			if (!TokenUtil.isOfType(
					detailAST, TokenTypes.EXPR, TokenTypes.METHOD_CALL)) {

				return null;
			}

			DetailAST firstChildDetailAST = detailAST.getFirstChild();

			if ((detailAST.getType() == TokenTypes.METHOD_CALL) &&
				(firstChildDetailAST.getType() == TokenTypes.DOT)) {

				firstChildDetailAST = firstChildDetailAST.getFirstChild();
			}

			detailAST = firstChildDetailAST;
		}

		if (detailAST.findFirstToken(TokenTypes.OBJBLOCK) != null) {
			return null;
		}

		return DetailASTUtil.getBaseTypeName(detailAST.getFirstChild());
	}

	private boolean _hasConditionalExecution(
		DetailAST detailAST, DetailAST statementDetailAST) {

		while (true) {
			detailAST = detailAST.getParent();

			if (TokenUtil.isOfType(
					detailAST, TokenTypes.LAMBDA, TokenTypes.LAND,
					TokenTypes.LITERAL_DO, TokenTypes.LITERAL_FOR,
					TokenTypes.LITERAL_WHILE, TokenTypes.LOR,
					TokenTypes.OBJBLOCK, TokenTypes.QUESTION,
					TokenTypes.SLIST)) {

				return true;
			}

			if (equals(detailAST, statementDetailAST)) {
				return false;
			}
		}
	}

	private boolean _isBuildMethodCall(DetailAST variableCallerDetailAST) {
		DetailAST parentDetailAST = variableCallerDetailAST.getParent();

		if ((parentDetailAST.getType() != TokenTypes.DOT) ||
			!equals(parentDetailAST.getFirstChild(), variableCallerDetailAST)) {

			return false;
		}

		DetailAST lastChildDetailAST = parentDetailAST.getLastChild();

		if (!Objects.equals(lastChildDetailAST.getText(), "build")) {
			return false;
		}

		DetailAST methodCallDetailAST = parentDetailAST.getParent();

		if (methodCallDetailAST.getType() != TokenTypes.METHOD_CALL) {
			return false;
		}

		DetailAST elistDetailAST = methodCallDetailAST.findFirstToken(
			TokenTypes.ELIST);

		if (elistDetailAST.getChildCount() != 0) {
			return false;
		}

		return true;
	}

	private boolean _isDescendant(
		DetailAST detailAST, DetailAST ancestorDetailAST) {

		while (detailAST != null) {
			if (equals(detailAST, ancestorDetailAST)) {
				return true;
			}

			detailAST = detailAST.getParent();
		}

		return false;
	}

	private boolean _isMethodCallStatement(
		Set<String> chainableMethodNames, DetailAST statementDetailAST,
		DetailAST variableCallerDetailAST) {

		if (statementDetailAST.getType() != TokenTypes.EXPR) {
			return false;
		}

		DetailAST methodCallDetailAST = statementDetailAST.getFirstChild();

		while (methodCallDetailAST.getType() == TokenTypes.METHOD_CALL) {
			if (!chainableMethodNames.contains(
					getMethodName(methodCallDetailAST))) {

				return false;
			}

			DetailAST dotDetailAST = methodCallDetailAST.getFirstChild();

			if (dotDetailAST.getType() != TokenTypes.DOT) {
				return false;
			}

			methodCallDetailAST = dotDetailAST.getFirstChild();
		}

		return equals(methodCallDetailAST, variableCallerDetailAST);
	}

	private static final String _MSG_CHAIN_METHOD_CALLS = "method.calls.chain";

}