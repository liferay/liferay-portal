/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.adaptive.media.image.internal.validator.test;

import com.liferay.adaptive.media.image.mime.type.AMImageMimeTypeProvider;
import com.liferay.adaptive.media.image.validator.AMImageValidator;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.repository.model.FileVersion;
import com.liferay.portal.kernel.repository.model.FileVersionWrapper;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.PrefsPropsUtil;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.PortletPreferences;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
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

	@Before
	public void setUp() {
		_portletPreferences = PrefsPropsUtil.getPreferences();

		_imageMagickEnabled = _portletPreferences.getValue(
			PropsKeys.IMAGEMAGICK_ENABLED, null);
	}

	@After
	public void tearDown() throws Exception {
		if (_imageMagickEnabled == null) {
			_portletPreferences.reset(PropsKeys.IMAGEMAGICK_ENABLED);
		}
		else {
			_portletPreferences.setValue(
				PropsKeys.IMAGEMAGICK_ENABLED, _imageMagickEnabled);
		}

		_portletPreferences.store();
	}

	@Test
	public void testIsProcessingSupported() throws Exception {
		_setImageMagickEnabled(false);

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				_getConfigurationTemporarySwapper("image/webp")) {

			for (String mimeType :
					_amImageMimeTypeProvider.getSupportedMimeTypes()) {

				if (mimeType.equals(ContentTypes.IMAGE_SVG_XML) ||
					mimeType.equals("image/webp")) {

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

		_setImageMagickEnabled(true);

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				_getConfigurationTemporarySwapper()) {

			Assert.assertFalse(
				_amImageValidator.isProcessingSupported(
					_getFileVersion("image/webp")));
		}

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				_getConfigurationTemporarySwapper("image/webp")) {

			for (String mimeType :
					_amImageMimeTypeProvider.getSupportedMimeTypes()) {

				if (mimeType.equals(ContentTypes.IMAGE_SVG_XML)) {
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
		_setImageMagickEnabled(false);

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				_getConfigurationTemporarySwapper("image/webp")) {

			for (String mimeType :
					_amImageMimeTypeProvider.getSupportedMimeTypes()) {

				if (mimeType.equals("image/webp")) {
					Assert.assertFalse(
						_amImageValidator.isValid(_getFileVersion(mimeType)));
				}
				else {
					Assert.assertTrue(
						_amImageValidator.isValid(_getFileVersion(mimeType)));
				}
			}
		}

		_setImageMagickEnabled(true);

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				_getConfigurationTemporarySwapper()) {

			Assert.assertFalse(
				_amImageValidator.isValid(_getFileVersion("image/webp")));
		}

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				_getConfigurationTemporarySwapper("image/webp")) {

			for (String mimeType :
					_amImageMimeTypeProvider.getSupportedMimeTypes()) {

				Assert.assertTrue(
					_amImageValidator.isValid(_getFileVersion(mimeType)));
			}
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

	private void _setImageMagickEnabled(boolean enabled) throws Exception {
		_portletPreferences.setValue(
			PropsKeys.IMAGEMAGICK_ENABLED, String.valueOf(enabled));

		_portletPreferences.store();
	}

	@Inject
	private AMImageMimeTypeProvider _amImageMimeTypeProvider;

	@Inject
	private AMImageValidator _amImageValidator;

	private String _imageMagickEnabled;
	private PortletPreferences _portletPreferences;

}