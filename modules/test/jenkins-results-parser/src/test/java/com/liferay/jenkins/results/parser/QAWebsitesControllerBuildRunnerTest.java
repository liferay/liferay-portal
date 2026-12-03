/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import java.lang.reflect.Method;

import java.util.Arrays;

import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Michael Hashimoto
 */
public class QAWebsitesControllerBuildRunnerTest
	extends com.liferay.jenkins.results.parser.Test {

	@Test
	public void testPreviousBuildHasRunningInvocation() {
		_testPreviousBuildHasRunningInvocation(false, false);
		_testPreviousBuildHasRunningInvocation(true, true);
	}

	private void _testPreviousBuildHasRunningInvocation(
		boolean buildAvailable, boolean expectedRunningInvocation) {

		QAWebsitesControllerBuildRunner qaWebsitesControllerBuildRunner =
			Mockito.mock(QAWebsitesControllerBuildRunner.class);

		String invocationBuildURL =
			"https://test-1-41.liferay.com/job/test-qa-websites-functional-" +
				"daily/34";

		Mockito.doReturn(
			Arrays.asList(
				new JSONObject(
				).put(
					"description",
					JenkinsResultsParserUtil.combine(
						"<strong>IN PROGRESS</strong> - <a href=\"",
						invocationBuildURL, "\">Build URL</a>")
				).put(
					"url",
					"https://test-1-0-aws.liferay.com/job/test-qa-websites-" +
						"functional-daily-controller/12"
				))
		).when(
			qaWebsitesControllerBuildRunner
		).getPreviousBuildJSONObjects();

		try (MockedStatic<JenkinsAPIUtil> jenkinsAPIUtilMockedStatic =
				Mockito.mockStatic(JenkinsAPIUtil.class);
			MockedStatic<JenkinsResultsParserUtil>
				jenkinsResultsParserUtilMockedStatic = Mockito.mockStatic(
					JenkinsResultsParserUtil.class,
					invocation -> {
						Method method = invocation.getMethod();

						String methodName = method.getName();

						if (methodName.equals("getLocalURL")) {
							return invocation.getArgument(0);
						}

						if (methodName.equals("toJSONObject")) {
							String url = invocation.getArgument(0);

							if (url.equals(
									invocationBuildURL +
										"/api/json?tree=result")) {

								return new JSONObject(
								).put(
									"result", JSONObject.NULL
								);
							}

							throw new AssertionError(
								"No output was set for URL: " + url);
						}

						return invocation.callRealMethod();
					})) {

			jenkinsAPIUtilMockedStatic.when(
				() -> JenkinsAPIUtil.isBuildAvailable(invocationBuildURL)
			).thenReturn(
				buildAvailable
			);

			boolean runningInvocation = ReflectionTestUtil.invoke(
				qaWebsitesControllerBuildRunner,
				"_previousBuildHasRunningInvocation", new Class<?>[0]);

			Assert.assertEquals(expectedRunningInvocation, runningInvocation);

			if (!buildAvailable) {
				jenkinsResultsParserUtilMockedStatic.verify(
					() -> JenkinsResultsParserUtil.toJSONObject(
						Mockito.anyString()),
					Mockito.never());
			}
		}
	}

}