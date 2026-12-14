/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.machine.learning.internal.batch.engine.v1_0;

import com.liferay.analytics.dxp.entity.rest.dto.v1_0.AnalyticsUserContentRecommendation;
import com.liferay.analytics.machine.learning.content.UserContentRecommendation;
import com.liferay.analytics.machine.learning.content.UserContentRecommendationManager;
import com.liferay.batch.engine.BatchEngineTaskItemDelegate;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Riccardo Ferrari
 */
@Component(
	scope = ServiceScope.PROTOTYPE, service = BatchEngineTaskItemDelegate.class
)
public class AnalyticsUserContentRecommendationBatchEngineTaskItemDelegate
	extends BaseRecommendationBatchEngineTaskItemDelegate
		<AnalyticsUserContentRecommendation> {

	@Override
	public Class<AnalyticsUserContentRecommendation> getItemClass() {
		return AnalyticsUserContentRecommendation.class;
	}

	@Override
	protected void doCreateItem(
			AnalyticsUserContentRecommendation
				analyticsUserContentRecommendation)
		throws Exception {

		UserContentRecommendation userContentRecommendation =
			new UserContentRecommendation();

		userContentRecommendation.setAssetCategoryIds(
			userContentRecommendation.getAssetCategoryIds());
		userContentRecommendation.setCompanyId(contextCompany.getCompanyId());
		userContentRecommendation.setCreateDate(
			analyticsUserContentRecommendation.getCreateDate());
		userContentRecommendation.setEntryClassPK(
			analyticsUserContentRecommendation.getUserId());
		userContentRecommendation.setJobId(
			analyticsUserContentRecommendation.getJobId());
		userContentRecommendation.setRecommendedEntryClassPK(
			analyticsUserContentRecommendation.getRecommendedAssetEntryId());
		userContentRecommendation.setScore(
			analyticsUserContentRecommendation.getScore());

		_userContentRecommendationManager.addUserContentRecommendation(
			userContentRecommendation);
	}

	@Reference
	private UserContentRecommendationManager _userContentRecommendationManager;

}