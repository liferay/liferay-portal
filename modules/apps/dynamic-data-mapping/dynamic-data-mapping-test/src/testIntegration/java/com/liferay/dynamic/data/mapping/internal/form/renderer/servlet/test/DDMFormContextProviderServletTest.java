/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.internal.form.renderer.servlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.constants.DDMFormConstants;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepository;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.upload.UploadException;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.Servlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Pedro Queiroz
 */
@RunWith(Arquillian.class)
public class DDMFormContextProviderServletTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testDoPost() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.addPreferredLocale(LocaleUtil.US);
		mockHttpServletRequest.setAttribute(
			WebKeys.CURRENT_URL, "http://" + RandomTestUtil.randomString());

		User user = UserTestUtil.addUser();

		mockHttpServletRequest.setAttribute(WebKeys.USER, user);
		mockHttpServletRequest.setAttribute(WebKeys.USER_ID, user.getUserId());

		mockHttpServletRequest.setMethod("POST");
		mockHttpServletRequest.setParameter("languageId", "en_US");
		mockHttpServletRequest.setParameter("returnFullContext", "true");

		Group group = GroupTestUtil.addGroup();

		mockHttpServletRequest.setParameter(
			"serializedFormContext",
			JSONUtil.put(
				"groupId", group.getGroupId()
			).put(
				"pages",
				JSONUtil.put(
					JSONUtil.put(
						"description", RandomTestUtil.randomString()
					).put(
						"rows",
						JSONUtil.put(
							JSONUtil.put(
								"columns",
								JSONUtil.put(
									JSONUtil.put(
										"fields",
										JSONUtil.put(
											JSONUtil.put(
												"fieldName",
												RandomTestUtil.randomString()
											).put(
												"type", "document_library"
											))
									).put(
										"size", 12
									))))
					).put(
						"title", RandomTestUtil.randomString()
					))
			).put(
				"rules", JSONUtil.putAll()
			).toString());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_ddmFormContextProviderServlet.service(
				mockHttpServletRequest, new MockHttpServletResponse());
		}

		Assert.assertNull(
			_portletFileRepository.fetchPortletRepository(
				group.getGroupId(), DDMFormConstants.SERVICE_NAME));

		_groupLocalService.deleteGroup(group);
		_userLocalService.deleteUser(user);
	}

	@Test
	public void testThemeDisplayIsPresent()
		throws IOException, ServletException {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();
		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		mockHttpServletRequest.setAttribute(
			WebKeys.CURRENT_URL,
			"http://liferay.com/web/guest/dynamic-data-mapping-form-context-" +
				"provider");

		_ddmFormContextProviderServlet.service(
			mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertNotNull(
			mockHttpServletRequest.getAttribute(WebKeys.THEME_DISPLAY));
	}

	@Test
	public void testUploadExceptionReturnsJSONErrorResponse() throws Exception {

		// Exceeded Liferay file item size limit

		_testUploadExceptionReturnsJSONErrorResponse(false, true, false);

		// Exceeded file size limit

		_testUploadExceptionReturnsJSONErrorResponse(true, false, false);

		// Exceeded upload request size limit

		_testUploadExceptionReturnsJSONErrorResponse(false, false, true);
	}

	private void _testUploadExceptionReturnsJSONErrorResponse(
			boolean exceededFileSizeLimit,
			boolean exceededLiferayFileItemSizeLimit,
			boolean exceededUploadRequestSizeLimit)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.addPreferredLocale(LocaleUtil.US);

		UploadException uploadException = new UploadException(
			RandomTestUtil.randomString());

		uploadException.setExceededFileSizeLimit(exceededFileSizeLimit);
		uploadException.setExceededLiferayFileItemSizeLimit(
			exceededLiferayFileItemSizeLimit);
		uploadException.setExceededUploadRequestSizeLimit(
			exceededUploadRequestSizeLimit);

		mockHttpServletRequest.setAttribute(
			WebKeys.UPLOAD_EXCEPTION, uploadException);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_ddmFormContextProviderServlet.service(
			mockHttpServletRequest, mockHttpServletResponse);

		JSONObject jsonObject = _jsonFactory.createJSONObject(
			mockHttpServletResponse.getContentAsString());

		Assert.assertEquals(
			_language.get(LocaleUtil.US, "upload-size-is-too-large"),
			jsonObject.getString("error"));

		Assert.assertEquals(
			ContentTypes.APPLICATION_JSON,
			mockHttpServletResponse.getContentType());
		Assert.assertEquals(
			HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE,
			mockHttpServletResponse.getStatus());
	}

	@Inject(
		filter = "osgi.http.whiteboard.servlet.name=com.liferay.dynamic.data.mapping.form.renderer.internal.servlet.DDMFormContextProviderServlet"
	)
	private Servlet _ddmFormContextProviderServlet;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject
	private Language _language;

	@Inject
	private PortletFileRepository _portletFileRepository;

	@Inject
	private UserLocalService _userLocalService;

}