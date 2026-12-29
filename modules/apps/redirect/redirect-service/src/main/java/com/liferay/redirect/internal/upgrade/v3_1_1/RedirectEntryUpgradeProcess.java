/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.internal.upgrade.v3_1_1;

import com.google.re2j.Pattern;
import com.google.re2j.PatternSyntaxException;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.kernel.uuid.PortalUUIDUtil;
import com.liferay.redirect.constants.RedirectEntryConstants;
import com.liferay.redirect.model.RedirectEntry;

import java.sql.PreparedStatement;
import java.sql.Timestamp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Dictionary;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Jonathan McCann
 */
public class RedirectEntryUpgradeProcess extends UpgradeProcess {

	public RedirectEntryUpgradeProcess(
		ConfigurationAdmin configurationAdmin,
		GroupLocalService groupLocalService,
		ResourceLocalService resourceLocalService,
		UserLocalService userLocalService) {

		_configurationAdmin = configurationAdmin;
		_groupLocalService = groupLocalService;
		_resourceLocalService = resourceLocalService;
		_userLocalService = userLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		runSQL(
			StringBundler.concat(
				"update RedirectEntry set priority = 0, type_ = ",
				RedirectEntryConstants.TYPE_ALIAS, ", userAgent = ",
				RedirectEntryConstants.USER_AGENT_ALL, " where type_ is null"));

		dropIndexes(Collections.singletonList("IX_5040C136"), "RedirectEntry");

		String filterString =
			"(service.factoryPid=com.liferay.redirect.internal.configuration." +
				"RedirectPatternConfiguration.scoped)";

		if (PropsValues.DATABASE_PARTITION_ENABLED) {
			filterString = StringBundler.concat(
				"(&(companyId=", CompanyThreadLocal.getCompanyId(), ")",
				filterString, ")");
		}

		Configuration[] configurations = _configurationAdmin.listConfigurations(
			filterString);

		if (ArrayUtil.isEmpty(configurations)) {
			return;
		}

		for (Configuration configuration : configurations) {
			Dictionary<String, Object> properties =
				configuration.getProcessedProperties(null);

			if (properties == null) {
				continue;
			}

			Group group = _groupLocalService.fetchGroup(
				GetterUtil.getLong(properties.get("groupId")));

			if (group == null) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						StringBundler.concat(
							"Skipping configuration \"", configuration.getPid(),
							"\" because its group does not exist"));
				}

				continue;
			}

			_addRedirectEntries(
				group.getCompanyId(), group.getGroupId(),
				GetterUtil.getStringValues(properties.get("patternStrings")));

			configuration.delete();
		}
	}

	private void _addRedirectEntries(
			long companyId, long groupId, String[] patternStrings)
		throws Exception {

		try (PreparedStatement preparedStatement =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					StringBundler.concat(
						"insert into RedirectEntry (mvccVersion, uuid_, ",
						"redirectEntryId, groupId, companyId, userId, ",
						"createDate, modifiedDate, destinationURL, ",
						"permanent_, priority, sourceURL, type_, userAgent) ",
						"values (0, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"))) {

			int priority = 0;
			List<Long> redirectEntryIds = new ArrayList<>();
			Set<String> sourceURLUserAgents = new HashSet<>();
			Timestamp timestamp = new Timestamp(System.currentTimeMillis());
			long userId = _userLocalService.getGuestUserId(companyId);

			for (String patternString : patternStrings) {
				String[] parts = patternString.split("\\s+", 3);

				String sourceURL = _normalize(parts[0]);

				if ((parts.length < 3) || parts[0].isEmpty() ||
					!_isValid(parts[1], sourceURL, parts[2]) ||
					!sourceURLUserAgents.add(
						StringBundler.concat(
							sourceURL, StringPool.SPACE, parts[2]))) {

					if (_log.isWarnEnabled()) {
						_log.warn(
							StringBundler.concat(
								"Skipping invalid redirect pattern \"",
								patternString, "\" for group ", groupId));
					}

					continue;
				}

				long redirectEntryId = increment();

				preparedStatement.setString(1, PortalUUIDUtil.generate());
				preparedStatement.setLong(2, redirectEntryId);
				preparedStatement.setLong(3, groupId);
				preparedStatement.setLong(4, companyId);
				preparedStatement.setLong(5, userId);
				preparedStatement.setTimestamp(6, timestamp);
				preparedStatement.setTimestamp(7, timestamp);
				preparedStatement.setString(8, parts[1]);
				preparedStatement.setBoolean(9, false);
				preparedStatement.setInt(10, priority);
				preparedStatement.setString(11, sourceURL);
				preparedStatement.setInt(
					12, RedirectEntryConstants.TYPE_PATTERN);
				preparedStatement.setInt(13, _userAgents.get(parts[2]));

				preparedStatement.addBatch();

				priority++;

				redirectEntryIds.add(redirectEntryId);
			}

			preparedStatement.executeBatch();

			for (long redirectEntryId : redirectEntryIds) {
				_resourceLocalService.addResources(
					companyId, groupId, userId, RedirectEntry.class.getName(),
					redirectEntryId, false, false, false);
			}
		}
	}

	private boolean _isValid(
		String destinationURL, String sourceURL, String userAgent) {

		if ((destinationURL.length() > _MAX_LENGTH) ||
			(sourceURL.length() > _MAX_LENGTH) ||
			!_userAgents.containsKey(userAgent)) {

			return false;
		}

		try {
			Pattern.compile(sourceURL);

			return true;
		}
		catch (PatternSyntaxException patternSyntaxException) {
			if (_log.isDebugEnabled()) {
				_log.debug(patternSyntaxException);
			}

			return false;
		}
	}

	private String _normalize(String patternString) {
		if (patternString.startsWith(StringPool.CARET)) {
			patternString = patternString.substring(1);
		}

		if (patternString.startsWith(StringPool.SLASH)) {
			patternString = patternString.substring(1);
		}

		return StringPool.CARET + patternString;
	}

	private static final int _MAX_LENGTH = 4000;

	private static final Log _log = LogFactoryUtil.getLog(
		RedirectEntryUpgradeProcess.class);

	private static final Map<String, Integer> _userAgents = HashMapBuilder.put(
		"all", RedirectEntryConstants.USER_AGENT_ALL
	).put(
		"bot", RedirectEntryConstants.USER_AGENT_BOT
	).put(
		"human", RedirectEntryConstants.USER_AGENT_HUMAN
	).build();

	private final ConfigurationAdmin _configurationAdmin;
	private final GroupLocalService _groupLocalService;
	private final ResourceLocalService _resourceLocalService;
	private final UserLocalService _userLocalService;

}