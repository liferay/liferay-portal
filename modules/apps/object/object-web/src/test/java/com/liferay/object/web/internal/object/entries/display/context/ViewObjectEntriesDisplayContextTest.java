/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.web.internal.object.entries.display.context;

import com.liferay.frontend.data.set.model.FDSActionDropdownItem;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectWebKeys;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectView;
import com.liferay.object.model.ObjectViewColumn;
import com.liferay.object.scope.ObjectScopeProvider;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectViewLocalService;
import com.liferay.object.web.internal.display.context.helper.ObjectRequestHelper;
import com.liferay.object.web.internal.object.entries.frontend.data.set.filter.factory.ObjectFieldFDSFilterFactoryRegistry;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.portlet.LiferayPortletURL;
import com.liferay.portal.kernel.portlet.PortletURLUtil;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.PortletRequest;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Fábio Alves
 */
public class ViewObjectEntriesDisplayContextTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() throws Exception {
		_setUpPortletURLUtil();
	}

	@AfterClass
	public static void tearDownClass() {
		_portletURLUtilMockedStatic.close();
	}

	@Before
	public void setUp() throws Exception {
		_setUpLanguageUtil();
		_setUpMockHttpServletRequest();
		_setUpObjectActionLocalService();
		_setUpObjectDefinition();
		_setUpObjectRequestHelper();
		_setUpPortalUtil();
	}

	@Test
	public void testGetAPIURL() {
		String textObjectFieldName = RandomTestUtil.randomString();

		List<ObjectField> objectFields = Arrays.asList(
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP,
				"r_accountEntryRelationship_accountEntryId"),
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP,
				"r_organizationRelationship_organizationId"),
			_mockObjectField(
				ObjectFieldConstants.BUSINESS_TYPE_TEXT, textObjectFieldName));

		Mockito.when(
			_objectFieldLocalService.getObjectFields(Mockito.anyLong())
		).thenReturn(
			objectFields
		);

		String restContextPath = "/c/" + RandomTestUtil.randomString();

		ViewObjectEntriesDisplayContext viewObjectEntriesDisplayContext =
			new ViewObjectEntriesDisplayContext(
				_mockHttpServletRequest, _objectActionLocalService,
				Mockito.mock(ObjectFieldFDSFilterFactoryRegistry.class),
				_objectFieldLocalService,
				Mockito.mock(ObjectScopeProvider.class),
				_objectViewLocalService,
				Mockito.mock(PortletResourcePermission.class), restContextPath);

		ReflectionTestUtil.setFieldValue(
			viewObjectEntriesDisplayContext, "_objectRequestHelper",
			_objectRequestHelper);

		viewObjectEntriesDisplayContext.getObjectDefinition();

		Assert.assertEquals(
			StringBundler.concat(
				"/o", restContextPath,
				"?nestedFields=accountEntry,organization"),
			viewObjectEntriesDisplayContext.getAPIURL());

		_setUpObjectViewLocalService(
			"r_organizationRelationship_organizationId", textObjectFieldName);

		Assert.assertEquals(
			StringBundler.concat(
				"/o", restContextPath,
				"?nestedFields=organization&searchByObjectView"),
			viewObjectEntriesDisplayContext.getAPIURL());

		_setUpObjectViewLocalService(textObjectFieldName);

		Assert.assertEquals(
			StringBundler.concat("/o", restContextPath, "?searchByObjectView"),
			viewObjectEntriesDisplayContext.getAPIURL());
	}

	@Test
	public void testGetFDSActionDropdownItems() throws Exception {
		String restContextPath = "/c/" + RandomTestUtil.randomString();

		ViewObjectEntriesDisplayContext viewObjectEntriesDisplayContext =
			Mockito.spy(
				new ViewObjectEntriesDisplayContext(
					_mockHttpServletRequest, _objectActionLocalService,
					Mockito.mock(ObjectFieldFDSFilterFactoryRegistry.class),
					Mockito.mock(ObjectFieldLocalService.class),
					Mockito.mock(ObjectScopeProvider.class),
					Mockito.mock(ObjectViewLocalService.class),
					Mockito.mock(PortletResourcePermission.class),
					restContextPath));

		ReflectionTestUtil.setFieldValue(
			viewObjectEntriesDisplayContext, "_objectRequestHelper",
			_objectRequestHelper);

		Mockito.when(
			viewObjectEntriesDisplayContext.getPortletURL()
		).thenReturn(
			new MockLiferayPortletURL()
		);

		List<FDSActionDropdownItem> fdsActionDropdownItems =
			viewObjectEntriesDisplayContext.getFDSActionDropdownItems();

		_assertFDSActionDropdownItem(
			fdsActionDropdownItems.get(0), null, "view", "view", "view", "get",
			"item");
		_assertFDSActionDropdownItem(
			fdsActionDropdownItems.get(1),
			StringBundler.concat(
				"/o", restContextPath, "/by-external-reference-code",
				"/{externalReferenceCode}/expire"),
			"time", "expire", "expire", "post", "item");
		_assertFDSActionDropdownItem(
			fdsActionDropdownItems.get(2), null, "trash", "deleteObjectEntry",
			"delete", "delete", "item");
		_assertFDSActionDropdownItem(
			fdsActionDropdownItems.get(3), null, "password-policies",
			"permissions", "permissions", "get", "item");
		_assertFDSActionDropdownItem(
			fdsActionDropdownItems.get(4),
			StringBundler.concat(
				"/o", restContextPath, "/by-external-reference-code",
				"/{externalReferenceCode}/subscribe"),
			"bell-on", "subscribe", "subscribe", "post", "item");
		_assertFDSActionDropdownItem(
			fdsActionDropdownItems.get(5),
			StringBundler.concat(
				"/o", restContextPath, "/by-external-reference-code",
				"/{externalReferenceCode}/unsubscribe"),
			"bell-off", "unsubscribe", "unsubscribe", "post", "item");

		Assert.assertEquals(
			fdsActionDropdownItems.toString(), 6,
			fdsActionDropdownItems.size());
	}

	private static void _setUpPortletURLUtil() throws Exception {
		_portletURLUtilMockedStatic = Mockito.mockStatic(PortletURLUtil.class);

		Mockito.when(
			PortletURLUtil.clone(
				Mockito.any(LiferayPortletURL.class),
				Mockito.any(LiferayPortletResponse.class))
		).thenReturn(
			new MockLiferayPortletURL()
		);
	}

	private void _assertFDSActionDropdownItem(
		FDSActionDropdownItem fdsActionDropdownItem, String href, String icon,
		String id, String label, String method, String type) {

		Assert.assertNotNull(fdsActionDropdownItem);

		Map<String, String> data =
			(Map<String, String>)fdsActionDropdownItem.get("data");

		Assert.assertEquals(id, data.get("id"));
		Assert.assertEquals(method, data.get("method"));

		if (Validator.isNotNull(href)) {
			Assert.assertEquals(href, fdsActionDropdownItem.get("href"));
		}

		Assert.assertEquals(icon, fdsActionDropdownItem.get("icon"));
		Assert.assertEquals(label, fdsActionDropdownItem.get("label"));
		Assert.assertEquals(type, fdsActionDropdownItem.get("type"));
	}

	private ObjectField _mockObjectField(String businessType, String name) {
		ObjectField objectField = Mockito.mock(ObjectField.class);

		Mockito.when(
			objectField.compareBusinessType(Mockito.anyString())
		).thenAnswer(
			invocationOnMock -> Objects.equals(
				businessType, invocationOnMock.getArgument(0))
		);

		Mockito.when(
			objectField.getName()
		).thenReturn(
			name
		);

		return objectField;
	}

	private void _setUpLanguageUtil() {
		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(Mockito.mock(Language.class));

		Mockito.when(
			LanguageUtil.get(
				Mockito.any(HttpServletRequest.class), Mockito.anyString())
		).thenAnswer(
			invocation -> invocation.getArgument(1)
		);
	}

	private void _setUpMockHttpServletRequest() {
		_mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, Mockito.mock(ThemeDisplay.class));

		_mockHttpServletRequest.setAttribute(
			ObjectWebKeys.OBJECT_DEFINITION, _objectDefinition);
	}

	private void _setUpObjectActionLocalService() {
		Mockito.when(
			_objectActionLocalService.getObjectActions(
				Mockito.anyLong(), Mockito.anyString())
		).thenReturn(
			Collections.emptyList()
		);
	}

	private void _setUpObjectDefinition() {
		Mockito.when(
			_objectDefinition.getClassName()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			_objectDefinition.getLabel(Mockito.any(Locale.class))
		).thenReturn(
			RandomTestUtil.randomString()
		);
	}

	private void _setUpObjectRequestHelper() {
		Mockito.when(
			_objectRequestHelper.getRequest()
		).thenReturn(
			_mockHttpServletRequest
		);
	}

	private void _setUpObjectViewLocalService(String... objectFieldNames) {
		ObjectView objectView = Mockito.mock(ObjectView.class);

		List<ObjectViewColumn> objectViewColumns =
			TransformUtil.transformToList(
				objectFieldNames,
				objectFieldName -> {
					ObjectViewColumn objectViewColumn = Mockito.mock(
						ObjectViewColumn.class);

					Mockito.when(
						objectViewColumn.getObjectFieldName()
					).thenReturn(
						objectFieldName
					);

					return objectViewColumn;
				});

		Mockito.when(
			objectView.getObjectViewColumns()
		).thenReturn(
			objectViewColumns
		);

		Mockito.when(
			_objectViewLocalService.fetchDefaultObjectView(Mockito.anyLong())
		).thenReturn(
			objectView
		);
	}

	private void _setUpPortalUtil() {
		Portal portal = Mockito.mock(Portal.class);

		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(portal);

		Mockito.when(
			portal.getHttpServletRequest(Mockito.any(PortletRequest.class))
		).thenReturn(
			_mockHttpServletRequest
		);

		Mockito.when(
			portal.getControlPanelPortletURL(
				_mockHttpServletRequest,
				"com_liferay_portlet_configuration_web_portlet_" +
					"PortletConfigurationPortlet",
				ActionRequest.RENDER_PHASE)
		).thenReturn(
			new MockLiferayPortletURL()
		);
	}

	private static MockedStatic<PortletURLUtil> _portletURLUtilMockedStatic;

	private final MockHttpServletRequest _mockHttpServletRequest =
		new MockHttpServletRequest();
	private final ObjectActionLocalService _objectActionLocalService =
		Mockito.mock(ObjectActionLocalService.class);
	private final ObjectDefinition _objectDefinition = Mockito.mock(
		ObjectDefinition.class);
	private final ObjectFieldLocalService _objectFieldLocalService =
		Mockito.mock(ObjectFieldLocalService.class);
	private final ObjectRequestHelper _objectRequestHelper = Mockito.mock(
		ObjectRequestHelper.class);
	private final ObjectViewLocalService _objectViewLocalService = Mockito.mock(
		ObjectViewLocalService.class);

}