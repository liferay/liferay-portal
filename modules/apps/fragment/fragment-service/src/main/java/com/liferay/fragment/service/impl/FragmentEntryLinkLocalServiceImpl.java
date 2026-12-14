/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.service.impl;

import com.liferay.depot.model.DepotEntryGroupRel;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.helper.DLURLHelper;
import com.liferay.fragment.constants.FragmentEntryLinkConstants;
import com.liferay.fragment.contributor.util.FragmentCollectionContributorRegistryUtil;
import com.liferay.fragment.exception.NoSuchEntryException;
import com.liferay.fragment.listener.FragmentEntryLinkListener;
import com.liferay.fragment.listener.FragmentEntryLinkListenerRegistry;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.model.FragmentEntryLinkTable;
import com.liferay.fragment.processor.DefaultFragmentEntryProcessorContext;
import com.liferay.fragment.processor.FragmentEntryProcessorRegistry;
import com.liferay.fragment.renderer.DefaultFragmentRendererContext;
import com.liferay.fragment.renderer.FragmentRenderer;
import com.liferay.fragment.renderer.util.FragmentRendererRegistryUtil;
import com.liferay.fragment.service.base.FragmentEntryLinkLocalServiceBaseImpl;
import com.liferay.fragment.service.persistence.FragmentCollectionPersistence;
import com.liferay.fragment.service.persistence.FragmentEntryPersistence;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntryTable;
import com.liferay.layout.page.template.util.CheckUnlockedLayoutThreadLocal;
import com.liferay.layout.util.CheckNoninstanceablePortletThreadLocal;
import com.liferay.layout.util.UpdateLayoutStatusThreadLocal;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.sql.dsl.DSLFunctionFactoryUtil;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.sql.dsl.query.DSLQuery;
import com.liferay.petra.sql.dsl.query.LimitStep;
import com.liferay.petra.sql.dsl.query.OrderByStep;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.kernel.exception.LockedLayoutException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutTable;
import com.liferay.portal.kernel.model.MVCCModel;
import com.liferay.portal.kernel.model.SystemEventConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.systemevent.SystemEvent;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.OrderByComparator;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.kernel.util.ServerDetector;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Eudaldo Alonso
 */
@Component(
	property = "model.class.name=com.liferay.fragment.model.FragmentEntryLink",
	service = AopService.class
)
public class FragmentEntryLinkLocalServiceImpl
	extends FragmentEntryLinkLocalServiceBaseImpl {

	@Override
	public FragmentEntryLink addFragmentEntryLink(
			String externalReferenceCode, long userId, long groupId,
			String fragmentEntryERC, String fragmentEntryScopeERC,
			long segmentsExperienceId, long plid, String editableValues,
			String rendererKey, ServiceContext serviceContext)
		throws PortalException {

		FragmentEntry fragmentEntry = _fetchFragmentEntry(
			fragmentEntryERC, fragmentEntryScopeERC, groupId, rendererKey);

		if (fragmentEntry != null) {
			return addFragmentEntryLink(
				externalReferenceCode, userId, groupId, null, fragmentEntryERC,
				fragmentEntryScopeERC, segmentsExperienceId, plid,
				fragmentEntry.getCss(), fragmentEntry.getHtml(),
				fragmentEntry.getJs(), fragmentEntry.getConfiguration(),
				editableValues, StringPool.BLANK, 0, rendererKey,
				fragmentEntry.getType(), serviceContext);
		}

		if (Validator.isNotNull(fragmentEntryERC) ||
			Validator.isNull(rendererKey)) {

			throw new NoSuchEntryException();
		}

		FragmentRenderer fragmentRenderer =
			FragmentRendererRegistryUtil.getFragmentRenderer(rendererKey);

		if (fragmentRenderer == null) {
			throw new NoSuchEntryException();
		}

		return addFragmentEntryLink(
			externalReferenceCode, userId, groupId, null, null, null,
			segmentsExperienceId, plid, StringPool.BLANK, StringPool.BLANK,
			StringPool.BLANK,
			_jsonFactory.toString(
				fragmentRenderer.getConfigurationJSONObject(
					new DefaultFragmentRendererContext(null))),
			editableValues, StringPool.BLANK, 0, rendererKey,
			fragmentRenderer.getType(), serviceContext);
	}

	@Override
	public FragmentEntryLink addFragmentEntryLink(
			String externalReferenceCode, long userId, long groupId,
			String originalFragmentEntryLinkERC, String fragmentEntryERC,
			String fragmentEntryScopeERC, long segmentsExperienceId, long plid,
			String css, String html, String js, String configuration,
			String editableValues, String namespace, int position,
			String rendererKey, int type, ServiceContext serviceContext)
		throws PortalException {

		_checkUnlockedLayout(plid, userId);

		User user = _userLocalService.getUser(userId);

		long fragmentEntryLinkId = counterLocalService.increment();

		FragmentEntryLink fragmentEntryLink =
			fragmentEntryLinkPersistence.create(fragmentEntryLinkId);

		fragmentEntryLink.setUuid(serviceContext.getUuid());
		fragmentEntryLink.setExternalReferenceCode(externalReferenceCode);
		fragmentEntryLink.setGroupId(groupId);
		fragmentEntryLink.setCompanyId(user.getCompanyId());
		fragmentEntryLink.setUserId(user.getUserId());
		fragmentEntryLink.setUserName(user.getFullName());
		fragmentEntryLink.setCreateDate(
			serviceContext.getCreateDate(new Date()));
		fragmentEntryLink.setModifiedDate(
			serviceContext.getModifiedDate(new Date()));
		fragmentEntryLink.setOriginalFragmentEntryLinkERC(
			originalFragmentEntryLinkERC);
		fragmentEntryLink.setFragmentEntryERC(fragmentEntryERC);
		fragmentEntryLink.setFragmentEntryScopeERC(fragmentEntryScopeERC);
		fragmentEntryLink.setSegmentsExperienceId(segmentsExperienceId);
		fragmentEntryLink.setClassNameId(_portal.getClassNameId(Layout.class));
		fragmentEntryLink.setClassPK(plid);
		fragmentEntryLink.setPlid(plid);
		fragmentEntryLink.setCss(css);

		html = _replaceResources(fragmentEntryLink.fetchFragmentEntry(), html);

		fragmentEntryLink.setHtml(html);

		fragmentEntryLink.setJs(js);
		fragmentEntryLink.setConfiguration(configuration);

		// LPS-110749 Namespace a comment before processing HTML

		if (Validator.isNull(namespace)) {
			namespace = StringUtil.randomId();
		}

		fragmentEntryLink.setNamespace(namespace);

		fragmentEntryLink.setRendererKey(rendererKey);
		fragmentEntryLink.setType(type);

		if (Validator.isNull(editableValues)) {
			editableValues = String.valueOf(
				_fragmentEntryProcessorRegistry.
					getDefaultEditableValuesJSONObject(
						_getProcessedHTML(
							false, fragmentEntryLink, serviceContext),
						_jsonFactory.safeCreateJSONObject(configuration)));
		}

		fragmentEntryLink.setEditableValues(editableValues);
		fragmentEntryLink.setPosition(position);
		fragmentEntryLink.setLastPropagationDate(
			serviceContext.getCreateDate(new Date()));

		return fragmentEntryLinkPersistence.update(fragmentEntryLink);
	}

	@Override
	@SystemEvent(type = SystemEventConstants.TYPE_DELETE)
	public FragmentEntryLink deleteFragmentEntryLink(
		FragmentEntryLink fragmentEntryLink) {

		// Fragment entry link

		fragmentEntryLinkPersistence.remove(fragmentEntryLink);

		return fragmentEntryLink;
	}

	@Override
	public FragmentEntryLink deleteFragmentEntryLink(long fragmentEntryLinkId)
		throws PortalException {

		FragmentEntryLink fragmentEntryLink =
			fragmentEntryLinkPersistence.findByPrimaryKey(fragmentEntryLinkId);

		return fragmentEntryLinkLocalService.deleteFragmentEntryLink(
			fragmentEntryLink);
	}

	@Override
	public void deleteFragmentEntryLinks(long groupId) {
		List<FragmentEntryLink> fragmentEntryLinks =
			fragmentEntryLinkPersistence.findByGroupId(groupId);

		for (FragmentEntryLink fragmentEntryLink : fragmentEntryLinks) {
			fragmentEntryLinkLocalService.deleteFragmentEntryLink(
				fragmentEntryLink);
		}
	}

	@Override
	public void deleteFragmentEntryLinks(
		long groupId, long plid, boolean deleted) {

		List<FragmentEntryLink> fragmentEntryLinks =
			fragmentEntryLinkPersistence.findByG_P_D(groupId, plid, deleted);

		for (FragmentEntryLink fragmentEntryLink : fragmentEntryLinks) {
			fragmentEntryLinkLocalService.deleteFragmentEntryLink(
				fragmentEntryLink);
		}
	}

	@Override
	public void deleteFragmentEntryLinks(long[] fragmentEntryLinkIds)
		throws PortalException {

		for (long fragmentEntryLinkId : fragmentEntryLinkIds) {
			fragmentEntryLinkLocalService.deleteFragmentEntryLink(
				fragmentEntryLinkId);
		}
	}

	@Override
	public void deleteFragmentEntryLinksByFragmentEntry(
			FragmentEntry fragmentEntry, boolean deleted)
		throws PortalException {

		List<FragmentEntryLink> fragmentEntryLinks =
			fragmentEntryLinkPersistence.findByG_FEERC_FESERC_D(
				fragmentEntry.getGroupId(),
				fragmentEntry.getExternalReferenceCode(), null, deleted);

		for (FragmentEntryLink fragmentEntryLink : fragmentEntryLinks) {
			fragmentEntryLinkLocalService.deleteFragmentEntryLink(
				fragmentEntryLink);
		}

		Group group = _groupLocalService.getGroup(fragmentEntry.getGroupId());

		fragmentEntryLinks = fragmentEntryLinkPersistence.findByFEERC_FESERC_D(
			fragmentEntry.getExternalReferenceCode(),
			group.getExternalReferenceCode(), deleted);

		for (FragmentEntryLink fragmentEntryLink : fragmentEntryLinks) {
			if (fragmentEntryLink.getCompanyId() !=
					fragmentEntry.getCompanyId()) {

				continue;
			}

			fragmentEntryLinkLocalService.deleteFragmentEntryLink(
				fragmentEntryLink);
		}
	}

	@Override
	public List<FragmentEntryLink>
		deleteLayoutPageTemplateEntryFragmentEntryLinks(
			long groupId, long plid) {

		return TransformUtil.transform(
			getFragmentEntryLinksByPlid(groupId, plid),
			fragmentEntryLink -> {
				fragmentEntryLinkLocalService.deleteFragmentEntryLink(
					fragmentEntryLink);

				if (fragmentEntryLink.isTypePortlet()) {
					try {
						JSONObject jsonObject =
							fragmentEntryLink.getEditableValuesJSONObject();

						String instanceId = jsonObject.getString("instanceId");
						String portletId = jsonObject.getString("portletId");

						if (Validator.isNotNull(instanceId)) {
							portletId = portletId + "_INSTANCE_" + instanceId;
						}

						_portletPreferencesLocalService.
							deletePortletPreferences(
								PortletKeys.PREFS_OWNER_ID_DEFAULT,
								PortletKeys.PREFS_OWNER_TYPE_LAYOUT,
								fragmentEntryLink.getPlid(), portletId);
					}
					catch (PortalException portalException) {
						if (_log.isDebugEnabled()) {
							_log.debug(portalException);
						}
					}
				}

				return fragmentEntryLink;
			});
	}

	/**
	 * @deprecated As of Athanasius (7.3.x), replaced by {@link
	 *             #deleteLayoutPageTemplateEntryFragmentEntryLinks(long, long)}
	 */
	@Deprecated
	@Override
	public List<FragmentEntryLink>
		deleteLayoutPageTemplateEntryFragmentEntryLinks(
			long groupId, long classNameId, long classPK) {

		return deleteLayoutPageTemplateEntryFragmentEntryLinks(
			groupId, classPK);
	}

	@Override
	public List<FragmentEntryLink>
		deleteLayoutPageTemplateEntryFragmentEntryLinks(
			long groupId, long[] segmentsExperienceIds, long plid) {

		return TransformUtil.transform(
			getFragmentEntryLinksBySegmentsExperienceId(
				groupId, segmentsExperienceIds, plid),
			fragmentEntryLink -> {
				fragmentEntryLinkLocalService.deleteFragmentEntryLink(
					fragmentEntryLink);

				return fragmentEntryLink;
			});
	}

	@Override
	public FragmentEntryLink fetchFragmentEntryLink(
		long groupId, String originalFragmentEntryLinkERC, long plid) {

		return fragmentEntryLinkPersistence.fetchByG_OFELERC_P_First(
			groupId, originalFragmentEntryLinkERC, plid, null);
	}

	@Override
	public List<FragmentEntryLink> getAllFragmentEntryLinksByFragmentEntry(
			FragmentEntry fragmentEntry, int start, int end,
			OrderByComparator<FragmentEntryLink> orderByComparator)
		throws PortalException {

		return _getLatestFragmentEntryLinks(
			_getAllFragmentEntryLinksByFragmentEntryPredicate(fragmentEntry),
			start, end, orderByComparator);
	}

	@Override
	public List<FragmentEntryLink> getAllFragmentEntryLinksByFragmentEntry(
			long groupId, FragmentEntry fragmentEntry, int start, int end,
			OrderByComparator<FragmentEntryLink> orderByComparator)
		throws PortalException {

		return _getLatestFragmentEntryLinks(
			_getGroupPredicate(
				groupId,
				_getAllFragmentEntryLinksByFragmentEntryPredicate(
					fragmentEntry)),
			start, end, orderByComparator);
	}

	@Override
	public int getAllFragmentEntryLinksCountByFragmentEntry(
			FragmentEntry fragmentEntry)
		throws PortalException {

		return _getFragmentEntryLinksClassPKsCount(
			_getAllFragmentEntryLinksByFragmentEntryPredicate(fragmentEntry));
	}

	@Override
	public int getAllFragmentEntryLinksCountByFragmentEntry(
			long groupId, FragmentEntry fragmentEntry)
		throws PortalException {

		return _getFragmentEntryLinksClassPKsCount(
			_getGroupPredicate(
				groupId,
				_getAllFragmentEntryLinksByFragmentEntryPredicate(
					fragmentEntry)));
	}

	@Override
	public List<FragmentEntryLink>
			getAllLayoutFragmentEntryLinksByFragmentEntry(
				FragmentEntry fragmentEntry, int start, int end,
				OrderByComparator<FragmentEntryLink> orderByComparator)
		throws PortalException {

		return _getLatestFragmentEntryLinks(
			_getAllLayoutFragmentEntryLinksByFragmentEntryPredicate(
				fragmentEntry),
			start, end, orderByComparator);
	}

	@Override
	public List<FragmentEntryLink>
			getAllLayoutFragmentEntryLinksByFragmentEntry(
				long groupId, FragmentEntry fragmentEntry, int start, int end,
				OrderByComparator<FragmentEntryLink> orderByComparator)
		throws PortalException {

		return _getLatestFragmentEntryLinks(
			_getGroupPredicate(
				groupId,
				_getAllLayoutFragmentEntryLinksByFragmentEntryPredicate(
					fragmentEntry)),
			start, end, orderByComparator);
	}

	@Override
	public int getAllLayoutFragmentEntryLinksCountByFragmentEntry(
			FragmentEntry fragmentEntry)
		throws PortalException {

		return _getFragmentEntryLinksPlidsCount(
			_getAllLayoutFragmentEntryLinksByFragmentEntryPredicate(
				fragmentEntry));
	}

	@Override
	public int getAllLayoutFragmentEntryLinksCountByFragmentEntry(
			long groupId, FragmentEntry fragmentEntry)
		throws PortalException {

		return _getFragmentEntryLinksPlidsCount(
			_getGroupPredicate(
				groupId,
				_getAllLayoutFragmentEntryLinksByFragmentEntryPredicate(
					fragmentEntry)));
	}

	@Override
	public List<FragmentEntryLink>
			getAllLayoutPageTemplateFragmentEntryLinksByFragmentEntry(
				FragmentEntry fragmentEntry, int layoutPageTemplateType,
				int start, int end,
				OrderByComparator<FragmentEntryLink> orderByComparator)
		throws PortalException {

		return _getLatestFragmentEntryLinks(
			_getAllLayoutPageTemplateFragmentEntryLinksByFragmentEntryPredicate(
				fragmentEntry, layoutPageTemplateType),
			start, end, orderByComparator);
	}

	@Override
	public List<FragmentEntryLink>
			getAllLayoutPageTemplateFragmentEntryLinksByFragmentEntry(
				long groupId, FragmentEntry fragmentEntry,
				int layoutPageTemplateType, int start, int end,
				OrderByComparator<FragmentEntryLink> orderByComparator)
		throws PortalException {

		return _getLatestFragmentEntryLinks(
			_getGroupPredicate(
				groupId,
				_getAllLayoutPageTemplateFragmentEntryLinksByFragmentEntryPredicate(
					fragmentEntry, layoutPageTemplateType)),
			start, end, orderByComparator);
	}

	@Override
	public int getAllLayoutPageTemplateFragmentEntryLinksCountByFragmentEntry(
			FragmentEntry fragmentEntry, int layoutPageTemplateType)
		throws PortalException {

		return _getFragmentEntryLinksPlidsCount(
			_getAllLayoutPageTemplateFragmentEntryLinksByFragmentEntryPredicate(
				fragmentEntry, layoutPageTemplateType));
	}

	@Override
	public int getAllLayoutPageTemplateFragmentEntryLinksCountByFragmentEntry(
			long groupId, FragmentEntry fragmentEntry,
			int layoutPageTemplateType)
		throws PortalException {

		return _getFragmentEntryLinksPlidsCount(
			_getGroupPredicate(
				groupId,
				_getAllLayoutPageTemplateFragmentEntryLinksByFragmentEntryPredicate(
					fragmentEntry, layoutPageTemplateType)));
	}

	@Override
	public List<FragmentEntryLink> getFragmentEntryLinks(
		int type, int start, int end,
		OrderByComparator<FragmentEntryLink> orderByComparator) {

		return fragmentEntryLinkPersistence.findByType(
			type, start, end, orderByComparator);
	}

	/**
	 * @deprecated As of Athanasius (7.3.x), replaced by {@link
	 *             #getFragmentEntryLinksByPlid(long, long)}
	 */
	@Deprecated
	@Override
	public List<FragmentEntryLink> getFragmentEntryLinks(
		long groupId, long classNameId, long classPK) {

		return fragmentEntryLinkPersistence.findByG_C_C(
			groupId, classNameId, classPK);
	}

	@Override
	public List<FragmentEntryLink> getFragmentEntryLinks(
		long companyId, String rendererKey) {

		return fragmentEntryLinkPersistence.findByC_R(companyId, rendererKey);
	}

	@Override
	public List<FragmentEntryLink> getFragmentEntryLinks(
		long companyId, String[] rendererKeys) {

		return fragmentEntryLinkPersistence.findByC_R(companyId, rendererKeys);
	}

	@Override
	public List<FragmentEntryLink> getFragmentEntryLinksByFragmentEntry(
			long groupId, FragmentEntry fragmentEntry)
		throws PortalException {

		return fragmentEntryLinkPersistence.findByG_FEERC_FESERC(
			groupId, fragmentEntry.getExternalReferenceCode(),
			ScopeUtil.getItemScopeExternalReferenceCode(
				fragmentEntry.getGroupId(), groupId));
	}

	@Override
	public List<FragmentEntryLink> getFragmentEntryLinksByPlid(
		long groupId, long plid) {

		return fragmentEntryLinkPersistence.findByG_P(groupId, plid);
	}

	@Override
	public List<FragmentEntryLink> getFragmentEntryLinksBySegmentsExperienceId(
		long groupId, long segmentsExperienceId, long plid) {

		return fragmentEntryLinkPersistence.findByG_S_P(
			groupId, segmentsExperienceId, plid);
	}

	@Override
	public List<FragmentEntryLink> getFragmentEntryLinksBySegmentsExperienceId(
		long groupId, long segmentsExperienceId, long plid, boolean deleted) {

		return fragmentEntryLinkPersistence.findByG_S_P_D(
			groupId, segmentsExperienceId, plid, deleted);
	}

	@Override
	public List<FragmentEntryLink> getFragmentEntryLinksBySegmentsExperienceId(
		long groupId, long segmentsExperienceId, long plid,
		String rendererKey) {

		return fragmentEntryLinkPersistence.findByG_S_P_R(
			groupId, segmentsExperienceId, plid, rendererKey);
	}

	@Override
	public List<FragmentEntryLink> getFragmentEntryLinksBySegmentsExperienceId(
		long groupId, long[] segmentsExperienceIds, long plid) {

		if (ArrayUtil.isEmpty(segmentsExperienceIds)) {
			return Collections.emptyList();
		}

		return fragmentEntryLinkPersistence.findByG_S_P(
			groupId, segmentsExperienceIds, plid);
	}

	@Override
	public List<FragmentEntryLink> getFragmentEntryLinksBySegmentsExperienceId(
		long groupId, long[] segmentsExperienceIds, long plid,
		boolean deleted) {

		if (ArrayUtil.isEmpty(segmentsExperienceIds)) {
			return Collections.emptyList();
		}

		return fragmentEntryLinkPersistence.findByG_S_P_D(
			groupId, segmentsExperienceIds, plid, deleted);
	}

	@Override
	public int getFragmentEntryLinksCountByPlid(long groupId, long plid) {
		return fragmentEntryLinkPersistence.countByG_P(groupId, plid);
	}

	@Override
	public Map<Long, Integer> getGroupFragmentEntryUsageCounts(
			FragmentEntry fragmentEntry)
		throws PortalException {

		Map<Long, Integer> groupFragmentEntryUsageCounts = new HashMap<>();

		List<Object[]> results = fragmentEntryLinkPersistence.dslQuery(
			DSLQueryFactoryUtil.select(
				FragmentEntryLinkTable.INSTANCE.groupId,
				DSLFunctionFactoryUtil.countDistinct(
					FragmentEntryLinkTable.INSTANCE.classPK
				).as(
					"allUsageCount"
				)
			).from(
				FragmentEntryLinkTable.INSTANCE
			).where(
				_getAllFragmentEntryLinksByFragmentEntryPredicate(fragmentEntry)
			).groupBy(
				FragmentEntryLinkTable.INSTANCE.groupId
			));

		for (Object[] result : results) {
			Number count = (Number)result[1];

			groupFragmentEntryUsageCounts.put(
				(Long)result[0], count.intValue());
		}

		return groupFragmentEntryUsageCounts;
	}

	@Override
	public void updateClassedModel(long userId, long plid) {
		if (UpdateLayoutStatusThreadLocal.isUpdateLayoutStatus()) {
			try {
				_layoutLocalService.updateStatus(
					userId, plid, WorkflowConstants.STATUS_DRAFT,
					ServiceContextThreadLocal.getServiceContext());
			}
			catch (PortalException portalException) {
				if (_log.isDebugEnabled()) {
					_log.debug(portalException);
				}
			}
		}
	}

	@Override
	public FragmentEntryLink updateDeleted(
			long userId, long fragmentEntryLinkId, boolean deleted)
		throws PortalException {

		FragmentEntryLink fragmentEntryLink =
			fragmentEntryLinkPersistence.findByPrimaryKey(fragmentEntryLinkId);

		_checkUnlockedLayout(fragmentEntryLink.getPlid(), userId);

		fragmentEntryLink.setDeleted(deleted);

		return fragmentEntryLinkPersistence.update(fragmentEntryLink);
	}

	@Override
	public FragmentEntryLink updateFragmentEntryLink(
			long userId, long fragmentEntryLinkId, String editableValues,
			boolean updateClassedModel)
		throws PortalException {

		FragmentEntryLink fragmentEntryLink =
			fragmentEntryLinkPersistence.findByPrimaryKey(fragmentEntryLinkId);

		_checkUnlockedLayout(fragmentEntryLink.getPlid(), userId);

		fragmentEntryLink.setEditableValues(editableValues);

		if (updateClassedModel) {
			updateClassedModel(userId, fragmentEntryLink.getPlid());
		}

		return fragmentEntryLinkPersistence.update(fragmentEntryLink);
	}

	@Override
	public FragmentEntryLink updateFragmentEntryLink(
			long userId, long fragmentEntryLinkId,
			String originalFragmentEntryLinkERC, String fragmentEntryERC,
			String fragmentEntryScopeERC, long plid, String css, String html,
			String js, String configuration, String editableValues,
			String namespace, int position, int type,
			ServiceContext serviceContext)
		throws PortalException {

		User user = _userLocalService.getUser(userId);

		_checkUnlockedLayout(plid, userId);

		FragmentEntryLink fragmentEntryLink =
			fragmentEntryLinkPersistence.findByPrimaryKey(fragmentEntryLinkId);

		fragmentEntryLink.setUserId(user.getUserId());
		fragmentEntryLink.setUserName(user.getFullName());
		fragmentEntryLink.setModifiedDate(
			serviceContext.getModifiedDate(new Date()));
		fragmentEntryLink.setOriginalFragmentEntryLinkERC(
			originalFragmentEntryLinkERC);
		fragmentEntryLink.setFragmentEntryERC(fragmentEntryERC);
		fragmentEntryLink.setFragmentEntryScopeERC(fragmentEntryScopeERC);
		fragmentEntryLink.setClassNameId(_portal.getClassNameId(Layout.class));
		fragmentEntryLink.setClassPK(plid);
		fragmentEntryLink.setPlid(plid);
		fragmentEntryLink.setCss(css);
		fragmentEntryLink.setHtml(html);
		fragmentEntryLink.setJs(js);
		fragmentEntryLink.setConfiguration(configuration);
		fragmentEntryLink.setEditableValues(editableValues);

		if (Validator.isNotNull(namespace)) {
			fragmentEntryLink.setNamespace(namespace);
		}

		fragmentEntryLink.setPosition(position);
		fragmentEntryLink.setType(type);

		return fragmentEntryLinkPersistence.update(fragmentEntryLink);
	}

	@Override
	public void updateLatestChanges(
			FragmentEntry fragmentEntry, FragmentEntryLink fragmentEntryLink)
		throws PortalException {

		if (!_isValidFragmentEntry(fragmentEntry, fragmentEntryLink)) {
			throw new UnsupportedOperationException(
				"Unable to propagate fragment entry " +
					fragmentEntry.getFragmentEntryId());
		}

		boolean modified = false;

		// LPS-132154 Set configuration before processing the HTML

		if (!Objects.equals(
				fragmentEntryLink.getConfiguration(),
				fragmentEntry.getConfiguration())) {

			fragmentEntryLink.setConfiguration(
				fragmentEntry.getConfiguration());

			modified = true;
		}

		String html = _replaceResources(fragmentEntry, fragmentEntry.getHtml());

		if (!Objects.equals(fragmentEntryLink.getHtml(), html)) {
			JSONObject editableValuesJSONObject = _jsonFactory.createJSONObject(
				fragmentEntryLink.getEditableValues());

			fragmentEntryLink.setHtml(html);

			FragmentEntryLink clonedFragmentEntryLink = MVCCModel.scratchClone(
				fragmentEntryLink);

			fragmentEntryLink.setEditableValues(
				_fragmentEntryProcessorRegistry.mergeDefaultEditableValues(
					clonedFragmentEntryLink.getConfigurationJSONObject(),
					editableValuesJSONObject,
					_getProcessedHTML(
						ServerDetector.isJBoss() || ServerDetector.isWildfly(),
						clonedFragmentEntryLink,
						ServiceContextThreadLocal.getServiceContext())));

			modified = true;
		}

		if (!Objects.equals(
				fragmentEntryLink.getCss(), fragmentEntry.getCss())) {

			fragmentEntryLink.setCss(fragmentEntry.getCss());

			modified = true;
		}

		if (!Objects.equals(fragmentEntryLink.getJs(), fragmentEntry.getJs())) {
			fragmentEntryLink.setJs(fragmentEntry.getJs());

			modified = true;
		}

		if (fragmentEntryLink.getType() != fragmentEntry.getType()) {
			fragmentEntryLink.setType(fragmentEntry.getType());

			modified = true;
		}

		fragmentEntryLink.setLastPropagationDate(new Date());

		fragmentEntryLink = fragmentEntryLinkPersistence.update(
			fragmentEntryLink);

		if (modified) {
			try (SafeCloseable safeCloseable1 =
					CheckNoninstanceablePortletThreadLocal.
						setCheckNoninstanceablePortletWithSafeCloseable(true);
				SafeCloseable safeCloseable2 =
					UpdateLayoutStatusThreadLocal.
						setUpdateLayoutStatusWithSafeCloseable(false)) {

				_updateFragmentEntryLinkLayout(fragmentEntryLink);

				for (FragmentEntryLinkListener fragmentEntryLinkListener :
						_fragmentEntryLinkListenerRegistry.
							getFragmentEntryLinkListeners()) {

					fragmentEntryLinkListener.
						onUpdateFragmentEntryLinkConfigurationValues(
							fragmentEntryLink);
				}
			}
		}
	}

	@Override
	public void updateLatestChanges(long fragmentEntryLinkId)
		throws PortalException {

		FragmentEntryLink fragmentEntryLink =
			fragmentEntryLinkPersistence.findByPrimaryKey(fragmentEntryLinkId);

		FragmentEntry fragmentEntry = fragmentEntryLink.fetchFragmentEntry();

		if (fragmentEntry == null) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Unable to propagate fragment entry link " +
						fragmentEntryLinkId +
							" because its fragment entry is missing");
			}

			return;
		}

		updateLatestChanges(
			_fragmentEntryPersistence.findByPrimaryKey(
				fragmentEntry.getFragmentEntryId()),
			fragmentEntryLink);
	}

	private void _checkUnlockedLayout(long plid, long userId)
		throws PortalException {

		if (!CheckUnlockedLayoutThreadLocal.isCheckUnlockedLayout()) {
			return;
		}

		Layout layout = _layoutLocalService.fetchLayout(plid);

		if ((layout != null) && !layout.isUnlocked(Constants.EDIT, userId)) {
			throw new LockedLayoutException();
		}
	}

	private FragmentEntry _fetchFragmentEntry(
			String fragmentEntryERC, String fragmentEntryScopeERC, long groupId,
			String rendererKey)
		throws PortalException {

		if (Validator.isNotNull(fragmentEntryERC)) {
			Group group = _groupLocalService.getGroup(groupId);

			Long fragmentEntryGroupId = ScopeUtil.getItemGroupId(
				group.getCompanyId(), fragmentEntryScopeERC, groupId);

			if (fragmentEntryGroupId != null) {
				FragmentEntry fragmentEntry =
					_fragmentEntryPersistence.fetchByERC_G_Head(
						fragmentEntryERC, fragmentEntryGroupId, true);

				if (fragmentEntry != null) {
					return fragmentEntry;
				}
			}
		}

		if (Validator.isNull(rendererKey)) {
			return null;
		}

		return FragmentCollectionContributorRegistryUtil.getFragmentEntry(
			rendererKey);
	}

	private Predicate _getAllFragmentEntryLinksByFragmentEntryPredicate(
			FragmentEntry fragmentEntry)
		throws PortalException {

		return FragmentEntryLinkTable.INSTANCE.companyId.eq(
			fragmentEntry.getCompanyId()
		).and(
			FragmentEntryLinkTable.INSTANCE.fragmentEntryERC.eq(
				fragmentEntry.getExternalReferenceCode())
		).and(
			_getFragmentEntryScopePredicate(
				_groupLocalService.getGroup(fragmentEntry.getGroupId()))
		).and(
			FragmentEntryLinkTable.INSTANCE.deleted.eq(false)
		);
	}

	private Predicate _getAllLayoutFragmentEntryLinksByFragmentEntryPredicate(
			FragmentEntry fragmentEntry)
		throws PortalException {

		return _getAllFragmentEntryLinksByFragmentEntryPredicate(
			fragmentEntry
		).and(
			FragmentEntryLinkTable.INSTANCE.plid.notIn(_getPlidsDSLQuery(null))
		);
	}

	private Predicate
			_getAllLayoutPageTemplateFragmentEntryLinksByFragmentEntryPredicate(
				FragmentEntry fragmentEntry, int layoutPageTemplateType)
		throws PortalException {

		return _getAllFragmentEntryLinksByFragmentEntryPredicate(
			fragmentEntry
		).and(
			FragmentEntryLinkTable.INSTANCE.plid.in(
				_getPlidsDSLQuery(
					LayoutPageTemplateEntryTable.INSTANCE.type.eq(
						layoutPageTemplateType)))
		);
	}

	private int _getFragmentEntryLinksClassPKsCount(Predicate predicate) {
		return fragmentEntryLinkPersistence.dslQueryCount(
			DSLQueryFactoryUtil.count(
			).from(
				DSLQueryFactoryUtil.selectDistinct(
					FragmentEntryLinkTable.INSTANCE.classPK
				).from(
					FragmentEntryLinkTable.INSTANCE
				).where(
					predicate
				).as(
					"tempFragmentEntryLinkTable"
				)
			));
	}

	private int _getFragmentEntryLinksPlidsCount(Predicate predicate) {
		return fragmentEntryLinkPersistence.dslQueryCount(
			DSLQueryFactoryUtil.countDistinct(
				FragmentEntryLinkTable.INSTANCE.plid
			).from(
				FragmentEntryLinkTable.INSTANCE
			).where(
				predicate
			));
	}

	private Predicate _getFragmentEntryScopePredicate(Group group)
		throws PortalException {

		Predicate emptyScopePredicate = Predicate.withParentheses(
			FragmentEntryLinkTable.INSTANCE.fragmentEntryScopeERC.isNull(
			).and(
				FragmentEntryLinkTable.INSTANCE.groupId.eq(group.getGroupId())
			));

		if (!group.isDepot()) {
			return Predicate.withParentheses(
				FragmentEntryLinkTable.INSTANCE.fragmentEntryScopeERC.eq(
					group.getExternalReferenceCode()
				).or(
					emptyScopePredicate
				));
		}

		Long[] connectedSiteGroupIds = TransformUtil.transformToArray(
			_depotEntryGroupRelLocalService.getDepotEntryGroupRels(
				_depotEntryLocalService.getGroupDepotEntry(group.getGroupId())),
			DepotEntryGroupRel::getToGroupId, Long.class);

		if (ArrayUtil.isEmpty(connectedSiteGroupIds)) {
			return emptyScopePredicate;
		}

		return Predicate.withParentheses(
			Predicate.withParentheses(
				FragmentEntryLinkTable.INSTANCE.fragmentEntryScopeERC.eq(
					group.getExternalReferenceCode()
				).and(
					FragmentEntryLinkTable.INSTANCE.groupId.in(
						connectedSiteGroupIds)
				)
			).or(
				emptyScopePredicate
			));
	}

	private Predicate _getGroupPredicate(long groupId, Predicate predicate) {
		return FragmentEntryLinkTable.INSTANCE.groupId.eq(
			groupId
		).and(
			predicate
		);
	}

	private Predicate _getLatestFragmentEntryLinkPredicate(
		Predicate predicate) {

		return FragmentEntryLinkTable.INSTANCE.fragmentEntryLinkId.in(
			DSLQueryFactoryUtil.select(
				DSLFunctionFactoryUtil.max(
					FragmentEntryLinkTable.INSTANCE.fragmentEntryLinkId)
			).from(
				FragmentEntryLinkTable.INSTANCE
			).where(
				predicate
			).groupBy(
				FragmentEntryLinkTable.INSTANCE.plid
			));
	}

	private List<FragmentEntryLink> _getLatestFragmentEntryLinks(
		Predicate predicate, int start, int end,
		OrderByComparator<FragmentEntryLink> orderByComparator) {

		return fragmentEntryLinkPersistence.dslQuery(
			DSLQueryFactoryUtil.select(
				FragmentEntryLinkTable.INSTANCE
			).from(
				FragmentEntryLinkTable.INSTANCE
			).where(
				_getLatestFragmentEntryLinkPredicate(predicate)
			).orderBy(
				_getOrderByStepLimitStepFunction(orderByComparator)
			).limit(
				start, end
			));
	}

	private Function<OrderByStep, LimitStep> _getOrderByStepLimitStepFunction(
		OrderByComparator<FragmentEntryLink> orderByComparator) {

		return orderByStep -> {
			if (orderByComparator == null) {
				return orderByStep.orderBy(
					FragmentEntryLinkTable.INSTANCE.lastPropagationDate.
						descending());
			}

			return orderByStep.orderBy(
				FragmentEntryLinkTable.INSTANCE, orderByComparator);
		};
	}

	private DSLQuery _getPlidsDSLQuery(Predicate predicate) {
		return DSLQueryFactoryUtil.select(
			LayoutTable.INSTANCE.plid
		).from(
			LayoutTable.INSTANCE
		).innerJoinON(
			LayoutPageTemplateEntryTable.INSTANCE,
			LayoutTable.INSTANCE.plid.eq(
				LayoutPageTemplateEntryTable.INSTANCE.plid
			).or(
				LayoutTable.INSTANCE.classPK.eq(
					LayoutPageTemplateEntryTable.INSTANCE.plid)
			)
		).where(
			predicate
		);
	}

	private String _getProcessedHTML(
			boolean disablePortletRender, FragmentEntryLink fragmentEntryLink,
			ServiceContext serviceContext)
		throws PortalException {

		if (serviceContext == null) {
			return fragmentEntryLink.getHtml();
		}

		HttpServletRequest httpServletRequest = serviceContext.getRequest();

		ThemeDisplay themeDisplay = serviceContext.getThemeDisplay();

		if ((httpServletRequest == null) && (themeDisplay != null)) {
			httpServletRequest = themeDisplay.getRequest();
		}

		HttpServletResponse httpServletResponse = serviceContext.getResponse();

		if ((httpServletResponse == null) && (themeDisplay != null)) {
			httpServletResponse = themeDisplay.getResponse();
		}

		if ((httpServletRequest == null) || (httpServletResponse == null)) {
			return fragmentEntryLink.getHtml();
		}

		DefaultFragmentEntryProcessorContext
			defaultFragmentEntryProcessorContext =
				new DefaultFragmentEntryProcessorContext(
					fragmentEntryLink.getCompanyId(), httpServletRequest,
					httpServletResponse, LocaleUtil.getMostRelevantLocale(),
					FragmentEntryLinkConstants.EDIT,
					fragmentEntryLink.getGroupId());

		defaultFragmentEntryProcessorContext.setDisablePortletRender(
			disablePortletRender);

		return _fragmentEntryProcessorRegistry.processFragmentEntryLinkHTML(
			_jsonFactory.createJSONObject(), fragmentEntryLink,
			defaultFragmentEntryProcessorContext);
	}

	private boolean _isValidFragmentEntry(
		FragmentEntry fragmentEntry, FragmentEntryLink fragmentEntryLink) {

		FragmentEntry fragmentEntryLinkFragmentEntry =
			fragmentEntryLink.fetchFragmentEntry();

		if ((fragmentEntryLinkFragmentEntry != null) &&
			(fragmentEntry.getFragmentEntryId() ==
				fragmentEntryLinkFragmentEntry.getFragmentEntryId())) {

			return true;
		}

		if ((fragmentEntryLinkFragmentEntry == null) &&
			Validator.isNotNull(fragmentEntryLink.getFragmentEntryERC())) {

			return false;
		}

		return Objects.equals(
			fragmentEntry.getFragmentEntryKey(),
			fragmentEntryLink.getRendererKey());
	}

	private String _replaceResources(FragmentEntry fragmentEntry, String html)
		throws PortalException {

		if (fragmentEntry == null) {
			return html;
		}

		FragmentCollection fragmentCollection =
			_fragmentCollectionPersistence.fetchByPrimaryKey(
				fragmentEntry.getFragmentCollectionId());

		Matcher matcher = _pattern.matcher(html);

		while (matcher.find()) {
			FileEntry fileEntry = fragmentCollection.getResource(
				matcher.group(1));

			String fileEntryURL = StringPool.BLANK;

			if (fileEntry != null) {
				fileEntryURL = _dlURLHelper.getDownloadURL(
					fileEntry, fileEntry.getFileVersion(), null,
					StringPool.BLANK, false, false, false);
			}

			html = StringUtil.replace(html, matcher.group(), fileEntryURL);
		}

		return html;
	}

	private void _updateFragmentEntryLinkLayout(
		FragmentEntryLink fragmentEntryLink) {

		Layout layout = _layoutLocalService.fetchLayout(
			fragmentEntryLink.getPlid());

		if (layout == null) {
			return;
		}

		layout.setModifiedDate(new Date());

		_layoutLocalService.updateLayout(layout);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		FragmentEntryLinkLocalServiceImpl.class);

	private static final Pattern _pattern = Pattern.compile(
		"\\[resources:(.+?)\\]");

	@Reference
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Reference
	private DepotEntryLocalService _depotEntryLocalService;

	@Reference
	private DLURLHelper _dlURLHelper;

	@Reference
	private FragmentCollectionPersistence _fragmentCollectionPersistence;

	@Reference
	private FragmentEntryLinkListenerRegistry
		_fragmentEntryLinkListenerRegistry;

	@Reference
	private FragmentEntryPersistence _fragmentEntryPersistence;

	@Reference
	private FragmentEntryProcessorRegistry _fragmentEntryProcessorRegistry;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private Portal _portal;

	@Reference
	private PortletPreferencesLocalService _portletPreferencesLocalService;

	@Reference
	private UserLocalService _userLocalService;

}