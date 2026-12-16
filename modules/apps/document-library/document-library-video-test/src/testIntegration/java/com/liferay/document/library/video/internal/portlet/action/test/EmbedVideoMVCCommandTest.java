/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.video.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCRenderCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.FileVersion;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.servlet.http.HttpServletResponse;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alejandro Tardín
 */
@RunWith(Arquillian.class)
public class EmbedVideoMVCCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_user = UserTestUtil.addGroupUser(_group, RoleConstants.SITE_MEMBER);
	}

	@Test
	public void testRender() throws Exception {
		FileVersion allowedFileVersion = _addFileEntry(true);
		FileVersion deniedFileVersion = _addFileEntry(false);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user);
			LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.document.library.video.internal.portlet.action." +
					"EmbedVideoMVCRenderCommand",
				LoggerTestUtil.ERROR)) {

			MockLiferayPortletRenderRequest
				deniedMockLiferayPortletRenderRequest =
					_getMockLiferayPortletRenderRequest(deniedFileVersion);

			String path = _mvcRenderCommand.render(
				deniedMockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse());

			Assert.assertNull(
				deniedMockLiferayPortletRenderRequest.getAttribute(
					FileVersion.class.getName()));

			Assert.assertEquals("/embed/error.jsp", path);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertTrue(logEntries.isEmpty());

			MockLiferayPortletRenderRequest
				allowedMockLiferayPortletRenderRequest =
					_getMockLiferayPortletRenderRequest(allowedFileVersion);

			_mvcRenderCommand.render(
				allowedMockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse());

			Assert.assertNotNull(
				allowedMockLiferayPortletRenderRequest.getAttribute(
					FileVersion.class.getName()));
		}
	}

	@Test
	public void testServeResource() throws Exception {
		FileVersion allowedFileVersion = _addFileEntry(true);
		FileVersion deniedFileVersion = _addFileEntry(false);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user);
			LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.document.library.video.internal.portlet.action." +
					"EmbedVideoStatusMVCResourceCommand",
				LoggerTestUtil.ERROR)) {

			StatusMockLiferayResourceResponse
				deniedStatusMockLiferayResourceResponse =
					new StatusMockLiferayResourceResponse();

			_mvcResourceCommand.serveResource(
				_getMockLiferayResourceRequest(deniedFileVersion),
				deniedStatusMockLiferayResourceResponse);

			Assert.assertEquals(
				HttpServletResponse.SC_SERVICE_UNAVAILABLE,
				deniedStatusMockLiferayResourceResponse.getStatus());

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertTrue(logEntries.isEmpty());

			StatusMockLiferayResourceResponse
				allowedStatusMockLiferayResourceResponse =
					new StatusMockLiferayResourceResponse();

			_mvcResourceCommand.serveResource(
				_getMockLiferayResourceRequest(allowedFileVersion),
				allowedStatusMockLiferayResourceResponse);

			Assert.assertEquals(
				HttpServletResponse.SC_ACCEPTED,
				allowedStatusMockLiferayResourceResponse.getStatus());
		}
	}

	private FileVersion _addFileEntry(boolean addGroupPermissions)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAddGroupPermissions(addGroupPermissions);
		serviceContext.setAddGuestPermissions(false);

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".txt", ContentTypes.TEXT_PLAIN,
			RandomTestUtil.randomBytes(), null, null, null, serviceContext);

		return fileEntry.getFileVersion();
	}

	private MockLiferayPortletRenderRequest _getMockLiferayPortletRenderRequest(
		FileVersion fileVersion) {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setParameter(
			"fileVersionId", String.valueOf(fileVersion.getFileVersionId()));

		return mockLiferayPortletRenderRequest;
	}

	private MockLiferayResourceRequest _getMockLiferayResourceRequest(
		FileVersion fileVersion) {

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		mockLiferayResourceRequest.setParameter(
			"fileVersionId", String.valueOf(fileVersion.getFileVersionId()));

		return mockLiferayResourceRequest;
	}

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject(filter = "mvc.command.name=/document_library_video/embed_video")
	private MVCRenderCommand _mvcRenderCommand;

	@Inject(
		filter = "mvc.command.name=/document_library_video/get_embed_video_status"
	)
	private MVCResourceCommand _mvcResourceCommand;

	@DeleteAfterTestRun
	private User _user;

	private static class StatusMockLiferayResourceResponse
		extends MockLiferayResourceResponse {

		@Override
		public int getStatus() {
			return _status;
		}

		@Override
		public void setStatus(int status) {
			_status = status;
		}

		private int _status;

	}

}