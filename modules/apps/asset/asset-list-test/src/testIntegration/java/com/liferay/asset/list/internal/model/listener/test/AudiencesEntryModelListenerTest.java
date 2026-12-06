/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.service.AssetListEntryAssetEntryRelLocalService;
import com.liferay.asset.list.service.AssetListEntryAudienceEntryRelLocalService;
import com.liferay.asset.list.test.util.AssetListTestUtil;
import com.liferay.asset.test.util.AssetTestUtil;
import com.liferay.asset.test.util.asset.renderer.factory.TestAssetRendererFactory;
import com.liferay.audiences.model.AudiencesEntry;
import com.liferay.audiences.service.AudiencesEntryLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Víctor Galán
 */
@RunWith(Arquillian.class)
public class AudiencesEntryModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testOnAfterUpdate() throws Exception {
		Group group = GroupTestUtil.addGroup();

		AssetListEntry assetListEntry = AssetListTestUtil.addAssetListEntry(
			group.getGroupId());

		AudiencesEntry audiencesEntry =
			_audiencesEntryLocalService.addAudiencesEntry(
				null, TestPropsValues.getUserId(), StringPool.BLANK,
				RandomTestUtil.randomString(), null);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				group.getGroupId(), TestPropsValues.getUserId());

		_assetListEntryAudienceEntryRelLocalService.
			addAssetListEntryAudienceEntryRel(
				TestPropsValues.getUserId(), group.getGroupId(),
				assetListEntry.getAssetListEntryId(),
				audiencesEntry.getExternalReferenceCode(), StringPool.BLANK,
				serviceContext);

		AssetEntry assetEntry = AssetTestUtil.addAssetEntry(
			group.getGroupId(), null, TestAssetRendererFactory.class.getName());

		_assetListEntryAssetEntryRelLocalService.addAssetListEntryAssetEntryRel(
			assetListEntry.getAssetListEntryId(), assetEntry.getEntryId(),
			audiencesEntry.getExternalReferenceCode(), 0, serviceContext);

		String originalExternalReferenceCode =
			audiencesEntry.getExternalReferenceCode();

		audiencesEntry = _audiencesEntryLocalService.updateAudiencesEntry(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			audiencesEntry.getAudiencesEntryId(), audiencesEntry.getJSON(),
			audiencesEntry.getName(), null);

		Assert.assertEquals(
			0,
			_assetListEntryAssetEntryRelLocalService.
				getAssetListEntryAssetEntryRelsCount(
					assetListEntry.getAssetListEntryId(),
					originalExternalReferenceCode, 0));
		Assert.assertNull(
			_assetListEntryAudienceEntryRelLocalService.
				fetchAssetListEntryAudienceEntryRel(
					assetListEntry.getAssetListEntryId(),
					originalExternalReferenceCode));

		Assert.assertEquals(
			1,
			_assetListEntryAssetEntryRelLocalService.
				getAssetListEntryAssetEntryRelsCount(
					assetListEntry.getAssetListEntryId(),
					audiencesEntry.getExternalReferenceCode(), 0));
		Assert.assertNotNull(
			_assetListEntryAudienceEntryRelLocalService.
				fetchAssetListEntryAudienceEntryRel(
					assetListEntry.getAssetListEntryId(),
					audiencesEntry.getExternalReferenceCode()));
	}

	@Inject
	private AssetListEntryAssetEntryRelLocalService
		_assetListEntryAssetEntryRelLocalService;

	@Inject
	private AssetListEntryAudienceEntryRelLocalService
		_assetListEntryAudienceEntryRelLocalService;

	@Inject
	private AudiencesEntryLocalService _audiencesEntryLocalService;

}