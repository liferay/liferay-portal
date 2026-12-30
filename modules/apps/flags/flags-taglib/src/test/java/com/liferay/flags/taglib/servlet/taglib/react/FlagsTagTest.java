/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.flags.taglib.servlet.taglib.react;

import com.liferay.document.library.kernel.model.DLFileEntryConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.repository.liferayrepository.model.LiferayFileEntry;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class FlagsTagTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testSetClassName() {
		_testSetClassName(
			FileEntry.class.getName(), DLFileEntryConstants.getClassName());
		_testSetClassName(Layout.class.getName(), Layout.class.getName());
		_testSetClassName(
			LiferayFileEntry.class.getName(),
			DLFileEntryConstants.getClassName());
	}

	private void _testSetClassName(String className, String expectedClassName) {
		FlagsTag flagsTag = new FlagsTag();

		flagsTag.setClassName(className);

		Assert.assertEquals(expectedClassName, flagsTag.getClassName());
	}

}