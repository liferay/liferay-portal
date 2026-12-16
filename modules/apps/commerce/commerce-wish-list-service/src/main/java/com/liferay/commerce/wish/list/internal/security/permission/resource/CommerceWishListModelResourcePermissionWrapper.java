/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.wish.list.internal.security.permission.resource;

import com.liferay.commerce.wish.list.constants.CommerceWishListConstants;
import com.liferay.commerce.wish.list.model.CommerceWishList;
import com.liferay.commerce.wish.list.service.CommerceWishListLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.cookies.CookiesManagerUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.access.control.AccessControlUtil;
import com.liferay.portal.kernel.security.auth.AccessControlContext;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.BaseModelResourcePermissionWrapper;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionFactory;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionLogic;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Andrea Di Giorgi
 */
@Component(
	property = "model.class.name=com.liferay.commerce.wish.list.model.CommerceWishList",
	service = ModelResourcePermission.class
)
public class CommerceWishListModelResourcePermissionWrapper
	extends BaseModelResourcePermissionWrapper<CommerceWishList> {

	@Override
	protected ModelResourcePermission<CommerceWishList>
		doGetModelResourcePermission() {

		return ModelResourcePermissionFactory.create(
			CommerceWishList.class, CommerceWishList::getCommerceWishListId,
			_commerceWishListLocalService::getCommerceWishList,
			_portletResourcePermission,
			(modelResourcePermission, consumer) -> consumer.accept(
				new CommerceWishListModelResourcePermissionLogic()));
	}

	@Reference
	private CommerceWishListLocalService _commerceWishListLocalService;

	@Reference(
		target = "(resource.name=" + CommerceWishListConstants.RESOURCE_NAME + ")"
	)
	private PortletResourcePermission _portletResourcePermission;

	private class CommerceWishListModelResourcePermissionLogic
		implements ModelResourcePermissionLogic<CommerceWishList> {

		@Override
		public Boolean contains(
				PermissionChecker permissionChecker, String name,
				CommerceWishList commerceWishList, String actionId)
			throws PortalException {

			if (permissionChecker.isCompanyAdmin(
					commerceWishList.getCompanyId()) ||
				permissionChecker.isOmniadmin()) {

				return true;
			}

			if (commerceWishList.getUserId() != permissionChecker.getUserId()) {
				return false;
			}

			if (permissionChecker.isSignedIn()) {
				return true;
			}

			if (actionId.equals(ActionKeys.DELETE)) {
				return false;
			}

			HttpServletRequest httpServletRequest = null;

			AccessControlContext accessControlContext =
				AccessControlUtil.getAccessControlContext();

			if (accessControlContext != null) {
				httpServletRequest = accessControlContext.getRequest();
			}

			if (httpServletRequest == null) {
				ServiceContext serviceContext =
					ServiceContextThreadLocal.getServiceContext();

				if (serviceContext != null) {
					httpServletRequest = serviceContext.getRequest();
				}
			}

			if (httpServletRequest == null) {
				return false;
			}

			return Objects.equals(
				commerceWishList.getUuid(),
				CookiesManagerUtil.getCookieValue(
					CommerceWishList.class.getName() + StringPool.POUND +
						commerceWishList.getGroupId(),
					httpServletRequest));
		}

	}

}