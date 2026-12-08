/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.auto.login.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.RememberMeToken;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.RememberMeTokenLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Tina Tian
 */
@RunWith(Arquillian.class)
public class UserModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testOnAfterUpdate() throws Exception {

		// An update that keeps the password keeps the tokens

		User user = UserTestUtil.addUser();

		RememberMeToken rememberMeToken = _addRememberMeToken(user);

		user.setJobTitle(RandomTestUtil.randomString());

		user = _userLocalService.updateUser(user);

		Assert.assertNotNull(
			_rememberMeTokenLocalService.fetchRememberMeToken(
				rememberMeToken.getRememberMeTokenId()));

		// An update of the password deletes the tokens

		String password = RandomTestUtil.randomString();

		user = _userLocalService.updatePassword(
			user.getUserId(), password, password, false, true);

		Assert.assertNull(
			_rememberMeTokenLocalService.fetchRememberMeToken(
				rememberMeToken.getRememberMeTokenId()));

		// An update of whether the password is encrypted deletes the tokens

		rememberMeToken = _addRememberMeToken(user);

		user.setPasswordEncrypted(false);

		user = _userLocalService.updateUser(user);

		Assert.assertNull(
			_rememberMeTokenLocalService.fetchRememberMeToken(
				rememberMeToken.getRememberMeTokenId()));

		_userLocalService.deleteUser(user);
	}

	@Test
	public void testOnBeforeRemove() throws Exception {
		User user = UserTestUtil.addUser();

		RememberMeToken rememberMeToken = _addRememberMeToken(user);

		_userLocalService.deleteUser(user);

		Assert.assertNull(
			_rememberMeTokenLocalService.fetchRememberMeToken(
				rememberMeToken.getRememberMeTokenId()));
	}

	private RememberMeToken _addRememberMeToken(User user) throws Exception {
		return _rememberMeTokenLocalService.addRememberMeToken(
			user.getCompanyId(), user.getUserId(), RandomTestUtil.nextDate(),
			value -> {
			});
	}

	@Inject
	private RememberMeTokenLocalService _rememberMeTokenLocalService;

	@Inject
	private UserLocalService _userLocalService;

}