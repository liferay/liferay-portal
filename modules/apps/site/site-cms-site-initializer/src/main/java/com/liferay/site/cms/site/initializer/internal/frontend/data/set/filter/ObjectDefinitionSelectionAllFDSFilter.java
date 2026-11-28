/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.frontend.data.set.filter;

import com.liferay.frontend.data.set.filter.FDSFilter;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerList;
import com.liferay.osgi.service.tracker.collections.list.ServiceTrackerListFactory;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.site.cms.site.initializer.contributor.CMSStructureObjectFolderContributor;
import com.liferay.site.cms.site.initializer.internal.constants.CMSSiteInitializerFDSNames;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * @author Roberto Díaz
 */
@Component(
	property = {
		"frontend.data.set.name=" + CMSSiteInitializerFDSNames.ALL_RELATED_ASSETS_SECTION,
		"frontend.data.set.name=" + CMSSiteInitializerFDSNames.ALL_SECTION,
		"frontend.data.set.name=" + CMSSiteInitializerFDSNames.RECYCLE_BIN_SECTION,
		"service.ranking:Integer=100"
	},
	service = FDSFilter.class
)
public class ObjectDefinitionSelectionAllFDSFilter
	extends BaseObjectDefinitionSelectionFDSFilter {

	@Activate
	protected void activate(BundleContext bundleContext) {
		_cmsStructureObjectFolderContributors = ServiceTrackerListFactory.open(
			bundleContext, CMSStructureObjectFolderContributor.class);
	}

	@Deactivate
	protected void deactivate() {
		_cmsStructureObjectFolderContributors.close();
	}

	@Override
	protected String[] getExcludedObjectDefinitionExternalReferenceCodes() {
		return new String[] {
			ObjectEntryFolderConstants.
				EXTERNAL_REFERENCE_CODE_OBJECT_ENTRY_FOLDER
		};
	}

	@Override
	protected String[] getObjectFolderExternalReferenceCodes() {
		return ArrayUtil.append(
			new String[] {
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
				ObjectFolderConstants.EXTERNAL_REFERENCE_CODE_FILE_TYPES
			},
			TransformUtil.transformToArray(
				_cmsStructureObjectFolderContributors.toList(),
				CMSStructureObjectFolderContributor::
					getObjectFolderExternalReferenceCode,
				String.class));
	}

	private ServiceTrackerList<CMSStructureObjectFolderContributor>
		_cmsStructureObjectFolderContributors;

}