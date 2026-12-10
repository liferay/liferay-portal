/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.redirect.constants.RedirectConstants;
import com.liferay.redirect.constants.RedirectEntryConstants;
import com.liferay.redirect.model.RedirectEntry;
import com.liferay.redirect.service.RedirectEntryService;
import com.liferay.redirect.test.util.RedirectTestUtil;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alejandro Tardín
 */
@RunWith(Arquillian.class)
public class RedirectEntryServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testAddRedirectEntryWithPermissions() throws Exception {
		RedirectTestUtil.withRegularUser(
			(user, role) -> {
				RoleTestUtil.addResourcePermission(
					role, RedirectConstants.RESOURCE_NAME,
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(TestPropsValues.getCompanyId()),
					ActionKeys.ADD_ENTRY);

				_redirectEntry = _redirectEntryService.addRedirectEntry(
					_group.getGroupId(), "destinationURL", null, "groupBaseURL",
					false, "sourceURL", false,
					ServiceContextTestUtil.getServiceContext());

				Assert.assertNotNull(_redirectEntry);

				RedirectEntry patternRedirectEntry = _addPatternRedirectEntry();

				Assert.assertEquals(
					RedirectEntryConstants.TYPE_PATTERN,
					patternRedirectEntry.getType());
			});
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	@TestInfo("LPD-116171")
	public void testAddRedirectEntryWithoutChainedRedirectEntryPermissions()
		throws Exception {

		_destinationRedirectEntry = _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), "groupBaseURL/sourceurl", null, false,
			"destinationsourceurl", RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		RedirectTestUtil.withRegularUser(
			(user, role) -> {
				RoleTestUtil.addResourcePermission(
					role, RedirectConstants.RESOURCE_NAME,
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(TestPropsValues.getCompanyId()),
					ActionKeys.ADD_ENTRY);

				_redirectEntry = _redirectEntryService.addRedirectEntry(
					_group.getGroupId(), "destinationURL", null, "groupBaseURL",
					false, "sourceurl", true,
					ServiceContextTestUtil.getServiceContext());
			});
	}

	@Test
	public void testAddRedirectEntryWithoutPermissions() throws Exception {
		RedirectTestUtil.withRegularUser(
			(user, role) -> {
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _redirectEntryService.addRedirectEntry(
						_group.getGroupId(), "destinationURL", null,
						"groupBaseURL", false, "sourceURL", false,
						ServiceContextTestUtil.getServiceContext()));
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					this::_addPatternRedirectEntry);
			});
	}

	@Test
	public void testDeleteRedirectEntryWithPermissions() throws Exception {
		_redirectEntry = _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), "destinationURL", null, false, "sourceURL",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		RedirectTestUtil.withRegularUser(
			(user, role) -> {
				RoleTestUtil.addResourcePermission(
					role, RedirectEntry.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(TestPropsValues.getCompanyId()),
					ActionKeys.DELETE);

				Assert.assertNotNull(
					_redirectEntryService.deleteRedirectEntry(
						_redirectEntry.getRedirectEntryId()));

				_redirectEntry = null;
			});
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	public void testDeleteRedirectEntryWithoutPermissions() throws Exception {
		_redirectEntry = _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), "destinationURL", null, false, "sourceURL",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		RedirectTestUtil.withRegularUser(
			(user, role) -> _redirectEntryService.deleteRedirectEntry(
				_redirectEntry.getRedirectEntryId()));
	}

	@Test
	public void testFetchRedirectEntryWithPermissions() throws Exception {
		_redirectEntry = _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), "destinationURL", null, false, "sourceURL",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		RedirectTestUtil.withRegularUser(
			(user, role) -> {
				RoleTestUtil.addResourcePermission(
					role, RedirectEntry.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(TestPropsValues.getCompanyId()),
					ActionKeys.VIEW);

				Assert.assertNotNull(
					_redirectEntryService.fetchRedirectEntry(
						_redirectEntry.getRedirectEntryId()));
			});
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	public void testFetchRedirectEntryWithoutPermissions() throws Exception {
		_redirectEntry = _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), "destinationURL", null, false, "sourceURL",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		RedirectTestUtil.withRegularUser(
			(user, role) -> _redirectEntryService.fetchRedirectEntry(
				_redirectEntry.getRedirectEntryId()));
	}

	@Test
	public void testGetRedirectEntriesCountWithPermissions() throws Exception {
		_addPatternRedirectEntry();

		_redirectEntry = _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), "destinationURL", null, false, "sourceURL",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		RedirectTestUtil.withRegularUser(
			(user, role) -> {
				RoleTestUtil.addResourcePermission(
					role, RedirectEntry.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(TestPropsValues.getCompanyId()),
					ActionKeys.VIEW);

				Assert.assertEquals(
					2,
					_redirectEntryService.getRedirectEntriesCount(
						_group.getGroupId()));
				Assert.assertEquals(
					1,
					_redirectEntryService.getRedirectEntriesCount(
						_group.getGroupId(),
						RedirectEntryConstants.TYPE_PATTERN));
			});
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	public void testGetRedirectEntriesCountWithoutPermissions()
		throws Exception {

		_redirectEntry = _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), "destinationURL", null, false, "sourceURL",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		RedirectTestUtil.withRegularUser(
			(user, role) -> _redirectEntryService.getRedirectEntriesCount(
				_group.getGroupId()));
	}

	@Test
	public void testGetRedirectEntriesWithPermissions() throws Exception {
		_redirectEntry = _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), "destinationURL", null, false, "sourceURL",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		RedirectEntry patternRedirectEntry = _addPatternRedirectEntry();

		RedirectTestUtil.withRegularUser(
			(user, role) -> {
				RoleTestUtil.addResourcePermission(
					role, RedirectEntry.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(TestPropsValues.getCompanyId()),
					ActionKeys.VIEW);

				List<RedirectEntry> redirectEntries =
					_redirectEntryService.getRedirectEntries(
						_group.getGroupId(), QueryUtil.ALL_POS,
						QueryUtil.ALL_POS, null);

				Assert.assertEquals(
					redirectEntries.toString(), 2, redirectEntries.size());

				Assert.assertEquals(
					Collections.singletonList(patternRedirectEntry),
					_redirectEntryService.getRedirectEntries(
						_group.getGroupId(),
						RedirectEntryConstants.TYPE_PATTERN, QueryUtil.ALL_POS,
						QueryUtil.ALL_POS, null));
			});
	}

	@Test
	public void testGetRedirectEntriesWithoutPermissions() throws Exception {
		_addPatternRedirectEntry();

		_redirectEntry = _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), "destinationURL", null, false, "sourceURL",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		RedirectTestUtil.withRegularUser(
			(user, role) -> {
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _redirectEntryService.getRedirectEntries(
						_group.getGroupId(), QueryUtil.ALL_POS,
						QueryUtil.ALL_POS, null));
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _redirectEntryService.getRedirectEntries(
						_group.getGroupId(),
						RedirectEntryConstants.TYPE_PATTERN, QueryUtil.ALL_POS,
						QueryUtil.ALL_POS, null));
			});
	}

	@Test
	public void testUpdatePriorityWithPermissions() throws Exception {
		_addPatternRedirectEntry();
		_redirectEntry = _addPatternRedirectEntry();

		RedirectTestUtil.withRegularUser(
			(user, role) -> {
				RoleTestUtil.addResourcePermission(
					role, RedirectEntry.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(TestPropsValues.getCompanyId()),
					ActionKeys.UPDATE);

				_redirectEntry = _redirectEntryService.updatePriority(
					_redirectEntry.getRedirectEntryId(), 0);

				Assert.assertEquals(0, _redirectEntry.getPriority());
			});
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	public void testUpdatePriorityWithoutPermissions() throws Exception {
		_redirectEntry = _addPatternRedirectEntry();

		RedirectTestUtil.withRegularUser(
			(user, role) -> _redirectEntryService.updatePriority(
				_redirectEntry.getRedirectEntryId(),
				RandomTestUtil.randomInt()));
	}

	@Test
	public void testUpdateRedirectEntryWithPermissions() throws Exception {
		_redirectEntry = _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), "destinationURL", null, false, "sourceURL",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		RedirectEntry patternRedirectEntry = _addPatternRedirectEntry();

		RedirectTestUtil.withRegularUser(
			(user, role) -> {
				RoleTestUtil.addResourcePermission(
					role, RedirectEntry.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(TestPropsValues.getCompanyId()),
					ActionKeys.UPDATE);

				_redirectEntry = _redirectEntryService.updateRedirectEntry(
					_redirectEntry.getRedirectEntryId(),
					RandomTestUtil.randomString(), null,
					RandomTestUtil.randomString(),
					RandomTestUtil.randomBoolean(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomBoolean());

				Assert.assertNotNull(_redirectEntry);

				RedirectEntry updatedPatternRedirectEntry =
					_redirectEntryService.updateRedirectEntry(
						patternRedirectEntry.getRedirectEntryId(),
						RandomTestUtil.randomString(), null, true,
						RandomTestUtil.randomString(),
						RedirectEntryConstants.USER_AGENT_BOT);

				Assert.assertTrue(updatedPatternRedirectEntry.isPermanent());
			});
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	@TestInfo("LPD-116171")
	public void testUpdateRedirectEntryWithoutChainedRedirectEntryPermissions()
		throws Exception {

		_destinationRedirectEntry = _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), "groupBaseURL/sourceurl", null, false,
			"destinationsourceurl", RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		RedirectTestUtil.withRegularUser(
			(user, role) -> {
				RoleTestUtil.addResourcePermission(
					role, RedirectConstants.RESOURCE_NAME,
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(TestPropsValues.getCompanyId()),
					ActionKeys.ADD_ENTRY);

				_redirectEntry = _redirectEntryService.addRedirectEntry(
					_group.getGroupId(), "destinationURL", null, false,
					RandomTestUtil.randomString(),
					RedirectEntryConstants.TYPE_ALIAS,
					RedirectEntryConstants.USER_AGENT_ALL,
					ServiceContextTestUtil.getServiceContext(
						_group.getGroupId(), user.getUserId()));

				_redirectEntry = _redirectEntryService.updateRedirectEntry(
					_redirectEntry.getRedirectEntryId(), "destinationURL", null,
					"groupBaseURL", false, "sourceurl", true);
			});
	}

	@Test
	public void testUpdateRedirectEntryWithoutPermissions() throws Exception {
		_redirectEntry = _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), "destinationURL", null, false, "sourceURL",
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());

		RedirectEntry patternRedirectEntry = _addPatternRedirectEntry();

		RedirectTestUtil.withRegularUser(
			(user, role) -> {
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _redirectEntryService.updateRedirectEntry(
						_redirectEntry.getRedirectEntryId(),
						RandomTestUtil.randomString(), null,
						RandomTestUtil.randomString(),
						RandomTestUtil.randomBoolean(),
						RandomTestUtil.randomString(),
						RandomTestUtil.randomBoolean()));
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _redirectEntryService.updateRedirectEntry(
						patternRedirectEntry.getRedirectEntryId(),
						RandomTestUtil.randomString(), null,
						RandomTestUtil.randomBoolean(),
						RandomTestUtil.randomString(),
						RedirectEntryConstants.USER_AGENT_BOT));
			});
	}

	private RedirectEntry _addPatternRedirectEntry() throws Exception {
		return _redirectEntryService.addRedirectEntry(
			_group.getGroupId(), RandomTestUtil.randomString(), null, false,
			RandomTestUtil.randomString(), RedirectEntryConstants.TYPE_PATTERN,
			RedirectEntryConstants.USER_AGENT_ALL,
			ServiceContextTestUtil.getServiceContext());
	}

	@DeleteAfterTestRun
	private RedirectEntry _destinationRedirectEntry;

	@DeleteAfterTestRun
	private Group _group;

	@DeleteAfterTestRun
	private RedirectEntry _redirectEntry;

	@Inject
	private RedirectEntryService _redirectEntryService;

}