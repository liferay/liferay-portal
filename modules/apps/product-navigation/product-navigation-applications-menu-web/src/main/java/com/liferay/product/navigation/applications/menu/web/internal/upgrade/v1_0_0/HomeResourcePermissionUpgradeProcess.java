/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.product.navigation.applications.menu.web.internal.upgrade.v1_0_0;

import com.liferay.application.list.constants.ApplicationsMenuPortletKeys;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.model.ResourceAction;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * @author Mario Leandro
 */
public class HomeResourcePermissionUpgradeProcess extends UpgradeProcess {

	public HomeResourcePermissionUpgradeProcess(
		ResourceActionLocalService resourceActionLocalService) {

		_resourceActionLocalService = resourceActionLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		for (String name :
				new String[] {
					ApplicationsMenuPortletKeys.APPLICATIONS_HOME,
					ApplicationsMenuPortletKeys.COMMERCE_HOME,
					ApplicationsMenuPortletKeys.CONTROL_PANEL_HOME
				}) {

			ResourceAction resourceAction =
				_resourceActionLocalService.fetchResourceAction(
					name, ActionKeys.ACCESS_IN_CONTROL_PANEL);

			if (resourceAction == null) {
				continue;
			}

			_removeActionId(name, resourceAction.getBitwiseValue());
		}
	}

	private void _removeActionId(String name, long bitwiseValue)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				"select ctCollectionId, resourcePermissionId, actionIds from " +
					"ResourcePermission where name = ?");
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					"update ResourcePermission set actionIds = ? where " +
						"ctCollectionId = ? and resourcePermissionId = ?")) {

			preparedStatement1.setString(1, name);

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				while (resultSet.next()) {
					long actionIds = resultSet.getLong("actionIds");

					if ((actionIds & bitwiseValue) == 0) {
						continue;
					}

					preparedStatement2.setLong(1, actionIds & ~bitwiseValue);
					preparedStatement2.setLong(
						2, resultSet.getLong("ctCollectionId"));
					preparedStatement2.setLong(
						3, resultSet.getLong("resourcePermissionId"));

					preparedStatement2.addBatch();
				}

				preparedStatement2.executeBatch();
			}
		}
	}

	private final ResourceActionLocalService _resourceActionLocalService;

}