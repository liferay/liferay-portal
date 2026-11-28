/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.check;

import com.liferay.petra.string.StringPool;
import com.liferay.source.formatter.parser.JavaClass;
import com.liferay.source.formatter.parser.JavaTerm;

import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Shuyang Zhou
 */
public class JavaPanelAppPortletIdCheck extends BaseJavaTermCheck {

	@Override
	public boolean isLiferaySourceCheck() {
		return true;
	}

	@Override
	protected String doProcess(
		String fileName, String absolutePath, JavaTerm javaTerm,
		String fileContent) {

		String javaTermContent = javaTerm.getContent();

		if (isSubrepository() || absolutePath.contains("/workspaces/") ||
			!Objects.equals(javaTerm.getName(), "getPortletId")) {

			return javaTermContent;
		}

		JavaClass javaClass = javaTerm.getParentJavaClass();

		if (javaClass.isAnonymous() ||
			(javaClass.getParentJavaClass() != null) ||
			!_isPanelApp(javaClass)) {

			return javaTermContent;
		}

		Matcher matcher = _getPortletIdMethodPattern.matcher(javaTermContent);

		if (!matcher.matches()) {
			return javaTermContent;
		}

		String portletVariableName = _getPortletVariableName(javaClass);

		if (portletVariableName == null) {
			return javaTermContent;
		}

		String portletId = _removeWhitespace(matcher.group(1));

		for (JavaTerm childJavaTerm : javaClass.getChildJavaTerms()) {
			if (!childJavaTerm.isJavaVariable() ||
				!Objects.equals(childJavaTerm.getName(), portletVariableName)) {

				continue;
			}

			matcher = _portletVariablePattern.matcher(
				childJavaTerm.getContent());

			if (matcher.matches() &&
				portletId.equals(_removeWhitespace(matcher.group(1)))) {

				return StringPool.BLANK;
			}
		}

		return javaTermContent;
	}

	@Override
	protected String[] getCheckableJavaTermNames() {
		return new String[] {JAVA_METHOD};
	}

	private String _getPortletVariableName(JavaClass javaClass) {
		for (JavaTerm javaTerm : javaClass.getChildJavaTerms()) {
			if (!javaTerm.isJavaMethod() ||
				!Objects.equals(javaTerm.getName(), "getPortlet")) {

				continue;
			}

			Matcher matcher = _getPortletMethodPattern.matcher(
				javaTerm.getContent());

			if (matcher.matches()) {
				return matcher.group(1);
			}
		}

		return null;
	}

	private boolean _isPanelApp(JavaClass javaClass) {
		List<String> implementedClassNames =
			javaClass.getImplementedClassNames();

		if (implementedClassNames.contains("PanelApp")) {
			return true;
		}

		for (String extendedClassName : javaClass.getExtendedClassNames()) {
			if (extendedClassName.endsWith("PanelApp")) {
				return true;
			}
		}

		return false;
	}

	private String _removeWhitespace(String s) {
		return s.replaceAll("\\s+", StringPool.BLANK);
	}

	private static final Pattern _getPortletIdMethodPattern = Pattern.compile(
		"\\s*@Override\\s+public String getPortletId\\(\\) \\{\\s*return " +
			"([^;]+);\\s*\\}\\s*");
	private static final Pattern _getPortletMethodPattern = Pattern.compile(
		"\\s*@Override\\s+public Portlet getPortlet\\(\\) \\{\\s*return " +
			"(\\w+);\\s*\\}\\s*");
	private static final Pattern _portletVariablePattern = Pattern.compile(
		"\\s*@Reference\\(\\s*target = \"\\(jakarta\\.portlet\\.name=\" \\+" +
			"\\s*([^\"]+?)\\s*\\+ \"\\)\"\\s*\\)\\s+" +
				"private Portlet \\w+;\\s*");

}