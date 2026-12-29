/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser;

import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Brittney Nguyen
 */
public class RootCauseAnalysisToolBuildTest
	extends com.liferay.jenkins.results.parser.Test {

	@Test
	public void testGetCommitMessageCellElement() throws Exception {
		LocalGitCommit localGitCommit = Mockito.mock(LocalGitCommit.class);

		Mockito.when(
			localGitCommit.getMessage()
		).thenReturn(
			"<b>&</b>"
		);

		RootCauseAnalysisToolBuild rootCauseAnalysisToolBuild = Mockito.mock(
			RootCauseAnalysisToolBuild.class);

		Mockito.doCallRealMethod(
		).when(
			rootCauseAnalysisToolBuild
		).getCommitMessageCellElement(
			localGitCommit
		);

		String html = Dom4JUtil.formatHTML(
			rootCauseAnalysisToolBuild.getCommitMessageCellElement(
				localGitCommit));

		testEquals("<td>&lt;b&gt;&amp;&lt;/b&gt;</td>", html.trim());
	}

}