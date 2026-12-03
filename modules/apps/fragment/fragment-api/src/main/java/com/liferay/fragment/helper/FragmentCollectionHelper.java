/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.helper;

import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.portal.kernel.exception.PortalException;

/**
 * @author Rubén Pulido
 */
public interface FragmentCollectionHelper {

	public FragmentCollection getFragmentCollection(DLFolder dlFolder)
		throws PortalException;

}