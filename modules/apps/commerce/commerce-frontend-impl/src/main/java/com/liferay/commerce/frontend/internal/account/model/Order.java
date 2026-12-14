/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.frontend.internal.account.model;

/**
 * @author Alessio Antonio Rendina
 */
public class Order {

	public Order(
		long id, long accountId, String accountName, String purchaseOrderNumber,
		String lastEdit, String status, String addOrderLink) {

		this(
			accountId, addOrderLink, id, lastEdit, purchaseOrderNumber, status);

		_accountName = accountName;

		_success = true;
	}

	public Order(String[] errorMessages) {
		this(0, null, 0, null, null, null);

		_errorMessages = errorMessages;

		_success = false;
	}

	public long getAccountId() {
		return _accountId;
	}

	public String getAccountName() {
		return _accountName;
	}

	public String getAddOrderLink() {
		return _addOrderLink;
	}

	public String[] getErrorMessages() {
		return _errorMessages;
	}

	public long getId() {
		return _id;
	}

	public String getLastEdit() {
		return _lastEdit;
	}

	public String getPurchaseOrderNumber() {
		return _purchaseOrderNumber;
	}

	public String getStatus() {
		return _status;
	}

	public boolean getSuccess() {
		return _success;
	}

	public void setAccountName(String accountName) {
		_accountName = accountName;
	}

	public void setErrorMessages(String[] errorMessages) {
		_errorMessages = errorMessages;
	}

	public void setSuccess(boolean success) {
		_success = success;
	}

	private Order(
		long accountId, String addOrderLink, long id, String lastEdit,
		String purchaseOrderNumber, String status) {

		_accountId = accountId;
		_addOrderLink = addOrderLink;
		_id = id;
		_lastEdit = lastEdit;
		_purchaseOrderNumber = purchaseOrderNumber;
		_status = status;
	}

	private final long _accountId;
	private String _accountName;
	private final String _addOrderLink;
	private String[] _errorMessages;
	private final long _id;
	private final String _lastEdit;
	private final String _purchaseOrderNumber;
	private final String _status;
	private boolean _success;

}