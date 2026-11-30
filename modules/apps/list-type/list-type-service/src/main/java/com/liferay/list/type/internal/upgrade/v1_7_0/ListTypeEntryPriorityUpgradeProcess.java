/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.list.type.internal.upgrade.v1_7_0;

import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.upgrade.UpgradeProcessFactory;
import com.liferay.portal.kernel.upgrade.UpgradeStep;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * @author Gabriel Albuquerque
 */
public class ListTypeEntryPriorityUpgradeProcess extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				"select listTypeEntryId, listTypeDefinitionId from " +
					"ListTypeEntry order by listTypeDefinitionId, " +
						"listTypeEntryId");
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					"update ListTypeEntry set priority = ? where " +
						"listTypeEntryId = ?");

			ResultSet resultSet = preparedStatement1.executeQuery()) {

			long listTypeDefinitionId = 0;
			int priority = 0;

			while (resultSet.next()) {
				if (listTypeDefinitionId != resultSet.getLong(
						"listTypeDefinitionId")) {

					listTypeDefinitionId = resultSet.getLong(
						"listTypeDefinitionId");
					priority = 0;
				}

				priority += 1000;

				preparedStatement2.setInt(1, priority);

				preparedStatement2.setLong(
					2, resultSet.getLong("listTypeEntryId"));

				preparedStatement2.addBatch();
			}

			preparedStatement2.executeBatch();
		}
	}

	@Override
	protected UpgradeStep[] getPreUpgradeSteps() {
		return new UpgradeStep[] {
			UpgradeProcessFactory.addColumns(
				"ListTypeEntry", "priority INTEGER")
		};
	}

}