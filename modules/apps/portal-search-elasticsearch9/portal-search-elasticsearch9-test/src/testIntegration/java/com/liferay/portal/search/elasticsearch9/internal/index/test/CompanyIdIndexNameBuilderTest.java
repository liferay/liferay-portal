/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.index.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.search.elasticsearch9.configuration.ElasticsearchConfiguration;
import com.liferay.portal.search.engine.adapter.SearchEngineAdapter;
import com.liferay.portal.search.engine.adapter.index.DeleteIndexRequest;
import com.liferay.portal.search.engine.adapter.index.GetIndexIndexRequest;
import com.liferay.portal.search.engine.adapter.index.GetIndexIndexResponse;
import com.liferay.portal.search.engine.adapter.index.IndicesExistsIndexRequest;
import com.liferay.portal.search.engine.adapter.index.IndicesExistsIndexResponse;
import com.liferay.portal.search.index.IndexNameBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Dictionary;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Shuyang Zhou
 */
@Ignore
@RunWith(Arquillian.class)
public class CompanyIdIndexNameBuilderTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testGetIndexNamePrefix() throws Exception {
		Configuration configuration = _configurationAdmin.getConfiguration(
			ElasticsearchConfiguration.class.getName(), StringPool.QUESTION);

		Dictionary<String, Object> properties = configuration.getProperties();

		String indexNamePrefix1 = _indexNameBuilder.getIndexNamePrefix();

		String indexNamePrefix2 =
			StringUtil.toLowerCase(RandomTestUtil.randomString()) +
				StringPool.DASH;

		try {
			ConfigurationTestUtil.saveConfiguration(
				ElasticsearchConfiguration.class.getName(),
				HashMapDictionaryBuilder.<String, Object>putAll(
					properties
				).put(
					"indexNamePrefix", indexNamePrefix2
				).build());

			_assertCompanyIndexes(indexNamePrefix2);
		}
		finally {
			_deleteIndexes(indexNamePrefix2);

			if (properties == null) {
				ConfigurationTestUtil.deleteConfiguration(
					ElasticsearchConfiguration.class.getName());
			}
			else {
				ConfigurationTestUtil.saveConfiguration(
					ElasticsearchConfiguration.class.getName(), properties);
			}
		}

		_assertCompanyIndexes(indexNamePrefix1);
	}

	private void _assertCompanyIndexes(String indexNamePrefix)
		throws Exception {

		Assert.assertEquals(
			indexNamePrefix, _indexNameBuilder.getIndexNamePrefix());

		_assertIndexExists(indexNamePrefix + CompanyConstants.SYSTEM);
		_assertIndexExists(indexNamePrefix + TestPropsValues.getCompanyId());
	}

	private void _assertIndexExists(String indexName) {
		IndicesExistsIndexResponse indicesExistsIndexResponse =
			_searchEngineAdapter.execute(
				new IndicesExistsIndexRequest(indexName));

		Assert.assertTrue(indicesExistsIndexResponse.isExists());
	}

	private void _deleteIndexes(String indexNamePrefix) {
		GetIndexIndexResponse getIndexIndexResponse =
			_searchEngineAdapter.execute(
				new GetIndexIndexRequest(indexNamePrefix + StringPool.STAR));

		String[] indexNames = getIndexIndexResponse.getIndexNames();

		if (indexNames.length > 0) {
			_searchEngineAdapter.execute(new DeleteIndexRequest(indexNames));
		}
	}

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	@Inject(
		filter = "component.name=com.liferay.portal.search.elasticsearch9.internal.index.CompanyIdIndexNameBuilder"
	)
	private IndexNameBuilder _indexNameBuilder;

	@Inject(
		filter = "component.name=com.liferay.portal.search.elasticsearch9.internal.search.engine.adapter.ElasticsearchSearchEngineAdapterImpl"
	)
	private SearchEngineAdapter _searchEngineAdapter;

}