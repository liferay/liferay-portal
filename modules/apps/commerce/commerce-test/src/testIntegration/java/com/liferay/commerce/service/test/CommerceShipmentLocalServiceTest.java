/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.service.test;

import com.liferay.account.model.AccountEntry;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.account.test.util.CommerceAccountTestUtil;
import com.liferay.commerce.constants.CommerceAddressConstants;
import com.liferay.commerce.constants.CommerceShipmentConstants;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.exception.NoSuchAddressException;
import com.liferay.commerce.inventory.model.CommerceInventoryWarehouse;
import com.liferay.commerce.model.CommerceAddress;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.model.CommerceOrderItem;
import com.liferay.commerce.model.CommerceShipment;
import com.liferay.commerce.model.CommerceShippingMethod;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.service.CommerceAddressLocalService;
import com.liferay.commerce.service.CommerceOrderItemLocalService;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.commerce.service.CommerceShipmentItemLocalService;
import com.liferay.commerce.service.CommerceShipmentLocalService;
import com.liferay.commerce.shipping.engine.fixed.model.CommerceShippingFixedOption;
import com.liferay.commerce.test.util.CommerceInventoryTestUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.commerce.util.comparator.CommerceShipmentCreateDateComparator;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.BigDecimalUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.math.BigDecimal;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Giuseppe Pelusi
 */
@RunWith(Arquillian.class)
public class CommerceShipmentLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_commerceCurrency = CommerceCurrencyTestUtil.addCommerceCurrency(
			_group.getCompanyId());

		_commerceChannel = CommerceTestUtil.addCommerceChannel(
			_group.getGroupId(), _commerceCurrency.getCode());

		_user = UserTestUtil.addUser();
	}

	@Test
	public void testAddCommerceShipment() throws Exception {
		CommerceOrder commerceOrder = _addCommerceOrder();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				commerceOrder.getGroupId());

		serviceContext.setAttribute(
			"status", CommerceShipmentConstants.SHIPMENT_STATUS_DELIVERED);

		CommerceShipment commerceShipment =
			_commerceShipmentLocalService.addCommerceShipment(
				commerceOrder.getCommerceOrderId(), serviceContext);

		Assert.assertEquals(
			CommerceShipmentConstants.SHIPMENT_STATUS_PROCESSING,
			commerceShipment.getStatus());

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			commerceShipment =
				_commerceShipmentLocalService.addCommerceShipment(
					commerceOrder.getCommerceOrderId(), serviceContext);

			Assert.assertEquals(
				CommerceShipmentConstants.SHIPMENT_STATUS_DELIVERED,
				commerceShipment.getStatus());

			List<CommerceOrderItem> commerceOrderItems =
				commerceOrder.getCommerceOrderItems();

			CommerceOrderItem commerceOrderItem1 = commerceOrderItems.get(0);

			_commerceShipmentItemLocalService.addCommerceShipmentItem(
				null, commerceShipment.getCommerceShipmentId(),
				commerceOrderItem1.getCommerceOrderItemId(),
				_commerceInventoryWarehouse.getCommerceInventoryWarehouseId(),
				BigDecimal.ONE, null, true, serviceContext);

			CommerceOrderItem commerceOrderItem2 =
				_commerceOrderItemLocalService.getCommerceOrderItem(
					commerceOrderItem1.getCommerceOrderItemId());

			Assert.assertTrue(
				BigDecimalUtil.eq(
					commerceOrderItem1.getShippedQuantity(),
					commerceOrderItem2.getShippedQuantity()));

			commerceShipment =
				_commerceShipmentLocalService.updateCommerceShipment(
					commerceShipment.getCommerceShipmentId(),
					commerceShipment.getCommerceShippingMethodId(),
					commerceShipment.getCarrier(), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
					commerceShipment.getTrackingNumber(),
					commerceShipment.getTrackingURL(),
					CommerceShipmentConstants.SHIPMENT_STATUS_PROCESSING,
					serviceContext);

			Assert.assertEquals(
				CommerceShipmentConstants.SHIPMENT_STATUS_PROCESSING,
				commerceShipment.getStatus());
		}
	}

	@Test
	public void testGetCommerceShipmentStatusesByCommerceOrderId()
		throws Exception {

		CommerceOrder commerceOrder = _addCommerceOrder();

		int[] statuses =
			_commerceShipmentLocalService.
				getCommerceShipmentStatusesByCommerceOrderId(
					commerceOrder.getCommerceOrderId());

		Assert.assertEquals(Arrays.toString(statuses), 1, statuses.length);
	}

	@Test
	public void testGetCommerceShipments() throws Exception {
		CommerceOrder commerceOrder = _addCommerceOrder();

		_testGetCommerceShipments(commerceOrder);
		_testGetCommerceShipmentsByCommerceAccountId(commerceOrder);
	}

	@Test
	public void testGetCommerceShipmentsCount() throws Exception {
		CommerceOrder commerceOrder = _addCommerceOrder();

		_testGetCommerceShipmentsCount(commerceOrder);
		_testGetCommerceShipmentsCountByCommerceAccountId(commerceOrder);
	}

	@Test
	public void testUpdateAddress() throws Exception {
		CommerceOrder commerceOrder = _addCommerceOrder();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				commerceOrder.getGroupId());

		CommerceShipment commerceShipment =
			_commerceShipmentLocalService.addCommerceShipment(
				commerceOrder.getCommerceOrderId(), serviceContext);

		CommerceAddress commerceAddress1 =
			commerceShipment.fetchCommerceAddress();

		String name = RandomTestUtil.randomString();

		commerceShipment = _commerceShipmentLocalService.updateAddress(
			commerceAddress1.getExternalReferenceCode(),
			commerceShipment.getCommerceShipmentId(), name,
			commerceAddress1.getDescription(), commerceAddress1.getStreet1(),
			commerceAddress1.getStreet2(), commerceAddress1.getStreet3(),
			commerceAddress1.getCity(), commerceAddress1.getZip(),
			commerceAddress1.getRegionId(), commerceAddress1.getCountryId(),
			commerceAddress1.getPhoneNumber(), serviceContext);

		CommerceAddress shipmentCommerceAddress =
			commerceShipment.fetchCommerceAddress();

		Assert.assertEquals(
			CommerceShipment.class.getName(),
			shipmentCommerceAddress.getClassName());
		Assert.assertEquals(
			commerceShipment.getCommerceShipmentId(),
			shipmentCommerceAddress.getClassPK());
		Assert.assertNotEquals(
			commerceAddress1.getCommerceAddressId(),
			shipmentCommerceAddress.getCommerceAddressId());
		Assert.assertNotEquals(
			commerceAddress1.getExternalReferenceCode(),
			shipmentCommerceAddress.getExternalReferenceCode());
		Assert.assertEquals(name, shipmentCommerceAddress.getName());

		CommerceAddress existingCommerceAddress =
			_commerceAddressLocalService.getCommerceAddress(
				commerceAddress1.getCommerceAddressId());

		Assert.assertEquals(
			commerceAddress1.getName(), existingCommerceAddress.getName());

		name = RandomTestUtil.randomString();

		commerceShipment = _commerceShipmentLocalService.updateAddress(
			shipmentCommerceAddress.getExternalReferenceCode(),
			commerceShipment.getCommerceShipmentId(), name,
			shipmentCommerceAddress.getDescription(),
			shipmentCommerceAddress.getStreet1(),
			shipmentCommerceAddress.getStreet2(),
			shipmentCommerceAddress.getStreet3(),
			shipmentCommerceAddress.getCity(), shipmentCommerceAddress.getZip(),
			shipmentCommerceAddress.getRegionId(),
			shipmentCommerceAddress.getCountryId(),
			shipmentCommerceAddress.getPhoneNumber(), serviceContext);

		Assert.assertEquals(
			shipmentCommerceAddress.getCommerceAddressId(),
			commerceShipment.getCommerceAddressId());

		shipmentCommerceAddress = commerceShipment.fetchCommerceAddress();

		Assert.assertEquals(name, shipmentCommerceAddress.getName());

		CommerceAddress commerceAddress2 =
			_commerceAddressLocalService.addCommerceAddress(
				null, AccountEntry.class.getName(),
				commerceOrder.getCommerceAccountId(),
				shipmentCommerceAddress.getCountryId(),
				shipmentCommerceAddress.getRegionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), StringPool.BLANK,
				CommerceAddressConstants.ADDRESS_TYPE_BILLING_AND_SHIPPING,
				RandomTestUtil.randomString(), serviceContext);

		commerceShipment = _commerceShipmentLocalService.updateAddress(
			commerceAddress2.getExternalReferenceCode(),
			commerceShipment.getCommerceShipmentId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), commerceAddress2.getRegionId(),
			commerceAddress2.getCountryId(), RandomTestUtil.randomString(),
			serviceContext);

		Assert.assertEquals(
			commerceAddress2.getCommerceAddressId(),
			commerceShipment.getCommerceAddressId());

		shipmentCommerceAddress = commerceShipment.fetchCommerceAddress();

		Assert.assertEquals(
			commerceAddress2.getName(), shipmentCommerceAddress.getName());
		Assert.assertEquals(
			commerceAddress2.getStreet1(),
			shipmentCommerceAddress.getStreet1());

		CommerceAddress commerceAddress3 = null;

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			commerceAddress3 =
				_commerceAddressLocalService.getOrAddEmptyCommerceAddress(
					RandomTestUtil.randomString(), _user.getCompanyId(),
					_user.getUserId(), AccountEntry.class.getName(),
					commerceOrder.getCommerceAccountId());
		}

		name = RandomTestUtil.randomString();

		commerceShipment = _commerceShipmentLocalService.updateAddress(
			commerceAddress3.getExternalReferenceCode(),
			commerceShipment.getCommerceShipmentId(), name,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			shipmentCommerceAddress.getRegionId(),
			shipmentCommerceAddress.getCountryId(),
			RandomTestUtil.randomString(), serviceContext);

		Assert.assertEquals(
			commerceAddress3.getCommerceAddressId(),
			commerceShipment.getCommerceAddressId());

		shipmentCommerceAddress = commerceShipment.fetchCommerceAddress();

		Assert.assertEquals(name, shipmentCommerceAddress.getName());
		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED,
			shipmentCommerceAddress.getStatus());

		AccountEntry accountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				_user.getUserId(), RandomTestUtil.randomString(), null,
				serviceContext);

		CommerceAddress commerceAddress4 =
			_commerceAddressLocalService.addCommerceAddress(
				null, AccountEntry.class.getName(),
				accountEntry.getAccountEntryId(),
				shipmentCommerceAddress.getCountryId(),
				shipmentCommerceAddress.getRegionId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), StringPool.BLANK,
				CommerceAddressConstants.ADDRESS_TYPE_BILLING_AND_SHIPPING,
				RandomTestUtil.randomString(), serviceContext);

		try {
			_commerceShipmentLocalService.updateAddress(
				commerceAddress4.getExternalReferenceCode(),
				commerceShipment.getCommerceShipmentId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), commerceAddress4.getRegionId(),
				commerceAddress4.getCountryId(), RandomTestUtil.randomString(),
				serviceContext);

			Assert.fail();
		}
		catch (NoSuchAddressException noSuchAddressException) {
			Assert.assertNotNull(noSuchAddressException);
		}

		commerceShipment = _commerceShipmentLocalService.getCommerceShipment(
			commerceShipment.getCommerceShipmentId());

		Assert.assertEquals(
			commerceAddress3.getCommerceAddressId(),
			commerceShipment.getCommerceAddressId());
	}

	private CommerceOrder _addCommerceOrder() throws Exception {
		CommerceOrder commerceOrder = CommerceTestUtil.addB2CCommerceOrder(
			_user.getUserId(), _commerceChannel.getGroupId(),
			_commerceCurrency.getCommerceCurrencyId());

		_commerceInventoryWarehouse =
			CommerceInventoryTestUtil.addCommerceInventoryWarehouse();

		CommerceTestUtil.addWarehouseCommerceChannelRel(
			_commerceInventoryWarehouse.getCommerceInventoryWarehouseId(),
			_commerceChannel.getCommerceChannelId());

		for (int i = 0; i < 7; i++) {
			CPInstance cpInstance = CPTestUtil.addCPInstanceWithRandomSku(
				_group.getGroupId());

			CommerceTestUtil.addCommerceOrderItem(
				commerceOrder.getCommerceOrderId(),
				cpInstance.getCPInstanceId(), BigDecimal.ONE);

			CommerceInventoryTestUtil.addCommerceInventoryWarehouseItem(
				_user.getUserId(), _commerceInventoryWarehouse,
				BigDecimal.valueOf(100), cpInstance.getSku(), StringPool.BLANK);
		}

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrder.getCommerceOrderId());

		CommerceAddress commerceAddress =
			CommerceTestUtil.addUserCommerceAddress(
				_commerceChannel.getGroupId(), _user.getUserId());

		commerceOrder.setBillingAddressId(
			commerceAddress.getCommerceAddressId());

		BigDecimal amount = BigDecimal.valueOf(RandomTestUtil.nextDouble());

		CommerceShippingMethod commerceShippingMethod =
			CommerceTestUtil.addFixedRateCommerceShippingMethod(
				_user.getUserId(), _commerceChannel.getGroupId(), amount);

		commerceOrder.setCommerceShippingMethodId(
			commerceShippingMethod.getCommerceShippingMethodId());

		commerceOrder.setShippingAddressId(
			commerceAddress.getCommerceAddressId());

		commerceOrder.setOrderStatus(
			CommerceShipmentConstants.ALLOWED_ORDER_STATUSES
				[RandomTestUtil.randomInt(
					0,
					CommerceShipmentConstants.ALLOWED_ORDER_STATUSES.length -
						1)]);

		CommerceShippingFixedOption commerceShippingFixedOption =
			CommerceTestUtil.addCommerceShippingFixedOption(
				commerceShippingMethod, amount);

		commerceOrder.setShippingAmount(
			commerceShippingFixedOption.getAmount());
		commerceOrder.setShippingOptionName(
			commerceShippingFixedOption.getNameCurrentValue());

		commerceOrder = _commerceOrderLocalService.updateCommerceOrder(
			commerceOrder);

		List<CommerceOrderItem> commerceOrderItems =
			commerceOrder.getCommerceOrderItems();

		_addCommerceShipment(commerceOrder, commerceOrderItems.subList(0, 4));
		_addCommerceShipment(
			commerceOrder,
			commerceOrderItems.subList(4, commerceOrderItems.size()));

		return commerceOrder;
	}

	private CommerceShipment _addCommerceShipment(
			CommerceOrder commerceOrder,
			List<CommerceOrderItem> commerceOrderItems)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				commerceOrder.getGroupId());

		CommerceShipment commerceShipment =
			_commerceShipmentLocalService.addCommerceShipment(
				commerceOrder.getCommerceOrderId(), serviceContext);

		for (CommerceOrderItem commerceOrderItem : commerceOrderItems) {
			_commerceShipmentItemLocalService.addCommerceShipmentItem(
				null, commerceShipment.getCommerceShipmentId(),
				commerceOrderItem.getCommerceOrderItemId(),
				_commerceInventoryWarehouse.getCommerceInventoryWarehouseId(),
				commerceOrderItem.getQuantity(), null, true, serviceContext);
		}

		return commerceShipment;
	}

	private void _testGetCommerceShipments(CommerceOrder commerceOrder)
		throws Exception {

		List<CommerceShipment> commerceShipments =
			_commerceShipmentLocalService.getCommerceShipments(
				commerceOrder.getCommerceOrderId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS);

		Assert.assertEquals(
			commerceShipments.toString(), 2, commerceShipments.size());
	}

	private void _testGetCommerceShipmentsByCommerceAccountId(
			CommerceOrder commerceOrder)
		throws Exception {

		List<CommerceShipment> commerceShipments =
			_commerceShipmentLocalService.
				getCommerceShipmentsByCommerceAccountId(
					_commerceChannel.getGroupId(),
					commerceOrder.getCommerceAccountId(), QueryUtil.ALL_POS,
					QueryUtil.ALL_POS,
					CommerceShipmentCreateDateComparator.getInstance(false));

		CommerceShipment commerceShipment1 = commerceShipments.get(0);

		CommerceShipment commerceShipment2 = commerceShipments.get(1);

		Date createDate = commerceShipment2.getCreateDate();

		Assert.assertFalse(createDate.after(commerceShipment1.getCreateDate()));

		Assert.assertEquals(
			commerceShipments.toString(), 2, commerceShipments.size());

		commerceShipments =
			_commerceShipmentLocalService.
				getCommerceShipmentsByCommerceAccountId(
					_commerceChannel.getGroupId(),
					commerceOrder.getCommerceAccountId(), 0, 1, null);

		Assert.assertEquals(
			commerceShipments.toString(), 1, commerceShipments.size());

		commerceShipments =
			_commerceShipmentLocalService.
				getCommerceShipmentsByCommerceAccountId(
					_commerceChannel.getGroupId(), RandomTestUtil.randomLong(),
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertTrue(commerceShipments.isEmpty());

		commerceShipments =
			_commerceShipmentLocalService.
				getCommerceShipmentsByCommerceAccountId(
					RandomTestUtil.randomLong(),
					commerceOrder.getCommerceAccountId(), QueryUtil.ALL_POS,
					QueryUtil.ALL_POS, null);

		Assert.assertTrue(commerceShipments.isEmpty());
	}

	private void _testGetCommerceShipmentsCount(CommerceOrder commerceOrder)
		throws Exception {

		int count = _commerceShipmentLocalService.getCommerceShipmentsCount(
			commerceOrder.getCommerceOrderId());

		Assert.assertEquals(2, count);
	}

	private void _testGetCommerceShipmentsCountByCommerceAccountId(
			CommerceOrder commerceOrder)
		throws Exception {

		Assert.assertEquals(
			0,
			_commerceShipmentLocalService.
				getCommerceShipmentsCountByCommerceAccountId(
					RandomTestUtil.randomLong(),
					commerceOrder.getCommerceAccountId()));
		Assert.assertEquals(
			0,
			_commerceShipmentLocalService.
				getCommerceShipmentsCountByCommerceAccountId(
					_commerceChannel.getGroupId(),
					RandomTestUtil.randomLong()));
		Assert.assertEquals(
			2,
			_commerceShipmentLocalService.
				getCommerceShipmentsCountByCommerceAccountId(
					_commerceChannel.getGroupId(),
					commerceOrder.getCommerceAccountId()));
	}

	@Inject
	private CommerceAddressLocalService _commerceAddressLocalService;

	private CommerceChannel _commerceChannel;
	private CommerceCurrency _commerceCurrency;
	private CommerceInventoryWarehouse _commerceInventoryWarehouse;

	@Inject
	private CommerceOrderItemLocalService _commerceOrderItemLocalService;

	@Inject
	private CommerceOrderLocalService _commerceOrderLocalService;

	@Inject
	private CommerceShipmentItemLocalService _commerceShipmentItemLocalService;

	@Inject
	private CommerceShipmentLocalService _commerceShipmentLocalService;

	private Group _group;
	private User _user;

}