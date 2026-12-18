/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.digital.sales.room.web.internal.util;

import com.liferay.portal.kernel.license.AppEntitlement;
import com.liferay.portal.kernel.license.util.App;
import com.liferay.portal.kernel.license.util.EntitlementManagerUtil;
import com.liferay.portal.kernel.util.CalendarFactoryUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Michele Vigilante
 */
public class DSRUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_calendarFactoryUtilMockedStatic.when(
			CalendarFactoryUtil::getCalendar
		).thenReturn(
			_calendar
		);
	}

	@After
	public void tearDown() {
		_calendarFactoryUtilMockedStatic.close();
		_entitlementManagerUtilMockedStatic.close();
	}

	@Test
	public void testGetExpirationDays() {
		_testGetExpirationDaysWhenExpired();
		_testGetExpirationDaysWhenExpiringInLessThanADay();
		_testGetExpirationDaysWhenExpiringSoon();
	}

	@Test
	public void testIsExpired() {
		_testIsExpiredWhenAppIsDisabled();
		_testIsExpiredWhenExpired();
		_testIsExpiredWhenExpiringSoon();
		_testIsExpiredWhenLicenseIsUnlimited();
	}

	private void _setUpEntitlementManagerUtil(
		boolean appEnabled, Long timeToExpiration) {

		_entitlementManagerUtilMockedStatic.when(
			() -> EntitlementManagerUtil.isAppEnabled(App.DSR)
		).thenReturn(
			appEnabled
		);

		AppEntitlement appEntitlement = null;

		if (timeToExpiration != null) {
			appEntitlement = Mockito.mock(AppEntitlement.class);

			Mockito.when(
				appEntitlement.getExpirationDate()
			).thenReturn(
				new Date(_calendar.getTimeInMillis() + timeToExpiration)
			);
		}

		_entitlementManagerUtilMockedStatic.when(
			() -> EntitlementManagerUtil.getAppEntitlement(App.DSR)
		).thenReturn(
			appEntitlement
		);
	}

	private void _testGetExpirationDaysWhenExpired() {
		_setUpEntitlementManagerUtil(true, -Time.DAY);

		Assert.assertNull(DSRUtil.getExpirationDays());
	}

	private void _testGetExpirationDaysWhenExpiringInLessThanADay() {
		_setUpEntitlementManagerUtil(true, 12 * Time.HOUR);

		Assert.assertEquals(Integer.valueOf(0), DSRUtil.getExpirationDays());
	}

	private void _testGetExpirationDaysWhenExpiringSoon() {
		_setUpEntitlementManagerUtil(true, 30 * Time.DAY);

		Assert.assertEquals(Integer.valueOf(30), DSRUtil.getExpirationDays());
	}

	private void _testIsExpiredWhenAppIsDisabled() {
		_setUpEntitlementManagerUtil(false, null);

		Assert.assertTrue(DSRUtil.isExpired());
	}

	private void _testIsExpiredWhenExpired() {
		_setUpEntitlementManagerUtil(true, -Time.DAY);

		Assert.assertTrue(DSRUtil.isExpired());
	}

	private void _testIsExpiredWhenExpiringSoon() {
		_setUpEntitlementManagerUtil(true, 25 * Time.DAY);

		Assert.assertFalse(DSRUtil.isExpired());
	}

	private void _testIsExpiredWhenLicenseIsUnlimited() {
		_setUpEntitlementManagerUtil(true, null);

		Assert.assertFalse(DSRUtil.isExpired());
	}

	private final Calendar _calendar = new GregorianCalendar(
		2026, Calendar.JANUARY, 1);
	private final MockedStatic<CalendarFactoryUtil>
		_calendarFactoryUtilMockedStatic = Mockito.mockStatic(
			CalendarFactoryUtil.class);
	private final MockedStatic<EntitlementManagerUtil>
		_entitlementManagerUtilMockedStatic = Mockito.mockStatic(
			EntitlementManagerUtil.class);

}