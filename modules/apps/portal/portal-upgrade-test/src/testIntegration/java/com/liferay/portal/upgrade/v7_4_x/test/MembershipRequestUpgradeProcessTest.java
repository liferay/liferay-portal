/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.v7_4_x.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.cache.CacheRegistryUtil;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.dao.db.IndexMetadata;
import com.liferay.portal.kernel.dao.jdbc.DataAccess;
import com.liferay.portal.kernel.model.MembershipRequest;
import com.liferay.portal.kernel.model.MembershipRequestConstants;
import com.liferay.portal.kernel.service.MembershipRequestLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.v7_4_x.MembershipRequestUpgradeProcess;

import java.sql.Connection;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lianne Louie
 */
@RunWith(Arquillian.class)
public class MembershipRequestUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testUpgrade() throws Exception {
		try (Connection connection = DataAccess.getConnection()) {
			DB db = DBManagerUtil.getDB();

			List<IndexMetadata> indexMetadatas = db.dropIndexes(
				connection, "MembershipRequest", "answeredMembershipRequestId");

			long groupId = RandomTestUtil.randomLong();

			try {
				long userId = RandomTestUtil.randomLong();

				MembershipRequest membershipRequest1 = _addMembershipRequest(
					groupId, MembershipRequestConstants.STATUS_APPROVED,
					userId);
				MembershipRequest membershipRequest2 = _addMembershipRequest(
					groupId, MembershipRequestConstants.STATUS_DENIED, userId);
				MembershipRequest membershipRequest3 = _addMembershipRequest(
					groupId, MembershipRequestConstants.STATUS_PENDING, userId);
				MembershipRequest membershipRequest4 = _addMembershipRequest(
					groupId, MembershipRequestConstants.STATUS_PENDING, userId);

				db.runSQL(
					"update MembershipRequest set " +
						"answeredMembershipRequestId = 0 where groupId = " +
							groupId);

				UpgradeProcess upgradeProcess =
					new MembershipRequestUpgradeProcess();

				upgradeProcess.upgrade();

				CacheRegistryUtil.clear();

				_assertAnsweredMembershipRequestId(
					membershipRequest1.getMembershipRequestId(),
					membershipRequest1);
				_assertAnsweredMembershipRequestId(
					membershipRequest2.getMembershipRequestId(),
					membershipRequest2);
				_assertAnsweredMembershipRequestId(0, membershipRequest3);
				_assertAnsweredMembershipRequestId(
					membershipRequest4.getMembershipRequestId(),
					membershipRequest4);
			}
			finally {
				_membershipRequestLocalService.deleteMembershipRequests(
					groupId);

				db.addIndexes(connection, indexMetadatas);
			}
		}
	}

	private MembershipRequest _addMembershipRequest(
		long groupId, long statusId, long userId) {

		MembershipRequest membershipRequest =
			_membershipRequestLocalService.createMembershipRequest(
				RandomTestUtil.nextLong());

		membershipRequest.setGroupId(groupId);
		membershipRequest.setUserId(userId);
		membershipRequest.setStatusId(statusId);

		return _membershipRequestLocalService.addMembershipRequest(
			membershipRequest);
	}

	private void _assertAnsweredMembershipRequestId(
			long expectedAnsweredMembershipRequestId,
			MembershipRequest membershipRequest)
		throws Exception {

		membershipRequest = _membershipRequestLocalService.getMembershipRequest(
			membershipRequest.getMembershipRequestId());

		Assert.assertEquals(
			expectedAnsweredMembershipRequestId,
			membershipRequest.getAnsweredMembershipRequestId());
	}

	@Inject
	private MembershipRequestLocalService _membershipRequestLocalService;

}