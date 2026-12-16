/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.wish.list.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.wish.list.model.CommerceWishList;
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
public class EditCommerceWishListMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-121120")
	public void testProcessAction() throws Exception {
		Group group = GroupTestUtil.addGroup();
		String name1 = RandomTestUtil.randomString();
		User user = _userLocalService.getGuestUser(
			TestPropsValues.getCompanyId());

		CommerceWishList commerceWishList1 =
			_commerceWishListLocalService.addCommerceWishList(
				user.getUserId(), group.getGroupId(), name1, false);

		CommerceWishList commerceWishList2 =
			_commerceWishListLocalService.addCommerceWishList(
				user.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(), false);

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

		String name2 = RandomTestUtil.randomString();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			Assert.assertFalse(
				_mvcActionCommand.processAction(
					_getMockLiferayPortletActionRequest(
						commerceWishList1.getCommerceWishListId(),
						RandomTestUtil.randomString()),
					new MockLiferayPortletActionResponse()));
			Assert.assertTrue(
				_mvcActionCommand.processAction(
					_getMockLiferayPortletActionRequest(
						commerceWishList2.getCommerceWishListId(), name2),
					new MockLiferayPortletActionResponse()));
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}

		commerceWishList1 = _commerceWishListLocalService.getCommerceWishList(
			commerceWishList1.getCommerceWishListId());

		Assert.assertEquals(name1, commerceWishList1.getName());

		commerceWishList2 = _commerceWishListLocalService.getCommerceWishList(
			commerceWishList2.getCommerceWishListId());

		Assert.assertEquals(name2, commerceWishList2.getName());
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
		long commerceWishListId, String name) {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setParameter(
			Constants.CMD, Constants.UPDATE);
		mockLiferayPortletActionRequest.setParameter(
			"commerceWishListId", String.valueOf(commerceWishListId));
		mockLiferayPortletActionRequest.setParameter(
			"defaultWishList", Boolean.FALSE.toString());
		mockLiferayPortletActionRequest.setParameter("name", name);

		return mockLiferayPortletActionRequest;
	}

	@Inject
	private CommerceWishListLocalService _commerceWishListLocalService;

	@Inject(
		filter = "mvc.command.name=/commerce_wish_list_content/edit_commerce_wish_list",
		type = MVCActionCommand.class
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private UserLocalService _userLocalService;

}