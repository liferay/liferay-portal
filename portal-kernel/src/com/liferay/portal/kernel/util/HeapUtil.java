/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.util;

import com.liferay.petra.process.CollectorOutputProcessor;
import com.liferay.petra.process.OutputProcessor;
import com.liferay.petra.process.ProcessUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;

/**
 * @author Shuyang Zhou
 */
public class HeapUtil {

	public static int getProcessId() {
		if (!_SUPPORTED) {
			throw new IllegalStateException(
				HeapUtil.class.getName() + " does not support the current JVM");
		}

		return _PROCESS_ID;
	}

	public static <O, E> Future<Map.Entry<O, E>> heapDump(
		boolean live, boolean binary, String file,
		OutputProcessor<O, E> outputProcessor) {

		return heapDump(_PROCESS_ID, live, binary, file, outputProcessor);
	}

	public static <O, E> Future<Map.Entry<O, E>> heapDump(
		int processId, boolean live, boolean binary, String file,
		OutputProcessor<O, E> outputProcessor) {

		if (!_SUPPORTED) {
			throw new IllegalStateException(
				HeapUtil.class.getName() + " does not support the current JVM");
		}

		StringBundler sb = new StringBundler(5);

		sb.append("-dump:");

		if (live) {
			sb.append("live,");
		}

		if (binary) {
			sb.append("format=b,");
		}

		sb.append("file=");
		sb.append(file);

		List<String> arguments = new ArrayList<>();

		arguments.add("jmap");
		arguments.add(sb.toString());
		arguments.add(String.valueOf(processId));

		try {
			return ProcessUtil.execute(outputProcessor, arguments);
		}
		catch (Exception exception) {
			throw new RuntimeException(
				"Unable to perform heap dump", exception);
		}
	}

	public static boolean isSupported() {
		return _SUPPORTED;
	}

	private static void _checkJMap(int processId) throws Exception {
		Future<Map.Entry<byte[], byte[]>> future = ProcessUtil.execute(
			CollectorOutputProcessor.INSTANCE, "jmap", "-histo:live",
			String.valueOf(processId));

		Map.Entry<byte[], byte[]> entry = future.get();

		String stdOutString = new String(entry.getKey());

		if (!stdOutString.contains("#instances")) {
			throw new IllegalStateException(
				"JMap cannot connect to process ID " + processId);
		}

		byte[] stdErrBytes = entry.getValue();

		if (stdErrBytes.length != 0) {
			throw new IllegalStateException(
				"JMap returns with error: " + new String(stdErrBytes));
		}
	}

	private static void _checkJPS(int processId) throws Exception {
		Future<Map.Entry<byte[], byte[]>> future = ProcessUtil.execute(
			CollectorOutputProcessor.INSTANCE, "jps");

		Map.Entry<byte[], byte[]> entry = future.get();

		String stdOutString = new String(entry.getKey());

		if (!stdOutString.contains(String.valueOf(processId))) {
			throw new IllegalStateException(
				"JPS cannot detect expected process ID " + processId);
		}

		byte[] stdErrBytes = entry.getValue();

		if (stdErrBytes.length != 0) {
			throw new IllegalStateException(
				"JPS returns with error: " + new String(stdErrBytes));
		}
	}

	private static int _getProcessId() {
		ProcessHandle processHandle = ProcessHandle.current();

		return (int)processHandle.pid();
	}

	private static final int _PROCESS_ID;

	private static final boolean _SUPPORTED;

	private static final Log _log = LogFactoryUtil.getLog(HeapUtil.class);

	static {
		int processId = -1;
		boolean supported = false;

		if (JavaDetector.isOracle()) {
			try {
				processId = _getProcessId();

				_checkJPS(processId);
				_checkJMap(processId);

				supported = true;
			}
			catch (Exception exception) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						HeapUtil.class.getName() + " is disabled", exception);
				}
			}
		}
		else if (_log.isDebugEnabled()) {
			_log.debug(
				HeapUtil.class.getName() + " is only supported on Oracle JVMs");
		}

		_PROCESS_ID = processId;
		_SUPPORTED = supported;
	}

}