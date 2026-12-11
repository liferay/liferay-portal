/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.xml;

import com.liferay.portal.kernel.cache.PortalCache;
import com.liferay.portal.kernel.cache.PortalCacheHelperUtil;
import com.liferay.portal.kernel.cache.PortalCacheManagerNames;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.tools.ToolDependencies;

import java.util.Collections;
import java.util.List;

import org.dom4j.Namespace;
import org.dom4j.QName;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Tina Tian
 */
public class QNameCacheTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		ToolDependencies.wireCaches();

		_portalCache = PortalCacheHelperUtil.getPortalCache(
			PortalCacheManagerNames.SINGLE_VM, QNameCache.class.getName());

		_portalCache.removeAll();

		_qNameCache = new QNameCache(DocumentFactory.getInstance());
	}

	@Test
	public void testGetQNames() {
		Assert.assertEquals(Collections.emptyList(), _qNameCache.getQNames());

		QName qName1 = _qNameCache.get(StringUtil.randomId());
		QName qName2 = _qNameCache.get(
			StringUtil.randomId(),
			Namespace.get(
				StringUtil.randomId(), RandomTestUtil.randomString()));

		List<QName> qNames = _qNameCache.getQNames();

		Assert.assertTrue(qNames.contains(qName1));
		Assert.assertTrue(qNames.contains(qName2));
		Assert.assertEquals(qNames.toString(), 2, qNames.size());

		_portalCache.removeAll();

		Assert.assertEquals(Collections.emptyList(), _qNameCache.getQNames());
	}

	@Test
	public void testGetWithLocalNameAndNamespaceAndQualifiedName() {
		String localName = StringUtil.randomId();
		Namespace namespace = Namespace.get(
			StringUtil.randomId(), RandomTestUtil.randomString());

		String qualifiedName = namespace.getPrefix() + ":" + localName;

		QName qName = _qNameCache.get(localName, namespace, qualifiedName);

		Assert.assertSame(
			DocumentFactory.getInstance(), qName.getDocumentFactory());
		Assert.assertEquals(localName, qName.getName());
		Assert.assertSame(namespace, qName.getNamespace());
		Assert.assertEquals(qualifiedName, qName.getQualifiedName());

		Assert.assertSame(
			qName, _qNameCache.get(localName, namespace, qualifiedName));

		_portalCache.removeAll();

		QName newQName = _qNameCache.get(localName, namespace, qualifiedName);

		Assert.assertEquals(qName, newQName);
		Assert.assertNotSame(qName, newQName);
	}

	@Test
	public void testGetWithName() {
		String name = StringUtil.randomId();

		QName qName = _qNameCache.get(name);

		Assert.assertSame(
			DocumentFactory.getInstance(), qName.getDocumentFactory());
		Assert.assertEquals(name, qName.getName());
		Assert.assertSame(Namespace.NO_NAMESPACE, qName.getNamespace());

		Assert.assertSame(qName, _qNameCache.get(name));

		_portalCache.removeAll();

		QName newQName = _qNameCache.get(name);

		Assert.assertEquals(qName, newQName);
		Assert.assertNotSame(qName, newQName);
	}

	@Test
	public void testGetWithNameAndNamespace() {
		String name = StringUtil.randomId();
		Namespace namespace = Namespace.get(
			StringUtil.randomId(), RandomTestUtil.randomString());

		QName qName = _qNameCache.get(name, namespace);

		Assert.assertSame(
			DocumentFactory.getInstance(), qName.getDocumentFactory());
		Assert.assertEquals(name, qName.getName());
		Assert.assertSame(namespace, qName.getNamespace());

		Assert.assertSame(qName, _qNameCache.get(name, namespace));

		Assert.assertNotSame(qName, _qNameCache.get(name));
		Assert.assertNotSame(
			qName,
			_qNameCache.get(
				name,
				Namespace.get(StringUtil.randomId(), namespace.getURI())));

		_portalCache.removeAll();

		QName newQName = _qNameCache.get(name, namespace);

		Assert.assertEquals(qName, newQName);
		Assert.assertNotSame(qName, newQName);
	}

	@Test
	public void testGetWithQualifiedNameAndURI() {
		String localName = StringUtil.randomId();
		String prefix = StringUtil.randomId();
		String uri = RandomTestUtil.randomString();

		QName qName = _qNameCache.get(prefix + ":" + localName, uri);

		Assert.assertSame(
			DocumentFactory.getInstance(), qName.getDocumentFactory());
		Assert.assertEquals(localName, qName.getName());
		Assert.assertEquals(Namespace.get(prefix, uri), qName.getNamespace());

		Assert.assertSame(
			qName, _qNameCache.get(prefix + ":" + localName, uri));

		QName noPrefixQName = _qNameCache.get(localName, uri);

		Assert.assertEquals(localName, noPrefixQName.getName());
		Assert.assertEquals(Namespace.get(uri), noPrefixQName.getNamespace());

		Assert.assertNotSame(qName, noPrefixQName);
		Assert.assertSame(noPrefixQName, _qNameCache.get(localName, uri));

		_portalCache.removeAll();

		QName newQName = _qNameCache.get(prefix + ":" + localName, uri);

		Assert.assertEquals(qName, newQName);
		Assert.assertNotSame(qName, newQName);

		try {
			_qNameCache.get(":" + localName, uri);

			Assert.fail();
		}
		catch (IllegalArgumentException illegalArgumentException) {
			Assert.assertEquals(
				"Qualified name cannot start with \":\"",
				illegalArgumentException.getMessage());
		}
	}

	private PortalCache<?, ?> _portalCache;
	private QNameCache _qNameCache;

}