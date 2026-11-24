/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.content.marketing.platform.web.internal.upgrade.v2_2_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.content.marketing.platform.test.util.CMPTestUtil;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.layout.provider.LayoutStructureProvider;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.util.constants.LayoutDataItemTypeConstants;
import com.liferay.layout.util.structure.FragmentStyledLayoutStructureItem;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import java.util.Arrays;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Larissa Ribeiro
 */
@RunWith(Arquillian.class)
public class CMPTaskDisplayPageTemplateUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		Group group = CMPTestUtil.getOrAddGroup(
			CMPTaskDisplayPageTemplateUpgradeProcessTest.class);

		ObjectDefinition cmpTaskObjectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMP_TASK", TestPropsValues.getCompanyId());

		_layoutPageTemplateEntry1 =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				group.getGroupId(),
				PortalUtil.getClassNameId(
					cmpTaskObjectDefinition.getClassName()),
				null, false, WorkflowConstants.STATUS_APPROVED);
		_layoutPageTemplateEntry2 =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				group.getGroupId(),
				PortalUtil.getClassNameId(
					cmpTaskObjectDefinition.getClassName()),
				null, false, WorkflowConstants.STATUS_APPROVED);
	}

	@Test
	public void testUpgrade() throws Exception {
		Layout layout1 = _layoutLocalService.getLayout(
			_layoutPageTemplateEntry1.getPlid());
		Layout layout2 = _layoutLocalService.getLayout(
			_layoutPageTemplateEntry2.getPlid());

		_testUpgrade(layout1, layout2);
		_testUpgrade(layout1.fetchDraftLayout(), layout2.fetchDraftLayout());
	}

	private void _addFragmentEntryLink(
			String editableValues, Layout layout, String parentItemId,
			int position, String rendererKey, int type)
		throws Exception {

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			editableValues, StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, layout, rendererKey, type, parentItemId, position,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()));
	}

	private void _assertCSSClasses(
		Layout layout, String rendererKey, String... expectedCSSClasses) {

		Set<String> actualCSSClasses = null;
		LayoutStructure layoutStructure = _getLayoutStructure(layout);

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
					layout.getGroupId(), layout.getPlid())) {

			if (!rendererKey.equals(fragmentEntryLink.getRendererKey())) {
				continue;
			}

			FragmentStyledLayoutStructureItem
				fragmentStyledLayoutStructureItem =
					(FragmentStyledLayoutStructureItem)
						layoutStructure.
							getLayoutStructureItemByFragmentEntryLinkId(
								fragmentEntryLink.getFragmentEntryLinkId());

			actualCSSClasses =
				fragmentStyledLayoutStructureItem.getCssClasses();

			break;
		}

		Assert.assertEquals(
			SetUtil.fromArray(expectedCSSClasses), actualCSSClasses);
	}

	private void _assertRendererKeys(
		String itemId, Layout layout, String... expectedRendererKeys) {

		LayoutStructure layoutStructure = _getLayoutStructure(layout);

		if (itemId == null) {
			itemId = layoutStructure.getMainItemId();
		}

		LayoutStructureItem parentLayoutStructureItem =
			layoutStructure.getLayoutStructureItem(itemId);

		Assert.assertEquals(
			Arrays.asList(expectedRendererKeys),
			TransformUtil.transform(
				parentLayoutStructureItem.getChildrenItemIds(),
				childItemId -> {
					LayoutStructureItem layoutStructureItem =
						layoutStructure.getLayoutStructureItem(childItemId);

					if (!(layoutStructureItem instanceof
							FragmentStyledLayoutStructureItem)) {

						return layoutStructureItem.getItemType();
					}

					FragmentStyledLayoutStructureItem
						fragmentStyledLayoutStructureItem =
							(FragmentStyledLayoutStructureItem)
								layoutStructureItem;

					FragmentEntryLink fragmentEntryLink =
						_fragmentEntryLinkLocalService.getFragmentEntryLink(
							fragmentStyledLayoutStructureItem.
								getFragmentEntryLinkId());

					return fragmentEntryLink.getRendererKey();
				}));
	}

	private LayoutStructure _getLayoutStructure(Layout layout) {
		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					layout.getGroupId(), layout.getPlid());

		return LayoutStructure.of(
			layoutPageTemplateStructure.getData(
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid())));
	}

	private void _testUpgrade(Layout layout1, Layout layout2) throws Exception {
		JSONObject jsonObject = ContentLayoutTestUtil.addItemToLayout(
			"{}", LayoutDataItemTypeConstants.TYPE_CONTAINER, layout1,
			_layoutStructureProvider,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout1.getPlid()));

		String containerItemId = jsonObject.getString("addedItemId");

		String dateInputRendererKey = "INPUTS-date-input";

		_addFragmentEntryLink(
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put("inputFieldId", "ObjectField_dueDate")
			).toString(),
			layout1, containerItemId, 0, dateInputRendererKey,
			FragmentConstants.TYPE_INPUT);
		_addFragmentEntryLink(
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put("inputFieldId", RandomTestUtil.randomString())
			).toString(),
			layout1, containerItemId, 1, dateInputRendererKey,
			FragmentConstants.TYPE_INPUT);

		String headingRendererKey = "BASIC_COMPONENT-heading";

		_addFragmentEntryLink(
			StringPool.BLANK, layout2, null, 0, headingRendererKey,
			FragmentConstants.TYPE_COMPONENT);

		String viewRelatedAssetsRendererKey =
			"com.liferay.site.cms.site.initializer.internal.fragment." +
				"renderer.ViewRelatedAssetsJSPSectionFragmentRenderer";

		_addFragmentEntryLink(
			StringPool.BLANK, layout1, null, 1, viewRelatedAssetsRendererKey,
			FragmentConstants.TYPE_COMPONENT);
		_addFragmentEntryLink(
			StringPool.BLANK, layout2, null, 0, viewRelatedAssetsRendererKey,
			FragmentConstants.TYPE_COMPONENT);

		String viewTaskInfoSummaryRendererKey =
			"com.liferay.content.marketing.platform.web.internal.fragment." +
				"renderer.ViewTaskInfoSummaryJSPSectionFragmentRenderer";

		_addFragmentEntryLink(
			StringPool.BLANK, layout2, null, 0, viewTaskInfoSummaryRendererKey,
			FragmentConstants.TYPE_COMPONENT);

		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.content.marketing.platform.web.internal.upgrade." +
				"v2_2_0.CMPTaskDisplayPageTemplateUpgradeProcess");

		upgradeProcess.upgrade();

		String viewSubtasksRendererKey =
			"com.liferay.content.marketing.platform.web.internal.fragment." +
				"renderer.ViewSubtasksJSPSectionFragmentRenderer";

		_assertCSSClasses(layout2, viewSubtasksRendererKey, "px-4");

		_assertRendererKeys(
			containerItemId, layout1, dateInputRendererKey,
			"com.liferay.content.marketing.platform.web.internal.fragment." +
				"renderer.DueDateAlertComponentSectionFragmentRenderer",
			dateInputRendererKey);
		_assertRendererKeys(
			null, layout1, LayoutDataItemTypeConstants.TYPE_CONTAINER,
			viewRelatedAssetsRendererKey);
		_assertRendererKeys(
			null, layout2, viewTaskInfoSummaryRendererKey,
			viewRelatedAssetsRendererKey, viewSubtasksRendererKey,
			headingRendererKey);
	}

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@DeleteAfterTestRun
	private LayoutPageTemplateEntry _layoutPageTemplateEntry1;

	@DeleteAfterTestRun
	private LayoutPageTemplateEntry _layoutPageTemplateEntry2;

	@Inject
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Inject
	private LayoutStructureProvider _layoutStructureProvider;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject(
		filter = "component.name=com.liferay.content.marketing.platform.web.internal.upgrade.registry.CMPSiteInitializerUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}