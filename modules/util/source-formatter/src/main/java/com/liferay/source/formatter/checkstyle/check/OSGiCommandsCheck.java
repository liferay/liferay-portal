/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.checkstyle.check;

import com.liferay.petra.string.CharPool;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;

import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.FullIdent;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;
import com.puppycrawl.tools.checkstyle.utils.AnnotationUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Kevin Lee
 */
public class OSGiCommandsCheck extends BaseCheck {

	@Override
	public int[] getDefaultTokens() {
		return new int[] {TokenTypes.CLASS_DEF};
	}

	@Override
	protected void doVisitToken(DetailAST detailAST) {
		if (!isDirectChildOfCompilationUnit(detailAST)) {
			return;
		}

		_checkRegisterServiceCalls(detailAST);

		DetailAST objBlockDetailAST = detailAST.findFirstToken(
			TokenTypes.OBJBLOCK);

		if (objBlockDetailAST == null) {
			return;
		}

		List<String> importNames = getImportNames(detailAST);

		if (!importNames.contains(
				"org.osgi.service.component.annotations.Component")) {

			return;
		}

		DetailAST annotationDetailAST = AnnotationUtil.getAnnotation(
			detailAST, "Component");

		if (annotationDetailAST == null) {
			return;
		}

		DetailAST annotationMemberValuePairDetailAST =
			getAnnotationMemberValuePairDetailAST(
				annotationDetailAST, "property");

		if (annotationMemberValuePairDetailAST == null) {
			return;
		}

		DetailAST propertyDetailAST =
			annotationMemberValuePairDetailAST.findFirstToken(
				TokenTypes.ANNOTATION_ARRAY_INIT);

		if (propertyDetailAST == null) {
			propertyDetailAST = annotationMemberValuePairDetailAST;
		}

		List<String> osgiCommandFunctions = _getProperties(
			detailAST, propertyDetailAST, "osgi.command.function");
		List<String> osgiCommandScopes = _getProperties(
			detailAST, propertyDetailAST, "osgi.command.scope");

		if (!_isOSGiCommands(detailAST)) {
			if (!osgiCommandFunctions.isEmpty() ||
				!osgiCommandScopes.isEmpty()) {

				log(detailAST, _MSG_MISSING_OSGI_COMMANDS_IMPLEMENTATION);
			}

			return;
		}

		if (osgiCommandScopes.isEmpty() || (osgiCommandScopes.size() != 1)) {
			return;
		}

		_checkClassName(detailAST, osgiCommandScopes.get(0));

		List<DetailAST> methodDefinitionDetailASTs = getAllChildTokens(
			objBlockDetailAST, false, TokenTypes.METHOD_DEF);

		methodDefinitionDetailASTs = ListUtil.filter(
			methodDefinitionDetailASTs,
			methodDefinitionDetailAST -> {
				DetailAST modifiersDetailAST =
					methodDefinitionDetailAST.findFirstToken(
						TokenTypes.MODIFIERS);

				return modifiersDetailAST.branchContains(
					TokenTypes.LITERAL_PUBLIC);
			});

		_checkIncorrectPublicMethodName(
			methodDefinitionDetailASTs, osgiCommandFunctions);
		_checkMissingUnimplementedMethod(
			detailAST, methodDefinitionDetailASTs, osgiCommandFunctions);

		if (importNames.contains(
				"org.osgi.service.component.annotations.Reference")) {

			_checkVariableDeclaration(objBlockDetailAST);
		}
	}

	private void _checkClassName(DetailAST detailAST, String osgiCommandScope) {
		String className = getName(detailAST);

		if (!StringUtil.equalsIgnoreCase(
				className, osgiCommandScope + "OSGiCommands")) {

			log(detailAST, _MSG_INCORRECT_CLASS_NAME);
		}
	}

	private void _checkIncorrectPublicMethodName(
		List<DetailAST> methodDefinitionDetailASTs,
		List<String> osgiCommandFunctions) {

		for (DetailAST methodDefinitionDetailAST : methodDefinitionDetailASTs) {
			String methodName = getName(methodDefinitionDetailAST);

			if (osgiCommandFunctions.contains(methodName)) {
				continue;
			}

			log(methodDefinitionDetailAST, _MSG_INCORRECT_PUBLIC_METHOD_NAME);
		}
	}

	private void _checkMissingUnimplementedMethod(
		DetailAST detailAST, List<DetailAST> methodDefinitionDetailASTs,
		List<String> osgiCommandFunctions) {

		List<String> methodNames = new ArrayList<>();

		for (DetailAST methodDefinitionDetailAST : methodDefinitionDetailASTs) {
			String methodName = getName(methodDefinitionDetailAST);

			if (methodNames.contains(methodName)) {
				continue;
			}

			methodNames.add(methodName);
		}

		for (String osgiCommandFunction : osgiCommandFunctions) {
			if (methodNames.contains(osgiCommandFunction)) {
				continue;
			}

			log(
				detailAST, _MSG_MISSING_IMPLEMENTED_COMMAND_FUNCTION,
				osgiCommandFunction);
		}
	}

	private void _checkRegisterServiceCalls(DetailAST detailAST) {
		for (DetailAST methodCallDetailAST :
				getAllChildTokens(detailAST, true, TokenTypes.METHOD_CALL)) {

			if (!StringUtil.equals(
					getMethodName(methodCallDetailAST), "registerService")) {

				continue;
			}

			List<DetailAST> parameterExprDetailASTs =
				getParameterExprDetailASTs(methodCallDetailAST);

			if ((parameterExprDetailASTs.size() != 3) ||
				!_hasOSGiCommandProperty(parameterExprDetailASTs.get(2))) {

				continue;
			}

			DetailAST serviceTypeExprDetailAST = parameterExprDetailASTs.get(0);

			FullIdent fullIdent = FullIdent.createFullIdent(
				serviceTypeExprDetailAST.getFirstChild());

			if (StringUtil.equals(fullIdent.getText(), "OSGiCommands.class")) {
				continue;
			}

			log(methodCallDetailAST, _MSG_INCORRECT_SERVICE_TYPE);
		}
	}

	private void _checkVariableDeclaration(DetailAST detailAST) {
		List<DetailAST> variableDefinitionDetailASTs = getAllChildTokens(
			detailAST, false, TokenTypes.VARIABLE_DEF);

		for (DetailAST variableDefinitionDetailAST :
				variableDefinitionDetailASTs) {

			if (!AnnotationUtil.containsAnnotation(
					variableDefinitionDetailAST, "Reference")) {

				continue;
			}

			String typeName = getTypeName(variableDefinitionDetailAST, false);

			if (!typeName.endsWith("OSGiCommands")) {
				continue;
			}

			log(variableDefinitionDetailAST, _MSG_AVOID_OSGI_REFERENCE);
		}
	}

	private String _getConstantValue(
		DetailAST classDefinitionDetailAST, String variableName) {

		DetailAST objBlockDetailAST = classDefinitionDetailAST.findFirstToken(
			TokenTypes.OBJBLOCK);

		for (DetailAST variableDefinitionDetailAST :
				getAllChildTokens(
					objBlockDetailAST, false, TokenTypes.VARIABLE_DEF)) {

			if (!variableName.equals(getName(variableDefinitionDetailAST))) {
				continue;
			}

			DetailAST modifiersDetailAST =
				variableDefinitionDetailAST.findFirstToken(
					TokenTypes.MODIFIERS);

			if (!modifiersDetailAST.branchContains(TokenTypes.FINAL) ||
				!modifiersDetailAST.branchContains(TokenTypes.LITERAL_STATIC)) {

				return null;
			}

			DetailAST assignDetailAST =
				variableDefinitionDetailAST.findFirstToken(TokenTypes.ASSIGN);

			if (assignDetailAST == null) {
				return null;
			}

			DetailAST expressionDetailAST = assignDetailAST.findFirstToken(
				TokenTypes.EXPR);

			if (expressionDetailAST == null) {
				return null;
			}

			return _getStringValue(
				classDefinitionDetailAST, expressionDetailAST.getFirstChild());
		}

		return null;
	}

	private List<String> _getProperties(
		DetailAST classDefinitionDetailAST, DetailAST detailAST, String name) {

		List<String> osgiCommandProperties = new ArrayList<>();

		for (DetailAST expressionDetailAST :
				getAllChildTokens(detailAST, false, TokenTypes.EXPR)) {

			String value = _getStringValue(
				classDefinitionDetailAST, expressionDetailAST.getFirstChild());

			if (value == null) {
				continue;
			}

			String[] property = StringUtil.split(value, CharPool.EQUAL);

			if ((property.length < 2) || !property[0].equals(name)) {
				continue;
			}

			osgiCommandProperties.add(property[1]);
		}

		return osgiCommandProperties;
	}

	private String _getStringValue(
		DetailAST classDefinitionDetailAST, DetailAST detailAST) {

		if (detailAST.getType() == TokenTypes.DOT) {
			FullIdent fullIdent = FullIdent.createFullIdent(detailAST);

			String[] names = StringUtil.split(
				fullIdent.getText(), CharPool.PERIOD);

			if ((names.length != 2) ||
				!names[0].equals(getName(classDefinitionDetailAST))) {

				return null;
			}

			return _getConstantValue(classDefinitionDetailAST, names[1]);
		}

		if (detailAST.getType() == TokenTypes.IDENT) {
			return _getConstantValue(
				classDefinitionDetailAST, detailAST.getText());
		}

		if (detailAST.getType() == TokenTypes.STRING_LITERAL) {
			return StringUtil.unquote(detailAST.getText());
		}

		if (detailAST.getType() != TokenTypes.PLUS) {
			return null;
		}

		String leftValue = _getStringValue(
			classDefinitionDetailAST, detailAST.getFirstChild());

		if (leftValue == null) {
			return null;
		}

		String rightValue = _getStringValue(
			classDefinitionDetailAST, detailAST.getLastChild());

		if (rightValue == null) {
			return null;
		}

		return leftValue + rightValue;
	}

	private boolean _hasOSGiCommandProperty(DetailAST detailAST) {
		for (DetailAST stringLiteralDetailAST :
				getAllChildTokens(detailAST, true, TokenTypes.STRING_LITERAL)) {

			String value = StringUtil.unquote(stringLiteralDetailAST.getText());

			if (value.startsWith("osgi.command.function") ||
				value.startsWith("osgi.command.scope")) {

				return true;
			}
		}

		DetailAST firstChildDetailAST = detailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.IDENT) {
			return false;
		}

		DetailAST variableDefinitionDetailAST = getVariableDefinitionDetailAST(
			firstChildDetailAST, firstChildDetailAST.getText(), false);

		if (variableDefinitionDetailAST == null) {
			return false;
		}

		DetailAST assignDetailAST = variableDefinitionDetailAST.findFirstToken(
			TokenTypes.ASSIGN);

		if (assignDetailAST == null) {
			return false;
		}

		return _hasOSGiCommandProperty(assignDetailAST);
	}

	private boolean _isOSGiCommands(DetailAST detailAST) {
		DetailAST implementsClauseDetailAST = detailAST.findFirstToken(
			TokenTypes.IMPLEMENTS_CLAUSE);

		if (implementsClauseDetailAST == null) {
			return false;
		}

		List<String> implementedClassNames = getNames(
			implementsClauseDetailAST, false);

		return implementedClassNames.contains("OSGiCommands");
	}

	private static final String _MSG_AVOID_OSGI_REFERENCE =
		"osgi.reference.avoid";

	private static final String _MSG_INCORRECT_CLASS_NAME =
		"class.name.incorrect";

	private static final String _MSG_INCORRECT_PUBLIC_METHOD_NAME =
		"public.method.name.incorrect";

	private static final String _MSG_INCORRECT_SERVICE_TYPE =
		"service.type.incorrect";

	private static final String _MSG_MISSING_IMPLEMENTED_COMMAND_FUNCTION =
		"implemented.command.function.missing";

	private static final String _MSG_MISSING_OSGI_COMMANDS_IMPLEMENTATION =
		"osgi.commands.implementation.missing";

}