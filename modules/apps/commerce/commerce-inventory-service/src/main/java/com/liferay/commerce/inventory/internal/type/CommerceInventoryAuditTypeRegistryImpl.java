/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.inventory.internal.type;

import com.liferay.commerce.inventory.constants.CommerceInventoryConstants;
import com.liferay.commerce.inventory.type.CommerceInventoryAuditType;
import com.liferay.commerce.inventory.type.CommerceInventoryAuditTypeRegistry;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Alessio Antonio Rendina
 */
@Component(service = CommerceInventoryAuditTypeRegistry.class)
public class CommerceInventoryAuditTypeRegistryImpl
	implements CommerceInventoryAuditTypeRegistry {

	@Override
	public CommerceInventoryAuditType getCommerceInventoryAuditType(
		String key) {

		CommerceInventoryAuditType commerceInventoryAuditType =
			_commerceInventoryAuditTypes.get(key);

		if (commerceInventoryAuditType == null) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					"No CommerceInventoryAuditType registered with key " + key);
			}

			return null;
		}

		return commerceInventoryAuditType;
	}

	@Override
	public List<CommerceInventoryAuditType> getCommerceInventoryAuditTypes() {
		return Collections.unmodifiableList(
			ListUtil.fromCollection(_commerceInventoryAuditTypes.values()));
	}

	@Activate
	protected void activate() {
		_commerceInventoryAuditTypes =
			HashMapBuilder.<String, CommerceInventoryAuditType>put(
				CommerceInventoryConstants.AUDIT_TYPE_BOOKED_QUANTITY,
				new BookedQuantityCommerceInventoryAuditTypeImpl(
					_jsonFactory, _language)
			).put(
				CommerceInventoryConstants.AUDIT_TYPE_CANCEL_BOOKED_QUANTITY,
				new CancelBookedQuantityCommerceInventoryAuditTypeImpl(
					_jsonFactory, _language, _userLocalService)
			).put(
				CommerceInventoryConstants.AUDIT_TYPE_CONSUME_QUANTITY,
				new ConsumeQuantityCommerceInventoryAuditTypeImpl(
					_jsonFactory, _language, _userLocalService)
			).put(
				CommerceInventoryConstants.AUDIT_TYPE_DELETE_BOOKED_QUANTITY,
				new DeleteBookedQuantityCommerceInventoryAuditTypeImpl(
					_jsonFactory, _language, _userLocalService)
			).put(
				CommerceInventoryConstants.AUDIT_TYPE_INCREASE_QUANTITY,
				new IncreaseQuantityCommerceInventoryAuditTypeImpl(
					_language, _userLocalService)
			).put(
				CommerceInventoryConstants.AUDIT_TYPE_MOVE_QUANTITY,
				new MoveQuantityCommerceInventoryAuditTypeImpl(
					_jsonFactory, _language, _userLocalService)
			).put(
				CommerceInventoryConstants.AUDIT_TYPE_RESTOCK_QUANTITY,
				new RestockQuantityCommerceInventoryAuditTypeImpl(
					_jsonFactory, _language, _userLocalService)
			).put(
				CommerceInventoryConstants.AUDIT_TYPE_RESTORE_QUANTITY,
				new RestoreQuantityCommerceInventoryAuditTypeImpl(
					_jsonFactory, _language, _userLocalService)
			).put(
				CommerceInventoryConstants.AUDIT_TYPE_UPDATE_BOOKED_QUANTITY,
				new UpdateBookedQuantityCommerceInventoryAuditTypeImpl(
					_jsonFactory, _language, _userLocalService)
			).put(
				CommerceInventoryConstants.AUDIT_TYPE_UPDATE_WAREHOUSE_ITEM,
				new UpdateWarehouseItemCommerceInventoryAuditTypeImpl(
					_jsonFactory, _language, _userLocalService)
			).build();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CommerceInventoryAuditTypeRegistryImpl.class);

	private Map<String, CommerceInventoryAuditType>
		_commerceInventoryAuditTypes;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private Language _language;

	@Reference
	private UserLocalService _userLocalService;

}