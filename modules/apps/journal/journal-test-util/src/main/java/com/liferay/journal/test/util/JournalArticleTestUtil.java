/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.test.util;

import com.liferay.journal.service.persistence.JournalArticleUtil;
import com.liferay.portal.kernel.test.util.TransactionTestUtil;

/**
 * @author Shuyang Zhou
 */
public class JournalArticleTestUtil {

	public static int getArticlesCount(long groupId) throws Exception {
		return TransactionTestUtil.invoke(
			JournalArticleUtil.getPersistence(),
			journalArticlePersistence ->
				journalArticlePersistence.countByGroupId(groupId));
	}

}