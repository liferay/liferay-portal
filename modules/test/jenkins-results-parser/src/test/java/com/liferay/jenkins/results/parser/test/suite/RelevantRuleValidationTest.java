/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser.test.suite;

import java.io.File;
import java.io.IOException;

import org.junit.Test;

/**
 * @author Kenji Heigel
 */
public class RelevantRuleValidationTest extends BaseRelevantRuleTestCase {

	@Test
	public void testValidate() throws IOException {
		File portalDir = getPortalDir(null);

		RelevantRuleValidation.validate(portalDir.getName(), "master");
	}

}