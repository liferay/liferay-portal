/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.reports.engine.console.service.impl;

import com.liferay.document.library.kernel.store.Store;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.reports.engine.console.model.Entry;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Rubens Soares
 */
public class EntryLocalServiceImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_entryLocalServiceImpl, "_store", _store);
	}

	@Test
	public void testDeleteAttachment() throws Exception {
		long companyId = RandomTestUtil.randomLong();
		String fileName = RandomTestUtil.randomString();

		_entryLocalServiceImpl.deleteAttachment(companyId, fileName);

		Mockito.verify(
			_store
		).deleteFile(
			companyId, CompanyConstants.SYSTEM, fileName, Store.VERSION_DEFAULT
		);
	}

	@Test
	public void testGetAttachmentsFileNames() {
		Entry entry = Mockito.mock(Entry.class);

		Mockito.when(
			entry.getAttachmentsDir()
		).thenReturn(
			"reports/7"
		);

		long companyId = RandomTestUtil.randomLong();

		Mockito.when(
			entry.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			_store.getFileNames(companyId, CompanyConstants.SYSTEM, "reports/7")
		).thenReturn(
			new String[] {"reports/7/report.pdf", "reports/75/report.pdf"}
		);

		Assert.assertArrayEquals(
			new String[] {"reports/7/report.pdf"},
			_entryLocalServiceImpl.getAttachmentsFileNames(entry));
	}

	private final EntryLocalServiceImpl _entryLocalServiceImpl =
		new EntryLocalServiceImpl();
	private final Store _store = Mockito.mock(Store.class);

}