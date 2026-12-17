/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth.client.persistence.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata;
import com.liferay.oauth.client.persistence.service.OAuthClientASLocalMetadataLocalService;
import com.liferay.oauth.client.persistence.service.OAuthClientASLocalMetadataService;
import com.liferay.petra.lang.SafeCloseable;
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
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;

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
public class OAuthClientASLocalMetadataServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_company = CompanyTestUtil.addCompany();

		_user = UserTestUtil.addCompanyAdminUser(_company);

		_oAuthClientASLocalMetadata = _addOAuthClientASLocalMetadata(
			_user.getUserId());
	}

	@Test
	public void testGetCompanyOAuthClientASLocalMetadata() throws Exception {
		_defaultCompanyOAuthClientASLocalMetadata =
			_addOAuthClientASLocalMetadata(TestPropsValues.getUserId());

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					_company.getCompanyId());
			ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_oAuthClientASLocalMetadataService.
						getCompanyOAuthClientASLocalMetadata(
							TestPropsValues.getCompanyId()));
			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_oAuthClientASLocalMetadataService.
						getCompanyOAuthClientASLocalMetadata(
							TestPropsValues.getCompanyId(), 0, 1));
			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_oAuthClientASLocalMetadataService.
						getCompanyOAuthClientASLocalMetadatasCount(
							TestPropsValues.getCompanyId()));

			Assert.assertEquals(
				Collections.singletonList(_oAuthClientASLocalMetadata),
				_oAuthClientASLocalMetadataService.
					getCompanyOAuthClientASLocalMetadata(
						_company.getCompanyId()));
			Assert.assertEquals(
				Collections.singletonList(_oAuthClientASLocalMetadata),
				_oAuthClientASLocalMetadataService.
					getCompanyOAuthClientASLocalMetadata(
						_company.getCompanyId(), 0, 1));
			Assert.assertEquals(
				1,
				_oAuthClientASLocalMetadataService.
					getCompanyOAuthClientASLocalMetadatasCount(
						_company.getCompanyId()));
		}
	}

	@Test
	public void testGetUserOAuthClientASLocalMetadata() throws Exception {
		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					_company.getCompanyId());
			ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_oAuthClientASLocalMetadataService.
						getUserOAuthClientASLocalMetadata(
							TestPropsValues.getUserId()));
			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_oAuthClientASLocalMetadataService.
						getUserOAuthClientASLocalMetadata(
							TestPropsValues.getUserId(), 0, 1));

			Assert.assertEquals(
				Collections.singletonList(_oAuthClientASLocalMetadata),
				_oAuthClientASLocalMetadataService.
					getUserOAuthClientASLocalMetadata(_user.getUserId()));
			Assert.assertEquals(
				Collections.singletonList(_oAuthClientASLocalMetadata),
				_oAuthClientASLocalMetadataService.
					getUserOAuthClientASLocalMetadata(_user.getUserId(), 0, 1));
		}
	}

	private OAuthClientASLocalMetadata _addOAuthClientASLocalMetadata(
			long userId)
		throws Exception {

		return _oAuthClientASLocalMetadataLocalService.
			addOAuthClientASLocalMetadata(
				userId,
				JSONUtil.put(
					"authorization_endpoint",
					"https://" + RandomTestUtil.randomString() + "/auth"
				).put(
					"issuer", "https://" + RandomTestUtil.randomString()
				).put(
					"jwks_uri",
					"https://" + RandomTestUtil.randomString() + "/certs"
				).put(
					"subject_types_supported", JSONUtil.putAll("public")
				).toString(),
				"openid-configuration");
	}

	@DeleteAfterTestRun
	private Company _company;

	@DeleteAfterTestRun
	private OAuthClientASLocalMetadata
		_defaultCompanyOAuthClientASLocalMetadata;

	@DeleteAfterTestRun
	private OAuthClientASLocalMetadata _oAuthClientASLocalMetadata;

	@Inject
	private OAuthClientASLocalMetadataLocalService
		_oAuthClientASLocalMetadataLocalService;

	@Inject
	private OAuthClientASLocalMetadataService
		_oAuthClientASLocalMetadataService;

	private User _user;

}