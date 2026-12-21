/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.internal.provider;

import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.URLCodec;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.context.Context;
import com.liferay.segments.provider.SegmentsEntryProvider;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Víctor Galán
 */
@Component(
	property = {
		"segments.entry.provider.order:Integer=300",
		"segments.entry.provider.source=" + SegmentsEntryConstants.SOURCE_AUDIENCES_ENTRY
	},
	service = SegmentsEntryProvider.class
)
public class AudiencesEntrySegmentsEntryProvider
	extends BaseSegmentsEntryProvider implements SegmentsEntryProvider {

	@Override
	public long[] getSegmentsEntryIds(
		long groupId, String className, long classPK, Context context,
		long[] filterSegmentsEntryIds, long[] segmentsEntryIds) {

		if (!isEnabled()) {
			return new long[0];
		}

		Group group = _groupLocalService.fetchGroup(groupId);

		if ((group == null) ||
			!FeatureFlagManagerUtil.isEnabled(
				group.getCompanyId(), "LPD-86903")) {

			return new long[0];
		}

		String[] audiencesEntryERCs = _getAudiencesEntryERCs(context);

		if (ArrayUtil.isEmpty(audiencesEntryERCs)) {
			return new long[0];
		}

		return TransformUtil.transformToLongArray(
			segmentsEntryLocalService.getSegmentsEntries(
				groupId, new String[] {getSource()},
				new int[] {
					SegmentsEntryConstants.TYPE_BATCH,
					SegmentsEntryConstants.TYPE_DEFAULT
				},
				QueryUtil.ALL_POS, QueryUtil.ALL_POS, null),
			segmentsEntry -> {
				if (ArrayUtil.contains(
						audiencesEntryERCs,
						segmentsEntry.getExternalReferenceCode())) {

					return segmentsEntry.getSegmentsEntryId();
				}

				return null;
			});
	}

	@Override
	protected String getSource() {
		return SegmentsEntryConstants.SOURCE_AUDIENCES_ENTRY;
	}

	@Override
	protected boolean isEnabled() {
		return !FeatureFlagManagerUtil.isEnabled(
			CompanyConstants.SYSTEM, "LPD-78863");
	}

	private String[] _getAudiencesEntryERCs(Context context) {
		if (context == null) {
			return null;
		}

		String[] cookies = (String[])context.get(Context.COOKIES);

		if (cookies == null) {
			return null;
		}

		for (String cookie : cookies) {
			if (!StringUtil.startsWith(cookie, _COOKIE_PREFIX)) {
				continue;
			}

			try {
				return JSONUtil.toStringArray(
					_jsonFactory.createJSONArray(
						URLCodec.decodeURL(
							cookie.substring(_COOKIE_PREFIX.length()))));
			}
			catch (Exception exception) {
				if (_log.isDebugEnabled()) {
					_log.debug(exception);
				}

				return null;
			}
		}

		return null;
	}

	private static final String _COOKIE_PREFIX =
		"com.liferay.frontend.js.audiences=";

	private static final Log _log = LogFactoryUtil.getLog(
		AudiencesEntrySegmentsEntryProvider.class);

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private JSONFactory _jsonFactory;

}