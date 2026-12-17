/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.ldap.internal.authenticator;

import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.lang.ThreadContextClassLoaderUtil;
import com.liferay.portal.kernel.security.auth.Authenticator;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.security.ldap.authenticator.configuration.LDAPAuthConfiguration;
import com.liferay.portal.security.ldap.configuration.ConfigurationProvider;
import com.liferay.portal.security.ldap.configuration.SystemLDAPConfiguration;
import com.liferay.portal.security.ldap.constants.LDAPConstants;
import com.liferay.portal.security.ldap.constants.LDAPReferralModes;
import com.liferay.portal.security.ldap.exportimport.configuration.LDAPImportConfiguration;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.net.URL;
import java.net.URLClassLoader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Hashtable;
import java.util.List;

import javax.naming.directory.Attributes;
import javax.naming.ldap.InitialLdapContext;
import javax.naming.ldap.LdapContext;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedConstruction;
import org.mockito.Mockito;

/**
 * @author Manuele Castro
 */
public class LDAPAuthTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testAuthenticate() throws Exception {
		ConfigurationProvider<LDAPAuthConfiguration>
			ldapAuthConfigurationProvider = Mockito.mock(
				ConfigurationProvider.class);

		LDAPAuthConfiguration ldapAuthConfiguration = Mockito.mock(
			LDAPAuthConfiguration.class);

		Mockito.when(
			ldapAuthConfiguration.method()
		).thenReturn(
			LDAPConstants.AUTH_METHOD_BIND
		);

		Mockito.when(
			ldapAuthConfigurationProvider.getConfiguration(Mockito.anyLong())
		).thenReturn(
			ldapAuthConfiguration
		);

		ReflectionTestUtil.setFieldValue(
			_ldapAuth, "_ldapAuthConfigurationProvider",
			ldapAuthConfigurationProvider);

		ConfigurationProvider<SystemLDAPConfiguration>
			systemLDAPConfigurationProvider = Mockito.mock(
				ConfigurationProvider.class);

		SystemLDAPConfiguration systemLDAPConfiguration = Mockito.mock(
			SystemLDAPConfiguration.class);

		Mockito.when(
			systemLDAPConfiguration.referral()
		).thenReturn(
			LDAPReferralModes.IGNORE
		);

		Mockito.when(
			systemLDAPConfigurationProvider.getConfiguration(Mockito.anyLong())
		).thenReturn(
			systemLDAPConfiguration
		);

		ReflectionTestUtil.setFieldValue(
			_ldapAuth, "_systemLDAPConfigurationProvider",
			systemLDAPConfigurationProvider);

		LdapContext ldapContext = Mockito.mock(LdapContext.class);

		Mockito.doReturn(
			new Hashtable<>()
		).when(
			ldapContext
		).getEnvironment();

		List<ClassLoader> classLoaders = new ArrayList<>();

		try (MockedConstruction<InitialLdapContext> mockedConstruction =
				Mockito.mockConstruction(
					InitialLdapContext.class,
					(initialLdapContext, context) -> {
						Thread thread = Thread.currentThread();

						classLoaders.add(thread.getContextClassLoader());
					});
			SafeCloseable safeCloseable = ThreadContextClassLoaderUtil.swap(
				new URLClassLoader(new URL[0], null))) {

			ReflectionTestUtil.invoke(
				_ldapAuth, "_authenticate",
				new Class<?>[] {
					LdapContext.class, long.class, Attributes.class,
					String.class, String.class
				},
				ldapContext, RandomTestUtil.randomLong(), null,
				RandomTestUtil.randomString(), RandomTestUtil.randomString());
		}

		Assert.assertEquals(
			Collections.singletonList(LDAPAuth.class.getClassLoader()),
			classLoaders);
	}

	@Test
	public void testGetAuthenticatedResult() {
		ConfigurationProvider<LDAPImportConfiguration>
			ldapImportConfigurationProvider = Mockito.mock(
				ConfigurationProvider.class);

		LDAPImportConfiguration ldapImportConfiguration = Mockito.mock(
			LDAPImportConfiguration.class);

		Mockito.when(
			ldapImportConfigurationProvider.getConfiguration(Mockito.anyLong())
		).thenReturn(
			ldapImportConfiguration
		);

		ReflectionTestUtil.setFieldValue(
			_ldapAuth, "_ldapImportConfigurationProvider",
			ldapImportConfigurationProvider);

		String password = RandomTestUtil.randomString(13);

		Assert.assertEquals(
			Authenticator.SKIP_LIFERAY_CHECK,
			_getAuthenticatedResult(password));

		Mockito.when(
			ldapImportConfiguration.importUserPasswordEnabled()
		).thenReturn(
			true
		);

		Assert.assertEquals(
			Authenticator.SUCCESS, _getAuthenticatedResult(password));

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			Assert.assertEquals(
				Authenticator.SUCCESS,
				_getAuthenticatedResult(RandomTestUtil.randomString(14)));
			Assert.assertEquals(
				Authenticator.SKIP_LIFERAY_CHECK,
				_getAuthenticatedResult(password));
		}
	}

	private int _getAuthenticatedResult(String password) {
		return ReflectionTestUtil.invoke(
			_ldapAuth, "_getAuthenticatedResult",
			new Class<?>[] {long.class, String.class},
			RandomTestUtil.randomLong(), password);
	}

	private static final LDAPAuth _ldapAuth = new LDAPAuth();

}