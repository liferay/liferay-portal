/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.inventory.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.inventory.model.CommerceInventoryWarehouse;
import com.liferay.commerce.inventory.service.CommerceInventoryWarehouseLocalService;
import com.liferay.headless.commerce.admin.inventory.client.dto.v1_0.Creator;
import com.liferay.headless.commerce.admin.inventory.client.dto.v1_0.Warehouse;
import com.liferay.headless.commerce.admin.inventory.client.dto.v1_0.WarehouseItem;
import com.liferay.headless.commerce.admin.inventory.client.pagination.Page;
import com.liferay.headless.commerce.admin.inventory.client.pagination.Pagination;
import com.liferay.headless.commerce.admin.inventory.client.resource.v1_0.WarehouseResource;
import com.liferay.headless.commerce.core.util.LanguageUtils;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Crescenzo Rega
 */
@RunWith(Arquillian.class)
public class WarehouseResourceTest extends BaseWarehouseResourceTestCase {

	@After
	@Override
	public void tearDown() throws Exception {
		super.tearDown();

		for (Long warehouseId : _warehouseIds) {
			CommerceInventoryWarehouse commerceInventoryWarehouse =
				_commerceInventoryWarehouseLocalService.
					fetchCommerceInventoryWarehouse(warehouseId);

			if (commerceInventoryWarehouse == null) {
				continue;
			}

			_commerceInventoryWarehouseLocalService.
				deleteCommerceInventoryWarehouse(commerceInventoryWarehouse);
		}
	}

	@Override
	@Test
	public void testGetWarehousesPage() throws Exception {
		super.testGetWarehousesPage();

		_testGetWarehousesPageWithFilter();
		_testGetWarehousesPageWithSearch();
	}

	@Override
	@Test
	public void testPatchWarehouseByExternalReferenceCode() throws Exception {
		Warehouse postWarehouse = _addWarehouse(randomWarehouse());

		postWarehouse.setName(
			Collections.singletonMap(
				"en_US", "testPatchWarehouseByExternalReferenceCode"));

		warehouseResource.patchWarehouseByExternalReferenceCode(
			postWarehouse.getExternalReferenceCode(), postWarehouse);

		Warehouse patchWarehouse =
			warehouseResource.getWarehouseByExternalReferenceCode(
				postWarehouse.getExternalReferenceCode());

		assertEquals(postWarehouse, patchWarehouse);
	}

	@Override
	@Test
	public void testPatchWarehouseId() throws Exception {
		Warehouse postWarehouse = _addWarehouse(randomWarehouse());

		postWarehouse.setName(
			Collections.singletonMap("en_US", "testPatchWarehouseId"));

		warehouseResource.patchWarehouseId(
			postWarehouse.getId(), postWarehouse);

		Warehouse patchWarehouse =
			warehouseResource.getWarehouseByExternalReferenceCode(
				postWarehouse.getExternalReferenceCode());

		assertEquals(postWarehouse, patchWarehouse);
	}

	@Override
	@Test
	public void testPostWarehouse() throws Exception {
		super.testPostWarehouse();

		_testPostWarehouseWithCreator();
		_testPostWarehouseWithWarehouseItems();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {"city", "name"};
	}

	@Override
	protected String[] getIgnoredEntityFieldNames() {
		return new String[] {"city", "countryISOCode", "name", "regionISOCode"};
	}

	@Override
	protected Warehouse randomWarehouse() throws Exception {
		return new Warehouse() {
			{
				active = RandomTestUtil.randomBoolean();
				city = "Milano";
				countryISOCode = "IT";
				externalReferenceCode = RandomTestUtil.randomString();
				latitude = RandomTestUtil.randomDouble();
				longitude = RandomTestUtil.randomDouble();
				name = LanguageUtils.getLanguageIdMap(
					RandomTestUtil.randomLocaleStringMap());
				regionISOCode = "25";
				street1 = StringUtil.toLowerCase(RandomTestUtil.randomString());
				street2 = StringUtil.toLowerCase(RandomTestUtil.randomString());
				street3 = StringUtil.toLowerCase(RandomTestUtil.randomString());
				type = StringUtil.toLowerCase(RandomTestUtil.randomString());
				zip = StringUtil.toLowerCase(RandomTestUtil.randomString());
			}
		};
	}

	@Override
	protected Warehouse testBatchEngineDeleteImportTask_addWarehouse()
		throws Exception {

		return _addWarehouse(randomWarehouse());
	}

	@Override
	protected Warehouse
			testDeleteWarehouseByExternalReferenceCode_addWarehouse()
		throws Exception {

		return _addWarehouse(randomWarehouse());
	}

	@Override
	protected Warehouse testDeleteWarehouseId_addWarehouse() throws Exception {
		return _addWarehouse(randomWarehouse());
	}

	@Override
	protected Warehouse testGetWarehouseByExternalReferenceCode_addWarehouse()
		throws Exception {

		return _addWarehouse(randomWarehouse());
	}

	@Override
	protected Warehouse testGetWarehouseId_addWarehouse() throws Exception {
		return _addWarehouse(randomWarehouse());
	}

	@Override
	protected Warehouse testGetWarehousePermissionsPage_addWarehouse()
		throws Exception {

		return _addWarehouse(randomWarehouse());
	}

	@Override
	protected Warehouse testGetWarehousesPage_addWarehouse(Warehouse warehouse)
		throws Exception {

		return _addWarehouse(warehouse);
	}

	@Override
	protected Warehouse testGraphQLWarehouse_addWarehouse() throws Exception {
		return _addWarehouse(randomWarehouse());
	}

	@Override
	protected Warehouse testPostWarehouse_addPermissionsWarehouse(
			Warehouse warehouse)
		throws Exception {

		return _addWarehouse(warehouse, permissionsWarehouseResource);
	}

	@Override
	protected Warehouse testPostWarehouse_addWarehouse(Warehouse warehouse)
		throws Exception {

		return _addWarehouse(warehouse);
	}

	@Override
	protected Warehouse testPutWarehouseByExternalReferenceCode_addWarehouse()
		throws Exception {

		return _addWarehouse(randomWarehouse());
	}

	@Override
	protected Warehouse testPutWarehousePermissionsPage_addWarehouse()
		throws Exception {

		return _addWarehouse(randomWarehouse());
	}

	private Warehouse _addWarehouse(Warehouse warehouse) throws Exception {
		return _addWarehouse(warehouse, warehouseResource);
	}

	private Warehouse _addWarehouse(
			Warehouse warehouse, WarehouseResource warehouseResource)
		throws Exception {

		Warehouse postWarehouse = warehouseResource.postWarehouse(warehouse);

		_warehouseIds.add(postWarehouse.getId());

		return postWarehouse;
	}

	private WarehouseResource _getWarehouseResource(
		User user, String password, String... parameters) {

		return WarehouseResource.builder(
		).authentication(
			user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).parameters(
			parameters
		).build();
	}

	private void _testGetWarehousesPageWithFilter() throws Exception {
		Warehouse randomWarehouse = randomWarehouse();

		randomWarehouse.setExternalReferenceCode(
			"ERC-" + RandomTestUtil.randomString());

		Warehouse warehouse = _addWarehouse(randomWarehouse);

		Page<Warehouse> page = warehouseResource.getWarehousesPage(
			null,
			"externalReferenceCode eq '" +
				warehouse.getExternalReferenceCode() + "'",
			Pagination.of(1, 10), null);

		assertEquals(
			Collections.singletonList(warehouse),
			(List<Warehouse>)page.getItems());

		Assert.assertEquals(1, page.getTotalCount());
	}

	private void _testGetWarehousesPageWithSearch() throws Exception {
		Warehouse warehouse1 = _addWarehouse(randomWarehouse());
		Warehouse warehouse2 = _addWarehouse(randomWarehouse());

		Map<String, String> name = warehouse1.getName();

		Page<Warehouse> page = warehouseResource.getWarehousesPage(
			name.get("en_US"), null, Pagination.of(1, 10), null);

		Assert.assertNotEquals(warehouse2, page.fetchFirstItem());

		assertContains(warehouse1, (List<Warehouse>)page.getItems());

		Assert.assertEquals(1, page.getTotalCount());
	}

	private void _testPostWarehouseWithCreator() throws Exception {
		String password = RandomTestUtil.randomString();
		User user = UserTestUtil.addCompanyAdminUser(testCompany);

		_userLocalService.updatePassword(
			user.getUserId(), password, password, false, true);

		Warehouse postWarehouse = _addWarehouse(
			randomWarehouse(),
			_getWarehouseResource(user, password, "nestedFields", "creator"));

		Creator creator = postWarehouse.getCreator();

		Assert.assertEquals(
			user.getExternalReferenceCode(),
			creator.getExternalReferenceCode());
	}

	private void _testPostWarehouseWithWarehouseItems() throws Exception {
		String password = RandomTestUtil.randomString();
		User user = UserTestUtil.addCompanyAdminUser(testCompany);

		_userLocalService.updatePassword(
			user.getUserId(), password, password, false, true);

		WarehouseItem warehouseItem = new WarehouseItem() {
			{
				externalReferenceCode = RandomTestUtil.randomString();
				quantity = BigDecimal.valueOf(RandomTestUtil.randomInt(1, 100));
				sku = RandomTestUtil.randomString();
			}
		};

		Warehouse randomWarehouse = randomWarehouse();

		randomWarehouse.setWarehouseItems(new WarehouseItem[] {warehouseItem});

		Warehouse postWarehouse = _addWarehouse(
			randomWarehouse,
			_getWarehouseResource(
				user, password, "nestedFields", "warehouseItems"));

		WarehouseItem[] warehouseItems = postWarehouse.getWarehouseItems();

		WarehouseItem postWarehouseItem = warehouseItems[0];

		Assert.assertEquals(
			warehouseItem.getExternalReferenceCode(),
			postWarehouseItem.getExternalReferenceCode());
		Assert.assertEquals(warehouseItem.getSku(), postWarehouseItem.getSku());

		Assert.assertEquals(
			Arrays.toString(warehouseItems), 1, warehouseItems.length);
	}

	@Inject
	private CommerceInventoryWarehouseLocalService
		_commerceInventoryWarehouseLocalService;

	@Inject
	private UserLocalService _userLocalService;

	private final List<Long> _warehouseIds = new ArrayList<>();

}