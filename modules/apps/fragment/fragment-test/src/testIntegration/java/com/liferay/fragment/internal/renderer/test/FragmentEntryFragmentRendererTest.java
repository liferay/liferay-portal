/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.renderer.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.blogs.service.BlogsEntryLocalService;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTCollectionService;
import com.liferay.configuration.admin.util.ConfigurationFilterStringUtil;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.fragment.cache.FragmentEntryLinkCache;
import com.liferay.fragment.configuration.FragmentCacheConfiguration;
import com.liferay.fragment.configuration.FragmentJavaScriptConfiguration;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.contributor.FragmentCollectionContributorRegistry;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.renderer.DefaultFragmentRendererContext;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.FragmentRendererContext;
import com.liferay.fragment.renderer.FragmentRendererController;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.fragment.test.util.FragmentTestUtil;
import com.liferay.info.exception.InfoFormValidationException;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.type.OptionInfoFieldType;
import com.liferay.info.field.type.SelectInfoFieldType;
import com.liferay.info.form.InfoForm;
import com.liferay.info.localized.InfoLocalizedValue;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.constants.LayoutWebKeys;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.structure.FormStyledLayoutStructureItem;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.exception.InfoFormException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.launch.LaunchSetMode;
import com.liferay.portal.kernel.launch.LaunchSetThreadLocal;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MimeTypesUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.struts.Definition;
import com.liferay.portal.struts.TilesUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Dictionary;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Locale;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class FragmentEntryFragmentRendererTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(), 0);

		_layout = LayoutTestUtil.addTypeContentLayout(_group);
		_locale = _portal.getSiteDefaultLocale(_group);
		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_group.getGroupId());

		_defaultSegmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				_layout.getPlid());

		_originalFragmentCacheConfigurationProperties =
			_getFragmentCacheConfigurationProperties();

		_configurationProvider.deleteCompanyConfiguration(
			FragmentCacheConfiguration.class, TestPropsValues.getCompanyId());
	}

	@After
	public void tearDown() throws Exception {
		_configurationProvider.deleteCompanyConfiguration(
			FragmentCacheConfiguration.class, TestPropsValues.getCompanyId());

		if (_originalFragmentCacheConfigurationProperties != null) {
			_configurationProvider.saveCompanyConfiguration(
				FragmentCacheConfiguration.class,
				TestPropsValues.getCompanyId(),
				_originalFragmentCacheConfigurationProperties);
		}
	}

	@Test
	@TestInfo("LPS-146373")
	public void testAddMappedFragmentEntryLinkWithPrefixURL() throws Exception {
		FragmentEntryLink fragmentEntryLink = _addHeadingFragmentEntryLink(
			JSONUtil.put(
				"element-text",
				JSONUtil.put(
					"config",
					JSONUtil.put(
						"href",
						JSONUtil.put(
							LocaleUtil.toLanguageId(
								LocaleUtil.getSiteDefault()),
							"test@liferay.com")
					).put(
						"mapperType", "link"
					).put(
						"prefix", "mailto:"
					)
				).put(
					"defaultValue", "Heading Example"
				)));

		MockHttpServletResponse mockHttpServletResponse =
			_renderFragmentEntryLink(fragmentEntryLink);

		String content = mockHttpServletResponse.getContentAsString();

		Assert.assertTrue(content.contains("mailto:test@liferay.com"));
	}

	@Test
	public void testAddMappedFragmentEntryLinkWithURL() throws Exception {
		FragmentEntryLink fragmentEntryLink = _addHeadingFragmentEntryLink(
			JSONUtil.put(
				"element-text",
				JSONUtil.put(
					"config",
					JSONUtil.put(
						"href",
						JSONUtil.put(
							LocaleUtil.toLanguageId(
								LocaleUtil.getSiteDefault()),
							"https://liferay.com")
					).put(
						"mapperType", "link"
					).put(
						"target", "_blank"
					)
				).put(
					"defaultValue", "Heading Example"
				)));

		MockHttpServletResponse mockHttpServletResponse =
			_renderFragmentEntryLink(fragmentEntryLink);

		String content = mockHttpServletResponse.getContentAsString();

		Assert.assertTrue(content.contains("https://liferay.com"));
		Assert.assertTrue(
			content.contains("rel=\"noopener noreferrer\" target=\"_blank\""));
	}

	@Test
	public void testCacheableFragmentEntryLink() throws Exception {
		FragmentEntry fragmentEntry = _getFragmentEntry(true);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), _group.getGroupId()),
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(), null,
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				_serviceContext);

		_renderFragmentEntryLink(fragmentEntryLink);

		String content = _fragmentEntryLinkCache.getFragmentEntryLinkContent(
			fragmentEntryLink, _locale);

		Assert.assertTrue(content.contains(fragmentEntry.getHtml()));

		fragmentEntryLink =
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId());

		Assert.assertTrue(fragmentEntryLink.isCacheable());

		_fragmentEntryLocalService.updateFragmentEntry(
			fragmentEntry.getFragmentEntryId(), false);

		fragmentEntryLink =
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId());

		Assert.assertFalse(fragmentEntryLink.isCacheable());
	}

	@Test
	public void testCacheableFragmentEntryLinkNonceAttribute()
		throws Exception {

		FragmentEntry fragmentEntry = _getFragmentEntry(true);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), _group.getGroupId()),
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(), null,
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				_serviceContext);

		String nonce = RandomTestUtil.randomString();

		_testRenderWithNonce(fragmentEntryLink, nonce);

		String content = _fragmentEntryLinkCache.getFragmentEntryLinkContent(
			fragmentEntryLink, _locale);

		Assert.assertFalse(content, content.contains(nonce));
		Assert.assertEquals(
			content, 2, StringUtil.count(content, "data-lfr-nonce"));
	}

	@Test
	@TestInfo("LPS-101333")
	public void testCannotExecuteFreeMarkerCodeInHTMLFragment()
		throws Exception {

		FragmentEntryLink fragmentEntryLink = _addHTMLFragmentEntryLink(
			JSONUtil.put(
				"element-html",
				JSONUtil.put(
					"defaultValue",
					"<div class=\"fragment-html-test\">${test}</div>")));

		MockHttpServletResponse mockHttpServletResponse =
			_renderFragmentEntryLink(fragmentEntryLink);

		String content = mockHttpServletResponse.getContentAsString();

		Assert.assertTrue(
			content.contains(
				"<div class=\"fragment-html-test\">${test}</div>"));
	}

	@Test
	public void testFragmentEntryLinkJavaScriptVariables() throws Exception {
		FragmentEntry fragmentEntry = _getFragmentEntry(true);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), _group.getGroupId()),
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), _read("configuration.json"), null,
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				_serviceContext);

		_renderFragmentEntryLink(fragmentEntryLink);

		String content = _fragmentEntryLinkCache.getFragmentEntryLinkContent(
			fragmentEntryLink, _locale);

		Assert.assertTrue(
			content.contains(
				"fragmentEntryLinkNamespace = '" +
					fragmentEntryLink.getNamespace()));

		Assert.assertTrue(
			content.contains(
				"fragmentNamespace = '" + fragmentEntryLink.getNamespace()));

		Assert.assertTrue(content.contains("\"buttonSize\":\"nm\""));
		Assert.assertTrue(content.contains("\"buttonType\":\"primary\""));

		DefaultFragmentRendererContext defaultFragmentRendererContext =
			new DefaultFragmentRendererContext(fragmentEntryLink);

		defaultFragmentRendererContext.setLocale(LocaleUtil.SPAIN);

		JSONObject translatedConfigurationJSONObject =
			_fragmentRendererController.getConfigurationJSONObject(
				defaultFragmentRendererContext);

		JSONObject configurationJSONObject = JSONFactoryUtil.createJSONObject(
			fragmentEntryLink.getConfiguration());

		Assert.assertNotEquals(
			configurationJSONObject.toString(),
			translatedConfigurationJSONObject.toString());
		Assert.assertEquals(
			configurationJSONObject.toString(),
			String.valueOf(fragmentEntryLink.getConfigurationJSONObject()));
	}

	@Test
	public void testJavaScriptModuleConfiguration() throws Exception {
		FragmentEntry fragmentEntry = _getFragmentEntry(false);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), _group.getGroupId()),
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(), null,
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				_serviceContext);

		DefaultFragmentRendererContext defaultFragmentRendererContext =
			new DefaultFragmentRendererContext(fragmentEntryLink);

		defaultFragmentRendererContext.setLocale(LocaleUtil.US);

		HttpServletRequest httpServletRequest = new MockHttpServletRequest();

		httpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(httpServletRequest));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_fragmentRenderer.render(
			defaultFragmentRendererContext, httpServletRequest,
			mockHttpServletResponse);

		String content = mockHttpServletResponse.getContentAsString();

		Assert.assertTrue(content.contains("type=\"module\""));

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						FragmentJavaScriptConfiguration.class.getName(),
						HashMapDictionaryBuilder.<String, Object>put(
							"javaScriptModuleEnabled", false
						).build())) {

			mockHttpServletResponse = new MockHttpServletResponse();

			_fragmentRenderer.render(
				defaultFragmentRendererContext, httpServletRequest,
				mockHttpServletResponse);

			content = mockHttpServletResponse.getContentAsString();

			Assert.assertFalse(content.contains("type=\"module\""));
		}
	}

	@Test
	@TestInfo("LPS-118276")
	public void testMapAssetVocabularyToInfoField() throws Exception {
		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			_group.getGroupId());

		AssetCategory assetCategory = AssetTestUtil.addCategory(
			_group.getGroupId(), assetVocabulary.getVocabularyId());

		_serviceContext.setAssetCategoryIds(
			new long[] {assetCategory.getCategoryId()});

		BlogsEntry blogsEntry = _addBlogsEntry();

		String fieldId = "AssetVocabulary_" + assetVocabulary.getVocabularyId();

		String title = assetCategory.getTitle(LocaleUtil.getDefault());

		_assertRenderFragmentEntryLink(
			title,
			JSONUtil.put(
				"element-text",
				JSONUtil.put(
					"className", BlogsEntry.class.getName()
				).put(
					"classNameId",
					String.valueOf(
						_portal.getClassNameId(BlogsEntry.class.getName()))
				).put(
					"classPK", String.valueOf(blogsEntry.getEntryId())
				).put(
					"classTypeId", "0"
				).put(
					"fieldId", fieldId
				)));

		FileEntry fileEntry = _addFileEntry();

		_assertRenderFragmentEntryLink(
			title,
			JSONUtil.put(
				"element-text",
				JSONUtil.put(
					"className", FileEntry.class.getName()
				).put(
					"classNameId",
					String.valueOf(
						_portal.getClassNameId(FileEntry.class.getName()))
				).put(
					"classPK", String.valueOf(fileEntry.getFileEntryId())
				).put(
					"classTypeId", "0"
				).put(
					"fieldId", fieldId
				)));

		JournalArticle journalArticle = _addJournalArticle();

		_assertRenderFragmentEntryLink(
			title,
			JSONUtil.put(
				"element-text",
				JSONUtil.put(
					"className", JournalArticle.class.getName()
				).put(
					"classNameId",
					String.valueOf(
						_portal.getClassNameId(JournalArticle.class.getName()))
				).put(
					"classPK",
					String.valueOf(journalArticle.getResourcePrimKey())
				).put(
					"classTypeId",
					String.valueOf(journalArticle.getDDMStructureId())
				).put(
					"fieldId", fieldId
				)));
	}

	@Test
	public void testNoncacheableFragmentEntryLink() throws Exception {
		FragmentEntry fragmentEntry = _getFragmentEntry(false);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), _group.getGroupId()),
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(), null,
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				_serviceContext);

		_renderFragmentEntryLink(fragmentEntryLink);

		Assert.assertNull(
			_fragmentEntryLinkCache.getFragmentEntryLinkContent(
				fragmentEntryLink, _locale));
	}

	@Test
	public void testNoncacheableFragmentEntryLinkNonceAttribute()
		throws Exception {

		FragmentEntry fragmentEntry = _getFragmentEntry(false);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), _group.getGroupId()),
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(), null,
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				_serviceContext);

		_testRenderWithNonce(fragmentEntryLink, RandomTestUtil.randomString());
	}

	@Test
	@TestInfo("LPD-117360")
	public void testNoncacheableFragmentEntryLinkWithMappedImageAltFieldId()
		throws Exception {

		FragmentEntry fragmentEntry = _getFragmentEntry(true);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), _group.getGroupId()),
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(), null,
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				_serviceContext);

		DefaultFragmentRendererContext defaultFragmentRendererContext =
			new DefaultFragmentRendererContext(fragmentEntryLink);

		defaultFragmentRendererContext.setLocale(_locale);

		JSONObject editableValueJSONObject = JSONUtil.put(
			"classNameId", _portal.getClassNameId(FileEntry.class.getName())
		).put(
			"classPK", RandomTestUtil.randomLong()
		).put(
			"fieldId", "fileURL"
		);

		fragmentEntryLink.setEditableValues(
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put("image-square", editableValueJSONObject)
			).toString());

		Assert.assertTrue(
			_isFragmentEntryLinkCacheable(
				fragmentEntryLink, defaultFragmentRendererContext));

		editableValueJSONObject.put(
			"config", JSONUtil.put("altFieldId", "title"));

		fragmentEntryLink.setEditableValues(
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put("image-square", editableValueJSONObject)
			).toString());

		Assert.assertFalse(
			_isFragmentEntryLinkCacheable(
				fragmentEntryLink, defaultFragmentRendererContext));
	}

	@Test
	@TestInfo("LPD-114360")
	public void testRenderWithFragmentCacheHostsAllowed() throws Exception {
		FragmentCollection fragmentCollection =
			FragmentTestUtil.addFragmentCollection(_group.getGroupId());

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				fragmentCollection.getFragmentCollectionId(), null,
				RandomTestUtil.randomString(), StringPool.BLANK,
				"<div>##URL=${configuration.pageLink}##</div>",
				StringPool.BLANK, true,
				JSONUtil.put(
					"fieldSets",
					JSONUtil.putAll(
						JSONUtil.put(
							"fields",
							JSONUtil.putAll(
								JSONUtil.put(
									"name", "pageLink"
								).put(
									"type", "url"
								))))
				).toString(),
				null, 0, false, false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED, _serviceContext);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), _group.getGroupId()),
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(),
				JSONUtil.put(
					FragmentEntryProcessorConstants.
						KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
					JSONUtil.put(
						"pageLink",
						JSONUtil.put(
							"layout",
							JSONUtil.put(
								"groupId", String.valueOf(_layout.getGroupId())
							).put(
								"layoutId",
								String.valueOf(_layout.getLayoutId())
							).put(
								"privateLayout", false
							)
						).toString())
				).toString(),
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				_serviceContext);

		_testRenderWithEmptyHostsAllowed(fragmentEntryLink);
		_testRenderWithHostsAllowed(fragmentEntryLink);
		_testRenderWithHostsAllowedCaseInsensitive(fragmentEntryLink);
	}

	@Test
	public void testRenderWithLaunchSetModeEdit() throws Exception {
		FragmentEntry fragmentEntry = _getFragmentEntry(true);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), _group.getGroupId()),
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(), null,
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				_serviceContext);

		try (SafeCloseable safeCloseable =
				LaunchSetThreadLocal.setLaunchSetIdWithSafeCloseable(
					RandomTestUtil.randomLong(), LaunchSetMode.EDIT)) {

			_renderFragmentEntryLink(fragmentEntryLink);
		}

		Assert.assertNull(
			_fragmentEntryLinkCache.getFragmentEntryLinkContent(
				fragmentEntryLink, _locale));

		_renderFragmentEntryLink(fragmentEntryLink);

		String content = _fragmentEntryLinkCache.getFragmentEntryLinkContent(
			fragmentEntryLink, _locale);

		Assert.assertTrue(content.contains(fragmentEntry.getHtml()));
	}

	@Test
	@TestInfo("LPD-112147")
	public void testRenderWithSelectInfoFieldType() throws Exception {
		FragmentEntry fragmentEntry =
			_fragmentCollectionContributorRegistry.getFragmentEntry(
				"INPUTS-select-from-list");
		String inputFieldId = RandomTestUtil.randomString();

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(), null,
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(),
				JSONUtil.put(
					FragmentEntryProcessorConstants.
						KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
					JSONUtil.put("inputFieldId", inputFieldId)
				).toString(),
				StringPool.BLANK, 0, fragmentEntry.getFragmentEntryKey(),
				fragmentEntry.getType(), _serviceContext);

		String html =
			"\"><img onerror=alert(1) src=x></script><script>alert(2)</script>";

		InfoField<?> infoField = InfoField.builder(
		).infoFieldType(
			SelectInfoFieldType.INSTANCE
		).namespace(
			StringPool.BLANK
		).name(
			inputFieldId
		).attribute(
			SelectInfoFieldType.OPTIONS,
			ListUtil.fromArray(
				new OptionInfoFieldType(
					true, InfoLocalizedValue.singleValue(html),
					RandomTestUtil.randomString()))
		).labelInfoLocalizedValue(
			InfoLocalizedValue.singleValue(RandomTestUtil.randomString())
		).build();

		DefaultFragmentRendererContext defaultFragmentRendererContext =
			new DefaultFragmentRendererContext(fragmentEntryLink);

		defaultFragmentRendererContext.setInfoForm(
			InfoForm.builder(
			).infoFieldSetEntry(
				infoField
			).name(
				RandomTestUtil.randomString()
			).build());
		defaultFragmentRendererContext.setLocale(_locale);

		HttpServletRequest httpServletRequest = _getHttpServletRequest();

		LayoutStructure layoutStructure = new LayoutStructure();

		LayoutStructureItem rootLayoutStructureItem =
			layoutStructure.addRootLayoutStructureItem();

		FormStyledLayoutStructureItem formStyledLayoutStructureItem =
			(FormStyledLayoutStructureItem)
				layoutStructure.addFormStyledLayoutStructureItem(
					rootLayoutStructureItem.getItemId(), 0);

		formStyledLayoutStructureItem.setLocalizationConfigJSONObject(
			JSONUtil.put(
				"unlocalizedFieldsMessage",
				JSONUtil.put(LocaleUtil.toLanguageId(_locale), html)));

		layoutStructure.addFragmentStyledLayoutStructureItem(
			fragmentEntryLink.getFragmentEntryLinkId(),
			formStyledLayoutStructureItem.getItemId(), 0);

		httpServletRequest.setAttribute(
			LayoutWebKeys.LAYOUT_STRUCTURE, layoutStructure);

		SessionErrors.add(
			httpServletRequest, InfoFormException.class,
			new InfoFormValidationException.CustomValidation(
				infoField.getUniqueId(), html));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_fragmentRenderer.render(
			defaultFragmentRendererContext, httpServletRequest,
			mockHttpServletResponse);

		String content = mockHttpServletResponse.getContentAsString();

		Assert.assertFalse(content.contains("<img onerror"));
		Assert.assertFalse(content.contains("<script>alert(2)"));
		Assert.assertTrue(
			content.contains("value=\"" + HtmlUtil.escape(html) + "\""));
	}

	@Test
	@TestInfo("LPD-118292")
	public void testRenderWithUnsupportedSelectConfigurationValue()
		throws Exception {

		FragmentEntry fragmentEntry =
			_fragmentCollectionContributorRegistry.getFragmentEntry(
				"BASIC_COMPONENT-heading");
		String headingLevel = RandomTestUtil.randomString();

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(), null,
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(),
				JSONUtil.put(
					FragmentEntryProcessorConstants.
						KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
					JSONUtil.put("headingLevel", headingLevel)
				).toString(),
				StringPool.BLANK, 0, fragmentEntry.getFragmentEntryKey(),
				fragmentEntry.getType(), _serviceContext);

		MockHttpServletResponse mockHttpServletResponse =
			_renderFragmentEntryLink(fragmentEntryLink);

		String content = mockHttpServletResponse.getContentAsString();

		Assert.assertFalse(content.contains("<" + headingLevel));
		Assert.assertTrue(content.contains("<h1 class=\"component-heading"));
	}

	@Test
	@TestInfo("LPD-32054")
	public void testShouldOnlyCacheFragmentEntryLinkInProductionMode()
		throws Exception {

		CTCollection ctCollection = _ctCollectionLocalService.addCTCollection(
			null, TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			0, FragmentEntryFragmentRendererTest.class.getSimpleName(), null);

		FragmentEntry fragmentEntry = _getFragmentEntry(true);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), _group.getGroupId()),
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(), null,
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				_serviceContext);

		DefaultFragmentRendererContext defaultFragmentRendererContext =
			new DefaultFragmentRendererContext(fragmentEntryLink);

		defaultFragmentRendererContext.setLocale(_locale);

		Assert.assertTrue(
			_isFragmentEntryLinkCacheable(
				fragmentEntryLink, defaultFragmentRendererContext));

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Assert.assertFalse(
				_isFragmentEntryLinkCacheable(
					fragmentEntryLink, defaultFragmentRendererContext));
		}
		finally {
			_ctCollectionLocalService.deleteCTCollection(ctCollection);
		}

		Assert.assertTrue(
			_isFragmentEntryLinkCacheable(
				fragmentEntryLink, defaultFragmentRendererContext));
	}

	@Test
	@TestInfo("LPD-32929")
	public void testShouldRemoveCacheFragmentEntryLinkOnPublishPublication()
		throws Exception {

		String originalText = RandomTestUtil.randomString();

		FragmentEntryLink fragmentEntryLink = _addHeadingFragmentEntryLink(
			JSONUtil.put(
				"element-text",
				JSONUtil.put(LocaleUtil.toLanguageId(_locale), originalText)));

		_renderFragmentEntryLink(fragmentEntryLink);

		String content = _fragmentEntryLinkCache.getFragmentEntryLinkContent(
			fragmentEntryLink, _locale);

		Assert.assertTrue(content.contains(originalText));

		CTCollection ctCollection = _ctCollectionLocalService.addCTCollection(
			null, TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			0, FragmentEntryFragmentRendererTest.class.getSimpleName(), null);
		String updatedText = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_renderFragmentEntryLink(
				_fragmentEntryLinkLocalService.updateFragmentEntryLink(
					TestPropsValues.getUserId(),
					fragmentEntryLink.getFragmentEntryLinkId(),
					JSONUtil.put(
						FragmentEntryProcessorConstants.
							KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
						JSONUtil.put(
							"element-text",
							JSONUtil.put(
								LocaleUtil.toLanguageId(_locale), updatedText))
					).toString(),
					true));

			String curContent =
				_fragmentEntryLinkCache.getFragmentEntryLinkContent(
					fragmentEntryLink, _locale);

			Assert.assertFalse(curContent.contains(updatedText));
			Assert.assertEquals(content, curContent);

			_fragmentEntryLinkCache.removeFragmentEntryLinkCache(
				fragmentEntryLink.getFragmentEntryLinkId());

			Assert.assertEquals(
				content,
				_fragmentEntryLinkCache.getFragmentEntryLinkContent(
					fragmentEntryLink, _locale));
		}

		Assert.assertEquals(
			content,
			_fragmentEntryLinkCache.getFragmentEntryLinkContent(
				fragmentEntryLink, _locale));

		_ctCollectionService.publishCTCollection(
			TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		Assert.assertNull(
			_fragmentEntryLinkCache.getFragmentEntryLinkContent(
				fragmentEntryLink, _locale));

		_renderFragmentEntryLink(
			_fragmentEntryLinkLocalService.getFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId()));

		String updatedContent =
			_fragmentEntryLinkCache.getFragmentEntryLinkContent(
				fragmentEntryLink, _locale);

		Assert.assertTrue(updatedContent.contains(updatedText));
		Assert.assertNotEquals(content, updatedContent);
	}

	@Test
	public void testUpdateCacheableFragmentEntryLink() throws Exception {
		FragmentEntry fragmentEntry = _getFragmentEntry(true);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), _group.getGroupId()),
				_defaultSegmentsExperienceId, _layout.getPlid(),
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(), null,
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				_serviceContext);

		_renderFragmentEntryLink(fragmentEntryLink);

		fragmentEntry = _fragmentEntryLocalService.updateFragmentEntry(
			fragmentEntry.getUserId(), fragmentEntry.getFragmentEntryId(),
			fragmentEntry.getFragmentCollectionId(), fragmentEntry.getName(),
			fragmentEntry.getCss(), "Updated Fragment Entry HTML",
			fragmentEntry.getJs(), fragmentEntry.isCacheable(),
			fragmentEntry.getConfiguration(), fragmentEntry.getIcon(), 0, false,
			fragmentEntry.getTypeOptions(), WorkflowConstants.STATUS_APPROVED);

		_fragmentEntryLinkLocalService.updateLatestChanges(
			fragmentEntryLink.getFragmentEntryLinkId());

		_renderFragmentEntryLink(
			_fragmentEntryLinkLocalService.getFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId()));

		String content = _fragmentEntryLinkCache.getFragmentEntryLinkContent(
			fragmentEntryLink, _locale);

		Assert.assertTrue(content.contains(fragmentEntry.getHtml()));
	}

	private BlogsEntry _addBlogsEntry() throws Exception {
		return _blogsEntryLocalService.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			DateUtil.newDate(System.currentTimeMillis() - Time.DAY), true, true,
			new String[0], StringPool.BLANK, null, null, _serviceContext);
	}

	private FileEntry _addFileEntry() throws Exception {
		return _dlAppLocalService.addFileEntry(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			_group.getGroupId(), DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + "." + ContentTypes.IMAGE_JPEG,
			MimeTypesUtil.getExtensionContentType(ContentTypes.IMAGE_JPEG),
			new byte[0], null, null, null, _serviceContext);
	}

	private FragmentEntryLink _addHTMLFragmentEntryLink(JSONObject jsonObject)
		throws Exception {

		FragmentEntry fragmentEntry =
			_fragmentCollectionContributorRegistry.getFragmentEntry(
				"BASIC_COMPONENT-html");

		return _fragmentEntryLinkLocalService.addFragmentEntryLink(
			null, TestPropsValues.getUserId(), _group.getGroupId(), null,
			fragmentEntry.getExternalReferenceCode(), null,
			_defaultSegmentsExperienceId, _layout.getPlid(),
			fragmentEntry.getCss(), fragmentEntry.getHtml(),
			fragmentEntry.getJs(), fragmentEntry.getConfiguration(),
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				jsonObject
			).toString(),
			StringPool.BLANK, 0, fragmentEntry.getFragmentEntryKey(),
			fragmentEntry.getType(), _serviceContext);
	}

	private FragmentEntryLink _addHeadingFragmentEntryLink(
			JSONObject jsonObject)
		throws Exception {

		FragmentEntry fragmentEntry =
			_fragmentCollectionContributorRegistry.getFragmentEntry(
				"BASIC_COMPONENT-heading");

		return _fragmentEntryLinkLocalService.addFragmentEntryLink(
			null, TestPropsValues.getUserId(), _group.getGroupId(), null,
			fragmentEntry.getExternalReferenceCode(), null,
			_defaultSegmentsExperienceId, _layout.getPlid(),
			fragmentEntry.getCss(), fragmentEntry.getHtml(),
			fragmentEntry.getJs(), fragmentEntry.getConfiguration(),
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				jsonObject
			).toString(),
			StringPool.BLANK, 0, fragmentEntry.getFragmentEntryKey(),
			fragmentEntry.getType(), _serviceContext);
	}

	private JournalArticle _addJournalArticle() throws Exception {
		return JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, StringPool.BLANK,
			true, _serviceContext);
	}

	private void _assertRenderFragmentEntryLink(
			String expected, JSONObject jsonObject)
		throws Exception {

		FragmentEntryLink fileHeadingFragmentEntryLink =
			_addHeadingFragmentEntryLink(jsonObject);

		MockHttpServletResponse mockHttpServletResponse =
			_renderFragmentEntryLink(fileHeadingFragmentEntryLink);

		String content = mockHttpServletResponse.getContentAsString();

		Assert.assertTrue(content, content.contains(expected));
	}

	private Dictionary<String, Object>
			_getFragmentCacheConfigurationProperties()
		throws Exception {

		Configuration[] configurations = _configurationAdmin.listConfigurations(
			ConfigurationFilterStringUtil.getCompanyScopedFilterString(
				TestPropsValues.getCompanyId(),
				FragmentCacheConfiguration.class.getName(), null));

		if (ArrayUtil.isEmpty(configurations)) {
			return null;
		}

		Dictionary<String, Object> fragmentCacheConfigurationProperties =
			HashMapDictionaryBuilder.<String, Object>put(
				"companyId", TestPropsValues.getCompanyId()
			).build();

		Configuration configuration = configurations[0];

		Dictionary<String, Object> configurationProperties =
			configuration.getProperties();

		Enumeration<String> enumeration = configurationProperties.keys();

		while (enumeration.hasMoreElements()) {
			String key = enumeration.nextElement();

			if (key.startsWith("service.")) {
				continue;
			}

			fragmentCacheConfigurationProperties.put(
				key, configurationProperties.get(key));
		}

		return fragmentCacheConfigurationProperties;
	}

	private FragmentEntry _getFragmentEntry(boolean cacheable)
		throws Exception {

		FragmentCollection fragmentCollection =
			FragmentTestUtil.addFragmentCollection(_group.getGroupId());

		return _fragmentEntryLocalService.addFragmentEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			fragmentCollection.getFragmentCollectionId(), null,
			RandomTestUtil.randomString(), ".component{color:blue;}",
			"Fragment Entry HTML", "console.log('test');", cacheable, null,
			null, 0, false, false, FragmentConstants.TYPE_COMPONENT, null,
			WorkflowConstants.STATUS_APPROVED, _serviceContext);
	}

	private HttpServletRequest _getHttpServletRequest() throws Exception {
		HttpServletRequest httpServletRequest = new MockHttpServletRequest();

		httpServletRequest.setAttribute(
			TilesUtil.DEFINITION,
			new Definition(StringPool.BLANK, new HashMap<>()));
		httpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(httpServletRequest));

		return httpServletRequest;
	}

	private String _getRenderedContent(
			FragmentEntryLink fragmentEntryLink, String serverName)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setServerName(serverName);

		_setThemeDisplay(mockHttpServletRequest, serverName);

		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setCompanyId(TestPropsValues.getCompanyId());
		serviceContext.setRequest(mockHttpServletRequest);
		serviceContext.setScopeGroupId(_group.getGroupId());

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		MockHttpServletResponse mockHttpServletResponse =
			_renderFragmentEntryLink(fragmentEntryLink, mockHttpServletRequest);

		ServiceContextThreadLocal.popServiceContext();

		return mockHttpServletResponse.getContentAsString();
	}

	private ThemeDisplay _getThemeDisplay(HttpServletRequest httpServletRequest)
		throws Exception {

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));

		LayoutSet layoutSet = _group.getPublicLayoutSet();

		themeDisplay.setLookAndFeel(
			layoutSet.getTheme(), layoutSet.getColorScheme());

		themeDisplay.setLocale(_locale);
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(TestPropsValues.getUser()));
		themeDisplay.setRealUser(TestPropsValues.getUser());
		themeDisplay.setRequest(httpServletRequest);
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		httpServletRequest.setAttribute(WebKeys.THEME_DISPLAY, themeDisplay);

		return themeDisplay;
	}

	private boolean _isFragmentEntryLinkCacheable(
		FragmentEntryLink fragmentEntryLink,
		FragmentRendererContext defaultFragmentRendererContext) {

		return ReflectionTestUtil.invoke(
			_fragmentRenderer, "_isCacheable",
			new Class<?>[] {
				FragmentEntryLink.class, FragmentRendererContext.class
			},
			fragmentEntryLink, defaultFragmentRendererContext);
	}

	private String _read(String fileName) throws Exception {
		return new String(
			FileUtil.getBytes(getClass(), "dependencies/" + fileName));
	}

	private MockHttpServletResponse _renderFragmentEntryLink(
			FragmentEntryLink fragmentEntryLink)
		throws Exception {

		return _renderFragmentEntryLink(
			fragmentEntryLink, _getHttpServletRequest());
	}

	private MockHttpServletResponse _renderFragmentEntryLink(
			FragmentEntryLink fragmentEntryLink,
			HttpServletRequest httpServletRequest)
		throws Exception {

		DefaultFragmentRendererContext defaultFragmentRendererContext =
			new DefaultFragmentRendererContext(fragmentEntryLink);

		defaultFragmentRendererContext.setLocale(_locale);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_fragmentRenderer.render(
			defaultFragmentRendererContext, httpServletRequest,
			mockHttpServletResponse);

		return mockHttpServletResponse;
	}

	private void _saveFragmentCacheHostsAllowed(
			String[] fragmentCacheHostsAllowed)
		throws Exception {

		_configurationProvider.deleteCompanyConfiguration(
			FragmentCacheConfiguration.class, TestPropsValues.getCompanyId());

		_configurationProvider.saveCompanyConfiguration(
			FragmentCacheConfiguration.class, TestPropsValues.getCompanyId(),
			HashMapDictionaryBuilder.<String, Object>put(
				"fragmentCacheHostsAllowed", fragmentCacheHostsAllowed
			).build());
	}

	private void _setThemeDisplay(
			HttpServletRequest httpServletRequest, String serverName)
		throws Exception {

		ThemeDisplay themeDisplay = _getThemeDisplay(httpServletRequest);

		themeDisplay.setLayout(_layout);
		themeDisplay.setLayoutSet(_layout.getLayoutSet());
		themeDisplay.setPlid(_layout.getPlid());
		themeDisplay.setPortalURL("http://" + serverName);
		themeDisplay.setServerName(serverName);
		themeDisplay.setSiteGroupId(_group.getGroupId());
	}

	private void _testRenderWithEmptyHostsAllowed(
			FragmentEntryLink fragmentEntryLink)
		throws Exception {

		_saveFragmentCacheHostsAllowed(new String[0]);

		_fragmentEntryLinkCache.removeFragmentEntryLinkCache(fragmentEntryLink);

		String host1 = StringUtil.toLowerCase(RandomTestUtil.randomString());

		String contentHost1 = _getRenderedContent(fragmentEntryLink, host1);

		Assert.assertEquals(
			contentHost1,
			_fragmentEntryLinkCache.getFragmentEntryLinkContent(
				fragmentEntryLink, _locale));
		Assert.assertTrue(contentHost1.contains("##URL=http://" + host1));

		String host2 = StringUtil.toLowerCase(RandomTestUtil.randomString());

		Assert.assertEquals(
			contentHost1, _getRenderedContent(fragmentEntryLink, host2));
	}

	private void _testRenderWithHostsAllowed(
			FragmentEntryLink fragmentEntryLink)
		throws Exception {

		String hostAllowed = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		_saveFragmentCacheHostsAllowed(new String[] {hostAllowed});

		_fragmentEntryLinkCache.removeFragmentEntryLinkCache(fragmentEntryLink);

		String contentHostAllowed = _getRenderedContent(
			fragmentEntryLink, hostAllowed);

		Assert.assertEquals(
			contentHostAllowed,
			_fragmentEntryLinkCache.getFragmentEntryLinkContent(
				fragmentEntryLink, _locale));
		Assert.assertTrue(
			contentHostAllowed.contains("##URL=http://" + hostAllowed));

		String hostDisallowed = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		String contentHostDisallowed = _getRenderedContent(
			fragmentEntryLink, hostDisallowed);

		Assert.assertTrue(
			contentHostDisallowed.contains("##URL=http://" + hostDisallowed));

		Assert.assertEquals(
			contentHostAllowed,
			_fragmentEntryLinkCache.getFragmentEntryLinkContent(
				fragmentEntryLink, _locale));
	}

	private void _testRenderWithHostsAllowedCaseInsensitive(
			FragmentEntryLink fragmentEntryLink)
		throws Exception {

		String host = RandomTestUtil.randomString();

		_saveFragmentCacheHostsAllowed(
			new String[] {StringUtil.toUpperCase(host)});

		_fragmentEntryLinkCache.removeFragmentEntryLinkCache(fragmentEntryLink);

		Assert.assertEquals(
			_getRenderedContent(
				fragmentEntryLink, StringUtil.toLowerCase(host)),
			_fragmentEntryLinkCache.getFragmentEntryLinkContent(
				fragmentEntryLink, _locale));
	}

	private void _testRenderWithNonce(
			FragmentEntryLink fragmentEntryLink, String nonce)
		throws Exception {

		DefaultFragmentRendererContext defaultFragmentRendererContext =
			new DefaultFragmentRendererContext(fragmentEntryLink);

		defaultFragmentRendererContext.setLocale(_locale);

		HttpServletRequest httpServletRequest = _getHttpServletRequest();

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		httpServletRequest.setAttribute(
			"com.liferay.portal.security.content.security.policy.internal." +
				"ContentSecurityPolicyNonceManager#NONCE",
			nonce);

		_fragmentRenderer.render(
			defaultFragmentRendererContext, httpServletRequest,
			mockHttpServletResponse);

		Document document = Jsoup.parseBodyFragment(
			mockHttpServletResponse.getContentAsString());

		Elements styleElements = document.getElementsByTag("style");

		Element styleElement = styleElements.get(0);

		Assert.assertEquals(nonce, styleElement.attr("nonce"));

		Elements scriptElements = document.getElementsByTag("script");

		Element scriptElement = scriptElements.get(0);

		Assert.assertEquals(nonce, scriptElement.attr("nonce"));
	}

	@Inject
	private BlogsEntryLocalService _blogsEntryLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	@Inject
	private ConfigurationProvider _configurationProvider;

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject
	private CTCollectionService _ctCollectionService;

	private long _defaultSegmentsExperienceId;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private FragmentCollectionContributorRegistry
		_fragmentCollectionContributorRegistry;

	@Inject
	private FragmentEntryLinkCache _fragmentEntryLinkCache;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@Inject(
		filter = "component.name=com.liferay.fragment.internal.renderer.FragmentEntryFragmentRenderer"
	)
	private FragmentRenderer _fragmentRenderer;

	@Inject
	private FragmentRendererController _fragmentRendererController;

	@DeleteAfterTestRun
	private Group _group;

	private Layout _layout;
	private Locale _locale;
	private Dictionary<String, Object>
		_originalFragmentCacheConfigurationProperties;

	@Inject
	private Portal _portal;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	private ServiceContext _serviceContext;

}