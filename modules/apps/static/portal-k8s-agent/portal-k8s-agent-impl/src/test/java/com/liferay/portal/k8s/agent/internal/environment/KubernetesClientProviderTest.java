/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.internal.environment;

import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import io.fabric8.kubernetes.client.Config;

import java.io.File;

import java.nio.file.Files;
import java.nio.file.Path;

import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * @author Brian Greenwald
 */
public class KubernetesClientProviderTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		File serviceAccountFile = temporaryFolder.newFolder();

		_serviceAccountPath = serviceAccountFile.toPath();

		Files.write(
			_serviceAccountPath.resolve("ca.crt"),
			RandomTestUtil.randomBytes());

		String namespace = RandomTestUtil.randomString();

		Files.write(
			_serviceAccountPath.resolve("namespace"), namespace.getBytes());

		Files.write(
			_serviceAccountPath.resolve("token"), RandomTestUtil.randomBytes());
	}

	@Test
	public void testKubernetesClientProviderWhenKubernetesServiceHostIsIPv6() {
		Map<String, String> environmentVariables = HashMapBuilder.put(
			"KUBERNETES_SERVICE_HOST", "fd00::1"
		).put(
			"KUBERNETES_SERVICE_PORT", "6443"
		).build();

		KubernetesClientProvider kubernetesClientProvider =
			new KubernetesClientProvider(
				environmentVariables, _serviceAccountPath);

		Config config = ReflectionTestUtil.getFieldValue(
			kubernetesClientProvider, "_config");

		Assert.assertEquals("https://[fd00::1]:6443", config.getMasterUrl());
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private Path _serviceAccountPath;

}