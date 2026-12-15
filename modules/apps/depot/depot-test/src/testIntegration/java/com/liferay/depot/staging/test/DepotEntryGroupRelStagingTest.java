/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.depot.staging.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.model.DepotEntryGroupRel;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.depot.test.util.DepotStagingTestUtil;
import com.liferay.depot.test.util.DepotTestUtil;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationParameterMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationSettingsMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.constants.ExportImportConfigurationConstants;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalService;
import com.liferay.exportimport.kernel.service.ExportImportLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.File;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alicia Garcia
 * @author Alejandro Tardín
 */
@RunWith(Arquillian.class)
public class DepotEntryGroupRelStagingTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_liveDepotEntry = _addDepotEntry();

		_liveGroup = GroupTestUtil.addGroup();
	}

	@Test
	public void testDepotEntryGroupRelAfterConnectingStagedDepotAndStagedSite()
		throws Exception {

		DepotTestUtil.withLocalStagingEnabled(
			_liveDepotEntry,
			stagingDepotEntry -> DepotTestUtil.withLocalStagingEnabled(
				_liveGroup,
				stagingGroup -> {
					DepotEntryGroupRel stagingDepotEntryGroupRel =
						_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
							stagingDepotEntry.getDepotEntryId(),
							stagingGroup.getGroupId());

					Assert.assertEquals(
						stagingDepotEntry.getDepotEntryId(),
						stagingDepotEntryGroupRel.getDepotEntryId());

					Assert.assertNull(
						_depotEntryGroupRelLocalService.
							fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
								stagingDepotEntry.getDepotEntryId(),
								_liveGroup.getGroupId()));
					Assert.assertNull(
						_depotEntryGroupRelLocalService.
							fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
								_liveDepotEntry.getDepotEntryId(),
								stagingGroup.getGroupId()));
				}));
	}

	@Test
	public void testDepotEntryGroupRelAfterPublishingConnectedSite()
		throws Exception {

		_testDepotEntryGroupRelAfterPublishingConnectedSiteWithoutPermissionChecker();
		_testDepotEntryGroupRelAfterPublishingConnectedSiteWithoutUpdatePermission();

		DepotTestUtil.withLocalStagingEnabled(
			_liveDepotEntry,
			stagingDepotEntry -> DepotTestUtil.withLocalStagingEnabled(
				_liveGroup,
				stagingGroup -> {
					DepotEntryGroupRel stagingDepotEntryGroupRel =
						_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
							stagingDepotEntry.getDepotEntryId(),
							stagingGroup.getGroupId());

					DepotStagingTestUtil.publishLayouts(
						stagingGroup, _liveGroup);

					DepotEntryGroupRel liveDepotEntryGroupRel =
						_depotEntryGroupRelLocalService.
							getDepotEntryGroupRelByUuidAndGroupId(
								stagingDepotEntryGroupRel.getUuid(),
								_liveGroup.getGroupId());

					stagingDepotEntryGroupRel =
						_depotEntryGroupRelLocalService.
							getDepotEntryGroupRelByUuidAndGroupId(
								stagingDepotEntryGroupRel.getUuid(),
								stagingGroup.getGroupId());

					Assert.assertEquals(
						liveDepotEntryGroupRel.isSearchable(),
						stagingDepotEntryGroupRel.isSearchable());
					Assert.assertEquals(
						liveDepotEntryGroupRel.isDdmStructuresAvailable(),
						stagingDepotEntryGroupRel.isDdmStructuresAvailable());

					Assert.assertEquals(
						_liveDepotEntry.getDepotEntryId(),
						liveDepotEntryGroupRel.getDepotEntryId());

					Assert.assertEquals(
						_liveGroup.getGroupId(),
						liveDepotEntryGroupRel.getToGroupId());

					Assert.assertEquals(
						stagingDepotEntry.getDepotEntryId(),
						stagingDepotEntryGroupRel.getDepotEntryId());

					Assert.assertEquals(
						stagingGroup.getGroupId(),
						stagingDepotEntryGroupRel.getToGroupId());

					Assert.assertNull(
						_depotEntryGroupRelLocalService.
							fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
								stagingDepotEntry.getDepotEntryId(),
								_liveGroup.getGroupId()));
					Assert.assertNull(
						_depotEntryGroupRelLocalService.
							fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
								_liveDepotEntry.getDepotEntryId(),
								stagingGroup.getGroupId()));
				}));
	}

	@Test
	public void testDepotEntryGroupRelAfterPublishingDeletedConnection()
		throws Exception {

		DepotTestUtil.withLocalStagingEnabled(
			_liveDepotEntry,
			stagingDepotEntry -> DepotTestUtil.withLocalStagingEnabled(
				_liveGroup,
				stagingGroup -> {
					DepotEntryGroupRel stagingDepotEntryGroupRel =
						_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
							stagingDepotEntry.getDepotEntryId(),
							stagingGroup.getGroupId());

					DepotStagingTestUtil.publishLayouts(
						stagingGroup, _liveGroup);

					_depotEntryGroupRelLocalService.deleteDepotEntryGroupRel(
						stagingDepotEntryGroupRel);

					DepotEntryGroupRel liveDepotEntryGroupRel =
						_depotEntryGroupRelLocalService.
							getDepotEntryGroupRelByUuidAndGroupId(
								stagingDepotEntryGroupRel.getUuid(),
								_liveGroup.getGroupId());

					Assert.assertNotNull(liveDepotEntryGroupRel);

					DepotStagingTestUtil.publishLayouts(
						stagingGroup, _liveGroup);

					liveDepotEntryGroupRel =
						_depotEntryGroupRelLocalService.
							fetchDepotEntryGroupRelByUuidAndGroupId(
								stagingDepotEntryGroupRel.getUuid(),
								_liveGroup.getGroupId());

					Assert.assertNull(liveDepotEntryGroupRel);
				}));
	}

	@Test
	public void testDepotEntryGroupRelAfterPublishingModifiedConnection()
		throws Exception {

		_testDepotEntryGroupRelAfterPublishingModifiedConnectionWithoutUpdatePermission();

		DepotTestUtil.withLocalStagingEnabled(
			_liveDepotEntry,
			stagingDepotEntry -> DepotTestUtil.withLocalStagingEnabled(
				_liveGroup,
				stagingGroup -> {
					DepotEntryGroupRel stagingDepotEntryGroupRel =
						_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
							stagingDepotEntry.getDepotEntryId(),
							stagingGroup.getGroupId());

					DepotStagingTestUtil.publishLayouts(
						stagingGroup, _liveGroup);

					_depotEntryGroupRelLocalService.updateSearchable(
						stagingDepotEntryGroupRel.getDepotEntryGroupRelId(),
						false);

					DepotEntryGroupRel liveDepotEntryGroupRel =
						_depotEntryGroupRelLocalService.
							getDepotEntryGroupRelByUuidAndGroupId(
								stagingDepotEntryGroupRel.getUuid(),
								_liveGroup.getGroupId());

					Assert.assertTrue(liveDepotEntryGroupRel.isSearchable());

					DepotStagingTestUtil.publishLayouts(
						stagingGroup, _liveGroup);

					liveDepotEntryGroupRel =
						_depotEntryGroupRelLocalService.
							getDepotEntryGroupRelByUuidAndGroupId(
								stagingDepotEntryGroupRel.getUuid(),
								_liveGroup.getGroupId());

					Assert.assertFalse(liveDepotEntryGroupRel.isSearchable());
				}));
	}

	@Test
	public void testDepotEntryGroupRelAfterStagingDepot() throws Exception {
		DepotEntryGroupRel liveDepotEntryGroupRel =
			_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
				_liveDepotEntry.getDepotEntryId(), _liveGroup.getGroupId());

		DepotTestUtil.withLocalStagingEnabled(
			_liveDepotEntry,
			stagingDepotEntry -> {
				Assert.assertEquals(
					liveDepotEntryGroupRel,
					_depotEntryGroupRelLocalService.
						getDepotEntryGroupRelByUuidAndGroupId(
							liveDepotEntryGroupRel.getUuid(),
							_liveGroup.getGroupId()));

				Assert.assertNull(
					_depotEntryGroupRelLocalService.
						fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
							stagingDepotEntry.getDepotEntryId(),
							_liveGroup.getGroupId()));
			});
	}

	@Test
	public void testDepotEntryGroupRelAfterStagingDepotAndSite()
		throws Exception {

		DepotEntryGroupRel liveDepotEntryGroupRel =
			_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
				_liveDepotEntry.getDepotEntryId(), _liveGroup.getGroupId(),
				false);

		DepotTestUtil.withLocalStagingEnabled(
			_liveDepotEntry,
			stagingDepotEntry -> DepotTestUtil.withLocalStagingEnabled(
				_liveGroup,
				stagingGroup -> {
					DepotEntryGroupRel stagingDepotEntryGroupRel =
						_depotEntryGroupRelLocalService.
							getDepotEntryGroupRelByUuidAndGroupId(
								liveDepotEntryGroupRel.getUuid(),
								stagingGroup.getGroupId());

					Assert.assertEquals(
						liveDepotEntryGroupRel.isSearchable(),
						stagingDepotEntryGroupRel.isSearchable());
					Assert.assertEquals(
						liveDepotEntryGroupRel.isDdmStructuresAvailable(),
						stagingDepotEntryGroupRel.isDdmStructuresAvailable());

					Assert.assertEquals(
						_liveDepotEntry.getDepotEntryId(),
						liveDepotEntryGroupRel.getDepotEntryId());

					Assert.assertEquals(
						_liveGroup.getGroupId(),
						liveDepotEntryGroupRel.getToGroupId());

					Assert.assertEquals(
						stagingDepotEntry.getDepotEntryId(),
						stagingDepotEntryGroupRel.getDepotEntryId());

					Assert.assertEquals(
						stagingGroup.getGroupId(),
						stagingDepotEntryGroupRel.getToGroupId());

					Assert.assertNull(
						_depotEntryGroupRelLocalService.
							fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
								stagingDepotEntry.getDepotEntryId(),
								_liveGroup.getGroupId()));
					Assert.assertNull(
						_depotEntryGroupRelLocalService.
							fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
								_liveDepotEntry.getDepotEntryId(),
								stagingGroup.getGroupId()));
				}));
	}

	@Test
	public void testDepotEntryGroupRelAfterStagingSiteAndDepot()
		throws Exception {

		DepotEntryGroupRel liveDepotEntryGroupRel =
			_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
				_liveDepotEntry.getDepotEntryId(), _liveGroup.getGroupId());

		DepotTestUtil.withLocalStagingEnabled(
			_liveGroup,
			stagingGroup -> DepotTestUtil.withLocalStagingEnabled(
				_liveDepotEntry,
				stagingDepotEntry -> {
					Assert.assertEquals(
						liveDepotEntryGroupRel,
						_depotEntryGroupRelLocalService.
							getDepotEntryGroupRelByUuidAndGroupId(
								liveDepotEntryGroupRel.getUuid(),
								_liveGroup.getGroupId()));

					Assert.assertNotNull(
						_depotEntryGroupRelLocalService.
							fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
								stagingDepotEntry.getDepotEntryId(),
								stagingGroup.getGroupId()));
				}));
	}

	@Test
	public void testDepotEntryGroupRelConnectedToStagedSiteBeforeConnectingStagedDepotAndStagedSite()
		throws Exception {

		DepotEntryGroupRel livingDepotEntryGroupRel =
			_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
				_liveDepotEntry.getDepotEntryId(), _liveGroup.getGroupId());

		Assert.assertEquals(
			_liveDepotEntry.getDepotEntryId(),
			livingDepotEntryGroupRel.getDepotEntryId());

		Assert.assertNotNull(
			_depotEntryGroupRelLocalService.
				fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
					_liveDepotEntry.getDepotEntryId(),
					_liveGroup.getGroupId()));

		DepotTestUtil.withLocalStagingEnabled(
			_liveGroup,
			stagingGroup -> {
				Assert.assertNotNull(
					_depotEntryGroupRelLocalService.
						fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
							_liveDepotEntry.getDepotEntryId(),
							stagingGroup.getGroupId()));

				DepotTestUtil.withLocalStagingEnabled(
					_liveDepotEntry,
					stagingDepotEntry -> Assert.assertNotNull(
						_depotEntryGroupRelLocalService.
							fetchDepotEntryGroupRelByDepotEntryIdToGroupId(
								stagingDepotEntry.getDepotEntryId(),
								stagingGroup.getGroupId())));
			});
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			Collections.singletonMap(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()),
			Collections.singletonMap(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()),
			DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());
	}

	private void _testDepotEntryGroupRelAfterPublishingConnectedSiteWithoutPermissionChecker()
		throws Exception {

		DepotTestUtil.withLocalStagingEnabled(
			_liveGroup,
			stagingGroup -> {
				DepotEntryGroupRel stagingDepotEntryGroupRel =
					_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
						_liveDepotEntry.getDepotEntryId(),
						stagingGroup.getGroupId());

				User user = TestPropsValues.getUser();

				ExportImportConfiguration exportImportConfiguration =
					_exportImportConfigurationLocalService.
						addDraftExportImportConfiguration(
							user.getUserId(),
							ExportImportConfigurationConstants.
								TYPE_PUBLISH_LAYOUT_LOCAL,
							ExportImportConfigurationSettingsMapFactoryUtil.
								buildPublishLayoutLocalSettingsMap(
									user, stagingGroup.getGroupId(),
									_liveGroup.getGroupId(), false, new long[0],
									ExportImportConfigurationParameterMapFactoryUtil.
										buildFullPublishParameterMap()));

				File file = _exportImportLocalService.exportLayoutsAsFile(
					exportImportConfiguration);

				try (ContextUserReplace contextUserReplace =
						new ContextUserReplace(user, null);
					LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
						"com.liferay.depot.internal.exportimport.data." +
							"handler.DepotEntryGroupRelStagedModelDataHandler",
						LoggerTestUtil.WARN)) {

					_exportImportLocalService.importLayouts(
						exportImportConfiguration, file);

					Assert.assertNull(
						_depotEntryGroupRelLocalService.
							fetchDepotEntryGroupRelByUuidAndGroupId(
								stagingDepotEntryGroupRel.getUuid(),
								_liveGroup.getGroupId()));

					List<LogEntry> logEntries = logCapture.getLogEntries();

					LogEntry logEntry = logEntries.get(0);

					Assert.assertEquals(
						StringBundler.concat(
							"Unable to import depot entry group relationship ",
							"for depot entry ",
							_liveDepotEntry.getDepotEntryId(),
							" without UPDATE permission"),
						logEntry.getMessage());

					Assert.assertEquals(
						logEntries.toString(), 1, logEntries.size());
				}
			});
	}

	private void _testDepotEntryGroupRelAfterPublishingConnectedSiteWithoutUpdatePermission()
		throws Exception {

		DepotTestUtil.withLocalStagingEnabled(
			_liveGroup,
			stagingGroup -> {
				DepotEntryGroupRel stagingDepotEntryGroupRel =
					_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
						_liveDepotEntry.getDepotEntryId(),
						stagingGroup.getGroupId());

				User user = UserTestUtil.addUser();

				UserTestUtil.addUserGroupRole(
					user.getUserId(), _liveGroup.getGroupId(),
					RoleConstants.SITE_ADMINISTRATOR);
				UserTestUtil.addUserGroupRole(
					user.getUserId(), stagingGroup.getGroupId(),
					RoleConstants.SITE_ADMINISTRATOR);

				try (ContextUserReplace contextUserReplace =
						new ContextUserReplace(user)) {

					DepotStagingTestUtil.publishLayouts(
						stagingGroup, _liveGroup);
				}

				Assert.assertNull(
					_depotEntryGroupRelLocalService.
						fetchDepotEntryGroupRelByUuidAndGroupId(
							stagingDepotEntryGroupRel.getUuid(),
							_liveGroup.getGroupId()));

				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				Assert.assertNotNull(
					_depotEntryGroupRelLocalService.
						fetchDepotEntryGroupRelByUuidAndGroupId(
							stagingDepotEntryGroupRel.getUuid(),
							_liveGroup.getGroupId()));

				_userLocalService.deleteUser(user);
			});
	}

	private void _testDepotEntryGroupRelAfterPublishingModifiedConnectionWithoutUpdatePermission()
		throws Exception {

		DepotTestUtil.withLocalStagingEnabled(
			_liveGroup,
			stagingGroup -> {
				DepotEntryGroupRel stagingDepotEntryGroupRel =
					_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
						_liveDepotEntry.getDepotEntryId(),
						stagingGroup.getGroupId());

				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				_depotEntryGroupRelLocalService.updateSearchable(
					stagingDepotEntryGroupRel.getDepotEntryGroupRelId(), false);

				User user = UserTestUtil.addUser();

				UserTestUtil.addUserGroupRole(
					user.getUserId(), _liveGroup.getGroupId(),
					RoleConstants.SITE_ADMINISTRATOR);
				UserTestUtil.addUserGroupRole(
					user.getUserId(), stagingGroup.getGroupId(),
					RoleConstants.SITE_ADMINISTRATOR);

				try (ContextUserReplace contextUserReplace =
						new ContextUserReplace(user)) {

					DepotStagingTestUtil.publishLayouts(
						stagingGroup, _liveGroup);
				}

				DepotEntryGroupRel liveDepotEntryGroupRel =
					_depotEntryGroupRelLocalService.
						getDepotEntryGroupRelByUuidAndGroupId(
							stagingDepotEntryGroupRel.getUuid(),
							_liveGroup.getGroupId());

				Assert.assertTrue(liveDepotEntryGroupRel.isSearchable());

				_userLocalService.deleteUser(user);
			});
	}

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private ExportImportConfigurationLocalService
		_exportImportConfigurationLocalService;

	@Inject
	private ExportImportLocalService _exportImportLocalService;

	@DeleteAfterTestRun
	private DepotEntry _liveDepotEntry;

	@DeleteAfterTestRun
	private Group _liveGroup;

	@Inject
	private UserLocalService _userLocalService;

}