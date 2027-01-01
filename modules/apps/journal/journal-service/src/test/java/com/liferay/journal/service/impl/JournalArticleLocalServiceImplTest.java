/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.service.impl;

import com.liferay.journal.exception.InvalidFolderException;
import com.liferay.journal.internal.validation.JournalArticleModelValidator;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.model.JournalFolder;
import com.liferay.journal.model.impl.JournalArticleImpl;
import com.liferay.journal.model.impl.JournalFolderImpl;
import com.liferay.journal.service.JournalFolderLocalService;
import com.liferay.journal.service.persistence.JournalArticlePersistence;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.validation.ModelValidator;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Shuyang Zhou
 */
public class JournalArticleLocalServiceImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		_frameworkUtilMockedStatic.when(
			() -> FrameworkUtil.getBundle(Mockito.any())
		).thenReturn(
			bundleContext.getBundle()
		);
	}

	@AfterClass
	public static void tearDownClass() {
		_frameworkUtilMockedStatic.close();
	}

	@Before
	public void setUp() {
		JournalArticleModelValidator journalArticleModelValidator =
			new JournalArticleModelValidator();

		ReflectionTestUtil.setFieldValue(
			journalArticleModelValidator, "_journalFolderLocalService",
			_journalFolderLocalService);

		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		_serviceRegistration = bundleContext.registerService(
			ModelValidator.class, journalArticleModelValidator,
			MapUtil.singletonDictionary(
				"model.class.name", JournalArticle.class.getName()));

		ReflectionTestUtil.setFieldValue(
			_journalArticleLocalServiceImpl, "journalArticlePersistence",
			Mockito.mock(JournalArticlePersistence.class));
	}

	@After
	public void tearDown() {
		_serviceRegistration.unregister();
	}

	@Test
	public void testMoveArticle() throws Exception {
		long groupId = RandomTestUtil.randomLong();

		JournalFolder journalFolder = _mockJournalFolder(groupId);

		Assert.assertSame(
			_journalArticle,
			_journalArticleLocalServiceImpl.moveArticle(
				groupId, RandomTestUtil.randomString(),
				journalFolder.getFolderId(), null));

		JournalFolder otherGroupJournalFolder = _mockJournalFolder(groupId + 1);

		try {
			_journalArticleLocalServiceImpl.moveArticle(
				groupId, RandomTestUtil.randomString(),
				otherGroupJournalFolder.getFolderId(), null);

			Assert.fail();
		}
		catch (InvalidFolderException invalidFolderException) {
			Assert.assertSame(
				otherGroupJournalFolder, invalidFolderException.getFolder());
			Assert.assertEquals(
				"folder-cannot-be-moved-to-another-site",
				invalidFolderException.getMessageKey());
		}
	}

	private JournalFolder _mockJournalFolder(long groupId) throws Exception {
		JournalFolder journalFolder = new JournalFolderImpl();

		journalFolder.setFolderId(RandomTestUtil.randomLong());
		journalFolder.setGroupId(groupId);

		Mockito.when(
			_journalFolderLocalService.getFolder(journalFolder.getFolderId())
		).thenReturn(
			journalFolder
		);

		return journalFolder;
	}

	private static final MockedStatic<FrameworkUtil>
		_frameworkUtilMockedStatic = Mockito.mockStatic(FrameworkUtil.class);

	private final JournalArticle _journalArticle = new JournalArticleImpl();

	private final JournalArticleLocalServiceImpl
		_journalArticleLocalServiceImpl = new JournalArticleLocalServiceImpl() {

			@Override
			public JournalArticle getArticle(long groupId, String articleId) {
				return _journalArticle;
			}

			@Override
			public JournalArticle getLatestArticle(
				long groupId, String articleId) {

				return _journalArticle;
			}

			@Override
			protected void validateDDMStructureId(
				long groupId, long folderId, long ddmStructureId) {
			}

		};

	private final JournalFolderLocalService _journalFolderLocalService =
		Mockito.mock(JournalFolderLocalService.class);
	private ServiceRegistration<?> _serviceRegistration;

}