/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser.test.clazz.group;

import com.liferay.jenkins.results.parser.JenkinsResultsParserUtil;
import com.liferay.jenkins.results.parser.PortalGitWorkingDirectory;
import com.liferay.jenkins.results.parser.PortalTestClassJob;
import com.liferay.jenkins.results.parser.RandomTestUtil;
import com.liferay.jenkins.results.parser.test.clazz.TestClass;

import java.io.File;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;

import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import org.mockito.Mockito;

/**
 * @author Michael Hashimoto
 */
public class WorkspacesBatchTestClassGroupTest
	extends com.liferay.jenkins.results.parser.Test {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_portalDir = BatchTestClassGroupTestUtil.newGitWorkingDirectory(
			temporaryFolder.newFolder());
		_portalPrivateDir = BatchTestClassGroupTestUtil.newGitWorkingDirectory(
			temporaryFolder.newFolder());

		_modifiedWorkspaceDir = _newWorkspaceDir(_portalDir, "modified");
		_unmodifiedWorkspaceDir = _newWorkspaceDir(_portalDir, "unmodified");
		_newWorkspaceDir(_portalPrivateDir, "modified");
		_privateWorkspaceDir = _newWorkspaceDir(_portalPrivateDir, "private");
	}

	@Test
	public void testSetTestClassesWorkspacesCompile() {
		_assertTestClassFiles(
			new WorkspacesCompileBatchTestClassGroup(
				"workspaces-compile", _mockPortalTestClassJob(true)),
			_modifiedWorkspaceDir, _privateWorkspaceDir);
	}

	@Test
	public void testSetTestClassesWorkspacesIntegration() {
		_assertTestClassFiles(
			new WorkspacesModulesJUnitBatchTestClassGroup(
				"workspaces-integration", _mockPortalTestClassJob(true)),
			new File(
				_modifiedWorkspaceDir,
				"modules/foo-test/src/testIntegration/java/FooTest.java"),
			new File(
				_privateWorkspaceDir,
				"modules/foo-test/src/testIntegration/java/FooTest.java"));
	}

	@Test
	public void testSetTestClassesWorkspacesIntegrationWhenTestRelevantChangesIsFalse() {
		_assertTestClassFiles(
			new WorkspacesModulesJUnitBatchTestClassGroup(
				"workspaces-integration", _mockPortalTestClassJob(false)),
			new File(
				_modifiedWorkspaceDir,
				"modules/foo-test/src/testIntegration/java/FooTest.java"),
			new File(
				_privateWorkspaceDir,
				"modules/foo-test/src/testIntegration/java/FooTest.java"),
			new File(
				_unmodifiedWorkspaceDir,
				"modules/foo-test/src/testIntegration/java/FooTest.java"));
	}

	@Test
	public void testSetTestClassesWorkspacesJSUnit() {
		_assertTestClassFiles(
			new WorkspacesJSUnitModulesBatchTestClassGroup(
				"workspaces-js-unit", _mockPortalTestClassJob(true)),
			new File(_modifiedWorkspaceDir, "modules/foo-web"),
			new File(_privateWorkspaceDir, "modules/foo-web"));
	}

	@Test
	public void testSetTestClassesWorkspacesJSUnitWhenTestRelevantChangesIsFalse() {
		_assertTestClassFiles(
			new WorkspacesJSUnitModulesBatchTestClassGroup(
				"workspaces-js-unit", _mockPortalTestClassJob(false)),
			new File(_modifiedWorkspaceDir, "modules/foo-web"),
			new File(_privateWorkspaceDir, "modules/foo-web"),
			new File(_unmodifiedWorkspaceDir, "modules/foo-web"));
	}

	@Test
	public void testSetTestClassesWorkspacesUnit() {
		_assertTestClassFiles(
			new WorkspacesModulesJUnitBatchTestClassGroup(
				"workspaces-unit", _mockPortalTestClassJob(true)),
			new File(
				_modifiedWorkspaceDir,
				"modules/foo-impl/src/test/java/FooTest.java"),
			new File(
				_privateWorkspaceDir,
				"modules/foo-impl/src/test/java/FooTest.java"));
	}

	@Test
	public void testSetTestClassesWorkspacesUnitWhenTestRelevantChangesIsFalse() {
		_assertTestClassFiles(
			new WorkspacesModulesJUnitBatchTestClassGroup(
				"workspaces-unit", _mockPortalTestClassJob(false)),
			new File(
				_modifiedWorkspaceDir,
				"modules/foo-impl/src/test/java/FooTest.java"),
			new File(
				_privateWorkspaceDir,
				"modules/foo-impl/src/test/java/FooTest.java"),
			new File(
				_unmodifiedWorkspaceDir,
				"modules/foo-impl/src/test/java/FooTest.java"));
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private void _assertTestClassFiles(
		BatchTestClassGroup batchTestClassGroup,
		File... expectedTestClassFiles) {

		List<File> testClassFiles = new ArrayList<>();

		for (TestClass testClass : batchTestClassGroup.getTestClasses()) {
			testClassFiles.add(
				JenkinsResultsParserUtil.getCanonicalFile(
					testClass.getTestClassFile()));
		}

		Assert.assertEquals(
			new HashSet<>(Arrays.asList(expectedTestClassFiles)),
			new HashSet<>(testClassFiles));
		Assert.assertEquals(
			testClassFiles.toString(), expectedTestClassFiles.length,
			testClassFiles.size());
	}

	private PortalTestClassJob _mockPortalTestClassJob(
		boolean testRelevantChanges) {

		Properties jobProperties = new Properties();

		jobProperties.setProperty(
			"modules.includes[workspaces-js-unit]", "workspaces/**");
		jobProperties.setProperty(
			"test.batch.class.names.filter[workspaces-integration]",
			"workspaces/**/src/testIntegration/**/*Test.java");
		jobProperties.setProperty(
			"test.batch.class.names.filter[workspaces-unit]",
			"workspaces/**/src/test/**/*Test.java");
		jobProperties.setProperty(
			"test.batch.class.names.includes.workspaces" +
				"[workspaces-integration]",
			"**/src/testIntegration/**/*Test.java");
		jobProperties.setProperty(
			"test.batch.class.names.includes.workspaces[workspaces-unit]",
			"**/src/test/**/*Test.java");
		jobProperties.setProperty(
			"test.batch.class.names.includes[workspaces-integration]",
			"workspaces/**/src/testIntegration/**/*Test.java");
		jobProperties.setProperty(
			"test.batch.class.names.includes[workspaces-unit]",
			"workspaces/**/src/test/**/*Test.java");
		jobProperties.setProperty(
			"test.relevant.changes[relevant]",
			String.valueOf(testRelevantChanges));

		PortalTestClassJob portalTestClassJob =
			BatchTestClassGroupTestUtil.getPortalTestClassJob(
				jobProperties, Collections.<File>emptyList(), _portalDir);

		PortalGitWorkingDirectory portalGitWorkingDirectory =
			portalTestClassJob.getPortalGitWorkingDirectory();

		Mockito.doReturn(
			Arrays.asList(
				new File(
					_modifiedWorkspaceDir, "modules/foo-web/test/Foo.test.js"),
				new File(
					_portalPrivateDir,
					"workspaces/modified/modules/foo-web/test/Foo.test.js"),
				new File(
					_privateWorkspaceDir, "modules/foo-web/test/Foo.test.js"),
				new File(
					_unmodifiedWorkspaceDir,
					"modules/foo-web/test/Foo.test.js"))
		).when(
			portalGitWorkingDirectory
		).getJSUnitFiles();

		Mockito.doReturn(
			Arrays.asList(
				new File(_modifiedWorkspaceDir, "build.gradle"),
				new File(_portalDir, "workspaces/deleted/build.gradle"),
				new File(_portalDir, "workspaces/refresh.sh"))
		).when(
			portalGitWorkingDirectory
		).getModifiedFilesList();

		Mockito.doReturn(
			Arrays.asList(
				new File(_portalPrivateDir, "workspaces/deleted/build.gradle"),
				new File(_privateWorkspaceDir, "build.gradle"))
		).when(
			portalGitWorkingDirectory
		).getModifiedPrivateWorkspaceFilesList();

		Mockito.doReturn(
			_portalPrivateDir
		).when(
			portalGitWorkingDirectory
		).getPortalPrivateDir();

		return portalTestClassJob;
	}

	private File _newWorkspaceDir(File portalDir, String workspaceName)
		throws Exception {

		File workspaceDir = new File(portalDir, "workspaces/" + workspaceName);

		JenkinsResultsParserUtil.write(
			new File(workspaceDir, "modules/foo-web/package.json"),
			String.valueOf(
				new JSONObject(
				).put(
					"scripts",
					new JSONObject(
					).put(
						"test", RandomTestUtil.randomString()
					)
				)));

		for (String testDirPath :
				new String[] {
					"modules/foo-impl/src/test/java",
					"modules/foo-test/src/testIntegration/java"
				}) {

			File testDir = new File(workspaceDir, testDirPath);

			testDir.mkdirs();

			BatchTestClassGroupTestUtil.newTestClassFile("FooTest", testDir);
		}

		return workspaceDir;
	}

	private File _modifiedWorkspaceDir;
	private File _portalDir;
	private File _portalPrivateDir;
	private File _privateWorkspaceDir;
	private File _unmodifiedWorkspaceDir;

}