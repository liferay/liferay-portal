/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.model;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * @author Matthew Kong
 */
public class DataSource {

	public String getAbout() {
		return _about;
	}

	public String getAuthScheme() {
		return _authScheme;
	}

	public Author getAuthor() {
		return _author;
	}

	public Map<String, Object> getConnectionTestResult() {
		return _connectionTestResult;
	}

	public Details getContactsSyncDetails() {
		return _contactsSyncDetails;
	}

	public Date getCreateDate() {
		if (_createDate == null) {
			return null;
		}

		return new Date(_createDate.getTime());
	}

	public Credentials getCredentials() {
		return _credentials;
	}

	public String getDescription() {
		return _description;
	}

	public List<DataSourceEntity> getEntities() {
		return _entities;
	}

	public String getFaroBackendSecuritySignature() {
		return _faroBackendSecuritySignature;
	}

	public String getId() {
		return _id;
	}

	public Map<String, String> getInputs() {
		return _inputs;
	}

	public ConfigChange getLastConfigChange() {
		return _lastConfigChange;
	}

	public Date getModifiedDate() {
		if (_modifiedDate == null) {
			return null;
		}

		return new Date(_modifiedDate.getTime());
	}

	public String getName() {
		return _name;
	}

	public Provider getProvider() {
		return _provider;
	}

	public Details getSitesSyncDetails() {
		return _sitesSyncDetails;
	}

	public String getState() {
		return _state;
	}

	public String getStateMessage() {
		return _stateMessage;
	}

	public String getStatus() {
		return _status;
	}

	public Event getSubjectOf() {
		return _subjectOf;
	}

	public String getUrl() {
		return _url;
	}

	public String getWorkspaceURL() {
		return _workspaceURL;
	}

	public void setAbout(String about) {
		_about = about;
	}

	public void setAuthScheme(String authScheme) {
		_authScheme = authScheme;
	}

	public void setAuthor(Author author) {
		_author = author;
	}

	public void setConnectionTestResult(
		Map<String, Object> connectionTestResult) {

		_connectionTestResult = connectionTestResult;
	}

	public void setContactsSyncDetails(Details contactsSyncDetails) {
		_contactsSyncDetails = contactsSyncDetails;
	}

	public void setCreateDate(Date createDate) {
		if (createDate != null) {
			_createDate = new Date(createDate.getTime());
		}
	}

	public void setCredentials(Credentials credentials) {
		_credentials = credentials;
	}

	public void setDescription(String description) {
		_description = description;
	}

	public void setEntities(List<DataSourceEntity> entities) {
		_entities = entities;
	}

	public void setFaroBackendSecuritySignature(
		String faroBackendSecuritySignature) {

		_faroBackendSecuritySignature = faroBackendSecuritySignature;
	}

	public void setId(String id) {
		_id = id;
	}

	public void setInputs(Map<String, String> inputs) {
		_inputs = inputs;
	}

	public void setLastConfigChange(ConfigChange lastConfigChange) {
		_lastConfigChange = lastConfigChange;
	}

	public void setModifiedDate(Date modifiedDate) {
		if (modifiedDate != null) {
			_modifiedDate = new Date(modifiedDate.getTime());
		}
	}

	public void setName(String name) {
		_name = name;
	}

	public void setProvider(Provider provider) {
		_provider = provider;
	}

	public void setSitesSyncDetails(Details sitesSyncDetails) {
		_sitesSyncDetails = sitesSyncDetails;
	}

	public void setState(String state) {
		_state = state;
	}

	public void setStateMessage(String stateMessage) {
		_stateMessage = stateMessage;
	}

	public void setStatus(String status) {
		_status = status;
	}

	public void setSubjectOf(Event subjectOf) {
		_subjectOf = subjectOf;
	}

	public void setUrl(String url) {
		_url = url;
	}

	public void setWorkspaceURL(String workspaceURL) {
		_workspaceURL = workspaceURL;
	}

	public static class ConfigChange {

		public Status getStatus() {
			return _status;
		}

		public String getTransactionId() {
			return _transactionId;
		}

		public void setStatus(Status status) {
			_status = status;
		}

		public void setTransactionId(String transactionId) {
			_transactionId = transactionId;
		}

		public enum Status {

			ERROR_RECEIVED, OK_RECEIVED, SENT

		}

		private Status _status;
		private String _transactionId;

	}

	public static class Details {

		public Boolean isSelected() {
			return _selected;
		}

		public void setSelected(Boolean selected) {
			_selected = selected;
		}

		private Boolean _selected;

	}

	public enum State {

		CONFIGURING, DELETE_ERROR, DISCONNECTED, IN_DELETION, READY

	}

	public enum Status {

		ACTIVE, INACTIVE

	}

	private String _about;
	private String _authScheme;
	private Author _author;
	private Map<String, Object> _connectionTestResult;
	private Details _contactsSyncDetails;
	private Date _createDate;
	private Credentials _credentials;
	private String _description;
	private List<DataSourceEntity> _entities;
	private String _faroBackendSecuritySignature;
	private String _id;
	private Map<String, String> _inputs;
	private ConfigChange _lastConfigChange;
	private Date _modifiedDate;
	private String _name;
	private Provider _provider;
	private Details _sitesSyncDetails;
	private String _state;
	private String _stateMessage;
	private String _status;
	private Event _subjectOf;
	private String _url;
	private String _workspaceURL;

}