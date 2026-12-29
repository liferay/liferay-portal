/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URL;
import java.net.URLDecoder;

import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.http.client.utils.URIBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Peter Yoo
 */
public class JenkinsResultsParserUtilTest
	extends com.liferay.jenkins.results.parser.Test {

	@Test
	public void testBuildFormContent() {
		testEquals(
			"client_id=a%26b&grant_type=client_credentials",
			JenkinsResultsParserUtil.buildFormContent(
				_newParameters(
					"grant_type", "client_credentials", "client_id", "a&b")));
	}

	@Test
	public void testBuildFormContentWithReservedCharacters() {
		testEquals(
			"A=a%23b&B=a%26b&C=100%25+pass&D=a%3Db&E=a%2Bb&F=a+b",
			JenkinsResultsParserUtil.buildFormContent(
				_newParameters(
					"A", "a#b", "B", "a&b", "C", "100% pass", "D", "a=b", "E",
					"a+b", "F", "a b")));
	}

	@Test
	public void testBuildFormContentWithoutParameters() {
		testEquals(
			"",
			JenkinsResultsParserUtil.buildFormContent(Collections.emptyMap()));
		testEquals("", JenkinsResultsParserUtil.buildFormContent(null));
	}

	@Test
	public void testDecodeURLParameterPart() {
		testEquals(
			"100% pass",
			JenkinsResultsParserUtil.decodeURLParameterPart("100%25%20pass"));
		testEquals(
			"100%%20pass",
			JenkinsResultsParserUtil.decodeURLParameterPart("100%%20pass"));
		testEquals(
			"AWS & CI",
			JenkinsResultsParserUtil.decodeURLParameterPart("AWS%20%26%20CI"));
		testEquals(
			"PortalSmoke#Smoke",
			JenkinsResultsParserUtil.decodeURLParameterPart(
				"PortalSmoke%23Smoke"));
		testEquals(
			"a+b", JenkinsResultsParserUtil.decodeURLParameterPart("a%2Bb"));
		testEquals(
			"master",
			JenkinsResultsParserUtil.decodeURLParameterPart("master"));
	}

	@Test
	public void testEncodeLegacyURLPart() {
		testEquals(
			"!master", JenkinsResultsParserUtil.encodeLegacyURLPart("!master"));
		testEquals(
			"0%201%202", JenkinsResultsParserUtil.encodeLegacyURLPart("0 1 2"));
		testEquals(
			"100%%20pass",
			JenkinsResultsParserUtil.encodeLegacyURLPart("100% pass"));
		testEquals(
			"ABC%28123",
			JenkinsResultsParserUtil.encodeLegacyURLPart("ABC(123"));
		testEquals(
			"ABC%29123",
			JenkinsResultsParserUtil.encodeLegacyURLPart("ABC)123"));
		testEquals(
			"ABC%5B123",
			JenkinsResultsParserUtil.encodeLegacyURLPart("ABC[123"));
		testEquals(
			"ABC%5D123",
			JenkinsResultsParserUtil.encodeLegacyURLPart("ABC]123"));
		testEquals("a+b", JenkinsResultsParserUtil.encodeLegacyURLPart("a+b"));
	}

	@Test(timeout = 30000)
	public void testExecuteJenkinsScriptReadTimeout() throws Exception {
		try (ServerSocket serverSocket = _createServerSocket()) {
			int port = serverSocket.getLocalPort();

			long startTime = System.currentTimeMillis();

			String result = JenkinsResultsParserUtil.executeJenkinsScript(
				"localhost:" + port, "println 'hello'", true, 2000);

			long duration = System.currentTimeMillis() - startTime;

			testEquals(null, result);

			if (duration < 1500) {
				errorCollector.addError(
					new Throwable(
						JenkinsResultsParserUtil.combine(
							"The read timeout was not reached after ",
							JenkinsResultsParserUtil.toDurationString(
								duration))));
			}
		}
	}

	@Test
	public void testExpandSlaveRange() {
		testEquals(
			"cloud-10-50-0-151,cloud-10-50-0-152,cloud-10-50-0-153," +
				"cloud-10-50-0-154,cloud-10-50-0-155,cloud-10-50-0-156",
			JenkinsResultsParserUtil.expandSlaveRange(
				"cloud-10-50-0-151..156"));
		testEquals(
			"cloud-10-50-0-47,cloud-10-50-0-0,cloud-10-50-0-1," +
				"cloud-10-50-0-2,cloud-10-50-0-49,cloud-10-50-0-50",
			JenkinsResultsParserUtil.expandSlaveRange(
				"cloud-10-50-0-47, cloud-10-50-0-0..2, cloud-10-50-0-49..50"));
	}

	@Test
	public void testFetchBuildURL() throws Exception {
		String buildURL =
			"https://" + RandomTestUtil.randomString() + "/job/" +
				RandomTestUtil.randomString() + "/1/";

		_testFetchBuildURL(buildURL, buildURL);

		_testFetchBuildURL(null, "");
		_testFetchBuildURL(null, RandomTestUtil.randomString());

		_testFetchBuildURLJenkinsScript();

		JenkinsMaster jenkinsMaster = Mockito.mock(JenkinsMaster.class);
		String jobName = RandomTestUtil.randomString();

		for (long queueId : new long[] {0, -1, Long.MIN_VALUE}) {
			Assert.assertNull(
				JenkinsResultsParserUtil.fetchBuildURL(
					jobName, jenkinsMaster, queueId));
		}

		Assert.assertNull(
			JenkinsResultsParserUtil.fetchBuildURL("", jenkinsMaster, 1));
		Assert.assertNull(
			JenkinsResultsParserUtil.fetchBuildURL(jobName, null, 1));

		Mockito.verify(
			jenkinsMaster, Mockito.never()
		).getName();
	}

	@Test
	public void testFetchBuildURLFailure() throws Exception {
		JenkinsMaster jenkinsMaster = Mockito.mock(JenkinsMaster.class);

		try (ServerSocket serverSocket = _createServerSocket()) {
			Mockito.doReturn(
				"localhost:" + serverSocket.getLocalPort()
			).when(
				jenkinsMaster
			).getName();
		}

		String jobName = RandomTestUtil.randomString();

		Assert.assertThrows(
			IOException.class,
			() -> JenkinsResultsParserUtil.fetchBuildURL(
				jobName, jenkinsMaster, 1));

		Assert.assertNull(
			JenkinsResultsParserUtil.getBuildURL(jobName, jenkinsMaster, 1));
	}

	@Test
	public void testFixJSON() {
		testEquals("ABC&#09;123", JenkinsResultsParserUtil.fixJSON("ABC\t123"));
		testEquals("ABC&#34;123", JenkinsResultsParserUtil.fixJSON("ABC\"123"));
		testEquals("ABC&#39;123", JenkinsResultsParserUtil.fixJSON("ABC'123"));
		testEquals("ABC&#40;123", JenkinsResultsParserUtil.fixJSON("ABC(123"));
		testEquals("ABC&#41;123", JenkinsResultsParserUtil.fixJSON("ABC)123"));
		testEquals("ABC&#60;123", JenkinsResultsParserUtil.fixJSON("ABC<123"));
		testEquals("ABC&#62;123", JenkinsResultsParserUtil.fixJSON("ABC>123"));
		testEquals("ABC&#91;123", JenkinsResultsParserUtil.fixJSON("ABC[123"));
		testEquals("ABC&#92;123", JenkinsResultsParserUtil.fixJSON("ABC\\123"));
		testEquals("ABC&#93;123", JenkinsResultsParserUtil.fixJSON("ABC]123"));
		testEquals("ABC&#123;123", JenkinsResultsParserUtil.fixJSON("ABC{123"));
		testEquals("ABC&#125;123", JenkinsResultsParserUtil.fixJSON("ABC}123"));
		testEquals(
			"ABC<br />123", JenkinsResultsParserUtil.fixJSON("ABC\n123"));
	}

	@Test
	public void testGetCohortName() {
		Environment environment = mockEnvironment();

		Mockito.when(
			environment.doGet("JENKINS_URL")
		).thenReturn(
			"https://test-1-1.liferay.com"
		);

		testEquals("test-1", JenkinsResultsParserUtil.getCohortName());
	}

	@Test
	public void testGetGitHubApiSearchUrl() throws Exception {
		URL url = new URL(
			JenkinsResultsParserUtil.getGitHubApiSearchUrl(
				Arrays.asList("head:a&b#c", "is:pr")));

		Map<String, String> parameters =
			JenkinsResultsParserUtil.getQueryParameters(url.getQuery());

		testEquals("head:a&b#c is:pr", parameters.get("q"));
		testEquals(1, parameters.size());
	}

	@Test
	public void testGetGroovyStringExpression() {
		_testGetGroovyStringExpression("");
		_testGetGroovyStringExpression("$name");
		_testGetGroovyStringExpression("${name}");
		_testGetGroovyStringExpression("'");
		_testGetGroovyStringExpression("\"");
		_testGetGroovyStringExpression("\\'");
		_testGetGroovyStringExpression("\\\"");
		_testGetGroovyStringExpression("\u00e9\u65e5");
		_testGetGroovyStringExpression("line 1\nline 2");
		_testGetGroovyStringExpression(RandomTestUtil.randomString());
		_testGetGroovyStringExpression(_GROOVY_STRING);
	}

	@Test
	public void testGetJenkinsBuildQueueId() {
		testEquals(
			"0",
			String.valueOf(
				JenkinsResultsParserUtil.getJenkinsBuildQueueId(
					"https://test-1-1.liferay.com/job/test-job")));
		testEquals(
			"0",
			String.valueOf(
				JenkinsResultsParserUtil.getJenkinsBuildQueueId(null)));
		testEquals(
			"12345",
			String.valueOf(
				JenkinsResultsParserUtil.getJenkinsBuildQueueId(
					"https://test-1-1.liferay.com/queue/item/12345")));
		testEquals(
			"678",
			String.valueOf(
				JenkinsResultsParserUtil.getJenkinsBuildQueueId(
					"http://test-1-1/queue/item/678/")));
	}

	@Test
	public void testGetJenkinsLoadBalancerURL() {
		_setBuildProperty(
			"jenkins.load.balancer.url", "http://test-1-0/load_balancer");

		testEquals(
			"http://test-1-0/load_balancer",
			JenkinsResultsParserUtil.getJenkinsLoadBalancerURL());

		_setBuildProperty(
			"jenkins.load.balancer.url", RandomTestUtil.randomString());

		testEquals(
			"http://load-balancer/osb-jenkins-web/load_balancer",
			JenkinsResultsParserUtil.getJenkinsLoadBalancerURL());

		_setBuildProperty(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		testEquals(
			"http://load-balancer/osb-jenkins-web/load_balancer",
			JenkinsResultsParserUtil.getJenkinsLoadBalancerURL());
	}

	@Test
	public void testGetJenkinsTempMapURL() {
		_setBuildProperty(
			"jenkins.osb.jenkins.web.url", "http://test-1-0/osb-jenkins-web");

		testEquals(
			"http://test-1-0/osb-jenkins-web/map",
			JenkinsResultsParserUtil.getJenkinsTempMapURL());

		_setBuildProperty(
			"jenkins.osb.jenkins.web.url", RandomTestUtil.randomString());

		testEquals(
			"http://load-balancer/osb-jenkins-web/map",
			JenkinsResultsParserUtil.getJenkinsTempMapURL());

		_setBuildProperty(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		testEquals(
			"http://load-balancer/osb-jenkins-web/map",
			JenkinsResultsParserUtil.getJenkinsTempMapURL());
	}

	@Test
	public void testGetJobVariant() {
		String jobVariant = RandomTestUtil.randomString();

		_testGetJobVariant(jobVariant, "JOB_VARIANT", jobVariant);
		_testGetJobVariant("", "JENKINS_GITHUB_BRANCH_NAME", jobVariant);
	}

	@Test
	public void testGetLatestPortalBundleOverlaySHAShort() throws Exception {
		Properties buildProperties = new Properties();

		String s3BucketPath = "s3://" + RandomTestUtil.randomString();

		buildProperties.setProperty("cloud.ci.s3.bucket.path", s3BucketPath);
		buildProperties.setProperty(
			"cloud.ci.s3.bucket.persistent.resources.archives.path",
			s3BucketPath + "/persistent-resources");

		JenkinsResultsParserUtil.setBuildProperties(buildProperties);

		String basePortalBranchName = RandomTestUtil.randomString();

		String baseS3ObjectKey = _getRandomPortalBundleS3ObjectKey(
			basePortalBranchName);

		String overlayPortalBranchName = RandomTestUtil.randomString();

		String failedS3ObjectKey = _getPortalBundleOverlayS3ObjectKey(
			baseS3ObjectKey, overlayPortalBranchName,
			_getRandomPortalGitCommitShort());

		String otherOverlayS3ObjectKey = _getPortalBundleOverlayS3ObjectKey(
			baseS3ObjectKey, RandomTestUtil.randomString(),
			_getRandomPortalGitCommitShort());
		String pullRequestS3ObjectKey = JenkinsResultsParserUtil.combine(
			baseS3ObjectKey, "/", overlayPortalBranchName, "_",
			_getRandomPortalGitCommitShort(), "_",
			_getRandomPortalGitCommitShort());
		String reusedS3ObjectKey = _getPortalBundleOverlayS3ObjectKey(
			baseS3ObjectKey, overlayPortalBranchName,
			_getRandomPortalGitCommitShort());

		String successOverlaySHAShort = _getRandomPortalGitCommitShort();

		String successS3ObjectKey = _getPortalBundleOverlayS3ObjectKey(
			baseS3ObjectKey, overlayPortalBranchName, successOverlaySHAShort);

		Shell shell = mockShell();

		setShellCommandOutput(
			"aws s3 ls --recursive", shell,
			JenkinsResultsParserUtil.join(
				"\n",
				"2026-11-01 10:00:00       123 " + successS3ObjectKey +
					"/data.json.gz",
				"2026-11-02 10:00:00       123 " + failedS3ObjectKey +
					"/data.json.gz",
				"2026-11-03 10:00:00  99999999 " + successS3ObjectKey +
					"/liferay-portal-bundle-tomcat.tar.gz",
				"2026-11-04 10:00:00       123 " + baseS3ObjectKey +
					"/data.json.gz",
				"2026-11-05 10:00:00       123 " + otherOverlayS3ObjectKey +
					"/data.json.gz",
				"2026-11-06 10:00:00       123 " + pullRequestS3ObjectKey +
					"/data.json.gz",
				"2026-11-07 10:00:00       123 " + reusedS3ObjectKey +
					"/data.json.gz"));

		Map<String, JSONObject> dataJSONObjects = new HashMap<>();

		long reusedCompletedTime = RandomTestUtil.randomInt();

		dataJSONObjects.put(
			s3BucketPath + "/" + baseS3ObjectKey,
			new JSONObject(
			).put(
				"completed_time", reusedCompletedTime + 2
			).put(
				"status", "SUCCESS"
			));
		dataJSONObjects.put(
			s3BucketPath + "/" + failedS3ObjectKey,
			new JSONObject(
			).put(
				"completed_time", reusedCompletedTime + 2
			).put(
				"status", "FAILED"
			));
		dataJSONObjects.put(
			s3BucketPath + "/" + otherOverlayS3ObjectKey,
			new JSONObject(
			).put(
				"completed_time", reusedCompletedTime + 2
			).put(
				"status", "SUCCESS"
			));
		dataJSONObjects.put(
			s3BucketPath + "/" + pullRequestS3ObjectKey,
			new JSONObject(
			).put(
				"completed_time", reusedCompletedTime + 2
			).put(
				"status", "SUCCESS"
			));
		dataJSONObjects.put(
			s3BucketPath + "/" + reusedS3ObjectKey,
			new JSONObject(
			).put(
				"completed_time", reusedCompletedTime
			).put(
				"status", "SUCCESS"
			));
		dataJSONObjects.put(
			s3BucketPath + "/" + successS3ObjectKey,
			new JSONObject(
			).put(
				"completed_time", reusedCompletedTime + 1
			).put(
				"status", "SUCCESS"
			));

		try (MockedStatic<CloudBucketUtil> cloudBucketUtilMockedStatic =
				_mockCloudBucketUtil(dataJSONObjects)) {

			testEquals(
				successOverlaySHAShort,
				JenkinsResultsParserUtil.getLatestPortalBundleOverlaySHAShort(
					basePortalBranchName, overlayPortalBranchName));
		}

		Mockito.verify(
			shell
		).doExecute(
			Mockito.argThat(
				executionRequest -> hasCommand(
					executionRequest, "aws s3 ls --recursive",
					JenkinsResultsParserUtil.combine(
						s3BucketPath, "/persistent-resources/portal-bundle",
						"/", basePortalBranchName, "_")))
		);

		dataJSONObjects.clear();

		List<String> overlaySHAShorts = new ArrayList<>();
		List<String> s3FilesOutputLines = new ArrayList<>();

		for (int index = 0; index < 11; index++) {
			String overlaySHAShort = _getRandomPortalGitCommitShort();

			String s3ObjectKey = _getPortalBundleOverlayS3ObjectKey(
				baseS3ObjectKey, overlayPortalBranchName, overlaySHAShort);

			dataJSONObjects.put(
				s3BucketPath + "/" + s3ObjectKey,
				new JSONObject(
				).put(
					"completed_time",
					reusedCompletedTime + Math.max(0, index - 8)
				).put(
					"status", "SUCCESS"
				));

			overlaySHAShorts.add(overlaySHAShort);
			s3FilesOutputLines.add(
				JenkinsResultsParserUtil.combine(
					"2026-11-", String.valueOf(20 - index),
					" 10:00:00       123 ", s3ObjectKey, "/data.json.gz"));
		}

		setShellCommandOutput(
			"aws s3 ls --recursive", shell,
			JenkinsResultsParserUtil.join("\n", s3FilesOutputLines));

		try (MockedStatic<CloudBucketUtil> cloudBucketUtilMockedStatic =
				_mockCloudBucketUtil(dataJSONObjects)) {

			testEquals(
				overlaySHAShorts.get(9),
				JenkinsResultsParserUtil.getLatestPortalBundleOverlaySHAShort(
					basePortalBranchName, overlayPortalBranchName));
		}

		setShellCommandOutput("aws s3 ls --recursive", shell, "");

		testEquals(
			null,
			JenkinsResultsParserUtil.getLatestPortalBundleOverlaySHAShort(
				basePortalBranchName, overlayPortalBranchName));
	}

	@Test
	public void testGetLatestPortalBundleS3ObjectPath() throws Exception {
		Properties buildProperties = new Properties();

		String s3BucketPath = "s3://" + RandomTestUtil.randomString();

		buildProperties.setProperty("cloud.ci.s3.bucket.path", s3BucketPath);
		buildProperties.setProperty(
			"cloud.ci.s3.bucket.persistent.resources.archives.path",
			s3BucketPath + "/persistent-resources");

		JenkinsResultsParserUtil.setBuildProperties(buildProperties);

		String portalBranchName = RandomTestUtil.randomString();

		String failedS3ObjectKey = _getRandomPortalBundleS3ObjectKey(
			portalBranchName);
		String noGitCommitS3ObjectKey = _getRandomPortalBundleS3ObjectKey(
			portalBranchName);
		String pullRequestS3ObjectKey = JenkinsResultsParserUtil.combine(
			"persistent-resources/portal-bundle", "/", portalBranchName, "_",
			_getRandomPortalGitCommitShort(), "_",
			_getRandomPortalGitCommitShort());
		String reusedS3ObjectKey = _getRandomPortalBundleS3ObjectKey(
			portalBranchName);

		String successS3ObjectKey = _getRandomPortalBundleS3ObjectKey(
			portalBranchName);

		String privateS3ObjectKey = JenkinsResultsParserUtil.combine(
			successS3ObjectKey, "/", RandomTestUtil.randomString(), "_",
			_getRandomPortalGitCommitShort(), "_",
			_getRandomPortalGitCommitShort());

		Shell shell = mockShell();

		setShellCommandOutput(
			"aws s3 ls --recursive", shell,
			JenkinsResultsParserUtil.join(
				"\n",
				"2026-11-01 10:00:00       123 " + successS3ObjectKey +
					"/data.json.gz",
				"2026-11-02 10:00:00       123 " + noGitCommitS3ObjectKey +
					"/data.json.gz",
				"2026-11-03 10:00:00       123 " + failedS3ObjectKey +
					"/data.json.gz",
				"2026-11-04 10:00:00  99999999 " + successS3ObjectKey +
					"/liferay-portal-bundle-tomcat.tar.gz",
				"2026-11-05 10:00:00       123 " + privateS3ObjectKey +
					"/data.json.gz",
				"2026-11-06 10:00:00       123 " + pullRequestS3ObjectKey +
					"/data.json.gz",
				"2026-11-07 10:00:00       123 " + reusedS3ObjectKey +
					"/data.json.gz"));

		Map<String, JSONObject> dataJSONObjects = new HashMap<>();

		long reusedCompletedTime = RandomTestUtil.randomInt();

		dataJSONObjects.put(
			s3BucketPath + "/" + failedS3ObjectKey,
			new JSONObject(
			).put(
				"completed_time", reusedCompletedTime + 2
			).put(
				"portal_git_commit", RandomTestUtil.randomSHA()
			).put(
				"status", "FAILED"
			));
		dataJSONObjects.put(
			s3BucketPath + "/" + noGitCommitS3ObjectKey,
			new JSONObject(
			).put(
				"completed_time", reusedCompletedTime + 2
			).put(
				"status", "SUCCESS"
			));
		dataJSONObjects.put(
			s3BucketPath + "/" + privateS3ObjectKey,
			new JSONObject(
			).put(
				"completed_time", reusedCompletedTime + 2
			).put(
				"portal_git_commit", RandomTestUtil.randomSHA()
			).put(
				"status", "SUCCESS"
			));
		dataJSONObjects.put(
			s3BucketPath + "/" + pullRequestS3ObjectKey,
			new JSONObject(
			).put(
				"completed_time", reusedCompletedTime + 2
			).put(
				"portal_git_commit", RandomTestUtil.randomSHA()
			).put(
				"status", "SUCCESS"
			));
		dataJSONObjects.put(
			s3BucketPath + "/" + reusedS3ObjectKey,
			new JSONObject(
			).put(
				"completed_time", reusedCompletedTime
			).put(
				"portal_git_commit", RandomTestUtil.randomSHA()
			).put(
				"status", "SUCCESS"
			));
		dataJSONObjects.put(
			s3BucketPath + "/" + successS3ObjectKey,
			new JSONObject(
			).put(
				"completed_time", reusedCompletedTime + 1
			).put(
				"portal_git_commit", RandomTestUtil.randomSHA()
			).put(
				"status", "SUCCESS"
			));

		try (MockedStatic<CloudBucketUtil> cloudBucketUtilMockedStatic =
				_mockCloudBucketUtil(dataJSONObjects)) {

			testEquals(
				s3BucketPath + "/" + successS3ObjectKey,
				JenkinsResultsParserUtil.getLatestPortalBundleS3ObjectPath(
					portalBranchName));
		}

		Mockito.verify(
			shell
		).doExecute(
			Mockito.argThat(
				executionRequest -> hasCommand(
					executionRequest, "aws s3 ls --recursive",
					JenkinsResultsParserUtil.combine(
						s3BucketPath, "/persistent-resources/portal-bundle",
						"/", portalBranchName, "_")))
		);

		dataJSONObjects.clear();

		List<String> s3FilesOutputLines = new ArrayList<>();
		List<String> s3ObjectKeys = new ArrayList<>();

		for (int index = 0; index < 11; index++) {
			String s3ObjectKey = _getRandomPortalBundleS3ObjectKey(
				portalBranchName);

			dataJSONObjects.put(
				s3BucketPath + "/" + s3ObjectKey,
				new JSONObject(
				).put(
					"completed_time",
					reusedCompletedTime + Math.max(0, index - 8)
				).put(
					"portal_git_commit", RandomTestUtil.randomSHA()
				).put(
					"status", "SUCCESS"
				));

			s3ObjectKeys.add(s3ObjectKey);
			s3FilesOutputLines.add(
				JenkinsResultsParserUtil.combine(
					"2026-11-", String.valueOf(20 - index),
					" 10:00:00       123 ", s3ObjectKey, "/data.json.gz"));
		}

		setShellCommandOutput(
			"aws s3 ls --recursive", shell,
			JenkinsResultsParserUtil.join("\n", s3FilesOutputLines));

		try (MockedStatic<CloudBucketUtil> cloudBucketUtilMockedStatic =
				_mockCloudBucketUtil(dataJSONObjects)) {

			testEquals(
				s3BucketPath + "/" + s3ObjectKeys.get(9),
				JenkinsResultsParserUtil.getLatestPortalBundleS3ObjectPath(
					portalBranchName));
		}

		setShellCommandOutput("aws s3 ls --recursive", shell, "");

		testEquals(
			null,
			JenkinsResultsParserUtil.getLatestPortalBundleS3ObjectPath(
				portalBranchName));
	}

	@Test
	public void testGetLocalURL() {
		testEquals(
			"http://test-1-20/ABC?123=456&xyz=abc",
			JenkinsResultsParserUtil.getLocalURL(
				"https://test-1-20.liferay.com/ABC?123=456&xyz=abc"));
		testEquals(
			"http://test-4-1/ABC?123=456&xyz=abc",
			JenkinsResultsParserUtil.getLocalURL(
				"http://test-4-1/ABC?123=456&xyz=abc"));
		testEquals(
			"http://mirrors.lax.liferay.com/files.liferay.com/private/",
			JenkinsResultsParserUtil.getLocalURL(
				"http://mirrors.lax.liferay.com/files.liferay.com/private/"));
		testEquals(
			"http://mirrors.lax.liferay.com/files.liferay.com/private/",
			JenkinsResultsParserUtil.getLocalURL(
				"http://mirrors.dlc.liferay.com/files.liferay.com/private/"));
		testEquals(
			"http://mirrors.lax.liferay.com/files.liferay.com/private/",
			JenkinsResultsParserUtil.getLocalURL(
				"http://mirrors/files.liferay.com/private/"));
		testEquals(
			"http://mirrors.lax.liferay.com/files.liferay.com/private/",
			JenkinsResultsParserUtil.getLocalURL(
				"https://files.liferay.com/private/"));
		testEquals(
			"http://mirrors.lax.liferay.com/releases.liferay.com/portal/",
			JenkinsResultsParserUtil.getLocalURL(
				"http://mirrors.lax.liferay.com/releases.liferay.com/portal/"));
		testEquals(
			"http://mirrors.lax.liferay.com/releases.liferay.com/portal/",
			JenkinsResultsParserUtil.getLocalURL(
				"http://mirrors.dlc.liferay.com/releases.liferay.com/portal/"));
		testEquals(
			"http://mirrors.lax.liferay.com/releases.liferay.com/portal/",
			JenkinsResultsParserUtil.getLocalURL(
				"http://mirrors/releases.liferay.com/portal/"));
		testEquals(
			"http://mirrors.lax.liferay.com/releases.liferay.com/portal/",
			JenkinsResultsParserUtil.getLocalURL(
				"https://releases.liferay.com/portal/"));
	}

	@Test
	public void testGetMessage() {
		testEquals(
			"java.io.IOException",
			JenkinsResultsParserUtil.getMessage(new IOException()));

		String message = RandomTestUtil.randomString();

		testEquals(
			message,
			JenkinsResultsParserUtil.getMessage(new IOException(message)));
	}

	@Test
	public void testGetMostAvailableMasterURL() throws Exception {
		Properties buildProperties = new Properties();

		buildProperties.setProperty(
			"jenkins.load.balancer.url", "http://test-1-0/load_balancer");

		JenkinsResultsParserUtil.setBuildProperties(buildProperties);

		mockURLReaders();

		JSONObject jsonObject = new JSONObject();

		jsonObject.put("mostAvailableMasterURL", "http://test-1-2");

		setURLReaderOutput(
			jsonObject.toString(),
			JenkinsResultsParserUtil.combine(
				"?baseInvocationURL=http%3A%2F%2Ftest-1%3Fa%3D1%26b%3D2",
				"&blacklist=test-1-1%2Ctest-1-3&invokedJobBatchSize=2",
				"&jobName=test%25job"));

		testEquals(
			"http://test-1-2",
			JenkinsResultsParserUtil.getMostAvailableMasterURL(
				"http://test-1?a=1&b=2", "test-1-1,test-1-3", 2, "test%job"));
	}

	@Test
	public void testGetPortalBundleGitCommit() {
		Map<String, JSONObject> dataJSONObjects = new HashMap<>();

		String noGitCommitPortalBundleS3ObjectPath =
			"s3://" + RandomTestUtil.randomString();

		dataJSONObjects.put(
			noGitCommitPortalBundleS3ObjectPath, new JSONObject());

		String portalBundleS3ObjectPath =
			"s3://" + RandomTestUtil.randomString();
		String portalGitCommit = RandomTestUtil.randomSHA();

		dataJSONObjects.put(
			portalBundleS3ObjectPath,
			new JSONObject(
			).put(
				"portal_git_commit", portalGitCommit
			));

		try (MockedStatic<CloudBucketUtil> cloudBucketUtilMockedStatic =
				_mockCloudBucketUtil(dataJSONObjects)) {

			testEquals(
				null,
				JenkinsResultsParserUtil.getPortalBundleGitCommit(
					"s3://" + RandomTestUtil.randomString()));
			testEquals(
				null,
				JenkinsResultsParserUtil.getPortalBundleGitCommit(
					noGitCommitPortalBundleS3ObjectPath));
			testEquals(
				portalGitCommit,
				JenkinsResultsParserUtil.getPortalBundleGitCommit(
					portalBundleS3ObjectPath));
		}
	}

	@Test
	public void testGetPortalBundleS3ObjectPath() throws Exception {
		Properties buildProperties = new Properties();

		String archivesPath = "s3://" + RandomTestUtil.randomString();

		buildProperties.setProperty(
			"cloud.ci.s3.bucket.persistent.resources.archives.path",
			archivesPath);

		JenkinsResultsParserUtil.setBuildProperties(buildProperties);

		String portalBranchName = RandomTestUtil.randomString();
		String portalGitCommit = RandomTestUtil.randomSHA();

		Map<String, JSONObject> dataJSONObjects = new HashMap<>();

		try (MockedStatic<CloudBucketUtil> cloudBucketUtilMockedStatic =
				_mockCloudBucketUtil(dataJSONObjects)) {

			testEquals(
				null,
				JenkinsResultsParserUtil.getPortalBundleS3ObjectPath(
					portalBranchName, null));
			testEquals(
				null,
				JenkinsResultsParserUtil.getPortalBundleS3ObjectPath(
					portalBranchName, portalGitCommit));
			testEquals(
				null,
				JenkinsResultsParserUtil.getPortalBundleS3ObjectPath(
					portalBranchName, portalGitCommit.substring(0, 6)));

			String portalGitCommitShort = portalGitCommit.substring(0, 7);

			String portalBundleS3ObjectPath = JenkinsResultsParserUtil.combine(
				archivesPath, "/portal-bundle", "/", portalBranchName, "_",
				portalGitCommitShort, "_", portalGitCommitShort);

			dataJSONObjects.put(
				portalBundleS3ObjectPath,
				new JSONObject(
				).put(
					"status", "FAILED"
				));

			testEquals(
				null,
				JenkinsResultsParserUtil.getPortalBundleS3ObjectPath(
					portalBranchName, portalGitCommit));

			dataJSONObjects.put(
				portalBundleS3ObjectPath,
				new JSONObject(
				).put(
					"status", "SUCCESS"
				));

			testEquals(
				portalBundleS3ObjectPath,
				JenkinsResultsParserUtil.getPortalBundleS3ObjectPath(
					portalBranchName, portalGitCommit));

			dataJSONObjects.put(
				portalBundleS3ObjectPath,
				new JSONObject(
				).put(
					"portal_git_commit", portalGitCommit
				).put(
					"status", "SUCCESS"
				));

			testEquals(
				portalBundleS3ObjectPath,
				JenkinsResultsParserUtil.getPortalBundleS3ObjectPath(
					portalBranchName, portalGitCommit));

			dataJSONObjects.put(
				portalBundleS3ObjectPath,
				new JSONObject(
				).put(
					"portal_git_commit", RandomTestUtil.randomSHA()
				).put(
					"status", "SUCCESS"
				));

			testEquals(
				null,
				JenkinsResultsParserUtil.getPortalBundleS3ObjectPath(
					portalBranchName, portalGitCommit));
		}
	}

	@Test
	public void testGetProperty() {
		Properties properties = new Properties();

		properties.setProperty("base", "0");
		properties.setProperty("base[opt0]", "1");
		properties.setProperty("base[opt0][opt2]", "2");
		properties.setProperty("base[opt0][opt3]", "3");
		properties.setProperty("base[opt1]", "4");
		properties.setProperty("base0[opt[0]]", "5");
		properties.setProperty("base0[opt[1][1][1]]", "6");
		properties.setProperty("base0[opt[1][1][1]][opt[2][2][2]]", "7");
		properties.setProperty("base1[opt1]", "8");
		properties.setProperty("base1[opt1][opt2]", "");

		_testGetProperty("0", properties, "base");
		_testGetProperty(null, properties, "invalid");
		_testGetProperty("1", properties, "base", "opt0", "invalid");
		_testGetProperty("2", properties, "base[opt0]", "opt2");
		_testGetProperty("3", properties, "base", "opt0", "opt3");
		_testGetProperty("4", properties, "base", "opt1", null, "invalid");
		_testGetProperty("5", properties, "base0", "opt[0]");
		_testGetProperty("6", properties, "base0", "opt[1][1][1]", "invalid");
		_testGetProperty(
			"7", properties, "base0", "opt[2][2][2]", "invalid", "opt[1][1][1]",
			null);
		_testGetProperty("", properties, "base1", "opt1", "opt2");

		testEquals(
			"1",
			JenkinsResultsParserUtil.getProperty(properties, "base[opt0]"));
		testEquals(
			"1",
			JenkinsResultsParserUtil.getProperty(
				properties, "base[opt0]", true, "invalid"));
		testEquals(
			null,
			JenkinsResultsParserUtil.getProperty(
				properties, "base[opt0]", false, "invalid"));
	}

	@Test
	public void testGetPropertyName() {
		Properties properties = new Properties();

		properties.setProperty("base", "0");
		properties.setProperty("base[opt0]", "1");
		properties.setProperty("base[opt0][opt2]", "2");
		properties.setProperty("base[opt0][opt3]", "3");
		properties.setProperty("base[opt1]", "4");
		properties.setProperty("base0[opt[0]]", "5");
		properties.setProperty("base0[opt[1][1][1]]", "6");
		properties.setProperty("base0[opt[1][1][1]][opt[2][2][2]]", "7");
		properties.setProperty("base1[opt1]", "8");
		properties.setProperty("base1[opt1][opt2]", "");

		_testGetPropertyName("base", "0", properties, "base");
		_testGetPropertyName("invalid", null, properties, "invalid");
		_testGetPropertyName(
			"base[opt0]", "1", properties, "base", "opt0", "invalid");
		_testGetPropertyName(
			"base[opt0][opt2]", "2", properties, "base[opt0]", "opt2");
		_testGetPropertyName(
			"base[opt0][opt3]", "3", properties, "base", "opt0", "opt3");
		_testGetPropertyName(
			"base[opt1]", "4", properties, "base", "opt1", null, "invalid");
		_testGetPropertyName(
			"base0[opt[0]]", "5", properties, "base0", "opt[0]");
		_testGetPropertyName(
			"base0[opt[1][1][1]]", "6", properties, "base0", "opt[1][1][1]",
			"invalid");
		_testGetPropertyName(
			"base0[opt[1][1][1]][opt[2][2][2]]", "7", properties, "base0",
			"opt[2][2][2]", "invalid", "opt[1][1][1]", null);
		_testGetPropertyName(
			"base1[opt1][opt2]", "", properties, "base1", "opt1", "opt2");
	}

	@Test
	public void testGetPropertyNameWithWildcards() {
		Properties properties = new Properties();

		properties.setProperty("build.caching.enabled", "false");
		properties.setProperty(
			"build.caching.enabled[test-portal-acceptance-pullrequest(*)]",
			"true");
		properties.setProperty(
			"build.caching.enabled[test-portal-acceptance-pullrequest(master)]",
			"false");

		_testGetPropertyName(
			"build.caching.enabled", "false", properties,
			"build.caching.enabled", "test-portal-source-format");
		_testGetPropertyName(
			"build.caching.enabled[test-portal-acceptance-pullrequest(*)]",
			"true", properties, "build.caching.enabled",
			"test-portal-acceptance-pullrequest(ee-7.4.x)");
		_testGetPropertyName(
			"build.caching.enabled[test-portal-acceptance-pullrequest(master)]",
			"false", properties, "build.caching.enabled",
			"test-portal-acceptance-pullrequest(master)");
	}

	@Test
	public void testGetPropertyWithBuildAwsProperties() {
		Properties properties = _getBuildAwsProperties();

		_testGetProperty(
			"false", properties, "binaries.cache.enabled",
			"forward-pullrequest");
		_testGetProperty(
			"true", properties, "binaries.cache.enabled",
			"test-portal-release");
		_testGetProperty(
			"false", properties, "binaries.cache.enabled",
			"test-portal-source-format");
		_testGetProperty(
			"false", properties, "build.caching.enabled",
			"forward-pullrequest");
		_testGetProperty(
			"false", properties, "build.caching.enabled",
			"merge-central-subrepository");
		_testGetProperty(
			"true", properties, "build.caching.enabled",
			"test-portal-fixpack-release");
		_testGetProperty(
			"true", properties, "build.caching.enabled",
			"test-portal-hotfix-release");
		_testGetProperty(
			"true", properties, "build.caching.enabled", "test-portal-release");
		_testGetProperty(
			"false", properties, "build.caching.enabled",
			"test-portal-source-format");
		_testGetProperty(
			"false", properties, "git.archive.enabled", "forward-pullrequest");
		_testGetProperty(
			"false", properties, "git.archive.enabled",
			"merge-portal-subrepository");
		_testGetProperty(
			"true", properties, "git.archive.enabled", "test-portal-release");
		_testGetProperty(
			"false", properties, "git.archive.enabled",
			"test-portal-source-format");
	}

	@Test
	public void testGetQueryParametersWithBuiltURL() throws Exception {
		Map<String, String> parameters = _newParameters(
			"A", "a#b", "B", "a&b", "C", "100% pass", "D", "a=b", "E", "a+b",
			"F", "a b", "G a", "name with a space");

		URIBuilder uriBuilder = JenkinsResultsParserUtil.newURIBuilder(
			"http://" + RandomTestUtil.randomString(), parameters);

		URL url = new URL(uriBuilder.toString());

		testEquals(
			parameters,
			JenkinsResultsParserUtil.getQueryParameters(url.getQuery()));
	}

	@Test
	public void testGetQueryParametersWithEmptyAndValuelessParameters() {
		Map<String, String> parameters =
			JenkinsResultsParserUtil.getQueryParameters(
				"AXIS_VARIABLE=&pretty");

		testEquals("", parameters.get("AXIS_VARIABLE"));
		testEquals(null, parameters.get("pretty"));
		testEquals(2, parameters.size());
	}

	@Test
	public void testGetQueryParametersWithInvalidEscape() {
		Map<String, String> parameters =
			JenkinsResultsParserUtil.getQueryParameters(
				"PORTAL_BUILD_NOTES=100% pass");

		testEquals("100% pass", parameters.get("PORTAL_BUILD_NOTES"));
		testEquals(1, parameters.size());
	}

	@Test
	public void testGetQueryParametersWithNestedURL() {
		Map<String, String> parameters =
			JenkinsResultsParserUtil.getQueryParameters(
				JenkinsResultsParserUtil.combine(
					"JOB_VARIANT=functional&PARENT_BUILD_URL=",
					"http%3A%2F%2Ftest-1-1%2Fjob%2Fy%2F1%2F"));

		testEquals("functional", parameters.get("JOB_VARIANT"));
		testEquals(
			"http://test-1-1/job/y/1/", parameters.get("PARENT_BUILD_URL"));
		testEquals(2, parameters.size());
	}

	@Test
	public void testGetQueryParametersWithRawNumberSign() {
		Map<String, String> parameters =
			JenkinsResultsParserUtil.getQueryParameters(
				"A=PortalSmoke#Smoke&B=1");

		testEquals("PortalSmoke#Smoke", parameters.get("A"));
		testEquals("1", parameters.get("B"));
		testEquals(2, parameters.size());
	}

	@Test
	public void testGetQueryParametersWithRepeatedName() {
		Map<String, String> parameters =
			JenkinsResultsParserUtil.getQueryParameters("V=1&V=2");

		testEquals("1", parameters.get("V"));
		testEquals(1, parameters.size());
	}

	@Test
	public void testGetQueryParametersWithReservedCharacters() {
		Map<String, String> parameters =
			JenkinsResultsParserUtil.getQueryParameters(
				JenkinsResultsParserUtil.combine(
					"A=PortalSmoke%23Smoke&B=AWS%20%26%20CI&C=a%3Db&D=a%2Bb&",
					"E=a+b&F=100%25%20pass"));

		testEquals("PortalSmoke#Smoke", parameters.get("A"));
		testEquals("AWS & CI", parameters.get("B"));
		testEquals("a=b", parameters.get("C"));
		testEquals("a+b", parameters.get("D"));
		testEquals("a b", parameters.get("E"));
		testEquals("100% pass", parameters.get("F"));
		testEquals(6, parameters.size());
	}

	@Test
	public void testGetQueryParametersWithoutQueryString() {
		Map<String, String> emptyParameters =
			JenkinsResultsParserUtil.getQueryParameters("");

		testEquals(0, emptyParameters.size());

		Map<String, String> nullParameters =
			JenkinsResultsParserUtil.getQueryParameters(null);

		testEquals(0, nullParameters.size());
	}

	@Test
	public void testGetRemoteURL() {
		testEquals(
			"https://test-1-20.liferay.com/ABC?123=456&xyz=abc",
			JenkinsResultsParserUtil.getRemoteURL(
				"http://test-1-20/ABC?123=456&xyz=abc"));
		testEquals(
			"https://test-4-1.liferay.com/ABC?123=456&xyz=abc",
			JenkinsResultsParserUtil.getRemoteURL(
				"https://test-4-1.liferay.com/ABC?123=456&xyz=abc"));
		testEquals(
			"https://files.liferay.com/private/",
			JenkinsResultsParserUtil.getRemoteURL(
				"http://mirrors.lax.liferay.com/files.liferay.com/private/"));
		testEquals(
			"https://files.liferay.com/private/",
			JenkinsResultsParserUtil.getRemoteURL(
				"http://mirrors.dlc.liferay.com/files.liferay.com/private/"));
		testEquals(
			"https://files.liferay.com/private/",
			JenkinsResultsParserUtil.getRemoteURL(
				"http://mirrors/files.liferay.com/private/"));
		testEquals(
			"https://files.liferay.com/private/",
			JenkinsResultsParserUtil.getRemoteURL(
				"https://files.liferay.com/private/"));
		testEquals(
			"https://releases.liferay.com/portal/",
			JenkinsResultsParserUtil.getRemoteURL(
				"http://mirrors.lax.liferay.com/releases.liferay.com/portal/"));
		testEquals(
			"https://releases.liferay.com/portal/",
			JenkinsResultsParserUtil.getRemoteURL(
				"http://mirrors.dlc.liferay.com/releases.liferay.com/portal/"));
		testEquals(
			"https://releases.liferay.com/portal/",
			JenkinsResultsParserUtil.getRemoteURL(
				"http://mirrors/releases.liferay.com/portal/"));
		testEquals(
			"https://releases.liferay.com/portal/",
			JenkinsResultsParserUtil.getRemoteURL(
				"https://releases.liferay.com/portal/"));
	}

	@Test
	public void testGetThreadDump() {
		String threadDump = JenkinsResultsParserUtil.getThreadDump();

		Assert.assertTrue(
			threadDump.contains(
				"JenkinsResultsParserUtilTest.testGetThreadDump"));

		Thread currentThread = Thread.currentThread();

		Assert.assertTrue(
			threadDump.contains(
				JenkinsResultsParserUtil.combine(
					"\"", currentThread.getName(), "\"")));
	}

	@Test(timeout = 30000)
	public void testGetThreadDumpBlockedThread() throws Exception {
		String lockOwnerThreadName = "lock-owner";
		String lockWaiterThreadName = "lock-waiter";

		Object lock = new Object();

		CountDownLatch holdCountDownLatch = new CountDownLatch(1);
		CountDownLatch lockedCountDownLatch = new CountDownLatch(1);

		Thread lockOwnerThread = new Thread(
			() -> {
				synchronized (lock) {
					lockedCountDownLatch.countDown();

					try {
						holdCountDownLatch.await();
					}
					catch (InterruptedException interruptedException) {
						throw new RuntimeException(interruptedException);
					}
				}
			},
			lockOwnerThreadName);

		Thread lockWaiterThread = new Thread(
			() -> {
				synchronized (lock) {
				}
			},
			lockWaiterThreadName);

		try {
			lockOwnerThread.start();

			lockedCountDownLatch.await();

			lockWaiterThread.start();

			while (lockWaiterThread.getState() != Thread.State.BLOCKED) {
				JenkinsResultsParserUtil.sleep(10);
			}

			String threadDump = JenkinsResultsParserUtil.getThreadDump();

			String lockWaiterThreadDumpEntry = _getThreadDumpEntry(
				threadDump, lockWaiterThreadName);

			Assert.assertTrue(lockWaiterThreadDumpEntry.contains("BLOCKED"));

			Assert.assertTrue(
				lockWaiterThreadDumpEntry.contains(
					JenkinsResultsParserUtil.combine(
						" on ", Object.class.getName(), "@",
						Integer.toHexString(System.identityHashCode(lock)))));

			Assert.assertTrue(
				lockWaiterThreadDumpEntry.contains(
					JenkinsResultsParserUtil.combine(
						"owned by \"", lockOwnerThreadName, "\"")));

			String lockOwnerThreadDumpEntry = _getThreadDumpEntry(
				threadDump, lockOwnerThreadName);

			Assert.assertTrue(lockOwnerThreadDumpEntry.contains("- locked"));
		}
		finally {
			holdCountDownLatch.countDown();

			lockOwnerThread.join();

			lockWaiterThread.join();
		}
	}

	@Test(timeout = 30000)
	public void testGetThreadDumpDeadlockedThreads() throws Exception {
		String threadName0 = "deadlock-0";
		String threadName1 = "deadlock-1";

		ReentrantLock reentrantLock0 = new ReentrantLock();
		ReentrantLock reentrantLock1 = new ReentrantLock();

		CountDownLatch bothLockedCountDownLatch = new CountDownLatch(2);
		CountDownLatch proceedCountDownLatch = new CountDownLatch(1);

		Thread thread0 = new Thread(
			() -> _awaitDeadlock(
				bothLockedCountDownLatch, reentrantLock0, proceedCountDownLatch,
				reentrantLock1),
			threadName0);

		Thread thread1 = new Thread(
			() -> _awaitDeadlock(
				bothLockedCountDownLatch, reentrantLock1, proceedCountDownLatch,
				reentrantLock0),
			threadName1);

		thread0.setDaemon(true);
		thread1.setDaemon(true);

		try {
			thread0.start();
			thread1.start();

			bothLockedCountDownLatch.await();

			proceedCountDownLatch.countDown();

			String threadDump = JenkinsResultsParserUtil.getThreadDump();

			for (int i = 0; i < 500; i++) {
				if (threadDump.contains(" deadlocked threads:")) {
					break;
				}

				JenkinsResultsParserUtil.sleep(10);

				threadDump = JenkinsResultsParserUtil.getThreadDump();
			}

			Assert.assertTrue(threadDump.contains(" deadlocked threads:"));

			String deadlockSection = threadDump.substring(
				threadDump.indexOf(" deadlocked threads:"));

			Assert.assertTrue(
				deadlockSection.contains(
					JenkinsResultsParserUtil.combine("\"", threadName0, "\"")));

			Assert.assertTrue(
				deadlockSection.contains(
					JenkinsResultsParserUtil.combine("\"", threadName1, "\"")));

			String threadDumpEntry = _getThreadDumpEntry(
				threadDump, threadName0);

			Assert.assertTrue(
				threadDumpEntry.contains("\tLocked synchronizers:\n"));
		}
		finally {
			thread0.interrupt();
			thread1.interrupt();

			thread0.join();
			thread1.join();
		}
	}

	@Test(timeout = 30000)
	public void testGetThreadDumpTruncatedStack() throws Exception {
		String threadName = "deep-stack";

		CountDownLatch deepStackCountDownLatch = new CountDownLatch(1);
		CountDownLatch holdCountDownLatch = new CountDownLatch(1);

		Object lock = new Object();

		Thread thread = new Thread(
			() -> {
				synchronized (lock) {
					_buildDeepStack(
						deepStackCountDownLatch, 60, holdCountDownLatch);
				}
			},
			threadName);

		thread.setDaemon(true);

		try {
			thread.start();

			deepStackCountDownLatch.await();

			int stackTraceElementsCount = 0;

			String threadDumpEntry = _getThreadDumpEntry(
				JenkinsResultsParserUtil.getThreadDump(), threadName);

			for (String line : threadDumpEntry.split("\n")) {
				if (!line.startsWith("\tat ")) {
					continue;
				}

				stackTraceElementsCount++;
			}

			Assert.assertEquals(40, stackTraceElementsCount);

			Assert.assertTrue(threadDumpEntry.contains("\t...\n\t- locked "));
		}
		finally {
			holdCountDownLatch.countDown();

			thread.join();
		}
	}

	@Test
	public void testInvokeJenkinsBuild() throws Exception {
		Environment environment = mockEnvironment();

		Mockito.when(
			environment.doGet("MASTER_NETWORK_NAME")
		).thenReturn(
			"aws-network"
		);

		Properties buildProperties = new Properties();

		buildProperties.setProperty(
			"jenkins.admin.user.name", RandomTestUtil.randomString());
		buildProperties.setProperty(
			"jenkins.admin.user.token", RandomTestUtil.randomString());

		JenkinsResultsParserUtil.setBuildProperties(buildProperties);

		mockURLReaders();

		Mockito.doReturn(
			"https://test-1-1.liferay.com/queue/item/12345"
		).when(
			getStreamURLReader()
		).doGetResponseHeader(
			Mockito.eq("Location"), Mockito.any(), Mockito.any(), Mockito.any(),
			Mockito.any(), Mockito.anyInt(), Mockito.anyString()
		);

		JenkinsMaster jenkinsMaster = Mockito.mock(JenkinsMaster.class);

		Mockito.when(
			jenkinsMaster.getRemoteURL()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		testEquals(
			"12345",
			String.valueOf(
				JenkinsResultsParserUtil.invokeJenkinsBuild(
					jenkinsMaster, "test-job", new HashMap<>())));
	}

	@Test(timeout = 30000)
	public void testInvokeJenkinsBuildReadTimeout() throws Exception {
		try (ServerSocket serverSocket = _createServerSocket()) {
			JenkinsMaster jenkinsMaster = Mockito.mock(JenkinsMaster.class);

			Mockito.when(
				jenkinsMaster.getRemoteURL()
			).thenReturn(
				"http://localhost:" + serverSocket.getLocalPort() + "/"
			);

			long startTime = System.currentTimeMillis();

			try {
				JenkinsResultsParserUtil.invokeJenkinsBuild(
					jenkinsMaster, "test-job", new HashMap<>(), 2000);

				errorCollector.addError(
					new Throwable("A RuntimeException was not thrown"));
			}
			catch (RuntimeException runtimeException) {
			}

			long duration = System.currentTimeMillis() - startTime;

			if (duration < 1500) {
				errorCollector.addError(
					new Throwable(
						JenkinsResultsParserUtil.combine(
							"The read timeout was not reached after ",
							JenkinsResultsParserUtil.toDurationString(
								duration))));
			}
		}
	}

	@Test
	public void testIsBuildCachingEnabledCloudCINode() {
		Environment environment = mockEnvironment();

		JenkinsResultsParserUtil.clearCache();

		Mockito.when(
			environment.doGet("BUILD_CACHING_ENABLED")
		).thenReturn(
			"true"
		);

		Mockito.when(
			environment.doGet("MASTER_NETWORK_NAME")
		).thenReturn(
			"aws-network"
		);

		Assert.assertTrue(
			JenkinsResultsParserUtil.isBuildCachingEnabled(
				"test-portal-release", "default"));

		Mockito.when(
			environment.doGet("BUILD_CACHING_ENABLED")
		).thenReturn(
			"false"
		);

		Assert.assertFalse(
			JenkinsResultsParserUtil.isBuildCachingEnabled(
				"test-portal-release", "default"));
	}

	@Test
	public void testIsBuildCachingEnabledNonCINode() {
		Environment environment = mockEnvironment();

		JenkinsResultsParserUtil.clearCache();

		Mockito.when(
			environment.doGet("BUILD_CACHING_ENABLED")
		).thenReturn(
			"true"
		);

		Assert.assertFalse(
			JenkinsResultsParserUtil.isBuildCachingEnabled(
				"test-portal-release", "default"));
	}

	@Test
	public void testIsCINode() {
		_testIsCINode("https://test-1-1.liferay.com/", "test-network", true);
		_testIsCINode("https://test-1-1.liferay.com/", null, true);
		_testIsCINode(null, "test-network", true);
		_testIsCINode(null, null, false);
	}

	@Test
	public void testIsJSONArrayEqual() {
		JSONArray expectedJSONArray = new JSONArray();

		expectedJSONArray.put(true);
		expectedJSONArray.put(1.1);
		expectedJSONArray.put(1);
		expectedJSONArray.put("value");

		JSONArray actualJSONArray = new JSONArray();

		actualJSONArray.put(true);
		actualJSONArray.put(1.1);
		actualJSONArray.put(1);
		actualJSONArray.put("value");

		JSONObject jsonObject = new JSONObject();

		jsonObject.put(
			"boolean", true
		).put(
			"double", 1.1
		).put(
			"int", 1
		).put(
			"string", "value"
		);

		expectedJSONArray.put(jsonObject);
		actualJSONArray.put(jsonObject);

		JSONArray jsonArray = new JSONArray();

		jsonArray.put(true);
		jsonArray.put(1.1);
		jsonArray.put(1);
		jsonArray.put("value");

		expectedJSONArray.put(jsonArray);
		actualJSONArray.put(jsonArray);

		if (!JenkinsResultsParserUtil.isJSONArrayEqual(
				expectedJSONArray, actualJSONArray)) {

			errorCollector.addError(
				new Throwable(
					JenkinsResultsParserUtil.combine(
						"Expected does not match actual\nExpected: ",
						expectedJSONArray.toString(), "\nActual:   ",
						actualJSONArray.toString())));
		}

		actualJSONArray.put("string2");

		if (JenkinsResultsParserUtil.isJSONArrayEqual(
				expectedJSONArray, actualJSONArray)) {

			errorCollector.addError(
				new Throwable(
					JenkinsResultsParserUtil.combine(
						"Expected should not match actual\nExpected: ",
						expectedJSONArray.toString(), "\nActual:   ",
						actualJSONArray.toString())));
		}
	}

	@Test
	public void testIsJSONObjectEqual() {
		JSONObject expectedJSONObject = new JSONObject();

		expectedJSONObject.put(
			"boolean", true
		).put(
			"double", 1.1
		).put(
			"int", 1
		).put(
			"string", "value"
		);

		JSONObject actualJSONObject = new JSONObject();

		actualJSONObject.put(
			"boolean", true
		).put(
			"double", 1.1
		).put(
			"int", 1
		).put(
			"string", "value"
		);

		JSONObject jsonObject = new JSONObject();

		jsonObject.put(
			"boolean", true
		).put(
			"double", 1.1
		).put(
			"int", 1
		).put(
			"string", "value"
		);

		expectedJSONObject.put("json_object", jsonObject);
		actualJSONObject.put("json_object", jsonObject);

		JSONArray jsonArray = new JSONArray();

		jsonArray.put(true);
		jsonArray.put(1.1);
		jsonArray.put(1);
		jsonArray.put("value");

		expectedJSONObject.put("json_array", jsonArray);
		actualJSONObject.put("json_array", jsonArray);

		if (!JenkinsResultsParserUtil.isJSONObjectEqual(
				expectedJSONObject, actualJSONObject)) {

			errorCollector.addError(
				new Throwable(
					JenkinsResultsParserUtil.combine(
						"Expected does not match actual\nExpected: ",
						expectedJSONObject.toString(), "\nActual:   ",
						actualJSONObject.toString())));
		}

		actualJSONObject.put("string", "value2");

		if (JenkinsResultsParserUtil.isJSONObjectEqual(
				expectedJSONObject, actualJSONObject)) {

			errorCollector.addError(
				new Throwable(
					JenkinsResultsParserUtil.combine(
						"Expected should not match actual\nExpected: ",
						expectedJSONObject.toString(), "\nActual:   ",
						actualJSONObject.toString())));
		}
	}

	@Test
	public void testIsPortalPrivateEnabled() {
		Assert.assertTrue(
			JenkinsResultsParserUtil.isPortalPrivateEnabled("master"));

		Properties buildProperties = new Properties();

		buildProperties.setProperty("portal.private.enabled[7.4.x]", "false");
		buildProperties.setProperty("portal.private.enabled[master]", "true");
		buildProperties.setProperty(
			"portal.private.enabled[master-private]", "false");

		JenkinsResultsParserUtil.setBuildProperties(buildProperties);

		Assert.assertFalse(
			JenkinsResultsParserUtil.isPortalPrivateEnabled("7.4.x"));
		Assert.assertTrue(
			JenkinsResultsParserUtil.isPortalPrivateEnabled("master"));
		Assert.assertFalse(
			JenkinsResultsParserUtil.isPortalPrivateEnabled("master-private"));
		Assert.assertTrue(
			JenkinsResultsParserUtil.isPortalPrivateEnabled("release-2026.q4"));
	}

	@Test
	public void testKeepJenkinsBuild() throws Exception {
		List<String> jenkinsScripts = new ArrayList<>();

		HttpServer httpServer = _newJenkinsScriptHttpServer(jenkinsScripts);

		String jobName = RandomTestUtil.randomString();

		try {
			int buildNumber = RandomTestUtil.randomInt();

			InetSocketAddress inetSocketAddress = httpServer.getAddress();

			String masterHostname = "localhost:" + inetSocketAddress.getPort();

			JenkinsResultsParserUtil.keepJenkinsBuild(
				true, buildNumber, _GROOVY_STRING, masterHostname);
			JenkinsResultsParserUtil.keepJenkinsBuild(
				true, buildNumber, jobName, masterHostname);
		}
		finally {
			httpServer.stop(0);
		}

		_assertJenkinsScripts(
			Arrays.asList(
				Collections.singletonList(_GROOVY_STRING),
				Collections.singletonList(jobName)),
			jenkinsScripts);
	}

	@Test
	public void testNewURIBuilder() {
		URIBuilder uriBuilder = JenkinsResultsParserUtil.newURIBuilder(
			"http://test-1-1/job/x/buildWithParameters",
			_newParameters(
				"PARENT_BUILD_URL", "http://test-1-1/job/y/1/", "JOB_VARIANT",
				"functional"));

		testEquals(
			JenkinsResultsParserUtil.combine(
				"http://test-1-1/job/x/buildWithParameters?",
				"JOB_VARIANT=functional&PARENT_BUILD_URL=",
				"http%3A%2F%2Ftest-1-1%2Fjob%2Fy%2F1%2F"),
			uriBuilder.toString());
	}

	@Test
	public void testNewURIBuilderWithFragment() {
		URIBuilder uriBuilder = JenkinsResultsParserUtil.newURIBuilder(
			"http://test-1-1/job/x?a=1#summary");

		uriBuilder.addParameter("b", "2");

		testEquals(
			"http://test-1-1/job/x?a=1&b=2#summary", uriBuilder.toString());
	}

	@Test
	public void testNewURIBuilderWithIllegalBaseURL() {
		URIBuilder uriBuilder = JenkinsResultsParserUtil.newURIBuilder(
			"http://test-1-1/job/a b/api/json");

		uriBuilder.addParameter("tree", "result");

		testEquals(
			"http://test-1-1/job/a%20b/api/json?tree=result",
			uriBuilder.toString());
	}

	@Test
	public void testNewURIBuilderWithUnsortedParameters() {
		URIBuilder uriBuilder = JenkinsResultsParserUtil.newURIBuilder(
			"http://test-1-1/job/x",
			_newParameters("gamma", "3", "beta", "2", "alpha", "1"));

		testEquals(
			"http://test-1-1/job/x?alpha=1&beta=2&gamma=3",
			uriBuilder.toString());
	}

	@Test
	public void testNewURIBuilderWithoutParameters() {
		URIBuilder uriBuilder = JenkinsResultsParserUtil.newURIBuilder(
			"http://test-1-1/job/x/buildWithParameters",
			Collections.emptyMap());

		testEquals(
			"http://test-1-1/job/x/buildWithParameters", uriBuilder.toString());

		uriBuilder = JenkinsResultsParserUtil.newURIBuilder(
			"http://test-1-1/job/x/buildWithParameters", null);

		testEquals(
			"http://test-1-1/job/x/buildWithParameters", uriBuilder.toString());
	}

	@Test
	public void testNormalizeURLWithBarePercent() {
		testEquals(
			"http://test-1-1/job/x?V=100%25%20pass&W=a%2Bb",
			JenkinsResultsParserUtil.normalizeURL(
				"http://test-1-1/job/x?V=100% pass&W=a%2Bb"));
	}

	@Test
	public void testNormalizeURLWithEncodedParameters() {
		String url = JenkinsResultsParserUtil.combine(
			"http://test-1-1/job/x/buildWithParameters?",
			"A=a%23b&B=a%26b&C=100%25%20pass&D=a%3Db&E=a%2Bb&F=a%20b");

		testSame(url, JenkinsResultsParserUtil.normalizeURL(url));
	}

	@Test
	public void testNormalizeURLWithEscapeSequences() {
		testEquals(
			JenkinsResultsParserUtil.combine(
				"http://test-1-1/job/x?V=%250/%20%250:%20%250@%20%250G%20",
				"%250%60%20%250g%20%09%20%0A%20%0F%20%0a%20%0f"),
			JenkinsResultsParserUtil.normalizeURL(
				"http://test-1-1/job/x?V=%0/ %0: %0@ %0G %0` %0g %09 %0A %0F " +
					"%0a %0f"));
	}

	@Test
	public void testNormalizeURLWithFragment() {
		testEquals(
			"http://test-1-1/job/x?a=1%202#summary",
			JenkinsResultsParserUtil.normalizeURL(
				"http://test-1-1/job/x?a=1 2#summary"));
	}

	@Test
	public void testNormalizeURLWithIllegalPathCharacters() {
		testEquals(
			"http://test-1-1/job/a%20b/1/",
			JenkinsResultsParserUtil.normalizeURL(
				"http://test-1-1/job/a b/1/"));
		testEquals(
			"http://test-1-1/job/x?tree=result%5B0%5D",
			JenkinsResultsParserUtil.normalizeURL(
				"http://test-1-1/job/x?tree=result[0]"));
	}

	@Test
	public void testNormalizeURLWithLegalURL() {
		String url = JenkinsResultsParserUtil.combine(
			"http://test-1-1/job/test-portal-acceptance-pullrequest(master)/",
			"buildWithParameters?V=a%2Bb&W=AWS%20%26%20CI");

		testSame(url, JenkinsResultsParserUtil.normalizeURL(url));
	}

	@Test
	public void testNormalizeURLWithNonASCIICharacters() {
		String normalizedURL = JenkinsResultsParserUtil.normalizeURL(
			"http://test-1-1/job/café/x?name=é");

		testEquals(
			"http://test-1-1/job/caf%C3%A9/x?name=%C3%A9", normalizedURL);
		testEquals(
			normalizedURL,
			JenkinsResultsParserUtil.normalizeURL(normalizedURL));
	}

	@Test
	public void testNormalizeURLWithNormalizedURL() {
		String normalizedURL = JenkinsResultsParserUtil.normalizeURL(
			"http://test-1-1/job/x?tree=actions[parameters[name,value]]");

		testEquals(
			JenkinsResultsParserUtil.combine(
				"http://test-1-1/job/x?tree=actions%5Bparameters%5Bname,",
				"value%5D%5D"),
			normalizedURL);
		testEquals(
			normalizedURL,
			JenkinsResultsParserUtil.normalizeURL(normalizedURL));
	}

	@Test
	public void testRedactMultilineToken() {
		String randomString1 = RandomTestUtil.randomString();
		String randomString2 = RandomTestUtil.randomString();

		String line = randomString1.substring(0, 16);
		String shortLine = randomString2.substring(0, 15);

		String token = JenkinsResultsParserUtil.combine(line, "\n", shortLine);

		JenkinsResultsParserUtil.addRedactToken(token);

		testEquals("[REDACTED]", JenkinsResultsParserUtil.redact(line));
		testEquals(shortLine, JenkinsResultsParserUtil.redact(shortLine));
		testEquals("[REDACTED]", JenkinsResultsParserUtil.redact(token));
	}

	@Test
	public void testRedactOverlappingTokens() {
		String token = RandomTestUtil.randomString();

		String longToken = token + RandomTestUtil.randomString();

		JenkinsResultsParserUtil.addRedactToken(longToken);

		JenkinsResultsParserUtil.addRedactToken(token);

		testEquals("[REDACTED]", JenkinsResultsParserUtil.redact(longToken));
		testEquals("[REDACTED]", JenkinsResultsParserUtil.redact(token));
	}

	@Test
	public void testRedactPrivateKey() {
		_testRedactPrivateKey("\\\\n");
		_testRedactPrivateKey("\\n");
		_testRedactPrivateKey("\\r\\n");
		_testRedactPrivateKey("\n");
		_testRedactPrivateKey("\r\n");
	}

	@Test
	public void testRedactPrivateKeyInJSON() {
		JSONObject jsonObject = new JSONObject();

		String shortLine = _getRandomShortLine();

		jsonObject.put("key", _getPrivateKey(shortLine));

		JenkinsResultsParserUtil.addRedactToken(jsonObject.toString());

		testEquals("[REDACTED]", JenkinsResultsParserUtil.redact(shortLine));
	}

	@Test
	public void testRedactPrivateKeyIndented() {
		String shortLine = _getRandomShortLine();

		String privateKey = _getPrivateKey(shortLine);

		JenkinsResultsParserUtil.addRedactToken(
			privateKey.replace("\n", "\n\t"));

		testEquals("[REDACTED]", JenkinsResultsParserUtil.redact(shortLine));
	}

	@Test
	public void testUpdateBuildDescription() throws Exception {
		List<String> jenkinsScripts = new ArrayList<>();

		HttpServer httpServer = _newJenkinsScriptHttpServer(jenkinsScripts);

		String buildDescription = RandomTestUtil.randomString();

		try {
			int buildNumber = RandomTestUtil.randomInt();

			InetSocketAddress inetSocketAddress = httpServer.getAddress();

			String masterHostname = "localhost:" + inetSocketAddress.getPort();

			JenkinsResultsParserUtil.updateBuildDescription(
				_GROOVY_STRING, buildNumber, _GROOVY_STRING, masterHostname);
			JenkinsResultsParserUtil.updateBuildDescription(
				buildDescription, buildNumber, "test-job%28master%29",
				masterHostname);
		}
		finally {
			httpServer.stop(0);
		}

		_assertJenkinsScripts(
			Arrays.asList(
				Arrays.asList(_GROOVY_STRING, _GROOVY_STRING),
				Arrays.asList("test-job(master)", buildDescription)),
			jenkinsScripts);
	}

	@Test
	public void testUpdateBuildResult() throws Exception {
		_testUpdateBuildResult("", false);
		_testUpdateBuildResult("ABORTED", true);
		_testUpdateBuildResult("FAILURE", true);
		_testUpdateBuildResult("NOT_BUILT", true);
		_testUpdateBuildResult("SUCCESS", true);
		_testUpdateBuildResult(
			"SUCCESS; " + RandomTestUtil.randomString(), false);
		_testUpdateBuildResult("UNSTABLE", true);
		_testUpdateBuildResult("success", false);
		_testUpdateBuildResult(RandomTestUtil.randomString(), false);
		_testUpdateBuildResult(null, false);
	}

	protected Environment mockEnvironment() {
		Environment environment = Mockito.mock(Environment.class);

		Environment.setInstance(environment);

		return environment;
	}

	private void _assertJenkinsScripts(
		List<List<String>> expectedStrings, List<String> jenkinsScripts) {

		testEquals(expectedStrings.size(), jenkinsScripts.size());

		Set<String> jenkinsScriptTemplates = new HashSet<>();

		for (int i = 0; i < jenkinsScripts.size(); i++) {
			List<String> strings = new ArrayList<>();

			Matcher matcher = _groovyStringExpressionPattern.matcher(
				jenkinsScripts.get(i));

			while (matcher.find()) {
				strings.add(_decodeBase64(matcher.group(1)));
			}

			testEquals(expectedStrings.get(i), strings);

			jenkinsScriptTemplates.add(matcher.replaceAll("?"));
		}

		testEquals(1, jenkinsScriptTemplates.size());
	}

	private void _awaitDeadlock(
		CountDownLatch bothLockedLatch, ReentrantLock heldLock,
		CountDownLatch proceedLatch, ReentrantLock requestedLock) {

		heldLock.lock();

		try {
			bothLockedLatch.countDown();

			proceedLatch.await();

			requestedLock.lockInterruptibly();

			requestedLock.unlock();
		}
		catch (InterruptedException interruptedException) {
			Thread currentThread = Thread.currentThread();

			currentThread.interrupt();
		}
		finally {
			heldLock.unlock();
		}
	}

	private void _buildDeepStack(
		CountDownLatch deepStackLatch, int depth, CountDownLatch holdLatch) {

		if (depth > 0) {
			_buildDeepStack(deepStackLatch, depth - 1, holdLatch);

			return;
		}

		deepStackLatch.countDown();

		try {
			holdLatch.await();
		}
		catch (InterruptedException interruptedException) {
			Thread currentThread = Thread.currentThread();

			currentThread.interrupt();
		}
	}

	private ServerSocket _createServerSocket() throws Exception {
		return new ServerSocket(0, 1, InetAddress.getByName("localhost"));
	}

	private String _decodeBase64(String base64) {
		Base64.Decoder decoder = Base64.getDecoder();

		return new String(decoder.decode(base64), StandardCharsets.UTF_8);
	}

	private Properties _getBuildAwsProperties() {
		File jenkinsRepositoryDir =
			JenkinsResultsParserUtil.getJenkinsRepositoryDir();

		File buildAwsPropertiesFile = new File(
			jenkinsRepositoryDir, "commands/build-aws.properties");

		Assume.assumeTrue(
			JenkinsResultsParserUtil.getCanonicalPath(buildAwsPropertiesFile) +
				" does not exist",
			buildAwsPropertiesFile.exists());

		return JenkinsResultsParserUtil.getProperties(buildAwsPropertiesFile);
	}

	private String _getPortalBundleOverlayS3ObjectKey(
		String baseS3ObjectKey, String overlayPortalBranchName,
		String overlaySHAShort) {

		return JenkinsResultsParserUtil.combine(
			baseS3ObjectKey, "/", overlayPortalBranchName, "_", overlaySHAShort,
			"_", overlaySHAShort);
	}

	private String _getPrivateKey(String lastLine) {
		return JenkinsResultsParserUtil.combine(
			"-----BEGIN RSA PRIVATE KEY-----\n", RandomTestUtil.randomString(),
			"\n", lastLine, "\n-----END RSA PRIVATE KEY-----");
	}

	private String _getRandomPortalBundleS3ObjectKey(String portalBranchName) {
		String portalGitCommitShort = _getRandomPortalGitCommitShort();

		return JenkinsResultsParserUtil.combine(
			"persistent-resources/portal-bundle", "/", portalBranchName, "_",
			portalGitCommitShort, "_", portalGitCommitShort);
	}

	private String _getRandomPortalGitCommitShort() {
		String portalGitCommit = RandomTestUtil.randomSHA();

		return portalGitCommit.substring(0, 7);
	}

	private String _getRandomShortLine() {
		String randomString = RandomTestUtil.randomString();

		return "/" + randomString.substring(0, 4) + "=";
	}

	private String _getThreadDumpEntry(String threadDump, String threadName) {
		StringBuilder sb = new StringBuilder();

		boolean matched = false;

		for (String line : threadDump.split("\n")) {
			if (line.startsWith(
					JenkinsResultsParserUtil.combine("\"", threadName, "\""))) {

				matched = true;
			}
			else if (matched && line.isEmpty()) {
				break;
			}

			if (!matched) {
				continue;
			}

			sb.append(line);
			sb.append("\n");
		}

		return sb.toString();
	}

	private MockedStatic<CloudBucketUtil> _mockCloudBucketUtil(
		Map<String, JSONObject> dataJSONObjects) {

		MockedStatic<CloudBucketUtil> cloudBucketUtilMockedStatic =
			Mockito.mockStatic(CloudBucketUtil.class);

		cloudBucketUtilMockedStatic.when(
			() -> CloudBucketUtil.isS3ObjectPathAvailable(Mockito.anyString())
		).thenAnswer(
			invocation -> {
				String dataS3ObjectPath = invocation.getArgument(0);

				return dataJSONObjects.containsKey(
					dataS3ObjectPath.replace("/data.json.gz", ""));
			}
		);

		cloudBucketUtilMockedStatic.when(
			() -> CloudBucketUtil.readS3Object(Mockito.anyString())
		).thenAnswer(
			invocation -> {
				String dataS3ObjectPath = invocation.getArgument(0);

				return String.valueOf(
					dataJSONObjects.get(
						dataS3ObjectPath.replace("/data.json.gz", "")));
			}
		);

		return cloudBucketUtilMockedStatic;
	}

	private HttpServer _newJenkinsScriptHttpServer(List<String> jenkinsScripts)
		throws Exception {

		HttpServer httpServer = HttpServer.create(
			new InetSocketAddress(InetAddress.getByName("localhost"), 0), 0);

		httpServer.createContext(
			"/script",
			httpExchange -> {
				String content = JenkinsResultsParserUtil.readInputStream(
					httpExchange.getRequestBody());

				jenkinsScripts.add(
					URLDecoder.decode(
						content.substring("script=".length()), "UTF-8"));

				byte[] bytes = "<pre></pre>".getBytes();

				httpExchange.sendResponseHeaders(200, bytes.length);

				try (OutputStream outputStream =
						httpExchange.getResponseBody()) {

					outputStream.write(bytes);
				}
			});

		httpServer.start();

		return httpServer;
	}

	private Map<String, String> _newParameters(String... namesAndValues) {
		Map<String, String> parameters = new LinkedHashMap<>();

		for (int i = 0; i < namesAndValues.length; i = i + 2) {
			parameters.put(namesAndValues[i], namesAndValues[i + 1]);
		}

		return parameters;
	}

	private void _setBuildProperty(String name, String value) {
		Properties buildProperties = new Properties();

		buildProperties.setProperty(name, value);

		JenkinsResultsParserUtil.setBuildProperties(buildProperties);
	}

	private void _testFetchBuildURL(
			String expectedBuildURL, String scriptOutput)
		throws Exception {

		HttpServer httpServer = HttpServer.create(
			new InetSocketAddress(InetAddress.getByName("localhost"), 0), 0);

		httpServer.createContext(
			"/script",
			httpExchange -> {
				byte[] bytes = JenkinsResultsParserUtil.combine(
					"<pre>", scriptOutput, "</pre>"
				).getBytes();

				httpExchange.sendResponseHeaders(200, bytes.length);

				try (OutputStream outputStream =
						httpExchange.getResponseBody()) {

					outputStream.write(bytes);
				}
			});

		httpServer.start();

		try {
			JenkinsMaster jenkinsMaster = Mockito.mock(JenkinsMaster.class);

			InetSocketAddress inetSocketAddress = httpServer.getAddress();

			Mockito.doReturn(
				"localhost:" + inetSocketAddress.getPort()
			).when(
				jenkinsMaster
			).getName();

			Assert.assertEquals(
				expectedBuildURL,
				JenkinsResultsParserUtil.fetchBuildURL(
					RandomTestUtil.randomString(), jenkinsMaster, 1));
		}
		finally {
			httpServer.stop(0);
		}
	}

	private void _testFetchBuildURLJenkinsScript() throws Exception {
		List<String> jenkinsScripts = new ArrayList<>();

		HttpServer httpServer = _newJenkinsScriptHttpServer(jenkinsScripts);

		String jobName = RandomTestUtil.randomString();

		try {
			InetSocketAddress inetSocketAddress = httpServer.getAddress();

			JenkinsMaster jenkinsMaster = Mockito.mock(JenkinsMaster.class);

			Mockito.doReturn(
				"localhost:" + inetSocketAddress.getPort()
			).when(
				jenkinsMaster
			).getName();

			JenkinsResultsParserUtil.fetchBuildURL(
				_GROOVY_STRING, jenkinsMaster, 1);
			JenkinsResultsParserUtil.fetchBuildURL(jobName, jenkinsMaster, 1);
		}
		finally {
			httpServer.stop(0);
		}

		_assertJenkinsScripts(
			Arrays.asList(
				Collections.singletonList(_GROOVY_STRING),
				Collections.singletonList(jobName)),
			jenkinsScripts);
	}

	private void _testGetGroovyStringExpression(String string) {
		Matcher matcher = _groovyStringExpressionPattern.matcher(
			JenkinsResultsParserUtil.getGroovyStringExpression(string));

		Assert.assertTrue(matcher.matches());

		testEquals(string, _decodeBase64(matcher.group(1)));
	}

	private void _testGetJobVariant(
		String expectedJobVariant, String name, String value) {

		testEquals(
			expectedJobVariant,
			JenkinsResultsParserUtil.getJobVariant(
				new JSONObject(
				).put(
					"actions",
					new JSONArray(
					).put(
						new JSONObject(
						).put(
							"parameters",
							new JSONArray(
							).put(
								new JSONObject(
								).put(
									"name", name
								).put(
									"value", value
								)
							)
						)
					)
				)));
	}

	private void _testGetProperty(
		String expectedPropertyValue, Properties properties,
		String basePropertyName, String... propertyOpts) {

		testEquals(
			expectedPropertyValue,
			JenkinsResultsParserUtil.getProperty(
				properties, basePropertyName, propertyOpts));
	}

	private void _testGetPropertyName(
		String expectedPropertyName, String expectedPropertyValue,
		Properties properties, String basePropertyName,
		String... propertyOpts) {

		String actualPropertyName = JenkinsResultsParserUtil.getPropertyName(
			properties, basePropertyName, propertyOpts);

		testEquals(expectedPropertyName, actualPropertyName);

		testEquals(
			expectedPropertyValue,
			JenkinsResultsParserUtil.getProperty(
				properties, actualPropertyName));
	}

	private void _testIsCINode(
		String jenkinsURL, String masterNetworkName, boolean expected) {

		Environment environment = mockEnvironment();

		Mockito.when(
			environment.doGet("JENKINS_URL")
		).thenReturn(
			jenkinsURL
		);

		Mockito.when(
			environment.doGet("MASTER_NETWORK_NAME")
		).thenReturn(
			masterNetworkName
		);

		ReflectionTestUtil.setFieldValue(
			JenkinsResultsParserUtil.class, "_ciNode", null);

		Assert.assertEquals(
			JenkinsResultsParserUtil.combine(
				"Unexpected isCINode() value for JENKINS_URL=", jenkinsURL,
				" and MASTER_NETWORK_NAME=", masterNetworkName),
			expected, JenkinsResultsParserUtil.isCINode());
	}

	private void _testRedactPrivateKey(String lineSeparator) {
		String shortLine = _getRandomShortLine();

		String privateKey = _getPrivateKey(shortLine);

		JenkinsResultsParserUtil.addRedactToken(
			privateKey.replace("\n", lineSeparator));

		testEquals("[REDACTED]", JenkinsResultsParserUtil.redact(privateKey));

		testEquals("[REDACTED]", JenkinsResultsParserUtil.redact(shortLine));
	}

	private void _testUpdateBuildResult(String buildResult, boolean valid)
		throws Exception {

		List<String> jenkinsScripts = new ArrayList<>();

		HttpServer httpServer = _newJenkinsScriptHttpServer(jenkinsScripts);

		String jobName = RandomTestUtil.randomString();

		try {
			int buildNumber = RandomTestUtil.randomInt();

			InetSocketAddress inetSocketAddress = httpServer.getAddress();

			String masterHostname = "localhost:" + inetSocketAddress.getPort();

			if (!valid) {
				Assert.assertThrows(
					IllegalArgumentException.class,
					() -> JenkinsResultsParserUtil.updateBuildResult(
						buildNumber, buildResult, _GROOVY_STRING,
						masterHostname));

				testEquals(Collections.emptyList(), jenkinsScripts);

				return;
			}

			JenkinsResultsParserUtil.updateBuildResult(
				buildNumber, buildResult, _GROOVY_STRING, masterHostname);
			JenkinsResultsParserUtil.updateBuildResult(
				buildNumber, buildResult, jobName, masterHostname);
		}
		finally {
			httpServer.stop(0);
		}

		_assertJenkinsScripts(
			Arrays.asList(
				Collections.singletonList(_GROOVY_STRING),
				Collections.singletonList(jobName)),
			jenkinsScripts);

		String jenkinsScript = jenkinsScripts.get(0);

		Assert.assertTrue(
			jenkinsScript.endsWith("hudson.model.Result." + buildResult + ";"));
	}

	private static final String _GROOVY_STRING =
		"$name ${name} \" ' \\\" \\' \n \u00e9\u65e5";

	private static final Pattern _groovyStringExpressionPattern =
		Pattern.compile(
			"new String\\('([A-Za-z0-9+/=]*)'\\.decodeBase64\\(\\), " +
				"'UTF-8'\\)");

}