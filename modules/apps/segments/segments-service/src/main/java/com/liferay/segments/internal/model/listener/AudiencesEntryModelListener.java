/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.internal.model.listener;

import com.liferay.audiences.model.AudiencesEntry;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.model.SegmentsExperienceAudienceEntryRel;
import com.liferay.segments.service.SegmentsEntryLocalService;
import com.liferay.segments.service.SegmentsExperienceAudienceEntryRelLocalService;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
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
	public void onAfterCreate(AudiencesEntry audiencesEntry)
		throws ModelListenerException {

		try {
			_addOrUpdateSegmentsEntry(
				audiencesEntry,
				_groupLocalService.getCompanyGroup(
					audiencesEntry.getCompanyId()),
				audiencesEntry.getExternalReferenceCode());
		}
		catch (PortalException portalException) {
			throw new ModelListenerException(portalException);
		}
	}

	@Override
	public void onAfterUpdate(
			AudiencesEntry originalAudiencesEntry,
			AudiencesEntry audiencesEntry)
		throws ModelListenerException {

		if (Objects.equals(
				originalAudiencesEntry.getExternalReferenceCode(),
				audiencesEntry.getExternalReferenceCode()) &&
			Objects.equals(
				originalAudiencesEntry.getName(), audiencesEntry.getName())) {

			return;
		}

		try {
			Group companyGroup = _groupLocalService.getCompanyGroup(
				audiencesEntry.getCompanyId());

			_addOrUpdateSegmentsEntry(
				audiencesEntry, companyGroup,
				originalAudiencesEntry.getExternalReferenceCode());

			if (Objects.equals(
					originalAudiencesEntry.getExternalReferenceCode(),
					audiencesEntry.getExternalReferenceCode())) {

				return;
			}

			_updateSegmentsExperienceAudienceEntryRels(
				audiencesEntry,
				originalAudiencesEntry.getExternalReferenceCode());
			_updateSegmentsExperiences(
				audiencesEntry, companyGroup,
				originalAudiencesEntry.getExternalReferenceCode());
		}
		catch (PortalException portalException) {
			throw new ModelListenerException(portalException);
		}
	}

	@Override
	public void onBeforeRemove(AudiencesEntry audiencesEntry)
		throws ModelListenerException {

		try {
			SegmentsEntry segmentsEntry = _fetchSegmentsEntry(
				_groupLocalService.getCompanyGroup(
					audiencesEntry.getCompanyId()),
				audiencesEntry.getExternalReferenceCode());

			if (segmentsEntry != null) {
				_segmentsEntryLocalService.deleteSegmentsEntry(segmentsEntry);
			}
		}
		catch (PortalException portalException) {
			throw new ModelListenerException(portalException);
		}

		_segmentsExperienceAudienceEntryRelLocalService.
			deleteSegmentsExperienceAudienceEntryRelsByAudienceEntryERC(
				audiencesEntry.getCompanyId(),
				audiencesEntry.getExternalReferenceCode());
	}

	private void _addOrUpdateSegmentsEntry(
			AudiencesEntry audiencesEntry, Group companyGroup,
			String externalReferenceCode)
		throws PortalException {

		Map<Locale, String> nameMap = Collections.singletonMap(
			_portal.getSiteDefaultLocale(companyGroup),
			audiencesEntry.getName());

		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setAddGroupPermissions(true);
		serviceContext.setAddGuestPermissions(true);
		serviceContext.setCompanyId(audiencesEntry.getCompanyId());
		serviceContext.setScopeGroupId(companyGroup.getGroupId());
		serviceContext.setUserId(audiencesEntry.getUserId());

		SegmentsEntry segmentsEntry = _fetchSegmentsEntry(
			companyGroup, externalReferenceCode);

		if (segmentsEntry == null) {
			_segmentsEntryLocalService.addSegmentsEntry(
				audiencesEntry.getExternalReferenceCode(), null, nameMap,
				Collections.emptyMap(), true, null,
				SegmentsEntryConstants.SOURCE_AUDIENCES_ENTRY,
				SegmentsEntryConstants.TYPE_DEFAULT, serviceContext);

			return;
		}

		_segmentsEntryLocalService.updateSegmentsEntry(
			audiencesEntry.getExternalReferenceCode(),
			segmentsEntry.getSegmentsEntryId(),
			segmentsEntry.getSegmentsEntryKey(), nameMap,
			segmentsEntry.getDescriptionMap(), true, null,
			segmentsEntry.getType(), serviceContext);
	}

	private SegmentsEntry _fetchSegmentsEntry(
		Group companyGroup, String externalReferenceCode) {

		SegmentsEntry segmentsEntry =
			_segmentsEntryLocalService.
				fetchSegmentsEntryByExternalReferenceCode(
					externalReferenceCode, companyGroup.getGroupId());

		if ((segmentsEntry == null) ||
			!Objects.equals(
				segmentsEntry.getSource(),
				SegmentsEntryConstants.SOURCE_AUDIENCES_ENTRY)) {

			return null;
		}

		return segmentsEntry;
	}

	private void _updateSegmentsExperienceAudienceEntryRels(
		AudiencesEntry audiencesEntry, String externalReferenceCode) {

		for (SegmentsExperienceAudienceEntryRel
				segmentsExperienceAudienceEntryRel :
					_segmentsExperienceAudienceEntryRelLocalService.
						getSegmentsExperienceAudienceEntryRelsByAudienceEntryERC(
							audiencesEntry.getCompanyId(),
							externalReferenceCode)) {

			segmentsExperienceAudienceEntryRel.setAudienceEntryERC(
				audiencesEntry.getExternalReferenceCode());

			_segmentsExperienceAudienceEntryRelLocalService.
				updateSegmentsExperienceAudienceEntryRel(
					segmentsExperienceAudienceEntryRel);
		}
	}

	private void _updateSegmentsExperiences(
		AudiencesEntry audiencesEntry, Group companyGroup,
		String externalReferenceCode) {

		for (SegmentsExperience segmentsExperience :
				_segmentsExperienceLocalService.
					getCompanySegmentsEntrySegmentsExperiences(
						audiencesEntry.getCompanyId(), externalReferenceCode,
						companyGroup.getExternalReferenceCode())) {

			segmentsExperience.setSegmentsEntryERC(
				audiencesEntry.getExternalReferenceCode());

			_segmentsExperienceLocalService.updateSegmentsExperience(
				segmentsExperience);
		}
	}

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private Portal _portal;

	@Reference
	private SegmentsEntryLocalService _segmentsEntryLocalService;

	@Reference
	private SegmentsExperienceAudienceEntryRelLocalService
		_segmentsExperienceAudienceEntryRelLocalService;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}