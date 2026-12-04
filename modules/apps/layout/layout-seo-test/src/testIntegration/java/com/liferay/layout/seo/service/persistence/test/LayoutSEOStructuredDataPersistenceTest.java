/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.service.persistence.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.seo.exception.NoSuchStructuredDataException;
import com.liferay.layout.seo.model.LayoutSEOStructuredData;
import com.liferay.layout.seo.service.LayoutSEOStructuredDataLocalServiceUtil;
import com.liferay.layout.seo.service.persistence.LayoutSEOStructuredDataPersistence;
import com.liferay.layout.seo.service.persistence.LayoutSEOStructuredDataUtil;
import com.liferay.portal.kernel.dao.orm.ActionableDynamicQuery;
import com.liferay.portal.kernel.dao.orm.DynamicQuery;
import com.liferay.portal.kernel.dao.orm.DynamicQueryFactoryUtil;
import com.liferay.portal.kernel.dao.orm.ProjectionFactoryUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.dao.orm.RestrictionsFactoryUtil;
import com.liferay.portal.kernel.dao.orm.Session;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.util.IntegerWrapper;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.util.OrderByComparatorFactoryUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PersistenceTestRule;
import com.liferay.portal.test.rule.TransactionalTestRule;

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
public class LayoutSEOStructuredDataPersistenceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(), PersistenceTestRule.INSTANCE,
			new TransactionalTestRule(
				Propagation.REQUIRED, "com.liferay.layout.seo.service"));

	@Before
	public void setUp() {
		_persistence = LayoutSEOStructuredDataUtil.getPersistence();

		Class<?> clazz = _persistence.getClass();

		_dynamicQueryClassLoader = clazz.getClassLoader();
	}

	@After
	public void tearDown() throws Exception {
		Iterator<LayoutSEOStructuredData> iterator =
			_layoutSEOStructuredDatas.iterator();

		while (iterator.hasNext()) {
			_persistence.remove(iterator.next());

			iterator.remove();
		}
	}

	@Test
	public void testCreate() throws Exception {
		long pk = RandomTestUtil.nextLong();

		LayoutSEOStructuredData layoutSEOStructuredData = _persistence.create(
			pk);

		Assert.assertNotNull(layoutSEOStructuredData);

		Assert.assertEquals(layoutSEOStructuredData.getPrimaryKey(), pk);
	}

	@Test
	public void testRemove() throws Exception {
		LayoutSEOStructuredData newLayoutSEOStructuredData =
			addLayoutSEOStructuredData();

		_persistence.remove(newLayoutSEOStructuredData);

		LayoutSEOStructuredData existingLayoutSEOStructuredData =
			_persistence.fetchByPrimaryKey(
				newLayoutSEOStructuredData.getPrimaryKey());

		Assert.assertNull(existingLayoutSEOStructuredData);
	}

	@Test
	public void testUpdateNew() throws Exception {
		addLayoutSEOStructuredData();
	}

	@Test
	public void testUpdateExisting() throws Exception {
		LayoutSEOStructuredData newLayoutSEOStructuredData =
			addLayoutSEOStructuredData();

		newLayoutSEOStructuredData.setCtCollectionId(RandomTestUtil.nextLong());

		newLayoutSEOStructuredData.setGroupId(RandomTestUtil.nextLong());

		newLayoutSEOStructuredData.setCompanyId(RandomTestUtil.nextLong());

		newLayoutSEOStructuredData.setUserId(RandomTestUtil.nextLong());

		newLayoutSEOStructuredData.setUserName(RandomTestUtil.randomString());

		newLayoutSEOStructuredData.setCreateDate(RandomTestUtil.nextDate());

		newLayoutSEOStructuredData.setModifiedDate(RandomTestUtil.nextDate());

		newLayoutSEOStructuredData.setClassNameId(RandomTestUtil.nextLong());

		newLayoutSEOStructuredData.setClassPK(RandomTestUtil.nextLong());

		newLayoutSEOStructuredData.setData(RandomTestUtil.randomString());

		newLayoutSEOStructuredData = _persistence.update(
			newLayoutSEOStructuredData);

		_layoutSEOStructuredDatas.add(newLayoutSEOStructuredData);

		LayoutSEOStructuredData existingLayoutSEOStructuredData =
			_persistence.findByPrimaryKey(
				newLayoutSEOStructuredData.getPrimaryKey());

		Assert.assertEquals(
			existingLayoutSEOStructuredData.getMvccVersion(),
			newLayoutSEOStructuredData.getMvccVersion());
		Assert.assertEquals(
			existingLayoutSEOStructuredData.getCtCollectionId(),
			newLayoutSEOStructuredData.getCtCollectionId());
		Assert.assertEquals(
			existingLayoutSEOStructuredData.getLayoutSEOStructuredDataId(),
			newLayoutSEOStructuredData.getLayoutSEOStructuredDataId());
		Assert.assertEquals(
			existingLayoutSEOStructuredData.getGroupId(),
			newLayoutSEOStructuredData.getGroupId());
		Assert.assertEquals(
			existingLayoutSEOStructuredData.getCompanyId(),
			newLayoutSEOStructuredData.getCompanyId());
		Assert.assertEquals(
			existingLayoutSEOStructuredData.getUserId(),
			newLayoutSEOStructuredData.getUserId());
		Assert.assertEquals(
			existingLayoutSEOStructuredData.getUserName(),
			newLayoutSEOStructuredData.getUserName());
		Assert.assertEquals(
			Time.getShortTimestamp(
				existingLayoutSEOStructuredData.getCreateDate()),
			Time.getShortTimestamp(newLayoutSEOStructuredData.getCreateDate()));
		Assert.assertEquals(
			Time.getShortTimestamp(
				existingLayoutSEOStructuredData.getModifiedDate()),
			Time.getShortTimestamp(
				newLayoutSEOStructuredData.getModifiedDate()));
		Assert.assertEquals(
			existingLayoutSEOStructuredData.getClassNameId(),
			newLayoutSEOStructuredData.getClassNameId());
		Assert.assertEquals(
			existingLayoutSEOStructuredData.getClassPK(),
			newLayoutSEOStructuredData.getClassPK());
		Assert.assertEquals(
			existingLayoutSEOStructuredData.getData(),
			newLayoutSEOStructuredData.getData());
	}

	@Test
	public void testCountByC_C_C() throws Exception {
		_persistence.countByC_C_C(
			RandomTestUtil.nextLong(), RandomTestUtil.nextLong(),
			RandomTestUtil.nextLong());

		_persistence.countByC_C_C(0L, 0L, 0L);
	}

	@Test
	public void testFindByPrimaryKeyExisting() throws Exception {
		LayoutSEOStructuredData newLayoutSEOStructuredData =
			addLayoutSEOStructuredData();

		LayoutSEOStructuredData existingLayoutSEOStructuredData =
			_persistence.findByPrimaryKey(
				newLayoutSEOStructuredData.getPrimaryKey());

		Assert.assertEquals(
			existingLayoutSEOStructuredData, newLayoutSEOStructuredData);
	}

	@Test(expected = NoSuchStructuredDataException.class)
	public void testFindByPrimaryKeyMissing() throws Exception {
		long pk = RandomTestUtil.nextLong();

		_persistence.findByPrimaryKey(pk);
	}

	@Test
	public void testFindAll() throws Exception {
		_persistence.findAll(
			QueryUtil.ALL_POS, QueryUtil.ALL_POS, getOrderByComparator());
	}

	protected OrderByComparator<LayoutSEOStructuredData>
		getOrderByComparator() {

		return OrderByComparatorFactoryUtil.create(
			"LayoutSEOStructuredData", "mvccVersion", true, "ctCollectionId",
			true, "layoutSEOStructuredDataId", true, "groupId", true,
			"companyId", true, "userId", true, "userName", true, "createDate",
			true, "modifiedDate", true, "classNameId", true, "classPK", true);
	}

	@Test
	public void testFetchByPrimaryKeyExisting() throws Exception {
		LayoutSEOStructuredData newLayoutSEOStructuredData =
			addLayoutSEOStructuredData();

		LayoutSEOStructuredData existingLayoutSEOStructuredData =
			_persistence.fetchByPrimaryKey(
				newLayoutSEOStructuredData.getPrimaryKey());

		Assert.assertEquals(
			existingLayoutSEOStructuredData, newLayoutSEOStructuredData);
	}

	@Test
	public void testFetchByPrimaryKeyMissing() throws Exception {
		long pk = RandomTestUtil.nextLong();

		LayoutSEOStructuredData missingLayoutSEOStructuredData =
			_persistence.fetchByPrimaryKey(pk);

		Assert.assertNull(missingLayoutSEOStructuredData);
	}

	@Test
	public void testFetchByPrimaryKeysWithMultiplePrimaryKeysWhereAllPrimaryKeysExist()
		throws Exception {

		LayoutSEOStructuredData newLayoutSEOStructuredData1 =
			addLayoutSEOStructuredData();
		LayoutSEOStructuredData newLayoutSEOStructuredData2 =
			addLayoutSEOStructuredData();

		Set<Serializable> primaryKeys = new HashSet<Serializable>();

		primaryKeys.add(newLayoutSEOStructuredData1.getPrimaryKey());
		primaryKeys.add(newLayoutSEOStructuredData2.getPrimaryKey());

		Map<Serializable, LayoutSEOStructuredData> layoutSEOStructuredDatas =
			_persistence.fetchByPrimaryKeys(primaryKeys);

		Assert.assertEquals(2, layoutSEOStructuredDatas.size());
		Assert.assertEquals(
			newLayoutSEOStructuredData1,
			layoutSEOStructuredDatas.get(
				newLayoutSEOStructuredData1.getPrimaryKey()));
		Assert.assertEquals(
			newLayoutSEOStructuredData2,
			layoutSEOStructuredDatas.get(
				newLayoutSEOStructuredData2.getPrimaryKey()));
	}

	@Test
	public void testFetchByPrimaryKeysWithMultiplePrimaryKeysWhereNoPrimaryKeysExist()
		throws Exception {

		long pk1 = RandomTestUtil.nextLong();

		long pk2 = RandomTestUtil.nextLong();

		Set<Serializable> primaryKeys = new HashSet<Serializable>();

		primaryKeys.add(pk1);
		primaryKeys.add(pk2);

		Map<Serializable, LayoutSEOStructuredData> layoutSEOStructuredDatas =
			_persistence.fetchByPrimaryKeys(primaryKeys);

		Assert.assertTrue(layoutSEOStructuredDatas.isEmpty());
	}

	@Test
	public void testFetchByPrimaryKeysWithMultiplePrimaryKeysWhereSomePrimaryKeysExist()
		throws Exception {

		LayoutSEOStructuredData newLayoutSEOStructuredData =
			addLayoutSEOStructuredData();

		long pk = RandomTestUtil.nextLong();

		Set<Serializable> primaryKeys = new HashSet<Serializable>();

		primaryKeys.add(newLayoutSEOStructuredData.getPrimaryKey());
		primaryKeys.add(pk);

		Map<Serializable, LayoutSEOStructuredData> layoutSEOStructuredDatas =
			_persistence.fetchByPrimaryKeys(primaryKeys);

		Assert.assertEquals(1, layoutSEOStructuredDatas.size());
		Assert.assertEquals(
			newLayoutSEOStructuredData,
			layoutSEOStructuredDatas.get(
				newLayoutSEOStructuredData.getPrimaryKey()));
	}

	@Test
	public void testFetchByPrimaryKeysWithNoPrimaryKeys() throws Exception {
		Set<Serializable> primaryKeys = new HashSet<Serializable>();

		Map<Serializable, LayoutSEOStructuredData> layoutSEOStructuredDatas =
			_persistence.fetchByPrimaryKeys(primaryKeys);

		Assert.assertTrue(layoutSEOStructuredDatas.isEmpty());
	}

	@Test
	public void testFetchByPrimaryKeysWithOnePrimaryKey() throws Exception {
		LayoutSEOStructuredData newLayoutSEOStructuredData =
			addLayoutSEOStructuredData();

		Set<Serializable> primaryKeys = new HashSet<Serializable>();

		primaryKeys.add(newLayoutSEOStructuredData.getPrimaryKey());

		Map<Serializable, LayoutSEOStructuredData> layoutSEOStructuredDatas =
			_persistence.fetchByPrimaryKeys(primaryKeys);

		Assert.assertEquals(1, layoutSEOStructuredDatas.size());
		Assert.assertEquals(
			newLayoutSEOStructuredData,
			layoutSEOStructuredDatas.get(
				newLayoutSEOStructuredData.getPrimaryKey()));
	}

	@Test
	public void testActionableDynamicQuery() throws Exception {
		final IntegerWrapper count = new IntegerWrapper();

		ActionableDynamicQuery actionableDynamicQuery =
			LayoutSEOStructuredDataLocalServiceUtil.getActionableDynamicQuery();

		actionableDynamicQuery.setPerformActionMethod(
			new ActionableDynamicQuery.PerformActionMethod
				<LayoutSEOStructuredData>() {

				@Override
				public void performAction(
					LayoutSEOStructuredData layoutSEOStructuredData) {

					Assert.assertNotNull(layoutSEOStructuredData);

					count.increment();
				}

			});

		actionableDynamicQuery.performActions();

		Assert.assertEquals(count.getValue(), _persistence.countAll());
	}

	@Test
	public void testDynamicQueryByPrimaryKeyExisting() throws Exception {
		LayoutSEOStructuredData newLayoutSEOStructuredData =
			addLayoutSEOStructuredData();

		DynamicQuery dynamicQuery = DynamicQueryFactoryUtil.forClass(
			LayoutSEOStructuredData.class, _dynamicQueryClassLoader);

		dynamicQuery.add(
			RestrictionsFactoryUtil.eq(
				"layoutSEOStructuredDataId",
				newLayoutSEOStructuredData.getLayoutSEOStructuredDataId()));

		List<LayoutSEOStructuredData> result =
			_persistence.findWithDynamicQuery(dynamicQuery);

		Assert.assertEquals(1, result.size());

		LayoutSEOStructuredData existingLayoutSEOStructuredData = result.get(0);

		Assert.assertEquals(
			existingLayoutSEOStructuredData, newLayoutSEOStructuredData);
	}

	@Test
	public void testDynamicQueryByPrimaryKeyMissing() throws Exception {
		DynamicQuery dynamicQuery = DynamicQueryFactoryUtil.forClass(
			LayoutSEOStructuredData.class, _dynamicQueryClassLoader);

		dynamicQuery.add(
			RestrictionsFactoryUtil.eq(
				"layoutSEOStructuredDataId", RandomTestUtil.nextLong()));

		List<LayoutSEOStructuredData> result =
			_persistence.findWithDynamicQuery(dynamicQuery);

		Assert.assertEquals(0, result.size());
	}

	@Test
	public void testDynamicQueryByProjectionExisting() throws Exception {
		LayoutSEOStructuredData newLayoutSEOStructuredData =
			addLayoutSEOStructuredData();

		DynamicQuery dynamicQuery = DynamicQueryFactoryUtil.forClass(
			LayoutSEOStructuredData.class, _dynamicQueryClassLoader);

		dynamicQuery.setProjection(
			ProjectionFactoryUtil.property("layoutSEOStructuredDataId"));

		Object newLayoutSEOStructuredDataId =
			newLayoutSEOStructuredData.getLayoutSEOStructuredDataId();

		dynamicQuery.add(
			RestrictionsFactoryUtil.in(
				"layoutSEOStructuredDataId",
				new Object[] {newLayoutSEOStructuredDataId}));

		List<Object> result = _persistence.findWithDynamicQuery(dynamicQuery);

		Assert.assertEquals(1, result.size());

		Object existingLayoutSEOStructuredDataId = result.get(0);

		Assert.assertEquals(
			existingLayoutSEOStructuredDataId, newLayoutSEOStructuredDataId);
	}

	@Test
	public void testDynamicQueryByProjectionMissing() throws Exception {
		DynamicQuery dynamicQuery = DynamicQueryFactoryUtil.forClass(
			LayoutSEOStructuredData.class, _dynamicQueryClassLoader);

		dynamicQuery.setProjection(
			ProjectionFactoryUtil.property("layoutSEOStructuredDataId"));

		dynamicQuery.add(
			RestrictionsFactoryUtil.in(
				"layoutSEOStructuredDataId",
				new Object[] {RandomTestUtil.nextLong()}));

		List<Object> result = _persistence.findWithDynamicQuery(dynamicQuery);

		Assert.assertEquals(0, result.size());
	}

	@Test
	public void testResetOriginalValues() throws Exception {
		LayoutSEOStructuredData newLayoutSEOStructuredData =
			addLayoutSEOStructuredData();

		_persistence.clearCache();

		_assertOriginalValues(
			_persistence.findByPrimaryKey(
				newLayoutSEOStructuredData.getPrimaryKey()));
	}

	@Test
	public void testResetOriginalValuesWithDynamicQueryLoadFromDatabase()
		throws Exception {

		_testResetOriginalValuesWithDynamicQuery(true);
	}

	@Test
	public void testResetOriginalValuesWithDynamicQueryLoadFromSession()
		throws Exception {

		_testResetOriginalValuesWithDynamicQuery(false);
	}

	private void _testResetOriginalValuesWithDynamicQuery(boolean clearSession)
		throws Exception {

		LayoutSEOStructuredData newLayoutSEOStructuredData =
			addLayoutSEOStructuredData();

		if (clearSession) {
			Session session = _persistence.openSession();

			session.flush();

			session.clear();
		}

		DynamicQuery dynamicQuery = DynamicQueryFactoryUtil.forClass(
			LayoutSEOStructuredData.class, _dynamicQueryClassLoader);

		dynamicQuery.add(
			RestrictionsFactoryUtil.eq(
				"layoutSEOStructuredDataId",
				newLayoutSEOStructuredData.getLayoutSEOStructuredDataId()));

		List<LayoutSEOStructuredData> result =
			_persistence.findWithDynamicQuery(dynamicQuery);

		_assertOriginalValues(result.get(0));
	}

	private void _assertOriginalValues(
		LayoutSEOStructuredData layoutSEOStructuredData) {

		Assert.assertEquals(
			Long.valueOf(layoutSEOStructuredData.getCompanyId()),
			ReflectionTestUtil.<Long>invoke(
				layoutSEOStructuredData, "getColumnOriginalValue",
				new Class<?>[] {String.class}, "companyId"));
		Assert.assertEquals(
			Long.valueOf(layoutSEOStructuredData.getClassNameId()),
			ReflectionTestUtil.<Long>invoke(
				layoutSEOStructuredData, "getColumnOriginalValue",
				new Class<?>[] {String.class}, "classNameId"));
		Assert.assertEquals(
			Long.valueOf(layoutSEOStructuredData.getClassPK()),
			ReflectionTestUtil.<Long>invoke(
				layoutSEOStructuredData, "getColumnOriginalValue",
				new Class<?>[] {String.class}, "classPK"));
	}

	protected LayoutSEOStructuredData addLayoutSEOStructuredData()
		throws Exception {

		long pk = RandomTestUtil.nextLong();

		LayoutSEOStructuredData layoutSEOStructuredData = _persistence.create(
			pk);

		layoutSEOStructuredData.setCtCollectionId(RandomTestUtil.nextLong());

		layoutSEOStructuredData.setGroupId(RandomTestUtil.nextLong());

		layoutSEOStructuredData.setCompanyId(RandomTestUtil.nextLong());

		layoutSEOStructuredData.setUserId(RandomTestUtil.nextLong());

		layoutSEOStructuredData.setUserName(RandomTestUtil.randomString());

		layoutSEOStructuredData.setCreateDate(RandomTestUtil.nextDate());

		layoutSEOStructuredData.setModifiedDate(RandomTestUtil.nextDate());

		layoutSEOStructuredData.setClassNameId(RandomTestUtil.nextLong());

		layoutSEOStructuredData.setClassPK(RandomTestUtil.nextLong());

		layoutSEOStructuredData.setData(RandomTestUtil.randomString());

		_layoutSEOStructuredDatas.add(
			_persistence.update(layoutSEOStructuredData));

		return layoutSEOStructuredData;
	}

	private List<LayoutSEOStructuredData> _layoutSEOStructuredDatas =
		new ArrayList<LayoutSEOStructuredData>();
	private LayoutSEOStructuredDataPersistence _persistence;
	private ClassLoader _dynamicQueryClassLoader;

}
// LIFERAY-SERVICE-BUILDER-HASH:-1365359741