/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.product.exception.CPConfigurationEntryClassPKException;
import com.liferay.commerce.product.model.CPConfigurationEntry;
import com.liferay.commerce.product.model.CPConfigurationList;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.service.CPConfigurationEntryService;
import com.liferay.commerce.product.service.CPConfigurationListLocalService;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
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
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.CalendarFactoryUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.math.BigDecimal;

import java.util.Calendar;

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
public class CPConfigurationEntryServiceTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		_user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(_role.getRoleId(), _user);
	}

	@Test
	@TestInfo("LPD-120752")
	public void testAddCPConfigurationEntry() throws Exception {
		CommerceCatalog commerceCatalog1 = _addCommerceCatalog(
			ActionKeys.UPDATE);

		CPConfigurationList cpConfigurationList1 = _addCPConfigurationList(
			commerceCatalog1.getGroupId());
		CPDefinition cpDefinition1 = CPTestUtil.addCPDefinition(
			commerceCatalog1.getGroupId());

		CommerceCatalog commerceCatalog2 = _addCommerceCatalog();

		CPConfigurationList cpConfigurationList2 = _addCPConfigurationList(
			commerceCatalog2.getGroupId());
		CPDefinition cpDefinition2 = CPTestUtil.addCPDefinition(
			commerceCatalog2.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			CPConfigurationEntry cpConfigurationEntry =
				_addCPConfigurationEntry(
					commerceCatalog1.getGroupId(), CPDefinition.class,
					cpDefinition1.getCPDefinitionId(), cpConfigurationList1);

			Assert.assertEquals(
				cpDefinition1.getCPDefinitionId(),
				cpConfigurationEntry.getClassPK());
			Assert.assertEquals(
				cpConfigurationList1.getCPConfigurationListId(),
				cpConfigurationEntry.getCPConfigurationListId());

			_assertMustHavePermission(
				commerceCatalog2,
				() -> _addCPConfigurationEntry(
					commerceCatalog1.getGroupId(), CPDefinition.class,
					cpDefinition1.getCPDefinitionId(), cpConfigurationList2));
			_assertMustHavePermission(
				commerceCatalog2,
				() -> _addCPConfigurationEntry(
					commerceCatalog1.getGroupId(), CPDefinition.class,
					cpDefinition2.getCPDefinitionId(), cpConfigurationList1));

			Assert.assertThrows(
				CPConfigurationEntryClassPKException.class,
				() -> _addCPConfigurationEntry(
					commerceCatalog1.getGroupId(), CPConfigurationList.class,
					cpConfigurationList2.getCPConfigurationListId(),
					cpConfigurationList1));
		}
	}

	private CPConfigurationEntry _addCPConfigurationEntry(
			long groupId, Class<?> clazz, long classPK,
			CPConfigurationList cpConfigurationList)
		throws Exception {

		return _cpConfigurationEntryService.addCPConfigurationEntry(
			RandomTestUtil.randomString(), groupId,
			_portal.getClassNameId(clazz), classPK,
			cpConfigurationList.getCPConfigurationListId(), 0, "123.00", true,
			0, "cpde", 1.0, true, true, true, 1.0, "lowstoc", BigDecimal.TEN,
			BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, true, true, 1.0,
			true, true, 1.0, 1.0);
	}

	private CPConfigurationList _addCPConfigurationList(long groupId)
		throws Exception {

		Calendar calendar = CalendarFactoryUtil.getCalendar();

		return _cpConfigurationListLocalService.addCPConfigurationList(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(), groupId,
			0, false, RandomTestUtil.randomString(),
			RandomTestUtil.randomDouble(), calendar.get(Calendar.MONTH),
			calendar.get(Calendar.DATE), calendar.get(Calendar.YEAR),
			calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE),
			0, 0, 0, 0, 0, true,
			ServiceContextTestUtil.getServiceContext(groupId));
	}

	private CommerceCatalog _addCommerceCatalog(String... actionIds)
		throws Exception {

		CommerceCatalog commerceCatalog = CommerceTestUtil.addCommerceCatalog(
			TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
			TestPropsValues.getUserId(), RandomTestUtil.randomString());

		if (actionIds.length > 0) {
			_resourcePermissionLocalService.setResourcePermissions(
				commerceCatalog.getCompanyId(), CommerceCatalog.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(commerceCatalog.getCommerceCatalogId()),
				_role.getRoleId(), actionIds);
		}

		return commerceCatalog;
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

	@Inject
	private CPConfigurationEntryService _cpConfigurationEntryService;

	@Inject
	private CPConfigurationListLocalService _cpConfigurationListLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private Role _role;
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}