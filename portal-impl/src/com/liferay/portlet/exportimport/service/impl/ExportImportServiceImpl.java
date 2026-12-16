/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portlet.exportimport.service.impl;

import com.liferay.exportimport.kernel.lar.MissingReferences;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalService;
import com.liferay.portal.kernel.bean.BeanReference;
import com.liferay.portal.kernel.change.tracking.CTAware;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.permission.GroupPermissionUtil;
import com.liferay.portal.kernel.service.persistence.LayoutPersistence;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portlet.exportimport.service.base.ExportImportServiceBaseImpl;

import java.io.File;
import java.io.InputStream;

/**
 * @author Daniel Kocsis
 */
public class ExportImportServiceImpl extends ExportImportServiceBaseImpl {

	@CTAware
	@Override
	public File exportLayoutsAsFile(
			ExportImportConfiguration exportImportConfiguration)
		throws PortalException {

		long sourceGroupId = MapUtil.getLong(
			exportImportConfiguration.getSettingsMap(), "sourceGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), sourceGroupId,
			ActionKeys.EXPORT_IMPORT_LAYOUTS);

		return exportImportLocalService.exportLayoutsAsFile(
			exportImportConfiguration);
	}

	@CTAware
	@Override
	public long exportLayoutsAsFileInBackground(
			ExportImportConfiguration exportImportConfiguration)
		throws PortalException {

		ExportImportConfiguration persistedExportImportConfiguration =
			_exportImportConfigurationLocalService.getExportImportConfiguration(
				exportImportConfiguration.getExportImportConfigurationId());

		long sourceGroupId = MapUtil.getLong(
			persistedExportImportConfiguration.getSettingsMap(),
			"sourceGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), sourceGroupId,
			ActionKeys.EXPORT_IMPORT_LAYOUTS);

		return exportImportLocalService.exportLayoutsAsFileInBackground(
			getUserId(), persistedExportImportConfiguration);
	}

	@CTAware
	@Override
	public long exportLayoutsAsFileInBackground(
			long exportImportConfigurationId)
		throws PortalException {

		ExportImportConfiguration exportImportConfiguration =
			_exportImportConfigurationLocalService.getExportImportConfiguration(
				exportImportConfigurationId);

		long sourceGroupId = MapUtil.getLong(
			exportImportConfiguration.getSettingsMap(), "sourceGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), sourceGroupId,
			ActionKeys.EXPORT_IMPORT_LAYOUTS);

		return exportImportLocalService.exportLayoutsAsFileInBackground(
			getUserId(), exportImportConfigurationId);
	}

	@CTAware
	@Override
	public File exportPortletInfoAsFile(
			ExportImportConfiguration exportImportConfiguration)
		throws PortalException {

		long sourceGroupId = MapUtil.getLong(
			exportImportConfiguration.getSettingsMap(), "sourceGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), sourceGroupId,
			ActionKeys.EXPORT_IMPORT_PORTLET_INFO);

		return exportImportLocalService.exportPortletInfoAsFile(
			exportImportConfiguration);
	}

	@CTAware
	@Override
	public long exportPortletInfoAsFileInBackground(
			ExportImportConfiguration exportImportConfiguration)
		throws PortalException {

		ExportImportConfiguration persistedExportImportConfiguration =
			_exportImportConfigurationLocalService.getExportImportConfiguration(
				exportImportConfiguration.getExportImportConfigurationId());

		long sourceGroupId = MapUtil.getLong(
			persistedExportImportConfiguration.getSettingsMap(),
			"sourceGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), sourceGroupId,
			ActionKeys.EXPORT_IMPORT_PORTLET_INFO);

		return exportImportLocalService.exportPortletInfoAsFileInBackground(
			getUserId(), persistedExportImportConfiguration);
	}

	@CTAware
	@Override
	public void importLayouts(
			ExportImportConfiguration exportImportConfiguration, File file)
		throws PortalException {

		long targetGroupId = MapUtil.getLong(
			exportImportConfiguration.getSettingsMap(), "targetGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), targetGroupId,
			ActionKeys.EXPORT_IMPORT_LAYOUTS);

		exportImportLocalService.importLayouts(exportImportConfiguration, file);
	}

	@CTAware
	@Override
	public void importLayouts(
			ExportImportConfiguration exportImportConfiguration,
			InputStream inputStream)
		throws PortalException {

		long targetGroupId = MapUtil.getLong(
			exportImportConfiguration.getSettingsMap(), "targetGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), targetGroupId,
			ActionKeys.EXPORT_IMPORT_LAYOUTS);

		exportImportLocalService.importLayouts(
			exportImportConfiguration, inputStream);
	}

	@CTAware
	@Override
	public long importLayoutsInBackground(
			ExportImportConfiguration exportImportConfiguration, File file)
		throws PortalException {

		ExportImportConfiguration persistedExportImportConfiguration =
			_exportImportConfigurationLocalService.getExportImportConfiguration(
				exportImportConfiguration.getExportImportConfigurationId());

		long targetGroupId = MapUtil.getLong(
			persistedExportImportConfiguration.getSettingsMap(),
			"targetGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), targetGroupId,
			ActionKeys.EXPORT_IMPORT_LAYOUTS);

		return exportImportLocalService.importLayoutsInBackground(
			getUserId(), persistedExportImportConfiguration, file);
	}

	@CTAware
	@Override
	public long importLayoutsInBackground(
			ExportImportConfiguration exportImportConfiguration,
			InputStream inputStream)
		throws PortalException {

		ExportImportConfiguration persistedExportImportConfiguration =
			_exportImportConfigurationLocalService.getExportImportConfiguration(
				exportImportConfiguration.getExportImportConfigurationId());

		long targetGroupId = MapUtil.getLong(
			persistedExportImportConfiguration.getSettingsMap(),
			"targetGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), targetGroupId,
			ActionKeys.EXPORT_IMPORT_LAYOUTS);

		return exportImportLocalService.importLayoutsInBackground(
			getUserId(), persistedExportImportConfiguration, inputStream);
	}

	@CTAware
	@Override
	public void importPortletInfo(
			ExportImportConfiguration exportImportConfiguration, File file)
		throws PortalException {

		long targetGroupId = MapUtil.getLong(
			exportImportConfiguration.getSettingsMap(), "targetGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), targetGroupId,
			ActionKeys.EXPORT_IMPORT_PORTLET_INFO);

		_checkTargetLayout(
			targetGroupId,
			MapUtil.getLong(
				exportImportConfiguration.getSettingsMap(), "targetPlid"));

		exportImportLocalService.importPortletInfo(
			exportImportConfiguration, file);
	}

	@CTAware
	@Override
	public void importPortletInfo(
			ExportImportConfiguration exportImportConfiguration,
			InputStream inputStream)
		throws PortalException {

		long targetGroupId = MapUtil.getLong(
			exportImportConfiguration.getSettingsMap(), "targetGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), targetGroupId,
			ActionKeys.EXPORT_IMPORT_PORTLET_INFO);

		_checkTargetLayout(
			targetGroupId,
			MapUtil.getLong(
				exportImportConfiguration.getSettingsMap(), "targetPlid"));

		exportImportLocalService.importPortletInfo(
			exportImportConfiguration, inputStream);
	}

	@CTAware
	@Override
	public long importPortletInfoInBackground(
			ExportImportConfiguration exportImportConfiguration, File file)
		throws PortalException {

		ExportImportConfiguration persistedExportImportConfiguration =
			_exportImportConfigurationLocalService.getExportImportConfiguration(
				exportImportConfiguration.getExportImportConfigurationId());

		long targetGroupId = MapUtil.getLong(
			persistedExportImportConfiguration.getSettingsMap(),
			"targetGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), targetGroupId,
			ActionKeys.EXPORT_IMPORT_PORTLET_INFO);

		_checkTargetLayout(
			targetGroupId,
			MapUtil.getLong(
				persistedExportImportConfiguration.getSettingsMap(),
				"targetPlid"));

		return exportImportLocalService.importPortletInfoInBackground(
			getUserId(), persistedExportImportConfiguration, file);
	}

	@CTAware
	@Override
	public long importPortletInfoInBackground(
			ExportImportConfiguration exportImportConfiguration,
			InputStream inputStream)
		throws PortalException {

		ExportImportConfiguration persistedExportImportConfiguration =
			_exportImportConfigurationLocalService.getExportImportConfiguration(
				exportImportConfiguration.getExportImportConfigurationId());

		long targetGroupId = MapUtil.getLong(
			persistedExportImportConfiguration.getSettingsMap(),
			"targetGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), targetGroupId,
			ActionKeys.EXPORT_IMPORT_PORTLET_INFO);

		_checkTargetLayout(
			targetGroupId,
			MapUtil.getLong(
				persistedExportImportConfiguration.getSettingsMap(),
				"targetPlid"));

		return exportImportLocalService.importPortletInfoInBackground(
			getUserId(), persistedExportImportConfiguration, inputStream);
	}

	@CTAware
	@Override
	public MissingReferences validateImportLayoutsFile(
			ExportImportConfiguration exportImportConfiguration, File file)
		throws PortalException {

		long targetGroupId = MapUtil.getLong(
			exportImportConfiguration.getSettingsMap(), "targetGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), targetGroupId,
			ActionKeys.EXPORT_IMPORT_LAYOUTS);

		return exportImportLocalService.validateImportLayoutsFile(
			exportImportConfiguration, file);
	}

	@CTAware
	@Override
	public MissingReferences validateImportLayoutsFile(
			ExportImportConfiguration exportImportConfiguration,
			InputStream inputStream)
		throws PortalException {

		long targetGroupId = MapUtil.getLong(
			exportImportConfiguration.getSettingsMap(), "targetGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), targetGroupId,
			ActionKeys.EXPORT_IMPORT_LAYOUTS);

		return exportImportLocalService.validateImportLayoutsFile(
			exportImportConfiguration, inputStream);
	}

	@CTAware
	@Override
	public MissingReferences validateImportPortletInfo(
			ExportImportConfiguration exportImportConfiguration, File file)
		throws PortalException {

		long targetGroupId = MapUtil.getLong(
			exportImportConfiguration.getSettingsMap(), "targetGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), targetGroupId,
			ActionKeys.EXPORT_IMPORT_PORTLET_INFO);

		_checkTargetLayout(
			targetGroupId,
			MapUtil.getLong(
				exportImportConfiguration.getSettingsMap(), "targetPlid"));

		return exportImportLocalService.validateImportPortletInfo(
			exportImportConfiguration, file);
	}

	@CTAware
	@Override
	public MissingReferences validateImportPortletInfo(
			ExportImportConfiguration exportImportConfiguration,
			InputStream inputStream)
		throws PortalException {

		long targetGroupId = MapUtil.getLong(
			exportImportConfiguration.getSettingsMap(), "targetGroupId");

		GroupPermissionUtil.check(
			getPermissionChecker(), targetGroupId,
			ActionKeys.EXPORT_IMPORT_PORTLET_INFO);

		_checkTargetLayout(
			targetGroupId,
			MapUtil.getLong(
				exportImportConfiguration.getSettingsMap(), "targetPlid"));

		return exportImportLocalService.validateImportPortletInfo(
			exportImportConfiguration, inputStream);
	}

	private void _checkTargetLayout(long targetGroupId, long targetPlid)
		throws PortalException {

		Layout layout = _layoutPersistence.fetchByPrimaryKey(targetPlid);

		if ((layout == null) || (layout.getGroupId() == targetGroupId)) {
			return;
		}

		PermissionChecker permissionChecker = getPermissionChecker();

		if (layout.isTypeControlPanel() &&
			(layout.getCompanyId() == permissionChecker.getCompanyId())) {

			return;
		}

		GroupPermissionUtil.check(
			permissionChecker, layout.getGroupId(),
			ActionKeys.EXPORT_IMPORT_PORTLET_INFO);
	}

	@BeanReference(type = ExportImportConfigurationLocalService.class)
	private ExportImportConfigurationLocalService
		_exportImportConfigurationLocalService;

	@BeanReference(type = LayoutPersistence.class)
	private LayoutPersistence _layoutPersistence;

}