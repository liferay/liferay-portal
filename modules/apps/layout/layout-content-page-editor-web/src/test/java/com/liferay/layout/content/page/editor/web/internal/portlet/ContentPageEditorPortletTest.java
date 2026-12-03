/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet;

import com.liferay.layout.security.permission.resource.LayoutContentModelResourcePermission;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.permission.LayoutPermission;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.portlet.PortletException;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Lourdes Fernández Besada
 */
public class ContentPageEditorPortletTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_contentPageEditorPortlet = new ContentPageEditorPortlet();

		ReflectionTestUtil.setFieldValue(
			_contentPageEditorPortlet, "_layoutPermission", _layoutPermission);
		ReflectionTestUtil.setFieldValue(
			_contentPageEditorPortlet, "_modelResourcePermission",
			_modelResourcePermission);
	}

	@Test
	@TestInfo("LPD-117790")
	public void testDoDispatch() throws Exception {
		_assertCheckPermission(
			layout -> _contentPageEditorPortlet.doDispatch(
				_getMockLiferayPortletRenderRequest(layout),
				new MockLiferayPortletRenderResponse()));
	}

	@Test
	@TestInfo("LPD-117790")
	public void testProcessAction() throws Exception {
		_assertCheckPermission(
			layout -> _contentPageEditorPortlet.processAction(
				_getMockLiferayPortletActionRequest(layout),
				new MockLiferayPortletActionResponse()));
	}

	@Test
	@TestInfo("LPD-117790")
	public void testServeResource() throws Exception {
		_assertCheckPermission(
			layout -> _contentPageEditorPortlet.serveResource(
				_getMockLiferayResourceRequest(layout),
				new MockLiferayResourceResponse()));
	}

	private void _assertCheckPermission(
			UnsafeConsumer<Layout, Exception> unsafeConsumer)
		throws Exception {

		Layout layout = Mockito.mock(Layout.class);

		Mockito.when(
			_layoutPermission.containsLayoutUpdatePermission(
				_permissionChecker, layout)
		).thenReturn(
			true
		);

		_assertPrincipalException(false, () -> unsafeConsumer.accept(layout));

		Mockito.when(
			_layoutPermission.containsLayoutUpdatePermission(
				_permissionChecker, layout)
		).thenReturn(
			false
		);

		_assertPrincipalException(true, () -> unsafeConsumer.accept(layout));

		long plid = RandomTestUtil.randomLong();

		Mockito.when(
			layout.getPlid()
		).thenReturn(
			plid
		);

		Mockito.when(
			_modelResourcePermission.contains(
				_permissionChecker, plid, ActionKeys.UPDATE)
		).thenReturn(
			true
		);

		_assertPrincipalException(false, () -> unsafeConsumer.accept(layout));
	}

	private void _assertPrincipalException(
		boolean throwPrincipalException,
		UnsafeRunnable<Exception> unsafeRunnable) {

		try {
			unsafeRunnable.run();

			Assert.assertFalse(throwPrincipalException);
		}
		catch (PortletException portletException) {
			Assert.assertEquals(
				throwPrincipalException,
				portletException.getCause() instanceof
					PrincipalException.MustHavePermission);
		}
		catch (Throwable throwable) {
			Assert.assertFalse(throwPrincipalException);
		}
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
		Layout layout) {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(layout));

		return mockLiferayPortletActionRequest;
	}

	private MockLiferayPortletRenderRequest _getMockLiferayPortletRenderRequest(
		Layout layout) {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(layout));

		return mockLiferayPortletRenderRequest;
	}

	private MockLiferayResourceRequest _getMockLiferayResourceRequest(
		Layout layout) {

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		mockLiferayResourceRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(layout));

		return mockLiferayResourceRequest;
	}

	private ThemeDisplay _getThemeDisplay(Layout layout) {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setLayout(layout);
		themeDisplay.setPermissionChecker(_permissionChecker);

		return themeDisplay;
	}

	private ContentPageEditorPortlet _contentPageEditorPortlet;
	private final LayoutPermission _layoutPermission = Mockito.mock(
		LayoutPermission.class);
	private final LayoutContentModelResourcePermission
		_modelResourcePermission = Mockito.mock(
			LayoutContentModelResourcePermission.class);
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);

}