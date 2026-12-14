/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.osb.faro.engine.client.model.Organization;

/**
 * @author Matthew Kong
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class OrganizationDisplay {

	public OrganizationDisplay() {
		this(null, null, 0, null, null);
	}

	public OrganizationDisplay(Organization organization) {
		this(
			organization.getId(), organization.getName(),
			organization.getOrganizationPK(), organization.getParentName(),
			organization.getType());
	}

	private OrganizationDisplay(
		String id, String name, long organizationPK, String parentName,
		String type) {

		_id = id;
		_name = name;
		_organizationPK = organizationPK;
		_parentName = parentName;
		_type = type;
	}

	private final String _id;
	private final String _name;
	private final long _organizationPK;
	private final String _parentName;
	private final String _type;

}