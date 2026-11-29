/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.demo.data.creator.internal;

import com.liferay.document.library.demo.data.creator.RootFolderDemoDataCreator;
import com.liferay.document.library.kernel.exception.NoSuchFolderException;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.service.ServiceContext;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Alejandro Hernández
 */
@Component(service = RootFolderDemoDataCreator.class)
public class RootFolderDemoDataCreatorImpl
	implements RootFolderDemoDataCreator {

	@Override
	public Folder create(long userId, long groupId) throws PortalException {
		return create(userId, groupId, "Demo");
	}

	@Override
	public Folder create(long userId, long groupId, String name)
		throws PortalException {

		return _createFolder(userId, groupId, 0, name);
	}

	@Override
	public void delete() throws PortalException {
		for (long folderId : _folderIds) {
			try {
				_dlAppLocalService.deleteFolder(folderId);
			}
			catch (NoSuchFolderException noSuchFolderException) {
				if (_log.isWarnEnabled()) {
					_log.warn(noSuchFolderException);
				}
			}

			_folderIds.remove(folderId);
		}
	}

	private Folder _createFolder(
			long userId, long groupId, long folderId, String name)
		throws PortalException {

		Folder folder = null;

		try {
			folder = _dlAppLocalService.getFolder(groupId, folderId, name);
		}
		catch (NoSuchFolderException noSuchFolderException) {
			if (_log.isWarnEnabled()) {
				_log.warn(noSuchFolderException);
			}

			folder = _dlAppLocalService.addFolder(
				null, userId, groupId, folderId, name, StringPool.BLANK,
				new ServiceContext());
		}

		_folderIds.add(folder.getFolderId());

		return folder;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		RootFolderDemoDataCreatorImpl.class);

	@Reference
	private DLAppLocalService _dlAppLocalService;

	private final List<Long> _folderIds = new CopyOnWriteArrayList<>();

}