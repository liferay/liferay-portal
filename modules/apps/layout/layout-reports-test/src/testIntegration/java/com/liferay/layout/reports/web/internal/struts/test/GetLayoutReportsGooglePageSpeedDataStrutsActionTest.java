/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.reports.web.internal.struts.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.info.constants.InfoDisplayWebKeys;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.field.type.TextInfoFieldType;
import com.liferay.info.item.InfoItemClassDetails;
import com.liferay.info.item.InfoItemDetails;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.info.item.provider.InfoItemFieldValuesProvider;
import com.liferay.layout.reports.web.internal.test.util.LayoutReportsTestUtil;
import com.liferay.layout.seo.service.LayoutSEOEntryLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.struts.StrutsAction;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleThreadLocal;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ObjectValuePair;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Arrays;
import java.util.Locale;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Cristina González
 * @author Alejandro Tardín
 */
@RunWith(Arquillian.class)
public class GetLayoutReportsGooglePageSpeedDataStrutsActionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testExecute() throws Exception {
		_group = GroupTestUtil.addGroup(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(), 0);

		_testExecute();
		_testExecuteWithAPIKeyInSiteConfiguration();
		_testExecuteWithLayoutTypeAssetDisplay();
		_testExecuteWithLocalizedCanonicalURL();
		_testExecuteWithMultipleLocales();
		_testExecuteWithoutAPIKey();
		_testExecuteWithoutPermissions();
	}

	private MockHttpServletRequest _getMockHttpServletRequest(Layout layout)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		ServiceContextThreadLocal.pushServiceContext(serviceContext);

		serviceContext.setRequest(mockHttpServletRequest);

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.fetchCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLayoutSet(layout.getLayoutSet());
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setRequest(mockHttpServletRequest);
		themeDisplay.setScopeGroupId(layout.getGroupId());
		themeDisplay.setSiteGroupId(layout.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setParameter(
			"p_l_id", String.valueOf(layout.getPlid()));

		return mockHttpServletRequest;
	}

	private JSONObject _serveResource(
			Layout layout, ObjectValuePair<String, Object>... objectValuePairs)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			_getMockHttpServletRequest(layout);

		for (ObjectValuePair<String, Object> objectValuePair :
				objectValuePairs) {

			mockHttpServletRequest.setAttribute(
				objectValuePair.getKey(), objectValuePair.getValue());
		}

		Locale originalSiteDefaultLocale =
			LocaleThreadLocal.getSiteDefaultLocale();
		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		try {
			LocaleThreadLocal.setSiteDefaultLocale(
				_portal.getSiteDefaultLocale(_group.getGroupId()));

			_getLayoutReportsGooglePageSpeedDataStrutsAction.execute(
				mockHttpServletRequest, mockHttpServletResponse);
		}
		finally {
			LocaleThreadLocal.setSiteDefaultLocale(originalSiteDefaultLocale);
		}

		Assert.assertEquals(
			ContentTypes.APPLICATION_JSON,
			mockHttpServletResponse.getContentType());

		return JSONFactoryUtil.createJSONObject(
			mockHttpServletResponse.getContentAsString());
	}

	private void _testExecute() throws Exception {
		LayoutReportsTestUtil.
			withLayoutReportsGooglePageSpeedGroupConfiguration(
				RandomTestUtil.randomString(), true, _group.getGroupId(),
				() -> {
					Layout layout = LayoutTestUtil.addTypePortletLayout(
						_group.getGroupId());

					GroupTestUtil.updateDisplaySettings(
						_group.getGroupId(),
						Arrays.asList(LocaleUtil.BRAZIL, LocaleUtil.SPAIN),
						LocaleUtil.SPAIN);

					JSONObject jsonObject = _serveResource(layout);

					JSONArray pageURLsJSONArray = jsonObject.getJSONArray(
						"pageURLs");

					JSONObject pageURLJSONObject1 =
						pageURLsJSONArray.getJSONObject(0);

					Assert.assertEquals(
						String.valueOf(pageURLsJSONArray), 2,
						pageURLsJSONArray.length());

					String imagesPath = jsonObject.getString("imagesPath");

					Assert.assertTrue(imagesPath.contains("images"));

					Assert.assertEquals(
						LocaleUtil.toW3cLanguageId(LocaleUtil.SPAIN),
						pageURLJSONObject1.getString("languageId"));
					Assert.assertEquals(
						layout.getName(LocaleUtil.SPAIN),
						pageURLJSONObject1.getString("title"));

					JSONObject pageURLJSONObject2 =
						pageURLsJSONArray.getJSONObject(1);

					Assert.assertEquals(
						LocaleUtil.toW3cLanguageId(LocaleUtil.BRAZIL),
						pageURLJSONObject2.getString("languageId"));

					Assert.assertEquals(
						layout.getName(LocaleUtil.BRAZIL),
						pageURLJSONObject1.getString("title"));

					String configureGooglePageSpeedURL = jsonObject.getString(
						"configureGooglePageSpeedURL");

					Assert.assertTrue(
						configureGooglePageSpeedURL.contains(
							"configuration_admin"));

					Assert.assertEquals(
						LocaleUtil.toW3cLanguageId(LocaleUtil.SPAIN),
						jsonObject.getString("defaultLanguageId"));

					Assert.assertTrue(jsonObject.getBoolean("validConnection"));
				});
	}

	private void _testExecuteWithAPIKeyInSiteConfiguration() throws Exception {
		LayoutReportsTestUtil.
			withLayoutReportsGooglePageSpeedGroupConfiguration(
				RandomTestUtil.randomString(), true, _group.getGroupId(),
				() -> {
					Layout layout = LayoutTestUtil.addTypePortletLayout(
						_group.getGroupId());

					JSONObject jsonObject = _serveResource(layout);

					Assert.assertTrue(jsonObject.getBoolean("validConnection"));
				});
	}

	private void _testExecuteWithLayoutTypeAssetDisplay() throws Exception {
		LayoutReportsTestUtil.
			withLayoutReportsGooglePageSpeedGroupConfiguration(
				RandomTestUtil.randomString(), true, _group.getGroupId(),
				() -> {
					Bundle bundle = FrameworkUtil.getBundle(
						GetLayoutReportsGooglePageSpeedDataStrutsActionTest.
							class);

					BundleContext bundleContext = bundle.getBundleContext();

					ServiceRegistration<InfoItemFieldValuesProvider<?>>
						infoItemFieldValuesProviderServiceRegistration =
							bundleContext.registerService(
								(Class<InfoItemFieldValuesProvider<?>>)
									(Class<?>)InfoItemFieldValuesProvider.class,
								new MockInfoItemFieldValuesProvider(), null);

					try {
						Layout layout = LayoutTestUtil.addTypePortletLayout(
							_group);

						layout.setType(LayoutConstants.TYPE_ASSET_DISPLAY);

						layout = _layoutLocalService.updateLayout(layout);

						GroupTestUtil.updateDisplaySettings(
							_group.getGroupId(),
							Arrays.asList(LocaleUtil.BRAZIL, LocaleUtil.SPAIN),
							LocaleUtil.SPAIN);

						InfoItemClassDetails infoItemClassDetails =
							new InfoItemClassDetails(
								MockObject.class.getName());

						InfoItemDetails infoItemDetails = new InfoItemDetails(
							infoItemClassDetails, null);

						JSONObject jsonObject = _serveResource(
							layout,
							new ObjectValuePair[] {
								new ObjectValuePair<>(
									InfoDisplayWebKeys.INFO_ITEM_DETAILS,
									infoItemDetails),
								new ObjectValuePair<>(
									InfoDisplayWebKeys.INFO_ITEM,
									new MockObject())
							});

						JSONArray pageURLsJSONArray = jsonObject.getJSONArray(
							"pageURLs");

						JSONObject pageURLJSONObject1 =
							pageURLsJSONArray.getJSONObject(0);

						Assert.assertEquals(
							LocaleUtil.toW3cLanguageId(LocaleUtil.SPAIN),
							pageURLJSONObject1.get("languageId"));
						Assert.assertEquals(
							"defaultMappedTitle",
							pageURLJSONObject1.get("title"));

						JSONObject pageURLJSONObject2 =
							pageURLsJSONArray.getJSONObject(1);

						Assert.assertEquals(
							String.valueOf(pageURLsJSONArray), 2,
							pageURLsJSONArray.length());

						String imagesPath = jsonObject.getString("imagesPath");

						Assert.assertTrue(imagesPath.contains("images"));

						Assert.assertEquals(
							LocaleUtil.toW3cLanguageId(LocaleUtil.BRAZIL),
							pageURLJSONObject2.getString("languageId"));
						Assert.assertEquals(
							"defaultMappedTitle",
							pageURLJSONObject2.getString("title"));

						String configureGooglePageSpeedURL =
							jsonObject.getString("configureGooglePageSpeedURL");

						Assert.assertTrue(
							configureGooglePageSpeedURL.contains(
								"configuration_admin"));

						Assert.assertEquals(
							LocaleUtil.toW3cLanguageId(LocaleUtil.SPAIN),
							jsonObject.getString("defaultLanguageId"));

						Assert.assertTrue(
							jsonObject.getBoolean("validConnection"));
					}
					finally {
						infoItemFieldValuesProviderServiceRegistration.
							unregister();
					}
				});
	}

	private void _testExecuteWithLocalizedCanonicalURL() throws Exception {
		LayoutReportsTestUtil.
			withLayoutReportsGooglePageSpeedGroupConfiguration(
				RandomTestUtil.randomString(), true, _group.getGroupId(),
				() -> {
					GroupTestUtil.updateDisplaySettings(
						_group.getGroupId(),
						Arrays.asList(LocaleUtil.US, LocaleUtil.SPAIN),
						LocaleUtil.US);

					Layout layout = LayoutTestUtil.addTypePortletLayout(
						_group.getGroupId());

					_layoutSEOEntryLocalService.updateLayoutSEOEntry(
						TestPropsValues.getUserId(), _group.getGroupId(),
						layout.isPrivateLayout(), layout.getLayoutId(), true,
						HashMapBuilder.put(
							LocaleUtil.SPAIN, "https://liferay.com"
						).build(),
						ServiceContextTestUtil.getServiceContext(
							_group.getGroupId()));

					JSONObject jsonObject = _serveResource(layout);

					JSONArray pageURLsJSONArray = jsonObject.getJSONArray(
						"pageURLs");

					JSONObject pageURLJSONObject =
						pageURLsJSONArray.getJSONObject(1);

					Assert.assertEquals(
						LocaleUtil.toW3cLanguageId(LocaleUtil.SPAIN),
						pageURLJSONObject.getString("languageId"));
					Assert.assertEquals(
						layout.getName(LocaleUtil.SPAIN),
						pageURLJSONObject.getString("title"));
					Assert.assertEquals(
						"https://liferay.com",
						pageURLJSONObject.getString("url"));
				});
	}

	private void _testExecuteWithMultipleLocales() throws Exception {
		LayoutReportsTestUtil.
			withLayoutReportsGooglePageSpeedGroupConfiguration(
				RandomTestUtil.randomString(), true, _group.getGroupId(),
				() -> {
					Layout layout = LayoutTestUtil.addTypePortletLayout(
						_group.getGroupId());

					GroupTestUtil.updateDisplaySettings(
						_group.getGroupId(),
						Arrays.asList(
							LocaleUtil.BRAZIL, LocaleUtil.SPAIN, LocaleUtil.US),
						LocaleUtil.US);

					JSONObject jsonObject = _serveResource(layout);

					JSONArray pageURLsJSONArray = jsonObject.getJSONArray(
						"pageURLs");

					JSONObject englishJSONObject =
						pageURLsJSONArray.getJSONObject(0);

					Assert.assertEquals(
						"English (United States)",
						englishJSONObject.get("languageLabel"));

					JSONObject portugueseJSONObject =
						pageURLsJSONArray.getJSONObject(1);

					Assert.assertEquals(
						"Portuguese (Brazil)",
						portugueseJSONObject.get("languageLabel"));

					JSONObject spanishJSONObject =
						pageURLsJSONArray.getJSONObject(2);

					Assert.assertEquals(
						"Spanish (Spain)",
						spanishJSONObject.get("languageLabel"));

					Assert.assertEquals(
						String.valueOf(pageURLsJSONArray), 3,
						pageURLsJSONArray.length());
				});
	}

	private void _testExecuteWithoutAPIKey() throws Exception {
		LayoutReportsTestUtil.
			withLayoutReportsGooglePageSpeedGroupConfiguration(
				StringPool.BLANK, true, _group.getGroupId(),
				() -> {
					Layout layout = LayoutTestUtil.addTypePortletLayout(
						_group.getGroupId());

					JSONObject jsonObject = _serveResource(layout);

					Assert.assertFalse(
						jsonObject.getBoolean("validConnection"));
				});
	}

	private void _testExecuteWithoutPermissions() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser(_group.getGroupId()))) {

			Assert.assertThrows(
				PrincipalException.MustHavePermission.class,
				() -> _serveResource(layout));
		}
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject(
		filter = "component.name=com.liferay.layout.reports.web.internal.struts.GetLayoutReportsGooglePageSpeedDataStrutsAction"
	)
	private StrutsAction _getLayoutReportsGooglePageSpeedDataStrutsAction;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutSEOEntryLocalService _layoutSEOEntryLocalService;

	@Inject
	private Portal _portal;

	private static class MockInfoItemFieldValuesProvider
		implements InfoItemFieldValuesProvider<MockObject> {

		@Override
		public InfoItemFieldValues getInfoItemFieldValues(
			MockObject mockObject) {

			return InfoItemFieldValues.builder(
			).infoFieldValue(
				new InfoFieldValue<>(
					InfoField.builder(
					).infoFieldType(
						TextInfoFieldType.INSTANCE
					).namespace(
						StringPool.BLANK
					).name(
						"title"
					).build(),
					"defaultMappedTitle")
			).build();
		}

	}

	private static class MockObject {
	}

}