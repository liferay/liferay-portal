/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.k8s.agent.internal.osgi.commands.test;

import com.liferay.account.configuration.AccountEntryEmailConfiguration;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.client.extension.type.configuration.CETConfiguration;
import com.liferay.osgi.util.osgi.commands.OSGiCommands;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import java.lang.reflect.Method;

import java.util.ArrayList;
import java.util.Dictionary;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationEvent;
import org.osgi.service.cm.ConfigurationListener;

/**
 * @author Anna Zombori-Suszter
 */
@RunWith(Arquillian.class)
public class ClientExtensionOSGiCommandsTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@BeforeClass
	public static void setUpClass() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(
			ClientExtensionOSGiCommandsTest.class);

		_bundleContext = bundle.getBundleContext();

		Company company = CompanyTestUtil.addCompany();

		_companyWebId = company.getWebId();

		_configurationPids.add(
			ConfigurationTestUtil.createFactoryConfiguration(
				CETConfiguration.class.getName(),
				"liferay-test-cx-1/liferay.com",
				HashMapDictionaryBuilder.<String, Object>put(
					".client.extension.config.key",
					CETConfiguration.class.getName() +
						"~liferay-test-cx-1/liferay.com"
				).put(
					"baseURL", "${portalURL}/o/liferay-test-cx-1"
				).put(
					"dxp.lxc.liferay.com.virtualInstanceId", "default"
				).put(
					"name", "Liferay Test CX 1"
				).put(
					"projectName", "liferay-test-cx-1"
				).put(
					"test.only", "true"
				).put(
					"type", "customElement"
				).build()));
		_configurationPids.add(
			ConfigurationTestUtil.createFactoryConfiguration(
				CETConfiguration.class.getName(),
				"liferay-test-cx-2/liferay.com",
				HashMapDictionaryBuilder.<String, Object>put(
					".k8s.config.key",
					CETConfiguration.class.getName() + "~liferay-test-cx-2"
				).put(
					"baseURL", "${portalURL}/o/liferay-test-cx-2"
				).put(
					"dxp.lxc.liferay.com.virtualInstanceId", "default"
				).put(
					"name", "Liferay Test CX 2"
				).put(
					"projectName", "liferay-test-cx-2"
				).put(
					"test.only", "true"
				).put(
					"type", "customElement"
				).build()));
		_configurationPids.add(
			ConfigurationTestUtil.createFactoryConfiguration(
				AccountEntryEmailConfiguration.class.getName(),
				"liferay-test-cx-3/" + _companyWebId,
				HashMapDictionaryBuilder.<String, Object>put(
					".k8s.config.key",
					AccountEntryEmailConfiguration.class.getName() +
						"~liferay-test-cx-3/" + _companyWebId
				).put(
					"baseURL", "${portalURL}/o/liferay-test-cx-3"
				).put(
					"dxp.lxc.liferay.com.virtualInstanceId", _companyWebId
				).put(
					"name", "Liferay Test CX 3"
				).put(
					"projectName", "liferay-test-cx-3"
				).put(
					"test.only", "true"
				).put(
					"type", "instanceSettings"
				).build()));
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		for (String configurationPid : _configurationPids) {
			ConfigurationTestUtil.deleteConfiguration(configurationPid);
		}
	}

	@Test
	public void testGetConfiguration() {
		String pid =
			CETConfiguration.class.getName() + "~liferay-test-cx-1/liferay.com";

		Configuration configuration = _getConfiguration(pid);

		Assert.assertEquals(pid, configuration.getPid());
	}

	@Test
	public void testGetConfigurationNonexistentPid() {
		Assert.assertNull(_getConfiguration(RandomTestUtil.randomString()));
	}

	@Test
	public void testGetConfigurations() {
		_testGetConfigurations(
			List.of("deploymentType=agent"),
			List.of("Liferay Test CX 2", "Liferay Test CX 3"));
		_testGetConfigurations(
			List.of(
				"deploymentType=agent", "webId=" + _companyWebId,
				"type=instanceSettings"),
			List.of("Liferay Test CX 3"));
		_testGetConfigurations(
			List.of("deploymentType=bundle"), List.of("Liferay Test CX 1"));
		_testGetConfigurations(
			List.of("deploymentType=bundle", "type=customElement"),
			List.of("Liferay Test CX 1"));
		_testGetConfigurations(
			List.of(
				"deploymentType=prod", "name=" + RandomTestUtil.randomString()),
			List.of());
		_testGetConfigurations(
			List.of("name=" + RandomTestUtil.randomString()), List.of());
		_testGetConfigurations(
			List.of("type=customElement"),
			List.of("Liferay Test CX 1", "Liferay Test CX 2"));
		_testGetConfigurations(
			List.of("type=instanceSettings"), List.of("Liferay Test CX 3"));
		_testGetConfigurations(
			List.of("webId=" + _companyWebId), List.of("Liferay Test CX 3"));
		_testGetConfigurations(
			List.of("webId=default"),
			List.of("Liferay Test CX 1", "Liferay Test CX 2"));
		_testGetConfigurations(
			List.of("webId=liferay.com"),
			List.of("Liferay Test CX 1", "Liferay Test CX 2"));
		_testGetConfigurations(
			List.of(),
			List.of(
				"Liferay Test CX 1", "Liferay Test CX 2", "Liferay Test CX 3"));
		_testGetConfigurations(
			List.of(
				RandomTestUtil.randomString() + "=" +
					RandomTestUtil.randomString()),
			List.of());
		_testGetConfigurations(
			List.of(RandomTestUtil.randomString()), List.of());
		_testGetConfigurations(
			List.of(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()),
			List.of());
	}

	@Test
	public void testList() throws Exception {
		String output = _getOutput(() -> _list("deploymentType=bundle"));

		String[] lines = output.split(System.lineSeparator());

		Assert.assertTrue(lines.length >= 3);
		Assert.assertTrue(
			lines[0].matches(
				"\\| PID\\s*\\| Name\\s*\\| Type\\s*\\| Web ID\\s*\\|"));
		Assert.assertTrue(
			lines[2].matches(
				StringBundler.concat(
					"\\| ", _configurationPids.get(0),
					"\\s*\\| Liferay Test CX 1\\s*\\| customElement \\s*\\| ",
					"default\\s*\\|")));
	}

	@Test
	public void testReload() throws Exception {
		String pid =
			CETConfiguration.class.getName() + "~liferay-test-cx-1/liferay.com";

		_testReload(pid, "Reloaded configuration for PID " + pid);

		pid = RandomTestUtil.randomString();

		_testReload(pid, "Unable to find configuration for PID " + pid);
	}

	@Test
	public void testReloadConfiguration() throws Exception {
		String pid = _configurationPids.get(0);

		CountDownLatch countDownLatch = new CountDownLatch(2);

		List<Integer> types = new ArrayList<>();

		ConfigurationListener configurationListener = configurationEvent -> {
			if (Objects.equals(configurationEvent.getPid(), pid)) {
				types.add(configurationEvent.getType());

				countDownLatch.countDown();
			}
		};

		ServiceRegistration<ConfigurationListener> serviceRegistration =
			_bundleContext.registerService(
				ConfigurationListener.class, configurationListener, null);

		try {
			_reload(_getConfiguration(pid));

			Assert.assertTrue(countDownLatch.await(5, TimeUnit.SECONDS));

			Assert.assertTrue(types.contains(ConfigurationEvent.CM_DELETED));
			Assert.assertTrue(types.contains(ConfigurationEvent.CM_UPDATED));
			Assert.assertEquals(types.toString(), 2, types.size());
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	@Test
	public void testShow() throws Exception {
		_testShow(
			CETConfiguration.class.getName() + "~liferay-test-cx-1/liferay.com",
			"projectName: liferay-test-cx-1");

		String pid = RandomTestUtil.randomString();

		_testShow(pid, "Unable to find configuration for PID " + pid);
	}

	private Configuration _getConfiguration(String pid) {
		return ReflectionTestUtil.invoke(
			_osgiCommands, "_getConfiguration", new Class<?>[] {String.class},
			pid);
	}

	private Configuration[] _getConfigurations(String[] filterStrings) {
		return ReflectionTestUtil.invoke(
			_osgiCommands, "_getConfigurations",
			new Class<?>[] {String[].class}, (Object)filterStrings);
	}

	private String _getOutput(UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		PrintStream systemOutPrintStream = System.out;

		try {
			ByteArrayOutputStream byteArrayOutputStream =
				new ByteArrayOutputStream();

			System.setOut(new PrintStream(byteArrayOutputStream));

			unsafeRunnable.run();

			return byteArrayOutputStream.toString();
		}
		finally {
			System.setOut(systemOutPrintStream);
		}
	}

	private void _list(String... filterStrings) throws Exception {
		Class<?> clazz = _osgiCommands.getClass();

		Method method = clazz.getMethod("list", String[].class);

		method.invoke(_osgiCommands, (Object)filterStrings);
	}

	private void _reload(Configuration configuration) {
		ReflectionTestUtil.invoke(
			_osgiCommands, "_reload", new Class<?>[] {Configuration.class},
			configuration);
	}

	private void _reload(String pid) throws Exception {
		Class<?> clazz = _osgiCommands.getClass();

		Method method = clazz.getMethod("reload", String.class);

		method.invoke(_osgiCommands, pid);
	}

	private void _show(String pid) throws Exception {
		Class<?> clazz = _osgiCommands.getClass();

		Method method = clazz.getMethod("show", String.class);

		method.invoke(_osgiCommands, pid);
	}

	private void _testGetConfigurations(
		List<String> filterStrings, List<String> expectedNames) {

		Set<String> namesSet = new HashSet<>();

		Configuration[] configurations = _getConfigurations(
			ArrayUtil.append(
				filterStrings.toArray(new String[0]), "test.only=true"));

		if (configurations != null) {
			for (Configuration configuration : configurations) {
				Dictionary<String, Object> properties =
					configuration.getProperties();

				namesSet.add(String.valueOf(properties.get("name")));
			}
		}

		Assert.assertEquals(new HashSet<>(expectedNames), namesSet);
	}

	private void _testReload(String pid, String expectedOutput)
		throws Exception {

		String output = _getOutput(() -> _reload(pid));

		Assert.assertTrue(output.contains(expectedOutput));
	}

	private void _testShow(String pid, String expectedOutput) throws Exception {
		String output = _getOutput(() -> _show(pid));

		Assert.assertTrue(output.contains(expectedOutput));
	}

	private static BundleContext _bundleContext;
	private static String _companyWebId;
	private static final List<String> _configurationPids = new ArrayList<>();

	@Inject(filter = "osgi.command.scope=clientextension")
	private OSGiCommands _osgiCommands;

}