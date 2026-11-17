/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.pim.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.model.DepotEntry;
import com.liferay.headless.pim.client.dto.v1_0.ProductVariantOption;
import com.liferay.headless.pim.client.dto.v1_0.ProductVariantOptionValue;
import com.liferay.headless.pim.client.pagination.Page;
import com.liferay.headless.pim.client.pagination.Pagination;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.service.ListTypeEntryLocalService;
import com.liferay.object.field.builder.MultiselectPicklistObjectFieldBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.site.pim.site.initializer.test.util.PIMProductTypeTestUtil;
import com.liferay.site.pim.site.initializer.test.util.PIMTestUtil;

import java.io.Serializable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Balazs Breier
 */
@FeatureFlag("LPD-96666")
@RunWith(Arquillian.class)
public class ProductVariantOptionResourceTest
	extends BaseProductVariantOptionResourceTestCase {

	@ClassRule
	@Rule
	public static final PermissionCheckerMethodTestRule
		permissionCheckerMethodTestRule =
			PermissionCheckerMethodTestRule.INSTANCE;

	@AfterClass
	public static void tearDownClass() throws Exception {
		PIMTestUtil.deleteBasicProductObjectDefinitionTree();
	}

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		PIMTestUtil.getOrAddGroup();
	}

	@Override
	@Test
	public void testGetScopeScopeKeyProductVariantOptionsPage()
		throws Exception {

		ObjectEntry objectEntry = _addObjectEntry();

		Page<ProductVariantOption> productVariantOptionsPage =
			productVariantOptionResource.
				getScopeScopeKeyProductVariantOptionsPage(
					String.valueOf(objectEntry.getGroupId()),
					objectEntry.getModelClassName(),
					objectEntry.getExternalReferenceCode(), null,
					Pagination.of(1, 20));

		List<ProductVariantOption> productVariantOptions =
			(List<ProductVariantOption>)productVariantOptionsPage.getItems();

		Assert.assertEquals(
			Arrays.asList("color", "pattern", "size"),
			TransformUtil.transform(
				productVariantOptions, ProductVariantOption::getName));

		ProductVariantOption productVariantOption = productVariantOptions.get(
			0);

		Assert.assertEquals(
			Arrays.asList("Blue", "Yellow"),
			TransformUtil.transformToList(
				productVariantOption.getProductVariantOptionValues(),
				ProductVariantOptionValue::getLabel));

		productVariantOption = productVariantOptions.get(1);

		Assert.assertNull(productVariantOption.getValue());

		productVariantOption = productVariantOptions.get(2);

		Assert.assertEquals("Dimension", productVariantOption.getLabel());
		Assert.assertEquals(
			Arrays.asList("M", "XL"),
			TransformUtil.transformToList(
				productVariantOption.getProductVariantOptionValues(),
				ProductVariantOptionValue::getKey));
		Assert.assertEquals("XL", productVariantOption.getValue());

		productVariantOptionsPage =
			productVariantOptionResource.
				getScopeScopeKeyProductVariantOptionsPage(
					String.valueOf(objectEntry.getGroupId()),
					objectEntry.getModelClassName(),
					objectEntry.getExternalReferenceCode(), "COL",
					Pagination.of(1, 20));

		Assert.assertEquals(
			Collections.singletonList("color"),
			TransformUtil.transform(
				(List<ProductVariantOption>)
					productVariantOptionsPage.getItems(),
				ProductVariantOption::getName));

		productVariantOptionsPage =
			productVariantOptionResource.
				getScopeScopeKeyProductVariantOptionsPage(
					String.valueOf(objectEntry.getGroupId()),
					objectEntry.getModelClassName(),
					objectEntry.getExternalReferenceCode(), "dimen",
					Pagination.of(1, 20));

		Assert.assertEquals(
			Collections.singletonList("size"),
			TransformUtil.transform(
				(List<ProductVariantOption>)
					productVariantOptionsPage.getItems(),
				ProductVariantOption::getName));

		productVariantOptionsPage =
			productVariantOptionResource.
				getScopeScopeKeyProductVariantOptionsPage(
					String.valueOf(objectEntry.getGroupId()),
					objectEntry.getModelClassName(),
					objectEntry.getExternalReferenceCode(),
					RandomTestUtil.randomString(), Pagination.of(1, 20));

		Assert.assertEquals(0, productVariantOptionsPage.getTotalCount());
	}

	@Override
	@Test
	public void testGetScopeScopeKeyProductVariantOptionsPageWithPagination()
		throws Exception {

		ObjectEntry objectEntry = _addObjectEntry();

		Page<ProductVariantOption> productVariantOptionsPage =
			productVariantOptionResource.
				getScopeScopeKeyProductVariantOptionsPage(
					String.valueOf(objectEntry.getGroupId()),
					objectEntry.getModelClassName(),
					objectEntry.getExternalReferenceCode(), null,
					Pagination.of(1, 2));

		List<ProductVariantOption> productVariantOptions =
			(List<ProductVariantOption>)productVariantOptionsPage.getItems();

		Assert.assertEquals(
			productVariantOptions.toString(), 2, productVariantOptions.size());

		Assert.assertEquals(3, productVariantOptionsPage.getTotalCount());
	}

	private ObjectEntry _addObjectEntry() throws Exception {
		ObjectField objectField1 =
			PIMProductTypeTestUtil.getPicklistObjectField(
				"color", "Blue", "Red", "Yellow");

		ObjectField objectField2 =
			PIMProductTypeTestUtil.getPicklistObjectField("size", "M", "XL");

		objectField2.setLabelMap(
			Collections.singletonMap(LocaleUtil.getDefault(), "Dimension"));

		ObjectDefinition objectDefinition =
			PIMProductTypeTestUtil.addProductTypeObjectDefinition(
				Arrays.asList(
					objectField1,
					new MultiselectPicklistObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).listTypeDefinitionId(
						objectField1.getListTypeDefinitionId()
					).name(
						"material"
					).build(),
					PIMProductTypeTestUtil.getPicklistObjectField(
						"pattern", RandomTestUtil.randomString(),
						RandomTestUtil.randomString()),
					objectField2,
					new TextObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"title"
					).build()));

		ListTypeEntry listTypeEntry =
			_listTypeEntryLocalService.getListTypeEntry(
				objectField1.getListTypeDefinitionId(), "Red");

		listTypeEntry.setStatus(WorkflowConstants.STATUS_INACTIVE);

		_listTypeEntryLocalService.updateListTypeEntry(listTypeEntry);

		DepotEntry depotEntry = PIMTestUtil.addSpaceDepotEntry();

		return _objectEntryLocalService.addObjectEntry(
			depotEntry.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0, null,
			HashMapBuilder.<String, Serializable>put(
				"color", "Yellow"
			).put(
				"size", "XL"
			).put(
				"title", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext(depotEntry.getGroupId()));
	}

	@Inject
	private ListTypeEntryLocalService _listTypeEntryLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

}