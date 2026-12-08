/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import java.io.FileNotFoundException;
import java.io.IOException;

import java.util.Arrays;

import org.json.JSONArray;
import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Michael Hashimoto
 */
public class BaseBuildRunnerTest
	extends com.liferay.jenkins.results.parser.Test {

	@Test
	public void testGetPreviousBuildJSONObjects() {
		String jobURL = _newJobURL();

		String buildURL1 = jobURL + "1/";
		String buildURL2 = jobURL + "2/";
		String buildURL3 = jobURL + "3/";

		try (MockedStatic<JenkinsResultsParserUtil>
				jenkinsResultsParserUtilMockedStatic = _mockStatic(
					jobURL, buildURL3, buildURL2, buildURL1)) {

			JSONObject buildJSONObject1 = _newBuildJSONObject(buildURL1);

			jenkinsResultsParserUtilMockedStatic.when(
				() -> JenkinsResultsParserUtil.toJSONObject(
					buildURL1 + "api/json")
			).thenReturn(
				buildJSONObject1
			);

			jenkinsResultsParserUtilMockedStatic.when(
				() -> JenkinsResultsParserUtil.toJSONObject(
					buildURL2 + "api/json")
			).thenThrow(
				new FileNotFoundException(buildURL2)
			);

			JSONObject buildJSONObject3 = _newBuildJSONObject(buildURL3);

			jenkinsResultsParserUtilMockedStatic.when(
				() -> JenkinsResultsParserUtil.toJSONObject(
					buildURL3 + "api/json")
			).thenReturn(
				buildJSONObject3
			);

			BaseBuildRunner<?> baseBuildRunner = _newBaseBuildRunner(jobURL);

			Assert.assertEquals(
				Arrays.asList(buildJSONObject3, buildJSONObject1),
				baseBuildRunner.getPreviousBuildJSONObjects());
		}
	}

	@Test
	public void testGetPreviousBuildJSONObjectsUnreadableBuild() {
		String jobURL = _newJobURL();

		String buildURL = jobURL + "1/";

		try (MockedStatic<JenkinsResultsParserUtil>
				jenkinsResultsParserUtilMockedStatic = _mockStatic(
					jobURL, buildURL)) {

			IOException ioException = new IOException(
				RandomTestUtil.randomString());

			jenkinsResultsParserUtilMockedStatic.when(
				() -> JenkinsResultsParserUtil.toJSONObject(
					buildURL + "api/json")
			).thenThrow(
				ioException
			);

			BaseBuildRunner<?> baseBuildRunner = _newBaseBuildRunner(jobURL);

			try {
				baseBuildRunner.getPreviousBuildJSONObjects();

				Assert.fail();
			}
			catch (RuntimeException runtimeException) {
				Assert.assertSame(ioException, runtimeException.getCause());
			}
		}
	}

	@Test
	public void testRetirePreviousBuilds() {
		String jobURL = _newJobURL();

		BaseBuildRunner<?> baseBuildRunner = _newBaseBuildRunner(jobURL);

		Mockito.doCallRealMethod(
		).when(
			baseBuildRunner
		).retirePreviousBuilds();

		Mockito.doReturn(
			Long.MAX_VALUE
		).when(
			baseBuildRunner
		).getAllowedBuildStartTime();

		String buildURL1 = jobURL + "1/";
		String buildURL2 = jobURL + "2/";

		Mockito.doReturn(
			Arrays.asList(
				_newBuildJSONObject(buildURL2), _newBuildJSONObject(buildURL1))
		).when(
			baseBuildRunner
		).getPreviousBuildJSONObjects();

		try (MockedStatic<JenkinsAPIUtil> jenkinsAPIUtilMockedStatic =
				Mockito.mockStatic(JenkinsAPIUtil.class);
			MockedStatic<JenkinsResultsParserUtil>
				jenkinsResultsParserUtilMockedStatic = _mockStatic(jobURL)) {

			jenkinsAPIUtilMockedStatic.when(
				() -> JenkinsAPIUtil.isBuildAvailable(buildURL2)
			).thenReturn(
				false
			);

			int buildNumber = RandomTestUtil.randomInt();
			String hostname = RandomTestUtil.randomString();
			String jobName = RandomTestUtil.randomString();

			jenkinsResultsParserUtilMockedStatic.when(
				() -> JenkinsResultsParserUtil.toJSONObject(
					buildURL1 + "/injectedEnvVars/api/json")
			).thenReturn(
				new JSONObject(
				).put(
					"envMap",
					new JSONObject(
					).put(
						"BUILD_NUMBER", String.valueOf(buildNumber)
					).put(
						"HOSTNAME", hostname
					).put(
						"JOB_NAME", jobName
					)
				)
			);

			jenkinsResultsParserUtilMockedStatic.when(
				() -> JenkinsResultsParserUtil.toJSONObject(
					buildURL2 + "/injectedEnvVars/api/json")
			).thenThrow(
				new FileNotFoundException(buildURL2)
			);

			baseBuildRunner.retirePreviousBuilds();

			jenkinsResultsParserUtilMockedStatic.verify(
				() -> JenkinsResultsParserUtil.keepJenkinsBuild(
					Mockito.anyBoolean(), Mockito.anyInt(), Mockito.anyString(),
					Mockito.anyString()));
			jenkinsResultsParserUtilMockedStatic.verify(
				() -> JenkinsResultsParserUtil.keepJenkinsBuild(
					false, buildNumber, jobName, hostname));
		}
	}

	@Test
	public void testRetirePreviousBuildsMissingInjectedEnvVars() {
		String jobURL = _newJobURL();

		BaseBuildRunner<?> baseBuildRunner = _newBaseBuildRunner(jobURL);

		Mockito.doCallRealMethod(
		).when(
			baseBuildRunner
		).retirePreviousBuilds();

		Mockito.doReturn(
			Long.MAX_VALUE
		).when(
			baseBuildRunner
		).getAllowedBuildStartTime();

		String buildURL = jobURL + "1/";

		Mockito.doReturn(
			Arrays.asList(_newBuildJSONObject(buildURL))
		).when(
			baseBuildRunner
		).getPreviousBuildJSONObjects();

		try (MockedStatic<JenkinsAPIUtil> jenkinsAPIUtilMockedStatic =
				Mockito.mockStatic(JenkinsAPIUtil.class);
			MockedStatic<JenkinsResultsParserUtil>
				jenkinsResultsParserUtilMockedStatic = _mockStatic(jobURL)) {

			jenkinsAPIUtilMockedStatic.when(
				() -> JenkinsAPIUtil.isBuildAvailable(buildURL)
			).thenReturn(
				true
			);

			FileNotFoundException fileNotFoundException =
				new FileNotFoundException(buildURL);

			jenkinsResultsParserUtilMockedStatic.when(
				() -> JenkinsResultsParserUtil.toJSONObject(
					buildURL + "/injectedEnvVars/api/json")
			).thenThrow(
				fileNotFoundException
			);

			try {
				baseBuildRunner.retirePreviousBuilds();

				Assert.fail();
			}
			catch (RuntimeException runtimeException) {
				Assert.assertSame(
					fileNotFoundException, runtimeException.getCause());
			}

			jenkinsResultsParserUtilMockedStatic.verify(
				() -> JenkinsResultsParserUtil.keepJenkinsBuild(
					Mockito.anyBoolean(), Mockito.anyInt(), Mockito.anyString(),
					Mockito.anyString()),
				Mockito.never());
		}
	}

	private MockedStatic<JenkinsResultsParserUtil> _mockStatic(
		String jobURL, String... buildURLs) {

		MockedStatic<JenkinsResultsParserUtil>
			jenkinsResultsParserUtilMockedStatic = Mockito.mockStatic(
				JenkinsResultsParserUtil.class);

		JSONArray buildsJSONArray = new JSONArray();

		for (String buildURL : buildURLs) {
			buildsJSONArray.put(
				new JSONObject(
				).put(
					"url", buildURL
				));
		}

		JSONObject jobJSONObject = new JSONObject(
		).put(
			"builds", buildsJSONArray
		);

		jenkinsResultsParserUtilMockedStatic.when(
			() -> JenkinsResultsParserUtil.getLocalURL(Mockito.anyString())
		).thenAnswer(
			invocation -> invocation.getArgument(0)
		);

		jenkinsResultsParserUtilMockedStatic.when(
			() -> JenkinsResultsParserUtil.toJSONObject(jobURL + "api/json")
		).thenReturn(
			jobJSONObject
		);

		return jenkinsResultsParserUtilMockedStatic;
	}

	private BaseBuildRunner<?> _newBaseBuildRunner(String jobURL) {
		BaseBuildRunner<?> baseBuildRunner = Mockito.mock(
			BaseBuildRunner.class);

		BuildData buildData = Mockito.mock(BuildData.class);

		Mockito.doReturn(
			buildData
		).when(
			baseBuildRunner
		).getBuildData();

		Mockito.doReturn(
			jobURL
		).when(
			buildData
		).getJobURL();

		Mockito.doCallRealMethod(
		).when(
			baseBuildRunner
		).getPreviousBuildJSONObjects();

		return baseBuildRunner;
	}

	private JSONObject _newBuildJSONObject(String buildURL) {
		return new JSONObject(
		).put(
			"timestamp", 0
		).put(
			"url", buildURL
		);
	}

	private String _newJobURL() {
		return JenkinsResultsParserUtil.combine(
			"https://", RandomTestUtil.randomString(), "/job/",
			RandomTestUtil.randomString(), "/");
	}

}