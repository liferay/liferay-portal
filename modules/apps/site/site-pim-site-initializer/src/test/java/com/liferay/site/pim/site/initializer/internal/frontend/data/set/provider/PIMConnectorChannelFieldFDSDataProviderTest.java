/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.pim.site.initializer.internal.frontend.data.set.provider;

import com.liferay.frontend.data.set.provider.search.FDSKeywords;
import com.liferay.frontend.data.set.provider.search.FDSPagination;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalServiceUtil;
import com.liferay.object.service.ObjectDefinitionService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryLocalServiceUtil;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectFieldLocalServiceUtil;
import com.liferay.object.service.ObjectFolderLocalServiceUtil;
import com.liferay.object.service.ObjectRelationshipLocalServiceUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.site.pim.site.initializer.connector.PIMConnector;
import com.liferay.site.pim.site.initializer.connector.PIMConnectorChannelField;
import com.liferay.site.pim.site.initializer.connector.PIMConnectorRegistry;
import com.liferay.site.pim.site.initializer.constants.PIMObjectDefinitionConstants;
import com.liferay.site.pim.site.initializer.constants.PIMObjectFolderConstants;
import com.liferay.site.pim.site.initializer.internal.frontend.data.set.model.PIMConnectorChannelFieldDisplay;

import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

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
public class PIMConnectorChannelFieldFDSDataProviderTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_pimConnectorChannelFieldFDSDataProvider,
			"_objectDefinitionService", _objectDefinitionService);
		ReflectionTestUtil.setFieldValue(
			_pimConnectorChannelFieldFDSDataProvider,
			"_objectEntryLocalService", _objectEntryLocalService);
		ReflectionTestUtil.setFieldValue(
			_pimConnectorChannelFieldFDSDataProvider,
			"_objectFieldLocalService", _objectFieldLocalService);
		ReflectionTestUtil.setFieldValue(
			_pimConnectorChannelFieldFDSDataProvider, "_pimConnectorRegistry",
			_pimConnectorRegistry);

		_httpServletRequest = Mockito.mock(HttpServletRequest.class);

		Mockito.when(
			_httpServletRequest.getParameter("editFieldMappingsURL")
		).thenReturn(
			"/web/pim/edit-field-mappings?objectEntryId=" + _OBJECT_ENTRY_ID
		);

		Mockito.when(
			_httpServletRequest.getParameter("objectEntryId")
		).thenReturn(
			String.valueOf(_OBJECT_ENTRY_ID)
		);

		ThemeDisplay themeDisplay = Mockito.mock(ThemeDisplay.class);

		Mockito.when(
			themeDisplay.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			themeDisplay.getLocale()
		).thenReturn(
			LocaleUtil.US
		);

		Mockito.when(
			_httpServletRequest.getAttribute(WebKeys.THEME_DISPLAY)
		).thenReturn(
			themeDisplay
		);

		LanguageUtil languageUtil = new LanguageUtil();

		Language language = Mockito.mock(Language.class);

		Mockito.when(
			language.format(
				Mockito.eq(LocaleUtil.US), Mockito.anyString(),
				Mockito.any(Object.class))
		).thenAnswer(
			invocationOnMock ->
				invocationOnMock.getArgument(1) + ": " +
					invocationOnMock.getArgument(2)
		);

		Mockito.when(
			language.get(Mockito.eq(LocaleUtil.US), Mockito.anyString())
		).thenAnswer(
			invocationOnMock -> invocationOnMock.getArgument(1)
		);

		languageUtil.setLanguage(language);

		_mockObjectDefinition(
			PIMObjectDefinitionConstants.
				EXTERNAL_REFERENCE_CODE_CONNECTOR_FIELD_MAPPING,
			"/pim/connector-field-mappings");
		_mockObjectDefinition(
			PIMObjectDefinitionConstants.
				EXTERNAL_REFERENCE_CODE_CONNECTOR_FIELD_MAPPING_RULE,
			"/pim/connector-field-mapping-rules");
		_mockObjectRelationship(
			"L_PIM_CONNECTOR_TO_PIM_CONNECTOR_FIELD_MAPPINGS",
			_PIM_FIELD_MAPPING_OBJECT_RELATIONSHIP_ID);
		_mockObjectRelationship(
			"L_PIM_CONNECTOR_TO_PIM_CONNECTOR_FIELD_MAPPING_RULES",
			_PIM_FIELD_MAPPING_RULE_OBJECT_RELATIONSHIP_ID);
		_mockPIMObjectDefinition();
	}

	@After
	public void tearDown() {
		_objectDefinitionLocalServiceUtilMockedStatic.close();
		_objectEntryLocalServiceUtilMockedStatic.close();
		_objectFieldLocalServiceUtilMockedStatic.close();
		_objectFolderLocalServiceUtilMockedStatic.close();
		_objectRelationshipLocalServiceUtilMockedStatic.close();
	}

	@Test
	public void testGetItems() throws Exception {
		Mockito.when(
			_objectEntryLocalService.fetchObjectEntry(_OBJECT_ENTRY_ID)
		).thenReturn(
			null
		);

		List<PIMConnectorChannelFieldDisplay> pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		Assert.assertTrue(
			pimConnectorChannelFieldDisplays.toString(),
			pimConnectorChannelFieldDisplays.isEmpty());

		_mockPIMConnectorObjectEntry();

		Mockito.when(
			_pimConnectorRegistry.getPIMConnector(_KEY)
		).thenReturn(
			null
		);

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		Assert.assertTrue(
			pimConnectorChannelFieldDisplays.toString(),
			pimConnectorChannelFieldDisplays.isEmpty());

		_mockPIMConnector();
		_mockPIMConnectorFieldMappingObjectEntries();

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		PIMConnectorChannelFieldDisplay pimConnectorChannelFieldDisplay =
			pimConnectorChannelFieldDisplays.get(0);

		Assert.assertEquals(
			"Name", pimConnectorChannelFieldDisplay.getChannelField());
		Assert.assertEquals(
			Collections.emptyList(),
			pimConnectorChannelFieldDisplay.getFieldMappingIds());
		Assert.assertFalse(pimConnectorChannelFieldDisplay.isMapped());
		Assert.assertTrue(pimConnectorChannelFieldDisplay.isRequired());

		Assert.assertEquals(
			pimConnectorChannelFieldDisplays.toString(), 2,
			pimConnectorChannelFieldDisplays.size());

		_mockPIMConnectorFieldMappingObjectEntries(
			_mockPIMConnectorFieldMappingObjectEntry(
				"skus[].sku", 1, 0, StringPool.BLANK, "sku", "dynamicValue",
				StringPool.BLANK));

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		pimConnectorChannelFieldDisplay = pimConnectorChannelFieldDisplays.get(
			1);

		Assert.assertEquals(
			"SKU", pimConnectorChannelFieldDisplay.getChannelField());
		Assert.assertEquals(
			"/web/pim/edit-field-mappings?objectEntryId=" + _OBJECT_ENTRY_ID +
				"&channelField=skus%5B%5D.sku",
			pimConnectorChannelFieldDisplay.getHref());
		Assert.assertTrue(pimConnectorChannelFieldDisplay.isMapped());
		Assert.assertEquals(
			Collections.singletonList("SKU"),
			pimConnectorChannelFieldDisplay.getSourceAttributes());

		_mockPIMConnectorFieldMappingObjectEntries(
			_mockPIMConnectorFieldMappingObjectEntry(
				"skus[].sku", 1, 0, StringPool.BLANK, StringPool.BLANK,
				"fixedValue", "ABC-1"));

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		pimConnectorChannelFieldDisplay = pimConnectorChannelFieldDisplays.get(
			1);

		Assert.assertEquals(
			"SKU", pimConnectorChannelFieldDisplay.getChannelField());
		Assert.assertTrue(pimConnectorChannelFieldDisplay.isMapped());
		Assert.assertEquals(
			Collections.singletonList("ABC-1"),
			pimConnectorChannelFieldDisplay.getSourceAttributes());

		_mockPIMConnectorFieldMappingObjectEntries(
			_mockPIMConnectorFieldMappingObjectEntry(
				"skus[].sku", 2, 2, StringPool.BLANK, StringPool.BLANK,
				"fixedValue", "ABC-1"),
			_mockPIMConnectorFieldMappingObjectEntry(
				"skus[].sku", 1, 1, StringPool.BLANK, "sku", "dynamicValue",
				StringPool.BLANK));

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		pimConnectorChannelFieldDisplay = pimConnectorChannelFieldDisplays.get(
			1);

		Assert.assertEquals(
			Arrays.asList(1L, 2L),
			pimConnectorChannelFieldDisplay.getFieldMappingIds());
		Assert.assertEquals(
			Arrays.asList("SKU", "ABC-1"),
			pimConnectorChannelFieldDisplay.getSourceAttributes());
		Assert.assertEquals(
			Collections.emptyList(),
			pimConnectorChannelFieldDisplay.getTransformationRules());

		_mockPIMConnectorFieldMappingRuleObjectEntries(
			_mockPIMConnectorFieldMappingRuleObjectEntry(
				"name", RandomTestUtil.randomLong(),
				HashMapBuilder.<String, Serializable>put(
					"textCase", "lower"
				).build()),
			_mockPIMConnectorFieldMappingRuleObjectEntry(
				"skus[].sku", 4,
				HashMapBuilder.<String, Serializable>put(
					"stripHTMLTags", true
				).put(
					"textCase", "upper"
				).put(
					"trimWhitespace", true
				).put(
					"truncateLength", 80
				).put(
					"urlEncode", true
				).put(
					"useFirstNonemptySource", true
				).build()));

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		pimConnectorChannelFieldDisplay = pimConnectorChannelFieldDisplays.get(
			0);

		Assert.assertEquals(
			Collections.singletonList("lowercase"),
			pimConnectorChannelFieldDisplay.getTransformationRules());

		pimConnectorChannelFieldDisplay = pimConnectorChannelFieldDisplays.get(
			1);

		Assert.assertEquals(
			"/o/pim/connector-field-mapping-rules",
			pimConnectorChannelFieldDisplay.getMappingRuleAPIURL());
		Assert.assertEquals(
			4, pimConnectorChannelFieldDisplay.getMappingRuleId());
		Assert.assertEquals(
			Arrays.asList(
				"strip-html-tags", "uppercase", "trim-whitespace",
				"truncate-x-characters: 80", "url-encode",
				"first-nonempty-source"),
			pimConnectorChannelFieldDisplay.getTransformationRules());
		Assert.assertTrue(
			pimConnectorChannelFieldDisplay.isUseFirstNonemptySource());

		_mockPIMConnectorFieldMappingObjectEntries(
			_mockPIMConnectorFieldMappingObjectEntry(
				"skus[].sku", 1, 0, _OBJECT_DEFINITION_CLASS_NAME, "sku",
				"dynamicValue", StringPool.BLANK));

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		pimConnectorChannelFieldDisplay = pimConnectorChannelFieldDisplays.get(
			1);

		Assert.assertEquals(
			Collections.singletonList("PIM Basic Product/SKU"),
			pimConnectorChannelFieldDisplay.getSourceAttributes());

		_mockPIMConnectorFieldMappingObjectEntries(
			_mockPIMConnectorFieldMappingObjectEntry(
				"skus[].sku", 1, 0, _OBJECT_DEFINITION_CLASS_NAME,
				StringPool.BLANK, "fixedValue", "ABC-1"));

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		pimConnectorChannelFieldDisplay = pimConnectorChannelFieldDisplays.get(
			1);

		Assert.assertEquals(
			Collections.singletonList("PIM Basic Product/ABC-1"),
			pimConnectorChannelFieldDisplay.getSourceAttributes());

		_mockPIMConnectorFieldMappingObjectEntries(
			_mockPIMConnectorFieldMappingObjectEntry(
				"skus[].sku", 1, 0, _OBJECT_DEFINITION_CLASS_NAME,
				StringPool.BLANK, "categories", StringPool.BLANK),
			_mockPIMConnectorFieldMappingObjectEntry(
				"skus[].sku", 2, 1, StringPool.BLANK, StringPool.BLANK, "tags",
				StringPool.BLANK));

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		pimConnectorChannelFieldDisplay = pimConnectorChannelFieldDisplays.get(
			1);

		Assert.assertTrue(pimConnectorChannelFieldDisplay.isMapped());
		Assert.assertEquals(
			Arrays.asList("PIM Basic Product/categories", "tags"),
			pimConnectorChannelFieldDisplay.getSourceAttributes());

		_mockRepeatableGroupObjectDefinition();

		_mockPIMConnectorFieldMappingObjectEntries(
			_mockPIMConnectorFieldMappingObjectEntry(
				"skus[].sku", 1, 0, StringPool.BLANK, "r_images/title",
				"dynamicValue", StringPool.BLANK),
			_mockPIMConnectorFieldMappingObjectEntry(
				"skus[].sku", 2, 1, _OBJECT_DEFINITION_CLASS_NAME,
				"r_images/title", "dynamicValue", StringPool.BLANK),
			_mockPIMConnectorFieldMappingObjectEntry(
				"skus[].sku", 3, 2, StringPool.BLANK, "r_deleted/title",
				"dynamicValue", StringPool.BLANK),
			_mockPIMConnectorFieldMappingObjectEntry(
				"skus[].sku", 4, 3, StringPool.BLANK,
				"r_images/r_images_c_productId", "dynamicValue",
				StringPool.BLANK));

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		pimConnectorChannelFieldDisplay = pimConnectorChannelFieldDisplays.get(
			1);

		Assert.assertEquals(
			Arrays.asList(
				"Images \u203A Title", "PIM Basic Product/Images \u203A Title",
				"r_deleted/title", "r_images/r_images_c_productId"),
			pimConnectorChannelFieldDisplay.getSourceAttributes());

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords("sku"), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		pimConnectorChannelFieldDisplay = pimConnectorChannelFieldDisplays.get(
			0);

		Assert.assertEquals(
			"SKU", pimConnectorChannelFieldDisplay.getChannelField());

		Assert.assertEquals(
			pimConnectorChannelFieldDisplays.toString(), 1,
			pimConnectorChannelFieldDisplays.size());

		Sort sort = Mockito.mock(Sort.class);

		Mockito.when(
			sort.getFieldName()
		).thenReturn(
			"channelField"
		);

		Mockito.when(
			sort.isReverse()
		).thenReturn(
			true
		);

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, sort);

		Assert.assertEquals(
			Arrays.asList("SKU", "Name"),
			TransformUtil.transform(
				pimConnectorChannelFieldDisplays,
				PIMConnectorChannelFieldDisplay::getChannelField));

		sort = Mockito.mock(Sort.class);

		Mockito.when(
			sort.getFieldName()
		).thenReturn(
			"required"
		);

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, sort);

		Assert.assertEquals(
			Arrays.asList("SKU", "Name"),
			TransformUtil.transform(
				pimConnectorChannelFieldDisplays,
				PIMConnectorChannelFieldDisplay::getChannelField));

		sort = Mockito.mock(Sort.class);

		Mockito.when(
			sort.getFieldName()
		).thenReturn(
			"transformationRules"
		);

		Mockito.when(
			sort.isReverse()
		).thenReturn(
			true
		);

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, sort);

		Assert.assertEquals(
			Arrays.asList("SKU", "Name"),
			TransformUtil.transform(
				pimConnectorChannelFieldDisplays,
				PIMConnectorChannelFieldDisplay::getChannelField));

		PIMConnector pimConnector = Mockito.mock(PIMConnector.class);

		Mockito.when(
			pimConnector.getPIMConnectorChannelFields()
		).thenReturn(
			Collections.singletonList(
				new PIMConnectorChannelField(
					"Tags", true, "tags", false,
					ObjectFieldConstants.BUSINESS_TYPE_TEXT))
		);

		Mockito.when(
			_pimConnectorRegistry.getPIMConnector(_KEY)
		).thenReturn(
			pimConnector
		);

		pimConnectorChannelFieldDisplays =
			_pimConnectorChannelFieldFDSDataProvider.getItems(
				_mockFDSKeywords(StringPool.BLANK), _mockFDSPagination(0, 20),
				_httpServletRequest, null);

		pimConnectorChannelFieldDisplay = pimConnectorChannelFieldDisplays.get(
			0);

		Assert.assertEquals(
			"Tags[]", pimConnectorChannelFieldDisplay.getChannelField());

		Assert.assertEquals(
			pimConnectorChannelFieldDisplays.toString(), 1,
			pimConnectorChannelFieldDisplays.size());
	}

	@Test
	public void testGetItemsCount() throws Exception {
		_mockPIMConnector();
		_mockPIMConnectorObjectEntry();

		Assert.assertEquals(
			2,
			_pimConnectorChannelFieldFDSDataProvider.getItemsCount(
				_mockFDSKeywords(StringPool.BLANK), _httpServletRequest));

		Assert.assertEquals(
			1,
			_pimConnectorChannelFieldFDSDataProvider.getItemsCount(
				_mockFDSKeywords("sku"), _httpServletRequest));

		_objectEntryLocalServiceUtilMockedStatic.verify(
			() -> ObjectEntryLocalServiceUtil.getRelatedObjectEntries(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.any(),
				Mockito.anyBoolean(), Mockito.anyLong(), Mockito.anyBoolean(),
				Mockito.any(), Mockito.anyInt(), Mockito.anyInt(),
				Mockito.any()),
			Mockito.never());

		Mockito.verify(
			_objectDefinitionService, Mockito.never()
		).getCMSObjectDefinitions(
			Mockito.anyLong(), Mockito.any()
		);
	}

	private FDSKeywords _mockFDSKeywords(String keywords) {
		FDSKeywords fdsKeywords = Mockito.mock(FDSKeywords.class);

		Mockito.when(
			fdsKeywords.getKeywords()
		).thenReturn(
			keywords
		);

		return fdsKeywords;
	}

	private FDSPagination _mockFDSPagination(
		int startPosition, int endPosition) {

		FDSPagination fdsPagination = Mockito.mock(FDSPagination.class);

		Mockito.when(
			fdsPagination.getEndPosition()
		).thenReturn(
			endPosition
		);

		Mockito.when(
			fdsPagination.getStartPosition()
		).thenReturn(
			startPosition
		);

		return fdsPagination;
	}

	private void _mockObjectDefinition(
		String externalReferenceCode, String restContextPath) {

		ObjectDefinition objectDefinition = Mockito.mock(
			ObjectDefinition.class);

		Mockito.when(
			objectDefinition.getRESTContextPath()
		).thenReturn(
			restContextPath
		);

		_objectDefinitionLocalServiceUtilMockedStatic.when(
			() ->
				ObjectDefinitionLocalServiceUtil.
					fetchObjectDefinitionByExternalReferenceCode(
						externalReferenceCode, _COMPANY_ID)
		).thenReturn(
			objectDefinition
		);
	}

	private ObjectField _mockObjectField(String label, String name) {
		ObjectField objectField = Mockito.mock(ObjectField.class);

		Mockito.when(
			objectField.getLabel(LocaleUtil.US)
		).thenReturn(
			label
		);

		Mockito.when(
			objectField.getName()
		).thenReturn(
			name
		);

		return objectField;
	}

	private void _mockObjectRelationship(
		String externalReferenceCode, long objectRelationshipId) {

		ObjectRelationship objectRelationship = Mockito.mock(
			ObjectRelationship.class);

		Mockito.when(
			objectRelationship.getObjectRelationshipId()
		).thenReturn(
			objectRelationshipId
		);

		_objectRelationshipLocalServiceUtilMockedStatic.when(
			() ->
				ObjectRelationshipLocalServiceUtil.
					fetchObjectRelationshipByExternalReferenceCode(
						externalReferenceCode,
						_PIM_CONNECTOR_OBJECT_DEFINITION_ID)
		).thenReturn(
			objectRelationship
		);
	}

	private void _mockPIMConnector() {
		PIMConnector pimConnector = Mockito.mock(PIMConnector.class);

		Mockito.when(
			pimConnector.getPIMConnectorChannelFields()
		).thenReturn(
			Arrays.asList(
				new PIMConnectorChannelField(
					"Name", false, "name", true,
					ObjectFieldConstants.BUSINESS_TYPE_TEXT),
				new PIMConnectorChannelField(
					"SKU", false, "skus[].sku", false,
					ObjectFieldConstants.BUSINESS_TYPE_TEXT))
		);

		Mockito.when(
			_pimConnectorRegistry.getPIMConnector(_KEY)
		).thenReturn(
			pimConnector
		);
	}

	private void _mockPIMConnectorFieldMappingObjectEntries(
			ObjectEntry... objectEntries)
		throws Exception {

		_objectEntryLocalServiceUtilMockedStatic.when(
			() -> ObjectEntryLocalServiceUtil.getRelatedObjectEntries(
				_GROUP_ID, _PIM_FIELD_MAPPING_OBJECT_RELATIONSHIP_ID, null,
				false, _OBJECT_ENTRY_ID, true, null, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, null)
		).thenReturn(
			Arrays.asList(objectEntries)
		);
	}

	private ObjectEntry _mockPIMConnectorFieldMappingObjectEntry(
		String channelFieldName, long objectEntryId, int priority,
		String sourceClassName, String sourceFieldName, String type,
		String value) {

		ObjectEntry objectEntry = Mockito.mock(ObjectEntry.class);

		Mockito.when(
			objectEntry.getObjectEntryId()
		).thenReturn(
			objectEntryId
		);

		Mockito.when(
			objectEntry.getValues()
		).thenReturn(
			HashMapBuilder.<String, Serializable>put(
				"channelFieldName", channelFieldName
			).put(
				"priority", priority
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

	private void _mockPIMConnectorFieldMappingRuleObjectEntries(
			ObjectEntry... objectEntries)
		throws Exception {

		_objectEntryLocalServiceUtilMockedStatic.when(
			() -> ObjectEntryLocalServiceUtil.getRelatedObjectEntries(
				_GROUP_ID, _PIM_FIELD_MAPPING_RULE_OBJECT_RELATIONSHIP_ID, null,
				false, _OBJECT_ENTRY_ID, true, null, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, null)
		).thenReturn(
			Arrays.asList(objectEntries)
		);
	}

	private ObjectEntry _mockPIMConnectorFieldMappingRuleObjectEntry(
		String channelFieldName, long objectEntryId,
		Map<String, Serializable> values) {

		ObjectEntry objectEntry = Mockito.mock(ObjectEntry.class);

		Mockito.when(
			objectEntry.getObjectEntryId()
		).thenReturn(
			objectEntryId
		);

		Mockito.when(
			objectEntry.getValues()
		).thenReturn(
			HashMapBuilder.<String, Serializable>put(
				"channelFieldName", channelFieldName
			).putAll(
				values
			).build()
		);

		return objectEntry;
	}

	private void _mockPIMConnectorObjectEntry() {
		ObjectEntry objectEntry = Mockito.mock(ObjectEntry.class);

		Mockito.when(
			objectEntry.getGroupId()
		).thenReturn(
			_GROUP_ID
		);

		Mockito.when(
			objectEntry.getObjectDefinitionId()
		).thenReturn(
			_PIM_CONNECTOR_OBJECT_DEFINITION_ID
		);

		Mockito.when(
			objectEntry.getObjectEntryId()
		).thenReturn(
			_OBJECT_ENTRY_ID
		);

		Mockito.when(
			objectEntry.getValues()
		).thenReturn(
			HashMapBuilder.<String, Serializable>put(
				"key", _KEY
			).build()
		);

		Mockito.when(
			_objectEntryLocalService.fetchObjectEntry(_OBJECT_ENTRY_ID)
		).thenReturn(
			objectEntry
		);
	}

	private void _mockPIMObjectDefinition() {
		ObjectDefinition objectDefinition = Mockito.mock(
			ObjectDefinition.class);

		Mockito.when(
			objectDefinition.getClassName()
		).thenReturn(
			_OBJECT_DEFINITION_CLASS_NAME
		);

		Mockito.when(
			objectDefinition.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			objectDefinition.getLabel(LocaleUtil.US)
		).thenReturn(
			"PIM Basic Product"
		);

		Mockito.when(
			objectDefinition.getObjectDefinitionId()
		).thenReturn(
			_OBJECT_DEFINITION_ID
		);

		Mockito.when(
			_objectDefinitionService.getCMSObjectDefinitions(
				_COMPANY_ID,
				new String[] {
					PIMObjectFolderConstants.
						EXTERNAL_REFERENCE_CODE_PRODUCT_TYPES
				})
		).thenReturn(
			Collections.singletonList(objectDefinition)
		);

		ObjectField objectField = _mockObjectField("SKU", "sku");

		Mockito.when(
			_objectFieldLocalService.getObjectFields(_OBJECT_DEFINITION_ID)
		).thenReturn(
			Collections.singletonList(objectField)
		);
	}

	private void _mockRepeatableGroupObjectDefinition() {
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

		ObjectDefinition objectDefinition = Mockito.mock(
			ObjectDefinition.class);

		Mockito.when(
			objectDefinition.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			objectDefinition.getLabel(LocaleUtil.US)
		).thenReturn(
			"Images"
		);

		Mockito.when(
			objectDefinition.getObjectDefinitionId()
		).thenReturn(
			_OBJECT_DEFINITION_ID_REPEATABLE_GROUP
		);

		Mockito.when(
			objectDefinition.getObjectFolderId()
		).thenReturn(
			_OBJECT_FOLDER_ID
		);

		_objectDefinitionLocalServiceUtilMockedStatic.when(
			() -> ObjectDefinitionLocalServiceUtil.fetchObjectDefinition(
				_OBJECT_DEFINITION_ID_REPEATABLE_GROUP)
		).thenReturn(
			objectDefinition
		);

		ObjectField parentObjectField = _mockObjectField(
			RandomTestUtil.randomString(), "r_images_c_productId");

		Mockito.when(
			parentObjectField.getObjectFieldId()
		).thenReturn(
			_PARENT_OBJECT_FIELD_ID
		);

		ObjectField objectField = _mockObjectField("Title", "title");

		_objectFieldLocalServiceUtilMockedStatic.when(
			() -> ObjectFieldLocalServiceUtil.fetchObjectField(
				_OBJECT_DEFINITION_ID_REPEATABLE_GROUP, "title")
		).thenReturn(
			objectField
		);

		_objectFieldLocalServiceUtilMockedStatic.when(
			() -> ObjectFieldLocalServiceUtil.fetchObjectField(
				_OBJECT_DEFINITION_ID_REPEATABLE_GROUP, "r_images_c_productId")
		).thenReturn(
			parentObjectField
		);

		ObjectRelationship objectRelationship = Mockito.mock(
			ObjectRelationship.class);

		Mockito.when(
			objectRelationship.getName()
		).thenReturn(
			"r_images"
		);

		Mockito.when(
			objectRelationship.getObjectDefinitionId2()
		).thenReturn(
			_OBJECT_DEFINITION_ID_REPEATABLE_GROUP
		);

		Mockito.when(
			objectRelationship.getObjectFieldId2()
		).thenReturn(
			_PARENT_OBJECT_FIELD_ID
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
						_OBJECT_DEFINITION_ID, "r_images")
		).thenReturn(
			objectRelationship
		);
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private static final String _KEY = "liferay-commerce";

	private static final String _OBJECT_DEFINITION_CLASS_NAME =
		"com.liferay.object.model.ObjectDefinition#P4R4";

	private static final long _OBJECT_DEFINITION_ID =
		RandomTestUtil.randomLong();

	private static final long _OBJECT_DEFINITION_ID_REPEATABLE_GROUP =
		RandomTestUtil.randomLong();

	private static final long _OBJECT_ENTRY_ID = RandomTestUtil.randomLong();

	private static final long _OBJECT_FOLDER_ID = RandomTestUtil.randomLong();

	private static final long _PARENT_OBJECT_FIELD_ID =
		RandomTestUtil.randomLong();

	private static final long _PIM_CONNECTOR_OBJECT_DEFINITION_ID =
		RandomTestUtil.randomLong();

	private static final long _PIM_FIELD_MAPPING_OBJECT_RELATIONSHIP_ID =
		RandomTestUtil.randomLong();

	private static final long _PIM_FIELD_MAPPING_RULE_OBJECT_RELATIONSHIP_ID =
		RandomTestUtil.randomLong();

	private HttpServletRequest _httpServletRequest;
	private final MockedStatic<ObjectDefinitionLocalServiceUtil>
		_objectDefinitionLocalServiceUtilMockedStatic = Mockito.mockStatic(
			ObjectDefinitionLocalServiceUtil.class);
	private final ObjectDefinitionService _objectDefinitionService =
		Mockito.mock(ObjectDefinitionService.class);
	private final ObjectEntryLocalService _objectEntryLocalService =
		Mockito.mock(ObjectEntryLocalService.class);
	private final MockedStatic<ObjectEntryLocalServiceUtil>
		_objectEntryLocalServiceUtilMockedStatic = Mockito.mockStatic(
			ObjectEntryLocalServiceUtil.class);
	private final ObjectFieldLocalService _objectFieldLocalService =
		Mockito.mock(ObjectFieldLocalService.class);
	private final MockedStatic<ObjectFieldLocalServiceUtil>
		_objectFieldLocalServiceUtilMockedStatic = Mockito.mockStatic(
			ObjectFieldLocalServiceUtil.class);
	private final MockedStatic<ObjectFolderLocalServiceUtil>
		_objectFolderLocalServiceUtilMockedStatic = Mockito.mockStatic(
			ObjectFolderLocalServiceUtil.class);
	private final MockedStatic<ObjectRelationshipLocalServiceUtil>
		_objectRelationshipLocalServiceUtilMockedStatic = Mockito.mockStatic(
			ObjectRelationshipLocalServiceUtil.class);
	private final PIMConnectorChannelFieldFDSDataProvider
		_pimConnectorChannelFieldFDSDataProvider =
			new PIMConnectorChannelFieldFDSDataProvider();
	private final PIMConnectorRegistry _pimConnectorRegistry = Mockito.mock(
		PIMConnectorRegistry.class);

}