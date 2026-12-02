/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag;

import com.liferay.blogs.model.BlogsEntry;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.journal.model.JournalArticle;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNCacheTagBuilder {

	public CDNCacheTagBuilder(String cacheTagNamespace) {
		_cacheTagNamespace = cacheTagNamespace;
	}

	public void add(String className, long classPK) {
		String prefix = _getPrefix(className);

		if (prefix == null) {
			return;
		}

		_cacheTags.add(
			StringBundler.concat(_cacheTagNamespace, prefix, classPK));
	}

	public void addCollection(long classNameId, long groupId) {
		_cacheTags.add(
			StringBundler.concat(
				_cacheTagNamespace, "l", groupId, "-", classNameId));
	}

	public void addOverflow(long groupId) {
		_cacheTags.add(StringBundler.concat(_cacheTagNamespace, "x", groupId));
	}

	public Set<String> build() {
		return _cacheTags;
	}

	public boolean hasPrefix(String className) {
		if (_getPrefix(className) != null) {
			return true;
		}

		return false;
	}

	private String _getPrefix(String className) {
		if (StringUtil.startsWith(
				className,
				ObjectDefinitionConstants.
					CLASS_NAME_PREFIX_CUSTOM_OBJECT_DEFINITION)) {

			return "o";
		}

		return _prefixes.get(className);
	}

	private static final Map<String, String> _prefixes = HashMapBuilder.put(
		BlogsEntry.class.getName(), "b"
	).put(
		Company.class.getName(), "c"
	).put(
		DLFileEntry.class.getName(), "d"
	).put(
		FileEntry.class.getName(), "d"
	).put(
		Group.class.getName(), "s"
	).put(
		JournalArticle.class.getName(), "wc"
	).put(
		Layout.class.getName(), "p"
	).build();

	private final String _cacheTagNamespace;
	private final Set<String> _cacheTags = new LinkedHashSet<>();

}