/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.mixin;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.util.StdConverter;

import com.liferay.osb.faro.engine.client.util.ProviderTypeUtil;

/**
 * @author Leslie Wong
 */
public abstract class ProviderMixin {

	@JsonSerialize(converter = EngineProviderTypeConverter.class)
	public abstract String getType();

	public static class EngineProviderTypeConverter
		extends StdConverter<String, String> {

		@Override
		public String convert(String providerType) {
			return ProviderTypeUtil.toEngineProviderType(providerType);
		}

	}

}