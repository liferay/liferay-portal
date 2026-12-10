/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.type.grouped.test.util;

import com.liferay.commerce.product.type.grouped.model.CPDefinitionGroupedEntry;
import com.liferay.commerce.product.type.grouped.service.persistence.CPDefinitionGroupedEntryUtil;
import com.liferay.portal.kernel.test.util.TransactionTestUtil;

import java.util.List;

/**
 * @author Shuyang Zhou
 */
public class CPDefinitionGroupedEntryTestUtil {

	public static List<CPDefinitionGroupedEntry> getCPDefinitionGroupedEntries(
			long cpDefinitionId)
		throws Exception {

		return TransactionTestUtil.invoke(
			CPDefinitionGroupedEntryUtil.getPersistence(),
			cpDefinitionGroupedEntryPersistence ->
				cpDefinitionGroupedEntryPersistence.findByCPDefinitionId(
					cpDefinitionId));
	}

}