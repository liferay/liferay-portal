/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.upgrade.v13_16_0;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.upgrade.UpgradeProcessFactory;
import com.liferay.portal.kernel.upgrade.UpgradeStep;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * @author Mario Gomes
 */
public class ObjectRelationshipPriorityUpgradeProcess extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select objectRelationshipId, objectDefinitionId1, ",
					"(select max(priority) from ObjectField where ",
					"ObjectField.objectDefinitionId = ",
					"ObjectRelationship.objectDefinitionId1) as maxPriority ",
					"from ObjectRelationship order by objectDefinitionId1, ",
					"createDate, objectRelationshipId"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					"update ObjectRelationship set priority = ? where " +
						"objectRelationshipId = ?");

			ResultSet resultSet = preparedStatement1.executeQuery()) {

			long objectDefinitionId1 = 0;
			int priority = 0;

			while (resultSet.next()) {
				if (objectDefinitionId1 != resultSet.getLong(
						"objectDefinitionId1")) {

					objectDefinitionId1 = resultSet.getLong(
						"objectDefinitionId1");
					priority = resultSet.getInt("maxPriority");
				}

				priority += 1000;

				preparedStatement2.setInt(1, priority);
				preparedStatement2.setLong(
					2, resultSet.getLong("objectRelationshipId"));

				preparedStatement2.addBatch();
			}

			preparedStatement2.executeBatch();
		}
	}

	@Override
	protected UpgradeStep[] getPreUpgradeSteps() {
		return new UpgradeStep[] {
			UpgradeProcessFactory.addColumns(
				"ObjectRelationship", "priority INTEGER")
		};
	}

}