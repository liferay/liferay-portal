/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.configuration.module.configuration.test;

import aQute.bnd.annotation.metatype.Meta;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.configuration.admin.util.ConfigurationFilterStringUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionary;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Dictionary;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Constants;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Pei-Jung Lan
 */
@RunWith(Arquillian.class)
public class ConfigurationProviderTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_properties = new Hashtable<>();
	}

	@After
	public void tearDown() throws Exception {
		for (Configuration configuration : _configurations.values()) {
			if (configuration == null) {
				continue;
			}

			configuration.delete();
		}
	}

	@Test
	public void testDeleteCompanyConfiguration() throws Exception {
		long companyId = CompanyThreadLocal.getCompanyId();

		ExtendedObjectClassDefinition.Scope scope =
			ExtendedObjectClassDefinition.Scope.COMPANY;

		_createFactoryConfiguration(null, _PID, scope, companyId);

		String filterString =
			ConfigurationFilterStringUtil.getCompanyScopedFilterString(
				companyId, _PID, null);

		Assert.assertEquals(1, _getFactoryConfigurationsCount(filterString));

		_configurationProvider.deleteCompanyConfiguration(
			TestConfiguration.class, companyId);

		Assert.assertEquals(0, _getFactoryConfigurationsCount(filterString));

		String pid = ConfigurationTestUtil.createFactoryConfiguration(
			_PID + ".scoped",
			HashMapDictionaryBuilder.<String, Object>put(
				"dxp.lxc.liferay.com.virtualInstanceId",
				RandomTestUtil.randomString()
			).build());

		try {
			_configurationProvider.deleteCompanyConfiguration(
				TestConfiguration.class, companyId);

			Assert.assertEquals(1, _getConfigurationsCount(pid));
		}
		finally {
			ConfigurationTestUtil.deleteFactoryConfiguration(
				pid, _PID + ".scoped");
		}
	}

	@Test
	public void testDeleteGroupConfiguration() throws Exception {
		ExtendedObjectClassDefinition.Scope scope =
			ExtendedObjectClassDefinition.Scope.GROUP;

		long groupId1 = RandomTestUtil.randomLong();
		long groupId2 = RandomTestUtil.randomLong();

		_createFactoryConfiguration(
			CompanyThreadLocal.getCompanyId(), _PID, scope, groupId1);
		_createFactoryConfiguration(
			CompanyThreadLocal.getCompanyId(), _PID, scope, groupId2);

		String filterString =
			ConfigurationFilterStringUtil.getGroupScopedFilterString(
				CompanyThreadLocal.getCompanyId(), null, _PID, null);

		Assert.assertEquals(2, _getFactoryConfigurationsCount(filterString));

		_configurationProvider.deleteGroupConfiguration(
			TestConfiguration.class, CompanyThreadLocal.getCompanyId(),
			groupId1);

		Assert.assertEquals(1, _getFactoryConfigurationsCount(filterString));

		_configurationProvider.deleteGroupConfiguration(
			TestConfiguration.class, CompanyThreadLocal.getCompanyId(),
			groupId2);

		Assert.assertEquals(0, _getFactoryConfigurationsCount(filterString));

		_testDeleteGroupConfigurationWithSiteExternalReferenceCode();
	}

	@Test
	public void testDeletePortletInstanceConfiguration() throws Exception {
		String portletInstanceId = RandomTestUtil.randomString();

		ExtendedObjectClassDefinition.Scope scope =
			ExtendedObjectClassDefinition.Scope.PORTLET_INSTANCE;

		_createFactoryConfiguration(null, _PID, scope, portletInstanceId);

		String filterString =
			ConfigurationFilterStringUtil.getPortletScopedFilterString(
				_PID, portletInstanceId);

		Assert.assertEquals(1, _getFactoryConfigurationsCount(filterString));

		_configurationProvider.deletePortletInstanceConfiguration(
			TestConfiguration.class, portletInstanceId);

		Assert.assertEquals(0, _getFactoryConfigurationsCount(filterString));
	}

	@Test
	public void testDeleteSystemConfiguration() throws Exception {
		_createConfiguration(_PID);

		Assert.assertEquals(1, _getConfigurationsCount(_PID));

		_configurationProvider.deleteSystemConfiguration(
			TestConfiguration.class);

		Assert.assertEquals(0, _getConfigurationsCount(_PID));
	}

	@Test
	public void testSaveCompanyConfiguration() throws Exception {
		_properties.put("key1", "companyValue1");
		_properties.put("key2", "companyValue2");

		long companyId = CompanyThreadLocal.getCompanyId();

		_configurationProvider.saveCompanyConfiguration(
			TestConfiguration.class, companyId, _properties);

		ExtendedObjectClassDefinition.Scope scope =
			ExtendedObjectClassDefinition.Scope.COMPANY;

		String filterString =
			ConfigurationFilterStringUtil.getCompanyScopedFilterString(
				companyId, _PID, null);

		Configuration configuration = _getFactoryConfiguration(filterString);

		_assertFactoryPropertyValues(
			_properties, configuration.getProperties(), scope.getPropertyKey(),
			companyId);

		_configurationProvider.saveCompanyConfiguration(
			companyId, _PID, _properties);

		configuration = _getFactoryConfiguration(filterString);

		_assertFactoryPropertyValues(
			_properties, configuration.getProperties(), scope.getPropertyKey(),
			companyId);
	}

	@Test
	public void testSaveGroupConfiguration() throws Exception {
		_testSaveGroupConfiguration();
		_testSaveGroupConfigurationWithMultipleCompanies();
		_testSaveGroupConfigurationWithSiteExternalReferenceCode();
	}

	@Test
	public void testSavePortletInstanceConfiguration() throws Exception {
		_properties.put("key1", "portletInstanceValue1");
		_properties.put("key2", "portletInstanceValue2");

		String portletInstanceId = RandomTestUtil.randomString();

		_configurationProvider.savePortletInstanceConfiguration(
			TestConfiguration.class, portletInstanceId, _properties);

		ExtendedObjectClassDefinition.Scope scope =
			ExtendedObjectClassDefinition.Scope.PORTLET_INSTANCE;

		Configuration configuration = _getFactoryConfiguration(
			ConfigurationFilterStringUtil.getPortletScopedFilterString(
				_PID, portletInstanceId));

		_assertFactoryPropertyValues(
			_properties, configuration.getProperties(), scope.getPropertyKey(),
			portletInstanceId);
	}

	@Test
	public void testSaveSystemConfiguration() throws Exception {
		_properties.put("key1", "systemValue1");
		_properties.put("key2", "systemValue2");

		_configurationProvider.saveSystemConfiguration(
			TestConfiguration.class, _properties);

		Configuration configuration = _getConfiguration(_PID);

		_assertPropertyValues(_properties, configuration.getProperties());
	}

	private void _assertFactoryPropertyValues(
		Dictionary<String, Object> properties,
		Dictionary<String, Object> configurationProperties, String expectedKey,
		Object expectedValue) {

		Assert.assertEquals(
			expectedValue, configurationProperties.get(expectedKey));

		_assertPropertyValues(properties, configurationProperties);
	}

	private void _assertPropertyValues(
		Dictionary<String, Object> properties,
		Dictionary<String, Object> configurationProperties) {

		Assert.assertNotNull(configurationProperties);

		for (Enumeration<String> enumeration = properties.keys();
			 enumeration.hasMoreElements();) {

			String key = enumeration.nextElement();

			Assert.assertEquals(
				properties.get(key), configurationProperties.get(key));
		}
	}

	private void _createConfiguration(String pid) throws Exception {
		_properties.put("key1", "value1");
		_properties.put("key2", "value2");

		ConfigurationTestUtil.saveConfiguration(
			_getConfiguration(pid), _properties);
	}

	private void _createFactoryConfiguration(
			Serializable companyId, String factoryPid,
			ExtendedObjectClassDefinition.Scope scope, Serializable scopePK)
		throws Exception {

		_properties.put(scope.getPropertyKey(), scopePK);

		if (scope.equals(ExtendedObjectClassDefinition.Scope.GROUP)) {
			_properties.put(
				ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey(),
				companyId);
		}

		Configuration configuration =
			_configurationAdmin.createFactoryConfiguration(
				factoryPid + ".scoped", StringPool.QUESTION);

		ConfigurationTestUtil.saveConfiguration(configuration, _properties);
	}

	private String _createSiteExternalReferenceCodeConfiguration(Group group)
		throws Exception {

		return ConfigurationTestUtil.createFactoryConfiguration(
			_PID + ".scoped",
			HashMapDictionaryBuilder.<String, Object>put(
				ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey(),
				group.getCompanyId()
			).put(
				"key1", "siteExternalReferenceCodeValue1"
			).put(
				"siteExternalReferenceCode", group.getExternalReferenceCode()
			).build());
	}

	private Configuration _getConfiguration(String pid) throws Exception {
		Configuration configuration = _configurationAdmin.getConfiguration(
			pid, StringPool.QUESTION);

		if (configuration != null) {
			_configurations.put(configuration.getPid(), configuration);
		}

		return configuration;
	}

	private int _getConfigurationsCount(String pid) throws Exception {
		Configuration[] configurations = _configurationAdmin.listConfigurations(
			StringBundler.concat(
				StringPool.OPEN_PARENTHESIS, Constants.SERVICE_PID,
				StringPool.EQUAL, pid, StringPool.CLOSE_PARENTHESIS));

		if (configurations == null) {
			return 0;
		}

		return configurations.length;
	}

	private Configuration _getFactoryConfiguration(String filterString)
		throws Exception {

		Configuration[] configurations = _configurationAdmin.listConfigurations(
			filterString);

		if (configurations != null) {
			Configuration configuration = configurations[0];

			_configurations.put(configuration.getPid(), configuration);

			return configuration;
		}

		return null;
	}

	private int _getFactoryConfigurationsCount(String filterString)
		throws Exception {

		Configuration[] configurations = _configurationAdmin.listConfigurations(
			filterString);

		if (configurations == null) {
			return 0;
		}

		return configurations.length;
	}

	private void _testDeleteGroupConfigurationWithSiteExternalReferenceCode()
		throws Exception {

		Group group1 = GroupTestUtil.addGroup();

		_groups.add(group1);

		Group group2 = GroupTestUtil.addGroup();

		_groups.add(group2);

		String pid = _createSiteExternalReferenceCodeConfiguration(group2);

		try {
			_configurationProvider.deleteGroupConfiguration(
				TestConfiguration.class, group1.getCompanyId(),
				group1.getGroupId());

			Assert.assertEquals(1, _getConfigurationsCount(pid));
		}
		finally {
			ConfigurationTestUtil.deleteFactoryConfiguration(
				pid, _PID + ".scoped");
		}
	}

	private void _testSaveGroupConfiguration() throws Exception {
		_properties.put("key1", "groupValue1");
		_properties.put("key2", "groupValue2");

		long groupId1 = RandomTestUtil.randomLong();
		long groupId2 = RandomTestUtil.randomLong();

		_configurationProvider.saveGroupConfiguration(
			TestConfiguration.class, CompanyThreadLocal.getCompanyId(),
			groupId1, _properties);
		_configurationProvider.saveGroupConfiguration(
			TestConfiguration.class, CompanyThreadLocal.getCompanyId(),
			groupId2, new HashMapDictionary<>());

		ExtendedObjectClassDefinition.Scope scope =
			ExtendedObjectClassDefinition.Scope.GROUP;

		String filterString1 =
			ConfigurationFilterStringUtil.getGroupScopedFilterString(
				CompanyThreadLocal.getCompanyId(), groupId1, _PID, null);

		Configuration configuration = _getFactoryConfiguration(filterString1);

		_assertFactoryPropertyValues(
			_properties, configuration.getProperties(), scope.getPropertyKey(),
			groupId1);

		String filterString2 =
			ConfigurationFilterStringUtil.getGroupScopedFilterString(
				CompanyThreadLocal.getCompanyId(), groupId2, _PID, null);

		configuration = _getFactoryConfiguration(filterString2);

		_assertFactoryPropertyValues(
			new HashMapDictionary<>(), configuration.getProperties(),
			scope.getPropertyKey(), groupId2);

		_properties.put("key3", "groupValue3");

		_configurationProvider.saveGroupConfiguration(
			CompanyThreadLocal.getCompanyId(), groupId1, _PID, _properties);

		configuration = _getFactoryConfiguration(filterString1);

		_assertFactoryPropertyValues(
			_properties, configuration.getProperties(), scope.getPropertyKey(),
			groupId1);

		configuration = _getFactoryConfiguration(filterString2);

		_assertFactoryPropertyValues(
			new HashMapDictionary<>(), configuration.getProperties(),
			scope.getPropertyKey(), groupId2);
	}

	private void _testSaveGroupConfigurationWithMultipleCompanies()
		throws Exception {

		long groupId = RandomTestUtil.randomLong();

		Dictionary<String, Object> properties = new HashMapDictionary<>();

		long companyId1 = RandomTestUtil.randomLong();

		_configurationProvider.saveGroupConfiguration(
			TestConfiguration.class, companyId1, groupId, properties);

		long companyId2 = RandomTestUtil.randomLong();

		_configurationProvider.saveGroupConfiguration(
			TestConfiguration.class, companyId2, groupId, properties);

		ExtendedObjectClassDefinition.Scope scope =
			ExtendedObjectClassDefinition.Scope.GROUP;

		Configuration configuration = _getFactoryConfiguration(
			ConfigurationFilterStringUtil.getGroupScopedFilterString(
				companyId1, groupId, _PID, null));

		properties.put(
			ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey(),
			companyId1);

		_assertFactoryPropertyValues(
			properties, configuration.getProperties(), scope.getPropertyKey(),
			groupId);

		configuration = _getFactoryConfiguration(
			ConfigurationFilterStringUtil.getGroupScopedFilterString(
				companyId2, groupId, _PID, null));

		properties.put(
			ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey(),
			companyId2);

		_assertFactoryPropertyValues(
			properties, configuration.getProperties(), scope.getPropertyKey(),
			groupId);
	}

	private void _testSaveGroupConfigurationWithSiteExternalReferenceCode()
		throws Exception {

		Group group1 = GroupTestUtil.addGroup();

		_groups.add(group1);

		Group group2 = GroupTestUtil.addGroup();

		_groups.add(group2);

		String pid = _createSiteExternalReferenceCodeConfiguration(group2);

		try {
			_configurationProvider.saveGroupConfiguration(
				TestConfiguration.class, group1.getCompanyId(),
				group1.getGroupId(),
				HashMapDictionaryBuilder.<String, Object>put(
					"key1", "groupValue1"
				).build());

			Configuration configuration = _configurationAdmin.getConfiguration(
				pid, StringPool.QUESTION);

			Dictionary<String, Object> properties =
				configuration.getProperties();

			Assert.assertNull(
				properties.get(
					ExtendedObjectClassDefinition.Scope.GROUP.
						getPropertyKey()));
			Assert.assertEquals(
				"siteExternalReferenceCodeValue1", properties.get("key1"));
			Assert.assertEquals(
				group2.getExternalReferenceCode(),
				properties.get("siteExternalReferenceCode"));

			configuration = _getFactoryConfiguration(
				ConfigurationFilterStringUtil.getGroupScopedFilterString(
					group1.getCompanyId(), group1.getGroupId(), _PID,
					group1.getExternalReferenceCode()));

			Assert.assertNotEquals(pid, configuration.getPid());

			_assertFactoryPropertyValues(
				HashMapDictionaryBuilder.<String, Object>put(
					"key1", "groupValue1"
				).build(),
				configuration.getProperties(),
				ExtendedObjectClassDefinition.Scope.GROUP.getPropertyKey(),
				group1.getGroupId());
		}
		finally {
			ConfigurationTestUtil.deleteFactoryConfiguration(
				pid, _PID + ".scoped");
		}
	}

	private static final String _PID = "test.pid";

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	@Inject
	private ConfigurationProvider _configurationProvider;

	private final Map<String, Configuration> _configurations = new HashMap<>();

	@DeleteAfterTestRun
	private final List<Group> _groups = new ArrayList<>();

	private Dictionary<String, Object> _properties;

	@Meta.OCD(id = "test.pid")
	private interface TestConfiguration {

		@Meta.AD
		public String key1();

		@Meta.AD
		public String key2();

	}

}