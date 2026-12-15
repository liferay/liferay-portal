/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.model.DDMTemplateConstants;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalService;
import com.liferay.dynamic.data.mapping.test.util.DDMTemplateTestUtil;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCPortlet;
import com.liferay.portal.kernel.portlet.bridges.mvc.constants.MVCRenderConstants;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.template.TemplateConstants;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.TimeZoneUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portlet.test.MockLiferayPortletContext;

import jakarta.portlet.Portlet;
import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;

import java.lang.reflect.Constructor;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class JournalPreviewArticleContentTemplateDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_article = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);
		_layout = LayoutTestUtil.addTypePortletLayout(_group.getGroupId());

		_otherGroup = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_otherGroup.getGroupId(), TestPropsValues.getUserId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		_otherGroupArticle = JournalTestUtil.addArticle(
			_otherGroup.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, serviceContext);

		DDMStructure ddmStructure = _otherGroupArticle.getDDMStructure();

		_otherGroupDDMTemplate = _ddmTemplateLocalService.addTemplate(
			null, TestPropsValues.getUserId(), _otherGroup.getGroupId(),
			PortalUtil.getClassNameId(DDMStructure.class),
			ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(JournalArticle.class),
			RandomTestUtil.randomLocaleStringMap(), null,
			DDMTemplateConstants.TEMPLATE_TYPE_DISPLAY, null,
			TemplateConstants.LANG_TYPE_FTL,
			DDMTemplateTestUtil.getSampleTemplateFTL(), serviceContext);

		_user = UserTestUtil.addUser(_group.getGroupId());
	}

	@Test
	@TestInfo("LPD-121050")
	public void testGetArticleDisplay() throws Exception {
		Assert.assertNotNull(
			ReflectionTestUtil.invoke(
				_getJournalPreviewArticleContentTemplateDisplayContext(
					_article, 0),
				"getArticleDisplay", new Class<?>[0]));
		Assert.assertNull(
			ReflectionTestUtil.invoke(
				_getJournalPreviewArticleContentTemplateDisplayContext(
					_otherGroupArticle, 0),
				"getArticleDisplay", new Class<?>[0]));
	}

	@Test
	@TestInfo("LPD-121050")
	public void testGetDDMTemplateJSON() throws Exception {
		DDMStructure ddmStructure = _article.getDDMStructure();

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(JournalArticle.class));

		Assert.assertNotNull(
			ReflectionTestUtil.invoke(
				_getJournalPreviewArticleContentTemplateDisplayContext(
					_article, ddmTemplate.getTemplateId()),
				"getDDMTemplateJSON", new Class<?>[0]));

		Assert.assertNull(
			ReflectionTestUtil.invoke(
				_getJournalPreviewArticleContentTemplateDisplayContext(
					_article, _otherGroupDDMTemplate.getTemplateId()),
				"getDDMTemplateJSON", new Class<?>[0]));
	}

	@Test
	@TestInfo("LPD-121050")
	public void testGetDDMTemplates() throws Exception {
		List<DDMTemplate> ddmTemplates = ReflectionTestUtil.invoke(
			_getJournalPreviewArticleContentTemplateDisplayContext(
				_otherGroupArticle, 0),
			"getDDMTemplates", new Class<?>[0]);

		Assert.assertFalse(ddmTemplates.contains(_otherGroupDDMTemplate));
	}

	private Object _getJournalPreviewArticleContentTemplateDisplayContext(
			JournalArticle article, long ddmTemplateId)
		throws Exception {

		MVCPortlet mvcPortlet = (MVCPortlet)_portlet;

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		String path = "/preview_article_content_template.jsp";

		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX + path,
			new MockLiferayPortletContext(path));

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group.getCompanyId()));
		themeDisplay.setLayout(_layout);
		themeDisplay.setLayoutSet(_layout.getLayoutSet());
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(_user));
		themeDisplay.setRealUser(_user);
		themeDisplay.setRequest(
			mockLiferayPortletRenderRequest.getHttpServletRequest());
		themeDisplay.setResponse(new MockHttpServletResponse());
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setTimeZone(TimeZoneUtil.getDefault());
		themeDisplay.setUser(_user);

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletRenderRequest.setParameter(
			"articleId", article.getArticleId());
		mockLiferayPortletRenderRequest.setParameter(
			"ddmTemplateId", String.valueOf(ddmTemplateId));
		mockLiferayPortletRenderRequest.setParameter(
			"groupId", String.valueOf(article.getGroupId()));
		mockLiferayPortletRenderRequest.setParameter("mvcPath", path);
		mockLiferayPortletRenderRequest.setParameter(
			"version", String.valueOf(article.getVersion()));

		MockLiferayPortletRenderResponse mockLiferayPortletRenderResponse =
			new MockLiferayPortletRenderResponse();

		mvcPortlet.render(
			mockLiferayPortletRenderRequest, mockLiferayPortletRenderResponse);

		Class<?> clazz = _portlet.getClass();

		ClassLoader classLoader = clazz.getClassLoader();

		Class<?> displayContextClass = classLoader.loadClass(
			"com.liferay.journal.web.internal.display.context." +
				"JournalPreviewArticleContentTemplateDisplayContext");

		Constructor<?> constructor = displayContextClass.getConstructor(
			RenderRequest.class, RenderResponse.class);

		return constructor.newInstance(
			mockLiferayPortletRenderRequest, mockLiferayPortletRenderResponse);
	}

	private JournalArticle _article;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DDMTemplateLocalService _ddmTemplateLocalService;

	@DeleteAfterTestRun
	private Group _group;

	private Layout _layout;

	@DeleteAfterTestRun
	private Group _otherGroup;

	private JournalArticle _otherGroupArticle;
	private DDMTemplate _otherGroupDDMTemplate;

	@Inject(
		filter = "component.name=com.liferay.journal.web.internal.portlet.JournalPortlet"
	)
	private Portlet _portlet;

	@DeleteAfterTestRun
	private User _user;

}