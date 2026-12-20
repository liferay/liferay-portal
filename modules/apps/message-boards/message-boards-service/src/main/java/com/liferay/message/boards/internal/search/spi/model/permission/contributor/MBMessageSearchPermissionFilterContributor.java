/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.message.boards.internal.search.spi.model.permission.contributor;

import com.liferay.message.boards.model.MBMessage;
import com.liferay.message.boards.model.MBMessageTable;
import com.liferay.message.boards.service.MBMessageLocalService;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.portal.kernel.search.BooleanClauseOccur;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.filter.BooleanFilter;
import com.liferay.portal.kernel.search.filter.TermsFilter;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.search.spi.model.permission.contributor.SearchPermissionFilterContributor;

import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mariano Álvaro Sáiz
 */
@Component(service = SearchPermissionFilterContributor.class)
public class MBMessageSearchPermissionFilterContributor
	implements SearchPermissionFilterContributor {

	@Override
	public void contribute(
		BooleanFilter booleanFilter, long companyId, long[] groupIds,
		long userId, PermissionChecker permissionChecker, String className) {

		if ((userId <= 0) || !className.equals(MBMessage.class.getName())) {
			return;
		}

		List<Long> messageIds = _mbMessageLocalService.dslQuery(
			DSLQueryFactoryUtil.select(
				MBMessageTable.INSTANCE.messageId
			).from(
				MBMessageTable.INSTANCE
			).where(
				MBMessageTable.INSTANCE.companyId.eq(
					companyId
				).and(
					MBMessageTable.INSTANCE.userId.eq(userId)
				).and(
					MBMessageTable.INSTANCE.anonymous.eq(true)
				)
			));

		if (messageIds.isEmpty()) {
			return;
		}

		TermsFilter termsFilter = new TermsFilter(Field.ENTRY_CLASS_PK);

		for (long messageId : messageIds) {
			termsFilter.addValue(String.valueOf(messageId));
		}

		booleanFilter.add(termsFilter, BooleanClauseOccur.SHOULD);
	}

	@Reference
	private MBMessageLocalService _mbMessageLocalService;

}