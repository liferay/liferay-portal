/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.my.subscriptions.web.internal.util;

import com.liferay.asset.kernel.AssetRendererFactoryRegistryUtil;
import com.liferay.asset.kernel.model.AssetRenderer;
import com.liferay.asset.kernel.model.AssetRendererFactory;
import com.liferay.message.boards.model.MBMessage;
import com.liferay.message.boards.service.MBMessageLocalServiceUtil;
import com.liferay.portal.kernel.comment.Comment;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Locale;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Jan Brychta
 */
public class MySubscriptionsUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetAssetRenderer() throws Exception {
		try (MockedStatic<MBMessageLocalServiceUtil>
				mbMessageLocalServiceUtilMockedStatic = Mockito.mockStatic(
					MBMessageLocalServiceUtil.class);
			MockedStatic<AssetRendererFactoryRegistryUtil>
				assetRendererFactoryRegistryUtilMockedStatic =
					Mockito.mockStatic(
						AssetRendererFactoryRegistryUtil.class)) {

			MBMessage mbMessage = Mockito.mock(MBMessage.class);

			AssetRendererFactory<?> assetRendererFactory = Mockito.mock(
				AssetRendererFactory.class);

			AssetRenderer<?> assetRenderer = Mockito.mock(AssetRenderer.class);

			long classPK = RandomTestUtil.randomLong();

			Mockito.doReturn(
				assetRenderer
			).when(
				assetRendererFactory
			).getAssetRenderer(
				classPK
			);

			String className = RandomTestUtil.randomString();

			assetRendererFactoryRegistryUtilMockedStatic.when(
				() ->
					AssetRendererFactoryRegistryUtil.
						getAssetRendererFactoryByClassName(className)
			).thenReturn(
				assetRendererFactory
			);

			Mockito.when(
				mbMessage.getClassName()
			).thenReturn(
				className
			);

			Mockito.when(
				mbMessage.getClassPK()
			).thenReturn(
				classPK
			);

			long messageId = RandomTestUtil.randomLong();

			mbMessageLocalServiceUtilMockedStatic.when(
				() -> MBMessageLocalServiceUtil.getMessage(messageId)
			).thenReturn(
				mbMessage
			);

			Assert.assertSame(
				assetRenderer,
				MySubscriptionsUtil.getAssetRenderer(
					Comment.class.getName(), messageId));
		}
	}

	@Test
	public void testGetTitleText() throws Exception {

		// With title

		LanguageUtil languageUtil = new LanguageUtil();

		Language language = Mockito.mock(Language.class);

		Mockito.when(
			language.format(
				Mockito.eq(_locale), Mockito.eq("comment-thread-on-x"),
				Mockito.any(Object.class))
		).thenAnswer(
			invocationOnMock ->
				"Comment Thread on " + invocationOnMock.getArgument(2)
		);

		languageUtil.setLanguage(language);

		String title = RandomTestUtil.randomString();

		Assert.assertEquals(
			"Comment Thread on " + title,
			MySubscriptionsUtil.getTitleText(
				_locale, Comment.class.getName(), RandomTestUtil.randomLong(),
				title));

		// Without title

		long classPK = RandomTestUtil.randomLong();

		try (MockedStatic<GroupLocalServiceUtil>
				groupLocalServiceUtilMockedStatic = Mockito.mockStatic(
					GroupLocalServiceUtil.class)) {

			groupLocalServiceUtilMockedStatic.when(
				() -> GroupLocalServiceUtil.fetchGroup(classPK)
			).thenReturn(
				null
			);

			Assert.assertEquals(
				String.valueOf(classPK),
				MySubscriptionsUtil.getTitleText(
					_locale, Comment.class.getName(), classPK, null));
		}
	}

	private static final Locale _locale = LocaleUtil.getDefault();

}