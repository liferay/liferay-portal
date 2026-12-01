/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.inventory.internal.util.v1_0;

import com.liferay.commerce.product.exception.NoSuchCPInstanceException;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.commerce.product.service.CPInstanceLocalService;
import com.liferay.commerce.product.service.CPInstanceService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.Validator;

import java.util.List;

/**
 * @author Balazs Breier
 */
public class SkuUtil {

	public static String getSku(
			long companyId, CPInstanceService cpInstanceService, String sku,
			String skuExternalReferenceCode)
		throws PortalException {

		if (Validator.isNull(skuExternalReferenceCode)) {
			return sku;
		}

		CPInstance cpInstance =
			cpInstanceService.fetchCPInstanceByExternalReferenceCode(
				skuExternalReferenceCode, companyId);

		if (cpInstance == null) {
			throw new NoSuchCPInstanceException();
		}

		return cpInstance.getSku();
	}

	public static String getSkuExternalReferenceCode(
		long companyId, CPInstanceLocalService cpInstanceLocalService,
		String sku) {

		List<CPInstance> cpInstances = cpInstanceLocalService.getCPInstances(
			companyId, sku);

		if (cpInstances.size() != 1) {
			return null;
		}

		CPInstance cpInstance = cpInstances.get(0);

		return cpInstance.getExternalReferenceCode();
	}

}