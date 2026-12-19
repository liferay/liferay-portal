/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.service.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.blogs.test.util.BlogsTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.WorkflowInstanceLink;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.service.WorkflowInstanceLinkLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.kernel.workflow.WorkflowDefinition;
import com.liferay.portal.kernel.workflow.WorkflowException;
import com.liferay.portal.kernel.workflow.WorkflowInstance;
import com.liferay.portal.kernel.workflow.WorkflowInstanceManager;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.workflow.configuration.WorkflowDefinitionConfiguration;
import com.liferay.portal.workflow.constants.WorkflowActionKeys;
import com.liferay.portal.workflow.constants.WorkflowDefinitionConstants;
import com.liferay.portal.workflow.kaleo.model.KaleoInstance;
import com.liferay.portal.workflow.kaleo.runtime.util.WorkflowContextUtil;
import com.liferay.portal.workflow.kaleo.service.KaleoInstanceLocalService;
import com.liferay.portal.workflow.kaleo.service.KaleoInstanceService;
import com.liferay.portal.workflow.manager.WorkflowDefinitionManager;

import java.io.Serializable;

import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author João Victor Alves
 */
@RunWith(Arquillian.class)
public class KaleoInstanceServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_originalName = PrincipalThreadLocal.getName();
		_originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();
	}

	@After
	public void tearDown() {
		PermissionThreadLocal.setPermissionChecker(_originalPermissionChecker);
		PrincipalThreadLocal.setName(_originalName);
	}

	@Test
	public void testAddKaleoInstance() throws Exception {
		_testAddKaleoInstance();
		_testAddKaleoInstanceWithEntry();
	}

	@Test
	public void testAddKaleoInstanceWithStartWorkflowInstancePermission()
		throws Exception {

		User user = UserTestUtil.addUser();

		_addStartWorkflowInstancePermission(user);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			Assert.assertNotNull(
				_kaleoInstanceService.addKaleoInstance(
					"Single Approver", 1, null,
					HashMapBuilder.<String, Serializable>put(
						WorkflowConstants.CONTEXT_ENTRY_TYPE,
						RandomTestUtil.randomString()
					).put(
						WorkflowConstants.CONTEXT_SERVICE_CONTEXT,
						serviceContext
					).build(),
					serviceContext, false));
		}
	}

	@Test
	public void testAddKaleoInstanceWithoutStartWorkflowInstancePermission()
		throws Exception {

		User user = UserTestUtil.addUser();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			AssertUtils.assertFailure(
				PrincipalException.MustHavePermission.class,
				StringBundler.concat(
					"User ", user.getUserId(), " must have ",
					WorkflowActionKeys.START_WORKFLOW_INSTANCE,
					" permission for ", WorkflowConstants.RESOURCE_NAME,
					StringPool.SPACE),
				() -> _kaleoInstanceService.addKaleoInstance(
					"Single Approver", 1, null,
					HashMapBuilder.<String, Serializable>put(
						WorkflowConstants.CONTEXT_SERVICE_CONTEXT,
						serviceContext
					).build(),
					serviceContext, false));
		}
	}

	@Test
	public void testDeleteKaleoInstance() throws Exception {
		KaleoInstance kaleoInstance = _addKaleoInstance();

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			AssertUtils.assertFailure(
				PrincipalException.MustHavePermission.class,
				StringBundler.concat(
					"User ", user.getUserId(), " must have ", ActionKeys.DELETE,
					" permission for ", WorkflowInstance.class.getName(),
					StringPool.SPACE, kaleoInstance.getKaleoInstanceId()),
				() -> _kaleoInstanceService.deleteKaleoInstance(
					kaleoInstance.getKaleoInstanceId()));
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addCompanyUser(
					_companyLocalService.getCompany(
						TestPropsValues.getCompanyId()),
					RoleConstants.PORTAL_CONTENT_REVIEWER))) {

			_kaleoInstanceService.deleteKaleoInstance(
				kaleoInstance.getKaleoInstanceId());
		}

		Assert.assertNull(
			_kaleoInstanceLocalService.fetchKaleoInstance(
				kaleoInstance.getKaleoInstanceId()));
	}

	@Test
	public void testGetKaleoInstance() throws Exception {
		KaleoInstance kaleoInstance = _addKaleoInstance();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addCompanyUser(
					_companyLocalService.getCompany(
						TestPropsValues.getCompanyId()),
					RoleConstants.PORTAL_CONTENT_REVIEWER))) {

			Assert.assertNotNull(
				_kaleoInstanceService.getKaleoInstance(
					kaleoInstance.getKaleoInstanceId()));
		}

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			AssertUtils.assertFailure(
				PrincipalException.MustHavePermission.class,
				StringBundler.concat(
					"User ", user.getUserId(), " must have ", ActionKeys.VIEW,
					" permission for ", WorkflowInstance.class.getName(),
					StringPool.SPACE, kaleoInstance.getKaleoInstanceId()),
				() -> _kaleoInstanceService.getKaleoInstance(
					kaleoInstance.getKaleoInstanceId()));
		}
	}

	@Test
	public void testUpdateKaleoInstance() throws Exception {
		KaleoInstance kaleoInstance = _addKaleoInstance();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addCompanyUser(
					_companyLocalService.getCompany(
						TestPropsValues.getCompanyId()),
					RoleConstants.PORTAL_CONTENT_REVIEWER))) {

			AssertUtils.assertFailure(
				PrincipalException.class,
				"Unable to update workflow context key " +
					WorkflowConstants.CONTEXT_ENTRY_CLASS_PK,
				() -> _kaleoInstanceService.updateKaleoInstance(
					kaleoInstance.getKaleoInstanceId(),
					HashMapBuilder.<String, Serializable>put(
						WorkflowConstants.CONTEXT_ENTRY_CLASS_PK,
						String.valueOf(RandomTestUtil.randomLong())
					).build()));

			KaleoInstance updatedKaleoInstance =
				_kaleoInstanceService.updateKaleoInstance(
					kaleoInstance.getKaleoInstanceId(),
					HashMapBuilder.<String, Serializable>put(
						RandomTestUtil.randomString(),
						RandomTestUtil.randomString()
					).build());

			Map<String, Serializable> workflowContext =
				WorkflowContextUtil.convert(
					updatedKaleoInstance.getWorkflowContext());

			Assert.assertEquals(
				String.valueOf(kaleoInstance.getClassPK()),
				workflowContext.get(WorkflowConstants.CONTEXT_ENTRY_CLASS_PK));

			updatedKaleoInstance = _kaleoInstanceService.updateKaleoInstance(
				kaleoInstance.getKaleoInstanceId(), null);

			workflowContext = WorkflowContextUtil.convert(
				updatedKaleoInstance.getWorkflowContext());

			Assert.assertEquals(
				String.valueOf(kaleoInstance.getClassPK()),
				workflowContext.get(WorkflowConstants.CONTEXT_ENTRY_CLASS_PK));
		}

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			AssertUtils.assertFailure(
				PrincipalException.MustHavePermission.class,
				StringBundler.concat(
					"User ", user.getUserId(), " must have ", ActionKeys.UPDATE,
					" permission for ", WorkflowInstance.class.getName(),
					StringPool.SPACE, kaleoInstance.getKaleoInstanceId()),
				() -> _kaleoInstanceService.updateKaleoInstance(
					kaleoInstance.getKaleoInstanceId(), null));
		}
	}

	private KaleoInstance _addKaleoInstance() throws Exception {
		_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
			TestPropsValues.getUserId(), TestPropsValues.getCompanyId(), 0,
			BlogsEntry.class.getName(), 0, 0, "Single Approver", 1);

		BlogsEntry blogsEntry = BlogsTestUtil.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));

		_workflowDefinitionLinkLocalService.updateWorkflowDefinitionLink(
			TestPropsValues.getUserId(), TestPropsValues.getCompanyId(), 0,
			BlogsEntry.class.getName(), 0, 0, null);

		WorkflowInstanceLink workflowInstanceLink =
			_workflowInstanceLinkLocalService.getWorkflowInstanceLink(
				blogsEntry.getCompanyId(), blogsEntry.getGroupId(),
				BlogsEntry.class.getName(), blogsEntry.getEntryId());

		return _kaleoInstanceLocalService.getKaleoInstance(
			workflowInstanceLink.getWorkflowInstanceId());
	}

	private void _addStartWorkflowInstancePermission(User user)
		throws Exception {

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR,
			WorkflowConstants.RESOURCE_NAME, ResourceConstants.SCOPE_GROUP,
			String.valueOf(TestPropsValues.getGroupId()),
			WorkflowActionKeys.START_WORKFLOW_INSTANCE);

		_roleLocalService.addUserRole(user.getUserId(), role);
	}

	private User _addUser() throws Exception {
		User user = UserTestUtil.addUser();

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		PrincipalThreadLocal.setName(user.getUserId());

		return user;
	}

	private byte[] _getContentBytes(String fileName) throws Exception {
		Class<?> clazz = getClass();

		String content = StringUtil.read(
			clazz.getClassLoader(),
			"com/liferay/portal/workflow/kaleo/dependencies/" + fileName);

		return content.getBytes();
	}

	private void _testAddKaleoInstance() throws Exception {

		// Group ID as 0

		ConfigurationTestUtil.saveConfiguration(
			_configurationAdmin.getConfiguration(
				WorkflowDefinitionConfiguration.class.getName(),
				StringPool.QUESTION),
			HashMapDictionaryBuilder.<String, Object>put(
				"company.administrator.can.publish", true
			).build());

		User user1 = _addUser();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		AccountEntry accountEntry1 = _accountEntryLocalService.addAccountEntry(
			RandomTestUtil.randomString(), user1.getUserId(),
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			RandomTestUtil.randomString() + "@liferay.com", null,
			RandomTestUtil.randomString(),
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED, serviceContext);

		WorkflowDefinition workflowDefinition =
			_workflowDefinitionManager.deployWorkflowDefinition(
				_getContentBytes("valid-workflow-definition.xml"),
				TestPropsValues.getCompanyId(), null,
				accountEntry1.getAccountEntryGroupId(),
				RandomTestUtil.randomString(),
				WorkflowDefinitionConstants.SCOPE_AI, false,
				RandomTestUtil.randomString(), user1.getUserId());

		ConfigurationTestUtil.saveConfiguration(
			_configurationAdmin.getConfiguration(
				WorkflowDefinitionConfiguration.class.getName(),
				StringPool.QUESTION),
			HashMapDictionaryBuilder.<String, Object>put(
				"company.administrator.can.publish", false
			).build());

		serviceContext.setScopeGroupId(0);

		AssertUtils.assertFailure(
			WorkflowException.class,
			StringBundler.concat(
				PrincipalException.MustHavePermission.class.getName(),
				": User ", user1.getUserId(), " must have ",
				ActionKeys.ADD_INSTANCE, " permission for ",
				WorkflowConstants.RESOURCE_NAME, StringPool.SPACE),
			() -> _workflowInstanceManager.startWorkflowInstance(
				TestPropsValues.getCompanyId(), 0, user1.getUserId(),
				workflowDefinition.getName(), workflowDefinition.getVersion(),
				null,
				HashMapBuilder.<String, Serializable>put(
					WorkflowConstants.CONTEXT_SERVICE_CONTEXT, serviceContext
				).build()));

		// Group ID as account entry group ID

		serviceContext.setScopeGroupId(accountEntry1.getAccountEntryGroupId());

		Assert.assertNotNull(
			_workflowInstanceManager.startWorkflowInstance(
				TestPropsValues.getCompanyId(),
				accountEntry1.getAccountEntryGroupId(), user1.getUserId(),
				workflowDefinition.getName(), workflowDefinition.getVersion(),
				null,
				HashMapBuilder.<String, Serializable>put(
					WorkflowConstants.CONTEXT_SERVICE_CONTEXT, serviceContext
				).build()));

		// Group ID as another account entry group ID

		User user2 = UserTestUtil.addUser();

		AccountEntry accountEntry2 = _accountEntryLocalService.addAccountEntry(
			RandomTestUtil.randomString(), user2.getUserId(),
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			RandomTestUtil.randomString() + "@liferay.com", null,
			RandomTestUtil.randomString(),
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED, serviceContext);

		serviceContext.setScopeGroupId(accountEntry2.getAccountEntryGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2)) {

			AssertUtils.assertFailure(
				WorkflowException.class,
				StringBundler.concat(
					PrincipalException.MustHavePermission.class.getName(),
					": User ", user2.getUserId(), " must have ",
					ActionKeys.ADD_INSTANCE, " permission for ",
					WorkflowConstants.RESOURCE_NAME, StringPool.SPACE),
				() -> _workflowInstanceManager.startWorkflowInstance(
					TestPropsValues.getCompanyId(),
					accountEntry2.getAccountEntryGroupId(), user2.getUserId(),
					workflowDefinition.getName(),
					workflowDefinition.getVersion(), null,
					HashMapBuilder.<String, Serializable>put(
						WorkflowConstants.CONTEXT_SERVICE_CONTEXT,
						serviceContext
					).build()));
		}

		// Group ID as nonaccount entry group ID

		serviceContext.setScopeGroupId(TestPropsValues.getGroupId());

		AssertUtils.assertFailure(
			WorkflowException.class,
			StringBundler.concat(
				PrincipalException.MustHavePermission.class.getName(),
				": User ", user1.getUserId(), " must have ",
				ActionKeys.ADD_INSTANCE, " permission for ",
				WorkflowConstants.RESOURCE_NAME, StringPool.SPACE),
			() -> _workflowInstanceManager.startWorkflowInstance(
				TestPropsValues.getCompanyId(), TestPropsValues.getGroupId(),
				user1.getUserId(), workflowDefinition.getName(),
				workflowDefinition.getVersion(), null,
				HashMapBuilder.<String, Serializable>put(
					WorkflowConstants.CONTEXT_SERVICE_CONTEXT, serviceContext
				).build()));

		// Workflow definition in the L_AI_HUB account entry group and group ID
		// as account entry group ID

		AccountEntry aiHubAccountEntry =
			_accountEntryLocalService.fetchAccountEntryByExternalReferenceCode(
				"L_AI_HUB", TestPropsValues.getCompanyId());

		if (aiHubAccountEntry == null) {
			aiHubAccountEntry = _accountEntryLocalService.addAccountEntry(
				"L_AI_HUB", TestPropsValues.getUserId(),
				AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				null, RandomTestUtil.randomString() + "@liferay.com", null,
				RandomTestUtil.randomString(),
				AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
				WorkflowConstants.STATUS_APPROVED, serviceContext);
		}

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			aiHubAccountEntry.getAccountEntryId(), user1.getUserId());

		WorkflowDefinition aiHubWorkflowDefinition;

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				TestPropsValues.getUser())) {

			aiHubWorkflowDefinition =
				_workflowDefinitionManager.deployWorkflowDefinition(
					_getContentBytes("valid-workflow-definition.xml"),
					TestPropsValues.getCompanyId(), null,
					aiHubAccountEntry.getAccountEntryGroupId(),
					RandomTestUtil.randomString(),
					WorkflowDefinitionConstants.SCOPE_AI, false,
					RandomTestUtil.randomString(), TestPropsValues.getUserId());
		}

		serviceContext.setScopeGroupId(accountEntry1.getAccountEntryGroupId());

		Assert.assertNotNull(
			_workflowInstanceManager.startWorkflowInstance(
				TestPropsValues.getCompanyId(),
				accountEntry1.getAccountEntryGroupId(), user1.getUserId(),
				aiHubWorkflowDefinition.getName(),
				aiHubWorkflowDefinition.getVersion(), null,
				HashMapBuilder.<String, Serializable>put(
					WorkflowConstants.CONTEXT_SERVICE_CONTEXT, serviceContext
				).build()));
	}

	private void _testAddKaleoInstanceWithEntry() throws Exception {

		// Blogs entry in another group

		User user = UserTestUtil.addUser();

		_addStartWorkflowInstancePermission(user);

		BlogsEntry blogsEntry1 = BlogsTestUtil.addEntry(
			user.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(user.getGroupId()));

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			AssertUtils.assertFailure(
				PrincipalException.class,
				StringBundler.concat(
					BlogsEntry.class.getName(), " with primary key ",
					blogsEntry1.getEntryId(), " is not in group ",
					TestPropsValues.getGroupId()),
				() -> _kaleoInstanceService.addKaleoInstance(
					"Single Approver", 1, null,
					HashMapBuilder.<String, Serializable>put(
						WorkflowConstants.CONTEXT_ENTRY_CLASS_NAME,
						BlogsEntry.class.getName()
					).put(
						WorkflowConstants.CONTEXT_ENTRY_CLASS_PK,
						String.valueOf(blogsEntry1.getEntryId())
					).put(
						WorkflowConstants.CONTEXT_SERVICE_CONTEXT,
						serviceContext
					).build(),
					serviceContext, false));
		}

		// Blogs entry with update permission

		BlogsEntry blogsEntry2 = BlogsTestUtil.addEntry(
			user.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			KaleoInstance kaleoInstance =
				_kaleoInstanceService.addKaleoInstance(
					"Single Approver", 1, null,
					HashMapBuilder.<String, Serializable>put(
						WorkflowConstants.CONTEXT_ENTRY_CLASS_NAME,
						BlogsEntry.class.getName()
					).put(
						WorkflowConstants.CONTEXT_ENTRY_CLASS_PK,
						String.valueOf(blogsEntry2.getEntryId())
					).put(
						WorkflowConstants.CONTEXT_ENTRY_TYPE,
						RandomTestUtil.randomString()
					).put(
						WorkflowConstants.CONTEXT_SERVICE_CONTEXT,
						serviceContext
					).put(
						WorkflowConstants.CONTEXT_USER_ID,
						String.valueOf(TestPropsValues.getUserId())
					).build(),
					serviceContext, false);

			Map<String, Serializable> workflowContext =
				WorkflowContextUtil.convert(kaleoInstance.getWorkflowContext());

			Assert.assertEquals(
				String.valueOf(user.getUserId()),
				workflowContext.get(WorkflowConstants.CONTEXT_USER_ID));
		}

		// Blogs entry without update permission

		BlogsEntry blogsEntry3 = BlogsTestUtil.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			AssertUtils.assertFailure(
				PrincipalException.MustHavePermission.class,
				StringBundler.concat(
					"User ", user.getUserId(), " must have ", ActionKeys.UPDATE,
					" permission for ", BlogsEntry.class.getName(),
					StringPool.SPACE, blogsEntry3.getEntryId()),
				() -> _kaleoInstanceService.addKaleoInstance(
					"Single Approver", 1, null,
					HashMapBuilder.<String, Serializable>put(
						WorkflowConstants.CONTEXT_ENTRY_CLASS_NAME,
						BlogsEntry.class.getName()
					).put(
						WorkflowConstants.CONTEXT_ENTRY_CLASS_PK,
						String.valueOf(blogsEntry3.getEntryId())
					).put(
						WorkflowConstants.CONTEXT_SERVICE_CONTEXT,
						serviceContext
					).build(),
					serviceContext, false));
		}
	}

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	@Inject
	private KaleoInstanceLocalService _kaleoInstanceLocalService;

	@Inject
	private KaleoInstanceService _kaleoInstanceService;

	private String _originalName;
	private PermissionChecker _originalPermissionChecker;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

	@Inject
	private WorkflowDefinitionManager _workflowDefinitionManager;

	@Inject
	private WorkflowInstanceLinkLocalService _workflowInstanceLinkLocalService;

	@Inject
	private WorkflowInstanceManager _workflowInstanceManager;

}