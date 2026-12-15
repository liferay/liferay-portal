/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.osb.faro.constants.FaroProjectConstants;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.service.FaroChannelLocalService;
import com.liferay.osb.faro.service.FaroProjectLocalService;
import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.mail.MailMessage;
import com.liferay.portal.test.mail.MailServiceTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.SynchronousMailTestRule;

import jakarta.mail.internet.MimeUtility;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class FaroChannelLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(), SynchronousMailTestRule.INSTANCE);

	@Test
	public void testAddUsers() throws Exception {
		FaroProject faroProject = _faroProjectLocalService.addFaroProject(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(), null,
			null, null, null, Collections.emptyList(), null, null, null, null,
			null, FaroProjectConstants.STATE_READY, StringPool.BLANK,
			StringPool.UTC, null);

		String channelId = RandomTestUtil.randomString();
		String name = "<b>" + RandomTestUtil.randomString() + "</b>";

		_faroChannelLocalService.addFaroChannel(
			TestPropsValues.getUserId(), name, channelId,
			faroProject.getGroupId());

		User user = UserTestUtil.addUser();

		_faroChannelLocalService.addUsers(
			TestPropsValues.getCompanyId(), channelId,
			Collections.singletonList(user.getUserId()),
			TestPropsValues.getUserId(), faroProject.getGroupId());

		MailMessage mailMessage = MailServiceTestUtil.getLastMailMessage();

		String body = mailMessage.getBody();

		body = StringUtil.read(
			MimeUtility.decode(
				new UnsyncByteArrayInputStream(body.getBytes()),
				"quoted-printable"));

		Assert.assertTrue(body.contains(HtmlUtil.escape(name)));
		Assert.assertFalse(body.contains(name));
	}

	@Inject
	private FaroChannelLocalService _faroChannelLocalService;

	@Inject
	private FaroProjectLocalService _faroProjectLocalService;

}