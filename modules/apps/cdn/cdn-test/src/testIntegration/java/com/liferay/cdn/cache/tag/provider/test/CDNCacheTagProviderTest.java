/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.cache.tag.provider.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.cdn.cache.tag.provider.CDNCacheTagProvider;
import com.liferay.cdn.configuration.CDNConfiguration;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.journal.model.JournalArticle;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lourdes Fernández Besada
 */
@RunWith(Arquillian.class)
public class CDNCacheTagProviderTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_cacheTagNamespace = RandomTestUtil.randomString();
		_companyId = TestPropsValues.getCompanyId();

		_configurationTemporarySwapper = new ConfigurationTemporarySwapper(
			CDNConfiguration.class.getName(),
			HashMapDictionaryBuilder.<String, Object>put(
				"cacheTagNamespace", _cacheTagNamespace
			).build());
	}

	@After
	public void tearDown() throws Exception {
		_configurationTemporarySwapper.close();
	}

	@Test
	@TestInfo("LPD-118828")
	public void testGetCacheTag() throws Exception {
		_testGetCacheTag(BlogsEntry.class.getName(), "blogs-entry");
		_testGetCacheTag(Company.class.getName(), "company");
		_testGetCacheTag(DLFileEntry.class.getName(), "file-entry");
		_testGetCacheTag(FileEntry.class.getName(), "file-entry");
		_testGetCacheTag(Group.class.getName(), "group");
		_testGetCacheTag(JournalArticle.class.getName(), "journal-article");
		_testGetCacheTag(Layout.class.getName(), "layout");

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		_testGetCacheTag(objectDefinition.getClassName(), "object-entry");

		Assert.assertNull(
			_cdnCacheTagProvider.getCacheTag(
				User.class.getName(), RandomTestUtil.randomLong(), _companyId));
	}

	private void _testGetCacheTag(String className, String expectedPrefix) {
		long classPK = RandomTestUtil.randomLong();

		Assert.assertEquals(
			_cacheTagNamespace + expectedPrefix + classPK,
			_cdnCacheTagProvider.getCacheTag(className, classPK, _companyId));
	}

	private String _cacheTagNamespace;

	@Inject
	private CDNCacheTagProvider _cdnCacheTagProvider;

	private long _companyId;
	private ConfigurationTemporarySwapper _configurationTemporarySwapper;

}