/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.settings.rest.resource.v1_0.test;

import com.liferay.analytics.settings.rest.client.dto.v1_0.SDKConfiguration;
import com.liferay.analytics.settings.rest.manager.AnalyticsSettingsManager;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.Inject;

import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Adriano Interaminense
 */
@RunWith(Arquillian.class)
public class SDKConfigurationResourceTest
	extends BaseSDKConfigurationResourceTestCase {

	@Override
	@Test
	public void testGetSDKConfiguration() throws Exception {
		SDKConfiguration sdkConfiguration =
			sdkConfigurationResource.getSDKConfiguration();

		Assert.assertEquals("latest", sdkConfiguration.getSelectedSDKVersion());

		Assert.assertArrayEquals(
			_analyticsSettingsManager.getSDKVersions(),
			sdkConfiguration.getAvailableSDKVersions());
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetSDKConfiguration() {
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetSDKConfigurationNotFound() {
	}

	@Override
	@Test
	public void testPutSDKConfiguration() throws Exception {
		String[] sdkVersions = _analyticsSettingsManager.getSDKVersions();

		String sdkVersion = sdkVersions[0];

		try {
			sdkConfigurationResource.putSDKConfiguration(
				new SDKConfiguration() {
					{
						setSelectedSDKVersion(sdkVersion);
					}
				});

			SDKConfiguration sdkConfiguration =
				sdkConfigurationResource.getSDKConfiguration();

			Assert.assertEquals(
				sdkVersion, sdkConfiguration.getSelectedSDKVersion());

			assertHttpResponseStatusCode(
				400,
				sdkConfigurationResource.putSDKConfigurationHttpResponse(
					new SDKConfiguration() {
						{
							setSelectedSDKVersion(
								RandomTestUtil.randomString());
						}
					}));

			sdkConfiguration = sdkConfigurationResource.getSDKConfiguration();

			Assert.assertEquals(
				sdkVersion, sdkConfiguration.getSelectedSDKVersion());
		}
		finally {
			_analyticsSettingsManager.deleteCompanyConfiguration(
				testCompany.getCompanyId());
		}
	}

	@Inject
	private AnalyticsSettingsManager _analyticsSettingsManager;

}