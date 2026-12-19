/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Michael Hashimoto
 */
public class ControllerPortalTopLevelBuildData extends PortalTopLevelBuildData {

	public String getTestSuiteName() {
		String jobName = getJobName();

		Matcher matcher = _jobNamePattern.matcher(jobName);

		if (!matcher.find()) {
			throw new RuntimeException("Invalid job name " + jobName);
		}

		String testSuiteName = matcher.group("testSuiteName");

		if (testSuiteName == null) {
			testSuiteName = "default";
		}

		return testSuiteName;
	}

	public String getTestrayBuildName() {
		String testrayProjectName = getTestrayProjectName();

		if (testrayProjectName == null) {
			return null;
		}

		return JenkinsResultsParserUtil.combine(
			getTestrayRoutineName(), " - ", String.valueOf(getBuildNumber()),
			" - ",
			JenkinsResultsParserUtil.toDateString(
				new Date(getStartTime()), "yyyy-MM-dd[HH:mm:ss]",
				"America/Los_Angeles"));
	}

	public String getTestrayProjectName() {
		String testrayProjectName = Environment.get("TESTRAY_PROJECT_NAME");

		if (!JenkinsResultsParserUtil.isNullOrEmpty(testrayProjectName)) {
			return testrayProjectName;
		}

		return null;
	}

	public String getTestrayRoutineName() {
		String testrayProjectName = getTestrayProjectName();

		if (testrayProjectName == null) {
			return null;
		}

		String testrayRoutineName = Environment.get("TESTRAY_ROUTINE_NAME");

		if (!JenkinsResultsParserUtil.isNullOrEmpty(testrayRoutineName)) {
			return testrayRoutineName;
		}

		String testrayBuildType = Environment.get("TESTRAY_BUILD_TYPE");

		if (!JenkinsResultsParserUtil.isNullOrEmpty(testrayBuildType)) {
			return testrayBuildType;
		}

		return JenkinsResultsParserUtil.combine(
			"[", getPortalUpstreamBranchName(), "] ci:test:",
			getTestSuiteName());
	}

	protected ControllerPortalTopLevelBuildData(
		String runId, String jobName, String buildURL) {

		super(runId, jobName, buildURL);

		setPortalGitHubURL(_getPortalGitHubURL());
		setPortalRemoteGitRef(GitUtil.getRemoteGitRef(_getPortalGitHubURL()));
		setPortalUpstreamBranchName(_getPortalUpstreamBranchName());

		String jenkinsGitHubURL = getBuildParameter("JENKINS_GITHUB_URL");

		if (!JenkinsResultsParserUtil.isNullOrEmpty(jenkinsGitHubURL)) {
			setJenkinsGitHubURL(jenkinsGitHubURL);
		}
	}

	private String _getPortalGitHubURL() {
		String portalGitHubURL = Environment.get("PORTAL_GITHUB_URL");

		if (!JenkinsResultsParserUtil.isNullOrEmpty(portalGitHubURL)) {
			return portalGitHubURL;
		}

		String portalUpstreamBranchName = _getPortalUpstreamBranchName();

		return JenkinsResultsParserUtil.combine(
			"https://github.com/liferay/",
			JenkinsResultsParserUtil.getPortalRepositoryName(
				portalUpstreamBranchName),
			"/tree/", portalUpstreamBranchName);
	}

	private String _getPortalUpstreamBranchName() {
		String portalUpstreamBranch = getBuildParameter(
			"PORTAL_UPSTREAM_BRANCH");

		if (!JenkinsResultsParserUtil.isNullOrEmpty(portalUpstreamBranch)) {
			return portalUpstreamBranch;
		}

		String jobName = getJobName();

		Matcher matcher = _jobNamePattern.matcher(jobName);

		if (!matcher.find()) {
			throw new RuntimeException("Invalid job name " + jobName);
		}

		return matcher.group("upstreamBranchName");
	}

	private static final Pattern _jobNamePattern = Pattern.compile(
		"[^\\(]+\\((?<upstreamBranchName>[^_\\)]+)" +
			"(_(?<testSuiteName>[^\\)]+))?\\)");

}