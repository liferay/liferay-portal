/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.search.experiences.internal.blueprint.search.request.enhancer;

import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.search.aggregation.Aggregations;
import com.liferay.portal.search.collapse.CollapseBuilderFactory;
import com.liferay.portal.search.collapse.InnerHitBuilderFactory;
import com.liferay.portal.search.filter.ComplexQueryPartBuilderFactory;
import com.liferay.portal.search.highlight.FieldConfigBuilderFactory;
import com.liferay.portal.search.highlight.HighlightBuilderFactory;
import com.liferay.portal.search.rescore.RescoreBuilderFactory;
import com.liferay.portal.search.searcher.SearchRequestBuilder;
import com.liferay.portal.search.significance.SignificanceHeuristics;
import com.liferay.portal.search.sort.Sorts;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DTOConverterRegistry;
import com.liferay.search.experiences.blueprint.exception.InvalidElementInstanceException;
import com.liferay.search.experiences.blueprint.parameter.SXPParameter;
import com.liferay.search.experiences.blueprint.parameter.contributor.SXPParameterContributorProvider;
import com.liferay.search.experiences.blueprint.search.request.enhancer.SXPBlueprintSearchRequestEnhancer;
import com.liferay.search.experiences.internal.blueprint.highlight.HighlightConverter;
import com.liferay.search.experiences.internal.blueprint.parameter.SXPParameterData;
import com.liferay.search.experiences.internal.blueprint.parameter.util.SXPParameterDataCreatorUtil;
import com.liferay.search.experiences.internal.blueprint.property.PropertyExpander;
import com.liferay.search.experiences.internal.blueprint.property.PropertyResolver;
import com.liferay.search.experiences.internal.blueprint.query.QueryConverter;
import com.liferay.search.experiences.internal.blueprint.script.ScriptConverter;
import com.liferay.search.experiences.internal.blueprint.search.request.body.contributor.AdvancedSXPSearchRequestBodyContributor;
import com.liferay.search.experiences.internal.blueprint.search.request.body.contributor.AggsSXPSearchRequestBodyContributor;
import com.liferay.search.experiences.internal.blueprint.search.request.body.contributor.GeneralSXPSearchRequestBodyContributor;
import com.liferay.search.experiences.internal.blueprint.search.request.body.contributor.HighlightSXPSearchRequestBodyContributor;
import com.liferay.search.experiences.internal.blueprint.search.request.body.contributor.QuerySXPSearchRequestBodyContributor;
import com.liferay.search.experiences.internal.blueprint.search.request.body.contributor.SXPSearchRequestBodyContributor;
import com.liferay.search.experiences.internal.blueprint.search.request.body.contributor.SortSXPSearchRequestBodyContributor;
import com.liferay.search.experiences.internal.blueprint.search.request.body.contributor.SuggestSXPSearchRequestBodyContributor;
import com.liferay.search.experiences.internal.blueprint.sort.SortConverter;
import com.liferay.search.experiences.rest.dto.v1_0.Clause;
import com.liferay.search.experiences.rest.dto.v1_0.Configuration;
import com.liferay.search.experiences.rest.dto.v1_0.ElementDefinition;
import com.liferay.search.experiences.rest.dto.v1_0.ElementInstance;
import com.liferay.search.experiences.rest.dto.v1_0.Field;
import com.liferay.search.experiences.rest.dto.v1_0.FieldSet;
import com.liferay.search.experiences.rest.dto.v1_0.QueryConfiguration;
import com.liferay.search.experiences.rest.dto.v1_0.QueryEntry;
import com.liferay.search.experiences.rest.dto.v1_0.SXPBlueprint;
import com.liferay.search.experiences.rest.dto.v1_0.SXPElement;
import com.liferay.search.experiences.rest.dto.v1_0.TypeOptions;
import com.liferay.search.experiences.rest.dto.v1_0.UiConfiguration;
import com.liferay.search.experiences.rest.dto.v1_0.util.ConfigurationUtil;
import com.liferay.search.experiences.rest.dto.v1_0.util.SXPBlueprintUtil;

import java.beans.ExceptionListener;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.apache.commons.lang.StringUtils;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Petteri Karttunen
 */
@Component(enabled = false, service = SXPBlueprintSearchRequestEnhancer.class)
public class SXPBlueprintSearchRequestEnhancerImpl
	implements SXPBlueprintSearchRequestEnhancer {

	@Override
	public void enhance(
		SearchRequestBuilder searchRequestBuilder, String sxpBlueprintJSON) {

		_enhance(
			searchRequestBuilder,
			SXPBlueprintUtil.toSXPBlueprint(sxpBlueprintJSON));
	}

	@Override
	public void enhance(
		SearchRequestBuilder searchRequestBuilder,
		com.liferay.search.experiences.model.SXPBlueprint sxpBlueprint) {

		_enhance(
			searchRequestBuilder, _toDTO(_getDTOConverter(), sxpBlueprint));
	}

	@Activate
	protected void activate() {
		HighlightConverter highlightConverter = new HighlightConverter(
			_fieldConfigBuilderFactory, _highlightBuilderFactory);

		QueryConverter queryConverter = new QueryConverter();
		ScriptConverter scriptConverter = new ScriptConverter();

		SortConverter sortConverter = new SortConverter(
			queryConverter, scriptConverter, _sorts);

		_sxpSearchRequestBodyContributors = Arrays.asList(
			new AdvancedSXPSearchRequestBodyContributor(
				_collapseBuilderFactory, _innerHitBuilderFactory,
				sortConverter),
			new AggsSXPSearchRequestBodyContributor(
				_aggregations, highlightConverter, queryConverter,
				scriptConverter, _significanceHeuristics, _sorts),
			new GeneralSXPSearchRequestBodyContributor(
				_complexQueryPartBuilderFactory),
			new HighlightSXPSearchRequestBodyContributor(highlightConverter),
			new QuerySXPSearchRequestBodyContributor(
				_complexQueryPartBuilderFactory, queryConverter,
				_rescoreBuilderFactory),
			new SuggestSXPSearchRequestBodyContributor(),
			new SortSXPSearchRequestBodyContributor(sortConverter));
	}

	private void _contributeSXPSearchRequestBodyContributors(
		Configuration configuration, ExceptionListener exceptionListener,
		SearchRequestBuilder searchRequestBuilder,
		SXPParameterData sxpParameterData) {

		if (ListUtil.isEmpty(_sxpSearchRequestBodyContributors)) {
			return;
		}

		_decodeQueries(configuration);

		for (SXPSearchRequestBodyContributor sxpSearchRequestBodyContributor :
				_sxpSearchRequestBodyContributors) {

			try {
				sxpSearchRequestBodyContributor.contribute(
					configuration, searchRequestBuilder, sxpParameterData);
			}
			catch (Exception exception) {
				exceptionListener.exceptionThrown(exception);
			}
		}
	}

	private void _decodeQueries(Configuration configuration) {
		QueryConfiguration queryConfiguration =
			configuration.getQueryConfiguration();

		if ((queryConfiguration == null) ||
			(queryConfiguration.getQueryEntries() == null)) {

			return;
		}

		for (QueryEntry queryEntry : queryConfiguration.getQueryEntries()) {
			Clause[] clauses = queryEntry.getClauses();

			if (clauses == null) {
				continue;
			}

			for (Clause clause : clauses) {
				String query = StringUtil.replace(
					String.valueOf(clause.getQuery()),
					new String[] {
						"&#34;", "&#36;", "&#91;", "&#92;", "&#93;", "&#8725;"
					},
					new String[] {"\\\"", "$", "[", "\\\\", "]", "/"});

				clause.setQuery(() -> _jsonFactory.createJSONObject(query));
			}

			queryEntry.setClauses(() -> clauses);
		}
	}

	private void _enhance(
		ElementInstance elementInstance, int index,
		SearchRequestBuilder searchRequestBuilder,
		SXPParameterData sxpParameterData) {

		Configuration configuration = _getConfiguration(
			elementInstance, sxpParameterData);

		if (configuration == null) {
			return;
		}

		InvalidElementInstanceException invalidElementInstanceException =
			InvalidElementInstanceException.at(index);

		_contributeSXPSearchRequestBodyContributors(
			configuration, invalidElementInstanceException::addSuppressed,
			searchRequestBuilder, sxpParameterData);

		if (ArrayUtil.isNotEmpty(
				invalidElementInstanceException.getSuppressed())) {

			throw invalidElementInstanceException;
		}
	}

	private void _enhance(
		SearchRequestBuilder searchRequestBuilder, SXPBlueprint sxpBlueprint) {

		if ((sxpBlueprint.getConfiguration() == null) &&
			ArrayUtil.isEmpty(sxpBlueprint.getElementInstances())) {

			return;
		}

		Configuration configuration = sxpBlueprint.getConfiguration();

		if (configuration != null) {
			MapUtil.isNotEmptyForEach(
				configuration.getSearchContextAttributes(),
				(key, value) -> searchRequestBuilder.withSearchContext(
					searchContext -> searchContext.setAttribute(
						key, (Serializable)value)));
		}

		RuntimeException runtimeException = new RuntimeException();

		SXPParameterData sxpParameterData = SXPParameterDataCreatorUtil.create(
			runtimeException::addSuppressed,
			searchRequestBuilder.withSearchContextGet(
				searchContext -> searchContext),
			sxpBlueprint,
			_sxpParameterContributorProvider.getSxpParameterContributors());

		if (configuration != null) {
			_contributeSXPSearchRequestBodyContributors(
				_expand(
					configuration,
					(name, options) -> _resolveProperty(
						name, options, sxpParameterData)),
				runtimeException::addSuppressed, searchRequestBuilder,
				sxpParameterData);
		}

		_processElementInstances(
			sxpBlueprint.getElementInstances(), runtimeException::addSuppressed,
			searchRequestBuilder, sxpParameterData);

		if (ArrayUtil.isNotEmpty(runtimeException.getSuppressed())) {
			throw runtimeException;
		}
	}

	private Configuration _expand(
		Configuration configuration, PropertyResolver... propertyResolvers) {

		PropertyExpander propertyExpander = new PropertyExpander(
			propertyResolvers);

		return ConfigurationUtil.toConfiguration(
			propertyExpander.expand(String.valueOf(configuration)));
	}

	private Configuration _getConfiguration(
		ElementInstance elementInstance, SXPParameterData sxpParameterData) {

		if (elementInstance.getConfigurationEntry() != null) {
			return _expand(
				elementInstance.getConfigurationEntry(),
				(name, options) -> _resolveProperty(
					name, options, sxpParameterData));
		}

		SXPElement sxpElement = elementInstance.getSxpElement();

		if (sxpElement == null) {
			return null;
		}

		ElementDefinition elementDefinition = sxpElement.getElementDefinition();

		if (elementDefinition == null) {
			return null;
		}

		Configuration configuration = elementDefinition.getConfiguration();

		if (configuration == null) {
			return null;
		}

		return _expand(
			configuration,
			(name, options) -> _resolveProperty(
				name, options, sxpParameterData),
			(name, options) -> {
				String shortName = StringUtils.substringAfter(
					name, "configuration.");

				if (Validator.isNull(shortName)) {
					return null;
				}

				UiConfiguration uiConfiguration =
					elementDefinition.getUiConfiguration();

				Map<String, Object> values =
					elementInstance.getUiConfigurationValues();

				if ((uiConfiguration == null) ||
					(uiConfiguration.getFieldSets() == null) ||
					(values == null)) {

					return null;
				}

				return _unpack(
					_getField(uiConfiguration.getFieldSets(), shortName),
					values.get(shortName));
			});
	}

	private DTOConverter
		<com.liferay.search.experiences.model.SXPBlueprint, SXPBlueprint>
			_getDTOConverter() {

		String dtoClassName =
			com.liferay.search.experiences.model.SXPBlueprint.class.getName();

		return (DTOConverter
			<com.liferay.search.experiences.model.SXPBlueprint, SXPBlueprint>)
				_dtoConverterRegistry.getDTOConverter(dtoClassName);
	}

	private Field _getField(Field[] fields, String name) {
		if (ArrayUtil.isEmpty(fields)) {
			return null;
		}

		for (Field field : fields) {
			if (Objects.equals(field.getName(), name)) {
				return field;
			}
		}

		return null;
	}

	private Field _getField(FieldSet[] fieldSets, String name) {
		if (ArrayUtil.isEmpty(fieldSets)) {
			return null;
		}

		for (FieldSet fieldSet : fieldSets) {
			Field field = _getField(fieldSet.getFields(), name);

			if (field != null) {
				return field;
			}
		}

		return null;
	}

	private String _getType(Field field) {
		if (field != null) {
			return field.getType();
		}

		return null;
	}

	private String _getUnitSuffix(Field field) {
		if (field != null) {
			TypeOptions typeOptions = field.getTypeOptions();

			if (typeOptions != null) {
				return typeOptions.getUnitSuffix();
			}
		}

		return null;
	}

	private boolean _isNullable(Field field) {
		if (field == null) {
			return false;
		}

		TypeOptions typeOptions = field.getTypeOptions();

		if (typeOptions == null) {
			return false;
		}

		return GetterUtil.getBoolean(typeOptions.getNullable());
	}

	private void _processElementInstances(
		ElementInstance[] elementInstances, ExceptionListener exceptionListener,
		SearchRequestBuilder searchRequestBuilder,
		SXPParameterData sxpParameterData) {

		if (ArrayUtil.isEmpty(elementInstances)) {
			return;
		}

		for (int index = 0; index < elementInstances.length; index++) {
			try {
				_enhance(
					elementInstances[index], index, searchRequestBuilder,
					sxpParameterData);
			}
			catch (Exception exception) {
				exceptionListener.exceptionThrown(exception);
			}
		}
	}

	private Object _resolveProperty(
		String name, Map<String, String> options,
		SXPParameterData sxpParameterData) {

		SXPParameter sxpParameter = sxpParameterData.getSXPParameterByName(
			name);

		if ((sxpParameter == null) || !sxpParameter.isTemplateVariable()) {
			return null;
		}

		return sxpParameter.evaluateToString(options);
	}

	private SXPBlueprint _toDTO(
		DTOConverter
			<com.liferay.search.experiences.model.SXPBlueprint, SXPBlueprint>
				dtoConverter,
		com.liferay.search.experiences.model.SXPBlueprint sxpBlueprint) {

		try {
			return dtoConverter.toDTO(sxpBlueprint);
		}
		catch (Exception exception) {
			return ReflectionUtil.throwException(exception);
		}
	}

	private String _toFieldMappingString(JSONObject jsonObject) {
		StringBundler sb = new StringBundler(5);

		sb.append(jsonObject.get("field"));

		String locale = jsonObject.getString("locale");

		if (Validator.isNotNull(locale)) {
			sb.append(CharPool.UNDERLINE);
			sb.append(locale);
		}

		Object boost = jsonObject.get("boost");

		if (boost != null) {
			sb.append(CharPool.CARET);
			sb.append(boost);
		}

		return sb.toString();
	}

	private Object _unpack(Field field, Object value) {
		String type = _getType(field);

		if ((value instanceof JSONObject) &&
			Objects.equals(type, "fieldMapping")) {

			return _toFieldMappingString((JSONObject)value);
		}

		if ((value instanceof JSONArray) &&
			Objects.equals(type, "fieldMappingList")) {

			List<String> fields = new ArrayList<>();

			for (Object item : (JSONArray)value) {
				fields.add(_toFieldMappingString((JSONObject)item));
			}

			return _jsonFactory.createJSONArray(fields);
		}

		if ((value instanceof String) && Objects.equals(type, "json")) {
			try {
				return _jsonFactory.createJSONObject((String)value);
			}
			catch (JSONException jsonException) {
				return ReflectionUtil.throwException(jsonException);
			}
		}

		if (_isNullable(field) && Validator.isNull(value)) {
			return null;
		}

		String unitSuffix = _getUnitSuffix(field);

		if (unitSuffix != null) {
			return value + unitSuffix;
		}

		return value;
	}

	@Reference
	private Aggregations _aggregations;

	@Reference
	private CollapseBuilderFactory _collapseBuilderFactory;

	@Reference
	private ComplexQueryPartBuilderFactory _complexQueryPartBuilderFactory;

	@Reference
	private DTOConverterRegistry _dtoConverterRegistry;

	@Reference
	private FieldConfigBuilderFactory _fieldConfigBuilderFactory;

	@Reference
	private HighlightBuilderFactory _highlightBuilderFactory;

	@Reference
	private InnerHitBuilderFactory _innerHitBuilderFactory;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private RescoreBuilderFactory _rescoreBuilderFactory;

	@Reference
	private SignificanceHeuristics _significanceHeuristics;

	@Reference
	private Sorts _sorts;

	@Reference
	private SXPParameterContributorProvider _sxpParameterContributorProvider;

	private List<SXPSearchRequestBodyContributor>
		_sxpSearchRequestBodyContributors;

}