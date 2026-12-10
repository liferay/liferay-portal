/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cookies.internal.configuration.persistence.listener;

import com.liferay.cookies.configuration.CookiesPreferenceHandlingConfiguration;
import com.liferay.cookies.constants.CookiesPreferenceHandlingConfigurationConstants;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListener;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListenerException;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ResourceBundleUtil;
import com.liferay.portal.kernel.util.Validator;

import java.util.Dictionary;

import org.osgi.service.component.annotations.Component;

/**
 * @author Christian Moura
 */
@Component(
	property = "model.class.name=com.liferay.cookies.configuration.CookiesPreferenceHandlingConfiguration",
	service = ConfigurationModelListener.class
)
public class CookiesPreferenceHandlingConfigurationModelListener
	implements ConfigurationModelListener {

	@Override
	public void onBeforeSave(String pid, Dictionary<String, Object> properties)
		throws ConfigurationModelListenerException {

		String floatingIcon = (String)properties.get("floatingIcon");

		if (Validator.isBlank(floatingIcon) ||
			ArrayUtil.contains(
				CookiesPreferenceHandlingConfigurationConstants.FLOATING_ICONS,
				floatingIcon)) {

			return;
		}

		throw new ConfigurationModelListenerException(
			ResourceBundleUtil.getString(
				ResourceBundleUtil.getModuleAndPortalResourceBundle(
					LocaleUtil.getMostRelevantLocale(), getClass()),
				"please-enter-a-valid-value"),
			CookiesPreferenceHandlingConfiguration.class, getClass(),
			properties);
	}

}