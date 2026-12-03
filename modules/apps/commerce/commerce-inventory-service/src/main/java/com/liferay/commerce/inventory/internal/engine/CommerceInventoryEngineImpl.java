/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.inventory.internal.engine;

import com.liferay.commerce.inventory.engine.CommerceInventoryEngine;
import com.liferay.commerce.inventory.method.CommerceInventoryMethod;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.Transactional;

import java.math.BigDecimal;

import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Luca Pellizzon
 * @author Alessio Antonio Rendina
 * @author Ivica Cardic
 */
@Component(service = CommerceInventoryEngine.class)
public class CommerceInventoryEngineImpl implements CommerceInventoryEngine {

	@Override
	@Transactional(
		propagation = Propagation.REQUIRED, rollbackFor = Exception.class
	)
	public void consumeQuantity(
			long userId, long commerceInventoryBookedQuantityId,
			long commerceCatalogGroupId, long commerceInventoryWarehouseId,
			BigDecimal quantity, String sku, String unitOfMeasureKey,
			Map<String, String> context)
		throws PortalException {

		_commerceInventoryMethod.consumeQuantity(
			userId, commerceInventoryBookedQuantityId,
			commerceInventoryWarehouseId, quantity, sku, unitOfMeasureKey,
			context);
	}

	@Override
	@Transactional(
		propagation = Propagation.REQUIRED, rollbackFor = Exception.class
	)
	public void decreaseStockQuantity(
			long userId, long commerceCatalogGroupId,
			long commerceInventoryWarehouseId, BigDecimal quantity, String sku,
			String unitOfMeasureKey)
		throws PortalException {

		_commerceInventoryMethod.decreaseStockQuantity(
			userId, commerceInventoryWarehouseId, quantity, sku,
			unitOfMeasureKey);
	}

	@Override
	public String getAvailabilityStatus(
		long companyId, long accountEntryId, long commerceCatalogGroupId,
		long commerceChannelGroupId, BigDecimal minStockQuantity, String sku,
		String unitOfMeasureKey) {

		return _commerceInventoryMethod.getAvailabilityStatus(
			companyId, accountEntryId, commerceChannelGroupId, minStockQuantity,
			sku, unitOfMeasureKey);
	}

	@Override
	public BigDecimal getStockQuantity(
			long companyId, long accountEntryId, long commerceCatalogGroupId,
			long commerceChannelGroupId, String sku, String unitOfMeasureKey)
		throws PortalException {

		return _commerceInventoryMethod.getStockQuantity(
			companyId, accountEntryId, commerceChannelGroupId, sku,
			unitOfMeasureKey);
	}

	@Override
	public BigDecimal getStockQuantity(
			long companyId, long commerceCatalogGroupId, String sku,
			String unitOfMeasureKey)
		throws PortalException {

		return _commerceInventoryMethod.getStockQuantity(
			companyId, sku, unitOfMeasureKey);
	}

	@Override
	@Transactional(
		propagation = Propagation.REQUIRED, rollbackFor = Exception.class
	)
	public void increaseStockQuantity(
			long userId, long commerceCatalogGroupId,
			long commerceInventoryWarehouseId, BigDecimal quantity, String sku,
			String unitOfMeasureKey)
		throws PortalException {

		_commerceInventoryMethod.increaseStockQuantity(
			userId, commerceInventoryWarehouseId, quantity, sku,
			unitOfMeasureKey);
	}

	@Reference
	private CommerceInventoryMethod _commerceInventoryMethod;

}