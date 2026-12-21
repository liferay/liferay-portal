/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class ViewHomeWorkflowTasksDisplayContextTest
	extends BaseDisplayContextTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo({"LPD-114537", "LPD-122790"})
	public void testGetReactData() throws Exception {
		ObjectFolder objectFolder =
			objectFolderLocalService.getObjectFolderByExternalReferenceCode(
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
				TestPropsValues.getCompanyId());

		for (int i = 0; i < 6; i++) {
			_objectDefinitions.add(
				addCustomObjectDefinition(
					objectFolder.getObjectFolderId(), true, false,
					ObjectDefinitionConstants.SCOPE_DEPOT,
					WorkflowConstants.STATUS_APPROVED));
		}

		Map<String, Object> reactData = _getReactData();

		JSONArray objectDefinitionsJSONArray = (JSONArray)reactData.get(
			"objectDefinitions");

		Set<String> externalReferenceCodes = new HashSet<>();

		for (int i = 0; i < objectDefinitionsJSONArray.length(); i++) {
			JSONObject objectDefinitionJSONObject =
				objectDefinitionsJSONArray.getJSONObject(i);

			externalReferenceCodes.add(
				objectDefinitionJSONObject.getString("externalReferenceCode"));
		}

		for (ObjectDefinition objectDefinition : _objectDefinitions) {
			Assert.assertTrue(
				externalReferenceCodes.contains(
					objectDefinition.getExternalReferenceCode()));
		}

		String workflowTaskURL = (String)reactData.get("workflowTaskURL");

		Assert.assertEquals(
			PortletKeys.MY_WORKFLOW_TASK,
			HttpComponentsUtil.getParameter(workflowTaskURL, "p_p_id", false));

		_testGetReactDataWithCMPTaskObjectDefinition();
	}

	private Map<String, Object> _getReactData() throws Exception {
		_fragmentRenderer.render(
			fragmentRendererContext, mockHttpServletRequest,
			new MockHttpServletResponse());

		return ReflectionTestUtil.invoke(
			mockHttpServletRequest.getAttribute(
				"com.liferay.site.cms.site.initializer.internal.display." +
					"context.ViewHomeWorkflowTasksDisplayContext"),
			"getReactData", new Class<?>[0]);
	}

	private void _testGetReactDataWithCMPTaskObjectDefinition()
		throws Exception {

		ObjectDefinition cmpTaskObjectDefinition =
			objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					"L_CMP_TASK", TestPropsValues.getCompanyId());

		if (cmpTaskObjectDefinition == null) {
			ObjectDefinition objectDefinition =
				ObjectDefinitionTestUtil.addModifiableSystemObjectDefinition(
					TestPropsValues.getUserId(), null,
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString()),
					ObjectDefinitionTestUtil.
						getRandomModifiableSystemObjectDefinitionName(),
					null, null,
					LocalizedMapUtil.getLocalizedMap(
						RandomTestUtil.randomString()),
					ObjectDefinitionConstants.SCOPE_COMPANY, null, 1,
					Collections.emptyList());

			cmpTaskObjectDefinition =
				objectDefinitionLocalService.updateExternalReferenceCode(
					objectDefinition.getObjectDefinitionId(), "L_CMP_TASK");

			_objectDefinitions.add(cmpTaskObjectDefinition);
		}

		Map<String, Object> reactData = _getReactData();

		Map<String, Object> assigneeFilter = (Map<String, Object>)reactData.get(
			"assigneeFilter");

		Assert.assertEquals("cmpAssignTo", assigneeFilter.get("id"));
		Assert.assertEquals(
			StringBundler.concat(
				portal.getClassNameId(User.class), StringPool.UNDERLINE,
				TestPropsValues.getUserId()),
			assigneeFilter.get("value"));

		Assert.assertEquals(
			portal.getClassNameId(cmpTaskObjectDefinition.getClassName()),
			reactData.get("cmpTaskClassNameId"));
		Assert.assertEquals(
			"com.liferay.content.marketing.platform.web-all-tasks",
			reactData.get("tasksSectionFDSName"));
	}

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.fragment.renderer.ViewHomeWorkflowTasksJSPSectionFragmentRenderer"
	)
	private FragmentRenderer _fragmentRenderer;

	@DeleteAfterTestRun
	private final List<ObjectDefinition> _objectDefinitions = new ArrayList<>();

}