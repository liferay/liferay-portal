/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.fips.internal.osgi.commands.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.PasswordTracker;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.Authenticator;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.fips.FIPSModeValidator;
import com.liferay.portal.kernel.security.pwd.PasswordEncryptorUtil;
import com.liferay.portal.kernel.service.PasswordTrackerLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FIPSModeTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jorge García Jiménez
 */
@RunWith(Arquillian.class)
public class FIPSOSGiCommandsTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		User user = _userLocalService.getUser(TestPropsValues.getUserId());

		_password = user.getPassword();

		user.setPassword("{}");

		_userLocalService.updateUser(user);
	}

	@After
	public void tearDown() throws Exception {
		ConfigurationTestUtil.deleteConfiguration(
			_KEY_MANAGER_CONFIGURATION_PID);

		User user = _userLocalService.getUser(TestPropsValues.getUserId());

		user.setPassword(_password);

		_userLocalService.updateUser(user);
	}

	@Test
	public void testCheck() throws Exception {
		_user = UserTestUtil.addUser();

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PasswordEncryptorUtil.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM", "MD5")) {

			String password = RandomTestUtil.randomString(14);

			_userLocalService.updatePassword(
				_user.getUserId(), password, password, false, true);
		}

		try (SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"COMPANY_ENCRYPTION_ALGORITHM", "AES", false);
			SafeCloseable safeCloseable2 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"DEFAULT_ADMIN_PASSWORD", RandomTestUtil.randomString(14));
			SafeCloseable safeCloseable3 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PASSWORDS_DEFAULT_POLICY_MIN_LENGTH", 14);
			SafeCloseable safeCloseable4 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PASSWORDS_ENCRYPTION_ALGORITHM",
					"PBKDF2WithHmacSHA256/256/1300000", false);
			SafeCloseable safeCloseable5 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNEL_UTIL_VERIFY_SSL_HOSTNAME", "true", false);
			SafeCloseable safeCloseable6 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_ENCRYPTION_ALGORITHM", "AES");
			SafeCloseable safeCloseable7 = CompanyThreadLocal.lock(
				TestPropsValues.getCompanyId())) {

			String message = _check();

			Assert.assertTrue(
				message,
				message.startsWith(
					"No FIPS boot blockers were found\nThe following stored " +
						"hash formats were found:\n"));
			Assert.assertTrue(message, message.contains("\n\tMD5: "));
			Assert.assertTrue(
				message,
				message.endsWith(
					"The JVM's security providers, SecureRandom provider, " +
						"and TLS and certificate revocation properties are " +
							"checked only when FIPS mode boots"));

			_updateUser(RandomTestUtil.randomString(), false, _user);

			message = _check();

			Assert.assertTrue(
				message,
				message.startsWith(
					StringBundler.concat(
						"Company ", TestPropsValues.getCompanyId(),
						" has 1 plaintext passwords remaining to hash with ",
						"\"fips:hashPlaintextPasswords\"\nThe following ",
						"stored hash formats were found:\n")));
		}

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PASSWORDS_DEFAULT_POLICY_MIN_LENGTH", 13)) {

			String message = _check();

			Assert.assertTrue(
				message,
				message.startsWith(
					"The following FIPS boot blockers were found:"));
			Assert.assertFalse(message, message.contains("Key Encryption Key"));
			Assert.assertTrue(
				message,
				message.contains(
					StringBundler.concat(
						"Passwords: FIPS mode requires the property \"",
						PropsKeys.PASSWORDS_DEFAULT_POLICY_MIN_LENGTH,
						"\" to be at least 14")));
			Assert.assertTrue(
				message,
				message.endsWith(
					"The JVM's security providers, SecureRandom provider, " +
						"and TLS and certificate revocation properties are " +
							"checked only when FIPS mode boots"));
		}

		ConfigurationTestUtil.saveConfiguration(
			_KEY_MANAGER_CONFIGURATION_PID,
			HashMapDictionaryBuilder.<String, Object>put(
				"companyKEKIdentifier", RandomTestUtil.randomString()
			).build());

		String message = _check();

		Assert.assertTrue(
			message,
			message.contains(
				StringBundler.concat(
					"Key Encryption Key: Unable to reach the key encryption ",
					"key for company ", TestPropsValues.getCompanyId(), ": ")));
	}

	@Test
	public void testHashPlaintextPasswords() throws Exception {
		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PasswordEncryptorUtil.class,
					"_PASSWORDS_ENCRYPTION_ALGORITHM",
					"PBKDF2WITHHMACSHA256/256/1300000");
			SafeCloseable safeCloseable = CompanyThreadLocal.lock(
				TestPropsValues.getCompanyId())) {

			_testHashPlaintextPasswords();
		}
	}

	private PasswordTracker _addPasswordTracker(String password, User user) {
		PasswordTracker passwordTracker =
			_passwordTrackerLocalService.createPasswordTracker(
				RandomTestUtil.nextLong());

		passwordTracker.setCompanyId(user.getCompanyId());
		passwordTracker.setUserId(user.getUserId());
		passwordTracker.setCreateDate(new Date());
		passwordTracker.setPassword(password);

		return _passwordTrackerLocalService.addPasswordTracker(passwordTracker);
	}

	private User _addUser(String password, boolean passwordEncrypted)
		throws Exception {

		User user = UserTestUtil.addUser();

		_users.add(user);

		return _updateUser(password, passwordEncrypted, user);
	}

	private void _assertPassword(String password, User user) throws Exception {
		user = _userLocalService.getUser(user.getUserId());

		Assert.assertFalse(StringUtil.startsWith(user.getPassword(), "{NONE}"));
		Assert.assertTrue(user.isPasswordEncrypted());
		Assert.assertEquals(
			Authenticator.SUCCESS,
			_userLocalService.authenticateByUserId(
				user.getCompanyId(), user.getUserId(), password,
				Collections.emptyMap(), Collections.emptyMap(), null));
	}

	private void _assertPasswordRehash(User user) throws Exception {
		List<JSONObject> jsonObjects = ListUtil.filter(
			FIPSModeTestUtil.getAuditLogJSONObjects(),
			jsonObject -> {
				if (!Objects.equals(
						jsonObject.getString("event-type"),
						"password-rehash")) {

					return false;
				}

				JSONObject fieldsJSONObject = jsonObject.getJSONObject(
					"fields");

				return Objects.equals(
					fieldsJSONObject.getString("user-id"),
					String.valueOf(user.getUserId()));
			});

		JSONObject jsonObject = jsonObjects.get(0);

		JSONObject fieldsJSONObject = jsonObject.getJSONObject("fields");

		Assert.assertEquals(
			"NONE", fieldsJSONObject.getString("from-algorithm"));
		Assert.assertEquals(
			"PBKDF2WithHmacSHA256/256/1300000",
			fieldsJSONObject.getString("to-algorithm"));

		Assert.assertEquals(jsonObjects.toString(), 1, jsonObjects.size());
	}

	private void _assertUnchangedPassword(User user) throws Exception {
		User updatedUser = _userLocalService.getUser(user.getUserId());

		Assert.assertEquals(user.getPassword(), updatedUser.getPassword());
		Assert.assertEquals(
			user.isPasswordEncrypted(), updatedUser.isPasswordEncrypted());
	}

	private String _check() {
		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				FIPSModeValidator.class.getName(), LoggerTestUtil.OFF)) {

			return ReflectionTestUtil.invoke(
				_fipsOSGiCommands, "check", new Class<?>[0]);
		}
	}

	private String _hashPlaintextPasswords() {
		return ReflectionTestUtil.invoke(
			_fipsOSGiCommands, "hashPlaintextPasswords", new Class<?>[0]);
	}

	private void _testHashPlaintextPasswords() throws Exception {
		String password1 = RandomTestUtil.randomString();

		User user1 = _addUser(password1, false);

		PasswordTracker passwordTracker = _addPasswordTracker(
			"{NONE}" + RandomTestUtil.randomString(), user1);

		String password2 = RandomTestUtil.randomString();

		User user2 = _addUser("{NONE}" + password2, true);

		String password3 = RandomTestUtil.randomString();

		User user3 = _addUser(password3, true);

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PASSWORDS_ENCRYPTION_ALGORITHM", "NONE", false)) {

			Assert.assertEquals(
				"Algorithm \"NONE\" is not allowed in FIPS mode",
				_hashPlaintextPasswords());
		}

		User guestUser = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		List<JSONObject> jsonObjects =
			FIPSModeTestUtil.getAuditLogFieldsJSONObjects(
				TestPropsValues.getCompanyId(), "plaintext-passwords-hashed");

		int size = jsonObjects.size();

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PASSWORDS_ENCRYPTION_ALGORITHM",
					"PBKDF2WithHmacSHA256/256/1300000", false)) {

			Assert.assertEquals(
				StringBundler.concat(
					"Company ", TestPropsValues.getCompanyId(),
					" has 0 plaintext passwords remaining"),
				_hashPlaintextPasswords());
		}

		Assert.assertNull(
			_passwordTrackerLocalService.fetchPasswordTracker(
				passwordTracker.getPasswordTrackerId()));

		_assertPassword(password1, user1);
		_assertPassword(password2, user2);
		_assertUnchangedPassword(user3);

		user1 = _updateUser(StringPool.BLANK, false, user1);
		user2 = _updateUser("{NONE}", true, user2);

		try (SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PASSWORDS_ENCRYPTION_ALGORITHM",
					"PBKDF2WithHmacSHA256/256/1300000", false);
			SafeCloseable safeCloseable2 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"PASSWORDS_ENCRYPTION_ALGORITHM_LEGACY", "NONE")) {

			Assert.assertEquals(
				StringBundler.concat(
					"Company ", TestPropsValues.getCompanyId(),
					" has 0 plaintext passwords remaining"),
				_hashPlaintextPasswords());
		}

		_assertPassword(password3, user3);
		_assertUnchangedPassword(guestUser);
		_assertUnchangedPassword(user1);
		_assertUnchangedPassword(user2);

		_assertPasswordRehash(user1);
		_assertPasswordRehash(user2);
		_assertPasswordRehash(user3);

		jsonObjects = FIPSModeTestUtil.getAuditLogFieldsJSONObjects(
			TestPropsValues.getCompanyId(), "plaintext-passwords-hashed");

		JSONObject jsonObject = jsonObjects.get(size);

		Assert.assertEquals(
			1, jsonObject.getLong("deleted-password-trackers-count"));
		Assert.assertEquals(2, jsonObject.getLong("hashed-passwords-count"));

		jsonObject = jsonObjects.get(size + 1);

		Assert.assertEquals(
			0, jsonObject.getLong("deleted-password-trackers-count"));
		Assert.assertEquals(1, jsonObject.getLong("hashed-passwords-count"));

		Assert.assertEquals(
			jsonObjects.toString(), size + 2, jsonObjects.size());
	}

	private User _updateUser(
			String password, boolean passwordEncrypted, User user)
		throws Exception {

		user = _userLocalService.getUser(user.getUserId());

		user.setPassword(password);
		user.setPasswordEncrypted(passwordEncrypted);

		return _userLocalService.updateUser(user);
	}

	private static final String _KEY_MANAGER_CONFIGURATION_PID =
		"com.liferay.portal.security.key.internal.profile.configuration." +
			"KeyManagerConfiguration";

	@Inject(
		filter = "component.name=com.liferay.portal.security.fips.internal.osgi.commands.FIPSOSGiCommands",
		type = Inject.NoType.class
	)
	private Object _fipsOSGiCommands;

	private String _password;

	@Inject
	private PasswordTrackerLocalService _passwordTrackerLocalService;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

	@DeleteAfterTestRun
	private final List<User> _users = new ArrayList<>();

}