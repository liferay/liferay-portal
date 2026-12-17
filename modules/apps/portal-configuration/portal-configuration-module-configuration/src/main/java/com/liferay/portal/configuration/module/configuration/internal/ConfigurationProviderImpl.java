/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.configuration.module.configuration.internal;

import aQute.bnd.annotation.metatype.Meta;

import com.liferay.configuration.admin.util.ConfigurationFilterStringUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.module.configuration.ConfigurationException;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.settings.CompanyServiceSettingsLocator;
import com.liferay.portal.kernel.settings.FallbackKeysSettingsUtil;
import com.liferay.portal.kernel.settings.GroupServiceSettingsLocator;
import com.liferay.portal.kernel.settings.LocalizedValuesMap;
import com.liferay.portal.kernel.settings.PortletInstanceSettingsLocator;
import com.liferay.portal.kernel.settings.Settings;
import com.liferay.portal.kernel.settings.SettingsException;
import com.liferay.portal.kernel.settings.SettingsLocator;
import com.liferay.portal.kernel.settings.SystemSettingsLocator;
import com.liferay.portal.kernel.settings.TypedSettings;
import com.liferay.portal.kernel.theme.PortletDisplay;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Validator;

import java.io.IOException;

import java.lang.reflect.Method;

import java.util.Collections;
import java.util.Dictionary;

import org.osgi.framework.Constants;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Jürgen Kappler
 * @author Jorge Ferrer
 */
@Component(service = ConfigurationProvider.class)
public class ConfigurationProviderImpl implements ConfigurationProvider {

	@Override
	public <T> void deleteCompanyConfiguration(Class<T> clazz, long companyId)
		throws ConfigurationException {

		String pid = _getConfigurationPid(clazz);

		_deleteFactoryConfiguration(
			_getCompanyScopedFilterString(companyId, pid), pid);
	}

	@Override
	public <T> void deleteGroupConfiguration(Class<T> clazz, long groupId)
		throws ConfigurationException {

		_deleteGroupConfiguration(
			CompanyThreadLocal.getCompanyId(), groupId,
			_getConfigurationPid(clazz));
	}

	@Override
	public <T> void deleteGroupConfiguration(
			Class<T> clazz, long companyId, long groupId)
		throws ConfigurationException {

		_deleteGroupConfiguration(
			companyId, groupId, _getConfigurationPid(clazz));
	}

	@Override
	public <T> void deletePortletInstanceConfiguration(
			Class<T> clazz, String portletId)
		throws ConfigurationException {

		String pid = _getConfigurationPid(clazz);

		_deleteFactoryConfiguration(
			ConfigurationFilterStringUtil.getPortletScopedFilterString(
				pid, portletId),
			pid);
	}

	@Override
	public <T> void deleteSystemConfiguration(Class<T> clazz)
		throws ConfigurationException {

		_deleteConfiguration(_getConfigurationPid(clazz));
	}

	@Override
	public <T> T getCompanyConfiguration(Class<T> clazz, long companyId)
		throws ConfigurationException {

		String settingsId = _getSettingsId(clazz);
		String configurationPid = _getConfigurationPid(clazz);

		return getConfiguration(
			clazz,
			new CompanyServiceSettingsLocator(
				companyId, settingsId, configurationPid));
	}

	@Override
	public <T> T getConfiguration(
			Class<T> clazz, SettingsLocator settingsLocator)
		throws ConfigurationException {

		try {
			ConfigurationInvocationHandler<T> configurationInvocationHandler =
				new ConfigurationInvocationHandler<>(
					clazz,
					_getTypedSettings(
						clazz,
						FallbackKeysSettingsUtil.getSettings(settingsLocator)));

			return configurationInvocationHandler.createProxy();
		}
		catch (SettingsException settingsException) {
			throw new ConfigurationException(
				"Unable to load configuration of type " + clazz.getName(),
				settingsException);
		}
	}

	@Override
	public <T> T getGroupConfiguration(Class<T> clazz, long groupId)
		throws ConfigurationException {

		String settingsId = _getSettingsId(clazz);
		String configurationPid = _getConfigurationPid(clazz);

		return getConfiguration(
			clazz,
			new GroupServiceSettingsLocator(
				groupId, settingsId, configurationPid));
	}

	@Override
	public <T> T getGroupConfiguration(
			Class<T> clazz, long companyId, long groupId)
		throws ConfigurationException {

		return getConfiguration(
			clazz,
			new GroupServiceSettingsLocator(
				companyId, groupId, _getSettingsId(clazz),
				_getConfigurationPid(clazz)));
	}

	@Override
	public <T> T getPortletInstanceConfiguration(
			Class<T> clazz, Layout layout, String portletId)
		throws ConfigurationException {

		String configurationPid = _getConfigurationPid(clazz);

		if (Validator.isNull(configurationPid)) {
			return getConfiguration(
				clazz, new PortletInstanceSettingsLocator(layout, portletId));
		}

		return getConfiguration(
			clazz,
			new PortletInstanceSettingsLocator(
				layout, portletId, configurationPid));
	}

	@Override
	public <T> T getPortletInstanceConfiguration(
			Class<T> clazz, ThemeDisplay themeDisplay)
		throws ConfigurationException {

		PortletDisplay portletDisplay = themeDisplay.getPortletDisplay();

		String portletResource = portletDisplay.getPortletResource();

		if (Validator.isNull(portletResource)) {
			return getPortletInstanceConfiguration(
				clazz, themeDisplay.getLayout(), portletDisplay.getId());
		}

		return getPortletInstanceConfiguration(
			clazz, themeDisplay.getLayout(), portletResource);
	}

	@Override
	public <T> T getSystemConfiguration(Class<T> clazz)
		throws ConfigurationException {

		String configurationPid = _getConfigurationPid(clazz);

		return getConfiguration(
			clazz, new SystemSettingsLocator(configurationPid));
	}

	@Override
	public <T> void saveCompanyConfiguration(
			Class<T> clazz, long companyId,
			Dictionary<String, Object> properties)
		throws ConfigurationException {

		_saveCompanyConfiguration(
			companyId, _getConfigurationPid(clazz), properties);
	}

	@Override
	public <T> void saveCompanyConfiguration(
			long companyId, String pid, Dictionary<String, Object> properties)
		throws ConfigurationException {

		_saveCompanyConfiguration(companyId, pid, properties);
	}

	@Override
	public <T> void saveGroupConfiguration(
			Class<T> clazz, long groupId, Dictionary<String, Object> properties)
		throws ConfigurationException {

		_saveGroupConfiguration(
			CompanyThreadLocal.getCompanyId(), groupId,
			_getConfigurationPid(clazz), properties);
	}

	@Override
	public <T> void saveGroupConfiguration(
			Class<T> clazz, long companyId, long groupId,
			Dictionary<String, Object> properties)
		throws ConfigurationException {

		_saveGroupConfiguration(
			companyId, groupId, _getConfigurationPid(clazz), properties);
	}

	@Override
	public <T> void saveGroupConfiguration(
			long companyId, long groupId, String pid,
			Dictionary<String, Object> properties)
		throws ConfigurationException {

		_saveGroupConfiguration(companyId, groupId, pid, properties);
	}

	@Override
	public <T> void saveGroupConfiguration(
			long groupId, String pid, Dictionary<String, Object> properties)
		throws ConfigurationException {

		_saveGroupConfiguration(
			CompanyThreadLocal.getCompanyId(), groupId, pid, properties);
	}

	@Override
	public <T> void savePortletInstanceConfiguration(
			Class<T> clazz, String portletId,
			Dictionary<String, Object> properties)
		throws ConfigurationException {

		String pid = _getConfigurationPid(clazz);

		properties.put(
			ExtendedObjectClassDefinition.Scope.PORTLET_INSTANCE.
				getPropertyKey(),
			portletId);

		_saveFactoryConfiguration(
			ConfigurationFilterStringUtil.getPortletScopedFilterString(
				pid, portletId),
			pid, properties);
	}

	@Override
	public <T> void saveSystemConfiguration(
			Class<T> clazz, Dictionary<String, Object> properties)
		throws ConfigurationException {

		_saveConfiguration(_getConfigurationPid(clazz), properties);
	}

	private void _deleteConfiguration(String pid)
		throws ConfigurationException {

		try {
			String pidFilter = StringBundler.concat(
				StringPool.OPEN_PARENTHESIS, Constants.SERVICE_PID,
				StringPool.EQUAL, pid, StringPool.CLOSE_PARENTHESIS);

			Configuration[] configurations =
				_configurationAdmin.listConfigurations(pidFilter);

			if (configurations != null) {
				configurations[0].delete();
			}
		}
		catch (InvalidSyntaxException | IOException exception) {
			throw new ConfigurationException(
				"Unable to delete configuration " + pid, exception);
		}
	}

	private void _deleteFactoryConfiguration(String filterString, String pid)
		throws ConfigurationException {

		try {
			Configuration configuration = _getFactoryConfiguration(
				filterString, pid);

			if (configuration != null) {
				configuration.delete();
			}
		}
		catch (IOException ioException) {
			throw new ConfigurationException(
				"Unable to delete factory configuration " + pid, ioException);
		}
	}

	private void _deleteGroupConfiguration(
			long companyId, long groupId, String pid)
		throws ConfigurationException {

		_deleteFactoryConfiguration(
			_getGroupScopedFilterString(companyId, groupId, pid), pid);
	}

	private String _getCompanyScopedFilterString(long companyId, String pid)
		throws ConfigurationException {

		try {
			Company company = _companyLocalService.getCompany(companyId);

			return ConfigurationFilterStringUtil.getCompanyScopedFilterString(
				companyId, pid, company.getWebId());
		}
		catch (PortalException portalException) {
			throw new ConfigurationException(
				"Unable to get company " + companyId, portalException);
		}
	}

	private String _getConfigurationPid(Class<?> clazz) {
		return _configurationPidClassValue.get(clazz);
	}

	private Configuration _getFactoryConfiguration(
			String filterString, String pid)
		throws ConfigurationException {

		try {
			Configuration[] configurations =
				_configurationAdmin.listConfigurations(filterString);

			if (configurations != null) {
				return configurations[0];
			}

			return null;
		}
		catch (InvalidSyntaxException | IOException exception) {
			throw new ConfigurationException(
				"Unable to retrieve factory configuration " + pid, exception);
		}
	}

	private String _getGroupScopedFilterString(
		long companyId, long groupId, String pid) {

		Group group = _groupLocalService.fetchGroup(groupId);

		return ConfigurationFilterStringUtil.getGroupScopedFilterString(
			companyId, groupId, pid,
			(group == null) ? null : group.getExternalReferenceCode());
	}

	private <T> String _getSettingsId(Class<T> clazz) {
		return _settingsIdClassValue.get(clazz);
	}

	private TypedSettings _getTypedSettings(Class<?> clazz, Settings settings) {
		if (_localizedClassValue.get(clazz)) {
			return new TypedSettings(settings);
		}

		return new TypedSettings(settings, Collections.emptyList());
	}

	private void _saveCompanyConfiguration(
			long companyId, String pid, Dictionary<String, Object> properties)
		throws ConfigurationException {

		String filterString = _getCompanyScopedFilterString(companyId, pid);

		properties.put(
			ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey(),
			companyId);

		_saveFactoryConfiguration(filterString, pid, properties);
	}

	private void _saveConfiguration(
			String pid, Dictionary<String, Object> properties)
		throws ConfigurationException {

		try {
			Configuration configuration = _configurationAdmin.getConfiguration(
				pid, StringPool.QUESTION);

			configuration.update(properties);
		}
		catch (IOException ioException) {
			throw new ConfigurationException(
				"Unable to save configuration " + pid, ioException);
		}
	}

	private void _saveFactoryConfiguration(
			String filterString, String pid,
			Dictionary<String, Object> properties)
		throws ConfigurationException {

		try {
			Configuration configuration = _getFactoryConfiguration(
				filterString, pid);

			if (configuration == null) {
				configuration = _configurationAdmin.createFactoryConfiguration(
					pid + ".scoped", StringPool.QUESTION);
			}

			configuration.update(properties);
		}
		catch (IOException ioException) {
			throw new ConfigurationException(
				"Unable to save factory configuration " + pid, ioException);
		}
	}

	private void _saveGroupConfiguration(
			long companyId, long groupId, String pid,
			Dictionary<String, Object> properties)
		throws ConfigurationException {

		String filterString = _getGroupScopedFilterString(
			companyId, groupId, pid);

		properties.put(
			ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey(),
			companyId);
		properties.put(
			ExtendedObjectClassDefinition.Scope.GROUP.getPropertyKey(),
			groupId);

		_saveFactoryConfiguration(filterString, pid, properties);
	}

	private static final ClassValue<String> _configurationPidClassValue =
		new ClassValue<String>() {

			@Override
			protected String computeValue(Class<?> clazz) {
				Meta.OCD ocd = clazz.getAnnotation(Meta.OCD.class);

				if (ocd == null) {
					return null;
				}

				return ocd.id();
			}

		};

	private static final ClassValue<Boolean> _localizedClassValue =
		new ClassValue<Boolean>() {

			@Override
			protected Boolean computeValue(Class<?> clazz) {
				for (Method method : clazz.getMethods()) {
					Class<?> returnType = method.getReturnType();

					if (returnType.equals(LocalizedValuesMap.class)) {
						return true;
					}
				}

				return false;
			}

		};

	private static final ClassValue<String> _settingsIdClassValue =
		new ClassValue<String>() {

			@Override
			protected String computeValue(Class<?> clazz) {
				String settingsId = null;

				ExtendedObjectClassDefinition eocd = clazz.getAnnotation(
					ExtendedObjectClassDefinition.class);

				if (eocd != null) {
					settingsId = eocd.settingsId();
				}

				if (Validator.isNull(settingsId)) {
					settingsId = _configurationPidClassValue.get(clazz);
				}

				return settingsId;
			}

		};

	@Reference
	private CompanyLocalService _companyLocalService;

	@Reference
	private ConfigurationAdmin _configurationAdmin;

	@Reference
	private GroupLocalService _groupLocalService;

}