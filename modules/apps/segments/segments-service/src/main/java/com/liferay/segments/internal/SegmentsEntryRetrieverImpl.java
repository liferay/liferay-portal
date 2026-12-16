/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.internal;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.module.configuration.ConfigurationException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.segments.SegmentsEntryRetriever;
import com.liferay.segments.configuration.provider.SegmentsConfigurationProvider;
import com.liferay.segments.constants.SegmentsActionKeys;
import com.liferay.segments.constants.SegmentsConstants;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.context.Context;
import com.liferay.segments.provider.SegmentsEntryProvider;
import com.liferay.segments.provider.SegmentsEntryProviderRegistry;

import jakarta.servlet.http.HttpServletRequest;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Cristina González
 */
@Component(service = SegmentsEntryRetriever.class)
public class SegmentsEntryRetrieverImpl implements SegmentsEntryRetriever {

	@Override
	public long[] getSegmentsEntryIds(
		long groupId, long userId, Context context) {

		try {
			if (!_segmentsConfigurationProvider.isSegmentationEnabled(
					_getCompanyId(groupId))) {

				if (FeatureFlagManagerUtil.isEnabled(
						CompanyConstants.SYSTEM, "LPD-78863")) {

					return new long[] {SegmentsEntryConstants.ID_DEFAULT};
				}

				return ArrayUtil.append(
					_getAudiencesEntrySegmentsEntryIds(
						groupId, userId, context),
					SegmentsEntryConstants.ID_DEFAULT);
			}
		}
		catch (ConfigurationException configurationException) {
			_log.error(configurationException);
		}

		return ArrayUtil.toLongArray(
			SetUtil.fromArray(
				ArrayUtil.append(
					_getSegmentsEntryIds(groupId, userId, context),
					SegmentsEntryConstants.ID_DEFAULT)));
	}

	private long[] _getAudiencesEntrySegmentsEntryIds(
		long groupId, long userId, Context context) {

		SegmentsEntryProvider segmentsEntryProvider =
			_segmentsEntryProviderRegistry.getSegmentsEntryProvider(
				SegmentsEntryConstants.SOURCE_AUDIENCES_ENTRY);

		if (segmentsEntryProvider == null) {
			return new long[0];
		}

		try {
			return segmentsEntryProvider.getSegmentsEntryIds(
				groupId, User.class.getName(), userId, context);
		}
		catch (PortalException portalException) {
			if (_log.isWarnEnabled()) {
				_log.warn(portalException);
			}

			return new long[0];
		}
	}

	private long _getCompanyId(long groupId) {
		if (groupId == 0) {
			return _portal.getDefaultCompanyId();
		}

		Group group = _groupLocalService.fetchGroup(groupId);

		if (group == null) {
			return _portal.getDefaultCompanyId();
		}

		return group.getCompanyId();
	}

	private long _getSegmentsEntryId(long groupId) {
		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		if (serviceContext == null) {
			return -1;
		}

		HttpServletRequest httpServletRequest = serviceContext.getRequest();

		if (httpServletRequest == null) {
			return -1;
		}

		String layoutMode = ParamUtil.getString(
			httpServletRequest, "p_l_mode", Constants.VIEW);

		if (!layoutMode.equals(Constants.PREVIEW)) {
			return -1;
		}

		long segmentsEntryId = ParamUtil.getLong(
			httpServletRequest, "segmentsEntryId", -1);

		if (segmentsEntryId < 0) {
			return -1;
		}

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		if ((permissionChecker == null) ||
			!_portletResourcePermission.contains(
				permissionChecker, groupId,
				SegmentsActionKeys.SIMULATE_SEGMENTS_ENTRIES)) {

			return -1;
		}

		return segmentsEntryId;
	}

	private long[] _getSegmentsEntryIds(
		long groupId, long userId, Context context) {

		long segmentsEntryId = _getSegmentsEntryId(groupId);

		if (segmentsEntryId >= 0) {
			return new long[] {segmentsEntryId};
		}

		try {
			return _segmentsEntryProviderRegistry.getSegmentsEntryIds(
				groupId, User.class.getName(), userId, context);
		}
		catch (PortalException portalException) {
			if (_log.isWarnEnabled()) {
				_log.warn(portalException);
			}

			return new long[0];
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		SegmentsEntryRetrieverImpl.class);

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private Portal _portal;

	@Reference(
		target = "(resource.name=" + SegmentsConstants.RESOURCE_NAME + ")"
	)
	private PortletResourcePermission _portletResourcePermission;

	@Reference
	private SegmentsConfigurationProvider _segmentsConfigurationProvider;

	@Reference
	private SegmentsEntryProviderRegistry _segmentsEntryProviderRegistry;

}