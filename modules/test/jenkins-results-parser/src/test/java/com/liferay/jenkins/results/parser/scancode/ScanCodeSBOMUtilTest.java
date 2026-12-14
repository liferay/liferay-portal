/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser.scancode;

import com.liferay.jenkins.results.parser.RandomTestUtil;

import org.junit.Test;

/**
 * @author Brittney Nguyen
 */
public class ScanCodeSBOMUtilTest
	extends com.liferay.jenkins.results.parser.Test {

	@Test
	public void testGetSBOMFileName() {
		_testGetSBOMFileName("cms-2026.q4.0", "cms", "2026.q4.0");
		_testGetSBOMFileName("cms-2026.q4.0", "cms", "2026.q4.0-cms");
		_testGetSBOMFileName("dxp-2024.q1.33", "dxp", "2024.q1.33");
		_testGetSBOMFileName("dxp-2025.q1.31-lts", "dxp", "2025.q1.31-lts");
		_testGetSBOMFileName("dxp-2026.q1.15-lts", "DXP", "2026.Q1.15-LTS");
		_testGetSBOMFileName("dxp-2026.q1.16-lts", "dxp", "2026.q1.16-lts");
		_testGetSBOMFileName("dxp-2026.q2.13", "dxp", "2026.q2.13");
		_testGetSBOMFileName("dxp-2026.q4.2", " dxp ", "2026.q4.2");
		_testGetSBOMFileName("dxp-2026.q4.2", "dxp", " 2026.q4.2 ");
		_testGetSBOMFileName("dxp-2026.q4.2", "dxp", "2026.q4.2");
		_testGetSBOMFileName(null, "", "2026.q4.2");
		_testGetSBOMFileName(null, "dxp", "");
		_testGetSBOMFileName(null, "dxp", "2025.q1");
		_testGetSBOMFileName(null, "dxp", "2025q1");
		_testGetSBOMFileName(null, "dxp", "2026.q1.");
		_testGetSBOMFileName(null, "dxp", "2026.q4.0-1794371505");
		_testGetSBOMFileName(null, "dxp", "7.4.13-u155");
		_testGetSBOMFileName(null, "dxp", "7413u999");
		_testGetSBOMFileName(null, "dxp", "release-7413150");
		_testGetSBOMFileName(null, "dxp", null);
		_testGetSBOMFileName(null, "portal", "2026.q4.2");
		_testGetSBOMFileName(null, "portal", "7.4.3.132-ga132");
		_testGetSBOMFileName(null, "release-candidates", "2026.q4.0");
		_testGetSBOMFileName(null, RandomTestUtil.randomString(), "2026.q4.2");
		_testGetSBOMFileName(null, null, "2026.q4.2");

		testEquals(
			null, ScanCodeSBOMUtil.getSBOMFileName("dxp", "", "2026.q4.2"));
		testEquals(
			null,
			ScanCodeSBOMUtil.getSBOMFileName(
				"dxp", RandomTestUtil.randomString(), "2026.q4.2"));
		testEquals(
			null, ScanCodeSBOMUtil.getSBOMFileName("dxp", null, "2026.q4.2"));
	}

	private void _testGetSBOMFileName(
		String expectedSBOMFileNamePrefix, String profile, String version) {

		if (expectedSBOMFileNamePrefix == null) {
			testEquals(
				null,
				ScanCodeSBOMUtil.getSBOMFileName(profile, "bundle", version));
			testEquals(
				null,
				ScanCodeSBOMUtil.getSBOMFileName(profile, "docker", version));

			return;
		}

		testEquals(
			expectedSBOMFileNamePrefix + "-bundle-sbom.tar.gz",
			ScanCodeSBOMUtil.getSBOMFileName(profile, "bundle", version));
		testEquals(
			expectedSBOMFileNamePrefix + "-docker-sbom.tar.gz",
			ScanCodeSBOMUtil.getSBOMFileName(profile, "docker", version));
	}

}