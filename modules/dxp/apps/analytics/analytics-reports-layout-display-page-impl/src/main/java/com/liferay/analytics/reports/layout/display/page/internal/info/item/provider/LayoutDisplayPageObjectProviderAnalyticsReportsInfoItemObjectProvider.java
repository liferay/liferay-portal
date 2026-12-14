/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.reports.layout.display.page.internal.info.item.provider;

import com.liferay.analytics.reports.info.item.ClassNameClassPKInfoItemIdentifier;
import com.liferay.analytics.reports.info.item.provider.AnalyticsReportsInfoItemObjectProvider;
import com.liferay.info.item.InfoItemReference;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemPermissionProvider;
import com.liferay.layout.display.page.LayoutDisplayPageObjectProvider;
import com.liferay.layout.display.page.LayoutDisplayPageProvider;
import com.liferay.layout.display.page.LayoutDisplayPageProviderRegistry;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.permission.PermissionChecker;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Cristina González
 */
@Component(service = AnalyticsReportsInfoItemObjectProvider.class)
public class
	LayoutDisplayPageObjectProviderAnalyticsReportsInfoItemObjectProvider
		implements AnalyticsReportsInfoItemObjectProvider
			<LayoutDisplayPageObjectProvider<?>> {

	@Override
	public LayoutDisplayPageObjectProvider<?> getAnalyticsReportsInfoItemObject(
		InfoItemReference infoItemReference) {

		if (infoItemReference.getInfoItemIdentifier() instanceof
				ClassNameClassPKInfoItemIdentifier) {

			ClassNameClassPKInfoItemIdentifier
				classNameClassPKInfoItemIdentifier =
					(ClassNameClassPKInfoItemIdentifier)
						infoItemReference.getInfoItemIdentifier();

			LayoutDisplayPageProvider<?> layoutDisplayPageProvider =
				_layoutDisplayPageProviderRegistry.
					getLayoutDisplayPageProviderByClassName(
						CompanyThreadLocal.getCompanyId(),
						classNameClassPKInfoItemIdentifier.getClassName());

			return layoutDisplayPageProvider.getLayoutDisplayPageObjectProvider(
				new InfoItemReference(
					classNameClassPKInfoItemIdentifier.getClassName(),
					classNameClassPKInfoItemIdentifier.getClassPK()));
		}

		return null;
	}

	@Override
	public String getClassName() {
		return LayoutDisplayPageObjectProvider.class.getName();
	}

	@Override
	public boolean hasPermission(
			PermissionChecker permissionChecker,
			LayoutDisplayPageObjectProvider<?> layoutDisplayPageObjectProvider,
			String actionId)
		throws PortalException {

		InfoItemPermissionProvider<Object> infoItemPermissionProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemPermissionProvider.class,
				layoutDisplayPageObjectProvider.getClassName());

		if (infoItemPermissionProvider == null) {
			return false;
		}

		return infoItemPermissionProvider.hasPermission(
			permissionChecker,
			layoutDisplayPageObjectProvider.getDisplayObject(), actionId);
	}

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private LayoutDisplayPageProviderRegistry
		_layoutDisplayPageProviderRegistry;

}