/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.ldap.internal.exportimport;

import com.liferay.expando.kernel.model.ExpandoBridge;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.model.impl.UserImpl;
import com.liferay.portal.security.ldap.exportimport.Modifications;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import javax.naming.directory.Attribute;
import javax.naming.directory.ModificationItem;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class DefaultPortalToLDAPConverterTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetLDAPUserModifications() throws Exception {
		String fullName = RandomTestUtil.randomString();

		User user = new UserImpl() {

			@Override
			public ExpandoBridge getExpandoBridge() {
				return null;
			}

			@Override
			public String getFullName() {
				return fullName;
			}

		};

		String emailAddress = RandomTestUtil.randomString();

		user.setEmailAddress(emailAddress);

		int status = RandomTestUtil.randomInt();

		user.setStatus(status);

		Properties userMappings = new Properties();

		userMappings.put("emailAddress", "mail");
		userMappings.put("fullName", "cn");
		userMappings.put("status", "status");
		userMappings.put("unknown", RandomTestUtil.randomString());

		Modifications modifications =
			_defaultPortalToLDAPConverter.getLDAPUserModifications(
				user, null, userMappings, new Properties());

		Map<String, Object> values = new HashMap<>();

		for (ModificationItem modificationItem : modifications.getItems()) {
			Attribute attribute = modificationItem.getAttribute();

			values.put(attribute.getID(), attribute.get());
		}

		Assert.assertEquals(
			HashMapBuilder.<String, Object>put(
				"cn", fullName
			).put(
				"mail", emailAddress
			).put(
				"status", String.valueOf(status)
			).build(),
			values);
	}

	private final DefaultPortalToLDAPConverter _defaultPortalToLDAPConverter =
		new DefaultPortalToLDAPConverter();

}