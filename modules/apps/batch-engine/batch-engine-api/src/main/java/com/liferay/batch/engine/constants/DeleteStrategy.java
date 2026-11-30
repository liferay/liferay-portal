/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.engine.constants;

/**
 * @author Magdalena Jedraszak
 */
public enum DeleteStrategy {

	DELETE("DELETE"), DELETE_IF_EXISTS("DELETE_IF_EXISTS");

	public String getDBOperation() {
		return _dbOperation;
	}

	private DeleteStrategy(String dbOperation) {
		_dbOperation = dbOperation;
	}

	private final String _dbOperation;

}