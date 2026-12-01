/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.DesignLibraryTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.LayoutPrototype;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCRenderCommand;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.service.LayoutPrototypeLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class SelectLayoutPageTemplateEntryDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@FeatureFlags(
		featureFlags = {@FeatureFlag("LPD-57283"), @FeatureFlag("LPD-81022")}
	)
	@Test
	@TestInfo("LPD-109972")
	public void testGetMasterLayoutPageTemplateEntries() throws Exception {
		Group group = GroupTestUtil.addGroup();

		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			group.getCompanyId(), true, "LPD-57283");

		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			group.getGroupId(), true);
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		_testGetMasterLayoutPageTemplateEntries(
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED),
			group, layoutPageTemplateEntry);
		_testGetMasterLayoutPageTemplateEntriesWithLayoutPrototype(
			group, layoutPageTemplateEntry);
	}

	@FeatureFlags(
		featureFlags = @FeatureFlag(enable = false, value = "LPD-76864")
	)
	@Test
	@TestInfo("LPD-89086")
	public void testGetTypes() throws Exception {
		List<String> types = ReflectionTestUtil.invoke(
			_getSelectLayoutPageTemplateEntryDisplayContext(
				_getMockLiferayPortletRenderRequest()),
			"getTypes", new Class<?>[0]);

		Assert.assertTrue(types.containsAll(Arrays.asList(_TYPES)));
		Assert.assertEquals(types.toString(), _TYPES.length, types.size());
	}

	@FeatureFlags(featureFlags = @FeatureFlag(value = "LPD-76864"))
	@Test
	@TestInfo("LPD-89086")
	public void testGetTypesWithWidgetPageDeprecationFeatureFlag()
		throws Exception {

		List<String> types = ReflectionTestUtil.invoke(
			_getSelectLayoutPageTemplateEntryDisplayContext(
				_getMockLiferayPortletRenderRequest()),
			"getTypes", new Class<?>[0]);

		Assert.assertTrue(types.containsAll(Arrays.asList(_TYPES_WITH_FF)));
		Assert.assertEquals(
			types.toString(), _TYPES_WITH_FF.length, types.size());
	}

	private List<String> _getMasterLayoutPageTemplateEntryNames(
			long scopeGroupId)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG, null);

		ThemeDisplay themeDisplay =
			(ThemeDisplay)mockLiferayPortletRenderRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		themeDisplay.setLocale(LocaleUtil.US);
		themeDisplay.setScopeGroupId(scopeGroupId);

		List<LayoutPageTemplateEntry> masterLayoutPageTemplateEntries =
			ReflectionTestUtil.invoke(
				_getSelectLayoutPageTemplateEntryDisplayContext(
					mockLiferayPortletRenderRequest),
				"getMasterLayoutPageTemplateEntries", new Class<?>[0]);

		return TransformUtil.transform(
			masterLayoutPageTemplateEntries, LayoutPageTemplateEntry::getName);
	}

	private MockLiferayPortletRenderRequest
			_getMockLiferayPortletRenderRequest()
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			CompanyLocalServiceUtil.getCompany(TestPropsValues.getCompanyId()));

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockLiferayPortletRenderRequest;
	}

	private Object _getSelectLayoutPageTemplateEntryDisplayContext(
			MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest)
		throws Exception {

		_mvcRenderCommand.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return mockLiferayPortletRenderRequest.getAttribute(
			"com.liferay.layout.admin.web.internal.display.context." +
				"SelectLayoutPageTemplateEntryDisplayContext");
	}

	private void _testGetMasterLayoutPageTemplateEntries(
			LayoutPageTemplateEntry designLibraryLayoutPageTemplateEntry,
			Group group, LayoutPageTemplateEntry layoutPageTemplateEntry)
		throws Exception {

		Group disconnectedDesignLibraryGroup =
			DesignLibraryTestUtil.addDesignLibraryGroup(
				group.getGroupId(), false);

		LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
			disconnectedDesignLibraryGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			Arrays.asList(
				"Blank", layoutPageTemplateEntry.getName(),
				designLibraryLayoutPageTemplateEntry.getName()),
			_getMasterLayoutPageTemplateEntryNames(group.getGroupId()));
	}

	private void _testGetMasterLayoutPageTemplateEntriesWithLayoutPrototype(
			Group group, LayoutPageTemplateEntry layoutPageTemplateEntry)
		throws Exception {

		LayoutPageTemplateEntry widgetPageLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		LayoutPrototype layoutPrototype =
			_layoutPrototypeLocalService.getLayoutPrototype(
				widgetPageLayoutPageTemplateEntry.getLayoutPrototypeId());

		Assert.assertEquals(
			Arrays.asList("Blank", layoutPageTemplateEntry.getName()),
			_getMasterLayoutPageTemplateEntryNames(
				layoutPrototype.getGroupId()));
	}

	private static final String[] _TYPES = {
		LayoutConstants.TYPE_EMBEDDED, LayoutConstants.TYPE_LINK_TO_LAYOUT,
		LayoutConstants.TYPE_NODE, LayoutConstants.TYPE_URL
	};

	private static final String[] _TYPES_WITH_FF = {
		LayoutConstants.TYPE_EMBEDDED,
		LayoutConstants.TYPE_FULL_PAGE_APPLICATION,
		LayoutConstants.TYPE_LINK_TO_LAYOUT, LayoutConstants.TYPE_NODE,
		LayoutConstants.TYPE_PANEL, LayoutConstants.TYPE_PORTLET,
		LayoutConstants.TYPE_URL
	};

	@Inject
	private LayoutPrototypeLocalService _layoutPrototypeLocalService;

	@Inject(
		filter = "component.name=com.liferay.layout.admin.web.internal.portlet.action.SelectLayoutPageTemplateEntryMVCRenderCommand"
	)
	private MVCRenderCommand _mvcRenderCommand;

}