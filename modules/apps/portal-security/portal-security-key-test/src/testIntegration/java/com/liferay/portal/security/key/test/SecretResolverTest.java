/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.key.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.google.places.constants.GooglePlacesWebKeys;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.settings.CompanyServiceSettingsLocator;
import com.liferay.portal.kernel.settings.GroupServiceSettingsLocator;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.BundleContextTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PrefsPropsUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.security.key.KeyReference;
import com.liferay.portal.security.key.KeyReferenceUtil;
import com.liferay.portal.security.key.secret.Secret;
import com.liferay.portal.security.key.secret.SecretContext;
import com.liferay.portal.security.key.secret.SecretContextFactory;
import com.liferay.portal.security.key.secret.SecretManager;
import com.liferay.portal.security.key.secret.SecretResolver;
import com.liferay.portal.security.key.secret.exception.SecretException;
import com.liferay.portal.security.key.spi.secret.SecretProvider;
import com.liferay.portal.security.key.test.util.TestSecretProvider;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Pedro Victor Silvestre
 */
@RunWith(Arquillian.class)
public class SecretResolverTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		BundleContext bundleContext = BundleContextTestUtil.getBundleContext(
			SecretResolverTest.class);

		_companySecretProviderServiceRegistration =
			bundleContext.registerService(
				SecretProvider.class,
				new TestSecretProvider(_SECRET_PROVIDER_ID_COMPANY, false),
				HashMapDictionaryBuilder.<String, Object>put(
					"secret.provider.id", _SECRET_PROVIDER_ID_COMPANY
				).build());
		_systemSecretProviderServiceRegistration =
			bundleContext.registerService(
				SecretProvider.class,
				new TestSecretProvider(_SECRET_PROVIDER_ID_SYSTEM, true),
				HashMapDictionaryBuilder.<String, Object>put(
					"secret.provider.id", _SECRET_PROVIDER_ID_SYSTEM
				).build());

		ConfigurationTestUtil.saveConfiguration(
			_KEY_MANAGER_CUSTOM_PROFILE_CONFIGURATION_PID,
			HashMapDictionaryBuilder.<String, Object>put(
				"companySecretProviderId", _SECRET_PROVIDER_ID_COMPANY
			).put(
				"systemSecretProviderId", _SECRET_PROVIDER_ID_SYSTEM
			).build());
	}

	@After
	public void tearDown() throws Exception {
		ConfigurationTestUtil.deleteConfiguration(
			_KEY_MANAGER_CUSTOM_PROFILE_CONFIGURATION_PID);

		if (_companySecretProviderServiceRegistration != null) {
			_companySecretProviderServiceRegistration.unregister();
		}

		if (_systemSecretProviderServiceRegistration != null) {
			_systemSecretProviderServiceRegistration.unregister();
		}

		_companyLocalService.updatePreferences(
			TestPropsValues.getCompanyId(),
			UnicodePropertiesBuilder.create(
				true
			).put(
				_GOOGLE_MAPS_API_KEY, ""
			).put(
				GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY, ""
			).build());
	}

	@Test
	public void testResolve() throws Exception {
		_testResolve();
		_testResolveUnderAnotherCompany();
		_testResolveWithSecretContext();
	}

	@Test
	public void testStore() throws Exception {
		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					PropsValues.class, "FIPS_ENABLED", true)) {

			_testStoreCompanyPreference(
				GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY);
			_testStoreCompanyPreference(_GOOGLE_MAPS_API_KEY);
			_testStoreGroupTypeSettings(
				GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY);
			_testStoreGroupTypeSettings(_GOOGLE_MAPS_API_KEY);
			_testStoreGroupTypeSettingsInheritedFromCompany();
			_testStoreIsIdempotent();
			_testStoreWhenSecretProviderIsNotConfigured();
		}
	}

	private void _editCompany(String key, String value) throws Exception {
		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setLayout(
			_layoutLocalService.getLayout(
				_portal.getControlPanelPlid(TestPropsValues.getCompanyId())));

		mockLiferayPortletActionRequest.addParameter(
			Constants.CMD, Constants.UPDATE);
		mockLiferayPortletActionRequest.addParameter(
			"settings--" + key + "--", value);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.COMPANY_ID, TestPropsValues.getCompanyId());
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		Assert.assertTrue(
			_editCompanyMVCActionCommand.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse()));
	}

	private void _editSiteSettings(String key, String value) throws Exception {
		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_getMockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(
			"TypeSettingsProperties--" + key + "--", value);
		mockLiferayPortletActionRequest.addParameter(
			"liveGroupId", String.valueOf(_group.getGroupId()));

		Assert.assertTrue(
			_editSiteSettingsMVCActionCommand.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse()));
	}

	private MockLiferayPortletActionRequest
		_getMockLiferayPortletActionRequest() {

		return new MockLiferayPortletActionRequest() {

			@Override
			public String[] getParameterValues(String name) {
				Map<String, String[]> parameterMap = getParameterMap();

				return parameterMap.get(name);
			}

		};
	}

	private KeyReference _putSecret(
			long companyId, String identifier, String value)
		throws Exception {

		try (Secret secret = new Secret(
				new KeyReference(
					identifier, StringPool.STAR, KeyReference.Type.SECRET),
				value)) {

			return _secretManager.putSecret(companyId, secret);
		}
	}

	private void _testResolve() throws Exception {
		long companyId = TestPropsValues.getCompanyId();
		String identifier = RandomTestUtil.randomString();
		String value = RandomTestUtil.randomString();

		KeyReference keyReference = _putSecret(companyId, identifier, value);

		Assert.assertEquals(identifier, keyReference.getIdentifier());
		Assert.assertEquals(
			_SECRET_PROVIDER_ID_COMPANY, keyReference.getProviderId());
		Assert.assertEquals(KeyReference.Type.SECRET, keyReference.getType());
		Assert.assertEquals(
			value,
			_secretResolver.resolve(
				companyId,
				KeyReferenceUtil.toKeyReferenceString(keyReference)));
	}

	private void _testResolveUnderAnotherCompany() throws Exception {
		KeyReference keyReference = _putSecret(
			TestPropsValues.getCompanyId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString());

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.security.key.internal.secret." +
					"SecretManagerImpl",
				LoggerTestUtil.WARN)) {

			SecretException secretException = Assert.assertThrows(
				SecretException.class,
				() -> _secretResolver.resolve(
					CompanyConstants.SYSTEM,
					KeyReferenceUtil.toKeyReferenceString(keyReference)));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals("Unable to get secret", logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.WARN, logEntry.getPriority());
			Assert.assertSame(secretException, logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	private void _testResolveWithSecretContext() throws Exception {
		String key = RandomTestUtil.randomString();
		String settingsId = RandomTestUtil.randomString();
		String value = RandomTestUtil.randomString();

		String keyReferenceString = KeyReferenceUtil.toKeyReferenceString(
			_putSecret(
				CompanyConstants.SYSTEM,
				StringBundler.concat("config/", settingsId, "/system/0/", key),
				value));

		long companyId = TestPropsValues.getCompanyId();

		Assert.assertEquals(
			value,
			_secretResolver.resolve(
				companyId,
				SecretContextFactory.fromSettings(
					key,
					new CompanyServiceSettingsLocator(companyId, settingsId)),
				keyReferenceString));

		SecretContext secretContext = SecretContextFactory.fromSettings(
			key,
			new GroupServiceSettingsLocator(
				_group.getGroupId(), RandomTestUtil.randomString()));

		Assert.assertThrows(
			SecretException.class,
			() -> _secretResolver.resolve(
				companyId, secretContext, keyReferenceString));
	}

	private void _testStoreCompanyPreference(String key) throws Exception {
		String value = RandomTestUtil.randomString();

		_editCompany(key, value);

		long companyId = TestPropsValues.getCompanyId();

		String storedValue = PrefsPropsUtil.getString(companyId, key);

		Assert.assertNotNull(KeyReferenceUtil.parseKeyReference(storedValue));

		Assert.assertEquals(
			value,
			_secretResolver.resolve(
				companyId,
				SecretContextFactory.fromPortalPreferences(companyId, key),
				storedValue));
	}

	private void _testStoreGroupTypeSettings(String key) throws Exception {
		String value = RandomTestUtil.randomString();

		_editSiteSettings(key, value);

		Group group = _groupLocalService.getGroup(_group.getGroupId());

		String storedValue = group.getTypeSettingsProperty(key);

		Assert.assertNotNull(KeyReferenceUtil.parseKeyReference(storedValue));

		Assert.assertEquals(
			value, _secretResolver.resolve(group.getCompanyId(), storedValue));
	}

	private void _testStoreGroupTypeSettingsInheritedFromCompany()
		throws Exception {

		String value = RandomTestUtil.randomString();

		_editCompany(GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY, value);

		long companyId = TestPropsValues.getCompanyId();

		String storedValue = PrefsPropsUtil.getString(
			companyId, GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY);

		_editSiteSettings(
			GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY, storedValue);

		Group group = _groupLocalService.getGroup(_group.getGroupId());

		Assert.assertEquals(
			storedValue,
			group.getTypeSettingsProperty(
				GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY));

		Assert.assertEquals(
			value, _secretResolver.resolve(companyId, storedValue));
	}

	private void _testStoreIsIdempotent() throws Exception {
		_editCompany(
			GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY,
			RandomTestUtil.randomString());

		long companyId = TestPropsValues.getCompanyId();

		String storedValue = PrefsPropsUtil.getString(
			companyId, GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY);

		_editCompany(GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY, storedValue);

		Assert.assertEquals(
			storedValue,
			PrefsPropsUtil.getString(
				companyId, GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY));
	}

	private void _testStoreWhenSecretProviderIsNotConfigured()
		throws Exception {

		ConfigurationTestUtil.deleteConfiguration(
			_KEY_MANAGER_CUSTOM_PROFILE_CONFIGURATION_PID);

		long companyId = TestPropsValues.getCompanyId();
		String value = RandomTestUtil.randomString();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.security.key.internal.secret." +
					"SecretResolverImpl",
				LoggerTestUtil.WARN)) {

			_editCompany(GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY, value);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				StringBundler.concat(
					"preference/portal/", companyId, StringPool.SLASH,
					GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY,
					" was stored in plaintext because no secret provider is ",
					"configured for company ", companyId),
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.WARN, logEntry.getPriority());
			Assert.assertNull(logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Assert.assertEquals(
			value,
			PrefsPropsUtil.getString(
				companyId, GooglePlacesWebKeys.GOOGLE_PLACES_API_KEY));
	}

	private static final String _GOOGLE_MAPS_API_KEY = "googleMapsAPIKey";

	private static final String _KEY_MANAGER_CUSTOM_PROFILE_CONFIGURATION_PID =
		"com.liferay.portal.security.key.internal.profile.configuration." +
			"KeyManagerCustomProfileConfiguration";

	private static final String _SECRET_PROVIDER_ID_COMPANY =
		RandomTestUtil.randomString();

	private static final String _SECRET_PROVIDER_ID_SYSTEM =
		RandomTestUtil.randomString();

	@Inject
	private CompanyLocalService _companyLocalService;

	private ServiceRegistration<SecretProvider>
		_companySecretProviderServiceRegistration;

	@Inject(filter = "mvc.command.name=/portal_settings/edit_company")
	private MVCActionCommand _editCompanyMVCActionCommand;

	@Inject(filter = "mvc.command.name=/site_admin/edit_site_settings")
	private MVCActionCommand _editSiteSettingsMVCActionCommand;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private SecretManager _secretManager;

	@Inject
	private SecretResolver _secretResolver;

	private ServiceRegistration<SecretProvider>
		_systemSecretProviderServiceRegistration;

}