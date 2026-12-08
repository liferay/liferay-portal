/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.event.generators.util;

import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class AttributesBuilderTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testAdd() {
		AttributesBuilder attributesBuilder = new AttributesBuilder(
			new TestBean(true, "VARCHAR", "newName"),
			new TestBean(false, "LONG", "oldName"));

		attributesBuilder.add("active");
		attributesBuilder.add("DBType");

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				AttributesBuilder.class.getName(), LoggerTestUtil.ERROR)) {

			attributesBuilder.add("missing");

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Unable to find a getter for missing in " +
					TestBean.class.getName(),
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 2, logEntries.size());
		}

		attributesBuilder.add("name");

		List<Attribute> attributes = attributesBuilder.getAttributes();

		_assertAttribute(attributes.get(0), "active", "true", "false");
		_assertAttribute(attributes.get(1), "DBType", "VARCHAR", "LONG");
		_assertAttribute(attributes.get(2), "name", "newName", "oldName");

		Assert.assertEquals(attributes.toString(), 3, attributes.size());
	}

	public static class TestBean {

		public TestBean(boolean active, String dbType, String name) {
			_active = active;
			_dbType = dbType;
			_name = name;
		}

		public String getDBType() {
			return _dbType;
		}

		public String getName() {
			return _name;
		}

		public boolean isActive() {
			return _active;
		}

		private final boolean _active;
		private final String _dbType;
		private final String _name;

	}

	private void _assertAttribute(
		Attribute attribute, String name, String newValue, String oldValue) {

		Assert.assertEquals(name, attribute.getName());
		Assert.assertEquals(newValue, attribute.getNewValue());
		Assert.assertEquals(oldValue, attribute.getOldValue());
	}

}