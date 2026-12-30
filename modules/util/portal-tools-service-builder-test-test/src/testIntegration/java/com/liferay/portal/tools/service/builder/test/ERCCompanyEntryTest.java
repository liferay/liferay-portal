/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.service.builder.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.tools.service.builder.test.model.ERCCompanyEntry;
import com.liferay.portal.tools.service.builder.test.service.ERCCompanyEntryLocalService;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Shuyang Zhou
 */
@RunWith(Arquillian.class)
public class ERCCompanyEntryTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() {
		_ercCompanyEntry = _ercCompanyEntryLocalService.createERCCompanyEntry(
			RandomTestUtil.nextLong());

		_ercCompanyEntry.setExternalReferenceCode(
			RandomTestUtil.randomString());
		_ercCompanyEntry.setCompanyId(RandomTestUtil.nextLong());

		_ercCompanyEntry = _ercCompanyEntryLocalService.addERCCompanyEntry(
			_ercCompanyEntry);
	}

	@Test
	public void testUpdateWithoutExternalReferenceCode() {
		String externalReferenceCode =
			_ercCompanyEntry.getExternalReferenceCode();

		_ercCompanyEntry.setExternalReferenceCode(null);

		_ercCompanyEntry = _ercCompanyEntryLocalService.updateERCCompanyEntry(
			_ercCompanyEntry);

		Assert.assertEquals(
			externalReferenceCode, _ercCompanyEntry.getExternalReferenceCode());

		_ercCompanyEntry.setExternalReferenceCode(StringPool.BLANK);

		_ercCompanyEntry = _ercCompanyEntryLocalService.updateERCCompanyEntry(
			_ercCompanyEntry);

		Assert.assertEquals(
			externalReferenceCode, _ercCompanyEntry.getExternalReferenceCode());
	}

	@DeleteAfterTestRun
	private ERCCompanyEntry _ercCompanyEntry;

	@Inject
	private ERCCompanyEntryLocalService _ercCompanyEntryLocalService;

}