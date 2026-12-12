/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.check;

import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;
import com.liferay.source.formatter.check.util.JavaSourceUtil;
import com.liferay.source.formatter.check.util.SourceUtil;
import com.liferay.source.formatter.parser.JavaClass;
import com.liferay.source.formatter.parser.JavaClassParser;
import com.liferay.source.formatter.parser.JavaTerm;
import com.liferay.source.formatter.util.FileUtil;

import java.io.File;

import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Shuyang Zhou
 */
public class JavaScreenNavigationEntryKeyCheck extends BaseJavaTermCheck {

	@Override
	public boolean isLiferaySourceCheck() {
		return true;
	}

	@Override
	protected String doProcess(
			String fileName, String absolutePath, JavaTerm javaTerm,
			String fileContent)
		throws Exception {

		String javaTermContent = javaTerm.getContent();

		if (isSubrepository() || absolutePath.contains("/workspaces/") ||
			!Objects.equals(javaTerm.getName(), "getEntryKey")) {

			return javaTermContent;
		}

		JavaClass javaClass = javaTerm.getParentJavaClass();

		if ((javaClass.getParentJavaClass() != null) ||
			javaClass.isAnonymous()) {

			return javaTermContent;
		}

		Matcher matcher = _getEntryKeyMethodPattern.matcher(javaTermContent);

		if (matcher.matches() &&
			_inheritsDefaultEntryKey(absolutePath, javaClass)) {

			return StringPool.BLANK;
		}

		return javaTermContent;
	}

	@Override
	protected String[] getCheckableJavaTermNames() {
		return new String[] {JAVA_METHOD};
	}

	private File _getJavaFile(
		String absolutePath, String className, String packageName) {

		int index = className.lastIndexOf(CharPool.PERIOD);

		if (index == -1) {
			return null;
		}

		if (packageName.equals(className.substring(0, index))) {
			File file = new File(absolutePath);

			file = new File(
				file.getParentFile(), className.substring(index + 1) + ".java");

			if (file.isFile()) {
				return file;
			}
		}

		if (!className.startsWith("com.liferay.")) {
			return null;
		}

		return JavaSourceUtil.getJavaFile(
			className, SourceUtil.getRootDirName(absolutePath),
			getBundleSymbolicNamesMap(absolutePath));
	}

	private boolean _inheritsDefaultEntryKey(
			String absolutePath, JavaClass javaClass)
		throws Exception {

		boolean screenNavigationEntry = false;

		while (true) {
			for (String implementedClassName :
					javaClass.getImplementedClassNames(true)) {

				String className = _removeTypeArguments(implementedClassName);

				if (className.equals(_CLASS_NAME_SCREEN_NAVIGATION_ENTRY)) {
					screenNavigationEntry = true;
				}
				else if (!className.equals(
							_CLASS_NAME_SCREEN_NAVIGATION_CATEGORY)) {

					return false;
				}
			}

			List<String> extendedClassNames = javaClass.getExtendedClassNames(
				true);

			if (extendedClassNames.isEmpty()) {
				return screenNavigationEntry;
			}

			File file = _getJavaFile(
				absolutePath, _removeTypeArguments(extendedClassNames.get(0)),
				javaClass.getPackageName());

			if (file == null) {
				return false;
			}

			absolutePath = SourceUtil.getAbsolutePath(file);

			javaClass = JavaClassParser.parseJavaClass(
				absolutePath, FileUtil.read(file));

			for (JavaTerm childJavaTerm : javaClass.getChildJavaTerms()) {
				if (!childJavaTerm.isJavaMethod() ||
					!Objects.equals(childJavaTerm.getName(), "getEntryKey")) {

					continue;
				}

				Matcher matcher = _getEntryKeyMethodPattern.matcher(
					childJavaTerm.getContent());

				if (!matcher.matches()) {
					return false;
				}
			}
		}
	}

	private String _removeTypeArguments(String className) {
		int index = className.indexOf(CharPool.LESS_THAN);

		if (index == -1) {
			return className;
		}

		return className.substring(0, index);
	}

	private static final String _CLASS_NAME_SCREEN_NAVIGATION_CATEGORY =
		"com.liferay.frontend.taglib.servlet.taglib.ScreenNavigationCategory";

	private static final String _CLASS_NAME_SCREEN_NAVIGATION_ENTRY =
		"com.liferay.frontend.taglib.servlet.taglib.ScreenNavigationEntry";

	private static final Pattern _getEntryKeyMethodPattern = Pattern.compile(
		"\\s*@Override\\s+public String getEntryKey\\(\\) \\{\\s*return " +
			"getCategoryKey\\(\\);\\s*\\}\\s*");

}