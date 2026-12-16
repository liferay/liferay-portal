/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.sso.facebook.connect.internal;

import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.settings.CompanyServiceSettingsLocator;
import com.liferay.portal.kernel.settings.SettingsLocator;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.security.key.KeyReference;
import com.liferay.portal.security.key.KeyReferenceUtil;
import com.liferay.portal.security.key.secret.SecretContext;
import com.liferay.portal.security.key.secret.SecretResolver;
import com.liferay.portal.security.key.secret.SettingsSecretContext;
import com.liferay.portal.security.sso.facebook.connect.configuration.FacebookConnectConfiguration;
import com.liferay.portal.security.sso.facebook.connect.constants.FacebookConnectConstants;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/**
 * @author Caio Farias
 */
public class FacebookConnectImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetAppSecret() throws Exception {
		FacebookConnectImpl facebookConnectImpl = new FacebookConnectImpl();

		ConfigurationProvider configurationProvider = Mockito.mock(
			ConfigurationProvider.class);

		FacebookConnectConfiguration facebookConnectConfiguration =
			Mockito.mock(FacebookConnectConfiguration.class);

		String keyReferenceString = KeyReferenceUtil.toKeyReferenceString(
			new KeyReference(
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				KeyReference.Type.SECRET));

		Mockito.when(
			facebookConnectConfiguration.appSecret()
		).thenReturn(
			keyReferenceString
		);

		Mockito.when(
			configurationProvider.getConfiguration(
				Mockito.eq(FacebookConnectConfiguration.class),
				Mockito.any(SettingsLocator.class))
		).thenReturn(
			facebookConnectConfiguration
		);

		ReflectionTestUtil.setFieldValue(
			facebookConnectImpl, "_configurationProvider",
			configurationProvider);

		SecretResolver secretResolver = Mockito.mock(SecretResolver.class);

		String appSecret = RandomTestUtil.randomString();
		long companyId = RandomTestUtil.randomLong();

		Mockito.when(
			secretResolver.resolve(
				Mockito.eq(companyId), Mockito.any(SecretContext.class),
				Mockito.eq(keyReferenceString))
		).thenReturn(
			appSecret
		);

		ReflectionTestUtil.setFieldValue(
			facebookConnectImpl, "_secretResolver", secretResolver);

		Assert.assertEquals(
			appSecret, facebookConnectImpl.getAppSecret(companyId));

		ArgumentCaptor<SecretContext> argumentCaptor = ArgumentCaptor.forClass(
			SecretContext.class);

		Mockito.verify(
			secretResolver
		).resolve(
			Mockito.eq(companyId), argumentCaptor.capture(),
			Mockito.eq(keyReferenceString)
		);

		SettingsSecretContext settingsSecretContext =
			(SettingsSecretContext)argumentCaptor.getValue();

		Assert.assertEquals("appSecret", settingsSecretContext.getKey());

		CompanyServiceSettingsLocator companyServiceSettingsLocator =
			(CompanyServiceSettingsLocator)
				settingsSecretContext.getSettingsLocator();

		Assert.assertEquals(
			companyId, companyServiceSettingsLocator.getCompanyId());
		Assert.assertEquals(
			FacebookConnectConfiguration.class.getName(),
			companyServiceSettingsLocator.getConfigurationPid());
		Assert.assertEquals(
			FacebookConnectConstants.SERVICE_NAME,
			companyServiceSettingsLocator.getSettingsId());
	}

}