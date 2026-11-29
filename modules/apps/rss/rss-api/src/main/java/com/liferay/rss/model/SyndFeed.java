/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.rss.model;

import java.util.Date;
import java.util.List;

/**
 * @author Shuyang Zhou
 */
public class SyndFeed {

	public String getDescription() {
		return _description;
	}

	public List<SyndEntry> getEntries() {
		return _syndEntries;
	}

	public String getFeedType() {
		return _feedType;
	}

	public List<SyndLink> getLinks() {
		return _syndLinks;
	}

	public Date getPublishedDate() {
		return _publishedDate;
	}

	public String getTitle() {
		return _title;
	}

	public String getUri() {
		return _uri;
	}

	public void setDescription(String description) {
		_description = description;
	}

	public void setEntries(List<SyndEntry> syndEntries) {
		_syndEntries = syndEntries;
	}

	public void setFeedType(String feedType) {
		_feedType = feedType;
	}

	public void setLinks(List<SyndLink> syndLinks) {
		_syndLinks = syndLinks;
	}

	public void setPublishedDate(Date publishedDate) {
		_publishedDate = publishedDate;
	}

	public void setTitle(String title) {
		_title = title;
	}

	public void setUri(String uri) {
		_uri = uri;
	}

	private String _description;
	private String _feedType;
	private Date _publishedDate;
	private List<SyndEntry> _syndEntries;
	private List<SyndLink> _syndLinks;
	private String _title;
	private String _uri;

}