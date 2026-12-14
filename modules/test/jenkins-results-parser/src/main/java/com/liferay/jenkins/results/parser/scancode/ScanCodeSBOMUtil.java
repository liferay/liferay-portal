/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser.scancode;

import com.liferay.jenkins.results.parser.JenkinsResultsParserUtil;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Brittney Nguyen
 */
public class ScanCodeSBOMUtil {

	public static String getSBOMFileName(
		String profile, String sbomType, String version) {

		if (JenkinsResultsParserUtil.isNullOrEmpty(profile) ||
			JenkinsResultsParserUtil.isNullOrEmpty(sbomType) ||
			JenkinsResultsParserUtil.isNullOrEmpty(version)) {

			return null;
		}

		profile = profile.trim();
		profile = profile.toLowerCase();

		if (!_profiles.contains(profile) || !_sbomTypes.contains(sbomType)) {
			return null;
		}

		version = version.trim();

		Matcher matcher = _versionPattern.matcher(version.toLowerCase());

		if (!matcher.matches()) {
			return null;
		}

		return JenkinsResultsParserUtil.combine(
			profile, "-", matcher.group("version"), "-", sbomType,
			"-sbom.tar.gz");
	}

	private static final List<String> _profiles = Arrays.asList("cms", "dxp");
	private static final List<String> _sbomTypes = Arrays.asList(
		"bundle", "docker");
	private static final Pattern _versionPattern = Pattern.compile(
		"(?<version>\\d{4}\\.q[1-4]\\.\\d+(-lts)?)(-cms)?");

}