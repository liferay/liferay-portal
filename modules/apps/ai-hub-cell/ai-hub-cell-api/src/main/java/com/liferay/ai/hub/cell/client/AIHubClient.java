/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.client;

import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;

/**
 * @author Stefano Motta
 */
public interface AIHubClient {

	public JSONObject getAIHubAgentDefinitionJSONObject(
			long companyId, String externalReferenceCode, String languageId)
		throws Exception;

	public JSONArray getAIHubAgentDefinitionsJSONArray(
			long companyId, String languageId)
		throws Exception;

	public boolean isAIHubCellConfigured(long companyId);

	public JSONObject postAIHubAgentInstanceAsServiceAccount(
			String aiHubAgentDefinitionExternalReferenceCode,
			boolean asynchronous, long companyId, JSONObject contextJSONObject,
			String portalURL, int timeout)
		throws Exception;

	public JSONObject postAIHubAgentInstanceAsUser(
			String aiHubAgentDefinitionExternalReferenceCode,
			boolean asynchronous, long companyId, JSONObject contextJSONObject,
			String portalURL, int timeout, long userId)
		throws Exception;

}