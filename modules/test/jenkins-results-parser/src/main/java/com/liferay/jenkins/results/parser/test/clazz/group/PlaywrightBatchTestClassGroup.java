/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser.test.clazz.group;

import com.liferay.jenkins.results.parser.AntException;
import com.liferay.jenkins.results.parser.AntUtil;
import com.liferay.jenkins.results.parser.Environment;
import com.liferay.jenkins.results.parser.JenkinsResultsParserUtil;
import com.liferay.jenkins.results.parser.NotificationUtil;
import com.liferay.jenkins.results.parser.PortalGitWorkingDirectory;
import com.liferay.jenkins.results.parser.PortalTestClassJob;
import com.liferay.jenkins.results.parser.Retryable;
import com.liferay.jenkins.results.parser.job.property.JobProperty;
import com.liferay.jenkins.results.parser.test.batch.PlaywrightTestBatch;
import com.liferay.jenkins.results.parser.test.batch.PlaywrightTestSelector;
import com.liferay.jenkins.results.parser.test.clazz.PlaywrightJUnitTestClass;
import com.liferay.jenkins.results.parser.test.clazz.PlaywrightTestClassMethod;
import com.liferay.jenkins.results.parser.test.clazz.TestClass;
import com.liferay.jenkins.results.parser.test.clazz.TestClassFactory;
import com.liferay.jenkins.results.parser.test.clazz.TestClassMethod;

import java.io.File;
import java.io.IOException;

import java.text.SimpleDateFormat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.commons.lang3.StringUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * @author Kenji Heigel
 */
public class PlaywrightBatchTestClassGroup extends BatchTestClassGroup {

	public void addDefaultProjectJobProperty(String batchName) {
		if (isRootCauseAnalysis()) {
			String portalBatchTestSelector = Environment.get(
				"PORTAL_BATCH_TEST_SELECTOR");

			if (JenkinsResultsParserUtil.isNullOrEmpty(
					portalBatchTestSelector)) {

				portalBatchTestSelector = getBuildStartProperty(
					"PORTAL_BATCH_TEST_SELECTOR");
			}

			Matcher matcher = _playwrightFileNamePattern.matcher(
				portalBatchTestSelector);

			if (matcher.matches()) {
				String projectName = matcher.group("projectName");

				_addProjectNames(projectName.replaceAll("/", "."));
			}
			else {
				_addProjectNames(portalBatchTestSelector);
			}

			return;
		}

		List<JobProperty> jobProperties = new ArrayList<>();

		JobProperty playwrightProjectsIncludesJobProperty =
			_getPlaywrightProjectsIncludesJobProperty();

		if (playwrightProjectsIncludesJobProperty == null) {
			_projectNames.addAll(_getDefaultProjectNames());
		}
		else {
			_addProjectNames(playwrightProjectsIncludesJobProperty.getValue());

			jobProperties.add(playwrightProjectsIncludesJobProperty);
		}

		JobProperty playwrightProjectsExcludesJobProperty = getJobProperty(
			"playwright.projects.excludes", testSuiteName, batchName);

		String playwrightProjectsExcludesJobPropertyValue =
			playwrightProjectsExcludesJobProperty.getValue();

		if (!JenkinsResultsParserUtil.isNullOrEmpty(
				playwrightProjectsExcludesJobPropertyValue)) {

			removeProjectNames(playwrightProjectsExcludesJobPropertyValue);

			jobProperties.add(playwrightProjectsExcludesJobProperty);
		}

		recordJobProperties(jobProperties);
	}

	public void writeTestCSVReportFile() throws Exception {
		CSVReport csvReport = new CSVReport(
			new CSVReport.Row(
				"File Name", "Test Name", "Ignored", "File Path"));

		for (PlaywrightJUnitTestClass playwrightJUnitTestClass :
				TestClassFactory.getPlaywrightTestClasses()) {

			File testClassFile = playwrightJUnitTestClass.getTestClassFile();

			String testClassFileRelativePath =
				JenkinsResultsParserUtil.getPathRelativeTo(
					testClassFile,
					portalGitWorkingDirectory.getWorkingDirectory());

			List<TestClassMethod> testClassMethods =
				playwrightJUnitTestClass.getTestClassMethods();

			for (TestClassMethod testClassMethod : testClassMethods) {
				CSVReport.Row csvReportRow = new CSVReport.Row();

				csvReportRow.add(testClassFile.getName());
				csvReportRow.add(testClassMethod.getName());

				if (testClassMethod.isIgnored()) {
					csvReportRow.add("TRUE");
				}
				else {
					csvReportRow.add("");
				}

				csvReportRow.add(testClassFileRelativePath);

				csvReport.addRow(csvReportRow);
			}
		}

		SimpleDateFormat simpleDateFormat = new SimpleDateFormat("MM-dd-yyyy");

		File csvReportFile = new File(
			JenkinsResultsParserUtil.combine(
				"Report_playwright_", simpleDateFormat.format(new Date()),
				".csv"));

		try {
			JenkinsResultsParserUtil.write(csvReportFile, csvReport.toString());
		}
		catch (IOException ioException) {
			throw new RuntimeException(ioException);
		}
	}

	protected PlaywrightBatchTestClassGroup(
		JSONObject jsonObject, PortalTestClassJob portalTestClassJob) {

		super(jsonObject, portalTestClassJob);
	}

	protected PlaywrightBatchTestClassGroup(
		String batchName, PlaywrightTestBatch playwrightTestBatch,
		PortalTestClassJob portalTestClassJob) {

		super(batchName, portalTestClassJob);

		PlaywrightTestSelector playwrightTestSelector =
			playwrightTestBatch.getTestSelector();

		Set<JobProperty> playwrightJobProperties =
			playwrightTestSelector.getPlaywrightJobProperties();

		playwrightJobProperties.removeAll(Collections.singleton(null));

		for (JobProperty jobProperty : playwrightJobProperties) {
			_addProjectNames(jobProperty.getValue());
		}

		JobProperty excludesJobProperty =
			playwrightTestSelector.getPlaywrightExcludesJobProperty();

		if (excludesJobProperty != null) {
			removeProjectNames(excludesJobProperty.getValue());

			playwrightJobProperties.add(excludesJobProperty);
		}

		recordJobProperties(new ArrayList<>(playwrightJobProperties));

		setTestClasses();
	}

	protected PlaywrightBatchTestClassGroup(
		String batchName, PortalTestClassJob portalTestClassJob) {

		super(batchName, portalTestClassJob);

		if (ignore()) {
			return;
		}

		if (testRelevantChanges) {
			List<JobProperty> relevantPlaywrightJobProperties =
				getRelevantPlaywrightJobProperties();

			if (!relevantPlaywrightJobProperties.isEmpty()) {
				recordJobProperties(relevantPlaywrightJobProperties);
			}
		}
		else {
			addDefaultProjectJobProperty(batchName);
		}

		setTestClasses();
	}

	protected int getAxisCount(List<TestClass> testClasses) {
		long totalDuration = 0L;

		for (TestClass testClass : testClasses) {
			totalDuration += testClass.getAverageDuration();
		}

		if (totalDuration == 0L) {
			long targetAxisClassSize = 20;

			JobProperty targetAxisClassSizeJobProperty = getJobProperty(
				"test.batch.target.axis.class.size");

			String targetAxisClassSizeValue =
				targetAxisClassSizeJobProperty.getValue();

			if (targetAxisClassSizeValue != null) {
				targetAxisClassSize = Long.parseLong(targetAxisClassSizeValue);
			}

			long axisCount = 1;

			axisCount += Math.floorDiv(testClasses.size(), targetAxisClassSize);

			return Math.toIntExact(axisCount);
		}

		JobProperty targetAxisDurationJobProperty = getJobProperty(
			"test.batch.target.axis.duration");

		String targetAxisDurationValue =
			targetAxisDurationJobProperty.getValue();

		if (!JenkinsResultsParserUtil.isInteger(targetAxisDurationValue)) {
			return getAxisCount();
		}

		recordJobProperty(targetAxisDurationJobProperty);

		long targetAxisDuration = Long.parseLong(targetAxisDurationValue);

		JobProperty performanceModifierJobProperty = getJobProperty(
			"test.batch.performance.modifier");

		String performanceModifier = performanceModifierJobProperty.getValue();

		if (JenkinsResultsParserUtil.isDouble(performanceModifier)) {
			targetAxisDuration = Math.round(
				targetAxisDuration * Double.parseDouble(performanceModifier));

			recordJobProperty(performanceModifierJobProperty);
		}

		long axisCount = Math.floorDiv(totalDuration, targetAxisDuration) + 1;

		return Math.toIntExact(axisCount);
	}

	protected File getPlaywrightBaseDir() {
		return new File(
			portalGitWorkingDirectory.getWorkingDirectory(),
			"modules/test/playwright");
	}

	protected List<JobProperty> getRelevantPlaywrightJobProperties() {
		Set<JobProperty> playwrightJobProperties = new HashSet<>();

		for (File modifiedFile :
				portalGitWorkingDirectory.getModifiedFilesList(false)) {

			List<JobProperty> playwrightTestProjectJobProperties =
				getJobProperties(
					modifiedFile, "playwright.test.project",
					JobProperty.Type.MODULE_TEST_DIR, null);

			playwrightTestProjectJobProperties.addAll(
				getJobProperties(
					modifiedFile, "playwright.projects.includes",
					JobProperty.Type.MODULE_TEST_DIR, null));

			for (JobProperty playwrightTestProjectJobProperty :
					playwrightTestProjectJobProperties) {

				if (playwrightTestProjectJobProperty.getValue() == null) {
					continue;
				}

				_addProjectNames(playwrightTestProjectJobProperty.getValue());

				playwrightJobProperties.add(playwrightTestProjectJobProperty);
			}

			List<JobProperty> playwrightExcludeProjectJobProperties =
				getJobProperties(
					modifiedFile, "playwright.projects.excludes",
					JobProperty.Type.MODULE_TEST_DIR, null);

			for (JobProperty playwrightExcludeProjectJobProperty :
					playwrightExcludeProjectJobProperties) {

				if (playwrightExcludeProjectJobProperty.getValue() == null) {
					continue;
				}

				removeProjectNames(
					playwrightExcludeProjectJobProperty.getValue());

				playwrightJobProperties.add(
					playwrightExcludeProjectJobProperty);
			}
		}

		playwrightJobProperties.removeAll(Collections.singleton(null));

		return new ArrayList<>(playwrightJobProperties);
	}

	protected void removeProjectNames(String projectNamesString) {
		for (String projectName : StringUtils.split(projectNamesString, ", ")) {
			_projectNames.remove(projectName);
		}
	}

	protected void setTestClasses() {
		long start = System.currentTimeMillis();

		Map<File, List<String>> projectNamesMap = new LinkedHashMap<>();

		for (String projectName : _projectNames) {
			List<String> projectNames = projectNamesMap.computeIfAbsent(
				_getPlaywrightBaseDir(projectName),
				playwrightBaseDir -> new ArrayList<>());

			projectNames.add(projectName);
		}

		for (Map.Entry<File, List<String>> entry : projectNamesMap.entrySet()) {
			_setTestClasses(entry.getKey(), entry.getValue());
		}

		List<TestClass> testClasses = getTestClasses();

		long duration = System.currentTimeMillis() - start;

		System.out.println(
			JenkinsResultsParserUtil.combine(
				"[", getBatchName(), "] ", "Found ",
				String.valueOf(testClasses.size()),
				" Playwright test classes in ",
				JenkinsResultsParserUtil.toDurationString(duration)));
	}

	private void _addProjectNames(String projectNamesString) {
		Collections.addAll(
			_projectNames, StringUtils.split(projectNamesString, ", "));
	}

	private String _callGradleCommand(
		File baseDir, String command, Map<String, String> environmentVariables,
		long timeout) {

		try {
			Process process = _executeGradleCommand(
				baseDir, command, environmentVariables, timeout);

			return JenkinsResultsParserUtil.readInputStream(
				process.getInputStream());
		}
		catch (IOException ioException) {
			throw new RuntimeException(ioException);
		}
	}

	private String _callNPMCommand(File baseDir, String npmCommand) {
		StringBuilder sb = new StringBuilder();

		if (JenkinsResultsParserUtil.isCINode()) {
			sb.append("export CI=true\n");
		}

		sb.append("export PATH=");

		String npmHome = _getPortalProperty("npm.home");

		if (!JenkinsResultsParserUtil.isNullOrEmpty(npmHome)) {
			sb.append(npmHome);
			sb.append(":");
		}

		String nodeHome = _getPortalProperty("node.home");

		if (!JenkinsResultsParserUtil.isNullOrEmpty(nodeHome)) {
			sb.append(nodeHome);
			sb.append("/bin:");
		}

		sb.append("${PATH}\n");

		sb.append(npmCommand);

		File npmScriptFile = new File(baseDir, "npm_script.sh");

		try {
			JenkinsResultsParserUtil.write(npmScriptFile, sb.toString());

			Process process = JenkinsResultsParserUtil.executeBashCommands(
				true, baseDir, 1000 * 60 * 10, sb.toString());

			return JenkinsResultsParserUtil.readInputStream(
				process.getInputStream());
		}
		catch (IOException | TimeoutException exception) {
			throw new RuntimeException(exception);
		}
		finally {
			JenkinsResultsParserUtil.delete(npmScriptFile);
		}
	}

	private Process _executeGradleCommand(
		File baseDir, String command, Map<String, String> environmentVariables,
		long timeout) {

		StringBuilder sb = new StringBuilder();

		if (JenkinsResultsParserUtil.isCINode()) {
			sb.append("export CI=true\n");
		}

		sb.append("export npm_config_fetch_retries=5\n");
		sb.append("export npm_config_fetch_retry_maxtimeout=120000\n");
		sb.append("export npm_config_fetch_retry_mintimeout=20000\n");
		sb.append("export npm_config_package_lock=false\n");

		if (environmentVariables != null) {
			for (Map.Entry<String, String> entry :
					environmentVariables.entrySet()) {

				sb.append("export ");
				sb.append(entry.getKey());
				sb.append("=");
				sb.append(entry.getValue());
				sb.append("\n");
			}
		}

		sb.append(
			JenkinsResultsParserUtil.getCanonicalPath(
				_getGradlewFile(baseDir)));

		sb.append(" ");
		sb.append(command);

		try {
			return JenkinsResultsParserUtil.executeBashCommands(
				true, baseDir, timeout, sb.toString());
		}
		catch (IOException | TimeoutException exception) {
			throw new RuntimeException(exception);
		}
	}

	private File _getConfigFile(String projectName) throws IOException {
		if (_configFiles == null) {
			_configFiles = new HashMap<>();

			for (File configFile :
					JenkinsResultsParserUtil.findFiles(
						new File(getPlaywrightBaseDir(), "tests"),
						"config\\.ts")) {

				Matcher matcher = _configProjectNamePattern.matcher(
					JenkinsResultsParserUtil.read(configFile));

				while (matcher.find()) {
					_configFiles.put(matcher.group("projectName"), configFile);
				}
			}
		}

		return _configFiles.get(projectName);
	}

	private List<String> _getDatabaseTypes(File dir) {
		Properties testProperties = JenkinsResultsParserUtil.getProperties(
			new File(dir, "test.properties"));

		String[] databaseTypes = StringUtils.split(
			JenkinsResultsParserUtil.getProperty(
				testProperties, "database.types"),
			", ");

		if (databaseTypes == null) {
			return Collections.emptyList();
		}

		return Arrays.asList(databaseTypes);
	}

	private List<String> _getDatabaseTypes(String projectName)
		throws IOException {

		File workspaceDir = _getWorkspaceDir(
			_getPlaywrightBaseDir(projectName));

		if (workspaceDir != null) {
			return _getWorkspaceDatabaseTypes(workspaceDir);
		}

		File configFile = _getConfigFile(projectName);

		if (configFile == null) {
			return Collections.emptyList();
		}

		List<String> databaseTypes = _getDatabaseTypes(
			configFile.getParentFile());

		if (!databaseTypes.isEmpty()) {
			return databaseTypes;
		}

		Matcher matcher = _configTestDirPattern.matcher(
			JenkinsResultsParserUtil.read(configFile));

		if (!matcher.find()) {
			return Collections.emptyList();
		}

		return _getDatabaseTypes(
			new File(getPlaywrightBaseDir(), matcher.group("testDir")));
	}

	private List<String> _getDefaultProjectNames() {
		String playwrightProjectName = Environment.get(
			"PLAYWRIGHT_PROJECT_NAME");

		if (!JenkinsResultsParserUtil.isNullOrEmpty(playwrightProjectName)) {
			return Arrays.asList(
				StringUtils.split(playwrightProjectName, ", "));
		}

		List<String> projectNames = new ArrayList<>();

		JSONObject playwrightJSONObject = _loadPlaywrightJSONObject(
			getPlaywrightBaseDir());

		JSONObject configJSONObject = playwrightJSONObject.getJSONObject(
			"config");

		JSONArray projectsJSONArray = configJSONObject.optJSONArray("projects");

		for (int i = 0; i < projectsJSONArray.length(); i++) {
			JSONObject projectJSONObject = projectsJSONArray.getJSONObject(i);

			projectNames.add(projectJSONObject.optString("name"));
		}

		return projectNames;
	}

	private File _getGradlewFile(File playwrightBaseDir) {
		File workspaceDir = _getWorkspaceDir(playwrightBaseDir);

		if (workspaceDir != null) {
			return new File(workspaceDir, "gradlew");
		}

		return new File(
			portalGitWorkingDirectory.getWorkingDirectory(), "gradlew");
	}

	private File _getModulesDir() {
		PortalTestClassJob portalTestClassJob = (PortalTestClassJob)getJob();

		PortalGitWorkingDirectory portalGitWorkingDirectory =
			portalTestClassJob.getPortalGitWorkingDirectory();

		return new File(
			portalGitWorkingDirectory.getWorkingDirectory(), "modules");
	}

	private File _getPlaywrightBaseDir(String projectName) {
		File playwrightConfigFile = new File(
			portalGitWorkingDirectory.getWorkingDirectory(),
			JenkinsResultsParserUtil.combine(
				"workspaces/", projectName,
				"/playwright-liferay/playwright.config.ts"));

		if (playwrightConfigFile.exists()) {
			return playwrightConfigFile.getParentFile();
		}

		return getPlaywrightBaseDir();
	}

	private JSONObject _getPlaywrightJSONObject(
		String playwrightArgs, File playwrightBaseDir) {

		File playwrightReportFile = null;

		try {
			playwrightReportFile = File.createTempFile(
				"playwright.report.", ".json");

			Map<String, String> environmentVariables = new HashMap<>();

			environmentVariables.put(
				"PLAYWRIGHT_JSON_OUTPUT_NAME",
				JenkinsResultsParserUtil.getCanonicalPath(
					playwrightReportFile));

			Process process = _executeGradleCommand(
				playwrightBaseDir,
				JenkinsResultsParserUtil.combine(
					"runPlaywright -Pplaywright.args=\"", playwrightArgs, "\""),
				environmentVariables, 1000 * 60 * 30);

			String result = JenkinsResultsParserUtil.read(playwrightReportFile);

			try {
				return new JSONObject(result.trim());
			}
			catch (JSONException jsonException) {
				String standardError = JenkinsResultsParserUtil.readInputStream(
					process.getErrorStream());
				String standardOut = JenkinsResultsParserUtil.readInputStream(
					process.getInputStream());

				throw new RuntimeException(
					JenkinsResultsParserUtil.combine(
						"Playwright test listing \"", playwrightArgs,
						"\" did not write a JSON report (exit code ",
						String.valueOf(process.exitValue()),
						")\nStandard output:\n",
						StringUtils.right(standardOut, 5000),
						"\nStandard error:\n",
						StringUtils.right(standardError, 5000)),
					jsonException);
			}
		}
		catch (IOException ioException) {
			throw new RuntimeException(ioException);
		}
		finally {
			if (playwrightReportFile != null) {
				JenkinsResultsParserUtil.delete(playwrightReportFile);
			}
		}
	}

	private JobProperty _getPlaywrightProjectsIncludesJobProperty() {
		JobProperty playwrightProjectsIncludesJobProperty = getJobProperty(
			"playwright.test.project", testSuiteName, batchName);

		String playwrightProjectsIncludesJobPropertyValue =
			playwrightProjectsIncludesJobProperty.getValue();

		if (!JenkinsResultsParserUtil.isNullOrEmpty(
				playwrightProjectsIncludesJobPropertyValue)) {

			return playwrightProjectsIncludesJobProperty;
		}

		playwrightProjectsIncludesJobProperty = getJobProperty(
			"playwright.projects.includes", testSuiteName, batchName);

		playwrightProjectsIncludesJobPropertyValue =
			playwrightProjectsIncludesJobProperty.getValue();

		if (!JenkinsResultsParserUtil.isNullOrEmpty(
				playwrightProjectsIncludesJobPropertyValue)) {

			return playwrightProjectsIncludesJobProperty;
		}

		return null;
	}

	private String _getPlaywrightVersion(File playwrightBaseDir) {
		File packageJSONFile = new File(playwrightBaseDir, "package.json");

		String playwrightVersion = _getPlaywrightVersion(
			"devDependencies", packageJSONFile);

		if (playwrightVersion == null) {
			playwrightVersion = _getPlaywrightVersion(
				"dependencies", packageJSONFile);
		}

		File workspaceDir = _getWorkspaceDir(playwrightBaseDir);

		if (workspaceDir == null) {
			return playwrightVersion;
		}

		String liferayOverridesPlaywrightVersion = _getPlaywrightVersion(
			"liferayOverrides",
			new File(workspaceDir, "playwright-custom/package.json"));

		if (liferayOverridesPlaywrightVersion != null) {
			return liferayOverridesPlaywrightVersion;
		}

		return playwrightVersion;
	}

	private String _getPlaywrightVersion(String key, File packageJSONFile) {
		if (!packageJSONFile.exists()) {
			return null;
		}

		try {
			JSONObject packageJSONObject = new JSONObject(
				JenkinsResultsParserUtil.read(packageJSONFile));

			JSONObject dependenciesJSONObject = packageJSONObject.optJSONObject(
				key);

			if (dependenciesJSONObject == null) {
				return null;
			}

			String playwrightVersion = dependenciesJSONObject.optString(
				"@playwright/test");

			if (JenkinsResultsParserUtil.isNullOrEmpty(playwrightVersion)) {
				return null;
			}

			return playwrightVersion;
		}
		catch (IOException | JSONException exception) {
			exception.printStackTrace();

			return null;
		}
	}

	private String _getPortalProperty(String propertyName) {
		File workingDirectory = JenkinsResultsParserUtil.getCanonicalFile(
			portalGitWorkingDirectory.getWorkingDirectory());

		Properties portalProperties = JenkinsResultsParserUtil.getProperties(
			new File(workingDirectory, "build.properties"),
			new File(workingDirectory, "app.server.properties"),
			new File(workingDirectory, "release.properties"),
			new File(workingDirectory, "test.properties"));

		portalProperties.setProperty(
			"project.dir", workingDirectory.toString());

		return JenkinsResultsParserUtil.getProperty(
			portalProperties, propertyName);
	}

	private List<TestClass> _getTestClasses(
		String projectName, File rootDir,
		Map<String, Map<File, TestClass>> testClassesMaps) {

		if (isRootCauseAnalysis()) {
			String portalBatchTestSelector = Environment.get(
				"PORTAL_BATCH_TEST_SELECTOR");

			if (JenkinsResultsParserUtil.isNullOrEmpty(
					portalBatchTestSelector)) {

				portalBatchTestSelector = getBuildStartProperty(
					"PORTAL_BATCH_TEST_SELECTOR");
			}

			Matcher matcher = _playwrightFileNamePattern.matcher(
				portalBatchTestSelector);

			if (matcher.matches()) {
				Map<File, TestClass> testClassesMap = testClassesMaps.get(
					projectName);

				if (testClassesMap != null) {
					File specFile = new File(
						rootDir, matcher.group("filePath"));

					TestClass testClass = testClassesMap.get(specFile);

					if (testClass != null) {
						return Collections.singletonList(testClass);
					}
				}

				return Collections.emptyList();
			}
		}

		Map<File, TestClass> testClassesMap = testClassesMaps.getOrDefault(
			projectName, Collections.emptyMap());

		return new ArrayList<>(testClassesMap.values());
	}

	private String _getTestDirPath(File playwrightBaseDir) {
		String playwrightBaseDirPath =
			JenkinsResultsParserUtil.getCanonicalPath(playwrightBaseDir);
		String portalDirPath = JenkinsResultsParserUtil.getCanonicalPath(
			portalGitWorkingDirectory.getWorkingDirectory());

		if (playwrightBaseDirPath.startsWith(portalDirPath + "/")) {
			return playwrightBaseDirPath.substring(portalDirPath.length() + 1);
		}

		return null;
	}

	private List<String> _getWorkspaceDatabaseTypes(File workspaceDir) {
		Properties portalEnvProperties = JenkinsResultsParserUtil.getProperties(
			new File(workspaceDir, "configs/local/portal-env.properties"));

		String jdbcDefaultURL = JenkinsResultsParserUtil.getProperty(
			portalEnvProperties, "jdbc.default.url");

		if (JenkinsResultsParserUtil.isNullOrEmpty(jdbcDefaultURL)) {
			return Collections.emptyList();
		}

		Matcher matcher = _jdbcURLPattern.matcher(jdbcDefaultURL);

		if (!matcher.find()) {
			return Collections.emptyList();
		}

		String databaseType = matcher.group("databaseType");

		if (Objects.equals(databaseType, "hsqldb")) {
			return Collections.singletonList("hypersonic");
		}

		return Collections.singletonList(databaseType);
	}

	private File _getWorkspaceDir(File playwrightBaseDir) {
		if ((playwrightBaseDir == null) ||
			!Objects.equals(
				playwrightBaseDir.getName(), "playwright-liferay")) {

			return null;
		}

		File workspaceDir = playwrightBaseDir.getParentFile();

		if (workspaceDir == null) {
			return null;
		}

		File workspacesDir = workspaceDir.getParentFile();

		if ((workspacesDir == null) ||
			!Objects.equals(workspacesDir.getName(), "workspaces")) {

			return null;
		}

		return workspaceDir;
	}

	private boolean _hasRunPlaywrightGradleTask(File playwrightBaseDir) {
		File buildGradleFile = new File(playwrightBaseDir, "build.gradle");

		if (!buildGradleFile.exists()) {
			return false;
		}

		try {
			String buildGradle = JenkinsResultsParserUtil.read(buildGradleFile);

			if (JenkinsResultsParserUtil.isNullOrEmpty(buildGradle)) {
				return false;
			}

			Matcher matcher = _runPlaywrightGradleTaskPattern.matcher(
				buildGradle);

			return matcher.find();
		}
		catch (IOException ioException) {
			ioException.printStackTrace();
		}

		return false;
	}

	private boolean _hasTestClassMethod(TestClass testClass, String testName) {
		for (TestClassMethod testClassMethod :
				testClass.getTestClassMethods()) {

			PlaywrightTestClassMethod playwrightTestClassMethod =
				(PlaywrightTestClassMethod)testClassMethod;

			if (Objects.equals(
					playwrightTestClassMethod.getTestName(), testName)) {

				return true;
			}
		}

		return false;
	}

	private boolean _isDatabaseTypeSupported(String projectName) {
		List<String> databaseTypes = null;

		try {
			databaseTypes = _getDatabaseTypes(projectName);
		}
		catch (IOException ioException) {
			throw new RuntimeException(ioException);
		}

		if (databaseTypes.isEmpty()) {
			return true;
		}

		Set<String> validDatabaseTypes = new HashSet<>();

		Properties testProperties =
			portalGitWorkingDirectory.getTestProperties();

		for (String propertyName : testProperties.stringPropertyNames()) {
			Matcher matcher = _databaseVersionPropertyNamePattern.matcher(
				propertyName);

			if (!matcher.matches()) {
				continue;
			}

			validDatabaseTypes.add(matcher.group("databaseType"));
		}

		boolean databaseTypeSupported = false;

		for (String databaseType : databaseTypes) {
			if (!validDatabaseTypes.contains(databaseType)) {
				throw new RuntimeException(
					JenkinsResultsParserUtil.combine(
						"Invalid database type \"", databaseType,
						"\" in Playwright project \"", projectName, "\""));
			}

			Pattern batchNameDatabaseTypePattern = Pattern.compile(
				JenkinsResultsParserUtil.combine(
					"-", databaseType, "\\d*(ai)?(?=[-_]|$)"));

			Matcher matcher = batchNameDatabaseTypePattern.matcher(
				getBatchName());

			if (!matcher.find()) {
				continue;
			}

			databaseTypeSupported = true;
		}

		return databaseTypeSupported;
	}

	private boolean _isPlaywrightInYarnWorkspace() throws IOException {
		File packageJSONFile = new File(_getModulesDir(), "package.json");

		if (!packageJSONFile.exists()) {
			return false;
		}

		String packageJSON = JenkinsResultsParserUtil.read(packageJSONFile);

		if (JenkinsResultsParserUtil.isNullOrEmpty(packageJSON)) {
			return false;
		}

		JSONObject packageJSONObject = new JSONObject(packageJSON);

		JSONObject workspacesJSONObject = packageJSONObject.optJSONObject(
			"workspaces");

		if (workspacesJSONObject == null) {
			return false;
		}

		JSONArray packagesJSONArray = workspacesJSONObject.optJSONArray(
			"packages");

		if (packagesJSONArray == null) {
			return false;
		}

		for (int i = 0; i < packagesJSONArray.length(); i++) {
			if (Objects.equals(
					packagesJSONArray.optString(i), "test/playwright")) {

				return true;
			}
		}

		return false;
	}

	private JSONObject _loadPlaywrightJSONObject(File playwrightBaseDir) {
		synchronized (_playwrightJSONObjects) {
			if (_playwrightBaseDirs.contains(playwrightBaseDir)) {
				RuntimeException runtimeException =
					_playwrightJSONObjectRuntimeExceptions.get(
						playwrightBaseDir);

				if (runtimeException != null) {
					throw runtimeException;
				}

				return _playwrightJSONObjects.get(playwrightBaseDir);
			}

			File workspaceDir = _getWorkspaceDir(playwrightBaseDir);

			if (workspaceDir == null) {
				try {
					AntUtil.callTarget(
						portalGitWorkingDirectory.getWorkingDirectory(),
						"build.xml", "setup-yarn");
				}
				catch (AntException antException) {
					RuntimeException runtimeException = new RuntimeException(
						"Unable to list Playwright tests because the " +
							"\"setup-yarn\" target failed",
						antException);

					_playwrightBaseDirs.add(playwrightBaseDir);
					_playwrightJSONObjectRuntimeExceptions.put(
						playwrightBaseDir, runtimeException);

					throw runtimeException;
				}
			}
			else if (!_hasRunPlaywrightGradleTask(playwrightBaseDir)) {
				RuntimeException runtimeException = new RuntimeException(
					JenkinsResultsParserUtil.combine(
						"Unable to list Playwright tests in ",
						JenkinsResultsParserUtil.getCanonicalPath(
							playwrightBaseDir),
						" because its \"build.gradle\" does not have a ",
						"\"runPlaywright\" task"));

				_playwrightBaseDirs.add(playwrightBaseDir);
				_playwrightJSONObjectRuntimeExceptions.put(
					playwrightBaseDir, runtimeException);

				throw runtimeException;
			}

			JSONObject playwrightJSONObject = null;

			String playwrightArgs = "test --list --reporter=json";

			if (_hasRunPlaywrightGradleTask(playwrightBaseDir)) {
				Retryable<JSONObject> retryable = new Retryable<JSONObject>(
					true, 2, 60, true) {

					@Override
					public JSONObject execute() {
						return _getPlaywrightJSONObject(
							playwrightArgs, playwrightBaseDir);
					}

				};

				try {
					playwrightJSONObject = retryable.executeWithRetries();
				}
				catch (RuntimeException runtimeException) {
					_sendNotification("Unable to parse Playwright JSON object");

					_playwrightBaseDirs.add(playwrightBaseDir);
					_playwrightJSONObjectRuntimeExceptions.put(
						playwrightBaseDir, runtimeException);

					throw runtimeException;
				}
			}
			else {
				try {
					if (!_isPlaywrightInYarnWorkspace()) {
						_callNPMCommand(playwrightBaseDir, "npm install");
					}

					String result = _callNPMCommand(
						playwrightBaseDir,
						"npm run playwright -- " + playwrightArgs);

					Matcher matcher = _npmCommandOutputPattern.matcher(result);

					if (!matcher.find()) {
						throw new RuntimeException(
							"Invalid NPM command output: " + result);
					}

					result = result.substring(matcher.start(1));

					result = result.replace(
						"Finished executing Bash commands.", "");

					playwrightJSONObject = new JSONObject(result.trim());
				}
				catch (Exception exception) {
					_sendNotification("Unable to parse Playwright JSON object");

					exception.printStackTrace();

					playwrightJSONObject = new JSONObject();
				}
			}

			_playwrightJSONObjects.put(playwrightBaseDir, playwrightJSONObject);

			JSONArray errorsJSONArray = playwrightJSONObject.optJSONArray(
				"errors");

			if ((errorsJSONArray != null) && (errorsJSONArray.length() > 0)) {
				StringBuilder sb = new StringBuilder();

				String message = "Errors found in Playwright tests";

				sb.append(message);

				sb.append("\n");

				for (int i = 0; i < errorsJSONArray.length(); i++) {
					JSONObject errorJSONObject = errorsJSONArray.getJSONObject(
						i);

					System.out.println(errorJSONObject);

					String errorMessage = errorJSONObject.optString("message");

					if ((errorMessage != null) && !errorMessage.isEmpty()) {
						sb.append(errorMessage);
					}

					JSONObject errorLocationJSONObject =
						errorJSONObject.optJSONObject("location");

					if (errorLocationJSONObject != null) {
						sb.append(" [file://");
						sb.append(errorLocationJSONObject.opt("file"));
						sb.append(":");
						sb.append(errorLocationJSONObject.opt("line"));
						sb.append(":");
						sb.append(errorLocationJSONObject.opt("column"));
						sb.append("]");
					}

					String errorStack = errorJSONObject.optString("stack");

					if ((errorStack != null) && !errorStack.isEmpty()) {
						sb.append("\n");

						sb.append(errorStack);
					}

					String errorSnippet = errorJSONObject.optString("snippet");

					if ((errorSnippet != null) && !errorSnippet.isEmpty()) {
						sb.append("\n");

						sb.append(StringEscapeUtils.unescapeJava(errorSnippet));
					}

					sb.append("\n");
				}

				System.err.println(sb.toString());

				_sendNotification(message);

				return playwrightJSONObject;
			}

			_playwrightBaseDirs.add(playwrightBaseDir);

			return playwrightJSONObject;
		}
	}

	private void _parsePlaywrightJSONObjects(
		File rootDir, JSONArray suitesJSONArray,
		Map<String, Map<File, TestClass>> testClassesMaps) {

		if (suitesJSONArray == null) {
			return;
		}

		for (int i = 0; i < suitesJSONArray.length(); i++) {
			JSONObject suiteJSONObject = suitesJSONArray.getJSONObject(i);

			JSONArray subSuitesJSONArray = suiteJSONObject.optJSONArray(
				"suites");

			if (subSuitesJSONArray != null) {
				_parsePlaywrightJSONObjects(
					rootDir, subSuitesJSONArray, testClassesMaps);
			}

			JSONArray specsJSONArray = suiteJSONObject.optJSONArray("specs");

			if (specsJSONArray == null) {
				continue;
			}

			String file = suiteJSONObject.optString("file");
			String title = suiteJSONObject.optString("title");

			String subSuite = null;

			if (!Objects.equals(title, file) &&
				!JenkinsResultsParserUtil.isNullOrEmpty(title)) {

				subSuite = title;
			}

			for (int j = 0; j < specsJSONArray.length(); j++) {
				JSONObject specJSONObject = specsJSONArray.getJSONObject(j);

				JSONArray testsJSONArray = specJSONObject.optJSONArray("tests");

				if ((testsJSONArray == null) || testsJSONArray.isEmpty()) {
					continue;
				}

				JSONObject testJSONObject = testsJSONArray.getJSONObject(0);

				String specProjectName = testJSONObject.optString(
					"projectName");

				File specFile = new File(
					rootDir, specJSONObject.getString("file"));

				String specTitle = specJSONObject.getString("title");

				if (subSuite != null) {
					specTitle = subSuite + " › " + specTitle;
				}

				Map<File, TestClass> testClassesMap =
					testClassesMaps.computeIfAbsent(
						specProjectName, k -> new LinkedHashMap<>());

				TestClass testClass = testClassesMap.computeIfAbsent(
					specFile, k -> TestClassFactory.newTestClass(this, k));

				if (_hasTestClassMethod(testClass, specTitle)) {
					continue;
				}

				JSONArray tagsJSONArray = specJSONObject.optJSONArray("tags");

				String tags = null;

				if ((tagsJSONArray != null) && !tagsJSONArray.isEmpty()) {
					List<String> tagsList = new ArrayList<>(
						tagsJSONArray.length());

					for (int t = 0; t < tagsJSONArray.length(); t++) {
						tagsList.add(tagsJSONArray.optString(t));
					}

					tags = JenkinsResultsParserUtil.join(",", tagsList);
				}

				boolean ignored = false;

				JSONArray annotationsJSONArray = testJSONObject.optJSONArray(
					"annotations");

				if ((annotationsJSONArray != null) &&
					!annotationsJSONArray.isEmpty()) {

					for (int a = 0; a < annotationsJSONArray.length(); a++) {
						JSONObject annotationJSONObject =
							annotationsJSONArray.optJSONObject(a);

						if ((annotationJSONObject != null) &&
							Objects.equals(
								annotationJSONObject.optString("type"),
								"skip")) {

							ignored = true;

							break;
						}
					}
				}

				if (tags != null) {
					testClass.addTestClassMethod(
						TestClassFactory.newTestClassMethod(
							ignored, specTitle, tags, testClass));
				}
				else {
					testClass.addTestClassMethod(
						TestClassFactory.newTestClassMethod(
							ignored, specTitle, testClass));
				}
			}
		}
	}

	private void _sendNotification(String message) {
		String topLevelBuildURL = Environment.get("TOP_LEVEL_BUILD_URL");

		if (!topLevelBuildURL.contains("(release)") &&
			!topLevelBuildURL.contains(
				"test-portal-acceptance-upstream-dxp(master)") &&
			!topLevelBuildURL.contains(
				"test-portal-testsuite-upstream(master)")) {

			return;
		}

		StringBuilder sb = new StringBuilder();

		sb.append(message);

		if (topLevelBuildURL.contains("(release)")) {
			sb.append(" <@U04HF3T8M>");
		}

		sb.append(" <@U01EV0V1Y6N>\n");
		sb.append(topLevelBuildURL);

		NotificationUtil.sendSlackNotification(
			sb.toString(), "#ci-notifications", ":playwright:",
			"Playwright batch creation failure", "Liferay Playwright");
	}

	private void _setTestClasses(
		File playwrightBaseDir, List<String> projectNames) {

		JSONObject playwrightJSONObject = _loadPlaywrightJSONObject(
			playwrightBaseDir);

		JSONObject configJSONObject = playwrightJSONObject.optJSONObject(
			"config");

		if (configJSONObject == null) {
			throw new RuntimeException(
				"Unable to set test classes because the Playwright test " +
					"listing \"test --list --reporter=json\" did not return " +
						"a \"config\"");
		}

		File rootDir = new File(configJSONObject.getString("rootDir"));

		Map<String, Map<File, TestClass>> testClassesMaps = new HashMap<>();

		synchronized (_playwrightJSONObjects) {
			_parsePlaywrightJSONObjects(
				rootDir, playwrightJSONObject.optJSONArray("suites"),
				testClassesMaps);
		}

		String playwrightVersion = _getPlaywrightVersion(playwrightBaseDir);
		String testDirPath = _getTestDirPath(playwrightBaseDir);

		boolean hasRunPlaywrightGradleTask = _hasRunPlaywrightGradleTask(
			playwrightBaseDir);

		for (String projectName : projectNames) {
			if (!_isDatabaseTypeSupported(projectName)) {
				System.out.println(
					JenkinsResultsParserUtil.combine(
						"[", getBatchName(), "] Skipping Playwright project \"",
						projectName,
						"\" because its database types do not include the ",
						"batch database type"));

				continue;
			}

			List<TestClass> testClasses = _getTestClasses(
				projectName, rootDir, testClassesMaps);

			if (testClasses.isEmpty()) {
				continue;
			}

			SegmentTestClassGroup segmentTestClassGroup =
				TestClassGroupFactory.newSegmentTestClassGroup(this);

			if (!(segmentTestClassGroup instanceof
					PlaywrightSegmentTestClassGroup)) {

				continue;
			}

			PlaywrightSegmentTestClassGroup playwrightSegmentTestClassGroup =
				(PlaywrightSegmentTestClassGroup)segmentTestClassGroup;

			playwrightSegmentTestClassGroup.setPlaywrightVersion(
				playwrightVersion);
			playwrightSegmentTestClassGroup.setProjectName(projectName);
			playwrightSegmentTestClassGroup.setTestDirPath(testDirPath);

			int axisCount = getAxisCount(testClasses);

			if (axisCount >= 1) {
				for (int axisIndex = 0; axisIndex < axisCount; axisIndex++) {
					AxisTestClassGroup axisTestClassGroup =
						TestClassGroupFactory.newAxisTestClassGroup(this);

					playwrightSegmentTestClassGroup.addAxisTestClassGroup(
						axisTestClassGroup);

					if (axisCount > 1) {
						StringBuilder sb = new StringBuilder();

						sb.append("test  --list --project=");
						sb.append(projectName);
						sb.append(" --shard=");
						sb.append(axisIndex + 1);
						sb.append("/");
						sb.append(axisCount);

						String result;

						if (hasRunPlaywrightGradleTask) {
							result = _callGradleCommand(
								playwrightBaseDir,
								JenkinsResultsParserUtil.combine(
									"runPlaywright -Pplaywright.args=\"",
									sb.toString(), "\""),
								null, 1000 * 60 * 10);
						}
						else {
							result = _callNPMCommand(
								playwrightBaseDir, "npx playwright " + sb);
						}

						for (TestClass testClass : testClasses) {
							if (!result.contains(testClass.getName())) {
								continue;
							}

							axisTestClassGroup.addTestClass(testClass);
						}
					}
					else {
						for (TestClass testClass : testClasses) {
							axisTestClassGroup.addTestClass(testClass);
						}
					}

					addAxisTestClassGroup(axisTestClassGroup);

					playwrightSegmentTestClassGroup.setBaseSlaveLabel(
						axisTestClassGroup.getBaseSlaveLabel());
				}
			}

			for (TestClass testClass : testClasses) {
				addTestClass(testClass);
			}

			addSegmentTestClassGroup(playwrightSegmentTestClassGroup);
		}
	}

	private static final Pattern _configProjectNamePattern = Pattern.compile(
		"name:\\s*'(?<projectName>[^']+)'");
	private static final Pattern _configTestDirPattern = Pattern.compile(
		"testDir:\\s*'(?<testDir>[^']+)'");
	private static final Pattern _databaseVersionPropertyNamePattern =
		Pattern.compile("database\\.(?<databaseType>[^.]+)\\.version");
	private static final Pattern _jdbcURLPattern = Pattern.compile(
		"^jdbc:(?<databaseType>[^:]+):");
	private static final Pattern _npmCommandOutputPattern = Pattern.compile(
		"^\\s*(\\{)", Pattern.MULTILINE);
	private static final Set<File> _playwrightBaseDirs = new HashSet<>();
	private static final Pattern _playwrightFileNamePattern = Pattern.compile(
		"tests/(?<filePath>(?<projectName>.+)/[^/]*.spec.ts)");
	private static final Map<File, RuntimeException>
		_playwrightJSONObjectRuntimeExceptions = new HashMap<>();
	private static final Map<File, JSONObject> _playwrightJSONObjects =
		new HashMap<>();
	private static final Pattern _runPlaywrightGradleTaskPattern =
		Pattern.compile(
			"^\\s*(task\\s+runPlaywright\\b|tasks\\.(create|register)\\s*\\(" +
				"\\s*[\"']runPlaywright[\"'])",
			Pattern.MULTILINE);

	private Map<String, File> _configFiles;
	private final Set<String> _projectNames = new HashSet<>();

}