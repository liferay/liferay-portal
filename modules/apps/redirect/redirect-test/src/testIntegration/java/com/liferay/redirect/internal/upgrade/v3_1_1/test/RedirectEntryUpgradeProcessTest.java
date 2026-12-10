/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.internal.upgrade.v3_1_1.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.configuration.admin.util.ConfigurationFilterStringUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.HashMapDictionary;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;
import com.liferay.redirect.constants.RedirectEntryConstants;
import com.liferay.redirect.model.RedirectEntry;
import com.liferay.redirect.service.RedirectEntryLocalService;
import com.liferay.redirect.service.persistence.RedirectEntryPersistence;

import java.util.Arrays;
import java.util.Dictionary;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Jonathan McCann
 */
@RunWith(Arquillian.class)
public class RedirectEntryUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator, _CLASS_NAME);
	}

	@After
	public void tearDown() throws Exception {
		Configuration[] configurations = _configurationAdmin.listConfigurations(
			"(service.factoryPid=com.liferay.redirect.internal.configuration." +
				"RedirectPatternConfiguration.scoped)");

		if (configurations == null) {
			return;
		}

		for (Configuration configuration : configurations) {
			configuration.delete();
		}
	}

	@Test
	public void testUpgrade() throws Exception {
		RedirectEntry redirectEntry =
			_redirectEntryLocalService.addRedirectEntry(
				_group.getGroupId(), RandomTestUtil.randomString(), null, false,
				RandomTestUtil.randomString(),
				RedirectEntryConstants.TYPE_ALIAS,
				RedirectEntryConstants.USER_AGENT_ALL,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		DB db = DBManagerUtil.getDB();

		db.runSQL(
			"update RedirectEntry set priority = null, type_ = null, " +
				"userAgent = null where redirectEntryId = " +
					redirectEntry.getRedirectEntryId());

		_redirectEntryPersistence.clearCache();

		_saveGroupConfiguration(_group.getGroupId());

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				_CLASS_NAME, LoggerTestUtil.WARN)) {

			_upgradeProcess.upgrade();

			List<LogEntry> logEntries = logCapture.getLogEntries();

			_assertLogEntry("broken", logEntries.get(0));
			_assertLogEntry("blog /news", logEntries.get(1));
			_assertLogEntry("promo/(.*) /offers/$1 all", logEntries.get(2));
			_assertLogEntry("*** /news all", logEntries.get(3));
			_assertLogEntry("docs /docs everyone", logEntries.get(4));
			_assertLogEntry(_TOO_LONG_PATTERN_STRING, logEntries.get(5));

			Assert.assertEquals(logEntries.toString(), 6, logEntries.size());
		}

		redirectEntry = _redirectEntryLocalService.getRedirectEntry(
			redirectEntry.getRedirectEntryId());

		Assert.assertEquals(0, redirectEntry.getPriority());
		Assert.assertEquals(
			RedirectEntryConstants.TYPE_ALIAS, redirectEntry.getType());
		Assert.assertEquals(
			RedirectEntryConstants.USER_AGENT_ALL,
			redirectEntry.getUserAgent());

		_assertRedirectEntries();

		Assert.assertNull(_getConfigurations(_group.getGroupId()));

		_testUpgradeSiteExternalReferenceCode(
			HashMapDictionaryBuilder.<String, Object>put(
				"companyId", _group.getCompanyId()
			).build());
		_testUpgradeSiteExternalReferenceCode(
			HashMapDictionaryBuilder.<String, Object>put(
				"dxp.lxc.liferay.com.virtualInstanceId",
				TestPropsValues.COMPANY_WEB_ID
			).build());
		_testUpgradeSiteExternalReferenceCode(new HashMapDictionary<>());

		long groupId = RandomTestUtil.nextLong();

		_saveGroupConfiguration(groupId);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				_CLASS_NAME, LoggerTestUtil.WARN)) {

			_upgradeProcess.upgrade();

			Configuration[] configurations = _getConfigurations(groupId);

			Assert.assertEquals(
				Arrays.toString(configurations), 1, configurations.length);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				StringBundler.concat(
					"Skipping configuration \"", configurations[0].getPid(),
					"\" because its group does not exist"),
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	private void _assertLogEntry(
		String expectedPatternString, LogEntry logEntry) {

		Assert.assertEquals(
			StringBundler.concat(
				"Skipping invalid redirect pattern \"", expectedPatternString,
				"\" for group ", _group.getGroupId()),
			logEntry.getMessage());
	}

	private void _assertRedirectEntries() throws Exception {
		List<RedirectEntry> redirectEntries =
			_redirectEntryLocalService.getRedirectEntries(
				_group.getGroupId(), RedirectEntryConstants.TYPE_PATTERN,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		_assertRedirectEntry(
			"/news/$1", 0, "^blog/(.*)", RedirectEntryConstants.USER_AGENT_ALL,
			redirectEntries.get(0));
		_assertRedirectEntry(
			"/sale/$1", 1, "^promo/(.*)", RedirectEntryConstants.USER_AGENT_ALL,
			redirectEntries.get(1));
		_assertRedirectEntry(
			"/bots/$1", 2, "^promo/(.*)", RedirectEntryConstants.USER_AGENT_BOT,
			redirectEntries.get(2));
		_assertRedirectEntry(
			"https://liferay.com", 3, "^docs/.*",
			RedirectEntryConstants.USER_AGENT_HUMAN, redirectEntries.get(3));

		Assert.assertEquals(
			redirectEntries.toString(), 4, redirectEntries.size());
	}

	private void _assertRedirectEntry(
			String expectedDestinationURL, int expectedPriority,
			String expectedSourceURL, String expectedUserAgent,
			RedirectEntry redirectEntry)
		throws Exception {

		Assert.assertNotNull(redirectEntry.getUuid());
		Assert.assertEquals(
			_group.getCompanyId(), redirectEntry.getCompanyId());
		Assert.assertEquals(
			_userLocalService.getGuestUserId(_group.getCompanyId()),
			redirectEntry.getUserId());
		Assert.assertEquals(
			expectedDestinationURL, redirectEntry.getDestinationURL());
		Assert.assertNull(redirectEntry.getExpirationDate());
		Assert.assertFalse(redirectEntry.isPermanent());
		Assert.assertEquals(expectedPriority, redirectEntry.getPriority());
		Assert.assertEquals(expectedSourceURL, redirectEntry.getSourceURL());
		Assert.assertEquals(
			RedirectEntryConstants.TYPE_PATTERN, redirectEntry.getType());
		Assert.assertEquals(expectedUserAgent, redirectEntry.getUserAgent());
		Assert.assertEquals(
			1,
			_resourcePermissionLocalService.getResourcePermissionsCount(
				_group.getCompanyId(), RedirectEntry.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(redirectEntry.getRedirectEntryId())));
	}

	private Configuration[] _getConfigurations(long groupId) throws Exception {
		return _configurationAdmin.listConfigurations(
			ConfigurationFilterStringUtil.getGroupScopedFilterString(
				_group.getCompanyId(), groupId,
				"com.liferay.redirect.internal.configuration." +
					"RedirectPatternConfiguration",
				null));
	}

	private void _saveGroupConfiguration(long groupId) throws Exception {
		_configurationProvider.saveGroupConfiguration(
			_group.getCompanyId(), groupId,
			"com.liferay.redirect.internal.configuration." +
				"RedirectPatternConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"patternStrings",
				new String[] {
					"^blog/(.*) /news/$1 all", "broken", "blog /news",
					"/promo/(.*) /sale/$1 all", "promo/(.*) /offers/$1 all",
					"^promo/(.*) /bots/$1 bot", "*** /news all",
					"docs /docs everyone", "docs/.* https://liferay.com human",
					_TOO_LONG_PATTERN_STRING
				}
			).build());
	}

	private void _testUpgradeSiteExternalReferenceCode(
			Dictionary<String, Object> properties)
		throws Exception {

		properties.put(
			"patternStrings", new String[] {"^blog/(.*) /news/$1 all"});

		Group group = GroupTestUtil.addGroup();

		properties.put(
			"siteExternalReferenceCode", group.getExternalReferenceCode());

		Configuration configuration =
			_configurationAdmin.createFactoryConfiguration(
				"com.liferay.redirect.internal.configuration." +
					"RedirectPatternConfiguration.scoped",
				StringPool.QUESTION);

		configuration.update(properties);

		String pid = configuration.getPid();

		_upgradeProcess.upgrade();

		List<RedirectEntry> redirectEntries =
			_redirectEntryLocalService.getRedirectEntries(
				group.getGroupId(), RedirectEntryConstants.TYPE_PATTERN,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		_assertRedirectEntry(
			"/news/$1", 0, "^blog/(.*)", RedirectEntryConstants.USER_AGENT_ALL,
			redirectEntries.get(0));

		Assert.assertEquals(
			redirectEntries.toString(), 1, redirectEntries.size());

		Assert.assertNull(
			_configurationAdmin.listConfigurations(
				"(service.pid=" + SystemBundleUtil.escapeFilterValue(pid) +
					")"));
	}

	private static final String _CLASS_NAME =
		"com.liferay.redirect.internal.upgrade.v3_1_1." +
			"RedirectEntryUpgradeProcess";

	private static final String _TOO_LONG_PATTERN_STRING =
		"long /" + RandomTestUtil.randomString(4000) + " all";

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	@Inject
	private ConfigurationProvider _configurationProvider;

	private Group _group;

	@Inject
	private RedirectEntryLocalService _redirectEntryLocalService;

	@Inject
	private RedirectEntryPersistence _redirectEntryPersistence;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private UpgradeProcess _upgradeProcess;

	@Inject(
		filter = "(&(component.name=com.liferay.redirect.internal.upgrade.registry.RedirectServiceUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

	@Inject
	private UserLocalService _userLocalService;

}