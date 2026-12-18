/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.learn.web.internal.servlet.taglib;

import com.liferay.portal.kernel.servlet.taglib.BaseJSPDynamicInclude;
import com.liferay.portal.kernel.servlet.taglib.DynamicInclude;

import org.osgi.service.component.annotations.Component;

/**
 * @author Hai Yu
 */
@Component(
	property = "dynamic.include.key=/html/portal/setup_wizard.jsp#help_link",
	service = DynamicInclude.class
)
public class LearnMessageJSPDynamicInclude extends BaseJSPDynamicInclude {

	@Override
	protected String getJspPath() {
		return "/dynamic_include/view.jsp";
	}

}