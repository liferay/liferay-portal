/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.web.internal.info.item.renderer.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.journal.constants.JournalArticleConstants;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.provider.LayoutStructureProvider;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class JournalArticleAbstractInfoItemRendererTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo({"LPD-119574", "LPD-119813"})
	public void testRender() throws Exception {
		_group = GroupTestUtil.addGroup();

		String description = RandomTestUtil.randomString();
		String smallImageURL = "\"')><b>" + RandomTestUtil.randomString();

		String html = _getRenderLayoutHTML(
			"&lt;b&gt;" + description, smallImageURL);

		Assert.assertTrue(html.contains("&lt;b&gt;" + description));
		Assert.assertFalse(html.contains("<b>" + description));

		Assert.assertTrue(html.contains(HtmlUtil.escapeCSS(smallImageURL)));
		Assert.assertFalse(html.contains(smallImageURL));

		// Without description

		smallImageURL = "\"')><b>" + RandomTestUtil.randomString();

		html = _getRenderLayoutHTML(StringPool.BLANK, smallImageURL);

		Assert.assertEquals(
			2, StringUtil.count(html, HtmlUtil.escapeCSS(smallImageURL)));
		Assert.assertFalse(html.contains(smallImageURL));
	}

	private String _getRenderLayoutHTML(
			String description, String smallImageURL)
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			JournalArticleConstants.CLASS_NAME_ID_DEFAULT,
			RandomTestUtil.randomString(), description,
			RandomTestUtil.randomString(), LocaleUtil.getSiteDefault(), false,
			true,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		journalArticle.setSmallImage(true);
		journalArticle.setSmallImageSource(
			JournalArticleConstants.SMALL_IMAGE_SOURCE_URL);
		journalArticle.setSmallImageURL(smallImageURL);

		journalArticle = _journalArticleLocalService.updateJournalArticle(
			journalArticle);

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		long segmentsExperienceId =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid());

		ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put(
					"itemSelector",
					JSONUtil.put(
						"className", JournalArticle.class.getName()
					).put(
						"classNameId",
						String.valueOf(
							_portal.getClassNameId(
								JournalArticle.class.getName()))
					).put(
						"classPK",
						String.valueOf(journalArticle.getResourcePrimKey())
					).put(
						"template",
						JSONUtil.put(
							"infoItemRendererKey",
							"com.liferay.journal.web.internal.info.item." +
								"renderer." +
									"JournalArticleAbstractInfoItemRenderer")
					))
			).toString(),
			_fragmentRenderer, draftLayout, null, 0, segmentsExperienceId);

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		return ContentLayoutTestUtil.getRenderLayoutHTML(
			layout, _layoutServiceContextHelper, _layoutStructureProvider,
			segmentsExperienceId);
	}

	@Inject(
		filter = "component.name=com.liferay.fragment.internal.renderer.ContentObjectFragmentRenderer"
	)
	private FragmentRenderer _fragmentRenderer;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private LayoutServiceContextHelper _layoutServiceContextHelper;

	@Inject
	private LayoutStructureProvider _layoutStructureProvider;

	@Inject
	private Portal _portal;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}