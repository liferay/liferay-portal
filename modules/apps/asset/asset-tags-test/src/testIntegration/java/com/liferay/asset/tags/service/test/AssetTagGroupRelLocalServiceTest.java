/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.tags.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.exception.AssetTagGroupRelGroupIdException;
import com.liferay.asset.kernel.model.AssetTag;
import com.liferay.asset.kernel.model.AssetTagGroupRel;
import com.liferay.asset.kernel.service.AssetTagGroupRelLocalService;
import com.liferay.asset.kernel.service.AssetTagLocalService;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.util.AssetTagGroupRelTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Gislayne Vitorino
 */
@RunWith(Arquillian.class)
public class AssetTagGroupRelLocalServiceTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_assetTag = _addAssetTag();
	}

	@Test
	public void testDeleteAssetTagGroupRelsByAssetTagIdAndDepotEntryType()
		throws Exception {

		Group projectGroup = GroupTestUtil.addGroup();

		_assetTagGroupRelLocalService.setAssetTagGroupRels(
			_assetTag.getTagId(), new long[] {projectGroup.getGroupId()},
			DepotConstants.TYPE_PROJECT);

		Group spaceGroup = GroupTestUtil.addGroup();

		_assetTagGroupRelLocalService.setAssetTagGroupRels(
			_assetTag.getTagId(), new long[] {spaceGroup.getGroupId()},
			DepotConstants.TYPE_SPACE);

		_assertAssetTagGroupRelByTagId(
			_assetTag, DepotConstants.TYPE_PROJECT, projectGroup);

		_assetTagGroupRelLocalService.
			deleteAssetTagGroupRelsByTagIdAndDepotEntryType(
				_assetTag.getTagId(), DepotConstants.TYPE_PROJECT);

		List<AssetTagGroupRel> projectAssetTagGroupRels =
			_assetTagGroupRelLocalService.
				getAssetTagGroupRelsByTagIdAndDepotEntryType(
					_assetTag.getTagId(), DepotConstants.TYPE_PROJECT);

		Assert.assertTrue(
			projectAssetTagGroupRels.toString(),
			projectAssetTagGroupRels.isEmpty());

		_assertAssetTagGroupRelByTagId(
			_assetTag, DepotConstants.TYPE_SPACE, spaceGroup);
	}

	@Test
	public void testGetAssetTagGroupRelsByGroupId() throws Exception {
		AssetTag assetTag1 = _addAssetTag();
		AssetTag assetTag2 = _addAssetTag();

		Group group = GroupTestUtil.addGroup();

		_assetTagGroupRelLocalService.addAssetTagGroupRel(
			group.getGroupId(), assetTag1.getTagId(),
			DepotConstants.TYPE_PROJECT);
		_assetTagGroupRelLocalService.addAssetTagGroupRel(
			group.getGroupId(), assetTag2.getTagId(),
			DepotConstants.TYPE_SPACE);

		List<AssetTagGroupRel> assetTagGroupRels =
			AssetTagGroupRelTestUtil.getAssetTagGroupRelsByGroupId(
				group.getGroupId());

		Assert.assertEquals(
			assetTagGroupRels.toString(), 2, assetTagGroupRels.size());

		_assertAssetTagGroupRelByGroupId(
			assetTag1, DepotConstants.TYPE_PROJECT, group);
		_assertAssetTagGroupRelByGroupId(
			assetTag2, DepotConstants.TYPE_SPACE, group);

		_groupLocalService.deleteGroup(group);

		assetTagGroupRels =
			AssetTagGroupRelTestUtil.getAssetTagGroupRelsByGroupId(
				group.getGroupId());

		Assert.assertTrue(assetTagGroupRels.isEmpty());
	}

	@Test
	public void testSetAssetTagGroupRels() throws Exception {
		AssertUtils.assertFailure(
			AssetTagGroupRelGroupIdException.class, null,
			() -> _assetTagGroupRelLocalService.setAssetTagGroupRels(
				_assetTag.getTagId(), new long[0], DepotConstants.TYPE_SPACE));

		Group group1 = GroupTestUtil.addGroup();

		_assetTagGroupRelLocalService.setAssetTagGroupRels(
			_assetTag.getTagId(), new long[] {group1.getGroupId()},
			DepotConstants.TYPE_SPACE);

		List<AssetTagGroupRel> assetTagGroupRels =
			_assetTagGroupRelLocalService.
				getAssetTagGroupRelsByTagIdAndDepotEntryType(
					_assetTag.getTagId(), DepotConstants.TYPE_SPACE);

		_assertAssetTagGroupRel(
			assetTagGroupRels.get(0), _assetTag.getTagId(),
			group1.getGroupId());

		Assert.assertEquals(
			assetTagGroupRels.toString(), 1, assetTagGroupRels.size());

		Group group2 = GroupTestUtil.addGroup();

		_assetTagGroupRelLocalService.setAssetTagGroupRels(
			_assetTag.getTagId(), new long[] {group2.getGroupId()},
			DepotConstants.TYPE_SPACE);

		assetTagGroupRels =
			_assetTagGroupRelLocalService.
				getAssetTagGroupRelsByTagIdAndDepotEntryType(
					_assetTag.getTagId(), DepotConstants.TYPE_SPACE);

		_assertAssetTagGroupRel(
			assetTagGroupRels.get(0), _assetTag.getTagId(),
			group2.getGroupId());

		Assert.assertEquals(
			assetTagGroupRels.toString(), 1, assetTagGroupRels.size());

		Group projectGroup = GroupTestUtil.addGroup();

		_assetTagGroupRelLocalService.setAssetTagGroupRels(
			_assetTag.getTagId(), new long[] {projectGroup.getGroupId()},
			DepotConstants.TYPE_PROJECT);

		_assertAssetTagGroupRelByTagId(
			_assetTag, DepotConstants.TYPE_PROJECT, projectGroup);

		_assertAssetTagGroupRelByTagId(
			_assetTag, DepotConstants.TYPE_SPACE, group2);
	}

	private AssetTag _addAssetTag() throws Exception {
		return _assetTagLocalService.addTag(
			null, TestPropsValues.getUserId(),
			GroupConstants.DEFAULT_PARENT_GROUP_ID,
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext());
	}

	private void _assertAssetTagGroupRel(
			AssetTagGroupRel assetTagGroupRel, long expectedAssetTagId,
			long expectedGroupId)
		throws Exception {

		Assert.assertEquals(expectedAssetTagId, assetTagGroupRel.getTagId());
		Assert.assertEquals(expectedGroupId, assetTagGroupRel.getGroupId());
	}

	private void _assertAssetTagGroupRelByGroupId(
			AssetTag assetTag, int depotEntryType, Group group)
		throws Exception {

		List<AssetTagGroupRel> assetTagGroupRels =
			_assetTagGroupRelLocalService.
				getAssetTagGroupRelsByGroupIdAndDepotEntryType(
					group.getGroupId(), depotEntryType);

		_assertAssetTagGroupRel(
			assetTagGroupRels.get(0), assetTag.getTagId(), group.getGroupId());

		Assert.assertEquals(
			assetTagGroupRels.toString(), 1, assetTagGroupRels.size());
	}

	private void _assertAssetTagGroupRelByTagId(
			AssetTag assetTag, int depotEntryType, Group group)
		throws Exception {

		List<AssetTagGroupRel> assetTagGroupRels =
			_assetTagGroupRelLocalService.
				getAssetTagGroupRelsByTagIdAndDepotEntryType(
					assetTag.getTagId(), depotEntryType);

		_assertAssetTagGroupRel(
			assetTagGroupRels.get(0), assetTag.getTagId(), group.getGroupId());

		Assert.assertEquals(
			assetTagGroupRels.toString(), 1, assetTagGroupRels.size());
	}

	private AssetTag _assetTag;

	@Inject
	private AssetTagGroupRelLocalService _assetTagGroupRelLocalService;

	@Inject
	private AssetTagLocalService _assetTagLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

}