/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.diff.util;

import com.liferay.diff.DiffResult;
import com.liferay.petra.io.unsync.UnsyncStringReader;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.Reader;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Test;

/**
 * @author Bruno Farache
 */
public class DiffUtilTest {

	@ClassRule
	public static LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testEight() {
		Reader reader1 = new UnsyncStringReader("add\nbbb\nccc");
		Reader reader2 = new UnsyncStringReader("bbb\nccc\naee");

		List<DiffResult> expectedSource = new ArrayList<>();
		List<DiffResult> expectedTarget = new ArrayList<>();

		expectedSource.add(
			new DiffResult(0, DiffUtil.OPEN_DEL + "add" + DiffUtil.CLOSE_DEL));

		expectedTarget.add(new DiffResult(0, DiffUtil.CONTEXT_LINE));

		List<String> changedLines = new ArrayList<>();

		changedLines.add("bbb");
		changedLines.add("ccc");
		changedLines.add(DiffUtil.CONTEXT_LINE);

		expectedSource.add(new DiffResult(2, changedLines));

		changedLines = new ArrayList<>();

		changedLines.add("bbb");
		changedLines.add("ccc");
		changedLines.add(DiffUtil.OPEN_INS + "aee" + DiffUtil.CLOSE_INS);

		expectedTarget.add(new DiffResult(2, changedLines));

		List<DiffResult>[] actual = DiffUtil.diff(reader1, reader2);

		Assert.assertEquals(expectedSource, actual[0]);
		Assert.assertEquals(expectedTarget, actual[1]);
	}

	@Test
	public void testEleven() {
		Reader reader1 = new UnsyncStringReader("aaa\nbbb\nfff");
		Reader reader2 = new UnsyncStringReader("ccc\nada\nbeb");

		List<DiffResult> expectedSource = new ArrayList<>();
		List<DiffResult> expectedTarget = new ArrayList<>();

		expectedSource.add(new DiffResult(0, DiffUtil.CONTEXT_LINE));

		expectedTarget.add(
			new DiffResult(0, DiffUtil.OPEN_INS + "ccc" + DiffUtil.CLOSE_INS));

		expectedSource.add(
			new DiffResult(
				0,
				StringBundler.concat(
					"a", DiffUtil.OPEN_DEL, "a", DiffUtil.CLOSE_DEL, "a")));

		expectedTarget.add(
			new DiffResult(
				1,
				StringBundler.concat(
					"a", DiffUtil.OPEN_INS, "d", DiffUtil.CLOSE_INS, "a")));

		expectedSource.add(
			new DiffResult(
				1,
				StringBundler.concat(
					"b", DiffUtil.OPEN_DEL, "b", DiffUtil.CLOSE_DEL, "b")));

		expectedTarget.add(
			new DiffResult(
				2,
				StringBundler.concat(
					"b", DiffUtil.OPEN_INS, "e", DiffUtil.CLOSE_INS, "b")));

		expectedSource.add(
			new DiffResult(2, DiffUtil.OPEN_DEL + "fff" + DiffUtil.CLOSE_DEL));

		expectedTarget.add(new DiffResult(2, DiffUtil.CONTEXT_LINE));

		List<DiffResult>[] actual = DiffUtil.diff(reader1, reader2);

		Assert.assertEquals(expectedSource, actual[0]);
		Assert.assertEquals(expectedTarget, actual[1]);
	}

	@Test
	public void testFive() {
		Reader reader1 = new UnsyncStringReader("aaa\nbbb");
		Reader reader2 = new UnsyncStringReader("ccc\naaa");

		List<DiffResult> expectedSource = new ArrayList<>();
		List<DiffResult> expectedTarget = new ArrayList<>();

		expectedSource.add(new DiffResult(0, DiffUtil.CONTEXT_LINE));

		expectedTarget.add(
			new DiffResult(0, DiffUtil.OPEN_INS + "ccc" + DiffUtil.CLOSE_INS));

		List<String> changedLines = new ArrayList<>();

		changedLines.add("aaa");
		changedLines.add(DiffUtil.OPEN_DEL + "bbb" + DiffUtil.CLOSE_DEL);

		expectedSource.add(new DiffResult(1, changedLines));

		changedLines = new ArrayList<>();

		changedLines.add("aaa");
		changedLines.add(DiffUtil.CONTEXT_LINE);

		expectedTarget.add(new DiffResult(1, changedLines));

		List<DiffResult>[] actual = DiffUtil.diff(reader1, reader2);

		Assert.assertEquals(expectedSource, actual[0]);
		Assert.assertEquals(expectedTarget, actual[1]);
	}

	@Test
	public void testFour() {
		Reader reader1 = new UnsyncStringReader("rahab");
		Reader reader2 = new UnsyncStringReader("boaz");

		List<DiffResult> expectedSource = new ArrayList<>();
		List<DiffResult> expectedTarget = new ArrayList<>();

		expectedSource.add(new DiffResult(0, DiffUtil.CONTEXT_LINE));

		expectedTarget.add(
			new DiffResult(0, DiffUtil.OPEN_INS + "boaz" + DiffUtil.CLOSE_INS));

		expectedSource.add(
			new DiffResult(
				0, DiffUtil.OPEN_DEL + "rahab" + DiffUtil.CLOSE_DEL));

		expectedTarget.add(new DiffResult(0, DiffUtil.CONTEXT_LINE));

		List<DiffResult>[] actual = DiffUtil.diff(reader1, reader2);

		Assert.assertEquals(expectedSource, actual[0]);
		Assert.assertEquals(expectedTarget, actual[1]);
	}

	@Test
	public void testNine() {
		Reader reader1 = new UnsyncStringReader("abcd");
		Reader reader2 = new UnsyncStringReader("abcdee");

		List<DiffResult> expectedSource = new ArrayList<>();
		List<DiffResult> expectedTarget = new ArrayList<>();

		expectedSource.add(new DiffResult(0, "abcd"));

		expectedTarget.add(
			new DiffResult(
				0,
				StringBundler.concat(
					"abcd", DiffUtil.OPEN_INS, "ee", DiffUtil.CLOSE_INS)));

		List<DiffResult>[] actual = DiffUtil.diff(reader1, reader2);

		Assert.assertEquals(expectedSource, actual[0]);
		Assert.assertEquals(expectedTarget, actual[1]);
	}

	@Test
	public void testOne() {
		Reader reader1 = new UnsyncStringReader("liferay");
		Reader reader2 = new UnsyncStringReader("liferay");

		List<DiffResult> expectedSource = new ArrayList<>();
		List<DiffResult> expectedTarget = new ArrayList<>();

		List<DiffResult>[] actual = DiffUtil.diff(reader1, reader2);

		Assert.assertEquals(expectedSource, actual[0]);
		Assert.assertEquals(expectedTarget, actual[1]);
	}

	@Test
	public void testSeven() {
		Reader reader1 = new UnsyncStringReader("ccc\naaa\nbbe");
		Reader reader2 = new UnsyncStringReader("aaa\nbbb");

		List<DiffResult> expectedSource = new ArrayList<>();
		List<DiffResult> expectedTarget = new ArrayList<>();

		expectedSource.add(
			new DiffResult(0, DiffUtil.OPEN_DEL + "ccc" + DiffUtil.CLOSE_DEL));

		expectedTarget.add(new DiffResult(0, DiffUtil.CONTEXT_LINE));

		List<String> changedLines = new ArrayList<>();

		changedLines.add(
			StringBundler.concat(
				"bb", DiffUtil.OPEN_DEL, "e", DiffUtil.CLOSE_DEL));

		expectedSource.add(new DiffResult(2, changedLines));

		changedLines = new ArrayList<>();

		changedLines.add(
			StringBundler.concat(
				"bb", DiffUtil.OPEN_INS, "b", DiffUtil.CLOSE_INS));

		expectedTarget.add(new DiffResult(1, changedLines));

		List<DiffResult>[] actual = DiffUtil.diff(reader1, reader2);

		Assert.assertEquals(expectedSource, actual[0]);
		Assert.assertEquals(expectedTarget, actual[1]);
	}

	@Test
	public void testSix() {
		Reader reader1 = new UnsyncStringReader("ccc\naaa");
		Reader reader2 = new UnsyncStringReader("aaa\nbbb");

		List<DiffResult> expectedSource = new ArrayList<>();
		List<DiffResult> expectedTarget = new ArrayList<>();

		expectedSource.add(
			new DiffResult(0, DiffUtil.OPEN_DEL + "ccc" + DiffUtil.CLOSE_DEL));

		expectedTarget.add(new DiffResult(0, DiffUtil.CONTEXT_LINE));

		List<String> changedLines = new ArrayList<>();

		changedLines.add("aaa");
		changedLines.add(DiffUtil.CONTEXT_LINE);

		expectedSource.add(new DiffResult(1, changedLines));

		changedLines = new ArrayList<>();

		changedLines.add("aaa");
		changedLines.add(DiffUtil.OPEN_INS + "bbb" + DiffUtil.CLOSE_INS);

		expectedTarget.add(new DiffResult(1, changedLines));

		List<DiffResult>[] actual = DiffUtil.diff(reader1, reader2);

		Assert.assertEquals(expectedSource, actual[0]);
		Assert.assertEquals(expectedTarget, actual[1]);
	}

	@Test
	public void testTen() {
		Reader reader1 = new UnsyncStringReader("abcd");
		Reader reader2 = new UnsyncStringReader("abcdeee");

		List<DiffResult> expectedSource = new ArrayList<>();
		List<DiffResult> expectedTarget = new ArrayList<>();

		expectedSource.add(new DiffResult(0, DiffUtil.CONTEXT_LINE));

		expectedTarget.add(
			new DiffResult(
				0, DiffUtil.OPEN_INS + "abcdeee" + DiffUtil.CLOSE_INS));

		expectedSource.add(
			new DiffResult(0, DiffUtil.OPEN_DEL + "abcd" + DiffUtil.CLOSE_DEL));

		expectedTarget.add(new DiffResult(0, DiffUtil.CONTEXT_LINE));

		List<DiffResult>[] actual = DiffUtil.diff(reader1, reader2);

		Assert.assertEquals(expectedSource, actual[0]);
		Assert.assertEquals(expectedTarget, actual[1]);
	}

	@Test
	public void testThree() {
		Reader reader1 = new UnsyncStringReader("aaa");
		Reader reader2 = new UnsyncStringReader("bbb");

		List<DiffResult> expectedSource = new ArrayList<>();
		List<DiffResult> expectedTarget = new ArrayList<>();

		expectedSource.add(new DiffResult(0, DiffUtil.CONTEXT_LINE));

		expectedTarget.add(
			new DiffResult(0, DiffUtil.OPEN_INS + "bbb" + DiffUtil.CLOSE_INS));

		expectedSource.add(
			new DiffResult(0, DiffUtil.OPEN_DEL + "aaa" + DiffUtil.CLOSE_DEL));

		expectedTarget.add(new DiffResult(0, DiffUtil.CONTEXT_LINE));

		List<DiffResult>[] actual = DiffUtil.diff(reader1, reader2);

		Assert.assertEquals(expectedSource, actual[0]);
		Assert.assertEquals(expectedTarget, actual[1]);
	}

	@Test
	public void testTwelve() {
		Reader reader1 = new UnsyncStringReader("ada");
		Reader reader2 = new UnsyncStringReader("aaa\nccc");

		List<DiffResult> expectedSource = new ArrayList<>();
		List<DiffResult> expectedTarget = new ArrayList<>();

		expectedSource.add(
			new DiffResult(
				0,
				StringBundler.concat(
					"a", DiffUtil.OPEN_DEL, "d", DiffUtil.CLOSE_DEL, "a")));

		expectedTarget.add(
			new DiffResult(
				0,
				StringBundler.concat(
					"a", DiffUtil.OPEN_INS, "a", DiffUtil.CLOSE_INS, "a")));

		expectedSource.add(new DiffResult(1, DiffUtil.CONTEXT_LINE));

		expectedTarget.add(
			new DiffResult(1, DiffUtil.OPEN_INS + "ccc" + DiffUtil.CLOSE_INS));

		List<DiffResult>[] actual = DiffUtil.diff(reader1, reader2);

		Assert.assertEquals(expectedSource, actual[0]);
		Assert.assertEquals(expectedTarget, actual[1]);
	}

	@Test
	public void testTwo() {
		Reader reader1 = new UnsyncStringReader("liferay");
		Reader reader2 = new UnsyncStringReader("LifeRay");

		List<DiffResult> expectedSource = new ArrayList<>();
		List<DiffResult> expectedTarget = new ArrayList<>();

		List<String> changedLines = new ArrayList<>();

		changedLines.add(
			StringBundler.concat(
				DiffUtil.OPEN_DEL, "l", DiffUtil.CLOSE_DEL, "ife",
				DiffUtil.OPEN_DEL, "r", DiffUtil.CLOSE_DEL, "ay"));

		expectedSource.add(new DiffResult(0, changedLines));

		changedLines = new ArrayList<>();

		changedLines.add(
			StringBundler.concat(
				DiffUtil.OPEN_INS, "L", DiffUtil.CLOSE_INS, "ife",
				DiffUtil.OPEN_INS, "R", DiffUtil.CLOSE_INS, "ay"));

		expectedTarget.add(new DiffResult(0, changedLines));

		List<DiffResult>[] actual = DiffUtil.diff(reader1, reader2);

		Assert.assertEquals(expectedSource, actual[0]);
		Assert.assertEquals(expectedTarget, actual[1]);
	}

}