/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.price.list.model.CommercePriceList;
import com.liferay.commerce.product.model.CPConfigurationList;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.service.CPConfigurationListLocalService;
import com.liferay.commerce.product.service.CommerceChannelRelLocalService;
import com.liferay.commerce.product.service.CommerceChannelRelService;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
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
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Calendar;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.runner.RunWith;

/**
 * @author Balazs Breier
 */
@RunWith(Arquillian.class)
public class CommerceChannelRelServiceTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(
				TestPropsValues.getCompanyId());

		_commerceChannel = CommerceTestUtil.addCommerceChannel(
			commerceCurrency.getCode());

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			_commerceChannel.getCompanyId(), CommerceChannel.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_commerceChannel.getCommerceChannelId()),
			_role.getRoleId(), new String[] {ActionKeys.UPDATE});

		_user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(_role.getRoleId(), _user);
	}

	@Test
	@TestInfo("LPD-120557")
	public void testAddCommerceChannelRel() throws Exception {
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

			_addCommerceChannelRel(
				CPConfigurationList.class.getName(),
				cpConfigurationList1.getCPConfigurationListId());
			_addCommerceChannelRel(
				CPDefinition.class.getName(),
				cpDefinition1.getCPDefinitionId());

			_assertMustHavePermission(
				commerceCatalog2,
				() -> _addCommerceChannelRel(
					CPConfigurationList.class.getName(),
					cpConfigurationList2.getCPConfigurationListId()));
			_assertMustHavePermission(
				commerceCatalog2,
				() -> _addCommerceChannelRel(
					CPDefinition.class.getName(),
					cpDefinition2.getCPDefinitionId()));
		}

		Assert.assertEquals(
			2,
			_commerceChannelRelLocalService.getCommerceChannelRelsCount(
				_commerceChannel.getCommerceChannelId()));
	}

	@Test
	@TestInfo("LPD-120557")
	public void testAddCommerceChannelRels() throws Exception {
		CommerceCatalog commerceCatalog1 = _addCommerceCatalog(
			ActionKeys.UPDATE);

		CPDefinition cpDefinition1 = CPTestUtil.addCPDefinition(
			commerceCatalog1.getGroupId());

		CommerceCatalog commerceCatalog2 = _addCommerceCatalog();

		CPDefinition cpDefinition2 = CPTestUtil.addCPDefinition(
			commerceCatalog2.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_addCommerceChannelRels(cpDefinition1.getCPDefinitionId());

			_assertMustHavePermission(
				commerceCatalog2,
				() -> _addCommerceChannelRels(
					cpDefinition1.getCPDefinitionId(),
					cpDefinition2.getCPDefinitionId()));
		}

		Assert.assertEquals(
			1,
			_commerceChannelRelLocalService.getCommerceChannelRelsCount(
				_commerceChannel.getCommerceChannelId()));
	}

	@Test
	public void testDeleteCommerceChannelRels() throws Exception {
		long classPK = RandomTestUtil.randomLong();

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(
				TestPropsValues.getCompanyId());

		CommerceChannel commerceChannel = CommerceTestUtil.addCommerceChannel(
			commerceCurrency.getCode());

		_commerceChannelRelLocalService.addCommerceChannelRel(
			CommercePriceList.class.getName(), classPK,
			commerceChannel.getCommerceChannelId(),
			ServiceContextTestUtil.getServiceContext());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceChannelRelService.deleteCommerceChannelRels(
				CommercePriceList.class.getName(), classPK);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			Assert.assertEquals(
				commerceChannel.getCommerceChannelId(),
				principalException.resourceId);
		}

		_resourcePermissionLocalService.setResourcePermissions(
			commerceChannel.getCompanyId(), CommerceChannel.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(commerceChannel.getCommerceChannelId()),
			role.getRoleId(), new String[] {ActionKeys.UPDATE});

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			_commerceChannelRelService.deleteCommerceChannelRels(
				CommercePriceList.class.getName(), classPK);
		}

		Assert.assertEquals(
			0,
			_commerceChannelRelLocalService.getCommerceChannelRelsCount(
				CommercePriceList.class.getName(), classPK));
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

	private void _addCommerceChannelRel(String className, long classPK)
		throws Exception {

		_commerceChannelRelService.addCommerceChannelRel(
			className, classPK, _commerceChannel.getCommerceChannelId(),
			ServiceContextTestUtil.getServiceContext());
	}

	private void _addCommerceChannelRels(long... classPKs) throws Exception {
		_commerceChannelRelService.addCommerceChannelRels(
			CPDefinition.class.getName(), classPKs,
			_commerceChannel.getCommerceChannelId(),
			ServiceContextTestUtil.getServiceContext());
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

	private CommerceChannel _commerceChannel;

	@Inject
	private CommerceChannelRelLocalService _commerceChannelRelLocalService;

	@Inject
	private CommerceChannelRelService _commerceChannelRelService;

	@Inject
	private CPConfigurationListLocalService _cpConfigurationListLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private Role _role;
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}