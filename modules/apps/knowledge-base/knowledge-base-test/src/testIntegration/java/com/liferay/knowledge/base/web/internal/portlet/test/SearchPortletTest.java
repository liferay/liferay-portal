/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.knowledge.base.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.knowledge.base.constants.KBFolderConstants;
import com.liferay.knowledge.base.constants.KBPortletKeys;
import com.liferay.knowledge.base.service.KBArticleLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.PortletURLFactory;
import com.liferay.portal.kernel.portlet.url.builder.PortletURLBuilder;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.osgi.web.portlet.container.test.util.PortletContainerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.PortletRequest;

import java.util.Date;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Saurasish Basak
 */
@RunWith(Arquillian.class)
public class SearchPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo({"LPD-119841", "LPD-119893", "LPD-121177"})
	public void testDoRender() throws Exception {
		_group = GroupTestUtil.addGroup();

		_user = UserTestUtil.addUser(
			RandomTestUtil.randomString(), LocaleUtil.getDefault(),
			"<img src=" + RandomTestUtil.randomString() + ">",
			RandomTestUtil.randomString(), new long[] {_group.getGroupId()});

		String tagName = RandomTestUtil.randomString();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), _user.getUserId());

		serviceContext.setAssetTagNames(new String[] {tagName});

		String title = "<img src=" + RandomTestUtil.randomString() + ">";

		_kbArticleLocalService.addKBArticle(
			null, _user.getUserId(),
			_classNameLocalService.getClassNameId(
				KBFolderConstants.getClassName()),
			KBFolderConstants.DEFAULT_PARENT_FOLDER_ID, title,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), null, StringPool.BLANK, new Date(),
			null, null, null, serviceContext);

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		LayoutTestUtil.addPortletToLayout(
			TestPropsValues.getUserId(), layout,
			KBPortletKeys.KNOWLEDGE_BASE_SEARCH, "column-1", null);

		String body = _getBody(layout, "tag", tagName);

		Assert.assertFalse(body.contains(_user.getFirstName()));
		Assert.assertTrue(body.contains(HtmlUtil.escape(_user.getFullName())));
		Assert.assertFalse(body.contains(title));
		Assert.assertTrue(body.contains(HtmlUtil.escape(title)));

		_testDoRenderWithAssetCategory(false, layout);
		_testDoRenderWithAssetCategory(true, layout);
	}

	private String _getBody(
			Layout layout, String parameterName, String parameterValue)
		throws Exception {

		PortletContainerTestUtil.Response response =
			PortletContainerTestUtil.request(
				PortletURLBuilder.create(
					_portletURLFactory.create(
						PortletContainerTestUtil.getHttpServletRequest(
							_group, layout),
						KBPortletKeys.KNOWLEDGE_BASE_SEARCH, layout.getPlid(),
						PortletRequest.RENDER_PHASE)
				).setParameter(
					parameterName, parameterValue
				).buildString());

		return response.getBody();
	}

	private void _testDoRenderWithAssetCategory(
			boolean addGuestPermissions, Layout layout)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAddGuestPermissions(addGuestPermissions);

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), _group.getGroupId(),
				RandomTestUtil.randomString(), serviceContext);

		AssetCategory assetCategory = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), _group.getGroupId(),
			RandomTestUtil.randomString(), assetVocabulary.getVocabularyId(),
			serviceContext);

		String body = _getBody(
			layout, "categoryId",
			String.valueOf(assetCategory.getCategoryId()));

		Assert.assertTrue(body.contains("kb-search-header"));
		Assert.assertEquals(
			addGuestPermissions,
			body.contains(assetCategory.getTitle(LocaleUtil.getDefault())));
		Assert.assertEquals(
			addGuestPermissions,
			body.contains(assetVocabulary.getTitle(LocaleUtil.getDefault())));
	}

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private KBArticleLocalService _kbArticleLocalService;

	@Inject
	private PortletURLFactory _portletURLFactory;

	@DeleteAfterTestRun
	private User _user;

}