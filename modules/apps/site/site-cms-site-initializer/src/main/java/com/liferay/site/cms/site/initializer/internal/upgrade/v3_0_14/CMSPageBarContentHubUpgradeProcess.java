/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_14;

import com.liferay.fragment.constants.FragmentPortletKeys;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepository;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;

/**
 * @author David Reyes
 */
public class CMSPageBarContentHubUpgradeProcess extends UpgradeProcess {

	public CMSPageBarContentHubUpgradeProcess(
		CompanyLocalService companyLocalService,
		FragmentCollectionLocalService fragmentCollectionLocalService,
		FragmentEntryLinkLocalService fragmentEntryLinkLocalService,
		FragmentEntryLocalService fragmentEntryLocalService,
		GroupLocalService groupLocalService,
		PortletFileRepository portletFileRepository) {

		_companyLocalService = companyLocalService;
		_fragmentCollectionLocalService = fragmentCollectionLocalService;
		_fragmentEntryLinkLocalService = fragmentEntryLinkLocalService;
		_fragmentEntryLocalService = fragmentEntryLocalService;
		_groupLocalService = groupLocalService;
		_portletFileRepository = portletFileRepository;
	}

	@Override
	protected void doUpgrade() throws Exception {
		_companyLocalService.forEachCompanyId(this::_upgradeCompany);
	}

	private void _addIcon(FragmentCollection fragmentCollection)
		throws Exception {

		if (fragmentCollection.getResource(_ICON_FILE_NAME) != null) {
			return;
		}

		_portletFileRepository.addPortletFileEntry(
			null, fragmentCollection.getGroupId(),
			PortalUtil.getValidUserId(
				fragmentCollection.getCompanyId(),
				fragmentCollection.getUserId()),
			FragmentCollection.class.getName(),
			fragmentCollection.getFragmentCollectionId(),
			FragmentPortletKeys.FRAGMENT,
			fragmentCollection.getResourcesFolderId(),
			getClass().getResourceAsStream("dependencies/" + _ICON_FILE_NAME),
			_ICON_FILE_NAME, ContentTypes.IMAGE_SVG_XML, true);
	}

	private void _upgradeCompany(long companyId) throws Exception {
		Group group = _groupLocalService.fetchGroup(
			companyId, GroupConstants.CMS);

		if (group == null) {
			return;
		}

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.fetchFragmentEntry(
				group.getGroupId(), "page-bar");

		if (fragmentEntry == null) {
			return;
		}

		String html = fragmentEntry.getHtml();

		if (!html.contains(_OLD_ICON) && !html.contains(_OLD_TITLE)) {
			return;
		}

		_addIcon(
			_fragmentCollectionLocalService.getFragmentCollection(
				fragmentEntry.getFragmentCollectionId()));

		FragmentEntry draftFragmentEntry = _fragmentEntryLocalService.getDraft(
			fragmentEntry);

		draftFragmentEntry.setHtml(
			StringUtil.replace(
				html, new String[] {_OLD_ICON, _OLD_TITLE},
				new String[] {
					"[resources:" + _ICON_FILE_NAME + "]", "Content Hub"
				}));

		fragmentEntry = _fragmentEntryLocalService.publishDraft(
			_fragmentEntryLocalService.updateFragmentEntry(draftFragmentEntry));

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.
					getFragmentEntryLinksByFragmentEntry(
						group.getGroupId(), fragmentEntry)) {

			_fragmentEntryLinkLocalService.updateLatestChanges(
				fragmentEntry, fragmentEntryLink);
		}
	}

	private static final String _ICON_FILE_NAME = "content-hub.svg";

	private static final String _OLD_ICON = "[resources:waffle.svg]";

	private static final String _OLD_TITLE = "Liferay CMS";

	private final CompanyLocalService _companyLocalService;
	private final FragmentCollectionLocalService
		_fragmentCollectionLocalService;
	private final FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;
	private final FragmentEntryLocalService _fragmentEntryLocalService;
	private final GroupLocalService _groupLocalService;
	private final PortletFileRepository _portletFileRepository;

}