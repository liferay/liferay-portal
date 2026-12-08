/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.filter;

import co.elastic.clients.elasticsearch._types.ElasticsearchException;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.search.elasticsearch9.internal.indexing.LiferayElasticsearchIndexingFixtureFactory;
import com.liferay.portal.search.test.util.filter.BaseDateRangeFilterTestCase;
import com.liferay.portal.search.test.util.indexing.IndexingFixture;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Eric Yan
 */
public class ElasticsearchDateRangeFilterTest
	extends BaseDateRangeFilterTestCase {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testDateFormat() throws Exception {
		addDocument(getDate(2000, 11, 22));

		builder.format("MMddyyyyHHmmss");
		builder.from("11212000000000");
		builder.to("11232000000000");

		assertHits("20001122000000");
	}

	@Test
	public void testDateFormatWithMultiplePatterns() throws Exception {
		addDocument(getDate(2000, 11, 22));

		builder.format("MMddyyyyHHmmss || yyyy");
		builder.from("2000");
		builder.to("11232000000000");

		assertHits("20001122000000");
	}

	@Test
	public void testMalformed() throws Exception {
		addDocument(getDate(2000, 11, 22));

		builder.from("11212000000000");
		builder.to("11232000000000");

		assertElasticsearchException("11212000000000");
	}

	@Test
	public void testMalformedMultiple() throws Exception {
		addDocument(getDate(2000, 11, 22));

		builder.from("2000");
		builder.to("11232000000000");

		assertElasticsearchException("2000");
	}

	@Test
	public void testTimeZone() throws Exception {
		addDocument(getDate(2000, 11, 22));

		builder.from("20001122010000");
		builder.timeZoneId("Etc/GMT-2");
		builder.to("20001122030000");

		assertHits("20001122000000");
	}

	protected void assertElasticsearchException(String date) {
		assertSearch(
			indexingTestHelper -> {
				indexingTestHelper.setFilter(builder.build());

				try {
					indexingTestHelper.search();

					Assert.fail();
				}
				catch (ElasticsearchException elasticsearchException) {
					Assert.assertEquals(
						StringBundler.concat(
							"[es/search] failed: ",
							"[search_phase_execution_exception] all shards ",
							"failed; root cause: [parse_exception] failed to ",
							"parse date field [", date,
							"] with format [yyyyMMddHHmmss]: [failed to parse ",
							"date field [", date,
							"] with format [yyyyMMddHHmmss]]"),
						elasticsearchException.getMessage());
				}
			});
	}

	@Override
	protected IndexingFixture createIndexingFixture() throws Exception {
		return LiferayElasticsearchIndexingFixtureFactory.getInstance();
	}

}