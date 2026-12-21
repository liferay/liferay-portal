/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.fips.internal.osgi.commands;

import com.liferay.osgi.util.osgi.commands.OSGiCommands;
import com.liferay.petra.sql.dsl.DSLFunctionFactoryUtil;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.ActionableDynamicQuery;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.PasswordTracker;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserConstants;
import com.liferay.portal.kernel.model.UserTable;
import com.liferay.portal.kernel.security.fips.FIPSAuditEvent;
import com.liferay.portal.kernel.security.fips.FIPSAuditEventFactory;
import com.liferay.portal.kernel.security.fips.FIPSAuditUtil;
import com.liferay.portal.kernel.security.fips.FIPSModeValidationException;
import com.liferay.portal.kernel.security.fips.FIPSModeValidator;
import com.liferay.portal.kernel.security.pwd.PasswordEncryptor;
import com.liferay.portal.kernel.security.pwd.PasswordEncryptorUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.PasswordTrackerLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.fips.internal.security.pwd.FIPSPasswordUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import org.apache.felix.service.command.Descriptor;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Jorge García Jiménez
 */
@Component(
	property = {
		"osgi.command.function=check",
		"osgi.command.function=hashPlaintextPasswords",
		"osgi.command.scope=fips"
	},
	service = OSGiCommands.class
)
public class FIPSOSGiCommands implements OSGiCommands {

	@Descriptor("List FIPS boot blockers and stored hash formats")
	public String check() throws Exception {
		StringBundler sb = new StringBundler();

		sb.append(_getBootBlockers());

		Map<String, Integer> passwordHashCounts = _getPasswordHashCounts();

		if (!passwordHashCounts.isEmpty()) {
			sb.append("The following stored hash formats were found:\n");

			for (Map.Entry<String, Integer> entry :
					passwordHashCounts.entrySet()) {

				sb.append(StringPool.TAB);
				sb.append(entry.getKey());
				sb.append(": ");
				sb.append(entry.getValue());
				sb.append(StringPool.NEW_LINE);
			}

			sb.append("In FIPS mode, users whose hash is not PBKDF2 with an ");
			sb.append("HMAC over SHA are refused at sign in and sent a reset ");
			sb.append("link, and the others are rehashed at sign in when ");
			sb.append("their algorithm differs from the configured one\n");
		}

		sb.append("The JVM's security providers, SecureRandom provider, and ");
		sb.append("TLS and certificate revocation properties are checked ");
		sb.append("only when FIPS mode boots");

		return sb.toString();
	}

	@Descriptor("Hash plaintext passwords with the configured algorithm")
	public String hashPlaintextPasswords() throws PortalException {
		try {
			FIPSModeValidator.validatePasswordsEncryptionAlgorithm(
				PropsUtil.get(PropsKeys.PASSWORDS_ENCRYPTION_ALGORITHM));
		}
		catch (SecurityException securityException) {
			return securityException.getMessage();
		}

		List<String> messages = new ArrayList<>();

		_companyLocalService.forEachCompanyId(
			companyId -> {
				try {
					_hashPlaintextPasswords(companyId);
				}
				catch (Exception exception) {
					_log.error(exception);
				}

				messages.add(
					StringBundler.concat(
						"Company ", companyId, " has ",
						FIPSPasswordUtil.getPlaintextPasswordsCount(companyId),
						" plaintext passwords remaining"));
			});

		return StringUtil.merge(messages, StringPool.NEW_LINE);
	}

	private String _getBootBlockers() throws Exception {
		StringBundler sb = new StringBundler();

		try {
			FIPSModeValidator.validatePortalConfiguration();
		}
		catch (FIPSModeValidationException fipsModeValidationException) {
			sb.append(fipsModeValidationException.getMessage());
			sb.append(StringPool.NEW_LINE);
		}

		_companyLocalService.forEachCompanyId(
			companyId -> {
				long plaintextPasswordsCount =
					FIPSPasswordUtil.getPlaintextPasswordsCount(companyId);

				if (plaintextPasswordsCount > 0) {
					sb.append("Company ");
					sb.append(companyId);
					sb.append(" has ");
					sb.append(plaintextPasswordsCount);
					sb.append(" plaintext passwords remaining to hash with ");
					sb.append("\"fips:hashPlaintextPasswords\"\n");
				}
			});

		if (sb.index() == 0) {
			return "No FIPS boot blockers were found\n";
		}

		return sb.toString();
	}

	private int _getCount(Predicate predicate) {
		return _userLocalService.dslQueryCount(
			DSLQueryFactoryUtil.count(
			).from(
				UserTable.INSTANCE
			).where(
				predicate
			));
	}

	private Map<String, Integer> _getPasswordHashCounts() {
		Map<String, Integer> passwordHashCounts = new LinkedHashMap<>();

		_companyLocalService.forEachCompanyId(
			companyId -> {
				Predicate predicate = UserTable.INSTANCE.companyId.eq(
					companyId
				).and(
					UserTable.INSTANCE.type.neq(UserConstants.TYPE_GUEST)
				);

				Predicate hashedPredicate = predicate.and(
					UserTable.INSTANCE.passwordEncrypted.eq(true)
				).and(
					UserTable.INSTANCE.password.like("_%")
				);

				int otherPrefixCount = _getCount(
					hashedPredicate.and(
						UserTable.INSTANCE.password.like("{%")));

				for (String algorithm : _ALGORITHMS) {
					int count = _getCount(
						hashedPredicate.and(
							DSLFunctionFactoryUtil.lower(
								UserTable.INSTANCE.password
							).like(
								StringBundler.concat(
									"{", StringUtil.toLowerCase(algorithm),
									"}%")
							)));

					passwordHashCounts.merge(algorithm, count, Integer::sum);

					otherPrefixCount -= count;
				}

				passwordHashCounts.merge(
					"Another Prefix", otherPrefixCount, Integer::sum);
				passwordHashCounts.merge(
					"No Prefix",
					_getCount(
						hashedPredicate.and(
							UserTable.INSTANCE.password.notLike("{%"))),
					Integer::sum);
				passwordHashCounts.merge(
					"Not Hashed",
					_getCount(
						predicate.and(
							UserTable.INSTANCE.passwordEncrypted.eq(false))),
					Integer::sum);
			});

		Collection<Integer> values = passwordHashCounts.values();

		values.removeIf(count -> count == 0);

		return passwordHashCounts;
	}

	private void _hashPlaintextPassword(
			AtomicLong hashedPasswordsCount, long userId)
		throws PortalException {

		User user = _userLocalService.fetchUser(userId);

		String plaintextPassword = FIPSPasswordUtil.getPlaintextPassword(user);

		if (Validator.isBlank(plaintextPassword)) {
			return;
		}

		user.setPassword(PasswordEncryptorUtil.encrypt(plaintextPassword));
		user.setPasswordEncrypted(true);

		_userLocalService.updateUser(user);

		hashedPasswordsCount.incrementAndGet();

		FIPSAuditUtil.write(
			FIPSAuditEventFactory.createPasswordRehash(
				PasswordEncryptor.TYPE_NONE,
				PropsUtil.get(PropsKeys.PASSWORDS_ENCRYPTION_ALGORITHM),
				String.valueOf(userId)));
	}

	private void _hashPlaintextPasswords(long companyId)
		throws PortalException {

		ActionableDynamicQuery passwordTrackerActionableDynamicQuery =
			_passwordTrackerLocalService.getActionableDynamicQuery();

		FIPSPasswordUtil.addPasswordTrackerActionableDynamicQueryCriteria(
			passwordTrackerActionableDynamicQuery);

		passwordTrackerActionableDynamicQuery.setCompanyId(companyId);

		AtomicLong deletedPasswordTrackersCount = new AtomicLong();

		passwordTrackerActionableDynamicQuery.setPerformActionMethod(
			(PasswordTracker passwordTracker) -> {
				_passwordTrackerLocalService.deletePasswordTracker(
					passwordTracker);

				deletedPasswordTrackersCount.incrementAndGet();
			});

		ActionableDynamicQuery userActionableDynamicQuery =
			_userLocalService.getActionableDynamicQuery();

		FIPSPasswordUtil.addUserActionableDynamicQueryCriteria(
			userActionableDynamicQuery);

		userActionableDynamicQuery.setCompanyId(companyId);

		AtomicLong hashedPasswordsCount = new AtomicLong();

		userActionableDynamicQuery.setPerformActionMethod(
			(User user) -> _hashPlaintextPassword(
				hashedPasswordsCount, user.getUserId()));

		try {
			userActionableDynamicQuery.performActions();

			passwordTrackerActionableDynamicQuery.performActions();
		}
		finally {
			_writeFIPSAuditEvent(
				companyId, deletedPasswordTrackersCount.get(),
				hashedPasswordsCount.get());
		}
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

	private static final String[] _ALGORITHMS = {
		PasswordEncryptor.TYPE_BCRYPT, PasswordEncryptor.TYPE_MD2,
		PasswordEncryptor.TYPE_MD5, PasswordEncryptor.TYPE_NONE,
		"PBKDF2WITHHMACSHA1", "PBKDF2WITHHMACSHA256", "PBKDF2WITHHMACSHA384",
		"PBKDF2WITHHMACSHA512", PasswordEncryptor.TYPE_SHA,
		PasswordEncryptor.TYPE_SHA_256, PasswordEncryptor.TYPE_SHA_384,
		PasswordEncryptor.TYPE_SSHA, PasswordEncryptor.TYPE_UFC_CRYPT
	};

	private static final Log _log = LogFactoryUtil.getLog(
		FIPSOSGiCommands.class);

	@Reference
	private CompanyLocalService _companyLocalService;

	@Reference
	private PasswordTrackerLocalService _passwordTrackerLocalService;

	@Reference
	private UserLocalService _userLocalService;

}