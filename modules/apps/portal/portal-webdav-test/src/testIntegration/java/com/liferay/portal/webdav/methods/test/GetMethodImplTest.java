/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.webdav.methods.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.servlet.ProtectedServletRequest;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.webdav.methods.Method;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.webdav.WebDAVServlet;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Tejesh Boggavarapu
 */
@RunWith(Arquillian.class)
public class GetMethodImplTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo("LPD-119947")
	public void testProcess() throws Exception {
		Group group = GroupTestUtil.addGroup();
		User user = null;

		try {
			user = UserTestUtil.addGroupUser(group, RoleConstants.SITE_MEMBER);

			FileEntry htmlFileEntry = _addFileEntry(
				ContentTypes.TEXT_HTML, "html", group);

			_testProcess(
				HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT, null, htmlFileEntry,
				group, false, user);

			FileEntry plainTextHTMLFileEntry = _addFileEntry(
				ContentTypes.TEXT_PLAIN, "html", group);

			_testProcess(
				HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT, null,
				plainTextHTMLFileEntry, group, false, user);
			_testProcess(
				HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT, null,
				plainTextHTMLFileEntry, group, true, user);

			FileEntry pdfFileEntry = _addFileEntry(
				ContentTypes.APPLICATION_PDF, "pdf", group);

			_testProcess(
				HttpHeaders.CONTENT_DISPOSITION_INLINE,
				"bytes 0-1/" + pdfFileEntry.getSize(), pdfFileEntry, group,
				true, user);
			_testProcess(
				HttpHeaders.CONTENT_DISPOSITION_INLINE, null, pdfFileEntry,
				group, false, user);
		}
		finally {
			GroupTestUtil.deleteGroup(group);

			if (user != null) {
				_userLocalService.deleteUser(user);
			}
		}
	}

	private FileEntry _addFileEntry(
			String contentType, String extension, Group group)
		throws Exception {

		String fileName = StringBundler.concat(
			RandomTestUtil.randomString(), ".", extension);

		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, fileName, contentType,
			fileName, null, null, null, RandomTestUtil.randomBytes(), null,
			null, null,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private void _testProcess(
			String expectedContentDispositionType, String expectedContentRange,
			FileEntry fileEntry, Group group, boolean range, User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		if (range) {
			mockHttpServletRequest.addHeader(HttpHeaders.RANGE, "bytes=0-1");
		}

		mockHttpServletRequest.addHeader(HttpHeaders.USER_AGENT, "litmus");
		mockHttpServletRequest.setContextPath("/webdav");
		mockHttpServletRequest.setMethod(Method.GET);
		mockHttpServletRequest.setPathInfo(
			StringBundler.concat(
				group.getFriendlyURL(), "/document_library/",
				fileEntry.getFileName()));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_webDAVServlet.service(
			new ProtectedServletRequest(
				mockHttpServletRequest, String.valueOf(user.getUserId()),
				HttpServletRequest.DIGEST_AUTH),
			mockHttpServletResponse);

		Assert.assertEquals(
			StringBundler.concat(
				expectedContentDispositionType, "; filename=\"",
				fileEntry.getFileName(), "\""),
			mockHttpServletResponse.getHeader(HttpHeaders.CONTENT_DISPOSITION));
		Assert.assertEquals(
			expectedContentRange,
			mockHttpServletResponse.getHeader(HttpHeaders.CONTENT_RANGE));
	}

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private UserLocalService _userLocalService;

	private final WebDAVServlet _webDAVServlet = new WebDAVServlet();

}