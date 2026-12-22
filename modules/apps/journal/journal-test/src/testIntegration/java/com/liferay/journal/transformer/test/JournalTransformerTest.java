/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.transformer.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.data.engine.rest.dto.v2_0.DataDefinition;
import com.liferay.data.engine.rest.resource.v2_0.DataDefinitionResource;
import com.liferay.data.engine.rest.test.util.DataDefinitionTestUtil;
import com.liferay.document.library.kernel.util.DLUtil;
import com.liferay.document.library.test.util.DLAppTestUtil;
import com.liferay.dynamic.data.mapping.form.field.type.constants.DDMFormFieldTypeConstants;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMFormField;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMTemplateTestUtil;
import com.liferay.dynamic.data.mapping.util.DDMDataDefinitionConverter;
import com.liferay.journal.constants.JournalArticleConstants;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.constants.JournalPortletKeys;
import com.liferay.journal.constants.JournalStructureConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.journal.util.JournalHelper;
import com.liferay.layout.display.page.LayoutDisplayPageProviderRegistry;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.cache.CacheRegistryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.PortletRequestModel;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.service.ThemeLocalService;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.template.TemplateConstants;
import com.liferay.portal.kernel.template.TemplateHandler;
import com.liferay.portal.kernel.template.TemplateHandlerRegistryUtil;
import com.liferay.portal.kernel.template.TemplateVariableDefinition;
import com.liferay.portal.kernel.template.TemplateVariableGroup;
import com.liferay.portal.kernel.templateparser.TemplateNode;
import com.liferay.portal.kernel.templateparser.TransformerListener;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleThreadLocal;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.util.TimeZoneUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.kernel.xml.SAXReaderUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.lang.reflect.Method;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Marcellus Tavares
 */
@RunWith(Arquillian.class)
public class JournalTransformerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@BeforeClass
	public static void setUpClass() throws Exception {
		Class<?> journalUtilClass = ReflectionTestUtil.getFieldValue(
			JournalTestUtil.class, "_JOURNAL_UTIL_CLASS");

		ClassLoader classLoader = journalUtilClass.getClassLoader();

		Class<?> journalTransformerClass = classLoader.loadClass(
			"com.liferay.journal.internal.transformer.JournalTransformer");

		_journalTransformer = ReflectionUtil.newInstance(
			journalTransformerClass);
		_transformMethod = ReflectionTestUtil.getMethod(
			journalTransformerClass, "transform", JournalArticle.class,
			DDMTemplate.class, JournalHelper.class, String.class,
			LayoutDisplayPageProviderRegistry.class, List.class,
			PortletRequestModel.class, boolean.class, String.class,
			ThemeDisplay.class, String.class);

		Bundle bundle = FrameworkUtil.getBundle(journalUtilClass);

		_serviceTrackerList = ServiceTrackerListFactory.open(
			bundle.getBundleContext(), TransformerListener.class,
			"(jakarta.portlet.name=" + JournalPortletKeys.JOURNAL + ")");
	}

	@AfterClass
	public static void tearDownClass() {
		_serviceTrackerList.close();
	}

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		DataDefinition dataDefinition =
			DataDefinitionTestUtil.addDataDefinition(
				"journal", _dataDefinitionResourceFactory, _group.getGroupId(),
				StringUtil.replace(
					_read("data_definition.json"),
					new String[] {"[$FIELD_SET_NAME$]"},
					new String[] {"FieldsGroup19507604"}),
				TestPropsValues.getUser());

		_journalArticle = JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			StringUtil.replace(
				_read("journal_article_content.xml"),
				new String[] {"[$FIELD_SET_NAME$]"},
				new String[] {"FieldsGroup19507604"}),
			dataDefinition.getDataDefinitionKey(), null);
	}

	@Test
	public void testCreateTemplateNode() {
		_testCreateTemplateNodeDocumentLibraryDDMFormField();
		_testCreateTemplateNodeNumericDDMFormFieldWithMismatchedLocale(
			LocaleUtil.SPAIN, LocaleUtil.US, "20.3", "20,30");
		_testCreateTemplateNodeNumericDDMFormFieldWithMismatchedLocale(
			LocaleUtil.US, LocaleUtil.SPAIN, "123,45", "123.45");
		_testCreateTemplateNodeNumericDDMFormFieldWithTrailingZero(
			"2,3", LocaleUtil.SPAIN, "2,30");
		_testCreateTemplateNodeNumericDDMFormFieldWithTrailingZero(
			"2.3", LocaleUtil.US, "2.30");
		_testCreateTemplateNodeMultipleSelectTypeDDMFormFieldWithOptions();
		_testCreateTemplateNodeMultipleSelectTypeDDMFormFieldWithoutOptions();
		_testCreateTemplateNodeSingleSelectTypeDDMFormFieldWithOptions();
		_testCreateTemplateNodeTextDDMFormFieldWithHTML();
		_testCreateTemplateNodeTextDDMFormFieldWithPlaintext();
	}

	@Test
	public void testFTLTransformation() throws Exception {
		Assert.assertEquals(
			"Joe Bloggs - print",
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${name.getData()} - ${viewMode}", null,
				Constants.PRINT));
	}

	@Test
	public void testIncludeNestedFieldBackwardsCompatibility()
		throws Exception {

		DataDefinition dataDefinition =
			DataDefinitionTestUtil.addDataDefinition(
				"journal", _dataDefinitionResourceFactory, _group.getGroupId(),
				StringUtil.replace(
					_read("data_definition.json"),
					new String[] {"[$FIELD_SET_NAME$]"},
					new String[] {"birthdayFieldSet"}),
				TestPropsValues.getUser());

		_journalArticle = JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			StringUtil.replace(
				_read("journal_article_content.xml"),
				new String[] {"[$FIELD_SET_NAME$]"},
				new String[] {"birthdayFieldSet"}),
			dataDefinition.getDataDefinitionKey(), null);

		Assert.assertEquals(
			"2022-11-26",
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${birthday.getData()}", null, Constants.VIEW));
	}

	@Test
	public void testJournalReservedVariables() throws Exception {
		TemplateHandler journalTemplateHandler =
			TemplateHandlerRegistryUtil.getTemplateHandler(
				JournalArticle.class.getName());

		Map<String, TemplateVariableGroup> templateVariableGroups =
			journalTemplateHandler.getTemplateVariableGroups(
				_journalArticle.getDDMStructureId(),
				TemplateConstants.LANG_TYPE_FTL,
				LocaleUtil.getMostRelevantLocale());

		TemplateVariableGroup journalReservedTemplateVariableGroup =
			templateVariableGroups.get("journal-reserved");

		Assert.assertNotNull(journalReservedTemplateVariableGroup);

		User user = TestPropsValues.getUser();
		String languageId = _journalArticle.getDefaultLanguageId();
		List<TransformerListener> transformerListeners = ListUtil.filter(
			_serviceTrackerList.toList(), TransformerListener::isEnabled);

		_assertReservedVariable(
			StringPool.BLANK, "tags", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_ASSET_TAG_NAMES,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			user.getComments(), "comments", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_AUTHOR_COMMENTS,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			user.getEmailAddress(), "author-email-address", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_AUTHOR_EMAIL_ADDRESS,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			String.valueOf(user.getUserId()), "author-id", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_AUTHOR_ID,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			user.getJobTitle(), "author-job-title", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_AUTHOR_JOB_TITLE,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			user.getFullName(), "author-name", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_AUTHOR_NAME,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			Time.getRFC822(_journalArticle.getCreateDate()), "create-date",
			languageId, JournalStructureConstants.RESERVED_ARTICLE_CREATE_DATE,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			_journalArticle.getDescription(languageId), "description",
			languageId, JournalStructureConstants.RESERVED_ARTICLE_DESCRIPTION,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			Time.getRFC822(_journalArticle.getDisplayDate()), "display-date",
			languageId, JournalStructureConstants.RESERVED_ARTICLE_DISPLAY_DATE,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			_journalArticle.getExternalReferenceCode(),
			"external-reference-code", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_EXTERNAL_REFERENCE_CODE,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			_journalArticle.getArticleId(), "article-id", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_ID,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			String.valueOf(_journalArticle.getId()), "id", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_ID_,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			Time.getRFC822(_journalArticle.getModifiedDate()), "modified-date",
			languageId,
			JournalStructureConstants.RESERVED_ARTICLE_MODIFIED_DATE,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			String.valueOf(_journalArticle.getResourcePrimKey()),
			"resource-prim-key", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_RESOURCE_PRIM_KEY,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			StringPool.BLANK, "small-image-url", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_SMALL_IMAGE_URL,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			_journalArticle.getTitle(languageId), "title", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_TITLE,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			_journalArticle.getUrlTitle(), "url-title", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_URL_TITLE,
			journalReservedTemplateVariableGroup, transformerListeners);
		_assertReservedVariable(
			String.valueOf(_journalArticle.getVersion()), "version", languageId,
			JournalStructureConstants.RESERVED_ARTICLE_VERSION,
			journalReservedTemplateVariableGroup, transformerListeners);
	}

	@Test
	public void testLocalTransformerWithPartialTranslation() throws Exception {
		Assert.assertEquals(
			"2022-11-26",
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.BRAZIL),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${FieldsGroup19507604.birthday.getData()}", null,
				Constants.VIEW));
		Assert.assertEquals(
			"English",
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.BRAZIL),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${FieldsGroup19507604.language.getData()}", null,
				Constants.VIEW));
	}

	@Test
	public void testLocaleTransformerListener() throws Exception {
		Assert.assertEquals(
			"Joe Bloggs",
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${name.getData()}", null, Constants.VIEW));

		Assert.assertEquals(
			"João da Silva",
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.BRAZIL),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${name.getData()}", null, Constants.VIEW));

		Assert.assertEquals(
			"Joe Bloggs",
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.FRENCH),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${name.getData()}", null, Constants.VIEW));
	}

	@Test
	public void testLocaleTransformerListenerNestedFieldWithNoTranslation()
		throws Exception {

		Assert.assertEquals(
			"2022-11-26",
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${FieldsGroup19507604.birthday.getData()}", null,
				Constants.VIEW));

		Assert.assertEquals(
			"2022-11-26",
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.BRAZIL),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${FieldsGroup19507604.birthday.getData()}", null,
				Constants.VIEW));
	}

	@Test
	public void testRandomNamespaceAssetPublisherTemplate() throws Exception {
		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		PermissionChecker permissionChecker =
			PermissionCheckerFactoryUtil.create(TestPropsValues.getUser());

		PermissionThreadLocal.setPermissionChecker(permissionChecker);

		String pid =
			"com.liferay.asset.publisher.web.internal.configuration." +
				"AssetPublisherSelectionStyleConfiguration";

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.journal.internal.transformer.JournalTransformer",
				LoggerTestUtil.WARN)) {

			ConfigurationTestUtil.saveConfiguration(
				pid,
				HashMapDictionaryBuilder.<String, Object>put(
					"defaultSelectionStyle", "dynamic"
				).build());

			DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
				_group.getGroupId(), JournalArticle.class.getName());

			DDMTemplate ddmTemplate = _addDDMTemplate(
				ddmStructure,
				new String(
					FileUtil.getBytes(
						getClass(),
						"dependencies" +
							"/random_namespace_asset_publisher_template.ftl")));

			JournalArticle journalArticle = _addJournalArticle(
				ddmStructure, ddmTemplate);

			ThemeDisplay themeDisplay = new ThemeDisplay();

			themeDisplay.setCompany(
				_companyLocalService.getCompany(_group.getCompanyId()));

			Layout layout = LayoutTestUtil.addTypePortletLayout(
				_group.getGroupId());

			themeDisplay.setLayout(layout);

			LayoutSet layoutSet = _layoutSetLocalService.getLayoutSet(
				_group.getGroupId(), false);

			themeDisplay.setLayoutSet(layoutSet);

			themeDisplay.setLayoutTypePortlet(
				(LayoutTypePortlet)layout.getLayoutType());
			themeDisplay.setLocale(LocaleUtil.US);
			themeDisplay.setLookAndFeel(
				_themeLocalService.getTheme(
					_group.getCompanyId(), layoutSet.getThemeId()),
				null);
			themeDisplay.setPermissionChecker(permissionChecker);
			themeDisplay.setRealUser(TestPropsValues.getUser());

			MockHttpServletRequest mockHttpServletRequest =
				new MockHttpServletRequest();

			mockHttpServletRequest.setAttribute(
				WebKeys.CTX, mockHttpServletRequest.getServletContext());
			mockHttpServletRequest.setAttribute(WebKeys.LAYOUT, layout);
			mockHttpServletRequest.setAttribute(
				WebKeys.THEME_DISPLAY, themeDisplay);
			mockHttpServletRequest.setMethod(HttpMethods.GET);
			mockHttpServletRequest.setParameter(
				"currentURL",
				"http://localhost:" + PortalUtil.getPortalServerPort(false) +
					"/currentURL");

			themeDisplay.setRequest(mockHttpServletRequest);

			themeDisplay.setResponse(new MockHttpServletResponse());
			themeDisplay.setScopeGroupId(_group.getGroupId());
			themeDisplay.setSiteGroupId(_group.getGroupId());
			themeDisplay.setTimeZone(TimeZoneUtil.getDefault());
			themeDisplay.setUser(TestPropsValues.getUser());

			_transformMethod.invoke(
				_journalTransformer, journalArticle, ddmTemplate,
				_journalHelper, LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, ddmTemplate.getScript(), themeDisplay,
				Constants.VIEW);

			_assertRecursionGuardLogEntry(
				journalArticle.getArticleId(), ddmTemplate.getTemplateKey(),
				logCapture);
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);

			ConfigurationTestUtil.deleteConfiguration(pid);
		}
	}

	@Test
	public void testRegexTransformerListener() throws Exception {
		initRegexTransformerListener();

		Assert.assertEquals(
			"Hello Joe Bloggs, Welcome to production.sample.com.",
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false,
				"Hello ${name.getData()}, Welcome to beta.sample.com.", null,
				Constants.VIEW));
	}

	@Test
	public void testTokensTransformerListener() throws Exception {
		Assert.assertEquals(
			String.valueOf(TestPropsValues.getCompanyId()),
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "@company_id@", null, Constants.VIEW));

		Assert.assertEquals(
			String.valueOf(TestPropsValues.getCompanyId()),
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "@@company_id@@", null, Constants.VIEW));

		String title = "${\"title\"?upper_case}";

		JournalArticle journalArticle = JournalTestUtil.updateArticle(
			_journalArticle, title);

		Assert.assertEquals(
			String.valueOf(journalArticle.getUserId()),
			_transform(
				journalArticle, null, "${@reserved_article_author_id@?c}"));
		Assert.assertEquals(
			String.valueOf(journalArticle.getId()),
			_transform(journalArticle, null, "${@reserved_article_id_@?c}"));
		Assert.assertEquals(
			title,
			_transform(
				journalArticle, null,
				"<#assign a = '@reserved_article_title@'>${a}"));
		Assert.assertEquals(
			title,
			_transform(
				journalArticle, null,
				"<#assign a = \"@reserved_article_title@\">${a}"));
		Assert.assertEquals(
			title,
			_transform(journalArticle, null, "@reserved_article_title@"));
	}

	@Test
	@TestInfo("LPD-113664")
	public void testTransformImageDDMFormFieldType() throws Exception {
		DataDefinition dataDefinition =
			DataDefinitionTestUtil.addDataDefinition(
				"journal", _dataDefinitionResourceFactory, _group.getGroupId(),
				_read("data_definition_with_image_field.json"),
				TestPropsValues.getUser());

		FileEntry fileEntry = DLAppTestUtil.addFileEntry(_group.getGroupId());

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				StringUtil.replace(
					_read("journal_article_content_with_image_field.xml"),
					new String[] {
						"[$FILE_ENTRY_ID$]", "[$GROUP_ID$]", "[$TITLE$]",
						"[$UUID$]"
					},
					new String[] {
						String.valueOf(fileEntry.getFileEntryId()),
						String.valueOf(fileEntry.getGroupId()),
						fileEntry.getTitle(), fileEntry.getUuid()
					}),
				dataDefinition.getDataDefinitionKey(), null);

		ThemeDisplay themeDisplay = _getThemeDisplay(
			LayoutTestUtil.addTypePortletLayout(_group));

		Assert.assertEquals(
			DLUtil.getPreviewURL(
				fileEntry, fileEntry.getFileVersion(), themeDisplay,
				StringPool.BLANK, false, false),
			_transformMethod.invoke(
				_journalTransformer, journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${Image27403159.getData()}", themeDisplay,
				Constants.VIEW));
	}

	@Test
	@TestInfo("LPD-113664")
	public void testTransformLinkToLayoutDDMFormFieldType() throws Exception {
		DataDefinition dataDefinition =
			DataDefinitionTestUtil.addDataDefinition(
				"journal", _dataDefinitionResourceFactory, _group.getGroupId(),
				_read("data_definition_with_link_to_layout_field.json"),
				TestPropsValues.getUser());

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		ThemeDisplay themeDisplay = _getThemeDisplay(layout);

		_assertTransformLinkToLayout(
			dataDefinition, LayoutTestUtil.addTypeContentLayout(_group),
			themeDisplay);
		_assertTransformLinkToLayout(
			dataDefinition,
			LayoutTestUtil.addTypeEmbeddedLayout(_group.getGroupId()),
			themeDisplay);
		_assertTransformLinkToLayout(
			dataDefinition,
			LayoutTestUtil.addTypeFullPageApplicationLayout(
				_group.getGroupId()),
			themeDisplay);
		_assertTransformLinkToLayout(
			dataDefinition,
			LayoutTestUtil.addTypeLinkToLayoutLayout(
				_group.getGroupId(), layout.getLayoutId()),
			themeDisplay);
		_assertTransformLinkToLayout(
			dataDefinition,
			LayoutTestUtil.addTypePanelLayout(_group.getGroupId()),
			themeDisplay);

		Layout childLayout = LayoutTestUtil.addTypePortletLayout(
			_group, layout.getPlid());

		Layout grandchildLayout = LayoutTestUtil.addTypePortletLayout(
			_group, childLayout.getPlid());

		_assertTransformLinkToLayout(
			dataDefinition,
			LayoutTestUtil.addTypePortletLayout(
				_group, grandchildLayout.getPlid()),
			themeDisplay);

		Layout nodeLayout = LayoutTestUtil.addTypeNodeLayout(
			_group.getGroupId(), false);

		_assertTransformLinkToLayout(
			dataDefinition,
			LayoutTestUtil.addTypePortletLayout(_group, nodeLayout.getPlid()),
			themeDisplay);

		_assertTransformLinkToLayout(dataDefinition, layout, themeDisplay);

		String url = "https://www.liferay.com/" + RandomTestUtil.randomString();

		_assertTransformLinkToLayout(
			dataDefinition, url,
			LayoutTestUtil.addTypeLinkToURLLayout(_group.getGroupId(), url),
			themeDisplay);
	}

	@Test
	public void testTransformRecursionGuard() throws Exception {
		_testTransformSameArticleWithDefaultDDMTemplate();
		_testTransformSameArticleWithDifferentDDMTemplate();
		_testTransformSameArticleWithSameDDMTemplateIndirectly();
	}

	@Test
	public void testTransformSelectDDMFormFieldType() throws Exception {
		DataDefinition dataDefinition =
			DataDefinitionTestUtil.addDataDefinition(
				"journal", _dataDefinitionResourceFactory, _group.getGroupId(),
				_read(
					"data_definition_with_select_field_single_selection.json"),
				TestPropsValues.getUser());

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				_read(
					"journal_article_content" +
						"_with_select_field_single_selection.xml"),
				dataDefinition.getDataDefinitionKey(), null);

		Assert.assertEquals(
			"Option71814087",
			_transformMethod.invoke(
				_journalTransformer, journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${Radio80408512.getData()}", null,
				Constants.VIEW));

		dataDefinition = DataDefinitionTestUtil.addDataDefinition(
			"journal", _dataDefinitionResourceFactory, _group.getGroupId(),
			_read("data_definition_with_select_field_multiple_selection.json"),
			TestPropsValues.getUser());

		journalArticle = JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			_read(
				"journal_article_content" +
					"_with_select_field_multiple_selection.xml"),
			dataDefinition.getDataDefinitionKey(), null);

		Assert.assertEquals(
			JSONUtil.putAll(
				"Option81316201", "Option25867365"
			).toString(),
			_transformMethod.invoke(
				_journalTransformer, journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${CheckboxMultiple94681127.getData()}", null,
				Constants.VIEW));
	}

	@Test
	public void testTransformWithParentStructure() throws Exception {
		DDMStructure parentDDMStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(),
			DDMStructureTestUtil.getSampleDDMForm("Text1"));

		DDMForm ddmForm =
			_ddmDataDefinitionConverter.convertDDMFormDataDefinition(
				DDMStructureTestUtil.getSampleDDMForm("Text2"),
				parentDDMStructure.getStructureId(),
				parentDDMStructure.getDefaultDDMStructureLayoutId());

		List<DDMFormField> ddmFormFields = ddmForm.getDDMFormFields();

		DDMFormField ddmFormField = ddmFormFields.get(0);

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName(), ddmForm);

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(),
				StringUtil.replace(
					_read("journal_article_content_with_parent_structure.xml"),
					"[$FIELD_SET_NAME$]", ddmFormField.getName()),
				ddmStructure.getStructureKey(), null);

		Assert.assertEquals(
			"Joe Bloggs",
			_transform(
				journalArticle, null, "${Text1.getData()} ${Text2.getData()}"));
	}

	@Test
	public void testViewCounterTransformerListener() throws Exception {
		Assert.assertEquals(
			StringBundler.concat(
				"<script type=\"text/javascript\">",
				"Liferay.Service('/assetentry/increment-view-counter',",
				"{userId:0, className:'",
				"com.liferay.journal.model.JournalArticle', classPK:",
				_journalArticle.getResourcePrimKey(), "});</script>"),
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "@view_counter@", null, Constants.VIEW));
	}

	protected void initRegexTransformerListener() {
		CacheRegistryUtil.setActive(true);

		List<Pattern> patterns = new ArrayList<>();
		List<String> replacements = new ArrayList<>();

		for (int i = 0; i < 100; i++) {
			String regex = TestPropsUtil.get(
				"journal.transformer.regex.pattern." + i);
			String replacement = TestPropsUtil.get(
				"journal.transformer.regex.replacement." + i);

			if (Validator.isNull(regex) || Validator.isNull(replacement)) {
				break;
			}

			patterns.add(Pattern.compile(regex));
			replacements.add(replacement);
		}

		ReflectionTestUtil.setFieldValue(
			_transformerListener, "_patterns", patterns);
		ReflectionTestUtil.setFieldValue(
			_transformerListener, "_replacements", replacements);
	}

	private DDMTemplate _addDDMTemplate(
			DDMStructure ddmStructure, String script)
		throws Exception {

		return DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class),
			TemplateConstants.LANG_TYPE_FTL, script, LocaleUtil.US);
	}

	private JournalArticle _addJournalArticle(
			DDMStructure ddmStructure, DDMTemplate ddmTemplate)
		throws Exception {

		return JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			DDMStructureTestUtil.getSampleStructuredContent(),
			ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey(),
			LocaleUtil.US);
	}

	private void _assertRecursionGuardLogEntry(
		String articleId, String ddmTemplateKey, LogCapture logCapture) {

		List<LogEntry> logEntries = logCapture.getLogEntries();

		LogEntry logEntry = logEntries.get(0);

		Assert.assertEquals(
			StringBundler.concat(
				"Article ", articleId,
				" cannot include itself with dynamic data mapping template ",
				ddmTemplateKey),
			logEntry.getMessage());

		Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
	}

	private void _assertReservedVariable(
			String expectedValue, String label, String languageId, String name,
			TemplateVariableGroup templateVariableGroup,
			List<TransformerListener> transformerListeners)
		throws Exception {

		TemplateVariableDefinition templateVariableDefinition = null;

		for (TemplateVariableDefinition
				journalReservedTemplateVariableDefinition :
					templateVariableGroup.getTemplateVariableDefinitions()) {

			if (!Objects.equals(
					journalReservedTemplateVariableDefinition.getName(),
					name)) {

				continue;
			}

			templateVariableDefinition =
				journalReservedTemplateVariableDefinition;

			break;
		}

		Assert.assertEquals(
			templateVariableDefinition.getLabel(), label,
			templateVariableDefinition.getLabel());
		Assert.assertEquals(
			expectedValue,
			_transformMethod.invoke(
				_journalTransformer, _journalArticle, null, _journalHelper,
				languageId, _layoutDisplayPageProviderRegistry,
				transformerListeners, null, false,
				"${.vars[\"" + templateVariableDefinition.getName() +
					"\"].data}",
				null, Constants.VIEW));
	}

	private void _assertTransformLinkToLayout(
			DataDefinition dataDefinition, Layout layout,
			ThemeDisplay themeDisplay)
		throws Exception {

		_assertTransformLinkToLayout(
			dataDefinition, _getLayoutRelativeURL(layout), layout,
			themeDisplay);
	}

	private void _assertTransformLinkToLayout(
			DataDefinition dataDefinition, String expectedURL, Layout layout,
			ThemeDisplay themeDisplay)
		throws Exception {

		String content = StringUtil.replace(
			_read("journal_article_content_with_link_to_layout_field.xml"),
			new String[] {"[$GROUP_ID$]", "[$LAYOUT_ID$]"},
			new String[] {
				String.valueOf(layout.getGroupId()),
				String.valueOf(layout.getLayoutId())
			});

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				_group.getGroupId(), content,
				dataDefinition.getDataDefinitionKey(), null);

		Assert.assertEquals(
			expectedURL,
			_transformMethod.invoke(
				_journalTransformer, journalArticle, null, _journalHelper,
				LocaleUtil.toLanguageId(LocaleUtil.US),
				_layoutDisplayPageProviderRegistry,
				ListUtil.filter(
					_serviceTrackerList.toList(),
					TransformerListener::isEnabled),
				null, false, "${LinkToPage38292648.getFriendlyUrl()}",
				themeDisplay, Constants.VIEW));
	}

	private String _getLayoutRelativeURL(Layout layout) {
		return _portal.getPathFriendlyURLPublic() + _group.getFriendlyURL() +
			layout.getFriendlyURL();
	}

	private ThemeDisplay _getThemeDisplay(Layout layout) throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group.getCompanyId()));
		themeDisplay.setI18nLanguageId(StringPool.BLANK);
		themeDisplay.setLayout(layout);
		themeDisplay.setLayoutSet(layout.getLayoutSet());
		themeDisplay.setLocale(LocaleUtil.US);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.LAYOUT, layout);
		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		themeDisplay.setRequest(mockHttpServletRequest);

		themeDisplay.setResponse(new MockHttpServletResponse());
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setServerName("localhost");
		themeDisplay.setServerPort(_portal.getPortalServerPort(false));
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		return themeDisplay;
	}

	private String _read(String fileName) throws Exception {
		return new String(
			FileUtil.getBytes(getClass(), "dependencies/" + fileName));
	}

	private void _testCreateTemplateNodeDocumentLibraryDDMFormField() {
		DDMFormField ddmFormField = new DDMFormField(
			"name", DDMFormFieldTypeConstants.DOCUMENT_LIBRARY);

		ddmFormField.setDataType("document_library");

		Document document = SAXReaderUtil.createDocument();

		Element rootElement = document.addElement("root");

		Element dynamicContentElement = rootElement.addElement(
			"dynamic-content");

		JSONObject jsonObject = JSONUtil.put(
			"fileEntryId", RandomTestUtil.randomLong()
		).put(
			"groupId", RandomTestUtil.randomLong()
		);

		dynamicContentElement.setText(jsonObject.toString());

		TemplateNode templateNode = ReflectionTestUtil.invoke(
			_journalTransformer, "_createTemplateNode",
			new Class<?>[] {
				DDMFormField.class, Element.class, Locale.class,
				ThemeDisplay.class
			},
			ddmFormField, rootElement, LocaleUtil.getDefault(),
			new ThemeDisplay());

		Assert.assertEquals(
			jsonObject.getString("fileEntryId"),
			templateNode.getAttribute("fileEntryId"));
		Assert.assertEquals(
			jsonObject.getString("groupId"),
			templateNode.getAttribute("groupId"));
	}

	private void _testCreateTemplateNodeMultipleSelectTypeDDMFormFieldWithOptions() {
		DDMFormField ddmFormField = new DDMFormField(
			"name", DDMFormFieldTypeConstants.SELECT);

		ddmFormField.setDataType("string");
		ddmFormField.setMultiple(true);

		Document document = SAXReaderUtil.createDocument();

		Element rootElement = document.addElement("root");

		Element dynamicContentElement = rootElement.addElement(
			"dynamic-content");

		Element optionElement = dynamicContentElement.addElement("option");

		String json = JSONUtil.putAll(
			"option1", "option2"
		).toString();

		optionElement.setText(json);

		TemplateNode templateNode = ReflectionTestUtil.invoke(
			_journalTransformer, "_createTemplateNode",
			new Class<?>[] {
				DDMFormField.class, Element.class, Locale.class,
				ThemeDisplay.class
			},
			ddmFormField, rootElement, LocaleUtil.getDefault(),
			new ThemeDisplay());

		Assert.assertTrue(MapUtil.isEmpty(templateNode.getAttributes()));

		String data = templateNode.getData();

		Assert.assertTrue(data.contains("option1"));
		Assert.assertTrue(data.contains("option2"));

		Assert.assertEquals("name", templateNode.getName());
		Assert.assertEquals("select", templateNode.getType());

		List<String> options = templateNode.getOptions();

		Assert.assertEquals(json, options.get(0));

		Assert.assertEquals(options.toString(), 1, options.size());

		Assert.assertTrue(MapUtil.isEmpty(templateNode.getOptionsMap()));
	}

	private void _testCreateTemplateNodeMultipleSelectTypeDDMFormFieldWithoutOptions() {
		DDMFormField ddmFormField = new DDMFormField(
			"name", DDMFormFieldTypeConstants.SELECT);

		ddmFormField.setDataType("string");
		ddmFormField.setMultiple(true);

		Document document = SAXReaderUtil.createDocument();

		Element rootElement = document.addElement("root");

		rootElement.addElement("dynamic-content");

		TemplateNode templateNode = ReflectionTestUtil.invoke(
			_journalTransformer, "_createTemplateNode",
			new Class<?>[] {
				DDMFormField.class, Element.class, Locale.class,
				ThemeDisplay.class
			},
			ddmFormField, rootElement, LocaleUtil.getDefault(),
			new ThemeDisplay());

		Assert.assertTrue(MapUtil.isEmpty(templateNode.getAttributes()));
		Assert.assertEquals("name", templateNode.getName());
		Assert.assertEquals(StringPool.BLANK, templateNode.getData());
		Assert.assertEquals("select", templateNode.getType());
		Assert.assertTrue(ListUtil.isEmpty(templateNode.getOptions()));
		Assert.assertTrue(MapUtil.isEmpty(templateNode.getOptionsMap()));
	}

	private void _testCreateTemplateNodeNumericDDMFormFieldWithMismatchedLocale(
		Locale dataLocale, Locale displayLocale, String expectedValue,
		String text) {

		DDMFormField ddmFormField = new DDMFormField(
			"numeric", DDMFormFieldTypeConstants.NUMERIC);

		ddmFormField.setDataType("double");

		Document document = SAXReaderUtil.createDocument();

		Element rootElement = document.addElement("root");

		Element dynamicContentElement = rootElement.addElement(
			"dynamic-content");

		dynamicContentElement.addAttribute(
			"language-id", LocaleUtil.toLanguageId(dataLocale));
		dynamicContentElement.setText(text);

		Locale originalThemeDisplayLocale =
			LocaleThreadLocal.getThemeDisplayLocale();

		try {
			LocaleThreadLocal.setThemeDisplayLocale(displayLocale);

			TemplateNode templateNode = ReflectionTestUtil.invoke(
				_journalTransformer, "_createTemplateNode",
				new Class<?>[] {
					DDMFormField.class, Element.class, Locale.class,
					ThemeDisplay.class
				},
				ddmFormField, rootElement, displayLocale, new ThemeDisplay());

			Assert.assertEquals(expectedValue, templateNode.getData());
		}
		finally {
			LocaleThreadLocal.setThemeDisplayLocale(originalThemeDisplayLocale);
		}
	}

	private void _testCreateTemplateNodeNumericDDMFormFieldWithTrailingZero(
		String expectedValue, Locale locale, String text) {

		DDMFormField ddmFormField = new DDMFormField(
			"numeric", DDMFormFieldTypeConstants.NUMERIC);

		ddmFormField.setDataType("double");

		Document document = SAXReaderUtil.createDocument();

		Element rootElement = document.addElement("root");

		Element dynamicContentElement = rootElement.addElement(
			"dynamic-content");

		dynamicContentElement.setText(text);

		Locale originalThemeDisplayLocale =
			LocaleThreadLocal.getThemeDisplayLocale();

		try {
			LocaleThreadLocal.setThemeDisplayLocale(locale);

			ThemeDisplay themeDisplay = new ThemeDisplay();

			themeDisplay.setSiteDefaultLocale(locale);

			TemplateNode templateNode = ReflectionTestUtil.invoke(
				_journalTransformer, "_createTemplateNode",
				new Class<?>[] {
					DDMFormField.class, Element.class, Locale.class,
					ThemeDisplay.class
				},
				ddmFormField, rootElement, locale, themeDisplay);

			Assert.assertEquals(expectedValue, templateNode.getData());
		}
		finally {
			LocaleThreadLocal.setThemeDisplayLocale(originalThemeDisplayLocale);
		}
	}

	private void _testCreateTemplateNodeSingleSelectTypeDDMFormFieldWithOptions() {
		DDMFormField ddmFormField = new DDMFormField(
			"name", DDMFormFieldTypeConstants.SELECT);

		ddmFormField.setDataType("string");
		ddmFormField.setMultiple(false);

		Document document = SAXReaderUtil.createDocument();

		Element rootElement = document.addElement("root");

		Element dynamicContentElement = rootElement.addElement(
			"dynamic-content");

		Element optionElement = dynamicContentElement.addElement("option");

		optionElement.setText("value");

		TemplateNode templateNode = ReflectionTestUtil.invoke(
			_journalTransformer, "_createTemplateNode",
			new Class<?>[] {
				DDMFormField.class, Element.class, Locale.class,
				ThemeDisplay.class
			},
			ddmFormField, rootElement, LocaleUtil.getDefault(),
			new ThemeDisplay());

		Assert.assertTrue(MapUtil.isEmpty(templateNode.getAttributes()));
		Assert.assertEquals("value", templateNode.getData());

		List<String> options = templateNode.getOptions();

		Assert.assertEquals("value", options.get(0));

		Assert.assertEquals(options.toString(), 1, options.size());
	}

	private void _testCreateTemplateNodeTextDDMFormField(String text) {
		DDMFormField ddmFormField = new DDMFormField(
			"text", DDMFormFieldTypeConstants.TEXT);

		ddmFormField.setDataType("text");

		Document document = SAXReaderUtil.createDocument();

		Element rootElement = document.addElement("root");

		Element dynamicContentElement = rootElement.addElement(
			"dynamic-content");

		dynamicContentElement.setText(text);

		TemplateNode templateNode = ReflectionTestUtil.invoke(
			_journalTransformer, "_createTemplateNode",
			new Class<?>[] {
				DDMFormField.class, Element.class, Locale.class,
				ThemeDisplay.class
			},
			ddmFormField, rootElement, LocaleUtil.getDefault(),
			new ThemeDisplay());

		Assert.assertEquals(HtmlUtil.escape(text), templateNode.getData());
	}

	private void _testCreateTemplateNodeTextDDMFormFieldWithHTML() {
		_testCreateTemplateNodeTextDDMFormField(
			"<img src=\"x\" onerror=alert(document.cookie)>");
	}

	private void _testCreateTemplateNodeTextDDMFormFieldWithPlaintext() {
		_testCreateTemplateNodeTextDDMFormField(RandomTestUtil.randomString());
	}

	private void _testTransformSameArticleWithDefaultDDMTemplate()
		throws Exception {

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.journal.internal.transformer.JournalTransformer",
				LoggerTestUtil.WARN)) {

			Assert.assertEquals(
				"DEFAULT:",
				_transform(
					_journalArticle, null,
					StringBundler.concat(
						"DEFAULT:${journalContent.getContent(groupId, ",
						".vars[\"reserved-article-id\"].data, \"view\", ",
						"\"en_US\")}")));

			_assertRecursionGuardLogEntry(
				_journalArticle.getArticleId(), "DEFAULT_TEMPLATE", logCapture);
		}
	}

	private void _testTransformSameArticleWithDifferentDDMTemplate()
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		DDMTemplate sectionDDMTemplate = _addDDMTemplate(
			ddmStructure, "SECTION:${name.getData()}");

		DDMTemplate mainDDMTemplate = _addDDMTemplate(
			ddmStructure,
			StringBundler.concat(
				"MAIN:${journalContent.getContent(groupId, ",
				".vars[\"reserved-article-id\"].data, \"",
				sectionDDMTemplate.getTemplateKey(),
				"\", \"view\", \"en_US\", null, null)}"));

		JournalArticle journalArticle = _addJournalArticle(
			ddmStructure, mainDDMTemplate);

		Assert.assertEquals(
			"MAIN:SECTION:title",
			_transform(
				journalArticle, mainDDMTemplate, mainDDMTemplate.getScript()));
	}

	private void _testTransformSameArticleWithSameDDMTemplateIndirectly()
		throws Exception {

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.journal.internal.transformer.JournalTransformer",
				LoggerTestUtil.WARN)) {

			DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
				_group.getGroupId(), JournalArticle.class.getName());

			DDMTemplate innerDDMTemplate = _addDDMTemplate(
				ddmStructure,
				StringBundler.concat(
					"INNER:${journalContent.getContent(groupId, ",
					".vars[\"reserved-article-id\"].data, \"view\", ",
					"\"en_US\")}"));

			DDMTemplate outerDDMTemplate = _addDDMTemplate(
				ddmStructure,
				StringBundler.concat(
					"OUTER:${journalContent.getContent(groupId, ",
					".vars[\"reserved-article-id\"].data, \"",
					innerDDMTemplate.getTemplateKey(),
					"\", \"view\", \"en_US\", null, null)}"));

			JournalArticle journalArticle = _addJournalArticle(
				ddmStructure, outerDDMTemplate);

			Assert.assertEquals(
				"OUTER:INNER:",
				_transform(
					journalArticle, outerDDMTemplate,
					outerDDMTemplate.getScript()));

			_assertRecursionGuardLogEntry(
				journalArticle.getArticleId(),
				outerDDMTemplate.getTemplateKey(), logCapture);
		}
	}

	private String _transform(
			JournalArticle article, DDMTemplate ddmTemplate, String script)
		throws Exception {

		return (String)_transformMethod.invoke(
			_journalTransformer, article, ddmTemplate, _journalHelper,
			LocaleUtil.toLanguageId(LocaleUtil.US),
			_layoutDisplayPageProviderRegistry,
			ListUtil.filter(
				_serviceTrackerList.toList(), TransformerListener::isEnabled),
			null, false, script, null, Constants.VIEW);
	}

	private static Object _journalTransformer;
	private static ServiceTrackerList<TransformerListener> _serviceTrackerList;
	private static Method _transformMethod;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DataDefinitionResource.Factory _dataDefinitionResourceFactory;

	@Inject
	private DDMDataDefinitionConverter _ddmDataDefinitionConverter;

	@DeleteAfterTestRun
	private Group _group;

	private JournalArticle _journalArticle;

	@Inject
	private JournalHelper _journalHelper;

	@Inject
	private LayoutDisplayPageProviderRegistry
		_layoutDisplayPageProviderRegistry;

	@Inject
	private LayoutSetLocalService _layoutSetLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private ThemeLocalService _themeLocalService;

	@Inject(
		filter = "component.name=com.liferay.journal.internal.template.parser.RegexTransformerListener"
	)
	private TransformerListener _transformerListener;

}