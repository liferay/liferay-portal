/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_10;

import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;

/**
 * @author Mikel Lorza
 */
public class CMSObjectEntrySubscriptionUpgradeProcess extends UpgradeProcess {

	public CMSObjectEntrySubscriptionUpgradeProcess(
		CompanyLocalService companyLocalService,
		ObjectActionLocalService objectActionLocalService,
		ObjectDefinitionLocalService objectDefinitionLocalService,
		ObjectFolderLocalService objectFolderLocalService) {

		_companyLocalService = companyLocalService;
		_objectActionLocalService = objectActionLocalService;
		_objectDefinitionLocalService = objectDefinitionLocalService;
		_objectFolderLocalService = objectFolderLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		_companyLocalService.forEachCompanyId(this::_upgradeCompany);
	}

	private void _upgradeCompany(long companyId) throws Exception {
		_upgradeObjectFolder(
			companyId,
			ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES);
		_upgradeObjectFolder(
			companyId,
			ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_FILE_TYPES);
	}

	private void _upgradeObjectFolder(
			long companyId, String externalReferenceCode)
		throws Exception {

		ObjectFolder objectFolder =
			_objectFolderLocalService.fetchObjectFolderByExternalReferenceCode(
				externalReferenceCode, companyId);

		if (objectFolder == null) {
			return;
		}

		for (ObjectDefinition objectDefinition :
				_objectDefinitionLocalService.getObjectFolderObjectDefinitions(
					objectFolder.getObjectFolderId())) {

			if (objectDefinition.isEnableObjectEntrySubscription() ||
				objectDefinition.isUnmodifiableSystemObject()) {

				continue;
			}

			objectDefinition.setEnableObjectEntrySubscription(true);

			objectDefinition =
				_objectDefinitionLocalService.updateObjectDefinition(
					objectDefinition);

			_objectActionLocalService.addOrUpdateSubscriptionObjectActions(
				objectDefinition);
		}
	}

	private final CompanyLocalService _companyLocalService;
	private final ObjectActionLocalService _objectActionLocalService;
	private final ObjectDefinitionLocalService _objectDefinitionLocalService;
	private final ObjectFolderLocalService _objectFolderLocalService;

}