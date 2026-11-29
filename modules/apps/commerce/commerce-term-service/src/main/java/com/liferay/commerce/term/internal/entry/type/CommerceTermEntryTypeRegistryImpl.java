/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.term.internal.entry.type;

import com.liferay.commerce.term.constants.CommerceTermEntryConstants;
import com.liferay.commerce.term.entry.type.CommerceTermEntryType;
import com.liferay.commerce.term.entry.type.CommerceTermEntryTypeRegistry;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.LinkedHashMapBuilder;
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
@Component(service = CommerceTermEntryTypeRegistry.class)
public class CommerceTermEntryTypeRegistryImpl
	implements CommerceTermEntryTypeRegistry {

	@Override
	public CommerceTermEntryType getCommerceTermEntryType(String key) {
		CommerceTermEntryType commerceTermEntryType =
			_commerceTermEntryTypes.get(key);

		if (commerceTermEntryType == null) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					"No commerce term entry type registered with key " + key);
			}

			return null;
		}

		return commerceTermEntryType;
	}

	@Override
	public List<CommerceTermEntryType> getCommerceTermEntryTypes() {
		return Collections.unmodifiableList(
			ListUtil.fromCollection(_commerceTermEntryTypes.values()));
	}

	@Activate
	protected void activate() {
		_commerceTermEntryTypes =
			LinkedHashMapBuilder.<String, CommerceTermEntryType>put(
				CommerceTermEntryConstants.TYPE_PAYMENT_TERMS,
				new PaymentTermsCommerceTermEntryType(_language)
			).put(
				CommerceTermEntryConstants.TYPE_DELIVERY_TERMS,
				new DeliveryTermsCommerceTermEntryType(_language)
			).build();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CommerceTermEntryTypeRegistryImpl.class);

	private Map<String, CommerceTermEntryType> _commerceTermEntryTypes;

	@Reference
	private Language _language;

}