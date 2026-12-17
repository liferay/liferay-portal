/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.data.set.internal.serializer;

import com.liferay.client.extension.type.FDSCellRendererCET;
import com.liferay.client.extension.type.FDSFilterCET;
import com.liferay.client.extension.type.FDSVisualizationModeCET;
import com.liferay.client.extension.type.manager.CETManager;
import com.liferay.frontend.data.set.FDSEntryItemImportPolicy;
import com.liferay.frontend.data.set.action.FDSBulkActions;
import com.liferay.frontend.data.set.action.FDSCreationMenu;
import com.liferay.frontend.data.set.action.FDSItemsActions;
import com.liferay.frontend.data.set.action.util.FDSActionUtil;
import com.liferay.frontend.data.set.constants.FDSEntityFieldTypes;
import com.liferay.frontend.data.set.internal.url.FDSAPIURLResolverRegistryImpl;
import com.liferay.frontend.data.set.model.FDSActionDropdownItem;
import com.liferay.frontend.data.set.model.FDSActionDropdownItemBuilder;
import com.liferay.frontend.data.set.model.FDSActionDropdownItemList;
import com.liferay.frontend.data.set.model.FDSSortItem;
import com.liferay.frontend.data.set.url.FDSAPIURLResolver;
import com.liferay.frontend.data.set.url.FDSAPIURLResolverRegistry;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenu;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.CreationMenuBuilder;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItem;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItemBuilder;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItemListBuilder;
import com.liferay.object.rest.dto.v1_0.ObjectEntry;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerCustomizerFactory;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONSerializer;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.net.URLDecoder;

import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.function.Predicate;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.osgi.framework.ServiceRegistration;

import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

/**
 * @author Daniel Sanz
 */
public class CustomFDSSerializerTest extends BaseFDSSerializerTestCase {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		super.setUp();

		_resetFDSSerializer();
	}

	@Test
	public void testSerializeAPIURL() {

		// Nested fields: creator.name

		ServiceTrackerMap
			<String,
			 ServiceTrackerCustomizerFactory.ServiceWrapper<FDSAPIURLResolver>>
				serviceTrackerMap = ServiceTrackerMapFactory.openSingleValueMap(
					bundleContext, FDSAPIURLResolver.class,
					"fds.rest.application.key",
					ServiceTrackerCustomizerFactory.
						<FDSAPIURLResolver>serviceWrapper(bundleContext));

		FDSAPIURLResolverRegistry fdsAPIURLResolverRegistry =
			new FDSAPIURLResolverRegistryImpl(serviceTrackerMap);

		_resetFDSSerializer(fdsAPIURLResolverRegistry);

		_mockSerializeAPIURL(FDS_NAMES[0], new String[] {"creator.name"});

		String path = "/o" + REST_APPLICATION + REST_ENDPOINT;

		Assert.assertEquals(
			path + "?nestedFields=creator",
			_customFDSSerializer.serializeAPIURL(
				FDS_NAMES[0], httpServletRequest));

		_resetFDSSerializer(fdsAPIURLResolverRegistry);

		// Nested fields: creator.name and status.id

		_mockSerializeAPIURL(
			FDS_NAMES[0], new String[] {"creator.name", "status.id"});

		String url = _customFDSSerializer.serializeAPIURL(
			FDS_NAMES[0], httpServletRequest);

		Assert.assertTrue(url.startsWith(path + "?"));

		Map<String, String> parameterMap = _getParameterMap(url);

		String nestedFields = parameterMap.get("nestedFields");

		Assert.assertTrue(nestedFields.contains("creator"));
		Assert.assertTrue(nestedFields.contains("status"));
		Assert.assertTrue(nestedFields.split(",").length == 2);

		_resetFDSSerializer(fdsAPIURLResolverRegistry);

		// Nested fields depth

		_mockSerializeAPIURL(
			FDS_NAMES[0],
			new String[] {
				"creator.name", "status.id", "relation.creator.name"
			});

		url = _customFDSSerializer.serializeAPIURL(
			FDS_NAMES[0], httpServletRequest);

		Assert.assertTrue(url.startsWith(path + "?"));

		parameterMap = _getParameterMap(url);

		nestedFields = parameterMap.get("nestedFields");

		Assert.assertTrue(nestedFields.contains("creator"));
		Assert.assertTrue(nestedFields.contains("relation"));
		Assert.assertTrue(nestedFields.contains("status"));
		Assert.assertTrue(nestedFields.split(",").length == 3);

		String nestedFieldsDepth = parameterMap.get("nestedFieldsDepth");

		Assert.assertTrue(nestedFieldsDepth.equals("2"));

		_resetFDSSerializer(fdsAPIURLResolverRegistry);

		// No parameters

		_mockSerializeAPIURL(FDS_NAMES[0], null);

		Assert.assertEquals(
			path,
			_customFDSSerializer.serializeAPIURL(
				FDS_NAMES[0], httpServletRequest));

		serviceTrackerMap.close();
	}

	@Test
	public void testSerializeAdditionalAPIURLParameters() throws Exception {

		// No parameters

		ServiceTrackerMap
			<String,
			 ServiceTrackerCustomizerFactory.ServiceWrapper<FDSAPIURLResolver>>
				serviceTrackerMap = ServiceTrackerMapFactory.openSingleValueMap(
					bundleContext, FDSAPIURLResolver.class,
					"fds.rest.application.key",
					ServiceTrackerCustomizerFactory.
						<FDSAPIURLResolver>serviceWrapper(bundleContext));

		FDSAPIURLResolverRegistry fdsAPIURLResolverRegistry =
			new FDSAPIURLResolverRegistryImpl(serviceTrackerMap);

		_resetFDSSerializer(fdsAPIURLResolverRegistry);

		_mockSerializeAdditionalAPIURLParameters(FDS_NAMES[0], "");

		Assert.assertNull(
			_customFDSSerializer.serializeAdditionalAPIURLParameters(
				FDS_NAMES[0], httpServletRequest));

		// Parameters

		_resetFDSSerializer(fdsAPIURLResolverRegistry);

		_mockSerializeAdditionalAPIURLParameters(
			FDS_NAMES[0], API_URL_PARAMETERS);

		Assert.assertEquals(
			API_URL_PARAMETERS,
			_customFDSSerializer.serializeAdditionalAPIURLParameters(
				FDS_NAMES[0], httpServletRequest));
	}

	@Test
	public void testSerializeBulkActions() throws Exception {
		Mockito.when(
			_customFDSSerializer.serializeBulkActions(
				FDS_NAMES[0], httpServletRequest)
		).thenCallRealMethod();

		Assert.assertEquals(
			Collections.emptyList(),
			_customFDSSerializer.serializeBulkActions(
				FDS_NAMES[0], httpServletRequest));

		List<FDSActionDropdownItem> fdsActionDropdownItems = ListUtil.fromArray(
			new FDSActionDropdownItem(
				null, ICONS[0], IDS[0], LABELS[0],
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString()));

		ServiceRegistration<FDSBulkActions> serviceRegistration =
			registerFDSBulkActions(fdsActionDropdownItems, FDS_NAMES[0]);

		Assert.assertEquals(
			fdsActionDropdownItems,
			_customFDSSerializer.serializeBulkActions(
				FDS_NAMES[0], httpServletRequest));

		serviceRegistration.unregister();
	}

	@Test
	public void testSerializeCreationMenu() throws Exception {

		// Different creation menu

		_mockSerializeCreationMenu(
			FDS_NAMES[0], new String[] {TITLES[0], TITLES[1]});
		_mockSerializeCreationMenu(FDS_NAMES[1], new String[] {TITLES[2]});

		CreationMenu creationMenu1 = _customFDSSerializer.serializeCreationMenu(
			FDS_NAMES[0], httpServletRequest);

		Assert.assertEquals(2, _getPrimaryItemsSize(creationMenu1));
		Assert.assertFalse(_containsTitle(creationMenu1, TITLES[2]));
		Assert.assertTrue(_containsTitle(creationMenu1, TITLES[0]));
		Assert.assertTrue(_containsTitle(creationMenu1, TITLES[1]));

		CreationMenu creationMenu2 = _customFDSSerializer.serializeCreationMenu(
			FDS_NAMES[1], httpServletRequest);

		Assert.assertEquals(1, _getPrimaryItemsSize(creationMenu2));
		Assert.assertFalse(_containsTitle(creationMenu2, TITLES[0]));
		Assert.assertFalse(_containsTitle(creationMenu2, TITLES[1]));
		Assert.assertTrue(_containsTitle(creationMenu2, TITLES[2]));

		_resetFDSSerializer();

		// No creation menu

		_mockSerializeCreationMenu(FDS_NAMES[0], null);

		Assert.assertTrue(
			_customFDSSerializer.serializeCreationMenu(
				FDS_NAMES[0], httpServletRequest
			).isEmpty());

		_resetFDSSerializer();

		// Proxied nested creation menu

		DropdownItem dropdownItem = DropdownItemBuilder.putData(
			"id", IDS[0]
		).setDropdownItems(
			DropdownItemListBuilder.add(
				DropdownItemBuilder.putData(
					"id", IDS[1]
				).setLabel(
					LABELS[1]
				).build()
			).build()
		).setLabel(
			LABELS[0]
		).setType(
			"contextual"
		).build();

		ServiceRegistration<FDSCreationMenu> serviceRegistration =
			registerFDSCreationMenu(
				CreationMenuBuilder.addPrimaryDropdownItem(
					dropdownItem
				).build(),
				FDS_NAMES[0]);

		for (FDSEntryItemImportPolicy fdsEntryItemImportPolicy :
				new FDSEntryItemImportPolicy[] {
					FDSEntryItemImportPolicy.GROUP_PROXY,
					FDSEntryItemImportPolicy.ITEM_PROXY
				}) {

			_resetFDSSerializer();

			_mockSerializeCreationMenu(
				FDSActionUtil.getFDSCreationActionExternalReferenceCode(
					FDS_NAMES[0], IDS[0]),
				fdsEntryItemImportPolicy, FDS_NAMES[0]);

			CreationMenu creationMenu =
				_customFDSSerializer.serializeCreationMenu(
					FDS_NAMES[0], httpServletRequest);

			Assert.assertEquals(
				Collections.singletonList(dropdownItem),
				creationMenu.get("primaryItems"));
		}

		serviceRegistration.unregister();

		_resetFDSSerializer();

		// Shared creation menu

		_mockSerializeCreationMenu(FDS_NAMES[0], TITLES);
		_mockSerializeCreationMenu(FDS_NAMES[1], TITLES);

		JSONSerializer jsonSerializer = JSONFactoryUtil.createJSONSerializer();

		JSONAssert.assertEquals(
			jsonSerializer.serializeDeep(
				_customFDSSerializer.serializeCreationMenu(
					FDS_NAMES[0], httpServletRequest)
			).toString(),
			jsonSerializer.serializeDeep(
				_customFDSSerializer.serializeCreationMenu(
					FDS_NAMES[1], httpServletRequest)
			).toString(),
			JSONCompareMode.STRICT);

		Assert.assertEquals(
			TITLES.length,
			_getPrimaryItemsSize(
				_customFDSSerializer.serializeCreationMenu(
					FDS_NAMES[1], httpServletRequest)));
	}

	@Test
	public void testSerializeFilters() throws Exception {

		// Client extension filter

		CETManager cetManager = Mockito.mock(CETManager.class);

		String cetExternalReferenceCode = RandomTestUtil.randomString();

		Mockito.when(
			cetManager.getCET(
				Mockito.anyLong(), Mockito.eq(cetExternalReferenceCode))
		).thenAnswer(
			invocation -> new FDSFilterCET() {

				@Override
				public String getBaseURL() {
					return "";
				}

				@Override
				public long getCompanyId() {
					return invocation.getArgument(0, long.class);
				}

				@Override
				public Date getCreateDate() {
					return null;
				}

				@Override
				public String getDescription() {
					return "";
				}

				@Override
				public String getEditJSP() {
					return "";
				}

				@Override
				public String getExternalReferenceCode() {
					return cetExternalReferenceCode;
				}

				@Override
				public Date getModifiedDate() {
					return null;
				}

				@Override
				public String getName() {
					return "";
				}

				@Override
				public String getName(Locale locale) {
					return "";
				}

				@Override
				public Properties getProperties() {
					return null;
				}

				@Override
				public String getSourceCodeURL() {
					return "";
				}

				@Override
				public int getStatus() {
					return 0;
				}

				@Override
				public String getType() {
					return "";
				}

				@Override
				public String getTypeSettings() {
					return "";
				}

				@Override
				public String getURL() {
					return "/o/" + cetExternalReferenceCode + "/index.js";
				}

				@Override
				public boolean hasProperties() {
					return false;
				}

				@Override
				public boolean isReadOnly() {
					return false;
				}

			}
		);

		ReflectionTestUtil.setFieldValue(
			_customFDSSerializer, "_cetManager", cetManager);

		_mockSerializeFilters(
			FDS_NAMES[0],
			HashMapBuilder.<String, Object>put(
				"clientExtensionEntryERC", cetExternalReferenceCode
			).put(
				"fieldName", FIELD_NAMES[0]
			).put(
				"label", LABELS[0]
			).build());

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put(
					"clientExtensionFilterURL",
					"/o/" + cetExternalReferenceCode + "/index.js"
				).put(
					"entityFieldType", FDSEntityFieldTypes.STRING
				).put(
					"id", FIELD_NAMES[0]
				).put(
					"label", LABELS[0]
				).put(
					"type", "clientExtension"
				)
			).toString(),
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Date range filter

		_mockSerializeFilters(
			FDS_NAMES[0],
			HashMapBuilder.<String, Object>put(
				"fieldName", FIELD_NAMES[0]
			).put(
				"from", "2000-12-31T00:00:00.000Z"
			).put(
				"label", LABELS[0]
			).put(
				"to", "2025-10-03T00:00:00.000Z"
			).put(
				"type", FDSEntityFieldTypes.DATE
			).build());

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put(
					"active", true
				).put(
					"entityFieldType", FDSEntityFieldTypes.DATE
				).put(
					"id", FIELD_NAMES[0]
				).put(
					"label", LABELS[0]
				).put(
					"preloadedData",
					JSONUtil.put(
						"from",
						JSONUtil.put(
							"day", 31
						).put(
							"month", 12
						).put(
							"year", 2000
						)
					).put(
						"to",
						JSONUtil.put(
							"day", 3
						).put(
							"month", 10
						).put(
							"year", 2025
						)
					)
				).put(
					"type", "dateRange"
				)
			).toString(),
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Date time range filter

		_mockSerializeFilters(
			FDS_NAMES[0],
			HashMapBuilder.<String, Object>put(
				"fieldName", FIELD_NAMES[0]
			).put(
				"from", "2000-12-31T09:15:00.000Z"
			).put(
				"label", LABELS[0]
			).put(
				"to", "2025-10-03T18:33:56.000Z"
			).put(
				"type", FDSEntityFieldTypes.DATE_TIME
			).build());

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put(
					"active", true
				).put(
					"entityFieldType", FDSEntityFieldTypes.DATE_TIME
				).put(
					"id", FIELD_NAMES[0]
				).put(
					"label", LABELS[0]
				).put(
					"preloadedData",
					JSONUtil.put(
						"from",
						JSONUtil.put(
							"day", 31
						).put(
							"hour", 9
						).put(
							"minute", 15
						).put(
							"month", 12
						).put(
							"second", 0
						).put(
							"year", 2000
						)
					).put(
						"to",
						JSONUtil.put(
							"day", 3
						).put(
							"hour", 18
						).put(
							"minute", 33
						).put(
							"month", 10
						).put(
							"second", 56
						).put(
							"year", 2025
						)
					)
				).put(
					"type", "dateTimeRange"
				)
			).toString(),
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Different filters

		_mockSerializeFilters(
			FDS_NAMES[0],
			HashMapBuilder.<String, Object>put(
				"fieldName", FIELD_NAMES[0]
			).put(
				"from", "2000-12-31T00:00:00.000Z"
			).put(
				"label", LABELS[0]
			).put(
				"type", FDSEntityFieldTypes.DATE
			).build());
		_mockSerializeFilters(
			FDS_NAMES[1],
			HashMapBuilder.<String, Object>put(
				"fieldName", FIELD_NAMES[1]
			).put(
				"label", LABELS[1]
			).put(
				"to", "2025-10-03T00:00:00.000Z"
			).put(
				"type", FDSEntityFieldTypes.DATE
			).build());

		JSONAssert.assertNotEquals(
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[1], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// No filter

		_mockSerializeFilters(FDS_NAMES[0], null);

		JSONAssert.assertEquals(
			"[]",
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Shared filter

		Map<String, Object> filterProperties =
			HashMapBuilder.<String, Object>put(
				"fieldName", FIELD_NAMES[0]
			).put(
				"from", "2000-12-31T00:00:00.000Z"
			).put(
				"label", LABELS[0]
			).put(
				"to", "2025-10-03T00:00:00.000Z"
			).put(
				"type", FDSEntityFieldTypes.DATE
			).build();

		_mockSerializeFilters(FDS_NAMES[0], filterProperties);
		_mockSerializeFilters(FDS_NAMES[1], filterProperties);

		JSONAssert.assertEquals(
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[1], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Selection filter

		_mockSerializeFilters(
			FDS_NAMES[0],
			HashMapBuilder.<String, Object>put(
				"autocompleteEnabled", true
			).put(
				"entityFieldType", FDSEntityFieldTypes.STRING
			).put(
				"fieldName", FIELD_NAMES[0]
			).put(
				"include", true
			).put(
				"itemKey", ITEM_KEY
			).put(
				"itemLabel", LABELS[0]
			).put(
				"label", LABELS[1]
			).put(
				"multiple", true
			).put(
				"preselectedValues",
				JSONUtil.put(
					JSONUtil.put(
						"label", LABELS[2]
					).put(
						"value", IDS[2]
					)
				).toString()
			).put(
				"restApplication", "/analytics-settings-rest/v1.0"
			).put(
				"restEndpoint", "/v1.0/channels"
			).put(
				"restSchema", "Channel"
			).put(
				"source", "/o/analytics-settings-rest/v1.0/channels"
			).put(
				"sourceType", "API_REST_APPLICATION"
			).build());

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put(
					"apiURL", "/o/analytics-settings-rest/v1.0/channels"
				).put(
					"autocompleteEnabled", true
				).put(
					"entityFieldType", FDSEntityFieldTypes.STRING
				).put(
					"id", FIELD_NAMES[0]
				).put(
					"itemKey", ITEM_KEY
				).put(
					"itemLabel", LABELS[0]
				).put(
					"label", LABELS[1]
				).put(
					"multiple", true
				).put(
					"preloadedData",
					JSONUtil.put(
						"exclude", false
					).put(
						"selectedItems",
						JSONUtil.putAll(
							JSONUtil.put(
								"label", LABELS[2]
							).put(
								"value", IDS[2]
							))
					)
				).put(
					"type", "selection"
				)
			).toString(),
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Selection filter from an item proxy

		String apiURL = RandomTestUtil.randomString();
		String externalReferenceCode = RandomTestUtil.randomString();
		SystemFDSSerializer systemFDSSerializer = Mockito.mock(
			SystemFDSSerializer.class);
		JSONObject tokenResolutionsJSONObject = JSONUtil.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		Mockito.when(
			systemFDSSerializer.serializeFilters(
				Mockito.eq(FDS_NAMES[1]), Mockito.eq(httpServletRequest),
				Mockito.argThat(
					selectionFilterTokenResolutionsJSONObject ->
						JSONUtil.equals(
							selectionFilterTokenResolutionsJSONObject,
							JSONUtil.put(
								FIELD_NAMES[0], tokenResolutionsJSONObject))))
		).thenReturn(
			JSONUtil.putAll(
				JSONUtil.put(
					"apiURL", apiURL
				).put(
					"id", FIELD_NAMES[0]
				))
		);

		ReflectionTestUtil.setFieldValue(
			_customFDSSerializer, "_systemFDSSerializer", systemFDSSerializer);

		_mockSerializeFilters(
			externalReferenceCode, FDS_NAMES[0],
			HashMapBuilder.<String, Object>put(
				"fieldName", FIELD_NAMES[0]
			).put(
				"r_dataSetToDataSetSelectionFilters_l_dataSetERC", FDS_NAMES[1]
			).put(
				"sourceType", "ITEM_PROXY"
			).build());

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put("apiURL", apiURL)
			).toString(),
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest,
				JSONUtil.put(externalReferenceCode, tokenResolutionsJSONObject)
			).toString(),
			JSONCompareMode.LENIENT);

		_resetFDSSerializer();

		// Selection filter with a source

		_mockSerializeFilters(
			FDS_NAMES[0],
			HashMapBuilder.<String, Object>put(
				"fieldName", FIELD_NAMES[0]
			).put(
				"preselectedValues", "[]"
			).put(
				"source", "/o/app/items"
			).put(
				"sourceType", "API_REST_APPLICATION"
			).build());

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put("apiURL", "/o/app/items")
			).toString(),
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.LENIENT);

		_resetFDSSerializer();

		// Selection filter with a source with tokens

		_mockSerializeFilters(
			FDS_NAMES[0],
			HashMapBuilder.<String, Object>put(
				"fieldName", FIELD_NAMES[0]
			).put(
				"preselectedValues", "[]"
			).put(
				"source", "/o/app/items/{itemId}"
			).put(
				"sourceType", "API_REST_APPLICATION"
			).build());

		JSONAssert.assertEquals(
			"[]",
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Selection filter with an endpoint with tokens

		_mockSerializeFilters(
			externalReferenceCode, FDS_NAMES[0],
			HashMapBuilder.<String, Object>put(
				"fieldName", FIELD_NAMES[0]
			).put(
				"preselectedValues", "[]"
			).put(
				"restApplication", REST_APPLICATION
			).put(
				"restEndpoint", "/scopes/{scopeKey}/items/{itemId}"
			).put(
				"restSchema", REST_SCHEMA
			).put(
				"sourceType", "API_REST_APPLICATION"
			).build());

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put(
					"apiURL",
					StringBundler.concat(
						"/o", REST_APPLICATION, "/scopes/", SCOPE_GROUP_ID,
						"/items/42"))
			).toString(),
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest,
				JSONUtil.put(
					externalReferenceCode, JSONUtil.put("itemId", "42"))
			).toString(),
			JSONCompareMode.LENIENT);
		JSONAssert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put(
					"apiURL", "/o" + REST_APPLICATION + "/scopes//items/42")
			).toString(),
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest,
				JSONUtil.put(
					externalReferenceCode,
					JSONUtil.put(
						"itemId", "42"
					).put(
						"scopeKey", StringPool.BLANK
					))
			).toString(),
			JSONCompareMode.LENIENT);
		JSONAssert.assertEquals(
			"[]",
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest,
				JSONUtil.put(
					externalReferenceCode,
					JSONUtil.put(
						"itemId", RandomTestUtil.randomString()
					).put(
						"scopeKey", JSONFactoryUtil.createJSONObject()
					))
			).toString(),
			JSONCompareMode.STRICT);
		JSONAssert.assertEquals(
			"[]",
			_customFDSSerializer.serializeFilters(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);
	}

	@Test
	public void testSerializeHideManagementBarInEmptyState() throws Exception {
		_mockSerializeHideManagementBarInEmptyState(FDS_NAMES[0], false);
		_mockSerializeHideManagementBarInEmptyState(FDS_NAMES[1], true);

		Assert.assertNotEquals(
			_customFDSSerializer.serializeHideManagementBarInEmptyState(
				FDS_NAMES[0], httpServletRequest),
			_customFDSSerializer.serializeHideManagementBarInEmptyState(
				FDS_NAMES[1], httpServletRequest));
		Assert.assertFalse(
			_customFDSSerializer.serializeHideManagementBarInEmptyState(
				FDS_NAMES[0], httpServletRequest));
		Assert.assertTrue(
			_customFDSSerializer.serializeHideManagementBarInEmptyState(
				FDS_NAMES[1], httpServletRequest));

		_resetFDSSerializer();
	}

	@Test
	public void testSerializeItemsActions() throws Exception {

		// Different items actions

		_mockSerializeItemsActions(
			FDS_NAMES[0], new String[] {LABELS[0], LABELS[1]});
		_mockSerializeItemsActions(FDS_NAMES[1], new String[] {LABELS[2]});

		List<FDSActionDropdownItem> fdsActionDropdownItems1 =
			_customFDSSerializer.serializeItemsActions(
				FDS_NAMES[0], httpServletRequest);

		Assert.assertFalse(_containsLabel(fdsActionDropdownItems1, LABELS[2]));
		Assert.assertTrue(_containsLabel(fdsActionDropdownItems1, LABELS[0]));
		Assert.assertTrue(_containsLabel(fdsActionDropdownItems1, LABELS[1]));
		Assert.assertTrue(fdsActionDropdownItems1.size() == 2);

		List<FDSActionDropdownItem> fdsActionDropdownItems2 =
			_customFDSSerializer.serializeItemsActions(
				FDS_NAMES[1], httpServletRequest);

		Assert.assertFalse(_containsLabel(fdsActionDropdownItems2, LABELS[1]));
		Assert.assertFalse(_containsLabel(fdsActionDropdownItems2, LABELS[0]));
		Assert.assertTrue(_containsLabel(fdsActionDropdownItems2, LABELS[2]));
		Assert.assertTrue(fdsActionDropdownItems2.size() == 1);

		_resetFDSSerializer();

		// No items actions

		_mockSerializeItemsActions(FDS_NAMES[0], null);

		Assert.assertTrue(
			_customFDSSerializer.serializeItemsActions(
				FDS_NAMES[0], httpServletRequest
			).isEmpty());

		_resetFDSSerializer();

		// Proxied nested items actions

		FDSActionDropdownItem fdsActionDropdownItem =
			FDSActionDropdownItemBuilder.setFDSActionDropdownItems(
				FDSActionDropdownItemList.of(
					FDSActionDropdownItemBuilder.setLabel(
						LABELS[1]
					).build(
						IDS[1]
					))
			).setLabel(
				LABELS[0]
			).setType(
				"group"
			).build(
				IDS[0]
			);

		ServiceRegistration<FDSItemsActions> serviceRegistration =
			registerFDSItemsActions(
				Collections.singletonList(fdsActionDropdownItem), FDS_NAMES[0]);

		for (FDSEntryItemImportPolicy fdsEntryItemImportPolicy :
				new FDSEntryItemImportPolicy[] {
					FDSEntryItemImportPolicy.GROUP_PROXY,
					FDSEntryItemImportPolicy.ITEM_PROXY
				}) {

			_resetFDSSerializer();

			_mockSerializeItemsActions(
				FDSActionUtil.getFDSItemActionExternalReferenceCode(
					FDS_NAMES[0], IDS[0]),
				fdsEntryItemImportPolicy, FDS_NAMES[0]);

			Assert.assertEquals(
				Collections.singletonList(fdsActionDropdownItem),
				_customFDSSerializer.serializeItemsActions(
					FDS_NAMES[0], httpServletRequest));
		}

		serviceRegistration.unregister();

		_resetFDSSerializer();

		// Shared items actions

		_mockSerializeItemsActions(FDS_NAMES[0], LABELS);
		_mockSerializeItemsActions(FDS_NAMES[1], LABELS);

		JSONSerializer jsonSerializer = JSONFactoryUtil.createJSONSerializer();

		JSONAssert.assertEquals(
			jsonSerializer.serializeDeep(
				_customFDSSerializer.serializeItemsActions(
					FDS_NAMES[0], httpServletRequest)
			).toString(),
			jsonSerializer.serializeDeep(
				_customFDSSerializer.serializeItemsActions(
					FDS_NAMES[1], httpServletRequest)
			).toString(),
			JSONCompareMode.STRICT);

		Assert.assertEquals(
			_customFDSSerializer.serializeItemsActions(
				FDS_NAMES[0], httpServletRequest
			).size(),
			LABELS.length);
	}

	@Test
	public void testSerializePagination() throws Exception {

		// Default pagination

		_mockSerializePagination(FDS_NAMES[0], Integer.MIN_VALUE, null);

		JSONAssert.assertEquals(
			defaultPagination,
			_customFDSSerializer.serializePagination(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Different pagination

		_mockSerializePagination(
			FDS_NAMES[0], DEFAULT_ITEMS_PER_PAGE_ARRAY[0],
			LIST_OF_ITEMS_PER_PAGE_ARRAY[0]);

		_mockSerializePagination(
			FDS_NAMES[1], DEFAULT_ITEMS_PER_PAGE_ARRAY[1],
			LIST_OF_ITEMS_PER_PAGE_ARRAY[1]);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"deltas",
				() -> JSONUtil.toJSONArray(
					ListUtil.fromArray(LIST_OF_ITEMS_PER_PAGE_ARRAY[0]),
					itemsPerPage -> JSONUtil.put("label", itemsPerPage))
			).put(
				"initialDelta", DEFAULT_ITEMS_PER_PAGE_ARRAY[0]
			).toString(),
			_customFDSSerializer.serializePagination(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"deltas",
				() -> JSONUtil.toJSONArray(
					ListUtil.fromArray(LIST_OF_ITEMS_PER_PAGE_ARRAY[1]),
					itemsPerPage -> JSONUtil.put("label", itemsPerPage))
			).put(
				"initialDelta", DEFAULT_ITEMS_PER_PAGE_ARRAY[1]
			).toString(),
			_customFDSSerializer.serializePagination(
				FDS_NAMES[1], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Shared pagination

		_mockSerializePagination(
			FDS_NAMES[0], DEFAULT_ITEMS_PER_PAGE_ARRAY[0],
			LIST_OF_ITEMS_PER_PAGE_ARRAY[0]);
		_mockSerializePagination(
			FDS_NAMES[1], DEFAULT_ITEMS_PER_PAGE_ARRAY[0],
			LIST_OF_ITEMS_PER_PAGE_ARRAY[0]);

		JSONAssert.assertEquals(
			_customFDSSerializer.serializePagination(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			_customFDSSerializer.serializePagination(
				FDS_NAMES[1], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Wrong pagination

		_mockSerializePagination(
			FDS_NAMES[0], 0, LIST_OF_ITEMS_PER_PAGE_ARRAY[2]);
		_mockSerializePagination(FDS_NAMES[1], -1, null);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"deltas",
				() -> JSONUtil.toJSONArray(
					ListUtil.fromArray(LIST_OF_ITEMS_PER_PAGE_ARRAY[3]),
					itemsPerPage -> JSONUtil.put("label", itemsPerPage))
			).put(
				"initialDelta", PropsValues.SEARCH_CONTAINER_PAGE_DEFAULT_DELTA
			).toString(),
			_customFDSSerializer.serializePagination(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		JSONAssert.assertEquals(
			defaultPagination,
			_customFDSSerializer.serializePagination(
				FDS_NAMES[1], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);
	}

	@Test
	public void testSerializeSearchAsYouType() throws Exception {
		_mockSerializeSearchAsYouType(
			FDS_NAMES[0],
			HashMapBuilder.<String, Object>put(
				"searchAsYouType", true
			).build());
		_mockSerializeSearchAsYouType(FDS_NAMES[1], Collections.emptyMap());

		Assert.assertTrue(
			_customFDSSerializer.serializeSearchAsYouType(
				FDS_NAMES[0], httpServletRequest));
		Assert.assertFalse(
			_customFDSSerializer.serializeSearchAsYouType(
				FDS_NAMES[1], httpServletRequest));

		_resetFDSSerializer();
	}

	@Test
	public void testSerializeSearchSuggestionsEnabled() throws Exception {
		_mockSerializeSearchSuggestionsEnabled(
			FDS_NAMES[0],
			HashMapBuilder.<String, Object>put(
				"searchSuggestionsEnabled", true
			).build());
		_mockSerializeSearchSuggestionsEnabled(
			FDS_NAMES[1], Collections.emptyMap());

		Assert.assertTrue(
			_customFDSSerializer.serializeSearchSuggestionsEnabled(
				FDS_NAMES[0], httpServletRequest));
		Assert.assertFalse(
			_customFDSSerializer.serializeSearchSuggestionsEnabled(
				FDS_NAMES[1], httpServletRequest));

		_resetFDSSerializer();
	}

	@Test
	public void testSerializeSelectionFilterAPIURLs() throws Exception {
		_resetFDSSerializer(Mockito.mock(FDSAPIURLResolverRegistry.class));

		SystemFDSSerializer systemFDSSerializer = Mockito.mock(
			SystemFDSSerializer.class);

		String itemProxyAPIURL = RandomTestUtil.randomString();

		Mockito.when(
			systemFDSSerializer.serializeSelectionFilterAPIURLs(
				Mockito.eq(FDS_NAMES[1]), Mockito.eq(httpServletRequest),
				Mockito.eq(false),
				Mockito.argThat(
					selectionFilterTokenResolutionsJSONObject ->
						JSONUtil.isEmpty(
							selectionFilterTokenResolutionsJSONObject)))
		).thenReturn(
			Collections.singletonMap(FIELD_NAMES[0], itemProxyAPIURL)
		);

		String itemProxyResolvedAPIURL = RandomTestUtil.randomString();
		JSONObject tokenResolutionsJSONObject = JSONUtil.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		Mockito.when(
			systemFDSSerializer.serializeSelectionFilterAPIURLs(
				Mockito.eq(FDS_NAMES[1]), Mockito.eq(httpServletRequest),
				Mockito.eq(true),
				Mockito.argThat(
					selectionFilterTokenResolutionsJSONObject ->
						JSONUtil.equals(
							selectionFilterTokenResolutionsJSONObject,
							JSONUtil.put(
								FIELD_NAMES[0], tokenResolutionsJSONObject))))
		).thenReturn(
			Collections.singletonMap(FIELD_NAMES[0], itemProxyResolvedAPIURL)
		);

		ReflectionTestUtil.setFieldValue(
			_customFDSSerializer, "_systemFDSSerializer", systemFDSSerializer);

		String externalReferenceCode = RandomTestUtil.randomString();
		String itemProxyExternalReferenceCode = RandomTestUtil.randomString();

		Mockito.when(
			_customFDSSerializer.getRelatedObjectEntries(
				Mockito.eq(FDS_NAMES[0]), Mockito.eq(httpServletRequest),
				Mockito.any(), Mockito.eq("dataSetToDataSetSelectionFilters"))
		).thenReturn(
			ListUtil.fromArray(
				_createObjectEntry(
					externalReferenceCode,
					HashMapBuilder.<String, Object>put(
						"restApplication", REST_APPLICATION
					).put(
						"restEndpoint", "/scopes/{scopeKey}/items/{itemId}"
					).put(
						"restSchema", REST_SCHEMA
					).put(
						"sourceType", "API_REST_APPLICATION"
					).build()),
				_createObjectEntry(
					itemProxyExternalReferenceCode,
					HashMapBuilder.<String, Object>put(
						"fieldName", FIELD_NAMES[0]
					).put(
						"r_dataSetToDataSetSelectionFilters_l_dataSetERC",
						FDS_NAMES[1]
					).put(
						"sourceType", "ITEM_PROXY"
					).build()),
				_createObjectEntry(
					RandomTestUtil.randomString(),
					HashMapBuilder.<String, Object>put(
						"sourceType", "OBJECT_PICKLIST"
					).build()),
				_createObjectEntry(
					RandomTestUtil.randomString(),
					HashMapBuilder.<String, Object>put(
						"restApplication", REST_APPLICATION
					).put(
						"restSchema", REST_SCHEMA
					).put(
						"sourceType", "API_REST_APPLICATION"
					).build()))
		);

		Mockito.when(
			_customFDSSerializer.serializeSelectionFilterAPIURLs(
				Mockito.eq(FDS_NAMES[0]), Mockito.eq(httpServletRequest),
				Mockito.anyBoolean(), Mockito.any())
		).thenCallRealMethod();

		Assert.assertEquals(
			HashMapBuilder.put(
				externalReferenceCode,
				"/o" + REST_APPLICATION + "/scopes/{scopeKey}/items/{itemId}"
			).put(
				itemProxyExternalReferenceCode, itemProxyAPIURL
			).build(),
			_customFDSSerializer.serializeSelectionFilterAPIURLs(
				FDS_NAMES[0], httpServletRequest, false, null));
		Assert.assertEquals(
			HashMapBuilder.put(
				externalReferenceCode,
				StringBundler.concat(
					"/o", REST_APPLICATION, "/scopes/", SCOPE_GROUP_ID,
					"/items/42")
			).put(
				itemProxyExternalReferenceCode, itemProxyResolvedAPIURL
			).build(),
			_customFDSSerializer.serializeSelectionFilterAPIURLs(
				FDS_NAMES[0], httpServletRequest, true,
				JSONUtil.put(
					externalReferenceCode, JSONUtil.put("itemId", "42")
				).put(
					itemProxyExternalReferenceCode, tokenResolutionsJSONObject
				)));
	}

	@Test
	public void testSerializeShowColumnsVisibility() throws Exception {
		_mockSerializeShowColumnsVisibility(FDS_NAMES[0], false);
		_mockSerializeShowColumnsVisibility(FDS_NAMES[1], true);

		String fdsName = RandomTestUtil.randomString();

		_mockSerializeShowColumnsVisibility(fdsName, null);

		Assert.assertFalse(
			_customFDSSerializer.serializeShowColumnsVisibility(
				FDS_NAMES[0], httpServletRequest));
		Assert.assertTrue(
			_customFDSSerializer.serializeShowColumnsVisibility(
				FDS_NAMES[1], httpServletRequest));
		Assert.assertTrue(
			_customFDSSerializer.serializeShowColumnsVisibility(
				fdsName, httpServletRequest));

		_resetFDSSerializer();
	}

	@Test
	public void testSerializeShowPagination() throws Exception {
		_mockSerializeShowPagination(FDS_NAMES[0], false);
		_mockSerializeShowPagination(FDS_NAMES[1], true);

		Assert.assertFalse(
			_customFDSSerializer.serializeShowPagination(
				FDS_NAMES[0], httpServletRequest));
		Assert.assertTrue(
			_customFDSSerializer.serializeShowPagination(
				FDS_NAMES[1], httpServletRequest));

		_resetFDSSerializer();
	}

	@Test
	public void testSerializeShowSearch() throws Exception {
		_mockSerializeShowSearch(FDS_NAMES[0], false);
		_mockSerializeShowSearch(FDS_NAMES[1], true);

		Assert.assertNotEquals(
			_customFDSSerializer.serializeShowSearch(
				FDS_NAMES[0], httpServletRequest),
			_customFDSSerializer.serializeShowSearch(
				FDS_NAMES[1], httpServletRequest));
		Assert.assertFalse(
			_customFDSSerializer.serializeShowSearch(
				FDS_NAMES[0], httpServletRequest));
		Assert.assertTrue(
			_customFDSSerializer.serializeShowSearch(
				FDS_NAMES[1], httpServletRequest));

		_resetFDSSerializer();
	}

	@Test
	public void testSerializeSnapshotsEnabled() throws Exception {
		_mockSerializeSnapshotsEnabled(FDS_NAMES[0], false);
		_mockSerializeSnapshotsEnabled(FDS_NAMES[1], true);

		Assert.assertFalse(
			_customFDSSerializer.serializeSnapshotsEnabled(
				FDS_NAMES[0], httpServletRequest));
		Assert.assertTrue(
			_customFDSSerializer.serializeSnapshotsEnabled(
				FDS_NAMES[1], httpServletRequest));

		_resetFDSSerializer();
	}

	@Test
	public void testSerializeSorts() throws Exception {

		// Different sorts

		Map<String, Object> properties1 = HashMapBuilder.<String, Object>put(
			"default", true
		).put(
			"fieldName", FIELD_NAMES[0]
		).put(
			"label", LABELS[0]
		).put(
			"orderType", "asc"
		).build();
		Map<String, Object> properties2 = HashMapBuilder.<String, Object>put(
			"default", false
		).put(
			"fieldName", FIELD_NAMES[1]
		).put(
			"label", LABELS[1]
		).put(
			"orderType", "desc"
		).build();

		_mockSerializeSorts(FDS_NAMES[0], properties1, properties2);

		Map<String, Object> properties3 = HashMapBuilder.<String, Object>put(
			"default", true
		).put(
			"fieldName", FIELD_NAMES[2]
		).put(
			"label", LABELS[2]
		).put(
			"orderType", "asc"
		).build();

		_mockSerializeSorts(FDS_NAMES[1], properties3);

		List<FDSSortItem> fdsSortItems1 = _customFDSSerializer.serializeSorts(
			FDS_NAMES[0], httpServletRequest);

		Assert.assertFalse(_containsSortProperties(fdsSortItems1, properties3));
		Assert.assertTrue(_containsSortProperties(fdsSortItems1, properties1));
		Assert.assertTrue(_containsSortProperties(fdsSortItems1, properties2));
		Assert.assertTrue(fdsSortItems1.size() == 2);

		List<FDSSortItem> fdsSortItems2 = _customFDSSerializer.serializeSorts(
			FDS_NAMES[1], httpServletRequest);

		Assert.assertFalse(_containsSortProperties(fdsSortItems2, properties1));
		Assert.assertFalse(_containsSortProperties(fdsSortItems2, properties2));
		Assert.assertTrue(_containsSortProperties(fdsSortItems2, properties3));
		Assert.assertTrue(fdsSortItems2.size() == 1);

		_resetFDSSerializer();

		// No sorts

		_mockSerializeSorts(FDS_NAMES[0], null);

		Assert.assertTrue(
			_customFDSSerializer.serializeSorts(
				FDS_NAMES[0], httpServletRequest
			).isEmpty());

		_resetFDSSerializer();

		// Shared sorts

		_mockSerializeSorts(FDS_NAMES[0], properties1, properties2);
		_mockSerializeSorts(FDS_NAMES[1], properties1, properties2);

		JSONSerializer jsonSerializer = JSONFactoryUtil.createJSONSerializer();

		JSONAssert.assertEquals(
			jsonSerializer.serializeDeep(
				_customFDSSerializer.serializeSorts(
					FDS_NAMES[0], httpServletRequest)
			).toString(),
			jsonSerializer.serializeDeep(
				_customFDSSerializer.serializeSorts(
					FDS_NAMES[1], httpServletRequest)
			).toString(),
			JSONCompareMode.STRICT);
	}

	@Test
	public void testSerializeViews() throws Exception {

		// Cards view

		mockLanguage();

		_mockSerializeViewsCardsOrList(
			FDS_NAMES[0],
			HashMapBuilder.put(
				"image", IMAGES[0]
			).put(
				"title", TITLES[0]
			).build(),
			"dataSetToDataSetCardsSections");

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put(
					"contentRenderer", "cards"
				).put(
					"default", false
				).put(
					"name", "cards"
				).put(
					"schema",
					JSONUtil.put(
						"image", IMAGES[0]
					).put(
						"title", TITLES[0]
					)
				).put(
					"thumbnail", "cards2"
				)
			).toString(),
			_customFDSSerializer.serializeViews(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Different views

		_mockSerializeViewsCardsOrList(
			FDS_NAMES[0],
			HashMapBuilder.put(
				"image", IMAGES[0]
			).put(
				"title", TITLES[0]
			).build(),
			"dataSetToDataSetCardsSections");

		_mockSerializeViewsCardsOrList(
			FDS_NAMES[1],
			HashMapBuilder.put(
				"image", IMAGES[1]
			).put(
				"title", TITLES[1]
			).build(),
			"dataSetToDataSetCardsSections");

		JSONAssert.assertNotEquals(
			_customFDSSerializer.serializeViews(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			_customFDSSerializer.serializeViews(
				FDS_NAMES[1], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Disabled view is not restored when the enabled ones have no fields

		_mockSerializeViewsCardsOrList(
			FDS_NAMES[0],
			HashMapBuilder.put(
				"image", IMAGES[0]
			).put(
				"title", TITLES[0]
			).build(),
			"dataSetToDataSetCardsSections");

		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				FDS_NAMES[0], httpServletRequest)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"defaultVisualizationMode", "table"
			).put(
				"visualizationModes",
				JSONUtil.putAll(
					JSONUtil.put(
						"enabled", false
					).put(
						"name", "cards"
					)
				).toString()
			).build()
		);

		JSONArray jsonArray = _customFDSSerializer.serializeViews(
			FDS_NAMES[0], httpServletRequest);

		Assert.assertEquals(0, jsonArray.length());

		_resetFDSSerializer();

		// Empty view

		_mockSerializeViewsCardsOrList(
			FDS_NAMES[0], Collections.emptyMap(),
			"dataSetToDataSetListSections");

		JSONAssert.assertEquals(
			"[]",
			_customFDSSerializer.serializeViews(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Every visualization mode disabled

		_mockSerializeViewsTable(
			FDS_NAMES[0],
			Collections.singletonList(
				HashMapBuilder.<String, Object>put(
					"fieldName", FIELD_NAMES[0]
				).put(
					"label", LABELS[0]
				).put(
					"renderer", "default"
				).put(
					"rendererType", "internal"
				).put(
					"sortable", false
				).put(
					"type", "String"
				).build()));

		for (String relationshipName :
				new String[] {
					"dataSetToDataSetCardsSections",
					"dataSetToDataSetListSections"
				}) {

			_mockSerializeViewsCardsOrList(
				FDS_NAMES[0],
				HashMapBuilder.put(
					"image", IMAGES[0]
				).put(
					"title", TITLES[0]
				).build(),
				relationshipName);
		}

		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				FDS_NAMES[0], httpServletRequest)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"defaultVisualizationMode", "table"
			).put(
				"visualizationModes",
				JSONUtil.putAll(
					JSONUtil.put(
						"enabled", false
					).put(
						"name", "table"
					),
					JSONUtil.put(
						"enabled", false
					).put(
						"name", "cards"
					),
					JSONUtil.put(
						"enabled", false
					).put(
						"name", "list"
					)
				).toString()
			).build()
		);

		jsonArray = _customFDSSerializer.serializeViews(
			FDS_NAMES[0], httpServletRequest);

		Assert.assertEquals(
			"cards",
			jsonArray.getJSONObject(
				0
			).getString(
				"name"
			));
		Assert.assertEquals(
			"list",
			jsonArray.getJSONObject(
				1
			).getString(
				"name"
			));
		Assert.assertEquals(
			"table",
			jsonArray.getJSONObject(
				2
			).getString(
				"name"
			));

		Assert.assertEquals(3, jsonArray.length());

		_resetFDSSerializer();

		// List view

		_mockSerializeViewsCardsOrList(
			FDS_NAMES[0],
			HashMapBuilder.put(
				"image", IMAGES[0]
			).put(
				"title", TITLES[0]
			).build(),
			"dataSetToDataSetListSections");

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put(
					"contentRenderer", "list"
				).put(
					"default", false
				).put(
					"name", "list"
				).put(
					"schema",
					JSONUtil.put(
						"image", IMAGES[0]
					).put(
						"title", TITLES[0]
					)
				).put(
					"thumbnail", "list"
				)
			).toString(),
			_customFDSSerializer.serializeViews(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Shared view

		Map<String, String> sectionsMap = HashMapBuilder.put(
			"image", IMAGES[0]
		).put(
			"title", TITLES[0]
		).build();

		_mockSerializeViewsCardsOrList(
			FDS_NAMES[0], sectionsMap, "dataSetToDataSetListSections");

		_mockSerializeViewsCardsOrList(
			FDS_NAMES[1], sectionsMap, "dataSetToDataSetListSections");

		JSONAssert.assertEquals(
			_customFDSSerializer.serializeViews(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			_customFDSSerializer.serializeViews(
				FDS_NAMES[1], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Table view

		List<Map<String, Object>> tableSectionObjectEntriesProperties =
			new ArrayList<>();

		tableSectionObjectEntriesProperties.add(
			HashMapBuilder.<String, Object>put(
				"fieldName", FIELD_NAMES[0]
			).put(
				"label", LABELS[0]
			).put(
				"renderer", "ActionLink"
			).put(
				"rendererType", "internal"
			).put(
				"sortable", true
			).put(
				"type", "String"
			).build());

		String cetExternalReferenceCode = RandomTestUtil.randomString();

		tableSectionObjectEntriesProperties.add(
			HashMapBuilder.<String, Object>put(
				"fieldName", FIELD_NAMES[1]
			).put(
				"label", LABELS[1]
			).put(
				"renderer", cetExternalReferenceCode
			).put(
				"rendererType", "clientExtension"
			).put(
				"sortable", false
			).put(
				"type", "String"
			).build());

		tableSectionObjectEntriesProperties.add(
			HashMapBuilder.<String, Object>put(
				"fieldName", FIELD_NAMES[2]
			).put(
				"label", LABELS[2]
			).put(
				"renderer", "default"
			).put(
				"rendererType", "internal"
			).put(
				"sortable", false
			).put(
				"type", "String"
			).build());

		_mockSerializeViewsTable(
			FDS_NAMES[0], tableSectionObjectEntriesProperties);

		JSONAssert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put(
					"contentRenderer", "table"
				).put(
					"default", false
				).put(
					"name", "table"
				).put(
					"schema",
					JSONUtil.put(
						"fields",
						JSONUtil.putAll(
							JSONUtil.put(
								"contentRenderer", "ActionLink"
							).put(
								"fieldName", FIELD_NAMES[0]
							).put(
								"label", LABELS[0]
							).put(
								"sortable", true
							),
							JSONUtil.put(
								"contentRenderer", cetExternalReferenceCode
							).put(
								"contentRendererClientExtension", true
							).put(
								"contentRendererModuleURL",
								"default from /o/" + cetExternalReferenceCode +
									"/index.js"
							).put(
								"fieldName", FIELD_NAMES[1]
							).put(
								"label", LABELS[1]
							).put(
								"sortable", false
							),
							JSONUtil.put(
								"contentRenderer", "default"
							).put(
								"fieldName", FIELD_NAMES[2]
							).put(
								"label", LABELS[2]
							).put(
								"sortable", false
							)))
				).put(
					"thumbnail", "table"
				)
			).toString(),
			_customFDSSerializer.serializeViews(
				FDS_NAMES[0], httpServletRequest
			).toString(),
			JSONCompareMode.STRICT);

		_resetFDSSerializer();

		// Visualization modes

		_mockSerializeViewsTable(
			FDS_NAMES[0],
			Collections.singletonList(
				HashMapBuilder.<String, Object>put(
					"fieldName", FIELD_NAMES[0]
				).put(
					"label", LABELS[0]
				).put(
					"renderer", "default"
				).put(
					"rendererType", "internal"
				).put(
					"sortable", false
				).put(
					"type", "String"
				).build()));

		_mockSerializeViewsCardsOrList(
			FDS_NAMES[0], sectionsMap, "dataSetToDataSetCardsSections");
		_mockSerializeViewsCardsOrList(
			FDS_NAMES[0], sectionsMap, "dataSetToDataSetListSections");

		JSONObject configurationJSONObject = JSONUtil.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				FDS_NAMES[0], httpServletRequest)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"defaultVisualizationMode", cetExternalReferenceCode
			).put(
				"visualizationModes",
				JSONUtil.putAll(
					JSONUtil.put(
						"enabled", true
					).put(
						"name", "table"
					),
					JSONUtil.put(
						"configuration", configurationJSONObject
					).put(
						"enabled", true
					).put(
						"name", cetExternalReferenceCode
					),
					JSONUtil.put(
						"enabled", false
					).put(
						"name", "cards"
					),
					JSONUtil.put(
						"enabled", true
					).put(
						"name", RandomTestUtil.randomString()
					)
				).toString()
			).build()
		);

		CETManager cetManager = Mockito.mock(CETManager.class);

		FDSVisualizationModeCET fdsVisualizationModeCET = Mockito.mock(
			FDSVisualizationModeCET.class);

		Mockito.when(
			fdsVisualizationModeCET.getURL()
		).thenReturn(
			"/o/" + cetExternalReferenceCode + "/index.js"
		);

		Mockito.when(
			fdsVisualizationModeCET.getName(LocaleUtil.US)
		).thenReturn(
			LABELS[1]
		);

		Mockito.when(
			fdsVisualizationModeCET.getIcon()
		).thenReturn(
			"date"
		);

		Mockito.when(
			cetManager.getCET(
				Mockito.anyLong(), Mockito.eq(cetExternalReferenceCode))
		).thenReturn(
			fdsVisualizationModeCET
		);

		ReflectionTestUtil.setFieldValue(
			_customFDSSerializer, "_cetManager", cetManager);

		jsonArray = _customFDSSerializer.serializeViews(
			FDS_NAMES[0], httpServletRequest);

		Assert.assertEquals(
			"table",
			jsonArray.getJSONObject(
				0
			).getString(
				"name"
			));

		JSONAssert.assertEquals(
			JSONUtil.put(
				"configuration", configurationJSONObject
			).put(
				"contentRenderer", "clientExtension"
			).put(
				"contentRendererClientExtension", true
			).put(
				"contentRendererModuleURL",
				"default from /o/" + cetExternalReferenceCode + "/index.js"
			).put(
				"default", true
			).put(
				"label", LABELS[1]
			).put(
				"name", cetExternalReferenceCode
			).put(
				"thumbnail", "date"
			).toString(),
			String.valueOf(jsonArray.getJSONObject(1)), JSONCompareMode.STRICT);

		Assert.assertEquals(
			"list",
			jsonArray.getJSONObject(
				2
			).getString(
				"name"
			));

		Assert.assertEquals(3, jsonArray.length());

		// Visualization mode with sections

		Mockito.when(
			fdsVisualizationModeCET.getSections()
		).thenReturn(
			JSONUtil.putAll(
				JSONUtil.put(
					"name", "title"
				).put(
					"required", true
				),
				JSONUtil.put("name", "image")
			).toString()
		);

		_resetFDSSerializer();

		_mockSerializeViewsTable(
			FDS_NAMES[0],
			Collections.singletonList(
				HashMapBuilder.<String, Object>put(
					"fieldName", FIELD_NAMES[0]
				).put(
					"label", LABELS[0]
				).put(
					"renderer", "default"
				).put(
					"rendererType", "internal"
				).put(
					"sortable", false
				).put(
					"type", "String"
				).build()));

		_mockSerializeViewsCardsOrList(
			FDS_NAMES[0], sectionsMap, "dataSetToDataSetCardsSections");
		_mockSerializeViewsCardsOrList(
			FDS_NAMES[0], sectionsMap, "dataSetToDataSetListSections");

		ReflectionTestUtil.setFieldValue(
			_customFDSSerializer, "_cetManager", cetManager);

		_mockVisualizationModeSectionFields(
			cetExternalReferenceCode, JSONUtil.put("removed", "name"));

		jsonArray = _customFDSSerializer.serializeViews(
			FDS_NAMES[0], httpServletRequest);

		for (int index = 0; index < jsonArray.length(); index++) {
			Assert.assertNotEquals(
				cetExternalReferenceCode,
				jsonArray.getJSONObject(
					index
				).getString(
					"name"
				));
		}

		_mockVisualizationModeSectionFields(
			cetExternalReferenceCode,
			JSONUtil.put(
				"removed", "name"
			).put(
				"title", "name"
			));

		jsonArray = _customFDSSerializer.serializeViews(
			FDS_NAMES[0], httpServletRequest);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"title", "name"
			).toString(),
			String.valueOf(
				jsonArray.getJSONObject(
					1
				).getJSONObject(
					"schema"
				)),
			JSONCompareMode.STRICT);
	}

	private boolean _containsLabel(
		List<FDSActionDropdownItem> fdsActionDropdownItems, String label) {

		for (DropdownItem dropdownItem : fdsActionDropdownItems) {
			if (label.equals((String)dropdownItem.get("label"))) {
				return true;
			}
		}

		return false;
	}

	private boolean _containsSortProperties(
		List<FDSSortItem> fdsSortItems, Map<String, Object> properties) {

		for (FDSSortItem fdsSortItem : fdsSortItems) {
			if (Objects.equals(
					fdsSortItem.get("active"), properties.get("default")) &&
				Objects.equals(
					fdsSortItem.get("direction"),
					properties.get("orderType")) &&
				Objects.equals(
					fdsSortItem.get("key"), properties.get("fieldName")) &&
				Objects.equals(
					fdsSortItem.get("label"), properties.get("label"))) {

				return true;
			}
		}

		return false;
	}

	private boolean _containsTitle(CreationMenu creationMenu, String title) {
		for (DropdownItem dropdownItem :
				(List<DropdownItem>)creationMenu.get("primaryItems")) {

			Map<String, Object> data = (Map<String, Object>)dropdownItem.get(
				"data");

			if (title.equals((String)data.get("title"))) {
				return true;
			}
		}

		return false;
	}

	private ObjectEntry _createObjectEntry(
		String externalReferenceCode, Map<String, Object> properties) {

		ObjectEntry objectEntry = new ObjectEntry();

		objectEntry.setExternalReferenceCode(externalReferenceCode);
		objectEntry.setProperties(properties);

		return objectEntry;
	}

	private ObjectEntry _createProxyObjectEntry(
		String externalReferenceCode,
		FDSEntryItemImportPolicy fdsEntryItemImportPolicy) {

		ObjectEntry objectEntry = new ObjectEntry();

		objectEntry.setExternalReferenceCode(externalReferenceCode);
		objectEntry.setProperties(
			HashMapBuilder.<String, Object>put(
				"target", fdsEntryItemImportPolicy.toString()
			).build());

		return objectEntry;
	}

	private Map<String, String> _getParameterMap(String relativeURL) {
		Map<String, String> parameterMap = new HashMap<>();

		try {
			String queryString = relativeURL.split("\\?")[1];

			String[] queryStringParts = queryString.split("&");

			for (String queryStringPart : queryStringParts) {
				String[] keyValuePair = queryStringPart.split("=");

				String key = keyValuePair[0];

				String value = "";

				if (keyValuePair.length > 1) {
					value = URLDecoder.decode(
						keyValuePair[1], StandardCharsets.UTF_8);
				}

				parameterMap.put(key, value);
			}

			return parameterMap;
		}
		catch (Exception exception) {
			_log.error(exception);

			return Collections.emptyMap();
		}
	}

	private int _getPrimaryItemsSize(CreationMenu creationMenu) {
		List<DropdownItem> dropdownItems = (List<DropdownItem>)creationMenu.get(
			"primaryItems");

		return dropdownItems.size();
	}

	private void _mockSerializeAPIURL(String fdsName, String[] fieldNames) {
		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				fdsName, httpServletRequest)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"restApplication", REST_APPLICATION
			).put(
				"restEndpoint", REST_ENDPOINT
			).put(
				"restSchema", REST_SCHEMA
			).build()
		);

		List<ObjectEntry> objectEntries = TransformUtil.transformToList(
			fieldNames,
			fieldName -> {
				ObjectEntry objectEntry = new ObjectEntry();

				objectEntry.setProperties(
					HashMapBuilder.<String, Object>put(
						"fieldName", fieldName
					).build());

				return objectEntry;
			});

		Mockito.when(
			_customFDSSerializer.getRelatedObjectEntries(
				fdsName, httpServletRequest, null,
				"dataSetToDataSetCardsSections", "dataSetToDataSetListSections",
				"dataSetToDataSetTableSections")
		).thenReturn(
			objectEntries
		);

		Mockito.when(
			_customFDSSerializer.serializeAPIURL(fdsName, httpServletRequest)
		).thenCallRealMethod();

		Mockito.when(
			_customFDSSerializer.serializeAPIURL(
				fdsName, httpServletRequest, true, null)
		).thenCallRealMethod();
	}

	private void _mockSerializeAdditionalAPIURLParameters(
		String fdsName, String additionalAPIURLParameters) {

		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				fdsName, httpServletRequest)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"additionalAPIURLParameters", additionalAPIURLParameters
			).put(
				"restApplication", REST_APPLICATION
			).put(
				"restEndpoint", REST_ENDPOINT
			).put(
				"restSchema", REST_SCHEMA
			).build()
		);

		Mockito.when(
			_customFDSSerializer.serializeAdditionalAPIURLParameters(
				fdsName, httpServletRequest)
		).thenCallRealMethod();

		Mockito.when(
			_customFDSSerializer.serializeAdditionalAPIURLParameters(
				fdsName, httpServletRequest, true, null)
		).thenCallRealMethod();
	}

	private void _mockSerializeCreationMenu(
		String externalReferenceCode,
		FDSEntryItemImportPolicy fdsEntryItemImportPolicy, String fdsName) {

		Mockito.when(
			_customFDSSerializer.getSortedRelatedObjectEntries(
				Mockito.eq(fdsName), Mockito.eq(httpServletRequest),
				Mockito.any(), Mockito.eq("creationActionsOrder"),
				Mockito.eq("dataSetToDataSetActions"))
		).thenReturn(
			Collections.singletonList(
				_createProxyObjectEntry(
					externalReferenceCode, fdsEntryItemImportPolicy))
		);

		Mockito.when(
			_customFDSSerializer.serializeCreationMenu(
				fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializeCreationMenu(String fdsName, String[] titles) {
		List<ObjectEntry> objectEntries = TransformUtil.transformToList(
			titles,
			title -> {
				ObjectEntry objectEntry = new ObjectEntry();

				objectEntry.setProperties(
					HashMapBuilder.<String, Object>put(
						"title", title
					).build());

				return objectEntry;
			});

		Mockito.when(
			_customFDSSerializer.getSortedRelatedObjectEntries(
				Mockito.eq(fdsName), Mockito.eq(httpServletRequest),
				Mockito.any(), Mockito.eq("creationActionsOrder"),
				Mockito.eq("dataSetToDataSetActions"))
		).thenReturn(
			objectEntries
		);

		Mockito.when(
			_customFDSSerializer.serializeCreationMenu(
				fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializeFilters(
		String fdsName, Map<String, Object> properties) {

		_mockSerializeFilters(
			RandomTestUtil.randomString(), fdsName, properties);
	}

	private void _mockSerializeFilters(
		String externalReferenceCode, String fdsName,
		Map<String, Object> properties) {

		ReflectionTestUtil.setFieldValue(
			_customFDSSerializer, "_fdsAPIURLResolverRegistry",
			Mockito.mock(FDSAPIURLResolverRegistry.class));

		Mockito.when(
			_customFDSSerializer.serializeFilters(fdsName, httpServletRequest)
		).thenCallRealMethod();

		Mockito.when(
			_customFDSSerializer.serializeFilters(
				Mockito.eq(fdsName), Mockito.eq(httpServletRequest),
				Mockito.any())
		).thenCallRealMethod();

		List<ObjectEntry> objectEntries = new ArrayList<>();

		if (properties != null) {
			objectEntries.add(
				_createObjectEntry(externalReferenceCode, properties));
		}

		Mockito.when(
			_customFDSSerializer.getSortedRelatedObjectEntries(
				Mockito.eq(fdsName), Mockito.eq(httpServletRequest),
				Mockito.any(), Mockito.eq("filtersOrder"),
				Mockito.eq("dataSetToDataSetClientExtensionFilters"),
				Mockito.eq("dataSetToDataSetDateFilters"),
				Mockito.eq("dataSetToDataSetSelectionFilters"))
		).thenReturn(
			objectEntries
		);
	}

	private void _mockSerializeHideManagementBarInEmptyState(
		String fdsName, boolean hideManagementBarInEmptyState) {

		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				fdsName, httpServletRequest)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"hideManagementBarInEmptyState", hideManagementBarInEmptyState
			).build()
		);

		Mockito.when(
			_customFDSSerializer.serializeHideManagementBarInEmptyState(
				fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializeItemsActions(
		String externalReferenceCode,
		FDSEntryItemImportPolicy fdsEntryItemImportPolicy, String fdsName) {

		Mockito.when(
			_customFDSSerializer.getSortedRelatedObjectEntries(
				Mockito.eq(fdsName), Mockito.eq(httpServletRequest),
				Mockito.any(), Mockito.eq("itemActionsOrder"),
				Mockito.eq("dataSetToDataSetActions"))
		).thenReturn(
			Collections.singletonList(
				_createProxyObjectEntry(
					externalReferenceCode, fdsEntryItemImportPolicy))
		);

		Mockito.when(
			_customFDSSerializer.serializeItemsActions(
				fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializeItemsActions(String fdsName, String[] labels) {
		List<ObjectEntry> objectEntries = TransformUtil.transformToList(
			labels,
			label -> {
				ObjectEntry objectEntry = new ObjectEntry();

				objectEntry.setProperties(
					HashMapBuilder.<String, Object>put(
						"label", label
					).build());

				return objectEntry;
			});

		Mockito.when(
			_customFDSSerializer.getSortedRelatedObjectEntries(
				Mockito.eq(fdsName), Mockito.eq(httpServletRequest),
				Mockito.any(), Mockito.eq("itemActionsOrder"),
				Mockito.eq("dataSetToDataSetActions"))
		).thenReturn(
			objectEntries
		);

		Mockito.when(
			_customFDSSerializer.serializeItemsActions(
				fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializePagination(
		String fdsName, int defaultItemsPerPage, int[] listOfItemsPerPage) {

		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				fdsName, httpServletRequest)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"defaultItemsPerPage",
				() -> {
					if (defaultItemsPerPage > 0) {
						return defaultItemsPerPage;
					}

					return null;
				}
			).put(
				"listOfItemsPerPage",
				() -> {
					if (ArrayUtil.isEmpty(listOfItemsPerPage)) {
						return null;
					}

					return StringUtil.merge(
						listOfItemsPerPage, StringPool.COMMA_AND_SPACE);
				}
			).build()
		);

		Mockito.when(
			_customFDSSerializer.serializePagination(
				fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializeSearchAsYouType(
		String fdsName, Map<String, Object> properties) {

		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				fdsName, httpServletRequest)
		).thenReturn(
			properties
		);

		Mockito.when(
			_customFDSSerializer.serializeSearchAsYouType(
				fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializeSearchSuggestionsEnabled(
		String fdsName, Map<String, Object> properties) {

		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				fdsName, httpServletRequest)
		).thenReturn(
			properties
		);

		Mockito.when(
			_customFDSSerializer.serializeSearchSuggestionsEnabled(
				fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializeShowColumnsVisibility(
		String fdsName, Boolean showColumnsVisibility) {

		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				fdsName, httpServletRequest)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"showColumnsVisibility", showColumnsVisibility
			).build()
		);

		Mockito.when(
			_customFDSSerializer.serializeShowColumnsVisibility(
				fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializeShowPagination(
		String fdsName, boolean showPagination) {

		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				fdsName, httpServletRequest)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"showPagination", showPagination
			).build()
		);

		Mockito.when(
			_customFDSSerializer.serializeShowPagination(
				fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializeShowSearch(String fdsName, boolean showSearch) {
		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				fdsName, httpServletRequest)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"showSearch", showSearch
			).build()
		);

		Mockito.when(
			_customFDSSerializer.serializeShowSearch(
				fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializeSnapshotsEnabled(
		String fdsName, boolean snapshotsEnabled) {

		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				fdsName, httpServletRequest)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"snapshotsEnabled", snapshotsEnabled
			).build()
		);

		Mockito.when(
			_customFDSSerializer.serializeSnapshotsEnabled(
				fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializeSorts(
		String fdsName, Map<String, Object>... propertiesMap) {

		List<ObjectEntry> objectEntries = TransformUtil.transformToList(
			propertiesMap,
			properties -> {
				ObjectEntry objectEntry = new ObjectEntry();

				objectEntry.setProperties(properties);

				return objectEntry;
			});

		Mockito.when(
			_customFDSSerializer.getSortedRelatedObjectEntries(
				Mockito.eq(fdsName), Mockito.eq(httpServletRequest),
				Mockito.any(), Mockito.eq("sortsOrder"),
				Mockito.eq("dataSetToDataSetSorts"))
		).thenReturn(
			objectEntries
		);

		Mockito.when(
			_customFDSSerializer.serializeSorts(fdsName, httpServletRequest)
		).thenCallRealMethod();
	}

	private void _mockSerializeViewsCardsOrList(
		String fdsName, Map<String, String> sectionMap, String relationship) {

		Mockito.doCallRealMethod(
		).when(
			_customFDSSerializer
		).serializeViews(
			fdsName, httpServletRequest
		);

		List<ObjectEntry> objectEntries = new ArrayList<>();

		for (Map.Entry<String, String> sectionMapEntry :
				sectionMap.entrySet()) {

			ObjectEntry objectEntry = new ObjectEntry();

			objectEntry.setProperties(
				HashMapBuilder.<String, Object>put(
					"fieldName", sectionMapEntry.getValue()
				).put(
					"name", sectionMapEntry.getKey()
				).build());

			objectEntries.add(objectEntry);
		}

		Mockito.when(
			_customFDSSerializer.getRelatedObjectEntries(
				Mockito.eq(fdsName), Mockito.eq(httpServletRequest),
				Mockito.eq((Predicate)null), Mockito.eq(relationship))
		).thenReturn(
			objectEntries
		);
	}

	private void _mockSerializeViewsTable(
		String fdsName, List<Map<String, Object>> propertiesMapList) {

		Mockito.doCallRealMethod(
		).when(
			_customFDSSerializer
		).serializeViews(
			fdsName, httpServletRequest
		);

		List<ObjectEntry> objectEntries = new ArrayList<>();

		for (Map<String, Object> propertiesMap : propertiesMapList) {
			ObjectEntry objectEntry = new ObjectEntry();

			objectEntry.setProperties(propertiesMap);

			objectEntries.add(objectEntry);

			String rendererType = String.valueOf(
				propertiesMap.get("rendererType"));

			if (Validator.isNull(rendererType) ||
				!rendererType.equals("clientExtension")) {

				continue;
			}

			String clientExtensionEntryERC = String.valueOf(
				propertiesMap.get("renderer"));

			CETManager cetManager = Mockito.mock(CETManager.class);

			Mockito.when(
				cetManager.getCET(
					Mockito.anyLong(), Mockito.eq(clientExtensionEntryERC))
			).thenAnswer(
				invocation -> new FDSCellRendererCET() {

					@Override
					public String getBaseURL() {
						return "";
					}

					@Override
					public long getCompanyId() {
						return invocation.getArgument(0, long.class);
					}

					@Override
					public Date getCreateDate() {
						return null;
					}

					@Override
					public String getDescription() {
						return "";
					}

					@Override
					public String getEditJSP() {
						return "";
					}

					@Override
					public String getExternalReferenceCode() {
						return clientExtensionEntryERC;
					}

					@Override
					public Date getModifiedDate() {
						return null;
					}

					@Override
					public String getName() {
						return "";
					}

					@Override
					public String getName(Locale locale) {
						return "";
					}

					@Override
					public Properties getProperties() {
						return null;
					}

					@Override
					public String getSourceCodeURL() {
						return "";
					}

					@Override
					public int getStatus() {
						return 0;
					}

					@Override
					public String getType() {
						return "";
					}

					@Override
					public String getTypeSettings() {
						return "";
					}

					@Override
					public String getURL() {
						return "/o/" + clientExtensionEntryERC + "/index.js";
					}

					@Override
					public boolean hasProperties() {
						return false;
					}

					@Override
					public boolean isReadOnly() {
						return false;
					}

				}
			);

			ReflectionTestUtil.setFieldValue(
				_customFDSSerializer, "_cetManager", cetManager);
		}

		Mockito.when(
			_customFDSSerializer.getSortedRelatedObjectEntries(
				fdsName, httpServletRequest, (Predicate)null,
				"tableSectionsOrder", "dataSetToDataSetTableSections")
		).thenReturn(
			objectEntries
		);
	}

	private void _mockVisualizationModeSectionFields(
			String cetExternalReferenceCode, JSONObject sectionFieldsJSONObject)
		throws Exception {

		Mockito.when(
			_customFDSSerializer.getDataSetObjectEntryProperties(
				FDS_NAMES[0], httpServletRequest)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"defaultVisualizationMode", "table"
			).put(
				"visualizationModes",
				JSONUtil.putAll(
					JSONUtil.put(
						"enabled", true
					).put(
						"name", "table"
					),
					JSONUtil.put(
						"configuration",
						JSONUtil.put("sectionFields", sectionFieldsJSONObject)
					).put(
						"enabled", true
					).put(
						"name", cetExternalReferenceCode
					)
				).toString()
			).build()
		);
	}

	private void _resetFDSSerializer() {
		_customFDSSerializer = Mockito.mock(CustomFDSSerializer.class);

		ReflectionTestUtil.setFieldValue(
			_customFDSSerializer, "_jsonFactory", new JSONFactoryImpl());
		ReflectionTestUtil.setFieldValue(
			_customFDSSerializer, "_systemFDSSerializer", systemFDSSerializer);
	}

	private void _resetFDSSerializer(
		FDSAPIURLResolverRegistry fdsAPIURLResolverRegistry) {

		_resetFDSSerializer();

		ReflectionTestUtil.setFieldValue(
			_customFDSSerializer, "_fdsAPIURLResolverRegistry",
			fdsAPIURLResolverRegistry);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CustomFDSSerializerTest.class);

	private CustomFDSSerializer _customFDSSerializer;

}