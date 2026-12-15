/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.contacts;

import com.liferay.osb.faro.engine.client.model.AccountLifecycleMetricDefinition;
import com.liferay.osb.faro.engine.client.model.Results;
import com.liferay.osb.faro.web.internal.controller.BaseFaroController;
import com.liferay.osb.faro.web.internal.exception.FaroException;
import com.liferay.osb.faro.web.internal.model.display.FaroFDSResultsDisplay;
import com.liferay.osb.faro.web.internal.param.FaroParam;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.util.Validator;

import jakarta.annotation.security.RolesAllowed;

import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

import org.osgi.service.component.annotations.Component;

/**
 * @author Leslie Wong
 */
@Component(service = AccountLifecycleMetricFaroController.class)
@Path("/{groupId}/account-lifecycle-metric")
@Produces(MediaType.APPLICATION_JSON)
public class AccountLifecycleMetricFaroController extends BaseFaroController {

	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public AccountLifecycleMetricDefinition
			createAccountLifecycleMetricDefinition(
				@PathParam("groupId") long groupId,
				@FormParam("accountLifecycleMetric") FaroParam
					<AccountLifecycleMetricDefinition>
						accountLifecycleMetricDefinitionFaroParam,
				@QueryParam("channelId") String channelId)
		throws Exception {

		if (Validator.isNull(channelId)) {
			throw new FaroException("Invalid channel ID: " + channelId);
		}

		return contactsEngineClient.addAccountLifecycleMetricDefinition(
			faroProjectLocalService.getFaroProjectByGroupId(groupId),
			accountLifecycleMetricDefinitionFaroParam.getValue(), channelId,
			getUserId());
	}

	@DELETE
	@Path("/{id}")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public void deleteAccountLifecycleMetricDefinition(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@FormParam("replacementMetricId") String
				replacementAccountLifecycleMetricId)
		throws Exception {

		contactsEngineClient.deleteAccountLifecycleMetricDefinition(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), id,
			replacementAccountLifecycleMetricId);
	}

	@GET
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public FaroFDSResultsDisplay<AccountLifecycleMetricDefinition>
			getAccountLifecycleMetricDefinitionsFaroFDSResultsDisplay(
				@PathParam("groupId") long groupId,
				@QueryParam("channelId") Long channelId,
				@QueryParam("source") String source)
		throws Exception {

		List<AccountLifecycleMetricDefinition>
			accountLifecycleMetricDefinitions =
				contactsEngineClient.getAccountLifecycleMetricDefinitions(
					faroProjectLocalService.getFaroProjectByGroupId(groupId),
					channelId, source);

		return new FaroFDSResultsDisplay<>(
			new Results<>(
				accountLifecycleMetricDefinitions,
				accountLifecycleMetricDefinitions.size()),
			1, accountLifecycleMetricDefinitions.size());
	}

	@Path("/{id}")
	@PUT
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public AccountLifecycleMetricDefinition
			updateAccountLifecycleMetricDefinition(
				@PathParam("groupId") long groupId, @PathParam("id") String id,
				@FormParam("accountLifecycleMetric") FaroParam
					<AccountLifecycleMetricDefinition>
						accountLifecycleMetricDefinitionFaroParam)
		throws Exception {

		AccountLifecycleMetricDefinition accountLifecycleMetricDefinition =
			accountLifecycleMetricDefinitionFaroParam.getValue();

		accountLifecycleMetricDefinition.setId(id);

		return contactsEngineClient.updateAccountLifecycleMetricDefinition(
			faroProjectLocalService.getFaroProjectByGroupId(groupId),
			accountLifecycleMetricDefinition, getUserId());
	}

}