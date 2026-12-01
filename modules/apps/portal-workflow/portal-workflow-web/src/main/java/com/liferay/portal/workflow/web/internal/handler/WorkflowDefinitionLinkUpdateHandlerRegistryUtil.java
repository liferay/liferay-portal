/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.web.internal.handler;

import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.portal.workflow.definition.link.update.handler.WorkflowDefinitionLinkUpdateHandler;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

/**
 * @author Máté Thurzó
 */
public class WorkflowDefinitionLinkUpdateHandlerRegistryUtil {

	public static WorkflowDefinitionLinkUpdateHandler
		getWorkflowDefinitionLinkUpdateHandler(String modelClassName) {

		return _serviceTrackerMap.getService(modelClassName);
	}

	private WorkflowDefinitionLinkUpdateHandlerRegistryUtil() {
	}

	private static final ServiceTrackerMap
		<String, WorkflowDefinitionLinkUpdateHandler> _serviceTrackerMap;

	static {
		Bundle bundle = FrameworkUtil.getBundle(
			WorkflowDefinitionLinkUpdateHandlerRegistryUtil.class);

		_serviceTrackerMap = ServiceTrackerMapFactory.openSingleValueMap(
			bundle.getBundleContext(),
			WorkflowDefinitionLinkUpdateHandler.class, "model.class.name");
	}

}