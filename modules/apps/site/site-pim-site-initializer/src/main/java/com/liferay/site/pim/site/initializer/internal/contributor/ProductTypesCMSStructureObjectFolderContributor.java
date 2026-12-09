/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.pim.site.initializer.internal.contributor;

import com.liferay.frontend.data.set.model.FDSActionDropdownItem;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItem;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.site.cms.site.initializer.contributor.CMSStructureObjectFolderContributor;
import com.liferay.site.pim.site.initializer.constants.PIMObjectDefinitionConstants;
import com.liferay.site.pim.site.initializer.constants.PIMObjectFolderConstants;
import com.liferay.site.pim.site.initializer.internal.constants.PIMFDSNames;
import com.liferay.site.pim.site.initializer.internal.util.PIMProductsSectionUtil;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Stefano Motta
 */
@Component(service = CMSStructureObjectFolderContributor.class)
public class ProductTypesCMSStructureObjectFolderContributor
	implements CMSStructureObjectFolderContributor {

	@Override
	public String getBaseObjectDefinitionExternalReferenceCode() {
		if (!FeatureFlagManagerUtil.isEnabled(
				CompanyThreadLocal.getCompanyId(), "LPD-96666")) {

			return null;
		}

		return PIMObjectDefinitionConstants.
			EXTERNAL_REFERENCE_CODE_BASIC_PRODUCT;
	}

	@Override
	public List<DropdownItem> getBulkActionDropdownItems(
		HttpServletRequest httpServletRequest) {

		if (!FeatureFlagManagerUtil.isEnabled(
				CompanyThreadLocal.getCompanyId(), "LPD-96666")) {

			return null;
		}

		return ListUtil.fromArray(
			PIMProductsSectionUtil.getDeleteBulkActionDropdownItem(
				httpServletRequest));
	}

	@Override
	public List<DropdownItem> getCreationMenuDropdownItems(
		HttpServletRequest httpServletRequest,
		ObjectEntryFolder objectEntryFolder) {

		if (!FeatureFlagManagerUtil.isEnabled(
				CompanyThreadLocal.getCompanyId(), "LPD-96666") ||
			(objectEntryFolder == null)) {

			return null;
		}

		return PIMProductsSectionUtil.getCreationMenuDropdownItems(
			httpServletRequest, objectEntryFolder.getExternalReferenceCode());
	}

	@Override
	public String getCreationMenuIcon() {
		return "products";
	}

	@Override
	public Set<String> getDefaultValueExcludedObjectFieldNames() {
		return Set.of("sku");
	}

	@Override
	public Map<String, Object> getEmptyState(
		HttpServletRequest httpServletRequest) {

		if (!FeatureFlagManagerUtil.isEnabled(
				CompanyThreadLocal.getCompanyId(), "LPD-96666")) {

			return null;
		}

		return PIMProductsSectionUtil.getEmptyState(httpServletRequest);
	}

	@Override
	public List<FDSActionDropdownItem> getFDSActionDropdownItems(
		HttpServletRequest httpServletRequest) {

		if (!FeatureFlagManagerUtil.isEnabled(
				CompanyThreadLocal.getCompanyId(), "LPD-96666")) {

			return null;
		}

		return PIMProductsSectionUtil.getFDSActionDropdownItems(
			httpServletRequest);
	}

	@Override
	public String getFDSName() {
		if (!FeatureFlagManagerUtil.isEnabled(
				CompanyThreadLocal.getCompanyId(), "LPD-96666")) {

			return null;
		}

		return PIMFDSNames.PRODUCTS;
	}

	@Override
	public String getLabel() {
		return "product";
	}

	@Override
	public String getObjectEntryFolderExternalReferenceCode() {
		if (!FeatureFlagManagerUtil.isEnabled(
				CompanyThreadLocal.getCompanyId(), "LPD-96666")) {

			return null;
		}

		return ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_PRODUCTS;
	}

	@Override
	public String getObjectFolderExternalReferenceCode() {
		if (!FeatureFlagManagerUtil.isEnabled(
				CompanyThreadLocal.getCompanyId(), "LPD-96666")) {

			return null;
		}

		return PIMObjectFolderConstants.EXTERNAL_REFERENCE_CODE_PRODUCT_TYPES;
	}

	@Override
	public String getPropsTransformerModule() {
		if (!FeatureFlagManagerUtil.isEnabled(
				CompanyThreadLocal.getCompanyId(), "LPD-96666")) {

			return null;
		}

		return "{ProductsFDSPropsTransformer} from site-pim-site-initializer";
	}

	@Override
	public Map<String, List<String>> getSystemObjectFieldNames() {
		long companyId = CompanyThreadLocal.getCompanyId();

		if (!FeatureFlagManagerUtil.isEnabled(companyId, "LPD-96666")) {
			return Collections.emptyMap();
		}

		return HashMapBuilder.<String, List<String>>put(
			PIMObjectDefinitionConstants.EXTERNAL_REFERENCE_CODE_BASIC_PRODUCT,
			() -> _getSystemObjectFieldNames(
				companyId,
				PIMObjectDefinitionConstants.
					EXTERNAL_REFERENCE_CODE_BASIC_PRODUCT)
		).put(
			PIMObjectDefinitionConstants.
				EXTERNAL_REFERENCE_CODE_BASIC_PRODUCT_ATTACHMENT,
			() -> _getSystemObjectFieldNames(
				companyId,
				PIMObjectDefinitionConstants.
					EXTERNAL_REFERENCE_CODE_BASIC_PRODUCT_ATTACHMENT)
		).put(
			PIMObjectDefinitionConstants.
				EXTERNAL_REFERENCE_CODE_BASIC_PRODUCT_IMAGE,
			() -> _getSystemObjectFieldNames(
				companyId,
				PIMObjectDefinitionConstants.
					EXTERNAL_REFERENCE_CODE_BASIC_PRODUCT_IMAGE)
		).build();
	}

	@Override
	public boolean isGalleryViewEnabled() {
		return false;
	}

	private List<String> _getSystemObjectFieldNames(
		long companyId, String externalReferenceCode) {

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.
				fetchObjectDefinitionByExternalReferenceCode(
					externalReferenceCode, companyId);

		if (objectDefinition == null) {
			return null;
		}

		List<String> systemObjectFieldNames = TransformUtil.transform(
			_objectFieldLocalService.getObjectFields(
				objectDefinition.getObjectDefinitionId()),
			objectField -> {
				String businessType = objectField.getBusinessType();

				if (objectField.isSystem() &&
					!GetterUtil.getBoolean(objectField.getReadOnly()) &&
					!businessType.equals(
						ObjectFieldConstants.BUSINESS_TYPE_DATE) &&
					!businessType.equals(
						ObjectFieldConstants.BUSINESS_TYPE_DATE_TIME) &&
					!Objects.equals(
						objectField.getName(), "externalReferenceCode")) {

					return objectField.getName();
				}

				return null;
			});

		if (systemObjectFieldNames.isEmpty()) {
			return null;
		}

		return systemObjectFieldNames;
	}

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

}