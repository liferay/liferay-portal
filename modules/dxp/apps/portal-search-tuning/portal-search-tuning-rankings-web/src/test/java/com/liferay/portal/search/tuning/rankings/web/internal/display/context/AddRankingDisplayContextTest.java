/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.tuning.rankings.web.internal.display.context;

import com.liferay.item.selector.ItemSelector;
import com.liferay.item.selector.ItemSelectorCriterion;
import com.liferay.portal.kernel.portlet.RequestBackedPortletURLFactory;
import com.liferay.portal.kernel.portlet.RequestBackedPortletURLFactoryUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.webcache.WebCachePoolUtil;
import com.liferay.portal.search.tuning.rankings.web.internal.BaseRankingsWebTestCase;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.portlet.PortletURL;
import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;

import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Brian Wulbern
 */
public class AddRankingDisplayContextTest extends BaseRankingsWebTestCase {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_setUpItemSelector();
		_setUpRenderResponse();

		_addRankingDisplayContext = new AddRankingDisplayContext(
			_itemSelector, _renderRequest, _renderResponse) {

			@Override
			protected boolean getEnterpriseSearchEnabled() {
				return false;
			}

		};
	}

	@After
	public void tearDown() {
		_portalUtilMockedStatic.close();
		_requestBackedPortletURLFactoryUtilMockedStatic.close();
		_webCachePoolUtilMockedStatic.close();
	}

	@Test
	@TestInfo("LPD-119837")
	public void testGetProps() {
		String redirect1 = RandomTestUtil.randomString();

		setUpPortletRequestParamValue(_renderRequest, "redirect", redirect1);

		_portalUtilMockedStatic.when(
			() -> PortalUtil.escapeRedirect(redirect1)
		).thenReturn(
			redirect1
		);

		Map<String, Object> props = _addRankingDisplayContext.getProps();

		Assert.assertEquals(redirect1, props.get("cancelURL"));

		String redirect2 = RandomTestUtil.randomString();

		setUpPortletRequestParamValue(_renderRequest, "redirect", redirect2);

		_portalUtilMockedStatic.when(
			() -> PortalUtil.escapeRedirect(redirect2)
		).thenReturn(
			null
		);

		props = _addRankingDisplayContext.getProps();

		Assert.assertEquals(_PORTLET_URL_STRING, props.get("cancelURL"));
	}

	private void _setUpItemSelector() {
		_requestBackedPortletURLFactoryUtilMockedStatic.when(
			() -> RequestBackedPortletURLFactoryUtil.create(_renderRequest)
		).thenReturn(
			Mockito.mock(RequestBackedPortletURLFactory.class)
		);

		Mockito.doReturn(
			Mockito.mock(PortletURL.class)
		).when(
			_itemSelector
		).getItemSelectorURL(
			Mockito.any(RequestBackedPortletURLFactory.class),
			Mockito.anyString(), Mockito.any(ItemSelectorCriterion.class)
		);
	}

	private void _setUpRenderResponse() {
		PortletURL portletURL = Mockito.mock(PortletURL.class);

		Mockito.when(
			portletURL.toString()
		).thenReturn(
			_PORTLET_URL_STRING
		);

		Mockito.doReturn(
			portletURL
		).when(
			_renderResponse
		).createRenderURL();

		Mockito.doReturn(
			RandomTestUtil.randomString()
		).when(
			_renderResponse
		).getNamespace();
	}

	private static final String _PORTLET_URL_STRING =
		RandomTestUtil.randomString();

	private AddRankingDisplayContext _addRankingDisplayContext;
	private final ItemSelector _itemSelector = Mockito.mock(ItemSelector.class);
	private final MockedStatic<PortalUtil> _portalUtilMockedStatic =
		Mockito.mockStatic(PortalUtil.class);
	private final RenderRequest _renderRequest = Mockito.mock(
		RenderRequest.class);
	private final RenderResponse _renderResponse = Mockito.mock(
		RenderResponse.class);
	private final MockedStatic<RequestBackedPortletURLFactoryUtil>
		_requestBackedPortletURLFactoryUtilMockedStatic = Mockito.mockStatic(
			RequestBackedPortletURLFactoryUtil.class);
	private final MockedStatic<WebCachePoolUtil> _webCachePoolUtilMockedStatic =
		Mockito.mockStatic(WebCachePoolUtil.class);

}