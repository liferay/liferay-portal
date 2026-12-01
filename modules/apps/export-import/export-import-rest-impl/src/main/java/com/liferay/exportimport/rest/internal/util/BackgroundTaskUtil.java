/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.rest.internal.util;

import com.liferay.exportimport.kernel.background.task.BackgroundTaskExecutorNames;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalServiceUtil;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskStatus;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskStatusRegistryUtil;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.dao.orm.DynamicQuery;
import com.liferay.portal.kernel.dao.orm.OrderFactoryUtil;
import com.liferay.portal.kernel.exception.NoSuchBackgroundTaskException;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.search.Sort;
import com.liferay.portal.kernel.service.PortletLocalServiceUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import jakarta.ws.rs.BadRequestException;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * @author Daniel Raposo
 */
public class BackgroundTaskUtil {

	public static void addOrders(DynamicQuery dynamicQuery, Sort[] sorts) {
		if (sorts == null) {
			dynamicQuery.addOrder(OrderFactoryUtil.desc("createDate"));

			return;
		}

		for (Sort sort : sorts) {
			String fieldName = sort.getFieldName();

			fieldName = StringUtil.removeSubstring(fieldName, "_sortable");

			if (fieldName.equals("creator")) {
				fieldName = "userName";
			}
			else if (fieldName.equals("dateCompleted")) {
				fieldName = "completionDate";
			}
			else if (fieldName.equals("dateCreated")) {
				fieldName = "createDate";
			}
			else if (fieldName.equals("dateModified")) {
				fieldName = "modifiedDate";
			}
			else if (fieldName.equals("id")) {
				fieldName = "backgroundTaskId";
			}
			else if (!fieldName.equals("name") && !fieldName.equals("status")) {
				throw new BadRequestException(
					"Unable to sort by \"" + sort.getFieldName() + "\"");
			}

			if (sort.isReverse()) {
				dynamicQuery.addOrder(OrderFactoryUtil.desc(fieldName));
			}
			else {
				dynamicQuery.addOrder(OrderFactoryUtil.asc(fieldName));
			}
		}
	}

	public static void checkTaskExecutorClassName(
			BackgroundTask backgroundTask, String... taskExecutorClassNames)
		throws NoSuchBackgroundTaskException {

		if (!ArrayUtil.contains(
				taskExecutorClassNames,
				backgroundTask.getTaskExecutorClassName())) {

			throw new NoSuchBackgroundTaskException();
		}
	}

	public static List<BackgroundTask> filterAndSortByName(
		List<BackgroundTask> backgroundTasks, String search, Sort[] sorts) {

		Map<BackgroundTask, String> names = new HashMap<>();

		if (Validator.isNotNull(search)) {
			backgroundTasks = ListUtil.filter(
				backgroundTasks,
				backgroundTask -> StringUtil.containsIgnoreCase(
					names.computeIfAbsent(
						backgroundTask, BackgroundTaskUtil::getName),
					search));
		}

		if (ArrayUtil.isEmpty(sorts) ||
			!Objects.equals(sorts[0].getFieldName(), "name")) {

			return backgroundTasks;
		}

		Comparator<BackgroundTask> comparator = Comparator.comparing(
			backgroundTask -> names.computeIfAbsent(
				backgroundTask, BackgroundTaskUtil::getName),
			String.CASE_INSENSITIVE_ORDER);

		if (sorts[0].isReverse()) {
			comparator = comparator.reversed();
		}

		return ListUtil.sort(backgroundTasks, comparator);
	}

	public static String getErrorMessage(
		BackgroundTask backgroundTask, Locale locale) {

		if (backgroundTask.getStatus() !=
				BackgroundTaskConstants.STATUS_FAILED) {

			return null;
		}

		String defaultErrorMessage = LanguageUtil.get(
			locale, "an-unexpected-error-occurred");

		JSONObject jsonObject = JSONFactoryUtil.safeCreateJSONObject(
			backgroundTask.getStatusMessage(), true);

		if (jsonObject == null) {
			return defaultErrorMessage;
		}

		return jsonObject.getString("message", defaultErrorMessage);
	}

	public static String getName(BackgroundTask backgroundTask) {
		String name = backgroundTask.getName();

		String taskExecutorClassName =
			backgroundTask.getTaskExecutorClassName();

		if (!StringUtil.equals(
				taskExecutorClassName,
				BackgroundTaskExecutorNames.
					PORTLET_EXPORT_BACKGROUND_TASK_EXECUTOR) &&
			!StringUtil.equals(
				taskExecutorClassName,
				BackgroundTaskExecutorNames.
					PORTLET_IMPORT_BACKGROUND_TASK_EXECUTOR) &&
			!StringUtil.equals(
				taskExecutorClassName,
				BackgroundTaskExecutorNames.
					PORTLET_REMOTE_STAGING_BACKGROUND_TASK_EXECUTOR) &&
			!StringUtil.equals(
				taskExecutorClassName,
				BackgroundTaskExecutorNames.
					PORTLET_STAGING_BACKGROUND_TASK_EXECUTOR)) {

			return name;
		}

		ExportImportConfiguration exportImportConfiguration =
			ExportImportConfigurationLocalServiceUtil.
				fetchExportImportConfiguration(
					MapUtil.getLong(
						backgroundTask.getTaskContextMap(),
						"exportImportConfigurationId"));

		if (exportImportConfiguration != null) {
			String configurationName = MapUtil.getString(
				exportImportConfiguration.getSettingsMap(), "name");

			if (!Validator.isBlank(configurationName)) {
				return configurationName;
			}
		}

		Portlet portlet = PortletLocalServiceUtil.getPortletById(name);

		if (portlet == null) {
			return name;
		}

		return portlet.getDisplayName();
	}

	public static Integer getPercentage(long backgroundTaskId) {
		BackgroundTaskStatus backgroundTaskStatus =
			BackgroundTaskStatusRegistryUtil.getBackgroundTaskStatus(
				backgroundTaskId);

		if (backgroundTaskStatus == null) {
			return null;
		}

		int phaseIndex = GetterUtil.getInteger(
			backgroundTaskStatus.getAttribute("phaseIndex"));
		int phasesTotal = GetterUtil.getInteger(
			backgroundTaskStatus.getAttribute("phasesTotal"), 1);

		return Math.min(
			100,
			((phaseIndex * 100) + _getPhasePercentage(backgroundTaskStatus)) /
				phasesTotal);
	}

	private static int _getPhasePercentage(
		BackgroundTaskStatus backgroundTaskStatus) {

		long allModelAdditionCountersTotal = GetterUtil.getLong(
			backgroundTaskStatus.getAttribute("allModelAdditionCountersTotal"));
		long allPortletAdditionCounter = GetterUtil.getLong(
			backgroundTaskStatus.getAttribute("allPortletAdditionCounter"));

		long allCounters =
			allModelAdditionCountersTotal + allPortletAdditionCounter;

		if (allCounters <= 0) {
			return 0;
		}

		long currentModelAdditionCountersTotal = GetterUtil.getLong(
			backgroundTaskStatus.getAttribute(
				"currentModelAdditionCountersTotal"));
		long currentPortletAdditionCounter = GetterUtil.getLong(
			backgroundTaskStatus.getAttribute("currentPortletAdditionCounter"));

		long currentAdditionCounters =
			currentModelAdditionCountersTotal + currentPortletAdditionCounter;

		return (int)(currentAdditionCounters * 100 / allCounters);
	}

}