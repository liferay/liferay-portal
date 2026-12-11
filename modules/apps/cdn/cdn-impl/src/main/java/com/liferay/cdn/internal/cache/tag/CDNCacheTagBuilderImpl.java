/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.cache.tag;

import com.liferay.cdn.cache.tag.CDNCacheTagBuilder;
import com.liferay.cdn.cache.tag.provider.ClassedModelCDNCacheTagProvider;
import com.liferay.cdn.info.item.provider.InfoItemCDNCacheTagProvider;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.util.HashMapBuilder;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * @author Gianmarco Brunialti Masera
 */
public class CDNCacheTagBuilderImpl implements CDNCacheTagBuilder {

	public CDNCacheTagBuilderImpl(
		Function<String, ClassedModelCDNCacheTagProvider>
			classedModelCDNCacheTagProviderFunction,
		InfoItemServiceRegistry infoItemServiceRegistry,
		InfoSearchClassMapperRegistry infoSearchClassMapperRegistry,
		String namespace) {

		_classedModelCDNCacheTagProviderFunction =
			classedModelCDNCacheTagProviderFunction;
		_infoItemServiceRegistry = infoItemServiceRegistry;
		_infoSearchClassMapperRegistry = infoSearchClassMapperRegistry;
		_namespace = namespace;
	}

	@Override
	public void add(String cacheTag) {
		_cacheTags.add(_namespace + cacheTag);
	}

	@Override
	public void add(String className, long classPK) {
		String cacheTag = get(className, classPK);

		if (cacheTag == null) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					StringBundler.concat(
						"No CDN cache tag was resolved for ", className, " ",
						classPK));
			}

			return;
		}

		_cacheTags.add(cacheTag);
	}

	public Set<String> build() {
		return Collections.unmodifiableSet(_cacheTags);
	}

	public String get(String className, long classPK) {
		String fixedPrefix = _fixedPrefixes.get(className);

		if (fixedPrefix != null) {
			return StringBundler.concat(_namespace, fixedPrefix, classPK);
		}

		ClassedModelCDNCacheTagProvider classedModelCDNCacheTagProvider =
			_classedModelCDNCacheTagProviderFunction.apply(className);

		if (classedModelCDNCacheTagProvider != null) {
			return classedModelCDNCacheTagProvider.get(classPK, _namespace);
		}

		InfoItemCDNCacheTagProvider<?> infoItemCDNCacheTagProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemCDNCacheTagProvider.class,
				_infoSearchClassMapperRegistry.getClassName(className));

		if (infoItemCDNCacheTagProvider == null) {
			return null;
		}

		return infoItemCDNCacheTagProvider.get(classPK, _namespace);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CDNCacheTagBuilderImpl.class);

	private static final Map<String, String> _fixedPrefixes =
		HashMapBuilder.put(
			Company.class.getName(), "company"
		).put(
			Group.class.getName(), "group"
		).build();

	private final Set<String> _cacheTags = new LinkedHashSet<>();
	private final Function<String, ClassedModelCDNCacheTagProvider>
		_classedModelCDNCacheTagProviderFunction;
	private final InfoItemServiceRegistry _infoItemServiceRegistry;
	private final InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;
	private final String _namespace;

}
