/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.util;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.io.File;
import java.io.FileInputStream;

import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * @author Hugo Huijser
 */
public class JIRAUtil {

	public static List<String> getJIRAProjectKeys(File ciPropertiesFile)
		throws Exception {

		if (ciPropertiesFile == null) {
			return Collections.emptyList();
		}

		Properties properties = new Properties();

		try (FileInputStream fileInputStream = new FileInputStream(
				ciPropertiesFile)) {

			properties.load(fileInputStream);
		}

		if (!properties.containsKey("jira.project.keys")) {
			return Collections.emptyList();
		}

		return ListUtil.fromString(
			properties.getProperty("jira.project.keys"), StringPool.COMMA);
	}

	public static void validateJIRAProjectNames(
			List<String> commitMessages, List<String> projectNames)
		throws Exception {

		if (projectNames.isEmpty()) {
			return;
		}

		outerLoop:
		for (String commitMessage : commitMessages) {
			String[] parts = commitMessage.split(":", 2);

			String commitMessageTitle = parts[1];

			if (Character.isWhitespace(commitMessageTitle.charAt(0))) {
				throw new Exception(
					StringBundler.concat(
						"Found formatting issue in SHA ", parts[0], "\n",
						"The commit message should not start with whitespace"));
			}

			int x = parts[1].indexOf("\n");

			if (x != -1) {
				commitMessageTitle = commitMessageTitle.substring(0, x);
			}

			if (commitMessageTitle.endsWith("/ci-merge.") ||
				commitMessageTitle.matches(
					"\\d(\\.\\d+)+ (GA|Update )\\d+ Release Apps:.+") ||
				commitMessageTitle.startsWith("artifact:ignore") ||
				commitMessageTitle.startsWith("build.gradle auto SF") ||
				commitMessageTitle.startsWith("Reapply ") ||
				commitMessageTitle.startsWith("Revert ")) {

				continue;
			}

			for (String projectName : projectNames) {
				if (commitMessageTitle.startsWith(projectName)) {
					continue outerLoop;
				}
			}

			throw new Exception(
				StringBundler.concat(
					"Found formatting issue in SHA ", parts[0], "\n",
					"The commit message is missing a reference to a required ",
					"JIRA project: ",
					StringUtil.merge(projectNames, StringPool.COMMA_AND_SPACE),
					". Please verify that the JIRA project keys are specified ",
					"in \"ci.properties\" in the liferay-portal repository."));
		}
	}

}