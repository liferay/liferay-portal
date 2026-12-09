/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.internal.environment;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.k8s.agent.environment.KubernetesEnvironment;
import com.liferay.portal.k8s.agent.environment.KubernetesEnvironmentDetector;
import com.liferay.portal.k8s.agent.environment.KubernetesEnvironmentReason;
import com.liferay.portal.k8s.agent.environment.LiferayEnvironment;
import com.liferay.portal.k8s.agent.environment.LiferayEnvironmentCondition;
import com.liferay.portal.k8s.agent.environment.LiferayEnvironmentProvider;
import com.liferay.portal.k8s.agent.environment.OnlineActivationOutcome;
import com.liferay.portal.k8s.agent.environment.OnlineActivationOutcomeStatus;
import com.liferay.portal.k8s.agent.environment.OnlineActivationSubmission;
import com.liferay.portal.k8s.agent.environment.OnlineActivationSubmissionStatus;
import com.liferay.portal.k8s.agent.environment.OnlineActivationSubmitter;
import com.liferay.portal.kernel.lock.Lock;
import com.liferay.portal.kernel.lock.LockManager;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import io.fabric8.kubernetes.api.model.GenericKubernetesResource;
import io.fabric8.kubernetes.api.model.GenericKubernetesResourceList;
import io.fabric8.kubernetes.api.model.ObjectMeta;
import io.fabric8.kubernetes.api.model.StatusBuilder;
import io.fabric8.kubernetes.client.server.mock.KubernetesMockServer;
import io.fabric8.kubernetes.client.utils.Serialization;
import io.fabric8.mockwebserver.Context;

import java.io.File;

import java.net.InetAddress;

import java.nio.file.Files;
import java.nio.file.Path;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import okhttp3.tls.HandshakeCertificates;
import okhttp3.tls.HeldCertificate;

import okio.Buffer;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/**
 * @author Brian Greenwald
 */
public class OnlineActivationSubmitterImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		MockWebServer mockWebServer = new MockWebServer();

		InetAddress inetAddress = InetAddress.getLoopbackAddress();

		HeldCertificate heldCertificate = new HeldCertificate.Builder(
		).addSubjectAlternativeName(
			inetAddress.getHostAddress()
		).addSubjectAlternativeName(
			inetAddress.getHostName()
		).build();

		HandshakeCertificates handshakeCertificates =
			new HandshakeCertificates.Builder(
			).heldCertificate(
				heldCertificate
			).build();

		mockWebServer.useHttps(handshakeCertificates.sslSocketFactory(), false);

		_kubernetesMockServer = new KubernetesMockServer(
			new Context(), mockWebServer, new HashMap<>(), false);

		_kubernetesMockServer.init(inetAddress, 0);

		File serviceAccountFile = temporaryFolder.newFolder();

		Path serviceAccountPath = serviceAccountFile.toPath();

		String certificatePem = heldCertificate.certificatePem();

		Files.write(
			serviceAccountPath.resolve("ca.crt"), certificatePem.getBytes());

		Files.write(
			serviceAccountPath.resolve("namespace"), _NAMESPACE.getBytes());

		String token = RandomTestUtil.randomString();

		Files.write(serviceAccountPath.resolve("token"), token.getBytes());

		_kubernetesClientProvider = new KubernetesClientProvider(
			HashMapBuilder.put(
				"KUBERNETES_SERVICE_HOST", _kubernetesMockServer.getHostName()
			).put(
				"KUBERNETES_SERVICE_PORT",
				String.valueOf(_kubernetesMockServer.getPort())
			).build(),
			serviceAccountPath);

		_onlineActivationSubmitterImpl = new OnlineActivationSubmitterImpl(
			_kubernetesClientProvider);

		ReflectionTestUtil.setFieldValue(
			_onlineActivationSubmitterImpl, "_kubernetesEnvironmentDetector",
			(KubernetesEnvironmentDetector)() -> new KubernetesEnvironment(
				null, _kubernetesEnvironmentReason));
		ReflectionTestUtil.setFieldValue(
			_onlineActivationSubmitterImpl, "_liferayEnvironmentProvider",
			(LiferayEnvironmentProvider)() -> _liferayEnvironment);

		Mockito.when(
			_lockManager.lock(
				Mockito.anyString(), Mockito.anyString(),
				Mockito.nullable(String.class), Mockito.anyString())
		).thenAnswer(
			invocation -> _createLock(new Date(), invocation.getArgument(3))
		);

		ReflectionTestUtil.setFieldValue(
			_onlineActivationSubmitterImpl, "_lockManager", _lockManager);
	}

	@After
	public void tearDown() {
		_kubernetesClientProvider.close();

		_kubernetesMockServer.destroy();
	}

	@Test
	public void testGetOnlineActivationOutcomeWhenActivationIsAccepted() {
		String message = RandomTestUtil.randomString();

		_liferayEnvironment = _createLiferayEnvironment(
			new Date(), null,
			new LiferayEnvironmentCondition(
				new Date(), message, "Activated", RandomTestUtil.randomString(),
				"Activated"));

		_assertOnlineActivationOutcome(
			message, OnlineActivationOutcomeStatus.ACCEPTED, "Activated",
			_onlineActivationSubmitterImpl.getOnlineActivationOutcome(
				RandomTestUtil.randomString()));

		Assert.assertEquals(0, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetOnlineActivationOutcomeWhenActivationIsRejected() {
		String message = RandomTestUtil.randomString();
		String workflowName = RandomTestUtil.randomString();

		_liferayEnvironment = _createLiferayEnvironment(
			null, workflowName,
			new LiferayEnvironmentCondition(
				new Date(), message, "ActivationRejected",
				RandomTestUtil.randomString(), "Activated"));

		_assertOnlineActivationOutcome(
			message, OnlineActivationOutcomeStatus.REJECTED,
			"ActivationRejected",
			_onlineActivationSubmitterImpl.getOnlineActivationOutcome(
				workflowName));

		Assert.assertEquals(0, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetOnlineActivationOutcomeWhenRejectionIsFromAnotherWorkflow() {
		String workflowName = RandomTestUtil.randomString();

		_liferayEnvironment = _createLiferayEnvironment(
			null, RandomTestUtil.randomString(),
			new LiferayEnvironmentCondition(
				new Date(), RandomTestUtil.randomString(), "ActivationRejected",
				RandomTestUtil.randomString(), "Activated"));

		_expectWorkflow(
			200,
			Serialization.asJson(
				_createWorkflow(
					workflowName,
					Collections.singletonMap(
						"phase", RandomTestUtil.randomString()),
					RandomTestUtil.randomString())),
			workflowName);

		_assertOnlineActivationOutcome(
			null, OnlineActivationOutcomeStatus.PENDING, null,
			_onlineActivationSubmitterImpl.getOnlineActivationOutcome(
				workflowName));

		Assert.assertEquals(1, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetOnlineActivationOutcomeWhenWorkflowFails() {
		String message = RandomTestUtil.randomString();
		String workflowName = RandomTestUtil.randomString();

		_expectWorkflow(
			200,
			Serialization.asJson(
				_createWorkflow(
					workflowName,
					HashMapBuilder.<String, Object>put(
						"message", message
					).put(
						"phase", "Failed"
					).build(),
					RandomTestUtil.randomString())),
			workflowName);

		_assertOnlineActivationOutcome(
			message, OnlineActivationOutcomeStatus.FAILED, "Failed",
			_onlineActivationSubmitterImpl.getOnlineActivationOutcome(
				workflowName));
	}

	@Test
	public void testGetOnlineActivationOutcomeWhenWorkflowIsMissing() {
		String workflowName = RandomTestUtil.randomString();

		_liferayEnvironment = _createLiferayEnvironment(null, null);

		_expectWorkflow(404, _toStatusJSON(404, null), workflowName);

		_assertOnlineActivationOutcome(
			null, OnlineActivationOutcomeStatus.PENDING, null,
			_onlineActivationSubmitterImpl.getOnlineActivationOutcome(
				workflowName));
	}

	@Test
	public void testSubmit() throws Exception {
		String liferayEnvironmentName = RandomTestUtil.randomString();
		String workflowName =
			_WORKFLOW_TEMPLATE_NAME + "-" + RandomTestUtil.randomString();

		_expectLiferayEnvironmentList(
			Collections.emptyMap(), liferayEnvironmentName, null, null);
		_expectWorkflowTemplate(200, _WORKFLOW_TEMPLATE_NAME);
		_expectWorkflowList(
			_createWorkflow(
				RandomTestUtil.randomString(), null,
				RandomTestUtil.randomString()));
		_expectWorkflowCreate(
			201,
			Serialization.asJson(
				_createWorkflow(workflowName, null, _WORKFLOW_TEMPLATE_NAME)));

		String activationCode = RandomTestUtil.randomString();

		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.SUBMITTED, workflowName,
			_onlineActivationSubmitterImpl.submit(" " + activationCode + " "));

		_assertWorkflowCreateRequest(
			activationCode, liferayEnvironmentName, _WORKFLOW_TEMPLATE_NAME);

		Assert.assertEquals(4, _kubernetesMockServer.getRequestCount());

		_assertLockReleased();
	}

	@Test
	public void testSubmitWhenAPIIsUnavailable() {
		_expectLiferayEnvironmentList(
			Collections.emptyMap(), RandomTestUtil.randomString(), null, null);
		_expectWorkflowTemplate(200, _WORKFLOW_TEMPLATE_NAME);
		_expectWorkflowList();

		String activationCode = RandomTestUtil.randomString();

		_expectWorkflowCreate(500, _toStatusJSON(500, activationCode));

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				OnlineActivationSubmitterImpl.class.getName(),
				LoggerTestUtil.DEBUG)) {

			_assertOnlineActivationSubmission(
				OnlineActivationSubmissionStatus.API_UNAVAILABLE, null,
				_onlineActivationSubmitterImpl.submit(activationCode));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Unable to submit the online activation workflow with status " +
					"code 500",
				logEntry.getMessage());
			Assert.assertNull(logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		_assertLockReleased();
	}

	@Test
	public void testSubmitWhenAccessIsDenied() {
		_expectLiferayEnvironmentList(403, _toStatusJSON(403, null));

		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.ACCESS_DENIED, null,
			_onlineActivationSubmitterImpl.submit(
				RandomTestUtil.randomString()));
	}

	@Test
	public void testSubmitWhenActivationCodeIsBlank() {
		_kubernetesEnvironmentReason =
			KubernetesEnvironmentReason.OPERATOR_UNRESPONSIVE;

		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.INVALID_ACTIVATION_CODE, null,
			_onlineActivationSubmitterImpl.submit(" "));
		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.INVALID_ACTIVATION_CODE, null,
			_onlineActivationSubmitterImpl.submit(""));
		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.INVALID_ACTIVATION_CODE, null,
			_onlineActivationSubmitterImpl.submit(null));

		Assert.assertEquals(0, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testSubmitWhenEnvironmentIsActivated() {
		_expectLiferayEnvironmentList(
			Collections.emptyMap(), RandomTestUtil.randomString(), null,
			Collections.singletonMap(
				"activatedAt", RandomTestUtil.randomString()));

		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.ALREADY_ACTIVATED, null,
			_onlineActivationSubmitterImpl.submit(
				RandomTestUtil.randomString()));

		Assert.assertEquals(1, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testSubmitWhenEnvironmentIsOffline() {
		_expectLiferayEnvironmentList(
			Collections.emptyMap(), RandomTestUtil.randomString(),
			Collections.singletonMap("offline", true), null);

		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.OFFLINE_ENVIRONMENT, null,
			_onlineActivationSubmitterImpl.submit(
				RandomTestUtil.randomString()));

		Assert.assertEquals(1, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testSubmitWhenLiferayEnvironmentIsMissing() {
		_expectLiferayEnvironmentList(
			200, Serialization.asJson(new GenericKubernetesResourceList()));

		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.OPERATOR_UNAVAILABLE, null,
			_onlineActivationSubmitterImpl.submit(
				RandomTestUtil.randomString()));
	}

	@Test
	public void testSubmitWhenLockIsHeld() {
		Lock lock = _createLock(new Date(), RandomTestUtil.randomString());

		Mockito.doReturn(
			lock
		).doAnswer(
			invocation -> _createLock(new Date(), invocation.getArgument(3))
		).when(
			_lockManager
		).lock(
			Mockito.anyString(), Mockito.anyString(),
			Mockito.nullable(String.class), Mockito.anyString()
		);

		_expectSubmission();

		Mockito.verify(
			_lockManager, Mockito.times(2)
		).lock(
			Mockito.eq(OnlineActivationSubmitter.class.getName()),
			Mockito.eq(_NAMESPACE), Mockito.isNull(), Mockito.anyString()
		);
	}

	@Test
	public void testSubmitWhenLockIsStale() {
		String owner = RandomTestUtil.randomString();

		Lock lock = _createLock(
			new Date(System.currentTimeMillis() - (Time.MINUTE * 2)), owner);

		Mockito.doReturn(
			lock
		).doAnswer(
			invocation -> _createLock(new Date(), invocation.getArgument(3))
		).when(
			_lockManager
		).lock(
			Mockito.anyString(), Mockito.anyString(),
			Mockito.nullable(String.class), Mockito.anyString()
		);

		_expectSubmission();

		Mockito.verify(
			_lockManager
		).lock(
			Mockito.eq(OnlineActivationSubmitter.class.getName()),
			Mockito.eq(_NAMESPACE), Mockito.eq(owner), Mockito.anyString()
		);
	}

	@Test
	public void testSubmitWhenOperatorIsUnavailable() {
		_kubernetesEnvironmentReason =
			KubernetesEnvironmentReason.OPERATOR_UNRESPONSIVE;

		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.OPERATOR_UNAVAILABLE, null,
			_onlineActivationSubmitterImpl.submit(
				RandomTestUtil.randomString()));

		Assert.assertEquals(0, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testSubmitWhenRejectedWorkflowIsInProgress() throws Exception {
		String liferayEnvironmentName = RandomTestUtil.randomString();
		String rejectedWorkflowName = RandomTestUtil.randomString();
		String workflowName =
			_WORKFLOW_TEMPLATE_NAME + "-" + RandomTestUtil.randomString();

		_expectLiferayEnvironmentList(
			Collections.emptyMap(), liferayEnvironmentName, null,
			_toRejectedStatus(rejectedWorkflowName));
		_expectWorkflowTemplate(200, _WORKFLOW_TEMPLATE_NAME);
		_expectWorkflowList(
			_createWorkflow(
				rejectedWorkflowName, null, _WORKFLOW_TEMPLATE_NAME));
		_expectWorkflowCreate(
			201,
			Serialization.asJson(
				_createWorkflow(workflowName, null, _WORKFLOW_TEMPLATE_NAME)));

		String activationCode = RandomTestUtil.randomString();

		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.SUBMITTED, workflowName,
			_onlineActivationSubmitterImpl.submit(activationCode));

		_assertWorkflowCreateRequest(
			activationCode, liferayEnvironmentName, _WORKFLOW_TEMPLATE_NAME);

		Assert.assertEquals(4, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testSubmitWhenWorkflowIsInProgress() {
		_expectLiferayEnvironmentList(
			Collections.emptyMap(), RandomTestUtil.randomString(), null,
			_toRejectedStatus(RandomTestUtil.randomString()));
		_expectWorkflowTemplate(200, _WORKFLOW_TEMPLATE_NAME);

		String workflowName = RandomTestUtil.randomString();

		_expectWorkflowList(
			_createWorkflow(
				RandomTestUtil.randomString(), null,
				RandomTestUtil.randomString()),
			_createWorkflow(workflowName, null, _WORKFLOW_TEMPLATE_NAME));

		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.IN_PROGRESS, workflowName,
			_onlineActivationSubmitterImpl.submit(
				RandomTestUtil.randomString()));

		Assert.assertEquals(3, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testSubmitWhenWorkflowTemplateIsAnnotated() throws Exception {
		String liferayEnvironmentName = RandomTestUtil.randomString();
		String workflowName = RandomTestUtil.randomString();
		String workflowTemplateName = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		_expectLiferayEnvironmentList(
			Collections.singletonMap(
				"licensing.liferay.com/online-activation-workflow-template",
				workflowTemplateName),
			liferayEnvironmentName, null, null);
		_expectWorkflowTemplate(200, workflowTemplateName);

		_expectWorkflowList(
			_createWorkflow(
				RandomTestUtil.randomString(), null, _WORKFLOW_TEMPLATE_NAME));
		_expectWorkflowCreate(
			201,
			Serialization.asJson(
				_createWorkflow(workflowName, null, workflowTemplateName)));

		String activationCode = RandomTestUtil.randomString();

		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.SUBMITTED, workflowName,
			_onlineActivationSubmitterImpl.submit(activationCode));

		_assertWorkflowCreateRequest(
			activationCode, liferayEnvironmentName, workflowTemplateName);
	}

	@Test
	public void testSubmitWhenWorkflowTemplateIsMissing() {
		_expectLiferayEnvironmentList(
			Collections.emptyMap(), RandomTestUtil.randomString(), null, null);
		_expectWorkflowTemplate(404, _WORKFLOW_TEMPLATE_NAME);

		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.WORKFLOW_TEMPLATE_MISSING, null,
			_onlineActivationSubmitterImpl.submit(
				RandomTestUtil.randomString()));

		Assert.assertEquals(2, _kubernetesMockServer.getRequestCount());
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private void _assertLockReleased() {
		ArgumentCaptor<String> argumentCaptor = ArgumentCaptor.forClass(
			String.class);

		Mockito.verify(
			_lockManager
		).lock(
			Mockito.eq(OnlineActivationSubmitter.class.getName()),
			Mockito.eq(_NAMESPACE), Mockito.isNull(), argumentCaptor.capture()
		);

		Mockito.verify(
			_lockManager
		).unlock(
			OnlineActivationSubmitter.class.getName(), _NAMESPACE,
			argumentCaptor.getValue()
		);
	}

	private void _assertOnlineActivationOutcome(
		String expectedMessage,
		OnlineActivationOutcomeStatus expectedOnlineActivationOutcomeStatus,
		String expectedReason,
		OnlineActivationOutcome onlineActivationOutcome) {

		Assert.assertEquals(
			expectedMessage, onlineActivationOutcome.getMessage());
		Assert.assertEquals(
			expectedOnlineActivationOutcomeStatus,
			onlineActivationOutcome.getOnlineActivationOutcomeStatus());
		Assert.assertEquals(
			expectedReason, onlineActivationOutcome.getReason());
	}

	private void _assertOnlineActivationSubmission(
		OnlineActivationSubmissionStatus
			expectedOnlineActivationSubmissionStatus,
		String expectedWorkflowName,
		OnlineActivationSubmission onlineActivationSubmission) {

		Assert.assertEquals(
			expectedOnlineActivationSubmissionStatus,
			onlineActivationSubmission.getOnlineActivationSubmissionStatus());
		Assert.assertEquals(
			expectedWorkflowName, onlineActivationSubmission.getWorkflowName());
	}

	private void _assertWorkflowCreateRequest(
			String activationCode, String liferayEnvironmentName,
			String workflowTemplateName)
		throws Exception {

		RecordedRequest recordedRequest =
			_kubernetesMockServer.getLastRequest();

		Assert.assertEquals("POST", recordedRequest.getMethod());

		Buffer buffer = recordedRequest.getBody();

		GenericKubernetesResource genericKubernetesResource =
			Serialization.unmarshal(
				buffer.readUtf8(), GenericKubernetesResource.class);

		Assert.assertEquals(
			"argoproj.io/v1alpha1", genericKubernetesResource.getApiVersion());
		Assert.assertEquals("Workflow", genericKubernetesResource.getKind());

		ObjectMeta objectMeta = genericKubernetesResource.getMetadata();

		Assert.assertEquals(
			workflowTemplateName + "-", objectMeta.getGenerateName());
		Assert.assertNull(objectMeta.getName());

		Map<String, Object> additionalProperties =
			genericKubernetesResource.getAdditionalProperties();

		Assert.assertEquals(
			HashMapBuilder.<String, Object>put(
				"arguments",
				Collections.singletonMap(
					"parameters",
					Arrays.asList(
						_toParameterMap("activation-code", activationCode),
						_toParameterMap(
							"liferay-environment-name",
							liferayEnvironmentName)))
			).put(
				"workflowTemplateRef",
				Collections.singletonMap("name", workflowTemplateName)
			).build(),
			additionalProperties.get("spec"));
	}

	private LiferayEnvironment _createLiferayEnvironment(
		Date activatedDate, String lastActivationWorkflowName,
		LiferayEnvironmentCondition... liferayEnvironmentConditions) {

		return new LiferayEnvironment(
			activatedDate, null, null, null, lastActivationWorkflowName, null,
			Arrays.asList(liferayEnvironmentConditions), null,
			RandomTestUtil.randomString(), _NAMESPACE, false, null, null);
	}

	private Lock _createLock(Date createDate, String owner) {
		Lock lock = Mockito.mock(Lock.class);

		Mockito.when(
			lock.getCreateDate()
		).thenReturn(
			createDate
		);

		Mockito.when(
			lock.getOwner()
		).thenReturn(
			owner
		);

		return lock;
	}

	private GenericKubernetesResource _createWorkflow(
		String name, Map<String, Object> status, String workflowTemplateName) {

		GenericKubernetesResource genericKubernetesResource =
			new GenericKubernetesResource();

		genericKubernetesResource.setAdditionalProperty(
			"spec",
			Collections.singletonMap(
				"workflowTemplateRef",
				Collections.singletonMap("name", workflowTemplateName)));

		if (status != null) {
			genericKubernetesResource.setAdditionalProperty("status", status);
		}

		genericKubernetesResource.setApiVersion("argoproj.io/v1alpha1");
		genericKubernetesResource.setKind("Workflow");

		ObjectMeta objectMeta = new ObjectMeta();

		objectMeta.setName(name);
		objectMeta.setNamespace(_NAMESPACE);

		genericKubernetesResource.setMetadata(objectMeta);

		return genericKubernetesResource;
	}

	private void _expectLiferayEnvironmentList(int code, String json) {
		_kubernetesMockServer.expect(
		).get(
		).withPath(
			"/apis/licensing.liferay.com/v1alpha1/namespaces/" + _NAMESPACE +
				"/liferayenvironments"
		).andReturn(
			code, json
		).once();
	}

	private void _expectLiferayEnvironmentList(
		Map<String, String> annotations, String name, Map<String, Object> spec,
		Map<String, Object> status) {

		GenericKubernetesResourceList genericKubernetesResourceList =
			new GenericKubernetesResourceList();

		GenericKubernetesResource genericKubernetesResource =
			new GenericKubernetesResource();

		if (spec != null) {
			genericKubernetesResource.setAdditionalProperty("spec", spec);
		}

		if (status != null) {
			genericKubernetesResource.setAdditionalProperty("status", status);
		}

		genericKubernetesResource.setApiVersion(
			"licensing.liferay.com/v1alpha1");
		genericKubernetesResource.setKind("LiferayEnvironment");

		ObjectMeta objectMeta = new ObjectMeta();

		objectMeta.setAnnotations(annotations);
		objectMeta.setName(name);
		objectMeta.setNamespace(_NAMESPACE);

		genericKubernetesResource.setMetadata(objectMeta);

		genericKubernetesResourceList.setItems(
			Collections.singletonList(genericKubernetesResource));

		_expectLiferayEnvironmentList(
			200, Serialization.asJson(genericKubernetesResourceList));
	}

	private void _expectSubmission() {
		_expectLiferayEnvironmentList(
			Collections.emptyMap(), RandomTestUtil.randomString(), null, null);
		_expectWorkflowTemplate(200, _WORKFLOW_TEMPLATE_NAME);
		_expectWorkflowList();

		String workflowName =
			_WORKFLOW_TEMPLATE_NAME + "-" + RandomTestUtil.randomString();

		_expectWorkflowCreate(
			201,
			Serialization.asJson(
				_createWorkflow(workflowName, null, _WORKFLOW_TEMPLATE_NAME)));

		_assertOnlineActivationSubmission(
			OnlineActivationSubmissionStatus.SUBMITTED, workflowName,
			_onlineActivationSubmitterImpl.submit(
				RandomTestUtil.randomString()));
	}

	private void _expectWorkflow(int code, String json, String name) {
		_kubernetesMockServer.expect(
		).get(
		).withPath(
			_WORKFLOWS_PATH + "/" + name
		).andReturn(
			code, json
		).once();
	}

	private void _expectWorkflowCreate(int code, String json) {
		_kubernetesMockServer.expect(
		).post(
		).withPath(
			_WORKFLOWS_PATH
		).andReturn(
			code, json
		).once();
	}

	private void _expectWorkflowList(
		GenericKubernetesResource... genericKubernetesResources) {

		GenericKubernetesResourceList genericKubernetesResourceList =
			new GenericKubernetesResourceList();

		genericKubernetesResourceList.setItems(
			Arrays.asList(genericKubernetesResources));

		_kubernetesMockServer.expect(
		).get(
		).withPath(
			_WORKFLOWS_PATH +
				"?labelSelector=workflows.argoproj.io%2Fcompleted%21%3Dtrue"
		).andReturn(
			200, Serialization.asJson(genericKubernetesResourceList)
		).once();
	}

	private void _expectWorkflowTemplate(int code, String name) {
		String json = _toStatusJSON(code, null);

		if (code == 200) {
			GenericKubernetesResource genericKubernetesResource =
				new GenericKubernetesResource();

			genericKubernetesResource.setApiVersion("argoproj.io/v1alpha1");
			genericKubernetesResource.setKind("WorkflowTemplate");

			ObjectMeta objectMeta = new ObjectMeta();

			objectMeta.setName(name);
			objectMeta.setNamespace(_NAMESPACE);

			genericKubernetesResource.setMetadata(objectMeta);

			json = Serialization.asJson(genericKubernetesResource);
		}

		_kubernetesMockServer.expect(
		).get(
		).withPath(
			StringBundler.concat(
				"/apis/argoproj.io/v1alpha1/namespaces/", _NAMESPACE,
				"/workflowtemplates/", name)
		).andReturn(
			code, json
		).once();
	}

	private Map<String, Object> _toParameterMap(String name, String value) {
		return HashMapBuilder.<String, Object>put(
			"name", name
		).put(
			"value", value
		).build();
	}

	private Map<String, String> _toRejectedCondition() {
		return HashMapBuilder.put(
			"reason", "ActivationRejected"
		).put(
			"type", "Activated"
		).build();
	}

	private Map<String, Object> _toRejectedStatus(
		String lastActivationWorkflowName) {

		return HashMapBuilder.<String, Object>put(
			"conditions", Collections.singletonList(_toRejectedCondition())
		).put(
			"lastActivationWorkflowName", lastActivationWorkflowName
		).build();
	}

	private String _toStatusJSON(int code, String message) {
		return Serialization.asJson(
			new StatusBuilder(
			).withCode(
				code
			).withMessage(
				message
			).withStatus(
				"Failure"
			).build());
	}

	private static final String _NAMESPACE = StringUtil.toLowerCase(
		RandomTestUtil.randomString());

	private static final String _WORKFLOW_TEMPLATE_NAME =
		"online-activation-workflow-template";

	private static final String _WORKFLOWS_PATH =
		"/apis/argoproj.io/v1alpha1/namespaces/" + _NAMESPACE + "/workflows";

	private KubernetesClientProvider _kubernetesClientProvider;
	private KubernetesEnvironmentReason _kubernetesEnvironmentReason =
		KubernetesEnvironmentReason.OPERATOR_VALID;
	private KubernetesMockServer _kubernetesMockServer;
	private LiferayEnvironment _liferayEnvironment;
	private final LockManager _lockManager = Mockito.mock(LockManager.class);
	private OnlineActivationSubmitterImpl _onlineActivationSubmitterImpl;

}