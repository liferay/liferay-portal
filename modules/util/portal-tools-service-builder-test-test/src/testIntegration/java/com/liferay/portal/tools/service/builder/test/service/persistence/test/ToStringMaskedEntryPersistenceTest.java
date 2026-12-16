/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.service.builder.test.service.persistence.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.dao.orm.DynamicQuery;
import com.liferay.portal.kernel.dao.orm.DynamicQueryFactoryUtil;
import com.liferay.portal.kernel.dao.orm.ProjectionFactoryUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.dao.orm.RestrictionsFactoryUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.util.OrderByComparatorFactoryUtil;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PersistenceTestRule;
import com.liferay.portal.test.rule.TransactionalTestRule;
import com.liferay.portal.tools.service.builder.test.exception.NoSuchToStringMaskedEntryException;
import com.liferay.portal.tools.service.builder.test.model.ToStringMaskedEntry;
import com.liferay.portal.tools.service.builder.test.service.persistence.ToStringMaskedEntryPersistence;
import com.liferay.portal.tools.service.builder.test.service.persistence.ToStringMaskedEntryUtil;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @generated
 */
@RunWith(Arquillian.class)
public class ToStringMaskedEntryPersistenceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(), PersistenceTestRule.INSTANCE,
			new TransactionalTestRule(
				Propagation.REQUIRED,
				"com.liferay.portal.tools.service.builder.test.service"));

	@Before
	public void setUp() {
		_persistence = ToStringMaskedEntryUtil.getPersistence();

		Class<?> clazz = _persistence.getClass();

		_dynamicQueryClassLoader = clazz.getClassLoader();
	}

	@After
	public void tearDown() throws Exception {
		Iterator<ToStringMaskedEntry> iterator =
			_toStringMaskedEntries.iterator();

		while (iterator.hasNext()) {
			_persistence.remove(iterator.next());

			iterator.remove();
		}
	}

	@Test
	public void testCreate() throws Exception {
		long pk = RandomTestUtil.nextLong();

		ToStringMaskedEntry toStringMaskedEntry = _persistence.create(pk);

		Assert.assertNotNull(toStringMaskedEntry);

		Assert.assertEquals(toStringMaskedEntry.getPrimaryKey(), pk);
	}

	@Test
	public void testRemove() throws Exception {
		ToStringMaskedEntry newToStringMaskedEntry = addToStringMaskedEntry();

		_persistence.remove(newToStringMaskedEntry);

		ToStringMaskedEntry existingToStringMaskedEntry =
			_persistence.fetchByPrimaryKey(
				newToStringMaskedEntry.getPrimaryKey());

		Assert.assertNull(existingToStringMaskedEntry);
	}

	@Test
	public void testUpdateNew() throws Exception {
		addToStringMaskedEntry();
	}

	@Test
	public void testUpdateExisting() throws Exception {
		ToStringMaskedEntry newToStringMaskedEntry = addToStringMaskedEntry();

		newToStringMaskedEntry.setToStringMaskedColumn(
			RandomTestUtil.randomString());

		newToStringMaskedEntry.setToStringUnmaskedColumn(
			RandomTestUtil.randomString());

		newToStringMaskedEntry = _persistence.update(newToStringMaskedEntry);

		_toStringMaskedEntries.add(newToStringMaskedEntry);

		ToStringMaskedEntry existingToStringMaskedEntry =
			_persistence.findByPrimaryKey(
				newToStringMaskedEntry.getPrimaryKey());

		Assert.assertEquals(
			existingToStringMaskedEntry.getToStringMaskedEntryId(),
			newToStringMaskedEntry.getToStringMaskedEntryId());
		Assert.assertEquals(
			existingToStringMaskedEntry.getToStringMaskedColumn(),
			newToStringMaskedEntry.getToStringMaskedColumn());
		Assert.assertEquals(
			existingToStringMaskedEntry.getToStringUnmaskedColumn(),
			newToStringMaskedEntry.getToStringUnmaskedColumn());
	}

	@Test
	public void testFindByPrimaryKeyExisting() throws Exception {
		ToStringMaskedEntry newToStringMaskedEntry = addToStringMaskedEntry();

		ToStringMaskedEntry existingToStringMaskedEntry =
			_persistence.findByPrimaryKey(
				newToStringMaskedEntry.getPrimaryKey());

		Assert.assertEquals(
			existingToStringMaskedEntry, newToStringMaskedEntry);
	}

	@Test(expected = NoSuchToStringMaskedEntryException.class)
	public void testFindByPrimaryKeyMissing() throws Exception {
		long pk = RandomTestUtil.nextLong();

		_persistence.findByPrimaryKey(pk);
	}

	@Test
	public void testFindAll() throws Exception {
		_persistence.findAll(
			QueryUtil.ALL_POS, QueryUtil.ALL_POS, getOrderByComparator());
	}

	protected OrderByComparator<ToStringMaskedEntry> getOrderByComparator() {
		return OrderByComparatorFactoryUtil.create(
			"ToStringMaskedEntry", "toStringMaskedEntryId", true,
			"toStringMaskedColumn", true, "toStringUnmaskedColumn", true);
	}

	@Test
	public void testFetchByPrimaryKeyExisting() throws Exception {
		ToStringMaskedEntry newToStringMaskedEntry = addToStringMaskedEntry();

		ToStringMaskedEntry existingToStringMaskedEntry =
			_persistence.fetchByPrimaryKey(
				newToStringMaskedEntry.getPrimaryKey());

		Assert.assertEquals(
			existingToStringMaskedEntry, newToStringMaskedEntry);
	}

	@Test
	public void testFetchByPrimaryKeyMissing() throws Exception {
		long pk = RandomTestUtil.nextLong();

		ToStringMaskedEntry missingToStringMaskedEntry =
			_persistence.fetchByPrimaryKey(pk);

		Assert.assertNull(missingToStringMaskedEntry);
	}

	@Test
	public void testFetchByPrimaryKeysWithMultiplePrimaryKeysWhereAllPrimaryKeysExist()
		throws Exception {

		ToStringMaskedEntry newToStringMaskedEntry1 = addToStringMaskedEntry();
		ToStringMaskedEntry newToStringMaskedEntry2 = addToStringMaskedEntry();

		Set<Serializable> primaryKeys = new HashSet<Serializable>();

		primaryKeys.add(newToStringMaskedEntry1.getPrimaryKey());
		primaryKeys.add(newToStringMaskedEntry2.getPrimaryKey());

		Map<Serializable, ToStringMaskedEntry> toStringMaskedEntries =
			_persistence.fetchByPrimaryKeys(primaryKeys);

		Assert.assertEquals(2, toStringMaskedEntries.size());
		Assert.assertEquals(
			newToStringMaskedEntry1,
			toStringMaskedEntries.get(newToStringMaskedEntry1.getPrimaryKey()));
		Assert.assertEquals(
			newToStringMaskedEntry2,
			toStringMaskedEntries.get(newToStringMaskedEntry2.getPrimaryKey()));
	}

	@Test
	public void testFetchByPrimaryKeysWithMultiplePrimaryKeysWhereNoPrimaryKeysExist()
		throws Exception {

		long pk1 = RandomTestUtil.nextLong();

		long pk2 = RandomTestUtil.nextLong();

		Set<Serializable> primaryKeys = new HashSet<Serializable>();

		primaryKeys.add(pk1);
		primaryKeys.add(pk2);

		Map<Serializable, ToStringMaskedEntry> toStringMaskedEntries =
			_persistence.fetchByPrimaryKeys(primaryKeys);

		Assert.assertTrue(toStringMaskedEntries.isEmpty());
	}

	@Test
	public void testFetchByPrimaryKeysWithMultiplePrimaryKeysWhereSomePrimaryKeysExist()
		throws Exception {

		ToStringMaskedEntry newToStringMaskedEntry = addToStringMaskedEntry();

		long pk = RandomTestUtil.nextLong();

		Set<Serializable> primaryKeys = new HashSet<Serializable>();

		primaryKeys.add(newToStringMaskedEntry.getPrimaryKey());
		primaryKeys.add(pk);

		Map<Serializable, ToStringMaskedEntry> toStringMaskedEntries =
			_persistence.fetchByPrimaryKeys(primaryKeys);

		Assert.assertEquals(1, toStringMaskedEntries.size());
		Assert.assertEquals(
			newToStringMaskedEntry,
			toStringMaskedEntries.get(newToStringMaskedEntry.getPrimaryKey()));
	}

	@Test
	public void testFetchByPrimaryKeysWithNoPrimaryKeys() throws Exception {
		Set<Serializable> primaryKeys = new HashSet<Serializable>();

		Map<Serializable, ToStringMaskedEntry> toStringMaskedEntries =
			_persistence.fetchByPrimaryKeys(primaryKeys);

		Assert.assertTrue(toStringMaskedEntries.isEmpty());
	}

	@Test
	public void testFetchByPrimaryKeysWithOnePrimaryKey() throws Exception {
		ToStringMaskedEntry newToStringMaskedEntry = addToStringMaskedEntry();

		Set<Serializable> primaryKeys = new HashSet<Serializable>();

		primaryKeys.add(newToStringMaskedEntry.getPrimaryKey());

		Map<Serializable, ToStringMaskedEntry> toStringMaskedEntries =
			_persistence.fetchByPrimaryKeys(primaryKeys);

		Assert.assertEquals(1, toStringMaskedEntries.size());
		Assert.assertEquals(
			newToStringMaskedEntry,
			toStringMaskedEntries.get(newToStringMaskedEntry.getPrimaryKey()));
	}

	@Test
	public void testDynamicQueryByPrimaryKeyExisting() throws Exception {
		ToStringMaskedEntry newToStringMaskedEntry = addToStringMaskedEntry();

		DynamicQuery dynamicQuery = DynamicQueryFactoryUtil.forClass(
			ToStringMaskedEntry.class, _dynamicQueryClassLoader);

		dynamicQuery.add(
			RestrictionsFactoryUtil.eq(
				"toStringMaskedEntryId",
				newToStringMaskedEntry.getToStringMaskedEntryId()));

		List<ToStringMaskedEntry> result = _persistence.findWithDynamicQuery(
			dynamicQuery);

		Assert.assertEquals(1, result.size());

		ToStringMaskedEntry existingToStringMaskedEntry = result.get(0);

		Assert.assertEquals(
			existingToStringMaskedEntry, newToStringMaskedEntry);
	}

	@Test
	public void testDynamicQueryByPrimaryKeyMissing() throws Exception {
		DynamicQuery dynamicQuery = DynamicQueryFactoryUtil.forClass(
			ToStringMaskedEntry.class, _dynamicQueryClassLoader);

		dynamicQuery.add(
			RestrictionsFactoryUtil.eq(
				"toStringMaskedEntryId", RandomTestUtil.nextLong()));

		List<ToStringMaskedEntry> result = _persistence.findWithDynamicQuery(
			dynamicQuery);

		Assert.assertEquals(0, result.size());
	}

	@Test
	public void testDynamicQueryByProjectionExisting() throws Exception {
		ToStringMaskedEntry newToStringMaskedEntry = addToStringMaskedEntry();

		DynamicQuery dynamicQuery = DynamicQueryFactoryUtil.forClass(
			ToStringMaskedEntry.class, _dynamicQueryClassLoader);

		dynamicQuery.setProjection(
			ProjectionFactoryUtil.property("toStringMaskedEntryId"));

		Object newToStringMaskedEntryId =
			newToStringMaskedEntry.getToStringMaskedEntryId();

		dynamicQuery.add(
			RestrictionsFactoryUtil.in(
				"toStringMaskedEntryId",
				new Object[] {newToStringMaskedEntryId}));

		List<Object> result = _persistence.findWithDynamicQuery(dynamicQuery);

		Assert.assertEquals(1, result.size());

		Object existingToStringMaskedEntryId = result.get(0);

		Assert.assertEquals(
			existingToStringMaskedEntryId, newToStringMaskedEntryId);
	}

	@Test
	public void testDynamicQueryByProjectionMissing() throws Exception {
		DynamicQuery dynamicQuery = DynamicQueryFactoryUtil.forClass(
			ToStringMaskedEntry.class, _dynamicQueryClassLoader);

		dynamicQuery.setProjection(
			ProjectionFactoryUtil.property("toStringMaskedEntryId"));

		dynamicQuery.add(
			RestrictionsFactoryUtil.in(
				"toStringMaskedEntryId",
				new Object[] {RandomTestUtil.nextLong()}));

		List<Object> result = _persistence.findWithDynamicQuery(dynamicQuery);

		Assert.assertEquals(0, result.size());
	}

	protected ToStringMaskedEntry addToStringMaskedEntry() throws Exception {
		long pk = RandomTestUtil.nextLong();

		ToStringMaskedEntry toStringMaskedEntry = _persistence.create(pk);

		toStringMaskedEntry.setToStringMaskedColumn(
			RandomTestUtil.randomString());

		toStringMaskedEntry.setToStringUnmaskedColumn(
			RandomTestUtil.randomString());

		_toStringMaskedEntries.add(_persistence.update(toStringMaskedEntry));

		return toStringMaskedEntry;
	}

	private List<ToStringMaskedEntry> _toStringMaskedEntries =
		new ArrayList<ToStringMaskedEntry>();
	private ToStringMaskedEntryPersistence _persistence;
	private ClassLoader _dynamicQueryClassLoader;

}
// LIFERAY-SERVICE-BUILDER-HASH:682342353