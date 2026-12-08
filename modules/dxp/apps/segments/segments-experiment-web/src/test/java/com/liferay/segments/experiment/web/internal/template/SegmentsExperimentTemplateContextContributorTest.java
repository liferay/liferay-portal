/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.experiment.web.internal.template;

import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ProxyFactory;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.product.navigation.control.menu.BaseProductNavigationControlMenuEntry;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class SegmentsExperimentTemplateContextContributorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testPrepare() {
		_themeDisplay.setSignedIn(false);

		Assert.assertNull(_prepare());

		Assert.assertEquals(0, _panelStateOpenCount);
		Assert.assertEquals(0, _showCount);

		_themeDisplay.setSignedIn(true);

		Assert.assertNull(_prepare());

		Assert.assertEquals(1, _panelStateOpenCount);
		Assert.assertEquals(0, _showCount);

		_panelStateOpen = true;

		Assert.assertEquals(
			" lfr-has-segments-experiment-panel open-admin-panel open",
			_prepare());

		Assert.assertEquals(2, _panelStateOpenCount);
		Assert.assertEquals(1, _showCount);
	}

	private Object _prepare() {
		Map<String, Object> contextObjects = new HashMap<>();

		_segmentsExperimentTemplateContextContributor.prepare(
			contextObjects, _httpServletRequest);

		return contextObjects.get("bodyCssClass");
	}

	private final HttpServletRequest _httpServletRequest =
		new HttpServletRequestWrapper(
			ProxyFactory.newDummyInstance(HttpServletRequest.class)) {

			@Override
			public Object getAttribute(String name) {
				if (name.equals(WebKeys.THEME_DISPLAY)) {
					return _themeDisplay;
				}

				return super.getAttribute(name);
			}

		};

	private boolean _panelStateOpen;
	private int _panelStateOpenCount;

	private final SegmentsExperimentTemplateContextContributor
		_segmentsExperimentTemplateContextContributor =
			new SegmentsExperimentTemplateContextContributor(
				new BaseProductNavigationControlMenuEntry() {

					@Override
					public String getLabel(Locale locale) {
						return null;
					}

					@Override
					public String getURL(
						HttpServletRequest httpServletRequest) {

						return null;
					}

					@Override
					public boolean isPanelStateOpen(
						HttpServletRequest httpServletRequest, String key) {

						_panelStateOpenCount++;

						return _panelStateOpen;
					}

					@Override
					public boolean isShow(
						HttpServletRequest httpServletRequest) {

						_showCount++;

						return true;
					}

				});

	private int _showCount;
	private final ThemeDisplay _themeDisplay = new ThemeDisplay();

}