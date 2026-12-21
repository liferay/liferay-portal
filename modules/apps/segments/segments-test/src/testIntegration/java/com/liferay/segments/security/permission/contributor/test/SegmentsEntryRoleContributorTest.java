/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.security.permission.contributor.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.OrganizationTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.segments.SegmentsEntryRetriever;
import com.liferay.segments.configuration.provider.SegmentsConfigurationProvider;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.constants.SegmentsWebKeys;
import com.liferay.segments.criteria.Criteria;
import com.liferay.segments.criteria.CriteriaSerializer;
import com.liferay.segments.criteria.contributor.SegmentsCriteriaContributor;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.model.SegmentsEntryRole;
import com.liferay.segments.service.SegmentsEntryLocalService;
import com.liferay.segments.service.SegmentsEntryRoleLocalService;
import com.liferay.segments.test.util.SegmentsTestUtil;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Drew Brokke
 */
@RunWith(Arquillian.class)
public class SegmentsEntryRoleContributorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testContribute() throws Exception {
		_testContribute();
		_testContributeInSimulationMode();
		_testContributeWhenDeletingSegmentsEntry();
		_testContributeWhenDeletingSegmentsEntryRole();
		_testContributeWhenDeletingSiteRole();
		_testContributeWithAudiencesEntrySegmentsEntry();
		_testContributeWithCachedSegmentsEntryId();
		_testContributeWithDisabledConfiguration();
		_testContributeWithOrganizationSegmentsEntry();
	}

	private SegmentsEntry _addSegmentsEntry(
			Group group, Organization organization)
		throws Exception {

		Criteria criteria = new Criteria();

		_userOrganizationSegmentsCriteriaContributor.contribute(
			criteria,
			String.format(
				"(organizationId eq '%s')", organization.getOrganizationId()),
			Criteria.Conjunction.AND);

		return SegmentsTestUtil.addSegmentsEntry(
			group.getGroupId(), CriteriaSerializer.serialize(criteria));
	}

	private SegmentsEntry _addSegmentsEntry(Group group, User user)
		throws Exception {

		return SegmentsTestUtil.addSegmentsEntry(
			group.getGroupId(),
			JSONUtil.put(
				"criteria",
				JSONUtil.put(
					"user",
					JSONUtil.put(
						"conjunction", "and"
					).put(
						"filterString",
						String.format("(lastName eq '%s')", user.getLastName())
					).put(
						"typeValue", "model"
					))
			).toString());
	}

	private Role _addSegmentsEntrySiteRole(
			Group group, SegmentsEntry segmentsEntry, User user)
		throws Exception {

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_SITE);

		_resourcePermissionLocalService.addResourcePermission(
			group.getCompanyId(), Group.class.getName(),
			ResourceConstants.SCOPE_GROUP, String.valueOf(group.getGroupId()),
			role.getRoleId(), ActionKeys.UPDATE);

		PermissionChecker permissionChecker =
			PermissionCheckerFactoryUtil.create(user);

		Assert.assertFalse(
			permissionChecker.hasPermission(
				group.getGroupId(), Group.class.getName(), group.getGroupId(),
				ActionKeys.UPDATE));

		_segmentsEntryRoleLocalService.setSegmentsEntrySiteRoles(
			segmentsEntry.getSegmentsEntryId(), new long[] {role.getRoleId()},
			ServiceContextTestUtil.getServiceContext());

		permissionChecker = PermissionCheckerFactoryUtil.create(user);

		Assert.assertTrue(
			permissionChecker.hasPermission(
				group.getGroupId(), Group.class.getName(), group.getGroupId(),
				ActionKeys.UPDATE));

		return role;
	}

	private MockHttpServletRequest _setUpMockHttpServletRequest(
			Group group, User user)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.USER, user);

		serviceContext.setRequest(mockHttpServletRequest);

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		return mockHttpServletRequest;
	}

	private void _testContribute() throws Exception {
		_withConfiguration(
			true,
			() -> {
				Group group = GroupTestUtil.addGroup();
				User user = UserTestUtil.addUser();

				_setUpMockHttpServletRequest(group, user);

				String actionKey = ActionKeys.DELETE;
				Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

				_resourcePermissionLocalService.addResourcePermission(
					group.getCompanyId(), Organization.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(group.getCompanyId()), role.getRoleId(),
					actionKey);

				SegmentsEntry segmentsEntry = _addSegmentsEntry(group, user);

				Organization organization =
					OrganizationTestUtil.addOrganization();

				PermissionChecker permissionChecker =
					PermissionCheckerFactoryUtil.create(user);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						group.getGroupId(), Organization.class.getName(),
						organization.getOrganizationId(), actionKey));

				_segmentsEntryRoleLocalService.addSegmentsEntryRole(
					segmentsEntry.getSegmentsEntryId(), role.getRoleId(),
					ServiceContextTestUtil.getServiceContext());

				permissionChecker = PermissionCheckerFactoryUtil.create(user);

				Assert.assertTrue(
					permissionChecker.hasPermission(
						group.getGroupId(), Organization.class.getName(),
						organization.getOrganizationId(), actionKey));
			});
	}

	private void _testContributeInSimulationMode() throws Exception {
		_withConfiguration(
			true,
			() -> {
				Group group = GroupTestUtil.addGroup();
				User user = UserTestUtil.addUser();

				MockHttpServletRequest mockHttpServletRequest =
					_setUpMockHttpServletRequest(group, user);

				String actionKey = ActionKeys.DELETE;
				Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

				_resourcePermissionLocalService.addResourcePermission(
					group.getCompanyId(), Organization.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(group.getCompanyId()), role.getRoleId(),
					actionKey);

				SegmentsEntry segmentsEntry = _addSegmentsEntry(
					group, TestPropsValues.getUser());

				_segmentsEntryRoleLocalService.addSegmentsEntryRole(
					segmentsEntry.getSegmentsEntryId(), role.getRoleId(),
					ServiceContextTestUtil.getServiceContext());

				mockHttpServletRequest.setParameter(
					"p_l_mode", Constants.PREVIEW);
				mockHttpServletRequest.setParameter(
					"segmentsEntryId",
					String.valueOf(segmentsEntry.getSegmentsEntryId()));

				PermissionChecker permissionChecker =
					PermissionThreadLocal.getPermissionChecker();

				PermissionThreadLocal.setPermissionChecker(
					PermissionCheckerFactoryUtil.create(
						TestPropsValues.getUser()));

				try {
					Assert.assertTrue(
						ArrayUtil.contains(
							_segmentsEntryRetriever.getSegmentsEntryIds(
								group.getGroupId(), user.getUserId(), null),
							segmentsEntry.getSegmentsEntryId()));
				}
				finally {
					PermissionThreadLocal.setPermissionChecker(
						permissionChecker);
				}

				Organization organization =
					OrganizationTestUtil.addOrganization();

				PermissionChecker userPermissionChecker =
					PermissionCheckerFactoryUtil.create(user);

				Assert.assertFalse(
					userPermissionChecker.hasPermission(
						group.getGroupId(), Organization.class.getName(),
						organization.getOrganizationId(), actionKey));

				Assert.assertNull(
					mockHttpServletRequest.getAttribute(
						SegmentsWebKeys.SEGMENTS_ENTRY_IDS));
			});
	}

	private void _testContributeWhenDeletingSegmentsEntry() throws Exception {
		_withConfiguration(
			true,
			() -> {
				Group group = GroupTestUtil.addGroup();
				User user = UserTestUtil.addUser();

				_setUpMockHttpServletRequest(group, user);

				SegmentsEntry segmentsEntry = _addSegmentsEntry(group, user);

				_addSegmentsEntrySiteRole(group, segmentsEntry, user);

				_segmentsEntryLocalService.deleteSegmentsEntry(
					segmentsEntry.getSegmentsEntryId());

				PermissionChecker permissionChecker =
					PermissionCheckerFactoryUtil.create(user);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						group.getGroupId(), Group.class.getName(),
						group.getGroupId(), ActionKeys.UPDATE));
			});
	}

	private void _testContributeWhenDeletingSegmentsEntryRole()
		throws Exception {

		_withConfiguration(
			true,
			() -> {
				Group group = GroupTestUtil.addGroup();
				User user = UserTestUtil.addUser();

				_setUpMockHttpServletRequest(group, user);

				SegmentsEntry segmentsEntry = _addSegmentsEntry(group, user);

				_addSegmentsEntrySiteRole(group, segmentsEntry, user);

				_segmentsEntryRoleLocalService.setSegmentsEntrySiteRoles(
					segmentsEntry.getSegmentsEntryId(), new long[0],
					ServiceContextTestUtil.getServiceContext());

				PermissionChecker permissionChecker =
					PermissionCheckerFactoryUtil.create(user);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						group.getGroupId(), Group.class.getName(),
						group.getGroupId(), ActionKeys.UPDATE));
			});
	}

	private void _testContributeWhenDeletingSiteRole() throws Exception {
		_withConfiguration(
			true,
			() -> {
				Group group = GroupTestUtil.addGroup();
				User user = UserTestUtil.addUser();

				_setUpMockHttpServletRequest(group, user);

				SegmentsEntry segmentsEntry = _addSegmentsEntry(group, user);

				Role role = _addSegmentsEntrySiteRole(
					group, segmentsEntry, user);

				_roleLocalService.deleteRole(role.getRoleId());

				PermissionChecker permissionChecker =
					PermissionCheckerFactoryUtil.create(user);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						group.getGroupId(), Group.class.getName(),
						group.getGroupId(), ActionKeys.UPDATE));
			});
	}

	private void _testContributeWithAudiencesEntrySegmentsEntry()
		throws Exception {

		_withConfiguration(
			true,
			() -> {
				Group group = GroupTestUtil.addGroup();
				User user = UserTestUtil.addUser();

				MockHttpServletRequest mockHttpServletRequest =
					_setUpMockHttpServletRequest(group, user);

				String actionKey = ActionKeys.DELETE;
				Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

				_resourcePermissionLocalService.addResourcePermission(
					group.getCompanyId(), Organization.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(group.getCompanyId()), role.getRoleId(),
					actionKey);

				SegmentsEntry audiencesEntrySegmentsEntry =
					SegmentsTestUtil.addSegmentsEntry(
						RandomTestUtil.randomString(),
						RandomTestUtil.randomString(),
						RandomTestUtil.randomString(), null,
						SegmentsEntryConstants.SOURCE_AUDIENCES_ENTRY,
						ServiceContextTestUtil.getServiceContext(
							group.getGroupId()));

				SegmentsEntryRole segmentsEntryRole =
					_segmentsEntryRoleLocalService.createSegmentsEntryRole(
						RandomTestUtil.nextLong());

				segmentsEntryRole.setCompanyId(group.getCompanyId());
				segmentsEntryRole.setSegmentsEntryId(
					audiencesEntrySegmentsEntry.getSegmentsEntryId());
				segmentsEntryRole.setRoleId(role.getRoleId());

				_segmentsEntryRoleLocalService.addSegmentsEntryRole(
					segmentsEntryRole);

				SegmentsEntry segmentsEntry = _addSegmentsEntry(group, user);

				_segmentsEntryRoleLocalService.addSegmentsEntryRole(
					segmentsEntry.getSegmentsEntryId(), role.getRoleId(),
					ServiceContextTestUtil.getServiceContext());

				mockHttpServletRequest.setAttribute(
					SegmentsWebKeys.SEGMENTS_ENTRY_IDS,
					new long[] {segmentsEntry.getSegmentsEntryId()});

				Organization organization =
					OrganizationTestUtil.addOrganization();

				PermissionChecker permissionChecker =
					PermissionCheckerFactoryUtil.create(user);

				Assert.assertTrue(
					permissionChecker.hasPermission(
						group.getGroupId(), Organization.class.getName(),
						organization.getOrganizationId(), actionKey));

				mockHttpServletRequest.setAttribute(
					SegmentsWebKeys.SEGMENTS_ENTRY_IDS,
					new long[] {
						audiencesEntrySegmentsEntry.getSegmentsEntryId()
					});

				permissionChecker = PermissionCheckerFactoryUtil.create(user);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						group.getGroupId(), Organization.class.getName(),
						organization.getOrganizationId(), actionKey));
			});
	}

	private void _testContributeWithCachedSegmentsEntryId() throws Exception {
		_withConfiguration(
			true,
			() -> {
				Group group = GroupTestUtil.addGroup();
				User user = UserTestUtil.addUser();

				MockHttpServletRequest mockHttpServletRequest =
					_setUpMockHttpServletRequest(group, user);

				String actionKey = ActionKeys.DELETE;
				Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

				_resourcePermissionLocalService.addResourcePermission(
					group.getCompanyId(), Organization.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(group.getCompanyId()), role.getRoleId(),
					actionKey);

				SegmentsEntry segmentsEntry = _addSegmentsEntry(group, user);

				Organization organization =
					OrganizationTestUtil.addOrganization();

				PermissionChecker permissionChecker =
					PermissionCheckerFactoryUtil.create(user);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						group.getGroupId(), Organization.class.getName(),
						organization.getOrganizationId(), actionKey));

				_segmentsEntryRoleLocalService.addSegmentsEntryRole(
					segmentsEntry.getSegmentsEntryId(), role.getRoleId(),
					ServiceContextTestUtil.getServiceContext());

				mockHttpServletRequest.setAttribute(
					SegmentsWebKeys.SEGMENTS_ENTRY_IDS,
					new long[] {RandomTestUtil.randomLong()});

				permissionChecker = PermissionCheckerFactoryUtil.create(user);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						group.getGroupId(), Organization.class.getName(),
						organization.getOrganizationId(), actionKey));
			});
	}

	private void _testContributeWithDisabledConfiguration() throws Exception {
		_withConfiguration(
			false,
			() -> {
				Group group = GroupTestUtil.addGroup();
				User user = UserTestUtil.addUser();

				_setUpMockHttpServletRequest(group, user);

				String actionKey = ActionKeys.DELETE;
				Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

				_resourcePermissionLocalService.addResourcePermission(
					group.getCompanyId(), Organization.class.getName(),
					ResourceConstants.SCOPE_COMPANY,
					String.valueOf(group.getCompanyId()), role.getRoleId(),
					actionKey);

				SegmentsEntry segmentsEntry = _addSegmentsEntry(group, user);

				_segmentsEntryRoleLocalService.addSegmentsEntryRole(
					segmentsEntry.getSegmentsEntryId(), role.getRoleId(),
					ServiceContextTestUtil.getServiceContext());

				Organization organization =
					OrganizationTestUtil.addOrganization();

				PermissionChecker permissionChecker =
					PermissionCheckerFactoryUtil.create(user);

				Assert.assertFalse(
					permissionChecker.hasPermission(
						group.getGroupId(), Organization.class.getName(),
						organization.getOrganizationId(), actionKey));
			});
	}

	private void _testContributeWithOrganizationSegmentsEntry()
		throws Exception {

		_withConfiguration(
			true,
			() -> {
				Group group = GroupTestUtil.addGroup();
				User user = UserTestUtil.addUser();

				_setUpMockHttpServletRequest(group, user);

				PermissionChecker permissionChecker =
					PermissionThreadLocal.getPermissionChecker();

				try {
					String actionKey = ActionKeys.DELETE;
					Role role = RoleTestUtil.addRole(
						RoleConstants.TYPE_REGULAR);

					_resourcePermissionLocalService.addResourcePermission(
						group.getCompanyId(), Organization.class.getName(),
						ResourceConstants.SCOPE_COMPANY,
						String.valueOf(group.getCompanyId()), role.getRoleId(),
						actionKey);

					Organization organization =
						OrganizationTestUtil.addOrganization();

					UserTestUtil.addUserGroupRole(
						user.getUserId(), organization.getGroupId(),
						RoleConstants.ORGANIZATION_USER);

					_userLocalService.addOrganizationUsers(
						organization.getOrganizationId(),
						new long[] {user.getUserId()});

					SegmentsEntry segmentsEntry = _addSegmentsEntry(
						group, organization);

					_groupLocalService.addOrganizationGroup(
						organization.getOrganizationId(), group.getGroupId());

					_segmentsEntryRoleLocalService.addSegmentsEntryRole(
						segmentsEntry.getSegmentsEntryId(), role.getRoleId(),
						ServiceContextTestUtil.getServiceContext());

					PermissionChecker userPermissionChecker =
						PermissionCheckerFactoryUtil.create(user);

					PermissionThreadLocal.setPermissionChecker(
						userPermissionChecker);

					Assert.assertTrue(
						userPermissionChecker.hasPermission(
							group.getGroupId(), Organization.class.getName(),
							organization.getOrganizationId(), actionKey));
				}
				finally {
					PermissionThreadLocal.setPermissionChecker(
						permissionChecker);
				}
			});
	}

	private void _withConfiguration(
			boolean roleSegmentationEnabled,
			UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"com.liferay.segments.configuration." +
							"SegmentsCompanyConfiguration",
						HashMapDictionaryBuilder.<String, Object>put(
							"roleSegmentationEnabled", roleSegmentationEnabled
						).put(
							"segmentationEnabled", true
						).build());
			ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.segments.configuration.SegmentsConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"roleSegmentationEnabled", roleSegmentationEnabled
					).put(
						"segmentationEnabled", true
					).build())) {

			_segmentsConfigurationProvider.clearSegmentsCompanyConfigurations();

			unsafeRunnable.run();
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SegmentsConfigurationProvider _segmentsConfigurationProvider;

	@Inject
	private SegmentsEntryLocalService _segmentsEntryLocalService;

	@Inject
	private SegmentsEntryRetriever _segmentsEntryRetriever;

	@Inject
	private SegmentsEntryRoleLocalService _segmentsEntryRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

	@Inject(
		filter = "segments.criteria.contributor.key=user-organization",
		type = SegmentsCriteriaContributor.class
	)
	private SegmentsCriteriaContributor
		_userOrganizationSegmentsCriteriaContributor;

}