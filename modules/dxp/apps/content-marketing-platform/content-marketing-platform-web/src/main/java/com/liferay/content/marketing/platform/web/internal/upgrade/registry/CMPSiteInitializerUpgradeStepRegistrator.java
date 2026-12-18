/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.content.marketing.platform.web.internal.upgrade.registry;

import com.liferay.content.marketing.platform.web.internal.upgrade.v2_0_0.CMPDescriptionObjectFieldUpgradeProcess;
import com.liferay.content.marketing.platform.web.internal.upgrade.v2_1_0.CMPDescriptionDisplayPageTemplateUpgradeProcess;
import com.liferay.content.marketing.platform.web.internal.upgrade.v2_1_2.CMPFragmentEntryLinkRendererKeyUpgradeProcess;
import com.liferay.content.marketing.platform.web.internal.upgrade.v2_2_0.CMPTaskDisplayPageTemplateUpgradeProcess;
import com.liferay.content.marketing.platform.web.internal.upgrade.v2_3_0.CMPPlanningAndTasksPagesUpgradeProcess;
import com.liferay.content.marketing.platform.web.internal.upgrade.v2_3_1.CMPNotificationTemplatePathFriendlyURLPublicUpgradeProcess;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.notification.service.NotificationTemplateLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ReleaseLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.upgrade.DummyUpgradeStep;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.release.ReleaseRenamingUpgradeStep;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.site.navigation.service.SiteNavigationMenuItemLocalService;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Jorge Díaz
 */
@Component(service = UpgradeStepRegistrator.class)
public class CMPSiteInitializerUpgradeStepRegistrator
	implements UpgradeStepRegistrator {

	@Override
	public void register(Registry registry) {
		registry.registerInitialization();

		registry.registerReleaseCreationUpgradeSteps(
			new ReleaseRenamingUpgradeStep(
				"com.liferay.content.marketing.platform.web",
				"com.liferay.site.cmp.site.initializer", _releaseLocalService));

		registry.register(
			"1.0.0", "2.0.0",
			new CMPDescriptionObjectFieldUpgradeProcess(
				_companyLocalService, _objectDefinitionLocalService,
				_objectFieldLocalService));

		registry.register(
			"2.0.0", "2.1.0",
			new CMPDescriptionDisplayPageTemplateUpgradeProcess(
				_classNameLocalService, _companyLocalService,
				_fragmentEntryLinkLocalService, _groupLocalService,
				_layoutLocalService, _layoutPageTemplateEntryLocalService,
				_layoutPageTemplateStructureLocalService,
				_objectDefinitionLocalService,
				_segmentsExperienceLocalService));

		registry.register("2.1.0", "2.1.1", new DummyUpgradeStep());

		registry.register(
			"2.1.1", "2.1.2",
			new CMPFragmentEntryLinkRendererKeyUpgradeProcess());

		registry.register(
			"2.1.2", "2.2.0",
			new CMPTaskDisplayPageTemplateUpgradeProcess(
				_classNameLocalService, _companyLocalService,
				_fragmentEntryLinkLocalService, _groupLocalService,
				_layoutLocalService, _layoutPageTemplateEntryLocalService,
				_layoutPageTemplateStructureLocalService,
				_objectDefinitionLocalService,
				_segmentsExperienceLocalService));

		registry.register(
			"2.2.0", "2.3.0",
			new CMPPlanningAndTasksPagesUpgradeProcess(
				_companyLocalService, _fragmentEntryLinkLocalService,
				_groupLocalService, _layoutLocalService,
				_layoutPageTemplateStructureLocalService,
				_segmentsExperienceLocalService,
				_siteNavigationMenuItemLocalService, _userLocalService));

		registry.register(
			"2.3.0", "2.3.1",
			new CMPNotificationTemplatePathFriendlyURLPublicUpgradeProcess(
				_companyLocalService, _notificationTemplateLocalService));
	}

	@Reference
	private ClassNameLocalService _classNameLocalService;

	@Reference
	private CompanyLocalService _companyLocalService;

	@Reference
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Reference
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Reference
	private NotificationTemplateLocalService _notificationTemplateLocalService;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

	@Reference
	private ReleaseLocalService _releaseLocalService;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Reference
	private SiteNavigationMenuItemLocalService
		_siteNavigationMenuItemLocalService;

	@Reference
	private UserLocalService _userLocalService;

}