/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import com.liferay.jenkins.results.parser.failure.message.generator.CIFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.ClosedChannelExceptionFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.CompileFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.FailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.GenericFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.GradleTaskFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.IntegrationTestTimeoutFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.JSUnitTestFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.LocalGitMirrorFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.ModulesCompilationFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.PMDFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.PlaywrightCompilationFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.PlaywrightSetupFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.PlaywrightTimeoutFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.PluginGitIdFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.RESTBuilderFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.SemanticVersioningFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.ServiceBuilderFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.SourceFormatFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.StartupFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.UpgradeFailureMessageGenerator;
import com.liferay.jenkins.results.parser.failure.message.generator.ValidateAllowedFilesFailureMessageGenerator;
import com.liferay.jenkins.results.parser.test.clazz.FunctionalTestClass;
import com.liferay.jenkins.results.parser.test.clazz.JUnitTestClass;
import com.liferay.jenkins.results.parser.test.clazz.TestClass;
import com.liferay.jenkins.results.parser.test.clazz.TestClassMethod;
import com.liferay.jenkins.results.parser.test.clazz.group.AxisTestClassGroup;
import com.liferay.jenkins.results.parser.testray.TestrayCaseResult;
import com.liferay.jenkins.results.parser.testray.TestrayCloudBucket;
import com.liferay.jenkins.results.parser.testray.TestrayCloudObject;
import com.liferay.jenkins.results.parser.testray.TestrayContext;
import com.liferay.jenkins.results.parser.testray.TestrayFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

import java.net.MalformedURLException;
import java.net.URL;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.zip.GZIPInputStream;

import org.apache.commons.lang3.StringEscapeUtils;

import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.Element;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * @author Michael Hashimoto
 */
public class BaseDownstreamBuild extends BaseBuild implements DownstreamBuild {

	@Override
	public void addTimelineData(TimelineData timelineData) {
		timelineData.addTimelineData(this);
	}

	@Override
	public void generateBuildReport() {
		if (!Objects.equals(getStatus(), "completed")) {
			return;
		}

		_uploadJenkinsConsoleTestrayAttachment();

		if (!isBuildCachingEnabled() ||
			!JenkinsResultsParserUtil.isCloudCINode() || isFailing()) {

			return;
		}

		String distinctTimestamp =
			JenkinsResultsParserUtil.getDistinctTimestamp();

		File baseDir = new File(
			System.getProperty("java.io.tmpdir"), "/build-report-files/");

		File buildReportFile = new File(baseDir, distinctTimestamp + ".json");

		File buildReportGzipFile = new File(
			baseDir, distinctTimestamp + ".json.gz");

		String s3ObjectPath = _getS3ObjectPath(buildReportGzipFile);

		try {
			JSONObject buildReportJSONObject = getBuildReportJSONObject();

			if (buildReportJSONObject == null) {
				return;
			}

			buildReportJSONObject.put("buildCached", true);

			buildReportJSONObject.remove("testrayCaseResultURL");

			JenkinsResultsParserUtil.write(
				buildReportFile, String.valueOf(buildReportJSONObject));

			JenkinsResultsParserUtil.gzip(buildReportFile, buildReportGzipFile);

			CloudBucketUtil.uploadS3File(s3ObjectPath, buildReportGzipFile);
		}
		catch (Exception exception) {
			throw new RuntimeException(
				JenkinsResultsParserUtil.combine(
					"Unable to upload ", String.valueOf(buildReportGzipFile),
					" to ", s3ObjectPath),
				exception);
		}
		finally {
			JenkinsResultsParserUtil.delete(buildReportFile);
			JenkinsResultsParserUtil.delete(buildReportGzipFile);
		}
	}

	@Override
	public void generateTestrayCaseResultFile() {
		synchronized (_testrayCaseResultURLLock) {
			AxisTestClassGroup axisTestClassGroup = getAxisTestClassGroup();

			if (axisTestClassGroup == null) {
				return;
			}

			Job job = axisTestClassGroup.getJob();

			if (job == null) {
				return;
			}

			TestrayContext testrayContext = job.getTestrayContext();

			if ((testrayContext == null) ||
				testrayContext.hasTestrayCaseResultFile(axisTestClassGroup)) {

				return;
			}

			TestrayCaseResult buildTestrayCaseResult =
				TestrayFactory.newDownstreamBuildTestrayCaseResult(
					this, testrayContext);

			if (buildTestrayCaseResult == null) {
				return;
			}

			buildTestrayCaseResult.cacheTestrayCaseResultURL();

			_testrayCaseResultURL =
				buildTestrayCaseResult.getTestrayCaseResultURL();

			if (_testrayCaseResultURL == null) {
				return;
			}

			TopLevelBuild topLevelBuild = getTopLevelBuild();

			TopLevelBuildReport topLevelBuildReport =
				topLevelBuild.getTopLevelBuildReport();

			topLevelBuildReport.addDownstreamBuildReport(
				getDownstreamBuildReport());

			testrayContext.recordTestrayCaseResultFile(
				axisTestClassGroup, buildTestrayCaseResult);
		}
	}

	@Override
	public URL getArtifactsBaseURL() {
		TopLevelBuild topLevelBuild = getTopLevelBuild();

		StringBuilder sb = new StringBuilder();

		sb.append(topLevelBuild.getArtifactsBaseURL());
		sb.append("/");
		sb.append(getJobVariant());
		sb.append("/");
		sb.append(getAxisVariable());

		try {
			return new URL(sb.toString());
		}
		catch (MalformedURLException malformedURLException) {
			return null;
		}
	}

	@Override
	public long getAverageDuration() {
		AxisTestClassGroup axisTestClassGroup = getAxisTestClassGroup();

		if (axisTestClassGroup == null) {
			return 0L;
		}

		return axisTestClassGroup.getAverageDuration();
	}

	@Override
	public long getAverageOverheadDuration() {
		AxisTestClassGroup axisTestClassGroup = getAxisTestClassGroup();

		if (axisTestClassGroup == null) {
			return 0L;
		}

		return axisTestClassGroup.getAverageOverheadDuration();
	}

	@Override
	public long getAverageTotalTestDuration() {
		AxisTestClassGroup axisTestClassGroup = getAxisTestClassGroup();

		if (axisTestClassGroup == null) {
			return 0L;
		}

		return axisTestClassGroup.getAverageTotalTestDuration();
	}

	@Override
	public String getAxisName() {
		if (!JenkinsResultsParserUtil.isNullOrEmpty(_axisName)) {
			return _axisName;
		}

		String axisVariable = getAxisVariable();
		String jobVariant = getJobVariant();

		if (JenkinsResultsParserUtil.isNullOrEmpty(axisVariable) ||
			JenkinsResultsParserUtil.isNullOrEmpty(jobVariant)) {

			return null;
		}

		_axisName = JenkinsResultsParserUtil.combine(
			jobVariant, "/", axisVariable);

		return _axisName;
	}

	@Override
	public AxisTestClassGroup getAxisTestClassGroup() {
		Job job = getJob();

		return job.getAxisTestClassGroup(getAxisName());
	}

	@Override
	public String getAxisVariable() {
		return getParameterValue("AXIS_VARIABLE");
	}

	@Override
	public String getBaseGitRepositoryName() {
		if (!JenkinsResultsParserUtil.isNullOrEmpty(gitRepositoryName)) {
			return gitRepositoryName;
		}

		TopLevelBuild topLevelBuild = getTopLevelBuild();

		gitRepositoryName = topLevelBuild.getParameterValue("REPOSITORY_NAME");

		if (!JenkinsResultsParserUtil.isNullOrEmpty(gitRepositoryName)) {
			return gitRepositoryName;
		}

		String branchName = getBranchName();

		gitRepositoryName = JenkinsResultsParserUtil.getPortalRepositoryName(
			branchName);

		if (branchName.equals("master") &&
			(topLevelBuild instanceof PullRequestPortalTopLevelBuild ||
			 topLevelBuild instanceof SourceFormatBuild)) {

			gitRepositoryName = topLevelBuild.getBaseGitRepositoryName();
		}

		return gitRepositoryName;
	}

	@Override
	public String getBatchName() {
		String jobVariant = getJobVariant();

		return jobVariant.replaceAll("([^/]+)/.*", "$1");
	}

	@Override
	public String getBuildName() {
		return getDisplayName();
	}

	@Override
	public JSONObject getBuildReportJSONObject() {
		JSONObject buildReportJSONObject = null;

		DownstreamBuildReport cachedDownstreamBuildReport =
			getCachedDownstreamBuildReport();

		if (cachedDownstreamBuildReport != null) {
			buildReportJSONObject = new JSONObject(
				String.valueOf(
					cachedDownstreamBuildReport.getBuildReportJSONObject()));

			buildReportJSONObject.put("buildCached", true);
		}
		else {
			buildReportJSONObject = super.getBuildReportJSONObject();

			buildReportJSONObject.put("axisName", getAxisName());

			JSONObject testReportJSONObject = getTestReportJSONObject(false);

			if (testReportJSONObject != null) {
				buildReportJSONObject.put(
					"failCount", testReportJSONObject.optInt("failCount")
				).put(
					"passCount", testReportJSONObject.optInt("passCount")
				).put(
					"skipCount", testReportJSONObject.optInt("skipCount")
				);
			}

			JSONArray testResultsJSONArray = new JSONArray();

			for (TestResult testResult : getTestResults(null)) {
				testResultsJSONArray.put(testResult.getTestReportJSONObject());
			}

			buildReportJSONObject.put("testResults", testResultsJSONArray);
		}

		if (_testrayCaseResultURL != null) {
			buildReportJSONObject.put(
				"testrayCaseResultURL", String.valueOf(_testrayCaseResultURL));
		}

		return buildReportJSONObject;
	}

	@Override
	public String getDisplayName() {
		String axisName = getAxisName();

		if (axisName != null) {
			return axisName;
		}

		return super.getDisplayName();
	}

	@Override
	public synchronized DownstreamBuildReport getDownstreamBuildReport() {
		if (_downstreamBuildReport != null) {
			return _downstreamBuildReport;
		}

		DownstreamBuildReport cachedDownstreamBuildReport =
			getCachedDownstreamBuildReport();

		if (cachedDownstreamBuildReport != null) {
			_downstreamBuildReport = cachedDownstreamBuildReport;

			return _downstreamBuildReport;
		}

		if (!isCompleted()) {
			return null;
		}

		_downstreamBuildReport = BuildReportFactory.newDownstreamBuildReport(
			this);

		return _downstreamBuildReport;
	}

	@Override
	public Element getGitHubMessageElement() {
		if (_gitHubMessageElement != null) {
			return _gitHubMessageElement;
		}

		String status = getStatus();

		if (!status.equals("completed") && (getParentBuild() != null)) {
			System.out.println(
				JenkinsResultsParserUtil.combine(
					"[", getBuildName(), "] Skipped creating a failure GitHub ",
					"message because status is ", status));

			return null;
		}

		String result = getResult();

		if (result.equals("SUCCESS")) {
			System.out.println(
				JenkinsResultsParserUtil.combine(
					"[", getBuildName(), "] Skipped creating a failure GitHub ",
					"message because result is ", result));

			return null;
		}

		Element messageElement = Dom4JUtil.getNewElement(
			"div", null,
			Dom4JUtil.getNewAnchorElement(
				getBuildURL() + "/consoleText", null, getDisplayName()));

		if (result.equals("ABORTED")) {
			messageElement.add(
				Dom4JUtil.toCodeSnippetElement("Build was aborted"));

			List<Element> untestedElements = getTestResultGitHubElements(
				getUniqueFailureTestResults(), true);

			if (!untestedElements.isEmpty()) {
				Dom4JUtil.getOrderedListElement(
					untestedElements, messageElement, 3);
			}
		}

		String batchName = getBatchName();

		if (batchName.contains("playwright-js")) {
			for (URL url : getTestrayAttachmentURLs()) {
				String urlString = url.toString();

				if (urlString.contains("playwright-report/index.html")) {
					Dom4JUtil.addToElement(
						messageElement, " - ",
						Dom4JUtil.getNewAnchorElement(
							urlString, null, "Playwright Report"));

					break;
				}
			}
		}

		if (result.equals("FAILURE")) {
			Element failureMessageElement = null;

			if (batchName.contains("playwright-js")) {
				PlaywrightSetupFailureMessageGenerator
					playwrightSetupFailureMessageGenerator =
						new PlaywrightSetupFailureMessageGenerator();

				failureMessageElement =
					playwrightSetupFailureMessageGenerator.getMessageElement(
						this);
			}
			else {
				failureMessageElement = getFailureMessageElement();
			}

			if (failureMessageElement != null) {
				messageElement.add(failureMessageElement);
			}

			List<Element> untestedElements = getTestResultGitHubElements(
				getUniqueFailureTestResults(), true);

			if (!untestedElements.isEmpty()) {
				Dom4JUtil.getOrderedListElement(
					untestedElements, messageElement, 3);
			}
		}

		if (result.equals("MISSING")) {
			messageElement.add(
				Dom4JUtil.toCodeSnippetElement("Build is missing"));
		}

		if (result.equals("UNSTABLE")) {
			List<Element> failureElements = getTestResultGitHubElements(
				getUniqueFailureTestResults(), true);

			List<Element> upstreamJobFailureElements =
				getTestResultGitHubElements(
					getUpstreamJobFailureTestResults(), false);

			if (!upstreamJobFailureElements.isEmpty()) {
				upstreamJobFailureMessageElement = messageElement.createCopy();

				Dom4JUtil.getOrderedListElement(
					upstreamJobFailureElements,
					upstreamJobFailureMessageElement, 3);

				System.out.println(
					JenkinsResultsParserUtil.combine(
						"[", getBuildName(), "] Saved an upstream failure ",
						"GitHub message"));
			}

			Dom4JUtil.getOrderedListElement(failureElements, messageElement, 3);

			if (failureElements.isEmpty()) {
				System.out.println(
					JenkinsResultsParserUtil.combine(
						"[", getBuildName(),
						"] Skipped creating a failure GitHub message because ",
						"no failure elements were created"));

				return null;
			}
		}

		System.out.println(
			JenkinsResultsParserUtil.combine(
				"[", getBuildName(), "] Created a failure GitHub message: ",
				String.valueOf(hashCode())));

		_gitHubMessageElement = messageElement;

		return _gitHubMessageElement;
	}

	@Override
	public Job getJob() {
		TopLevelBuild topLevelBuild = getTopLevelBuild();

		if (topLevelBuild != null) {
			return topLevelBuild.getJob();
		}

		return super.getJob();
	}

	public Map<String, List<String>> getTestClassMethodNamesMap() {
		String batchName = getBatchName();

		if (!batchName.contains("integration") && !batchName.contains("unit")) {
			return Collections.emptyMap();
		}

		Map<String, List<String>> testClassMethodNamesMap = new HashMap<>();

		AxisTestClassGroup axisTestClassGroup = getAxisTestClassGroup();

		if ((axisTestClassGroup == null) ||
			!axisTestClassGroup.hasTestClasses()) {

			return testClassMethodNamesMap;
		}

		List<TestClass> testClasses = axisTestClassGroup.getTestClasses();

		for (TestClass testClass : testClasses) {
			if (!(testClass instanceof JUnitTestClass)) {
				continue;
			}

			JUnitTestClass jUnitTestClass = (JUnitTestClass)testClass;

			List<String> methodNames = new ArrayList<>();

			for (TestClassMethod testClassMethod :
					testClass.getTestClassMethods()) {

				String testMethodName = testClassMethod.getName();

				if (methodNames.contains(testMethodName)) {
					continue;
				}

				methodNames.add(testClassMethod.getName());
			}

			testClassMethodNamesMap.put(
				jUnitTestClass.getTestClassName(), methodNames);
		}

		return testClassMethodNamesMap;
	}

	@Override
	public List<TestResult> getTestResults(String testStatus) {
		if (JenkinsResultsParserUtil.isNullOrEmpty(testStatus)) {
			return getTestResults();
		}

		List<TestResult> testResults = new ArrayList<>();

		for (TestResult testResult : getTestResults()) {
			if (!testStatus.equals(testResult.getStatus())) {
				continue;
			}

			testResults.add(testResult);
		}

		return testResults;
	}

	@Override
	public URL getTestrayCaseResultURL() {
		synchronized (_testrayCaseResultURLLock) {
			if (_testrayCaseResultURL != null) {
				return _testrayCaseResultURL;
			}

			String testrayImportDisabled = Environment.get(
				"TESTRAY_IMPORT_DISABLED");

			if (Boolean.parseBoolean(testrayImportDisabled)) {
				return null;
			}

			TopLevelBuild topLevelBuild = getTopLevelBuild();

			if (topLevelBuild == null) {
				return null;
			}

			try {
				TestrayCaseResult testrayCaseResult =
					TestrayFactory.newDownstreamBuildTestrayCaseResult(
						this, topLevelBuild.getTestrayContext());

				if (testrayCaseResult == null) {
					return null;
				}

				_testrayCaseResultURL =
					testrayCaseResult.getTestrayCaseResultURL();
			}
			catch (Exception exception) {
				System.out.println(
					JenkinsResultsParserUtil.combine(
						"Unable to create Testray case result for ",
						getBuildURL(), ":\n", exception.getMessage()));
			}

			return _testrayCaseResultURL;
		}
	}

	@Override
	public List<TestResult> getUniqueFailureTestResults() {
		List<TestResult> uniqueFailureTestResults = new ArrayList<>();

		for (TestResult testResult : getTestResults(null)) {
			if (!testResult.isFailing() || !testResult.isUniqueFailure()) {
				continue;
			}

			uniqueFailureTestResults.add(testResult);
		}

		for (TestResult untestedTestResult : getUntestedTestResults()) {
			if (!untestedTestResult.isUniqueFailure()) {
				continue;
			}

			uniqueFailureTestResults.add(untestedTestResult);
		}

		return uniqueFailureTestResults;
	}

	public Map<String, List<String>> getUntestedTestClassMethodNamesMap() {
		Map<String, List<String>> untestedTestClassMethodNamesMap =
			getTestClassMethodNamesMap();

		if (untestedTestClassMethodNamesMap.isEmpty()) {
			return Collections.emptyMap();
		}

		List<TestResult> testResults = getTestResults();

		if (testResults.isEmpty()) {
			return Collections.emptyMap();
		}

		for (TestResult testResult : testResults) {
			String testResultClassName = testResult.getClassName();

			List<String> testClassMethodNames =
				untestedTestClassMethodNamesMap.get(testResultClassName);

			if (testClassMethodNames == null) {
				continue;
			}

			testClassMethodNames.remove(testResult.getTestName());
		}

		return untestedTestClassMethodNamesMap;
	}

	public List<TestResult> getUntestedTestResults() {
		Map<String, List<String>> untestedTestsMap =
			getUntestedTestClassMethodNamesMap();

		if (untestedTestsMap.isEmpty()) {
			return Collections.emptyList();
		}

		List<TestResult> untestedTestResults = new ArrayList<>();

		for (Map.Entry<String, List<String>> entry :
				untestedTestsMap.entrySet()) {

			List<String> testClassMethodNames = entry.getValue();

			if (testClassMethodNames.isEmpty()) {
				continue;
			}

			for (String methodName : testClassMethodNames) {
				JSONObject caseJSONObject = new JSONObject();

				String testClassName = entry.getKey();

				caseJSONObject.put(
					"className", testClassName
				).put(
					"duration", 0
				).put(
					"errorDetails", "This test was untested."
				).put(
					"errorStackTrace", ""
				).put(
					"name", methodName
				).put(
					"status", "UNTESTED"
				).put(
					"testName", methodName
				);

				TestResult testResult = TestResultFactory.newTestResult(
					this, caseJSONObject);

				TestClassResult testClassResult =
					testResult.getTestClassResult();

				if (testClassResult != null) {
					String status = testClassResult.getStatus();

					if (status.equals("SKIPPED")) {
						continue;
					}
				}

				untestedTestResults.add(testResult);
			}
		}

		return untestedTestResults;
	}

	@Override
	public List<TestResult> getUpstreamJobFailureTestResults() {
		List<TestResult> upstreamFailureTestResults = new ArrayList<>();

		for (TestResult testResult : getTestResults(null)) {
			if (!testResult.isFailing() || testResult.isUniqueFailure()) {
				continue;
			}

			upstreamFailureTestResults.add(testResult);
		}

		for (TestResult untestedTestResult : getUntestedTestResults()) {
			if (untestedTestResult.isUniqueFailure()) {
				continue;
			}

			upstreamFailureTestResults.add(untestedTestResult);
		}

		return upstreamFailureTestResults;
	}

	public List<String> getWarningMessages() {
		List<String> warningMessages = new ArrayList<>();

		URL poshiWarningsURL = null;

		try {
			poshiWarningsURL = new URL(
				getArtifactsBaseURL() + "/poshi-warnings.xml.gz");
		}
		catch (IOException ioException) {
			return warningMessages;
		}

		StringBuilder sb = new StringBuilder();

		try (InputStream inputStream = poshiWarningsURL.openStream();

			GZIPInputStream gzipInputStream = new GZIPInputStream(
				inputStream)) {

			int i = 0;

			while ((i = gzipInputStream.read()) > 0) {
				sb.append((char)i);
			}
		}
		catch (IOException ioException) {
			return warningMessages;
		}

		try {
			Document document = Dom4JUtil.parse(sb.toString());

			Element rootElement = document.getRootElement();

			for (Element valueElement : rootElement.elements("value")) {
				String liferayErrorText = "LIFERAY_ERROR: ";

				String valueElementText = StringEscapeUtils.escapeHtml4(
					valueElement.getText());

				if (valueElementText.startsWith(liferayErrorText)) {
					valueElementText = valueElementText.substring(
						liferayErrorText.length());
				}

				warningMessages.add(valueElementText);
			}
		}
		catch (DocumentException documentException) {
			warningMessages.add("Unable to parse Poshi warnings");
		}

		return warningMessages;
	}

	@Override
	public boolean isUniqueFailure() {
		if (!isFailing()) {
			return false;
		}

		if (!isCompareToUpstream()) {
			return true;
		}

		String currentFailure = JenkinsResultsParserUtil.combine(
			getBatchName(), ",", getResult());

		for (String upstreamFailure :
				UpstreamFailureUtil.getUpstreamJobFailures(
					"build", getTopLevelBuild())) {

			if (upstreamFailure.equals(currentFailure)) {
				return false;
			}
		}

		return true;
	}

	@Override
	public void reset() {
		super.reset();

		_downstreamBuildReport = null;

		if (_testrayCaseResultURLLock != null) {
			synchronized (_testrayCaseResultURLLock) {
				_testrayCaseResultURL = null;

				_deleteTestrayCaseResultFile();
			}
		}

		Build parentBuild = getParentBuild();

		if (parentBuild instanceof BaseParentBuild) {
			BaseParentBuild baseParentBuild = (BaseParentBuild)parentBuild;

			baseParentBuild.removeTestrayCaseResultURL(getAxisName());
		}
	}

	@Override
	public void saveBuildURLInBuildDatabase() {
		String buildURL = getBuildURL();

		if (JenkinsResultsParserUtil.isNullOrEmpty(buildURL)) {
			return;
		}

		BuildDatabase buildDatabase = getBuildDatabase();

		if (isBuildCached()) {
			String s3ObjectPath = null;

			DownstreamBuildReport cachedDownstreamBuildReport =
				getCachedDownstreamBuildReport();

			if (cachedDownstreamBuildReport != null) {
				s3ObjectPath = cachedDownstreamBuildReport.getS3ObjectPath();
			}

			if (s3ObjectPath == null) {
				s3ObjectPath = "";
			}

			buildDatabase.putProperty(
				CACHED_BUILD_URLS_PROPERTIES_KEY, buildURL, s3ObjectPath,
				false);

			return;
		}

		String axisName = getAxisName();

		if (JenkinsResultsParserUtil.isNullOrEmpty(axisName)) {
			return;
		}

		buildDatabase.putProperty(
			BUILD_URLS_PROPERTIES_KEY, axisName, buildURL, false);

		_saveBadBuildURLsInBuildDatabase();
	}

	protected BaseDownstreamBuild(
		String buildURL, DownstreamBuildReport cachedDownstreamBuildReport,
		TopLevelBuild topLevelBuild) {

		super(buildURL, cachedDownstreamBuildReport, topLevelBuild);

		if (cachedDownstreamBuildReport != null) {
			_axisName = cachedDownstreamBuildReport.getAxisName();
		}
	}

	@Override
	protected FailureMessageGenerator[] getFailureMessageGenerators() {
		return _FAILURE_MESSAGE_GENERATORS;
	}

	@Override
	protected Element getGitHubMessageJobResultsElement() {
		return null;
	}

	@Override
	protected List<Element> getJenkinsReportBuildDurationsElements() {
		String urlSuffix = "buildDurationsElements";

		if (archiveFileExists(urlSuffix)) {
			return getArchiveFileElements(urlSuffix);
		}

		List<Element> jenkinsReportTableRowElements = new ArrayList<>();

		Element buildDurationsHeaderElement = Dom4JUtil.getNewElement("tr");

		List<String> childStopWatchRows = new ArrayList<>();

		childStopWatchRows.add("build-duration-names");
		childStopWatchRows.add("build-duration-values");
		childStopWatchRows.add("build-overhead-duration-values");
		childStopWatchRows.add("build-test-duration-values");

		buildDurationsHeaderElement.addAttribute(
			"child-stopwatch-rows",
			JenkinsResultsParserUtil.join(",", childStopWatchRows));

		buildDurationsHeaderElement.addAttribute(
			"id", hashCode() + "-build-durations-header");
		buildDurationsHeaderElement.addAttribute("style", "display: none");

		Element buildDurationsElement = Dom4JUtil.getNewElement(
			"td", buildDurationsHeaderElement,
			getExpanderAnchorElement(
				"build-durations-header", String.valueOf(hashCode())),
			Dom4JUtil.getNewElement("u", null, "Build Durations"));

		buildDurationsElement.addAttribute(
			"style",
			JenkinsResultsParserUtil.combine(
				"text-indent: ",
				String.valueOf(getDepth() * PIXELS_WIDTH_INDENT), "px"));

		jenkinsReportTableRowElements.add(buildDurationsHeaderElement);

		Element durationNamesElement = Dom4JUtil.getNewElement("tr");

		durationNamesElement.addAttribute(
			"id", hashCode() + "-build-duration-names");
		durationNamesElement.addAttribute("style", "display: none;");

		Element durationNamesDataElement = Dom4JUtil.getNewElement(
			"th", durationNamesElement, "Name");

		String style = JenkinsResultsParserUtil.combine(
			"text-indent: ",
			String.valueOf((getDepth() + 1) * PIXELS_WIDTH_INDENT), "px");

		durationNamesDataElement.addAttribute("style", style);

		boolean overheadIncluded = false;

		String batchName = getBatchName();

		if (batchName.startsWith("function") ||
			batchName.startsWith("integration") ||
			batchName.startsWith("modules-integration") ||
			batchName.startsWith("modules-unit") ||
			batchName.startsWith("unit") ||
			batchName.startsWith("workspaces-integration") ||
			batchName.startsWith("workspaces-unit")) {

			overheadIncluded = true;
		}

		Dom4JUtil.getNewElement("th", durationNamesElement, "Duration");
		Dom4JUtil.getNewElement("th", durationNamesElement, "Duration (est)");
		Dom4JUtil.getNewElement("th", durationNamesElement, "Duration (+/-)");

		jenkinsReportTableRowElements.add(durationNamesElement);

		Element durationValuesElement = Dom4JUtil.getNewElement("tr");

		durationValuesElement.addAttribute(
			"id", hashCode() + "-build-duration-values");
		durationValuesElement.addAttribute("style", "display: none;");

		Element durationValuesDataElement = Dom4JUtil.getNewElement(
			"td", durationValuesElement, "Total Duration");

		durationValuesDataElement.addAttribute("style", style);

		long duration = getDuration();
		long averageDuration = getAverageDuration();

		Dom4JUtil.getNewElement(
			"td", durationValuesElement,
			JenkinsResultsParserUtil.toDurationString(duration));
		Dom4JUtil.getNewElement(
			"td", durationValuesElement,
			JenkinsResultsParserUtil.toDurationString(averageDuration));
		Dom4JUtil.getNewElement(
			"td", durationValuesElement,
			getDiffDurationString(duration - averageDuration));

		jenkinsReportTableRowElements.add(durationValuesElement);

		if (!overheadIncluded) {
			archiveFileElements(urlSuffix, jenkinsReportTableRowElements);

			return jenkinsReportTableRowElements;
		}

		Element totalTestDurationValuesElement = Dom4JUtil.getNewElement("tr");

		totalTestDurationValuesElement.addAttribute(
			"id", hashCode() + "-build-test-duration-values");
		totalTestDurationValuesElement.addAttribute("style", "display: none;");

		Element totalTestDurationsValuesDataElement = Dom4JUtil.getNewElement(
			"td", totalTestDurationValuesElement, "Total Test Durations");

		totalTestDurationsValuesDataElement.addAttribute("style", style);

		long totalTestDuration = 0L;

		for (TestResult testResult : getTestResults()) {
			totalTestDuration += testResult.getDuration();
		}

		long averageTotalTestDuration = getAverageTotalTestDuration();

		Dom4JUtil.getNewElement(
			"td", totalTestDurationValuesElement,
			JenkinsResultsParserUtil.toDurationString(totalTestDuration));
		Dom4JUtil.getNewElement(
			"td", totalTestDurationValuesElement,
			JenkinsResultsParserUtil.toDurationString(
				averageTotalTestDuration));
		Dom4JUtil.getNewElement(
			"td", totalTestDurationValuesElement,
			getDiffDurationString(
				totalTestDuration - averageTotalTestDuration));

		jenkinsReportTableRowElements.add(totalTestDurationValuesElement);

		Element overheadDurationValuesElement = Dom4JUtil.getNewElement("tr");

		overheadDurationValuesElement.addAttribute(
			"id", hashCode() + "-build-overhead-duration-values");
		overheadDurationValuesElement.addAttribute("style", "display: none;");

		Element overheadDurationValuesDataElement = Dom4JUtil.getNewElement(
			"td", overheadDurationValuesElement, "Overhead Duration");

		overheadDurationValuesDataElement.addAttribute("style", style);

		long overheadDuration = duration - totalTestDuration;

		if (overheadDuration <= 0L) {
			overheadDuration = 0L;
		}

		long averageOverheadDuration = getAverageOverheadDuration();

		Dom4JUtil.getNewElement(
			"td", overheadDurationValuesElement,
			JenkinsResultsParserUtil.toDurationString(overheadDuration));
		Dom4JUtil.getNewElement(
			"td", overheadDurationValuesElement,
			JenkinsResultsParserUtil.toDurationString(averageOverheadDuration));
		Dom4JUtil.getNewElement(
			"td", overheadDurationValuesElement,
			getDiffDurationString(overheadDuration - averageOverheadDuration));

		jenkinsReportTableRowElements.add(overheadDurationValuesElement);

		archiveFileElements(urlSuffix, jenkinsReportTableRowElements);

		return jenkinsReportTableRowElements;
	}

	@Override
	protected List<Element> getJenkinsReportTestDurationsElements() {
		String batchName = getBatchName();

		if (!batchName.startsWith("function") &&
			!batchName.startsWith("integration") &&
			!batchName.startsWith("modules-integration") &&
			!batchName.startsWith("modules-unit") &&
			!batchName.startsWith("unit") &&
			!batchName.startsWith("workspaces-integration") &&
			!batchName.startsWith("workspaces-unit")) {

			return Collections.emptyList();
		}

		String urlSuffix = "testDurationsElements";

		if (archiveFileExists(urlSuffix)) {
			return getArchiveFileElements(urlSuffix);
		}

		List<Element> jenkinsReportTableRowElements = new ArrayList<>();

		Element testDurationsHeaderElement = Dom4JUtil.getNewElement("tr");

		testDurationsHeaderElement.addAttribute(
			"id", hashCode() + "-test-durations-header");
		testDurationsHeaderElement.addAttribute("style", "display: none");

		List<String> childStopWatchRows = new ArrayList<>();

		childStopWatchRows.add("test-duration-names");

		Element testDurationsElement = Dom4JUtil.getNewElement(
			"td", testDurationsHeaderElement,
			getExpanderAnchorElement(
				"test-durations-header", String.valueOf(hashCode())),
			Dom4JUtil.getNewElement("u", null, "Test Durations"));

		testDurationsElement.addAttribute(
			"style",
			JenkinsResultsParserUtil.combine(
				"text-indent: ",
				String.valueOf(getDepth() * PIXELS_WIDTH_INDENT), "px"));

		jenkinsReportTableRowElements.add(testDurationsHeaderElement);

		Element durationNamesElement = Dom4JUtil.getNewElement("tr");

		durationNamesElement.addAttribute(
			"id", hashCode() + "-test-duration-names");
		durationNamesElement.addAttribute("style", "display: none;");

		Element durationNamesDataElement = Dom4JUtil.getNewElement(
			"th", durationNamesElement, "Name");

		String style = JenkinsResultsParserUtil.combine(
			"text-indent: ",
			String.valueOf((getDepth() + 1) * PIXELS_WIDTH_INDENT), "px");

		durationNamesDataElement.addAttribute("style", style);

		Dom4JUtil.getNewElement("th", durationNamesElement, "Duration");
		Dom4JUtil.getNewElement("th", durationNamesElement, "Duration (est)");
		Dom4JUtil.getNewElement("th", durationNamesElement, "Duration (+/-)");

		jenkinsReportTableRowElements.add(durationNamesElement);

		AxisTestClassGroup axisTestClassGroup = getAxisTestClassGroup();

		if (axisTestClassGroup != null) {
			List<TestClass> testClasses = axisTestClassGroup.getTestClasses();

			for (int i = 0; i < testClasses.size(); i++) {
				TestClass testClass = testClasses.get(i);

				TestClassResult testClassResult = null;

				String testClassName = null;

				long duration = 0L;

				if (testClass instanceof JUnitTestClass) {
					JUnitTestClass jUnitTestClass = (JUnitTestClass)testClass;

					testClassName = jUnitTestClass.getTestClassName();

					testClassResult = getTestClassResult(testClassName);

					if (testClassResult != null) {
						duration = testClassResult.getDuration();
					}
				}
				else if (testClass instanceof FunctionalTestClass) {
					FunctionalTestClass functionalTestClass =
						(FunctionalTestClass)testClass;

					testClassName =
						functionalTestClass.getTestClassMethodName();

					testClassResult = getTestClassResult(
						"com.liferay.poshi.runner.PoshiRunner");

					if (testClassResult != null) {
						for (TestResult testResult :
								testClassResult.getTestResults()) {

							String testMethodName =
								"test[" + testClassName + "]";

							if (!Objects.equals(
									testMethodName, testResult.getTestName())) {

								continue;
							}

							duration = testResult.getDuration();

							break;
						}
					}
				}

				Element durationValuesElement = Dom4JUtil.getNewElement("tr");

				childStopWatchRows.add("test-duration-values-" + i);

				durationValuesElement.addAttribute(
					"id", hashCode() + "-test-duration-values-" + i);
				durationValuesElement.addAttribute("style", "display: none;");

				Element durationValuesDataElement = Dom4JUtil.getNewElement(
					"td", durationValuesElement, testClassName);

				durationValuesDataElement.addAttribute("style", style);

				long averageDuration = testClass.getAverageDuration();

				Dom4JUtil.getNewElement(
					"td", durationValuesElement,
					JenkinsResultsParserUtil.toDurationString(duration));
				Dom4JUtil.getNewElement(
					"td", durationValuesElement,
					JenkinsResultsParserUtil.toDurationString(averageDuration));
				Dom4JUtil.getNewElement(
					"td", durationValuesElement,
					getDiffDurationString(duration - averageDuration));

				jenkinsReportTableRowElements.add(durationValuesElement);
			}
		}

		testDurationsHeaderElement.addAttribute(
			"child-stopwatch-rows",
			JenkinsResultsParserUtil.join(",", childStopWatchRows));

		archiveFileElements(urlSuffix, jenkinsReportTableRowElements);

		return jenkinsReportTableRowElements;
	}

	protected long getStopWatchRecordDuration(String stopWatchRecordName) {
		StopWatchRecordsGroup stopWatchRecordsGroup =
			getStopWatchRecordsGroup();

		if (stopWatchRecordsGroup == null) {
			return 0L;
		}

		StopWatchRecord stopWatchRecord = stopWatchRecordsGroup.get(
			stopWatchRecordName);

		if (stopWatchRecord == null) {
			return 0L;
		}

		Long duration = stopWatchRecord.getDuration();

		if (duration == null) {
			return 0L;
		}

		return duration;
	}

	protected List<Element> getTestResultGitHubElements(
		List<TestResult> testResults, boolean uniqueFailures) {

		List<Element> testResultGitHubElements = new ArrayList<>();

		List<TestClassResult> testClassResults = new ArrayList<>();

		for (TestResult testResult : testResults) {
			if (testResult instanceof PoshiJUnitTestResult) {
				testResultGitHubElements.add(testResult.getGitHubElement());

				continue;
			}

			TestClassResult testClassResult = testResult.getTestClassResult();

			if (testClassResult == null) {
				testResultGitHubElements.add(testResult.getGitHubElement());

				continue;
			}

			if (testClassResults.contains(testClassResult)) {
				continue;
			}

			Element gitHubElement = testClassResult.getGitHubElement(
				uniqueFailures);

			if (gitHubElement == null) {
				continue;
			}

			testResultGitHubElements.add(gitHubElement);

			testClassResults.add(testClassResult);
		}

		return testResultGitHubElements;
	}

	private void _deleteTestrayCaseResultFile() {
		AxisTestClassGroup axisTestClassGroup = getAxisTestClassGroup();

		if (axisTestClassGroup == null) {
			return;
		}

		Job job = axisTestClassGroup.getJob();

		if (job == null) {
			return;
		}

		TestrayContext testrayContext = job.getTestrayContext();

		if (testrayContext == null) {
			return;
		}

		try {
			testrayContext.deleteTestrayCaseResultFile(axisTestClassGroup);
		}
		catch (RuntimeException runtimeException) {
			System.out.println(
				JenkinsResultsParserUtil.combine(
					"Unable to delete the Testray case result file for ",
					axisTestClassGroup.getAxisName(), ":\n",
					runtimeException.getMessage()));
		}
	}

	private String _getS3ObjectPath(File file) {
		StringBuilder sb = new StringBuilder();

		try {
			sb.append(
				JenkinsResultsParserUtil.getBuildProperty(
					"cloud.ci.s3.bucket.build.reports.path"));
		}
		catch (IOException ioException) {
			throw new RuntimeException(ioException);
		}

		BuildDatabase buildDatabase = getBuildDatabase();

		List<Workspace> workspaces = buildDatabase.getWorkspaces();

		if (workspaces.isEmpty()) {
			return null;
		}

		Workspace workspace = workspaces.get(0);

		WorkspaceGitRepository workspaceGitRepository =
			workspace.getPrimaryWorkspaceGitRepository();

		sb.append("/");

		if ((workspace instanceof PortalWorkspace) &&
			(workspaceGitRepository instanceof PortalWorkspaceGitRepository)) {

			PortalWorkspace portalWorkspace = (PortalWorkspace)workspace;

			sb.append(portalWorkspace.getS3ObjectPathName());
		}
		else {
			sb.append(workspaceGitRepository.getName());
			sb.append("/");
			sb.append(workspaceGitRepository.getBaseBranchSHA());
			sb.append("/");
			sb.append(workspaceGitRepository.getSenderBranchSHA());
		}

		sb.append("/");
		sb.append(getBatchName());
		sb.append("/");
		sb.append(file.getName());

		return sb.toString();
	}

	private String _getTestrayAttachmentBaseKey() {
		TopLevelBuild topLevelBuild = getTopLevelBuild();

		if (topLevelBuild == null) {
			return null;
		}

		StringBuilder sb = new StringBuilder();

		sb.append(
			JenkinsResultsParserUtil.toDateString(
				new Date(topLevelBuild.getStartTime()), "yyyy-MM",
				"America/Los_Angeles"));

		sb.append("/");

		JenkinsMaster jenkinsMaster = topLevelBuild.getJenkinsMaster();

		sb.append(jenkinsMaster.getName());

		sb.append("/");
		sb.append(topLevelBuild.getJobName());
		sb.append("/");
		sb.append(topLevelBuild.getBuildNumber());
		sb.append("/");
		sb.append(getAxisName());

		return sb.toString();
	}

	private void _saveBadBuildURLsInBuildDatabase() {
		int badBuildCount = getBadBuildCount();

		if (badBuildCount == 0) {
			return;
		}

		List<String> badBuildURLs = new ArrayList<>(getBadBuildURLs());

		while (badBuildURLs.size() < badBuildCount) {
			badBuildURLs.add(_BAD_BUILD_URL_UNKNOWN);
		}

		BuildDatabase buildDatabase = getBuildDatabase();

		buildDatabase.putProperty(
			BAD_BUILD_URLS_PROPERTIES_KEY, getAxisName(),
			JenkinsResultsParserUtil.join(",", badBuildURLs), false);
	}

	private void _uploadJenkinsConsoleTestrayAttachment() {
		if (!Objects.equals(getStatus(), "completed")) {
			return;
		}

		String workspace = Environment.get("WORKSPACE");

		if (JenkinsResultsParserUtil.isNullOrEmpty(workspace)) {
			throw new RuntimeException("Please set WORKSPACE");
		}

		File testrayUploadBaseDir = new File(
			workspace, JenkinsResultsParserUtil.getDistinctTimestamp());

		File jenkinsConsoleFile = new File(
			testrayUploadBaseDir, "jenkins-console.txt");
		File jenkinsConsoleGzFile = new File(
			testrayUploadBaseDir, "jenkins-console.txt.gz");

		try {
			JenkinsConsoleTextLoader jenkinsConsoleTextLoader =
				JenkinsConsoleTextLoader.getInstance(getBuildURL());

			JenkinsResultsParserUtil.write(
				jenkinsConsoleFile, jenkinsConsoleTextLoader.getConsoleText());

			JenkinsResultsParserUtil.gzip(
				jenkinsConsoleFile, jenkinsConsoleGzFile);

			TestrayCloudBucket testrayCloudBucket =
				TestrayCloudBucket.getInstance();

			TestrayCloudObject testrayCloudObject =
				testrayCloudBucket.createTestrayCloudObject(
					JenkinsResultsParserUtil.combine(
						_getTestrayAttachmentBaseKey(), "/",
						jenkinsConsoleGzFile.getName()),
					jenkinsConsoleGzFile);

			addTestrayAttachmentURL(testrayCloudObject.getURL());
		}
		catch (IOException ioException) {
			throw new RuntimeException(ioException);
		}
		finally {
			JenkinsResultsParserUtil.delete(testrayUploadBaseDir);
		}
	}

	private static final String _BAD_BUILD_URL_UNKNOWN = "unknown";

	private static final FailureMessageGenerator[] _FAILURE_MESSAGE_GENERATORS =
	{
		new ModulesCompilationFailureMessageGenerator(),
		//
		new CompileFailureMessageGenerator(),
		new IntegrationTestTimeoutFailureMessageGenerator(),
		new JSUnitTestFailureMessageGenerator(),
		new PMDFailureMessageGenerator(),
		new PlaywrightCompilationFailureMessageGenerator(),
		new PlaywrightTimeoutFailureMessageGenerator(),
		new PluginGitIdFailureMessageGenerator(),
		new RESTBuilderFailureMessageGenerator(),
		new SemanticVersioningFailureMessageGenerator(),
		new ServiceBuilderFailureMessageGenerator(),
		new SourceFormatFailureMessageGenerator(),
		new StartupFailureMessageGenerator(),
		new UpgradeFailureMessageGenerator(),
		new ValidateAllowedFilesFailureMessageGenerator(),
		//
		new GradleTaskFailureMessageGenerator(),
		new LocalGitMirrorFailureMessageGenerator(),
		//
		new CIFailureMessageGenerator(),
		new ClosedChannelExceptionFailureMessageGenerator(),
		new GenericFailureMessageGenerator()
	};

	private String _axisName;
	private DownstreamBuildReport _downstreamBuildReport;
	private Element _gitHubMessageElement;
	private volatile URL _testrayCaseResultURL;
	private final Object _testrayCaseResultURLLock = new Object();

}