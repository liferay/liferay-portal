/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.jenkins.results.parser.testray;

import com.liferay.jenkins.results.parser.DownstreamBuildReport;
import com.liferay.jenkins.results.parser.JenkinsResultsParserUtil;
import com.liferay.jenkins.results.parser.RandomTestUtil;
import com.liferay.jenkins.results.parser.TestClassReport;
import com.liferay.jenkins.results.parser.TestReport;
import com.liferay.jenkins.results.parser.TestReportFactory;
import com.liferay.jenkins.results.parser.TopLevelBuildReport;
import com.liferay.jenkins.results.parser.test.clazz.JUnitTestClass;
import com.liferay.jenkins.results.parser.test.clazz.group.AxisTestClassGroup;

import java.io.File;

import java.util.Arrays;
import java.util.Collections;

import org.json.JSONObject;

import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Kenji Heigel
 */
public class JUnitBatchBuildTestrayCaseResultTest
	extends com.liferay.jenkins.results.parser.Test {

	@Test
	public void testGetErrors() {
		String errorDetails = RandomTestUtil.randomString();
		String testName1 = RandomTestUtil.randomString();
		String testName2 = RandomTestUtil.randomString();

		_testGetErrors(
			JenkinsResultsParserUtil.combine(
				"1 Skipped test\n    ", testName1, "\n\n", testName2, ": ",
				errorDetails),
			_getTestClassReport(_getTestReport(null, "SKIPPED", testName1)),
			_getTestClassReport(
				_getTestReport(errorDetails, "FAILED", testName2)));

		String testName3 = RandomTestUtil.randomString();

		_testGetErrors(
			JenkinsResultsParserUtil.combine(
				"2 Skipped tests\n    ", testName1, "\n    ", testName2, "\n\n",
				testName3, ": ", errorDetails),
			_getTestClassReport(
				_getTestReport(null, "SKIPPED", testName1),
				_getTestReport(null, "SKIPPED", testName2)),
			_getTestClassReport(
				_getTestReport(errorDetails, "FAILED", testName3)));

		_testGetErrors(
			null,
			_getTestClassReport(
				_getTestReport(null, "PASSED", testName1),
				_getTestReport(null, "SKIPPED", testName2)));

		_testGetErrors(
			null,
			_getTestClassReport(_getTestReport(null, "SKIPPED", testName1)));
		_testGetErrors(
			null,
			_getTestClassReport(
				_getTestReport(null, "SKIPPED", testName1),
				_getTestReport(null, "SKIPPED", testName2)));
	}

	@Test
	public void testGetStatus() {
		_testGetStatus(TestrayCaseResult.Status.FAILED, "FAILED");
		_testGetStatus(
			TestrayCaseResult.Status.INCOMPLETE, "FAILED", "SKIPPED");
		_testGetStatus(TestrayCaseResult.Status.PASSED, "PASSED");
		_testGetStatus(TestrayCaseResult.Status.UNTESTED, "PASSED", "SKIPPED");
		_testGetStatus(TestrayCaseResult.Status.UNTESTED, "SKIPPED");
	}

	@Test
	public void testInitBuildReport() {
		String axisName = RandomTestUtil.randomString();
		String testClassName = RandomTestUtil.randomString();

		DownstreamBuildReport downstreamBuildReport = _getDownstreamBuildReport(
			axisName, "com." + testClassName);

		TopLevelBuildReport topLevelBuildReport = _getTopLevelBuildReport(
			axisName, downstreamBuildReport);

		JUnitBatchBuildTestrayCaseResult jUnitBatchBuildTestrayCaseResult =
			_getJUnitBatchBuildTestrayCaseResult(
				axisName, testClassName, topLevelBuildReport);

		testEquals(
			downstreamBuildReport,
			jUnitBatchBuildTestrayCaseResult.getDownstreamBuildReport());

		Mockito.verify(
			topLevelBuildReport, Mockito.never()
		).getDownstreamBuildReports();
	}

	@Test
	public void testInitBuildReportFallback() {
		String axisName = RandomTestUtil.randomString();
		String testClassName = RandomTestUtil.randomString();

		DownstreamBuildReport downstreamBuildReport1 =
			_getDownstreamBuildReport(axisName, RandomTestUtil.randomString());
		DownstreamBuildReport downstreamBuildReport2 =
			_getDownstreamBuildReport(axisName, "com." + testClassName);

		TopLevelBuildReport topLevelBuildReport = _getTopLevelBuildReport(
			axisName, downstreamBuildReport1);

		Mockito.doReturn(
			Arrays.asList(
				_getDownstreamBuildReport(
					RandomTestUtil.randomString(), "com." + testClassName),
				downstreamBuildReport1, downstreamBuildReport2)
		).when(
			topLevelBuildReport
		).getDownstreamBuildReports();

		JUnitBatchBuildTestrayCaseResult jUnitBatchBuildTestrayCaseResult =
			_getJUnitBatchBuildTestrayCaseResult(
				axisName, testClassName, topLevelBuildReport);

		testEquals(
			downstreamBuildReport2,
			jUnitBatchBuildTestrayCaseResult.getDownstreamBuildReport());
	}

	private DownstreamBuildReport _getDownstreamBuildReport(
		String axisName, String testClassName) {

		DownstreamBuildReport downstreamBuildReport = Mockito.mock(
			DownstreamBuildReport.class);

		Mockito.doReturn(
			axisName
		).when(
			downstreamBuildReport
		).getAxisName();

		Mockito.doReturn(
			Collections.singletonList(Mockito.mock(TestClassReport.class))
		).when(
			downstreamBuildReport
		).getTestClassReports(
			testClassName
		);

		return downstreamBuildReport;
	}

	private JUnitBatchBuildTestrayCaseResult
		_getJUnitBatchBuildTestrayCaseResult(
			String axisName, String testClassName,
			TopLevelBuildReport topLevelBuildReport) {

		mockEnvironment(Collections.singletonMap("WORKSPACE", "/x"));

		AxisTestClassGroup axisTestClassGroup = Mockito.mock(
			AxisTestClassGroup.class);

		Mockito.doReturn(
			axisName
		).when(
			axisTestClassGroup
		).getAxisName();

		JUnitTestClass jUnitTestClass = Mockito.mock(JUnitTestClass.class);

		Mockito.doReturn(
			new File("/x/com/" + testClassName + ".java")
		).when(
			jUnitTestClass
		).getTestClassFile();

		return new JUnitBatchBuildTestrayCaseResult(
			axisTestClassGroup, jUnitTestClass,
			Mockito.mock(TestrayBuild.class), topLevelBuildReport);
	}

	private JUnitBatchBuildTestrayCaseResult
		_getJUnitBatchBuildTestrayCaseResult(
			TestClassReport... testClassReports) {

		DownstreamBuildReport downstreamBuildReport = Mockito.mock(
			DownstreamBuildReport.class);

		String testClassName = RandomTestUtil.randomString();

		Mockito.doReturn(
			Arrays.asList(testClassReports)
		).when(
			downstreamBuildReport
		).getTestClassReports(
			"com." + testClassName
		);

		String axisName = RandomTestUtil.randomString();

		return _getJUnitBatchBuildTestrayCaseResult(
			axisName, testClassName,
			_getTopLevelBuildReport(axisName, downstreamBuildReport));
	}

	private TestClassReport _getTestClassReport(TestReport... testReports) {
		TestClassReport testClassReport = TestReportFactory.newTestClassReport(
			null, RandomTestUtil.randomString());

		for (TestReport testReport : testReports) {
			testClassReport.addTestReport(testReport);
		}

		return testClassReport;
	}

	private TestReport _getTestReport(
		String errorDetails, String status, String testName) {

		DownstreamBuildReport downstreamBuildReport = Mockito.mock(
			DownstreamBuildReport.class);

		Mockito.doReturn(
			RandomTestUtil.randomString()
		).when(
			downstreamBuildReport
		).getBatchName();

		return TestReportFactory.newTestReport(
			downstreamBuildReport,
			new JSONObject(
			).put(
				"errorDetails", errorDetails
			).put(
				"name", testName
			).put(
				"status", status
			));
	}

	private TopLevelBuildReport _getTopLevelBuildReport(
		String axisName, DownstreamBuildReport downstreamBuildReport) {

		TopLevelBuildReport topLevelBuildReport = Mockito.mock(
			TopLevelBuildReport.class);

		Mockito.doReturn(
			downstreamBuildReport
		).when(
			topLevelBuildReport
		).getDownstreamBuildReport(
			axisName
		);

		return topLevelBuildReport;
	}

	private void _testGetErrors(
		String errors, TestClassReport... testClassReports) {

		JUnitBatchBuildTestrayCaseResult jUnitBatchBuildTestrayCaseResult =
			_getJUnitBatchBuildTestrayCaseResult(testClassReports);

		testEquals(errors, jUnitBatchBuildTestrayCaseResult.getErrors());
	}

	private void _testGetStatus(
		TestrayCaseResult.Status status, String... testReportStatuses) {

		TestClassReport[] testClassReports =
			new TestClassReport[testReportStatuses.length];

		for (int i = 0; i < testReportStatuses.length; i++) {
			testClassReports[i] = _getTestClassReport(
				_getTestReport(
					null, testReportStatuses[i],
					RandomTestUtil.randomString()));
		}

		JUnitBatchBuildTestrayCaseResult jUnitBatchBuildTestrayCaseResult =
			_getJUnitBatchBuildTestrayCaseResult(testClassReports);

		testEquals(status, jUnitBatchBuildTestrayCaseResult.getStatus());
	}

}