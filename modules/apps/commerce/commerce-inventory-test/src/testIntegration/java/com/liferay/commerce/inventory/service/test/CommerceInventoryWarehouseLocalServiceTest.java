/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.inventory.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.inventory.exception.NoSuchInventoryWarehouseException;
import com.liferay.commerce.inventory.model.CommerceInventoryWarehouse;
import com.liferay.commerce.inventory.service.CommerceInventoryWarehouseLocalService;
import com.liferay.petra.lang.SafeCloseable;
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
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class CommerceInventoryWarehouseLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testGetOrAddEmptyCommerceInventoryWarehouse() throws Exception {
		try {
			_commerceInventoryWarehouseLocalService.
				getOrAddEmptyCommerceInventoryWarehouse(
					RandomTestUtil.randomString(),
					TestPropsValues.getCompanyId(),
					TestPropsValues.getUserId());

			Assert.fail();
		}
		catch (NoSuchInventoryWarehouseException
					noSuchInventoryWarehouseException) {

			Assert.assertNotNull(noSuchInventoryWarehouseException);
		}

		CommerceInventoryWarehouse commerceInventoryWarehouse = null;

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			String externalReferenceCode = RandomTestUtil.randomString();

			commerceInventoryWarehouse =
				_commerceInventoryWarehouseLocalService.
					getOrAddEmptyCommerceInventoryWarehouse(
						externalReferenceCode, TestPropsValues.getCompanyId(),
						TestPropsValues.getUserId());

			Assert.assertFalse(commerceInventoryWarehouse.isActive());
			Assert.assertEquals(
				externalReferenceCode,
				commerceInventoryWarehouse.getExternalReferenceCode());
			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY,
				commerceInventoryWarehouse.getStatus());
			Assert.assertEquals(
				commerceInventoryWarehouse,
				_commerceInventoryWarehouseLocalService.
					getOrAddEmptyCommerceInventoryWarehouse(
						externalReferenceCode, TestPropsValues.getCompanyId(),
						TestPropsValues.getUserId()));
		}

		commerceInventoryWarehouse =
			_commerceInventoryWarehouseLocalService.
				updateCommerceInventoryWarehouse(
					commerceInventoryWarehouse.
						getCommerceInventoryWarehouseId(),
					RandomTestUtil.randomLocaleStringMap(),
					RandomTestUtil.randomLocaleStringMap(), true,
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(), null, null,
					RandomTestUtil.nextDouble(), RandomTestUtil.nextDouble(),
					commerceInventoryWarehouse.getMvccVersion(),
					ServiceContextTestUtil.getServiceContext(
						TestPropsValues.getGroupId(),
						TestPropsValues.getUserId()));

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED,
			commerceInventoryWarehouse.getStatus());
	}

	@Inject
	private CommerceInventoryWarehouseLocalService
		_commerceInventoryWarehouseLocalService;

}