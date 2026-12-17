/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.content.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.provider.LayoutStructureProvider;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.LiferayWindowState;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.PortletURLFactory;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.osgi.web.portlet.container.test.util.PortletContainerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.portlet.PortletPreferences;
import jakarta.portlet.PortletRequest;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class JournalContentPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	@After
	public void tearDown() {
		ServiceContextThreadLocal.popServiceContext();
	}

	@Test
	@TestInfo({"LPD-118214", "LPD-121215"})
	public void testRender() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		String externalReferenceCode =
			"<b>" + RandomTestUtil.randomString() + "</b>";

		journalArticle.setExternalReferenceCode(externalReferenceCode);

		journalArticle = _journalArticleLocalService.updateJournalArticle(
			journalArticle);

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		JSONObject addPortletToLayoutJSONObject =
			ContentLayoutTestUtil.addPortletToLayout(
				draftLayout, JournalContentPortletKeys.JOURNAL_CONTENT);

		JSONObject fragmentEntryLinkJSONObject =
			addPortletToLayoutJSONObject.getJSONObject("fragmentEntryLink");

		JSONObject editableValuesJSONObject =
			fragmentEntryLinkJSONObject.getJSONObject("editableValues");

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(
				draftLayout,
				PortletIdCodec.encode(
					editableValuesJSONObject.getString("portletId"),
					editableValuesJSONObject.getString("instanceId")));

		portletPreferences.setValue("articleId", journalArticle.getArticleId());
		portletPreferences.setValue(
			"groupId", String.valueOf(_group.getGroupId()));

		portletPreferences.store();

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		String html = ContentLayoutTestUtil.getRenderLayoutHTML(
			layout, _layoutServiceContextHelper, _layoutStructureProvider,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()));

		Assert.assertTrue(
			html.contains(
				"data-analytics-external-reference-code=\"" +
					HtmlUtil.escapeAttribute(externalReferenceCode) + "\""));
		Assert.assertFalse(html.contains(externalReferenceCode));

		_testRenderJournalResources();
	}

	private void _testRenderJournalResources() throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String portletId = LayoutTestUtil.addPortletToLayout(
			layout, JournalContentPortletKeys.JOURNAL_CONTENT,
			HashMapBuilder.put(
				"articleId", new String[] {journalArticle.getArticleId()}
			).put(
				"groupId", new String[] {String.valueOf(_group.getGroupId())}
			).build());

		String refererPortletName =
			"<b>" + RandomTestUtil.randomString() + "</b>";

		PortletContainerTestUtil.Response response =
			PortletContainerTestUtil.request(
				PortletURLBuilder.create(
					_portletURLFactory.create(
						PortletContainerTestUtil.getHttpServletRequest(
							_group, layout),
						portletId, layout.getPlid(),
						PortletRequest.RENDER_PHASE)
				).setMVCPath(
					"/journal_resources.jsp"
				).setParameter(
					"refererPortletName", refererPortletName
				).setWindowState(
					LiferayWindowState.EXCLUSIVE
				).buildString());

		Assert.assertEquals(200, response.getCode());

		String body = response.getBody();

		Assert.assertTrue(
			body.contains(
				"id=\"" + HtmlUtil.escapeAttribute(refererPortletName) +
					"customDDMTemplateContainer\""));
		Assert.assertTrue(
			body.contains(
				"id=\"" + HtmlUtil.escapeAttribute(refererPortletName) +
					"ddmTemplateKey\""));
		Assert.assertFalse(body.contains(refererPortletName));
	}

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private LayoutServiceContextHelper _layoutServiceContextHelper;

	@Inject
	private LayoutStructureProvider _layoutStructureProvider;

	@Inject
	private PortletURLFactory _portletURLFactory;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}