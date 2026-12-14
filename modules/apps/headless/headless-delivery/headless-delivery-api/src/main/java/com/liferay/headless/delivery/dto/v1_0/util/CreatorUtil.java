/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.dto.v1_0.util;

import com.liferay.headless.delivery.dto.v1_0.Creator;
import com.liferay.headless.delivery.dto.v1_0.UserGroupBrief;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.vulcan.dto.converter.DTOConverterContext;

import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.UriInfo;

import java.util.function.BooleanSupplier;

/**
 * @author Cristina González
 */
public class CreatorUtil {

	public static Creator toCreator(
		DTOConverterContext dtoConverterContext, Portal portal, User user) {

		return toCreator(
			portal,
			() -> _hasNestedFieldsValue(dtoConverterContext, "profileURL"),
			user,
			() -> _isUserGroupBriefs(user.getCompanyId(), dtoConverterContext));
	}

	public static Creator toCreator(long userId, String userName) {
		User user = UserLocalServiceUtil.fetchUser(userId);

		if (user != null) {
			return _toCreator(
				true, PortalUtil.getPortal(), () -> false, user, () -> false);
		}

		if (Validator.isNull(userName)) {
			return null;
		}

		return new Creator() {
			{
				setName(() -> userName);
			}
		};
	}

	public static Creator toCreator(
		Portal portal, BooleanSupplier profileURLBooleanSupplier, User user,
		BooleanSupplier userGroupBriefsBooleanSupplier) {

		return _toCreator(
			false, portal, profileURLBooleanSupplier, user,
			userGroupBriefsBooleanSupplier);
	}

	public static Creator toCreator(Portal portal, UriInfo uriInfo, User user) {
		return toCreator(
			portal, () -> _hasNestedFieldsValue(uriInfo), user, () -> false);
	}

	public static Creator toCreator(Portal portal, User user) {
		return toCreator(portal, () -> true, user, () -> false);
	}

	private static boolean _hasNestedFieldsValue(
		DTOConverterContext dtoConverterContext, String value) {

		if ((dtoConverterContext == null) ||
			!dtoConverterContext.containsNestedFieldsValue(value)) {

			return false;
		}

		return true;
	}

	private static boolean _hasNestedFieldsValue(UriInfo uriInfo) {
		if (uriInfo == null) {
			return false;
		}

		MultivaluedMap<String, String> queryParameters =
			uriInfo.getQueryParameters();

		String nestedFields = queryParameters.getFirst("nestedFields");

		if ((nestedFields == null) || !nestedFields.contains("profileURL")) {
			return false;
		}

		return true;
	}

	private static boolean _isUserGroupBriefs(
		long companyId, DTOConverterContext dtoConverterContext) {

		if (!FeatureFlagManagerUtil.isEnabled(companyId, "LPS-185892") ||
			(dtoConverterContext == null)) {

			return false;
		}

		if (GetterUtil.getBoolean(
				dtoConverterContext.getAttribute("userGroupBriefs")) ||
			dtoConverterContext.containsNestedFieldsValue("userGroupBriefs")) {

			return true;
		}

		return false;
	}

	private static Creator _toCreator(
		boolean allowGuestUser, Portal portal,
		BooleanSupplier profileURLBooleanSupplier, User user,
		BooleanSupplier userGroupBriefsBooleanSupplier) {

		if ((user == null) || (!allowGuestUser && user.isGuestUser())) {
			return null;
		}

		return new Creator() {
			{
				setAdditionalName(user::getMiddleName);
				setContentType(() -> "UserAccount");
				setExternalReferenceCode(user::getExternalReferenceCode);
				setFamilyName(user::getLastName);
				setGivenName(user::getFirstName);
				setId(user::getUserId);
				setImage(
					() -> {
						if (user.getPortraitId() == 0) {
							return null;
						}

						ThemeDisplay themeDisplay = new ThemeDisplay() {
							{
								setPathImage(portal.getPathImage());
							}
						};

						return user.getPortraitURL(themeDisplay);
					});
				setName(user::getFullName);
				setProfileURL(
					() -> {
						if (!profileURLBooleanSupplier.getAsBoolean()) {
							return null;
						}

						Group group = user.getGroup();

						ThemeDisplay themeDisplay = new ThemeDisplay() {
							{
								setPortalURL(StringPool.BLANK);
								setSiteGroupId(group.getGroupId());
							}
						};

						return group.getDisplayURL(themeDisplay);
					});
				setUserGroupBriefs(
					() -> {
						if (!userGroupBriefsBooleanSupplier.getAsBoolean()) {
							return null;
						}

						return TransformUtil.transformToArray(
							user.getUserGroups(),
							userGroup -> new UserGroupBrief() {
								{
									setId(userGroup::getUserGroupId);
									setName(userGroup::getName);
								}
							},
							UserGroupBrief.class);
					});
			}
		};
	}

}