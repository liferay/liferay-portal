/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.order.content.web.internal.importer.type.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.order.importer.item.CommerceOrderImporterItem;
import com.liferay.commerce.order.importer.type.CommerceOrderImporterType;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.SystemProperties;
import com.liferay.portal.kernel.util.TempFileEntryUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.ByteArrayInputStream;
import java.io.File;

import java.nio.file.Files;

import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class CSVCommerceOrderImporterTypeImplTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(_group.getCompanyId());

		CommerceChannel commerceChannel = CommerceTestUtil.addCommerceChannel(
			_group.getGroupId(), commerceCurrency.getCode());

		_commerceOrder = CommerceTestUtil.addB2CCommerceOrder(
			TestPropsValues.getUserId(), commerceChannel.getGroupId(),
			commerceCurrency.getCommerceCurrencyId());
	}

	@Test
	@TestInfo("LPD-120067")
	public void testGetCommerceOrderImporterItems() throws Exception {
		String sku = RandomTestUtil.randomString();

		String csv = "sku,quantity\n" + sku + ",1";

		List<CommerceOrderImporterItem> commerceOrderImporterItems =
			_commerceOrderImporterType.getCommerceOrderImporterItems(
				_commerceOrder, null, _addTempFileEntry(csv));

		CommerceOrderImporterItem commerceOrderImporterItem =
			commerceOrderImporterItems.get(0);

		Assert.assertEquals(
			sku, commerceOrderImporterItem.getName(LocaleUtil.getDefault()));

		Assert.assertEquals(
			commerceOrderImporterItems.toString(), 1,
			commerceOrderImporterItems.size());

		_assertNoTempFile(csv);
	}

	@Test
	@TestInfo("LPD-120067")
	public void testGetCommerceOrderImporterItemsCount() throws Exception {
		String csv = StringBundler.concat(
			"sku,quantity\n", RandomTestUtil.randomString(), ",1\n",
			RandomTestUtil.randomString(), ",1");

		Assert.assertEquals(
			2,
			_commerceOrderImporterType.getCommerceOrderImporterItemsCount(
				_addTempFileEntry(csv)));

		_assertNoTempFile(csv);
	}

	private FileEntry _addTempFileEntry(String csv) throws Exception {
		return TempFileEntryUtil.addTempFileEntry(
			_group.getGroupId(), TestPropsValues.getUserId(),
			"com.liferay.commerce.order.content.web.internal.portlet.action." +
				"ImportCSVMVCActionCommand",
			RandomTestUtil.randomString() + ".csv",
			new ByteArrayInputStream(csv.getBytes()), ContentTypes.TEXT_CSV);
	}

	private void _assertNoTempFile(String csv) throws Exception {
		byte[] bytes = csv.getBytes();

		File tempDir = new File(SystemProperties.get(SystemProperties.TMP_DIR));

		List<File> files = TransformUtil.unsafeTransformToList(
			tempDir.listFiles(),
			file -> {
				if (file.isFile() && (file.length() == bytes.length) &&
					Arrays.equals(bytes, Files.readAllBytes(file.toPath()))) {

					return file;
				}

				return null;
			});

		Assert.assertEquals(files.toString(), 0, files.size());
	}

	private CommerceOrder _commerceOrder;

	@Inject(filter = "commerce.order.importer.type.key=csv")
	private CommerceOrderImporterType _commerceOrderImporterType;

	private Group _group;

}