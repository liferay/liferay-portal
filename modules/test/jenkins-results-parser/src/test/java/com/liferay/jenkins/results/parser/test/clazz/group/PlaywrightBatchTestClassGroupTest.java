/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser.test.clazz.group;

import com.liferay.jenkins.results.parser.AntException;
import com.liferay.jenkins.results.parser.AntUtil;
import com.liferay.jenkins.results.parser.JenkinsResultsParserUtil;
import com.liferay.jenkins.results.parser.NotificationUtil;
import com.liferay.jenkins.results.parser.PortalGitWorkingDirectory;
import com.liferay.jenkins.results.parser.RandomTestUtil;
import com.liferay.jenkins.results.parser.ReflectionTestUtil;
import com.liferay.jenkins.results.parser.Shell;
import com.liferay.jenkins.results.parser.test.clazz.PlaywrightTestClassMethod;
import com.liferay.jenkins.results.parser.test.clazz.TestClass;
import com.liferay.jenkins.results.parser.test.clazz.TestClassMethod;

import java.io.File;

import java.lang.reflect.InvocationTargetException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import org.junit.After;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Calum Ragan
 */
public class PlaywrightBatchTestClassGroupTest
	extends com.liferay.jenkins.results.parser.Test {

	@After
	@Override
	public void tearDown() {
		super.tearDown();

		Set<File> playwrightBaseDirs = _getPlaywrightBaseDirs();

		playwrightBaseDirs.clear();

		Map<File, RuntimeException> playwrightJSONObjectRuntimeExceptions =
			_getPlaywrightJSONObjectRuntimeExceptions();

		playwrightJSONObjectRuntimeExceptions.clear();

		Map<File, JSONObject> playwrightJSONObjects =
			_getPlaywrightJSONObjects();

		playwrightJSONObjects.clear();
	}

	@Test
	public void testGetPlaywrightBaseDir() throws Exception {
		PlaywrightBatchTestClassGroup playwrightBatchTestClassGroup =
			Mockito.mock(PlaywrightBatchTestClassGroup.class);

		Mockito.doCallRealMethod(
		).when(
			playwrightBatchTestClassGroup
		).getPlaywrightBaseDir();

		File portalDir = temporaryFolder.newFolder();

		PortalGitWorkingDirectory portalGitWorkingDirectory = Mockito.mock(
			PortalGitWorkingDirectory.class);

		Mockito.doReturn(
			portalDir
		).when(
			portalGitWorkingDirectory
		).getWorkingDirectory();

		ReflectionTestUtil.setFieldValue(
			playwrightBatchTestClassGroup, "portalGitWorkingDirectory",
			portalGitWorkingDirectory);

		String workspaceName = RandomTestUtil.randomString();

		_writePlaywrightConfig(portalDir, workspaceName);

		String workspaceNameWithoutConfig = RandomTestUtil.randomString();

		File workspaceWithoutConfigDir = new File(
			portalDir,
			"workspaces/" + workspaceNameWithoutConfig + "/playwright-liferay");

		Assert.assertTrue(workspaceWithoutConfigDir.mkdirs());

		File playwrightBaseDir = new File(portalDir, "modules/test/playwright");

		_assertGetPlaywrightBaseDir(
			new File(
				portalDir,
				"workspaces/" + workspaceName + "/playwright-liferay"),
			playwrightBatchTestClassGroup, workspaceName);
		_assertGetPlaywrightBaseDir(
			playwrightBaseDir, playwrightBatchTestClassGroup,
			RandomTestUtil.randomString());
		_assertGetPlaywrightBaseDir(
			playwrightBaseDir, playwrightBatchTestClassGroup,
			workspaceNameWithoutConfig);
	}

	@Test
	public void testGetPlaywrightJSONObjectMissingReport() throws Exception {
		PlaywrightBatchTestClassGroup playwrightBatchTestClassGroup =
			Mockito.mock(PlaywrightBatchTestClassGroup.class);

		ReflectionTestUtil.setFieldValue(
			playwrightBatchTestClassGroup, "portalGitWorkingDirectory",
			Mockito.mock(PortalGitWorkingDirectory.class));

		String standardErrorTail = StringUtils.repeat("1", 5000);

		String standardError =
			RandomTestUtil.randomString() + standardErrorTail;

		String standardOutTail = StringUtils.repeat("0", 5000);

		String standardOut = RandomTestUtil.randomString() + standardOutTail;

		Shell.setInstance(
			Mockito.mock(
				Shell.class,
				invocation -> new Shell.ExecutionResult(
					1, standardError, standardOut)));

		String playwrightArgs = RandomTestUtil.randomString();

		try {
			ReflectionTestUtil.invoke(
				playwrightBatchTestClassGroup, "_getPlaywrightJSONObject",
				new Class<?>[] {String.class, File.class}, playwrightArgs,
				null);

			Assert.fail();
		}
		catch (RuntimeException runtimeException) {
			InvocationTargetException invocationTargetException =
				(InvocationTargetException)runtimeException.getCause();

			Throwable throwable = invocationTargetException.getCause();

			Assert.assertEquals(
				JenkinsResultsParserUtil.combine(
					"Playwright test listing \"", playwrightArgs,
					"\" did not write a JSON report (exit code 1)\n",
					"Standard output:\n", standardOutTail,
					"\nStandard error:\n", standardErrorTail),
				throwable.getMessage());
		}
	}

	@Test
	public void testGetPlaywrightVersion() throws Exception {
		File playwrightBaseDir = temporaryFolder.newFolder();

		String playwrightVersion = RandomTestUtil.randomString();

		_writePackageJSON(playwrightBaseDir, "dependencies", playwrightVersion);

		Assert.assertEquals(
			playwrightVersion,
			ReflectionTestUtil.invoke(
				Mockito.mock(PlaywrightBatchTestClassGroup.class),
				"_getPlaywrightVersion", new Class<?>[] {File.class},
				playwrightBaseDir));
	}

	@Test
	public void testGetPlaywrightVersionWorkspace() throws Exception {
		File playwrightBaseDir = new File(
			temporaryFolder.newFolder(),
			"workspaces/" + RandomTestUtil.randomString() +
				"/playwright-liferay");

		Assert.assertNull(
			ReflectionTestUtil.invoke(
				Mockito.mock(PlaywrightBatchTestClassGroup.class),
				"_getPlaywrightVersion", new Class<?>[] {File.class},
				playwrightBaseDir));

		String playwrightVersion = RandomTestUtil.randomString();

		_writePackageJSON(
			playwrightBaseDir, "devDependencies", playwrightVersion);

		Assert.assertEquals(
			playwrightVersion,
			ReflectionTestUtil.invoke(
				Mockito.mock(PlaywrightBatchTestClassGroup.class),
				"_getPlaywrightVersion", new Class<?>[] {File.class},
				playwrightBaseDir));
	}

	@Test
	public void testHasRunPlaywrightGradleTask() throws Exception {
		_testHasRunPlaywrightGradleTask("", false);
		_testHasRunPlaywrightGradleTask("apply plugin: \"base\"", false);
		_testHasRunPlaywrightGradleTask("task runPlaywright", true);
		_testHasRunPlaywrightGradleTask(null, false);
	}

	@Test
	public void testIsDatabaseTypeSupported() throws Exception {
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101", "database.types=mysql", false, null);
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101", null, true, null);
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-db2111", "database.types=db2", true,
			"database.types=mysql,postgresql");
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-db2111", "database.types=db2,mysql,oracle",
			true, null);
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-db2111",
			"testray.main.component.name=" + RandomTestUtil.randomString(),
			false, "database.types=mysql,postgresql");
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-db2111", null, false,
			"database.types=mysql,postgresql");
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-mysql84", "database.types=mysql", true,
			null);
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-mysql84-jdk21_zulu",
			"database.types=mysql", true, null);
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-mysql84_stable", "database.types=mysql",
			true, null);
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-oracle193",
			"database.types=db2,mysql,oracle", true, null);
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-oracle26ai",
			"database.types=db2,mysql,oracle", true, null);
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-oracle26ai", "database.types=mysql", false,
			null);
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-postgresql163", "database.types=db2",
			false, "database.types=mysql,postgresql");
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-postgresql163",
			"database.types=db2,mysql,oracle", false, null);
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-postgresql163", "database.types=mysql",
			false, null);
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-postgresql163", null, true,
			"database.types=mysql,postgresql");
		_testIsDatabaseTypeSupported(
			"playwright-js-tomcat101-postgresql163_stable",
			"database.types=mysql", false, null);
	}

	@Test
	public void testIsDatabaseTypeSupportedFailure() throws Exception {
		_testIsDatabaseTypeSupportedFailure(
			"playwright-js-tomcat101-mysql84", "database.types=MySQL");
		_testIsDatabaseTypeSupportedFailure(
			"playwright-js-tomcat101-postgresql163",
			"database.types=MySQL,postgresql");
	}

	@Test
	public void testIsDatabaseTypeSupportedWorkspace() throws Exception {
		_testIsDatabaseTypeSupportedWorkspace(
			"playwright-js-tomcat101-hypersonic", true,
			"jdbc:hsqldb:data/hypersonic/lportal");
		_testIsDatabaseTypeSupportedWorkspace(
			"playwright-js-tomcat101-mysql84", false,
			"jdbc:hsqldb:data/hypersonic/lportal");
		_testIsDatabaseTypeSupportedWorkspace(
			"playwright-js-tomcat101-mysql84", false,
			"jdbc:postgresql://database/lportal");
		_testIsDatabaseTypeSupportedWorkspace(
			"playwright-js-tomcat101-mysql84", true,
			"jdbc:mysql://database/lportal");
		_testIsDatabaseTypeSupportedWorkspace(
			"playwright-js-tomcat101-mysql84", true, null);
		_testIsDatabaseTypeSupportedWorkspace(
			"playwright-js-tomcat101-postgresql163", true,
			"jdbc:postgresql://database/lportal");
	}

	@Test
	public void testLoadPlaywrightJSONObjectCachesEachBaseDir()
		throws Exception {

		Set<File> playwrightBaseDirs = _getPlaywrightBaseDirs();

		File failedPlaywrightBaseDir = temporaryFolder.newFolder();

		playwrightBaseDirs.add(failedPlaywrightBaseDir);

		Map<File, RuntimeException> playwrightJSONObjectRuntimeExceptions =
			_getPlaywrightJSONObjectRuntimeExceptions();

		RuntimeException runtimeException1 = new RuntimeException();

		playwrightJSONObjectRuntimeExceptions.put(
			failedPlaywrightBaseDir, runtimeException1);

		File playwrightBaseDir = temporaryFolder.newFolder();

		JSONObject playwrightJSONObject = new JSONObject(
		).put(
			"config", new JSONObject()
		);

		_setPlaywrightJSONObject(playwrightBaseDir, playwrightJSONObject);

		PlaywrightBatchTestClassGroup playwrightBatchTestClassGroup =
			Mockito.mock(PlaywrightBatchTestClassGroup.class);

		Assert.assertSame(
			playwrightJSONObject,
			ReflectionTestUtil.invoke(
				playwrightBatchTestClassGroup, "_loadPlaywrightJSONObject",
				new Class<?>[] {File.class}, playwrightBaseDir));

		try {
			ReflectionTestUtil.invoke(
				playwrightBatchTestClassGroup, "_loadPlaywrightJSONObject",
				new Class<?>[] {File.class}, failedPlaywrightBaseDir);

			Assert.fail();
		}
		catch (RuntimeException runtimeException2) {
			InvocationTargetException invocationTargetException =
				(InvocationTargetException)runtimeException2.getCause();

			Assert.assertSame(
				runtimeException1, invocationTargetException.getCause());
		}
	}

	@Test
	public void testLoadPlaywrightJSONObjectWorkspace() throws Exception {
		File workspaceDir = new File(
			temporaryFolder.newFolder(),
			"workspaces/" + RandomTestUtil.randomString());

		File playwrightBaseDir = new File(workspaceDir, "playwright-liferay");

		JenkinsResultsParserUtil.write(
			new File(playwrightBaseDir, "build.gradle"), "task runPlaywright");

		List<Shell.ExecutionRequest> executionRequests = new ArrayList<>();

		JSONObject reportJSONObject = new JSONObject(
		).put(
			"config",
			new JSONObject(
			).put(
				"rootDir", RandomTestUtil.randomString()
			)
		);

		Shell.setInstance(
			Mockito.mock(
				Shell.class,
				invocation -> {
					Shell.ExecutionRequest executionRequest =
						invocation.getArgument(0);

					executionRequests.add(executionRequest);

					String[] commands = executionRequest.getCommands();

					Matcher matcher = _playwrightJSONOutputNamePattern.matcher(
						commands[0]);

					Assert.assertTrue(commands[0], matcher.find());

					JenkinsResultsParserUtil.write(
						new File(matcher.group(1)),
						reportJSONObject.toString());

					return new Shell.ExecutionResult(0, "", "");
				}));

		try (MockedStatic<AntUtil> antUtilMockedStatic = Mockito.mockStatic(
				AntUtil.class)) {

			JSONObject playwrightJSONObject = ReflectionTestUtil.invoke(
				Mockito.mock(PlaywrightBatchTestClassGroup.class),
				"_loadPlaywrightJSONObject", new Class<?>[] {File.class},
				playwrightBaseDir);

			Assert.assertTrue(
				playwrightJSONObject.toString(),
				reportJSONObject.similar(playwrightJSONObject));

			antUtilMockedStatic.verifyNoInteractions();
		}

		Shell.ExecutionRequest executionRequest = executionRequests.get(0);

		Assert.assertEquals(
			playwrightBaseDir.getPath(),
			String.valueOf(executionRequest.getBaseDir()));

		String[] commands = executionRequest.getCommands();

		Assert.assertTrue(
			commands[0],
			commands[0].contains(
				JenkinsResultsParserUtil.combine(
					JenkinsResultsParserUtil.getCanonicalPath(
						new File(workspaceDir, "gradlew")),
					" runPlaywright -Pplaywright.args=\"test --list ",
					"--reporter=json\"")));

		Assert.assertEquals(
			executionRequests.toString(), 1, executionRequests.size());
	}

	@Test
	public void testLoadPlaywrightJSONObjectWorkspaceWithoutRunPlaywright()
		throws Exception {

		File playwrightBaseDir = new File(
			temporaryFolder.newFolder(),
			"workspaces/" + RandomTestUtil.randomString() +
				"/playwright-liferay");

		Assert.assertTrue(playwrightBaseDir.mkdirs());

		try {
			ReflectionTestUtil.invoke(
				Mockito.mock(PlaywrightBatchTestClassGroup.class),
				"_loadPlaywrightJSONObject", new Class<?>[] {File.class},
				playwrightBaseDir);

			Assert.fail();
		}
		catch (RuntimeException runtimeException) {
			InvocationTargetException invocationTargetException =
				(InvocationTargetException)runtimeException.getCause();

			Throwable throwable = invocationTargetException.getCause();

			Assert.assertEquals(
				JenkinsResultsParserUtil.combine(
					"Unable to list Playwright tests in ",
					JenkinsResultsParserUtil.getCanonicalPath(
						playwrightBaseDir),
					" because its \"build.gradle\" does not have a ",
					"\"runPlaywright\" task"),
				throwable.getMessage());
		}
	}

	@Test
	public void testLoadPlaywrightJSONObjects() throws Exception {
		JSONObject reportJSONObject = new JSONObject(
		).put(
			"config",
			new JSONObject(
			).put(
				"rootDir", RandomTestUtil.randomString()
			)
		);

		String reportJSON = reportJSONObject.toString();

		_testLoadPlaywrightJSONObjects(1, reportJSONObject, reportJSON);
		_testLoadPlaywrightJSONObjects(2, reportJSONObject, "", reportJSON);
		_testLoadPlaywrightJSONObjects(
			2, reportJSONObject, RandomTestUtil.randomString(), reportJSON);
		_testLoadPlaywrightJSONObjects(2, reportJSONObject, null, reportJSON);
		_testLoadPlaywrightJSONObjects(
			3, reportJSONObject, null, "", reportJSON);
	}

	@Test
	public void testLoadPlaywrightJSONObjectsFailure() throws Exception {
		_testLoadPlaywrightJSONObjects(
			3, null, null, RandomTestUtil.randomString(), "");
		_testLoadPlaywrightJSONObjects(3, null, null, null, null);
	}

	@Test
	public void testLoadPlaywrightJSONObjectsSetupYarnFailure() {
		PlaywrightBatchTestClassGroup playwrightBatchTestClassGroup =
			Mockito.mock(PlaywrightBatchTestClassGroup.class);

		ReflectionTestUtil.setFieldValue(
			playwrightBatchTestClassGroup, "portalGitWorkingDirectory",
			Mockito.mock(PortalGitWorkingDirectory.class));

		AntException antException = new AntException();

		List<Throwable> throwables = new ArrayList<>();

		try (MockedStatic<AntUtil> antUtilMockedStatic = Mockito.mockStatic(
				AntUtil.class)) {

			antUtilMockedStatic.when(
				() -> AntUtil.callTarget(null, "build.xml", "setup-yarn")
			).thenThrow(
				antException
			);

			for (int i = 0; i < 2; i++) {
				try {
					ReflectionTestUtil.invoke(
						playwrightBatchTestClassGroup,
						"_loadPlaywrightJSONObject",
						new Class<?>[] {File.class}, temporaryFolder.getRoot());

					Assert.fail();
				}
				catch (RuntimeException runtimeException) {
					InvocationTargetException invocationTargetException =
						(InvocationTargetException)runtimeException.getCause();

					throwables.add(invocationTargetException.getCause());
				}
			}

			antUtilMockedStatic.verify(
				() -> AntUtil.callTarget(null, "build.xml", "setup-yarn"));
		}

		Throwable throwable = throwables.get(0);

		Assert.assertSame(antException, throwable.getCause());
		Assert.assertEquals(
			"Unable to list Playwright tests because the \"setup-yarn\" " +
				"target failed",
			throwable.getMessage());
		Assert.assertSame(throwable, throwables.get(1));
	}

	@Test
	public void testParsePlaywrightJSONObjectsDescribeBlocks() {
		String projectName = RandomTestUtil.randomString();
		File rootDir = new File(RandomTestUtil.randomString());
		String specFilePath = RandomTestUtil.randomString();
		String specTitle = RandomTestUtil.randomString();
		String suiteTitle1 = RandomTestUtil.randomString();
		String suiteTitle2 = RandomTestUtil.randomString();

		Map<String, Map<File, TestClass>> testClassesMaps =
			_parsePlaywrightJSONObjects(
				rootDir,
				new JSONArray(
				).put(
					new JSONObject(
					).put(
						"suites",
						new JSONArray(
						).put(
							_newSuiteJSONObject(
								specFilePath,
								new JSONArray(
								).put(
									_newSpecJSONObject(
										RandomTestUtil.randomString(),
										projectName, specFilePath, specTitle)
								),
								suiteTitle1)
						).put(
							_newSuiteJSONObject(
								specFilePath,
								new JSONArray(
								).put(
									_newSpecJSONObject(
										RandomTestUtil.randomString(),
										projectName, specFilePath, specTitle)
								),
								suiteTitle2)
						)
					)
				));

		Map<File, TestClass> testClassesMap = testClassesMaps.get(projectName);

		Assert.assertEquals(
			Arrays.asList(
				suiteTitle1 + " › " + specTitle,
				suiteTitle2 + " › " + specTitle),
			_getTestNames(testClassesMap.get(new File(rootDir, specFilePath))));
	}

	@Test
	public void testParsePlaywrightJSONObjectsRepeated() {
		String projectName = RandomTestUtil.randomString();
		String specFilePath = RandomTestUtil.randomString();
		String specTitle1 = RandomTestUtil.randomString();
		String specTitle2 = RandomTestUtil.randomString();

		JSONArray suitesJSONArray = new JSONArray(
		).put(
			_newSuiteJSONObject(
				specFilePath,
				new JSONArray(
				).put(
					_newSpecJSONObject(
						RandomTestUtil.randomString(), projectName,
						specFilePath, specTitle1)
				).put(
					_newSpecJSONObject(
						RandomTestUtil.randomString(), projectName,
						specFilePath, specTitle2)
				),
				specFilePath)
		);

		File rootDir = new File(RandomTestUtil.randomString());

		_parsePlaywrightJSONObjects(rootDir, suitesJSONArray);

		Map<String, Map<File, TestClass>> testClassesMaps =
			_parsePlaywrightJSONObjects(rootDir, suitesJSONArray);

		Map<File, TestClass> testClassesMap = testClassesMaps.get(projectName);

		Assert.assertEquals(
			Arrays.asList(specTitle1, specTitle2),
			_getTestNames(testClassesMap.get(new File(rootDir, specFilePath))));
	}

	@Test
	public void testParsePlaywrightJSONObjectsSharedSpec() {
		String projectName1 = RandomTestUtil.randomString();
		String projectName2 = RandomTestUtil.randomString();
		File rootDir = new File(RandomTestUtil.randomString());
		String specFilePath = RandomTestUtil.randomString();
		String specTitle1 = RandomTestUtil.randomString();
		String specTitle2 = RandomTestUtil.randomString();

		Map<String, Map<File, TestClass>> testClassesMaps =
			_parsePlaywrightJSONObjects(
				rootDir,
				new JSONArray(
				).put(
					_newSuiteJSONObject(
						specFilePath,
						new JSONArray(
						).put(
							_newSpecJSONObject(
								"skip", projectName1, specFilePath, specTitle1)
						).put(
							_newSpecJSONObject(
								RandomTestUtil.randomString(), projectName1,
								specFilePath, specTitle2)
						).put(
							_newSpecJSONObject(
								RandomTestUtil.randomString(), projectName2,
								specFilePath, specTitle1)
						),
						specFilePath)
				));

		Map<File, TestClass> testClassesMap1 = testClassesMaps.get(
			projectName1);

		File specFile = new File(rootDir, specFilePath);

		TestClass testClass = testClassesMap1.get(specFile);

		Assert.assertEquals(
			Arrays.asList(specTitle1, specTitle2), _getTestNames(testClass));

		Map<File, TestClass> testClassesMap2 = testClassesMaps.get(
			projectName2);

		Assert.assertSame(testClass, testClassesMap2.get(specFile));

		List<TestClassMethod> testClassMethods =
			testClass.getTestClassMethods();

		TestClassMethod testClassMethod = testClassMethods.get(0);

		Assert.assertTrue(testClassMethod.isIgnored());
	}

	@Test
	public void testSetTestClassesMissingConfig() {
		File playwrightBaseDir = temporaryFolder.getRoot();

		_setPlaywrightJSONObject(playwrightBaseDir, new JSONObject());

		PlaywrightBatchTestClassGroup playwrightBatchTestClassGroup =
			Mockito.mock(PlaywrightBatchTestClassGroup.class);

		Mockito.doCallRealMethod(
		).when(
			playwrightBatchTestClassGroup
		).setTestClasses();

		Mockito.doReturn(
			playwrightBaseDir
		).when(
			playwrightBatchTestClassGroup
		).getPlaywrightBaseDir();

		ReflectionTestUtil.setFieldValue(
			playwrightBatchTestClassGroup, "_projectNames",
			new HashSet<>(
				Collections.singleton(RandomTestUtil.randomString())));
		ReflectionTestUtil.setFieldValue(
			playwrightBatchTestClassGroup, "portalGitWorkingDirectory",
			Mockito.mock(PortalGitWorkingDirectory.class));

		try {
			playwrightBatchTestClassGroup.setTestClasses();

			Assert.fail();
		}
		catch (RuntimeException runtimeException) {
			Assert.assertEquals(
				"Unable to set test classes because the Playwright test " +
					"listing \"test --list --reporter=json\" did not return " +
						"a \"config\"",
				runtimeException.getMessage());
		}
	}

	@Test
	public void testSetTestClassesWorkspace() throws Exception {
		File workingDirectory = temporaryFolder.newFolder();

		_writeTestProperties(workingDirectory);

		File playwrightBaseDir = new File(
			workingDirectory, "modules/test/playwright");

		String portalProjectName = RandomTestUtil.randomString();

		JenkinsResultsParserUtil.write(
			new File(playwrightBaseDir, "tests/config/config.ts"),
			JenkinsResultsParserUtil.combine(
				"export const config = {\n\tname: '", portalProjectName,
				"',\n};"));

		String portalPlaywrightVersion = RandomTestUtil.randomString();

		_writePackageJSON(
			playwrightBaseDir, "devDependencies", portalPlaywrightVersion);

		String portalSpecFilePath = RandomTestUtil.randomString();

		_setPlaywrightJSONObject(
			playwrightBaseDir,
			_newPlaywrightJSONObject(
				portalProjectName, playwrightBaseDir, portalSpecFilePath));

		String workspaceName = RandomTestUtil.randomString();

		_writePlaywrightConfig(workingDirectory, workspaceName);

		File workspaceDir = new File(
			workingDirectory, "workspaces/" + workspaceName);

		_writePackageJSON(
			new File(workspaceDir, "playwright-liferay"), "devDependencies",
			RandomTestUtil.randomString());

		File workspaceTestDir = new File(workspaceDir, "playwright-custom");

		String workspacePlaywrightVersion = RandomTestUtil.randomString();

		_writePackageJSON(
			workspaceTestDir, "liferayOverrides", workspacePlaywrightVersion);

		String workspaceSpecFilePath = RandomTestUtil.randomString();

		_setPlaywrightJSONObject(
			new File(workspaceDir, "playwright-liferay"),
			_newPlaywrightJSONObject(
				workspaceName, workspaceTestDir, workspaceSpecFilePath));

		setShellCommandOutput(
			"git remote -v", mockShell(),
			"upstream\tgit@github.com:liferay/liferay-portal.git (fetch)\n" +
				"upstream\tgit@github.com:liferay/liferay-portal.git (push)\n");

		mockEnvironment(
			Collections.singletonMap(
				"PLAYWRIGHT_PROJECT_NAME",
				portalProjectName + "," + workspaceName));

		Properties jobProperties = new Properties();

		jobProperties.setProperty("test.relevant.changes", "false");

		Set<File> testClassFiles = new HashSet<>();

		PlaywrightBatchTestClassGroup playwrightBatchTestClassGroup =
			new PlaywrightBatchTestClassGroup(
				"playwright-js-tomcat101-postgresql163",
				BatchTestClassGroupTestUtil.getPortalTestClassJob(
					jobProperties, Collections.emptyList(), workingDirectory));

		for (TestClass testClass :
				playwrightBatchTestClassGroup.getTestClasses()) {

			testClassFiles.add(testClass.getTestClassFile());
		}

		Assert.assertEquals(
			new HashSet<>(
				Arrays.asList(
					new File(playwrightBaseDir, portalSpecFilePath),
					new File(workspaceTestDir, workspaceSpecFilePath))),
			testClassFiles);

		Map<String, String> expectedSegmentValues = new HashMap<>();

		expectedSegmentValues.put(
			portalProjectName,
			"modules/test/playwright " + portalPlaywrightVersion);
		expectedSegmentValues.put(
			workspaceName,
			JenkinsResultsParserUtil.combine(
				"workspaces/", workspaceName, "/playwright-liferay ",
				workspacePlaywrightVersion));

		Map<String, String> segmentValues = new HashMap<>();

		for (SegmentTestClassGroup segmentTestClassGroup :
				playwrightBatchTestClassGroup.getSegmentTestClassGroups()) {

			PlaywrightSegmentTestClassGroup playwrightSegmentTestClassGroup =
				(PlaywrightSegmentTestClassGroup)segmentTestClassGroup;

			segmentValues.put(
				playwrightSegmentTestClassGroup.getProjectName(),
				JenkinsResultsParserUtil.combine(
					playwrightSegmentTestClassGroup.getTestDirPath(), " ",
					playwrightSegmentTestClassGroup.getPlaywrightVersion()));
		}

		Assert.assertEquals(expectedSegmentValues, segmentValues);
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private void _assertGetPlaywrightBaseDir(
		File expectedPlaywrightBaseDir,
		PlaywrightBatchTestClassGroup playwrightBatchTestClassGroup,
		String projectName) {

		Assert.assertEquals(
			projectName, expectedPlaywrightBaseDir,
			ReflectionTestUtil.invoke(
				playwrightBatchTestClassGroup, "_getPlaywrightBaseDir",
				new Class<?>[] {String.class}, projectName));
	}

	private Set<File> _getPlaywrightBaseDirs() {
		return ReflectionTestUtil.getFieldValue(
			PlaywrightBatchTestClassGroup.class, "_playwrightBaseDirs");
	}

	private Map<File, RuntimeException>
		_getPlaywrightJSONObjectRuntimeExceptions() {

		return ReflectionTestUtil.getFieldValue(
			PlaywrightBatchTestClassGroup.class,
			"_playwrightJSONObjectRuntimeExceptions");
	}

	private Map<File, JSONObject> _getPlaywrightJSONObjects() {
		return ReflectionTestUtil.getFieldValue(
			PlaywrightBatchTestClassGroup.class, "_playwrightJSONObjects");
	}

	private List<String> _getTestNames(TestClass testClass) {
		List<String> testNames = new ArrayList<>();

		for (TestClassMethod testClassMethod :
				testClass.getTestClassMethods()) {

			PlaywrightTestClassMethod playwrightTestClassMethod =
				(PlaywrightTestClassMethod)testClassMethod;

			testNames.add(playwrightTestClassMethod.getTestName());
		}

		return testNames;
	}

	private JSONObject _newPlaywrightJSONObject(
		String projectName, File rootDir, String specFilePath) {

		return new JSONObject(
		).put(
			"config",
			new JSONObject(
			).put(
				"rootDir", rootDir.getPath()
			)
		).put(
			"suites",
			new JSONArray(
			).put(
				_newSuiteJSONObject(
					specFilePath,
					new JSONArray(
					).put(
						_newSpecJSONObject(
							RandomTestUtil.randomString(), projectName,
							specFilePath, RandomTestUtil.randomString())
					),
					specFilePath)
			)
		);
	}

	private JSONObject _newSpecJSONObject(
		String annotationType, String projectName, String specFilePath,
		String title) {

		return new JSONObject(
		).put(
			"file", specFilePath
		).put(
			"tests",
			new JSONArray(
			).put(
				new JSONObject(
				).put(
					"annotations",
					new JSONArray(
					).put(
						new JSONObject(
						).put(
							"type", annotationType
						)
					)
				).put(
					"projectName", projectName
				)
			)
		).put(
			"title", title
		);
	}

	private JSONObject _newSuiteJSONObject(
		String specFilePath, JSONArray specsJSONArray, String title) {

		return new JSONObject(
		).put(
			"file", specFilePath
		).put(
			"specs", specsJSONArray
		).put(
			"title", title
		);
	}

	private Map<String, Map<File, TestClass>> _parsePlaywrightJSONObjects(
		File rootDir, JSONArray suitesJSONArray) {

		Map<String, Map<File, TestClass>> testClassesMaps = new HashMap<>();

		PlaywrightBatchTestClassGroup playwrightBatchTestClassGroup =
			Mockito.mock(PlaywrightBatchTestClassGroup.class);

		Mockito.doReturn(
			Mockito.mock(PortalGitWorkingDirectory.class)
		).when(
			playwrightBatchTestClassGroup
		).getPortalGitWorkingDirectory();

		ReflectionTestUtil.invoke(
			playwrightBatchTestClassGroup, "_parsePlaywrightJSONObjects",
			new Class<?>[] {File.class, JSONArray.class, Map.class}, rootDir,
			suitesJSONArray, testClassesMaps);

		return testClassesMaps;
	}

	private void _setPlaywrightJSONObject(
		File playwrightBaseDir, JSONObject playwrightJSONObject) {

		Set<File> playwrightBaseDirs = _getPlaywrightBaseDirs();

		playwrightBaseDirs.add(playwrightBaseDir);

		Map<File, JSONObject> playwrightJSONObjects =
			_getPlaywrightJSONObjects();

		playwrightJSONObjects.put(playwrightBaseDir, playwrightJSONObject);
	}

	private void _testHasRunPlaywrightGradleTask(
			String buildGradle, boolean expected)
		throws Exception {

		File playwrightBaseDir = temporaryFolder.newFolder();

		if (buildGradle != null) {
			JenkinsResultsParserUtil.write(
				new File(playwrightBaseDir, "build.gradle"), buildGradle);
		}

		Assert.assertEquals(
			String.valueOf(buildGradle), expected,
			ReflectionTestUtil.invoke(
				Mockito.mock(PlaywrightBatchTestClassGroup.class),
				"_hasRunPlaywrightGradleTask", new Class<?>[] {File.class},
				playwrightBaseDir));
	}

	private void _testIsDatabaseTypeSupported(
			String batchName, String configDirTestProperties, boolean expected,
			String specDirTestProperties)
		throws Exception {

		Properties buildProperties = new Properties();

		buildProperties.setProperty(
			"jenkins.tmp.dir",
			JenkinsResultsParserUtil.combine(
				JenkinsResultsParserUtil.getCanonicalPath(
					temporaryFolder.getRoot()),
				"/"));

		JenkinsResultsParserUtil.setBuildProperties(buildProperties);

		File workingDirectory = temporaryFolder.newFolder();

		_writeTestProperties(workingDirectory);

		File playwrightDir = new File(
			workingDirectory, "modules/test/playwright");

		String projectName = RandomTestUtil.randomString();

		JenkinsResultsParserUtil.write(
			new File(playwrightDir, "tests/config/config.ts"),
			JenkinsResultsParserUtil.combine(
				"export const config = {\n\tname: '", projectName,
				"',\n\ttestDir: 'tests/specs',\n};"));

		if (configDirTestProperties != null) {
			JenkinsResultsParserUtil.write(
				new File(playwrightDir, "tests/config/test.properties"),
				configDirTestProperties);
		}

		if (specDirTestProperties != null) {
			JenkinsResultsParserUtil.write(
				new File(playwrightDir, "tests/specs/test.properties"),
				specDirTestProperties);
		}

		String specFilePath = RandomTestUtil.randomString();

		_setPlaywrightJSONObject(
			playwrightDir,
			new JSONObject(
			).put(
				"config",
				new JSONObject(
				).put(
					"rootDir", playwrightDir.getPath()
				)
			).put(
				"suites",
				new JSONArray(
				).put(
					_newSuiteJSONObject(
						specFilePath,
						new JSONArray(
						).put(
							_newSpecJSONObject(
								RandomTestUtil.randomString(), projectName,
								specFilePath, RandomTestUtil.randomString())
						),
						specFilePath)
				)
			));

		setShellCommandOutput(
			"git remote -v", mockShell(),
			"upstream\tgit@github.com:liferay/liferay-portal.git (fetch)\n" +
				"upstream\tgit@github.com:liferay/liferay-portal.git (push)\n");

		mockEnvironment(
			Collections.singletonMap("PLAYWRIGHT_PROJECT_NAME", projectName));

		Properties jobProperties = new Properties();

		jobProperties.setProperty("test.relevant.changes", "false");

		PlaywrightBatchTestClassGroup playwrightBatchTestClassGroup =
			new PlaywrightBatchTestClassGroup(
				batchName,
				BatchTestClassGroupTestUtil.getPortalTestClassJob(
					jobProperties, Collections.emptyList(), workingDirectory));

		List<TestClass> testClasses =
			playwrightBatchTestClassGroup.getTestClasses();

		Assert.assertEquals(batchName, expected, !testClasses.isEmpty());
	}

	private void _testIsDatabaseTypeSupportedFailure(
			String batchName, String configDirTestProperties)
		throws Exception {

		try {
			_testIsDatabaseTypeSupported(
				batchName, configDirTestProperties, false, null);

			Assert.fail(batchName);
		}
		catch (RuntimeException runtimeException) {
			String message = runtimeException.getMessage();

			Assert.assertTrue(
				message, message.startsWith("Invalid database type \"MySQL\""));
		}
	}

	private void _testIsDatabaseTypeSupportedWorkspace(
			String batchName, boolean expected, String jdbcDefaultURL)
		throws Exception {

		File workingDirectory = temporaryFolder.newFolder();

		_writeTestProperties(workingDirectory);

		String workspaceName = RandomTestUtil.randomString();

		_writePlaywrightConfig(workingDirectory, workspaceName);

		File workspaceDir = new File(
			workingDirectory, "workspaces/" + workspaceName);

		if (jdbcDefaultURL != null) {
			JenkinsResultsParserUtil.write(
				new File(workspaceDir, "configs/local/portal-env.properties"),
				"jdbc.default.url=" + jdbcDefaultURL);
		}

		_setPlaywrightJSONObject(
			new File(workspaceDir, "playwright-liferay"),
			_newPlaywrightJSONObject(
				workspaceName, new File(workspaceDir, "playwright-custom"),
				RandomTestUtil.randomString()));

		setShellCommandOutput(
			"git remote -v", mockShell(),
			"upstream\tgit@github.com:liferay/liferay-portal.git (fetch)\n" +
				"upstream\tgit@github.com:liferay/liferay-portal.git (push)\n");

		mockEnvironment(
			Collections.singletonMap("PLAYWRIGHT_PROJECT_NAME", workspaceName));

		Properties jobProperties = new Properties();

		jobProperties.setProperty("test.relevant.changes", "false");

		PlaywrightBatchTestClassGroup playwrightBatchTestClassGroup =
			new PlaywrightBatchTestClassGroup(
				batchName,
				BatchTestClassGroupTestUtil.getPortalTestClassJob(
					jobProperties, Collections.emptyList(), workingDirectory));

		List<TestClass> testClasses =
			playwrightBatchTestClassGroup.getTestClasses();

		Assert.assertEquals(
			batchName + " " + jdbcDefaultURL, expected, !testClasses.isEmpty());
	}

	private void _testLoadPlaywrightJSONObjects(
			int expectedExecutionRequestsCount,
			JSONObject expectedPlaywrightJSONObject, String... reports)
		throws Exception {

		PortalGitWorkingDirectory portalGitWorkingDirectory = Mockito.mock(
			PortalGitWorkingDirectory.class);

		File portalWorkingDirectory = temporaryFolder.newFolder();

		Mockito.doReturn(
			portalWorkingDirectory
		).when(
			portalGitWorkingDirectory
		).getWorkingDirectory();

		List<PlaywrightBatchTestClassGroup> playwrightBatchTestClassGroups =
			new ArrayList<>();

		for (int i = 0; i < 2; i++) {
			PlaywrightBatchTestClassGroup playwrightBatchTestClassGroup =
				Mockito.mock(PlaywrightBatchTestClassGroup.class);

			Mockito.doCallRealMethod(
			).when(
				playwrightBatchTestClassGroup
			).getPlaywrightBaseDir();

			ReflectionTestUtil.setFieldValue(
				playwrightBatchTestClassGroup, "portalGitWorkingDirectory",
				portalGitWorkingDirectory);

			playwrightBatchTestClassGroups.add(playwrightBatchTestClassGroup);
		}

		PlaywrightBatchTestClassGroup firstPlaywrightBatchTestClassGroup =
			playwrightBatchTestClassGroups.get(0);

		JenkinsResultsParserUtil.write(
			new File(
				firstPlaywrightBatchTestClassGroup.getPlaywrightBaseDir(),
				"build.gradle"),
			"task runPlaywright");

		List<Shell.ExecutionRequest> executionRequests = new ArrayList<>();
		Set<File> reportFiles = new HashSet<>();

		Shell.setInstance(
			Mockito.mock(
				Shell.class,
				invocation -> {
					Shell.ExecutionRequest executionRequest =
						invocation.getArgument(0);

					executionRequests.add(executionRequest);

					String[] commands = executionRequest.getCommands();

					Matcher matcher = _playwrightJSONOutputNamePattern.matcher(
						commands[0]);

					Assert.assertTrue(commands[0], matcher.find());

					File reportFile = new File(matcher.group(1));

					reportFiles.add(reportFile);

					String report = reports[executionRequests.size() - 1];

					if (report == null) {
						throw new TimeoutException();
					}

					if (!report.isEmpty()) {
						JenkinsResultsParserUtil.write(reportFile, report);
					}

					return new Shell.ExecutionResult(0, "", "");
				}));

		mockEnvironment(
			Collections.singletonMap(
				"TOP_LEVEL_BUILD_URL",
				JenkinsResultsParserUtil.combine(
					"https://", RandomTestUtil.randomString(), "/job/",
					RandomTestUtil.randomString(), "(release)/",
					String.valueOf(RandomTestUtil.randomInt()))));

		List<JSONObject> loadedPlaywrightJSONObjects = new ArrayList<>();
		List<RuntimeException> runtimeExceptions = new ArrayList<>();

		try (MockedStatic<AntUtil> antUtilMockedStatic = Mockito.mockStatic(
				AntUtil.class);
			MockedStatic<JenkinsResultsParserUtil>
				jenkinsResultsParserUtilMockedStatic = Mockito.mockStatic(
					JenkinsResultsParserUtil.class, Mockito.CALLS_REAL_METHODS);
			MockedStatic<NotificationUtil> notificationUtilMockedStatic =
				Mockito.mockStatic(NotificationUtil.class)) {

			jenkinsResultsParserUtilMockedStatic.when(
				() -> JenkinsResultsParserUtil.sleep(Mockito.anyLong())
			).thenAnswer(
				invocation -> null
			);

			for (PlaywrightBatchTestClassGroup playwrightBatchTestClassGroup :
					playwrightBatchTestClassGroups) {

				try {
					File playwrightBaseDir =
						playwrightBatchTestClassGroup.getPlaywrightBaseDir();

					loadedPlaywrightJSONObjects.add(
						ReflectionTestUtil.invoke(
							playwrightBatchTestClassGroup,
							"_loadPlaywrightJSONObject",
							new Class<?>[] {File.class}, playwrightBaseDir));
				}
				catch (RuntimeException runtimeException) {
					InvocationTargetException invocationTargetException =
						(InvocationTargetException)runtimeException.getCause();

					runtimeExceptions.add(
						(RuntimeException)invocationTargetException.getCause());
				}
			}

			jenkinsResultsParserUtilMockedStatic.verify(
				() -> JenkinsResultsParserUtil.sleep(1000 * 60),
				Mockito.times(expectedExecutionRequestsCount - 1));

			notificationUtilMockedStatic.verify(
				() -> NotificationUtil.sendSlackNotification(
					Mockito.anyString(), Mockito.anyString(),
					Mockito.anyString(), Mockito.anyString(),
					Mockito.anyString()),
				getVerificationMode(expectedPlaywrightJSONObject == null));
		}

		Assert.assertEquals(
			executionRequests.toString(), expectedExecutionRequestsCount,
			executionRequests.size());

		for (Shell.ExecutionRequest executionRequest : executionRequests) {
			String[] commands = executionRequest.getCommands();

			Assert.assertTrue(
				commands[0].contains(
					JenkinsResultsParserUtil.combine(
						"export npm_config_fetch_retries=5\n",
						"export npm_config_fetch_retry_maxtimeout=120000\n",
						"export npm_config_fetch_retry_mintimeout=20000\n")));

			Assert.assertEquals(1000 * 60 * 30, executionRequest.getTimeout());
		}

		Assert.assertEquals(
			reportFiles.toString(), executionRequests.size(),
			reportFiles.size());

		String portalWorkingDirectoryPath =
			JenkinsResultsParserUtil.getCanonicalPath(portalWorkingDirectory);

		for (File reportFile : reportFiles) {
			String reportFilePath = JenkinsResultsParserUtil.getCanonicalPath(
				reportFile);

			Assert.assertFalse(reportFilePath, reportFile.exists());
			Assert.assertFalse(
				reportFilePath,
				reportFilePath.startsWith(portalWorkingDirectoryPath));
		}

		if (expectedPlaywrightJSONObject == null) {
			RuntimeException runtimeException = runtimeExceptions.get(0);

			if (reports[reports.length - 1] == null) {
				Assert.assertTrue(
					runtimeException.getCause() instanceof TimeoutException);
			}
			else {
				Assert.assertEquals(
					"Playwright test listing \"test --list --reporter=json\" " +
						"did not write a JSON report (exit code 0)\nStandard " +
							"output:\n\nStandard error:\n",
					runtimeException.getMessage());
			}

			Assert.assertSame(runtimeException, runtimeExceptions.get(1));

			Assert.assertEquals(
				runtimeExceptions.toString(), 2, runtimeExceptions.size());

			return;
		}

		Assert.assertTrue(runtimeExceptions.isEmpty());

		Map<File, JSONObject> playwrightJSONObjects =
			_getPlaywrightJSONObjects();

		JSONObject playwrightJSONObject = playwrightJSONObjects.get(
			firstPlaywrightBatchTestClassGroup.getPlaywrightBaseDir());

		Assert.assertTrue(
			playwrightJSONObject.toString(),
			expectedPlaywrightJSONObject.similar(playwrightJSONObject));

		Assert.assertEquals(
			loadedPlaywrightJSONObjects.toString(), 2,
			loadedPlaywrightJSONObjects.size());

		for (JSONObject loadedPlaywrightJSONObject :
				loadedPlaywrightJSONObjects) {

			Assert.assertSame(playwrightJSONObject, loadedPlaywrightJSONObject);
		}
	}

	private void _writePackageJSON(
			File dir, String key, String playwrightVersion)
		throws Exception {

		JenkinsResultsParserUtil.write(
			new File(dir, "package.json"),
			String.valueOf(
				new JSONObject(
				).put(
					key,
					new JSONObject(
					).put(
						"@playwright/test", playwrightVersion
					)
				)));
	}

	private void _writePlaywrightConfig(File portalDir, String workspaceName)
		throws Exception {

		JenkinsResultsParserUtil.write(
			new File(
				portalDir,
				JenkinsResultsParserUtil.combine(
					"workspaces/", workspaceName,
					"/playwright-liferay/playwright.config.ts")),
			RandomTestUtil.randomString());
	}

	private void _writeTestProperties(File workingDirectory) throws Exception {
		JenkinsResultsParserUtil.write(
			new File(workingDirectory, "test.properties"),
			JenkinsResultsParserUtil.combine(
				"database.db2.version=11.5\n",
				"database.hypersonic.version=2.7.1\n",
				"database.mysql.version=8.4\n",
				"database.oracle.version=19.3\n",
				"database.postgresql.version=16.3"));
	}

	private static final Pattern _playwrightJSONOutputNamePattern =
		Pattern.compile("export PLAYWRIGHT_JSON_OUTPUT_NAME=(.+)");

}