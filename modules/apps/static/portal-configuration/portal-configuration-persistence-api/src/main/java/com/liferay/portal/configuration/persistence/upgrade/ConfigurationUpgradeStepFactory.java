/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.configuration.persistence.upgrade;

import com.liferay.portal.kernel.upgrade.UpgradeStep;

import java.util.Dictionary;
import java.util.function.Consumer;

import org.osgi.annotation.versioning.ProviderType;

/**
 * @author Preston Crary
 */
@ProviderType
public interface ConfigurationUpgradeStepFactory {

	public UpgradeStep createUpgradeStep(String oldPid, String newPid);

	public UpgradeStep createUpgradeStep(
		String oldPid, String newPid,
		Consumer<Dictionary<String, Object>> consumer);

}