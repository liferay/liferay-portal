/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.exportimport.kernel.service.StagingLocalService;
import com.liferay.exportimport.kernel.staging.LayoutStagingUtil;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalServiceUtil;
import com.liferay.layout.page.template.constants.LayoutPageTemplateConstants;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.DesignLibraryTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.petra.function.UnsafeBiFunction;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.DuplicateLayoutExternalReferenceCodeException;
import com.liferay.portal.kernel.exception.LayoutJavaScriptException;
import com.liferay.portal.kernel.exception.LayoutTypeException;
import com.liferay.portal.kernel.exception.MasterLayoutException;
import com.liferay.portal.kernel.exception.NoSuchLayoutException;
import com.liferay.portal.kernel.launch.LaunchSetMode;
import com.liferay.portal.kernel.launch.LaunchSetThreadLocal;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.ColorScheme;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.LayoutPrototype;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.model.SystemEventConstants;
import com.liferay.portal.kernel.model.Theme;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ClassNameLocalServiceUtil;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.SystemEventLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.FriendlyURLNormalizer;
import com.liferay.portal.kernel.util.FriendlyURLNormalizerUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.sites.kernel.util.Sites;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alejandro Tardín
 */
@RunWith(Arquillian.class)
public class LayoutLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_serviceContext = _getServiceContext(_group);

		ServiceContextThreadLocal.pushServiceContext(_serviceContext);
	}

	@After
	public void tearDown() {
		FriendlyURLEntryLocalServiceUtil.deleteGroupFriendlyURLEntries(
			_group.getGroupId(),
			ClassNameLocalServiceUtil.getClassNameId(User.class));
		FriendlyURLEntryLocalServiceUtil.deleteGroupFriendlyURLEntries(
			_group.getGroupId(),
			ClassNameLocalServiceUtil.getClassNameId(User.class));
	}

	@Test
	@TestInfo("LPD-67894")
	public void testAddLayout() throws Exception {
		_testAddLayout();
		_testAddLayoutWithExistingExternalReferenceCode();
		_testAddLayoutWithFriendlyURLFromDeletedLayout();
		_testAddLayoutWithFriendlyURLFromPrivateLayout();
		_testAddLayoutWithTypeContent();
		_testAddLayoutWithTypeContentAndExternalReferenceCode();
		_testAddLayoutWithTypeEmpty();
		_testAddLayoutWithTypePortlet();
		_testAddLayoutWithTypePortletAndExternalReferenceCode();
	}

	@FeatureFlag("LPD-57283")
	@Test
	@TestInfo({"LPD-64609", "LPD-72013", "LPD-109973"})
	public void testConvertEmptyLayout() throws Exception {
		_testConvertEmptyLayoutWithBranchingAndDesignLibraryMasterLayout();
		_testConvertEmptyLayoutWithTypeContent();
		_testConvertEmptyLayoutWithTypePortlet();
	}

	@Test
	@TestInfo("LPD-67157")
	public void testDeleteLayout() throws Exception {
		_testDeleteLayoutWithExternalReferenceCode();
	}

	@Test
	public void testDeleteLayouts() throws Exception {
		_testDeleteLayouts(false);
		_testDeleteLayouts(true);
	}

	@Test
	@TestInfo("LPD-111077")
	public void testFetchDraftLayout() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		Layout mainDraftLayout = _layoutLocalService.fetchDraftLayout(
			layout.getPlid());

		Assert.assertEquals(0, mainDraftLayout.getLaunchSetId());

		Assert.assertEquals(
			mainDraftLayout,
			_layoutLocalService.fetchDraftLayout(layout.getPlid(), 0));

		long launchSetId = RandomTestUtil.randomLong();

		Assert.assertNull(
			_layoutLocalService.fetchDraftLayout(
				layout.getPlid(), launchSetId));

		Layout launchSetDraftLayout = LayoutTestUtil.addLaunchSetDraftLayout(
			launchSetId, layout);

		Assert.assertEquals(
			launchSetDraftLayout,
			_layoutLocalService.fetchDraftLayout(
				layout.getPlid(), launchSetId));

		Assert.assertEquals(
			mainDraftLayout,
			_layoutLocalService.fetchDraftLayout(layout.getPlid()));
		Assert.assertEquals(
			mainDraftLayout,
			_layoutLocalService.fetchDraftLayout(layout.getPlid(), 0));
		Assert.assertNull(
			_layoutLocalService.fetchDraftLayout(
				layout.getPlid(), RandomTestUtil.randomLong()));
	}

	@Test
	@TestInfo("LPD-115763")
	public void testFetchDraftLayouts() throws Exception {
		List<Layout> draftLayouts = _layoutLocalService.fetchDraftLayouts(
			RandomTestUtil.randomLong());

		Assert.assertTrue(draftLayouts.isEmpty());

		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		Layout mainDraftLayout = _layoutLocalService.fetchDraftLayout(
			layout.getPlid());

		draftLayouts = _layoutLocalService.fetchDraftLayouts(layout.getPlid());

		Assert.assertTrue(draftLayouts.contains(mainDraftLayout));
		Assert.assertEquals(draftLayouts.toString(), 1, draftLayouts.size());

		Layout launchSetDraftLayout1 = LayoutTestUtil.addLaunchSetDraftLayout(
			RandomTestUtil.randomLong(), layout);

		draftLayouts = _layoutLocalService.fetchDraftLayouts(layout.getPlid());

		Assert.assertTrue(
			draftLayouts.containsAll(
				Arrays.asList(launchSetDraftLayout1, mainDraftLayout)));
		Assert.assertEquals(draftLayouts.toString(), 2, draftLayouts.size());

		Layout launchSetDraftLayout2 = LayoutTestUtil.addLaunchSetDraftLayout(
			RandomTestUtil.randomLong(), layout);

		draftLayouts = _layoutLocalService.fetchDraftLayouts(layout.getPlid());

		Assert.assertTrue(
			draftLayouts.containsAll(
				Arrays.asList(
					launchSetDraftLayout1, launchSetDraftLayout2,
					mainDraftLayout)));
		Assert.assertEquals(draftLayouts.toString(), 3, draftLayouts.size());

		Assert.assertEquals(
			mainDraftLayout,
			_layoutLocalService.fetchDraftLayout(layout.getPlid()));
	}

	@Test
	public void testFetchLayoutByFriendlyURL() throws Exception {
		_testFetchLayoutByFriendlyURLWithOldFriendlyURL();
	}

	@Test
	@TestInfo("LPD-112154")
	public void testGetClassPKsByLaunchSetId() throws Exception {
		long launchSetId = RandomTestUtil.randomLong();

		long[] classPKs = _layoutLocalService.getClassPKsByLaunchSetId(
			_group.getGroupId(), launchSetId);

		Assert.assertEquals(Arrays.toString(classPKs), 0, classPKs.length);

		Layout layout1 = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		LayoutTestUtil.addLaunchSetDraftLayout(launchSetId, layout1);

		classPKs = _layoutLocalService.getClassPKsByLaunchSetId(
			_group.getGroupId(), launchSetId);

		Assert.assertEquals(layout1.getPlid(), classPKs[0]);
		Assert.assertEquals(Arrays.toString(classPKs), 1, classPKs.length);

		Layout layout2 = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		LayoutTestUtil.addLaunchSetDraftLayout(launchSetId, layout2);

		classPKs = _layoutLocalService.getClassPKsByLaunchSetId(
			_group.getGroupId(), launchSetId);

		Assert.assertTrue(
			ArrayUtil.containsAll(
				classPKs, new long[] {layout1.getPlid(), layout2.getPlid()}));
		Assert.assertEquals(Arrays.toString(classPKs), 2, classPKs.length);

		classPKs = _layoutLocalService.getClassPKsByLaunchSetId(
			_group.getGroupId(), RandomTestUtil.randomLong());

		Assert.assertEquals(Arrays.toString(classPKs), 0, classPKs.length);
	}

	@Test
	@TestInfo("LPD-116938")
	public void testGetDraftLayoutsCount() throws Exception {
		Assert.assertEquals(
			0,
			_layoutLocalService.getDraftLayoutsCount(
				RandomTestUtil.randomLong()));

		Layout layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			1, _layoutLocalService.getDraftLayoutsCount(layout.getPlid()));

		LayoutTestUtil.addLaunchSetDraftLayout(
			RandomTestUtil.randomLong(), layout);

		Assert.assertEquals(
			2, _layoutLocalService.getDraftLayoutsCount(layout.getPlid()));

		LayoutTestUtil.addLaunchSetDraftLayout(
			RandomTestUtil.randomLong(), layout);

		Assert.assertEquals(
			3, _layoutLocalService.getDraftLayoutsCount(layout.getPlid()));
	}

	@Test
	public void testGetFriendlyURLLayout() throws Exception {
		_testGetFriendlyURLLayoutWithDoubleHttpEncodedLegacyFriendlyURL();
		_testGetFriendlyURLLayoutWithHttpEncodedFriendlyURL();
	}

	@Test
	@TestInfo("LPD-73455")
	public void testGetNextLayoutId() throws Exception {

		// A content layout is made up of 2 layouts

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group, true, true);

		_counterLocalService.reset(
			StringBundler.concat(
				Layout.class.getName(), StringPool.POUND, _group.getGroupId(),
				StringPool.POUND, true));

		Assert.assertEquals(
			layout.getLayoutId() + 2,
			_layoutLocalService.getNextLayoutId(_group.getGroupId(), true));
	}

	@Test
	public void testGetOrAddEmptyLayout() throws Exception {

		// Lazy referencing disabled

		try {
			_layoutLocalService.getOrAddEmptyLayout(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				_group.getGroupId(), false);

			Assert.fail();
		}
		catch (NoSuchLayoutException noSuchLayoutException) {
			Assert.assertNotNull(noSuchLayoutException);
		}

		// Lazy referencing enabled

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			Layout layout = _layoutLocalService.getOrAddEmptyLayout(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				_group.getGroupId(), false);

			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY, layout.getStatus());
		}
	}

	@Test
	public void testGetPublishedLayouts() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		LayoutTestUtil.addTypeContentLayout(_group);

		Layout publishedLayout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = publishedLayout.fetchDraftLayout();

		if (draftLayout == null) {
			UnicodeProperties unicodeProperties =
				publishedLayout.getTypeSettingsProperties();

			draftLayout = _layoutLocalService.addLayout(
				null, publishedLayout.getUserId(), publishedLayout.getGroupId(),
				publishedLayout.isPrivateLayout(),
				publishedLayout.getParentLayoutId(),
				_portal.getClassNameId(Layout.class), publishedLayout.getPlid(),
				publishedLayout.getNameMap(), publishedLayout.getTitleMap(),
				publishedLayout.getDescriptionMap(),
				publishedLayout.getKeywordsMap(),
				publishedLayout.getRobotsMap(), publishedLayout.getType(),
				unicodeProperties.toString(), true, true,
				Collections.emptyMap(),
				publishedLayout.getMasterLayoutPageTemplateEntryERC(), null,
				serviceContext);

			draftLayout = _layoutLocalService.copyLayoutContent(
				publishedLayout, draftLayout);
		}

		_layoutLocalService.updateStatus(
			draftLayout.getUserId(), draftLayout.getPlid(),
			WorkflowConstants.STATUS_APPROVED, serviceContext);

		publishedLayout = _layoutLocalService.updateStatus(
			publishedLayout.getUserId(), publishedLayout.getPlid(),
			WorkflowConstants.STATUS_APPROVED, serviceContext);

		Layout widgetLayout = _layoutLocalService.addLayout(
			null, TestPropsValues.getUserId(), _group.getGroupId(), true,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			LayoutConstants.TYPE_PORTLET, false, false, null, serviceContext);

		Assert.assertEquals(
			2,
			_layoutLocalService.getPublishedLayoutsCount(_group.getGroupId()));

		List<Layout> layouts = _layoutLocalService.getPublishedLayouts(
			_group.getGroupId(), QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertTrue(layouts.contains(publishedLayout));
		Assert.assertTrue(layouts.contains(widgetLayout));
		Assert.assertEquals(layouts.toString(), 2, layouts.size());
	}

	@Test
	public void testSearch() throws Exception {
		String name = RandomTestUtil.randomString();

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group, name);

		FragmentCollection fragmentCollection =
			_fragmentCollectionLocalService.addFragmentCollection(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(), StringPool.BLANK,
				_serviceContext);

		String keyword = RandomTestUtil.randomString();

		FragmentEntry fragmentEntry =
			_fragmentEntryLocalService.addFragmentEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				fragmentCollection.getFragmentCollectionId(),
				"fragment-entry-key", RandomTestUtil.randomString(),
				StringPool.BLANK, "<div>" + keyword + "</div>",
				StringPool.BLANK, false, StringPool.BLANK, null, 0, false,
				false, FragmentConstants.TYPE_COMPONENT, null,
				WorkflowConstants.STATUS_APPROVED, _serviceContext);

		Layout draftLayout = layout.fetchDraftLayout();

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			null, fragmentEntry.getCss(), fragmentEntry.getConfiguration(),
			fragmentEntry.getExternalReferenceCode(),
			ScopeUtil.getItemScopeExternalReferenceCode(
				fragmentEntry.getGroupId(), draftLayout.getGroupId()),
			fragmentEntry.getHtml(), fragmentEntry.getJs(), draftLayout,
			fragmentEntry.getFragmentEntryKey(),
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid()),
			fragmentEntry.getType());

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		_assertSearch(keyword, name, false, 1);
		_assertSearch(keyword, name, true, 0);
		_assertSearch(name, name, false, 1);
		_assertSearch(name, name, true, 1);
	}

	@Test
	@TestInfo("LPD-112154")
	public void testSearchCount() throws Exception {
		_testSearchCountWithLaunchSetModePreview();
		_testSearchCountWithStatuses();
	}

	@Test
	public void testUpdateFriendlyURL() throws Exception {
		_testUpdateFriendlyURL();
		_testUpdateFriendlyURLWithFriendlyURLFromDeletedLayout();
	}

	@Test
	public void testUpdateLayout() throws Exception {
		_testUpdateLayoutWithDraftLayout();
		_testUpdateLayoutWithEmptyDefaultFriendlyURL();
		_testUpdateLayoutWithFriendlyURLMap();
		_testUpdateLayoutWithInvalidMasterLayoutPageTemplateEntryERC();
		_testUpdateLayoutWithLayoutPrototype();
		_testUpdateLayoutWithoutDefaultFriendlyURL();
	}

	@Test
	@TestInfo("LPD-101671")
	public void testUpdateLayoutContent() throws Exception {
		_testUpdateLayoutContent();
		_testUpdateLayoutContentWithFragmentEntryLinkFromDifferentGroup();
	}

	@Test
	public void testUpdateLookAndFeel() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		layout = _layoutLocalService.updateLookAndFeel(
			_group.getGroupId(), false, layout.getLayoutId(),
			"classic_WAR_classictheme", "01", StringPool.BLANK);

		Assert.assertEquals(StringPool.BLANK, layout.getCss());

		ColorScheme colorScheme = layout.getColorScheme();

		Assert.assertEquals("01", colorScheme.getColorSchemeId());

		Theme theme = layout.getTheme();

		Assert.assertEquals("classic_WAR_classictheme", theme.getThemeId());

		LayoutTypePortlet layoutTypePortlet =
			(LayoutTypePortlet)layout.getLayoutType();

		layoutTypePortlet.setLayoutTemplateId(
			layout.getUserId(), "1_column", false);

		layout = _layoutLocalService.updateLayout(layout);

		layoutTypePortlet = (LayoutTypePortlet)layout.getLayoutType();

		Assert.assertEquals(
			"1_column", layoutTypePortlet.getLayoutTemplateId());
	}

	@FeatureFlag("LPD-57283")
	@Test
	@TestInfo("LPD-108822")
	public void testUpdateMasterLayoutPageTemplateEntry() throws Exception {
		_testUpdateMasterLayoutPageTemplateEntry();
		_testUpdateMasterLayoutPageTemplateEntryWithInvalidMasterLayoutPageTemplateEntryERC();
	}

	@Test
	public void testUpdatePriority() throws Exception {
		Layout layout1 = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);
		Layout layout2 = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);
		Layout layout3 = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);
		Layout layout4 = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);
		Layout layout5 = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		_layoutLocalService.updatePriority(layout1.getPlid(), 0);
		_layoutLocalService.updatePriority(layout2.getPlid(), 1);
		_layoutLocalService.updatePriority(layout3.getPlid(), 2);
		_layoutLocalService.updatePriority(layout4.getPlid(), 3);
		_layoutLocalService.updatePriority(layout5.getPlid(), 4);

		_assertParentLayoutIdAndPriority(0, 0, layout1);
		_assertParentLayoutIdAndPriority(0, 1, layout2);
		_assertParentLayoutIdAndPriority(0, 2, layout3);
		_assertParentLayoutIdAndPriority(0, 3, layout4);
		_assertParentLayoutIdAndPriority(0, 4, layout5);

		_layoutLocalService.updatePriority(layout4.getPlid(), 1);

		_assertParentLayoutIdAndPriority(0, 0, layout1);
		_assertParentLayoutIdAndPriority(0, 1, layout4);
		_assertParentLayoutIdAndPriority(0, 2, layout2);
		_assertParentLayoutIdAndPriority(0, 3, layout3);
		_assertParentLayoutIdAndPriority(0, 4, layout5);

		layout5 = _layoutLocalService.updatePriority(layout5.getPlid(), 5);

		_assertParentLayoutIdAndPriority(0, 0, layout1);
		_assertParentLayoutIdAndPriority(0, 1, layout4);
		_assertParentLayoutIdAndPriority(0, 2, layout2);
		_assertParentLayoutIdAndPriority(0, 3, layout3);
		_assertParentLayoutIdAndPriority(0, 4, layout5);

		layout3 = _layoutLocalService.updatePriority(layout3.getPlid(), -1);

		_assertParentLayoutIdAndPriority(0, 0, layout1);
		_assertParentLayoutIdAndPriority(0, 1, layout4);
		_assertParentLayoutIdAndPriority(0, 2, layout2);
		_assertParentLayoutIdAndPriority(0, 3, layout5);
		_assertParentLayoutIdAndPriority(0, 4, layout3);

		layout2 = _layoutLocalService.updateParentLayoutId(
			layout2.getPlid(), layout1.getPlid());

		_assertParentLayoutIdAndPriority(0, 0, layout1);
		_assertParentLayoutIdAndPriority(0, 1, layout4);
		_assertParentLayoutIdAndPriority(0, 3, layout5);
		_assertParentLayoutIdAndPriority(0, 4, layout3);
		_assertParentLayoutIdAndPriority(layout1.getLayoutId(), 0, layout2);

		layout4 = _layoutLocalService.updateParentLayoutId(
			layout4.getPlid(), layout1.getPlid());

		_assertParentLayoutIdAndPriority(0, 0, layout1);
		_assertParentLayoutIdAndPriority(0, 3, layout5);
		_assertParentLayoutIdAndPriority(0, 4, layout3);
		_assertParentLayoutIdAndPriority(layout1.getLayoutId(), 0, layout2);
		_assertParentLayoutIdAndPriority(layout1.getLayoutId(), 1, layout4);

		layout3 = _layoutLocalService.updateParentLayoutIdAndPriority(
			layout3.getPlid(), layout1.getPlid(), 3);

		_assertParentLayoutIdAndPriority(0, 0, layout1);
		_assertParentLayoutIdAndPriority(0, 3, layout5);
		_assertParentLayoutIdAndPriority(layout1.getLayoutId(), 0, layout2);
		_assertParentLayoutIdAndPriority(layout1.getLayoutId(), 1, layout4);
		_assertParentLayoutIdAndPriority(layout1.getLayoutId(), 2, layout3);

		layout5 = _layoutLocalService.updateParentLayoutIdAndPriority(
			layout5.getPlid(), layout1.getPlid(), -1);

		_assertParentLayoutIdAndPriority(0, 0, layout1);
		_assertParentLayoutIdAndPriority(layout1.getLayoutId(), 0, layout2);
		_assertParentLayoutIdAndPriority(layout1.getLayoutId(), 1, layout4);
		_assertParentLayoutIdAndPriority(layout1.getLayoutId(), 2, layout3);
		_assertParentLayoutIdAndPriority(layout1.getLayoutId(), 3, layout5);
	}

	@Test
	@TestInfo("LPD-88081")
	public void testUpdateStyleBookEntry() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String styleBookEntryERC = RandomTestUtil.randomString();
		String styleBookEntryScopeERC = RandomTestUtil.randomString();

		Layout updatedLayout = _layoutLocalService.updateStyleBookEntry(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			styleBookEntryERC, styleBookEntryScopeERC);

		Assert.assertEquals(
			styleBookEntryERC, updatedLayout.getStyleBookEntryERC());
		Assert.assertEquals(
			styleBookEntryScopeERC, updatedLayout.getStyleBookEntryScopeERC());
	}

	@Test
	public void testUpdateTypeSettings() throws Exception {
		_testUpdateTypeSettingsWithScriptEndTag();
		_testUpdateTypeSettingsWithScriptStartTag();
	}

	private Layout _addEmptyLayout() throws Exception {
		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			return _layoutLocalService.getOrAddEmptyLayout(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				_group.getGroupId(), false);
		}
	}

	private void _assertExternalReferenceCodes(
			Layout draftLayout,
			UnsafeBiFunction<String, String, Boolean, Exception>
				unsafeBiFunction)
		throws Exception {

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperience(
				draftLayout.getClassPK());

		Assert.assertTrue(
			segmentsExperience.getExternalReferenceCode(),
			unsafeBiFunction.apply(
				segmentsExperience.getExternalReferenceCode(),
				LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DEFAULT));

		Assert.assertTrue(
			draftLayout.getExternalReferenceCode(),
			unsafeBiFunction.apply(
				draftLayout.getExternalReferenceCode(),
				LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DRAFT));

		segmentsExperience =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperience(
				draftLayout.getPlid());

		Assert.assertTrue(
			segmentsExperience.getExternalReferenceCode(),
			unsafeBiFunction.apply(
				segmentsExperience.getExternalReferenceCode(),
				LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DRAFT +
					LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DEFAULT));
	}

	private void _assertFragmentEntryLinks(
		List<FragmentEntryLink> fragmentEntryLinks, Layout layout,
		long segmentsExperienceId) {

		for (FragmentEntryLink actualFragmentEntryLink :
				_fragmentEntryLinkLocalService.
					getFragmentEntryLinksBySegmentsExperienceId(
						layout.getGroupId(), segmentsExperienceId,
						layout.getPlid(), false)) {

			Assert.assertTrue(
				fragmentEntryLinks.remove(actualFragmentEntryLink));
		}

		Assert.assertTrue(
			fragmentEntryLinks.toString(), fragmentEntryLinks.isEmpty());
	}

	private void _assertParentLayoutIdAndPriority(
		long expectedParentLayoutId, int expectedPriority, Layout layout) {

		layout = _layoutLocalService.fetchLayout(layout.getPlid());

		Assert.assertEquals(expectedParentLayoutId, layout.getParentLayoutId());
		Assert.assertEquals(expectedPriority, layout.getPriority());
	}

	private void _assertSearch(
			String keyword, String name, boolean searchOnlyByName, int count)
		throws Exception {

		Assert.assertEquals(
			count,
			_layoutLocalService.searchCount(
				_group.getGroupId(), 0, false, keyword, searchOnlyByName,
				new String[] {LayoutConstants.TYPE_CONTENT}));

		List<Layout> layouts = _layoutLocalService.search(
			_group.getGroupId(), 0, false, keyword, searchOnlyByName,
			new String[] {LayoutConstants.TYPE_CONTENT}, -1, -1, null);

		if (count == 1) {
			Layout layout = layouts.get(0);

			Assert.assertEquals(layout.getName(LocaleUtil.getDefault()), name);
		}

		Assert.assertEquals(layouts.toString(), count, layouts.size());
	}

	private ServiceContext _getServiceContext(Group group) throws Exception {
		return ServiceContextTestUtil.getServiceContext(
			group, TestPropsValues.getUserId());
	}

	private void _testAddLayout() throws Exception {
		Map<Locale, String> nameMap = HashMapBuilder.put(
			LocaleUtil.SPAIN, RandomTestUtil.randomString(4001)
		).put(
			LocaleUtil.US, RandomTestUtil.randomString()
		).build();

		Layout layout = _layoutLocalService.addLayout(
			null, TestPropsValues.getUserId(), _group.getGroupId(), false,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID, nameMap, null, null, null,
			null, LayoutConstants.TYPE_PORTLET, null, false, false,
			HashMapBuilder.put(
				LocaleUtil.SPAIN,
				"/" + StringUtil.toLowerCase(RandomTestUtil.randomString())
			).put(
				LocaleUtil.US,
				"/" + StringUtil.toLowerCase(RandomTestUtil.randomString())
			).build(),
			_serviceContext);

		layout = _layoutLocalService.getLayout(layout.getPlid());

		Assert.assertEquals(nameMap, layout.getNameMap());
	}

	private void _testAddLayoutWithExistingExternalReferenceCode()
		throws Exception {

		String externalReferenceCode = RandomTestUtil.randomString();

		_layoutLocalService.addLayout(
			externalReferenceCode, TestPropsValues.getUserId(),
			_group.getGroupId(), true, LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			LayoutConstants.TYPE_CONTENT, false, false, null, _serviceContext);

		try {
			_layoutLocalService.addLayout(
				externalReferenceCode, TestPropsValues.getUserId(),
				_group.getGroupId(), true,
				LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
				RandomTestUtil.randomString(), null,
				RandomTestUtil.randomString(), LayoutConstants.TYPE_CONTENT,
				false, false, null, _serviceContext);

			Assert.fail();
		}
		catch (DuplicateLayoutExternalReferenceCodeException
					duplicateLayoutExternalReferenceCodeException) {

			Assert.assertNotNull(duplicateLayoutExternalReferenceCodeException);
		}
	}

	private void _testAddLayoutWithFriendlyURLFromDeletedLayout()
		throws Exception {

		String friendlyURL = "/friendly-url";

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), true,
			Collections.singletonMap(LocaleUtil.getDefault(), "name"),
			Collections.singletonMap(LocaleUtil.getDefault(), friendlyURL));

		_layoutLocalService.deleteLayout(layout);

		layout = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), true,
			Collections.singletonMap(LocaleUtil.getDefault(), "name"),
			Collections.singletonMap(LocaleUtil.getDefault(), friendlyURL));

		Assert.assertEquals(
			layout,
			_layoutLocalService.fetchLayoutByFriendlyURL(
				_group.getGroupId(), true, friendlyURL));
		Assert.assertEquals(
			layout,
			_layoutLocalService.getFriendlyURLLayout(
				_group.getGroupId(), true, friendlyURL));
	}

	private void _testAddLayoutWithFriendlyURLFromPrivateLayout()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		String friendlyURL = "/friendly-url";

		Layout privateLayout = LayoutTestUtil.addTypePortletLayout(
			group.getGroupId(), true,
			Collections.singletonMap(LocaleUtil.getDefault(), "name"),
			Collections.singletonMap(LocaleUtil.getDefault(), friendlyURL));

		Layout publicLayout = LayoutTestUtil.addTypePortletLayout(
			group.getGroupId(), false,
			Collections.singletonMap(LocaleUtil.getDefault(), "name"),
			Collections.singletonMap(LocaleUtil.getDefault(), friendlyURL));

		Assert.assertEquals(
			privateLayout,
			_layoutLocalService.fetchLayoutByFriendlyURL(
				group.getGroupId(), true, friendlyURL));
		Assert.assertEquals(
			privateLayout,
			_layoutLocalService.getFriendlyURLLayout(
				group.getGroupId(), true, friendlyURL));
		Assert.assertEquals(
			publicLayout,
			_layoutLocalService.fetchLayoutByFriendlyURL(
				group.getGroupId(), false, friendlyURL));
		Assert.assertEquals(
			publicLayout,
			_layoutLocalService.getFriendlyURLLayout(
				group.getGroupId(), false, friendlyURL));
	}

	private void _testAddLayoutWithTypeContent() throws Exception {
		Layout layout1 = _layoutLocalService.addLayout(
			null, TestPropsValues.getUserId(), _group.getGroupId(), true,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			LayoutConstants.TYPE_CONTENT, false, false, null, _serviceContext);

		String externalReferenceCode = layout1.getExternalReferenceCode();

		Assert.assertEquals(externalReferenceCode, layout1.getUuid());

		Layout layout2 = _layoutLocalService.getLayoutByExternalReferenceCode(
			externalReferenceCode, _group.getGroupId());

		Assert.assertEquals(layout1, layout2);

		Layout draftLayout1 = layout1.fetchDraftLayout();

		_assertExternalReferenceCodes(
			draftLayout1,
			(curExternalReferenceCode, suffix) -> Objects.equals(
				curExternalReferenceCode, externalReferenceCode + suffix));

		Layout draftLayout2 =
			_layoutLocalService.getLayoutByExternalReferenceCode(
				draftLayout1.getExternalReferenceCode(), _group.getGroupId());

		Assert.assertEquals(draftLayout1, draftLayout2);
	}

	private void _testAddLayoutWithTypeContentAndExternalReferenceCode()
		throws Exception {

		String externalReferenceCode = StringUtil.randomString();

		Layout layout = _layoutLocalService.addLayout(
			externalReferenceCode, TestPropsValues.getUserId(),
			_group.getGroupId(), true, LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			LayoutConstants.TYPE_CONTENT, false, false, null, _serviceContext);

		Assert.assertEquals(
			externalReferenceCode, layout.getExternalReferenceCode());

		layout = _layoutLocalService.getLayoutByExternalReferenceCode(
			externalReferenceCode, _group.getGroupId());

		Assert.assertEquals(
			externalReferenceCode, layout.getExternalReferenceCode());

		Layout draftLayout1 = layout.fetchDraftLayout();

		_assertExternalReferenceCodes(
			draftLayout1,
			(curExternalReferenceCode, suffix) -> Objects.equals(
				curExternalReferenceCode, externalReferenceCode + suffix));

		Layout draftLayout2 =
			_layoutLocalService.getLayoutByExternalReferenceCode(
				draftLayout1.getExternalReferenceCode(), _group.getGroupId());

		Assert.assertEquals(draftLayout1, draftLayout2);

		Map<String, String> expectedExternalReferenceCodesMap =
			HashMapBuilder.put(
				LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DEFAULT,
				RandomTestUtil.randomString()
			).put(
				LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DRAFT,
				RandomTestUtil.randomString()
			).put(
				LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DRAFT +
					LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DEFAULT,
				RandomTestUtil.randomString()
			).build();

		_serviceContext.setAttribute(
			"defaultSegmentsExperienceExternalReferenceCode",
			expectedExternalReferenceCodesMap.get(
				LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DEFAULT));
		_serviceContext.setAttribute(
			"draftLayoutDefaultSegmentsExperienceExternalReferenceCode",
			expectedExternalReferenceCodesMap.get(
				LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DRAFT +
					LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DEFAULT));
		_serviceContext.setAttribute(
			"draftLayoutExternalReferenceCode",
			expectedExternalReferenceCodesMap.get(
				LayoutConstants.EXTERNAL_REFERENCE_CODE_SUFFIX_DRAFT));

		try {
			layout = _layoutLocalService.addLayout(
				StringUtil.randomString(), TestPropsValues.getUserId(),
				_group.getGroupId(), true,
				LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
				RandomTestUtil.randomString(), null,
				RandomTestUtil.randomString(), LayoutConstants.TYPE_CONTENT,
				false, false, null, _serviceContext);

			_assertExternalReferenceCodes(
				layout.fetchDraftLayout(),
				(curExternalReferenceCode, suffix) -> Objects.equals(
					curExternalReferenceCode,
					expectedExternalReferenceCodesMap.get(suffix)));
		}
		finally {
			_serviceContext.removeAttribute(
				"defaultSegmentsExperienceExternalReferenceCode");
			_serviceContext.removeAttribute(
				"draftLayoutDefaultSegmentsExperienceExternalReferenceCode");
			_serviceContext.removeAttribute("draftLayoutExternalReferenceCode");
		}
	}

	private void _testAddLayoutWithTypeEmpty() throws Exception {
		try {
			_layoutLocalService.addLayout(
				null, TestPropsValues.getUserId(), _group.getGroupId(), false,
				LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
				RandomTestUtil.randomString(), StringPool.BLANK,
				StringPool.BLANK, LayoutConstants.TYPE_EMPTY, true,
				StringPool.BLANK, _serviceContext);

			Assert.fail();
		}
		catch (LayoutTypeException layoutTypeException) {
			Assert.assertEquals(
				LayoutTypeException.EMPTY, layoutTypeException.getType());
		}

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			_serviceContext.setAttribute(
				"layout.instanceable.allowed", Boolean.TRUE);

			Layout layout = LayoutLocalServiceUtil.addLayout(
				null, TestPropsValues.getUserId(), _group.getGroupId(), false,
				LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
				RandomTestUtil.randomString(), StringPool.BLANK,
				StringPool.BLANK, LayoutConstants.TYPE_EMPTY, true,
				StringPool.BLANK, _serviceContext);

			Assert.assertEquals(LayoutConstants.TYPE_EMPTY, layout.getType());
		}
	}

	private void _testAddLayoutWithTypePortlet() throws Exception {
		Layout layout1 = _layoutLocalService.addLayout(
			null, TestPropsValues.getUserId(), _group.getGroupId(), true,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			LayoutConstants.TYPE_PORTLET, false, false, null, _serviceContext);

		String externalReferenceCode = layout1.getExternalReferenceCode();

		Assert.assertEquals(externalReferenceCode, layout1.getUuid());

		Layout layout2 = _layoutLocalService.getLayoutByExternalReferenceCode(
			externalReferenceCode, _group.getGroupId());

		Assert.assertEquals(layout1, layout2);
	}

	private void _testAddLayoutWithTypePortletAndExternalReferenceCode()
		throws Exception {

		String externalReferenceCode = StringUtil.randomString();

		Layout layout = _layoutLocalService.addLayout(
			externalReferenceCode, TestPropsValues.getUserId(),
			_group.getGroupId(), true, LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			LayoutConstants.TYPE_PORTLET, false, false, null, _serviceContext);

		Assert.assertEquals(
			externalReferenceCode, layout.getExternalReferenceCode());

		layout = _layoutLocalService.getLayoutByExternalReferenceCode(
			externalReferenceCode, _group.getGroupId());

		Assert.assertEquals(
			externalReferenceCode, layout.getExternalReferenceCode());
	}

	private void _testConvertEmptyLayoutWithBranchingAndDesignLibraryMasterLayout()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			group.getCompanyId(), true, "LPD-57283");

		ServiceContext serviceContext = _getServiceContext(group);

		_stagingLocalService.enableLocalStaging(
			TestPropsValues.getUserId(), group, true, false, serviceContext);

		serviceContext.setSignedIn(true);

		Group stagingGroup = group.getStagingGroup();

		Layout layout = null;

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			layout = _layoutLocalService.getOrAddEmptyLayout(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				stagingGroup.getGroupId(), false);
		}

		Assert.assertTrue(LayoutStagingUtil.isBranchingLayout(layout));

		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			stagingGroup.getGroupId(), true);

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		_layoutLocalService.convertEmptyLayout(
			TestPropsValues.getUserId(), layout.getPlid(),
			RandomTestUtil.randomLocaleStringMap(),
			LayoutConstants.TYPE_PORTLET, 0, 0,
			masterLayoutPageTemplateEntry.getExternalReferenceCode(),
			designLibraryGroup.getExternalReferenceCode(), serviceContext);

		LayoutTestUtil.assertMasterLayout(
			_layoutLocalService.getLayout(layout.getPlid()),
			masterLayoutPageTemplateEntry.getExternalReferenceCode(),
			designLibraryGroup.getExternalReferenceCode(),
			masterLayoutPageTemplateEntry.getPlid());
	}

	private void _testConvertEmptyLayoutWithTypeContent() throws Exception {
		Layout layout = _addEmptyLayout();

		_serviceContext.setAttribute(
			"layout.instanceable.allowed", Boolean.TRUE);

		try {
			layout = _layoutLocalService.updateLayout(
				_group.getGroupId(), layout.isPrivateLayout(),
				layout.getLayoutId(), layout.getParentLayoutId(),
				layout.getNameMap(), layout.getTitleMap(),
				layout.getDescriptionMap(), layout.getKeywordsMap(),
				layout.getRobotsMap(), layout.getType(), false,
				layout.getFriendlyURLMap(), layout.isIconImage(), null,
				layout.getStyleBookEntryERC(),
				layout.getStyleBookEntryScopeERC(),
				layout.getFaviconFileEntryERC(),
				layout.getFaviconFileEntryScopeERC(),
				layout.getMasterLayoutPageTemplateEntryERC(),
				layout.getMasterLayoutPageTemplateEntryScopeERC(),
				_serviceContext);

			Assert.fail();
		}
		catch (LayoutTypeException layoutTypeException) {
			Assert.assertEquals(
				LayoutTypeException.EMPTY, layoutTypeException.getType());

			if (_log.isDebugEnabled()) {
				_log.debug(layoutTypeException);
			}
		}

		try {
			layout = _layoutLocalService.convertEmptyLayout(
				TestPropsValues.getUserId(), layout.getPlid(),
				RandomTestUtil.randomLocaleStringMap(),
				LayoutConstants.TYPE_CONTENT, 0, 0, null, null,
				_serviceContext);
		}
		finally {
			_serviceContext.removeAttribute("layout.instanceable.allowed");
		}

		Assert.assertFalse(layout.isPublished());
		Assert.assertTrue(layout.isTypeContent());
	}

	private void _testConvertEmptyLayoutWithTypePortlet() throws Exception {
		Layout layout = _addEmptyLayout();

		layout = _layoutLocalService.convertEmptyLayout(
			TestPropsValues.getUserId(), layout.getPlid(),
			RandomTestUtil.randomLocaleStringMap(),
			LayoutConstants.TYPE_PORTLET, 0, 0, null, null, _serviceContext);

		Assert.assertTrue(layout.isTypePortlet());
	}

	private void _testDeleteLayoutWithExternalReferenceCode() throws Exception {
		Layout layout = _layoutLocalService.addLayout(
			null, TestPropsValues.getUserId(), _group.getGroupId(), true,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			LayoutConstants.TYPE_CONTENT, false, false, null, _serviceContext);

		_layoutLocalService.deleteLayout(
			layout.getExternalReferenceCode(), layout.getGroupId());

		Assert.assertNull(_layoutLocalService.fetchLayout(layout.getPlid()));
		Assert.assertNotNull(
			_systemEventLocalService.fetchSystemEvent(
				_group.getGroupId(), _portal.getClassNameId(Layout.class),
				layout.getPlid(), SystemEventConstants.TYPE_DELETE));
	}

	private void _testDeleteLayouts(boolean system) throws Exception {
		LayoutTestUtil.addTypeContentLayout(_group, false, system);
		LayoutTestUtil.addTypeContentLayout(_group, true, system);

		_layoutLocalService.deleteLayouts(
			_group.getGroupId(), true, _serviceContext);
		_layoutLocalService.deleteLayouts(
			_group.getGroupId(), false, _serviceContext);

		Assert.assertEquals(
			0, _layoutLocalService.getLayoutsCount(_group.getGroupId()));
	}

	private void _testFetchLayoutByFriendlyURLWithOldFriendlyURL()
		throws Exception {

		String friendlyURL1 = "/friendly-url-1";

		Layout layout1 = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), false,
			Collections.singletonMap(LocaleUtil.getDefault(), "friendly url 1"),
			Collections.singletonMap(LocaleUtil.getDefault(), friendlyURL1));

		layout1 = _layoutLocalService.updateLayout(
			layout1.getGroupId(), layout1.isPrivateLayout(),
			layout1.getLayoutId(), layout1.getParentLayoutId(),
			layout1.getNameMap(), layout1.getTitleMap(),
			layout1.getDescriptionMap(), layout1.getKeywordsMap(),
			layout1.getRobotsMap(), layout1.getType(), layout1.isHidden(),
			HashMapBuilder.put(
				LocaleUtil.US, "/friendly-url-2"
			).build(),
			false, null, layout1.getStyleBookEntryERC(),
			layout1.getStyleBookEntryScopeERC(),
			layout1.getFaviconFileEntryERC(),
			layout1.getFaviconFileEntryScopeERC(),
			layout1.getMasterLayoutPageTemplateEntryERC(),
			layout1.getMasterLayoutPageTemplateEntryScopeERC(),
			_serviceContext);

		Layout layout2 = _layoutLocalService.addLayout(
			null, TestPropsValues.getUserId(), _group.getGroupId(), false,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID, "friendly url 1", null,
			RandomTestUtil.randomString(), LayoutConstants.TYPE_PORTLET, false,
			false, null, _serviceContext);

		Assert.assertEquals(
			layout1,
			_layoutLocalService.fetchLayoutByFriendlyURL(
				_group.getGroupId(), false, friendlyURL1));
		Assert.assertNotEquals(
			layout2,
			_layoutLocalService.fetchLayoutByFriendlyURL(
				_group.getGroupId(), false, friendlyURL1));
	}

	private void _testGetFriendlyURLLayoutWithDoubleHttpEncodedLegacyFriendlyURL()
		throws Exception {

		String name = "café";

		String friendlyURL = HttpComponentsUtil.decodeURL(
			StringPool.SLASH + name);

		friendlyURL = HttpComponentsUtil.decodeURL(friendlyURL);

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), false,
			Collections.singletonMap(LocaleUtil.getDefault(), name),
			Collections.singletonMap(LocaleUtil.getDefault(), friendlyURL));

		Assert.assertEquals(
			layout,
			_layoutLocalService.getFriendlyURLLayout(
				_group.getGroupId(), false, friendlyURL));
	}

	private void _testGetFriendlyURLLayoutWithHttpEncodedFriendlyURL()
		throws Exception {

		String name = "café";

		String friendlyURL = HttpComponentsUtil.decodeURL(
			StringPool.SLASH + name);

		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			group.getGroupId(), false,
			Collections.singletonMap(LocaleUtil.getDefault(), name),
			Collections.singletonMap(LocaleUtil.getDefault(), null));

		Assert.assertEquals(
			layout,
			_layoutLocalService.getFriendlyURLLayout(
				group.getGroupId(), false, friendlyURL));
	}

	private void _testSearchCountWithLaunchSetModePreview() throws Exception {
		String keyword = RandomTestUtil.randomString();

		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_group, keyword + RandomTestUtil.randomString());

		long launchSetId = RandomTestUtil.randomLong();

		LayoutTestUtil.addLaunchSetDraftLayout(launchSetId, layout);

		Assert.assertEquals(
			0,
			_layoutLocalService.searchCount(
				_group, false, keyword, true,
				new String[] {LayoutConstants.TYPE_CONTENT},
				new int[] {WorkflowConstants.STATUS_APPROVED}));

		try (SafeCloseable safeCloseable =
				LaunchSetThreadLocal.setLaunchSetIdWithSafeCloseable(
					launchSetId, LaunchSetMode.PREVIEW)) {

			Assert.assertEquals(
				1,
				_layoutLocalService.searchCount(
					_group, false, keyword, true,
					new String[] {LayoutConstants.TYPE_CONTENT},
					new int[] {WorkflowConstants.STATUS_APPROVED}));
		}
	}

	private void _testSearchCountWithStatuses() throws Exception {
		String keyword = RandomTestUtil.randomString();

		LayoutTestUtil.addTypeContentLayout(
			_group, keyword + RandomTestUtil.randomString());
		LayoutTestUtil.addTypeContentPublishedLayout(
			_group, keyword + RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			1,
			_layoutLocalService.searchCount(
				_group, false, keyword, true,
				new String[] {LayoutConstants.TYPE_CONTENT},
				new int[] {WorkflowConstants.STATUS_APPROVED}));
		Assert.assertEquals(
			1,
			_layoutLocalService.searchCount(
				_group, false, keyword, true,
				new String[] {LayoutConstants.TYPE_CONTENT},
				new int[] {WorkflowConstants.STATUS_DRAFT}));
		Assert.assertEquals(
			2,
			_layoutLocalService.searchCount(
				_group, false, keyword, true,
				new String[] {LayoutConstants.TYPE_CONTENT},
				new int[] {
					WorkflowConstants.STATUS_APPROVED,
					WorkflowConstants.STATUS_DRAFT
				}));
	}

	private void _testUpdateFriendlyURL() throws Exception {
		String friendlyURL = "/friendly-url";

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), false,
			Collections.singletonMap(LocaleUtil.getDefault(), "name"),
			Collections.singletonMap(LocaleUtil.getDefault(), friendlyURL));

		for (int i = 0; i < 10; i++) {
			layout = _layoutLocalService.updateFriendlyURL(
				TestPropsValues.getUserId(), layout.getPlid(),
				"/friendly-url-" + i, _group.getDefaultLanguageId());
		}

		for (int i = 0; i < 10; i++) {
			Assert.assertEquals(
				layout,
				_layoutLocalService.fetchLayoutByFriendlyURL(
					_group.getGroupId(), false, "/friendly-url-" + i));
			Assert.assertEquals(
				layout,
				_layoutLocalService.getFriendlyURLLayout(
					_group.getGroupId(), false, "/friendly-url-" + i));
		}
	}

	private void _testUpdateFriendlyURLWithFriendlyURLFromDeletedLayout()
		throws Exception {

		String friendlyURL1 = "/friendly-url-1";

		Layout layout1 = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), true,
			Collections.singletonMap(LocaleUtil.getDefault(), "name"),
			Collections.singletonMap(LocaleUtil.getDefault(), friendlyURL1));

		String friendlyURL2 = "/friendly-url-2";

		Layout layout2 = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), true,
			Collections.singletonMap(LocaleUtil.getDefault(), "name"),
			Collections.singletonMap(LocaleUtil.getDefault(), friendlyURL2));

		_layoutLocalService.deleteLayout(layout1);

		layout2 = _layoutLocalService.updateFriendlyURL(
			TestPropsValues.getUserId(), layout2.getPlid(), friendlyURL1,
			_group.getDefaultLanguageId());

		Assert.assertEquals(
			layout2,
			_layoutLocalService.fetchLayoutByFriendlyURL(
				_group.getGroupId(), true, friendlyURL1));
		Assert.assertEquals(
			layout2,
			_layoutLocalService.getFriendlyURLLayout(
				_group.getGroupId(), true, friendlyURL1));
	}

	private void _testUpdateLayoutContent() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		long segmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid());

		FragmentEntryLink fragmentEntryLink1 =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", draftLayout, segmentsExperienceId);
		FragmentEntryLink fragmentEntryLink2 =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", draftLayout, segmentsExperienceId);

		_assertFragmentEntryLinks(
			ListUtil.fromArray(fragmentEntryLink1, fragmentEntryLink2),
			draftLayout, segmentsExperienceId);

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					draftLayout.getGroupId(), draftLayout.getPlid());

		String data = layoutPageTemplateStructure.getData(segmentsExperienceId);

		_layoutLocalService.updateLayoutContent(
			data, draftLayout, segmentsExperienceId);

		_assertFragmentEntryLinks(
			ListUtil.fromArray(fragmentEntryLink1, fragmentEntryLink2),
			draftLayout, segmentsExperienceId);

		FragmentEntryLink orphanFragmentEntryLink =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", draftLayout, segmentsExperienceId);

		_assertFragmentEntryLinks(
			ListUtil.fromArray(
				fragmentEntryLink1, fragmentEntryLink2,
				orphanFragmentEntryLink),
			draftLayout, segmentsExperienceId);

		_layoutLocalService.updateLayoutContent(
			data, draftLayout, segmentsExperienceId);

		_assertFragmentEntryLinks(
			ListUtil.fromArray(fragmentEntryLink1, fragmentEntryLink2),
			draftLayout, segmentsExperienceId);

		Assert.assertNull(
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				orphanFragmentEntryLink.getFragmentEntryLinkId()));

		FragmentEntryLink deletedFragmentEntryLink =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", draftLayout, segmentsExperienceId);

		_fragmentEntryLinkLocalService.deleteFragmentEntryLink(
			deletedFragmentEntryLink);

		_layoutLocalService.updateLayoutContent(
			data, draftLayout, segmentsExperienceId);

		_assertFragmentEntryLinks(
			ListUtil.fromArray(fragmentEntryLink1, fragmentEntryLink2),
			draftLayout, segmentsExperienceId);
	}

	private void _testUpdateLayoutContentWithFragmentEntryLinkFromDifferentGroup()
		throws Exception {

		Layout layout1 = LayoutTestUtil.addTypeContentLayout(
			GroupTestUtil.addGroup());

		Layout draftLayout1 = layout1.fetchDraftLayout();

		long segmentsExperienceId1 =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout1.getPlid());

		FragmentEntryLink fragmentEntryLink =
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", draftLayout1, segmentsExperienceId1);

		Layout layout2 = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout2 = layout2.fetchDraftLayout();

		long segmentsExperienceId2 =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout2.getPlid());

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					draftLayout2.getGroupId(), draftLayout2.getPlid());

		String data = layoutPageTemplateStructure.getData(
			segmentsExperienceId2);

		LayoutStructure layoutStructure = LayoutStructure.of(data);

		layoutStructure.addFragmentStyledLayoutStructureItem(
			fragmentEntryLink.getFragmentEntryLinkId(),
			layoutStructure.getMainItemId(), 0);

		_layoutLocalService.updateLayoutContent(
			layoutStructure.toString(), draftLayout2, segmentsExperienceId2);

		_layoutLocalService.updateLayoutContent(
			data, draftLayout2, segmentsExperienceId2);

		Assert.assertNotNull(
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId()));
	}

	private void _testUpdateLayoutWithDraftLayout() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		layout = _layoutLocalService.updateLayout(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			layout.getParentLayoutId(), layout.getNameMap(),
			layout.getTitleMap(), layout.getDescriptionMap(),
			layout.getKeywordsMap(), layout.getRobotsMap(), layout.getType(),
			layout.isHidden(),
			HashMapBuilder.put(
				LocaleUtil.US, "/friendly-url-2"
			).build(),
			false, null, layout.getStyleBookEntryERC(),
			layout.getStyleBookEntryScopeERC(), layout.getFaviconFileEntryERC(),
			layout.getFaviconFileEntryScopeERC(),
			layout.getMasterLayoutPageTemplateEntryERC(),
			layout.getMasterLayoutPageTemplateEntryScopeERC(), _serviceContext);

		Layout draftLayout = layout.fetchDraftLayout();

		_layoutLocalService.updateLayout(
			draftLayout.getGroupId(), draftLayout.isPrivateLayout(),
			draftLayout.getLayoutId(), draftLayout.getParentLayoutId(),
			draftLayout.getNameMap(), draftLayout.getTitleMap(),
			draftLayout.getDescriptionMap(), draftLayout.getKeywordsMap(),
			draftLayout.getRobotsMap(), draftLayout.getType(),
			draftLayout.isHidden(), draftLayout.getFriendlyURLMap(), false,
			null, draftLayout.getStyleBookEntryERC(),
			draftLayout.getStyleBookEntryScopeERC(),
			draftLayout.getFaviconFileEntryERC(),
			draftLayout.getFaviconFileEntryScopeERC(),
			draftLayout.getMasterLayoutPageTemplateEntryERC(),
			draftLayout.getMasterLayoutPageTemplateEntryScopeERC(),
			_serviceContext);
	}

	private void _testUpdateLayoutWithEmptyDefaultFriendlyURL()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group, "home");

		layout = _layoutLocalService.updateLayout(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			layout.getParentLayoutId(), layout.getNameMap(),
			layout.getTitleMap(), layout.getDescriptionMap(),
			layout.getKeywordsMap(), layout.getRobotsMap(), layout.getType(),
			layout.isHidden(),
			HashMapBuilder.put(
				LocaleUtil.SPAIN, "/casa"
			).put(
				LocaleUtil.US, ""
			).build(),
			false, null, layout.getStyleBookEntryERC(),
			layout.getStyleBookEntryScopeERC(), layout.getFaviconFileEntryERC(),
			layout.getFaviconFileEntryScopeERC(),
			layout.getMasterLayoutPageTemplateEntryERC(),
			layout.getMasterLayoutPageTemplateEntryScopeERC(), serviceContext);

		Assert.assertEquals("/home", layout.getFriendlyURL(LocaleUtil.US));
	}

	private void _testUpdateLayoutWithFriendlyURLMap() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		long userId = layout.getUserId();

		layout.setUserId(-1);

		layout = _layoutLocalService.updateLayout(layout);

		Map<Locale, String> friendlyURLMap = layout.getFriendlyURLMap();

		String friendlyURL = _friendlyURLNormalizer.normalizeWithEncoding(
			StringPool.SLASH + RandomTestUtil.randomString());

		friendlyURLMap.put(LocaleUtil.GERMANY, friendlyURL);

		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setUserId(userId);

		layout = _layoutLocalService.updateLayout(
			_group.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			layout.getParentLayoutId(), layout.getNameMap(),
			layout.getTitleMap(), layout.getDescriptionMap(),
			layout.getKeywordsMap(), layout.getRobotsMap(), layout.getType(),
			layout.isHidden(), friendlyURLMap, layout.getIconImage(), null,
			null, null, null, null, null, null, serviceContext);

		Assert.assertEquals(
			friendlyURL, layout.getFriendlyURL(LocaleUtil.GERMANY));
	}

	private void _testUpdateLayoutWithInvalidMasterLayoutPageTemplateEntryERC()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT, 0,
				WorkflowConstants.STATUS_DRAFT, _serviceContext);

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		try {
			_layoutLocalService.updateLayout(
				layout.getGroupId(), layout.isPrivateLayout(),
				layout.getLayoutId(), layout.getParentLayoutId(),
				layout.getNameMap(), layout.getTitleMap(),
				layout.getDescriptionMap(), layout.getKeywordsMap(),
				layout.getRobotsMap(), layout.getType(), layout.isHidden(),
				layout.getFriendlyURLMap(), layout.getIconImage(), null,
				layout.getStyleBookEntryERC(),
				layout.getStyleBookEntryScopeERC(),
				layout.getFaviconFileEntryERC(),
				layout.getFaviconFileEntryScopeERC(),
				layoutPageTemplateEntry.getExternalReferenceCode(), null,
				_serviceContext);

			Assert.fail();
		}
		catch (MasterLayoutException masterLayoutException) {
			Assert.assertNotNull(masterLayoutException);
		}
	}

	private void _testUpdateLayoutWithLayoutPrototype() throws Exception {
		LayoutPrototype layoutPrototype = LayoutTestUtil.addLayoutPrototype(
			RandomTestUtil.randomString());

		Layout layout = layoutPrototype.getLayout();

		layout = _layoutLocalService.updateLayout(layout);

		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setUserId(layout.getUserId());

		_layoutLocalService.updateLayout(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			layout.getParentLayoutId(), layout.getNameMap(),
			layout.getTitleMap(), layout.getDescriptionMap(),
			layout.getKeywordsMap(), layout.getRobotsMap(), layout.getType(),
			layout.isHidden(), layout.getFriendlyURLMap(),
			layout.getIconImage(), null, null, null, null, null, null, null,
			serviceContext);

		Layout updatedLayout = _layoutLocalService.getLayout(layout.getPlid());

		UnicodeProperties typeSettingsUnicodeProperties =
			updatedLayout.getTypeSettingsProperties();

		Assert.assertFalse(
			"Updating layout prototype should not add property \"" +
				Sites.LAYOUT_UPDATEABLE + "\"",
			typeSettingsUnicodeProperties.containsKey(Sites.LAYOUT_UPDATEABLE));
	}

	private void _testUpdateLayoutWithoutDefaultFriendlyURL() throws Exception {
		String name = RandomTestUtil.randomString();

		Layout layout = _layoutLocalService.addLayout(
			null, TestPropsValues.getUserId(), _group.getGroupId(), false,
			LayoutConstants.DEFAULT_PARENT_LAYOUT_ID, 0, 0,
			Collections.singletonMap(LocaleUtil.US, name),
			Collections.singletonMap(LocaleUtil.US, name),
			Collections.emptyMap(), null, null, LayoutConstants.TYPE_PORTLET,
			StringPool.BLANK, false, false,
			HashMapBuilder.put(
				LocaleUtil.SPAIN, "/spanishurl"
			).put(
				LocaleUtil.US, "/englishurl"
			).build(),
			null, null, _serviceContext);

		Map<Locale, String> friendlyURLMap = layout.getFriendlyURLMap();

		Assert.assertEquals("/englishurl", friendlyURLMap.get(LocaleUtil.US));

		friendlyURLMap.remove(LocaleUtil.US);

		layout = _layoutLocalService.updateLayout(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			layout.getParentLayoutId(), layout.getNameMap(),
			layout.getTitleMap(), layout.getDescriptionMap(),
			layout.getKeywordsMap(), layout.getRobotsMap(), layout.getType(),
			layout.isHidden(), friendlyURLMap, layout.isIconImage(), null,
			layout.getStyleBookEntryERC(), layout.getStyleBookEntryScopeERC(),
			layout.getFaviconFileEntryERC(),
			layout.getFaviconFileEntryScopeERC(),
			layout.getMasterLayoutPageTemplateEntryERC(),
			layout.getMasterLayoutPageTemplateEntryScopeERC(), _serviceContext);

		friendlyURLMap = layout.getFriendlyURLMap();

		Assert.assertEquals(
			StringPool.SLASH +
				FriendlyURLNormalizerUtil.normalizeWithEncoding(name),
			friendlyURLMap.get(LocaleUtil.US));
	}

	private void _testUpdateMasterLayoutPageTemplateEntry() throws Exception {
		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			_group.getCompanyId(), true, "LPD-57283");

		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			_group.getGroupId(), false);

		LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		layout = _layoutLocalService.updateMasterLayoutPageTemplateEntry(
			layout.getGroupId(), layout.isPrivateLayout(), layout.getLayoutId(),
			masterLayoutPageTemplateEntry.getExternalReferenceCode(),
			designLibraryGroup.getExternalReferenceCode());

		LayoutTestUtil.assertMasterLayout(
			layout, masterLayoutPageTemplateEntry.getExternalReferenceCode(),
			designLibraryGroup.getExternalReferenceCode(), 0);

		DepotEntry depotEntry = _depotEntryLocalService.getGroupDepotEntry(
			designLibraryGroup.getGroupId());

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			depotEntry.getDepotEntryId(), _group.getGroupId());

		Assert.assertEquals(
			masterLayoutPageTemplateEntry.getPlid(),
			layout.getMasterLayoutPlid());
	}

	private void _testUpdateMasterLayoutPageTemplateEntryWithInvalidMasterLayoutPageTemplateEntryERC()
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				LayoutPageTemplateConstants.
					PARENT_LAYOUT_PAGE_TEMPLATE_COLLECTION_ID_DEFAULT,
				null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT, 0,
				WorkflowConstants.STATUS_DRAFT, _serviceContext);

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		try {
			_layoutLocalService.updateMasterLayoutPageTemplateEntry(
				_group.getGroupId(), layout.isPrivateLayout(),
				layout.getLayoutId(),
				layoutPageTemplateEntry.getExternalReferenceCode(), null);

			Assert.fail();
		}
		catch (MasterLayoutException masterLayoutException) {
			Assert.assertNotNull(masterLayoutException);
		}
	}

	private void _testUpdateTypeSettingsWithScriptEndTag() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try {
			_layoutLocalService.updateTypeSettings(
				layout,
				UnicodePropertiesBuilder.put(
					"javascript", "</script>"
				).buildString());

			Assert.fail();
		}
		catch (LayoutJavaScriptException layoutJavaScriptException) {
			Assert.assertNotNull(layoutJavaScriptException);
		}
	}

	private void _testUpdateTypeSettingsWithScriptStartTag() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try {
			_layoutLocalService.updateTypeSettings(
				layout,
				UnicodePropertiesBuilder.put(
					"javascript", "<script>"
				).buildString());

			Assert.fail();
		}
		catch (LayoutJavaScriptException layoutJavaScriptException) {
			Assert.assertNotNull(layoutJavaScriptException);
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutLocalServiceTest.class);

	@Inject
	private CounterLocalService _counterLocalService;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@Inject
	private FriendlyURLNormalizer _friendlyURLNormalizer;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutLocalService _layoutLocalService;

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

	@Inject
	private StagingLocalService _stagingLocalService;

	@Inject
	private SystemEventLocalService _systemEventLocalService;

}