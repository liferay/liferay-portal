/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.change.tracking.internal.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetTag;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.kernel.service.AssetTagLocalService;
import com.liferay.change.tracking.conflict.ConflictInfo;
import com.liferay.change.tracking.constants.CTConstants;
import com.liferay.change.tracking.internal.test.util.CTCollectionTestUtil;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.model.CTEntry;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTEntryLocalService;
import com.liferay.change.tracking.service.CTProcessLocalService;
import com.liferay.expando.kernel.model.ExpandoBridge;
import com.liferay.expando.kernel.model.ExpandoColumnConstants;
import com.liferay.expando.kernel.util.ExpandoBridgeFactoryUtil;
import com.liferay.layout.manager.LayoutLockManager;
import com.liferay.layout.model.LockedLayout;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.BulkLayoutConverter;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.cache.CacheRegistryUtil;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.change.tracking.CTRequiredModelException;
import com.liferay.portal.kernel.dao.jdbc.DataAccess;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.service.permission.LayoutPermission;
import com.liferay.portal.kernel.service.persistence.impl.BasePersistenceImpl;
import com.liferay.portal.kernel.test.portlet.MockActionRequest;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.OrderByComparatorFactoryUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Preston Crary
 */
@RunWith(Arquillian.class)
public class LayoutCTTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_ctCollection = _ctCollectionLocalService.addCTCollection(
			null, TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			0, LayoutCTTest.class.getName(), null);

		_ctCollections.add(_ctCollection);

		_group = GroupTestUtil.addGroup();
		_layoutClassNameId = _classNameLocalService.getClassNameId(
			Layout.class);
	}

	@Test
	public void testAddLayout() throws Exception {
		Layout layout = null;

		try (SafeCloseable safeCloseable1 =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout = LayoutTestUtil.addTypePortletLayout(_group);

			Assert.assertEquals(
				layout, _layoutLocalService.fetchLayout(layout.getPlid()));

			try (SafeCloseable safeCloseable2 =
					CTCollectionThreadLocal.
						setProductionModeWithSafeCloseable()) {

				Assert.assertNull(
					_layoutLocalService.fetchLayout(layout.getPlid()));
			}
		}

		CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
			_ctCollection.getCtCollectionId(), _layoutClassNameId,
			layout.getPlid());

		Assert.assertNotNull(ctEntry);

		Assert.assertEquals(
			CTConstants.CT_CHANGE_TYPE_ADDITION, ctEntry.getChangeType());
	}

	@Test
	public void testConvertPortletLayoutToContentLayout() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable1 =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			_bulkLayoutConverter.convertLayout(layout.getPlid());

			layout = _layoutLocalService.fetchLayout(layout.getPlid());

			Assert.assertTrue(layout.isTypeContent());
		}

		layout = _layoutLocalService.fetchLayout(layout.getPlid());

		Assert.assertFalse(layout.isTypeContent());
	}

	@Test
	public void testDeleteCTCollectionAdd() throws Exception {
		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			LayoutTestUtil.addTypePortletLayout(_group);
		}

		_ctCollectionLocalService.deleteCTCollection(_ctCollection);

		try (Connection connection = DataAccess.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select * from Layout where ctCollectionId = ?")) {

			preparedStatement.setLong(1, _ctCollection.getCtCollectionId());

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertFalse(resultSet.next());
			}
		}
		finally {
			_ctCollection = null;
		}
	}

	@Test
	public void testDeleteCTCollectionModify() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout.setTitle(RandomTestUtil.randomString());

			_layoutLocalService.updateLayout(layout);
		}

		_ctCollectionLocalService.deleteCTCollection(_ctCollection);

		try (Connection connection = DataAccess.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select * from Layout where ctCollectionId = ?")) {

			preparedStatement.setLong(1, _ctCollection.getCtCollectionId());

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertFalse(resultSet.next());
			}
		}
		finally {
			_ctCollection = null;
		}
	}

	@Test
	public void testDeleteCTCollectionPublishDelete() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			_layoutLocalService.deleteLayout(layout);
		}

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		_ctCollectionLocalService.deleteCTCollection(_ctCollection);

		try (Connection connection = DataAccess.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select * from Layout where ctCollectionId = ?")) {

			preparedStatement.setLong(1, _ctCollection.getCtCollectionId());

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertFalse(resultSet.next());
			}
		}
		finally {
			_ctCollection = null;
		}
	}

	@Test
	public void testDeleteCTCollectionPublishModify() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout.setTitle(RandomTestUtil.randomString());

			_layoutLocalService.updateLayout(layout);
		}

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		_ctCollectionLocalService.deleteCTCollection(_ctCollection);

		try (Connection connection = DataAccess.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"select * from Layout where ctCollectionId = ?")) {

			preparedStatement.setLong(1, _ctCollection.getCtCollectionId());

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertFalse(resultSet.next());
			}
		}
		finally {
			_ctCollection = null;
		}
	}

	@Test
	public void testDeleteLayoutWithDeletionProtectionEnabled()
		throws Exception {

		_testDeleteLayoutWithDeletionProtectionEnabled(_ctCollection);

		CTCollection incompleteCTCollection =
			CTCollectionTestUtil.createCTCollectionWithIncompleteStatus(
				TestPropsValues.getUser());

		_testDeleteLayoutWithDeletionProtectionEnabled(incompleteCTCollection);
	}

	@Test
	public void testDeleteLayoutWithModificationInProduction()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			_layoutLocalService.deleteLayout(layout.getPlid());
		}

		layout = _layoutLocalService.updateName(
			layout, RandomTestUtil.randomString(),
			LocaleUtil.toLanguageId(LocaleUtil.BRAZIL));

		_ctProcessLocalService.addCTProcess(
			TestPropsValues.getUserId(), _ctCollection.getCtCollectionId());

		Assert.assertNull(_layoutLocalService.fetchLayout(layout.getPlid()));
	}

	@Test
	public void testGetLayoutsWithDeletedLayoutInProduction() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);
		Layout otherLayout = LayoutTestUtil.addTypeContentLayout(_group);
		_user = UserTestUtil.addGroupUser(_group, RoleConstants.SITE_MEMBER);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			Assert.assertEquals(
				layout, _layoutLocalService.fetchLayout(layout.getPlid()));

			layout = _layoutLocalService.updateName(
				layout, RandomTestUtil.randomString(),
				LocaleUtil.toLanguageId(LocaleUtil.BRAZIL));
		}

		CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
			_ctCollection.getCtCollectionId(), _layoutClassNameId,
			layout.getPlid());

		Assert.assertNotNull(ctEntry);

		try (SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"CHANGE_TRACKING_DELETION_PROTECTION_ENABLED", false,
					false)) {

			_layoutLocalService.deleteLayout(layout);

			Assert.assertNull(
				_layoutLocalService.fetchLayout(layout.getPlid()));

			try (SafeCloseable safeCloseable2 =
					CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
						_ctCollection.getCtCollectionId())) {

				List<Layout> layouts = _layoutLocalService.getLayouts(
					_group.getGroupId(), layout.isPrivateLayout(),
					LayoutConstants.DEFAULT_PARENT_LAYOUT_ID);

				Assert.assertTrue(layouts.contains(layout));

				Assert.assertFalse(
					_layoutPermission.contains(
						PermissionCheckerFactoryUtil.create(
							UserLocalServiceUtil.getGuestUser(
								_group.getCompanyId())),
						layout, ActionKeys.VIEW));
				Assert.assertFalse(
					_layoutPermission.contains(
						PermissionCheckerFactoryUtil.create(_user), layout,
						ActionKeys.VIEW));

				PermissionChecker permissionChecker =
					PermissionCheckerFactoryUtil.create(
						UserLocalServiceUtil.getUser(
							TestPropsValues.getUserId()));

				Assert.assertFalse(
					_layoutPermission.contains(
						permissionChecker, layout, ActionKeys.VIEW));
				Assert.assertTrue(
					_layoutPermission.contains(
						permissionChecker, otherLayout, ActionKeys.VIEW));

				try {
					_layoutPermission.check(
						PermissionCheckerFactoryUtil.create(_user), layout,
						ActionKeys.VIEW);

					Assert.fail();
				}
				catch (PrincipalException.MustHavePermission
							principalException) {
				}
			}
		}
	}

	@Test
	public void testGetLockedLayoutsInProductionWithModificationInPublication()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = null;

		try (SafeCloseable safeCloseable1 =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			draftLayout = layout.fetchDraftLayout();

			draftLayout.setStatus(WorkflowConstants.STATUS_DRAFT);

			draftLayout = _layoutLocalService.updateLayout(draftLayout);

			_lockLayout(draftLayout, TestPropsValues.getUser());
		}

		List<LockedLayout> lockedLayouts = _layoutLockManager.getLockedLayouts(
			TestPropsValues.getCompanyId(), _group.getGroupId(),
			LocaleUtil.getDefault());

		LockedLayout lockedLayout = lockedLayouts.get(0);

		Assert.assertEquals(draftLayout.getPlid(), lockedLayout.getPlid());

		Assert.assertEquals(lockedLayouts.toString(), 1, lockedLayouts.size());
	}

	@Test
	public void testModifyLayout() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String originalFriendlyURL = layout.getFriendlyURL();

		try (SafeCloseable safeCloseable1 =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			Assert.assertEquals(
				layout, _layoutLocalService.fetchLayout(layout.getPlid()));

			layout.setFriendlyURL("/" + RandomTestUtil.randomString());

			layout = _layoutLocalService.updateLayout(layout);

			try (SafeCloseable safeCloseable2 =
					CTCollectionThreadLocal.
						setProductionModeWithSafeCloseable()) {

				Layout productionLayout = _layoutLocalService.fetchLayout(
					layout.getPlid());

				Assert.assertEquals(
					originalFriendlyURL, productionLayout.getFriendlyURL());
			}
		}

		CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
			_ctCollection.getCtCollectionId(), _layoutClassNameId,
			layout.getPlid());

		Assert.assertNotNull(ctEntry);

		Assert.assertEquals(
			CTConstants.CT_CHANGE_TYPE_MODIFICATION, ctEntry.getChangeType());
	}

	@Test
	public void testModifyLayoutWithPagination() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String description = layout.getDescription();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			String ctDescription = RandomTestUtil.randomString();

			layout.setDescription(ctDescription);

			layout = _layoutLocalService.updateLayout(layout);

			List<Layout> layouts = _layoutLocalService.getLayouts(
				_group.getGroupId(), layout.isPrivateLayout(), 0, 2, null);

			layout = layouts.get(0);

			Assert.assertEquals(ctDescription, layout.getDescription());

			Assert.assertEquals(layouts.toString(), 1, layouts.size());
		}

		List<Layout> layouts = _layoutLocalService.getLayouts(
			_group.getGroupId(), layout.isPrivateLayout(), 0, 2, null);

		Assert.assertEquals(layouts.toString(), 1, layouts.size());

		layout = layouts.get(0);

		Assert.assertEquals(description, layout.getDescription());

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			Layout newLayout = LayoutTestUtil.addTypePortletLayout(_group);

			layouts = _layoutLocalService.getLayouts(
				_group.getGroupId(), layout.isPrivateLayout(), 1, 2,
				OrderByComparatorFactoryUtil.create("Layout", "plid", true));

			Assert.assertEquals(newLayout, layouts.get(0));

			Assert.assertEquals(layouts.toString(), 1, layouts.size());
		}
	}

	@Test
	public void testPublishAvoidsConstraintViolationsWithAddRemove()
		throws Exception {

		Layout layout1 = LayoutTestUtil.addTypePortletLayout(_group);

		String friendlyURL = layout1.getFriendlyURL();

		Layout layout2 = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			_layoutLocalService.deleteLayout(layout1);

			layout2 = LayoutTestUtil.addTypePortletLayout(_group);

			layout2.setFriendlyURL(friendlyURL);

			layout2 = _layoutLocalService.updateLayout(layout2);
		}

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		Assert.assertNull(_layoutLocalService.fetchLayout(layout1.getPlid()));

		layout2 = _layoutLocalService.fetchLayout(layout2.getPlid());

		Assert.assertNotNull(layout2);

		Assert.assertEquals(friendlyURL, layout2.getFriendlyURL());
	}

	@Test
	public void testPublishAvoidsConstraintViolationsWithModifications()
		throws Exception {

		Layout layout1 = LayoutTestUtil.addTypePortletLayout(_group);
		Layout layout2 = LayoutTestUtil.addTypePortletLayout(_group);

		String friendlyURLA = layout1.getFriendlyURL();
		String friendlyURLB = layout2.getFriendlyURL();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout1.setFriendlyURL("/friendlyURLSwap");

			layout1 = _layoutLocalService.updateLayout(layout1);

			layout2.setFriendlyURL(friendlyURLA);

			layout2 = _layoutLocalService.updateLayout(layout2);

			layout1.setFriendlyURL(friendlyURLB);

			layout1 = _layoutLocalService.updateLayout(layout1);
		}

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		layout1 = _layoutLocalService.fetchLayout(layout1.getPlid());

		Assert.assertNotNull(layout1);

		layout2 = _layoutLocalService.fetchLayout(layout2.getPlid());

		Assert.assertNotNull(layout2);

		Assert.assertEquals(friendlyURLB, layout1.getFriendlyURL());

		Assert.assertEquals(friendlyURLA, layout2.getFriendlyURL());
	}

	@Test
	public void testPublishCTEntriesValues() throws Exception {
		Layout deletedLayout = LayoutTestUtil.addTypePortletLayout(_group);
		Layout modifiedLayout = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			LayoutTestUtil.addTypePortletLayout(_group);

			_layoutLocalService.deleteLayout(deletedLayout);

			modifiedLayout.setFriendlyURL("/" + RandomTestUtil.randomString());

			_layoutLocalService.updateLayout(modifiedLayout);
		}

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		try (Connection connection = DataAccess.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select changeType from CTEntry inner join Layout on ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"Layout.plid and CTEntry.modelMvccVersion = Layout.",
					"mvccVersion and CTEntry.ctCollectionId = Layout.",
					"ctCollectionId where CTEntry.ctCollectionId = ? order by ",
					"ctEntryId ASC"))) {

			preparedStatement.setLong(
				1, _classNameLocalService.getClassNameId(Layout.class));
			preparedStatement.setLong(2, _ctCollection.getCtCollectionId());

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertTrue(resultSet.next());

				Assert.assertEquals(
					CTConstants.CT_CHANGE_TYPE_DELETION,
					resultSet.getLong("changeType"));

				Assert.assertFalse(resultSet.next());
			}
		}

		try (Connection connection = DataAccess.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select changeType from CTEntry inner join Layout on ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"Layout.plid and CTEntry.modelMvccVersion = Layout.",
					"mvccVersion where CTEntry.ctCollectionId = ? and Layout.",
					"ctCollectionId = ? order by ctEntryId ASC"))) {

			preparedStatement.setLong(
				1, _classNameLocalService.getClassNameId(Layout.class));
			preparedStatement.setLong(2, _ctCollection.getCtCollectionId());
			preparedStatement.setLong(
				3, CTConstants.CT_COLLECTION_ID_PRODUCTION);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				Assert.assertTrue(resultSet.next());

				Assert.assertEquals(
					CTConstants.CT_CHANGE_TYPE_ADDITION,
					resultSet.getLong("changeType"));

				Assert.assertTrue(resultSet.next());

				Assert.assertEquals(
					CTConstants.CT_CHANGE_TYPE_MODIFICATION,
					resultSet.getLong("changeType"));

				Assert.assertFalse(resultSet.next());
			}
		}
	}

	@Test
	public void testPublishDeleteLayoutWithAssetTag() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			_layoutLocalService.updateAsset(
				layout.getUserId(), layout, null,
				new String[] {RandomTestUtil.randomString()});

			_layoutLocalService.deleteLayout(layout);
		}

		Assert.assertNotNull(_layoutLocalService.fetchLayout(layout.getPlid()));

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		Assert.assertNull(_layoutLocalService.fetchLayout(layout.getPlid()));

		Assert.assertNull(
			_assetEntryLocalService.fetchEntry(
				Layout.class.getName(), layout.getPlid()));
	}

	@Test
	public void testPublishLayoutWithAssetTag() throws Exception {
		String tagName1 = "layoutcttesttag1";
		String tagName2 = "layoutcttesttag2";

		Layout layout1 = LayoutTestUtil.addTypePortletLayout(_group);
		Layout layout2 = LayoutTestUtil.addTypePortletLayout(_group);

		_layoutLocalService.updateAsset(
			layout1.getUserId(), layout1, null, new String[] {tagName1});

		AssetEntry assetEntry1 = _assetEntryLocalService.getEntry(
			Layout.class.getName(), layout1.getPlid());
		AssetEntry assetEntry2 = _assetEntryLocalService.getEntry(
			Layout.class.getName(), layout2.getPlid());

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			_layoutLocalService.updateAsset(
				layout1.getUserId(), layout1, null, new String[] {tagName2});

			List<AssetTag> assetTags = _assetTagLocalService.getEntryTags(
				assetEntry1.getEntryId());

			AssetTag assetTag = assetTags.get(0);

			Assert.assertEquals(tagName2, assetTag.getName());

			Assert.assertEquals(assetTags.toString(), 1, assetTags.size());

			assetTags = _assetTagLocalService.getEntryTags(
				assetEntry2.getEntryId());

			Assert.assertTrue(assetTags.toString(), assetTags.isEmpty());
		}

		List<AssetTag> assetTags = _assetTagLocalService.getEntryTags(
			assetEntry1.getEntryId());

		AssetTag assetTag = assetTags.get(0);

		Assert.assertEquals(tagName1, assetTag.getName());

		Assert.assertEquals(assetTags.toString(), 1, assetTags.size());

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		assetTags = _assetTagLocalService.getEntryTags(
			assetEntry1.getEntryId());

		assetTag = assetTags.get(0);

		Assert.assertEquals(tagName2, assetTag.getName());
		Assert.assertEquals(1, assetTag.getAssetCount());

		Assert.assertEquals(assetTags.toString(), 1, assetTags.size());
	}

	@Test
	public void testPublishLayoutWithConflictingConstraints() throws Exception {
		String friendlyURL = "/" + RandomTestUtil.randomString();

		Layout layout1 = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout1.setFriendlyURL(friendlyURL);

			layout1 = _layoutLocalService.updateLayout(layout1);
		}

		Layout layout2 = LayoutTestUtil.addTypePortletLayout(_group);

		layout2.setFriendlyURL(friendlyURL);

		layout2 = _layoutLocalService.updateLayout(layout2);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.background.task.internal.messaging." +
					"BackgroundTaskMessageListener",
				LoggerTestUtil.ERROR)) {

			_ctProcessLocalService.addCTProcess(
				_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Unable to execute background task", logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			Layout layout3 = _layoutLocalService.fetchLayout(layout1.getPlid());

			Assert.assertNotNull(layout3);

			Assert.assertEquals(layout3.getFriendlyURL(), friendlyURL);
		}

		Layout layout4 = _layoutLocalService.fetchLayout(layout2.getPlid());

		Assert.assertNotNull(layout4);

		Assert.assertEquals(layout4.getFriendlyURL(), friendlyURL);
	}

	@Test
	public void testPublishLayoutWithFriendlyURLUpdate() throws Exception {
		String ctFriendlyURL = "/" + RandomTestUtil.randomString();
		String newCTFriendlyURL = "/" + RandomTestUtil.randomString();

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout.setFriendlyURL(ctFriendlyURL);

			layout = _layoutLocalService.updateLayout(layout);
		}

		layout.setFriendlyURL(newCTFriendlyURL);

		layout = _layoutLocalService.updateLayout(layout);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.background.task.internal.messaging." +
					"BackgroundTaskMessageListener",
				LoggerTestUtil.ERROR)) {

			_ctProcessLocalService.addCTProcess(
				_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertEquals(logEntries.toString(), 0, logEntries.size());
		}

		layout = _layoutLocalService.fetchLayout(layout.getPlid());

		Assert.assertNotNull(layout);

		Assert.assertEquals(layout.getFriendlyURL(), ctFriendlyURL);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout = _layoutLocalService.fetchLayout(layout.getPlid());

			Assert.assertNotNull(layout);

			Assert.assertEquals(layout.getFriendlyURL(), newCTFriendlyURL);
		}
	}

	@Test
	public void testPublishModifiedLayout() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout.setFriendlyURL("/" + RandomTestUtil.randomString());

			layout = _layoutLocalService.updateLayout(layout);
		}

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		Layout productionLayout = _layoutLocalService.fetchLayout(
			layout.getPlid());

		Assert.assertNotNull(productionLayout);

		Assert.assertEquals(
			layout.getFriendlyURL(), productionLayout.getFriendlyURL());
	}

	@Test
	public void testPublishModifiedLayoutMergeableConflict() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String title = layout.getTitle();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout = _layoutLocalService.updateLayout(layout);
		}

		layout = _layoutLocalService.getLayout(layout.getPlid());

		layout.setTitle(RandomTestUtil.randomString());

		layout = _layoutLocalService.updateLayout(layout);

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		Layout productionLayout = _layoutLocalService.fetchLayout(
			layout.getPlid());

		Assert.assertNotNull(productionLayout);

		Assert.assertEquals(title, productionLayout.getTitle());
	}

	@Test
	public void testPublishModifiedLayoutWithIgnorable() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		Date modifiedDate = layout.getModifiedDate();

		modifiedDate = new Date((modifiedDate.getTime() / 1000) * 1000);

		layout.setModifiedDate(modifiedDate);

		layout = _layoutLocalService.updateLayout(layout);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout.setModifiedDate(
				new Date(modifiedDate.getTime() + Time.HOUR));

			layout = _layoutLocalService.updateLayout(layout);
		}

		modifiedDate = layout.getModifiedDate();

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		Layout productionLayout = _layoutLocalService.fetchLayout(
			layout.getPlid());

		Assert.assertNotNull(productionLayout);

		Assert.assertEquals(modifiedDate, productionLayout.getModifiedDate());
	}

	@Test
	public void testPublishModifiedLayoutWithIgnorableConflict()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		Date modifiedDate = layout.getModifiedDate();

		modifiedDate = new Date((modifiedDate.getTime() / 1000) * 1000);

		layout.setModifiedDate(modifiedDate);

		layout = _layoutLocalService.updateLayout(layout);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout.setModifiedDate(
				new Date(modifiedDate.getTime() + Time.HOUR));

			layout = _layoutLocalService.updateLayout(layout);
		}

		layout = _layoutLocalService.getLayout(layout.getPlid());

		layout.setModifiedDate(
			new Date(modifiedDate.getTime() + (2 * Time.HOUR)));

		layout = _layoutLocalService.updateLayout(layout);

		modifiedDate = layout.getModifiedDate();

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		Layout productionLayout = _layoutLocalService.fetchLayout(
			layout.getPlid());

		Assert.assertTrue(
			DateUtil.equals(modifiedDate, productionLayout.getModifiedDate()));
	}

	@Test
	public void testPublishModifiedLayoutWithMergeableChange()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String title = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout.setTitle(title);

			layout = _layoutLocalService.updateLayout(layout);
		}

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		Layout productionLayout = _layoutLocalService.fetchLayout(
			layout.getPlid());

		Assert.assertNotNull(productionLayout);

		Assert.assertEquals(title, productionLayout.getTitle());
	}

	@Test
	public void testPublishModifiedLayoutWithTargetDeleted() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout.setFriendlyURL("/" + RandomTestUtil.randomString());

			layout = _layoutLocalService.updateLayout(layout);
		}

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"CHANGE_TRACKING_DELETION_PROTECTION_ENABLED", false,
					false)) {

			_layoutLocalService.deleteLayout(layout);
		}

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.background.task.internal.messaging." +
					"BackgroundTaskMessageListener",
				LoggerTestUtil.ERROR)) {

			_ctProcessLocalService.addCTProcess(
				_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Throwable throwable = logEntry.getThrowable();

			Assert.assertNotNull(throwable);

			String message = throwable.toString();

			Assert.assertTrue(message, message.contains("Unable to publish "));

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	@Test
	public void testPublishNewLayout() throws Exception {
		Layout layout = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout = LayoutTestUtil.addTypePortletLayout(_group);
		}

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		Assert.assertEquals(
			layout, _layoutLocalService.fetchLayout(layout.getPlid()));
	}

	@Test
	public void testPublishRemovedLayout() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			_layoutLocalService.deleteLayout(layout);
		}

		_ctProcessLocalService.addCTProcess(
			_ctCollection.getUserId(), _ctCollection.getCtCollectionId());

		Assert.assertNull(_layoutLocalService.fetchLayout(layout.getPlid()));
	}

	@Test
	public void testPublishRemovedLayoutWithTargetModifiedInOtherPublication()
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			_layoutLocalService.deleteLayout(layout);
		}

		CTEntry ctEntry1 = _ctEntryLocalService.fetchCTEntry(
			_ctCollection.getCtCollectionId(), _layoutClassNameId,
			layout.getPlid());

		Assert.assertNotNull(ctEntry1);
		Assert.assertEquals(
			CTConstants.CT_CHANGE_TYPE_DELETION, ctEntry1.getChangeType());
		Assert.assertEquals(layout.getPlid(), ctEntry1.getModelClassPK());

		CTCollection otherCTCollection =
			_ctCollectionLocalService.addCTCollection(
				null, TestPropsValues.getCompanyId(),
				TestPropsValues.getUserId(), 0, RandomTestUtil.randomString(),
				null);

		_ctCollections.add(otherCTCollection);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					otherCTCollection.getCtCollectionId())) {

			_layoutLocalService.updateName(
				layout.getPlid(), RandomTestUtil.randomString(),
				LocaleUtil.toLanguageId(LocaleUtil.BRAZIL));
		}

		CTEntry ctEntry2 = _ctEntryLocalService.fetchCTEntry(
			otherCTCollection.getCtCollectionId(), _layoutClassNameId,
			layout.getPlid());

		Assert.assertNotNull(ctEntry2);
		Assert.assertEquals(
			CTConstants.CT_CHANGE_TYPE_MODIFICATION, ctEntry2.getChangeType());

		Assert.assertTrue(_hasConflictInfo(layout));

		otherCTCollection.setStatus(WorkflowConstants.STATUS_INCOMPLETE);

		_ctCollectionLocalService.updateCTCollection(otherCTCollection);

		Assert.assertTrue(_hasConflictInfo(layout));
	}

	@Test
	public void testRemoveLayout() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout = _layoutLocalService.deleteLayout(layout);

			Assert.assertNull(
				_layoutLocalService.fetchLayout(layout.getPlid()));

			try (SafeCloseable safeCloseable2 =
					CTCollectionThreadLocal.
						setProductionModeWithSafeCloseable()) {

				Assert.assertEquals(
					layout, _layoutLocalService.fetchLayout(layout.getPlid()));
			}
		}

		CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
			_ctCollection.getCtCollectionId(), _layoutClassNameId,
			layout.getPlid());

		Assert.assertNotNull(ctEntry);

		Assert.assertEquals(
			CTConstants.CT_CHANGE_TYPE_DELETION, ctEntry.getChangeType());
	}

	@Test
	public void testScratchedAddThenDelete() throws Exception {
		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

			try (Connection connection = DataAccess.getConnection();

				PreparedStatement preparedStatement =
					connection.prepareStatement(
						"select ctCollectionId from Layout where plid = ?")) {

				preparedStatement.setLong(1, layout.getPlid());

				try (ResultSet resultSet = preparedStatement.executeQuery()) {
					Assert.assertTrue(resultSet.next());

					Assert.assertEquals(
						_ctCollection.getCtCollectionId(),
						resultSet.getLong("ctCollectionId"));

					Assert.assertFalse(resultSet.next());
				}
			}

			_layoutLocalService.deleteLayout(layout);

			CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
				_ctCollection.getCtCollectionId(),
				_classNameLocalService.getClassNameId(Layout.class),
				layout.getPlid());

			Assert.assertNull(ctEntry);

			try (Connection connection = DataAccess.getConnection();

				PreparedStatement preparedStatement =
					connection.prepareStatement(
						"select * from Layout where plid = ?")) {

				preparedStatement.setLong(1, layout.getPlid());

				try (ResultSet resultSet = preparedStatement.executeQuery()) {
					Assert.assertFalse(resultSet.next());
				}
			}
		}
	}

	@Test
	public void testScratchedModifyThenDelete() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					_ctCollection.getCtCollectionId())) {

			layout.setTitle(RandomTestUtil.randomString());

			layout = _layoutLocalService.updateLayout(layout);

			try (Connection connection = DataAccess.getConnection();

				PreparedStatement preparedStatement =
					connection.prepareStatement(
						"select count(*) as count from Layout where plid = " +
							"?")) {

				preparedStatement.setLong(1, layout.getPlid());

				try (ResultSet resultSet = preparedStatement.executeQuery()) {
					Assert.assertTrue(resultSet.next());

					Assert.assertEquals(2, resultSet.getLong("count"));

					Assert.assertFalse(resultSet.next());
				}
			}

			_layoutLocalService.deleteLayout(layout);

			CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
				_ctCollection.getCtCollectionId(),
				_classNameLocalService.getClassNameId(Layout.class),
				layout.getPlid());

			Assert.assertNotNull(ctEntry);

			Assert.assertEquals(
				CTConstants.CT_CHANGE_TYPE_DELETION, ctEntry.getChangeType());

			try (Connection connection = DataAccess.getConnection();

				PreparedStatement preparedStatement =
					connection.prepareStatement(
						"select ctCollectionId from Layout where plid = ?")) {

				preparedStatement.setLong(1, layout.getPlid());

				try (ResultSet resultSet = preparedStatement.executeQuery()) {
					Assert.assertTrue(resultSet.next());

					Assert.assertEquals(
						CTConstants.CT_COLLECTION_ID_PRODUCTION,
						resultSet.getLong("ctCollectionId"));

					Assert.assertFalse(resultSet.next());
				}
			}
		}
	}

	@Test
	public void testUpdateLayoutWithMultiplyExpandoBridgeAttributes()
		throws Exception {

		boolean active = CacheRegistryUtil.isActive();

		try {
			CacheRegistryUtil.setActive(false);

			_classNameLocalService.checkClassNames();

			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(
					UserLocalServiceUtil.getUser(TestPropsValues.getUserId())));

			ExpandoBridge expandoBridge =
				ExpandoBridgeFactoryUtil.getExpandoBridge(
					_group.getCompanyId(), Layout.class.getName());

			expandoBridge.addAttribute(
				RandomTestUtil.randomString(), ExpandoColumnConstants.BOOLEAN);

			// Ensure that this second call to addAttribute works. See
			// LPS-183421 in LayoutLocalServiceImpl.

			expandoBridge.addAttribute(
				RandomTestUtil.randomString(), ExpandoColumnConstants.BOOLEAN);

			Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

			try (SafeCloseable safeCloseable1 =
					CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
						_ctCollection.getCtCollectionId())) {

				ServiceContext serviceContext =
					ServiceContextTestUtil.getServiceContext(
						_group.getGroupId(), TestPropsValues.getUserId());

				serviceContext.setExpandoBridgeAttributes(
					expandoBridge.getAttributes());

				_layoutLocalService.updateLayout(
					layout.getGroupId(), layout.isPrivateLayout(),
					layout.getLayoutId(), layout.getParentLayoutId(),
					layout.getNameMap(), layout.getTitleMap(),
					layout.getDescriptionMap(), layout.getKeywordsMap(),
					layout.getRobotsMap(), layout.getType(), layout.isHidden(),
					layout.getFriendlyURLMap(), false, null,
					layout.getStyleBookEntryERC(),
					layout.getStyleBookEntryScopeERC(),
					layout.getFaviconFileEntryERC(),
					layout.getFaviconFileEntryScopeERC(),
					layout.getMasterLayoutPageTemplateEntryERC(),
					layout.getMasterLayoutPageTemplateEntryScopeERC(),
					serviceContext);
			}
		}
		finally {
			CacheRegistryUtil.setActive(active);
		}
	}

	private boolean _hasConflictInfo(Layout layout) throws Exception {
		Map<Long, List<ConflictInfo>> conflictInfoMap =
			_ctCollectionLocalService.checkConflicts(_ctCollection);

		Assert.assertFalse(conflictInfoMap.isEmpty());

		List<ConflictInfo> conflictInfos = conflictInfoMap.get(
			_classNameLocalService.getClassNameId(Layout.class));

		for (ConflictInfo conflictInfo : conflictInfos) {
			if ((conflictInfo.getSourcePrimaryKey() == layout.getPlid()) &&
				Objects.equals(
					conflictInfo.getResolutionDescription(
						conflictInfo.getResourceBundle(LocaleUtil.ENGLISH)),
					_language.get(
						LocaleUtil.ENGLISH,
						"deletion-conflicts-with-modifications-in-another-" +
							"publication"))) {

				return true;
			}
		}

		return false;
	}

	private void _lockLayout(Layout layout, User user) throws PortalException {
		MockActionRequest mockActionRequest = new MockActionRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setLayout(layout);
		themeDisplay.setUser(user);

		mockActionRequest.setAttribute(WebKeys.THEME_DISPLAY, themeDisplay);

		_layoutLockManager.getLock(mockActionRequest);
	}

	private void _testDeleteLayoutWithDeletionProtectionEnabled(
			CTCollection ctCollection)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Assert.assertEquals(
				layout, _layoutLocalService.fetchLayout(layout.getPlid()));

			layout = _layoutLocalService.updateName(
				layout, RandomTestUtil.randomString(),
				LocaleUtil.toLanguageId(LocaleUtil.BRAZIL));
		}

		CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
			ctCollection.getCtCollectionId(), _layoutClassNameId,
			layout.getPlid());

		Assert.assertNotNull(ctEntry);

		try (SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"CHANGE_TRACKING_DELETION_PROTECTION_ENABLED", true, false);
			LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				BasePersistenceImpl.class.getName(), LoggerTestUtil.ERROR)) {

			_layoutLocalService.deleteLayout(layout);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Caught unexpected exception " +
					CTRequiredModelException.class.getName(),
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
		catch (Exception exception) {
			Assert.assertTrue(
				exception.getCause() instanceof CTRequiredModelException);
		}

		Assert.assertNotNull(_layoutLocalService.fetchLayout(layout.getPlid()));

		_ctProcessLocalService.addCTProcess(
			TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		try (SafeCloseable safeCloseable2 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"CHANGE_TRACKING_DELETION_PROTECTION_ENABLED", true,
					false)) {

			_layoutLocalService.deleteLayout(layout);
		}

		Assert.assertNull(_layoutLocalService.fetchLayout(layout.getPlid()));
	}

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private AssetTagLocalService _assetTagLocalService;

	@Inject
	private BulkLayoutConverter _bulkLayoutConverter;

	@Inject
	private ClassNameLocalService _classNameLocalService;

	private CTCollection _ctCollection;

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@DeleteAfterTestRun
	private final List<CTCollection> _ctCollections = new ArrayList<>();

	@Inject
	private CTEntryLocalService _ctEntryLocalService;

	@Inject
	private CTProcessLocalService _ctProcessLocalService;

	private Group _group;

	@Inject
	private Language _language;

	private long _layoutClassNameId;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutLockManager _layoutLockManager;

	@Inject
	private LayoutPermission _layoutPermission;

	@DeleteAfterTestRun
	private User _user;

}