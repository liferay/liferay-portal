/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.api;

import com.liferay.oauth2.provider.scope.RequiresScope;
import com.liferay.osb.faro.engine.client.exception.FaroEngineClientException;
import com.liferay.osb.faro.engine.client.exception.InvalidFilterException;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.util.DateUtil;
import com.liferay.osb.faro.util.FaroThreadLocal;
import com.liferay.osb.faro.web.internal.application.ApiApplication;
import com.liferay.osb.faro.web.internal.context.GroupInfo;
import com.liferay.osb.faro.web.internal.controller.BaseFaroController;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Validator;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Marcellus Tavares
 */
@Component(service = ReportFaroController.class)
@Path("/reports")
@Produces(MediaType.APPLICATION_JSON)
@RequiresScope(ApiApplication.OAuth2ScopeAliases.REPORTS_EVERYTHING)
public class ReportFaroController extends BaseFaroController {

	@GET
	@Path("{any:(?!/export.*).*}")
	public Object get(@Context GroupInfo groupInfo, @Context UriInfo uriInfo)
		throws Exception {

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(
				groupInfo.getGroupId());

		try {
			return contactsEngineClient.get(
				faroProject, _createHeaders(uriInfo.getBaseUri()),
				"/api/" + uriInfo.getPath(), uriInfo.getQueryParameters(),
				Map.class);
		}
		catch (FaroEngineClientException faroEngineClientException) {
			_log.error(faroEngineClientException);

			JSONObject jsonObject = _jsonFactory.createJSONObject(
				faroEngineClientException.getMessage());

			return _reportFaroControllerResponseFactory.create(
				jsonObject.getString("message"), jsonObject.getInt("status"));
		}
	}

	@GET
	@Path("/export/{type}")
	public Object get(
			@QueryParam("fromDate") String fromDateString,
			@Context GroupInfo groupInfo,
			@QueryParam("toDate") String toDateString,
			@PathParam("type") String type)
		throws Exception {

		if (!_exportTypes.contains(type)) {
			return _reportFaroControllerResponseFactory.create(
				"The \"type\" query parameter must be either \"event\", " +
					"\"identity\", \"individual\", \"membership\", \"page\", " +
						"or \"segment\".",
				Response.Status.BAD_REQUEST);
		}

		if (Validator.isBlank(fromDateString) ||
			Validator.isBlank(toDateString)) {

			return _reportFaroControllerResponseFactory.create(
				"\"fromDate\" and \"toDate\" query parameters are mandatory " +
					"and must be ISO 8601 compliant " +
						DateUtil.PATTERN_DATE_TIME,
				Response.Status.BAD_REQUEST);
		}

		Date fromDate;
		Date toDate;

		try {
			fromDate = _toUTCDate(fromDateString);
			toDate = _toUTCDate(toDateString);
		}
		catch (Exception exception) {
			_log.error(exception);

			return _reportFaroControllerResponseFactory.create(
				"Both dates in range must be ISO 8601 compliant " +
					DateUtil.PATTERN_DATE_TIME,
				Response.Status.BAD_REQUEST);
		}

		if (fromDate.after(toDate)) {
			return _reportFaroControllerResponseFactory.create(
				"Wrong range date. \"fromDate\" cannot be after \"toDate\"",
				Response.Status.BAD_REQUEST);
		}

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(
				groupInfo.getGroupId());

		String path = "/api/reports/export/" + type;

		Map<String, Object> responseMap;

		Map<String, List<String>> queryParameters =
			HashMapBuilder.<String, List<String>>put(
				"fromDate", Collections.singletonList(fromDateString)
			).put(
				"toDate", Collections.singletonList(toDateString)
			).build();

		try {
			responseMap = contactsEngineClient.get(
				faroProject, Collections.emptyMap(), path, queryParameters,
				Map.class);
		}
		catch (FaroEngineClientException faroEngineClientException) {
			if (faroEngineClientException instanceof InvalidFilterException) {
				Response.ResponseBuilder responseBuilder = Response.status(
					Response.Status.BAD_REQUEST);

				String description = "";

				JSONObject jsonObject = _jsonFactory.createJSONObject(
					faroEngineClientException.getMessage());

				JSONObject errorAttributesJSONObject = jsonObject.getJSONObject(
					"errorAttributes");

				if (errorAttributesJSONObject != null) {
					description = errorAttributesJSONObject.getString(
						"message", "");
				}

				return responseBuilder.entity(
					HashMapBuilder.put(
						"description", description
					).put(
						"message", "Bad Request"
					).build()
				).build();
			}

			_log.error(faroEngineClientException);

			JSONObject jsonObject = _jsonFactory.createJSONObject(
				faroEngineClientException.getMessage());

			return _reportFaroControllerResponseFactory.create(
				jsonObject.getString("message"), jsonObject.getInt("status"));
		}
		catch (Exception exception) {
			_log.error(exception);

			return _reportFaroControllerResponseFactory.create(
				"An internal problem happened when trying to reach our " +
					"services",
				Response.Status.INTERNAL_SERVER_ERROR);
		}

		String status = MapUtil.getString(responseMap, "status");

		if (!Objects.equals(status, "COMPLETED")) {
			return _reportFaroControllerResponseFactory.create(
				responseMap, Response.Status.OK);
		}

		StreamingOutput streamingOutput = outputStream -> {
			try {
				FaroThreadLocal.setCacheEnabled(false);

				contactsEngineClient.getToOutputStream(
					faroProject,
					HashMapBuilder.put(
						"Accept", "application/octet-stream, */*"
					).build(),
					String.format("%s/file", path), queryParameters,
					outputStream);
			}
			catch (Exception exception) {
				_log.error(exception);
			}

			outputStream.flush();
		};

		return Response.ok(
			streamingOutput, "application/zip"
		).build();
	}

	private Map<String, String> _createHeaders(URI baseURI) {
		return HashMapBuilder.put(
			"X-Liferay-Origin-Forwarded-Host", baseURI.getHost()
		).put(
			"X-Liferay-Origin-Forwarded-Port", String.valueOf(baseURI.getPort())
		).put(
			"X-Liferay-Origin-Forwarded-Proto", baseURI.getScheme()
		).build();
	}

	private Date _toUTCDate(String dateString) {
		LocalDateTime localDateTime = LocalDateTime.parse(
			dateString, _dateTimeFormatter);

		ZonedDateTime zonedDateTime = localDateTime.atZone(ZoneOffset.UTC);

		return Date.from(zonedDateTime.toInstant());
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ReportFaroController.class);

	private static final DateTimeFormatter _dateTimeFormatter =
		DateTimeFormatter.ofPattern(DateUtil.PATTERN_DATE_TIME);
	private static final List<String> _exportTypes = new ArrayList<String>() {
		{
			add("event");
			add("identity");
			add("individual");
			add("membership");
			add("page");
			add("segment");
		}
	};
	private static final ReportControllerResponseFactory
		_reportFaroControllerResponseFactory =
			new ReportControllerResponseFactory();

	@Reference
	private JSONFactory _jsonFactory;

}