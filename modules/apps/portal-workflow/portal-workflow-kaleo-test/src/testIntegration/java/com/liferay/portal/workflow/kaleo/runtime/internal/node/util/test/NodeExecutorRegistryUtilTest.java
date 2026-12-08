/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.runtime.internal.node.util.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.workflow.kaleo.model.KaleoNode;
import com.liferay.portal.workflow.kaleo.runtime.ExecutionContext;
import com.liferay.portal.workflow.kaleo.runtime.graph.PathElement;
import com.liferay.portal.workflow.kaleo.runtime.node.NodeExecutor;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Feliphe Marinho
 */
@RunWith(Arquillian.class)
public class NodeExecutorRegistryUtilTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testGetNodeExecutor() throws Exception {
		String key = RandomTestUtil.randomString();

		NodeExecutor nodeExecutor = new NodeExecutor() {

			@Override
			public boolean enter(
				KaleoNode currentKaleoNode, ExecutionContext executionContext) {

				return true;
			}

			@Override
			public void execute(
				KaleoNode currentKaleoNode, ExecutionContext executionContext,
				List<PathElement> remainingPathElements) {
			}

			@Override
			public void exit(
				KaleoNode currentKaleoNode, ExecutionContext executionContext,
				List<PathElement> remainingPathElements) {
			}

			@Override
			public String getKey() {
				return key;
			}

		};

		Bundle bundle = FrameworkUtil.getBundle(
			NodeExecutorRegistryUtilTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		ServiceRegistration<NodeExecutor> serviceRegistration =
			bundleContext.registerService(
				NodeExecutor.class, nodeExecutor, null);

		try {
			Class<?> clazz = _nodeExecutor.getClass();

			Assert.assertSame(
				nodeExecutor,
				ReflectionTestUtil.invoke(
					Class.forName(
						"com.liferay.portal.workflow.kaleo.runtime.internal." +
							"node.util.NodeExecutorRegistryUtil",
						true, clazz.getClassLoader()),
					"getNodeExecutor", new Class<?>[] {String.class}, key));
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	@Inject(
		filter = "component.name=com.liferay.portal.workflow.kaleo.runtime.internal.node.StateNodeExecutor"
	)
	private NodeExecutor _nodeExecutor;

}