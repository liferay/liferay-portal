/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.internal;

import com.fasterxml.jackson.core.type.TypeReference;

import com.liferay.osb.faro.engine.client.constants.FieldMappingConstants;
import com.liferay.osb.faro.engine.client.model.AccountLifecycle;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleMetricDefinition;
import com.liferay.osb.faro.engine.client.model.Author;
import com.liferay.osb.faro.engine.client.model.EntityModelPagedModel;
import com.liferay.osb.faro.engine.client.model.Rels;
import com.liferay.osb.faro.engine.client.model.provider.StarredAccountsProvider;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;

import java.lang.reflect.Type;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;

/**
 * @author Eudaldo Alonso
 */
public class ContactsEngineClientImplTest {

	@Test
	public void testAddAccountLifecycleMetricDefinition() {
		AccountLifecycleMetricDefinition accountLifecycleMetricDefinition =
			new AccountLifecycleMetricDefinition();
		String channelId = RandomTestUtil.randomString();
		long userId = RandomTestUtil.randomLong();

		Assert.assertSame(
			accountLifecycleMetricDefinition,
			_contactsEngineClientImpl.addAccountLifecycleMetricDefinition(
				_faroProject, accountLifecycleMetricDefinition, channelId,
				userId));

		Assert.assertEquals(
			String.valueOf(userId),
			accountLifecycleMetricDefinition.getAuthorId());

		Assert.assertEquals(
			_AUTHOR_NAME, accountLifecycleMetricDefinition.getAuthorName());
		Assert.assertEquals(Rels.ACCOUNT_LIFECYCLE_METRICS, _type);
		Assert.assertEquals(channelId, _uriVariables.get("channelId"));
	}

	@Test
	public void testDeleteAccountLifecycleMetricDefinition() throws Exception {
		String id = RandomTestUtil.randomString();
		String replacementAccountLifecycleMetricId =
			RandomTestUtil.randomString();

		_contactsEngineClientImpl.deleteAccountLifecycleMetricDefinition(
			_faroProject, id, replacementAccountLifecycleMetricId);

		Assert.assertEquals(Rels.ACCOUNT_LIFECYCLE_METRIC, _type);
		Assert.assertEquals(id, _uriVariables.get("id"));
		Assert.assertEquals(
			replacementAccountLifecycleMetricId,
			_uriVariables.get("replacementAccountLifecycleMetricId"));
	}

	@Test
	public void testGetAccountLifecycleMetricDefinitions() throws Exception {
		long channelId = RandomTestUtil.randomLong();
		String source = RandomTestUtil.randomString();

		_contactsEngineClientImpl.getAccountLifecycleMetricDefinitions(
			_faroProject, channelId, source);

		Assert.assertEquals(channelId, _uriVariables.get("channelId"));
		Assert.assertEquals(
			StringUtil.toUpperCase(source), _uriVariables.get("source"));

		_contactsEngineClientImpl.getAccountLifecycleMetricDefinitions(
			_faroProject, channelId, null);

		Assert.assertFalse(_uriVariables.containsKey("source"));
	}

	@Test
	public void testGetAccountMetrics() {
		String campaignId = RandomTestUtil.randomString();
		long channelId = RandomTestUtil.randomLong();

		_contactsEngineClientImpl.getAccountMetrics(
			_faroProject, campaignId, channelId);

		Assert.assertEquals(campaignId, _uriVariables.get("campaignId"));

		_contactsEngineClientImpl.getAccountMetrics(
			_faroProject, null, channelId);

		Assert.assertFalse(_uriVariables.containsKey("campaignId"));
	}

	@Test
	public void testGetAccounts() {
		String campaignId = RandomTestUtil.randomString();
		String channelId = RandomTestUtil.randomString();
		int cur = RandomTestUtil.randomInt();
		int delta = RandomTestUtil.randomInt();

		_contactsEngineClientImpl.getAccounts(
			_faroProject, null, campaignId, channelId, null, false, null, null,
			null, null, null, cur, delta, null);

		Assert.assertEquals(campaignId, _uriVariables.get("campaignId"));

		_contactsEngineClientImpl.getAccounts(
			_faroProject, null, null, channelId, null, false, null, null, null,
			null, null, cur, delta, null);

		Assert.assertFalse(_uriVariables.containsKey("campaignId"));
	}

	@Test
	public void testGetCampaignIndividuals() {
		String accountIds = RandomTestUtil.randomString();
		long channelId = RandomTestUtil.randomLong();
		int cur = RandomTestUtil.randomInt();
		int delta = RandomTestUtil.randomInt();
		String id = RandomTestUtil.randomString();

		_contactsEngineClientImpl.getCampaignIndividuals(
			_faroProject, accountIds, channelId, id, null, null, null, null,
			null, cur, delta);

		Assert.assertEquals(accountIds, _uriVariables.get("accountIds"));

		_contactsEngineClientImpl.getCampaignIndividuals(
			_faroProject, null, channelId, id, null, null, null, null, null,
			cur, delta);

		Assert.assertFalse(_uriVariables.containsKey("accountIds"));
	}

	@Test
	public void testGetCampaignNames() {
		Long channelId = RandomTestUtil.randomLong();
		int cur = RandomTestUtil.randomInt();
		int delta = RandomTestUtil.randomInt();
		String query = RandomTestUtil.randomString();

		_contactsEngineClientImpl.getCampaignNames(
			_faroProject, channelId, query, cur, delta);

		Assert.assertEquals(channelId, _uriVariables.get("channelId"));
		Assert.assertEquals(query, _uriVariables.get("keywords"));
		Assert.assertEquals(cur - 1, _uriVariables.get("page"));
		Assert.assertEquals(delta, _uriVariables.get("size"));

		_contactsEngineClientImpl.getCampaignNames(
			_faroProject, channelId, null, cur, delta);

		Assert.assertFalse(_uriVariables.containsKey("keywords"));
	}

	@Test
	public void testGetConnector() {
		String providerType = RandomTestUtil.randomString();

		_contactsEngineClientImpl.getConnector(_faroProject, providerType);

		Assert.assertEquals(providerType, _uriVariables.get("providerType"));

		_contactsEngineClientImpl.getConnector(
			_faroProject, StarredAccountsProvider.TYPE);

		Assert.assertEquals(
			"IMPORTED_ACCOUNTS", _uriVariables.get("providerType"));
	}

	@Test
	public void testGetConnectorInputOptions() {

		// With a data source

		List<Map<String, Object>> connectorInputOptions = List.of(
			HashMapBuilder.<String, Object>put(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()
			).build());
		long dataSourceId = RandomTestUtil.randomLong();
		String inputKey = RandomTestUtil.randomString();
		Map<String, String> inputs = HashMapBuilder.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		).build();
		String providerType = RandomTestUtil.randomString();

		_response = HashMapBuilder.put(
			"connectorInputOptions", connectorInputOptions
		).build();

		Assert.assertSame(
			connectorInputOptions,
			_contactsEngineClientImpl.getConnectorInputOptions(
				_faroProject, String.valueOf(dataSourceId), inputKey, inputs,
				providerType));
		Assert.assertEquals(
			HashMapBuilder.<String, Object>put(
				"dataSourceId", dataSourceId
			).put(
				"inputValues", inputs
			).build(),
			_object);
		Assert.assertEquals(Rels.CONNECTOR_INPUT_OPTIONS, _type);
		Assert.assertEquals(inputKey, _uriVariables.get("inputKey"));
		Assert.assertEquals(providerType, _uriVariables.get("providerType"));

		// Without a data source

		_contactsEngineClientImpl.getConnectorInputOptions(
			_faroProject, null, inputKey, inputs, providerType);

		Map<?, ?> map = (Map<?, ?>)_object;

		Assert.assertNull(map.get("dataSourceId"));
		Assert.assertEquals(inputs, map.get("inputValues"));
	}

	@Test
	public void testGetDataSources() {
		String providerType = RandomTestUtil.randomString();

		_contactsEngineClientImpl.getDataSources(
			_faroProject, null, null, null, providerType, null, 0, 0, null);

		String filterString = (String)_uriVariables.get("filter");

		Assert.assertTrue(filterString.contains(providerType));

		_contactsEngineClientImpl.getDataSources(
			_faroProject, null, null, null, StarredAccountsProvider.TYPE, null,
			0, 0, null);

		filterString = (String)_uriVariables.get("filter");

		Assert.assertTrue(filterString.contains("'IMPORTED_ACCOUNTS'"));
	}

	@Test
	public void testGetFieldNamesList() {
		Map<String, String> liferayFieldNames =
			FieldMappingConstants.getLiferayFieldNames();

		List<String> labels = new ArrayList<>(liferayFieldNames.keySet());

		String fieldName = RandomTestUtil.randomString();

		_fieldNamesList = Arrays.asList(
			new ArrayList<>(Collections.singletonList(fieldName)),
			new ArrayList<>(
				Arrays.asList(fieldName, liferayFieldNames.get(labels.get(1)))),
			new ArrayList<>(Collections.singletonList(fieldName)));

		Assert.assertEquals(
			Arrays.asList(
				Arrays.asList(liferayFieldNames.get(labels.get(0)), fieldName),
				Arrays.asList(fieldName, liferayFieldNames.get(labels.get(1))),
				Collections.singletonList(fieldName)),
			_contactsEngineClientImpl.getFieldNamesList(
				Mockito.mock(FaroProject.class),
				Arrays.asList(
					labels.get(0), labels.get(1),
					RandomTestUtil.randomString()),
				FieldMappingConstants.OWNER_TYPE_INDIVIDUAL,
				Arrays.asList(
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString())));
	}

	@Test
	public void testGetIndividualIndividualSegmentsWithChannelId() {
		long channelId = RandomTestUtil.randomLong();

		_contactsEngineClientImpl.getIndividualIndividualSegments(
			_faroProject, String.valueOf(channelId),
			RandomTestUtil.randomString(), null, null,
			RandomTestUtil.randomInt(), RandomTestUtil.randomInt(), null);

		String filterString = GetterUtil.getString(_uriVariables.get("filter"));

		Assert.assertFalse(filterString.contains(" ne "));
		Assert.assertTrue(filterString.contains("channelId eq " + channelId));
	}

	@Test
	public void testGetIndividualIndividualSegmentsWithExcludedChannelIds() {
		long channelId1 = RandomTestUtil.randomLong();
		long channelId2 = RandomTestUtil.randomLong();

		_contactsEngineClientImpl.getIndividualIndividualSegments(
			_faroProject, null,
			List.of(String.valueOf(channelId1), String.valueOf(channelId2)),
			RandomTestUtil.randomString(), null, null,
			RandomTestUtil.randomInt(), RandomTestUtil.randomInt(), null);

		String filterString = GetterUtil.getString(_uriVariables.get("filter"));

		Assert.assertTrue(filterString.contains("channelId ne " + channelId1));
		Assert.assertTrue(filterString.contains("channelId ne " + channelId2));
	}

	@Test
	public void testGetIndividuals() {
		String campaignId = RandomTestUtil.randomString();
		String channelId = RandomTestUtil.randomString();
		List<String> countries = Arrays.asList(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());
		int cur = RandomTestUtil.randomInt();
		int delta = RandomTestUtil.randomInt();

		_contactsEngineClientImpl.getIndividuals(
			_faroProject, null, null, null, campaignId, channelId, countries,
			null, null, null, false, null, null, null, null, null, null, null,
			null, cur, delta, null);

		Assert.assertEquals(campaignId, _uriVariables.get("campaignId"));
		Assert.assertEquals(countries, _uriVariables.get("countries"));

		_contactsEngineClientImpl.getIndividuals(
			_faroProject, null, null, null, null, channelId, null, null, null,
			null, false, null, null, null, null, null, null, null, null, cur,
			delta, null);

		Assert.assertFalse(_uriVariables.containsKey("campaignId"));
		Assert.assertFalse(_uriVariables.containsKey("countries"));
	}

	@Test
	public void testGetProviderTypes() {
		String providerType = RandomTestUtil.randomString();

		_providerTypes = Arrays.asList(
			StarredAccountsProvider.TYPE_ENGINE, providerType);

		Assert.assertEquals(
			Arrays.asList(StarredAccountsProvider.TYPE, providerType),
			_contactsEngineClientImpl.getProviderTypes(_faroProject));
	}

	@Test
	public void testPatchAccountLifecycle() {
		List<AccountLifecycleMetricDefinition>
			accountLifecycleMetricDefinitions = Collections.singletonList(
				new AccountLifecycleMetricDefinition());
		Boolean defaultAccountLifecycle = RandomTestUtil.randomBoolean();
		String id = RandomTestUtil.randomString();
		long userId = RandomTestUtil.randomLong();

		_contactsEngineClientImpl.patchAccountLifecycle(
			_faroProject, id, accountLifecycleMetricDefinitions,
			defaultAccountLifecycle, userId);

		AccountLifecycle accountLifecycle = (AccountLifecycle)_object;

		Assert.assertSame(
			accountLifecycleMetricDefinitions,
			accountLifecycle.getAccountLifecycleMetricDefinitions());
		Assert.assertEquals(
			String.valueOf(userId), accountLifecycle.getAuthorId());
		Assert.assertEquals(_AUTHOR_NAME, accountLifecycle.getAuthorName());
		Assert.assertEquals(
			defaultAccountLifecycle,
			accountLifecycle.isDefaultAccountLifecycle());

		Assert.assertEquals(Rels.ACCOUNT_LIFECYCLE, _type);
		Assert.assertEquals(id, _uriVariables.get("id"));
	}

	@Test
	public void testRetryDataSourceMarketoActivitiesImport() {
		String id = RandomTestUtil.randomString();

		_contactsEngineClientImpl.retryDataSourceMarketoActivitiesImport(
			_faroProject, id);

		Assert.assertEquals(id, _uriVariables.get("id"));

		Assert.assertEquals(
			Rels.DATA_SOURCE_MARKETO_ACTIVITIES_IMPORT_RETRY, _type);
	}

	@Test
	public void testUpdateAccountLifecycleMetricDefinition() {
		AccountLifecycleMetricDefinition accountLifecycleMetricDefinition =
			new AccountLifecycleMetricDefinition();

		String id = RandomTestUtil.randomString();

		accountLifecycleMetricDefinition.setId(id);

		long userId = RandomTestUtil.randomLong();

		Assert.assertSame(
			accountLifecycleMetricDefinition,
			_contactsEngineClientImpl.updateAccountLifecycleMetricDefinition(
				_faroProject, accountLifecycleMetricDefinition, userId));

		Assert.assertEquals(
			String.valueOf(userId),
			accountLifecycleMetricDefinition.getAuthorId());

		Assert.assertEquals(
			_AUTHOR_NAME, accountLifecycleMetricDefinition.getAuthorName());
		Assert.assertEquals(Rels.ACCOUNT_LIFECYCLE_METRIC, _type);
		Assert.assertEquals(id, _uriVariables.get("id"));
	}

	private static final String _AUTHOR_NAME = RandomTestUtil.randomString();

	private final ContactsEngineClientImpl _contactsEngineClientImpl =
		new ContactsEngineClientImpl() {

			@Override
			protected <T> List<T> bulk(
				FaroProject faroProject, String type, HttpMethod httpMethod,
				TypeReference<T> typeReference,
				List<Map<String, Object>> uriVariablesList) {

				return (List<T>)_fieldNamesList;
			}

			@Override
			protected void delete(
				FaroProject faroProject, String type,
				Map<String, Object> uriVariables) {

				_type = type;
				_uriVariables = uriVariables;
			}

			@Override
			protected <T> T get(
				FaroProject faroProject, String type,
				ParameterizedTypeReference<T> parameterizedTypeReference,
				Map<String, Object> uriVariables) {

				_uriVariables = uriVariables;

				if (type.equals(Rels.DATA_SOURCES_PROVIDER_TYPES)) {
					return (T)_providerTypes;
				}

				Type responseType = parameterizedTypeReference.getType();

				String typeName = responseType.getTypeName();

				if (typeName.contains("PagedModel")) {
					return (T)Mockito.mock(EntityModelPagedModel.class);
				}

				return null;
			}

			@Override
			protected Author getAuthor(long userId) {
				Author author = new Author();

				author.setId(String.valueOf(userId));
				author.setName(_AUTHOR_NAME);

				return author;
			}

			@Override
			protected <T> T patch(
				FaroProject faroProject, String type, String id, Object object,
				Class<T> responseType) {

				_object = object;
				_type = type;
				_uriVariables = getUriVariables(faroProject, id);

				return null;
			}

			@Override
			protected <T> T post(
				FaroProject faroProject, String type, Object object,
				Class<T> responseType, Map<String, Object> uriVariables) {

				_object = object;
				_type = type;
				_uriVariables = uriVariables;

				return (T)object;
			}

			@Override
			protected <T> T post(
				FaroProject faroProject, String type, Object object,
				ParameterizedTypeReference<T> parameterizedTypeReference,
				Map<String, Object> uriVariables) {

				_object = object;
				_type = type;
				_uriVariables = uriVariables;

				return (T)_response;
			}

			@Override
			protected <T> T put(
				FaroProject faroProject, String type, Object object,
				Class<T> responseType, Map<String, Object> uriVariables) {

				_object = object;
				_type = type;
				_uriVariables = uriVariables;

				return (T)object;
			}

		};

	private final FaroProject _faroProject = Mockito.mock(FaroProject.class);
	private List<List<String>> _fieldNamesList;
	private Object _object;
	private List<String> _providerTypes;
	private Object _response;
	private String _type;
	private Map<String, Object> _uriVariables;

}