/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.service.builder.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.tools.service.builder.test.model.ToStringMaskedEntry;
import com.liferay.portal.tools.service.builder.test.service.persistence.ToStringMaskedEntryPersistence;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Tina Tian
 */
@RunWith(Arquillian.class)
public class ToStringMaskedEntryTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testToString() {
		long toStringMaskedEntryId = RandomTestUtil.nextLong();

		ToStringMaskedEntry toStringMaskedEntry =
			_toStringMaskedEntryPersistence.create(toStringMaskedEntryId);

		toStringMaskedEntry.setToStringMaskedColumn(
			RandomTestUtil.randomString());
		toStringMaskedEntry.setToStringUnmaskedColumn("value");

		Assert.assertEquals(
			StringBundler.concat(
				"{\"toStringMaskedEntryId\": ", toStringMaskedEntryId,
				", \"toStringMaskedColumn\": \"********\", ",
				"\"toStringUnmaskedColumn\": \"value\"}"),
			toStringMaskedEntry.toString());
	}

	@Inject
	private ToStringMaskedEntryPersistence _toStringMaskedEntryPersistence;

}