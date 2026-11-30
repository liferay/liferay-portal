/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.adaptive.media.image.internal.validator.test;

import com.liferay.adaptive.media.image.mime.type.AMImageMimeTypeProvider;
import com.liferay.adaptive.media.image.validator.AMImageValidator;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.image.ImageMagick;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.repository.model.FileVersion;
import com.liferay.portal.kernel.repository.model.FileVersionWrapper;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Adolfo Pérez
 */
@RunWith(Arquillian.class)
public class AMImageValidatorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testIsProcessingSupported() throws Exception {
		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				_getConfigurationTemporarySwapper("image/webp")) {

			for (String mimeType :
					_amImageMimeTypeProvider.getSupportedMimeTypes()) {

				if (mimeType.equals(ContentTypes.IMAGE_SVG_XML) ||
					(mimeType.equals("image/webp") &&
					 !_imageMagick.isEnabled())) {

					Assert.assertFalse(
						_amImageValidator.isProcessingSupported(
							_getFileVersion(mimeType)));
				}
				else {
					Assert.assertTrue(
						_amImageValidator.isProcessingSupported(
							_getFileVersion(mimeType)));
				}
			}
		}
	}

	@Test
	public void testIsValid() throws Exception {
		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				_getConfigurationTemporarySwapper("image/webp")) {

			for (String mimeType :
					_amImageMimeTypeProvider.getSupportedMimeTypes()) {

				if (mimeType.equals("image/webp") &&
					!_imageMagick.isEnabled()) {

					Assert.assertFalse(
						_amImageValidator.isValid(_getFileVersion(mimeType)));
				}
				else {
					Assert.assertTrue(
						_amImageValidator.isValid(_getFileVersion(mimeType)));
				}
			}
		}

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				_getConfigurationTemporarySwapper()) {

			Assert.assertFalse(
				_amImageValidator.isValid(_getFileVersion("image/webp")));
		}
	}

	private ConfigurationTemporarySwapper _getConfigurationTemporarySwapper(
			String... mimeTypes)
		throws Exception {

		return new ConfigurationTemporarySwapper(
			"com.liferay.adaptive.media.image.internal.configuration." +
				"AMImageMagickConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"mimeTypes", mimeTypes
			).build());
	}

	private FileVersion _getFileVersion(String mimeType) {
		return new FileVersionWrapper(null) {

			@Override
			public long getCompanyId() {
				return 0;
			}

			@Override
			public String getFileName() {
				return "test";
			}

			@Override
			public long getFileVersionId() {
				return 0;
			}

			@Override
			public long getGroupId() {
				return 0;
			}

			@Override
			public String getMimeType() {
				return mimeType;
			}

			@Override
			public long getSize() {
				return 1;
			}

		};
	}

	@Inject
	private AMImageMimeTypeProvider _amImageMimeTypeProvider;

	@Inject
	private AMImageValidator _amImageValidator;

	@Inject
	private ImageMagick _imageMagick;

}