/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;

import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.concurrent.TimeoutException;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import org.junit.After;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/**
 * @author Calum Ragan
 */
public class JenkinsMasterTest extends com.liferay.jenkins.results.parser.Test {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		Environment.setInstance(Mockito.mock(Environment.class));

		mockURLReaders();

		_setUpMaster(
			read(new File(dependenciesDirs.get(0), "computer-api.json")),
			"test-9-1");
		_setUpMaster(
			_getRunningBuildsComputerAPIJSONObject().toString(), "test-9-2");

		_jenkinsMaster = JenkinsMasterTestUtil.getJenkinsMaster(
			"test-9-1", "http://test-9-1");
	}

	@After
	@Override
	public void tearDown() {
		super.tearDown();

		JenkinsMaster.maxRecentBatchAge = 120 * 1000;
	}

	@Test
	public void testExecuteBashCommand() throws Exception {
		Shell shell = mockShell();

		String command = "cat " + RandomTestUtil.randomString();

		setShellCommandOutput(command, shell, RandomTestUtil.randomString());

		_jenkinsMaster.executeBashCommand(command);

		Shell.ExecutionRequest executionRequest = _getExecutionRequest(shell);

		Assert.assertEquals(1000 * 60 * 5, executionRequest.getTimeout());

		String sshCommand = _getSSHCommand(executionRequest);

		Assert.assertTrue(
			sshCommand, sshCommand.contains("-o ConnectTimeout=60 "));
	}

	@Test
	public void testExecuteBashCommandNonzeroExitValue() throws Exception {
		Shell shell = mockShell();

		String command = "cat " + RandomTestUtil.randomString();

		setShellCommandExitValue(command, shell, 255);

		try {
			_jenkinsMaster.executeBashCommand(command, _MILLIS_TIMEOUT);

			Assert.fail();
		}
		catch (RuntimeException runtimeException) {
			String message = runtimeException.getMessage();

			Assert.assertTrue(message, message.contains("test-9-1"));
		}
	}

	@Test
	public void testExecuteBashCommandTimedOut() throws Exception {
		Shell shell = mockShell();

		String command = "cat " + RandomTestUtil.randomString();

		Mockito.doThrow(
			new TimeoutException()
		).when(
			shell
		).doExecute(
			Mockito.argThat(
				executionRequest -> hasCommand(executionRequest, command))
		);

		try {
			_jenkinsMaster.executeBashCommand(command, _MILLIS_TIMEOUT);

			Assert.fail();
		}
		catch (RuntimeException runtimeException) {
			Throwable throwable = runtimeException.getCause();

			Assert.assertTrue(
				String.valueOf(throwable),
				throwable instanceof TimeoutException);
		}
	}

	@Test
	public void testExecuteBashCommandTimeout() throws Exception {
		Shell shell = mockShell();

		String command = "cat " + RandomTestUtil.randomString();

		setShellCommandOutput(command, shell, RandomTestUtil.randomString());

		_jenkinsMaster.executeBashCommand(command, _MILLIS_TIMEOUT);

		Shell.ExecutionRequest executionRequest = _getExecutionRequest(shell);

		Assert.assertEquals(_MILLIS_TIMEOUT, executionRequest.getTimeout());

		String sshCommand = _getSSHCommand(executionRequest);

		Assert.assertTrue(
			sshCommand, sshCommand.contains("-o ConnectTimeout=10 "));
	}

	@Test
	public void testExecuteBashCommandTimeoutBelowTwoSeconds()
		throws Exception {

		Shell shell = mockShell();

		String command = "cat " + RandomTestUtil.randomString();

		setShellCommandOutput(command, shell, RandomTestUtil.randomString());

		_jenkinsMaster.executeBashCommand(
			command, _MILLIS_TIMEOUT_BELOW_TWO_SECONDS);

		Shell.ExecutionRequest executionRequest = _getExecutionRequest(shell);

		Assert.assertEquals(
			_MILLIS_TIMEOUT_BELOW_TWO_SECONDS, executionRequest.getTimeout());

		String sshCommand = _getSSHCommand(executionRequest);

		Assert.assertFalse(sshCommand, sshCommand.contains("ConnectTimeout"));

		Assert.assertTrue(
			sshCommand, sshCommand.contains("-o NumberOfPasswordPrompts=0"));
	}

	@Test
	public void testExecuteBashCommandTimeoutNotPositive() throws Exception {
		Shell shell = mockShell();

		String command = "cat " + RandomTestUtil.randomString();

		setShellCommandOutput(command, shell, RandomTestUtil.randomString());

		for (long timeout : new long[] {0, -1, Long.MIN_VALUE}) {
			try {
				_jenkinsMaster.executeBashCommand(command, timeout);

				Assert.fail(String.valueOf(timeout));
			}
			catch (IllegalArgumentException illegalArgumentException) {
				String message = illegalArgumentException.getMessage();

				Assert.assertTrue(
					message, message.contains("Invalid timeout: " + timeout));
			}
		}

		Mockito.verify(
			shell, Mockito.never()
		).doExecute(
			Mockito.any(Shell.ExecutionRequest.class)
		);
	}

	@Test
	public void testFetchQueueItem() throws Exception {
		mockURLReaders();

		String executableURL =
			"https://" + RandomTestUtil.randomString() + "/job/" +
				RandomTestUtil.randomString() + "/1/";

		_testFetchQueueItem(
			false, executableURL,
			new JSONObject(
			).put(
				"cancelled", false
			).put(
				"executable",
				new JSONObject(
				).put(
					"url", executableURL
				)
			));

		_testFetchQueueItem(
			false, null,
			new JSONObject(
			).put(
				"why", RandomTestUtil.randomString()
			));
		_testFetchQueueItem(
			true, executableURL,
			new JSONObject(
			).put(
				"cancelled", true
			).put(
				"executable",
				new JSONObject(
				).put(
					"url", executableURL
				)
			));
	}

	@Test
	public void testFetchQueueItemFailure() throws Exception {
		mockURLReaders();

		long queueId = _getQueueId();

		String queueItemAPIURL = _getQueueItemAPIURL(queueId);

		IOException ioException1 = new IOException(
			RandomTestUtil.randomString());

		setURLReaderException(ioException1, queueItemAPIURL);

		IOException ioException2 = Assert.assertThrows(
			IOException.class, () -> _jenkinsMaster.fetchQueueItem(queueId));

		Assert.assertEquals(
			ioException1.getMessage(), ioException2.getMessage());

		Assert.assertNull(_jenkinsMaster.getQueueItem(queueId));
	}

	@Test
	public void testFetchQueueItemNotFound() throws Exception {
		mockURLReaders();

		long queueId = _getQueueId();

		String queueItemAPIURL = _getQueueItemAPIURL(queueId);

		setURLReaderOutput("", queueItemAPIURL);

		Assert.assertNull(_jenkinsMaster.fetchQueueItem(queueId));

		queueId = _getQueueId();

		queueItemAPIURL = _getQueueItemAPIURL(queueId);

		setURLReaderOutput(
			new JSONObject(
			).put(
				"why", RandomTestUtil.randomString()
			).toString(),
			queueItemAPIURL);

		Assert.assertNull(_jenkinsMaster.fetchQueueItem(queueId));

		queueId = _getQueueId();

		queueItemAPIURL = _getQueueItemAPIURL(queueId);

		setURLReaderException(
			new FileNotFoundException(queueItemAPIURL), queueItemAPIURL);

		Assert.assertNull(_jenkinsMaster.fetchQueueItem(queueId));
	}

	@Test
	public void testGetAvailableSlavesCount() {
		int availableSlavesCount = _jenkinsMaster.getAvailableSlavesCount(null);

		JenkinsMaster.maxRecentBatchAge = -1;

		String label = RandomTestUtil.randomString();

		_jenkinsMaster.addRecentBatch(7, label);

		Map<String, Map<Long, Integer>> labelBatchSizes =
			JenkinsMasterTestUtil.getLabelBatchSizes(_jenkinsMaster);

		Map<Long, Integer> batchSizes = labelBatchSizes.get(label);

		Assert.assertEquals(batchSizes.toString(), 1, batchSizes.size());

		String otherLabel = RandomTestUtil.randomString();

		_jenkinsMaster.getAvailableSlavesCount(otherLabel);

		Assert.assertTrue(batchSizes.isEmpty());

		Assert.assertEquals(
			availableSlavesCount, _jenkinsMaster.getAvailableSlavesCount(null));
	}

	@Test
	public void testGetInstance() {
		_testGetInstance("jenkins.local.url");
		_testGetInstance("jenkins.remote.url");
	}

	@Test
	public void testGetQueueItem() throws Exception {
		mockURLReaders();

		String executableURL =
			"https://" + RandomTestUtil.randomString() + "/job/" +
				RandomTestUtil.randomString() + "/1/";

		setURLReaderOutput(
			new JSONObject(
			).put(
				"cancelled", true
			).put(
				"executable",
				new JSONObject(
				).put(
					"url", executableURL
				)
			).put(
				"id", 7800
			).toString(),
			JenkinsResultsParserUtil.combine(
				"http://test-9-1/queue/item/7800/api/json?tree=actions%5B",
				"parameters%5Bname%2Cvalue%5D%5D%2Ccancelled%2C",
				"executable%5Burl%5D%2Cid%2CinQueueSince%2C",
				"task%5Bname%2Curl%5D%2Curl%2Cwhy"));

		JenkinsMaster.QueueItem queueItem = _jenkinsMaster.getQueueItem(7800);

		Assert.assertEquals(7800, queueItem.getId());
		Assert.assertEquals(executableURL, queueItem.getExecutableURL());

		Assert.assertTrue(queueItem.isCancelled());
	}

	@Test
	public void testGetQueueItemNotFound() throws Exception {
		mockURLReaders();

		String queueItemAPIURL = "http://test-9-1/queue/item/7800/api/json";

		setURLReaderException(
			new FileNotFoundException(queueItemAPIURL), queueItemAPIURL);

		ByteArrayOutputStream byteArrayOutputStream =
			new ByteArrayOutputStream();
		PrintStream printStream = System.out;

		System.setOut(new PrintStream(byteArrayOutputStream, true));

		try {
			Assert.assertNull(_jenkinsMaster.getQueueItem(7800));
		}
		finally {
			System.setOut(printStream);
		}

		Assert.assertEquals("", byteArrayOutputStream.toString());
	}

	@Test
	public void testGetQueueItems() throws Exception {
		mockURLReaders();

		_setQueueItemIds(_getQueueId(), _getQueueId());

		List<JenkinsMaster.QueueItem> queueItems =
			_jenkinsMaster.getQueueItems();

		Assert.assertEquals(queueItems.toString(), 2, queueItems.size());

		queueItems.clear();

		List<JenkinsMaster.QueueItem> cachedQueueItems =
			_jenkinsMaster.getQueueItems();

		Assert.assertEquals(
			cachedQueueItems.toString(), 2, cachedQueueItems.size());

		_setQueueItemIds(_getQueueId());

		List<JenkinsMaster.QueueItem> refreshedQueueItems =
			_jenkinsMaster.getQueueItems();

		Assert.assertEquals(
			cachedQueueItems.toString(), 2, cachedQueueItems.size());
		Assert.assertEquals(
			refreshedQueueItems.toString(), 1, refreshedQueueItems.size());
	}

	@Test
	public void testGetQueueItemsFailure() throws Exception {
		mockURLReaders();

		ReflectionTestUtil.setFieldValue(
			_jenkinsMaster, "_queueUpdateTime", null);

		setURLReaderException(
			new IOException(RandomTestUtil.randomString()),
			"http://test-9-1/queue/api/json");

		Assert.assertThrows(
			RuntimeException.class, _jenkinsMaster::getQueueItems);
	}

	@Test
	public void testGetRemoteURL() {
		JenkinsMaster jenkinsMaster = JenkinsMasterTestUtil.getJenkinsMaster(
			RandomTestUtil.randomString(), "https://test-9-1.liferay.com/",
			RandomTestUtil.randomString());

		Assert.assertEquals(
			"https://test-9-1.liferay.com/", jenkinsMaster.getRemoteURL());
	}

	@Test
	public void testGetRunningBuilds() {
		JenkinsMaster jenkinsMaster = JenkinsMasterTestUtil.getJenkinsMaster(
			"test-9-2", "http://test-9-2");

		jenkinsMaster.update(false);

		List<JenkinsMaster.RunningBuild> runningBuilds =
			jenkinsMaster.getRunningBuilds();

		Assert.assertEquals(runningBuilds.toString(), 3, runningBuilds.size());

		Assert.assertEquals(7, jenkinsMaster.getMaxRunningBuildsCount());

		List<String> buildURLs = jenkinsMaster.getBuildURLs();

		Assert.assertFalse(
			buildURLs.toString(), buildURLs.contains(_BUILD_URL_FLYWEIGHT));
		Assert.assertEquals(buildURLs.toString(), 2, buildURLs.size());

		JenkinsMaster.RunningBuild flyweightRunningBuild = _getRunningBuild(
			_BUILD_URL_FLYWEIGHT, runningBuilds);

		Assert.assertEquals(
			"Built-In Node", flyweightRunningBuild.getJenkinsSlaveName());
		Assert.assertFalse(flyweightRunningBuild.isLikelyStuck());
		Assert.assertFalse(
			flyweightRunningBuild.isJenkinsSlaveOfflineUnexpectedly());

		JenkinsMaster.RunningBuild likelyStuckRunningBuild = _getRunningBuild(
			_BUILD_URL_LIKELY_STUCK, runningBuilds);

		Assert.assertTrue(likelyStuckRunningBuild.isLikelyStuck());
		Assert.assertFalse(
			likelyStuckRunningBuild.isJenkinsSlaveOfflineUnexpectedly());
		Assert.assertEquals(
			_LIKELY_STUCK_ESTIMATED_DURATION,
			likelyStuckRunningBuild.getEstimatedDuration());

		JenkinsMaster.RunningBuild offlineRunningBuild = _getRunningBuild(
			_BUILD_URL_OFFLINE_NODE, runningBuilds);

		Assert.assertTrue(
			offlineRunningBuild.isJenkinsSlaveOfflineUnexpectedly());
		Assert.assertTrue(offlineRunningBuild.isJenkinsSlaveBeingRemoved());
	}

	@Test
	public void testGetURL() {
		_testGetURL("http://release-1/1", "http://release-1/1/");
		_testGetURL("http://test-9-1", "http://test-9-1");
		_testGetURL("http://test-9-1", "http://test-9-1/");
	}

	@Test
	public void testGetURLBuildProperties() throws Exception {
		Map<String, String> localURLs = _getMasterURLs("jenkins.local.url");

		for (Map.Entry<String, String> entry : localURLs.entrySet()) {
			String value = entry.getValue();

			JenkinsMaster jenkinsMaster =
				JenkinsMasterTestUtil.getJenkinsMaster(entry.getKey(), value);

			Assert.assertEquals(
				value.replaceFirst("/$", ""), jenkinsMaster.getURL());
		}
	}

	@Test
	public void testIsBlocked() throws Exception {
		_setQueueAPIJSONObject(
			_newQueueItemJSONObject("hudson.model.Queue$BlockedItem"),
			_newQueueItemJSONObject("hudson.model.Queue$BuildableItem"),
			_newQueueItemJSONObject("hudson.model.Queue$LeftItem"),
			_newQueueItemJSONObject("hudson.model.Queue$WaitingItem"),
			_newQueueItemJSONObject(null));

		List<JenkinsMaster.QueueItem> queueItems =
			_jenkinsMaster.readQueueItems(1, 1, 7000);

		JenkinsMaster.QueueItem blockedQueueItem = queueItems.get(0);

		Assert.assertTrue(blockedQueueItem.isBlocked());

		Assert.assertEquals(queueItems.toString(), 5, queueItems.size());

		for (JenkinsMaster.QueueItem queueItem : queueItems.subList(1, 5)) {
			Assert.assertFalse(queueItem.isBlocked());
		}
	}

	@Test
	public void testIsWhitelisted() {
		Properties properties = new Properties();

		properties.setProperty(
			"jenkins.load.balancer.group[test-9]", "test-9-1..3");
		properties.setProperty(
			"jenkins.load.balancer.whitelist",
			"${jenkins.load.balancer.group[test-9]},test-8-1");

		_setMasterURLs(properties, "test-8-1");
		_setMasterURLs(properties, "test-9-0");
		_setMasterURLs(properties, "test-9-1");
		_setMasterURLs(properties, "test-9-3");
		_setMasterURLs(properties, "test-9-4");

		JenkinsResultsParserUtil.setBuildProperties(properties);

		JenkinsMasterTestUtil.resetCaches();

		_testIsWhitelisted(false, "test-9-0");
		_testIsWhitelisted(false, "test-9-4");
		_testIsWhitelisted(true, "test-8-1");
		_testIsWhitelisted(true, "test-9-1");
		_testIsWhitelisted(true, "test-9-3");
	}

	@Test
	public void testReadQueueItems() throws Exception {
		_setQueueAPIJSONObject();

		List<JenkinsMaster.QueueItem> queueItems =
			_jenkinsMaster.readQueueItems(1, 1, 7000);

		Assert.assertTrue(queueItems.isEmpty());

		JSONObject queueItemJSONObject = _newQueueItemJSONObject(
			"hudson.model.Queue$BuildableItem");

		_setQueueAPIJSONObject(queueItemJSONObject);

		queueItems = _jenkinsMaster.readQueueItems(1, 1, 7000);

		verifyURLReaderRead(false, 2, 1, 7000);

		JenkinsMaster.QueueItem queueItem = queueItems.get(0);

		Assert.assertEquals(
			queueItemJSONObject.getLong("id"), queueItem.getId());
		Assert.assertEquals(
			queueItemJSONObject.getLong("inQueueSince"),
			queueItem.getInQueueSince());
		Assert.assertSame(_jenkinsMaster, queueItem.getJenkinsMaster());

		Assert.assertEquals(queueItems.toString(), 1, queueItems.size());

		JSONObject taskJSONObject = queueItemJSONObject.getJSONObject("task");

		Assert.assertEquals(
			taskJSONObject.getString("name"), queueItem.getTaskName());
		Assert.assertEquals(
			taskJSONObject.getString("url"), queueItem.getTaskURL());

		Assert.assertEquals(
			"http://test-9-1/" + queueItemJSONObject.getString("url"),
			queueItem.getURL());
		Assert.assertEquals(
			queueItemJSONObject.getString("why"), queueItem.getWhy());

		Assert.assertNull(
			ReflectionTestUtil.getFieldValue(
				_jenkinsMaster, "_queueUpdateTime"));
	}

	@Test
	public void testReadQueueItemsFailure() throws Exception {
		setURLReaderException(
			new IOException(RandomTestUtil.randomString()),
			"http://test-9-1/queue/api/json");

		Assert.assertThrows(
			IOException.class, () -> _jenkinsMaster.readQueueItems(1, 1, 7000));

		setURLReaderOutput("{}", "http://test-9-1/queue/api/json");

		Assert.assertThrows(
			JSONException.class,
			() -> _jenkinsMaster.readQueueItems(1, 1, 7000));
	}

	@Test
	public void testReadRunningBuilds() throws Exception {
		String agentBuildURL =
			"http://test-9-3/job/" + RandomTestUtil.randomString() + "/1/";
		String agentFullDisplayName = RandomTestUtil.randomString();
		String agentJenkinsSlaveName = RandomTestUtil.randomString();
		long agentTimestamp = _getTimestamp();
		String flyweightBuildURL =
			"http://test-9-3/job/" + RandomTestUtil.randomString() + "/2/";
		String flyweightFullDisplayName = RandomTestUtil.randomString();
		long flyweightTimestamp = _getTimestamp();

		_setUpMaster(
			String.valueOf(
				JenkinsMasterTestUtil.getComputerAPIJSONObject(
					RandomTestUtil.randomInt(),
					JenkinsMasterTestUtil.getBuiltInComputerJSONObject(
						JenkinsMasterTestUtil.getExecutorJSONObject(
							flyweightBuildURL, RandomTestUtil.randomLong(),
							flyweightFullDisplayName, false,
							flyweightTimestamp)),
					JenkinsMasterTestUtil.getComputerJSONObject(
						agentJenkinsSlaveName,
						JenkinsMasterTestUtil.getExecutorJSONObject(
							agentBuildURL, RandomTestUtil.randomLong(),
							agentFullDisplayName, false, agentTimestamp)))),
			"test-9-3");

		JenkinsMaster jenkinsMaster = JenkinsMasterTestUtil.getJenkinsMaster(
			"test-9-3", "http://test-9-3");

		List<JenkinsMaster.RunningBuild> runningBuilds =
			jenkinsMaster.readRunningBuilds(1, 1, 7000);

		verifyURLReaderRead(false, 1, 7000);

		Assert.assertEquals(runningBuilds.toString(), 2, runningBuilds.size());

		long currentTimeMillis =
			JenkinsResultsParserUtil.getCurrentTimeMillis();

		JenkinsMaster.RunningBuild agentRunningBuild = _getRunningBuild(
			agentBuildURL, runningBuilds);

		Assert.assertEquals(
			currentTimeMillis - agentTimestamp,
			agentRunningBuild.getDuration(currentTimeMillis));
		Assert.assertEquals(
			agentFullDisplayName, agentRunningBuild.getFullDisplayName());
		Assert.assertSame(jenkinsMaster, agentRunningBuild.getJenkinsMaster());
		Assert.assertEquals(
			agentJenkinsSlaveName, agentRunningBuild.getJenkinsSlaveName());

		JenkinsMaster.RunningBuild flyweightRunningBuild = _getRunningBuild(
			flyweightBuildURL, runningBuilds);

		Assert.assertEquals(
			currentTimeMillis - flyweightTimestamp,
			flyweightRunningBuild.getDuration(currentTimeMillis));
		Assert.assertEquals(
			flyweightFullDisplayName,
			flyweightRunningBuild.getFullDisplayName());
		Assert.assertSame(
			jenkinsMaster, flyweightRunningBuild.getJenkinsMaster());
		Assert.assertEquals(
			"Built-In Node", flyweightRunningBuild.getJenkinsSlaveName());

		Assert.assertEquals(0, jenkinsMaster.getMaxRunningBuildsCount());

		List<JenkinsMaster.RunningBuild> cachedRunningBuilds =
			jenkinsMaster.getRunningBuilds();

		Assert.assertTrue(
			cachedRunningBuilds.toString(), cachedRunningBuilds.isEmpty());

		Assert.assertEquals(
			-1L,
			(long)ReflectionTestUtil.getFieldValue(
				jenkinsMaster, "_updateTimestamp"));
	}

	@Test
	public void testReadRunningBuildsFailure() throws Exception {
		setURLReaderException(
			new IOException(RandomTestUtil.randomString()),
			"http://test-9-1/computer/api/json");

		Assert.assertThrows(
			IOException.class,
			() -> _jenkinsMaster.readRunningBuilds(1, 1, 7000));

		setURLReaderOutput("{}", "http://test-9-1/computer/api/json");

		Assert.assertThrows(
			JSONException.class,
			() -> _jenkinsMaster.readRunningBuilds(1, 1, 7000));
	}

	@Test
	public void testUpdate() {
		_jenkinsMaster.update();

		int availableSlavesCount = _jenkinsMaster.getAvailableSlavesCount(null);

		_jenkinsMaster.addRecentBatch(5, null);

		Assert.assertEquals(
			availableSlavesCount - 5,
			_jenkinsMaster.getAvailableSlavesCount(null));

		ReflectionTestUtil.setFieldValue(
			_jenkinsMaster, "_updateTimestamp", -1L);

		_jenkinsMaster.update();

		Assert.assertEquals(
			availableSlavesCount - 5,
			_jenkinsMaster.getAvailableSlavesCount(null));

		Map<String, Map<Long, Integer>> labelBatchSizes =
			JenkinsMasterTestUtil.getLabelBatchSizes(_jenkinsMaster);

		Assert.assertFalse(labelBatchSizes.isEmpty());
	}

	@Test
	public void testUpdateFullAfterMinimal() {
		JenkinsMaster jenkinsMaster = JenkinsMasterTestUtil.getJenkinsMaster(
			"test-9-2", "http://test-9-2");

		jenkinsMaster.update(true);

		List<JenkinsMaster.RunningBuild> runningBuilds =
			jenkinsMaster.getRunningBuilds();

		Assert.assertTrue(runningBuilds.toString(), runningBuilds.isEmpty());

		jenkinsMaster.update(false);

		runningBuilds = jenkinsMaster.getRunningBuilds();

		Assert.assertEquals(runningBuilds.toString(), 3, runningBuilds.size());

		Assert.assertEquals(7, jenkinsMaster.getMaxRunningBuildsCount());

		jenkinsMaster.update(true);

		runningBuilds = jenkinsMaster.getRunningBuilds();

		Assert.assertEquals(runningBuilds.toString(), 3, runningBuilds.size());
	}

	private Shell.ExecutionRequest _getExecutionRequest(Shell shell)
		throws Exception {

		ArgumentCaptor<Shell.ExecutionRequest> argumentCaptor =
			ArgumentCaptor.forClass(Shell.ExecutionRequest.class);

		Mockito.verify(
			shell
		).doExecute(
			argumentCaptor.capture()
		);

		return argumentCaptor.getValue();
	}

	private Map<String, String> _getMasterURLs(String propertyNamePrefix)
		throws Exception {

		Map<String, String> masterURLs = new TreeMap<>();

		Properties properties = new Properties();

		properties.putAll(_getProperties("commands/build-aws.properties"));
		properties.putAll(_getProperties("commands/build-shared.properties"));

		for (String propertyName : properties.stringPropertyNames()) {
			if (!propertyName.startsWith(propertyNamePrefix + "[")) {
				continue;
			}

			masterURLs.put(
				propertyName.substring(
					propertyNamePrefix.length() + 1, propertyName.length() - 1),
				properties.getProperty(propertyName));
		}

		Assert.assertFalse(masterURLs.isEmpty());

		return masterURLs;
	}

	private Properties _getProperties(String filePath) throws Exception {
		Properties properties = new Properties();

		File file = new File(
			JenkinsResultsParserUtil.getJenkinsRepositoryDir(), filePath);

		Assume.assumeTrue(
			JenkinsResultsParserUtil.getCanonicalPath(file) + " does not exist",
			file.exists());

		properties.load(new StringReader(read(file)));

		return properties;
	}

	private long _getQueueId() {
		return Math.abs(RandomTestUtil.randomLong() % 1000000) + 1;
	}

	private String _getQueueItemAPIURL(long queueId) {
		return JenkinsResultsParserUtil.combine(
			"http://test-9-1/queue/item/", String.valueOf(queueId),
			"/api/json");
	}

	private JenkinsMaster.RunningBuild _getRunningBuild(
		String buildURL, List<JenkinsMaster.RunningBuild> runningBuilds) {

		for (JenkinsMaster.RunningBuild runningBuild : runningBuilds) {
			String runningBuildURL = runningBuild.getURL();

			if (runningBuildURL.equals(buildURL)) {
				return runningBuild;
			}
		}

		throw new AssertionError(
			JenkinsResultsParserUtil.combine(
				"Unable to find ", buildURL, " in ",
				String.valueOf(runningBuilds)));
	}

	private JSONObject _getRunningBuildsComputerAPIJSONObject() {
		return JenkinsMasterTestUtil.getComputerAPIJSONObject(
			7,
			JenkinsMasterTestUtil.getBuiltInComputerJSONObject(
				JenkinsMasterTestUtil.getExecutorJSONObject(
					_BUILD_URL_FLYWEIGHT, RandomTestUtil.randomLong(),
					RandomTestUtil.randomString(), false,
					RandomTestUtil.randomLong())),
			JenkinsMasterTestUtil.getComputerJSONObject(
				"test-9-2-1",
				JenkinsMasterTestUtil.getExecutorJSONObject(
					_BUILD_URL_LIKELY_STUCK, _LIKELY_STUCK_ESTIMATED_DURATION,
					RandomTestUtil.randomString(), true,
					RandomTestUtil.randomLong())),
			JenkinsMasterTestUtil.getOfflineComputerJSONObject(
				"test-9-2-2", "Node is being removed",
				RandomTestUtil.randomLong(), false,
				JenkinsMasterTestUtil.getExecutorJSONObject(
					_BUILD_URL_OFFLINE_NODE, RandomTestUtil.randomLong(),
					RandomTestUtil.randomString(), false,
					RandomTestUtil.randomLong())));
	}

	private String _getSSHCommand(Shell.ExecutionRequest executionRequest) {
		return executionRequest.getCommands()[0];
	}

	private long _getTimestamp() {
		return JenkinsResultsParserUtil.getCurrentTimeMillis() -
			Math.abs(RandomTestUtil.randomInt());
	}

	private JSONObject _newQueueItemJSONObject(String className) {
		JSONObject queueItemJSONObject = new JSONObject(
		).put(
			"id", _getQueueId()
		).put(
			"inQueueSince", _getTimestamp()
		).put(
			"task",
			new JSONObject(
			).put(
				"name", RandomTestUtil.randomString()
			).put(
				"url", "http://test-9-1/job/" + RandomTestUtil.randomString()
			)
		).put(
			"url",
			JenkinsResultsParserUtil.combine(
				"queue/item/", String.valueOf(RandomTestUtil.randomInt()), "/")
		).put(
			"why", RandomTestUtil.randomString()
		);

		if (className != null) {
			queueItemJSONObject.put("_class", className);
		}

		return queueItemJSONObject;
	}

	private void _setMasterURLs(Properties properties, String masterName) {
		properties.setProperty(
			"jenkins.local.url[" + masterName + "]",
			RandomTestUtil.randomString());
		properties.setProperty(
			"jenkins.remote.url[" + masterName + "]",
			RandomTestUtil.randomString());
	}

	private void _setQueueAPIJSONObject(JSONObject... queueItemJSONObjects)
		throws Exception {

		setURLReaderOutput(
			new JSONObject(
			).put(
				"items", new JSONArray(queueItemJSONObjects)
			).toString(),
			"http://test-9-1/queue/api/json");
	}

	private void _setQueueItemIds(long... queueIds) throws Exception {
		JSONArray itemsJSONArray = new JSONArray();

		for (long queueId : queueIds) {
			itemsJSONArray.put(
				new JSONObject(
				).put(
					"id", queueId
				));
		}

		setURLReaderOutput(
			new JSONObject(
			).put(
				"items", itemsJSONArray
			).toString(),
			"http://test-9-1/queue/api/json");

		ReflectionTestUtil.setFieldValue(
			_jenkinsMaster, "_queueUpdateTime", null);
	}

	private void _setUpMaster(String computerAPIJSON, String masterName)
		throws Exception {

		String masterURL = "http://" + masterName;

		setURLReaderOutput(
			new JSONObject(
			).put(
				"items", new JSONArray()
			).toString(),
			masterURL + "/queue/api/json");
		setURLReaderOutput(
			new JSONObject(
			).put(
				"mode", "NORMAL"
			).toString(),
			masterURL + "/api/json?tree=mode");
		setURLReaderOutput(computerAPIJSON, masterURL + "/computer/api/json");
	}

	private void _testFetchQueueItem(
			boolean cancelled, String executableURL,
			JSONObject queueItemJSONObject)
		throws Exception {

		long queueId = _getQueueId();

		setURLReaderOutput(
			queueItemJSONObject.put(
				"id", queueId
			).toString(),
			_getQueueItemAPIURL(queueId));

		JenkinsMaster.QueueItem queueItem = _jenkinsMaster.fetchQueueItem(
			queueId);

		Assert.assertEquals(cancelled, queueItem.isCancelled());
		Assert.assertEquals(executableURL, queueItem.getExecutableURL());
		Assert.assertEquals(queueId, queueItem.getId());
	}

	private void _testGetInstance(String propertyName) {
		String masterName = RandomTestUtil.randomString();

		Properties properties = new Properties();

		properties.setProperty(
			propertyName + "[" + masterName + "]",
			RandomTestUtil.randomString());

		JenkinsResultsParserUtil.setBuildProperties(properties);

		JenkinsMasterTestUtil.resetCaches();

		RuntimeException runtimeException = Assert.assertThrows(
			RuntimeException.class,
			() -> JenkinsMaster.getInstance(masterName));

		Throwable throwable = runtimeException.getCause();

		Assert.assertEquals(masterName + " is unknown", throwable.getMessage());
	}

	private void _testGetURL(String expectedURL, String masterURL) {
		JenkinsMaster jenkinsMaster = JenkinsMasterTestUtil.getJenkinsMaster(
			RandomTestUtil.randomString(), masterURL);

		Assert.assertEquals(expectedURL, jenkinsMaster.getURL());

		String queueItemPath = JenkinsResultsParserUtil.combine(
			"queue/item/", String.valueOf(_getQueueId()), "/");

		JenkinsMaster.QueueItem queueItem = new JenkinsMaster.QueueItem(
			jenkinsMaster,
			new JSONObject(
			).put(
				"url", queueItemPath
			));

		Assert.assertEquals(
			JenkinsResultsParserUtil.combine(expectedURL, "/", queueItemPath),
			queueItem.getURL());

		queueItem = new JenkinsMaster.QueueItem(
			jenkinsMaster, new JSONObject());

		Assert.assertNull(queueItem.getURL());
	}

	private void _testIsWhitelisted(boolean expected, String masterName) {
		JenkinsMaster jenkinsMaster = JenkinsMaster.getInstance(masterName);

		Assert.assertEquals(
			masterName, expected, jenkinsMaster.isWhitelisted());
	}

	private static final String _BUILD_URL_FLYWEIGHT =
		"http://test-9-2/job/publish-testray-report/7/";

	private static final String _BUILD_URL_LIKELY_STUCK =
		"http://test-9-2/job/test-portal-acceptance-pullrequest(master)/1580/";

	private static final String _BUILD_URL_OFFLINE_NODE =
		"http://test-9-2/job/test-portal-release-downstream/22649/";

	private static final long _LIKELY_STUCK_ESTIMATED_DURATION =
		RandomTestUtil.randomLong();

	private static final long _MILLIS_TIMEOUT = 20000;

	private static final long _MILLIS_TIMEOUT_BELOW_TWO_SECONDS = 500;

	private JenkinsMaster _jenkinsMaster;

}