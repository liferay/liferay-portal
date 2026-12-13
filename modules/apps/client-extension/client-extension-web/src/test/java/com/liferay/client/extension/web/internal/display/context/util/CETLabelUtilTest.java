/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.client.extension.web.internal.display.context.util;

import com.liferay.client.extension.constants.ClientExtensionEntryConstants;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Locale;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Brian Wulbern
 */
public class CETLabelUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		LanguageUtil languageUtil = new LanguageUtil();

		Language language = Mockito.mock(Language.class);

		Mockito.when(
			language.get(
				Mockito.any(Locale.class), Mockito.anyString(),
				Mockito.anyString())
		).thenAnswer(
			invocation -> {
				String key = invocation.getArgument(1);

				if (key.equals("help-custom-element")) {
					return _HELP_LABEL;
				}

				return invocation.getArgument(2);
			}
		);

		languageUtil.setLanguage(language);
	}

	@Test
	@TestInfo("LPD-119245")
	public void testGetHelpLabel() {
		Assert.assertEquals(
			_HELP_LABEL,
			CETLabelUtil.getHelpLabel(
				LocaleUtil.US,
				ClientExtensionEntryConstants.TYPE_CUSTOM_ELEMENT));

		String type = "<b>" + RandomTestUtil.randomString() + "</b>";

		Assert.assertEquals("", CETLabelUtil.getHelpLabel(LocaleUtil.US, type));
	}

	private static final String _HELP_LABEL = RandomTestUtil.randomString();

}