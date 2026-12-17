/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.v7_4_x;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.model.MembershipRequestConstants;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.upgrade.UpgradeProcessFactory;
import com.liferay.portal.kernel.upgrade.UpgradeStep;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * @author Lianne Louie
 */
public class MembershipRequestUpgradeProcess extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		runSQL(
			StringBundler.concat(
				"update MembershipRequest set answeredMembershipRequestId = ",
				"membershipRequestId where statusId != ",
				MembershipRequestConstants.STATUS_PENDING));

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select MembershipRequest1.membershipRequestId from ",
					"MembershipRequest MembershipRequest1 where ",
					"MembershipRequest1.statusId = ? and exists (select 1 ",
					"from MembershipRequest MembershipRequest2 where ",
					"MembershipRequest2.groupId = MembershipRequest1.groupId ",
					"and MembershipRequest2.membershipRequestId < ",
					"MembershipRequest1.membershipRequestId and ",
					"MembershipRequest2.statusId = ? and ",
					"MembershipRequest2.userId = MembershipRequest1.userId)"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					"update MembershipRequest set " +
						"answeredMembershipRequestId = ? where " +
							"membershipRequestId = ?")) {

			preparedStatement1.setLong(
				1, MembershipRequestConstants.STATUS_PENDING);
			preparedStatement1.setLong(
				2, MembershipRequestConstants.STATUS_PENDING);

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				while (resultSet.next()) {
					long membershipRequestId = resultSet.getLong(
						"membershipRequestId");

					preparedStatement2.setLong(1, membershipRequestId);
					preparedStatement2.setLong(2, membershipRequestId);

					preparedStatement2.addBatch();
				}
			}

			preparedStatement2.executeBatch();
		}
	}

	@Override
	protected UpgradeStep[] getPreUpgradeSteps() {
		return new UpgradeStep[] {
			UpgradeProcessFactory.addColumns(
				"MembershipRequest",
				"answeredMembershipRequestId LONG default 0")
		};
	}

}