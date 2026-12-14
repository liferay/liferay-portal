/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.service.LayoutSetService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Víctor Galán
 */
@RunWith(Arquillian.class)
public class LayoutSetServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo("LPD-120857")
	public void testUpdateFaviconFileEntryId() throws Exception {
		_testUpdateFaviconFileEntryId();
		_testUpdateFaviconFileEntryIdWithExistingFaviconFileEntryFromDifferentGroup();
		_testUpdateFaviconFileEntryIdWithFileEntryFromDifferentGroup();
		_testUpdateFaviconFileEntryIdWithGuestFileEntryFromDifferentGroup();
	}

	private FileEntry _addFileEntry(boolean addGuestPermissions, Group group)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setAddGuestPermissions(addGuestPermissions);

		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), ContentTypes.IMAGE_PNG,
			RandomTestUtil.randomBytes(), null, null, null, serviceContext);
	}

	private void _testUpdateFaviconFileEntryId() throws Exception {
		Group group = GroupTestUtil.addGroup();

		FileEntry fileEntry = _addFileEntry(false, group);

		User user = UserTestUtil.addGroupAdminUser(group);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_layoutSetService.updateFaviconFileEntryId(
				group.getGroupId(), false, fileEntry.getFileEntryId());
		}

		LayoutSet layoutSet = _layoutSetLocalService.getLayoutSet(
			group.getGroupId(), false);

		Assert.assertEquals(
			fileEntry.getFileEntryId(), layoutSet.getFaviconFileEntryId());
	}

	private void _testUpdateFaviconFileEntryIdWithExistingFaviconFileEntryFromDifferentGroup()
		throws Exception {

		FileEntry fileEntry = _addFileEntry(false, GroupTestUtil.addGroup());
		Group group = GroupTestUtil.addGroup();

		_layoutSetLocalService.updateFaviconFileEntryId(
			group.getGroupId(), false, fileEntry.getFileEntryId());

		User user = UserTestUtil.addGroupAdminUser(group);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_layoutSetService.updateFaviconFileEntryId(
				group.getGroupId(), false, fileEntry.getFileEntryId());
		}

		LayoutSet layoutSet = _layoutSetLocalService.getLayoutSet(
			group.getGroupId(), false);

		Assert.assertEquals(
			fileEntry.getFileEntryId(), layoutSet.getFaviconFileEntryId());
	}

	private void _testUpdateFaviconFileEntryIdWithFileEntryFromDifferentGroup()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		FileEntry fileEntry = _addFileEntry(false, GroupTestUtil.addGroup());

		User user = UserTestUtil.addGroupAdminUser(group);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _layoutSetService.updateFaviconFileEntryId(
					group.getGroupId(), false, fileEntry.getFileEntryId()));
		}

		LayoutSet layoutSet = _layoutSetLocalService.getLayoutSet(
			group.getGroupId(), false);

		Assert.assertEquals(0, layoutSet.getFaviconFileEntryId());
	}

	private void _testUpdateFaviconFileEntryIdWithGuestFileEntryFromDifferentGroup()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		FileEntry fileEntry = _addFileEntry(true, GroupTestUtil.addGroup());

		User user = UserTestUtil.addGroupAdminUser(group);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_layoutSetService.updateFaviconFileEntryId(
				group.getGroupId(), false, fileEntry.getFileEntryId());
		}

		LayoutSet layoutSet = _layoutSetLocalService.getLayoutSet(
			group.getGroupId(), false);

		Assert.assertEquals(
			fileEntry.getFileEntryId(), layoutSet.getFaviconFileEntryId());
	}

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private LayoutSetLocalService _layoutSetLocalService;

	@Inject
	private LayoutSetService _layoutSetService;

}