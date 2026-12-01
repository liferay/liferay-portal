/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.web.internal.util;

import com.liferay.ai.hub.cell.client.AIHubCellClient;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;

/**
 * @author Stefano Motta
 */
public class AIHubAgentDefinitionServiceAccountUtil {

	public static String getExternalReferenceCode(
		String agentDefinitionExternalReferenceCode) {

		return "AI_HUB_AGENT_DEFINITION_" +
			agentDefinitionExternalReferenceCode;
	}

	public static boolean isEnabled(
		AIHubCellClient aiHubCellClient, long companyId) {

		if (FeatureFlagManagerUtil.isEnabled(companyId, "LPD-62272") &&
			FeatureFlagManagerUtil.isEnabled(companyId, "LPD-108682") &&
			aiHubCellClient.isAIHubCellConfigured(companyId)) {

			return true;
		}

		return false;
	}

}