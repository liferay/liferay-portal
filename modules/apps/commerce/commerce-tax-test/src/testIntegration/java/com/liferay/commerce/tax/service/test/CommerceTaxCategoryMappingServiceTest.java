/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.tax.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.tax.exception.NoSuchTaxMethodException;
import com.liferay.commerce.tax.model.CommerceTaxCategoryMapping;
import com.liferay.commerce.tax.model.CommerceTaxMethod;
import com.liferay.commerce.tax.service.CommerceTaxCategoryMappingLocalService;
import com.liferay.commerce.tax.service.CommerceTaxCategoryMappingService;
import com.liferay.commerce.test.util.CommerceTaxTestUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Andrea Sbarra
 */
@RunWith(Arquillian.class)
public class CommerceTaxCategoryMappingServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		Group group = GroupTestUtil.addGroup();

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(group.getCompanyId());

		_commerceChannel1 = CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency.getCode());

		_commerceTaxMethod1 = CommerceTaxTestUtil.addFixedTaxCommerceTaxMethod(
			TestPropsValues.getUserId(), _commerceChannel1.getGroupId(), true);

		_commerceChannel2 = CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency.getCode());

		_commerceTaxMethod2 = CommerceTaxTestUtil.addFixedTaxCommerceTaxMethod(
			TestPropsValues.getUserId(), _commerceChannel2.getGroupId(), true);

		_cpTaxCategoryId = CommerceTaxTestUtil.addTaxCategoryId(
			group.getGroupId());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			role.getCompanyId(), CommerceChannel.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_commerceChannel1.getCommerceChannelId()),
			role.getRoleId(), new String[] {ActionKeys.UPDATE});

		_user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), _user.getUserId());
	}

	@Test
	public void testAddCommerceTaxCategoryMapping() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertNotNull(
				_commerceTaxCategoryMappingService.
					addCommerceTaxCategoryMapping(
						RandomTestUtil.randomString(),
						_commerceChannel1.getGroupId(),
						_commerceTaxMethod1.getCommerceTaxMethodId(),
						_cpTaxCategoryId));
			Assert.assertThrows(
				NoSuchTaxMethodException.class,
				() ->
					_commerceTaxCategoryMappingService.
						addCommerceTaxCategoryMapping(
							RandomTestUtil.randomString(),
							_commerceChannel1.getGroupId(),
							_commerceTaxMethod2.getCommerceTaxMethodId(),
							_cpTaxCategoryId));
			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_commerceTaxCategoryMappingService.
						addCommerceTaxCategoryMapping(
							RandomTestUtil.randomString(),
							_commerceChannel2.getGroupId(),
							_commerceTaxMethod2.getCommerceTaxMethodId(),
							_cpTaxCategoryId));
		}

		Assert.assertNull(
			_commerceTaxCategoryMappingLocalService.
				fetchCommerceTaxCategoryMapping(
					_commerceTaxMethod2.getCommerceTaxMethodId(),
					_cpTaxCategoryId));
	}

	@Test
	public void testGetCommerceTaxCategoryMappingCount() throws Exception {
		_addCommerceTaxCategoryMapping(_commerceChannel1, _commerceTaxMethod1);
		_addCommerceTaxCategoryMapping(_commerceChannel2, _commerceTaxMethod2);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertEquals(
				1,
				_commerceTaxCategoryMappingService.
					getCommerceTaxCategoryMappingCount(
						_commerceChannel1.getGroupId(),
						_commerceTaxMethod1.getCommerceTaxMethodId()));
			Assert.assertThrows(
				NoSuchTaxMethodException.class,
				() ->
					_commerceTaxCategoryMappingService.
						getCommerceTaxCategoryMappingCount(
							_commerceChannel1.getGroupId(),
							_commerceTaxMethod2.getCommerceTaxMethodId()));
			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_commerceTaxCategoryMappingService.
						getCommerceTaxCategoryMappingCount(
							_commerceChannel2.getGroupId(),
							_commerceTaxMethod2.getCommerceTaxMethodId()));
		}
	}

	@Test
	public void testGetCommerceTaxCategoryMappings() throws Exception {
		CommerceTaxCategoryMapping commerceTaxCategoryMapping =
			_addCommerceTaxCategoryMapping(
				_commerceChannel1, _commerceTaxMethod1);

		_addCommerceTaxCategoryMapping(_commerceChannel2, _commerceTaxMethod2);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			Assert.assertEquals(
				Collections.singletonList(commerceTaxCategoryMapping),
				_commerceTaxCategoryMappingService.
					getCommerceTaxCategoryMappings(
						_commerceChannel1.getGroupId(),
						_commerceTaxMethod1.getCommerceTaxMethodId(),
						QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
			Assert.assertThrows(
				NoSuchTaxMethodException.class,
				() ->
					_commerceTaxCategoryMappingService.
						getCommerceTaxCategoryMappings(
							_commerceChannel1.getGroupId(),
							_commerceTaxMethod2.getCommerceTaxMethodId(),
							QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
			Assert.assertThrows(
				PrincipalException.class,
				() ->
					_commerceTaxCategoryMappingService.
						getCommerceTaxCategoryMappings(
							_commerceChannel2.getGroupId(),
							_commerceTaxMethod2.getCommerceTaxMethodId(),
							QueryUtil.ALL_POS, QueryUtil.ALL_POS, null));
		}
	}

	private CommerceTaxCategoryMapping _addCommerceTaxCategoryMapping(
			CommerceChannel commerceChannel,
			CommerceTaxMethod commerceTaxMethod)
		throws Exception {

		return _commerceTaxCategoryMappingLocalService.
			addCommerceTaxCategoryMapping(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				commerceChannel.getGroupId(),
				commerceTaxMethod.getCommerceTaxMethodId(), _cpTaxCategoryId);
	}

	private CommerceChannel _commerceChannel1;
	private CommerceChannel _commerceChannel2;

	@Inject
	private CommerceTaxCategoryMappingLocalService
		_commerceTaxCategoryMappingLocalService;

	@Inject
	private CommerceTaxCategoryMappingService
		_commerceTaxCategoryMappingService;

	private CommerceTaxMethod _commerceTaxMethod1;
	private CommerceTaxMethod _commerceTaxMethod2;
	private long _cpTaxCategoryId;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}