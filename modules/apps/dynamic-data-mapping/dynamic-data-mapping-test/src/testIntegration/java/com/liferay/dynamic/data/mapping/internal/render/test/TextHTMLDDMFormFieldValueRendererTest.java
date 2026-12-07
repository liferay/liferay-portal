/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.internal.render.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.model.DDMFormFieldType;
import com.liferay.dynamic.data.mapping.render.DDMFormFieldValueRenderer;
import com.liferay.dynamic.data.mapping.render.DDMFormFieldValueRendererRegistry;
import com.liferay.dynamic.data.mapping.test.util.DDMFormValuesTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Mateus Xavier
 */
@RunWith(Arquillian.class)
public class TextHTMLDDMFormFieldValueRendererTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testRender() {

		// Escaped value

		DDMFormFieldValueRenderer ddmFormFieldValueRenderer =
			_ddmFormFieldValueRendererRegistry.getDDMFormFieldValueRenderer(
				DDMFormFieldType.TEXT_HTML);

		String html = "<p>" + RandomTestUtil.randomString(200000) + "</p>";

		String renderedValue = ddmFormFieldValueRenderer.render(
			DDMFormValuesTestUtil.createLocalizedDDMFormFieldValue(
				RandomTestUtil.randomString(), html),
			LocaleUtil.US);

		Assert.assertTrue(
			renderedValue.contains(HtmlUtil.escapeJS(HtmlUtil.escape(html))));

		// Sanitized value

		html = "<p>" + RandomTestUtil.randomString() + "</p>";

		renderedValue = ddmFormFieldValueRenderer.render(
			DDMFormValuesTestUtil.createLocalizedDDMFormFieldValue(
				RandomTestUtil.randomString(), html),
			LocaleUtil.US);

		Assert.assertEquals(
			renderedValue,
			ddmFormFieldValueRenderer.render(
				DDMFormValuesTestUtil.createLocalizedDDMFormFieldValue(
					RandomTestUtil.randomString(),
					html + "<script>alert(1)</script>"),
				LocaleUtil.US));
		Assert.assertTrue(renderedValue.contains(HtmlUtil.escapeJS(html)));
	}

	@Inject
	private DDMFormFieldValueRendererRegistry
		_ddmFormFieldValueRendererRegistry;

}