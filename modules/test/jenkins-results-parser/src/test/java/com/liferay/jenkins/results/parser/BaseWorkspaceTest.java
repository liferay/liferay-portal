/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.json.JSONArray;
import org.json.JSONObject;

import org.junit.After;
import org.junit.Assert;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Michael Hashimoto
 */
public class BaseWorkspaceTest extends com.liferay.jenkins.results.parser.Test {

	@After
	@Override
	public void tearDown() {
		super.tearDown();

		ReflectionTestUtil.setFieldValue(
			JenkinsResultsParserUtil.class, "_gitDirectoriesJSONArray", null);
		ReflectionTestUtil.setFieldValue(
			JenkinsResultsParserUtil.class, "_gitWorkingDirectoriesJSONArray",
			null);

		Map<String, WorkspaceGitRepository> workspaceGitRepositories =
			ReflectionTestUtil.getFieldValue(
				GitRepositoryFactory.class, "_workspaceGitRepositories");

		workspaceGitRepositories.clear();

		_executorService.shutdownNow();
	}

	@Test
	public void testGetWorkspaceGitRepository() throws Exception {
		BuildDatabaseUtil.setBuildDatabase(Mockito.mock(BuildDatabase.class));

		String gitDirectoryName = RandomTestUtil.randomString();

		ReflectionTestUtil.setFieldValue(
			JenkinsResultsParserUtil.class, "_gitDirectoriesJSONArray",
			new JSONArray(
			).put(
				new JSONObject(
				).put(
					"branch", "master"
				).put(
					"name", gitDirectoryName
				).put(
					"repository", gitDirectoryName
				)
			));

		ReflectionTestUtil.setFieldValue(
			JenkinsResultsParserUtil.class, "_gitWorkingDirectoriesJSONArray",
			new JSONArray());

		CountDownLatch releaseCountDownLatch = new CountDownLatch(1);
		CountDownLatch startCountDownLatch = new CountDownLatch(1);
		WorkspaceGitRepository workspaceGitRepository = Mockito.mock(
			WorkspaceGitRepository.class);

		Mockito.doAnswer(
			invocation -> {
				startCountDownLatch.countDown();

				releaseCountDownLatch.await(10, TimeUnit.SECONDS);

				return gitDirectoryName;
			}
		).when(
			workspaceGitRepository
		).getDirectoryName();

		Map<String, WorkspaceGitRepository> workspaceGitRepositories =
			ReflectionTestUtil.getFieldValue(
				GitRepositoryFactory.class, "_workspaceGitRepositories");

		workspaceGitRepositories.put(gitDirectoryName, workspaceGitRepository);

		BaseWorkspace baseWorkspace = Mockito.mock(
			BaseWorkspace.class, Mockito.CALLS_REAL_METHODS);

		ReflectionTestUtil.setFieldValue(
			baseWorkspace, "jsonObject",
			new JSONObject(
			).put(
				"workspace_repository_dir_names", gitDirectoryName
			));

		Future<List<WorkspaceGitRepository>> loadFuture =
			_executorService.submit(baseWorkspace::getWorkspaceGitRepositories);

		Assert.assertTrue(startCountDownLatch.await(10, TimeUnit.SECONDS));

		Future<WorkspaceGitRepository> lookupFuture = _executorService.submit(
			() -> baseWorkspace.getWorkspaceGitRepository(gitDirectoryName));

		try {
			Assert.fail(
				"Returned " + lookupFuture.get(1, TimeUnit.SECONDS) +
					" before the workspace Git repositories were loaded");
		}
		catch (TimeoutException timeoutException) {
		}

		releaseCountDownLatch.countDown();

		testSame(
			workspaceGitRepository, lookupFuture.get(10, TimeUnit.SECONDS));
		testEquals(
			Arrays.asList(workspaceGitRepository),
			loadFuture.get(10, TimeUnit.SECONDS));
	}

	@Test
	public void testGetWorkspaceRepositoryDirNames() {
		BaseWorkspace baseWorkspace = Mockito.mock(
			BaseWorkspace.class, Mockito.CALLS_REAL_METHODS);

		JSONObject jsonObject = new JSONObject();

		ReflectionTestUtil.setFieldValue(
			baseWorkspace, "jsonObject", jsonObject);

		testEquals(
			Collections.emptyList(),
			baseWorkspace.getWorkspaceRepositoryDirNames());

		jsonObject.put("workspace_repository_dir_names", " ");

		testEquals(
			Collections.emptyList(),
			baseWorkspace.getWorkspaceRepositoryDirNames());

		String workspaceRepositoryDirName1 = RandomTestUtil.randomString();
		String workspaceRepositoryDirName2 = RandomTestUtil.randomString();

		jsonObject.put(
			"workspace_repository_dir_names",
			JenkinsResultsParserUtil.combine(
				" ", workspaceRepositoryDirName1, " ,\t",
				workspaceRepositoryDirName2, " "));

		List<String> workspaceRepositoryDirNames =
			baseWorkspace.getWorkspaceRepositoryDirNames();

		testEquals(
			Arrays.asList(
				workspaceRepositoryDirName1, workspaceRepositoryDirName2),
			workspaceRepositoryDirNames);

		jsonObject.put(
			"workspace_repository_dir_names", RandomTestUtil.randomString());

		testSame(
			workspaceRepositoryDirNames,
			baseWorkspace.getWorkspaceRepositoryDirNames());

		_testGetWorkspaceRepositoryDirNamesPortalPrivateEnabledCases();
	}

	private WorkspaceGitRepository _newWorkspaceGitRepository(
		String directoryName, String name, String upstreamBranchName) {

		WorkspaceGitRepository workspaceGitRepository = Mockito.mock(
			WorkspaceGitRepository.class);

		Mockito.doReturn(
			directoryName
		).when(
			workspaceGitRepository
		).getDirectoryName();

		Mockito.doReturn(
			name
		).when(
			workspaceGitRepository
		).getName();

		Mockito.doReturn(
			upstreamBranchName
		).when(
			workspaceGitRepository
		).getUpstreamBranchName();

		return workspaceGitRepository;
	}

	private void _testGetWorkspaceRepositoryDirNamesPortalPrivateEnabled(
		List<String> expectedWorkspaceRepositoryDirNames,
		String portalPrivateEnabled, String primaryRepositoryName,
		String upstreamBranchName, List<String> workspaceRepositoryDirNames) {

		Properties buildProperties = new Properties();

		if (portalPrivateEnabled != null) {
			buildProperties.setProperty(
				"portal.private.enabled[" + upstreamBranchName + "]",
				portalPrivateEnabled);
		}

		buildProperties.setProperty(
			JenkinsResultsParserUtil.combine(
				"workspace.repository.dir.names[", primaryRepositoryName, "][",
				upstreamBranchName, "]"),
			JenkinsResultsParserUtil.join(",", workspaceRepositoryDirNames));

		JenkinsResultsParserUtil.setBuildProperties(buildProperties);

		BaseWorkspace baseWorkspace = new DefaultWorkspace(
			primaryRepositoryName, upstreamBranchName);

		testEquals(
			expectedWorkspaceRepositoryDirNames,
			baseWorkspace.getWorkspaceRepositoryDirNames());
	}

	private void _testGetWorkspaceRepositoryDirNamesPortalPrivateEnabledCases() {
		BuildDatabaseUtil.setBuildDatabase(Mockito.mock(BuildDatabase.class));

		ReflectionTestUtil.setFieldValue(
			JenkinsResultsParserUtil.class, "_gitDirectoriesJSONArray",
			new JSONArray(
			).put(
				new JSONObject(
				).put(
					"branch", "master"
				).put(
					"name", "liferay-portal"
				).put(
					"repository", "liferay-portal"
				)
			).put(
				new JSONObject(
				).put(
					"branch", "master-private"
				).put(
					"name", "liferay-portal-master-private"
				).put(
					"repository", "liferay-portal-ee"
				)
			));

		ReflectionTestUtil.setFieldValue(
			JenkinsResultsParserUtil.class, "_gitWorkingDirectoriesJSONArray",
			new JSONArray());

		Map<String, WorkspaceGitRepository> workspaceGitRepositories =
			ReflectionTestUtil.getFieldValue(
				GitRepositoryFactory.class, "_workspaceGitRepositories");

		workspaceGitRepositories.put(
			"liferay-portal",
			_newWorkspaceGitRepository(
				"liferay-portal", "liferay-portal", "master"));
		workspaceGitRepositories.put(
			"liferay-portal-master-private",
			_newWorkspaceGitRepository(
				"liferay-portal-master-private", "liferay-portal-ee",
				"master-private"));

		String workspaceRepositoryDirName = RandomTestUtil.randomString();

		List<String> workspaceRepositoryDirNames = Arrays.asList(
			workspaceRepositoryDirName, "liferay-portal",
			"liferay-portal-master-private");

		_testGetWorkspaceRepositoryDirNamesPortalPrivateEnabled(
			Arrays.asList(workspaceRepositoryDirName, "liferay-portal"),
			"false", "liferay-portal", "master", workspaceRepositoryDirNames);
		_testGetWorkspaceRepositoryDirNamesPortalPrivateEnabled(
			workspaceRepositoryDirNames, "false", "liferay-portal-ee",
			"master-private", workspaceRepositoryDirNames);
		_testGetWorkspaceRepositoryDirNamesPortalPrivateEnabled(
			workspaceRepositoryDirNames, "true", "liferay-portal", "master",
			workspaceRepositoryDirNames);
		_testGetWorkspaceRepositoryDirNamesPortalPrivateEnabled(
			workspaceRepositoryDirNames, null, "liferay-portal", "master",
			workspaceRepositoryDirNames);
	}

	private final ExecutorService _executorService =
		Executors.newFixedThreadPool(2);

}
