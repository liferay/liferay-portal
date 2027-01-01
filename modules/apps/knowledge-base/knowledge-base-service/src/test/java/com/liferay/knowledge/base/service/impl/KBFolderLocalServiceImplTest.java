/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.knowledge.base.service.impl;

import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.knowledge.base.constants.KBFolderConstants;
import com.liferay.knowledge.base.exception.NoSuchFolderException;
import com.liferay.knowledge.base.model.KBFolder;
import com.liferay.knowledge.base.service.persistence.KBFolderPersistence;
import com.liferay.knowledge.base.util.KnowledgeBaseUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class KBFolderLocalServiceImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_userLocalService.getUser(Mockito.anyLong())
		).thenReturn(
			Mockito.mock(User.class)
		);

		ReflectionTestUtil.setFieldValue(
			_kbFolderLocalServiceImpl, "_userLocalService", _userLocalService);

		Mockito.when(
			_classNameLocalService.getClassNameId(
				KBFolderConstants.getClassName())
		).thenReturn(
			_CLASS_NAME_ID
		);

		ReflectionTestUtil.setFieldValue(
			_kbFolderLocalServiceImpl, "_classNameLocalService",
			_classNameLocalService);

		ReflectionTestUtil.setFieldValue(
			_kbFolderLocalServiceImpl, "counterLocalService",
			Mockito.mock(CounterLocalService.class));

		Mockito.when(
			_kbFolderPersistence.create(Mockito.anyLong())
		).thenReturn(
			_kbFolder
		);

		Mockito.when(
			_kbFolderPersistence.update(_kbFolder)
		).thenReturn(
			_kbFolder
		);

		ReflectionTestUtil.setFieldValue(
			_kbFolderLocalServiceImpl, "kbFolderPersistence",
			_kbFolderPersistence);

		ReflectionTestUtil.setFieldValue(
			_kbFolderLocalServiceImpl, "_resourceLocalService",
			Mockito.mock(ResourceLocalService.class));
	}

	@Test
	public void testAddKBFolder() throws Exception {
		try (MockedStatic<KnowledgeBaseUtil> knowledgeBaseUtilMockedStatic =
				Mockito.mockStatic(KnowledgeBaseUtil.class)) {

			long groupId = RandomTestUtil.randomLong();

			KBFolder parentKBFolder = _mockKBFolder(groupId);

			Assert.assertSame(
				_kbFolder,
				_addKBFolder(groupId, parentKBFolder.getKbFolderId()));

			KBFolder otherGroupKBFolder = _mockKBFolder(groupId + 1);

			try {
				_addKBFolder(groupId, otherGroupKBFolder.getKbFolderId());

				Assert.fail();
			}
			catch (NoSuchFolderException noSuchFolderException) {
				Assert.assertEquals(
					String.format(
						"No KB folder with KB folder ID %s found in group %s",
						otherGroupKBFolder.getKbFolderId(), groupId),
					noSuchFolderException.getMessage());
			}
		}
	}

	private KBFolder _addKBFolder(long groupId, long parentResourcePrimKey)
		throws PortalException {

		return _kbFolderLocalServiceImpl.addKBFolder(
			null, RandomTestUtil.randomLong(), groupId, _CLASS_NAME_ID,
			parentResourcePrimKey, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), new ServiceContext());
	}

	private KBFolder _mockKBFolder(long groupId) {
		KBFolder kbFolder = Mockito.mock(KBFolder.class);

		Mockito.when(
			kbFolder.getGroupId()
		).thenReturn(
			groupId
		);

		long kbFolderId = RandomTestUtil.randomLong();

		Mockito.when(
			kbFolder.getKbFolderId()
		).thenReturn(
			kbFolderId
		);

		Mockito.when(
			_kbFolderPersistence.fetchByPrimaryKey(kbFolderId)
		).thenReturn(
			kbFolder
		);

		return kbFolder;
	}

	private static final long _CLASS_NAME_ID = RandomTestUtil.randomLong();

	private final ClassNameLocalService _classNameLocalService = Mockito.mock(
		ClassNameLocalService.class);
	private final KBFolder _kbFolder = Mockito.mock(KBFolder.class);
	private final KBFolderLocalServiceImpl _kbFolderLocalServiceImpl =
		new KBFolderLocalServiceImpl();
	private final KBFolderPersistence _kbFolderPersistence = Mockito.mock(
		KBFolderPersistence.class);
	private final UserLocalService _userLocalService = Mockito.mock(
		UserLocalService.class);

}