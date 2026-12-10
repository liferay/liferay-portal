/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.facet;

import co.elastic.clients.elasticsearch._types.aggregations.Aggregation;
import co.elastic.clients.elasticsearch._types.aggregations.SamplerAggregation;
import co.elastic.clients.elasticsearch._types.aggregations.TermsAggregation;
import co.elastic.clients.elasticsearch.core.SearchRequest;

import com.liferay.portal.json.JSONObjectImpl;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.search.facet.config.FacetConfiguration;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.search.facet.Facet;
import com.liferay.portal.search.internal.facet.FacetImpl;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Joshua Cords
 */
public class FacetTranslatorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testTranslateWithFacetSampleSize() {
		int facetSampleSize = RandomTestUtil.randomInt(1, 10000);

		Map<String, Aggregation> aggregations = _translate(
			true, facetSampleSize);

		Assert.assertEquals(aggregations.toString(), 1, aggregations.size());

		Aggregation aggregation = aggregations.get(
			FacetUtil.SAMPLER_AGGREGATION_NAME);

		Assert.assertTrue(aggregation.isSampler());

		SamplerAggregation samplerAggregation = aggregation.sampler();

		Assert.assertEquals(
			Integer.valueOf(facetSampleSize), samplerAggregation.shardSize());

		Map<String, Aggregation> facetAggregations = aggregation.aggregations();

		Aggregation facetAggregation = facetAggregations.get(_FIELD_NAME_TAG);

		Assert.assertTrue(facetAggregation.isTerms());

		TermsAggregation termsAggregation = facetAggregation.terms();

		Assert.assertEquals(_FIELD_NAME_TAG, termsAggregation.field());

		Assert.assertEquals(
			facetAggregations.toString(), 2, facetAggregations.size());
	}

	@Test
	public void testTranslateWithFacetSampleSizeAndAggregationFiltering() {
		int facetSampleSize = RandomTestUtil.randomInt(1, 10000);

		Map<String, Aggregation> aggregations = _translate(
			false, facetSampleSize);

		Assert.assertEquals(aggregations.toString(), 2, aggregations.size());

		Aggregation aggregation = aggregations.get(_FIELD_NAME_CATEGORY);

		Assert.assertTrue(aggregation.isSampler());

		SamplerAggregation samplerAggregation = aggregation.sampler();

		Assert.assertEquals(
			Integer.valueOf(facetSampleSize), samplerAggregation.shardSize());

		Map<String, Aggregation> samplerAggregations =
			aggregation.aggregations();

		Aggregation facetAggregation = samplerAggregations.get(
			_FIELD_NAME_CATEGORY);

		Assert.assertTrue(facetAggregation.isTerms());

		aggregation = aggregations.get(FacetUtil.SAMPLER_AGGREGATION_NAME);

		Assert.assertTrue(aggregation.isFilter());

		Map<String, Aggregation> filterAggregations =
			aggregation.aggregations();

		aggregation = filterAggregations.get(
			FacetUtil.SAMPLER_AGGREGATION_NAME);

		Assert.assertTrue(aggregation.isSampler());

		samplerAggregation = aggregation.sampler();

		Assert.assertEquals(
			Integer.valueOf(facetSampleSize), samplerAggregation.shardSize());

		samplerAggregations = aggregation.aggregations();

		facetAggregation = samplerAggregations.get(_FIELD_NAME_TAG);

		Assert.assertTrue(facetAggregation.isTerms());
	}

	@Test
	public void testTranslateWithFacetSampleSizeAndMultipleFacetSelections() {
		int facetSampleSize = RandomTestUtil.randomInt(1, 10000);

		Map<String, Aggregation> aggregations = _translate(
			false, facetSampleSize, RandomTestUtil.randomString());

		Aggregation aggregation = aggregations.get(_FIELD_NAME_CATEGORY);

		Assert.assertTrue(aggregation.isFilter());

		Map<String, Aggregation> filterAggregations =
			aggregation.aggregations();

		aggregation = filterAggregations.get(_FIELD_NAME_CATEGORY);

		Assert.assertTrue(aggregation.isSampler());

		SamplerAggregation samplerAggregation = aggregation.sampler();

		Assert.assertEquals(
			Integer.valueOf(facetSampleSize), samplerAggregation.shardSize());

		Map<String, Aggregation> samplerAggregations =
			aggregation.aggregations();

		Aggregation facetAggregation = samplerAggregations.get(
			_FIELD_NAME_CATEGORY);

		Assert.assertTrue(facetAggregation.isTerms());

		aggregation = aggregations.get(_FIELD_NAME_TAG);

		Assert.assertTrue(aggregation.isFilter());

		filterAggregations = aggregation.aggregations();

		aggregation = filterAggregations.get(_FIELD_NAME_TAG);

		Assert.assertTrue(aggregation.isSampler());

		samplerAggregation = aggregation.sampler();

		Assert.assertEquals(
			Integer.valueOf(facetSampleSize), samplerAggregation.shardSize());

		samplerAggregations = aggregation.aggregations();

		facetAggregation = samplerAggregations.get(_FIELD_NAME_TAG);

		Assert.assertTrue(facetAggregation.isTerms());

		Assert.assertEquals(aggregations.toString(), 2, aggregations.size());
	}

	@Test
	public void testTranslateWithoutFacetSampleSize() {
		Map<String, Aggregation> aggregations = _translate(true, null);

		Assert.assertNull(aggregations.get(FacetUtil.SAMPLER_AGGREGATION_NAME));

		Aggregation aggregation = aggregations.get(_FIELD_NAME_TAG);

		Assert.assertTrue(aggregation.isTerms());

		Assert.assertEquals(aggregations.toString(), 2, aggregations.size());
	}

	private Facet _createFacet(String fieldName, String... selections) {
		Facet facet = new FacetImpl(fieldName, new SearchContext());

		FacetConfiguration facetConfiguration = facet.getFacetConfiguration();

		facetConfiguration.setDataJSONObject(new JSONObjectImpl());

		facet.select(selections);

		return facet;
	}

	private Map<String, Aggregation> _translate(
		boolean basicFacetSelection, Integer facetSampleSize,
		String... tagSelections) {

		SearchRequest.Builder searchRequestBuilder =
			new SearchRequest.Builder();

		new FacetTranslator(
		).translate(
			basicFacetSelection, facetSampleSize,
			HashMapBuilder.
				<String, com.liferay.portal.kernel.search.facet.Facet>put(
					_FIELD_NAME_CATEGORY,
					_createFacet(
						_FIELD_NAME_CATEGORY, RandomTestUtil.randomString())
				).put(
					_FIELD_NAME_TAG,
					_createFacet(_FIELD_NAME_TAG, tagSelections)
				).build(),
			null, searchRequestBuilder
		);

		SearchRequest searchRequest = searchRequestBuilder.build();

		return searchRequest.aggregations();
	}

	private static final String _FIELD_NAME_CATEGORY = "assetCategoryIds";

	private static final String _FIELD_NAME_TAG = "assetTagNames";

}