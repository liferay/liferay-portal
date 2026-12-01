/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.content.processor;

import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.portal.kernel.util.ListUtil;

import java.util.List;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;

/**
 * @author Gergely Mathe
 * @author Máté Thurzó
 */
public class ExportImportContentProcessorRegistryUtil {

	public static ExportImportContentProcessor<String>
		getExportImportContentProcessor(String className) {

		return _modelClassNameServiceTrackerMap.getService(className);
	}

	public static ExportImportContentProcessor<String>
		getExportImportContentProcessorByContentProcessorType(
			String contentProcessorType) {

		return _contentProcessorTypeServiceTrackerMap.getService(
			contentProcessorType);
	}

	public static List<ExportImportContentProcessor<String>>
		getExportImportContentProcessors() {

		return ListUtil.fromCollection(
			_modelClassNameServiceTrackerMap.values());
	}

	private ExportImportContentProcessorRegistryUtil() {
	}

	private static final ServiceTrackerMap
		<String, ExportImportContentProcessor<String>>
			_contentProcessorTypeServiceTrackerMap;
	private static final ServiceTrackerMap
		<String, ExportImportContentProcessor<String>>
			_modelClassNameServiceTrackerMap;

	static {
		Bundle bundle = FrameworkUtil.getBundle(
			ExportImportContentProcessorRegistryUtil.class);

		BundleContext bundleContext = bundle.getBundleContext();

		_contentProcessorTypeServiceTrackerMap =
			ServiceTrackerMapFactory.openSingleValueMap(
				bundleContext, ExportImportContentProcessor.class,
				"content.processor.type");
		_modelClassNameServiceTrackerMap =
			ServiceTrackerMapFactory.openSingleValueMap(
				bundleContext, ExportImportContentProcessor.class,
				"model.class.name");
	}

}