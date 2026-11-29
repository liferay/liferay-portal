/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.rss.model;

/**
 * @author Shuyang Zhou
 */
public class SyndEnclosure {

	public long getLength() {
		return _length;
	}

	public String getType() {
		return _type;
	}

	public String getUrl() {
		return _url;
	}

	public void setLength(long length) {
		_length = length;
	}

	public void setType(String type) {
		_type = type;
	}

	public void setUrl(String url) {
		_url = url;
	}

	private long _length;
	private String _type;
	private String _url;

}