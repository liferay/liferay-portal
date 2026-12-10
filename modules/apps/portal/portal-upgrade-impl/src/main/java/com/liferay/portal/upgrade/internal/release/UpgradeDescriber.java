/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.internal.release;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.dao.db.DBType;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Release;
import com.liferay.portal.kernel.model.ReleaseConstants;
import com.liferay.portal.kernel.service.ReleaseLocalService;
import com.liferay.portal.kernel.upgrade.DummyUpgradeProcess;
import com.liferay.portal.kernel.upgrade.DummyUpgradeStep;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.kernel.util.ReleaseInfo;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.upgrade.internal.executor.UpgradeExecutor;
import com.liferay.portal.upgrade.internal.graph.ReleaseGraphManager;
import com.liferay.portal.upgrade.internal.registry.UpgradeInfo;
import com.liferay.portal.upgrade.internal.registry.UpgradeStepRegistry;
import com.liferay.portal.upgrade.internal.release.util.ReleaseManagerUtil;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Luis Ortiz
 */
@Component(service = UpgradeDescriber.class)
public class UpgradeDescriber {

	public JSONObject describe(Set<String> bundleSymbolicNames, boolean full) {
		JSONArray modulesJSONArray = JSONUtil.putAll();

		for (String bundleSymbolicName :
				new TreeSet<>(_upgradeExecutor.getBundleSymbolicNames())) {

			if (!bundleSymbolicNames.isEmpty() &&
				!bundleSymbolicNames.contains(bundleSymbolicName)) {

				continue;
			}

			try {
				modulesJSONArray.put(
					_getModuleJSONObject(bundleSymbolicName, full));
			}
			catch (Throwable throwable) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						"Unable to describe module " + bundleSymbolicName,
						throwable);
				}

				String error = throwable.getMessage();

				if (Validator.isNull(error)) {
					Class<?> clazz = throwable.getClass();

					error = clazz.getName();
				}

				modulesJSONArray.put(
					JSONUtil.put(
						"bundleSymbolicName", bundleSymbolicName
					).put(
						"error", error
					));
			}
		}

		Instant instant = Instant.now();

		JSONObject jsonObject = JSONUtil.put(
			"description",
			StringBundler.concat(
				"upgrade:describe output: for each module, the Release_ ",
				"version it starts from, the upgrade edges and steps that ",
				"would run, and its schema at the end. Rules: schema versions ",
				"are opaque strings, never compare or sort them. In pending ",
				"mode 'edges' is the plan in execution order; in full mode it ",
				"is every registered edge, a set and not a path. 'steps' is ",
				"ordered: 'position' is the execution order after pre and ",
				"post steps are flattened. 'customChange' means the step's ",
				"effect is unknown, not that it changes nothing; 'noop' means ",
				"it changes nothing. 'unclaimedReleases' is advisory. null ",
				"means not computed in this mode or not applicable; [] means ",
				"none. A module that cannot be described has only ",
				"'bundleSymbolicName' and 'error'. All SQL is Liferay's ",
				"generic SQL; 'types' maps its column types to each database.")
		).put(
			"formatVersion", 1
		).put(
			"gaps", _NULL
		).put(
			"modules", modulesJSONArray
		).put(
			"runtime",
			JSONUtil.put(
				"buildNumber", ReleaseInfo.getBuildNumber()
			).put(
				"kind", "portal"
			)
		).put(
			"timestamp",
			DateTimeFormatter.ISO_INSTANT.format(
				instant.truncatedTo(ChronoUnit.SECONDS))
		).put(
			"types", _NULL
		).put(
			"uniqueIndexDuplicates", _NULL
		);

		if (full) {
			return jsonObject.put(
				"database", _NULL
			).put(
				"mode", "full"
			).put(
				"releaseChanges", _NULL
			);
		}

		DB db = DBManagerUtil.getDB();

		DBType dbType = db.getDBType();

		return jsonObject.put(
			"database", JSONUtil.put("dbType", dbType.getName())
		).put(
			"mode", "pending"
		).put(
			"releaseChanges", JSONUtil.putAll()
		);
	}

	private String _getClassName(UpgradeStep upgradeStep) {
		Class<?> clazz = upgradeStep.getClass();

		if (!clazz.isAnonymousClass()) {
			return clazz.getName();
		}

		Method enclosingMethod = clazz.getEnclosingMethod();

		if ((enclosingMethod == null) ||
			!Modifier.isStatic(enclosingMethod.getModifiers())) {

			return clazz.getName();
		}

		Class<?> enclosingClass = clazz.getEnclosingClass();

		return StringBundler.concat(
			enclosingClass.getName(), StringPool.POUND,
			enclosingMethod.getName());
	}

	private JSONArray _getEdgesJSONArray(
		List<UpgradeInfo> upgradeInfos,
		String upgradeStepRegistratorClassName) {

		JSONArray jsonArray = JSONUtil.putAll();

		for (UpgradeInfo upgradeInfo : upgradeInfos) {
			Object origin = _NULL;

			if (upgradeInfo.isInitialization()) {
				origin = "initialization";
			}

			jsonArray.put(
				JSONUtil.put(
					"fromSchemaVersion",
					upgradeInfo.getFromSchemaVersionString()
				).put(
					"origin", origin
				).put(
					"registratorClassName", upgradeStepRegistratorClassName
				).put(
					"steps",
					_getStepsJSONArray(
						upgradeInfo.getSourceStackTraceElements(),
						upgradeInfo.getUpgradeSteps())
				).put(
					"toSchemaVersion", upgradeInfo.getToSchemaVersionString()
				));
		}

		return jsonArray;
	}

	private JSONObject _getModuleJSONObject(
		String bundleSymbolicName, boolean full) {

		UpgradeStepRegistry upgradeStepRegistry =
			_upgradeExecutor.getUpgradeStepRegistry(bundleSymbolicName);

		List<UpgradeInfo> upgradeInfos = upgradeStepRegistry.getUpgradeInfos();

		ReleaseGraphManager releaseGraphManager = new ReleaseGraphManager(
			upgradeInfos);

		JSONArray releaseCreationStepsJSONArray = _getStepsJSONArray(
			upgradeStepRegistry.getReleaseCreationSourceStackTraceElements(),
			upgradeStepRegistry.getReleaseCreationUpgradeSteps());

		Object schemaVersion = _NULL;
		Object state = _NULL;
		Object targetSchemaVersion = _NULL;
		Object updateIndexes = _NULL;

		if (full) {
			List<String> endVertices = releaseGraphManager.getEndVertices();

			if (endVertices.size() == 1) {
				targetSchemaVersion = endVertices.get(0);
			}
		}
		else {
			Release release = _releaseLocalService.fetchRelease(
				bundleSymbolicName);

			if (release != null) {
				releaseCreationStepsJSONArray = JSONUtil.putAll();

				if (Validator.isNotNull(release.getSchemaVersion())) {
					schemaVersion = release.getSchemaVersion();
				}

				state = _getStateLabel(release.getState());
			}

			upgradeInfos = releaseGraphManager.getUpgradeInfos(
				ReleaseManagerUtil.getSchemaVersionString(release));

			targetSchemaVersion = schemaVersion;

			if (!upgradeInfos.isEmpty()) {
				UpgradeInfo upgradeInfo = upgradeInfos.getLast();

				targetSchemaVersion = upgradeInfo.getToSchemaVersionString();
			}

			updateIndexes = _upgradeExecutor.isUpdateIndexesRequired(
				upgradeStepRegistry.getBundle(), upgradeInfos);
		}

		return JSONUtil.put(
			"buildNumber", _NULL
		).put(
			"buildNumberSteps", _NULL
		).put(
			"bundleSymbolicName", bundleSymbolicName
		).put(
			"edges",
			_getEdgesJSONArray(
				upgradeInfos,
				upgradeStepRegistry.getUpgradeStepRegistratorClassName())
		).put(
			"releaseCreationSteps", releaseCreationStepsJSONArray
		).put(
			"schema", _NULL
		).put(
			"schemaCreation", _NULL
		).put(
			"schemaVersion", schemaVersion
		).put(
			"state", state
		).put(
			"targetSchemaVersion", targetSchemaVersion
		).put(
			"updateIndexes", updateIndexes
		);
	}

	private JSONArray _getOperationsJSONArray(UpgradeStep upgradeStep) {
		Class<?> clazz = upgradeStep.getClass();

		if ((clazz == DummyUpgradeProcess.class) ||
			(clazz == DummyUpgradeStep.class)) {

			return JSONUtil.putAll(JSONUtil.put("type", "noop"));
		}

		return JSONUtil.putAll(JSONUtil.put("type", "customChange"));
	}

	private Object _getStateLabel(int state) {
		if (state == ReleaseConstants.STATE_GOOD) {
			return "good";
		}

		if (state == ReleaseConstants.STATE_IN_PROGRESS) {
			return "inProgress";
		}

		if (state == ReleaseConstants.STATE_UPGRADE_FAILURE) {
			return "upgradeFailure";
		}

		if (state == ReleaseConstants.STATE_VERIFY_FAILURE) {
			return "verifyFailure";
		}

		return _NULL;
	}

	private JSONArray _getStepsJSONArray(
		List<StackTraceElement> sourceStackTraceElements,
		List<UpgradeStep> upgradeSteps) {

		JSONArray jsonArray = JSONUtil.putAll();

		for (int index = 0; index < upgradeSteps.size(); index++) {
			UpgradeStep upgradeStep = upgradeSteps.get(index);

			JSONObject jsonObject = JSONUtil.put(
				"className", _getClassName(upgradeStep)
			).put(
				"operations", _getOperationsJSONArray(upgradeStep)
			).put(
				"position", index
			).put(
				"sourceClassName", _NULL
			).put(
				"sourceLineNumber", _NULL
			);

			StackTraceElement stackTraceElement = sourceStackTraceElements.get(
				index);

			if (stackTraceElement != null) {
				jsonObject.put(
					"sourceClassName", stackTraceElement.getClassName());

				if (stackTraceElement.getLineNumber() >= 0) {
					jsonObject.put(
						"sourceLineNumber", stackTraceElement.getLineNumber());
				}
			}

			jsonArray.put(jsonObject);
		}

		return jsonArray;
	}

	private static final Object _NULL = org.json.JSONObject.NULL;

	private static final Log _log = LogFactoryUtil.getLog(
		UpgradeDescriber.class);

	@Reference
	private ReleaseLocalService _releaseLocalService;

	@Reference
	private UpgradeExecutor _upgradeExecutor;

}