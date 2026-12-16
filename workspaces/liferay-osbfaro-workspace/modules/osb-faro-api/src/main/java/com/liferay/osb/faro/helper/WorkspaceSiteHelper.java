/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.helper;

import com.liferay.osb.faro.model.FaroProject;
import com.liferay.portal.kernel.exception.PortalException;

/**
 * @author Eudaldo Alonso
 */
public interface WorkspaceSiteHelper {

	public void initialize(FaroProject faroProject) throws PortalException;

	public void updateLayoutPermissions(FaroProject faroProject)
		throws PortalException;

	public void updateMasterLayouts(FaroProject faroProject);

}