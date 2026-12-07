/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.lazy.referencing.LazyReferencingThreadLocal;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.TimeZoneUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowHandler;
import com.liferay.portal.kernel.workflow.WorkflowHandlerRegistryUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.workflow.constants.WorkflowDefinitionConstants;
import com.liferay.portal.workflow.constants.WorkflowWebKeys;
import com.liferay.portal.workflow.kaleo.model.KaleoDefinition;
import com.liferay.portal.workflow.kaleo.service.KaleoDefinitionLocalService;
import com.liferay.portal.workflow.portlet.tab.WorkflowPortletTab;

import java.util.Locale;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jhosseph Gonzalez
 */
@RunWith(Arquillian.class)
public class WorkflowDefinitionLinkDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testGetWorkflowDefinitionLabel() throws Exception {
		String externalReferenceCode = RandomTestUtil.randomString();

		_kaleoDefinition = _getOrAddEmptyKaleoDefinition(externalReferenceCode);

		_addWorkflowDefinitionLink(_kaleoDefinition);

		Assert.assertEquals(
			externalReferenceCode,
			ReflectionTestUtil.invoke(
				_getWorkflowDefinitionLinkDisplayContext(),
				"getWorkflowDefinitionLabel",
				new Class<?>[] {WorkflowHandler.class},
				WorkflowHandlerRegistryUtil.getWorkflowHandler(
					BlogsEntry.class.getName())));
	}

	@Test
	public void testIsWorkflowDefinitionActive() throws Exception {
		_kaleoDefinition = _getOrAddEmptyKaleoDefinition(
			RandomTestUtil.randomString());

		_addWorkflowDefinitionLink(_kaleoDefinition);

		Object workflowDefinitionLinkDisplayContext =
			_getWorkflowDefinitionLinkDisplayContext();

		Object workflowDefinitionLinkSearchEntry = ReflectionTestUtil.invoke(
			workflowDefinitionLinkDisplayContext,
			"createWorkflowDefinitionLinkSearchEntry",
			new Class<?>[] {WorkflowHandler.class, Locale.class},
			WorkflowHandlerRegistryUtil.getWorkflowHandler(
				BlogsEntry.class.getName()),
			LocaleUtil.getDefault());

		Assert.assertFalse(
			ReflectionTestUtil.invoke(
				workflowDefinitionLinkDisplayContext,
				"isWorkflowDefinitionActive",
				new Class<?>[] {workflowDefinitionLinkSearchEntry.getClass()},
				workflowDefinitionLinkSearchEntry));
	}

	private void _addWorkflowDefinitionLink(KaleoDefinition kaleoDefinition)
		throws Exception {

		_workflowDefinitionLinkLocalService.addWorkflowDefinitionLink(
			null, TestPropsValues.getUserId(), _group.getCompanyId(),
			_group.getGroupId(), BlogsEntry.class.getName(), 0, 0,
			kaleoDefinition.getName(), kaleoDefinition.getVersion());
	}

	private KaleoDefinition _getOrAddEmptyKaleoDefinition(
			String externalReferenceCode)
		throws Exception {

		try (SafeCloseable safeCloseable =
				LazyReferencingThreadLocal.setEnabledWithSafeCloseable(true)) {

			return _kaleoDefinitionLocalService.getOrAddEmptyKaleoDefinition(
				externalReferenceCode, RandomTestUtil.randomString(),
				WorkflowDefinitionConstants.SCOPE_ALL, false,
				ServiceContextTestUtil.getServiceContext(
					_group.getGroupId(), TestPropsValues.getUserId()));
		}
	}

	private ThemeDisplay _getThemeDisplay() throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(TestPropsValues.getUser()));
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setTimeZone(TimeZoneUtil.getDefault());
		themeDisplay.setUser(TestPropsValues.getUser());

		return themeDisplay;
	}

	private Object _getWorkflowDefinitionLinkDisplayContext() throws Exception {
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay());

		_workflowPortletTab.prepareRender(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return mockLiferayPortletRenderRequest.getAttribute(
			WorkflowWebKeys.WORKFLOW_DEFINITION_LINK_DISPLAY_CONTEXT);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@DeleteAfterTestRun
	private KaleoDefinition _kaleoDefinition;

	@Inject
	private KaleoDefinitionLocalService _kaleoDefinitionLocalService;

	@Inject
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

	@Inject(
		filter = "portal.workflow.tabs.name=" + WorkflowWebKeys.WORKFLOW_TAB_DEFINITION_LINK
	)
	private WorkflowPortletTab _workflowPortletTab;

}