/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.frontend.taglib.form.navigator.internal.configuration;

import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ProxyFactory;
import com.liferay.portal.kernel.util.ProxyUtil;

import java.util.Objects;

import org.junit.After;
import org.junit.Before;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.cm.ConfigurationException;
import org.osgi.service.cm.ManagedServiceFactory;

/**
 * @author Alejandro Tardín
 */
public abstract class BaseFormNavigatorEntryConfigurationRetrieverTestCase {

	@Before
	public void setUp() throws Exception {
		formNavigatorEntryConfigurationRetriever.activate(
			(BundleContext)ProxyUtil.newProxyInstance(
				BundleContext.class.getClassLoader(),
				new Class<?>[] {BundleContext.class},
				(proxy, method, args) -> {
					if (Objects.equals(method.getName(), "registerService")) {
						_managedServiceFactory = (ManagedServiceFactory)args[1];

						return ProxyFactory.newDummyInstance(
							ServiceRegistration.class);
					}

					return null;
				}));
	}

	@After
	public void tearDown() {
		formNavigatorEntryConfigurationRetriever.deactivate();
	}

	protected String createConfiguration(
			String formNavigatorId, String[] formNavigatorEntryKeys)
		throws ConfigurationException {

		String pid = RandomTestUtil.randomString();

		_managedServiceFactory.updated(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"formNavigatorEntryKeys", formNavigatorEntryKeys
			).put(
				"formNavigatorId", formNavigatorId
			).build());

		return pid;
	}

	protected void deleteConfiguration(String pid) {
		_managedServiceFactory.deleted(pid);
	}

	protected FormNavigatorEntryConfigurationRetriever
		formNavigatorEntryConfigurationRetriever =
			new FormNavigatorEntryConfigurationRetriever();

	private ManagedServiceFactory _managedServiceFactory;

}