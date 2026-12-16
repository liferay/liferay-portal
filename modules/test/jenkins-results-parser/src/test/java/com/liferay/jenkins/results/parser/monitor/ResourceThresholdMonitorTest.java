/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser.monitor;

import com.liferay.jenkins.results.parser.JenkinsMaster;
import com.liferay.jenkins.results.parser.JenkinsMasterTestUtil;
import com.liferay.jenkins.results.parser.JenkinsResultsParserUtil;
import com.liferay.jenkins.results.parser.RandomTestUtil;
import com.liferay.jenkins.results.parser.ReflectionTestUtil;

import java.io.IOException;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * @author Brittney Nguyen
 */
public class ResourceThresholdMonitorTest
	extends com.liferay.jenkins.results.parser.Test {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		mockEnvironment(Collections.<String, String>emptyMap());
	}

	@Test
	public void testExecuteBlacklistedJenkinsMaster() throws Exception {
		mockURLReaders();

		setShellCommandExitValue("cat /proc/meminfo", mockShell(), 255);
		setURLReaderException(
			new IOException(RandomTestUtil.randomString()), "/prometheus");

		_testExecuteBlacklistedJenkinsMaster("disk", false);
		_testExecuteBlacklistedJenkinsMaster("disk", true);
		_testExecuteBlacklistedJenkinsMaster("executor.utilization", false);
		_testExecuteBlacklistedJenkinsMaster("executor.utilization", true);
		_testExecuteBlacklistedJenkinsMaster("queue.depth", false);
		_testExecuteBlacklistedJenkinsMaster("queue.depth", true);
		_testExecuteBlacklistedJenkinsMaster("ram", false);
		_testExecuteBlacklistedJenkinsMaster("ram", true);
	}

	@Test
	public void testExecuteCapacityBound() throws Exception {
		_testExecuteCapacityBound(
			"1.125899906842623E15", MonitorResult.Status.OK);
		_testExecuteCapacityBound(
			"1.125899906842624E15", MonitorResult.Status.WARN);
	}

	@Test
	public void testExecuteDisk() throws Exception {
		Properties monitorProperties = _newDiskProperties(
			_newFileStoreScrape("3.7194141696E10", "7.7849452544E10"));

		monitorProperties.setProperty("monitor[a].threshold[warn]", "90");

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(MonitorResult.Status.OK, monitorResult.getStatus());

		Map<String, String> metrics = monitorResult.getMetrics();

		String disk = metrics.get("disk");

		Assert.assertTrue(disk, disk.startsWith("52.2"));

		String message = monitorResult.getMessage();

		Assert.assertTrue(message, message.contains("52.2%"));
		Assert.assertTrue(message, message.contains("within its thresholds"));
		Assert.assertTrue(message, message.contains(MonitorTestUtil.MOUNT));
	}

	@Test
	public void testExecuteDiskDeviceMismatch() throws Exception {
		Properties monitorProperties = _newDiskProperties(
			MonitorTestUtil.newScrape(
				MonitorTestUtil.newSample(
					"file_store", MonitorTestUtil.MOUNT + " (/dev/root)",
					"default_jenkins_file_store_capacity_bytes",
					"7.7849452544E10")));

		monitorProperties.setProperty("monitor[a].threshold[warn]", "90");

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(MonitorResult.Status.CRITICAL, monitorResult.getStatus());

		Map<String, String> metrics = monitorResult.getMetrics();

		Assert.assertTrue(metrics.isEmpty());

		testEquals(
			JenkinsResultsParserUtil.combine(
				"The file store mounted at ", MonitorTestUtil.MOUNT, " on ",
				monitorProperties.getProperty(
					"monitor[a].parameter[master.name]"),
				" is on /dev/root, expected ", MonitorTestUtil.DEVICE),
			monitorResult.getMessage());
	}

	@Test
	public void testExecuteDiskImplausibleCapacity() throws Exception {
		Properties monitorProperties = _newDiskProperties(
			_newFileStoreScrape("3.7194141696E10", "9.223372036853727E18"));

		monitorProperties.setProperty("monitor[a].threshold[warn]", "1");

		_assertIndeterminate(monitorProperties);
	}

	@Test
	public void testExecuteDiskMountAbsent() throws Exception {
		Properties monitorProperties = _newDiskProperties(
			MonitorTestUtil.newScrape(
				MonitorTestUtil.newSample(
					"file_store",
					MonitorTestUtil.newFileStore(
						MonitorTestUtil.MOUNT + "/userContent"),
					"default_jenkins_file_store_capacity_bytes",
					"7.7849452544E10")));

		monitorProperties.setProperty("monitor[a].threshold[warn]", "90");

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(MonitorResult.Status.CRITICAL, monitorResult.getStatus());

		Map<String, String> metrics = monitorResult.getMetrics();

		Assert.assertTrue(metrics.isEmpty());

		testEquals(
			JenkinsResultsParserUtil.combine(
				"No file store is mounted at ", MonitorTestUtil.MOUNT, " on ",
				monitorProperties.getProperty(
					"monitor[a].parameter[master.name]")),
			monitorResult.getMessage());
	}

	@Test
	public void testExecuteExecutorUtilization() throws Exception {
		String label = RandomTestUtil.randomString();

		Properties monitorProperties = _newScrapeProperties(
			"executor.utilization",
			MonitorTestUtil.newScrape(
				MonitorTestUtil.newSample(
					"label", label, "default_jenkins_executors_busy", "3.0"),
				MonitorTestUtil.newSample(
					"label", label, "default_jenkins_executors_defined",
					"4.0")),
			"label", label);

		monitorProperties.setProperty("monitor[a].threshold[critical]", "90");
		monitorProperties.setProperty("monitor[a].threshold[warn]", "70");

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(MonitorResult.Status.WARN, monitorResult.getStatus());

		Map<String, String> metrics = monitorResult.getMetrics();

		testEquals("75.0", metrics.get("executor.utilization"));
	}

	@Test
	public void testExecuteIndeterminateMessage() throws Exception {
		String label = RandomTestUtil.randomString();

		Properties monitorProperties = _newScrapeProperties(
			"queue.depth",
			MonitorTestUtil.newScrape(MonitorTestUtil.newMetricName() + " 1.0"),
			"label", label);

		monitorProperties.setProperty("monitor[a].threshold[warn]", "25");

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(MonitorResult.Status.WARN, monitorResult.getStatus());

		String message = monitorResult.getMessage();

		Assert.assertTrue(message, message.contains("queue depth metric"));
		Assert.assertTrue(message, message.contains(label));
	}

	@Test
	public void testExecuteMetricAbsent() throws Exception {
		Properties monitorProperties = _newScrapeProperties(
			"queue.depth",
			MonitorTestUtil.newScrape(
				MonitorTestUtil.newSample(
					"label", RandomTestUtil.randomString(),
					"default_jenkins_executors_queue_length", "5.0")),
			"label", RandomTestUtil.randomString());

		monitorProperties.setProperty("monitor[a].threshold[warn]", "25");

		_assertIndeterminate(monitorProperties);
	}

	@Test
	public void testExecuteMetricAbsentPartial() throws Exception {
		String label = RandomTestUtil.randomString();

		_assertIndeterminateWithThreshold(
			_newDiskProperties(
				MonitorTestUtil.newScrape(
					MonitorTestUtil.newSample(
						"file_store", MonitorTestUtil.FILE_STORE,
						"default_jenkins_file_store_capacity_bytes",
						"7.7849452544E10"))));
		_assertIndeterminateWithThreshold(
			_newScrapeProperties(
				"executor.utilization",
				MonitorTestUtil.newScrape(
					MonitorTestUtil.newSample(
						"label", label, "default_jenkins_executors_busy",
						"3.0")),
				"label", label));
	}

	@Test
	public void testExecuteQueueDepth() throws Exception {
		String label = RandomTestUtil.randomString();

		Properties monitorProperties = _newScrapeProperties(
			"queue.depth",
			MonitorTestUtil.newScrape(
				MonitorTestUtil.newSample(
					"label", label, "default_jenkins_executors_queue_length",
					"30.0")),
			"label", label);

		monitorProperties.setProperty("monitor[a].threshold[warn]", "25");

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(MonitorResult.Status.WARN, monitorResult.getStatus());

		Map<String, String> metrics = monitorResult.getMetrics();

		testEquals("30.0", metrics.get("queue.depth"));

		String message = monitorResult.getMessage();

		Assert.assertFalse(message, message.contains("%"));
		Assert.assertTrue(
			message, message.contains("exceeding its threshold of 25"));
		Assert.assertTrue(message, message.contains("is at 30,"));
	}

	@Test
	public void testExecuteRAM() throws Exception {
		_testExecuteRAM(
			MonitorResult.Status.OK, "26.2", 23791372L, 32249488L, "50");
		_testExecuteRAM(
			MonitorResult.Status.WARN, "90.0", 3224948L, 32249488L, "50");
	}

	@Test
	public void testExecuteRAMMessage() throws Exception {
		_mockMemoryInfo(MonitorTestUtil.newMemoryInfo(3224948L, 32249488L));

		String masterName = MonitorTestUtil.newJenkinsMasterName();

		Properties monitorProperties = _newMonitorProperties(masterName, "ram");

		monitorProperties.setProperty("monitor[a].threshold[warn]", "50");

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(MonitorResult.Status.WARN, monitorResult.getStatus());

		String message = monitorResult.getMessage();

		Assert.assertTrue(
			message, message.contains("The RAM metric on " + masterName));
		Assert.assertTrue(
			message, message.contains("exceeding its threshold of 50%"));
		Assert.assertTrue(message, message.contains("is at 90.0%"));
	}

	@Test
	public void testExecuteRAMStraySelector() throws Exception {
		_mockMemoryInfo(MonitorTestUtil.newMemoryInfo(23791372L, 32249488L));

		String masterName = MonitorTestUtil.newJenkinsMasterName();

		Properties monitorProperties = _newMonitorProperties(masterName, "ram");

		monitorProperties.setProperty(
			"monitor[a].parameter[label]", RandomTestUtil.randomString());
		monitorProperties.setProperty("monitor[a].threshold[warn]", "50");

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(MonitorResult.Status.OK, monitorResult.getStatus());

		Map<String, String> metrics = monitorResult.getMetrics();

		String ram = metrics.get("ram");

		Assert.assertTrue(ram, ram.startsWith("26.2"));
	}

	@Test
	public void testExecuteRAMUnavailable() throws Exception {
		_assertRAMUnavailable("");
		_assertRAMUnavailable(MonitorTestUtil.newScrape("MemAvailable: 8 kB"));
		_assertRAMUnavailable(MonitorTestUtil.newScrape("MemTotal: 8 kB"));
		_assertRAMUnavailable(RandomTestUtil.randomString());
	}

	@Test
	public void testExecuteRAMUnreachable() throws Exception {
		setShellCommandExitValue("cat /proc/meminfo", mockShell(), 255);

		String masterName = MonitorTestUtil.newJenkinsMasterName();

		Properties monitorProperties = _newMonitorProperties(masterName, "ram");

		monitorProperties.setProperty("monitor[a].threshold[warn]", "50");

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(MonitorResult.Status.CRITICAL, monitorResult.getStatus());

		String message = monitorResult.getMessage();

		Assert.assertTrue(
			message,
			message.contains(
				"Unable to read the RAM metric for " + masterName));
	}

	@Test
	public void testExecuteReadFailure() throws Exception {
		_testExecuteReadFailure(
			"java.io.IOException", new IOException(), "queue.depth",
			"queue depth metric");

		String message = RandomTestUtil.randomString();

		_testExecuteReadFailure(
			message, new IOException(message), "disk", "disk metric");
		_testExecuteReadFailure(
			message, new IOException(message), "queue.depth",
			"queue depth metric");
	}

	@Test
	public void testExecuteThresholds() throws Exception {
		_testExecuteThresholds(
			"90", MonitorResult.Status.CRITICAL, "90.0", "80");
		_testExecuteThresholds(
			"90", MonitorResult.Status.CRITICAL, "95.0", null);
		_testExecuteThresholds(
			"90", MonitorResult.Status.CRITICAL, "99.0", "80");
		_testExecuteThresholds("90", MonitorResult.Status.OK, "20.0", "80");
		_testExecuteThresholds("90", MonitorResult.Status.OK, "79.0", "80");
		_testExecuteThresholds("90", MonitorResult.Status.OK, "85.0", null);
		_testExecuteThresholds("90", MonitorResult.Status.WARN, "80.0", "80");
		_testExecuteThresholds("90", MonitorResult.Status.WARN, "89.0", "80");
		_testExecuteThresholds(null, MonitorResult.Status.WARN, "95.0", "80");
	}

	@Test
	public void testExecuteThresholdsInverted() throws Exception {
		_testExecuteThresholds(
			"50", MonitorResult.Status.CRITICAL, "60.0", "80");
		_testExecuteThresholds(
			"50", MonitorResult.Status.CRITICAL, "90.0", "80");
		_testExecuteThresholds("50", MonitorResult.Status.OK, "40.0", "80");
	}

	@Test
	public void testExecuteZeroDenominator() throws Exception {
		_assertIndeterminateWithThreshold(
			_newDiskProperties(_newFileStoreScrape("0.0", "0.0")));

		String label = RandomTestUtil.randomString();

		_assertIndeterminateWithThreshold(
			_newScrapeProperties(
				"executor.utilization",
				MonitorTestUtil.newScrape(
					MonitorTestUtil.newSample(
						"label", label, "default_jenkins_executors_busy",
						"0.0"),
					MonitorTestUtil.newSample(
						"label", label, "default_jenkins_executors_defined",
						"0.0")),
				"label", label));

		_assertRAMUnavailable(MonitorTestUtil.newMemoryInfo(0L, 0L));
	}

	@Test
	public void testGetLinkURLs() {
		String masterName = RandomTestUtil.randomString();

		String masterRemoteURL = JenkinsResultsParserUtil.combine(
			"https://", masterName, ".liferay.com/");

		JenkinsMasterTestUtil.getJenkinsMaster(
			masterName, masterRemoteURL, "http://" + masterName);

		Properties monitorProperties = _newMonitorProperties(masterName, "ram");

		monitorProperties.setProperty("monitor[a].threshold[warn]", "50");

		Monitor monitor = _newMonitor(monitorProperties);

		testEquals(
			Collections.singletonList(masterRemoteURL), monitor.getLinkURLs());
	}

	@Test
	public void testNewMonitorInvalidMetric() {
		_testNewMonitorInvalidMetric("");
		_testNewMonitorInvalidMetric(RandomTestUtil.randomString());
	}

	@Test
	public void testNewMonitorInvalidThreshold() {
		_testNewMonitorInvalidThreshold("critical", "-1");
		_testNewMonitorInvalidThreshold(
			"critical", RandomTestUtil.randomString());
		_testNewMonitorInvalidThreshold("warn", "-1");
		_testNewMonitorInvalidThreshold("warn", RandomTestUtil.randomString());
	}

	@Test
	public void testNewMonitorMissingDiskParameter() {
		_testNewMonitorMissingDiskParameter("device");
		_testNewMonitorMissingDiskParameter("mount");
	}

	@Test
	public void testNewMonitorMissingProperty() {
		_testNewMonitorMissingProperty("executor.utilization", "label");
		_testNewMonitorMissingProperty("queue.depth", "label");
		_testNewMonitorMissingProperty("ram", "master.name");
	}

	@Test
	public void testNewMonitorMissingThresholds() {
		Properties monitorProperties = _newMonitorProperties(
			MonitorTestUtil.newJenkinsMasterName(), "ram");

		_testNewMonitorExpectedIllegalArgumentException(monitorProperties);
	}

	@Test
	public void testNewMonitorMissingThresholdsMessage() {
		Properties monitorProperties = _newMonitorProperties(
			MonitorTestUtil.newJenkinsMasterName(), "ram");

		try {
			_newMonitor(monitorProperties);

			Assert.fail();
		}
		catch (IllegalArgumentException illegalArgumentException) {
			String message = illegalArgumentException.getMessage();

			Assert.assertTrue(
				message, message.contains("monitor[a].threshold[critical]"));
			Assert.assertTrue(
				message, message.contains("monitor[a].threshold[warn]"));
		}
	}

	@Test
	public void testNewMonitorUnknownMaster() {
		Properties monitorProperties = _newMonitorProperties(
			RandomTestUtil.randomString(), "ram");

		monitorProperties.setProperty("monitor[a].threshold[warn]", "50");

		try {
			_newMonitor(monitorProperties);

			Assert.fail();
		}
		catch (RuntimeException runtimeException) {
			Throwable throwable = runtimeException.getCause();

			Assert.assertTrue(
				String.valueOf(throwable),
				throwable instanceof IllegalArgumentException);
		}
	}

	private void _assertIndeterminate(Properties monitorProperties) {
		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(MonitorResult.Status.WARN, monitorResult.getStatus());

		Map<String, String> metrics = monitorResult.getMetrics();

		Assert.assertTrue(metrics.isEmpty());
	}

	private void _assertIndeterminateWithThreshold(
		Properties monitorProperties) {

		monitorProperties.setProperty("monitor[a].threshold[warn]", "50");

		_assertIndeterminate(monitorProperties);
	}

	private void _assertRAMUnavailable(String memoryInfo) throws Exception {
		_mockMemoryInfo(memoryInfo);

		String masterName = MonitorTestUtil.newJenkinsMasterName();

		Properties monitorProperties = _newMonitorProperties(masterName, "ram");

		monitorProperties.setProperty("monitor[a].threshold[warn]", "50");

		_assertIndeterminate(monitorProperties);

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(
			"Unable to determine the RAM metric for " + masterName,
			monitorResult.getMessage());
	}

	private MonitorResult _execute(Properties monitorProperties) {
		Monitor monitor = _newMonitor(monitorProperties);

		return monitor.execute();
	}

	private void _mockMemoryInfo(String memoryInfo) throws Exception {
		setShellCommandOutput("cat /proc/meminfo", mockShell(), memoryInfo);
	}

	private Properties _newDiskProperties(String scrape) throws Exception {
		Properties monitorProperties = _newScrapeProperties(
			"disk", scrape, "mount", MonitorTestUtil.MOUNT);

		monitorProperties.setProperty(
			"monitor[a].parameter[device]", MonitorTestUtil.DEVICE);

		return monitorProperties;
	}

	private String _newFileStoreScrape(String available, String capacity) {
		return MonitorTestUtil.newScrape(
			MonitorTestUtil.newSample(
				"file_store", MonitorTestUtil.FILE_STORE,
				"default_jenkins_file_store_available_bytes", available),
			MonitorTestUtil.newSample(
				"file_store", MonitorTestUtil.FILE_STORE,
				"default_jenkins_file_store_capacity_bytes", capacity));
	}

	private Monitor _newMonitor(Properties monitorProperties) {
		List<MonitorConfig> monitorConfigs =
			MonitorConfigLoader.getMonitorConfigs(monitorProperties);

		return MonitorFactory.newMonitor(monitorConfigs.get(0));
	}

	private Properties _newMonitorProperties(String masterName, String metric) {
		Properties monitorProperties = new Properties();

		monitorProperties.setProperty(
			"monitor[a].parameter[master.name]", masterName);
		monitorProperties.setProperty("monitor[a].parameter[metric]", metric);
		monitorProperties.setProperty("monitor[a].type", "resource-threshold");

		return monitorProperties;
	}

	private Properties _newScrapeProperties(
			String metric, String scrape, String selectorName,
			String selectorValue)
		throws Exception {

		mockURLReaders();

		setURLReaderOutput(scrape, "/prometheus");

		String masterName = MonitorTestUtil.newJenkinsMasterName();

		Properties monitorProperties = _newMonitorProperties(
			masterName, metric);

		monitorProperties.setProperty(
			"monitor[a].parameter[" + selectorName + "]", selectorValue);

		return monitorProperties;
	}

	private void _testExecuteBlacklistedJenkinsMaster(
		String metric, boolean whitelisted) {

		String masterName = MonitorTestUtil.newJenkinsMasterName();

		Properties monitorProperties = _newMonitorProperties(
			masterName, metric);

		monitorProperties.setProperty(
			"monitor[a].parameter[device]", MonitorTestUtil.DEVICE);
		monitorProperties.setProperty(
			"monitor[a].parameter[label]", RandomTestUtil.randomString());
		monitorProperties.setProperty(
			"monitor[a].parameter[mount]", MonitorTestUtil.MOUNT);
		monitorProperties.setProperty("monitor[a].threshold[warn]", "1");

		JenkinsMaster jenkinsMaster = JenkinsMaster.getInstance(masterName);

		ReflectionTestUtil.setFieldValue(jenkinsMaster, "_blacklisted", true);
		ReflectionTestUtil.setFieldValue(
			jenkinsMaster, "_whitelisted", whitelisted);

		MonitorResult monitorResult = _execute(monitorProperties);

		if (!whitelisted) {
			String message = monitorResult.getMessage();

			Assert.assertTrue(message.startsWith("Unable to read the "));

			testEquals(
				MonitorResult.Status.CRITICAL, monitorResult.getStatus());

			return;
		}

		testEquals(masterName + " is blacklisted", monitorResult.getMessage());

		Map<String, String> metrics = monitorResult.getMetrics();

		Assert.assertTrue(metrics.isEmpty());

		testEquals(MonitorResult.Status.OK, monitorResult.getStatus());
	}

	private void _testExecuteCapacityBound(
			String capacity, MonitorResult.Status expectedStatus)
		throws Exception {

		Properties monitorProperties = _newDiskProperties(
			_newFileStoreScrape("1.0E15", capacity));

		monitorProperties.setProperty("monitor[a].threshold[warn]", "99");

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(expectedStatus, monitorResult.getStatus());
	}

	private void _testExecuteRAM(
			MonitorResult.Status expectedStatus, String expectedValue,
			long memoryAvailable, long memoryTotal, String warnThreshold)
		throws Exception {

		_mockMemoryInfo(
			MonitorTestUtil.newMemoryInfo(memoryAvailable, memoryTotal));

		String masterName = MonitorTestUtil.newJenkinsMasterName();

		Properties monitorProperties = _newMonitorProperties(masterName, "ram");

		monitorProperties.setProperty(
			"monitor[a].threshold[warn]", warnThreshold);

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(expectedStatus, monitorResult.getStatus());

		Map<String, String> metrics = monitorResult.getMetrics();

		String ram = metrics.get("ram");

		Assert.assertTrue(ram, ram.startsWith(expectedValue));
	}

	private void _testExecuteReadFailure(
			String expectedMessage, IOException ioException, String metric,
			String metricDescription)
		throws Exception {

		mockURLReaders();

		setURLReaderException(ioException, "/prometheus");

		String masterName = MonitorTestUtil.newJenkinsMasterName();

		Properties monitorProperties = _newMonitorProperties(
			masterName, metric);

		monitorProperties.setProperty(
			"monitor[a].parameter[device]", MonitorTestUtil.DEVICE);
		monitorProperties.setProperty(
			"monitor[a].parameter[label]", RandomTestUtil.randomString());
		monitorProperties.setProperty(
			"monitor[a].parameter[mount]", MonitorTestUtil.MOUNT);
		monitorProperties.setProperty("monitor[a].threshold[warn]", "25");

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(MonitorResult.Status.CRITICAL, monitorResult.getStatus());

		Map<String, String> metrics = monitorResult.getMetrics();

		Assert.assertTrue(metrics.isEmpty());

		String message = monitorResult.getMessage();

		Assert.assertTrue(message, message.contains(expectedMessage));
		Assert.assertTrue(message, message.contains(masterName));
		Assert.assertTrue(message, message.contains(metricDescription));
	}

	private void _testExecuteThresholds(
			String criticalThreshold, MonitorResult.Status expectedStatus,
			String value, String warnThreshold)
		throws Exception {

		String label = RandomTestUtil.randomString();

		Properties monitorProperties = _newScrapeProperties(
			"queue.depth",
			MonitorTestUtil.newScrape(
				MonitorTestUtil.newSample(
					"label", label, "default_jenkins_executors_queue_length",
					value)),
			"label", label);

		if (criticalThreshold != null) {
			monitorProperties.setProperty(
				"monitor[a].threshold[critical]", criticalThreshold);
		}

		if (warnThreshold != null) {
			monitorProperties.setProperty(
				"monitor[a].threshold[warn]", warnThreshold);
		}

		MonitorResult monitorResult = _execute(monitorProperties);

		testEquals(expectedStatus, monitorResult.getStatus());
	}

	private void _testNewMonitorExpectedIllegalArgumentException(
		Properties monitorProperties) {

		try {
			_newMonitor(monitorProperties);

			Assert.fail();
		}
		catch (IllegalArgumentException illegalArgumentException) {
		}
	}

	private void _testNewMonitorInvalidMetric(String value) {
		Properties monitorProperties = _newMonitorProperties(
			MonitorTestUtil.newJenkinsMasterName(), "ram");

		monitorProperties.setProperty("monitor[a].parameter[metric]", value);
		monitorProperties.setProperty("monitor[a].threshold[warn]", "80");

		_testNewMonitorExpectedIllegalArgumentException(monitorProperties);
	}

	private void _testNewMonitorInvalidThreshold(String name, String value) {
		Properties monitorProperties = _newMonitorProperties(
			MonitorTestUtil.newJenkinsMasterName(), "ram");

		monitorProperties.setProperty(
			"monitor[a].threshold[" + name + "]", value);

		_testNewMonitorExpectedIllegalArgumentException(monitorProperties);
	}

	private void _testNewMonitorMissingDiskParameter(String name) {
		Properties monitorProperties = _newMonitorProperties(
			MonitorTestUtil.newJenkinsMasterName(), "disk");

		monitorProperties.setProperty(
			"monitor[a].parameter[device]", MonitorTestUtil.DEVICE);
		monitorProperties.setProperty(
			"monitor[a].parameter[mount]", MonitorTestUtil.MOUNT);
		monitorProperties.setProperty("monitor[a].threshold[warn]", "80");

		monitorProperties.remove("monitor[a].parameter[" + name + "]");

		try {
			_newMonitor(monitorProperties);

			Assert.fail();
		}
		catch (IllegalArgumentException illegalArgumentException) {
			String message = illegalArgumentException.getMessage();

			Assert.assertTrue(
				message,
				message.contains("monitor[a].parameter[" + name + "]"));
		}
	}

	private void _testNewMonitorMissingProperty(String metric, String name) {
		Properties monitorProperties = _newMonitorProperties(
			MonitorTestUtil.newJenkinsMasterName(), metric);

		monitorProperties.remove("monitor[a].parameter[" + name + "]");
		monitorProperties.setProperty("monitor[a].threshold[warn]", "80");

		_testNewMonitorExpectedIllegalArgumentException(monitorProperties);
	}

}