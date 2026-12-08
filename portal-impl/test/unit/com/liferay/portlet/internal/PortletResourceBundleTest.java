/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portlet.internal;

import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.ResourceBundleUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;
import java.util.Enumeration;
import java.util.ListResourceBundle;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class PortletResourceBundleTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetString() {
		PortletResourceBundle portletResourceBundle = new PortletResourceBundle(
			new ListResourceBundle() {

				@Override
				protected Object[][] getContents() {
					return new Object[][] {
						{"keyA", "valueA"},
						{JavaConstants.JAKARTA_PORTLET_TITLE, "parentTitle"}
					};
				}

			},
			HashMapBuilder.put(
				JavaConstants.JAKARTA_PORTLET_SHORT_TITLE, "shortTitle"
			).put(
				JavaConstants.JAKARTA_PORTLET_TITLE, "title"
			).build());

		Assert.assertEquals("valueA", portletResourceBundle.getString("keyA"));
		Assert.assertEquals(
			"shortTitle",
			portletResourceBundle.getString(
				JavaConstants.JAKARTA_PORTLET_SHORT_TITLE));
		Assert.assertEquals(
			"parentTitle",
			portletResourceBundle.getString(
				JavaConstants.JAKARTA_PORTLET_TITLE));
		Assert.assertEquals(
			"valueA",
			ResourceBundleUtil.getString(portletResourceBundle, "keyA"));
		Assert.assertNull(
			ResourceBundleUtil.getString(portletResourceBundle, "keyB"));

		portletResourceBundle = new PortletResourceBundle(
			null,
			Collections.singletonMap(
				JavaConstants.JAKARTA_PORTLET_TITLE, "title"));

		Assert.assertEquals(
			"title",
			ResourceBundleUtil.getString(
				portletResourceBundle, JavaConstants.JAKARTA_PORTLET_TITLE));
		Assert.assertNull(
			ResourceBundleUtil.getString(portletResourceBundle, "keyA"));
	}

	@Test
	public void testKeySet() {
		Map<String, String> parentContents = HashMapBuilder.put(
			"keyA", RandomTestUtil.randomString()
		).build();

		PortletResourceBundle portletResourceBundle = new PortletResourceBundle(
			new ResourceBundle() {

				@Override
				public Enumeration<String> getKeys() {
					return Collections.enumeration(parentContents.keySet());
				}

				@Override
				protected Object handleGetObject(String key) {
					return parentContents.get(key);
				}

				@Override
				protected Set<String> handleKeySet() {
					return parentContents.keySet();
				}

			},
			Collections.singletonMap(
				JavaConstants.JAKARTA_PORTLET_TITLE,
				RandomTestUtil.randomString()));

		Assert.assertEquals(
			SetUtil.fromArray("keyA", JavaConstants.JAKARTA_PORTLET_TITLE),
			portletResourceBundle.keySet());

		parentContents.put("keyB", RandomTestUtil.randomString());

		Assert.assertEquals(
			SetUtil.fromArray(
				"keyA", "keyB", JavaConstants.JAKARTA_PORTLET_TITLE),
			SetUtil.fromEnumeration(portletResourceBundle.getKeys()));
		Assert.assertEquals(
			SetUtil.fromArray(
				"keyA", "keyB", JavaConstants.JAKARTA_PORTLET_TITLE),
			portletResourceBundle.keySet());
	}

}