/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.model;

import com.liferay.expando.kernel.model.ExpandoBridge;
import com.liferay.portal.kernel.template.TemplateRestricted;

import java.io.Serializable;

/**
 * @author Brian Wing Shun Chan
 */
public interface ClassedModel {

	@TemplateRestricted
	public ExpandoBridge getExpandoBridge();

	public Class<?> getModelClass();

	public String getModelClassName();

	public Serializable getPrimaryKeyObj();

	@TemplateRestricted
	public void setPrimaryKeyObj(Serializable primaryKeyObj);

}