/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.model.listener;

import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.repository.model.FileEntry;

import org.osgi.service.component.annotations.Component;

/**
 * @author Alvaro Fernandez Gonzalez
 */
@Component(service = ModelListener.class)
public class DLFileEntryModelListener
	extends BaseFragmentEntryLinkCacheModelListener<DLFileEntry> {

	@Override
	public void onAfterUpdate(
		DLFileEntry originalDLFileEntry, DLFileEntry dlFileEntry) {

		removeFragmentEntryLinkCaches(
			portal.getClassNameId(FileEntry.class),
			dlFileEntry.getFileEntryId());
	}

}