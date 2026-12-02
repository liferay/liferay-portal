/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import java.io.FileNotFoundException;
import java.io.IOException;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Michael Hashimoto
 */
public class JenkinsAPIUtilTest
	extends com.liferay.jenkins.results.parser.Test {

	@Test
	public void testIsBuildAvailable() throws Exception {
		mockURLReaders();

		_testIsBuildAvailable(
			false, new FileNotFoundException(RandomTestUtil.randomString()));
		_testIsBuildAvailable(
			true, new ConnectException(RandomTestUtil.randomString()));
		_testIsBuildAvailable(
			true, new IOException(RandomTestUtil.randomString()));
		_testIsBuildAvailable(
			true, new SocketTimeoutException(RandomTestUtil.randomString()));
		_testIsBuildAvailable(
			true, new UnknownHostException(RandomTestUtil.randomString()));
		_testIsBuildAvailable(true, null);

		Assert.assertTrue(JenkinsAPIUtil.isBuildAvailable(""));
		Assert.assertTrue(
			JenkinsAPIUtil.isBuildAvailable(RandomTestUtil.randomString()));
		Assert.assertTrue(JenkinsAPIUtil.isBuildAvailable(null));
	}

	private String _getBuildURL() {
		return JenkinsResultsParserUtil.combine(
			"https://", RandomTestUtil.randomString(), "/job/",
			RandomTestUtil.randomString(), "/1");
	}

	private void _testIsBuildAvailable(
			boolean expectedBuildAvailable, IOException ioException)
		throws Exception {

		String buildURL = _getBuildURL();

		if (ioException != null) {
			setURLReaderException(ioException, buildURL);
		}
		else {
			setURLReaderOutput(String.valueOf(new JSONObject()), buildURL);
		}

		Assert.assertEquals(
			expectedBuildAvailable, JenkinsAPIUtil.isBuildAvailable(buildURL));

		verifyURLReaderAttemptsCount(1, buildURL);
	}

}