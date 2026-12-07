/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.pim.site.initializer.internal.connector;

import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetCategoryConstants;
import com.liferay.asset.kernel.model.AssetTag;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.model.AssetVocabularyConstants;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetTagLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.petra.function.UnsafeTriFunction;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ModelHintsConstants;
import com.liferay.portal.kernel.model.ModelHintsUtil;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.FriendlyURLNormalizer;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.uuid.PortalUUIDUtil;
import com.liferay.site.pim.site.initializer.connector.PIMConnector;
import com.liferay.site.pim.site.initializer.connector.PIMConnectorChannelField;
import com.liferay.site.pim.site.initializer.exception.PIMConnectorException;
import com.liferay.site.pim.site.initializer.internal.util.PIMConnectorFieldMappingRulesUtil;
import com.liferay.site.pim.site.initializer.internal.util.PIMConnectorFieldMappingsUtil;

import java.io.InputStream;
import java.io.Serializable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Andrea Sbarra
 * @author Stefano Motta
 */
@Component(service = PIMConnector.class)
public class LiferayCommercePIMConnector extends BasePIMConnector {

	public static final String KEY = "liferay-commerce";

	@Override
	public String getKey() {
		return KEY;
	}

	@Override
	public List<PIMConnectorChannelField> getPIMConnectorChannelFields() {
		return ListUtil.fromArray(
			_PIM_CONNECTOR_CHANNEL_FIELD_ATTACHMENT_SRC,
			_PIM_CONNECTOR_CHANNEL_FIELD_ATTACHMENT_TITLE,
			_PIM_CONNECTOR_CHANNEL_FIELD_CATALOG_EXTERNAL_REFERENCE_CODE,
			_PIM_CONNECTOR_CHANNEL_FIELD_CATEGORIES,
			_PIM_CONNECTOR_CHANNEL_FIELD_DEPTH,
			_PIM_CONNECTOR_CHANNEL_FIELD_DESCRIPTION,
			_PIM_CONNECTOR_CHANNEL_FIELD_HEIGHT,
			_PIM_CONNECTOR_CHANNEL_FIELD_IMAGE_SRC,
			_PIM_CONNECTOR_CHANNEL_FIELD_IMAGE_TITLE,
			_PIM_CONNECTOR_CHANNEL_FIELD_NAME,
			_PIM_CONNECTOR_CHANNEL_FIELD_PRECISION,
			_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_OPTIONS,
			_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_SPECIFICATIONS,
			_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_TYPE,
			_PIM_CONNECTOR_CHANNEL_FIELD_SKU, _PIM_CONNECTOR_CHANNEL_FIELD_TAGS,
			_PIM_CONNECTOR_CHANNEL_FIELD_UNIT_OF_MEASURE_KEY,
			_PIM_CONNECTOR_CHANNEL_FIELD_UNIT_OF_MEASURE_NAME,
			_PIM_CONNECTOR_CHANNEL_FIELD_WEIGHT,
			_PIM_CONNECTOR_CHANNEL_FIELD_WIDTH);
	}

	@Override
	public String
		getPIMConnectorConfigurationObjectDefinitionExternalReferenceCode() {

		return "L_PIM_CONNECTOR_CONFIGURATION_LIFERAY_COMMERCE";
	}

	@Override
	public boolean isActive(long companyId) {
		return true;
	}

	@Override
	protected String doExecute(
			Map<String, Serializable> pimConnectorConfigurationValues,
			ObjectEntry pimConnectorObjectEntry,
			Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap,
			Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
			Map<String, List<ObjectEntry>> pimProductObjectEntriesMap)
		throws Exception {

		String url = MapUtil.getString(pimConnectorConfigurationValues, "url");

		while (url.endsWith(StringPool.SLASH)) {
			url = url.substring(0, url.length() - 1);
		}

		if (Validator.isNull(url) || !Validator.isUrl(url) ||
			(!url.startsWith(Http.HTTP_WITH_SLASH) &&
			 !url.startsWith(Http.HTTPS_WITH_SLASH))) {

			throw new PIMConnectorException("enter-a-valid-url");
		}

		Map<String, AssetCategory> assetCategoriesMap = new TreeMap<>();
		Map<String, JSONObject> optionJSONObjectsMap = new TreeMap<>();
		Map<String, String> taxonomyCategoryNamesMap = new TreeMap<>();

		JSONArray jsonArray = JSONUtil.toJSONArray(
			pimProductObjectEntriesMap.entrySet(),
			entry -> {
				JSONObject jsonObject = _createProductJSONObject(
					entry.getKey(), assetCategoriesMap,
					pimFieldMappingObjectEntriesMap,
					pimFieldMappingRuleObjectEntriesMap, entry.getValue(),
					taxonomyCategoryNamesMap);

				JSONArray productOptionsJSONArray = jsonObject.getJSONArray(
					"productOptions");

				if (productOptionsJSONArray == null) {
					return jsonObject;
				}

				for (int i = 0; i < productOptionsJSONArray.length(); i++) {
					JSONObject productOptionJSONObject =
						productOptionsJSONArray.getJSONObject(i);

					optionJSONObjectsMap.putIfAbsent(
						productOptionJSONObject.getString(
							"optionExternalReferenceCode"),
						JSONUtil.put(
							"fieldType", "select"
						).put(
							"key", productOptionJSONObject.getString("key")
						).put(
							"name",
							productOptionJSONObject.getJSONObject("name")
						).put(
							"skuContributor", true
						));
				}

				return jsonObject;
			});

		LiferayCommercePIMClient liferayCommercePIMClient =
			new LiferayCommercePIMClient(
				MapUtil.getString(pimConnectorConfigurationValues, "clientId"),
				MapUtil.getString(
					pimConnectorConfigurationValues, "clientSecret"),
				_http, _jsonFactory, url);

		try {
			liferayCommercePIMClient.authenticate();

			Map<String, Long> optionIdsMap = new HashMap<>();

			for (Map.Entry<String, JSONObject> entry :
					optionJSONObjectsMap.entrySet()) {

				JSONObject optionJSONObject =
					liferayCommercePIMClient.putOptionByExternalReferenceCode(
						entry.getKey(), entry.getValue());

				optionIdsMap.put(
					entry.getKey(), optionJSONObject.getLong("id"));
			}

			for (int i = 0; i < jsonArray.length(); i++) {
				JSONObject jsonObject = jsonArray.getJSONObject(i);

				JSONArray productOptionsJSONArray = jsonObject.getJSONArray(
					"productOptions");

				if (productOptionsJSONArray == null) {
					continue;
				}

				for (int j = 0; j < productOptionsJSONArray.length(); j++) {
					JSONObject productOptionJSONObject =
						productOptionsJSONArray.getJSONObject(j);

					productOptionJSONObject.put(
						"optionId",
						optionIdsMap.get(
							productOptionJSONObject.getString(
								"optionExternalReferenceCode")));
				}
			}

			_putSiteTaxonomyVocabularies(
				assetCategoriesMap.values(),
				pimConnectorObjectEntry.getCompanyId(),
				liferayCommercePIMClient, taxonomyCategoryNamesMap);

			_putSiteTaxonomyCategories(
				assetCategoriesMap.values(), liferayCommercePIMClient,
				taxonomyCategoryNamesMap);

			JSONObject jsonObject = liferayCommercePIMClient.postImportTask(
				jsonArray);

			return JSONUtil.put(
				"batchExternalReferenceCode",
				jsonObject.getString("externalReferenceCode")
			).put(
				"log", liferayCommercePIMClient.getLogJSONArray()
			).put(
				"status", jsonObject.getString("executeStatus")
			).toString(
				2
			);
		}
		catch (PIMConnectorException pimConnectorException) {
			throw new PIMConnectorException(
				pimConnectorException.getMessage(),
				JSONUtil.put(
					"log", liferayCommercePIMClient.getLogJSONArray()
				).toString(
					2
				),
				pimConnectorException);
		}
		catch (Exception exception) {
			throw new PIMConnectorException(
				"an-unexpected-error-occurred",
				JSONUtil.put(
					"log", liferayCommercePIMClient.getLogJSONArray()
				).toString(
					2
				),
				exception);
		}
	}

	private JSONObject _createAttachmentJSONObject(
			String externalReferenceCode, long fileEntryId,
			JSONObject optionsJSONObject, int priority, String title)
		throws Exception {

		if (fileEntryId <= 0) {
			return null;
		}

		FileEntry fileEntry = _dlAppLocalService.fetchFileEntry(fileEntryId);

		if (fileEntry == null) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"No file entry exists with file entry ID " + fileEntryId);
			}

			return null;
		}

		if (Validator.isNull(title)) {
			title = fileEntry.getFileName();
		}

		try (InputStream inputStream = fileEntry.getContentStream()) {
			return JSONUtil.put(
				"attachment", Base64.encode(inputStream.readAllBytes())
			).put(
				"contentType", fileEntry.getMimeType()
			).put(
				"externalReferenceCode", externalReferenceCode
			).put(
				"galleryEnabled", true
			).put(
				"neverExpire", true
			).put(
				"options", optionsJSONObject
			).put(
				"priority", priority
			).put(
				"title", JSONUtil.put("en_US", title)
			);
		}
	}

	private JSONArray _createAttachmentsJSONArray(
			ObjectDefinition objectDefinition,
			Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap,
			Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
			List<ObjectEntry> pimProductObjectEntries,
			String productExternalReferenceCode,
			PIMConnectorChannelField srcPIMConnectorChannelField,
			PIMConnectorChannelField titlePIMConnectorChannelField,
			List<Map<String, Serializable>> valuesList)
		throws Exception {

		List<ObjectEntry> pimFieldMappingObjectEntries =
			PIMConnectorFieldMappingsUtil.filterObjectEntries(
				objectDefinition,
				pimFieldMappingObjectEntriesMap.get(
					srcPIMConnectorChannelField.getName()));

		if (pimFieldMappingObjectEntries.isEmpty()) {
			return null;
		}

		JSONArray jsonArray = _jsonFactory.createJSONArray();

		for (int curIndex = 0; curIndex < pimProductObjectEntries.size();
			 curIndex++) {

			ObjectEntry pimProductObjectEntry = pimProductObjectEntries.get(
				curIndex);
			Map<String, Serializable> values = valuesList.get(curIndex);

			JSONObject optionsJSONObject = _createOptionsJSONObject(
				objectDefinition, pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				values);
			List<String> titles = _getTitles(
				objectDefinition, pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				titlePIMConnectorChannelField, values);

			int index = 0;

			for (ObjectEntry pimFieldMappingObjectEntry :
					pimFieldMappingObjectEntries) {

				if (PIMConnectorFieldMappingsUtil.isFixedValue(
						pimFieldMappingObjectEntry)) {

					continue;
				}

				List<String> sourceFieldPathParts =
					PIMConnectorFieldMappingsUtil.getSourceFieldPathParts(
						MapUtil.getString(
							pimFieldMappingObjectEntry.getValues(),
							"sourceFieldName"));

				if (sourceFieldPathParts.isEmpty()) {
					continue;
				}

				String objectFieldName = sourceFieldPathParts.get(
					sourceFieldPathParts.size() - 1);

				boolean repeatableGroupPath = false;

				if (sourceFieldPathParts.size() > 1) {
					repeatableGroupPath = true;
				}

				for (ObjectEntry objectEntry :
						PIMConnectorFieldMappingsUtil.
							getRepeatableGroupObjectEntries(
								objectDefinition, pimFieldMappingObjectEntry,
								pimProductObjectEntry)) {

					String title = null;

					if (index < titles.size()) {
						title = titles.get(index);
					}

					index++;

					String externalReferenceCode =
						objectEntry.getExternalReferenceCode();
					Map<String, Serializable> objectEntryValues = values;

					if (repeatableGroupPath) {
						objectEntryValues =
							PIMConnectorFieldMappingsUtil.getObjectEntryValues(
								objectEntry);
					}
					else {
						externalReferenceCode =
							externalReferenceCode + StringPool.DASH +
								objectFieldName;
					}

					externalReferenceCode = _getExternalReferenceCode(
						productExternalReferenceCode + StringPool.DASH +
							externalReferenceCode,
						GetterUtil.getInteger(
							ModelHintsConstants.TEXT_MAX_LENGTH));

					JSONObject jsonObject = _createAttachmentJSONObject(
						externalReferenceCode,
						MapUtil.getLong(objectEntryValues, objectFieldName),
						optionsJSONObject, jsonArray.length(), title);

					if (jsonObject == null) {
						continue;
					}

					jsonArray.put(jsonObject);
				}
			}
		}

		if (jsonArray.length() == 0) {
			return null;
		}

		return jsonArray;
	}

	private JSONArray _createCategoriesJSONArray(
			Map<String, AssetCategory> assetCategoriesMap,
			ObjectDefinition objectDefinition,
			Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap,
			Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
			ObjectEntry pimProductObjectEntry,
			Map<String, String> taxonomyCategoryNamesMap,
			Map<String, Serializable> values)
		throws Exception {

		ObjectEntry pimFieldMappingRuleObjectEntry =
			pimFieldMappingRuleObjectEntriesMap.get(
				_PIM_CONNECTOR_CHANNEL_FIELD_CATEGORIES.getName());

		return PIMConnectorFieldMappingsUtil.getChannelFieldValuesJSONArray(
			objectDefinition, _PIM_CONNECTOR_CHANNEL_FIELD_CATEGORIES,
			pimFieldMappingObjectEntriesMap, pimFieldMappingRuleObjectEntry,
			(pimFieldMappingObjectEntry, pimConnectorChannelFieldValuesMap) -> {
				if (PIMConnectorFieldMappingsUtil.isCategories(
						pimFieldMappingObjectEntry)) {

					for (AssetCategory assetCategory :
							_assetCategoryLocalService.getCategories(
								objectDefinition.getClassName(),
								pimProductObjectEntry.getObjectEntryId())) {

						AssetVocabulary assetVocabulary =
							_assetVocabularyLocalService.getVocabulary(
								assetCategory.getVocabularyId());

						if (assetVocabulary.getVisibilityType() ==
								AssetVocabularyConstants.
									VISIBILITY_TYPE_INTERNAL) {

							continue;
						}

						assetCategoriesMap.putIfAbsent(
							assetCategory.getExternalReferenceCode(),
							assetCategory);
						pimConnectorChannelFieldValuesMap.putIfAbsent(
							assetCategory.getExternalReferenceCode(),
							JSONUtil.put(
								"externalReferenceCode",
								assetCategory.getExternalReferenceCode()));
					}

					return;
				}

				for (String value :
						PIMConnectorFieldMappingsUtil.getValues(
							objectDefinition, pimFieldMappingObjectEntry,
							pimProductObjectEntry, values)) {

					String pimConnectorChannelFieldValue =
						PIMConnectorFieldMappingRulesUtil.applyRules(
							pimFieldMappingRuleObjectEntry, value);

					if (Validator.isNull(pimConnectorChannelFieldValue)) {
						continue;
					}

					String externalReferenceCode = _getExternalReferenceCode(
						_friendlyURLNormalizer.normalizeWithPeriodsAndSlashes(
							pimConnectorChannelFieldValue),
						ModelHintsUtil.getMaxLength(
							AssetCategory.class.getName(),
							"externalReferenceCode"));

					pimConnectorChannelFieldValuesMap.putIfAbsent(
						externalReferenceCode,
						JSONUtil.put(
							"externalReferenceCode", externalReferenceCode));
					taxonomyCategoryNamesMap.putIfAbsent(
						externalReferenceCode, pimConnectorChannelFieldValue);
				}
			});
	}

	private JSONObject _createLocalizedJSONObject(
			ObjectDefinition objectDefinition,
			PIMConnectorChannelField pimConnectorChannelField,
			Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap,
			Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
			ObjectEntry pimProductObjectEntry, Map<String, Serializable> values)
		throws PortalException {

		Object value = PIMConnectorFieldMappingsUtil.getChannelFieldValue(
			objectDefinition, pimConnectorChannelField,
			pimFieldMappingObjectEntriesMap,
			pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry, values);

		if (value == null) {
			return null;
		}

		return JSONUtil.put("en_US", value);
	}

	private JSONObject _createOptionsJSONObject(
			ObjectDefinition objectDefinition,
			Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap,
			Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
			ObjectEntry pimProductObjectEntry, Map<String, Serializable> values)
		throws Exception {

		JSONObject jsonObject = _jsonFactory.createJSONObject();
		JSONArray jsonArray = _createSkuOptionsJSONArray(
			objectDefinition, pimFieldMappingObjectEntriesMap,
			pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry, values);

		if (jsonArray == null) {
			return jsonObject;
		}

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject skuOptionJSONObject = jsonArray.getJSONObject(i);

			jsonObject.put(
				skuOptionJSONObject.getString("key"),
				skuOptionJSONObject.getString("value"));
		}

		return jsonObject;
	}

	private JSONObject _createProductJSONObject(
			String externalReferenceCode,
			Map<String, AssetCategory> assetCategoriesMap,
			Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap,
			Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
			List<ObjectEntry> pimProductObjectEntries,
			Map<String, String> taxonomyCategoryNamesMap)
		throws PortalException {

		ObjectEntry pimProductObjectEntry = pimProductObjectEntries.get(0);

		ObjectDefinition objectDefinition =
			objectDefinitionLocalService.fetchObjectDefinition(
				pimProductObjectEntry.getObjectDefinitionId());

		List<Map<String, Serializable>> valuesList = TransformUtil.transform(
			pimProductObjectEntries,
			PIMConnectorFieldMappingsUtil::getObjectEntryValues);

		Map<String, Serializable> values = valuesList.get(0);

		return JSONUtil.put(
			"active", true
		).put(
			"attachments",
			() -> _createAttachmentsJSONArray(
				objectDefinition, pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntries,
				externalReferenceCode,
				_PIM_CONNECTOR_CHANNEL_FIELD_ATTACHMENT_SRC,
				_PIM_CONNECTOR_CHANNEL_FIELD_ATTACHMENT_TITLE, valuesList)
		).put(
			"catalogExternalReferenceCode",
			() -> PIMConnectorFieldMappingsUtil.getChannelFieldValue(
				objectDefinition,
				_PIM_CONNECTOR_CHANNEL_FIELD_CATALOG_EXTERNAL_REFERENCE_CODE,
				pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				values)
		).put(
			"categories",
			() -> _createCategoriesJSONArray(
				assetCategoriesMap, objectDefinition,
				pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				taxonomyCategoryNamesMap, values)
		).put(
			"description",
			() -> _createLocalizedJSONObject(
				objectDefinition, _PIM_CONNECTOR_CHANNEL_FIELD_DESCRIPTION,
				pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				values)
		).put(
			"externalReferenceCode", externalReferenceCode
		).put(
			"images",
			() -> _createAttachmentsJSONArray(
				objectDefinition, pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntries,
				externalReferenceCode, _PIM_CONNECTOR_CHANNEL_FIELD_IMAGE_SRC,
				_PIM_CONNECTOR_CHANNEL_FIELD_IMAGE_TITLE, valuesList)
		).put(
			"name",
			() -> _createLocalizedJSONObject(
				objectDefinition, _PIM_CONNECTOR_CHANNEL_FIELD_NAME,
				pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				values)
		).put(
			"productOptions",
			() -> _toJSONArray(
				objectDefinition,
				pimFieldMappingObjectEntriesMap.get(
					_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_OPTIONS.getName()),
				(curObjectEntry, sourceFieldName, priority) ->
					_createProductOptionJSONObject(
						objectDefinition, curObjectEntry,
						pimFieldMappingRuleObjectEntriesMap.get(
							_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_OPTIONS.
								getName()),
						pimProductObjectEntries, priority, sourceFieldName,
						valuesList))
		).put(
			"productSpecifications",
			() -> _toJSONArray(
				objectDefinition,
				pimFieldMappingObjectEntriesMap.get(
					_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_SPECIFICATIONS.
						getName()),
				(curObjectEntry, sourceFieldName, priority) ->
					_createProductSpecificationJSONObject(
						objectDefinition, curObjectEntry,
						pimFieldMappingRuleObjectEntriesMap.get(
							_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_SPECIFICATIONS.
								getName()),
						pimProductObjectEntry, priority, sourceFieldName,
						values))
		).put(
			"productType",
			() -> {
				Object productType =
					PIMConnectorFieldMappingsUtil.getChannelFieldValue(
						objectDefinition,
						_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_TYPE,
						pimFieldMappingObjectEntriesMap,
						pimFieldMappingRuleObjectEntriesMap,
						pimProductObjectEntry, values);

				if (Objects.equals(productType, StringPool.FALSE)) {
					return "simple";
				}

				if (Objects.equals(productType, StringPool.TRUE)) {
					return "virtual";
				}

				return productType;
			}
		).put(
			"skus",
			() -> JSONUtil.toJSONArray(
				pimProductObjectEntries,
				skuPIMProductObjectEntry -> _createSkuJSONObject(
					skuPIMProductObjectEntry.getExternalReferenceCode(),
					objectDefinition, pimFieldMappingObjectEntriesMap,
					pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
					valuesList.get(
						pimProductObjectEntries.indexOf(
							skuPIMProductObjectEntry))))
		).put(
			"tags",
			() -> _createTagsJSONArray(
				objectDefinition, pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				values)
		);
	}

	private JSONObject _createProductOptionJSONObject(
			ObjectDefinition objectDefinition,
			ObjectEntry pimFieldMappingObjectEntry,
			ObjectEntry pimFieldMappingRuleObjectEntry,
			List<ObjectEntry> pimProductObjectEntries, int priority,
			String sourceFieldName, List<Map<String, Serializable>> valuesList)
		throws Exception {

		AtomicInteger atomicInteger = new AtomicInteger();
		JSONArray jsonArray = _jsonFactory.createJSONArray();
		Set<String> valueKeys = new HashSet<>();

		for (int index = 0; index < pimProductObjectEntries.size(); index++) {
			Map<String, Serializable> values = valuesList.get(index);

			ListTypeEntry listTypeEntry =
				PIMConnectorFieldMappingsUtil.fetchListTypeEntry(
					objectDefinition, pimFieldMappingObjectEntry, values);

			for (String curValue :
					PIMConnectorFieldMappingsUtil.getValues(
						objectDefinition, pimFieldMappingObjectEntry,
						pimProductObjectEntries.get(index), values)) {

				String value = PIMConnectorFieldMappingRulesUtil.applyRules(
					pimFieldMappingRuleObjectEntry, curValue);

				if (Validator.isNull(value)) {
					continue;
				}

				String valueKey = value;

				if (listTypeEntry != null) {
					valueKey = listTypeEntry.getKey();
				}

				valueKey = _friendlyURLNormalizer.normalize(valueKey);

				if (!valueKeys.add(valueKey)) {
					continue;
				}

				jsonArray.put(
					JSONUtil.put(
						"key", valueKey
					).put(
						"name", JSONUtil.put("en_US", value)
					).put(
						"priority", atomicInteger.getAndIncrement()
					).put(
						"quantity", 0
					));
			}
		}

		if (jsonArray.length() == 0) {
			return null;
		}

		return JSONUtil.put(
			"fieldType", "select"
		).put(
			"key", sourceFieldName
		).put(
			"name",
			JSONUtil.put(
				"en_US",
				PIMConnectorFieldMappingsUtil.getLabel(
					objectDefinition, pimFieldMappingObjectEntry))
		).put(
			"optionExternalReferenceCode", sourceFieldName
		).put(
			"priority", priority
		).put(
			"productOptionValues", jsonArray
		).put(
			"skuContributor", true
		);
	}

	private JSONObject _createProductSpecificationJSONObject(
			ObjectDefinition objectDefinition,
			ObjectEntry pimFieldMappingObjectEntry,
			ObjectEntry pimFieldMappingRuleObjectEntry,
			ObjectEntry pimProductObjectEntry, int priority,
			String sourceFieldName, Map<String, Serializable> values)
		throws PortalException {

		String value = PIMConnectorFieldMappingRulesUtil.applyRules(
			pimFieldMappingRuleObjectEntry,
			PIMConnectorFieldMappingsUtil.getValue(
				objectDefinition, pimFieldMappingObjectEntry,
				pimProductObjectEntry, values));

		if (Validator.isNull(value)) {
			return null;
		}

		return JSONUtil.put(
			"label",
			JSONUtil.put(
				"en_US",
				PIMConnectorFieldMappingsUtil.getLabel(
					objectDefinition, pimFieldMappingObjectEntry))
		).put(
			"priority", priority
		).put(
			"specificationKey", sourceFieldName
		).put(
			"value", JSONUtil.put("en_US", value)
		);
	}

	private JSONObject _createSkuJSONObject(
		String externalReferenceCode, ObjectDefinition objectDefinition,
		Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap,
		Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
		ObjectEntry pimProductObjectEntry, Map<String, Serializable> values) {

		return JSONUtil.put(
			"depth",
			() -> PIMConnectorFieldMappingsUtil.getChannelFieldValue(
				objectDefinition, _PIM_CONNECTOR_CHANNEL_FIELD_DEPTH,
				pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				values)
		).put(
			"externalReferenceCode", externalReferenceCode
		).put(
			"height",
			() -> PIMConnectorFieldMappingsUtil.getChannelFieldValue(
				objectDefinition, _PIM_CONNECTOR_CHANNEL_FIELD_HEIGHT,
				pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				values)
		).put(
			"published", true
		).put(
			"purchasable", true
		).put(
			"sku",
			() -> PIMConnectorFieldMappingsUtil.getChannelFieldValue(
				objectDefinition, _PIM_CONNECTOR_CHANNEL_FIELD_SKU,
				pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				values)
		).put(
			"skuOptions",
			() -> _createSkuOptionsJSONArray(
				objectDefinition, pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				values)
		).put(
			"skuUnitOfMeasures",
			() -> {
				Object unitOfMeasureKey =
					PIMConnectorFieldMappingsUtil.getChannelFieldValue(
						objectDefinition,
						_PIM_CONNECTOR_CHANNEL_FIELD_UNIT_OF_MEASURE_KEY,
						pimFieldMappingObjectEntriesMap,
						pimFieldMappingRuleObjectEntriesMap,
						pimProductObjectEntry, values);

				if (unitOfMeasureKey == null) {
					return null;
				}

				return JSONUtil.putAll(
					JSONUtil.put(
						"incrementalOrderQuantity", 1
					).put(
						"key", unitOfMeasureKey
					).put(
						"name",
						JSONUtil.put(
							"en_US",
							() ->
								PIMConnectorFieldMappingsUtil.
									getChannelFieldValue(
										objectDefinition,
										_PIM_CONNECTOR_CHANNEL_FIELD_UNIT_OF_MEASURE_NAME,
										pimFieldMappingObjectEntriesMap,
										pimFieldMappingRuleObjectEntriesMap,
										pimProductObjectEntry, values))
					).put(
						"precision",
						() ->
							PIMConnectorFieldMappingsUtil.getChannelFieldValue(
								objectDefinition,
								_PIM_CONNECTOR_CHANNEL_FIELD_PRECISION,
								pimFieldMappingObjectEntriesMap,
								pimFieldMappingRuleObjectEntriesMap,
								pimProductObjectEntry, values)
					).put(
						"primary", true
					).put(
						"rate", 1
					));
			}
		).put(
			"weight",
			() -> PIMConnectorFieldMappingsUtil.getChannelFieldValue(
				objectDefinition, _PIM_CONNECTOR_CHANNEL_FIELD_WEIGHT,
				pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				values)
		).put(
			"width",
			() -> PIMConnectorFieldMappingsUtil.getChannelFieldValue(
				objectDefinition, _PIM_CONNECTOR_CHANNEL_FIELD_WIDTH,
				pimFieldMappingObjectEntriesMap,
				pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntry,
				values)
		);
	}

	private JSONObject _createSkuOptionJSONObject(
			ObjectDefinition objectDefinition,
			ObjectEntry pimFieldMappingObjectEntry,
			ObjectEntry pimFieldMappingRuleObjectEntry,
			ObjectEntry pimProductObjectEntry, String sourceFieldName,
			Map<String, Serializable> values)
		throws PortalException {

		for (String curValue :
				PIMConnectorFieldMappingsUtil.getValues(
					objectDefinition, pimFieldMappingObjectEntry,
					pimProductObjectEntry, values)) {

			String value = PIMConnectorFieldMappingRulesUtil.applyRules(
				pimFieldMappingRuleObjectEntry, curValue);

			if (Validator.isNull(value)) {
				continue;
			}

			ListTypeEntry listTypeEntry =
				PIMConnectorFieldMappingsUtil.fetchListTypeEntry(
					objectDefinition, pimFieldMappingObjectEntry, values);

			if (listTypeEntry != null) {
				value = listTypeEntry.getKey();
			}

			return JSONUtil.put(
				"key", sourceFieldName
			).put(
				"value", _friendlyURLNormalizer.normalize(value)
			);
		}

		return null;
	}

	private JSONArray _createSkuOptionsJSONArray(
			ObjectDefinition objectDefinition,
			Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap,
			Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
			ObjectEntry pimProductObjectEntry, Map<String, Serializable> values)
		throws Exception {

		return _toJSONArray(
			objectDefinition,
			pimFieldMappingObjectEntriesMap.get(
				_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_OPTIONS.getName()),
			(objectEntry, sourceFieldName, priority) ->
				_createSkuOptionJSONObject(
					objectDefinition, objectEntry,
					pimFieldMappingRuleObjectEntriesMap.get(
						_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_OPTIONS.getName()),
					pimProductObjectEntry, sourceFieldName, values));
	}

	private JSONArray _createTagsJSONArray(
			ObjectDefinition objectDefinition,
			Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap,
			Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
			ObjectEntry pimProductObjectEntry, Map<String, Serializable> values)
		throws Exception {

		ObjectEntry pimFieldMappingRuleObjectEntry =
			pimFieldMappingRuleObjectEntriesMap.get(
				_PIM_CONNECTOR_CHANNEL_FIELD_TAGS.getName());

		return PIMConnectorFieldMappingsUtil.getChannelFieldValuesJSONArray(
			objectDefinition, _PIM_CONNECTOR_CHANNEL_FIELD_TAGS,
			pimFieldMappingObjectEntriesMap, pimFieldMappingRuleObjectEntry,
			(pimFieldMappingObjectEntry, pimConnectorChannelFieldValuesMap) -> {
				List<String> assetTagNames = null;

				if (PIMConnectorFieldMappingsUtil.isTags(
						pimFieldMappingObjectEntry)) {

					assetTagNames = TransformUtil.transform(
						_assetTagLocalService.getTags(
							objectDefinition.getClassName(),
							pimProductObjectEntry.getObjectEntryId()),
						AssetTag::getName);
				}
				else {
					assetTagNames = PIMConnectorFieldMappingsUtil.getValues(
						objectDefinition, pimFieldMappingObjectEntry,
						pimProductObjectEntry, values);
				}

				for (String assetTagName : assetTagNames) {
					String pimConnectorChannelFieldValue =
						PIMConnectorFieldMappingRulesUtil.applyRules(
							pimFieldMappingRuleObjectEntry, assetTagName);

					if (Validator.isNull(pimConnectorChannelFieldValue)) {
						continue;
					}

					pimConnectorChannelFieldValuesMap.putIfAbsent(
						pimConnectorChannelFieldValue,
						pimConnectorChannelFieldValue);
				}
			});
	}

	private String _getExternalReferenceCode(
		String externalReferenceCode, int maxLength) {

		if (externalReferenceCode.length() > maxLength) {
			return PortalUUIDUtil.generate(externalReferenceCode.getBytes());
		}

		return externalReferenceCode;
	}

	private List<String> _getTitles(
			ObjectDefinition objectDefinition,
			Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap,
			Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
			ObjectEntry pimProductObjectEntry,
			PIMConnectorChannelField pimConnectorChannelField,
			Map<String, Serializable> values)
		throws Exception {

		List<String> titles = new ArrayList<>();

		ObjectEntry pimFieldMappingRuleObjectEntry =
			pimFieldMappingRuleObjectEntriesMap.get(
				pimConnectorChannelField.getName());

		for (ObjectEntry pimFieldMappingObjectEntry :
				PIMConnectorFieldMappingsUtil.filterObjectEntries(
					objectDefinition,
					pimFieldMappingObjectEntriesMap.get(
						pimConnectorChannelField.getName()))) {

			for (String value :
					PIMConnectorFieldMappingsUtil.getValues(
						objectDefinition, pimFieldMappingObjectEntry,
						pimProductObjectEntry, values)) {

				titles.add(
					PIMConnectorFieldMappingRulesUtil.applyRules(
						pimFieldMappingRuleObjectEntry, value));
			}
		}

		return titles;
	}

	private void _putSiteTaxonomyCategories(
			Collection<AssetCategory> assetCategories,
			LiferayCommercePIMClient liferayCommercePIMClient,
			Map<String, String> taxonomyCategoryNamesMap)
		throws Exception {

		Map<String, AssetCategory> assetCategoriesMap = new LinkedHashMap<>();

		for (AssetCategory assetCategory : assetCategories) {
			List<AssetCategory> ancestorAssetCategories =
				assetCategory.getAncestors();

			for (int i = ancestorAssetCategories.size() - 1; i >= 0; i--) {
				AssetCategory ancestorAssetCategory =
					ancestorAssetCategories.get(i);

				assetCategoriesMap.putIfAbsent(
					ancestorAssetCategory.getExternalReferenceCode(),
					ancestorAssetCategory);
			}

			assetCategoriesMap.putIfAbsent(
				assetCategory.getExternalReferenceCode(), assetCategory);
		}

		for (AssetCategory assetCategory : assetCategoriesMap.values()) {
			AssetVocabulary assetVocabulary =
				_assetVocabularyLocalService.getVocabulary(
					assetCategory.getVocabularyId());

			liferayCommercePIMClient.
				putSiteTaxonomyCategoryByExternalReferenceCode(
					assetCategory.getExternalReferenceCode(),
					JSONUtil.put(
						"name", assetCategory.getTitle(LocaleUtil.US)
					).put(
						"parentTaxonomyCategory",
						() -> {
							if (assetCategory.isRootCategory()) {
								return JSONUtil.put(
									"id",
									AssetCategoryConstants.
										DEFAULT_PARENT_CATEGORY_ID);
							}

							AssetCategory parentAssetCategory =
								assetCategory.getParentCategory();

							return JSONUtil.put(
								"externalReferenceCode",
								parentAssetCategory.getExternalReferenceCode());
						}
					).put(
						"parentTaxonomyVocabulary",
						JSONUtil.put(
							"externalReferenceCode",
							assetVocabulary.getExternalReferenceCode())
					).put(
						"viewableBy", "Anyone"
					));
		}

		for (Map.Entry<String, String> entry :
				taxonomyCategoryNamesMap.entrySet()) {

			liferayCommercePIMClient.
				putSiteTaxonomyCategoryByExternalReferenceCode(
					entry.getKey(),
					JSONUtil.put(
						"name", entry.getValue()
					).put(
						"parentTaxonomyCategory",
						JSONUtil.put(
							"id",
							AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID)
					).put(
						"parentTaxonomyVocabulary",
						JSONUtil.put(
							"externalReferenceCode",
							AssetVocabularyConstants.
								EXTERNAL_REFERENCE_CODE_TOPIC)
					).put(
						"viewableBy", "Anyone"
					));
		}
	}

	private void _putSiteTaxonomyVocabularies(
			Collection<AssetCategory> assetCategories, long companyId,
			LiferayCommercePIMClient liferayCommercePIMClient,
			Map<String, String> taxonomyCategoryNamesMap)
		throws Exception {

		Map<String, AssetVocabulary> assetVocabulariesMap = new TreeMap<>();

		for (AssetCategory assetCategory : assetCategories) {
			AssetVocabulary assetVocabulary =
				_assetVocabularyLocalService.getVocabulary(
					assetCategory.getVocabularyId());

			assetVocabulariesMap.putIfAbsent(
				assetVocabulary.getExternalReferenceCode(), assetVocabulary);
		}

		if (!taxonomyCategoryNamesMap.isEmpty()) {
			Group companyGroup = _groupLocalService.getCompanyGroup(companyId);

			assetVocabulariesMap.putIfAbsent(
				AssetVocabularyConstants.EXTERNAL_REFERENCE_CODE_TOPIC,
				_assetVocabularyLocalService.
					getAssetVocabularyByExternalReferenceCode(
						AssetVocabularyConstants.EXTERNAL_REFERENCE_CODE_TOPIC,
						companyGroup.getGroupId()));
		}

		for (Map.Entry<String, AssetVocabulary> entry :
				assetVocabulariesMap.entrySet()) {

			if (Objects.equals(
					entry.getKey(),
					AssetVocabularyConstants.EXTERNAL_REFERENCE_CODE_TOPIC) &&
				liferayCommercePIMClient.hasSiteTaxonomyVocabulary(
					entry.getKey())) {

				continue;
			}

			AssetVocabulary assetVocabulary = entry.getValue();

			liferayCommercePIMClient.
				putSiteTaxonomyVocabularyByExternalReferenceCode(
					entry.getKey(),
					JSONUtil.put(
						"multiValued", assetVocabulary.isMultiValued()
					).put(
						"name", assetVocabulary.getTitle(LocaleUtil.US)
					).put(
						"viewableBy", "Anyone"
					).put(
						"visibilityType", "PUBLIC"
					));
		}
	}

	private JSONArray _toJSONArray(
			ObjectDefinition objectDefinition, List<ObjectEntry> objectEntries,
			UnsafeTriFunction
				<ObjectEntry, String, Integer, JSONObject, Exception>
					unsafeTriFunction)
		throws Exception {

		AtomicInteger atomicInteger = new AtomicInteger();
		Set<String> sourceFieldNames = new HashSet<>();

		JSONArray jsonArray = JSONUtil.toJSONArray(
			PIMConnectorFieldMappingsUtil.filterObjectEntries(
				objectDefinition, objectEntries),
			objectEntry -> {
				if (PIMConnectorFieldMappingsUtil.isFixedValue(objectEntry)) {
					return null;
				}

				String sourceFieldName = _friendlyURLNormalizer.normalize(
					StringUtil.replace(
						MapUtil.getString(
							objectEntry.getValues(), "sourceFieldName"),
						CharPool.SLASH, CharPool.DASH));

				if (!sourceFieldNames.add(sourceFieldName)) {
					return null;
				}

				JSONObject jsonObject = unsafeTriFunction.apply(
					objectEntry, sourceFieldName, atomicInteger.get());

				if (jsonObject == null) {
					return null;
				}

				atomicInteger.incrementAndGet();

				return jsonObject;
			});

		if (jsonArray.length() == 0) {
			return null;
		}

		return jsonArray;
	}

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_ATTACHMENT_SRC =
			new PIMConnectorChannelField(
				"attachment", false, "attachments[].src", false,
				ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_ATTACHMENT_TITLE =
			new PIMConnectorChannelField(
				"attachment-title", false, "attachments[].title", false,
				ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_CATALOG_EXTERNAL_REFERENCE_CODE =
			new PIMConnectorChannelField(
				"catalog-external-reference-code", false,
				"catalogExternalReferenceCode", true,
				ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_CATEGORIES = new PIMConnectorChannelField(
			Collections.singletonList("categories"), "categories", true,
			"categories", false, ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_DEPTH = new PIMConnectorChannelField(
			"depth", false, "skus[].depth", false,
			ObjectFieldConstants.BUSINESS_TYPE_DECIMAL);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_DESCRIPTION = new PIMConnectorChannelField(
			"description", false, "description", false,
			ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_HEIGHT = new PIMConnectorChannelField(
			"height", false, "skus[].height", false,
			ObjectFieldConstants.BUSINESS_TYPE_DECIMAL);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_IMAGE_SRC = new PIMConnectorChannelField(
			"image", false, "images[].src", false,
			ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_IMAGE_TITLE = new PIMConnectorChannelField(
			"image-title", false, "images[].title", false,
			ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_NAME = new PIMConnectorChannelField(
			"name", false, "name", true,
			ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_PRECISION = new PIMConnectorChannelField(
			"precision", false, "skus[].skuUnitOfMeasures[].precision", false,
			ObjectFieldConstants.BUSINESS_TYPE_INTEGER);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_OPTIONS =
			new PIMConnectorChannelField(
				"product-options", true, "productOptions", false,
				ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_SPECIFICATIONS =
			new PIMConnectorChannelField(
				"product-specifications", true, "productSpecifications", false,
				ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_PRODUCT_TYPE =
			new PIMConnectorChannelField(
				"product-type", false, "productType", true,
				ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_SKU = new PIMConnectorChannelField(
			"sku", false, "skus[].sku", true,
			ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_TAGS = new PIMConnectorChannelField(
			Collections.singletonList("tags"), "tags", true, "tags", false,
			ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_UNIT_OF_MEASURE_KEY =
			new PIMConnectorChannelField(
				"unit-of-measure-key", false, "skus[].skuUnitOfMeasures[].key",
				false, ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_UNIT_OF_MEASURE_NAME =
			new PIMConnectorChannelField(
				"unit-of-measure-name", false,
				"skus[].skuUnitOfMeasures[].name", false,
				ObjectFieldConstants.BUSINESS_TYPE_TEXT);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_WEIGHT = new PIMConnectorChannelField(
			"weight", false, "skus[].weight", false,
			ObjectFieldConstants.BUSINESS_TYPE_DECIMAL);

	private static final PIMConnectorChannelField
		_PIM_CONNECTOR_CHANNEL_FIELD_WIDTH = new PIMConnectorChannelField(
			"width", false, "skus[].width", false,
			ObjectFieldConstants.BUSINESS_TYPE_DECIMAL);

	private static final Log _log = LogFactoryUtil.getLog(
		LiferayCommercePIMConnector.class);

	@Reference
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Reference
	private AssetTagLocalService _assetTagLocalService;

	@Reference
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Reference
	private DLAppLocalService _dlAppLocalService;

	@Reference
	private FriendlyURLNormalizer _friendlyURLNormalizer;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private Http _http;

	@Reference
	private JSONFactory _jsonFactory;

}