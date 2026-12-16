/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.background.task.internal.lock.helper;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.backgroundtask.BackgroundTask;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskExecutor;
import com.liferay.portal.kernel.backgroundtask.BackgroundTaskExecutorRegistry;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.lock.Lock;
import com.liferay.portal.kernel.lock.LockManager;

/**
 * @author Daniel Kocsis
 */
public class BackgroundTaskLockHelper {

	public BackgroundTaskLockHelper(
		BackgroundTaskExecutorRegistry backgroundTaskExecutorRegistry,
		LockManager lockManager) {

		_backgroundTaskExecutorRegistry = backgroundTaskExecutorRegistry;
		_lockManager = lockManager;
	}

	public String getLockKey(BackgroundTask backgroundTask) {
		BackgroundTaskExecutor backgroundTaskExecutor =
			_backgroundTaskExecutorRegistry.getBackgroundTaskExecutor(
				backgroundTask.getTaskExecutorClassName());

		int isolationLevel = backgroundTaskExecutor.getIsolationLevel();

		if (isolationLevel == BackgroundTaskConstants.ISOLATION_LEVEL_CLASS) {
			return backgroundTask.getTaskExecutorClassName();
		}

		if (isolationLevel == BackgroundTaskConstants.ISOLATION_LEVEL_COMPANY) {
			return backgroundTask.getTaskExecutorClassName() +
				StringPool.POUND + backgroundTask.getCompanyId();
		}

		if (isolationLevel == BackgroundTaskConstants.ISOLATION_LEVEL_CUSTOM) {
			return backgroundTaskExecutor.generateLockKey(backgroundTask);
		}

		if (isolationLevel == BackgroundTaskConstants.ISOLATION_LEVEL_GROUP) {
			return backgroundTask.getTaskExecutorClassName() +
				StringPool.POUND + backgroundTask.getGroupId();
		}

		if (isolationLevel ==
				BackgroundTaskConstants.ISOLATION_LEVEL_TASK_NAME) {

			return backgroundTask.getTaskExecutorClassName() +
				StringPool.POUND + backgroundTask.getName();
		}

		return backgroundTask.getTaskExecutorClassName() + StringPool.POUND +
			isolationLevel;
	}

	public boolean isLockedBackgroundTask(BackgroundTask backgroundTask) {
		return _lockManager.isLocked(
			BackgroundTaskExecutor.class.getName(), getLockKey(backgroundTask));
	}

	public Lock lockBackgroundTask(BackgroundTask backgroundTask) {
		String owner =
			backgroundTask.getName() + StringPool.POUND +
				backgroundTask.getBackgroundTaskId();

		return _lockManager.lock(
			BackgroundTaskExecutor.class.getName(), getLockKey(backgroundTask),
			owner);
	}

	public void unlockBackgroundTask(BackgroundTask backgroundTask) {
		String owner =
			backgroundTask.getName() + StringPool.POUND +
				backgroundTask.getBackgroundTaskId();

		_lockManager.unlock(
			BackgroundTaskExecutor.class.getName(), getLockKey(backgroundTask),
			owner);
	}

	private final BackgroundTaskExecutorRegistry
		_backgroundTaskExecutorRegistry;
	private final LockManager _lockManager;

}