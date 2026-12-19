/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.util;

import com.liferay.osb.faro.engine.client.model.provider.StarredAccountsProvider;

import java.util.Objects;

/**
 * @author Leslie Wong
 */
public class ProviderTypeUtil {

	public static String toEngineProviderType(String providerType) {
		if (Objects.equals(providerType, StarredAccountsProvider.TYPE)) {
			return StarredAccountsProvider.TYPE_ENGINE;
		}

		return providerType;
	}

	public static String toFaroProviderType(String providerType) {
		if (Objects.equals(providerType, StarredAccountsProvider.TYPE_ENGINE)) {
			return StarredAccountsProvider.TYPE;
		}

		return providerType;
	}

}