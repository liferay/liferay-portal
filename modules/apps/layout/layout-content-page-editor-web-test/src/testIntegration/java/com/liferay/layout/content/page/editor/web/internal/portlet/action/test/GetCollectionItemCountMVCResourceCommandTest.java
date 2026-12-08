/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.constants.DDMStructureConstants;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializer;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializerDeserializeRequest;
import com.liferay.dynamic.data.mapping.io.DDMFormDeserializerDeserializeResponse;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.storage.StorageType;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestHelper;
import com.liferay.info.collection.provider.RepeatableFieldInfoItemCollectionProvider;
import com.liferay.info.list.provider.item.selector.criterion.InfoListProviderItemSelectorReturnType;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.Sync;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Víctor Galán
 */
@RunWith(Arquillian.class)
@Sync
public class GetCollectionItemCountMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testGetCollectionItemCount() throws Exception {
		Group group = GroupTestUtil.addGroup();

		DDMStructureTestHelper ddmStructureTestHelper =
			new DDMStructureTestHelper(
				_portal.getClassNameId(JournalArticle.class), group);

		DDMStructure ddmStructure = ddmStructureTestHelper.addStructure(
			_portal.getClassNameId(JournalArticle.class),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			_deserialize(_read("structure_with_repeatable_fieldset.json")),
			StorageType.DEFAULT.getValue(), DDMStructureConstants.TYPE_DEFAULT);

		JournalArticle journalArticle =
			JournalTestUtil.addArticleWithXMLContent(
				group.getGroupId(),
				JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
				_portal.getClassNameId(DDMStructure.class),
				ddmStructure.getStructureId(),
				_read("repeatable_fieldset_content.xml"),
				ddmStructure.getStructureKey(), null,
				LocaleUtil.getSiteDefault());

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		String layoutObjectReference = JSONUtil.put(
			"fieldName", "Fieldset"
		).put(
			"itemSubType", String.valueOf(ddmStructure.getStructureId())
		).put(
			"itemType", JournalArticle.class.getName()
		).put(
			"key", RepeatableFieldInfoItemCollectionProvider.class.getName()
		).put(
			"type", InfoListProviderItemSelectorReturnType.class.getName()
		).toString();

		JSONObject collectionItemCountJSONObject =
			_getCollectionItemCountJSONObject(
				group, journalArticle, layout, layoutObjectReference);

		Assert.assertEquals(
			3, collectionItemCountJSONObject.getInt("totalNumberOfItems"));

		_removeViewPermission(group, journalArticle, RoleConstants.GUEST);
		_removeViewPermission(group, journalArticle, RoleConstants.SITE_MEMBER);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupUser(group, RoleConstants.SITE_MEMBER))) {

			collectionItemCountJSONObject = _getCollectionItemCountJSONObject(
				group, journalArticle, layout, layoutObjectReference);

			Assert.assertEquals(
				0, collectionItemCountJSONObject.getInt("totalNumberOfItems"));
		}
	}

	private DDMForm _deserialize(String content) {
		DDMFormDeserializerDeserializeRequest.Builder builder =
			DDMFormDeserializerDeserializeRequest.Builder.newBuilder(content);

		DDMFormDeserializerDeserializeResponse
			ddmFormDeserializerDeserializeResponse =
				_jsonDDMFormDeserializer.deserialize(builder.build());

		return ddmFormDeserializerDeserializeResponse.getDDMForm();
	}

	private JSONObject _getCollectionItemCountJSONObject(
			Group group, JournalArticle journalArticle, Layout layout,
			String layoutObjectReference)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(WebKeys.LAYOUT, layout);

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			_companyLocalService.fetchCompany(group.getCompanyId()), group,
			layout);

		themeDisplay.setRequest(mockHttpServletRequest);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setParameter(
			"classNameId",
			String.valueOf(
				_portal.getClassNameId(JournalArticle.class.getName())));
		mockHttpServletRequest.setParameter(
			"classPK", String.valueOf(journalArticle.getResourcePrimKey()));

		return ReflectionTestUtil.invoke(
			_mvcResourceCommand, "_getCollectionItemCountJSONObject",
			new Class<?>[] {
				long.class, HttpServletRequest.class, String.class, long.class
			},
			group.getCompanyId(), mockHttpServletRequest, layoutObjectReference,
			group.getGroupId());
	}

	private String _read(String fileName) throws Exception {
		Class<?> clazz = getClass();

		return StringUtil.read(
			clazz.getResourceAsStream("dependencies/" + fileName));
	}

	private void _removeViewPermission(
			Group group, JournalArticle journalArticle, String roleName)
		throws Exception {

		Role role = _roleLocalService.getRole(group.getCompanyId(), roleName);

		_resourcePermissionLocalService.removeResourcePermission(
			group.getCompanyId(), JournalArticle.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(journalArticle.getResourcePrimKey()),
			role.getRoleId(), ActionKeys.VIEW);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject(filter = "ddm.form.deserializer.type=json")
	private DDMFormDeserializer _jsonDDMFormDeserializer;

	@Inject(
		filter = "mvc.command.name=/layout_content_page_editor/get_collection_item_count"
	)
	private MVCResourceCommand _mvcResourceCommand;

	@Inject
	private Portal _portal;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

}