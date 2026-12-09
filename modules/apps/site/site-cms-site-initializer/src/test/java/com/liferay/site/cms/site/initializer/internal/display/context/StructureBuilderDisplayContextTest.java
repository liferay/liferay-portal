/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.display.context;

import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataType;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataTypeRegistry;
import com.liferay.object.admin.rest.dto.v1_0.ObjectDefinition;
import com.liferay.object.admin.rest.resource.v1_0.ObjectDefinitionResource;
import com.liferay.object.exception.NoSuchObjectDefinitionException;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.ServiceTrackerListTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.site.cms.site.initializer.contributor.CMSStructureObjectFolderContributor;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Stefano Motta
 */
public class StructureBuilderDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetBaseObjectDefinition() throws Exception {
		String objectFolderExternalReferenceCode = StringUtil.randomString();

		Mockito.when(
			_cmsStructureObjectFolderContributor.
				getObjectFolderExternalReferenceCode()
		).thenReturn(
			objectFolderExternalReferenceCode
		);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY,
			new ThemeDisplay() {
				{
					setUser(Mockito.mock(User.class));
				}
			});
		mockHttpServletRequest.setParameter(
			"objectFolderExternalReferenceCode",
			objectFolderExternalReferenceCode);

		Mockito.when(
			_builder.user(Mockito.any(User.class))
		).thenReturn(
			_builder
		);

		Mockito.when(
			_builder.build()
		).thenReturn(
			_objectDefinitionResource
		);

		Mockito.when(
			_objectDefinitionResourceFactory.create()
		).thenReturn(
			_builder
		);

		StructureBuilderDisplayContext structureBuilderDisplayContext =
			new StructureBuilderDisplayContext(
				ServiceTrackerListTestUtil.create(
					List.of(_cmsStructureObjectFolderContributor)),
				mockHttpServletRequest, null, null,
				_objectDefinitionResourceFactory, null);

		Assert.assertNull(
			ReflectionTestUtil.invoke(
				structureBuilderDisplayContext, "_getBaseObjectDefinition",
				new Class<?>[0]));

		String baseObjectDefinitionExternalReferenceCode =
			StringUtil.randomString();

		Mockito.when(
			_cmsStructureObjectFolderContributor.
				getBaseObjectDefinitionExternalReferenceCode()
		).thenReturn(
			baseObjectDefinitionExternalReferenceCode
		);

		Mockito.doThrow(
			new NoSuchObjectDefinitionException()
		).when(
			_objectDefinitionResource
		).getObjectDefinitionByExternalReferenceCode(
			baseObjectDefinitionExternalReferenceCode
		);

		Assert.assertNull(
			ReflectionTestUtil.invoke(
				structureBuilderDisplayContext, "_getBaseObjectDefinition",
				new Class<?>[0]));

		Mockito.doThrow(
			new PrincipalException()
		).when(
			_objectDefinitionResource
		).getObjectDefinitionByExternalReferenceCode(
			baseObjectDefinitionExternalReferenceCode
		);

		Assert.assertNull(
			ReflectionTestUtil.invoke(
				structureBuilderDisplayContext, "_getBaseObjectDefinition",
				new Class<?>[0]));

		ObjectDefinition objectDefinition = new ObjectDefinition();

		Mockito.doReturn(
			objectDefinition
		).when(
			_objectDefinitionResource
		).getObjectDefinitionByExternalReferenceCode(
			baseObjectDefinitionExternalReferenceCode
		);

		Assert.assertSame(
			objectDefinition,
			ReflectionTestUtil.invoke(
				structureBuilderDisplayContext, "_getBaseObjectDefinition",
				new Class<?>[0]));
	}

	@Test
	public void testGetLayoutSEOStructuredDataTypesJSONArray()
		throws Exception {

		Mockito.when(
			_layoutSEOStructuredDataTypeRegistry.
				getLayoutSEOStructuredDataTypes()
		).thenReturn(
			List.of(_layoutSEOStructuredDataType)
		);

		JSONObject jsonObject = JSONUtil.put("name", StringUtil.randomString());

		Mockito.when(
			_layoutSEOStructuredDataType.getJSONObject()
		).thenReturn(
			jsonObject
		);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY,
			new ThemeDisplay() {
				{
					setCompany(Mockito.mock(Company.class));
				}
			});

		StructureBuilderDisplayContext structureBuilderDisplayContext =
			new StructureBuilderDisplayContext(
				null, mockHttpServletRequest, null,
				_layoutSEOStructuredDataTypeRegistry, null, null);

		Assert.assertNull(
			ReflectionTestUtil.invoke(
				structureBuilderDisplayContext,
				"_getLayoutSEOStructuredDataTypesJSONArray", new Class<?>[0]));

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					true, "LPD-114736")) {

			JSONArray layoutSEOStructuredDataTypesJSONArray =
				ReflectionTestUtil.invoke(
					structureBuilderDisplayContext,
					"_getLayoutSEOStructuredDataTypesJSONArray",
					new Class<?>[0]);

			Assert.assertEquals(
				JSONUtil.put(
					jsonObject
				).toString(),
				layoutSEOStructuredDataTypesJSONArray.toString());
		}
	}

	private final ObjectDefinitionResource.Builder _builder = Mockito.mock(
		ObjectDefinitionResource.Builder.class);
	private final CMSStructureObjectFolderContributor
		_cmsStructureObjectFolderContributor = Mockito.mock(
			CMSStructureObjectFolderContributor.class);
	private final LayoutSEOStructuredDataType _layoutSEOStructuredDataType =
		Mockito.mock(LayoutSEOStructuredDataType.class);
	private final LayoutSEOStructuredDataTypeRegistry
		_layoutSEOStructuredDataTypeRegistry = Mockito.mock(
			LayoutSEOStructuredDataTypeRegistry.class);
	private final ObjectDefinitionResource _objectDefinitionResource =
		Mockito.mock(ObjectDefinitionResource.class);
	private final ObjectDefinitionResource.Factory
		_objectDefinitionResourceFactory = Mockito.mock(
			ObjectDefinitionResource.Factory.class);

}