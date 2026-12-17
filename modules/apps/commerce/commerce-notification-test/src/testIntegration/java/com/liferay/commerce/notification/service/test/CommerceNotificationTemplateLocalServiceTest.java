/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.notification.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.constants.CommerceOrderConstants;
import com.liferay.commerce.notification.exception.NoSuchNotificationTemplateException;
import com.liferay.commerce.notification.model.CommerceNotificationTemplate;
import com.liferay.commerce.notification.service.CommerceNotificationTemplateLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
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
 * @author Matyas Wollner
 */
@RunWith(Arquillian.class)
public class CommerceNotificationTemplateLocalServiceTest {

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
	}

	@Test
	public void testGetOrAddEmptyCommerceNotificationTemplate()
		throws Exception {

		String externalReferenceCode = RandomTestUtil.randomString();

		try {
			_commerceNotificationTemplateLocalService.
				getOrAddEmptyCommerceNotificationTemplate(
					externalReferenceCode, _group.getGroupId(),
					_group.getCompanyId(), _user.getUserId());

			Assert.fail();
		}
		catch (NoSuchNotificationTemplateException
					noSuchNotificationTemplateException) {

			Assert.assertNotNull(noSuchNotificationTemplateException);
		}

		CommerceNotificationTemplate commerceNotificationTemplate;

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			commerceNotificationTemplate =
				_commerceNotificationTemplateLocalService.
					getOrAddEmptyCommerceNotificationTemplate(
						externalReferenceCode, _group.getGroupId(),
						_group.getCompanyId(), _user.getUserId());

			Assert.assertFalse(commerceNotificationTemplate.isEnabled());
			Assert.assertEquals(
				externalReferenceCode,
				commerceNotificationTemplate.getExternalReferenceCode());
			Assert.assertEquals(
				_group.getGroupId(), commerceNotificationTemplate.getGroupId());
			Assert.assertEquals(
				WorkflowConstants.STATUS_EMPTY,
				commerceNotificationTemplate.getStatus());

			CommerceNotificationTemplate resolvedCommerceNotificationTemplate =
				_commerceNotificationTemplateLocalService.
					getOrAddEmptyCommerceNotificationTemplate(
						externalReferenceCode, _group.getGroupId(),
						_group.getCompanyId(), _user.getUserId());

			Assert.assertEquals(
				commerceNotificationTemplate.
					getCommerceNotificationTemplateId(),
				resolvedCommerceNotificationTemplate.
					getCommerceNotificationTemplateId());
		}

		commerceNotificationTemplate =
			_commerceNotificationTemplateLocalService.
				updateCommerceNotificationTemplate(
					commerceNotificationTemplate.
						getCommerceNotificationTemplateId(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString() + "@liferay.com",
					Collections.singletonMap(
						LocaleUtil.US, RandomTestUtil.randomString()),
					RandomTestUtil.randomString() + "@liferay.com",
					StringPool.BLANK, StringPool.BLANK,
					CommerceOrderConstants.ORDER_NOTIFICATION_PLACED, false,
					Collections.singletonMap(
						LocaleUtil.US, RandomTestUtil.randomString()),
					Collections.singletonMap(
						LocaleUtil.US, RandomTestUtil.randomString()),
					ServiceContextTestUtil.getServiceContext(
						_group.getCompanyId(), _group.getGroupId(),
						_user.getUserId()));

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED,
			commerceNotificationTemplate.getStatus());
	}

	@Inject
	private CommerceNotificationTemplateLocalService
		_commerceNotificationTemplateLocalService;

	private Group _group;
	private User _user;

}