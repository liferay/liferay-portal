/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.type.grouped.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.service.CommerceCatalogLocalService;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.product.type.grouped.constants.GroupedCPTypeConstants;
import com.liferay.commerce.product.type.grouped.model.CPDefinitionGroupedEntry;
import com.liferay.commerce.product.type.grouped.service.CPDefinitionGroupedEntryLocalService;
import com.liferay.commerce.product.type.grouped.service.CPDefinitionGroupedEntryService;
import com.liferay.commerce.product.type.simple.constants.SimpleCPTypeConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.runner.RunWith;

/**
 * @author Andrea Sbarra
 */
@RunWith(Arquillian.class)
public class CPDefinitionGroupedEntryServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_commerceCatalog1 = _addCommerceCatalog();
		_commerceCatalog2 = _addCommerceCatalog();

		CPDefinition cpDefinition = CPTestUtil.addCPDefinitionFromCatalog(
			_commerceCatalog1.getGroupId(), SimpleCPTypeConstants.NAME, true,
			true);

		_cpDefinitionGroupedEntry1 = _addCPDefinitionGroupedEntry(
			_commerceCatalog1, cpDefinition);
		_cpDefinitionGroupedEntry2 = _addCPDefinitionGroupedEntry(
			_commerceCatalog2, cpDefinition);

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			_commerceCatalog1.getCompanyId(), CommerceCatalog.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_commerceCatalog1.getCommerceCatalogId()),
			_role.getRoleId(),
			new String[] {ActionKeys.UPDATE, ActionKeys.VIEW});

		_user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(_role.getRoleId(), _user);
	}

	@Test
	@TestInfo("LPD-121315")
	public void testGetCPDefinitionGroupedEntry() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertEquals(
				_cpDefinitionGroupedEntry1,
				_cpDefinitionGroupedEntryService.getCPDefinitionGroupedEntry(
					_cpDefinitionGroupedEntry1.
						getCPDefinitionGroupedEntryId()));

			_assertMustHavePermission(
				_commerceCatalog2,
				() ->
					_cpDefinitionGroupedEntryService.
						getCPDefinitionGroupedEntry(
							_cpDefinitionGroupedEntry2.
								getCPDefinitionGroupedEntryId()));
		}
	}

	@Test
	@TestInfo("LPD-121315")
	public void testUpdateCPDefinitionGroupedEntry() throws Exception {
		int quantity = RandomTestUtil.randomInt();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			CPDefinitionGroupedEntry cpDefinitionGroupedEntry =
				_cpDefinitionGroupedEntryService.updateCPDefinitionGroupedEntry(
					_cpDefinitionGroupedEntry1.getCPDefinitionGroupedEntryId(),
					0, quantity);

			Assert.assertEquals(
				quantity, cpDefinitionGroupedEntry.getQuantity());

			_assertMustHavePermission(
				_commerceCatalog2,
				() ->
					_cpDefinitionGroupedEntryService.
						updateCPDefinitionGroupedEntry(
							_cpDefinitionGroupedEntry2.
								getCPDefinitionGroupedEntryId(),
							0, quantity));
		}

		CPDefinitionGroupedEntry cpDefinitionGroupedEntry =
			_cpDefinitionGroupedEntryLocalService.getCPDefinitionGroupedEntry(
				_cpDefinitionGroupedEntry2.getCPDefinitionGroupedEntryId());

		Assert.assertEquals(
			_cpDefinitionGroupedEntry2.getQuantity(),
			cpDefinitionGroupedEntry.getQuantity());
	}

	private CPDefinitionGroupedEntry _addCPDefinitionGroupedEntry(
			CommerceCatalog commerceCatalog, CPDefinition entryCPDefinition)
		throws Exception {

		CPDefinition cpDefinition = CPTestUtil.addCPDefinitionFromCatalog(
			commerceCatalog.getGroupId(), GroupedCPTypeConstants.NAME, true,
			true);

		return _cpDefinitionGroupedEntryService.addCPDefinitionGroupedEntry(
			cpDefinition.getCPDefinitionId(), entryCPDefinition.getCProductId(),
			0, 1,
			ServiceContextTestUtil.getServiceContext(
				commerceCatalog.getGroupId()));
	}

	private CommerceCatalog _addCommerceCatalog() throws Exception {
		return _commerceCatalogLocalService.addCommerceCatalog(
			null, RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			LocaleUtil.US.getDisplayLanguage(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));
	}

	private void _assertMustHavePermission(
		CommerceCatalog commerceCatalog, ThrowingRunnable throwingRunnable) {

		PrincipalException.MustHavePermission principalException =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class, throwingRunnable);

		Assert.assertEquals(
			commerceCatalog.getCommerceCatalogId(),
			principalException.resourceId);
	}

	private CommerceCatalog _commerceCatalog1;
	private CommerceCatalog _commerceCatalog2;

	@Inject
	private CommerceCatalogLocalService _commerceCatalogLocalService;

	private CPDefinitionGroupedEntry _cpDefinitionGroupedEntry1;
	private CPDefinitionGroupedEntry _cpDefinitionGroupedEntry2;

	@Inject
	private CPDefinitionGroupedEntryLocalService
		_cpDefinitionGroupedEntryLocalService;

	@Inject
	private CPDefinitionGroupedEntryService _cpDefinitionGroupedEntryService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private Role _role;
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}