/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_14.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepository;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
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
@DataGuard(scope = DataGuard.Scope.NONE)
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

		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.getFragmentEntryLinksByFragmentEntry(
				group.getGroupId(), fragmentEntry);

		Assert.assertFalse(fragmentEntryLinks.isEmpty());

		for (FragmentEntryLink fragmentEntryLink : fragmentEntryLinks) {
			_fragmentEntryLinkLocalService.updateLatestChanges(
				fragmentEntry, fragmentEntryLink);
		}

		FragmentCollection fragmentCollection =
			_fragmentCollectionLocalService.getFragmentCollection(
				fragmentEntry.getFragmentCollectionId());

		FileEntry fileEntry = fragmentCollection.getResource("content-hub.svg");

		_portletFileRepository.deletePortletFileEntry(
			fileEntry.getFileEntryId());

		Assert.assertNull(fragmentCollection.getResource("content-hub.svg"));

		FragmentEntryLink editedFragmentEntryLink = fragmentEntryLinks.get(0);

		String title = RandomTestUtil.randomString();

		_updateSidebarTitle(editedFragmentEntryLink, title);

		long userId = fragmentCollection.getUserId();

		fragmentCollection.setUserId(RandomTestUtil.randomLong());

		fragmentCollection =
			_fragmentCollectionLocalService.updateFragmentCollection(
				fragmentCollection);

		try {
			UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
				_upgradeStepRegistrator,
				"com.liferay.site.cms.site.initializer.internal.upgrade." +
					"v3_0_14.CMSPageBarContentHubUpgradeProcess");

			upgradeProcess.upgrade();
		}
		finally {
			fragmentCollection.setUserId(userId);

			fragmentCollection =
				_fragmentCollectionLocalService.updateFragmentCollection(
					fragmentCollection);
		}

		fragmentEntry = _fragmentEntryLocalService.fetchFragmentEntry(
			group.getGroupId(), "page-bar");

		Assert.assertEquals(html, fragmentEntry.getHtml());

		Assert.assertNotNull(fragmentCollection.getResource("content-hub.svg"));

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.
					getFragmentEntryLinksByFragmentEntry(
						group.getGroupId(), fragmentEntry)) {

			String fragmentEntryLinkHTML = fragmentEntryLink.getHtml();

			Assert.assertTrue(fragmentEntryLinkHTML.contains("Content Hub"));
			Assert.assertFalse(fragmentEntryLinkHTML.contains("Liferay CMS"));
			Assert.assertTrue(fragmentEntryLinkHTML.contains("content-hub"));
			Assert.assertFalse(fragmentEntryLinkHTML.contains("waffle"));

			JSONObject editableFragmentEntryProcessorJSONObject =
				_getEditableFragmentEntryProcessorJSONObject(fragmentEntryLink);

			JSONObject sidebarImageJSONObject =
				editableFragmentEntryProcessorJSONObject.getJSONObject(
					"sidebarImage");

			String sidebarImageDefaultValue = sidebarImageJSONObject.getString(
				"defaultValue");

			Assert.assertTrue(sidebarImageDefaultValue.contains("content-hub"));

			JSONObject sidebarTitleJSONObject =
				editableFragmentEntryProcessorJSONObject.getJSONObject(
					"sidebarTitle");

			Assert.assertEquals(
				"Content Hub",
				StringUtil.trim(
					sidebarTitleJSONObject.getString("defaultValue")));
		}

		editedFragmentEntryLink =
			_fragmentEntryLinkLocalService.getFragmentEntryLink(
				editedFragmentEntryLink.getFragmentEntryLinkId());

		JSONObject editableFragmentEntryProcessorJSONObject =
			_getEditableFragmentEntryProcessorJSONObject(
				editedFragmentEntryLink);

		JSONObject sidebarTitleJSONObject =
			editableFragmentEntryProcessorJSONObject.getJSONObject(
				"sidebarTitle");

		Assert.assertEquals(title, sidebarTitleJSONObject.getString("en_US"));

		_updateSidebarTitle(editedFragmentEntryLink, null);
	}

	private JSONObject _getEditableFragmentEntryProcessorJSONObject(
			FragmentEntryLink fragmentEntryLink)
		throws Exception {

		JSONObject editableValuesJSONObject = _jsonFactory.createJSONObject(
			fragmentEntryLink.getEditableValues());

		return editableValuesJSONObject.getJSONObject(
			FragmentEntryProcessorConstants.
				KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR);
	}

	private void _updateSidebarTitle(
			FragmentEntryLink fragmentEntryLink, String title)
		throws Exception {

		JSONObject editableValuesJSONObject = _jsonFactory.createJSONObject(
			fragmentEntryLink.getEditableValues());

		JSONObject editableFragmentEntryProcessorJSONObject =
			editableValuesJSONObject.getJSONObject(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR);

		JSONObject sidebarTitleJSONObject =
			editableFragmentEntryProcessorJSONObject.getJSONObject(
				"sidebarTitle");

		if (Validator.isNull(title)) {
			sidebarTitleJSONObject.remove("en_US");
		}
		else {
			sidebarTitleJSONObject.put("en_US", title);
		}

		_fragmentEntryLinkLocalService.updateFragmentEntryLink(
			TestPropsValues.getUserId(),
			fragmentEntryLink.getFragmentEntryLinkId(),
			editableValuesJSONObject.toString(), false);
	}

	@Inject
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject
	private PortletFileRepository _portletFileRepository;

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.upgrade.registry.SiteCMSSiteInitializerUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}