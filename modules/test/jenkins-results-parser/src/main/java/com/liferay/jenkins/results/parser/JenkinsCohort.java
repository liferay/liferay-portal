/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import com.liferay.jenkins.results.parser.aws.AWSFleetCloud;

import java.io.File;
import java.io.IOException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * @author Kenji Heigel
 */
public class JenkinsCohort {

	public static synchronized JenkinsCohort getInstance(String cohortName) {
		return _jenkinsCohorts.computeIfAbsent(cohortName, JenkinsCohort::new);
	}

	public Set<String> getASGPrimaryLabels() {
		Map<String, List<AWSFleetCloud>> awsFleetCloudsMap =
			_getAWSFleetCloudsMap();

		return awsFleetCloudsMap.keySet();
	}

	public List<JenkinsMaster> getAvailableJenkinsMasters() {
		List<JenkinsMaster> availableJenkinsMasters = new ArrayList<>();

		for (JenkinsMaster jenkinsMaster : getJenkinsMasters()) {
			if (jenkinsMaster.isBlacklisted() || !jenkinsMaster.isAvailable()) {
				continue;
			}

			availableJenkinsMasters.add(jenkinsMaster);
		}

		return availableJenkinsMasters;
	}

	public List<JenkinsMaster> getBlacklistedJenkinsMasters() {
		List<JenkinsMaster> blacklistedJenkinsMasters = new ArrayList<>();

		try {
			List<JenkinsMaster> jenkinsMasters =
				JenkinsResultsParserUtil.getJenkinsMasters(
					JenkinsResultsParserUtil.getBuildProperties(), getName(),
					true, JenkinsMaster.getSlavesPerHostDefault(),
					JenkinsMaster.getSlaveRAMMinimumDefault(), null);

			for (JenkinsMaster jenkinsMaster : jenkinsMasters) {
				if (!jenkinsMaster.isBlacklisted()) {
					continue;
				}

				blacklistedJenkinsMasters.add(jenkinsMaster);
			}
		}
		catch (IOException ioException) {
			throw new RuntimeException(ioException);
		}

		return blacklistedJenkinsMasters;
	}

	public int getIdleJenkinsSlavesCount() {
		int idleJenkinsSlavesCount = 0;

		if (_jenkinsCohortJobsMap.isEmpty()) {
			update();
		}

		for (JenkinsMaster jenkinsMaster : _jenkinsMastersMap.values()) {
			idleJenkinsSlavesCount += jenkinsMaster.getIdleJenkinsSlavesCount();
		}

		return idleJenkinsSlavesCount;
	}

	public List<JenkinsMaster> getJenkinsMasters() {
		synchronized (_jenkinsMastersMap) {
			if (!_jenkinsMastersMap.isEmpty()) {
				return new ArrayList<>(_jenkinsMastersMap.values());
			}

			try {
				List<JenkinsMaster> jenkinsMasters =
					JenkinsResultsParserUtil.getJenkinsMasters(
						JenkinsResultsParserUtil.getBuildProperties(),
						JenkinsMaster.getSlaveRAMMinimumDefault(),
						JenkinsMaster.getSlavesPerHostDefault(), getName());

				for (JenkinsMaster jenkinsMaster : jenkinsMasters) {
					_jenkinsMastersMap.put(
						jenkinsMaster.getName(), jenkinsMaster);
				}
			}
			catch (IOException ioException) {
				throw new RuntimeException(ioException);
			}

			return new ArrayList<>(_jenkinsMastersMap.values());
		}
	}

	public JenkinsMaster getMostAvailableJenkinsMaster(
		int invokedBatchSize, String jobName) {

		return getMostAvailableJenkinsMaster(null, invokedBatchSize, jobName);
	}

	public JenkinsMaster getMostAvailableJenkinsMaster(
		JenkinsMaster excludedJenkinsMaster, int invokedBatchSize,
		String jobName) {

		List<String> blacklist = new ArrayList<>(_jenkinsMastersBlacklist);

		if (excludedJenkinsMaster != null) {
			String excludedJenkinsMasterName = excludedJenkinsMaster.getName();

			if (!blacklist.contains(excludedJenkinsMasterName)) {
				blacklist.add(excludedJenkinsMasterName);

				List<JenkinsMaster> availableJenkinsMasters =
					_getAvailableJenkinsMasters(blacklist);

				if (availableJenkinsMasters.isEmpty()) {
					System.out.println(
						"Unable to exclude Jenkins master " +
							excludedJenkinsMasterName);

					blacklist.remove(excludedJenkinsMasterName);
				}
			}
		}

		String mostAvailableMasterURL =
			JenkinsResultsParserUtil.getMostAvailableMasterURL(
				"http://" + getName() + ".liferay.com",
				JenkinsResultsParserUtil.join(",", blacklist), invokedBatchSize,
				jobName);

		return JenkinsMaster.getInstance(
			mostAvailableMasterURL.replaceAll("http://(.+)", "$1"));
	}

	public String getName() {
		return _name;
	}

	public Set<String> getNetworkNames() {
		Set<String> networkNames = new HashSet<>();

		for (JenkinsMaster jenkinsMaster : getJenkinsMasters()) {
			networkNames.add(jenkinsMaster.getNetworkName());
		}

		return networkNames;
	}

	public int getOfflineJenkinsSlavesCount() {
		int offlineJenkinsSlavesCount = 0;

		if (_jenkinsCohortJobsMap.isEmpty()) {
			update();
		}

		for (JenkinsMaster jenkinsMaster : _jenkinsMastersMap.values()) {
			offlineJenkinsSlavesCount +=
				jenkinsMaster.getOfflineJenkinsSlavesCount();
		}

		return offlineJenkinsSlavesCount;
	}

	public int getOnlineJenkinsSlavesCount() {
		int onlineJenkinsSlavesCount = 0;

		if (_jenkinsCohortJobsMap.isEmpty()) {
			update();
		}

		for (JenkinsMaster jenkinsMaster : _jenkinsMastersMap.values()) {
			onlineJenkinsSlavesCount +=
				jenkinsMaster.getOnlineJenkinsSlavesCount();
		}

		return onlineJenkinsSlavesCount;
	}

	public int getQueuedBuildsCount() {
		int queuedBuildsCount = 0;

		if (_jenkinsCohortJobsMap.isEmpty()) {
			update();
		}

		for (JenkinsCohortJob jenkinsCohortJob :
				_jenkinsCohortJobsMap.values()) {

			queuedBuildsCount =
				queuedBuildsCount + jenkinsCohortJob.getQueuedBuildsCount();
		}

		return queuedBuildsCount;
	}

	public int getRunningBuildsCount() {
		int runningBuildsCount = 0;

		if (_jenkinsCohortJobsMap.isEmpty()) {
			update();
		}

		for (JenkinsCohortJob jenkinsCohortJob :
				_jenkinsCohortJobsMap.values()) {

			runningBuildsCount =
				runningBuildsCount + jenkinsCohortJob.getRunningBuildsCount();
		}

		return runningBuildsCount;
	}

	public int getStartedDownstreamBuildsCountAfter(Date date) {
		int buildsCount = 0;

		if (_jenkinsCohortJobsMap.isEmpty()) {
			update();
		}

		for (JenkinsMaster jenkinsMaster : _jenkinsMastersMap.values()) {
			if (jenkinsMaster.isBlacklisted() || !jenkinsMaster.isAvailable()) {
				continue;
			}

			buildsCount += jenkinsMaster.getStartedBuildsCountAfter(
				date, false);
		}

		return buildsCount;
	}

	public int getStartedTopLevelBuildsCountAfter(Date date) {
		int buildsCount = 0;

		if (_jenkinsCohortJobsMap.isEmpty()) {
			update();
		}

		for (JenkinsMaster jenkinsMaster : _jenkinsMastersMap.values()) {
			if (jenkinsMaster.isBlacklisted() || !jenkinsMaster.isAvailable()) {
				continue;
			}

			buildsCount += jenkinsMaster.getStartedBuildsCountAfter(date, true);
		}

		return buildsCount;
	}

	public void update() {
		synchronized (_jenkinsCohortJobsMap) {
			if (!_jenkinsCohortJobsMap.isEmpty()) {
				return;
			}

			List<Callable<Void>> callables = new ArrayList<>();
			final List<String> buildURLs = Collections.synchronizedList(
				new ArrayList<String>());
			final Map<String, JSONObject> queuedBuildURLs =
				Collections.synchronizedMap(new HashMap<String, JSONObject>());

			for (final JenkinsMaster jenkinsMaster : getJenkinsMasters()) {
				Callable<Void> callable = new Callable<Void>() {

					@Override
					public Void call() {
						jenkinsMaster.update(true);

						buildURLs.addAll(jenkinsMaster.getBuildURLs());
						queuedBuildURLs.putAll(
							jenkinsMaster.getQueuedBuildURLs());

						return null;
					}

				};

				callables.add(callable);
			}

			if (!_jenkinsMastersMap.isEmpty()) {
				ThreadPoolExecutor threadPoolExecutor =
					JenkinsResultsParserUtil.getNewThreadPoolExecutor(
						_jenkinsMastersMap.size(), true);

				ParallelExecutor<Void> parallelExecutor =
					new ParallelExecutor<>(
						callables, threadPoolExecutor, "update");

				try {
					parallelExecutor.execute();
				}
				catch (TimeoutException timeoutException) {
					throw new RuntimeException(timeoutException);
				}
			}

			for (String buildURL : buildURLs) {
				_loadBuildURL(buildURL);
			}

			for (Map.Entry<String, JSONObject> entry :
					queuedBuildURLs.entrySet()) {

				_loadQueuedBuildURL(entry);
			}
		}
	}

	public void writeDataJavaScriptFile(String filePath) throws IOException {
		if (_jenkinsCohortJobsMap.isEmpty()) {
			update();
		}

		StringBuilder sb = new StringBuilder();

		sb.append("var jenkinsDataGeneratedDate = new Date(");
		sb.append(JenkinsResultsParserUtil.getCurrentTimeMillis());
		sb.append(");\nvar nodeData = ");

		JSONArray nodeDataTableJSONArray = new JSONArray();

		nodeDataTableJSONArray.put(
			Arrays.asList(
				"Occupied Nodes", "Online Nodes", "Queued Builds",
				"Offline Nodes", "Idle Nodes"));

		nodeDataTableJSONArray.put(
			Arrays.asList(
				getRunningBuildsCount(), getOnlineJenkinsSlavesCount(),
				getQueuedBuildsCount(), getOfflineJenkinsSlavesCount(),
				getIdleJenkinsSlavesCount()));

		sb.append(nodeDataTableJSONArray.toString());

		sb.append(";\nvar buildLoadData = ");

		JSONArray buildLoadDataTableJSONArray = new JSONArray();

		buildLoadDataTableJSONArray.put(
			Arrays.asList(
				"Name", "Total Builds", "Current Builds", "Queued Builds",
				"Top Level Builds"));

		for (JenkinsCohortJob jenkinsCohortJob :
				_jenkinsCohortJobsMap.values()) {

			buildLoadDataTableJSONArray.put(
				Arrays.asList(
					jenkinsCohortJob.getJobName(),
					_createJSONArray(
						jenkinsCohortJob.getTotalBuildsCount(),
						_formatBuildsCountText(
							jenkinsCohortJob.getTotalBuildsCount(),
							jenkinsCohortJob.getTotalBuildPercentage())),
					_createJSONArray(
						jenkinsCohortJob.getRunningBuildsCount(),
						_formatBuildsCountText(
							jenkinsCohortJob.getRunningBuildsCount(),
							jenkinsCohortJob.getRunningBuildPercentage())),
					_createJSONArray(
						jenkinsCohortJob.getQueuedBuildsCount(),
						_formatBuildsCountText(
							jenkinsCohortJob.getQueuedBuildsCount(),
							jenkinsCohortJob.getQueuedBuildPercentage())),
					jenkinsCohortJob.getTopLevelBuildsCount()));
		}

		sb.append(buildLoadDataTableJSONArray.toString());

		sb.append(";\nvar pullRequestData = ");

		JSONArray pullRequestDataTableJSONArray = new JSONArray();

		pullRequestDataTableJSONArray.put(
			Arrays.asList(
				"Pull Request URL", "Sender Username", "Branch Name",
				"Test Suite", "Status", "Queued Duration", "Duration"));

		for (JenkinsCohortJob jenkinsCohortJob :
				_jenkinsCohortJobsMap.values()) {

			String jobName = jenkinsCohortJob.getJobName();

			if (!jobName.contains("test-portal-acceptance-pullrequest")) {
				continue;
			}

			for (String buildURL : jenkinsCohortJob.getTopLevelBuildURLs()) {
				JSONObject jsonObject = JenkinsAPIUtil.getAPIJSONObject(
					buildURL);

				long queuedDuration = 0;

				JSONArray actionsJSONArray = jsonObject.getJSONArray("actions");

				for (int i = 0; i < actionsJSONArray.length(); i++) {
					Object actions = actionsJSONArray.get(i);

					if (actions == JSONObject.NULL) {
						continue;
					}

					JSONObject actionJSONObject =
						actionsJSONArray.getJSONObject(i);

					if (!actionJSONObject.has("_class")) {
						continue;
					}

					String clazz = actionJSONObject.getString("_class");

					if (clazz.equals(
							"jenkins.metrics.impl.TimeInQueueAction")) {

						queuedDuration = actionJSONObject.getLong(
							"buildableDurationMillis");

						break;
					}
				}

				long duration =
					JenkinsResultsParserUtil.getCurrentTimeMillis() -
						jsonObject.getLong("timestamp");

				pullRequestDataTableJSONArray.put(
					_createpullRequestDataTableRow(
						buildURL, JenkinsAPIUtil.getBuildParameters(jsonObject),
						queuedDuration, duration));
			}

			Map<String, JSONObject> queuedTopLevelBuildsJsonMap =
				jenkinsCohortJob.getQueuedTopLevelBuildsJsonMap();

			for (JSONObject jsonObject : queuedTopLevelBuildsJsonMap.values()) {
				try {
					Map<String, String> buildParameters =
						JenkinsAPIUtil.getBuildParameters(jsonObject);

					JSONObject taskJSONObject = jsonObject.getJSONObject(
						"task");

					String jobURL = taskJSONObject.getString("url");

					long queueDuration =
						JenkinsResultsParserUtil.getCurrentTimeMillis() -
							jsonObject.optLong("inQueueSince");

					pullRequestDataTableJSONArray.put(
						_createpullRequestDataTableRow(
							jobURL, buildParameters, queueDuration, 0));
				}
				catch (JSONException jsonException) {
					System.out.println(jsonObject.toString());

					throw new RuntimeException(jsonException);
				}
			}
		}

		sb.append(pullRequestDataTableJSONArray.toString());

		sb.append(";");

		JenkinsResultsParserUtil.write(filePath, sb.toString());
	}

	public void writeNodeDataJSONFile(String filePath) throws IOException {
		File file = new File(filePath);

		JSONObject jsonObject = new JSONObject();

		if (file.exists()) {
			String fileContent = JenkinsResultsParserUtil.read(file);

			jsonObject = new JSONObject(fileContent);
		}

		long currentTimestamp = System.currentTimeMillis();

		JSONArray timestampsJSONArray = jsonObject.optJSONArray(
			"timestamps", new JSONArray());

		int timestampsCount = timestampsJSONArray.length();

		long previousTimestamp = currentTimestamp;

		if (timestampsCount > 0) {
			previousTimestamp = timestampsJSONArray.getLong(
				timestampsJSONArray.length() - 1);
		}

		Date previousDate = new Date(previousTimestamp);

		_addNodeData(
			jsonObject, timestampsCount, "downstream_started_builds",
			getStartedDownstreamBuildsCountAfter(previousDate));

		_addNodeData(
			jsonObject, timestampsCount, "idle_nodes",
			getIdleJenkinsSlavesCount());
		_addNodeData(
			jsonObject, timestampsCount, "occupied_nodes",
			getRunningBuildsCount());
		_addNodeData(
			jsonObject, timestampsCount, "offline_nodes",
			getOfflineJenkinsSlavesCount());
		_addNodeData(
			jsonObject, timestampsCount, "online_nodes",
			getOnlineJenkinsSlavesCount());
		_addNodeData(
			jsonObject, timestampsCount, "queued_builds",
			getQueuedBuildsCount());
		_addNodeData(
			jsonObject, timestampsCount, "timestamps", currentTimestamp);
		_addNodeData(
			jsonObject, timestampsCount, "top_level_started_builds",
			getStartedTopLevelBuildsCountAfter(previousDate));

		if (JenkinsResultsParserUtil.isCloudCINode()) {
			jsonObject.put("asg_primary_labels", getASGPrimaryLabels());

			Map<String, List<AWSFleetCloud>> awsFleetCloudsMap =
				_getAWSFleetCloudsMap();

			for (Map.Entry<String, List<AWSFleetCloud>> awsFleetCloudsEntry :
					awsFleetCloudsMap.entrySet()) {

				String asgPrimaryLabel = awsFleetCloudsEntry.getKey();

				long idleNodes = 0L;
				long occupiedNodes = 0L;
				long offlineNodes = 0L;
				long queuedBuilds = 0L;

				for (AWSFleetCloud awsFleetCloud :
						awsFleetCloudsEntry.getValue()) {

					idleNodes += awsFleetCloud.getIdleNodes();
					occupiedNodes += awsFleetCloud.getOccupiedNodes();
					offlineNodes += awsFleetCloud.getOfflineNodes();
					queuedBuilds += awsFleetCloud.getQueuedBuilds();
				}

				_addNodeData(
					jsonObject, timestampsCount,
					"idle_nodes__" + asgPrimaryLabel, idleNodes);
				_addNodeData(
					jsonObject, timestampsCount,
					"occupied_nodes__" + asgPrimaryLabel, occupiedNodes);
				_addNodeData(
					jsonObject, timestampsCount,
					"offline_nodes__" + asgPrimaryLabel, offlineNodes);
				_addNodeData(
					jsonObject, timestampsCount,
					"queued_builds__" + asgPrimaryLabel, queuedBuilds);
			}
		}

		JenkinsResultsParserUtil.write(filePath, jsonObject.toString());
	}

	protected JenkinsCohort(String name) {
		_name = name;
	}

	private void _addNodeData(
		JSONObject jsonObject, int recordsCount, String key, long value) {

		JSONArray jsonArray = jsonObject.optJSONArray(key, new JSONArray());

		while (jsonArray.length() < recordsCount) {
			jsonArray.put(0);
		}

		jsonArray.put(value);

		jsonObject.put(key, jsonArray);
	}

	private JSONArray _createJSONArray(Object... items) {
		JSONArray jsonArray = new JSONArray();

		for (Object item : items) {
			jsonArray.put(item);
		}

		return jsonArray;
	}

	private List<Object> _createpullRequestDataTableRow(
		String buildURL, Map<String, String> buildParameters,
		long queueDuration, long duration) {

		String gitHubReceiverUsername = buildParameters.get(
			"GITHUB_RECEIVER_USERNAME");

		String gitHubUpstreamBranchName = buildParameters.get(
			"GITHUB_UPSTREAM_BRANCH_NAME");

		if (gitHubUpstreamBranchName == null) {
			gitHubUpstreamBranchName = "master";
		}

		String repositoryName =
			JenkinsResultsParserUtil.getPortalRepositoryName(
				gitHubUpstreamBranchName);

		String gitHubPullRequestNumber = buildParameters.get(
			"GITHUB_PULL_REQUEST_NUMBER");

		String gitHubSenderUsername = buildParameters.get(
			"GITHUB_SENDER_USERNAME");

		String ciTestSuite = buildParameters.get("CI_TEST_SUITE");

		Matcher matcher = _buildNumberPattern.matcher(buildURL);

		String status = "Queued";

		if (matcher.find()) {
			status = "Running";
		}

		return Arrays.asList(
			_createJSONArray(
				JenkinsResultsParserUtil.combine(
					repositoryName, "/", gitHubReceiverUsername, "#",
					gitHubPullRequestNumber),
				PullRequest.getURL(
					gitHubReceiverUsername, repositoryName,
					gitHubPullRequestNumber)),
			gitHubSenderUsername, gitHubUpstreamBranchName, ciTestSuite,
			_createJSONArray(status, buildURL),
			_createJSONArray(
				queueDuration,
				JenkinsResultsParserUtil.toDurationString(queueDuration)),
			_createJSONArray(
				duration, JenkinsResultsParserUtil.toDurationString(duration)));
	}

	private String _formatBuildsCountText(
		int buildsCount, String buildPercentage) {

		return buildsCount + " (" + buildPercentage + ")";
	}

	private synchronized Map<String, List<AWSFleetCloud>>
		_getAWSFleetCloudsMap() {

		if (!JenkinsResultsParserUtil.isCloudCINode()) {
			_awsFleetCloudsMap = new HashMap<>();

			return _awsFleetCloudsMap;
		}

		_awsFleetCloudsMap = new TreeMap<>();

		for (JenkinsMaster jenkinsMaster : getJenkinsMasters()) {
			for (AWSFleetCloud awsFleetCloud :
					jenkinsMaster.getAWSFleetClouds()) {

				String primaryLabel = awsFleetCloud.getPrimaryLabel();

				List<AWSFleetCloud> awsFleetClouds =
					_awsFleetCloudsMap.getOrDefault(
						primaryLabel, new ArrayList<>());

				awsFleetClouds.add(awsFleetCloud);

				_awsFleetCloudsMap.put(primaryLabel, awsFleetClouds);
			}
		}

		return _awsFleetCloudsMap;
	}

	private List<JenkinsMaster> _getAvailableJenkinsMasters(
		List<String> blacklist) {

		Properties buildProperties = null;

		try {
			buildProperties = JenkinsResultsParserUtil.getBuildProperties(
				false);
		}
		catch (IOException ioException) {
			throw new RuntimeException(
				"Unable to get build properties", ioException);
		}

		return LoadBalancerUtil.getAvailableJenkinsMasters(
			JenkinsResultsParserUtil.join(",", blacklist),
			LoadBalancerUtil.getMasterPrefix(
				"http://" + getName() + ".liferay.com"),
			buildProperties, true);
	}

	private void _loadBuildURL(String buildURL) {
		Matcher jobNameMatcher = _jobNamePattern.matcher(buildURL);

		jobNameMatcher.find();

		String jobName = jobNameMatcher.group(1);

		String downstreamJobName = null;

		if (jobName.contains("-batch")) {
			downstreamJobName = jobName;

			jobName = jobName.replace("-batch", "");
		}

		if (jobName.contains("-downstream")) {
			downstreamJobName = jobName;

			jobName = jobName.replace("-downstream", "");
		}

		JenkinsCohortJob jenkinsCohortJob =
			_jenkinsCohortJobsMap.computeIfAbsent(
				jobName, JenkinsCohortJob::new);

		if (downstreamJobName == null) {
			jenkinsCohortJob.addTopLevelBuildURL(buildURL);
		}
		else {
			jenkinsCohortJob.addOtherBuildURL(buildURL);
		}
	}

	private void _loadQueuedBuildURL(
		Map.Entry<String, JSONObject> queuedBuildURL) {

		JSONObject jsonObject = queuedBuildURL.getValue();

		if (jsonObject.has("task")) {
			JSONObject taskJSONObject = jsonObject.getJSONObject("task");

			if (taskJSONObject.has("url")) {
				Matcher jobNameMatcher = _jobNamePattern.matcher(
					taskJSONObject.getString("url"));

				jobNameMatcher.find();

				String jobName = jobNameMatcher.group(1);

				String downstreamJobName = null;

				if (jobName.contains("-batch")) {
					downstreamJobName = jobName;

					jobName = jobName.replace("-batch", "");
				}

				if (jobName.contains("-downstream")) {
					downstreamJobName = jobName;

					jobName = jobName.replace("-downstream", "");
				}

				JenkinsCohortJob jenkinsCohortJob =
					_jenkinsCohortJobsMap.computeIfAbsent(
						jobName, JenkinsCohortJob::new);

				if (downstreamJobName == null) {
					jenkinsCohortJob.addQueuedTopLevelBuildJsonMapEntry(
						queuedBuildURL);
				}
				else {
					jenkinsCohortJob.addQueuedOtherBuildJsonMapEntry(
						queuedBuildURL);
				}
			}
		}
	}

	private static final Pattern _buildNumberPattern = Pattern.compile(
		".*\\/([0-9]+)");
	private static final Map<String, JenkinsCohort> _jenkinsCohorts =
		new HashMap<>();
	private static final List<String> _jenkinsMastersBlacklist =
		new ArrayList<>();
	private static final Pattern _jobNamePattern = Pattern.compile(
		"https?:.*job\\/(.*?)\\/");

	static {
		try {
			String jenkinsMastersBlacklist =
				JenkinsResultsParserUtil.getBuildProperty(
					"jenkins.load.balancer.blacklist");

			if (!JenkinsResultsParserUtil.isNullOrEmpty(
					jenkinsMastersBlacklist)) {

				Collections.addAll(
					_jenkinsMastersBlacklist,
					jenkinsMastersBlacklist.split(","));
			}
		}
		catch (IOException ioException) {
			throw new RuntimeException(ioException);
		}
	}

	private Map<String, List<AWSFleetCloud>> _awsFleetCloudsMap;
	private final Map<String, JenkinsCohortJob> _jenkinsCohortJobsMap =
		new HashMap<>();
	private final Map<String, JenkinsMaster> _jenkinsMastersMap =
		new TreeMap<>();
	private final String _name;

	private class JenkinsCohortJob {

		public JenkinsCohortJob(String jenkinsCohortJobName) {
			_jenkinsCohortJobName = jenkinsCohortJobName;
		}

		public void addOtherBuildURL(String buildURL) {
			_otherBuildURLs.add(buildURL);
		}

		public void addQueuedOtherBuildJsonMapEntry(
			Map.Entry<String, JSONObject> queuedBuildsJsonMapEntry) {

			_queuedOtherBuildsJsonMap.put(
				queuedBuildsJsonMapEntry.getKey(),
				queuedBuildsJsonMapEntry.getValue());
		}

		public void addQueuedTopLevelBuildJsonMapEntry(
			Map.Entry<String, JSONObject> queuedTopLevelBuildMapEntry) {

			_queuedTopLevelBuildsJsonMap.put(
				queuedTopLevelBuildMapEntry.getKey(),
				queuedTopLevelBuildMapEntry.getValue());
		}

		public void addTopLevelBuildURL(String topLevelBuildURL) {
			_topLevelBuildURLs.add(topLevelBuildURL);
		}

		public String getJobName() {
			return _jenkinsCohortJobName;
		}

		public String getQueuedBuildPercentage() {
			return CISystemStatusReportUtil.getPercentage(
				getQueuedBuildsCount(),
				JenkinsCohort.this.getQueuedBuildsCount());
		}

		public int getQueuedBuildsCount() {
			return _queuedTopLevelBuildsJsonMap.size() +
				_queuedOtherBuildsJsonMap.size();
		}

		public Map<String, JSONObject> getQueuedTopLevelBuildsJsonMap() {
			return _queuedTopLevelBuildsJsonMap;
		}

		public String getRunningBuildPercentage() {
			return CISystemStatusReportUtil.getPercentage(
				getRunningBuildsCount(),
				JenkinsCohort.this.getRunningBuildsCount());
		}

		public int getRunningBuildsCount() {
			return _topLevelBuildURLs.size() + _otherBuildURLs.size();
		}

		public List<String> getTopLevelBuildURLs() {
			return _topLevelBuildURLs;
		}

		public int getTopLevelBuildsCount() {
			return _topLevelBuildURLs.size() +
				_queuedTopLevelBuildsJsonMap.size();
		}

		public String getTotalBuildPercentage() {
			return CISystemStatusReportUtil.getPercentage(
				getTotalBuildsCount(),
				JenkinsCohort.this.getRunningBuildsCount() +
					JenkinsCohort.this.getQueuedBuildsCount());
		}

		public int getTotalBuildsCount() {
			return getQueuedBuildsCount() + getRunningBuildsCount();
		}

		private final String _jenkinsCohortJobName;
		private final List<String> _otherBuildURLs = new ArrayList<>();
		private final Map<String, JSONObject> _queuedOtherBuildsJsonMap =
			new HashMap<>();
		private final Map<String, JSONObject> _queuedTopLevelBuildsJsonMap =
			new HashMap<>();
		private final List<String> _topLevelBuildURLs = new ArrayList<>();

	}

}