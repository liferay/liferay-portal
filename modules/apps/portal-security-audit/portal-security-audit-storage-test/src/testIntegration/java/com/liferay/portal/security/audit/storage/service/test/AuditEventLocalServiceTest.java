/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.storage.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.TransactionTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.security.audit.constants.AuditEventConstants;
import com.liferay.portal.security.audit.event.generators.util.AuditMessageBuilder;
import com.liferay.portal.security.audit.storage.model.AuditEvent;
import com.liferay.portal.security.audit.storage.model.AuditEventAccountEntryRel;
import com.liferay.portal.security.audit.storage.service.AuditEventLocalService;
import com.liferay.portal.security.audit.storage.service.persistence.AuditEventAccountEntryRelUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Manuele Castro
 */
@RunWith(Arquillian.class)
public class AuditEventLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testAddAuditEvent() throws Exception {
		AuditMessage auditMessage = AuditMessageBuilder.buildAuditMessage(
			RandomTestUtil.randomLong(), RandomTestUtil.randomString(),
			RandomTestUtil.randomLong(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), new ArrayList<>());

		long[] userAccountEntryIds = {
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong()
		};

		auditMessage.setUserAccountEntryIds(userAccountEntryIds);

		long companyId = RandomTestUtil.randomLong();

		auditMessage.setCompanyId(companyId);

		auditMessage.setCorrelationId(RandomTestUtil.randomString());
		auditMessage.setHttpMethod(RandomTestUtil.randomString());
		auditMessage.setImpersonated(RandomTestUtil.randomBoolean());
		auditMessage.setImpersonatedUserEmailAddress(
			RandomTestUtil.randomString(254));
		auditMessage.setImpersonatedUserId(RandomTestUtil.randomLong());
		auditMessage.setImpersonatedUserName(RandomTestUtil.randomString());
		auditMessage.setObjectName(RandomTestUtil.randomString());
		auditMessage.setRequestId(RandomTestUtil.randomString());
		auditMessage.setRequestIdGenerated(RandomTestUtil.randomBoolean());
		auditMessage.setResourceAction(RandomTestUtil.randomString());
		auditMessage.setResourceType(RandomTestUtil.randomString());
		auditMessage.setRoles(RandomTestUtil.randomString());
		auditMessage.setUserAgent(RandomTestUtil.randomString());
		auditMessage.setUserEmailAddress(RandomTestUtil.randomString(254));

		AuditEvent auditEvent = _auditEventLocalService.addAuditEvent(
			auditMessage);

		Assert.assertEquals(
			auditEvent.getAccountEntryId(), auditMessage.getAccountEntryId());
		Assert.assertEquals(
			auditEvent.getContextName(), auditMessage.getContextName());
		Assert.assertEquals(
			auditEvent.getCorrelationId(), auditMessage.getCorrelationId());
		Assert.assertEquals(
			auditEvent.getHttpMethod(), auditMessage.getHttpMethod());
		Assert.assertEquals(
			auditEvent.isImpersonated(), auditMessage.isImpersonated());
		Assert.assertEquals(
			auditEvent.getImpersonatedUserEmailAddress(),
			auditMessage.getImpersonatedUserEmailAddress());
		Assert.assertEquals(
			auditEvent.getImpersonatedUserId(),
			auditMessage.getImpersonatedUserId());
		Assert.assertEquals(
			auditEvent.getImpersonatedUserName(),
			auditMessage.getImpersonatedUserName());
		Assert.assertEquals(
			auditEvent.getObjectName(), auditMessage.getObjectName());
		Assert.assertEquals(
			auditEvent.getRequestId(), auditMessage.getRequestId());
		Assert.assertEquals(
			auditEvent.isRequestIdGenerated(),
			auditMessage.isRequestIdGenerated());
		Assert.assertEquals(
			auditEvent.getResourceAction(), auditMessage.getResourceAction());
		Assert.assertEquals(
			auditEvent.getResourceType(), auditMessage.getResourceType());
		Assert.assertEquals(auditEvent.getRoles(), auditMessage.getRoles());
		Assert.assertEquals(
			auditEvent.getUserAgent(), auditMessage.getUserAgent());
		Assert.assertEquals(
			auditEvent.getUserEmailAddress(),
			auditMessage.getUserEmailAddress());

		AuditEvent persistedAuditEvent =
			_auditEventLocalService.fetchAuditEvent(
				auditEvent.getAuditEventId());

		Assert.assertEquals(companyId, persistedAuditEvent.getCompanyId());

		_assertAuditEventAccountEntryRels(auditEvent, userAccountEntryIds);

		_testAddAuditEvent(StringPool.BLANK);
		_testAddAuditEvent(null);
	}

	@Test
	public void testAddAuditEvents() throws Exception {
		AuditMessage auditMessage1 = new AuditMessage(
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		long[] userAccountEntryIds = {
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong()
		};

		auditMessage1.setUserAccountEntryIds(userAccountEntryIds);

		AuditMessage auditMessage2 = new AuditMessage(
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		_auditEventLocalService.addAuditEvents(
			Arrays.asList(auditMessage1, auditMessage2));

		_assertAuditEventAccountEntryRels(
			_getAuditEvent(auditMessage1), userAccountEntryIds);
		_assertAuditEventAccountEntryRels(
			_getAuditEvent(auditMessage2), new long[0]);
	}

	@Test
	public void testDeleteAuditEvent() throws Exception {
		AuditMessage auditMessage = new AuditMessage(
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		auditMessage.setUserAccountEntryIds(
			new long[] {RandomTestUtil.randomLong()});

		AuditEvent auditEvent = _auditEventLocalService.addAuditEvent(
			auditMessage);

		_auditEventLocalService.deleteAuditEvent(auditEvent);

		_assertAuditEventAccountEntryRels(auditEvent, new long[0]);
	}

	@Test
	public void testGetAuditEventAccountEntryRels() throws Exception {
		_addAuditEvent(0, new Date(), RandomTestUtil.randomLong());

		long[] userAccountEntryIds = {
			RandomTestUtil.randomLong(), RandomTestUtil.randomLong()
		};

		Arrays.sort(userAccountEntryIds);

		AuditEvent auditEvent = _addAuditEvent(
			0, new Date(), userAccountEntryIds);

		long[] accountEntryIds = TransformUtil.transformToLongArray(
			_auditEventLocalService.getAuditEventAccountEntryRels(
				auditEvent.getAuditEventId()),
			AuditEventAccountEntryRel::getAccountEntryId);

		Arrays.sort(accountEntryIds);

		Assert.assertArrayEquals(userAccountEntryIds, accountEntryIds);
	}

	@FeatureFlag("LPD-113659")
	@Test
	public void testGetAuditEvents() throws Exception {
		long accountEntryId1 = RandomTestUtil.randomLong();

		AuditEvent auditEvent1 = _addAuditEvent(accountEntryId1, new Date());

		long accountEntryId2 = RandomTestUtil.randomLong();

		AuditEvent auditEvent2 = _addAuditEvent(
			0, new Date(), accountEntryId1, accountEntryId2);

		_assertGetAuditEvents(
			new long[] {accountEntryId1, accountEntryId2}, true, null,
			auditEvent1, auditEvent2);
		_assertGetAuditEvents(
			new long[] {accountEntryId1}, true, null, auditEvent1, auditEvent2);
		_assertGetAuditEvents(
			new long[] {accountEntryId2}, false, null, auditEvent2);
		_assertGetAuditEvents(
			new long[] {accountEntryId2}, true, null, auditEvent2);

		long accountEntryId3 = RandomTestUtil.randomLong();

		AuditEvent auditEvent3 = _addAuditEvent(
			0, new Date(System.currentTimeMillis() - Time.DAY),
			accountEntryId3);

		_assertGetAuditEvents(
			new long[] {accountEntryId3}, true, null, auditEvent3);

		Date createDateGT = new Date(System.currentTimeMillis() - Time.HOUR);

		_assertGetAuditEvents(
			new long[] {accountEntryId1}, true, createDateGT, auditEvent1,
			auditEvent2);
		_assertGetAuditEvents(new long[] {accountEntryId3}, true, createDateGT);

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-113659")) {

			_assertGetAuditEvents(
				new long[] {accountEntryId1}, true, null, auditEvent1);
			_assertGetAuditEvents(new long[] {accountEntryId2}, true, null);
		}
	}

	@FeatureFlag("LPD-113659")
	@Test
	public void testGetAuditEventsCount() throws Exception {
		long accountEntryId1 = RandomTestUtil.randomLong();

		_addAuditEvent(accountEntryId1, new Date());

		long accountEntryId2 = RandomTestUtil.randomLong();

		_addAuditEvent(0, new Date(), accountEntryId1, accountEntryId2);

		_assertGetAuditEventsCount(2, accountEntryId1);
		_assertGetAuditEventsCount(2, accountEntryId1, accountEntryId2);
		_assertGetAuditEventsCount(1, accountEntryId2);

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-113659")) {

			_assertGetAuditEventsCount(0, accountEntryId2);
			_assertGetAuditEventsCount(1, accountEntryId1);
		}
	}

	private AuditEvent _addAuditEvent(
			long accountEntryId, Date timestampDate,
			long... userAccountEntryIds)
		throws Exception {

		AuditMessage auditMessage = new AuditMessage(
			TestPropsValues.getCompanyId(), RandomTestUtil.randomLong(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		auditMessage.setAccountEntryId(accountEntryId);
		auditMessage.setTimestampDate(timestampDate);
		auditMessage.setUserAccountEntryIds(userAccountEntryIds);

		AuditEvent auditEvent = _auditEventLocalService.addAuditEvent(
			auditMessage);

		_auditEvents.add(auditEvent);

		return auditEvent;
	}

	private void _assertAuditEventAccountEntryRels(
			AuditEvent auditEvent, long[] userAccountEntryIds)
		throws Exception {

		List<AuditEventAccountEntryRel> auditEventAccountEntryRels =
			TransactionTestUtil.invoke(
				AuditEventAccountEntryRelUtil.getPersistence(),
				auditEventAccountEntryRelPersistence ->
					auditEventAccountEntryRelPersistence.findByAuditEventId(
						auditEvent.getAuditEventId()));

		Assert.assertEquals(
			auditEventAccountEntryRels.toString(), userAccountEntryIds.length,
			auditEventAccountEntryRels.size());

		for (AuditEventAccountEntryRel auditEventAccountEntryRel :
				auditEventAccountEntryRels) {

			Assert.assertTrue(
				ArrayUtil.contains(
					userAccountEntryIds,
					auditEventAccountEntryRel.getAccountEntryId()));
			Assert.assertEquals(
				auditEvent.getCompanyId(),
				auditEventAccountEntryRel.getCompanyId());
			Assert.assertEquals(
				auditEvent.getCreateDate(),
				auditEventAccountEntryRel.getCreateDate());
		}
	}

	private void _assertGetAuditEvents(
			long[] accountEntryIds, boolean andSearch, Date createDateGT,
			AuditEvent... expectedAuditEvents)
		throws Exception {

		long[] expectedAuditEventIds = TransformUtil.transformToLongArray(
			expectedAuditEvents, AuditEvent::getAuditEventId);

		Arrays.sort(expectedAuditEventIds);

		long[] auditEventIds = TransformUtil.transformToLongArray(
			_auditEventLocalService.getAuditEvents(
				TestPropsValues.getCompanyId(), 0, 0, null, createDateGT, null,
				accountEntryIds, null, null, null, null, null, null, null, 0,
				null, andSearch, QueryUtil.ALL_POS, QueryUtil.ALL_POS),
			AuditEvent::getAuditEventId);

		Arrays.sort(auditEventIds);

		Assert.assertArrayEquals(expectedAuditEventIds, auditEventIds);
	}

	private void _assertGetAuditEventsCount(
			int expectedCount, long... accountEntryIds)
		throws Exception {

		Assert.assertEquals(
			expectedCount,
			_auditEventLocalService.getAuditEventsCount(
				TestPropsValues.getCompanyId(), 0, 0, null, null, null,
				accountEntryIds, null, null, null, null, null, null, null, 0,
				null, true));
	}

	private AuditEvent _getAuditEvent(AuditMessage auditMessage) {
		List<AuditEvent> auditEvents = _auditEventLocalService.getAuditEvents(
			auditMessage.getCompanyId(), QueryUtil.ALL_POS, QueryUtil.ALL_POS,
			null);

		Assert.assertEquals(auditEvents.toString(), 1, auditEvents.size());

		return auditEvents.get(0);
	}

	private void _testAddAuditEvent(String contextName) throws Exception {
		AuditMessage auditMessage = AuditMessageBuilder.buildAuditMessage(
			RandomTestUtil.randomLong(), RandomTestUtil.randomString(),
			RandomTestUtil.randomLong(), contextName,
			RandomTestUtil.randomString(), new ArrayList<>());

		auditMessage.setCompanyId(RandomTestUtil.randomLong());

		AuditEvent auditEvent = _auditEventLocalService.addAuditEvent(
			auditMessage);

		Assert.assertEquals(
			AuditEventConstants.CONTEXT_NAME_INSTANCE,
			auditEvent.getContextName());

		_assertAuditEventAccountEntryRels(auditEvent, new long[0]);
	}

	@Inject
	private AuditEventLocalService _auditEventLocalService;

	@DeleteAfterTestRun
	private final List<AuditEvent> _auditEvents = new ArrayList<>();

}