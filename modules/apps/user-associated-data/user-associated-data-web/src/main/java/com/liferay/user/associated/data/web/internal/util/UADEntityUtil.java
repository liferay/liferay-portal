/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.user.associated.data.web.internal.util;

import com.liferay.portal.kernel.model.ShardedModel;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.user.associated.data.display.UADDisplay;
import com.liferay.user.associated.data.web.internal.display.UADHierarchyDisplay;

import java.io.Serializable;

/**
 * @author Stefano Motta
 */
public class UADEntityUtil {

	public static <T> T getEntity(
			long companyId, Serializable primaryKey, long selectedUserId,
			UADDisplay<T> uadDisplay, UADHierarchyDisplay uadHierarchyDisplay)
		throws Exception {

		T entity = getEntity(companyId, primaryKey, uadDisplay);

		if (uadDisplay.isUserOwned(entity, selectedUserId) ||
			((uadHierarchyDisplay != null) &&
			 uadHierarchyDisplay.hasContainerItems(
				 uadDisplay.getPrimaryKey(entity), uadDisplay.getTypeKey(),
				 selectedUserId))) {

			return entity;
		}

		throw new PrincipalException();
	}

	public static <T> T getEntity(
			long companyId, Serializable primaryKey, UADDisplay<T> uadDisplay)
		throws Exception {

		T entity = uadDisplay.get(primaryKey);

		if (entity instanceof ShardedModel) {
			ShardedModel shardedModel = (ShardedModel)entity;

			if (shardedModel.getCompanyId() != companyId) {
				throw new PrincipalException();
			}
		}

		return entity;
	}

}