/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser.testray;

import com.liferay.jenkins.results.parser.JenkinsResultsParserUtil;
import com.liferay.jenkins.results.parser.PortalWorkspaceGitRepository;
import com.liferay.jenkins.results.parser.RandomTestUtil;
import com.liferay.jenkins.results.parser.ReflectionTestUtil;

import java.io.File;
import java.io.IOException;

import java.util.Collections;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import org.mockito.Mockito;

/**
 * @author Michael Hashimoto
 */
public class TestrayAttachmentRecorderTest
	extends com.liferay.jenkins.results.parser.Test {

	@Test
	public void testRecordPlaywrightReportFile() throws IOException {
		File portalDir = temporaryFolder.newFolder();

		_testRecordPlaywrightReportFile(
			"modules/test/playwright", null, portalDir);

		String playwrightTestDirPath = JenkinsResultsParserUtil.combine(
			"workspaces/", RandomTestUtil.randomString(),
			"/playwright-liferay");

		_testRecordPlaywrightReportFile(
			playwrightTestDirPath, playwrightTestDirPath, portalDir);
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private void _testRecordPlaywrightReportFile(
			String expectedPlaywrightTestDirPath, String playwrightTestDirPath,
			File portalDir)
		throws IOException {

		mockEnvironment(
			Collections.singletonMap(
				"PLAYWRIGHT_TEST_DIR", playwrightTestDirPath));

		File playwrightTestDir = new File(
			portalDir, expectedPlaywrightTestDirPath);

		String playwrightReport = RandomTestUtil.randomString();

		JenkinsResultsParserUtil.write(
			new File(playwrightTestDir, "playwright-report/index.html"),
			playwrightReport);

		String traceZipFilePath = JenkinsResultsParserUtil.combine(
			"test-results/", RandomTestUtil.randomString(), "/trace.zip");

		String traceZip = RandomTestUtil.randomString();

		JenkinsResultsParserUtil.write(
			new File(playwrightTestDir, traceZipFilePath), traceZip);

		String playwrightArtifactFilePath = JenkinsResultsParserUtil.combine(
			"test-results/.playwright-artifacts-",
			String.valueOf(RandomTestUtil.randomInt()), "/traces/",
			RandomTestUtil.randomString(), ".jpeg");

		JenkinsResultsParserUtil.write(
			new File(playwrightTestDir, playwrightArtifactFilePath),
			RandomTestUtil.randomString());

		PortalWorkspaceGitRepository portalWorkspaceGitRepository =
			Mockito.mock(PortalWorkspaceGitRepository.class);

		Mockito.doReturn(
			portalDir
		).when(
			portalWorkspaceGitRepository
		).getDirectory();

		TestrayAttachmentRecorder testrayAttachmentRecorder = Mockito.mock(
			TestrayAttachmentRecorder.class, Mockito.CALLS_REAL_METHODS);

		File recordedFilesBaseDir = temporaryFolder.newFolder();

		Mockito.doReturn(
			recordedFilesBaseDir
		).when(
			testrayAttachmentRecorder
		).getRecordedFilesBaseDir();

		String relativeBuildDirPath = RandomTestUtil.randomString();

		Mockito.doReturn(
			relativeBuildDirPath
		).when(
			testrayAttachmentRecorder
		).getRelativeBuildDirPath();

		ReflectionTestUtil.setFieldValue(
			testrayAttachmentRecorder, "_portalWorkspaceGitRepository",
			portalWorkspaceGitRepository);

		ReflectionTestUtil.invoke(
			testrayAttachmentRecorder, "_recordPlaywrightReportFile",
			new Class<?>[0]);

		File recordedFilesBuildDir = new File(
			recordedFilesBaseDir, relativeBuildDirPath);

		Assert.assertEquals(
			playwrightReport,
			read(recordedFilesBuildDir, "playwright-report/index.html"));
		Assert.assertEquals(
			traceZip, read(recordedFilesBuildDir, traceZipFilePath));

		File recordedPlaywrightArtifactFile = new File(
			recordedFilesBuildDir, playwrightArtifactFilePath);

		Assert.assertFalse(recordedPlaywrightArtifactFile.exists());
	}

}