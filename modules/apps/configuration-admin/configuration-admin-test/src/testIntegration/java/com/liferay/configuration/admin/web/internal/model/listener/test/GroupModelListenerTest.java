/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.configuration.admin.web.internal.model.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.configuration.admin.util.ConfigurationFilterStringUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Dictionary;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Jonathan McCann
 */
@RunWith(Arquillian.class)
public class GroupModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testOnAfterRemove() throws Exception {
		Group group = GroupTestUtil.addGroup();

		_configurationProvider.saveGroupConfiguration(
			group.getCompanyId(), group.getGroupId(), _PID,
			HashMapDictionaryBuilder.<String, Object>put(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()
			).build());

		Assert.assertNotNull(_getConfiguration(group));

		_groupLocalService.deleteGroup(group);

		Assert.assertNull(_getConfiguration(group));

		_testOnAfterRemoveWithSiteExternalReferenceCode();
	}

	private Configuration _getConfiguration(Group group) throws Exception {
		Configuration[] configurations = _configurationAdmin.listConfigurations(
			ConfigurationFilterStringUtil.getGroupScopedFilterString(
				group.getCompanyId(), group.getGroupId(), _PID,
				group.getExternalReferenceCode()));

		if (configurations != null) {
			return configurations[0];
		}

		return null;
	}

	private void _testOnAfterRemoveWithSiteExternalReferenceCode()
		throws Exception {

		Group group1 = GroupTestUtil.addGroup();

		_configurationProvider.saveGroupConfiguration(
			group1.getCompanyId(), group1.getGroupId(), _PID,
			HashMapDictionaryBuilder.<String, Object>put(
				RandomTestUtil.randomString(), RandomTestUtil.randomString()
			).build());

		Configuration configuration =
			_configurationAdmin.createFactoryConfiguration(
				_PID + ".scoped", StringPool.QUESTION);
		Group group2 = GroupTestUtil.addGroup();

		configuration.update(
			HashMapDictionaryBuilder.<String, Object>put(
				ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey(),
				group2.getCompanyId()
			).put(
				"siteExternalReferenceCode", group2.getExternalReferenceCode()
			).build());

		_groupLocalService.deleteGroup(group1);

		Assert.assertNull(_getConfiguration(group1));

		Configuration group2Configuration = _getConfiguration(group2);

		Assert.assertEquals(
			configuration.getPid(), group2Configuration.getPid());

		Dictionary<String, Object> properties =
			group2Configuration.getProperties();

		Assert.assertEquals(
			group2.getExternalReferenceCode(),
			properties.get("siteExternalReferenceCode"));

		_groupLocalService.deleteGroup(group2);

		Assert.assertNull(_getConfiguration(group2));
	}

	private static final String _PID = RandomTestUtil.randomString();

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	@Inject
	private ConfigurationProvider _configurationProvider;

	@Inject
	private GroupLocalService _groupLocalService;

}