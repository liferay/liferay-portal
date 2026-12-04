/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.taglib.form.navigator.internal.configuration;

import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.util.MapUtil;

import java.util.Dictionary;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.cm.ManagedServiceFactory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * @author Alejandro Tardín
 */
@Component(service = FormNavigatorEntryConfigurationRetriever.class)
public class FormNavigatorEntryConfigurationRetriever {

	public Set<String> getFormNavigatorEntryKeys(
		String formNavigatorId, String categoryKey, String context) {

		Set<String> formNavigatorEntryKeys = null;

		for (FormNavigatorEntryConfigurationParser
				formNavigatorEntryConfigurationParser :
					_formNavigatorEntryConfigurationParsers.values()) {

			if (!formNavigatorId.equals(
					formNavigatorEntryConfigurationParser.
						getFormNavigatorId())) {

				continue;
			}

			Set<String> currentFormNavigatorEntryKeys =
				formNavigatorEntryConfigurationParser.getFormNavigatorEntryKeys(
					categoryKey, context);

			if (currentFormNavigatorEntryKeys == null) {
				continue;
			}

			formNavigatorEntryKeys = currentFormNavigatorEntryKeys;
		}

		return formNavigatorEntryKeys;
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_serviceRegistration = bundleContext.registerService(
			ManagedServiceFactory.class,
			new FormNavigatorConfigurationManagedServiceFactory(),
			MapUtil.singletonDictionary(
				Constants.SERVICE_PID,
				FormNavigatorConfiguration.class.getName()));
	}

	@Deactivate
	protected void deactivate() {
		_serviceRegistration.unregister();
	}

	private final Map<String, FormNavigatorEntryConfigurationParser>
		_formNavigatorEntryConfigurationParsers = new ConcurrentHashMap<>();
	private ServiceRegistration<ManagedServiceFactory> _serviceRegistration;

	private class FormNavigatorConfigurationManagedServiceFactory
		implements ManagedServiceFactory {

		@Override
		public void deleted(String pid) {
			_formNavigatorEntryConfigurationParsers.remove(pid);
		}

		@Override
		public String getName() {
			return FormNavigatorConfiguration.class.getName();
		}

		@Override
		public void updated(String pid, Dictionary<String, ?> dictionary) {
			_formNavigatorEntryConfigurationParsers.put(
				pid,
				new FormNavigatorEntryConfigurationParser(
					ConfigurableUtil.createConfigurable(
						FormNavigatorConfiguration.class, dictionary)));
		}

	}

}