/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.provider.helper.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.seo.service.LayoutSEOEntryLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.model.impl.VirtualLayout;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserGroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.site.provider.helper.SitemapURLProviderHelper;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Tejesh Boggavarapu
 */
@RunWith(Arquillian.class)
public class SitemapURLProviderHelperTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testIsExcludeLayoutFromSitemap() throws Exception {
		_group = GroupTestUtil.addGroup();
		_user = UserTestUtil.addUser();
		_userGroup = UserGroupTestUtil.addUserGroup();

		// Layout

		Assert.assertTrue(
			_sitemapURLProviderHelper.isExcludeLayoutFromSitemap(
				_addLayout(true, _user.getGroup(), false)));

		// Site layout

		Assert.assertFalse(
			_sitemapURLProviderHelper.isExcludeLayoutFromSitemap(
				_addVirtualLayout(true, _group, false)));

		// User group layout

		Assert.assertTrue(
			_sitemapURLProviderHelper.isExcludeLayoutFromSitemap(
				_addVirtualLayout(true, _userGroup.getGroup(), false)));

		// User group layout with canonical URL disabled

		Assert.assertFalse(
			_sitemapURLProviderHelper.isExcludeLayoutFromSitemap(
				_addVirtualLayout(false, _userGroup.getGroup(), false)));

		// User group private layout

		Assert.assertTrue(
			_sitemapURLProviderHelper.isExcludeLayoutFromSitemap(
				_addVirtualLayout(true, _userGroup.getGroup(), true)));
	}

	private Layout _addLayout(
			boolean canonicalURLEnabled, Group group, boolean privateLayout)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			group, privateLayout);

		_layoutSEOEntryLocalService.updateLayoutSEOEntry(
			TestPropsValues.getUserId(), group.getGroupId(), privateLayout,
			layout.getLayoutId(), canonicalURLEnabled,
			Collections.singletonMap(
				LocaleUtil.getDefault(),
				"https://" + RandomTestUtil.randomString()),
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		return layout;
	}

	private Layout _addVirtualLayout(
			boolean canonicalURLEnabled, Group group, boolean privateLayout)
		throws Exception {

		return new VirtualLayout(
			_addLayout(canonicalURLEnabled, group, privateLayout),
			_user.getGroup());
	}

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutSEOEntryLocalService _layoutSEOEntryLocalService;

	@Inject
	private SitemapURLProviderHelper _sitemapURLProviderHelper;

	@DeleteAfterTestRun
	private User _user;

	@DeleteAfterTestRun
	private UserGroup _userGroup;

}