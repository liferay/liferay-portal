/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.content.marketing.platform.web.internal.upgrade.v2_1_1.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.dao.orm.EntityCache;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Nícolas Moura
 */
@RunWith(Arquillian.class)
public class CMPFragmentEntryLinkRendererKeyUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testUpgrade() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		_testUpgrade(layout);
		_testUpgrade(layout.fetchDraftLayout());
	}

	private FragmentEntryLink _addFragmentEntryLink(
			String editableValues, Layout layout, String rendererKey, int type)
		throws Exception {

		return _fragmentEntryLinkLocalService.addFragmentEntryLink(
			null, TestPropsValues.getUserId(), _group.getGroupId(), null, null,
			null, 0, layout.getPlid(), StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, editableValues,
			StringPool.BLANK, 0, rendererKey, type,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	private void _testUpgrade(Layout layout) throws Exception {
		JSONObject jsonObject = JSONUtil.put(
			FragmentEntryProcessorConstants.
				KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
			JSONUtil.put("inputFieldId", RandomTestUtil.randomString()));

		FragmentEntryLink fragmentEntryLink1 = _addFragmentEntryLink(
			jsonObject.toString(), layout,
			"com.liferay.site.cmp.site.initializer.internal.fragment." +
				"renderer.DateInputComponentSectionFragmentRenderer",
			FragmentConstants.TYPE_INPUT);

		FragmentEntryLink fragmentEntryLink2 = _addFragmentEntryLink(
			StringPool.BLANK, layout,
			"com.liferay.site.cmp.site.initializer.internal.fragment." +
				"renderer.ViewTaskInfoSummaryJSPSectionFragmentRenderer",
			FragmentConstants.TYPE_COMPONENT);

		String rendererKey =
			"com.liferay.site.cms.site.initializer.internal.fragment." +
				"renderer.ViewRelatedAssetsJSPSectionFragmentRenderer";

		FragmentEntryLink fragmentEntryLink3 = _addFragmentEntryLink(
			StringPool.BLANK, layout, rendererKey,
			FragmentConstants.TYPE_COMPONENT);

		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.content.marketing.platform.web.internal.upgrade." +
				"v2_1_1.CMPFragmentEntryLinkRendererKeyUpgradeProcess");

		upgradeProcess.upgrade();

		_entityCache.clearCache();
		_multiVMPool.clear();

		fragmentEntryLink1 =
			_fragmentEntryLinkLocalService.getFragmentEntryLink(
				fragmentEntryLink1.getFragmentEntryLinkId());

		Assert.assertEquals(
			jsonObject.toString(), fragmentEntryLink1.getEditableValues());
		Assert.assertEquals(
			"INPUTS-date-input", fragmentEntryLink1.getRendererKey());

		fragmentEntryLink2 =
			_fragmentEntryLinkLocalService.getFragmentEntryLink(
				fragmentEntryLink2.getFragmentEntryLinkId());

		Assert.assertEquals(
			"com.liferay.content.marketing.platform.web.internal.fragment." +
				"renderer.ViewTaskInfoSummaryJSPSectionFragmentRenderer",
			fragmentEntryLink2.getRendererKey());

		fragmentEntryLink3 =
			_fragmentEntryLinkLocalService.getFragmentEntryLink(
				fragmentEntryLink3.getFragmentEntryLinkId());

		Assert.assertEquals(rendererKey, fragmentEntryLink3.getRendererKey());
	}

	@Inject
	private EntityCache _entityCache;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private MultiVMPool _multiVMPool;

	@Inject(
		filter = "component.name=com.liferay.content.marketing.platform.web.internal.upgrade.registry.CMPSiteInitializerUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}