/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.rest.builder.internal.freemarker.util;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.TextFormatter;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.tools.rest.builder.internal.freemarker.tool.java.parser.util.OpenAPIParserUtil;
import com.liferay.portal.tools.rest.builder.internal.yaml.YAMLUtil;
import com.liferay.portal.tools.rest.builder.internal.yaml.config.ConfigYAML;
import com.liferay.portal.tools.rest.builder.internal.yaml.openapi.Components;
import com.liferay.portal.tools.rest.builder.internal.yaml.openapi.Discriminator;
import com.liferay.portal.tools.rest.builder.internal.yaml.openapi.Info;
import com.liferay.portal.tools.rest.builder.internal.yaml.openapi.Items;
import com.liferay.portal.tools.rest.builder.internal.yaml.openapi.OpenAPIYAML;
import com.liferay.portal.tools.rest.builder.internal.yaml.openapi.Schema;

import java.io.File;

import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Peter Shin
 */
public class OpenAPIUtil {

	public static String escapeVersion(OpenAPIYAML openAPIYAML) {
		Info info = openAPIYAML.getInfo();

		String version = info.getVersion();

		if (Validator.isNull(version)) {
			return null;
		}

		Matcher matcher = _nondigitPattern.matcher(version);

		String escapedVersion = matcher.replaceAll("_");

		matcher = _leadingUnderscorePattern.matcher(escapedVersion);

		return "v" + matcher.replaceFirst("");
	}

	public static String formatPlural(ConfigYAML configYAML, String s) {
		if (!ConfigUtil.isVersionCompatible(configYAML, 16)) {
			return TextFormatter.formatPlural(s);
		}

		return _format(s, TextFormatter::formatPlural);
	}

	public static String formatSingular(ConfigYAML configYAML, String s) {
		if (!ConfigUtil.isVersionCompatible(configYAML, 16)) {
			return _formatSingular(configYAML, s);
		}

		return _format(s, string -> _formatSingular(configYAML, string));
	}

	public static Map<String, Schema> getAllExternalSchemas(
			ConfigYAML configYAML, OpenAPIYAML openAPIYAML)
		throws Exception {

		Map<String, Schema> allExternalSchemas = new TreeMap<>();

		Map<String, Map<String, Schema>> externalSchemasMap = new HashMap<>();

		Map<String, String> externalSchemaDocumentPaths = new HashMap<>();

		Queue<DocumentSchemasHolder> queue = new LinkedList<>();

		for (String externalReference :
				OpenAPIParserUtil.getExternalReferences(openAPIYAML)) {

			_addReferencedSchema(
				allExternalSchemas, configYAML, externalSchemaDocumentPaths,
				externalSchemasMap, queue, externalReference, null);
		}

		DocumentSchemasHolder documentSchemasHolder = null;

		while ((documentSchemasHolder = queue.poll()) != null) {
			for (Map.Entry<String, Schema> entry :
					documentSchemasHolder._schemas.entrySet()) {

				Schema schema = entry.getValue();

				Discriminator discriminator = schema.getDiscriminator();

				if ((discriminator != null) &&
					(discriminator.getMapping() != null)) {

					Map<String, String> mapping = discriminator.getMapping();

					for (String mappingReference : mapping.values()) {
						_addReferencedSchema(
							allExternalSchemas, configYAML,
							externalSchemaDocumentPaths, externalSchemasMap,
							queue, mappingReference,
							documentSchemasHolder._path);
					}
				}

				Map<String, Schema> propertySchemas = null;

				Items items = schema.getItems();

				if (items != null) {
					if (items.getReference() != null) {
						_addReferencedSchema(
							allExternalSchemas, configYAML,
							externalSchemaDocumentPaths, externalSchemasMap,
							queue, items.getReference(),
							documentSchemasHolder._path);
					}
					else {
						propertySchemas = items.getPropertySchemas();
					}
				}
				else if (schema.getAllOfSchemas() != null) {
					for (Schema allOfSchema : schema.getAllOfSchemas()) {
						if (allOfSchema.getReference() != null) {
							_addReferencedSchema(
								allExternalSchemas, configYAML,
								externalSchemaDocumentPaths, externalSchemasMap,
								queue, allOfSchema.getReference(),
								documentSchemasHolder._path);
						}
						else if (allOfSchema.getPropertySchemas() != null) {
							queue.add(
								new DocumentSchemasHolder(
									documentSchemasHolder._path,
									allOfSchema.getPropertySchemas()));
						}
					}
				}
				else if (schema.getReference() != null) {
					_addReferencedSchema(
						allExternalSchemas, configYAML,
						externalSchemaDocumentPaths, externalSchemasMap, queue,
						schema.getReference(), documentSchemasHolder._path);
				}
				else {
					propertySchemas = schema.getPropertySchemas();
				}

				if (propertySchemas == null) {
					continue;
				}

				String schemaName = StringUtil.upperCaseFirstLetter(
					entry.getKey());

				if (items != null) {
					schemaName = formatSingular(configYAML, schemaName);
				}

				_putSchema(
					allExternalSchemas, documentSchemasHolder._path,
					externalSchemaDocumentPaths, schema, schemaName);

				queue.add(
					new DocumentSchemasHolder(
						documentSchemasHolder._path, propertySchemas));
			}
		}

		return allExternalSchemas;
	}

	public static Map<String, Schema> getAllSchemas(
		ConfigYAML configYAML, OpenAPIYAML openAPIYAML) {

		Map<String, Schema> allSchemas = new TreeMap<>();

		Components components = openAPIYAML.getComponents();

		if (components == null) {
			return allSchemas;
		}

		Queue<Map<String, Schema>> queue = new LinkedList<>();

		queue.add(components.getSchemas());

		Map<String, Schema> map = null;

		while ((map = queue.poll()) != null) {
			for (Map.Entry<String, Schema> entry : map.entrySet()) {
				Schema schema = entry.getValue();

				Map<String, Schema> propertySchemas = null;

				Items items = schema.getItems();

				if (items != null) {
					propertySchemas = items.getPropertySchemas();
				}
				else if (schema.getAllOfSchemas() != null) {
					if (_isAnyAllOfSchemasMissing(schema, allSchemas)) {
						queue.add(
							Collections.singletonMap(
								entry.getKey(), entry.getValue()));

						continue;
					}

					propertySchemas = OpenAPIParserUtil.getAllOfPropertySchemas(
						configYAML, schema, allSchemas);

					if (schema.isMergeProperties() &&
						ConfigUtil.isVersionCompatible(configYAML, 4)) {

						schema.setPropertySchemas(propertySchemas);
					}
				}
				else {
					propertySchemas = schema.getPropertySchemas();
				}

				if (propertySchemas == null) {
					List<Schema> allOfSchemas = schema.getAllOfSchemas();

					if (allOfSchemas == null) {
						continue;
					}

					boolean polymorphicChild = false;

					for (Schema allOfSchema : allOfSchemas) {
						if (allOfSchema.getReference() == null) {
							continue;
						}

						Schema referenceSchema = allSchemas.get(
							OpenAPIParserUtil.getReferenceName(
								allOfSchema.getReference()));

						if (referenceSchema.getDiscriminator() == null) {
							continue;
						}

						polymorphicChild = true;

						break;
					}

					if (!polymorphicChild) {
						continue;
					}
				}

				String schemaName = StringUtil.upperCaseFirstLetter(
					entry.getKey());

				if (items != null) {
					schemaName = formatSingular(configYAML, schemaName);
				}

				allSchemas.put(schemaName, schema);

				if (schema.getOneOfSchemas() != null) {
					for (Schema oneOfSchema : schema.getOneOfSchemas()) {
						Map<String, Schema> schemas =
							oneOfSchema.getPropertySchemas();

						Set<String> keys = schemas.keySet();

						Iterator<String> iterator = keys.iterator();

						String schemaKey = StringUtil.upperCaseFirstLetter(
							iterator.next());

						Schema curSchema = allSchemas.putIfAbsent(
							schemaKey, oneOfSchema);

						if (curSchema != null) {
							continue;
						}

						queue.add(schemas);
					}
				}

				queue.add(propertySchemas);
			}
		}

		return allSchemas;
	}

	public static Map<String, Schema> getEnumSchemas(
		ConfigYAML configYAML, Map<String, Schema> schemas) {

		Map<String, Schema> globalEnumSchemas = new TreeMap<>();

		for (Map.Entry<String, Schema> entry : schemas.entrySet()) {
			Schema schema = entry.getValue();

			Map<String, Schema> propertySchemas = null;

			Items items = schema.getItems();

			if (items != null) {
				propertySchemas = items.getPropertySchemas();
			}
			else if (schema.getAllOfSchemas() != null) {
				propertySchemas = OpenAPIParserUtil.getAllOfPropertySchemas(
					configYAML, schema, schemas);
			}
			else {
				propertySchemas = schema.getPropertySchemas();
			}

			if ((propertySchemas != null) || (schema.getEnumValues() == null)) {
				continue;
			}

			String schemaName = StringUtil.upperCaseFirstLetter(entry.getKey());

			if (items != null) {
				schemaName = formatSingular(configYAML, schemaName);
			}

			globalEnumSchemas.put(schemaName, schema);
		}

		return globalEnumSchemas;
	}

	public static Map<String, Schema> getGlobalEnumSchemas(
		ConfigYAML configYAML, OpenAPIYAML openAPIYAML) {

		Components components = openAPIYAML.getComponents();

		if (components == null) {
			return Collections.emptyMap();
		}

		return getEnumSchemas(configYAML, components.getSchemas());
	}

	private static void _addReferencedSchema(
			Map<String, Schema> allExternalSchemas, ConfigYAML configYAML,
			Map<String, String> externalSchemaDocumentPaths,
			Map<String, Map<String, Schema>> externalSchemasMap,
			Queue<DocumentSchemasHolder> queue, String reference,
			String referencingDocumentPath)
		throws Exception {

		String documentPath = _resolveDocumentPath(
			configYAML, reference, referencingDocumentPath);

		String referenceName = OpenAPIParserUtil.getReferenceName(reference);

		Map<String, Schema> externalSchemas =
			externalSchemasMap.computeIfAbsent(
				documentPath,
				path -> getAllSchemas(
					configYAML, YAMLUtil.loadOpenAPIYAML(new File(path))));

		Schema schema = externalSchemas.get(referenceName);

		if (schema == null) {
			throw new IllegalStateException(
				StringBundler.concat(
					"Schema ", referenceName, " is not declared in ",
					documentPath));
		}

		if (documentPath.equals(
				externalSchemaDocumentPaths.get(referenceName))) {

			return;
		}

		_putSchema(
			allExternalSchemas, documentPath, externalSchemaDocumentPaths,
			schema, referenceName);

		queue.add(
			new DocumentSchemasHolder(
				documentPath, Collections.singletonMap(referenceName, schema)));
	}

	private static String _format(String s, Function<String, String> function) {
		if (Validator.isNull(s)) {
			return s;
		}

		int pos = s.length();

		while ((pos > 0) && Character.isDigit(s.charAt(pos - 1))) {
			pos--;
		}

		if (pos == s.length()) {
			return function.apply(s);
		}

		String prefix = s.substring(0, pos);

		return function.apply(prefix) + s.substring(pos);
	}

	private static String _formatSingular(ConfigYAML configYAML, String s) {
		if (s.endsWith("ases")) {

			// bases to base

			s = s.substring(0, s.length() - 1);
		}
		else if (s.endsWith("auses")) {

			// clauses to clause

			s = s.substring(0, s.length() - 1);
		}
		else if ((s.endsWith("ches") || s.endsWith("shes")) &&
				 ConfigUtil.isVersionCompatible(configYAML, 17)) {

			// launches to launch

			s = s.substring(0, s.length() - 2);
		}
		else if (s.endsWith("ouses") &&
				 ConfigUtil.isVersionCompatible(configYAML, 16)) {

			// warehouses to warehouse

			s = s.substring(0, s.length() - 1);
		}
		else if (s.endsWith("ses") || s.endsWith("xes")) {
			s = s.substring(0, s.length() - 2);
		}
		else if (s.endsWith("ies")) {
			s = s.substring(0, s.length() - 3) + "y";
		}
		else if (s.endsWith("s") &&
				 (!s.endsWith("ss") ||
				  !ConfigUtil.isVersionCompatible(configYAML, 6)) &&
				 (!s.endsWith("tus") ||
				  !ConfigUtil.isVersionCompatible(configYAML, 11))) {

			s = s.substring(0, s.length() - 1);
		}

		return s;
	}

	private static boolean _isAnyAllOfSchemasMissing(
		Schema schema, Map<String, Schema> schemas) {

		if (schema.getAllOfSchemas() != null) {
			for (Schema allOfSchema : schema.getAllOfSchemas()) {
				if (allOfSchema.getReference() == null) {
					continue;
				}

				if (!schemas.containsKey(
						OpenAPIParserUtil.getReferenceName(
							allOfSchema.getReference()))) {

					return true;
				}
			}
		}

		if (schema.getPropertySchemas() != null) {
			Map<String, Schema> propertySchemas = schema.getPropertySchemas();

			for (Schema propertySchema : propertySchemas.values()) {
				if (_isAnyAllOfSchemasMissing(propertySchema, schemas)) {
					return true;
				}
			}
		}

		return false;
	}

	private static void _putSchema(
		Map<String, Schema> allExternalSchemas, String documentPath,
		Map<String, String> externalSchemaDocumentPaths, Schema schema,
		String schemaName) {

		String existingDocumentPath = externalSchemaDocumentPaths.get(
			schemaName);

		if ((existingDocumentPath != null) &&
			!existingDocumentPath.equals(documentPath)) {

			throw new IllegalStateException(
				StringBundler.concat(
					"External schema ", schemaName, " is declared in both ",
					existingDocumentPath, " and ", documentPath));
		}

		externalSchemaDocumentPaths.put(schemaName, documentPath);

		allExternalSchemas.put(schemaName, schema);
	}

	private static String _resolveDocumentPath(
			ConfigYAML configYAML, String reference,
			String referencingDocumentPath)
		throws Exception {

		String baseDir = configYAML.getBaseDir();

		if (referencingDocumentPath != null) {
			if (reference.startsWith("#")) {
				return referencingDocumentPath;
			}

			File referencingDocument = new File(referencingDocumentPath);

			baseDir = referencingDocument.getParent();
		}

		File externalFile = OpenAPIParserUtil.resolveExternalFile(
			baseDir, reference);

		return externalFile.getCanonicalPath();
	}

	private static final Pattern _leadingUnderscorePattern = Pattern.compile(
		"^_+");
	private static final Pattern _nondigitPattern = Pattern.compile("\\D");

	private static final class DocumentSchemasHolder {

		private DocumentSchemasHolder(
			String path, Map<String, Schema> schemas) {

			_path = path;
			_schemas = schemas;
		}

		private final String _path;
		private final Map<String, Schema> _schemas;

	}

}