/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.internal.environment;

import com.liferay.portal.k8s.agent.environment.KubernetesEnvironment;
import com.liferay.portal.k8s.agent.environment.KubernetesEnvironmentReason;
import com.liferay.portal.k8s.agent.environment.KubernetesEnvironmentStatus;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import io.fabric8.kubernetes.api.model.ConfigBuilder;
import io.fabric8.kubernetes.api.model.GenericKubernetesResource;
import io.fabric8.kubernetes.api.model.GenericKubernetesResourceList;
import io.fabric8.kubernetes.api.model.NamedAuthInfoBuilder;
import io.fabric8.kubernetes.api.model.NamedClusterBuilder;
import io.fabric8.kubernetes.api.model.NamedContextBuilder;
import io.fabric8.kubernetes.api.model.StatusBuilder;
import io.fabric8.kubernetes.client.Config;
import io.fabric8.kubernetes.client.server.mock.KubernetesMockServer;
import io.fabric8.kubernetes.client.utils.Serialization;
import io.fabric8.mockwebserver.Context;

import java.io.File;

import java.net.InetAddress;

import java.nio.file.Files;
import java.nio.file.Path;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import okhttp3.tls.HandshakeCertificates;
import okhttp3.tls.HeldCertificate;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * @author Brian Greenwald
 */
public class KubernetesEnvironmentDetectorImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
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

		MockWebServer mockWebServer = new MockWebServer();

		mockWebServer.useHttps(handshakeCertificates.sslSocketFactory(), false);

		_kubernetesMockServer = new KubernetesMockServer(
			new Context(), mockWebServer, new HashMap<>(), false);

		_kubernetesMockServer.init(inetAddress, 0);

		File serviceAccountFile = temporaryFolder.newFolder();

		_serviceAccountPath = serviceAccountFile.toPath();

		String certificatePem = heldCertificate.certificatePem();

		Files.write(
			_serviceAccountPath.resolve("ca.crt"), certificatePem.getBytes());

		Files.write(
			_serviceAccountPath.resolve("namespace"), _NAMESPACE.getBytes());
		Files.write(_serviceAccountPath.resolve("token"), _TOKEN.getBytes());
	}

	@After
	public void tearDown() {
		for (KubernetesEnvironmentDetectorImpl
				kubernetesEnvironmentDetectorImpl :
					_kubernetesEnvironmentDetectorImpls) {

			kubernetesEnvironmentDetectorImpl.deactivate();
		}

		_kubernetesMockServer.destroy();
	}

	@Test
	public void testGetKubernetesEnvironment() throws Exception {
		_testGetKubernetesEnvironment(
			200, _ENVIRONMENT_ID, KubernetesEnvironmentReason.OPERATOR_OUTDATED,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			_toListJSON(0, _ENVIRONMENT_ID, String.valueOf(_INSTANT)));
		_testGetKubernetesEnvironment(
			200, _ENVIRONMENT_ID, KubernetesEnvironmentReason.OPERATOR_OUTDATED,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			_toListJSON(null, _ENVIRONMENT_ID, null));
		_testGetKubernetesEnvironment(
			200, _ENVIRONMENT_ID,
			KubernetesEnvironmentReason.OPERATOR_UNRESPONSIVE,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			_toListJSON(1, _ENVIRONMENT_ID, RandomTestUtil.randomString()));
		_testGetKubernetesEnvironment(
			200, _ENVIRONMENT_ID,
			KubernetesEnvironmentReason.OPERATOR_UNRESPONSIVE,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			_toListJSON(
				1, _ENVIRONMENT_ID,
				String.valueOf(_INSTANT.minus(Duration.ofMinutes(31)))));
		_testGetKubernetesEnvironment(
			200, _ENVIRONMENT_ID,
			KubernetesEnvironmentReason.OPERATOR_UNRESPONSIVE,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			_toListJSON(
				1, _ENVIRONMENT_ID,
				String.valueOf(_INSTANT.plus(Duration.ofMinutes(6)))));
		_testGetKubernetesEnvironment(
			200, _ENVIRONMENT_ID,
			KubernetesEnvironmentReason.OPERATOR_UNRESPONSIVE,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			_toListJSON(1, _ENVIRONMENT_ID, null));
		_testGetKubernetesEnvironment(
			200, _ENVIRONMENT_ID, KubernetesEnvironmentReason.OPERATOR_VALID,
			KubernetesEnvironmentStatus.KUBERNETES_WITH_OPERATOR,
			_toListJSON(
				1, _ENVIRONMENT_ID,
				String.valueOf(_INSTANT.plus(Duration.ofMinutes(4)))));
		_testGetKubernetesEnvironment(
			200, _ENVIRONMENT_ID, KubernetesEnvironmentReason.OPERATOR_VALID,
			KubernetesEnvironmentStatus.KUBERNETES_WITH_OPERATOR,
			_toListJSON(
				2, _ENVIRONMENT_ID,
				String.valueOf(_INSTANT.minus(Duration.ofMinutes(29)))));
		_testGetKubernetesEnvironment(
			200, null, KubernetesEnvironmentReason.HANDSHAKE_PENDING,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			_toListJSON(1, null, String.valueOf(_INSTANT)));
		_testGetKubernetesEnvironment(
			200, null, KubernetesEnvironmentReason.HANDSHAKE_PENDING,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			_toListJSON(null, null, null));
		_testGetKubernetesEnvironment(
			200, null, KubernetesEnvironmentReason.LIFERAY_ENVIRONMENT_MISSING,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			Serialization.asJson(new GenericKubernetesResourceList()));
		_testGetKubernetesEnvironment(
			403, null, KubernetesEnvironmentReason.ACCESS_DENIED,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			_toStatusJSON(403));
		_testGetKubernetesEnvironment(
			404, null,
			KubernetesEnvironmentReason.CUSTOM_RESOURCE_DEFINITION_MISSING,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			_toStatusJSON(404));
	}

	@Test
	public void testGetKubernetesEnvironmentWhenAPIIsUnavailable()
		throws Exception {

		MutableClock mutableClock = new MutableClock(_INSTANT);

		KubernetesEnvironmentDetectorImpl kubernetesEnvironmentDetectorImpl =
			_createKubernetesEnvironmentDetectorImpl(mutableClock);

		_expectList(500, _toStatusJSON(500));

		_assertKubernetesEnvironment(
			null, KubernetesEnvironmentReason.API_UNAVAILABLE,
			KubernetesEnvironmentStatus.UNKNOWN,
			kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment());

		mutableClock.advance(Duration.ofMinutes(1));

		_expectList(200, _toValidListJSON());

		_assertKubernetesEnvironment(
			_ENVIRONMENT_ID, KubernetesEnvironmentReason.OPERATOR_VALID,
			KubernetesEnvironmentStatus.KUBERNETES_WITH_OPERATOR,
			kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment());

		mutableClock.advance(Duration.ofMinutes(1));

		_expectList(500, _toStatusJSON(500));

		_assertKubernetesEnvironment(
			_ENVIRONMENT_ID, KubernetesEnvironmentReason.OPERATOR_VALID,
			KubernetesEnvironmentStatus.KUBERNETES_WITH_OPERATOR,
			kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment());

		mutableClock.advance(Duration.ofMinutes(29));

		_expectList(500, _toStatusJSON(500));

		_assertKubernetesEnvironment(
			_ENVIRONMENT_ID, KubernetesEnvironmentReason.OPERATOR_UNRESPONSIVE,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment());

		Assert.assertEquals(4, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetKubernetesEnvironmentWhenKubernetesServiceHostIsMissing() {
		KubernetesEnvironmentDetectorImpl kubernetesEnvironmentDetectorImpl =
			new KubernetesEnvironmentDetectorImpl(
				Clock.fixed(_INSTANT, ZoneOffset.UTC), Collections.emptyMap(),
				_serviceAccountPath);

		_assertKubernetesEnvironment(
			null, KubernetesEnvironmentReason.KUBERNETES_SERVICE_HOST_MISSING,
			KubernetesEnvironmentStatus.NOT_KUBERNETES,
			kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment());

		Assert.assertEquals(0, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetKubernetesEnvironmentWhenRefreshIsInProgress()
		throws Exception {

		CountDownLatch refreshingCountDownLatch = new CountDownLatch(1);
		CountDownLatch resumeCountDownLatch = new CountDownLatch(1);

		MutableClock mutableClock = new MutableClock(_INSTANT) {

			@Override
			public Instant instant() {
				Instant instant = super.instant();

				if (instant.isAfter(_INSTANT)) {
					refreshingCountDownLatch.countDown();

					try {
						resumeCountDownLatch.await();
					}
					catch (InterruptedException interruptedException) {
						throw new RuntimeException(interruptedException);
					}
				}

				return instant;
			}

		};

		KubernetesEnvironmentDetectorImpl kubernetesEnvironmentDetectorImpl =
			_createKubernetesEnvironmentDetectorImpl(mutableClock);

		_expectList(200, _toValidListJSON());

		_assertKubernetesEnvironment(
			_ENVIRONMENT_ID, KubernetesEnvironmentReason.OPERATOR_VALID,
			KubernetesEnvironmentStatus.KUBERNETES_WITH_OPERATOR,
			kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment());

		mutableClock.advance(Duration.ofMinutes(1));

		_expectList(
			200, _toListJSON(0, _ENVIRONMENT_ID, String.valueOf(_INSTANT)));

		ExecutorService executorService = Executors.newFixedThreadPool(2);

		try {
			Future<KubernetesEnvironment> refreshingFuture =
				executorService.submit(
					kubernetesEnvironmentDetectorImpl::
						getKubernetesEnvironment);

			Assert.assertTrue(
				refreshingCountDownLatch.await(5, TimeUnit.SECONDS));

			Future<KubernetesEnvironment> future = executorService.submit(
				kubernetesEnvironmentDetectorImpl::getKubernetesEnvironment);

			_assertKubernetesEnvironment(
				_ENVIRONMENT_ID, KubernetesEnvironmentReason.OPERATOR_VALID,
				KubernetesEnvironmentStatus.KUBERNETES_WITH_OPERATOR,
				future.get(5, TimeUnit.SECONDS));

			resumeCountDownLatch.countDown();

			_assertKubernetesEnvironment(
				_ENVIRONMENT_ID, KubernetesEnvironmentReason.OPERATOR_OUTDATED,
				KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
				refreshingFuture.get(5, TimeUnit.SECONDS));
		}
		finally {
			resumeCountDownLatch.countDown();

			executorService.shutdownNow();
		}

		Assert.assertEquals(2, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetKubernetesEnvironmentWhenResultIsCached()
		throws Exception {

		MutableClock mutableClock = new MutableClock(_INSTANT);

		KubernetesEnvironmentDetectorImpl kubernetesEnvironmentDetectorImpl =
			_createKubernetesEnvironmentDetectorImpl(mutableClock);

		_expectList(200, _toValidListJSON());

		kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment();

		mutableClock.advance(Duration.ofSeconds(59));

		kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment();

		Assert.assertEquals(1, _kubernetesMockServer.getRequestCount());

		mutableClock.advance(Duration.ofSeconds(1));

		_expectList(200, _toValidListJSON());

		kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment();

		Assert.assertEquals(2, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetKubernetesEnvironmentWhenServiceAccountTokenIsMissing()
		throws Exception {

		KubernetesEnvironmentDetectorImpl kubernetesEnvironmentDetectorImpl1 =
			_createKubernetesEnvironmentDetectorImpl(
				Clock.fixed(_INSTANT, ZoneOffset.UTC));

		Files.delete(_serviceAccountPath.resolve("token"));

		_assertKubernetesEnvironment(
			null, KubernetesEnvironmentReason.SERVICE_ACCOUNT_MISSING,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			kubernetesEnvironmentDetectorImpl1.getKubernetesEnvironment());

		KubernetesEnvironmentDetectorImpl kubernetesEnvironmentDetectorImpl2 =
			_createKubernetesEnvironmentDetectorImpl(
				Clock.fixed(_INSTANT, ZoneOffset.UTC));

		_assertKubernetesEnvironment(
			null, KubernetesEnvironmentReason.SERVICE_ACCOUNT_MISSING,
			KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
			kubernetesEnvironmentDetectorImpl2.getKubernetesEnvironment());

		Assert.assertEquals(0, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetKubernetesEnvironmentWhenServiceAccountTokenIsRejected()
		throws Exception {

		File kubeconfigFile = temporaryFolder.newFile();

		String kubeconfigJSON = _toKubeconfigJSON();

		Files.write(kubeconfigFile.toPath(), kubeconfigJSON.getBytes());

		String kubeconfig = System.getProperty("kubeconfig");

		System.setProperty("kubeconfig", kubeconfigFile.getPath());

		try {
			KubernetesEnvironmentDetectorImpl
				kubernetesEnvironmentDetectorImpl =
					_createKubernetesEnvironmentDetectorImpl(
						Clock.fixed(_INSTANT, ZoneOffset.UTC));

			_expectList(401, _toStatusJSON(401));

			_assertKubernetesEnvironment(
				null, KubernetesEnvironmentReason.ACCESS_DENIED,
				KubernetesEnvironmentStatus.KUBERNETES_WITHOUT_OPERATOR,
				kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment());
		}
		finally {
			if (kubeconfig == null) {
				System.clearProperty("kubeconfig");
			}
			else {
				System.setProperty("kubeconfig", kubeconfig);
			}
		}

		Assert.assertEquals(1, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetKubernetesEnvironmentWhenServiceAccountTokenIsRotated()
		throws Exception {

		MutableClock mutableClock = new MutableClock(_INSTANT);

		KubernetesEnvironmentDetectorImpl kubernetesEnvironmentDetectorImpl =
			_createKubernetesEnvironmentDetectorImpl(mutableClock);

		_expectList(200, _toValidListJSON());

		kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment();

		RecordedRequest recordedRequest = _takeRequest();

		Assert.assertEquals(
			"Bearer " + _TOKEN, recordedRequest.getHeader("Authorization"));

		String token = RandomTestUtil.randomString();

		Files.write(_serviceAccountPath.resolve("token"), token.getBytes());

		mutableClock.advance(Duration.ofMinutes(1));

		_expectList(200, _toValidListJSON());

		kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment();

		recordedRequest = _takeRequest();

		Assert.assertEquals(
			"Bearer " + token, recordedRequest.getHeader("Authorization"));
	}

	@Test
	public void testKubernetesEnvironmentDetectorImplWhenKubernetesServiceHostIsIPv6() {
		KubernetesEnvironmentDetectorImpl kubernetesEnvironmentDetectorImpl =
			_createKubernetesEnvironmentDetectorImpl(
				Clock.fixed(_INSTANT, ZoneOffset.UTC), "fd00::1", "6443");

		Config config = ReflectionTestUtil.getFieldValue(
			kubernetesEnvironmentDetectorImpl, "_config");

		Assert.assertEquals("https://[fd00::1]:6443", config.getMasterUrl());
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private void _assertKubernetesEnvironment(
		String expectedEnvironmentId,
		KubernetesEnvironmentReason expectedKubernetesEnvironmentReason,
		KubernetesEnvironmentStatus expectedKubernetesEnvironmentStatus,
		KubernetesEnvironment kubernetesEnvironment) {

		Assert.assertEquals(
			expectedEnvironmentId, kubernetesEnvironment.getEnvironmentId());
		Assert.assertEquals(
			expectedKubernetesEnvironmentReason,
			kubernetesEnvironment.getKubernetesEnvironmentReason());
		Assert.assertEquals(
			expectedKubernetesEnvironmentStatus,
			kubernetesEnvironment.getKubernetesEnvironmentStatus());
	}

	private KubernetesEnvironmentDetectorImpl
		_createKubernetesEnvironmentDetectorImpl(Clock clock) {

		return _createKubernetesEnvironmentDetectorImpl(
			clock, _kubernetesMockServer.getHostName(),
			String.valueOf(_kubernetesMockServer.getPort()));
	}

	private KubernetesEnvironmentDetectorImpl
		_createKubernetesEnvironmentDetectorImpl(
			Clock clock, String kubernetesServiceHost,
			String kubernetesServicePort) {

		Map<String, String> environmentVariables = HashMapBuilder.put(
			"KUBERNETES_SERVICE_HOST", kubernetesServiceHost
		).put(
			"KUBERNETES_SERVICE_PORT", kubernetesServicePort
		).build();

		KubernetesEnvironmentDetectorImpl kubernetesEnvironmentDetectorImpl =
			new KubernetesEnvironmentDetectorImpl(
				clock, environmentVariables, _serviceAccountPath);

		_kubernetesEnvironmentDetectorImpls.add(
			kubernetesEnvironmentDetectorImpl);

		return kubernetesEnvironmentDetectorImpl;
	}

	private void _expectList(int code, String json) {
		_kubernetesMockServer.expect(
		).get(
		).withPath(
			"/apis/licensing.liferay.com/v1alpha1/namespaces/" + _NAMESPACE +
				"/liferayenvironments"
		).andReturn(
			code, json
		).once();
	}

	private RecordedRequest _takeRequest() throws Exception {
		RecordedRequest recordedRequest = _kubernetesMockServer.takeRequest(
			5, TimeUnit.SECONDS);

		Assert.assertNotNull(recordedRequest);

		return recordedRequest;
	}

	private void _testGetKubernetesEnvironment(
			int code, String expectedEnvironmentId,
			KubernetesEnvironmentReason expectedKubernetesEnvironmentReason,
			KubernetesEnvironmentStatus expectedKubernetesEnvironmentStatus,
			String json)
		throws Exception {

		KubernetesEnvironmentDetectorImpl kubernetesEnvironmentDetectorImpl =
			_createKubernetesEnvironmentDetectorImpl(
				Clock.fixed(_INSTANT, ZoneOffset.UTC));

		_expectList(code, json);

		_assertKubernetesEnvironment(
			expectedEnvironmentId, expectedKubernetesEnvironmentReason,
			expectedKubernetesEnvironmentStatus,
			kubernetesEnvironmentDetectorImpl.getKubernetesEnvironment());
	}

	private String _toKubeconfigJSON() {
		String name = RandomTestUtil.randomString();

		return Serialization.asJson(
			new ConfigBuilder(
			).withClusters(
				new NamedClusterBuilder(
				).withName(
					name
				).withNewCluster(
				).withServer(
					"https://" + RandomTestUtil.randomString()
				).endCluster(
				).build()
			).withContexts(
				new NamedContextBuilder(
				).withName(
					name
				).withNewContext(
				).withCluster(
					name
				).withUser(
					name
				).endContext(
				).build()
			).withCurrentContext(
				name
			).withUsers(
				new NamedAuthInfoBuilder(
				).withName(
					name
				).withNewUser(
				).withToken(
					RandomTestUtil.randomString()
				).endUser(
				).build()
			).build());
	}

	private String _toListJSON(
		Integer contractVersion, String environmentId,
		String lastHeartbeatTime) {

		Map<String, Object> status = new HashMap<>();

		if (contractVersion != null) {
			status.put("contractVersion", contractVersion);
		}

		if (environmentId != null) {
			status.put("environmentId", environmentId);
		}

		if (lastHeartbeatTime != null) {
			status.put("lastHeartbeatTime", lastHeartbeatTime);
		}

		GenericKubernetesResourceList genericKubernetesResourceList =
			new GenericKubernetesResourceList();

		GenericKubernetesResource genericKubernetesResource =
			new GenericKubernetesResource();

		genericKubernetesResource.setApiVersion(
			"licensing.liferay.com/v1alpha1");
		genericKubernetesResource.setKind("LiferayEnvironment");

		if (!status.isEmpty()) {
			genericKubernetesResource.setAdditionalProperty("status", status);
		}

		genericKubernetesResourceList.setItems(
			Collections.singletonList(genericKubernetesResource));

		return Serialization.asJson(genericKubernetesResourceList);
	}

	private String _toStatusJSON(int code) {
		return Serialization.asJson(
			new StatusBuilder(
			).withCode(
				code
			).withStatus(
				RandomTestUtil.randomString()
			).build());
	}

	private String _toValidListJSON() {
		return _toListJSON(1, _ENVIRONMENT_ID, String.valueOf(_INSTANT));
	}

	private static final String _ENVIRONMENT_ID = RandomTestUtil.randomString();

	private static final Instant _INSTANT = Instant.parse(
		"2026-12-03T12:00:00Z");

	private static final String _NAMESPACE = StringUtil.toLowerCase(
		RandomTestUtil.randomString());

	private static final String _TOKEN = RandomTestUtil.randomString();

	private final List<KubernetesEnvironmentDetectorImpl>
		_kubernetesEnvironmentDetectorImpls = new ArrayList<>();
	private KubernetesMockServer _kubernetesMockServer;
	private Path _serviceAccountPath;

	private static class MutableClock extends Clock {

		public MutableClock(Instant instant) {
			_instant = instant;
		}

		public void advance(Duration duration) {
			_instant = _instant.plus(duration);
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Instant instant() {
			return _instant;
		}

		@Override
		public Clock withZone(ZoneId zoneId) {
			throw new UnsupportedOperationException();
		}

		private volatile Instant _instant;

	}

}