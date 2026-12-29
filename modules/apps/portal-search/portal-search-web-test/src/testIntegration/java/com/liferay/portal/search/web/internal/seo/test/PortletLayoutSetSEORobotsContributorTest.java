/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.seo.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.seo.provider.LayoutSetSEORobotsProvider;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Map;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Joshua Cords
 */
@FeatureFlag("LPD-71164")
@RunWith(Arquillian.class)
public class PortletLayoutSetSEORobotsContributorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_group = GroupTestUtil.updateDisplaySettings(
			_group.getGroupId(),
			SetUtil.fromArray(LocaleUtil.SPAIN, LocaleUtil.US), LocaleUtil.US);

		_layout = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), false,
			HashMapBuilder.put(
				LocaleUtil.SPAIN, "Buscar"
			).put(
				LocaleUtil.US, "Search"
			).build(),
			HashMapBuilder.put(
				LocaleUtil.SPAIN, "/buscar"
			).put(
				LocaleUtil.US, "/search"
			).build());
	}

	@Test
	public void testContributeDisallowURLEntries() throws Exception {
		_testContributeDisallowURLEntries(
			"category",
			"com_liferay_portal_search_web_category_facet_portlet_" +
				"CategoryFacetPortlet");
		_testContributeDisallowURLEntries(
			"customFacet",
			"com_liferay_portal_search_web_custom_facet_portlet_" +
				"CustomFacetPortlet",
			"aggregationField", "customFacet");
		_testContributeDisallowURLEntries(
			"customFilter",
			"com_liferay_portal_search_web_internal_custom_filter_portlet_" +
				"CustomFilterPortlet",
			"filterField", "customFilter");
		_testContributeDisallowURLEntries(
			"folder",
			"com_liferay_portal_search_web_folder_facet_portlet_" +
				"FolderFacetPortlet");
		_testContributeDisallowURLEntries(
			"modified",
			"com_liferay_portal_search_web_modified_facet_portlet_" +
				"ModifiedFacetPortlet");
		_testContributeDisallowURLEntries(
			"site",
			"com_liferay_portal_search_web_site_facet_portlet_" +
				"SiteFacetPortlet");
		_testContributeDisallowURLEntries(
			"sort",
			"com_liferay_portal_search_web_internal_sort_portlet_SortPortlet");
		_testContributeDisallowURLEntries(
			"tag",
			"com_liferay_portal_search_web_tag_facet_portlet_TagFacetPortlet");
		_testContributeDisallowURLEntries(
			"type",
			"com_liferay_portal_search_web_type_facet_portlet_" +
				"TypeFacetPortlet");
		_testContributeDisallowURLEntries(
			"user",
			"com_liferay_portal_search_web_user_facet_portlet_" +
				"UserFacetPortlet");
	}

	private void _testContributeDisallowURLEntries(
			String parameterName, String portletId, String... preferences)
		throws Exception {

		Map<String, String[]> preferenceMap = HashMapBuilder.put(
			"webCrawlerIndexingEnabled", new String[] {"false"}
		).build();

		for (int i = 0; i < preferences.length; i += 2) {
			preferenceMap.put(
				preferences[i], new String[] {preferences[i + 1]});
		}

		LayoutTestUtil.addPortletToLayout(_layout, portletId, preferenceMap);

		String robotsContributions =
			_layoutSetSEORobotsProvider.getRobotsContributions(
				_layout.getLayoutSet());

		Set<String> lines = SetUtil.fromArray(
			StringUtil.splitLines(robotsContributions));

		String groupFriendlyURL = "/web" + _group.getFriendlyURL();

		for (String friendlyURL :
				new String[] {
					"/buscar", "/en/search",
					"/en" + groupFriendlyURL + "/search", "/es/buscar",
					"/es" + groupFriendlyURL + "/buscar", "/search",
					groupFriendlyURL + "/buscar", groupFriendlyURL + "/search"
				}) {

			Assert.assertTrue(
				robotsContributions,
				lines.contains(
					StringBundler.concat(
						"Disallow: ", friendlyURL, "*&", parameterName, "=")));
			Assert.assertTrue(
				robotsContributions,
				lines.contains(
					StringBundler.concat(
						"Disallow: ", friendlyURL, "*?", parameterName, "=")));
		}
	}

	@DeleteAfterTestRun
	private Group _group;

	private Layout _layout;

	@Inject
	private LayoutSetSEORobotsProvider _layoutSetSEORobotsProvider;

}