/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.one.model;

import com.liferay.one.constants.JiraIssueConstants;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.ArrayUtil;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * @author Jenny Chen
 */
public class JiraSupportIssue {

	public JiraSupportIssue(JSONObject jsonObject) {
		this(jsonObject, StringPool.BLANK, StringPool.BLANK, StringPool.BLANK);
	}

	public JiraSupportIssue(JSONObject jsonObject, String ticketURL) {
		this(jsonObject, StringPool.BLANK, ticketURL, StringPool.BLANK);
	}

	public JiraSupportIssue(
		JSONObject jsonObject, String organizationId, String workspaceId) {

		this(jsonObject, organizationId, StringPool.BLANK, workspaceId);
	}

	public String getKey() {
		return _key;
	}

	public String[] getLabels() {
		return _labels;
	}

	public String getOrganizationId() {
		return _organizationId;
	}

	public String getStatus() {
		return _status;
	}

	public String getSummary() {
		return _summary;
	}

	public String getTicketURL() {
		return _ticketURL;
	}

	public String getWorkspaceId() {
		return _workspaceId;
	}

	public boolean isClosed() {
		return ArrayUtil.contains(JiraIssueConstants.STATUSES_CLOSED, _status);
	}

	public JSONObject toJSONObject() {
		return new JSONObject(
		).put(
			"link", getTicketURL()
		).put(
			"status", getStatus()
		).put(
			"subject", getSummary()
		).put(
			"ticketId", getKey()
		);
	}

	private JiraSupportIssue(
		JSONObject jsonObject, String organizationId, String ticketURL,
		String workspaceId) {

		_organizationId = organizationId;
		_ticketURL = ticketURL;
		_workspaceId = workspaceId;

		_key = jsonObject.getString("key");

		JSONObject fieldsJSONObject = jsonObject.getJSONObject("fields");

		JSONArray labelsJSONArray = fieldsJSONObject.optJSONArray(
			"labels", new JSONArray());

		List<String> labels = new ArrayList<>();

		for (int i = 0; i < labelsJSONArray.length(); i++) {
			labels.add(labelsJSONArray.getString(i));
		}

		_labels = labels.toArray(new String[0]);

		JSONObject statusJSONObject = fieldsJSONObject.optJSONObject(
			"status", new JSONObject());

		_status = statusJSONObject.optString("name");

		_summary = fieldsJSONObject.optString("summary");
	}

	private final String _key;
	private final String[] _labels;
	private final String _organizationId;
	private final String _status;
	private final String _summary;
	private final String _ticketURL;
	private final String _workspaceId;

}