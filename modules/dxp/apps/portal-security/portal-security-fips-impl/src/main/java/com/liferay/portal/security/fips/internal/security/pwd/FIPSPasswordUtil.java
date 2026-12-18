/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.fips.internal.security.pwd;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.ActionableDynamicQuery;
import com.liferay.portal.kernel.dao.orm.Disjunction;
import com.liferay.portal.kernel.dao.orm.RestrictionsFactoryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserConstants;
import com.liferay.portal.kernel.security.pwd.PasswordEncryptor;
import com.liferay.portal.kernel.service.PasswordTrackerLocalServiceUtil;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;

/**
 * @author Manuele Castro
 */
public class FIPSPasswordUtil {

	public static ActionableDynamicQuery
		getPasswordTrackerActionableDynamicQuery(long companyId) {

		ActionableDynamicQuery actionableDynamicQuery =
			PasswordTrackerLocalServiceUtil.getActionableDynamicQuery();

		actionableDynamicQuery.setAddCriteriaMethod(
			dynamicQuery -> dynamicQuery.add(
				_getPlaintextPasswordDisjunction()));
		actionableDynamicQuery.setCompanyId(companyId);

		return actionableDynamicQuery;
	}

	public static String getPlaintextPassword(User user) {
		if (user == null) {
			return null;
		}

		String password = user.getPassword();

		if (!user.isPasswordEncrypted()) {
			return password;
		}

		if (StringUtil.startsWith(password, _PASSWORD_PREFIX_NONE)) {
			return password.substring(_PASSWORD_PREFIX_NONE.length());
		}

		if (PasswordEncryptor.TYPE_NONE.equals(
				PropsValues.PASSWORDS_ENCRYPTION_ALGORITHM_LEGACY) &&
			!StringUtil.startsWith(password, StringPool.OPEN_CURLY_BRACE)) {

			return password;
		}

		return null;
	}

	public static long getPlaintextPasswordsCount(long companyId)
		throws PortalException {

		ActionableDynamicQuery passwordTrackerActionableDynamicQuery =
			getPasswordTrackerActionableDynamicQuery(companyId);
		ActionableDynamicQuery userActionableDynamicQuery =
			getUserActionableDynamicQuery(companyId);

		return passwordTrackerActionableDynamicQuery.performCount() +
			userActionableDynamicQuery.performCount();
	}

	public static ActionableDynamicQuery getUserActionableDynamicQuery(
		long companyId) {

		ActionableDynamicQuery actionableDynamicQuery =
			UserLocalServiceUtil.getActionableDynamicQuery();

		actionableDynamicQuery.setAddCriteriaMethod(
			dynamicQuery -> {
				Disjunction disjunction = _getPlaintextPasswordDisjunction();

				disjunction.add(
					RestrictionsFactoryUtil.eq("passwordEncrypted", false));

				dynamicQuery.add(disjunction);

				dynamicQuery.add(
					RestrictionsFactoryUtil.like("password", "_%"));
				dynamicQuery.add(
					RestrictionsFactoryUtil.ne(
						"type", UserConstants.TYPE_GUEST));
			});
		actionableDynamicQuery.setCompanyId(companyId);

		return actionableDynamicQuery;
	}

	private static Disjunction _getPlaintextPasswordDisjunction() {
		Disjunction disjunction = RestrictionsFactoryUtil.disjunction();

		disjunction.add(
			RestrictionsFactoryUtil.like(
				"password", _PASSWORD_PREFIX_NONE + "_%"));

		if (PasswordEncryptor.TYPE_NONE.equals(
				PropsValues.PASSWORDS_ENCRYPTION_ALGORITHM_LEGACY)) {

			disjunction.add(
				RestrictionsFactoryUtil.not(
					RestrictionsFactoryUtil.like(
						"password",
						StringPool.OPEN_CURLY_BRACE + StringPool.PERCENT)));
		}

		return disjunction;
	}

	private static final String _PASSWORD_PREFIX_NONE =
		StringPool.OPEN_CURLY_BRACE + PasswordEncryptor.TYPE_NONE +
			StringPool.CLOSE_CURLY_BRACE;

}