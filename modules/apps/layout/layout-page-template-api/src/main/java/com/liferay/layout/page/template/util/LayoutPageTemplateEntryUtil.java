/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.page.template.util;

import com.liferay.design.library.util.DesignLibraryUtil;
import com.liferay.info.item.InfoItemFormVariation;
import com.liferay.info.item.InfoItemServiceRegistryUtil;
import com.liferay.info.item.provider.InfoItemFormVariationsProvider;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.kernel.provider.util.LayoutPageTemplateEntryLayoutProviderUtil;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalServiceUtil;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryServiceUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.MasterLayoutException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.util.Locale;

/**
 * @author Mikel Lorza
 * @author Javier Moral
 */
public class LayoutPageTemplateEntryUtil {

	public static LayoutPageTemplateEntry fetchDefaultLayoutPageTemplateEntry(
		long classNameId, long classTypeId, long[] designLibraryGroupIds,
		long groupId) {

		String classTypeKey = getClassTypeKey(
			classNameId, classTypeId, groupId);

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			LayoutPageTemplateEntryLocalServiceUtil.
				fetchDefaultLayoutPageTemplateEntry(
					groupId, classNameId, classTypeKey);

		if (layoutPageTemplateEntry != null) {
			return layoutPageTemplateEntry;
		}

		for (long designLibraryGroupId : designLibraryGroupIds) {
			layoutPageTemplateEntry =
				LayoutPageTemplateEntryLocalServiceUtil.
					fetchDefaultLayoutPageTemplateEntry(
						designLibraryGroupId, classNameId, classTypeKey);

			if (layoutPageTemplateEntry != null) {
				return layoutPageTemplateEntry;
			}
		}

		return null;
	}

	public static LayoutPageTemplateEntry
		fetchDefaultMasterLayoutPageTemplateEntry(
			long companyId, long groupId) {

		if (!FeatureFlagManagerUtil.isEnabled(companyId, "LPD-81022")) {
			return fetchDefaultMasterLayoutPageTemplateEntry(
				new long[0], groupId);
		}

		return fetchDefaultMasterLayoutPageTemplateEntry(
			DesignLibraryUtil.fetchConnectedDesignLibraryGroupIds(groupId),
			groupId);
	}

	public static LayoutPageTemplateEntry
		fetchDefaultMasterLayoutPageTemplateEntry(
			long[] designLibraryGroupIds, long groupId) {

		for (long curGroupId :
				ArrayUtil.append(new long[] {groupId}, designLibraryGroupIds)) {

			LayoutPageTemplateEntry layoutPageTemplateEntry =
				LayoutPageTemplateEntryServiceUtil.
					fetchDefaultLayoutPageTemplateEntry(
						curGroupId,
						LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT,
						WorkflowConstants.STATUS_APPROVED);

			if (layoutPageTemplateEntry != null) {
				return layoutPageTemplateEntry;
			}
		}

		return null;
	}

	public static Group fetchDesignLibraryGroup(
		long groupId, LayoutPageTemplateEntry layoutPageTemplateEntry) {

		if ((layoutPageTemplateEntry.getGroupId() == 0) ||
			(layoutPageTemplateEntry.getGroupId() == groupId)) {

			return null;
		}

		Group group = GroupLocalServiceUtil.fetchGroup(
			layoutPageTemplateEntry.getGroupId());

		if (!DesignLibraryUtil.isDesignLibraryScope(group)) {
			return null;
		}

		return group;
	}

	public static long getClassTypeId(
		LayoutPageTemplateEntry layoutPageTemplateEntry) {

		return getClassTypeId(
			layoutPageTemplateEntry.getClassNameId(),
			layoutPageTemplateEntry.getClassTypeKey(),
			layoutPageTemplateEntry.getGroupId());
	}

	public static long getClassTypeId(
		long classNameId, String classTypeKey, long groupId) {

		if (classNameId == 0) {
			return 0;
		}

		InfoItemFormVariationsProvider<?> infoItemFormVariationsProvider =
			InfoItemServiceRegistryUtil.getFirstInfoItemService(
				InfoItemFormVariationsProvider.class,
				PortalUtil.fetchClassName(classNameId));

		if (Validator.isNull(classTypeKey) &&
			(infoItemFormVariationsProvider == null)) {

			return 0;
		}

		if (Validator.isNull(classTypeKey) ||
			(infoItemFormVariationsProvider == null)) {

			return -1;
		}

		InfoItemFormVariation infoItemFormVariation =
			infoItemFormVariationsProvider.
				getInfoItemFormVariationByExternalReferenceCode(
					classTypeKey, groupId);

		if (infoItemFormVariation == null) {
			return -1;
		}

		return GetterUtil.getLong(infoItemFormVariation.getKey());
	}

	public static String getClassTypeKey(
		LayoutPageTemplateEntry layoutPageTemplateEntry) {

		return getClassTypeKey(
			layoutPageTemplateEntry.getClassNameId(),
			layoutPageTemplateEntry.getClassTypeId(),
			layoutPageTemplateEntry.getGroupId());
	}

	public static String getClassTypeKey(
		long classNameId, long classTypeId, long groupId) {

		if ((classNameId == 0) || (classTypeId < 0)) {
			return null;
		}

		InfoItemFormVariationsProvider<?> infoItemFormVariationsProvider =
			InfoItemServiceRegistryUtil.getFirstInfoItemService(
				InfoItemFormVariationsProvider.class,
				PortalUtil.fetchClassName(classNameId));

		if (infoItemFormVariationsProvider == null) {
			return null;
		}

		InfoItemFormVariation infoItemFormVariation =
			infoItemFormVariationsProvider.getInfoItemFormVariation(
				groupId, String.valueOf(classTypeId));

		if (infoItemFormVariation == null) {
			return null;
		}

		return infoItemFormVariation.getExternalReferenceCode();
	}

	public static String getScopeERC(Group group) {
		if (group == null) {
			return StringPool.BLANK;
		}

		return group.getExternalReferenceCode();
	}

	public static String getScopeName(Group group, Locale locale) {
		if (group == null) {
			return StringPool.BLANK;
		}

		try {
			return group.getDescriptiveName(locale);
		}
		catch (PortalException portalException) {
			if (_log.isDebugEnabled()) {
				_log.debug(portalException);
			}

			return StringPool.BLANK;
		}
	}

	public static void validateMasterLayoutPageTemplateEntry(
			long companyId, long groupId,
			String masterLayoutPageTemplateEntryERC,
			String masterLayoutPageTemplateEntryScopeERC, long plid)
		throws PortalException {

		if (Validator.isNull(masterLayoutPageTemplateEntryERC)) {
			return;
		}

		Layout masterLayout =
			LayoutPageTemplateEntryLayoutProviderUtil.
				getLayoutPageTemplateEntryLayout(
					companyId, masterLayoutPageTemplateEntryERC, groupId,
					masterLayoutPageTemplateEntryScopeERC, plid);

		LayoutPageTemplateEntry layoutPageTemplateEntry = null;

		if (masterLayout != null) {
			layoutPageTemplateEntry =
				LayoutPageTemplateEntryLocalServiceUtil.
					fetchLayoutPageTemplateEntryByPlid(masterLayout.getPlid());
		}

		if ((layoutPageTemplateEntry == null) ||
			(layoutPageTemplateEntry.getType() !=
				LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT)) {

			throw new MasterLayoutException(
				StringBundler.concat(
					"Unable to find master page with external reference code ",
					masterLayoutPageTemplateEntryERC,
					" and scope external reference code ",
					masterLayoutPageTemplateEntryScopeERC, " for group ",
					groupId));
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutPageTemplateEntryUtil.class);

}