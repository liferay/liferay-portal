/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.runtime.node.test;

import com.liferay.ai.hub.cell.client.AIHubClient;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.concurrent.NoticeableExecutorService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.WorkflowInstanceLink;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.service.WorkflowInstanceLinkLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.workflow.WorkflowDefinition;
import com.liferay.portal.kernel.workflow.WorkflowHandler;
import com.liferay.portal.kernel.workflow.WorkflowHandlerRegistryUtil;
import com.liferay.portal.kernel.workflow.WorkflowInstance;
import com.liferay.portal.kernel.workflow.WorkflowInstanceManager;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.workflow.kaleo.runtime.node.NodeExecutor;
import com.liferay.portal.workflow.manager.WorkflowDefinitionManager;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Carolina Barbosa
 */
@FeatureFlag("LPD-62272")
@RunWith(Arquillian.class)
public class AIHubAgentNodeExecutorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_aiHubCellConfigured = true;

		Class<?> clazz = getClass();

		ClassLoader classLoader = clazz.getClassLoader();

		_workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				FileUtil.getBytes(
					classLoader.getResourceAsStream(
						"com/liferay/portal/workflow/kaleo/dependencies" +
							"/ai-hub-agent-workflow-definition.json")),
				TestPropsValues.getCompanyId(), null,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				TestPropsValues.getUserId());

		Bundle bundle = FrameworkUtil.getBundle(clazz);

		BundleContext bundleContext = bundle.getBundleContext();

		_serviceRegistration = bundleContext.registerService(
			(Class<WorkflowHandler<?>>)(Class<?>)WorkflowHandler.class,
			(WorkflowHandler)ProxyUtil.newProxyInstance(
				WorkflowHandler.class.getClassLoader(),
				new Class<?>[] {WorkflowHandler.class},
				(proxy, method, args) -> {
					if (Objects.equals(method.getName(), "getClassName")) {
						return clazz.getName();
					}

					if (Objects.equals(
							method.getName(), "getWorkflowDefinitionLink")) {

						return _workflowDefinitionLinkLocalService.
							updateWorkflowDefinitionLink(
								TestPropsValues.getUserId(),
								TestPropsValues.getCompanyId(), 0,
								clazz.getName(), 0, 0,
								_workflowDefinition.getName(), 1);
					}

					if (Objects.equals(
							method.getName(), "startWorkflowInstance")) {

						_workflowInstanceLinkLocalService.startWorkflowInstance(
							TestPropsValues.getCompanyId(), 0, (Long)args[2],
							clazz.getName(), (Long)args[3],
							(Map<String, Serializable>)args[5]);
					}

					return null;
				}),
			HashMapDictionaryBuilder.put(
				"model.class.name=", clazz.getName()
			).build());
	}

	@After
	public void tearDown() {
		_serviceRegistration.unregister();
	}

	@Test
	public void testDoExecute() throws Exception {
		List<Object[]> argsList = new ArrayList<>();
		List<Callable<?>> callables = new ArrayList<>();
		List<String> methodNames = new ArrayList<>();

		try (AutoCloseable autoCloseable1 =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					_nodeExecutor, "_aiHubClient",
					_getAIHubClient(argsList, methodNames));
			AutoCloseable autoCloseable2 =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					_nodeExecutor, "_noticeableExecutorService",
					_getNoticeableExecutorService(callables))) {

			ServiceContext serviceContext = new ServiceContext();

			serviceContext.setPortalURL(RandomTestUtil.randomString());

			try (SafeCloseable safeCloseable =
					FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
						false, "LPD-108682")) {

				_startWorkflowInstance(callables, 1, serviceContext);
			}

			Assert.assertEquals(
				"postAIHubAgentInstanceAsUser", methodNames.get(0));

			Object[] args = argsList.get(0);

			_assertArgs(args);
			Assert.assertEquals(serviceContext.getPortalURL(), args[4]);
			Assert.assertEquals(120000, args[5]);
			Assert.assertEquals(TestPropsValues.getUserId(), args[6]);

			try (SafeCloseable safeCloseable =
					FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
						true, "LPD-108682")) {

				_startWorkflowInstance(callables, 2, serviceContext);
			}

			Assert.assertEquals(
				"postAIHubAgentInstanceAsServiceAccount", methodNames.get(1));

			args = argsList.get(1);

			_assertArgs(args);
			Assert.assertEquals(120000, args[4]);
			Assert.assertEquals(Arrays.toString(args), 5, args.length);

			_aiHubCellConfigured = false;

			try (SafeCloseable safeCloseable =
					FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
						true, "LPD-108682")) {

				_startWorkflowInstance(callables, 3, serviceContext);
			}

			Assert.assertEquals(
				"postAIHubAgentInstanceAsUser", methodNames.get(2));

			args = argsList.get(2);

			_assertArgs(args);
			Assert.assertEquals(serviceContext.getPortalURL(), args[4]);
			Assert.assertEquals(120000, args[5]);
			Assert.assertEquals(TestPropsValues.getUserId(), args[6]);

			Assert.assertEquals(argsList.toString(), 3, argsList.size());
		}
	}

	private void _assertArgs(Object[] args) throws Exception {
		Assert.assertEquals("L_FIX_SPELLING_AND_GRAMMAR", args[0]);
		Assert.assertFalse((boolean)args[1]);
		Assert.assertEquals(TestPropsValues.getCompanyId(), args[2]);
		Assert.assertNotNull(args[3]);
	}

	private AIHubClient _getAIHubClient(
		List<Object[]> argsList, List<String> methodNames) {

		return (AIHubClient)ProxyUtil.newProxyInstance(
			AIHubClient.class.getClassLoader(),
			new Class<?>[] {AIHubClient.class},
			(proxy, method, args) -> {
				String methodName = method.getName();

				if (Objects.equals(methodName, "isAIHubCellConfigured")) {
					return _aiHubCellConfigured;
				}

				if (methodName.startsWith("postAIHubAgentInstanceAs")) {
					argsList.add(args);
					methodNames.add(methodName);

					return JSONUtil.put("output", _OUTPUT);
				}

				return null;
			});
	}

	private NoticeableExecutorService _getNoticeableExecutorService(
		List<Callable<?>> callables) {

		return (NoticeableExecutorService)ProxyUtil.newProxyInstance(
			NoticeableExecutorService.class.getClassLoader(),
			new Class<?>[] {NoticeableExecutorService.class},
			(proxy, method, args) -> {
				if (Objects.equals(method.getName(), "submit")) {
					callables.add((Callable<?>)args[0]);
				}

				return null;
			});
	}

	private void _startWorkflowInstance(
			List<Callable<?>> callables, long classPK,
			ServiceContext serviceContext)
		throws Exception {

		callables.clear();

		Class<?> clazz = getClass();

		WorkflowHandlerRegistryUtil.startWorkflowInstance(
			TestPropsValues.getCompanyId(), 0, TestPropsValues.getUserId(),
			clazz.getName(), classPK, null, serviceContext);

		WorkflowInstanceLink workflowInstanceLink =
			_workflowInstanceLinkLocalService.getWorkflowInstanceLink(
				TestPropsValues.getCompanyId(), 0, clazz.getName(), classPK);

		WorkflowInstance workflowInstance =
			_workflowInstanceManager.getWorkflowInstance(
				TestPropsValues.getCompanyId(),
				workflowInstanceLink.getWorkflowInstanceId());

		Assert.assertFalse(workflowInstance.isComplete());

		Callable<?> callable = callables.get(0);

		callable.call();

		workflowInstance = _workflowInstanceManager.getWorkflowInstance(
			TestPropsValues.getCompanyId(),
			workflowInstanceLink.getWorkflowInstanceId());

		Assert.assertTrue(workflowInstance.isComplete());

		Map<String, Serializable> workflowContext =
			workflowInstance.getWorkflowContext();

		Assert.assertEquals(_OUTPUT, workflowContext.get("output"));

		Assert.assertEquals(callables.toString(), 1, callables.size());
	}

	private static final String _OUTPUT = RandomTestUtil.randomString();

	private boolean _aiHubCellConfigured;

	@Inject(
		filter = "component.name=com.liferay.portal.workflow.kaleo.runtime.internal.node.AIHubAgentNodeExecutor"
	)
	private NodeExecutor _nodeExecutor;

	private ServiceRegistration<WorkflowHandler<?>> _serviceRegistration;
	private WorkflowDefinition _workflowDefinition;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

	@Inject
	private WorkflowDefinitionManager _workflowDefinitionManager;

	@Inject
	private WorkflowInstanceLinkLocalService _workflowInstanceLinkLocalService;

	@Inject
	private WorkflowInstanceManager _workflowInstanceManager;

}