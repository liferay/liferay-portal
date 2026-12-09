/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.internal.checker;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import groovy.lang.Script;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;

import java.text.DateFormat;
import java.text.SimpleDateFormat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.time.DateUtils;

import org.codehaus.groovy.ast.ClassCodeVisitorSupport;
import org.codehaus.groovy.ast.ClassNode;
import org.codehaus.groovy.ast.MethodNode;
import org.codehaus.groovy.ast.expr.MethodCallExpression;
import org.codehaus.groovy.ast.expr.StaticMethodCallExpression;
import org.codehaus.groovy.ast.stmt.Statement;
import org.codehaus.groovy.classgen.GeneratorContext;
import org.codehaus.groovy.control.CompilePhase;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.SourceUnit;
import org.codehaus.groovy.control.customizers.CompilationCustomizer;
import org.codehaus.groovy.control.customizers.SecureASTCustomizer;
import org.codehaus.groovy.syntax.Types;

/**
 * @author Marcos Martins
 */
public class UserSegmentsEntryMembershipChecker {

	public static boolean isMember(
		String filterString, Map<String, Object> userAttributes) {

		List<Object> values = new ArrayList<>();

		String template = _buildGroovyTemplate(filterString, values);

		Class<?> clazz = _cachedScriptClasses.get(template);

		if (clazz == null) {
			Object lock = _locks.computeIfAbsent(template, o -> new Object());

			synchronized (lock) {
				clazz = _cachedScriptClasses.computeIfAbsent(
					template, _groovyShell.getClassLoader()::parseClass);
			}
		}

		Script script = null;

		try {
			Constructor<?> constructor = clazz.getDeclaredConstructor();

			script = (Script)constructor.newInstance();
		}
		catch (Exception exception) {
			throw new RuntimeException(
				"Unable to evaluate filter: " + filterString, exception);
		}

		Binding binding = new Binding();

		binding.setVariable(
			"CLASS_PK", String.valueOf(userAttributes.get("classPK")));
		binding.setVariable("user", _getFilteredUserAttributes(userAttributes));
		binding.setVariable("values", values);

		script.setBinding(binding);

		return (boolean)script.invokeMethod("evaluate", null);
	}

	private static String _addExpression(
		String expression, List<String> expressions) {

		expressions.add(expression);

		return "#" + (expressions.size() - 1) + "#";
	}

	private static String _addValue(Object value, List<Object> values) {
		values.add(value);

		return "values[" + (values.size() - 1) + "]";
	}

	private static String _buildGroovyTemplate(
		String filterString, List<Object> values) {

		List<String> expressions = new ArrayList<>();

		String parsedFilterString = filterString;

		parsedFilterString = _processContainsOperations(
			expressions, parsedFilterString, values);
		parsedFilterString = _processInOperations(parsedFilterString);
		parsedFilterString = _processOperations(
			expressions, parsedFilterString, values);
		parsedFilterString = _processLogicalOperations(parsedFilterString);
		parsedFilterString = _processNotOperations(parsedFilterString);

		Matcher logicalExpressionMatcher = _logicalExpressionPattern.matcher(
			parsedFilterString);

		if (!logicalExpressionMatcher.matches()) {
			throw new IllegalArgumentException(
				"Unsupported filter: " + filterString);
		}

		Matcher expressionPlaceholderMatcher =
			_expressionPlaceholderPattern.matcher(parsedFilterString);

		String expression = expressionPlaceholderMatcher.replaceAll(
			matchResult -> Matcher.quoteReplacement(
				expressions.get(GetterUtil.getInteger(matchResult.group(1)))));

		return "def evaluate() {return " + expression + " }";
	}

	private static String _getDateValueString(String input) throws Exception {
		Matcher matcher = _dateTimePattern.matcher(input);

		if (matcher.find()) {
			String group = matcher.group();

			return _dateTimeFormat.format(
				DateUtils.parseDate(group, _DATE_PATTERNS));
		}

		return null;
	}

	private static String _getFieldName(String key) {
		String fieldName = _fieldNames.get(StringUtil.trim(key));

		if (fieldName != null) {
			return fieldName;
		}

		return key;
	}

	private static Object _getFieldValue(Object value) {
		if (value == null) {
			return null;
		}

		if (value instanceof Boolean || value instanceof Date) {
			return value;
		}

		Class<?> clazz = value.getClass();

		if (clazz.isArray()) {
			List<Object> list = new ArrayList<>();

			for (int i = 0; i < Array.getLength(value); i++) {
				list.add(_getFieldValue(Array.get(value, i)));
			}

			return list.toArray();
		}

		if (Validator.isBlank(value.toString())) {
			return null;
		}

		return StringUtil.lowerCase(value.toString());
	}

	private static Map<String, Object> _getFilteredUserAttributes(
		Map<String, Object> userAttributes) {

		Map<String, Object> filteredUserAttributes = new HashMap<>();

		userAttributes.forEach(
			(key, value) -> {
				Object fieldValue = _getFieldValue(value);

				if (Validator.isNotNull(fieldValue)) {
					filteredUserAttributes.put(key, fieldValue);
				}
			});

		return filteredUserAttributes;
	}

	private static String _getValue(String input) {
		Matcher matcher = _valuePattern.matcher(input);

		if (matcher.find()) {
			return matcher.group();
		}

		return null;
	}

	private static String _processContainsOperations(
		List<String> expressions, String filterString, List<Object> values) {

		Matcher matcher = _containsOperationPattern.matcher(filterString);

		return matcher.replaceAll(
			matchResult -> {
				String fieldName = matchResult.group(1);
				String value = _addValue(
					StringUtil.lowerCase(matchResult.group(2)), values);

				return _addExpression(
					StringBundler.concat(
						"((user['", _getFieldName(fieldName),
						"']?.toLowerCase()?.indexOf(", value,
						") != null ? user['", _getFieldName(fieldName),
						"'].toLowerCase().indexOf(", value, ") : -1) >= 0)"),
					expressions);
			});
	}

	private static String _processInOperations(String filterString) {
		Matcher matcher = _inOperationPattern.matcher(filterString);

		return matcher.replaceAll(
			matchResult -> {
				String fieldName = matchResult.group(1);

				String values = matchResult.group(2);

				String[] valueArray = values.split("\\s*,\\s*");

				StringBundler replacementSB = new StringBundler(
					(4 * valueArray.length) + 1);

				replacementSB.append("(");

				for (int i = 0; i < valueArray.length; i++) {
					if (i > 0) {
						replacementSB.append(" or ");
					}

					replacementSB.append(fieldName);
					replacementSB.append(" eq ");
					replacementSB.append(valueArray[i]);
				}

				replacementSB.append(")");

				return Matcher.quoteReplacement(replacementSB.toString());
			});
	}

	private static String _processLogicalOperations(String filterString) {
		Matcher matcher = _logicalOperationPattern.matcher(filterString);

		return matcher.replaceAll(
			matchResult -> {
				String group = matchResult.group();

				return StringUtil.quote(
					_operators.get(StringUtil.trim(group)), StringPool.SPACE);
			});
	}

	private static String _processNotOperations(String filterString) {
		Matcher matcher = _notOperationPattern.matcher(filterString);

		return matcher.replaceAll("!");
	}

	private static String _processOperations(
		List<String> expressions, String filterString, List<Object> values) {

		Matcher matcher = _operationPattern.matcher(filterString);

		return matcher.replaceAll(
			matchResult -> {
				String fieldName = matchResult.group(1);
				String operator = matchResult.group(2);

				String value = _getValue(String.valueOf(matchResult.group(3)));

				if ((value == null) || Validator.isBlank(operator) ||
					Validator.isBlank(value)) {

					return Matcher.quoteReplacement(matchResult.group());
				}

				try {
					if (_getDateValueString(value) != null) {
						DateFormat dateFormat = new SimpleDateFormat(
							"yyyy-MM-dd'T'HH:mm:ss.SSSX");

						value = _addValue(dateFormat.parse(value), values);
					}
					else if (value.startsWith(StringPool.APOSTROPHE)) {
						value = _addValue(
							StringUtil.lowerCase(StringUtil.unquote(value)),
							values);
					}
				}
				catch (Exception exception) {
					throw new RuntimeException(exception);
				}

				return _addExpression(
					StringBundler.concat(
						"(user['", _getFieldName(fieldName),
						"'] instanceof Object[] ? ", value, " in user['",
						_getFieldName(fieldName), "'] : user['",
						_getFieldName(fieldName), "'] ",
						_operators.getOrDefault(operator, operator), " ", value,
						")"),
					expressions);
			});
	}

	private static final String[] _DATE_PATTERNS = {
		"yyyy-MM-dd", "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
		"yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
	};

	private static final Set<String> _allowedMethodNames = Set.of(
		"indexOf", "toLowerCase");
	private static final Map<String, Class<?>> _cachedScriptClasses =
		new ConcurrentHashMap<>();
	private static final Pattern _containsOperationPattern = Pattern.compile(
		"contains\\(((?:customField/)?\\w*), '([^')]*)'\\)");
	private static final DateFormat _dateTimeFormat = new SimpleDateFormat(
		"yyyy-MM-dd'T'HH:mm:ss.SSSZ");
	private static final Pattern _dateTimePattern = Pattern.compile(
		"\\d{4}-\\d{2}-\\d{2}(T\\d{2}:\\d{2}:\\d{2}.\\d{3}){0,1}((Z)|" +
			"((\\+|-)(\\d*))){0,1}");
	private static final Pattern _expressionPlaceholderPattern =
		Pattern.compile("#(\\d+)#");
	private static final Map<String, String> _fieldNames = HashMapBuilder.put(
		"dateModified", "modifiedDate"
	).build();

	private static final GroovyShell _groovyShell = new GroovyShell(
		new CompilerConfiguration() {
			{
				addCompilationCustomizers(
					new MethodNameCompilationCustomizer());

				addCompilationCustomizers(
					new SecureASTCustomizer() {
						{
							setImportsWhitelist(Collections.emptyList());
							setReceiversWhiteList(
								List.of(
									Date.class.getName(),
									Object.class.getName(),
									String.class.getName()));
							setTokensWhitelist(
								List.of(
									Types.COMPARE_EQUAL,
									Types.COMPARE_GREATER_THAN,
									Types.COMPARE_GREATER_THAN_EQUAL,
									Types.COMPARE_LESS_THAN,
									Types.COMPARE_LESS_THAN_EQUAL,
									Types.COMPARE_NOT_EQUAL, Types.KEYWORD_DEF,
									Types.KEYWORD_FALSE, Types.KEYWORD_IN,
									Types.KEYWORD_INSTANCEOF,
									Types.KEYWORD_TRUE, Types.LEFT_PARENTHESIS,
									Types.LEFT_SQUARE_BRACKET,
									Types.LOGICAL_AND, Types.LOGICAL_OR,
									Types.NOT, Types.RIGHT_PARENTHESIS,
									Types.RIGHT_SQUARE_BRACKET));
						}
					});
			}
		});

	private static final Pattern _inOperationPattern = Pattern.compile(
		"((?:customField/)?\\w+)\\s+in\\s+\\(\\s*" +
			"('[^']*'(?:\\s*,\\s*'[^']*')*)\\s*\\)");
	private static final Map<String, Object> _locks = new ConcurrentHashMap<>();
	private static final Pattern _logicalExpressionPattern = Pattern.compile(
		"(?:[\\s()!]|&&|\\|\\||#\\d+#)*");
	private static final Pattern _logicalOperationPattern = Pattern.compile(
		"\\s+(and|or)\\s+");
	private static final Pattern _notOperationPattern = Pattern.compile(
		"not(?=\\s*\\()");
	private static final Pattern _operationPattern = Pattern.compile(
		StringBundler.concat(
			"((?:customField/)?\\w*)\\s+(eq|ge|gt|le|lt)\\s+",
			"('([^')]*)'|false|true|CLASS_PK|",
			"\\d{4}-\\d{2}-\\d{2}(T\\d{2}:\\d{2}:\\d{2}.\\d{3}){0,1}((Z)|",
			"((\\+|\\-)(\\d*))){0,1})"));
	private static final Map<String, String> _operators = HashMapBuilder.put(
		"and", "&&"
	).put(
		"eq", "=="
	).put(
		"ge", ">="
	).put(
		"gt", ">"
	).put(
		"le", "<="
	).put(
		"lt", "<"
	).put(
		"not", "!"
	).put(
		"or", "||"
	).build();
	private static final Pattern _valuePattern = Pattern.compile(
		"'([^')]*)'|false|true|CLASS_PK|" +
			"'{0,1}\\d{4}-\\d{2}-\\d{2}(T\\d{2}:\\d{2}:\\d{2}.\\d{3})" +
				"{0,1}((Z)|((\\+|-)(\\d*))){0,1}'{0,1}");

	private static class MethodNameClassCodeVisitor
		extends ClassCodeVisitorSupport {

		public MethodNameClassCodeVisitor(SourceUnit sourceUnit) {
			_sourceUnit = sourceUnit;
		}

		@Override
		public void visitMethodCallExpression(
			MethodCallExpression methodCallExpression) {

			_checkMethodName(methodCallExpression.getMethodAsString());

			super.visitMethodCallExpression(methodCallExpression);
		}

		@Override
		public void visitStaticMethodCallExpression(
			StaticMethodCallExpression staticMethodCallExpression) {

			_checkMethodName(staticMethodCallExpression.getMethod());

			super.visitStaticMethodCallExpression(staticMethodCallExpression);
		}

		@Override
		protected SourceUnit getSourceUnit() {
			return _sourceUnit;
		}

		private void _checkMethodName(String methodName) {
			if (!_allowedMethodNames.contains(methodName)) {
				throw new SecurityException(
					"Method \"" + methodName + "\" is not allowed");
			}
		}

		private final SourceUnit _sourceUnit;

	}

	private static class MethodNameCompilationCustomizer
		extends CompilationCustomizer {

		public MethodNameCompilationCustomizer() {
			super(CompilePhase.CANONICALIZATION);
		}

		@Override
		public void call(
			SourceUnit sourceUnit, GeneratorContext generatorContext,
			ClassNode classNode) {

			MethodNameClassCodeVisitor methodNameClassCodeVisitor =
				new MethodNameClassCodeVisitor(sourceUnit);

			for (MethodNode methodNode :
					classNode.getDeclaredMethods("evaluate")) {

				Statement statement = methodNode.getCode();

				if (statement == null) {
					continue;
				}

				statement.visit(methodNameClassCodeVisitor);
			}
		}

	}

}