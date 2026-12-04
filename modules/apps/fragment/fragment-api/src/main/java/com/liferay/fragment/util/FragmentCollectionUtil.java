/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.util;

import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.service.DLFolderLocalServiceUtil;
import com.liferay.fragment.constants.FragmentPortletKeys;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.service.FragmentCollectionLocalServiceUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepositoryUtil;

/**
 * @author Rubén Pulido
 */
public class FragmentCollectionUtil {

	public static FragmentCollection getFragmentCollection(DLFolder dlFolder)
		throws PortalException {

		if (dlFolder == null) {
			return null;
		}

		Repository repository =
			PortletFileRepositoryUtil.fetchPortletRepository(
				dlFolder.getGroupId(), FragmentPortletKeys.FRAGMENT);

		if ((repository == null) ||
			(repository.getRepositoryId() != dlFolder.getRepositoryId())) {

			return null;
		}

		DLFolder parentDLFolder = DLFolderLocalServiceUtil.fetchDLFolder(
			dlFolder.getParentFolderId());

		while ((parentDLFolder != null) && !parentDLFolder.isMountPoint()) {
			dlFolder = parentDLFolder;

			parentDLFolder = DLFolderLocalServiceUtil.fetchDLFolder(
				dlFolder.getParentFolderId());
		}

		FragmentCollection fragmentCollection =
			FragmentCollectionLocalServiceUtil.fetchFragmentCollection(
				dlFolder.getGroupId(), dlFolder.getName());

		if ((fragmentCollection == null) ||
			(fragmentCollection.getResourcesFolderId(false) !=
				dlFolder.getFolderId())) {

			return null;
		}

		return fragmentCollection;
	}

}