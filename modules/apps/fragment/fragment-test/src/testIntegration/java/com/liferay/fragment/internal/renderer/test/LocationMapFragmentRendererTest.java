/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.renderer.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.constants.FragmentEntryLinkConstants;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.renderer.DefaultFragmentRendererContext;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.object.field.builder.LocationObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.rest.test.util.ObjectEntryTestUtil;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.servlet.taglib.aui.ScriptData;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.struts.Definition;
import com.liferay.portal.struts.TilesUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;
import java.io.StringWriter;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Sandro Chinea
 */
@FeatureFlag("LPD-70668")
@RunWith(Arquillian.class)
public class LocationMapFragmentRendererTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testRender() throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(
			_groupLocalService.getGroup(TestPropsValues.getGroupId()));

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Arrays.asList(
					new LocationObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"location"
					).build(),
					new LocationObjectFieldBuilder(
					).labelMap(
						RandomTestUtil.randomLocaleStringMap()
					).name(
						"otherLocation"
					).build()));

		String address = RandomTestUtil.randomString();
		double latitude = RandomTestUtil.randomDouble();
		double longitude = RandomTestUtil.randomDouble();
		String otherAddress = RandomTestUtil.randomString();

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectDefinition,
			HashMapBuilder.<String, Serializable>put(
				"able", RandomTestUtil.randomString()
			).put(
				"location",
				HashMapBuilder.<String, Serializable>put(
					"address", address
				).put(
					"latitude", latitude
				).put(
					"longitude", longitude
				).build()
			).put(
				"otherLocation",
				HashMapBuilder.<String, Serializable>put(
					"address", otherAddress
				).build()
			).build());

		_testRenderInEditMode(
			address, latitude, layout, longitude, objectEntry);
		_testRenderInViewMode(layout, objectEntry);
		_testRenderWithFieldName(layout, objectEntry, otherAddress);

		_testRenderWithoutLocation(layout, objectDefinition);
	}

	private String _getEditableValues(
		boolean displayPopoverOnHover, String fieldName,
		boolean keepPopoverOpenInEditMode, ObjectEntry objectEntry) {

		return JSONUtil.put(
			FragmentEntryProcessorConstants.
				KEY_FREEMARKER_FRAGMENT_ENTRY_PROCESSOR,
			JSONUtil.put(
				"displayPopoverOnHover", displayPopoverOnHover
			).put(
				"fieldName", fieldName
			).put(
				"item",
				JSONUtil.put(
					"className", objectEntry.getModelClassName()
				).put(
					"classNameId",
					String.valueOf(
						_portal.getClassNameId(objectEntry.getModelClassName()))
				).put(
					"classPK", String.valueOf(objectEntry.getObjectEntryId())
				)
			).put(
				"keepPopoverOpenInEditMode", keepPopoverOpenInEditMode
			)
		).toString();
	}

	private String _render(
			FragmentEntryLink fragmentEntryLink, Layout layout, String mode)
		throws Exception {

		DefaultFragmentRendererContext defaultFragmentRendererContext =
			new DefaultFragmentRendererContext(fragmentEntryLink);

		defaultFragmentRendererContext.setMode(mode);

		HttpServletRequest httpServletRequest = new MockHttpServletRequest();

		httpServletRequest.setAttribute(
			TilesUtil.DEFINITION,
			new Definition(StringPool.BLANK, new HashMap<>()));

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			_companyLocalService.getCompany(layout.getCompanyId()),
			layout.getGroup(), layout);

		themeDisplay.setRequest(httpServletRequest);

		httpServletRequest.setAttribute(WebKeys.THEME_DISPLAY, themeDisplay);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_fragmentRenderer.render(
			defaultFragmentRendererContext, httpServletRequest,
			mockHttpServletResponse);

		ScriptData scriptData = (ScriptData)httpServletRequest.getAttribute(
			WebKeys.AUI_SCRIPT_DATA);

		if (scriptData == null) {
			return mockHttpServletResponse.getContentAsString();
		}

		StringWriter stringWriter = new StringWriter();

		scriptData.writeTo(stringWriter);

		return String.valueOf(stringWriter.getBuffer());
	}

	private void _testRenderInEditMode(
			String address, double latitude, Layout layout, double longitude,
			ObjectEntry objectEntry)
		throws Exception {

		String content = _render(
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				_getEditableValues(
					RandomTestUtil.randomBoolean(), StringPool.BLANK, true,
					objectEntry),
				_fragmentRenderer, layout, null, 0,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid())),
			layout, FragmentEntryLinkConstants.EDIT);

		Assert.assertTrue(content.contains("\"address\":\"" + address + "\""));
		Assert.assertTrue(content.contains("\"displayAddress\":true"));
		Assert.assertTrue(content.contains("\"editMode\":true"));
		Assert.assertTrue(content.contains("\"latitude\":" + latitude));
		Assert.assertTrue(content.contains("\"longitude\":" + longitude));
		Assert.assertTrue(
			content.contains("\"mapProviderKey\":\"OpenStreetMap\""));
		Assert.assertTrue(content.contains("\"popover\":\"always\""));

		String titleValue = objectEntry.getTitleValue(
			LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()));

		Assert.assertTrue(content.contains("\"title\":\"" + titleValue + "\""));
	}

	private void _testRenderInViewMode(Layout layout, ObjectEntry objectEntry)
		throws Exception {

		String content = _render(
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				_getEditableValues(
					false, StringPool.BLANK, RandomTestUtil.randomBoolean(),
					objectEntry),
				_fragmentRenderer, layout, null, 0,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid())),
			layout, FragmentEntryLinkConstants.VIEW);

		Assert.assertTrue(content.contains("\"editMode\":false"));
		Assert.assertTrue(content.contains("\"popover\":\"click\""));

		content = _render(
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				_getEditableValues(
					true, StringPool.BLANK, RandomTestUtil.randomBoolean(),
					objectEntry),
				_fragmentRenderer, layout, null, 0,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid())),
			layout, FragmentEntryLinkConstants.VIEW);

		Assert.assertTrue(content.contains("\"popover\":\"hover\""));
	}

	private void _testRenderWithFieldName(
			Layout layout, ObjectEntry objectEntry, String otherAddress)
		throws Exception {

		String content = _render(
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				_getEditableValues(
					RandomTestUtil.randomBoolean(), "otherLocation",
					RandomTestUtil.randomBoolean(), objectEntry),
				_fragmentRenderer, layout, null, 0,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid())),
			layout, FragmentEntryLinkConstants.VIEW);

		Assert.assertTrue(
			content.contains("\"address\":\"" + otherAddress + "\""));
	}

	private void _testRenderWithoutLocation(
			Layout layout, ObjectDefinition objectDefinition)
		throws Exception {

		ObjectEntry objectEntry = ObjectEntryTestUtil.addObjectEntry(
			objectDefinition, Collections.emptyMap());

		String content = _render(
			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				_getEditableValues(
					RandomTestUtil.randomBoolean(), StringPool.BLANK,
					RandomTestUtil.randomBoolean(), objectEntry),
				_fragmentRenderer, layout, null, 0,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(layout.getPlid())),
			layout, FragmentEntryLinkConstants.EDIT);

		Assert.assertTrue(
			content.contains(
				LanguageUtil.get(
					LocaleUtil.getSiteDefault(),
					"the-selected-field-does-not-have-a-valid-location.-add-" +
						"a-valid-location-or-choose-a-different-field-to-" +
							"display-the-map")));
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject(
		filter = "component.name=com.liferay.fragment.internal.renderer.LocationMapFragmentRenderer"
	)
	private FragmentRenderer _fragmentRenderer;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}