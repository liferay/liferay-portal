/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cookies.internal.configuration.persistence.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.cookies.configuration.CookiesPreferenceHandlingConfiguration;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListenerException;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Dictionary;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Christian Moura
 */
@RunWith(Arquillian.class)
public class CookiesPreferenceHandlingConfigurationModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_pid = ConfigurationTestUtil.createFactoryConfiguration(
			CookiesPreferenceHandlingConfiguration.class.getName() + ".scoped",
			_createProperties("shield-check"));
	}

	@After
	public void tearDown() throws Exception {
		ConfigurationTestUtil.deleteConfiguration(_pid);
	}

	@Test
	public void testOnBeforeSave() throws Exception {
		Assert.assertEquals("shield-check", _getFloatingIcon());
		Assert.assertThrows(
			ConfigurationModelListenerException.class,
			() -> ConfigurationTestUtil.saveConfiguration(
				_pid, _createProperties(RandomTestUtil.randomString())));

		Assert.assertEquals("shield-check", _getFloatingIcon());
	}

	private Dictionary<String, Object> _createProperties(String floatingIcon) {
		return HashMapDictionaryBuilder.<String, Object>put(
			"companyId", _group.getCompanyId()
		).put(
			"floatingIcon", floatingIcon
		).put(
			"groupId", _group.getGroupId()
		).build();
	}

	private String _getFloatingIcon() throws Exception {
		Configuration[] configurations = _configurationAdmin.listConfigurations(
			"(service.pid=" + SystemBundleUtil.escapeFilterValue(_pid) + ")");

		Configuration configuration = configurations[0];

		Dictionary<String, Object> properties = configuration.getProperties();

		return GetterUtil.getString(properties.get("floatingIcon"));
	}

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	@DeleteAfterTestRun
	private Group _group;

	private String _pid;

}