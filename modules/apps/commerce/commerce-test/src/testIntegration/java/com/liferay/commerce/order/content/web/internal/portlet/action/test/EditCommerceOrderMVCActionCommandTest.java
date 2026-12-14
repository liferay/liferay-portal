/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.order.content.web.internal.portlet.action.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.account.test.util.CommerceAccountTestUtil;
import com.liferay.commerce.constants.CommerceConstants;
import com.liferay.commerce.constants.CommerceOrderActionKeys;
import com.liferay.commerce.constants.CommerceOrderConstants;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.exception.CommerceOrderStatusException;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.model.CommerceOrderNote;
import com.liferay.commerce.product.constants.CommerceChannelConstants;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.service.CommerceChannelLocalServiceUtil;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.commerce.service.CommerceOrderNoteLocalService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.settings.FallbackKeysSettingsUtil;
import com.liferay.portal.kernel.settings.GroupServiceSettingsLocator;
import com.liferay.portal.kernel.settings.ModifiableSettings;
import com.liferay.portal.kernel.settings.Settings;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockPortletSession;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.Sync;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
@Sync
public class EditCommerceOrderMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
		_user = UserTestUtil.addUser();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		_accountEntry = CommerceAccountTestUtil.addBusinessAccountEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + "@liferay.com",
			RandomTestUtil.randomString(), new long[] {_user.getUserId()}, null,
			serviceContext);

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(_group.getCompanyId());

		CommerceChannel commerceChannel =
			CommerceChannelLocalServiceUtil.addCommerceChannel(
				null, AccountConstants.ACCOUNT_ENTRY_ID_DEFAULT,
				_group.getGroupId(), RandomTestUtil.randomString(),
				CommerceChannelConstants.CHANNEL_TYPE_SITE, null,
				commerceCurrency.getCode(), serviceContext);

		Settings settings = FallbackKeysSettingsUtil.getSettings(
			new GroupServiceSettingsLocator(
				commerceChannel.getGroupId(),
				CommerceConstants.SERVICE_NAME_COMMERCE_ORDER_FIELDS));

		ModifiableSettings modifiableSettings =
			settings.getModifiableSettings();

		modifiableSettings.setValue("requestQuoteEnabled", "true");

		modifiableSettings.store();

		_commerceOrder = CommerceTestUtil.addB2BCommerceOrder(
			_group.getGroupId(), _user.getUserId(),
			_accountEntry.getAccountEntryId(),
			commerceCurrency.getCommerceCurrencyId());
	}

	@Test
	@TestInfo({"LPD-118947", "LPD-119358"})
	public void testProcessAction() throws Exception {
		Assert.assertTrue(
			SessionErrors.contains(
				_processAction(
					"requestQuote",
					HashMapBuilder.put(
						"content", RandomTestUtil.randomString()
					).put(
						"restricted", Boolean.TRUE.toString()
					).build(),
					_userLocalService.getGuestUser(_group.getCompanyId())),
				PrincipalException.MustHavePermission.class));

		List<CommerceOrderNote> commerceOrderNotes =
			_commerceOrderNoteLocalService.getCommerceOrderNotes(
				_commerceOrder.getCommerceOrderId(), true);

		Assert.assertTrue(commerceOrderNotes.isEmpty());

		Assert.assertTrue(
			SessionErrors.contains(
				_processAction(
					"requestQuote",
					HashMapBuilder.put(
						"content", RandomTestUtil.randomString()
					).put(
						"restricted", Boolean.TRUE.toString()
					).build(),
					_user),
				PrincipalException.MustHavePermission.class));

		commerceOrderNotes =
			_commerceOrderNoteLocalService.getCommerceOrderNotes(
				_commerceOrder.getCommerceOrderId(), true);

		Assert.assertTrue(commerceOrderNotes.isEmpty());

		Role role = _roleLocalService.addRole(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(), null, 0,
			RandomTestUtil.randomString(), null, null,
			RoleConstants.TYPE_REGULAR, null,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), CommerceOrderConstants.RESOURCE_NAME,
			ResourceConstants.SCOPE_GROUP,
			String.valueOf(_accountEntry.getAccountEntryGroupId()),
			role.getRoleId(),
			new String[] {
				CommerceOrderActionKeys.MANAGE_COMMERCE_ORDER_RESTRICTED_NOTES
			});

		_roleLocalService.addUserRole(_user.getUserId(), role.getRoleId());

		String content = RandomTestUtil.randomString();

		Assert.assertTrue(
			SessionErrors.isEmpty(
				_processAction(
					"requestQuote",
					HashMapBuilder.put(
						"content", content
					).put(
						"restricted", Boolean.TRUE.toString()
					).build(),
					_user)));

		commerceOrderNotes =
			_commerceOrderNoteLocalService.getCommerceOrderNotes(
				_commerceOrder.getCommerceOrderId(), true);

		CommerceOrderNote commerceOrderNote = commerceOrderNotes.get(0);

		Assert.assertEquals(content, commerceOrderNote.getContent());

		Assert.assertEquals(
			commerceOrderNotes.toString(), 1, commerceOrderNotes.size());

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.getCommerceOrder(
				_commerceOrder.getCommerceOrderId());

		Assert.assertEquals(
			CommerceOrderConstants.ORDER_STATUS_QUOTE_REQUESTED,
			commerceOrder.getOrderStatus());

		_testProcessActionWithTransition();
	}

	private MockLiferayPortletActionRequest _processAction(
			String cmd, Map<String, String> parameters, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
				new MockLiferayPortletActionRequest();

			Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

			ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
				_companyLocalService.getCompany(_group.getCompanyId()), _group,
				layout);

			themeDisplay.setPermissionChecker(
				PermissionThreadLocal.getPermissionChecker());
			themeDisplay.setUser(user);

			mockLiferayPortletActionRequest.setAttribute(
				WebKeys.LAYOUT, layout);
			mockLiferayPortletActionRequest.setAttribute(
				WebKeys.THEME_DISPLAY, themeDisplay);

			mockLiferayPortletActionRequest.setParameter(Constants.CMD, cmd);
			mockLiferayPortletActionRequest.setParameter(
				"commerceOrderId",
				String.valueOf(_commerceOrder.getCommerceOrderId()));

			for (Map.Entry<String, String> entry : parameters.entrySet()) {
				mockLiferayPortletActionRequest.setParameter(
					entry.getKey(), entry.getValue());
			}

			mockLiferayPortletActionRequest.setPortletSession(
				new MockPortletSession());

			_mvcActionCommand.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());

			return mockLiferayPortletActionRequest;
		}
	}

	private void _testProcessActionWithTransition() throws Exception {
		CommerceOrder commerceOrder =
			_commerceOrderLocalService.getCommerceOrder(
				_commerceOrder.getCommerceOrderId());

		commerceOrder.setOrderStatus(
			CommerceOrderConstants.ORDER_STATUS_IN_PROGRESS);

		_commerceOrderLocalService.updateCommerceOrder(commerceOrder);

		Assert.assertTrue(
			SessionErrors.contains(
				_processAction(
					"transition",
					Collections.singletonMap(
						"transitionName",
						String.valueOf(
							CommerceOrderConstants.ORDER_STATUS_PENDING)),
					_user),
				CommerceOrderStatusException.class));

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			_commerceOrder.getCommerceOrderId());

		Assert.assertEquals(
			CommerceOrderConstants.ORDER_STATUS_IN_PROGRESS,
			commerceOrder.getOrderStatus());

		commerceOrder.setOrderStatus(CommerceOrderConstants.ORDER_STATUS_OPEN);

		_commerceOrderLocalService.updateCommerceOrder(commerceOrder);

		Assert.assertTrue(
			SessionErrors.isEmpty(
				_processAction(
					"transition",
					Collections.singletonMap(
						"transitionName",
						String.valueOf(
							CommerceOrderConstants.
								ORDER_STATUS_QUOTE_REQUESTED)),
					_user)));

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			_commerceOrder.getCommerceOrderId());

		Assert.assertEquals(
			CommerceOrderConstants.ORDER_STATUS_QUOTE_REQUESTED,
			commerceOrder.getOrderStatus());
	}

	private AccountEntry _accountEntry;
	private CommerceOrder _commerceOrder;

	@Inject
	private CommerceOrderLocalService _commerceOrderLocalService;

	@Inject
	private CommerceOrderNoteLocalService _commerceOrderNoteLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	private Group _group;

	@Inject(
		filter = "mvc.command.name=/commerce_open_order_content/edit_commerce_order",
		type = MVCActionCommand.class
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}