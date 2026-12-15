/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.fragment.internal.exportimport.data.handler.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryLocalService;
import com.liferay.exportimport.test.util.exportimport.data.handler.BaseSiteBatchEnginePortletDataHandlerTestCase;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.headless.admin.fragment.dto.v1_0.ResourceFile;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Date;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Rubén Pulido
 */
@RunWith(Arquillian.class)
public class ResourceFileSiteBatchEnginePortletDataHandlerTest
	extends BaseSiteBatchEnginePortletDataHandlerTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Override
	@Test
	@TestInfo("LPD-122240")
	public void testExportImportData() throws Exception {
		String externalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());

		Group group = getGroup();

		FragmentCollection fragmentCollection = _addFragmentCollection(
			group.getGroupId(), true);

		_addFileEntry(externalReferenceCode, fragmentCollection);

		super.testExportImportData();

		Group targetGroup = getTargetGroup();

		Assert.assertNull(
			_fragmentCollectionLocalService.
				fetchFragmentCollectionByExternalReferenceCode(
					fragmentCollection.getExternalReferenceCode(),
					targetGroup.getGroupId()));
		Assert.assertFalse(
			hasEntry(externalReferenceCode, targetGroup.getGroupId()));
	}

	@Override
	protected void addEntry(String externalReferenceCode, long groupId)
		throws Exception {

		_addFileEntry(
			externalReferenceCode, _addFragmentCollection(groupId, false));
	}

	@Override
	protected void deleteEntry(String externalReferenceCode, long groupId)
		throws Exception {

		DLFileEntry dlFileEntry = _getDLFileEntry(
			externalReferenceCode, groupId);

		_dlAppLocalService.deleteFileEntry(dlFileEntry.getFileEntryId());
	}

	@Override
	protected long getCreatorUserId(String externalReferenceCode, long groupId)
		throws Exception {

		DLFileEntry dlFileEntry = _getDLFileEntry(
			externalReferenceCode, groupId);

		return dlFileEntry.getUserId();
	}

	@Override
	protected String getEntityClassName() {
		return ResourceFile.class.getName();
	}

	@Override
	protected long getPrimaryKey(String externalReferenceCode, long groupId)
		throws Exception {

		DLFileEntry dlFileEntry = _getDLFileEntry(
			externalReferenceCode, groupId);

		return dlFileEntry.getFileEntryId();
	}

	@Override
	protected boolean hasEntry(String externalReferenceCode, long groupId) {
		DLFileEntry dlFileEntry =
			_dlFileEntryLocalService.fetchDLFileEntryByExternalReferenceCode(
				externalReferenceCode, groupId);

		if (dlFileEntry == null) {
			return false;
		}

		return true;
	}

	@Override
	protected boolean supportsComments() {
		return false;
	}

	@Override
	protected boolean supportsEmptyEntries() {
		return false;
	}

	@Override
	protected boolean supportsPermissions() {
		return false;
	}

	@Override
	protected void updateCreatorUserId(
			String externalReferenceCode, long groupId, long userId)
		throws Exception {

		DLFileEntry dlFileEntry = _getDLFileEntry(
			externalReferenceCode, groupId);

		dlFileEntry.setUserId(userId);

		_dlFileEntryLocalService.updateDLFileEntry(dlFileEntry);
	}

	@Override
	protected void updateEntry(String externalReferenceCode, long groupId)
		throws Exception {

		DLFileEntry dlFileEntry = _getDLFileEntry(
			externalReferenceCode, groupId);

		dlFileEntry.setDescription(RandomTestUtil.randomString());

		_dlFileEntryLocalService.updateDLFileEntry(dlFileEntry);
	}

	@Override
	protected void updateModifiedDate(
			String externalReferenceCode, long groupId, Date modifiedDate)
		throws Exception {

		DLFileEntry dlFileEntry = _getDLFileEntry(
			externalReferenceCode, groupId);

		dlFileEntry.setModifiedDate(modifiedDate);

		_dlFileEntryLocalService.updateDLFileEntry(dlFileEntry);
	}

	private void _addFileEntry(
			String externalReferenceCode, FragmentCollection fragmentCollection)
		throws Exception {

		Folder folder = _dlAppLocalService.getFolder(
			fragmentCollection.getResourcesFolderId(true));
		String fileName = RandomTestUtil.randomString() + ".png";

		_dlAppLocalService.addFileEntry(
			externalReferenceCode, TestPropsValues.getUserId(),
			folder.getRepositoryId(), folder.getFolderId(), fileName,
			ContentTypes.IMAGE_PNG, fileName, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, RandomTestUtil.randomBytes(),
			null, null, null,
			ServiceContextTestUtil.getServiceContext(
				fragmentCollection.getGroupId(), TestPropsValues.getUserId()));
	}

	private FragmentCollection _addFragmentCollection(
			long groupId, boolean marketplace)
		throws Exception {

		return _fragmentCollectionLocalService.addFragmentCollection(
			null, TestPropsValues.getUserId(), groupId,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), marketplace,
			ServiceContextTestUtil.getServiceContext(
				groupId, TestPropsValues.getUserId()));
	}

	private DLFileEntry _getDLFileEntry(
			String externalReferenceCode, long groupId)
		throws Exception {

		return _dlFileEntryLocalService.getFileEntryByExternalReferenceCode(
			externalReferenceCode, groupId);
	}

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DLFileEntryLocalService _dlFileEntryLocalService;

	@Inject
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

}