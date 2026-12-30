/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.api;

import com.liferay.osb.faro.engine.client.ContactsEngineClient;
import com.liferay.osb.faro.engine.client.constants.OSBAsahHeaderConstants;
import com.liferay.osb.faro.engine.client.exception.FaroEngineClientException;
import com.liferay.osb.faro.engine.client.exception.NoSuchEntryException;
import com.liferay.osb.faro.engine.client.util.EngineServiceURLUtil;
import com.liferay.osb.faro.engine.client.util.TokenUtil;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.service.FaroProjectLocalService;
import com.liferay.osb.faro.web.internal.context.GroupInfo;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

import java.nio.charset.StandardCharsets;

import java.util.Collections;
import java.util.Map;

import org.apache.commons.codec.digest.DigestUtils;
import org.apache.http.Header;
import org.apache.http.HttpStatus;
import org.apache.http.HttpVersion;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.message.BasicStatusLine;
import org.apache.http.util.EntityUtils;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Leslie Wong
 */
public class ImportedAccountsFaroControllerTest {

	@Before
	public void setUp() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_importedAccountsFaroController, "contactsEngineClient",
			_contactsEngineClient);

		Mockito.when(
			_faroProjectLocalService.getFaroProjectByGroupId(_GROUP_ID)
		).thenReturn(
			_faroProject
		);

		ReflectionTestUtil.setFieldValue(
			_importedAccountsFaroController, "faroProjectLocalService",
			_faroProjectLocalService);

		Mockito.when(
			_faroProject.getProjectId()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		Mockito.when(
			permissionChecker.getUser()
		).thenReturn(
			_user
		);

		PermissionThreadLocal.setPermissionChecker(permissionChecker);

		Mockito.when(
			_user.getUserId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		Mockito.when(
			_user.getFullName()
		).thenReturn(
			RandomTestUtil.randomString()
		);
	}

	@After
	public void tearDown() {
		PermissionThreadLocal.setPermissionChecker(null);
	}

	@Test
	public void testGetImportedAccountsRequest() throws Exception {
		String requestId = RandomTestUtil.randomString();

		Map<String, Object> importedAccountsRequest = Collections.singletonMap(
			"requestId", requestId);

		Mockito.when(
			_contactsEngineClient.getImportedAccountsRequest(
				_faroProject, _DATA_SOURCE_ID, requestId)
		).thenReturn(
			importedAccountsRequest
		);

		Assert.assertSame(
			importedAccountsRequest,
			_importedAccountsFaroController.getImportedAccountsRequest(
				_DATA_SOURCE_ID, new GroupInfo(_GROUP_ID), requestId));

		String message = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.getImportedAccountsRequest(
				_faroProject, _DATA_SOURCE_ID, requestId)
		).thenThrow(
			new FaroEngineClientException(
				message, HttpStatus.SC_INTERNAL_SERVER_ERROR)
		);

		try {
			_importedAccountsFaroController.getImportedAccountsRequest(
				_DATA_SOURCE_ID, new GroupInfo(_GROUP_ID), requestId);

			Assert.fail();
		}
		catch (FaroEngineClientException faroEngineClientException) {
			Assert.assertEquals(
				message, faroEngineClientException.getMessage());
		}

		Mockito.reset(_contactsEngineClient);

		Mockito.when(
			_contactsEngineClient.getImportedAccountsRequest(
				_faroProject, _DATA_SOURCE_ID, requestId)
		).thenThrow(
			new NoSuchEntryException(message)
		);

		try {
			_importedAccountsFaroController.getImportedAccountsRequest(
				_DATA_SOURCE_ID, new GroupInfo(_GROUP_ID), requestId);

			Assert.fail();
		}
		catch (WebApplicationException webApplicationException) {
			Response response = webApplicationException.getResponse();

			Assert.assertEquals(message, response.getEntity());
			Assert.assertEquals(HttpStatus.SC_NOT_FOUND, response.getStatus());
		}
	}

	@Test
	public void testPostImportedAccounts() throws Exception {
		try (MockedStatic<EngineServiceURLUtil>
				engineServiceURLUtilMockedStatic = Mockito.mockStatic(
					EngineServiceURLUtil.class);
			MockedStatic<HttpClientBuilder> httpClientBuilderMockedStatic =
				Mockito.mockStatic(HttpClientBuilder.class);
			MockedStatic<TokenUtil> tokenUtilMockedStatic = Mockito.mockStatic(
				TokenUtil.class)) {

			HttpClientBuilder httpClientBuilder = Mockito.mock(
				HttpClientBuilder.class);

			CloseableHttpClient closeableHttpClient = Mockito.mock(
				CloseableHttpClient.class);

			CloseableHttpResponse closeableHttpResponse = Mockito.mock(
				CloseableHttpResponse.class);

			String responseBody = RandomTestUtil.randomString();

			Mockito.when(
				closeableHttpResponse.getEntity()
			).thenReturn(
				new StringEntity(responseBody, StandardCharsets.UTF_8)
			);

			Mockito.when(
				closeableHttpResponse.getStatusLine()
			).thenReturn(
				new BasicStatusLine(
					HttpVersion.HTTP_1_1, HttpStatus.SC_BAD_REQUEST, null)
			);

			Mockito.when(
				closeableHttpClient.execute(Mockito.any(HttpPost.class))
			).thenReturn(
				closeableHttpResponse
			);

			Mockito.when(
				httpClientBuilder.build()
			).thenReturn(
				closeableHttpClient
			);

			httpClientBuilderMockedStatic.when(
				HttpClientBuilder::create
			).thenReturn(
				httpClientBuilder
			);

			String publisherURL = StringBundler.concat(
				"http://", RandomTestUtil.randomString(), "/imported-accounts/",
				_DATA_SOURCE_ID);

			engineServiceURLUtilMockedStatic.when(
				() -> EngineServiceURLUtil.getPublisherURL(
					_faroProject, "/imported-accounts/" + _DATA_SOURCE_ID)
			).thenReturn(
				publisherURL
			);

			String osbAsahSecurityToken = RandomTestUtil.randomString();

			tokenUtilMockedStatic.when(
				TokenUtil::getOSBAsahSecurityToken
			).thenReturn(
				osbAsahSecurityToken
			);

			String requestBody = RandomTestUtil.randomString();

			Response response =
				_importedAccountsFaroController.postImportedAccounts(
					_DATA_SOURCE_ID, new GroupInfo(_GROUP_ID), requestBody);

			Assert.assertEquals(responseBody, response.getEntity());
			Assert.assertEquals(
				HttpStatus.SC_BAD_REQUEST, response.getStatus());

			ArgumentCaptor<HttpPost> httpPostArgumentCaptor =
				ArgumentCaptor.forClass(HttpPost.class);

			Mockito.verify(
				closeableHttpClient
			).execute(
				httpPostArgumentCaptor.capture()
			);

			HttpPost httpPost = httpPostArgumentCaptor.getValue();

			Assert.assertEquals(
				requestBody, EntityUtils.toString(httpPost.getEntity()));
			Assert.assertEquals(
				String.valueOf(_user.getUserId()),
				_getHeaderValue(
					httpPost, OSBAsahHeaderConstants.AUTHOR_USER_ID));
			Assert.assertEquals(
				_user.getFullName(),
				_getHeaderValue(
					httpPost, OSBAsahHeaderConstants.AUTHOR_USER_NAME));

			String baseURL = publisherURL.substring(
				0, publisherURL.lastIndexOf("/imported-accounts/"));

			Assert.assertEquals(
				DigestUtils.sha256Hex(osbAsahSecurityToken + baseURL),
				_getHeaderValue(
					httpPost,
					OSBAsahHeaderConstants.FARO_BACKEND_SECURITY_SIGNATURE));
			Assert.assertEquals(
				_faroProject.getProjectId(),
				_getHeaderValue(httpPost, OSBAsahHeaderConstants.PROJECT_ID));
			Assert.assertEquals(
				publisherURL, String.valueOf(httpPost.getURI()));
		}
	}

	private String _getHeaderValue(HttpPost httpPost, String name) {
		Header header = httpPost.getFirstHeader(name);

		return header.getValue();
	}

	private static final String _DATA_SOURCE_ID = String.valueOf(
		RandomTestUtil.randomLong());

	private static final long _GROUP_ID = RandomTestUtil.randomLong();

	private final ContactsEngineClient _contactsEngineClient = Mockito.mock(
		ContactsEngineClient.class);
	private final FaroProject _faroProject = Mockito.mock(FaroProject.class);
	private final FaroProjectLocalService _faroProjectLocalService =
		Mockito.mock(FaroProjectLocalService.class);
	private final ImportedAccountsFaroController
		_importedAccountsFaroController = new ImportedAccountsFaroController();
	private final User _user = Mockito.mock(User.class);

}