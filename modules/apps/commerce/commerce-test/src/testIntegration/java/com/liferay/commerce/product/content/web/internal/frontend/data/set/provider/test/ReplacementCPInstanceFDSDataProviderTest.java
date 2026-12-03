/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.content.web.internal.frontend.data.set.provider.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountGroup;
import com.liferay.account.service.AccountGroupRelLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.account.test.util.CommerceAccountTestUtil;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.product.constants.CPPortletKeys;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.service.CPDefinitionLocalService;
import com.liferay.commerce.product.service.CPInstanceLocalService;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.frontend.data.set.provider.FDSDataProvider;
import com.liferay.frontend.data.set.provider.FDSDataProviderRegistry;
import com.liferay.frontend.data.set.provider.search.FDSKeywords;
import com.liferay.frontend.data.set.provider.search.FDSKeywordsFactory;
import com.liferay.frontend.data.set.provider.search.FDSKeywordsFactoryRegistry;
import com.liferay.frontend.data.set.provider.search.FDSPagination;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Andrea Sbarra
 */
@RunWith(Arquillian.class)
public class ReplacementCPInstanceFDSDataProviderTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_fdsDataProvider = _fdsDataProviderRegistry.getFDSDataProvider(
			_FDS_NAME);

		FDSKeywordsFactory fdsKeywordsFactory =
			_fdsKeywordsFactoryRegistry.getFDSKeywordsFactory(_FDS_NAME);

		_fdsKeywords = fdsKeywordsFactory.create(_mockHttpServletRequest);

		Group group = GroupTestUtil.addGroup();

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			group.getGroupId());

		AccountEntry accountEntry =
			CommerceAccountTestUtil.addBusinessAccountEntry(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString() + "@liferay.com",
				_serviceContext);

		_mockHttpServletRequest.setParameter(
			"commerceAccountId",
			String.valueOf(accountEntry.getAccountEntryId()));

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(group.getCompanyId());

		CommerceChannel commerceChannel = CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency.getCode());

		_mockHttpServletRequest.setParameter(
			"commerceChannelGroupId",
			String.valueOf(commerceChannel.getGroupId()));

		CPInstance cpInstance = CPTestUtil.addCPInstance(group.getGroupId());

		_mockHttpServletRequest.setParameter(
			"cpInstanceUuid", cpInstance.getCPInstanceUuid());

		_cpDefinition = cpInstance.getCPDefinition();

		_mockHttpServletRequest.setParameter(
			"cProductId", String.valueOf(_cpDefinition.getCProductId()));

		CPInstance replacementCPInstance = CPTestUtil.addCPInstance(
			group.getGroupId());

		replacementCPInstance.setReplacementCPInstanceUuid(
			cpInstance.getCPInstanceUuid());
		replacementCPInstance.setReplacementCProductId(
			_cpDefinition.getCProductId());

		_cpInstanceLocalService.updateCPInstance(replacementCPInstance);

		_user = UserTestUtil.addUser();
	}

	@Test
	public void testGetItems() throws Exception {
		List<?> items = _getItems();

		Assert.assertEquals(items.toString(), 1, items.size());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			_getItems();

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertPrincipalException(principalException, _user.getUserId());
		}

		_enableAccountGroupFilter();

		try {
			_getItems();

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertPrincipalException(
				principalException, TestPropsValues.getUserId());
		}

		_mockHttpServletRequest.removeParameter("cpInstanceUuid");

		items = _getItems();

		Assert.assertEquals(items.toString(), 0, items.size());
	}

	@Test
	public void testGetItemsCount() throws Exception {
		Assert.assertEquals(
			1,
			_fdsDataProvider.getItemsCount(
				_fdsKeywords, _mockHttpServletRequest));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			_fdsDataProvider.getItemsCount(
				_fdsKeywords, _mockHttpServletRequest);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertPrincipalException(principalException, _user.getUserId());
		}

		_enableAccountGroupFilter();

		try {
			_fdsDataProvider.getItemsCount(
				_fdsKeywords, _mockHttpServletRequest);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertPrincipalException(
				principalException, TestPropsValues.getUserId());
		}

		_mockHttpServletRequest.removeParameter("cpInstanceUuid");

		Assert.assertEquals(
			0,
			_fdsDataProvider.getItemsCount(
				_fdsKeywords, _mockHttpServletRequest));
	}

	private void _assertPrincipalException(
		PrincipalException.MustHavePermission principalException, long userId) {

		Assert.assertArrayEquals(
			new String[] {ActionKeys.VIEW}, principalException.actionId);
		Assert.assertEquals(userId, principalException.userId);
	}

	private FDSPagination _createFDSPagination(
		int startPosition, int endPosition) {

		return new FDSPagination() {

			@Override
			public int getEndPosition() {
				return endPosition;
			}

			@Override
			public int getPage() {
				return 1;
			}

			@Override
			public int getPageSize() {
				return endPosition - startPosition;
			}

			@Override
			public int getStartPosition() {
				return startPosition;
			}

		};
	}

	private void _enableAccountGroupFilter() throws Exception {
		AccountGroup accountGroup = CommerceAccountTestUtil.addAccountGroup(
			RandomTestUtil.randomString(),
			AccountConstants.ACCOUNT_GROUP_TYPE_STATIC,
			RandomTestUtil.randomString(), _serviceContext);

		_accountGroupRelLocalService.addAccountGroupRel(
			accountGroup.getAccountGroupId(), CPDefinition.class.getName(),
			_cpDefinition.getCPDefinitionId());

		_cpDefinition.setAccountGroupFilterEnabled(true);

		_cpDefinition = _cpDefinitionLocalService.updateCPDefinition(
			_cpDefinition);
	}

	private List<?> _getItems() throws Exception {
		return _fdsDataProvider.getItems(
			_fdsKeywords, _createFDSPagination(0, 20), _mockHttpServletRequest,
			null);
	}

	private static final String _FDS_NAME =
		CPPortletKeys.CP_CONTENT_WEB + "-replacementCPInstances";

	@Inject
	private AccountGroupRelLocalService _accountGroupRelLocalService;

	private CPDefinition _cpDefinition;

	@Inject
	private CPDefinitionLocalService _cpDefinitionLocalService;

	@Inject
	private CPInstanceLocalService _cpInstanceLocalService;

	private FDSDataProvider<?> _fdsDataProvider;

	@Inject
	private FDSDataProviderRegistry _fdsDataProviderRegistry;

	private FDSKeywords _fdsKeywords;

	@Inject
	private FDSKeywordsFactoryRegistry _fdsKeywordsFactoryRegistry;

	private final MockHttpServletRequest _mockHttpServletRequest =
		new MockHttpServletRequest();
	private ServiceContext _serviceContext;
	private User _user;

}