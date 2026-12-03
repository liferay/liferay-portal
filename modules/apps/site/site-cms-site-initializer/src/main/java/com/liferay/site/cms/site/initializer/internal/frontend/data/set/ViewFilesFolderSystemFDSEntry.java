/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.frontend.data.set;

import com.liferay.frontend.data.set.SystemFDSEntry;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.site.cms.site.initializer.internal.constants.CMSSiteInitializerFDSNames;

import org.osgi.service.component.annotations.Component;

/**
 * @author Veronica Gonzalez
 */
@Component(
	property = "frontend.data.set.name=" + CMSSiteInitializerFDSNames.VIEW_FILES_FOLDER,
	service = SystemFDSEntry.class
)
public class ViewFilesFolderSystemFDSEntry
	extends ViewFilesSectionSystemFDSEntry {

	@Override
	public String getDescription() {
		return "CMS Files Folder";
	}

	@Override
	public String getName() {
		return CMSSiteInitializerFDSNames.VIEW_FILES_FOLDER;
	}

	@Override
	public String getTitle() {
		return "Files Folder";
	}

	@Override
	protected String getRootObjectEntryFolderExternalReferenceCode() {
		return ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES;
	}

}