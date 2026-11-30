/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.content.marketing.platform.web.internal.upgrade.v2_1_1;

import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.StringUtil;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * @author Nícolas Moura
 */
public class CMPFragmentEntryLinkRendererKeyUpgradeProcess
	extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				"select ctCollectionId, fragmentEntryLinkId, rendererKey " +
					"from FragmentEntryLink where rendererKey like ?");
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					"update FragmentEntryLink set rendererKey = ? where " +
						"ctCollectionId = ? and fragmentEntryLinkId = ?")) {

			preparedStatement1.setString(1, _OLD_PACKAGE_NAME + "%");

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				while (resultSet.next()) {
					String rendererKey = resultSet.getString("rendererKey");

					if (rendererKey.equals(
							_OLD_PACKAGE_NAME +
								"DateInputComponentSectionFragmentRenderer")) {

						rendererKey = "INPUTS-date-input";
					}
					else {
						rendererKey = StringUtil.replaceFirst(
							rendererKey, _OLD_PACKAGE_NAME,
							"com.liferay.content.marketing.platform.web." +
								"internal.fragment.renderer.");
					}

					preparedStatement2.setString(1, rendererKey);
					preparedStatement2.setLong(
						2, resultSet.getLong("ctCollectionId"));
					preparedStatement2.setLong(
						3, resultSet.getLong("fragmentEntryLinkId"));

					preparedStatement2.addBatch();
				}
			}

			preparedStatement2.executeBatch();
		}
	}

	private static final String _OLD_PACKAGE_NAME =
		"com.liferay.site.cmp.site.initializer.internal.fragment.renderer.";

}