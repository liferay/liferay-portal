/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.message.boards.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.message.boards.constants.MBCategoryConstants;
import com.liferay.message.boards.constants.MBMessageConstants;
import com.liferay.message.boards.exception.NoSuchCategoryException;
import com.liferay.message.boards.exception.NoSuchMessageException;
import com.liferay.message.boards.exception.NoSuchThreadException;
import com.liferay.message.boards.model.MBCategory;
import com.liferay.message.boards.model.MBMessage;
import com.liferay.message.boards.service.MBBanLocalServiceUtil;
import com.liferay.message.boards.service.MBCategoryServiceUtil;
import com.liferay.message.boards.service.MBMessageLocalServiceUtil;
import com.liferay.message.boards.service.MBMessageServiceUtil;
import com.liferay.message.boards.test.util.MBTestUtil;
import com.liferay.petra.io.unsync.UnsyncByteArrayInputStream;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.dao.db.DBType;
import com.liferay.portal.kernel.dao.orm.QueryDefinition;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.dao.search.SearchContainer;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.service.permission.ModelPermissionsFactory;
import com.liferay.portal.kernel.service.persistence.impl.BasePersistenceImpl;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.constants.ServiceTestConstants;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.ObjectValuePair;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.test.security.permission.DoAsUserThread;
import com.liferay.rss.util.RSSUtil;

import java.io.InputStream;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.hibernate.engine.jdbc.spi.SqlExceptionHelper;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alexander Chow
 */
@RunWith(Arquillian.class)
public class MBMessageServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		String name = "Test Category";
		String description = "This is a test category.";
		String displayStyle = MBCategoryConstants.DEFAULT_DISPLAY_STYLE;
		String emailAddress = null;
		String inProtocol = null;
		String inServerName = null;
		int inServerPort = 0;
		boolean inUseSSL = false;
		String inUserName = null;
		String inPassword = null;
		int inReadInterval = 0;
		String outEmailAddress = null;
		boolean outCustom = false;
		String outServerName = null;
		int outServerPort = 0;
		boolean outUseSSL = false;
		String outUserName = null;
		String outPassword = null;
		boolean allowAnonymous = false;
		boolean mailingListActive = false;

		_group = GroupTestUtil.addGroup();

		_users = new User[ServiceTestConstants.THREAD_COUNT];

		for (int i = 0; i < ServiceTestConstants.THREAD_COUNT; i++) {
			User user = UserTestUtil.addUser(_group.getGroupId());

			_users[i] = user;
		}

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setModelPermissions(
			ModelPermissionsFactory.create(
				new String[] {ActionKeys.ADD_MESSAGE, ActionKeys.VIEW},
				new String[] {ActionKeys.ADD_MESSAGE, ActionKeys.VIEW},
				MBCategory.class.getName()));

		_category = MBCategoryServiceUtil.addCategory(
			null, MBCategoryConstants.DEFAULT_PARENT_CATEGORY_ID, name,
			description, displayStyle, emailAddress, inProtocol, inServerName,
			inServerPort, inUseSSL, inUserName, inPassword, inReadInterval,
			outEmailAddress, outCustom, outServerName, outServerPort, outUseSSL,
			outUserName, outPassword, allowAnonymous, mailingListActive,
			serviceContext);
	}

	@Test
	@TestInfo("LPD-121189")
	public void testAddMessage() throws Exception {
		Assert.assertThrows(
			NoSuchCategoryException.class,
			() -> MBMessageServiceUtil.addMessage(
				TestPropsValues.getGroupId(), _category.getCategoryId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				MBMessageConstants.DEFAULT_FORMAT, new ArrayList<>(), false,
				0.0, false,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId())));
	}

	@Test
	public void testAddMessageAttachment() throws Exception {
		MBMessage message = _addMessage();
		User user = _users[0];

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> MBMessageServiceUtil.addMessageAttachment(
						message.getMessageId(),
						RandomTestUtil.randomString() + ".txt",
						FileUtil.createTempFile(RandomTestUtil.randomBytes()),
						ContentTypes.TEXT_PLAIN));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.UPDATE}, mustHavePermission.actionId);
			Assert.assertEquals(
				message.getMessageId(), mustHavePermission.resourceId);
			Assert.assertEquals(
				MBMessage.class.getName(), mustHavePermission.resourceName);
		}
	}

	@Test
	public void testAddMessagesConcurrently() throws Exception {
		DoAsUserThread[] doAsUserThreads = new DoAsUserThread[_users.length];

		for (int i = 0; i < doAsUserThreads.length; i++) {
			String subject = "Test Message " + i;

			doAsUserThreads[i] = new AddMessageThread(
				_users[i].getUserId(), subject);
		}

		try (LogCapture logCapture1 = LoggerTestUtil.configureLog4JLogger(
				BasePersistenceImpl.class.getName(), LoggerTestUtil.ERROR);
			LogCapture logCapture2 = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.spring.transaction." +
					"DefaultTransactionExecutor",
				LoggerTestUtil.ERROR);
			LogCapture logCapture3 = LoggerTestUtil.configureLog4JLogger(
				DoAsUserThread.class.getName(), LoggerTestUtil.ERROR);
			LogCapture logCapture4 = LoggerTestUtil.configureLog4JLogger(
				SqlExceptionHelper.class.getName(), LoggerTestUtil.ERROR);
			LogCapture logCapture5 = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.messaging.internal.SynchronousDestination",
				LoggerTestUtil.ERROR)) {

			for (DoAsUserThread doAsUserThread : doAsUserThreads) {
				doAsUserThread.start();
			}

			for (DoAsUserThread doAsUserThread : doAsUserThreads) {
				doAsUserThread.join();
			}

			if (DBManagerUtil.getDBType() == DBType.HYPERSONIC) {
				for (LogEntry logEntry : logCapture2.getLogEntries()) {
					String message = logEntry.getMessage();

					Assert.assertTrue(
						message.startsWith(
							"Application exception overridden by commit " +
								"exception"));
				}

				for (LogEntry logEntry : logCapture5.getLogEntries()) {
					String message = logEntry.getMessage();

					Assert.assertTrue(
						message.startsWith("Unable to process message"));
				}
			}
		}

		int successCount = 0;

		for (DoAsUserThread doAsUserThread : doAsUserThreads) {
			if (!doAsUserThread.isSuccess()) {
				continue;
			}

			successCount++;
		}

		Assert.assertTrue(
			StringBundler.concat(
				"Only ", successCount, " out of ", _users.length,
				" threads added messages successfully"),
			successCount == _users.length);
	}

	@Test
	@TestInfo("LPD-121189")
	public void testAddTempAttachment() throws Exception {
		Assert.assertThrows(
			NoSuchCategoryException.class,
			() -> MBMessageServiceUtil.addTempAttachment(
				TestPropsValues.getGroupId(), _category.getCategoryId(),
				MBMessageConstants.TEMP_FOLDER_NAME,
				RandomTestUtil.randomString(),
				new UnsyncByteArrayInputStream(RandomTestUtil.randomBytes()),
				ContentTypes.TEXT_PLAIN));
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	public void testBannedUserCannotAddMessageInCategory() throws Exception {
		User user = _users[0];

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group, TestPropsValues.getUserId());

		MBBanLocalServiceUtil.addBan(
			TestPropsValues.getUserId(), user.getUserId(), serviceContext);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			MBMessageServiceUtil.addMessage(
				_group.getGroupId(), _category.getCategoryId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				MBMessageConstants.DEFAULT_FORMAT, new ArrayList<>(), false,
				0.0, false, serviceContext);
		}
	}

	@Test(expected = PrincipalException.MustHavePermission.class)
	public void testBannedUserCannotAddRootMessage() throws Exception {
		User user = _users[0];

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group, TestPropsValues.getUserId());

		MBBanLocalServiceUtil.addBan(
			TestPropsValues.getUserId(), user.getUserId(), serviceContext);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			MBMessageServiceUtil.addMessage(
				_group.getGroupId(),
				MBCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				MBMessageConstants.DEFAULT_FORMAT, new ArrayList<>(), false,
				0.0, false, serviceContext);
		}
	}

	@Test
	@TestInfo("LPD-121189")
	public void testDeleteTempAttachment() throws Exception {
		Assert.assertThrows(
			NoSuchCategoryException.class,
			() -> MBMessageServiceUtil.deleteTempAttachment(
				TestPropsValues.getGroupId(), _category.getCategoryId(),
				MBMessageConstants.TEMP_FOLDER_NAME,
				RandomTestUtil.randomString()));
	}

	@Test
	public void testGetCategoryMessagesCount() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAddGuestPermissions(false);

		MBMessageServiceUtil.addMessage(
			_group.getGroupId(), _category.getCategoryId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			MBMessageConstants.DEFAULT_FORMAT, new ArrayList<>(), false, 0.0,
			false, serviceContext);

		Assert.assertEquals(
			1,
			MBMessageServiceUtil.getCategoryMessagesCount(
				_group.getGroupId(), _category.getCategoryId(),
				WorkflowConstants.STATUS_ANY));
		Assert.assertEquals(
			1,
			MBMessageServiceUtil.getCategoryMessagesCount(
				_group.getGroupId(), _category.getCategoryId(),
				WorkflowConstants.STATUS_APPROVED));

		_user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			Assert.assertEquals(
				0,
				MBMessageServiceUtil.getCategoryMessagesCount(
					_group.getGroupId(), _category.getCategoryId(),
					WorkflowConstants.STATUS_ANY));
			Assert.assertEquals(
				0,
				MBMessageServiceUtil.getCategoryMessagesCount(
					_group.getGroupId(), _category.getCategoryId(),
					WorkflowConstants.STATUS_APPROVED));
		}
	}

	@Test
	public void testGetCategoryMessagesRSS() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		MBCategory category = MBCategoryServiceUtil.addCategory(
			null, MBCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			serviceContext);

		_user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> MBMessageServiceUtil.getCategoryMessagesRSS(
						_group.getGroupId(), category.getCategoryId(),
						WorkflowConstants.STATUS_APPROVED,
						SearchContainer.DEFAULT_DELTA, RSSUtil.FORMAT_DEFAULT,
						RSSUtil.VERSION_DEFAULT, RSSUtil.DISPLAY_STYLE_TITLE,
						RandomTestUtil.randomString(),
						RandomTestUtil.randomString(), null));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.VIEW}, mustHavePermission.actionId);
			Assert.assertEquals(
				category.getCategoryId(), mustHavePermission.resourceId);
		}
	}

	@Test
	@TestInfo("LPD-115514")
	public void testGetChildMessages() throws Exception {
		MBMessage message = _addMessage();

		List<MBMessage> childMessages = MBMessageServiceUtil.getChildMessages(
			message.getMessageId(), false,
			new QueryDefinition<>(WorkflowConstants.STATUS_ANY));

		Assert.assertEquals(childMessages.toString(), 2, childMessages.size());

		User user = _users[0];

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			childMessages = MBMessageServiceUtil.getChildMessages(
				message.getMessageId(), false,
				new QueryDefinition<>(WorkflowConstants.STATUS_ANY));

			MBMessage childMessage = childMessages.get(0);

			Assert.assertEquals(
				WorkflowConstants.STATUS_APPROVED, childMessage.getStatus());

			Assert.assertEquals(
				childMessages.toString(), 1, childMessages.size());
		}

		_user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			Assert.assertThrows(
				NoSuchMessageException.class,
				() -> MBMessageServiceUtil.getChildMessages(
					MBMessageConstants.DEFAULT_PARENT_MESSAGE_ID, false,
					new QueryDefinition<>(WorkflowConstants.STATUS_ANY)));

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> MBMessageServiceUtil.getChildMessages(
						message.getMessageId(), false,
						new QueryDefinition<>(WorkflowConstants.STATUS_ANY)));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.VIEW}, mustHavePermission.actionId);
			Assert.assertEquals(
				message.getMessageId(), mustHavePermission.resourceId);
			Assert.assertEquals(
				MBMessage.class.getName(), mustHavePermission.resourceName);
		}
	}

	@Test
	@TestInfo("LPD-115514")
	public void testGetChildMessagesCount() throws Exception {
		MBMessage message = _addMessage();

		Assert.assertEquals(
			2,
			MBMessageServiceUtil.getChildMessagesCount(
				message.getMessageId(), false,
				new QueryDefinition<>(WorkflowConstants.STATUS_ANY)));

		User user = _users[0];

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			Assert.assertEquals(
				1,
				MBMessageServiceUtil.getChildMessagesCount(
					message.getMessageId(), false,
					new QueryDefinition<>(WorkflowConstants.STATUS_ANY)));
		}

		_user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			Assert.assertThrows(
				NoSuchMessageException.class,
				() -> MBMessageServiceUtil.getChildMessagesCount(
					MBMessageConstants.DEFAULT_PARENT_MESSAGE_ID, false,
					new QueryDefinition<>(WorkflowConstants.STATUS_ANY)));

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> MBMessageServiceUtil.getChildMessagesCount(
						message.getMessageId(), false,
						new QueryDefinition<>(WorkflowConstants.STATUS_ANY)));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.VIEW}, mustHavePermission.actionId);
			Assert.assertEquals(
				message.getMessageId(), mustHavePermission.resourceId);
			Assert.assertEquals(
				MBMessage.class.getName(), mustHavePermission.resourceName);
		}
	}

	@Test
	public void testGetCompanyMessagesRSS() throws Exception {
		_addRSSMessages();

		Assert.assertEquals(
			SearchContainer.MAX_DELTA,
			_getEntriesCount(
				MBMessageServiceUtil.getCompanyMessagesRSS(
					TestPropsValues.getCompanyId(),
					WorkflowConstants.STATUS_APPROVED,
					SearchContainer.MAX_DELTA + 1, RSSUtil.FORMAT_DEFAULT,
					RSSUtil.VERSION_DEFAULT, RSSUtil.DISPLAY_STYLE_TITLE,
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(), null)));

		User guestUser = UserLocalServiceUtil.getGuestUser(
			TestPropsValues.getCompanyId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				guestUser, PermissionCheckerFactoryUtil.create(guestUser))) {

			Assert.assertEquals(
				0,
				_getEntriesCount(
					MBMessageServiceUtil.getCompanyMessagesRSS(
						TestPropsValues.getCompanyId(),
						WorkflowConstants.STATUS_APPROVED,
						SearchContainer.MAX_DELTA, RSSUtil.FORMAT_DEFAULT,
						RSSUtil.VERSION_DEFAULT, RSSUtil.DISPLAY_STYLE_TITLE,
						RandomTestUtil.randomString(),
						RandomTestUtil.randomString(), null)));
		}
	}

	@Test
	public void testGetGroupMessagesRSS() throws Exception {
		_addRSSMessages();

		Assert.assertEquals(
			SearchContainer.MAX_DELTA,
			_getEntriesCount(
				MBMessageServiceUtil.getGroupMessagesRSS(
					_group.getGroupId(), TestPropsValues.getUserId(),
					WorkflowConstants.STATUS_APPROVED,
					SearchContainer.MAX_DELTA, RSSUtil.FORMAT_DEFAULT,
					RSSUtil.VERSION_DEFAULT, RSSUtil.DISPLAY_STYLE_TITLE,
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(), null)));
		Assert.assertEquals(
			SearchContainer.MAX_DELTA,
			_getEntriesCount(
				MBMessageServiceUtil.getGroupMessagesRSS(
					_group.getGroupId(), WorkflowConstants.STATUS_APPROVED,
					SearchContainer.MAX_DELTA, RSSUtil.FORMAT_DEFAULT,
					RSSUtil.VERSION_DEFAULT, RSSUtil.DISPLAY_STYLE_TITLE,
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString(), null)));

		User guestUser = UserLocalServiceUtil.getGuestUser(
			TestPropsValues.getCompanyId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				guestUser, PermissionCheckerFactoryUtil.create(guestUser))) {

			Assert.assertEquals(
				0,
				_getEntriesCount(
					MBMessageServiceUtil.getGroupMessagesRSS(
						_group.getGroupId(), TestPropsValues.getUserId(),
						WorkflowConstants.STATUS_APPROVED,
						SearchContainer.MAX_DELTA, RSSUtil.FORMAT_DEFAULT,
						RSSUtil.VERSION_DEFAULT, RSSUtil.DISPLAY_STYLE_TITLE,
						RandomTestUtil.randomString(),
						RandomTestUtil.randomString(), null)));
			Assert.assertEquals(
				0,
				_getEntriesCount(
					MBMessageServiceUtil.getGroupMessagesRSS(
						_group.getGroupId(), WorkflowConstants.STATUS_APPROVED,
						SearchContainer.MAX_DELTA, RSSUtil.FORMAT_DEFAULT,
						RSSUtil.VERSION_DEFAULT, RSSUtil.DISPLAY_STYLE_TITLE,
						RandomTestUtil.randomString(),
						RandomTestUtil.randomString(), null)));
		}
	}

	@Test
	@TestInfo("LPD-116228")
	public void testGetThreadMessages() throws Exception {
		MBMessage message = _addMessage();

		List<MBMessage> threadMessages = MBMessageServiceUtil.getThreadMessages(
			_group.getGroupId(), _category.getCategoryId(),
			message.getThreadId(), WorkflowConstants.STATUS_ANY,
			QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		Assert.assertEquals(
			threadMessages.toString(), 3, threadMessages.size());

		Assert.assertThrows(
			NoSuchThreadException.class,
			() -> MBMessageServiceUtil.getThreadMessages(
				TestPropsValues.getGroupId(), _category.getCategoryId(),
				message.getThreadId(), WorkflowConstants.STATUS_ANY,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS));
		Assert.assertThrows(
			NoSuchThreadException.class,
			() -> MBMessageServiceUtil.getThreadMessages(
				_group.getGroupId(),
				MBCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
				message.getThreadId(), WorkflowConstants.STATUS_ANY,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS));

		User user = _users[0];

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			threadMessages = MBMessageServiceUtil.getThreadMessages(
				_group.getGroupId(), _category.getCategoryId(),
				message.getThreadId(), WorkflowConstants.STATUS_ANY,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

			Assert.assertEquals(
				threadMessages.toString(), 2, threadMessages.size());

			for (MBMessage threadMessage : threadMessages) {
				Assert.assertEquals(
					WorkflowConstants.STATUS_APPROVED,
					threadMessage.getStatus());
			}

			threadMessages = MBMessageServiceUtil.getThreadMessages(
				_group.getGroupId(), _category.getCategoryId(),
				message.getThreadId(), WorkflowConstants.STATUS_DRAFT,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

			Assert.assertEquals(
				threadMessages.toString(), 2, threadMessages.size());
		}

		_user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> MBMessageServiceUtil.getThreadMessages(
						_group.getGroupId(), _category.getCategoryId(),
						message.getThreadId(), WorkflowConstants.STATUS_ANY,
						QueryUtil.ALL_POS, QueryUtil.ALL_POS));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.VIEW}, mustHavePermission.actionId);
			Assert.assertEquals(
				message.getMessageId(), mustHavePermission.resourceId);
			Assert.assertEquals(
				MBMessage.class.getName(), mustHavePermission.resourceName);
		}
	}

	@Test
	@TestInfo("LPD-116228")
	public void testGetThreadMessagesCount() throws Exception {
		MBMessage message = _addMessage();

		Assert.assertEquals(
			3,
			MBMessageServiceUtil.getThreadMessagesCount(
				_group.getGroupId(), _category.getCategoryId(),
				message.getThreadId(), WorkflowConstants.STATUS_ANY));

		Assert.assertThrows(
			NoSuchThreadException.class,
			() -> MBMessageServiceUtil.getThreadMessagesCount(
				TestPropsValues.getGroupId(), _category.getCategoryId(),
				message.getThreadId(), WorkflowConstants.STATUS_ANY));
		Assert.assertThrows(
			NoSuchThreadException.class,
			() -> MBMessageServiceUtil.getThreadMessagesCount(
				_group.getGroupId(),
				MBCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
				message.getThreadId(), WorkflowConstants.STATUS_ANY));

		User user = _users[0];

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			Assert.assertEquals(
				2,
				MBMessageServiceUtil.getThreadMessagesCount(
					_group.getGroupId(), _category.getCategoryId(),
					message.getThreadId(), WorkflowConstants.STATUS_ANY));
			Assert.assertEquals(
				2,
				MBMessageServiceUtil.getThreadMessagesCount(
					_group.getGroupId(), _category.getCategoryId(),
					message.getThreadId(), WorkflowConstants.STATUS_DRAFT));
		}

		_user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user, PermissionCheckerFactoryUtil.create(_user))) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> MBMessageServiceUtil.getThreadMessagesCount(
						_group.getGroupId(), _category.getCategoryId(),
						message.getThreadId(), WorkflowConstants.STATUS_ANY));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.VIEW}, mustHavePermission.actionId);
			Assert.assertEquals(
				message.getMessageId(), mustHavePermission.resourceId);
			Assert.assertEquals(
				MBMessage.class.getName(), mustHavePermission.resourceName);
		}
	}

	@Test
	public void testRestoreMessageAttachmentFromTrash() throws Exception {
		String fileName = RandomTestUtil.randomString() + ".txt";
		MBMessage message = _addMessage();

		MBMessageLocalServiceUtil.addMessageAttachment(
			TestPropsValues.getUserId(), message.getMessageId(), fileName,
			FileUtil.createTempFile(RandomTestUtil.randomBytes()),
			ContentTypes.TEXT_PLAIN);

		MBMessageLocalServiceUtil.moveMessageAttachmentToTrash(
			TestPropsValues.getUserId(), message.getMessageId(), fileName);

		User user = _users[0];

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, PermissionCheckerFactoryUtil.create(user))) {

			PrincipalException.MustHavePermission mustHavePermission =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() ->
						MBMessageServiceUtil.restoreMessageAttachmentFromTrash(
							message.getMessageId(), fileName));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.UPDATE}, mustHavePermission.actionId);
			Assert.assertEquals(
				message.getMessageId(), mustHavePermission.resourceId);
			Assert.assertEquals(
				MBMessage.class.getName(), mustHavePermission.resourceName);
		}
	}

	private MBMessage _addMessage() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAddGuestPermissions(false);

		MBMessage message = MBMessageServiceUtil.addMessage(
			_group.getGroupId(), _category.getCategoryId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			MBMessageConstants.DEFAULT_FORMAT, new ArrayList<>(), false, 0.0,
			false, serviceContext);

		MBMessageServiceUtil.addMessage(
			null, message.getMessageId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), MBMessageConstants.DEFAULT_FORMAT,
			new ArrayList<>(), false, 0.0, false, serviceContext);

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		MBMessageServiceUtil.addMessage(
			null, message.getMessageId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), MBMessageConstants.DEFAULT_FORMAT,
			new ArrayList<>(), false, 0.0, false, serviceContext);

		return message;
	}

	private void _addRSSMessages() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setCreateDate(
			new Date(System.currentTimeMillis() - Time.DAY));

		MBTestUtil.addMessage(
			_group.getGroupId(), TestPropsValues.getUserId(),
			_category.getCategoryId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), serviceContext);

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);
		serviceContext.setCreateDate(null);

		MBCategory category = MBCategoryServiceUtil.addCategory(
			null, MBCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			serviceContext);

		serviceContext.setAddGuestPermissions(true);

		for (int i = 0; i < SearchContainer.MAX_DELTA; i++) {
			MBTestUtil.addMessage(
				_group.getGroupId(), TestPropsValues.getUserId(),
				category.getCategoryId(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), serviceContext);
		}
	}

	private int _getEntriesCount(String rss) {
		return StringUtil.count(rss, "<entry>");
	}

	private MBCategory _category;

	@DeleteAfterTestRun
	private Group _group;

	@DeleteAfterTestRun
	private User _user;

	@DeleteAfterTestRun
	private User[] _users;

	private class AddMessageThread extends DoAsUserThread {

		public AddMessageThread(long userId, String subject) {
			super(userId, ServiceTestConstants.RETRY_COUNT);

			_subject = subject;
		}

		@Override
		protected void doRun() throws Exception {
			String body = "This is a test message.";
			List<ObjectValuePair<String, InputStream>> inputStreamOVPs =
				new ArrayList<>();
			boolean anonymous = false;
			double priority = 0.0;
			boolean allowPingbacks = false;

			ServiceContext serviceContext = new ServiceContext();

			serviceContext.setAddGroupPermissions(true);
			serviceContext.setAddGuestPermissions(true);

			MBMessage mbMessage = MBMessageServiceUtil.addMessage(
				_category.getGroupId(), _category.getCategoryId(), _subject,
				body, MBMessageConstants.DEFAULT_FORMAT, inputStreamOVPs,
				anonymous, priority, allowPingbacks, serviceContext);

			MBMessageLocalServiceUtil.deleteMessage(mbMessage);
		}

		private final String _subject;

	}

}