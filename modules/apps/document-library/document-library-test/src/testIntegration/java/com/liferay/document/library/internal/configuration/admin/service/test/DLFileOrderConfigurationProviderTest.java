/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.internal.configuration.admin.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.configuration.DLFileOrderConfigurationProvider;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionary;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Dictionary;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.service.cm.ManagedServiceFactory;

/**
 * @author Shuyang Zhou
 */
@RunWith(Arquillian.class)
public class DLFileOrderConfigurationProviderTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testGetGroupOrderByColumnAfterCompanyConfigurationDeletion()
		throws Exception {

		_withGroupConfiguration(
			"title", "asc",
			() -> {
				_withCompanyConfiguration(
					"size", "desc",
					() -> Assert.assertEquals(
						"title",
						_dlFileOrderConfigurationProvider.getGroupOrderByColumn(
							TestPropsValues.getGroupId())));

				Assert.assertEquals(
					"title",
					_dlFileOrderConfigurationProvider.getGroupOrderByColumn(
						TestPropsValues.getGroupId()));
			});
	}

	private HashMapDictionary<String, Object> _createDictionary(
		String orderByColumn, String sortBy) {

		return HashMapDictionaryBuilder.<String, Object>put(
			"orderByColumn", orderByColumn
		).put(
			"sortBy", sortBy
		).build();
	}

	private <E extends Exception> void _withCompanyConfiguration(
			String orderByColumn, String sortBy,
			UnsafeRunnable<E> unsafeRunnable)
		throws Exception {

		Dictionary<String, Object> properties = _createDictionary(
			orderByColumn, sortBy);

		properties.put("companyId", TestPropsValues.getCompanyId());

		_withConfiguration(properties, unsafeRunnable);
	}

	private <E extends Exception> void _withConfiguration(
			Dictionary<String, Object> properties,
			UnsafeRunnable<E> unsafeRunnable)
		throws Exception {

		String pid =
			"com.liferay.document.library.internal.configuration." +
				"DLFileOrderConfiguration.scoped~" +
					RandomTestUtil.randomString();

		try {
			_managedServiceFactory.updated(pid, properties);

			unsafeRunnable.run();
		}
		finally {
			_managedServiceFactory.deleted(pid);
		}
	}

	private <E extends Exception> void _withGroupConfiguration(
			String orderByColumn, String sortBy,
			UnsafeRunnable<E> unsafeRunnable)
		throws Exception {

		Dictionary<String, Object> properties = _createDictionary(
			orderByColumn, sortBy);

		properties.put("companyId", TestPropsValues.getCompanyId());
		properties.put("groupId", TestPropsValues.getGroupId());

		_withConfiguration(properties, unsafeRunnable);
	}

	@Inject
	private DLFileOrderConfigurationProvider _dlFileOrderConfigurationProvider;

	@Inject(
		filter = "component.name=com.liferay.document.library.internal.configuration.admin.service.DLFileOrderManagedServiceFactory"
	)
	private ManagedServiceFactory _managedServiceFactory;

}