/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.categories.navigation.constants.AssetCategoriesNavigationPortletKeys;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.test.util.DDMTemplateTestUtil;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.provider.LayoutStructureProvider;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.layout.util.structure.FragmentDropZoneLayoutStructureItem;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.servlet.PortletServlet;
import com.liferay.portal.kernel.template.TemplateConstants;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portlet.display.template.PortletDisplayTemplate;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.segments.service.SegmentsExperienceService;
import com.liferay.segments.test.util.SegmentsTestUtil;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;
import jakarta.portlet.PortletPreferences;

import jakarta.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Sarai Díaz
 */
@RunWith(Arquillian.class)
public class AddSegmentsExperienceMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo({"LPD-115800", "LPD-120608", "LPS-110227"})
	public void testAddSegmentsExperience() throws Exception {
		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext());

		try {
			_testAddSegmentsExperienceWithNamespaceInEditableId();
			_testAddSegmentsExperienceWithNamespaceInFragmentDropZoneId();
			_testAddSegmentsExperienceWithPortlet();
			_testAddSegmentsExperienceWithSegmentsEntry();
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private Layout _addLayout() throws Exception {
		return LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(TestPropsValues.getGroupId()));
	}

	private String _addPortletToLayout(Layout draftLayout) throws Exception {
		JSONObject processAddPortletJSONObject =
			ContentLayoutTestUtil.addPortletToLayout(
				draftLayout,
				AssetCategoriesNavigationPortletKeys.
					ASSET_CATEGORIES_NAVIGATION);

		JSONObject fragmentEntryLinkJSONObject =
			processAddPortletJSONObject.getJSONObject("fragmentEntryLink");

		JSONObject editableValuesJSONObject =
			fragmentEntryLinkJSONObject.getJSONObject("editableValues");

		return PortletIdCodec.encode(
			editableValuesJSONObject.getString("portletId"),
			editableValuesJSONObject.getString("instanceId"));
	}

	private long _addSegmentsExperience(Layout draftLayout) throws Exception {
		JSONObject responseJSONObject = _addSegmentsExperience(
			draftLayout, RandomTestUtil.randomString(), null, null);

		JSONObject segmentsExperienceJSONObject =
			responseJSONObject.getJSONObject("segmentsExperience");

		return segmentsExperienceJSONObject.getLong("segmentsExperienceId");
	}

	private JSONObject _addSegmentsExperience(
			Layout draftLayout, String name, String segmentsEntryERC,
			String segmentsEntryScopeERC)
		throws Exception {

		return ReflectionTestUtil.invoke(
			_mvcActionCommand, "addSegmentsExperience",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			_getMockLiferayPortletActionRequest(
				draftLayout, name, segmentsEntryERC, segmentsEntryScopeERC),
			new MockLiferayPortletActionResponse());
	}

	private void _assertFragmentEntryLinks(
			JSONObject fragmentEntryLinksJSONObject,
			FragmentEntryLink sourceFragmentEntryLink)
		throws Exception {

		Assert.assertNotNull(fragmentEntryLinksJSONObject);
		Assert.assertEquals(
			fragmentEntryLinksJSONObject.toString(), 1,
			fragmentEntryLinksJSONObject.length());

		Iterator<String> iterator = fragmentEntryLinksJSONObject.keys();

		FragmentEntryLink targetFragmentEntryLink =
			_fragmentEntryLinkLocalService.getFragmentEntryLink(
				GetterUtil.getLong(iterator.next()));

		Assert.assertTrue(
			Validator.isNull(
				targetFragmentEntryLink.getOriginalFragmentEntryLinkERC()));
		Assert.assertEquals(
			sourceFragmentEntryLink.getFragmentEntryERC(),
			targetFragmentEntryLink.getFragmentEntryERC());

		Long groupId1 = ScopeUtil.getItemGroupId(
			sourceFragmentEntryLink.getCompanyId(),
			sourceFragmentEntryLink.getFragmentEntryScopeERC(),
			sourceFragmentEntryLink.getGroupId());
		Long groupId2 = ScopeUtil.getItemGroupId(
			targetFragmentEntryLink.getCompanyId(),
			targetFragmentEntryLink.getFragmentEntryScopeERC(),
			targetFragmentEntryLink.getGroupId());

		Assert.assertEquals(groupId1, groupId2);

		Assert.assertEquals(
			sourceFragmentEntryLink.getHtml(),
			targetFragmentEntryLink.getHtml());
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
			Layout draftLayout, String name, String segmentsEntryERC,
			String segmentsEntryScopeERC)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(
			"groupId", String.valueOf(draftLayout.getGroupId()));
		mockLiferayPortletActionRequest.addParameter("name", name);
		mockLiferayPortletActionRequest.addParameter(
			"plid", String.valueOf(draftLayout.getPlid()));
		mockLiferayPortletActionRequest.addParameter(
			"segmentsEntryERC", String.valueOf(segmentsEntryERC));
		mockLiferayPortletActionRequest.addParameter(
			"segmentsEntryScopeERC", String.valueOf(segmentsEntryScopeERC));
		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG, null);

		HttpServletRequest httpServletRequest = new MockHttpServletRequest();
		ThemeDisplay themeDisplay = _getThemeDisplay(draftLayout);

		httpServletRequest.setAttribute(WebKeys.THEME_DISPLAY, themeDisplay);

		httpServletRequest.setAttribute(
			WebKeys.USER_ID, TestPropsValues.getUserId());

		mockLiferayPortletActionRequest.setAttribute(
			PortletServlet.PORTLET_SERVLET_REQUEST, httpServletRequest);

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.LAYOUT, draftLayout);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockLiferayPortletActionRequest;
	}

	private String _getPortletId(Layout draftLayout, long segmentsExperienceId)
		throws Exception {

		List<FragmentEntryLink> fragmentEntryLinks =
			_fragmentEntryLinkLocalService.
				getFragmentEntryLinksBySegmentsExperienceId(
					draftLayout.getGroupId(), segmentsExperienceId,
					draftLayout.getPlid());

		Assert.assertEquals(
			fragmentEntryLinks.toString(), 1, fragmentEntryLinks.size());

		FragmentEntryLink fragmentEntryLink = fragmentEntryLinks.get(0);

		Assert.assertEquals(
			FragmentConstants.TYPE_PORTLET, fragmentEntryLink.getType());

		JSONObject editableValuesJSONObject =
			fragmentEntryLink.getEditableValuesJSONObject();

		return PortletIdCodec.encode(
			editableValuesJSONObject.getString("portletId"),
			editableValuesJSONObject.getString("instanceId"));
	}

	private ThemeDisplay _getThemeDisplay(Layout draftLayout) throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(draftLayout.getCompanyId()));
		themeDisplay.setLayout(draftLayout);
		themeDisplay.setLayoutSet(draftLayout.getLayoutSet());
		themeDisplay.setLayoutTypePortlet(
			(LayoutTypePortlet)draftLayout.getLayoutType());
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setPlid(draftLayout.getPlid());
		themeDisplay.setRequest(new MockHttpServletRequest());
		themeDisplay.setScopeGroupId(draftLayout.getGroupId());
		themeDisplay.setServerName("localhost");
		themeDisplay.setServerPort(PortalUtil.getPortalServerPort(false));
		themeDisplay.setSiteGroupId(draftLayout.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		return themeDisplay;
	}

	private void _setUpPortletPreferences(
			AssetVocabulary assetVocabulary, String displayStyle,
			Layout draftLayout, String portletId)
		throws Exception {

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(draftLayout, portletId);

		Group group = draftLayout.getGroup();

		portletPreferences.setValue(
			"allAssetVocabularies", Boolean.FALSE.toString());
		portletPreferences.setValue(
			"assetVocabularyExternalReferenceCodes_" +
				group.getExternalReferenceCode(),
			assetVocabulary.getExternalReferenceCode());
		portletPreferences.setValue(
			"assetVocabularyGroupExternalReferenceCodes",
			group.getExternalReferenceCode());
		portletPreferences.setValue("displayStyle", displayStyle);
		portletPreferences.setValue(
			"displayStyleGroupExternalReferenceCode",
			group.getExternalReferenceCode());

		portletPreferences.store();
	}

	private void _testAddSegmentsExperienceWithNamespaceInEditableId()
		throws Exception {

		Layout layout = _addLayout();

		Layout draftLayout = layout.fetchDraftLayout();

		FragmentEntryLink sourceFragmentEntryLink =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", StringPool.BLANK, StringPool.BLANK, null, null,
				"<h1 data-lfr-editable-id=\"${fragmentEntryLinkNamespace}-" +
					"element-text\" data-lfr-editable-type=\"text\">" +
						"Heading Example</h1>",
				StringPool.BLANK, draftLayout, null,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(draftLayout.getPlid()),
				FragmentConstants.TYPE_COMPONENT);

		String editableValue = RandomTestUtil.randomString();
		String languageId = LocaleUtil.toLanguageId(
			_portal.getSiteDefaultLocale(draftLayout.getGroupId()));

		_fragmentEntryLinkLocalService.updateFragmentEntryLink(
			TestPropsValues.getUserId(),
			sourceFragmentEntryLink.getFragmentEntryLinkId(),
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put(
					sourceFragmentEntryLink.getNamespace() + "-element-text",
					JSONUtil.put(languageId, editableValue))
			).toString(),
			true);

		List<FragmentEntryLink> targetFragmentEntryLinks =
			_fragmentEntryLinkLocalService.
				getFragmentEntryLinksBySegmentsExperienceId(
					draftLayout.getGroupId(),
					_addSegmentsExperience(draftLayout), draftLayout.getPlid());

		FragmentEntryLink targetFragmentEntryLink =
			targetFragmentEntryLinks.get(0);

		JSONObject editableValuesJSONObject =
			targetFragmentEntryLink.getEditableValuesJSONObject();

		JSONObject editableFragmentEntryProcessorJSONObject =
			editableValuesJSONObject.getJSONObject(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR);

		Assert.assertFalse(
			editableFragmentEntryProcessorJSONObject.has(
				sourceFragmentEntryLink.getNamespace() + "-element-text"));

		JSONObject jsonObject =
			editableFragmentEntryProcessorJSONObject.getJSONObject(
				targetFragmentEntryLink.getNamespace() + "-element-text");

		Assert.assertEquals(editableValue, jsonObject.getString(languageId));

		Assert.assertEquals(
			targetFragmentEntryLinks.toString(), 1,
			targetFragmentEntryLinks.size());
	}

	private void _testAddSegmentsExperienceWithNamespaceInFragmentDropZoneId()
		throws Exception {

		Layout layout = _addLayout();

		Layout draftLayout = layout.fetchDraftLayout();

		long defaultSegmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid());

		FragmentEntryLink sourceFragmentEntryLink =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", StringPool.BLANK, StringPool.BLANK, null, null,
				"<lfr-drop-zone data-lfr-drop-zone-id=\"" +
					"${fragmentEntryLinkNamespace}-drop-zone\">" +
						"</lfr-drop-zone>",
				StringPool.BLANK, draftLayout, null,
				defaultSegmentsExperienceId, FragmentConstants.TYPE_COMPONENT);

		LayoutStructure sourceLayoutStructure =
			_layoutStructureProvider.getLayoutStructure(
				draftLayout.getPlid(), defaultSegmentsExperienceId);

		LayoutStructureItem sourceLayoutStructureItem =
			sourceLayoutStructure.getLayoutStructureItemByFragmentEntryLinkId(
				sourceFragmentEntryLink.getFragmentEntryLinkId());

		List<String> fragmentDropZoneItemIds = new ArrayList<>();

		for (String fragmentDropZoneId :
				new String[] {
					sourceFragmentEntryLink.getNamespace() + "-deleted",
					sourceFragmentEntryLink.getNamespace() + "-drop-zone",
					"dz-1"
				}) {

			FragmentDropZoneLayoutStructureItem
				fragmentDropZoneLayoutStructureItem =
					(FragmentDropZoneLayoutStructureItem)
						sourceLayoutStructure.
							addFragmentDropZoneLayoutStructureItem(
								sourceLayoutStructureItem.getItemId(), 0);

			fragmentDropZoneLayoutStructureItem.setFragmentDropZoneId(
				fragmentDropZoneId);

			fragmentDropZoneItemIds.add(
				fragmentDropZoneLayoutStructureItem.getItemId());
		}

		sourceLayoutStructure.markLayoutStructureItemForDeletion(
			List.of(fragmentDropZoneItemIds.get(0)), List.of());

		_layoutPageTemplateStructureLocalService.
			updateLayoutPageTemplateStructureData(
				TestPropsValues.getUserId(), draftLayout.getGroupId(),
				draftLayout.getPlid(), defaultSegmentsExperienceId,
				sourceLayoutStructure.toString());

		List<FragmentEntryLink> targetFragmentEntryLinks =
			_fragmentEntryLinkLocalService.
				getFragmentEntryLinksBySegmentsExperienceId(
					draftLayout.getGroupId(),
					_addSegmentsExperience(draftLayout), draftLayout.getPlid());

		FragmentEntryLink targetFragmentEntryLink =
			targetFragmentEntryLinks.get(0);

		LayoutStructure targetLayoutStructure =
			_layoutStructureProvider.getLayoutStructure(
				draftLayout.getPlid(),
				targetFragmentEntryLink.getSegmentsExperienceId());

		Assert.assertEquals(
			List.of(
				targetFragmentEntryLink.getNamespace() + "-deleted",
				targetFragmentEntryLink.getNamespace() + "-drop-zone", "dz-1"),
			TransformUtil.transform(
				fragmentDropZoneItemIds,
				fragmentDropZoneItemId -> {
					FragmentDropZoneLayoutStructureItem
						fragmentDropZoneLayoutStructureItem =
							(FragmentDropZoneLayoutStructureItem)
								targetLayoutStructure.getLayoutStructureItem(
									fragmentDropZoneItemId);

					return fragmentDropZoneLayoutStructureItem.
						getFragmentDropZoneId();
				}));
	}

	private void _testAddSegmentsExperienceWithPortlet() throws Exception {
		Layout layout = _addLayout();

		Layout draftLayout = layout.fetchDraftLayout();

		AssetVocabulary assetVocabulary1 = AssetTestUtil.addVocabulary(
			draftLayout.getGroupId());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			draftLayout.getGroupId(),
			_portal.getClassNameId(AssetCategory.class.getName()), 0,
			_portal.getClassNameId(PortletDisplayTemplate.class.getName()),
			TemplateConstants.LANG_TYPE_FTL,
			"<#if entries?has_content><#list entries as curVocabulary>" +
				"${curVocabulary.name}</#list></#if>",
			_portal.getSiteDefaultLocale(draftLayout.getGroupId()));

		String displayStyle =
			PortletDisplayTemplate.DISPLAY_STYLE_PREFIX +
				ddmTemplate.getTemplateKey();

		_setUpPortletPreferences(
			assetVocabulary1, displayStyle, draftLayout,
			_addPortletToLayout(draftLayout));

		AssetVocabulary assetVocabulary2 = AssetTestUtil.addVocabulary(
			draftLayout.getGroupId());

		long segmentsExperienceId = _addSegmentsExperience(draftLayout);

		_setUpPortletPreferences(
			assetVocabulary2, displayStyle, draftLayout,
			_getPortletId(draftLayout, segmentsExperienceId));

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		String html = ContentLayoutTestUtil.getRenderLayoutHTML(
			layout, _layoutServiceContextHelper, _layoutStructureProvider,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()));

		Assert.assertTrue(html.contains(assetVocabulary1.getName()));
		Assert.assertFalse(html.contains(assetVocabulary2.getName()));

		SegmentsExperience draftLayoutSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperienceId);

		SegmentsExperience publishLayoutSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				draftLayoutSegmentsExperience.getGroupId(),
				draftLayoutSegmentsExperience.getSegmentsExperienceKey(),
				layout.getPlid());

		html = ContentLayoutTestUtil.getRenderLayoutHTML(
			layout, _layoutServiceContextHelper, _layoutStructureProvider,
			publishLayoutSegmentsExperience.getSegmentsExperienceId());

		Assert.assertFalse(html.contains(assetVocabulary1.getName()));
		Assert.assertTrue(html.contains(assetVocabulary2.getName()));
	}

	private void _testAddSegmentsExperienceWithSegmentsEntry()
		throws Exception {

		Layout layout = _addLayout();

		Layout draftLayout = layout.fetchDraftLayout();

		FragmentEntryLink sourceFragmentEntryLink =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", draftLayout,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(draftLayout.getPlid()));

		_testAddSegmentsExperienceWithSegmentsEntry(
			draftLayout, sourceFragmentEntryLink,
			_groupLocalService.getCompanyGroup(TestPropsValues.getCompanyId()));
		_testAddSegmentsExperienceWithSegmentsEntry(
			draftLayout, sourceFragmentEntryLink, draftLayout.getGroup());
	}

	private void _testAddSegmentsExperienceWithSegmentsEntry(
			Layout draftLayout, FragmentEntryLink fragmentEntryLink,
			Group group)
		throws Exception {

		String name = RandomTestUtil.randomString(10);

		SegmentsEntry segmentsEntry = SegmentsTestUtil.addSegmentsEntry(
			group.getGroupId());

		String segmentsEntryScopeERC =
			ScopeUtil.getItemScopeExternalReferenceCode(
				segmentsEntry.getGroupId(), draftLayout.getGroupId());

		JSONObject responseJSONObject = _addSegmentsExperience(
			draftLayout, name, segmentsEntry.getExternalReferenceCode(),
			segmentsEntryScopeERC);

		JSONObject segmentsExperienceJSONObject =
			responseJSONObject.getJSONObject("segmentsExperience");

		Assert.assertEquals(name, segmentsExperienceJSONObject.get("name"));
		Assert.assertEquals(
			segmentsEntry.getExternalReferenceCode(),
			segmentsExperienceJSONObject.getString("segmentsEntryERC"));

		if (segmentsEntry.getGroupId() == draftLayout.getGroupId()) {
			Assert.assertTrue(
				Validator.isNull(
					segmentsExperienceJSONObject.getString(
						"segmentsEntryScopeERC")));
		}
		else {
			Assert.assertEquals(
				segmentsEntryScopeERC,
				segmentsExperienceJSONObject.getString(
					"segmentsEntryScopeERC"));
		}

		long segmentsExperienceId = segmentsExperienceJSONObject.getLong(
			"segmentsExperienceId");

		SegmentsExperience segmentsExperience =
			_segmentsExperienceService.getSegmentsExperience(
				segmentsExperienceId);

		Assert.assertTrue(segmentsExperience.isActive());
		Assert.assertFalse(segmentsExperience.isDefault());
		Assert.assertEquals(
			name, segmentsExperience.getName(LocaleUtil.getDefault()));
		Assert.assertEquals(
			segmentsEntry.getExternalReferenceCode(),
			segmentsExperience.getSegmentsEntryERC());

		if (segmentsEntry.getGroupId() == segmentsExperience.getGroupId()) {
			Assert.assertTrue(
				Validator.isNull(
					segmentsExperience.getSegmentsEntryScopeERC()));
		}
		else {
			Assert.assertEquals(
				segmentsEntryScopeERC,
				segmentsExperience.getSegmentsEntryScopeERC());
		}

		Assert.assertEquals(
			segmentsExperienceId, segmentsExperience.getSegmentsExperienceId());

		_assertFragmentEntryLinks(
			responseJSONObject.getJSONObject("fragmentEntryLinks"),
			fragmentEntryLink);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Inject
	private LayoutServiceContextHelper _layoutServiceContextHelper;

	@Inject
	private LayoutStructureProvider _layoutStructureProvider;

	@Inject(
		filter = "mvc.command.name=/layout_content_page_editor/add_segments_experience"
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private Portal _portal;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject
	private SegmentsExperienceService _segmentsExperienceService;

}