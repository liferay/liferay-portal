/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.staging.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.kernel.service.StagingLocalService;
import com.liferay.journal.constants.JournalPortletKeys;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutRevision;
import com.liferay.portal.kernel.model.PortletPreferences;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactoryUtil;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutRevisionLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.service.impl.LayoutRevisionLocalServiceImpl;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.style.book.model.StyleBookEntry;
import com.liferay.style.book.service.StyleBookEntryLocalService;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Roberto Díaz
 */
@FeatureFlag("LPD-105778")
@RunWith(Arquillian.class)
public class StagingLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_user = TestPropsValues.getUser();

		UserTestUtil.setUser(_user);
	}

	@Test
	public void testBranchingLayoutLayoutUpdate() throws Exception {
		Group group = GroupTestUtil.addGroup();

		LayoutTestUtil.addTypePortletLayout(group);

		Map<Locale, String> nameMap = HashMapBuilder.put(
			LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()
		).build();

		try {
			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), group, true, true, new ServiceContext());

			Group stagingGroup = group.getStagingGroup();

			List<Layout> stagingLayouts = _layoutLocalService.getLayouts(
				stagingGroup.getGroupId(), false);

			Layout stagingLayout = stagingLayouts.get(0);

			stagingLayout = _layoutLocalService.updateLayout(
				stagingLayout.getGroupId(), stagingLayout.isPrivateLayout(),
				stagingLayout.getLayoutId(), stagingLayout.getParentLayoutId(),
				nameMap, stagingLayout.getTitleMap(),
				stagingLayout.getDescriptionMap(),
				stagingLayout.getKeywordsMap(), stagingLayout.getRobotsMap(),
				stagingLayout.getType(), stagingLayout.isHidden(),
				stagingLayout.getFriendlyURLMap(), false, null,
				stagingLayout.getStyleBookEntryERC(),
				stagingLayout.getStyleBookEntryScopeERC(),
				stagingLayout.getFaviconFileEntryERC(),
				stagingLayout.getFaviconFileEntryScopeERC(),
				stagingLayout.getMasterLayoutPageTemplateEntryERC(),
				stagingLayout.getMasterLayoutPageTemplateEntryScopeERC(),
				new ServiceContext());

			stagingLayout = _layoutLocalService.updateLayout(
				stagingLayout.getGroupId(), stagingLayout.isPrivateLayout(),
				stagingLayout.getLayoutId(), stagingLayout.getParentLayoutId(),
				stagingLayout.getNameMap(),
				HashMapBuilder.put(
					LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()
				).build(),
				stagingLayout.getDescriptionMap(),
				stagingLayout.getKeywordsMap(), stagingLayout.getRobotsMap(),
				stagingLayout.getType(), stagingLayout.isHidden(),
				stagingLayout.getFriendlyURLMap(), false, null,
				stagingLayout.getStyleBookEntryERC(),
				stagingLayout.getStyleBookEntryScopeERC(),
				stagingLayout.getFaviconFileEntryERC(),
				stagingLayout.getFaviconFileEntryScopeERC(),
				stagingLayout.getMasterLayoutPageTemplateEntryERC(),
				stagingLayout.getMasterLayoutPageTemplateEntryScopeERC(),
				new ServiceContext());

			Map<Locale, String> layoutNameMap = stagingLayout.getNameMap();

			Assert.assertEquals(
				nameMap.get(LocaleUtil.getSiteDefault()),
				layoutNameMap.get(LocaleUtil.getSiteDefault()));
		}
		finally {
			_groupLocalService.deleteGroup(group.getGroupId());
		}
	}

	@Test
	public void testBranchingLayoutPortletRemoval() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		UnicodeProperties unicodeProperties =
			layout.getTypeSettingsProperties();

		String portletId = PortletIdCodec.encode(
			JournalPortletKeys.JOURNAL, PortletIdCodec.generateInstanceId());

		PortletPreferencesFactoryUtil.getLayoutPortletSetup(layout, portletId);

		unicodeProperties.setProperty("column-1", portletId);

		layout.setTypeSettingsProperties(unicodeProperties);

		_layoutLocalService.updateLayout(layout);

		try {
			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), group, true, true, new ServiceContext());

			Group stagingGroup = group.getStagingGroup();

			List<Layout> stagingLayouts = _layoutLocalService.getLayouts(
				stagingGroup.getGroupId(), false);

			Layout stagingLayout = stagingLayouts.get(0);

			List<LayoutRevision> layoutRevisions =
				_layoutRevisionLocalService.getLayoutRevisions(
					stagingLayout.getPlid());

			LayoutRevision layoutRevision = layoutRevisions.get(0);

			_portletLocalService.deletePortlet(
				stagingGroup.getCompanyId(), portletId,
				layoutRevision.getPlid());

			List<PortletPreferences> portletPreferences =
				_portletPreferencesLocalService.getPortletPreferences(
					layoutRevision.getPlid(), portletId);

			Assert.assertFalse(
				portletPreferences.toString(), portletPreferences.isEmpty());

			ServiceContext serviceContext =
				ServiceContextThreadLocal.getServiceContext();

			String[] removePortletIdsArray =
				(String[])serviceContext.getAttribute("removePortletIds");

			Assert.assertArrayEquals(
				new String[] {portletId}, removePortletIdsArray);
		}
		finally {
			_groupLocalService.deleteGroup(group.getGroupId());
		}
	}

	@Test
	public void testBranchingLayoutPortletRemovalLayoutUpdate()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		UnicodeProperties unicodeProperties =
			layout.getTypeSettingsProperties();

		String portletId = PortletIdCodec.encode(
			JournalPortletKeys.JOURNAL, PortletIdCodec.generateInstanceId());

		PortletPreferencesFactoryUtil.getLayoutPortletSetup(layout, portletId);

		unicodeProperties.setProperty("column-1", portletId);

		layout.setTypeSettingsProperties(unicodeProperties);

		_layoutLocalService.updateLayout(layout);

		try {
			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), group, true, true, new ServiceContext());

			Group stagingGroup = group.getStagingGroup();

			List<Layout> stagingLayouts = _layoutLocalService.getLayouts(
				stagingGroup.getGroupId(), false);

			Layout stagingLayout = stagingLayouts.get(0);

			ServiceContext serviceContext =
				ServiceContextThreadLocal.getServiceContext();

			serviceContext.setAttribute(
				"removePortletIds", new String[] {portletId});
			serviceContext.setCommand("delete");
			serviceContext.setWorkflowAction(
				WorkflowConstants.ACTION_SAVE_DRAFT);

			ThreadLocal<Long> layoutRevisionIdThreadLocal =
				ReflectionTestUtil.getFieldValue(
					LayoutRevisionLocalServiceImpl.class, "_layoutRevisionId");

			layoutRevisionIdThreadLocal.set(0L);

			UnicodeProperties updatedUnicodeProperties =
				stagingLayout.getTypeSettingsProperties();

			updatedUnicodeProperties.remove("column-1");

			_layoutLocalService.updateTypeSettings(
				stagingLayout, updatedUnicodeProperties.toString());

			LayoutRevision lastLayoutRevision =
				_layoutRevisionLocalService.fetchLastLayoutRevision(
					stagingLayout.getPlid(), false);

			List<PortletPreferences> portletPreferences =
				_portletPreferencesLocalService.getPortletPreferences(
					lastLayoutRevision.getLayoutRevisionId(), portletId);

			Assert.assertTrue(
				portletPreferences.toString(), portletPreferences.isEmpty());
		}
		finally {
			_groupLocalService.deleteGroup(group.getGroupId());
		}
	}

	@Test
	public void testBranchingLayoutPortletRemovalLayoutUpdateNoContextParam()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		UnicodeProperties unicodeProperties =
			layout.getTypeSettingsProperties();

		String portletId = PortletIdCodec.encode(
			JournalPortletKeys.JOURNAL, PortletIdCodec.generateInstanceId());

		PortletPreferencesFactoryUtil.getLayoutPortletSetup(layout, portletId);

		unicodeProperties.setProperty("column-1", portletId);

		layout.setTypeSettingsProperties(unicodeProperties);

		_layoutLocalService.updateLayout(layout);

		try {
			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), group, true, true, new ServiceContext());

			Group stagingGroup = group.getStagingGroup();

			List<Layout> stagingLayouts = _layoutLocalService.getLayouts(
				stagingGroup.getGroupId(), false);

			Layout stagingLayout = stagingLayouts.get(0);

			ServiceContext serviceContext =
				ServiceContextThreadLocal.getServiceContext();

			serviceContext.setCommand("delete");
			serviceContext.setWorkflowAction(
				WorkflowConstants.ACTION_SAVE_DRAFT);

			ThreadLocal<Long> layoutRevisionIdThreadLocal =
				ReflectionTestUtil.getFieldValue(
					LayoutRevisionLocalServiceImpl.class, "_layoutRevisionId");

			layoutRevisionIdThreadLocal.set(0L);

			UnicodeProperties updatedUnicodeProperties =
				stagingLayout.getTypeSettingsProperties();

			updatedUnicodeProperties.remove("column-1");

			_layoutLocalService.updateTypeSettings(
				stagingLayout, updatedUnicodeProperties.toString());

			LayoutRevision lastLayoutRevision =
				_layoutRevisionLocalService.fetchLastLayoutRevision(
					stagingLayout.getPlid(), false);

			List<PortletPreferences> portletPreferences =
				_portletPreferencesLocalService.getPortletPreferences(
					lastLayoutRevision.getLayoutRevisionId(), portletId);

			Assert.assertFalse(
				portletPreferences.toString(), portletPreferences.isEmpty());
		}
		finally {
			_groupLocalService.deleteGroup(group.getGroupId());
		}
	}

	@Test
	public void testDisableStaging() throws Exception {
		Group group = GroupTestUtil.addGroup();

		try {
			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), group, false, false, new ServiceContext());

			String typeSettings = group.getTypeSettings();

			_stagingLocalService.disableStaging(group, new ServiceContext());

			Assert.assertEquals(typeSettings, group.getTypeSettings());

			group = _groupLocalService.getGroup(group.getGroupId());

			Assert.assertFalse(group.hasStagingGroup());
		}
		finally {
			_groupLocalService.deleteGroup(group.getGroupId());
		}
	}

	@Test
	public void testDisableStagingWithParentGroup() throws Exception {
		Group parentGroup = GroupTestUtil.addGroup();

		Group childGroup = GroupTestUtil.addGroup(parentGroup.getGroupId());

		try {
			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), childGroup, false, false,
				new ServiceContext());

			_stagingLocalService.disableStaging(
				childGroup, new ServiceContext());

			childGroup = _groupLocalService.getGroup(childGroup.getGroupId());

			Assert.assertFalse(childGroup.hasStagingGroup());
		}
		finally {
			_groupLocalService.deleteGroup(childGroup.getGroupId());

			_groupLocalService.deleteGroup(parentGroup.getGroupId());
		}
	}

	@Test
	public void testDisableStagingWithStagedChildGroup() throws Exception {
		Group parentGroup = GroupTestUtil.addGroup();

		Group childGroup = GroupTestUtil.addGroup(parentGroup.getGroupId());

		try {
			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), parentGroup, false, false,
				new ServiceContext());

			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), childGroup, false, false,
				new ServiceContext());

			_stagingLocalService.disableStaging(
				parentGroup, new ServiceContext());

			childGroup = _groupLocalService.getGroup(childGroup.getGroupId());

			Group childGroupStagingGroup = childGroup.getStagingGroup();

			Assert.assertEquals(
				childGroupStagingGroup.getParentGroupId(),
				childGroup.getParentGroupId());
		}
		finally {
			_groupLocalService.deleteGroup(childGroup.getGroupId());

			_groupLocalService.deleteGroup(parentGroup.getGroupId());
		}
	}

	@Test
	public void testEnableLocalStaging() throws Exception {
		Group group = GroupTestUtil.addGroup();

		try {
			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), group, false, false, new ServiceContext());

			group = _groupLocalService.getGroup(group.getGroupId());

			Assert.assertTrue(group.hasStagingGroup());
		}
		finally {
			_groupLocalService.deleteGroup(group.getGroupId());
		}
	}

	@FeatureFlag(enable = false, value = "LPD-105778")
	@Test
	public void testEnableLocalStagingWhenFeatureFlagDisabled()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		try {
			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), group, false, false, new ServiceContext());

			group = _groupLocalService.getGroup(group.getGroupId());

			Assert.assertTrue(group.hasStagingGroup());

			UnicodeProperties typeSettingsUnicodeProperties =
				group.getTypeSettingsProperties();

			Assert.assertFalse(
				GetterUtil.getBoolean(
					typeSettingsUnicodeProperties.getProperty(
						"branchingPrivate")));
			Assert.assertFalse(
				GetterUtil.getBoolean(
					typeSettingsUnicodeProperties.getProperty(
						"branchingPublic")));
		}
		finally {
			_groupLocalService.deleteGroup(group.getGroupId());
		}
	}

	@FeatureFlag(enable = false, value = "LPD-105778")
	@Test
	public void testEnableLocalStagingWithBranchingWhenFeatureFlagDisabled()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		try {
			AssertUtils.assertFailure(
				UnsupportedOperationException.class,
				"Feature flag LPD-105778 is disabled for company " +
					group.getCompanyId(),
				() -> _stagingLocalService.enableLocalStaging(
					_user.getUserId(), group, true, true,
					new ServiceContext()));

			Group liveGroup = _groupLocalService.getGroup(group.getGroupId());

			Assert.assertFalse(liveGroup.hasStagingGroup());
		}
		finally {
			_groupLocalService.deleteGroup(group.getGroupId());
		}
	}

	@Test
	public void testEnableLocalStagingWithParentGroup() throws Exception {
		Group parentGroup = GroupTestUtil.addGroup();

		Group group = GroupTestUtil.addGroup(parentGroup.getGroupId());

		try {
			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), group, false, false, new ServiceContext());

			group = _groupLocalService.getGroup(group.getGroupId());

			Group groupStagingGroup = group.getStagingGroup();

			Assert.assertEquals(
				parentGroup.getGroupId(), group.getParentGroupId());

			Assert.assertEquals(
				parentGroup.getGroupId(), groupStagingGroup.getParentGroupId());
		}
		finally {
			_groupLocalService.deleteGroup(group.getGroupId());

			_groupLocalService.deleteGroup(parentGroup.getGroupId());
		}
	}

	@Test
	public void testEnableLocalStagingWithStagedChildGroup() throws Exception {
		Group parentGroup = GroupTestUtil.addGroup();

		Group childGroup = GroupTestUtil.addGroup(parentGroup.getGroupId());

		try {
			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), childGroup, false, false,
				new ServiceContext());

			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), parentGroup, false, false,
				new ServiceContext());

			childGroup = _groupLocalService.getGroup(childGroup.getGroupId());

			Group childGroupStagingGroup = childGroup.getStagingGroup();

			Assert.assertEquals(
				parentGroup.getGroupId(), childGroup.getParentGroupId());

			Assert.assertEquals(
				parentGroup.getGroupId(),
				childGroupStagingGroup.getParentGroupId());
		}
		finally {
			_groupLocalService.deleteGroup(childGroup.getGroupId());

			_groupLocalService.deleteGroup(parentGroup.getGroupId());
		}
	}

	@Test
	public void testEnableLocalStagingWithStagedParentGroup() throws Exception {
		Group parentGroup = GroupTestUtil.addGroup();

		Group childGroup = GroupTestUtil.addGroup(parentGroup.getGroupId());

		try {
			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), parentGroup, false, false,
				new ServiceContext());

			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), childGroup, false, false,
				new ServiceContext());

			childGroup = _groupLocalService.getGroup(childGroup.getGroupId());

			Group childGroupStagingGroup = childGroup.getStagingGroup();

			Assert.assertEquals(
				parentGroup.getGroupId(), childGroup.getParentGroupId());

			Assert.assertEquals(
				parentGroup.getGroupId(),
				childGroupStagingGroup.getParentGroupId());
		}
		finally {
			_groupLocalService.deleteGroup(childGroup.getGroupId());

			_groupLocalService.deleteGroup(parentGroup.getGroupId());
		}
	}

	@FeatureFlag("LPD-57283")
	@Test
	@TestInfo("LPD-89203")
	public void testEnableLocalStagingWithStyleBookEntryScopeERC()
		throws Exception {

		Group group = GroupTestUtil.addGroup();
		Group scopeGroup = GroupTestUtil.addGroup();

		try {
			Layout layout = LayoutTestUtil.addTypePortletLayout(group);

			StyleBookEntry styleBookEntry =
				_styleBookEntryLocalService.addStyleBookEntry(
					null, TestPropsValues.getUserId(), scopeGroup.getGroupId(),
					false, null, null, RandomTestUtil.randomString(), null,
					RandomTestUtil.randomString(),
					ServiceContextTestUtil.getServiceContext(
						scopeGroup.getGroupId(), TestPropsValues.getUserId()));

			layout.setStyleBookEntryERC(
				styleBookEntry.getExternalReferenceCode());

			layout.setStyleBookEntryScopeERC(
				scopeGroup.getExternalReferenceCode());

			layout = _layoutLocalService.updateLayout(layout);

			_stagingLocalService.enableLocalStaging(
				_user.getUserId(), group, true, false, new ServiceContext());

			Group stagingGroup = group.getStagingGroup();

			Layout stagingLayout =
				_layoutLocalService.getLayoutByUuidAndGroupId(
					layout.getUuid(), stagingGroup.getGroupId(), false);

			Assert.assertEquals(
				styleBookEntry.getExternalReferenceCode(),
				stagingLayout.getStyleBookEntryERC());
			Assert.assertEquals(
				scopeGroup.getExternalReferenceCode(),
				stagingLayout.getStyleBookEntryScopeERC());
		}
		finally {
			_groupLocalService.deleteGroup(group.getGroupId());
			_groupLocalService.deleteGroup(scopeGroup.getGroupId());
		}
	}

	@Test
	@TestInfo("LPD-89203")
	public void testEnableLocalStagingWithStyleBookEntryScopeERCAndFeatureFlagDisabled()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		try {
			Layout layout = LayoutTestUtil.addTypePortletLayout(group);

			layout.setStyleBookEntryERC(RandomTestUtil.randomString());
			layout.setStyleBookEntryScopeERC(RandomTestUtil.randomString());

			layout = _layoutLocalService.updateLayout(layout);

			try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
					"com.liferay.batch.engine.internal." +
						"BatchEngineImportTaskExecutorImpl",
					LoggerTestUtil.ERROR)) {

				_stagingLocalService.enableLocalStaging(
					_user.getUserId(), group, true, false,
					new ServiceContext());

				List<LogEntry> logEntries = logCapture.getLogEntries();

				LogEntry logEntry = logEntries.get(0);

				String message = logEntry.getMessage();

				Assert.assertTrue(
					message,
					message.contains(
						"Feature flag LPD-57283 is disabled for company " +
							group.getCompanyId()));

				Assert.assertEquals(
					logEntries.toString(), 1, logEntries.size());
			}

			Group stagingGroup = group.getStagingGroup();

			Layout stagingLayout =
				_layoutLocalService.fetchLayoutByUuidAndGroupId(
					layout.getUuid(), stagingGroup.getGroupId(), false);

			Assert.assertNull(stagingLayout);
		}
		finally {
			_groupLocalService.deleteGroup(group.getGroupId());
		}
	}

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutRevisionLocalService _layoutRevisionLocalService;

	@Inject
	private PortletLocalService _portletLocalService;

	@Inject
	private PortletPreferencesLocalService _portletPreferencesLocalService;

	@Inject
	private StagingLocalService _stagingLocalService;

	@Inject
	private StyleBookEntryLocalService _styleBookEntryLocalService;

	private User _user;

}