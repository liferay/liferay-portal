/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.frontend.js.audiences;

import com.liferay.frontend.js.audiences.ElementVariations;
import com.liferay.frontend.js.audiences.ElementVariationsProvider;
import com.liferay.layout.content.page.editor.web.internal.cache.ElementVariationsCache;
import com.liferay.layout.content.page.editor.web.internal.frontend.js.audiences.util.ElementVariationsJSUtil;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRelElementVariation;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRelElementVariationAudienceEntryRel;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelElementVariationAudienceEntryRelLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelElementVariationLocalService;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.frontend.hashed.files.HashedFilesUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.permission.LayoutPermissionUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Localization;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.model.SegmentsExperienceAudienceEntryRel;
import com.liferay.segments.service.SegmentsExperienceAudienceEntryRelLocalService;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Eudaldo Alonso
 */
@Component(service = ElementVariationsProvider.class)
public class ElementVariationsProviderImpl
	implements ElementVariationsProvider {

	@Override
	public ElementVariations getElementVariations(
		long plid, long segmentsExperienceId) {

		Layout layout = _layoutLocalService.fetchLayout(plid);

		if ((layout == null) ||
			!FeatureFlagManagerUtil.isEnabled(
				layout.getCompanyId(), "LPD-85746") ||
			!_hasViewPermission(layout)) {

			return null;
		}

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperienceId);

		if ((segmentsExperience == null) ||
			(segmentsExperience.getPlid() != plid)) {

			return null;
		}

		if (layout.isDraftLayout()) {
			if (!_hasPreviewDraftPermission(layout)) {
				return null;
			}

			return _getElementVariations(layout, segmentsExperience);
		}

		ElementVariations elementVariations =
			_elementVariationsCache.getElementVariations(
				plid, segmentsExperienceId);

		if (elementVariations != null) {
			return elementVariations;
		}

		elementVariations = _getElementVariations(layout, segmentsExperience);

		_elementVariationsCache.putElementVariations(
			plid, segmentsExperienceId, elementVariations);

		return elementVariations;
	}

	private String _getDefaultLanguageId(
		LayoutPageTemplateStructureRelElementVariation
			layoutPageTemplateStructureRelElementVariation) {

		for (String xml :
				new String[] {
					layoutPageTemplateStructureRelElementVariation.getHtml(),
					layoutPageTemplateStructureRelElementVariation.getJs()
				}) {

			if (Validator.isNotNull(xml)) {
				return _localization.getDefaultLanguageId(xml);
			}
		}

		return LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault());
	}

	private String _getElementVariationJS(
		LayoutPageTemplateStructureRelElementVariation
			layoutPageTemplateStructureRelElementVariation,
		List<LayoutPageTemplateStructureRelElementVariationAudienceEntryRel>
			layoutPageTemplateStructureRelElementVariationAudienceEntryRels) {

		JSONArray audienceEntryERCsJSONArray = _jsonFactory.createJSONArray();

		for (LayoutPageTemplateStructureRelElementVariationAudienceEntryRel
				layoutPageTemplateStructureRelElementVariationAudienceEntryRel :
					layoutPageTemplateStructureRelElementVariationAudienceEntryRels) {

			audienceEntryERCsJSONArray.put(
				layoutPageTemplateStructureRelElementVariationAudienceEntryRel.
					getAudienceEntryERC());
		}

		return StringUtil.replace(
			JSONUtil.put(
				"audienceEntryERCs", audienceEntryERCsJSONArray
			).put(
				"defaultLanguageId",
				_getDefaultLanguageId(
					layoutPageTemplateStructureRelElementVariation)
			).put(
				"hide", layoutPageTemplateStructureRelElementVariation.getHide()
			).put(
				"html",
				_getLocalizedValuesJSONObject(
					layoutPageTemplateStructureRelElementVariation.getHtmlMap())
			).put(
				"js", "[$ELEMENT_VARIATION_JS$]"
			).put(
				"targetElement",
				layoutPageTemplateStructureRelElementVariation.
					getTargetElement()
			).toString(),
			"\"[$ELEMENT_VARIATION_JS$]\"",
			_getJSFunctions(layoutPageTemplateStructureRelElementVariation));
	}

	private ElementVariations _getElementVariations(
		Layout layout, SegmentsExperience segmentsExperience) {

		String content = ElementVariationsJSUtil.getContent(
			_getElementVariationsJS(
				layout.getPlid(),
				segmentsExperience.getExternalReferenceCode()),
			_getSortedAudienceEntryERCs(
				layout.getGroupId(),
				segmentsExperience.getExternalReferenceCode()));

		return new ElementVariations(
			content, HashedFilesUtil.computeHash(content));
	}

	private String _getElementVariationsJS(
		long plid, String segmentsExperienceERC) {

		List<String> elementVariationsJS = TransformUtil.transform(
			_layoutPageTemplateStructureRelElementVariationLocalService.
				getLayoutPageTemplateStructureRelElementVariations(
					true, plid, segmentsExperienceERC),
			layoutPageTemplateStructureRelElementVariation ->
				_getElementVariationJS(
					layoutPageTemplateStructureRelElementVariation,
					_layoutPageTemplateStructureRelElementVariationAudienceEntryRelLocalService.
						getLayoutPageTemplateStructureRelElementVariationAudienceEntryRels(
							layoutPageTemplateStructureRelElementVariation.
								getGroupId(),
							layoutPageTemplateStructureRelElementVariation.
								getExternalReferenceCode())));

		return StringBundler.concat(
			CharPool.OPEN_BRACKET,
			StringUtil.merge(elementVariationsJS, StringPool.COMMA),
			CharPool.CLOSE_BRACKET);
	}

	private String _getJSFunctions(
		LayoutPageTemplateStructureRelElementVariation
			layoutPageTemplateStructureRelElementVariation) {

		Map<Locale, String> jsMap =
			layoutPageTemplateStructureRelElementVariation.getJsMap();

		List<String> jsFunctions = TransformUtil.transform(
			jsMap.entrySet(),
			entry -> {
				if (Validator.isNull(entry.getValue())) {
					return null;
				}

				return StringBundler.concat(
					StringPool.QUOTE, LocaleUtil.toLanguageId(entry.getKey()),
					"\": function (element) {\n", entry.getValue(), "\n}");
			});

		return StringBundler.concat(
			CharPool.OPEN_CURLY_BRACE,
			StringUtil.merge(jsFunctions, StringPool.COMMA_AND_SPACE),
			CharPool.CLOSE_CURLY_BRACE);
	}

	private JSONObject _getLocalizedValuesJSONObject(
		Map<Locale, String> valuesMap) {

		JSONObject jsonObject = _jsonFactory.createJSONObject();

		for (Map.Entry<Locale, String> entry : valuesMap.entrySet()) {
			if (Validator.isNull(entry.getValue())) {
				continue;
			}

			jsonObject.put(
				LocaleUtil.toLanguageId(entry.getKey()), entry.getValue());
		}

		return jsonObject;
	}

	private List<String> _getSortedAudienceEntryERCs(
		long groupId, String segmentsExperienceERC) {

		return TransformUtil.transform(
			_segmentsExperienceAudienceEntryRelLocalService.
				getSegmentsExperienceAudienceEntryRels(
					groupId, segmentsExperienceERC),
			SegmentsExperienceAudienceEntryRel::getAudienceEntryERC);
	}

	private boolean _hasPreviewDraftPermission(Layout layout) {
		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		if (permissionChecker == null) {
			return false;
		}

		try {
			return LayoutPermissionUtil.containsLayoutPreviewDraftPermission(
				permissionChecker, layout.getClassPK());
		}
		catch (PortalException portalException) {
			_log.error(portalException);

			return false;
		}
	}

	private boolean _hasViewPermission(Layout layout) {
		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		if (permissionChecker == null) {
			return false;
		}

		try {
			return _layoutModelResourcePermission.contains(
				permissionChecker, layout, ActionKeys.VIEW);
		}
		catch (PortalException portalException) {
			_log.error(portalException);

			return false;
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ElementVariationsProviderImpl.class);

	@Reference
	private ElementVariationsCache _elementVariationsCache;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference(
		target = "(model.class.name=com.liferay.portal.kernel.model.Layout)"
	)
	private ModelResourcePermission<Layout> _layoutModelResourcePermission;

	@Reference
	private
		LayoutPageTemplateStructureRelElementVariationAudienceEntryRelLocalService
			_layoutPageTemplateStructureRelElementVariationAudienceEntryRelLocalService;

	@Reference
	private LayoutPageTemplateStructureRelElementVariationLocalService
		_layoutPageTemplateStructureRelElementVariationLocalService;

	@Reference
	private Localization _localization;

	@Reference
	private SegmentsExperienceAudienceEntryRelLocalService
		_segmentsExperienceAudienceEntryRelLocalService;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}