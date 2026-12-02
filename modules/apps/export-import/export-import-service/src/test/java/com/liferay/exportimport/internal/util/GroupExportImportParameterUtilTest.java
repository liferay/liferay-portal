/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.util;

import com.liferay.exportimport.kernel.lar.PortletDataContext;
import com.liferay.exportimport.kernel.lar.PortletDataHandlerKeys;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.staging.StagingGroupHelper;
import com.liferay.staging.StagingGroupHelperUtil;

import java.util.Collections;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Petteri Karttunen
 */
public class GroupExportImportParameterUtilTest {

	@ClassRule
	@Rule
	public static LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetCurrentGroupExternalReferenceCodeWhenBlank() {
		Assert.assertNull(
			GroupExportImportParameterUtil.getCurrentGroupExternalReferenceCode(
				GroupExportImportParameterUtil.getGroupExportParameterMap(
					StringPool.BLANK, Collections.emptyMap())));
	}

	@Test
	public void testGetCurrentGroupExternalReferenceCodeWhenSet() {
		String externalReferenceCode = RandomTestUtil.randomString();

		Assert.assertEquals(
			externalReferenceCode,
			GroupExportImportParameterUtil.getCurrentGroupExternalReferenceCode(
				GroupExportImportParameterUtil.getGroupExportParameterMap(
					externalReferenceCode, Collections.emptyMap())));
	}

	@Test
	public void testGetGroupExportParameterMapForcesPermissionsEnabled() {
		Assert.assertTrue(
			MapUtil.getBoolean(
				GroupExportImportParameterUtil.getGroupExportParameterMap(
					RandomTestUtil.randomString(),
					HashMapBuilder.put(
						PortletDataHandlerKeys.PERMISSIONS,
						new String[] {Boolean.FALSE.toString()}
					).build()),
				PortletDataHandlerKeys.PERMISSIONS));
	}

	@Test
	public void testGetGroupExportParameterMapRemovesGroupExternalReferenceCodes() {
		String externalReferenceCode = RandomTestUtil.randomString();

		Map<String, String[]> groupExportParameterMap =
			GroupExportImportParameterUtil.getGroupExportParameterMap(
				externalReferenceCode,
				HashMapBuilder.put(
					PortletDataHandlerKeys.GROUP_EXTERNAL_REFERENCE_CODES,
					new String[] {
						externalReferenceCode, RandomTestUtil.randomString()
					}
				).build());

		Assert.assertArrayEquals(
			new String[0],
			GroupExportImportParameterUtil.
				getSelectedGroupExternalReferenceCodes(
					groupExportParameterMap));
		Assert.assertEquals(
			externalReferenceCode,
			GroupExportImportParameterUtil.getCurrentGroupExternalReferenceCode(
				groupExportParameterMap));
		Assert.assertTrue(
			GroupExportImportParameterUtil.isGroupScoped(
				groupExportParameterMap));
	}

	@Test
	public void testGetGroupExportParameterMapWithCommentsAndRatings() {
		Map<String, String[]> groupExportParameterMap =
			GroupExportImportParameterUtil.getGroupExportParameterMap(
				RandomTestUtil.randomString(),
				HashMapBuilder.put(
					PortletDataHandlerKeys.COMMENTS,
					new String[] {Boolean.TRUE.toString()}
				).put(
					PortletDataHandlerKeys.RATINGS,
					new String[] {Boolean.TRUE.toString()}
				).build());

		Assert.assertTrue(
			MapUtil.getBoolean(
				groupExportParameterMap, PortletDataHandlerKeys.COMMENTS));
		Assert.assertTrue(
			MapUtil.getBoolean(
				groupExportParameterMap, PortletDataHandlerKeys.RATINGS));
	}

	@Test
	public void testGetGroupExportParameterMapWithDeletionsEnabled() {
		Map<String, String[]> groupExportParameterMap =
			GroupExportImportParameterUtil.getGroupExportParameterMap(
				RandomTestUtil.randomString(),
				HashMapBuilder.put(
					PortletDataHandlerKeys.DELETIONS,
					new String[] {Boolean.TRUE.toString()}
				).put(
					PortletDataHandlerKeys.LAYOUT_SET_PRIVATE_LAYOUT,
					new String[] {Boolean.TRUE.toString()}
				).put(
					PortletDataHandlerKeys.LAYOUT_SET_PROTOTYPE_SETTINGS,
					new String[] {Boolean.TRUE.toString()}
				).build());

		Assert.assertFalse(
			MapUtil.getBoolean(
				groupExportParameterMap, PortletDataHandlerKeys.DELETIONS));
		Assert.assertFalse(
			MapUtil.getBoolean(
				groupExportParameterMap,
				PortletDataHandlerKeys.LAYOUT_SET_PRIVATE_LAYOUT));
		Assert.assertFalse(
			MapUtil.getBoolean(
				groupExportParameterMap,
				PortletDataHandlerKeys.LAYOUT_SET_PROTOTYPE_SETTINGS));
	}

	@Test
	public void testGetGroupExportParameterMapWithDisabledPortletData() {
		Map<String, String[]> groupExportParameterMap =
			GroupExportImportParameterUtil.getGroupExportParameterMap(
				RandomTestUtil.randomString(),
				HashMapBuilder.put(
					PortletDataHandlerKeys.PORTLET_DATA,
					new String[] {Boolean.FALSE.toString()}
				).put(
					PortletDataHandlerKeys.PORTLET_DATA_ALL,
					new String[] {Boolean.FALSE.toString()}
				).put(
					PortletDataHandlerKeys.PORTLET_DATA_CONTROL_DEFAULT,
					new String[] {Boolean.FALSE.toString()}
				).build());

		Assert.assertTrue(
			MapUtil.getBoolean(
				groupExportParameterMap,
				PortletDataHandlerKeys.LAYOUT_SET_SETTINGS));
		Assert.assertTrue(
			MapUtil.getBoolean(
				groupExportParameterMap, PortletDataHandlerKeys.PORTLET_DATA));
		Assert.assertTrue(
			MapUtil.getBoolean(
				groupExportParameterMap,
				PortletDataHandlerKeys.PORTLET_DATA_ALL));
		Assert.assertTrue(
			MapUtil.getBoolean(
				groupExportParameterMap,
				PortletDataHandlerKeys.PORTLET_DATA_CONTROL_DEFAULT));
	}

	@Test
	public void testGetGroupImportParameterMapForcesPermissionsEnabled() {
		Assert.assertTrue(
			MapUtil.getBoolean(
				GroupExportImportParameterUtil.getGroupImportParameterMap(
					RandomTestUtil.randomString(),
					HashMapBuilder.put(
						PortletDataHandlerKeys.PERMISSIONS,
						new String[] {Boolean.FALSE.toString()}
					).build()),
				PortletDataHandlerKeys.PERMISSIONS));
	}

	@Test
	public void testGetGroupImportParameterMapWithCopyAsNewDataStrategy() {
		Map<String, String[]> groupImportParameterMap =
			GroupExportImportParameterUtil.getGroupImportParameterMap(
				RandomTestUtil.randomString(),
				HashMapBuilder.put(
					PortletDataHandlerKeys.DATA_STRATEGY,
					new String[] {
						PortletDataHandlerKeys.DATA_STRATEGY_COPY_AS_NEW
					}
				).put(
					PortletDataHandlerKeys.LAYOUTS_IMPORT_MODE,
					new String[] {
						PortletDataHandlerKeys.LAYOUTS_IMPORT_MODE_ADD_AS_NEW
					}
				).build());

		Assert.assertEquals(
			PortletDataHandlerKeys.DATA_STRATEGY_MIRROR,
			MapUtil.getString(
				groupImportParameterMap, PortletDataHandlerKeys.DATA_STRATEGY));
		Assert.assertEquals(
			PortletDataHandlerKeys.LAYOUTS_IMPORT_MODE_MERGE_BY_LAYOUT_UUID,
			MapUtil.getString(
				groupImportParameterMap,
				PortletDataHandlerKeys.LAYOUTS_IMPORT_MODE));
	}

	@Test
	public void testGetGroupImportParameterMapWithDeleteFlagsEnabled() {
		Map<String, String[]> groupImportParameterMap =
			GroupExportImportParameterUtil.getGroupImportParameterMap(
				RandomTestUtil.randomString(),
				HashMapBuilder.put(
					PortletDataHandlerKeys.DELETE_MISSING_LAYOUTS,
					new String[] {Boolean.TRUE.toString()}
				).put(
					PortletDataHandlerKeys.DELETE_PORTLET_DATA,
					new String[] {Boolean.TRUE.toString()}
				).build());

		Assert.assertFalse(
			MapUtil.getBoolean(
				groupImportParameterMap,
				PortletDataHandlerKeys.DELETE_MISSING_LAYOUTS));
		Assert.assertFalse(
			MapUtil.getBoolean(
				groupImportParameterMap,
				PortletDataHandlerKeys.DELETE_PORTLET_DATA));
	}

	@Test
	@TestInfo("LPD-109895")
	public void testGetPhasesCountWhenGroupExportImportIsDisabled() {
		Assert.assertEquals(
			1,
			_getPhasesCount(
				false,
				HashMapBuilder.put(
					PortletDataHandlerKeys.GROUP_EXTERNAL_REFERENCE_CODES,
					new String[] {RandomTestUtil.randomString()}
				).build()));
	}

	@Test
	@TestInfo("LPD-111134")
	public void testGetPhasesCountWhenGroupIsNotTheInstanceGroup() {
		Assert.assertEquals(
			1,
			_getPhasesCount(
				false, true,
				HashMapBuilder.put(
					PortletDataHandlerKeys.GROUP_EXTERNAL_REFERENCE_CODES,
					new String[] {RandomTestUtil.randomString()}
				).build()));
	}

	@Test
	@TestInfo("LPD-109895")
	public void testGetPhasesCountWhenGroupScoped() {
		Assert.assertEquals(
			1,
			_getPhasesCount(
				true,
				GroupExportImportParameterUtil.getGroupExportParameterMap(
					RandomTestUtil.randomString(),
					HashMapBuilder.put(
						PortletDataHandlerKeys.GROUP_EXTERNAL_REFERENCE_CODES,
						new String[] {RandomTestUtil.randomString()}
					).build())));
	}

	@Test
	@TestInfo("LPD-109895")
	public void testGetPhasesCountWhenParameterMapIsNull() {
		Assert.assertEquals(1, _getPhasesCount(true, null));
	}

	@Test
	@TestInfo("LPD-109895")
	public void testGetPhasesCountWithSelectedGroups() {
		Assert.assertEquals(
			3,
			_getPhasesCount(
				true,
				HashMapBuilder.put(
					PortletDataHandlerKeys.GROUP_EXTERNAL_REFERENCE_CODES,
					new String[] {
						RandomTestUtil.randomString(),
						RandomTestUtil.randomString()
					}
				).build()));
	}

	@Test
	@TestInfo("LPD-109895")
	public void testGetPhasesCountWithoutSelectedGroups() {
		Assert.assertEquals(1, _getPhasesCount(true, Collections.emptyMap()));
	}

	@Test
	public void testGetSelectedGroupExternalReferenceCodesWhenMissing() {
		Assert.assertArrayEquals(
			new String[0],
			GroupExportImportParameterUtil.
				getSelectedGroupExternalReferenceCodes(Collections.emptyMap()));
	}

	@Test
	public void testGetSelectedGroupExternalReferenceCodesWhenSet() {
		String[] externalReferenceCodes = {
			RandomTestUtil.randomString(), RandomTestUtil.randomString()
		};

		Assert.assertArrayEquals(
			externalReferenceCodes,
			GroupExportImportParameterUtil.
				getSelectedGroupExternalReferenceCodes(
					HashMapBuilder.put(
						PortletDataHandlerKeys.GROUP_EXTERNAL_REFERENCE_CODES,
						externalReferenceCodes
					).build()));
	}

	@Test
	public void testIsGroupExportImportEnabled() {
		Assert.assertFalse(_isGroupExportImportEnabled(false, "LPD-57655"));
		Assert.assertFalse(_isGroupExportImportEnabled(true));
		Assert.assertTrue(_isGroupExportImportEnabled(true, "LPD-57655"));
	}

	@Test
	public void testIsGroupScopedWithCurrentGroupExternalReferenceCode() {
		PortletDataContext portletDataContext = Mockito.mock(
			PortletDataContext.class);

		Mockito.when(
			portletDataContext.getParameterMap()
		).thenReturn(
			GroupExportImportParameterUtil.getGroupExportParameterMap(
				RandomTestUtil.randomString(), Collections.emptyMap())
		);

		Assert.assertTrue(
			GroupExportImportParameterUtil.isGroupScoped(portletDataContext));
	}

	@Test
	public void testIsGroupScopedWithoutCurrentGroupExternalReferenceCode() {
		Assert.assertFalse(
			GroupExportImportParameterUtil.isGroupScoped(
				HashMapBuilder.put(
					PortletDataHandlerKeys.GROUP_EXTERNAL_REFERENCE_CODES,
					new String[] {RandomTestUtil.randomString()}
				).build()));
	}

	private int _getPhasesCount(
		boolean companyGroup, boolean groupExportImportEnabled,
		Map<String, String[]> parameterMap) {

		long companyId = RandomTestUtil.randomLong();
		long groupId = RandomTestUtil.randomLong();
		StagingGroupHelper stagingGroupHelper = Mockito.mock(
			StagingGroupHelper.class);

		Mockito.when(
			stagingGroupHelper.isCompanyGroup(companyId, groupId)
		).thenReturn(
			companyGroup
		);

		try (MockedStatic<FeatureFlagManagerUtil>
				featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
					FeatureFlagManagerUtil.class);
			MockedStatic<StagingGroupHelperUtil>
				stagingGroupHelperUtilMockedStatic = Mockito.mockStatic(
					StagingGroupHelperUtil.class)) {

			featureFlagManagerUtilMockedStatic.when(
				() -> FeatureFlagManagerUtil.isEnabled(companyId, "LPD-57655")
			).thenReturn(
				groupExportImportEnabled
			);

			stagingGroupHelperUtilMockedStatic.when(
				StagingGroupHelperUtil::getStagingGroupHelper
			).thenReturn(
				stagingGroupHelper
			);

			return GroupExportImportParameterUtil.getPhasesCount(
				companyId, groupId, parameterMap);
		}
	}

	private int _getPhasesCount(
		boolean groupExportImportEnabled, Map<String, String[]> parameterMap) {

		return _getPhasesCount(true, groupExportImportEnabled, parameterMap);
	}

	private boolean _isGroupExportImportEnabled(
		boolean companyGroup, String... featureFlagKeys) {

		long companyId = RandomTestUtil.randomLong();
		long groupId = RandomTestUtil.randomLong();
		StagingGroupHelper stagingGroupHelper = Mockito.mock(
			StagingGroupHelper.class);

		Mockito.when(
			stagingGroupHelper.isCompanyGroup(companyId, groupId)
		).thenReturn(
			companyGroup
		);

		try (MockedStatic<FeatureFlagManagerUtil>
				featureFlagManagerUtilMockedStatic = Mockito.mockStatic(
					FeatureFlagManagerUtil.class);
			MockedStatic<StagingGroupHelperUtil>
				stagingGroupHelperUtilMockedStatic = Mockito.mockStatic(
					StagingGroupHelperUtil.class)) {

			for (String featureFlagKey : featureFlagKeys) {
				featureFlagManagerUtilMockedStatic.when(
					() -> FeatureFlagManagerUtil.isEnabled(
						companyId, featureFlagKey)
				).thenReturn(
					true
				);
			}

			stagingGroupHelperUtilMockedStatic.when(
				StagingGroupHelperUtil::getStagingGroupHelper
			).thenReturn(
				stagingGroupHelper
			);

			return GroupExportImportParameterUtil.isGroupExportImportEnabled(
				companyId, groupId);
		}
	}

}