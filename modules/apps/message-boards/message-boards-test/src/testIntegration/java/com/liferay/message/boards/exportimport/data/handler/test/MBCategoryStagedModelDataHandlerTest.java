/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.message.boards.exportimport.data.handler.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.test.util.lar.BaseStagedModelDataHandlerTestCase;
import com.liferay.message.boards.constants.MBCategoryConstants;
import com.liferay.message.boards.model.MBCategory;
import com.liferay.message.boards.model.MBMailingList;
import com.liferay.message.boards.service.MBCategoryLocalService;
import com.liferay.message.boards.service.MBMailingListLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.StagedModel;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Daniel Kocsis
 */
@RunWith(Arquillian.class)
public class MBCategoryStagedModelDataHandlerTest
	extends BaseStagedModelDataHandlerTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo("LPD-124525")
	public void testImportStagedModelWithMailingList() throws Exception {
		MBCategory category = _mbCategoryLocalService.addCategory(
			null, TestPropsValues.getUserId(),
			MBCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(
				stagingGroup.getGroupId(), TestPropsValues.getUserId()));

		exportImportStagedModel(category);

		MBCategory importedCategory = (MBCategory)getStagedModel(
			category.getUuid(), liveGroup);

		MBMailingList mailingList =
			_mbMailingListLocalService.fetchCategoryMailingList(
				liveGroup.getGroupId(), importedCategory.getCategoryId());

		mailingList = _mbMailingListLocalService.updateMailingList(
			mailingList.getMailingListId(), "list@liferay.com", "pop3",
			"pop.liferay.com", 110, false, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), 5, "list@liferay.com", false, null,
			0, false, null, null, false, false,
			ServiceContextTestUtil.getServiceContext(
				liveGroup.getGroupId(), TestPropsValues.getUserId()));

		category.setName(RandomTestUtil.randomString());

		category = _mbCategoryLocalService.updateMBCategory(category);

		exportImportStagedModel(category);

		importedCategory = (MBCategory)getStagedModel(
			category.getUuid(), liveGroup);

		Assert.assertEquals(category.getName(), importedCategory.getName());

		MBMailingList importedMailingList =
			_mbMailingListLocalService.fetchCategoryMailingList(
				liveGroup.getGroupId(), importedCategory.getCategoryId());

		Assert.assertEquals(
			mailingList.getModelAttributes(),
			importedMailingList.getModelAttributes());
	}

	@Override
	protected Map<String, List<StagedModel>> addDependentStagedModelsMap(
			Group group)
		throws Exception {

		Map<String, List<StagedModel>> dependentStagedModelsMap =
			new HashMap<>();

		MBCategory category = _mbCategoryLocalService.addCategory(
			null, TestPropsValues.getUserId(),
			MBCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(
				group.getGroupId(), TestPropsValues.getUserId()));

		addDependentStagedModel(
			dependentStagedModelsMap, MBCategory.class, category);

		return dependentStagedModelsMap;
	}

	@Override
	protected StagedModel addStagedModel(
			Group group,
			Map<String, List<StagedModel>> dependentStagedModelsMap)
		throws Exception {

		List<StagedModel> dependentStagedModels = dependentStagedModelsMap.get(
			MBCategory.class.getSimpleName());

		MBCategory category = (MBCategory)dependentStagedModels.get(0);

		return _mbCategoryLocalService.addCategory(
			null, TestPropsValues.getUserId(), category.getCategoryId(),
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(
				group.getGroupId(), TestPropsValues.getUserId()));
	}

	@Override
	protected StagedModel getStagedModel(String uuid, Group group)
		throws PortalException {

		return _mbCategoryLocalService.getMBCategoryByUuidAndGroupId(
			uuid, group.getGroupId());
	}

	@Override
	protected Class<? extends StagedModel> getStagedModelClass() {
		return MBCategory.class;
	}

	@Override
	protected void validateImport(
			Map<String, List<StagedModel>> dependentStagedModelsMap,
			Group group)
		throws Exception {

		List<StagedModel> dependentStagedModels = dependentStagedModelsMap.get(
			MBCategory.class.getSimpleName());

		MBCategory category = (MBCategory)dependentStagedModels.get(0);

		_mbCategoryLocalService.getMBCategoryByUuidAndGroupId(
			category.getUuid(), group.getGroupId());

		Assert.assertEquals(
			dependentStagedModels.toString(), 1, dependentStagedModels.size());
	}

	@Override
	protected void validateImportedStagedModel(
			StagedModel stagedModel, StagedModel importedStagedModel)
		throws Exception {

		super.validateImportedStagedModel(stagedModel, importedStagedModel);

		MBCategory category = (MBCategory)stagedModel;
		MBCategory importedCategory = (MBCategory)importedStagedModel;

		Assert.assertEquals(category.getName(), importedCategory.getName());
		Assert.assertEquals(
			category.getDescription(), importedCategory.getDescription());
		Assert.assertEquals(
			category.getDisplayStyle(), importedCategory.getDisplayStyle());
		Assert.assertEquals(
			category.getThreadCount(), importedCategory.getThreadCount());
		Assert.assertEquals(
			category.getMessageCount(), importedCategory.getMessageCount());
	}

	@Inject
	private MBCategoryLocalService _mbCategoryLocalService;

	@Inject
	private MBMailingListLocalService _mbMailingListLocalService;

}