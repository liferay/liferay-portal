/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.content.marketing.platform.web.internal.fragment.renderer.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.content.marketing.platform.test.util.CMPTestUtil;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.skyscreamer.jsonassert.JSONAssert;

/**
 * @author Carolina Barbosa
 */
@RunWith(Arquillian.class)
public class TaskBreadcrumbComponentSectionFragmentRendererTest
	extends BaseComponentSectionFragmentRendererTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_cmpTaskObjectDefinition =
			objectDefinitionLocalService.
				getObjectDefinitionByExternalReferenceCode(
					"L_CMP_TASK", TestPropsValues.getCompanyId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext();

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		_cmpTaskObjectEntry = _objectEntryLocalService.addObjectEntry(
			cmpProjectObjectEntry.getGroupId(),
			cmpProjectObjectEntry.getUserId(),
			_cmpTaskObjectDefinition.getObjectDefinitionId(), 0, null,
			HashMapBuilder.<String, Serializable>put(
				"r_cmpProjectToCMPTasks_c_cmpProjectId",
				cmpProjectObjectEntry.getObjectEntryId()
			).build(),
			serviceContext);

		_cmpTaskObjectEntryTitle = MapUtil.getString(
			_cmpTaskObjectEntry.getValues(), "title");

		mockHttpServletRequest = getMockHttpServletRequest(
			_cmpTaskObjectDefinition, _cmpTaskObjectEntry);
	}

	@FeatureFlag("LPD-107678")
	@Test
	public void testGetProps() throws Exception {
		Map<String, Object> props = getProps();

		JSONArray jsonArray = (JSONArray)props.get("actionItems");

		JSONObject jsonObject = jsonArray.getJSONObject(0);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"href",
				StringBundler.concat(
					themeDisplay.getPathFriendlyURLPublic(),
					GroupConstants.CMS_FRIENDLY_URL, "/e/edit-task/",
					_portal.getClassNameId(
						_cmpTaskObjectDefinition.getClassName()),
					StringPool.SLASH, _cmpTaskObjectEntry.getObjectEntryId(),
					"?redirect=", themeDisplay.getURLCurrent())
			).put(
				"label", "Edit"
			).put(
				"symbolLeft", "pencil"
			).toString(),
			jsonObject.toString(), true);

		jsonObject = jsonArray.getJSONObject(1);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"href",
				StringBundler.concat(
					"/o", _cmpTaskObjectDefinition.getRESTContextPath(),
					"/scopes/", _cmpTaskObjectEntry.getGroupId(),
					"/by-external-reference-code/",
					_cmpTaskObjectEntry.getExternalReferenceCode(),
					"/subscribe")
			).put(
				"label", "Watch Task"
			).put(
				"redirect",
				StringBundler.concat(
					themeDisplay.getPathFriendlyURLPublic(),
					GroupConstants.CMS_FRIENDLY_URL, "/e/task/",
					PortalUtil.getClassNameId(
						_cmpTaskObjectDefinition.getClassName()),
					StringPool.SLASH, _cmpTaskObjectEntry.getObjectEntryId())
			).put(
				"successMessage",
				LanguageUtil.format(
					mockHttpServletRequest, "you-are-successfully-watching-x",
					StringBundler.concat(
						"<strong>",
						MapUtil.getString(
							_cmpTaskObjectEntry.getValues(), "title"),
						"</strong>"))
			).put(
				"symbolLeft", "bell-on"
			).put(
				"target", "asyncPost"
			).toString(),
			jsonObject.toString(), true);

		jsonObject = jsonArray.getJSONObject(2);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"className", "text-danger"
			).put(
				"confirmationMessage",
				_language.format(
					mockHttpServletRequest, "delete-task-confirmation-body",
					_cmpTaskObjectEntryTitle)
			).put(
				"confirmationTitle",
				_language.format(
					mockHttpServletRequest, "delete-asset-confirmation-title",
					_cmpTaskObjectEntryTitle)
			).put(
				"href",
				StringBundler.concat(
					"/o", _cmpTaskObjectDefinition.getRESTContextPath(),
					StringPool.SLASH, _cmpTaskObjectEntry.getObjectEntryId())
			).put(
				"label", "Delete"
			).put(
				"redirect",
				StringBundler.concat(
					themeDisplay.getPathFriendlyURLPublic(),
					GroupConstants.CMS_FRIENDLY_URL, "/projects")
			).put(
				"successMessage",
				_language.format(
					mockHttpServletRequest, "x-was-successfully-deleted",
					StringBundler.concat(
						"<strong>", _cmpTaskObjectEntryTitle, "</strong>"))
			).put(
				"symbolLeft", "trash"
			).put(
				"target", "asyncDelete"
			).toString(),
			jsonObject.toString(), true);

		jsonArray = (JSONArray)props.get("breadcrumbItems");

		jsonObject = jsonArray.getJSONObject(0);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"active", false
			).put(
				"href",
				StringBundler.concat(
					themeDisplay.getPathFriendlyURLPublic(),
					GroupConstants.CMS_FRIENDLY_URL, "/projects")
			).put(
				"label", LanguageUtil.get(mockHttpServletRequest, "projects")
			).toString(),
			jsonObject.toString(), true);

		jsonObject = jsonArray.getJSONObject(1);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"active", false
			).put(
				"href",
				StringBundler.concat(
					themeDisplay.getPathFriendlyURLPublic(),
					GroupConstants.CMS_FRIENDLY_URL, "/e/project/",
					PortalUtil.getClassNameId(
						cmpProjectObjectDefinition.getClassName()),
					StringPool.SLASH, cmpProjectObjectEntry.getObjectEntryId())
			).put(
				"label", cmpProjectObjectEntryTitle
			).toString(),
			jsonObject.toString(), true);

		jsonObject = jsonArray.getJSONObject(2);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"active", true
			).put(
				"href", StringPool.BLANK
			).put(
				"label", _cmpTaskObjectEntryTitle
			).toString(),
			jsonObject.toString(), true);

		Assert.assertTrue((Boolean)props.get("hideSpace"));
		Assert.assertEquals("lg", props.get("size"));

		_addCMPTaskObjectEntry(
			_cmpTaskObjectEntry, WorkflowConstants.ACTION_SAVE_DRAFT);

		ObjectEntry cmpTaskObjectEntry1 = _addCMPTaskObjectEntry(
			_cmpTaskObjectEntry, WorkflowConstants.ACTION_PUBLISH);

		_assertDeleteConfirmationMessage(
			_language.format(
				mockHttpServletRequest,
				"delete-task-and-one-subtask-confirmation-body",
				_cmpTaskObjectEntryTitle));

		ObjectEntry cmpTaskObjectEntry2 = _addCMPTaskObjectEntry(
			cmpTaskObjectEntry1, WorkflowConstants.ACTION_PUBLISH);

		_assertDeleteConfirmationMessage(
			_language.format(
				mockHttpServletRequest,
				"delete-task-and-x-subtasks-confirmation-body",
				new Object[] {_cmpTaskObjectEntryTitle, 2}));

		mockHttpServletRequest = getMockHttpServletRequest(
			_cmpTaskObjectDefinition, cmpTaskObjectEntry2);

		props = getProps();

		jsonArray = (JSONArray)props.get("actionItems");

		jsonObject = jsonArray.getJSONObject(1);

		Assert.assertEquals("Watch Subtask", jsonObject.getString("label"));

		jsonArray = (JSONArray)props.get("breadcrumbItems");

		jsonObject = jsonArray.getJSONObject(2);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"active", false
			).put(
				"href",
				StringBundler.concat(
					themeDisplay.getPathFriendlyURLPublic(),
					GroupConstants.CMS_FRIENDLY_URL, "/e/task/",
					PortalUtil.getClassNameId(
						_cmpTaskObjectDefinition.getClassName()),
					StringPool.SLASH, _cmpTaskObjectEntry.getObjectEntryId())
			).put(
				"label", _cmpTaskObjectEntryTitle
			).toString(),
			jsonObject.toString(), true);

		jsonObject = jsonArray.getJSONObject(3);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"active", false
			).put(
				"href",
				StringBundler.concat(
					themeDisplay.getPathFriendlyURLPublic(),
					GroupConstants.CMS_FRIENDLY_URL, "/e/task/",
					PortalUtil.getClassNameId(
						_cmpTaskObjectDefinition.getClassName()),
					StringPool.SLASH, cmpTaskObjectEntry1.getObjectEntryId())
			).put(
				"label",
				MapUtil.getString(cmpTaskObjectEntry1.getValues(), "title")
			).toString(),
			jsonObject.toString(), true);

		jsonObject = jsonArray.getJSONObject(4);

		JSONAssert.assertEquals(
			JSONUtil.put(
				"active", true
			).put(
				"href", StringPool.BLANK
			).put(
				"label",
				MapUtil.getString(cmpTaskObjectEntry2.getValues(), "title")
			).toString(),
			jsonObject.toString(), true);

		Assert.assertEquals(jsonArray.toString(), 5, jsonArray.length());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_setViewResourcePermission(_cmpTaskObjectEntry, role);
		_setViewResourcePermission(cmpProjectObjectEntry, role);
		_setViewResourcePermission(cmpTaskObjectEntry2, role);

		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			props = getProps();
		}

		jsonArray = (JSONArray)props.get("breadcrumbItems");

		jsonObject = jsonArray.getJSONObject(1);

		Assert.assertEquals(
			cmpProjectObjectEntryTitle, jsonObject.getString("label"));

		Assert.assertEquals(jsonArray.toString(), 3, jsonArray.length());
	}

	@Override
	protected FragmentRenderer getFragmentRenderer() {
		return _fragmentRenderer;
	}

	private ObjectEntry _addCMPTaskObjectEntry(
			ObjectEntry parentCMPTaskObjectEntry, int workflowAction)
		throws Exception {

		return CMPTestUtil.addCMPTaskObjectEntry(
			cmpProjectObjectEntry,
			HashMapBuilder.<String, Serializable>put(
				"r_cmpTaskToCMPTasks_c_cmpTaskId",
				parentCMPTaskObjectEntry.getObjectEntryId()
			).build(),
			workflowAction);
	}

	private void _assertDeleteConfirmationMessage(String confirmationMessage) {
		Map<String, Object> props = getProps();

		JSONArray jsonArray = (JSONArray)props.get("actionItems");

		JSONObject jsonObject = jsonArray.getJSONObject(2);

		Assert.assertEquals(
			confirmationMessage, jsonObject.getString("confirmationMessage"));
	}

	private void _setViewResourcePermission(ObjectEntry objectEntry, Role role)
		throws Exception {

		_resourcePermissionLocalService.setResourcePermissions(
			objectEntry.getCompanyId(), objectEntry.getModelClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(objectEntry.getObjectEntryId()), role.getRoleId(),
			new String[] {ActionKeys.VIEW});
	}

	private ObjectDefinition _cmpTaskObjectDefinition;
	private ObjectEntry _cmpTaskObjectEntry;
	private String _cmpTaskObjectEntryTitle;

	@Inject(
		filter = "component.name=com.liferay.content.marketing.platform.web.internal.fragment.renderer.TaskBreadcrumbComponentSectionFragmentRenderer"
	)
	private FragmentRenderer _fragmentRenderer;

	@Inject
	private Language _language;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private Portal _portal;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private UserLocalService _userLocalService;

}