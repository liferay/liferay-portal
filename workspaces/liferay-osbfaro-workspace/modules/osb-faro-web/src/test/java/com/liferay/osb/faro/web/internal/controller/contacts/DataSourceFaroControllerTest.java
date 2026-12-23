/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.contacts;

import com.liferay.osb.faro.engine.client.ContactsEngineClient;
import com.liferay.osb.faro.engine.client.constants.FieldMappingConstants;
import com.liferay.osb.faro.engine.client.model.ChannelsConfiguration;
import com.liferay.osb.faro.engine.client.model.Credentials;
import com.liferay.osb.faro.engine.client.model.DataSource;
import com.liferay.osb.faro.engine.client.model.DataSourceEntity;
import com.liferay.osb.faro.engine.client.model.DataSourceEntityFilterValue;
import com.liferay.osb.faro.engine.client.model.DataSourceField;
import com.liferay.osb.faro.engine.client.model.DataSourceFieldCatalogEntry;
import com.liferay.osb.faro.engine.client.model.ErrorResponse;
import com.liferay.osb.faro.engine.client.model.Field;
import com.liferay.osb.faro.engine.client.model.FieldMapping;
import com.liferay.osb.faro.engine.client.model.Provider;
import com.liferay.osb.faro.engine.client.model.Results;
import com.liferay.osb.faro.engine.client.model.credentials.TokenCredentials;
import com.liferay.osb.faro.engine.client.model.provider.ConnectorProvider;
import com.liferay.osb.faro.engine.client.model.provider.ImportedAccountsProvider;
import com.liferay.osb.faro.engine.client.model.provider.SalesforceProvider;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.service.FaroProjectLocalService;
import com.liferay.osb.faro.service.FaroUserLocalServiceUtil;
import com.liferay.osb.faro.util.FaroPropsValues;
import com.liferay.osb.faro.web.internal.exception.FaroException;
import com.liferay.osb.faro.web.internal.helper.ContactsCSVHelper;
import com.liferay.osb.faro.web.internal.model.display.FaroFDSResultsDisplay;
import com.liferay.osb.faro.web.internal.model.display.contacts.DataSourceDisplay;
import com.liferay.osb.faro.web.internal.model.display.contacts.DataSourceMappingDisplay;
import com.liferay.osb.faro.web.internal.param.FaroParam;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;

import jakarta.ws.rs.core.Response;

import java.nio.charset.StandardCharsets;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.mockito.AdditionalAnswers;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Inácio Nery
 */
public class DataSourceFaroControllerTest {

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_contactsCSVHelper.getDataSourceFields(
				Mockito.eq(32719L), Mockito.eq(32783L), Mockito.isNull(),
				Mockito.eq(1), Mockito.eq(true))
		).thenReturn(
			Arrays.asList(
				new DataSourceField("City", Arrays.asList("Mountain View")),
				new DataSourceField("Country", Arrays.asList("United States")),
				new DataSourceField("Department", Arrays.asList("Legal")),
				new DataSourceField("Division", Arrays.asList("Operations")),
				new DataSourceField(
					"Email Address", Arrays.asList("jane.doe@liferay.com")),
				new DataSourceField(
					"Employee Name", Arrays.asList("Jane, Doe")),
				new DataSourceField(
					"Employment Status", Arrays.asList("Active")),
				new DataSourceField("Entity", Arrays.asList("Liferay")),
				new DataSourceField("Job", Arrays.asList("Sr Counsel")),
				new DataSourceField("Region", Arrays.asList("LATAM")),
				new DataSourceField(
					"Sub-Department", Arrays.asList("Not Applicable")),
				new DataSourceField(
					"Supervisor Email", Arrays.asList("john.doe@liferay.com")),
				new DataSourceField(
					"Supervisor Name", Arrays.asList("John, Doe")))
		);

		ReflectionTestUtils.setField(
			_dataSourceFaroController, "_contactsCSVHelper",
			_contactsCSVHelper);

		Mockito.when(
			_contactsEngineClient.getFieldMappings(
				Mockito.eq(_faroProject),
				Mockito.eq(FieldMappingConstants.CONTEXT_DEMOGRAPHICS),
				Mockito.anyList(), Mockito.eq(1), Mockito.eq(10000),
				Mockito.isNull())
		).thenReturn(
			new Results<FieldMapping>(
				Arrays.asList(
					_createFieldMapping("city", "City"),
					_createFieldMapping("country", "Country"),
					_createFieldMapping("department", "Department"),
					_createFieldMapping("division", "Division"),
					_createFieldMapping(
						"employmentStatus", "Employment Status"),
					_createFieldMapping("liferayEntity", "Entity"),
					_createFieldMapping("region", "Region"),
					_createFieldMapping("subDepartment", "Sub-Department"),
					_createFieldMapping(
						"email", "emailAddress", "Employee Email"),
					_createFieldMapping("givenName", "firstName"),
					_createFieldMapping("jobTitle", "jobTitle", "Job")),
				11)
		);

		Mockito.when(
			_contactsEngineClient.getFieldMappings(
				Mockito.eq(_faroProject),
				Mockito.eq(FieldMappingConstants.CONTEXT_DEMOGRAPHICS),
				Mockito.isNull(), Mockito.isNull())
		).thenReturn(
			new Results<FieldMapping>()
		);

		Mockito.when(
			_contactsEngineClient.getFieldNamesList(
				Mockito.eq(_faroProject), Mockito.anyList(),
				Mockito.eq(FieldMappingConstants.OWNER_TYPE_INDIVIDUAL),
				Mockito.anyList())
		).thenReturn(
			Arrays.asList(
				Arrays.asList("city"), Arrays.asList("country"),
				Arrays.asList("department"),
				Arrays.asList("department", "subDepartment"),
				Arrays.asList("division"), Arrays.asList("email"),
				Arrays.asList("email"), Arrays.asList("employmentStatus"),
				Arrays.asList("familyName", "givenName"),
				Arrays.asList("familyName", "givenName"),
				Arrays.asList("jobTitle"), Arrays.asList("liferayEntity"),
				Arrays.asList("Region", "region"))
		);

		Mockito.when(
			_contactsEngineClient.getFieldsList(
				Mockito.eq(_faroProject),
				Mockito.eq(FieldMappingConstants.CONTEXT_DEMOGRAPHICS),
				Mockito.anyList(), Mockito.eq(1), Mockito.eq(10000),
				Mockito.isNull())
		).thenReturn(
			Arrays.asList(
				Arrays.asList(
					_createField("city", "City", "Mountain View"),
					_createField("country", "Country", "United States"),
					_createField("department", "Department", "Legal"),
					_createField("division", "Division", "Operations"),
					_createField(
						"email", "emailAddress", "jane.doe@liferay.com"),
					_createField(
						"employmentStatus", "Employment Status", "Active"),
					_createField("familyName", "lastName", "Doe"),
					_createField("givenName", "firstName", "John"),
					_createField("jobTitle", "jobTitle", "Sr Counsel"),
					_createField("liferayEntity", "Entity", "Liferay"),
					_createField("region", "Region", "LATAM"),
					_createField("region", "Region", "LATAM"),
					_createField(
						"subDepartment", "Sub-Department", "Not Applicable")))
		);

		ReflectionTestUtils.setField(
			_dataSourceFaroController, "contactsEngineClient",
			_contactsEngineClient);

		Mockito.when(
			_faroProjectLocalService.getFaroProjectByGroupId(Mockito.anyLong())
		).thenReturn(
			_faroProject
		);

		ReflectionTestUtils.setField(
			_dataSourceFaroController, "faroProjectLocalService",
			_faroProjectLocalService);
	}

	@Test
	public void testCreateDataSourceDisplay() throws Exception {
		String authScheme = RandomTestUtil.randomString();

		DataSource dataSource = Mockito.mock(DataSource.class);

		Mockito.when(
			dataSource.getAuthScheme()
		).thenReturn(
			authScheme
		);

		Map<String, Object> connectionTestResult =
			HashMapBuilder.<String, Object>put(
				"message", RandomTestUtil.randomString()
			).build();

		Mockito.when(
			dataSource.getConnectionTestResult()
		).thenReturn(
			connectionTestResult
		);

		String providerType = RandomTestUtil.randomString();

		Mockito.when(
			dataSource.getProvider()
		).thenReturn(
			new ConnectorProvider(providerType)
		);

		List<DataSourceEntity> entities = Collections.singletonList(
			new DataSourceEntity());
		Map<String, String> inputs = HashMapBuilder.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		).build();
		String name = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.addDataSource(
				Mockito.eq(_faroProject), Mockito.eq(authScheme),
				Mockito.isNull(), Mockito.anyLong(), Mockito.eq(name),
				Mockito.isNull(), Mockito.any(Provider.class),
				Mockito.eq(entities), Mockito.isNull(), Mockito.eq(inputs),
				Mockito.eq("ACTIVE"))
		).thenReturn(
			dataSource
		);

		Mockito.when(
			_faroProject.getSubscriptionName()
		).thenReturn(
			"Liferay Data Platform"
		);

		ChannelsConfiguration channelsConfiguration =
			new ChannelsConfiguration();

		channelsConfiguration.setEnableAllChannels(true);

		DataSourceDisplay dataSourceDisplay = null;

		try (MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class)) {

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				Mockito.mock(PermissionChecker.class)
			);

			dataSourceDisplay =
				_dataSourceFaroController.createDataSourceDisplay(
					RandomTestUtil.randomLong(), authScheme,
					new FaroParam<>(channelsConfiguration),
					new FaroParam<>(entities), new FaroParam<>(inputs), name,
					providerType, "ACTIVE");
		}

		Assert.assertEquals(
			authScheme,
			ReflectionTestUtil.getFieldValue(dataSourceDisplay, "_authScheme"));
		Assert.assertEquals(
			connectionTestResult,
			ReflectionTestUtil.getFieldValue(
				dataSourceDisplay, "_connectionTestResult"));

		ArgumentCaptor<Provider> providerArgumentCaptor =
			ArgumentCaptor.forClass(Provider.class);

		Mockito.verify(
			_contactsEngineClient
		).addDataSource(
			Mockito.eq(_faroProject), Mockito.eq(authScheme), Mockito.isNull(),
			Mockito.anyLong(), Mockito.eq(name), Mockito.isNull(),
			providerArgumentCaptor.capture(), Mockito.eq(entities),
			Mockito.isNull(), Mockito.eq(inputs), Mockito.eq("ACTIVE")
		);

		Provider provider = providerArgumentCaptor.getValue();

		Assert.assertSame(
			channelsConfiguration, provider.getChannelsConfiguration());
		Assert.assertEquals(providerType, provider.getType());
	}

	@Test
	public void testCreateDataSourceDisplayWithoutDataPlatformSubscription()
		throws Exception {

		Mockito.when(
			_faroProject.getSubscriptionName()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		String providerType = RandomTestUtil.randomString();

		try {
			_dataSourceFaroController.createDataSourceDisplay(
				RandomTestUtil.randomLong(), RandomTestUtil.randomString(),
				new FaroParam<>(), new FaroParam<>(), new FaroParam<>(),
				RandomTestUtil.randomString(), providerType,
				RandomTestUtil.randomString());

			Assert.fail();
		}
		catch (FaroException faroException) {
			Assert.assertEquals(
				"Data source type \"" + providerType +
					"\" requires the \"Liferay Data Platform\" plan",
				_getMessage(faroException));
		}

		Mockito.verifyNoInteractions(_contactsEngineClient);
	}

	@Test
	public void testCreateDataSourceDisplayWithoutProviderType()
		throws Exception {

		try {
			_dataSourceFaroController.createDataSourceDisplay(
				RandomTestUtil.randomLong(), RandomTestUtil.randomString(),
				new FaroParam<>(), new FaroParam<>(), new FaroParam<>(),
				RandomTestUtil.randomString(), null,
				RandomTestUtil.randomString());

			Assert.fail();
		}
		catch (FaroException faroException) {
			Assert.assertEquals(
				"Provider type cannot be blank", _getMessage(faroException));
		}

		Mockito.verifyNoInteractions(_contactsEngineClient);
	}

	@Test
	public void testCreateTypeImportedAccounts() throws Exception {
		Mockito.when(
			_faroProject.getSubscriptionName()
		).thenReturn(
			"Liferay Data Platform"
		);

		DataSource dataSource = Mockito.mock(DataSource.class);

		Mockito.when(
			dataSource.getProvider()
		).thenReturn(
			new ImportedAccountsProvider()
		);

		String name = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.addDataSource(
				Mockito.eq(_faroProject), Mockito.isNull(),
				Mockito.any(TokenCredentials.class), Mockito.anyLong(),
				Mockito.eq(name), Mockito.isNull(), Mockito.any(Provider.class),
				Mockito.isNull(), Mockito.isNull(), Mockito.isNull(),
				Mockito.eq("ACTIVE"))
		).thenReturn(
			dataSource
		);

		ChannelsConfiguration channelsConfiguration =
			new ChannelsConfiguration();

		DataSourceDisplay dataSourceDisplay = null;

		try (MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class)) {

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				Mockito.mock(PermissionChecker.class)
			);

			dataSourceDisplay =
				_dataSourceFaroController.createTypeImportedAccounts(
					RandomTestUtil.randomLong(),
					new FaroParam<>(channelsConfiguration), name, "ACTIVE");
		}

		Assert.assertEquals(
			ImportedAccountsProvider.TYPE,
			ReflectionTestUtil.getFieldValue(
				dataSourceDisplay, "_providerType"));

		ArgumentCaptor<Credentials> credentialsArgumentCaptor =
			ArgumentCaptor.forClass(Credentials.class);
		ArgumentCaptor<Provider> providerArgumentCaptor =
			ArgumentCaptor.forClass(Provider.class);

		Mockito.verify(
			_contactsEngineClient
		).addDataSource(
			Mockito.eq(_faroProject), Mockito.isNull(),
			credentialsArgumentCaptor.capture(), Mockito.anyLong(),
			Mockito.eq(name), Mockito.isNull(),
			providerArgumentCaptor.capture(), Mockito.isNull(),
			Mockito.isNull(), Mockito.isNull(), Mockito.eq("ACTIVE")
		);

		ImportedAccountsProvider importedAccountsProvider =
			(ImportedAccountsProvider)providerArgumentCaptor.getValue();

		Assert.assertSame(
			channelsConfiguration,
			importedAccountsProvider.getChannelsConfiguration());

		TokenCredentials tokenCredentials =
			(TokenCredentials)credentialsArgumentCaptor.getValue();

		Assert.assertEquals(StringPool.BLANK, tokenCredentials.getPrivateKey());
		Assert.assertEquals(StringPool.BLANK, tokenCredentials.getPublicKey());

		Mockito.when(
			_faroProject.getSubscriptionName()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		try {
			_dataSourceFaroController.createTypeImportedAccounts(
				RandomTestUtil.randomLong(),
				new FaroParam<>(channelsConfiguration),
				RandomTestUtil.randomString(), RandomTestUtil.randomString());

			Assert.fail();
		}
		catch (FaroException faroException) {
			Assert.assertEquals(
				"Data source type \"IMPORTED_ACCOUNTS\" requires the " +
					"\"Liferay Data Platform\" plan",
				_getMessage(faroException));
		}
	}

	@Test
	public void testCreateTypeSalesforce() throws Exception {
		Mockito.when(
			_faroProject.getSubscriptionName()
		).thenReturn(
			"Liferay Data Platform"
		);

		DataSource dataSource = Mockito.mock(DataSource.class);

		Mockito.when(
			dataSource.getProvider()
		).thenReturn(
			new SalesforceProvider()
		);

		String authScheme = RandomTestUtil.randomString();
		List<DataSourceEntity> entities = Collections.singletonList(
			new DataSourceEntity());
		Map<String, String> inputs = HashMapBuilder.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		).build();

		Mockito.when(
			_contactsEngineClient.addDataSource(
				Mockito.eq(_faroProject), Mockito.eq(authScheme),
				Mockito.isNull(), Mockito.anyLong(), Mockito.eq("Salesforce"),
				Mockito.isNull(), Mockito.any(Provider.class),
				Mockito.eq(entities), Mockito.isNull(), Mockito.eq(inputs),
				Mockito.eq("ACTIVE"))
		).thenReturn(
			dataSource
		);

		SalesforceProvider.CampaignsConfiguration campaignsConfiguration =
			new SalesforceProvider.CampaignsConfiguration();

		campaignsConfiguration.setEnableAllCampaigns(true);

		SalesforceProvider.OpportunitiesConfiguration
			opportunitiesConfiguration =
				new SalesforceProvider.OpportunitiesConfiguration();

		opportunitiesConfiguration.setEnableAllOpportunities(true);

		try (MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class)) {

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				Mockito.mock(PermissionChecker.class)
			);

			_dataSourceFaroController.createTypeSalesforce(
				32719, new FaroParam<>(), authScheme,
				new FaroParam<>(campaignsConfiguration), new FaroParam<>(),
				new FaroParam<>(), null, new FaroParam<>(entities),
				new FaroParam<>(inputs), "Salesforce",
				new FaroParam<>(opportunitiesConfiguration), "ACTIVE", null);
		}

		ArgumentCaptor<Provider> providerArgumentCaptor =
			ArgumentCaptor.forClass(Provider.class);

		Mockito.verify(
			_contactsEngineClient
		).addDataSource(
			Mockito.eq(_faroProject), Mockito.eq(authScheme), Mockito.isNull(),
			Mockito.anyLong(), Mockito.eq("Salesforce"), Mockito.isNull(),
			providerArgumentCaptor.capture(), Mockito.eq(entities),
			Mockito.isNull(), Mockito.eq(inputs), Mockito.eq("ACTIVE")
		);

		SalesforceProvider salesforceProvider =
			(SalesforceProvider)providerArgumentCaptor.getValue();

		campaignsConfiguration = salesforceProvider.getCampaignsConfiguration();

		Assert.assertTrue(campaignsConfiguration.isEnableAllCampaigns());

		opportunitiesConfiguration =
			salesforceProvider.getOpportunitiesConfiguration();

		Assert.assertTrue(
			opportunitiesConfiguration.isEnableAllOpportunities());
	}

	@Test
	public void testDiscoverDataSourceFieldCatalogEntries() throws Exception {
		Map<String, List<DataSourceFieldCatalogEntry>>
			dataSourceFieldCatalogEntries =
				HashMapBuilder.<String, List<DataSourceFieldCatalogEntry>>put(
					"ACCOUNT",
					Arrays.asList(
						new DataSourceFieldCatalogEntry(
							"Name", true, true, "string"))
				).build();

		Mockito.when(
			_contactsEngineClient.discoverDataSourceFieldCatalogEntries(
				Mockito.eq(_faroProject), Mockito.any(DataSource.class))
		).thenReturn(
			dataSourceFieldCatalogEntries
		);

		Assert.assertSame(
			dataSourceFieldCatalogEntries,
			_dataSourceFaroController.discoverDataSourceFieldCatalogEntries(
				32719L, null, "https://test.my.salesforce.com/"));

		ArgumentCaptor<DataSource> argumentCaptor = ArgumentCaptor.forClass(
			DataSource.class);

		Mockito.verify(
			_contactsEngineClient
		).discoverDataSourceFieldCatalogEntries(
			Mockito.eq(_faroProject), argumentCaptor.capture()
		);

		DataSource dataSource = argumentCaptor.getValue();

		Assert.assertNull(dataSource.getCredentials());
		Assert.assertTrue(
			dataSource.getProvider() instanceof SalesforceProvider);
		Assert.assertEquals(
			"https://test.my.salesforce.com", dataSource.getUrl());
	}

	@Test
	public void testGenerateDataSourceAccessToken() throws Exception {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());

		ReflectionTestUtil.setFieldValue(
			FaroPropsValues.class, "FARO_URL", "https://faro.test");

		String dataSourceAccessToken =
			_dataSourceFaroController.generateDataSourceAccessToken(
				12345L, 67890L);

		Assert.assertNotNull(dataSourceAccessToken);

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			new String(
				Base64.decode(dataSourceAccessToken), StandardCharsets.UTF_8));

		Assert.assertEquals(
			"https://faro.test/o/faro/contacts/12345/data_source/connect",
			jsonObject.getString("url"));

		String token = jsonObject.getString("token");

		Assert.assertNotNull(token);
		Assert.assertFalse(token.isEmpty());
	}

	@Test
	public void testGetDataSourceAuthorizationURL() throws Exception {
		Map<String, Object> dataSourceAuthorizationURL =
			HashMapBuilder.<String, Object>put(
				"authorizationURL", RandomTestUtil.randomString()
			).build();
		String id = RandomTestUtil.randomString();
		String redirectURI = RandomTestUtil.randomString();
		String state = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.getDataSourceAuthorizationURL(
				_faroProject, id, redirectURI, state)
		).thenReturn(
			dataSourceAuthorizationURL
		);

		long groupId = RandomTestUtil.randomLong();

		Assert.assertSame(
			dataSourceAuthorizationURL,
			_dataSourceFaroController.getDataSourceAuthorizationURL(
				groupId, id, redirectURI, state));

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testGetDataSourceEntities() throws Exception {
		List<DataSourceEntity> entities = Collections.singletonList(
			new DataSourceEntity());
		String id = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.getDataSourceEntities(_faroProject, id)
		).thenReturn(
			entities
		);

		long groupId = RandomTestUtil.randomLong();

		Assert.assertSame(
			entities,
			_dataSourceFaroController.getDataSourceEntities(groupId, id));

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testGetDataSourceEntityFilterValues() throws Exception {
		List<DataSourceEntityFilterValue> dataSourceEntityFilterValues =
			Collections.singletonList(new DataSourceEntityFilterValue());
		String entityType = RandomTestUtil.randomString();
		String id = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.getDataSourceEntityFilterValues(
				_faroProject, id, entityType)
		).thenReturn(
			dataSourceEntityFilterValues
		);

		long groupId = RandomTestUtil.randomLong();

		Assert.assertSame(
			dataSourceEntityFilterValues,
			_dataSourceFaroController.getDataSourceEntityFilterValues(
				groupId, id, entityType));

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testGetDataSourceFieldCatalogEntries() throws Exception {
		Map<String, List<DataSourceFieldCatalogEntry>>
			dataSourceFieldCatalogEntries =
				HashMapBuilder.<String, List<DataSourceFieldCatalogEntry>>put(
					"ACCOUNT",
					Arrays.asList(
						new DataSourceFieldCatalogEntry(
							"Industry", false, false, "picklist"),
						new DataSourceFieldCatalogEntry(
							"Name", true, true, "string"))
				).build();

		Mockito.when(
			_contactsEngineClient.getDataSourceFieldCatalogEntries(
				_faroProject, "32783", true)
		).thenReturn(
			dataSourceFieldCatalogEntries
		);

		Assert.assertSame(
			dataSourceFieldCatalogEntries,
			_dataSourceFaroController.getDataSourceFieldCatalogEntries(
				32719L, "32783", true));

		Mockito.verify(
			_contactsEngineClient
		).getDataSourceFieldCatalogEntries(
			_faroProject, "32783", true
		);
	}

	@Test
	public void testGetDataSourceFieldCatalogEntriesFaroFDSResultsDisplay()
		throws Exception {

		Results<DataSourceFieldCatalogEntry> results = new Results<>(
			Arrays.asList(
				new DataSourceFieldCatalogEntry(
					"Industry", false, false, "picklist"),
				new DataSourceFieldCatalogEntry("Name", true, true, "string")),
			93);

		Mockito.when(
			_contactsEngineClient.getDataSourceFieldCatalogEntries(
				_faroProject, "ACCOUNT", "type eq 'string'", "32783", "Na", 1,
				20, "name:asc")
		).thenReturn(
			results
		);

		FaroFDSResultsDisplay<DataSourceFieldCatalogEntry>
			faroFDSResultsDisplay =
				_dataSourceFaroController.
					getDataSourceFieldCatalogEntriesFaroFDSResultsDisplay(
						32719L, "32783", "ACCOUNT", "type eq 'string'", 1, 20,
						"Na", "name:asc");

		Assert.assertEquals(
			results.getItems(), faroFDSResultsDisplay.getItems());
		Assert.assertEquals(5, faroFDSResultsDisplay.getLastPage());
		Assert.assertEquals(1, faroFDSResultsDisplay.getPage());
		Assert.assertEquals(20, faroFDSResultsDisplay.getPageSize());
		Assert.assertEquals(93, faroFDSResultsDisplay.getTotalCount());

		Mockito.verify(
			_contactsEngineClient
		).getDataSourceFieldCatalogEntries(
			_faroProject, "ACCOUNT", "type eq 'string'", "32783", "Na", 1, 20,
			"name:asc"
		);
	}

	@Test
	public void testGetDataSourceInputs() throws Exception {
		String id = RandomTestUtil.randomString();
		Map<String, Object> inputs = HashMapBuilder.<String, Object>put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		).build();

		Mockito.when(
			_contactsEngineClient.getDataSourceInputs(_faroProject, id)
		).thenReturn(
			inputs
		);

		long groupId = RandomTestUtil.randomLong();

		Assert.assertSame(
			inputs, _dataSourceFaroController.getDataSourceInputs(groupId, id));

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testGetDataSourceMappingDisplays() throws Exception {
		Language language = Mockito.mock(Language.class);

		Mockito.when(
			language.get(Mockito.any(Locale.class), Mockito.anyString())
		).thenAnswer(
			AdditionalAnswers.returnsArgAt(1)
		);

		ReflectionTestUtil.setFieldValue(
			LanguageUtil.class, "_language", language);

		try (MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class)) {

			PermissionChecker permissionChecker = Mockito.mock(
				PermissionChecker.class);

			User user = Mockito.mock(User.class);

			Mockito.when(
				user.getLocale()
			).thenReturn(
				LocaleUtil.US
			);

			Mockito.when(
				permissionChecker.isOmniadmin()
			).thenReturn(
				true
			);

			Mockito.when(
				permissionChecker.getUser()
			).thenReturn(
				user
			);

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				permissionChecker
			);

			List<DataSourceMappingDisplay> dataSourceMappingDisplays =
				_dataSourceFaroController.getDataSourceMappingDisplays(
					32719, 32783, null);

			Assert.assertEquals(
				dataSourceMappingDisplays.toString(), 13,
				dataSourceMappingDisplays.size());
		}
	}

	@Test
	public void testGetFieldValuesDisplaysWithoutId() throws Exception {
		try (MockedStatic<FaroUserLocalServiceUtil>
				faroUserLocalServiceUtilMockedStatic = Mockito.mockStatic(
					FaroUserLocalServiceUtil.class);
			MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class)) {

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				Mockito.mock(PermissionChecker.class)
			);

			_dataSourceFaroController.getFieldValuesDisplays(
				RandomTestUtil.randomLong(), RandomTestUtil.randomInt(),
				RandomTestUtil.randomString(), RandomTestUtil.randomLong(),
				null);

			Assert.fail();
		}
		catch (FaroException faroException) {
			Response response = faroException.getResponse();

			Assert.assertEquals(
				Response.Status.FORBIDDEN.getStatusCode(),
				response.getStatus());
		}

		Mockito.verifyNoInteractions(_contactsCSVHelper);
	}

	@Test
	public void testGetProviderTypes() throws Exception {
		List<String> providerTypes = Collections.singletonList(
			RandomTestUtil.randomString());

		Mockito.when(
			_contactsEngineClient.getProviderTypes(_faroProject)
		).thenReturn(
			providerTypes
		);

		long groupId = RandomTestUtil.randomLong();

		Assert.assertSame(
			providerTypes, _dataSourceFaroController.getProviderTypes(groupId));

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testPatchDataSourceDisplay() throws Exception {
		String authScheme = RandomTestUtil.randomString();
		DataSource dataSource = Mockito.mock(DataSource.class);

		Mockito.when(
			dataSource.getAuthScheme()
		).thenReturn(
			authScheme
		);

		Mockito.when(
			dataSource.getProvider()
		).thenReturn(
			new ConnectorProvider(RandomTestUtil.randomString())
		);

		List<DataSourceEntity> entities = Collections.singletonList(
			new DataSourceEntity());
		String id = RandomTestUtil.randomString();
		Map<String, String> inputs = HashMapBuilder.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		).build();
		String name = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.patchDataSource(
				Mockito.eq(_faroProject), Mockito.eq(id),
				Mockito.eq(authScheme), Mockito.isNull(), Mockito.eq(entities),
				Mockito.isNull(), Mockito.eq(inputs), Mockito.eq(name),
				Mockito.isNull(), Mockito.eq("INACTIVE"), Mockito.isNull(),
				Mockito.anyLong())
		).thenReturn(
			dataSource
		);

		DataSourceDisplay dataSourceDisplay = null;

		try (MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class)) {

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				Mockito.mock(PermissionChecker.class)
			);

			dataSourceDisplay =
				_dataSourceFaroController.patchDataSourceDisplay(
					RandomTestUtil.randomLong(), id, authScheme,
					new FaroParam<>(entities), new FaroParam<>(inputs), name,
					"INACTIVE");
		}

		Assert.assertEquals(
			authScheme,
			ReflectionTestUtil.getFieldValue(dataSourceDisplay, "_authScheme"));

		Mockito.verify(
			_contactsEngineClient
		).patchDataSource(
			Mockito.eq(_faroProject), Mockito.eq(id), Mockito.eq(authScheme),
			Mockito.isNull(), Mockito.eq(entities), Mockito.isNull(),
			Mockito.eq(inputs), Mockito.eq(name), Mockito.isNull(),
			Mockito.eq("INACTIVE"), Mockito.isNull(), Mockito.anyLong()
		);
	}

	@Test
	public void testPatchEntities() throws Exception {
		List<DataSourceEntity> entities = Collections.singletonList(
			new DataSourceEntity());
		String id = RandomTestUtil.randomString();

		_dataSourceFaroController.patchEntities(
			RandomTestUtil.randomLong(), id, new FaroParam<>(entities));

		Mockito.verify(
			_contactsEngineClient
		).updateDataSourceEntities(
			_faroProject, id, entities
		);
	}

	@Test
	public void testPatchFieldSelection() throws Exception {
		Map<String, Set<String>> selectedFieldNames =
			HashMapBuilder.<String, Set<String>>put(
				"ACCOUNT", new HashSet<>(Arrays.asList("Industry", "Name"))
			).build();

		_dataSourceFaroController.patchFieldSelection(
			32719L, "32783", new FaroParam<>(selectedFieldNames));

		Mockito.verify(
			_contactsEngineClient
		).updateDataSourceFieldSelection(
			_faroProject, "32783", selectedFieldNames
		);
	}

	@Test
	public void testPatchTypeImportedAccounts() throws Exception {
		DataSource dataSource = Mockito.mock(DataSource.class);

		Mockito.when(
			dataSource.getProvider()
		).thenReturn(
			new ImportedAccountsProvider()
		);

		String id = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.patchDataSource(
				Mockito.eq(_faroProject), Mockito.eq(id), Mockito.isNull(),
				Mockito.any(TokenCredentials.class), Mockito.isNull(),
				Mockito.isNull(), Mockito.isNull(), Mockito.isNull(),
				Mockito.any(Provider.class), Mockito.isNull(), Mockito.isNull(),
				Mockito.anyLong())
		).thenReturn(
			dataSource
		);

		ChannelsConfiguration channelsConfiguration =
			new ChannelsConfiguration();

		try (MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class)) {

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				Mockito.mock(PermissionChecker.class)
			);

			_dataSourceFaroController.patchTypeImportedAccounts(
				RandomTestUtil.randomLong(), id,
				new FaroParam<>(channelsConfiguration), null, null);
		}

		ArgumentCaptor<Credentials> credentialsArgumentCaptor =
			ArgumentCaptor.forClass(Credentials.class);
		ArgumentCaptor<Provider> providerArgumentCaptor =
			ArgumentCaptor.forClass(Provider.class);

		Mockito.verify(
			_contactsEngineClient
		).patchDataSource(
			Mockito.eq(_faroProject), Mockito.eq(id), Mockito.isNull(),
			credentialsArgumentCaptor.capture(), Mockito.isNull(),
			Mockito.isNull(), Mockito.isNull(), Mockito.isNull(),
			providerArgumentCaptor.capture(), Mockito.isNull(),
			Mockito.isNull(), Mockito.anyLong()
		);

		ImportedAccountsProvider importedAccountsProvider =
			(ImportedAccountsProvider)providerArgumentCaptor.getValue();

		Assert.assertSame(
			channelsConfiguration,
			importedAccountsProvider.getChannelsConfiguration());

		TokenCredentials tokenCredentials =
			(TokenCredentials)credentialsArgumentCaptor.getValue();

		Assert.assertEquals(StringPool.BLANK, tokenCredentials.getPrivateKey());
		Assert.assertEquals(StringPool.BLANK, tokenCredentials.getPublicKey());
	}

	@Test
	public void testPatchTypeSalesforce() throws Exception {
		SalesforceProvider existingSalesforceProvider =
			new SalesforceProvider();

		SalesforceProvider.AccountsConfiguration accountsConfiguration =
			new SalesforceProvider.AccountsConfiguration();

		accountsConfiguration.setEnableAllAccounts(true);

		existingSalesforceProvider.setAccountsConfiguration(
			accountsConfiguration);

		DataSource existingDataSource = Mockito.mock(DataSource.class);

		Mockito.when(
			existingDataSource.getProvider()
		).thenReturn(
			existingSalesforceProvider
		);

		Mockito.when(
			_contactsEngineClient.getDataSource(_faroProject, "32720")
		).thenReturn(
			existingDataSource
		);

		DataSource dataSource = Mockito.mock(DataSource.class);

		Mockito.when(
			dataSource.getProvider()
		).thenReturn(
			new SalesforceProvider()
		);

		String authScheme = RandomTestUtil.randomString();
		List<DataSourceEntity> entities = Collections.singletonList(
			new DataSourceEntity());
		Map<String, String> inputs = HashMapBuilder.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		).build();

		Mockito.when(
			_contactsEngineClient.patchDataSource(
				Mockito.eq(_faroProject), Mockito.eq("32720"),
				Mockito.eq(authScheme), Mockito.isNull(), Mockito.eq(entities),
				Mockito.isNull(), Mockito.eq(inputs), Mockito.isNull(),
				Mockito.any(Provider.class), Mockito.isNull(), Mockito.isNull(),
				Mockito.anyLong())
		).thenReturn(
			dataSource
		);

		SalesforceProvider.CampaignsConfiguration campaignsConfiguration =
			new SalesforceProvider.CampaignsConfiguration();

		campaignsConfiguration.setEnableAllCampaigns(true);

		SalesforceProvider.OpportunitiesConfiguration
			opportunitiesConfiguration =
				new SalesforceProvider.OpportunitiesConfiguration();

		opportunitiesConfiguration.setEnableAllOpportunities(true);

		try (MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class)) {

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				Mockito.mock(PermissionChecker.class)
			);

			_dataSourceFaroController.patchTypeSalesforce(
				32719, "32720", new FaroParam<>(), authScheme,
				new FaroParam<>(campaignsConfiguration), new FaroParam<>(),
				new FaroParam<>(), null, new FaroParam<>(entities),
				new FaroParam<>(inputs), null,
				new FaroParam<>(opportunitiesConfiguration), null, null);
		}

		ArgumentCaptor<Provider> providerArgumentCaptor =
			ArgumentCaptor.forClass(Provider.class);

		Mockito.verify(
			_contactsEngineClient
		).patchDataSource(
			Mockito.eq(_faroProject), Mockito.eq("32720"),
			Mockito.eq(authScheme), Mockito.isNull(), Mockito.eq(entities),
			Mockito.isNull(), Mockito.eq(inputs), Mockito.isNull(),
			providerArgumentCaptor.capture(), Mockito.isNull(),
			Mockito.isNull(), Mockito.anyLong()
		);

		SalesforceProvider salesforceProvider =
			(SalesforceProvider)providerArgumentCaptor.getValue();

		accountsConfiguration = salesforceProvider.getAccountsConfiguration();

		Assert.assertTrue(accountsConfiguration.isEnableAllAccounts());

		campaignsConfiguration = salesforceProvider.getCampaignsConfiguration();

		Assert.assertTrue(campaignsConfiguration.isEnableAllCampaigns());

		opportunitiesConfiguration =
			salesforceProvider.getOpportunitiesConfiguration();

		Assert.assertTrue(
			opportunitiesConfiguration.isEnableAllOpportunities());
	}

	@Test
	public void testPostDataSourceAuthorizationCode() throws Exception {
		String code = RandomTestUtil.randomString();
		Map<String, Object> dataSourceAuthorizationCode =
			HashMapBuilder.<String, Object>put(
				"state", RandomTestUtil.randomString()
			).build();
		String id = RandomTestUtil.randomString();
		String redirectURI = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.updateDataSourceAuthorizationCode(
				_faroProject, id, code, redirectURI)
		).thenReturn(
			dataSourceAuthorizationCode
		);

		long groupId = RandomTestUtil.randomLong();

		Assert.assertSame(
			dataSourceAuthorizationCode,
			_dataSourceFaroController.postDataSourceAuthorizationCode(
				groupId, id, code, redirectURI));

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testPostDataSourceConnectionTest() throws Exception {
		Map<String, Object> dataSourceConnectionTest =
			HashMapBuilder.<String, Object>put(
				"success", true
			).build();
		String id = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.testDataSourceConnection(_faroProject, id)
		).thenReturn(
			dataSourceConnectionTest
		);

		long groupId = RandomTestUtil.randomLong();

		Assert.assertSame(
			dataSourceConnectionTest,
			_dataSourceFaroController.postDataSourceConnectionTest(
				groupId, id));

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testReconnect() throws Exception {
		DataSource dataSource = Mockito.mock(DataSource.class);

		Map<String, Object> connectionTestResult =
			HashMapBuilder.<String, Object>put(
				"message", RandomTestUtil.randomString()
			).build();

		Mockito.when(
			dataSource.getConnectionTestResult()
		).thenReturn(
			connectionTestResult
		);

		Mockito.when(
			dataSource.getProvider()
		).thenReturn(
			new SalesforceProvider()
		);

		String authScheme = RandomTestUtil.randomString();
		String id = RandomTestUtil.randomString();
		Map<String, String> inputs = HashMapBuilder.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		).build();

		Mockito.when(
			_contactsEngineClient.reconnectDataSource(
				Mockito.eq(_faroProject), Mockito.eq(id),
				Mockito.eq(authScheme), Mockito.isNull(), Mockito.isNull(),
				Mockito.eq(inputs), Mockito.isNull(), Mockito.isNull(),
				Mockito.eq("ACTIVE"), Mockito.isNull(), Mockito.anyLong())
		).thenReturn(
			dataSource
		);

		DataSourceDisplay dataSourceDisplay = null;

		try (MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class)) {

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				Mockito.mock(PermissionChecker.class)
			);

			dataSourceDisplay = _dataSourceFaroController.reconnect(
				RandomTestUtil.randomLong(), id, authScheme,
				new FaroParam<>(inputs));
		}

		Assert.assertEquals(
			connectionTestResult,
			ReflectionTestUtil.getFieldValue(
				dataSourceDisplay, "_connectionTestResult"));

		Mockito.verify(
			_contactsEngineClient
		).reconnectDataSource(
			Mockito.eq(_faroProject), Mockito.eq(id), Mockito.eq(authScheme),
			Mockito.isNull(), Mockito.isNull(), Mockito.eq(inputs),
			Mockito.isNull(), Mockito.isNull(), Mockito.eq("ACTIVE"),
			Mockito.isNull(), Mockito.anyLong()
		);
	}

	@Test
	public void testRetryDataSourceMarketoActivitiesImport() throws Exception {
		long groupId = RandomTestUtil.randomLong();
		String id = RandomTestUtil.randomString();

		_dataSourceFaroController.retryDataSourceMarketoActivitiesImport(
			groupId, id);

		Mockito.verify(
			_contactsEngineClient
		).retryDataSourceMarketoActivitiesImport(
			_faroProject, id
		);

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testUpdateTypeImportedAccounts() throws Exception {
		DataSource dataSource = Mockito.mock(DataSource.class);

		Mockito.when(
			dataSource.getProvider()
		).thenReturn(
			new ImportedAccountsProvider()
		);

		String id = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.updateDataSource(
				Mockito.eq(_faroProject), Mockito.eq(id), Mockito.isNull(),
				Mockito.any(TokenCredentials.class), Mockito.isNull(),
				Mockito.isNull(), Mockito.isNull(), Mockito.eq(name),
				Mockito.any(Provider.class), Mockito.eq("ACTIVE"),
				Mockito.isNull(), Mockito.anyLong())
		).thenReturn(
			dataSource
		);

		ChannelsConfiguration channelsConfiguration =
			new ChannelsConfiguration();

		try (MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class)) {

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				Mockito.mock(PermissionChecker.class)
			);

			_dataSourceFaroController.updateTypeImportedAccounts(
				RandomTestUtil.randomLong(), id,
				new FaroParam<>(channelsConfiguration), name, "ACTIVE");
		}

		ArgumentCaptor<Credentials> credentialsArgumentCaptor =
			ArgumentCaptor.forClass(Credentials.class);
		ArgumentCaptor<Provider> providerArgumentCaptor =
			ArgumentCaptor.forClass(Provider.class);

		Mockito.verify(
			_contactsEngineClient
		).updateDataSource(
			Mockito.eq(_faroProject), Mockito.eq(id), Mockito.isNull(),
			credentialsArgumentCaptor.capture(), Mockito.isNull(),
			Mockito.isNull(), Mockito.isNull(), Mockito.eq(name),
			providerArgumentCaptor.capture(), Mockito.eq("ACTIVE"),
			Mockito.isNull(), Mockito.anyLong()
		);

		ImportedAccountsProvider importedAccountsProvider =
			(ImportedAccountsProvider)providerArgumentCaptor.getValue();

		Assert.assertSame(
			channelsConfiguration,
			importedAccountsProvider.getChannelsConfiguration());

		TokenCredentials tokenCredentials =
			(TokenCredentials)credentialsArgumentCaptor.getValue();

		Assert.assertEquals(StringPool.BLANK, tokenCredentials.getPrivateKey());
		Assert.assertEquals(StringPool.BLANK, tokenCredentials.getPublicKey());
	}

	private Field _createField(String name, String sourceName, String value) {
		return new Field() {
			{
				setContext("demographics");
				setDataSourceName("Liferay");
				setFieldType("Text");
				setName(name);
				setOwnerType("individual");
				setSourceName(sourceName);
				setValue(value);
			}
		};
	}

	private FieldMapping _createFieldMapping(
		String name, String... dataSourceFieldNames) {

		Map<String, String> dataSourceFieldNamesMap = new HashMap<>();

		for (int i = 0; i < dataSourceFieldNames.length; i++) {
			dataSourceFieldNamesMap.put("" + i, dataSourceFieldNames[i]);
		}

		return new FieldMapping() {
			{
				setContext("demographics");
				setDataSourceFieldNames(dataSourceFieldNamesMap);
				setDateModified(new Date());
				setDisplayName(name);
				setFieldName(name);
				setFieldType("Text");
				setOwnerType("individual");
			}
		};
	}

	private String _getMessage(FaroException faroException) {
		Response response = faroException.getResponse();

		ErrorResponse errorResponse = (ErrorResponse)response.getEntity();

		return errorResponse.getMessage();
	}

	private final ContactsCSVHelper _contactsCSVHelper = Mockito.mock(
		ContactsCSVHelper.class);
	private final ContactsEngineClient _contactsEngineClient = Mockito.mock(
		ContactsEngineClient.class);
	private final DataSourceFaroController _dataSourceFaroController =
		new DataSourceFaroController();
	private final FaroProject _faroProject = Mockito.mock(FaroProject.class);
	private final FaroProjectLocalService _faroProjectLocalService =
		Mockito.mock(FaroProjectLocalService.class);

}