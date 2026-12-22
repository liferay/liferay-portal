/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.cms.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.headless.cms.client.dto.v1_0.AssetCreator;
import com.liferay.headless.cms.client.pagination.Page;
import com.liferay.headless.cms.client.pagination.Pagination;
import com.liferay.headless.cms.client.resource.v1_0.AssetCreatorResource;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author David Reyes
 */
@RunWith(Arquillian.class)
public class AssetCreatorResourceTest extends BaseAssetCreatorResourceTestCase {

	@ClassRule
	@Rule
	public static final PermissionCheckerMethodTestRule
		permissionCheckerMethodTestRule =
			PermissionCheckerMethodTestRule.INSTANCE;

	@Override
	@Test
	public void testGetAssetCreatorsPage() throws Exception {
		super.testGetAssetCreatorsPage();

		DepotEntry depotEntry1 = _addSpaceDepotEntry();
		User user1 = UserTestUtil.addUser(
			testCompany, RandomTestUtil.randomString());

		_addObjectEntry(depotEntry1, user1);

		DepotEntry depotEntry2 = _addSpaceDepotEntry();
		User user2 = UserTestUtil.addUser(
			testCompany, RandomTestUtil.randomString());

		ObjectEntry objectEntry = _addObjectEntry(depotEntry2, user2);

		User user3 = UserTestUtil.addUser(
			testCompany, RandomTestUtil.randomString());

		_userLocalService.addGroupUser(
			depotEntry1.getGroupId(), user3.getUserId());

		Role role = _roleLocalService.getRole(
			testCompany.getCompanyId(),
			DepotRolesConstants.ASSET_LIBRARY_ADMINISTRATOR);

		_userGroupRoleLocalService.addUserGroupRoles(
			user3.getUserId(), depotEntry1.getGroupId(),
			new long[] {role.getRoleId()});

		AssetCreatorResource assetCreatorResource =
			AssetCreatorResource.builder(
			).authentication(
				user3.getEmailAddress(), user3.getPasswordUnencrypted()
			).endpoint(
				testCompany.getVirtualHostname(),
				PortalUtil.getPortalServerPort(false), "http"
			).locale(
				LocaleUtil.getDefault()
			).build();

		Page<AssetCreator> assetCreatorsPage =
			assetCreatorResource.getAssetCreatorsPage(
				null, null, Pagination.of(1, 100));

		List<Long> assetCreatorIds = TransformUtil.transform(
			assetCreatorsPage.getItems(), AssetCreator::getId);

		Assert.assertTrue(assetCreatorIds.contains(user1.getUserId()));
		Assert.assertTrue(assetCreatorIds.contains(user2.getUserId()));
		Assert.assertFalse(assetCreatorIds.contains(user3.getUserId()));

		_testGetAssetCreatorsPage_assertAssetCreators(
			assetCreatorResource.getAssetCreatorsPage(
				null,
				String.format(
					"id in (%s, %s)", user1.getUserId(), user3.getUserId()),
				Pagination.of(1, 100)),
			user1);

		_testGetAssetCreatorsPage_assertAssetCreators(
			assetCreatorResource.getAssetCreatorsPage(
				user1.getFirstName(), null, Pagination.of(1, 100)),
			user1);

		role = _roleLocalService.getRole(
			testCompany.getCompanyId(), RoleConstants.USER);

		_resourcePermissionLocalService.setResourcePermissions(
			objectEntry.getCompanyId(), objectEntry.getModelClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry.getObjectEntryId()), role.getRoleId(),
			new String[0]);

		_testGetAssetCreatorsPage_assertAssetCreators(
			assetCreatorResource.getAssetCreatorsPage(
				null, "id in (" + user2.getUserId() + ")",
				Pagination.of(1, 100)));
	}

	@Override
	protected AssetCreator testGetAssetCreatorsPage_addAssetCreator(
			AssetCreator assetCreator)
		throws Exception {

		User user = UserTestUtil.addUser(
			testCompany, RandomTestUtil.randomString());

		_addObjectEntry(_addSpaceDepotEntry(), user);

		return new AssetCreator() {
			{
				setId(user.getUserId());
				setName(user.getFullName());
			}
		};
	}

	private ObjectEntry _addObjectEntry(DepotEntry depotEntry, User user)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_WEB_CONTENT", testCompany.getCompanyId());
		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				getObjectEntryFolderByExternalReferenceCode(
					"L_CONTENTS", depotEntry.getGroupId(),
					depotEntry.getCompanyId());

		return _objectEntryLocalService.addObjectEntry(
			depotEntry.getGroupId(), user.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			objectEntryFolder.getObjectEntryFolderId(), "en_US",
			HashMapBuilder.<String, Serializable>put(
				"title_i18n",
				HashMapBuilder.put(
					"en_US", RandomTestUtil.randomString()
				).build()
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	private DepotEntry _addSpaceDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), StringUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), StringUtil.randomString()
			).build(),
			DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());
	}

	private void _testGetAssetCreatorsPage_assertAssetCreators(
		Page<AssetCreator> assetCreatorsPage, User... users) {

		List<AssetCreator> assetCreators = new ArrayList<>(
			assetCreatorsPage.getItems());

		for (int i = 0; i < users.length; i++) {
			AssetCreator assetCreator = assetCreators.get(i);

			Assert.assertEquals(
				Long.valueOf(users[i].getUserId()), assetCreator.getId());
			Assert.assertEquals(users[i].getFullName(), assetCreator.getName());
		}

		Assert.assertEquals(
			assetCreators.toString(), users.length, assetCreators.size());
	}

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}