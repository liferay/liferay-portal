/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.editor.configuration;

import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.MapUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Dictionary;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceFactory;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Shuyang Zhou
 */
public class BaseEditorProviderTest {

	@Before
	public void setUp() {
		_baseEditorProvider = new BaseEditorProvider<TestEditorContributor>(
			TestEditorContributor.class) {
		};
	}

	@After
	public void tearDown() {
		_unregister();

		_baseEditorProvider.destroy();
	}

	@Test
	public void testVisitEditorContributors() {
		_testVisitEditorContributors();
		_testVisitEditorContributorsWithModifiedProperties();
	}

	private List<String> _getNames(
		String editorConfigKey, String editorName, String portletName) {

		List<String> names = new ArrayList<>();

		_baseEditorProvider.visitEditorContributors(
			testEditorContributor -> names.add(testEditorContributor.getName()),
			portletName, editorConfigKey, editorName);

		return names;
	}

	private ServiceRegistration<TestEditorContributor> _register(
		Dictionary<String, Object> properties,
		TestEditorContributor testEditorContributor) {

		ServiceRegistration<TestEditorContributor> serviceRegistration =
			_bundleContext.registerService(
				TestEditorContributor.class, testEditorContributor, properties);

		_serviceRegistrations.add(serviceRegistration);

		return serviceRegistration;
	}

	private void _testVisitEditorContributors() {
		_register(
			HashMapDictionaryBuilder.<String, Object>put(
				"editor.config.key", "C"
			).put(
				"editor.name", "E"
			).build(),
			new TestEditorContributor("CE"));
		_register(
			HashMapDictionaryBuilder.<String, Object>put(
				"editor.config.key", "C"
			).put(
				"editor.name", "E"
			).put(
				"jakarta.portlet.name", "P"
			).build(),
			new TestEditorContributor("PCE"));
		_register(
			HashMapDictionaryBuilder.<String, Object>put(
				"editor.config.key", "C"
			).put(
				"jakarta.portlet.name", "P"
			).build(),
			new TestEditorContributor("PC"));
		_register(
			HashMapDictionaryBuilder.<String, Object>put(
				"editor.name", "E"
			).put(
				"jakarta.portlet.name", "P"
			).build(),
			new TestEditorContributor("PE"));
		_register(
			HashMapDictionaryBuilder.<String, Object>put(
				"editor.name", "E"
			).put(
				"service.ranking", -10
			).build(),
			new TestEditorContributor("E-10"));
		_register(
			HashMapDictionaryBuilder.<String, Object>put(
				"editor.name", "E"
			).put(
				"service.ranking", 10
			).build(),
			new TestEditorContributor("E10"));
		_register(
			MapUtil.<String, Object>singletonDictionary(
				"jakarta.portlet.name", new String[] {"P", "P", "Q"}),
			new TestEditorContributor("P"));
		_register(
			MapUtil.singletonDictionary("editor.config.key", "C"),
			new TestEditorContributor("C1"));
		_register(
			MapUtil.singletonDictionary("editor.config.key", "C"),
			new TestEditorContributor("C2"));
		_register(
			MapUtil.singletonDictionary("editor.name", "E"),
			new TestEditorContributor("E0"));
		_register(
			MapUtil.singletonDictionary("editor.name", "X"),
			new TestEditorContributor("X"));
		_register(null, new TestEditorContributor("none"));

		Assert.assertEquals(
			Arrays.asList(
				"none", "E-10", "E0", "E10", "P", "C2", "C1", "PE", "CE", "PC",
				"PCE"),
			_getNames("C", "E", "P"));
		Assert.assertEquals(
			Arrays.asList("none", "E-10", "E0", "E10", "P", "PE"),
			_getNames(null, "E", "P"));
		Assert.assertEquals(
			Arrays.asList("none", "P"), _getNames(null, null, "Q"));
	}

	private void _testVisitEditorContributorsWithModifiedProperties() {
		_unregister();

		TestEditorContributor testEditorContributor =
			new PrototypeTestEditorContributor("modified");

		ServiceRegistration<TestEditorContributor> serviceRegistration =
			_bundleContext.registerService(
				TestEditorContributor.class, testEditorContributor,
				MapUtil.singletonDictionary("editor.name", "X"));

		try {
			Assert.assertEquals(
				Collections.emptyList(), _getNames("C", "E", "P"));

			serviceRegistration.setProperties(
				MapUtil.singletonDictionary("editor.config.key", "C"));

			Assert.assertEquals(
				Collections.singletonList("modified"),
				_getNames("C", "E", "P"));
			Assert.assertEquals(
				Collections.emptyList(), _getNames("D", "X", "P"));
		}
		finally {
			serviceRegistration.unregister();
		}

		Assert.assertEquals(Collections.emptyList(), _getNames("C", "E", "P"));
	}

	private void _unregister() {
		for (ServiceRegistration<TestEditorContributor> serviceRegistration :
				_serviceRegistrations) {

			serviceRegistration.unregister();
		}

		_serviceRegistrations.clear();
	}

	private BaseEditorProvider<TestEditorContributor> _baseEditorProvider;
	private final BundleContext _bundleContext =
		SystemBundleUtil.getBundleContext();
	private final List<ServiceRegistration<TestEditorContributor>>
		_serviceRegistrations = new ArrayList<>();

	private static class PrototypeTestEditorContributor
		extends TestEditorContributor
		implements ServiceFactory<TestEditorContributor> {

		@Override
		public TestEditorContributor getService(
			Bundle bundle,
			ServiceRegistration<TestEditorContributor> serviceRegistration) {

			return new PrototypeTestEditorContributor(getName());
		}

		@Override
		public void ungetService(
			Bundle bundle,
			ServiceRegistration<TestEditorContributor> serviceRegistration,
			TestEditorContributor testEditorContributor) {
		}

		private PrototypeTestEditorContributor(String name) {
			super(name);
		}

	}

	private static class TestEditorContributor {

		public String getName() {
			return _name;
		}

		private TestEditorContributor(String name) {
			_name = name;
		}

		private final String _name;

	}

}