/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.rest.internal.resource.v1_0;

import com.liferay.portal.vulcan.resource.OpenAPIResource;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;

import jakarta.annotation.Generated;

import jakarta.servlet.http.HttpServletRequest;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.lang.reflect.Method;

import java.util.HashSet;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Leslie Wong
 * @generated
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v1_0/openapi.properties",
	service = OpenAPIResourceImpl.class
)
@Generated("")
@OpenAPIDefinition(
	info = @Info(description = "Read only headless REST API for LDP (Liferay Data Platform). Exposes account lifecycles, accounts, acquisitions, asset summary metrics, data sources, event attribute definitions, event definitions, events, individuals, individual segments, interests, page metrics, properties, search terms, visit frequency metrics, and visitor metrics for use as MCP tools and external integrations. All endpoints are scoped to a provisioned LDP workspace. Every tool accepts a `fields` input: request only the fields you need, especially on lists, and leave out the heavy fields `demographics`, `events` and `attributes` unless the question needs them. A Java client JAR is available for use with the group ID 'com.liferay', artifact ID 'com.liferay.osb.faro.rest.client', and version '1.0.0'.", license = @License(name = "Apache 2.0", url = "http://www.apache.org/licenses/LICENSE-2.0.html"), title = "LDP Headless REST API", version = "v1.0")
)
@Path("/v1.0")
public class OpenAPIResourceImpl {

	@GET
	@Path("/openapi.{type:json|yaml}")
	@Produces({MediaType.APPLICATION_JSON, "application/yaml"})
	public Response getOpenAPI(
			@Context HttpServletRequest httpServletRequest,
			@PathParam("type") String type, @Context UriInfo uriInfo)
		throws Exception {

		Class<? extends OpenAPIResource> clazz = _openAPIResource.getClass();

		try {
			Method method = clazz.getMethod(
				"getOpenAPI", HttpServletRequest.class, Set.class, String.class,
				UriInfo.class);

			return (Response)method.invoke(
				_openAPIResource, httpServletRequest, _resourceClasses, type,
				uriInfo);
		}
		catch (NoSuchMethodException noSuchMethodException1) {
			try {
				Method method = clazz.getMethod(
					"getOpenAPI", Set.class, String.class, UriInfo.class);

				return (Response)method.invoke(
					_openAPIResource, _resourceClasses, type, uriInfo);
			}
			catch (NoSuchMethodException noSuchMethodException2) {
				return _openAPIResource.getOpenAPI(_resourceClasses, type);
			}
		}
	}

	@Reference
	private OpenAPIResource _openAPIResource;

	private final Set<Class<?>> _resourceClasses = new HashSet<Class<?>>() {
		{
			add(AccountResourceImpl.class);

			add(AccountLifecycleResourceImpl.class);

			add(AccountLifecycleHistoryResourceImpl.class);

			add(AccountLifecycleStageMetricResourceImpl.class);

			add(AccountLifecycleStageTransitionResourceImpl.class);

			add(AcquisitionResourceImpl.class);

			add(AssetSummaryMetricResourceImpl.class);

			add(CampaignResourceImpl.class);

			add(CampaignMetricResourceImpl.class);

			add(ChannelResourceImpl.class);

			add(DataSourceResourceImpl.class);

			add(EventResourceImpl.class);

			add(EventAttributeDefinitionResourceImpl.class);

			add(EventDefinitionResourceImpl.class);

			add(EventMetricResourceImpl.class);

			add(IndividualResourceImpl.class);

			add(IndividualSegmentResourceImpl.class);

			add(IndividualSegmentMembershipResourceImpl.class);

			add(IndividualSegmentMembershipChangeResourceImpl.class);

			add(IndividualSegmentMembershipChangeMetricResourceImpl.class);

			add(InterestResourceImpl.class);

			add(PageMetricResourceImpl.class);

			add(SearchTermResourceImpl.class);

			add(UserSessionResourceImpl.class);

			add(VisitFrequencyMetricResourceImpl.class);

			add(VisitorMetricResourceImpl.class);

			add(WorkspaceResourceImpl.class);

			add(OpenAPIResourceImpl.class);
		}
	};

}
// LIFERAY-REST-BUILDER-HASH:1028912440