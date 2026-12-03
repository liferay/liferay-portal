/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.display.context;

import com.liferay.exportimport.kernel.staging.Staging;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.frontend.token.definition.FrontendTokenDefinitionRegistry;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.item.selector.ItemSelector;
import com.liferay.launch.entry.permission.LaunchEntryPermission;
import com.liferay.layout.content.page.editor.constants.ContentPageEditorWebKeys;
import com.liferay.layout.content.page.editor.sidebar.panel.ContentPageEditorSidebarPanel;
import com.liferay.layout.content.page.editor.web.internal.configuration.PageEditorConfiguration;
import com.liferay.layout.content.page.editor.web.internal.manager.FragmentCollectionManager;
import com.liferay.layout.content.page.editor.web.internal.manager.FragmentEntryLinkManager;
import com.liferay.layout.content.page.editor.web.internal.sidebar.panel.BrowserContentPageEditorSidebarPanel;
import com.liferay.layout.content.page.editor.web.internal.sidebar.panel.CommentsContentPageEditorSidebarPanel;
import com.liferay.layout.content.page.editor.web.internal.sidebar.panel.FragmentsContentPageEditorSidebarPanel;
import com.liferay.layout.content.page.editor.web.internal.sidebar.panel.MappingContentPageEditorSidebarPanel;
import com.liferay.layout.content.page.editor.web.internal.sidebar.panel.PageContentPageEditorSidebarPanel;
import com.liferay.layout.content.page.editor.web.internal.sidebar.panel.PageDesignOptionsSidebarPanel;
import com.liferay.layout.content.page.editor.web.internal.sidebar.panel.PageRulesPageEditorSidebarPanel;
import com.liferay.layout.manager.ContentManager;
import com.liferay.layout.manager.LayoutLockManager;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelElementVariationLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelLocalService;
import com.liferay.layout.security.permission.resource.LayoutContentModelResourcePermission;
import com.liferay.layout.utility.page.model.LayoutUtilityPageEntry;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.PortletURLFactory;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutSetLocalService;
import com.liferay.portal.kernel.service.WorkflowDefinitionLinkLocalService;
import com.liferay.portal.kernel.service.permission.LayoutPermission;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.segments.configuration.provider.SegmentsConfigurationProvider;
import com.liferay.segments.manager.SegmentsExperienceManager;
import com.liferay.segments.service.SegmentsEntryService;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.segments.service.SegmentsExperimentRelLocalService;
import com.liferay.staging.StagingGroupHelper;

import jakarta.portlet.PortletRequest;
import jakarta.portlet.RenderResponse;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Pavel Savinov
 */
@Component(
	configurationPid = "com.liferay.layout.content.page.editor.web.internal.configuration.PageEditorConfiguration",
	service = ContentPageEditorDisplayContextProvider.class
)
public class ContentPageEditorDisplayContextProvider {

	public ContentPageEditorDisplayContext getContentPageEditorDisplayContext(
		HttpServletRequest httpServletRequest, RenderResponse renderResponse,
		PortletRequest portletRequest) {

		String className = (String)httpServletRequest.getAttribute(
			ContentPageEditorWebKeys.CLASS_NAME);

		if (Objects.equals(className, Layout.class.getName())) {
			return new ContentPageLayoutEditorDisplayContext(
				_contentPageEditorSidebarPanels, _contentManager,
				_fragmentCollectionManager, _fragmentEntryLinkManager,
				_fragmentEntryLinkLocalService,
				_frontendTokenDefinitionRegistry, _groupLocalService,
				httpServletRequest, _infoItemServiceRegistry,
				_infoSearchClassMapperRegistry, _itemSelector, _jsonFactory,
				_language, _launchEntryPermission, _layoutLocalService,
				_layoutLockManager, _layoutSetLocalService,
				_layoutPageTemplateEntryLocalService,
				_layoutPageTemplateEntryService,
				_layoutPageTemplateStructureLocalService,
				_layoutPageTemplateStructureRelElementVariationLocalService,
				_layoutPageTemplateStructureRelLocalService, _layoutPermission,
				_pageEditorConfiguration, _portal, portletRequest,
				_portletResourcePermission, _portletURLFactory, renderResponse,
				_segmentsConfigurationProvider,
				new SegmentsExperienceManager(_segmentsExperienceLocalService),
				_segmentsExperienceLocalService,
				_segmentsExperimentRelLocalService, _segmentsEntryService,
				_staging, _stagingGroupHelper,
				_workflowDefinitionLinkLocalService);
		}

		if (Objects.equals(className, LayoutUtilityPageEntry.class.getName())) {
			return new ContentPageEditorLayoutUtilityPageEntryDisplayContext(
				_contentPageEditorSidebarPanels, _contentManager,
				_fragmentCollectionManager, _fragmentEntryLinkManager,
				_fragmentEntryLinkLocalService,
				_frontendTokenDefinitionRegistry, httpServletRequest,
				_infoItemServiceRegistry, _infoSearchClassMapperRegistry,
				_itemSelector, _jsonFactory, _language, _launchEntryPermission,
				_layoutLocalService, _layoutLockManager, _layoutSetLocalService,
				_layoutPageTemplateEntryLocalService,
				_layoutPageTemplateEntryService, _layoutPermission,
				_pageEditorConfiguration, _portal, portletRequest,
				_portletResourcePermission, _portletURLFactory, renderResponse,
				_segmentsConfigurationProvider,
				new SegmentsExperienceManager(_segmentsExperienceLocalService),
				_segmentsExperienceLocalService,
				_segmentsExperimentRelLocalService, _segmentsEntryService,
				_staging, _stagingGroupHelper,
				_workflowDefinitionLinkLocalService);
		}

		long classPK = GetterUtil.getLong(
			httpServletRequest.getAttribute(ContentPageEditorWebKeys.CLASS_PK));

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.fetchLayoutPageTemplateEntry(
				classPK);

		boolean pageIsDisplayPage = false;

		if ((layoutPageTemplateEntry != null) &&
			(layoutPageTemplateEntry.getType() ==
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE)) {

			pageIsDisplayPage = true;
		}

		return new ContentPageEditorLayoutPageTemplateDisplayContext(
			_contentPageEditorSidebarPanels, _contentManager,
			_fragmentCollectionManager, _fragmentEntryLinkManager,
			_fragmentEntryLinkLocalService, _frontendTokenDefinitionRegistry,
			httpServletRequest, _infoItemServiceRegistry,
			_infoSearchClassMapperRegistry, _itemSelector, _jsonFactory,
			_language, _launchEntryPermission, _layoutLocalService,
			_layoutLockManager, _layoutSetLocalService,
			_layoutPageTemplateEntryLocalService,
			_layoutPageTemplateEntryService, _layoutPermission,
			_pageEditorConfiguration, pageIsDisplayPage, _portal,
			portletRequest, _portletResourcePermission, _portletURLFactory,
			renderResponse, _segmentsConfigurationProvider,
			new SegmentsExperienceManager(_segmentsExperienceLocalService),
			_segmentsExperienceLocalService, _segmentsExperimentRelLocalService,
			_segmentsEntryService, _staging, _stagingGroupHelper,
			_workflowDefinitionLinkLocalService);
	}

	@Activate
	protected void activate(Map<String, Object> properties) {
		_contentPageEditorSidebarPanels = Arrays.asList(
			new FragmentsContentPageEditorSidebarPanel(
				_language, _layoutPermission),
			new BrowserContentPageEditorSidebarPanel(
				_language, _layoutPermission,
				_layoutContentModelResourcePermission),
			new PageDesignOptionsSidebarPanel(_language, _layoutPermission),
			new PageRulesPageEditorSidebarPanel(
				_language, _layoutPermission,
				_layoutContentModelResourcePermission),
			new PageContentPageEditorSidebarPanel(
				_language, _layoutPermission,
				_layoutContentModelResourcePermission),
			new MappingContentPageEditorSidebarPanel(
				_language, _layoutLocalService, _layoutPermission),
			new CommentsContentPageEditorSidebarPanel(
				_language, _layoutLocalService, _layoutPermission));

		modified(properties);
	}

	@Modified
	protected void modified(Map<String, Object> properties) {
		_pageEditorConfiguration = ConfigurableUtil.createConfigurable(
			PageEditorConfiguration.class, properties);
	}

	@Reference
	private ContentManager _contentManager;

	private List<ContentPageEditorSidebarPanel> _contentPageEditorSidebarPanels;

	@Reference
	private FragmentCollectionManager _fragmentCollectionManager;

	@Reference
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Reference
	private FragmentEntryLinkManager _fragmentEntryLinkManager;

	@Reference
	private FrontendTokenDefinitionRegistry _frontendTokenDefinitionRegistry;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;

	@Reference
	private ItemSelector _itemSelector;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private Language _language;

	@Reference
	private LaunchEntryPermission _launchEntryPermission;

	@Reference
	private LayoutContentModelResourcePermission
		_layoutContentModelResourcePermission;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutLockManager _layoutLockManager;

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Reference
	private LayoutPageTemplateEntryService _layoutPageTemplateEntryService;

	@Reference
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Reference
	private LayoutPageTemplateStructureRelElementVariationLocalService
		_layoutPageTemplateStructureRelElementVariationLocalService;

	@Reference
	private LayoutPageTemplateStructureRelLocalService
		_layoutPageTemplateStructureRelLocalService;

	@Reference
	private LayoutPermission _layoutPermission;

	@Reference
	private LayoutSetLocalService _layoutSetLocalService;

	private volatile PageEditorConfiguration _pageEditorConfiguration;

	@Reference
	private Portal _portal;

	@Reference(
		target = "(resource.name=" + FragmentConstants.RESOURCE_NAME + ")"
	)
	private PortletResourcePermission _portletResourcePermission;

	@Reference
	private PortletURLFactory _portletURLFactory;

	@Reference
	private SegmentsConfigurationProvider _segmentsConfigurationProvider;

	@Reference
	private SegmentsEntryService _segmentsEntryService;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Reference
	private SegmentsExperimentRelLocalService
		_segmentsExperimentRelLocalService;

	@Reference
	private Staging _staging;

	@Reference
	private StagingGroupHelper _stagingGroupHelper;

	@Reference
	private WorkflowDefinitionLinkLocalService
		_workflowDefinitionLinkLocalService;

}