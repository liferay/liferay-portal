/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.pim.internal.resource.v1_0;

import com.liferay.headless.pim.dto.v1_0.ProductVariantOption;
import com.liferay.headless.pim.dto.v1_0.ProductVariantOptionValue;
import com.liferay.headless.pim.resource.v1_0.ProductVariantOptionResource;
import com.liferay.list.type.service.ListTypeEntryLocalService;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.NoSuchGroupException;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;
import com.liferay.portal.vulcan.util.GroupUtil;

import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ServiceScope;

/**
 * @author Balazs Breier
 */
@Component(
	properties = "OSGI-INF/liferay/rest/v1_0/product-variant-option.properties",
	scope = ServiceScope.PROTOTYPE, service = ProductVariantOptionResource.class
)
public class ProductVariantOptionResourceImpl
	extends BaseProductVariantOptionResourceImpl {

	@Override
	public Page<ProductVariantOption> getScopeScopeKeyProductVariantOptionsPage(
			String scopeKey, String className, String externalReferenceCode,
			String search, Pagination pagination)
		throws Exception {

		Long groupId = GroupUtil.getGroupId(
			contextCompany.getCompanyId(), scopeKey, groupLocalService);

		if (groupId == null) {
			throw new NoSuchGroupException();
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.getObjectDefinitionByClassName(
				contextCompany.getCompanyId(), className);

		ObjectEntry objectEntry = _objectEntryService.getObjectEntry(
			externalReferenceCode, groupId,
			objectDefinition.getObjectDefinitionId());

		List<ObjectField> objectFields =
			_objectFieldLocalService.getObjectFieldsByBusinessType(
				objectDefinition.getObjectDefinitionId(),
				ObjectFieldConstants.BUSINESS_TYPE_PICKLIST);

		if (Validator.isNotNull(search)) {
			objectFields = ListUtil.filter(
				objectFields,
				objectField ->
					StringUtil.containsIgnoreCase(
						objectField.getLabel(
							contextAcceptLanguage.getPreferredLocale()),
						search, StringPool.BLANK) ||
					StringUtil.containsIgnoreCase(
						objectField.getName(), search, StringPool.BLANK));
		}

		return Page.of(
			transform(
				ListUtil.subList(
					objectFields, pagination.getStartPosition(),
					pagination.getEndPosition()),
				objectField -> _toProductVariantOption(
					objectEntry, objectField)),
			pagination, objectFields.size());
	}

	private ProductVariantOption _toProductVariantOption(
		ObjectEntry objectEntry, ObjectField objectField) {

		return new ProductVariantOption() {
			{
				setLabel(
					() -> objectField.getLabel(
						contextAcceptLanguage.getPreferredLocale()));
				setName(objectField::getName);
				setProductVariantOptionValues(
					() -> transformToArray(
						ListUtil.filter(
							_listTypeEntryLocalService.getListTypeEntries(
								objectField.getListTypeDefinitionId()),
							listTypeEntry ->
								listTypeEntry.getStatus() ==
									WorkflowConstants.STATUS_APPROVED),
						listTypeEntry -> new ProductVariantOptionValue() {
							{
								setKey(listTypeEntry::getKey);
								setLabel(
									() -> listTypeEntry.getName(
										contextAcceptLanguage.
											getPreferredLocale()));
							}
						},
						ProductVariantOptionValue.class));
				setValue(
					() -> {
						String value = MapUtil.getString(
							objectEntry.getValues(), objectField.getName());

						if (Validator.isNull(value)) {
							return null;
						}

						return value;
					});
			}
		};
	}

	@Reference
	private ListTypeEntryLocalService _listTypeEntryLocalService;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectEntryService _objectEntryService;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

}