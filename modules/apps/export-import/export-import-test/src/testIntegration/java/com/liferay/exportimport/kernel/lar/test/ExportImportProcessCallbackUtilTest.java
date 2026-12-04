/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.kernel.lar.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.kernel.lar.ExportImportProcessCallbackUtil;
import com.liferay.exportimport.kernel.lifecycle.ExportImportLifecycleManagerUtil;
import com.liferay.exportimport.kernel.lifecycle.constants.ExportImportLifecycleConstants;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Daniel Kocsis
 */
@RunWith(Arquillian.class)
public class ExportImportProcessCallbackUtilTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testRegisterCallback() {
		_testRegisterCallbackInNestedProcess();
		_testRegisterCallbackInProcess();
		_testRegisterCallbackInSelfNestedProcess();
		_testRegisterCallbackOutsideProcess();
		_testRegisterCallbacksInProcess();
	}

	private void _startProcess(String processId) {
		ExportImportLifecycleManagerUtil.fireExportImportLifecycleEvent(
			ExportImportLifecycleConstants.
				EVENT_PUBLICATION_LAYOUT_LOCAL_STARTED,
			ExportImportLifecycleConstants.
				PROCESS_FLAG_LAYOUT_STAGING_IN_PROCESS,
			processId);
	}

	private void _stopProcess(String processId) {
		ExportImportLifecycleManagerUtil.fireExportImportLifecycleEvent(
			ExportImportLifecycleConstants.
				EVENT_PUBLICATION_LAYOUT_LOCAL_SUCCEEDED,
			ExportImportLifecycleConstants.
				PROCESS_FLAG_LAYOUT_STAGING_IN_PROCESS,
			processId);
	}

	private void _testRegisterCallbackInNestedProcess() {
		String processId = RandomTestUtil.randomString();

		_startProcess(processId);

		AtomicInteger count = new AtomicInteger();

		ExportImportProcessCallbackUtil.registerCallback(
			processId, count::incrementAndGet);

		String nestedProcessId = RandomTestUtil.randomString();

		_startProcess(nestedProcessId);

		AtomicInteger nestedCount = new AtomicInteger();

		ExportImportProcessCallbackUtil.registerCallback(
			nestedProcessId, nestedCount::incrementAndGet);

		Assert.assertEquals(0, nestedCount.get());

		_stopProcess(nestedProcessId);

		Assert.assertEquals(0, count.get());
		Assert.assertEquals(1, nestedCount.get());

		_stopProcess(processId);

		Assert.assertEquals(1, count.get());
		Assert.assertEquals(1, nestedCount.get());
	}

	private void _testRegisterCallbackInProcess() {
		String processId = RandomTestUtil.randomString();

		_startProcess(processId);

		AtomicInteger count = new AtomicInteger();

		ExportImportProcessCallbackUtil.registerCallback(
			processId, count::incrementAndGet);

		Assert.assertEquals(0, count.get());

		_stopProcess(processId);

		Assert.assertEquals(1, count.get());
	}

	private void _testRegisterCallbackInSelfNestedProcess() {
		String processId = RandomTestUtil.randomString();

		_startProcess(processId);

		AtomicInteger count = new AtomicInteger();

		ExportImportProcessCallbackUtil.registerCallback(
			processId, count::incrementAndGet);

		_startProcess(processId);

		AtomicInteger nestedCount = new AtomicInteger();

		ExportImportProcessCallbackUtil.registerCallback(
			processId, nestedCount::incrementAndGet);

		Assert.assertEquals(0, nestedCount.get());

		_stopProcess(processId);

		Assert.assertEquals(0, count.get());
		Assert.assertEquals(1, nestedCount.get());

		_stopProcess(processId);

		Assert.assertEquals(1, count.get());
		Assert.assertEquals(1, nestedCount.get());
	}

	private void _testRegisterCallbackOutsideProcess() {
		AtomicInteger count = new AtomicInteger();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				ExportImportProcessCallbackUtil.class.getName(),
				LoggerTestUtil.WARN)) {

			String processId = RandomTestUtil.randomString();

			ExportImportProcessCallbackUtil.registerCallback(
				processId, count::incrementAndGet);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Calling export import process callback immediately, because " +
					"there is no active process with ID " + processId,
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		Assert.assertEquals(1, count.get());
	}

	private void _testRegisterCallbacksInProcess() {
		String processId = RandomTestUtil.randomString();

		_startProcess(processId);

		AtomicInteger count1 = new AtomicInteger();

		ExportImportProcessCallbackUtil.registerCallback(
			processId, count1::incrementAndGet);

		AtomicInteger count2 = new AtomicInteger();

		ExportImportProcessCallbackUtil.registerCallback(
			processId, count2::incrementAndGet);

		Assert.assertEquals(0, count1.get());
		Assert.assertEquals(0, count2.get());

		_stopProcess(processId);

		Assert.assertEquals(1, count1.get());
		Assert.assertEquals(1, count2.get());
	}

}