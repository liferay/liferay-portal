/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.categories.admin.web.internal.display.context;

import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.model.AssetVocabularyConstants;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Jürgen Kappler
 */
public class AssetCategoriesDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, Mockito.mock(ThemeDisplay.class));

		_assetCategoriesDisplayContext = new AssetCategoriesDisplayContext(
			mockHttpServletRequest, null, null);
	}

	@Test
	@TestInfo("LPD-119260")
	public void testGetSelectedLanguageId() {
		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(Mockito.mock(Language.class));

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, Mockito.mock(ThemeDisplay.class));
		mockHttpServletRequest.setParameter(
			"languageId", RandomTestUtil.randomString());

		AssetCategoriesDisplayContext assetCategoriesDisplayContext =
			new AssetCategoriesDisplayContext(
				mockHttpServletRequest, null, null);

		AssetCategory assetCategory = Mockito.mock(AssetCategory.class);

		Mockito.when(
			assetCategory.getDefaultLanguageId()
		).thenReturn(
			"en_US"
		);

		Assert.assertEquals(
			"en_US",
			assetCategoriesDisplayContext.getSelectedLanguageId(assetCategory));
	}

	@Test
	public void testIsExternalReferenceCodeInputDisabled() {
		Assert.assertFalse(
			_assetCategoriesDisplayContext.isExternalReferenceCodeInputDisabled(
				null));

		AssetVocabulary vocabulary = Mockito.mock(AssetVocabulary.class);

		Assert.assertFalse(
			_assetCategoriesDisplayContext.isExternalReferenceCodeInputDisabled(
				vocabulary));

		Mockito.when(
			vocabulary.getExternalReferenceCode()
		).thenReturn(
			AssetVocabularyConstants.EXTERNAL_REFERENCE_CODE_TOPIC
		);

		Assert.assertTrue(
			_assetCategoriesDisplayContext.isExternalReferenceCodeInputDisabled(
				vocabulary));

		AssetVocabulary systemVocabulary = Mockito.mock(AssetVocabulary.class);

		Mockito.when(
			systemVocabulary.isSystem()
		).thenReturn(
			true
		);

		Assert.assertTrue(
			_assetCategoriesDisplayContext.isExternalReferenceCodeInputDisabled(
				systemVocabulary));
	}

	@Test
	public void testIsSystemVocabulary() {
		Assert.assertFalse(
			_assetCategoriesDisplayContext.isSystemVocabulary(null));

		AssetVocabulary vocabulary = Mockito.mock(AssetVocabulary.class);

		Mockito.when(
			vocabulary.isSystem()
		).thenReturn(
			true
		);

		Assert.assertTrue(
			_assetCategoriesDisplayContext.isSystemVocabulary(vocabulary));

		Mockito.when(
			vocabulary.isSystem()
		).thenReturn(
			false
		);

		Assert.assertFalse(
			_assetCategoriesDisplayContext.isSystemVocabulary(vocabulary));
	}

	@Test
	public void testIsVisibilityTypeDisabled() {
		Assert.assertFalse(
			_assetCategoriesDisplayContext.isVisibilityTypeDisabled(null));
		Assert.assertFalse(
			_isVisibilityTypeDisabled(
				AssetVocabularyConstants.VISIBILITY_TYPE_EMPTY));
		Assert.assertTrue(
			_isVisibilityTypeDisabled(
				AssetVocabularyConstants.VISIBILITY_TYPE_INTERNAL));
		Assert.assertTrue(
			_isVisibilityTypeDisabled(
				AssetVocabularyConstants.VISIBILITY_TYPE_PUBLIC));

		AssetVocabulary vocabulary = Mockito.mock(AssetVocabulary.class);

		Mockito.when(
			vocabulary.getVisibilityType()
		).thenReturn(
			AssetVocabularyConstants.VISIBILITY_TYPE_EMPTY
		);

		Mockito.when(
			vocabulary.isSystem()
		).thenReturn(
			true
		);

		Assert.assertTrue(
			_assetCategoriesDisplayContext.isVisibilityTypeDisabled(
				vocabulary));
	}

	@Test
	public void testIsVisibilityTypeInternalChecked() {
		Assert.assertFalse(
			_assetCategoriesDisplayContext.isVisibilityTypeInternalChecked(
				null));

		AssetVocabulary vocabulary = Mockito.mock(AssetVocabulary.class);

		Mockito.when(
			vocabulary.getVisibilityType()
		).thenReturn(
			AssetVocabularyConstants.VISIBILITY_TYPE_PUBLIC
		);

		Assert.assertFalse(
			_assetCategoriesDisplayContext.isVisibilityTypeInternalChecked(
				vocabulary));

		Mockito.when(
			vocabulary.getVisibilityType()
		).thenReturn(
			AssetVocabularyConstants.VISIBILITY_TYPE_INTERNAL
		);

		Assert.assertTrue(
			_assetCategoriesDisplayContext.isVisibilityTypeInternalChecked(
				vocabulary));
	}

	@Test
	public void testIsVisibilityTypePublicChecked() {
		Assert.assertTrue(
			_assetCategoriesDisplayContext.isVisibilityTypePublicChecked(null));

		AssetVocabulary vocabulary = Mockito.mock(AssetVocabulary.class);

		Mockito.when(
			vocabulary.getVisibilityType()
		).thenReturn(
			AssetVocabularyConstants.VISIBILITY_TYPE_INTERNAL
		);

		Assert.assertFalse(
			_assetCategoriesDisplayContext.isVisibilityTypePublicChecked(
				vocabulary));

		Mockito.when(
			vocabulary.getVisibilityType()
		).thenReturn(
			AssetVocabularyConstants.VISIBILITY_TYPE_PUBLIC
		);

		Assert.assertTrue(
			_assetCategoriesDisplayContext.isVisibilityTypePublicChecked(
				vocabulary));
	}

	private boolean _isVisibilityTypeDisabled(int visibilityType) {
		AssetVocabulary vocabulary = Mockito.mock(AssetVocabulary.class);

		Mockito.when(
			vocabulary.getVisibilityType()
		).thenReturn(
			visibilityType
		);

		return _assetCategoriesDisplayContext.isVisibilityTypeDisabled(
			vocabulary);
	}

	private AssetCategoriesDisplayContext _assetCategoriesDisplayContext;

}