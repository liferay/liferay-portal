/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.LayoutCDNCacheTagsContributor;
import com.liferay.layout.model.LayoutClassedModelUsage;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.layout.util.structure.FormStyledLayoutStructureItem;
import com.liferay.portal.kernel.util.Portal;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = LayoutCDNCacheTagsContributor.class)
public class LayoutClassedModelUsageLayoutCDNCacheTagsContributor
	implements LayoutCDNCacheTagsContributor {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, long companyId, long[] plids) {

		for (long plid : plids) {
			for (LayoutClassedModelUsage layoutClassedModelUsage :
					_layoutClassedModelUsageLocalService.
						getLayoutClassedModelUsagesByPlid(plid)) {

				cdnCacheTagBuilder.add(
					layoutClassedModelUsage.getClassName(),
					layoutClassedModelUsage.getClassPK());
			}
		}
	}

	@Override
	public boolean isShareable(long companyId, long[] plids) {
		long classNameId = _portal.getClassNameId(
			FormStyledLayoutStructureItem.class);

		for (long plid : plids) {
			int layoutClassedModelUsagesCount =
				_layoutClassedModelUsageLocalService.
					getLayoutClassedModelUsagesCountByPlid(
						companyId, classNameId, plid);

			if (layoutClassedModelUsagesCount > 0) {
				return false;
			}
		}

		return true;
	}

	@Reference
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Reference
	private Portal _portal;

}