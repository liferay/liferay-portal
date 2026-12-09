/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.hits;

import co.elastic.clients.elasticsearch.core.explain.Explanation;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.core.search.HitsMetadata;
import co.elastic.clients.elasticsearch.core.search.InnerHitsResult;
import co.elastic.clients.elasticsearch.core.search.TotalHits;
import co.elastic.clients.json.JsonData;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.search.document.Document;
import com.liferay.portal.search.document.DocumentBuilder;
import com.liferay.portal.search.document.DocumentBuilderFactory;
import com.liferay.portal.search.elasticsearch9.internal.document.FieldsTranslatorUtil;
import com.liferay.portal.search.elasticsearch9.internal.util.ConversionUtil;
import com.liferay.portal.search.elasticsearch9.internal.util.JsonpUtil;
import com.liferay.portal.search.highlight.HighlightField;
import com.liferay.portal.search.highlight.HighlightFieldBuilder;
import com.liferay.portal.search.hits.SearchHit;
import com.liferay.portal.search.hits.SearchHitBuilder;
import com.liferay.portal.search.hits.SearchHits;
import com.liferay.portal.search.hits.SearchHitsBuilder;
import com.liferay.portal.search.hits.TotalHitsRelation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Michael C. Han
 * @author Petteri Karttunen
 */
public class HitsMetadataTranslatorUtil {

	public static SearchHits translate(HitsMetadata<JsonData> hitsMetadata) {
		return translate(null, hitsMetadata);
	}

	public static SearchHits translate(
		String alternateUidFieldName, HitsMetadata<JsonData> hitsMetadata) {

		SearchHitsBuilder searchHitsBuilder = new SearchHitsBuilder();

		List<Hit<JsonData>> hits = hitsMetadata.hits();

		List<SearchHit> searchHits = new ArrayList<>(hits.size());

		for (Hit<JsonData> hit : hits) {
			searchHits.add(_translate(alternateUidFieldName, hit));
		}

		TotalHits totalHits = hitsMetadata.total();

		return searchHitsBuilder.addSearchHits(
			searchHits
		).maxScore(
			ConversionUtil.toFloat(hitsMetadata.maxScore(), 0.0F)
		).totalHits(
			totalHits.value()
		).totalHitsRelation(
			_translate(totalHits.relation())
		).build();
	}

	private static String _getExplanationString(Hit<JsonData> hit) {
		Explanation explanation = hit.explanation();

		if (explanation != null) {
			return JsonpUtil.toString(explanation);
		}

		return StringPool.BLANK;
	}

	private static void _populateHighlightFields(
		List<HighlightField> highlightFields, Hit<JsonData> hit) {

		Map<String, List<String>> highlight = hit.highlight();

		if (MapUtil.isNotEmpty(highlight)) {
			for (Map.Entry<String, List<String>> entry : highlight.entrySet()) {
				highlightFields.add(
					new HighlightFieldBuilder(
					).fragments(
						entry.getValue()
					).name(
						entry.getKey()
					).build());
			}
		}

		Map<String, InnerHitsResult> innerHitsResults = hit.innerHits();

		if (MapUtil.isEmpty(innerHitsResults)) {
			return;
		}

		for (InnerHitsResult innerHitsResult : innerHitsResults.values()) {
			HitsMetadata<JsonData> hitsMetadata = innerHitsResult.hits();

			if ((hitsMetadata == null) ||
				ListUtil.isEmpty(hitsMetadata.hits())) {

				continue;
			}

			for (Hit<JsonData> innerHit : hitsMetadata.hits()) {
				_populateHighlightFields(highlightFields, innerHit);
			}
		}
	}

	private static SearchHit _translate(
		String alternateUidFieldName, Hit<JsonData> hit) {

		Map<String, Double> matchedQueries = hit.matchedQueries();

		SearchHitBuilder searchHitBuilder = new SearchHitBuilder();

		return searchHitBuilder.addHighlightFields(
			_translateHighlightFields(hit)
		).addSources(
			_translateSource(hit.source())
		).document(
			_translateDocument(alternateUidFieldName, hit)
		).explanation(
			_getExplanationString(hit)
		).id(
			hit.id()
		).matchedQueries(
			ArrayUtil.toStringArray(matchedQueries.keySet())
		).score(
			ConversionUtil.toFloat(hit.score(), 0.0F)
		).sortValues(
			TransformUtil.transformToArray(
				hit.sort(), fieldValue -> fieldValue._get(), Object.class)
		).version(
			GetterUtil.getLong(hit.version())
		).build();
	}

	private static TotalHitsRelation _translate(
		co.elastic.clients.elasticsearch.core.search.TotalHitsRelation
			totalHitsRelation) {

		if (totalHitsRelation ==
				co.elastic.clients.elasticsearch.core.search.TotalHitsRelation.
					Gte) {

			return TotalHitsRelation.GTE;
		}

		return TotalHitsRelation.EQ;
	}

	private static Document _translateDocument(
		String alternateUidFieldName, Hit<JsonData> hit) {

		DocumentBuilder documentBuilder = DocumentBuilderFactory.builder();

		FieldsTranslatorUtil.translateSource(documentBuilder, hit.source());

		Map<String, JsonData> jsonDatas = hit.fields();

		FieldsTranslatorUtil.translateFields(documentBuilder, jsonDatas);

		FieldsTranslatorUtil.populateAlternateUID(
			alternateUidFieldName, documentBuilder, jsonDatas);

		return documentBuilder.build();
	}

	private static List<HighlightField> _translateHighlightFields(
		Hit<JsonData> hit) {

		List<HighlightField> highlightFields = new ArrayList<>();

		_populateHighlightFields(highlightFields, hit);

		return highlightFields;
	}

	private static Map<String, Object> _translateSource(JsonData jsonData) {
		if (jsonData == null) {
			return Collections.emptyMap();
		}

		try {
			ObjectMapper objectMapper = new ObjectMapper();

			TypeReference<HashMap<String, Object>> typeReference =
				new TypeReference<HashMap<String, Object>>() {
				};

			return objectMapper.readValue(jsonData.toString(), typeReference);
		}
		catch (JsonProcessingException jsonProcessingException) {
			throw new RuntimeException(jsonProcessingException);
		}
	}

}