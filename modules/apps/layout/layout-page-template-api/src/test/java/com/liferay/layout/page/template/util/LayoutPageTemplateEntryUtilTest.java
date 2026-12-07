/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.util;

import com.liferay.design.library.util.DesignLibraryUtil;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.After;
import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Georgel Pop
 */
public class LayoutPageTemplateEntryUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@After
	public void tearDown() {
		_designLibraryUtilMockedStatic.close();
		_groupLocalServiceUtilMockedStatic.close();
	}

	@Test
	@TestInfo("LPD-109972")
	public void testFetchDesignLibraryGroup() {
		long designLibraryGroupId = RandomTestUtil.randomLong();

		_setUpDesignLibraryGroup(designLibraryGroupId);

		long groupId = RandomTestUtil.randomLong();

		Assert.assertNull(
			LayoutPageTemplateEntryUtil.fetchDesignLibraryGroup(
				groupId, _mockLayoutPageTemplateEntry(0)));
		Assert.assertNull(
			LayoutPageTemplateEntryUtil.fetchDesignLibraryGroup(
				groupId,
				_mockLayoutPageTemplateEntry(RandomTestUtil.randomLong())));
		Assert.assertNull(
			LayoutPageTemplateEntryUtil.fetchDesignLibraryGroup(
				groupId, _mockLayoutPageTemplateEntry(groupId)));
		Assert.assertSame(
			_designLibraryGroup,
			LayoutPageTemplateEntryUtil.fetchDesignLibraryGroup(
				groupId, _mockLayoutPageTemplateEntry(designLibraryGroupId)));
	}

	@Test
	@TestInfo("LPD-109972")
	public void testGetScopeERC() {
		String externalReferenceCode = RandomTestUtil.randomString();

		_setUpDesignLibraryGroupExternalReferenceCode(externalReferenceCode);

		Assert.assertEquals(
			externalReferenceCode,
			LayoutPageTemplateEntryUtil.getScopeERC(_designLibraryGroup));

		Assert.assertEquals(
			StringPool.BLANK, LayoutPageTemplateEntryUtil.getScopeERC(null));
	}

	@Test
	@TestInfo("LPD-109972")
	public void testGetScopeName() throws Exception {
		String descriptiveName = RandomTestUtil.randomString();

		_setUpDesignLibraryGroupDescriptiveName(descriptiveName);

		Assert.assertEquals(
			descriptiveName,
			LayoutPageTemplateEntryUtil.getScopeName(
				_designLibraryGroup, LocaleUtil.US));

		Assert.assertEquals(
			StringPool.BLANK,
			LayoutPageTemplateEntryUtil.getScopeName(null, LocaleUtil.US));
	}

	private LayoutPageTemplateEntry _mockLayoutPageTemplateEntry(long groupId) {
		LayoutPageTemplateEntry layoutPageTemplateEntry = Mockito.mock(
			LayoutPageTemplateEntry.class);

		Mockito.when(
			layoutPageTemplateEntry.getGroupId()
		).thenReturn(
			groupId
		);

		return layoutPageTemplateEntry;
	}

	private void _setUpDesignLibraryGroup(long designLibraryGroupId) {
		_groupLocalServiceUtilMockedStatic.when(
			() -> GroupLocalServiceUtil.fetchGroup(designLibraryGroupId)
		).thenReturn(
			_designLibraryGroup
		);

		_designLibraryUtilMockedStatic.when(
			() -> DesignLibraryUtil.isDesignLibraryScope(_designLibraryGroup)
		).thenReturn(
			true
		);
	}

	private void _setUpDesignLibraryGroupDescriptiveName(String descriptiveName)
		throws Exception {

		Mockito.when(
			_designLibraryGroup.getDescriptiveName(LocaleUtil.US)
		).thenReturn(
			descriptiveName
		);
	}

	private void _setUpDesignLibraryGroupExternalReferenceCode(
		String externalReferenceCode) {

		Mockito.when(
			_designLibraryGroup.getExternalReferenceCode()
		).thenReturn(
			externalReferenceCode
		);
	}

	private final Group _designLibraryGroup = Mockito.mock(Group.class);
	private final MockedStatic<DesignLibraryUtil>
		_designLibraryUtilMockedStatic = Mockito.mockStatic(
			DesignLibraryUtil.class);
	private final MockedStatic<GroupLocalServiceUtil>
		_groupLocalServiceUtilMockedStatic = Mockito.mockStatic(
			GroupLocalServiceUtil.class);

}