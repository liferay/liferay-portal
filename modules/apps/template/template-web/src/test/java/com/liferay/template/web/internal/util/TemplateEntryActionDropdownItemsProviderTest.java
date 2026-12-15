/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.template.web.internal.util;

import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalServiceUtil;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItem;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.LiferayPortletURL;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.taglib.security.PermissionsURLTag;
import com.liferay.template.model.TemplateEntry;
import com.liferay.template.web.internal.security.permissions.resource.TemplateEntryPermission;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Objects;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Brian Wulbern
 */
public class TemplateEntryActionDropdownItemsProviderTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		_ddmTemplateLocalServiceUtilMockedStatic.when(
			() -> DDMTemplateLocalServiceUtil.fetchDDMTemplate(
				Mockito.anyLong())
		).thenReturn(
			Mockito.mock(DDMTemplate.class)
		);

		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(Mockito.mock(Language.class));

		Mockito.when(
			languageUtil.get(
				Mockito.any(HttpServletRequest.class), Mockito.anyString())
		).thenAnswer(
			invocationOnMock -> invocationOnMock.getArguments()[1]
		);

		Mockito.when(
			_liferayPortletResponse.createRenderURL()
		).thenReturn(
			Mockito.mock(LiferayPortletURL.class)
		);

		Mockito.when(
			_themeDisplay.getPermissionChecker()
		).thenReturn(
			_permissionChecker
		);

		Mockito.when(
			_themeDisplay.getScopeGroup()
		).thenReturn(
			Mockito.mock(Group.class)
		);
	}

	@After
	public void tearDown() {
		_ddmTemplateLocalServiceUtilMockedStatic.close();
		_permissionsURLTagMockedStatic.close();
		_templateEntryPermissionMockedStatic.close();
	}

	@Test
	public void testGetActionDropdownItems() {
		Assert.assertNull(_fetchCopyDropdownItem());

		_templateEntryPermissionMockedStatic.when(
			() -> TemplateEntryPermission.contains(
				_permissionChecker, _templateEntry, ActionKeys.VIEW)
		).thenReturn(
			true
		);

		Assert.assertNotNull(_fetchCopyDropdownItem());
	}

	private DropdownItem _fetchCopyDropdownItem() {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _themeDisplay);

		TemplateEntryActionDropdownItemsProvider
			templateEntryActionDropdownItemsProvider =
				new TemplateEntryActionDropdownItemsProvider(
					true, mockHttpServletRequest, _liferayPortletResponse,
					StringPool.BLANK, _templateEntry);

		for (DropdownItem dropdownGroupItem :
				templateEntryActionDropdownItemsProvider.
					getActionDropdownItems()) {

			List<DropdownItem> dropdownItems =
				(List<DropdownItem>)dropdownGroupItem.get("items");

			for (DropdownItem dropdownItem : dropdownItems) {
				if (Objects.equals(dropdownItem.get("label"), "make-a-copy")) {
					return dropdownItem;
				}
			}
		}

		return null;
	}

	private final MockedStatic<DDMTemplateLocalServiceUtil>
		_ddmTemplateLocalServiceUtilMockedStatic = Mockito.mockStatic(
			DDMTemplateLocalServiceUtil.class);
	private final LiferayPortletResponse _liferayPortletResponse = Mockito.mock(
		LiferayPortletResponse.class);
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);
	private final MockedStatic<PermissionsURLTag>
		_permissionsURLTagMockedStatic = Mockito.mockStatic(
			PermissionsURLTag.class);
	private final TemplateEntry _templateEntry = Mockito.mock(
		TemplateEntry.class);
	private final MockedStatic<TemplateEntryPermission>
		_templateEntryPermissionMockedStatic = Mockito.mockStatic(
			TemplateEntryPermission.class);
	private final ThemeDisplay _themeDisplay = Mockito.mock(ThemeDisplay.class);

}