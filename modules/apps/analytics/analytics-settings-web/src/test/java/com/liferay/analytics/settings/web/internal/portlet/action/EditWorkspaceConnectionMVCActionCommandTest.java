/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.settings.web.internal.portlet.action;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Caio Pinheiro
 */
public class EditWorkspaceConnectionMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_analyticsCloudDomainAllowed = PropsUtil.get(
			PropsKeys.ANALYTICS_CLOUD_DOMAIN_ALLOWED);
	}

	@After
	public void tearDown() {
		PropsUtil.set(
			PropsKeys.ANALYTICS_CLOUD_DOMAIN_ALLOWED,
			_analyticsCloudDomainAllowed);
	}

	@Test
	public void testValidateConnectionTokenURL() throws Exception {
		PropsUtil.set(PropsKeys.ANALYTICS_CLOUD_DOMAIN_ALLOWED, ".liferay.com");

		Assert.assertThrows(
			PortalException.class,
			() -> ReflectionTestUtil.invoke(
				_editWorkspaceConnectionMVCActionCommand,
				"_validateConnectionTokenURL", new Class<?>[] {String.class},
				"http://10.0.0.1/connect"));
		Assert.assertThrows(
			PortalException.class,
			() -> ReflectionTestUtil.invoke(
				_editWorkspaceConnectionMVCActionCommand,
				"_validateConnectionTokenURL", new Class<?>[] {String.class},
				"http://127.0.0.1:8080/connect"));
		Assert.assertThrows(
			PortalException.class,
			() -> ReflectionTestUtil.invoke(
				_editWorkspaceConnectionMVCActionCommand,
				"_validateConnectionTokenURL", new Class<?>[] {String.class},
				"http://169.254.169.254/connect"));
		Assert.assertThrows(
			PortalException.class,
			() -> ReflectionTestUtil.invoke(
				_editWorkspaceConnectionMVCActionCommand,
				"_validateConnectionTokenURL", new Class<?>[] {String.class},
				"http://[::1]:8080/connect"));
		Assert.assertThrows(
			PortalException.class,
			() -> ReflectionTestUtil.invoke(
				_editWorkspaceConnectionMVCActionCommand,
				"_validateConnectionTokenURL", new Class<?>[] {String.class},
				"https://8.8.8.8/connect"));

		PropsUtil.set(PropsKeys.ANALYTICS_CLOUD_DOMAIN_ALLOWED, ".0.0.1");

		Assert.assertThrows(
			PortalException.class,
			() -> ReflectionTestUtil.invoke(
				_editWorkspaceConnectionMVCActionCommand,
				"_validateConnectionTokenURL", new Class<?>[] {String.class},
				"http://127.0.0.1:8080/connect"));

		PropsUtil.set(PropsKeys.ANALYTICS_CLOUD_DOMAIN_ALLOWED, ".8.8.8");

		ReflectionTestUtil.invoke(
			_editWorkspaceConnectionMVCActionCommand,
			"_validateConnectionTokenURL", new Class<?>[] {String.class},
			"https://8.8.8.8/connect");

		PropsUtil.set(
			PropsKeys.ANALYTICS_CLOUD_DOMAIN_ALLOWED, StringPool.STAR);

		ReflectionTestUtil.invoke(
			_editWorkspaceConnectionMVCActionCommand,
			"_validateConnectionTokenURL", new Class<?>[] {String.class},
			"http://127.0.0.1:8080/connect");
	}

	private String _analyticsCloudDomainAllowed;
	private final EditWorkspaceConnectionMVCActionCommand
		_editWorkspaceConnectionMVCActionCommand =
			new EditWorkspaceConnectionMVCActionCommand();

}