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
import com.liferay.portal.kernel.model.PasswordTracker;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserConstants;
import com.liferay.portal.kernel.security.fips.FIPSAuditEvent;
import com.liferay.portal.kernel.security.fips.FIPSAuditUtil;
import com.liferay.portal.kernel.security.pwd.PasswordEncryptor;
import com.liferay.portal.kernel.security.pwd.PasswordEncryptorUtil;
import com.liferay.portal.kernel.service.PasswordTrackerLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.util.concurrent.atomic.AtomicLong;

/**
 * @author Manuele Castro
 */
public class PlaintextPasswordHasher {

	public PlaintextPasswordHasher(
		PasswordTrackerLocalService passwordTrackerLocalService,
		UserLocalService userLocalService) {

		_passwordTrackerLocalService = passwordTrackerLocalService;
		_userLocalService = userLocalService;
	}

	public long getPlaintextPasswordsCount(long companyId)
		throws PortalException {

		ActionableDynamicQuery passwordTrackerActionableDynamicQuery =
			_getPasswordTrackerActionableDynamicQuery(companyId);
		ActionableDynamicQuery userActionableDynamicQuery =
			_getUserActionableDynamicQuery(companyId);

		return passwordTrackerActionableDynamicQuery.performCount() +
			userActionableDynamicQuery.performCount();
	}

	public void hashPlaintextPasswords(long companyId) throws PortalException {
		AtomicLong deletedPasswordTrackersCount = new AtomicLong();

		ActionableDynamicQuery passwordTrackerActionableDynamicQuery =
			_getPasswordTrackerActionableDynamicQuery(companyId);

		passwordTrackerActionableDynamicQuery.setPerformActionMethod(
			(PasswordTracker passwordTracker) -> {
				_passwordTrackerLocalService.deletePasswordTracker(
					passwordTracker);

				deletedPasswordTrackersCount.incrementAndGet();
			});

		AtomicLong hashedPasswordsCount = new AtomicLong();

		ActionableDynamicQuery userActionableDynamicQuery =
			_getUserActionableDynamicQuery(companyId);

		userActionableDynamicQuery.setPerformActionMethod(
			(User user) -> _hashPlaintextPassword(
				hashedPasswordsCount, user.getUserId()));

		try {
			passwordTrackerActionableDynamicQuery.performActions();
			userActionableDynamicQuery.performActions();
		}
		finally {
			_writeFIPSAuditEvent(
				companyId, deletedPasswordTrackersCount.get(),
				hashedPasswordsCount.get());
		}
	}

	private ActionableDynamicQuery _getPasswordTrackerActionableDynamicQuery(
		long companyId) {

		ActionableDynamicQuery actionableDynamicQuery =
			_passwordTrackerLocalService.getActionableDynamicQuery();

		actionableDynamicQuery.setAddCriteriaMethod(
			dynamicQuery -> dynamicQuery.add(
				_getPlaintextPasswordDisjunction()));
		actionableDynamicQuery.setCompanyId(companyId);

		return actionableDynamicQuery;
	}

	private String _getPlaintextPassword(User user) {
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

	private Disjunction _getPlaintextPasswordDisjunction() {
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

	private ActionableDynamicQuery _getUserActionableDynamicQuery(
		long companyId) {

		ActionableDynamicQuery actionableDynamicQuery =
			_userLocalService.getActionableDynamicQuery();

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

	private void _hashPlaintextPassword(
			AtomicLong hashedPasswordsCount, long userId)
		throws PortalException {

		User user = _userLocalService.fetchUser(userId);

		String plaintextPassword = _getPlaintextPassword(user);

		if (Validator.isBlank(plaintextPassword)) {
			return;
		}

		user.setPassword(PasswordEncryptorUtil.encrypt(plaintextPassword));
		user.setPasswordEncrypted(true);

		_userLocalService.updateUser(user);

		hashedPasswordsCount.incrementAndGet();
	}

	private void _writeFIPSAuditEvent(
		long companyId, long deletedPasswordTrackersCount,
		long hashedPasswordsCount) {

		if ((deletedPasswordTrackersCount == 0) &&
			(hashedPasswordsCount == 0)) {

			return;
		}

		FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
			"plaintext-passwords-hashed", FIPSAuditEvent.Severity.INFO);

		fipsAuditEvent.put("company-id", companyId);
		fipsAuditEvent.put(
			"deleted-password-trackers-count", deletedPasswordTrackersCount);
		fipsAuditEvent.put("hashed-passwords-count", hashedPasswordsCount);

		FIPSAuditUtil.write(fipsAuditEvent);
	}

	private static final String _PASSWORD_PREFIX_NONE =
		StringPool.OPEN_CURLY_BRACE + PasswordEncryptor.TYPE_NONE +
			StringPool.CLOSE_CURLY_BRACE;

	private final PasswordTrackerLocalService _passwordTrackerLocalService;
	private final UserLocalService _userLocalService;

}