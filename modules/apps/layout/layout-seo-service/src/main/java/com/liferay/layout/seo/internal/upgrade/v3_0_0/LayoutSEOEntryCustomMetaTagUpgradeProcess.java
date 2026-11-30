/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.internal.upgrade.v3_0_0;

import com.liferay.change.tracking.constants.CTConstants;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.model.CTEntry;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTEntryLocalService;
import com.liferay.dynamic.data.mapping.model.DDMField;
import com.liferay.dynamic.data.mapping.model.DDMFieldAttribute;
import com.liferay.dynamic.data.mapping.model.DDMStorageLink;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.Value;
import com.liferay.dynamic.data.mapping.service.DDMStructureLocalService;
import com.liferay.dynamic.data.mapping.storage.DDMFormFieldValue;
import com.liferay.dynamic.data.mapping.storage.DDMFormValues;
import com.liferay.dynamic.data.mapping.storage.DDMStorageEngineManager;
import com.liferay.layout.seo.internal.upgrade.v3_0_0.util.LayoutSEOEntryCustomMetaTagTable;
import com.liferay.layout.seo.model.LayoutSEOEntry;
import com.liferay.layout.seo.model.LayoutSEOEntryCustomMetaTag;
import com.liferay.layout.seo.model.impl.LayoutSEOEntryCustomMetaTagImpl;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.ClassNameLocalService;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.upgrade.UpgradeProcessFactory;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.LocalizationUtil;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * @author Eudaldo Alonso
 */
public class LayoutSEOEntryCustomMetaTagUpgradeProcess extends UpgradeProcess {

	public LayoutSEOEntryCustomMetaTagUpgradeProcess(
		ClassNameLocalService classNameLocalService,
		CompanyLocalService companyLocalService,
		CTCollectionLocalService ctCollectionLocalService,
		CTEntryLocalService ctEntryLocalService,
		DDMStorageEngineManager ddmStorageEngineManager,
		DDMStructureLocalService ddmStructureLocalService,
		GroupLocalService groupLocalService) {

		_classNameLocalService = classNameLocalService;
		_companyLocalService = companyLocalService;
		_ctCollectionLocalService = ctCollectionLocalService;
		_ctEntryLocalService = ctEntryLocalService;
		_ddmStorageEngineManager = ddmStorageEngineManager;
		_ddmStructureLocalService = ddmStructureLocalService;
		_groupLocalService = groupLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		if (!hasColumn("LayoutSEOEntry", "DDMStorageId")) {
			return;
		}

		_deleteLayoutSEOEntryCustomMetaTags();

		Map<Long, Set<Long>> addedLayoutSEOEntryCustomMetaTagIdsMap =
			new HashMap<>();
		Map<Long, Set<Long>> ddmStorageIdsMap = new TreeMap<>();
		Map<Long, Set<Long>> deletedLayoutSEOEntryCustomMetaTagIdsMap =
			new HashMap<>();

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select ctCollectionId, layoutSEOEntryId, groupId, ",
					"companyId, DDMStorageId from LayoutSEOEntry where ",
					"(DDMStorageId > 0 and exists (select 1 from ",
					"DDMStorageLink where DDMStorageLink.classPK = ",
					"LayoutSEOEntry.DDMStorageId)) or (ctCollectionId > 0 and ",
					"(DDMStorageId is null or DDMStorageId = 0)) order by ",
					"ctCollectionId"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					StringBundler.concat(
						"insert into LayoutSEOEntryCustomMetaTag (",
						"mvccVersion, ctCollectionId, groupId, companyId, ",
						"layoutSEOEntryCustomMetaTagId, layoutSEOEntryId, ",
						"property, content) values (?, ?, ?, ?, ?, ?, ?, ?)"));
			ResultSet resultSet = preparedStatement1.executeQuery()) {

			Map<Long, List<Map.Entry<String, String>>>
				productionCustomMetaTagsMap = new HashMap<>();
			Map<Long, List<Long>> productionLayoutSEOEntryCustomMetaTagIdsMap =
				new HashMap<>();
			Set<Long> publicationLayoutSEOEntryIds =
				_getPublicationLayoutSEOEntryIds();

			_loadProductionLayoutSEOEntryCustomMetaTags(
				productionCustomMetaTagsMap,
				productionLayoutSEOEntryCustomMetaTagIdsMap,
				publicationLayoutSEOEntryIds);

			while (resultSet.next()) {
				long companyId = resultSet.getLong("companyId");
				long ctCollectionId = resultSet.getLong("ctCollectionId");
				long ddmStorageId = resultSet.getLong("DDMStorageId");
				long groupId = resultSet.getLong("groupId");
				long layoutSEOEntryId = resultSet.getLong("layoutSEOEntryId");

				long writableCTCollectionId = _getWritableCTCollectionId(
					ctCollectionId);

				List<Map.Entry<String, String>> customMetaTags =
					Collections.emptyList();

				if (ddmStorageId > 0) {
					Set<Long> ddmStorageIds = ddmStorageIdsMap.computeIfAbsent(
						writableCTCollectionId, key -> new HashSet<>());

					ddmStorageIds.add(ddmStorageId);

					customMetaTags = _getCustomMetaTags(
						writableCTCollectionId, ddmStorageId);
				}

				if (writableCTCollectionId ==
						CTConstants.CT_COLLECTION_ID_PRODUCTION) {

					List<Long> layoutSEOEntryCustomMetaTagIds =
						_addLayoutSEOEntryCustomMetaTags(
							companyId, ctCollectionId, customMetaTags, groupId,
							layoutSEOEntryId, preparedStatement2);

					if ((ctCollectionId ==
							CTConstants.CT_COLLECTION_ID_PRODUCTION) &&
						publicationLayoutSEOEntryIds.contains(
							layoutSEOEntryId)) {

						productionLayoutSEOEntryCustomMetaTagIdsMap.put(
							layoutSEOEntryId, layoutSEOEntryCustomMetaTagIds);
						productionCustomMetaTagsMap.put(
							layoutSEOEntryId, customMetaTags);
					}

					continue;
				}

				if (customMetaTags.equals(
						productionCustomMetaTagsMap.get(layoutSEOEntryId))) {

					continue;
				}

				Set<Long> addedLayoutSEOEntryCustomMetaTagIds =
					addedLayoutSEOEntryCustomMetaTagIdsMap.computeIfAbsent(
						writableCTCollectionId, key -> new HashSet<>());

				addedLayoutSEOEntryCustomMetaTagIds.addAll(
					_addLayoutSEOEntryCustomMetaTags(
						companyId, ctCollectionId, customMetaTags, groupId,
						layoutSEOEntryId, preparedStatement2));

				Set<Long> deletedLayoutSEOEntryCustomMetaTagIds =
					deletedLayoutSEOEntryCustomMetaTagIdsMap.computeIfAbsent(
						writableCTCollectionId, key -> new HashSet<>());

				deletedLayoutSEOEntryCustomMetaTagIds.addAll(
					productionLayoutSEOEntryCustomMetaTagIdsMap.getOrDefault(
						layoutSEOEntryId, Collections.emptyList()));
			}

			_addDeletionsForDeletedLayoutSEOEntries(
				deletedLayoutSEOEntryCustomMetaTagIdsMap,
				productionLayoutSEOEntryCustomMetaTagIdsMap);

			preparedStatement2.executeBatch();
		}

		_addCTEntries(
			CTConstants.CT_CHANGE_TYPE_ADDITION,
			addedLayoutSEOEntryCustomMetaTagIdsMap);
		_addCTEntries(
			CTConstants.CT_CHANGE_TYPE_DELETION,
			deletedLayoutSEOEntryCustomMetaTagIdsMap);

		_deleteDDMStorages(ddmStorageIdsMap);
		_deleteDDMStructures();
	}

	@Override
	protected UpgradeStep[] getPostUpgradeSteps() {
		return new UpgradeStep[] {
			UpgradeProcessFactory.dropColumns("LayoutSEOEntry", "DDMStorageId")
		};
	}

	@Override
	protected UpgradeStep[] getPreUpgradeSteps() {
		return new UpgradeStep[] {LayoutSEOEntryCustomMetaTagTable.create()};
	}

	private void _addCTEntries(
			int changeType,
			Map<Long, Set<Long>> layoutSEOEntryCustomMetaTagIdsMap)
		throws Exception {

		long classNameId = _classNameLocalService.getClassNameId(
			LayoutSEOEntryCustomMetaTag.class);

		for (Map.Entry<Long, Set<Long>> entry :
				layoutSEOEntryCustomMetaTagIdsMap.entrySet()) {

			CTCollection ctCollection =
				_ctCollectionLocalService.getCTCollection(entry.getKey());

			for (long layoutSEOEntryCustomMetaTagId : entry.getValue()) {
				CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
					ctCollection.getCtCollectionId(), classNameId,
					layoutSEOEntryCustomMetaTagId);

				if (ctEntry != null) {
					continue;
				}

				LayoutSEOEntryCustomMetaTag layoutSEOEntryCustomMetaTag =
					new LayoutSEOEntryCustomMetaTagImpl();

				layoutSEOEntryCustomMetaTag.setLayoutSEOEntryCustomMetaTagId(
					layoutSEOEntryCustomMetaTagId);

				_ctEntryLocalService.addCTEntry(
					null, ctCollection.getCtCollectionId(), classNameId,
					layoutSEOEntryCustomMetaTag, ctCollection.getUserId(),
					changeType);
			}
		}
	}

	private void _addDeletionsForDeletedLayoutSEOEntries(
			Map<Long, Set<Long>> deletedLayoutSEOEntryCustomMetaTagIdsMap,
			Map<Long, List<Long>> productionLayoutSEOEntryCustomMetaTagIdsMap)
		throws Exception {

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				"select ctCollectionId, modelClassPK from CTEntry where " +
					"modelClassNameId = ? and changeType = ?")) {

			preparedStatement.setLong(
				1, _classNameLocalService.getClassNameId(LayoutSEOEntry.class));
			preparedStatement.setInt(2, CTConstants.CT_CHANGE_TYPE_DELETION);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					long ctCollectionId = resultSet.getLong("ctCollectionId");

					List<Long> layoutSEOEntryCustomMetaTagIds =
						productionLayoutSEOEntryCustomMetaTagIdsMap.get(
							resultSet.getLong("modelClassPK"));

					if ((layoutSEOEntryCustomMetaTagIds == null) ||
						(_getWritableCTCollectionId(ctCollectionId) !=
							ctCollectionId)) {

						continue;
					}

					Set<Long> deletedLayoutSEOEntryCustomMetaTagIds =
						deletedLayoutSEOEntryCustomMetaTagIdsMap.
							computeIfAbsent(
								ctCollectionId, key -> new HashSet<>());

					deletedLayoutSEOEntryCustomMetaTagIds.addAll(
						layoutSEOEntryCustomMetaTagIds);
				}
			}
		}
	}

	private List<Long> _addLayoutSEOEntryCustomMetaTags(
			long companyId, long ctCollectionId,
			List<Map.Entry<String, String>> customMetaTags, long groupId,
			long layoutSEOEntryId, PreparedStatement preparedStatement)
		throws Exception {

		List<Long> layoutSEOEntryCustomMetaTagIds = new ArrayList<>();

		for (Map.Entry<String, String> entry : customMetaTags) {
			long layoutSEOEntryCustomMetaTagId = increment();

			preparedStatement.setLong(1, 0);
			preparedStatement.setLong(2, ctCollectionId);
			preparedStatement.setLong(3, groupId);
			preparedStatement.setLong(4, companyId);
			preparedStatement.setLong(5, layoutSEOEntryCustomMetaTagId);
			preparedStatement.setLong(6, layoutSEOEntryId);
			preparedStatement.setString(7, entry.getKey());
			preparedStatement.setString(8, entry.getValue());

			preparedStatement.addBatch();

			layoutSEOEntryCustomMetaTagIds.add(layoutSEOEntryCustomMetaTagId);
		}

		return layoutSEOEntryCustomMetaTagIds;
	}

	private void _deleteDDMModels(
			Class<?> clazz, String primaryKeyColumnName, String whereSQL)
		throws Exception {

		runSQL(
			StringBundler.concat(
				"delete from CTEntry where modelClassNameId = ",
				_classNameLocalService.getClassNameId(clazz),
				" and modelClassPK in (select ", primaryKeyColumnName, " from ",
				clazz.getSimpleName(), " where ", whereSQL, ")"));

		runSQL(
			StringBundler.concat(
				"delete from ", clazz.getSimpleName(), " where ", whereSQL));
	}

	private void _deleteDDMStorages(Map<Long, Set<Long>> ddmStorageIdsMap)
		throws Exception {

		for (Map.Entry<Long, Set<Long>> entry : ddmStorageIdsMap.entrySet()) {
			try (SafeCloseable safeCloseable =
					CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
						entry.getKey())) {

				for (long ddmStorageId : entry.getValue()) {
					_ddmStorageEngineManager.deleteByClass(ddmStorageId);
				}
			}
		}
	}

	private void _deleteDDMStructures() throws Exception {
		_companyLocalService.forEachCompanyId(
			companyId -> {
				Group companyGroup = _groupLocalService.getCompanyGroup(
					companyId);

				DDMStructure ddmStructure =
					_ddmStructureLocalService.fetchStructure(
						companyGroup.getGroupId(),
						_classNameLocalService.getClassNameId(
							LayoutSEOEntry.class.getName()),
						"custom-meta-tags");

				if (ddmStructure == null) {
					return;
				}

				String ddmStructureVersionIdsSQL =
					"select structureVersionId from DDMStructureVersion " +
						"where structureId = " + ddmStructure.getStructureId();

				_deleteDDMModels(
					DDMFieldAttribute.class, "fieldAttributeId",
					StringBundler.concat(
						"storageId in (select storageId from DDMField where ",
						"structureVersionId in (", ddmStructureVersionIdsSQL,
						"))"));
				_deleteDDMModels(
					DDMField.class, "fieldId",
					"structureVersionId in (" + ddmStructureVersionIdsSQL +
						")");

				_deleteDDMModels(
					DDMStorageLink.class, "storageLinkId",
					"structureId = " + ddmStructure.getStructureId());

				_ddmStructureLocalService.deleteStructure(ddmStructure);
			});
	}

	private void _deleteLayoutSEOEntryCustomMetaTags() throws Exception {
		String pendingLayoutSEOEntrySQL = StringBundler.concat(
			"exists (select 1 from LayoutSEOEntry inner join DDMStorageLink ",
			"on DDMStorageLink.classPK = LayoutSEOEntry.DDMStorageId where ",
			"LayoutSEOEntry.ctCollectionId = ",
			"LayoutSEOEntryCustomMetaTag.ctCollectionId and ",
			"LayoutSEOEntry.layoutSEOEntryId = ",
			"LayoutSEOEntryCustomMetaTag.layoutSEOEntryId)");

		runSQL(
			StringBundler.concat(
				"delete from CTEntry where modelClassNameId = ",
				_classNameLocalService.getClassNameId(
					LayoutSEOEntryCustomMetaTag.class),
				" and modelClassPK in (select layoutSEOEntryCustomMetaTagId ",
				"from LayoutSEOEntryCustomMetaTag where ",
				pendingLayoutSEOEntrySQL, ")"));

		runSQL(
			"delete from LayoutSEOEntryCustomMetaTag where " +
				pendingLayoutSEOEntrySQL);
	}

	private List<Map.Entry<String, String>> _getCustomMetaTags(
			long ctCollectionId, long ddmStorageId)
		throws Exception {

		List<Map.Entry<String, String>> customMetaTags = new ArrayList<>();

		DDMFormValues ddmFormValues = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollectionId)) {

			ddmFormValues = _ddmStorageEngineManager.getDDMFormValues(
				ddmStorageId);
		}

		for (DDMFormFieldValue nameDDMFormFieldValue :
				ddmFormValues.getDDMFormFieldValues()) {

			if (_isLegacyDDMFormFieldValue(nameDDMFormFieldValue)) {
				List<DDMFormFieldValue> nestedDDMFormFieldValues =
					nameDDMFormFieldValue.getNestedDDMFormFieldValues();

				nameDDMFormFieldValue = nestedDDMFormFieldValues.get(0);
			}

			Value nameValue = nameDDMFormFieldValue.getValue();

			List<DDMFormFieldValue> nestedDDMFormFieldValues =
				nameDDMFormFieldValue.getNestedDDMFormFieldValues();

			DDMFormFieldValue valueDDMFormFieldValue =
				nestedDDMFormFieldValues.get(0);

			Value valueValue = valueDDMFormFieldValue.getValue();

			Map<String, String> localizedMap = new HashMap<>();

			Map<Locale, String> contentMap = valueValue.getValues();

			contentMap.forEach(
				(locale, value) -> localizedMap.put(
					LocaleUtil.toLanguageId(locale), value));

			customMetaTags.add(
				new AbstractMap.SimpleImmutableEntry<>(
					nameValue.getString(nameValue.getDefaultLocale()),
					LocalizationUtil.getXml(
						localizedMap,
						LocaleUtil.toLanguageId(valueValue.getDefaultLocale()),
						"Label")));
		}

		return customMetaTags;
	}

	private Set<Long> _getPublicationLayoutSEOEntryIds() throws Exception {
		Set<Long> publicationLayoutSEOEntryIds = new HashSet<>();

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select layoutSEOEntryId from LayoutSEOEntry where ",
					"ctCollectionId > 0 union select modelClassPK from ",
					"CTEntry where modelClassNameId = ? and changeType = ?"))) {

			preparedStatement.setLong(
				1, _classNameLocalService.getClassNameId(LayoutSEOEntry.class));
			preparedStatement.setInt(2, CTConstants.CT_CHANGE_TYPE_DELETION);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					publicationLayoutSEOEntryIds.add(
						resultSet.getLong("layoutSEOEntryId"));
				}
			}
		}

		return publicationLayoutSEOEntryIds;
	}

	private long _getWritableCTCollectionId(long ctCollectionId) {
		if (ctCollectionId == CTConstants.CT_COLLECTION_ID_PRODUCTION) {
			return ctCollectionId;
		}

		CTCollection ctCollection = _ctCollectionLocalService.fetchCTCollection(
			ctCollectionId);

		if ((ctCollection == null) || ctCollection.isReadOnly()) {
			return CTConstants.CT_COLLECTION_ID_PRODUCTION;
		}

		return ctCollectionId;
	}

	private boolean _isLegacyDDMFormFieldValue(
		DDMFormFieldValue ddmFormFieldValue) {

		List<DDMFormFieldValue> nestedDDMFormFieldValues =
			ddmFormFieldValue.getNestedDDMFormFieldValues();

		DDMFormFieldValue childDDMFormFieldValue = nestedDDMFormFieldValues.get(
			0);

		return Objects.equals(childDDMFormFieldValue.getName(), "property");
	}

	private void _loadProductionLayoutSEOEntryCustomMetaTags(
			Map<Long, List<Map.Entry<String, String>>>
				productionCustomMetaTagsMap,
			Map<Long, List<Long>> productionLayoutSEOEntryCustomMetaTagIdsMap,
			Set<Long> publicationLayoutSEOEntryIds)
		throws Exception {

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select layoutSEOEntryCustomMetaTagId, layoutSEOEntryId, ",
					"property, content from LayoutSEOEntryCustomMetaTag where ",
					"ctCollectionId = ? order by ",
					"layoutSEOEntryCustomMetaTagId"))) {

			preparedStatement.setLong(
				1, CTConstants.CT_COLLECTION_ID_PRODUCTION);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					long layoutSEOEntryId = resultSet.getLong(
						"layoutSEOEntryId");

					if (!publicationLayoutSEOEntryIds.contains(
							layoutSEOEntryId)) {

						continue;
					}

					List<Map.Entry<String, String>> customMetaTags =
						productionCustomMetaTagsMap.computeIfAbsent(
							layoutSEOEntryId, key -> new ArrayList<>());

					customMetaTags.add(
						new AbstractMap.SimpleImmutableEntry<>(
							resultSet.getString("property"),
							resultSet.getString("content")));

					List<Long> layoutSEOEntryCustomMetaTagIds =
						productionLayoutSEOEntryCustomMetaTagIdsMap.
							computeIfAbsent(
								layoutSEOEntryId, key -> new ArrayList<>());

					layoutSEOEntryCustomMetaTagIds.add(
						resultSet.getLong("layoutSEOEntryCustomMetaTagId"));
				}
			}
		}
	}

	private final ClassNameLocalService _classNameLocalService;
	private final CompanyLocalService _companyLocalService;
	private final CTCollectionLocalService _ctCollectionLocalService;
	private final CTEntryLocalService _ctEntryLocalService;
	private final DDMStorageEngineManager _ddmStorageEngineManager;
	private final DDMStructureLocalService _ddmStructureLocalService;
	private final GroupLocalService _groupLocalService;

}