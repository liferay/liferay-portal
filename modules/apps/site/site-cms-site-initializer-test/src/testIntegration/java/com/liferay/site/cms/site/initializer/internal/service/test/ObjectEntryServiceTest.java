/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.notification.model.NotificationQueueEntry;
import com.liferay.notification.service.NotificationQueueEntryLocalService;
import com.liferay.object.action.util.ObjectActionThreadLocal;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.exception.ObjectEntryValuesException;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.site.cms.site.initializer.util.CMSDefaultPermissionUtil;
import com.liferay.subscription.model.Subscription;
import com.liferay.subscription.service.SubscriptionLocalService;

import java.io.Serializable;

import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.runner.RunWith;

/**
 * @author Mikel Lorza
 */
@RunWith(Arquillian.class)
public class ObjectEntryServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-119797")
	public void testAddOrUpdateObjectEntry() throws Exception {
		DepotEntry depotEntry1 = _addDepotEntry();

		ObjectEntry objectEntry = _fetchObjectEntry(depotEntry1);

		_setUser(_addUser(depotEntry1));

		Map<String, Serializable> values = objectEntry.getValues();

		_objectEntryService.addOrUpdateObjectEntry(
			objectEntry.getExternalReferenceCode(), objectEntry.getGroupId(),
			objectEntry.getObjectDefinitionId(),
			objectEntry.getObjectEntryFolderId(), values,
			ServiceContextTestUtil.getServiceContext());

		DepotEntry depotEntry2 = _addDepotEntry();

		Group group = depotEntry2.getGroup();

		values.put(
			"classExternalReferenceCode", group.getExternalReferenceCode());

		_assertInvalidValue(
			"classExternalReferenceCode",
			() -> _objectEntryService.addOrUpdateObjectEntry(
				objectEntry.getExternalReferenceCode(),
				objectEntry.getGroupId(), objectEntry.getObjectDefinitionId(),
				objectEntry.getObjectEntryFolderId(), values,
				ServiceContextTestUtil.getServiceContext()));
	}

	@Test
	@TestInfo("LPD-119797")
	public void testPartialUpdateObjectEntry() throws Exception {
		DepotEntry depotEntry1 = _addDepotEntry();

		ObjectEntry objectEntry = _fetchObjectEntry(depotEntry1);

		_setUser(_addUser(depotEntry1));

		_objectEntryService.partialUpdateObjectEntry(
			objectEntry.getObjectEntryId(),
			objectEntry.getObjectEntryFolderId(),
			HashMapBuilder.<String, Serializable>put(
				"defaultPermissions",
				() -> {
					Map<String, Serializable> values = objectEntry.getValues();

					return values.get("defaultPermissions");
				}
			).build(),
			ServiceContextTestUtil.getServiceContext());

		_assertInvalidValue(
			"className",
			() -> _objectEntryService.partialUpdateObjectEntry(
				objectEntry.getObjectEntryId(),
				objectEntry.getObjectEntryFolderId(),
				HashMapBuilder.<String, Serializable>put(
					"className", ObjectEntryFolder.class.getName()
				).build(),
				ServiceContextTestUtil.getServiceContext()));

		DepotEntry depotEntry2 = _addDepotEntry();

		_assertInvalidValue(
			"classExternalReferenceCode",
			() -> _objectEntryService.partialUpdateObjectEntry(
				objectEntry.getObjectEntryId(),
				objectEntry.getObjectEntryFolderId(),
				HashMapBuilder.<String, Serializable>put(
					"classExternalReferenceCode",
					() -> {
						Group group = depotEntry2.getGroup();

						return group.getExternalReferenceCode();
					}
				).build(),
				ServiceContextTestUtil.getServiceContext()));
		_assertInvalidValue(
			"depotGroupId",
			() -> _objectEntryService.partialUpdateObjectEntry(
				objectEntry.getObjectEntryId(),
				objectEntry.getObjectEntryFolderId(),
				HashMapBuilder.<String, Serializable>put(
					"depotGroupId", depotEntry2.getGroupId()
				).build(),
				ServiceContextTestUtil.getServiceContext()));
	}

	@Test
	@TestInfo("LPD-118210")
	public void testSubscribeObjectEntry() throws Exception {
		DepotEntry depotEntry = _addDepotEntry();

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_WEB_CONTENT", depotEntry.getCompanyId());

		Assert.assertTrue(objectDefinition.isEnableObjectEntrySubscription());

		ObjectEntryFolder objectEntryFolder =
			_objectEntryFolderLocalService.
				getObjectEntryFolderByExternalReferenceCode(
					ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
					depotEntry.getGroupId(), depotEntry.getCompanyId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(depotEntry.getGroupId());

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			depotEntry.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			objectEntryFolder.getObjectEntryFolderId(), "en_US",
			HashMapBuilder.<String, Serializable>put(
				"content_i18n",
				HashMapBuilder.put(
					"en_US", RandomTestUtil.randomString()
				).build()
			).put(
				"title_i18n",
				HashMapBuilder.put(
					"en_US", RandomTestUtil.randomString()
				).build()
			).build(),
			serviceContext);

		Role role = _roleLocalService.getRole(
			depotEntry.getCompanyId(),
			DepotRolesConstants.ASSET_LIBRARY_MEMBER);
		User user1 = UserTestUtil.addUser();

		_userGroupRoleLocalService.addUserGroupRoles(
			user1.getUserId(), depotEntry.getGroupId(),
			new long[] {role.getRoleId()});

		_setUser(user1);

		_objectEntryService.subscribeObjectEntry(
			depotEntry.getGroupId(), objectEntry.getObjectEntryId());

		Subscription subscription = _subscriptionLocalService.fetchSubscription(
			depotEntry.getCompanyId(), user1.getUserId(),
			objectEntry.getModelClassName(), objectEntry.getObjectEntryId());

		Assert.assertEquals(depotEntry.getGroupId(), subscription.getGroupId());

		_setUser(TestPropsValues.getUser());

		_objectEntryLocalService.updateObjectEntry(
			TestPropsValues.getUserId(), objectEntry.getObjectEntryId(),
			objectEntryFolder.getObjectEntryFolderId(),
			HashMapBuilder.<String, Serializable>put(
				"title_i18n",
				HashMapBuilder.put(
					"en_US", RandomTestUtil.randomString()
				).build()
			).build(),
			serviceContext);

		_testSubscribeObjectEntry(objectEntry, " was updated.");

		ObjectActionThreadLocal.clearObjectEntryIdsMap();

		_objectEntryLocalService.expireObjectEntry(
			TestPropsValues.getUserId(), objectEntry.getObjectEntryId(),
			serviceContext);

		_testSubscribeObjectEntry(objectEntry, " has expired.");

		_setUser(user1);

		_objectEntryService.unsubscribeObjectEntry(
			objectEntry.getObjectEntryId());

		_setUser(TestPropsValues.getUser());

		ObjectActionThreadLocal.clearObjectEntryIdsMap();

		_objectEntryLocalService.updateObjectEntry(
			TestPropsValues.getUserId(), objectEntry.getObjectEntryId(),
			objectEntryFolder.getObjectEntryFolderId(),
			HashMapBuilder.<String, Serializable>put(
				"title_i18n",
				HashMapBuilder.put(
					"en_US", RandomTestUtil.randomString()
				).build()
			).build(),
			serviceContext);

		_testSubscribeObjectEntry(objectEntry, " was updated.");

		User user2 = _userLocalService.getGuestUser(depotEntry.getCompanyId());

		_setUser(user2);

		PrincipalException.MustHavePermission mustHavePermission =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _objectEntryService.subscribeObjectEntry(
					depotEntry.getGroupId(), objectEntry.getObjectEntryId()));

		Assert.assertArrayEquals(
			new String[] {ActionKeys.SUBSCRIBE}, mustHavePermission.actionId);
		Assert.assertEquals(
			objectEntry.getObjectEntryId(), mustHavePermission.resourceId);
		Assert.assertEquals(
			objectEntry.getModelClassName(), mustHavePermission.resourceName);
		Assert.assertEquals(user2.getUserId(), mustHavePermission.userId);
	}

	@Test
	@TestInfo("LPD-119797")
	public void testUpdateObjectEntry() throws Exception {
		DepotEntry depotEntry1 = _addDepotEntry();

		ObjectEntry objectEntry = _fetchObjectEntry(depotEntry1);

		_setUser(_addUser(depotEntry1));

		Map<String, Serializable> values = objectEntry.getValues();

		_objectEntryService.updateObjectEntry(
			objectEntry.getObjectEntryId(),
			objectEntry.getObjectEntryFolderId(), values,
			ServiceContextTestUtil.getServiceContext());

		DepotEntry depotEntry2 = _addDepotEntry();

		values.put("depotGroupId", depotEntry2.getGroupId());

		_assertInvalidValue(
			"depotGroupId",
			() -> _objectEntryService.updateObjectEntry(
				objectEntry.getObjectEntryId(),
				objectEntry.getObjectEntryFolderId(), values,
				ServiceContextTestUtil.getServiceContext()));
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());
	}

	private User _addUser(DepotEntry depotEntry) throws Exception {
		User user = UserTestUtil.addUser();

		Role role = _roleLocalService.getRole(
			depotEntry.getCompanyId(),
			DepotRolesConstants.ASSET_LIBRARY_ADMINISTRATOR);

		_userGroupRoleLocalService.addUserGroupRoles(
			user.getUserId(), depotEntry.getGroupId(),
			new long[] {role.getRoleId()});

		return user;
	}

	private void _assertInvalidValue(
		String objectFieldName, ThrowingRunnable throwingRunnable) {

		ObjectEntryValuesException.InvalidValue invalidValue =
			Assert.assertThrows(
				ObjectEntryValuesException.InvalidValue.class,
				throwingRunnable);

		Assert.assertEquals(objectFieldName, invalidValue.getObjectFieldName());
	}

	private ObjectEntry _fetchObjectEntry(DepotEntry depotEntry)
		throws Exception {

		Group group = depotEntry.getGroup();

		return CMSDefaultPermissionUtil.fetchObjectEntry(
			depotEntry.getCompanyId(), TestPropsValues.getUserId(),
			group.getExternalReferenceCode(), DepotEntry.class.getName(),
			_filterFactory);
	}

	private void _setUser(User user) throws Exception {
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		PrincipalThreadLocal.setName(user.getUserId());
	}

	private void _testSubscribeObjectEntry(
		ObjectEntry objectEntry, String suffix) {

		int actualCount = 0;

		List<NotificationQueueEntry> notificationQueueEntries =
			_notificationQueueEntryLocalService.getNotificationQueueEntries(
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		for (NotificationQueueEntry notificationQueueEntry :
				notificationQueueEntries) {

			String body = notificationQueueEntry.getBody();

			if ((notificationQueueEntry.getClassPK() !=
					objectEntry.getObjectEntryId()) ||
				!body.contains(suffix)) {

				continue;
			}

			actualCount++;
		}

		Assert.assertEquals(
			notificationQueueEntries.toString(), 1, actualCount);
	}

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject(
		filter = "filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT
	)
	private FilterFactory<Predicate> _filterFactory;

	@Inject
	private NotificationQueueEntryLocalService
		_notificationQueueEntryLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectEntryService _objectEntryService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SubscriptionLocalService _subscriptionLocalService;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}