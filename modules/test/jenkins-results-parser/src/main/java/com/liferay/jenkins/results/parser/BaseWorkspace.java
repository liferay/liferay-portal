/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import java.io.IOException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeoutException;

import org.json.JSONObject;

/**
 * @author Michael Hashimoto
 */
public abstract class BaseWorkspace implements Workspace {

	@Override
	public JSONObject getJSONObject() {
		return jsonObject;
	}

	@Override
	public WorkspaceGitRepository getPrimaryWorkspaceGitRepository() {
		return _primaryWorkspaceGitRepository;
	}

	@Override
	public synchronized List<WorkspaceGitRepository>
		getWorkspaceGitRepositories() {

		if (_workspaceGitRepositories != null) {
			return new ArrayList<>(_workspaceGitRepositories.values());
		}

		Map<String, WorkspaceGitRepository> workspaceGitRepositories =
			new HashMap<>();

		List<String> workspaceRepositoryDirNames =
			getWorkspaceRepositoryDirNames();

		if (workspaceRepositoryDirNames.isEmpty()) {
			_workspaceGitRepositories = workspaceGitRepositories;

			return new ArrayList<>(workspaceGitRepositories.values());
		}

		List<Callable<WorkspaceGitRepository>> callables = new ArrayList<>();

		for (final String workspaceRepositoryDirName :
				workspaceRepositoryDirNames) {

			Callable<WorkspaceGitRepository> callable =
				new Callable<WorkspaceGitRepository>() {

					@Override
					public WorkspaceGitRepository call() {
						return GitRepositoryFactory.getWorkspaceGitRepository(
							workspaceRepositoryDirName);
					}

				};

			callables.add(callable);
		}

		ParallelExecutor<WorkspaceGitRepository> parallelExecutor =
			new ParallelExecutor<>(
				callables, false, threadPoolExecutor, true,
				"getWorkspaceGitRepositories");

		try {
			for (WorkspaceGitRepository workspaceGitRepository :
					parallelExecutor.execute()) {

				workspaceGitRepositories.put(
					workspaceGitRepository.getDirectoryName(),
					workspaceGitRepository);
			}

			_workspaceGitRepositories = workspaceGitRepositories;

			return new ArrayList<>(workspaceGitRepositories.values());
		}
		catch (TimeoutException timeoutException) {
			throw new RuntimeException(timeoutException);
		}
	}

	@Override
	public synchronized WorkspaceGitRepository getWorkspaceGitRepository(
		String repositoryDirName) {

		if (_workspaceGitRepositories == null) {
			getWorkspaceGitRepositories();
		}

		return _workspaceGitRepositories.get(repositoryDirName);
	}

	@Override
	public void setUp() {
		List<Callable<Object>> callables = new ArrayList<>();

		for (final WorkspaceGitRepository workspaceGitRepository :
				getWorkspaceGitRepositories()) {

			Callable<Object> callable = new Callable<Object>() {

				@Override
				public Object call() {
					workspaceGitRepository.setUp();

					return null;
				}

			};

			callables.add(callable);
		}

		ParallelExecutor<Object> parallelExecutor = new ParallelExecutor<>(
			callables, false, threadPoolExecutor, true, "setUp");

		try {
			parallelExecutor.execute();
		}
		catch (TimeoutException timeoutException) {
			throw new RuntimeException(timeoutException);
		}

		writePropertiesFiles();
	}

	@Override
	public synchronized void startSynchronizeToGitHubDev() {
		startSynchronizeToGitHubDev(true);
	}

	@Override
	public synchronized void startSynchronizeToGitHubDev(
		boolean synchronizePrimaryWorkspaceGitRepository) {

		if (synchronizePrimaryWorkspaceGitRepository) {
			_primaryWorkspaceGitRepository.synchronizeToGitHubDev();
		}

		if (_parallelExecutor != null) {
			return;
		}

		List<Callable<Object>> callables = new ArrayList<>();

		for (final WorkspaceGitRepository workspaceGitRepository :
				getWorkspaceGitRepositories()) {

			if (synchronizePrimaryWorkspaceGitRepository &&
				workspaceGitRepository.equals(_primaryWorkspaceGitRepository)) {

				continue;
			}

			Callable<Object> callable =
				new ParallelExecutor.SequentialCallable<Object>(
					workspaceGitRepository.getName()) {

					@Override
					public Object call() {
						workspaceGitRepository.synchronizeToGitHubDev();

						return null;
					}

				};

			callables.add(callable);
		}

		_parallelExecutor = new ParallelExecutor<>(
			callables, threadPoolExecutor, "startSynchronizeToGitHubDev");

		_parallelExecutor.start();
	}

	@Override
	public synchronized void synchronizeToGitHubDev() {
		startSynchronizeToGitHubDev();

		waitForSynchronizeToGitHubDev();
	}

	@Override
	public void tearDown() {
		List<Callable<Object>> callables = new ArrayList<>();

		for (final WorkspaceGitRepository workspaceGitRepository :
				getWorkspaceGitRepositories()) {

			Callable<Object> callable = new Callable<Object>() {

				@Override
				public Object call() {
					try {
						workspaceGitRepository.tearDown();
					}
					catch (Exception exception) {
						exception.printStackTrace();
					}

					return null;
				}

			};

			callables.add(callable);
		}

		ParallelExecutor<Object> parallelExecutor = new ParallelExecutor<>(
			callables, threadPoolExecutor, "tearDown");

		try {
			parallelExecutor.execute();
		}
		catch (TimeoutException timeoutException) {
			throw new RuntimeException(timeoutException);
		}
	}

	@Override
	public void waitForSynchronizeToGitHubDev() {
		if (_parallelExecutor == null) {
			throw new RuntimeException(
				"Synchronize to GitHub dev did not start");
		}

		try {
			_parallelExecutor.waitFor();
		}
		catch (TimeoutException timeoutException) {
			throw new RuntimeException(timeoutException);
		}
	}

	@Override
	public void writePropertiesFiles() {
		for (WorkspaceGitRepository workspaceGitRepository :
				getWorkspaceGitRepositories()) {

			workspaceGitRepository.writePropertiesFiles();
		}
	}

	protected BaseWorkspace(JSONObject jsonObject) {
		this.jsonObject = jsonObject;

		_validateKeys();

		_primaryWorkspaceGitRepository =
			GitRepositoryFactory.getWorkspaceGitRepository(
				this.jsonObject.getString("primary_repository_name"),
				this.jsonObject.getString("primary_upstream_branch_name"));

		BuildDatabase buildDatabase = BuildDatabaseUtil.getBuildDatabase();

		_workspaceGitRepositories = new HashMap<>();

		for (final String workspaceRepositoryDirName :
				getWorkspaceRepositoryDirNames()) {

			try {
				_workspaceGitRepositories.put(
					workspaceRepositoryDirName,
					buildDatabase.getWorkspaceGitRepository(
						workspaceRepositoryDirName));
			}
			catch (Exception exception) {
				exception.printStackTrace();
			}
		}
	}

	protected BaseWorkspace(
		String primaryRepositoryName, String upstreamBranchName) {

		this(primaryRepositoryName, upstreamBranchName, null);
	}

	protected BaseWorkspace(
		String primaryRepositoryName, String upstreamBranchName,
		String jobName) {

		_primaryWorkspaceGitRepository =
			GitRepositoryFactory.getWorkspaceGitRepository(
				primaryRepositoryName, upstreamBranchName);

		jsonObject = new JSONObject();

		jsonObject.put(
			"primary_repository_dir_name",
			_primaryWorkspaceGitRepository.getDirectoryName()
		).put(
			"primary_repository_name", _primaryWorkspaceGitRepository.getName()
		).put(
			"primary_upstream_branch_name",
			_primaryWorkspaceGitRepository.getUpstreamBranchName()
		);

		try {
			String workspaceRepositoryDirNames =
				JenkinsResultsParserUtil.removeDuplicates(
					",",
					JenkinsResultsParserUtil.getProperty(
						JenkinsResultsParserUtil.getBuildProperties(),
						"workspace.repository.dir.names",
						_primaryWorkspaceGitRepository.getName(),
						_primaryWorkspaceGitRepository.getUpstreamBranchName(),
						jobName));

			if (!JenkinsResultsParserUtil.isPortalPrivateEnabled(
					_primaryWorkspaceGitRepository.getUpstreamBranchName())) {

				workspaceRepositoryDirNames =
					_removePortalPrivateRepositoryDirName(
						workspaceRepositoryDirNames);
			}

			jsonObject.put(
				"workspace_repository_dir_names", workspaceRepositoryDirNames);
		}
		catch (IOException ioException) {
			throw new RuntimeException(ioException);
		}

		_validateKeys();
	}

	protected List<String> getWorkspaceRepositoryDirNames() {
		if (_workspaceRepositoryDirNames != null) {
			return _workspaceRepositoryDirNames;
		}

		String workspaceRepositoryDirNamesString = jsonObject.optString(
			"workspace_repository_dir_names");

		if (JenkinsResultsParserUtil.isNullOrEmpty(
				workspaceRepositoryDirNamesString)) {

			return Collections.emptyList();
		}

		workspaceRepositoryDirNamesString =
			workspaceRepositoryDirNamesString.trim();

		_workspaceRepositoryDirNames = Collections.unmodifiableList(
			Arrays.asList(
				workspaceRepositoryDirNamesString.split("\\s*,\\s*")));

		return _workspaceRepositoryDirNames;
	}

	protected void updateBuildDatabase() {
		BuildDatabase buildDatabase = BuildDatabaseUtil.getBuildDatabase();

		buildDatabase.putWorkspace(
			_primaryWorkspaceGitRepository.getDirectoryName(), this);
	}

	protected static final ThreadPoolExecutor threadPoolExecutor =
		JenkinsResultsParserUtil.getNewThreadPoolExecutor(16, true);

	protected final JSONObject jsonObject;

	private String _removePortalPrivateRepositoryDirName(
		String workspaceRepositoryDirNames) {

		if (JenkinsResultsParserUtil.isNullOrEmpty(
				workspaceRepositoryDirNames)) {

			return workspaceRepositoryDirNames;
		}

		String portalPrivateRepositoryDirName =
			JenkinsResultsParserUtil.getGitDirectoryName(
				"liferay-portal-ee", "master-private");

		if (portalPrivateRepositoryDirName.equals(
				_primaryWorkspaceGitRepository.getDirectoryName())) {

			return workspaceRepositoryDirNames;
		}

		List<String> workspaceRepositoryDirNamesList = new ArrayList<>();

		for (String workspaceRepositoryDirName :
				workspaceRepositoryDirNames.split(",")) {

			workspaceRepositoryDirName = workspaceRepositoryDirName.trim();

			if (workspaceRepositoryDirName.equals(
					portalPrivateRepositoryDirName)) {

				continue;
			}

			workspaceRepositoryDirNamesList.add(workspaceRepositoryDirName);
		}

		return JenkinsResultsParserUtil.join(
			",", workspaceRepositoryDirNamesList);
	}

	private void _validateKeys() {
		for (String requiredKey : _REQUIRED_KEYS) {
			if (!jsonObject.has(requiredKey)) {
				throw new RuntimeException("Missing " + requiredKey);
			}
		}
	}

	private static final String[] _REQUIRED_KEYS = {
		"primary_repository_dir_name", "primary_repository_name",
		"primary_upstream_branch_name", "workspace_repository_dir_names"
	};

	private ParallelExecutor<Object> _parallelExecutor;
	private final WorkspaceGitRepository _primaryWorkspaceGitRepository;
	private Map<String, WorkspaceGitRepository> _workspaceGitRepositories;
	private List<String> _workspaceRepositoryDirNames;

}