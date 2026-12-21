/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.opensearch2.internal.configuration.admin.definition;

import com.liferay.configuration.admin.definition.ConfigurationFieldOptionsProvider;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.search.opensearch2.internal.connection.OpenSearchConnection;
import com.liferay.portal.search.opensearch2.internal.connection.OpenSearchConnectionsHolder;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Selena Aungst
 */
public class ConnectionIdConfigurationFieldOptionsProviderTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetOptionsWithInactiveConnection() {
		ConfigurationFieldOptionsProvider configurationFieldOptionsProvider =
			new ConnectionIdConfigurationFieldOptionsProvider();

		OpenSearchConnectionsHolder openSearchConnectionsHolder = Mockito.mock(
			OpenSearchConnectionsHolder.class);

		ReflectionTestUtil.setFieldValue(
			configurationFieldOptionsProvider, "_openSearchConnectionsHolder",
			openSearchConnectionsHolder);

		String connectionId = RandomTestUtil.randomString();

		Mockito.when(
			openSearchConnectionsHolder.getOpenSearchConnections()
		).thenReturn(
			Arrays.asList(
				new OpenSearchConnection.Builder(
				).active(
					true
				).connectionId(
					connectionId
				).build(),
				new OpenSearchConnection.Builder(
				).active(
					false
				).connectionId(
					RandomTestUtil.randomString()
				).build())
		);

		List<ConfigurationFieldOptionsProvider.Option> options =
			configurationFieldOptionsProvider.getOptions();

		ConfigurationFieldOptionsProvider.Option option = options.get(0);

		Assert.assertEquals(connectionId, option.getValue());

		Assert.assertEquals(options.toString(), 1, options.size());
	}

}