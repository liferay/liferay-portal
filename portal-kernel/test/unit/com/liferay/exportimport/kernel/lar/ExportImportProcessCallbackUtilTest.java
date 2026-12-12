/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.kernel.lar;

import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import java.util.Map;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class ExportImportProcessCallbackUtilTest {

	@Test
	public void testPopCallbackList() {
		String processId = RandomTestUtil.randomString();

		ExportImportProcessCallbackUtil.pushCallbackList(processId);
		ExportImportProcessCallbackUtil.pushCallbackList(processId);

		ExportImportProcessCallbackUtil.popCallbackList(processId);

		Map<String, ?> callbackListListMap = ReflectionTestUtil.getFieldValue(
			ExportImportProcessCallbackUtil.class, "_callbackListListMap");

		Assert.assertTrue(callbackListListMap.containsKey(processId));

		ExportImportProcessCallbackUtil.popCallbackList(processId);

		Assert.assertFalse(callbackListListMap.containsKey(processId));
	}

}