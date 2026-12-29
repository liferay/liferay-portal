/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.model.impl;

import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Country;
import com.liferay.portal.kernel.model.ListType;
import com.liferay.portal.kernel.model.Phone;
import com.liferay.portal.kernel.model.Region;
import com.liferay.portal.kernel.service.CountryLocalServiceUtil;
import com.liferay.portal.kernel.service.ListTypeLocalServiceUtil;
import com.liferay.portal.kernel.service.PhoneLocalServiceUtil;
import com.liferay.portal.kernel.service.RegionLocalServiceUtil;

import java.util.List;

/**
 * @author Brian Wing Shun Chan
 */
public class AddressImpl extends AddressBaseImpl {

	@Override
	public Country getCountry() {
		Country country = null;

		try {
			country = CountryLocalServiceUtil.getCountry(getCountryId());
		}
		catch (Exception exception) {
			country = new CountryImpl();

			if (_log.isWarnEnabled()) {
				_log.warn(exception);
			}
		}

		return country;
	}

	@Override
	public ListType getListType() {
		ListType listType = null;

		try {
			listType = ListTypeLocalServiceUtil.getListType(getListTypeId());
		}
		catch (Exception exception) {
			listType = new ListTypeImpl();

			if (_log.isWarnEnabled()) {
				_log.warn(exception);
			}
		}

		return listType;
	}

	@Override
	public String getPhoneNumber() {
		List<Phone> phones = PhoneLocalServiceUtil.getPhones(
			getCompanyId(), getModelClassName(), getAddressId());

		if (phones.isEmpty()) {
			return null;
		}

		Phone phone = phones.get(0);

		return phone.getNumber();
	}

	@Override
	public Region getRegion() {
		long regionId = getRegionId();

		if (regionId == 0) {
			return new RegionImpl();
		}

		Region region = RegionLocalServiceUtil.fetchRegion(regionId);

		if (region == null) {
			region = new RegionImpl();
		}

		return region;
	}

	private static final Log _log = LogFactoryUtil.getLog(AddressImpl.class);

}