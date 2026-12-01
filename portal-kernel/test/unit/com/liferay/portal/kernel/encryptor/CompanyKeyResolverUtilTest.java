/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.encryptor;

import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.orm.ORMException;
import com.liferay.portal.kernel.exception.CompanyKeyException;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.CompanyInfo;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.security.fips.FIPSApplicationStateMachineUtil;
import com.liferay.portal.kernel.service.persistence.CompanyInfoPersistence;
import com.liferay.portal.kernel.service.persistence.CompanyInfoUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;

import java.security.Key;

import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Christopher Kian
 */
public class CompanyKeyResolverUtilTest {

	@Test
	public void testGenerateKey() throws Exception {
		Encryptor encryptor = Mockito.mock(Encryptor.class);
		Key key = Mockito.mock(Key.class);

		Mockito.when(
			encryptor.generateKey()
		).thenReturn(
			key
		);

		String keyString = RandomTestUtil.randomString();

		Mockito.when(
			encryptor.serializeKey(key)
		).thenReturn(
			keyString
		);

		try (AutoCloseable autoCloseable1 = _setCompanyKeyResolver(null);
			AutoCloseable autoCloseable2 = _setEncryptor(encryptor)) {

			Assert.assertEquals(
				keyString,
				CompanyKeyResolverUtil.generateKey(
					_COMPANY_ID, RandomTestUtil.randomString()));
			Assert.assertEquals(
				keyString,
				CompanyKeyResolverUtil.generateKey(_COMPANY_ID, null));

			try {
				CompanyKeyResolverUtil.generateKey(
					_COMPANY_ID,
					_WRAPPED_KEY_PREFIX + RandomTestUtil.randomString());

				Assert.fail();
			}
			catch (CompanyKeyException companyKeyException) {
				String message = companyKeyException.getMessage();

				Assert.assertTrue(
					message.contains(String.valueOf(_COMPANY_ID)));
			}

			try (SafeCloseable safeCloseable =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"FIPS_ENABLED", true)) {

				String fipsKeyString = CompanyKeyResolverUtil.generateKey(
					_COMPANY_ID, null);

				Assert.assertEquals(
					_FIPS_KEY_PREFIX + keyString + "}", fipsKeyString);
				Assert.assertTrue(_isFIPSKey(fipsKeyString));
				Assert.assertFalse(
					CompanyKeyResolverUtil.isWrappedKey(fipsKeyString));
			}
		}

		CompanyKeyResolver companyKeyResolver = Mockito.mock(
			CompanyKeyResolver.class);

		Mockito.when(
			companyKeyResolver.isEnabled(_COMPANY_ID)
		).thenReturn(
			true
		);

		keyString = _WRAPPED_KEY_PREFIX + RandomTestUtil.randomString();

		Mockito.when(
			companyKeyResolver.wrapKey(_COMPANY_ID, key)
		).thenReturn(
			keyString
		);

		try (AutoCloseable autoCloseable1 = _setCompanyKeyResolver(
				companyKeyResolver);
			AutoCloseable autoCloseable2 = _setEncryptor(encryptor)) {

			Assert.assertEquals(
				keyString,
				CompanyKeyResolverUtil.generateKey(
					_COMPANY_ID,
					_WRAPPED_KEY_PREFIX + RandomTestUtil.randomString()));
		}
	}

	@Test
	public void testIsFIPSKey() {
		Assert.assertFalse(_isFIPSKey(RandomTestUtil.randomString()));
		Assert.assertFalse(
			_isFIPSKey(_FIPS_KEY_PREFIX + RandomTestUtil.randomString()));
		Assert.assertTrue(
			_isFIPSKey(_FIPS_KEY_PREFIX + RandomTestUtil.randomString() + "}"));
		Assert.assertFalse(
			_isFIPSKey(_WRAPPED_KEY_PREFIX + RandomTestUtil.randomString()));
		Assert.assertFalse(_isFIPSKey(null));
	}

	@Test
	public void testIsWrappedKey() {
		Assert.assertFalse(
			CompanyKeyResolverUtil.isWrappedKey(RandomTestUtil.randomString()));
		Assert.assertFalse(
			CompanyKeyResolverUtil.isWrappedKey(
				_FIPS_KEY_PREFIX + RandomTestUtil.randomString() + "}"));
		Assert.assertTrue(
			CompanyKeyResolverUtil.isWrappedKey(
				_FIPS_KEY_PREFIX + _WRAPPED_KEY_PREFIX + "}"));
		Assert.assertTrue(
			CompanyKeyResolverUtil.isWrappedKey(_WRAPPED_KEY_PREFIX));
		Assert.assertFalse(CompanyKeyResolverUtil.isWrappedKey(null));
	}

	@Test
	public void testRotateKey() throws Exception {
		Encryptor encryptor = Mockito.mock(Encryptor.class);
		Key key = Mockito.mock(Key.class);

		Mockito.when(
			encryptor.generateKey()
		).thenReturn(
			key
		);

		String keyString = RandomTestUtil.randomString();

		Mockito.when(
			encryptor.serializeKey(key)
		).thenReturn(
			keyString
		);

		try (AutoCloseable autoCloseable1 = _setCompanyKeyResolver(null);
			AutoCloseable autoCloseable2 = _setEncryptor(encryptor);
			MockedStatic<FIPSApplicationStateMachineUtil>
				fipsApplicationStateMachineUtilMockedStatic =
					Mockito.mockStatic(FIPSApplicationStateMachineUtil.class);
			SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			Assert.assertNull(
				_rotateKey(
					null,
					_FIPS_KEY_PREFIX + RandomTestUtil.randomString() + "}",
					null, RandomTestUtil.randomString()));

			try (SafeCloseable safeCloseable2 =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"FIPS_ENABLED", false)) {

				Assert.assertNull(
					_rotateKey(
						null, RandomTestUtil.randomString(), null,
						RandomTestUtil.randomString()));
			}

			CompanyInfo companyInfo = Mockito.mock(CompanyInfo.class);

			LogEntry logEntry = _rotateKey(
				companyInfo, RandomTestUtil.randomString(), null,
				RandomTestUtil.randomString());

			Assert.assertEquals(
				"Rotated the key for company " + _COMPANY_ID,
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.INFO, logEntry.getPriority());

			Mockito.verify(
				companyInfo
			).setKey(
				_FIPS_KEY_PREFIX + keyString + "}"
			);

			ORMException ormException = new ORMException();

			logEntry = _rotateKey(
				companyInfo, RandomTestUtil.randomString(), ormException,
				RandomTestUtil.randomString());

			Assert.assertEquals(LoggerTestUtil.ERROR, logEntry.getPriority());
			Assert.assertSame(ormException, logEntry.getThrowable());

			logEntry = _rotateKey(
				companyInfo,
				_WRAPPED_KEY_PREFIX + RandomTestUtil.randomString(), null,
				RandomTestUtil.randomString());

			Assert.assertEquals(LoggerTestUtil.ERROR, logEntry.getPriority());

			Throwable throwable = logEntry.getThrowable();

			Assert.assertEquals(
				CompanyKeyException.class, throwable.getClass());

			fipsApplicationStateMachineUtilMockedStatic.verifyNoInteractions();

			logEntry = _rotateKey(
				companyInfo, RandomTestUtil.randomString(), ormException,
				PropsValues.COMPANY_DEFAULT_WEB_ID);

			Assert.assertSame(ormException, logEntry.getThrowable());

			ArgumentCaptor<Throwable> argumentCaptor = ArgumentCaptor.forClass(
				Throwable.class);

			fipsApplicationStateMachineUtilMockedStatic.verify(
				() -> FIPSApplicationStateMachineUtil.error(
					Mockito.eq("Default company key rotation"),
					argumentCaptor.capture()));

			throwable = argumentCaptor.getValue();

			Assert.assertSame(ormException, throwable.getCause());
		}
	}

	@Test
	public void testUnwrapKey() throws Exception {
		Encryptor encryptor = Mockito.mock(Encryptor.class);
		Key key = Mockito.mock(Key.class);
		String keyString = RandomTestUtil.randomString();

		Mockito.when(
			encryptor.deserializeKey(keyString)
		).thenReturn(
			key
		);

		try (AutoCloseable autoCloseable1 = _setCompanyKeyResolver(null);
			AutoCloseable autoCloseable2 = _setEncryptor(encryptor)) {

			Assert.assertSame(
				key,
				CompanyKeyResolverUtil.unwrapKey(
					_COMPANY_ID, _FIPS_KEY_PREFIX + keyString + "}"));
			Assert.assertSame(
				key, CompanyKeyResolverUtil.unwrapKey(_COMPANY_ID, keyString));
		}

		keyString = _WRAPPED_KEY_PREFIX + RandomTestUtil.randomString();

		try (AutoCloseable autoCloseable = _setCompanyKeyResolver(null)) {
			CompanyKeyResolverUtil.unwrapKey(_COMPANY_ID, keyString);

			Assert.fail();
		}
		catch (CompanyKeyException companyKeyException) {
		}

		CompanyKeyResolver companyKeyResolver = Mockito.mock(
			CompanyKeyResolver.class);

		Mockito.when(
			companyKeyResolver.unwrapKey(_COMPANY_ID, keyString)
		).thenReturn(
			key
		);

		try (AutoCloseable autoCloseable = _setCompanyKeyResolver(
				companyKeyResolver)) {

			Assert.assertSame(
				key,
				CompanyKeyResolverUtil.unwrapKey(
					_COMPANY_ID, _FIPS_KEY_PREFIX + keyString + "}"));
			Assert.assertSame(
				key, CompanyKeyResolverUtil.unwrapKey(_COMPANY_ID, keyString));
		}

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			for (String legacyKeyString :
					new String[] {RandomTestUtil.randomString(), keyString}) {

				try {
					CompanyKeyResolverUtil.unwrapKey(
						_COMPANY_ID, legacyKeyString);

					Assert.fail();
				}
				catch (CompanyKeyException companyKeyException) {
					String message = companyKeyException.getMessage();

					Assert.assertTrue(
						message.contains(String.valueOf(_COMPANY_ID)));
				}
			}
		}
	}

	@Test
	public void testWrapKey() throws Exception {
		Encryptor encryptor = Mockito.mock(Encryptor.class);
		Key key = Mockito.mock(Key.class);
		String keyString = RandomTestUtil.randomString();

		Mockito.when(
			encryptor.serializeKey(key)
		).thenReturn(
			keyString
		);

		try (AutoCloseable autoCloseable1 = _setCompanyKeyResolver(null);
			AutoCloseable autoCloseable2 = _setEncryptor(encryptor)) {

			Assert.assertEquals(keyString, _wrapKey(_COMPANY_ID, key));
		}

		CompanyKeyResolver companyKeyResolver = Mockito.mock(
			CompanyKeyResolver.class);

		Mockito.when(
			companyKeyResolver.isEnabled(_COMPANY_ID)
		).thenReturn(
			false
		);

		try (AutoCloseable autoCloseable1 = _setCompanyKeyResolver(
				companyKeyResolver);
			AutoCloseable autoCloseable2 = _setEncryptor(encryptor)) {

			try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
					CompanyKeyResolverUtil.class.getName(),
					LoggerTestUtil.WARN)) {

				Assert.assertEquals(keyString, _wrapKey(_COMPANY_ID, key));

				List<LogEntry> logEntries = logCapture.getLogEntries();

				Assert.assertEquals(
					logEntries.toString(), 0, logEntries.size());
			}

			try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
					CompanyKeyResolverUtil.class.getName(),
					LoggerTestUtil.WARN);
				SafeCloseable safeCloseable =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"FIPS_ENABLED", true)) {

				Assert.assertEquals(keyString, _wrapKey(_COMPANY_ID, key));

				List<LogEntry> logEntries = logCapture.getLogEntries();

				LogEntry logEntry = logEntries.get(0);

				Assert.assertEquals(
					StringBundler.concat(
						"The company key is stored in plaintext in FIPS mode ",
						"because the KEK identifier is not configured for ",
						"company ", _COMPANY_ID),
					logEntry.getMessage());

				Assert.assertEquals(
					logEntries.toString(), 1, logEntries.size());
			}
		}

		keyString = _WRAPPED_KEY_PREFIX + RandomTestUtil.randomString();

		Mockito.when(
			companyKeyResolver.isEnabled(_COMPANY_ID)
		).thenReturn(
			true
		);

		Mockito.when(
			companyKeyResolver.wrapKey(_COMPANY_ID, key)
		).thenReturn(
			keyString
		);

		try (AutoCloseable autoCloseable = _setCompanyKeyResolver(
				companyKeyResolver)) {

			Assert.assertEquals(keyString, _wrapKey(_COMPANY_ID, key));
		}
	}

	private boolean _isFIPSKey(String keyString) {
		return ReflectionTestUtil.invoke(
			CompanyKeyResolverUtil.class, "_isFIPSKey",
			new Class<?>[] {String.class}, keyString);
	}

	private LogEntry _rotateKey(
			CompanyInfo companyInfo, String keyString, Throwable throwable,
			String webId)
		throws Exception {

		Company company = Mockito.mock(Company.class);

		Mockito.when(
			company.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			company.getKey()
		).thenReturn(
			keyString
		);

		Mockito.when(
			company.getWebId()
		).thenReturn(
			webId
		);

		CompanyInfoPersistence companyInfoPersistence = Mockito.mock(
			CompanyInfoPersistence.class);

		Mockito.when(
			companyInfoPersistence.fetchByCompanyId(_COMPANY_ID, false)
		).thenReturn(
			companyInfo
		);

		if (throwable != null) {
			Mockito.when(
				companyInfoPersistence.update(companyInfo)
			).thenThrow(
				throwable
			);
		}

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					CompanyInfoUtil.class, "_persistence",
					companyInfoPersistence);
			LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				CompanyKeyResolverUtil.class.getName(), LoggerTestUtil.INFO)) {

			CompanyKeyResolverUtil.rotateKey(company);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertTrue(logEntries.size() <= 1);

			if (logEntries.isEmpty()) {
				return null;
			}

			return logEntries.get(0);
		}
	}

	private AutoCloseable _setCompanyKeyResolver(
		CompanyKeyResolver companyKeyResolver) {

		Snapshot<CompanyKeyResolver> snapshot = Mockito.mock(Snapshot.class);

		Mockito.when(
			snapshot.get()
		).thenReturn(
			companyKeyResolver
		);

		return ReflectionTestUtil.setFieldValueWithAutoCloseable(
			CompanyKeyResolverUtil.class, "_companyKeyResolverSnapshot",
			snapshot);
	}

	private AutoCloseable _setEncryptor(Encryptor encryptor) {
		Snapshot<Encryptor> snapshot = Mockito.mock(Snapshot.class);

		Mockito.when(
			snapshot.get()
		).thenReturn(
			encryptor
		);

		return ReflectionTestUtil.setFieldValueWithAutoCloseable(
			EncryptorUtil.class, "_encryptorSnapshot", snapshot);
	}

	private String _wrapKey(long companyId, Key key) {
		return ReflectionTestUtil.invoke(
			CompanyKeyResolverUtil.class, "_wrapKey",
			new Class<?>[] {long.class, Key.class}, companyId, key);
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _FIPS_KEY_PREFIX = "${fipsKey:";

	private static final String _WRAPPED_KEY_PREFIX = "${wrappedKey:";

}