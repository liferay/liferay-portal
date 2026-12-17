/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.memberships.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.MembershipRequestCommentsException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.exception.SystemException;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.MembershipRequest;
import com.liferay.portal.kernel.model.MembershipRequestConstants;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.CompanyInheritableThreadLocalCallable;
import com.liferay.portal.kernel.service.MembershipRequestLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.BundleContextTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.List;
import java.util.concurrent.FutureTask;

import org.hibernate.engine.jdbc.spi.SqlExceptionHelper;
import org.hibernate.exception.ConstraintViolationException;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Balazs Breier
 */
@RunWith(Arquillian.class)
public class MembershipRequestLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo("LPD-121159")
	public void testAddMembershipRequest() throws Exception {
		_testAddMembershipRequestConcurrently();
		_testAddMembershipRequestSequentially();
	}

	private MembershipRequest _addMembershipRequest(Group group, User user)
		throws Exception {

		return _membershipRequestLocalService.addMembershipRequest(
			user.getUserId(), group.getGroupId(), RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	private AutoCloseable _registerMembershipRequestModelListener(
		Group group, User user) {

		BundleContext bundleContext = BundleContextTestUtil.getBundleContext(
			MembershipRequestLocalServiceTest.class);

		ServiceRegistration<?> serviceRegistration =
			bundleContext.registerService(
				(Class<ModelListener<MembershipRequest>>)
					(Class<?>)ModelListener.class,
				new BaseModelListener<MembershipRequest>() {

					@Override
					public void onBeforeCreate(
						MembershipRequest membershipRequest) {

						if (_executed) {
							return;
						}

						_executed = true;

						FutureTask<MembershipRequest> futureTask =
							new FutureTask<>(
								new CompanyInheritableThreadLocalCallable<>(
									() -> _addMembershipRequest(group, user)));

						Thread thread = new Thread(
							futureTask, "Competing Membership Request");

						thread.start();

						try {
							futureTask.get();
						}
						catch (Exception exception) {
							throw new SystemException(exception);
						}
					}

					private boolean _executed;

				},
				null);

		return serviceRegistration::unregister;
	}

	private void _testAddMembershipRequestConcurrently() throws Exception {
		Group group = GroupTestUtil.addGroupWithType(
			GroupConstants.TYPE_SITE_RESTRICTED);
		User user = UserTestUtil.addUser();

		try (AutoCloseable autoCloseable =
				_registerMembershipRequestModelListener(group, user);
			LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				SqlExceptionHelper.class.getName(), LoggerTestUtil.OFF)) {

			_addMembershipRequest(group, user);

			Assert.fail();
		}
		catch (Exception exception) {
			Throwable throwable = exception.getCause();

			Assert.assertEquals(
				ConstraintViolationException.class, throwable.getClass());
		}

		List<MembershipRequest> membershipRequests =
			_membershipRequestLocalService.getMembershipRequests(
				user.getUserId(), group.getGroupId(),
				MembershipRequestConstants.STATUS_PENDING);

		Assert.assertEquals(
			membershipRequests.toString(), 1, membershipRequests.size());
	}

	private void _testAddMembershipRequestSequentially() throws Exception {
		Group group = GroupTestUtil.addGroupWithType(
			GroupConstants.TYPE_SITE_RESTRICTED);
		User user = UserTestUtil.addUser();

		AssertUtils.assertFailure(
			MembershipRequestCommentsException.class, null,
			() -> _membershipRequestLocalService.addMembershipRequest(
				user.getUserId(), group.getGroupId(), StringPool.BLANK,
				ServiceContextTestUtil.getServiceContext(group.getGroupId())));

		MembershipRequest membershipRequest = _addMembershipRequest(
			group, user);

		Assert.assertEquals(
			MembershipRequestConstants.STATUS_PENDING,
			membershipRequest.getStatusId());

		AssertUtils.assertFailure(
			PortalException.class,
			StringBundler.concat(
				"Pending membership request already exists for group ",
				group.getGroupId(), " and user ", user.getUserId()),
			() -> _addMembershipRequest(group, user));

		membershipRequest.setStatusId(MembershipRequestConstants.STATUS_DENIED);

		_membershipRequestLocalService.updateMembershipRequest(
			membershipRequest);

		membershipRequest = _addMembershipRequest(group, user);

		_membershipRequestLocalService.updateStatus(
			0, membershipRequest.getMembershipRequestId(),
			RandomTestUtil.randomString(),
			MembershipRequestConstants.STATUS_DENIED, false,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		List<MembershipRequest> membershipRequests =
			_membershipRequestLocalService.getMembershipRequests(
				user.getUserId(), group.getGroupId(),
				MembershipRequestConstants.STATUS_DENIED);

		Assert.assertEquals(
			membershipRequests.toString(), 2, membershipRequests.size());
	}

	@Inject
	private MembershipRequestLocalService _membershipRequestLocalService;

}