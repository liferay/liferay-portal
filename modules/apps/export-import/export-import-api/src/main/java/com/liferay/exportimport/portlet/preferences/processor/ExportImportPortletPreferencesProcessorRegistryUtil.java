/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.portlet.preferences.processor;

import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.portal.kernel.util.ListUtil;

import java.util.List;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

/**
 * @author Máté Thurzó
 */
public class ExportImportPortletPreferencesProcessorRegistryUtil {

	public static ExportImportPortletPreferencesProcessor
		getExportImportPortletPreferencesProcessor(String portletName) {

		return _serviceTrackerMap.getService(portletName);
	}

	public static List<ExportImportPortletPreferencesProcessor>
		getExportImportPortletPreferencesProcessors() {

		return ListUtil.fromCollection(_serviceTrackerMap.values());
	}

	private ExportImportPortletPreferencesProcessorRegistryUtil() {
	}

	private static final ServiceTrackerMap
		<String, ExportImportPortletPreferencesProcessor> _serviceTrackerMap;

	static {
		Bundle bundle = FrameworkUtil.getBundle(
			ExportImportPortletPreferencesProcessorRegistryUtil.class);

		_serviceTrackerMap = ServiceTrackerMapFactory.openSingleValueMap(
			bundle.getBundleContext(),
			ExportImportPortletPreferencesProcessor.class,
			"jakarta.portlet.name");
	}

}