/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.xml;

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

		namespaceCache = new ConcurrentHashMap<>();
		noNamespaceCache = new ConcurrentHashMap<>();
	}

	@Override
	public QName get(String name) {
		QName qName = null;

		if (name != null) {
			qName = noNamespaceCache.get(name);
		}
		else {
			name = "";
		}

		if (qName == null) {
			qName = new QName(name);

			qName.setDocumentFactory(_documentFactory);

			noNamespaceCache.put(name, qName);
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
			name = "";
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
			localName = "";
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
		int index = qualifiedName.indexOf(':');

		if (index < 0) {
			return get(qualifiedName, Namespace.get(uri));
		}
		else if (index == 0) {
			throw new IllegalArgumentException(
				"Qualified name cannot start with ':'");
		}

		String name = qualifiedName.substring(index + 1);
		String prefix = qualifiedName.substring(0, index);

		return get(name, Namespace.get(prefix, uri));
	}

	@Override
	public List<QName> getQNames() {
		List<QName> qNames = new ArrayList<>();

		synchronized (noNamespaceCache) {
			qNames.addAll(noNamespaceCache.values());
		}

		synchronized (namespaceCache) {
			for (Map<String, QName> map : namespaceCache.values()) {
				qNames.addAll(map.values());
			}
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
			return noNamespaceCache;
		}

		Map<String, QName> map = null;

		if (namespace != null) {
			map = namespaceCache.get(namespace);
		}

		if (map == null) {
			map = new ConcurrentHashMap<>();

			namespaceCache.put(namespace, map);
		}

		return map;
	}

	private final DocumentFactory _documentFactory;

}