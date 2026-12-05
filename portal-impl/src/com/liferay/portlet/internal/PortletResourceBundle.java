/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portlet.internal;

import com.liferay.portal.kernel.model.PortletInfo;
import com.liferay.portal.kernel.util.AggregateResourceBundle;
import com.liferay.portal.kernel.util.JavaConstants;

import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;

/**
 * @author Brian Wing Shun Chan
 * @author Eduardo Lundgren
 * @author Shuyang Zhou
 */
public class PortletResourceBundle extends AggregateResourceBundle {

	public static Map<String, String> getPortletInfos(PortletInfo portletInfo) {
		if (portletInfo == null) {
			return Collections.emptyMap();
		}

		Map<String, String> portletInfos = new HashMap<>();

		String description = portletInfo.getDescription();

		if (description != null) {
			portletInfos.put(
				JavaConstants.JAKARTA_PORTLET_DESCRIPTION, description);
		}

		String keywords = portletInfo.getKeywords();

		if (keywords != null) {
			portletInfos.put(JavaConstants.JAKARTA_PORTLET_KEYWORDS, keywords);
		}

		String shortTitle = portletInfo.getShortTitle();

		if (shortTitle != null) {
			portletInfos.put(
				JavaConstants.JAKARTA_PORTLET_SHORT_TITLE, shortTitle);
		}

		String title = portletInfo.getTitle();

		if (title != null) {
			portletInfos.put(JavaConstants.JAKARTA_PORTLET_TITLE, title);
		}

		return portletInfos;
	}

	public PortletResourceBundle(
		ResourceBundle parentResourceBundle, Map<String, String> portletInfos) {

		super(_getResourceBundles(parentResourceBundle, portletInfos));

		_parentResourceBundle = parentResourceBundle;
		_portletInfos = portletInfos;
	}

	@Override
	public boolean containsKey(String key) {
		if (key == null) {
			throw new NullPointerException();
		}

		if (_portletInfos.containsKey(key)) {
			return true;
		}

		if (_parentResourceBundle != null) {
			return _parentResourceBundle.containsKey(key);
		}

		return false;
	}

	@Override
	protected Set<String> handleKeySet() {
		if (_parentResourceBundle == null) {
			return _portletInfos.keySet();
		}

		Set<String> keys = new HashSet<>(_parentResourceBundle.keySet());

		keys.addAll(_portletInfos.keySet());

		return keys;
	}

	private static ResourceBundle[] _getResourceBundles(
		ResourceBundle parentResourceBundle, Map<String, String> portletInfos) {

		ResourceBundle portletInfosResourceBundle = new ResourceBundle() {

			@Override
			public Enumeration<String> getKeys() {
				return Collections.enumeration(portletInfos.keySet());
			}

			@Override
			protected Object handleGetObject(String key) {
				return portletInfos.get(key);
			}

			@Override
			protected Set<String> handleKeySet() {
				return portletInfos.keySet();
			}

		};

		if (parentResourceBundle == null) {
			return new ResourceBundle[] {portletInfosResourceBundle};
		}

		return new ResourceBundle[] {
			parentResourceBundle, portletInfosResourceBundle
		};
	}

	private final ResourceBundle _parentResourceBundle;
	private final Map<String, String> _portletInfos;

}