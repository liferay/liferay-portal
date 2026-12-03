/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.core.util;

import com.liferay.commerce.model.CommerceAddress;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Country;
import com.liferay.portal.kernel.model.Region;

/**
 * @author Stefano Motta
 */
public class CommerceAddressUtil {

	public static String getCountryA2(CommerceAddress commerceAddress) {
		Country country = commerceAddress.fetchCountry();

		if (country == null) {
			return StringPool.BLANK;
		}

		return country.getA2();
	}

	public static String getRegionCode(CommerceAddress commerceAddress) {
		Region region = commerceAddress.fetchRegion();

		if (region == null) {
			return StringPool.BLANK;
		}

		return region.getRegionCode();
	}

}