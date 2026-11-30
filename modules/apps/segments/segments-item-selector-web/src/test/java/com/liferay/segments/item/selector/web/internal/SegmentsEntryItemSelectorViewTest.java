/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.item.selector.web.internal;

import com.liferay.item.selector.ItemSelectorViewDescriptorRenderer;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.segments.item.selector.SegmentsEntryItemSelectorCriterion;

import jakarta.portlet.PortletURL;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletContext;

import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Víctor Galán
 */
public class SegmentsEntryItemSelectorViewTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_segmentsEntryItemSelectorView,
			"_itemSelectorViewDescriptorRenderer",
			Mockito.mock(ItemSelectorViewDescriptorRenderer.class));

		Mockito.when(
			_servletContext.getRequestDispatcher("/deprecation_warning.jsp")
		).thenReturn(
			_requestDispatcher
		);

		ReflectionTestUtil.setFieldValue(
			_segmentsEntryItemSelectorView, "_servletContext", _servletContext);
	}

	@FeatureFlag("LPD-78863")
	@Test
	public void testRenderHTML() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();
		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_segmentsEntryItemSelectorView.renderHTML(
			mockHttpServletRequest, mockHttpServletResponse,
			new SegmentsEntryItemSelectorCriterion(),
			Mockito.mock(PortletURL.class), RandomTestUtil.randomString(),
			RandomTestUtil.randomBoolean());

		Mockito.verify(
			_requestDispatcher
		).include(
			mockHttpServletRequest, mockHttpServletResponse
		);
	}

	@FeatureFlag(enable = false, value = "LPD-78863")
	@Test
	public void testRenderHTMLWhenFeatureFlagIsDisabled() throws Exception {
		_segmentsEntryItemSelectorView.renderHTML(
			new MockHttpServletRequest(), new MockHttpServletResponse(),
			new SegmentsEntryItemSelectorCriterion(),
			Mockito.mock(PortletURL.class), RandomTestUtil.randomString(),
			RandomTestUtil.randomBoolean());

		Mockito.verify(
			_requestDispatcher, Mockito.never()
		).include(
			Mockito.any(), Mockito.any()
		);
	}

	private final RequestDispatcher _requestDispatcher = Mockito.mock(
		RequestDispatcher.class);
	private final SegmentsEntryItemSelectorView _segmentsEntryItemSelectorView =
		new SegmentsEntryItemSelectorView();
	private final ServletContext _servletContext = Mockito.mock(
		ServletContext.class);

}