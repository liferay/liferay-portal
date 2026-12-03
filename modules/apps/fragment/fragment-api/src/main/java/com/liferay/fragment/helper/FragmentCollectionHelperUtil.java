/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.helper;

import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.module.service.Snapshot;

/**
 * @author Rubén Pulido
 */
public class FragmentCollectionHelperUtil {

	public static FragmentCollection getFragmentCollection(DLFolder dlFolder)
		throws PortalException {

		FragmentCollectionHelper fragmentCollectionHelper =
			getFragmentCollectionHelper();

		return fragmentCollectionHelper.getFragmentCollection(dlFolder);
	}

	public static FragmentCollectionHelper getFragmentCollectionHelper() {
		return _fragmentCollectionHelperSnapshot.get();
	}

	private static final Snapshot<FragmentCollectionHelper>
		_fragmentCollectionHelperSnapshot = new Snapshot<>(
			FragmentCollectionHelperUtil.class, FragmentCollectionHelper.class);

}