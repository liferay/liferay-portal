/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth.client.persistence.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.oauth.client.persistence.configuration.OAuthClientCompanyConfiguration;
import com.liferay.oauth.client.persistence.constants.OAuthClientEntryConstants;
import com.liferay.oauth.client.persistence.model.OAuthClientEntry;
import com.liferay.oauth.client.persistence.service.OAuthClientEntryLocalService;
import com.liferay.oauth.client.persistence.service.OAuthClientEntryService;
import com.liferay.oauth.client.test.util.OpenIdConnectProviderHttpServer;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Álvaro Saugar
 */
@RunWith(Arquillian.class)
public class OAuthClientEntryServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_company = CompanyTestUtil.addCompany();

		_companyConfigurationTemporarySwapper =
			new CompanyConfigurationTemporarySwapper(
				_company.getCompanyId(),
				OAuthClientCompanyConfiguration.class.getName(),
				HashMapDictionaryBuilder.<String, Object>put(
					"authServerLocalNetworkAccessEnabled", true
				).build());

		_openIdConnectProviderHttpServer =
			new OpenIdConnectProviderHttpServer();
		_user = UserTestUtil.addCompanyAdminUser(_company);
	}

	@After
	public void tearDown() throws Exception {
		_companyConfigurationTemporarySwapper.close();
		_openIdConnectProviderHttpServer.close();
	}

	@Test
	public void testAddOAuthClientEntry() throws Exception {
		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					_company.getCompanyId());
			ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> _addOAuthClientEntry(TestPropsValues.getUserId()));

			_oAuthClientEntry = _addOAuthClientEntry(_user.getUserId());

			Assert.assertEquals(
				_company.getCompanyId(), _oAuthClientEntry.getCompanyId());
		}
	}

	@Test
	public void testGetCompanyOAuthClientEntries() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						OAuthClientCompanyConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"authServerLocalNetworkAccessEnabled", true
						).build())) {

			_defaultCompanyOAuthClientEntry =
				_oAuthClientEntryLocalService.addOAuthClientEntry(
					null, TestPropsValues.getUserId(), null,
					_openIdConnectProviderHttpServer.getURL(), null,
					JSONUtil.put(
						"client_id", RandomTestUtil.randomString()
					).put(
						"client_secret", RandomTestUtil.randomString()
					).toString(),
					null, OAuthClientEntryConstants.METADATA_CACHE_TIME_DEFAULT,
					OAuthClientEntryConstants.OIDC_USER_INFO_MAPPER_JSON,
					OAuthClientEntryConstants.TOKEN_CONNECTION_TIMEOUT_DEFAULT,
					null);
		}

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					_company.getCompanyId());
			ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			Assert.assertThrows(
				PrincipalException.class,
				() -> _oAuthClientEntryService.getCompanyOAuthClientEntries(
					TestPropsValues.getCompanyId()));
			Assert.assertThrows(
				PrincipalException.class,
				() -> _oAuthClientEntryService.getCompanyOAuthClientEntries(
					TestPropsValues.getCompanyId(), 0, 1));
			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_oAuthClientEntryService.getCompanyOAuthClientEntriesCount(
						TestPropsValues.getCompanyId()));

			_oAuthClientEntry = _addOAuthClientEntry(_user.getUserId());

			Assert.assertEquals(
				Collections.singletonList(_oAuthClientEntry),
				_oAuthClientEntryService.getCompanyOAuthClientEntries(
					_company.getCompanyId()));
			Assert.assertEquals(
				Collections.singletonList(_oAuthClientEntry),
				_oAuthClientEntryService.getCompanyOAuthClientEntries(
					_company.getCompanyId(), 0, 1));

			Assert.assertEquals(
				1,
				_oAuthClientEntryService.getCompanyOAuthClientEntriesCount(
					_company.getCompanyId()));
		}
	}

	@Test
	public void testGetUserOAuthClientEntries() throws Exception {
		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					_company.getCompanyId());
			ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			_oAuthClientEntry = _addOAuthClientEntry(_user.getUserId());

			Assert.assertThrows(
				PrincipalException.class,
				() -> _oAuthClientEntryService.getUserOAuthClientEntries(
					TestPropsValues.getUserId()));
			Assert.assertThrows(
				PrincipalException.class,
				() -> _oAuthClientEntryService.getUserOAuthClientEntries(
					TestPropsValues.getUserId(), 0, 1));

			Assert.assertEquals(
				Collections.singletonList(_oAuthClientEntry),
				_oAuthClientEntryService.getUserOAuthClientEntries(
					_user.getUserId()));
			Assert.assertEquals(
				Collections.singletonList(_oAuthClientEntry),
				_oAuthClientEntryService.getUserOAuthClientEntries(
					_user.getUserId(), 0, 1));
		}
	}

	private OAuthClientEntry _addOAuthClientEntry(long userId)
		throws Exception {

		return _oAuthClientEntryService.addOAuthClientEntry(
			null, userId, null, _openIdConnectProviderHttpServer.getURL(), null,
			JSONUtil.put(
				"client_id", RandomTestUtil.randomString()
			).put(
				"client_secret", RandomTestUtil.randomString()
			).toString(),
			null, OAuthClientEntryConstants.METADATA_CACHE_TIME_DEFAULT,
			OAuthClientEntryConstants.OIDC_USER_INFO_MAPPER_JSON,
			OAuthClientEntryConstants.TOKEN_CONNECTION_TIMEOUT_DEFAULT, null);
	}

	@DeleteAfterTestRun
	private Company _company;

	private CompanyConfigurationTemporarySwapper
		_companyConfigurationTemporarySwapper;

	@DeleteAfterTestRun
	private OAuthClientEntry _defaultCompanyOAuthClientEntry;

	@DeleteAfterTestRun
	private OAuthClientEntry _oAuthClientEntry;

	@Inject
	private OAuthClientEntryLocalService _oAuthClientEntryLocalService;

	@Inject
	private OAuthClientEntryService _oAuthClientEntryService;

	private OpenIdConnectProviderHttpServer _openIdConnectProviderHttpServer;
	private User _user;

}