/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.helper;

import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.service.DLFolderLocalService;
import com.liferay.fragment.constants.FragmentPortletKeys;
import com.liferay.fragment.helper.FragmentCollectionHelper;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepository;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Rubén Pulido
 */
@Component(service = FragmentCollectionHelper.class)
public class FragmentCollectionHelperImpl implements FragmentCollectionHelper {

	@Override
	public FragmentCollection getFragmentCollection(DLFolder dlFolder)
		throws PortalException {

		if (dlFolder == null) {
			return null;
		}

		Repository repository = _portletFileRepository.fetchPortletRepository(
			dlFolder.getGroupId(), FragmentPortletKeys.FRAGMENT);

		if ((repository == null) ||
			(repository.getRepositoryId() != dlFolder.getRepositoryId())) {

			return null;
		}

		DLFolder parentDLFolder = _dlFolderLocalService.fetchDLFolder(
			dlFolder.getParentFolderId());

		while ((parentDLFolder != null) && !parentDLFolder.isMountPoint()) {
			dlFolder = parentDLFolder;

			parentDLFolder = _dlFolderLocalService.fetchDLFolder(
				dlFolder.getParentFolderId());
		}

		FragmentCollection fragmentCollection =
			_fragmentCollectionLocalService.fetchFragmentCollection(
				dlFolder.getGroupId(), dlFolder.getName());

		if ((fragmentCollection == null) ||
			(fragmentCollection.getResourcesFolderId(false) !=
				dlFolder.getFolderId())) {

			return null;
		}

		return fragmentCollection;
	}

	@Reference
	private DLFolderLocalService _dlFolderLocalService;

	@Reference
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

	@Reference
	private PortletFileRepository _portletFileRepository;

}