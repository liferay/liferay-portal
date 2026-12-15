/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.knowledge.base.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.knowledge.base.constants.KBFolderConstants;
import com.liferay.knowledge.base.constants.KBPortletKeys;
import com.liferay.knowledge.base.model.KBArticle;
import com.liferay.knowledge.base.service.KBArticleLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.LiferayWindowState;
import com.liferay.portal.kernel.portlet.PortletURLFactory;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.osgi.web.portlet.container.test.util.PortletContainerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.Portlet;
import jakarta.portlet.PortletRequest;
import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class DisplayPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo("LPD-119284")
	public void testDoRender() throws Exception {
		Group group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		KBArticle kbArticle = _kbArticleLocalService.addKBArticle(
			null, TestPropsValues.getUserId(),
			_classNameLocalService.getClassNameId(
				KBFolderConstants.getClassName()),
			KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			StringPool.BLANK, RandomTestUtil.nextDate(), null, null, null,
			serviceContext);

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_testDoRender(
				"/admin/edit_kb_article.jsp", kbArticle.getResourcePrimKey());
			_testDoRender(
				"/admin/kb_history.jsp", kbArticle.getResourcePrimKey());
			_testDoRender(
				"/display/print_kb_article.jsp",
				kbArticle.getResourcePrimKey());
		}

		_groupLocalService.deleteGroup(group);
	}

	@Test
	@TestInfo("LPD-119846")
	public void testRenderSocialBookmarksDisplayStyle() throws Exception {
		String displayStyle = "<b>" + RandomTestUtil.randomString() + "</b>";

		Group group = GroupTestUtil.addGroup();

		KBArticle kbArticle = _kbArticleLocalService.addKBArticle(
			null, TestPropsValues.getUserId(),
			_classNameLocalService.getClassNameId(
				KBFolderConstants.getClassName()),
			KBFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			StringPool.BLANK, RandomTestUtil.nextDate(), null, null, null,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		LayoutTestUtil.addPortletToLayout(
			TestPropsValues.getUserId(), layout,
			KBPortletKeys.KNOWLEDGE_BASE_DISPLAY, "column-1",
			HashMapBuilder.put(
				"resourceClassNameId",
				new String[] {
					String.valueOf(
						_classNameLocalService.getClassNameId(
							KBArticle.class.getName()))
				}
			).put(
				"resourcePrimKey",
				new String[] {String.valueOf(kbArticle.getResourcePrimKey())}
			).put(
				"socialBookmarksDisplayStyle", new String[] {displayStyle}
			).build());

		PortletContainerTestUtil.Response response =
			PortletContainerTestUtil.request(
				PortletURLBuilder.create(
					_portletURLFactory.create(
						PortletContainerTestUtil.getHttpServletRequest(
							group, layout),
						KBPortletKeys.KNOWLEDGE_BASE_DISPLAY, layout.getPlid(),
						PortletRequest.RENDER_PHASE)
				).setWindowState(
					LiferayWindowState.EXCLUSIVE
				).buildString());

		String body = response.getBody();

		Assert.assertEquals(body, 200, response.getCode());
		Assert.assertTrue(
			body.contains(HtmlUtil.escapeAttribute(displayStyle)));
		Assert.assertFalse(body.contains(displayStyle));

		_groupLocalService.deleteGroup(group);
	}

	private void _testDoRender(String mvcPath, long resourcePrimKey)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setParameter("mvcPath", mvcPath);
		mockLiferayPortletRenderRequest.setParameter(
			"resourcePrimKey", String.valueOf(resourcePrimKey));

		ReflectionTestUtil.invoke(
			_portlet, "doRender",
			new Class<?>[] {RenderRequest.class, RenderResponse.class},
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		Assert.assertTrue(
			SessionErrors.contains(
				mockLiferayPortletRenderRequest,
				PrincipalException.getNestedClasses()));
	}

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private KBArticleLocalService _kbArticleLocalService;

	@Inject(
		filter = "jakarta.portlet.name=" + KBPortletKeys.KNOWLEDGE_BASE_DISPLAY
	)
	private Portlet _portlet;

	@Inject
	private PortletURLFactory _portletURLFactory;

}