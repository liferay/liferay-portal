/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.cluster.multiple.internal;

import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.petra.concurrent.NoticeableFuture;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.portal.kernel.cluster.Address;
import com.liferay.portal.kernel.cluster.ClusterEvent;
import com.liferay.portal.kernel.cluster.ClusterEventListener;
import com.liferay.portal.kernel.cluster.ClusterEventType;
import com.liferay.portal.kernel.cluster.ClusterMasterTokenTransitionListener;
import com.liferay.portal.kernel.cluster.ClusterNode;
import com.liferay.portal.kernel.cluster.ClusterRequest;
import com.liferay.portal.kernel.cluster.FutureClusterResponses;
import com.liferay.portal.kernel.exception.SystemException;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.CodeCoverageAssertor;
import com.liferay.portal.kernel.test.rule.NewEnv;
import com.liferay.portal.kernel.util.MethodHandler;
import com.liferay.portal.kernel.util.MethodKey;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.Closeable;

import java.lang.reflect.Field;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.osgi.framework.BundleContext;

/**
 * @author Matthew Tambara
 */
public class ClusterMasterExecutorImplTest extends BaseClusterTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			CodeCoverageAssertor.INSTANCE, LiferayUnitTestRule.INSTANCE);

	@Test
	public void testClusterMasterTokenClusterEventListener() throws Exception {

		// Test 1, test when coordiator is not changed

		ClusterMasterExecutorImpl clusterMasterExecutorImpl =
			new ClusterMasterExecutorImpl();

		MockClusterExecutor mockClusterExecutor = _getMockClusterExecutor();

		ReflectionTestUtil.setFieldValue(
			clusterMasterExecutorImpl, "_clusterExecutor", mockClusterExecutor);

		try (Closeable closeable = _activate(clusterMasterExecutorImpl)) {
			Assert.assertTrue(clusterMasterExecutorImpl.isMaster());

			List<ClusterEventListener> clusterEventListeners =
				mockClusterExecutor.getClusterEventListeners();

			ClusterEventListener clusterEventListener =
				clusterEventListeners.get(0);

			clusterEventListener.processClusterEvent(
				new ClusterEvent(ClusterEventType.COORDINATOR_ADDRESS_UPDATE));

			Assert.assertTrue(clusterMasterExecutorImpl.isMaster());

			// Test 2, test JOIN event when coordiator is changed

			mockClusterExecutor.setCoordinatorAddress(_TEST_ADDRESS);

			clusterEventListener.processClusterEvent(
				new ClusterEvent(ClusterEventType.JOIN));

			Assert.assertTrue(clusterMasterExecutorImpl.isMaster());

			// Test 3, test DEPART event when coordiator is changed

			mockClusterExecutor.setCoordinatorAddress(_TEST_ADDRESS);

			clusterEventListener.processClusterEvent(
				new ClusterEvent(ClusterEventType.DEPART));

			Assert.assertTrue(clusterMasterExecutorImpl.isMaster());

			// Test 4, test COORDINATOR_ADDRESS_UPDATE event when coordiator is
			// changed

			mockClusterExecutor.setCoordinatorAddress(_TEST_ADDRESS);

			clusterEventListener.processClusterEvent(
				new ClusterEvent(ClusterEventType.COORDINATOR_ADDRESS_UPDATE));

			Assert.assertFalse(clusterMasterExecutorImpl.isMaster());
		}
	}

	@Test
	public void testClusterMasterTokenTransitionListeners() throws Exception {

		// Test 1, register cluster master token transition listener

		ClusterMasterExecutorImpl clusterMasterExecutorImpl =
			new ClusterMasterExecutorImpl();

		ReflectionTestUtil.setFieldValue(
			clusterMasterExecutorImpl, "_clusterExecutor",
			_getMockClusterExecutor());

		try (Closeable closeable = _activate(clusterMasterExecutorImpl)) {
			Set<ClusterMasterTokenTransitionListener>
				clusterMasterTokenTransitionListeners =
					ReflectionTestUtil.getFieldValue(
						clusterMasterExecutorImpl,
						"_clusterMasterTokenTransitionListeners");

			Assert.assertTrue(clusterMasterTokenTransitionListeners.isEmpty());

			ClusterMasterTokenTransitionListener
				mockClusterMasterTokenTransitionListener =
					new MockClusterMasterTokenTransitionListener();

			clusterMasterExecutorImpl.addClusterMasterTokenTransitionListener(
				mockClusterMasterTokenTransitionListener);

			Assert.assertEquals(
				clusterMasterTokenTransitionListeners.toString(), 1,
				clusterMasterTokenTransitionListeners.size());

			// Test 2, unregister cluster master token transition listener

			clusterMasterExecutorImpl.
				removeClusterMasterTokenTransitionListener(
					mockClusterMasterTokenTransitionListener);

			Assert.assertTrue(clusterMasterTokenTransitionListeners.isEmpty());

			// Test 3, set cluster master token transition listeners

			clusterMasterExecutorImpl.setClusterMasterTokenTransitionListeners(
				Collections.singleton(
					mockClusterMasterTokenTransitionListener));

			Assert.assertEquals(
				clusterMasterTokenTransitionListeners.toString(), 1,
				clusterMasterTokenTransitionListeners.size());
		}
	}

	@Test
	public void testDeactivate() throws Exception {
		ClusterMasterExecutorImpl clusterMasterExecutorImpl =
			new ClusterMasterExecutorImpl();

		MockClusterExecutor mockClusterExecutor = _getMockClusterExecutor();

		ReflectionTestUtil.setFieldValue(
			clusterMasterExecutorImpl, "_clusterExecutor", mockClusterExecutor);

		List<ClusterEventListener> clusterEventListeners = null;

		try (Closeable closeable = _activate(clusterMasterExecutorImpl)) {
			clusterEventListeners =
				mockClusterExecutor.getClusterEventListeners();

			Assert.assertEquals(
				clusterEventListeners.toString(), 1,
				clusterEventListeners.size());
		}

		clusterEventListeners = mockClusterExecutor.getClusterEventListeners();

		Assert.assertTrue(
			clusterEventListeners.toString(), clusterEventListeners.isEmpty());
	}

	@Test
	public void testExecuteOnMasterEnabled() throws Exception {

		// Test 1, execute without exception

		ClusterMasterExecutorImpl clusterMasterExecutorImpl =
			new ClusterMasterExecutorImpl();

		MockClusterExecutor mockClusterExecutor = _getMockClusterExecutor();

		ReflectionTestUtil.setFieldValue(
			clusterMasterExecutorImpl, "_clusterExecutor", mockClusterExecutor);

		try (Closeable closeable = _activate(clusterMasterExecutorImpl)) {
			Assert.assertTrue(clusterMasterExecutorImpl.isEnabled());

			String timeString = String.valueOf(System.currentTimeMillis());

			NoticeableFuture<String> noticeableFuture =
				clusterMasterExecutorImpl.executeOnMaster(
					new MethodHandler(_TEST_METHOD, timeString));

			Assert.assertSame(timeString, noticeableFuture.get());

			// Test 2, execute with exception

			try {
				clusterMasterExecutorImpl.executeOnMaster(_BAD_METHOD_HANDLER);

				Assert.fail();
			}
			catch (SystemException systemException) {
				Assert.assertEquals(
					"Unable to execute on master " +
						mockClusterExecutor.getLocalClusterNodeId(),
					systemException.getMessage());
			}
		}
	}

	@Test
	public void testGetMasterClusterNodeId() throws Exception {

		// Test 1, master to slave

		ClusterMasterExecutorImpl clusterMasterExecutorImpl =
			new ClusterMasterExecutorImpl();

		MockClusterExecutor mockClusterExecutor = _getMockClusterExecutor();

		ReflectionTestUtil.setFieldValue(
			clusterMasterExecutorImpl, "_clusterExecutor", mockClusterExecutor);

		try (Closeable closeable = _activate(clusterMasterExecutorImpl)) {
			Assert.assertEquals(
				mockClusterExecutor.getLocalClusterNodeId(),
				clusterMasterExecutorImpl.getMasterClusterNodeId(true));
			Assert.assertTrue(clusterMasterExecutorImpl.isMaster());

			MockClusterMasterTokenTransitionListener
				mockClusterMasterTokenTransitionListener =
					new MockClusterMasterTokenTransitionListener();

			clusterMasterExecutorImpl.addClusterMasterTokenTransitionListener(
				mockClusterMasterTokenTransitionListener);

			Address oldCoordinatorAddress =
				mockClusterExecutor.getCoordinatorAddress();

			mockClusterExecutor.setCoordinatorAddress(_TEST_ADDRESS);

			Assert.assertEquals(
				mockClusterExecutor.getClusterNodeId(_TEST_ADDRESS),
				clusterMasterExecutorImpl.getMasterClusterNodeId(true));
			Assert.assertFalse(clusterMasterExecutorImpl.isMaster());
			Assert.assertTrue(
				mockClusterMasterTokenTransitionListener.
					isMasterTokenReleasedNotified());

			// Test 2, slave to master

			mockClusterExecutor.setCoordinatorAddress(oldCoordinatorAddress);

			Assert.assertEquals(
				mockClusterExecutor.getLocalClusterNodeId(),
				clusterMasterExecutorImpl.getMasterClusterNodeId(true));
			Assert.assertTrue(clusterMasterExecutorImpl.isMaster());
			Assert.assertTrue(
				mockClusterMasterTokenTransitionListener.
					isMasterTokenAcquiredNotified());
		}
	}

	@Test
	public void testInitialize() throws Exception {

		// Test 1, initialize when master exists

		ClusterMasterExecutorImpl clusterMasterExecutorImpl =
			new ClusterMasterExecutorImpl();

		ReflectionTestUtil.setFieldValue(
			clusterMasterExecutorImpl, "_clusterExecutor",
			_getMockClusterExecutor());

		try (Closeable closeable = _activate(clusterMasterExecutorImpl)) {
			Assert.assertTrue(clusterMasterExecutorImpl.isEnabled());
			Assert.assertTrue(clusterMasterExecutorImpl.isMaster());
		}

		// Test 2, initialize when master does not exist

		MockClusterExecutor mockClusterExecutor = _getMockClusterExecutor();

		mockClusterExecutor.setCoordinatorAddress(_TEST_ADDRESS);

		clusterMasterExecutorImpl = new ClusterMasterExecutorImpl();

		ReflectionTestUtil.setFieldValue(
			clusterMasterExecutorImpl, "_clusterExecutor", mockClusterExecutor);

		try (Closeable closeable = _activate(clusterMasterExecutorImpl)) {
			Assert.assertTrue(clusterMasterExecutorImpl.isEnabled());
			Assert.assertFalse(clusterMasterExecutorImpl.isMaster());
		}
	}

	@NewEnv(type = NewEnv.Type.CLASSLOADER)
	@Test
	public void testMisc() {
		ClusterMasterExecutorImpl clusterMasterExecutorImpl =
			new ClusterMasterExecutorImpl();

		ReflectionTestUtil.setFieldValue(
			clusterMasterExecutorImpl, "_clusterExecutor",
			_getMockClusterExecutor());

		clusterMasterExecutorImpl.activate(_bundleContext);
		clusterMasterExecutorImpl.deactivate();
	}

	@Test
	public void testNotifyMasterTokenTransitionListeners() {

		// Test 1, notify when master is required

		ClusterMasterExecutorImpl clusterMasterExecutorImpl =
			new ClusterMasterExecutorImpl();

		MockClusterMasterTokenTransitionListener
			mockClusterMasterTokenTransitionListener =
				new MockClusterMasterTokenTransitionListener();

		clusterMasterExecutorImpl.addClusterMasterTokenTransitionListener(
			mockClusterMasterTokenTransitionListener);

		clusterMasterExecutorImpl.notifyMasterTokenTransitionListeners(true);

		Assert.assertTrue(
			mockClusterMasterTokenTransitionListener.
				isMasterTokenAcquiredNotified());
		Assert.assertFalse(
			mockClusterMasterTokenTransitionListener.
				isMasterTokenReleasedNotified());

		// Test 2, notify when master is released

		clusterMasterExecutorImpl = new ClusterMasterExecutorImpl();

		mockClusterMasterTokenTransitionListener =
			new MockClusterMasterTokenTransitionListener();

		clusterMasterExecutorImpl.addClusterMasterTokenTransitionListener(
			mockClusterMasterTokenTransitionListener);

		clusterMasterExecutorImpl.notifyMasterTokenTransitionListeners(false);

		Assert.assertFalse(
			mockClusterMasterTokenTransitionListener.
				isMasterTokenAcquiredNotified());
		Assert.assertTrue(
			mockClusterMasterTokenTransitionListener.
				isMasterTokenReleasedNotified());
	}

	private Closeable _activate(
		ClusterMasterExecutorImpl clusterMasterExecutorImpl) {

		clusterMasterExecutorImpl.activate(_bundleContext);

		return clusterMasterExecutorImpl::deactivate;
	}

	private MockClusterExecutor _getMockClusterExecutor() {
		MockClusterExecutor mockClusterExecutor = new MockClusterExecutor();

		ReflectionTestUtil.setFieldValue(
			mockClusterExecutor, "_clusterChannelFactory",
			new TestClusterChannelFactory());
		ReflectionTestUtil.setFieldValue(
			mockClusterExecutor, "_portalExecutorManager",
			new MockPortalExecutorManager());
		ReflectionTestUtil.setFieldValue(
			mockClusterExecutor, "_serviceTrackerList",
			ServiceTrackerListFactory.open(
				_bundleContext, ClusterEventListener.class));

		mockClusterExecutor.initialize(
			"test-channel-logic-name-mock", "test-channel-properties-mock",
			"test-channel-name-mock");

		return mockClusterExecutor;
	}

	private static final MethodHandler _BAD_METHOD_HANDLER = new MethodHandler(
		new MethodKey());

	private static final Address _TEST_ADDRESS = new TestAddress(-1);

	private static final MethodKey _TEST_METHOD = new MethodKey(
		TestBean.class, "testMethod1", String.class);

	private static final BundleContext _bundleContext =
		SystemBundleUtil.getBundleContext();

	private static class MockClusterExecutor extends ClusterExecutorImpl {

		@Override
		public FutureClusterResponses execute(ClusterRequest clusterRequest) {
			if (clusterRequest.getPayload() == _BAD_METHOD_HANDLER) {
				throw new RuntimeException();
			}

			return super.execute(clusterRequest);
		}

		public Address getCoordinatorAddress() {
			ClusterChannel clusterChannel = getClusterChannel();

			ClusterReceiver clusterReceiver =
				clusterChannel.getClusterReceiver();

			return clusterReceiver.getCoordinatorAddress();
		}

		public String getLocalClusterNodeId() {
			ClusterNode clusterNode = getLocalClusterNode();

			return clusterNode.getClusterNodeId();
		}

		@Override
		public boolean isClusterNodeAlive(String clusterNodeId) {
			if (Validator.isNull(clusterNodeId)) {
				throw new NullPointerException();
			}

			return super.isClusterNodeAlive(clusterNodeId);
		}

		public void setCoordinatorAddress(Address address) throws Exception {
			ClusterChannel clusterChannel = getClusterChannel();

			ClusterReceiver clusterReceiver =
				clusterChannel.getClusterReceiver();

			Field field = ReflectionUtil.getDeclaredField(
				BaseClusterReceiver.class, "_coordinatorAddress");

			field.set(clusterReceiver, address);
		}

	}

	private static class MockClusterMasterTokenTransitionListener
		implements ClusterMasterTokenTransitionListener {

		public boolean isMasterTokenAcquiredNotified() {
			return _masterTokenAcquiredNotified;
		}

		public boolean isMasterTokenReleasedNotified() {
			return _masterTokenReleasedNotified;
		}

		@Override
		public void masterTokenAcquired() {
			_masterTokenAcquiredNotified = true;
		}

		@Override
		public void masterTokenReleased() {
			_masterTokenReleasedNotified = true;
		}

		private boolean _masterTokenAcquiredNotified;
		private boolean _masterTokenReleasedNotified;

	}

}