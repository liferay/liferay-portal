/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.contacts;

import com.liferay.osb.faro.web.internal.controller.BaseFaroController;
import com.liferay.portal.kernel.model.RoleConstants;

import jakarta.annotation.security.RolesAllowed;

import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;
import java.util.Map;

import org.osgi.service.component.annotations.Component;

/**
 * @author Rachael Koestartyo
 */
@Component(service = ConnectorFaroController.class)
@Path("/{groupId}/connector")
@Produces(MediaType.APPLICATION_JSON)
public class ConnectorFaroController extends BaseFaroController {

	@GET
	@Path("/{providerType}")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public Map<String, Object> getConnector(
			@PathParam("groupId") long groupId,
			@PathParam("providerType") String providerType)
		throws Exception {

		return contactsEngineClient.getConnector(
			faroProjectLocalService.getFaroProjectByGroupId(groupId),
			providerType);
	}

	@GET
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public List<Map<String, Object>> getConnectors(
			@PathParam("groupId") long groupId)
		throws Exception {

		return contactsEngineClient.getConnectors(
			faroProjectLocalService.getFaroProjectByGroupId(groupId));
	}

	@Path("/g2/products")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public List<Map<String, Object>> getG2Products(
			@PathParam("groupId") long groupId,
			@FormParam("apiToken") String apiToken,
			@FormParam("dataSourceId") String dataSourceId)
		throws Exception {

		return contactsEngineClient.getG2Products(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), apiToken,
			dataSourceId);
	}

}