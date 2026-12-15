/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.changeset.web.internal.portlet.data.handler;

import com.liferay.asset.link.model.AssetLink;
import com.liferay.asset.link.model.adapter.StagedAssetLink;
import com.liferay.asset.link.service.AssetLinkLocalService;
import com.liferay.changeset.model.ChangesetCollection;
import com.liferay.changeset.model.ChangesetEntry;
import com.liferay.changeset.service.ChangesetCollectionLocalService;
import com.liferay.changeset.service.ChangesetEntryLocalService;
import com.liferay.exportimport.changeset.Changeset;
import com.liferay.exportimport.changeset.ChangesetManager;
import com.liferay.exportimport.changeset.constants.ChangesetPortletKeys;
import com.liferay.exportimport.constants.ExportImportConstants;
import com.liferay.exportimport.kernel.exception.ExportImportRuntimeException;
import com.liferay.exportimport.kernel.lar.BasePortletDataHandler;
import com.liferay.exportimport.kernel.lar.ExportImportClassedModelUtil;
import com.liferay.exportimport.kernel.lar.ExportImportDateUtil;
import com.liferay.exportimport.kernel.lar.ExportImportHelper;
import com.liferay.exportimport.kernel.lar.PortletDataContext;
import com.liferay.exportimport.kernel.lar.PortletDataException;
import com.liferay.exportimport.kernel.lar.PortletDataHandler;
import com.liferay.exportimport.kernel.lar.StagedModelDataHandlerUtil;
import com.liferay.exportimport.kernel.lar.StagedModelType;
import com.liferay.exportimport.kernel.staging.constants.StagingConstants;
import com.liferay.exportimport.staged.model.repository.StagedModelRepository;
import com.liferay.exportimport.staged.model.repository.StagedModelRepositoryRegistryUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.ActionableDynamicQuery;
import com.liferay.portal.kernel.dao.orm.RestrictionsFactoryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.ClassName;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.model.StagedModel;
import com.liferay.portal.kernel.model.TypedModel;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.model.adapter.util.ModelAdapterUtil;

import jakarta.portlet.PortletPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Máté Thurzó
 * @author Akos Thurzo
 */
@Component(
	property = "jakarta.portlet.name=" + ChangesetPortletKeys.CHANGESET,
	service = PortletDataHandler.class
)
public class ChangesetPortletDataHandler extends BasePortletDataHandler {

	public static final String SCHEMA_VERSION = "4.0.0";

	@Override
	public String exportData(
			PortletDataContext portletDataContext, String portletId,
			PortletPreferences portletPreferences)
		throws PortletDataException {

		Map<String, String[]> parameterMap =
			portletDataContext.getParameterMap();

		Object[] stagedModelTypesStrings = parameterMap.get("stagedModelTypes");

		if (ArrayUtil.isEmpty(stagedModelTypesStrings)) {
			return super.exportData(
				portletDataContext, portletId, portletPreferences);
		}

		Set<StagedModelType> deletionSystemEventStagedModelTypes =
			_getDeletionSystemEventStagedModelTypes(
				portletDataContext.getCompanyId());
		List<StagedModelType> stagedModelTypes = new ArrayList<>();

		for (Object stagedModelTypesString : stagedModelTypesStrings) {
			StagedModelType stagedModelType = StagedModelType.parse(
				String.valueOf(stagedModelTypesString));

			if (!deletionSystemEventStagedModelTypes.contains(
					stagedModelType)) {

				continue;
			}

			stagedModelTypes.add(stagedModelType);
		}

		setDeletionSystemEventStagedModelTypes(
			stagedModelTypes.toArray(new StagedModelType[0]));

		return super.exportData(
			portletDataContext, portletId, portletPreferences);
	}

	@Override
	public String getSchemaVersion() {
		return SCHEMA_VERSION;
	}

	@Override
	public String getSectionKey() {
		return ExportImportConstants.SECTION_KEY_OTHER;
	}

	@Activate
	protected void activate() {
		setDataAlwaysStaged(true);
	}

	@Override
	protected String doExportData(
			PortletDataContext portletDataContext, String portletId,
			PortletPreferences portletPreferences)
		throws Exception {

		String[] portletResourceNames = _getPortletResourceNames(
			portletDataContext);

		for (String portletResourceName : portletResourceNames) {
			portletDataContext.addPortletPermissions(portletResourceName);
		}

		Element rootElement = addExportDataRootElement(portletDataContext);

		rootElement.addAttribute(
			"group-id", String.valueOf(portletDataContext.getScopeGroupId()));

		Map<String, String[]> parameterMap =
			portletDataContext.getParameterMap();

		String changesetUuid = MapUtil.getString(parameterMap, "changesetUuid");

		if (Validator.isBlank(changesetUuid)) {
			long changesetCollectionId = MapUtil.getLong(
				parameterMap, "changesetCollectionId");

			ChangesetCollection changesetCollection = null;

			if (changesetCollectionId > 0) {
				changesetCollection =
					_changesetCollectionLocalService.getChangesetCollection(
						changesetCollectionId);
			}
			else if (ExportImportDateUtil.isRangeFromLastPublishDate(
						portletDataContext)) {

				changesetCollection =
					_changesetCollectionLocalService.fetchChangesetCollection(
						portletDataContext.getScopeGroupId(),
						StagingConstants.
							RANGE_FROM_LAST_PUBLISH_DATE_CHANGESET_NAME);
			}

			if (changesetCollection == null) {
				if (_log.isDebugEnabled()) {
					_log.debug(
						"ChangesetCollection is empty, there is nothing to " +
							"export");
				}

				return getExportDataRootElementString(rootElement);
			}

			_exportChangesetCollection(portletDataContext, changesetCollection);
		}
		else {
			Changeset changeset = _changesetManager.removeChangeset(
				changesetUuid);

			if (changeset == null) {
				return getExportDataRootElementString(rootElement);
			}

			for (StagedModel stagedModel : changeset.getStagedModels()) {
				if (stagedModel == null) {
					continue;
				}

				try {
					StagedModelDataHandlerUtil.exportStagedModel(
						portletDataContext, stagedModel);
				}
				catch (PortletDataException portletDataException) {
					throw new ExportImportRuntimeException(
						portletDataException);
				}
			}
		}

		_exportAssetLinks(portletDataContext);

		return getExportDataRootElementString(rootElement);
	}

	@Override
	protected PortletPreferences doImportData(
			PortletDataContext portletDataContext, String portletId,
			PortletPreferences portletPreferences, String data)
		throws Exception {

		Element importDataRootElement =
			portletDataContext.getImportDataRootElement();

		List<Element> entityTypeElements = importDataRootElement.elements();

		for (Element entityTypeElement : entityTypeElements) {
			List<Element> entityElements = entityTypeElement.elements();

			for (Element entityElement : entityElements) {
				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext, entityElement);
			}
		}

		_importPostProcessStagedModels(entityTypeElements, portletDataContext);

		String[] portletResourceNames = _getPortletResourceNames(
			portletDataContext);

		for (String portletResourceName : portletResourceNames) {
			portletDataContext.importPermissions(
				portletResourceName, portletDataContext.getSourceGroupId(),
				portletDataContext.getGroupId());
		}

		return portletPreferences;
	}

	private void _exportAssetLinks(PortletDataContext portletDataContext)
		throws Exception {

		for (Long linkId : portletDataContext.getAssetLinkIds()) {
			AssetLink assetLink = _assetLinkLocalService.fetchAssetLink(linkId);

			if (assetLink == null) {
				continue;
			}

			StagedAssetLink stagedAssetLink = ModelAdapterUtil.adapt(
				assetLink, AssetLink.class, StagedAssetLink.class);

			StagedModelDataHandlerUtil.exportStagedModel(
				portletDataContext, stagedAssetLink);
		}
	}

	private void _exportChangesetCollection(
			PortletDataContext portletDataContext,
			ChangesetCollection changesetCollection)
		throws Exception {

		ActionableDynamicQuery actionableDynamicQuery =
			_changesetEntryLocalService.getActionableDynamicQuery();

		actionableDynamicQuery.setAddCriteriaMethod(
			dynamicQuery -> dynamicQuery.add(
				RestrictionsFactoryUtil.eq(
					"changesetCollectionId",
					changesetCollection.getChangesetCollectionId())));
		actionableDynamicQuery.setPerformActionMethod(
			(ActionableDynamicQuery.PerformActionMethod<ChangesetEntry>)
				changesetEntry -> _exportStagedModel(
					portletDataContext, changesetEntry));

		actionableDynamicQuery.performActions();
	}

	private boolean _exportStagedModel(
			PortletDataContext portletDataContext,
			ChangesetEntry changesetEntry)
		throws PortalException {

		ClassName className = _classNameLocalService.getClassName(
			changesetEntry.getClassNameId());

		StagedModelRepository<?> stagedModelRepository =
			StagedModelRepositoryRegistryUtil.getStagedModelRepository(
				className.getValue());

		if (stagedModelRepository == null) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Staged model repository not found for " +
						className.getValue());
			}

			return false;
		}

		StagedModel stagedModel = stagedModelRepository.getStagedModel(
			changesetEntry.getClassPK());

		Map<String, String[]> parameterMap =
			portletDataContext.getParameterMap();

		boolean exportModel = _isExportModel(
			portletDataContext, className.getValue());

		if (!exportModel) {
			if (!(stagedModel instanceof TypedModel)) {
				return false;
			}

			TypedModel typedModel = (TypedModel)stagedModel;

			String referrerClassName = typedModel.getClassName();

			boolean exportTypedModel = MapUtil.getBoolean(
				parameterMap,
				className.getValue() + StringPool.POUND + referrerClassName);

			if (!exportTypedModel) {
				return false;
			}
		}

		String originalPortletId = portletDataContext.getPortletId();

		try {
			String portletId = _getPortletId(
				ExportImportClassedModelUtil.getClassName(stagedModel));

			if (Validator.isNotNull(portletId)) {
				portletDataContext.setPortletId(portletId);
			}

			StagedModelDataHandlerUtil.exportStagedModel(
				portletDataContext, stagedModel);
		}
		finally {
			portletDataContext.setPortletId(originalPortletId);
		}

		return true;
	}

	private Set<StagedModelType> _getDeletionSystemEventStagedModelTypes(
			long companyId)
		throws PortletDataException {

		Set<StagedModelType> deletionSystemEventStagedModelTypes =
			new HashSet<>();

		try {
			for (Portlet portlet :
					_exportImportHelper.getDataSiteAndInstanceLevelPortlets(
						companyId)) {

				PortletDataHandler portletDataHandler =
					portlet.getPortletDataHandlerInstance();

				Collections.addAll(
					deletionSystemEventStagedModelTypes,
					portletDataHandler.
						getDeletionSystemEventStagedModelTypes());
			}
		}
		catch (Exception exception) {
			throw new PortletDataException(exception);
		}

		return deletionSystemEventStagedModelTypes;
	}

	private String _getPortletId(String className) {
		Portlet dataSiteLevelPortlet =
			_exportImportHelper.getDataSiteLevelPortlet(
				className, CompanyThreadLocal.getCompanyId(), true);

		if (dataSiteLevelPortlet == null) {
			return null;
		}

		return dataSiteLevelPortlet.getRootPortletId();
	}

	private String[] _getPortletResourceNames(
		PortletDataContext portletDataContext) {

		Map<String, String[]> parameterMap =
			portletDataContext.getParameterMap();

		return parameterMap.getOrDefault("portletResourceNames", new String[0]);
	}

	private void _importPostProcessStagedModels(
			List<Element> entityTypeElements,
			PortletDataContext portletDataContext)
		throws Exception {

		Map<String, Map<?, ?>> newPrimaryKeysMaps =
			portletDataContext.getNewPrimaryKeysMaps();
		Map<String, String> postProcessStagedModelPaths = new HashMap<>();

		for (Map.Entry<String, Map<?, ?>> entry :
				newPrimaryKeysMaps.entrySet()) {

			String key = entry.getKey();

			if (!key.endsWith(".postProcessStagedModelPath")) {
				continue;
			}

			postProcessStagedModelPaths.putAll(
				(Map<String, String>)entry.getValue());
		}

		if (postProcessStagedModelPaths.isEmpty()) {
			return;
		}

		for (String modelPath : postProcessStagedModelPaths.values()) {
			portletDataContext.removePrimaryKey(modelPath);
		}

		for (Element entityTypeElement : entityTypeElements) {
			List<Element> entityElements = entityTypeElement.elements();

			for (Element entityElement : entityElements) {
				String uuid = entityElement.attributeValue("uuid");

				if (postProcessStagedModelPaths.remove(uuid) == null) {
					continue;
				}

				StagedModelDataHandlerUtil.importStagedModel(
					portletDataContext, entityElement);
			}
		}
	}

	private boolean _isExportModel(
		PortletDataContext portletDataContext, String className) {

		Map<String, String[]> parameterMap =
			portletDataContext.getParameterMap();

		boolean exportModel = MapUtil.getBoolean(parameterMap, className);

		if (exportModel) {
			return true;
		}

		return MapUtil.getBoolean(
			parameterMap,
			className + StringPool.POUND +
				StagedModelType.REFERRER_CLASS_NAME_ALL);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ChangesetPortletDataHandler.class);

	@Reference
	private AssetLinkLocalService _assetLinkLocalService;

	@Reference
	private ChangesetCollectionLocalService _changesetCollectionLocalService;

	@Reference
	private ChangesetEntryLocalService _changesetEntryLocalService;

	@Reference
	private ChangesetManager _changesetManager;

	@Reference
	private ClassNameLocalService _classNameLocalService;

	@Reference
	private ExportImportHelper _exportImportHelper;

}