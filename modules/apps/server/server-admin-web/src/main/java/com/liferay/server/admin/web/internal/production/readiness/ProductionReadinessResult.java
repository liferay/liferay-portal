/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.server.admin.web.internal.production.readiness;

import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;

/**
 * @author Lily Chi
 */
public class ProductionReadinessResult {

	public String getCategory() {
		return _category;
	}

	public String getCurrentValue() {
		return _currentValue;
	}

	public String getKey() {
		return _key;
	}

	public String getMessageKey() {
		return _messageKey;
	}

	public Object[] getMessageParameters() {
		return _messageParameters;
	}

	public String getRecommendedValue() {
		return _recommendedValue;
	}

	public boolean isPass() {
		return _pass;
	}

	public static class Builder {

		public Builder(String category, String key, boolean pass) {
			_category = category;
			_key = key;
			_pass = pass;
		}

		public ProductionReadinessResult build() {
			return new ProductionReadinessResult(this);
		}

		public Builder currentValue(String currentValue) {
			_currentValue = currentValue;

			return this;
		}

		public Builder messageKeySuffix(String messageKeySuffix) {
			_messageKeySuffix = messageKeySuffix;

			return this;
		}

		public Builder messageParameters(Object... messageParameters) {
			_messageParameters = messageParameters;

			return this;
		}

		public Builder recommendedValue(String recommendedValue) {
			_recommendedValue = recommendedValue;

			return this;
		}

		private final String _category;
		private String _currentValue;
		private final String _key;
		private String _messageKeySuffix;
		private Object[] _messageParameters = new Object[0];
		private final boolean _pass;
		private String _recommendedValue;

	}

	private ProductionReadinessResult(Builder builder) {
		_category = builder._category;
		_currentValue = builder._currentValue;
		_key = builder._key;
		_messageParameters = builder._messageParameters;
		_pass = builder._pass;
		_recommendedValue = builder._recommendedValue;

		StringBundler sb = new StringBundler(6);

		sb.append("production-readiness-rule-");
		sb.append(_key);

		if (builder._messageKeySuffix != null) {
			sb.append(CharPool.DASH);
			sb.append(builder._messageKeySuffix);
		}

		sb.append(CharPool.DASH);
		sb.append(_pass ? "pass" : "fail");

		_messageKey = sb.toString();
	}

	private final String _category;
	private final String _currentValue;
	private final String _key;
	private final String _messageKey;
	private final Object[] _messageParameters;
	private final boolean _pass;
	private final String _recommendedValue;

}