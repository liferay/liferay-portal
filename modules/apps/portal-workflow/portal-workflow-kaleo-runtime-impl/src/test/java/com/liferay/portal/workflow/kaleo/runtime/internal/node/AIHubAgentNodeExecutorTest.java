/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.runtime.internal.node;

import com.liferay.ai.hub.cell.authorization.AIHubCellAuthorizationTokenProvider;
import com.liferay.petra.concurrent.NoticeableExecutorService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowNodeManager;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.workflow.kaleo.model.KaleoInstanceToken;
import com.liferay.portal.workflow.kaleo.model.KaleoNode;
import com.liferay.portal.workflow.kaleo.model.KaleoTransition;
import com.liferay.portal.workflow.kaleo.runtime.ExecutionContext;
import com.liferay.portal.workflow.kaleo.service.KaleoNodeSettingLocalService;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;

import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Iliyan Peychev
 */
public class AIHubAgentNodeExecutorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_setUpAIHubCellAuthorizationTokenProvider();
		_setUpHttp();
		_setUpJSONFactory();
		_setUpKaleoInstanceToken();
		_setUpKaleoNode();
		_setUpKaleoNodeSettingLocalService();
		_setUpNoticeableExecutorService();
		_setUpPortal();
		_setUpWorkflowNodeManager();
	}

	@Test
	public void testDoExecute() throws Exception {

		// Service context of another type

		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setPortalURL("http://localhost:9081");

		_testDoExecute(
			null, serviceContext,
			HashMapBuilder.<String, Serializable>put(
				WorkflowConstants.CONTEXT_SERVICE_CONTEXT,
				RandomTestUtil.randomString()
			).build());

		// Service context with a portal URL

		_testDoExecute(
			"http://localhost:9081/portal/o/mcp", new ServiceContext(),
			HashMapBuilder.<String, Serializable>put(
				WorkflowConstants.CONTEXT_SERVICE_CONTEXT, serviceContext
			).build());

		// Service context without a portal URL

		_testDoExecute(
			null, serviceContext,
			HashMapBuilder.<String, Serializable>put(
				WorkflowConstants.CONTEXT_SERVICE_CONTEXT, new ServiceContext()
			).build());

		// Without a service context

		_testDoExecute(null, serviceContext, new HashMap<>());
	}

	private void _setUpAIHubCellAuthorizationTokenProvider() throws Exception {
		Mockito.when(
			_aiHubCellAuthorizationTokenProvider.
				getMCPAuthorizationTokenJSONObject(
					Mockito.anyLong(), Mockito.any(), Mockito.anyLong())
		).thenReturn(
			_jsonFactory.createJSONObject()
		);

		ReflectionTestUtil.setFieldValue(
			_aiHubAgentNodeExecutor, "_aiHubCellAuthorizationTokenProvider",
			_aiHubCellAuthorizationTokenProvider);
	}

	private void _setUpHttp() throws Exception {
		Http http = Mockito.mock(Http.class);

		Mockito.when(
			http.URLtoString(Mockito.any(Http.Options.class))
		).thenAnswer(
			invocationOnMock -> {
				Http.Options options = invocationOnMock.getArgument(0);

				Http.Response response = options.getResponse();

				response.setResponseCode(200);

				return StringPool.BLANK;
			}
		);

		ReflectionTestUtil.setFieldValue(
			_aiHubAgentNodeExecutor, "_http", http);
	}

	private void _setUpJSONFactory() {
		ReflectionTestUtil.setFieldValue(
			_aiHubAgentNodeExecutor, "_jsonFactory", _jsonFactory);
	}

	private void _setUpKaleoInstanceToken() {
		Mockito.when(
			_kaleoInstanceToken.getCompanyId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		Mockito.when(
			_kaleoInstanceToken.getUserId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);
	}

	private void _setUpKaleoNode() throws Exception {
		Mockito.when(
			_kaleoNode.getDefaultKaleoTransition()
		).thenReturn(
			Mockito.mock(KaleoTransition.class)
		);
	}

	private void _setUpKaleoNodeSettingLocalService() {
		ReflectionTestUtil.setFieldValue(
			_aiHubAgentNodeExecutor, "_kaleoNodeSettingLocalService",
			Mockito.mock(KaleoNodeSettingLocalService.class));
	}

	private void _setUpNoticeableExecutorService() {
		NoticeableExecutorService noticeableExecutorService = Mockito.mock(
			NoticeableExecutorService.class);

		Mockito.when(
			noticeableExecutorService.submit(Mockito.any(Callable.class))
		).thenAnswer(
			invocationOnMock -> {
				Callable<?> callable = invocationOnMock.getArgument(0);

				callable.call();

				return null;
			}
		);

		ReflectionTestUtil.setFieldValue(
			_aiHubAgentNodeExecutor, "_noticeableExecutorService",
			noticeableExecutorService);
	}

	private void _setUpPortal() {
		Portal portal = Mockito.mock(Portal.class);

		Mockito.when(
			portal.getPathContext()
		).thenReturn(
			"/portal"
		);

		ReflectionTestUtil.setFieldValue(
			_aiHubAgentNodeExecutor, "_portal", portal);
	}

	private void _setUpWorkflowNodeManager() {
		ReflectionTestUtil.setFieldValue(
			_aiHubAgentNodeExecutor, "_workflowNodeManager",
			_workflowNodeManager);
	}

	private void _testDoExecute(
			String expectedMCPServerURL, ServiceContext serviceContext,
			Map<String, Serializable> workflowContext)
		throws Exception {

		Mockito.clearInvocations(
			_aiHubCellAuthorizationTokenProvider, _workflowNodeManager);

		_aiHubAgentNodeExecutor.doExecute(
			_kaleoNode,
			new ExecutionContext(
				_kaleoInstanceToken, workflowContext, serviceContext),
			new ArrayList<>());

		Mockito.verify(
			_aiHubCellAuthorizationTokenProvider
		).getMCPAuthorizationTokenJSONObject(
			_kaleoInstanceToken.getCompanyId(), expectedMCPServerURL,
			_kaleoInstanceToken.getUserId()
		);

		Mockito.verify(
			_workflowNodeManager
		).completeWorkflowNode(
			_kaleoInstanceToken.getCompanyId(), _kaleoInstanceToken.getUserId(),
			_kaleoInstanceToken.getKaleoInstanceTokenId(), null,
			workflowContext, false
		);
	}

	private final AIHubAgentNodeExecutor _aiHubAgentNodeExecutor =
		new AIHubAgentNodeExecutor();
	private final AIHubCellAuthorizationTokenProvider
		_aiHubCellAuthorizationTokenProvider = Mockito.mock(
			AIHubCellAuthorizationTokenProvider.class);
	private final JSONFactory _jsonFactory = new JSONFactoryImpl();
	private final KaleoInstanceToken _kaleoInstanceToken = Mockito.mock(
		KaleoInstanceToken.class);
	private final KaleoNode _kaleoNode = Mockito.mock(KaleoNode.class);
	private final WorkflowNodeManager _workflowNodeManager = Mockito.mock(
		WorkflowNodeManager.class);

}