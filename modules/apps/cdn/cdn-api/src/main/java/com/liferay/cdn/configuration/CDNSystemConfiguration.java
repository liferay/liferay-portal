/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.configuration;

import aQute.bnd.annotation.metatype.Meta;

import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;

/**
 * @author Gianmarco Brunialti Masera
 */
@ExtendedObjectClassDefinition(
	category = "cdn", featureFlagKey = "LPD-107638",
	scope = ExtendedObjectClassDefinition.Scope.SYSTEM
)
@Meta.OCD(
	id = "com.liferay.cdn.configuration.CDNSystemConfiguration",
	localization = "content/Language", name = "cdn-system-configuration-name"
)
public interface CDNSystemConfiguration {

	@Meta.AD(
		deflt = "full", description = "cdn-manual-purge-scope-help",
		name = "manual-purge-scope", optionLabels = {"full", "page-and-site"},
		optionValues = {"full", "page-and-site"}, required = false
	)
	public String manualPurgeScope();

}