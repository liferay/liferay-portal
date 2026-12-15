/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.field.builder.LocationObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.service.ObjectDefinitionSettingLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.ByteArrayOutputStream;

import java.util.Collections;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Sandro Chinea
 */
@RunWith(Arquillian.class)
public class GetLocationObjectDefinitionsMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testServeResource() throws Exception {
		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Collections.singletonList(_getLocationObjectField()));

		_testServeResource(objectDefinition);
		_testServeResourceWithDisplayPageTemplate(objectDefinition);
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			null, DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());
	}

	private ObjectDefinition _addDepotObjectDefinition(DepotEntry depotEntry)
		throws Exception {

		ObjectDefinition objectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				false, false, false,
				Collections.singletonList(_getLocationObjectField()),
				ObjectDefinitionConstants.SCOPE_DEPOT);

		_objectDefinitionSettingLocalService.addObjectDefinitionSetting(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS,
			String.valueOf(depotEntry.getGroupId()));

		return objectDefinition;
	}

	private ObjectField _getLocationObjectField() {
		return new LocationObjectFieldBuilder(
		).labelMap(
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
		).name(
			"location"
		).build();
	}

	private JSONObject _serveResource(Layout layout) throws Exception {
		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLayout(layout);
		themeDisplay.setLocale(LocaleUtil.getSiteDefault());
		themeDisplay.setScopeGroupId(TestPropsValues.getGroupId());

		mockLiferayResourceRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		MockLiferayResourceResponse mockLiferayResourceResponse =
			new MockLiferayResourceResponse();

		_mvcResourceCommand.serveResource(
			mockLiferayResourceRequest, mockLiferayResourceResponse);

		ByteArrayOutputStream byteArrayOutputStream =
			(ByteArrayOutputStream)
				mockLiferayResourceResponse.getPortletOutputStream();

		return _jsonFactory.createJSONObject(byteArrayOutputStream.toString());
	}

	private void _testServeResource(ObjectDefinition objectDefinition)
		throws Exception {

		DepotEntry connectedDepotEntry = _addDepotEntry();

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			connectedDepotEntry.getDepotEntryId(),
			TestPropsValues.getGroupId());

		ObjectDefinition connectedDepotObjectDefinition =
			_addDepotObjectDefinition(connectedDepotEntry);

		DepotEntry depotEntry = _addDepotEntry();

		ObjectDefinition depotObjectDefinition = _addDepotObjectDefinition(
			depotEntry);

		ObjectDefinition textObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		JSONObject jsonObject = _serveResource(null);

		Assert.assertNull(
			jsonObject.getJSONObject("displayPageObjectDefinition"));

		Map<String, JSONObject> objectDefinitionJSONObjects =
			JSONUtil.toJSONObjectMap(
				jsonObject.getJSONArray("objectDefinitions"), "className");

		Assert.assertTrue(
			objectDefinitionJSONObjects.containsKey(
				connectedDepotObjectDefinition.getClassName()));
		Assert.assertFalse(
			objectDefinitionJSONObjects.containsKey(
				depotObjectDefinition.getClassName()));
		Assert.assertFalse(
			objectDefinitionJSONObjects.containsKey(
				textObjectDefinition.getClassName()));

		JSONObject objectDefinitionJSONObject = objectDefinitionJSONObjects.get(
			objectDefinition.getClassName());

		Assert.assertEquals(
			Collections.singletonList("location"),
			JSONUtil.toStringList(
				objectDefinitionJSONObject.getJSONArray("objectFields"),
				"name"));
		Assert.assertEquals(
			"/o" + objectDefinition.getRESTContextPath(),
			objectDefinitionJSONObject.getString("restContextPath"));
	}

	private void _testServeResourceWithDisplayPageTemplate(
			ObjectDefinition objectDefinition)
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				TestPropsValues.getGroupId(),
				_portal.getClassNameId(objectDefinition.getClassName()), null);

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		JSONObject jsonObject = _serveResource(layout.fetchDraftLayout());

		JSONObject displayPageObjectDefinitionJSONObject =
			jsonObject.getJSONObject("displayPageObjectDefinition");

		Assert.assertEquals(
			objectDefinition.getClassName(),
			displayPageObjectDefinitionJSONObject.getString("className"));
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject(
		filter = "mvc.command.name=/location_map_fragment/get_object_definitions"
	)
	private MVCResourceCommand _mvcResourceCommand;

	@Inject
	private ObjectDefinitionSettingLocalService
		_objectDefinitionSettingLocalService;

	@Inject
	private Portal _portal;

}