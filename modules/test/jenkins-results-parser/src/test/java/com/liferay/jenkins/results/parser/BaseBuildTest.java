/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import java.io.File;

import java.lang.reflect.Method;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

import org.dom4j.Element;

import org.json.JSONArray;
import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Kenji Heigel
 */
public class BaseBuildTest extends com.liferay.jenkins.results.parser.Test {

	@Test
	public void testArchiveFileElements() throws Exception {
		_testArchiveFileElements(false, 0L);
		_testArchiveFileElements(
			true, Integer.toUnsignedLong(RandomTestUtil.randomInt()) + 1);
	}

	@Test
	public void testBuildDisplayNameComparator() {
		BaseDownstreamBuild firstBaseDownstreamBuild = _mockDownstreamBuild(
			"mock-downstream-1");
		BaseDownstreamBuild lastBaseDownstreamBuild = _mockDownstreamBuild(
			"mock-downstream-2");

		List<Build> builds = new ArrayList<>(
			Arrays.asList(lastBaseDownstreamBuild, firstBaseDownstreamBuild));

		Collections.sort(builds, new BaseBuild.BuildDisplayNameComparator());

		Assert.assertEquals(
			Arrays.asList(firstBaseDownstreamBuild, lastBaseDownstreamBuild),
			builds);
	}

	@Test
	public void testGetArchiveCallables() {
		BaseBuild baseBuild = _mockCachedBaseBuild();

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).getArchiveCallables();

		List<Callable<Object>> archiveCallables =
			baseBuild.getArchiveCallables();

		Assert.assertTrue(archiveCallables.isEmpty());

		Mockito.verify(
			baseBuild, Mockito.never()
		).getJenkinsMaster();
	}

	@Test
	public void testGetBadBuildURLs() {
		BaseBuild baseBuild = Mockito.mock(BaseBuild.class);

		Build.Invocation firstInvocation = new Build.Invocation(baseBuild);

		String firstBuildURL = "https://test-1-1.liferay.com/job/test/1";

		firstInvocation.setBuildURL(firstBuildURL);

		Build.Invocation lastInvocation = new Build.Invocation(baseBuild);

		lastInvocation.setBuildURL("https://test-1-1.liferay.com/job/test/3");

		ReflectionTestUtil.setFieldValue(
			baseBuild, "_invocations",
			Arrays.asList(
				firstInvocation, new Build.Invocation(baseBuild),
				lastInvocation));

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).getBadBuildURLs();

		Assert.assertEquals(
			Arrays.asList(firstBuildURL), baseBuild.getBadBuildURLs());
	}

	@Test
	public void testGetBuildJSONObject() {
		BaseBuild baseBuild = _mockCachedBaseBuild();

		ReflectionTestUtil.setFieldValue(baseBuild, "_duration", 12345L);
		ReflectionTestUtil.setFieldValue(baseBuild, "_result", "UNSTABLE");
		ReflectionTestUtil.setFieldValue(baseBuild, "startTime", 1000L);

		Map<String, String> parameters = new HashMap<>();

		parameters.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());
		parameters.put(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).getBuildJSONObject();

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).getBuildJSONObject(
			Mockito.anyString()
		);

		Mockito.doReturn(
			"https://test-1-1.liferay.com/job/test/1"
		).when(
			baseBuild
		).getBuildURL();

		Mockito.doReturn(
			parameters
		).when(
			baseBuild
		).getParameters();

		JSONObject buildJSONObject = baseBuild.getBuildJSONObject();

		Assert.assertEquals(12345, buildJSONObject.getLong("duration"));
		Assert.assertEquals("UNSTABLE", buildJSONObject.getString("result"));
		Assert.assertEquals(1000, buildJSONObject.getLong("timestamp"));
		Assert.assertEquals(
			"https://test-1-1.liferay.com/job/test/1",
			buildJSONObject.getString("url"));

		JSONArray actionsJSONArray = buildJSONObject.getJSONArray("actions");

		JSONObject queuingDurationJSONObject = actionsJSONArray.getJSONObject(
			1);

		Assert.assertEquals(
			0, queuingDurationJSONObject.getLong("queuingDurationMillis"));

		JSONObject parametersActionJSONObject = actionsJSONArray.getJSONObject(
			0);

		JSONArray parametersJSONArray = parametersActionJSONObject.getJSONArray(
			"parameters");

		Map<String, String> actualParameters = new HashMap<>();

		for (int i = 0; i < parametersJSONArray.length(); i++) {
			JSONObject parameterJSONObject = parametersJSONArray.getJSONObject(
				i);

			actualParameters.put(
				parameterJSONObject.getString("name"),
				parameterJSONObject.getString("value"));
		}

		Assert.assertEquals(parameters, actualParameters);

		Assert.assertSame(buildJSONObject, baseBuild.getBuildJSONObject());
		Assert.assertSame(
			buildJSONObject, baseBuild.getBuildJSONObject("result"));

		Mockito.verify(
			baseBuild, Mockito.never()
		).getArchiveFileContent(
			Mockito.anyString()
		);
	}

	@Test
	public void testGetInvocationURL() throws Exception {
		_testGetInvocationURL(new HashMap<String, String>());

		Map<String, String> parameters = new HashMap<>();

		parameters.put("PORTAL BUILD NOTES", "encoded name");
		parameters.put("PORTAL_BATCH_TEST_SELECTOR", "PortalSmoke#Smoke");
		parameters.put("PORTAL_BUILD_NOTES", "100% pass");
		parameters.put("PORTAL_QUERY", "a=b");
		parameters.put("PORTAL_UPSTREAM", "a+b");
		parameters.put("TESTRAY_PROJECT_NAME", "AWS & CI");

		_testGetInvocationURL(parameters);
	}

	@Test
	public void testGetJobURL() {
		BaseBuild baseBuild = Mockito.mock(BaseBuild.class);

		ReflectionTestUtil.setFieldValue(
			baseBuild, "_jobName", "test portal(master)");

		String masterName = RandomTestUtil.randomString();

		JenkinsMaster jenkinsMaster = JenkinsMasterTestUtil.getJenkinsMaster(
			masterName, "https://" + masterName + ".liferay.com/",
			"http://" + masterName);

		Mockito.when(
			baseBuild.getJenkinsMaster()
		).thenReturn(
			jenkinsMaster
		);

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).getJobURL();

		testEquals(
			JenkinsResultsParserUtil.combine(
				"https://", masterName,
				".liferay.com/job/test%20portal(master)"),
			baseBuild.getJobURL());
	}

	@Test
	public void testGetResult() {
		_testGetResult("completed", "SUCCESS");
		_testGetResult("reporting", "UNSTABLE");
		_testGetResult("running", null);
	}

	@Test
	public void testGetTestReportJSONObject() {
		BaseBuild baseBuild = Mockito.mock(BaseBuild.class);
		DownstreamBuildReport downstreamBuildReport = Mockito.mock(
			DownstreamBuildReport.class);
		int failCount = RandomTestUtil.randomInt();
		int passCount = RandomTestUtil.randomInt();
		int skipCount = RandomTestUtil.randomInt();

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).getTestReportJSONObject(
			Mockito.anyBoolean()
		);

		Mockito.when(
			downstreamBuildReport.getFailCount()
		).thenReturn(
			failCount
		);

		Mockito.when(
			downstreamBuildReport.getPassCount()
		).thenReturn(
			passCount
		);

		Mockito.when(
			downstreamBuildReport.getSkipCount()
		).thenReturn(
			skipCount
		);

		ReflectionTestUtil.setFieldValue(
			baseBuild, "_cachedDownstreamBuildReport", downstreamBuildReport);

		JSONObject testReportJSONObject = baseBuild.getTestReportJSONObject(
			false);

		Assert.assertEquals(
			failCount, testReportJSONObject.getInt("failCount"));
		Assert.assertEquals(
			passCount, testReportJSONObject.getInt("passCount"));
		Assert.assertEquals(
			skipCount, testReportJSONObject.getInt("skipCount"));
		Assert.assertSame(
			testReportJSONObject, baseBuild.getTestReportJSONObject(true));

		Mockito.verify(
			baseBuild, Mockito.never()
		).getBuildURL();
	}

	@Test
	public void testLoadParametersFromQueryString() {
		Map<String, String> parameters = _loadParametersFromQueryString(
			JenkinsResultsParserUtil.combine(
				"token=abc123&PORTAL_BATCH_TEST_SELECTOR=PortalSmoke%23Smoke",
				"&TESTRAY_PROJECT_NAME=AWS%20%26%20CI",
				"&PORTAL_BUILD_NOTES=100%25%20pass&PORTAL_UPSTREAM=master",
				"&AXIS_VARIABLE=&PORTAL_QUERY=a%3Db",
				"&PORTAL%20BUILD%20NOTES=encoded%20name"));

		Assert.assertEquals("", parameters.get("AXIS_VARIABLE"));
		Assert.assertEquals(
			"PortalSmoke#Smoke", parameters.get("PORTAL_BATCH_TEST_SELECTOR"));
		Assert.assertEquals("100% pass", parameters.get("PORTAL_BUILD_NOTES"));
		Assert.assertEquals("a=b", parameters.get("PORTAL_QUERY"));
		Assert.assertEquals("master", parameters.get("PORTAL_UPSTREAM"));
		Assert.assertEquals(
			"encoded name", parameters.get("PORTAL BUILD NOTES"));
		Assert.assertEquals("AWS & CI", parameters.get("TESTRAY_PROJECT_NAME"));
	}

	@Test
	public void testLoadParametersFromQueryStringWithIllegalEscape() {
		Map<String, String> parameters = _loadParametersFromQueryString(
			"PORTAL_BUILD_NOTES=100% pass&PORTAL_UPSTREAM=master");

		Assert.assertEquals("100% pass", parameters.get("PORTAL_BUILD_NOTES"));
		Assert.assertEquals("master", parameters.get("PORTAL_UPSTREAM"));
	}

	@Test
	public void testSaveBuildURLInBuildDatabase() {
		_testSaveBuildURLInBuildDatabase(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), true);
		_testSaveBuildURLInBuildDatabase(
			RandomTestUtil.randomString(), null, false);
		_testSaveBuildURLInBuildDatabase(
			null, RandomTestUtil.randomString(), false);
	}

	@Test
	public void testSetInvocationURL() throws Exception {
		BaseBuild baseBuild = Mockito.mock(BaseBuild.class);

		ReflectionTestUtil.setFieldValue(
			baseBuild, "_parameters", new HashMap<String, String>());

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).loadParametersFromQueryString(
			Mockito.anyString()
		);

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).setJobName(
			Mockito.anyString()
		);

		Method method = BaseBuild.class.getDeclaredMethod(
			"_setInvocationURL", String.class);

		method.setAccessible(true);

		method.invoke(
			baseBuild,
			JenkinsResultsParserUtil.combine(
				"https://test-1.liferay.com/job/",
				"test-portal-acceptance-pullrequest%28master%29",
				"/buildWithParameters?",
				"PORTAL_BATCH_TEST_SELECTOR=PortalSmoke%23Smoke",
				"&TESTRAY_PROJECT_NAME=AWS%20%26%20CI",
				"&PORTAL_BUILD_NOTES=100%25%20pass"));

		Map<String, String> parameters = ReflectionTestUtil.getFieldValue(
			baseBuild, "_parameters");

		Assert.assertEquals(
			"PortalSmoke#Smoke", parameters.get("PORTAL_BATCH_TEST_SELECTOR"));
		Assert.assertEquals("100% pass", parameters.get("PORTAL_BUILD_NOTES"));
		Assert.assertEquals("AWS & CI", parameters.get("TESTRAY_PROJECT_NAME"));

		Assert.assertEquals(
			"test-portal-acceptance-pullrequest(master)",
			ReflectionTestUtil.getFieldValue(baseBuild, "_jobName"));
	}

	private Map<String, String> _loadParametersFromQueryString(
		String queryString) {

		BaseBuild baseBuild = Mockito.mock(BaseBuild.class);

		ReflectionTestUtil.setFieldValue(
			baseBuild, "_parameters", new HashMap<String, String>());

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).loadParametersFromQueryString(
			Mockito.anyString()
		);

		baseBuild.loadParametersFromQueryString(queryString);

		return ReflectionTestUtil.getFieldValue(baseBuild, "_parameters");
	}

	private BaseBuild _mockCachedBaseBuild() {
		BaseBuild baseBuild = Mockito.mock(BaseBuild.class);

		ReflectionTestUtil.setFieldValue(
			baseBuild, "_cachedDownstreamBuildReport",
			Mockito.mock(DownstreamBuildReport.class));

		return baseBuild;
	}

	private BaseDownstreamBuild _mockDownstreamBuild(String jobName) {
		BaseDownstreamBuild baseDownstreamBuild = Mockito.mock(
			BaseDownstreamBuild.class);

		Mockito.when(
			baseDownstreamBuild.getJobName()
		).thenReturn(
			jobName
		);

		Mockito.doCallRealMethod(
		).when(
			baseDownstreamBuild
		).getDisplayName();

		return baseDownstreamBuild;
	}

	private void _testArchiveFileElements(boolean archived, long duration)
		throws Exception {

		BaseBuild baseBuild = _mockCachedBaseBuild();
		String urlSuffix = RandomTestUtil.randomString();

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).archiveFileElements(
			Mockito.anyString(), Mockito.anyList()
		);

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).getBuildJSONObject();

		Mockito.doReturn(
			Mockito.mock(File.class)
		).when(
			baseBuild
		).getArchiveFile(
			urlSuffix
		);

		Mockito.doReturn(
			"https://test-1-1.liferay.com/job/test/1/"
		).when(
			baseBuild
		).getBuildURL();

		Mockito.doReturn(
			Mockito.mock(JenkinsMaster.class)
		).when(
			baseBuild
		).getJenkinsMaster();

		Mockito.doReturn(
			"completed"
		).when(
			baseBuild
		).getStatus();

		ReflectionTestUtil.setFieldValue(baseBuild, "_duration", duration);

		try (MockedStatic<JenkinsAPIUtil> jenkinsAPIUtilMockedStatic =
				Mockito.mockStatic(JenkinsAPIUtil.class)) {

			baseBuild.archiveFileElements(
				urlSuffix, Collections.<Element>emptyList());

			jenkinsAPIUtilMockedStatic.verifyNoInteractions();
		}

		Mockito.verify(
			baseBuild, getVerificationMode(archived)
		).writeArchiveFile(
			Mockito.anyString(), Mockito.anyString()
		);
	}

	private void _testGetInvocationURL(Map<String, String> parameters)
		throws Exception {

		BaseBuild baseBuild = Mockito.mock(BaseBuild.class);

		ReflectionTestUtil.setFieldValue(
			baseBuild, "_parameters", new HashMap<String, String>());

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).getInvocationURL();

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).loadParametersFromQueryString(
			Mockito.anyString()
		);

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).setJobName(
			Mockito.anyString()
		);

		Mockito.when(
			baseBuild.getJobURL()
		).thenReturn(
			"https://test-1.liferay.com/job/test-portal-acceptance-" +
				"pullrequest%28master%29"
		);

		Mockito.when(
			baseBuild.getParameters()
		).thenReturn(
			parameters
		);

		Method method = BaseBuild.class.getDeclaredMethod(
			"_setInvocationURL", String.class);

		method.setAccessible(true);

		method.invoke(baseBuild, baseBuild.getInvocationURL());

		Assert.assertEquals(
			"test-portal-acceptance-pullrequest(master)",
			ReflectionTestUtil.getFieldValue(baseBuild, "_jobName"));
		Assert.assertEquals(
			parameters,
			ReflectionTestUtil.getFieldValue(baseBuild, "_parameters"));
	}

	private void _testGetResult(String status, String expectedResult) {
		BaseBuild baseBuild = Mockito.mock(BaseBuild.class);

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).getResult();

		Mockito.doReturn(
			new JSONObject(
			).put(
				"result", expectedResult
			)
		).when(
			baseBuild
		).getBuildJSONObject(
			"result"
		);

		Mockito.doReturn(
			status
		).when(
			baseBuild
		).getStatus();

		Assert.assertEquals(expectedResult, baseBuild.getResult());
	}

	private void _testSaveBuildURLInBuildDatabase(
		String buildURL, String jobVariant, boolean saved) {

		BaseBuild baseBuild = Mockito.mock(BaseBuild.class);
		BuildDatabase buildDatabase = Mockito.mock(BuildDatabase.class);

		Mockito.doCallRealMethod(
		).when(
			baseBuild
		).saveBuildURLInBuildDatabase();

		Mockito.when(
			baseBuild.getBuildDatabase()
		).thenReturn(
			buildDatabase
		);

		Mockito.when(
			baseBuild.getBuildURL()
		).thenReturn(
			buildURL
		);

		Mockito.when(
			baseBuild.getJobVariant()
		).thenReturn(
			jobVariant
		);

		baseBuild.saveBuildURLInBuildDatabase();

		if (saved) {
			Mockito.verify(
				buildDatabase
			).putProperty(
				BaseBuild.BUILD_URLS_PROPERTIES_KEY, jobVariant, buildURL, false
			);
		}
		else {
			Mockito.verifyNoInteractions(buildDatabase);
		}
	}

}