/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.upgrade.registry;

import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.rest.filter.factory.FilterFactory;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryFolderLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepository;
import com.liferay.portal.kernel.security.permission.ResourceActions;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.site.cms.site.initializer.internal.upgrade.v1_0_0.CMSDefaultPermissionsUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v1_0_0.CMSObjectRelationshipEdgeUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v2_0_0.CMSBulkActionTaskTaskResultUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_1.CMSObjectFolderPermissionsUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_10.CMSObjectEntrySubscriptionUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_11.CMSObjectEntrySubscribePermissionUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_12.CMSPageBarEscapeRedirectUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_13.CMSSidebarFragmentUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_14.CMSPageBarContentHubUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_2.CMSAdministratorRoleUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_3.CMSFileTypeDisplayPageUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_4.CMSFileTypeFriendlyURLUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_5.CMSSpaceAdministratorRoleUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_6.CMSPlanningAndTasksPagesUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_7.CMSCommentRatingsUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_8.CMSPermissionsPageUpgradeProcess;
import com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_9.CMSPageBarBackURLUpgradeProcess;
import com.liferay.site.navigation.service.SiteNavigationMenuItemLocalService;
import com.liferay.site.navigation.service.SiteNavigationMenuLocalService;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Adolfo Pérez
 * @author Víctor Galán
 */
@Component(service = UpgradeStepRegistrator.class)
public class SiteCMSSiteInitializerUpgradeStepRegistrator
	implements UpgradeStepRegistrator {

	@Override
	public void register(Registry registry) {
		registry.registerInitialization();

		registry.register(
			"0.0.1", "1.0.0",
			new CMSDefaultPermissionsUpgradeProcess(
				_filterFactory, _groupLocalService,
				_objectDefinitionLocalService, _objectEntryFolderLocalService));

		registry.register(
			"1.0.0", "2.0.0",
			new CMSObjectRelationshipEdgeUpgradeProcess(
				_companyLocalService, _objectDefinitionLocalService,
				_objectFolderLocalService, _objectRelationshipLocalService));

		registry.register(
			"2.0.0", "3.0.0",
			new CMSBulkActionTaskTaskResultUpgradeProcess(
				_companyLocalService, _objectDefinitionLocalService,
				_objectFieldLocalService));

		registry.register(
			"3.0.0", "3.0.1",
			new CMSObjectFolderPermissionsUpgradeProcess(
				_companyLocalService, _objectFolderLocalService,
				_resourceActionLocalService, _resourcePermissionLocalService,
				_roleLocalService));

		registry.register(
			"3.0.1", "3.0.2",
			new CMSAdministratorRoleUpgradeProcess(
				_companyLocalService, _roleLocalService));

		registry.register(
			"3.0.2", "3.0.3",
			new CMSFileTypeDisplayPageUpgradeProcess(
				_classNameLocalService, _companyLocalService,
				_fragmentEntryLinkLocalService, _groupLocalService,
				_layoutLocalService, _layoutPageTemplateEntryLocalService,
				_layoutPageTemplateStructureLocalService,
				_objectDefinitionLocalService, _objectFolderLocalService,
				_segmentsExperienceLocalService));

		registry.register(
			"3.0.3", "3.0.4",
			new CMSFileTypeFriendlyURLUpgradeProcess(
				_companyLocalService, _objectDefinitionLocalService,
				_objectEntryLocalService, _objectFolderLocalService));

		registry.register(
			"3.0.4", "3.0.5",
			new CMSSpaceAdministratorRoleUpgradeProcess(
				_companyLocalService, _groupLocalService, _layoutLocalService,
				_resourcePermissionLocalService, _roleLocalService,
				_userLocalService));

		registry.register(
			"3.0.5", "3.0.6",
			new CMSPlanningAndTasksPagesUpgradeProcess(
				_companyLocalService, _fragmentEntryLinkLocalService,
				_groupLocalService, _layoutLocalService,
				_layoutPageTemplateEntryLocalService,
				_layoutPageTemplateStructureLocalService,
				_resourcePermissionLocalService, _roleLocalService,
				_segmentsExperienceLocalService,
				_siteNavigationMenuItemLocalService,
				_siteNavigationMenuLocalService, _userLocalService));

		registry.register(
			"3.0.6", "3.0.7",
			new CMSCommentRatingsUpgradeProcess(
				_classNameLocalService, _companyLocalService,
				_objectDefinitionLocalService, _objectFolderLocalService));

		registry.register(
			"3.0.7", "3.0.8",
			new CMSPermissionsPageUpgradeProcess(
				_companyLocalService, _fragmentEntryLinkLocalService,
				_groupLocalService, _layoutLocalService,
				_layoutPageTemplateEntryLocalService,
				_layoutPageTemplateStructureLocalService,
				_resourcePermissionLocalService, _roleLocalService,
				_segmentsExperienceLocalService, _userLocalService));

		registry.register(
			"3.0.8", "3.0.9",
			new CMSPageBarBackURLUpgradeProcess(
				_companyLocalService, _fragmentEntryLinkLocalService,
				_fragmentEntryLocalService, _groupLocalService));

		registry.register(
			"3.0.9", "3.0.10",
			new CMSObjectEntrySubscriptionUpgradeProcess(
				_companyLocalService, _objectActionLocalService,
				_objectDefinitionLocalService, _objectFolderLocalService,
				_resourceActions));

		registry.register(
			"3.0.10", "3.0.11",
			new CMSObjectEntrySubscribePermissionUpgradeProcess(
				_companyLocalService, _jsonFactory,
				_objectDefinitionLocalService, _objectEntryLocalService,
				_objectFolderLocalService, _resourceActionLocalService));

		registry.register(
			"3.0.11", "3.0.12",
			new CMSPageBarEscapeRedirectUpgradeProcess(
				_companyLocalService, _fragmentEntryLinkLocalService,
				_fragmentEntryLocalService, _groupLocalService));

		registry.register(
			"3.0.12", "3.0.13",
			new CMSSidebarFragmentUpgradeProcess(
				_companyLocalService, _fragmentEntryLinkLocalService,
				_groupLocalService, _layoutLocalService,
				_layoutPageTemplateEntryLocalService,
				_layoutPageTemplateStructureLocalService,
				_segmentsExperienceLocalService));

		registry.register(
			"3.0.13", "3.0.14",
			new CMSPageBarContentHubUpgradeProcess(
				_companyLocalService, _fragmentCollectionLocalService,
				_fragmentEntryLinkLocalService, _fragmentEntryLocalService,
				_groupLocalService, _portletFileRepository));
	}

	@Reference
	private ClassNameLocalService _classNameLocalService;

	@Reference
	private CompanyLocalService _companyLocalService;

	@Reference(
		target = "(filter.factory.key=" + ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT + ")"
	)
	private FilterFactory<Predicate> _filterFactory;

	@Reference
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

	@Reference
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Reference
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Reference
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Reference
	private ObjectActionLocalService _objectActionLocalService;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectEntryFolderLocalService _objectEntryFolderLocalService;

	@Reference
	private ObjectEntryLocalService _objectEntryLocalService;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

	@Reference
	private ObjectFolderLocalService _objectFolderLocalService;

	@Reference
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	@Reference
	private PortletFileRepository _portletFileRepository;

	@Reference
	private ResourceActionLocalService _resourceActionLocalService;

	@Reference
	private ResourceActions _resourceActions;

	@Reference
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Reference
	private RoleLocalService _roleLocalService;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Reference
	private SiteNavigationMenuItemLocalService
		_siteNavigationMenuItemLocalService;

	@Reference
	private SiteNavigationMenuLocalService _siteNavigationMenuLocalService;

	@Reference
	private UserLocalService _userLocalService;

}