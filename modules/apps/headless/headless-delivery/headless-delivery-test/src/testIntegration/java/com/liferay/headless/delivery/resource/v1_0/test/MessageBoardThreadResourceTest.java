/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.headless.delivery.client.dto.v1_0.MessageBoardThread;
import com.liferay.headless.delivery.client.pagination.Page;
import com.liferay.headless.delivery.client.pagination.Pagination;
import com.liferay.headless.delivery.client.resource.v1_0.MessageBoardThreadResource;
import com.liferay.headless.delivery.client.serdes.v1_0.MessageBoardThreadSerDes;
import com.liferay.headless.delivery.resource.v1_0.test.util.TaxonomyCategoryTestUtil;
import com.liferay.message.boards.constants.MBCategoryConstants;
import com.liferay.message.boards.model.MBCategory;
import com.liferay.message.boards.model.MBMessage;
import com.liferay.message.boards.model.MBThread;
import com.liferay.message.boards.service.MBCategoryLocalServiceUtil;
import com.liferay.message.boards.service.MBMessageLocalServiceUtil;
import com.liferay.message.boards.service.MBThreadLocalServiceUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.ratings.kernel.service.RatingsEntryLocalServiceUtil;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Javier Gamarra
 */
@RunWith(Arquillian.class)
public class MessageBoardThreadResourceTest
	extends BaseMessageBoardThreadResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setScopeGroupId(testGroup.getGroupId());

		_mbCategory = MBCategoryLocalServiceUtil.addCategory(
			null, UserLocalServiceUtil.getGuestUserId(testGroup.getCompanyId()),
			testGroup.getGroupId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), serviceContext);
	}

	@Override
	@Test
	public void testDeleteMessageBoardThreadMyRating() throws Exception {
		super.testDeleteMessageBoardThreadMyRating();

		MessageBoardThread messageBoardThread =
			testDeleteMessageBoardThreadMyRating_addMessageBoardThread();

		assertHttpResponseStatusCode(
			204,
			messageBoardThreadResource.
				deleteMessageBoardThreadMyRatingHttpResponse(
					messageBoardThread.getId()));
		assertHttpResponseStatusCode(
			404,
			messageBoardThreadResource.
				deleteMessageBoardThreadMyRatingHttpResponse(
					messageBoardThread.getId()));

		MessageBoardThread irrelevantMessageBoardThread =
			randomIrrelevantMessageBoardThread();

		assertHttpResponseStatusCode(
			404,
			messageBoardThreadResource.
				deleteMessageBoardThreadMyRatingHttpResponse(
					irrelevantMessageBoardThread.getId()));
	}

	@Override
	@Test
	public void testGetMessageBoardThread() throws Exception {
		super.testGetMessageBoardThread();

		_testGetMessageBoardThreadTaxonomyCategoryBriefsWithoutViewPermission();
		_testGetMessageBoardThreadWithAnonymousRootMessage();

		MessageBoardThread messageBoardThread =
			testGetMessageBoardThread_addMessageBoardThread();

		assertHttpResponseStatusCode(
			404,
			_getUserWithoutPermissionsMessageBoardThreadResource().
				getMessageBoardThreadHttpResponse(messageBoardThread.getId()));
		assertHttpResponseStatusCode(
			200,
			messageBoardThreadResource.getMessageBoardThreadHttpResponse(
				messageBoardThread.getId()));
	}

	@Override
	@Test
	public void testGetMessageBoardThreadsRankedPageWithSortString()
		throws Exception {

		MessageBoardThread messageBoardThread1 =
			testGetMessageBoardThreadsRankedPage_addMessageBoardThread(
				randomMessageBoardThread());

		MessageBoardThread messageBoardThread2 =
			testGetMessageBoardThreadsRankedPage_addMessageBoardThread(
				randomMessageBoardThread());

		MBThread mbThread = MBThreadLocalServiceUtil.getThread(
			messageBoardThread1.getId());

		RatingsEntryLocalServiceUtil.updateEntry(
			TestPropsValues.getUserId(), MBMessage.class.getName(),
			mbThread.getRootMessageId(), 0.5, new ServiceContext());

		Page<MessageBoardThread> ascPage =
			messageBoardThreadResource.getMessageBoardThreadsRankedPage(
				null, null, null, Pagination.of(1, 2),
				"ratingsStatTotalScore:asc");

		assertEquals(
			Arrays.asList(messageBoardThread1, messageBoardThread2),
			(List<MessageBoardThread>)ascPage.getItems());

		Page<MessageBoardThread> descPage =
			messageBoardThreadResource.getMessageBoardThreadsRankedPage(
				null, null, null, Pagination.of(1, 2),
				"ratingsStatTotalScore:desc");

		assertEquals(
			Arrays.asList(messageBoardThread2, messageBoardThread1),
			(List<MessageBoardThread>)descPage.getItems());
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLDeleteMessageBoardThreadMyRating() throws Exception {
		super.testGraphQLDeleteMessageBoardThreadMyRating();
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLGetMessageBoardThreadsRankedPage() throws Exception {
		super.testGraphQLGetMessageBoardThreadsRankedPage();
	}

	@Override
	@Test
	public void testGraphQLGetSiteMessageBoardThreadsPage() throws Exception {
		MessageBoardThread messageBoardThread1 =
			testGraphQLMessageBoardThread_addMessageBoardThread();
		MessageBoardThread messageBoardThread2 =
			testGraphQLMessageBoardThread_addMessageBoardThread();

		JSONObject messageBoardThreadsJSONObject =
			JSONUtil.getValueAsJSONObject(
				invokeGraphQLQuery(
					new GraphQLField(
						"messageBoardThreads",
						HashMapBuilder.<String, Object>put(
							"flatten", true
						).put(
							"page", 1
						).put(
							"pageSize", 2
						).put(
							"siteKey",
							"\"" +
								testGetSiteMessageBoardThreadsPage_getSiteId() +
									"\""
						).build(),
						new GraphQLField("items", getGraphQLFields()),
						new GraphQLField("page"),
						new GraphQLField("totalCount"))),
				"JSONObject/data", "JSONObject/messageBoardThreads");

		Assert.assertEquals(2, messageBoardThreadsJSONObject.get("totalCount"));

		assertEqualsIgnoringOrder(
			Arrays.asList(messageBoardThread1, messageBoardThread2),
			Arrays.asList(
				MessageBoardThreadSerDes.toDTOs(
					messageBoardThreadsJSONObject.getString("items"))));
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLPostMessageBoardSectionMessageBoardThread()
		throws Exception {

		super.testGraphQLPostMessageBoardSectionMessageBoardThread();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {"articleBody", "headline"};
	}

	@Override
	protected List<GraphQLField> getGraphQLFields() throws Exception {
		List<GraphQLField> graphQLFields = super.getGraphQLFields();

		graphQLFields.add(new GraphQLField("friendlyUrlPath"));

		return graphQLFields;
	}

	@Override
	protected String[] getIgnoredEntityFieldNames() {
		return new String[] {
			"childMessagesCount", "creatorId", "lastPostDate",
			"messageBoardSectionId", "messageBoardThreadId", "modified",
			"parentMessageBoardMessageId", "ratingsStatTotalScore", "viewCount"
		};
	}

	@Override
	protected MessageBoardThread randomMessageBoardThread() throws Exception {
		MessageBoardThread messageBoardThread =
			super.randomMessageBoardThread();

		messageBoardThread.setMessageBoardSectionId((Long)null);
		messageBoardThread.setSubscribed(false);
		messageBoardThread.setThreadType("Urgent");

		return messageBoardThread;
	}

	@Override
	protected MessageBoardThread
			testDeleteMessageBoardThreadMyRating_addMessageBoardThread()
		throws Exception {

		MessageBoardThread messageBoardThread =
			super.testDeleteMessageBoardThreadMyRating_addMessageBoardThread();

		messageBoardThreadResource.putMessageBoardThreadMyRating(
			messageBoardThread.getId(), randomRating());

		return messageBoardThread;
	}

	@Override
	protected Long
		testGetMessageBoardSectionMessageBoardThreadsPage_getMessageBoardSectionId() {

		return _mbCategory.getCategoryId();
	}

	@Override
	protected MessageBoardThread
			testGetMessageBoardThreadsRankedPage_addMessageBoardThread(
				MessageBoardThread messageBoardThread)
		throws Exception {

		messageBoardThread =
			testPostMessageBoardSectionMessageBoardThread_addMessageBoardThread(
				messageBoardThread);

		MBThread mbThread = MBThreadLocalServiceUtil.getThread(
			messageBoardThread.getId());

		RatingsEntryLocalServiceUtil.updateEntry(
			TestPropsValues.getUserId(), MBMessage.class.getName(),
			mbThread.getRootMessageId(), 1.0, new ServiceContext());

		return messageBoardThread;
	}

	@Override
	protected MessageBoardThread
			testGraphQLMessageBoardThread_addMessageBoardThread()
		throws Exception {

		return testPostMessageBoardSectionMessageBoardThread_addMessageBoardThread(
			randomMessageBoardThread());
	}

	private MessageBoardThreadResource _getMessageBoardThreadResource(
		String password, User user) {

		return MessageBoardThreadResource.builder(
		).authentication(
			user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	private MessageBoardThreadResource
			_getUserWithoutPermissionsMessageBoardThreadResource()
		throws Exception {

		String password = RandomTestUtil.randomString();

		return _getMessageBoardThreadResource(
			password, UserTestUtil.addUser(testCompany, password));
	}

	private void _testGetMessageBoardThreadTaxonomyCategoryBriefsWithoutViewPermission()
		throws Exception {

		AssetCategory assetCategory = TaxonomyCategoryTestUtil.addAssetCategory(
			testGroup.getGroupId());
		AssetCategory ownerAssetCategory =
			TaxonomyCategoryTestUtil.addOwnerAssetCategory(
				testGroup.getGroupId());

		MessageBoardThread messageBoardThread = randomMessageBoardThread();

		messageBoardThread.setTaxonomyCategoryIds(
			new Long[] {
				assetCategory.getCategoryId(),
				ownerAssetCategory.getCategoryId()
			});
		messageBoardThread.setViewableBy(MessageBoardThread.ViewableBy.ANYONE);

		MBCategory mbCategory = MBCategoryLocalServiceUtil.addCategory(
			null, TestPropsValues.getUserId(), testGroup.getGroupId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(testGroup.getGroupId()));

		messageBoardThread =
			messageBoardThreadResource.
				postMessageBoardSectionMessageBoardThread(
					mbCategory.getCategoryId(), messageBoardThread);

		TaxonomyCategoryTestUtil.assertTaxonomyCategoryBriefs(
			new AssetCategory[] {assetCategory, ownerAssetCategory},
			messageBoardThread.getTaxonomyCategoryBriefs());

		MessageBoardThreadResource userWithoutPermissionsResource =
			_getUserWithoutPermissionsMessageBoardThreadResource();

		messageBoardThread =
			userWithoutPermissionsResource.getMessageBoardThread(
				messageBoardThread.getId());

		TaxonomyCategoryTestUtil.assertTaxonomyCategoryBriefs(
			new AssetCategory[] {assetCategory},
			messageBoardThread.getTaxonomyCategoryBriefs());
	}

	private void _testGetMessageBoardThreadWithAnonymousRootMessage()
		throws Exception {

		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(testCompany, password);

		MBMessage anonymousMBMessage = MBMessageLocalServiceUtil.addMessage(
			user.getUserId(), user.getFullName(), testGroup.getGroupId(),
			MBCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			"html", Collections.emptyList(), true, 0, false,
			new ServiceContext());

		MessageBoardThread messageBoardThread =
			messageBoardThreadResource.getMessageBoardThread(
				anonymousMBMessage.getThreadId());

		Assert.assertNull(messageBoardThread.getCreator());

		MBMessage mbMessage = MBMessageLocalServiceUtil.addMessage(
			user.getUserId(), user.getFullName(), testGroup.getGroupId(),
			MBCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			"html", Collections.emptyList(), false, 0, false,
			new ServiceContext());

		Page<MessageBoardThread> messageBoardThreadsPage =
			messageBoardThreadResource.getSiteMessageBoardThreadsPage(
				testGroup.getGroupId(), null, null, null,
				"creatorId eq " + user.getUserId(), Pagination.of(1, 10), null);

		Assert.assertEquals(1, messageBoardThreadsPage.getTotalCount());

		messageBoardThread = messageBoardThreadsPage.fetchFirstItem();

		Assert.assertEquals(
			Long.valueOf(mbMessage.getThreadId()), messageBoardThread.getId());
		Assert.assertNotNull(messageBoardThread.getCreator());

		MessageBoardThreadResource userMessageBoardThreadResource =
			_getMessageBoardThreadResource(password, user);

		messageBoardThreadsPage =
			userMessageBoardThreadResource.getSiteMessageBoardThreadsPage(
				testGroup.getGroupId(), null, anonymousMBMessage.getSubject(),
				null, null, Pagination.of(1, 10), null);

		Assert.assertEquals(1, messageBoardThreadsPage.getTotalCount());

		messageBoardThread = messageBoardThreadsPage.fetchFirstItem();

		Assert.assertEquals(
			Long.valueOf(anonymousMBMessage.getThreadId()),
			messageBoardThread.getId());
	}

	private MBCategory _mbCategory;

}