/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.v7_4_x;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.TicketConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsValues;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;

import java.util.HashMap;
import java.util.Map;

/**
 * @author Lucas Miranda
 */
public class TicketExpirationDateUpgradeProcess extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		Map<Long, Long> defaultResetTicketMaxAges = new HashMap<>();

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				"select companyId, resetTicketMaxAge from PasswordPolicy " +
					"where name = ?")) {

			preparedStatement.setString(
				1, PropsValues.PASSWORDS_DEFAULT_POLICY_NAME);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					defaultResetTicketMaxAges.put(
						resultSet.getLong("companyId"),
						resultSet.getLong("resetTicketMaxAge"));
				}
			}
		}

		Map<Long, Long> organizationResetTicketMaxAges = new HashMap<>();

		long userClassNameId = PortalUtil.getClassNameId(User.class);

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select Users_Orgs.userId, ",
					"PasswordPolicy.resetTicketMaxAge from Ticket inner join ",
					"Users_Orgs on Users_Orgs.userId = Ticket.classPK inner ",
					"join PasswordPolicyRel on PasswordPolicyRel.classPK = ",
					"Users_Orgs.organizationId inner join PasswordPolicy on ",
					"PasswordPolicy.passwordPolicyId = ",
					"PasswordPolicyRel.passwordPolicyId where ",
					"Ticket.classNameId = ? and Ticket.type_ = ? and ",
					"Ticket.expirationDate is null and ",
					"PasswordPolicyRel.classNameId = ? and ",
					"Users_Orgs.ctCollectionId = 0"))) {

			preparedStatement.setLong(1, userClassNameId);
			preparedStatement.setInt(2, TicketConstants.TYPE_PASSWORD);
			preparedStatement.setLong(
				3, PortalUtil.getClassNameId(Organization.class));

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					organizationResetTicketMaxAges.putIfAbsent(
						resultSet.getLong("userId"),
						resultSet.getLong("resetTicketMaxAge"));
				}
			}
		}

		processConcurrently(
			StringBundler.concat(
				"select Ticket.ticketId, Ticket.companyId, Ticket.classPK, ",
				"Ticket.createDate, PasswordPolicyRel.passwordPolicyId, ",
				"PasswordPolicy.resetTicketMaxAge from Ticket inner join ",
				"User_ on User_.userId = Ticket.classPK left join ",
				"PasswordPolicyRel on PasswordPolicyRel.classNameId = ",
				"Ticket.classNameId and PasswordPolicyRel.classPK = ",
				"Ticket.classPK left join PasswordPolicy on ",
				"PasswordPolicy.passwordPolicyId = ",
				"PasswordPolicyRel.passwordPolicyId where Ticket.classNameId ",
				"= ? and Ticket.type_ = ? and User_.ctCollectionId = 0 and ",
				"User_.ldapServerId < 0 and Ticket.createDate is not null and ",
				"Ticket.expirationDate is null"),
			preparedStatement -> {
				preparedStatement.setLong(1, userClassNameId);
				preparedStatement.setInt(2, TicketConstants.TYPE_PASSWORD);
			},
			"update Ticket set expirationDate = ? where ticketId = ?",
			resultSet -> new Object[] {
				resultSet.getLong("ticketId"), resultSet.getLong("companyId"),
				resultSet.getLong("classPK"),
				resultSet.getTimestamp("createDate"),
				resultSet.getLong("passwordPolicyId"),
				resultSet.getLong("resetTicketMaxAge")
			},
			(values, preparedStatement) -> {
				long resetTicketMaxAge = (long)values[5];

				if ((long)values[4] == 0) {
					resetTicketMaxAge =
						organizationResetTicketMaxAges.getOrDefault(
							(long)values[2],
							defaultResetTicketMaxAges.getOrDefault(
								(long)values[1], 0L));
				}

				if (resetTicketMaxAge <= 0) {
					return;
				}

				Timestamp createDate = (Timestamp)values[3];

				preparedStatement.setTimestamp(
					1,
					new Timestamp(
						createDate.getTime() + (resetTicketMaxAge * 1000)));

				preparedStatement.setLong(2, (long)values[0]);

				preparedStatement.addBatch();
			},
			"Unable to update ticket expiration dates");
	}

}