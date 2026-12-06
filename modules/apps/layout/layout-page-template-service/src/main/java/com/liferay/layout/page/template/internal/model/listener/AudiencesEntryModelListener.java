/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.internal.model.listener;

import com.liferay.audiences.model.AudiencesEntry;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRelElementVariationAudienceEntryRel;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelElementVariationAudienceEntryRelLocalService;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.ModelListener;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Víctor Galán
 */
@Component(service = ModelListener.class)
public class AudiencesEntryModelListener
	extends BaseModelListener<AudiencesEntry> {

	@Override
	public void onAfterUpdate(
		AudiencesEntry originalAudiencesEntry, AudiencesEntry audiencesEntry) {

		if (Objects.equals(
				originalAudiencesEntry.getExternalReferenceCode(),
				audiencesEntry.getExternalReferenceCode())) {

			return;
		}

		for (LayoutPageTemplateStructureRelElementVariationAudienceEntryRel
				layoutPageTemplateStructureRelElementVariationAudienceEntryRel :
					_layoutPageTemplateStructureRelElementVariationAudienceEntryRelLocalService.
						getLayoutPageTemplateStructureRelElementVariationAudienceEntryRelsByAudienceEntryERC(
							audiencesEntry.getCompanyId(),
							originalAudiencesEntry.
								getExternalReferenceCode())) {

			layoutPageTemplateStructureRelElementVariationAudienceEntryRel.
				setAudienceEntryERC(audiencesEntry.getExternalReferenceCode());

			_layoutPageTemplateStructureRelElementVariationAudienceEntryRelLocalService.
				updateLayoutPageTemplateStructureRelElementVariationAudienceEntryRel(
					layoutPageTemplateStructureRelElementVariationAudienceEntryRel);
		}
	}

	@Override
	public void onBeforeRemove(AudiencesEntry audiencesEntry) {
		_layoutPageTemplateStructureRelElementVariationAudienceEntryRelLocalService.
			deleteLayoutPageTemplateStructureRelElementVariationAudienceEntryRelsByAudienceEntryERC(
				audiencesEntry.getCompanyId(),
				audiencesEntry.getExternalReferenceCode());
	}

	@Reference
	private
		LayoutPageTemplateStructureRelElementVariationAudienceEntryRelLocalService
			_layoutPageTemplateStructureRelElementVariationAudienceEntryRelLocalService;

}