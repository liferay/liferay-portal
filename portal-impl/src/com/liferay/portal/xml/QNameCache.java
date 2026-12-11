/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.xml;

import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.dom4j.DocumentFactory;
import org.dom4j.Namespace;
import org.dom4j.QName;

/**
 * @author Jorge Díaz
 */
public class QNameCache extends org.dom4j.tree.QNameCache {

	public QNameCache(DocumentFactory documentFactory) {
		super(documentFactory);

		_documentFactory = documentFactory;
	}

	@Override
	public QName get(String name) {
		QName qName = null;

		if (name != null) {
			qName = _noNamespaceCache.get(name);
		}
		else {
			name = StringPool.BLANK;
		}

		if (qName == null) {
			qName = new QName(name);

			qName.setDocumentFactory(_documentFactory);

			_noNamespaceCache.put(name, qName);
		}

		return qName;
	}

	@Override
	public QName get(String name, Namespace namespace) {
		Map<String, QName> map = _getNamespaceCache(namespace);

		QName qName = null;

		if (name != null) {
			qName = map.get(name);
		}
		else {
			name = StringPool.BLANK;
		}

		if (qName == null) {
			qName = new QName(name, namespace);

			qName.setDocumentFactory(_documentFactory);

			map.put(name, qName);
		}

		return qName;
	}

	@Override
	public QName get(
		String localName, Namespace namespace, String qualifiedName) {

		Map<String, QName> map = _getNamespaceCache(namespace);

		QName qName = null;

		if (localName != null) {
			qName = map.get(localName);
		}
		else {
			localName = StringPool.BLANK;
		}

		if (qName == null) {
			qName = new QName(localName, namespace, qualifiedName);

			qName.setDocumentFactory(_documentFactory);

			map.put(localName, qName);
		}

		return qName;
	}

	@Override
	public QName get(String qualifiedName, String uri) {
		int index = qualifiedName.indexOf(CharPool.COLON);

		if (index < 0) {
			return get(qualifiedName, Namespace.get(uri));
		}

		if (index == 0) {
			throw new IllegalArgumentException(
				"Qualified name cannot start with \":\"");
		}

		String name = qualifiedName.substring(index + 1);
		String prefix = qualifiedName.substring(0, index);

		return get(name, Namespace.get(prefix, uri));
	}

	@Override
	public List<QName> getQNames() {
		List<QName> qNames = new ArrayList<>();

		qNames.addAll(_noNamespaceCache.values());

		for (Map<String, QName> map : _namespaceCache.values()) {
			qNames.addAll(map.values());
		}

		return qNames;
	}

	@Override
	public QName intern(QName qName) {
		return get(
			qName.getName(), qName.getNamespace(), qName.getQualifiedName());
	}

	private Map<String, QName> _getNamespaceCache(Namespace namespace) {
		if (namespace == Namespace.NO_NAMESPACE) {
			return _noNamespaceCache;
		}

		Map<String, QName> map = null;

		if (namespace != null) {
			map = _namespaceCache.get(namespace);
		}

		if (map == null) {
			map = new ConcurrentHashMap<>();

			_namespaceCache.put(namespace, map);
		}

		return map;
	}

	private final DocumentFactory _documentFactory;
	private final Map<Namespace, Map<String, QName>> _namespaceCache =
		new ConcurrentHashMap<>();
	private final Map<String, QName> _noNamespaceCache =
		new ConcurrentHashMap<>();

}