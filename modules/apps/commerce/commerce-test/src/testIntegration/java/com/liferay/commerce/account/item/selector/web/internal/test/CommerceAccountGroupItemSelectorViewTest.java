/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.account.item.selector.web.internal.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountGroup;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.account.item.selector.CommerceAccountGroupItemSelectorCriterion;
import com.liferay.commerce.account.test.util.CommerceAccountTestUtil;
import com.liferay.item.selector.ItemSelectorView;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.search.SearchContainer;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class CommerceAccountGroupItemSelectorViewTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo("LPD-121657")
	public void testRenderHTML() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		AccountEntry accountEntry1 =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString() + "@liferay.com", serviceContext);

		AccountGroup accountGroup1 =
			CommerceAccountTestUtil.addAccountGroupAndAccountRel(
				RandomTestUtil.randomString(),
				AccountConstants.ACCOUNT_GROUP_TYPE_STATIC,
				accountEntry1.getAccountEntryId(), serviceContext);

		AccountEntry accountEntry2 =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString() + "@liferay.com", serviceContext);

		AccountGroup accountGroup2 =
			CommerceAccountTestUtil.addAccountGroupAndAccountRel(
				RandomTestUtil.randomString(),
				AccountConstants.ACCOUNT_GROUP_TYPE_STATIC,
				accountEntry2.getAccountEntryId(), serviceContext);

		List<AccountGroup> accountGroups = _getAccountGroups(
			0, TestPropsValues.getUser());

		Assert.assertTrue(accountGroups.contains(accountGroup1));
		Assert.assertTrue(accountGroups.contains(accountGroup2));

		Assert.assertEquals(
			Collections.singletonList(accountGroup2),
			_getAccountGroups(
				accountEntry2.getAccountEntryId(), TestPropsValues.getUser()));

		User user = UserTestUtil.addUser();

		CommerceAccountTestUtil.addAccountEntryUserRels(
			accountEntry1.getAccountEntryId(), new long[] {user.getUserId()},
			serviceContext);

		accountGroups = _getAccountGroups(0, user);

		Assert.assertFalse(accountGroups.contains(accountGroup2));

		try {
			_getAccountGroups(accountEntry2.getAccountEntryId(), user);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			String message = principalException.getMessage();

			Assert.assertTrue(
				message.contains(
					StringBundler.concat(
						"User ", user.getUserId(),
						" must have VIEW permission for ",
						AccountEntry.class.getName(), " ",
						accountEntry2.getAccountEntryId())));
		}
	}

	private List<AccountGroup> _getAccountGroups(long accountEntryId, User user)
		throws Exception {

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			MockHttpServletRequest mockHttpServletRequest =
				new MockHttpServletRequest();

			MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
				new MockLiferayPortletRenderRequest();

			mockLiferayPortletRenderRequest.setAttribute(
				"null-" + WebKeys.CURRENT_PORTLET_URL,
				new MockLiferayPortletURL());
			mockLiferayPortletRenderRequest.setParameter(
				"accountEntryId", String.valueOf(accountEntryId));

			mockHttpServletRequest.setAttribute(
				JavaConstants.JAKARTA_PORTLET_REQUEST,
				mockLiferayPortletRenderRequest);

			mockHttpServletRequest.setAttribute(
				JavaConstants.JAKARTA_PORTLET_RESPONSE,
				new MockLiferayPortletRenderResponse());

			ThemeDisplay themeDisplay = new ThemeDisplay();

			themeDisplay.setCompany(
				_companyLocalService.getCompany(
					TestPropsValues.getCompanyId()));
			themeDisplay.setPermissionChecker(
				PermissionThreadLocal.getPermissionChecker());
			themeDisplay.setUser(user);

			mockHttpServletRequest.setAttribute(
				WebKeys.THEME_DISPLAY, themeDisplay);

			_commerceAccountGroupItemSelectorView.renderHTML(
				mockHttpServletRequest, new MockHttpServletResponse(),
				new CommerceAccountGroupItemSelectorCriterion(),
				new MockLiferayPortletURL(), RandomTestUtil.randomString(),
				false);

			SearchContainer<AccountGroup> searchContainer =
				ReflectionTestUtil.invoke(
					mockHttpServletRequest.getAttribute(
						WebKeys.PORTLET_DISPLAY_CONTEXT),
					"getSearchContainer", new Class<?>[0]);

			return searchContainer.getResults();
		}
	}

	@Inject(
		filter = "component.name=com.liferay.commerce.account.item.selector.web.internal.CommerceAccountGroupItemSelectorView"
	)
	private ItemSelectorView<CommerceAccountGroupItemSelectorCriterion>
		_commerceAccountGroupItemSelectorView;

	@Inject
	private CompanyLocalService _companyLocalService;

}