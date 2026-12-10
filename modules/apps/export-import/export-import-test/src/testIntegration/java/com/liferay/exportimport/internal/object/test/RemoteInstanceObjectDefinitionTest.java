/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.object.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.io.Serializable;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Adolfo Pérez
 */
@FeatureFlag("LPD-71352")
@RunWith(Arquillian.class)
public class RemoteInstanceObjectDefinitionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_objectDefinition = _objectDefinitionLocalService.getObjectDefinition(
			TestPropsValues.getCompanyId(), "RemoteInstance");
	}

	@Test
	public void testGetPrimaryKeys() throws Exception {
		String clientId = RandomTestUtil.randomString();
		String hostname = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			_objectDefinition.getObjectDefinitionId(), 0, null,
			HashMapBuilder.<String, Serializable>put(
				"clientId", clientId
			).put(
				"clientSecret", RandomTestUtil.randomString()
			).put(
				"hostname", hostname
			).put(
				"name", name
			).build(),
			ServiceContextTestUtil.getServiceContext());

		Assert.assertEquals(
			Collections.singletonList(objectEntry.getObjectEntryId()),
			_getPrimaryKeys(StringUtil.toLowerCase(name.substring(2, 6))));

		Assert.assertEquals(Collections.emptyList(), _getPrimaryKeys(clientId));
		Assert.assertEquals(Collections.emptyList(), _getPrimaryKeys(hostname));

		_objectEntryLocalService.deleteObjectEntry(objectEntry);
	}

	private List<Long> _getPrimaryKeys(String search) throws Exception {
		return _objectEntryLocalService.getPrimaryKeys(
			new Long[] {0L}, TestPropsValues.getCompanyId(),
			TestPropsValues.getUserId(),
			_objectDefinition.getObjectDefinitionId(), null, false, search,
			QueryUtil.ALL_POS, QueryUtil.ALL_POS, null);
	}

	private ObjectDefinition _objectDefinition;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

}