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
	public void testNewCachedDownstreamBuild() {
		String batchName = RandomTestUtil.randomLowerCaseString();

		String s3ObjectPath = JenkinsResultsParserUtil.combine(
			"s3://", RandomTestUtil.randomLowerCaseString(), "/", batchName,
			"/", RandomTestUtil.randomLowerCaseString(), ".json.gz");

		_testNewCachedDownstreamBuild("", null, s3ObjectPath);
		_testNewCachedDownstreamBuild("{}", null, s3ObjectPath);
		_testNewCachedDownstreamBuild(
			String.valueOf(
				new JSONObject(
				).put(
					"buildURL", _BUILD_URL
				)),
			batchName, s3ObjectPath);

		String jobVariant = RandomTestUtil.randomLowerCaseString();

		_testNewCachedDownstreamBuild(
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
			jobVariant, s3ObjectPath);

		_testNewCachedDownstreamBuild(null, null, "");
		_testNewCachedDownstreamBuild(null, null, null);
		_testNewCachedDownstreamBuild(null, null, s3ObjectPath);
	}

	private void _testNewCachedDownstreamBuild(
		String buildReportContent, String expectedBatchName,
		String s3ObjectPath) {

		BaseTopLevelBuild baseTopLevelBuild = Mockito.mock(
			BaseTopLevelBuild.class);
		Build build = Mockito.mock(Build.class);
		Build cachedBuild = Mockito.mock(Build.class);

		try (MockedStatic<BuildFactory> buildFactoryMockedStatic =
				Mockito.mockStatic(BuildFactory.class);
			MockedStatic<CloudBucketUtil> cloudBucketUtilMockedStatic =
				Mockito.mockStatic(CloudBucketUtil.class)) {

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
				Assert.assertSame(build, actualBuild);

				return;
			}

			Assert.assertSame(cachedBuild, actualBuild);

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