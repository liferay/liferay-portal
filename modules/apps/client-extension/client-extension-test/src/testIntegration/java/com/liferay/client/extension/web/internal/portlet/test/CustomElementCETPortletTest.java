/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.client.extension.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.client.extension.constants.ClientExtensionEntryConstants;
import com.liferay.client.extension.model.ClientExtensionEntry;
import com.liferay.client.extension.service.ClientExtensionEntryLocalService;
import com.liferay.client.extension.util.CETUtil;
import com.liferay.layout.provider.LayoutStructureProvider;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.portlet.PortletPreferences;

import java.util.Collections;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class CustomElementCETPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));
	}

	@After
	public void tearDown() {
		ServiceContextThreadLocal.popServiceContext();
	}

	@Test
	@TestInfo("LPD-119646")
	public void testRender() throws Exception {
		_clientExtensionEntry =
			_clientExtensionEntryLocalService.addClientExtensionEntry(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				StringPool.BLANK,
				Collections.singletonMap(
					LocaleUtil.getDefault(), RandomTestUtil.randomString()),
				StringPool.BLANK, StringPool.BLANK,
				ClientExtensionEntryConstants.TYPE_CUSTOM_ELEMENT,
				UnicodePropertiesBuilder.create(
					true
				).put(
					"htmlElementName", "valid-html-element-name"
				).put(
					"instanceable", true
				).put(
					"urls", "http://" + RandomTestUtil.randomString() + ".com"
				).buildString());

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = layout.fetchDraftLayout();

		JSONObject addPortletToLayoutJSONObject =
			ContentLayoutTestUtil.addPortletToLayout(
				draftLayout,
				StringBundler.concat(
					"com_liferay_client_extension_web_internal_portlet_",
					"ClientExtensionEntryPortlet_",
					TestPropsValues.getCompanyId(), StringPool.UNDERLINE,
					CETUtil.normalizeExternalReferenceCodeForPortletId(
						_clientExtensionEntry.getExternalReferenceCode())));

		JSONObject fragmentEntryLinkJSONObject =
			addPortletToLayoutJSONObject.getJSONObject("fragmentEntryLink");

		JSONObject editableValuesJSONObject =
			fragmentEntryLinkJSONObject.getJSONObject("editableValues");

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(
				draftLayout,
				PortletIdCodec.encode(
					editableValuesJSONObject.getString("portletId"),
					editableValuesJSONObject.getString("instanceId")));

		String value = RandomTestUtil.randomString();

		portletPreferences.setValue(
			"properties",
			StringBundler.concat(
				"<b>name</b>=", RandomTestUtil.randomString(), "\n", "x/y=",
				RandomTestUtil.randomString(), "\n", "onfocus=",
				RandomTestUtil.randomString(), "\n", "valid-name=", value));

		portletPreferences.store();

		ContentLayoutTestUtil.publishLayout(draftLayout, layout);

		String renderLayoutHTML = ContentLayoutTestUtil.getRenderLayoutHTML(
			layout, _layoutServiceContextHelper, _layoutStructureProvider,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()));

		Assert.assertTrue(
			renderLayoutHTML.contains(" valid-name=\"" + value + "\""));
		Assert.assertFalse(renderLayoutHTML.contains("name&lt;"));
		Assert.assertFalse(renderLayoutHTML.contains("onfocus"));
		Assert.assertFalse(renderLayoutHTML.contains("x/y"));
	}

	@DeleteAfterTestRun
	private ClientExtensionEntry _clientExtensionEntry;

	@Inject
	private ClientExtensionEntryLocalService _clientExtensionEntryLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutServiceContextHelper _layoutServiceContextHelper;

	@Inject
	private LayoutStructureProvider _layoutStructureProvider;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}