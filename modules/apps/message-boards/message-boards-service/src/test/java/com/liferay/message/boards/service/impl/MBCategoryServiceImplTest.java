/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.message.boards.service.impl;

import com.liferay.message.boards.exception.NoSuchCategoryException;
import com.liferay.message.boards.model.MBCategory;
import com.liferay.message.boards.model.impl.MBCategoryImpl;
import com.liferay.message.boards.service.MBCategoryLocalService;
import com.liferay.message.boards.service.persistence.MBCategoryPersistence;
import com.liferay.petra.function.UnsafeSupplier;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class MBCategoryServiceImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_mbCategoryServiceImpl, "_categoryModelResourcePermission",
			_categoryModelResourcePermission);

		ReflectionTestUtil.setFieldValue(
			_mbCategoryServiceImpl, "mbCategoryLocalService",
			_mbCategoryLocalService);

		ReflectionTestUtil.setFieldValue(
			_mbCategoryServiceImpl, "mbCategoryPersistence",
			_mbCategoryPersistence);
	}

	@Test
	public void testAddCategory() throws Exception {
		long groupId = RandomTestUtil.randomLong();

		MBCategory otherGroupMBCategory = _mockMBCategory(groupId + 1);

		_testAddCategory(
			otherGroupMBCategory.getCategoryId(),
			() -> _addMBCategory(
				groupId, otherGroupMBCategory.getCategoryId()));
		_testAddCategory(
			otherGroupMBCategory.getCategoryId(),
			() -> _addMBCategoryWithMailingList(
				groupId, otherGroupMBCategory.getCategoryId()));

		Mockito.verifyNoInteractions(_mbCategoryLocalService);

		MBCategory mbCategory = _mockMBCategory(groupId);

		Assert.assertSame(
			_mbCategory, _addMBCategory(groupId, mbCategory.getCategoryId()));
		Assert.assertSame(
			_mbCategory,
			_addMBCategoryWithMailingList(groupId, mbCategory.getCategoryId()));

		PrincipalException principalException1 = new PrincipalException();

		Mockito.doThrow(
			principalException1
		).when(
			_categoryModelResourcePermission
		).check(
			Mockito.any(), Mockito.eq(otherGroupMBCategory.getCategoryId()),
			Mockito.eq(ActionKeys.ADD_CATEGORY)
		);

		try {
			_addMBCategory(groupId, otherGroupMBCategory.getCategoryId());

			Assert.fail();
		}
		catch (PrincipalException principalException2) {
			Assert.assertSame(principalException1, principalException2);
		}
	}

	private MBCategory _addMBCategory(long groupId, long parentCategoryId)
		throws PortalException {

		return _mbCategoryServiceImpl.addCategory(
			null, parentCategoryId, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), _createServiceContext(groupId));
	}

	private MBCategory _addMBCategoryWithMailingList(
			long groupId, long parentCategoryId)
		throws PortalException {

		return _mbCategoryServiceImpl.addCategory(
			null, parentCategoryId, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), null, null, null, null, 0, false,
			null, null, 0, null, false, null, 0, false, null, null, false,
			false, _createServiceContext(groupId));
	}

	private ServiceContext _createServiceContext(long groupId) {
		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setScopeGroupId(groupId);

		return serviceContext;
	}

	private MBCategory _mockMBCategory(long groupId) throws Exception {
		MBCategory mbCategory = new MBCategoryImpl();

		mbCategory.setCategoryId(RandomTestUtil.randomLong());
		mbCategory.setGroupId(groupId);

		Mockito.when(
			_mbCategoryPersistence.findByPrimaryKey(mbCategory.getCategoryId())
		).thenReturn(
			mbCategory
		);

		return mbCategory;
	}

	private void _testAddCategory(
			long parentCategoryId,
			UnsafeSupplier<MBCategory, PortalException> unsafeSupplier)
		throws Exception {

		try {
			unsafeSupplier.get();

			Assert.fail();
		}
		catch (NoSuchCategoryException noSuchCategoryException) {
			Assert.assertEquals(
				"{categoryId=" + parentCategoryId + "}",
				noSuchCategoryException.getMessage());
		}
	}

	private final ModelResourcePermission<?> _categoryModelResourcePermission =
		Mockito.mock(ModelResourcePermission.class);
	private final MBCategory _mbCategory = new MBCategoryImpl();
	private final MBCategoryLocalService _mbCategoryLocalService = Mockito.mock(
		MBCategoryLocalService.class, invocationOnMock -> _mbCategory);
	private final MBCategoryPersistence _mbCategoryPersistence = Mockito.mock(
		MBCategoryPersistence.class);

	private final MBCategoryServiceImpl _mbCategoryServiceImpl =
		new MBCategoryServiceImpl() {

			@Override
			public PermissionChecker getPermissionChecker() {
				return Mockito.mock(PermissionChecker.class);
			}

			@Override
			public long getUserId() {
				return RandomTestUtil.randomLong();
			}

		};

}