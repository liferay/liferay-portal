/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.sidecar;

import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.search.elasticsearch9.internal.configuration.ElasticsearchConfigurationWrapper;
import com.liferay.portal.search.elasticsearch9.internal.connection.ElasticsearchClientResolver;
import com.liferay.portal.search.elasticsearch9.internal.connection.ElasticsearchConnectionManager;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.osgi.framework.BundleContext;

/**
 * @author Shuyang Zhou
 */
public class SidecarManagerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testActivate() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		SidecarManager sidecarManager = new SidecarManager() {

			@Override
			protected void applyConfigurations() {
				Assert.assertNull(
					bundleContext.getServiceReference(
						ElasticsearchClientResolver.class));
			}

		};

		sidecarManager.elasticsearchConfigurationWrapper =
			new ElasticsearchConfigurationWrapper();

		ElasticsearchConnectionManager elasticsearchConnectionManager =
			new ElasticsearchConnectionManager();

		sidecarManager.elasticsearchConnectionManager =
			elasticsearchConnectionManager;

		sidecarManager.activate(bundleContext);

		Assert.assertSame(
			elasticsearchConnectionManager,
			bundleContext.getService(
				bundleContext.getServiceReference(
					ElasticsearchClientResolver.class)));

		sidecarManager.deactivate();

		Assert.assertNull(
			bundleContext.getServiceReference(
				ElasticsearchClientResolver.class));
	}

}