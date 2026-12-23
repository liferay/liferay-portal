/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.api;

import com.liferay.oauth2.provider.scope.RequiresScope;
import com.liferay.osb.faro.engine.client.constants.OSBAsahHeaderConstants;
import com.liferay.osb.faro.engine.client.exception.NoSuchEntryException;
import com.liferay.osb.faro.engine.client.util.EngineServiceURLUtil;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.web.internal.application.ApiApplication;
import com.liferay.osb.faro.web.internal.context.GroupInfo;
import com.liferay.osb.faro.web.internal.controller.BaseFaroController;
import com.liferay.portal.kernel.model.User;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.net.URI;

import java.nio.charset.StandardCharsets;

import java.util.Map;

import org.apache.http.HttpEntity;
import org.apache.http.StatusLine;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.entity.ByteArrayEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.util.EntityUtils;

import org.osgi.service.component.annotations.Component;

/**
 * @author Leslie Wong
 */
@Component(service = ImportedAccountsFaroController.class)
@Path("/imported_accounts")
@Produces(MediaType.APPLICATION_JSON)
@RequiresScope(ApiApplication.OAuth2ScopeAliases.IMPORTEDACCOUNTS_WRITE)
public class ImportedAccountsFaroController extends BaseFaroController {

	@GET
	@Path("/{dataSourceId}/requests/{requestId}")
	public Map<String, Object> getImportedAccountsRequest(
			@PathParam("dataSourceId") String dataSourceId,
			@Context GroupInfo groupInfo,
			@PathParam("requestId") String requestId)
		throws Exception {

		try {
			return contactsEngineClient.getImportedAccountsRequest(
				faroProjectLocalService.getFaroProjectByGroupId(
					groupInfo.getGroupId()),
				dataSourceId, requestId);
		}
		catch (NoSuchEntryException noSuchEntryException) {
			throw new WebApplicationException(
				Response.status(
					Response.Status.NOT_FOUND
				).entity(
					noSuchEntryException.getMessage()
				).type(
					MediaType.APPLICATION_JSON
				).build());
		}
	}

	@Consumes(MediaType.APPLICATION_JSON)
	@Path("/{dataSourceId}")
	@POST
	public Response postImportedAccounts(
			@PathParam("dataSourceId") String dataSourceId,
			@Context GroupInfo groupInfo, String requestBody)
		throws Exception {

		HttpClientBuilder httpClientBuilder = HttpClientBuilder.create();

		try (CloseableHttpClient closeableHttpClient =
				httpClientBuilder.build()) {

			FaroProject faroProject =
				faroProjectLocalService.getFaroProjectByGroupId(
					groupInfo.getGroupId());

			URIBuilder uriBuilder = new URIBuilder(
				EngineServiceURLUtil.getPublisherURL(
					faroProject, "/imported-accounts/" + dataSourceId));

			URI uri = uriBuilder.build();

			HttpPost httpPost = new HttpPost(uri);

			httpPost.setEntity(
				new ByteArrayEntity(
					requestBody.getBytes(StandardCharsets.UTF_8)));

			User user = getUser();

			httpPost.setHeader(
				OSBAsahHeaderConstants.AUTHOR_USER_ID,
				String.valueOf(user.getUserId()));
			httpPost.setHeader(
				OSBAsahHeaderConstants.AUTHOR_USER_NAME, user.getFullName());

			httpPost.setHeader(
				OSBAsahHeaderConstants.FARO_BACKEND_SECURITY_SIGNATURE,
				getSecuritySignature(uri));
			httpPost.setHeader(
				OSBAsahHeaderConstants.PROJECT_ID, faroProject.getProjectId());
			httpPost.setHeader("content-type", "application/json");

			try (CloseableHttpResponse closeableHttpResponse =
					closeableHttpClient.execute(httpPost)) {

				HttpEntity httpEntity = closeableHttpResponse.getEntity();
				StatusLine statusLine = closeableHttpResponse.getStatusLine();

				return Response.status(
					statusLine.getStatusCode()
				).entity(
					EntityUtils.toString(httpEntity, StandardCharsets.UTF_8)
				).type(
					MediaType.APPLICATION_JSON
				).build();
			}
		}
	}

}