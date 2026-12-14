/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.web.internal.frontend.taglib.servlet.taglib;

import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.staging.StagingGroupHelper;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Balázs Sáfrány-Kovalik
 */
public class LayoutMarkdownScreenNavigationEntryTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ReflectionTestUtil.setFieldValue(
			_layoutMarkdownScreenNavigationEntry, "_stagingGroupHelper",
			_stagingGroupHelper);

		Mockito.when(
			_layout.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			_layout.getGroup()
		).thenReturn(
			_group
		);

		Mockito.when(
			_layout.getType()
		).thenReturn(
			LayoutConstants.TYPE_CONTENT
		);

		_featureFlagManagerUtilMockedStatic.when(
			() -> FeatureFlagManagerUtil.isEnabled(_COMPANY_ID, "LPD-100037")
		).thenReturn(
			true
		);
	}

	@After
	public void tearDown() {
		_featureFlagManagerUtilMockedStatic.close();
	}

	@Test
	@TestInfo("LPD-114540")
	public void testIsVisible() {
		Assert.assertTrue(
			_layoutMarkdownScreenNavigationEntry.isVisible(null, _layout));

		_testIsVisibleWithDraftLayout();
		_testIsVisibleWithFeatureFlagDisabled();
		_testIsVisibleWithLayoutPrototypeGroup();
		_testIsVisibleWithLayoutSetPrototypeGroup();
		_testIsVisibleWithLiveGroup();
		_testIsVisibleWithPrivateLayout();
		_testIsVisibleWithTypePortletLayout();
		_testIsVisibleWithTypeUtilityLayout();
	}

	private void _testIsVisibleWithDraftLayout() {
		Mockito.clearInvocations(_stagingGroupHelper);

		Mockito.when(
			_layout.isDraftLayout()
		).thenReturn(
			true
		);

		Assert.assertFalse(
			_layoutMarkdownScreenNavigationEntry.isVisible(null, _layout));

		Mockito.verifyNoInteractions(_stagingGroupHelper);

		Mockito.when(
			_layout.isDraftLayout()
		).thenReturn(
			false
		);
	}

	private void _testIsVisibleWithFeatureFlagDisabled() {
		Mockito.clearInvocations(_stagingGroupHelper);

		_featureFlagManagerUtilMockedStatic.when(
			() -> FeatureFlagManagerUtil.isEnabled(_COMPANY_ID, "LPD-100037")
		).thenReturn(
			false
		);

		Assert.assertFalse(
			_layoutMarkdownScreenNavigationEntry.isVisible(null, _layout));

		Mockito.verifyNoInteractions(_stagingGroupHelper);

		_featureFlagManagerUtilMockedStatic.when(
			() -> FeatureFlagManagerUtil.isEnabled(_COMPANY_ID, "LPD-100037")
		).thenReturn(
			true
		);
	}

	private void _testIsVisibleWithLayoutPrototypeGroup() {
		Mockito.when(
			_group.isLayoutPrototype()
		).thenReturn(
			true
		);

		Assert.assertFalse(
			_layoutMarkdownScreenNavigationEntry.isVisible(null, _layout));

		Mockito.when(
			_group.isLayoutPrototype()
		).thenReturn(
			false
		);
	}

	private void _testIsVisibleWithLayoutSetPrototypeGroup() {
		Mockito.when(
			_group.isLayoutSetPrototype()
		).thenReturn(
			true
		);

		Assert.assertFalse(
			_layoutMarkdownScreenNavigationEntry.isVisible(null, _layout));

		Mockito.when(
			_group.isLayoutSetPrototype()
		).thenReturn(
			false
		);
	}

	private void _testIsVisibleWithLiveGroup() {
		Mockito.when(
			_stagingGroupHelper.isLiveGroup(_group)
		).thenReturn(
			true
		);

		Assert.assertFalse(
			_layoutMarkdownScreenNavigationEntry.isVisible(null, _layout));

		Mockito.when(
			_stagingGroupHelper.isLiveGroup(_group)
		).thenReturn(
			false
		);
	}

	private void _testIsVisibleWithPrivateLayout() {
		Mockito.when(
			_layout.isPrivateLayout()
		).thenReturn(
			true
		);

		Assert.assertFalse(
			_layoutMarkdownScreenNavigationEntry.isVisible(null, _layout));

		Mockito.when(
			_layout.isPrivateLayout()
		).thenReturn(
			false
		);
	}

	private void _testIsVisibleWithTypePortletLayout() {
		Mockito.clearInvocations(_stagingGroupHelper);

		Mockito.when(
			_layout.getType()
		).thenReturn(
			LayoutConstants.TYPE_PORTLET
		);

		Assert.assertFalse(
			_layoutMarkdownScreenNavigationEntry.isVisible(null, _layout));

		Mockito.verifyNoInteractions(_stagingGroupHelper);

		Mockito.when(
			_layout.getType()
		).thenReturn(
			LayoutConstants.TYPE_CONTENT
		);
	}

	private void _testIsVisibleWithTypeUtilityLayout() {
		Mockito.clearInvocations(_stagingGroupHelper);

		Mockito.when(
			_layout.getType()
		).thenReturn(
			LayoutConstants.TYPE_UTILITY
		);

		Assert.assertFalse(
			_layoutMarkdownScreenNavigationEntry.isVisible(null, _layout));

		Mockito.verifyNoInteractions(_stagingGroupHelper);

		Mockito.when(
			_layout.getType()
		).thenReturn(
			LayoutConstants.TYPE_CONTENT
		);
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private final MockedStatic<FeatureFlagManagerUtil>
		_featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
			FeatureFlagManagerUtil.class);
	private final Group _group = Mockito.mock(Group.class);
	private final Layout _layout = Mockito.mock(Layout.class);
	private final LayoutMarkdownScreenNavigationEntry
		_layoutMarkdownScreenNavigationEntry =
			new LayoutMarkdownScreenNavigationEntry();
	private final StagingGroupHelper _stagingGroupHelper = Mockito.mock(
		StagingGroupHelper.class);

}