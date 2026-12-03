/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.adaptive.media.image.counter;

import com.liferay.adaptive.media.image.mime.type.AMImageMimeTypeProvider;
import com.liferay.adaptive.media.image.validator.AMImageValidator;
import com.liferay.document.library.configuration.DLFileEntryConfigurationProvider;
import com.liferay.document.library.kernel.model.DLFileEntryTable;
import com.liferay.document.library.kernel.model.DLFileVersionTable;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.sql.dsl.query.DSLQuery;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.util.Map;

import org.osgi.service.component.annotations.Reference;

/**
 * @author Marco Galluzzi
 */
public abstract class BaseAMImageCounter implements AMImageCounter {

	@Override
	public int countExpectedAMImageEntries(long companyId) {
		long previewableProcessorMaxSize =
			dlFileEntryConfigurationProvider.
				getCompanyPreviewableProcessorMaxSize(companyId);

		if (previewableProcessorMaxSize == 0) {
			return 0;
		}

		int count = dlFileEntryLocalService.dslQueryCount(
			_getCountDSLQuery(
				DLFileEntryTable.INSTANCE.companyId.eq(companyId),
				previewableProcessorMaxSize));

		Map<Long, Long> groupPreviewableProcessorMaxSizeMap =
			dlFileEntryConfigurationProvider.
				getGroupPreviewableProcessorMaxSizeMap();

		for (Map.Entry<Long, Long> entry :
				groupPreviewableProcessorMaxSizeMap.entrySet()) {

			long key = entry.getKey();

			Group group = GroupLocalServiceUtil.fetchGroup(key);

			if ((group == null) || (group.getCompanyId() != companyId)) {
				continue;
			}

			count -= dlFileEntryLocalService.dslQueryCount(
				_getCountDSLQuery(
					DLFileEntryTable.INSTANCE.groupId.eq(
						key
					).and(
						Predicate.withParentheses(
							DLFileEntryTable.INSTANCE.size.gte(
								entry.getValue()
							).or(
								DLFileEntryTable.INSTANCE.size.eq(0L)
							))
					),
					previewableProcessorMaxSize));
		}

		return count;
	}

	protected abstract String getClassName();

	@Reference
	protected AMImageMimeTypeProvider amImageMimeTypeProvider;

	@Reference
	protected AMImageValidator amImageValidator;

	@Reference
	protected ClassNameLocalService classNameLocalService;

	@Reference
	protected DLFileEntryConfigurationProvider dlFileEntryConfigurationProvider;

	@Reference
	protected DLFileEntryLocalService dlFileEntryLocalService;

	private DSLQuery _getCountDSLQuery(
		Predicate predicate, long previewableProcessorMaxSize) {

		return DSLQueryFactoryUtil.count(
		).from(
			DLFileEntryTable.INSTANCE
		).innerJoinON(
			DLFileVersionTable.INSTANCE,
			DLFileVersionTable.INSTANCE.fileEntryId.eq(
				DLFileEntryTable.INSTANCE.fileEntryId
			).and(
				DLFileVersionTable.INSTANCE.version.eq(
					DLFileEntryTable.INSTANCE.version)
			)
		).where(
			predicate.and(
				() -> {
					if (Validator.isNotNull(getClassName())) {
						return DLFileEntryTable.INSTANCE.classNameId.eq(
							classNameLocalService.getClassNameId(
								getClassName()));
					}

					return DLFileEntryTable.INSTANCE.repositoryId.eq(
						DLFileEntryTable.INSTANCE.groupId);
				}
			).and(
				DLFileEntryTable.INSTANCE.mimeType.in(_getMimeTypes())
			).and(
				_getPredicate(previewableProcessorMaxSize)
			).and(
				DLFileVersionTable.INSTANCE.status.neq(
					WorkflowConstants.STATUS_IN_TRASH)
			)
		);
	}

	private String[] _getMimeTypes() {
		return ArrayUtil.filter(
			amImageMimeTypeProvider.getSupportedMimeTypes(),
			amImageValidator::isProcessingSupported);
	}

	private Predicate _getPredicate(long previewableProcessorMaxSize) {
		if (previewableProcessorMaxSize > 0) {
			return DLFileEntryTable.INSTANCE.size.gt(
				0L
			).and(
				DLFileEntryTable.INSTANCE.size.lt(previewableProcessorMaxSize)
			);
		}

		return Predicate.withParentheses(null);
	}

}