/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.saml.opensaml.integration.internal.resolver;

import com.liferay.expando.kernel.model.ExpandoBridge;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.model.impl.UserImpl;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.saml.opensaml.integration.internal.BaseSamlTestCase;
import com.liferay.saml.opensaml.integration.internal.util.OpenSamlUtil;
import com.liferay.saml.opensaml.integration.internal.util.SamlUserAttributeUtil;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.opensaml.saml.saml2.core.NameID;
import org.opensaml.saml.saml2.core.NameIDPolicy;

/**
 * @author Mika Koivisto
 */
public class DefaultNameIdResolverTest extends BaseSamlTestCase {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_user = Mockito.mock(User.class);

		_expandoBridge = Mockito.mock(ExpandoBridge.class);

		Mockito.when(
			_user.getExpandoBridge()
		).thenReturn(
			_expandoBridge
		);
	}

	@Test
	public void testResolveEmailAddressNameId() throws Exception {
		User user = new UserImpl();

		user.setEmailAddress("test@liferay.com");

		_nameIdAttributeNameAtomicReference.set("emailAddress");

		String nameId = _defaultNameIdResolver.resolve(
			user, SP_ENTITY_ID, null, null, false, null);

		Assert.assertNotNull(nameId);
		Assert.assertEquals("test@liferay.com", nameId);
	}

	@Test
	public void testResolveExpandoNameId() throws Exception {
		Mockito.when(
			_expandoBridge.getAttribute(Mockito.eq("customerId"))
		).thenReturn(
			"12345"
		);

		_nameIdAttributeNameAtomicReference.set("expando:customerId");

		String nameId = _defaultNameIdResolver.resolve(
			_user, SP_ENTITY_ID, null, null, false, null);

		Assert.assertNotNull(nameId);
		Assert.assertEquals("12345", nameId);
	}

	@Test
	public void testResolveFullNameNameId() throws Exception {
		_nameIdAttributeNameAtomicReference.set("fullName");

		String nameId = _defaultNameIdResolver.resolve(
			new UserImpl() {

				@Override
				public String getFullName() {
					return "Test Test";
				}

			},
			SP_ENTITY_ID, null, null, false, null);

		Assert.assertEquals("Test Test", nameId);
	}

	@Test
	public void testResolveNameIdWithPolicy() throws Exception {
		User user = new UserImpl();

		user.setScreenName("test");

		_nameIdAttributeNameAtomicReference.set("screenName");

		NameIDPolicy nameIDPolicy = OpenSamlUtil.buildNameIdPolicy();

		nameIDPolicy.setFormat(NameID.ENTITY);
		nameIDPolicy.setSPNameQualifier("urn:liferay");

		String nameId = _defaultNameIdResolver.resolve(
			user, SP_ENTITY_ID, NameID.ENTITY, null, false, null);

		Assert.assertNotNull(nameId);
		Assert.assertEquals("test", nameId);
	}

	@Test
	public void testResolveScreenNameNameId() throws Exception {
		User user = new UserImpl();

		user.setScreenName("test");

		_nameIdAttributeNameAtomicReference.set("screenName");

		String nameId = _defaultNameIdResolver.resolve(
			user, SP_ENTITY_ID, null, null, false, null);

		Assert.assertNotNull(nameId);
		Assert.assertEquals("test", nameId);
	}

	@Test
	public void testResolveStaticNameId() throws Exception {
		_nameIdAttributeNameAtomicReference.set("static:test@liferay.com");

		String nameId = _defaultNameIdResolver.resolve(
			_user, SP_ENTITY_ID, null, null, false, null);

		Assert.assertNotNull(nameId);
		Assert.assertEquals("test@liferay.com", nameId);
	}

	@Test
	public void testResolveUnknownNameId() throws Exception {
		_nameIdAttributeNameAtomicReference.set("unknown");

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				SamlUserAttributeUtil.class.getName(), LoggerTestUtil.ERROR)) {

			String nameId = _defaultNameIdResolver.resolve(
				new UserImpl(), SP_ENTITY_ID, null, null, false, null);

			Assert.assertEquals(StringPool.BLANK, nameId);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Unsupported user attribute unknown", logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.ERROR, logEntry.getPriority());
			Assert.assertNull(logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	private final DefaultNameIdResolver _defaultNameIdResolver =
		new DefaultNameIdResolver() {

			@Override
			protected String getNameIdAttributeName(String entityId) {
				if (Objects.equals(SP_ENTITY_ID, entityId)) {
					return _nameIdAttributeNameAtomicReference.get();
				}

				return null;
			}

		};

	private ExpandoBridge _expandoBridge;
	private final AtomicReference<String> _nameIdAttributeNameAtomicReference =
		new AtomicReference<>();
	private User _user;

}