/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.fragment.internal.dto.v1_0.converter;

import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.fragment.util.configuration.FragmentConfigurationField;
import com.liferay.headless.admin.fragment.constant.v1_0.FieldType;
import com.liferay.headless.admin.fragment.dto.v1_0.ApprovedFragmentVersion;
import com.liferay.headless.admin.fragment.dto.v1_0.BasicFragment;
import com.liferay.headless.admin.fragment.dto.v1_0.Configuration;
import com.liferay.headless.admin.fragment.dto.v1_0.DraftFragmentVersion;
import com.liferay.headless.admin.fragment.dto.v1_0.FormFragment;
import com.liferay.headless.admin.fragment.dto.v1_0.Fragment;
import com.liferay.headless.admin.fragment.dto.v1_0.FragmentSet;
import com.liferay.headless.admin.fragment.dto.v1_0.FragmentVersion;
import com.liferay.headless.admin.fragment.internal.util.ConfigurationUtil;
import com.liferay.headless.admin.fragment.internal.util.FieldTypeUtil;
import com.liferay.headless.admin.site.dto.v1_0.FragmentConfigurationFieldValue;
import com.liferay.headless.admin.site.dto.v1_0.util.ThumbnailURLReferenceUtil;
import com.liferay.headless.delivery.dto.v1_0.util.CreatorUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;
import com.liferay.portal.vulcan.fields.NestedFieldsSupplier;

import java.util.ArrayList;
import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Rubén Pulido
 */
@Component(
	property = {
		"default=true",
		"dto.class.name=com.liferay.fragment.model.FragmentEntry"
	},
	service = DTOConverter.class
)
public class FragmentDTOConverter
	implements DTOConverter<FragmentEntry, Fragment> {

	@Override
	public String getContentType() {
		return Fragment.class.getSimpleName();
	}

	@Override
	public Fragment toDTO(
			DTOConverterContext dtoConverterContext,
			FragmentEntry fragmentEntry)
		throws Exception {

		FragmentEntry headListableFragmentEntry =
			_fetchHeadListableFragmentEntry(fragmentEntry);

		if (headListableFragmentEntry == null) {
			throw new IllegalStateException(
				StringBundler.concat(
					"Fragment entry draft with ID ",
					fragmentEntry.getFragmentEntryId(), " references head ID ",
					fragmentEntry.getHeadId(), " that no longer exists"));
		}

		FragmentCollection fragmentCollection =
			_fragmentCollectionLocalService.fetchFragmentCollection(
				headListableFragmentEntry.getFragmentCollectionId());

		if (fragmentCollection == null) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Unable to find the fragment collection of the fragment " + 
						"entry " +
							headListableFragmentEntry.getFragmentEntryKey());
			}

			return null;
		}

		return _toFragment(fragmentCollection, headListableFragmentEntry);
	}

	private FragmentEntry _fetchHeadListableFragmentEntry(
		FragmentEntry fragmentEntry) {

		if (fragmentEntry.isHead()) {
			return fragmentEntry;
		}

		return _fragmentEntryLocalService.fetchFragmentEntry(
			fragmentEntry.getHeadId());
	}

	private boolean _isStagingPublication() {
		if (ExportImportThreadLocal.isStagingInProcess() &&
			!ExportImportThreadLocal.isInitialLayoutStagingInProcess()) {

			return true;
		}

		return false;
	}

	private BasicFragment _toBasicFragment(
		FragmentCollection fragmentCollection, FragmentEntry fragmentEntry,
		List<FragmentVersion> fragmentVersions) {

		BasicFragment basicFragment = new BasicFragment() {
			{
				setCacheable(fragmentEntry::isCacheable);
				setCreator(
					() -> CreatorUtil.toCreator(
						fragmentEntry.getUserId(),
						fragmentEntry.getUserName()));
				setDateCreated(fragmentEntry::getCreateDate);
				setDateModified(fragmentEntry::getModifiedDate);
				setExternalReferenceCode(
					fragmentEntry::getExternalReferenceCode);
				setFragmentSet(
					() -> NestedFieldsSupplier.supply(
						"fragmentSet",
						fieldName -> _fragmentSetDTOConverter.toDTO(
							null, fragmentCollection)));
				setFragmentSetExternalReferenceCode(
					fragmentCollection::getExternalReferenceCode);
				setIcon(fragmentEntry::getIcon);
				setKey(fragmentEntry::getFragmentEntryKey);
				setMarketplace(fragmentEntry::isMarketplace);
				setName(fragmentEntry::getName);
				setReadOnly(fragmentEntry::isReadOnly);
				setThumbnailURLReference(
					() -> NestedFieldsSupplier.supply(
						"thumbnailURLReference",
						fieldName ->
							ThumbnailURLReferenceUtil.
								getFileEntryThumbnailURLReference(
									fragmentEntry.getPreviewFileEntryId())));
				setType(() -> Fragment.Type.BASIC_FRAGMENT);
			}
		};

		basicFragment.setFragmentVersions(
			() -> fragmentVersions.toArray(new FragmentVersion[0]));

		return basicFragment;
	}

	private FormFragment _toFormFragment(
		FragmentCollection fragmentCollection, FragmentEntry fragmentEntry,
		List<FragmentVersion> fragmentVersions) {

		FormFragment formFragment = new FormFragment() {
			{
				setCacheable(fragmentEntry::isCacheable);
				setCreator(
					() -> CreatorUtil.toCreator(
						fragmentEntry.getUserId(),
						fragmentEntry.getUserName()));
				setDateCreated(fragmentEntry::getCreateDate);
				setDateModified(fragmentEntry::getModifiedDate);
				setExternalReferenceCode(
					fragmentEntry::getExternalReferenceCode);
				setFieldTypes(
					() -> {
						String typeOptions = fragmentEntry.getTypeOptions();

						if (Validator.isNull(typeOptions)) {
							return null;
						}

						JSONObject typeOptionsJSONObject =
							_jsonFactory.createJSONObject(typeOptions);

						JSONArray fieldTypesJSONArray =
							typeOptionsJSONObject.getJSONArray("fieldTypes");

						if (fieldTypesJSONArray == null) {
							return null;
						}

						return TransformUtil.transform(
							JSONUtil.toStringArray(fieldTypesJSONArray),
							FieldTypeUtil::toExternalFieldType,
							FieldType.class);
					});
				setFragmentSet(
					() -> NestedFieldsSupplier.supply(
						"fragmentSet",
						fieldName -> _fragmentSetDTOConverter.toDTO(
							null, fragmentCollection)));
				setFragmentSetExternalReferenceCode(
					fragmentCollection::getExternalReferenceCode);
				setIcon(fragmentEntry::getIcon);
				setKey(fragmentEntry::getFragmentEntryKey);
				setMarketplace(fragmentEntry::isMarketplace);
				setName(fragmentEntry::getName);
				setReadOnly(fragmentEntry::isReadOnly);
				setThumbnailURLReference(
					() -> NestedFieldsSupplier.supply(
						"thumbnailURLReference",
						fieldName ->
							ThumbnailURLReferenceUtil.
								getFileEntryThumbnailURLReference(
									fragmentEntry.getPreviewFileEntryId())));
				setType(() -> Fragment.Type.FORM_FRAGMENT);
			}
		};

		formFragment.setFragmentVersions(
			() -> fragmentVersions.toArray(new FragmentVersion[0]));

		return formFragment;
	}

	private Fragment _toFragment(
			FragmentCollection fragmentCollection, FragmentEntry fragmentEntry)
		throws Exception {

		List<FragmentVersion> fragmentVersions = new ArrayList<>();

		if (fragmentEntry.isHead()) {
			fragmentVersions.add(
				_toFragmentVersion(
					fragmentEntry, FragmentVersion.Status.APPROVED));
		}

		if (!_isStagingPublication()) {
			FragmentEntry draftFragmentEntry =
				_fragmentEntryLocalService.fetchDraft(
					fragmentEntry.getPrimaryKey());

			if (draftFragmentEntry != null) {
				fragmentVersions.add(
					_toFragmentVersion(
						draftFragmentEntry, FragmentVersion.Status.DRAFT));
			}
			else if (!fragmentEntry.isHead()) {
				fragmentVersions.add(
					_toFragmentVersion(
						fragmentEntry, FragmentVersion.Status.DRAFT));
			}
		}

		if (fragmentEntry.isTypeInput()) {
			return _toFormFragment(
				fragmentCollection, fragmentEntry, fragmentVersions);
		}

		return _toBasicFragment(
			fragmentCollection, fragmentEntry, fragmentVersions);
	}

	private FragmentVersion _toFragmentVersion(
			FragmentEntry fragmentEntry,
			FragmentVersion.Status fragmentVersionStatus)
		throws Exception {

		if (fragmentVersionStatus == FragmentVersion.Status.DRAFT) {
			DraftFragmentVersion draftFragmentVersion =
				new DraftFragmentVersion() {
					{
						setStatus(() -> FragmentVersion.Status.DRAFT);
					}
				};

			if (ExportImportThreadLocal.isStagingInProcess() ||
				!fragmentEntry.isMarketplace()) {

				draftFragmentVersion.setConfiguration(
					fragmentEntry::getConfiguration);
				draftFragmentVersion.setCss(fragmentEntry::getCss);
				draftFragmentVersion.setHtml(fragmentEntry::getHtml);
				draftFragmentVersion.setJs(fragmentEntry::getJs);
			}

			return draftFragmentVersion;
		}

		ApprovedFragmentVersion approvedFragmentVersion =
			new ApprovedFragmentVersion() {
				{
					setStatus(() -> FragmentVersion.Status.APPROVED);
				}
			};

		if (ExportImportThreadLocal.isStagingInProcess() ||
			!fragmentEntry.isMarketplace()) {

			Configuration configuration = ConfigurationUtil.toConfiguration(
				_fragmentConfigurationFieldValueDTOConverter, fragmentEntry);

			approvedFragmentVersion.setConfiguration(() -> configuration);

			approvedFragmentVersion.setCss(fragmentEntry::getCss);
			approvedFragmentVersion.setHtml(fragmentEntry::getHtml);
			approvedFragmentVersion.setJs(fragmentEntry::getJs);
		}

		return approvedFragmentVersion;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		FragmentDTOConverter.class);

	@Reference
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

	@Reference(
		target = "(component.name=com.liferay.headless.admin.site.internal.dto.v1_0.converter.FragmentConfigurationFieldValueDTOConverter)"
	)
	private DTOConverter
		<FragmentConfigurationField, FragmentConfigurationFieldValue>
			_fragmentConfigurationFieldValueDTOConverter;

	@Reference
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@Reference(
		target = "(component.name=com.liferay.headless.admin.fragment.internal.dto.v1_0.converter.FragmentSetDTOConverter)"
	)
	private DTOConverter<FragmentCollection, FragmentSet>
		_fragmentSetDTOConverter;

	@Reference
	private JSONFactory _jsonFactory;

}