/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.category.property.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.category.property.model.AssetCategoryProperty;
import com.liferay.asset.category.property.service.AssetCategoryPropertyLocalService;
import com.liferay.asset.category.property.service.AssetCategoryPropertyService;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class AssetCategoryPropertyServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		AssetVocabulary assetVocabulary = AssetTestUtil.addVocabulary(
			_group.getGroupId());

		_assetCategory = AssetTestUtil.addCategory(
			_group.getGroupId(), assetVocabulary.getVocabularyId());
	}

	@Test
	@TestInfo("LPD-120975")
	public void testUpdateCategoryProperty() throws Exception {
		AssetCategoryProperty assetCategoryProperty =
			_assetCategoryPropertyLocalService.addCategoryProperty(
				TestPropsValues.getUserId(), _assetCategory.getCategoryId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, AssetCategory.class.getName(), ResourceConstants.SCOPE_GROUP,
			String.valueOf(_group.getGroupId()), ActionKeys.UPDATE);

		User user = UserTestUtil.addGroupUser(
			_group, RoleConstants.SITE_MEMBER);

		_userLocalService.addRoleUser(role.getRoleId(), user.getUserId());

		User otherUser = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			// Another user

			AssertUtils.assertFailure(
				PrincipalException.class, null,
				() -> _assetCategoryPropertyService.updateCategoryProperty(
					otherUser.getUserId(),
					assetCategoryProperty.getCategoryPropertyId(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString()));

			_assertUserId(
				assetCategoryProperty.getCategoryPropertyId(),
				TestPropsValues.getUserId());

			// No user

			String key = RandomTestUtil.randomString();
			String value = RandomTestUtil.randomString();

			AssetCategoryProperty updatedAssetCategoryProperty =
				_assetCategoryPropertyService.updateCategoryProperty(
					assetCategoryProperty.getCategoryPropertyId(), key, value);

			Assert.assertEquals(key, updatedAssetCategoryProperty.getKey());
			Assert.assertEquals(value, updatedAssetCategoryProperty.getValue());

			_assertUserId(
				assetCategoryProperty.getCategoryPropertyId(),
				TestPropsValues.getUserId());

			// Current user

			_assetCategoryPropertyService.updateCategoryProperty(
				user.getUserId(), assetCategoryProperty.getCategoryPropertyId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString());

			_assertUserId(
				assetCategoryProperty.getCategoryPropertyId(),
				user.getUserId());
		}
	}

	private void _assertUserId(long categoryPropertyId, long userId)
		throws Exception {

		AssetCategoryProperty assetCategoryProperty =
			_assetCategoryPropertyLocalService.getAssetCategoryProperty(
				categoryPropertyId);

		Assert.assertEquals(userId, assetCategoryProperty.getUserId());
	}

	private AssetCategory _assetCategory;

	@Inject
	private AssetCategoryPropertyLocalService
		_assetCategoryPropertyLocalService;

	@Inject
	private AssetCategoryPropertyService _assetCategoryPropertyService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private UserLocalService _userLocalService;

}