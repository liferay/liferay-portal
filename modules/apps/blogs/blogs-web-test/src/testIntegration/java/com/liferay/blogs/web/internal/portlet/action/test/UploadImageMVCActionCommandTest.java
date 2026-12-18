/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.blogs.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.constants.TestDataConstants;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.upload.FileItem;
import com.liferay.portal.kernel.upload.UploadPortletRequest;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upload.test.util.UploadTestUtil;
import com.liferay.upload.UploadHandler;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import java.util.HashMap;
import java.util.Objects;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Jorge Díaz
 */
@RunWith(Arquillian.class)
public class UploadImageMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group1 = GroupTestUtil.addGroup();
		_group2 = GroupTestUtil.addGroup();

		_user = UserTestUtil.addGroupAdminUser(_group1);
	}

	@Test
	@TestInfo("LPD-121629")
	public void testProcessAction() throws Exception {
		FileEntry fileEntry = _addFileEntry(_group1);

		JSONObject jsonObject = _processAction(fileEntry);

		Assert.assertTrue(jsonObject.getBoolean("success"));

		JSONObject fileJSONObject = jsonObject.getJSONObject("file");

		Assert.assertEquals(
			fileEntry.getFileName(), fileJSONObject.getString("title"));

		jsonObject = _processAction(_addFileEntry(_group2));

		Assert.assertFalse(jsonObject.has("file"));
		Assert.assertFalse(jsonObject.getBoolean("success"));
	}

	private FileEntry _addFileEntry(Group group) throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".png", ContentTypes.IMAGE_PNG,
			TestDataConstants.TEST_BYTE_ARRAY, null, null, null,
			serviceContext);
	}

	private JSONObject _processAction(FileEntry fileEntry) throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		PermissionChecker permissionChecker =
			PermissionCheckerFactoryUtil.create(_user);

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setPermissionChecker(permissionChecker);
		themeDisplay.setScopeGroupId(_group1.getGroupId());
		themeDisplay.setUser(_user);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setContentType(
			"multipart/form-data;boundary=" + System.currentTimeMillis());
		mockHttpServletRequest.setParameter(
			"fileEntryId", String.valueOf(fileEntry.getFileEntryId()));

		UploadPortletRequest uploadPortletRequest =
			UploadTestUtil.createUploadPortletRequest(
				UploadTestUtil.createUploadServletRequest(
					mockHttpServletRequest,
					HashMapBuilder.put(
						"imageBlob",
						new FileItem[] {
							ProxyUtil.newDelegateProxyInstance(
								FileItem.class.getClassLoader(), FileItem.class,
								new Object() {

									public String getContentType() {
										return ContentTypes.IMAGE_PNG;
									}

									public String getFileName() {
										return RandomTestUtil.randomString();
									}

									public InputStream getInputStream() {
										return new ByteArrayInputStream(
											TestDataConstants.TEST_BYTE_ARRAY);
									}

									public long getSize() {
										return TestDataConstants.
											TEST_BYTE_ARRAY.length;
									}

									public boolean isInMemory() {
										return true;
									}

								},
								null)
						}
					).build(),
					new HashMap<>()),
				null, RandomTestUtil.randomString());

		UploadHandler uploadHandler = ReflectionTestUtil.getFieldValue(
			_mvcActionCommand, "_uploadHandler");

		MockLiferayPortletActionResponse mockLiferayPortletActionResponse =
			new MockLiferayPortletActionResponse();

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					uploadHandler, "_portal",
					ProxyUtil.newProxyInstance(
						Portal.class.getClassLoader(),
						new Class<?>[] {Portal.class},
						(proxy, method, args) -> {
							if (Objects.equals(
									method.getName(),
									"getUploadPortletRequest")) {

								return uploadPortletRequest;
							}

							return method.invoke(_portal, args);
						}));
			ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, permissionChecker)) {

			_mvcActionCommand.processAction(
				new MockLiferayPortletActionRequest(mockHttpServletRequest),
				mockLiferayPortletActionResponse);
		}

		MockHttpServletResponse mockHttpServletResponse =
			(MockHttpServletResponse)
				mockLiferayPortletActionResponse.getHttpServletResponse();

		return _jsonFactory.createJSONObject(
			mockHttpServletResponse.getContentAsString());
	}

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@DeleteAfterTestRun
	private Group _group1;

	@DeleteAfterTestRun
	private Group _group2;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject(filter = "mvc.command.name=/blogs/image_editor")
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private Portal _portal;

	@DeleteAfterTestRun
	private User _user;

}