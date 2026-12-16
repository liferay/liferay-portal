/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.taglib.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.link.constants.AssetLinkConstants;
import com.liferay.asset.link.model.AssetLink;
import com.liferay.asset.link.service.AssetLinkLocalService;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.module.util.BundleUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.servlet.jsp.PageContext;

import java.lang.reflect.Constructor;

import java.util.List;
import java.util.Set;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockPageContext;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class InputAssetLinksDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testGetAssetLinks() throws Exception {
		Group group1 = GroupTestUtil.addGroup();

		User user = UserTestUtil.addUser(group1.getGroupId());

		AssetEntry assetEntry = _addJournalArticleAssetEntry(
			group1.getGroupId(), user.getUserId());

		AssetEntry linkedAssetEntry1 = _addJournalArticleAssetEntry(
			group1.getGroupId(), TestPropsValues.getUserId());

		Group group2 = GroupTestUtil.addGroup();

		AssetEntry linkedAssetEntry2 = _addJournalArticleAssetEntry(
			group2.getGroupId(), TestPropsValues.getUserId());

		_assetLinkLocalService.updateLinks(
			TestPropsValues.getUserId(), assetEntry.getEntryId(),
			new long[] {
				linkedAssetEntry1.getEntryId(), linkedAssetEntry2.getEntryId()
			},
			AssetLinkConstants.TYPE_RELATED);

		UserTestUtil.setUser(user);

		String title1 = linkedAssetEntry1.getTitle(LocaleUtil.US);

		Set<String> titles = SetUtil.fromArray(
			LanguageUtil.get(LocaleUtil.US, "restricted-content"), title1);

		Assert.assertEquals(
			titles, _getAssetLinkEntryTitles(assetEntry, StringPool.BLANK));
		Assert.assertEquals(
			titles,
			_getAssetLinkEntryTitles(
				assetEntry,
				StringUtil.merge(
					new long[] {
						linkedAssetEntry1.getEntryId(),
						linkedAssetEntry2.getEntryId()
					})));

		_userLocalService.addGroupUser(group2.getGroupId(), user.getUserId());

		UserTestUtil.setUser(user);

		Assert.assertEquals(
			SetUtil.fromArray(
				title1, linkedAssetEntry2.getTitle(LocaleUtil.US)),
			_getAssetLinkEntryTitles(assetEntry, StringPool.BLANK));

		_groupLocalService.deleteGroup(group1);
		_groupLocalService.deleteGroup(group2);
		_userLocalService.deleteUser(user);
	}

	private AssetEntry _addJournalArticleAssetEntry(long groupId, long userId)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(groupId, userId);

		serviceContext.setAddGuestPermissions(false);

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			groupId, JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			serviceContext);

		return _assetEntryLocalService.getEntry(
			JournalArticle.class.getName(),
			journalArticle.getResourcePrimKey());
	}

	private Set<String> _getAssetLinkEntryTitles(
			AssetEntry assetEntry, String assetLinksSearchContainerPrimaryKeys)
		throws Exception {

		Bundle bundle = FrameworkUtil.getBundle(
			InputAssetLinksDisplayContextTest.class);

		bundle = BundleUtil.getBundle(
			bundle.getBundleContext(), "com.liferay.asset.taglib");

		Class<?> clazz = bundle.loadClass(
			"com.liferay.asset.taglib.internal.display.context." +
				"InputAssetLinksDisplayContext");

		Constructor<?> constructor = clazz.getConstructor(PageContext.class);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_REQUEST,
			new MockLiferayPortletRenderRequest());

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.US);
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setAttribute(
			"liferay-asset:input-asset-links:assetEntryId",
			String.valueOf(assetEntry.getEntryId()));
		mockHttpServletRequest.setParameter(
			"assetLinksSearchContainerPrimaryKeys",
			assetLinksSearchContainerPrimaryKeys);

		Object inputAssetLinksDisplayContext = constructor.newInstance(
			new MockPageContext(null, mockHttpServletRequest));

		List<AssetLink> assetLinks = ReflectionTestUtil.invoke(
			inputAssetLinksDisplayContext, "getAssetLinks", new Class<?>[0]);

		return SetUtil.fromList(
			TransformUtil.transform(
				assetLinks,
				assetLink -> ReflectionTestUtil.invoke(
					inputAssetLinksDisplayContext, "getAssetLinkEntryTitle",
					new Class<?>[] {AssetEntry.class},
					_assetEntryLocalService.getEntry(
						assetLink.getEntryId2()))));
	}

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private AssetLinkLocalService _assetLinkLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private UserLocalService _userLocalService;

}