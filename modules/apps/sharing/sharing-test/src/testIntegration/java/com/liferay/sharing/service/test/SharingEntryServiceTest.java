/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.sharing.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.ClassName;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Ticket;
import com.liferay.portal.kernel.model.TicketConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.TicketLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.OrderByComparatorFactoryUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.SynchronousMailTestRule;
import com.liferay.sharing.exception.DuplicateSharingEntryException;
import com.liferay.sharing.exception.NoSuchEntryException;
import com.liferay.sharing.exception.SharingEntryActionIdsException;
import com.liferay.sharing.exception.SharingEntryExpirationDateException;
import com.liferay.sharing.model.SharingEntry;
import com.liferay.sharing.security.permission.SharingEntryAction;
import com.liferay.sharing.security.permission.SharingPermissionChecker;
import com.liferay.sharing.service.SharingEntryLocalService;
import com.liferay.sharing.service.SharingEntryService;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Sergio González
 */
@RunWith(Arquillian.class)
public class SharingEntryServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(), SynchronousMailTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_classNameId = _classNameLocalService.getClassNameId(
			Group.class.getName());
		_group = GroupTestUtil.addGroup();
		_fromUser = UserTestUtil.addOmniadminUser();
		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_group.getGroupId());
		_toUser = UserTestUtil.addUser();
		_user = UserTestUtil.addUser();

		UserTestUtil.setUser(_fromUser);

		Bundle bundle = FrameworkUtil.getBundle(SharingEntryServiceTest.class);

		_bundleContext = bundle.getBundleContext();
	}

	@After
	public void tearDown() {
		if (_serviceRegistration != null) {
			_serviceRegistration.unregister();
		}
	}

	@Test
	public void testAddOrUpdateSharingEntryAddsNewSharingEntry()
		throws Exception {

		_registerSharingPermissionChecker(
			SharingEntryAction.UPDATE, SharingEntryAction.VIEW);

		Instant instant = Instant.now();

		Date expirationDate = Date.from(instant.plus(2, ChronoUnit.DAYS));

		SharingEntry sharingEntry =
			_sharingEntryService.addOrUpdateSharingEntry(
				null, 0, 0, _toUser.getUserId(), _classNameId,
				_group.getGroupId(), _group.getGroupId(), true,
				Collections.singletonList(SharingEntryAction.VIEW),
				expirationDate, _serviceContext);

		Assert.assertEquals(_group.getCompanyId(), sharingEntry.getCompanyId());
		Assert.assertEquals(_group.getGroupId(), sharingEntry.getGroupId());
		Assert.assertEquals(_fromUser.getUserId(), sharingEntry.getUserId());
		Assert.assertEquals(_toUser.getUserId(), sharingEntry.getToUserId());
		Assert.assertEquals(_classNameId, sharingEntry.getClassNameId());
		Assert.assertEquals(_group.getGroupId(), sharingEntry.getClassPK());
		Assert.assertTrue(sharingEntry.isShareable());
		Assert.assertEquals(expirationDate, sharingEntry.getExpirationDate());
	}

	@Test
	public void testAddOrUpdateSharingEntryUpdatesSharingEntry()
		throws Exception {

		_registerSharingPermissionChecker(
			SharingEntryAction.UPDATE, SharingEntryAction.VIEW);

		Instant instant = Instant.now();

		Date expirationDate = Date.from(instant.plus(2, ChronoUnit.DAYS));

		SharingEntry addSharingEntry = _sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), expirationDate,
			_serviceContext);

		Assert.assertEquals(1, addSharingEntry.getActionIds());
		Assert.assertEquals(
			expirationDate, addSharingEntry.getExpirationDate());
		Assert.assertTrue(addSharingEntry.isShareable());

		expirationDate = Date.from(instant.plus(3, ChronoUnit.DAYS));

		SharingEntry updateSharingEntry =
			_sharingEntryService.addOrUpdateSharingEntry(
				null, 0, 0, _toUser.getUserId(), _classNameId,
				_group.getGroupId(), _group.getGroupId(), false,
				Arrays.asList(
					SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
				expirationDate, _serviceContext);

		Assert.assertEquals(3, updateSharingEntry.getActionIds());
		Assert.assertEquals(
			expirationDate, updateSharingEntry.getExpirationDate());
		Assert.assertFalse(updateSharingEntry.isShareable());

		Assert.assertEquals(
			addSharingEntry.getSharingEntryId(),
			updateSharingEntry.getSharingEntryId());
	}

	@Test(expected = SharingEntryActionIdsException.class)
	public void testAddOrUpdateSharingEntryWithEmptySharingEntryActions()
		throws Exception {

		_registerSharingPermissionChecker(
			SharingEntryAction.UPDATE, SharingEntryAction.VIEW);

		_sharingEntryService.addOrUpdateSharingEntry(
			null, 0, _toUser.getUserId(), 0, _classNameId, _group.getGroupId(),
			_group.getGroupId(), true, Collections.emptyList(), null,
			_serviceContext);
	}

	@Test(expected = SharingEntryExpirationDateException.class)
	public void testAddOrUpdateSharingEntryWithExpirationDateInThePast()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		Instant instant = Instant.now();

		Date expirationDate = Date.from(instant.minus(2, ChronoUnit.DAYS));

		_sharingEntryService.addOrUpdateSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), expirationDate,
			_serviceContext);
	}

	@Test
	public void testAddOrUpdateSharingEntryWithExternalReferenceCode()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		String externalReferenceCode = RandomTestUtil.randomString();

		_sharingEntryService.addOrUpdateSharingEntry(
			externalReferenceCode, 0, 0, _toUser.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.VIEW), null, _serviceContext);

		SharingEntry sharingEntry =
			_sharingEntryLocalService.fetchSharingEntryByExternalReferenceCode(
				externalReferenceCode, _group.getGroupId());

		Assert.assertEquals(
			externalReferenceCode, sharingEntry.getExternalReferenceCode());
	}

	@Test
	@TestInfo("LPD-48130")
	public void testAddSharingEntryToTicket() throws Exception {
		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		String externalReferenceCode = RandomTestUtil.randomString();

		Ticket ticket = _addTicket();

		_sharingEntryService.addSharingEntry(
			externalReferenceCode, ticket.getTicketId(), 0, 0, _classNameId,
			_group.getGroupId(), _group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.VIEW), null, _serviceContext);

		SharingEntry sharingEntry =
			_sharingEntryLocalService.fetchSharingEntryByExternalReferenceCode(
				externalReferenceCode, _group.getGroupId());

		Assert.assertEquals(ticket.getTicketId(), sharingEntry.getToTicketId());
	}

	@Test(expected = DuplicateSharingEntryException.class)
	public void testAddSharingEntryWithExistingExternalReferenceCode()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		String externalReferenceCode = RandomTestUtil.randomString();

		_sharingEntryService.addSharingEntry(
			externalReferenceCode, 0, 0, _toUser.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.VIEW), null, _serviceContext);

		_sharingEntryService.addSharingEntry(
			externalReferenceCode, 0, 0, _toUser.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.VIEW), null, _serviceContext);
	}

	@Test
	public void testAddSharingEntryWithExternalReferenceCode()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		String externalReferenceCode = RandomTestUtil.randomString();

		_sharingEntryService.addSharingEntry(
			externalReferenceCode, 0, 0, _toUser.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.VIEW), null, _serviceContext);

		SharingEntry sharingEntry =
			_sharingEntryLocalService.fetchSharingEntryByExternalReferenceCode(
				externalReferenceCode, _group.getGroupId());

		Assert.assertEquals(
			externalReferenceCode, sharingEntry.getExternalReferenceCode());
	}

	@Test(expected = PrincipalException.class)
	public void testAddSharingEntryWithInvalidClassNameIdThrowsException()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		ClassName invalidClassName = _classNameLocalService.addClassName(
			"InvalidClassName");

		_sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), invalidClassName.getClassNameId(),
			_group.getGroupId(), _group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			null, _serviceContext);
	}

	@Test
	public void testAddSharingEntryWithUpdateAndViewPermission()
		throws Exception {

		_registerSharingPermissionChecker(
			SharingEntryAction.UPDATE, SharingEntryAction.VIEW);

		SharingEntry sharingEntry = _sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			null, _serviceContext);

		Assert.assertEquals(_group.getCompanyId(), sharingEntry.getCompanyId());
		Assert.assertEquals(_group.getGroupId(), sharingEntry.getGroupId());
		Assert.assertEquals(_fromUser.getUserId(), sharingEntry.getUserId());
		Assert.assertEquals(_toUser.getUserId(), sharingEntry.getToUserId());
		Assert.assertEquals(_classNameId, sharingEntry.getClassNameId());
		Assert.assertEquals(_group.getGroupId(), sharingEntry.getClassPK());
		Assert.assertTrue(sharingEntry.isShareable());
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	public void testAddSharingEntryWithUpdateAndViewPermissionWhenUserHasShareableAddDiscussionAndViewSharingEntryAction()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		_sharingEntryLocalService.addSharingEntry(
			null, _user.getUserId(), 0, 0, _fromUser.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), true,
			Arrays.asList(
				SharingEntryAction.ADD_DISCUSSION, SharingEntryAction.VIEW),
			null, _serviceContext);

		_sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			null, _serviceContext);
	}

	@Test
	public void testAddSharingEntryWithUpdateAndViewPermissionWhenUserHasShareableUpdateAndViewSharingEntryAction()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		_sharingEntryLocalService.addSharingEntry(
			null, _user.getUserId(), 0, 0, _fromUser.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			null, _serviceContext);

		_sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			null, _serviceContext);
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	public void testAddSharingEntryWithUpdateAndViewPermissionWhenUserHasUnshareableUpdateAndViewSharingEntryAction()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		_sharingEntryLocalService.addSharingEntry(
			null, _user.getUserId(), 0, 0, _fromUser.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), false,
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			null, _serviceContext);

		_sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			null, _serviceContext);
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	public void testAddSharingEntryWithUpdateAndViewPermissionWhenUserHasUpdatePermissionAndShareableViewSharingEntryAction()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.UPDATE);

		_sharingEntryLocalService.addSharingEntry(
			null, _user.getUserId(), 0, 0, _fromUser.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		_sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			null, _serviceContext);
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	public void testAddSharingEntryWithUpdateAndViewPermissionWhenUserHasViewPermission()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		_sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			null, _serviceContext);
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	public void testAddSharingEntryWithUpdatePermissionWhenUserHasViewPermissionThrowsException()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		_sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.UPDATE), null,
			_serviceContext);
	}

	@Test
	public void testAddSharingEntryWithViewPermission() throws Exception {
		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		SharingEntry sharingEntry = _sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		Assert.assertEquals(_group.getCompanyId(), sharingEntry.getCompanyId());
		Assert.assertEquals(_group.getGroupId(), sharingEntry.getGroupId());
		Assert.assertEquals(_fromUser.getUserId(), sharingEntry.getUserId());
		Assert.assertEquals(_toUser.getUserId(), sharingEntry.getToUserId());
		Assert.assertEquals(_classNameId, sharingEntry.getClassNameId());
		Assert.assertEquals(_group.getGroupId(), sharingEntry.getClassPK());
		Assert.assertTrue(sharingEntry.isShareable());
	}

	@Test
	public void testAddSharingEntryWithViewPermissionWhenUserHasShareableUpdateAndViewSharingEntryAction()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		_sharingEntryLocalService.addSharingEntry(
			null, _user.getUserId(), 0, 0, _fromUser.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			null, _serviceContext);

		_sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);
	}

	@Test
	public void testAddSharingEntryWithViewPermissionWhenUserHasViewPermissionAndShareableViewSharingEntryAction()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		_sharingEntryLocalService.addSharingEntry(
			null, _user.getUserId(), 0, 0, _fromUser.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		_sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);
	}

	@Test
	public void testAddSharingEntryWithViewPermissionWhenUserHasViewPermissionAndUnshareableViewSharingEntryAction()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		_sharingEntryLocalService.addSharingEntry(
			null, _user.getUserId(), 0, 0, _fromUser.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), false,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		_sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);
	}

	@Test(expected = NoSuchEntryException.class)
	public void testDeleteNonexistingSharingEntry() throws Exception {
		_sharingEntryService.updateSharingEntry(
			RandomTestUtil.randomLong(),
			Arrays.asList(
				SharingEntryAction.ADD_DISCUSSION, SharingEntryAction.UPDATE,
				SharingEntryAction.VIEW),
			true, null, _serviceContext);
	}

	@Test
	public void testDeleteSharingEntry() throws Exception {
		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		SharingEntry sharingEntry = _sharingEntryLocalService.addSharingEntry(
			null, _fromUser.getUserId(), 0, 0, _toUser.getUserId(),
			_classNameId, _group.getGroupId(), _group.getGroupId(), false,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		_sharingEntryService.deleteSharingEntry(
			sharingEntry.getSharingEntryId(), _serviceContext);

		Assert.assertNull(
			_sharingEntryLocalService.fetchSharingEntry(
				sharingEntry.getSharingEntryId()));

		sharingEntry = _sharingEntryLocalService.addSharingEntry(
			null, _fromUser.getUserId(), 0, 0, _toUser.getUserId(),
			_classNameId, _group.getGroupId(), _group.getGroupId(), false,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		_sharingEntryService.deleteSharingEntry(sharingEntry);

		Assert.assertNull(
			_sharingEntryLocalService.fetchSharingEntry(
				sharingEntry.getSharingEntryId()));
	}

	@Test
	public void testDeleteSharingEntryByExternalReferenceCode()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		String externalReferenceCode = RandomTestUtil.randomString();

		_sharingEntryLocalService.addSharingEntry(
			externalReferenceCode, _fromUser.getUserId(), 0, 0,
			_toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true, Arrays.asList(SharingEntryAction.VIEW),
			null, _serviceContext);

		Assert.assertNotNull(
			_sharingEntryLocalService.fetchSharingEntryByExternalReferenceCode(
				externalReferenceCode, _group.getGroupId()));

		_sharingEntryService.deleteSharingEntryByExternalReferenceCode(
			externalReferenceCode, _group.getGroupId());

		Assert.assertNull(
			_sharingEntryLocalService.fetchSharingEntryByExternalReferenceCode(
				externalReferenceCode, _group.getGroupId()));
	}

	@Test(expected = NoSuchEntryException.class)
	public void testDeleteSharingEntryByExternalReferenceCodeWithNonexistingExternalReferenceCode()
		throws Exception {

		_sharingEntryService.deleteSharingEntryByExternalReferenceCode(
			RandomTestUtil.randomString(), _group.getGroupId());
	}

	@Test
	@TestInfo("LPD-48130")
	public void testDeleteSharingEntryByTicket() throws Exception {
		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		Ticket ticket = _addTicket();

		SharingEntry sharingEntry = _sharingEntryLocalService.addSharingEntry(
			null, _fromUser.getUserId(), ticket.getTicketId(), 0, 0,
			_classNameId, _group.getGroupId(), _group.getGroupId(), false,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		_sharingEntryService.deleteSharingEntry(
			ticket.getTicketId(), 0, 0, _classNameId, _group.getGroupId());

		Assert.assertNull(
			_sharingEntryLocalService.fetchSharingEntry(
				sharingEntry.getSharingEntryId()));
	}

	@Test
	@TestInfo("LPD-116189")
	public void testDeleteSharingEntryWithSharingEntryFromAnotherGroup()
		throws Exception {

		Group group1 = GroupTestUtil.addGroup();

		SharingEntry sharingEntry1 = _sharingEntryLocalService.addSharingEntry(
			null, _fromUser.getUserId(), 0, 0, _toUser.getUserId(),
			_classNameId, group1.getGroupId(), group1.getGroupId(), false,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		SharingEntry sharingEntry2 =
			_sharingEntryLocalService.createSharingEntry(
				sharingEntry1.getSharingEntryId());

		Group group2 = GroupTestUtil.addGroup();

		sharingEntry2.setGroupId(group2.getGroupId());

		sharingEntry2.setClassNameId(_classNameId);
		sharingEntry2.setClassPK(group2.getGroupId());

		User user = UserTestUtil.addGroupAdminUser(group2);

		UserTestUtil.setUser(user);

		PrincipalException principalException = Assert.assertThrows(
			PrincipalException.class,
			() -> _sharingEntryService.deleteSharingEntry(sharingEntry2));

		Assert.assertEquals(
			StringBundler.concat(
				"User ", user.getUserId(),
				" does not have permission to manage collaborators of entry ",
				"with class name ", _classNameId, " and class PK ",
				group1.getGroupId()),
			principalException.getMessage());

		Assert.assertNotNull(
			_sharingEntryLocalService.fetchSharingEntry(
				sharingEntry1.getSharingEntryId()));
	}

	@Test
	@TestInfo("LPD-48130")
	public void testFetchSharingEntry() throws Exception {
		Assert.assertNull(
			_sharingEntryService.fetchSharingEntry(
				0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId()));

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		_sharingEntryLocalService.addSharingEntry(
			null, _fromUser.getUserId(), 0, 0, _toUser.getUserId(),
			_classNameId, _group.getGroupId(), _group.getGroupId(), true,
			Arrays.asList(SharingEntryAction.VIEW), null, _serviceContext);

		SharingEntry sharingEntry = _sharingEntryService.fetchSharingEntry(
			0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId());

		Assert.assertEquals(_toUser.getUserId(), sharingEntry.getToUserId());
	}

	@Test
	@TestInfo("LPD-121052")
	public void testGetSharingEntries() throws Exception {
		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		User user1 = UserTestUtil.addUser();

		SharingEntry sharingEntry1 = _sharingEntryLocalService.addSharingEntry(
			null, _fromUser.getUserId(), 0, 0, user1.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), false,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		User user2 = UserTestUtil.addUser();

		SharingEntry sharingEntry2 = _sharingEntryLocalService.addSharingEntry(
			null, _fromUser.getUserId(), 0, 0, user2.getUserId(), _classNameId,
			_group.getGroupId(), _group.getGroupId(), false,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		List<SharingEntry> sharingEntries =
			_sharingEntryService.getSharingEntries(
				_classNameId, _group.getGroupId(), _group.getGroupId(),
				QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);

		Assert.assertEquals(
			Arrays.asList(sharingEntry1, sharingEntry2), sharingEntries);

		sharingEntries = _sharingEntryService.getSharingEntries(
			_classNameId, _group.getGroupId(), _group.getGroupId(),
			QueryUtil.ALL_POS, QueryUtil.ALL_POS,
			OrderByComparatorFactoryUtil.create(
				"SharingEntry", "createDate", false));

		Assert.assertEquals(
			Arrays.asList(sharingEntry2, sharingEntry1), sharingEntries);

		// Group administrator of another group

		Group group = GroupTestUtil.addGroup();

		User user3 = UserTestUtil.addGroupAdminUser(group);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user3)) {

			AssertUtils.assertFailure(
				PrincipalException.class,
				StringBundler.concat(
					"User ", user3.getUserId(),
					" does not have permission to share ", _classNameId, " ",
					_group.getGroupId()),
				() -> _sharingEntryService.getSharingEntries(
					_classNameId, _group.getGroupId(), group.getGroupId(),
					QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
		}
	}

	@Test
	@TestInfo("LPD-48130")
	public void testGetSharingEntryByTicket() throws Exception {
		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		Ticket ticket = _addTicket();

		_sharingEntryLocalService.addSharingEntry(
			null, _fromUser.getUserId(), ticket.getTicketId(), 0, 0,
			_classNameId, _group.getGroupId(), _group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		SharingEntry sharingEntry = _sharingEntryService.getSharingEntry(
			ticket.getTicketId(), 0, 0, _classNameId, _group.getGroupId());

		Assert.assertEquals(ticket.getTicketId(), sharingEntry.getToTicketId());
	}

	@Test(expected = PrincipalException.class)
	public void testSharingEntryCannotBeDeletedByAnyUserOtherThanTheSharer()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		SharingEntry sharingEntry = _sharingEntryLocalService.addSharingEntry(
			null, _fromUser.getUserId(), 0, 0, _toUser.getUserId(),
			_classNameId, _group.getGroupId(), _group.getGroupId(), false,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		UserTestUtil.setUser(_toUser);

		_sharingEntryService.deleteSharingEntry(
			sharingEntry.getSharingEntryId(), _serviceContext);

		Assert.assertNull(
			_sharingEntryLocalService.fetchSharingEntry(
				sharingEntry.getSharingEntryId()));
	}

	@Test
	public void testUpdateSharingEntryShareable() throws Exception {
		_registerSharingPermissionChecker(
			SharingEntryAction.UPDATE, SharingEntryAction.VIEW);

		SharingEntry sharingEntry = _sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		Assert.assertTrue(sharingEntry.isShareable());

		sharingEntry = _sharingEntryService.updateSharingEntry(
			sharingEntry.getSharingEntryId(),
			Collections.singletonList(SharingEntryAction.VIEW), false, null,
			_serviceContext);

		Assert.assertFalse(sharingEntry.isShareable());
	}

	@Test
	public void testUpdateSharingEntryWithExpirationDateInTheFuture()
		throws Exception {

		_registerSharingPermissionChecker(
			SharingEntryAction.UPDATE, SharingEntryAction.VIEW);

		SharingEntry sharingEntry = _sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		Assert.assertNull(sharingEntry.getExpirationDate());

		Instant instant = Instant.now();

		Date expirationDate = Date.from(instant.plus(2, ChronoUnit.DAYS));

		sharingEntry = _sharingEntryService.updateSharingEntry(
			sharingEntry.getSharingEntryId(),
			Collections.singletonList(SharingEntryAction.VIEW), true,
			expirationDate, _serviceContext);

		Assert.assertEquals(expirationDate, sharingEntry.getExpirationDate());
	}

	@Test
	@TestInfo("LPD-102180")
	public void testUpdateSharingEntryWithExpirationDateInThePast()
		throws Exception {

		_registerSharingPermissionChecker(
			SharingEntryAction.UPDATE, SharingEntryAction.VIEW);

		SharingEntry sharingEntry = _sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		Instant instant = Instant.now();

		Date pastExpirationDate = Date.from(instant.minus(2, ChronoUnit.DAYS));

		AssertUtils.assertFailure(
			SharingEntryExpirationDateException.class,
			"Expiration date is in the past",
			() -> _sharingEntryService.updateSharingEntry(
				sharingEntry.getSharingEntryId(),
				Collections.singletonList(SharingEntryAction.VIEW), true,
				pastExpirationDate, _serviceContext));

		_expireSharingEntry(sharingEntry);

		AssertUtils.assertFailure(
			SharingEntryExpirationDateException.class,
			"Expiration date is in the past",
			() -> _sharingEntryService.updateSharingEntry(
				sharingEntry.getSharingEntryId(),
				Arrays.asList(
					SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
				true, sharingEntry.getExpirationDate(), _serviceContext));

		Date currentExpirationDate = sharingEntry.getExpirationDate();

		SharingEntry noChangesUpdatedSharingEntry =
			_sharingEntryService.updateSharingEntry(
				sharingEntry.getSharingEntryId(),
				Collections.singletonList(SharingEntryAction.VIEW), true,
				currentExpirationDate, _serviceContext);

		Assert.assertEquals(
			currentExpirationDate,
			noChangesUpdatedSharingEntry.getExpirationDate());
	}

	@Test
	public void testUpdateSharingEntryWithUpdateAndViewPermission()
		throws Exception {

		_registerSharingPermissionChecker(
			SharingEntryAction.UPDATE, SharingEntryAction.VIEW);

		SharingEntry sharingEntry = _sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		sharingEntry = _sharingEntryService.updateSharingEntry(
			sharingEntry.getSharingEntryId(),
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			true, null, _serviceContext);

		Assert.assertEquals(3, sharingEntry.getActionIds());
		Assert.assertEquals(_group.getCompanyId(), sharingEntry.getCompanyId());
		Assert.assertEquals(_group.getGroupId(), sharingEntry.getGroupId());
		Assert.assertEquals(_fromUser.getUserId(), sharingEntry.getUserId());
		Assert.assertEquals(_toUser.getUserId(), sharingEntry.getToUserId());
		Assert.assertEquals(_classNameId, sharingEntry.getClassNameId());
		Assert.assertEquals(_group.getGroupId(), sharingEntry.getClassPK());
		Assert.assertTrue(sharingEntry.isShareable());
	}

	@Test(expected = PrincipalException.class)
	@TestInfo("LPD-121052")
	public void testUpdateSharingEntryWithUpdateAndViewPermissionWhenUserHasViewPermission()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		// Group administrator

		Group group = GroupTestUtil.addGroup();

		User user = UserTestUtil.addGroupAdminUser(group);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			SharingEntry sharingEntry = _sharingEntryService.addSharingEntry(
				null, 0, 0, _user.getUserId(), _classNameId,
				_group.getGroupId(), group.getGroupId(), true,
				Collections.singletonList(SharingEntryAction.VIEW), null,
				_serviceContext);

			AssertUtils.assertFailure(
				PrincipalException.MustHavePermission.class,
				StringBundler.concat(
					"User ", user.getUserId(),
					" must have UPDATE, VIEW permission for ",
					Group.class.getName(), " ", _group.getGroupId()),
				() -> _sharingEntryService.updateSharingEntry(
					sharingEntry.getSharingEntryId(),
					Arrays.asList(
						SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
					true, null, _serviceContext));
		}

		// User

		SharingEntry sharingEntry = _sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		UserTestUtil.setUser(_toUser);

		_sharingEntryService.updateSharingEntry(
			sharingEntry.getSharingEntryId(),
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			true, null, _serviceContext);
	}

	@Test(expected = PrincipalException.class)
	public void testUpdateSharingEntryWithUpdatePermissionWhenUserHasViewPermission()
		throws Exception {

		_registerSharingPermissionChecker(SharingEntryAction.VIEW);

		SharingEntry sharingEntry = _sharingEntryService.addSharingEntry(
			null, 0, 0, _toUser.getUserId(), _classNameId, _group.getGroupId(),
			_group.getGroupId(), true,
			Collections.singletonList(SharingEntryAction.VIEW), null,
			_serviceContext);

		UserTestUtil.setUser(_toUser);

		_sharingEntryService.updateSharingEntry(
			sharingEntry.getSharingEntryId(),
			Arrays.asList(SharingEntryAction.UPDATE, SharingEntryAction.VIEW),
			true, null, _serviceContext);
	}

	private Ticket _addTicket() throws Exception {
		return _ticketLocalService.addTicket(
			TestPropsValues.getCompanyId(), Group.class.getName(),
			_group.getGroupId(), TicketConstants.TYPE_EMAIL_ADDRESS, null,
			JSONUtil.put(
				"emailAddress", RandomTestUtil.randomString() + "@liferay.com"
			).toString(),
			new Date(System.currentTimeMillis() + TimeUnit.HOURS.toMillis(48)),
			new ServiceContext());
	}

	private void _expireSharingEntry(SharingEntry sharingEntry) {
		Instant instant = Instant.now();

		sharingEntry.setExpirationDate(
			Date.from(instant.minus(1, ChronoUnit.DAYS)));

		_sharingEntryLocalService.updateSharingEntry(sharingEntry);
	}

	private void _registerSharingPermissionChecker(
		SharingEntryAction... sharingEntryActions) {

		Dictionary<String, Object> properties = new Hashtable<>();

		properties.put("model.class.name", Group.class.getName());

		_serviceRegistration = _bundleContext.registerService(
			SharingPermissionChecker.class,
			new TestSharingPermissionChecker(sharingEntryActions), properties);
	}

	private BundleContext _bundleContext;
	private long _classNameId;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	@DeleteAfterTestRun
	private User _fromUser;

	@DeleteAfterTestRun
	private Group _group;

	private ServiceContext _serviceContext;
	private ServiceRegistration<SharingPermissionChecker> _serviceRegistration;

	@Inject
	private SharingEntryLocalService _sharingEntryLocalService;

	@Inject
	private SharingEntryService _sharingEntryService;

	@Inject
	private TicketLocalService _ticketLocalService;

	@DeleteAfterTestRun
	private User _toUser;

	@DeleteAfterTestRun
	private User _user;

	private class TestSharingPermissionChecker
		implements SharingPermissionChecker {

		public TestSharingPermissionChecker(
			SharingEntryAction[] sharingEntryActions) {

			_sharingEntryActions = sharingEntryActions;
		}

		@Override
		public boolean hasPermission(
			PermissionChecker permissionChecker, long classPK, long groupId,
			Collection<SharingEntryAction> sharingEntryActions) {

			for (SharingEntryAction sharingEntryAction : sharingEntryActions) {
				if (!ArrayUtil.contains(
						_sharingEntryActions, sharingEntryAction)) {

					return false;
				}
			}

			return true;
		}

		private final SharingEntryAction[] _sharingEntryActions;

	}

}