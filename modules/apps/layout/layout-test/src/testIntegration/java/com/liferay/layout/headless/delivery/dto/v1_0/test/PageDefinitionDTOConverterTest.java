/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.headless.delivery.dto.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.entry.processor.helper.FragmentEntryProcessorHelper;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.headless.delivery.dto.v1_0.Fragment;
import com.liferay.headless.delivery.dto.v1_0.FragmentField;
import com.liferay.headless.delivery.dto.v1_0.FragmentFieldBackgroundImage;
import com.liferay.headless.delivery.dto.v1_0.FragmentFieldHTML;
import com.liferay.headless.delivery.dto.v1_0.FragmentFieldImage;
import com.liferay.headless.delivery.dto.v1_0.FragmentFieldText;
import com.liferay.headless.delivery.dto.v1_0.FragmentImage;
import com.liferay.headless.delivery.dto.v1_0.FragmentInlineValue;
import com.liferay.headless.delivery.dto.v1_0.FragmentLink;
import com.liferay.headless.delivery.dto.v1_0.FragmentLinkValue;
import com.liferay.headless.delivery.dto.v1_0.FragmentStyle;
import com.liferay.headless.delivery.dto.v1_0.PageColumnDefinition;
import com.liferay.headless.delivery.dto.v1_0.PageDefinition;
import com.liferay.headless.delivery.dto.v1_0.PageDropZoneDefinition;
import com.liferay.headless.delivery.dto.v1_0.PageElement;
import com.liferay.headless.delivery.dto.v1_0.PageFragmentInstanceDefinition;
import com.liferay.headless.delivery.dto.v1_0.PageRowDefinition;
import com.liferay.headless.delivery.dto.v1_0.PageSectionDefinition;
import com.liferay.headless.delivery.dto.v1_0.Settings;
import com.liferay.layout.page.template.constants.LayoutPageTemplateCollectionTypeConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateCollection;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.service.LayoutPageTemplateCollectionLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.ColorScheme;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.Theme;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;
import com.liferay.portal.vulcan.dto.converter.DTOConverterRegistry;
import com.liferay.portal.vulcan.dto.converter.DefaultDTOConverterContext;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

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

/**
 * @author Rubén Pulido
 */
@RunWith(Arquillian.class)
public class PageDefinitionDTOConverterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(getClass());

		_bundleContext = bundle.getBundleContext();

		_group = GroupTestUtil.addGroup();

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_group, TestPropsValues.getUserId());

		ServiceContextThreadLocal.pushServiceContext(_serviceContext);

		LayoutPageTemplateCollection layoutPageTemplateCollection =
			_layoutPageTemplateCollectionLocalService.
				addLayoutPageTemplateCollection(
					null, TestPropsValues.getUserId(), _group.getGroupId(),
					LayoutPageTemplateConstants.
						PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
					null, RandomTestUtil.randomString(), StringPool.BLANK,
					LayoutPageTemplateCollectionTypeConstants.BASIC,
					_serviceContext);

		_layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, _serviceContext.getUserId(),
				_serviceContext.getScopeGroupId(),
				layoutPageTemplateCollection.
					getLayoutPageTemplateCollectionId(),
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.BASIC, 0,
				WorkflowConstants.STATUS_DRAFT, _serviceContext);

		_fragmentCollection =
			_fragmentCollectionLocalService.addFragmentCollection(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(), StringPool.BLANK,
				_serviceContext);
	}

	@After
	public void tearDown() {
		ServiceContextThreadLocal.popServiceContext();
	}

	@Test
	public void testToPageDefinitionDropZoneAllowedFragments()
		throws Exception {

		PageDefinition pageDefinition = _getPageDefinition(
			_layoutLocalService.fetchLayout(_layoutPageTemplateEntry.getPlid()),
			_getLayoutStructure(
				"layout_data_drop_zone_allowed_fragments.json",
				new HashMap<>()));

		PageElement rootPageElement = pageDefinition.getPageElement();

		Assert.assertEquals(PageElement.Type.ROOT, rootPageElement.getType());

		PageElement[] pageElements = rootPageElement.getPageElements();

		PageElement dropZonePageElement = pageElements[0];

		Assert.assertEquals(
			PageElement.Type.DROP_ZONE, dropZonePageElement.getType());

		PageDropZoneDefinition pageDropZoneDefinition =
			(PageDropZoneDefinition)dropZonePageElement.getDefinition();

		Map<String, Fragment[]> fragmentSettingsMap =
			(Map<String, Fragment[]>)
				pageDropZoneDefinition.getFragmentSettings();

		Fragment[] allowedFragments = fragmentSettingsMap.get(
			"allowedFragments");

		Assert.assertEquals(
			"BASIC_COMPONENT-button", allowedFragments[0].getKey());
		Assert.assertEquals(
			"BASIC_COMPONENT-card", allowedFragments[1].getKey());
		Assert.assertEquals(
			"com.liferay.fragment.internal.renderer." +
				"ContentObjectFragmentRenderer",
			allowedFragments[2].getKey());

		Assert.assertEquals(
			Arrays.toString(allowedFragments), 3, allowedFragments.length);

		Assert.assertEquals(
			Arrays.toString(pageElements), 1, pageElements.length);
	}

	@Test
	public void testToPageDefinitionDropZoneUnallowedFragments()
		throws Exception {

		PageDefinition pageDefinition = _getPageDefinition(
			_layoutLocalService.fetchLayout(_layoutPageTemplateEntry.getPlid()),
			_getLayoutStructure(
				"layout_data_drop_zone_unallowed_fragments.json",
				new HashMap<>()));

		PageElement rootPageElement = pageDefinition.getPageElement();

		Assert.assertEquals(PageElement.Type.ROOT, rootPageElement.getType());

		PageElement[] pageElements = rootPageElement.getPageElements();

		PageElement dropZonePageElement = pageElements[0];

		Assert.assertEquals(
			PageElement.Type.DROP_ZONE, dropZonePageElement.getType());

		PageDropZoneDefinition pageDropZoneDefinition =
			(PageDropZoneDefinition)dropZonePageElement.getDefinition();

		Map<String, Fragment[]> fragmentSettingsMap =
			(Map<String, Fragment[]>)
				pageDropZoneDefinition.getFragmentSettings();

		Fragment[] unallowedFragments = fragmentSettingsMap.get(
			"unallowedFragments");

		Assert.assertEquals(
			"BASIC_COMPONENT-button", unallowedFragments[0].getKey());
		Assert.assertEquals(
			"BASIC_COMPONENT-card", unallowedFragments[1].getKey());
		Assert.assertEquals(
			"com.liferay.fragment.internal.renderer." +
				"ContentObjectFragmentRenderer",
			unallowedFragments[2].getKey());

		Assert.assertEquals(
			Arrays.toString(unallowedFragments), 3, unallowedFragments.length);

		Assert.assertEquals(
			Arrays.toString(pageElements), 1, pageElements.length);
	}

	@Test
	public void testToPageDefinitionFragmentConfig() throws Exception {
		PageFragmentInstanceDefinition pageFragmentInstanceDefinition =
			_getPageFragmentInstanceDefinition(
				_read("fragment_config.json"),
				"editable_values_fragment_config.json", "my-fragment-entry-key",
				RandomTestUtil.randomString(),
				_read("html_fragment_config.ftl"));

		Map<String, Object> fragmentConfigMap =
			pageFragmentInstanceDefinition.getFragmentConfig();

		Assert.assertEquals(4, fragmentConfigMap.get("level"));
		Assert.assertEquals("center", fragmentConfigMap.get("textAlign"));
		Assert.assertEquals("danger", fragmentConfigMap.get("textColor"));
	}

	@Test
	public void testToPageDefinitionFragmentFieldBackgroundImage()
		throws Exception {

		FragmentField fragmentField = _getFragmentField(
			"editable_values_fragment_field_background_image.json",
			"my-background-image",
			"<div data-lfr-background-image-id=\"my-background-image\"></div>");

		FragmentFieldBackgroundImage fragmentFieldBackgroundImage =
			(FragmentFieldBackgroundImage)fragmentField.getValue();

		_validateFragmentBackgroundImage(
			fragmentFieldBackgroundImage.getBackgroundFragmentImage());
	}

	@Test
	public void testToPageDefinitionFragmentFieldBackgroundImageTitle()
		throws Exception {

		FragmentField fragmentField = _getFragmentField(
			"editable_values_fragment_field_background_image_title.json",
			"my-background-image",
			"<div data-lfr-background-image-id=\"my-background-image\"></div>");

		FragmentFieldBackgroundImage fragmentFieldBackgroundImage =
			(FragmentFieldBackgroundImage)fragmentField.getValue();

		_validateFragmentBackgroundImageWithTitle(
			fragmentFieldBackgroundImage.getBackgroundFragmentImage(),
			"My Background Image Title");
	}

	@Test
	public void testToPageDefinitionFragmentFieldHTML() throws Exception {
		FragmentField fragmentField = _getFragmentField(
			"editable_values_fragment_field_html.json", "my-html",
			"<lfr-editable id=\"my-html\" type=\"html\"><h1>Example</h1>" +
				"</lfr-editable>");

		FragmentFieldHTML fragmentFieldHTML =
			(FragmentFieldHTML)fragmentField.getValue();

		_validateFragmentFieldHTML(fragmentFieldHTML);
	}

	@Test
	public void testToPageDefinitionFragmentFieldHTMLDataEditable()
		throws Exception {

		FragmentField fragmentField = _getFragmentField(
			"editable_values_fragment_field_html.json", "my-html",
			"<div data-lfr-editable-id=\"my-html\" data-lfr-editable-type=" +
				"\"html\" id=\"my-html-id\"><h1>Example</h1></div>");

		FragmentFieldHTML fragmentFieldHTML =
			(FragmentFieldHTML)fragmentField.getValue();

		_validateFragmentFieldHTML(fragmentFieldHTML);
	}

	@Test
	@TestInfo("LPD-117361")
	public void testToPageDefinitionFragmentFieldImage() throws Exception {
		FragmentField fragmentField = _getFragmentField(
			"editable_values_fragment_field_image.json", "my-image",
			"<lfr-editable id=\"my-image\" type=\"image\"><img/>" +
				"</lfr-editable>");

		FragmentFieldImage fragmentFieldImage =
			(FragmentFieldImage)fragmentField.getValue();

		_validateFragmentImage(fragmentFieldImage.getFragmentImage());

		_testToPageDefinitionFragmentFieldImageWithAltFieldId();
	}

	@Test
	public void testToPageDefinitionFragmentFieldImageDataEditable()
		throws Exception {

		FragmentField fragmentField = _getFragmentField(
			"editable_values_fragment_field_image.json", "my-image",
			"<div data-lfr-editable-id=\"my-image\" data-lfr-editable-type=" +
				"\"image\" id=\"my-image-id\"><img/></div>");

		FragmentFieldImage fragmentFieldImage =
			(FragmentFieldImage)fragmentField.getValue();

		_validateFragmentImage(fragmentFieldImage.getFragmentImage());
	}

	@Test
	public void testToPageDefinitionFragmentFieldImageTitle() throws Exception {
		FragmentField fragmentField = _getFragmentField(
			"editable_values_fragment_field_image_title.json", "my-image",
			"<lfr-editable id=\"my-image\" type=\"image\"><img/>" +
				"</lfr-editable>");

		FragmentFieldImage fragmentFieldImage =
			(FragmentFieldImage)fragmentField.getValue();

		_validateFragmentImageWithTitle(
			fragmentFieldImage.getFragmentImage(), "My Image Title");
	}

	@Test
	public void testToPageDefinitionFragmentFieldImageTitleDataEditable()
		throws Exception {

		FragmentField fragmentField = _getFragmentField(
			"editable_values_fragment_field_image_title.json", "my-image",
			"<div data-lfr-editable-id=\"my-image\" data-lfr-editable-type=" +
				"\"image\" id=\"my-image-id\"><img/></div>");

		FragmentFieldImage fragmentFieldImage =
			(FragmentFieldImage)fragmentField.getValue();

		_validateFragmentImageWithTitle(
			fragmentFieldImage.getFragmentImage(), "My Image Title");
	}

	@Test
	public void testToPageDefinitionFragmentFieldLink() throws Exception {
		FragmentField fragmentField = _getFragmentField(
			"editable_values_fragment_field_link.json", "my-link",
			"<lfr-editable id=\"my-link\" type=\"link\"><a href=\"\" " +
				"id=\"my-link\">Go here</a></lfr-editable>");

		FragmentFieldText fragmentFieldText =
			(FragmentFieldText)fragmentField.getValue();

		_validateFragmentFieldText(fragmentFieldText);
	}

	@Test
	public void testToPageDefinitionFragmentFieldLinkDataEditable()
		throws Exception {

		FragmentField fragmentField = _getFragmentField(
			"editable_values_fragment_field_link.json", "my-link",
			"<a href=\"\" data-lfr-editable-id=\"my-link\" " +
				"data-lfr-editable-type=\"link\" id=\"link-id\">Go here</a>" +
					"</lfr-editable>");

		FragmentFieldText fragmentFieldText =
			(FragmentFieldText)fragmentField.getValue();

		_validateFragmentFieldText(fragmentFieldText);
	}

	@Test
	public void testToPageDefinitionFragmentFieldText() throws Exception {
		FragmentField fragmentField = _getFragmentField(
			"editable_values_fragment_field_text.json", "my-text",
			"<lfr-editable id=\"my-text\" type=\"text\">Example" +
				"</lfr-editable>");

		FragmentFieldText fragmentFieldText =
			(FragmentFieldText)fragmentField.getValue();

		_validateFragmentFieldText(fragmentFieldText);
	}

	@Test
	public void testToPageDefinitionRoot() throws Exception {
		LayoutStructure layoutStructure = _getLayoutStructure(
			"layout_data_root.json", new HashMap<>());

		Layout layout = _layoutLocalService.fetchLayout(
			_layoutPageTemplateEntry.getPlid());

		ColorScheme colorScheme = layout.getColorScheme();

		Theme theme = layout.getTheme();

		PageDefinition pageDefinition = _getPageDefinition(
			layout, layoutStructure);

		Settings settings = pageDefinition.getSettings();

		Assert.assertEquals(
			colorScheme.getName(), settings.getColorSchemeName());
		Assert.assertNull(settings.getCss());
		Assert.assertNull(settings.getJavascript());
		Assert.assertNull(settings.getMasterPage());
		Assert.assertEquals(theme.getName(), settings.getThemeName());
		Assert.assertNull(settings.getThemeSettings());

		PageElement pageElement = pageDefinition.getPageElement();

		Assert.assertNull(pageElement.getDefinition());
		Assert.assertNull(pageElement.getPageElements());
		Assert.assertEquals(PageElement.Type.ROOT, pageElement.getType());
	}

	@Test
	public void testToPageDefinitionRow() throws Exception {
		PageDefinition pageDefinition = _getPageDefinition(
			_layoutLocalService.fetchLayout(_layoutPageTemplateEntry.getPlid()),
			_getLayoutStructure("layout_data_row.json", new HashMap<>()));

		PageElement rootPageElement = pageDefinition.getPageElement();

		Assert.assertEquals(PageElement.Type.ROOT, rootPageElement.getType());

		PageElement[] pageElements = rootPageElement.getPageElements();

		PageElement rowPageElement = pageElements[0];

		Assert.assertEquals(PageElement.Type.ROW, rowPageElement.getType());

		PageRowDefinition pageRowDefinition =
			(PageRowDefinition)rowPageElement.getDefinition();

		Assert.assertFalse(pageRowDefinition.getGutters());

		Assert.assertEquals(
			Integer.valueOf(2), pageRowDefinition.getNumberOfColumns());

		PageElement[] columnPageElements = rowPageElement.getPageElements();

		Assert.assertEquals(
			PageElement.Type.COLUMN, columnPageElements[0].getType());
		Assert.assertNull(columnPageElements[0].getPageElements());

		Assert.assertEquals(
			PageElement.Type.COLUMN, columnPageElements[1].getType());
		Assert.assertNull(columnPageElements[1].getPageElements());

		PageColumnDefinition pageColumnDefinition1 =
			(PageColumnDefinition)columnPageElements[0].getDefinition();
		PageColumnDefinition pageColumnDefinition2 =
			(PageColumnDefinition)columnPageElements[1].getDefinition();

		Assert.assertEquals(
			Integer.valueOf(5), pageColumnDefinition1.getSize());
		Assert.assertEquals(
			Integer.valueOf(7), pageColumnDefinition2.getSize());

		Assert.assertEquals(
			Arrays.toString(columnPageElements), 2, columnPageElements.length);

		Assert.assertEquals(
			Arrays.toString(pageElements), 1, pageElements.length);
	}

	@Test
	public void testToPageDefinitionSection() throws Exception {
		PageDefinition pageDefinition = _getPageDefinition(
			_layoutLocalService.fetchLayout(_layoutPageTemplateEntry.getPlid()),
			_getLayoutStructure("layout_data_section.json", new HashMap<>()));

		PageElement rootPageElement = pageDefinition.getPageElement();

		Assert.assertEquals(PageElement.Type.ROOT, rootPageElement.getType());

		PageElement[] pageElements = rootPageElement.getPageElements();

		PageElement sectionPageElement1 = pageElements[0];

		Assert.assertEquals(
			PageElement.Type.SECTION, sectionPageElement1.getType());

		PageSectionDefinition pageSectionDefinition1 =
			(PageSectionDefinition)sectionPageElement1.getDefinition();

		FragmentStyle fragmentStyle1 =
			pageSectionDefinition1.getFragmentStyle();

		FragmentImage fragmentImage1 =
			fragmentStyle1.getBackgroundFragmentImage();

		FragmentInlineValue titleFragmentInlineValue =
			(FragmentInlineValue)fragmentImage1.getTitle();

		Assert.assertEquals(
			"My Example1 Background Image Title",
			titleFragmentInlineValue.getValue());

		FragmentInlineValue urlFragmentInlineValue1 =
			(FragmentInlineValue)fragmentImage1.getUrl();

		Assert.assertEquals(
			"http://myexample1.com/myexample1.png",
			urlFragmentInlineValue1.getValue());

		com.liferay.headless.delivery.dto.v1_0.Layout sectionLayout =
			pageSectionDefinition1.getLayout();

		Assert.assertNull(sectionLayout.getWidthTypeAsString());
		Assert.assertEquals(
			Integer.valueOf(10), sectionLayout.getPaddingBottom());
		Assert.assertEquals(Integer.valueOf(4), sectionLayout.getPaddingLeft());
		Assert.assertEquals(
			Integer.valueOf(4), sectionLayout.getPaddingRight());
		Assert.assertEquals(Integer.valueOf(4), sectionLayout.getPaddingTop());

		PageElement sectionPageElement2 = pageElements[1];

		Assert.assertEquals(
			PageElement.Type.SECTION, sectionPageElement2.getType());

		PageSectionDefinition pageSectionDefinition2 =
			(PageSectionDefinition)sectionPageElement2.getDefinition();

		FragmentStyle fragmentStyle2 =
			pageSectionDefinition2.getFragmentStyle();

		FragmentImage fragmentImage2 =
			fragmentStyle2.getBackgroundFragmentImage();

		Assert.assertNull(fragmentImage2.getTitle());

		FragmentInlineValue urlFragmentInlineValue2 =
			(FragmentInlineValue)fragmentImage2.getUrl();

		Assert.assertEquals(
			"http://myexample2.com/myexample2.png",
			urlFragmentInlineValue2.getValue());

		Assert.assertEquals(
			Arrays.toString(pageElements), 2, pageElements.length);
	}

	private FragmentField _getFragmentField(
			String editableValuesFileName, String fragmentFieldId, String html)
		throws Exception {

		return _getFragmentField(
			editableValuesFileName, fragmentFieldId, html,
			Collections.emptyMap());
	}

	private FragmentField _getFragmentField(
			String editableValuesFileName, String fragmentFieldId, String html,
			Map<String, String> valuesMap)
		throws Exception {

		String fragmentEntryKey = StringUtil.toLowerCase(
			RandomTestUtil.randomString());
		String fragmentName = RandomTestUtil.randomString();

		PageFragmentInstanceDefinition pageFragmentInstanceDefinition =
			_getPageFragmentInstanceDefinition(
				StringPool.BLANK, editableValuesFileName, fragmentEntryKey,
				fragmentName, html, valuesMap);

		Fragment fragment = pageFragmentInstanceDefinition.getFragment();

		Assert.assertEquals(fragmentEntryKey, fragment.getKey());

		FragmentField[] fragmentFields =
			pageFragmentInstanceDefinition.getFragmentFields();

		Assert.assertEquals(
			Arrays.toString(fragmentFields), 1, fragmentFields.length);

		FragmentField fragmentField = fragmentFields[0];

		Assert.assertEquals(fragmentFieldId, fragmentField.getId());

		return fragmentField;
	}

	private LayoutStructure _getLayoutStructure(
			String fileName, Map<String, String> valuesMap)
		throws Exception {

		long defaultSegmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				_layoutPageTemplateEntry.getPlid());

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				updateLayoutPageTemplateStructureData(
					TestPropsValues.getUserId(), _group.getGroupId(),
					_layoutPageTemplateEntry.getPlid(),
					defaultSegmentsExperienceId,
					StringUtil.replace(_read(fileName), "${", "}", valuesMap));

		return LayoutStructure.of(
			layoutPageTemplateStructure.getData(defaultSegmentsExperienceId));
	}

	private PageDefinition _getPageDefinition(
			Layout layout, LayoutStructure layoutStructure)
		throws Exception {

		DTOConverter<LayoutStructure, PageDefinition>
			pageDefinitionDTOConverter =
				(DTOConverter<LayoutStructure, PageDefinition>)
					_dtoConverterRegistry.getDTOConverter(
						LayoutStructure.class.getName());

		DTOConverterContext dtoConverterContext =
			new DefaultDTOConverterContext(
				_dtoConverterRegistry, layoutStructure.getMainItemId(), null,
				null, null);

		dtoConverterContext.setAttribute("layout", layout);

		return pageDefinitionDTOConverter.toDTO(
			dtoConverterContext, layoutStructure);
	}

	private PageFragmentInstanceDefinition _getPageFragmentInstanceDefinition(
			String configuration, String editableValuesFileName,
			String fragmentEntryKey, String fragmentName, String html)
		throws Exception {

		return _getPageFragmentInstanceDefinition(
			configuration, editableValuesFileName, fragmentEntryKey,
			fragmentName, html, Collections.emptyMap());
	}

	private PageFragmentInstanceDefinition _getPageFragmentInstanceDefinition(
			String configuration, String editableValuesFileName,
			String fragmentEntryKey, String fragmentName, String html,
			Map<String, String> valuesMap)
		throws Exception {

		Layout layout = _layoutLocalService.fetchLayout(
			_layoutPageTemplateEntry.getPlid());

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_fragmentCollection.getFragmentCollectionId(), fragmentEntryKey,
				fragmentName, StringPool.BLANK, html, StringPool.BLANK, false,
				configuration, null, 0, false, false,
				FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED, _serviceContext);

		FragmentEntryLink fragmentEntryLink =
			_fragmentEntryLinkLocalService.addFragmentEntryLink(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				fragmentEntry.getExternalReferenceCode(),
				ScopeUtil.getItemScopeExternalReferenceCode(
					fragmentEntry.getGroupId(), _group.getGroupId()),
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(
						_layoutPageTemplateEntry.getPlid()),
				layout.getPlid(), StringPool.BLANK, html, StringPool.BLANK,
				configuration,
				StringUtil.replace(
					_read(editableValuesFileName), "${", "}", valuesMap),
				StringPool.BLANK, 0, null, fragmentEntry.getType(),
				_serviceContext);

		PageDefinition pageDefinition = _getPageDefinition(
			layout,
			_getLayoutStructure(
				"layout_data_fragment.json",
				HashMapBuilder.put(
					"FRAGMENT_ENTRY_LINK_ID",
					String.valueOf(fragmentEntryLink.getFragmentEntryLinkId())
				).build()));

		PageElement rootPageElement = pageDefinition.getPageElement();

		Assert.assertEquals(PageElement.Type.ROOT, rootPageElement.getType());

		PageElement[] pageElements = rootPageElement.getPageElements();

		Assert.assertEquals(
			Arrays.toString(pageElements), 1, pageElements.length);

		PageElement fragmentPageElement = pageElements[0];

		Assert.assertNull(fragmentPageElement.getPageElements());
		Assert.assertEquals(
			PageElement.Type.FRAGMENT, fragmentPageElement.getType());

		return (PageFragmentInstanceDefinition)
			fragmentPageElement.getDefinition();
	}

	private String _read(String fileName) throws Exception {
		return new String(
			FileUtil.getBytes(getClass(), "dependencies/" + fileName));
	}

	private void _testToPageDefinitionFragmentFieldImageWithAltFieldId()
		throws Exception {

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".jpg", ContentTypes.IMAGE_JPEG,
			RandomTestUtil.randomString(), null, null, null,
			RandomTestUtil.randomBytes(), null, null, null, _serviceContext);

		String title = fileEntry.getTitle();

		Map<String, String> valuesMap = HashMapBuilder.put(
			"CLASS_NAME_ID",
			String.valueOf(_portal.getClassNameId(FileEntry.class))
		).put(
			"FILE_ENTRY_ID", String.valueOf(fileEntry.getFileEntryId())
		).build();

		_validateDescriptionI18nMap(
			"editable_values_fragment_field_image_alt_field_id.json",
			HashMapBuilder.put(
				"de_DE", title
			).put(
				"en_US", title
			).put(
				"es_ES", "Esta es mi descripción de ejemplo."
			).build(),
			valuesMap);
		_validateDescriptionI18nMap(
			"editable_values_fragment_field_image_alt_field_id_mapped.json",
			HashMapBuilder.put(
				"en_US", title
			).put(
				"es_ES", title
			).build(),
			valuesMap);
		_validateDescriptionI18nMap(
			"editable_values_fragment_field_image_alt_field_id_plain_alt.json",
			HashMapBuilder.put(
				"en_US", title
			).put(
				"es_ES", "This is my example description."
			).build(),
			valuesMap);

		_validateDescriptionI18nMap(
			"editable_values_fragment_field_image_alt_field_id_date.json",
			HashMapBuilder.put(
				"en_US",
				_fragmentEntryProcessorHelper.getImageFieldValue(
					"createDate", fileEntry.getFileEntryId(), LocaleUtil.US)
			).put(
				"es_ES", "Esta es mi descripción de ejemplo."
			).build(),
			valuesMap);

		_dlAppLocalService.deleteFileEntry(fileEntry.getFileEntryId());

		_validateDescriptionI18nMap(
			"editable_values_fragment_field_image_alt_field_id.json",
			HashMapBuilder.put(
				"en_US", "This is my example description."
			).put(
				"es_ES", "Esta es mi descripción de ejemplo."
			).build(),
			valuesMap);
	}

	private void _validateDescriptionI18nMap(
			String editableValuesFileName,
			Map<String, String> expectedDescriptionI18nMap,
			Map<String, String> valuesMap)
		throws Exception {

		FragmentField fragmentField = _getFragmentField(
			editableValuesFileName, "my-image",
			"<lfr-editable id=\"my-image\" type=\"image\"><img/>" +
				"</lfr-editable>",
			valuesMap);

		FragmentFieldImage fragmentFieldImage =
			(FragmentFieldImage)fragmentField.getValue();

		FragmentImage fragmentImage = fragmentFieldImage.getFragmentImage();

		FragmentInlineValue descriptionFragmentInlineValue =
			(FragmentInlineValue)fragmentImage.getDescription();

		Map<String, String> descriptionI18nMap =
			descriptionFragmentInlineValue.getValue_i18n();

		for (Map.Entry<String, String> entry :
				expectedDescriptionI18nMap.entrySet()) {

			Assert.assertEquals(
				entry.getKey(), entry.getValue(),
				descriptionI18nMap.get(entry.getKey()));
		}
	}

	private void _validateFragmentBackgroundImage(FragmentImage fragmentImage) {
		Assert.assertNull(fragmentImage.getDescription());
		Assert.assertNull(fragmentImage.getTitle());

		FragmentInlineValue urlFragmentInlineValue =
			(FragmentInlineValue)fragmentImage.getUrl();

		Assert.assertNull(urlFragmentInlineValue.getValue());

		Map<String, String> urlI18nMap = urlFragmentInlineValue.getValue_i18n();

		Assert.assertEquals(
			"http://myexample.com/myexample.png", urlI18nMap.get("en_US"));
		Assert.assertEquals(
			"http://miejemplo.es/miejemplo.png", urlI18nMap.get("es_ES"));
	}

	private void _validateFragmentBackgroundImageWithTitle(
		FragmentImage fragmentImage, String title) {

		Assert.assertNull(fragmentImage.getDescription());

		FragmentInlineValue titleFragmentInlineValue =
			(FragmentInlineValue)fragmentImage.getTitle();

		Assert.assertEquals(title, titleFragmentInlineValue.getValue());

		FragmentInlineValue urlFragmentInlineValue =
			(FragmentInlineValue)fragmentImage.getUrl();

		Assert.assertNull(urlFragmentInlineValue.getValue());

		Map<String, String> urlI18nMap = urlFragmentInlineValue.getValue_i18n();

		Assert.assertEquals(
			"http://myexample.com/myexample.png", urlI18nMap.get("en_US"));
		Assert.assertEquals(
			"http://miejemplo.es/miejemplo.png", urlI18nMap.get("es_ES"));
	}

	private void _validateFragmentFieldHTML(
		FragmentFieldHTML fragmentFieldHTML) {

		FragmentInlineValue fragmentInlineValue =
			(FragmentInlineValue)fragmentFieldHTML.getHtml();

		Assert.assertNull(fragmentInlineValue.getValue());

		Map<String, String> i18nMap = fragmentInlineValue.getValue_i18n();

		Assert.assertEquals("My example", i18nMap.get("en_US"));
		Assert.assertEquals("Mi ejemplo", i18nMap.get("es_ES"));
	}

	private void _validateFragmentFieldText(
		FragmentFieldText fragmentFieldText) {

		FragmentLink fragmentLink = fragmentFieldText.getFragmentLink();

		FragmentLinkValue fragmentLinkValue = fragmentLink.getValue();

		Assert.assertEquals(
			FragmentLinkValue.Target.BLANK, fragmentLinkValue.getTarget());

		FragmentInlineValue hrefFragmentInlineValue =
			(FragmentInlineValue)fragmentLinkValue.getHref();

		Assert.assertEquals(
			"http://www.myexample.com", hrefFragmentInlineValue.getValue());

		FragmentInlineValue textFragmentInlineValue =
			(FragmentInlineValue)fragmentFieldText.getText();

		Assert.assertNull(textFragmentInlineValue.getValue());

		Map<String, String> i18nMap = textFragmentInlineValue.getValue_i18n();

		Assert.assertEquals("My example", i18nMap.get("en_US"));
		Assert.assertEquals("Mi ejemplo", i18nMap.get("es_ES"));
	}

	private void _validateFragmentImage(FragmentImage fragmentImage) {
		Assert.assertNull(fragmentImage.getTitle());

		FragmentInlineValue descriptionFragmentInlineValue =
			(FragmentInlineValue)fragmentImage.getDescription();

		Assert.assertEquals(
			"This is my example description.",
			descriptionFragmentInlineValue.getValue());

		FragmentInlineValue urlFragmentInlineValue =
			(FragmentInlineValue)fragmentImage.getUrl();

		Assert.assertNull(urlFragmentInlineValue.getValue());

		Map<String, String> urlI18nMap = urlFragmentInlineValue.getValue_i18n();

		Assert.assertEquals(
			"http://myexample.com/myexample.png", urlI18nMap.get("en_US"));
		Assert.assertEquals(
			"http://miejemplo.es/miejemplo.png", urlI18nMap.get("es_ES"));
	}

	private void _validateFragmentImageWithTitle(
		FragmentImage fragmentImage, String title) {

		FragmentInlineValue titleFragmentInlineValue =
			(FragmentInlineValue)fragmentImage.getTitle();

		Assert.assertEquals(title, titleFragmentInlineValue.getValue());

		FragmentInlineValue urlFragmentInlineValue =
			(FragmentInlineValue)fragmentImage.getUrl();

		Assert.assertNull(urlFragmentInlineValue.getValue());

		Map<String, String> urlI18nMap = urlFragmentInlineValue.getValue_i18n();

		Assert.assertEquals(
			"http://myexample.com/myexample.png", urlI18nMap.get("en_US"));
		Assert.assertEquals(
			"http://miejemplo.es/miejemplo.png", urlI18nMap.get("es_ES"));
	}

	private BundleContext _bundleContext;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DTOConverterRegistry _dtoConverterRegistry;

	private FragmentCollection _fragmentCollection;

	@Inject
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@Inject
	private FragmentEntryProcessorHelper _fragmentEntryProcessorHelper;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutPageTemplateCollectionLocalService
		_layoutPageTemplateCollectionLocalService;

	private LayoutPageTemplateEntry _layoutPageTemplateEntry;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	private ServiceContext _serviceContext;

}