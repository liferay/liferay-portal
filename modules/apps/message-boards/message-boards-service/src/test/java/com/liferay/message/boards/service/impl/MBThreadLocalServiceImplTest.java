/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.message.boards.service.impl;

import com.liferay.message.boards.exception.NoSuchCategoryException;
import com.liferay.message.boards.model.MBCategory;
import com.liferay.message.boards.model.MBThread;
import com.liferay.message.boards.model.impl.MBCategoryImpl;
import com.liferay.message.boards.model.impl.MBThreadImpl;
import com.liferay.message.boards.service.persistence.MBCategoryPersistence;
import com.liferay.message.boards.service.persistence.MBMessagePersistence;
import com.liferay.message.boards.service.persistence.MBThreadPersistence;
import com.liferay.portal.kernel.search.Indexer;
import com.liferay.portal.kernel.search.IndexerRegistryUtil;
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
public class MBThreadLocalServiceImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_mbThread.setThreadId(RandomTestUtil.randomLong());
		_mbThread.setGroupId(RandomTestUtil.randomLong());

		Mockito.when(
			_mbThreadPersistence.findByPrimaryKey(_mbThread.getThreadId())
		).thenReturn(
			_mbThread
		);

		Mockito.when(
			_mbThreadPersistence.update(_mbThread)
		).thenReturn(
			_mbThread
		);

		ReflectionTestUtil.setFieldValue(
			_mbThreadLocalServiceImpl, "mbThreadPersistence",
			_mbThreadPersistence);

		ReflectionTestUtil.setFieldValue(
			_mbThreadLocalServiceImpl, "_mbCategoryPersistence",
			_mbCategoryPersistence);
		ReflectionTestUtil.setFieldValue(
			_mbThreadLocalServiceImpl, "_mbMessagePersistence",
			Mockito.mock(MBMessagePersistence.class));
	}

	@Test
	public void testMoveThread() throws Exception {
		try (MockedStatic<IndexerRegistryUtil> indexerRegistryUtilMockedStatic =
				Mockito.mockStatic(IndexerRegistryUtil.class)) {

			indexerRegistryUtilMockedStatic.when(
				() -> IndexerRegistryUtil.nullSafeGetIndexer(MBThread.class)
			).thenReturn(
				Mockito.mock(Indexer.class)
			);

			MBCategory mbCategory = _mockMBCategory(_mbThread.getGroupId());

			_mbThreadLocalServiceImpl.moveThread(
				_mbThread.getGroupId(), mbCategory.getCategoryId(),
				_mbThread.getThreadId());

			Assert.assertEquals(
				mbCategory.getCategoryId(), _mbThread.getCategoryId());

			MBCategory otherGroupMBCategory = _mockMBCategory(
				_mbThread.getGroupId() + 1);

			try {
				_mbThreadLocalServiceImpl.moveThread(
					_mbThread.getGroupId(),
					otherGroupMBCategory.getCategoryId(),
					_mbThread.getThreadId());

				Assert.fail();
			}
			catch (NoSuchCategoryException noSuchCategoryException) {
				Assert.assertEquals(
					"{categoryId=" + otherGroupMBCategory.getCategoryId() + "}",
					noSuchCategoryException.getMessage());
			}

			long missingCategoryId = RandomTestUtil.randomLong();
			NoSuchCategoryException noSuchCategoryException1 =
				new NoSuchCategoryException();

			Mockito.when(
				_mbCategoryPersistence.findByPrimaryKey(missingCategoryId)
			).thenThrow(
				noSuchCategoryException1
			);

			try {
				_mbThreadLocalServiceImpl.moveThread(
					_mbThread.getGroupId(), missingCategoryId,
					_mbThread.getThreadId());

				Assert.fail();
			}
			catch (NoSuchCategoryException noSuchCategoryException2) {
				Assert.assertSame(
					noSuchCategoryException1, noSuchCategoryException2);
			}

			Assert.assertEquals(
				mbCategory.getCategoryId(), _mbThread.getCategoryId());
		}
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

	private final MBCategoryPersistence _mbCategoryPersistence = Mockito.mock(
		MBCategoryPersistence.class);
	private final MBThread _mbThread = new MBThreadImpl();
	private final MBThreadLocalServiceImpl _mbThreadLocalServiceImpl =
		new MBThreadLocalServiceImpl();
	private final MBThreadPersistence _mbThreadPersistence = Mockito.mock(
		MBThreadPersistence.class);

}