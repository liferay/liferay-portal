/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.internal.release.osgi.commands;

import com.liferay.gogo.shell.logging.TeeLoggingUtil;
import com.liferay.osgi.util.osgi.commands.OSGiCommands;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.module.util.BundleUtil;
import com.liferay.portal.kernel.service.ReleaseLocalService;
import com.liferay.portal.kernel.upgrade.ReleaseManager;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.upgrade.internal.executor.UpgradeExecutor;
import com.liferay.portal.upgrade.internal.graph.ReleaseGraphManager;
import com.liferay.portal.upgrade.internal.registry.UpgradeInfo;
import com.liferay.portal.upgrade.internal.release.UpgradeDescriber;
import com.liferay.portal.upgrade.internal.release.util.ReleaseManagerUtil;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.felix.service.command.Descriptor;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Miguel Pastor
 * @author Carlos Sierra Andrés
 */
@Component(
	property = {
		"osgi.command.function=check", "osgi.command.function=checkAll",
		"osgi.command.function=describe", "osgi.command.function=describeAll",
		"osgi.command.function=execute", "osgi.command.function=executeAll",
		"osgi.command.function=list", "osgi.command.scope=upgrade"
	},
	service = OSGiCommands.class
)
public class UpgradeOSGiCommands implements OSGiCommands {

	@Descriptor("List pending upgrades")
	public String check() {
		return _releaseManager.getStatusMessage(false);
	}

	@Descriptor("List pending upgrade processes and their upgrade steps")
	public String checkAll() {
		return _releaseManager.getStatusMessage(true);
	}

	@Descriptor("List pending upgrades as JSON for all or specific modules")
	public String describe(String... bundleSymbolicNames) {
		return JSONUtil.toString(
			_upgradeDescriber.describe(
				SetUtil.fromArray(bundleSymbolicNames), false));
	}

	@Descriptor(
		"List registered upgrade processes as JSON for all or specific modules"
	)
	public String describeAll(String... bundleSymbolicNames) {
		return JSONUtil.toString(
			_upgradeDescriber.describe(
				SetUtil.fromArray(bundleSymbolicNames), true));
	}

	@Descriptor("Execute upgrade for a specific module")
	public String execute(String bundleSymbolicName) {
		Set<String> bundleSymbolicNames =
			_upgradeExecutor.getBundleSymbolicNames();

		if (!bundleSymbolicNames.contains(bundleSymbolicName)) {
			return "No upgrade processes were registered for " +
				bundleSymbolicName;
		}

		List<UpgradeInfo> upgradeInfos;

		try {
			upgradeInfos = _upgradeExecutor.getUpgradeInfos(bundleSymbolicName);
		}
		catch (Throwable throwable) {
			if (_log.isDebugEnabled()) {
				_log.debug(throwable);
			}

			return ReleaseManagerUtil.getFailedModuleMessage(
				bundleSymbolicName);
		}

		TeeLoggingUtil.runWithTeeLogging(
			() -> {
				try {
					_upgradeExecutor.execute(
						BundleUtil.getBundle(
							_bundleContext, bundleSymbolicName),
						upgradeInfos);
				}
				catch (Throwable throwable) {
					_log.error(
						ReleaseManagerUtil.getFailedModuleMessage(
							bundleSymbolicName),
						throwable);
				}
			});

		return null;
	}

	@Descriptor("Execute upgrade for a specific module and final version")
	public String execute(String bundleSymbolicName, String toVersionString) {
		List<UpgradeInfo> upgradeInfos = null;

		try {
			upgradeInfos = _upgradeExecutor.getUpgradeInfos(bundleSymbolicName);
		}
		catch (Throwable throwable) {
			if (_log.isDebugEnabled()) {
				_log.debug(throwable);
			}

			return ReleaseManagerUtil.getFailedModuleMessage(
				bundleSymbolicName);
		}

		if (upgradeInfos == null) {
			return "No upgrade processes were registered for " +
				bundleSymbolicName;
		}

		ReleaseGraphManager releaseGraphManager = new ReleaseGraphManager(
			upgradeInfos);

		String schemaVersionString = ReleaseManagerUtil.getSchemaVersionString(
			_releaseLocalService.fetchRelease(bundleSymbolicName));

		List<UpgradeInfo> pathUpgradeInfos =
			releaseGraphManager.getUpgradeInfos(
				schemaVersionString, toVersionString);

		if (pathUpgradeInfos.isEmpty()) {
			return StringBundler.concat(
				"No upgrade path was found for ", bundleSymbolicName, " from ",
				schemaVersionString, " to ", toVersionString);
		}

		TeeLoggingUtil.runWithTeeLogging(
			() -> _upgradeExecutor.executeUpgradeInfos(
				BundleUtil.getBundle(_bundleContext, bundleSymbolicName),
				pathUpgradeInfos));

		return null;
	}

	@Descriptor("Execute all pending upgrades")
	public String executeAll() {
		Set<String> upgradeThrewExceptionBundleSymbolicNames = new HashSet<>();

		TeeLoggingUtil.runWithTeeLogging(
			() -> executeAll(upgradeThrewExceptionBundleSymbolicNames));

		if (upgradeThrewExceptionBundleSymbolicNames.isEmpty()) {
			return "All modules were successfully upgraded";
		}

		StringBundler sb = new StringBundler(
			(upgradeThrewExceptionBundleSymbolicNames.size() * 3) + 3);

		sb.append("The following modules had errors while upgrading:\n");

		for (String upgradeThrewExceptionBundleSymbolicName :
				upgradeThrewExceptionBundleSymbolicNames) {

			sb.append(StringPool.TAB);
			sb.append(upgradeThrewExceptionBundleSymbolicName);
			sb.append(StringPool.NEW_LINE);
		}

		sb.append("Use the command \"upgrade:list <module name>\" to get ");
		sb.append("more details about the status of a specific upgrade");

		return sb.toString();
	}

	@Descriptor("List registered upgrade processes for all modules")
	public String list() {
		Set<String> bundleSymbolicNames =
			_upgradeExecutor.getBundleSymbolicNames();

		StringBundler sb = new StringBundler(2 * bundleSymbolicNames.size());

		Set<String> failedBundleSymbolicNames =
			_upgradeExecutor.getFailedBundleSymbolicNames();

		for (String bundleSymbolicName : bundleSymbolicNames) {
			if (failedBundleSymbolicNames.contains(bundleSymbolicName)) {
				sb.append(
					ReleaseManagerUtil.getFailedModuleMessage(
						bundleSymbolicName));
			}
			else {
				sb.append(list(bundleSymbolicName));
			}

			sb.append(StringPool.NEW_LINE);
		}

		sb.setIndex(sb.index() - 1);

		return sb.toString();
	}

	@Descriptor("List registered upgrade processes for a specific module")
	public String list(String bundleSymbolicName) {
		List<UpgradeInfo> upgradeInfos = null;

		try {
			upgradeInfos = _upgradeExecutor.getUpgradeInfos(bundleSymbolicName);
		}
		catch (Throwable throwable) {
			if (_log.isDebugEnabled()) {
				_log.debug(throwable);
			}

			return ReleaseManagerUtil.getFailedModuleMessage(
				bundleSymbolicName);
		}

		if (upgradeInfos == null) {
			return "No upgrade processes were registered for " +
				bundleSymbolicName;
		}

		StringBundler sb = new StringBundler(5 + (3 * upgradeInfos.size()));

		sb.append("Registered upgrade processes for ");
		sb.append(bundleSymbolicName);
		sb.append(StringPool.SPACE);
		sb.append(
			ReleaseManagerUtil.getSchemaVersionString(
				_releaseLocalService.fetchRelease(bundleSymbolicName)));
		sb.append(StringPool.NEW_LINE);

		for (UpgradeInfo upgradeProcess : upgradeInfos) {
			sb.append(StringPool.TAB);
			sb.append(upgradeProcess);
			sb.append(StringPool.NEW_LINE);
		}

		sb.setIndex(sb.index() - 1);

		return sb.toString();
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_bundleContext = bundleContext;
	}

	protected void executeAll(
		Set<String> upgradeThrewExceptionBundleSymbolicNames) {

		while (true) {
			Set<String> bundleSymbolicNames = new HashSet<>(
				_upgradeExecutor.getBundleSymbolicNames());

			Set<String> failedBundleSymbolicNames =
				_upgradeExecutor.getFailedBundleSymbolicNames();

			bundleSymbolicNames.removeAll(failedBundleSymbolicNames);

			Set<String> upgradableBundleSymbolicNames =
				ReleaseManagerUtil.getUpgradableBundleSymbolicNames(
					bundleSymbolicNames, _releaseLocalService,
					_upgradeExecutor);

			upgradableBundleSymbolicNames.addAll(failedBundleSymbolicNames);
			upgradableBundleSymbolicNames.removeAll(
				upgradeThrewExceptionBundleSymbolicNames);

			if (upgradableBundleSymbolicNames.isEmpty()) {
				return;
			}

			for (String upgradableBundleSymbolicName :
					upgradableBundleSymbolicNames) {

				List<UpgradeInfo> upgradeInfos = null;

				try {
					upgradeInfos = _upgradeExecutor.getUpgradeInfos(
						upgradableBundleSymbolicName);
				}
				catch (Throwable throwable) {
					if (_log.isDebugEnabled()) {
						_log.debug(throwable);
					}

					upgradeThrewExceptionBundleSymbolicNames.add(
						upgradableBundleSymbolicName);

					continue;
				}

				try {
					_upgradeExecutor.execute(
						BundleUtil.getBundle(
							_bundleContext, upgradableBundleSymbolicName),
						upgradeInfos);
				}
				catch (Throwable throwable) {
					_log.error(
						ReleaseManagerUtil.getFailedModuleMessage(
							upgradableBundleSymbolicName),
						throwable);

					upgradeThrewExceptionBundleSymbolicNames.add(
						upgradableBundleSymbolicName);
				}
			}
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		UpgradeOSGiCommands.class);

	private BundleContext _bundleContext;

	@Reference
	private ReleaseLocalService _releaseLocalService;

	@Reference
	private ReleaseManager _releaseManager;

	@Reference
	private UpgradeDescriber _upgradeDescriber;

	@Reference
	private UpgradeExecutor _upgradeExecutor;

}