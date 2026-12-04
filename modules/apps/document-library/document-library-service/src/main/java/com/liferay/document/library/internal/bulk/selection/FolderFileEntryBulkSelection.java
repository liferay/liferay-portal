/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.internal.bulk.selection;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.bulk.selection.BulkSelection;
import com.liferay.bulk.selection.BulkSelectionFactory;
import com.liferay.document.library.kernel.service.DLAppService;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.repository.RepositoryProvider;
import com.liferay.portal.kernel.repository.model.BaseRepositoryModelOperation;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.RepositoryModelOperation;

import java.util.Map;

/**
 * @author Adolfo Pérez
 */
public class FolderFileEntryBulkSelection
	extends BaseFolderEntryBulkSelection<FileEntry> {

	public FolderFileEntryBulkSelection(
		AssetEntryLocalService assetEntryLocalService,
		DLAppService dlAppService, long folderId,
		Map<String, String[]> parameterMap, long repositoryId,
		RepositoryProvider repositoryProvider) {

		super(repositoryId, folderId, parameterMap, repositoryProvider);

		_assetEntryLocalService = assetEntryLocalService;
		_dlAppService = dlAppService;
		_folderId = folderId;
		_repositoryId = repositoryId;
	}

	@Override
	public Class<? extends BulkSelectionFactory>
		getBulkSelectionFactoryClass() {

		return FileEntryBulkSelectionFactory.class;
	}

	@Override
	public long getSize() throws PortalException {
		return _dlAppService.getFileEntriesCount(_repositoryId, _folderId);
	}

	@Override
	public BulkSelection<AssetEntry> toAssetEntryBulkSelection() {
		return new FileEntryAssetEntryBulkSelection(
			_assetEntryLocalService, this);
	}

	@Override
	protected <E extends PortalException> RepositoryModelOperation
		getRepositoryModelOperation(
			UnsafeConsumer<? super FileEntry, E> action) {

		return new BaseRepositoryModelOperation() {

			@Override
			public void execute(FileEntry fileEntry) throws E {
				action.accept(fileEntry);
			}

		};
	}

	private final AssetEntryLocalService _assetEntryLocalService;
	private final DLAppService _dlAppService;
	private final long _folderId;
	private final long _repositoryId;

}