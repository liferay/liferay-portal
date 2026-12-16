/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.internal.runtime.integration.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.DefaultWorkflowNodeSetting;
import com.liferay.portal.kernel.workflow.NoSuchWorkflowDefinitionException;
import com.liferay.portal.kernel.workflow.WorkflowDefinition;
import com.liferay.portal.kernel.workflow.WorkflowDefinitionFileException;
import com.liferay.portal.kernel.workflow.WorkflowException;
import com.liferay.portal.kernel.workflow.WorkflowNode;
import com.liferay.portal.kernel.workflow.WorkflowNodeSetting;
import com.liferay.portal.kernel.workflow.WorkflowTransition;
import com.liferay.portal.security.script.management.test.util.ScriptManagementConfigurationTestUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.workflow.constants.WorkflowDefinitionConstants;
import com.liferay.portal.workflow.kaleo.definition.exception.KaleoDefinitionValidationException;
import com.liferay.portal.workflow.kaleo.definition.util.WorkflowDefinitionContentUtil;
import com.liferay.portal.workflow.kaleo.model.KaleoDefinition;
import com.liferay.portal.workflow.kaleo.service.KaleoDefinitionLocalService;
import com.liferay.portal.workflow.manager.WorkflowDefinitionManager;

import java.io.Closeable;
import java.io.InputStream;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Marcellus Tavares
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class WorkflowDefinitionManagerTest extends BaseWorkflowManagerTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test(expected = NoSuchWorkflowDefinitionException.class)
	public void testDeleteSaveWorkflowDefinition() throws Exception {
		WorkflowDefinition workflowDefinition = _saveWorkflowDefinition();

		_workflowDefinitionManager.undeployWorkflowDefinition(
			TestPropsValues.getCompanyId(), workflowDefinition.getName(),
			TestPropsValues.getUserId(), workflowDefinition.getVersion());

		_workflowDefinitionManager.getWorkflowDefinition(
			TestPropsValues.getCompanyId(), workflowDefinition.getName(),
			workflowDefinition.getVersion());
	}

	@Test
	public void testDeployDRLWorkflowDefinition() throws Exception {
		try (Closeable closeable =
				ScriptManagementConfigurationTestUtil.saveWithCloseable(
					false)) {

			String content1 = StringUtil.replace(
				StringUtil.read(
					getResourceInputStream(
						"single-approver-site-member-workflow-definition.xml")),
				"<script-language>groovy</script-language>",
				"<script-language>drl</script-language>");

			AssertUtils.assertFailure(
				KaleoDefinitionValidationException.NotAllowedScriptLanguage.
					class,
				"DRL is not allowed",
				() -> _workflowDefinitionManager.deployWorkflowDefinition(
					content1.getBytes(), TestPropsValues.getCompanyId(), null,
					WorkflowDefinitionConstants.NAME_SINGLE_APPROVER,
					StringPool.BLANK, TestPropsValues.getUserId()));

			String content2 = StringUtil.replace(
				content1, "<script-language>drl</script-language>",
				"<script-language><![CDATA[drl]]></script-language>");

			AssertUtils.assertFailure(
				KaleoDefinitionValidationException.NotAllowedScriptLanguage.
					class,
				"DRL is not allowed",
				() -> _workflowDefinitionManager.deployWorkflowDefinition(
					content2.getBytes(), TestPropsValues.getCompanyId(), null,
					WorkflowDefinitionConstants.NAME_SINGLE_APPROVER,
					StringPool.BLANK, TestPropsValues.getUserId()));

			String content3 = StringUtil.replace(
				content1, "<name>Site Member Single Approver</name>",
				"<name>Message Board Threads and Comments Reputation " +
					"Approver</name>");

			AssertUtils.assertFailure(
				KaleoDefinitionValidationException.NotAllowedScriptLanguage.
					class,
				"DRL is not allowed",
				() -> _workflowDefinitionManager.deployWorkflowDefinition(
					content3.getBytes(), TestPropsValues.getCompanyId(), null,
					"Message Board Threads and Comments Reputation Approver",
					StringPool.BLANK, TestPropsValues.getUserId()));
		}
	}

	@Test
	public void testDeployGroovyWorkflowDefinition() throws Exception {
		try (Closeable closeable =
				ScriptManagementConfigurationTestUtil.saveWithCloseable(
					false)) {

			String content1 = StringUtil.read(
				getResourceInputStream(
					"single-approver-site-member-workflow-definition.xml"));

			AssertUtils.assertFailure(
				KaleoDefinitionValidationException.NotAllowedScriptLanguage.
					class,
				"Groovy is not allowed",
				() -> _workflowDefinitionManager.deployWorkflowDefinition(
					content1.getBytes(), TestPropsValues.getCompanyId(), null,
					WorkflowDefinitionConstants.NAME_SINGLE_APPROVER,
					StringPool.BLANK, TestPropsValues.getUserId()));

			String content2 = StringUtil.replace(
				content1, "<script-language>groovy</script-language>",
				"<script-language><![CDATA[groovy]]></script-language>");

			AssertUtils.assertFailure(
				KaleoDefinitionValidationException.NotAllowedScriptLanguage.
					class,
				"Groovy is not allowed",
				() -> _workflowDefinitionManager.deployWorkflowDefinition(
					content2.getBytes(), TestPropsValues.getCompanyId(), null,
					WorkflowDefinitionConstants.NAME_SINGLE_APPROVER,
					StringPool.BLANK, TestPropsValues.getUserId()));

			String content3 = StringUtil.replace(
				content1, "<name>Site Member Single Approver</name>",
				"<name>Message Board Threads and Comments Reputation " +
					"Approver</name>");

			AssertUtils.assertFailure(
				KaleoDefinitionValidationException.NotAllowedScriptLanguage.
					class,
				"Groovy is not allowed",
				() -> _workflowDefinitionManager.deployWorkflowDefinition(
					content3.getBytes(), TestPropsValues.getCompanyId(), null,
					"Message Board Threads and Comments Reputation Approver",
					StringPool.BLANK, TestPropsValues.getUserId()));
		}
	}

	@Test
	public void testDeployJavaWorkflowDefinition() throws Exception {
		try (Closeable closeable =
				ScriptManagementConfigurationTestUtil.saveWithCloseable(
					false)) {

			String content1 = StringUtil.replace(
				StringUtil.read(
					getResourceInputStream(
						"single-approver-site-member-workflow-definition.xml")),
				"<script-language>groovy</script-language>",
				"<script-language>java</script-language>");

			AssertUtils.assertFailure(
				KaleoDefinitionValidationException.NotAllowedScriptLanguage.
					class,
				"Java is not allowed",
				() -> _workflowDefinitionManager.deployWorkflowDefinition(
					content1.getBytes(), TestPropsValues.getCompanyId(), null,
					WorkflowDefinitionConstants.NAME_SINGLE_APPROVER,
					StringPool.BLANK, TestPropsValues.getUserId()));

			String content2 = StringUtil.replace(
				content1, "<script-language>java</script-language>",
				"<script-language><![CDATA[java]]></script-language>");

			AssertUtils.assertFailure(
				KaleoDefinitionValidationException.NotAllowedScriptLanguage.
					class,
				"Java is not allowed",
				() -> _workflowDefinitionManager.deployWorkflowDefinition(
					content2.getBytes(), TestPropsValues.getCompanyId(), null,
					WorkflowDefinitionConstants.NAME_SINGLE_APPROVER,
					StringPool.BLANK, TestPropsValues.getUserId()));

			String content3 = StringUtil.replace(
				content1, "<name>Site Member Single Approver</name>",
				"<name>Message Board Threads and Comments Reputation " +
					"Approver</name>");

			_workflowDefinitionManager.deployWorkflowDefinition(
				content3.getBytes(), TestPropsValues.getCompanyId(), null,
				"Message Board Threads and Comments Reputation Approver",
				StringPool.BLANK, TestPropsValues.getUserId());
		}
	}

	@Test
	public void testDeployWorkflowDefinitionWithAIDecisionNode()
		throws Exception {

		AssertUtils.assertFailure(
			KaleoDefinitionValidationException.MustSetIncomingTransition.class,
			"The AI Decision node must have an incoming transition",
			() -> {
				InputStream inputStream = getResourceInputStream(
					"ai-decision-node-with-no-incoming-transitions-workflow-" +
						"definition.json");

				_workflowDefinitionManager.deployWorkflowDefinition(
					FileUtil.getBytes(inputStream),
					TestPropsValues.getCompanyId(),
					RandomTestUtil.randomString(),
					"AI Decision Node With No Incoming Transitions Workflow " +
						"Definition",
					RandomTestUtil.randomString(), TestPropsValues.getUserId());
			});
		AssertUtils.assertFailure(
			KaleoDefinitionValidationException.
				MustSetMultipleOutgoingTransition.class,
			"The AI Decision node must have at least 2 outgoing transitions",
			() -> {
				InputStream inputStream = getResourceInputStream(
					"ai-decision-node-with-less-than-two-outgoing-transition-" +
						"workflow-definition.json");

				_workflowDefinitionManager.deployWorkflowDefinition(
					FileUtil.getBytes(inputStream),
					TestPropsValues.getCompanyId(),
					RandomTestUtil.randomString(),
					"AI Decision Node With Less Than Two Outgoing Transition " +
						"Workflow Definition",
					RandomTestUtil.randomString(), TestPropsValues.getUserId());
			});

		InputStream inputStream = getResourceInputStream(
			"ai-decision-node-workflow-definition.json");

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				FileUtil.getBytes(inputStream), TestPropsValues.getCompanyId(),
				RandomTestUtil.randomString(),
				"AI Decision Node Workflow Definition",
				RandomTestUtil.randomString(), TestPropsValues.getUserId());

		List<WorkflowNode> workflowNodes =
			workflowDefinition.getWorkflowNodes();

		WorkflowNode workflowNode = workflowNodes.get(1);

		Assert.assertEquals(
			WorkflowNode.Type.AI_DECISION, workflowNode.getType());

		_assertEquals(
			List.of(
				_createWorkflowNodeSetting(
					"inputVariables",
					JSONUtil.put(
						JSONUtil.put(
							"name", "inputVariable"
						).put(
							"type", "string"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"modelName", "anthropic.claude-sonnet-4-5"),
				_createWorkflowNodeSetting(
					"modelProvider", "AMAZON_BEDROCK_PROVIDER"),
				_createWorkflowNodeSetting(
					"outputVariables",
					JSONUtil.put(
						JSONUtil.put(
							"name", "outputVariable"
						).put(
							"type", "string"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"parameters",
					JSONUtil.put(
						JSONUtil.put(
							"name", "maxOutputTokens"
						).put(
							"value", "512"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"progressMessage",
					JSONUtil.put(
						"en_US", "Progress Message"
					).toString()),
				_createWorkflowNodeSetting("prompt", "Prompt"),
				_createWorkflowNodeSetting(
					"tools",
					JSONUtil.put(
						JSONUtil.put(
							"externalReferenceCode",
							"L_LIFERAY_AI_HUB_MCP_SERVER")
					).toString()),
				_createWorkflowNodeSetting("userMessage", "User Message")),
			workflowNode.getWorkflowNodeSettings());
	}

	@Test
	public void testDeployWorkflowDefinitionWithAIHubAgentNode()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"ai-hub-agent-node-workflow-definition.json");

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				FileUtil.getBytes(inputStream), TestPropsValues.getCompanyId(),
				RandomTestUtil.randomString(),
				"AI Hub Agent Node Workflow Definition",
				RandomTestUtil.randomString(), TestPropsValues.getUserId());

		List<WorkflowNode> workflowNodes =
			workflowDefinition.getWorkflowNodes();

		WorkflowNode workflowNode = workflowNodes.get(0);

		Assert.assertEquals(
			WorkflowNode.Type.AI_HUB_AGENT, workflowNode.getType());

		_assertEquals(
			List.of(
				_createWorkflowNodeSetting(
					"agentDefinitionExternalReferenceCode",
					"L_GENERATE_CONTENT"),
				_createWorkflowNodeSetting(
					"inputVariables",
					JSONUtil.putAll(
						JSONUtil.put(
							"name", "count"
						).put(
							"type", "string"
						).put(
							"value", "1"
						),
						JSONUtil.put(
							"name", "gaps"
						).put(
							"source",
							JSONUtil.put(
								"path", "gaps"
							).put(
								"variable", "analysisResult"
							)
						).put(
							"type", "string"
						),
						JSONUtil.put(
							"name", "projectId"
						).put(
							"type", "string"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"outputVariables",
					JSONUtil.put(
						JSONUtil.put(
							"name", "output"
						).put(
							"type", "string"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"progressMessage",
					JSONUtil.put(
						"en_US", "Progress Message"
					).toString()),
				_createWorkflowNodeSetting("timeout", "60000")),
			workflowNode.getWorkflowNodeSettings());
	}

	@Test
	public void testDeployWorkflowDefinitionWithAskAHumanNode()
		throws Exception {

		AssertUtils.assertFailure(
			KaleoDefinitionValidationException.class,
			"The Ask a Human node must have a question",
			() -> {
				InputStream inputStream = getResourceInputStream(
					"ask-a-human-node-with-empty-object-question-workflow-" +
						"definition.json");

				_workflowDefinitionManager.deployWorkflowDefinition(
					FileUtil.getBytes(inputStream),
					TestPropsValues.getCompanyId(),
					RandomTestUtil.randomString(),
					"Ask a Human Node With Empty Object Question Workflow " +
						"Definition",
					RandomTestUtil.randomString(), TestPropsValues.getUserId());
			});
		AssertUtils.assertFailure(
			KaleoDefinitionValidationException.class,
			"The Ask a Human node must have a question",
			() -> {
				InputStream inputStream = getResourceInputStream(
					"ask-a-human-node-with-empty-question-workflow-" +
						"definition.json");

				_workflowDefinitionManager.deployWorkflowDefinition(
					FileUtil.getBytes(inputStream),
					TestPropsValues.getCompanyId(),
					RandomTestUtil.randomString(),
					"Ask a Human Node With Empty Question Workflow Definition",
					RandomTestUtil.randomString(), TestPropsValues.getUserId());
			});
		AssertUtils.assertFailure(
			WorkflowDefinitionFileException.class, "Unable to parse definition",
			() -> {
				InputStream inputStream = getResourceInputStream(
					"ask-a-human-node-with-invalid-question-workflow-" +
						"definition.json");

				_workflowDefinitionManager.deployWorkflowDefinition(
					FileUtil.getBytes(inputStream),
					TestPropsValues.getCompanyId(),
					RandomTestUtil.randomString(),
					"Ask a Human Node With Invalid Question Workflow " +
						"Definition",
					RandomTestUtil.randomString(), TestPropsValues.getUserId());
			});

		InputStream inputStream = getResourceInputStream(
			"ask-a-human-node-workflow-definition.json");

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				FileUtil.getBytes(inputStream), TestPropsValues.getCompanyId(),
				RandomTestUtil.randomString(),
				"Ask a Human Node Workflow Definition",
				RandomTestUtil.randomString(), TestPropsValues.getUserId());

		List<WorkflowNode> workflowNodes =
			workflowDefinition.getWorkflowNodes();

		WorkflowNode workflowNode = workflowNodes.get(1);

		Assert.assertEquals(
			WorkflowNode.Type.ASK_A_HUMAN, workflowNode.getType());

		_assertEquals(
			List.of(
				_createWorkflowNodeSetting(
					"inputVariables",
					JSONUtil.put(
						JSONUtil.put(
							"name", "inputVariable"
						).put(
							"type", "string"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"outputVariables",
					JSONUtil.put(
						JSONUtil.put(
							"name", "outputVariable"
						).put(
							"type", "string"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"question",
					JSONUtil.put(
						"options",
						JSONUtil.putAll(
							JSONUtil.put(
								"label_i18n", JSONUtil.put("en_US", "Yes")
							).put(
								"output", JSONUtil.put("outputVariable", "yes")
							).put(
								"transition", "end-1"
							),
							JSONUtil.put(
								"label_i18n", JSONUtil.put("en_US", "No")
							).put(
								"output", JSONUtil.put("outputVariable", "no")
							).put(
								"transition", "end-2"
							))
					).put(
						"title_i18n", JSONUtil.put("en_US", "Do you approve?")
					).put(
						"type", "quick-replies"
					).toString())),
			workflowNode.getWorkflowNodeSettings());
	}

	@Test
	public void testDeployWorkflowDefinitionWithContentAsJSON()
		throws Exception {

		String content = WorkflowDefinitionContentUtil.toJSON(
			StringUtil.read(
				getResourceInputStream(
					"single-approver-workflow-definition.xml")));

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				content.getBytes(), TestPropsValues.getCompanyId(), null,
				WorkflowDefinitionConstants.NAME_SINGLE_APPROVER,
				StringPool.BLANK, TestPropsValues.getUserId());

		Assert.assertEquals(
			workflowDefinition.getName(), workflowDefinition.getName());
		Assert.assertTrue(workflowDefinition.isActive());
	}

	@Test
	public void testDeployWorkflowDefinitionWithContentAsXML()
		throws Exception {

		String content = StringUtil.read(
			getResourceInputStream("single-approver-workflow-definition.xml"));

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				content.getBytes(), TestPropsValues.getCompanyId(),
				WorkflowDefinitionConstants.
					EXTERNAL_REFERENCE_CODE_SINGLE_APPROVER,
				WorkflowDefinitionConstants.NAME_SINGLE_APPROVER,
				StringPool.BLANK, TestPropsValues.getUserId());

		Assert.assertEquals(
			workflowDefinition.getName(), workflowDefinition.getName());
		Assert.assertTrue(workflowDefinition.isActive());
	}

	@Test
	public void testDeployWorkflowDefinitionWithHTTPRequestNode()
		throws Exception {

		AssertUtils.assertFailure(
			KaleoDefinitionValidationException.
				MustNotSetMultipleOutgoingTransitions.class,
			"The HTTP Request node cannot have multiple outgoing transitions",
			() -> {
				InputStream inputStream = getResourceInputStream(
					"http-request-node-with-multiple-outgoing-transitions-" +
						"workflow-definition.json");

				_workflowDefinitionManager.deployWorkflowDefinition(
					FileUtil.getBytes(inputStream),
					TestPropsValues.getCompanyId(),
					RandomTestUtil.randomString(),
					"HTTP Request Node With Multiple Outgoing Transitions " +
						"Workflow Definition",
					RandomTestUtil.randomString(), TestPropsValues.getUserId());
			});

		InputStream inputStream = getResourceInputStream(
			"http-request-node-workflow-definition.json");

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				FileUtil.getBytes(inputStream), TestPropsValues.getCompanyId(),
				RandomTestUtil.randomString(),
				"HTTP Request Node Workflow Definition",
				RandomTestUtil.randomString(), TestPropsValues.getUserId());

		List<WorkflowNode> workflowNodes =
			workflowDefinition.getWorkflowNodes();

		WorkflowNode workflowNode = workflowNodes.get(2);

		Assert.assertEquals(
			WorkflowNode.Type.HTTP_REQUEST, workflowNode.getType());

		_assertEquals(
			List.of(
				_createWorkflowNodeSetting("httpMethod", "POST"),
				_createWorkflowNodeSetting(
					"inputVariables",
					JSONUtil.put(
						JSONUtil.put(
							"name", "siteRequestBody"
						).put(
							"type", "json"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"outputVariables",
					JSONUtil.put(
						JSONUtil.put(
							"name", "siteResponseBody"
						).put(
							"type", "json"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"progressMessage",
					JSONUtil.put(
						"en_US", "Progress Message"
					).toString()),
				_createWorkflowNodeSetting(
					"requestBody", "{{siteRequestBody}}"),
				_createWorkflowNodeSetting("timeout", "10000"),
				_createWorkflowNodeSetting(
					"url",
					StringBundler.concat(
						"http://localhost:",
						PortalUtil.getPortalServerPort(false),
						"/o/headless-admin-site/v1.0/sites"))),
			workflowNode.getWorkflowNodeSettings());
	}

	@Test
	public void testDeployWorkflowDefinitionWithLLMNode() throws Exception {
		AssertUtils.assertFailure(
			KaleoDefinitionValidationException.
				MustNotSetMultipleOutgoingTransitions.class,
			"The LLM node cannot have multiple outgoing transitions",
			() -> {
				InputStream inputStream = getResourceInputStream(
					"llm-node-with-multiple-outgoing-transitions-workflow-" +
						"definition.json");

				_workflowDefinitionManager.deployWorkflowDefinition(
					FileUtil.getBytes(inputStream),
					TestPropsValues.getCompanyId(),
					RandomTestUtil.randomString(),
					"LLM Node With Multiple Outgoing Transition Workflow " +
						"Definition",
					RandomTestUtil.randomString(), TestPropsValues.getUserId());
			});

		InputStream inputStream = getResourceInputStream(
			"llm-node-workflow-definition.json");

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				FileUtil.getBytes(inputStream), TestPropsValues.getCompanyId(),
				RandomTestUtil.randomString(), "LLM Node Workflow Definition",
				RandomTestUtil.randomString(), TestPropsValues.getUserId());

		List<WorkflowNode> workflowNodes =
			workflowDefinition.getWorkflowNodes();

		WorkflowNode workflowNode = workflowNodes.get(2);

		Assert.assertEquals(WorkflowNode.Type.LLM, workflowNode.getType());

		_assertEquals(
			List.of(
				_createWorkflowNodeSetting(
					"inputVariables",
					JSONUtil.put(
						JSONUtil.put(
							"name", "inputVariable"
						).put(
							"type", "string"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"modelName", "anthropic.claude-sonnet-4-5"),
				_createWorkflowNodeSetting(
					"modelProvider", "AMAZON_BEDROCK_PROVIDER"),
				_createWorkflowNodeSetting(
					"outputVariables",
					JSONUtil.put(
						JSONUtil.put(
							"name", "outputVariable"
						).put(
							"type", "string"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"parameters",
					JSONUtil.put(
						JSONUtil.put(
							"name", "maxOutputTokens"
						).put(
							"value", "512"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"progressMessage",
					JSONUtil.put(
						"en_US", "Progress Message"
					).toString()),
				_createWorkflowNodeSetting("prompt", "Prompt"),
				_createWorkflowNodeSetting(
					"tools",
					JSONUtil.put(
						JSONUtil.put(
							"externalReferenceCode",
							"L_LIFERAY_AI_HUB_MCP_SERVER")
					).toString()),
				_createWorkflowNodeSetting("userMessage", "User Message")),
			workflowNode.getWorkflowNodeSettings());
	}

	@Test
	public void testDeployWorkflowDefinitionWithServiceNode() throws Exception {
		List<String> targetNodeNames = new ArrayList<>();

		InputStream inputStream = getResourceInputStream(
			"service-node-multiple-transitions-workflow-definition.json");

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				FileUtil.getBytes(inputStream), TestPropsValues.getCompanyId(),
				RandomTestUtil.randomString(),
				"Service Node Multiple Transitions Workflow Definition",
				RandomTestUtil.randomString(), TestPropsValues.getUserId());

		for (WorkflowTransition workflowTransition :
				workflowDefinition.getWorkflowTransitions()) {

			if (!Objects.equals(
					workflowTransition.getSourceNodeName(), "convert")) {

				continue;
			}

			targetNodeNames.add(workflowTransition.getTargetNodeName());
		}

		Assert.assertEquals(
			List.of("end", "other"), ListUtil.sort(targetNodeNames));

		byte[] bytes = FileUtil.getBytes(
			getResourceInputStream("service-node-workflow-definition.json"));

		_assertServiceNodeWorkflowDefinition(
			bytes, "com.example.Converter#convert");

		String content = StringUtil.replace(
			new String(bytes), "com.example.Converter#convert",
			"com.example.Converter#scope#convert");

		_assertServiceNodeWorkflowDefinition(
			content.getBytes(), "com.example.Converter#scope#convert");
	}

	@Test
	public void testDeployWorkflowDefinitionWithSystem() throws Exception {
		byte[] bytes = FileUtil.getBytes(
			getResourceInputStream("single-approver-workflow-definition.xml"));

		String name = StringUtil.randomId();

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				bytes, TestPropsValues.getCompanyId(), null, 0, name,
				WorkflowDefinitionConstants.SCOPE_ALL, true,
				StringUtil.randomId(), TestPropsValues.getUserId());

		Assert.assertTrue(workflowDefinition.isSystem());

		workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				bytes, TestPropsValues.getCompanyId(), null, 0, name,
				WorkflowDefinitionConstants.SCOPE_ALL, false,
				StringUtil.randomId(), TestPropsValues.getUserId());

		Assert.assertFalse(workflowDefinition.isSystem());

		workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				bytes, TestPropsValues.getCompanyId(), null, name,
				StringUtil.randomId(), TestPropsValues.getUserId());

		Assert.assertFalse(workflowDefinition.isSystem());
	}

	@Test
	public void testDeployWorkflowDraftDefinition() throws Exception {
		WorkflowDefinition workflowDefinition = _saveWorkflowDefinition();

		Assert.assertFalse(workflowDefinition.isActive());

		String content = workflowDefinition.getContent();

		WorkflowDefinition deployedWorkflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				content.getBytes(), TestPropsValues.getCompanyId(), null,
				workflowDefinition.getName(), workflowDefinition.getTitle(),
				workflowDefinition.getUserId());

		Assert.assertEquals(
			workflowDefinition.getName(), deployedWorkflowDefinition.getName());
	}

	@Test
	public void testGetWorkflowDefinition() throws Exception {
		_testGetWorkflowDefinition("L_MESSAGE_BOARDS_USER_STATS_MODERATION");
		_testGetWorkflowDefinition("L_SINGLE_APPROVER");
	}

	@Test
	public void testLiberalGetLatestWorkflowDefinitionWithEmptyKaleoDefinition()
		throws Exception {

		KaleoDefinition kaleoDefinition = null;

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			kaleoDefinition =
				_kaleoDefinitionLocalService.getOrAddEmptyKaleoDefinition(
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					WorkflowDefinitionConstants.SCOPE_ALL, false,
					ServiceContextTestUtil.getServiceContext());
		}

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.workflow.kaleo.runtime.integration." +
					"internal.KaleoWorkflowModelConverterImpl",
				LoggerTestUtil.WARN)) {

			WorkflowDefinition workflowDefinition =
				_workflowDefinitionManager.liberalGetLatestWorkflowDefinition(
					kaleoDefinition.getCompanyId(), kaleoDefinition.getName());

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertEquals(logEntries.toString(), 0, logEntries.size());

			Assert.assertEquals(
				kaleoDefinition.getCreateDate(),
				workflowDefinition.getCreateDate());
			Assert.assertEquals(
				kaleoDefinition.getExternalReferenceCode(),
				workflowDefinition.getExternalReferenceCode());
		}
	}

	@Test
	public void testSaveWorkflowDefinition() throws Exception {
		WorkflowDefinition workflowDefinition = _saveWorkflowDefinition();

		Assert.assertNotNull(workflowDefinition);
	}

	@Test
	public void testSaveWorkflowDefinitionIsNotActive() throws Exception {
		WorkflowDefinition workflowDefinition = _saveWorkflowDefinition();

		Assert.assertFalse(workflowDefinition.isActive());
	}

	@Test
	public void testSaveWorkflowDefinitionWithoutTitleAndContent()
		throws Exception {

		WorkflowDefinition workflowDefinition = _saveWorkflowDefinition(
			StringPool.BLANK, StringPool.BLANK.getBytes());

		Assert.assertNotNull(workflowDefinition);
	}

	@Test
	public void testValidateEmptyNotificationTemplateDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"single-approver-empty-notification-template-workflow-definition." +
				"xml");

		String error = _assertInvalid(inputStream);

		_assertEquals(
			"The review node has a empty notification template", error);
	}

	@Test
	public void testValidateIncomingTransitionInitialStateDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"incoming-initial-state-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals(
			"The start node cannot have an incoming transition", error);
	}

	@Test
	public void testValidateIncomingTransitionsJoinNodeDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"incoming-transitions-join-1-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals(
			"Fix the errors between the fork node fork and join node join",
			error);

		inputStream = getResourceInputStream(
			"incoming-transitions-join-2-workflow-definition.xml");

		error = _assertInvalid(inputStream);

		_assertEquals(
			"Fix the errors between the fork node fork1 and join node join1",
			error);

		inputStream = getResourceInputStream(
			"incoming-transitions-join-3-workflow-definition.xml");

		error = _assertInvalid(inputStream);

		_assertEquals(
			"Fix the errors between the fork node fork1 and join node join",
			error);

		inputStream = getResourceInputStream(
			"incoming-transitions-join-4-workflow-definition.xml");

		error = _assertInvalid(inputStream);

		_assertEquals(
			"Fix the errors between the fork node fork and join node join",
			error);

		inputStream = getResourceInputStream(
			"incoming-transitions-join-5-workflow-definition.xml");

		error = _assertInvalid(inputStream);

		_assertEquals(
			"Fix the errors between the fork node fork and join node fork Join",
			error);

		inputStream = getResourceInputStream(
			"incoming-transitions-join-6-workflow-definition.xml");

		_assertValid(inputStream);

		inputStream = getResourceInputStream(
			"incoming-transitions-join-7-workflow-definition.xml");

		_assertValid(inputStream);
	}

	@Test
	public void testValidateJoinXorDefinition() throws Exception {
		InputStream inputStream = getResourceInputStream(
			"join-xor-workflow-definition.xml");

		_assertValid(inputStream);
	}

	@Test
	public void testValidateLegalMarketingDefinition() throws Exception {
		InputStream inputStream = getResourceInputStream(
			"legal-marketing-workflow-definition.xml");

		_assertValid(inputStream);
	}

	@Test
	public void testValidateLessThanTwoOutgoingConditionNodeDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"less-than-two-outgoing-condition-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals(
			"The condition node must have at least 2 outgoing transitions",
			error);
	}

	@Test
	public void testValidateLessThanTwoOutgoingForkNodeDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"less-than-two-outgoing-fork-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals(
			"The fork node must have at least 2 outgoing transitions", error);
	}

	@Test
	public void testValidateMatchingForkAndJoins() throws Exception {
		InputStream inputStream = getResourceInputStream(
			"matching-fork-and-join-1-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals("Fork fork2 and join join1 nodes must be paired", error);

		inputStream = getResourceInputStream(
			"matching-fork-and-join-2-workflow-definition.xml");

		error = _assertInvalid(inputStream);

		_assertEquals("Fork fork2 and join join1 nodes must be paired", error);

		inputStream = getResourceInputStream(
			"matching-fork-and-join-3-workflow-definition.xml");

		error = _assertInvalid(inputStream);

		_assertEquals("Fork fork3 and join join5 nodes must be paired", error);
	}

	@Test
	public void testValidateMultipleInitialStatesDefinedDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"multiple-initial-states-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals(
			"The workflow has too many start nodes (state nodes start1 and " +
				"start2)",
			error);
	}

	@Test
	public void testValidateNoAssignmentsTaskNodeDefinition() throws Exception {
		InputStream inputStream = getResourceInputStream(
			"no-assignments-task-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals(
			"Specify at least one assignment for the task task node", error);
	}

	@Test
	public void testValidateNoIncomingTransitionConditionNodeDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"no-incoming-condition-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals(
			"The condition node must have an incoming transition", error);
	}

	@Test
	public void testValidateNoIncomingTransitionForkNodeDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"no-incoming-fork-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals("The fork node must have an incoming transition", error);
	}

	@Test
	public void testValidateNoIncomingTransitionStateNodeDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"no-incoming-state-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals("The state node must have an incoming transition", error);
	}

	@Test
	public void testValidateNoIncomingTransitionTaskNodeDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"no-incoming-task-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals("The task node must have an incoming transition", error);
	}

	@Test
	public void testValidateNoInitialStateDefinedDefinition() throws Exception {
		InputStream inputStream = getResourceInputStream(
			"no-initial-state-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals("You must define a start node", error);
	}

	@Test
	public void testValidateNoOutgoingTransitionInitialStateDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"no-outgoing-initial-state-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals("The start node must have an outgoing transition", error);
	}

	@Test
	public void testValidateNoOutgoingTransitionStartNodeDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"no-outgoing-start-node-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals("The start node must have an outgoing transition", error);
	}

	@Test
	public void testValidateNoOutgoingTransitionTaskNodeDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"no-outgoing-task-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals("Unable to parse definition", error);
	}

	@Test
	public void testValidateNoTerminalStatesDefinition() throws Exception {
		InputStream inputStream = getResourceInputStream(
			"no-terminal-states-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals("You must define an end node", error);
	}

	@Test
	public void testValidateSingleApproverDefinition() throws Exception {
		InputStream inputStream = getResourceInputStream(
			"single-approver-workflow-definition.xml");

		_assertValid(inputStream);
	}

	@Test
	public void testValidateSingleApproverScriptedAssignmentDefinition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"single-approver-scripted-assignment-1-workflow-definition.xml");

		_assertValid(inputStream);
	}

	@Test
	public void testValidateTaskWithMoreThanOneDefaultTransition()
		throws Exception {

		InputStream inputStream = getResourceInputStream(
			"task-with-more-than-one-default-transitions-workflow-" +
				"definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals(
			"The task8168 node cannot have more than one default transition",
			error);
	}

	@Test
	public void testValidateTransitions() throws Exception {
		InputStream inputStream = getResourceInputStream(
			"invalid-transition-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals("The end transition must end at a node", error);
	}

	@Test
	public void testValidateUnbalancedForkAndJoinNodes() throws Exception {
		InputStream inputStream = getResourceInputStream(
			"unbalanced-fork-and-join-workflow-definition.xml");

		String error = _assertInvalid(inputStream);

		_assertEquals(
			"Each fork node requires a join node. Make sure all forks and " +
				"joins are properly paired",
			error);
	}

	@Test
	public void testValidateValidDefinition() throws Exception {
		InputStream inputStream = getResourceInputStream(
			"valid-workflow-definition.xml");

		_assertValid(inputStream);
	}

	private void _assertEquals(
		List<WorkflowNodeSetting> expectedWorkflowNodeSettings,
		List<WorkflowNodeSetting> actualWorkflowNodeSettings) {

		Assert.assertEquals(
			actualWorkflowNodeSettings.toString(),
			expectedWorkflowNodeSettings.size(),
			actualWorkflowNodeSettings.size());

		List<WorkflowNodeSetting> sortedActualWorkflowNodeSettings =
			new ArrayList<>(actualWorkflowNodeSettings);

		sortedActualWorkflowNodeSettings.sort(
			Comparator.comparing(WorkflowNodeSetting::getName));

		for (int i = 0; i < sortedActualWorkflowNodeSettings.size(); i++) {
			WorkflowNodeSetting expectedWorkflowNodeSetting =
				expectedWorkflowNodeSettings.get(i);
			WorkflowNodeSetting actualWorkflowNodeSetting =
				sortedActualWorkflowNodeSettings.get(i);

			Assert.assertEquals(
				expectedWorkflowNodeSetting.getName(),
				actualWorkflowNodeSetting.getName());
			Assert.assertEquals(
				expectedWorkflowNodeSetting.getValue(),
				actualWorkflowNodeSetting.getValue());
		}
	}

	private void _assertEquals(String expectedMessage, String actualMessage) {
		Assert.assertEquals(expectedMessage, actualMessage);
	}

	private String _assertInvalid(InputStream inputStream) throws Exception {
		byte[] bytes = FileUtil.getBytes(inputStream);

		try {
			_workflowDefinitionManager.validateWorkflowDefinition(bytes);

			Assert.fail();
		}
		catch (WorkflowException workflowException) {
			return workflowException.getMessage();
		}

		return null;
	}

	private void _assertServiceNodeWorkflowDefinition(
			byte[] bytes, String javaDelegate)
		throws Exception {

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				bytes, TestPropsValues.getCompanyId(),
				RandomTestUtil.randomString(),
				"Service Node Workflow Definition",
				RandomTestUtil.randomString(), TestPropsValues.getUserId());

		List<WorkflowNode> workflowNodes =
			workflowDefinition.getWorkflowNodes();

		WorkflowNode workflowNode = workflowNodes.get(2);

		Assert.assertEquals(WorkflowNode.Type.SERVICE, workflowNode.getType());

		_assertEquals(
			List.of(
				_createWorkflowNodeSetting(
					"inputVariables",
					JSONUtil.put(
						JSONUtil.put(
							"name", "input"
						).put(
							"type", "string"
						)
					).toString()),
				_createWorkflowNodeSetting("javaDelegate", javaDelegate),
				_createWorkflowNodeSetting(
					"outputVariables",
					JSONUtil.put(
						JSONUtil.put(
							"name", "output"
						).put(
							"type", "string"
						)
					).toString()),
				_createWorkflowNodeSetting(
					"progressMessage",
					JSONUtil.put(
						"en_US", "Progress Message"
					).toString())),
			workflowNode.getWorkflowNodeSettings());
	}

	private void _assertValid(InputStream inputStream) throws Exception {
		_workflowDefinitionManager.validateWorkflowDefinition(
			FileUtil.getBytes(inputStream));
	}

	private WorkflowNodeSetting _createWorkflowNodeSetting(
		String name, String value) {

		DefaultWorkflowNodeSetting defaultWorkflowNodeSetting =
			new DefaultWorkflowNodeSetting();

		defaultWorkflowNodeSetting.setName(name);
		defaultWorkflowNodeSetting.setValue(value);

		return defaultWorkflowNodeSetting;
	}

	private WorkflowDefinition _saveWorkflowDefinition() throws Exception {
		InputStream inputStream = getResourceInputStream(
			"single-approver-workflow-definition.xml");

		byte[] content = FileUtil.getBytes(inputStream);

		return _saveWorkflowDefinition(StringUtil.randomId(), content);
	}

	private WorkflowDefinition _saveWorkflowDefinition(
			String title, byte[] bytes)
		throws Exception {

		return _workflowDefinitionManager.saveWorkflowDefinition(
			bytes, TestPropsValues.getCompanyId(), null, StringUtil.randomId(),
			title, TestPropsValues.getUserId());
	}

	private void _testGetWorkflowDefinition(String externalReferenceCode)
		throws Exception {

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.getWorkflowDefinition(
				TestPropsValues.getCompanyId(), externalReferenceCode);

		Assert.assertEquals(
			externalReferenceCode,
			workflowDefinition.getExternalReferenceCode());
		Assert.assertTrue(workflowDefinition.isActive());
	}

	@Inject
	private KaleoDefinitionLocalService _kaleoDefinitionLocalService;

	@Inject
	private WorkflowDefinitionManager _workflowDefinitionManager;

}