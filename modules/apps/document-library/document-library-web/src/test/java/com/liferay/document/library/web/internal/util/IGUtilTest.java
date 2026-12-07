/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.web.internal.util;

import com.liferay.document.library.kernel.util.DL;
import com.liferay.document.library.kernel.util.DLUtil;
import com.liferay.document.library.web.internal.constants.DLWebKeys;
import com.liferay.document.library.web.internal.settings.DLPortletInstanceSettings;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.repository.model.FolderWrapper;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.language.LanguageImpl;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.util.PortalImpl;

import jakarta.servlet.http.HttpServletRequest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Shuyang Zhou
 */
public class IGUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testAddPortletBreadcrumbEntries() throws Exception {
		DLUtil dlUtil = new DLUtil();

		dlUtil.setDL(
			(DL)ProxyUtil.newProxyInstance(
				DL.class.getClassLoader(), new Class<?>[] {DL.class},
				(proxy, method, arguments) -> Collections.emptySet()));

		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(
			new LanguageImpl() {

				@Override
				public Set<Locale> getAvailableLocales() {
					return Collections.emptySet();
				}

			});

		List<String> titles = new ArrayList<>();

		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(
			new PortalImpl() {

				@Override
				public void addPortletBreadcrumbEntry(
					HttpServletRequest httpServletRequest, String title,
					String url) {

					titles.add(title);
				}

			});

		Folder folder1 = _createFolder(Collections.emptyList());

		Folder folder2 = _createFolder(List.of(folder1));

		Folder folder3 = _createFolder(List.of(folder2, folder1));

		Folder folder4 = _createFolder(List.of(folder3, folder2, folder1));

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			DLWebKeys.DOCUMENT_LIBRARY_PORTLET_INSTANCE_SETTINGS,
			new DLPortletInstanceSettings(null) {

				@Override
				public String getRootFolderExternalReferenceCode() {
					return StringPool.BLANK;
				}

			});

		IGUtil.addPortletBreadcrumbEntries(
			folder4, mockHttpServletRequest,
			new MockLiferayPortletRenderResponse());

		Assert.assertEquals(
			List.of(
				folder1.getName(), folder2.getName(), folder3.getName(),
				folder4.getName()),
			titles);
	}

	private Folder _createFolder(List<Folder> ancestorFolders) {
		long folderId = RandomTestUtil.randomLong();
		String name = RandomTestUtil.randomString();

		return new FolderWrapper(null) {

			@Override
			public List<Folder> getAncestors() {
				return ancestorFolders;
			}

			@Override
			public long getFolderId() {
				return folderId;
			}

			@Override
			public String getName() {
				return name;
			}

			@Override
			public long getRepositoryId() {
				return 0;
			}

		};
	}

}