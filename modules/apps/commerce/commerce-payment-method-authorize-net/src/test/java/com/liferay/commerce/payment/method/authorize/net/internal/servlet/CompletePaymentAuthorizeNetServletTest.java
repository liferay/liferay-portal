/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.payment.method.authorize.net.internal.servlet;

import com.liferay.commerce.constants.CommerceOrderPaymentConstants;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.payment.engine.CommercePaymentEngine;
import com.liferay.commerce.payment.helper.CommercePaymentHttpHelper;
import com.liferay.commerce.payment.method.authorize.net.internal.AuthorizeNetCommercePaymentMethod;
import com.liferay.commerce.payment.method.authorize.net.internal.configuration.AuthorizeNetGroupServiceConfiguration;
import com.liferay.commerce.payment.method.authorize.net.internal.constants.AuthorizeNetCommercePaymentMethodConstants;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.security.key.secret.SecretContext;
import com.liferay.portal.security.key.secret.SecretResolver;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.nio.charset.StandardCharsets;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Danny Situ
 */
public class CompletePaymentAuthorizeNetServletTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_completePaymentAuthorizeNetServlet, "_commerceOrderLocalService",
			_commerceOrderLocalService);
		ReflectionTestUtil.setFieldValue(
			_completePaymentAuthorizeNetServlet, "_commercePaymentEngine",
			_commercePaymentEngine);
		ReflectionTestUtil.setFieldValue(
			_completePaymentAuthorizeNetServlet, "_commercePaymentHttpHelper",
			_commercePaymentHttpHelper);
		ReflectionTestUtil.setFieldValue(
			_completePaymentAuthorizeNetServlet, "_configurationProvider",
			_configurationProvider);
		ReflectionTestUtil.setFieldValue(
			_completePaymentAuthorizeNetServlet, "_jsonFactory", _jsonFactory);
		ReflectionTestUtil.setFieldValue(
			_completePaymentAuthorizeNetServlet, "_portal", _portal);

		SecretResolver secretResolver = Mockito.mock(SecretResolver.class);

		Mockito.when(
			secretResolver.resolve(
				Mockito.anyLong(), Mockito.any(SecretContext.class),
				Mockito.any())
		).thenAnswer(
			invocation -> invocation.getArgument(2)
		);

		ReflectionTestUtil.setFieldValue(
			_completePaymentAuthorizeNetServlet, "_secretResolver",
			secretResolver);
	}

	@Test
	public void testDoGet() throws Exception {
		_testDoGet();
		_testDoGetWithBlankSignatureKey();
		_testDoGetWithCancel();
		_testDoGetWithCancelAndCompletedCommerceOrder();
	}

	@Test
	public void testDoPost() throws Exception {
		_testDoPost();
		_testDoPostWithBlankSignatureKey();
		_testDoPostWithCompletedCommerceOrder();
		_testDoPostWithInvalidJSON();
		_testDoPostWithInvalidSignature();
		_testDoPostWithUnsupportedEventType();
	}

	@Test
	public void testIsValidSignature() throws Exception {
		Assert.assertFalse(
			ReflectionTestUtil.invoke(
				_completePaymentAuthorizeNetServlet, "_isValidSignature",
				new Class<?>[] {byte[].class, String.class, String.class},
				_BYTES, "sha512=" + RandomTestUtil.randomString(), null));
		Assert.assertFalse(
			ReflectionTestUtil.invoke(
				_completePaymentAuthorizeNetServlet, "_isValidSignature",
				new Class<?>[] {byte[].class, String.class, String.class},
				_BYTES, "sha512=" + RandomTestUtil.randomString(),
				_SIGNATURE_KEY));

		String signature = ReflectionTestUtil.invoke(
			_completePaymentAuthorizeNetServlet, "_generateHMAC",
			new Class<?>[] {byte[].class, String.class}, _BYTES,
			_SIGNATURE_KEY);

		Assert.assertTrue(
			ReflectionTestUtil.invoke(
				_completePaymentAuthorizeNetServlet, "_isValidSignature",
				new Class<?>[] {byte[].class, String.class, String.class},
				_BYTES, "sha512=" + StringUtil.toUpperCase(signature),
				_SIGNATURE_KEY));
	}

	private MockHttpServletResponse _get(boolean cancel, String redirect)
		throws Exception {

		Mockito.when(
			_portal.getPortalURL(Mockito.any(HttpServletRequest.class))
		).thenReturn(
			"http://localhost"
		);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		if (cancel) {
			mockHttpServletRequest.setParameter("cancel", "true");
		}

		mockHttpServletRequest.setParameter("redirect", redirect);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_completePaymentAuthorizeNetServlet.doGet(
			mockHttpServletRequest, mockHttpServletResponse);

		return mockHttpServletResponse;
	}

	private JSONObject _getAuthCaptureJSONObject(
		long commerceOrderId, String transactionId) {

		return JSONUtil.put(
			"eventType",
			AuthorizeNetCommercePaymentMethodConstants.
				AUTH_CAPTURE_CREATED_EVENT_TYPE
		).put(
			"payload",
			JSONUtil.put(
				"id", transactionId
			).put(
				"invoiceNumber", String.valueOf(commerceOrderId)
			)
		);
	}

	private CommerceOrder _mockCommerceOrder(
		long commerceOrderId, int paymentStatus) {

		CommerceOrder commerceOrder = Mockito.mock(CommerceOrder.class);

		Mockito.when(
			commerceOrder.getCommerceOrderId()
		).thenReturn(
			commerceOrderId
		);

		Mockito.when(
			commerceOrder.getCommercePaymentMethodKey()
		).thenReturn(
			AuthorizeNetCommercePaymentMethod.KEY
		);

		Mockito.when(
			commerceOrder.getGroupId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		Mockito.when(
			commerceOrder.getPaymentStatus()
		).thenReturn(
			paymentStatus
		);

		return commerceOrder;
	}

	private void _mockConfigurationProvider(String signatureKey)
		throws Exception {

		AuthorizeNetGroupServiceConfiguration
			authorizeNetGroupServiceConfiguration = Mockito.mock(
				AuthorizeNetGroupServiceConfiguration.class);

		Mockito.when(
			authorizeNetGroupServiceConfiguration.signatureKey()
		).thenReturn(
			signatureKey
		);

		Mockito.when(
			_configurationProvider.getConfiguration(
				Mockito.eq(AuthorizeNetGroupServiceConfiguration.class),
				Mockito.any())
		).thenReturn(
			authorizeNetGroupServiceConfiguration
		);
	}

	private MockHttpServletResponse _post(
			JSONObject jsonObject, String signatureKey)
		throws Exception {

		String json = jsonObject.toString();

		byte[] bytes = json.getBytes(StandardCharsets.UTF_8);

		String signature = ReflectionTestUtil.invoke(
			_completePaymentAuthorizeNetServlet, "_generateHMAC",
			new Class<?>[] {byte[].class, String.class}, bytes, signatureKey);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.addHeader(
			"X-ANET-Signature", "sha512=" + signature);
		mockHttpServletRequest.setContent(bytes);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_completePaymentAuthorizeNetServlet.doPost(
			mockHttpServletRequest, mockHttpServletResponse);

		return mockHttpServletResponse;
	}

	private void _testDoGet() throws Exception {
		long commerceOrderId = RandomTestUtil.randomLong();

		CommerceOrder commerceOrder = _mockCommerceOrder(
			commerceOrderId, CommerceOrderPaymentConstants.STATUS_PENDING);

		Mockito.when(
			_commercePaymentHttpHelper.getCommerceOrder(
				Mockito.any(HttpServletRequest.class))
		).thenReturn(
			commerceOrder
		);

		_mockConfigurationProvider(_SIGNATURE_KEY);

		MockHttpServletResponse mockHttpServletResponse = _get(
			false, "http://localhost/web/guest");

		Assert.assertEquals(
			"http://localhost/web/guest",
			mockHttpServletResponse.getRedirectedUrl());

		Mockito.verify(
			_commercePaymentEngine, Mockito.never()
		).cancelPayment(
			Mockito.eq(commerceOrderId), Mockito.any(),
			Mockito.any(HttpServletRequest.class)
		);

		Mockito.verify(
			_commercePaymentEngine, Mockito.never()
		).completePayment(
			Mockito.eq(commerceOrderId), Mockito.any(),
			Mockito.any(HttpServletRequest.class)
		);
	}

	private void _testDoGetWithBlankSignatureKey() throws Exception {
		long commerceOrderId = RandomTestUtil.randomLong();

		CommerceOrder commerceOrder = _mockCommerceOrder(
			commerceOrderId, CommerceOrderPaymentConstants.STATUS_PENDING);

		Mockito.when(
			_commercePaymentHttpHelper.getCommerceOrder(
				Mockito.any(HttpServletRequest.class))
		).thenReturn(
			commerceOrder
		);

		_mockConfigurationProvider(StringPool.BLANK);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				CompletePaymentAuthorizeNetServlet.class.getName(),
				LoggerTestUtil.WARN)) {

			MockHttpServletResponse mockHttpServletResponse = _get(
				false, "http://localhost/web/guest");

			Assert.assertEquals(
				"http://localhost/web/guest",
				mockHttpServletResponse.getRedirectedUrl());

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				StringBundler.concat(
					"Unable to complete the payment of commerce order ",
					commerceOrderId,
					" because the Authorize.net signature key is not ",
					"configured for group ", commerceOrder.getGroupId()),
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	private void _testDoGetWithCancel() throws Exception {
		long commerceOrderId = RandomTestUtil.randomLong();

		CommerceOrder commerceOrder = _mockCommerceOrder(
			commerceOrderId, CommerceOrderPaymentConstants.STATUS_PENDING);

		Mockito.when(
			_commercePaymentHttpHelper.getCommerceOrder(
				Mockito.any(HttpServletRequest.class))
		).thenReturn(
			commerceOrder
		);

		MockHttpServletResponse mockHttpServletResponse = _get(
			true, "http://localhost/web/guest");

		Assert.assertEquals(
			"http://localhost/web/guest",
			mockHttpServletResponse.getRedirectedUrl());

		Mockito.verify(
			_commercePaymentEngine
		).cancelPayment(
			Mockito.eq(commerceOrderId), Mockito.isNull(),
			Mockito.any(HttpServletRequest.class)
		);

		Mockito.verify(
			_commercePaymentEngine, Mockito.never()
		).completePayment(
			Mockito.eq(commerceOrderId), Mockito.any(),
			Mockito.any(HttpServletRequest.class)
		);
	}

	private void _testDoGetWithCancelAndCompletedCommerceOrder()
		throws Exception {

		long commerceOrderId = RandomTestUtil.randomLong();

		CommerceOrder commerceOrder = _mockCommerceOrder(
			commerceOrderId, CommerceOrderPaymentConstants.STATUS_COMPLETED);

		Mockito.when(
			_commercePaymentHttpHelper.getCommerceOrder(
				Mockito.any(HttpServletRequest.class))
		).thenReturn(
			commerceOrder
		);

		MockHttpServletResponse mockHttpServletResponse = _get(
			true, "http://localhost/web/guest");

		Assert.assertEquals(
			"http://localhost/web/guest",
			mockHttpServletResponse.getRedirectedUrl());

		Mockito.verify(
			_commercePaymentEngine, Mockito.never()
		).cancelPayment(
			Mockito.eq(commerceOrderId), Mockito.any(),
			Mockito.any(HttpServletRequest.class)
		);
	}

	private void _testDoPost() throws Exception {
		long commerceOrderId = RandomTestUtil.randomLong();

		CommerceOrder commerceOrder = _mockCommerceOrder(
			commerceOrderId, CommerceOrderPaymentConstants.STATUS_PENDING);

		Mockito.when(
			_commerceOrderLocalService.fetchCommerceOrder(commerceOrderId)
		).thenReturn(
			commerceOrder
		);

		_mockConfigurationProvider(_SIGNATURE_KEY);

		String transactionId = RandomTestUtil.randomString();

		MockHttpServletResponse mockHttpServletResponse = _post(
			_getAuthCaptureJSONObject(commerceOrderId, transactionId),
			_SIGNATURE_KEY);

		Assert.assertEquals(
			HttpServletResponse.SC_OK, mockHttpServletResponse.getStatus());

		Mockito.verify(
			_commercePaymentEngine
		).completePayment(
			Mockito.eq(commerceOrderId), Mockito.eq(transactionId),
			Mockito.any(HttpServletRequest.class)
		);
	}

	private void _testDoPostWithBlankSignatureKey() throws Exception {
		long commerceOrderId = RandomTestUtil.randomLong();

		CommerceOrder commerceOrder = _mockCommerceOrder(
			commerceOrderId, CommerceOrderPaymentConstants.STATUS_PENDING);

		Mockito.when(
			_commerceOrderLocalService.fetchCommerceOrder(commerceOrderId)
		).thenReturn(
			commerceOrder
		);

		_mockConfigurationProvider(StringPool.BLANK);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				CompletePaymentAuthorizeNetServlet.class.getName(),
				LoggerTestUtil.WARN)) {

			MockHttpServletResponse mockHttpServletResponse = _post(
				_getAuthCaptureJSONObject(
					commerceOrderId, RandomTestUtil.randomString()),
				_SIGNATURE_KEY);

			Assert.assertEquals(
				HttpServletResponse.SC_UNAUTHORIZED,
				mockHttpServletResponse.getStatus());

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				StringBundler.concat(
					"Unable to verify the Authorize.net webhook signature ",
					"because the signature key is not configured for group ",
					commerceOrder.getGroupId()),
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Mockito.verify(
			_commercePaymentEngine, Mockito.never()
		).completePayment(
			Mockito.eq(commerceOrderId), Mockito.any(),
			Mockito.any(HttpServletRequest.class)
		);
	}

	private void _testDoPostWithCompletedCommerceOrder() throws Exception {
		long commerceOrderId = RandomTestUtil.randomLong();

		CommerceOrder commerceOrder = _mockCommerceOrder(
			commerceOrderId, CommerceOrderPaymentConstants.STATUS_COMPLETED);

		Mockito.when(
			_commerceOrderLocalService.fetchCommerceOrder(commerceOrderId)
		).thenReturn(
			commerceOrder
		);

		_mockConfigurationProvider(_SIGNATURE_KEY);

		String transactionId = RandomTestUtil.randomString();

		MockHttpServletResponse mockHttpServletResponse = _post(
			_getAuthCaptureJSONObject(commerceOrderId, transactionId),
			_SIGNATURE_KEY);

		Assert.assertEquals(
			HttpServletResponse.SC_OK, mockHttpServletResponse.getStatus());

		Mockito.verify(
			commerceOrder
		).setTransactionId(
			transactionId
		);

		Mockito.verify(
			_commerceOrderLocalService
		).updateCommerceOrder(
			commerceOrder
		);
	}

	private void _testDoPostWithInvalidJSON() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setContent(RandomTestUtil.randomBytes());

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_completePaymentAuthorizeNetServlet.doPost(
			mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			HttpServletResponse.SC_BAD_REQUEST,
			mockHttpServletResponse.getStatus());
	}

	private void _testDoPostWithInvalidSignature() throws Exception {
		long commerceOrderId = RandomTestUtil.randomLong();

		CommerceOrder commerceOrder = _mockCommerceOrder(
			commerceOrderId, CommerceOrderPaymentConstants.STATUS_PENDING);

		Mockito.when(
			_commerceOrderLocalService.fetchCommerceOrder(commerceOrderId)
		).thenReturn(
			commerceOrder
		);

		_mockConfigurationProvider(_SIGNATURE_KEY);

		MockHttpServletResponse mockHttpServletResponse = _post(
			_getAuthCaptureJSONObject(
				commerceOrderId, RandomTestUtil.randomString()),
			RandomTestUtil.randomString());

		Assert.assertEquals(
			HttpServletResponse.SC_UNAUTHORIZED,
			mockHttpServletResponse.getStatus());
	}

	private void _testDoPostWithUnsupportedEventType() throws Exception {
		MockHttpServletResponse mockHttpServletResponse = _post(
			JSONUtil.put("eventType", RandomTestUtil.randomString()),
			_SIGNATURE_KEY);

		Assert.assertEquals(
			HttpServletResponse.SC_OK, mockHttpServletResponse.getStatus());
	}

	private static final byte[] _BYTES = RandomTestUtil.randomBytes();

	private static final String _SIGNATURE_KEY = RandomTestUtil.randomString();

	private final CommerceOrderLocalService _commerceOrderLocalService =
		Mockito.mock(CommerceOrderLocalService.class);
	private final CommercePaymentEngine _commercePaymentEngine = Mockito.mock(
		CommercePaymentEngine.class);
	private final CommercePaymentHttpHelper _commercePaymentHttpHelper =
		Mockito.mock(CommercePaymentHttpHelper.class);
	private final CompletePaymentAuthorizeNetServlet
		_completePaymentAuthorizeNetServlet =
			new CompletePaymentAuthorizeNetServlet();
	private final ConfigurationProvider _configurationProvider = Mockito.mock(
		ConfigurationProvider.class);
	private final JSONFactory _jsonFactory = new JSONFactoryImpl();
	private final Portal _portal = Mockito.mock(Portal.class);

}