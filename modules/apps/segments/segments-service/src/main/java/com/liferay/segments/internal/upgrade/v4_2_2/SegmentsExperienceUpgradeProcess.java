/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.internal.upgrade.v4_2_2;

import com.liferay.change.tracking.constants.CTConstants;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.model.CTEntry;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTEntryLocalService;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRel;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.uuid.PortalUUIDUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.segments.constants.SegmentsExperienceConstants;
import com.liferay.segments.model.SegmentsExperience;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * @author Georgel Pop
 */
public class SegmentsExperienceUpgradeProcess extends UpgradeProcess {

	public SegmentsExperienceUpgradeProcess(
		CTCollectionLocalService ctCollectionLocalService,
		CTEntryLocalService ctEntryLocalService,
		ResourceLocalService resourceLocalService) {

		_ctCollectionLocalService = ctCollectionLocalService;
		_ctEntryLocalService = ctEntryLocalService;
		_resourceLocalService = resourceLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		String fragmentEntryLinkColumnName = "plid";

		if (!hasColumn("FragmentEntryLink", "plid")) {
			fragmentEntryLinkColumnName = "classPK";
		}

		boolean hasFragmentEntryLinkCTCollectionId = hasColumn(
			"FragmentEntryLink", "ctCollectionId");
		boolean hasFragmentEntryLinkSegmentsExperienceId = hasColumn(
			"FragmentEntryLink", "segmentsExperienceId");
		boolean hasLayoutPageTemplateStructureRelCTCollectionId = hasColumn(
			"LayoutPageTemplateStructureRel", "ctCollectionId");

		_deleteDuplicateSegmentsExperiences(
			fragmentEntryLinkColumnName,
			hasFragmentEntryLinkSegmentsExperienceId);

		_addDraftLayoutSegmentsExperiences();

		if (hasLayoutPageTemplateStructureRelCTCollectionId) {
			_mergeDuplicateLayoutPageTemplateStructureRels();
		}

		String layoutPageTemplateStructureColumnName = "plid";

		if (!hasColumn("LayoutPageTemplateStructure", "plid")) {
			layoutPageTemplateStructureColumnName = "classPK";
		}

		_deleteDraftSegmentsExperiencesWithoutCTEntry(
			fragmentEntryLinkColumnName, hasFragmentEntryLinkCTCollectionId,
			hasFragmentEntryLinkSegmentsExperienceId,
			hasLayoutPageTemplateStructureRelCTCollectionId,
			layoutPageTemplateStructureColumnName);

		_addCTEntries();

		_updateSegmentsExperiences(
			fragmentEntryLinkColumnName, hasFragmentEntryLinkCTCollectionId,
			hasFragmentEntryLinkSegmentsExperienceId,
			hasLayoutPageTemplateStructureRelCTCollectionId,
			layoutPageTemplateStructureColumnName);

		_updateDraftSegmentsExperiences();

		_addMissingDraftLayoutSegmentsExperiences(
			fragmentEntryLinkColumnName, hasFragmentEntryLinkCTCollectionId,
			hasFragmentEntryLinkSegmentsExperienceId,
			hasLayoutPageTemplateStructureRelCTCollectionId,
			layoutPageTemplateStructureColumnName);

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				_getSelectSegmentsExperienceSQL(
					fragmentEntryLinkColumnName,
					hasFragmentEntryLinkSegmentsExperienceId,
					layoutPageTemplateStructureColumnName));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					_getUpdateFragmentEntryLinkSQL(
						fragmentEntryLinkColumnName,
						hasFragmentEntryLinkCTCollectionId, false));
			PreparedStatement preparedStatement3 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					_getUpdateFragmentEntryLinkSQL(
						fragmentEntryLinkColumnName,
						hasFragmentEntryLinkCTCollectionId, true));
			PreparedStatement preparedStatement4 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					_getUpdateLayoutPageTemplateStructureRelSQL(
						layoutPageTemplateStructureColumnName,
						hasLayoutPageTemplateStructureRelCTCollectionId,
						false));
			PreparedStatement preparedStatement5 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					_getUpdateLayoutPageTemplateStructureRelSQL(
						layoutPageTemplateStructureColumnName,
						hasLayoutPageTemplateStructureRelCTCollectionId,
						true))) {

			preparedStatement1.setLong(
				1, PortalUtil.getClassNameId(Layout.class));

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				while (resultSet.next()) {
					long ctCollectionId = resultSet.getLong("ctCollectionId");
					long groupId = resultSet.getLong("groupId");
					long oldSegmentsExperienceId = resultSet.getLong(
						"oldSegmentsExperienceId");
					long newSegmentsExperienceId = resultSet.getLong(
						"newSegmentsExperienceId");
					long plid = resultSet.getLong("plid");

					if (hasFragmentEntryLinkSegmentsExperienceId &&
						(hasFragmentEntryLinkCTCollectionId ||
						 (ctCollectionId != 0))) {

						PreparedStatement preparedStatement =
							preparedStatement2;

						if (ctCollectionId == 0) {
							preparedStatement = preparedStatement3;
						}

						int index = 1;

						preparedStatement.setLong(
							index++, newSegmentsExperienceId);
						preparedStatement.setLong(index++, groupId);

						if (hasFragmentEntryLinkCTCollectionId &&
							(ctCollectionId != 0)) {

							preparedStatement.setLong(index++, ctCollectionId);
						}

						preparedStatement.setLong(
							index++, oldSegmentsExperienceId);
						preparedStatement.setLong(index, plid);

						preparedStatement.addBatch();
					}

					if (!hasLayoutPageTemplateStructureRelCTCollectionId &&
						(ctCollectionId == 0)) {

						continue;
					}

					PreparedStatement preparedStatement = preparedStatement4;

					if (ctCollectionId == 0) {
						preparedStatement = preparedStatement5;
					}

					int index = 1;

					preparedStatement.setLong(index++, newSegmentsExperienceId);

					if (hasLayoutPageTemplateStructureRelCTCollectionId &&
						(ctCollectionId != 0)) {

						preparedStatement.setLong(index++, ctCollectionId);
					}

					preparedStatement.setLong(index++, oldSegmentsExperienceId);
					preparedStatement.setLong(index++, groupId);
					preparedStatement.setLong(index, plid);

					preparedStatement.addBatch();
				}
			}

			preparedStatement2.executeBatch();

			preparedStatement3.executeBatch();

			preparedStatement4.executeBatch();

			preparedStatement5.executeBatch();
		}

		_updateCTCollectionSegmentsExperiences(
			fragmentEntryLinkColumnName,
			hasFragmentEntryLinkSegmentsExperienceId,
			hasLayoutPageTemplateStructureRelCTCollectionId);

		_addSegmentsExperienceResources();

		_addSegmentsExperienceDeletionCTEntries(
			fragmentEntryLinkColumnName, hasFragmentEntryLinkCTCollectionId,
			hasFragmentEntryLinkSegmentsExperienceId,
			hasLayoutPageTemplateStructureRelCTCollectionId);
	}

	private void _addCTEntries() throws Exception {
		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select SegmentsExperience.mvccVersion, ",
					"SegmentsExperience.ctCollectionId, CTCollection.status, ",
					"SegmentsExperience.segmentsExperienceId, ",
					"SegmentsExperience.companyId, SegmentsExperience.userId, ",
					"productionSegmentsExperience.mvccVersion as ",
					"productionMvccVersion, productionSegmentsExperience.",
					"segmentsExperienceId as productionSegmentsExperienceId ",
					"from SegmentsExperience inner join CTCollection on ",
					"CTCollection.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId left join ",
					"SegmentsExperience productionSegmentsExperience on ",
					"productionSegmentsExperience.ctCollectionId = 0 and ",
					"productionSegmentsExperience.segmentsExperienceId = ",
					"SegmentsExperience.segmentsExperienceId where ",
					"(CTCollection.status in (?, ?, ?, ?, ?) or ",
					"(CTCollection.status = ? and exists (select 1 from ",
					"SegmentsExperience publishedSegmentsExperience inner ",
					"join Layout draftLayout on draftLayout.classPK = ",
					"publishedSegmentsExperience.plid inner join CTEntry on ",
					"CTEntry.ctCollectionId = ",
					"publishedSegmentsExperience.ctCollectionId and ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"publishedSegmentsExperience.segmentsExperienceId where ",
					"publishedSegmentsExperience.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"publishedSegmentsExperience.groupId = ",
					"SegmentsExperience.groupId and ",
					"publishedSegmentsExperience.segmentsExperienceKey = ",
					"SegmentsExperience.segmentsExperienceKey and ",
					"draftLayout.plid = SegmentsExperience.plid and ",
					"CTEntry.changeType = ?))) and exists (select 1 from ",
					"Layout where (Layout.ctCollectionId = 0 or ",
					"Layout.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId) and Layout.plid = ",
					"SegmentsExperience.plid and Layout.classNameId = ?) and ",
					"not exists (select 1 from CTEntry where ",
					"CTEntry.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"SegmentsExperience.segmentsExperienceId)"))) {

			_setCTCollectionStatuses(preparedStatement);

			preparedStatement.setInt(6, WorkflowConstants.STATUS_APPROVED);

			long segmentsExperienceClassNameId = PortalUtil.getClassNameId(
				SegmentsExperience.class);

			preparedStatement.setLong(7, segmentsExperienceClassNameId);

			preparedStatement.setInt(8, CTConstants.CT_CHANGE_TYPE_DELETION);
			preparedStatement.setLong(
				9, PortalUtil.getClassNameId(Layout.class));
			preparedStatement.setLong(10, segmentsExperienceClassNameId);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					int changeType = CTConstants.CT_CHANGE_TYPE_ADDITION;
					long modelMvccVersion = resultSet.getLong("mvccVersion");

					long productionSegmentsExperienceId = resultSet.getLong(
						"productionSegmentsExperienceId");

					if (resultSet.getInt("status") ==
							WorkflowConstants.STATUS_APPROVED) {

						changeType = CTConstants.CT_CHANGE_TYPE_DELETION;
						modelMvccVersion = 0;
					}
					else if (productionSegmentsExperienceId > 0) {
						changeType = CTConstants.CT_CHANGE_TYPE_MODIFICATION;
						modelMvccVersion = resultSet.getLong(
							"productionMvccVersion");
					}

					_ctEntryLocalService.addCTEntry(
						_createCTEntry(
							changeType, resultSet.getLong("companyId"),
							resultSet.getLong("ctCollectionId"),
							segmentsExperienceClassNameId,
							resultSet.getLong("segmentsExperienceId"),
							modelMvccVersion, resultSet.getLong("userId")));
				}
			}
		}
	}

	private void _addDeletionCTEntries(
			long companyId, long ctCollectionId, String modelClassName,
			String primaryKeyColumnName, String sql, String tableName,
			long userId, long... parameters)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				sql);
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					StringBundler.concat(
						"delete from ", tableName,
						" where ctCollectionId = ? and ", primaryKeyColumnName,
						" = ?"))) {

			for (int i = 0; i < parameters.length; i++) {
				preparedStatement1.setLong(i + 1, parameters[i]);
			}

			List<CTEntry> ctEntries = new ArrayList<>();
			Set<Long> ctEntryIds = new HashSet<>();

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				long modelClassNameId = PortalUtil.getClassNameId(
					modelClassName);

				while (resultSet.next()) {
					long modelClassPK = resultSet.getLong(primaryKeyColumnName);

					CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
						ctCollectionId, modelClassNameId, modelClassPK);

					if (ctEntry != null) {
						if (ctEntry.getChangeType() ==
								CTConstants.CT_CHANGE_TYPE_DELETION) {

							continue;
						}

						preparedStatement2.setLong(1, ctCollectionId);
						preparedStatement2.setLong(2, modelClassPK);

						preparedStatement2.addBatch();

						if (ctEntry.getChangeType() ==
								CTConstants.CT_CHANGE_TYPE_ADDITION) {

							ctEntries.add(ctEntry);
						}
						else {
							ctEntryIds.add(ctEntry.getCtEntryId());
						}

						continue;
					}

					_ctEntryLocalService.addCTEntry(
						_createCTEntry(
							CTConstants.CT_CHANGE_TYPE_DELETION, companyId,
							ctCollectionId, modelClassNameId, modelClassPK,
							resultSet.getLong("mvccVersion"), userId));
				}
			}

			preparedStatement2.executeBatch();

			for (CTEntry ctEntry : ctEntries) {
				_ctEntryLocalService.deleteCTEntry(ctEntry, true);
			}

			for (long ctEntryId : ctEntryIds) {
				_ctEntryLocalService.updateChangeType(
					ctEntryId, CTConstants.CT_CHANGE_TYPE_DELETION);
			}
		}
	}

	private void _addDraftLayoutSegmentsExperiences() throws Exception {
		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select SegmentsExperience.mvccVersion, ",
					"SegmentsExperience.ctCollectionId, ",
					"productionSegmentsExperience.uuid_, ",
					"productionSegmentsExperience.externalReferenceCode, ",
					"productionSegmentsExperience.segmentsExperienceId, ",
					"SegmentsExperience.groupId, ",
					"SegmentsExperience.companyId, SegmentsExperience.userId, ",
					"SegmentsExperience.userName, ",
					"SegmentsExperience.createDate, ",
					"SegmentsExperience.modifiedDate, ",
					"SegmentsExperience.segmentsEntryERC, ",
					"SegmentsExperience.segmentsEntryScopeERC, ",
					"SegmentsExperience.segmentsExperienceKey, ",
					"productionSegmentsExperience.plid, ",
					"SegmentsExperience.name, SegmentsExperience.priority, ",
					"SegmentsExperience.active_, ",
					"SegmentsExperience.typeSettings, ",
					"SegmentsExperience.lastPublishDate from ",
					"SegmentsExperience inner join CTCollection on ",
					"CTCollection.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId inner join ",
					"SegmentsExperience productionSegmentsExperience on ",
					"productionSegmentsExperience.ctCollectionId = 0 and ",
					"productionSegmentsExperience.groupId = ",
					"SegmentsExperience.groupId and ",
					"productionSegmentsExperience.segmentsExperienceKey = ",
					"SegmentsExperience.segmentsExperienceKey where ",
					"CTCollection.status in (?, ?, ?, ?, ?) and ",
					"productionSegmentsExperience.plid in (select Layout.plid ",
					"from Layout where Layout.classNameId = ? and ",
					"Layout.classPK = SegmentsExperience.plid) and exists ",
					"(select 1 from CTEntry where CTEntry.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"SegmentsExperience.segmentsExperienceId) and not exists ",
					"(select 1 from SegmentsExperience ",
					"ctCollectionSegmentsExperience where ",
					"ctCollectionSegmentsExperience.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"ctCollectionSegmentsExperience.groupId = ",
					"SegmentsExperience.groupId and ",
					"ctCollectionSegmentsExperience.segmentsExperienceKey = ",
					"SegmentsExperience.segmentsExperienceKey and ",
					"ctCollectionSegmentsExperience.plid = ",
					"productionSegmentsExperience.plid) and not exists ",
					"(select 1 from CTEntry where CTEntry.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"productionSegmentsExperience.segmentsExperienceId)"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection, _getInsertSegmentsExperienceSQL());
			PreparedStatement preparedStatement3 = connection.prepareStatement(
				"select priority from SegmentsExperience where " +
					"ctCollectionId = ? and groupId = ? and plid = ?")) {

			_setCTCollectionStatuses(preparedStatement1);

			preparedStatement1.setLong(
				6, PortalUtil.getClassNameId(Layout.class));

			long segmentsExperienceClassNameId = PortalUtil.getClassNameId(
				SegmentsExperience.class);

			preparedStatement1.setLong(7, segmentsExperienceClassNameId);
			preparedStatement1.setLong(8, segmentsExperienceClassNameId);

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				Map<String, Set<Integer>> prioritiesMap = new HashMap<>();

				while (resultSet.next()) {
					long ctCollectionId = resultSet.getLong("ctCollectionId");
					long groupId = resultSet.getLong("groupId");
					long plid = resultSet.getLong("plid");

					String key = StringBundler.concat(
						ctCollectionId, StringPool.POUND, plid);

					Set<Integer> priorities = prioritiesMap.get(key);

					if (priorities == null) {
						priorities = _getPriorities(
							ctCollectionId, groupId, plid, preparedStatement3);

						prioritiesMap.put(key, priorities);
					}

					int priority = _getPriority(
						ctCollectionId, groupId, plid, preparedStatement3,
						priorities, resultSet.getInt("priority"),
						resultSet.getLong("segmentsExperienceId"));

					preparedStatement2.setLong(
						1, resultSet.getLong("mvccVersion"));
					preparedStatement2.setLong(2, ctCollectionId);
					preparedStatement2.setString(
						3, resultSet.getString("uuid_"));
					preparedStatement2.setString(
						4, resultSet.getString("externalReferenceCode"));
					preparedStatement2.setLong(
						5, resultSet.getLong("segmentsExperienceId"));
					preparedStatement2.setLong(6, groupId);
					preparedStatement2.setLong(
						7, resultSet.getLong("companyId"));
					preparedStatement2.setLong(8, resultSet.getLong("userId"));
					preparedStatement2.setString(
						9, resultSet.getString("userName"));
					preparedStatement2.setTimestamp(
						10, resultSet.getTimestamp("createDate"));
					preparedStatement2.setTimestamp(
						11, resultSet.getTimestamp("modifiedDate"));
					preparedStatement2.setString(
						12, resultSet.getString("segmentsEntryERC"));
					preparedStatement2.setString(
						13, resultSet.getString("segmentsEntryScopeERC"));
					preparedStatement2.setString(
						14, resultSet.getString("segmentsExperienceKey"));
					preparedStatement2.setLong(15, plid);
					preparedStatement2.setString(
						16, resultSet.getString("name"));
					preparedStatement2.setInt(17, priority);
					preparedStatement2.setBoolean(
						18, resultSet.getBoolean("active_"));
					preparedStatement2.setString(
						19, resultSet.getString("typeSettings"));
					preparedStatement2.setTimestamp(
						20, resultSet.getTimestamp("lastPublishDate"));

					preparedStatement2.addBatch();
				}
			}

			preparedStatement2.executeBatch();
		}
	}

	private void _addMissingDraftLayoutSegmentsExperiences(
			String fragmentEntryLinkColumnName,
			boolean hasFragmentEntryLinkCTCollectionId,
			boolean hasFragmentEntryLinkSegmentsExperienceId,
			boolean hasLayoutPageTemplateStructureRelCTCollectionId,
			String layoutPageTemplateStructureColumnName)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				_getSelectMissingDraftLayoutSegmentsExperienceSQL(
					fragmentEntryLinkColumnName,
					hasFragmentEntryLinkSegmentsExperienceId,
					layoutPageTemplateStructureColumnName));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection, _getInsertSegmentsExperienceSQL());
			PreparedStatement preparedStatement3 = connection.prepareStatement(
				"select priority from SegmentsExperience where " +
					"ctCollectionId = ? and groupId = ? and plid = ?");
			PreparedStatement preparedStatement4 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					_getUpdateFragmentEntryLinkSQL(
						fragmentEntryLinkColumnName,
						hasFragmentEntryLinkCTCollectionId, false));
			PreparedStatement preparedStatement5 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					_getUpdateLayoutPageTemplateStructureRelSQL(
						layoutPageTemplateStructureColumnName,
						hasLayoutPageTemplateStructureRelCTCollectionId,
						false))) {

			preparedStatement1.setLong(
				1, PortalUtil.getClassNameId(Layout.class));
			preparedStatement1.setInt(2, WorkflowConstants.STATUS_APPROVED);

			long segmentsExperienceClassNameId = PortalUtil.getClassNameId(
				SegmentsExperience.class);

			preparedStatement1.setLong(3, segmentsExperienceClassNameId);

			preparedStatement1.setInt(4, CTConstants.CT_CHANGE_TYPE_DELETION);

			List<CTEntry> ctEntries = new ArrayList<>();

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				Map<String, Set<Integer>> prioritiesMap = new HashMap<>();

				while (resultSet.next()) {
					long ctCollectionId = resultSet.getLong("ctCollectionId");
					long plid = resultSet.getLong("plid");

					preparedStatement2.setLong(1, 0);
					preparedStatement2.setLong(2, ctCollectionId);

					String uuid = PortalUUIDUtil.generate();

					preparedStatement2.setString(3, uuid);

					String segmentsExperienceKey = resultSet.getString(
						"segmentsExperienceKey");

					String externalReferenceCode = uuid;

					if (Objects.equals(
							segmentsExperienceKey,
							SegmentsExperienceConstants.KEY_DEFAULT)) {

						externalReferenceCode =
							resultSet.getString("externalReferenceCode") +
								LayoutConstants.
									EXTERNAL_REFERENCE_CODE_SUFFIX_DEFAULT;
					}

					preparedStatement2.setString(4, externalReferenceCode);

					long segmentsExperienceId = increment();

					preparedStatement2.setLong(5, segmentsExperienceId);

					long groupId = resultSet.getLong("groupId");

					preparedStatement2.setLong(6, groupId);

					long companyId = resultSet.getLong("companyId");

					preparedStatement2.setLong(7, companyId);

					long userId = resultSet.getLong("userId");

					preparedStatement2.setLong(8, userId);

					preparedStatement2.setString(
						9, resultSet.getString("userName"));
					preparedStatement2.setTimestamp(
						10, resultSet.getTimestamp("createDate"));
					preparedStatement2.setTimestamp(
						11, resultSet.getTimestamp("modifiedDate"));
					preparedStatement2.setString(
						12, resultSet.getString("segmentsEntryERC"));
					preparedStatement2.setString(
						13, resultSet.getString("segmentsEntryScopeERC"));
					preparedStatement2.setString(14, segmentsExperienceKey);
					preparedStatement2.setLong(15, plid);
					preparedStatement2.setString(
						16, resultSet.getString("name"));

					String key = StringBundler.concat(
						ctCollectionId, StringPool.POUND, plid);

					Set<Integer> priorities = prioritiesMap.get(key);

					if (priorities == null) {
						priorities = _getPriorities(
							ctCollectionId, groupId, plid, preparedStatement3);

						priorities.addAll(
							_getPriorities(
								0, groupId, plid, preparedStatement3));

						prioritiesMap.put(key, priorities);
					}

					preparedStatement2.setInt(
						17,
						_getPriority(
							ctCollectionId, groupId, plid, preparedStatement3,
							priorities, resultSet.getInt("priority"),
							segmentsExperienceId));

					preparedStatement2.setBoolean(
						18, resultSet.getBoolean("active_"));
					preparedStatement2.setString(
						19, resultSet.getString("typeSettings"));
					preparedStatement2.setTimestamp(
						20, resultSet.getTimestamp("lastPublishDate"));

					preparedStatement2.addBatch();

					long oldSegmentsExperienceId = resultSet.getLong(
						"segmentsExperienceId");
					int status = resultSet.getInt("status");

					if (hasFragmentEntryLinkSegmentsExperienceId &&
						((ctCollectionId == 0) ||
						 (status == WorkflowConstants.STATUS_APPROVED))) {

						int index = 1;

						preparedStatement4.setLong(
							index++, segmentsExperienceId);
						preparedStatement4.setLong(index++, groupId);

						if (hasFragmentEntryLinkCTCollectionId) {
							preparedStatement4.setLong(
								index++,
								CTConstants.CT_COLLECTION_ID_PRODUCTION);
						}

						preparedStatement4.setLong(
							index++, oldSegmentsExperienceId);
						preparedStatement4.setLong(index, plid);

						preparedStatement4.addBatch();
					}

					if (ctCollectionId == 0) {
						int index = 1;

						preparedStatement5.setLong(
							index++, segmentsExperienceId);

						if (hasLayoutPageTemplateStructureRelCTCollectionId) {
							preparedStatement5.setLong(
								index++,
								CTConstants.CT_COLLECTION_ID_PRODUCTION);
						}

						preparedStatement5.setLong(
							index++, oldSegmentsExperienceId);
						preparedStatement5.setLong(index++, groupId);
						preparedStatement5.setLong(index, plid);

						preparedStatement5.addBatch();

						continue;
					}

					int changeType = CTConstants.CT_CHANGE_TYPE_ADDITION;

					if (status == WorkflowConstants.STATUS_APPROVED) {
						changeType = CTConstants.CT_CHANGE_TYPE_DELETION;

						_addResourcePermissions(
							companyId, ctCollectionId, segmentsExperienceId,
							oldSegmentsExperienceId, userId);
					}

					ctEntries.add(
						_createCTEntry(
							changeType, companyId, ctCollectionId,
							segmentsExperienceClassNameId, segmentsExperienceId,
							0, userId));
				}
			}

			preparedStatement2.executeBatch();

			preparedStatement4.executeBatch();

			preparedStatement5.executeBatch();

			for (CTEntry ctEntry : ctEntries) {
				_ctEntryLocalService.addCTEntry(ctEntry);
			}
		}
	}

	private void _addResourcePermissions(
			long companyId, long ctCollectionId, long newSegmentsExperienceId,
			long oldSegmentsExperienceId, long userId)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select roleId, ownerId, actionIds, viewActionId from ",
					"ResourcePermission where ctCollectionId = ? and ",
					"companyId = ? and name = ? and scope = ? and primKeyId = ",
					"?"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					StringBundler.concat(
						"insert into ResourcePermission (mvccVersion, ",
						"ctCollectionId, resourcePermissionId, companyId, ",
						"name, scope, primKey, primKeyId, roleId, ownerId, ",
						"actionIds, viewActionId) values (?, ?, ?, ?, ?, ?, ",
						"?, ?, ?, ?, ?, ?)"))) {

			preparedStatement1.setLong(1, ctCollectionId);
			preparedStatement1.setLong(2, companyId);
			preparedStatement1.setString(3, SegmentsExperience.class.getName());
			preparedStatement1.setInt(4, ResourceConstants.SCOPE_INDIVIDUAL);
			preparedStatement1.setLong(5, oldSegmentsExperienceId);

			List<CTEntry> ctEntries = new ArrayList<>();

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				long resourcePermissionClassNameId = PortalUtil.getClassNameId(
					ResourcePermission.class);

				while (resultSet.next()) {
					long resourcePermissionId = increment(
						ResourcePermission.class.getName());

					preparedStatement2.setLong(1, 0);
					preparedStatement2.setLong(2, ctCollectionId);
					preparedStatement2.setLong(3, resourcePermissionId);
					preparedStatement2.setLong(4, companyId);
					preparedStatement2.setString(
						5, SegmentsExperience.class.getName());
					preparedStatement2.setInt(
						6, ResourceConstants.SCOPE_INDIVIDUAL);
					preparedStatement2.setString(
						7, String.valueOf(newSegmentsExperienceId));
					preparedStatement2.setLong(8, newSegmentsExperienceId);
					preparedStatement2.setLong(9, resultSet.getLong("roleId"));
					preparedStatement2.setLong(
						10, resultSet.getLong("ownerId"));
					preparedStatement2.setLong(
						11, resultSet.getLong("actionIds"));
					preparedStatement2.setBoolean(
						12, resultSet.getBoolean("viewActionId"));

					preparedStatement2.addBatch();

					ctEntries.add(
						_createCTEntry(
							CTConstants.CT_CHANGE_TYPE_DELETION, companyId,
							ctCollectionId, resourcePermissionClassNameId,
							resourcePermissionId, 0, userId));
				}
			}

			preparedStatement2.executeBatch();

			for (CTEntry ctEntry : ctEntries) {
				_ctEntryLocalService.addCTEntry(ctEntry);
			}
		}
	}

	private void _addSegmentsExperienceDeletionCTEntries(
			String fragmentEntryLinkColumnName,
			boolean hasFragmentEntryLinkCTCollectionId,
			boolean hasFragmentEntryLinkSegmentsExperienceId,
			boolean hasLayoutPageTemplateStructureRelCTCollectionId)
		throws Exception {

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select CTEntry.ctCollectionId, ",
					"draftSegmentsExperience.segmentsExperienceId, ",
					"draftSegmentsExperience.groupId, ",
					"draftSegmentsExperience.companyId, CTEntry.userId, ",
					"draftSegmentsExperience.plid from CTEntry inner join ",
					"CTCollection on CTCollection.ctCollectionId = ",
					"CTEntry.ctCollectionId inner join SegmentsExperience ",
					"publishedSegmentsExperience on ",
					"publishedSegmentsExperience.ctCollectionId = 0 and ",
					"publishedSegmentsExperience.segmentsExperienceId = ",
					"CTEntry.modelClassPK inner join Layout on ",
					"Layout.ctCollectionId = 0 and Layout.classPK = ",
					"publishedSegmentsExperience.plid inner join ",
					"SegmentsExperience draftSegmentsExperience on ",
					"draftSegmentsExperience.ctCollectionId = 0 and ",
					"draftSegmentsExperience.groupId = ",
					"publishedSegmentsExperience.groupId and ",
					"draftSegmentsExperience.segmentsExperienceKey = ",
					"publishedSegmentsExperience.segmentsExperienceKey and ",
					"draftSegmentsExperience.plid = Layout.plid where ",
					"CTCollection.status in (?, ?, ?, ?, ?) and ",
					"Layout.classNameId = ? and CTEntry.modelClassNameId = ? ",
					"and CTEntry.changeType = ? and not exists (select 1 from ",
					"CTEntry draftCTEntry where draftCTEntry.ctCollectionId = ",
					"CTEntry.ctCollectionId and draftCTEntry.modelClassNameId ",
					"= ? and draftCTEntry.modelClassPK = ",
					"draftSegmentsExperience.segmentsExperienceId and ",
					"draftCTEntry.changeType = ?)"))) {

			_setCTCollectionStatuses(preparedStatement);

			preparedStatement.setLong(
				6, PortalUtil.getClassNameId(Layout.class));

			long segmentsExperienceClassNameId = PortalUtil.getClassNameId(
				SegmentsExperience.class);

			preparedStatement.setLong(7, segmentsExperienceClassNameId);

			preparedStatement.setInt(8, CTConstants.CT_CHANGE_TYPE_DELETION);
			preparedStatement.setLong(9, segmentsExperienceClassNameId);
			preparedStatement.setInt(10, CTConstants.CT_CHANGE_TYPE_DELETION);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					long companyId = resultSet.getLong("companyId");
					long ctCollectionId = resultSet.getLong("ctCollectionId");
					long groupId = resultSet.getLong("groupId");
					long segmentsExperienceId = resultSet.getLong(
						"segmentsExperienceId");
					long userId = resultSet.getLong("userId");

					if (hasFragmentEntryLinkCTCollectionId &&
						hasFragmentEntryLinkSegmentsExperienceId) {

						_addDeletionCTEntries(
							companyId, ctCollectionId,
							"com.liferay.fragment.model.FragmentEntryLink",
							"fragmentEntryLinkId",
							StringBundler.concat(
								"select mvccVersion, fragmentEntryLinkId from ",
								"FragmentEntryLink where ctCollectionId in ",
								"(0, ?) and groupId = ? and ",
								"segmentsExperienceId = ? and ",
								fragmentEntryLinkColumnName, " = ?"),
							"FragmentEntryLink", userId, ctCollectionId,
							groupId, segmentsExperienceId,
							resultSet.getLong("plid"));
					}

					if (hasLayoutPageTemplateStructureRelCTCollectionId) {
						_addDeletionCTEntries(
							companyId, ctCollectionId,
							LayoutPageTemplateStructureRel.class.getName(),
							"lPageTemplateStructureRelId",
							StringBundler.concat(
								"select mvccVersion, ",
								"lPageTemplateStructureRelId from ",
								"LayoutPageTemplateStructureRel where ",
								"ctCollectionId in (0, ?) and groupId = ? and ",
								"segmentsExperienceId = ?"),
							"LayoutPageTemplateStructureRel", userId,
							ctCollectionId, groupId, segmentsExperienceId);
					}

					_addDeletionCTEntries(
						companyId, ctCollectionId,
						ResourcePermission.class.getName(),
						"resourcePermissionId",
						StringBundler.concat(
							"select mvccVersion, resourcePermissionId from ",
							"ResourcePermission where ctCollectionId in (0, ",
							"?) and companyId = ? and name = '",
							SegmentsExperience.class.getName(),
							"' and scope = ",
							ResourceConstants.SCOPE_INDIVIDUAL,
							" and primKeyId = ?"),
						"ResourcePermission", userId, ctCollectionId, companyId,
						segmentsExperienceId);

					_addDeletionCTEntries(
						companyId, ctCollectionId,
						SegmentsExperience.class.getName(),
						"segmentsExperienceId",
						StringBundler.concat(
							"select mvccVersion, segmentsExperienceId from ",
							"SegmentsExperience where ctCollectionId = 0 and ",
							"segmentsExperienceId = ?"),
						"SegmentsExperience", userId, segmentsExperienceId);
				}
			}
		}
	}

	private void _addSegmentsExperienceResources() throws Exception {
		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select SegmentsExperience.ctCollectionId, ",
					"SegmentsExperience.segmentsExperienceId, ",
					"SegmentsExperience.groupId, ",
					"SegmentsExperience.companyId, SegmentsExperience.userId ",
					"from SegmentsExperience left join CTCollection on ",
					"CTCollection.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId where ",
					"(SegmentsExperience.ctCollectionId = 0 or ",
					"CTCollection.status != ?) and exists (select 1 from ",
					"Layout where (Layout.ctCollectionId = 0 or ",
					"Layout.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId) and Layout.plid = ",
					"SegmentsExperience.plid and Layout.classNameId = ?) and ",
					"not exists (select 1 from ResourcePermission where ",
					"(ResourcePermission.ctCollectionId = 0 or ",
					"ResourcePermission.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId) and ",
					"ResourcePermission.companyId = ",
					"SegmentsExperience.companyId and ResourcePermission.name ",
					"= ? and ResourcePermission.scope = ? and ",
					"ResourcePermission.primKeyId = ",
					"SegmentsExperience.segmentsExperienceId)"))) {

			preparedStatement.setInt(1, WorkflowConstants.STATUS_APPROVED);
			preparedStatement.setLong(
				2, PortalUtil.getClassNameId(Layout.class));
			preparedStatement.setString(3, SegmentsExperience.class.getName());
			preparedStatement.setInt(4, ResourceConstants.SCOPE_INDIVIDUAL);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					long ctCollectionId = resultSet.getLong("ctCollectionId");

					if (ctCollectionId != 0) {
						CTCollection ctCollection =
							_ctCollectionLocalService.getCTCollection(
								ctCollectionId);

						if (ctCollection.isReadOnly()) {
							ctCollectionId = 0;
						}
					}

					try (SafeCloseable safeCloseable =
							CTCollectionThreadLocal.
								setCTCollectionIdWithSafeCloseable(
									ctCollectionId)) {

						_resourceLocalService.addResources(
							resultSet.getLong("companyId"),
							resultSet.getLong("groupId"),
							resultSet.getLong("userId"),
							SegmentsExperience.class.getName(),
							resultSet.getLong("segmentsExperienceId"), false,
							true, true);
					}
				}
			}
		}
	}

	private CTEntry _createCTEntry(
			int changeType, long companyId, long ctCollectionId,
			long modelClassNameId, long modelClassPK, long modelMvccVersion,
			long userId)
		throws Exception {

		CTEntry ctEntry = _ctEntryLocalService.createCTEntry(
			increment(CTEntry.class.getName()));

		ctEntry.setCompanyId(companyId);
		ctEntry.setUserId(userId);
		ctEntry.setCtCollectionId(ctCollectionId);
		ctEntry.setModelClassNameId(modelClassNameId);
		ctEntry.setModelClassPK(modelClassPK);
		ctEntry.setModelMvccVersion(modelMvccVersion);
		ctEntry.setChangeType(changeType);

		return ctEntry;
	}

	private void _deleteDraftSegmentsExperiencesWithoutCTEntry(
			String fragmentEntryLinkColumnName,
			boolean hasFragmentEntryLinkCTCollectionId,
			boolean hasFragmentEntryLinkSegmentsExperienceId,
			boolean hasLayoutPageTemplateStructureRelCTCollectionId,
			String layoutPageTemplateStructureColumnName)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select SegmentsExperience.ctCollectionId, ",
					"SegmentsExperience.segmentsExperienceId, ",
					"SegmentsExperience.groupId, SegmentsExperience.plid, ",
					"publishedSegmentsExperience.segmentsExperienceId as ",
					"publishedSegmentsExperienceId from SegmentsExperience ",
					"inner join CTCollection on CTCollection.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId inner join ",
					"SegmentsExperience publishedSegmentsExperience on ",
					"publishedSegmentsExperience.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"publishedSegmentsExperience.groupId = ",
					"SegmentsExperience.groupId and ",
					"publishedSegmentsExperience.segmentsExperienceKey = ",
					"SegmentsExperience.segmentsExperienceKey inner join ",
					"Layout draftLayout on draftLayout.classPK = ",
					"publishedSegmentsExperience.plid and draftLayout.plid = ",
					"SegmentsExperience.plid inner join CTEntry on ",
					"CTEntry.ctCollectionId = ",
					"publishedSegmentsExperience.ctCollectionId and ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"publishedSegmentsExperience.segmentsExperienceId and ",
					"CTEntry.changeType = ? where CTCollection.status = ? and ",
					"not exists (select 1 from CTEntry where ",
					"CTEntry.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"SegmentsExperience.segmentsExperienceId) and not exists ",
					"(select 1 from ResourcePermission where ",
					"ResourcePermission.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"ResourcePermission.companyId = ",
					"SegmentsExperience.companyId and ResourcePermission.name ",
					"= ? and ResourcePermission.scope = ? and ",
					"ResourcePermission.primKeyId = ",
					"SegmentsExperience.segmentsExperienceId)"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					_getUpdateFragmentEntryLinkSQL(
						fragmentEntryLinkColumnName,
						hasFragmentEntryLinkCTCollectionId, false));
			PreparedStatement preparedStatement3 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					_getUpdateLayoutPageTemplateStructureRelSQL(
						layoutPageTemplateStructureColumnName,
						hasLayoutPageTemplateStructureRelCTCollectionId,
						false));
			PreparedStatement preparedStatement4 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					"delete from SegmentsExperience where ctCollectionId = ? " +
						"and segmentsExperienceId = ?")) {

			long segmentsExperienceClassNameId = PortalUtil.getClassNameId(
				SegmentsExperience.class);

			preparedStatement1.setLong(1, segmentsExperienceClassNameId);

			preparedStatement1.setInt(2, CTConstants.CT_CHANGE_TYPE_DELETION);
			preparedStatement1.setInt(3, WorkflowConstants.STATUS_APPROVED);
			preparedStatement1.setLong(4, segmentsExperienceClassNameId);
			preparedStatement1.setString(5, SegmentsExperience.class.getName());
			preparedStatement1.setInt(6, ResourceConstants.SCOPE_INDIVIDUAL);

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				while (resultSet.next()) {
					long ctCollectionId = resultSet.getLong("ctCollectionId");
					long groupId = resultSet.getLong("groupId");
					long plid = resultSet.getLong("plid");
					long publishedSegmentsExperienceId = resultSet.getLong(
						"publishedSegmentsExperienceId");
					long segmentsExperienceId = resultSet.getLong(
						"segmentsExperienceId");

					if (hasFragmentEntryLinkSegmentsExperienceId) {
						int index = 1;

						preparedStatement2.setLong(
							index++, publishedSegmentsExperienceId);
						preparedStatement2.setLong(index++, groupId);

						if (hasFragmentEntryLinkCTCollectionId) {
							preparedStatement2.setLong(index++, ctCollectionId);
						}

						preparedStatement2.setLong(
							index++, segmentsExperienceId);
						preparedStatement2.setLong(index, plid);

						preparedStatement2.addBatch();
					}

					int index = 1;

					preparedStatement3.setLong(
						index++, publishedSegmentsExperienceId);

					if (hasLayoutPageTemplateStructureRelCTCollectionId) {
						preparedStatement3.setLong(index++, ctCollectionId);
					}

					preparedStatement3.setLong(index++, segmentsExperienceId);
					preparedStatement3.setLong(index++, groupId);
					preparedStatement3.setLong(index, plid);

					preparedStatement3.addBatch();

					preparedStatement4.setLong(1, ctCollectionId);
					preparedStatement4.setLong(2, segmentsExperienceId);

					preparedStatement4.addBatch();
				}

				preparedStatement2.executeBatch();

				preparedStatement3.executeBatch();

				preparedStatement4.executeBatch();
			}
		}
	}

	private void _deleteDuplicateSegmentsExperiences(
			String fragmentEntryLinkColumnName,
			boolean hasFragmentEntryLinkSegmentsExperienceId)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select oldSegmentsExperience.ctCollectionId, ",
					"oldSegmentsExperience.segmentsExperienceId as ",
					"oldSegmentsExperienceId, newSegmentsExperience.",
					"segmentsExperienceId as newSegmentsExperienceId, ",
					"oldSegmentsExperience.groupId, oldSegmentsExperience.",
					"plid from SegmentsExperience oldSegmentsExperience inner ",
					"join CTCollection on CTCollection.ctCollectionId = ",
					"oldSegmentsExperience.ctCollectionId inner join ",
					"SegmentsExperience newSegmentsExperience on ",
					"newSegmentsExperience.ctCollectionId = 0 and ",
					"newSegmentsExperience.segmentsExperienceId != ",
					"oldSegmentsExperience.segmentsExperienceId and ",
					"newSegmentsExperience.groupId = oldSegmentsExperience.",
					"groupId and newSegmentsExperience.segmentsExperienceKey ",
					"= oldSegmentsExperience.segmentsExperienceKey and ",
					"newSegmentsExperience.plid = oldSegmentsExperience.plid ",
					"where CTCollection.status in (?, ?, ?, ?, ?) and not ",
					"exists (select 1 from CTEntry where CTEntry.",
					"ctCollectionId = oldSegmentsExperience.ctCollectionId ",
					"and CTEntry.modelClassNameId = ? and CTEntry.",
					"modelClassPK = oldSegmentsExperience.",
					"segmentsExperienceId)"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					StringBundler.concat(
						"update FragmentEntryLink set segmentsExperienceId = ",
						"? where groupId = ? and ", fragmentEntryLinkColumnName,
						" = ? and segmentsExperienceId = ?"));
			PreparedStatement preparedStatement3 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					StringBundler.concat(
						"update LayoutPageTemplateStructureRel set ",
						"segmentsExperienceId = ? where segmentsExperienceId ",
						"= ?"))) {

			_setCTCollectionStatuses(preparedStatement1);

			preparedStatement1.setLong(
				6, PortalUtil.getClassNameId(SegmentsExperience.class));

			List<long[]> segmentsExperienceIdsList = new ArrayList<>();

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				while (resultSet.next()) {
					long oldSegmentsExperienceId = resultSet.getLong(
						"oldSegmentsExperienceId");
					long newSegmentsExperienceId = resultSet.getLong(
						"newSegmentsExperienceId");

					if (hasFragmentEntryLinkSegmentsExperienceId) {
						preparedStatement2.setLong(1, newSegmentsExperienceId);
						preparedStatement2.setLong(
							2, resultSet.getLong("groupId"));
						preparedStatement2.setLong(
							3, resultSet.getLong("plid"));
						preparedStatement2.setLong(4, oldSegmentsExperienceId);

						preparedStatement2.addBatch();
					}

					preparedStatement3.setLong(1, newSegmentsExperienceId);
					preparedStatement3.setLong(2, oldSegmentsExperienceId);

					preparedStatement3.addBatch();

					segmentsExperienceIdsList.add(
						new long[] {
							resultSet.getLong("ctCollectionId"),
							oldSegmentsExperienceId
						});
				}
			}

			preparedStatement2.executeBatch();

			preparedStatement3.executeBatch();

			try (PreparedStatement preparedStatement4 =
					AutoBatchPreparedStatementUtil.concurrentAutoBatch(
						connection,
						"delete from SegmentsExperience where ctCollectionId " +
							"= ? and segmentsExperienceId = ?")) {

				for (long[] segmentsExperienceIds : segmentsExperienceIdsList) {
					preparedStatement4.setLong(1, segmentsExperienceIds[0]);
					preparedStatement4.setLong(2, segmentsExperienceIds[1]);

					preparedStatement4.addBatch();
				}

				preparedStatement4.executeBatch();
			}
		}
	}

	private String _getInsertSegmentsExperienceSQL() {
		return StringBundler.concat(
			"insert into SegmentsExperience (mvccVersion, ctCollectionId, ",
			"uuid_, externalReferenceCode, segmentsExperienceId, groupId, ",
			"companyId, userId, userName, createDate, modifiedDate, ",
			"segmentsEntryERC, segmentsEntryScopeERC, segmentsExperienceKey, ",
			"plid, name, priority, active_, typeSettings, lastPublishDate) ",
			"values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ",
			"?)");
	}

	private Set<Integer> _getPriorities(
			long ctCollectionId, long groupId, long plid,
			PreparedStatement preparedStatement)
		throws Exception {

		Set<Integer> priorities = new HashSet<>();

		preparedStatement.setLong(1, ctCollectionId);
		preparedStatement.setLong(2, groupId);
		preparedStatement.setLong(3, plid);

		try (ResultSet resultSet = preparedStatement.executeQuery()) {
			while (resultSet.next()) {
				priorities.add(resultSet.getInt("priority"));
			}
		}

		return priorities;
	}

	private int _getPriority(
			long ctCollectionId, long groupId, long plid,
			PreparedStatement preparedStatement, Set<Integer> priorities,
			int priority, long segmentsExperienceId)
		throws Exception {

		if (priorities.contains(priority)) {
			Set<Integer> productionPriorities = _getPriorities(
				0, groupId, plid, preparedStatement);

			productionPriorities.addAll(priorities);

			int newPriority = Collections.min(productionPriorities) - 1;

			if (priority > 0) {
				newPriority = Collections.max(productionPriorities) + 1;
			}

			if (_log.isWarnEnabled()) {
				_log.warn(
					StringBundler.concat(
						"Priority of segments experience ",
						segmentsExperienceId, " for PLID ", plid,
						" in CT collection ", ctCollectionId, " changed from ",
						priority, " to ", newPriority));
			}

			priority = newPriority;
		}

		priorities.add(priority);

		return priority;
	}

	private String _getProductionSegmentsExperienceSQL(String tableName) {
		return StringBundler.concat(
			"ctCollectionId != 0 and not exists (select 1 from ",
			"SegmentsExperience where SegmentsExperience.ctCollectionId = ",
			tableName,
			".ctCollectionId and SegmentsExperience.segmentsExperienceId = ",
			tableName, ".segmentsExperienceId) and ");
	}

	private String _getSelectLayoutPageTemplateStructureRelSQL(
		boolean hasCTCollectionId) {

		StringBundler sb = new StringBundler(20);

		sb.append("select ");

		if (hasCTCollectionId) {
			sb.append("LayoutPageTemplateStructureRel.ctCollectionId, ");
		}

		sb.append("LayoutPageTemplateStructureRel.");
		sb.append("lPageTemplateStructureRelId, ");
		sb.append("LayoutPageTemplateStructureRel.data_, ");
		sb.append("newLayoutPageTemplateStructureRel.");
		sb.append("lPageTemplateStructureRelId as ");
		sb.append("newLPageTemplateStructureRelId from ");
		sb.append("LayoutPageTemplateStructureRel left join ");
		sb.append("LayoutPageTemplateStructureRel ");
		sb.append("newLayoutPageTemplateStructureRel on ");

		if (hasCTCollectionId) {
			sb.append("newLayoutPageTemplateStructureRel.ctCollectionId = ");
			sb.append("LayoutPageTemplateStructureRel.ctCollectionId and ");
		}

		sb.append("newLayoutPageTemplateStructureRel.");
		sb.append("layoutPageTemplateStructureId = ");
		sb.append("LayoutPageTemplateStructureRel.");
		sb.append("layoutPageTemplateStructureId and ");
		sb.append("newLayoutPageTemplateStructureRel.segmentsExperienceId = ");
		sb.append("? where LayoutPageTemplateStructureRel.");
		sb.append("segmentsExperienceId = ?");

		return sb.toString();
	}

	private String _getSelectMissingDraftLayoutSegmentsExperienceSQL(
		String fragmentEntryLinkColumnName,
		boolean hasFragmentEntryLinkSegmentsExperienceId,
		String layoutPageTemplateStructureColumnName) {

		StringBundler sb = new StringBundler(61);

		sb.append("select distinct SegmentsExperience.ctCollectionId, ");
		sb.append("CTCollection.status, ");
		sb.append("SegmentsExperience.segmentsExperienceId, ");
		sb.append("SegmentsExperience.groupId, SegmentsExperience.companyId, ");
		sb.append("SegmentsExperience.userId, SegmentsExperience.userName, ");
		sb.append("SegmentsExperience.createDate, ");
		sb.append("SegmentsExperience.modifiedDate, ");
		sb.append("SegmentsExperience.segmentsEntryERC, ");
		sb.append("SegmentsExperience.segmentsEntryScopeERC, ");
		sb.append("SegmentsExperience.segmentsExperienceKey, Layout.plid, ");
		sb.append("Layout.externalReferenceCode, SegmentsExperience.name, ");
		sb.append("SegmentsExperience.priority, SegmentsExperience.active_, ");
		sb.append("SegmentsExperience.typeSettings, ");
		sb.append("SegmentsExperience.lastPublishDate, case when ");
		sb.append("SegmentsExperience.ctCollectionId = 0 then 0 else 1 end ");
		sb.append("as ctCollectionOrder from SegmentsExperience inner join ");
		sb.append("Layout on (Layout.ctCollectionId = ");
		sb.append("SegmentsExperience.ctCollectionId or ");
		sb.append("(Layout.ctCollectionId = 0 and not exists (select 1 from ");
		sb.append("Layout ctLayout where ctLayout.ctCollectionId = ");
		sb.append("SegmentsExperience.ctCollectionId and ctLayout.plid = ");
		sb.append("Layout.plid))) and Layout.classNameId = ? and ");
		sb.append("Layout.classPK = SegmentsExperience.plid left join ");
		sb.append("CTCollection on CTCollection.ctCollectionId = ");
		sb.append("SegmentsExperience.ctCollectionId where ");
		sb.append("(SegmentsExperience.ctCollectionId = 0 or ");
		sb.append("CTCollection.status != ? or exists (select 1 from CTEntry ");
		sb.append("where CTEntry.ctCollectionId = ");
		sb.append("SegmentsExperience.ctCollectionId and ");
		sb.append("CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ");
		sb.append("SegmentsExperience.segmentsExperienceId and ");
		sb.append("CTEntry.changeType = ?)) and not exists (select 1 from ");
		sb.append("SegmentsExperience draftSegmentsExperience where ");
		sb.append("(draftSegmentsExperience.ctCollectionId = 0 or ");
		sb.append("draftSegmentsExperience.ctCollectionId = ");
		sb.append("SegmentsExperience.ctCollectionId) and ");
		sb.append("draftSegmentsExperience.groupId = ");
		sb.append("SegmentsExperience.groupId and ");
		sb.append("draftSegmentsExperience.segmentsExperienceKey = ");
		sb.append("SegmentsExperience.segmentsExperienceKey and ");
		sb.append("draftSegmentsExperience.plid = Layout.plid) and (");

		if (hasFragmentEntryLinkSegmentsExperienceId) {
			sb.append("exists (select 1 from FragmentEntryLink where ");
			sb.append("FragmentEntryLink.groupId = ");
			sb.append("SegmentsExperience.groupId and FragmentEntryLink.");
			sb.append(fragmentEntryLinkColumnName);
			sb.append(" = Layout.plid and ");
			sb.append("FragmentEntryLink.segmentsExperienceId = ");
			sb.append("SegmentsExperience.segmentsExperienceId) or ");
		}

		sb.append("exists (select 1 from LayoutPageTemplateStructureRel ");
		sb.append("inner join LayoutPageTemplateStructure on ");
		sb.append("LayoutPageTemplateStructure.layoutPageTemplateStructureId ");
		sb.append("= LayoutPageTemplateStructureRel.");
		sb.append("layoutPageTemplateStructureId where ");
		sb.append("LayoutPageTemplateStructure.groupId = ");
		sb.append("SegmentsExperience.groupId and ");
		sb.append("LayoutPageTemplateStructure.");
		sb.append(layoutPageTemplateStructureColumnName);
		sb.append(" = Layout.plid and ");
		sb.append("LayoutPageTemplateStructureRel.segmentsExperienceId = ");
		sb.append("SegmentsExperience.segmentsExperienceId)) order by ");
		sb.append("ctCollectionOrder, SegmentsExperience.ctCollectionId desc");

		return sb.toString();
	}

	private String _getSelectSegmentsExperiencePrioritySQL() {
		return "select segmentsExperienceId, priority from " +
			"SegmentsExperience where ctCollectionId = 0 and groupId = ? and " +
				"plid = ?";
	}

	private String _getSelectSegmentsExperienceSQL(
		String fragmentEntryLinkColumnName,
		boolean hasFragmentEntryLinkSegmentsExperienceId,
		String layoutPageTemplateStructureColumnName) {

		StringBundler sb = new StringBundler(47);

		sb.append("select oldSegmentsExperience.ctCollectionId, ");
		sb.append("oldSegmentsExperience.segmentsExperienceId as ");
		sb.append("oldSegmentsExperienceId, newSegmentsExperience.");
		sb.append("segmentsExperienceId as newSegmentsExperienceId, ");
		sb.append("newSegmentsExperience.groupId, newSegmentsExperience.plid ");
		sb.append("from SegmentsExperience newSegmentsExperience inner join ");
		sb.append("Layout on (Layout.ctCollectionId = 0 or Layout.");
		sb.append("ctCollectionId = newSegmentsExperience.ctCollectionId) ");
		sb.append("and Layout.plid = newSegmentsExperience.plid inner join ");
		sb.append("SegmentsExperience oldSegmentsExperience on ");
		sb.append("oldSegmentsExperience.groupId = newSegmentsExperience.");
		sb.append("groupId and oldSegmentsExperience.segmentsExperienceKey = ");
		sb.append("newSegmentsExperience.segmentsExperienceKey and ");
		sb.append("oldSegmentsExperience.plid = Layout.classPK and ");
		sb.append("(oldSegmentsExperience.ctCollectionId = ");
		sb.append("newSegmentsExperience.ctCollectionId or ");
		sb.append("(newSegmentsExperience.ctCollectionId = 0 and not exists ");
		sb.append("(select 1 from SegmentsExperience ");
		sb.append("ctCollectionSegmentsExperience where ");
		sb.append("ctCollectionSegmentsExperience.ctCollectionId = ");
		sb.append("oldSegmentsExperience.ctCollectionId and ");
		sb.append("ctCollectionSegmentsExperience.groupId = ");
		sb.append("newSegmentsExperience.groupId and ");
		sb.append("ctCollectionSegmentsExperience.segmentsExperienceKey = ");
		sb.append("newSegmentsExperience.segmentsExperienceKey and ");
		sb.append("ctCollectionSegmentsExperience.plid = ");
		sb.append("newSegmentsExperience.plid))) where Layout.classNameId = ");
		sb.append("? and (");

		if (hasFragmentEntryLinkSegmentsExperienceId) {
			sb.append("exists (select 1 from FragmentEntryLink where ");
			sb.append("FragmentEntryLink.groupId = newSegmentsExperience.");
			sb.append("groupId and FragmentEntryLink.");
			sb.append(fragmentEntryLinkColumnName);
			sb.append(" = newSegmentsExperience.plid and FragmentEntryLink.");
			sb.append("segmentsExperienceId = oldSegmentsExperience.");
			sb.append("segmentsExperienceId) or ");
		}

		sb.append("exists (select 1 from LayoutPageTemplateStructureRel ");
		sb.append("inner join LayoutPageTemplateStructure on ");
		sb.append("LayoutPageTemplateStructure.layoutPageTemplateStructureId ");
		sb.append("= LayoutPageTemplateStructureRel.");
		sb.append("layoutPageTemplateStructureId where ");
		sb.append("LayoutPageTemplateStructure.groupId = ");
		sb.append("newSegmentsExperience.groupId and ");
		sb.append("LayoutPageTemplateStructure.");
		sb.append(layoutPageTemplateStructureColumnName);
		sb.append(" = newSegmentsExperience.plid and ");
		sb.append("LayoutPageTemplateStructureRel.segmentsExperienceId = ");
		sb.append("oldSegmentsExperience.segmentsExperienceId))");

		return sb.toString();
	}

	private String _getUpdateFragmentEntryLinkSQL(
		String columnName, boolean hasCTCollectionId, boolean productionMode) {

		StringBundler sb = new StringBundler(6);

		sb.append("update FragmentEntryLink set segmentsExperienceId = ? ");
		sb.append("where groupId = ? and ");

		if (hasCTCollectionId) {
			if (productionMode) {
				sb.append(
					_getProductionSegmentsExperienceSQL("FragmentEntryLink"));
			}
			else {
				sb.append("ctCollectionId = ? and ");
			}
		}

		sb.append("segmentsExperienceId = ? and ");
		sb.append(columnName);
		sb.append(" = ?");

		return sb.toString();
	}

	private String _getUpdateLayoutPageTemplateStructureRelSQL(
		String columnName, boolean hasCTCollectionId, boolean productionMode) {

		StringBundler sb = new StringBundler(9);

		sb.append("update LayoutPageTemplateStructureRel set ");
		sb.append("segmentsExperienceId = ? where ");

		if (hasCTCollectionId) {
			if (productionMode) {
				sb.append(
					_getProductionSegmentsExperienceSQL(
						"LayoutPageTemplateStructureRel"));
			}
			else {
				sb.append("ctCollectionId = ? and ");
			}
		}

		sb.append("segmentsExperienceId = ? and ");
		sb.append("layoutPageTemplateStructureId in (select ");
		sb.append("layoutPageTemplateStructureId from ");
		sb.append("LayoutPageTemplateStructure where groupId = ? and ");
		sb.append(columnName);
		sb.append(" = ?)");

		return sb.toString();
	}

	private boolean _isSegmentsExperienceChanged(
			boolean active, String name, int priority, ResultSet resultSet,
			String segmentsEntryERC, String segmentsEntryScopeERC,
			String typeSettings)
		throws Exception {

		if (Objects.equals(
				segmentsEntryERC,
				resultSet.getString("draftSegmentsEntryERC")) &&
			Objects.equals(
				segmentsEntryScopeERC,
				resultSet.getString("draftSegmentsEntryScopeERC")) &&
			Objects.equals(name, resultSet.getString("draftName")) &&
			(priority == resultSet.getInt("draftPriority")) &&
			(active == resultSet.getBoolean("draftActive")) &&
			Objects.equals(
				typeSettings, resultSet.getString("draftTypeSettings"))) {

			return false;
		}

		return true;
	}

	private void _mergeDuplicateLayoutPageTemplateStructureRels()
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select LayoutPageTemplateStructureRel.ctCollectionId, ",
					"LayoutPageTemplateStructureRel.",
					"lPageTemplateStructureRelId, ",
					"draftLayoutPageTemplateStructureRel.",
					"lPageTemplateStructureRelId as ",
					"draftLPageTemplateStructureRelId, ",
					"draftLayoutPageTemplateStructureRel.data_ from ",
					"LayoutPageTemplateStructureRel inner join ",
					"SegmentsExperience publishedSegmentsExperience on ",
					"(publishedSegmentsExperience.ctCollectionId = 0 or ",
					"publishedSegmentsExperience.ctCollectionId = ",
					"LayoutPageTemplateStructureRel.ctCollectionId) and ",
					"publishedSegmentsExperience.segmentsExperienceId = ",
					"LayoutPageTemplateStructureRel.segmentsExperienceId ",
					"inner join Layout on (Layout.ctCollectionId = 0 or ",
					"Layout.ctCollectionId = LayoutPageTemplateStructureRel.",
					"ctCollectionId) and Layout.classNameId = ? and ",
					"Layout.classPK = publishedSegmentsExperience.plid inner ",
					"join SegmentsExperience draftSegmentsExperience on ",
					"(draftSegmentsExperience.ctCollectionId = 0 or ",
					"draftSegmentsExperience.ctCollectionId = ",
					"LayoutPageTemplateStructureRel.ctCollectionId) and ",
					"draftSegmentsExperience.groupId = ",
					"publishedSegmentsExperience.groupId and ",
					"draftSegmentsExperience.segmentsExperienceKey = ",
					"publishedSegmentsExperience.segmentsExperienceKey and ",
					"draftSegmentsExperience.plid = Layout.plid inner join ",
					"LayoutPageTemplateStructureRel ",
					"draftLayoutPageTemplateStructureRel on ",
					"draftLayoutPageTemplateStructureRel.ctCollectionId = ",
					"LayoutPageTemplateStructureRel.ctCollectionId and ",
					"draftLayoutPageTemplateStructureRel.",
					"layoutPageTemplateStructureId = ",
					"LayoutPageTemplateStructureRel.",
					"layoutPageTemplateStructureId and ",
					"draftLayoutPageTemplateStructureRel.segmentsExperienceId ",
					"= draftSegmentsExperience.segmentsExperienceId where ",
					"LayoutPageTemplateStructureRel.ctCollectionId != 0"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					StringBundler.concat(
						"update LayoutPageTemplateStructureRel set data_ = ? ",
						"where ctCollectionId = ? and ",
						"lPageTemplateStructureRelId = ?"));
			PreparedStatement preparedStatement3 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					StringBundler.concat(
						"delete from LayoutPageTemplateStructureRel where ",
						"ctCollectionId = ? and lPageTemplateStructureRelId = ",
						"?"))) {

			preparedStatement1.setLong(
				1, PortalUtil.getClassNameId(Layout.class));

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				long layoutPageTemplateStructureRelClassNameId =
					PortalUtil.getClassNameId(
						LayoutPageTemplateStructureRel.class);

				while (resultSet.next()) {
					long ctCollectionId = resultSet.getLong("ctCollectionId");

					preparedStatement2.setString(
						1, resultSet.getString("data_"));
					preparedStatement2.setLong(2, ctCollectionId);
					preparedStatement2.setLong(
						3, resultSet.getLong("lPageTemplateStructureRelId"));

					preparedStatement2.addBatch();

					long draftLayoutPageTemplateStructureRelId =
						resultSet.getLong("draftLPageTemplateStructureRelId");

					preparedStatement3.setLong(1, ctCollectionId);
					preparedStatement3.setLong(
						2, draftLayoutPageTemplateStructureRelId);

					preparedStatement3.addBatch();

					CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
						ctCollectionId,
						layoutPageTemplateStructureRelClassNameId,
						draftLayoutPageTemplateStructureRelId);

					if (ctEntry == null) {
						continue;
					}

					_ctEntryLocalService.deleteCTEntry(ctEntry, true);
				}
			}

			preparedStatement2.executeBatch();

			preparedStatement3.executeBatch();
		}
	}

	private void _setCTCollectionStatuses(PreparedStatement preparedStatement)
		throws Exception {

		preparedStatement.setInt(1, WorkflowConstants.STATUS_DRAFT);
		preparedStatement.setInt(2, WorkflowConstants.STATUS_EXPIRED);
		preparedStatement.setInt(3, WorkflowConstants.STATUS_INCOMPLETE);
		preparedStatement.setInt(4, WorkflowConstants.STATUS_PENDING);
		preparedStatement.setInt(5, WorkflowConstants.STATUS_SCHEDULED);
	}

	private void _updateCTCollectionSegmentsExperiences(
			String fragmentEntryLinkColumnName,
			boolean hasFragmentEntryLinkSegmentsExperienceId,
			boolean hasLayoutPageTemplateStructureRelCTCollectionId)
		throws Exception {

		String ctCollectionIdSQL = StringPool.BLANK;

		if (hasLayoutPageTemplateStructureRelCTCollectionId) {
			ctCollectionIdSQL = "ctCollectionId = ? and ";
		}

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select SegmentsExperience.segmentsExperienceId as ",
					"oldSegmentsExperienceId, SegmentsExperience.groupId, ",
					"SegmentsExperience.plid, ",
					"productionSegmentsExperience.segmentsExperienceId as ",
					"newSegmentsExperienceId from SegmentsExperience inner ",
					"join CTCollection on CTCollection.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId inner join ",
					"SegmentsExperience productionSegmentsExperience on ",
					"productionSegmentsExperience.ctCollectionId = 0 and ",
					"productionSegmentsExperience.groupId = ",
					"SegmentsExperience.groupId and ",
					"productionSegmentsExperience.segmentsExperienceKey = ",
					"SegmentsExperience.segmentsExperienceKey and ",
					"productionSegmentsExperience.plid = ",
					"SegmentsExperience.plid where CTCollection.status = ? ",
					"and exists (select 1 from Layout where ",
					"(Layout.ctCollectionId = 0 or Layout.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId) and Layout.plid = ",
					"SegmentsExperience.plid and Layout.classNameId = ?) and ",
					"not exists (select 1 from CTEntry where ",
					"CTEntry.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"SegmentsExperience.segmentsExperienceId)"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					StringBundler.concat(
						"update FragmentEntryLink set segmentsExperienceId = ",
						"? where groupId = ? and segmentsExperienceId = ? and ",
						fragmentEntryLinkColumnName, " = ?"));
			PreparedStatement preparedStatement3 = connection.prepareStatement(
				_getSelectLayoutPageTemplateStructureRelSQL(
					hasLayoutPageTemplateStructureRelCTCollectionId));
			PreparedStatement preparedStatement4 = connection.prepareStatement(
				StringBundler.concat(
					"delete from LayoutPageTemplateStructureRel where ",
					ctCollectionIdSQL, "lPageTemplateStructureRelId = ?"));
			PreparedStatement preparedStatement5 = connection.prepareStatement(
				StringBundler.concat(
					"update LayoutPageTemplateStructureRel set ",
					"segmentsExperienceId = ? where ", ctCollectionIdSQL,
					"lPageTemplateStructureRelId = ?"));
			PreparedStatement preparedStatement6 = connection.prepareStatement(
				StringBundler.concat(
					"update LayoutPageTemplateStructureRel set data_ = ? ",
					"where ", ctCollectionIdSQL,
					"lPageTemplateStructureRelId = ?"))) {

			preparedStatement1.setInt(1, WorkflowConstants.STATUS_APPROVED);
			preparedStatement1.setLong(
				2, PortalUtil.getClassNameId(Layout.class));
			preparedStatement1.setLong(
				3, PortalUtil.getClassNameId(SegmentsExperience.class));

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				while (resultSet.next()) {
					long oldSegmentsExperienceId = resultSet.getLong(
						"oldSegmentsExperienceId");
					long newSegmentsExperienceId = resultSet.getLong(
						"newSegmentsExperienceId");

					if (hasFragmentEntryLinkSegmentsExperienceId) {
						preparedStatement2.setLong(1, newSegmentsExperienceId);
						preparedStatement2.setLong(
							2, resultSet.getLong("groupId"));
						preparedStatement2.setLong(3, oldSegmentsExperienceId);
						preparedStatement2.setLong(
							4, resultSet.getLong("plid"));

						preparedStatement2.addBatch();
					}

					_updateLayoutPageTemplateStructureRels(
						hasLayoutPageTemplateStructureRelCTCollectionId,
						newSegmentsExperienceId, oldSegmentsExperienceId,
						preparedStatement3, preparedStatement4,
						preparedStatement5, preparedStatement6);
				}
			}

			preparedStatement2.executeBatch();
		}
	}

	private void _updateDraftSegmentsExperiencePriorities(
			Map<Long, Long> plidGroupIds,
			Map<Long, Map<Long, Integer>> plidSegmentsExperiencePriorities)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				_getSelectSegmentsExperiencePrioritySQL());
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					"update SegmentsExperience set priority = ? where " +
						"ctCollectionId = 0 and segmentsExperienceId = ?")) {

			for (Map.Entry<Long, Map<Long, Integer>> entry :
					plidSegmentsExperiencePriorities.entrySet()) {

				Map<Long, Integer> draftPriorities = new HashMap<>();
				int minimumPriority = 0;
				Set<Integer> priorities = new HashSet<>();
				Map<Long, Integer> segmentsExperiencePriorities =
					entry.getValue();

				preparedStatement1.setLong(1, plidGroupIds.get(entry.getKey()));
				preparedStatement1.setLong(2, entry.getKey());

				try (ResultSet resultSet = preparedStatement1.executeQuery()) {
					while (resultSet.next()) {
						int priority = resultSet.getInt("priority");
						long segmentsExperienceId = resultSet.getLong(
							"segmentsExperienceId");

						minimumPriority = Math.min(minimumPriority, priority);

						if (segmentsExperiencePriorities.containsKey(
								segmentsExperienceId)) {

							draftPriorities.put(segmentsExperienceId, priority);
						}
						else {
							priorities.add(priority);
						}
					}
				}

				boolean reverted = true;

				while (reverted) {
					Set<Map.Entry<Long, Integer>> entries =
						segmentsExperiencePriorities.entrySet();
					Set<Integer> takenPriorities = new HashSet<>(priorities);

					reverted = entries.removeIf(
						segmentsExperiencePriority -> {
							if (takenPriorities.add(
									segmentsExperiencePriority.getValue())) {

								return false;
							}

							priorities.add(
								draftPriorities.get(
									segmentsExperiencePriority.getKey()));

							return true;
						});
				}

				for (int priority : segmentsExperiencePriorities.values()) {
					minimumPriority = Math.min(minimumPriority, priority);
				}

				for (long segmentsExperienceId :
						segmentsExperiencePriorities.keySet()) {

					preparedStatement2.setInt(1, --minimumPriority);
					preparedStatement2.setLong(2, segmentsExperienceId);

					preparedStatement2.addBatch();
				}

				for (Map.Entry<Long, Integer> segmentsExperiencePriority :
						segmentsExperiencePriorities.entrySet()) {

					preparedStatement2.setInt(
						1, segmentsExperiencePriority.getValue());
					preparedStatement2.setLong(
						2, segmentsExperiencePriority.getKey());

					preparedStatement2.addBatch();
				}
			}

			preparedStatement2.executeBatch();
		}
	}

	private void _updateDraftSegmentsExperiences() throws Exception {
		Map<Long, Long> plidGroupIds = new HashMap<>();
		Map<Long, Map<Long, Integer>> plidSegmentsExperiencePriorities =
			new HashMap<>();

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select SegmentsExperience.groupId, ",
					"SegmentsExperience.modifiedDate, ",
					"SegmentsExperience.segmentsEntryERC, ",
					"SegmentsExperience.segmentsEntryScopeERC, ",
					"SegmentsExperience.plid, SegmentsExperience.name, ",
					"SegmentsExperience.priority, SegmentsExperience.active_, ",
					"SegmentsExperience.typeSettings, ",
					"draftSegmentsExperience.segmentsExperienceId, ",
					"draftSegmentsExperience.segmentsEntryERC as ",
					"draftSegmentsEntryERC, ",
					"draftSegmentsExperience.segmentsEntryScopeERC as ",
					"draftSegmentsEntryScopeERC, draftSegmentsExperience.name ",
					"as draftName, draftSegmentsExperience.priority as ",
					"draftPriority, draftSegmentsExperience.active_ as ",
					"draftActive, draftSegmentsExperience.typeSettings as ",
					"draftTypeSettings from SegmentsExperience inner join ",
					"CTCollection on CTCollection.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId inner join Layout on ",
					"Layout.ctCollectionId = 0 and Layout.plid = ",
					"SegmentsExperience.plid inner join SegmentsExperience ",
					"draftSegmentsExperience on ",
					"draftSegmentsExperience.ctCollectionId = 0 and ",
					"draftSegmentsExperience.groupId = ",
					"SegmentsExperience.groupId and ",
					"draftSegmentsExperience.segmentsExperienceKey = ",
					"SegmentsExperience.segmentsExperienceKey and ",
					"draftSegmentsExperience.plid = SegmentsExperience.plid ",
					"where CTCollection.status = ? and Layout.classNameId = ? ",
					"and draftSegmentsExperience.modifiedDate <= ",
					"CTCollection.statusDate and not exists (select 1 from ",
					"CTEntry where CTEntry.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"SegmentsExperience.segmentsExperienceId) order by ",
					"CTCollection.statusDate desc, ",
					"SegmentsExperience.ctCollectionId desc"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					StringBundler.concat(
						"update SegmentsExperience set modifiedDate = ?, ",
						"segmentsEntryERC = ?, segmentsEntryScopeERC = ?, ",
						"name = ?, priority = ?, active_ = ?, typeSettings = ",
						"? where ctCollectionId = 0 and segmentsExperienceId ",
						"= ?"))) {

			preparedStatement1.setInt(1, WorkflowConstants.STATUS_APPROVED);
			preparedStatement1.setLong(
				2, PortalUtil.getClassNameId(Layout.class));
			preparedStatement1.setLong(
				3, PortalUtil.getClassNameId(SegmentsExperience.class));

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				Set<Long> segmentsExperienceIds = new HashSet<>();

				while (resultSet.next()) {
					long segmentsExperienceId = resultSet.getLong(
						"segmentsExperienceId");

					if (!segmentsExperienceIds.add(segmentsExperienceId)) {
						continue;
					}

					boolean active = resultSet.getBoolean("active_");
					String name = resultSet.getString("name");
					int priority = resultSet.getInt("priority");
					String segmentsEntryERC = resultSet.getString(
						"segmentsEntryERC");
					String segmentsEntryScopeERC = resultSet.getString(
						"segmentsEntryScopeERC");
					String typeSettings = resultSet.getString("typeSettings");

					if (!_isSegmentsExperienceChanged(
							active, name, priority, resultSet, segmentsEntryERC,
							segmentsEntryScopeERC, typeSettings)) {

						continue;
					}

					int draftPriority = resultSet.getInt("draftPriority");

					if (priority != draftPriority) {
						long plid = resultSet.getLong("plid");

						plidGroupIds.put(plid, resultSet.getLong("groupId"));

						Map<Long, Integer> segmentsExperiencePriorities =
							plidSegmentsExperiencePriorities.computeIfAbsent(
								plid, key -> new LinkedHashMap<>());

						segmentsExperiencePriorities.put(
							segmentsExperienceId, priority);

						priority = draftPriority;
					}

					preparedStatement2.setTimestamp(
						1, resultSet.getTimestamp("modifiedDate"));
					preparedStatement2.setString(2, segmentsEntryERC);
					preparedStatement2.setString(3, segmentsEntryScopeERC);
					preparedStatement2.setString(4, name);
					preparedStatement2.setInt(5, priority);
					preparedStatement2.setBoolean(6, active);
					preparedStatement2.setString(7, typeSettings);
					preparedStatement2.setLong(8, segmentsExperienceId);

					preparedStatement2.addBatch();
				}
			}

			preparedStatement2.executeBatch();
		}

		_updateDraftSegmentsExperiencePriorities(
			plidGroupIds, plidSegmentsExperiencePriorities);
	}

	private void _updateLayoutPageTemplateStructureRels(
			boolean hasCTCollectionId, long newSegmentsExperienceId,
			long oldSegmentsExperienceId, PreparedStatement preparedStatement1,
			PreparedStatement preparedStatement2,
			PreparedStatement preparedStatement3,
			PreparedStatement preparedStatement4)
		throws Exception {

		preparedStatement1.setLong(1, newSegmentsExperienceId);
		preparedStatement1.setLong(2, oldSegmentsExperienceId);

		try (ResultSet resultSet = preparedStatement1.executeQuery()) {
			long layoutPageTemplateStructureRelClassNameId =
				PortalUtil.getClassNameId(LayoutPageTemplateStructureRel.class);

			while (resultSet.next()) {
				long ctCollectionId = 0;

				if (hasCTCollectionId) {
					ctCollectionId = resultSet.getLong("ctCollectionId");
				}

				long layoutPageTemplateStructureRelId = resultSet.getLong(
					"lPageTemplateStructureRelId");
				long newLayoutPageTemplateStructureRelId = resultSet.getLong(
					"newLPageTemplateStructureRelId");

				if (newLayoutPageTemplateStructureRelId == 0) {
					int index = 1;

					preparedStatement3.setLong(
						index++, newSegmentsExperienceId);

					if (hasCTCollectionId) {
						preparedStatement3.setLong(index++, ctCollectionId);
					}

					preparedStatement3.setLong(
						index, layoutPageTemplateStructureRelId);

					preparedStatement3.addBatch();

					continue;
				}

				int index = 1;

				preparedStatement4.setString(
					index++, resultSet.getString("data_"));

				if (hasCTCollectionId) {
					preparedStatement4.setLong(index++, ctCollectionId);
				}

				preparedStatement4.setLong(
					index, newLayoutPageTemplateStructureRelId);

				preparedStatement4.addBatch();

				index = 1;

				if (hasCTCollectionId) {
					preparedStatement2.setLong(index++, ctCollectionId);
				}

				preparedStatement2.setLong(
					index, layoutPageTemplateStructureRelId);

				preparedStatement2.addBatch();

				if (!hasCTCollectionId) {
					continue;
				}

				CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
					ctCollectionId, layoutPageTemplateStructureRelClassNameId,
					layoutPageTemplateStructureRelId);

				if (ctEntry == null) {
					continue;
				}

				_ctEntryLocalService.deleteCTEntry(ctEntry, true);
			}
		}

		preparedStatement2.executeBatch();

		preparedStatement3.executeBatch();

		preparedStatement4.executeBatch();
	}

	private void _updateSegmentsExperiences(
			String fragmentEntryLinkColumnName,
			boolean hasFragmentEntryLinkCTCollectionId,
			boolean hasFragmentEntryLinkSegmentsExperienceId,
			boolean hasLayoutPageTemplateStructureRelCTCollectionId,
			String layoutPageTemplateStructureColumnName)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select SegmentsExperience.ctCollectionId, ",
					"SegmentsExperience.segmentsExperienceId, ",
					"SegmentsExperience.groupId, ",
					"SegmentsExperience.segmentsExperienceKey, ",
					"SegmentsExperience.plid, SegmentsExperience.priority, ",
					"publishedSegmentsExperience.segmentsExperienceId as ",
					"publishedSegmentsExperienceId from SegmentsExperience ",
					"inner join CTCollection on CTCollection.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId inner join Layout on ",
					"Layout.ctCollectionId = 0 and Layout.plid = ",
					"SegmentsExperience.plid inner join SegmentsExperience ",
					"publishedSegmentsExperience on ",
					"publishedSegmentsExperience.ctCollectionId = 0 and ",
					"publishedSegmentsExperience.groupId = ",
					"SegmentsExperience.groupId and ",
					"publishedSegmentsExperience.plid = Layout.classPK and ",
					"publishedSegmentsExperience.segmentsExperienceKey = ",
					"SegmentsExperience.segmentsExperienceKey where ",
					"CTCollection.status = ? and Layout.classNameId = ? and ",
					"not exists (select 1 from CTEntry where ",
					"CTEntry.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"SegmentsExperience.segmentsExperienceId) and not exists ",
					"(select 1 from SegmentsExperience ",
					"productionSegmentsExperience where ",
					"productionSegmentsExperience.ctCollectionId = 0 and ",
					"productionSegmentsExperience.groupId = ",
					"SegmentsExperience.groupId and ",
					"productionSegmentsExperience.plid = ",
					"SegmentsExperience.plid and ",
					"productionSegmentsExperience.segmentsExperienceKey = ",
					"SegmentsExperience.segmentsExperienceKey) order by ",
					"SegmentsExperience.segmentsExperienceId asc"));
			PreparedStatement preparedStatement2 = connection.prepareStatement(
				"select priority from SegmentsExperience where " +
					"ctCollectionId = ? and groupId = ? and plid = ?");
			PreparedStatement preparedStatement3 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					"update SegmentsExperience set ctCollectionId = 0, " +
						"priority = ? where ctCollectionId = ? and " +
							"segmentsExperienceId = ?");
			PreparedStatement preparedStatement4 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					_getUpdateFragmentEntryLinkSQL(
						fragmentEntryLinkColumnName,
						hasFragmentEntryLinkCTCollectionId, false));
			PreparedStatement preparedStatement5 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					_getUpdateLayoutPageTemplateStructureRelSQL(
						layoutPageTemplateStructureColumnName,
						hasLayoutPageTemplateStructureRelCTCollectionId,
						false))) {

			preparedStatement1.setInt(1, WorkflowConstants.STATUS_APPROVED);
			preparedStatement1.setLong(
				2, PortalUtil.getClassNameId(Layout.class));
			preparedStatement1.setLong(
				3, PortalUtil.getClassNameId(SegmentsExperience.class));

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				Map<Long, Set<Integer>> prioritiesMap = new HashMap<>();
				Set<String> plidSegmentsExperienceKeys = new HashSet<>();

				while (resultSet.next()) {
					long plid = resultSet.getLong("plid");

					if (!plidSegmentsExperienceKeys.add(
							StringBundler.concat(
								plid, StringPool.POUND,
								resultSet.getString(
									"segmentsExperienceKey")))) {

						continue;
					}

					long ctCollectionId = resultSet.getLong("ctCollectionId");
					long groupId = resultSet.getLong("groupId");
					long segmentsExperienceId = resultSet.getLong(
						"segmentsExperienceId");

					Set<Integer> priorities = prioritiesMap.get(plid);

					if (priorities == null) {
						priorities = _getPriorities(
							0, groupId, plid, preparedStatement2);

						prioritiesMap.put(plid, priorities);
					}

					preparedStatement3.setInt(
						1,
						_getPriority(
							ctCollectionId, groupId, plid, preparedStatement2,
							priorities, resultSet.getInt("priority"),
							segmentsExperienceId));
					preparedStatement3.setLong(2, ctCollectionId);
					preparedStatement3.setLong(3, segmentsExperienceId);

					preparedStatement3.addBatch();

					long publishedSegmentsExperienceId = resultSet.getLong(
						"publishedSegmentsExperienceId");

					if (hasFragmentEntryLinkCTCollectionId &&
						hasFragmentEntryLinkSegmentsExperienceId) {

						preparedStatement4.setLong(1, segmentsExperienceId);
						preparedStatement4.setLong(2, groupId);
						preparedStatement4.setLong(
							3, CTConstants.CT_COLLECTION_ID_PRODUCTION);
						preparedStatement4.setLong(
							4, publishedSegmentsExperienceId);
						preparedStatement4.setLong(5, plid);

						preparedStatement4.addBatch();
					}

					if (!hasLayoutPageTemplateStructureRelCTCollectionId) {
						continue;
					}

					preparedStatement5.setLong(1, segmentsExperienceId);
					preparedStatement5.setLong(
						2, CTConstants.CT_COLLECTION_ID_PRODUCTION);
					preparedStatement5.setLong(
						3, publishedSegmentsExperienceId);
					preparedStatement5.setLong(4, groupId);
					preparedStatement5.setLong(5, plid);

					preparedStatement5.addBatch();
				}
			}

			preparedStatement3.executeBatch();

			preparedStatement4.executeBatch();

			preparedStatement5.executeBatch();
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		SegmentsExperienceUpgradeProcess.class);

	private final CTCollectionLocalService _ctCollectionLocalService;
	private final CTEntryLocalService _ctEntryLocalService;
	private final ResourceLocalService _resourceLocalService;

}