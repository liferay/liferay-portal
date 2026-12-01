/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.internal.registry;

import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.upgrade.DummyUpgradeStep;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.upgrade.UpgradeProcessFactory;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;

import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Carlos Sierra Andrés
 */
public class UpgradeStepRegistryTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testCreateUpgradeInfos() {
		UpgradeStepRegistry upgradeStepRegistry = _createUpgradeStepRegistry(
			true);

		TestUpgradeStep testUpgradeStep = new TestUpgradeStep();

		upgradeStepRegistry.register(
			"0.0.0", "1.0.0", testUpgradeStep, testUpgradeStep, testUpgradeStep,
			testUpgradeStep);

		List<UpgradeInfo> upgradeInfos = upgradeStepRegistry.getUpgradeInfos();

		UpgradeInfo upgradeInfo = upgradeInfos.get(0);

		Assert.assertEquals("0.0.0", upgradeInfo.getFromSchemaVersionString());
		Assert.assertFalse(upgradeInfo.isInitialization());
		Assert.assertEquals("1.0.0", upgradeInfo.getToSchemaVersionString());
		Assert.assertEquals(
			Arrays.asList(
				testUpgradeStep, testUpgradeStep, testUpgradeStep,
				testUpgradeStep),
			upgradeInfo.getUpgradeSteps());

		Assert.assertEquals(upgradeInfos.toString(), 1, upgradeInfos.size());
	}

	@Test
	public void testCreateUpgradeInfosWithNoSteps() {
		UpgradeStepRegistry upgradeStepRegistry = _createUpgradeStepRegistry(
			true);

		upgradeStepRegistry.register("0.0.0", "1.0.0");

		List<UpgradeInfo> upgradeInfos = upgradeStepRegistry.getUpgradeInfos();

		Assert.assertTrue(upgradeInfos.toString(), upgradeInfos.isEmpty());
	}

	@Test
	public void testCreateUpgradeInfosWithOneStep() {
		UpgradeStepRegistry upgradeStepRegistry = _createUpgradeStepRegistry(
			true);

		TestUpgradeStep testUpgradeStep = new TestUpgradeStep();

		upgradeStepRegistry.register("0.0.0", "1.0.0", testUpgradeStep);

		List<UpgradeInfo> upgradeInfos = upgradeStepRegistry.getUpgradeInfos();

		Assert.assertEquals(
			new UpgradeInfo("0.0.0", "1.0.0", testUpgradeStep),
			upgradeInfos.get(0));

		Assert.assertEquals(upgradeInfos.toString(), 1, upgradeInfos.size());
	}

	@Test
	public void testCreateUpgradeInfosWithPostUpgradeSteps() {
		_registerAndCheckPreAndPostUpgradeSteps(
			new UpgradeStep[0],
			new UpgradeStep[] {new TestUpgradeStep(), new TestUpgradeStep()});
	}

	@Test
	public void testCreateUpgradeInfosWithPreAndPostUpgradeSteps() {
		_registerAndCheckPreAndPostUpgradeSteps(
			new UpgradeStep[] {new TestUpgradeStep()},
			new UpgradeStep[] {new TestUpgradeStep()});
	}

	@Test
	public void testCreateUpgradeInfosWithPreUpgradeSteps() {
		_registerAndCheckPreAndPostUpgradeSteps(
			new UpgradeStep[] {new TestUpgradeStep(), new TestUpgradeStep()},
			new UpgradeStep[0]);
	}

	@Test
	public void testCreateUpgradeInfosWithSourceStackTraceElements() {
		UpgradeStepRegistry upgradeStepRegistry = _createUpgradeStepRegistry(
			true);

		upgradeStepRegistry.register(
			"0.0.0", "1.0.0", new TestUpgradeStep(), new TestUpgradeProcess());

		List<UpgradeInfo> upgradeInfos = upgradeStepRegistry.getUpgradeInfos();

		UpgradeInfo upgradeInfo = upgradeInfos.get(0);

		List<StackTraceElement> sourceStackTraceElements =
			upgradeInfo.getSourceStackTraceElements();

		_assertStackTraceElement(
			UpgradeStepRegistryTest.class,
			"testCreateUpgradeInfosWithSourceStackTraceElements",
			sourceStackTraceElements.get(0));
		Assert.assertNull(sourceStackTraceElements.get(1));
		_assertStackTraceElement(
			UpgradeStepRegistryTest.class,
			"testCreateUpgradeInfosWithSourceStackTraceElements",
			sourceStackTraceElements.get(2));
		_assertStackTraceElement(
			TestUpgradeProcess.class, "getPostUpgradeSteps",
			sourceStackTraceElements.get(3));

		Assert.assertEquals(
			sourceStackTraceElements.toString(), 4,
			sourceStackTraceElements.size());
	}

	@Test
	public void testGetInitializationStep() {
		UpgradeStepRegistry upgradeStepRegistry = _createUpgradeStepRegistry(
			true);

		upgradeStepRegistry.registerInitialization();

		List<UpgradeInfo> upgradeInfos = upgradeStepRegistry.getUpgradeInfos();

		UpgradeInfo upgradeInfo = upgradeInfos.get(0);

		Assert.assertEquals("0.0.0", upgradeInfo.getFromSchemaVersionString());
		Assert.assertTrue(upgradeInfo.isInitialization());
		Assert.assertEquals("1.0.0", upgradeInfo.getToSchemaVersionString());

		List<UpgradeStep> upgradeSteps = upgradeInfo.getUpgradeSteps();

		Assert.assertTrue(upgradeSteps.get(0) instanceof DummyUpgradeStep);
		Assert.assertEquals(upgradeSteps.toString(), 1, upgradeSteps.size());

		List<StackTraceElement> sourceStackTraceElements =
			upgradeInfo.getSourceStackTraceElements();

		_assertStackTraceElement(
			UpgradeStepRegistryTest.class, "testGetInitializationStep",
			sourceStackTraceElements.get(0));

		Assert.assertEquals(upgradeInfos.toString(), 1, upgradeInfos.size());
	}

	@Test
	public void testGetInitializationStepWhenAnUpgradeProcessIsRegistered() {
		UpgradeStepRegistry upgradeStepRegistry = _createUpgradeStepRegistry(
			true);

		upgradeStepRegistry.registerInitialization();

		upgradeStepRegistry.register("1.0.0", "2.0.0", new TestUpgradeStep());

		List<UpgradeInfo> upgradeInfos = upgradeStepRegistry.getUpgradeInfos();

		UpgradeInfo upgradeInfo = upgradeInfos.get(0);

		Assert.assertEquals("0.0.0", upgradeInfo.getFromSchemaVersionString());
		Assert.assertTrue(upgradeInfo.isInitialization());
		Assert.assertEquals("2.0.0", upgradeInfo.getToSchemaVersionString());

		List<UpgradeStep> upgradeSteps = upgradeInfo.getUpgradeSteps();

		Assert.assertTrue(upgradeSteps.get(0) instanceof DummyUpgradeStep);
		Assert.assertEquals(upgradeSteps.toString(), 1, upgradeSteps.size());

		Assert.assertEquals(upgradeInfos.toString(), 2, upgradeInfos.size());
	}

	@Test
	public void testGetReleaseCreationSourceStackTraceElements() {
		UpgradeStepRegistry upgradeStepRegistry = _createUpgradeStepRegistry(
			true);

		upgradeStepRegistry.registerReleaseCreationUpgradeSteps(
			new TestUpgradeStep(), new TestUpgradeProcess());

		List<StackTraceElement> sourceStackTraceElements =
			upgradeStepRegistry.getReleaseCreationSourceStackTraceElements();

		_assertStackTraceElement(
			UpgradeStepRegistryTest.class,
			"testGetReleaseCreationSourceStackTraceElements",
			sourceStackTraceElements.get(0));
		_assertStackTraceElement(
			UpgradeStepRegistryTest.class,
			"testGetReleaseCreationSourceStackTraceElements",
			sourceStackTraceElements.get(1));

		Assert.assertEquals(
			sourceStackTraceElements.toString(), 2,
			sourceStackTraceElements.size());
	}

	@Test
	public void testGetUpgradeStepRegistratorClassName() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		ServiceRegistration<UpgradeStepRegistrator> serviceRegistration =
			bundleContext.registerService(
				UpgradeStepRegistrator.class, new TestUpgradeStepRegistrator(),
				null);

		try {
			UpgradeStepRegistry upgradeStepRegistry = new UpgradeStepRegistry(
				bundleContext, true, serviceRegistration.getReference());

			Assert.assertEquals(
				TestUpgradeStepRegistrator.class.getName(),
				upgradeStepRegistry.getUpgradeStepRegistratorClassName());
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	@Test
	public void testSkipInitializationStepWhenAnUpgradeProcessIsRegisteredAndPortalNotUpgraded() {
		UpgradeStepRegistry upgradeStepRegistry = _createUpgradeStepRegistry(
			false);

		upgradeStepRegistry.registerInitialization();

		TestUpgradeStep testUpgradeStep = new TestUpgradeStep();

		upgradeStepRegistry.register("1.0.0", "2.0.0", testUpgradeStep);

		List<UpgradeInfo> upgradeInfos = upgradeStepRegistry.getUpgradeInfos();

		Assert.assertEquals(
			new UpgradeInfo("1.0.0", "2.0.0", testUpgradeStep),
			upgradeInfos.get(0));

		Assert.assertEquals(upgradeInfos.toString(), 1, upgradeInfos.size());
	}

	@Test
	public void testSkipInitializationStepWhenPortalNotUpgraded() {
		UpgradeStepRegistry upgradeStepRegistry = _createUpgradeStepRegistry(
			false);

		upgradeStepRegistry.registerInitialization();

		List<UpgradeInfo> upgradeInfos = upgradeStepRegistry.getUpgradeInfos();

		Assert.assertEquals(upgradeInfos.toString(), 0, upgradeInfos.size());
	}

	private void _assertStackTraceElement(
		Class<?> expectedClass, String expectedMethodName,
		StackTraceElement stackTraceElement) {

		Assert.assertEquals(
			expectedClass.getName(), stackTraceElement.getClassName());
		Assert.assertTrue(stackTraceElement.getLineNumber() > 0);
		Assert.assertEquals(
			expectedMethodName, stackTraceElement.getMethodName());
	}

	private UpgradeStepRegistry _createUpgradeStepRegistry(
		boolean portalUpgraded) {

		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		ServiceRegistration<UpgradeStepRegistrator> serviceRegistration =
			bundleContext.registerService(
				UpgradeStepRegistrator.class,
				upgradeStepRegistry -> {
				},
				null);

		return new UpgradeStepRegistry(
			bundleContext, portalUpgraded, serviceRegistration.getReference());
	}

	private void _registerAndCheckPreAndPostUpgradeSteps(
		UpgradeStep[] preUpgradeSteps, UpgradeStep[] postUpgradeSteps) {

		UpgradeProcess upgradeProcess = new UpgradeProcess() {

			@Override
			protected void doUpgrade() throws Exception {
			}

			@Override
			protected UpgradeStep[] getPostUpgradeSteps() {
				return postUpgradeSteps;
			}

			@Override
			protected UpgradeStep[] getPreUpgradeSteps() {
				return preUpgradeSteps;
			}

		};

		UpgradeStepRegistry upgradeStepRegistry = _createUpgradeStepRegistry(
			true);

		upgradeStepRegistry.register("0.0.0", "1.0.0", upgradeProcess);

		UpgradeStep[] sortedUpgradeSteps = ArrayUtil.append(
			preUpgradeSteps, new UpgradeStep[] {upgradeProcess},
			postUpgradeSteps);

		List<UpgradeInfo> upgradeInfos = upgradeStepRegistry.getUpgradeInfos();

		UpgradeInfo upgradeInfo = upgradeInfos.get(0);

		Assert.assertEquals("0.0.0", upgradeInfo.getFromSchemaVersionString());
		Assert.assertEquals("1.0.0", upgradeInfo.getToSchemaVersionString());
		Assert.assertEquals(
			Arrays.asList(sortedUpgradeSteps), upgradeInfo.getUpgradeSteps());

		Assert.assertEquals(upgradeInfos.toString(), 1, upgradeInfos.size());
	}

	private static class TestUpgradeProcess extends UpgradeProcess {

		@Override
		protected void doUpgrade() {
		}

		@Override
		protected UpgradeStep[] getPostUpgradeSteps() {
			return new UpgradeStep[] {
				UpgradeProcessFactory.dropTables(RandomTestUtil.randomString())
			};
		}

		@Override
		protected UpgradeStep[] getPreUpgradeSteps() {
			return new UpgradeStep[] {new TestUpgradeStep()};
		}

	}

	private static class TestUpgradeStep implements UpgradeStep {

		@Override
		public void upgrade() {
		}

	}

	private static class TestUpgradeStepRegistrator
		implements UpgradeStepRegistrator {

		@Override
		public void register(Registry registry) {
			registry.registerInitialization();

			registry.register("1.0.0", "2.0.0", new TestUpgradeStep());
		}

	}

}