/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.internal.environment;

import com.liferay.portal.k8s.agent.environment.LiferayEnvironment;
import com.liferay.portal.k8s.agent.environment.LiferayEnvironmentCondition;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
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

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockWebServer;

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
public class LiferayEnvironmentProviderImplTest {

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

		_serviceAccountPath = serviceAccountFile.toPath();

		String certificatePem = heldCertificate.certificatePem();

		Files.write(
			_serviceAccountPath.resolve("ca.crt"), certificatePem.getBytes());

		Files.write(
			_serviceAccountPath.resolve("namespace"), _NAMESPACE.getBytes());

		String token = RandomTestUtil.randomString();

		Files.write(_serviceAccountPath.resolve("token"), token.getBytes());
	}

	@After
	public void tearDown() {
		for (KubernetesClientProvider kubernetesClientProvider :
				_kubernetesClientProviders) {

			kubernetesClientProvider.close();
		}

		_kubernetesMockServer.destroy();
	}

	@Test
	public void testGetLiferayEnvironment() throws Exception {
		Instant activatedInstant = _INSTANT.minus(Duration.ofDays(1));
		int effectiveReplicas = RandomTestUtil.randomInt();
		String environmentId = RandomTestUtil.randomString();
		String environmentName = RandomTestUtil.randomString();
		String lastActivationWorkflowName = RandomTestUtil.randomString();
		Instant lastTransitionInstant1 = _INSTANT.minus(Duration.ofHours(1));
		Instant lastTransitionInstant2 = _INSTANT.minus(Duration.ofHours(2));
		Instant lastVerifiedInstant = _INSTANT.minus(Duration.ofMinutes(5));
		int maxClusterNodes = RandomTestUtil.randomInt();
		String message = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		String reason1 = RandomTestUtil.randomString();
		String reason2 = RandomTestUtil.randomString();
		String type1 = RandomTestUtil.randomString();
		String type2 = RandomTestUtil.randomString();
		Instant validUntilInstant = _INSTANT.plus(Duration.ofDays(30));

		_expectList(
			200,
			_toListJSON(
				name, _toSpecMap(environmentName),
				_toStatusMap(
					activatedInstant,
					Arrays.asList(
						_toConditionMap(
							lastTransitionInstant1, message, reason1, "False",
							type1),
						_toConditionMap(
							lastTransitionInstant2, null, reason2, "True",
							type2)),
					effectiveReplicas, environmentId,
					lastActivationWorkflowName,
					_toLicenseMap(
						lastVerifiedInstant, maxClusterNodes,
						validUntilInstant))));

		LiferayEnvironmentProviderImpl liferayEnvironmentProviderImpl =
			_createLiferayEnvironmentProviderImpl(
				Clock.fixed(_INSTANT, ZoneOffset.UTC));

		LiferayEnvironment liferayEnvironment =
			liferayEnvironmentProviderImpl.getLiferayEnvironment();

		Assert.assertEquals(
			Date.from(activatedInstant), liferayEnvironment.getActivatedDate());
		Assert.assertEquals(
			Integer.valueOf(effectiveReplicas),
			liferayEnvironment.getEffectiveReplicas());
		Assert.assertEquals(
			environmentId, liferayEnvironment.getEnvironmentId());
		Assert.assertEquals(
			environmentName, liferayEnvironment.getEnvironmentName());
		Assert.assertEquals(
			lastActivationWorkflowName,
			liferayEnvironment.getLastActivationWorkflowName());
		Assert.assertEquals(
			Date.from(lastVerifiedInstant),
			liferayEnvironment.getLastVerifiedDate());
		Assert.assertEquals(
			Integer.valueOf(maxClusterNodes),
			liferayEnvironment.getMaxClusterNodes());
		Assert.assertEquals(name, liferayEnvironment.getName());
		Assert.assertEquals(_NAMESPACE, liferayEnvironment.getNamespace());
		Assert.assertEquals("Ready", liferayEnvironment.getPhase());
		Assert.assertEquals(
			Date.from(validUntilInstant),
			liferayEnvironment.getValidUntilDate());
		Assert.assertTrue(liferayEnvironment.isOffline());

		List<LiferayEnvironmentCondition> liferayEnvironmentConditions =
			liferayEnvironment.getLiferayEnvironmentConditions();

		_assertLiferayEnvironmentCondition(
			lastTransitionInstant1, message, reason1, "False", type1,
			liferayEnvironmentConditions.get(0));

		Assert.assertEquals(
			liferayEnvironmentConditions.toString(), 2,
			liferayEnvironmentConditions.size());

		_assertLiferayEnvironmentCondition(
			lastTransitionInstant2, null, reason2, "True", type2,
			liferayEnvironment.getLiferayEnvironmentCondition(type2));

		Assert.assertNull(
			liferayEnvironment.getLiferayEnvironmentCondition(
				RandomTestUtil.randomString()));
	}

	@Test
	public void testGetLiferayEnvironmentWhenAPIIsUnavailable()
		throws Exception {

		MutableClock mutableClock = new MutableClock(_INSTANT);

		LiferayEnvironmentProviderImpl liferayEnvironmentProviderImpl =
			_createLiferayEnvironmentProviderImpl(mutableClock);

		_expectList(500, _toStatusJSON(500));

		Assert.assertNull(
			liferayEnvironmentProviderImpl.getLiferayEnvironment());

		mutableClock.advance(Duration.ofSeconds(10));

		String name = RandomTestUtil.randomString();

		_expectList(200, _toListJSON(name, null, null));

		LiferayEnvironment liferayEnvironment =
			liferayEnvironmentProviderImpl.getLiferayEnvironment();

		Assert.assertEquals(name, liferayEnvironment.getName());

		mutableClock.advance(Duration.ofSeconds(10));

		_expectList(500, _toStatusJSON(500));

		Assert.assertSame(
			liferayEnvironment,
			liferayEnvironmentProviderImpl.getLiferayEnvironment());

		Assert.assertEquals(3, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetLiferayEnvironmentWhenKubernetesServiceHostIsMissing() {
		LiferayEnvironmentProviderImpl liferayEnvironmentProviderImpl =
			_createLiferayEnvironmentProviderImpl(
				Clock.fixed(_INSTANT, ZoneOffset.UTC), Collections.emptyMap());

		Assert.assertNull(
			liferayEnvironmentProviderImpl.getLiferayEnvironment());

		Assert.assertEquals(0, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetLiferayEnvironmentWhenLiferayEnvironmentIsMissing()
		throws Exception {

		_testGetLiferayEnvironmentWhenLiferayEnvironmentIsMissing(
			200, Serialization.asJson(new GenericKubernetesResourceList()));
		_testGetLiferayEnvironmentWhenLiferayEnvironmentIsMissing(
			401, _toStatusJSON(401));
		_testGetLiferayEnvironmentWhenLiferayEnvironmentIsMissing(
			403, _toStatusJSON(403));
		_testGetLiferayEnvironmentWhenLiferayEnvironmentIsMissing(
			404, _toStatusJSON(404));
	}

	@Test
	public void testGetLiferayEnvironmentWhenRefreshIsInProgress()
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

		LiferayEnvironmentProviderImpl liferayEnvironmentProviderImpl =
			_createLiferayEnvironmentProviderImpl(mutableClock);

		String name1 = RandomTestUtil.randomString();

		_expectList(200, _toListJSON(name1, null, null));

		LiferayEnvironment liferayEnvironment =
			liferayEnvironmentProviderImpl.getLiferayEnvironment();

		Assert.assertEquals(name1, liferayEnvironment.getName());

		mutableClock.advance(Duration.ofSeconds(10));

		String name2 = RandomTestUtil.randomString();

		_expectList(200, _toListJSON(name2, null, null));

		ExecutorService executorService = Executors.newFixedThreadPool(2);

		try {
			Future<LiferayEnvironment> refreshingFuture =
				executorService.submit(
					liferayEnvironmentProviderImpl::getLiferayEnvironment);

			Assert.assertTrue(
				refreshingCountDownLatch.await(5, TimeUnit.SECONDS));

			Future<LiferayEnvironment> future = executorService.submit(
				liferayEnvironmentProviderImpl::getLiferayEnvironment);

			liferayEnvironment = future.get(5, TimeUnit.SECONDS);

			Assert.assertEquals(name1, liferayEnvironment.getName());

			resumeCountDownLatch.countDown();

			liferayEnvironment = refreshingFuture.get(5, TimeUnit.SECONDS);

			Assert.assertEquals(name2, liferayEnvironment.getName());
		}
		finally {
			resumeCountDownLatch.countDown();

			executorService.shutdownNow();
		}

		Assert.assertEquals(2, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetLiferayEnvironmentWhenResultIsCached() throws Exception {
		MutableClock mutableClock = new MutableClock(_INSTANT);

		LiferayEnvironmentProviderImpl liferayEnvironmentProviderImpl =
			_createLiferayEnvironmentProviderImpl(mutableClock);

		_expectList(
			200, _toListJSON(RandomTestUtil.randomString(), null, null));

		liferayEnvironmentProviderImpl.getLiferayEnvironment();

		mutableClock.advance(Duration.ofSeconds(9));

		liferayEnvironmentProviderImpl.getLiferayEnvironment();

		Assert.assertEquals(1, _kubernetesMockServer.getRequestCount());

		mutableClock.advance(Duration.ofSeconds(1));

		_expectList(
			200, _toListJSON(RandomTestUtil.randomString(), null, null));

		liferayEnvironmentProviderImpl.getLiferayEnvironment();

		Assert.assertEquals(2, _kubernetesMockServer.getRequestCount());
	}

	@Test
	public void testGetLiferayEnvironmentWhenStatusIsMissing()
		throws Exception {

		LiferayEnvironmentProviderImpl liferayEnvironmentProviderImpl =
			_createLiferayEnvironmentProviderImpl(
				Clock.fixed(_INSTANT, ZoneOffset.UTC));

		String name = RandomTestUtil.randomString();

		_expectList(200, _toListJSON(name, null, null));

		LiferayEnvironment liferayEnvironment =
			liferayEnvironmentProviderImpl.getLiferayEnvironment();

		Assert.assertNull(liferayEnvironment.getActivatedDate());
		Assert.assertNull(liferayEnvironment.getEffectiveReplicas());
		Assert.assertNull(liferayEnvironment.getEnvironmentId());
		Assert.assertNull(liferayEnvironment.getEnvironmentName());
		Assert.assertNull(liferayEnvironment.getLastActivationWorkflowName());
		Assert.assertNull(liferayEnvironment.getLastVerifiedDate());

		List<LiferayEnvironmentCondition> liferayEnvironmentConditions =
			liferayEnvironment.getLiferayEnvironmentConditions();

		Assert.assertTrue(liferayEnvironmentConditions.isEmpty());

		Assert.assertNull(liferayEnvironment.getMaxClusterNodes());
		Assert.assertEquals(name, liferayEnvironment.getName());
		Assert.assertEquals(_NAMESPACE, liferayEnvironment.getNamespace());
		Assert.assertNull(liferayEnvironment.getPhase());
		Assert.assertNull(liferayEnvironment.getValidUntilDate());
		Assert.assertFalse(liferayEnvironment.isOffline());
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private void _assertLiferayEnvironmentCondition(
		Instant expectedLastTransitionInstant, String expectedMessage,
		String expectedReason, String expectedStatus, String expectedType,
		LiferayEnvironmentCondition liferayEnvironmentCondition) {

		Assert.assertEquals(
			Date.from(expectedLastTransitionInstant),
			liferayEnvironmentCondition.getLastTransitionDate());
		Assert.assertEquals(
			expectedMessage, liferayEnvironmentCondition.getMessage());
		Assert.assertEquals(
			expectedReason, liferayEnvironmentCondition.getReason());
		Assert.assertEquals(
			expectedStatus, liferayEnvironmentCondition.getStatus());
		Assert.assertEquals(
			expectedType, liferayEnvironmentCondition.getType());
	}

	private LiferayEnvironmentProviderImpl
		_createLiferayEnvironmentProviderImpl(Clock clock) {

		return _createLiferayEnvironmentProviderImpl(
			clock,
			HashMapBuilder.put(
				"KUBERNETES_SERVICE_HOST", _kubernetesMockServer.getHostName()
			).put(
				"KUBERNETES_SERVICE_PORT",
				String.valueOf(_kubernetesMockServer.getPort())
			).build());
	}

	private LiferayEnvironmentProviderImpl
		_createLiferayEnvironmentProviderImpl(
			Clock clock, Map<String, String> environmentVariables) {

		KubernetesClientProvider kubernetesClientProvider =
			new KubernetesClientProvider(
				environmentVariables, _serviceAccountPath);

		_kubernetesClientProviders.add(kubernetesClientProvider);

		return new LiferayEnvironmentProviderImpl(
			clock, kubernetesClientProvider);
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

	private void _testGetLiferayEnvironmentWhenLiferayEnvironmentIsMissing(
			int code, String json)
		throws Exception {

		LiferayEnvironmentProviderImpl liferayEnvironmentProviderImpl =
			_createLiferayEnvironmentProviderImpl(
				Clock.fixed(_INSTANT, ZoneOffset.UTC));

		_expectList(code, json);

		Assert.assertNull(
			liferayEnvironmentProviderImpl.getLiferayEnvironment());
	}

	private Map<String, Object> _toConditionMap(
		Instant lastTransitionInstant, String message, String reason,
		String status, String type) {

		return HashMapBuilder.<String, Object>put(
			"lastTransitionTime", String.valueOf(lastTransitionInstant)
		).put(
			"message", message
		).put(
			"reason", reason
		).put(
			"status", status
		).put(
			"type", type
		).build();
	}

	private Map<String, Object> _toLicenseMap(
		Instant lastVerifiedInstant, int maxClusterNodes,
		Instant validUntilInstant) {

		return HashMapBuilder.<String, Object>put(
			"lastVerified", String.valueOf(lastVerifiedInstant)
		).put(
			"maxClusterNodes", maxClusterNodes
		).put(
			"validUntil", String.valueOf(validUntilInstant)
		).build();
	}

	private String _toListJSON(
		String name, Map<String, Object> spec, Map<String, Object> status) {

		GenericKubernetesResource genericKubernetesResource =
			new GenericKubernetesResource();

		genericKubernetesResource.setApiVersion(
			"licensing.liferay.com/v1alpha1");
		genericKubernetesResource.setKind("LiferayEnvironment");

		ObjectMeta objectMeta = new ObjectMeta();

		objectMeta.setName(name);
		objectMeta.setNamespace(_NAMESPACE);

		genericKubernetesResource.setMetadata(objectMeta);

		if (spec != null) {
			genericKubernetesResource.setAdditionalProperty("spec", spec);
		}

		if (status != null) {
			genericKubernetesResource.setAdditionalProperty("status", status);
		}

		GenericKubernetesResourceList genericKubernetesResourceList =
			new GenericKubernetesResourceList();

		genericKubernetesResourceList.setItems(
			Collections.singletonList(genericKubernetesResource));

		return Serialization.asJson(genericKubernetesResourceList);
	}

	private Map<String, Object> _toSpecMap(String environmentName) {
		return HashMapBuilder.<String, Object>put(
			"environmentName", environmentName
		).put(
			"offline", true
		).build();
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

	private Map<String, Object> _toStatusMap(
		Instant activatedInstant, List<Map<String, Object>> conditions,
		int effectiveReplicas, String environmentId,
		String lastActivationWorkflowName, Map<String, Object> license) {

		return HashMapBuilder.<String, Object>put(
			"activatedAt", String.valueOf(activatedInstant)
		).put(
			"conditions", conditions
		).put(
			"effectiveReplicas", effectiveReplicas
		).put(
			"environmentId", environmentId
		).put(
			"lastActivationWorkflowName", lastActivationWorkflowName
		).put(
			"license", license
		).put(
			"phase", "Ready"
		).build();
	}

	private static final Instant _INSTANT = Instant.parse(
		"2026-12-03T12:00:00Z");

	private static final String _NAMESPACE = StringUtil.toLowerCase(
		RandomTestUtil.randomString());

	private final List<KubernetesClientProvider> _kubernetesClientProviders =
		new ArrayList<>();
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