/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.upgrade.v13_15_0;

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
public class ObjectFieldPriorityUpgradeProcess extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select objectFieldId, objectDefinitionId, case when name ",
					"in ('createDate', 'creator', 'displayDate', ",
					"'expirationDate', 'externalReferenceCode', 'id', ",
					"'modifiedDate', 'reviewDate', 'status') then 1 else 0 ",
					"end as metadata from ObjectField order by ",
					"objectDefinitionId, metadata desc, createDate, ",
					"objectFieldId"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					"update ObjectField set priority = ? where objectFieldId " +
						"= ?");

			ResultSet resultSet = preparedStatement1.executeQuery()) {

			long objectDefinitionId = 0;
			int priority = 0;

			while (resultSet.next()) {
				if (objectDefinitionId != resultSet.getLong(
						"objectDefinitionId")) {

					objectDefinitionId = resultSet.getLong(
						"objectDefinitionId");
					priority = 0;
				}

				priority += 1000;

				preparedStatement2.setInt(1, priority);
				preparedStatement2.setLong(
					2, resultSet.getLong("objectFieldId"));

				preparedStatement2.addBatch();
			}

			preparedStatement2.executeBatch();
		}
	}

	@Override
	protected UpgradeStep[] getPreUpgradeSteps() {
		return new UpgradeStep[] {
			UpgradeProcessFactory.addColumns("ObjectField", "priority INTEGER")
		};
	}

}