/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.exception.DuplicateCommerceShippingMethodException;
import com.liferay.commerce.exception.NoSuchShippingMethodException;
import com.liferay.commerce.model.CommerceShippingMethod;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.service.CommerceShippingMethodLocalService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lianne Louie
 */
@RunWith(Arquillian.class)
public class CommerceShippingMethodLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-123211")
	public void testGetOrAddEmptyCommerceShippingMethod() throws Exception {
		Group group = GroupTestUtil.addGroup();

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(group.getCompanyId());

		CommerceChannel commerceChannel = CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency.getCode());

		String engineKey = RandomTestUtil.randomString();
		String externalReferenceCode = RandomTestUtil.randomString();

		Assert.assertThrows(
			NoSuchShippingMethodException.class,
			() ->
				_commerceShippingMethodLocalService.
					getOrAddEmptyCommerceShippingMethod(
						externalReferenceCode, TestPropsValues.getCompanyId(),
						engineKey, commerceChannel.getGroupId(),
						TestPropsValues.getUserId()));

		CommerceShippingMethod commerceShippingMethod = null;

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			commerceShippingMethod =
				_commerceShippingMethodLocalService.
					getOrAddEmptyCommerceShippingMethod(
						externalReferenceCode, TestPropsValues.getCompanyId(),
						engineKey, commerceChannel.getGroupId(),
						TestPropsValues.getUserId());

			Assert.assertFalse(commerceShippingMethod.isActive());
			Assert.assertEquals(
				engineKey, commerceShippingMethod.getEngineKey());
			Assert.assertEquals(
				externalReferenceCode,
				commerceShippingMethod.getExternalReferenceCode());
			Assert.assertEquals(
				commerceChannel.getGroupId(),
				commerceShippingMethod.getGroupId());
			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY,
				commerceShippingMethod.getStatus());
			Assert.assertEquals(
				commerceShippingMethod,
				_commerceShippingMethodLocalService.
					getOrAddEmptyCommerceShippingMethod(
						externalReferenceCode, TestPropsValues.getCompanyId(),
						engineKey, commerceChannel.getGroupId(),
						TestPropsValues.getUserId()));

			Assert.assertThrows(
				DuplicateCommerceShippingMethodException.class,
				() ->
					_commerceShippingMethodLocalService.
						getOrAddEmptyCommerceShippingMethod(
							RandomTestUtil.randomString(),
							TestPropsValues.getCompanyId(), engineKey,
							commerceChannel.getGroupId(),
							TestPropsValues.getUserId()));
		}

		commerceShippingMethod =
			_commerceShippingMethodLocalService.updateCommerceShippingMethod(
				commerceShippingMethod.getCommerceShippingMethodId(),
				RandomTestUtil.randomLocaleStringMap(),
				RandomTestUtil.randomLocaleStringMap(), true, null,
				RandomTestUtil.randomDouble(), RandomTestUtil.randomString());

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED,
			commerceShippingMethod.getStatus());
	}

	@Inject
	private CommerceShippingMethodLocalService
		_commerceShippingMethodLocalService;

}