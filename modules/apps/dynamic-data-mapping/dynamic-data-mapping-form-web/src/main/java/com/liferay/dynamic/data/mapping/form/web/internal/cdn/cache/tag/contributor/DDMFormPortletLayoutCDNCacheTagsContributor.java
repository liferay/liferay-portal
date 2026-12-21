/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.form.web.internal.cdn.cache.tag.contributor;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.contributor.LayoutCDNCacheTagsContributor;
import com.liferay.dynamic.data.mapping.model.DDMFormInstance;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.portal.kernel.util.Portal;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = LayoutCDNCacheTagsContributor.class)
public class DDMFormPortletLayoutCDNCacheTagsContributor
	implements LayoutCDNCacheTagsContributor {

	@Override
	public void contribute(
		CDNCacheTagBuilder cdnCacheTagBuilder, long companyId, long[] plids) {
	}

	@Override
	public boolean isShareable(long companyId, long[] plids) {
		long classNameId = _portal.getClassNameId(DDMFormInstance.class);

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