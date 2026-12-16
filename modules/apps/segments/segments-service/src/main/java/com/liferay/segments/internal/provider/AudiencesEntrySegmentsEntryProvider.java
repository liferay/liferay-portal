/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.internal.provider;

import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.URLCodec;
import com.liferay.segments.constants.SegmentsEntryConstants;
import com.liferay.segments.context.Context;
import com.liferay.segments.model.SegmentsEntry;
import com.liferay.segments.provider.SegmentsEntryProvider;

import java.util.Map;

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
	protected String getSource() {
		return SegmentsEntryConstants.SOURCE_AUDIENCES_ENTRY;
	}

	@Override
	protected boolean isEnabled() {
		return !FeatureFlagManagerUtil.isEnabled(
			CompanyConstants.SYSTEM, "LPD-78863");
	}

	@Override
	protected boolean isMember(
		String className, long classPK, Context context,
		SegmentsEntry segmentsEntry, long[] segmentsEntryIds,
		Map<String, Object> userAttributes) {

		if ((context == null) ||
			!FeatureFlagManagerUtil.isEnabled(
				segmentsEntry.getCompanyId(), "LPD-86903")) {

			return false;
		}

		String[] cookies = (String[])context.get(Context.COOKIES);

		if (cookies == null) {
			return false;
		}

		for (String cookie : cookies) {
			if (!StringUtil.startsWith(cookie, _COOKIE_PREFIX)) {
				continue;
			}

			try {
				return ArrayUtil.contains(
					JSONUtil.toStringArray(
						_jsonFactory.createJSONArray(
							URLCodec.decodeURL(
								cookie.substring(_COOKIE_PREFIX.length())))),
					segmentsEntry.getExternalReferenceCode());
			}
			catch (JSONException jsonException) {
				if (_log.isDebugEnabled()) {
					_log.debug(jsonException);
				}

				return false;
			}
		}

		return false;
	}

	private static final String _COOKIE_PREFIX =
		"com.liferay.frontend.js.audiences=";

	private static final Log _log = LogFactoryUtil.getLog(
		AudiencesEntrySegmentsEntryProvider.class);

	@Reference
	private JSONFactory _jsonFactory;

}