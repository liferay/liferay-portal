/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.machine.learning.forecast.alert.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.machine.learning.forecast.alert.constants.CommerceMLForecastAlertConstants;
import com.liferay.commerce.machine.learning.forecast.alert.model.CommerceMLForecastAlertEntry;
import com.liferay.commerce.machine.learning.forecast.alert.service.CommerceMLForecastAlertEntryLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Date;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class CommerceMLForecastAlertEntryLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo("LPD-121326")
	public void testAddOrUpdateCommerceMLForecastAlertEntry() throws Exception {
		long commerceAccountId = RandomTestUtil.randomLong();
		Date timestamp = new Date();

		CommerceMLForecastAlertEntry commerceMLForecastAlertEntry1 =
			_commerceMLForecastAlertEntryLocalService.
				addOrUpdateCommerceMLForecastAlertEntry(
					TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
					commerceAccountId, timestamp, 1, 2, -0.5F);

		Assert.assertEquals(1, commerceMLForecastAlertEntry1.getActual(), 0);
		Assert.assertEquals(
			commerceAccountId,
			commerceMLForecastAlertEntry1.getCommerceAccountId());
		Assert.assertEquals(2, commerceMLForecastAlertEntry1.getForecast(), 0);
		Assert.assertEquals(
			-0.5F, commerceMLForecastAlertEntry1.getRelativeChange(), 0);
		Assert.assertEquals(
			CommerceMLForecastAlertConstants.STATUS_NEW,
			commerceMLForecastAlertEntry1.getStatus());

		CommerceMLForecastAlertEntry commerceMLForecastAlertEntry2 =
			_commerceMLForecastAlertEntryLocalService.
				addOrUpdateCommerceMLForecastAlertEntry(
					TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
					commerceAccountId, timestamp, 3, 4, 0.5F);

		Assert.assertEquals(3, commerceMLForecastAlertEntry2.getActual(), 0);
		Assert.assertEquals(
			commerceMLForecastAlertEntry1.getCommerceMLForecastAlertEntryId(),
			commerceMLForecastAlertEntry2.getCommerceMLForecastAlertEntryId());
		Assert.assertEquals(4, commerceMLForecastAlertEntry2.getForecast(), 0);
		Assert.assertEquals(
			0.5F, commerceMLForecastAlertEntry2.getRelativeChange(), 0);
	}

	@Inject
	private CommerceMLForecastAlertEntryLocalService
		_commerceMLForecastAlertEntryLocalService;

}