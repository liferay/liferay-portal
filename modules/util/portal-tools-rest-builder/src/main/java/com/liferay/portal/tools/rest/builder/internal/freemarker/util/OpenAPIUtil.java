/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.rest.builder.internal.freemarker.util;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.util.ObjectValuePair;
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

		ExternalSchemaResolutionState externalSchemaResolutionState =
			new ExternalSchemaResolutionState();

		for (String externalReference :
				OpenAPIParserUtil.getExternalReferences(openAPIYAML)) {

			_addReferencedSchema(
				configYAML, externalSchemaResolutionState, externalReference,
				null);
		}

		ObjectValuePair<String, Map<String, Schema>> objectValuePair = null;

		while ((objectValuePair = externalSchemaResolutionState.poll()) !=
					null) {

			String documentPath = objectValuePair.getKey();

			Map<String, Schema> schemas = objectValuePair.getValue();

			for (Map.Entry<String, Schema> entry : schemas.entrySet()) {
				Schema schema = entry.getValue();

				Discriminator discriminator = schema.getDiscriminator();

				if ((discriminator != null) &&
					(discriminator.getMapping() != null)) {

					Map<String, String> mapping = discriminator.getMapping();

					for (String mappingReference : mapping.values()) {
						_addReferencedSchema(
							configYAML, externalSchemaResolutionState,
							mappingReference, documentPath);
					}
				}

				Map<String, Schema> propertySchemas = null;

				Items items = schema.getItems();

				if (items != null) {
					if (items.getReference() != null) {
						_addReferencedSchema(
							configYAML, externalSchemaResolutionState,
							items.getReference(), documentPath);
					}
					else {
						propertySchemas = items.getPropertySchemas();
					}
				}
				else if (schema.getAllOfSchemas() != null) {
					for (Schema allOfSchema : schema.getAllOfSchemas()) {
						if (allOfSchema.getReference() != null) {
							_addReferencedSchema(
								configYAML, externalSchemaResolutionState,
								allOfSchema.getReference(), documentPath);
						}
						else if (allOfSchema.getPropertySchemas() != null) {
							externalSchemaResolutionState.enqueue(
								documentPath, allOfSchema.getPropertySchemas());
						}
					}
				}
				else if (schema.getReference() != null) {
					_addReferencedSchema(
						configYAML, externalSchemaResolutionState,
						schema.getReference(), documentPath);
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
					documentPath, externalSchemaResolutionState, schema,
					schemaName);

				externalSchemaResolutionState.enqueue(
					documentPath, propertySchemas);
			}
		}

		return externalSchemaResolutionState.getSchemas();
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
			ConfigYAML configYAML,
			ExternalSchemaResolutionState externalSchemaResolutionState,
			String reference, String referencingDocumentPath)
		throws Exception {

		String documentPath = _getDocumentPath(
			configYAML, reference, referencingDocumentPath);

		Map<String, Schema> documentSchemas =
			externalSchemaResolutionState.getDocumentSchemas(
				documentPath,
				path -> getAllSchemas(
					configYAML, YAMLUtil.loadOpenAPIYAML(new File(path))));

		String referenceName = OpenAPIParserUtil.getReferenceName(reference);

		Schema schema = documentSchemas.get(referenceName);

		if (schema == null) {
			throw new IllegalStateException(
				StringBundler.concat(
					"Schema ", referenceName, " is not declared in ",
					documentPath));
		}

		if (documentPath.equals(
				externalSchemaResolutionState.getDeclaringDocumentPath(
					referenceName))) {

			return;
		}

		_putSchema(
			documentPath, externalSchemaResolutionState, schema, referenceName);

		externalSchemaResolutionState.enqueue(
			documentPath, Collections.singletonMap(referenceName, schema));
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

	private static String _getDocumentPath(
			ConfigYAML configYAML, String reference,
			String referencingDocumentPath)
		throws Exception {

		String baseDir = configYAML.getBaseDir();

		if (referencingDocumentPath != null) {
			if (reference.startsWith("#")) {
				return referencingDocumentPath;
			}

			File referencingFile = new File(referencingDocumentPath);

			baseDir = referencingFile.getParent();
		}

		File file = OpenAPIParserUtil.resolveExternalFile(baseDir, reference);

		return file.getCanonicalPath();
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
		String documentPath,
		ExternalSchemaResolutionState externalSchemaResolutionState,
		Schema schema, String schemaName) {

		String declaringDocumentPath =
			externalSchemaResolutionState.getDeclaringDocumentPath(schemaName);

		if ((declaringDocumentPath != null) &&
			!declaringDocumentPath.equals(documentPath)) {

			throw new IllegalStateException(
				StringBundler.concat(
					"External schema ", schemaName, " is declared in both ",
					declaringDocumentPath, " and ", documentPath));
		}

		externalSchemaResolutionState.put(documentPath, schema, schemaName);
	}

	private static final Pattern _leadingUnderscorePattern = Pattern.compile(
		"^_+");
	private static final Pattern _nondigitPattern = Pattern.compile("\\D");

	private static class ExternalSchemaResolutionState {

		public void enqueue(String documentPath, Map<String, Schema> schemas) {
			_queue.add(new ObjectValuePair<>(documentPath, schemas));
		}

		public String getDeclaringDocumentPath(String schemaName) {
			return _documentPathsBySchemaName.get(schemaName);
		}

		public Map<String, Schema> getDocumentSchemas(
			String documentPath,
			Function<String, Map<String, Schema>> function) {

			return _schemasByDocumentPath.computeIfAbsent(
				documentPath, function);
		}

		public Map<String, Schema> getSchemas() {
			return _schemas;
		}

		public ObjectValuePair<String, Map<String, Schema>> poll() {
			return _queue.poll();
		}

		public void put(String documentPath, Schema schema, String schemaName) {
			_documentPathsBySchemaName.put(schemaName, documentPath);
			_schemas.put(schemaName, schema);
		}

		private final Map<String, String> _documentPathsBySchemaName =
			new HashMap<>();
		private final Queue<ObjectValuePair<String, Map<String, Schema>>>
			_queue = new LinkedList<>();
		private final Map<String, Schema> _schemas = new TreeMap<>();
		private final Map<String, Map<String, Schema>> _schemasByDocumentPath =
			new HashMap<>();

	}

}