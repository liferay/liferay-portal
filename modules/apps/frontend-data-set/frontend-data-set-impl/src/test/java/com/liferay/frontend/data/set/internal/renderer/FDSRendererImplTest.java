/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.data.set.internal.renderer;

import com.liferay.frontend.data.set.SystemFDSEntry;
import com.liferay.frontend.data.set.SystemFDSEntryRegistry;
import com.liferay.frontend.data.set.internal.serializer.CustomFDSSerializer;
import com.liferay.frontend.data.set.serializer.FDSSerializer;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.template.react.renderer.ComponentDescriptor;
import com.liferay.portal.template.react.renderer.ReactRenderer;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.portlet.PortletURL;
import jakarta.portlet.ResourceURL;

import jakarta.servlet.http.HttpServletRequest;

import java.io.StringWriter;
import java.io.Writer;

import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.MockSettings;
import org.mockito.Mockito;

/**
 * @author Juanjo Fernandez
 */
public class FDSRendererImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		Portal portal = Mockito.mock(Portal.class);

		MockSettings mockSettings = Mockito.withSettings();

		Mockito.when(
			portal.getControlPanelPortletURL(
				Mockito.any(HttpServletRequest.class), Mockito.anyString(),
				Mockito.anyString())
		).thenReturn(
			Mockito.mock(
				PortletURL.class,
				mockSettings.extraInterfaces(ResourceURL.class))
		);

		ReflectionTestUtil.setFieldValue(_fdsRendererImpl, "_portal", portal);

		ReflectionTestUtil.setFieldValue(
			_fdsRendererImpl, "_customFDSSerializer", _customFDSSerializer);
		ReflectionTestUtil.setFieldValue(
			_fdsRendererImpl, "_fdsSerializer", _fdsSerializer);
		ReflectionTestUtil.setFieldValue(
			_fdsRendererImpl, "_reactRenderer", _reactRenderer);
		ReflectionTestUtil.setFieldValue(
			_fdsRendererImpl, "_systemFDSEntryRegistry",
			_systemFDSEntryRegistry);

		Mockito.when(
			_httpServletRequest.getAttribute(WebKeys.THEME_DISPLAY)
		).thenReturn(
			Mockito.mock(ThemeDisplay.class)
		);
	}

	@Test
	public void testRenderWhenDataSetIsCustom() throws Exception {
		_mockCustomFDSSerializer();

		Map<String, Object> props = _render(true);

		Assert.assertTrue((boolean)props.get("searchAsYouType"));
		Assert.assertTrue((boolean)props.get("searchSuggestionsEnabled"));
		Assert.assertTrue((boolean)props.get("showPagination"));
		Assert.assertTrue((boolean)props.get("showSearch"));
	}

	@Test
	public void testRenderWhenDataSetIsSystem() throws Exception {
		_mockFDSSerializer(_fdsSerializer);

		Mockito.when(
			_systemFDSEntryRegistry.getSystemFDSEntry(_FDS_NAME)
		).thenReturn(
			Mockito.mock(SystemFDSEntry.class)
		);

		Map<String, Object> props = _render(true);

		Assert.assertTrue((boolean)props.get("searchAsYouType"));
		Assert.assertTrue((boolean)props.get("searchSuggestionsEnabled"));
		Assert.assertTrue((boolean)props.get("showPagination"));
		Assert.assertTrue((boolean)props.get("showSearch"));
	}

	@Test
	public void testRenderWhenDataSetIsViewsOnly() throws Exception {
		_mockFDSSerializer(_fdsSerializer);

		Map<String, Object> props = _render(true);

		Assert.assertFalse(props.containsKey("searchAsYouType"));
		Assert.assertFalse(props.containsKey("searchSuggestionsEnabled"));
		Assert.assertTrue((boolean)props.get("showPagination"));
		Assert.assertFalse((boolean)props.get("showSearch"));
	}

	@Test
	public void testRenderWhenPaginationIsHiddenByCode() throws Exception {
		_mockCustomFDSSerializer();

		Map<String, Object> props = _render(false);

		Assert.assertFalse((boolean)props.get("showPagination"));
	}

	@Test
	public void testRenderWhenPaginationIsHiddenByTheConfiguration()
		throws Exception {

		_mockCustomFDSSerializer();

		Mockito.when(
			_customFDSSerializer.serializeShowPagination(
				_FDS_NAME, _httpServletRequest)
		).thenReturn(
			false
		);

		Map<String, Object> props = _render(true);

		Assert.assertFalse((boolean)props.get("showPagination"));
	}

	@Test
	public void testRenderWithSelectionFilterTokenResolutions()
		throws Exception {

		_mockCustomFDSSerializer();

		JSONObject selectionFilterTokenResolutionsJSONObject = JSONUtil.put(
			RandomTestUtil.randomString(),
			JSONUtil.put(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()));

		_fdsRendererImpl.render(
			HashMapBuilder.<String, Object>put(
				"selectionFilterTokenResolutions",
				selectionFilterTokenResolutionsJSONObject
			).build(),
			RandomTestUtil.randomString(), _FDS_NAME, _httpServletRequest, null,
			RandomTestUtil.randomBoolean(), null, new StringWriter());

		Mockito.verify(
			_customFDSSerializer
		).serializeFilters(
			_FDS_NAME, _httpServletRequest,
			selectionFilterTokenResolutionsJSONObject
		);
	}

	private void _mockCustomFDSSerializer() {
		Mockito.when(
			_customFDSSerializer.isAvailable(_FDS_NAME, _httpServletRequest)
		).thenReturn(
			true
		);

		_mockFDSSerializer(_customFDSSerializer);
	}

	private void _mockFDSSerializer(FDSSerializer fdsSerializer) {
		Mockito.when(
			fdsSerializer.serializeSearchAsYouType(
				_FDS_NAME, _httpServletRequest)
		).thenReturn(
			true
		);

		Mockito.when(
			fdsSerializer.serializeSearchSuggestionsEnabled(
				_FDS_NAME, _httpServletRequest)
		).thenReturn(
			true
		);

		Mockito.when(
			fdsSerializer.serializeShowPagination(
				_FDS_NAME, _httpServletRequest)
		).thenReturn(
			true
		);

		Mockito.when(
			fdsSerializer.serializeShowSearch(_FDS_NAME, _httpServletRequest)
		).thenReturn(
			true
		);
	}

	private Map<String, Object> _render(boolean showPagination)
		throws Exception {

		_fdsRendererImpl.render(
			HashMapBuilder.<String, Object>put(
				"showPagination", showPagination
			).put(
				"showSearch", false
			).build(),
			RandomTestUtil.randomString(), _FDS_NAME, _httpServletRequest, null,
			RandomTestUtil.randomBoolean(), null, new StringWriter());

		ArgumentCaptor<Map<String, Object>> argumentCaptor =
			ArgumentCaptor.forClass(Map.class);

		Mockito.verify(
			_reactRenderer
		).renderReact(
			Mockito.any(ComponentDescriptor.class), argumentCaptor.capture(),
			Mockito.eq(_httpServletRequest), Mockito.any(Writer.class)
		);

		return argumentCaptor.getValue();
	}

	private static final String _FDS_NAME = RandomTestUtil.randomString();

	private final CustomFDSSerializer _customFDSSerializer = Mockito.mock(
		CustomFDSSerializer.class);
	private final FDSRendererImpl _fdsRendererImpl = new FDSRendererImpl();
	private final FDSSerializer _fdsSerializer = Mockito.mock(
		FDSSerializer.class);
	private final HttpServletRequest _httpServletRequest = Mockito.mock(
		HttpServletRequest.class);
	private final ReactRenderer _reactRenderer = Mockito.mock(
		ReactRenderer.class);
	private final SystemFDSEntryRegistry _systemFDSEntryRegistry = Mockito.mock(
		SystemFDSEntryRegistry.class);

}