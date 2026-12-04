/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import com.liferay.jenkins.results.parser.history.HistoryFactory;
import com.liferay.jenkins.results.parser.history.JobHistory;
import com.liferay.jenkins.results.parser.test.clazz.group.BatchTestClassGroup;
import com.liferay.jenkins.results.parser.test.clazz.group.PlaywrightSegmentTestClassGroup;
import com.liferay.jenkins.results.parser.test.clazz.group.SegmentTestClassGroup;

import java.io.File;

import java.net.URL;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.json.JSONArray;
import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Brittney Nguyen
 */
public class BaseJobTest extends com.liferay.jenkins.results.parser.Test {

	@Test
	public void testGetBuildHistory() {
		BaseJob baseJob = Mockito.mock(BaseJob.class);
		JenkinsMaster jenkinsMaster = Mockito.mock(JenkinsMaster.class);

		Mockito.doCallRealMethod(
		).when(
			baseJob
		).getBuildHistory(
			jenkinsMaster
		);

		String buildURL1 = RandomTestUtil.randomString();
		String buildURL2 = RandomTestUtil.randomString();
		String buildURL3 = RandomTestUtil.randomString();

		Mockito.doReturn(
			Arrays.asList(buildURL3, buildURL2, buildURL1)
		).when(
			baseJob
		).getBuildHistoryURLs(
			jenkinsMaster
		);

		try (MockedStatic<BuildFactory> buildFactoryMockedStatic =
				Mockito.mockStatic(BuildFactory.class);
			MockedStatic<JenkinsAPIUtil> jenkinsAPIUtilMockedStatic =
				Mockito.mockStatic(JenkinsAPIUtil.class)) {

			Build build1 = Mockito.mock(Build.class);

			buildFactoryMockedStatic.when(
				() -> BuildFactory.newBuild(buildURL1, (Build)null)
			).thenReturn(
				build1
			);

			Build build3 = Mockito.mock(Build.class);

			buildFactoryMockedStatic.when(
				() -> BuildFactory.newBuild(buildURL3, (Build)null)
			).thenReturn(
				build3
			);

			jenkinsAPIUtilMockedStatic.when(
				() -> JenkinsAPIUtil.isBuildAvailable(buildURL1)
			).thenReturn(
				true
			);

			jenkinsAPIUtilMockedStatic.when(
				() -> JenkinsAPIUtil.isBuildAvailable(buildURL2)
			).thenReturn(
				false
			);

			jenkinsAPIUtilMockedStatic.when(
				() -> JenkinsAPIUtil.isBuildAvailable(buildURL3)
			).thenReturn(
				true
			);

			Assert.assertEquals(
				Arrays.asList(build3, build1),
				baseJob.getBuildHistory(jenkinsMaster));

			buildFactoryMockedStatic.verify(
				() -> BuildFactory.newBuild(buildURL2, (Build)null),
				Mockito.never());
		}
	}

	@Test
	public void testGetBuildHistoryURLs() {
		BaseJob baseJob = Mockito.mock(BaseJob.class);
		JenkinsMaster jenkinsMaster = Mockito.mock(JenkinsMaster.class);

		Mockito.doCallRealMethod(
		).when(
			baseJob
		).getBuildHistoryURLs(
			jenkinsMaster
		);

		Mockito.doReturn(
			new JSONObject(
			).put(
				"builds",
				new JSONArray(
				).put(
					new JSONObject(
					).put(
						"number", 3
					)
				).put(
					new JSONObject(
					).put(
						"number", 2
					)
				).put(
					new JSONObject(
					).put(
						"number", 1
					)
				)
			)
		).when(
			baseJob
		).getJobJSONObject(
			jenkinsMaster, "builds[number]"
		);

		String jobName = RandomTestUtil.randomString();

		Mockito.doReturn(
			jobName
		).when(
			baseJob
		).getJobName();

		String jenkinsMasterURL = "https://" + RandomTestUtil.randomString();

		Mockito.doReturn(
			jenkinsMasterURL
		).when(
			jenkinsMaster
		).getURL();

		try (MockedStatic<BuildFactory> buildFactoryMockedStatic =
				Mockito.mockStatic(BuildFactory.class);
			MockedStatic<JenkinsAPIUtil> jenkinsAPIUtilMockedStatic =
				Mockito.mockStatic(JenkinsAPIUtil.class)) {

			String jobURL = JenkinsResultsParserUtil.combine(
				jenkinsMasterURL, "/job/", jobName);

			Assert.assertEquals(
				Arrays.asList(jobURL + "/3", jobURL + "/2", jobURL + "/1"),
				baseJob.getBuildHistoryURLs(jenkinsMaster));

			buildFactoryMockedStatic.verifyNoInteractions();
			jenkinsAPIUtilMockedStatic.verifyNoInteractions();
		}
	}

	@Test
	public void testGetJobHistory() {
		Map<String, JobHistory> jobHistories = ReflectionTestUtil.getFieldValue(
			HistoryFactory.class, "_jobHistories");

		JobHistory jobJobHistory = Mockito.mock(JobHistory.class);
		String jobUpstreamBranchName = RandomTestUtil.randomString();

		jobHistories.put(jobUpstreamBranchName, jobJobHistory);

		JobHistory workingDirectoryJobHistory = Mockito.mock(JobHistory.class);
		String workingDirectoryUpstreamBranchName =
			RandomTestUtil.randomString();

		jobHistories.put(
			workingDirectoryUpstreamBranchName, workingDirectoryJobHistory);

		PortalAppReleaseJob portalAppReleaseJob = Mockito.mock(
			PortalAppReleaseJob.class, Mockito.CALLS_REAL_METHODS);

		PortalGitWorkingDirectory portalGitWorkingDirectory = Mockito.mock(
			PortalGitWorkingDirectory.class);

		Mockito.doReturn(
			workingDirectoryUpstreamBranchName
		).when(
			portalGitWorkingDirectory
		).getUpstreamBranchName();

		PortalGitRepositoryJob portalGitRepositoryJob = Mockito.mock(
			PortalGitRepositoryJob.class, Mockito.CALLS_REAL_METHODS);

		Mockito.doReturn(
			portalGitWorkingDirectory
		).when(
			portalGitRepositoryJob
		).getPortalGitWorkingDirectory();

		Mockito.doReturn(
			jobUpstreamBranchName
		).when(
			portalGitRepositoryJob
		).getUpstreamBranchName();

		Assert.assertSame(
			jobJobHistory, portalGitRepositoryJob.getJobHistory());

		Mockito.doReturn(
			portalGitWorkingDirectory
		).when(
			portalAppReleaseJob
		).getPortalGitWorkingDirectory();

		Assert.assertSame(
			workingDirectoryJobHistory, portalAppReleaseJob.getJobHistory());
	}

	@Test
	public void testGetWorkspaceNames() {
		String workspaceName1 = RandomTestUtil.randomString();
		String workspaceName2 = RandomTestUtil.randomString();

		_testGetWorkspaceNames(
			new TreeSet<>(Arrays.asList(workspaceName1, workspaceName2)),
			Arrays.asList(
				Arrays.asList(workspaceName1, null, workspaceName2),
				Arrays.asList(workspaceName1)));

		_testGetWorkspaceNames(
			Collections.emptySet(), Arrays.asList(Arrays.asList("", null)));
		_testGetWorkspaceNames(Collections.emptySet(), Collections.emptyList());
	}

	@Test
	public void testGetWorkspaceNamesSegmentTypes() throws Exception {
		Set<String> expectedWorkspaceNames = new TreeSet<>();
		List<SegmentTestClassGroup> segmentTestClassGroups = new ArrayList<>();

		for (Class<?> clazz : _getSegmentTestClassGroupClasses()) {
			SegmentTestClassGroup segmentTestClassGroup =
				(SegmentTestClassGroup)Mockito.mock(clazz);

			if (segmentTestClassGroup instanceof
					PlaywrightSegmentTestClassGroup) {

				String workspaceName = RandomTestUtil.randomString();

				Mockito.doReturn(
					workspaceName
				).when(
					(PlaywrightSegmentTestClassGroup)segmentTestClassGroup
				).getWorkspaceName();

				expectedWorkspaceNames.add(workspaceName);
			}

			segmentTestClassGroups.add(segmentTestClassGroup);
		}

		Assert.assertTrue(expectedWorkspaceNames.size() > 1);
		Assert.assertTrue(
			segmentTestClassGroups.size() > expectedWorkspaceNames.size());

		testEquals(
			expectedWorkspaceNames,
			_getWorkspaceNames(
				Collections.singletonList(segmentTestClassGroups)));
	}

	private List<Class<?>> _getSegmentTestClassGroupClasses() throws Exception {
		List<Class<?>> segmentTestClassGroupClasses = new ArrayList<>();

		URL url = SegmentTestClassGroup.class.getResource(
			"SegmentTestClassGroup.class");

		File file = new File(url.toURI());

		File parentFile = file.getParentFile();

		Package pkg = SegmentTestClassGroup.class.getPackage();

		for (String fileName :
				new TreeSet<>(Arrays.asList(parentFile.list()))) {

			if (!fileName.endsWith(".class") || fileName.contains("$")) {
				continue;
			}

			Class<?> clazz = Class.forName(
				JenkinsResultsParserUtil.combine(
					pkg.getName(), ".",
					fileName.substring(0, fileName.length() - 6)));

			if (!SegmentTestClassGroup.class.isAssignableFrom(clazz)) {
				continue;
			}

			segmentTestClassGroupClasses.add(clazz);
		}

		return segmentTestClassGroupClasses;
	}

	private Set<String> _getWorkspaceNames(
		List<List<SegmentTestClassGroup>> segmentTestClassGroupsList) {

		List<BatchTestClassGroup> batchTestClassGroups = new ArrayList<>();

		for (List<SegmentTestClassGroup> segmentTestClassGroups :
				segmentTestClassGroupsList) {

			BatchTestClassGroup batchTestClassGroup = Mockito.mock(
				BatchTestClassGroup.class);

			Mockito.doReturn(
				segmentTestClassGroups
			).when(
				batchTestClassGroup
			).getSegmentTestClassGroups();

			batchTestClassGroups.add(batchTestClassGroup);
		}

		BaseJob baseJob = Mockito.mock(BaseJob.class);

		Mockito.doReturn(
			batchTestClassGroups
		).when(
			baseJob
		).getBatchTestClassGroups();

		Mockito.doCallRealMethod(
		).when(
			baseJob
		).getSegmentTestClassGroups();

		Mockito.doCallRealMethod(
		).when(
			baseJob
		).getWorkspaceNames();

		return baseJob.getWorkspaceNames();
	}

	private void _testGetWorkspaceNames(
		Set<String> expectedWorkspaceNames,
		List<List<String>> workspaceNamesList) {

		List<List<SegmentTestClassGroup>> segmentTestClassGroupsList =
			new ArrayList<>();

		for (List<String> workspaceNames : workspaceNamesList) {
			List<SegmentTestClassGroup> segmentTestClassGroups =
				new ArrayList<>();

			for (String workspaceName : workspaceNames) {
				PlaywrightSegmentTestClassGroup
					playwrightSegmentTestClassGroup = Mockito.mock(
						PlaywrightSegmentTestClassGroup.class);

				if (workspaceName != null) {
					Mockito.doReturn(
						workspaceName
					).when(
						playwrightSegmentTestClassGroup
					).getWorkspaceName();
				}

				segmentTestClassGroups.add(playwrightSegmentTestClassGroup);
			}

			segmentTestClassGroupsList.add(segmentTestClassGroups);
		}

		testEquals(
			expectedWorkspaceNames,
			_getWorkspaceNames(segmentTestClassGroupsList));
	}

}