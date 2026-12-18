/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.webserver.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.counter.kernel.service.CounterLocalServiceUtil;
import com.liferay.document.library.kernel.exception.NoSuchFileVersionException;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.model.DLVersionNumberIncrease;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.image.ImageToolUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Image;
import com.liferay.portal.kernel.model.ImageConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepositoryUtil;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.FileVersion;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ImageLocalServiceUtil;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.service.OrganizationLocalService;
import com.liferay.portal.kernel.service.RepositoryLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.constants.TestDataConstants;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.OrganizationTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.DigesterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.webserver.WebServerServletTokenUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.props.test.util.PropsTemporarySwapper;
import com.liferay.portal.repository.liferayrepository.LiferayRepository;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.webserver.WebServerServlet;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.awt.image.BufferedImage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Roberto Díaz
 */
@RunWith(Arquillian.class)
public class WebServerServletTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_user = UserLocalServiceUtil.getGuestUser(_group.getCompanyId());
	}

	@Test
	public void testGetDefaultImage() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.USER,
			UserLocalServiceUtil.getGuestUser(_group.getCompanyId()));
		mockHttpServletRequest.setParameter("img_id", "0");
		mockHttpServletRequest.setPathInfo("/account_logo");

		Image image = ReflectionTestUtil.invoke(
			_webServerServlet, "getDefaultImage",
			new Class<?>[] {HttpServletRequest.class, long.class},
			mockHttpServletRequest, 0L);

		Assert.assertEquals(ImageToolUtil.getDefaultOrganizationLogo(), image);
	}

	@Test
	public void testGetImage() throws Exception {
		_testGetImage();
		_testGetImageWithOrganizationPrivateLayoutSetLogo();
		_testGetImageWithOrganizationPublicLayoutSetLogo();
		_testGetImageWithPrivateLayoutIconWithoutViewPermission();
		_testGetImageWithPrivateLayoutSetLogoWithoutViewPermission();
		_testGetImageWithPublicLayoutIconWithoutViewPermission();
		_testGetImageWithPublicLayoutSetLogo();
		_testGetImageWithPublicLayoutSetLogoWithoutViewPermission();
	}

	@Test
	public void testGetImageId() throws Exception {
		_testGetImageIdWithDisabledImageTokenCheck();
		_testGetImageIdWithInvalidImageToken();
		_testGetImageIdWithInvalidProperty();
		_testGetImageIdWithNegativeImageId();
		_testGetImageIdWithNonexistentCompany();
		_testGetImageIdWithOrganizationPrivateLayoutSetLogo();
		_testGetImageIdWithOrganizationPublicLayoutSetLogo();
		_testGetImageIdWithOtherImageToken();
		_testGetImageIdWithoutImageToken();
		_testGetImageIdWithScreenNamePortrait();
		_testGetImageIdWithScreenNamePortraitWithoutImageToken();
		_testGetImageIdWithValidImageToken();
	}

	@Test
	@TestInfo("LPD-121103")
	public void testGetImageWithoutDownloadPermission() throws Exception {
		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".png", ContentTypes.IMAGE_PNG,
			ImageToolUtil.getBytes(
				new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png"),
			null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_removeResourcePermission(
			fileEntry.getFileEntryId(), RoleConstants.GUEST,
			ActionKeys.DOWNLOAD);
		_removeResourcePermission(
			fileEntry.getFileEntryId(), RoleConstants.OWNER,
			ActionKeys.DOWNLOAD);
		_removeResourcePermission(
			fileEntry.getFileEntryId(), RoleConstants.SITE_MEMBER,
			ActionKeys.DOWNLOAD);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, _user);
		mockHttpServletRequest.setParameter(
			"groupId", String.valueOf(_group.getGroupId()));
		mockHttpServletRequest.setParameter("uuid", fileEntry.getUuid());

		Assert.assertNull(
			ReflectionTestUtil.invoke(
				_webServerServlet, "getImage",
				new Class<?>[] {HttpServletRequest.class, boolean.class},
				mockHttpServletRequest, false));

		mockHttpServletRequest.setParameter("imagePreview", "1");

		Assert.assertNull(
			ReflectionTestUtil.invoke(
				_webServerServlet, "getImage",
				new Class<?>[] {HttpServletRequest.class, boolean.class},
				mockHttpServletRequest, false));
	}

	@Test
	public void testGetStatus() throws Exception {
		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.login.web.internal.configuration." +
						"AuthLoginConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"promptEnabled", false
					).build())) {

			MockHttpServletResponse mockHttpServletResponse =
				_serviceRestrictedDocumentRequest();

			Assert.assertEquals(
				HttpServletResponse.SC_NOT_FOUND,
				mockHttpServletResponse.getStatus());
		}

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.login.web.internal.configuration." +
						"AuthLoginConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"promptEnabled", true
					).build())) {

			MockHttpServletResponse mockHttpServletResponse =
				_serviceRestrictedDocumentRequest();

			Assert.assertEquals(
				HttpHeaders.CACHE_CONTROL_NO_CACHE_VALUE,
				mockHttpServletResponse.getHeader(HttpHeaders.CACHE_CONTROL));
			Assert.assertEquals(
				HttpServletResponse.SC_MOVED_TEMPORARILY,
				mockHttpServletResponse.getStatus());
		}
	}

	@FeatureFlag("LPD-82960")
	@Test
	public void testMaintenanceModeCompanyAdminCanAccessDocument()
		throws Exception {

		FileEntry fileEntry = _addFileEntry();

		_enableMaintenanceMode(_group);

		MockHttpServletResponse mockHttpServletResponse =
			_serviceDocumentRequest(fileEntry, TestPropsValues.getUser());

		Assert.assertNotEquals(
			HttpServletResponse.SC_SERVICE_UNAVAILABLE,
			mockHttpServletResponse.getStatus());
	}

	@FeatureFlag("LPD-82960")
	@Test
	public void testMaintenanceModeGuestUserGets503ForDocument()
		throws Exception {

		FileEntry fileEntry = _addFileEntry();

		_enableMaintenanceMode(_group);

		MockHttpServletResponse mockHttpServletResponse =
			_serviceDocumentRequest(fileEntry, null);

		Assert.assertEquals(
			HttpServletResponse.SC_SERVICE_UNAVAILABLE,
			mockHttpServletResponse.getStatus());
	}

	@FeatureFlag("LPD-82960")
	@Test
	public void testMaintenanceModeRegularUserGets503ForDocument()
		throws Exception {

		FileEntry fileEntry = _addFileEntry();

		_enableMaintenanceMode(_group);

		_regularUser = UserTestUtil.addUser();

		MockHttpServletResponse mockHttpServletResponse =
			_serviceDocumentRequest(fileEntry, _regularUser);

		Assert.assertEquals(
			HttpServletResponse.SC_SERVICE_UNAVAILABLE,
			mockHttpServletResponse.getStatus());
	}

	@FeatureFlag("LPD-82960")
	@Test
	public void testMaintenanceModeSiteAdminCanAccessDocument()
		throws Exception {

		FileEntry fileEntry = _addFileEntry();

		_enableMaintenanceMode(_group);

		_siteAdminUser = UserTestUtil.addGroupAdminUser(_group);

		MockHttpServletResponse mockHttpServletResponse =
			_serviceDocumentRequest(fileEntry, _siteAdminUser);

		Assert.assertNotEquals(
			HttpServletResponse.SC_SERVICE_UNAVAILABLE,
			mockHttpServletResponse.getStatus());
	}

	@Test
	@TestInfo("LPD-116066")
	public void testSendFileWithDraftVersion() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		String title = RandomTestUtil.randomString() + ".txt";

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, title,
			ContentTypes.TEXT_PLAIN, TestDataConstants.TEST_BYTE_ARRAY, null,
			null, null, serviceContext);

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		_dlAppLocalService.updateFileEntry(
			TestPropsValues.getUserId(), fileEntry.getFileEntryId(), title,
			ContentTypes.TEXT_PLAIN, title, StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK, DLVersionNumberIncrease.MINOR,
			RandomTestUtil.randomBytes(), null, null, null, serviceContext);

		FileVersion fileVersion = fileEntry.getFileVersion();

		Assert.assertTrue(fileVersion.isApproved());

		FileVersion latestFileVersion = fileEntry.getLatestFileVersion(true);

		Assert.assertTrue(latestFileVersion.isDraft());

		Assert.assertThrows(
			NoSuchFileVersionException.class,
			() -> _sendFile(fileEntry, latestFileVersion.getVersion(), _user));

		MockHttpServletResponse mockHttpServletResponse = _sendFile(
			fileEntry, fileVersion.getVersion(), _user);

		Assert.assertArrayEquals(
			TestDataConstants.TEST_BYTE_ARRAY,
			mockHttpServletResponse.getContentAsByteArray());

		mockHttpServletResponse = _sendFile(
			fileEntry, latestFileVersion.getVersion(),
			TestPropsValues.getUser());

		Assert.assertEquals(
			latestFileVersion.getSize(),
			mockHttpServletResponse.getContentAsByteArray().length);
	}

	@Test
	@TestInfo("LPD-113625")
	public void testSendFileWithOnlyAccessPermissionOnFolder()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		Folder folder = _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			serviceContext);

		Role guestRole = RoleLocalServiceUtil.getRole(
			_group.getCompanyId(), RoleConstants.GUEST);

		ResourcePermissionLocalServiceUtil.setResourcePermissions(
			_group.getCompanyId(), DLFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(folder.getFolderId()), guestRole.getRoleId(),
			new String[] {ActionKeys.ACCESS});

		Role siteMemberRole = RoleLocalServiceUtil.getRole(
			_group.getCompanyId(), RoleConstants.SITE_MEMBER);

		ResourcePermissionLocalServiceUtil.setResourcePermissions(
			_group.getCompanyId(), DLFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(folder.getFolderId()), siteMemberRole.getRoleId(),
			new String[] {ActionKeys.ACCESS});

		String title = RandomTestUtil.randomString() + ".txt";

		_dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			folder.getFolderId(), title, ContentTypes.TEXT_PLAIN,
			TestDataConstants.TEST_BYTE_ARRAY, null, null, null,
			serviceContext);

		_assertSendFile(folder, title);
	}

	@Test
	@TestInfo("LPD-121103")
	public void testSendFileWithoutDownloadPermission() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		Folder folder = _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			serviceContext);

		String title = RandomTestUtil.randomString() + ".txt";

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			folder.getFolderId(), title, ContentTypes.TEXT_PLAIN,
			TestDataConstants.TEST_BYTE_ARRAY, null, null, null,
			serviceContext);

		_removeResourcePermission(
			fileEntry.getFileEntryId(), RoleConstants.GUEST,
			ActionKeys.DOWNLOAD);
		_removeResourcePermission(
			fileEntry.getFileEntryId(), RoleConstants.OWNER,
			ActionKeys.DOWNLOAD);
		_removeResourcePermission(
			fileEntry.getFileEntryId(), RoleConstants.SITE_MEMBER,
			ActionKeys.DOWNLOAD);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, _user);
		mockHttpServletRequest.setParameter("imagePreview", "1");

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		try {
			ReflectionTestUtil.invoke(
				_webServerServlet, "sendFile",
				new Class<?>[] {
					HttpServletRequest.class, HttpServletResponse.class,
					User.class, long.class, long.class, String.class
				},
				mockHttpServletRequest, mockHttpServletResponse, _user,
				_group.getGroupId(), folder.getFolderId(), title);

			Assert.fail();
		}
		catch (Exception exception) {
			Assert.assertTrue(exception instanceof PortalException);
		}

		User user = UserTestUtil.addGroupUser(
			_group, RoleConstants.SITE_MEMBER);

		try {
			_sendFile(folder, title, user);

			Assert.fail();
		}
		catch (Exception exception) {
			Assert.assertTrue(exception instanceof PortalException);
		}
		finally {
			UserLocalServiceUtil.deleteUser(user);
		}
	}

	@Test
	@TestInfo({"LPD-113625", "LPS-181561"})
	public void testSendFileWithoutViewPermission() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		Folder folder = _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			serviceContext);

		String title = RandomTestUtil.randomString() + ".txt";

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			folder.getFolderId(), title, ContentTypes.TEXT_PLAIN,
			TestDataConstants.TEST_BYTE_ARRAY, null, null, null,
			serviceContext);

		_removeResourcePermission(
			fileEntry.getFileEntryId(), RoleConstants.GUEST, ActionKeys.VIEW);
		_removeResourcePermission(
			fileEntry.getFileEntryId(), RoleConstants.SITE_MEMBER,
			ActionKeys.VIEW);

		_assertSendFile(folder, title);
	}

	@Test
	@TestInfo("LPD-121103")
	public void testService() throws Exception {
		_testServiceGroupIdUUID("html", ContentTypes.TEXT_HTML);
		_testServiceGroupIdUUID("html", ContentTypes.TEXT_PLAIN);
		_testServiceGroupIdUUID("html", "video/mp4");
		_testServiceImagePreview(
			ImageToolUtil.getBytes(
				new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png"),
			ContentTypes.IMAGE_PNG, "png",
			HashMapBuilder.put(
				"imagePreview", "1"
			).put(
				"width", "1"
			).build());
		_testServiceImagePreview(
			TestDataConstants.TEST_BYTE_ARRAY, ContentTypes.TEXT_PLAIN, "txt",
			Collections.singletonMap("imagePreview", "1"));

		String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" />";

		_testServiceImagePreview(
			svg.getBytes(), ContentTypes.IMAGE_SVG_XML, "svg",
			Collections.singletonMap("imagePreview", "1"));

		_testServicePortletFileEntry(ContentTypes.IMAGE_PNG);
		_testServicePortletFileEntry(ContentTypes.TEXT_HTML);
		_testServiceWithoutTrailingSlash("/documents");
		_testServiceWithoutTrailingSlash("/image");
	}

	@Test
	@TestInfo("LPD-119650")
	public void testWriteImage() throws Exception {
		Image image1 = ImageLocalServiceUtil.createImage(0);

		image1.setType(ImageConstants.TYPE_PNG);
		image1.setTextObj(TestDataConstants.TEST_BYTE_ARRAY);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		ReflectionTestUtil.invoke(
			_webServerServlet, "writeImage",
			new Class<?>[] {
				Image.class, HttpServletRequest.class, HttpServletResponse.class
			},
			image1, mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertNull(
			mockHttpServletResponse.getHeader(HttpHeaders.CONTENT_DISPOSITION));

		Image image2 = ImageLocalServiceUtil.createImage(0);

		image2.setType("svg");
		image2.setTextObj(TestDataConstants.TEST_BYTE_ARRAY);

		mockHttpServletRequest = new MockHttpServletRequest();

		mockHttpServletResponse = new MockHttpServletResponse();

		ReflectionTestUtil.invoke(
			_webServerServlet, "writeImage",
			new Class<?>[] {
				Image.class, HttpServletRequest.class, HttpServletResponse.class
			},
			image2, mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT,
			mockHttpServletResponse.getHeader(HttpHeaders.CONTENT_DISPOSITION));

		Image image3 = ImageLocalServiceUtil.createImage(0);

		image3.setType("html");
		image3.setTextObj(TestDataConstants.TEST_BYTE_ARRAY);

		mockHttpServletRequest = new MockHttpServletRequest();

		mockHttpServletResponse = new MockHttpServletResponse();

		ReflectionTestUtil.invoke(
			_webServerServlet, "writeImage",
			new Class<?>[] {
				Image.class, HttpServletRequest.class, HttpServletResponse.class
			},
			image3, mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT,
			mockHttpServletResponse.getHeader(HttpHeaders.CONTENT_DISPOSITION));

		Image image4 = ImageLocalServiceUtil.createImage(0);

		image4.setType(ImageConstants.TYPE_PNG);
		image4.setTextObj(TestDataConstants.TEST_BYTE_ARRAY);

		mockHttpServletRequest = new MockHttpServletRequest();

		mockHttpServletRequest.setParameter(
			"fileName", RandomTestUtil.randomString() + ".html");

		mockHttpServletResponse = new MockHttpServletResponse();

		ReflectionTestUtil.invoke(
			_webServerServlet, "writeImage",
			new Class<?>[] {
				Image.class, HttpServletRequest.class, HttpServletResponse.class
			},
			image4, mockHttpServletRequest, mockHttpServletResponse);

		String contentDisposition = mockHttpServletResponse.getHeader(
			HttpHeaders.CONTENT_DISPOSITION);

		Assert.assertTrue(
			contentDisposition,
			contentDisposition.startsWith(
				HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT));
	}

	private FileEntry _addFileEntry() throws Exception {
		Repository repository = _repositoryLocalService.addRepository(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			PortalUtil.getClassNameId(LiferayRepository.class.getName()),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), StringPool.BLANK,
			RandomTestUtil.randomString(), new UnicodeProperties(), true,
			ServiceContextTestUtil.getServiceContext());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		Folder folder = _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), repository.getRepositoryId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			serviceContext);

		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), repository.getRepositoryId(),
			folder.getFolderId(), RandomTestUtil.randomString() + ".txt",
			ContentTypes.TEXT_PLAIN, TestDataConstants.TEST_BYTE_ARRAY, null,
			null, null, serviceContext);
	}

	private Group _addGroup() throws Exception {
		Group group = GroupTestUtil.addGroup();

		_groups.add(group);

		return group;
	}

	private Layout _addLayout(Group group, boolean privateLayout)
		throws Exception {

		return _layoutLocalService.addLayout(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			privateLayout, LayoutConstants.DEFAULT_PARENT_LAYOUT_ID,
			RandomTestUtil.randomString(), StringPool.BLANK, StringPool.BLANK,
			LayoutConstants.TYPE_PORTLET, false, StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private void _addLayoutSet(Organization organization, boolean privateLayout)
		throws Exception {

		LayoutSet layoutSet = _layoutSetLocalService.getLayoutSet(
			organization.getGroupId(), privateLayout);

		layoutSet.setLogoId(organization.getLogoId());

		_layoutSetLocalService.updateLayoutSet(layoutSet);

		_addLayout(organization.getGroup(), privateLayout);
	}

	private Organization _addOrganization() throws Exception {
		Organization organization = OrganizationTestUtil.addOrganization(true);

		organization = _organizationLocalService.updateLogo(
			organization.getOrganizationId(),
			ImageToolUtil.getBytes(
				new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png"));

		_organizations.add(organization);

		return organization;
	}

	private User _addPortraitUser() throws Exception {
		User user = UserTestUtil.addUser();

		user = UserLocalServiceUtil.updatePortrait(
			user.getUserId(),
			ImageToolUtil.getBytes(
				new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png"));

		_users.add(user);

		return user;
	}

	private long _addPrivateLayoutSetLogoId(Group group) throws Exception {
		LayoutSet layoutSet = _layoutSetLocalService.updateLogo(
			group.getGroupId(), true, true,
			ImageToolUtil.getBytes(
				new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png"));

		return layoutSet.getLogoId();
	}

	private long _addPublicLayoutSetLogoId(Group group) throws Exception {
		LayoutSet layoutSet = _layoutSetLocalService.updateLogo(
			group.getGroupId(), false, true,
			ImageToolUtil.getBytes(
				new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png"));

		return layoutSet.getLogoId();
	}

	private long _addSystemCompanyImageId() throws Exception {
		_image = ImageLocalServiceUtil.updateImage(
			CompanyConstants.SYSTEM, CounterLocalServiceUtil.increment(),
			ImageToolUtil.getBytes(
				new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png"));

		return _image.getImageId();
	}

	private long _addUnviewableLayoutIconImageId(
			Group group, boolean privateLayout)
		throws Exception {

		Layout layout = _addLayout(group, privateLayout);

		if (!privateLayout) {
			_removeLayoutGuestViewPermission(layout.getPlid());
		}

		layout = _layoutLocalService.updateIconImage(
			layout.getPlid(),
			ImageToolUtil.getBytes(
				new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png"));

		return layout.getIconImageId();
	}

	private void _assertSendFile(Folder folder, String title) throws Exception {
		MockHttpServletResponse mockHttpServletResponse = _sendFile(
			folder, title, _user);

		Assert.assertArrayEquals(
			TestDataConstants.TEST_BYTE_ARRAY,
			mockHttpServletResponse.getContentAsByteArray());

		User user = UserTestUtil.addGroupUser(
			_group, RoleConstants.SITE_MEMBER);

		try {
			mockHttpServletResponse = _sendFile(folder, title, user);

			Assert.assertArrayEquals(
				TestDataConstants.TEST_BYTE_ARRAY,
				mockHttpServletResponse.getContentAsByteArray());
		}
		finally {
			UserLocalServiceUtil.deleteUser(user);
		}
	}

	private MockHttpServletRequest _createImageMockHttpServletRequest(
		long imageId) {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, _user);
		mockHttpServletRequest.setParameter("img_id", String.valueOf(imageId));

		return mockHttpServletRequest;
	}

	private MockHttpServletRequest _createImageMockHttpServletRequest(
		long imageId, String imageToken) {

		MockHttpServletRequest mockHttpServletRequest =
			_createImageMockHttpServletRequest(imageId);

		mockHttpServletRequest.setParameter("t", imageToken);

		return mockHttpServletRequest;
	}

	private MockHttpServletRequest
		_createScreenNamePortraitMockHttpServletRequest(
			String imageToken, User user) {

		MockHttpServletRequest mockHttpServletRequest =
			_createScreenNamePortraitMockHttpServletRequest(user);

		mockHttpServletRequest.setParameter("t", imageToken);

		return mockHttpServletRequest;
	}

	private MockHttpServletRequest
		_createScreenNamePortraitMockHttpServletRequest(User user) {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, _user);
		mockHttpServletRequest.setParameter(
			"companyId", String.valueOf(user.getCompanyId()));
		mockHttpServletRequest.setParameter(
			"img_id_token", DigesterUtil.digest(user.getUserUuid()));
		mockHttpServletRequest.setParameter("screenName", user.getScreenName());

		return mockHttpServletRequest;
	}

	private void _enableMaintenanceMode(Group group) throws Exception {
		UnicodeProperties typeSettingsUnicodeProperties =
			group.getTypeSettingsProperties();

		typeSettingsUnicodeProperties.setProperty(
			GroupConstants.TYPE_SETTINGS_KEY_MAINTENANCE_MODE,
			Boolean.TRUE.toString());

		_groupLocalService.updateGroup(
			group.getGroupId(), group.getParentGroupId(), group.getNameMap(),
			group.getDescriptionMap(), group.getType(),
			typeSettingsUnicodeProperties.toString(),
			group.isManualMembership(), group.getMembershipRestriction(),
			group.getFriendlyURL(), group.isInheritContent(), false,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private long _getImageId(long imageId) throws Exception {
		return _getImageId(_createImageMockHttpServletRequest(imageId));
	}

	private long _getImageId(long imageId, String imageToken) throws Exception {
		return _getImageId(
			_createImageMockHttpServletRequest(imageId, imageToken));
	}

	private long _getImageId(MockHttpServletRequest mockHttpServletRequest)
		throws Exception {

		return ReflectionTestUtil.invoke(
			_webServerServlet, "getImageId",
			new Class<?>[] {HttpServletRequest.class}, mockHttpServletRequest);
	}

	private long _getScreenNamePortraitImageId(String imageToken, User user)
		throws Exception {

		return ReflectionTestUtil.invoke(
			_webServerServlet, "getImageId",
			new Class<?>[] {HttpServletRequest.class},
			_createScreenNamePortraitMockHttpServletRequest(imageToken, user));
	}

	private long _getScreenNamePortraitImageId(User user) throws Exception {
		return ReflectionTestUtil.invoke(
			_webServerServlet, "getImageId",
			new Class<?>[] {HttpServletRequest.class},
			_createScreenNamePortraitMockHttpServletRequest(user));
	}

	private void _removeLayoutGuestViewPermission(long plid) throws Exception {
		Role role = RoleLocalServiceUtil.getRole(
			_group.getCompanyId(), RoleConstants.GUEST);

		ResourcePermissionLocalServiceUtil.removeResourcePermission(
			_group.getCompanyId(), Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(plid),
			role.getRoleId(), ActionKeys.VIEW);
	}

	private void _removeResourcePermission(
			long fileEntryId, String roleName, String actionId)
		throws Exception {

		Role guestRole = RoleLocalServiceUtil.getRole(
			_group.getCompanyId(), roleName);

		ResourcePermissionLocalServiceUtil.removeResourcePermission(
			_group.getCompanyId(), DLFileEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(fileEntryId),
			guestRole.getRoleId(), actionId);
	}

	private MockHttpServletResponse _sendFile(
			FileEntry fileEntry, String version, User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, user);
		mockHttpServletRequest.setParameter("version", version);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		ReflectionTestUtil.invoke(
			_webServerServlet, "sendFile",
			new Class<?>[] {
				HttpServletRequest.class, HttpServletResponse.class, User.class,
				String[].class
			},
			mockHttpServletRequest, mockHttpServletResponse, user,
			new String[] {
				String.valueOf(fileEntry.getGroupId()),
				String.valueOf(fileEntry.getFolderId()), fileEntry.getTitle()
			});

		return mockHttpServletResponse;
	}

	private MockHttpServletResponse _sendFile(
			Folder folder, String title, User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, user);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		ReflectionTestUtil.invoke(
			_webServerServlet, "sendFile",
			new Class<?>[] {
				HttpServletRequest.class, HttpServletResponse.class, User.class,
				long.class, long.class, String.class
			},
			mockHttpServletRequest, mockHttpServletResponse, user,
			_group.getGroupId(), folder.getFolderId(), title);

		return mockHttpServletResponse;
	}

	private MockHttpServletResponse _serviceDocumentRequest(
			FileEntry fileEntry, User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		if (user != null) {
			mockHttpServletRequest.setAttribute(WebKeys.USER, user);
		}

		mockHttpServletRequest.setRequestURI(
			StringBundler.concat(
				"/", fileEntry.getRepositoryId(), "/", fileEntry.getUuid()));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_webServerServlet.service(
			mockHttpServletRequest, mockHttpServletResponse);

		return mockHttpServletResponse;
	}

	private MockHttpServletResponse _serviceRestrictedDocumentRequest()
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.USER,
			UserLocalServiceUtil.getGuestUser(_group.getCompanyId()));

		Repository repository = _repositoryLocalService.addRepository(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			PortalUtil.getClassNameId(LiferayRepository.class.getName()),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), StringPool.BLANK,
			RandomTestUtil.randomString(), new UnicodeProperties(), true,
			ServiceContextTestUtil.getServiceContext());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		Folder folder = _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), repository.getRepositoryId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			serviceContext);

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), repository.getRepositoryId(),
			folder.getFolderId(), RandomTestUtil.randomString() + ".txt",
			ContentTypes.TEXT_PLAIN, TestDataConstants.TEST_BYTE_ARRAY, null,
			null, null, serviceContext);

		_removeResourcePermission(
			fileEntry.getFileEntryId(), RoleConstants.GUEST,
			ActionKeys.DOWNLOAD);
		_removeResourcePermission(
			fileEntry.getFileEntryId(), RoleConstants.OWNER,
			ActionKeys.DOWNLOAD);
		_removeResourcePermission(
			fileEntry.getFileEntryId(), RoleConstants.SITE_MEMBER,
			ActionKeys.DOWNLOAD);

		mockHttpServletRequest.setRequestURI(
			StringBundler.concat(
				"/", repository.getRepositoryId(), "/", fileEntry.getUuid()));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_webServerServlet.service(
			mockHttpServletRequest, mockHttpServletResponse);

		return mockHttpServletResponse;
	}

	private MockHttpServletResponse _serviceServletPathRequest(
			String requestURI, String servletPath)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.USER, TestPropsValues.getUser());
		mockHttpServletRequest.setRequestURI(requestURI);
		mockHttpServletRequest.setServletPath(servletPath);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_webServerServlet.service(
			mockHttpServletRequest, mockHttpServletResponse);

		return mockHttpServletResponse;
	}

	private void _testGetImage() throws Exception {
		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".html", ContentTypes.TEXT_HTML,
			TestDataConstants.TEST_BYTE_ARRAY, null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, _user);
		mockHttpServletRequest.setParameter(
			"groupId", String.valueOf(_group.getGroupId()));
		mockHttpServletRequest.setParameter("uuid", fileEntry.getUuid());

		Assert.assertNotNull(
			ReflectionTestUtil.invoke(
				_webServerServlet, "getImage",
				new Class<?>[] {HttpServletRequest.class, boolean.class},
				mockHttpServletRequest, false));

		fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".png", ContentTypes.IMAGE_PNG,
			ImageToolUtil.getBytes(
				new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png"),
			null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		mockHttpServletRequest = new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, _user);
		mockHttpServletRequest.setParameter(
			"groupId", String.valueOf(_group.getGroupId()));
		mockHttpServletRequest.setParameter("uuid", fileEntry.getUuid());

		Assert.assertNotNull(
			ReflectionTestUtil.invoke(
				_webServerServlet, "getImage",
				new Class<?>[] {HttpServletRequest.class, boolean.class},
				mockHttpServletRequest, false));
	}

	private void _testGetImageIdWithDisabledImageTokenCheck() throws Exception {
		long logoId = _addPrivateLayoutSetLogoId(_group);

		try (PropsTemporarySwapper propsTemporarySwapper =
				new PropsTemporarySwapper("image.token.check.disabled", true)) {

			Assert.assertEquals(logoId, _getImageId(logoId));
		}
	}

	private void _testGetImageIdWithInvalidImageToken() throws Exception {
		long logoId = _addPrivateLayoutSetLogoId(_group);

		Assert.assertEquals(
			0, _getImageId(logoId, RandomTestUtil.randomString()));
	}

	private void _testGetImageIdWithInvalidProperty() throws Exception {
		long logoId = _addPrivateLayoutSetLogoId(_group);

		try (PropsTemporarySwapper propsTemporarySwapper =
				new PropsTemporarySwapper(
					"image.token.check.disabled", "ture")) {

			Assert.assertEquals(0, _getImageId(logoId));
		}
	}

	private void _testGetImageIdWithNegativeImageId() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, _user);
		mockHttpServletRequest.setParameter("i_id", "-1");

		Assert.assertEquals(0, _getImageId(mockHttpServletRequest));
	}

	private void _testGetImageIdWithNonexistentCompany() throws Exception {
		long imageId = _addSystemCompanyImageId();

		Assert.assertEquals(
			StringPool.BLANK, WebServerServletTokenUtil.getToken(imageId));
		Assert.assertEquals(0, _getImageId(imageId));
	}

	private void _testGetImageIdWithOrganizationPrivateLayoutSetLogo()
		throws Exception {

		Organization organization = _addOrganization();

		_addLayoutSet(organization, true);

		MockHttpServletRequest mockHttpServletRequest =
			_createImageMockHttpServletRequest(
				organization.getLogoId(),
				WebServerServletTokenUtil.getToken(organization.getLogoId()));

		mockHttpServletRequest.setPathInfo("/layout_set_logo");

		Assert.assertEquals(0, _getImageId(mockHttpServletRequest));
	}

	private void _testGetImageIdWithOrganizationPublicLayoutSetLogo()
		throws Exception {

		Organization organization = _addOrganization();

		_addLayoutSet(organization, false);

		MockHttpServletRequest mockHttpServletRequest =
			_createImageMockHttpServletRequest(
				organization.getLogoId(),
				WebServerServletTokenUtil.getToken(organization.getLogoId()));

		mockHttpServletRequest.setPathInfo("/layout_set_logo");

		Assert.assertEquals(
			organization.getLogoId(), _getImageId(mockHttpServletRequest));

		mockHttpServletRequest.setPathInfo("/organization_logo");

		Assert.assertEquals(0, _getImageId(mockHttpServletRequest));
	}

	private void _testGetImageIdWithOtherImageToken() throws Exception {
		long logoId = _addPrivateLayoutSetLogoId(_group);

		long otherLogoId = _addPublicLayoutSetLogoId(_group);

		Assert.assertEquals(
			0,
			_getImageId(
				logoId, WebServerServletTokenUtil.getToken(otherLogoId)));
	}

	private void _testGetImageIdWithScreenNamePortrait() throws Exception {
		User user = _addPortraitUser();

		Assert.assertNotEquals(0, user.getPortraitId());
		Assert.assertEquals(
			user.getPortraitId(),
			_getScreenNamePortraitImageId(
				WebServerServletTokenUtil.getToken(user.getPortraitId()),
				user));
	}

	private void _testGetImageIdWithScreenNamePortraitWithoutImageToken()
		throws Exception {

		User user = _addPortraitUser();

		Assert.assertNotEquals(0, user.getPortraitId());

		Assert.assertEquals(0, _getScreenNamePortraitImageId(user));
	}

	private void _testGetImageIdWithValidImageToken() throws Exception {
		long logoId = _addPrivateLayoutSetLogoId(_group);

		Assert.assertEquals(
			logoId,
			_getImageId(logoId, WebServerServletTokenUtil.getToken(logoId)));
	}

	private void _testGetImageIdWithoutImageToken() throws Exception {
		Assert.assertEquals(0, _getImageId(_addPrivateLayoutSetLogoId(_group)));
	}

	private void _testGetImageWithOrganizationPrivateLayoutSetLogo()
		throws Exception {

		Organization organization = _addOrganization();

		_addLayoutSet(organization, true);

		MockHttpServletRequest mockHttpServletRequest =
			_createImageMockHttpServletRequest(
				organization.getLogoId(),
				WebServerServletTokenUtil.getToken(organization.getLogoId()));

		mockHttpServletRequest.setPathInfo("/layout_set_logo");

		Assert.assertNull(
			ReflectionTestUtil.invoke(
				_webServerServlet, "getImage",
				new Class<?>[] {HttpServletRequest.class, boolean.class},
				mockHttpServletRequest, false));
	}

	private void _testGetImageWithOrganizationPublicLayoutSetLogo()
		throws Exception {

		Organization organization = _addOrganization();

		_addLayoutSet(organization, false);

		MockHttpServletRequest mockHttpServletRequest =
			_createImageMockHttpServletRequest(
				organization.getLogoId(),
				WebServerServletTokenUtil.getToken(organization.getLogoId()));

		mockHttpServletRequest.setPathInfo("/layout_set_logo");

		Image image = ReflectionTestUtil.invoke(
			_webServerServlet, "getImage",
			new Class<?>[] {HttpServletRequest.class, boolean.class},
			mockHttpServletRequest, false);

		Assert.assertEquals(organization.getLogoId(), image.getImageId());
	}

	private void _testGetImageWithPrivateLayoutIconWithoutViewPermission()
		throws Exception {

		long iconImageId = _addUnviewableLayoutIconImageId(_addGroup(), true);

		MockHttpServletRequest mockHttpServletRequest =
			_createImageMockHttpServletRequest(
				iconImageId, WebServerServletTokenUtil.getToken(iconImageId));

		mockHttpServletRequest.setPathInfo("/journal/article");

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> ReflectionTestUtil.invoke(
				_webServerServlet, "getImage",
				new Class<?>[] {HttpServletRequest.class, boolean.class},
				mockHttpServletRequest, false));
	}

	private void _testGetImageWithPrivateLayoutSetLogoWithoutViewPermission()
		throws Exception {

		Group group = _addGroup();

		_addLayout(group, true);

		_updateGroupToPrivateSite(group);

		Assert.assertEquals(
			1, _layoutLocalService.getLayoutsCount(group, true));

		long logoId = _addPrivateLayoutSetLogoId(group);

		MockHttpServletRequest mockHttpServletRequest =
			_createImageMockHttpServletRequest(
				logoId, WebServerServletTokenUtil.getToken(logoId));

		mockHttpServletRequest.setPathInfo("/journal/article");

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> ReflectionTestUtil.invoke(
				_webServerServlet, "getImage",
				new Class<?>[] {HttpServletRequest.class, boolean.class},
				mockHttpServletRequest, false));
	}

	private void _testGetImageWithPublicLayoutIconWithoutViewPermission()
		throws Exception {

		long iconImageId = _addUnviewableLayoutIconImageId(_addGroup(), false);

		MockHttpServletRequest mockHttpServletRequest =
			_createImageMockHttpServletRequest(
				iconImageId, WebServerServletTokenUtil.getToken(iconImageId));

		mockHttpServletRequest.setPathInfo("/journal/article");

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> ReflectionTestUtil.invoke(
				_webServerServlet, "getImage",
				new Class<?>[] {HttpServletRequest.class, boolean.class},
				mockHttpServletRequest, false));
	}

	private void _testGetImageWithPublicLayoutSetLogo() throws Exception {
		long logoId = _addPublicLayoutSetLogoId(_addGroup());

		MockHttpServletRequest mockHttpServletRequest =
			_createImageMockHttpServletRequest(
				logoId, WebServerServletTokenUtil.getToken(logoId));

		mockHttpServletRequest.setPathInfo("/journal/article");

		Assert.assertNotNull(
			ReflectionTestUtil.invoke(
				_webServerServlet, "getImage",
				new Class<?>[] {HttpServletRequest.class, boolean.class},
				mockHttpServletRequest, false));
	}

	private void _testGetImageWithPublicLayoutSetLogoWithoutViewPermission()
		throws Exception {

		Group group = _addGroup();

		Layout layout = _addLayout(group, false);

		_removeLayoutGuestViewPermission(layout.getPlid());

		_updateGroupToPrivateSite(group);

		Assert.assertEquals(
			1, _layoutLocalService.getLayoutsCount(group, false));

		long logoId = _addPublicLayoutSetLogoId(group);

		MockHttpServletRequest mockHttpServletRequest =
			_createImageMockHttpServletRequest(
				logoId, WebServerServletTokenUtil.getToken(logoId));

		mockHttpServletRequest.setPathInfo("/journal/article");

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> ReflectionTestUtil.invoke(
				_webServerServlet, "getImage",
				new Class<?>[] {HttpServletRequest.class, boolean.class},
				mockHttpServletRequest, false));
	}

	private void _testService(String requestURI) throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.USER, TestPropsValues.getUser());
		mockHttpServletRequest.setRequestURI(requestURI);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_webServerServlet.service(
			mockHttpServletRequest, mockHttpServletResponse);

		String contentDisposition = mockHttpServletResponse.getHeader(
			HttpHeaders.CONTENT_DISPOSITION);

		Assert.assertTrue(
			contentDisposition.startsWith(
				HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT));

		Assert.assertEquals(
			HttpServletResponse.SC_OK, mockHttpServletResponse.getStatus());
	}

	private void _testServiceGroupIdUUID(String extension, String mimeType)
		throws Exception {

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + StringPool.PERIOD + extension,
			mimeType, TestDataConstants.TEST_BYTE_ARRAY, null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_testService(
			StringBundler.concat(
				"/", fileEntry.getGroupId(), "/", fileEntry.getUuid()));
	}

	private void _testServiceImagePreview(
			byte[] bytes, String contentType, String extension,
			Map<String, String> parameters)
		throws Exception {

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + StringPool.PERIOD + extension,
			contentType, bytes, null, null, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, _user);
		mockHttpServletRequest.setParameters(parameters);
		mockHttpServletRequest.setRequestURI(
			StringBundler.concat(
				"/", fileEntry.getGroupId(), "/", fileEntry.getUuid()));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_webServerServlet.service(
			mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertArrayEquals(
			bytes, mockHttpServletResponse.getContentAsByteArray());

		_removeResourcePermission(
			fileEntry.getFileEntryId(), RoleConstants.GUEST,
			ActionKeys.DOWNLOAD);

		mockHttpServletResponse = new MockHttpServletResponse();

		_webServerServlet.service(
			mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			HttpServletResponse.SC_NOT_FOUND,
			mockHttpServletResponse.getStatus());
	}

	private void _testServicePortletFileEntry(String mimeType)
		throws Exception {

		FileEntry fileEntry = PortletFileRepositoryUtil.addPortletFileEntry(
			_group.getGroupId(), TestPropsValues.getUserId(),
			WebServerServletTest.class.getName(), _group.getGroupId(),
			"TEST_PORTLET", DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			TestDataConstants.TEST_BYTE_ARRAY,
			RandomTestUtil.randomString() + ".html", mimeType, false);

		_testService(
			StringBundler.concat(
				"/portlet_file_entry/", _group.getGroupId(), "/test.html/",
				fileEntry.getUuid()));
	}

	private void _testServiceWithoutTrailingSlash(String servletPath)
		throws Exception {

		MockHttpServletResponse expectedMockHttpServletResponse =
			_serviceServletPathRequest(
				servletPath + StringPool.SLASH, servletPath);
		MockHttpServletResponse actualMockHttpServletResponse =
			_serviceServletPathRequest(servletPath, servletPath);

		Assert.assertEquals(
			expectedMockHttpServletResponse.getStatus(),
			actualMockHttpServletResponse.getStatus());
	}

	private void _updateGroupToPrivateSite(Group group) throws Exception {
		_groupLocalService.updateGroup(
			group.getGroupId(), group.getParentGroupId(), group.getNameMap(),
			group.getDescriptionMap(), GroupConstants.TYPE_SITE_PRIVATE,
			group.getTypeSettings(), group.isManualMembership(),
			group.getMembershipRestriction(), group.getFriendlyURL(),
			group.isInheritContent(), group.isActive(),
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	@DeleteAfterTestRun
	private final List<Group> _groups = new ArrayList<>();

	@DeleteAfterTestRun
	private Image _image;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutSetLocalService _layoutSetLocalService;

	@Inject
	private OrganizationLocalService _organizationLocalService;

	@DeleteAfterTestRun
	private final List<Organization> _organizations = new ArrayList<>();

	@DeleteAfterTestRun
	private User _regularUser;

	@Inject
	private RepositoryLocalService _repositoryLocalService;

	@DeleteAfterTestRun
	private User _siteAdminUser;

	private User _user;

	@DeleteAfterTestRun
	private final List<User> _users = new ArrayList<>();

	private final WebServerServlet _webServerServlet = new WebServerServlet();

}