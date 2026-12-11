/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.xml;

import com.liferay.petra.lang.HashUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.cache.PortalCache;
import com.liferay.portal.kernel.cache.PortalCacheHelperUtil;
import com.liferay.portal.kernel.cache.PortalCacheManagerNames;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.List;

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
		PortalCache<QNameKey, QName> portalCache =
			PortalCacheHolder._portalCache;

		QName qName = null;

		if (name != null) {
			qName = portalCache.get(new QNameKey(name, Namespace.NO_NAMESPACE));
		}
		else {
			name = StringPool.BLANK;
		}

		if (qName == null) {
			qName = new QName(name);

			qName.setDocumentFactory(_documentFactory);

			portalCache.put(new QNameKey(name, Namespace.NO_NAMESPACE), qName);
		}

		return qName;
	}

	@Override
	public QName get(String name, Namespace namespace) {
		PortalCache<QNameKey, QName> portalCache =
			PortalCacheHolder._portalCache;

		QName qName = null;

		if (name != null) {
			qName = portalCache.get(new QNameKey(name, namespace));
		}
		else {
			name = StringPool.BLANK;
		}

		if (qName == null) {
			qName = new QName(name, namespace);

			qName.setDocumentFactory(_documentFactory);

			portalCache.put(new QNameKey(name, namespace), qName);
		}

		return qName;
	}

	@Override
	public QName get(
		String localName, Namespace namespace, String qualifiedName) {

		PortalCache<QNameKey, QName> portalCache =
			PortalCacheHolder._portalCache;

		QName qName = null;

		if (localName != null) {
			qName = portalCache.get(new QNameKey(localName, namespace));
		}
		else {
			localName = StringPool.BLANK;
		}

		if (qName == null) {
			qName = new QName(localName, namespace, qualifiedName);

			qName.setDocumentFactory(_documentFactory);

			portalCache.put(new QNameKey(localName, namespace), qName);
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

		PortalCache<QNameKey, QName> portalCache =
			PortalCacheHolder._portalCache;

		for (QNameKey qNameKey : portalCache.getKeys()) {
			QName qName = portalCache.get(qNameKey);

			if (qName == null) {
				continue;
			}

			qNames.add(qName);
		}

		return qNames;
	}

	@Override
	public QName intern(QName qName) {
		return get(
			qName.getName(), qName.getNamespace(), qName.getQualifiedName());
	}

	private final DocumentFactory _documentFactory;

	private static class PortalCacheHolder {

		private static final PortalCache<QNameKey, QName> _portalCache =
			PortalCacheHelperUtil.getPortalCache(
				PortalCacheManagerNames.SINGLE_VM, QNameCache.class.getName());

	}

	private static class QNameKey implements Serializable {

		@Override
		public boolean equals(Object object) {
			QNameKey qNameKey = (QNameKey)object;

			if (qNameKey._name.equals(_name) &&
				qNameKey._namespace.equals(_namespace)) {

				return true;
			}

			return false;
		}

		@Override
		public int hashCode() {
			int hashCode = HashUtil.hash(0, _name);

			return HashUtil.hash(hashCode, _namespace);
		}

		private QNameKey(String name, Namespace namespace) {
			_name = name;
			_namespace = namespace;
		}

		private static final long serialVersionUID = 1L;

		private final String _name;
		private final Namespace _namespace;

	}

}