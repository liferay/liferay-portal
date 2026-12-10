/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.shipment.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.constants.CommerceShipmentConstants;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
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
import com.liferay.commerce.service.CommerceShipmentItemLocalServiceUtil;
import com.liferay.commerce.service.CommerceShipmentLocalService;
import com.liferay.commerce.service.CommerceShipmentLocalServiceUtil;
import com.liferay.commerce.test.util.CommerceInventoryTestUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.exportimport.test.util.LazyReferencingTestUtil;
import com.liferay.headless.batch.engine.client.http.HttpInvoker;
import com.liferay.headless.commerce.admin.shipment.client.dto.v1_0.Creator;
import com.liferay.headless.commerce.admin.shipment.client.dto.v1_0.Shipment;
import com.liferay.headless.commerce.admin.shipment.client.dto.v1_0.ShippingAddress;
import com.liferay.headless.commerce.admin.shipment.client.pagination.Page;
import com.liferay.headless.commerce.admin.shipment.client.pagination.Pagination;
import com.liferay.headless.commerce.admin.shipment.client.resource.v1_0.ShipmentResource;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Country;
import com.liferay.portal.kernel.model.Region;
import com.liferay.portal.kernel.model.SystemEvent;
import com.liferay.portal.kernel.model.SystemEventConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.SystemEventLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.odata.entity.EntityField;
import com.liferay.portal.test.rule.Inject;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Andrea Sbarra
 * @author Alessio Antonio Rendina
 */
@RunWith(Arquillian.class)
public class ShipmentResourceTest extends BaseShipmentResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_user = UserTestUtil.addUser(testCompany);

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(_user));

		PrincipalThreadLocal.setName(_user.getUserId());

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			testCompany.getCompanyId(), testGroup.getGroupId(),
			_user.getUserId());

		_commerceCurrency = CommerceCurrencyTestUtil.addCommerceCurrency(
			testCompany.getCompanyId());

		_commerceChannel = CommerceTestUtil.addCommerceChannel(
			testGroup.getGroupId(), _commerceCurrency.getCode());

		BigDecimal value = BigDecimal.valueOf(RandomTestUtil.nextDouble());

		_commerceOrder = CommerceTestUtil.addB2CCommerceOrder(
			_user.getUserId(), _commerceChannel.getGroupId(),
			_commerceCurrency.getCommerceCurrencyId());

		_commerceOrder = CommerceTestUtil.addCommerceOrderShippingDetails(
			_commerceOrder, value);
	}

	@Override
	@Test
	public void testDeleteShipment() throws Exception {
		super.testDeleteShipment();

		_testDeleteShipmentWithSystemEvent();
	}

	@Override
	@Test
	public void testDeleteShipmentByExternalReferenceCode() throws Exception {
	}

	@Override
	@Test
	public void testGetShipment() throws Exception {
		super.testGetShipment();

		_testGetShipmentWithOrder();
		_testGetShipmentWithoutShipmentItems();
	}

	@Override
	@Test
	public void testGetShipmentByExternalReferenceCode() throws Exception {
	}

	@Override
	@Test
	public void testGetShipmentsPage() throws Exception {
		super.testGetShipmentsPage();

		_testGetShipmentsPageWithFilter();
	}

	@Override
	@Test
	public void testPatchShipmentByExternalReferenceCode() throws Exception {
	}

	@Override
	@Test
	public void testPostShipment() throws Exception {
		super.testPostShipment();

		_testPostShipmentBatchWithLazyReferencing();
		_testPostShipmentWithCreator();
		_testPostShipmentWithMoreExternalReferenceCodes();
		_testPostShipmentWithShippingMethodExternalReferenceCode();
	}

	@Override
	@Test
	public void testPutShipmentByExternalReferenceCode() throws Exception {
		super.testPutShipmentByExternalReferenceCode();

		_testPutShipmentByExternalReferenceCodeWithNonexistentOrderExternalReferenceCode();
		_testPutShipmentByExternalReferenceCodeWithOrderExternalReferenceCode();
	}

	@Ignore
	@Override
	@Test
	public void testVulcanCRUDItemDelegateGetItem() throws Exception {
		super.testVulcanCRUDItemDelegateGetItem();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {
			"accountId", "shippingAddressId", "shippingMethodId",
			"shippingOptionName"
		};
	}

	@Override
	protected Collection<EntityField> getEntityFields() throws Exception {
		return new ArrayList<>();
	}

	@Override
	protected Shipment randomShipment() throws Exception {
		return new Shipment() {
			{
				accountId = _commerceOrder.getCommerceAccountId();
				carrier = StringUtil.toLowerCase(RandomTestUtil.randomString());
				createDate = RandomTestUtil.nextDate();
				expectedDate = RandomTestUtil.nextDate();
				externalReferenceCode = RandomTestUtil.randomString();
				modifiedDate = RandomTestUtil.nextDate();
				orderId = _commerceOrder.getCommerceOrderId();
				shippingAddressId = _commerceOrder.getShippingAddressId();
				shippingDate = RandomTestUtil.nextDate();
				shippingMethodId = _commerceOrder.getCommerceShippingMethodId();
				shippingOptionName = _commerceOrder.getShippingOptionName();
				trackingNumber = StringUtil.toLowerCase(
					RandomTestUtil.randomString());
				userName = _commerceOrder.getUserName();
			}
		};
	}

	@Override
	protected Shipment testDeleteShipment_addShipment() throws Exception {
		return _addShipment(null);
	}

	@Override
	protected Shipment testDeleteShipmentByExternalReferenceCode_addShipment()
		throws Exception {

		return _addShipment(null);
	}

	@Override
	protected Shipment testGetShipment_addShipment() throws Exception {
		return _addShipment(null);
	}

	@Override
	protected Shipment testGetShipmentByExternalReferenceCode_addShipment()
		throws Exception {

		return _addShipment(null);
	}

	@Override
	protected Shipment testGetShipmentPermissionsPage_addShipment()
		throws Exception {

		return _addShipment(null);
	}

	@Override
	protected Shipment testGetShipmentsPage_addShipment(Shipment shipment)
		throws Exception {

		return _addShipment(shipment.getExternalReferenceCode());
	}

	@Override
	protected Shipment testGraphQLShipment_addShipment() throws Exception {
		return _addShipment(null);
	}

	@Override
	protected Shipment testGraphQLShipment_addShipment(Shipment shipment)
		throws Exception {

		return _addShipment(shipment.getExternalReferenceCode());
	}

	@Override
	protected Shipment testPatchShipment_addShipment() throws Exception {
		return _addShipment(null);
	}

	@Override
	protected Shipment testPatchShipmentByExternalReferenceCode_addShipment()
		throws Exception {

		return _addShipment(null);
	}

	@Override
	protected Shipment testPostShipment_addPermissionsShipment(
			Shipment shipment)
		throws Exception {

		return _addShipment(shipment, permissionsShipmentResource);
	}

	@Override
	protected Shipment testPostShipment_addShipment(Shipment shipment)
		throws Exception {

		return _addShipment(shipment.getExternalReferenceCode());
	}

	@Override
	protected Shipment
			testPostShipmentByExternalReferenceCodeStatusDelivered_addShipment(
				Shipment shipment)
		throws Exception {

		return _addShipment(shipment.getExternalReferenceCode());
	}

	@Override
	protected Shipment
			testPostShipmentByExternalReferenceCodeStatusFinishProcessing_addShipment(
				Shipment shipment)
		throws Exception {

		return _addShipment(shipment.getExternalReferenceCode());
	}

	@Override
	protected Shipment
			testPostShipmentByExternalReferenceCodeStatusShipped_addShipment(
				Shipment shipment)
		throws Exception {

		return _addShipment(shipment.getExternalReferenceCode());
	}

	@Override
	protected Shipment testPostShipmentStatusDelivered_addShipment(
			Shipment shipment)
		throws Exception {

		return _addShipment(shipment.getExternalReferenceCode());
	}

	@Override
	protected Shipment testPostShipmentStatusFinishProcessing_addShipment(
			Shipment shipment)
		throws Exception {

		return _addShipment(shipment.getExternalReferenceCode());
	}

	@Override
	protected Shipment testPostShipmentStatusShipped_addShipment(
			Shipment shipment)
		throws Exception {

		return _addShipment(shipment.getExternalReferenceCode());
	}

	@Override
	protected Shipment testPutShipmentByExternalReferenceCode_addShipment()
		throws Exception {

		return _addShipment(null);
	}

	@Override
	protected Shipment testPutShipmentPermissionsPage_addShipment()
		throws Exception {

		return _addShipment(null);
	}

	private Shipment _addShipment(
			Shipment shipment, ShipmentResource shipmentResource)
		throws Exception {

		Shipment postShipment = shipmentResource.postShipment(shipment);

		_commerceShipments.add(
			CommerceShipmentLocalServiceUtil.getCommerceShipment(
				postShipment.getId()));

		return postShipment;
	}

	private Shipment _addShipment(String externalReferenceCode)
		throws Exception {

		_commerceShipment =
			CommerceShipmentLocalServiceUtil.addCommerceShipment(
				externalReferenceCode, _commerceOrder.getGroupId(),
				_commerceOrder.getCommerceAccountId(),
				_commerceOrder.getShippingAddressId(),
				_commerceOrder.getCommerceShippingMethodId(),
				_commerceOrder.getShippingOptionName(), _serviceContext);

		_commerceShipments.add(_commerceShipment);

		return _toShipment(_commerceShipment);
	}

	private ShippingAddress _randomShippingAddress() throws Exception {
		CommerceAddress commerceAddress = _commerceOrder.getShippingAddress();

		Country country = commerceAddress.getCountry();
		Region region = commerceAddress.getRegion();

		return new ShippingAddress() {
			{
				city = RandomTestUtil.randomString();
				countryISOCode = country.getA2();
				description = RandomTestUtil.randomString();
				externalReferenceCode = RandomTestUtil.randomString();
				latitude = RandomTestUtil.randomDouble();
				longitude = RandomTestUtil.randomDouble();
				name = RandomTestUtil.randomString();
				phoneNumber = RandomTestUtil.randomString();
				regionISOCode = region.getRegionCode();
				street1 = RandomTestUtil.randomString();
				street2 = RandomTestUtil.randomString();
				street3 = RandomTestUtil.randomString();
				zip = RandomTestUtil.randomString();
			}
		};
	}

	private void _testDeleteShipmentWithSystemEvent() throws Exception {
		Shipment shipment = testDeleteShipment_addShipment();

		shipmentResource.deleteShipment(shipment.getId());

		List<SystemEvent> systemEvents =
			_systemEventLocalService.getSystemEvents(
				0, PortalUtil.getClassNameId(CommerceShipment.class),
				shipment.getId(), SystemEventConstants.TYPE_DELETE);

		SystemEvent systemEvent = systemEvents.get(0);

		Assert.assertEquals(
			shipment.getExternalReferenceCode(),
			systemEvent.getClassExternalReferenceCode());

		Assert.assertEquals(systemEvents.toString(), 1, systemEvents.size());
	}

	private void _testGetShipmentWithOrder() throws Exception {
		CommerceInventoryWarehouse commerceInventoryWarehouse =
			CommerceInventoryTestUtil.addCommerceInventoryWarehouse(
				_serviceContext);

		CommerceTestUtil.addWarehouseCommerceChannelRel(
			commerceInventoryWarehouse.getCommerceInventoryWarehouseId(),
			_commerceChannel.getCommerceChannelId());

		CPInstance cpInstance = CPTestUtil.addCPInstanceWithRandomSku(
			testGroup.getGroupId(),
			BigDecimal.valueOf(RandomTestUtil.randomDouble()));

		CommerceInventoryTestUtil.addCommerceInventoryWarehouseItem(
			_user.getUserId(), commerceInventoryWarehouse,
			BigDecimal.valueOf(100), cpInstance.getSku(), StringPool.BLANK);

		CommerceOrder commerceOrder = CommerceTestUtil.addB2CCommerceOrder(
			_user.getUserId(), _commerceChannel.getGroupId(),
			_commerceCurrency.getCommerceCurrencyId());

		_commerceOrders.add(commerceOrder);

		CommerceOrderItem commerceOrderItem =
			CommerceTestUtil.addCommerceOrderItem(
				commerceOrder.getCommerceOrderId(),
				cpInstance.getCPInstanceId(), BigDecimal.ONE);

		Shipment shipment = _addShipment(null);

		CommerceShipmentItemLocalServiceUtil.addCommerceShipmentItem(
			null, shipment.getId(), commerceOrderItem.getCommerceOrderItemId(),
			commerceInventoryWarehouse.getCommerceInventoryWarehouseId(),
			BigDecimal.ONE, null, false, _serviceContext);

		Shipment getShipment = shipmentResource.getShipment(shipment.getId());

		Assert.assertEquals(
			commerceOrder.getExternalReferenceCode(),
			getShipment.getOrderExternalReferenceCode());
		Assert.assertEquals(
			Long.valueOf(commerceOrder.getCommerceOrderId()),
			getShipment.getOrderId());
	}

	private void _testGetShipmentWithoutShipmentItems() throws Exception {
		Shipment shipment = _addShipment(null);

		Shipment getShipment = shipmentResource.getShipment(shipment.getId());

		Assert.assertNull(getShipment.getOrderExternalReferenceCode());
		Assert.assertNull(getShipment.getOrderId());
	}

	private void _testGetShipmentsPageWithFilter() throws Exception {
		Shipment shipment = _addShipment(
			"ERC-" + RandomTestUtil.randomString());

		Page<Shipment> shipmentsPage = shipmentResource.getShipmentsPage(
			null,
			"externalReferenceCode eq '" + shipment.getExternalReferenceCode() +
				"'",
			Pagination.of(1, 10), null);

		assertEquals(
			Collections.singletonList(shipment),
			(List<Shipment>)shipmentsPage.getItems());
		Assert.assertEquals(1, shipmentsPage.getTotalCount());
	}

	private void _testPostShipmentBatchWithLazyReferencing() throws Exception {
		Shipment shipment = randomShipment();

		Date dateCreated = new Date(
			(System.currentTimeMillis() - Time.YEAR) / Time.SECOND *
				Time.SECOND);

		shipment.setDateCreated(dateCreated);

		Date dateModified = new Date(
			(System.currentTimeMillis() - Time.DAY) / Time.SECOND *
				Time.SECOND);

		shipment.setDateModified(dateModified);

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			shipment.toString());

		jsonObject.put(
			"status",
			JSONUtil.put(
				"code", CommerceShipmentConstants.SHIPMENT_STATUS_DELIVERED));

		try (SafeCloseable safeCloseable =
				LazyReferencingTestUtil.setLazyReferencingWithSafeCloseable(
					true)) {

			HttpInvoker.HttpResponse httpResponse =
				importTaskResource.postImportTaskHttpResponse(
					"com.liferay.headless.commerce.admin.shipment.dto.v1_0." +
						"Shipment",
					null, null, null, null, null, null, null, null,
					JSONUtil.putAll(jsonObject));

			Assert.assertEquals(200, httpResponse.getStatusCode());

			waitForFinish(
				"COMPLETED",
				JSONFactoryUtil.createJSONObject(httpResponse.getContent()));
		}

		CommerceShipment commerceShipment =
			_commerceShipmentLocalService.
				getCommerceShipmentByExternalReferenceCode(
					shipment.getExternalReferenceCode(),
					testCompany.getCompanyId());

		Assert.assertEquals(dateCreated, commerceShipment.getCreateDate());
		Assert.assertEquals(dateModified, commerceShipment.getModifiedDate());
		Assert.assertEquals(
			CommerceShipmentConstants.SHIPMENT_STATUS_DELIVERED,
			commerceShipment.getStatus());
	}

	private void _testPostShipmentWithCreator() throws Exception {
		String password = RandomTestUtil.randomString();
		User user = UserTestUtil.addCompanyAdminUser(testCompany);

		_userLocalService.updatePassword(
			user.getUserId(), password, password, false, true);

		ShipmentResource shipmentResource = ShipmentResource.builder(
		).authentication(
			user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).parameters(
			"nestedFields", "creator"
		).build();

		Shipment postShipment = _addShipment(
			randomShipment(), shipmentResource);

		Creator creator = postShipment.getCreator();

		Assert.assertEquals(
			user.getExternalReferenceCode(),
			creator.getExternalReferenceCode());
	}

	private void _testPostShipmentWithMoreExternalReferenceCodes()
		throws Exception {

		Shipment randomShipment = randomShipment();

		randomShipment.setOrderExternalReferenceCode(
			_commerceOrder.getExternalReferenceCode());
		randomShipment.setOrderId(0L);

		ShippingAddress randomShippingAddress = _randomShippingAddress();

		randomShippingAddress.setExternalReferenceCode(
			RandomTestUtil.randomString());
		randomShippingAddress.setId(0L);

		randomShipment.setShippingAddress(randomShippingAddress);

		randomShipment.setShippingAddressId(0L);

		Shipment postShipment = shipmentResource.postShipment(randomShipment);

		Assert.assertEquals(
			randomShipment.getAccountId(), postShipment.getAccountId());
		Assert.assertEquals(
			randomShippingAddress.getExternalReferenceCode(),
			postShipment.getShippingAddressExternalReferenceCode());
		Assert.assertEquals(
			randomShipment.getShippingMethodId(),
			postShipment.getShippingMethodId());

		ShippingAddress getShippingAddress = _toShippingAddress(
			_commerceAddressLocalService.getCommerceAddress(
				postShipment.getShippingAddressId()));

		Assert.assertEquals(
			randomShippingAddress.getExternalReferenceCode(),
			getShippingAddress.getExternalReferenceCode());
	}

	private void _testPostShipmentWithShippingMethodExternalReferenceCode()
		throws Exception {

		Shipment randomShipment = randomShipment();

		randomShipment.setShippingMethodExternalReferenceCode(
			RandomTestUtil.randomString());

		assertHttpResponseStatusCode(
			404, shipmentResource.postShipmentHttpResponse(randomShipment));

		CommerceChannel commerceChannel = CommerceTestUtil.addCommerceChannel(
			testGroup.getGroupId(), _commerceCurrency.getCode());

		CommerceShippingMethod commerceShippingMethod =
			CommerceTestUtil.addCommerceShippingMethod(
				_user.getUserId(), commerceChannel.getGroupId());

		randomShipment.setShippingMethodExternalReferenceCode(
			commerceShippingMethod.getExternalReferenceCode());

		assertHttpResponseStatusCode(
			404, shipmentResource.postShipmentHttpResponse(randomShipment));

		commerceShippingMethod = CommerceTestUtil.addCommerceShippingMethod(
			_user.getUserId(), _commerceChannel.getGroupId(),
			RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(), true,
			RandomTestUtil.randomString());

		randomShipment.setShippingMethodExternalReferenceCode(
			commerceShippingMethod.getExternalReferenceCode());

		Shipment postShipment = shipmentResource.postShipment(randomShipment);

		Assert.assertEquals(
			commerceShippingMethod.getExternalReferenceCode(),
			postShipment.getShippingMethodExternalReferenceCode());
		Assert.assertEquals(
			Long.valueOf(commerceShippingMethod.getCommerceShippingMethodId()),
			postShipment.getShippingMethodId());
	}

	private void _testPutShipmentByExternalReferenceCodeWithNonexistentOrderExternalReferenceCode()
		throws Exception {

		Shipment randomShipment = randomShipment();

		randomShipment.setOrderExternalReferenceCode(
			RandomTestUtil.randomString());
		randomShipment.setOrderId(0L);

		assertHttpResponseStatusCode(
			404,
			shipmentResource.putShipmentByExternalReferenceCodeHttpResponse(
				RandomTestUtil.randomString(), randomShipment));
	}

	private void _testPutShipmentByExternalReferenceCodeWithOrderExternalReferenceCode()
		throws Exception {

		Shipment randomShipment = randomShipment();

		randomShipment.setExternalReferenceCode((String)null);
		randomShipment.setOrderExternalReferenceCode(
			_commerceOrder.getExternalReferenceCode());
		randomShipment.setOrderId(0L);

		String externalReferenceCode = RandomTestUtil.randomString();

		Shipment putShipment =
			shipmentResource.putShipmentByExternalReferenceCode(
				externalReferenceCode, randomShipment);

		_commerceShipments.add(
			CommerceShipmentLocalServiceUtil.getCommerceShipment(
				putShipment.getId()));

		Assert.assertEquals(
			randomShipment.getAccountId(), putShipment.getAccountId());
		Assert.assertEquals(
			externalReferenceCode, putShipment.getExternalReferenceCode());
		Assert.assertEquals(
			randomShipment.getShippingMethodId(),
			putShipment.getShippingMethodId());
	}

	private Shipment _toShipment(CommerceShipment commerceShipment)
		throws Exception {

		return new Shipment() {
			{
				accountId = commerceShipment.getCommerceAccountId();
				carrier = commerceShipment.getCarrier();
				createDate = commerceShipment.getCreateDate();
				dateCreated = commerceShipment.getCreateDate();
				dateModified = commerceShipment.getModifiedDate();
				expectedDate = commerceShipment.getExpectedDate();
				externalReferenceCode =
					commerceShipment.getExternalReferenceCode();
				id = commerceShipment.getCommerceShipmentId();
				modifiedDate = commerceShipment.getModifiedDate();
				shippingAddressId = commerceShipment.getCommerceAddressId();
				shippingDate = commerceShipment.getShippingDate();
				shippingMethodId =
					commerceShipment.getCommerceShippingMethodId();
				shippingOptionName = commerceShipment.getShippingOptionName();
				trackingNumber = commerceShipment.getTrackingNumber();
				userName = commerceShipment.getUserName();
			}
		};
	}

	private ShippingAddress _toShippingAddress(CommerceAddress commerceAddress)
		throws Exception {

		Country country = commerceAddress.getCountry();
		Region region = commerceAddress.getRegion();

		return new ShippingAddress() {
			{
				city = commerceAddress.getCity();
				countryISOCode = country.getA2();
				description = commerceAddress.getDescription();
				externalReferenceCode =
					commerceAddress.getExternalReferenceCode();
				id = commerceAddress.getCommerceAddressId();
				latitude = commerceAddress.getLatitude();
				longitude = commerceAddress.getLongitude();
				name = commerceAddress.getName();
				phoneNumber = commerceAddress.getPhoneNumber();
				regionISOCode = region.getRegionCode();
				street1 = commerceAddress.getStreet1();
				street2 = commerceAddress.getStreet2();
				street3 = commerceAddress.getStreet3();
				zip = commerceAddress.getZip();
			}
		};
	}

	@Inject
	private CommerceAddressLocalService _commerceAddressLocalService;

	@DeleteAfterTestRun
	private CommerceChannel _commerceChannel;

	@DeleteAfterTestRun
	private CommerceCurrency _commerceCurrency;

	@DeleteAfterTestRun
	private CommerceOrder _commerceOrder;

	@DeleteAfterTestRun
	private final List<CommerceOrder> _commerceOrders = new ArrayList<>();

	@DeleteAfterTestRun
	private CommerceShipment _commerceShipment;

	@Inject
	private CommerceShipmentLocalService _commerceShipmentLocalService;

	@DeleteAfterTestRun
	private final List<CommerceShipment> _commerceShipments = new ArrayList<>();

	private ServiceContext _serviceContext;

	@Inject
	private SystemEventLocalService _systemEventLocalService;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}