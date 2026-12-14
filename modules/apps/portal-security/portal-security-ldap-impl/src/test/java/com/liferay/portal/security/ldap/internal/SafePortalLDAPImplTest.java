/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.ldap.internal;

import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.security.ldap.configuration.ConfigurationProvider;
import com.liferay.portal.security.ldap.configuration.SystemLDAPConfiguration;
import com.liferay.portal.security.ldap.constants.LDAPReferralModes;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.naming.Context;
import javax.naming.ldap.InitialLdapContext;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedConstruction;
import org.mockito.Mockito;

/**
 * @author Regisson Aguiar
 */
public class SafePortalLDAPImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetSafeLdapContext() {
		ConfigurationProvider<SystemLDAPConfiguration>
			systemLDAPConfigurationProvider = Mockito.mock(
				ConfigurationProvider.class);

		SystemLDAPConfiguration systemLDAPConfiguration = Mockito.mock(
			SystemLDAPConfiguration.class);

		String connectionPropertyName = RandomTestUtil.randomString();
		String connectionPropertyValue = RandomTestUtil.randomString();

		Mockito.when(
			systemLDAPConfiguration.connectionProperties()
		).thenReturn(
			new String[] {
				"java.naming.ldap.factory.socket=" +
					RandomTestUtil.randomString(),
				Context.INITIAL_CONTEXT_FACTORY + "=" +
					RandomTestUtil.randomString(),
				Context.OBJECT_FACTORIES + "=" + RandomTestUtil.randomString(),
				Context.PROVIDER_URL + "=" + RandomTestUtil.randomString(),
				connectionPropertyName + "=" + connectionPropertyValue
			}
		);

		Mockito.when(
			systemLDAPConfiguration.factoryInitial()
		).thenReturn(
			RandomTestUtil.randomString()
		);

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
			_safePortalLDAPImpl, "_systemLDAPConfigurationProvider",
			systemLDAPConfigurationProvider);

		List<Object> arguments = new ArrayList<>();
		String providerURL = "ldap://" + RandomTestUtil.randomString();

		try (MockedConstruction<InitialLdapContext> mockedConstruction =
				Mockito.mockConstruction(
					InitialLdapContext.class,
					(initialLdapContext, context) -> arguments.addAll(
						context.arguments()))) {

			_safePortalLDAPImpl.getSafeLdapContext(
				RandomTestUtil.randomLong(), providerURL,
				RandomTestUtil.randomString(), RandomTestUtil.randomString());
		}

		Map<?, ?> environment = (Map<?, ?>)arguments.get(0);

		Assert.assertFalse(
			environment.containsKey("java.naming.ldap.factory.socket"));
		Assert.assertEquals(
			"com.sun.jndi.ldap.LdapCtxFactory",
			environment.get(Context.INITIAL_CONTEXT_FACTORY));
		Assert.assertFalse(environment.containsKey(Context.OBJECT_FACTORIES));
		Assert.assertEquals(providerURL, environment.get(Context.PROVIDER_URL));
		Assert.assertEquals(
			connectionPropertyValue, environment.get(connectionPropertyName));
	}

	private final SafePortalLDAPImpl _safePortalLDAPImpl =
		new SafePortalLDAPImpl();

}