/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.contacts;

import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileVersion;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.osb.faro.constants.ContactsConstants;
import com.liferay.osb.faro.engine.client.constants.FieldMappingConstants;
import com.liferay.osb.faro.engine.client.exception.InvalidFilterException;
import com.liferay.osb.faro.engine.client.model.ChannelDataSource;
import com.liferay.osb.faro.engine.client.model.ChannelsConfiguration;
import com.liferay.osb.faro.engine.client.model.Credentials;
import com.liferay.osb.faro.engine.client.model.DataSource;
import com.liferay.osb.faro.engine.client.model.DataSourceEntity;
import com.liferay.osb.faro.engine.client.model.DataSourceEntityFilterValue;
import com.liferay.osb.faro.engine.client.model.DataSourceFieldCatalogEntry;
import com.liferay.osb.faro.engine.client.model.DataSourceProgress;
import com.liferay.osb.faro.engine.client.model.Event;
import com.liferay.osb.faro.engine.client.model.Field;
import com.liferay.osb.faro.engine.client.model.FieldMapping;
import com.liferay.osb.faro.engine.client.model.FieldMappingMap;
import com.liferay.osb.faro.engine.client.model.Individual;
import com.liferay.osb.faro.engine.client.model.IndividualSegment;
import com.liferay.osb.faro.engine.client.model.Provider;
import com.liferay.osb.faro.engine.client.model.Results;
import com.liferay.osb.faro.engine.client.model.credentials.OAuth1Credentials;
import com.liferay.osb.faro.engine.client.model.credentials.OAuth2Credentials;
import com.liferay.osb.faro.engine.client.model.credentials.TokenCredentials;
import com.liferay.osb.faro.engine.client.model.provider.CSVProvider;
import com.liferay.osb.faro.engine.client.model.provider.ConnectorProvider;
import com.liferay.osb.faro.engine.client.model.provider.DemandbaseProvider;
import com.liferay.osb.faro.engine.client.model.provider.HubSpotProvider;
import com.liferay.osb.faro.engine.client.model.provider.ImportedAccountsProvider;
import com.liferay.osb.faro.engine.client.model.provider.LiferayProvider;
import com.liferay.osb.faro.engine.client.model.provider.MarketoCampaignProvider;
import com.liferay.osb.faro.engine.client.model.provider.MarketoProvider;
import com.liferay.osb.faro.engine.client.model.provider.SalesforceProvider;
import com.liferay.osb.faro.engine.client.util.EngineServiceURLUtil;
import com.liferay.osb.faro.engine.client.util.OrderByField;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.util.FaroPermissionChecker;
import com.liferay.osb.faro.util.FaroPropsValues;
import com.liferay.osb.faro.web.internal.annotations.PATCH;
import com.liferay.osb.faro.web.internal.annotations.Unauthenticated;
import com.liferay.osb.faro.web.internal.antivirus.ClamAVScanner;
import com.liferay.osb.faro.web.internal.constants.FaroConstants;
import com.liferay.osb.faro.web.internal.controller.BaseFaroController;
import com.liferay.osb.faro.web.internal.controller.FaroController;
import com.liferay.osb.faro.web.internal.exception.FaroException;
import com.liferay.osb.faro.web.internal.exception.FaroValidationException;
import com.liferay.osb.faro.web.internal.helper.ContactsCSVHelper;
import com.liferay.osb.faro.web.internal.model.display.FaroFDSResultsDisplay;
import com.liferay.osb.faro.web.internal.model.display.FaroResultsDisplay;
import com.liferay.osb.faro.web.internal.model.display.contacts.ChannelDataSourceDisplay;
import com.liferay.osb.faro.web.internal.model.display.contacts.DataSourceDisplay;
import com.liferay.osb.faro.web.internal.model.display.contacts.DataSourceMappingDisplay;
import com.liferay.osb.faro.web.internal.model.display.contacts.DataSourceMetricsDisplay;
import com.liferay.osb.faro.web.internal.model.display.contacts.FieldMappingValuesDisplay;
import com.liferay.osb.faro.web.internal.model.display.contacts.FieldValuesDisplay;
import com.liferay.osb.faro.web.internal.param.FaroParam;
import com.liferay.osb.faro.web.internal.search.FaroSearchContext;
import com.liferay.osb.faro.web.internal.util.FieldMappingUtil;
import com.liferay.osb.faro.web.internal.util.OAuthUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepository;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.ResourceBundleUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import jakarta.annotation.security.RolesAllowed;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.io.File;
import java.io.FileInputStream;

import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import org.apache.commons.collections4.BidiMap;
import org.apache.commons.collections4.bidimap.DualHashBidiMap;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Matthew Kong
 */
@Component(service = {DataSourceFaroController.class, FaroController.class})
@Path("/{groupId}/data_source")
@Produces(MediaType.APPLICATION_JSON)
public class DataSourceFaroController extends BaseFaroController {

	@Path("/connect")
	@POST
	@Unauthenticated
	public Map<String, Object> connect(
			@PathParam("groupId") long groupId,
			@DefaultValue("Liferay") @FormParam("name") String dataSourceName,
			@FormParam("oAuthClientId") String oAuthClientId,
			@FormParam("oAuthClientSecret") String oAuthClientSecret,
			@FormParam("portalURL") String portalURL,
			@FormParam("token") String token)
		throws Exception {

		Long faroProjectId = _tokenManager.getFaroProjectId(token);

		if (faroProjectId == null) {
			throw new FaroException(
				"Unable to connect datasource for token " + token);
		}

		FaroProject faroProject = faroProjectLocalService.getFaroProject(
			faroProjectId);

		DataSource dataSource = null;

		String dataSourceId = _tokenManager.getDataSourceId(token);

		if (dataSourceId == null) {
			dataSource = contactsEngineClient.addDataSource(
				faroProject, null,
				OAuthUtil.getOAuth20Credentials(
					"CLIENT_CREDENTIALS", portalURL, "",
					FaroPropsValues.FARO_URL + "/oauth/receive", oAuthClientId,
					oAuthClientSecret, "LIFERAY"),
				getUserId(), dataSourceName, portalURL, new LiferayProvider(),
				null, null, null, DataSource.Status.ACTIVE.toString());

			_tokenManager.setDataSourceId(dataSource.getId(), token);
		}
		else {
			dataSource = contactsEngineClient.reconnectDataSource(
				faroProject, dataSourceId, null,
				OAuthUtil.getOAuth20Credentials(
					"CLIENT_CREDENTIALS", portalURL, "",
					FaroPropsValues.FARO_URL + "/oauth/receive", oAuthClientId,
					oAuthClientSecret, "LIFERAY"),
				null, null, null, new LiferayProvider(),
				DataSource.Status.ACTIVE.toString(), portalURL, getUserId());

			_tokenManager.clearToken(token);
		}

		faroProject.setDataSourceConnected(true);

		faroProject = faroProjectLocalService.updateFaroProject(faroProject);

		return HashMapBuilder.<String, Object>put(
			"liferayAnalyticsCredentialType", "OAuth 2 Authentication"
		).put(
			"liferayAnalyticsDataSourceId", dataSource.getId()
		).put(
			"liferayAnalyticsEndpointURL",
			EngineServiceURLUtil.getPublisherExternalURL(faroProject)
		).put(
			"liferayAnalyticsFaroBackendSecuritySignature",
			dataSource.getFaroBackendSecuritySignature()
		).put(
			"liferayAnalyticsFaroBackendURL",
			EngineServiceURLUtil.getBackendExternalURL(faroProject)
		).put(
			"liferayAnalyticsProjectId", faroProject.getProjectId()
		).put(
			"liferayAnalyticsURL", dataSource.getWorkspaceURL()
		).put(
			"publicKey", ""
		).build();
	}

	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay createDataSourceDisplay(
			@PathParam("groupId") long groupId,
			@FormParam("authScheme") String authScheme,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("entities") FaroParam
				<List<DataSourceEntity>> entitiesFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("inputs") FaroParam
				<Map<String, String>> inputsFaroParam,
			@FormParam("name") String name,
			@FormParam("providerType") String providerType,
			@DefaultValue("ACTIVE") @FormParam("status") String status)
		throws Exception {

		if (Validator.isNull(providerType)) {
			throw new FaroException("Provider type cannot be blank");
		}

		ConnectorProvider connectorProvider = new ConnectorProvider(
			providerType);

		connectorProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());

		return create(
			groupId, authScheme, null, connectorProvider, name, null,
			entitiesFaroParam.getValue(), null, inputsFaroParam.getValue(),
			status);
	}

	@Path("/demandbase")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay createTypeDemandbase(
			@PathParam("groupId") long groupId,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@FormParam("name") String name,
			@DefaultValue("ACTIVE") @FormParam("status") String status)
		throws Exception {

		DemandbaseProvider demandbaseProvider = new DemandbaseProvider();

		demandbaseProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());

		return create(
			groupId, null, credentials, demandbaseProvider, name, null, null,
			null, null, status);
	}

	@Path("/hubspot")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay createTypeHubSpot(
			@PathParam("groupId") long groupId,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@FormParam("name") String name,
			@DefaultValue("ACTIVE") @FormParam("status") String status)
		throws Exception {

		HubSpotProvider hubSpotProvider = new HubSpotProvider();

		hubSpotProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());

		return create(
			groupId, null, credentials, hubSpotProvider, name, null, null, null,
			null, status);
	}

	@Path("/imported_accounts")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay createTypeImportedAccounts(
			@PathParam("groupId") long groupId,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@FormParam("name") String name,
			@DefaultValue("ACTIVE") @FormParam("status") String status)
		throws Exception {

		ImportedAccountsProvider importedAccountsProvider =
			new ImportedAccountsProvider();

		importedAccountsProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());

		return create(
			groupId, null, new TokenCredentials(), importedAccountsProvider,
			name, null, null, null, null, status);
	}

	@Path("/liferay")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay createTypeLiferay(
			@PathParam("groupId") long groupId,
			@FormParam("credentials") Credentials credentials,
			@DefaultValue(StringPool.BLANK) @FormParam("fieldMappingMaps")
				FaroParam<List<FieldMappingMap>> fieldMappingMapsFaroParam,
			@FormParam("name") String name,
			@DefaultValue("INACTIVE") @FormParam("status") String status,
			@FormParam("url") String url)
		throws Exception {

		DataSourceDisplay dataSourceDisplay = create(
			groupId, null, credentials, new LiferayProvider(), name, url, null,
			null, null, status);

		createFieldMappings(
			faroProjectLocalService.getFaroProjectByGroupId(groupId),
			dataSourceDisplay.getId(),
			FieldMappingConstants.CONTEXT_DEMOGRAPHICS,
			FieldMappingConstants.OWNER_TYPE_INDIVIDUAL,
			fieldMappingMapsFaroParam.getValue());

		return dataSourceDisplay;
	}

	@Path("/marketo")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay createTypeMarketo(
			@PathParam("groupId") long groupId,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@FormParam("name") String name,
			@DefaultValue("ACTIVE") @FormParam("status") String status)
		throws Exception {

		MarketoProvider marketoProvider = new MarketoProvider();

		marketoProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());

		return create(
			groupId, null, credentials, marketoProvider, name, null, null, null,
			null, status);
	}

	@Path("/marketo-campaign")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay createTypeMarketoCampaign(
			@PathParam("groupId") long groupId,
			@FormParam("authScheme") String authScheme,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("contactsConfiguration")
				FaroParam<MarketoCampaignProvider.ContactsConfiguration>
					contactsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@DefaultValue(StringPool.BLANK) @FormParam("entities") FaroParam
				<List<DataSourceEntity>> entitiesFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("inputs") FaroParam
				<Map<String, String>> inputsFaroParam,
			@FormParam("name") String name,
			@DefaultValue("ACTIVE") @FormParam("status") String status,
			@FormParam("url") String url)
		throws Exception {

		MarketoCampaignProvider marketoCampaignProvider =
			new MarketoCampaignProvider();

		marketoCampaignProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());
		marketoCampaignProvider.setContactsConfiguration(
			contactsConfigurationFaroParam.getValue());

		return create(
			groupId, authScheme, credentials, marketoCampaignProvider, name,
			url, entitiesFaroParam.getValue(), null, inputsFaroParam.getValue(),
			status);
	}

	@Path("/salesforce")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay createTypeSalesforce(
			@PathParam("groupId") long groupId,
			@DefaultValue(StringPool.BLANK) @FormParam("accountsConfiguration")
				FaroParam<SalesforceProvider.AccountsConfiguration>
					accountsConfigurationFaroParam,
			@FormParam("authScheme") String authScheme,
			@DefaultValue(StringPool.BLANK) @FormParam("campaignsConfiguration")
				FaroParam<SalesforceProvider.CampaignsConfiguration>
					campaignsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("contactsConfiguration")
				FaroParam<SalesforceProvider.ContactsConfiguration>
					contactsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@DefaultValue(StringPool.BLANK) @FormParam("entities") FaroParam
				<List<DataSourceEntity>> entitiesFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("inputs") FaroParam
				<Map<String, String>> inputsFaroParam,
			@FormParam("name") String name,
			@DefaultValue(StringPool.BLANK)
			@FormParam("opportunitiesConfiguration")
			FaroParam
				<SalesforceProvider.OpportunitiesConfiguration>
					opportunitiesConfigurationFaroParam,
			@DefaultValue("INACTIVE") @FormParam("status") String status,
			@FormParam("url") String url)
		throws Exception {

		SalesforceProvider salesforceProvider = new SalesforceProvider();

		salesforceProvider.setAccountsConfiguration(
			accountsConfigurationFaroParam.getValue());
		salesforceProvider.setCampaignsConfiguration(
			campaignsConfigurationFaroParam.getValue());
		salesforceProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());
		salesforceProvider.setContactsConfiguration(
			contactsConfigurationFaroParam.getValue());
		salesforceProvider.setOpportunitiesConfiguration(
			opportunitiesConfigurationFaroParam.getValue());

		return create(
			groupId, authScheme, credentials, salesforceProvider, name, url,
			entitiesFaroParam.getValue(), null, inputsFaroParam.getValue(),
			status);
	}

	@DELETE
	@Path("/{id}")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public void delete(
			@PathParam("groupId") long groupId, @PathParam("id") String id)
		throws Exception {

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		DataSource dataSource = contactsEngineClient.getDataSource(
			faroProject, id);

		contactsEngineClient.deleteDataSource(faroProject, dataSource.getId());

		_tokenManager.clearToken(
			dataSource.getId(), faroProject.getFaroProjectId());

		Provider provider = dataSource.getProvider();

		String type = provider.getType();

		if (!type.equals(CSVProvider.TYPE)) {
			return;
		}

		try {
			_contactsCSVHelper.deleteFileEntry(groupId, id);
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Could not find CSV file for the datasource: " +
						dataSource.getName(),
					exception);
			}
		}
	}

	@Path("/{id}/disconnect")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public void disconnect(
			@PathParam("groupId") long groupId, @PathParam("id") String id)
		throws Exception {

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		DataSource dataSource = contactsEngineClient.getDataSource(
			faroProject, id);

		if (Objects.equals(
				dataSource.getState(), DataSource.State.DISCONNECTED.name()) &&
			Objects.equals(
				dataSource.getStatus(), DataSource.Status.INACTIVE.name())) {

			User user = getUser();

			ResourceBundle resourceBundle = ResourceBundleUtil.getBundle(
				"content.Language", user.getLocale(), getClass());

			throw new FaroValidationException(
				null,
				_language.get(
					resourceBundle, "data-source-already-disconnected"));
		}

		contactsEngineClient.disconnectDataSource(faroProject, id);
	}

	@Path("/disconnect-all")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public void disconnectAll(@PathParam("groupId") long groupId)
		throws Exception {

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		contactsEngineClient.disconnectDataSources(faroProject);

		faroProject.setDataSourceConnected(false);

		faroProjectLocalService.updateFaroProject(faroProject);
	}

	@Path("/field-catalog")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public Map<String, List<DataSourceFieldCatalogEntry>>
			discoverDataSourceFieldCatalogEntries(
				@PathParam("groupId") long groupId,
				@FormParam("credentials") Credentials credentials,
				@FormParam("url") String url)
		throws Exception {

		DataSource dataSource = new DataSource();

		url = getURL(url);

		dataSource.setCredentials(
			processCredentials(SalesforceProvider.TYPE, credentials, url));

		dataSource.setProvider(new SalesforceProvider());
		dataSource.setUrl(url);

		return contactsEngineClient.discoverDataSourceFieldCatalogEntries(
			faroProjectLocalService.getFaroProjectByGroupId(groupId),
			dataSource);
	}

	public String generateDataSourceAccessToken(
		long groupId, long faroProjectId) {

		String json = JSONUtil.put(
			"token", _tokenManager.getToken(null, faroProjectId)
		).put(
			"url",
			StringBundler.concat(
				FaroPropsValues.FARO_URL, "/o/faro/contacts/", groupId,
				"/data_source/connect")
		).toString();

		return Base64.encode(json.getBytes(StandardCharsets.UTF_8));
	}

	@GET
	@Path("/{id}/channel-data-sources")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public FaroResultsDisplay getChannelDataSourceFaroResultsDisplay(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@QueryParam("enabled") Boolean enabled,
			@QueryParam("name") String name, @QueryParam("cur") int cur,
			@DefaultValue("20") @QueryParam("delta") int delta,
			@DefaultValue(StringPool.BLANK) @QueryParam("orderByFields")
				FaroParam<List<OrderByField>> orderByFieldsFaroParam)
		throws Exception {

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		Results<ChannelDataSource> results =
			contactsEngineClient.getChannelDataSources(
				faroProject, Long.valueOf(id), enabled, name, cur, delta,
				orderByFieldsFaroParam.getValue());
		Function<ChannelDataSource, ChannelDataSourceDisplay> function =
			channelDataSource -> new ChannelDataSourceDisplay(
				contactsEngineClient.getChannel(
					faroProject, channelDataSource.getChannelId()),
				channelDataSource);

		return new FaroResultsDisplay(results, function);
	}

	@GET
	@Path("/{id}/authorization-url")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public Map<String, Object> getDataSourceAuthorizationURL(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@QueryParam("redirectURI") String redirectURI,
			@QueryParam("state") String state)
		throws Exception {

		return contactsEngineClient.getDataSourceAuthorizationURL(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), id,
			redirectURI, state);
	}

	@GET
	@Path("/{id}")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public DataSourceDisplay getDataSourceDisplay(
			@PathParam("groupId") long groupId, @PathParam("id") String id)
		throws Exception {

		return new DataSourceDisplay(
			groupId,
			contactsEngineClient.getDataSource(
				faroProjectLocalService.getFaroProjectByGroupId(groupId), id));
	}

	@GET
	@Path("/{id}/entities")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public List<DataSourceEntity> getDataSourceEntities(
			@PathParam("groupId") long groupId, @PathParam("id") String id)
		throws Exception {

		return contactsEngineClient.getDataSourceEntities(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), id);
	}

	@GET
	@Path("/{id}/entities/{entityType}/filter-values")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public List<DataSourceEntityFilterValue> getDataSourceEntityFilterValues(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@PathParam("entityType") String entityType)
		throws Exception {

		return contactsEngineClient.getDataSourceEntityFilterValues(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), id,
			entityType);
	}

	@GET
	@Path("/{id}/field-catalog")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public Map<String, List<DataSourceFieldCatalogEntry>>
			getDataSourceFieldCatalogEntries(
				@PathParam("groupId") long groupId, @PathParam("id") String id,
				@QueryParam("refresh") boolean refresh)
		throws Exception {

		return contactsEngineClient.getDataSourceFieldCatalogEntries(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), id,
			refresh);
	}

	@GET
	@Path("/{id}/field-catalog/{entityType}")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public FaroFDSResultsDisplay<DataSourceFieldCatalogEntry>
			getDataSourceFieldCatalogEntriesFaroFDSResultsDisplay(
				@PathParam("groupId") long groupId, @PathParam("id") String id,
				@PathParam("entityType") String entityType,
				@QueryParam("filter") String filterString,
				@QueryParam("page") int page,
				@QueryParam("pageSize") int pageSize,
				@QueryParam("search") String search,
				@DefaultValue(StringPool.BLANK) @QueryParam("sort") String
					sortString)
		throws Exception {

		Results<DataSourceFieldCatalogEntry> results =
			contactsEngineClient.getDataSourceFieldCatalogEntries(
				faroProjectLocalService.getFaroProjectByGroupId(groupId),
				entityType, filterString, id, search, page, pageSize,
				sortString);

		return new FaroFDSResultsDisplay<>(results, page, pageSize);
	}

	@Path("/data_source_id")
	@POST
	@Produces(MediaType.TEXT_PLAIN)
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public String getDataSourceId(
			@Context UriInfo uriInfo, @PathParam("groupId") long groupId,
			@FormParam("token") String token)
		throws Exception {

		JSONObject jsonObject = _jsonFactory.createJSONObject(
			new String(Base64.decode(token), StandardCharsets.UTF_8));

		String dataSourceId = _tokenManager.getDataSourceId(
			jsonObject.getString("token"));

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		_tokenManager.clearToken(dataSourceId, faroProject.getFaroProjectId());

		return dataSourceId;
	}

	@GET
	@Path("/{id}/inputs")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public Map<String, Object> getDataSourceInputs(
			@PathParam("groupId") long groupId, @PathParam("id") String id)
		throws Exception {

		return contactsEngineClient.getDataSourceInputs(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), id);
	}

	@GET
	@Path("/mappings")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public List<DataSourceMappingDisplay> getDataSourceMappingDisplays(
			@PathParam("groupId") long groupId,
			@QueryParam("fileVersionId") long fileVersionId,
			@QueryParam("id") String id)
		throws Exception {

		List<DataSourceMappingDisplay> dataSourceMappingDisplays =
			new ArrayList<>();

		List<FieldValuesDisplay> fieldValuesDisplays = getFieldValuesDisplays(
			groupId, 1, null, fileVersionId, id);

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		List<String> dataSourceFieldNames = new ArrayList<>();
		List<Object> dataSourceFieldValues = new ArrayList<>();

		for (FieldValuesDisplay fieldValuesDisplay : fieldValuesDisplays) {
			dataSourceFieldNames.add(fieldValuesDisplay.getName());
			dataSourceFieldValues.add(fieldValuesDisplay.getValues());
		}

		Set<String> fieldNames = new HashSet<>();

		for (List<String> fieldNameList :
				contactsEngineClient.getFieldNamesList(
					faroProject, dataSourceFieldNames,
					FieldMappingConstants.OWNER_TYPE_INDIVIDUAL,
					dataSourceFieldValues)) {

			fieldNames.addAll(fieldNameList);
		}

		Results<FieldMapping> fieldMappingResults =
			contactsEngineClient.getFieldMappings(
				faroProject, FieldMappingConstants.CONTEXT_DEMOGRAPHICS,
				new ArrayList<>(fieldNames), 1, 10000, null);

		Map<String, Field> fieldsMap = new HashMap<>();

		for (List<Field> fieldsList :
				contactsEngineClient.getFieldsList(
					faroProject, FieldMappingConstants.CONTEXT_DEMOGRAPHICS,
					new ArrayList<>(fieldNames), 1, 1, null)) {

			for (Field field : fieldsList) {
				fieldsMap.putIfAbsent(field.getName(), field);
			}
		}

		Map<String, FieldMappingValuesDisplay> fieldMappingValuesDisplayMap =
			new HashMap<>();

		for (FieldMapping fieldMapping : fieldMappingResults.getItems()) {
			fieldMappingValuesDisplayMap.put(
				fieldMapping.getFieldName(),
				new FieldMappingValuesDisplay(
					fieldMapping, fieldsMap.get(fieldMapping.getFieldName())));
		}

		Map<String, List<FieldMapping>> currentFieldMappingsMap =
			new HashMap<>();

		Results<FieldMapping> currentFieldMappingResults =
			contactsEngineClient.getFieldMappings(
				faroProject, FieldMappingConstants.CONTEXT_DEMOGRAPHICS, id,
				null);

		for (FieldMapping fieldMapping :
				currentFieldMappingResults.getItems()) {

			fieldNames.add(fieldMapping.getFieldName());

			List<FieldMapping> currentFieldMappings =
				currentFieldMappingsMap.computeIfAbsent(
					fieldMapping.getDataSourceFieldName(id),
					key -> new ArrayList<>());

			currentFieldMappings.add(fieldMapping);

			currentFieldMappingsMap.put(
				fieldMapping.getDataSourceFieldName(id), currentFieldMappings);
		}

		for (int i = 0; i < fieldValuesDisplays.size(); i++) {
			FieldValuesDisplay fieldValuesDisplay = fieldValuesDisplays.get(i);

			FieldMappingValuesDisplay currentFieldMappingValuesDisplay = null;

			List<FieldMapping> currentFieldMappings =
				currentFieldMappingsMap.get(fieldValuesDisplay.getName());

			if (ListUtil.isEmpty(currentFieldMappings)) {
				currentFieldMappings = Collections.singletonList(null);
			}

			for (FieldMapping currentFieldMapping : currentFieldMappings) {
				if (currentFieldMapping != null) {
					currentFieldMappingValuesDisplay =
						new FieldMappingValuesDisplay(
							currentFieldMapping,
							fieldsMap.get(currentFieldMapping.getFieldName()));
				}

				List<List<String>> fieldNamesList =
					contactsEngineClient.getFieldNamesList(
						faroProject, dataSourceFieldNames,
						FieldMappingConstants.OWNER_TYPE_INDIVIDUAL,
						dataSourceFieldValues);

				dataSourceMappingDisplays.add(
					new DataSourceMappingDisplay(
						fieldValuesDisplay.getName(),
						fieldValuesDisplay.getValues(),
						currentFieldMappingValuesDisplay,
						TransformUtil.transform(
							fieldNamesList.get(i),
							fieldName -> fieldMappingValuesDisplayMap.get(
								fieldName))));
			}
		}

		return dataSourceMappingDisplays;
	}

	@GET
	@Path("/{id}/mappings/lite")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public List<DataSourceMappingDisplay> getDataSourceMappingDisplaysLite(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(FieldMappingConstants.CONTEXT_DEMOGRAPHICS)
			@QueryParam("context")
			String context)
		throws Exception {

		Map<String, FieldValuesDisplay> fieldValuesDisplayMap = new HashMap<>();

		List<FieldValuesDisplay> fieldValuesDisplays = getFieldValuesDisplays(
			groupId, 1, null, 0, id);

		for (FieldValuesDisplay fieldValuesDisplay : fieldValuesDisplays) {
			fieldValuesDisplayMap.put(
				fieldValuesDisplay.getName(), fieldValuesDisplay);
		}

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		Results<FieldMapping> results = contactsEngineClient.getFieldMappings(
			faroProject, context, id, null);

		List<FieldMapping> items = results.getItems();

		List<String> itemsFieldName = TransformUtil.transform(
			items, FieldMapping::getFieldName);

		List<List<Field>> fieldsList = contactsEngineClient.getFieldsList(
			faroProject, context, itemsFieldName, 1, 1, null);

		Map<String, List<Field>> fieldsMap = new HashMap<>();

		for (List<Field> fields : fieldsList) {
			if (!ListUtil.isNotNull(fields)) {
				continue;
			}

			Field field = fields.get(0);

			fieldsMap.put(field.getName(), fields);
		}

		return TransformUtil.transform(
			items,
			item -> {
				String dataSourceFieldName = item.getDataSourceFieldName(id);

				List<String> fieldValues = new ArrayList<>();

				FieldValuesDisplay fieldValuesDisplay =
					fieldValuesDisplayMap.get(dataSourceFieldName);

				if (fieldValuesDisplay != null) {
					fieldValues = fieldValuesDisplay.getValues();
				}

				return new DataSourceMappingDisplay(
					dataSourceFieldName, fieldValues,
					new FieldMappingValuesDisplay(
						item, fieldsMap.get(item.getFieldName())),
					Collections.emptyList());
			});
	}

	@GET
	@Path("/{id}/metrics")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceMetricsDisplay getDataSourceMetricsDisplay(
			@PathParam("groupId") long groupId, @PathParam("id") String id)
		throws Exception {

		long channelsCount = 0;
		long groupsCount = 0;
		long usersCount = 0;

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		DataSource dataSource = contactsEngineClient.getDataSource(
			faroProject, id);

		Provider provider = dataSource.getProvider();

		if (StringUtil.equals(provider.getType(), LiferayProvider.TYPE)) {
			LiferayProvider liferayProvider = (LiferayProvider)provider;

			ChannelsConfiguration channelsConfiguration =
				liferayProvider.getChannelsConfiguration();

			if (channelsConfiguration != null) {
				List<ChannelsConfiguration.Channel> channels =
					channelsConfiguration.getChannels();

				if (ListUtil.isNotEmpty(channels)) {
					channelsCount = channels.size();
				}

				for (ChannelsConfiguration.Channel channel : channels) {
					Set<Long> groupIds = channel.getGroupIds();

					if (SetUtil.isEmpty(groupIds)) {
						continue;
					}

					groupsCount += groupIds.size();
				}
			}

			usersCount = contactsEngineClient.getDXPUsersCount(faroProject, id);
		}
		else if (StringUtil.equals(
					provider.getType(), SalesforceProvider.TYPE)) {

			SalesforceProvider salesforceProvider =
				(SalesforceProvider)provider;

			ChannelsConfiguration channelsConfiguration =
				salesforceProvider.getChannelsConfiguration();

			if (channelsConfiguration != null) {
				List<ChannelsConfiguration.Channel> channels =
					channelsConfiguration.getChannels();

				if (ListUtil.isNotEmpty(channels)) {
					channelsCount = channels.size();
				}

				for (ChannelsConfiguration.Channel channel : channels) {
					Set<Long> groupIds = channel.getGroupIds();

					if (SetUtil.isEmpty(groupIds)) {
						continue;
					}

					groupsCount += groupIds.size();
				}
			}

			usersCount = contactsEngineClient.getDataSourceMetricsUsersCount(
				faroProject, id);
		}

		return new DataSourceMetricsDisplay(
			channelsCount, groupsCount, usersCount);
	}

	@GET
	@Path("/{id}/progress")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public Map<String, DataSourceProgress> getDataSourceProgress(
			@PathParam("groupId") long groupId, @PathParam("id") String id)
		throws Exception {

		return contactsEngineClient.getDataSourceProgressMap(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), id);
	}

	@GET
	@Path("/{id}/delete_preview")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public Map<Integer, Integer> getDeletePreview(
			@PathParam("groupId") long groupId, @PathParam("id") String id)
		throws Exception {

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		return HashMapBuilder.put(
			FaroConstants.TYPE_INDIVIDUAL,
			() -> {
				Results<Individual> individualResults =
					contactsEngineClient.getIndividuals(
						faroProject, null, null, null, null, null, null, id,
						null, null, false, null,
						Collections.singletonList("KNOWN"), null, null, null,
						null, null, null, 1, 0, null);

				return individualResults.getTotal();
			}
		).put(
			FaroConstants.TYPE_SEGMENT_INDIVIDUALS,
			() -> {
				Results<IndividualSegment> individualSegmentResults =
					contactsEngineClient.getIndividualSegments(
						faroProject, null, id, null, null, null, null, null,
						null, IndividualSegment.Status.ACTIVE.name(), 1, 0,
						null);

				return individualSegmentResults.getTotal();
			}
		).build();
	}

	@Override
	public int[] getEntityTypes() {
		return _ENTITY_TYPES.clone();
	}

	@GET
	@Path("/field_values")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public List<FieldValuesDisplay> getFieldValuesDisplays(
			@PathParam("groupId") long groupId, @QueryParam("count") int count,
			@QueryParam("fieldName") String fieldName,
			@QueryParam("fileVersionId") long fileVersionId,
			@QueryParam("id") String id)
		throws Exception {

		if (Validator.isNotNull(id)) {
			DataSource dataSource = contactsEngineClient.getDataSource(
				faroProjectLocalService.getFaroProjectByGroupId(groupId), id);

			Provider provider = dataSource.getProvider();

			String providerType = provider.getType();

			if (providerType.equals(CSVProvider.TYPE)) {
				Repository repository =
					_portletFileRepository.getPortletRepository(
						groupId, ContactsConstants.SERVICE_NAME);

				DLFileEntry dlFileEntry =
					_dlFileEntryLocalService.fetchFileEntry(
						groupId, repository.getDlFolderId(), id);

				if (dlFileEntry != null) {
					DLFileVersion dlFileVersion = dlFileEntry.getFileVersion();

					fileVersionId = dlFileVersion.getFileVersionId();
				}
			}
		}
		else if (!FaroPermissionChecker.isGroupAdmin(groupId)) {
			throw new FaroException(
				"You do not have the required permissions",
				Response.Status.FORBIDDEN);
		}

		if (fileVersionId <= 0) {
			return Collections.emptyList();
		}

		return TransformUtil.transform(
			_contactsCSVHelper.getDataSourceFields(
				groupId, fileVersionId, fieldName, count, true),
			dataSourceField -> {
				if (Validator.isNotNull(fieldName) &&
					!StringUtil.equals(dataSourceField.getName(), fieldName)) {

					return null;
				}

				return new FieldValuesDisplay(
					dataSourceField.getName(), dataSourceField.getValues());
			});
	}

	@GET
	@Path("/{type}/oauth_request_token_credentials")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public Credentials getOAuthRequestTokenCredentials(
		@PathParam("groupId") long groupId, @PathParam("type") String type,
		@QueryParam("baseURL") String baseURL,
		@DefaultValue(StringPool.BLANK) @QueryParam("oAuthCallbackURL") String
			oAuthCallbackURL,
		@QueryParam("oAuthConsumerKey") String oAuthConsumerKey,
		@QueryParam("oAuthConsumerSecret") String oAuthConsumerSecret) {

		baseURL = getURL(baseURL);

		oAuthConsumerKey = oAuthConsumerKey.trim();
		oAuthConsumerSecret = oAuthConsumerSecret.trim();

		if (type.equals("liferay")) {
			return OAuthUtil.getLiferayOAuthCredentials(
				baseURL, oAuthConsumerKey, oAuthConsumerSecret,
				oAuthCallbackURL);
		}
		else if (type.equals("salesforce")) {
			return OAuthUtil.getSalesforceOAuthCredentials(
				baseURL, oAuthConsumerKey, oAuthConsumerSecret,
				oAuthCallbackURL);
		}

		return null;
	}

	@GET
	@Path("/provider_types")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public List<String> getProviderTypes(@PathParam("groupId") long groupId)
		throws Exception {

		return contactsEngineClient.getProviderTypes(
			faroProjectLocalService.getFaroProjectByGroupId(groupId));
	}

	@GET
	@Path("/token")
	@Produces(MediaType.TEXT_PLAIN)
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public String getToken(
			@Context UriInfo uriInfo, @PathParam("groupId") long groupId)
		throws Exception {

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		return getToken(uriInfo, null, faroProject.getFaroProjectId());
	}

	@GET
	@Path("/{id}/token")
	@Produces(MediaType.TEXT_PLAIN)
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public String getToken(
			@Context UriInfo uriInfo, @PathParam("groupId") long groupId,
			@PathParam("id") String id)
		throws Exception {

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		return getToken(uriInfo, id, faroProject.getFaroProjectId());
	}

	@PATCH
	@Path("/{id}")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay patchDataSourceDisplay(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@FormParam("authScheme") String authScheme,
			@DefaultValue(StringPool.BLANK) @FormParam("entities") FaroParam
				<List<DataSourceEntity>> entitiesFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("inputs") FaroParam
				<Map<String, String>> inputsFaroParam,
			@FormParam("name") String name, @FormParam("status") String status)
		throws Exception {

		return update(
			groupId, id, authScheme, null, entitiesFaroParam.getValue(), null,
			null, 0, inputsFaroParam.getValue(), name, true, null, null, status,
			null);
	}

	@PATCH
	@Path("/{id}/entities")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public void patchEntities(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("entities") FaroParam
				<List<DataSourceEntity>> entitiesFaroParam)
		throws Exception {

		contactsEngineClient.updateDataSourceEntities(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), id,
			entitiesFaroParam.getValue());
	}

	@PATCH
	@Path("/{id}/field-selection")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public void patchFieldSelection(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("fieldSelection")
				FaroParam<Map<String, Set<String>>> fieldSelectionFaroParam)
		throws Exception {

		contactsEngineClient.updateDataSourceFieldSelection(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), id,
			fieldSelectionFaroParam.getValue());
	}

	@PATCH
	@Path("/{id}/csv")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay patchTypeCSV(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@FormParam("event") Event event,
			@DefaultValue(StringPool.BLANK) @FormParam("fieldMappingMaps")
				FaroParam<List<FieldMappingMap>> fieldMappingMapsFaroParam,
			@FormParam("fileVersionId") long fileVersionId,
			@FormParam("name") String name, @FormParam("status") String status)
		throws Exception {

		return update(
			groupId, id, null, null, null, event,
			fieldMappingMapsFaroParam.getValue(), fileVersionId, null, name,
			true, new CSVProvider(), CSVProvider.TYPE, status, null);
	}

	@PATCH
	@Path("/{id}/demandbase")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay patchTypeDemandbase(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@FormParam("name") String name, @FormParam("status") String status)
		throws Exception {

		DemandbaseProvider demandbaseProvider = new DemandbaseProvider();

		ChannelsConfiguration channelsConfiguration =
			channelsConfigurationFaroParam.getValue();

		if (channelsConfiguration != null) {
			demandbaseProvider.setChannelsConfiguration(channelsConfiguration);
		}

		return update(
			groupId, id, null, credentials, null, null, null, 0, null, name,
			true, demandbaseProvider, DemandbaseProvider.TYPE, status, null);
	}

	@PATCH
	@Path("/{id}/hubspot")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay patchTypeHubSpot(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@FormParam("name") String name, @FormParam("status") String status)
		throws Exception {

		HubSpotProvider hubSpotProvider = new HubSpotProvider();

		ChannelsConfiguration channelsConfiguration =
			channelsConfigurationFaroParam.getValue();

		if (channelsConfiguration != null) {
			hubSpotProvider.setChannelsConfiguration(channelsConfiguration);
		}

		return update(
			groupId, id, null, credentials, null, null, null, 0, null, name,
			true, hubSpotProvider, HubSpotProvider.TYPE, status, null);
	}

	@PATCH
	@Path("/{id}/imported_accounts")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay patchTypeImportedAccounts(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@FormParam("name") String name, @FormParam("status") String status)
		throws Exception {

		ImportedAccountsProvider importedAccountsProvider =
			new ImportedAccountsProvider();

		ChannelsConfiguration channelsConfiguration =
			channelsConfigurationFaroParam.getValue();

		if (channelsConfiguration != null) {
			importedAccountsProvider.setChannelsConfiguration(
				channelsConfiguration);
		}

		return update(
			groupId, id, null, new TokenCredentials(), null, null, null, 0,
			null, name, true, importedAccountsProvider,
			ImportedAccountsProvider.TYPE, status, null);
	}

	@PATCH
	@Path("/{id}/liferay")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay patchTypeLiferay(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("analyticsConfiguration")
				FaroParam<LiferayProvider.AnalyticsConfiguration>
					analyticsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("contactsConfiguration")
				FaroParam<LiferayProvider.ContactsConfiguration>
					contactsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@DefaultValue(StringPool.BLANK) @FormParam("fieldMappingMaps")
				FaroParam<List<FieldMappingMap>> fieldMappingMapsFaroParam,
			@FormParam("name") String name, @FormParam("status") String status,
			@FormParam("url") String url)
		throws Exception {

		LiferayProvider liferayProvider = null;

		LiferayProvider.AnalyticsConfiguration analyticsConfiguration =
			analyticsConfigurationFaroParam.getValue();
		ChannelsConfiguration channelsConfiguration =
			channelsConfigurationFaroParam.getValue();
		LiferayProvider.ContactsConfiguration contactsConfiguration =
			contactsConfigurationFaroParam.getValue();

		if ((analyticsConfiguration != null) &&
			(channelsConfiguration != null) &&
			(contactsConfiguration != null)) {

			liferayProvider = new LiferayProvider();

			liferayProvider.setAnalyticsConfiguration(analyticsConfiguration);
			liferayProvider.setChannelsConfiguration(channelsConfiguration);
			liferayProvider.setContactsConfiguration(contactsConfiguration);
		}
		else if ((analyticsConfiguration != null) ||
				 (channelsConfiguration != null) ||
				 (contactsConfiguration != null)) {

			DataSource dataSource = contactsEngineClient.getDataSource(
				faroProjectLocalService.getFaroProjectByGroupId(groupId), id);

			liferayProvider = (LiferayProvider)dataSource.getProvider();

			if (analyticsConfiguration != null) {
				liferayProvider.setAnalyticsConfiguration(
					analyticsConfiguration);
			}

			if (channelsConfiguration != null) {
				liferayProvider.setChannelsConfiguration(channelsConfiguration);
			}

			if (contactsConfiguration != null) {
				liferayProvider.setContactsConfiguration(contactsConfiguration);
			}
		}

		return update(
			groupId, id, null, credentials, null, null,
			fieldMappingMapsFaroParam.getValue(), 0, null, name, true,
			liferayProvider, LiferayProvider.TYPE, status, url);
	}

	@PATCH
	@Path("/{id}/marketo")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay patchTypeMarketo(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@FormParam("name") String name, @FormParam("status") String status)
		throws Exception {

		MarketoProvider marketoProvider = new MarketoProvider();

		ChannelsConfiguration channelsConfiguration =
			channelsConfigurationFaroParam.getValue();

		if (channelsConfiguration != null) {
			marketoProvider.setChannelsConfiguration(channelsConfiguration);
		}

		return update(
			groupId, id, null, credentials, null, null, null, 0, null, name,
			true, marketoProvider, MarketoProvider.TYPE, status, null);
	}

	@PATCH
	@Path("/{id}/marketo-campaign")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay patchTypeMarketoCampaign(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@FormParam("authScheme") String authScheme,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("contactsConfiguration")
				FaroParam<MarketoCampaignProvider.ContactsConfiguration>
					contactsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@DefaultValue(StringPool.BLANK) @FormParam("entities") FaroParam
				<List<DataSourceEntity>> entitiesFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("inputs") FaroParam
				<Map<String, String>> inputsFaroParam,
			@FormParam("name") String name, @FormParam("status") String status,
			@FormParam("url") String url)
		throws Exception {

		MarketoCampaignProvider marketoCampaignProvider = null;

		ChannelsConfiguration channelsConfiguration =
			channelsConfigurationFaroParam.getValue();
		MarketoCampaignProvider.ContactsConfiguration contactsConfiguration =
			contactsConfigurationFaroParam.getValue();

		if ((channelsConfiguration != null) ||
			(contactsConfiguration != null)) {

			DataSource dataSource = contactsEngineClient.getDataSource(
				faroProjectLocalService.getFaroProjectByGroupId(groupId), id);

			marketoCampaignProvider =
				(MarketoCampaignProvider)dataSource.getProvider();

			if (channelsConfiguration != null) {
				marketoCampaignProvider.setChannelsConfiguration(
					channelsConfiguration);
			}

			if (contactsConfiguration != null) {
				marketoCampaignProvider.setContactsConfiguration(
					contactsConfiguration);
			}
		}

		return update(
			groupId, id, authScheme, credentials, entitiesFaroParam.getValue(),
			null, null, 0, inputsFaroParam.getValue(), name, true,
			marketoCampaignProvider, MarketoCampaignProvider.TYPE, status, url);
	}

	@PATCH
	@Path("/{id}/salesforce")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay patchTypeSalesforce(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("accountsConfiguration")
				FaroParam<SalesforceProvider.AccountsConfiguration>
					accountsConfigurationFaroParam,
			@FormParam("authScheme") String authScheme,
			@DefaultValue(StringPool.BLANK) @FormParam("campaignsConfiguration")
				FaroParam<SalesforceProvider.CampaignsConfiguration>
					campaignsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("contactsConfiguration")
				FaroParam<SalesforceProvider.ContactsConfiguration>
					contactsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@DefaultValue(StringPool.BLANK) @FormParam("entities") FaroParam
				<List<DataSourceEntity>> entitiesFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("inputs") FaroParam
				<Map<String, String>> inputsFaroParam,
			@FormParam("name") String name,
			@DefaultValue(StringPool.BLANK)
			@FormParam("opportunitiesConfiguration")
			FaroParam
				<SalesforceProvider.OpportunitiesConfiguration>
					opportunitiesConfigurationFaroParam,
			@FormParam("status") String status, @FormParam("url") String url)
		throws Exception {

		SalesforceProvider salesforceProvider = null;

		SalesforceProvider.AccountsConfiguration accountsConfiguration =
			accountsConfigurationFaroParam.getValue();
		SalesforceProvider.CampaignsConfiguration campaignsConfiguration =
			campaignsConfigurationFaroParam.getValue();
		ChannelsConfiguration channelsConfiguration =
			channelsConfigurationFaroParam.getValue();
		SalesforceProvider.ContactsConfiguration contactsConfiguration =
			contactsConfigurationFaroParam.getValue();
		SalesforceProvider.OpportunitiesConfiguration
			opportunitiesConfiguration =
				opportunitiesConfigurationFaroParam.getValue();

		if ((accountsConfiguration != null) &&
			(campaignsConfiguration != null) &&
			(channelsConfiguration != null) &&
			(contactsConfiguration != null) &&
			(opportunitiesConfiguration != null)) {

			salesforceProvider = new SalesforceProvider();

			salesforceProvider.setAccountsConfiguration(accountsConfiguration);
			salesforceProvider.setCampaignsConfiguration(
				campaignsConfiguration);
			salesforceProvider.setChannelsConfiguration(channelsConfiguration);
			salesforceProvider.setContactsConfiguration(contactsConfiguration);
			salesforceProvider.setOpportunitiesConfiguration(
				opportunitiesConfiguration);
		}
		else if ((accountsConfiguration != null) ||
				 (campaignsConfiguration != null) ||
				 (channelsConfiguration != null) ||
				 (contactsConfiguration != null) ||
				 (opportunitiesConfiguration != null)) {

			DataSource dataSource = contactsEngineClient.getDataSource(
				faroProjectLocalService.getFaroProjectByGroupId(groupId), id);

			salesforceProvider = (SalesforceProvider)dataSource.getProvider();

			if (accountsConfiguration != null) {
				salesforceProvider.setAccountsConfiguration(
					accountsConfiguration);
			}

			if (campaignsConfiguration != null) {
				salesforceProvider.setCampaignsConfiguration(
					campaignsConfiguration);
			}

			if (channelsConfiguration != null) {
				salesforceProvider.setChannelsConfiguration(
					channelsConfiguration);
			}

			if (contactsConfiguration != null) {
				salesforceProvider.setContactsConfiguration(
					contactsConfiguration);
			}

			if (opportunitiesConfiguration != null) {
				salesforceProvider.setOpportunitiesConfiguration(
					opportunitiesConfiguration);
			}
		}

		return update(
			groupId, id, authScheme, credentials, entitiesFaroParam.getValue(),
			null, null, 0, inputsFaroParam.getValue(), name, true,
			salesforceProvider, SalesforceProvider.TYPE, status, url);
	}

	@Path("/{id}/authorization-code")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public Map<String, Object> postDataSourceAuthorizationCode(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@FormParam("code") String code,
			@FormParam("redirectURI") String redirectURI)
		throws Exception {

		return contactsEngineClient.updateDataSourceAuthorizationCode(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), id, code,
			redirectURI);
	}

	@Path("/{id}/connection-test")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public Map<String, Object> postDataSourceConnectionTest(
			@PathParam("groupId") long groupId, @PathParam("id") String id)
		throws Exception {

		return contactsEngineClient.testDataSourceConnection(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), id);
	}

	@Path("/{id}")
	@POST
	@Unauthenticated
	public DataSource postDataSourceCredentials(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@FormParam("oAuthClientId") String oAuthClientId,
			@FormParam("oAuthClientSecret") String oAuthClientSecret)
		throws Exception {

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		DataSource dataSource = contactsEngineClient.getDataSource(
			faroProject, id);

		if (Objects.equals(
				dataSource.getState(), DataSource.State.DISCONNECTED.name()) &&
			Objects.equals(
				dataSource.getStatus(), DataSource.Status.INACTIVE.name())) {

			return dataSource;
		}

		return contactsEngineClient.patchDataSource(
			faroProject, id, null,
			OAuthUtil.getOAuth20Credentials(
				"CLIENT_CREDENTIALS", "", "", "", oAuthClientId,
				oAuthClientSecret, "LIFERAY"),
			null, null, null, null, null, DataSource.Status.ACTIVE.toString(),
			null, 0);
	}

	@PATCH
	@Path("/{id}/reconnect")
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay reconnect(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@FormParam("authScheme") String authScheme,
			@DefaultValue(StringPool.BLANK) @FormParam("inputs") FaroParam
				<Map<String, String>> inputsFaroParam)
		throws Exception {

		return new DataSourceDisplay(
			groupId,
			contactsEngineClient.reconnectDataSource(
				faroProjectLocalService.getFaroProjectByGroupId(groupId), id,
				authScheme, null, null, inputsFaroParam.getValue(), null, null,
				DataSource.Status.ACTIVE.toString(), null, getUserId()));
	}

	@Path("/{id}/marketo-activities-import/retry")
	@POST
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public void retryDataSourceMarketoActivitiesImport(
			@PathParam("groupId") long groupId, @PathParam("id") String id)
		throws Exception {

		contactsEngineClient.retryDataSourceMarketoActivitiesImport(
			faroProjectLocalService.getFaroProjectByGroupId(groupId), id);
	}

	@Override
	public FaroResultsDisplay search(
			long groupId, FaroSearchContext faroSearchContext)
		throws Exception {

		return search(
			groupId, StringPool.BLANK, faroSearchContext.getQuery(), null, null,
			faroSearchContext.getCur(), faroSearchContext.getDelta(),
			faroSearchContext.getOrderByFields());
	}

	@GET
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public FaroResultsDisplay search(
			@PathParam("groupId") long groupId,
			@QueryParam("faroEntityId") String faroEntityId,
			@QueryParam("name") String name, @QueryParam("query") String query,
			@DefaultValue(StringPool.BLANK) @QueryParam("states") FaroParam
				<List<String>> statesFaroParam,
			@QueryParam("cur") int cur, @QueryParam("delta") int delta,
			@DefaultValue(StringPool.BLANK) @QueryParam("orderByFields")
				FaroParam<List<OrderByField>> orderByFieldsFaroParam)
		throws Exception {

		return search(
			groupId, faroEntityId, query, name, statesFaroParam.getValue(), cur,
			delta, orderByFieldsFaroParam.getValue());
	}

	@GET
	@Path("/channels")
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public FaroResultsDisplay searchByChannels(
			@PathParam("groupId") long groupId,
			@DefaultValue(StringPool.BLANK) @QueryParam("channelIds") FaroParam
				<List<String>> channelIdsFaroParam)
		throws PortalException {

		List<String> channelIds = channelIdsFaroParam.getValue();

		if (ListUtil.isNull(channelIds)) {
			return new FaroResultsDisplay();
		}

		Results<DataSource> dataSourceResults =
			contactsEngineClient.getDataSources(
				faroProjectLocalService.getFaroProjectByGroupId(groupId),
				channelIds);

		Function<DataSource, DataSourceDisplay> function =
			dataSource -> new DataSourceDisplay(groupId, dataSource);

		return new FaroResultsDisplay(dataSourceResults, function);
	}

	@Path("/search")
	@POST
	@RolesAllowed(RoleConstants.SITE_MEMBER)
	public FaroResultsDisplay searchByForm(
			@PathParam("groupId") long groupId,
			@FormParam("faroEntityId") String faroEntityId,
			@FormParam("name") String name, @FormParam("query") String query,
			@DefaultValue(StringPool.BLANK) @FormParam("states") FaroParam
				<List<String>> statesFaroParam,
			@FormParam("cur") int cur, @FormParam("delta") int delta,
			@DefaultValue(StringPool.BLANK) @FormParam("orderByFields")
				FaroParam<List<OrderByField>> orderByFieldsFaroParam)
		throws Exception {

		return search(
			groupId, faroEntityId, query, name, statesFaroParam.getValue(), cur,
			delta, orderByFieldsFaroParam.getValue());
	}

	@Path("/{id}/csv")
	@PUT
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay updateTypeCSV(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@FormParam("event") Event event,
			@DefaultValue(StringPool.BLANK) @FormParam("fieldMappingMaps")
				FaroParam<List<FieldMappingMap>> fieldMappingMapsFaroParam,
			@FormParam("fileVersionId") long fileVersionId,
			@FormParam("name") String name, @FormParam("status") String status)
		throws Exception {

		return update(
			groupId, id, null, null, null, event,
			fieldMappingMapsFaroParam.getValue(), fileVersionId, null, name,
			false, new CSVProvider(), CSVProvider.TYPE, status, null);
	}

	@Path("/{id}/demandbase")
	@PUT
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay updateTypeDemandbase(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@FormParam("name") String name, @FormParam("status") String status)
		throws Exception {

		DemandbaseProvider demandbaseProvider = new DemandbaseProvider();

		demandbaseProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());

		return update(
			groupId, id, null, credentials, null, null, null, 0, null, name,
			false, demandbaseProvider, DemandbaseProvider.TYPE, status, null);
	}

	@Path("/{id}/hubspot")
	@PUT
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay updateTypeHubSpot(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@FormParam("name") String name, @FormParam("status") String status)
		throws Exception {

		HubSpotProvider hubSpotProvider = new HubSpotProvider();

		hubSpotProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());

		return update(
			groupId, id, null, credentials, null, null, null, 0, null, name,
			false, hubSpotProvider, HubSpotProvider.TYPE, status, null);
	}

	@Path("/{id}/imported_accounts")
	@PUT
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay updateTypeImportedAccounts(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@FormParam("name") String name, @FormParam("status") String status)
		throws Exception {

		ImportedAccountsProvider importedAccountsProvider =
			new ImportedAccountsProvider();

		importedAccountsProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());

		return update(
			groupId, id, null, new TokenCredentials(), null, null, null, 0,
			null, name, false, importedAccountsProvider,
			ImportedAccountsProvider.TYPE, status, null);
	}

	@Path("/{id}/liferay")
	@PUT
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay updateTypeLiferay(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("analyticsConfiguration")
				FaroParam<LiferayProvider.AnalyticsConfiguration>
					analyticsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("contactsConfiguration")
				FaroParam<LiferayProvider.ContactsConfiguration>
					contactsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@DefaultValue(StringPool.BLANK) @FormParam("fieldMappingMaps")
				FaroParam<List<FieldMappingMap>> fieldMappingMapsFaroParam,
			@FormParam("name") String name, @FormParam("status") String status,
			@FormParam("url") String url)
		throws Exception {

		LiferayProvider liferayProvider = new LiferayProvider();

		liferayProvider.setAnalyticsConfiguration(
			analyticsConfigurationFaroParam.getValue());
		liferayProvider.setContactsConfiguration(
			contactsConfigurationFaroParam.getValue());

		return update(
			groupId, id, null, credentials, null, null,
			fieldMappingMapsFaroParam.getValue(), 0, null, name, false,
			liferayProvider, LiferayProvider.TYPE, status, url);
	}

	@Path("/{id}/marketo")
	@PUT
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay updateTypeMarketo(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@FormParam("name") String name, @FormParam("status") String status)
		throws Exception {

		MarketoProvider marketoProvider = new MarketoProvider();

		marketoProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());

		return update(
			groupId, id, null, credentials, null, null, null, 0, null, name,
			false, marketoProvider, MarketoProvider.TYPE, status, null);
	}

	@Path("/{id}/marketo-campaign")
	@PUT
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay updateTypeMarketoCampaign(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@FormParam("authScheme") String authScheme,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("contactsConfiguration")
				FaroParam<MarketoCampaignProvider.ContactsConfiguration>
					contactsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@DefaultValue(StringPool.BLANK) @FormParam("entities") FaroParam
				<List<DataSourceEntity>> entitiesFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("inputs") FaroParam
				<Map<String, String>> inputsFaroParam,
			@FormParam("name") String name, @FormParam("status") String status,
			@FormParam("url") String url)
		throws Exception {

		MarketoCampaignProvider marketoCampaignProvider =
			new MarketoCampaignProvider();

		marketoCampaignProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());
		marketoCampaignProvider.setContactsConfiguration(
			contactsConfigurationFaroParam.getValue());

		return update(
			groupId, id, authScheme, credentials, entitiesFaroParam.getValue(),
			null, null, 0, inputsFaroParam.getValue(), name, false,
			marketoCampaignProvider, MarketoCampaignProvider.TYPE, status, url);
	}

	@Path("/{id}/salesforce")
	@PUT
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public DataSourceDisplay updateTypeSalesforce(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@DefaultValue(StringPool.BLANK) @FormParam("accountsConfiguration")
				FaroParam<SalesforceProvider.AccountsConfiguration>
					accountsConfigurationFaroParam,
			@FormParam("authScheme") String authScheme,
			@DefaultValue(StringPool.BLANK) @FormParam("campaignsConfiguration")
				FaroParam<SalesforceProvider.CampaignsConfiguration>
					campaignsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("channelsConfiguration")
				FaroParam<ChannelsConfiguration> channelsConfigurationFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("contactsConfiguration")
				FaroParam<SalesforceProvider.ContactsConfiguration>
					contactsConfigurationFaroParam,
			@FormParam("credentials") Credentials credentials,
			@DefaultValue(StringPool.BLANK) @FormParam("entities") FaroParam
				<List<DataSourceEntity>> entitiesFaroParam,
			@DefaultValue(StringPool.BLANK) @FormParam("inputs") FaroParam
				<Map<String, String>> inputsFaroParam,
			@FormParam("name") String name,
			@DefaultValue(StringPool.BLANK)
			@FormParam("opportunitiesConfiguration")
			FaroParam
				<SalesforceProvider.OpportunitiesConfiguration>
					opportunitiesConfigurationFaroParam,
			@FormParam("status") String status, @FormParam("url") String url)
		throws Exception {

		SalesforceProvider salesforceProvider = new SalesforceProvider();

		salesforceProvider.setAccountsConfiguration(
			accountsConfigurationFaroParam.getValue());
		salesforceProvider.setCampaignsConfiguration(
			campaignsConfigurationFaroParam.getValue());
		salesforceProvider.setChannelsConfiguration(
			channelsConfigurationFaroParam.getValue());
		salesforceProvider.setContactsConfiguration(
			contactsConfigurationFaroParam.getValue());
		salesforceProvider.setOpportunitiesConfiguration(
			opportunitiesConfigurationFaroParam.getValue());

		return update(
			groupId, id, authScheme, credentials, entitiesFaroParam.getValue(),
			null, null, 0, inputsFaroParam.getValue(), name, false,
			salesforceProvider, SalesforceProvider.TYPE, status, url);
	}

	@Consumes(MediaType.MULTIPART_FORM_DATA)
	@Path("/upload/{fileName}")
	@PUT
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public long uploadCSV(
			@PathParam("groupId") long groupId,
			@PathParam("fileName") String fileName, File file)
		throws Exception {

		return uploadCSV(groupId, null, fileName, file);
	}

	@Consumes(MediaType.MULTIPART_FORM_DATA)
	@Path("/{id}/upload/{fileName}")
	@PUT
	@RolesAllowed(RoleConstants.SITE_ADMINISTRATOR)
	public long uploadCSV(
			@PathParam("groupId") long groupId, @PathParam("id") String id,
			@PathParam("fileName") String fileName, File file)
		throws Exception {

		try (FileInputStream fileInputStream = new FileInputStream(file)) {
			_clamAVScanner.scan(fileInputStream);
		}

		_contactsCSVHelper.validateCSV(file);

		return _contactsCSVHelper.addContactsCSV(
			id, groupId, getUserId(), fileName, file);
	}

	protected DataSourceDisplay create(
			long groupId, String authScheme, Credentials credentials,
			Provider provider, String name, String url,
			List<DataSourceEntity> entities, Event event,
			Map<String, String> inputs, String status)
		throws Exception {

		validateName(name);
		validateProvider(provider);

		url = getURL(url);

		credentials = processCredentials(provider.getType(), credentials, url);

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		_checkSubscription(faroProject, provider);

		DataSource dataSource = contactsEngineClient.addDataSource(
			faroProject, authScheme, credentials, getUserId(), name, url,
			provider, entities, event, inputs, status);

		return new DataSourceDisplay(groupId, dataSource);
	}

	protected void createFieldMappings(
		FaroProject faroProject, String dataSourceId, String context,
		String ownerType, List<FieldMappingMap> fieldMappingMaps) {

		if (ListUtil.isEmpty(fieldMappingMaps)) {
			return;
		}

		validateFieldMappingMaps(fieldMappingMaps);

		List<FieldMappingMap> newFieldMappingMaps =
			FieldMappingUtil.getNewFieldMappingMaps(
				contactsEngineClient, faroProject, context, fieldMappingMaps);

		contactsEngineClient.addFieldMappings(
			faroProject, dataSourceId, context, ownerType, newFieldMappingMaps);

		List<FieldMappingMap> existingFieldMappingMaps = new ArrayList<>(
			fieldMappingMaps);

		existingFieldMappingMaps.removeAll(newFieldMappingMaps);

		contactsEngineClient.patchFieldMappings(
			faroProject, dataSourceId, context, ownerType,
			existingFieldMappingMaps);
	}

	protected String getToken(
			UriInfo uriInfo, String dataSourceId, long faroProjectId)
		throws Exception {

		String url = StringUtil.replaceFirst(
			String.valueOf(uriInfo.getRequestUri()), "/token", "/connect");

		if (dataSourceId != null) {
			url = StringUtil.replaceLast(
				url, StringPool.SLASH + dataSourceId, StringPool.BLANK);
		}

		String json = JSONUtil.put(
			"token", _tokenManager.getToken(dataSourceId, faroProjectId)
		).put(
			"url", url
		).toString();

		return Base64.encode(json.getBytes(StandardCharsets.UTF_8));
	}

	protected String getURL(String url) {
		if (url == null) {
			return null;
		}

		if (url.endsWith("/")) {
			url = url.substring(0, url.length() - 1);
		}

		return url.trim();
	}

	protected Credentials processCredentials(
			String providerType, Credentials credentials, String url)
		throws Exception {

		if (credentials == null) {
			return null;
		}

		String type = credentials.getType();

		if (type.equals(OAuth1Credentials.TYPE)) {
			OAuth1Credentials oAuth1Credentials =
				(OAuth1Credentials)credentials;

			return OAuthUtil.getOAuth10aCredentials(
				url, oAuth1Credentials.getOAuthConsumerKey(),
				oAuth1Credentials.getOAuthConsumerSecret(),
				oAuth1Credentials.getOAuthToken(),
				oAuth1Credentials.getOAuthTokenSecret(),
				oAuth1Credentials.getOAuthVerifier());
		}
		else if (type.equals(OAuth2Credentials.TYPE)) {
			OAuth2Credentials oAuth2Credentials =
				(OAuth2Credentials)credentials;

			if (providerType.equals(MarketoCampaignProvider.TYPE)) {
				return OAuthUtil.getOAuth20Credentials(
					"CLIENT_CREDENTIALS", StringPool.BLANK, StringPool.BLANK,
					StringPool.BLANK, oAuth2Credentials.getOAuthClientId(),
					oAuth2Credentials.getOAuthClientSecret(), providerType);
			}

			return OAuthUtil.getOAuth20Credentials(
				"REFRESH_TOKEN", url, oAuth2Credentials.getOAuthCode(),
				oAuth2Credentials.getOAuthCallbackURL(),
				oAuth2Credentials.getOAuthClientId(),
				oAuth2Credentials.getOAuthClientSecret(), providerType);
		}

		return credentials;
	}

	@SuppressWarnings("unchecked")
	protected FaroResultsDisplay search(
			long groupId, String faroEntityId, String query, String name,
			List<String> states, int cur, int delta,
			List<OrderByField> orderByFields)
		throws Exception {

		Results<DataSource> results = contactsEngineClient.getDataSources(
			faroProjectLocalService.getFaroProjectByGroupId(groupId),
			faroEntityId, query, name, null, states, cur, delta, orderByFields);

		Function<DataSource, DataSourceDisplay> function =
			dataSource -> new DataSourceDisplay(groupId, dataSource);

		return new FaroResultsDisplay(results, function);
	}

	protected DataSourceDisplay update(
			long groupId, String id, String authScheme, Credentials credentials,
			List<DataSourceEntity> entities, Event event,
			List<FieldMappingMap> fieldMappingMaps, long fileVersionId,
			Map<String, String> inputs, String name, boolean patch,
			Provider provider, String providerType, String status, String url)
		throws Exception {

		validateFieldMappingMaps(fieldMappingMaps);
		validateProvider(provider);

		FaroProject faroProject =
			faroProjectLocalService.getFaroProjectByGroupId(groupId);

		credentials = processCredentials(providerType, credentials, url);

		url = getURL(url);

		updateFieldMappings(faroProject, id, fieldMappingMaps);

		DataSource dataSource = null;

		if (patch) {
			dataSource = contactsEngineClient.patchDataSource(
				faroProject, id, authScheme, credentials, entities, event,
				inputs, name, provider, status, url, getUserId());
		}
		else {
			dataSource = contactsEngineClient.updateDataSource(
				faroProject, id, authScheme, credentials, entities, event,
				inputs, name, provider, status, url, getUserId());
		}

		return new DataSourceDisplay(groupId, dataSource);
	}

	protected void updateFieldMappings(
		FaroProject faroProject, String dataSourceId,
		List<FieldMappingMap> fieldMappingMaps) {

		if (ListUtil.isEmpty(fieldMappingMaps)) {
			return;
		}

		List<FieldMappingMap> deletedFieldMappingMaps = new ArrayList<>();

		try {
			Results<FieldMapping> results =
				contactsEngineClient.getFieldMappings(
					faroProject, FieldMappingConstants.CONTEXT_DEMOGRAPHICS,
					dataSourceId, null);

			fieldMappingLoop:
			for (FieldMapping fieldMapping : results.getItems()) {
				Iterator<FieldMappingMap> iterator =
					fieldMappingMaps.iterator();

				while (iterator.hasNext()) {
					FieldMappingMap fieldMappingMap = iterator.next();

					String dataSourceFieldName =
						fieldMappingMap.getDataSourceFieldName();
					String name = fieldMappingMap.getName();

					if (dataSourceFieldName.equals(
							fieldMapping.getDataSourceFieldName(
								dataSourceId)) &&
						name.equals(fieldMapping.getFieldName())) {

						iterator.remove();

						continue fieldMappingLoop;
					}
				}

				deletedFieldMappingMaps.add(
					new FieldMappingMap(
						StringPool.BLANK, fieldMapping.getFieldName()));
			}
		}
		catch (InvalidFilterException invalidFilterException) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Could not load any field mappings",
					invalidFilterException);
			}
		}

		fieldMappingMaps.addAll(deletedFieldMappingMaps);

		contactsEngineClient.patchFieldMappings(
			faroProject, dataSourceId,
			FieldMappingConstants.CONTEXT_DEMOGRAPHICS,
			FieldMappingConstants.OWNER_TYPE_INDIVIDUAL, fieldMappingMaps);
	}

	protected void validateFieldMappingMaps(
		List<FieldMappingMap> fieldMappingMaps) {

		if (fieldMappingMaps == null) {
			return;
		}

		for (FieldMappingMap fieldMappingMap : fieldMappingMaps) {
			_fieldMappingFaroController.validateCreate(
				fieldMappingMap.getName());
		}
	}

	protected void validateName(String name) {
		if (Validator.isNull(name)) {
			throw new FaroException("Name cannot be blank");
		}
	}

	protected void validateProvider(Provider provider) {
		if (provider == null) {
			return;
		}

		String type = provider.getType();

		if (!type.equals(LiferayProvider.TYPE)) {
			return;
		}

		List<LiferayProvider.Container> containers = new ArrayList<>();
		List<String> ids = new ArrayList<>();

		LiferayProvider liferayProvider = (LiferayProvider)provider;

		LiferayProvider.AnalyticsConfiguration analyticsConfiguration =
			liferayProvider.getAnalyticsConfiguration();

		if (analyticsConfiguration != null) {
			containers.addAll(analyticsConfiguration.getSites());
		}

		LiferayProvider.ContactsConfiguration contactsConfiguration =
			liferayProvider.getContactsConfiguration();

		if (contactsConfiguration != null) {
			containers.addAll(contactsConfiguration.getOrganizations());
			containers.addAll(contactsConfiguration.getUserGroups());
		}

		for (LiferayProvider.Container container : containers) {
			if (!Validator.isNumber(container.getId())) {
				throw new FaroException(
					"Id must be a number: " + container.getId());
			}

			if (ids.contains(container.getId())) {
				throw new FaroException(
					"Id must be unique: " + container.getId());
			}

			ids.add(container.getId());
		}
	}

	private void _checkSubscription(FaroProject faroProject, Provider provider)
		throws Exception {

		if ((provider == null) ||
			(!(provider instanceof ConnectorProvider) &&
			 !_ldpRequiredProviderTypes.contains(provider.getType()))) {

			return;
		}

		String subscriptionName = faroProject.getSubscriptionName();

		if ((subscriptionName == null) ||
			!subscriptionName.contains("Data Platform")) {

			throw new FaroException(
				"Data source type \"" + provider.getType() +
					"\" requires the \"Liferay Data Platform\" plan");
		}
	}

	private static final int[] _ENTITY_TYPES = {FaroConstants.TYPE_DATA_SOURCE};

	private static final Log _log = LogFactoryUtil.getLog(
		DataSourceFaroController.class);

	private static final Set<String> _ldpRequiredProviderTypes =
		SetUtil.fromArray(
			new String[] {
				DemandbaseProvider.TYPE, HubSpotProvider.TYPE,
				ImportedAccountsProvider.TYPE, MarketoProvider.TYPE,
				MarketoCampaignProvider.TYPE, SalesforceProvider.TYPE
			});

	@Reference
	private ClamAVScanner _clamAVScanner;

	@Reference
	private ContactsCSVHelper _contactsCSVHelper;

	@Reference
	private DLFileEntryLocalService _dlFileEntryLocalService;

	@Reference
	private FieldMappingFaroController _fieldMappingFaroController;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private Language _language;

	@Reference
	private PortletFileRepository _portletFileRepository;

	private final TokenManager _tokenManager = new TokenManager();

	private static class TokenManager {

		public void clearToken(String token) {
			_tokens.removeValue(token);
		}

		public void clearToken(String dataSourceId, long faroProjectId) {
			_tokens.remove(_getKey(dataSourceId, faroProjectId));
		}

		public String getDataSourceId(String token) {
			String key = _tokens.getKey(token);

			if (key == null) {
				return null;
			}

			String[] parts = StringUtil.split(key, StringPool.POUND);

			String dataSourceId = parts[0];

			if (Validator.isNull(dataSourceId)) {
				return null;
			}

			return dataSourceId;
		}

		public Long getFaroProjectId(String token) {
			String key = _tokens.getKey(token);

			if (key == null) {
				return null;
			}

			String[] parts = StringUtil.split(
				_tokens.getKey(token), StringPool.POUND);

			return GetterUtil.getLong(parts[1]);
		}

		public String getToken(String dataSourceId, long faroProjectId) {
			return _tokens.computeIfAbsent(
				_getKey(dataSourceId, faroProjectId),
				key -> {
					UUID uuid = UUID.randomUUID();

					return uuid.toString();
				});
		}

		public void setDataSourceId(String dataSourceId, String token) {
			if (!_tokens.containsValue(token)) {
				return;
			}

			Long faroProjectId = getFaroProjectId(token);

			clearToken(token);

			_tokens.put(_getKey(dataSourceId, faroProjectId), token);
		}

		private String _getKey(String dataSourceId, long faroProjectId) {
			return dataSourceId + StringPool.POUND + faroProjectId;
		}

		private static final BidiMap<String, String> _tokens =
			new DualHashBidiMap<>();

	}

}