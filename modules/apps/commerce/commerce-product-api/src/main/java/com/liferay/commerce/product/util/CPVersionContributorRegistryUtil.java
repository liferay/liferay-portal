/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.util;

import com.liferay.portal.kernel.module.service.Snapshot;

import java.util.List;

/**
 * @author Ethan Bustad
 */
public class CPVersionContributorRegistryUtil {

	public static CPVersionContributor getCPVersionContributor(String key) {
		CPVersionContributorRegistry cpVersionContributorRegistry =
			_cpVersionContributorRegistrySnapshot.get();

		return cpVersionContributorRegistry.getCPVersionContributor(key);
	}

	public static List<CPVersionContributor> getCPVersionContributors() {
		CPVersionContributorRegistry cpVersionContributorRegistry =
			_cpVersionContributorRegistrySnapshot.get();

		return cpVersionContributorRegistry.getCPVersionContributors();
	}

	private static final Snapshot<CPVersionContributorRegistry>
		_cpVersionContributorRegistrySnapshot = new Snapshot<>(
			CPVersionContributorRegistryUtil.class,
			CPVersionContributorRegistry.class);

}