/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.processor;

import com.liferay.petra.string.StringBundler;

import org.junit.Test;

/**
 * @author Hugo Huijser
 */
public class JavaSourceProcessorTest extends BaseSourceProcessorTestCase {

	@Test
	public void testAnnotationParameterImports() throws Exception {
		test("AnnotationParameterImports.testjava");
	}

	@Test
	public void testAnonymousInnerClass() throws Exception {
		test("AnonymousInnerClass.testjava");
	}

	@Test
	public void testAppendReplacement() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"AppendReplacement.testjava"
			).addExpectedMessage(
				"Use Matcher.replaceAll(Function) instead of the " +
					"appendReplacement loop",
				30
			));
	}

	@Test
	public void testAssertUsage() throws Exception {
		test(
			"AssertUsage.testjava",
			"Use org.junit.Assert instead of org.testng.Assert, see LPS-55690");
	}

	@Test
	public void testAssignmentsAndSetCallsOrder() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"AssignmentsAndSetCallsOrder.testjava"
			).addExpectedMessage(
				"The variable assignment for \"appDeployments\" should come " +
					"before the variable assignment for \"dataDefinitionId\"",
				20
			).addExpectedMessage(
				"The variable assignment for \"settings\" should come before " +
					"the variable assignment for \"type\"",
				24
			).addExpectedMessage(
				"The variable assignment for \"type\" should come before the " +
					"method calling \"setName\"",
				33
			).addExpectedMessage(
				"The variable assignment for \"settings\" should come before " +
					"the variable assignment for \"type\"",
				39
			).addExpectedMessage(
				"The method calling \"setCompany\" should come before the " +
					"method calling \"setName\"",
				45
			));
	}

	@Test
	public void testBasePortalFilterIsFilterEnabled() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"IncorrectBasePortalFilter.testjava"
			).addExpectedMessage(
				"Classes extending BasePortalFilter must be listed in " +
					"portal.properties Servlet Filters section"
			).addExpectedMessage(
				"Classes extending BasePortalFilter must not override " +
					"\"isFilterEnabled()\", either remove the method to " +
						"use portal.properties configuration or extend " +
							"BaseFilter instead",
				15
			));
	}

	@Test
	public void testBasePortalFilterPortalProperties() throws Exception {
		test(
			"IncorrectPortalPropertiesBasePortalFilter.testjava",
			"Classes extending BasePortalFilter must be listed in " +
				"portal.properties Servlet Filters section");
	}

	@Test
	public void testBaseReferenceVariableWithoutComponent() throws Exception {
		test(
			"BaseReferenceVariableWithoutComponent.testjava",
			"@Reference variable \"_testField\" should be protected instead " +
				"of private in a class without @Component",
			19);
	}

	@Test
	public void testBlankPropertyToString() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"BlankPropertyToString.testjava"
			).addExpectedMessage(
				"Use StringUtil.merge instead of ListUtil.toString with a " +
					"blank property",
				22
			).addExpectedMessage(
				"Use StringUtil.merge instead of ListUtil.toString with a " +
					"blank property",
				26
			).addExpectedMessage(
				"Use StringUtil.merge instead of ListUtil.toString with a " +
					"blank property",
				30
			).addExpectedMessage(
				"Use StringUtil.merge instead of ArrayUtil.toString with a " +
					"blank property",
				35
			).addExpectedMessage(
				"Use StringUtil.merge instead of ListUtil.toString with a " +
					"blank property",
				39
			).addExpectedMessage(
				"Use StringUtil.merge instead of ListUtil.toString with a " +
					"blank property",
				45
			).addExpectedMessage(
				"Use StringUtil.merge instead of ListUtil.toString with a " +
					"blank property",
				80
			).addExpectedMessage(
				"Use StringUtil.merge instead of ListUtil.toString with a " +
					"blank property",
				86
			));
	}

	@Test
	public void testBouncyCastleFIPS() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"BouncyCastleFIPS.testjava"
			).addExpectedMessage(
				"Do not use non-FIPS BouncyCastle, see LPD-90318", 9
			).addExpectedMessage(
				"Do not use non-FIPS BouncyCastle, see LPD-90318", 10
			));
	}

	@Test
	public void testBuilder() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"Builder.testjava"
			).addExpectedMessage(
				"Include method call \"hashMap.put\" (23) in " +
					"\"HashMapBuilder\" (19)",
				19
			).addExpectedMessage(
				"Inline variable definition \"company\" (29) inside " +
					"\"HashMapBuilder\" (31), possibly by using a lambda " +
						"function",
				29
			).addExpectedMessage(
				"Null values are not allowed in \"HashMapBuilder\"", 38
			).addExpectedMessage(
				"Use \"HashMapBuilder\" (43, 45)", 43
			).addExpectedMessage(
				"Use \"HashMapBuilder\" instead of new instance of \"HashMap\"",
				49
			));
	}

	@Test
	public void testBuilderChaining() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"BuilderChaining.testjava"
			).addExpectedMessage(
				"Include method call \"builder.setName\" (19) in " +
					"\"Config.Builder\" (17)",
				17
			).addExpectedMessage(
				"Include method call \"builder.setReadOnly\" (31) in " +
					"\"Config.Builder\" (26)",
				26
			).addExpectedMessage(
				"Include method call \"builder.setName\" (39) in " +
					"\"Config.Builder\" (37)",
				37
			).addExpectedMessage(
				"Inline variable definition \"builder\" (83) inside " +
					"\"builder.build\" (88)",
				83
			).addExpectedMessage(
				"Inline variable definition \"builder\" (92) inside " +
					"\"builder.setName\" (94)",
				92
			).addExpectedMessage(
				"Include method call \"builder.setName\" (135) in " +
					"\"Builder\" (133)",
				133
			));
	}

	@Test
	public void testChainPutForOrgJSONObject() throws Exception {
		test(
			"ChainPutForOrgJSONObject.testjava",
			"Chaining on \"jsonObject.put\" is preferred", 18);
	}

	@Test
	public void testCollapseImports() throws Exception {
		test("CollapseImports.testjava");
	}

	@Test
	public void testCollectionAssertionOrder() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"CollectionAssertionOrderTest.testjava"
			).addExpectedMessage(
				"Move the assertion on \"files.length\" at line \"35\" after " +
					"line \"41\", where the elements are last used",
				35
			).addExpectedMessage(
				"Move the assertion on \"actions.size()\" at line \"47\" " +
					"after line \"49\", where the elements are last used",
				47
			).addExpectedMessage(
				"Move the assertion on \"values.size()\" at line \"53\" " +
					"after line \"58\", where the elements are last used",
				53
			).addExpectedMessage(
				"Move the assertion on \"filters.size()\" at line \"64\" " +
					"after line \"67\", where the elements are last used",
				64
			).addExpectedMessage(
				"Move the assertion on \"filters.size()\" at line \"71\" " +
					"after line \"73\", where the elements are last used",
				71
			).addExpectedMessage(
				"Move the assertion on \"mappingTypes.size()\" at line " +
					"\"86\" after line \"94\", where the elements are last " +
						"used",
				86
			).addExpectedMessage(
				"Move the assertion on \"subtypes.length\" at line \"90\" " +
					"after line \"94\", where the elements are last used",
				90
			).addExpectedMessage(
				"Move the assertion on \"primaryDropdownItems.size()\" at " +
					"line \"101\" after line \"107\", where the elements are " +
						"last used",
				101
			).addExpectedMessage(
				"Move the assertion on \"tags.size()\" at line \"125\" after " +
					"line \"133\", where the elements are last used",
				125
			).addExpectedMessage(
				"Move the assertion on \"logRecords.size()\" at line \"143\" " +
					"after line \"145\", where the elements are last used",
				143
			).addExpectedMessage(
				"Move the assertion on \"values.size()\" at line \"149\" " +
					"after line \"153\", where the elements are last used",
				149
			).addExpectedMessage(
				"Move the assertion on \"roles.size()\" at line \"165\" " +
					"after line \"167\", where the elements are last used",
				165
			).addExpectedMessage(
				"Move the assertion on \"headers.size()\" at line \"173\" " +
					"after line \"174\", where the elements are last used",
				173
			).addExpectedMessage(
				"Move the assertion on \"filters.size()\" at line \"182\" " +
					"after line \"185\", where the elements are last used",
				182
			).addExpectedMessage(
				"Move the assertion on \"filters.size()\" at line \"189\" " +
					"after line \"191\", where the elements are last used",
				189
			).addExpectedMessage(
				"Move the assertion on \"values.size()\" at line \"195\" " +
					"after line \"199\", where the elements are last used",
				195
			).addExpectedMessage(
				"Move the assertion on \"names.size()\" at line \"207\" " +
					"after line \"211\", where the elements are last used",
				207
			).addExpectedMessage(
				"Move the assertion on \"actions.keySet()\" at line \"215\" " +
					"after line \"217\", where the elements are last used",
				215
			));
	}

	@Test
	public void testCollectionsReverseCall() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"CollectionsReverseCall.testjava"
			).addExpectedMessage(
				"Iterate over \"reversedNames.reversed()\" instead of " +
					"reversing \"reversedNames\" in place",
				20
			).addExpectedMessage(
				"Iterate over \"reversedNames.reversed()\" instead of " +
					"reversing \"reversedNames\" in place",
				39
			).addExpectedMessage(
				"Iterate over \"_names.reversed()\" instead of reversing " +
					"\"_names\" in place",
				84
			).addExpectedMessage(
				"Iterate over \"names.reversed()\" instead of reversing " +
					"\"names\" in place",
				140
			).addExpectedMessage(
				"Iterate over \"names.reversed()\" instead of reversing " +
					"\"names\" in place",
				149
			).addExpectedMessage(
				"Iterate over \"reversedNamesWithoutDuplicateOrBlankValues" +
					"List.reversed()\" instead of reversing \"reversedNames" +
						"WithoutDuplicateOrBlankValuesList\" in place",
				163
			));
	}

	@Test
	public void testCombineIfStatementAndReturn() throws Exception {
		test("CombineIfStatementAndReturn.testjava");
	}

	@Test
	public void testCombineLines() throws Exception {
		test("CombineLines.testjava");
	}

	@Test
	public void testCommentStyling() throws Exception {
		test("CommentStyling.testjava");
	}

	@Test
	public void testComponentEnabledAttribute() throws Exception {
		test("ComponentEnabledAttribute1.testjava");
		test("ComponentEnabledAttribute2.testjava");
		test("ComponentEnabledAttribute3.testjava");
		test("ComponentEnabledAttribute4.testjava");
	}

	@Test
	public void testConstructorParameterOrder() throws Exception {
		test("ConstructorParameterOrder.testjava");
	}

	@Test
	public void testCredentialBuffer() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"CredentialBuffer.testjava"
			).addExpectedMessage(
				"Assign \"credential.toCharArray()\" to a local variable so " +
					"that it can be cleared after use, see LPD-93280",
				22
			).addExpectedMessage(
				"Assign \"credential.getBytes()\" to a local variable so " +
					"that it can be cleared after use, see LPD-93280",
				26
			).addExpectedMessage(
				"Assign \"credential.toCharArray()\" to a local variable so " +
					"that it can be cleared after use, see LPD-93280",
				33
			));
	}

	@Test
	public void testDeserializationSecurity() throws Exception {
		test(
			"DeserializationSecurity.testjava",
			"Use ProtectedObjectInputStream instead of new ObjectInputStream");
	}

	@Test
	public void testDiamondOperator() throws Exception {
		test("DiamondOperator.testjava");
	}

	@Test
	public void testDuplicateConstructors() throws Exception {
		test(
			"DuplicateConstructors.testjava",
			"Duplicate DuplicateConstructors");
	}

	@Test
	public void testDuplicateMethods() throws Exception {
		test("DuplicateMethods.testjava", "Duplicate method");
	}

	@Test
	public void testDuplicateVariables() throws Exception {
		test("DuplicateVariables.testjava", "Duplicate _STRING_2");
	}

	@Test
	public void testEarlyLoopExit() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"EarlyLoopExit.testjava"
			).addExpectedMessage(
				"Invert the condition and use \"continue\" as early as " +
					"possible instead of nesting the rest of the loop body " +
						"in the if-statement",
				25
			).addExpectedMessage(
				"Invert the condition and use \"continue\" as early as " +
					"possible instead of nesting the rest of the loop body " +
						"in the if-statement",
				33
			).addExpectedMessage(
				"Invert the condition and use \"continue\" as early as " +
					"possible instead of nesting the rest of the loop body " +
						"in the if-statement",
				43
			).addExpectedMessage(
				"Invert the condition and use \"break\" as early as possible " +
					"instead of nesting the rest of the loop body in the " +
						"if-statement",
				54
			).addExpectedMessage(
				"Invert the condition and use \"return\" as early as " +
					"possible instead of nesting the rest of the loop body " +
						"in the if-statement",
				143
			).addExpectedMessage(
				"Invert the condition and use \"throw\" as early as possible " +
					"instead of nesting the rest of the loop body in the " +
						"if-statement",
				156
			));
	}

	@Test
	public void testElseStatement() throws Exception {
		test("ElseStatement1.testjava");
		test(
			"ElseStatement2.testjava",
			"Else statement is not needed because of the \"return\" " +
				"statement on line 17",
			19);
	}

	@Test
	public void testEmptySafeCloseable() throws Exception {
		String message =
			"Use \"SafeCloseable.EMPTY\" instead of an empty lambda";
		String notRequireThisMessage =
			"Reference to variable \"_safeCloseable\" does not need \".this\"";
		String ternaryOperatorMessage =
			"Use if-else-statement instead of ternary conditional operator " +
				"for better readability";

		test(
			SourceProcessorTestParameters.create(
				"EmptySafeCloseable.testjava"
			).addExpectedMessage(
				message, 19
			).addExpectedMessage(
				ternaryOperatorMessage, 24
			).addExpectedMessage(
				message, 25
			).addExpectedMessage(
				message, 30
			).addExpectedMessage(
				ternaryOperatorMessage, 35
			).addExpectedMessage(
				message, 36
			).addExpectedMessage(
				message, 43
			).addExpectedMessage(
				notRequireThisMessage, 96
			).addExpectedMessage(
				message, 96
			).addExpectedMessage(
				message, 104
			));
	}

	@Test
	public void testExceedMaxLineLength() throws Exception {
		test("ExceedMaxLineLength.testjava", "> 80", 27);
	}

	@Test
	public void testExceptionMapper() throws Exception {
		test(
			"ExceptionMapperService.testjava",
			"The value of \"osgi.jaxrs.name\" should end with " +
				"\"ExceptionMapper\"",
			21);
	}

	@Test
	public void testExceptionPrintStackTrace() throws Exception {
		test(
			"ExceptionPrintStackTrace.testjava",
			"Avoid using method \"printStackTrace\"", 22);
	}

	@Test
	public void testExceptionVariableName() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"ExceptionVariableName.testjava"
			).addExpectedMessage(
				"Rename exception variable \"e\" to \"configurationException\"",
				28
			).addExpectedMessage(
				"Rename exception variable \"e\" to \"configurationException\"",
				41
			).addExpectedMessage(
				"Rename exception variable \"re\" to \"exception\"", 52
			).addExpectedMessage(
				"Rename exception variable \"ioe\" to \"ioException1\"", 57
			).addExpectedMessage(
				"Rename exception variable \"oie\" to \"ioException2\"", 61
			).addExpectedMessage(
				"Rename exception variable \"ioe1\" to \"ioException1\"", 72
			).addExpectedMessage(
				"Rename exception variable \"ioe2\" to \"ioException2\"", 76
			).addExpectedMessage(
				"Rename exception variable \"ioe1\" to \"ioException\"", 87
			).addExpectedMessage(
				"Rename exception variable \"ioe2\" to \"ioException\"", 93
			));
	}

	@Test
	public void testExecuteBatchWithoutAutoBatchPreparedStatementUtil()
		throws Exception {

		test(
			"ExecuteBatchWithoutAutoBatchPreparedStatementUtil.testjava",
			StringBundler.concat(
				"Use \"AutoBatchPreparedStatementUtil.autoBatch\", \"",
				"AutoBatchPreparedStatementUtil.autoBatchWithResults\", or \"",
				"AutoBatchPreparedStatementUtil.concurrentAutoBatch\" to ",
				"create a prepared statement when using \"preparedStatement.",
				"executeBatch()\""),
			20);
	}

	@Test
	public void testFIPSTLSVerification() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"FIPSTLSVerification1.testjava"
			).addExpectedMessage(
				"Missing check \"PropsValues.FIPS_ENABLED\" in if-statement " +
					"condition in the same method as \"ALLOW_ALL_HOSTNAME_" +
						"VERIFIER\", see LPD-93649",
				29
			).addExpectedMessage(
				"Missing check \"PropsValues.FIPS_ENABLED\" in if-statement " +
					"condition in the same method as \"AllowAllHostname" +
						"Verifier\", see LPD-93649",
				36
			).addExpectedMessage(
				"Missing check \"PropsValues.FIPS_ENABLED\" in if-statement " +
					"condition in the same method as \"new HostnameVerifier()" +
						"\", see LPD-93649",
				41
			).addExpectedMessage(
				StringBundler.concat(
					"Missing check \"PropsValues.FIPS_ENABLED\" in if-",
					"statement condition in the same method as \"setEndpoint",
					"IdentificationAlgorithm(\"\")\", see LPD-93649"),
				54
			).addExpectedMessage(
				StringBundler.concat(
					"Missing check \"PropsValues.FIPS_ENABLED\" in if-",
					"statement condition in the same method as \"setEndpoint",
					"IdentificationAlgorithm(null)\", see LPD-93649"),
				58
			).addExpectedMessage(
				"Missing check \"PropsValues.FIPS_ENABLED\" in if-statement " +
					"condition in the same method as \"setSSLHostnameVerifier" +
						"\", see LPD-93649",
				72
			).addExpectedMessage(
				"Missing check \"PropsValues.FIPS_ENABLED\" in if-statement " +
					"condition in the same method as \"NoopHostnameVerifier\"" +
						", see LPD-93649",
				76
			).addExpectedMessage(
				"Missing check \"PropsValues.FIPS_ENABLED\" in if-statement " +
					"condition in the same method as \"NoopHostnameVerifier\"" +
						", see LPD-93649",
				83
			));
		test(
			"FIPSTLSVerification2.testjava",
			"Missing check \"PropsValues.FIPS_ENABLED\" in if-statement " +
				"condition in the same class as a trust manager, see LPD-93649",
			17);
	}

	@Test
	public void testFeatureFlagAnnotation() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"FeatureFlagAnnotation.testjava"
			).addExpectedMessage(
				"Declare the feature flag with \"x-feature-flag\" in " +
					"\"rest-openapi.yaml\" instead of using the annotation " +
						"\"@FeatureFlag\"",
				13
			).addExpectedMessage(
				"Declare the feature flag with \"x-feature-flag\" in " +
					"\"rest-openapi.yaml\" instead of using the annotation " +
						"\"@FeatureFlag\"",
				16
			));
	}

	@Test
	public void testFeatureFlagsAnnotationInTest() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"FeatureFlagsAnnotationInTest.testjava"
			).addExpectedMessage(
				"Use annotation \"@FeatureFlags\" instead of \"PropsUtil." +
					"addProperties\" for feature flag",
				22
			).addExpectedMessage(
				"Use annotation \"@FeatureFlags\" instead of \"PropsUtil." +
					"addProperties\" for feature flag",
				32
			).addExpectedMessage(
				"Use annotation \"@FeatureFlags\" instead of \"PropsUtil." +
					"addProperties\" for feature flag",
				42
			));
	}

	@Test
	public void testFetchContractCatch() throws Exception {
		test(
			"FetchContractCatch.testjava",
			StringBundler.concat(
				"Do not catch \"NoSuchUserNotificationEventException\" around ",
				"the lookup \"userNotificationEventLocalService.getUser",
				"NotificationEvent\" to signal a missing entity, call the ",
				"null-tolerant fetch sibling and check for null instead"),
			29);
	}

	@Test
	public void testFormatAnnotations() throws Exception {
		test("FormatAnnotations1.testjava");
		test("FormatAnnotations2.testjava");
	}

	@Test
	public void testFormatBooleanStatements() throws Exception {
		test("FormatBooleanStatements.testjava");
	}

	@Test
	public void testFormatImports() throws Exception {
		test("FormatImports.testjava");
	}

	@Test
	public void testFormatJSONObject() throws Exception {
		test("FormatJSONObject.testjava");
	}

	@Test
	public void testFormatReturnStatements() throws Exception {
		test("FormatReturnStatements.testjava");
	}

	@Test
	public void testGetFeatureFlag() throws Exception {
		test(
			"GetFeatureFlag.testjava",
			"Use \"FeatureFlagManagerUtil.isEnabled\" instead of " +
				"\"PropsUtil.get\" for feature flag",
			17);
	}

	@Test
	public void testIfClauseIncorrectLineBreaks() throws Exception {
		test("IfClauseIncorrectLineBreaks.testjava");
	}

	@Test
	public void testIfClauseWhitespace() throws Exception {
		test("IfClauseWhitespace.testjava");
	}

	@Test
	public void testImmediateAttribute() throws Exception {
		test(
			"ImmediateAttribute.testjava",
			"Do not use \"immediate = true\" in @Component");
	}

	@Test
	public void testIncorrectClose() throws Exception {
		test("IncorrectClose.testjava");
	}

	@Test
	public void testIncorrectCopyright() throws Exception {
		test("IncorrectCopyright.testjava", "File must start with copyright");
	}

	@Test
	public void testIncorrectEmptyLinesInUpgradeProcess() throws Exception {
		test("IncorrectEmptyLinesInUpgradeProcess.testjava");
	}

	@Test
	public void testIncorrectExecuteUpdateCall() throws Exception {
		test(
			"IncorrectExecuteUpdateCall.testjava",
			"Use \"addBatch()\" and \"executeBatch()\" instead of \"" +
				"executeUpdate()\" inside loops",
			28);
	}

	@Test
	public void testIncorrectImports() throws Exception {
		test("IncorrectImports1.testjava");
		test(
			SourceProcessorTestParameters.create(
				"IncorrectImports2.testjava"
			).addExpectedMessage(
				"Illegal import: edu.emory.mathcs.backport.java", 8
			).addExpectedMessage(
				"Use ProxyUtil instead of java.lang.reflect.Proxy", 10
			).addExpectedMessage(
				"Illegal import: jodd.util.StringPool", 12
			));
	}

	@Test
	public void testIncorrectInitialRequestPortalInstanceLifecycleListener()
		throws Exception {

		test(
			"IncorrectInitialRequestPortalInstanceLifecycleListener1.testjava",
			StringBundler.concat(
				"Missing \"activate(BundleContext bundleContext)\" method ",
				"with \"@Activate\" annotation that calls ",
				"\"super.activate(bundleContext)\""));

		test(
			SourceProcessorTestParameters.create(
				"IncorrectInitialRequestPortalInstanceLifecycleListener2." +
					"testjava"
			).addExpectedMessage(
				"Parameter \"bundleContext\" is unused", 22
			).addExpectedMessage(
				"The \"activate\" method is missing the \"@Override\" " +
					"annotation",
				22
			).addExpectedMessage(
				"The \"activate\" method must call \"super.activate(" +
					"bundleContext)\"",
				22
			));
	}

	@Test
	public void testIncorrectMethodCallsInUpgradeSteps() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"IncorrectMethodCallsInUpgradeSteps.testjava"
			).addExpectedMessage(
				"Only \"Table.create*\" and \"UpgradeProcessFactory.*\" " +
					"calls are allowed in \"getPostUpgradeSteps\" and \"" +
						"getPreUpgradeSteps\", see LPD-44331",
				35
			).addExpectedMessage(
				"Only \"Table.create*\" and \"UpgradeProcessFactory.*\" " +
					"calls are allowed in \"getPostUpgradeSteps\" and \"" +
						"getPreUpgradeSteps\", see LPD-44331",
				38
			));
	}

	@Test
	public void testIncorrectOperatorOrder() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"IncorrectOperatorOrder.testjava"
			).addExpectedMessage(
				"\"3\" should be on the right hand side of the operator", 44
			).addExpectedMessage(
				"\"+3\" should be on the right hand side of the operator", 48
			).addExpectedMessage(
				"\"-3\" should be on the right hand side of the operator", 52
			).addExpectedMessage(
				"\"3\" should be on the right hand side of the operator", 88
			).addExpectedMessage(
				"\"+3\" should be on the right hand side of the operator", 92
			).addExpectedMessage(
				"\"-3\" should be on the right hand side of the operator", 96
			).addExpectedMessage(
				"\"3\" should be on the right hand side of the operator", 132
			).addExpectedMessage(
				"\"+3\" should be on the right hand side of the operator", 136
			).addExpectedMessage(
				"\"-3\" should be on the right hand side of the operator", 140
			).addExpectedMessage(
				"\"3\" should be on the right hand side of the operator", 176
			).addExpectedMessage(
				"\"+3\" should be on the right hand side of the operator", 180
			).addExpectedMessage(
				"\"-3\" should be on the right hand side of the operator", 184
			).addExpectedMessage(
				"\"3\" should be on the right hand side of the operator", 220
			).addExpectedMessage(
				"\"+3\" should be on the right hand side of the operator", 224
			).addExpectedMessage(
				"\"-3\" should be on the right hand side of the operator", 228
			).addExpectedMessage(
				"\"3\" should be on the right hand side of the operator", 264
			).addExpectedMessage(
				"\"+3\" should be on the right hand side of the operator", 268
			).addExpectedMessage(
				"\"-3\" should be on the right hand side of the operator", 272
			));
	}

	@Test
	public void testIncorrectParameterNames() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"IncorrectParameterNames.testjava"
			).addExpectedMessage(
				"Parameter \"StringMap\" must match pattern " +
					"\"^[a-z][_a-zA-Z0-9]*$\"",
				15
			).addExpectedMessage(
				"Parameter \"TestString\" must match pattern " +
					"\"^[a-z][_a-zA-Z0-9]*$\"",
				19
			));
	}

	@Test
	public void testIncorrectReferenceCardinality() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"IncorrectReferenceCardinality.testjava"
			).addExpectedMessage(
				"Use Snapshot instead of \"cardinality = " +
					"ReferenceCardinality.OPTIONAL\", see LPS-184625",
				20
			).addExpectedMessage(
				StringBundler.concat(
					"When using \"cardinality = ReferenceCardinality.",
					"OPTIONAL\" and \"policyOption = ReferencePolicyOption.",
					"GREEDY\", always use \"policy = ReferencePolicy.",
					"DYNAMIC\" as well"),
				20
			));
	}

	@Test
	public void testIncorrectVariableNames() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"IncorrectVariableNames1.testjava"
			).addExpectedMessage(
				"public constant \"_TEST_1\" of type \"int\" must match " +
					"pattern \"^[A-Z0-9][_A-Z0-9]*$\"",
				13
			).addExpectedMessage(
				"Protected or public non-static field \"_test2\" must match " +
					"pattern \"^[a-z0-9][_a-zA-Z0-9]*$\"",
				19
			));
		test(
			"IncorrectVariableNames2.testjava",
			"private constant \"STRING_1\" of type \"String\" must match " +
				"pattern \"^_[A-Z0-9][_A-Z0-9]*$\"",
			17);
		test(
			SourceProcessorTestParameters.create(
				"IncorrectVariableNames3.testjava"
			).addExpectedMessage(
				"Local non-final variable \"TestMapWithARatherLongName\" " +
					"must match pattern \"^[a-z0-9][_a-zA-Z0-9]*$\"",
				17
			).addExpectedMessage(
				"Local non-final variable \"TestString\" must match pattern " +
					"\"^[a-z0-9][_a-zA-Z0-9]*$\"",
				20
			));
	}

	@Test
	public void testIncorrectWhitespace() throws Exception {
		test("IncorrectWhitespace.testjava");
	}

	@Test
	public void testInefficientStringMethods() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"InefficientStringMethods.testjava"
			).addExpectedMessage(
				"Use StringUtil.equalsIgnoreCase", 17
			).addExpectedMessage(
				"Use StringUtil.toLowerCase", 21
			).addExpectedMessage(
				"Use StringUtil.toUpperCase", 22
			));
	}

	@Test
	public void testJavaLogVariableDefinition() throws Exception {
		test("JavaLogVariableDefinition.testjava");
	}

	@Test
	public void testJavaNewProblemInstantiationParameters() throws Exception {
		test("JavaNewProblemInstantiationParameters.testjava");
	}

	@Test
	public void testJavaParameterAnnotations() throws Exception {
		test("JavaParameterAnnotations.testjava");
	}

	@Test
	public void testJavaTermDividers() throws Exception {
		test("JavaTermDividers.testjava");
	}

	@Test
	public void testJavaVariableFinalableFields1() throws Exception {
		test("JavaVariableFinalableFields1.testjava");
	}

	@Test
	public void testJavaVariableFinalableFields2() throws Exception {
		test("JavaVariableFinalableFields2.testjava");
	}

	@Test
	public void testListLastElement() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"ListLastElement.testjava"
			).addExpectedMessage(
				"Use \"names.getLast()\" instead", 21
			).addExpectedMessage(
				"Use \"parts.getLast()\" instead", 44
			).addExpectedMessage(
				"Use \"_names.removeLast()\" instead", 52
			).addExpectedMessage(
				"Use \"_names.removeLast()\" instead", 54
			).addExpectedMessage(
				"Use \"names.getLast()\" instead", 82
			));
	}

	@Test
	public void testListUtilUsages() throws Exception {
		test(
			"ListUtilUsages.testjava",
			"Use \"ListUtil.isEmpty(list)\" to simplify code", 16);
	}

	@Test
	public void testLocalVariableTypeInferences() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"LocalVariableTypeInferences.testjava"
			).addExpectedMessage(
				"Avoid using \"var\" to declare variable", 17
			).addExpectedMessage(
				"Avoid using \"var\" to declare variable", 25
			));
	}

	@Test
	public void testLogLevels() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"Levels.testjava"
			).addExpectedMessage(
				"Do not use _log.isErrorEnabled()", 18
			).addExpectedMessage(
				"Use _log.isDebugEnabled()", 27
			).addExpectedMessage(
				"Use _log.isDebugEnabled()", 32
			).addExpectedMessage(
				"Use _log.isInfoEnabled()", 44
			).addExpectedMessage(
				"Use _log.isTraceEnabled()", 49
			).addExpectedMessage(
				"Use _log.isWarnEnabled()", 59
			));
	}

	@Test
	public void testLogParameters() throws Exception {
		test("LogParameters.testjava");
	}

	@Test
	public void testMVCRenderCommandViewTemplate() throws Exception {
		test(
			"MVCRenderCommandViewTemplate.testjava",
			"The MVC render command only maps \"/\" to \"/view.jsp\"; set " +
				"\"jakarta.portlet.init-param.view-template=/view.jsp\" on " +
					"the portlet and remove the command",
			21);
	}

	@Test
	public void testMapBuilderGenerics() throws Exception {
		test("MapBuilderGenerics.testjava");
	}

	@Test
	public void testMetaAnnotationMissingName() throws Exception {
		test(
			"MetaAnnotationMissingName.testjava",
			"Missing attribute \"name\" in \"@Meta.AD\"", 20);
	}

	@Test
	public void testMetaAnnotationMissingPasswordType() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"MetaAnnotationMissingPasswordType.testjava"
			).addExpectedMessage(
				"Use \"type = Meta.Type.Password\" in \"@Meta.AD\" for " +
					"\"apiKey\", which appears to hold a secret",
				23
			).addExpectedMessage(
				"Use \"type = Meta.Type.Password\" in \"@Meta.AD\" for " +
					"\"clientSecret\", which appears to hold a secret",
				26
			));
	}

	@Test
	public void testMethodEquals() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"MethodEquals.testjava"
			).addExpectedMessage(
				"Use \"Objects.equals\" instead of calling \"equals\" on " +
					"method",
				15
			).addExpectedMessage(
				"Use \"Objects.equals\" instead of calling \"equals\" on " +
					"method",
				21
			));
	}

	@Test
	public void testMissingAuthor() throws Exception {
		test("MissingAuthor.testjava", "Missing author", 11);
	}

	@Test
	public void testMissingDiamondOperator() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"MissingDiamondOperator.testjava"
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type \"ArrayList\"", 36
			).addExpectedMessage(
				"Missing generic types \"<String, String>\" for type " +
					"\"ArrayList\"",
				38
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type " +
					"\"ConcurrentHashMap\"",
				44
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type " +
					"\"ConcurrentSkipListMap\"",
				46
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type " +
					"\"ConcurrentSkipListSet\"",
				48
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type " +
					"\"CopyOnWriteArraySet\"",
				50
			).addExpectedMessage(
				"Missing generic types \"<Position, String>\" for type " +
					"\"EnumMap\"",
				52
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type \"HashMap\"", 59
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type \"HashSet\"", 61
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type \"Hashtable\"", 63
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type \"IdentityHashMap\"",
				65
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type \"LinkedHashMap\"", 68
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type \"LinkedHashSet\"", 70
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type \"LinkedList\"", 72
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type \"Stack\"", 74
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type \"TreeMap\"", 76
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type \"TreeSet\"", 78
			).addExpectedMessage(
				"Missing diamond operator \"<>\" for type \"Vector\"", 80
			));
	}

	@Test
	public void testMissingEmptyLines() throws Exception {
		test("MissingEmptyLines.testjava");
	}

	@Test
	public void testMissingEmptyLinesAfterMethodCalls() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"MissingEmptyLinesAfterMethodCalls.testjava"
			).addExpectedMessage(
				"There should be an empty line after \"registry.register\"", 14
			).addExpectedMessage(
				"There should be an empty line after \"registry.register\"", 15
			).addExpectedMessage(
				"There should be an empty line after \"registry.register\"", 25
			));
	}

	@Test
	public void testMissingEmptyLinesAfterReferencingVariable()
		throws Exception {

		test(
			"MissingEmptyLinesAfterReferencingVariable.testjava",
			"There should be an empty line before line \"47\", as we " +
				"finished referencing variable \"group\"",
			47);
	}

	@Test
	public void testMissingEmptyLinesBeforeMethodCalls() throws Exception {
		test(
			"MissingEmptyLinesBeforeMethodCalls.testjava",
			"There should be an empty line before \"portletPreferences.store\"",
			17);
	}

	@Test
	public void testMissingEmptyLinesBetweenAssigningAndUsingVariable()
		throws Exception {

		test(
			"MissingEmptyLinesBetweenAssigningAndUsingVariable.testjava",
			"There should be an empty line between assigning and using " +
				"variable \"jsonBeginPos\"",
			16);
	}

	@Test
	public void testMissingEmptyLinesInInstanceInit() throws Exception {
		test(
			"MissingEmptyLinesInInstanceInit.testjava",
			"There should be an empty line after line \"18\"", 18);
	}

	@Test
	public void testMissingParameterizedSQLStatement() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"MissingParameterizedSQLStatement.testjava"
			).addExpectedMessage(
				"Use \"PreparedStatement.set*\" to parameterize \"ownerType\"",
				23
			).addExpectedMessage(
				"Use \"PreparedStatement.set*\" to parameterize \"portletId\"",
				23
			));
	}

	@Test
	public void testMissingSerialVersionUID() throws Exception {
		test(
			"MissingSerialVersionUID.testjava",
			"Assign ProcessCallable implementation a serialVersionUID");
	}

	@Test
	public void testMoveUpgradeSteps() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"MoveUpgradeSteps.testjava"
			).addExpectedMessage(
				"Move \"alterTableAddColumn\" call inside " +
					"\"getPreUpgradeSteps\" method",
				17
			).addExpectedMessage(
				"Move \"alterTableAddColumn\" call inside " +
					"\"getPostUpgradeSteps\" method",
				21
			));
	}

	@Test
	public void testNestedSwitchExpressions() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"NestedSwitchExpressions.testjava"
			).addExpectedMessage(
				"Use \"if/else\" statement instead of \"switch\"", 14
			).addExpectedMessage(
				"Use \"if/else\" statement instead of \"switch\"", 15
			));
	}

	@Test
	public void testNullAssertionInIfStatement() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"NullAssertionInIfStatement.testjava"
			).addExpectedMessage(
				"Null check for variable \"list\" should always be first in " +
					"if-statement",
				16
			).addExpectedMessage(
				"Null check for variable \"list\" should always be first in " +
					"if-statement",
				24
			).addExpectedMessage(
				"Null check for variable \"nameList1\" should always be " +
					"first in if-statement",
				37
			));
	}

	@Test
	public void testNullVariable() throws Exception {
		test("NullVariable.testjava");
	}

	@Test
	public void testOSGiCommands() throws Exception {
		String message =
			"Class declaring \"osgi.command.function\" or " +
				"\"osgi.command.scope\" property should implement " +
					"\"OSGiCommands\"";

		test("OSGiCommandsMissingImplementation.testjava", message, 15);
		test("OSGiCommandsMissingImplementationConstant.testjava", message, 13);

		String serviceTypeMessage =
			"Register services with \"osgi.command.function\" or " +
				"\"osgi.command.scope\" property as \"OSGiCommands.class\"";

		test(
			SourceProcessorTestParameters.create(
				"OSGiCommandsRegisterService.testjava"
			).addExpectedMessage(
				serviceTypeMessage, 29
			).addExpectedMessage(
				serviceTypeMessage, 43
			));

		test(
			SourceProcessorTestParameters.create(
				"osgi/commands/SampleOSGiCommands.testjava"
			).addExpectedMessage(
				"Missing a public method for implementing \"list\"", 15
			).addExpectedMessage(
				"Name of public method in *OSGiCommands class should be the " +
					"value of \"osgi.command.function\" property",
				29
			));
	}

	@Test
	public void testPackageName() throws Exception {
		test(
			"PackageName.testjava",
			"The declared package \"com.liferay.source.formatter.hello." +
				"world\" does not match the expected package");
	}

	@Test
	public void testPanelAppPortletId() throws Exception {
		test("PanelAppPortletId.testjava");
	}

	@Test
	public void testPatternMatchingForSwitch() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"PatternMatchingForSwitch.testjava"
			).addExpectedMessage(
				"Use \"if/else\" statement instead of \"switch\"", 14
			).addExpectedMessage(
				"Do not use pattern matching for switch", 16
			).addExpectedMessage(
				"Do not use pattern matching for switch", 17
			).addExpectedMessage(
				"Use \"if/else\" statement instead of \"switch\"", 23
			).addExpectedMessage(
				"Use \"if/else\" statement instead of \"switch\"", 25
			).addExpectedMessage(
				"Do not use pattern matching for switch", 26
			).addExpectedMessage(
				"Use \"if/else\" statement instead of \"switch\"", 35
			).addExpectedMessage(
				"Do not use pattern matching for switch", 36
			));
	}

	@Test
	public void testPersistenceCall() throws Exception {
		String message =
			"Illegal call to class " +
				"\"com.liferay.portal.kernel.service.persistence.UserUtil\", " +
					"see LPS-68923";

		test(
			"modules/src/testIntegration/java/com/liferay/persistence/call" +
				"/PersistenceCall.testjava",
			message, 19);
		test(
			SourceProcessorTestParameters.create(
				"modules/PersistenceCall.testjava"
			).addExpectedMessage(
				message, 19
			).addExpectedMessage(
				message, 24
			));
	}

	@Test
	public void testPrintWriterWrapper() throws Exception {
		String message = StringBundler.concat(
			"Write to the wrapped \"Writer\" or the response writer directly, ",
			"or use an \"OutputStreamWriter\" with an explicit charset for a ",
			"stream, instead of a \"PrintWriter\" that only prints");

		test(
			SourceProcessorTestParameters.create(
				"PrintWriterWrapper.testjava"
			).addExpectedMessage(
				message, 22
			).addExpectedMessage(
				message, 26
			).addExpectedMessage(
				message, 34
			).addExpectedMessage(
				message, 46
			).addExpectedMessage(
				message, 50
			).addExpectedMessage(
				message, 84
			));
	}

	@Test
	public void testProxyUsage() throws Exception {
		test(
			"ProxyUsage.testjava",
			"Use ProxyUtil instead of java.lang.reflect.Proxy");
	}

	@Test
	public void testReadabilityImprovement() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"ReadabilityImprovement.testjava"
			).addExpectedMessage(
				"Create a new variable for the left hand side operand of the " +
					"\"+\" operator for better readability",
				14
			).addExpectedMessage(
				"Create a new variable for the left hand side operand of the " +
					"\"+\" operator for better readability",
				22
			));
	}

	@Test
	public void testRecordClass() throws Exception {
		test("RecordClass.testjava", "Do not declare record class", 11);
	}

	@Test
	public void testRecordPattern() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"RecordPattern.testjava"
			).addExpectedMessage(
				"Do not use record patterns", 18
			).addExpectedMessage(
				"Use \"if/else\" statement instead of \"switch\"", 35
			).addExpectedMessage(
				"Do not use pattern matching for switch", 36
			).addExpectedMessage(
				"Do not use record patterns", 36
			));
	}

	@Test
	public void testRedundantBranchingStatement() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"RedundantBranchingStatement.testjava"
			).addExpectedMessage(
				"Redundant \"return\" statement", 19
			).addExpectedMessage(
				"Redundant \"return\" statement", 26
			).addExpectedMessage(
				"Redundant \"return\" statement", 36
			).addExpectedMessage(
				"Redundant \"return\" statement", 47
			).addExpectedMessage(
				"Redundant \"continue\" statement", 57
			).addExpectedMessage(
				"Redundant \"continue\" statement", 71
			).addExpectedMessage(
				"Redundant \"continue\" statement", 125
			));
	}

	@Test
	public void testRedundantCommas() throws Exception {
		test("RedundantCommas.testjava");
	}

	@Test
	public void testRedundantContainsCalls() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"RedundantContainsCalls.testjava"
			).addExpectedMessage(
				"Combine the \"containsKey\" check on \"map\" and the " +
					"following \"put\" into a single \"putIfAbsent\" or \"" +
						"computeIfAbsent\"",
				20
			).addExpectedMessage(
				"Combine the \"containsKey\" check on \"map\" and the " +
					"following \"get\" into a single \"get\" with a null check",
				30
			).addExpectedMessage(
				"Combine the \"containsKey\" check on \"map\" and the " +
					"following \"remove\" into a single \"remove\" with a " +
						"null check",
				38
			).addExpectedMessage(
				"Combine the \"contains\" check on \"set\" and the following " +
					"\"add\" into the boolean result of a single \"add\"",
				46
			).addExpectedMessage(
				"Combine the \"contains\" check on \"set\" and the following " +
					"\"remove\" into the boolean result of a single \"remove\"",
				52
			).addExpectedMessage(
				"Combine the \"contains\" check on \"list\" and the " +
					"following \"remove\" into the boolean result of a " +
						"single \"remove\"",
				58
			));
	}

	@Test
	public void testRedundantLog() throws Exception {
		test(
			"RedundantLog.testjava",
			"Redundant log between line \"17\" and line \"22\".", 17);
	}

	@Test
	public void testRedundantLoopGuard() throws Exception {
		String message =
			"Redundant if-statement, as looping over \"keys\" does nothing " +
				"when it is empty";

		test(
			SourceProcessorTestParameters.create(
				"RedundantLoopGuard.testjava"
			).addExpectedMessage(
				message, 21
			).addExpectedMessage(
				message, 32
			).addExpectedMessage(
				message, 44
			).addExpectedMessage(
				message, 61
			).addExpectedMessage(
				message, 76
			).addExpectedMessage(
				message, 87
			).addExpectedMessage(
				message, 98
			).addExpectedMessage(
				message, 110
			).addExpectedMessage(
				message, 121
			).addExpectedMessage(
				message, 131
			).addExpectedMessage(
				message, 141
			));
	}

	@Test
	public void testReferenceMethods() throws Exception {
		test(
			"ReferenceMethods.testjava",
			"Do not use @Reference on method testMethod, use @Reference on " +
				"field or ServiceTracker/ServiceTrackerList" +
					"/ServiceTrackerMap instead");
	}

	@Test
	public void testRegisterServiceProperties() throws Exception {
		String message =
			"Pass \"null\" instead of an empty dictionary as the service " +
				"properties";

		test(
			SourceProcessorTestParameters.create(
				"RegisterServiceProperties.testjava"
			).addExpectedMessage(
				message, 23
			).addExpectedMessage(
				message, 28
			).addExpectedMessage(
				message, 34
			).addExpectedMessage(
				message, 71
			));
	}

	@Test
	public void testResultSetGetCall() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"ResultSetGetCall.testjava"
			).addExpectedMessage(
				"Use the simple column name instead of \"TableName.ColumnName" +
					"\" when calling method \"resultSet.get*\"",
				43
			).addExpectedMessage(
				"Use the simple column name instead of column index when " +
					"calling method \"resultSet.get*\"",
				60
			).addExpectedMessage(
				"Use \"resultSet.getLong\" for count", 74
			));
	}

	@Test
	public void testRunSQLStyling() throws Exception {
		test("RunSQLStyling.testjava");
	}

	@Test
	public void testSQLBooleanValues() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"SQLBooleanValues.testjava"
			).addExpectedMessage(
				"Use \"[$TRUE$]\" instead of \"true\" in SQL statements", 21
			).addExpectedMessage(
				"Use \"[$TRUE$]\" instead of \"true\" in SQL statements", 28
			).addExpectedMessage(
				"Use \"[$TRUE$]\" instead of \"true\" in SQL statements", 42
			).addExpectedMessage(
				"Use \"[$FALSE$]\" instead of \"false\" in SQL statements", 53
			).addExpectedMessage(
				"Use \"SQLTransformer.transform\" to wrap SQL statement if " +
					"it contains \"[$FALSE$]\" or \"[$TRUE$]\"",
				63
			).addExpectedMessage(
				"Use \"[$FALSE$]\" instead of \"false\" in SQL statements", 72
			).addExpectedMessage(
				"Use \"SQLTransformer.transform\" to wrap SQL statement if " +
					"it contains \"[$FALSE$]\" or \"[$TRUE$]\"",
				83
			));
	}

	@Test
	public void testSafeCloseableMissingClose() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"SafeCloseableMissingClose.testjava"
			).addExpectedMessage(
				StringBundler.concat(
					"Missing calling \"close\" to variable ",
					"\"_safeCloseable1\", use \"_safeCloseable1.close\" or ",
					"try-with-resources statement instead"),
				28
			).addExpectedMessage(
				StringBundler.concat(
					"Missing calling \"close\" to variable ",
					"\"_safeCloseable2\", use \"_safeCloseable2.close\" or ",
					"try-with-resources statement instead"),
				29
			));
	}

	@Test
	public void testScreenNavigationEntryKey() throws Exception {
		test("ScreenNavigationEntryKey.testjava");
	}

	@Test
	public void testSealedModifierUsage() throws Exception {
		test(
			"SealedModifierUsage.testjava",
			"Do not use modifier \"sealed\" and \"non-sealed\"", 11);
	}

	@Test
	public void testSecretComparison() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"SecretComparison.testjava"
			).addExpectedMessage(
				"Use \"MessageDigest.isEqual\" to compare secrets, see " +
					"LPD-93281",
				18
			).addExpectedMessage(
				"Use \"MessageDigest.isEqual\" to compare secrets, see " +
					"LPD-93281",
				26
			).addExpectedMessage(
				"Use \"MessageDigest.isEqual\" to compare secrets, see " +
					"LPD-93281",
				32
			));
	}

	@Test
	public void testSecureRandomNumberGeneration() throws Exception {
		test(
			"SecureRandomNumberGeneration.testjava",
			"Use SecureRandomUtil or com.liferay.portal.kernel.security." +
				"SecureRandom instead of java.security.SecureRandom, see " +
					"LPS-39508");
	}

	@Test
	public void testServiceImplGetFetch() throws Exception {
		test(
			"GetFetchServiceImpl.testjava",
			StringBundler.concat(
				"Method \"getDefaultPasswordPolicy\" returns a nullable fetch ",
				"result, which its \"get\" name promises will never be null; ",
				"return a throwing find (raising a NoSuch*Exception) or ",
				"rename the method to \"fetch\""),
			19);
	}

	@Test
	public void testServiceProxyFactoryNewServiceTrackedInstance()
		throws Exception {

		test(
			"ServiceProxyFactoryNewServiceTrackedInstance.testjava",
			"Pass \"ServiceProxyFactoryNewServiceTrackedInstance.class\" as " +
				"the second parameter when calling method " +
					"\"ServiceProxyFactory.newServiceTrackedInstance\"",
			21);
	}

	@Test
	public void testSimplifyListUtilCalls() throws Exception {
		test("SimplifyListUtilCalls.testjava");
	}

	@Test
	public void testSizeIsZero() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"SizeIsZero.testjava"
			).addExpectedMessage(
				"Use method \"_testList.isEmpty()\" instead", 19
			).addExpectedMessage(
				"Use method \"myList.isEmpty()\" instead", 24
			));
	}

	@Test
	public void testSortAnnotationParameters() throws Exception {
		test("SortAnnotationParameters.testjava");
	}

	@Test
	public void testSortChainedMethodCalls() throws Exception {
		test("SortChainedMethodCalls.testjava");
	}

	@Test
	public void testSortExceptions() throws Exception {
		test("SortExceptions.testjava");
	}

	@Test
	public void testSortJavaTerms() throws Exception {
		test("SortJavaTerms1.testjava");
		test("SortJavaTerms2.testjava");
		test("SortJavaTerms3.testjava");
		test("SortJavaTerms4.testjava");
		test("SortJavaTerms5.testjava");
	}

	@Test
	public void testSortMethodCalls() throws Exception {
		test("SortMethodCalls.testjava");
	}

	@Test
	public void testSortMethodsWithAnnotatedParameters() throws Exception {
		test("SortMethodsWithAnnotatedParameters.testjava");
	}

	@Test
	public void testStaticBlock() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"StaticBlock.testjava"
			).addExpectedMessage(
				"No need to use static block for assigning \"_list1\"", 71
			).addExpectedMessage(
				"No need to use static block for assigning \"_list2\"", 72
			).addExpectedMessage(
				"No need to use static block for method call \"_map.put\"", 96
			).addExpectedMessage(
				"No need to use static block for assigning \"_list\"", 171
			));
	}

	@Test
	public void testStaticFinalLog() throws Exception {
		test("StaticFinalLog.testjava");
	}

	@Test
	public void testStringConcatenation() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"StringConcatenation.testjava"
			).addExpectedMessage(
				"When concatenating multiple literal strings, only the first " +
					"literal string can start with \" \"",
				19
			).addExpectedMessage(
				"Use method \"StringBundler.concat\" when concatenating more " +
					"than 3 strings",
				33
			).addExpectedMessage(
				"Do not use \"StringBundler.concat\" when concatenating less " +
					"than 3 elements",
				41
			));
	}

	@Test
	public void testSwitchExpression() throws Exception {
		test(
			"SwitchExpression.testjava",
			"Use \"if/else\" statement instead of \"switch\"", 14);
	}

	@Test
	public void testTestClassGetterSetterCallsOrder() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"TestClassGetterSetterCallsOrderTest.testjava"
			).addExpectedMessage(
				"Move the call to \"themeDisplay.getPortletDisplay\" at line " +
					"\"29\" before the setter calls starting at line \"26\"",
				29
			).addExpectedMessage(
				"Move the call to \"mockHttpServletRequest.getAttribute\" at " +
					"line \"38\" before the setter calls starting at line " +
						"\"35\"",
				38
			).addExpectedMessage(
				"Move the call to \"mockHttpServletRequest.getAttribute\" at " +
					"line \"84\" before the setter calls starting at line " +
						"\"80\"",
				84
			));
	}

	@Test
	public void testTestClassMockRequestAddSetCallsOrder() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"TestClassMockRequestAddSetCallsOrderTest.testjava"
			).addExpectedMessage(
				"Move the call to \"mockLiferayPortletActionRequest." +
					"addParameter\" at line \"34\" after the definition of " +
						"\"mockLiferayPortletActionRequest\" at line \"24\"",
				34
			).addExpectedMessage(
				"Move the call to \"mockHttpServletRequest.addParameter\" at " +
					"line \"46\" before the setter calls starting at line " +
						"\"42\"",
				46
			).addExpectedMessage(
				"Move the call to \"mockHttpServletRequest.addParameter\" at " +
					"line \"91\" before the setter calls starting at line " +
						"\"90\"",
				91
			).addExpectedMessage(
				"Move the call to \"mockLiferayPortletActionRequest." +
					"addParameter\" at line \"113\" before the setter calls " +
						"starting at line \"110\"",
				113
			).addExpectedMessage(
				"Move the call to \"mockHttpServletRequest.addParameter\" at " +
					"line \"147\" before the setter calls starting at line " +
						"\"146\"",
				147
			));
	}

	@Test
	public void testTestClassStaticInitializer() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"TestClassStaticInitializer.testjava"
			).addExpectedMessage(
				StringBundler.concat(
					"Do not use class \"PortalUtil\" in a static initializer ",
					"of an Arquillian test, since it needs the portal but ",
					"static initializers also run in the client JVM. ",
					"Initialize it in a @Before or @BeforeClass method or ",
					"where it is used"),
				82
			).addExpectedMessage(
				StringBundler.concat(
					"Do not use \"DLTestUtil.randomTextFileBytes\" in a ",
					"static initializer of an Arquillian test, since it needs ",
					"the portal but static initializers also run in the ",
					"client JVM. Initialize it in a @Before or @BeforeClass ",
					"method or where it is used"),
				91
			).addExpectedMessage(
				StringBundler.concat(
					"Use \"RandomTestUtil.randomInt\" instead of ",
					"\"RandomTestUtil.nextInt\" in a static initializer of an ",
					"Arquillian test, since \"RandomTestUtil.nextInt\" needs ",
					"the portal but static initializers also run in the ",
					"client JVM"),
				97
			).addExpectedMessage(
				StringBundler.concat(
					"Do not use \"RandomTestUtil.randomString\" with ",
					"\"TikaRandomizerBumper\" in a static initializer of an ",
					"Arquillian test, since it needs the portal but static ",
					"initializers also run in the client JVM. Initialize it ",
					"in a @Before or @BeforeClass method or where it is used"),
				99
			).addExpectedMessage(
				StringBundler.concat(
					"Do not use class \"TestPropsValues\" in a static ",
					"initializer of an Arquillian test, since it needs the ",
					"portal but static initializers also run in the client ",
					"JVM. Initialize it in a @Before or @BeforeClass method ",
					"or where it is used"),
				109
			));
	}

	@Test
	public void testTextBlock() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"TextBlock.testjava"
			).addExpectedMessage(
				"Do not use text block", 14
			).addExpectedMessage(
				"Do not use text block", 23
			).addExpectedMessage(
				"Do not use text block", 29
			).addExpectedMessage(
				"Do not use text block", 42
			));
	}

	@Test
	public void testThreadVariableName() throws Exception {
		test(
			"ThreadVariableName.testjava",
			"Rename thread to \"Lock Create Thread\"", 14);
	}

	@Test
	public void testThrowsSystemException() throws Exception {
		test("ThrowsSystemException.testjava");
	}

	@Test
	public void testToJSONStringMethodCalls() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"ToJSONStringMethodCalls.testjava"
			).addExpectedMessage(
				"Use \"toString\" instead of \"toJSONString\"", 21
			).addExpectedMessage(
				"Use \"toString\" instead of \"toJSONString\"", 30
			).addExpectedMessage(
				"Use \"toString\" instead of \"toJSONString\"", 34
			).addExpectedMessage(
				"Use \"toString\" instead of \"toJSONString\"", 58
			));
	}

	@Test
	public void testToSQLCall() throws Exception {
		test(
			"ToSQLCall.testjava",
			"Use \"toSQL(string -> {}, astNodeListener)\" instead of " +
				"\"toSQL(astNodeListener)\" when the SQL string is unused, " +
					"see LPD-113238",
			19);
	}

	@Test
	public void testTruncateLongLines() throws Exception {
		test("TruncateLongLines.testjava");
	}

	@Test
	public void testTypedPropertyKey() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"TypedPropertyKey.testjava"
			).addExpectedMessage(
				"The typed key syntax \"service.ranking:Integer\" is only " +
					"parsed in component property strings, use the plain key " +
						"\"service.ranking\" with a typed value",
				30
			).addExpectedMessage(
				"The typed key syntax \"service.ranking:Integer\" is only " +
					"parsed in component property strings, use the plain key " +
						"\"service.ranking\" with a typed value",
				37
			).addExpectedMessage(
				"The typed key syntax \"order:Double\" is only parsed in " +
					"component property strings, use the plain key \"order\" " +
						"with a typed value",
				44
			).addExpectedMessage(
				"The typed key syntax \"order:Double\" is only parsed in " +
					"component property strings, use the plain key \"order\" " +
						"in a filter",
				46
			).addExpectedMessage(
				"The typed key syntax \"order:Double\" is only parsed in " +
					"component property strings, use the plain key \"order\" " +
						"in a filter",
				47
			).addExpectedMessage(
				"The typed key syntax \"service.ranking:Integer\" is only " +
					"parsed in component property strings, use the plain key " +
						"\"service.ranking\" in a filter",
				47
			).addExpectedMessage(
				"The typed key syntax \"service.ranking:Integer\" is only " +
					"parsed in component property strings, use the plain key " +
						"\"service.ranking\" in a filter",
				50
			));
	}

	@Test
	public void testUnnecessaryConfigurationPolicy() throws Exception {
		test(
			"UnnecessaryConfigurationPolicy.testjava",
			"Remove \"configurationPolicy = ConfigurationPolicy.OPTIONAL\" " +
				"as it is unnecessary",
			14);
	}

	@Test
	public void testUnnecessaryMethodCalls() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"UnnecessaryMethodCalls.testjava"
			).addExpectedMessage(
				"Use \"webCachePool\" instead of calling method " +
					"\"_getWebCachePool\"",
				26
			).addExpectedMessage(
				"Use \"webCachePool\" instead of calling method " +
					"\"_getWebCachePool\"",
				34
			).addExpectedMessage(
				"Use \"this.name\" instead of calling method \"_getName\"", 38
			).addExpectedMessage(
				"Use \"webCachePool\" instead of calling method " +
					"\"_getWebCachePool\"",
				44
			).addExpectedMessage(
				"Use \"webCachePool_1\" instead of calling method " +
					"\"getWebCachePool\"",
				70
			));
	}

	@Test
	public void testUnnecessaryTypeCastInStringBundlerConcat()
		throws Exception {

		test("UnnecessaryTypeCastInStringBundlerConcat.testjava");
	}

	@Test
	public void testUnnecessaryUpgradeProcessClass() throws Exception {
		test(
			"UnnecessaryUpgradeProcessClass.testjava",
			"No need to create \"UnnecessaryUpgradeProcessClass\" class. " +
				"Replace it by inline calls to the \"UpgradeProcessFactory\" " +
					"class in the registrator class",
			13);
	}

	@Test
	public void testUnresolvedCredentialReads() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"unresolvedcredentialreads/UnresolvedCredentialReads.testjava"
			).addDependentFileName(
				"unresolvedcredentialreads/portal-impl/src/com/liferay/portal" +
					"/configuration/SecretResolverConfiguration.testjava"
			).addExpectedMessage(
				"Resolve \"password()\" through \"SecretResolver\" or " +
					"\"SecretResolverUtil\" before using the value, see " +
						"LPD-107260",
				27
			).addExpectedMessage(
				"Resolve \"password()\" through \"SecretResolver\" or " +
					"\"SecretResolverUtil\" before using the value, see " +
						"LPD-107260",
				49
			).addExpectedMessage(
				"Resolve \"password()\" through \"SecretResolver\" or " +
					"\"SecretResolverUtil\" before using the value, see " +
						"LPD-107260",
				65
			).addExpectedMessage(
				"Resolve \"password()\" through \"SecretResolver\" or " +
					"\"SecretResolverUtil\" before using the value, see " +
						"LPD-107260",
				69
			).addExpectedMessage(
				"Resolve \"password()\" through \"SecretResolver\" or " +
					"\"SecretResolverUtil\" before using the value, see " +
						"LPD-107260",
				90
			));
	}

	@Test
	public void testUnusedImport() throws Exception {
		test("UnusedImport.testjava");
	}

	@Test
	public void testUnusedMethods() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"UnusedMethods.testjava"
			).addExpectedMessage(
				"Method \"_getInteger\" is unused", 24
			).addExpectedMessage(
				"Method \"_getString\" is unused", 32
			));
	}

	@Test
	public void testUnusedParameter() throws Exception {
		test("UnusedParameter.testjava", "Parameter \"color\" is unused", 23);
	}

	@Test
	public void testUnusedParameterDSLifecycleMethods() throws Exception {
		test(
			"UnusedParameterDSLifecycleMethods.testjava",
			"Parameter \"bundleContext\" is unused", 33);
	}

	@Test
	public void testUnusedVariable() throws Exception {
		test(
			SourceProcessorTestParameters.create(
				"UnusedVariable.testjava"
			).addExpectedMessage(
				"Variable \"matcher\" is unused", 17
			).addExpectedMessage(
				"Variable \"hello\" is unused", 20
			).addExpectedMessage(
				"Variable \"_s\" is unused", 32
			));
	}

	@Test
	public void testUpgradeDropTable() throws Exception {
		test("UpgradeDropTable.testjava");
	}

	@Test
	public void testUpgradeProcessUnnecessaryIfStatement() throws Exception {
		test(
			"UpgradeProcessUnnecessaryIfStatement1.testjava",
			"No need to use if-statement to wrap \"alterColumn*\" and " +
				"\"alterTable*\" calls",
			17);
		test(
			"UpgradeProcessUnnecessaryIfStatement2.testjava",
			"No need to use if-statement to wrap \"alterColumn*\" and " +
				"\"alterTable*\" calls",
			17);
	}

	@Test
	public void testUsePassedInVariable() throws Exception {
		test("UsePassedInVariable.testjava");
	}

}