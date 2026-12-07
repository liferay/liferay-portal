/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.rest.builder.internal.freemarker.util;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.tools.rest.builder.internal.freemarker.tool.java.parser.util.OpenAPIParserUtil;
import com.liferay.portal.tools.rest.builder.internal.util.FileUtil;
import com.liferay.portal.tools.rest.builder.internal.yaml.config.ConfigYAML;
import com.liferay.portal.tools.rest.builder.internal.yaml.openapi.Schema;

import java.io.File;

import java.net.URL;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * @author Adolfo Pérez
 * @author Petteri Karttunen
 */
public class OpenAPIUtilTest {

	@Test
	public void testFormatPlural() {
		_testFormatPlural(15, "car10s", "car10");
		_testFormatPlural(15, "category1s", "category1");
		_testFormatPlural(16, "123", "123");
		_testFormatPlural(16, "batches", "batch");
		_testFormatPlural(16, "boxes", "box");
		_testFormatPlural(16, "boys", "boy");
		_testFormatPlural(16, "buses", "bus");
		_testFormatPlural(16, "cars", "car");
		_testFormatPlural(16, "cars10", "car10");
		_testFormatPlural(16, "categories", "category");
		_testFormatPlural(16, "categories1", "category1");
		_testFormatPlural(16, "days", "day");
		_testFormatPlural(16, "dishes", "dish");
		_testFormatPlural(16, "guys", "guy");
		_testFormatPlural(16, "keys", "key");
		_testFormatPlural(16, "quizes", "quiz");
		_testFormatPlural(16, StringPool.BLANK, StringPool.BLANK);
		_testFormatPlural(16, null, null);
	}

	@Test
	public void testFormatSingular() {
		_testFormatSingular(1, "clas", "class");
		_testFormatSingular(1, "status1", "status1");
		_testFormatSingular(15, "cars10", "cars10");
		_testFormatSingular(15, "categories1", "categories1");
		_testFormatSingular(15, "warehous", "warehouses");
		_testFormatSingular(15, "warehouses1", "warehouses1");
		_testFormatSingular(16, "123", "123");
		_testFormatSingular(16, "base", "bases");
		_testFormatSingular(16, "batche", "batches");
		_testFormatSingular(16, "box", "boxes");
		_testFormatSingular(16, "bus", "buses");
		_testFormatSingular(16, "car", "car");
		_testFormatSingular(16, "car", "cars");
		_testFormatSingular(16, "car10", "cars10");
		_testFormatSingular(16, "category", "categories");
		_testFormatSingular(16, "category1", "categories1");
		_testFormatSingular(16, "clause", "clauses");
		_testFormatSingular(16, "dishe", "dishes");
		_testFormatSingular(16, "key", "keys");
		_testFormatSingular(16, "status", "status");
		_testFormatSingular(16, "status1", "status1");
		_testFormatSingular(16, "warehouse", "warehouses");
		_testFormatSingular(16, "warehouse1", "warehouses1");
		_testFormatSingular(16, StringPool.BLANK, StringPool.BLANK);
		_testFormatSingular(16, null, null);
		_testFormatSingular(17, "batch", "batches");
		_testFormatSingular(17, "batch1", "batches1");
		_testFormatSingular(17, "dish", "dishes");
		_testFormatSingular(17, "launch", "launches");
		_testFormatSingular(6, "class", "class");
		_testFormatSingular(6, "statu", "status");
	}

	@Test
	public void testGetAllExternalSchemas() throws Exception {
		File file = _writeOpenAPIFile(
			"direct-reference", "direct-reference-rest-openapi.yaml");

		_writeOpenAPIFile(
			"transitive-reference", "transitive-reference-rest-openapi.yaml");
		_writeOpenAPIFile(
			"referenced-schema", "referenced-schema-rest-openapi.yaml");
		_writeOpenAPIFile(
			"colliding-schema", "colliding-schema-rest-openapi.yaml");

		ConfigYAML configYAML = _createConfigYAML(file);

		Map<String, Schema> schemas = OpenAPIUtil.getAllExternalSchemas(
			configYAML, OpenAPIParserUtil.loadOpenAPIYAML(FileUtil.read(file)));

		Schema creator = schemas.get("Creator");

		Map<String, Schema> creatorPropertySchemas =
			creator.getPropertySchemas();

		Assert.assertTrue(creatorPropertySchemas.containsKey("userGroups"));

		Schema userGroupBrief = schemas.get("UserGroupBrief");

		Map<String, Schema> userGroupBriefPropertySchemas =
			userGroupBrief.getPropertySchemas();

		Assert.assertEquals(
			new HashSet<>(Arrays.asList("id", "name", "roleBriefs")),
			userGroupBriefPropertySchemas.keySet());
	}

	@Test
	public void testGetAllExternalSchemasWithDuplicateSchemaName()
		throws Exception {

		File file = _writeOpenAPIFile(
			"duplicate-reference", "duplicate-reference-rest-openapi.yaml");

		_writeOpenAPIFile("reference-a", "shared-schema-rest-openapi.yaml");
		_writeOpenAPIFile("reference-b", "shared-schema-rest-openapi.yaml");

		ConfigYAML configYAML = _createConfigYAML(file);

		try {
			OpenAPIUtil.getAllExternalSchemas(
				configYAML,
				OpenAPIParserUtil.loadOpenAPIYAML(FileUtil.read(file)));

			Assert.fail();
		}
		catch (IllegalStateException illegalStateException) {
			String message = illegalStateException.getMessage();

			Assert.assertTrue(
				message,
				message.contains("External schema Shared is declared in both"));
		}
	}

	@Test
	public void testGetAllExternalSchemasWithUndeclaredSchema()
		throws Exception {

		File file = _writeOpenAPIFile(
			"undeclared-reference", "undeclared-reference-rest-openapi.yaml");

		_writeOpenAPIFile("reference-a", "shared-schema-rest-openapi.yaml");

		ConfigYAML configYAML = _createConfigYAML(file);

		try {
			OpenAPIUtil.getAllExternalSchemas(
				configYAML,
				OpenAPIParserUtil.loadOpenAPIYAML(FileUtil.read(file)));

			Assert.fail();
		}
		catch (IllegalStateException illegalStateException) {
			String message = illegalStateException.getMessage();

			Assert.assertTrue(
				message, message.contains("Schema Missing is not declared in"));
		}
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private ConfigYAML _createConfigYAML(File file) {
		ConfigYAML configYAML = new ConfigYAML();

		configYAML.setBaseDir(file.getParent());
		configYAML.setCompatibilityVersion(16);

		return configYAML;
	}

	private String _read(String fileName) throws Exception {
		URL url = OpenAPIUtilTest.class.getResource("dependencies/" + fileName);

		return FileUtil.read(new File(url.toURI()));
	}

	private void _testFormatPlural(
		int compatibilityVersion, String expected, String s) {

		ConfigYAML configYAML = new ConfigYAML();

		configYAML.setCompatibilityVersion(compatibilityVersion);

		Assert.assertEquals(expected, OpenAPIUtil.formatPlural(configYAML, s));
	}

	private void _testFormatSingular(
		int compatibilityVersion, String expected, String s) {

		ConfigYAML configYAML = new ConfigYAML();

		configYAML.setCompatibilityVersion(compatibilityVersion);

		Assert.assertEquals(
			expected, OpenAPIUtil.formatSingular(configYAML, s));
	}

	private File _writeOpenAPIFile(String moduleName, String resourceName)
		throws Exception {

		File moduleDir = temporaryFolder.newFolder(moduleName);

		File file = new File(moduleDir, "rest-openapi.yaml");

		FileUtil.write(file, _read(resourceName));

		return file;
	}

}