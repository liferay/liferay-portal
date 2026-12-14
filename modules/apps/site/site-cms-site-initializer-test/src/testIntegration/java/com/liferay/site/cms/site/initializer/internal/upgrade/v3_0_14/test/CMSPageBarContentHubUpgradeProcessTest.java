/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_14.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author David Reyes
 */
@RunWith(Arquillian.class)
public class CMSPageBarContentHubUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testUpgrade() throws Exception {
		Group group = _groupLocalService.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CMS);

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.fetchFragmentEntry(
				group.getGroupId(), "page-bar");

		String html = fragmentEntry.getHtml();

		Assert.assertTrue(html.contains("Content Hub"));
		Assert.assertTrue(html.contains("[resources:content-hub.svg]"));

		FragmentEntry draftFragmentEntry = _fragmentEntryLocalService.getDraft(
			fragmentEntry);

		draftFragmentEntry.setHtml(
			StringUtil.replace(
				html,
				new String[] {"Content Hub", "[resources:content-hub.svg]"},
				new String[] {"Liferay CMS", "[resources:waffle.svg]"}));

		fragmentEntry = _fragmentEntryLocalService.publishDraft(
			_fragmentEntryLocalService.updateFragmentEntry(draftFragmentEntry));

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.
					getFragmentEntryLinksByFragmentEntry(
						group.getGroupId(), fragmentEntry)) {

			_fragmentEntryLinkLocalService.updateLatestChanges(
				fragmentEntry, fragmentEntryLink);
		}

		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_14." +
				"CMSPageBarContentHubUpgradeProcess");

		upgradeProcess.upgrade();

		fragmentEntry = _fragmentEntryLocalService.fetchFragmentEntry(
			group.getGroupId(), "page-bar");

		Assert.assertEquals(html, fragmentEntry.getHtml());

		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.getFragmentEntryLinksByFragmentEntry(
				group.getGroupId(), fragmentEntry);

		Assert.assertFalse(fragmentEntryLinks.isEmpty());

		for (FragmentEntryLink fragmentEntryLink : fragmentEntryLinks) {
			String editableValues = fragmentEntryLink.getEditableValues();

			Assert.assertTrue(editableValues.contains("Content Hub"));
			Assert.assertTrue(editableValues.contains("content-hub"));
			Assert.assertFalse(editableValues.contains("Liferay CMS"));
			Assert.assertFalse(editableValues.contains("waffle"));

			String fragmentEntryLinkHTML = fragmentEntryLink.getHtml();

			Assert.assertTrue(fragmentEntryLinkHTML.contains("Content Hub"));
			Assert.assertTrue(fragmentEntryLinkHTML.contains("content-hub"));
			Assert.assertFalse(fragmentEntryLinkHTML.contains("Liferay CMS"));
			Assert.assertFalse(fragmentEntryLinkHTML.contains("waffle"));
		}
	}

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.upgrade.registry.SiteCMSSiteInitializerUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}