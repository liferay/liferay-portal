/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.internal.messaging.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.portal.kernel.backgroundtask.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskManager;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.NoSuchUserException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.messaging.Message;
import com.liferay.portal.kernel.messaging.MessageBus;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jose Luis Navarro
 */
@RunWith(Arquillian.class)
public class LaunchSetScheduledPublishMessageListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		_journalArticle = JournalTestUtil.addArticle(
			_group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_launchSetObjectEntry = _addObjectEntry(
			"LaunchSet",
			HashMapBuilder.<String, Serializable>put(
				"name", RandomTestUtil.randomString()
			).build());
	}

	@After
	public void tearDown() throws Exception {
		for (BackgroundTask backgroundTask : _getBackgroundTasks()) {
			_backgroundTaskManager.deleteBackgroundTask(
				backgroundTask.getBackgroundTaskId());
		}

		_objectEntryLocalService.deleteObjectEntry(
			_launchSetObjectEntry.getObjectEntryId());

		ServiceContextThreadLocal.popServiceContext();
	}

	@Test
	public void testReceive() throws Exception {

		// Launch set that is not scheduled

		String title = RandomTestUtil.randomString();

		_updateLaunchSetDraft(
			_addLaunchEntryObjectEntry(
				JournalArticle.class.getName(),
				_journalArticle.getResourcePrimKey(),
				String.valueOf(_journalArticle.getVersion())),
			title);

		_receive(_launchSetObjectEntry.getObjectEntryId());

		_assertStatus(WorkflowConstants.STATUS_DRAFT);

		List<BackgroundTask> backgroundTasks = _getBackgroundTasks();

		Assert.assertEquals(
			backgroundTasks.toString(), 0, backgroundTasks.size());

		Assert.assertNotEquals(title, _getPublishedTitle());

		// Missing launch set, for example deleted after it was scheduled

		_receive(RandomTestUtil.randomLong());

		// Scheduled launch set

		_updateStatus(WorkflowConstants.STATUS_SCHEDULED);

		_receive(_launchSetObjectEntry.getObjectEntryId());

		_assertBackgroundTasks(1, BackgroundTaskConstants.STATUS_SUCCESSFUL);
		_assertStatus(WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(title, _getPublishedTitle());

		// Scheduled launch set whose user is missing

		_updateStatus(WorkflowConstants.STATUS_SCHEDULED);

		long userId = RandomTestUtil.randomLong();

		String message = "No User exists with the primary key " + userId;

		_receiveWithError(NoSuchUserException.class, message, null, userId);

		_assertBackgroundTasks(2, BackgroundTaskConstants.STATUS_FAILED);
		_assertLaunchSetError(0, message);
		_assertStatus(WorkflowConstants.STATUS_DRAFT);

		// Scheduled launch set with a publish error

		String className = RandomTestUtil.randomString();

		ObjectEntry launchEntryObjectEntry = _addLaunchEntryObjectEntry(
			className, RandomTestUtil.randomInt(),
			RandomTestUtil.randomString());

		_updateStatus(WorkflowConstants.STATUS_SCHEDULED);

		_receiveWithError(
			PortalException.class,
			"Unable to publish 1 launch entries of launch set " +
				_launchSetObjectEntry.getObjectEntryId(),
			launchEntryObjectEntry, TestPropsValues.getUserId());

		_assertBackgroundTasks(3, BackgroundTaskConstants.STATUS_FAILED);
		_assertLaunchSetError(
			launchEntryObjectEntry.getObjectEntryId(),
			"No launch entry manager exists for " + className);
		_assertStatus(WorkflowConstants.STATUS_DRAFT);

		// Scheduled launch set with errors from a previous publish

		_objectEntryLocalService.deleteObjectEntry(launchEntryObjectEntry);

		_updateStatus(WorkflowConstants.STATUS_SCHEDULED);

		_receive(_launchSetObjectEntry.getObjectEntryId());

		_assertBackgroundTasks(4, BackgroundTaskConstants.STATUS_SUCCESSFUL);
		_assertStatus(WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			Collections.emptyList(), _getLaunchSetErrorObjectEntries());

		ObjectEntry launchSetObjectEntry =
			_objectEntryLocalService.getObjectEntry(
				_launchSetObjectEntry.getObjectEntryId());

		Assert.assertEquals(
			0,
			MapUtil.getLong(
				launchSetObjectEntry.getValues(), "publishErrorsCount"));
	}

	private ObjectEntry _addLaunchEntryObjectEntry(
			String className, long classPK, String baseVersionKey)
		throws Exception {

		return _addObjectEntry(
			"LaunchEntry",
			HashMapBuilder.<String, Serializable>put(
				"baseVersionKey", baseVersionKey
			).put(
				"className", className
			).put(
				"classPK", classPK
			).put(
				"r_launchSetToLaunchEntries_l_launchSetId",
				_launchSetObjectEntry.getObjectEntryId()
			).build());
	}

	private ObjectEntry _addObjectEntry(
			String objectDefinitionName, Map<String, Serializable> values)
		throws Exception {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), objectDefinitionName);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId(), TestPropsValues.getUserId());

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		return _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0,
			LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()), values,
			serviceContext);
	}

	private void _assertBackgroundTasks(int expectedCount, int expectedStatus) {
		List<BackgroundTask> backgroundTasks = ListUtil.sort(
			_getBackgroundTasks(),
			Comparator.comparingLong(BackgroundTask::getBackgroundTaskId));

		BackgroundTask backgroundTask = backgroundTasks.get(
			backgroundTasks.size() - 1);

		Assert.assertEquals(expectedStatus, backgroundTask.getStatus());

		Assert.assertEquals(
			backgroundTasks.toString(), expectedCount, backgroundTasks.size());
	}

	private void _assertLaunchSetError(
			long expectedLaunchEntryId, String expectedMessage)
		throws Exception {

		ObjectEntry launchSetObjectEntry =
			_objectEntryLocalService.getObjectEntry(
				_launchSetObjectEntry.getObjectEntryId());

		Assert.assertEquals(
			1,
			MapUtil.getLong(
				launchSetObjectEntry.getValues(), "publishErrorsCount"));

		List<ObjectEntry> launchSetErrorObjectEntries =
			_getLaunchSetErrorObjectEntries();

		ObjectEntry launchSetErrorObjectEntry = launchSetErrorObjectEntries.get(
			0);

		Map<String, Serializable> values =
			launchSetErrorObjectEntry.getValues();

		Assert.assertEquals(
			expectedLaunchEntryId, MapUtil.getLong(values, "launchEntryId"));
		Assert.assertEquals(
			expectedMessage, MapUtil.getString(values, "message"));
		Assert.assertEquals("error", MapUtil.getString(values, "severity"));

		Assert.assertEquals(
			launchSetErrorObjectEntries.toString(), 1,
			launchSetErrorObjectEntries.size());
	}

	private void _assertStatus(int expectedStatus) throws Exception {
		ObjectEntry launchSetObjectEntry =
			_objectEntryLocalService.getObjectEntry(
				_launchSetObjectEntry.getObjectEntryId());

		Assert.assertEquals(expectedStatus, launchSetObjectEntry.getStatus());
	}

	private List<BackgroundTask> _getBackgroundTasks() {
		return ListUtil.filter(
			_backgroundTaskManager.getBackgroundTasks(
				BackgroundTaskConstants.GROUP_ID_DEFAULT,
				"com.liferay.launch.internal.background.task." +
					"LaunchSetPublishBackgroundTaskExecutor"),
			backgroundTask -> Objects.equals(
				backgroundTask.getName(),
				String.valueOf(_launchSetObjectEntry.getObjectEntryId())));
	}

	private List<ObjectEntry> _getLaunchSetErrorObjectEntries()
		throws Exception {

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.getObjectRelationship(
				_launchSetObjectEntry.getObjectDefinitionId(),
				"launchSetToLaunchSetErrors");

		return _objectEntryLocalService.getRelatedObjectEntries(
			_launchSetObjectEntry.getGroupId(),
			objectRelationship.getObjectRelationshipId(), null, false,
			_launchSetObjectEntry.getObjectEntryId(), true, null,
			QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);
	}

	private String _getPublishedTitle() throws Exception {
		JournalArticle journalArticle =
			_journalArticleLocalService.getLatestArticle(
				_journalArticle.getResourcePrimKey(),
				WorkflowConstants.STATUS_APPROVED);

		return journalArticle.getTitle(LocaleUtil.getSiteDefault());
	}

	private void _receive(long launchSetId) throws Exception {
		_receive(launchSetId, TestPropsValues.getUserId());
	}

	private void _receive(long launchSetId, long userId) throws Exception {

		// The scheduler delivers the message on a thread with no company,
		// user, permission checker, or service context

		Message message = new Message();

		message.put("companyId", TestPropsValues.getCompanyId());
		message.put("launchSetId", launchSetId);
		message.put("userId", userId);

		AtomicReference<Throwable> throwableReference = new AtomicReference<>();

		Thread thread = new Thread(
			() -> {
				try {
					_messageBus.sendMessage(
						"liferay/launch_set_scheduled_publish", message);
				}
				catch (Throwable throwable) {
					throwableReference.set(throwable);
				}
			});

		thread.start();

		thread.join();

		Throwable throwable = throwableReference.get();

		if (throwable != null) {
			throw new AssertionError(throwable);
		}
	}

	private void _receiveWithError(
			Class<?> exceptionClass, String exceptionMessage,
			ObjectEntry launchEntryObjectEntry, long userId)
		throws Exception {

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.launch.internal.background.task." +
					"LaunchSetPublishBackgroundTaskExecutor",
				LoggerTestUtil.WARN)) {

			_receive(_launchSetObjectEntry.getObjectEntryId(), userId);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			if (launchEntryObjectEntry != null) {
				LogEntry logEntry = logEntries.get(0);

				Assert.assertEquals(
					"Unable to publish launch entry " +
						launchEntryObjectEntry.getObjectEntryId(),
					logEntry.getMessage());
				Assert.assertEquals("WARN", logEntry.getPriority());

				Throwable throwable = logEntry.getThrowable();

				Assert.assertSame(PortalException.class, throwable.getClass());

				String className = MapUtil.getString(
					launchEntryObjectEntry.getValues(), "className");

				Assert.assertEquals(
					"No launch entry manager exists for " + className,
					throwable.getMessage());
			}

			LogEntry logEntry = logEntries.get(logEntries.size() - 1);

			Assert.assertEquals(
				"Unable to publish launch set " +
					_launchSetObjectEntry.getObjectEntryId(),
				logEntry.getMessage());
			Assert.assertEquals("ERROR", logEntry.getPriority());

			Throwable throwable = logEntry.getThrowable();

			Assert.assertSame(exceptionClass, throwable.getClass());
			Assert.assertEquals(exceptionMessage, throwable.getMessage());
			Assert.assertArrayEquals(
				new Throwable[0], throwable.getSuppressed());

			int expectedCount = 1;

			if (launchEntryObjectEntry != null) {
				expectedCount = 2;
			}

			Assert.assertEquals(
				logEntries.toString(), expectedCount, logEntries.size());
		}
	}

	private void _updateLaunchSetDraft(
			ObjectEntry launchEntryObjectEntry, String title)
		throws Exception {

		ObjectEntry objectEntry = _objectEntryLocalService.getObjectEntry(
			launchEntryObjectEntry.getObjectEntryId());

		JournalArticle launchSetDraftJournalArticle =
			_journalArticleLocalService.getLatestArticle(
				MapUtil.getLong(objectEntry.getValues(), "draftId"),
				WorkflowConstants.STATUS_ANY, false);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId());

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		_journalArticleLocalService.updateArticle(
			TestPropsValues.getUserId(),
			launchSetDraftJournalArticle.getGroupId(),
			launchSetDraftJournalArticle.getFolderId(),
			launchSetDraftJournalArticle.getArticleId(),
			launchSetDraftJournalArticle.getVersion(),
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), title
			).build(),
			launchSetDraftJournalArticle.getDescriptionMap(),
			launchSetDraftJournalArticle.getContent(),
			launchSetDraftJournalArticle.getLayoutUuid(), serviceContext);
	}

	private void _updateStatus(int status) throws Exception {
		_objectEntryLocalService.updateStatus(
			TestPropsValues.getUserId(),
			_launchSetObjectEntry.getObjectEntryId(), status,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId(), TestPropsValues.getUserId()));
	}

	@Inject
	private BackgroundTaskManager _backgroundTaskManager;

	@DeleteAfterTestRun
	private Group _group;

	private JournalArticle _journalArticle;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	private ObjectEntry _launchSetObjectEntry;

	@Inject
	private MessageBus _messageBus;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

}