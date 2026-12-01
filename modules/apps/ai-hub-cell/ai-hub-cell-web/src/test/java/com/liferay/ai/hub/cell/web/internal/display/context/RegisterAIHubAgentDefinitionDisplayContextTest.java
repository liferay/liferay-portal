/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.web.internal.display.context;

import com.liferay.ai.hub.cell.client.AIHubCellClient;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.portlet.ActionURL;
import jakarta.portlet.MutableActionParameters;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Stefano Motta
 */
public class RegisterAIHubAgentDefinitionDisplayContextTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		HttpServletRequest httpServletRequest = Mockito.mock(
			HttpServletRequest.class);

		ThemeDisplay themeDisplay = Mockito.mock(ThemeDisplay.class);

		Mockito.when(
			themeDisplay.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			themeDisplay.getLanguageId()
		).thenReturn(
			_LANGUAGE_ID
		);

		Mockito.when(
			httpServletRequest.getAttribute(WebKeys.THEME_DISPLAY)
		).thenReturn(
			themeDisplay
		);

		Mockito.when(
			httpServletRequest.getParameter("redirect")
		).thenReturn(
			_REDIRECT
		);

		LiferayPortletResponse liferayPortletResponse = Mockito.mock(
			LiferayPortletResponse.class);

		ActionURL actionURL = Mockito.mock(ActionURL.class);

		Mockito.when(
			actionURL.getActionParameters()
		).thenReturn(
			Mockito.mock(MutableActionParameters.class)
		);

		Mockito.when(
			actionURL.toString()
		).thenReturn(
			_REGISTER_AI_HUB_AGENT_DEFINITION_URL
		);

		Mockito.when(
			liferayPortletResponse.createActionURL()
		).thenReturn(
			actionURL
		);

		Mockito.when(
			liferayPortletResponse.getNamespace()
		).thenReturn(
			_PORTLET_NAMESPACE
		);

		Mockito.when(
			_userLocalService.fetchUserByExternalReferenceCode(
				"AI_HUB_AGENT_DEFINITION_" + _EXTERNAL_REFERENCE_CODE_1,
				_COMPANY_ID)
		).thenReturn(
			Mockito.mock(User.class)
		);

		_registerAIHubAgentDefinitionDisplayContext =
			new RegisterAIHubAgentDefinitionDisplayContext(
				_aiHubCellClient, httpServletRequest, liferayPortletResponse,
				_userLocalService);
	}

	@Test
	public void testGetProps() throws Exception {
		Mockito.when(
			_aiHubCellClient.getAIHubAgentDefinitionsJSONArray(
				_COMPANY_ID, _LANGUAGE_ID)
		).thenReturn(
			JSONUtil.putAll(
				_getAIHubAgentDefinitionJSONObject(
					_EXTERNAL_REFERENCE_CODE_1, _TITLE_1),
				_getAIHubAgentDefinitionJSONObject(
					_EXTERNAL_REFERENCE_CODE_2, _TITLE_2),
				_getAIHubAgentDefinitionJSONObject(
					_EXTERNAL_REFERENCE_CODE_3, _TITLE_3))
		);

		Map<String, Object> props =
			_registerAIHubAgentDefinitionDisplayContext.getProps();

		Assert.assertEquals(
			Arrays.asList(
				HashMapBuilder.put(
					"externalReferenceCode", _EXTERNAL_REFERENCE_CODE_2
				).put(
					"title", _TITLE_2
				).build(),
				HashMapBuilder.put(
					"externalReferenceCode", _EXTERNAL_REFERENCE_CODE_3
				).put(
					"title", _TITLE_3
				).build()),
			props.get("agentDefinitions"));
		Assert.assertEquals(_PORTLET_NAMESPACE, props.get("portletNamespace"));
		Assert.assertEquals(_REDIRECT, props.get("redirect"));
		Assert.assertEquals(
			_REGISTER_AI_HUB_AGENT_DEFINITION_URL,
			props.get("registerAIHubAgentDefinitionURL"));
		Assert.assertEquals(
			_PORTLET_NAMESPACE + "registerAIHubAgentDefinitionButton",
			props.get("submitButtonId"));

		Mockito.when(
			_aiHubCellClient.getAIHubAgentDefinitionsJSONArray(
				Mockito.anyLong(), Mockito.anyString())
		).thenThrow(
			new Exception(RandomTestUtil.randomString())
		);

		props = _registerAIHubAgentDefinitionDisplayContext.getProps();

		Assert.assertNull(props.get("agentDefinitions"));
	}

	private JSONObject _getAIHubAgentDefinitionJSONObject(
		String externalReferenceCode, String title) {

		return JSONUtil.put(
			"externalReferenceCode", externalReferenceCode
		).put(
			"title", title
		);
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _EXTERNAL_REFERENCE_CODE_1 =
		RandomTestUtil.randomString();

	private static final String _EXTERNAL_REFERENCE_CODE_2 =
		RandomTestUtil.randomString();

	private static final String _EXTERNAL_REFERENCE_CODE_3 =
		RandomTestUtil.randomString();

	private static final String _LANGUAGE_ID = RandomTestUtil.randomString();

	private static final String _PORTLET_NAMESPACE =
		RandomTestUtil.randomString();

	private static final String _REDIRECT = RandomTestUtil.randomString();

	private static final String _REGISTER_AI_HUB_AGENT_DEFINITION_URL =
		RandomTestUtil.randomString();

	private static final String _TITLE_1 = RandomTestUtil.randomString();

	private static final String _TITLE_2 = RandomTestUtil.randomString();

	private static final String _TITLE_3 = RandomTestUtil.randomString();

	private final AIHubCellClient _aiHubCellClient = Mockito.mock(
		AIHubCellClient.class);
	private RegisterAIHubAgentDefinitionDisplayContext
		_registerAIHubAgentDefinitionDisplayContext;
	private final UserLocalService _userLocalService = Mockito.mock(
		UserLocalService.class);

}