/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth.client.persistence.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.oauth.client.persistence.model.OAuthClientPRLocalMetadata;
import com.liferay.oauth.client.persistence.service.OAuthClientPRLocalMetadataLocalService;
import com.liferay.oauth.client.persistence.service.OAuthClientPRLocalMetadataService;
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
public class OAuthClientPRLocalMetadataServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_company = CompanyTestUtil.addCompany();

		_user = UserTestUtil.addCompanyAdminUser(_company);

		_oAuthClientPRLocalMetadata = _addOAuthClientPRLocalMetadata(
			_user.getUserId());
	}

	@Test
	public void testGetCompanyOAuthClientPRLocalMetadata() throws Exception {
		_defaultCompanyOAuthClientPRLocalMetadata =
			_addOAuthClientPRLocalMetadata(TestPropsValues.getUserId());

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					_company.getCompanyId());
			ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_oAuthClientPRLocalMetadataService.
						getCompanyOAuthClientPRLocalMetadata(
							TestPropsValues.getCompanyId()));
			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_oAuthClientPRLocalMetadataService.
						getCompanyOAuthClientPRLocalMetadata(
							TestPropsValues.getCompanyId(), 0, 1));
			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_oAuthClientPRLocalMetadataService.
						getCompanyOAuthClientPRLocalMetadatasCount(
							TestPropsValues.getCompanyId()));

			Assert.assertEquals(
				Collections.singletonList(_oAuthClientPRLocalMetadata),
				_oAuthClientPRLocalMetadataService.
					getCompanyOAuthClientPRLocalMetadata(
						_company.getCompanyId()));
			Assert.assertEquals(
				Collections.singletonList(_oAuthClientPRLocalMetadata),
				_oAuthClientPRLocalMetadataService.
					getCompanyOAuthClientPRLocalMetadata(
						_company.getCompanyId(), 0, 1));
			Assert.assertEquals(
				1,
				_oAuthClientPRLocalMetadataService.
					getCompanyOAuthClientPRLocalMetadatasCount(
						_company.getCompanyId()));
		}
	}

	@Test
	public void testGetUserOAuthClientPRLocalMetadata() throws Exception {
		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					_company.getCompanyId());
			ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_oAuthClientPRLocalMetadataService.
						getUserOAuthClientPRLocalMetadata(
							TestPropsValues.getUserId()));
			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_oAuthClientPRLocalMetadataService.
						getUserOAuthClientPRLocalMetadata(
							TestPropsValues.getUserId(), 0, 1));

			Assert.assertEquals(
				Collections.singletonList(_oAuthClientPRLocalMetadata),
				_oAuthClientPRLocalMetadataService.
					getUserOAuthClientPRLocalMetadata(_user.getUserId()));
			Assert.assertEquals(
				Collections.singletonList(_oAuthClientPRLocalMetadata),
				_oAuthClientPRLocalMetadataService.
					getUserOAuthClientPRLocalMetadata(_user.getUserId(), 0, 1));
		}
	}

	private OAuthClientPRLocalMetadata _addOAuthClientPRLocalMetadata(
			long userId)
		throws Exception {

		return _oAuthClientPRLocalMetadataLocalService.
			addOAuthClientPRLocalMetadata(
				userId,
				JSONUtil.put(
					"authorization_servers",
					JSONUtil.putAll("https://" + RandomTestUtil.randomString())
				).put(
					"bearer_methods_supported", JSONUtil.putAll("header")
				).put(
					"resource", "https://" + RandomTestUtil.randomString()
				).toString());
	}

	@DeleteAfterTestRun
	private Company _company;

	@DeleteAfterTestRun
	private OAuthClientPRLocalMetadata
		_defaultCompanyOAuthClientPRLocalMetadata;

	@DeleteAfterTestRun
	private OAuthClientPRLocalMetadata _oAuthClientPRLocalMetadata;

	@Inject
	private OAuthClientPRLocalMetadataLocalService
		_oAuthClientPRLocalMetadataLocalService;

	@Inject
	private OAuthClientPRLocalMetadataService
		_oAuthClientPRLocalMetadataService;

	private User _user;

}