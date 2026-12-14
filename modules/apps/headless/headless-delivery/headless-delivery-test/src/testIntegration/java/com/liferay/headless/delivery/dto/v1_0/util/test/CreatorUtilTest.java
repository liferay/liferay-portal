/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.dto.v1_0.util.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.headless.delivery.dto.v1_0.Creator;
import com.liferay.headless.delivery.dto.v1_0.util.CreatorUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alberto Moreno
 */
@RunWith(Arquillian.class)
public class CreatorUtilTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testToCreator() throws Exception {
		User user = UserTestUtil.addUser();

		Creator creator = CreatorUtil.toCreator(
			user.getUserId(), RandomTestUtil.randomString());

		Assert.assertEquals(
			user.getExternalReferenceCode(),
			creator.getExternalReferenceCode());
		Assert.assertEquals(Long.valueOf(user.getUserId()), creator.getId());
		Assert.assertEquals(user.getFullName(), creator.getName());
		Assert.assertNull(creator.getProfileURL());

		_userLocalService.deleteUser(user);

		String userName = RandomTestUtil.randomString();

		creator = CreatorUtil.toCreator(user.getUserId(), userName);

		Assert.assertNull(creator.getExternalReferenceCode());
		Assert.assertNull(creator.getId());
		Assert.assertEquals(userName, creator.getName());

		Assert.assertNull(CreatorUtil.toCreator(user.getUserId(), null));
	}

	@Test
	public void testToCreatorWithGuestUser() throws Exception {
		User user = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		Creator creator = CreatorUtil.toCreator(
			user.getUserId(), user.getFullName());

		Assert.assertEquals(
			user.getExternalReferenceCode(),
			creator.getExternalReferenceCode());
		Assert.assertEquals(Long.valueOf(user.getUserId()), creator.getId());

		Assert.assertNull(CreatorUtil.toCreator(_portal, user));
	}

	@Inject
	private Portal _portal;

	@Inject
	private UserLocalService _userLocalService;

}