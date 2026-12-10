/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.form.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.exception.FormInstanceSettingsStorageTypeException;
import com.liferay.dynamic.data.mapping.model.DDMFormInstance;
import com.liferay.dynamic.data.mapping.service.DDMFormInstanceLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.LiferayPortletURL;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Paulo Pereira
 */
@RunWith(Arquillian.class)
public class SaveFormInstanceMVCActionCommandTest {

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
	public void testSaveFormInstanceWithAvailableStorageType()
		throws Exception {

		_saveFormInstance("default");

		List<DDMFormInstance> ddmFormInstances =
			_ddmFormInstanceLocalService.getFormInstances(_group.getGroupId());

		DDMFormInstance ddmFormInstance = ddmFormInstances.get(0);

		Assert.assertEquals("default", ddmFormInstance.getStorageType());

		Assert.assertEquals(
			ddmFormInstances.toString(), 1, ddmFormInstances.size());
	}

	@Test
	public void testSaveFormInstanceWithUnavailableStorageType()
		throws Exception {

		AssertUtils.assertFailure(
			FormInstanceSettingsStorageTypeException.class,
			"The selected storage type is not available.",
			() -> _saveFormInstance(RandomTestUtil.randomString()));

		Assert.assertEquals(
			0,
			_ddmFormInstanceLocalService.getFormInstancesCount(
				_group.getGroupId()));
	}

	private String _read(String fileName) throws Exception {
		Class<?> clazz = getClass();

		return StringUtil.read(
			clazz.getResourceAsStream("dependencies/" + fileName));
	}

	private void _saveFormInstance(String storageType) throws Exception {
		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(
			"description",
			JSONUtil.put(
				"en_US", ""
			).toString());
		mockLiferayPortletActionRequest.addParameter(
			"groupId", String.valueOf(_group.getGroupId()));
		mockLiferayPortletActionRequest.addParameter(
			"name",
			JSONUtil.put(
				"en_US", RandomTestUtil.randomString()
			).toString());
		mockLiferayPortletActionRequest.addParameter(
			"serializedFormBuilderContext",
			_read("serialized-form-builder-context.json"));
		mockLiferayPortletActionRequest.addParameter(
			"serializedSettingsContext",
			StringUtil.replace(
				_read("serialized-settings-context.json"), "[$STORAGE_TYPE$]",
				storageType));

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY,
			ContentLayoutTestUtil.getThemeDisplay(
				_companyLocalService.getCompany(_group.getCompanyId()), _group,
				LayoutTestUtil.addTypePortletLayout(_group.getGroupId())));

		ReflectionTestUtil.invoke(
			_mvcActionCommand, "doService",
			new Class<?>[] {
				ActionRequest.class, ActionResponse.class,
				LiferayPortletURL.class
			},
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse(),
			new MockLiferayPortletURL());
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DDMFormInstanceLocalService _ddmFormInstanceLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject(
		filter = "mvc.command.name=/dynamic_data_mapping_form/save_form_instance"
	)
	private MVCActionCommand _mvcActionCommand;

}