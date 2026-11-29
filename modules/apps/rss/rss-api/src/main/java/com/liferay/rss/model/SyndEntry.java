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
public class SyndEntry {

	public String getAuthor() {
		return _author;
	}

	public SyndContent getDescription() {
		return _description;
	}

	public List<SyndEnclosure> getEnclosures() {
		return _syndEnclosures;
	}

	public String getLink() {
		return _link;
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

	public Date getUpdatedDate() {
		return _updatedDate;
	}

	public String getUri() {
		return _uri;
	}

	public void setAuthor(String author) {
		_author = author;
	}

	public void setDescription(SyndContent description) {
		_description = description;
	}

	public void setEnclosures(List<SyndEnclosure> syndEnclosures) {
		_syndEnclosures = syndEnclosures;
	}

	public void setLink(String link) {
		_link = link;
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

	public void setUpdatedDate(Date updatedDate) {
		_updatedDate = updatedDate;
	}

	public void setUri(String uri) {
		_uri = uri;
	}

	private String _author;
	private SyndContent _description;
	private String _link;
	private Date _publishedDate;
	private List<SyndEnclosure> _syndEnclosures;
	private List<SyndLink> _syndLinks;
	private String _title;
	private Date _updatedDate;
	private String _uri;

}