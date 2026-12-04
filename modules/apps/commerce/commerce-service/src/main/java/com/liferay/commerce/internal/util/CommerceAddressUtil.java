/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.internal.util;

import com.liferay.account.model.AccountEntry;
import com.liferay.commerce.exception.NoSuchAddressException;
import com.liferay.commerce.model.CommerceAddress;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.service.CommerceAddressLocalServiceUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.exception.PortalException;

import java.util.Objects;

/**
 * @author Stefano Motta
 */
public class CommerceAddressUtil {

	public static boolean isCommerceAddress(
		long commerceAccountId, CommerceAddress commerceAddress,
		long commerceOrderId) {

		if ((Objects.equals(
				commerceAddress.getClassName(), AccountEntry.class.getName()) &&
			 (commerceAddress.getClassPK() == commerceAccountId)) ||
			(Objects.equals(
				commerceAddress.getClassName(),
				CommerceOrder.class.getName()) &&
			 (commerceAddress.getClassPK() == commerceOrderId))) {

			return true;
		}

		return false;
	}

	public static void validateCommerceAddress(
			long commerceAccountId, long commerceAddressId,
			long commerceOrderId)
		throws PortalException {

		if ((commerceAddressId <= 0) ||
			isCommerceAddress(
				commerceAccountId,
				CommerceAddressLocalServiceUtil.getCommerceAddress(
					commerceAddressId),
				commerceOrderId)) {

			return;
		}

		throw new NoSuchAddressException(
			StringBundler.concat(
				"Commerce address ", commerceAddressId,
				" does not belong to commerce account ", commerceAccountId,
				" or commerce order ", commerceOrderId));
	}

}