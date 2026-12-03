/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag;

import com.liferay.cdn.info.item.provider.InfoItemCDNCacheTagProvider;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.util.HashMapBuilder;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNCacheTagBuilder {

	public CDNCacheTagBuilder(
		String cacheTagNamespace,
		InfoItemServiceRegistry infoItemServiceRegistry,
		InfoSearchClassMapperRegistry infoSearchClassMapperRegistry) {

		_cacheTagNamespace = cacheTagNamespace;
		_infoItemServiceRegistry = infoItemServiceRegistry;
		_infoSearchClassMapperRegistry = infoSearchClassMapperRegistry;
	}

	public void add(String className, long classPK) {
		String cacheTag = get(className, classPK);

		if (cacheTag == null) {
			return;
		}

		_cacheTags.add(cacheTag);
	}

	public Set<String> build() {
		return _cacheTags;
	}

	public String get(String className, long classPK) {
		String fixedCacheTagPrefix = _fixedCacheTagPrefixes.get(className);

		if (fixedCacheTagPrefix != null) {
			return StringBundler.concat(
				_cacheTagNamespace, fixedCacheTagPrefix, classPK);
		}

		InfoItemCDNCacheTagProvider<?> infoItemCDNCacheTagProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemCDNCacheTagProvider.class,
				_infoSearchClassMapperRegistry.getClassName(className));

		if (infoItemCDNCacheTagProvider == null) {
			return null;
		}

		return infoItemCDNCacheTagProvider.getCacheTag(
			_cacheTagNamespace, classPK);
	}

	private static final Map<String, String> _fixedCacheTagPrefixes =
		HashMapBuilder.put(
			Company.class.getName(), "company"
		).put(
			Group.class.getName(), "group"
		).build();

	private final String _cacheTagNamespace;
	private final Set<String> _cacheTags = new LinkedHashSet<>();
	private final InfoItemServiceRegistry _infoItemServiceRegistry;
	private final InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;

}