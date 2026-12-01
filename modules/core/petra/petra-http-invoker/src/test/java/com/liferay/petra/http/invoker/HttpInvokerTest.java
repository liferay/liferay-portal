/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.petra.http.invoker;

import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import org.mockito.Mockito;

/**
 * @author Drew Brokke
 */
@RunWith(Parameterized.class)
public class HttpInvokerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Parameterized.Parameters(name = "Testcase-{index}: testing {1} {0}")
	public static Iterable<Object[]> data() {
		List<Object[]> data = new ArrayList<>();

		HttpInvoker.HttpMethod[] httpMethods = {
			HttpInvoker.HttpMethod.GET, HttpInvoker.HttpMethod.DELETE,
			HttpInvoker.HttpMethod.PUT, HttpInvoker.HttpMethod.POST,
			HttpInvoker.HttpMethod.PATCH
		};
		String[] protocols = {"http", "https"};

		for (String protocol : protocols) {
			for (HttpInvoker.HttpMethod httpMethod : httpMethods) {
				data.add(new Object[] {httpMethod, protocol});
			}
		}

		return data;
	}

	public HttpInvokerTest(HttpInvoker.HttpMethod httpMethod, String protocol) {
		_httpMethod = httpMethod;
		_protocol = protocol;
	}

	@Test
	public void testGetHttpURLConnection() throws IOException {
		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		HttpURLConnection httpURLConnection = httpInvoker.getHttpURLConnection(
			_httpMethod, String.format("%s://foo.bar", _protocol));

		Assert.assertEquals(
			_protocol, _httpMethod.name(),
			httpURLConnection.getRequestMethod());
	}

	@Test
	public void testOpenHttpURLConnection() throws Exception {
		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		httpInvoker.httpMethod(_httpMethod);
		httpInvoker.path(String.format("%s://foo.bar", _protocol));

		HttpURLConnection httpURLConnection = ReflectionTestUtil.invoke(
			httpInvoker, "_openHttpURLConnection", new Class<?>[0]);

		Assert.assertEquals(
			"Liferay HTTP Invoker (com.liferay.petra.http.invoker)",
			httpURLConnection.getRequestProperty("User-Agent"));

		String userAgent = RandomTestUtil.randomString();

		httpInvoker.header("user-agent", userAgent);

		httpURLConnection = ReflectionTestUtil.invoke(
			httpInvoker, "_openHttpURLConnection", new Class<?>[0]);

		Assert.assertEquals(
			userAgent, httpURLConnection.getRequestProperty("User-Agent"));
	}

	@Test
	public void testPathReplacement() {
		_testPathReplacement("$");
		_testPathReplacement("\\\\");
	}

	@Test
	public void testReadResponse() throws Exception {

		// No stream

		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		Class<?> clazz = httpInvoker.getClass();

		Method method = clazz.getDeclaredMethod(
			"_readResponse", HttpURLConnection.class);

		method.setAccessible(true);

		HttpURLConnection httpURLConnection = Mockito.mock(
			HttpURLConnection.class);

		byte[] bytes = (byte[])method.invoke(httpInvoker, httpURLConnection);

		Assert.assertEquals(Arrays.toString(bytes), 0, bytes.length);

		// Read fails

		InputStream inputStream = Mockito.mock(InputStream.class);
		IOException ioException = new IOException();

		Mockito.when(
			inputStream.read(Mockito.any(), Mockito.anyInt(), Mockito.anyInt())
		).thenThrow(
			ioException
		);

		Mockito.when(
			httpURLConnection.getInputStream()
		).thenReturn(
			inputStream
		);

		try {
			method.invoke(httpInvoker, httpURLConnection);

			Assert.fail();
		}
		catch (InvocationTargetException invocationTargetException) {
			Assert.assertSame(
				ioException, invocationTargetException.getCause());
		}

		Mockito.verify(
			inputStream
		).close();

		// Read succeeds from error stream

		String content = RandomTestUtil.randomString();

		inputStream = Mockito.spy(new ByteArrayInputStream(content.getBytes()));

		Mockito.when(
			httpURLConnection.getResponseCode()
		).thenReturn(
			RandomTestUtil.randomInt(400, 599)
		);

		Mockito.when(
			httpURLConnection.getErrorStream()
		).thenReturn(
			inputStream
		);

		bytes = (byte[])method.invoke(httpInvoker, httpURLConnection);

		Assert.assertEquals(content, new String(bytes));

		Mockito.verify(
			inputStream
		).close();

		// Read succeeds from input stream

		content = RandomTestUtil.randomString();

		inputStream = Mockito.spy(new ByteArrayInputStream(content.getBytes()));

		Mockito.when(
			httpURLConnection.getResponseCode()
		).thenReturn(
			RandomTestUtil.randomInt(200, 399)
		);

		Mockito.when(
			httpURLConnection.getInputStream()
		).thenReturn(
			inputStream
		);

		bytes = (byte[])method.invoke(httpInvoker, httpURLConnection);

		Assert.assertEquals(content, new String(bytes));

		Mockito.verify(
			inputStream
		).close();
	}

	@Test
	public void testTimeout() throws Exception {
		try (ServerSocket serverSocket = new ServerSocket(0)) {
			HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

			httpInvoker.httpMethod(_httpMethod);
			httpInvoker.path(
				String.format(
					"%s://localhost:%d", _protocol,
					serverSocket.getLocalPort()));
			httpInvoker.timeout(100);

			AssertUtils.assertFailure(
				SocketTimeoutException.class, "Read timed out",
				httpInvoker::invoke);
		}
	}

	private void _testPathReplacement(String specialCharacter) {
		HttpInvoker httpInvoker = HttpInvoker.newHttpInvoker();

		httpInvoker.path("/api/users/{name}");
		httpInvoker.path("name", "value" + specialCharacter);

		Assert.assertEquals(
			"/api/users/value" + specialCharacter,
			ReflectionTestUtil.getFieldValue(httpInvoker, "_path"));
	}

	private static final Field _httpMethodField;

	static {
		try {
			_httpMethodField = HttpURLConnection.class.getDeclaredField(
				"method");

			_httpMethodField.setAccessible(true);
		}
		catch (Exception exception) {
			throw new ExceptionInInitializerError(exception);
		}
	}

	private final HttpInvoker.HttpMethod _httpMethod;
	private final String _protocol;

}