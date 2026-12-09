/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.digital.sales.room.web.internal.upgrade.v1_0_1;

import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.dao.orm.common.SQLTransformer;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.StringUtil;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * @author Tina Tian
 */
public class DSRHeaderIsSystemGroupUpgradeProcess extends UpgradeProcess {

	public DSRHeaderIsSystemGroupUpgradeProcess(
		CompanyLocalService companyLocalService,
		FragmentEntryLinkLocalService fragmentEntryLinkLocalService,
		FragmentEntryLocalService fragmentEntryLocalService) {

		_companyLocalService = companyLocalService;
		_fragmentEntryLinkLocalService = fragmentEntryLinkLocalService;
		_fragmentEntryLocalService = fragmentEntryLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		_companyLocalService.forEachCompanyId(this::_upgradeCompany);
	}

	private void _upgradeCompany(long companyId) throws Exception {
		try (PreparedStatement preparedStatement = connection.prepareStatement(
				SQLTransformer.transform(
					StringBundler.concat(
						"select fragmentEntryId from FragmentEntry where ",
						"ctCollectionId = 0 and companyId = ? and ",
						"fragmentEntryKey in ('header-main', 'header-user') ",
						"and head = [$TRUE$]")))) {

			preparedStatement.setLong(1, companyId);

			ResultSet resultSet = preparedStatement.executeQuery();

			while (resultSet.next()) {
				_upgradeFragmentEntry(
					_fragmentEntryLocalService.getFragmentEntry(
						resultSet.getLong("fragmentEntryId")));
			}
		}
	}

	private void _upgradeFragmentEntry(FragmentEntry fragmentEntry)
		throws Exception {

		String html = fragmentEntry.getHtml();

		if (!html.contains(_OLD_IS_SYSTEM_GROUP)) {
			return;
		}

		FragmentEntry draftFragmentEntry = _fragmentEntryLocalService.getDraft(
			fragmentEntry);

		draftFragmentEntry.setHtml(
			StringUtil.replace(
				html, _OLD_IS_SYSTEM_GROUP, "isSystemGroupFunction.apply("));

		fragmentEntry = _fragmentEntryLocalService.publishDraft(
			_fragmentEntryLocalService.updateFragmentEntry(draftFragmentEntry));

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.
					getFragmentEntryLinksByFragmentEntry(
						fragmentEntry.getGroupId(), fragmentEntry)) {

			_fragmentEntryLinkLocalService.updateLatestChanges(
				fragmentEntry, fragmentEntryLink);
		}
	}

	private static final String _OLD_IS_SYSTEM_GROUP =
		"portalUtil.isSystemGroup(";

	private final CompanyLocalService _companyLocalService;
	private final FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;
	private final FragmentEntryLocalService _fragmentEntryLocalService;

}