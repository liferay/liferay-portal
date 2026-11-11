/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.item.selector.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.frontend.taglib.clay.servlet.taglib.VerticalCard;
import com.liferay.item.selector.ItemSelectorViewDescriptor;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.test.util.LayoutPageTemplateTestUtil;
import com.liferay.layout.test.util.DesignLibraryTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.dao.search.SearchContainer;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.LayoutPrototype;
import com.liferay.portal.kernel.module.util.BundleUtil;
import com.liferay.portal.kernel.service.LayoutPrototypeLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.BundleContextTestUtil;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletURL;

import jakarta.servlet.http.HttpServletRequest;

import java.lang.reflect.Constructor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Georgel Pop
 */
@FeatureFlags(
	featureFlags = {@FeatureFlag("LPD-57283"), @FeatureFlag("LPD-81022")}
)
@RunWith(Arquillian.class)
public class MasterLayoutPageTemplateEntryItemSelectorViewDescriptorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		FeatureFlagTestUtil.invokeFeatureFlagListeners(
			_group.getCompanyId(), true, "LPD-57283");
	}

	@Test
	@TestInfo("LPD-108824")
	public void testGetItemDescriptor() throws Exception {
		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			_group.getGroupId(), true);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_addDefaultMasterLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId());

		ItemSelectorViewDescriptor.ItemDescriptor itemDescriptor =
			ReflectionTestUtil.invoke(
				_getMasterLayoutPageTemplateEntryItemSelectorViewDescriptor(
					designLibraryGroup, _group.getGroupId()),
				"getItemDescriptor",
				new Class<?>[] {LayoutPageTemplateEntry.class},
				layoutPageTemplateEntry);

		VerticalCard verticalCard = itemDescriptor.getVerticalCard(
			new MockLiferayPortletRenderRequest(), null);

		Assert.assertEquals("check-circle", verticalCard.getStickerIcon());
	}

	@Test
	@TestInfo("LPD-109972")
	public void testGetSearchContainer() throws Exception {
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		_testGetSearchContainer(layoutPageTemplateEntry);

		_testGetSearchContainerWithDesignLibraryDefaultMasterLayout();
		_testGetSearchContainerWithLayoutPrototypeGroup(
			layoutPageTemplateEntry);
	}

	@Test
	@TestInfo("LPD-109972")
	public void testIsShowBreadcrumb() throws Exception {
		Assert.assertFalse(
			ReflectionTestUtil.invoke(
				_getMasterLayoutPageTemplateEntryItemSelectorViewDescriptor(
					_group, _group.getGroupId()),
				"isShowBreadcrumb", new Class<?>[0]));

		DesignLibraryTestUtil.addDesignLibraryGroup(_group.getGroupId(), true);

		Assert.assertTrue(
			ReflectionTestUtil.invoke(
				_getMasterLayoutPageTemplateEntryItemSelectorViewDescriptor(
					_group, _group.getGroupId()),
				"isShowBreadcrumb", new Class<?>[0]));
	}

	private LayoutPageTemplateEntry _addDefaultMasterLayoutPageTemplateEntry(
			long groupId)
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				groupId, LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		return _layoutPageTemplateEntryLocalService.
			updateLayoutPageTemplateEntry(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(), true);
	}

	private List<String> _getDefaultMasterLayoutPageTemplateEntryNames(
			Group group, long refererGroupId)
		throws Exception {

		return TransformUtil.transform(
			ListUtil.filter(
				_getMasterLayoutPageTemplateEntries(group, refererGroupId),
				LayoutPageTemplateEntry::isDefaultTemplate),
			LayoutPageTemplateEntry::getName);
	}

	private List<LayoutPageTemplateEntry> _getMasterLayoutPageTemplateEntries(
			Group group, long refererGroupId)
		throws Exception {

		SearchContainer<LayoutPageTemplateEntry> searchContainer =
			ReflectionTestUtil.invoke(
				_getMasterLayoutPageTemplateEntryItemSelectorViewDescriptor(
					group, refererGroupId),
				"getSearchContainer", new Class<?>[0]);

		return searchContainer.getResults();
	}

	private Object _getMasterLayoutPageTemplateEntryItemSelectorViewDescriptor(
			Group group, long refererGroupId)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_REQUEST,
			new MockLiferayResourceRequest());

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setLocale(LocaleUtil.US);
		themeDisplay.setRefererGroupId(refererGroupId);
		themeDisplay.setScopeGroupId(group.getGroupId());

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		Bundle bundle = BundleUtil.getBundle(
			BundleContextTestUtil.getBundleContext(
				MasterLayoutPageTemplateEntryItemSelectorViewDescriptorTest.
					class),
			"com.liferay.layout.admin.web");

		Class<?> clazz = bundle.loadClass(
			"com.liferay.layout.admin.web.internal.item.selector." +
				"MasterLayoutPageTemplateEntryItemSelectorViewDescriptor");

		Constructor<?> constructor = clazz.getConstructor(
			HttpServletRequest.class, PortletURL.class);

		return constructor.newInstance(
			mockHttpServletRequest, new MockLiferayPortletURL());
	}

	private List<String> _getMasterLayoutPageTemplateEntryNames(Group group)
		throws Exception {

		return TransformUtil.transform(
			_getMasterLayoutPageTemplateEntries(group, _group.getGroupId()),
			LayoutPageTemplateEntry::getName);
	}

	private void _testGetSearchContainer(
			LayoutPageTemplateEntry layoutPageTemplateEntry)
		throws Exception {

		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			_group.getGroupId(), true);

		LayoutPageTemplateEntry designLibraryLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				designLibraryGroup.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
				WorkflowConstants.STATUS_APPROVED);

		Group disconnectedDesignLibraryGroup =
			DesignLibraryTestUtil.addDesignLibraryGroup(
				_group.getGroupId(), false);

		LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
			disconnectedDesignLibraryGroup.getGroupId(),
			LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			Arrays.asList("Blank", layoutPageTemplateEntry.getName()),
			_getMasterLayoutPageTemplateEntryNames(_group));
		Assert.assertEquals(
			Arrays.asList(designLibraryLayoutPageTemplateEntry.getName()),
			_getMasterLayoutPageTemplateEntryNames(designLibraryGroup));
		Assert.assertEquals(
			Collections.emptyList(),
			_getMasterLayoutPageTemplateEntryNames(
				disconnectedDesignLibraryGroup));
	}

	private void _testGetSearchContainerWithDesignLibraryDefaultMasterLayout()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		Assert.assertEquals(
			Arrays.asList("Blank"),
			_getDefaultMasterLayoutPageTemplateEntryNames(
				group, group.getGroupId()));

		Group designLibraryGroup = DesignLibraryTestUtil.addDesignLibraryGroup(
			group.getGroupId(), true);

		_addDefaultMasterLayoutPageTemplateEntry(
			designLibraryGroup.getGroupId());

		Assert.assertEquals(
			Collections.emptyList(),
			_getDefaultMasterLayoutPageTemplateEntryNames(
				group, group.getGroupId()));
	}

	private void _testGetSearchContainerWithLayoutPrototypeGroup(
			LayoutPageTemplateEntry layoutPageTemplateEntry)
		throws Exception {

		_layoutPageTemplateEntryLocalService.updateLayoutPageTemplateEntry(
			layoutPageTemplateEntry.getLayoutPageTemplateEntryId(), true);

		LayoutPageTemplateEntry widgetPageLayoutPageTemplateEntry =
			LayoutPageTemplateTestUtil.addLayoutPageTemplateEntry(
				_group.getGroupId(),
				LayoutPageTemplateEntryTypeConstants.WIDGET_PAGE,
				WorkflowConstants.STATUS_APPROVED);

		LayoutPrototype layoutPrototype =
			_layoutPrototypeLocalService.getLayoutPrototype(
				widgetPageLayoutPageTemplateEntry.getLayoutPrototypeId());

		Assert.assertEquals(
			Arrays.asList(layoutPageTemplateEntry.getName()),
			_getDefaultMasterLayoutPageTemplateEntryNames(
				layoutPrototype.getGroup(), 0));
	}

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject
	private LayoutPrototypeLocalService _layoutPrototypeLocalService;

}