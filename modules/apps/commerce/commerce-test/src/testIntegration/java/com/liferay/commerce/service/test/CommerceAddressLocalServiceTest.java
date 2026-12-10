/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.service.test;

import com.liferay.account.model.AccountEntry;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.account.test.util.CommerceAccountTestUtil;
import com.liferay.commerce.constants.CommerceAddressConstants;
import com.liferay.commerce.model.CommerceAddress;
import com.liferay.commerce.service.CommerceAddressLocalService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.exception.NoSuchAddressException;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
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
public class CommerceAddressLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testGetOrAddEmptyCommerceAddress() throws Exception {
		AccountEntry accountEntry =
			CommerceAccountTestUtil.getPersonAccountEntry(
				TestPropsValues.getUserId());

		try {
			_commerceAddressLocalService.getOrAddEmptyCommerceAddress(
				RandomTestUtil.randomString(), TestPropsValues.getCompanyId(),
				TestPropsValues.getUserId(), AccountEntry.class.getName(),
				accountEntry.getAccountEntryId());

			Assert.fail();
		}
		catch (NoSuchAddressException noSuchAddressException) {
			Assert.assertNotNull(noSuchAddressException);
		}

		CommerceAddress commerceAddress1 = null;

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			String externalReferenceCode = RandomTestUtil.randomString();

			commerceAddress1 =
				_commerceAddressLocalService.getOrAddEmptyCommerceAddress(
					externalReferenceCode, TestPropsValues.getCompanyId(),
					TestPropsValues.getUserId(), AccountEntry.class.getName(),
					accountEntry.getAccountEntryId());

			Assert.assertEquals(
				AccountEntry.class.getName(), commerceAddress1.getClassName());
			Assert.assertEquals(
				accountEntry.getAccountEntryId(),
				commerceAddress1.getClassPK());
			Assert.assertEquals(
				externalReferenceCode,
				commerceAddress1.getExternalReferenceCode());
			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY, commerceAddress1.getStatus());

			CommerceAddress existingCommerceAddress =
				_commerceAddressLocalService.getOrAddEmptyCommerceAddress(
					externalReferenceCode, TestPropsValues.getCompanyId(),
					TestPropsValues.getUserId(), AccountEntry.class.getName(),
					accountEntry.getAccountEntryId());

			Assert.assertEquals(
				commerceAddress1.getCommerceAddressId(),
				existingCommerceAddress.getCommerceAddressId());
		}

		CommerceAddress commerceAddress2 =
			CommerceTestUtil.addUserCommerceAddress(
				TestPropsValues.getGroupId(), TestPropsValues.getUserId());

		commerceAddress1 = _commerceAddressLocalService.updateCommerceAddress(
			commerceAddress1.getExternalReferenceCode(),
			commerceAddress1.getCommerceAddressId(),
			commerceAddress2.getCountryId(), commerceAddress2.getRegionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), commerceAddress1.getSubtype(),
			CommerceAddressConstants.ADDRESS_TYPE_BILLING_AND_SHIPPING,
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, commerceAddress1.getStatus());
	}

	@Inject
	private CommerceAddressLocalService _commerceAddressLocalService;

}