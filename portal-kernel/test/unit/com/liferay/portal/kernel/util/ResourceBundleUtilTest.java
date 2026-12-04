/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.util;

import com.liferay.portal.kernel.language.LanguageBuilderUtil;

import java.util.Collections;
import java.util.Enumeration;
import java.util.ListResourceBundle;
import java.util.ResourceBundle;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class ResourceBundleUtilTest {

	@Test
	public void testGetString() {
		ResourceBundle resourceBundleA = _createResourceBundle(
			"keyA", "valueA", "keyC",
			"valueC" + LanguageBuilderUtil.AUTOMATIC_COPY);
		ResourceBundle resourceBundleB = _createResourceBundle(
			"keyA", "valueA2", "keyB", "valueB");

		ResourceBundle resourceBundle = new AggregateResourceBundle(
			resourceBundleA, resourceBundleB);

		Assert.assertEquals(
			"valueA", ResourceBundleUtil.getString(resourceBundle, "keyA"));
		Assert.assertEquals(
			"valueB", ResourceBundleUtil.getString(resourceBundle, "keyB"));
		Assert.assertEquals(
			"valueC", ResourceBundleUtil.getString(resourceBundle, "keyC"));
		Assert.assertNull(ResourceBundleUtil.getString(resourceBundle, "keyD"));

		resourceBundle = new AggregateResourceBundle(
			resourceBundleB, resourceBundleA);

		Assert.assertEquals(
			"valueA2", ResourceBundleUtil.getString(resourceBundle, "keyA"));

		ResourceBundle keyOnlyResourceBundle = new ResourceBundle() {

			@Override
			public Enumeration<String> getKeys() {
				return Collections.enumeration(handleKeySet());
			}

			@Override
			protected Object handleGetObject(String key) {
				return null;
			}

			@Override
			protected Set<String> handleKeySet() {
				return SetUtil.fromArray("keyA", "keyD");
			}

		};

		resourceBundle = new AggregateResourceBundle(
			keyOnlyResourceBundle, resourceBundleA);

		Assert.assertEquals(
			"valueA", ResourceBundleUtil.getString(resourceBundle, "keyA"));
		Assert.assertNull(ResourceBundleUtil.getString(resourceBundle, "keyD"));
	}

	private ResourceBundle _createResourceBundle(String... keysAndValues) {
		return new ListResourceBundle() {

			@Override
			protected Object[][] getContents() {
				Object[][] contents = new Object[keysAndValues.length / 2][];

				for (int i = 0; i < contents.length; i++) {
					contents[i] = new Object[] {
						keysAndValues[i * 2], keysAndValues[(i * 2) + 1]
					};
				}

				return contents;
			}

		};
	}

}