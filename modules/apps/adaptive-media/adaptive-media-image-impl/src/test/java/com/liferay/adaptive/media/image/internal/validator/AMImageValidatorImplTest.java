/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.adaptive.media.image.internal.validator;

import com.liferay.adaptive.media.AMAttribute;
import com.liferay.adaptive.media.AdaptiveMedia;
import com.liferay.adaptive.media.image.internal.scaler.AMDefaultImageScaler;
import com.liferay.adaptive.media.image.mime.type.AMImageMimeTypeProvider;
import com.liferay.adaptive.media.image.scaler.AMImageScaler;
import com.liferay.adaptive.media.image.scaler.AMImageScalerRegistry;
import com.liferay.adaptive.media.image.service.AMImageEntryLocalService;
import com.liferay.document.library.configuration.DLFileEntryConfigurationProvider;
import com.liferay.dynamic.data.mapping.service.DDMStructureLocalService;
import com.liferay.portal.kernel.repository.model.FileVersion;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Adolfo Pérez
 */
public class AMImageValidatorImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		Mockito.when(
			_adaptiveMedia.getValue(
				AMAttribute.getConfigurationUuidAMAttribute())
		).thenReturn(
			RandomTestUtil.randomString()
		);

		_amImageValidatorImpl.setAMImageEntryLocalService(
			_amImageEntryLocalService);
	}

	@Test
	public void testIsProcessingRequiredWhenContentPresent() {
		Mockito.when(
			_amImageEntryLocalService.hasAMImageEntryContent(
				Mockito.anyString(), Mockito.any(FileVersion.class))
		).thenReturn(
			true
		);

		Mockito.doReturn(
			true
		).when(
			_amImageValidatorImpl
		).isValid(
			Mockito.any(FileVersion.class)
		);

		Assert.assertFalse(
			_amImageValidatorImpl.isProcessingRequired(
				_adaptiveMedia, Mockito.mock(FileVersion.class)));

		_verifyAMImageEntryLocalServiceMock();
	}

	@Test
	public void testIsProcessingRequiredWhenFileVersionNotValid() {
		Mockito.when(
			_amImageEntryLocalService.hasAMImageEntryContent(
				Mockito.anyString(), Mockito.any(FileVersion.class))
		).thenReturn(
			false
		);

		Mockito.doReturn(
			false
		).when(
			_amImageValidatorImpl
		).isValid(
			Mockito.any(FileVersion.class)
		);

		Assert.assertFalse(
			_amImageValidatorImpl.isProcessingRequired(
				_adaptiveMedia, Mockito.mock(FileVersion.class)));
	}

	@Test
	public void testIsProcessingRequiredWhenNoContentPresent() {
		Mockito.when(
			_amImageEntryLocalService.hasAMImageEntryContent(
				Mockito.anyString(), Mockito.any(FileVersion.class))
		).thenReturn(
			false
		);

		Mockito.doReturn(
			true
		).when(
			_amImageValidatorImpl
		).isValid(
			Mockito.any(FileVersion.class)
		);

		Assert.assertTrue(
			_amImageValidatorImpl.isProcessingRequired(
				_adaptiveMedia, Mockito.mock(FileVersion.class)));

		_verifyAMImageEntryLocalServiceMock();
	}

	@Test
	public void testIsValid() {
		AMImageMimeTypeProvider amImageMimeTypeProvider = Mockito.mock(
			AMImageMimeTypeProvider.class);

		Mockito.when(
			amImageMimeTypeProvider.isMimeTypeSupported(Mockito.anyString())
		).thenReturn(
			true
		);

		ReflectionTestUtil.setFieldValue(
			_amImageValidatorImpl, "_amImageMimeTypeProvider",
			amImageMimeTypeProvider);

		ReflectionTestUtil.setFieldValue(
			_amImageValidatorImpl, "_ddmStructureLocalService",
			Mockito.mock(DDMStructureLocalService.class));

		DLFileEntryConfigurationProvider dlFileEntryConfigurationProvider =
			Mockito.mock(DLFileEntryConfigurationProvider.class);

		Mockito.when(
			dlFileEntryConfigurationProvider.
				getGroupPreviewableProcessorMaxSize(Mockito.anyLong())
		).thenReturn(
			-1L
		);

		ReflectionTestUtil.setFieldValue(
			_amImageValidatorImpl, "_dlFileEntryConfigurationProvider",
			dlFileEntryConfigurationProvider);

		ReflectionTestUtil.setFieldValue(
			_amImageValidatorImpl, "_portal", Mockito.mock(Portal.class));

		_testIsValid(Mockito.mock(AMImageScaler.class), true, "image/webp");
		_testIsValid(new AMDefaultImageScaler(), false, "image/webp");
		_testIsValid(new AMDefaultImageScaler(), true, ContentTypes.IMAGE_JPEG);
	}

	private void _testIsValid(
		AMImageScaler amImageScaler, boolean expected, String mimeType) {

		AMImageScalerRegistry amImageScalerRegistry = Mockito.mock(
			AMImageScalerRegistry.class);

		Mockito.when(
			amImageScalerRegistry.getAMImageScaler(mimeType)
		).thenReturn(
			amImageScaler
		);

		ReflectionTestUtil.setFieldValue(
			_amImageValidatorImpl, "_amImageScalerRegistry",
			amImageScalerRegistry);

		FileVersion fileVersion = Mockito.mock(FileVersion.class);

		Mockito.when(
			fileVersion.getMimeType()
		).thenReturn(
			mimeType
		);

		Assert.assertEquals(
			expected, _amImageValidatorImpl.isValid(fileVersion));
	}

	private void _verifyAMImageEntryLocalServiceMock() {
		Mockito.verify(
			_amImageEntryLocalService, Mockito.times(1)
		).hasAMImageEntryContent(
			Mockito.anyString(), Mockito.any(FileVersion.class)
		);
	}

	private final AdaptiveMedia<Object> _adaptiveMedia = Mockito.mock(
		AdaptiveMedia.class);
	private final AMImageEntryLocalService _amImageEntryLocalService =
		Mockito.mock(AMImageEntryLocalService.class);
	private final AMImageValidatorImpl _amImageValidatorImpl = Mockito.spy(
		new AMImageValidatorImpl());

}