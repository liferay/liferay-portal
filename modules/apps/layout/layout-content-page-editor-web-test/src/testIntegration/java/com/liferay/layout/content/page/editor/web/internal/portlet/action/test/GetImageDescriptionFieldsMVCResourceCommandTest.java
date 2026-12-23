/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.kernel.model.DLFileEntryMetadata;
import com.liferay.document.library.kernel.model.DLFileEntryType;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryTypeLocalService;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.ByteArrayOutputStream;
import java.io.Serializable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alvaro Fernandez Gonzalez
 */
@RunWith(Arquillian.class)
public class GetImageDescriptionFieldsMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testDoServeResourceWithExternalReferenceCode()
		throws Exception {

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setLocale(LocaleUtil.US);
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());

		mockLiferayResourceRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayResourceRequest.setParameter(
			"classNameId",
			String.valueOf(_portal.getClassNameId(FileEntry.class)));

		FileEntry fileEntry = _addFileEntry(
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		mockLiferayResourceRequest.setParameter(
			"externalReferenceCode", fileEntry.getExternalReferenceCode());

		mockLiferayResourceRequest.setParameter("fieldId", "FileEntry_fileURL");

		MockLiferayResourceResponse mockLiferayResourceResponse =
			new MockLiferayResourceResponse();

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		try {
			_mvcResourceCommand.serveResource(
				mockLiferayResourceRequest, mockLiferayResourceResponse);
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}

		ByteArrayOutputStream byteArrayOutputStream =
			(ByteArrayOutputStream)
				mockLiferayResourceResponse.getPortletOutputStream();

		List<String> keys = _getKeys(
			JSONFactoryUtil.createJSONArray(byteArrayOutputStream.toString()));

		Assert.assertTrue(keys.contains("FileEntry_description"));
	}

	@Test
	public void testGetImageDescriptionFieldsJSONArray() throws Exception {
		FileEntry fileEntry1 = _addFileEntry(
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		List<String> keys = _getKeys(
			_getImageDescriptionFieldsJSONArray(fileEntry1.getFileEntryId()));

		Assert.assertTrue(keys.contains("FileEntry_description"));
		Assert.assertTrue(keys.contains("FileEntry_publishDate"));
		Assert.assertTrue(keys.contains("FileEntry_title"));

		Assert.assertEquals(
			Collections.singletonList("FileEntry_description"),
			_getDefaultKeys(
				_getImageDescriptionFieldsJSONArray(
					fileEntry1.getFileEntryId())));

		DLFileEntryType dlFileEntryType = _addDLFileEntryType();
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAttribute(
			"fileEntryTypeId", dlFileEntryType.getFileEntryTypeId());

		FileEntry fileEntry2 = _addFileEntry(serviceContext);

		List<String> fileEntryTypeKeys = _getKeys(
			_getImageDescriptionFieldsJSONArray(fileEntry2.getFileEntryId()));

		Assert.assertTrue(fileEntryTypeKeys.containsAll(keys));
		Assert.assertTrue(fileEntryTypeKeys.contains("DDMStructure_text"));

		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomLocaleStringMap(),
			RandomTestUtil.randomLocaleStringMap(), DepotConstants.TYPE_SPACE,
			ServiceContextTestUtil.getServiceContext());
		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_DOCUMENT", TestPropsValues.getCompanyId());

		ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
			depotEntry.getGroupId(), TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"file",
				() -> {
					FileEntry fileEntry = _addFileEntry(
						ServiceContextTestUtil.getServiceContext(
							_group.getGroupId()));

					return fileEntry.getFileEntryId();
				}
			).put(
				"title_i18n",
				HashMapBuilder.put(
					"en_US", RandomTestUtil.randomString()
				).build()
			).build(),
			ServiceContextTestUtil.getServiceContext());

		Map<String, Serializable> values = objectEntry.getValues();

		List<String> cmsKeys = _getKeys(
			_getImageDescriptionFieldsJSONArray(
				GetterUtil.getLong(values.get("file"))));

		Assert.assertFalse(cmsKeys.contains("FileEntry_title"));
		Assert.assertTrue(cmsKeys.contains("ObjectField_title"));

		Assert.assertEquals(
			Collections.singletonList("ObjectField_title"),
			_getDefaultKeys(
				_getImageDescriptionFieldsJSONArray(
					GetterUtil.getLong(values.get("file")))));
	}

	@Test
	public void testGetImageDescriptionFieldsJSONArrayWithoutViewPermission()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		FileEntry fileEntry = _addFileEntry(serviceContext);

		JSONArray jsonArray = _getImageDescriptionFieldsJSONArray(
			fileEntry.getFileEntryId());

		Assert.assertNotEquals(0, jsonArray.length());

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addUser())) {

			jsonArray = _getImageDescriptionFieldsJSONArray(
				fileEntry.getFileEntryId());

			Assert.assertEquals(0, jsonArray.length());
		}
	}

	private DLFileEntryType _addDLFileEntryType() throws Exception {
		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), DLFileEntryMetadata.class.getName(),
			DDMStructureTestUtil.getSampleDDMForm(
				"text", "string", "text", false, "text",
				new Locale[] {LocaleUtil.US}, LocaleUtil.US));

		DLFileEntryType dlFileEntryType =
			_dlFileEntryTypeLocalService.addFileEntryType(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				ddmStructure.getStructureId(), null,
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				Collections.singletonMap(
					LocaleUtil.US, RandomTestUtil.randomString()),
				DLFileEntryTypeConstants.FILE_ENTRY_TYPE_SCOPE_DEFAULT,
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		_dlFileEntryTypeLocalService.addDDMStructureLinks(
			dlFileEntryType.getFileEntryTypeId(),
			SetUtil.fromArray(ddmStructure.getStructureId()));

		return dlFileEntryType;
	}

	private FileEntry _addFileEntry(ServiceContext serviceContext)
		throws Exception {

		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".jpg", ContentTypes.IMAGE_JPEG,
			RandomTestUtil.randomBytes(), null, null, null, serviceContext);
	}

	private List<String> _getDefaultKeys(JSONArray jsonArray) {
		List<String> keys = new ArrayList<>();

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject jsonObject = jsonArray.getJSONObject(i);

			if (jsonObject.has("fields")) {
				keys.addAll(_getDefaultKeys(jsonObject.getJSONArray("fields")));
			}
			else if (jsonObject.getBoolean("default")) {
				keys.add(jsonObject.getString("key"));
			}
		}

		return keys;
	}

	private JSONArray _getImageDescriptionFieldsJSONArray(long fileEntryId) {
		return ReflectionTestUtil.invoke(
			_mvcResourceCommand, "_getImageDescriptionFieldsJSONArray",
			new Class<?>[] {long.class, Locale.class, PermissionChecker.class},
			fileEntryId, LocaleUtil.US,
			PermissionThreadLocal.getPermissionChecker());
	}

	private List<String> _getKeys(JSONArray jsonArray) {
		List<String> keys = new ArrayList<>();

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject jsonObject = jsonArray.getJSONObject(i);

			if (!jsonObject.has("fields")) {
				keys.add(jsonObject.getString("key"));

				continue;
			}

			keys.addAll(_getKeys(jsonObject.getJSONArray("fields")));
		}

		return keys;
	}

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DLFileEntryTypeLocalService _dlFileEntryTypeLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject(
		filter = "mvc.command.name=/layout_content_page_editor/get_image_description_fields"
	)
	private MVCResourceCommand _mvcResourceCommand;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private Portal _portal;

}