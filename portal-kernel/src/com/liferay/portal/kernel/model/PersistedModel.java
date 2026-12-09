/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.model;

import com.liferay.portal.kernel.template.TemplateRestricted;

/**
 * @author Connor McKay
 */
public interface PersistedModel {

	/**
	 * Updates this model instance in the database or adds it if it does not yet
	 * exist. Also notifies the appropriate model listeners.
	 */
	@TemplateRestricted
	public void persist();

}