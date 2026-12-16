/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.wish.list.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.wish.list.model.CommerceWishList;
import com.liferay.commerce.wish.list.model.CommerceWishListItem;
import com.liferay.commerce.wish.list.service.CommerceWishListItemLocalService;
import com.liferay.commerce.wish.list.service.CommerceWishListLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.servlet.http.Cookie;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class EditCommerceWishListItemMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-121120")
	public void testProcessAction() throws Exception {
		User user = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		Group group = GroupTestUtil.addGroup();

		CPInstance cpInstance = CPTestUtil.addCPInstance(group.getGroupId());

		CommerceWishListItem commerceWishListItem1 = _addCommerceWishListItem(
			_commerceWishListLocalService.addCommerceWishList(
				user.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(), false),
			cpInstance, user);

		CommerceWishList commerceWishList2 =
			_commerceWishListLocalService.addCommerceWishList(
				user.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(), false);

		CommerceWishListItem commerceWishListItem2 = _addCommerceWishListItem(
			commerceWishList2, cpInstance, user);

		ServiceContext serviceContext = new ServiceContext();

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setCookies(
			new Cookie(
				CommerceWishList.class.getName() + StringPool.POUND +
					group.getGroupId(),
				commerceWishList2.getUuid()));

		serviceContext.setRequest(mockHttpServletRequest);

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			Assert.assertFalse(
				_mvcActionCommand.processAction(
					_getMockLiferayPortletActionRequest(
						commerceWishListItem1.getCommerceWishListItemId()),
					new MockLiferayPortletActionResponse()));
			Assert.assertTrue(
				_mvcActionCommand.processAction(
					_getMockLiferayPortletActionRequest(
						commerceWishListItem2.getCommerceWishListItemId()),
					new MockLiferayPortletActionResponse()));
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}

		Assert.assertNotNull(
			_commerceWishListItemLocalService.fetchCommerceWishListItem(
				commerceWishListItem1.getCommerceWishListItemId()));
		Assert.assertNull(
			_commerceWishListItemLocalService.fetchCommerceWishListItem(
				commerceWishListItem2.getCommerceWishListItemId()));
	}

	private CommerceWishListItem _addCommerceWishListItem(
			CommerceWishList commerceWishList, CPInstance cpInstance, User user)
		throws Exception {

		CPDefinition cpDefinition = cpInstance.getCPDefinition();

		return _commerceWishListItemLocalService.addCommerceWishListItem(
			user.getUserId(), commerceWishList.getCommerceWishListId(),
			cpInstance.getCPInstanceUuid(), cpDefinition.getCProductId(), "[]");
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
		long commerceWishListItemId) {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setParameter(
			Constants.CMD, Constants.DELETE);
		mockLiferayPortletActionRequest.setParameter(
			"commerceWishListItemId", String.valueOf(commerceWishListItemId));

		return mockLiferayPortletActionRequest;
	}

	@Inject
	private CommerceWishListItemLocalService _commerceWishListItemLocalService;

	@Inject
	private CommerceWishListLocalService _commerceWishListLocalService;

	@Inject(
		filter = "mvc.command.name=/commerce_wish_list_content/edit_commerce_wish_list_item",
		type = MVCActionCommand.class
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private UserLocalService _userLocalService;

}