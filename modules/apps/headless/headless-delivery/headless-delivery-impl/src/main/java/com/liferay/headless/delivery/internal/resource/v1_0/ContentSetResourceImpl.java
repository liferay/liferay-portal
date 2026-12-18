/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.delivery.internal.resource.v1_0;

import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.service.AssetListEntryService;
import com.liferay.asset.list.util.comparator.AssetListEntryTitleComparator;
import com.liferay.headless.delivery.dto.v1_0.ContentSet;
import com.liferay.headless.delivery.resource.v1_0.ContentSetResource;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemFormProvider;
import com.liferay.info.search.InfoSearchClassMapperRegistry;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.permission.GroupPermissionUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;

import java.util.HashSet;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Thiago Buarque
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v1_0/content-set.properties",
	scope = ServiceScope.PROTOTYPE, service = ContentSetResource.class
)
public class ContentSetResourceImpl extends BaseContentSetResourceImpl {

	@Override
	public Page<ContentSet> getSiteContentSetsPage(
			Long siteId, String search, Pagination pagination)
		throws Exception {

		GroupPermissionUtil.check(
			PermissionThreadLocal.getPermissionChecker(), siteId,
			ActionKeys.VIEW);

		String[] assetEntryTypes = _getAssetEntryTypes();
		long[] groupIds = {siteId};

		if (Validator.isNull(search)) {
			return Page.of(
				transform(
					_assetListEntryService.getAssetListEntries(
						groupIds, assetEntryTypes,
						pagination.getStartPosition(),
						pagination.getEndPosition(),
						AssetListEntryTitleComparator.getInstance(true)),
					this::_toContentSet),
				pagination,
				_assetListEntryService.getAssetListEntriesCount(
					groupIds, assetEntryTypes));
		}

		return Page.of(
			transform(
				_assetListEntryService.getAssetListEntries(
					groupIds, search, assetEntryTypes,
					pagination.getStartPosition(), pagination.getEndPosition(),
					AssetListEntryTitleComparator.getInstance(true)),
				this::_toContentSet),
			pagination,
			_assetListEntryService.getAssetListEntriesCount(
				groupIds, search, assetEntryTypes));
	}

	private String[] _getAssetEntryTypes() {
		Set<String> assetEntryTypes = new HashSet<>();

		for (String itemClassName :
				_infoItemServiceRegistry.getInfoItemClassNames(
					InfoItemFormProvider.class)) {

			assetEntryTypes.add(itemClassName);
			assetEntryTypes.add(
				_infoSearchClassMapperRegistry.getSearchClassName(
					itemClassName));
		}

		return ArrayUtil.toStringArray(assetEntryTypes);
	}

	private ContentSet _toContentSet(AssetListEntry assetListEntry) {
		return new ContentSet() {
			{
				setClassNameId(
					() -> _portal.getClassNameId(AssetListEntry.class));
				setExternalReferenceCode(
					assetListEntry::getExternalReferenceCode);
				setId(assetListEntry::getAssetListEntryId);
				setItemSubtype(assetListEntry::getAssetEntrySubtype);
				setItemType(assetListEntry::getAssetEntryType);
				setTitle(assetListEntry::getTitle);
			}
		};
	}

	@Reference
	private AssetListEntryService _assetListEntryService;

	@Reference
	private InfoItemServiceRegistry _infoItemServiceRegistry;

	@Reference
	private InfoSearchClassMapperRegistry _infoSearchClassMapperRegistry;

	@Reference
	private Portal _portal;

}