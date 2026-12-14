/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.web.internal.frontend.taglib.form.navigator;

import com.liferay.frontend.taglib.form.navigator.FormNavigatorEntry;

import org.osgi.service.component.annotations.Component;

/**
 * @author Eudaldo Alonso
 */
@Component(
	property = "form.navigator.entry.order:Integer=100",
	service = FormNavigatorEntry.class
)
public class JournalDDMTemplateBasicInfoFormNavigatorEntry
	extends BaseJournalDDMTemplateFormNavigatorEntry {

	@Override
	public String getKey() {
		return "basic-information";
	}

	@Override
	protected String getJspPath() {
		return "/ddm_template/edit_basic_info.jsp";
	}

}