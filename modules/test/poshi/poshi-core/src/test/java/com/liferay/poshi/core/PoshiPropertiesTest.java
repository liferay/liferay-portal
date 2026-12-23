/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.poshi.core;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import junit.framework.TestCase;

import org.junit.Test;

/**
 * @author Brittney Nguyen
 */
public class PoshiPropertiesTest extends TestCase {

	@Test
	public void testPrintProperties() throws Exception {
		_testPrintProperties("", "test.password.1", "");
		_testPrintProperties("[REDACTED]", "test.accessToken", "line1\nline2");
		_testPrintProperties(
			"[REDACTED]", "test.connection.string", "line1\nline2");
		_testPrintProperties(
			"[REDACTED]", "test.consumer.secret", "line1\nline2");
		_testPrintProperties("[REDACTED]", "test.credential", "line1\nline2");
		_testPrintProperties("[REDACTED]", "test.key", "line1\nline2");
		_testPrintProperties("[REDACTED]", "test.key.1", "line1\nline2");
		_testPrintProperties("[REDACTED]", "test.password.1", "line1\nline2");
		_testPrintProperties(
			"[REDACTED]", "test.private.value", "line1\nline2");
		_testPrintProperties("line1\nline2", "test.keyboard", "line1\nline2");
		_testPrintProperties("line1\nline2", "test.monkey", "line1\nline2");
	}

	private void _testPrintProperties(
			String expectedValue, String key, String value)
		throws Exception {

		PoshiProperties poshiProperties = new PoshiProperties();

		poshiProperties.setProperty(key, value);

		ByteArrayOutputStream byteArrayOutputStream =
			new ByteArrayOutputStream();

		PrintStream printStream = System.out;

		try {
			System.setOut(new PrintStream(byteArrayOutputStream));

			poshiProperties.printProperties(true);
		}
		finally {
			System.setOut(printStream);
		}

		assertEquals(
			"-- updated properties --\n" + key + "=" + expectedValue + "\n\n",
			byteArrayOutputStream.toString());
	}

}