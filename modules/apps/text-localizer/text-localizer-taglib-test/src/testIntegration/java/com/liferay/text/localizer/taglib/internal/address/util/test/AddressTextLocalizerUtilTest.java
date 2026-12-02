/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.text.localizer.taglib.internal.address.util.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.Address;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.AddressLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.text.localizer.address.AddressTextLocalizer;
import com.liferay.text.localizer.taglib.servlet.taglib.AddressDisplayTag;

import java.lang.reflect.Method;

import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

/**
 * @author Drew Brokke
 */
@RunWith(Arquillian.class)
public class AddressTextLocalizerUtilTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@BeforeClass
	public static void setUpClass() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(AddressDisplayTag.class);

		Class<?> clazz = bundle.loadClass(
			"com.liferay.text.localizer.taglib.internal.address.util." +
				"AddressTextLocalizerUtil");

		_getAddressTextLocalizerMethod1 = clazz.getMethod(
			"getAddressTextLocalizer", Address.class);

		_getAddressTextLocalizerMethod2 = clazz.getMethod(
			"getAddressTextLocalizer", String.class);

		_formatMethod = clazz.getMethod("format", Address.class);
	}

	@Before
	public void setUp() throws Exception {
		_user = UserTestUtil.addUser();

		_address = _addAddress(_user);
	}

	@Test
	public void testFormat() throws Exception {
		AddressTextLocalizer addressTextLocalizer =
			(AddressTextLocalizer)_getAddressTextLocalizerMethod1.invoke(
				null, _address);

		Assert.assertEquals(
			addressTextLocalizer.format(_address),
			_formatMethod.invoke(null, _address));
	}

	@Test
	public void testGetAddressTextLocalizerFromAddress() throws Exception {
		AddressTextLocalizer addressTextLocalizer =
			(AddressTextLocalizer)_getAddressTextLocalizerMethod1.invoke(
				null, _address);

		Class<?> clazz = addressTextLocalizer.getClass();

		Assert.assertEquals(
			"com.liferay.text.localizer.taglib.internal.address." +
				"USAddressTextLocalizer",
			clazz.getName());
	}

	@Test
	public void testGetAddressTextLocalizerFromCountryA2() throws Exception {
		AddressTextLocalizer addressTextLocalizer =
			(AddressTextLocalizer)_getAddressTextLocalizerMethod2.invoke(
				null, "JP");

		Class<?> clazz = addressTextLocalizer.getClass();

		Assert.assertEquals(
			"com.liferay.text.localizer.taglib.internal.address." +
				"JPAddressTextLocalizer",
			clazz.getName());

		addressTextLocalizer =
			(AddressTextLocalizer)_getAddressTextLocalizerMethod2.invoke(
				null, "US");

		clazz = addressTextLocalizer.getClass();

		Assert.assertEquals(
			"com.liferay.text.localizer.taglib.internal.address." +
				"USAddressTextLocalizer",
			clazz.getName());

		Assert.assertNull(
			_getAddressTextLocalizerMethod2.invoke(
				null, RandomTestUtil.randomString()));
	}

	private Address _addAddress(User user) throws Exception {
		return AddressLocalServiceUtil.addAddress(
			null, user.getUserId(), user.getModelClassName(), user.getUserId(),
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
			RandomTestUtil.randomLong(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), false, RandomTestUtil.randomString(),
			true, RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			null, new ServiceContext());
	}

	private static Method _formatMethod;
	private static Method _getAddressTextLocalizerMethod1;
	private static Method _getAddressTextLocalizerMethod2;

	@DeleteAfterTestRun
	private Address _address;

	@DeleteAfterTestRun
	private User _user;

}