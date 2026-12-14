/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.configuration.internal.exportimport.data.handler.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.configuration.admin.display.ConfigurationScreen;
import com.liferay.configuration.admin.util.ConfigurationFilterStringUtil;
import com.liferay.exportimport.kernel.lar.ExportImportDateUtil;
import com.liferay.exportimport.kernel.lar.PortletDataHandlerKeys;
import com.liferay.exportimport.test.util.exportimport.data.handler.BaseSiteBatchEnginePortletDataHandlerTestCase;
import com.liferay.headless.admin.configuration.dto.v1_0.SiteConfiguration;
import com.liferay.headless.admin.configuration.test.configuration.TestConfiguration;
import com.liferay.headless.admin.configuration.test.configuration.screen.TestGroupConfigurationScreen;
import com.liferay.headless.admin.configuration.test.util.ConfigurationTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.settings.SettingsLocatorHelper;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionary;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Date;
import java.util.Dictionary;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Alejandro Tardín
 */
@FeatureFlags(
	featureFlags = {@FeatureFlag("LPD-65399"), @FeatureFlag("LPS-155284")}
)
@RunWith(Arquillian.class)
public class SiteConfigurationSiteBatchEnginePortletDataHandlerTest
	extends BaseSiteBatchEnginePortletDataHandlerTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testExportImportConfiguration() throws Exception {
		try (SafeCloseable safeCloseable = ReflectionTestUtil.invoke(
				_settingsLocatorHelper, "_registerConfigurationBeanClass",
				new Class<?>[] {Class.class}, TestConfiguration.class)) {

			String[] arrayKey = {RandomTestUtil.randomString()};

			Configuration configuration =
				_configurationAdmin.createFactoryConfiguration(
					ConfigurationTestUtil.TEST_CONFIGURATION_PID + ".scoped",
					StringPool.QUESTION);
			Group group = getGroup();

			configuration.update(
				HashMapDictionaryBuilder.<String, Object>put(
					"arrayKey", arrayKey
				).put(
					"requiredBooleanKey", true
				).put(
					ExtendedObjectClassDefinition.Scope.COMPANY.
						getPropertyKey(),
					group.getCompanyId()
				).put(
					ExtendedObjectClassDefinition.Scope.GROUP.getPropertyKey(),
					group.getGroupId()
				).build());

			Configuration[] targetConfigurations = null;

			try {
				exportImport(
					null,
					HashMapBuilder.put(
						ExportImportDateUtil.RANGE,
						new String[] {ExportImportDateUtil.RANGE_ALL}
					).put(
						PortletDataHandlerKeys.DATA_STRATEGY,
						new String[] {
							PortletDataHandlerKeys.DATA_STRATEGY_MIRROR
						}
					).put(
						PortletDataHandlerKeys.PORTLET_DATA,
						new String[] {Boolean.TRUE.toString()}
					).put(
						PortletDataHandlerKeys.PORTLET_DATA +
							StringPool.UNDERLINE + portletId,
						new String[] {Boolean.TRUE.toString()}
					).build(),
					null);

				Group targetGroup = getTargetGroup();

				targetConfigurations = _configurationAdmin.listConfigurations(
					ConfigurationFilterStringUtil.getGroupScopedFilterString(
						targetGroup.getCompanyId(), targetGroup.getGroupId(),
						ConfigurationTestUtil.TEST_CONFIGURATION_PID,
						targetGroup.getExternalReferenceCode()));

				Assert.assertEquals(
					1, ArrayUtil.getLength(targetConfigurations));

				Configuration targetConfiguration = targetConfigurations[0];

				Dictionary<String, Object> properties =
					targetConfiguration.getProperties();

				Assert.assertArrayEquals(
					arrayKey, (String[])properties.get("arrayKey"));
				Assert.assertTrue(
					(boolean)properties.get("requiredBooleanKey"));
			}
			finally {
				configuration.delete();

				if (targetConfigurations != null) {
					for (Configuration targetConfiguration :
							targetConfigurations) {

						targetConfiguration.delete();
					}
				}
			}
		}
	}

	@Ignore
	@Override
	@Test
	public void testExportImportKeepCreatorData() throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testExportImportOverrideCreatorData() throws Exception {
	}

	@Ignore
	@Override
	@Test
	public void testExportImportWithDateRange() throws Exception {
	}

	@Override
	protected void addEntry(String externalReferenceCode, long groupId)
		throws Exception {

		Dictionary<String, Object> properties = _getProperties(groupId);

		properties.put(externalReferenceCode, RandomTestUtil.randomString());

		_configurationScreen.importProperties(properties, groupId);
	}

	@Override
	protected void deleteEntry(String externalReferenceCode, long groupId)
		throws Exception {

		Dictionary<String, Object> properties = _getProperties(groupId);

		properties.remove(externalReferenceCode);

		_configurationScreen.importProperties(properties, groupId);
	}

	@Override
	protected long getCreatorUserId(
		String externalReferenceCode, long groupId) {

		throw new UnsupportedOperationException();
	}

	@Override
	protected String getEntityClassName() {
		return SiteConfiguration.class.getName();
	}

	@Override
	protected long getPrimaryKey(String externalReferenceCode, long groupId) {
		throw new UnsupportedOperationException();
	}

	@Override
	protected boolean hasEntry(String externalReferenceCode, long groupId) {
		Dictionary<String, Object> properties = _getProperties(groupId);

		if (properties.get(externalReferenceCode) == null) {
			return false;
		}

		return true;
	}

	@Override
	protected boolean supportsComments() {
		return false;
	}

	@Override
	protected boolean supportsEmptyEntries() {
		return false;
	}

	@Override
	protected boolean supportsPermissions() {
		return false;
	}

	@Override
	protected void updateCreatorUserId(
		String externalReferenceCode, long groupId, long userId) {

		throw new UnsupportedOperationException();
	}

	@Override
	protected void updateEntry(String externalReferenceCode, long groupId) {
		throw new UnsupportedOperationException();
	}

	@Override
	protected void updateModifiedDate(
		String externalReferenceCode, long groupId, Date modifiedDate) {

		throw new UnsupportedOperationException();
	}

	private Dictionary<String, Object> _getProperties(long groupId) {
		TestGroupConfigurationScreen testGroupConfigurationScreen =
			(TestGroupConfigurationScreen)_configurationScreen;

		Dictionary<String, Object> properties =
			testGroupConfigurationScreen.exportProperties(groupId);

		if (properties == null) {
			return new HashMapDictionary<>();
		}

		return properties;
	}

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	@Inject(
		filter = "component.name=com.liferay.headless.admin.configuration.test.configuration.screen.TestGroupConfigurationScreen"
	)
	private ConfigurationScreen _configurationScreen;

	@Inject
	private SettingsLocatorHelper _settingsLocatorHelper;

}