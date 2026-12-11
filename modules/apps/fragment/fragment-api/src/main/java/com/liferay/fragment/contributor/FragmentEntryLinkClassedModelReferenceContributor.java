/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.contributor;

import com.liferay.fragment.model.FragmentEntryLink;

import java.util.Set;

/**
 * @author Lourdes Fernández Besada
 */
public interface FragmentEntryLinkClassedModelReferenceContributor {

	public void contribute(
		Set<ClassedModelReference> classedModelReferences,
		FragmentEntryLink fragmentEntryLink);

}