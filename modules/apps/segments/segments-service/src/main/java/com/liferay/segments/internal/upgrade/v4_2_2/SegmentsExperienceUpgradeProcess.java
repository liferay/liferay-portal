/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.internal.upgrade.v4_2_2;

import com.liferay.change.tracking.constants.CTConstants;
import com.liferay.change.tracking.model.CTEntry;
import com.liferay.change.tracking.service.CTEntryLocalService;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRel;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.segments.model.SegmentsExperience;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author Georgel Pop
 */
public class SegmentsExperienceUpgradeProcess extends UpgradeProcess {

	public SegmentsExperienceUpgradeProcess(
		CTEntryLocalService ctEntryLocalService) {

		_ctEntryLocalService = ctEntryLocalService;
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

		_addCTEntries();

		if (hasLayoutPageTemplateStructureRelCTCollectionId) {
			_mergeDuplicateLayoutPageTemplateStructureRels();
		}

		String layoutPageTemplateStructureColumnName = "plid";

		if (!hasColumn("LayoutPageTemplateStructure", "plid")) {
			layoutPageTemplateStructureColumnName = "classPK";
		}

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
	}

	private void _addCTEntries() throws Exception {
		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select SegmentsExperience.mvccVersion, ",
					"SegmentsExperience.ctCollectionId, ",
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
					"CTCollection.status in (?, ?, ?, ?, ?) and exists ",
					"(select 1 from Layout where (Layout.ctCollectionId = 0 ",
					"or Layout.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId) and Layout.plid = ",
					"SegmentsExperience.plid and Layout.classNameId = ?) and ",
					"not exists (select 1 from CTEntry where ",
					"CTEntry.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"SegmentsExperience.segmentsExperienceId)"))) {

			_setCTCollectionStatuses(preparedStatement);

			preparedStatement.setLong(
				6, PortalUtil.getClassNameId(Layout.class));

			long segmentsExperienceClassNameId = PortalUtil.getClassNameId(
				SegmentsExperience.class);

			preparedStatement.setLong(7, segmentsExperienceClassNameId);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					int changeType = CTConstants.CT_CHANGE_TYPE_ADDITION;
					long modelMvccVersion = resultSet.getLong("mvccVersion");

					long productionSegmentsExperienceId = resultSet.getLong(
						"productionSegmentsExperienceId");

					if (productionSegmentsExperienceId > 0) {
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

	private static final Log _log = LogFactoryUtil.getLog(
		SegmentsExperienceUpgradeProcess.class);

	private final CTEntryLocalService _ctEntryLocalService;

}