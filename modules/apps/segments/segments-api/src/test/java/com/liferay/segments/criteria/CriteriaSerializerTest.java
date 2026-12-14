/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.criteria;

import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class CriteriaSerializerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Test
	public void testDeserialize() {
		Criteria criteria = new Criteria();

		criteria.addCriterion(
			RandomTestUtil.randomString(), Criteria.Type.ANALYTICS,
			RandomTestUtil.randomString(), Criteria.Conjunction.OR);

		String key = RandomTestUtil.randomString();

		criteria.addCriterion(
			key, Criteria.Type.CONTEXT, RandomTestUtil.randomString(),
			Criteria.Conjunction.AND);
		criteria.addCriterion(
			key, Criteria.Type.CONTEXT, RandomTestUtil.randomString(),
			Criteria.Conjunction.OR);

		criteria.addCriterion(
			RandomTestUtil.randomString(), Criteria.Type.MODEL,
			RandomTestUtil.randomString(), Criteria.Conjunction.AND);
		criteria.addCriterion(
			RandomTestUtil.randomString(), Criteria.Type.REFERRED,
			RandomTestUtil.randomString(), Criteria.Conjunction.OR);
		criteria.addFilter(
			Criteria.Type.CONTEXT, RandomTestUtil.randomString(),
			Criteria.Conjunction.AND);
		criteria.addFilter(
			Criteria.Type.MODEL, RandomTestUtil.randomString(),
			Criteria.Conjunction.AND);

		Criteria deserializedCriteria = CriteriaSerializer.deserialize(
			CriteriaSerializer.serialize(criteria));

		Map<String, Criteria.Criterion> criteriaMap = criteria.getCriteria();
		Map<String, Criteria.Criterion> deserializedCriteriaMap =
			deserializedCriteria.getCriteria();

		for (Map.Entry<String, Criteria.Criterion> entry :
				criteriaMap.entrySet()) {

			Criteria.Criterion criterion = entry.getValue();
			Criteria.Criterion deserializedCriterion =
				deserializedCriteriaMap.get(entry.getKey());

			Assert.assertEquals(
				criterion.getConjunction(),
				deserializedCriterion.getConjunction());
			Assert.assertEquals(
				criterion.getFilterString(),
				deserializedCriterion.getFilterString());
			Assert.assertEquals(
				criterion.getTypeValue(), deserializedCriterion.getTypeValue());
		}

		Assert.assertEquals(
			criteria.getFilterStrings(),
			deserializedCriteria.getFilterStrings());
		Assert.assertEquals(
			criteriaMap.keySet(), deserializedCriteriaMap.keySet());
	}

}