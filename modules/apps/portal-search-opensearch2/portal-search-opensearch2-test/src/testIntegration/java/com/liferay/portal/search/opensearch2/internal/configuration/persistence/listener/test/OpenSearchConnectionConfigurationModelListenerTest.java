/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.opensearch2.internal.configuration.persistence.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListener;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListenerException;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.LocaleThreadLocal;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Dictionary;
import java.util.List;
import java.util.Locale;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Selena Aungst
 */
@RunWith(Arquillian.class)
public class OpenSearchConnectionConfigurationModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_locale = LocaleThreadLocal.getThemeDisplayLocale();

		LocaleThreadLocal.setThemeDisplayLocale(LocaleUtil.US);

		_connectionId = RandomTestUtil.randomString();

		_pid = ConfigurationTestUtil.createFactoryConfiguration(
			_FACTORY_PID, _createProperties(_connectionId));
	}

	@After
	public void tearDown() throws Exception {
		LocaleThreadLocal.setThemeDisplayLocale(_locale);

		ConfigurationTestUtil.deleteFactoryConfiguration(_pid, _FACTORY_PID);
	}

	@Test
	public void testOnBeforeSaveWithDuplicateConnectionId() {
		Class<?> clazz = _configurationModelListener.getClass();

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				clazz.getName(), LoggerTestUtil.ERROR)) {

			try {
				_configurationModelListener.onBeforeSave(
					RandomTestUtil.randomString(),
					_createProperties(_connectionId));

				Assert.fail();
			}
			catch (ConfigurationModelListenerException
						configurationModelListenerException) {

				Assert.assertEquals(
					"There is already a connection with the ID: " +
						_connectionId + ".",
					configurationModelListenerException.causeMessage);

				List<LogEntry> logEntries = logCapture.getLogEntries();

				LogEntry logEntry = logEntries.get(0);

				Assert.assertEquals(
					"There is already a connection with the ID: " +
						_connectionId,
					logEntry.getMessage());

				Assert.assertEquals(
					logEntries.toString(), 1, logEntries.size());
			}
		}
	}

	private Dictionary<String, Object> _createProperties(String connectionId) {
		return HashMapDictionaryBuilder.<String, Object>put(
			"active", false
		).put(
			"connectionId", connectionId
		).put(
			"networkHostAddresses",
			new String[] {"http://" + RandomTestUtil.randomString()}
		).build();
	}

	private static final String _FACTORY_PID =
		"com.liferay.portal.search.opensearch2.configuration." +
			"OpenSearchConnectionConfiguration";

	@Inject(
		filter = "model.class.name=com.liferay.portal.search.opensearch2.configuration.OpenSearchConnectionConfiguration"
	)
	private ConfigurationModelListener _configurationModelListener;

	private String _connectionId;
	private Locale _locale;
	private String _pid;

}