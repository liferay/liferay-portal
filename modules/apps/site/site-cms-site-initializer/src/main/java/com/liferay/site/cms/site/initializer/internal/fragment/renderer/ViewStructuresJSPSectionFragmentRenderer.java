/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.fragment.renderer;

import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.site.cms.site.initializer.contributor.CMSStructureObjectFolderContributor;
import com.liferay.site.cms.site.initializer.internal.display.context.ViewStructuresDisplayContext;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Comparator;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * @author Sam Ziemer
 */
@Component(service = FragmentRenderer.class)
public class ViewStructuresJSPSectionFragmentRenderer
	extends BaseJSPSectionFragmentRenderer<ViewStructuresDisplayContext> {

	@Override
	public String getCollectionKey() {
		return "sections";
	}

	@Override
	public String getLabelKey() {
		return "structures";
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_cmsStructureObjectFolderContributors = ServiceTrackerListFactory.open(
			bundleContext, CMSStructureObjectFolderContributor.class,
			Comparator.naturalOrder());
	}

	@Deactivate
	protected void deactivate() {
		_cmsStructureObjectFolderContributors.close();
	}

	@Override
	protected ViewStructuresDisplayContext getDisplayContext(
		HttpServletRequest httpServletRequest) {

		return new ViewStructuresDisplayContext(
			_cmsStructureObjectFolderContributors, httpServletRequest);
	}

	@Override
	protected String getJSPPath() {
		return "/view_structures.jsp";
	}

	private ServiceTrackerList<CMSStructureObjectFolderContributor>
		_cmsStructureObjectFolderContributors;

}