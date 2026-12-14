/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.fragment.internal.exportimport.data.handler.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.test.util.exportimport.data.handler.BaseSiteBatchEnginePortletDataHandlerTestCase;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.headless.admin.fragment.dto.v1_0.FragmentSet;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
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
public class FragmentSetSiteBatchEnginePortletDataHandlerTest
	extends BaseSiteBatchEnginePortletDataHandlerTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Override
	@Test
	@TestInfo("LPD-110851")
	public void testExportImportData() throws Exception {
		String externalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());
		Group group = getGroup();

		addEntry(externalReferenceCode, group.getGroupId());

		super.testExportImportData();

		FragmentCollection fragmentCollection = _getFragmentCollection(
			externalReferenceCode, group.getGroupId());

		Group targetGroup = getTargetGroup();

		FragmentCollection targetFragmentCollection = _getFragmentCollection(
			externalReferenceCode, targetGroup.getGroupId());

		Assert.assertEquals(
			fragmentCollection.getFragmentCollectionKey(),
			targetFragmentCollection.getFragmentCollectionKey());
		Assert.assertEquals(
			fragmentCollection.getName(), targetFragmentCollection.getName());
	}

	@Override
	protected void addEntry(String externalReferenceCode, long groupId)
		throws Exception {

		_fragmentCollectionLocalService.addFragmentCollection(
			externalReferenceCode, TestPropsValues.getUserId(), groupId,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), false,
			ServiceContextTestUtil.getServiceContext(
				groupId, TestPropsValues.getUserId()));
	}

	@Override
	protected void deleteEntry(String externalReferenceCode, long groupId)
		throws Exception {

		_fragmentCollectionLocalService.deleteFragmentCollection(
			_getFragmentCollection(externalReferenceCode, groupId));
	}

	@Override
	protected long getCreatorUserId(String externalReferenceCode, long groupId)
		throws Exception {

		FragmentCollection fragmentCollection = _getFragmentCollection(
			externalReferenceCode, groupId);

		return fragmentCollection.getUserId();
	}

	@Override
	protected String getEntityClassName() {
		return FragmentSet.class.getName();
	}

	@Override
	protected long getPrimaryKey(String externalReferenceCode, long groupId)
		throws Exception {

		FragmentCollection fragmentCollection = _getFragmentCollection(
			externalReferenceCode, groupId);

		return fragmentCollection.getFragmentCollectionId();
	}

	@Override
	protected boolean hasEntry(String externalReferenceCode, long groupId) {
		FragmentCollection fragmentCollection =
			_fragmentCollectionLocalService.
				fetchFragmentCollectionByExternalReferenceCode(
					externalReferenceCode, groupId);

		if (fragmentCollection == null) {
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

		FragmentCollection fragmentCollection = _getFragmentCollection(
			externalReferenceCode, groupId);

		fragmentCollection.setUserId(userId);

		_fragmentCollectionLocalService.updateFragmentCollection(
			fragmentCollection);
	}

	@Override
	protected void updateEntry(String externalReferenceCode, long groupId)
		throws Exception {

		FragmentCollection fragmentCollection = _getFragmentCollection(
			externalReferenceCode, groupId);

		_fragmentCollectionLocalService.updateFragmentCollection(
			fragmentCollection.getFragmentCollectionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString());
	}

	@Override
	protected void updateModifiedDate(
			String externalReferenceCode, long groupId, Date modifiedDate)
		throws Exception {

		FragmentCollection fragmentCollection = _getFragmentCollection(
			externalReferenceCode, groupId);

		fragmentCollection.setModifiedDate(modifiedDate);

		_fragmentCollectionLocalService.updateFragmentCollection(
			fragmentCollection);
	}

	private FragmentCollection _getFragmentCollection(
			String externalReferenceCode, long groupId)
		throws Exception {

		return _fragmentCollectionLocalService.
			getFragmentCollectionByExternalReferenceCode(
				externalReferenceCode, groupId);
	}

	@Inject
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

}