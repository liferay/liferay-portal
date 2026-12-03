/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.delivery.cart.resource.v1_0.test;

import com.liferay.account.model.AccountEntry;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.account.test.util.CommerceAccountTestUtil;
import com.liferay.commerce.constants.CommerceConstants;
import com.liferay.commerce.constants.CommerceOrderActionKeys;
import com.liferay.commerce.constants.CommerceOrderConstants;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.model.CommerceOrderNote;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.commerce.service.CommerceOrderNoteLocalService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.headless.commerce.delivery.cart.client.dto.v1_0.CartTransition;
import com.liferay.headless.commerce.delivery.cart.client.pagination.Page;
import com.liferay.headless.commerce.delivery.cart.client.problem.Problem;
import com.liferay.headless.commerce.delivery.cart.client.resource.v1_0.CartTransitionResource;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.settings.FallbackKeysSettingsUtil;
import com.liferay.portal.kernel.settings.GroupServiceSettingsLocator;
import com.liferay.portal.kernel.settings.ModifiableSettings;
import com.liferay.portal.kernel.settings.Settings;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.Inject;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Andrea Sbarra
 */
@RunWith(Arquillian.class)
public class CartTransitionResourceTest
	extends BaseCartTransitionResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_user = UserTestUtil.addUser(testCompany);

		_userLocalService.updatePassword(
			_user.getUserId(), _PASSWORD, _PASSWORD, false, true);

		_accountEntry = CommerceAccountTestUtil.addBusinessAccountEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + "@liferay.com",
			RandomTestUtil.randomString(), new long[] {_user.getUserId()}, null,
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(
				testCompany.getCompanyId());

		CommerceChannel commerceChannel = CommerceTestUtil.addCommerceChannel(
			testGroup.getGroupId(), commerceCurrency.getCode());

		Settings settings = FallbackKeysSettingsUtil.getSettings(
			new GroupServiceSettingsLocator(
				commerceChannel.getGroupId(),
				CommerceConstants.SERVICE_NAME_COMMERCE_ORDER_FIELDS));

		ModifiableSettings modifiableSettings =
			settings.getModifiableSettings();

		modifiableSettings.setValue("requestQuoteEnabled", "true");

		modifiableSettings.store();

		_commerceOrder = _commerceOrderLocalService.addCommerceOrder(
			_user.getUserId(), commerceChannel.getGroupId(),
			_accountEntry.getAccountEntryId(), commerceCurrency.getCode(), 0);
	}

	@Override
	@Test
	public void testGetCartCartTransitionsPage() throws Exception {
		Page<CartTransition> page =
			cartTransitionResource.getCartCartTransitionsPage(
				_commerceOrder.getCommerceOrderId());

		AssertUtils.assertEqualsSorted(
			new String[] {"checkout", "request-quote"},
			TransformUtil.transformToArray(
				page.getItems(), CartTransition::getName, String.class));
	}

	@Override
	@Test
	public void testGraphQLPostCartCartTransition() throws Exception {
		JSONObject jsonObject = invokeGraphQLMutation(
			new GraphQLField(
				"createCartCartTransition",
				HashMapBuilder.<String, Object>put(
					"cartId", _commerceOrder.getCommerceOrderId()
				).put(
					"cartTransition", "{name: \"request-quote\"}"
				).build(),
				new GraphQLField("name")));

		Assert.assertEquals(
			"request-quote",
			JSONUtil.getValueAsString(
				jsonObject, "JSONObject/data",
				"JSONObject/createCartCartTransition", "Object/name"));

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.getCommerceOrder(
				_commerceOrder.getCommerceOrderId());

		Assert.assertEquals(
			CommerceOrderConstants.ORDER_STATUS_QUOTE_REQUESTED,
			commerceOrder.getOrderStatus());
	}

	@Override
	@Test
	@TestInfo("LPD-118947")
	public void testPostCartCartTransition() throws Exception {
		CartTransitionResource cartTransitionResource =
			CartTransitionResource.builder(
			).authentication(
				_user.getEmailAddress(), _PASSWORD
			).endpoint(
				testCompany.getVirtualHostname(),
				PortalUtil.getPortalServerPort(false), "http"
			).locale(
				LocaleUtil.getDefault()
			).build();

		CartTransition cartTransition = new CartTransition() {
			{
				comment = RandomTestUtil.randomString();
				name = "request-quote";
				restricted = true;
			}
		};

		Problem.ProblemException problemException = Assert.assertThrows(
			Problem.ProblemException.class,
			() -> cartTransitionResource.postCartCartTransition(
				_commerceOrder.getCommerceOrderId(), cartTransition));

		Problem problem = problemException.getProblem();

		Assert.assertEquals("FORBIDDEN", problem.getStatus());

		List<CommerceOrderNote> commerceOrderNotes =
			_commerceOrderNoteLocalService.getCommerceOrderNotes(
				_commerceOrder.getCommerceOrderId(), true);

		Assert.assertTrue(commerceOrderNotes.isEmpty());

		Role role = _roleLocalService.addRole(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(), null, 0,
			RandomTestUtil.randomString(), null, null,
			RoleConstants.TYPE_REGULAR, null,
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));

		_resourcePermissionLocalService.setResourcePermissions(
			testCompany.getCompanyId(), CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_GROUP,
			String.valueOf(_accountEntry.getAccountEntryGroupId()),
			role.getRoleId(),
			new String[] {
				CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_RESTRICTED_NOTES
			});

		_roleLocalService.addUserRole(_user.getUserId(), role.getRoleId());

		cartTransitionResource.postCartCartTransition(
			_commerceOrder.getCommerceOrderId(), cartTransition);

		commerceOrderNotes =
			_commerceOrderNoteLocalService.getCommerceOrderNotes(
				_commerceOrder.getCommerceOrderId(), true);

		CommerceOrderNote commerceOrderNote = commerceOrderNotes.get(0);

		Assert.assertEquals(
			cartTransition.getComment(), commerceOrderNote.getContent());

		Assert.assertEquals(
			commerceOrderNotes.toString(), 1, commerceOrderNotes.size());

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.getCommerceOrder(
				_commerceOrder.getCommerceOrderId());

		Assert.assertEquals(
			CommerceOrderConstants.ORDER_STATUS_QUOTE_REQUESTED,
			commerceOrder.getOrderStatus());
	}

	private static final String _PASSWORD = RandomTestUtil.randomString();

	private AccountEntry _accountEntry;
	private CommerceOrder _commerceOrder;

	@Inject
	private CommerceOrderLocalService _commerceOrderLocalService;

	@Inject
	private CommerceOrderNoteLocalService _commerceOrderNoteLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}