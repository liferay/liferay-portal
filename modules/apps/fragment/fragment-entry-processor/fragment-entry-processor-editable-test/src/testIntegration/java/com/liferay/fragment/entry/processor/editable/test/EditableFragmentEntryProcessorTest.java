/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.entry.processor.editable.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetTag;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.data.engine.rest.resource.v2_0.DataDefinitionResource;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.helper.DLURLHelper;
import com.liferay.document.library.kernel.model.DLFileEntryMetadata;
import com.liferay.document.library.kernel.model.DLFileEntryType;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryTypeLocalService;
import com.liferay.dynamic.data.mapping.constants.DDMStructureConstants;
import com.liferay.dynamic.data.mapping.form.field.type.constants.DDMFormFieldTypeConstants;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializer;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializerDeserializeRequest;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializerDeserializeResponse;
import com.liferay.dynamic.data.mapping.kernel.DDMFormFieldValue;
import com.liferay.dynamic.data.mapping.kernel.DDMFormValues;
import com.liferay.dynamic.data.mapping.kernel.LocalizedValue;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMFormField;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.storage.StorageType;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestHelper;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMTemplateTestUtil;
import com.liferay.dynamic.data.mapping.util.DDMBeanTranslatorUtil;
import com.liferay.dynamic.data.mapping.util.DDMFormValuesToFieldsConverter;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.constants.FragmentEntryLinkConstants;
import com.liferay.fragment.contributor.FragmentCollectionContributorRegistry;
import com.liferay.fragment.entry.processor.analytics.AnalyticsAttributesContributor;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.entry.processor.util.AnalyticsAttributesUtil;
import com.liferay.fragment.exception.FragmentEntryContentException;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.processor.DefaultFragmentEntryProcessorContext;
import com.liferay.fragment.processor.FragmentEntryProcessorContext;
import com.liferay.fragment.processor.FragmentEntryProcessorRegistry;
import com.liferay.fragment.service.FragmentCollectionService;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryService;
import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFieldValuesProvider;
import com.liferay.journal.constants.JournalArticleConstants;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.journal.util.JournalConverter;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.object.constants.ObjectActionExecutorConstants;
import com.liferay.object.constants.ObjectActionTriggerConstants;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.definition.setting.builder.ObjectDefinitionSettingBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectAction;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.rest.test.util.ObjectEntryTestUtil;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.repository.LocalRepository;
import com.liferay.portal.kernel.repository.RepositoryProviderUtil;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.CalendarFactoryUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleThreadLocal;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import java.io.InputStream;
import java.io.Serializable;

import java.util.Calendar;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;

import org.hamcrest.CoreMatchers;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.Elements;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class EditableFragmentEntryProcessorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_company = _companyLocalService.getCompany(_group.getCompanyId());

		_layout = LayoutTestUtil.addTypeContentLayout(_group);

		_processedHTML = _getProcessedHTML("processed_fragment_entry.html");

		_originalSiteDefaultLocale = LocaleThreadLocal.getSiteDefaultLocale();

		_originalThemeDisplayDefaultLocale =
			LocaleThreadLocal.getThemeDisplayLocale();

		LocaleThreadLocal.setSiteDefaultLocale(LocaleUtil.US);

		LocaleThreadLocal.setThemeDisplayLocale(LocaleUtil.US);

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_group, TestPropsValues.getUserId());

		_serviceContext.setRequest(
			ContentLayoutTestUtil.getMockHttpServletRequest(
				_company, _group, _layout));

		ServiceContextThreadLocal.pushServiceContext(_serviceContext);

		_companyConfigurationTemporarySwapper =
			new CompanyConfigurationTemporarySwapper(
				_company.getCompanyId(),
				"com.liferay.analytics.settings.configuration." +
					"AnalyticsConfiguration",
				HashMapDictionaryBuilder.<String, Object>put(
					"liferayAnalyticsDataSourceId",
					RandomTestUtil.randomString()
				).put(
					"liferayAnalyticsFaroBackendSecuritySignature",
					RandomTestUtil.randomString()
				).put(
					"liferayAnalyticsFaroBackendURL",
					"http://" + RandomTestUtil.randomString()
				).build());
	}

	@After
	public void tearDown() throws Exception {
		_companyConfigurationTemporarySwapper.close();

		LocaleThreadLocal.setSiteDefaultLocale(_originalSiteDefaultLocale);
		LocaleThreadLocal.setThemeDisplayLocale(
			_originalThemeDisplayDefaultLocale);

		ServiceContextThreadLocal.popServiceContext();
	}

	@Test
	public void testFragmentEntryProcessorEditable() throws Exception {
		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.createFragmentEntryLink(0);

		FragmentEntry fragmentEntry = _addFragmentEntry("fragment_entry.html");

		fragmentEntryLink.setHtml(fragmentEntry.getHtml());

		fragmentEntryLink.setEditableValues(
			_readJSONFileToString("fragment_entry_link_editable_values.json"));

		Assert.assertEquals(
			_processedHTML,
			StringUtil.trim(
				_fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
					fragmentEntryLink,
					_getFragmentEntryProcessorContext(
						LocaleUtil.getMostRelevantLocale(),
						FragmentEntryLinkConstants.EDIT))));
	}

	@Test
	public void testFragmentEntryProcessorEditableActionDefaultText()
		throws Exception {

		long classPK = RandomTestUtil.randomLong();
		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				RandomTestUtil.randomLong();

		String editableValues = _getEditableFieldValues(
			_portal.getClassNameId(
				ObjectDefinitionConstants.
					CLASS_NAME_PREFIX_CUSTOM_OBJECT_DEFINITION +
						RandomTestUtil.randomLong()),
			classPK, fieldId,
			"action/editable_values_action_default_text.json");

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			editableValues, "action/fragment_entry_action.html");

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		TextNode textNode = (TextNode)element.childNode(0);

		Assert.assertEquals("Default Action Text", textNode.text());

		element = _getElement(
			"data-lfr-editable-id", "editable_action", fragmentEntryLink,
			LocaleUtil.SPAIN, FragmentEntryLinkConstants.VIEW);

		textNode = (TextNode)element.childNode(0);

		Assert.assertEquals("Default Action Text", textNode.text());
	}

	@Test
	public void testFragmentEntryProcessorEditableActionInlineText()
		throws Exception {

		long classPK = RandomTestUtil.randomLong();
		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				RandomTestUtil.randomLong();

		String editableValues = _getEditableFieldValues(
			_portal.getClassNameId(
				ObjectDefinitionConstants.
					CLASS_NAME_PREFIX_CUSTOM_OBJECT_DEFINITION +
						RandomTestUtil.randomLong()),
			classPK, fieldId, "action/editable_values_action_inline_text.json");

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			editableValues, "action/fragment_entry_action.html");

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		TextNode textNode = (TextNode)element.childNode(0);

		Assert.assertEquals("Custom Action Text en_US", textNode.text());

		element = _getElement(
			"data-lfr-editable-id", "editable_action", fragmentEntryLink,
			LocaleUtil.SPAIN, FragmentEntryLinkConstants.VIEW);

		textNode = (TextNode)element.childNode(0);

		Assert.assertEquals("Custom Action Text es_ES", textNode.text());
	}

	@Test
	public void testFragmentEntryProcessorEditableActionMappedActionEditMode()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition.getObjectDefinitionId());

		ObjectAction objectAction = _addObjectAction(
			RandomTestUtil.randomLocaleStringMap(),
			objectDefinition.getObjectDefinitionId());

		String editableValues = _getEditableFieldValues(
			_portal.getClassNameId(objectDefinition.getClassName()),
			objectEntry.getPrimaryKey(),
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				objectAction.getName(),
			"action/editable_values_action_mapped_action.json");

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", editableValues,
			"action/fragment_entry_action.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.EDIT);

		Assert.assertEquals(
			StringPool.BLANK, element.attr("data-lfr-class-name-id"));
		Assert.assertEquals(
			StringPool.BLANK, element.attr("data-lfr-class-pk"));
		Assert.assertEquals(
			StringPool.BLANK, element.attr("data-lfr-field-id"));
	}

	@Test
	public void testFragmentEntryProcessorEditableActionMappedActionOnErrorNone()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		long classNameId = _portal.getClassNameId(
			objectDefinition.getClassName());

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition.getObjectDefinitionId());

		long classPK = objectEntry.getPrimaryKey();

		ObjectAction objectAction = _addObjectAction(
			RandomTestUtil.randomLocaleStringMap(),
			objectDefinition.getObjectDefinitionId());

		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				objectAction.getName();

		String editableValues = _getEditableFieldValues(
			classNameId, classPK, fieldId,
			"action/editable_values_action_mapped_action_on_error_none.json");

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", editableValues,
			"action/fragment_entry_action.html", LocaleUtil.US,
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			String.valueOf(classNameId),
			element.attr("data-lfr-class-name-id"));
		Assert.assertEquals(
			String.valueOf(classPK), element.attr("data-lfr-class-pk"));
		Assert.assertEquals(fieldId, element.attr("data-lfr-field-id"));
		Assert.assertEquals(
			"none", element.attr("data-lfr-on-error-interaction"));
		Assert.assertEquals("true", element.attr("data-lfr-on-error-reload"));
	}

	@Test
	public void testFragmentEntryProcessorEditableActionMappedActionOnErrorNotification()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		long classNameId = _portal.getClassNameId(
			objectDefinition.getClassName());

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition.getObjectDefinitionId());

		long classPK = objectEntry.getPrimaryKey();

		ObjectAction objectAction = _addObjectAction(
			RandomTestUtil.randomLocaleStringMap(),
			objectDefinition.getObjectDefinitionId());

		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				objectAction.getName();

		String editableValues = _getEditableFieldValues(
			classNameId, classPK, fieldId,
			"action/editable_values_action_mapped_action_on_error_" +
				"notification.json");

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			editableValues, "action/fragment_entry_action.html");

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			String.valueOf(classNameId),
			element.attr("data-lfr-class-name-id"));
		Assert.assertEquals(
			String.valueOf(classPK), element.attr("data-lfr-class-pk"));
		Assert.assertEquals(fieldId, element.attr("data-lfr-field-id"));
		Assert.assertEquals(
			"notification", element.attr("data-lfr-on-error-interaction"));
		Assert.assertEquals("true", element.attr("data-lfr-on-error-reload"));
		Assert.assertEquals(
			"Error Text en_US", element.attr("data-lfr-on-error-text"));

		_originalThemeDisplayDefaultLocale =
			LocaleThreadLocal.getThemeDisplayLocale();

		LocaleThreadLocal.setThemeDisplayLocale(LocaleUtil.SPAIN);

		ThemeDisplay themeDisplay = _serviceContext.getThemeDisplay();

		themeDisplay.setLanguageId(LocaleUtil.toLanguageId(LocaleUtil.SPAIN));
		themeDisplay.setLocale(LocaleUtil.SPAIN);

		ServiceContextThreadLocal.pushServiceContext(_serviceContext);

		try {
			element = _getElement(
				"data-lfr-editable-id", "editable_action", fragmentEntryLink,
				LocaleUtil.SPAIN, FragmentEntryLinkConstants.VIEW);
		}
		finally {
			LocaleThreadLocal.setThemeDisplayLocale(
				_originalThemeDisplayDefaultLocale);

			themeDisplay.setLanguageId(
				LocaleUtil.toLanguageId(_originalThemeDisplayDefaultLocale));
			themeDisplay.setLocale(_originalThemeDisplayDefaultLocale);

			ServiceContextThreadLocal.popServiceContext();
		}

		Assert.assertEquals(
			"Error Text es_ES", element.attr("data-lfr-on-error-text"));
	}

	@Test
	public void testFragmentEntryProcessorEditableActionMappedActionOnErrorPage()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		long classNameId = _portal.getClassNameId(
			objectDefinition.getClassName());

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition.getObjectDefinitionId());

		long classPK = objectEntry.getPrimaryKey();

		ObjectAction objectAction = _addObjectAction(
			RandomTestUtil.randomLocaleStringMap(),
			objectDefinition.getObjectDefinitionId());

		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				objectAction.getName();

		String editableValues = _getEditableFieldValues(
			classNameId, classPK, fieldId,
			"action/editable_values_action_mapped_action_on_error_page.json",
			_group.getGroupId(), _layout.getLayoutId());

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", editableValues,
			"action/fragment_entry_action.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			String.valueOf(classNameId),
			element.attr("data-lfr-class-name-id"));
		Assert.assertEquals(
			String.valueOf(classPK), element.attr("data-lfr-class-pk"));
		Assert.assertEquals(fieldId, element.attr("data-lfr-field-id"));
		Assert.assertEquals(
			"page", element.attr("data-lfr-on-error-interaction"));
		Assert.assertEquals(
			_portal.getLayoutURL(_layout, _serviceContext.getThemeDisplay()),
			element.attr("data-lfr-on-error-page-url"));
	}

	@Test
	public void testFragmentEntryProcessorEditableActionMappedActionOnErrorURL()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		long classNameId = _portal.getClassNameId(
			objectDefinition.getClassName());

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition.getObjectDefinitionId());

		long classPK = objectEntry.getPrimaryKey();

		ObjectAction objectAction = _addObjectAction(
			RandomTestUtil.randomLocaleStringMap(),
			objectDefinition.getObjectDefinitionId());

		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				objectAction.getName();

		String editableValues = _getEditableFieldValues(
			classNameId, classPK, fieldId,
			"action/editable_values_action_mapped_action_on_error_url.json");

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			editableValues, "action/fragment_entry_action.html");

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			String.valueOf(classNameId),
			element.attr("data-lfr-class-name-id"));
		Assert.assertEquals(
			String.valueOf(classPK), element.attr("data-lfr-class-pk"));
		Assert.assertEquals(fieldId, element.attr("data-lfr-field-id"));
		Assert.assertEquals(
			"url", element.attr("data-lfr-on-error-interaction"));
		Assert.assertEquals(
			"http://www.example.com",
			element.attr("data-lfr-on-error-page-url"));

		_originalThemeDisplayDefaultLocale =
			LocaleThreadLocal.getThemeDisplayLocale();

		LocaleThreadLocal.setThemeDisplayLocale(LocaleUtil.SPAIN);

		ThemeDisplay themeDisplay = _serviceContext.getThemeDisplay();

		themeDisplay.setLanguageId(LocaleUtil.toLanguageId(LocaleUtil.SPAIN));
		themeDisplay.setLocale(LocaleUtil.SPAIN);

		ServiceContextThreadLocal.pushServiceContext(_serviceContext);

		try {
			element = _getElement(
				"data-lfr-editable-id", "editable_action", fragmentEntryLink,
				LocaleUtil.SPAIN, FragmentEntryLinkConstants.VIEW);
		}
		finally {
			LocaleThreadLocal.setThemeDisplayLocale(
				_originalThemeDisplayDefaultLocale);

			themeDisplay.setLanguageId(
				LocaleUtil.toLanguageId(_originalThemeDisplayDefaultLocale));
			themeDisplay.setLocale(_originalThemeDisplayDefaultLocale);

			ServiceContextThreadLocal.popServiceContext();
		}

		Assert.assertEquals(
			"http://www.example.es",
			element.attr("data-lfr-on-error-page-url"));
	}

	@Test
	@TestInfo("LPD-76230")
	public void testFragmentEntryProcessorEditableActionMappedActionOnSuccessDisplayPage()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		long classNameId = _portal.getClassNameId(
			objectDefinition.getClassName());

		ObjectAction objectAction = _addObjectAction(
			RandomTestUtil.randomLocaleStringMap(),
			objectDefinition.getObjectDefinitionId());

		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				objectAction.getName();

		_testFragmentEntryProcessorEditableActionMappedActionOnSuccessDisplayPage(
			0, 0, null,
			_getEditableValues(
				classNameId, RandomTestUtil.randomLong(), StringPool.BLANK,
				fieldId,
				"action/editable_values_action_mapped_action_on_success_" +
					"display_page.json",
				StringPool.BLANK),
			null, null);

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition.getObjectDefinitionId());

		String displayPageURL = _getDisplayPageURL(
			objectDefinition.getClassName(), classNameId, objectEntry);

		_testFragmentEntryProcessorEditableActionMappedActionOnSuccessDisplayPage(
			classNameId, objectEntry.getPrimaryKey(), displayPageURL,
			_getEditableValues(
				classNameId, objectEntry.getPrimaryKey(), StringPool.BLANK,
				fieldId,
				"action/editable_values_action_mapped_action_on_success_" +
					"display_page.json",
				StringPool.BLANK),
			fieldId, "displayPage");
		_testFragmentEntryProcessorEditableActionMappedActionOnSuccessDisplayPage(
			classNameId, objectEntry.getPrimaryKey(), displayPageURL,
			_getEditableValues(
				classNameId, 0, objectEntry.getExternalReferenceCode(), fieldId,
				"action/editable_values_action_mapped_action_on_success_" +
					"display_page.json",
				StringPool.BLANK),
			fieldId, "displayPage");

		Group group = GroupTestUtil.addGroup();

		ObjectEntry scopedObjectEntry = _addObjectEntry(
			group.getGroupId(), objectDefinition.getObjectDefinitionId());

		displayPageURL = _getDisplayPageURL(
			objectDefinition.getClassName(), classNameId, scopedObjectEntry);

		_testFragmentEntryProcessorEditableActionMappedActionOnSuccessDisplayPage(
			classNameId, scopedObjectEntry.getPrimaryKey(), displayPageURL,
			_getEditableValues(
				classNameId, 0, scopedObjectEntry.getExternalReferenceCode(),
				fieldId,
				"action/editable_values_action_mapped_action_on_success_" +
					"display_page.json",
				group.getExternalReferenceCode()),
			fieldId, "displayPage");
	}

	@Test
	public void testFragmentEntryProcessorEditableActionMappedActionOnSuccessNone()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		long classNameId = _portal.getClassNameId(
			objectDefinition.getClassName());

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition.getObjectDefinitionId());

		long classPK = objectEntry.getPrimaryKey();

		ObjectAction objectAction = _addObjectAction(
			RandomTestUtil.randomLocaleStringMap(),
			objectDefinition.getObjectDefinitionId());

		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				objectAction.getName();

		String editableValues = _getEditableFieldValues(
			classNameId, classPK, fieldId,
			"action/editable_values_action_mapped_action_on_success_none.json");

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", editableValues,
			"action/fragment_entry_action.html", LocaleUtil.US,
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			String.valueOf(classNameId),
			element.attr("data-lfr-class-name-id"));
		Assert.assertEquals(
			String.valueOf(classPK), element.attr("data-lfr-class-pk"));
		Assert.assertEquals(fieldId, element.attr("data-lfr-field-id"));
		Assert.assertEquals(
			"none", element.attr("data-lfr-on-success-interaction"));
		Assert.assertEquals("true", element.attr("data-lfr-on-success-reload"));
	}

	@Test
	public void testFragmentEntryProcessorEditableActionMappedActionOnSuccessNotification()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		long classNameId = _portal.getClassNameId(
			objectDefinition.getClassName());

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition.getObjectDefinitionId());

		long classPK = objectEntry.getPrimaryKey();

		ObjectAction objectAction = _addObjectAction(
			RandomTestUtil.randomLocaleStringMap(),
			objectDefinition.getObjectDefinitionId());

		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				objectAction.getName();

		String editableValues = _getEditableFieldValues(
			classNameId, classPK, fieldId,
			"action/editable_values_action_mapped_action_on_success_" +
				"notification.json");

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			editableValues, "action/fragment_entry_action.html");

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			String.valueOf(classNameId),
			element.attr("data-lfr-class-name-id"));
		Assert.assertEquals(
			String.valueOf(classPK), element.attr("data-lfr-class-pk"));
		Assert.assertEquals(fieldId, element.attr("data-lfr-field-id"));
		Assert.assertEquals(
			"notification", element.attr("data-lfr-on-success-interaction"));
		Assert.assertEquals("true", element.attr("data-lfr-on-success-reload"));
		Assert.assertEquals(
			"Success Text en_US", element.attr("data-lfr-on-success-text"));

		_originalThemeDisplayDefaultLocale =
			LocaleThreadLocal.getThemeDisplayLocale();

		LocaleThreadLocal.setThemeDisplayLocale(LocaleUtil.SPAIN);

		ThemeDisplay themeDisplay = _serviceContext.getThemeDisplay();

		themeDisplay.setLanguageId(LocaleUtil.toLanguageId(LocaleUtil.SPAIN));
		themeDisplay.setLocale(LocaleUtil.SPAIN);

		ServiceContextThreadLocal.pushServiceContext(_serviceContext);

		try {
			element = _getElement(
				"data-lfr-editable-id", "editable_action", fragmentEntryLink,
				LocaleUtil.SPAIN, FragmentEntryLinkConstants.VIEW);
		}
		finally {
			LocaleThreadLocal.setThemeDisplayLocale(
				_originalThemeDisplayDefaultLocale);

			themeDisplay.setLanguageId(
				LocaleUtil.toLanguageId(_originalThemeDisplayDefaultLocale));
			themeDisplay.setLocale(_originalThemeDisplayDefaultLocale);

			ServiceContextThreadLocal.popServiceContext();
		}

		Assert.assertEquals(
			"Success Text es_ES", element.attr("data-lfr-on-success-text"));
	}

	@Test
	@TestInfo("LPD-67912")
	public void testFragmentEntryProcessorEditableActionMappedActionOnSuccessPage()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		long classNameId = _portal.getClassNameId(
			objectDefinition.getClassName());

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition.getObjectDefinitionId());

		long classPK = objectEntry.getPrimaryKey();

		ObjectAction objectAction = _addObjectAction(
			RandomTestUtil.randomLocaleStringMap(),
			objectDefinition.getObjectDefinitionId());

		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				objectAction.getName();

		String editableValues = _getEditableFieldValues(
			classNameId, classPK, fieldId,
			"action/editable_values_action_mapped_action_on_success_page.json",
			_group.getGroupId(), _layout.getLayoutId());

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", editableValues,
			"action/fragment_entry_action.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			String.valueOf(classNameId),
			element.attr("data-lfr-class-name-id"));
		Assert.assertEquals(
			String.valueOf(classPK), element.attr("data-lfr-class-pk"));
		Assert.assertEquals(fieldId, element.attr("data-lfr-field-id"));
		Assert.assertEquals(
			"page", element.attr("data-lfr-on-success-interaction"));
		Assert.assertEquals(
			_portal.getLayoutURL(_layout, _serviceContext.getThemeDisplay()),
			element.attr("data-lfr-on-success-page-url"));

		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		element = _getElement(
			"data-lfr-editable-id", "editable_action",
			_getEditableValues(
				classNameId, classPK, layout.getExternalReferenceCode(),
				fieldId,
				"action/editable_values_action_mapped_action_on_" +
					"success_page_with_external_references_codes.json",
				group.getExternalReferenceCode()),
			"action/fragment_entry_action.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			String.valueOf(classNameId),
			element.attr("data-lfr-class-name-id"));
		Assert.assertEquals(
			String.valueOf(classPK), element.attr("data-lfr-class-pk"));
		Assert.assertEquals(fieldId, element.attr("data-lfr-field-id"));
		Assert.assertEquals(
			"page", element.attr("data-lfr-on-success-interaction"));
		Assert.assertEquals(
			_portal.getLayoutURL(layout, _serviceContext.getThemeDisplay()),
			element.attr("data-lfr-on-success-page-url"));
	}

	@Test
	public void testFragmentEntryProcessorEditableActionMappedActionOnSuccessURL()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		long classNameId = _portal.getClassNameId(
			objectDefinition.getClassName());

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition.getObjectDefinitionId());

		long classPK = objectEntry.getPrimaryKey();

		ObjectAction objectAction = _addObjectAction(
			RandomTestUtil.randomLocaleStringMap(),
			objectDefinition.getObjectDefinitionId());

		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				objectAction.getName();

		String editableValues = _getEditableFieldValues(
			classNameId, classPK, fieldId,
			"action/editable_values_action_mapped_action_on_success_url.json");

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			editableValues, "action/fragment_entry_action.html");

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			String.valueOf(classNameId),
			element.attr("data-lfr-class-name-id"));
		Assert.assertEquals(
			String.valueOf(classPK), element.attr("data-lfr-class-pk"));
		Assert.assertEquals(fieldId, element.attr("data-lfr-field-id"));
		Assert.assertEquals(
			"url", element.attr("data-lfr-on-success-interaction"));
		Assert.assertEquals(
			"http://www.example.com",
			element.attr("data-lfr-on-success-page-url"));

		_originalThemeDisplayDefaultLocale =
			LocaleThreadLocal.getThemeDisplayLocale();

		LocaleThreadLocal.setThemeDisplayLocale(LocaleUtil.SPAIN);

		ThemeDisplay themeDisplay = _serviceContext.getThemeDisplay();

		themeDisplay.setLanguageId(LocaleUtil.toLanguageId(LocaleUtil.SPAIN));
		themeDisplay.setLocale(LocaleUtil.SPAIN);

		ServiceContextThreadLocal.pushServiceContext(_serviceContext);

		try {
			element = _getElement(
				"data-lfr-editable-id", "editable_action", fragmentEntryLink,
				LocaleUtil.SPAIN, FragmentEntryLinkConstants.VIEW);
		}
		finally {
			LocaleThreadLocal.setThemeDisplayLocale(
				_originalThemeDisplayDefaultLocale);

			themeDisplay.setLanguageId(
				LocaleUtil.toLanguageId(_originalThemeDisplayDefaultLocale));
			themeDisplay.setLocale(_originalThemeDisplayDefaultLocale);

			ServiceContextThreadLocal.popServiceContext();
		}

		Assert.assertEquals(
			"http://www.example.es",
			element.attr("data-lfr-on-success-page-url"));
	}

	@Test
	public void testFragmentEntryProcessorEditableActionMappedActionViewMode()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		long classNameId = _portal.getClassNameId(
			objectDefinition.getClassName());

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition.getObjectDefinitionId());

		long classPK = objectEntry.getPrimaryKey();

		ObjectAction objectAction = _addObjectAction(
			RandomTestUtil.randomLocaleStringMap(),
			objectDefinition.getObjectDefinitionId());

		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				objectAction.getName();

		String editableValues = _getEditableFieldValues(
			classNameId, classPK, fieldId,
			"action/editable_values_action_mapped_action.json");

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", editableValues,
			"action/fragment_entry_action.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			String.valueOf(classNameId),
			element.attr("data-lfr-class-name-id"));
		Assert.assertEquals(
			String.valueOf(classPK), element.attr("data-lfr-class-pk"));
		Assert.assertEquals(fieldId, element.attr("data-lfr-field-id"));
	}

	@Test
	public void testFragmentEntryProcessorEditableActionMappedText()
		throws Exception {

		ObjectDefinition objectDefinition = _addObjectDefinition();

		Map<Locale, String> labelMap = HashMapBuilder.put(
			LocaleUtil.SPAIN, RandomTestUtil.randomString()
		).put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();

		ObjectAction objectAction = _addObjectAction(
			labelMap, objectDefinition.getObjectDefinitionId());

		long classNameId = _portal.getClassNameId(
			objectDefinition.getClassName());

		ObjectEntry objectEntry = _addObjectEntry(
			objectDefinition.getObjectDefinitionId());

		String fieldId =
			ObjectAction.class.getSimpleName() + StringPool.UNDERLINE +
				objectAction.getName();

		String editableValues = _getEditableFieldValues(
			classNameId, objectEntry.getPrimaryKey(), fieldId,
			"action/editable_values_action_mapped_text.json");

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			editableValues, "action/fragment_entry_action.html");

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		TextNode textNode = (TextNode)element.childNode(0);

		Assert.assertEquals(labelMap.get(LocaleUtil.US), textNode.text());

		element = _getElement(
			"data-lfr-editable-id", "editable_action", fragmentEntryLink,
			LocaleUtil.SPAIN, FragmentEntryLinkConstants.VIEW);

		textNode = (TextNode)element.childNode(0);

		Assert.assertEquals(labelMap.get(LocaleUtil.SPAIN), textNode.text());
	}

	@Test
	@TestInfo("LPD-100992")
	public void testFragmentEntryProcessorEditableAssertAnalyticsAttributesWithMappedDownloadURLInViewMode()
		throws Exception {

		FileEntry fileEntry = _addImageFileEntry(RandomTestUtil.randomString());

		Element element = _getElement(
			"data-lfr-editable-id", "link",
			_getEditableFieldValues(
				_portal.getClassNameId(FileEntry.class),
				fileEntry.getFileEntryId(), "FileEntry_downloadURL",
				"link/fragment_entry_link_mapped_asset_field.json"),
			"link/fragment_entry_link_button.html", LocaleUtil.US,
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			AnalyticsAttributesUtil.ACTION_DOWNLOAD,
			element.attr("data-analytics-asset-action"));
		Assert.assertEquals(
			"FileEntry_downloadURL",
			element.attr("data-analytics-asset-field"));
		Assert.assertEquals(
			String.valueOf(fileEntry.getFileEntryId()),
			element.attr("data-analytics-asset-id"));
		Assert.assertEquals(
			fileEntry.getTitle(), element.attr("data-analytics-asset-title"));
		Assert.assertEquals(
			FileEntry.class.getName(),
			element.attr("data-analytics-asset-type"));

		String href = element.attr("href");

		Assert.assertTrue(href.contains("download=true"));
	}

	@Test
	@TestInfo("LPD-100992")
	public void testFragmentEntryProcessorEditableAssertAnalyticsAttributesWithMappedFileEntryFieldInViewMode()
		throws Exception {

		FileEntry fileEntry = _addImageFileEntry(RandomTestUtil.randomString());

		Element element = _getElement(
			"data-lfr-editable-id", "link",
			_getEditableFieldValues(
				_portal.getClassNameId(FileEntry.class),
				fileEntry.getFileEntryId(), "FileEntry_previewURL",
				"link/fragment_entry_link_mapped_asset_field.json"),
			"link/fragment_entry_link_button.html", LocaleUtil.US,
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			AnalyticsAttributesUtil.ACTION_IMPRESSION,
			element.attr("data-analytics-asset-action"));
		Assert.assertEquals(
			"FileEntry_previewURL", element.attr("data-analytics-asset-field"));
		Assert.assertEquals(
			String.valueOf(fileEntry.getFileEntryId()),
			element.attr("data-analytics-asset-id"));
		Assert.assertEquals(
			fileEntry.getTitle(), element.attr("data-analytics-asset-title"));
		Assert.assertEquals(
			FileEntry.class.getName(),
			element.attr("data-analytics-asset-type"));
	}

	@Test
	@TestInfo("LPD-100990")
	public void testFragmentEntryProcessorEditableAssertAnalyticsAttributesWithMappedFileEntryImageInViewMode()
		throws Exception {

		FileEntry fileEntry = _addImageFileEntry(RandomTestUtil.randomString());

		Element element = _getElement(
			"data-lfr-editable-id", "image-square",
			_getEditableFieldValues(
				_portal.getClassNameId(FileEntry.class),
				fileEntry.getFileEntryId(), "FileEntry_previewImage",
				"fragment_entry_link_mapped_asset_field_image.json"),
			"fragment_entry_image.html", LocaleUtil.US,
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			AnalyticsAttributesUtil.ACTION_VIEW,
			element.attr("data-analytics-asset-action"));
		Assert.assertEquals(
			"FileEntry_previewImage",
			element.attr("data-analytics-asset-field"));
		Assert.assertEquals(
			String.valueOf(fileEntry.getFileEntryId()),
			element.attr("data-analytics-asset-id"));
		Assert.assertEquals(
			fileEntry.getMimeType(),
			element.attr("data-analytics-asset-mime-type"));
		Assert.assertEquals(
			fileEntry.getTitle(), element.attr("data-analytics-asset-title"));
		Assert.assertEquals(
			FileEntry.class.getName(),
			element.attr("data-analytics-asset-type"));
	}

	@Test
	public void testFragmentEntryProcessorEditableAssertAnalyticsAttributesWithMappedImageInViewMode()
		throws Exception {

		FragmentEntry fragmentEntry = _addFragmentEntry(
			"fragment_entry_image.html");

		Map<Locale, String> titleMap = HashMapBuilder.put(
			LocaleUtil.getSiteDefault(), "Test Article"
		).build();

		StringBundler sb = new StringBundler(16);

		FileEntry fileEntry = _addImageFileEntry(RandomTestUtil.randomString());

		sb.append("<?xml version=\"1.0\"?>  ");
		sb.append("<root available-locales=\"en_US\" ");
		sb.append("default-locale=\"en_US\"> \t");
		sb.append("<dynamic-element name=\"smallImage\" ");
		sb.append("type=\"image\" index-type=\"keyword\" ");
		sb.append("instance-id=\"lvsi\"> \t\t");
		sb.append("<dynamic-content language-id=\"en_US\">");
		sb.append("<![CDATA[{\"classPK\":\"");
		sb.append(fileEntry.getFileEntryId());
		sb.append("\",\"groupId\":\"");
		sb.append(fileEntry.getGroupId());
		sb.append("\",\"title\":\"");
		sb.append(fileEntry.getTitle());
		sb.append("\",\"type\":\"document\",\"uuid\":\"");
		sb.append(fileEntry.getUuid());
		sb.append("\"}]]></dynamic-content> \t</dynamic-element> </root>");

		DDMForm ddmForm = DDMStructureTestUtil.getSampleDDMForm(
			"smallImage", "string", "text", true,
			DDMFormFieldTypeConstants.IMAGE,
			new Locale[] {LocaleUtil.getSiteDefault()},
			LocaleUtil.getSiteDefault());

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), 0, ddmForm,
			LocaleUtil.getSiteDefault(),
			ServiceContextTestUtil.getServiceContext());

		JournalArticle journalArticle = _journalArticleLocalService.addArticle(
			null, _serviceContext.getUserId(),
			_serviceContext.getScopeGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, titleMap, null,
			sb.toString(), ddmStructure.getStructureId(), null,
			_serviceContext);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(), null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(_layout.getPlid()),
				TestPropsValues.getPlid(), fragmentEntry.getCss(),
				fragmentEntry.getHtml(), fragmentEntry.getJs(),
				StringPool.BLANK,
				JSONUtil.put(
					FragmentEntryProcessorConstants.
						KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
					JSONUtil.put(
						"image-square",
						JSONUtil.put(
							"classNameId",
							_portal.getClassNameId(JournalArticle.class)
						).put(
							"classPK", journalArticle.getResourcePrimKey()
						).put(
							"defaultValue", RandomTestUtil.randomString()
						).put(
							"fieldId", "smallImage"
						))
				).toString(),
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				ServiceContextTestUtil.getServiceContext());

		Element element = _getElement(
			"data-lfr-editable-id", "image-square", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			AnalyticsAttributesUtil.ACTION_IMPRESSION,
			element.attr("data-analytics-asset-action"));
		Assert.assertEquals(
			"smallImage", element.attr("data-analytics-asset-field"));
		Assert.assertEquals(
			String.valueOf(journalArticle.getResourcePrimKey()),
			element.attr("data-analytics-asset-id"));
		Assert.assertEquals(
			String.valueOf(fileEntry.getMimeType()),
			element.attr("data-analytics-asset-mime-type"));
		Assert.assertEquals(
			String.valueOf(journalArticle.getDDMStructureId()),
			element.attr("data-analytics-asset-subtype"));
		Assert.assertEquals(
			journalArticle.getTitle(LocaleUtil.US),
			element.attr("data-analytics-asset-title"));
		Assert.assertEquals(
			JournalArticle.class.getName(),
			element.attr("data-analytics-asset-type"));
	}

	@Test
	public void testFragmentEntryProcessorEditableAssertAnalyticsAttributesWithMappedObjectEntry1()
		throws Exception {

		FragmentEntry fragmentEntry = _addFragmentEntry(
			"fragment_entry_editable_text.html");

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						RandomTestUtil.randomString(), "title", false)),
				false);

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectDefinition, "title", "titleValue");

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(), null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(_layout.getPlid()),
				TestPropsValues.getPlid(), fragmentEntry.getCss(),
				fragmentEntry.getHtml(), fragmentEntry.getJs(),
				StringPool.BLANK,
				JSONUtil.put(
					FragmentEntryProcessorConstants.
						KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
					JSONUtil.put(
						"editable_text",
						JSONUtil.put(
							"classNameId",
							_portal.getClassNameId(
								objectDefinition.getClassName())
						).put(
							"classPK", objectEntry.getPrimaryKey()
						).put(
							"defaultValue", RandomTestUtil.randomString()
						).put(
							"fieldId", "title"
						))
				).toString(),
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				ServiceContextTestUtil.getServiceContext());

		Element element = _getElement(
			"data-lfr-editable-id", "editable_text", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			AnalyticsAttributesUtil.ACTION_IMPRESSION,
			element.attr("data-analytics-asset-action"));
		Assert.assertEquals(
			"title", element.attr("data-analytics-asset-field"));
		Assert.assertEquals(
			String.valueOf(objectEntry.getPrimaryKey()),
			element.attr("data-analytics-asset-id"));
		Assert.assertEquals(
			"titleValue", element.attr("data-analytics-asset-title"));
		Assert.assertEquals(
			"object-entry", element.attr("data-analytics-asset-type"));
		Assert.assertEquals(
			objectEntry.getExternalReferenceCode(),
			element.attr("data-analytics-external-reference-code"));
		Assert.assertEquals(
			objectDefinition.getLabel(objectDefinition.getDefaultLocale()),
			element.attr("data-analytics-object-definition-label"));
		Assert.assertEquals(
			objectDefinition.getName(),
			element.attr("data-analytics-object-definition-name"));
		Assert.assertEquals("", element.attr("data-analytics-object-type"));
	}

	@Test
	public void testFragmentEntryProcessorEditableAssertAnalyticsAttributesWithMappedObjectEntry2()
		throws Exception {

		FragmentEntry fragmentEntry = _addFragmentEntry(
			"fragment_entry_editable_text.html");

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						"LongText", "Clob", true, true, null,
						RandomTestUtil.randomString(), "content", false)),
				false);

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectDefinition, "content", "contentValue");

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(), null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(_layout.getPlid()),
				TestPropsValues.getPlid(), fragmentEntry.getCss(),
				fragmentEntry.getHtml(), fragmentEntry.getJs(),
				StringPool.BLANK,
				JSONUtil.put(
					FragmentEntryProcessorConstants.
						KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
					JSONUtil.put(
						"editable_text",
						JSONUtil.put(
							"classNameId",
							_portal.getClassNameId(
								objectDefinition.getClassName())
						).put(
							"classPK", objectEntry.getPrimaryKey()
						).put(
							"defaultValue", RandomTestUtil.randomString()
						).put(
							"fieldId", "content"
						))
				).toString(),
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				ServiceContextTestUtil.getServiceContext());

		Element element = _getElement(
			"data-lfr-editable-id", "editable_text", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			AnalyticsAttributesUtil.ACTION_VIEW,
			element.attr("data-analytics-asset-action"));
		Assert.assertEquals(
			"content", element.attr("data-analytics-asset-field"));
		Assert.assertEquals(
			String.valueOf(objectEntry.getPrimaryKey()),
			element.attr("data-analytics-asset-id"));
		Assert.assertEquals(
			"object-entry", element.attr("data-analytics-asset-type"));
		Assert.assertEquals(
			objectEntry.getExternalReferenceCode(),
			element.attr("data-analytics-external-reference-code"));
		Assert.assertEquals(
			objectDefinition.getLabel(objectDefinition.getDefaultLocale()),
			element.attr("data-analytics-object-definition-label"));
		Assert.assertEquals(
			objectDefinition.getName(),
			element.attr("data-analytics-object-definition-name"));
		Assert.assertEquals("", element.attr("data-analytics-object-type"));
	}

	@Test
	@TestInfo("LPD-82531")
	public void testFragmentEntryProcessorEditableAssertAnalyticsAttributesWithMappedObjectEntryWithAssetCategoriesAndAssetTags()
		throws Exception {

		FragmentEntry fragmentEntry = _addFragmentEntry(
			"fragment_entry_editable_text.html");

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						"LongText", "Clob", true, true, null,
						RandomTestUtil.randomString(), "content", false)),
				ObjectDefinitionConstants.SCOPE_SITE);

		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			_group.getGroupId());

		AssetCategory assetCategory1 = AssetTestUtil.addCategory(
			_group.getGroupId(), assetVocabulary.getVocabularyId());
		AssetCategory assetCategory2 = AssetTestUtil.addCategory(
			_group.getGroupId(), assetVocabulary.getVocabularyId());

		AssetTag assetTag1 = AssetTestUtil.addTag(_group.getGroupId());
		AssetTag assetTag2 = AssetTestUtil.addTag(_group.getGroupId());

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			_group.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"content", "contentValue"
			).build(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId(),
				new long[] {
					assetCategory1.getCategoryId(),
					assetCategory2.getCategoryId()
				},
				new String[] {assetTag1.getName(), assetTag2.getName()}));

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(), null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(_layout.getPlid()),
				TestPropsValues.getPlid(), fragmentEntry.getCss(),
				fragmentEntry.getHtml(), fragmentEntry.getJs(),
				StringPool.BLANK,
				JSONUtil.put(
					FragmentEntryProcessorConstants.
						KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
					JSONUtil.put(
						"editable_text",
						JSONUtil.put(
							"classNameId",
							_portal.getClassNameId(
								objectDefinition.getClassName())
						).put(
							"classPK", objectEntry.getPrimaryKey()
						).put(
							"defaultValue", RandomTestUtil.randomString()
						).put(
							"fieldId", "content"
						))
				).toString(),
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				ServiceContextTestUtil.getServiceContext());

		Element element = _getElement(
			"data-lfr-editable-id", "editable_text", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		JSONArray jsonArray = JSONFactoryUtil.createJSONArray(
			element.attr("data-analytics-asset-categories"));

		JSONObject jsonObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(
			assetCategory1.getCategoryId(), jsonObject.getLong("id"));
		Assert.assertEquals(
			assetCategory1.getTitle(LocaleUtil.US),
			jsonObject.getString("name"));
		Assert.assertEquals(
			assetVocabulary.getVocabularyId(),
			jsonObject.getLong("vocabularyId"));
		Assert.assertEquals(
			assetVocabulary.getTitle(LocaleUtil.US),
			jsonObject.getString("vocabularyName"));

		jsonObject = jsonArray.getJSONObject(1);

		Assert.assertEquals(
			assetCategory2.getCategoryId(), jsonObject.getLong("id"));
		Assert.assertEquals(
			assetCategory2.getTitle(LocaleUtil.US),
			jsonObject.getString("name"));
		Assert.assertEquals(
			assetVocabulary.getVocabularyId(),
			jsonObject.getLong("vocabularyId"));
		Assert.assertEquals(
			assetVocabulary.getTitle(LocaleUtil.US),
			jsonObject.getString("vocabularyName"));

		jsonArray = JSONFactoryUtil.createJSONArray(
			element.attr("data-analytics-asset-tags"));

		jsonObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(assetTag1.getTagId(), jsonObject.getLong("id"));
		Assert.assertEquals(assetTag1.getName(), jsonObject.getString("name"));

		jsonObject = jsonArray.getJSONObject(1);

		Assert.assertEquals(assetTag2.getTagId(), jsonObject.getLong("id"));
		Assert.assertEquals(assetTag2.getName(), jsonObject.getString("name"));

		jsonArray = JSONFactoryUtil.createJSONArray(
			element.attr("data-analytics-asset-vocabularies"));

		jsonObject = jsonArray.getJSONObject(0);

		Assert.assertEquals(
			assetVocabulary.getVocabularyId(), jsonObject.getLong("id"));
		Assert.assertEquals(
			assetVocabulary.getTitle(LocaleUtil.US),
			jsonObject.getString("name"));

		Assert.assertEquals(1, jsonArray.length());
	}

	@Test
	public void testFragmentEntryProcessorEditableAssertAnalyticsAttributesWithMappedTextInEditMode()
		throws Exception {

		FragmentEntry fragmentEntry = _addFragmentEntry(
			"fragment_entry_editable_text.html");

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(), null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(_layout.getPlid()),
				TestPropsValues.getPlid(), fragmentEntry.getCss(),
				fragmentEntry.getHtml(), fragmentEntry.getJs(),
				StringPool.BLANK,
				JSONUtil.put(
					FragmentEntryProcessorConstants.
						KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
					JSONUtil.put(
						"editable_text",
						JSONUtil.put(
							"classNameId",
							_portal.getClassNameId(JournalArticle.class)
						).put(
							"classPK", journalArticle.getResourcePrimKey()
						).put(
							"defaultValue", RandomTestUtil.randomString()
						).put(
							"fieldId", "title"
						))
				).toString(),
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				ServiceContextTestUtil.getServiceContext());

		Element element = _getElement(
			"data-lfr-editable-id", "editable_text", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.EDIT);

		String attribute = element.attr("data-analytics-asset-action");

		Assert.assertTrue(attribute.isEmpty());
	}

	@Test
	public void testFragmentEntryProcessorEditableAssertAnalyticsAttributesWithMappedTextInViewMode()
		throws Exception {

		FragmentEntry fragmentEntry = _addFragmentEntry(
			"fragment_entry_editable_text.html");

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(), null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(_layout.getPlid()),
				TestPropsValues.getPlid(), fragmentEntry.getCss(),
				fragmentEntry.getHtml(), fragmentEntry.getJs(),
				StringPool.BLANK,
				JSONUtil.put(
					FragmentEntryProcessorConstants.
						KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
					JSONUtil.put(
						"editable_text",
						JSONUtil.put(
							"classNameId",
							_portal.getClassNameId(JournalArticle.class)
						).put(
							"classPK", journalArticle.getResourcePrimKey()
						).put(
							"defaultValue", RandomTestUtil.randomString()
						).put(
							"fieldId", "title"
						))
				).toString(),
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				ServiceContextTestUtil.getServiceContext());

		Element element = _getElement(
			"data-lfr-editable-id", "editable_text", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			AnalyticsAttributesUtil.ACTION_IMPRESSION,
			element.attr("data-analytics-asset-action"));
		Assert.assertEquals(
			"title", element.attr("data-analytics-asset-field"));
		Assert.assertEquals(
			String.valueOf(journalArticle.getResourcePrimKey()),
			element.attr("data-analytics-asset-id"));
		Assert.assertEquals(
			String.valueOf(journalArticle.getDDMStructureId()),
			element.attr("data-analytics-asset-subtype"));
		Assert.assertEquals(
			journalArticle.getTitle(LocaleUtil.US),
			element.attr("data-analytics-asset-title"));
		Assert.assertEquals(
			JournalArticle.class.getName(),
			element.attr("data-analytics-asset-type"));
	}

	@Test
	@TestInfo("LPD-89684")
	public void testFragmentEntryProcessorEditableAssertAnalyticsObjectTypeForContentStructuresFolder()
		throws Exception {

		_assertAnalyticsObjectType(
			"content",
			ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES);
	}

	@Test
	@TestInfo("LPD-89684")
	public void testFragmentEntryProcessorEditableAssertAnalyticsObjectTypeForFileTypesFolder()
		throws Exception {

		_assertAnalyticsObjectType(
			"file", ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_FILE_TYPES);
	}

	@Test
	@TestInfo("LPD-104492")
	public void testFragmentEntryProcessorEditableAssertContributedAnalyticsAttributes()
		throws Exception {

		Bundle bundle = FrameworkUtil.getBundle(
			EditableFragmentEntryProcessorTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		String value = RandomTestUtil.randomString();

		ServiceRegistration<AnalyticsAttributesContributor>
			serviceRegistration = bundleContext.registerService(
				AnalyticsAttributesContributor.class,
				(infoItemFieldMapped, locale) ->
					HashMapBuilder.<String, Object>put(
						"analytics-asset-action", value
					).put(
						"analytics-asset-title", value
					).put(
						"analytics-test-attribute", value
					).build(),
				null);

		try {
			FileEntry fileEntry = _addImageFileEntry(
				RandomTestUtil.randomString());

			Element element = _getElement(
				"data-lfr-editable-id", "link",
				_getEditableFieldValues(
					_portal.getClassNameId(FileEntry.class),
					fileEntry.getFileEntryId(), "FileEntry_previewURL",
					"link/fragment_entry_link_mapped_asset_field.json"),
				"link/fragment_entry_link_button.html", LocaleUtil.US,
				FragmentEntryLinkConstants.VIEW);

			Assert.assertEquals(
				AnalyticsAttributesUtil.ACTION_IMPRESSION,
				element.attr("data-analytics-asset-action"));
			Assert.assertEquals(
				fileEntry.getTitle(),
				element.attr("data-analytics-asset-title"));
			Assert.assertEquals(
				value, element.attr("data-analytics-test-attribute"));
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	@Test
	@TestInfo("LPD-34747")
	public void testFragmentEntryProcessorEditableLinkInlineValueEditMode()
		throws Exception {

		_testFragmentEntryProcessorEditableLinkInlineValue(
			"#", FragmentEntryLinkConstants.EDIT);
	}

	@Test
	@TestInfo("LPD-34747")
	public void testFragmentEntryProcessorEditableLinkInlineValueViewMode()
		throws Exception {

		_testFragmentEntryProcessorEditableLinkInlineValue(
			"https://www.liferay.com", FragmentEntryLinkConstants.VIEW);
	}

	@Test
	@TestInfo("LPD-115011")
	public void testFragmentEntryProcessorEditableLinkManualURLScheme()
		throws Exception {

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			StringUtil.replace(
				_readJSONFileToString("link/editable_values_link_inline.json"),
				"https://www.liferay.com", "javascript:void(0)"),
			"link/fragment_entry_link.html");

		Document document = _getDocument(
			_fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
				fragmentEntryLink,
				_getFragmentEntryProcessorContext(
					LocaleUtil.getSiteDefault(),
					FragmentEntryLinkConstants.VIEW)));

		Element body = document.body();

		Elements elements = body.getElementsByTag("a");

		Element element = elements.get(0);

		Assert.assertEquals("javascript:void(0)", element.attr("href"));
	}

	@Test
	@TestInfo("LPD-115011")
	public void testFragmentEntryProcessorEditableLinkMappedURLScheme()
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(), "javascript:alert(document.domain)",
			RandomTestUtil.randomString());

		Element element = _getElement(
			"data-lfr-editable-id", "link",
			_getEditableFieldValues(
				_portal.getClassNameId(JournalArticle.class),
				journalArticle.getResourcePrimKey(), "title",
				"link/fragment_entry_link_mapped_asset_field.json"),
			"link/fragment_entry_link_button.html", LocaleUtil.US,
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			"javascript%3aalert(document.domain)", element.attr("href"));
	}

	@Test
	public void testFragmentEntryProcessorEditableLinkWithNestedEditablesInHtml()
		throws Exception {

		_addFragmentEntry(
			"fragment_entry_with_editable_link_with_nested_editable_in_html." +
				"html");
	}

	@Test
	public void testFragmentEntryProcessorEditableMappedAssetField()
		throws Exception {

		FragmentEntry fragmentEntry = _addFragmentEntry("fragment_entry.html");

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(), null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(_layout.getPlid()),
				TestPropsValues.getPlid(), fragmentEntry.getCss(),
				fragmentEntry.getHtml(), fragmentEntry.getJs(),
				StringPool.BLANK, StringPool.BLANK, StringPool.BLANK, 0, null,
				fragmentEntry.getType(),
				ServiceContextTestUtil.getServiceContext());

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		String editableValues = _readJSONFileToString(
			"fragment_entry_link_mapped_asset_field.json");

		editableValues = StringUtil.replace(
			editableValues, new String[] {"CLASS_NAME_ID", "CLASS_PK"},
			new String[] {
				String.valueOf(_portal.getClassNameId(JournalArticle.class)),
				String.valueOf(journalArticle.getResourcePrimKey())
			});

		_fragmentEntryLinkLocalService.updateFragmentEntryLink(
			TestPropsValues.getUserId(),
			fragmentEntryLink.getFragmentEntryLinkId(), editableValues, true);

		int count =
			_layoutClassedModelUsageLocalService.
				getLayoutClassedModelUsagesCount(
					_portal.getClassNameId(JournalArticle.class),
					journalArticle.getResourcePrimKey());

		Assert.assertEquals(1, count);

		_fragmentEntryLinkLocalService.deleteFragmentEntryLink(
			fragmentEntryLink);

		count =
			_layoutClassedModelUsageLocalService.
				getLayoutClassedModelUsagesCount(
					_portal.getClassNameId(JournalArticle.class),
					journalArticle.getResourcePrimKey());

		Assert.assertEquals(0, count);
	}

	@Test
	@TestInfo({"LPD-73556", "LPD-107399"})
	public void testFragmentEntryProcessorEditableMappedDLImage()
		throws Exception {

		long classNameId = _portal.getClassNameId(FileEntry.class);
		String externalReferenceCode = RandomTestUtil.randomString();

		String editableValues = JSONUtil.put(
			FragmentEntryProcessorConstants.
				KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
			JSONUtil.put(
				"image-square",
				JSONUtil.put(
					"classNameId", classNameId
				).put(
					"externalReferenceCode", externalReferenceCode
				).put(
					"fieldId", "fileURL"
				))
		).toString();

		Element element = _getElement(
			"data-lfr-editable-id", "image-square", editableValues,
			"fragment_entry_image.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.EDIT);

		Assert.assertEquals(
			StringBundler.concat(
				"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAABAAAAAJCAYAAAA",
				"7KqwyAAAACXBIWXMAAAsTAAALEwEAmpwYAAAAAXNSR0IArs4c6QAAAARnQU1B",
				"AACxjwv8YQUAAAAkSURBVHgB7cxBEQAACAIwtH8Pzw52kxD8OBZgNXsPQUOUw",
				"CIgAz0DHTyygaAAAAAASUVORK5CYII="),
			GetterUtil.getString(element.attr("src")));

		FileEntry fileEntry = _addImageFileEntry(externalReferenceCode);

		element = _getElement(
			"data-lfr-editable-id", "image-square", editableValues,
			"fragment_entry_image.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.EDIT);

		Assert.assertEquals(
			fileEntry.getFileEntryId(),
			GetterUtil.getLong(element.attr("data-fileentryid")));

		editableValues = _getEditableFieldValues(
			classNameId, fileEntry.getFileEntryId(), "fileURL",
			"fragment_entry_link_mapped_asset_field_image.json");

		element = _getElement(
			"data-lfr-editable-id", "image-square", editableValues,
			"fragment_entry_image.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.EDIT);

		Assert.assertEquals(
			fileEntry.getFileEntryId(),
			GetterUtil.getLong(element.attr("data-fileentryid")));

		String src = element.attr("src");

		Assert.assertFalse(src.contains("imagePreview=1"));
		Assert.assertTrue(
			src.startsWith(_portal.getPathContext() + "/documents/"));
		Assert.assertEquals(
			_dlURLHelper.getPreviewURL(
				fileEntry, fileEntry.getFileVersion(),
				_serviceContext.getThemeDisplay(), StringPool.BLANK, true,
				false),
			src);
	}

	@Test
	public void testFragmentEntryProcessorEditableMappedDLImageBackgroundImageFileEntryId()
		throws Exception {

		FileEntry fileEntry = _addImageFileEntry(RandomTestUtil.randomString());

		String editableValues = _getEditableFieldValues(
			_portal.getClassNameId(FileEntry.class), fileEntry.getFileEntryId(),
			"fileURL",
			"fragment_entry_link_mapped_asset_field_background_image.json");

		Element element = _getElement(
			"data-lfr-background-image-id", "background-image", editableValues,
			"fragment_entry_background_image.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.EDIT);

		String style = element.attr("style");

		Assert.assertTrue(
			style.contains(
				"--background-image-file-entry-id: " +
					fileEntry.getFileEntryId() + ";"));
	}

	@Test
	public void testFragmentEntryProcessorEditableMappedDLImagePreviewURLWithDoAsUserId()
		throws Exception {

		FileEntry fileEntry = _addImageFileEntry(RandomTestUtil.randomString());

		String editableValues = _getEditableFieldValues(
			_portal.getClassNameId(FileEntry.class), fileEntry.getFileEntryId(),
			"FileEntry_previewImage",
			"fragment_entry_link_mapped_asset_field_image.json");

		ThemeDisplay themeDisplay = _serviceContext.getThemeDisplay();

		themeDisplay.setDoAsUserId(RandomTestUtil.randomString());

		Element element = _getElement(
			"data-lfr-editable-id", "image-square", editableValues,
			"fragment_entry_image.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.VIEW);

		String src = element.attr("src");

		Assert.assertTrue(
			src.contains("doAsUserId=" + themeDisplay.getDoAsUserId()));

		editableValues = _getEditableFieldValues(
			_portal.getClassNameId(FileEntry.class), fileEntry.getFileEntryId(),
			"FileEntry_downloadURL",
			"link/fragment_entry_link_mapped_asset_field_image.json");

		element = _getElement(
			"data-lfr-editable-id", "image-square", editableValues,
			"fragment_entry_image.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.VIEW
		).parent();

		String href = element.attr("href");

		Assert.assertTrue(
			href.contains("doAsUserId=" + themeDisplay.getDoAsUserId()));
	}

	@Test
	public void testFragmentEntryProcessorEditableMappedJournalArticleBackgroundImageFileEntryId()
		throws Exception {

		FileEntry fileEntry = _addImageFileEntry(RandomTestUtil.randomString());

		String editableValues = _getJournalArticleEditableFieldValues(
			"fragment_entry_link_mapped_asset_field_background_image.json",
			"fileURL", fileEntry);

		Element element = _getElement(
			"data-lfr-background-image-id", "background-image", editableValues,
			"fragment_entry_background_image.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.EDIT);

		String style = element.attr("style");

		Assert.assertTrue(
			style.contains(
				"--background-image-file-entry-id: " +
					fileEntry.getFileEntryId() + ";"));
	}

	@Test
	public void testFragmentEntryProcessorEditableMappedJournalArticleImageFileEntryId()
		throws Exception {

		FileEntry fileEntry = _addImageFileEntry(RandomTestUtil.randomString());

		String editableValues = _getJournalArticleEditableFieldValues(
			"fragment_entry_link_mapped_asset_field_image.json",
			"ImageFieldName", fileEntry);

		Element element = _getElement(
			"data-lfr-editable-id", "image-square", editableValues,
			"fragment_entry_image.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.EDIT);

		Assert.assertEquals(
			fileEntry.getFileEntryId(),
			GetterUtil.getLong(element.attr("data-fileentryid")));
	}

	@Test
	@TestInfo({"LPD-72706", "LPD-105357"})
	public void testFragmentEntryProcessorEditableWithCharacterReferences()
		throws Exception {

		_testFragmentEntryProcessorEditableWithCharacterReferencesInHTML();
		_testFragmentEntryProcessorEditableWithCharacterReferencesInMappedText();
		_testFragmentEntryProcessorEditableWithCharacterReferencesInText();
	}

	@Test(expected = FragmentEntryContentException.class)
	public void testFragmentEntryProcessorEditableWithDuplicateIds()
		throws Exception {

		_addFragmentEntry("fragment_entry_with_duplicate_editable_ids.html");
	}

	@Test
	public void testFragmentEntryProcessorEditableWithEmptyString()
		throws Exception {

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.createFragmentEntryLink(0);

		FragmentEntry fragmentEntry = _addFragmentEntry("fragment_entry.html");

		fragmentEntryLink.setHtml(fragmentEntry.getHtml());

		fragmentEntryLink.setEditableValues(
			_readJSONFileToString(
				"fragment_entry_link_editable_values_empty_string.json"));

		Assert.assertEquals(
			_getProcessedHTML("processed_fragment_entry_empty_string.html"),
			StringUtil.trim(
				_fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
					fragmentEntryLink,
					_getFragmentEntryProcessorContext(
						LocaleUtil.US, FragmentEntryLinkConstants.EDIT))));
	}

	@Test
	@TestInfo({"LPD-117359", "LPD-117360"})
	public void testFragmentEntryProcessorEditableWithImageAltFieldId()
		throws Exception {

		String description =
			RandomTestUtil.randomString() + " & " +
				RandomTestUtil.randomString();

		FileEntry fileEntry = _addImageFileEntry(
			description, RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_assertImageAlt(
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put(
					"image-square",
					JSONUtil.put(
						"classNameId", _portal.getClassNameId(FileEntry.class)
					).put(
						"classPK", fileEntry.getFileEntryId()
					).put(
						"config", JSONUtil.put("altFieldId", "title")
					).put(
						"fieldId", "fileURL"
					))
			).toString(),
			fileEntry.getTitle());
		_assertImageAlt(
			_getImageEditableValues(
				RandomTestUtil.randomString(), "description", fileEntry),
			description);
		_assertImageAlt(
			_getImageEditableValues(
				RandomTestUtil.randomString(), "title", fileEntry),
			fileEntry.getTitle());

		String alt = RandomTestUtil.randomString();

		_assertImageAlt(
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put(
					"image-square",
					JSONUtil.put(
						"config",
						JSONUtil.put(
							"alt", JSONUtil.put("en_US", alt)
						).put(
							"altFieldId", "title"
						)
					).put(
						"en_US", "https://" + RandomTestUtil.randomString()
					))
			).toString(),
			alt);
		_assertImageAlt(
			_getImageEditableValues(
				alt, RandomTestUtil.randomString(), fileEntry),
			alt);

		_assertImageAlt(
			_getImageEditableValues(
				RandomTestUtil.randomString(), "description",
				_addImageFileEntry(
					StringPool.BLANK, RandomTestUtil.randomString(),
					ServiceContextTestUtil.getServiceContext(
						_group.getGroupId()))),
			StringPool.BLANK);

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), DLFileEntryMetadata.class.getName(),
			DDMStructureTestUtil.getSampleDDMForm(
				"text", "string", "text", false, "text",
				new Locale[] {LocaleUtil.SPAIN, LocaleUtil.US}, LocaleUtil.US));

		DLFileEntryType dlFileEntryType =
			_dlFileEntryTypeLocalService.addFileEntryType(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				ddmStructure.getStructureId(), null,
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				DLFileEntryTypeConstants.FILE_ENTRY_TYPE_SCOPE_DEFAULT,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_dlFileEntryTypeLocalService.addDDMStructureLinks(
			dlFileEntryType.getFileEntryTypeId(),
			SetUtil.fromArray(ddmStructure.getStructureId()));

		DDMFormValues ddmFormValues = new DDMFormValues(
			DDMBeanTranslatorUtil.translate(ddmStructure.getDDMForm()));

		ddmFormValues.addAvailableLocale(LocaleUtil.SPAIN);
		ddmFormValues.addAvailableLocale(LocaleUtil.US);
		ddmFormValues.setDefaultLocale(LocaleUtil.US);

		DDMFormFieldValue ddmFormFieldValue = new DDMFormFieldValue();

		ddmFormFieldValue.setName("text");

		LocalizedValue localizedValue = new LocalizedValue(LocaleUtil.US);

		String spainText = RandomTestUtil.randomString();

		localizedValue.addString(LocaleUtil.SPAIN, spainText);

		String usText = RandomTestUtil.randomString();

		localizedValue.addString(LocaleUtil.US, usText);

		ddmFormFieldValue.setValue(localizedValue);

		ddmFormValues.addDDMFormFieldValue(ddmFormFieldValue);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute(
			DDMFormValues.class.getName() + StringPool.POUND +
				ddmStructure.getStructureId(),
			ddmFormValues);
		serviceContext.setAttribute(
			"fileEntryTypeId", dlFileEntryType.getFileEntryTypeId());

		String editableValues = _getImageEditableValues(
			RandomTestUtil.randomString(), "DDMStructure_text",
			_addImageFileEntry(
				StringPool.BLANK, RandomTestUtil.randomString(),
				serviceContext));

		_assertImageAlt(editableValues, spainText, LocaleUtil.SPAIN);
		_assertImageAlt(editableValues, usText, LocaleUtil.GERMANY);
		_assertImageAlt(editableValues, usText, LocaleUtil.US);

		_assertImageAlt(
			_getImageEditableValues(
				alt, "DDMStructure_text",
				_addImageFileEntry(
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					ServiceContextTestUtil.getServiceContext(
						_group.getGroupId()))),
			alt, LocaleUtil.US);

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			Collections.emptyMap(), DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_DOCUMENT", TestPropsValues.getCompanyId());

		String spainTitle = RandomTestUtil.randomString();
		String usTitle = RandomTestUtil.randomString();

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			depotEntry.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"file",
				() -> {
					FileEntry cmsFileEntry = _addImageFileEntry(
						StringPool.BLANK, RandomTestUtil.randomString(),
						ServiceContextTestUtil.getServiceContext(
							_group.getGroupId()));

					return cmsFileEntry.getFileEntryId();
				}
			).put(
				"title_i18n",
				HashMapBuilder.put(
					"en_US", usTitle
				).put(
					"es_ES", spainTitle
				).build()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		Map<String, Serializable> values = objectEntry.getValues();

		editableValues = _getImageEditableValues(
			RandomTestUtil.randomString(), "ObjectField_title",
			_dlAppLocalService.getFileEntry(
				GetterUtil.getLong(values.get("file"))));

		_assertImageAlt(editableValues, spainTitle, LocaleUtil.SPAIN);
		_assertImageAlt(editableValues, usTitle, LocaleUtil.GERMANY);
		_assertImageAlt(editableValues, usTitle, LocaleUtil.US);

		// Date field

		_testFragmentEntryProcessorEditableWithImageAltFieldIdOfDateField();
	}

	@Test
	@TestInfo("LPS-124056")
	public void testFragmentEntryProcessorEditableWithImageLazyLoading()
		throws Exception {

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.createFragmentEntryLink(0);

		FragmentEntry fragmentEntry = _addFragmentEntry("fragment_entry.html");

		fragmentEntryLink.setHtml(fragmentEntry.getHtml());

		fragmentEntryLink.setEditableValues(
			_readJSONFileToString(
				"fragment_entry_link_editable_values_without_image_lazy_" +
					"loading.json"));

		String content =
			_fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
				fragmentEntryLink,
				_getFragmentEntryProcessorContext(
					LocaleUtil.US, FragmentEntryLinkConstants.EDIT));

		Assert.assertFalse(content.contains("loading=\"lazy\""));

		fragmentEntryLink.setEditableValues(
			_readJSONFileToString(
				"fragment_entry_link_editable_values_with_image_lazy_loading." +
					"json"));

		content = _fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
			fragmentEntryLink,
			_getFragmentEntryProcessorContext(
				LocaleUtil.US, FragmentEntryLinkConstants.EDIT));

		Assert.assertTrue(content.contains("loading=\"lazy\""));
	}

	@Test(expected = FragmentEntryContentException.class)
	public void testFragmentEntryProcessorEditableWithInvalidTypeAttribute()
		throws Exception {

		_addFragmentEntry(
			"fragment_entry_with_invalid_editable_type_attribute.html");
	}

	@Test(expected = FragmentEntryContentException.class)
	public void testFragmentEntryProcessorEditableWithInvalidTypeAttributeInImageTag()
		throws Exception {

		_addFragmentEntry(
			"fragment_entry_with_invalid_editable_type_attribute_in_image_" +
				"tag.html");
	}

	@Test(expected = FragmentEntryContentException.class)
	public void testFragmentEntryProcessorEditableWithInvalidTypeAttributeInLinkTag()
		throws Exception {

		_addFragmentEntry(
			"fragment_entry_with_invalid_editable_type_attribute_in_link_tag." +
				"html");
	}

	@Test(expected = FragmentEntryContentException.class)
	public void testFragmentEntryProcessorEditableWithInvalidTypeAttributeInTextTag()
		throws Exception {

		_addFragmentEntry(
			"fragment_entry_with_invalid_editable_type_attribute_in_text_tag." +
				"html");
	}

	@Test
	@TestInfo("LPD-60383")
	public void testFragmentEntryProcessorEditableWithLocalizableImageAlt()
		throws Exception {

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.createFragmentEntryLink(0);

		FragmentEntry fragmentEntry = _addFragmentEntry("fragment_entry.html");

		fragmentEntryLink.setHtml(fragmentEntry.getHtml());

		fragmentEntryLink.setEditableValues(
			_readJSONFileToString(
				"fragment_entry_link_editable_values_localizable_image_alt." +
					"json"));

		Assert.assertThat(
			_fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
				fragmentEntryLink,
				_getFragmentEntryProcessorContext(
					LocaleUtil.US, FragmentEntryLinkConstants.EDIT)),
			CoreMatchers.containsString("en_US-alt"));

		Locale currentLocale = LocaleThreadLocal.getThemeDisplayLocale();

		LocaleThreadLocal.setThemeDisplayLocale(
			LocaleUtil.fromLanguageId("de_DE"));

		Assert.assertThat(
			_fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
				fragmentEntryLink,
				_getFragmentEntryProcessorContext(
					LocaleUtil.fromLanguageId("de_DE"),
					FragmentEntryLinkConstants.EDIT)),
			CoreMatchers.containsString("en_US-alt"));

		LocaleThreadLocal.setThemeDisplayLocale(
			LocaleUtil.fromLanguageId("es_ES"));

		Assert.assertThat(
			_fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
				fragmentEntryLink,
				_getFragmentEntryProcessorContext(
					LocaleUtil.fromLanguageId("es_ES"),
					FragmentEntryLinkConstants.EDIT)),
			CoreMatchers.containsString("es_ES-alt"));

		LocaleThreadLocal.setThemeDisplayLocale(currentLocale);
	}

	@Test
	@TestInfo("LPD-67912")
	public void testFragmentEntryProcessorEditableWithMappedLayout()
		throws Exception {

		FragmentEntry fragmentEntry =
			_fragmentCollectionContributorRegistry.getFragmentEntry(
				"BASIC_COMPONENT-heading");

		FragmentEntryLink fragmentEntryLink =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				JSONUtil.put(
					FragmentEntryProcessorConstants.
						KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
					JSONUtil.put(
						"element-text",
						JSONUtil.put(
							"config",
							JSONUtil.put(
								"layout",
								JSONUtil.put(
									"externalReferenceCode",
									_layout.getExternalReferenceCode()
								).put(
									"title", RandomTestUtil.randomString()
								)
							).put(
								"mapperType", "link"
							)
						).put(
							"defaultValue", RandomTestUtil.randomString()
						))
				).put(
					FragmentEntryProcessorConstants.
						KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
					JSONUtil.put("headingLevel", "h1")
				).toString(),
				fragmentEntry.getCss(), fragmentEntry.getConfiguration(),
				fragmentEntry.getExternalReferenceCode(), null,
				fragmentEntry.getHtml(), fragmentEntry.getJs(), _layout,
				fragmentEntry.getFragmentEntryKey(),
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(_layout.getPlid()),
				fragmentEntry.getType());

		_testEditableWithLinkedLayoutReferencedByExternalReferenceCode(
			fragmentEntryLink, _layout);

		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		fragmentEntryLink = ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put(
					"element-text",
					JSONUtil.put(
						"config",
						JSONUtil.put(
							"layout",
							JSONUtil.put(
								"externalReferenceCode",
								layout.getExternalReferenceCode()
							).put(
								"scopeExternalReferenceCode",
								group.getExternalReferenceCode()
							).put(
								"title", RandomTestUtil.randomString()
							)
						).put(
							"mapperType", "link"
						)
					).put(
						"defaultValue", RandomTestUtil.randomString()
					))
			).put(
				FragmentEntryProcessorConstants.
					KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put("headingLevel", "h1")
			).toString(),
			fragmentEntry.getCss(), fragmentEntry.getConfiguration(), null,
			null, fragmentEntry.getHtml(), fragmentEntry.getJs(), _layout,
			fragmentEntry.getFragmentEntryKey(),
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				_layout.getPlid()),
			fragmentEntry.getType());

		_testEditableWithLinkedLayoutReferencedByExternalReferenceCode(
			fragmentEntryLink, layout);
	}

	@Test
	public void testFragmentEntryProcessorEditableWithMatchedLanguage()
		throws Exception {

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.createFragmentEntryLink(0);

		FragmentEntry fragmentEntry = _addFragmentEntry("fragment_entry.html");

		fragmentEntryLink.setHtml(fragmentEntry.getHtml());

		fragmentEntryLink.setEditableValues(
			_readJSONFileToString(
				"fragment_entry_link_editable_values_matching_language.json"));

		Assert.assertEquals(
			_processedHTML,
			StringUtil.trim(
				_fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
					fragmentEntryLink,
					_getFragmentEntryProcessorContext(
						LocaleUtil.US, FragmentEntryLinkConstants.EDIT))));
	}

	@Test(expected = FragmentEntryContentException.class)
	public void testFragmentEntryProcessorEditableWithMissingAttributes()
		throws Exception {

		_addFragmentEntry(
			"fragment_entry_with_missing_editable_attributes.html");
	}

	@Test(expected = FragmentEntryContentException.class)
	public void testFragmentEntryProcessorEditableWithNestedDropZonesInHTML()
		throws Exception {

		_addFragmentEntry("fragment_entry_with_nested_drop_zones_in_html.html");
	}

	@Test(expected = FragmentEntryContentException.class)
	public void testFragmentEntryProcessorEditableWithNestedEditablesInHTML1()
		throws Exception {

		_addFragmentEntry("fragment_entry_with_nested_editable_in_html_1.html");
	}

	@Test(expected = FragmentEntryContentException.class)
	public void testFragmentEntryProcessorEditableWithNestedEditablesInHTML2()
		throws Exception {

		_addFragmentEntry("fragment_entry_with_nested_editable_in_html_2.html");
	}

	@Test(expected = FragmentEntryContentException.class)
	public void testFragmentEntryProcessorEditableWithNestedWidgetsInHTML()
		throws Exception {

		_addFragmentEntry("fragment_entry_with_nested_widgets_in_html.html");
	}

	@Test
	public void testFragmentEntryProcessorEditableWithUnmatchedLanguage()
		throws Exception {

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.createFragmentEntryLink(0);

		FragmentEntry fragmentEntry = _addFragmentEntry("fragment_entry.html");

		fragmentEntryLink.setHtml(fragmentEntry.getHtml());

		fragmentEntryLink.setEditableValues(
			_readJSONFileToString(
				"fragment_entry_link_editable_values_unmatching_language." +
					"json"));

		Assert.assertEquals(
			_processedHTML,
			StringUtil.trim(
				_fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
					fragmentEntryLink,
					_getFragmentEntryProcessorContext(
						LocaleUtil.CHINESE, FragmentEntryLinkConstants.EDIT))));
	}

	@Test
	public void testGetEmptyStringFromEmptyFieldValue() throws Exception {
		DDMFormField ddmFormField = new DDMFormField(
			"name", DDMFormFieldTypeConstants.TEXT);

		ddmFormField.setDataType("text");

		JournalArticle journalArticle = JournalTestUtil.addJournalArticle(
			_dataDefinitionResourceFactory, ddmFormField,
			_ddmFormValuesToFieldsConverter, StringPool.BLANK,
			_group.getGroupId(), _journalConverter);

		String editableValues = _readJSONFileToString(
			"fragment_entry_link_mapped_empty_field_value.json");

		editableValues = StringUtil.replace(
			editableValues,
			new String[] {"CLASS_NAME_ID", "CLASS_PK", "FIELD_ID"},
			new String[] {
				String.valueOf(_portal.getClassNameId(JournalArticle.class)),
				String.valueOf(journalArticle.getResourcePrimKey()),
				"DDMStructure_" + ddmFormField.getName()
			});

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			editableValues, "fragment_entry_editable_text.html");

		Element element = _getElement(
			"data-lfr-editable-id", "editable_text", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(StringPool.BLANK, element.text());
	}

	private DDMStructure _addDDMStructure(Group group, String content)
		throws Exception {

		DDMStructureTestHelper ddmStructureTestHelper =
			new DDMStructureTestHelper(
				_portal.getClassNameId(JournalArticle.class), group);

		return ddmStructureTestHelper.addStructure(
			_portal.getClassNameId(JournalArticle.class),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			_deserialize(content), StorageType.DEFAULT.getValue(),
			DDMStructureConstants.TYPE_DEFAULT);
	}

	private FragmentEntry _addFragmentEntry(String htmlFile) throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		FragmentCollection fragmentCollection =
			_fragmentCollectionService.addFragmentCollection(
				null, _group.getGroupId(), RandomTestUtil.randomString(),
				StringPool.BLANK, serviceContext);

		return _fragmentEntryService.addFragmentEntry(
			null, _group.getGroupId(),
			fragmentCollection.getFragmentCollectionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			_readFileToString(htmlFile), null, false, null, null, 0, false,
			false, FragmentConstants.TYPE_SECTION, null,
			WorkflowConstants.STATUS_APPROVED, serviceContext);
	}

	private FragmentEntryLink _addFragmentEntryLink(
			String editableValues, String htmlFileName)
		throws Exception {

		FragmentEntry fragmentEntry = _addFragmentEntry(htmlFileName);

		return _fragmentEntryLinkLocalService.addFragmentEntryLink(
			null, TestPropsValues.getUserId(), _group.getGroupId(), null,
			fragmentEntry.getExternalReferenceCode(), null,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				_layout.getPlid()),
			TestPropsValues.getPlid(), fragmentEntry.getCss(),
			fragmentEntry.getHtml(), fragmentEntry.getJs(), StringPool.BLANK,
			editableValues, StringPool.BLANK, 0, null, fragmentEntry.getType(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private FileEntry _addImageFileEntry(String externalReferenceCode)
		throws Exception {

		return _addImageFileEntry(
			StringPool.BLANK, externalReferenceCode,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private FileEntry _addImageFileEntry(
			String description, String externalReferenceCode,
			ServiceContext serviceContext)
		throws Exception {

		byte[] bytes = FileUtil.getBytes(
			EditableFragmentEntryProcessorTest.class,
			"/com/liferay/fragment/entry/processor/editable/test/dependencies" +
				"/image.jpg");

		InputStream inputStream = new UnsyncByteArrayInputStream(bytes);

		LocalRepository localRepository =
			RepositoryProviderUtil.getLocalRepository(_group.getGroupId());

		return localRepository.addFileEntry(
			externalReferenceCode, TestPropsValues.getUserId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), ContentTypes.IMAGE_JPEG,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			description, StringPool.BLANK, inputStream, bytes.length, null,
			null, null, serviceContext);
	}

	private JournalArticle _addJournalArticle(
			DDMStructure ddmStructure, String fieldId, FileEntry fileEntry)
		throws Exception {

		User user = TestPropsValues.getUser();

		Locale defaultLocale = LocaleUtil.getSiteDefault();

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class));

		Calendar displayCalendar = CalendarFactoryUtil.getCalendar(
			user.getTimeZone());

		return _journalArticleLocalService.addArticle(
			null, user.getUserId(), _group.getGroupId(), 0,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT, 0, StringPool.BLANK,
			true, JournalArticleConstants.VERSION_DEFAULT,
			HashMapBuilder.put(
				defaultLocale, RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				defaultLocale, defaultLocale.toString()
			).build(),
			HashMapBuilder.put(
				defaultLocale, RandomTestUtil.randomString()
			).build(),
			StringUtil.replace(
				_readFileToString("dynamic_content.xml"),
				new String[] {"[$FIELD_ID$]", "[$IMAGE_JSON$]"},
				new String[] {fieldId, _toJSON(fileEntry)}),
			ddmStructure.getStructureId(), ddmTemplate.getTemplateKey(), null,
			displayCalendar.get(Calendar.MONTH),
			displayCalendar.get(Calendar.DATE),
			displayCalendar.get(Calendar.YEAR),
			displayCalendar.get(Calendar.HOUR_OF_DAY),
			displayCalendar.get(Calendar.MINUTE), 0, 0, 0, 0, 0, true, 0, 0, 0,
			0, 0, true, true, false, 0, 0, null, null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private ObjectAction _addObjectAction(
			Map<Locale, String> labelMap, long objectDefinitionId)
		throws Exception {

		return _objectActionLocalService.addObjectAction(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			objectDefinitionId, true, StringPool.BLANK,
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			labelMap, RandomTestUtil.randomString(),
			ObjectActionExecutorConstants.KEY_WEBHOOK,
			ObjectActionTriggerConstants.KEY_STANDALONE,
			UnicodePropertiesBuilder.put(
				"secret", "standalone"
			).put(
				"url", "https://standalone.com"
			).build(),
			false);
	}

	private ObjectDefinition _addObjectDefinition() throws Exception {
		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.addCustomObjectDefinition(
				null, TestPropsValues.getUserId(), 0, null, null, true, false,
				true, false, true, false, false, false, false, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.getRandomName(), null,
				"control_panel.sites",
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				false, ObjectDefinitionConstants.SCOPE_SITE,
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
				Collections.emptyList(), null, Collections.emptyList(),
				new ServiceContext());

		ObjectField objectField = ObjectFieldUtil.addCustomObjectField(
			new TextObjectFieldBuilder(
			).userId(
				TestPropsValues.getUserId()
			).indexed(
				true
			).indexedAsKeyword(
				true
			).labelMap(
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
			).name(
				"myText"
			).objectDefinitionId(
				objectDefinition.getObjectDefinitionId()
			).build());

		objectDefinition.setTitleObjectFieldId(objectField.getObjectFieldId());

		objectDefinition = _objectDefinitionLocalService.updateObjectDefinition(
			objectDefinition);

		return _objectDefinitionLocalService.publishCustomObjectDefinition(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId());
	}

	private ObjectEntry _addObjectEntry(long objectDefinitionId)
		throws Exception {

		return _addObjectEntry(_group.getGroupId(), objectDefinitionId);
	}

	private ObjectEntry _addObjectEntry(long groupId, long objectDefinitionId)
		throws Exception {

		return _objectEntryLocalService.addObjectEntry(
			groupId, TestPropsValues.getUserId(), objectDefinitionId,
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"text", RandomTestUtil.randomString()
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	private void _assertAnalyticsObjectType(
			String expectedObjectType, String objectFolderExternalReferenceCode)
		throws Exception {

		FragmentEntry fragmentEntry = _addFragmentEntry(
			"fragment_entry_editable_text.html");

		ObjectFolder objectFolder =
			_objectFolderLocalService.fetchObjectFolderByExternalReferenceCode(
				objectFolderExternalReferenceCode,
				TestPropsValues.getCompanyId());

		boolean objectFolderCreated = false;

		if (objectFolder == null) {
			objectFolder = _objectFolderLocalService.addObjectFolder(
				objectFolderExternalReferenceCode, TestPropsValues.getUserId(),
				LocalizedMapUtil.getLocalizedMap(
					objectFolderExternalReferenceCode),
				RandomTestUtil.randomString());

			objectFolderCreated = true;
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.addCustomObjectDefinition(
				null, TestPropsValues.getUserId(),
				objectFolder.getObjectFolderId(), null, null, true, false, true,
				false, true, false, false, false, false, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.getRandomName(), null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				true, ObjectDefinitionConstants.SCOPE_DEPOT,
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
				Collections.singletonList(
					new ObjectDefinitionSettingBuilder(
					).name(
						ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS
					).value(
						StringPool.TRUE
					).build()),
				Collections.singletonList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING, true, true, null,
						RandomTestUtil.randomString(), "title", false)),
				Collections.emptyList(), new ServiceContext());

		objectDefinition =
			_objectDefinitionLocalService.publishCustomObjectDefinition(
				TestPropsValues.getUserId(),
				objectDefinition.getObjectDefinitionId());

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			Collections.emptyMap(), DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			depotEntry.getGroupId(), objectDefinition,
			HashMapBuilder.<String, Serializable>put(
				"title", RandomTestUtil.randomString()
			).build());

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(), null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(_layout.getPlid()),
				TestPropsValues.getPlid(), fragmentEntry.getCss(),
				fragmentEntry.getHtml(), fragmentEntry.getJs(),
				StringPool.BLANK,
				JSONUtil.put(
					FragmentEntryProcessorConstants.
						KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
					JSONUtil.put(
						"editable_text",
						JSONUtil.put(
							"classNameId",
							_portal.getClassNameId(
								objectDefinition.getClassName())
						).put(
							"classPK", objectEntry.getPrimaryKey()
						).put(
							"defaultValue", RandomTestUtil.randomString()
						).put(
							"fieldId", "title"
						))
				).toString(),
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				ServiceContextTestUtil.getServiceContext());

		Element element = _getElement(
			"data-lfr-editable-id", "editable_text", fragmentEntryLink,
			LocaleUtil.US, FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(
			expectedObjectType, element.attr("data-analytics-object-type"));

		if (objectDefinition != null) {
			_objectDefinitionLocalService.deleteObjectDefinition(
				objectDefinition.getObjectDefinitionId());
		}

		if (objectFolderCreated) {
			_objectFolderLocalService.deleteObjectFolder(objectFolder);
		}
	}

	private void _assertEditableText(String defaultValue, String expectedText)
		throws Exception {

		Element element = _getElement(
			"data-lfr-editable-id", "editable_text",
			_getEditableValues(defaultValue, "editable_text"),
			"fragment_entry_editable_text.html", LocaleUtil.US,
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(expectedText, element.text());
	}

	private void _assertElementAttribute(
		String attributeName, long attributeValue, Element element) {

		if (attributeValue > 0) {
			Assert.assertEquals(
				String.valueOf(attributeValue), element.attr(attributeName));
		}
		else {
			Assert.assertFalse(element.hasAttr(attributeName));
		}
	}

	private void _assertElementAttribute(
		String attributeName, String attributeValue, Element element) {

		if (Validator.isNotNull(attributeValue)) {
			Assert.assertEquals(attributeValue, element.attr(attributeName));
		}
		else {
			Assert.assertFalse(element.hasAttr(attributeName));
		}
	}

	private void _assertImageAlt(String editableValues, String expectedAlt)
		throws Exception {

		_assertImageAlt(editableValues, expectedAlt, LocaleUtil.US);
	}

	private void _assertImageAlt(
			String editableValues, String expectedAlt, Locale locale)
		throws Exception {

		Locale themeDisplayLocale = LocaleThreadLocal.getThemeDisplayLocale();

		LocaleThreadLocal.setThemeDisplayLocale(locale);

		try {
			Element element = _getElement(
				"data-lfr-editable-id", "image-square", editableValues,
				"fragment_entry_image.html", locale,
				FragmentEntryLinkConstants.VIEW);

			Assert.assertTrue(element.hasAttr("alt"));
			Assert.assertEquals(expectedAlt, element.attr("alt"));
		}
		finally {
			LocaleThreadLocal.setThemeDisplayLocale(themeDisplayLocale);
		}
	}

	private DDMForm _deserialize(String content) {
		DDMFormDeserializerDeserializeRequest.Builder builder =
			DDMFormDeserializerDeserializeRequest.Builder.newBuilder(content);

		DDMFormDeserializerDeserializeResponse
			ddmFormDeserializerDeserializeResponse =
				_jsonDDMFormDeserializer.deserialize(builder.build());

		return ddmFormDeserializerDeserializeResponse.getDDMForm();
	}

	private String _getDisplayPageURL(
			String className, long classNameId, ObjectEntry objectEntry)
		throws Exception {

		DisplayPageTemplateTestUtil.addDisplayPageTemplate(
			objectEntry.getGroupId(), classNameId, null, true,
			WorkflowConstants.STATUS_APPROVED);

		InfoItemFieldValuesProvider infoItemFieldValuesProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemFieldValuesProvider.class, className);

		InfoFieldValue<?> infoFieldValue =
			infoItemFieldValuesProvider.getInfoFieldValue(
				objectEntry, "ObjectEntry_displayPageURL");

		String displayPageURL = (String)infoFieldValue.getValue();

		Assert.assertTrue(Validator.isNotNull(displayPageURL));

		return displayPageURL;
	}

	private Document _getDocument(String html) {
		Document document = Jsoup.parseBodyFragment(html);

		Document.OutputSettings outputSettings = new Document.OutputSettings();

		outputSettings.prettyPrint(false);

		document.outputSettings(outputSettings);

		return document;
	}

	private String _getEditableFieldValues(
			long classNameId, long classPK, String fieldId, String fileName)
		throws Exception {

		String editableValues = _readJSONFileToString(fileName);

		return StringUtil.replace(
			editableValues,
			new String[] {"CLASS_NAME_ID", "CLASS_PK", "FIELD_ID"},
			new String[] {
				String.valueOf(classNameId), String.valueOf(classPK), fieldId
			});
	}

	private String _getEditableFieldValues(
			long classNameId, long classPK, String fieldId, String fileName,
			long groupId, long layoutId)
		throws Exception {

		String editableValues = _readJSONFileToString(fileName);

		return StringUtil.replace(
			editableValues,
			new String[] {
				"CLASS_NAME_ID", "CLASS_PK", "FIELD_ID", "GROUP_ID", "LAYOUT_ID"
			},
			new String[] {
				String.valueOf(classNameId), String.valueOf(classPK), fieldId,
				String.valueOf(groupId), String.valueOf(layoutId)
			});
	}

	private String _getEditableValues(
			long classNameId, long classPK, String externalReferenceCode,
			String fieldId, String fileName, String scopeExternalReferenceCode)
		throws Exception {

		return StringUtil.replace(
			_readJSONFileToString(fileName),
			new String[] {
				"[$CLASS_NAME_ID$]", "[$CLASS_PK$]",
				"[$EXTERNAL_REFERENCE_CODE$]", "[$FIELD_ID$]",
				"[$SCOPE_EXTERNAL_REFERENCE_CODE$]"
			},
			new String[] {
				String.valueOf(classNameId), String.valueOf(classPK),
				externalReferenceCode, fieldId, scopeExternalReferenceCode
			});
	}

	private String _getEditableValues(String defaultValue, String editableId) {
		JSONObject jsonObject = JSONUtil.put(
			FragmentEntryProcessorConstants.
				KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
			JSONUtil.put(
				editableId, JSONUtil.put("defaultValue", defaultValue)));

		return jsonObject.toString();
	}

	private Element _getElement(
			String dataAttributeName, String editableId,
			FragmentEntryLink fragmentEntryLink, Locale locale, String mode)
		throws Exception {

		String processedFragmentEntryLinkHTML =
			_fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
				fragmentEntryLink,
				_getFragmentEntryProcessorContext(locale, mode));

		Document document = _getDocument(processedFragmentEntryLinkHTML);

		Element body = document.body();

		Elements elements = body.getElementsByAttributeValue(
			dataAttributeName, editableId);

		return elements.get(0);
	}

	private Element _getElement(
			String dataAttributeName, String editableId, String editableValues,
			String htmlFileName, Locale locale, String mode)
		throws Exception {

		return _getElement(
			dataAttributeName, editableId,
			_addFragmentEntryLink(editableValues, htmlFileName), locale, mode);
	}

	private FragmentEntryProcessorContext _getFragmentEntryProcessorContext(
			Locale locale, String mode)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			ContentLayoutTestUtil.getMockHttpServletRequest(
				_company, _group, _layout);

		ThemeDisplay themeDisplay =
			(ThemeDisplay)mockHttpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		themeDisplay.setLanguageId(LocaleUtil.toLanguageId(locale));
		themeDisplay.setLocale(locale);

		return new DefaultFragmentEntryProcessorContext(
			_layout.getCompanyId(), mockHttpServletRequest,
			new MockHttpServletResponse(), locale, mode, _layout.getGroupId());
	}

	private String _getImageEditableValues(
		String alt, String altFieldId, FileEntry fileEntry) {

		return JSONUtil.put(
			FragmentEntryProcessorConstants.
				KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
			JSONUtil.put(
				"image-square",
				JSONUtil.put(
					"config",
					JSONUtil.put(
						"alt", JSONUtil.put("en_US", alt)
					).put(
						"altFieldId", altFieldId
					)
				).put(
					"en_US",
					JSONUtil.put(
						"fileEntryId", fileEntry.getFileEntryId()
					).put(
						"url", RandomTestUtil.randomString()
					)
				))
		).toString();
	}

	private String _getJournalArticleEditableFieldValues(
			String editableValuesFileName, String fieldId, FileEntry fileEntry)
		throws Exception {

		String ddmStructureContent = _readJSONFileToString(
			"ddm_structure.json");

		ddmStructureContent = StringUtil.replace(
			ddmStructureContent, "FIELD_NAME", fieldId);

		DDMStructure ddmStructure = _addDDMStructure(
			_group, ddmStructureContent);

		JournalArticle journalArticle = _addJournalArticle(
			ddmStructure, fieldId, fileEntry);

		return _getEditableFieldValues(
			_portal.getClassNameId(JournalArticle.class),
			journalArticle.getResourcePrimKey(), fieldId,
			editableValuesFileName);
	}

	private String _getProcessedHTML(String fileName) throws Exception {
		Document document = Jsoup.parseBodyFragment(
			_readFileToString(fileName));

		document.outputSettings(
			new Document.OutputSettings() {
				{
					prettyPrint(false);
				}
			});

		Element bodyElement = document.body();

		return bodyElement.html();
	}

	private String _readFileToString(String fileName) throws Exception {
		Class<?> clazz = getClass();

		return StringUtil.read(
			clazz.getClassLoader(),
			"com/liferay/fragment/entry/processor/editable/test/dependencies/" +
				fileName);
	}

	private String _readJSONFileToString(String jsonFileName) throws Exception {
		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			_readFileToString(jsonFileName));

		return jsonObject.toString();
	}

	private void _testEditableWithLinkedLayoutReferencedByExternalReferenceCode(
			FragmentEntryLink fragmentEntryLink, Layout layout)
		throws Exception {

		String content =
			_fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
				fragmentEntryLink,
				_getFragmentEntryProcessorContext(
					LocaleUtil.getMostRelevantLocale(),
					FragmentEntryLinkConstants.VIEW));

		Assert.assertTrue(
			content.contains(
				_portal.getLayoutRelativeURL(
					layout, _serviceContext.getThemeDisplay())));
	}

	private void
			_testFragmentEntryProcessorEditableActionMappedActionOnSuccessDisplayPage(
				long classNameId, long classPK, String displayPageURL,
				String editableValues, String fieldId, String interaction)
		throws Exception {

		Element element = _getElement(
			"data-lfr-editable-id", "editable_action", editableValues,
			"action/fragment_entry_action.html", LocaleUtil.getSiteDefault(),
			FragmentEntryLinkConstants.VIEW);

		_assertElementAttribute("data-lfr-class-name-id", classNameId, element);
		_assertElementAttribute("data-lfr-class-pk", classPK, element);
		_assertElementAttribute("data-lfr-field-id", fieldId, element);
		_assertElementAttribute(
			"data-lfr-on-success-interaction", interaction, element);
		_assertElementAttribute(
			"data-lfr-on-success-page-url", displayPageURL, element);
	}

	private void _testFragmentEntryProcessorEditableLinkInlineValue(
			String expectedHref, String mode)
		throws Exception {

		String editableValues = _readJSONFileToString(
			"link/editable_values_link_inline.json");

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			editableValues, "link/fragment_entry_link.html");

		String processedFragmentEntryLinkHTML =
			_fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
				fragmentEntryLink,
				_getFragmentEntryProcessorContext(
					LocaleUtil.getSiteDefault(), mode));

		Document document = _getDocument(processedFragmentEntryLinkHTML);

		Element body = document.body();

		Elements elements = body.getElementsByTag("a");

		Element element = elements.get(0);

		Assert.assertEquals(expectedHref, element.attr("href"));
		Assert.assertEquals(
			"Default Editable Values Link Text", element.text());
	}

	private void _testFragmentEntryProcessorEditableWithCharacterReferencesInHTML()
		throws Exception {

		Element element = _getElement(
			"data-lfr-editable-id", "editable_html",
			_getEditableValues(
				"10&nbsp;kg &mdash; 50&hellip;100", "editable_html"),
			"fragment_entry_editable_html.html", LocaleUtil.US,
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals("10&nbsp;kg — 50…100", element.html());
	}

	private void _testFragmentEntryProcessorEditableWithCharacterReferencesInMappedText()
		throws Exception {

		String title = "<script>alert(456)</script>";

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(), title, RandomTestUtil.randomString());

		Element element = _getElement(
			"data-lfr-editable-id", "editable_text",
			_getEditableFieldValues(
				_portal.getClassNameId(JournalArticle.class),
				journalArticle.getResourcePrimKey(), "title",
				"fragment_entry_link_mapped_asset_field.json"),
			"fragment_entry_editable_text.html", LocaleUtil.US,
			FragmentEntryLinkConstants.VIEW);

		Assert.assertEquals(title, element.text());
	}

	private void _testFragmentEntryProcessorEditableWithCharacterReferencesInText()
		throws Exception {

		_assertEditableText("Liferay&#39;s", "Liferay's");
		_assertEditableText("Tom &amp; Jerry", "Tom & Jerry");
		_assertEditableText("say &#34;hi&#34;", "say \"hi\"");
	}

	private void _testFragmentEntryProcessorEditableWithImageAltFieldIdOfDateField()
		throws Exception {

		FileEntry fileEntry = _addImageFileEntry(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Element element = _getElement(
			"data-lfr-editable-id", "editable_text",
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put(
					"editable_text",
					JSONUtil.put(
						"classNameId", _portal.getClassNameId(FileEntry.class)
					).put(
						"classPK", fileEntry.getFileEntryId()
					).put(
						"fieldId", "createDate"
					))
			).toString(),
			"fragment_entry_editable_text.html", LocaleUtil.US,
			FragmentEntryLinkConstants.VIEW);

		Assert.assertTrue(Validator.isNotNull(element.text()));

		_assertImageAlt(
			_getImageEditableValues(
				RandomTestUtil.randomString(), "createDate", fileEntry),
			element.text());
	}

	private String _toJSON(FileEntry fileEntry) {
		return JSONUtil.put(
			"alt", StringPool.BLANK
		).put(
			"description", StringPool.BLANK
		).put(
			"fileEntryId", fileEntry.getFileEntryId()
		).put(
			"groupId", fileEntry.getGroupId()
		).put(
			"name", fileEntry.getFileName()
		).put(
			"title", fileEntry.getTitle()
		).put(
			"type", "journal"
		).put(
			"uuid", fileEntry.getUuid()
		).toString();
	}

	private Company _company;
	private CompanyConfigurationTemporarySwapper
		_companyConfigurationTemporarySwapper;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DataDefinitionResource.Factory _dataDefinitionResourceFactory;

	@Inject
	private DDMFormValuesToFieldsConverter _ddmFormValuesToFieldsConverter;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DLFileEntryTypeLocalService _dlFileEntryTypeLocalService;

	@Inject
	private DLURLHelper _dlURLHelper;

	@Inject
	private FragmentCollectionContributorRegistry
		_fragmentCollectionContributorRegistry;

	@Inject
	private FragmentCollectionService _fragmentCollectionService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private FragmentEntryProcessorRegistry _fragmentEntryProcessorRegistry;

	@Inject
	private FragmentEntryService _fragmentEntryService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private JournalConverter _journalConverter;

	@Inject(filter = "ddm.form.deserializer.type=json")
	private DDMFormDeserializer _jsonDDMFormDeserializer;

	private Layout _layout;

	@Inject
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Inject
	private ObjectActionLocalService _objectActionLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectFolderLocalService _objectFolderLocalService;

	private Locale _originalSiteDefaultLocale;
	private Locale _originalThemeDisplayDefaultLocale;

	@Inject
	private Portal _portal;

	private String _processedHTML;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	private ServiceContext _serviceContext;

}