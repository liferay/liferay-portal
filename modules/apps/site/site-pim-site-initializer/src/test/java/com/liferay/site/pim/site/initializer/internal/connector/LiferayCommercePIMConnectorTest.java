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
import com.liferay.list.type.service.ListTypeEntryLocalServiceUtil;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalServiceUtil;
import com.liferay.object.service.ObjectEntryLocalServiceUtil;
import com.liferay.object.service.ObjectFieldLocalServiceUtil;
import com.liferay.object.service.ObjectFolderLocalServiceUtil;
import com.liferay.object.service.ObjectRelationshipLocalServiceUtil;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ModelHintsUtil;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.FriendlyURLNormalizer;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HtmlParserUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.uuid.PortalUUIDUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.site.pim.site.initializer.connector.PIMConnectorChannelField;
import com.liferay.site.pim.site.initializer.exception.PIMConnectorException;

import java.io.ByteArrayInputStream;
import java.io.Serializable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Andrea Sbarra
 * @author Stefano Motta
 */
public class LiferayCommercePIMConnectorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_friendlyURLNormalizer.normalize(Mockito.anyString())
		).thenAnswer(
			invocationOnMock -> StringUtil.toLowerCase(
				invocationOnMock.getArgument(0, String.class))
		);

		Mockito.when(
			_friendlyURLNormalizer.normalizeWithPeriodsAndSlashes(
				Mockito.anyString())
		).thenAnswer(
			invocationOnMock -> StringUtil.toLowerCase(
				StringUtil.replace(
					invocationOnMock.getArgument(0, String.class),
					new char[] {CharPool.PERIOD, CharPool.SLASH},
					new char[] {CharPool.DASH, CharPool.DASH}))
		);

		Mockito.when(
			_language.get(Mockito.eq(LocaleUtil.US), Mockito.anyString())
		).thenAnswer(
			invocationOnMock -> invocationOnMock.getArgument(1)
		);

		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(_language);

		ReflectionTestUtil.setFieldValue(
			_liferayCommercePIMConnector, "_assetCategoryLocalService",
			_assetCategoryLocalService);
		ReflectionTestUtil.setFieldValue(
			_liferayCommercePIMConnector, "_assetTagLocalService",
			_assetTagLocalService);
		ReflectionTestUtil.setFieldValue(
			_liferayCommercePIMConnector, "_assetVocabularyLocalService",
			_assetVocabularyLocalService);
		ReflectionTestUtil.setFieldValue(
			_liferayCommercePIMConnector, "_dlAppLocalService",
			_dlAppLocalService);
		ReflectionTestUtil.setFieldValue(
			_liferayCommercePIMConnector, "_friendlyURLNormalizer",
			_friendlyURLNormalizer);
		ReflectionTestUtil.setFieldValue(
			_liferayCommercePIMConnector, "_groupLocalService",
			_groupLocalService);
		ReflectionTestUtil.setFieldValue(
			_liferayCommercePIMConnector, "_http", _http);
		ReflectionTestUtil.setFieldValue(
			_liferayCommercePIMConnector, "_jsonFactory",
			JSONFactoryUtil.getJSONFactory());
		ReflectionTestUtil.setFieldValue(
			_liferayCommercePIMConnector, "language", _language);
		ReflectionTestUtil.setFieldValue(
			_liferayCommercePIMConnector, "objectDefinitionLocalService",
			_objectDefinitionLocalService);

		_modelHintsUtilMockedStatic.when(
			() -> ModelHintsUtil.getMaxLength(
				AssetCategory.class.getName(), "externalReferenceCode")
		).thenReturn(
			75
		);

		Mockito.when(
			_objectDefinition.getClassName()
		).thenReturn(
			_CLASS_NAME
		);

		Mockito.when(
			_objectDefinition.getObjectDefinitionId()
		).thenReturn(
			_OBJECT_DEFINITION_ID
		);

		Mockito.when(
			_objectDefinitionLocalService.fetchObjectDefinition(
				_OBJECT_DEFINITION_ID)
		).thenReturn(
			_objectDefinition
		);

		_mockHttp(Collections.emptyMap());
	}

	@After
	public void tearDown() {
		_htmlParserUtilMockedStatic.close();
		_listTypeEntryLocalServiceUtilMockedStatic.close();
		_modelHintsUtilMockedStatic.close();
		_objectDefinitionLocalServiceUtilMockedStatic.close();
		_objectEntryLocalServiceUtilMockedStatic.close();
		_objectFieldLocalServiceUtilMockedStatic.close();
		_objectFolderLocalServiceUtilMockedStatic.close();
		_objectRelationshipLocalServiceUtilMockedStatic.close();
	}

	@Test
	public void testExecute() throws Exception {
		_testExecute();
		_testExecuteWithBooleanProductType();
		_testExecuteWithCatalogs();
		_testExecuteWithCategories();
		_testExecuteWithErrors();
		_testExecuteWithFieldMappingRules();
		_testExecuteWithFirstNonemptySourceFieldMappingRule();
		_testExecuteWithForeignStructureFixedValue();
		_testExecuteWithImagesAndAttachments();
		_testExecuteWithInvalidStructureFieldMapping();
		_testExecuteWithJoinedValues();
		_testExecuteWithPicklistProductOptions();
		_testExecuteWithPicklistProductSpecification();
		_testExecuteWithProductOptions();
		_testExecuteWithProductSpecifications();
		_testExecuteWithRepeatableGroupFieldMappings();
		_testExecuteWithTags();
		_testExecuteWithTrailingSlashURL();
		_testExecuteWithVariantPIMLinks();
		_testExecuteWithVocabulary();
		_testExecuteWithoutUnitOfMeasure();
	}

	@Test
	public void testGetKey() {
		Assert.assertEquals(
			"liferay-commerce", _liferayCommercePIMConnector.getKey());
	}

	@Test
	public void testGetName() {
		Assert.assertEquals(
			"liferay-commerce",
			_liferayCommercePIMConnector.getName(LocaleUtil.US));
	}

	@Test
	public void testGetPIMConnectorChannelFields() {
		List<PIMConnectorChannelField> pimConnectorChannelFields =
			_liferayCommercePIMConnector.getPIMConnectorChannelFields();

		Assert.assertEquals(
			pimConnectorChannelFields.toString(), 20,
			pimConnectorChannelFields.size());
		Assert.assertEquals(
			Arrays.asList("categories=[categories]", "tags=[tags]"),
			TransformUtil.transform(
				pimConnectorChannelFields,
				pimConnectorChannelField -> {
					List<String> additionalPIMFieldMappingTypes =
						pimConnectorChannelField.
							getAdditionalPIMFieldMappingTypes();

					if (additionalPIMFieldMappingTypes.isEmpty()) {
						return null;
					}

					return StringBundler.concat(
						pimConnectorChannelField.getName(), StringPool.EQUAL,
						additionalPIMFieldMappingTypes);
				}));
		Assert.assertEquals(
			Arrays.asList(
				"attachment", "attachment-title",
				"catalog-external-reference-code", "categories", "depth",
				"description", "height", "image", "image-title", "name",
				"precision", "product-options", "product-specifications",
				"product-type", "sku", "tags", "unit-of-measure-key",
				"unit-of-measure-name", "weight", "width"),
			TransformUtil.transform(
				pimConnectorChannelFields,
				pimConnectorChannelField -> pimConnectorChannelField.getLabel(
					LocaleUtil.US)));
		Assert.assertEquals(
			Arrays.asList(
				"attachments[].src", "attachments[].title",
				"catalogExternalReferenceCode", "categories", "skus[].depth",
				"description", "skus[].height", "images[].src",
				"images[].title", "name",
				"skus[].skuUnitOfMeasures[].precision", "productOptions",
				"productSpecifications", "productType", "skus[].sku", "tags",
				"skus[].skuUnitOfMeasures[].key",
				"skus[].skuUnitOfMeasures[].name", "skus[].weight",
				"skus[].width"),
			TransformUtil.transform(
				pimConnectorChannelFields, PIMConnectorChannelField::getName));
		Assert.assertEquals(
			Arrays.asList(
				"catalogExternalReferenceCode", "name", "productType",
				"skus[].sku"),
			TransformUtil.transform(
				pimConnectorChannelFields,
				pimConnectorChannelField -> {
					if (!pimConnectorChannelField.isRequired()) {
						return null;
					}

					return pimConnectorChannelField.getName();
				}));
		Assert.assertEquals(
			Arrays.asList(
				"Attachment", "Text", "Text", "Text", "Decimal", "Text",
				"Decimal", "Attachment", "Text", "Text", "Integer", "Text",
				"Text", "Text", "Text", "Text", "Text", "Text", "Decimal",
				"Decimal"),
			TransformUtil.transform(
				pimConnectorChannelFields, PIMConnectorChannelField::getType));
		Assert.assertEquals(
			Arrays.asList(
				"categories", "productOptions", "productSpecifications",
				"tags"),
			TransformUtil.transform(
				pimConnectorChannelFields,
				pimConnectorChannelField -> {
					if (!pimConnectorChannelField.isMultiple()) {
						return null;
					}

					return pimConnectorChannelField.getName();
				}));
	}

	@Test
	public void testGetPIMConnectorConfigurationObjectDefinitionExternalReferenceCode() {
		Assert.assertEquals(
			"L_PIM_CONNECTOR_CONFIGURATION_LIFERAY_COMMERCE",
			_liferayCommercePIMConnector.
				getPIMConnectorConfigurationObjectDefinitionExternalReferenceCode());
	}

	private void _assertAttachmentJSONObject(
		byte[] expectedBytes, String expectedContentType,
		String expectedExternalReferenceCode, JSONObject jsonObject,
		String expectedOptionValue, int expectedPriority,
		String expectedTitle) {

		Assert.assertEquals(
			Base64.encode(expectedBytes), jsonObject.getString("attachment"));
		Assert.assertEquals(
			expectedContentType, jsonObject.getString("contentType"));
		Assert.assertEquals(
			expectedExternalReferenceCode,
			jsonObject.getString("externalReferenceCode"));
		Assert.assertTrue(jsonObject.getBoolean("galleryEnabled"));
		Assert.assertTrue(jsonObject.getBoolean("neverExpire"));
		Assert.assertEquals(
			JSONUtil.put(
				"color", expectedOptionValue
			).toString(),
			String.valueOf(jsonObject.getJSONObject("options")));
		Assert.assertEquals(expectedPriority, jsonObject.getInt("priority"));
		Assert.assertEquals(
			JSONUtil.put(
				"en_US", expectedTitle
			).toString(),
			String.valueOf(jsonObject.getJSONObject("title")));
	}

	private PIMConnectorException _assertPIMConnectorException(
			String expectedMessage, UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		try {
			unsafeRunnable.run();
		}
		catch (PIMConnectorException pimConnectorException) {
			Assert.assertEquals(
				expectedMessage, pimConnectorException.getMessage());

			return pimConnectorException;
		}

		throw new AssertionError(expectedMessage);
	}

	private String _execute(
			Map<String, Serializable> pimConnectorConfigurationValues,
			List<ObjectEntry> pimFieldMappingObjectEntries,
			Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
			Map<String, List<ObjectEntry>> pimProductObjectEntriesMap)
		throws Exception {

		Map<String, List<ObjectEntry>> pimFieldMappingObjectEntriesMap =
			new HashMap<>();

		for (ObjectEntry objectEntry : pimFieldMappingObjectEntries) {
			List<ObjectEntry> objectEntries =
				pimFieldMappingObjectEntriesMap.computeIfAbsent(
					MapUtil.getString(
						objectEntry.getValues(), "channelFieldName"),
					key -> new ArrayList<>());

			objectEntries.add(objectEntry);
		}

		_options.clear();

		return _liferayCommercePIMConnector.doExecute(
			pimConnectorConfigurationValues, _pimConnectorObjectEntry,
			pimFieldMappingObjectEntriesMap,
			pimFieldMappingRuleObjectEntriesMap, pimProductObjectEntriesMap);
	}

	private Http.Options _getOptions(String location) {
		List<Http.Options> matchingOptions = ListUtil.filter(
			_options,
			options -> {
				String curLocation = options.getLocation();

				return curLocation.contains(location);
			});

		Assert.assertEquals(
			matchingOptions.toString(), 1, matchingOptions.size());

		return matchingOptions.get(0);
	}

	private JSONObject _getProductJSONObject(
			String externalReferenceCode,
			List<ObjectEntry> pimFieldMappingObjectEntries,
			Map<String, ObjectEntry> pimFieldMappingRuleObjectEntriesMap,
			ObjectEntry... pimProductObjectEntries)
		throws Exception {

		_execute(
			_pimConnectorConfigurationValues, pimFieldMappingObjectEntries,
			pimFieldMappingRuleObjectEntriesMap,
			HashMapBuilder.put(
				externalReferenceCode, Arrays.asList(pimProductObjectEntries)
			).build());

		Http.Options options = _getOptions("/import-task");

		Http.Body body = options.getBody();

		JSONArray jsonArray = JSONFactoryUtil.createJSONArray(
			body.getContent());

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());

		return jsonArray.getJSONObject(0);
	}

	private JSONObject _getRequestBodyJSONObject(String location)
		throws Exception {

		Http.Options options = _getOptions(location);

		Http.Body body = options.getBody();

		return JSONFactoryUtil.createJSONObject(body.getContent());
	}

	private List<ObjectEntry> _getRequiredObjectEntries(
		ObjectEntry... objectEntries) {

		List<ObjectEntry> requiredObjectEntries = ListUtil.fromArray(
			_mockPIMFieldMappingObjectEntry(
				"catalogExternalReferenceCode", StringPool.BLANK,
				StringPool.BLANK, "fixedValue",
				_CATALOG_EXTERNAL_REFERENCE_CODE_1),
			_mockPIMFieldMappingObjectEntry(
				"name", StringPool.BLANK, "title", "dynamicValue",
				StringPool.BLANK),
			_mockPIMFieldMappingObjectEntry(
				"productType", StringPool.BLANK, StringPool.BLANK, "fixedValue",
				"simple"),
			_mockPIMFieldMappingObjectEntry(
				"skus[].sku", StringPool.BLANK, "sku", "dynamicValue",
				StringPool.BLANK));

		Collections.addAll(requiredObjectEntries, objectEntries);

		return requiredObjectEntries;
	}

	private JSONObject _getSkuJSONObject(int index, JSONObject jsonObject) {
		JSONArray jsonArray = jsonObject.getJSONArray("skus");

		Assert.assertTrue(jsonArray.toString(), jsonArray.length() > index);

		return jsonArray.getJSONObject(index);
	}

	private List<String> _getTaxonomyRequestPaths() {
		return TransformUtil.transform(
			_options,
			options -> {
				String location = options.getLocation();

				int index = location.indexOf("/taxonomy-");

				if (index == -1) {
					return null;
				}

				return StringBundler.concat(
					options.getMethod(), StringPool.SPACE,
					location.substring(index));
			});
	}

	private void _mockAssetCategories(
		ObjectEntry pimProductObjectEntry, AssetCategory... assetCategories) {

		long objectEntryId = RandomTestUtil.randomLong();

		Mockito.when(
			pimProductObjectEntry.getObjectEntryId()
		).thenReturn(
			objectEntryId
		);

		Mockito.when(
			_assetCategoryLocalService.getCategories(_CLASS_NAME, objectEntryId)
		).thenReturn(
			Arrays.asList(assetCategories)
		);
	}

	private AssetCategory _mockAssetCategory(
			AssetVocabulary assetVocabulary, String externalReferenceCode,
			AssetCategory... ancestorAssetCategories)
		throws Exception {

		AssetCategory assetCategory = Mockito.mock(AssetCategory.class);

		Mockito.when(
			assetCategory.getAncestors()
		).thenReturn(
			Arrays.asList(ancestorAssetCategories)
		);

		Mockito.when(
			assetCategory.getExternalReferenceCode()
		).thenReturn(
			externalReferenceCode
		);

		if (ancestorAssetCategories.length > 0) {
			Mockito.when(
				assetCategory.getParentCategory()
			).thenReturn(
				ancestorAssetCategories[0]
			);
		}

		Mockito.when(
			assetCategory.getTitle(LocaleUtil.US)
		).thenReturn(
			RandomTestUtil.randomString()
		);

		long assetVocabularyId = assetVocabulary.getVocabularyId();

		Mockito.when(
			assetCategory.getVocabularyId()
		).thenReturn(
			assetVocabularyId
		);

		Mockito.when(
			assetCategory.isRootCategory()
		).thenReturn(
			ancestorAssetCategories.length == 0
		);

		return assetCategory;
	}

	private void _mockAssetTags(
		ObjectEntry pimProductObjectEntry, String... assetTagNames) {

		long objectEntryId = RandomTestUtil.randomLong();

		Mockito.when(
			pimProductObjectEntry.getObjectEntryId()
		).thenReturn(
			objectEntryId
		);

		List<AssetTag> assetTags = TransformUtil.transformToList(
			assetTagNames,
			assetTagName -> {
				AssetTag assetTag = Mockito.mock(AssetTag.class);

				Mockito.when(
					assetTag.getName()
				).thenReturn(
					assetTagName
				);

				return assetTag;
			});

		Mockito.when(
			_assetTagLocalService.getTags(_CLASS_NAME, objectEntryId)
		).thenReturn(
			assetTags
		);
	}

	private AssetVocabulary _mockAssetVocabulary(
			String externalReferenceCode, int visibilityType)
		throws Exception {

		AssetVocabulary assetVocabulary = Mockito.mock(AssetVocabulary.class);

		Mockito.when(
			assetVocabulary.getExternalReferenceCode()
		).thenReturn(
			externalReferenceCode
		);

		Mockito.when(
			assetVocabulary.getTitle(LocaleUtil.US)
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			assetVocabulary.getVisibilityType()
		).thenReturn(
			visibilityType
		);

		long assetVocabularyId = RandomTestUtil.randomLong();

		Mockito.when(
			assetVocabulary.getVocabularyId()
		).thenReturn(
			assetVocabularyId
		);

		Mockito.when(
			assetVocabulary.isMultiValued()
		).thenReturn(
			true
		);

		Mockito.when(
			_assetVocabularyLocalService.getVocabulary(assetVocabularyId)
		).thenReturn(
			assetVocabulary
		);

		return assetVocabulary;
	}

	private byte[] _mockFileEntry(
			String fileName, long fileEntryId, String mimeType)
		throws Exception {

		byte[] bytes = RandomTestUtil.randomBytes();

		FileEntry fileEntry = Mockito.mock(FileEntry.class);

		Mockito.when(
			fileEntry.getContentStream()
		).thenAnswer(
			invocationOnMock -> new ByteArrayInputStream(bytes)
		);

		Mockito.when(
			fileEntry.getFileName()
		).thenReturn(
			fileName
		);

		Mockito.when(
			fileEntry.getMimeType()
		).thenReturn(
			mimeType
		);

		Mockito.when(
			_dlAppLocalService.fetchFileEntry(fileEntryId)
		).thenReturn(
			fileEntry
		);

		return bytes;
	}

	private void _mockHttp(Map<String, Integer> responseCodes)
		throws Exception {

		Mockito.when(
			_http.URLtoString(Mockito.any(Http.Options.class))
		).thenAnswer(
			invocationOnMock -> {
				Http.Options options = invocationOnMock.getArgument(
					0, Http.Options.class);

				_options.add(options);

				String location = options.getLocation();
				Http.Response response = options.getResponse();

				String request = StringBundler.concat(
					options.getMethod(), StringPool.SPACE, location);

				for (Map.Entry<String, Integer> entry :
						responseCodes.entrySet()) {

					if (request.contains(entry.getKey())) {
						response.setResponseCode(entry.getValue());

						return JSONUtil.put(
							"title", RandomTestUtil.randomString()
						).toString();
					}
				}

				response.setResponseCode(200);

				if (location.endsWith("/o/oauth2/token")) {
					return JSONUtil.put(
						"access_token", "TOKEN"
					).toString();
				}

				if (location.contains("/import-task")) {
					return JSONUtil.put(
						"executeStatus", "INITIAL"
					).put(
						"externalReferenceCode", "BATCH-1"
					).toString();
				}

				if (location.contains("/options/by-externalReferenceCode/")) {
					return JSONUtil.put(
						"id", _OPTION_ID
					).toString();
				}

				return "{}";
			}
		);
	}

	private ObjectEntry _mockImageObjectEntry(
			String externalReferenceCode, long fileEntryId, long objectEntryId,
			String title)
		throws Exception {

		ObjectEntry objectEntry = _mockRepeatableGroupObjectEntry(
			objectEntryId,
			HashMapBuilder.<String, Serializable>put(
				"image", fileEntryId
			).put(
				"title", title
			).build());

		Mockito.when(
			objectEntry.getExternalReferenceCode()
		).thenReturn(
			externalReferenceCode
		);

		return objectEntry;
	}

	private void _mockObjectField(String label, String name) {
		ObjectField objectField = Mockito.mock(ObjectField.class);

		Mockito.when(
			objectField.getLabel(LocaleUtil.US)
		).thenReturn(
			label
		);

		_objectFieldLocalServiceUtilMockedStatic.when(
			() -> ObjectFieldLocalServiceUtil.fetchObjectField(
				_OBJECT_DEFINITION_ID, name)
		).thenReturn(
			objectField
		);
	}

	private ObjectEntry _mockPIMFieldMappingObjectEntry(
		String channelFieldName, String sourceClassName, String sourceFieldName,
		String type, String value) {

		ObjectEntry objectEntry = Mockito.mock(ObjectEntry.class);

		Mockito.when(
			objectEntry.getValues()
		).thenReturn(
			HashMapBuilder.<String, Serializable>put(
				"channelFieldName", channelFieldName
			).put(
				"sourceClassName", sourceClassName
			).put(
				"sourceFieldName", sourceFieldName
			).put(
				"type", type
			).put(
				"value", value
			).build()
		);

		return objectEntry;
	}

	private ObjectEntry _mockPIMFieldMappingRuleObjectEntry(
		Map<String, Serializable> values) {

		ObjectEntry objectEntry = Mockito.mock(ObjectEntry.class);

		Mockito.when(
			objectEntry.getValues()
		).thenReturn(
			values
		);

		return objectEntry;
	}

	private ObjectEntry _mockPIMProductObjectEntry(
			String sku, Map<String, Serializable> values)
		throws Exception {

		ObjectEntry objectEntry = Mockito.mock(ObjectEntry.class);

		Mockito.when(
			objectEntry.getExternalReferenceCode()
		).thenReturn(
			sku
		);

		Mockito.when(
			objectEntry.getObjectDefinitionId()
		).thenReturn(
			_OBJECT_DEFINITION_ID
		);

		_objectEntryLocalServiceUtilMockedStatic.when(
			() -> ObjectEntryLocalServiceUtil.getValues(objectEntry)
		).thenReturn(
			HashMapBuilder.<String, Serializable>put(
				"sku", sku
			).put(
				"title", sku + " title"
			).put(
				"unitOfMeasureKey", "box"
			).putAll(
				values
			).build()
		);

		return objectEntry;
	}

	private ObjectEntry _mockRepeatableGroupObjectEntry(
			long objectEntryId, Map<String, Serializable> values)
		throws Exception {

		ObjectEntry objectEntry = Mockito.mock(ObjectEntry.class);

		Mockito.when(
			objectEntry.getObjectEntryId()
		).thenReturn(
			objectEntryId
		);

		_objectEntryLocalServiceUtilMockedStatic.when(
			() -> ObjectEntryLocalServiceUtil.getValues(objectEntry)
		).thenReturn(
			values
		);

		return objectEntry;
	}

	private void _setUpImageObjectEntries(
		ObjectEntry pimProductObjectEntry, ObjectEntry... objectEntries) {

		long groupId = RandomTestUtil.randomLong();

		Mockito.when(
			pimProductObjectEntry.getGroupId()
		).thenReturn(
			groupId
		);

		long objectEntryId = RandomTestUtil.randomLong();

		Mockito.when(
			pimProductObjectEntry.getObjectEntryId()
		).thenReturn(
			objectEntryId
		);

		_objectEntryLocalServiceUtilMockedStatic.when(
			() -> ObjectEntryLocalServiceUtil.getRelatedObjectEntries(
				groupId, _OBJECT_RELATIONSHIP_ID, null, false, objectEntryId,
				true, null, QueryUtil.ALL_POS, QueryUtil.ALL_POS, null)
		).thenReturn(
			Arrays.asList(objectEntries)
		);
	}

	private void _setUpRepeatableGroups(
		String objectRelationshipName, String... objectFieldNames) {

		Mockito.when(
			_objectDefinition.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		ObjectFolder objectFolder = Mockito.mock(ObjectFolder.class);

		Mockito.when(
			objectFolder.getObjectFolderId()
		).thenReturn(
			_OBJECT_FOLDER_ID
		);

		_objectFolderLocalServiceUtilMockedStatic.when(
			() ->
				ObjectFolderLocalServiceUtil.
					fetchObjectFolderByExternalReferenceCode(
						ObjectFolderConstants.
							EXTERNAL_REFERENCE_CODE_STRUCTURE_REPEATABLE_GROUPS,
						_COMPANY_ID)
		).thenReturn(
			objectFolder
		);

		ObjectDefinition repeatableGroupObjectDefinition = Mockito.mock(
			ObjectDefinition.class);

		Mockito.when(
			repeatableGroupObjectDefinition.getObjectDefinitionId()
		).thenReturn(
			_OBJECT_DEFINITION_ID_REPEATABLE_GROUP
		);

		Mockito.when(
			repeatableGroupObjectDefinition.getObjectFolderId()
		).thenReturn(
			_OBJECT_FOLDER_ID
		);

		_objectDefinitionLocalServiceUtilMockedStatic.when(
			() -> ObjectDefinitionLocalServiceUtil.fetchObjectDefinition(
				_OBJECT_DEFINITION_ID_REPEATABLE_GROUP)
		).thenReturn(
			repeatableGroupObjectDefinition
		);

		for (String objectFieldName : objectFieldNames) {
			ObjectField objectField = Mockito.mock(ObjectField.class);

			_objectFieldLocalServiceUtilMockedStatic.when(
				() -> ObjectFieldLocalServiceUtil.fetchObjectField(
					_OBJECT_DEFINITION_ID_REPEATABLE_GROUP, objectFieldName)
			).thenReturn(
				objectField
			);
		}

		ObjectRelationship objectRelationship = Mockito.mock(
			ObjectRelationship.class);

		Mockito.when(
			objectRelationship.getObjectDefinitionId2()
		).thenReturn(
			_OBJECT_DEFINITION_ID_REPEATABLE_GROUP
		);

		Mockito.when(
			objectRelationship.getObjectRelationshipId()
		).thenReturn(
			_OBJECT_RELATIONSHIP_ID
		);

		Mockito.when(
			objectRelationship.getType()
		).thenReturn(
			ObjectRelationshipConstants.TYPE_ONE_TO_MANY
		);

		Mockito.when(
			objectRelationship.isEdge()
		).thenReturn(
			true
		);

		_objectRelationshipLocalServiceUtilMockedStatic.when(
			() ->
				ObjectRelationshipLocalServiceUtil.
					fetchObjectRelationshipByObjectDefinitionId1(
						_OBJECT_DEFINITION_ID, objectRelationshipName)
		).thenReturn(
			objectRelationship
		);
	}

	private void _testExecute() throws Exception {
		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1", _getRequiredObjectEntries(),
			Collections.<String, ObjectEntry>emptyMap(),
			_mockPIMProductObjectEntry(
				"SKU-1", Collections.<String, Serializable>emptyMap()));

		Assert.assertTrue(jsonObject.getBoolean("active"));
		Assert.assertEquals(
			_CATALOG_EXTERNAL_REFERENCE_CODE_1,
			jsonObject.getString("catalogExternalReferenceCode"));
		Assert.assertFalse(jsonObject.has("catalogId"));
		Assert.assertFalse(jsonObject.toString(), jsonObject.has("categories"));
		Assert.assertFalse(
			jsonObject.toString(), jsonObject.has("description"));
		Assert.assertEquals(
			"SKU-1", jsonObject.getString("externalReferenceCode"));
		Assert.assertFalse(
			jsonObject.toString(), jsonObject.has("productOptions"));
		Assert.assertFalse(
			jsonObject.toString(), jsonObject.has("productSpecifications"));
		Assert.assertEquals("simple", jsonObject.getString("productType"));
		Assert.assertFalse(jsonObject.toString(), jsonObject.has("tags"));

		JSONObject nameJSONObject = jsonObject.getJSONObject("name");

		Assert.assertEquals("SKU-1 title", nameJSONObject.getString("en_US"));

		JSONObject skuJSONObject = _getSkuJSONObject(0, jsonObject);

		Assert.assertEquals(
			"SKU-1", skuJSONObject.getString("externalReferenceCode"));
		Assert.assertTrue(skuJSONObject.getBoolean("published"));
		Assert.assertTrue(skuJSONObject.getBoolean("purchasable"));
		Assert.assertEquals("SKU-1", skuJSONObject.getString("sku"));
		Assert.assertFalse(
			skuJSONObject.toString(), skuJSONObject.has("skuOptions"));
	}

	private void _testExecuteWithBooleanProductType() throws Exception {
		List<ObjectEntry> objectEntries = ListUtil.fromArray(
			_mockPIMFieldMappingObjectEntry(
				"catalogExternalReferenceCode", StringPool.BLANK,
				StringPool.BLANK, "fixedValue",
				_CATALOG_EXTERNAL_REFERENCE_CODE_1),
			_mockPIMFieldMappingObjectEntry(
				"name", StringPool.BLANK, "title", "dynamicValue",
				StringPool.BLANK),
			_mockPIMFieldMappingObjectEntry(
				"productType", StringPool.BLANK, "virtual", "dynamicValue",
				StringPool.BLANK),
			_mockPIMFieldMappingObjectEntry(
				"skus[].sku", StringPool.BLANK, "sku", "dynamicValue",
				StringPool.BLANK));

		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1", objectEntries, Collections.<String, ObjectEntry>emptyMap(),
			_mockPIMProductObjectEntry(
				"SKU-1",
				HashMapBuilder.<String, Serializable>put(
					"virtual", false
				).build()));

		Assert.assertEquals("simple", jsonObject.getString("productType"));

		jsonObject = _getProductJSONObject(
			"SKU-2", objectEntries, Collections.<String, ObjectEntry>emptyMap(),
			_mockPIMProductObjectEntry(
				"SKU-2",
				HashMapBuilder.<String, Serializable>put(
					"virtual", true
				).build()));

		Assert.assertEquals("virtual", jsonObject.getString("productType"));
	}

	private void _testExecuteWithCatalogs() throws Exception {
		_mockObjectField("Color", "color");

		List<ObjectEntry> objectEntries = ListUtil.fromArray(
			_mockPIMFieldMappingObjectEntry(
				"catalogExternalReferenceCode", StringPool.BLANK, "catalog",
				"dynamicValue", StringPool.BLANK),
			_mockPIMFieldMappingObjectEntry(
				"name", StringPool.BLANK, "title", "dynamicValue",
				StringPool.BLANK),
			_mockPIMFieldMappingObjectEntry(
				"productOptions", StringPool.BLANK, "color", "dynamicValue",
				StringPool.BLANK),
			_mockPIMFieldMappingObjectEntry(
				"productType", StringPool.BLANK, StringPool.BLANK, "fixedValue",
				"simple"),
			_mockPIMFieldMappingObjectEntry(
				"skus[].sku", StringPool.BLANK, "sku", "dynamicValue",
				StringPool.BLANK));

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			_execute(
				_pimConnectorConfigurationValues, objectEntries,
				Collections.<String, ObjectEntry>emptyMap(),
				HashMapBuilder.put(
					"SKU-1",
					Arrays.asList(
						_mockPIMProductObjectEntry(
							"SKU-1",
							HashMapBuilder.<String, Serializable>put(
								"catalog", _CATALOG_EXTERNAL_REFERENCE_CODE_1
							).put(
								"color", RandomTestUtil.randomString()
							).build()))
				).put(
					"SKU-2",
					Arrays.asList(
						_mockPIMProductObjectEntry(
							"SKU-2",
							HashMapBuilder.<String, Serializable>put(
								"catalog", _CATALOG_EXTERNAL_REFERENCE_CODE_2
							).put(
								"color", RandomTestUtil.randomString()
							).build()))
				).build()));

		Assert.assertEquals(
			"BATCH-1", jsonObject.getString("batchExternalReferenceCode"));
		Assert.assertEquals("INITIAL", jsonObject.getString("status"));

		Http.Options options = _getOptions("/o/oauth2/token");

		Assert.assertEquals(
			"https://example.com/o/oauth2/token", options.getLocation());

		options = _getOptions("/options/by-externalReferenceCode/color");

		Assert.assertEquals(Http.Method.PUT, options.getMethod());

		Http.Body body = options.getBody();

		JSONObject optionJSONObject = JSONFactoryUtil.createJSONObject(
			body.getContent());

		Assert.assertEquals("select", optionJSONObject.getString("fieldType"));
		Assert.assertEquals("color", optionJSONObject.getString("key"));
		Assert.assertTrue(optionJSONObject.getBoolean("skuContributor"));

		JSONObject nameJSONObject = optionJSONObject.getJSONObject("name");

		Assert.assertEquals("Color", nameJSONObject.getString("en_US"));

		options = _getOptions("/import-task");

		Assert.assertEquals(Http.Method.POST, options.getMethod());
		Assert.assertEquals(
			StringBundler.concat(
				"https://example.com/o/headless-batch-engine/v1.0/import-task",
				"/com.liferay.headless.commerce.admin.catalog.dto.v1_0.Product",
				"?createStrategy=UPSERT&importStrategy=ON_ERROR_CONTINUE"),
			options.getLocation());

		body = options.getBody();

		JSONArray jsonArray = JSONFactoryUtil.createJSONArray(
			body.getContent());

		Assert.assertEquals(jsonArray.toString(), 2, jsonArray.length());

		Set<String> catalogExternalReferenceCodes = new HashSet<>();

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject productJSONObject = jsonArray.getJSONObject(i);

			catalogExternalReferenceCodes.add(
				productJSONObject.getString("catalogExternalReferenceCode"));
		}

		Assert.assertEquals(
			SetUtil.fromArray(
				_CATALOG_EXTERNAL_REFERENCE_CODE_1,
				_CATALOG_EXTERNAL_REFERENCE_CODE_2),
			catalogExternalReferenceCodes);

		jsonArray = jsonObject.getJSONArray("log");

		Assert.assertEquals(jsonArray.toString(), 3, jsonArray.length());
	}

	private void _testExecuteWithCategories() throws Exception {
		AssetVocabulary assetVocabulary = _mockAssetVocabulary(
			RandomTestUtil.randomString(),
			AssetVocabularyConstants.VISIBILITY_TYPE_PUBLIC);

		AssetCategory assetCategory1 = _mockAssetCategory(
			assetVocabulary, RandomTestUtil.randomString());

		AssetCategory assetCategory2 = _mockAssetCategory(
			assetVocabulary, RandomTestUtil.randomString(), assetCategory1);

		AssetCategory assetCategory3 = _mockAssetCategory(
			assetVocabulary, RandomTestUtil.randomString(), assetCategory2,
			assetCategory1);

		ObjectEntry pimProductObjectEntry1 = _mockPIMProductObjectEntry(
			"SKU-1", Collections.<String, Serializable>emptyMap());

		_mockAssetCategories(
			pimProductObjectEntry1, assetCategory3,
			_mockAssetCategory(
				_mockAssetVocabulary(
					RandomTestUtil.randomString(),
					AssetVocabularyConstants.VISIBILITY_TYPE_INTERNAL),
				RandomTestUtil.randomString()));

		ObjectEntry pimProductObjectEntry2 = _mockPIMProductObjectEntry(
			"SKU-2", Collections.<String, Serializable>emptyMap());

		_mockAssetCategories(
			pimProductObjectEntry2,
			_mockAssetCategory(assetVocabulary, RandomTestUtil.randomString()));

		List<ObjectEntry> pimFieldMappingObjectEntries =
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"categories", StringPool.BLANK, StringPool.BLANK,
					"categories", StringPool.BLANK));

		JSONObject jsonObject1 = _getProductJSONObject(
			"SKU-1", pimFieldMappingObjectEntries,
			Collections.<String, ObjectEntry>emptyMap(), pimProductObjectEntry1,
			pimProductObjectEntry2);

		JSONArray jsonArray = jsonObject1.getJSONArray("categories");

		JSONObject categoryJSONObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(
			assetCategory3.getExternalReferenceCode(),
			categoryJSONObject.getString("externalReferenceCode"));

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());

		Assert.assertEquals(
			Arrays.asList(
				"PUT /taxonomy-vocabularies/by-external-reference-code/" +
					assetVocabulary.getExternalReferenceCode(),
				"PUT /taxonomy-categories/by-external-reference-code/" +
					assetCategory1.getExternalReferenceCode(),
				"PUT /taxonomy-categories/by-external-reference-code/" +
					assetCategory2.getExternalReferenceCode(),
				"PUT /taxonomy-categories/by-external-reference-code/" +
					assetCategory3.getExternalReferenceCode()),
			_getTaxonomyRequestPaths());

		jsonObject1 = _getRequestBodyJSONObject(
			"/taxonomy-vocabularies/by-external-reference-code/" +
				assetVocabulary.getExternalReferenceCode());

		Assert.assertTrue(jsonObject1.getBoolean("multiValued"));
		Assert.assertEquals(
			assetVocabulary.getTitle(LocaleUtil.US),
			jsonObject1.getString("name"));
		Assert.assertEquals("Anyone", jsonObject1.getString("viewableBy"));
		Assert.assertEquals("PUBLIC", jsonObject1.getString("visibilityType"));

		jsonObject1 = _getRequestBodyJSONObject(
			"/taxonomy-categories/by-external-reference-code/" +
				assetCategory1.getExternalReferenceCode());

		Assert.assertEquals(
			assetCategory1.getTitle(LocaleUtil.US),
			jsonObject1.getString("name"));

		JSONObject jsonObject2 = jsonObject1.getJSONObject(
			"parentTaxonomyCategory");

		Assert.assertEquals(
			AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
			jsonObject2.getLong("id"));

		jsonObject2 = jsonObject1.getJSONObject("parentTaxonomyVocabulary");

		Assert.assertEquals(
			assetVocabulary.getExternalReferenceCode(),
			jsonObject2.getString("externalReferenceCode"));

		Assert.assertEquals("Anyone", jsonObject1.getString("viewableBy"));

		jsonObject1 = _getRequestBodyJSONObject(
			"/taxonomy-categories/by-external-reference-code/" +
				assetCategory2.getExternalReferenceCode());

		jsonObject2 = jsonObject1.getJSONObject("parentTaxonomyCategory");

		Assert.assertEquals(
			assetCategory1.getExternalReferenceCode(),
			jsonObject2.getString("externalReferenceCode"));

		jsonObject1 = _getRequestBodyJSONObject(
			"/taxonomy-categories/by-external-reference-code/" +
				assetCategory3.getExternalReferenceCode());

		jsonObject2 = jsonObject1.getJSONObject("parentTaxonomyCategory");

		Assert.assertEquals(
			assetCategory2.getExternalReferenceCode(),
			jsonObject2.getString("externalReferenceCode"));

		pimProductObjectEntry1 = _mockPIMProductObjectEntry(
			"SKU-1", Collections.<String, Serializable>emptyMap());

		_mockAssetCategories(pimProductObjectEntry1);

		jsonObject1 = _getProductJSONObject(
			"SKU-1", pimFieldMappingObjectEntries,
			Collections.<String, ObjectEntry>emptyMap(),
			pimProductObjectEntry1);

		jsonArray = jsonObject1.getJSONArray("categories");

		Assert.assertEquals(jsonArray.toString(), 0, jsonArray.length());

		Assert.assertEquals(
			Collections.emptyList(), _getTaxonomyRequestPaths());
	}

	private void _testExecuteWithErrors() throws Exception {
		Map<String, List<ObjectEntry>> pimProductObjectEntriesMap =
			HashMapBuilder.<String, List<ObjectEntry>>put(
				"SKU-1",
				Arrays.asList(
					_mockPIMProductObjectEntry(
						"SKU-1", Collections.<String, Serializable>emptyMap()))
			).build();
		List<ObjectEntry> requiredObjectEntries = _getRequiredObjectEntries();

		_assertPIMConnectorException(
			"enter-a-valid-url",
			() -> _execute(
				Collections.<String, Serializable>emptyMap(),
				requiredObjectEntries,
				Collections.<String, ObjectEntry>emptyMap(),
				pimProductObjectEntriesMap));
		_assertPIMConnectorException(
			"enter-a-valid-url",
			() -> _execute(
				HashMapBuilder.<String, Serializable>put(
					"url", "ftp://localhost"
				).build(),
				requiredObjectEntries,
				Collections.<String, ObjectEntry>emptyMap(),
				pimProductObjectEntriesMap));
		_assertPIMConnectorException(
			"enter-a-valid-url",
			() -> _execute(
				HashMapBuilder.<String, Serializable>put(
					"url", "http://"
				).build(),
				requiredObjectEntries,
				Collections.<String, ObjectEntry>emptyMap(),
				pimProductObjectEntriesMap));
		_assertPIMConnectorException(
			"enter-a-valid-url",
			() -> _execute(
				HashMapBuilder.<String, Serializable>put(
					"url", "localhost"
				).build(),
				requiredObjectEntries,
				Collections.<String, ObjectEntry>emptyMap(),
				pimProductObjectEntriesMap));

		Assert.assertTrue(_options.isEmpty());

		Mockito.when(
			_http.URLtoString(Mockito.any(Http.Options.class))
		).thenAnswer(
			invocationOnMock -> {
				Http.Options options = invocationOnMock.getArgument(
					0, Http.Options.class);

				_options.add(options);

				Http.Response response = options.getResponse();

				response.setResponseCode(200);

				String location = options.getLocation();

				if (location.endsWith("/o/oauth2/token")) {
					return JSONUtil.put(
						"access_token", "TOKEN"
					).toString();
				}

				if (location.contains("/import-task")) {
					return "<html>Login</html>";
				}

				return "{}";
			}
		);

		PIMConnectorException pimConnectorException =
			_assertPIMConnectorException(
				"an-unexpected-error-occurred",
				() -> _execute(
					_pimConnectorConfigurationValues,
					_getRequiredObjectEntries(),
					Collections.<String, ObjectEntry>emptyMap(),
					HashMapBuilder.put(
						"SKU-1",
						Arrays.asList(
							_mockPIMProductObjectEntry(
								"SKU-1",
								HashMapBuilder.<String, Serializable>put(
									"sku", "SKU-1"
								).put(
									"title", RandomTestUtil.randomString()
								).build()))
					).build()));

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			pimConnectorException.getOutput());

		JSONArray jsonArray = jsonObject.getJSONArray("log");

		JSONObject logJSONObject = jsonArray.getJSONObject(1);

		JSONObject responseJSONObject = logJSONObject.getJSONObject("response");

		Assert.assertEquals(
			"<html>Login</html>", responseJSONObject.getString("body"));

		Assert.assertEquals(jsonArray.toString(), 2, jsonArray.length());

		_mockHttp(Collections.emptyMap());

		_mockHttp(
			HashMapBuilder.put(
				"/import-task", 500
			).build());

		pimConnectorException = _assertPIMConnectorException(
			"the-remote-instance-returned-an-error",
			() -> _getProductJSONObject(
				"SKU-1", _getRequiredObjectEntries(),
				Collections.<String, ObjectEntry>emptyMap(),
				_mockPIMProductObjectEntry(
					"SKU-1", Collections.<String, Serializable>emptyMap())));

		jsonObject = JSONFactoryUtil.createJSONObject(
			pimConnectorException.getOutput());

		jsonArray = jsonObject.getJSONArray("log");

		Assert.assertEquals(jsonArray.toString(), 2, jsonArray.length());

		_mockHttp(
			HashMapBuilder.put(
				"/taxonomy-categories", 500
			).build());

		ObjectEntry pimProductObjectEntry = _mockPIMProductObjectEntry(
			"SKU-1", Collections.<String, Serializable>emptyMap());

		_mockAssetCategories(
			pimProductObjectEntry,
			_mockAssetCategory(
				_mockAssetVocabulary(
					RandomTestUtil.randomString(),
					AssetVocabularyConstants.VISIBILITY_TYPE_PUBLIC),
				RandomTestUtil.randomString()));

		_assertPIMConnectorException(
			"the-remote-instance-returned-an-error",
			() -> _execute(
				_pimConnectorConfigurationValues,
				_getRequiredObjectEntries(
					_mockPIMFieldMappingObjectEntry(
						"categories", StringPool.BLANK, StringPool.BLANK,
						"categories", StringPool.BLANK)),
				Collections.<String, ObjectEntry>emptyMap(),
				HashMapBuilder.put(
					"SKU-1", Arrays.asList(pimProductObjectEntry)
				).build()));

		Assert.assertFalse(
			ListUtil.exists(
				_options,
				options -> {
					String location = options.getLocation();

					return location.contains("/import-task");
				}));

		_mockHttp(Collections.emptyMap());
	}

	private void _testExecuteWithFieldMappingRules() throws Exception {
		_htmlParserUtilMockedStatic.when(
			() -> HtmlParserUtil.extractText("<br>")
		).thenReturn(
			StringPool.BLANK
		);

		JSONObject jsonObject1 = _getProductJSONObject(
			"SKU-1",
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"description", StringPool.BLANK, "description",
					"dynamicValue", StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"name", StringPool.BLANK, "sku", "dynamicValue",
					StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"productOptions", StringPool.BLANK, "color", "dynamicValue",
					StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"productSpecifications", StringPool.BLANK, "material",
					"dynamicValue", StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"tags", StringPool.BLANK, StringPool.BLANK, "fixedValue",
					"Home Office"),
				_mockPIMFieldMappingObjectEntry(
					"tags", StringPool.BLANK, StringPool.BLANK, "fixedValue",
					"Summer Sale")),
			HashMapBuilder.put(
				"description",
				_mockPIMFieldMappingRuleObjectEntry(
					HashMapBuilder.<String, Serializable>put(
						"stripHTMLTags", true
					).build())
			).put(
				"name",
				_mockPIMFieldMappingRuleObjectEntry(
					HashMapBuilder.<String, Serializable>put(
						"textCase", "upper"
					).build())
			).put(
				"productOptions",
				_mockPIMFieldMappingRuleObjectEntry(
					HashMapBuilder.<String, Serializable>put(
						"trimWhitespace", true
					).build())
			).put(
				"productSpecifications",
				_mockPIMFieldMappingRuleObjectEntry(
					HashMapBuilder.<String, Serializable>put(
						"textCase", "upper"
					).build())
			).put(
				"tags",
				_mockPIMFieldMappingRuleObjectEntry(
					HashMapBuilder.<String, Serializable>put(
						"textCase", "lower"
					).put(
						"urlEncode", true
					).build())
			).build(),
			_mockPIMProductObjectEntry(
				"SKU-1",
				HashMapBuilder.<String, Serializable>put(
					"color", " Red "
				).put(
					"description", "<br>"
				).put(
					"material", "Cotton"
				).build()));

		Assert.assertFalse(
			jsonObject1.toString(), jsonObject1.has("description"));

		JSONObject jsonObject2 = jsonObject1.getJSONObject("name");

		Assert.assertEquals(
			"SKU-1 TITLE SKU-1", jsonObject2.getString("en_US"));

		JSONArray jsonArray = jsonObject1.getJSONArray("productOptions");

		jsonObject2 = jsonArray.getJSONObject(0);

		jsonArray = jsonObject2.getJSONArray("productOptionValues");

		jsonObject2 = jsonArray.getJSONObject(0);

		Assert.assertEquals("red", jsonObject2.getString("key"));

		jsonObject2 = jsonObject2.getJSONObject("name");

		Assert.assertEquals("Red", jsonObject2.getString("en_US"));

		jsonArray = jsonObject1.getJSONArray("productSpecifications");

		jsonObject2 = jsonArray.getJSONObject(0);

		jsonObject2 = jsonObject2.getJSONObject("value");

		Assert.assertEquals("COTTON", jsonObject2.getString("en_US"));

		jsonObject2 = _getSkuJSONObject(0, jsonObject1);

		jsonArray = jsonObject2.getJSONArray("skuOptions");

		jsonObject2 = jsonArray.getJSONObject(0);

		Assert.assertEquals("red", jsonObject2.getString("value"));

		Assert.assertEquals(
			Arrays.asList("home%20office", "summer%20sale"),
			JSONUtil.toStringList(jsonObject1.getJSONArray("tags")));
	}

	private void _testExecuteWithFirstNonemptySourceFieldMappingRule()
		throws Exception {

		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1",
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"name", StringPool.BLANK, "sku", "dynamicValue",
					StringPool.BLANK)),
			HashMapBuilder.put(
				"name",
				_mockPIMFieldMappingRuleObjectEntry(
					HashMapBuilder.<String, Serializable>put(
						"useFirstNonemptySource", true
					).build())
			).build(),
			_mockPIMProductObjectEntry(
				"SKU-1", Collections.<String, Serializable>emptyMap()));

		jsonObject = jsonObject.getJSONObject("name");

		Assert.assertEquals("SKU-1 title", jsonObject.getString("en_US"));
	}

	private void _testExecuteWithForeignStructureFixedValue() throws Exception {
		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1",
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"description", RandomTestUtil.randomString(),
					StringPool.BLANK, "fixedValue", "A shirt")),
			Collections.<String, ObjectEntry>emptyMap(),
			_mockPIMProductObjectEntry(
				"SKU-1", Collections.<String, Serializable>emptyMap()));

		Assert.assertFalse(
			jsonObject.toString(), jsonObject.has("description"));
	}

	private void _testExecuteWithImagesAndAttachments() throws Exception {
		_mockObjectField("Color", "color");

		_setUpRepeatableGroups("r_images", "image", "title");

		ObjectEntry pimProductObjectEntry1 = _mockPIMProductObjectEntry(
			RandomTestUtil.randomString(),
			HashMapBuilder.<String, Serializable>put(
				"color", "Red"
			).build());

		String externalReferenceCode1 = RandomTestUtil.randomString();
		String externalReferenceCode2 = RandomTestUtil.randomString();
		long fileEntryId1 = RandomTestUtil.randomLong();
		long fileEntryId2 = RandomTestUtil.randomLong();
		String title1 = RandomTestUtil.randomString();
		String title2 = RandomTestUtil.randomString();

		_setUpImageObjectEntries(
			pimProductObjectEntry1,
			_mockImageObjectEntry(
				externalReferenceCode2, fileEntryId2, 2, title2),
			_mockImageObjectEntry(
				externalReferenceCode1, fileEntryId1, 1, title1),
			_mockImageObjectEntry(
				RandomTestUtil.randomString(), 0, 3,
				RandomTestUtil.randomString()),
			_mockImageObjectEntry(
				RandomTestUtil.randomString(), RandomTestUtil.randomLong(), 4,
				RandomTestUtil.randomString()));

		long fileEntryId4 = RandomTestUtil.randomLong();
		String sku = RandomTestUtil.randomString();

		ObjectEntry pimProductObjectEntry2 = _mockPIMProductObjectEntry(
			sku,
			HashMapBuilder.<String, Serializable>put(
				"color", "Blue"
			).put(
				"manual", fileEntryId4
			).build());

		String externalReferenceCode3 = RandomTestUtil.randomString(75);
		long fileEntryId3 = RandomTestUtil.randomLong();

		_setUpImageObjectEntries(
			pimProductObjectEntry2,
			_mockImageObjectEntry(
				externalReferenceCode3, fileEntryId3, 5, StringPool.BLANK));

		byte[] bytes1 = _mockFileEntry(
			RandomTestUtil.randomString(), fileEntryId1, "image/png");
		byte[] bytes2 = _mockFileEntry(
			RandomTestUtil.randomString(), fileEntryId2, "image/jpeg");

		String fileName3 = RandomTestUtil.randomString();

		byte[] bytes3 = _mockFileEntry(fileName3, fileEntryId3, "image/png");

		String fileName4 = RandomTestUtil.randomString();

		byte[] bytes4 = _mockFileEntry(
			fileName4, fileEntryId4, "application/pdf");

		String productExternalReferenceCode = RandomTestUtil.randomString();

		JSONObject jsonObject = _getProductJSONObject(
			productExternalReferenceCode,
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"attachments[].src", StringPool.BLANK, "manual",
					"dynamicValue", StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"images[].src", StringPool.BLANK, "r_images/image",
					"dynamicValue", StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"images[].title", StringPool.BLANK, "r_images/title",
					"dynamicValue", StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"productOptions", StringPool.BLANK, "color", "dynamicValue",
					StringPool.BLANK)),
			Collections.<String, ObjectEntry>emptyMap(), pimProductObjectEntry1,
			pimProductObjectEntry2);

		JSONArray jsonArray = jsonObject.getJSONArray("images");

		Assert.assertEquals(jsonArray.toString(), 3, jsonArray.length());

		_assertAttachmentJSONObject(
			bytes1, "image/png",
			productExternalReferenceCode + "-" + externalReferenceCode1,
			jsonArray.getJSONObject(0), "red", 0, title1);
		_assertAttachmentJSONObject(
			bytes2, "image/jpeg",
			productExternalReferenceCode + "-" + externalReferenceCode2,
			jsonArray.getJSONObject(1), "red", 1, title2);

		String longExternalReferenceCode =
			productExternalReferenceCode + "-" + externalReferenceCode3;

		_assertAttachmentJSONObject(
			bytes3, "image/png",
			PortalUUIDUtil.generate(longExternalReferenceCode.getBytes()),
			jsonArray.getJSONObject(2), "blue", 2, fileName3);

		jsonArray = jsonObject.getJSONArray("attachments");

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());

		_assertAttachmentJSONObject(
			bytes4, "application/pdf",
			StringBundler.concat(
				productExternalReferenceCode, "-", sku, "-manual"),
			jsonArray.getJSONObject(0), "blue", 0, fileName4);
	}

	private void _testExecuteWithInvalidStructureFieldMapping()
		throws Exception {

		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1",
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"description", RandomTestUtil.randomString(), "description",
					"dynamicValue", StringPool.BLANK)),
			Collections.<String, ObjectEntry>emptyMap(),
			_mockPIMProductObjectEntry(
				"SKU-1",
				HashMapBuilder.<String, Serializable>put(
					"description", "A red shirt"
				).build()));

		Assert.assertFalse(
			jsonObject.toString(), jsonObject.has("description"));
	}

	private void _testExecuteWithJoinedValues() throws Exception {
		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1",
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"name", _CLASS_NAME, "sku", "dynamicValue",
					StringPool.BLANK)),
			Collections.<String, ObjectEntry>emptyMap(),
			_mockPIMProductObjectEntry(
				"SKU-1", Collections.<String, Serializable>emptyMap()));

		JSONObject nameJSONObject = jsonObject.getJSONObject("name");

		Assert.assertEquals("SKU-1", nameJSONObject.getString("en_US"));
	}

	private void _testExecuteWithPicklistProductOptions() throws Exception {
		ObjectField objectField = Mockito.mock(ObjectField.class);

		Mockito.when(
			objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_PICKLIST)
		).thenReturn(
			true
		);

		Mockito.when(
			objectField.getListTypeDefinitionId()
		).thenReturn(
			_LIST_TYPE_DEFINITION_ID
		);

		_objectFieldLocalServiceUtilMockedStatic.when(
			() -> ObjectFieldLocalServiceUtil.fetchObjectField(
				_OBJECT_DEFINITION_ID, "size")
		).thenReturn(
			objectField
		);

		ListTypeEntry listTypeEntry = Mockito.mock(ListTypeEntry.class);

		Mockito.when(
			listTypeEntry.getKey()
		).thenReturn(
			"extraLarge"
		);

		Mockito.when(
			listTypeEntry.getName(LocaleUtil.US)
		).thenReturn(
			"Extra Large"
		);

		_listTypeEntryLocalServiceUtilMockedStatic.when(
			() -> ListTypeEntryLocalServiceUtil.fetchListTypeEntry(
				_LIST_TYPE_DEFINITION_ID, "extraLarge")
		).thenReturn(
			listTypeEntry
		);

		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1",
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"productOptions", StringPool.BLANK, "size", "dynamicValue",
					StringPool.BLANK)),
			Collections.<String, ObjectEntry>emptyMap(),
			_mockPIMProductObjectEntry(
				"SKU-1",
				HashMapBuilder.<String, Serializable>put(
					"size", "extraLarge"
				).build()));

		JSONArray jsonArray = jsonObject.getJSONArray("productOptions");

		JSONObject productOptionJSONObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());

		jsonArray = productOptionJSONObject.getJSONArray("productOptionValues");

		JSONObject productOptionValueJSONObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(
			"extralarge", productOptionValueJSONObject.getString("key"));

		JSONObject nameJSONObject = productOptionValueJSONObject.getJSONObject(
			"name");

		Assert.assertEquals("Extra Large", nameJSONObject.getString("en_US"));

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());

		JSONObject skuJSONObject = _getSkuJSONObject(0, jsonObject);

		jsonArray = skuJSONObject.getJSONArray("skuOptions");

		JSONObject skuOptionJSONObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(
			"extralarge", skuOptionJSONObject.getString("value"));

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());
	}

	private void _testExecuteWithPicklistProductSpecification()
		throws Exception {

		ObjectField objectField = Mockito.mock(ObjectField.class);

		Mockito.when(
			objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_PICKLIST)
		).thenReturn(
			true
		);

		Mockito.when(
			objectField.getLabel(LocaleUtil.US)
		).thenReturn(
			"Size"
		);

		Mockito.when(
			objectField.getListTypeDefinitionId()
		).thenReturn(
			_LIST_TYPE_DEFINITION_ID
		);

		_objectFieldLocalServiceUtilMockedStatic.when(
			() -> ObjectFieldLocalServiceUtil.fetchObjectField(
				_OBJECT_DEFINITION_ID, "size")
		).thenReturn(
			objectField
		);

		ListTypeEntry listTypeEntry = Mockito.mock(ListTypeEntry.class);

		Mockito.when(
			listTypeEntry.getName(LocaleUtil.US)
		).thenReturn(
			"Small"
		);

		_listTypeEntryLocalServiceUtilMockedStatic.when(
			() -> ListTypeEntryLocalServiceUtil.fetchListTypeEntry(
				_LIST_TYPE_DEFINITION_ID, "small")
		).thenReturn(
			listTypeEntry
		);

		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1",
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"productSpecifications", StringPool.BLANK, "size",
					"dynamicValue", StringPool.BLANK)),
			Collections.<String, ObjectEntry>emptyMap(),
			_mockPIMProductObjectEntry(
				"SKU-1",
				HashMapBuilder.<String, Serializable>put(
					"size", "small"
				).build()));

		JSONArray jsonArray = jsonObject.getJSONArray("productSpecifications");

		jsonObject = jsonArray.getJSONObject(0);

		JSONObject valueJSONObject = jsonObject.getJSONObject("value");

		Assert.assertEquals("Small", valueJSONObject.getString("en_US"));

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());
	}

	private void _testExecuteWithProductOptions() throws Exception {
		_mockObjectField("Color", "color");

		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1",
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"productOptions", StringPool.BLANK, "color", "dynamicValue",
					StringPool.BLANK)),
			Collections.<String, ObjectEntry>emptyMap(),
			_mockPIMProductObjectEntry(
				"SKU-1",
				HashMapBuilder.<String, Serializable>put(
					"color", "Red"
				).build()),
			_mockPIMProductObjectEntry(
				"SKU-2",
				HashMapBuilder.<String, Serializable>put(
					"color", "Blue"
				).build()));

		JSONArray jsonArray = jsonObject.getJSONArray("productOptions");

		JSONObject productOptionJSONObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(
			"select", productOptionJSONObject.getString("fieldType"));
		Assert.assertEquals("color", productOptionJSONObject.getString("key"));
		Assert.assertEquals(
			"color",
			productOptionJSONObject.getString("optionExternalReferenceCode"));
		Assert.assertEquals(
			_OPTION_ID, productOptionJSONObject.getLong("optionId"));
		Assert.assertTrue(productOptionJSONObject.getBoolean("skuContributor"));

		JSONObject nameJSONObject = productOptionJSONObject.getJSONObject(
			"name");

		Assert.assertEquals("Color", nameJSONObject.getString("en_US"));

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());

		jsonArray = productOptionJSONObject.getJSONArray("productOptionValues");

		JSONObject productOptionValueJSONObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(
			"red", productOptionValueJSONObject.getString("key"));
		Assert.assertEquals(0, productOptionValueJSONObject.getInt("quantity"));

		productOptionValueJSONObject = jsonArray.getJSONObject(1);

		Assert.assertEquals(
			"blue", productOptionValueJSONObject.getString("key"));

		Assert.assertEquals(jsonArray.toString(), 2, jsonArray.length());

		jsonArray = _getSkuJSONObject(
			0, jsonObject
		).getJSONArray(
			"skuOptions"
		);

		JSONObject skuOptionJSONObject = jsonArray.getJSONObject(0);

		Assert.assertEquals("color", skuOptionJSONObject.getString("key"));
		Assert.assertEquals("red", skuOptionJSONObject.getString("value"));

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());
	}

	private void _testExecuteWithProductSpecifications() throws Exception {
		_mockObjectField("Color", "color");

		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1",
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"productSpecifications", StringPool.BLANK, "color",
					"dynamicValue", StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"productSpecifications", StringPool.BLANK, "color",
					"dynamicValue", StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"productSpecifications", StringPool.BLANK, StringPool.BLANK,
					"fixedValue", "Red")),
			Collections.<String, ObjectEntry>emptyMap(),
			_mockPIMProductObjectEntry(
				"SKU-1",
				HashMapBuilder.<String, Serializable>put(
					"color", "Red"
				).build()));

		JSONArray jsonArray = jsonObject.getJSONArray("productSpecifications");

		JSONObject productSpecificationJSONObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(
			0, productSpecificationJSONObject.getInt("priority"));
		Assert.assertEquals(
			"color",
			productSpecificationJSONObject.getString("specificationKey"));

		JSONObject labelJSONObject =
			productSpecificationJSONObject.getJSONObject("label");

		Assert.assertEquals("Color", labelJSONObject.getString("en_US"));

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());
	}

	private void _testExecuteWithRepeatableGroupFieldMappings()
		throws Exception {

		_setUpRepeatableGroups("r_images", "title");

		ObjectEntry pimProductObjectEntry = _mockPIMProductObjectEntry(
			"SKU-1",
			HashMapBuilder.<String, Serializable>put(
				"description", StringPool.BLANK
			).build());

		long groupId = RandomTestUtil.randomLong();

		Mockito.when(
			pimProductObjectEntry.getGroupId()
		).thenReturn(
			groupId
		);

		long objectEntryId = RandomTestUtil.randomLong();

		Mockito.when(
			pimProductObjectEntry.getObjectEntryId()
		).thenReturn(
			objectEntryId
		);

		List<ObjectEntry> repeatableGroupObjectEntries = Arrays.asList(
			_mockRepeatableGroupObjectEntry(
				1, Collections.singletonMap("title", "Front")),
			_mockRepeatableGroupObjectEntry(
				2, Collections.singletonMap("title", StringPool.BLANK)),
			_mockRepeatableGroupObjectEntry(
				3, Collections.singletonMap("title", "Back")));

		_objectEntryLocalServiceUtilMockedStatic.when(
			() -> ObjectEntryLocalServiceUtil.getRelatedObjectEntries(
				groupId, _OBJECT_RELATIONSHIP_ID, null, false, objectEntryId,
				true, null, QueryUtil.ALL_POS, QueryUtil.ALL_POS, null)
		).thenReturn(
			repeatableGroupObjectEntries
		);

		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1",
			ListUtil.fromArray(
				_mockPIMFieldMappingObjectEntry(
					"catalogExternalReferenceCode", StringPool.BLANK,
					StringPool.BLANK, "fixedValue",
					_CATALOG_EXTERNAL_REFERENCE_CODE_1),
				_mockPIMFieldMappingObjectEntry(
					"name", StringPool.BLANK, "r_images/title", "dynamicValue",
					StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"productOptions", StringPool.BLANK, "r_images/title",
					"dynamicValue", StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"productType", StringPool.BLANK, StringPool.BLANK,
					"fixedValue", "simple"),
				_mockPIMFieldMappingObjectEntry(
					"skus[].sku", StringPool.BLANK, "sku", "dynamicValue",
					StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"tags", StringPool.BLANK, "description", "dynamicValue",
					StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"tags", StringPool.BLANK, "r_deleted/title", "dynamicValue",
					StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"tags", StringPool.BLANK, "r_images/deleted",
					"dynamicValue", StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"tags", StringPool.BLANK, "r_images/title", "dynamicValue",
					StringPool.BLANK)),
			Collections.<String, ObjectEntry>emptyMap(), pimProductObjectEntry);

		JSONObject nameJSONObject = jsonObject.getJSONObject("name");

		Assert.assertEquals("Front Back", nameJSONObject.getString("en_US"));

		JSONArray jsonArray = jsonObject.getJSONArray("productOptions");

		JSONObject productOptionJSONObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(
			"r_images-title", productOptionJSONObject.getString("key"));
		Assert.assertEquals(
			"r_images-title",
			productOptionJSONObject.getString("optionExternalReferenceCode"));

		JSONArray productOptionValuesJSONArray =
			productOptionJSONObject.getJSONArray("productOptionValues");

		JSONObject productOptionValueJSONObject =
			productOptionValuesJSONArray.getJSONObject(0);

		Assert.assertEquals(
			"front", productOptionValueJSONObject.getString("key"));

		productOptionValueJSONObject =
			productOptionValuesJSONArray.getJSONObject(1);

		Assert.assertEquals(
			"back", productOptionValueJSONObject.getString("key"));

		Assert.assertEquals(
			productOptionValuesJSONArray.toString(), 2,
			productOptionValuesJSONArray.length());
		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());

		JSONObject skuJSONObject = _getSkuJSONObject(0, jsonObject);

		jsonArray = skuJSONObject.getJSONArray("skuOptions");

		JSONObject skuOptionJSONObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(
			"r_images-title", skuOptionJSONObject.getString("key"));
		Assert.assertEquals("front", skuOptionJSONObject.getString("value"));

		Assert.assertEquals(jsonArray.toString(), 1, jsonArray.length());

		Assert.assertEquals(
			JSONUtil.putAll(
				"Front", "Back"
			).toString(),
			String.valueOf(jsonObject.getJSONArray("tags")));
	}

	private void _testExecuteWithTags() throws Exception {
		String assetTagName1 = RandomTestUtil.randomString();
		String sourceFieldName = RandomTestUtil.randomString();

		ObjectEntry pimProductObjectEntry1 = _mockPIMProductObjectEntry(
			"SKU-1",
			HashMapBuilder.<String, Serializable>put(
				sourceFieldName, assetTagName1
			).build());

		String assetTagName2 = RandomTestUtil.randomString();

		_mockAssetTags(pimProductObjectEntry1, assetTagName1, assetTagName2);

		ObjectEntry pimProductObjectEntry2 = _mockPIMProductObjectEntry(
			"SKU-2", Collections.<String, Serializable>emptyMap());

		_mockAssetTags(pimProductObjectEntry2, RandomTestUtil.randomString());

		List<ObjectEntry> pimFieldMappingObjectEntries =
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"tags", StringPool.BLANK, sourceFieldName, "dynamicValue",
					StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"tags", StringPool.BLANK, StringPool.BLANK, "tags",
					StringPool.BLANK));

		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1", pimFieldMappingObjectEntries,
			Collections.<String, ObjectEntry>emptyMap(), pimProductObjectEntry1,
			pimProductObjectEntry2);

		Assert.assertEquals(
			Arrays.asList(assetTagName1, assetTagName2),
			JSONUtil.toStringList(jsonObject.getJSONArray("tags")));

		jsonObject = _getProductJSONObject(
			"SKU-1", pimFieldMappingObjectEntries,
			HashMapBuilder.put(
				"tags",
				_mockPIMFieldMappingRuleObjectEntry(
					HashMapBuilder.<String, Serializable>put(
						"useFirstNonemptySource", true
					).build())
			).build(),
			pimProductObjectEntry1);

		Assert.assertEquals(
			Collections.singletonList(assetTagName1),
			JSONUtil.toStringList(jsonObject.getJSONArray("tags")));

		pimProductObjectEntry1 = _mockPIMProductObjectEntry(
			"SKU-1", Collections.<String, Serializable>emptyMap());

		_mockAssetTags(pimProductObjectEntry1);

		jsonObject = _getProductJSONObject(
			"SKU-1",
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"tags", StringPool.BLANK, StringPool.BLANK, "tags",
					StringPool.BLANK)),
			Collections.<String, ObjectEntry>emptyMap(),
			pimProductObjectEntry1);

		JSONArray jsonArray = jsonObject.getJSONArray("tags");

		Assert.assertEquals(jsonArray.toString(), 0, jsonArray.length());
	}

	private void _testExecuteWithTrailingSlashURL() throws Exception {
		_execute(
			HashMapBuilder.<String, Serializable>put(
				"clientId", RandomTestUtil.randomString()
			).put(
				"clientSecret", RandomTestUtil.randomString()
			).put(
				"url", "https://example.com//"
			).build(),
			_getRequiredObjectEntries(),
			Collections.<String, ObjectEntry>emptyMap(),
			HashMapBuilder.put(
				"SKU-1",
				Arrays.asList(
					_mockPIMProductObjectEntry(
						"SKU-1",
						HashMapBuilder.<String, Serializable>put(
							"sku", "SKU-1"
						).put(
							"title", RandomTestUtil.randomString()
						).build()))
			).build());

		Http.Options options = _getOptions("/o/oauth2/token");

		Assert.assertEquals(
			"https://example.com/o/oauth2/token", options.getLocation());
	}

	private void _testExecuteWithVariantPIMLinks() throws Exception {
		JSONObject jsonObject = _getProductJSONObject(
			"CLUSTER-1", _getRequiredObjectEntries(),
			Collections.<String, ObjectEntry>emptyMap(),
			_mockPIMProductObjectEntry(
				"SKU-1", Collections.<String, Serializable>emptyMap()),
			_mockPIMProductObjectEntry(
				"SKU-2", Collections.<String, Serializable>emptyMap()));

		Assert.assertEquals(
			"CLUSTER-1", jsonObject.getString("externalReferenceCode"));

		JSONObject skuJSONObject = _getSkuJSONObject(0, jsonObject);

		Assert.assertEquals(
			"SKU-1", skuJSONObject.getString("externalReferenceCode"));
		Assert.assertEquals("SKU-1", skuJSONObject.getString("sku"));

		skuJSONObject = _getSkuJSONObject(1, jsonObject);

		Assert.assertEquals(
			"SKU-2", skuJSONObject.getString("externalReferenceCode"));
		Assert.assertEquals("SKU-2", skuJSONObject.getString("sku"));
	}

	private void _testExecuteWithVocabulary() throws Exception {
		String sourceFieldName = RandomTestUtil.randomString();
		String value1 = StringBundler.concat(
			RandomTestUtil.randomString(), StringPool.SLASH,
			RandomTestUtil.randomString());

		ObjectEntry pimProductObjectEntry = _mockPIMProductObjectEntry(
			"SKU-1",
			HashMapBuilder.<String, Serializable>put(
				sourceFieldName, value1
			).build());

		AssetVocabulary assetVocabulary = _mockAssetVocabulary(
			AssetVocabularyConstants.EXTERNAL_REFERENCE_CODE_TOPIC,
			AssetVocabularyConstants.VISIBILITY_TYPE_PUBLIC);

		AssetCategory assetCategory = _mockAssetCategory(
			assetVocabulary, RandomTestUtil.randomString());

		_mockAssetCategories(pimProductObjectEntry, assetCategory);

		Group group = Mockito.mock(Group.class);
		long groupId = RandomTestUtil.randomLong();

		Mockito.when(
			group.getGroupId()
		).thenReturn(
			groupId
		);

		Mockito.when(
			_groupLocalService.getCompanyGroup(Mockito.anyLong())
		).thenReturn(
			group
		);

		Mockito.when(
			_assetVocabularyLocalService.
				getAssetVocabularyByExternalReferenceCode(
					AssetVocabularyConstants.EXTERNAL_REFERENCE_CODE_TOPIC,
					groupId)
		).thenReturn(
			assetVocabulary
		);

		String value2 = StringUtil.toLowerCase(RandomTestUtil.randomString(76));

		List<ObjectEntry> pimFieldMappingObjectEntries =
			_getRequiredObjectEntries(
				_mockPIMFieldMappingObjectEntry(
					"categories", StringPool.BLANK, sourceFieldName,
					"dynamicValue", StringPool.BLANK),
				_mockPIMFieldMappingObjectEntry(
					"categories", StringPool.BLANK, StringPool.BLANK,
					"fixedValue", value2),
				_mockPIMFieldMappingObjectEntry(
					"categories", StringPool.BLANK, StringPool.BLANK,
					"categories", StringPool.BLANK));

		JSONObject jsonObject1 = _getProductJSONObject(
			"SKU-1", pimFieldMappingObjectEntries,
			HashMapBuilder.put(
				"categories",
				_mockPIMFieldMappingRuleObjectEntry(
					HashMapBuilder.<String, Serializable>put(
						"textCase", "upper"
					).build())
			).build(),
			pimProductObjectEntry);

		String externalReferenceCode1 = StringUtil.toLowerCase(
			StringUtil.replace(value1, CharPool.SLASH, CharPool.DASH));
		String externalReferenceCode2 = PortalUUIDUtil.generate(
			value2.getBytes());

		Assert.assertEquals(
			Arrays.asList(
				externalReferenceCode1, externalReferenceCode2,
				assetCategory.getExternalReferenceCode()),
			JSONUtil.toStringList(
				jsonObject1.getJSONArray("categories"),
				"externalReferenceCode"));

		Assert.assertEquals(
			SetUtil.fromArray(
				"GET /taxonomy-vocabularies/by-external-reference-code/L_TOPIC",
				"PUT /taxonomy-categories/by-external-reference-code/" +
					assetCategory.getExternalReferenceCode(),
				"PUT /taxonomy-categories/by-external-reference-code/" +
					externalReferenceCode1,
				"PUT /taxonomy-categories/by-external-reference-code/" +
					externalReferenceCode2),
			SetUtil.fromList(_getTaxonomyRequestPaths()));

		jsonObject1 = _getRequestBodyJSONObject(
			"/taxonomy-categories/by-external-reference-code/" +
				assetCategory.getExternalReferenceCode());

		Assert.assertEquals(
			assetCategory.getTitle(LocaleUtil.US),
			jsonObject1.getString("name"));

		jsonObject1 = _getRequestBodyJSONObject(
			"/taxonomy-categories/by-external-reference-code/" +
				externalReferenceCode1);

		Assert.assertEquals(
			StringUtil.toUpperCase(value1), jsonObject1.getString("name"));

		JSONObject jsonObject2 = jsonObject1.getJSONObject(
			"parentTaxonomyCategory");

		Assert.assertEquals(
			AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
			jsonObject2.getLong("id"));

		jsonObject2 = jsonObject1.getJSONObject("parentTaxonomyVocabulary");

		Assert.assertEquals(
			AssetVocabularyConstants.EXTERNAL_REFERENCE_CODE_TOPIC,
			jsonObject2.getString("externalReferenceCode"));

		Assert.assertEquals("Anyone", jsonObject1.getString("viewableBy"));

		_mockHttp(
			HashMapBuilder.put(
				"GET https://example.com/o/headless-admin-taxonomy", 404
			).build());

		jsonObject1 = _getProductJSONObject(
			"SKU-1", pimFieldMappingObjectEntries,
			HashMapBuilder.put(
				"categories",
				_mockPIMFieldMappingRuleObjectEntry(
					HashMapBuilder.<String, Serializable>put(
						"useFirstNonemptySource", true
					).build())
			).build(),
			_mockPIMProductObjectEntry(
				"SKU-1", Collections.<String, Serializable>emptyMap()));

		Assert.assertEquals(
			Collections.singletonList(externalReferenceCode2),
			JSONUtil.toStringList(
				jsonObject1.getJSONArray("categories"),
				"externalReferenceCode"));

		Assert.assertEquals(
			Arrays.asList(
				"GET /taxonomy-vocabularies/by-external-reference-code/L_TOPIC",
				"PUT /taxonomy-vocabularies/by-external-reference-code/L_TOPIC",
				"PUT /taxonomy-categories/by-external-reference-code/" +
					externalReferenceCode2),
			_getTaxonomyRequestPaths());

		_mockHttp(Collections.emptyMap());
	}

	private void _testExecuteWithoutUnitOfMeasure() throws Exception {
		JSONObject jsonObject = _getProductJSONObject(
			"SKU-1", _getRequiredObjectEntries(),
			Collections.<String, ObjectEntry>emptyMap(),
			_mockPIMProductObjectEntry(
				"SKU-1", Collections.<String, Serializable>emptyMap()));

		JSONObject skuJSONObject = _getSkuJSONObject(0, jsonObject);

		Assert.assertFalse(
			skuJSONObject.toString(), skuJSONObject.has("skuUnitOfMeasures"));
	}

	private static final String _CATALOG_EXTERNAL_REFERENCE_CODE_1 =
		RandomTestUtil.randomString();

	private static final String _CATALOG_EXTERNAL_REFERENCE_CODE_2 =
		RandomTestUtil.randomString();

	private static final String _CLASS_NAME =
		"com.liferay.object.model.ObjectDefinition#PIMBasicProduct";

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _LIST_TYPE_DEFINITION_ID =
		RandomTestUtil.randomLong();

	private static final long _OBJECT_DEFINITION_ID =
		RandomTestUtil.randomLong();

	private static final long _OBJECT_DEFINITION_ID_REPEATABLE_GROUP =
		RandomTestUtil.randomLong();

	private static final long _OBJECT_FOLDER_ID = RandomTestUtil.randomLong();

	private static final long _OBJECT_RELATIONSHIP_ID =
		RandomTestUtil.randomLong();

	private static final long _OPTION_ID = RandomTestUtil.randomLong();

	private static final Map<String, Serializable>
		_pimConnectorConfigurationValues =
			HashMapBuilder.<String, Serializable>put(
				"clientId", RandomTestUtil.randomString()
			).put(
				"clientSecret", RandomTestUtil.randomString()
			).put(
				"url", "https://example.com"
			).build();

	private final AssetCategoryLocalService _assetCategoryLocalService =
		Mockito.mock(AssetCategoryLocalService.class);
	private final AssetTagLocalService _assetTagLocalService = Mockito.mock(
		AssetTagLocalService.class);
	private final AssetVocabularyLocalService _assetVocabularyLocalService =
		Mockito.mock(AssetVocabularyLocalService.class);
	private final DLAppLocalService _dlAppLocalService = Mockito.mock(
		DLAppLocalService.class);
	private final FriendlyURLNormalizer _friendlyURLNormalizer = Mockito.mock(
		FriendlyURLNormalizer.class);
	private final GroupLocalService _groupLocalService = Mockito.mock(
		GroupLocalService.class);
	private final MockedStatic<HtmlParserUtil> _htmlParserUtilMockedStatic =
		Mockito.mockStatic(HtmlParserUtil.class);
	private final Http _http = Mockito.mock(Http.class);
	private final Language _language = Mockito.mock(Language.class);
	private final LiferayCommercePIMConnector _liferayCommercePIMConnector =
		Mockito.spy(new LiferayCommercePIMConnector());
	private final MockedStatic<ListTypeEntryLocalServiceUtil>
		_listTypeEntryLocalServiceUtilMockedStatic = Mockito.mockStatic(
			ListTypeEntryLocalServiceUtil.class);
	private final MockedStatic<ModelHintsUtil> _modelHintsUtilMockedStatic =
		Mockito.mockStatic(ModelHintsUtil.class);
	private final ObjectDefinition _objectDefinition = Mockito.mock(
		ObjectDefinition.class);
	private final ObjectDefinitionLocalService _objectDefinitionLocalService =
		Mockito.mock(ObjectDefinitionLocalService.class);
	private final MockedStatic<ObjectDefinitionLocalServiceUtil>
		_objectDefinitionLocalServiceUtilMockedStatic = Mockito.mockStatic(
			ObjectDefinitionLocalServiceUtil.class);
	private final MockedStatic<ObjectEntryLocalServiceUtil>
		_objectEntryLocalServiceUtilMockedStatic = Mockito.mockStatic(
			ObjectEntryLocalServiceUtil.class);
	private final MockedStatic<ObjectFieldLocalServiceUtil>
		_objectFieldLocalServiceUtilMockedStatic = Mockito.mockStatic(
			ObjectFieldLocalServiceUtil.class);
	private final MockedStatic<ObjectFolderLocalServiceUtil>
		_objectFolderLocalServiceUtilMockedStatic = Mockito.mockStatic(
			ObjectFolderLocalServiceUtil.class);
	private final MockedStatic<ObjectRelationshipLocalServiceUtil>
		_objectRelationshipLocalServiceUtilMockedStatic = Mockito.mockStatic(
			ObjectRelationshipLocalServiceUtil.class);
	private final List<Http.Options> _options = new ArrayList<>();
	private final ObjectEntry _pimConnectorObjectEntry = Mockito.mock(
		ObjectEntry.class);

}