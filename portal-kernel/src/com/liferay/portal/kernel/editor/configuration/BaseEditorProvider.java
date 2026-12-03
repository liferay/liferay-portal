/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.editor.configuration;

import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import org.osgi.framework.ServiceReference;

/**
 * @author Sergio González
 * @author Preston Crary
 */
public abstract class BaseEditorProvider<T> {

	public BaseEditorProvider(Class<T> editorContributorClass) {
		_serviceTrackerMap = ServiceTrackerMapFactory.openMultiValueMap(
			SystemBundleUtil.getBundleContext(), editorContributorClass, null,
			(serviceReference, emitter) -> {
				Set<String> editorNames = _getNames(
					"editor.name", serviceReference);
				Set<String> portletNames = _getNames(
					"jakarta.portlet.name", serviceReference);

				for (String editorConfigKey :
						_getNames("editor.config.key", serviceReference)) {

					for (String editorName : editorNames) {
						for (String portletName : portletNames) {
							emitter.emit(
								StringBundler.concat(
									editorConfigKey, StringPool.POUND,
									editorName, StringPool.POUND, portletName));
						}
					}
				}
			},
			Comparator.naturalOrder());
	}

	public void destroy() {
		_serviceTrackerMap.close();
	}

	protected void visitEditorContributors(
		Consumer<T> consumer, String portletName, String editorConfigKey,
		String editorName) {

		_visitEditorContributors(
			consumer, StringPool.STAR, StringPool.STAR, StringPool.STAR);
		_visitEditorContributors(
			consumer, StringPool.STAR, editorName, StringPool.STAR);
		_visitEditorContributors(
			consumer, StringPool.STAR, StringPool.STAR, portletName);
		_visitEditorContributors(
			consumer, editorConfigKey, StringPool.STAR, StringPool.STAR);
		_visitEditorContributors(
			consumer, StringPool.STAR, editorName, portletName);
		_visitEditorContributors(
			consumer, editorConfigKey, editorName, StringPool.STAR);
		_visitEditorContributors(
			consumer, editorConfigKey, StringPool.STAR, portletName);
		_visitEditorContributors(
			consumer, editorConfigKey, editorName, portletName);
	}

	private Set<String> _getNames(
		String propertyKey, ServiceReference<?> serviceReference) {

		List<String> names = StringUtil.asList(
			serviceReference.getProperty(propertyKey));

		if (names.isEmpty()) {
			return Collections.singleton(StringPool.STAR);
		}

		return new HashSet<>(names);
	}

	private void _visitEditorContributors(
		Consumer<T> consumer, String editorConfigKey, String editorName,
		String portletName) {

		if ((editorConfigKey == null) || (editorName == null) ||
			(portletName == null)) {

			return;
		}

		List<T> editorContributors = _serviceTrackerMap.getService(
			StringBundler.concat(
				editorConfigKey, StringPool.POUND, editorName, StringPool.POUND,
				portletName));

		if (editorContributors != null) {
			editorContributors.forEach(consumer);
		}
	}

	private final ServiceTrackerMap<String, List<T>> _serviceTrackerMap;

}