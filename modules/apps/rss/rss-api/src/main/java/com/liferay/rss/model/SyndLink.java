/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.rss.model;

/**
 * @author Shuyang Zhou
 */
public class SyndLink {

	public String getHref() {
		return _href;
	}

	public long getLength() {
		return _length;
	}

	public String getRel() {
		return _rel;
	}

	public String getType() {
		return _type;
	}

	public void setHref(String href) {
		_href = href;
	}

	public void setLength(long length) {
		_length = length;
	}

	public void setRel(String rel) {
		_rel = rel;
	}

	public void setType(String type) {
		_type = type;
	}

	private String _href;
	private long _length;
	private String _rel;
	private String _type;

}