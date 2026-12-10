/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.order.resource.v1_0.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.constants.AccountRoleConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.account.test.util.CommerceAccountTestUtil;
import com.liferay.commerce.constants.CommerceAddressConstants;
import com.liferay.commerce.constants.CommerceOrderActionKeys;
import com.liferay.commerce.constants.CommerceOrderConstants;
import com.liferay.commerce.constants.CommerceOrderPaymentConstants;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.model.CommerceAddress;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.model.CommerceOrderItem;
import com.liferay.commerce.model.CommerceOrderType;
import com.liferay.commerce.model.CommerceShippingMethod;
import com.liferay.commerce.payment.test.util.TestCommercePaymentMethod;
import com.liferay.commerce.product.constants.CommerceChannelConstants;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.commerce.product.model.CPInstanceUnitOfMeasure;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.service.CommerceChannelLocalService;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.service.CommerceAddressLocalService;
import com.liferay.commerce.service.CommerceOrderItemLocalService;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.commerce.service.CommerceOrderTypeLocalService;
import com.liferay.commerce.term.model.CommerceTermEntry;
import com.liferay.commerce.term.service.CommerceTermEntryLocalService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.expando.kernel.model.ExpandoColumn;
import com.liferay.expando.kernel.model.ExpandoColumnConstants;
import com.liferay.expando.kernel.model.ExpandoTable;
import com.liferay.expando.kernel.service.ExpandoColumnLocalService;
import com.liferay.expando.kernel.service.ExpandoTableLocalService;
import com.liferay.exportimport.test.util.LazyReferencingTestUtil;
import com.liferay.headless.commerce.admin.order.client.dto.v1_0.BillingAddress;
import com.liferay.headless.commerce.admin.order.client.dto.v1_0.Creator;
import com.liferay.headless.commerce.admin.order.client.dto.v1_0.Order;
import com.liferay.headless.commerce.admin.order.client.dto.v1_0.OrderItem;
import com.liferay.headless.commerce.admin.order.client.dto.v1_0.ShippingAddress;
import com.liferay.headless.commerce.admin.order.client.http.HttpInvoker;
import com.liferay.headless.commerce.admin.order.client.pagination.Page;
import com.liferay.headless.commerce.admin.order.client.pagination.Pagination;
import com.liferay.headless.commerce.admin.order.client.problem.Problem;
import com.liferay.headless.commerce.admin.order.client.resource.v1_0.OrderResource;
import com.liferay.headless.commerce.core.util.DateConfig;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.model.Address;
import com.liferay.portal.kernel.model.Country;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Region;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroupRole;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.AddressLocalService;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.CountryLocalService;
import com.liferay.portal.kernel.service.RegionLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.CountryTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

import java.math.BigDecimal;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alessio Antonio Rendina
 * @author Riccardo Ferrari
 * @author Stefano Motta
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class OrderResourceTest extends BaseOrderResourceTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_user = UserTestUtil.addUser(testCompany);

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			testCompany.getCompanyId(), testGroup.getGroupId(),
			_user.getUserId());

		_accountEntry = _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, _user.getUserId(), 0,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			RandomTestUtil.randomString() + "@liferay.com", null, null,
			"business", 1, _serviceContext);

		_commerceCurrency = CommerceCurrencyTestUtil.addCommerceCurrency(
			testGroup.getCompanyId());

		_commerceChannel = _commerceChannelLocalService.addCommerceChannel(
			RandomTestUtil.randomString(),
			AccountConstants.ACCOUNT_ENTRY_ID_DEFAULT, testGroup.getGroupId(),
			RandomTestUtil.randomString(),
			CommerceChannelConstants.CHANNEL_TYPE_SITE, null,
			_commerceCurrency.getCode(), _serviceContext);

		CommerceTestUtil.addCommercePaymentMethodGroupRel(
			_user.getUserId(), _commerceChannel.getGroupId());

		_country = _countryLocalService.addCountry(
			null, CountryTestUtil.randomA2(testCompany.getCompanyId()),
			CountryTestUtil.randomA3(testCompany.getCompanyId()), true, true,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.nextDouble(), true,
			true, false, _serviceContext);

		_region = _regionLocalService.addRegion(
			null, _country.getCountryId(), true, RandomTestUtil.randomString(),
			RandomTestUtil.nextDouble(), RandomTestUtil.randomString(),
			_serviceContext);

		_orderAddress = _addressLocalService.addAddress(
			RandomTestUtil.randomString(), _user.getUserId(),
			AccountEntry.class.getName(), _accountEntry.getAccountEntryId(),
			_country.getCountryId(), 0, _region.getRegionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), false,
			RandomTestUtil.randomString(), true, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			_serviceContext);

		DateConfig displayDateConfig = DateConfig.toDisplayDateConfig(
			RandomTestUtil.nextDate(), _user.getTimeZone());
		DateConfig expirationDateConfig = DateConfig.toExpirationDateConfig(
			RandomTestUtil.nextDate(), _user.getTimeZone());

		_commerceTermEntry =
			_commerceTermEntryLocalService.addCommerceTermEntry(
				RandomTestUtil.randomString(), _user.getUserId(),
				RandomTestUtil.randomBoolean(),
				RandomTestUtil.randomLocaleStringMap(),
				displayDateConfig.getMonth(), displayDateConfig.getDay(),
				displayDateConfig.getYear(), displayDateConfig.getHour(),
				displayDateConfig.getMinute(), expirationDateConfig.getMonth(),
				expirationDateConfig.getDay(), expirationDateConfig.getYear(),
				expirationDateConfig.getHour(),
				expirationDateConfig.getMinute(), true,
				RandomTestUtil.randomLocaleStringMap(),
				RandomTestUtil.randomString(), RandomTestUtil.nextDouble(),
				RandomTestUtil.randomString(), StringPool.BLANK,
				_serviceContext);
	}

	@Test
	public void testGetOrderWithNestedFields() throws Exception {
		User omniadminUser = UserTestUtil.addOmniadminUser();

		String password = RandomTestUtil.randomString();

		_userLocalService.updatePassword(
			omniadminUser.getUserId(), password, password, false, true);

		OrderResource orderResource = OrderResource.builder(
		).authentication(
			omniadminUser.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).parameters(
			"nestedFields", "orderItems,orderItems.shippingAddress"
		).build();

		Order expectedOrder = orderResource.postOrder(
			_randomOrderWithNestedFields(false));

		Order actualOrder = orderResource.getOrder(expectedOrder.getId());

		assertEquals(expectedOrder, actualOrder);

		OrderItem[] expectedOrderItems = expectedOrder.getOrderItems();

		OrderItem[] actualOrderItems = actualOrder.getOrderItems();

		Assert.assertNotNull(actualOrderItems[0].getShippingAddress());

		Assert.assertEquals(
			Arrays.toString(actualOrderItems), expectedOrderItems.length,
			actualOrderItems.length);
	}

	@Override
	@Test
	public void testGetOrdersPage() throws Exception {
		super.testGetOrdersPage();

		_testGetOrdersPageWithFilter();
		_testGetOrdersPageWithOrderAdministratorRole();
		_testGetOrdersPageWithSearch();
	}

	@Ignore
	@Override
	@Test
	public void testGetOrdersPageWithFilterDateTimeEquals() throws Exception {
		super.testGetOrdersPageWithFilterDateTimeEquals();
	}

	@Ignore
	@Override
	@Test
	public void testGetOrdersPageWithFilterStringContains() throws Exception {
		super.testGetOrdersPageWithFilterStringContains();
	}

	@Ignore
	@Override
	@Test
	public void testGetOrdersPageWithFilterStringEquals() throws Exception {

		// Fixes generated test to filter for different order creators

		List<EntityField> entityFields = getEntityFields(
			EntityField.Type.STRING);

		if (entityFields.isEmpty()) {
			return;
		}

		Order order1 = testGetOrdersPage_addOrder(randomOrder());

		@SuppressWarnings("PMD.UnusedLocalVariable")
		Order order2 = testGetOrdersPage_addOrder(randomOrder());

		for (EntityField entityField : entityFields) {
			String entityFieldName = entityField.getName();

			if (entityFieldName.equals("creatorEmailAddress")) {
				Role role = _roleLocalService.getRole(
					testCompany.getCompanyId(), RoleConstants.ADMINISTRATOR);
				User user = UserTestUtil.addUser(
					testCompany.getCompanyId(), testCompany.getUserId(), "test",
					"UserServiceTest." + RandomTestUtil.nextLong() +
						"@liferay.com",
					StringPool.BLANK, LocaleUtil.getDefault(),
					"UserServiceTest", "UserServiceTest", null,
					_serviceContext);

				_userLocalService.addRoleUser(role.getRoleId(), user);

				Order order3 = orderResource.postOrder(randomOrder());

				Page<Order> page = orderResource.getOrdersPage(
					null, getFilterString(entityField, "eq", order3),
					Pagination.of(1, 2), null);

				assertEquals(
					Collections.singletonList(order3),
					(List<Order>)page.getItems());
			}
			else {
				Page<Order> page = orderResource.getOrdersPage(
					null, getFilterString(entityField, "eq", order1),
					Pagination.of(1, 2), null);

				assertEquals(
					Collections.singletonList(order1),
					(List<Order>)page.getItems());
			}
		}
	}

	@Ignore
	@Override
	@Test
	public void testGetOrdersPageWithFilterStringStartsWith() throws Exception {
		super.testGetOrdersPageWithFilterStringStartsWith();
	}

	@Ignore
	@Override
	@Test
	public void testGetOrdersPageWithPagination() throws Exception {
		super.testGetOrdersPageWithPagination();
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLDeleteOrder() throws Exception {
		super.testGraphQLDeleteOrder();
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLDeleteOrderByExternalReferenceCode()
		throws Exception {

		super.testGraphQLDeleteOrderByExternalReferenceCode();
	}

	@Override
	@Test
	public void testPatchOrder() throws Exception {
		super.testPatchOrder();

		_testPatchOrderWithInvalidCommerceAddressIds();
		_testPatchOrderWithManageCommerceOrderPaymentPermissions();
		_testPatchOrderWithManageCommerceOrderPricesPermission();
		_testPatchOrderWithMoreExternalReferenceCodes();
	}

	@Override
	@Test
	public void testPatchOrderByExternalReferenceCode() throws Exception {
		super.testPatchOrderByExternalReferenceCode();

		_testPatchOrderByExternalReferenceCodeWithMoreExternalReferenceCodes();
	}

	@Override
	@Test
	public void testPostOrder() throws Exception {
		super.testPostOrder();

		_testPostOrderBatchWithLazyReferencing();
		_testPostOrderWithBillingAddressAndShippingAddress();
		_testPostOrderWithCreator();
		_testPostOrderWithDateCustomField();
		_testPostOrderWithExistingBillingAddressAndShippingAddress();
		_testPostOrderWithInvalidCommerceAddressIds();
		_testPostOrderWithMoreExternalReferenceCodes();
		_testPostOrderWithOrderItems(
			CommerceOrderConstants.ORDER_STATUS_COMPLETED);
		_testPostOrderWithOrderItems(CommerceOrderConstants.ORDER_STATUS_OPEN);
		_testPostOrderWithShippingMethodExternalReferenceCode();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {
			"currencyCode", "paymentMethod", "printedNote",
			"purchaseOrderNumber"
		};
	}

	@Override
	protected String[] getIgnoredEntityFieldNames() {
		return new String[] {"channelId", "creatorEmailAddress", "orderId"};
	}

	@Override
	protected Order randomOrder() throws Exception {
		return new Order() {
			{
				accountExternalReferenceCode =
					_accountEntry.getExternalReferenceCode();
				accountId = _accountEntry.getAccountEntryId();
				advanceStatus = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				billingAddressId = _orderAddress.getAddressId();
				channelExternalReferenceCode =
					_commerceChannel.getExternalReferenceCode();
				channelId = _commerceChannel.getCommerceChannelId();
				couponCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				createDate = RandomTestUtil.nextDate();
				currencyCode = _commerceCurrency.getCode();
				currencyExternalReferenceCode =
					_commerceCurrency.getExternalReferenceCode();
				currencyId = _commerceCurrency.getCommerceCurrencyId();
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				id = RandomTestUtil.randomLong();
				modifiedDate = RandomTestUtil.nextDate();
				name = RandomTestUtil.randomString();
				paymentMethod = TestCommercePaymentMethod.KEY;
				printedNote = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				purchaseOrderNumber = RandomTestUtil.randomString();
				requestedDeliveryDate = RandomTestUtil.nextDate();
				shippable = RandomTestUtil.randomBoolean();
				shippingAddressId = _orderAddress.getAddressId();
				total = new BigDecimal(RandomTestUtil.randomDouble());
			}
		};
	}

	@Override
	protected Order testDeleteOrder_addOrder() throws Exception {
		return orderResource.postOrder(randomOrder());
	}

	@Override
	protected Order testDeleteOrderByExternalReferenceCode_addOrder()
		throws Exception {

		return orderResource.postOrder(randomOrder());
	}

	@Override
	protected Order testGetOrder_addOrder() throws Exception {
		return orderResource.postOrder(randomOrder());
	}

	@Override
	protected Order testGetOrderByExternalReferenceCode_addOrder()
		throws Exception {

		return orderResource.postOrder(randomOrder());
	}

	@Override
	protected Order testGetOrdersPage_addOrder(Order order) throws Exception {
		return orderResource.postOrder(order);
	}

	@Override
	protected Order testGraphQLOrder_addOrder() throws Exception {
		return orderResource.postOrder(randomOrder());
	}

	@Override
	protected Order testPatchOrder_addOrder() throws Exception {
		return orderResource.postOrder(randomOrder());
	}

	@Override
	protected Order testPatchOrderByExternalReferenceCode_addOrder()
		throws Exception {

		return orderResource.postOrder(randomOrder());
	}

	@Override
	protected Order testPostOrder_addOrder(Order order) throws Exception {
		return orderResource.postOrder(order);
	}

	@Override
	protected Order testPutOrderByExternalReferenceCode_addOrder()
		throws Exception {

		return orderResource.postOrder(randomOrder());
	}

	private CommerceAddress _addCommerceAddress(long accountEntryId)
		throws Exception {

		return _commerceAddressLocalService.addCommerceAddress(
			RandomTestUtil.randomString(), AccountEntry.class.getName(),
			accountEntryId, _country.getCountryId(), _region.getRegionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), StringPool.BLANK,
			CommerceAddressConstants.ADDRESS_TYPE_BILLING_AND_SHIPPING,
			RandomTestUtil.randomString(), _serviceContext);
	}

	private CommerceAddress _addInvalidCommerceAddress() throws Exception {
		User user = UserTestUtil.addUser(testCompany);

		AccountEntry accountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				user.getUserId(), RandomTestUtil.randomString(), null,
				ServiceContextTestUtil.getServiceContext(
					testCompany.getCompanyId(), testGroup.getGroupId(),
					user.getUserId()));

		return _addCommerceAddress(accountEntry.getAccountEntryId());
	}

	private void _assertEquals(int expected, User user) throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			OrderResource orderResource = OrderResource.builder(
			).authentication(
				user.getEmailAddress(), "test"
			).endpoint(
				testCompany.getVirtualHostname(),
				PortalUtil.getPortalServerPort(false), "http"
			).locale(
				LocaleUtil.getDefault()
			).build();

			Page<Order> page = orderResource.getOrdersPage(
				null, null, Pagination.of(1, 10), null);

			Assert.assertEquals(expected, page.getTotalCount());
		}
	}

	private void _assertOrderItemShippingAddressId(
		long commerceOrderId, long shippingAddressId) {

		List<CommerceOrderItem> commerceOrderItems =
			_commerceOrderItemLocalService.getCommerceOrderItems(
				commerceOrderId, QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		CommerceOrderItem commerceOrderItem = commerceOrderItems.get(0);

		Assert.assertEquals(
			shippingAddressId, commerceOrderItem.getShippingAddressId());

		Assert.assertEquals(
			commerceOrderItems.toString(), 1, commerceOrderItems.size());
	}

	private void _assertProblemException(
			String expectedStatus, Order order,
			UnsafeConsumer<Order, Exception> unsafeConsumer)
		throws Exception {

		Problem.ProblemException problemException = Assert.assertThrows(
			Problem.ProblemException.class, () -> unsafeConsumer.accept(order));

		Problem problem = problemException.getProblem();

		Assert.assertEquals(expectedStatus, problem.getStatus());
	}

	private void _assertTotal(long commerceOrderId, BigDecimal expectedTotal)
		throws Exception {

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.getCommerceOrder(commerceOrderId);

		BigDecimal total = commerceOrder.getTotal();

		Assert.assertEquals(
			expectedTotal.doubleValue(), total.doubleValue(), 0);
	}

	private OrderResource _getOrderResource() throws Exception {
		User user = UserTestUtil.addUser(testCompany, _PASSWORD);

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			_accountEntry.getAccountEntryId(), user.getUserId());

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), _accountEntry.getAccountEntryGroupId(),
			_roleLocalService.getRole(
				testCompany.getCompanyId(),
				AccountRoleConstants.REQUIRED_ROLE_NAME_ACCOUNT_ADMINISTRATOR
			).getRoleId());

		_roleLocalService.addUserRole(
			user.getUserId(),
			_roleLocalService.getRole(
				testCompany.getCompanyId(),
				AccountRoleConstants.ROLE_NAME_ORDER_ADMINISTRATOR
			).getRoleId());

		return _getOrderResource(user);
	}

	private OrderResource _getOrderResource(User user) {
		return OrderResource.builder(
		).authentication(
			user.getEmailAddress(), _PASSWORD
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	private OrderItem _randomOrderItem(boolean useUnitOfMeasure)
		throws Exception {

		CPInstance cpInstance = CPTestUtil.addCPInstanceWithRandomSku(
			testGroup.getGroupId());

		return new OrderItem() {
			{
				bookedQuantityId = RandomTestUtil.randomLong();
				deliveryGroup = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				id = RandomTestUtil.randomLong();
				orderExternalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				orderId = RandomTestUtil.randomLong();
				printedNote = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				quantity = BigDecimal.valueOf(RandomTestUtil.randomInt());
				replacedSkuExternalReferenceCode =
					RandomTestUtil.randomString();
				shippable = RandomTestUtil.randomBoolean();
				shippedQuantity = BigDecimal.valueOf(
					RandomTestUtil.randomInt());
				shippingAddressExternalReferenceCode =
					RandomTestUtil.randomString();
				shippingAddressId = _orderAddress.getAddressId();
				skuId = cpInstance.getCPInstanceId();
				subscription = RandomTestUtil.randomBoolean();

				setUnitOfMeasureKey(
					() -> {
						if (!useUnitOfMeasure) {
							return null;
						}

						CPInstanceUnitOfMeasure cpInstanceUnitOfMeasure =
							CPTestUtil.addCPInstanceUnitOfMeasure(
								TestPropsValues.getGroupId(),
								cpInstance.getCPInstanceId(),
								RandomTestUtil.randomString(), BigDecimal.TEN,
								cpInstance.getSku());

						return cpInstanceUnitOfMeasure.getKey();
					});
			}
		};
	}

	private Order _randomOrderWithNestedFields(boolean useUnitOfMeasure)
		throws Exception {

		Order order = randomOrder();

		OrderItem orderItem = _randomOrderItem(useUnitOfMeasure);

		orderItem.setOrderId(order.getId());

		order.setOrderItems(new OrderItem[] {orderItem});

		return order;
	}

	private void _testGetOrdersPageWithFilter() throws Exception {
		Order randomOrder = randomOrder();

		CommerceOrderType commerceOrderType =
			_commerceOrderTypeLocalService.addCommerceOrderType(
				StringUtil.toUpperCase(RandomTestUtil.randomString()),
				TestPropsValues.getUserId(),
				RandomTestUtil.randomLocaleStringMap(),
				RandomTestUtil.randomLocaleStringMap(), true, 1, 1, 1970, 12, 0,
				RandomTestUtil.nextInt(), 0, 0, 0, 0, 0, true, _serviceContext);

		randomOrder.setOrderTypeId(commerceOrderType.getCommerceOrderTypeId());

		Order order = testGetOrdersPage_addOrder(randomOrder);

		Page<Order> page = orderResource.getOrdersPage(
			null,
			StringBundler.concat(
				"(orderTypeExternalReferenceCode eq '",
				commerceOrderType.getExternalReferenceCode(), "')"),
			Pagination.of(1, 10), null);

		Assert.assertEquals(1, page.getTotalCount());

		assertContains(order, (List<Order>)page.getItems());

		order = orderResource.getOrder(order.getId());

		page = orderResource.getOrdersPage(
			null,
			StringBundler.concat(
				"(totalAmount eq ", order.getTotalAmount(), ")"),
			Pagination.of(1, 10), null);

		Assert.assertEquals(1, page.getTotalCount());

		assertContains(order, (List<Order>)page.getItems());

		orderResource.deleteOrder(order.getId());

		_commerceOrderTypeLocalService.deleteCommerceOrderType(
			commerceOrderType);
	}

	private void _testGetOrdersPageWithOrderAdministratorRole()
		throws Exception {

		Order randomOrder1 = randomOrder();

		AccountEntry accountEntry1 = _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, _user.getUserId(), 0,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			RandomTestUtil.randomString() + "@liferay.com", null, null,
			"business", 1, _serviceContext);

		randomOrder1.setAccountExternalReferenceCode(
			accountEntry1.getExternalReferenceCode());
		randomOrder1.setAccountId(accountEntry1.getAccountEntryId());

		randomOrder1.setBillingAddressId(0L);
		randomOrder1.setShippingAddressId(0L);

		testGetOrdersPage_addOrder(randomOrder1);

		Order randomOrder2 = randomOrder();

		AccountEntry accountEntry2 = _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, _user.getUserId(), 0,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			RandomTestUtil.randomString() + "@liferay.com", null, null,
			"business", 1, _serviceContext);

		randomOrder2.setAccountExternalReferenceCode(
			accountEntry2.getExternalReferenceCode());
		randomOrder2.setAccountId(accountEntry2.getAccountEntryId());

		randomOrder2.setBillingAddressId(0L);
		randomOrder2.setShippingAddressId(0L);

		testGetOrdersPage_addOrder(randomOrder2);

		Page<Order> page = orderResource.getOrdersPage(
			null, null, Pagination.of(1, 10), null);

		Assert.assertEquals(2, page.getTotalCount());

		User user = UserTestUtil.addUser(
			testCompany.getCompanyId(), testCompany.getUserId(), "test",
			"UserServiceTest." + RandomTestUtil.nextLong() + "@liferay.com",
			StringPool.BLANK, LocaleUtil.getDefault(), "UserServiceTest",
			"UserServiceTest", null, null);

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry1.getAccountEntryId(), user.getUserId());

		Role role1 = _roleLocalService.getRole(
			testCompany.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ACCOUNT_ORDER_MANAGER);

		UserGroupRole userGroupRole =
			_userGroupRoleLocalService.addUserGroupRole(
				user.getUserId(), accountEntry1.getAccountEntryGroupId(),
				role1.getRoleId());

		_assertEquals(0, user);

		_userGroupRoleLocalService.deleteUserGroupRole(userGroupRole);

		Role role2 = _roleLocalService.getRole(
			testCompany.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ORDER_ADMINISTRATOR);

		_roleLocalService.addUserRole(user.getUserId(), role2.getRoleId());

		_assertEquals(2, user);

		try {
			_resourcePermissionLocalService.removeResourcePermission(
				testCompany.getCompanyId(),
				CommerceOrderConstants.RESOURCE_NAME,
				ResourceConstants.SCOPE_GROUP_TEMPLATE,
				String.valueOf(GroupConstants.DEFAULT_PARENT_GROUP_ID),
				role2.getRoleId(),
				CommerceOrderActionKeys.MANAGE_COMMERCE_ORDERS);
			_resourcePermissionLocalService.removeResourcePermission(
				testCompany.getCompanyId(), CommerceOrder.class.getName(),
				ResourceConstants.SCOPE_COMPANY,
				String.valueOf(testCompany.getCompanyId()), role2.getRoleId(),
				ActionKeys.VIEW);

			_assertEquals(0, user);
		}
		finally {
			_resourcePermissionLocalService.addResourcePermission(
				testCompany.getCompanyId(),
				CommerceOrderConstants.RESOURCE_NAME,
				ResourceConstants.SCOPE_GROUP_TEMPLATE,
				String.valueOf(GroupConstants.DEFAULT_PARENT_GROUP_ID),
				role2.getRoleId(),
				CommerceOrderActionKeys.MANAGE_COMMERCE_ORDERS);
			_resourcePermissionLocalService.addResourcePermission(
				testCompany.getCompanyId(), CommerceOrder.class.getName(),
				ResourceConstants.SCOPE_COMPANY,
				String.valueOf(testCompany.getCompanyId()), role2.getRoleId(),
				ActionKeys.VIEW);
		}
	}

	private void _testGetOrdersPageWithSearch() throws Exception {
		Order randomOrder = randomOrder();

		AccountEntry accountEntry = _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, _user.getUserId(), 0,
			RandomTestUtil.randomString() + "1a2b3c",
			RandomTestUtil.randomString(), null,
			RandomTestUtil.randomString() + "@liferay.com", null, null,
			"business", 1, _serviceContext);

		randomOrder.setAccountExternalReferenceCode(
			accountEntry.getExternalReferenceCode());
		randomOrder.setAccountId(accountEntry.getAccountEntryId());

		randomOrder.setBillingAddressId(0L);
		randomOrder.setShippingAddressId(0L);

		Order order = testGetOrdersPage_addOrder(randomOrder);

		Page<Order> page = orderResource.getOrdersPage(
			"1a2b3c", null, Pagination.of(1, 10), null);

		Assert.assertEquals(1, page.getTotalCount());
		assertContains(order, (List<Order>)page.getItems());
	}

	private void _testPatchOrderByExternalReferenceCodeWithMoreExternalReferenceCodes()
		throws Exception {

		Order postOrder = orderResource.postOrder(randomOrder());

		Order randomPatchOrder = randomPatchOrder();

		Address randomAddress = _addressLocalService.addAddress(
			RandomTestUtil.randomString(), _user.getUserId(),
			AccountEntry.class.getName(), _accountEntry.getAccountEntryId(),
			_country.getCountryId(), 0, _region.getRegionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), false,
			RandomTestUtil.randomString(), true, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			_serviceContext);

		randomPatchOrder.setBillingAddressExternalReferenceCode(
			randomAddress.getExternalReferenceCode());

		randomPatchOrder.setBillingAddressId(0L);
		randomPatchOrder.setDeliveryTermExternalReferenceCode(
			_commerceTermEntry.getExternalReferenceCode());
		randomPatchOrder.setDeliveryTermId(0L);
		randomPatchOrder.setPaymentTermExternalReferenceCode(
			_commerceTermEntry.getExternalReferenceCode());
		randomPatchOrder.setPaymentTermId(0L);
		randomPatchOrder.setShippable(true);
		randomPatchOrder.setShippingAddressExternalReferenceCode(
			randomAddress.getExternalReferenceCode());
		randomPatchOrder.setShippingAddressId(0L);

		Order patchOrder = orderResource.patchOrderByExternalReferenceCode(
			postOrder.getExternalReferenceCode(), randomPatchOrder);

		Order expectedPatchOrder = postOrder.clone();

		BeanTestUtil.copyProperties(randomPatchOrder, expectedPatchOrder);

		Order getOrder = orderResource.getOrderByExternalReferenceCode(
			patchOrder.getExternalReferenceCode());

		assertEquals(expectedPatchOrder, getOrder);
		assertValid(getOrder);
		Assert.assertEquals(
			randomAddress.getAddressId(),
			GetterUtil.getLong(getOrder.getBillingAddressId()));
		Assert.assertEquals(
			randomAddress.getExternalReferenceCode(),
			getOrder.getBillingAddressExternalReferenceCode());
		Assert.assertEquals(
			_commerceTermEntry.getCommerceTermEntryId(),
			GetterUtil.getLong(getOrder.getDeliveryTermId()));
		Assert.assertEquals(
			_commerceTermEntry.getExternalReferenceCode(),
			getOrder.getDeliveryTermExternalReferenceCode());
		Assert.assertEquals(
			_commerceTermEntry.getCommerceTermEntryId(),
			GetterUtil.getLong(getOrder.getPaymentTermId()));
		Assert.assertEquals(
			_commerceTermEntry.getExternalReferenceCode(),
			getOrder.getPaymentTermExternalReferenceCode());
		Assert.assertEquals(
			randomAddress.getAddressId(),
			GetterUtil.getLong(getOrder.getShippingAddressId()));
		Assert.assertEquals(
			randomAddress.getExternalReferenceCode(),
			getOrder.getShippingAddressExternalReferenceCode());
	}

	private void _testPatchOrderWithGraphQL(
			CommerceOrder commerceOrder, boolean errors, BigDecimal total,
			User user)
		throws Exception {

		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		JSONObject jsonObject = JSONUtil.put(
			"query",
			StringBundler.concat(
				"mutation {patchOrder(id: ", commerceOrder.getCommerceOrderId(),
				", order: {channelId: ",
				_commerceChannel.getCommerceChannelId(), ", currencyCode: \"",
				commerceOrder.getCommerceCurrencyCode(), "\", total: ", total,
				"}) {id}}"));

		httpInvoker.body(jsonObject.toString(), "application/json");

		httpInvoker.httpMethod(HttpInvoker.HttpMethod.POST);
		httpInvoker.path(
			StringBundler.concat(
				"http://", testCompany.getVirtualHostname(), ":",
				PortalUtil.getPortalServerPort(false), "/o/graphql"));
		httpInvoker.userNameAndPassword(
			user.getEmailAddress() + ":" + _PASSWORD);

		HttpInvoker.HttpResponse httpResponse = httpInvoker.invoke();

		jsonObject = _jsonFactory.createJSONObject(httpResponse.getContent());

		Assert.assertEquals(errors, jsonObject.has("errors"));

		if (errors) {
			_assertTotal(
				commerceOrder.getCommerceOrderId(), commerceOrder.getTotal());
		}
		else {
			_assertTotal(commerceOrder.getCommerceOrderId(), total);
		}
	}

	private void _testPatchOrderWithInvalidCommerceAddressIds()
		throws Exception {

		CommerceAddress commerceAddress1 = _addInvalidCommerceAddress();

		OrderResource orderResource = _getOrderResource();

		Order postOrder = orderResource.postOrder(randomOrder());

		_assertProblemException(
			"NOT_FOUND",
			new Order() {
				{
					billingAddressId = commerceAddress1.getCommerceAddressId();
				}
			},
			patchOrder -> orderResource.patchOrder(
				postOrder.getId(), patchOrder));
		_assertProblemException(
			"NOT_FOUND",
			new Order() {
				{
					billingAddressExternalReferenceCode =
						commerceAddress1.getExternalReferenceCode();
				}
			},
			patchOrder -> orderResource.patchOrder(
				postOrder.getId(), patchOrder));
		_assertProblemException(
			"NOT_FOUND",
			new Order() {
				{
					shippingAddressId = commerceAddress1.getCommerceAddressId();
				}
			},
			patchOrder -> orderResource.patchOrder(
				postOrder.getId(), patchOrder));
		_assertProblemException(
			"NOT_FOUND",
			new Order() {
				{
					shippingAddressExternalReferenceCode =
						commerceAddress1.getExternalReferenceCode();
				}
			},
			patchOrder -> orderResource.patchOrder(
				postOrder.getId(), patchOrder));

		CPInstance cpInstance = CPTestUtil.addCPInstanceWithRandomSku(
			testGroup.getGroupId(),
			BigDecimal.valueOf(RandomTestUtil.randomDouble()));

		_assertProblemException(
			"NOT_FOUND",
			new Order() {
				{
					orderItems = new OrderItem[] {
						new OrderItem() {
							{
								quantity = BigDecimal.valueOf(
									RandomTestUtil.randomInt(1, 10));
								shippingAddressId =
									commerceAddress1.getCommerceAddressId();
								skuId = cpInstance.getCPInstanceId();
							}
						}
					};
				}
			},
			patchOrder -> orderResource.patchOrder(
				postOrder.getId(), patchOrder));
		_assertProblemException(
			"NOT_FOUND",
			new Order() {
				{
					orderItems = new OrderItem[] {
						new OrderItem() {
							{
								quantity = BigDecimal.valueOf(
									RandomTestUtil.randomInt(1, 10));
								shippingAddressExternalReferenceCode =
									commerceAddress1.getExternalReferenceCode();
								skuId = cpInstance.getCPInstanceId();
							}
						}
					};
				}
			},
			patchOrder -> orderResource.patchOrder(
				postOrder.getId(), patchOrder));

		CommerceAddress commerceAddress2 = _addCommerceAddress(
			_accountEntry.getAccountEntryId());

		Order patchOrder = orderResource.patchOrder(
			postOrder.getId(),
			new Order() {
				{
					shippingAddressId = commerceAddress2.getCommerceAddressId();
				}
			});

		Assert.assertEquals(
			Long.valueOf(commerceAddress2.getCommerceAddressId()),
			patchOrder.getShippingAddressId());

		orderResource.patchOrder(
			postOrder.getId(),
			new Order() {
				{
					orderItems = new OrderItem[] {
						new OrderItem() {
							{
								quantity = BigDecimal.valueOf(
									RandomTestUtil.randomInt(1, 10));
								shippingAddressId =
									commerceAddress2.getCommerceAddressId();
								skuId = cpInstance.getCPInstanceId();
							}
						}
					};
				}
			});

		_assertOrderItemShippingAddressId(
			postOrder.getId(), commerceAddress2.getCommerceAddressId());
	}

	private void _testPatchOrderWithManageCommerceOrderPaymentPermissions()
		throws Exception {

		Order postOrder = orderResource.postOrder(randomOrder());

		_commerceOrderLocalService.updateCommercePaymentMethodKey(
			postOrder.getId(), StringPool.BLANK);

		OrderResource orderResource = _getOrderResource();

		Role role = _roleLocalService.getRole(
			testCompany.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ORDER_ADMINISTRATOR);

		try {
			_resourcePermissionLocalService.removeResourcePermission(
				testCompany.getCompanyId(),
				CommerceOrderConstants.RESOURCE_NAME,
				ResourceConstants.SCOPE_COMPANY,
				String.valueOf(testCompany.getCompanyId()), role.getRoleId(),
				CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_METHODS);
			_resourcePermissionLocalService.removeResourcePermission(
				testCompany.getCompanyId(),
				CommerceOrderConstants.RESOURCE_NAME,
				ResourceConstants.SCOPE_COMPANY,
				String.valueOf(testCompany.getCompanyId()), role.getRoleId(),
				CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES);

			_assertProblemException(
				"FORBIDDEN",
				new Order() {
					{
						paymentMethod = TestCommercePaymentMethod.KEY;
					}
				},
				patchOrder -> orderResource.patchOrder(
					postOrder.getId(), patchOrder));
			_assertProblemException(
				"FORBIDDEN",
				new Order() {
					{
						paymentStatus =
							CommerceOrderPaymentConstants.STATUS_COMPLETED;
					}
				},
				patchOrder -> orderResource.patchOrder(
					postOrder.getId(), patchOrder));

			CommerceOrder commerceOrder =
				_commerceOrderLocalService.getCommerceOrder(postOrder.getId());

			Assert.assertEquals(
				StringPool.BLANK, commerceOrder.getCommercePaymentMethodKey());
			Assert.assertEquals(
				postOrder.getPaymentStatus(),
				Integer.valueOf(commerceOrder.getPaymentStatus()));
		}
		finally {
			_resourcePermissionLocalService.addResourcePermission(
				testCompany.getCompanyId(),
				CommerceOrderConstants.RESOURCE_NAME,
				ResourceConstants.SCOPE_COMPANY,
				String.valueOf(testCompany.getCompanyId()), role.getRoleId(),
				CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_METHODS);
			_resourcePermissionLocalService.addResourcePermission(
				testCompany.getCompanyId(),
				CommerceOrderConstants.RESOURCE_NAME,
				ResourceConstants.SCOPE_COMPANY,
				String.valueOf(testCompany.getCompanyId()), role.getRoleId(),
				CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PAYMENT_STATUSES);
		}

		Order order = new Order() {
			{
				paymentMethod = TestCommercePaymentMethod.KEY;
				paymentStatus = CommerceOrderPaymentConstants.STATUS_COMPLETED;
			}
		};

		Order patchOrder = orderResource.patchOrder(postOrder.getId(), order);

		Assert.assertEquals(
			order.getPaymentMethod(), patchOrder.getPaymentMethod());
		Assert.assertEquals(
			order.getPaymentStatus(), patchOrder.getPaymentStatus());
	}

	private void _testPatchOrderWithManageCommerceOrderPricesPermission()
		throws Exception {

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.addCommerceOrder(
				_user.getUserId(), _commerceChannel.getGroupId(),
				_accountEntry.getAccountEntryId(), _commerceCurrency.getCode(),
				0);

		User user = UserTestUtil.addUser(testCompany, _PASSWORD);

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			_accountEntry.getAccountEntryId(), user.getUserId());

		Role role1 = _roleLocalService.getRole(
			testCompany.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ACCOUNT_BUYER);

		_userGroupRoleLocalService.addUserGroupRole(
			user.getUserId(), _accountEntry.getAccountEntryGroupId(),
			role1.getRoleId());

		OrderResource orderResource = _getOrderResource(user);

		_assertProblemException(
			"FORBIDDEN",
			new Order() {
				{
					total = BigDecimal.valueOf(RandomTestUtil.randomDouble());
				}
			},
			patchOrder -> orderResource.patchOrder(
				commerceOrder.getCommerceOrderId(), patchOrder));

		_assertTotal(
			commerceOrder.getCommerceOrderId(), commerceOrder.getTotal());

		_testPatchOrderWithGraphQL(
			commerceOrder, true,
			BigDecimal.valueOf(RandomTestUtil.randomDouble()), user);

		Role role2 = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role2, CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(testCompany.getCompanyId()),
			CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_PRICES);

		_roleLocalService.addUserRole(user.getUserId(), role2.getRoleId());

		BigDecimal total1 = BigDecimal.valueOf(RandomTestUtil.randomInt());

		orderResource.patchOrder(
			commerceOrder.getCommerceOrderId(),
			new Order() {
				{
					total = total1;
				}
			});

		_assertTotal(commerceOrder.getCommerceOrderId(), total1);

		_testPatchOrderWithGraphQL(
			commerceOrder, false,
			BigDecimal.valueOf(RandomTestUtil.randomInt()), user);
	}

	private void _testPatchOrderWithMoreExternalReferenceCodes()
		throws Exception {

		Order postOrder = orderResource.postOrder(randomOrder());

		Order randomPatchOrder = randomPatchOrder();

		Address randomAddress = _addressLocalService.addAddress(
			RandomTestUtil.randomString(), _user.getUserId(),
			AccountEntry.class.getName(), _accountEntry.getAccountEntryId(),
			_country.getCountryId(), 0, _region.getRegionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), false,
			RandomTestUtil.randomString(), true, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			_serviceContext);

		randomPatchOrder.setBillingAddressExternalReferenceCode(
			randomAddress.getExternalReferenceCode());

		randomPatchOrder.setBillingAddressId(0L);
		randomPatchOrder.setDeliveryTermExternalReferenceCode(
			_commerceTermEntry.getExternalReferenceCode());
		randomPatchOrder.setDeliveryTermId(0L);
		randomPatchOrder.setPaymentTermExternalReferenceCode(
			_commerceTermEntry.getExternalReferenceCode());
		randomPatchOrder.setPaymentTermId(0L);
		randomPatchOrder.setShippable(true);
		randomPatchOrder.setShippingAddressExternalReferenceCode(
			randomAddress.getExternalReferenceCode());
		randomPatchOrder.setShippingAddressId(0L);

		CommerceShippingMethod commerceShippingMethod =
			CommerceTestUtil.addCommerceShippingMethod(
				_user.getUserId(), _commerceChannel.getGroupId());

		randomPatchOrder.setShippingMethodExternalReferenceCode(
			commerceShippingMethod.getExternalReferenceCode());

		Order patchOrder = orderResource.patchOrder(
			postOrder.getId(), randomPatchOrder);

		Order expectedPatchOrder = postOrder.clone();

		BeanTestUtil.copyProperties(randomPatchOrder, expectedPatchOrder);

		Order getOrder = orderResource.getOrder(patchOrder.getId());

		assertEquals(expectedPatchOrder, getOrder);
		assertValid(getOrder);
		Assert.assertEquals(
			randomAddress.getAddressId(),
			GetterUtil.getLong(getOrder.getBillingAddressId()));
		Assert.assertEquals(
			randomAddress.getExternalReferenceCode(),
			getOrder.getBillingAddressExternalReferenceCode());
		Assert.assertEquals(
			_commerceTermEntry.getCommerceTermEntryId(),
			GetterUtil.getLong(getOrder.getDeliveryTermId()));
		Assert.assertEquals(
			_commerceTermEntry.getExternalReferenceCode(),
			getOrder.getDeliveryTermExternalReferenceCode());
		Assert.assertEquals(
			_commerceTermEntry.getCommerceTermEntryId(),
			GetterUtil.getLong(getOrder.getPaymentTermId()));
		Assert.assertEquals(
			_commerceTermEntry.getExternalReferenceCode(),
			getOrder.getPaymentTermExternalReferenceCode());
		Assert.assertEquals(
			randomAddress.getAddressId(),
			GetterUtil.getLong(getOrder.getShippingAddressId()));
		Assert.assertEquals(
			randomAddress.getExternalReferenceCode(),
			getOrder.getShippingAddressExternalReferenceCode());
		Assert.assertEquals(
			commerceShippingMethod.getEngineKey(),
			getOrder.getShippingMethod());
		Assert.assertEquals(
			commerceShippingMethod.getExternalReferenceCode(),
			getOrder.getShippingMethodExternalReferenceCode());
	}

	private void _testPostOrderBatchWithLazyReferencing() throws Exception {
		Order order = _randomOrderWithNestedFields(true);

		Date dateCreated = new Date(
			(System.currentTimeMillis() - Time.YEAR) / Time.SECOND *
				Time.SECOND);

		order.setDateCreated(dateCreated);

		Date dateModified = new Date(
			(System.currentTimeMillis() - Time.DAY) / Time.SECOND *
				Time.SECOND);

		order.setDateModified(dateModified);

		order.setOrderStatus(CommerceOrderConstants.ORDER_STATUS_COMPLETED);
		order.setPaymentStatus(CommerceOrderPaymentConstants.STATUS_COMPLETED);

		JSONObject jsonObject = _jsonFactory.createJSONObject(order.toString());

		jsonObject.put(
			"workflowStatusInfo",
			JSONUtil.put("code", WorkflowConstants.STATUS_APPROVED));

		try (SafeCloseable safeCloseable =
				LazyReferencingTestUtil.setLazyReferencingWithSafeCloseable(
					true)) {

			HttpInvoker.HttpResponse httpResponse =
				orderResource.postOrderBatchHttpResponse(
					null, JSONUtil.putAll(jsonObject));

			Assert.assertEquals(202, httpResponse.getStatusCode());

			waitForFinish(
				"COMPLETED",
				_jsonFactory.createJSONObject(httpResponse.getContent()));
		}

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.getCommerceOrderByExternalReferenceCode(
				order.getExternalReferenceCode(), testCompany.getCompanyId());

		Assert.assertEquals(dateCreated, commerceOrder.getCreateDate());
		Assert.assertEquals(dateModified, commerceOrder.getModifiedDate());
		Assert.assertEquals(
			CommerceOrderConstants.ORDER_STATUS_COMPLETED,
			commerceOrder.getOrderStatus());
		Assert.assertEquals(
			CommerceOrderPaymentConstants.STATUS_COMPLETED,
			commerceOrder.getPaymentStatus());
		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, commerceOrder.getStatus());
	}

	private void _testPostOrderWithBillingAddressAndShippingAddress()
		throws Exception {

		Order randomOrder = randomOrder();

		BillingAddress billingAddress = new BillingAddress() {
			{
				city = RandomTestUtil.randomString();
				countryISOCode = _country.getA2();
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				name = RandomTestUtil.randomString();
				regionISOCode = _region.getRegionCode();
				street1 = RandomTestUtil.randomString();
				zip = RandomTestUtil.randomString();
			}
		};

		randomOrder.setBillingAddress(billingAddress);

		randomOrder.setBillingAddressId(0L);

		ShippingAddress shippingAddress = new ShippingAddress() {
			{
				city = RandomTestUtil.randomString();
				countryISOCode = _country.getA2();
				externalReferenceCode = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				name = RandomTestUtil.randomString();
				regionISOCode = _region.getRegionCode();
				street1 = RandomTestUtil.randomString();
				zip = RandomTestUtil.randomString();
			}
		};

		randomOrder.setShippingAddress(shippingAddress);

		randomOrder.setShippingAddressId(0L);

		Order postOrder = testPostOrder_addOrder(randomOrder);

		Assert.assertEquals(
			billingAddress.getExternalReferenceCode(),
			postOrder.getBillingAddressExternalReferenceCode());
		Assert.assertEquals(
			shippingAddress.getExternalReferenceCode(),
			postOrder.getShippingAddressExternalReferenceCode());
		Assert.assertEquals(
			2,
			_commerceAddressLocalService.getCommerceAddressesCount(
				CommerceOrder.class.getName(), postOrder.getId()));
	}

	private void _testPostOrderWithCreator() throws Exception {
		Role role = _roleLocalService.getRole(
			testCompany.getCompanyId(), RoleConstants.ADMINISTRATOR);
		User user = UserTestUtil.addUser(testCompany, _PASSWORD);

		_roleLocalService.addUserRole(user.getUserId(), role.getRoleId());

		OrderResource orderResource = OrderResource.builder(
		).authentication(
			user.getEmailAddress(), _PASSWORD
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).parameters(
			"nestedFields", "creator"
		).build();

		Order postOrder = orderResource.postOrder(randomOrder());

		Creator creator = postOrder.getCreator();

		Assert.assertEquals(
			user.getExternalReferenceCode(),
			creator.getExternalReferenceCode());
	}

	private void _testPostOrderWithDateCustomField() throws Exception {
		User adminUser = UserTestUtil.getAdminUser(testGroup.getCompanyId());

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(adminUser));

		PrincipalThreadLocal.setName(adminUser.getUserId());

		CommerceOrder commerceOrder = CommerceTestUtil.addB2CCommerceOrder(
			adminUser.getUserId(), _commerceChannel.getGroupId(),
			_commerceCurrency);

		ExpandoTable expandoTable = _expandoTableLocalService.addTable(
			testGroup.getCompanyId(),
			_classNameLocalService.getClassNameId(CommerceOrder.class),
			"CUSTOM_FIELDS");

		ExpandoColumn expandoColumn = _expandoColumnLocalService.addColumn(
			expandoTable.getTableId(), "A" + RandomTestUtil.randomString(),
			ExpandoColumnConstants.DATE);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId());

		serviceContext.setExpandoBridgeAttributes(
			HashMapBuilder.<String, Serializable>put(
				expandoColumn.getName(), new Date()
			).build());

		commerceOrder.setExpandoBridgeAttributes(serviceContext);

		commerceOrder = _commerceOrderLocalService.updateCommerceOrder(
			commerceOrder);

		Assert.assertNotNull(
			_jsonFactory.createJSONObject(
				String.valueOf(
					orderResource.getOrder(
						commerceOrder.getCommerceOrderId()))));
	}

	private void _testPostOrderWithExistingBillingAddressAndShippingAddress()
		throws Exception {

		Order randomOrder = randomOrder();

		randomOrder.setBillingAddress(
			new BillingAddress() {
				{
					city = RandomTestUtil.randomString();
					countryISOCode = _country.getA2();
					externalReferenceCode =
						_orderAddress.getExternalReferenceCode();
					name = RandomTestUtil.randomString();
					regionISOCode = _region.getRegionCode();
					street1 = RandomTestUtil.randomString();
					zip = RandomTestUtil.randomString();
				}
			});
		randomOrder.setBillingAddressId(0L);

		String shippingAddressExternalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			_commerceAddressLocalService.getOrAddEmptyCommerceAddress(
				shippingAddressExternalReferenceCode,
				testCompany.getCompanyId(), _user.getUserId(),
				AccountEntry.class.getName(),
				_accountEntry.getAccountEntryId());
		}

		ShippingAddress shippingAddress = new ShippingAddress() {
			{
				city = RandomTestUtil.randomString();
				countryISOCode = _country.getA2();
				externalReferenceCode = shippingAddressExternalReferenceCode;
				name = RandomTestUtil.randomString();
				regionISOCode = _region.getRegionCode();
				street1 = RandomTestUtil.randomString();
				zip = RandomTestUtil.randomString();
			}
		};

		randomOrder.setShippingAddress(shippingAddress);

		randomOrder.setShippingAddressId(0L);

		Order postOrder = testPostOrder_addOrder(randomOrder);

		Assert.assertEquals(
			_orderAddress.getExternalReferenceCode(),
			postOrder.getBillingAddressExternalReferenceCode());
		Assert.assertEquals(
			0,
			_commerceAddressLocalService.getCommerceAddressesCount(
				CommerceOrder.class.getName(), postOrder.getId()));
		Assert.assertEquals(
			shippingAddressExternalReferenceCode,
			postOrder.getShippingAddressExternalReferenceCode());

		Address address = _addressLocalService.getAddress(
			_orderAddress.getAddressId());

		Assert.assertEquals(_orderAddress.getName(), address.getName());

		CommerceAddress commerceAddress =
			_commerceAddressLocalService.
				fetchCommerceAddressByExternalReferenceCode(
					shippingAddressExternalReferenceCode,
					testCompany.getCompanyId());

		Assert.assertEquals(
			shippingAddress.getName(), commerceAddress.getName());
		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED, commerceAddress.getStatus());
	}

	private void _testPostOrderWithInvalidCommerceAddressIds()
		throws Exception {

		Order order = randomOrder();

		CommerceAddress commerceAddress1 = _addInvalidCommerceAddress();

		order.setBillingAddressId(commerceAddress1.getCommerceAddressId());

		OrderResource orderResource = _getOrderResource();

		_assertProblemException("NOT_FOUND", order, orderResource::postOrder);

		order = randomOrder();

		order.setBillingAddressExternalReferenceCode(
			commerceAddress1.getExternalReferenceCode());
		order.setBillingAddressId(0L);

		_assertProblemException("NOT_FOUND", order, orderResource::postOrder);

		order = randomOrder();

		order.setShippingAddressId(commerceAddress1.getCommerceAddressId());

		_assertProblemException("NOT_FOUND", order, orderResource::postOrder);

		order = randomOrder();

		order.setShippingAddressExternalReferenceCode(
			commerceAddress1.getExternalReferenceCode());
		order.setShippingAddressId(0L);

		_assertProblemException("NOT_FOUND", order, orderResource::postOrder);

		CommerceAddress commerceAddress2 = _addCommerceAddress(
			_accountEntry.getAccountEntryId());

		order = randomOrder();

		order.setBillingAddressId(commerceAddress2.getCommerceAddressId());
		order.setShippingAddressId(commerceAddress2.getCommerceAddressId());

		Order postOrder = orderResource.postOrder(order);

		Assert.assertEquals(
			Long.valueOf(commerceAddress2.getCommerceAddressId()),
			postOrder.getBillingAddressId());
		Assert.assertEquals(
			Long.valueOf(commerceAddress2.getCommerceAddressId()),
			postOrder.getShippingAddressId());
	}

	private void _testPostOrderWithMoreExternalReferenceCodes()
		throws Exception {

		Order randomOrder = randomOrder();

		randomOrder.setBillingAddressExternalReferenceCode(
			_orderAddress.getExternalReferenceCode());
		randomOrder.setBillingAddressId(0L);
		randomOrder.setDeliveryTermExternalReferenceCode(
			_commerceTermEntry.getExternalReferenceCode());
		randomOrder.setDeliveryTermId(0L);
		randomOrder.setPaymentTermExternalReferenceCode(
			_commerceTermEntry.getExternalReferenceCode());
		randomOrder.setPaymentTermId(0L);
		randomOrder.setShippable(true);
		randomOrder.setShippingAddressExternalReferenceCode(
			_orderAddress.getExternalReferenceCode());
		randomOrder.setShippingAddressId(0L);

		Order postOrder = testPostOrder_addOrder(randomOrder);

		randomOrder.setBillingAddressId(_orderAddress.getAddressId());
		randomOrder.setDeliveryTermId(
			_commerceTermEntry.getCommerceTermEntryId());
		randomOrder.setPaymentTermId(
			_commerceTermEntry.getCommerceTermEntryId());
		randomOrder.setShippingAddressId(_orderAddress.getAddressId());

		assertEquals(randomOrder, postOrder);
		assertValid(postOrder);
		Assert.assertEquals(
			_orderAddress.getAddressId(),
			GetterUtil.getLong(postOrder.getBillingAddressId()));
		Assert.assertEquals(
			_orderAddress.getExternalReferenceCode(),
			postOrder.getBillingAddressExternalReferenceCode());
		Assert.assertEquals(
			_commerceTermEntry.getCommerceTermEntryId(),
			GetterUtil.getLong(postOrder.getDeliveryTermId()));
		Assert.assertEquals(
			_commerceTermEntry.getExternalReferenceCode(),
			postOrder.getDeliveryTermExternalReferenceCode());
		Assert.assertEquals(
			_commerceTermEntry.getCommerceTermEntryId(),
			GetterUtil.getLong(postOrder.getPaymentTermId()));
		Assert.assertEquals(
			_commerceTermEntry.getExternalReferenceCode(),
			postOrder.getPaymentTermExternalReferenceCode());
		Assert.assertEquals(
			_orderAddress.getAddressId(),
			GetterUtil.getLong(postOrder.getShippingAddressId()));
		Assert.assertEquals(
			_orderAddress.getExternalReferenceCode(),
			postOrder.getShippingAddressExternalReferenceCode());
	}

	private void _testPostOrderWithOrderItems(int commerceOrderStatus)
		throws Exception {

		Order order = _randomOrderWithNestedFields(true);

		order.setOrderStatus(commerceOrderStatus);

		Order postOrder = testPostOrder_addOrder(order);

		Order getOrder = orderResource.getOrder(postOrder.getId());

		assertEquals(postOrder, getOrder);
		assertValid(getOrder);

		List<CommerceOrderItem> commerceOrderItems =
			_commerceOrderItemLocalService.getCommerceOrderItems(
				getOrder.getId(), QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		for (CommerceOrderItem commerceOrderItem : commerceOrderItems) {
			Assert.assertEquals(
				BigDecimal.TEN,
				commerceOrderItem.getUnitOfMeasureIncrementalOrderQuantity());
		}
	}

	private void _testPostOrderWithShippingMethodExternalReferenceCode()
		throws Exception {

		Order randomOrder = randomOrder();

		randomOrder.setShippingMethodExternalReferenceCode(
			RandomTestUtil.randomString());

		assertHttpResponseStatusCode(
			404, orderResource.postOrderHttpResponse(randomOrder));

		CommerceChannel commerceChannel =
			_commerceChannelLocalService.addCommerceChannel(
				RandomTestUtil.randomString(),
				AccountConstants.ACCOUNT_ENTRY_ID_DEFAULT,
				testGroup.getGroupId(), RandomTestUtil.randomString(),
				CommerceChannelConstants.CHANNEL_TYPE_SITE, null,
				_commerceCurrency.getCode(), _serviceContext);

		CommerceShippingMethod commerceShippingMethod =
			CommerceTestUtil.addCommerceShippingMethod(
				_user.getUserId(), commerceChannel.getGroupId());

		randomOrder.setShippingMethodExternalReferenceCode(
			commerceShippingMethod.getExternalReferenceCode());

		assertHttpResponseStatusCode(
			404, orderResource.postOrderHttpResponse(randomOrder));

		commerceShippingMethod = CommerceTestUtil.addCommerceShippingMethod(
			_user.getUserId(), _commerceChannel.getGroupId());

		randomOrder.setShippingMethodExternalReferenceCode(
			commerceShippingMethod.getExternalReferenceCode());

		Order postOrder = testPostOrder_addOrder(randomOrder);

		Assert.assertEquals(
			commerceShippingMethod.getEngineKey(),
			postOrder.getShippingMethod());
		Assert.assertEquals(
			commerceShippingMethod.getExternalReferenceCode(),
			postOrder.getShippingMethodExternalReferenceCode());
	}

	private static final String _PASSWORD = RandomTestUtil.randomString();

	private AccountEntry _accountEntry;

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	@Inject
	private AddressLocalService _addressLocalService;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@Inject
	private CommerceAddressLocalService _commerceAddressLocalService;

	private CommerceChannel _commerceChannel;

	@Inject
	private CommerceChannelLocalService _commerceChannelLocalService;

	private CommerceCurrency _commerceCurrency;

	@Inject
	private CommerceOrderItemLocalService _commerceOrderItemLocalService;

	@Inject
	private CommerceOrderLocalService _commerceOrderLocalService;

	@Inject
	private CommerceOrderTypeLocalService _commerceOrderTypeLocalService;

	private CommerceTermEntry _commerceTermEntry;

	@Inject
	private CommerceTermEntryLocalService _commerceTermEntryLocalService;

	private Country _country;

	@Inject
	private CountryLocalService _countryLocalService;

	@Inject
	private ExpandoColumnLocalService _expandoColumnLocalService;

	@Inject
	private ExpandoTableLocalService _expandoTableLocalService;

	@Inject
	private JSONFactory _jsonFactory;

	private Address _orderAddress;
	private Region _region;

	@Inject
	private RegionLocalService _regionLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	private ServiceContext _serviceContext;
	private User _user;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}