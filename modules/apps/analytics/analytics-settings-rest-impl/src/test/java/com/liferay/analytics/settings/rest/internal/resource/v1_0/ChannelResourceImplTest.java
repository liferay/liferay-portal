/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.settings.rest.internal.resource.v1_0;

import com.liferay.analytics.settings.rest.dto.v1_0.Channel;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.validation.ValidationException;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Adriano Interaminense
 */
public class ChannelResourceImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-121757")
	public void testPatchChannel() throws Exception {
		_assertPatchChannelValidationException("");
		_assertPatchChannelValidationException(
			"66001#';alert(document.domain);//");
		_assertPatchChannelValidationException("abc");
		_assertPatchChannelValidationException(null);
	}

	private void _assertPatchChannelValidationException(String channelId)
		throws Exception {

		Channel channel = new Channel();

		channel.setChannelId(channelId);

		try {
			_channelResourceImpl.patchChannel(channel);

			Assert.fail();
		}
		catch (ValidationException validationException) {
			Assert.assertEquals(
				"Invalid channel ID", validationException.getMessage());
		}
	}

	private final ChannelResourceImpl _channelResourceImpl =
		new ChannelResourceImpl();

}