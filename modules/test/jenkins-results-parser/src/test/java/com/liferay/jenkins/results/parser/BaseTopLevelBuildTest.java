/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import java.io.IOException;

import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Michael Hashimoto
 */
public class BaseTopLevelBuildTest
	extends com.liferay.jenkins.results.parser.Test {

	@Test
	public void testGetControllerBuild() {
		_testGetControllerBuild(false);
		_testGetControllerBuild(true);
	}

	@Test
	public void testNewCachedDownstreamBuild() {
		String batchName = RandomTestUtil.randomLowerCaseString();

		String s3ObjectPath = JenkinsResultsParserUtil.combine(
			"s3://", RandomTestUtil.randomLowerCaseString(), "/", batchName,
			"/", RandomTestUtil.randomLowerCaseString(), ".json.gz");

		_testNewCachedDownstreamBuild(false, "", null, s3ObjectPath);
		_testNewCachedDownstreamBuild(false, "{}", null, s3ObjectPath);
		_testNewCachedDownstreamBuild(
			false,
			String.valueOf(
				new JSONObject(
				).put(
					"buildURL", _BUILD_URL
				)),
			null, s3ObjectPath);
		_testNewCachedDownstreamBuild(
			false,
			String.valueOf(
				new JSONObject(
				).put(
					"buildURL", _BUILD_URL
				).put(
					"result", "SUCCESS"
				)),
			batchName, s3ObjectPath);
		_testNewCachedDownstreamBuild(true, "", null, s3ObjectPath);
		_testNewCachedDownstreamBuild(true, "{}", null, s3ObjectPath);

		String jobVariant = RandomTestUtil.randomLowerCaseString();

		_testNewCachedDownstreamBuild(
			false,
			String.valueOf(
				new JSONObject(
				).put(
					"producer_build_report",
					new JSONObject(
					).put(
						"buildParameters",
						new JSONObject(
						).put(
							"JOB_VARIANT", jobVariant
						)
					).put(
						"buildURL", _BUILD_URL
					)
				)),
			null, s3ObjectPath);
		_testNewCachedDownstreamBuild(
			false,
			String.valueOf(
				new JSONObject(
				).put(
					"producer_build_report",
					new JSONObject(
					).put(
						"buildParameters",
						new JSONObject(
						).put(
							"JOB_VARIANT", jobVariant
						)
					).put(
						"buildURL", _BUILD_URL
					).put(
						"result", "SUCCESS"
					)
				)),
			jobVariant, s3ObjectPath);

		_testNewCachedDownstreamBuild(false, null, null, "");
		_testNewCachedDownstreamBuild(false, null, null, null);
		_testNewCachedDownstreamBuild(false, null, null, s3ObjectPath);
		_testNewCachedDownstreamBuild(true, null, null, "");
		_testNewCachedDownstreamBuild(true, null, null, null);
		_testNewCachedDownstreamBuild(true, null, null, s3ObjectPath);
	}

	private void _testGetControllerBuild(boolean buildAvailable) {
		BaseTopLevelBuild baseTopLevelBuild = Mockito.mock(
			BaseTopLevelBuild.class);

		Mockito.doCallRealMethod(
		).when(
			baseTopLevelBuild
		).getControllerBuild();

		Mockito.doReturn(
			_BUILD_URL
		).when(
			baseTopLevelBuild
		).getParameterValue(
			"CONTROLLER_BUILD_URL"
		);

		try (MockedStatic<BuildFactory> buildFactoryMockedStatic =
				Mockito.mockStatic(BuildFactory.class);
			MockedStatic<JenkinsAPIUtil> jenkinsAPIUtilMockedStatic =
				Mockito.mockStatic(JenkinsAPIUtil.class)) {

			Build build = Mockito.mock(Build.class);

			buildFactoryMockedStatic.when(
				() -> BuildFactory.newBuild(_BUILD_URL, (Build)null)
			).thenReturn(
				build
			);

			jenkinsAPIUtilMockedStatic.when(
				() -> JenkinsAPIUtil.isBuildAvailable(_BUILD_URL)
			).thenReturn(
				buildAvailable
			);

			if (buildAvailable) {
				Assert.assertSame(
					build, baseTopLevelBuild.getControllerBuild());

				return;
			}

			Assert.assertNull(baseTopLevelBuild.getControllerBuild());

			buildFactoryMockedStatic.verifyNoInteractions();
		}
	}

	private void _testNewCachedDownstreamBuild(
		boolean buildDiscarded, String buildReportContent,
		String expectedBatchName, String s3ObjectPath) {

		BaseTopLevelBuild baseTopLevelBuild = Mockito.mock(
			BaseTopLevelBuild.class);
		Build build = Mockito.mock(Build.class);
		Build cachedBuild = Mockito.mock(Build.class);

		try (MockedStatic<BuildFactory> buildFactoryMockedStatic =
				Mockito.mockStatic(BuildFactory.class);
			MockedStatic<CloudBucketUtil> cloudBucketUtilMockedStatic =
				Mockito.mockStatic(CloudBucketUtil.class);
			MockedStatic<JenkinsAPIUtil> jenkinsAPIUtilMockedStatic =
				Mockito.mockStatic(JenkinsAPIUtil.class)) {

			buildFactoryMockedStatic.when(
				() -> BuildFactory.newBuild(
					Mockito.any(DownstreamBuildReport.class),
					Mockito.eq(baseTopLevelBuild))
			).thenReturn(
				cachedBuild
			);

			buildFactoryMockedStatic.when(
				() -> BuildFactory.newBuild(
					_BUILD_URL, (String)null, baseTopLevelBuild)
			).thenReturn(
				build
			);

			jenkinsAPIUtilMockedStatic.when(
				() -> JenkinsAPIUtil.isBuildAvailable(_BUILD_URL)
			).thenReturn(
				!buildDiscarded
			);

			if (buildReportContent == null) {
				cloudBucketUtilMockedStatic.when(
					() -> CloudBucketUtil.readS3Object(s3ObjectPath)
				).thenThrow(
					new IOException()
				);
			}
			else {
				cloudBucketUtilMockedStatic.when(
					() -> CloudBucketUtil.readS3Object(s3ObjectPath)
				).thenReturn(
					buildReportContent
				);
			}

			Build actualBuild = ReflectionTestUtil.invoke(
				baseTopLevelBuild, "_newCachedDownstreamBuild",
				new Class<?>[] {String.class, String.class}, _BUILD_URL,
				s3ObjectPath);

			if (JenkinsResultsParserUtil.isNullOrEmpty(s3ObjectPath)) {
				cloudBucketUtilMockedStatic.verifyNoInteractions();
			}

			if (expectedBatchName == null) {
				if (buildDiscarded) {
					Assert.assertNull(actualBuild);

					buildFactoryMockedStatic.verifyNoInteractions();
				}
				else {
					Assert.assertSame(build, actualBuild);
				}

				return;
			}

			Assert.assertSame(cachedBuild, actualBuild);

			jenkinsAPIUtilMockedStatic.verifyNoInteractions();

			ArgumentCaptor<DownstreamBuildReport> argumentCaptor =
				ArgumentCaptor.forClass(DownstreamBuildReport.class);

			buildFactoryMockedStatic.verify(
				() -> BuildFactory.newBuild(
					argumentCaptor.capture(), Mockito.eq(baseTopLevelBuild)));

			DownstreamBuildReport downstreamBuildReport =
				argumentCaptor.getValue();

			Assert.assertEquals(
				expectedBatchName, downstreamBuildReport.getBatchName());
			Assert.assertEquals(
				s3ObjectPath, downstreamBuildReport.getS3ObjectPath());
		}
	}

	private static final String _BUILD_URL =
		"https://test-1-20.liferay.com/job/test-portal-acceptance-pullrequest" +
			"(master)/123";

}