/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.util;

import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.HttpUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.security.key.secret.SecretResolverUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.http.HttpServletResponse;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Adolfo Pérez
 */
public class RemoteImportHttpUtilTest {

	@ClassRule
	@Rule
	public static LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@After
	public void tearDown() {
		_httpUtilMockedStatic.close();
		_secretResolverUtilMockedStatic.close();
	}

	@Test
	public void testPostImportProcess() throws Exception {
		List<Http.Options> optionsList = new ArrayList<>();

		_httpUtilMockedStatic.when(
			() -> HttpUtil.URLtoString(Mockito.any(Http.Options.class))
		).thenAnswer(
			invocation -> {
				Http.Options options = invocation.getArgument(0);

				Http.Response response = new Http.Response();

				response.setResponseCode(HttpServletResponse.SC_OK);

				options.setResponse(response);

				if (StringUtil.endsWith(
						options.getLocation(), "/o/oauth2/token")) {

					return JSONUtil.put(
						"access_token", RandomTestUtil.randomString()
					).toString();
				}

				optionsList.add(options);

				return JSONUtil.put(
					"id", RandomTestUtil.randomLong()
				).toString();
			}
		);

		long importPreviewId = RandomTestUtil.randomLong();

		RemoteImportHttpUtil.postImportProcess(
			RandomTestUtil.randomLong(),
			JSONUtil.put(
				"assetLibraries", JSONFactoryUtil.createJSONArray()
			).put(
				"id", importPreviewId
			).put(
				"portletDataHandlers", JSONFactoryUtil.createJSONArray()
			).put(
				"sites", JSONFactoryUtil.createJSONArray()
			),
			RandomTestUtil.randomString(),
			HashMapBuilder.<String, Serializable>put(
				"clientId", RandomTestUtil.randomString()
			).put(
				"clientSecret", RandomTestUtil.randomString()
			).put(
				"hostname", "localhost"
			).build());

		Http.Options options = optionsList.get(0);

		Assert.assertEquals(
			"http://localhost/o/export-import/v1.0/import-processes",
			options.getLocation());

		Http.Body body = options.getBody();

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			body.getContent());

		Assert.assertEquals(
			importPreviewId, jsonObject.getLong("importPreviewId"));

		Assert.assertEquals(optionsList.toString(), 1, optionsList.size());
	}

	private final MockedStatic<HttpUtil> _httpUtilMockedStatic =
		Mockito.mockStatic(HttpUtil.class);
	private final MockedStatic<SecretResolverUtil>
		_secretResolverUtilMockedStatic = Mockito.mockStatic(
			SecretResolverUtil.class);

}