/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.fragment.renderer;

import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.headless.asset.library.resource.v1_0.AssetLibraryResource;
import com.liferay.object.service.ObjectDefinitionService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.search.rest.resource.v1_0.SearchResultResource;
import com.liferay.site.cms.site.initializer.contributor.CMSSectionTypeContributor;
import com.liferay.site.cms.site.initializer.internal.display.context.ViewRecycleBinSectionDisplayContext;
import com.liferay.trash.TrashHelper;

import jakarta.servlet.http.HttpServletRequest;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Pedro Leite
 */
@Component(service = FragmentRenderer.class)
public class ViewRecycleBinJSPSectionFragmentRenderer
	extends BaseJSPSectionFragmentRenderer
		<ViewRecycleBinSectionDisplayContext> {

	@Override
	public String getLabelKey() {
		return "recycle-bin";
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_cmsSectionTypeContributors = ServiceTrackerListFactory.open(
			bundleContext, CMSSectionTypeContributor.class);
	}

	@Deactivate
	protected void deactivate() {
		_cmsSectionTypeContributors.close();
	}

	@Override
	protected ViewRecycleBinSectionDisplayContext getDisplayContext(
			HttpServletRequest httpServletRequest)
		throws PortalException {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		return new ViewRecycleBinSectionDisplayContext(
			_assetLibraryResourceFactory, _cmsSectionTypeContributors,
			_depotEntryLocalService, themeDisplay.getScopeGroupId(),
			groupLocalService, httpServletRequest, language,
			_objectDefinitionService, _objectEntryFolderLocalService, _portal,
			_searchResultResourceFactory,
			translationInfoItemFieldValuesExporterRegistry, _trashHelper);
	}

	@Override
	protected String getJSPPath() {
		return "/view_recycle_bin.jsp";
	}

	@Reference
	private AssetLibraryResource.Factory _assetLibraryResourceFactory;

	private ServiceTrackerList<CMSSectionTypeContributor>
		_cmsSectionTypeContributors;

	@Reference
	private DepotEntryLocalService _depotEntryLocalService;

	@Reference
	private ObjectDefinitionService _objectDefinitionService;

	@Reference
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Reference
	private Portal _portal;

	@Reference
	private SearchResultResource.Factory _searchResultResourceFactory;

	@Reference
	private TrashHelper _trashHelper;

}