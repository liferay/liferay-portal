/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.staged.model.repository;

import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.portal.kernel.util.ListUtil;

import java.util.List;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

/**
 * @author Daniel Kocsis
 */
public class StagedModelRepositoryRegistryUtil {

	public static List<StagedModelRepository<?>> getStagedModelRepositories() {
		return ListUtil.fromCollection(_serviceTrackerMap.values());
	}

	public static StagedModelRepository<?> getStagedModelRepository(
		String className) {

		return _serviceTrackerMap.getService(className);
	}

	private StagedModelRepositoryRegistryUtil() {
	}

	private static final ServiceTrackerMap<String, StagedModelRepository<?>>
		_serviceTrackerMap;

	static {
		Bundle bundle = FrameworkUtil.getBundle(
			StagedModelRepositoryRegistryUtil.class);

		_serviceTrackerMap = ServiceTrackerMapFactory.openSingleValueMap(
			bundle.getBundleContext(), StagedModelRepository.class,
			"model.class.name");
	}

}