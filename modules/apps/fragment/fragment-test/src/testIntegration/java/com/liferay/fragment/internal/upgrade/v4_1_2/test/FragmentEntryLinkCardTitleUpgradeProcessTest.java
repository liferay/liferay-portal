/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.upgrade.v4_1_2.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.test.util.BaseCTUpgradeProcessTestCase;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.dao.orm.EntityCache;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.change.tracking.CTModel;
import com.liferay.portal.kernel.service.change.tracking.CTService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.version.Version;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alvaro Fernandez
 */
@RunWith(Arquillian.class)
public class FragmentEntryLinkCardTitleUpgradeProcessTest
	extends BaseCTUpgradeProcessTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		_draftLayout = layout.fetchDraftLayout();

		_segmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				_draftLayout.getPlid());
	}

	@Test
	@TestInfo("LPD-116302")
	public void testUpgrade() throws Exception {
		FragmentEntryLink cardFragmentEntryLink = _addFragmentEntryLink(
			"<p>Card <u>Title</u> <i><strong>example</strong></i></p>",
			"<p>&lt;b&gt;Tom&lt;/b&gt; &amp; Jerry</p>",
			"BASIC_COMPONENT-card");
		FragmentEntryLink otherFragmentEntryLink = _addFragmentEntryLink(
			"<p>Card <u>Title</u></p>", "<p>Tom &amp; Jerry</p>",
			RandomTestUtil.randomString());

		String plainTextTitle = RandomTestUtil.randomString();

		FragmentEntryLink plainTextCardFragmentEntryLink =
			_addFragmentEntryLink(
				plainTextTitle, "1 &lt; 2", "BASIC_COMPONENT-card");

		runUpgrade();
		runUpgrade();

		JSONObject titleJSONObject = _getTitleJSONObject(cardFragmentEntryLink);

		Assert.assertEquals(
			"Card Title example", titleJSONObject.get("defaultValue"));
		Assert.assertEquals("Card Title example", titleJSONObject.get("en_US"));
		Assert.assertEquals(
			"&lt;b&gt;Tom&lt;/b&gt; &amp; Jerry", titleJSONObject.get("es_ES"));

		JSONObject configJSONObject = titleJSONObject.getJSONObject("config");

		Assert.assertEquals("center", configJSONObject.get("textAlignment"));

		JSONObject plainTextTitleJSONObject = _getTitleJSONObject(
			plainTextCardFragmentEntryLink);

		Assert.assertEquals(
			plainTextTitle, plainTextTitleJSONObject.get("en_US"));
		Assert.assertEquals("1 &lt; 2", plainTextTitleJSONObject.get("es_ES"));

		JSONObject otherTitleJSONObject = _getTitleJSONObject(
			otherFragmentEntryLink);

		Assert.assertEquals(
			"<p>Card <u>Title</u></p>", otherTitleJSONObject.get("en_US"));
		Assert.assertEquals(
			"<p>Tom &amp; Jerry</p>", otherTitleJSONObject.get("es_ES"));
	}

	@Override
	protected CTModel<?> addCTModel() throws Exception {
		return _addFragmentEntryLink(
			"<p>Card <u>Title</u></p>", "<p>Tom &amp; Jerry</p>",
			"BASIC_COMPONENT-card");
	}

	@Override
	protected CTService<?> getCTService() {
		return _fragmentEntryLinkLocalService;
	}

	@Override
	protected void runUpgrade() throws Exception {
		for (UpgradeProcess upgradeProcess :
				UpgradeTestUtil.getUpgradeSteps(
					_upgradeStepRegistrator, new Version(4, 1, 2))) {

			upgradeProcess.upgrade();
		}

		_entityCache.clearCache();
		_multiVMPool.clear();
	}

	@Override
	protected CTModel<?> updateCTModel(CTModel<?> ctModel) throws Exception {
		FragmentEntryLink fragmentEntryLink = (FragmentEntryLink)ctModel;

		return _fragmentEntryLinkLocalService.updateFragmentEntryLink(
			TestPropsValues.getUserId(),
			fragmentEntryLink.getFragmentEntryLinkId(),
			_getEditableValues(
				"<p>Other <b>title</b></p>", "<p>Otro <b>titulo</b></p>"),
			true);
	}

	private FragmentEntryLink _addFragmentEntryLink(
			String enTitle, String esTitle, String rendererKey)
		throws Exception {

		return ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			_getEditableValues(enTitle, esTitle), StringPool.BLANK,
			StringPool.BLANK, null, null, StringPool.BLANK, StringPool.BLANK,
			_draftLayout, rendererKey, _segmentsExperienceId,
			FragmentConstants.TYPE_COMPONENT);
	}

	private String _getEditableValues(String enTitle, String esTitle) {
		return JSONUtil.put(
			FragmentEntryProcessorConstants.
				KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
			JSONUtil.put(
				"02-title",
				JSONUtil.put(
					"config", JSONUtil.put("textAlignment", "center")
				).put(
					"defaultValue", "Card Title example"
				).put(
					"en_US", enTitle
				).put(
					"es_ES", esTitle
				))
		).toString();
	}

	private JSONObject _getTitleJSONObject(FragmentEntryLink fragmentEntryLink)
		throws Exception {

		fragmentEntryLink = _fragmentEntryLinkLocalService.getFragmentEntryLink(
			fragmentEntryLink.getFragmentEntryLinkId());

		JSONObject editableValuesJSONObject =
			fragmentEntryLink.getEditableValuesJSONObject();

		JSONObject editableFragmentEntryProcessorJSONObject =
			editableValuesJSONObject.getJSONObject(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR);

		return editableFragmentEntryProcessorJSONObject.getJSONObject(
			"02-title");
	}

	private Layout _draftLayout;

	@Inject
	private EntityCache _entityCache;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private MultiVMPool _multiVMPool;

	private long _segmentsExperienceId;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject(
		filter = "(&(component.name=com.liferay.fragment.internal.upgrade.registry.FragmentServiceUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}