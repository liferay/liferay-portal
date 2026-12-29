/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Peter Yoo
 */
public class RootCauseAnalysisToolTopLevelBuildRunnerTest
	extends com.liferay.jenkins.results.parser.Test {

	@Test
	public void testValidateBuildParameterJenkinsGitHubURL() {
		_testValidateBuildParameterJenkinsGitHubURL(
			_getInvalidJenkinsGitHubURLMessage(
				"https://example.com/liferay/liferay-jenkins-ee/tree/master"),
			"https://example.com/liferay/liferay-jenkins-ee/tree/master");
		_testValidateBuildParameterJenkinsGitHubURL(
			_getInvalidJenkinsGitHubURLMessage(
				"https://github.com/liferay/liferay-jenkins-ee/tree/&lt;b&gt;"),
			"https://github.com/liferay/liferay-jenkins-ee/tree/<b>");
		_testValidateBuildParameterJenkinsGitHubURL(
			_getInvalidJenkinsGitHubURLMessage(
				"https://github.com/liferay/liferay-portal/tree/master"),
			"https://github.com/liferay/liferay-portal/tree/master");

		String jenkinsGitHubURL =
			"https://github.com/liferay/liferay-jenkins-ee/tree/master";

		_testValidateBuildParameterJenkinsGitHubURL(
			_getInvalidJenkinsGitHubURLMessage("previous " + jenkinsGitHubURL),
			"previous " + jenkinsGitHubURL);
		_testValidateBuildParameterJenkinsGitHubURL(
			_getInvalidJenkinsGitHubURLMessage(jenkinsGitHubURL + " next"),
			jenkinsGitHubURL + " next");
		_testValidateBuildParameterJenkinsGitHubURL(
			_getInvalidJenkinsGitHubURLMessage(jenkinsGitHubURL + "&quot;"),
			jenkinsGitHubURL + "\"");
		_testValidateBuildParameterJenkinsGitHubURL(
			_getInvalidJenkinsGitHubURLMessage(jenkinsGitHubURL + "'"),
			jenkinsGitHubURL + "'");

		_testValidateBuildParameterJenkinsGitHubURL(null, "");
		_testValidateBuildParameterJenkinsGitHubURL(null, jenkinsGitHubURL);
		_testValidateBuildParameterJenkinsGitHubURL(null, null);
	}

	@Test
	public void testValidateBuildParameterPortalBatchTestSelector() {
		RootCauseAnalysisToolTopLevelBuildRunner
			rootCauseAnalysisToolTopLevelBuildRunner =
				_mockRootCauseAnalysisToolTopLevelBuildRunner();

		Mockito.doReturn(
			"functional-<b>"
		).when(
			rootCauseAnalysisToolTopLevelBuildRunner
		).getBuildParameter(
			"PORTAL_BATCH_NAME"
		);

		testEquals(
			"PORTAL_BATCH_TEST_SELECTOR is required for functional-&lt;b&gt;",
			_getFailureMessage(
				"_validateBuildParameterPortalBatchTestSelector",
				rootCauseAnalysisToolTopLevelBuildRunner));
	}

	@Test
	public void testValidateBuildParameterPortalGitHubURL() {
		_testValidateBuildParameterPortalGitHubURL(
			"PORTAL_GITHUB_URL is null", "");
		_testValidateBuildParameterPortalGitHubURL(
			"PORTAL_GITHUB_URL is null", null);
		_testValidateBuildParameterPortalGitHubURL(
			"PORTAL_GITHUB_URL should point to a liferay-portal GitHub URL",
			"https://github.com/liferay/liferay-portal-ee/tree/master");
		_testValidateBuildParameterPortalGitHubURL(
			_getInvalidPortalGitHubURLMessage(
				"https://example.com/liferay/liferay-portal/tree/master"),
			"https://example.com/liferay/liferay-portal/tree/master");
		_testValidateBuildParameterPortalGitHubURL(
			_getInvalidPortalGitHubURLMessage(
				"https://github.com/liferay/liferay-jenkins-ee/tree/master"),
			"https://github.com/liferay/liferay-jenkins-ee/tree/master");
		_testValidateBuildParameterPortalGitHubURL(
			_getInvalidPortalGitHubURLMessage(
				"https://github.com/liferay/liferay-portal/tree/&lt;b&gt;"),
			"https://github.com/liferay/liferay-portal/tree/<b>");

		String portalGitHubURL =
			"https://github.com/liferay/liferay-portal/tree/master";

		_testValidateBuildParameterPortalGitHubURL(
			_getInvalidPortalGitHubURLMessage("previous " + portalGitHubURL),
			"previous " + portalGitHubURL);
		_testValidateBuildParameterPortalGitHubURL(
			_getInvalidPortalGitHubURLMessage(portalGitHubURL + " next"),
			portalGitHubURL + " next");
		_testValidateBuildParameterPortalGitHubURL(
			_getInvalidPortalGitHubURLMessage(portalGitHubURL + "&quot;"),
			portalGitHubURL + "\"");
		_testValidateBuildParameterPortalGitHubURL(
			_getInvalidPortalGitHubURLMessage(portalGitHubURL + "'"),
			portalGitHubURL + "'");
		_testValidateBuildParameterPortalGitHubURL(null, portalGitHubURL);
	}

	@Test
	public void testValidateBuildParameterRetestCount() {
		_testValidateBuildParameterRetestCount(
			"RETEST_COUNT must be a number", "1.5");
		_testValidateBuildParameterRetestCount(
			"RETEST_COUNT must be a number", "<b>3</b>");
		_testValidateBuildParameterRetestCount(
			"RETEST_COUNT must be between 0 and 3", "-1");
		_testValidateBuildParameterRetestCount(
			"RETEST_COUNT must be between 0 and 3", "4");
		_testValidateBuildParameterRetestCount(null, "");
		_testValidateBuildParameterRetestCount(null, "0");
		_testValidateBuildParameterRetestCount(null, "3");
		_testValidateBuildParameterRetestCount(null, null);
	}

	private String _getFailureMessage(
		String methodName,
		RootCauseAnalysisToolTopLevelBuildRunner
			rootCauseAnalysisToolTopLevelBuildRunner) {

		try {
			ReflectionTestUtil.invoke(
				rootCauseAnalysisToolTopLevelBuildRunner, methodName,
				new Class<?>[0]);
		}
		catch (RuntimeException runtimeException) {
			Throwable throwable = runtimeException.getCause();

			if (!(throwable.getCause() instanceof IllegalStateException)) {
				throw runtimeException;
			}

			throwable = throwable.getCause();

			return throwable.getMessage();
		}

		return null;
	}

	private String _getInvalidJenkinsGitHubURLMessage(
		String escapedJenkinsGitHubURL) {

		return JenkinsResultsParserUtil.combine(
			"JENKINS_GITHUB_URL has an invalid Jenkins GitHub URL <a href=\"",
			escapedJenkinsGitHubURL, "\">", escapedJenkinsGitHubURL, "</a>");
	}

	private String _getInvalidPortalGitHubURLMessage(
		String escapedPortalGitHubURL) {

		return JenkinsResultsParserUtil.combine(
			"PORTAL_GITHUB_URL has an invalid Portal GitHub URL <a href=\"",
			escapedPortalGitHubURL, "\">", escapedPortalGitHubURL, "</a>");
	}

	private RootCauseAnalysisToolTopLevelBuildRunner
		_mockRootCauseAnalysisToolTopLevelBuildRunner() {

		RootCauseAnalysisToolTopLevelBuildRunner
			rootCauseAnalysisToolTopLevelBuildRunner = Mockito.mock(
				RootCauseAnalysisToolTopLevelBuildRunner.class);

		Mockito.doAnswer(
			invocationOnMock -> {
				throw new IllegalStateException(
					(String)invocationOnMock.getArgument(0));
			}
		).when(
			rootCauseAnalysisToolTopLevelBuildRunner
		).failBuildRunner(
			Mockito.anyString()
		);

		return rootCauseAnalysisToolTopLevelBuildRunner;
	}

	private void _testValidateBuildParameterJenkinsGitHubURL(
		String expectedFailureMessage, String jenkinsGitHubURL) {

		RootCauseAnalysisToolTopLevelBuildRunner
			rootCauseAnalysisToolTopLevelBuildRunner =
				_mockRootCauseAnalysisToolTopLevelBuildRunner();

		Mockito.doReturn(
			jenkinsGitHubURL
		).when(
			rootCauseAnalysisToolTopLevelBuildRunner
		).getBuildParameter(
			"JENKINS_GITHUB_URL"
		);

		testEquals(
			expectedFailureMessage,
			_getFailureMessage(
				"_validateBuildParameterJenkinsGitHubURL",
				rootCauseAnalysisToolTopLevelBuildRunner));
	}

	private void _testValidateBuildParameterPortalGitHubURL(
		String expectedFailureMessage, String portalGitHubURL) {

		RootCauseAnalysisToolTopLevelBuildRunner
			rootCauseAnalysisToolTopLevelBuildRunner =
				_mockRootCauseAnalysisToolTopLevelBuildRunner();

		Mockito.doReturn(
			portalGitHubURL
		).when(
			rootCauseAnalysisToolTopLevelBuildRunner
		).getBuildParameter(
			"PORTAL_GITHUB_URL"
		);

		Mockito.doReturn(
			"master"
		).when(
			rootCauseAnalysisToolTopLevelBuildRunner
		).getBuildParameter(
			"PORTAL_UPSTREAM_BRANCH_NAME"
		);

		testEquals(
			expectedFailureMessage,
			_getFailureMessage(
				"_validateBuildParameterPortalGitHubURL",
				rootCauseAnalysisToolTopLevelBuildRunner));
	}

	private void _testValidateBuildParameterRetestCount(
		String expectedFailureMessage, String retestCount) {

		RootCauseAnalysisToolTopLevelBuildRunner
			rootCauseAnalysisToolTopLevelBuildRunner =
				_mockRootCauseAnalysisToolTopLevelBuildRunner();

		Mockito.doReturn(
			retestCount
		).when(
			rootCauseAnalysisToolTopLevelBuildRunner
		).getBuildParameter(
			"RETEST_COUNT"
		);

		Mockito.doReturn(
			"3"
		).when(
			rootCauseAnalysisToolTopLevelBuildRunner
		).getJobPropertyValue(
			"maximum.retest.count"
		);

		testEquals(
			expectedFailureMessage,
			_getFailureMessage(
				"_validateBuildParameterRetestCount",
				rootCauseAnalysisToolTopLevelBuildRunner));
	}

}