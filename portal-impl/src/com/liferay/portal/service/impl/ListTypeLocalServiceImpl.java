/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.service.impl;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.bean.BeanReference;
import com.liferay.portal.kernel.change.tracking.CTAware;
import com.liferay.portal.kernel.exception.NoSuchListTypeException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.ClassName;
import com.liferay.portal.kernel.model.ListType;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.service.base.ListTypeLocalServiceBaseImpl;

import java.util.List;
import java.util.Objects;

/**
 * @author Brian Wing Shun Chan
 */
public class ListTypeLocalServiceImpl extends ListTypeLocalServiceBaseImpl {

	@Override
	public ListType addListType(long companyId, String name, String type) {
		ListType listType = listTypePersistence.fetchByC_N_T(
			companyId, name, type);

		if (listType != null) {
			return listType;
		}

		long listTypeId = counterLocalService.increment(
			ListType.class.getName());

		listType = listTypePersistence.create(listTypeId);

		listType.setCompanyId(companyId);
		listType.setName(name);
		listType.setType(type);

		return listTypePersistence.update(listType);
	}

	@Override
	public void deleteListTypes(long companyId) {
		List<ListType> listTypes = listTypePersistence.findByCompanyId(
			companyId);

		for (ListType listType : listTypes) {
			listTypeLocalService.deleteListType(listType);
		}
	}

	@Override
	public ListType fetchListType(long companyId, String name, String type) {
		return listTypePersistence.fetchByC_N_T(companyId, name, type);
	}

	@Override
	public ListType getListType(long companyId, String name, String type)
		throws PortalException {

		return listTypePersistence.findByC_N_T(companyId, name, type);
	}

	@Override
	public long getListTypeId(long companyId, String name, String type)
		throws PortalException {

		ListType listType = getListType(companyId, name, type);

		return listType.getListTypeId();
	}

	@Override
	public List<ListType> getListTypes(long companyId, String type) {
		return listTypePersistence.findByC_T(companyId, type);
	}

	@CTAware(onProduction = true)
	@Override
	public void validate(
			long companyId, long classNameId, String type, long listTypeId)
		throws PortalException {

		ClassName className = _classNameLocalService.getClassName(classNameId);

		validate(companyId, className.getValue() + type, listTypeId);
	}

	@CTAware(onProduction = true)
	@Override
	public void validate(long companyId, String type, long listTypeId)
		throws PortalException {

		ListType listType = listTypePersistence.fetchByPrimaryKey(listTypeId);

		if ((listType == null) || !Objects.equals(listType.getType(), type)) {
			NoSuchListTypeException noSuchListTypeException =
				new NoSuchListTypeException();

			noSuchListTypeException.setType(type);

			throw noSuchListTypeException;
		}

		if (companyId != listType.getCompanyId()) {
			throw new PrincipalException(
				StringBundler.concat(
					"List type ", listTypeId, " belongs to company ",
					listType.getCompanyId(), " instead of company ",
					companyId));
		}
	}

	@BeanReference(type = ClassNameLocalService.class)
	private ClassNameLocalService _classNameLocalService;

}