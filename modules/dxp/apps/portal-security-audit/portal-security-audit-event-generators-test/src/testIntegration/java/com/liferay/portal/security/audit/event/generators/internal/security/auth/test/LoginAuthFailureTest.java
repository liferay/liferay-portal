/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.event.generators.internal.security.auth.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.AuthFailure;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.security.audit.AuditMessageProcessor;
import com.liferay.portal.security.audit.event.generators.constants.EventTypes;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Lucas Miranda
 */
@RunWith(Arquillian.class)
public class LoginAuthFailureTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(getClass());

		BundleContext bundleContext = bundle.getBundleContext();

		_serviceRegistration = bundleContext.registerService(
			AuditMessageProcessor.class,
			auditMessage -> _auditMessages.add(auditMessage),
			HashMapDictionaryBuilder.put(
				"eventTypes", EventTypes.LOGIN_FAILURE
			).build());

		_user = UserTestUtil.addUser();
	}

	@After
	public void tearDown() throws Exception {
		if (_serviceRegistration != null) {
			_serviceRegistration.unregister();
		}
	}

	@Test
	public void testOnFailureByEmailAddress() throws Exception {
		String cookie = RandomTestUtil.randomString();
		String userAgent = RandomTestUtil.randomString();

		_authFailure.onFailureByEmailAddress(
			TestPropsValues.getCompanyId(), _user.getEmailAddress(),
			HashMapBuilder.put(
				"Cookie", new String[] {cookie}
			).put(
				"User-Agent", new String[] {userAgent}
			).build(),
			new HashMap<>());

		AuditMessage auditMessage = _auditMessages.get(0);

		JSONObject additionalInfoJSONObject = auditMessage.getAdditionalInfo();

		String headersJSON = additionalInfoJSONObject.getString("headers");

		Assert.assertFalse(headersJSON.contains(cookie));
		Assert.assertTrue(headersJSON.contains(userAgent));

		_authFailure.onFailureByEmailAddress(
			TestPropsValues.getCompanyId(), _user.getEmailAddress(), null,
			new HashMap<>());

		Assert.assertEquals(
			_auditMessages.toString(), 2, _auditMessages.size());
	}

	private final List<AuditMessage> _auditMessages = new ArrayList<>();

	@Inject(
		filter = "component.name=com.liferay.portal.security.audit.event.generators.internal.security.auth.LoginAuthFailure"
	)
	private AuthFailure _authFailure;

	private ServiceRegistration<AuditMessageProcessor> _serviceRegistration;

	@DeleteAfterTestRun
	private User _user;

}