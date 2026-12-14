/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CPDefinitionOptionRel;
import com.liferay.commerce.product.model.CPDefinitionOptionValueRel;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.commerce.product.model.CPOption;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.service.CPDefinitionOptionValueRelLocalService;
import com.liferay.commerce.product.service.CPDefinitionOptionValueRelService;
import com.liferay.commerce.product.service.CommerceCatalogLocalService;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class CPDefinitionOptionValueRelServiceTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_serviceContext = ServiceContextTestUtil.getServiceContext();

		_commerceCatalog = _commerceCatalogLocalService.addCommerceCatalog(
			null, RandomTestUtil.randomString(), null,
			LocaleUtil.US.getDisplayLanguage(), _serviceContext);

		CPDefinition cpDefinition = CPTestUtil.addCPDefinition(
			_commerceCatalog.getGroupId());

		CPOption cpOption = CPTestUtil.addCPOption(
			_commerceCatalog.getGroupId(),
			CPTestUtil.getDefaultCommerceOptionTypeKey(false), false);

		_cpDefinitionOptionRel = CPTestUtil.addCPDefinitionOptionRel(
			_commerceCatalog.getGroupId(), cpDefinition.getCPDefinitionId(),
			cpOption.getCPOptionId());

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), CommerceCatalog.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_commerceCatalog.getCommerceCatalogId()),
			_role.getRoleId(), new String[] {ActionKeys.VIEW});

		_user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(_role.getRoleId(), _user);
	}

	@Test
	@TestInfo({"LPD-119787", "LPD-121201"})
	public void testAddCPDefinitionOptionValueRel() throws Exception {
		_testAddCPDefinitionOptionValueRel();
		_testAddCPDefinitionOptionValueRelWithCPInstance();
	}

	@Test
	@TestInfo("LPD-119787")
	public void testDeleteCPDefinitionOptionValueRel() throws Exception {
		CPDefinitionOptionValueRel cpDefinitionOptionValueRel =
			_addCPDefinitionOptionValueRel();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() ->
						_cpDefinitionOptionValueRelService.
							deleteCPDefinitionOptionValueRel(
								cpDefinitionOptionValueRel.
									getCPDefinitionOptionValueRelId()));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.UPDATE}, principalException.actionId);
		}

		_setResourcePermissions(ActionKeys.UPDATE);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_cpDefinitionOptionValueRelService.deleteCPDefinitionOptionValueRel(
				cpDefinitionOptionValueRel.getCPDefinitionOptionValueRelId());
		}
	}

	@Test
	@TestInfo("LPD-119787")
	public void testGetOrAddEmptyCPDefinitionOptionValueRel() throws Exception {
		String externalReferenceCode = RandomTestUtil.randomString();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user);
			SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() ->
						_cpDefinitionOptionValueRelService.
							getOrAddEmptyCPDefinitionOptionValueRel(
								externalReferenceCode,
								_cpDefinitionOptionRel.
									getCPDefinitionOptionRelId(),
								externalReferenceCode));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.UPDATE}, principalException.actionId);
		}

		_setResourcePermissions(ActionKeys.UPDATE);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user);
			SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			Assert.assertNotNull(
				_cpDefinitionOptionValueRelService.
					getOrAddEmptyCPDefinitionOptionValueRel(
						externalReferenceCode,
						_cpDefinitionOptionRel.getCPDefinitionOptionRelId(),
						externalReferenceCode));
		}
	}

	private CPDefinitionOptionValueRel _addCPDefinitionOptionValueRel()
		throws Exception {

		return _cpDefinitionOptionValueRelLocalService.
			addCPDefinitionOptionValueRel(
				null, _cpDefinitionOptionRel.getCPDefinitionOptionRelId(),
				RandomTestUtil.randomString(),
				RandomTestUtil.randomLocaleStringMap(),
				RandomTestUtil.randomDouble(), _serviceContext);
	}

	private CPDefinitionOptionValueRel _addCPDefinitionOptionValueRel(
			CPDefinitionOptionRel cpDefinitionOptionRel, CPInstance cpInstance)
		throws Exception {

		return _cpDefinitionOptionValueRelService.addCPDefinitionOptionValueRel(
			null, cpDefinitionOptionRel.getCPDefinitionOptionRelId(),
			cpInstance.getCPInstanceId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomLocaleStringMap(), false, null,
			RandomTestUtil.randomDouble(), null, StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(
				cpDefinitionOptionRel.getGroupId()));
	}

	private void _setResourcePermissions(String actionId) throws Exception {
		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), CommerceCatalog.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_commerceCatalog.getCommerceCatalogId()),
			_role.getRoleId(), new String[] {ActionKeys.VIEW, actionId});
	}

	private void _testAddCPDefinitionOptionValueRel() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() ->
						_cpDefinitionOptionValueRelService.
							addCPDefinitionOptionValueRel(
								null,
								_cpDefinitionOptionRel.
									getCPDefinitionOptionRelId(),
								RandomTestUtil.randomString(),
								RandomTestUtil.randomLocaleStringMap(),
								RandomTestUtil.randomDouble(),
								_serviceContext));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.UPDATE}, principalException.actionId);
		}

		_setResourcePermissions(ActionKeys.UPDATE);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertNotNull(
				_cpDefinitionOptionValueRelService.
					addCPDefinitionOptionValueRel(
						null,
						_cpDefinitionOptionRel.getCPDefinitionOptionRelId(),
						RandomTestUtil.randomString(),
						RandomTestUtil.randomLocaleStringMap(),
						RandomTestUtil.randomDouble(), _serviceContext));
		}
	}

	private void _testAddCPDefinitionOptionValueRelWithCPInstance()
		throws Exception {

		_setResourcePermissions(ActionKeys.UPDATE);

		CPDefinition cpDefinition = CPTestUtil.addCPDefinition(
			_commerceCatalog.getGroupId());

		CPDefinitionOptionRel cpDefinitionOptionRel =
			CPTestUtil.addCPDefinitionOptionRel(
				_commerceCatalog.getGroupId(), cpDefinition.getCPDefinitionId(),
				false, 0);

		CPInstance cpInstance1 = CPTestUtil.addCPInstanceFromCatalog(
			_commerceCatalog.getGroupId());

		CommerceCatalog commerceCatalog =
			_commerceCatalogLocalService.addCommerceCatalog(
				null, RandomTestUtil.randomString(), null,
				LocaleUtil.US.getDisplayLanguage(), _serviceContext);

		CPInstance cpInstance2 = CPTestUtil.addCPInstanceFromCatalog(
			commerceCatalog.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			CPDefinitionOptionValueRel cpDefinitionOptionValueRel =
				_addCPDefinitionOptionValueRel(
					cpDefinitionOptionRel, cpInstance1);

			Assert.assertEquals(
				cpInstance1.getCPInstanceUuid(),
				cpDefinitionOptionValueRel.getCPInstanceUuid());

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _addCPDefinitionOptionValueRel(
						cpDefinitionOptionRel, cpInstance2));

			Assert.assertEquals(
				commerceCatalog.getCommerceCatalogId(),
				principalException.resourceId);
		}
	}

	private CommerceCatalog _commerceCatalog;

	@Inject
	private CommerceCatalogLocalService _commerceCatalogLocalService;

	private CPDefinitionOptionRel _cpDefinitionOptionRel;

	@Inject
	private CPDefinitionOptionValueRelLocalService
		_cpDefinitionOptionValueRelLocalService;

	@Inject
	private CPDefinitionOptionValueRelService
		_cpDefinitionOptionValueRelService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private Role _role;
	private ServiceContext _serviceContext;
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}