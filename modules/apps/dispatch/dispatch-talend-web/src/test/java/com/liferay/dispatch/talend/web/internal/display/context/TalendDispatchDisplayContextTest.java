/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dispatch.talend.web.internal.display.context;

import com.liferay.dispatch.talend.web.internal.metadata.TalendDispatchTriggerMetadata;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Jose Luis Navarro
 */
public class TalendDispatchDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetTalendArchiveFileName() {
		_assertGetTalendArchiveFileName(
			"&lt;b&gt;job&lt;/b&gt;.zip", "<b>job</b>.zip");

		String talendArchiveFileName = RandomTestUtil.randomString();

		_assertGetTalendArchiveFileName(
			talendArchiveFileName, talendArchiveFileName);
	}

	private void _assertGetTalendArchiveFileName(
		String expectedTalendArchiveFileName, String talendArchiveFileName) {

		TalendDispatchDisplayContext talendDispatchDisplayContext =
			new TalendDispatchDisplayContext(
				new TalendDispatchTriggerMetadata.Builder(
				).attribute(
					"talend-archive-file-name", talendArchiveFileName
				).build());

		Assert.assertEquals(
			expectedTalendArchiveFileName,
			talendDispatchDisplayContext.getTalendArchiveFileName());
	}

}