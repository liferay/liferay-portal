/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.knowledge.base.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.knowledge.base.constants.KBFolderConstants;
import com.liferay.knowledge.base.constants.KBPortletKeys;
import com.liferay.knowledge.base.exception.NoSuchArticleException;
import com.liferay.knowledge.base.model.KBArticle;
import com.liferay.knowledge.base.model.KBFolder;
import com.liferay.knowledge.base.service.KBArticleLocalService;
import com.liferay.knowledge.base.test.util.KBTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.Portlet;
import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Luis Ortiz
 */
@RunWith(Arquillian.class)
public class SectionPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo("LPD-120962")
	public void testDoRender() throws Exception {
		_group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		KBArticle approvedKBArticle = _addKBArticle(
			KBFolderConstants.DEFAULT_PARENT_FOLDER_ID, serviceContext);

		KBFolder kbFolder = KBTestUtil.addKBFolder(_group.getGroupId());

		KBArticle approvedKBFolderKBArticle = _addKBArticle(
			kbFolder.getKbFolderId(), serviceContext);

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		KBArticle pendingKBArticle = _addKBArticle(
			KBFolderConstants.DEFAULT_PARENT_FOLDER_ID, serviceContext);

		pendingKBArticle = _kbArticleLocalService.updateStatus(
			TestPropsValues.getUserId(), pendingKBArticle.getResourcePrimKey(),
			WorkflowConstants.STATUS_PENDING, serviceContext);

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);
		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_PUBLISH);

		KBArticle restrictedKBArticle = _addKBArticle(
			KBFolderConstants.DEFAULT_PARENT_FOLDER_ID, serviceContext);

		KBArticle restrictedKBFolderKBArticle = _addKBArticle(
			kbFolder.getKbFolderId(), serviceContext);

		_user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

			MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
				_render(null, layout, approvedKBArticle.getUrlTitle());

			Assert.assertEquals(
				approvedKBArticle,
				mockLiferayPortletRenderRequest.getAttribute(
					"KNOWLEDGE_BASE_KB_ARTICLE"));
			Assert.assertTrue(
				SessionErrors.isEmpty(mockLiferayPortletRenderRequest));

			mockLiferayPortletRenderRequest = _render(
				kbFolder.getUrlTitle(), layout,
				approvedKBFolderKBArticle.getUrlTitle());

			Assert.assertEquals(
				approvedKBFolderKBArticle,
				mockLiferayPortletRenderRequest.getAttribute(
					"KNOWLEDGE_BASE_KB_ARTICLE"));
			Assert.assertTrue(
				SessionErrors.isEmpty(mockLiferayPortletRenderRequest));

			mockLiferayPortletRenderRequest = _render(
				null, layout, pendingKBArticle.getUrlTitle());

			Assert.assertNull(
				mockLiferayPortletRenderRequest.getAttribute(
					"KNOWLEDGE_BASE_KB_ARTICLE"));
			Assert.assertTrue(
				SessionErrors.contains(
					mockLiferayPortletRenderRequest,
					NoSuchArticleException.class.getName()));

			mockLiferayPortletRenderRequest = _render(
				null, layout, restrictedKBArticle.getUrlTitle());

			Assert.assertNull(
				mockLiferayPortletRenderRequest.getAttribute(
					"KNOWLEDGE_BASE_KB_ARTICLE"));
			Assert.assertTrue(
				SessionErrors.contains(
					mockLiferayPortletRenderRequest,
					PrincipalException.getNestedClasses()));

			mockLiferayPortletRenderRequest = _render(
				kbFolder.getUrlTitle(), layout,
				restrictedKBFolderKBArticle.getUrlTitle());

			Assert.assertNull(
				mockLiferayPortletRenderRequest.getAttribute(
					"KNOWLEDGE_BASE_KB_ARTICLE"));
			Assert.assertTrue(
				SessionErrors.contains(
					mockLiferayPortletRenderRequest,
					PrincipalException.getNestedClasses()));
		}
	}

	private KBArticle _addKBArticle(
			long parentResourcePrimKey, ServiceContext serviceContext)
		throws Exception {

		return _kbArticleLocalService.addKBArticle(
			null, TestPropsValues.getUserId(),
			_classNameLocalService.getClassNameId(
				KBFolderConstants.getClassName()),
			parentResourcePrimKey, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), null, StringPool.BLANK,
			RandomTestUtil.nextDate(), null, null, null, serviceContext);
	}

	private MockLiferayPortletRenderRequest _render(
			String kbFolderURLTitle, Layout layout, String urlTitle)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.LAYOUT, layout);

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest(mockHttpServletRequest);

		if (kbFolderURLTitle != null) {
			mockLiferayPortletRenderRequest.setParameter(
				"kbFolderUrlTitle", kbFolderURLTitle);
		}

		mockLiferayPortletRenderRequest.setParameter("urlTitle", urlTitle);

		ReflectionTestUtil.invoke(
			_portlet, "doRender",
			new Class<?>[] {RenderRequest.class, RenderResponse.class},
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return mockLiferayPortletRenderRequest;
	}

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private KBArticleLocalService _kbArticleLocalService;

	@Inject(
		filter = "jakarta.portlet.name=" + KBPortletKeys.KNOWLEDGE_BASE_SECTION
	)
	private Portlet _portlet;

	@DeleteAfterTestRun
	private User _user;

}