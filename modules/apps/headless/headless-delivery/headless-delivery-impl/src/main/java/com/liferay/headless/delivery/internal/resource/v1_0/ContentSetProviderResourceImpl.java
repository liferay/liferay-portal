/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.internal.resource.v1_0;

import com.liferay.asset.kernel.AssetRendererFactoryRegistryUtil;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetRendererFactory;
import com.liferay.headless.delivery.dto.v1_0.ContentSetProvider;
import com.liferay.headless.delivery.dto.v1_0.DefaultContentSetProvider;
import com.liferay.headless.delivery.dto.v1_0.RelatedContentSetProvider;
import com.liferay.headless.delivery.dto.v1_0.RepeatableFieldContentSetProvider;
import com.liferay.headless.delivery.resource.v1_0.ContentSetProviderResource;
import com.liferay.info.collection.provider.InfoCollectionProvider;
import com.liferay.info.collection.provider.RelatedInfoItemCollectionProvider;
import com.liferay.info.collection.provider.RepeatableFieldInfoItemCollectionProvider;
import com.liferay.info.collection.provider.SingleFormVariationInfoCollectionProvider;
import com.liferay.info.exception.NoSuchFormVariationException;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldSetEntry;
import com.liferay.info.form.InfoForm;
import com.liferay.info.item.InfoItemFormVariation;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFormVariationsProvider;
import com.liferay.info.item.provider.RepeatableFieldsInfoItemFormProvider;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.permission.GroupPermissionUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;

import jakarta.ws.rs.BadRequestException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Thiago Buarque
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v1_0/content-set-provider.properties",
	scope = ServiceScope.PROTOTYPE, service = ContentSetProviderResource.class
)
public class ContentSetProviderResourceImpl
	extends BaseContentSetProviderResourceImpl {

	@Override
	public Page<ContentSetProvider> getSiteContentSetProvidersPage(
			Long siteId, String search, String sourceItemSubtype,
			String sourceItemType, String type, Pagination pagination)
		throws Exception {

		ContentSetProvider.Type contentSetProviderType = null;

		try {
			contentSetProviderType = ContentSetProvider.Type.create(type);
		}
		catch (IllegalArgumentException illegalArgumentException) {
			throw new BadRequestException(
				illegalArgumentException.getMessage(),
				illegalArgumentException);
		}

		GroupPermissionUtil.check(
			PermissionThreadLocal.getPermissionChecker(), siteId,
			ActionKeys.VIEW);

		List<ContentSetProvider> contentSetProviders = null;

		try (AutoCloseable autoCloseable =
				_layoutServiceContextHelper.getServiceContextAutoCloseable(
					_groupLocalService.getGroup(siteId), contextUser)) {

			contentSetProviders = _getContentSetProviders(
				contentSetProviderType, siteId, sourceItemSubtype,
				sourceItemType);
		}

		if (Validator.isNotNull(search)) {
			String lowerCaseSearch = StringUtil.toLowerCase(search);

			contentSetProviders = ListUtil.filter(
				contentSetProviders,
				contentSetProvider -> {
					String title = contentSetProvider.getTitle();

					if (title == null) {
						return false;
					}

					String lowerCaseTitle = StringUtil.toLowerCase(title);

					return lowerCaseTitle.contains(lowerCaseSearch);
				});
		}

		contentSetProviders = ListUtil.sort(
			contentSetProviders,
			Comparator.comparing(
				ContentSetProvider::getTitle,
				Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));

		return Page.of(
			ListUtil.subList(
				contentSetProviders, pagination.getStartPosition(),
				pagination.getEndPosition()),
			pagination, contentSetProviders.size());
	}

	private List<ContentSetProvider> _getContentSetProviders(
			ContentSetProvider.Type contentSetProviderType, long groupId,
			String sourceItemSubtype, String sourceItemType)
		throws Exception {

		List<ContentSetProvider> contentSetProviders = new ArrayList<>();

		if (_isType(
				contentSetProviderType,
				ContentSetProvider.Type.DEFAULT_CONTENT_SET_PROVIDER)) {

			contentSetProviders.addAll(_getDefaultContentSetProviders());
		}

		if (Validator.isNull(sourceItemType)) {
			return contentSetProviders;
		}

		if (_isType(
				contentSetProviderType,
				ContentSetProvider.Type.RELATED_CONTENT_SET_PROVIDER)) {

			contentSetProviders.addAll(
				_getRelatedContentSetProviders(sourceItemType));
		}

		if (_isType(
				contentSetProviderType,
				ContentSetProvider.Type.
					REPEATABLE_FIELD_CONTENT_SET_PROVIDER)) {

			contentSetProviders.addAll(
				transform(
					_getRepeatableInfoFieldSetEntries(
						groupId, sourceItemSubtype, sourceItemType),
					infoFieldSetEntry -> _toRepeatableFieldContentSetProvider(
						infoFieldSetEntry, sourceItemSubtype, sourceItemType)));
		}

		return contentSetProviders;
	}

	private List<ContentSetProvider> _getDefaultContentSetProviders() {
		return transform(
			_infoItemServiceRegistry.getAllInfoItemServices(
				(Class<InfoCollectionProvider<?>>)
					(Class<?>)InfoCollectionProvider.class),
			infoCollectionProvider -> {
				if (!infoCollectionProvider.isAvailable()) {
					return null;
				}

				return _toDefaultContentSetProvider(infoCollectionProvider);
			});
	}

	private String _getItemSubtype(
		InfoCollectionProvider<?> infoCollectionProvider) {

		if (!(infoCollectionProvider instanceof
				SingleFormVariationInfoCollectionProvider<?>
					singleFormVariationInfoCollectionProvider)) {

			return null;
		}

		return singleFormVariationInfoCollectionProvider.getFormVariationKey();
	}

	private List<ContentSetProvider> _getRelatedContentSetProviders(
		String sourceItemType) {

		List<ContentSetProvider> contentSetProviders = new ArrayList<>();

		for (String sourceItemClassName :
				_getSourceItemClassNames(sourceItemType)) {

			contentSetProviders.addAll(
				transform(
					_infoItemServiceRegistry.getAllInfoItemServices(
						(Class<RelatedInfoItemCollectionProvider<?, ?>>)
							(Class<?>)RelatedInfoItemCollectionProvider.class,
						sourceItemClassName),
					relatedInfoItemCollectionProvider -> {
						if (!relatedInfoItemCollectionProvider.isAvailable()) {
							return null;
						}

						return _toRelatedContentSetProvider(
							relatedInfoItemCollectionProvider);
					}));
		}

		return contentSetProviders;
	}

	private List<InfoFieldSetEntry> _getRepeatableInfoFieldSetEntries(
			long groupId, String sourceItemSubtype, String sourceItemType)
		throws Exception {

		if (Validator.isNotNull(sourceItemSubtype) &&
			!_hasInfoItemFormVariation(
				groupId, sourceItemSubtype, sourceItemType)) {

			return Collections.emptyList();
		}

		RepeatableFieldsInfoItemFormProvider<?>
			repeatableFieldsInfoItemFormProvider =
				_infoItemServiceRegistry.getFirstInfoItemService(
					RepeatableFieldsInfoItemFormProvider.class, sourceItemType);

		if (repeatableFieldsInfoItemFormProvider == null) {
			return Collections.emptyList();
		}

		InfoForm infoForm = null;

		try {
			infoForm =
				repeatableFieldsInfoItemFormProvider.
					getRepeatableFieldsInfoForm(sourceItemSubtype);
		}
		catch (NoSuchFormVariationException noSuchFormVariationException) {
			if (_log.isDebugEnabled()) {
				_log.debug(noSuchFormVariationException);
			}

			return Collections.emptyList();
		}

		return ListUtil.filter(
			infoForm.getInfoFieldSetEntries(),
			infoFieldSetEntry -> {
				if (infoFieldSetEntry instanceof InfoField<?> infoField) {
					return infoField.isRepeatable();
				}

				return true;
			});
	}

	private List<String> _getSourceItemClassNames(String sourceItemType) {
		List<String> sourceItemClassNames = new ArrayList<>();

		sourceItemClassNames.add(sourceItemType);

		AssetRendererFactory<?> assetRendererFactory =
			AssetRendererFactoryRegistryUtil.getAssetRendererFactoryByClassName(
				_infoSearchClassMapperRegistry.getSearchClassName(
					sourceItemType));

		if (assetRendererFactory != null) {
			sourceItemClassNames.add(AssetEntry.class.getName());
		}

		return sourceItemClassNames;
	}

	private boolean _hasInfoItemFormVariation(
		long groupId, String itemSubtype, String itemType) {

		InfoItemFormVariationsProvider<?> infoItemFormVariationsProvider =
			_infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemFormVariationsProvider.class, itemType);

		if (infoItemFormVariationsProvider == null) {
			return false;
		}

		for (InfoItemFormVariation infoItemFormVariation :
				infoItemFormVariationsProvider.getInfoItemFormVariations(
					groupId)) {

			if (Objects.equals(infoItemFormVariation.getKey(), itemSubtype)) {
				return true;
			}
		}

		return false;
	}

	private boolean _isType(
		ContentSetProvider.Type contentSetProviderType,
		ContentSetProvider.Type type) {

		if ((contentSetProviderType == null) ||
			(contentSetProviderType == type)) {

			return true;
		}

		return false;
	}

	private ContentSetProvider _toDefaultContentSetProvider(
		InfoCollectionProvider<?> infoCollectionProvider) {

		String collectionItemClassName =
			infoCollectionProvider.getCollectionItemClassName();
		String infoCollectionProviderItemSubtype = _getItemSubtype(
			infoCollectionProvider);
		String infoCollectionProviderKey = infoCollectionProvider.getKey();
		String label = infoCollectionProvider.getLabel(
			contextAcceptLanguage.getPreferredLocale());

		return new DefaultContentSetProvider() {
			{
				setItemSubtype(() -> infoCollectionProviderItemSubtype);
				setItemType(() -> collectionItemClassName);
				setKey(() -> infoCollectionProviderKey);
				setTitle(() -> label);
				setType(
					() -> ContentSetProvider.Type.DEFAULT_CONTENT_SET_PROVIDER);
			}
		};
	}

	private ContentSetProvider _toRelatedContentSetProvider(
		RelatedInfoItemCollectionProvider<?, ?>
			relatedInfoItemCollectionProvider) {

		String collectionItemClassName =
			relatedInfoItemCollectionProvider.getCollectionItemClassName();
		String label = relatedInfoItemCollectionProvider.getLabel(
			contextAcceptLanguage.getPreferredLocale());
		String relatedInfoItemCollectionProviderItemSubtype = _getItemSubtype(
			relatedInfoItemCollectionProvider);
		String relatedInfoItemCollectionProviderKey =
			relatedInfoItemCollectionProvider.getKey();
		String sourceItemClassName =
			relatedInfoItemCollectionProvider.getSourceItemClassName();

		return new RelatedContentSetProvider() {
			{
				setItemSubtype(
					() -> relatedInfoItemCollectionProviderItemSubtype);
				setItemType(() -> collectionItemClassName);
				setKey(() -> relatedInfoItemCollectionProviderKey);
				setSourceItemType(() -> sourceItemClassName);
				setTitle(() -> label);
				setType(
					() -> ContentSetProvider.Type.RELATED_CONTENT_SET_PROVIDER);
			}
		};
	}

	private ContentSetProvider _toRepeatableFieldContentSetProvider(
		InfoFieldSetEntry infoFieldSetEntry, String sourceFormVariationKey,
		String sourceItemClassName) {

		return new RepeatableFieldContentSetProvider() {
			{
				setFieldName(infoFieldSetEntry::getUniqueId);
				setKey(
					RepeatableFieldInfoItemCollectionProvider.class::getName);
				setSourceItemSubtype(() -> sourceFormVariationKey);
				setSourceItemType(() -> sourceItemClassName);
				setTitle(
					() -> infoFieldSetEntry.getLabel(
						contextAcceptLanguage.getPreferredLocale()));
				setType(
					() ->
						ContentSetProvider.Type.
							REPEATABLE_FIELD_CONTENT_SET_PROVIDER);
			}
		};
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ContentSetProviderResourceImpl.class);

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;

	@Reference
	private LayoutServiceContextHelper _layoutServiceContextHelper;

}