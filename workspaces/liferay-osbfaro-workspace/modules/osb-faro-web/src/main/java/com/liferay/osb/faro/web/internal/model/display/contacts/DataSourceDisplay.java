/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.model.display.contacts;

import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.service.DLFileEntryLocalServiceUtil;
import com.liferay.osb.faro.engine.client.model.Credentials;
import com.liferay.osb.faro.engine.client.model.DataSource;
import com.liferay.osb.faro.engine.client.model.Event;
import com.liferay.osb.faro.engine.client.model.Provider;
import com.liferay.osb.faro.engine.client.model.provider.CSVProvider;
import com.liferay.osb.faro.engine.client.model.provider.LiferayProvider;
import com.liferay.osb.faro.web.internal.constants.FaroConstants;
import com.liferay.osb.faro.web.internal.model.display.main.FaroEntityDisplay;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.util.GetterUtil;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * @author Matthew Kong
 */
@SuppressWarnings({"FieldCanBeLocal", "UnusedDeclaration"})
public class DataSourceDisplay implements FaroEntityDisplay {

	public DataSourceDisplay(long groupId, DataSource dataSource) {
		_authScheme = dataSource.getAuthScheme();
		_connectionTestResult = dataSource.getConnectionTestResult();

		_credentials = dataSource.getCredentials();

		if (_credentials != null) {
			_credentials.clearPasswords();
		}

		_createDate = dataSource.getCreateDate();

		Boolean contactsSelected = null;

		if (dataSource.getContactsSyncDetails() != null) {
			DataSource.Details details = dataSource.getContactsSyncDetails();

			contactsSelected = details.isSelected();
		}

		_contactsSelected = contactsSelected;

		Boolean sitesSelected = null;

		if (dataSource.getSitesSyncDetails() != null) {
			DataSource.Details details = dataSource.getSitesSyncDetails();

			sitesSelected = details.isSelected();
		}

		_sitesSelected = sitesSelected;

		_disabled = false;
		_event = dataSource.getSubjectOf();
		_id = dataSource.getId();
		_name = dataSource.getName();

		_provider = dataSource.getProvider();

		_providerType = _provider.getType();

		String fileName = null;

		if (_providerType.equals(CSVProvider.TYPE)) {
			DLFileEntry dlFileEntry =
				DLFileEntryLocalServiceUtil.fetchFileEntry(groupId, 0, _id);

			if (dlFileEntry != null) {
				fileName = dlFileEntry.getDescription();
			}
		}

		_fileName = fileName;

		_state = dataSource.getState();
		_stateMessage = dataSource.getStateMessage();
		_status = dataSource.getStatus();
		_type = FaroConstants.TYPE_DATA_SOURCE;
		_url = dataSource.getUrl();
	}

	@Override
	public void addProperties(List<String> propertyNames) {
	}

	@Override
	public String getId() {
		return _id;
	}

	@Override
	public String getName() {
		return _name;
	}

	@Override
	public Map<String, Object> getProperties() {
		return Collections.emptyMap();
	}

	@Override
	public int getType() {
		return _type;
	}

	protected List<Long> getContainerIds(
		List<LiferayProvider.Container> containers) {

		return TransformUtil.transform(
			containers, container -> GetterUtil.getLong(container.getId()));
	}

	private final String _authScheme;
	private final Map<String, Object> _connectionTestResult;
	private final Boolean _contactsSelected;
	private final Date _createDate;
	private final Credentials _credentials;
	private final boolean _disabled;
	private final Event _event;
	private final String _fileName;
	private final String _id;
	private final String _name;
	private final Provider _provider;
	private final String _providerType;
	private final Boolean _sitesSelected;
	private final String _state;
	private final String _stateMessage;
	private final String _status;
	private final int _type;
	private final String _url;

}