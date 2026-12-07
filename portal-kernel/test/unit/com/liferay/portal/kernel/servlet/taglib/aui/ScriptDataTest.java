/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.servlet.taglib.aui;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.content.security.policy.ContentSecurityPolicyNonceProvider;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import java.io.CharArrayWriter;
import java.io.Writer;

import java.util.Arrays;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Iván Zaera Avellón
 */
public class ScriptDataTest {

	@Before
	public void setUp() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		_serviceRegistration = bundleContext.registerService(
			ContentSecurityPolicyNonceProvider.class,
			httpServletRequest -> StringPool.BLANK, null);
	}

	@After
	public void tearDown() {
		_serviceRegistration.unregister();
	}

	@Test
	public void testAMDCodeIsWrappedInIIFE() throws Exception {
		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				Arrays.asList(new AMDRequire("frontend-js-web")), null,
				"content", null));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		String code = writer.toString();

		Assert.assertTrue(code.contains("(function() {\ncontent\n})();"));
	}

	@Test
	public void testAUICodeIsWrappedInIIFE() throws Exception {
		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				null, Arrays.asList("aui-use-1", "aui-use-2"), "content",
				null));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		String code = writer.toString();

		Assert.assertTrue(code.contains("(function() {\ncontent\n})();"));
	}

	@Test
	public void testAliasedESImports() throws Exception {
		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				null, null, "content",
				Arrays.asList(new ESImport("alias", "module", "symbol"))));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		String code = writer.toString();

		Assert.assertTrue(
			code, code.contains("import {symbol as alias} from 'module';"));
	}

	@Test
	public void testESCodeIsWrappedInBlock() throws Exception {
		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				null, null, "content",
				Arrays.asList(new ESImport("frontend-js-web", "openDialog"))));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		String code = writer.toString();

		Assert.assertTrue(code.contains("{\ncontent\n}\n"));
	}

	@Test
	public void testESImports() throws Exception {
		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				null, null, "content",
				Arrays.asList(new ESImport("module", "symbol"))));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		String code = writer.toString();

		Assert.assertTrue(
			code, code.contains("import {symbol} from 'module';"));
	}

	@Test
	public void testGenerateVariableReplacesInvalidFirstCharacter()
		throws Exception {

		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				Arrays.asList(
					new AMDRequire("_Var"), new AMDRequire("1Var"),
					new AMDRequire("*Var"), new AMDRequire("/Var")),
				null, "content", null));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		_assertAliases(writer.toString(), "_Var", "_Var1", "_Var2", "_Var3");
	}

	@Test
	public void testGenerateVariableStripsInvalidCharacters() throws Exception {
		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				Arrays.asList(
					new AMDRequire("var"), new AMDRequire("V ar"),
					new AMDRequire("va*r"), new AMDRequire("var/")),
				null, "content", null));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		_assertAliases(writer.toString(), "_var", "vAr", "vaR", "var1");
	}

	@Test
	public void testGenerateVariableStripsLastInvalidCharacter()
		throws Exception {

		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				Arrays.asList(new AMDRequire("var!")), null, "content", null));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		_assertAliases(writer.toString(), "_var");
	}

	@Test
	public void testRepeatedVariablesOfAllKind() throws Exception {
		ScriptData scriptData = new ScriptData();

		String portletId = RandomTestUtil.randomString();

		scriptData.append(
			portletId,
			new JSFragment(
				Arrays.asList(new AMDRequire("frontend-js-web")), null,
				"content1",
				Arrays.asList(
					new ESImport("frontend-js-web", "openDialog"),
					new ESImport(
						"myOpenDialog", "frontend-js-web", "openDialog"),
					new ESImport("react", "react"))));

		scriptData.append(
			portletId,
			new JSFragment(
				Arrays.asList(new AMDRequire("frontend-js-web")), null,
				"content2",
				Arrays.asList(
					new ESImport("frontend-js-web", "openDialog"),
					new ESImport(
						"myOpenDialog2", "frontend-js-web", "openDialog"),
					new ESImport("react", "react"))));

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				Arrays.asList(
					new AMDRequire("frontend-js-web"), new AMDRequire("react")),
				null, "content3",
				Arrays.asList(
					new ESImport("frontend-js-web", "openDialog"),
					new ESImport(
						"myOpenDialog2", "frontend-js-web", "openDialog"))));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		String code = writer.toString();

		Assert.assertTrue(
			"ES imports are correctly rendered",
			code.contains(
				"import {openDialog} from 'frontend-js-web';\n" +
					"import {react} from 'react';\n"));

		Assert.assertTrue(
			"AMD requires are correctly rendered",
			code.contains(
				StringBundler.concat(
					"Liferay.Loader.require(\n", "'frontend-js-web',\n",
					"'react',\n", "function(frontendJsWeb, react0) {\n")));

		Assert.assertTrue(
			"First JS fragment is correctly rendered",
			code.contains(
				StringBundler.concat(
					"(function() {\n", "const myOpenDialog = openDialog;\n",
					"content1\n", "})();\n")));

		Assert.assertTrue(
			"Second JS fragment is correctly rendered",
			code.contains(
				StringBundler.concat(
					"(function() {\n", "const myOpenDialog2 = openDialog;\n",
					"content2\n", "})();\n")));

		Assert.assertTrue(
			"Third JS fragment is correctly rendered",
			code.contains(
				StringBundler.concat(
					"(function() {\n", "const react = react0;\n",
					"const myOpenDialog2 = openDialog;\n", "content3\n",
					"})();\n")));
	}

	@Test
	public void testSameAliasAndSymbolOmitsAlias() throws Exception {
		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				null, null, "content",
				Arrays.asList(new ESImport("symbol", "module", "symbol"))));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		String code = writer.toString();

		Assert.assertTrue(
			code, code.contains("import {symbol} from 'module';"));
	}

	@Test
	public void testScriptTypeIsModuleWhenESMImportsArePresent()
		throws Exception {

		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				null, null, "content",
				Arrays.asList(new ESImport("frontend-js-web", "openDialog"))));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		String code = writer.toString();

		Assert.assertTrue(code.contains("<script type=\"module\">"));
	}

	@Test
	public void testScriptTypeIsOmittedWhenOnlyAMDRequiresArePresent()
		throws Exception {

		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				Arrays.asList(new AMDRequire(RandomTestUtil.randomString())),
				null, RandomTestUtil.randomString(), null));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		String code = writer.toString();

		Assert.assertTrue(code.startsWith("<script>\n"));
	}

	@Test
	public void testScriptTypeIsTextJavaScriptWhenESMImportsAreMissing()
		throws Exception {

		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(null, null, "content", null));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		String code = writer.toString();

		Assert.assertTrue(code.contains("<script type=\"text/javascript\">"));
	}

	@Test
	public void testSymbolLessESImports() throws Exception {
		ScriptData scriptData = new ScriptData();

		scriptData.append(
			RandomTestUtil.randomString(),
			new JSFragment(
				null, null, "content",
				Arrays.asList(
					new ESImport("alias", "module", StringPool.BLANK))));

		Writer writer = new CharArrayWriter();

		scriptData.writeTo(writer);

		String code = writer.toString();

		Assert.assertTrue(code, code.contains("import alias from 'module';"));
	}

	private void _assertAliases(String code, String... aliases) {
		for (String alias : aliases) {
			Assert.assertTrue(alias + " was not found", code.contains(alias));
		}
	}

	private ServiceRegistration<ContentSecurityPolicyNonceProvider>
		_serviceRegistration;

}