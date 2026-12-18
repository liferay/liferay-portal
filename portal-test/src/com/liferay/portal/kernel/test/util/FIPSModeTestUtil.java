/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.test.util;

import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.util.PropsValues;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import java.time.LocalDate;
import java.time.ZoneOffset;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.junit.Assert;
import org.junit.function.ThrowingRunnable;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Caio Farias
 * @author Lucas Miranda
 */
public class FIPSModeTestUtil {

	public static <T> void assertAlgorithmSwitch(
			String algorithm, Class<T> classToMock, String fipsAlgorithm,
			UnsafeConsumer<String, Exception> unsafeConsumer,
			UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		try (MockedStatic<T> mockedStatic = Mockito.mockStatic(
				classToMock, Mockito.CALLS_REAL_METHODS)) {

			unsafeRunnable.run();

			mockedStatic.verify(
				() -> unsafeConsumer.accept(algorithm), Mockito.atLeastOnce());
			mockedStatic.verify(
				() -> unsafeConsumer.accept(fipsAlgorithm), Mockito.never());
		}

		try (MockedStatic<T> mockedStatic = Mockito.mockStatic(
				classToMock, Mockito.CALLS_REAL_METHODS);
			SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			unsafeRunnable.run();

			mockedStatic.verify(
				() -> unsafeConsumer.accept(algorithm), Mockito.never());
			mockedStatic.verify(
				() -> unsafeConsumer.accept(fipsAlgorithm),
				Mockito.atLeastOnce());
		}
	}

	public static void assertSecurityException(
		String expectedMessage, ThrowingRunnable throwingRunnable) {

		SecurityException securityException = Assert.assertThrows(
			SecurityException.class, throwingRunnable);

		String message = securityException.getMessage();

		Assert.assertTrue(message, message.contains(expectedMessage));
	}

	public static List<JSONObject> getAuditLogFieldsJSONObjects(
			long companyId, String eventType)
		throws Exception {

		return TransformUtil.transform(
			getAuditLogJSONObjects(),
			jsonObject -> {
				JSONObject fieldsJSONObject = jsonObject.getJSONObject(
					"fields");

				if ((fieldsJSONObject.getLong("company-id") != companyId) ||
					!Objects.equals(
						jsonObject.getString("event-type"), eventType)) {

					return null;
				}

				return fieldsJSONObject;
			});
	}

	public static List<JSONObject> getAuditLogJSONObjects() throws Exception {
		Path path = getAuditLogPath();

		if (Files.notExists(path)) {
			return Collections.emptyList();
		}

		return TransformUtil.unsafeTransform(
			Files.readAllLines(path), JSONFactoryUtil::createJSONObject);
	}

	public static Path getAuditLogPath() {
		LocalDate localDate = LocalDate.now(ZoneOffset.UTC);

		return Paths.get(
			PropsValues.LIFERAY_HOME, "logs",
			StringBundler.concat("fips-audit.", localDate, ".ndjson"));
	}

}