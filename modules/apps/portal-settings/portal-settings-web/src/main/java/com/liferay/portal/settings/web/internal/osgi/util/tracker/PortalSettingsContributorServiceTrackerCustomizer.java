/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.settings.web.internal.osgi.util.tracker;

import com.liferay.configuration.admin.constants.ConfigurationAdminPortletKeys;
import com.liferay.osgi.util.ServiceTrackerFactory;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.settings.portlet.action.PortalSettingsFormContributor;
import com.liferay.portal.settings.web.internal.portlet.action.DeletePortalSettingsFormMVCActionCommand;
import com.liferay.portal.settings.web.internal.portlet.action.SavePortalSettingsFormMVCActionCommand;

import java.util.Arrays;
import java.util.List;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.util.tracker.ServiceTracker;
import org.osgi.util.tracker.ServiceTrackerCustomizer;

/**
 * @author Michael C. Han
 */
@Component(service = {})
public class PortalSettingsContributorServiceTrackerCustomizer
	implements ServiceTrackerCustomizer
		<PortalSettingsFormContributor,
		 List<ServiceRegistration<MVCActionCommand>>> {

	@Override
	public List<ServiceRegistration<MVCActionCommand>> addingService(
		ServiceReference<PortalSettingsFormContributor> serviceReference) {

		PortalSettingsFormContributor portalSettingsFormContributor =
			_bundleContext.getService(serviceReference);

		return Arrays.asList(
			_registerMVCActionCommand(
				portalSettingsFormContributor.getDeleteMVCActionCommandName(),
				new DeletePortalSettingsFormMVCActionCommand(
					_portletPreferencesLocalService,
					portalSettingsFormContributor)),
			_registerMVCActionCommand(
				portalSettingsFormContributor.getSaveMVCActionCommandName(),
				new SavePortalSettingsFormMVCActionCommand(
					portalSettingsFormContributor)));
	}

	@Override
	public void modifiedService(
		ServiceReference<PortalSettingsFormContributor> serviceReference,
		List<ServiceRegistration<MVCActionCommand>> serviceRegistrations) {
	}

	@Override
	public void removedService(
		ServiceReference<PortalSettingsFormContributor> serviceReference,
		List<ServiceRegistration<MVCActionCommand>> serviceRegistrations) {

		for (ServiceRegistration<MVCActionCommand> serviceRegistration :
				serviceRegistrations) {

			serviceRegistration.unregister();
		}

		_bundleContext.ungetService(serviceReference);
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_bundleContext = bundleContext;

		_serviceTracker = ServiceTrackerFactory.open(
			bundleContext, PortalSettingsFormContributor.class, this);
	}

	@Deactivate
	protected void deactivate() {
		_serviceTracker.close();
	}

	private ServiceRegistration<MVCActionCommand> _registerMVCActionCommand(
		String mvcActionCommandName, MVCActionCommand mvcActionCommand) {

		return _bundleContext.registerService(
			MVCActionCommand.class, mvcActionCommand,
			HashMapDictionaryBuilder.<String, Object>put(
				"jakarta.portlet.name",
				ConfigurationAdminPortletKeys.INSTANCE_SETTINGS
			).put(
				"mvc.command.name", mvcActionCommandName
			).build());
	}

	private BundleContext _bundleContext;

	@Reference
	private PortletPreferencesLocalService _portletPreferencesLocalService;

	private ServiceTracker
		<PortalSettingsFormContributor,
		 List<ServiceRegistration<MVCActionCommand>>> _serviceTracker;

}