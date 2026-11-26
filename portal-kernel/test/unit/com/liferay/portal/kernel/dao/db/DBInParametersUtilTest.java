/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.dao.db;

import com.liferay.portal.kernel.util.ProxyUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class DBInParametersUtilTest {

	@Before
	public void setUp() {
		DBManagerUtil.setDBManager(
			(DBManager)ProxyUtil.newProxyInstance(
				DBManager.class.getClassLoader(),
				new Class<?>[] {DBManager.class},
				(proxy, method, args) -> {
					if (Objects.equals(
							method.getName(), "getDBInMaxParameters")) {

						return _dbInMaxParameters;
					}

					throw new UnsupportedOperationException();
				}));
	}

	@After
	public void tearDown() {
		DBManagerUtil.setDBManager(null);
	}

	@Test
	public void testForEachArray() {
		Integer[] values = {};

		List<Integer[]> batches = new ArrayList<>();

		DBInParametersUtil.forEach(values, batches::add);

		Assert.assertEquals(batches.toString(), 0, batches.size());

		values = new Integer[] {1, 2, 3};

		batches.clear();

		DBInParametersUtil.forEach(values, batches::add);

		Assert.assertSame(values, batches.get(0));

		Assert.assertEquals(batches.toString(), 1, batches.size());

		batches.clear();

		DBInParametersUtil.forEach(
			new Integer[] {1, 2, 3, 4, 5, 6}, batches::add);

		Assert.assertArrayEquals(
			new Integer[][] {{1, 2, 3}, {4, 5, 6}},
			batches.toArray(new Integer[0][]));

		batches.clear();

		DBInParametersUtil.forEach(
			new Integer[] {1, 2, 3, 4, 5, 6, 7}, batches::add);

		Assert.assertArrayEquals(
			new Integer[][] {{1, 2, 3}, {4, 5, 6}, {7}},
			batches.toArray(new Integer[0][]));
	}

	@Test
	public void testForEachCollection() {
		List<Integer> values = Collections.emptyList();

		List<Collection<Integer>> batches = new ArrayList<>();

		DBInParametersUtil.forEach(values, batches::add);

		Assert.assertEquals(batches.toString(), 0, batches.size());

		values = Arrays.asList(1, 2, 3);

		batches.clear();

		DBInParametersUtil.forEach(values, batches::add);

		Assert.assertSame(values, batches.get(0));

		Assert.assertEquals(batches.toString(), 1, batches.size());

		batches.clear();

		DBInParametersUtil.forEach(
			Arrays.asList(1, 2, 3, 4, 5, 6), batches::add);

		Assert.assertEquals(
			Arrays.asList(Arrays.asList(1, 2, 3), Arrays.asList(4, 5, 6)),
			batches);

		batches.clear();

		DBInParametersUtil.forEach(
			Arrays.asList(1, 2, 3, 4, 5, 6, 7), batches::add);

		Assert.assertEquals(
			Arrays.asList(
				Arrays.asList(1, 2, 3), Arrays.asList(4, 5, 6),
				Arrays.asList(7)),
			batches);
	}

	@Test
	public void testForEachCollectionWithBatchSize() {
		List<Collection<Integer>> batches = new ArrayList<>();

		Collection<Integer> values = new LinkedHashSet<>(Arrays.asList(5, 1));

		DBInParametersUtil.forEach(values, 2, batches::add);

		Assert.assertSame(values, batches.get(0));

		Assert.assertEquals(batches.toString(), 1, batches.size());

		batches.clear();

		DBInParametersUtil.forEach(
			new LinkedHashSet<>(Arrays.asList(5, 1, 4, 2, 3)), 2, batches::add);

		Assert.assertEquals(
			Arrays.asList(
				Arrays.asList(5, 1), Arrays.asList(4, 2), Arrays.asList(3)),
			batches);

		values = new LinkedHashSet<>(Arrays.asList(5, 1, 4, 2, 3));

		batches.clear();

		DBInParametersUtil.forEach(values, 0, batches::add);

		Assert.assertSame(values, batches.get(0));

		Assert.assertEquals(batches.toString(), 1, batches.size());

		batches.clear();

		DBInParametersUtil.forEach(values, -1, batches::add);

		Assert.assertSame(values, batches.get(0));

		Assert.assertEquals(batches.toString(), 1, batches.size());
	}

	@Test
	public void testForEachNonpositiveDBInMaxParameters() {
		_testForEachNonpositiveDBInMaxParameters(0);
		_testForEachNonpositiveDBInMaxParameters(-1);
	}

	@Test
	public void testForEachThrowsException() {
		Exception exception1 = new Exception();

		List<Collection<Integer>> batches = new ArrayList<>();

		try {
			DBInParametersUtil.forEach(
				Arrays.asList(1, 2, 3, 4),
				batch -> {
					batches.add(batch);

					throw exception1;
				});

			Assert.fail();
		}
		catch (Exception exception2) {
			Assert.assertSame(exception1, exception2);
		}

		Assert.assertEquals(
			Collections.singletonList(Arrays.asList(1, 2, 3)), batches);
	}

	private void _testForEachNonpositiveDBInMaxParameters(
		int dbInMaxParameters) {

		_dbInMaxParameters = dbInMaxParameters;

		Integer[] values = {1, 2, 3, 4, 5, 6, 7};

		List<Integer[]> batches = new ArrayList<>();

		DBInParametersUtil.forEach(values, batches::add);

		Assert.assertSame(values, batches.get(0));

		Assert.assertEquals(batches.toString(), 1, batches.size());
	}

	private int _dbInMaxParameters = 3;

}