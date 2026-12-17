/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMTemplateTestUtil;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.model.JournalFeed;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.dao.search.SearchContainer;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.Portlet;
import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;

import java.lang.reflect.Constructor;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class JournalFeedsDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testGetFeedsSearchContainer() throws Exception {
		Group group1 = GroupTestUtil.addGroup();

		JournalFeed journalFeed = _addJournalFeed(group1);

		Group group2 = GroupTestUtil.addGroup();

		_addJournalFeed(group2);

		_testGetFeedsSearchContainer(group1, 0, journalFeed);
		_testGetFeedsSearchContainer(group1, group2.getGroupId(), journalFeed);

		_groupLocalService.deleteGroup(group1);
		_groupLocalService.deleteGroup(group2);
	}

	private JournalFeed _addJournalFeed(Group group) throws Exception {
		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			group.getGroupId(), JournalArticle.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			group.getGroupId(), ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(JournalArticle.class));

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		return JournalTestUtil.addFeed(
			group.getGroupId(), layout.getPlid(), RandomTestUtil.randomString(),
			ddmStructure.getStructureId(), ddmTemplate.getTemplateKey(),
			ddmTemplate.getTemplateKey());
	}

	private void _testGetFeedsSearchContainer(
			Group group, long groupId, JournalFeed journalFeed)
		throws Exception {

		Class<?> clazz = _portlet.getClass();

		ClassLoader classLoader = clazz.getClassLoader();

		Class<?> displayContextClass = classLoader.loadClass(
			"com.liferay.journal.web.internal.display.context." +
				"JournalFeedsDisplayContext");

		Constructor<?> constructor = displayContextClass.getConstructor(
			RenderRequest.class, RenderResponse.class);

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(group.getCompanyId()));
		themeDisplay.setScopeGroupId(group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletRenderRequest.setParameter(
			"groupId", String.valueOf(groupId));

		SearchContainer<JournalFeed> searchContainer =
			ReflectionTestUtil.invoke(
				constructor.newInstance(
					mockLiferayPortletRenderRequest,
					new MockLiferayPortletRenderResponse()),
				"getFeedsSearchContainer", new Class<?>[0]);

		Assert.assertEquals(
			Collections.singletonList(journalFeed),
			searchContainer.getResults());
		Assert.assertEquals(1, searchContainer.getTotal());
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject(
		filter = "component.name=com.liferay.journal.web.internal.portlet.JournalPortlet"
	)
	private Portlet _portlet;

}