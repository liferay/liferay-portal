/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.internal.service;

import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetTagLocalService;
import com.liferay.client.extension.model.ClientExtensionEntryRel;
import com.liferay.client.extension.service.ClientExtensionEntryRelLocalService;
import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.fragment.cache.FragmentEntryLinkCache;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.processor.PortletRegistry;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.friendly.url.constants.FriendlyURLEntryConstants;
import com.liferay.friendly.url.model.FriendlyURLEntry;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.layout.constants.LayoutTypeSettingsConstants;
import com.liferay.layout.content.creator.LayoutContentVersionCreator;
import com.liferay.layout.friendly.url.LayoutFriendlyURLEntryHelper;
import com.liferay.layout.model.LayoutClassedModelUsage;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRelElementVariation;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelElementVariationLocalService;
import com.liferay.layout.page.template.util.CheckUnlockedLayoutThreadLocal;
import com.liferay.layout.seo.model.LayoutSEOEntry;
import com.liferay.layout.seo.service.LayoutSEOEntryLocalService;
import com.liferay.layout.service.LayoutClassedModelUsageLocalService;
import com.liferay.layout.util.structure.DeletedLayoutStructureItem;
import com.liferay.layout.util.structure.FragmentStyledLayoutStructureItem;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.layout.util.structure.LayoutStructureItem;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.comment.CommentManager;
import com.liferay.portal.kernel.exception.LockedLayoutException;
import com.liferay.portal.kernel.exception.NoSuchLayoutException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Image;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.model.PortletPreferences;
import com.liferay.portal.kernel.model.PortletPreferencesIds;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactory;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactoryUtil;
import com.liferay.portal.kernel.security.auth.GuestOrUserUtil;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ImageLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.ServiceWrapper;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.PortletPermissionUtil;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.TransactionConfig;
import com.liferay.portal.kernel.transaction.TransactionInvokerUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.CopyLayoutThreadLocal;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.ScopeUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.uuid.PortalUUIDUtil;
import com.liferay.portlet.exportimport.staging.StagingAdvicesThreadLocal;
import com.liferay.segments.constants.SegmentsExperienceConstants;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.model.SegmentsExperienceAudienceEntryRel;
import com.liferay.segments.model.SegmentsExperienceModel;
import com.liferay.segments.service.SegmentsExperienceAudienceEntryRelLocalService;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.sites.kernel.util.Sites;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Alejandro Tardín
 */
@Component(service = ServiceWrapper.class)
public class LayoutLocalServiceWrapper
	extends com.liferay.portal.kernel.service.LayoutLocalServiceWrapper {

	@Override
	public Layout copyLayoutContent(Layout sourceLayout, Layout targetLayout)
		throws Exception {

		List<SegmentsExperience> segmentsExperiences =
			_segmentsExperienceLocalService.getSegmentsExperiences(
				sourceLayout.getGroupId(), sourceLayout.getPlid());

		long[] sourceSegmentsExperiencesIds =
			TransformUtil.transformToLongArray(
				segmentsExperiences,
				SegmentsExperienceModel::getSegmentsExperienceId);

		long[] targetSegmentsExperiencesIds =
			TransformUtil.transformToLongArray(
				segmentsExperiences,
				segmentsExperience -> {
					SegmentsExperience targetSegmentsExperience =
						_segmentsExperienceLocalService.fetchSegmentsExperience(
							targetLayout.getGroupId(),
							segmentsExperience.getSegmentsExperienceKey(),
							targetLayout.getPlid());

					if (targetSegmentsExperience == null) {
						return null;
					}

					return targetSegmentsExperience.getSegmentsExperienceId();
				});

		Layout layout = _copyLayoutContent(
			false, sourceLayout, sourceSegmentsExperiencesIds, targetLayout,
			targetSegmentsExperiencesIds);

		if ((sourceLayout.getClassPK() == targetLayout.getPlid()) &&
			(sourceLayout.getLaunchSetId() == 0)) {

			_createLayoutContentVersion(sourceLayout);
		}

		return layout;
	}

	@Override
	public Layout copyLayoutContent(
			long sourceSegmentsExperienceId, Layout sourceLayout,
			long targetSegmentsExperienceId, Layout targetLayout)
		throws Exception {

		return _copyLayoutContent(
			true, sourceLayout, new long[] {sourceSegmentsExperienceId},
			targetLayout, new long[] {targetSegmentsExperienceId});
	}

	@Override
	public Layout fetchLayoutByFriendlyURL(
		long groupId, boolean privateLayout, String friendlyURL) {

		Layout layout = super.fetchLayoutByFriendlyURL(
			groupId, privateLayout, friendlyURL);

		if (layout != null) {
			return layout;
		}

		return _fetchLayoutByFriendlyURL(groupId, privateLayout, friendlyURL);
	}

	@Override
	public Layout getFriendlyURLLayout(
			long groupId, boolean privateLayout, String friendlyURL)
		throws PortalException {

		try {
			return super.getFriendlyURLLayout(
				groupId, privateLayout, friendlyURL);
		}
		catch (NoSuchLayoutException noSuchLayoutException) {
			Layout layout = _fetchLayoutByFriendlyURL(
				groupId, privateLayout, friendlyURL);

			if (layout != null) {
				return layout;
			}

			throw noSuchLayoutException;
		}
	}

	@Override
	public void updateLayoutContent(
			String data, Layout layout, long segmentsExperienceId)
		throws Exception {

		boolean copyLayout = CopyLayoutThreadLocal.isCopyLayout();

		ServiceContext currentServiceContext =
			ServiceContextThreadLocal.getServiceContext();

		boolean pushedServiceContext = false;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					layout.getCtCollectionId())) {

			CopyLayoutThreadLocal.setCopyLayout(true);

			User user = _getUser(0, 0, currentServiceContext);

			if ((currentServiceContext == null) ||
				(currentServiceContext.getUserId() != user.getUserId())) {

				ServiceContext serviceContext = new ServiceContext();

				serviceContext.setCompanyId(layout.getCompanyId());
				serviceContext.setUserId(user.getUserId());

				ServiceContextThreadLocal.pushServiceContext(serviceContext);

				pushedServiceContext = true;
			}

			TransactionInvokerUtil.invoke(
				_transactionConfig,
				() -> {
					LayoutPageTemplateStructure layoutPageTemplateStructure =
						_layoutPageTemplateStructureLocalService.
							fetchLayoutPageTemplateStructure(
								layout.getGroupId(), layout.getPlid());

					String oldData = layoutPageTemplateStructure.getData(
						segmentsExperienceId);

					_layoutPageTemplateStructureLocalService.
						updateLayoutPageTemplateStructureData(
							user.getUserId(), layout.getGroupId(),
							layout.getPlid(), segmentsExperienceId, data);

					_deleteOrphanFragmentEntryLinks(layout, data, oldData);

					return null;
				});
		}
		catch (Throwable throwable) {
			if (_log.isDebugEnabled()) {
				_log.debug(throwable);
			}

			throw new Exception(throwable);
		}
		finally {
			CopyLayoutThreadLocal.setCopyLayout(copyLayout);

			if (pushedServiceContext) {
				ServiceContextThreadLocal.popServiceContext();
			}
		}
	}

	private void _cleanDeletedSegmentsExperiences(
			Map<Long, Long> segmentsExperienceIdsMap, Layout targetLayout)
		throws Exception {

		List<SegmentsExperience> targetSegmentsExperiences =
			_segmentsExperienceLocalService.getSegmentsExperiences(
				targetLayout.getGroupId(), targetLayout.getPlid());

		for (SegmentsExperience targetSegmentsExperience :
				targetSegmentsExperiences) {

			if (segmentsExperienceIdsMap.containsValue(
					targetSegmentsExperience.getSegmentsExperienceId())) {

				continue;
			}

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				targetSegmentsExperience.getSegmentsExperienceId());
		}
	}

	private void _copyAssetCategoryIdsAndAssetTagNames(
			Layout sourceLayout, Layout targetLayout, long userId)
		throws Exception {

		if (sourceLayout.isDraftLayout() || targetLayout.isDraftLayout()) {
			return;
		}

		updateAsset(
			userId, targetLayout,
			_assetCategoryLocalService.getCategoryIds(
				Layout.class.getName(), sourceLayout.getPlid()),
			_assetTagLocalService.getTagNames(
				Layout.class.getName(), sourceLayout.getPlid()));
	}

	private void _copyLayoutClassedModelUsages(
		Layout sourceLayout, long[] sourceSegmentsExperiencesIds,
		Layout targetLayout) {

		long[] classNameIds = {
			_portal.getClassNameId(FragmentEntryLink.class.getName()),
			_portal.getClassNameId(LayoutPageTemplateStructure.class.getName())
		};

		Set<String> orphanedPortletIds = _getOrphanedPortletIds(
			sourceLayout, sourceSegmentsExperiencesIds);
		List<LayoutClassedModelUsage> sourceLayoutLayoutClassedModelUsages =
			_layoutClassedModelUsageLocalService.
				getLayoutClassedModelUsagesByPlid(sourceLayout.getPlid());

		if (!orphanedPortletIds.isEmpty()) {
			long portletClassNameId = _portal.getClassNameId(Portlet.class);

			sourceLayoutLayoutClassedModelUsages = ListUtil.filter(
				sourceLayoutLayoutClassedModelUsages,
				layoutClassedModelUsage ->
					(layoutClassedModelUsage.getContainerType() !=
						portletClassNameId) ||
					!orphanedPortletIds.contains(
						layoutClassedModelUsage.getContainerKey()));
		}

		_deleteLayoutClassedModelUsages(
			classNameIds, sourceLayoutLayoutClassedModelUsages, targetLayout);

		List<LayoutClassedModelUsage> targetLayoutLayoutClassedModelUsages =
			_layoutClassedModelUsageLocalService.
				getLayoutClassedModelUsagesByPlid(targetLayout.getPlid());

		for (LayoutClassedModelUsage sourceLayoutLayoutClassedModelUsage :
				sourceLayoutLayoutClassedModelUsages) {

			if (ArrayUtil.contains(
					classNameIds,
					sourceLayoutLayoutClassedModelUsage.getContainerType()) ||
				_hasLayoutClassedModelUsage(
					targetLayoutLayoutClassedModelUsages,
					sourceLayoutLayoutClassedModelUsage)) {

				continue;
			}

			_layoutClassedModelUsageLocalService.addLayoutClassedModelUsage(
				sourceLayoutLayoutClassedModelUsage.getGroupId(),
				sourceLayoutLayoutClassedModelUsage.
					getClassExternalReferenceCode(),
				sourceLayoutLayoutClassedModelUsage.getClassNameId(),
				sourceLayoutLayoutClassedModelUsage.getClassPK(),
				sourceLayoutLayoutClassedModelUsage.getContainerKey(),
				sourceLayoutLayoutClassedModelUsage.getContainerType(),
				targetLayout.getPlid(),
				ServiceContextThreadLocal.getServiceContext());
		}
	}

	private Layout _copyLayoutContent(
			boolean copySegmentsExperience, Layout sourceLayout,
			long[] sourceSegmentsExperiencesIds, Layout targetLayout,
			long[] targetSegmentsExperiencesIds)
		throws Exception {

		boolean copyLayout = CopyLayoutThreadLocal.isCopyLayout();

		ServiceContext currentServiceContext =
			ServiceContextThreadLocal.getServiceContext();

		boolean pushedServiceContext = false;

		long ctCollectionId = sourceLayout.getCtCollectionId();

		if (ctCollectionId == 0) {
			ctCollectionId = targetLayout.getCtCollectionId();
		}

		if (ctCollectionId == 0) {
			ctCollectionId = CTCollectionThreadLocal.getCTCollectionId();
		}

		User principalUser = _userLocalService.fetchUser(
			PrincipalThreadLocal.getUserId());

		if ((principalUser == null) || principalUser.isGuestUser() ||
			(principalUser.getCompanyId() != targetLayout.getCompanyId())) {

			principalUser = null;
		}

		boolean checkUnlockedLayout =
			CheckUnlockedLayoutThreadLocal.isCheckUnlockedLayout();

		try (SafeCloseable safeCloseable1 =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollectionId);
			SafeCloseable safeCloseable2 =
				CheckUnlockedLayoutThreadLocal.
					setCheckUnlockedLayoutWithSafeCloseable(
						checkUnlockedLayout && (principalUser == null))) {

			if (checkUnlockedLayout && (principalUser != null) &&
				!targetLayout.isUnlocked(
					Constants.EDIT, principalUser.getUserId())) {

				throw new LockedLayoutException();
			}

			CopyLayoutThreadLocal.setCopyLayout(true);

			User user = _getUser(
				sourceLayout.getUserId(), targetLayout.getUserId(),
				currentServiceContext);

			if ((currentServiceContext == null) ||
				(currentServiceContext.getUserId() != user.getUserId())) {

				ServiceContext serviceContext = new ServiceContext();

				serviceContext.setCompanyId(targetLayout.getCompanyId());
				serviceContext.setUserId(user.getUserId());

				ServiceContextThreadLocal.pushServiceContext(serviceContext);

				pushedServiceContext = true;
			}

			return TransactionInvokerUtil.invoke(
				_transactionConfig,
				new CopyLayoutCallable(
					copySegmentsExperience, sourceLayout,
					sourceSegmentsExperiencesIds, targetLayout,
					targetSegmentsExperiencesIds, user));
		}
		catch (Throwable throwable) {
			if (_log.isDebugEnabled()) {
				_log.debug(throwable);
			}

			throw new Exception(throwable);
		}
		finally {
			CopyLayoutThreadLocal.setCopyLayout(copyLayout);

			if (pushedServiceContext) {
				ServiceContextThreadLocal.popServiceContext();
			}
		}
	}

	private void _copyLayoutPageTemplateStructure(
			Map<String, String> instanceIdsMap, boolean masterLayoutCopy,
			Layout sourceLayout, long[] sourceSegmentsExperiencesIds,
			Layout targetLayout, long[] targetSegmentsExperiencesIds, User user)
		throws Exception {

		Map<Long, FragmentEntryLink> fragmentEntryLinksMap =
			_getFragmentEntryLinksMap(
				sourceLayout, sourceSegmentsExperiencesIds, targetLayout);
		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					sourceLayout.getGroupId(), sourceLayout.getPlid());
		Set<Long> targetFragmentEntryLinkIds = _getTargetFragmentEntryLinkIds(
			targetSegmentsExperiencesIds, targetLayout);

		LayoutPageTemplateStructure targetLayoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					targetLayout.getGroupId(), targetLayout.getPlid());

		if (targetLayoutPageTemplateStructure == null) {
			long targetDefaultSegmentsExperienceId =
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(targetLayout.getPlid());

			if (targetDefaultSegmentsExperienceId ==
					SegmentsExperienceConstants.ID_DEFAULT) {

				SegmentsExperience defaultSegmentsExperience =
					_segmentsExperienceLocalService.
						addDefaultSegmentsExperience(
							targetLayout.getExternalReferenceCode() +
								LayoutConstants.
									EXTERNAL_REFERENCE_CODE_SUFFIX_DEFAULT,
							user.getUserId(), targetLayout.getPlid(),
							ServiceContextThreadLocal.getServiceContext());

				targetDefaultSegmentsExperienceId =
					defaultSegmentsExperience.getSegmentsExperienceId();
			}

			_layoutPageTemplateStructureLocalService.
				addLayoutPageTemplateStructure(
					user.getUserId(), targetLayout.getGroupId(),
					targetLayout.getPlid(), targetDefaultSegmentsExperienceId,
					null, ServiceContextThreadLocal.getServiceContext());
		}

		Map<Long, Long> segmentsExperienceIdsMap = _getSegmentsExperienceIds(
			sourceSegmentsExperiencesIds, targetLayout, user);

		_cleanDeletedSegmentsExperiences(
			segmentsExperienceIdsMap, targetLayout);

		for (Map.Entry<Long, Long> entry :
				segmentsExperienceIdsMap.entrySet()) {

			String data = layoutPageTemplateStructure.getData(entry.getKey());

			if (Validator.isNull(data)) {
				_segmentsExperienceLocalService.deleteSegmentsExperience(
					entry.getKey());

				continue;
			}

			JSONObject dataJSONObject = _processDataJSONObject(
				instanceIdsMap, LayoutStructure.of(data), masterLayoutCopy,
				sourceLayout, fragmentEntryLinksMap, targetLayout,
				targetFragmentEntryLinkIds, entry.getValue(), user);

			_layoutPageTemplateStructureLocalService.
				updateLayoutPageTemplateStructureData(
					user.getUserId(), targetLayout.getGroupId(),
					targetLayout.getPlid(), entry.getValue(),
					dataJSONObject.toString());

			SegmentsExperience targetSegmentsExperience =
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					entry.getValue());

			SegmentsExperience sourceSegmentsExperience =
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					entry.getKey());

			if (targetSegmentsExperience.getPriority() ==
					sourceSegmentsExperience.getPriority()) {

				continue;
			}

			targetSegmentsExperience.setPriority(
				sourceSegmentsExperience.getPriority());

			_segmentsExperienceLocalService.updateSegmentsExperience(
				targetSegmentsExperience);
		}

		_fragmentEntryLinkLocalService.deleteFragmentEntryLinks(
			ArrayUtil.toLongArray(targetFragmentEntryLinkIds));
	}

	private void _copyLayoutPageTemplateStructureFromSegmentsExperience(
			Map<String, String> instanceIdsMap, boolean masterLayoutCopy,
			Layout sourceLayout, long sourceSegmentsExperienceId,
			Layout targetLayout, long targetSegmentsExperienceId, User user)
		throws Exception {

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					sourceLayout.getGroupId(), sourceLayout.getPlid());

		String data = layoutPageTemplateStructure.getData(
			sourceSegmentsExperienceId);

		if (Validator.isNull(data)) {
			return;
		}

		_updateLayoutPageTemplateStructureData(
			data, instanceIdsMap, masterLayoutCopy, sourceLayout,
			sourceSegmentsExperienceId, targetLayout,
			targetSegmentsExperienceId, user);
	}

	private void _copyLayoutPageTemplateStructureRelElementVariations(
			Layout sourceLayout, Layout targetLayout, User user)
		throws Exception {

		for (LayoutPageTemplateStructureRelElementVariation
				targetLayoutPageTemplateStructureRelElementVariation :
					_layoutPageTemplateStructureRelElementVariationLocalService.
						getLayoutPageTemplateStructureRelElementVariations(
							targetLayout.getPlid())) {

			_layoutPageTemplateStructureRelElementVariationLocalService.
				deleteLayoutPageTemplateStructureRelElementVariation(
					targetLayoutPageTemplateStructureRelElementVariation.
						getExternalReferenceCode(),
					targetLayout.getGroupId());
		}

		for (LayoutPageTemplateStructureRelElementVariation
				sourceLayoutPageTemplateStructureRelElementVariation :
					_layoutPageTemplateStructureRelElementVariationLocalService.
						getLayoutPageTemplateStructureRelElementVariations(
							sourceLayout.getPlid())) {

			String segmentsExperienceERC = _getTargetSegmentsExperienceERC(
				sourceLayoutPageTemplateStructureRelElementVariation.
					getSegmentsExperienceERC(),
				sourceLayout, targetLayout);

			if (segmentsExperienceERC == null) {
				continue;
			}

			List<String> audienceEntryERCs =
				sourceLayoutPageTemplateStructureRelElementVariation.
					getAudienceEntryERCs();

			if (ListUtil.isEmpty(audienceEntryERCs)) {
				continue;
			}

			try {
				_layoutPageTemplateStructureRelElementVariationLocalService.
					addOrUpdateLayoutPageTemplateStructureRelElementVariation(
						PortalUUIDUtil.generate(), user.getUserId(),
						targetLayout.getGroupId(),
						sourceLayoutPageTemplateStructureRelElementVariation.
							isActive(),
						sourceLayoutPageTemplateStructureRelElementVariation.
							getHide(),
						sourceLayoutPageTemplateStructureRelElementVariation.
							getHtmlMap(),
						sourceLayoutPageTemplateStructureRelElementVariation.
							getJsMap(),
						sourceLayoutPageTemplateStructureRelElementVariation.
							getName(),
						targetLayout.getPlid(), segmentsExperienceERC,
						sourceLayoutPageTemplateStructureRelElementVariation.
							getTargetElement(),
						audienceEntryERCs.toArray(new String[0]),
						ServiceContextThreadLocal.getServiceContext());
			}
			catch (Exception exception) {
				if (_log.isWarnEnabled()) {
					String externalReferenceCode =
						sourceLayoutPageTemplateStructureRelElementVariation.
							getExternalReferenceCode();

					_log.warn(
						"Unable to copy element variation " +
							externalReferenceCode,
						exception);
				}
			}
		}
	}

	private void _copyLayoutSEOEntry(
			Layout sourceLayout, Layout targetLayout, long userId)
		throws Exception {

		if (sourceLayout.isDraftLayout() || targetLayout.isDraftLayout()) {
			return;
		}

		LayoutSEOEntry layoutSEOEntry =
			_layoutSEOEntryLocalService.fetchLayoutSEOEntry(
				sourceLayout.getGroupId(), sourceLayout.isPrivateLayout(),
				sourceLayout.getLayoutId());

		if (layoutSEOEntry == null) {
			LayoutSEOEntry targetLayoutSEOEntry =
				_layoutSEOEntryLocalService.fetchLayoutSEOEntry(
					targetLayout.getGroupId(), targetLayout.isPrivateLayout(),
					targetLayout.getLayoutId());

			if (targetLayoutSEOEntry != null) {
				_layoutSEOEntryLocalService.deleteLayoutSEOEntry(
					targetLayout.getGroupId(), targetLayout.isPrivateLayout(),
					targetLayout.getLayoutId());
			}

			return;
		}

		_layoutSEOEntryLocalService.copyLayoutSEOEntry(
			userId, targetLayout.getGroupId(), targetLayout.isPrivateLayout(),
			targetLayout.getLayoutId(), layoutSEOEntry,
			ServiceContextThreadLocal.getServiceContext());
	}

	private void _copyPortletPermissions(
			List<String> portletIds, Layout sourceLayout, Layout targetLayout)
		throws Exception {

		for (String portletId : portletIds) {
			String resourceName = PortletIdCodec.decodePortletName(portletId);
			String sourceResourcePrimKey = PortletPermissionUtil.getPrimaryKey(
				sourceLayout.getPlid(), portletId);

			List<ResourcePermission> sourceResourcePermissions =
				_resourcePermissionLocalService.getResourcePermissions(
					sourceLayout.getCompanyId(), resourceName,
					ResourceConstants.SCOPE_INDIVIDUAL, sourceResourcePrimKey);

			if (sourceResourcePermissions.isEmpty()) {
				continue;
			}

			List<Long> roleIds = TransformUtil.transform(
				ListUtil.filter(
					_roleLocalService.getGroupRelatedRoles(
						targetLayout.getGroupId()),
					role -> !Objects.equals(
						RoleConstants.ADMINISTRATOR, role.getName())),
				Role::getRoleId);
			String targetResourcePrimKey = PortletPermissionUtil.getPrimaryKey(
				targetLayout.getPlid(), portletId);

			for (ResourcePermission sourceResourcePermission :
					sourceResourcePermissions) {

				long roleId = sourceResourcePermission.getRoleId();

				if (!roleIds.contains(roleId)) {
					continue;
				}

				ResourcePermission targetResourcePermission =
					_resourcePermissionLocalService.fetchResourcePermission(
						targetLayout.getCompanyId(), resourceName,
						ResourceConstants.SCOPE_INDIVIDUAL,
						targetResourcePrimKey, roleId);

				if (targetResourcePermission == null) {
					targetResourcePermission =
						_resourcePermissionLocalService.
							createResourcePermission(
								_counterLocalService.increment(
									ResourcePermission.class.getName()));

					targetResourcePermission.setCompanyId(
						targetLayout.getCompanyId());
					targetResourcePermission.setName(resourceName);
					targetResourcePermission.setScope(
						ResourceConstants.SCOPE_INDIVIDUAL);
					targetResourcePermission.setPrimKey(targetResourcePrimKey);
					targetResourcePermission.setPrimKeyId(
						GetterUtil.getLong(targetResourcePrimKey));
					targetResourcePermission.setRoleId(roleId);
				}

				targetResourcePermission.setActionIds(
					sourceResourcePermission.getActionIds());
				targetResourcePermission.setViewActionId(
					sourceResourcePermission.isViewActionId());

				_resourcePermissionLocalService.updateResourcePermission(
					targetResourcePermission);
			}
		}
	}

	private void _copyPortletPreferences(
		Map<String, String> instanceIdsMap, boolean masterLayoutCopy,
		List<String> portletIds, Layout sourceLayout, Layout targetLayout) {

		boolean stagingAdvicesThreadLocalEnabled =
			StagingAdvicesThreadLocal.isEnabled();

		try {
			StagingAdvicesThreadLocal.setEnabled(false);

			for (String portletId : portletIds) {
				Portlet portlet = _portletLocalService.getPortletById(
					portletId);

				if ((portlet == null) || portlet.isUndeployedPortlet()) {
					continue;
				}

				PortletPreferencesIds portletPreferencesIds =
					_portletPreferencesFactory.getPortletPreferencesIds(
						sourceLayout.getCompanyId(), sourceLayout.getGroupId(),
						0, sourceLayout.getPlid(), portletId);

				jakarta.portlet.PortletPreferences jxPortletPreferences =
					_portletPreferencesLocalService.fetchPreferences(
						portletPreferencesIds);

				if (jxPortletPreferences == null) {
					continue;
				}

				String newPortletId = portletId;

				if (masterLayoutCopy && portlet.isInstanceable()) {
					String instanceId = instanceIdsMap.get(
						PortletIdCodec.decodeInstanceId(portletId));

					if (Validator.isNotNull(instanceId)) {
						newPortletId = PortletIdCodec.encode(
							portlet.getPortletName(), instanceId);
					}
				}

				PortletPreferences targetPortletPreferences =
					_portletPreferencesLocalService.fetchPortletPreferences(
						portletPreferencesIds.getOwnerId(),
						portletPreferencesIds.getOwnerType(),
						targetLayout.getPlid(), portletId);

				if (targetPortletPreferences != null) {
					_portletPreferencesLocalService.updatePreferences(
						targetPortletPreferences.getOwnerId(),
						targetPortletPreferences.getOwnerType(),
						targetPortletPreferences.getPlid(), newPortletId,
						jxPortletPreferences);
				}
				else {
					_portletPreferencesLocalService.addPortletPreferences(
						targetLayout.getCompanyId(),
						portletPreferencesIds.getOwnerId(),
						portletPreferencesIds.getOwnerType(),
						targetLayout.getPlid(), newPortletId, portlet,
						PortletPreferencesFactoryUtil.toXML(
							jxPortletPreferences));
				}
			}
		}
		finally {
			StagingAdvicesThreadLocal.setEnabled(
				stagingAdvicesThreadLocalEnabled);
		}
	}

	private void _copySegmentsExperienceAudienceEntryRels(
			Layout sourceLayout, Layout targetLayout, User user)
		throws Exception {

		for (SegmentsExperience sourceSegmentsExperience :
				_segmentsExperienceLocalService.getSegmentsExperiences(
					sourceLayout.getGroupId(), sourceLayout.getPlid())) {

			String segmentsExperienceERC = _getTargetSegmentsExperienceERC(
				sourceSegmentsExperience.getExternalReferenceCode(),
				sourceLayout, targetLayout);

			if (segmentsExperienceERC == null) {
				continue;
			}

			List<SegmentsExperienceAudienceEntryRel>
				segmentsExperienceAudienceEntryRels =
					_segmentsExperienceAudienceEntryRelLocalService.
						getSegmentsExperienceAudienceEntryRels(
							sourceLayout.getGroupId(),
							sourceSegmentsExperience.
								getExternalReferenceCode());

			_segmentsExperienceAudienceEntryRelLocalService.
				updateSegmentsExperienceAudienceEntryRels(
					user.getUserId(), targetLayout.getGroupId(),
					TransformUtil.transformToArray(
						segmentsExperienceAudienceEntryRels,
						SegmentsExperienceAudienceEntryRel::getAudienceEntryERC,
						String.class),
					segmentsExperienceERC);
		}
	}

	private void _createLayoutContentVersion(Layout sourceLayout) {
		LayoutContentVersionCreator layoutContentVersionCreator =
			_layoutContentVersionCreatorSnapshot.get();

		if (layoutContentVersionCreator == null) {
			if (_log.isDebugEnabled()) {
				_log.debug("Layout content version creator is null");
			}

			return;
		}

		layoutContentVersionCreator.createLayoutContentVersion(sourceLayout);
	}

	private void _deleteLayoutClassedModelUsages(
		long[] classNameIds,
		List<LayoutClassedModelUsage> sourceLayoutLayoutClassedModelUsages,
		Layout targetLayout) {

		for (LayoutClassedModelUsage targetLayoutClassedModelUsage :
				_layoutClassedModelUsageLocalService.
					getLayoutClassedModelUsagesByPlid(targetLayout.getPlid())) {

			if (ArrayUtil.contains(
					classNameIds,
					targetLayoutClassedModelUsage.getContainerType()) ||
				_hasLayoutClassedModelUsage(
					sourceLayoutLayoutClassedModelUsages,
					targetLayoutClassedModelUsage)) {

				continue;
			}

			_layoutClassedModelUsageLocalService.deleteLayoutClassedModelUsage(
				targetLayoutClassedModelUsage);
		}
	}

	private void _deleteOrphanFragmentEntryLinks(
		Layout layout, String newData, String oldData) {

		Set<Long> oldFragmentEntryLinkIds = _getFragmentEntryLinkIds(oldData);
		Set<Long> newFragmentEntryLinkIds = _getFragmentEntryLinkIds(newData);

		for (Long fragmentEntryLinkId : oldFragmentEntryLinkIds) {
			if (newFragmentEntryLinkIds.contains(fragmentEntryLinkId)) {
				continue;
			}

			FragmentEntryLink fragmentEntryLink =
				_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
					fragmentEntryLinkId);

			if ((fragmentEntryLink == null) ||
				(fragmentEntryLink.getPlid() != layout.getPlid())) {

				continue;
			}

			_fragmentEntryLinkLocalService.deleteFragmentEntryLink(
				fragmentEntryLink);
		}
	}

	private List<String> _deletePortletPermissions(
			Layout layout, long[] segmentsExperiencesIds)
		throws Exception {

		List<String> portletIds = _getLayoutPortletIds(
			layout, segmentsExperiencesIds);

		for (String portletId : portletIds) {
			_resourcePermissionLocalService.deleteResourcePermissions(
				layout.getCompanyId(),
				PortletIdCodec.decodePortletName(portletId),
				ResourceConstants.SCOPE_INDIVIDUAL,
				PortletPermissionUtil.getPrimaryKey(
					layout.getPlid(), portletId));
		}

		return portletIds;
	}

	private Layout _fetchLayoutByFriendlyURL(
		long groupId, boolean privateLayout, String friendlyURL) {

		FriendlyURLEntry friendlyURLEntry =
			_friendlyURLEntryLocalService.fetchFriendlyURLEntry(
				groupId,
				_layoutFriendlyURLEntryHelper.getClassNameId(privateLayout),
				FriendlyURLEntryConstants.
					FRIENDLY_URL_ENTRY_PARENT_CLASS_PK_DEFAULT,
				friendlyURL);

		if (friendlyURLEntry == null) {
			return null;
		}

		Layout layout = fetchLayout(friendlyURLEntry.getClassPK());

		if (layout != null) {
			return layout;
		}

		return null;
	}

	private FragmentEntryLink _fetchTargetLayoutFragmentEntryLink(
		Layout sourceLayout, FragmentEntryLink sourceLayoutFragmentEntryLink,
		Layout targetLayout) {

		if ((targetLayout.getLaunchSetId() == 0) &&
			((sourceLayout.getPlid() == targetLayout.getClassPK()) ||
			 ((sourceLayout.getClassPK() == targetLayout.getClassPK()) &&
			  (sourceLayout.getLaunchSetId() > 0)))) {

			String originalFragmentEntryLinkERC =
				sourceLayoutFragmentEntryLink.getOriginalFragmentEntryLinkERC();

			if (Validator.isNull(originalFragmentEntryLinkERC)) {
				return null;
			}

			return _fragmentEntryLinkLocalService.
				fetchFragmentEntryLinkByExternalReferenceCode(
					originalFragmentEntryLinkERC, targetLayout.getGroupId());
		}

		return _fragmentEntryLinkLocalService.fetchFragmentEntryLink(
			targetLayout.getGroupId(),
			sourceLayoutFragmentEntryLink.getExternalReferenceCode(),
			targetLayout.getPlid());
	}

	private Set<Long> _getFragmentEntryLinkIds(String data) {
		if (Validator.isNull(data)) {
			return Collections.emptySet();
		}

		LayoutStructure layoutStructure = LayoutStructure.of(data);

		Map<Long, LayoutStructureItem> fragmentLayoutStructureItems =
			layoutStructure.getFragmentLayoutStructureItems();

		return fragmentLayoutStructureItems.keySet();
	}

	private Map<Long, FragmentEntryLink> _getFragmentEntryLinksMap(
		Layout sourceLayout, long[] sourceSegmentsExperiencesIds,
		Layout targetLayout) {

		Map<Long, FragmentEntryLink> fragmentEntryLinksMap = new HashMap<>();

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.
					getFragmentEntryLinksBySegmentsExperienceId(
						sourceLayout.getGroupId(), sourceSegmentsExperiencesIds,
						sourceLayout.getPlid())) {

			if (fragmentEntryLink.isDeleted()) {
				FragmentEntryLink targetLayoutFragmentEntryLink =
					_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
						targetLayout.getGroupId(),
						fragmentEntryLink.getExternalReferenceCode(),
						targetLayout.getPlid());

				if (targetLayoutFragmentEntryLink != null) {
					_fragmentEntryLinkLocalService.deleteFragmentEntryLink(
						targetLayoutFragmentEntryLink);
				}

				continue;
			}

			fragmentEntryLinksMap.put(
				fragmentEntryLink.getFragmentEntryLinkId(), fragmentEntryLink);
		}

		return fragmentEntryLinksMap;
	}

	private List<String> _getLayoutPortletIds(
		Layout layout, long[] segmentsExperiencesIds) {

		List<String> layoutPortletIds = new ArrayList<>();

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.
					getFragmentEntryLinksBySegmentsExperienceId(
						layout.getGroupId(), segmentsExperiencesIds,
						layout.getPlid(), false)) {

			layoutPortletIds.addAll(
				_portletRegistry.getFragmentEntryLinkPortletIds(
					fragmentEntryLink));
		}

		return layoutPortletIds;
	}

	private String _getOriginalFragmentEntryLinkERC(
		Layout sourceLayout, FragmentEntryLink sourceLayoutFragmentEntryLink,
		Layout targetLayout) {

		if (sourceLayout.getClassPK() == targetLayout.getPlid()) {
			return sourceLayoutFragmentEntryLink.getExternalReferenceCode();
		}

		if (targetLayout.getLaunchSetId() == 0) {
			return null;
		}

		if (sourceLayout.getClassPK() == targetLayout.getClassPK()) {
			return sourceLayoutFragmentEntryLink.getExternalReferenceCode();
		}

		if (sourceLayout.getPlid() == targetLayout.getClassPK()) {
			return sourceLayoutFragmentEntryLink.
				getOriginalFragmentEntryLinkERC();
		}

		return null;
	}

	private Set<String> _getOrphanedPortletIds(
		Layout layout, long[] segmentsExperiencesIds) {

		Set<String> orphanedPortletIds = new HashSet<>();

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.
					getFragmentEntryLinksBySegmentsExperienceId(
						layout.getGroupId(), segmentsExperiencesIds,
						layout.getPlid(), true)) {

			orphanedPortletIds.addAll(
				_portletRegistry.getFragmentEntryLinkPortletIds(
					fragmentEntryLink));
		}

		if (orphanedPortletIds.isEmpty()) {
			return orphanedPortletIds;
		}

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
					layout.getGroupId(), layout.getPlid())) {

			if (fragmentEntryLink.isDeleted()) {
				continue;
			}

			orphanedPortletIds.removeAll(
				_portletRegistry.getFragmentEntryLinkPortletIds(
					fragmentEntryLink));
		}

		return orphanedPortletIds;
	}

	private String _getScopeExternalReferenceCode(
			String externalReferenceCode, String scopeExternalReferenceCode,
			long sourceGroupId, Layout targetLayout)
		throws Exception {

		if (Validator.isNull(externalReferenceCode)) {
			return null;
		}

		if (Validator.isNotNull(scopeExternalReferenceCode)) {
			return ScopeUtil.getItemScopeExternalReferenceCode(
				scopeExternalReferenceCode, targetLayout.getGroupId());
		}

		return ScopeUtil.getItemScopeExternalReferenceCode(
			sourceGroupId, targetLayout.getGroupId());
	}

	private Map<Long, Long> _getSegmentsExperienceIds(
			long[] segmentsExperiencesIds, Layout targetLayout, User user)
		throws Exception {

		Map<Long, Long> segmentsExperienceIdsMap = new HashMap<>();

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		int minPriority = Integer.MIN_VALUE;

		for (long segmentsExperienceId : segmentsExperiencesIds) {
			SegmentsExperience sourceSegmentsExperience =
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					segmentsExperienceId);

			SegmentsExperience targetSegmentsExperience =
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					targetLayout.getGroupId(),
					sourceSegmentsExperience.getSegmentsExperienceKey(),
					targetLayout.getPlid());

			if (targetSegmentsExperience != null) {
				segmentsExperienceIdsMap.put(
					sourceSegmentsExperience.getSegmentsExperienceId(),
					targetSegmentsExperience.getSegmentsExperienceId());

				if (!Objects.equals(
						SegmentsExperienceConstants.KEY_DEFAULT,
						targetSegmentsExperience.getSegmentsExperienceKey())) {

					targetSegmentsExperience.setSegmentsEntryERC(
						sourceSegmentsExperience.getSegmentsEntryERC());
					targetSegmentsExperience.setSegmentsEntryScopeERC(
						_getScopeExternalReferenceCode(
							sourceSegmentsExperience.getSegmentsEntryERC(),
							sourceSegmentsExperience.getSegmentsEntryScopeERC(),
							sourceSegmentsExperience.getGroupId(),
							targetLayout));
					targetSegmentsExperience.setNameMap(
						sourceSegmentsExperience.getNameMap());
					targetSegmentsExperience.setPriority(minPriority++);

					_segmentsExperienceLocalService.updateSegmentsExperience(
						targetSegmentsExperience);
				}

				continue;
			}

			SegmentsExperience newSegmentsExperience =
				(SegmentsExperience)sourceSegmentsExperience.clone();

			newSegmentsExperience.setUuid(serviceContext.getUuid());
			newSegmentsExperience.setExternalReferenceCode(null);
			newSegmentsExperience.setSegmentsExperienceId(
				_counterLocalService.increment());
			newSegmentsExperience.setGroupId(targetLayout.getGroupId());
			newSegmentsExperience.setUserId(user.getUserId());
			newSegmentsExperience.setUserName(user.getFullName());
			newSegmentsExperience.setCreateDate(
				serviceContext.getCreateDate(new Date()));
			newSegmentsExperience.setModifiedDate(
				serviceContext.getModifiedDate(new Date()));
			newSegmentsExperience.setSegmentsEntryScopeERC(
				_getScopeExternalReferenceCode(
					sourceSegmentsExperience.getSegmentsEntryERC(),
					sourceSegmentsExperience.getSegmentsEntryScopeERC(),
					sourceSegmentsExperience.getGroupId(), targetLayout));
			newSegmentsExperience.setSegmentsExperienceKey(
				sourceSegmentsExperience.getSegmentsExperienceKey());
			newSegmentsExperience.setPlid(targetLayout.getPlid());
			newSegmentsExperience.setPriority(minPriority++);

			_segmentsExperienceLocalService.addSegmentsExperience(
				newSegmentsExperience);

			segmentsExperienceIdsMap.put(
				sourceSegmentsExperience.getSegmentsExperienceId(),
				newSegmentsExperience.getSegmentsExperienceId());
		}

		return segmentsExperienceIdsMap;
	}

	private Set<Long> _getTargetFragmentEntryLinkIds(
		long[] segmentsExperiencesIds, Layout targetLayout) {

		return new HashSet<>(
			ListUtil.toList(
				_fragmentEntryLinkLocalService.
					getFragmentEntryLinksBySegmentsExperienceId(
						targetLayout.getGroupId(), segmentsExperiencesIds,
						targetLayout.getPlid()),
				FragmentEntryLink.FRAGMENT_ENTRY_LINK_ID_ACCESSOR));
	}

	private String _getTargetSegmentsExperienceERC(
		String segmentsExperienceERC, Layout sourceLayout,
		Layout targetLayout) {

		SegmentsExperience sourceSegmentsExperience =
			_segmentsExperienceLocalService.
				fetchSegmentsExperienceByExternalReferenceCode(
					segmentsExperienceERC, sourceLayout.getGroupId());

		if (sourceSegmentsExperience == null) {
			return null;
		}

		SegmentsExperience targetSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				targetLayout.getGroupId(),
				sourceSegmentsExperience.getSegmentsExperienceKey(),
				targetLayout.getPlid());

		if (targetSegmentsExperience == null) {
			return null;
		}

		return targetSegmentsExperience.getExternalReferenceCode();
	}

	private String _getTypeSettings(Layout sourceLayout, Layout targetLayout) {
		if (!sourceLayout.isDraftLayout() && !targetLayout.isDraftLayout()) {
			return sourceLayout.getTypeSettings();
		}

		if (targetLayout.isDraftLayout()) {
			UnicodeProperties typeSettingsUnicodeProperties =
				UnicodePropertiesBuilder.create(
					true
				).fastLoad(
					sourceLayout.getTypeSettings()
				).build();

			return UnicodePropertiesBuilder.create(
				true
			).fastLoad(
				sourceLayout.getTypeSettings()
			).setProperty(
				LayoutTypeSettingsConstants.KEY_PUBLISHED,
				Boolean.FALSE.toString()
			).setProperty(
				"query-string",
				typeSettingsUnicodeProperties.getProperty("query-string")
			).setProperty(
				"target", typeSettingsUnicodeProperties.getProperty("target")
			).setProperty(
				"targetType",
				typeSettingsUnicodeProperties.getProperty("targetType")
			).buildString();
		}

		UnicodeProperties typeSettingsUnicodeProperties =
			UnicodePropertiesBuilder.create(
				true
			).fastLoad(
				targetLayout.getTypeSettings()
			).build();

		return UnicodePropertiesBuilder.create(
			true
		).fastLoad(
			sourceLayout.getTypeSettings()
		).setProperty(
			"query-string",
			typeSettingsUnicodeProperties.getProperty("query-string")
		).setProperty(
			"target", typeSettingsUnicodeProperties.getProperty("target")
		).setProperty(
			"targetType",
			typeSettingsUnicodeProperties.getProperty("targetType")
		).buildString();
	}

	private User _getUser(
			long sourceLayoutUserId, long targetLayoutUserId,
			ServiceContext serviceContext)
		throws PortalException {

		User user = null;

		if (targetLayoutUserId > 0) {
			user = _userLocalService.fetchUser(targetLayoutUserId);
		}

		if (user != null) {
			return user;
		}

		if (sourceLayoutUserId > 0) {
			user = _userLocalService.fetchUser(sourceLayoutUserId);
		}

		if (user != null) {
			return user;
		}

		if (serviceContext != null) {
			user = serviceContext.fetchUser();
		}

		if (user != null) {
			return user;
		}

		return GuestOrUserUtil.getGuestOrUser();
	}

	private boolean _hasLayoutClassedModelUsage(
		List<LayoutClassedModelUsage> layoutClassedModelUsages,
		LayoutClassedModelUsage targetLayoutClassedModelUsage) {

		for (LayoutClassedModelUsage layoutClassedModelUsage :
				layoutClassedModelUsages) {

			if ((layoutClassedModelUsage.getClassNameId() ==
					targetLayoutClassedModelUsage.getClassNameId()) &&
				(layoutClassedModelUsage.getClassPK() ==
					targetLayoutClassedModelUsage.getClassPK()) &&
				Objects.equals(
					layoutClassedModelUsage.getContainerKey(),
					targetLayoutClassedModelUsage.getContainerKey()) &&
				(layoutClassedModelUsage.getContainerType() ==
					targetLayoutClassedModelUsage.getContainerType())) {

				return true;
			}
		}

		return false;
	}

	private boolean _isUnmodifiedFragmentEntryLink(
		FragmentEntryLink sourceLayoutFragmentEntryLink,
		FragmentEntryLink targetLayoutFragmentEntryLink) {

		if ((targetLayoutFragmentEntryLink != null) &&
			Objects.equals(
				sourceLayoutFragmentEntryLink.getConfiguration(),
				targetLayoutFragmentEntryLink.getConfiguration()) &&
			Objects.equals(
				sourceLayoutFragmentEntryLink.getCss(),
				targetLayoutFragmentEntryLink.getCss()) &&
			Objects.equals(
				sourceLayoutFragmentEntryLink.getHtml(),
				targetLayoutFragmentEntryLink.getHtml()) &&
			Objects.equals(
				sourceLayoutFragmentEntryLink.getJs(),
				targetLayoutFragmentEntryLink.getJs()) &&
			Objects.equals(
				sourceLayoutFragmentEntryLink.getLastPropagationDate(),
				targetLayoutFragmentEntryLink.getLastPropagationDate())) {

			return true;
		}

		return false;
	}

	private JSONObject _processDataJSONObject(
			Map<String, String> instanceIdsMap, LayoutStructure layoutStructure,
			boolean masterLayoutCopy, Layout sourceLayout,
			Map<Long, FragmentEntryLink> sourceLayoutFragmentEntryLinksMap,
			Layout targetLayout, Set<Long> targetLayoutFragmentEntryLinkIds,
			long targetSegmentsExperienceId, User user)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		for (LayoutStructureItem layoutStructureItem :
				layoutStructure.getLayoutStructureItems()) {

			if (!(layoutStructureItem instanceof
					FragmentStyledLayoutStructureItem)) {

				continue;
			}

			FragmentStyledLayoutStructureItem
				fragmentStyledLayoutStructureItem =
					(FragmentStyledLayoutStructureItem)layoutStructureItem;

			FragmentEntryLink sourceLayoutFragmentEntryLink =
				sourceLayoutFragmentEntryLinksMap.get(
					fragmentStyledLayoutStructureItem.getFragmentEntryLinkId());

			if (sourceLayoutFragmentEntryLink == null) {
				continue;
			}

			String namespace = sourceLayoutFragmentEntryLink.getNamespace();

			JSONObject editableValuesJSONObject =
				sourceLayoutFragmentEntryLink.getEditableValuesJSONObject();

			if (masterLayoutCopy &&
				sourceLayoutFragmentEntryLink.isTypePortlet() &&
				Validator.isNotNull(
					editableValuesJSONObject.getString("instanceId"))) {

				namespace = instanceIdsMap.get(
					editableValuesJSONObject.getString("instanceId"));

				if (Validator.isNull(namespace)) {
					namespace = StringUtil.randomId();

					instanceIdsMap.put(
						sourceLayoutFragmentEntryLink.getNamespace(),
						namespace);
				}

				editableValuesJSONObject = JSONUtil.put(
					"instanceId", namespace
				).put(
					"portletId", editableValuesJSONObject.getString("portletId")
				);
			}

			FragmentEntryLink newFragmentEntryLink = null;

			FragmentEntryLink originalFragmentEntryLink =
				_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
					fragmentStyledLayoutStructureItem.getFragmentEntryLinkId());

			FragmentEntryLink targetLayoutFragmentEntryLink =
				_fetchTargetLayoutFragmentEntryLink(
					sourceLayout, originalFragmentEntryLink, targetLayout);

			if (targetLayoutFragmentEntryLink == null) {
				newFragmentEntryLink =
					(FragmentEntryLink)sourceLayoutFragmentEntryLink.clone();

				newFragmentEntryLink.setUuid(serviceContext.getUuid());
				newFragmentEntryLink.setExternalReferenceCode(null);
				newFragmentEntryLink.setFragmentEntryLinkId(
					_counterLocalService.increment());
				newFragmentEntryLink.setGroupId(targetLayout.getGroupId());
				newFragmentEntryLink.setUserId(user.getUserId());
				newFragmentEntryLink.setUserName(user.getFullName());
				newFragmentEntryLink.setCreateDate(
					serviceContext.getCreateDate(new Date()));
				newFragmentEntryLink.setModifiedDate(
					serviceContext.getModifiedDate(new Date()));

				newFragmentEntryLink.setOriginalFragmentEntryLinkERC(
					_getOriginalFragmentEntryLinkERC(
						sourceLayout, sourceLayoutFragmentEntryLink,
						targetLayout));

				newFragmentEntryLink.setFragmentEntryScopeERC(
					_getScopeExternalReferenceCode(
						sourceLayoutFragmentEntryLink.getFragmentEntryERC(),
						sourceLayoutFragmentEntryLink.
							getFragmentEntryScopeERC(),
						sourceLayoutFragmentEntryLink.getGroupId(),
						targetLayout));
				newFragmentEntryLink.setSegmentsExperienceId(
					targetSegmentsExperienceId);
				newFragmentEntryLink.setClassNameId(
					_portal.getClassNameId(Layout.class));
				newFragmentEntryLink.setClassPK(targetLayout.getPlid());
				newFragmentEntryLink.setPlid(targetLayout.getPlid());
				newFragmentEntryLink.setEditableValues(
					editableValuesJSONObject.toString());
				newFragmentEntryLink.setNamespace(namespace);
				newFragmentEntryLink.setLastPropagationDate(
					sourceLayoutFragmentEntryLink.getLastPropagationDate());

				newFragmentEntryLink =
					_fragmentEntryLinkLocalService.addFragmentEntryLink(
						newFragmentEntryLink);
			}
			else if (_isUnmodifiedFragmentEntryLink(
						sourceLayoutFragmentEntryLink,
						targetLayoutFragmentEntryLink) &&
					 Objects.equals(
						 editableValuesJSONObject.toString(),
						 targetLayoutFragmentEntryLink.getEditableValues()) &&
					 Objects.equals(
						 namespace,
						 targetLayoutFragmentEntryLink.getNamespace())) {

				newFragmentEntryLink = targetLayoutFragmentEntryLink;
			}
			else {
				targetLayoutFragmentEntryLink.setUserId(user.getUserId());
				targetLayoutFragmentEntryLink.setUserName(user.getFullName());
				targetLayoutFragmentEntryLink.setModifiedDate(
					serviceContext.getModifiedDate(new Date()));

				targetLayoutFragmentEntryLink.setOriginalFragmentEntryLinkERC(
					_getOriginalFragmentEntryLinkERC(
						sourceLayout, sourceLayoutFragmentEntryLink,
						targetLayout));

				targetLayoutFragmentEntryLink.setSegmentsExperienceId(
					targetSegmentsExperienceId);
				targetLayoutFragmentEntryLink.setClassPK(
					targetLayout.getPlid());
				targetLayoutFragmentEntryLink.setPlid(targetLayout.getPlid());
				targetLayoutFragmentEntryLink.setCss(
					sourceLayoutFragmentEntryLink.getCss());
				targetLayoutFragmentEntryLink.setHtml(
					sourceLayoutFragmentEntryLink.getHtml());
				targetLayoutFragmentEntryLink.setJs(
					sourceLayoutFragmentEntryLink.getJs());
				targetLayoutFragmentEntryLink.setConfiguration(
					sourceLayoutFragmentEntryLink.getConfiguration());
				targetLayoutFragmentEntryLink.setEditableValues(
					editableValuesJSONObject.toString());
				targetLayoutFragmentEntryLink.setNamespace(namespace);
				targetLayoutFragmentEntryLink.setLastPropagationDate(
					sourceLayoutFragmentEntryLink.getLastPropagationDate());

				newFragmentEntryLink =
					_fragmentEntryLinkLocalService.updateFragmentEntryLink(
						targetLayoutFragmentEntryLink);

				_commentManager.deleteDiscussion(
					FragmentEntryLink.class.getName(),
					newFragmentEntryLink.getFragmentEntryLinkId());

				_fragmentEntryLinkCache.removeFragmentEntryLinkCache(
					newFragmentEntryLink);
			}

			fragmentStyledLayoutStructureItem.setFragmentEntryLinkId(
				newFragmentEntryLink.getFragmentEntryLinkId());

			targetLayoutFragmentEntryLinkIds.remove(
				newFragmentEntryLink.getFragmentEntryLinkId());

			_commentManager.copyDiscussion(
				user.getUserId(), targetLayout.getGroupId(),
				FragmentEntryLink.class.getName(),
				sourceLayoutFragmentEntryLink.getFragmentEntryLinkId(),
				newFragmentEntryLink.getFragmentEntryLinkId(),
				className -> serviceContext);
		}

		for (DeletedLayoutStructureItem deletedLayoutStructureItem :
				layoutStructure.getDeletedLayoutStructureItems()) {

			layoutStructure.deleteLayoutStructureItem(
				deletedLayoutStructureItem.getItemId());
		}

		return layoutStructure.toJSONObject();
	}

	private void _updateLayoutPageTemplateStructureData(
			String data, Map<String, String> instanceIdsMap,
			boolean masterLayoutCopy, Layout sourceLayout,
			long sourceSegmentsExperienceId, Layout targetLayout,
			long targetSegmentsExperienceId, User user)
		throws Exception {

		Set<Long> targetFragmentEntryLinkIds = _getTargetFragmentEntryLinkIds(
			new long[] {targetSegmentsExperienceId}, targetLayout);

		LayoutStructure layoutStructure = LayoutStructure.of(data);

		for (DeletedLayoutStructureItem deletedLayoutStructureItem :
				layoutStructure.getDeletedLayoutStructureItems()) {

			layoutStructure.deleteLayoutStructureItem(
				deletedLayoutStructureItem.getItemId());
		}

		JSONObject dataJSONObject = _processDataJSONObject(
			instanceIdsMap, layoutStructure, masterLayoutCopy, sourceLayout,
			_getFragmentEntryLinksMap(
				sourceLayout, new long[] {sourceSegmentsExperienceId},
				targetLayout),
			targetLayout, targetFragmentEntryLinkIds,
			targetSegmentsExperienceId, user);

		_layoutPageTemplateStructureLocalService.
			updateLayoutPageTemplateStructureData(
				user.getUserId(), targetLayout.getGroupId(),
				targetLayout.getPlid(), targetSegmentsExperienceId,
				dataJSONObject.toString());

		_fragmentEntryLinkLocalService.deleteFragmentEntryLinks(
			ArrayUtil.toLongArray(targetFragmentEntryLinkIds));
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutLocalServiceWrapper.class);

	private static final Snapshot<LayoutContentVersionCreator>
		_layoutContentVersionCreatorSnapshot = new Snapshot<>(
			LayoutLocalServiceWrapper.class, LayoutContentVersionCreator.class,
			null, true);
	private static final TransactionConfig _transactionConfig =
		TransactionConfig.Factory.create(
			Propagation.REQUIRED, new Class<?>[] {Exception.class});

	@Reference
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Reference
	private AssetTagLocalService _assetTagLocalService;

	@Reference
	private ClientExtensionEntryRelLocalService
		_clientExtensionEntryRelLocalService;

	@Reference
	private CommentManager _commentManager;

	@Reference
	private CounterLocalService _counterLocalService;

	@Reference
	private FragmentEntryLinkCache _fragmentEntryLinkCache;

	@Reference
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Reference
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private ImageLocalService _imageLocalService;

	@Reference
	private LayoutClassedModelUsageLocalService
		_layoutClassedModelUsageLocalService;

	@Reference
	private LayoutFriendlyURLEntryHelper _layoutFriendlyURLEntryHelper;

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Reference
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Reference
	private LayoutPageTemplateStructureRelElementVariationLocalService
		_layoutPageTemplateStructureRelElementVariationLocalService;

	@Reference
	private LayoutSEOEntryLocalService _layoutSEOEntryLocalService;

	@Reference
	private Portal _portal;

	@Reference
	private PortletLocalService _portletLocalService;

	@Reference
	private PortletPreferencesFactory _portletPreferencesFactory;

	@Reference
	private PortletPreferencesLocalService _portletPreferencesLocalService;

	@Reference
	private PortletRegistry _portletRegistry;

	@Reference
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Reference
	private RoleLocalService _roleLocalService;

	@Reference
	private SegmentsExperienceAudienceEntryRelLocalService
		_segmentsExperienceAudienceEntryRelLocalService;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Reference
	private Sites _sites;

	@Reference
	private UserLocalService _userLocalService;

	private class CopyLayoutCallable implements Callable<Layout> {

		@Override
		public Layout call() throws Exception {
			boolean masterLayoutCopy = _isMasterLayoutCopy();

			if (Objects.equals(
					_sourceLayout.getType(), LayoutConstants.TYPE_PORTLET)) {

				_sites.copyPortletPermissions(_targetLayout, _sourceLayout);
			}
			else {
				List<String> oldPortletIds = _deletePortletPermissions(
					_targetLayout, _targetSegmentsExperiencesIds);

				Map<String, String> instanceIdsMap = new HashMap<>();

				// LPS-108378 Copy structure before permissions and preferences

				if (_copySegmentsExperience) {
					_copyLayoutPageTemplateStructureFromSegmentsExperience(
						instanceIdsMap, masterLayoutCopy, _sourceLayout,
						_sourceSegmentsExperiencesIds[0], _targetLayout,
						_targetSegmentsExperiencesIds[0], _user);
				}
				else {
					_copyLayoutPageTemplateStructure(
						instanceIdsMap, masterLayoutCopy, _sourceLayout,
						_sourceSegmentsExperiencesIds, _targetLayout,
						_targetSegmentsExperiencesIds, _user);
				}

				_copyLayoutPageTemplateStructureRelElementVariations(
					_sourceLayout, _targetLayout, _user);

				_copySegmentsExperienceAudienceEntryRels(
					_sourceLayout, _targetLayout, _user);

				List<String> portletIds = _getLayoutPortletIds(
					_sourceLayout, _sourceSegmentsExperiencesIds);

				_copyPortletPermissions(
					portletIds, _sourceLayout, _targetLayout);

				_copyPortletPreferences(
					instanceIdsMap, masterLayoutCopy, portletIds, _sourceLayout,
					_targetLayout);

				_deleteOrphanPortletPreferences(portletIds, oldPortletIds);
			}

			// Copy classedModelUsages after copying the structure

			_copyLayoutClassedModelUsages(
				_sourceLayout, _sourceSegmentsExperiencesIds, _targetLayout);

			_sites.copyExpandoBridgeAttributes(_sourceLayout, _targetLayout);

			if (!masterLayoutCopy) {
				_sites.copyPortletSetups(_sourceLayout, _targetLayout);
			}

			_copyAssetCategoryIdsAndAssetTagNames(
				_sourceLayout, _targetLayout, _user.getUserId());

			_copyLayoutSEOEntry(
				_sourceLayout, _targetLayout, _user.getUserId());

			_copyLayoutClientExtensions(
				_sourceLayout, _targetLayout, _user.getUserId());

			Image image = _imageLocalService.fetchImage(
				_sourceLayout.getIconImageId());

			byte[] imageBytes = null;

			if (image != null) {
				imageBytes = image.getTextObj();
			}

			return updateLayout(
				_targetLayout.getGroupId(), _targetLayout.isPrivateLayout(),
				_targetLayout.getLayoutId(),
				_getTypeSettings(_sourceLayout, _targetLayout), imageBytes,
				_sourceLayout.getThemeId(), _sourceLayout.getColorSchemeId(),
				_sourceLayout.getStyleBookEntryERC(),
				_sourceLayout.getStyleBookEntryScopeERC(),
				_sourceLayout.getCss(), _sourceLayout.getFaviconFileEntryERC(),
				_sourceLayout.getFaviconFileEntryScopeERC(),
				_sourceLayout.getMasterLayoutPageTemplateEntryERC(),
				GetterUtil.getString(
					_getMasterLayoutPageTemplateEntryScopeERC()));
		}

		private CopyLayoutCallable(
			boolean copySegmentsExperience, Layout sourceLayout,
			long[] sourceSegmentsExperiencesIds, Layout targetLayout,
			long[] targetSegmentsExperiencesIds, User user) {

			_copySegmentsExperience = copySegmentsExperience;
			_sourceLayout = sourceLayout;
			_sourceSegmentsExperiencesIds = sourceSegmentsExperiencesIds;
			_targetLayout = targetLayout;
			_targetSegmentsExperiencesIds = targetSegmentsExperiencesIds;
			_user = user;
		}

		private void _copyLayoutClientExtensions(
				Layout sourceLayout, Layout targetLayout, long userId)
			throws Exception {

			long classNameId = _portal.getClassNameId(Layout.class);

			_clientExtensionEntryRelLocalService.deleteClientExtensionEntryRels(
				classNameId, targetLayout.getPlid());

			List<ClientExtensionEntryRel> clientExtensionEntryRels =
				_clientExtensionEntryRelLocalService.
					getClientExtensionEntryRels(
						classNameId, sourceLayout.getPlid());

			for (ClientExtensionEntryRel clientExtensionEntryRel :
					clientExtensionEntryRels) {

				_clientExtensionEntryRelLocalService.addClientExtensionEntryRel(
					userId, targetLayout.getGroupId(), classNameId,
					targetLayout.getPlid(),
					clientExtensionEntryRel.getCETExternalReferenceCode(),
					clientExtensionEntryRel.getType(),
					clientExtensionEntryRel.getTypeSettings(),
					ServiceContextThreadLocal.getServiceContext());
			}
		}

		private void _deleteOrphanPortletPreferences(
			List<String> portletIds, List<String> oldPortletIds) {

			String[] deletedPortletIds = TransformUtil.transformToArray(
				oldPortletIds,
				portletId -> {
					if (portletIds.contains(portletId)) {
						return null;
					}

					return portletId;
				},
				String.class);

			if (ArrayUtil.isEmpty(deletedPortletIds)) {
				return;
			}

			LayoutPageTemplateEntry layoutPageTemplateEntry =
				_layoutPageTemplateEntryLocalService.
					fetchLayoutPageTemplateEntryByPlid(_targetLayout.getPlid());

			if ((layoutPageTemplateEntry == null) ||
				!Objects.equals(
					layoutPageTemplateEntry.getType(),
					LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT)) {

				return;
			}

			for (String portletId : deletedPortletIds) {
				for (PortletPreferences portletPreferences :
						_portletPreferencesLocalService.
							getPortletPreferencesByPortletId(portletId)) {

					try {
						_portletPreferencesLocalService.
							deletePortletPreferences(portletPreferences);
					}
					catch (Exception exception) {
						if (_log.isDebugEnabled()) {
							_log.debug(exception);
						}
					}
				}
			}
		}

		private String _getMasterLayoutPageTemplateEntryScopeERC() {
			if (_sourceLayout.getGroupId() == _targetLayout.getGroupId()) {
				return _sourceLayout.getMasterLayoutPageTemplateEntryScopeERC();
			}

			long masterLayoutPlid = _sourceLayout.getMasterLayoutPlid();

			if (masterLayoutPlid <= 0) {
				return _getSourceMasterLayoutPageTemplateEntryScopeERC();
			}

			LayoutPageTemplateEntry masterLayoutPageTemplateEntry =
				_layoutPageTemplateEntryLocalService.
					fetchLayoutPageTemplateEntryByPlid(masterLayoutPlid);

			if (masterLayoutPageTemplateEntry == null) {
				return _getSourceMasterLayoutPageTemplateEntryScopeERC();
			}

			Group group = _groupLocalService.fetchGroup(
				masterLayoutPageTemplateEntry.getGroupId());

			if ((group == null) || !group.isDepot() ||
				(group.getGroupId() == _targetLayout.getGroupId())) {

				return null;
			}

			return group.getExternalReferenceCode();
		}

		private String _getSourceMasterLayoutPageTemplateEntryScopeERC() {
			String masterLayoutPageTemplateEntryScopeERC =
				_sourceLayout.getMasterLayoutPageTemplateEntryScopeERC();

			if (Validator.isNotNull(masterLayoutPageTemplateEntryScopeERC) ||
				Validator.isNull(
					_sourceLayout.getMasterLayoutPageTemplateEntryERC())) {

				return masterLayoutPageTemplateEntryScopeERC;
			}

			Group group = _groupLocalService.fetchGroup(
				_sourceLayout.getGroupId());

			if ((group == null) || !group.isDepot()) {
				return masterLayoutPageTemplateEntryScopeERC;
			}

			return group.getExternalReferenceCode();
		}

		private boolean _isMasterLayoutCopy() {
			if ((_sourceLayout.getClassPK() == _targetLayout.getPlid()) ||
				(_sourceLayout.getPlid() == _targetLayout.getClassPK()) ||
				Validator.isNotNull(
					_targetLayout.getMasterLayoutPageTemplateEntryERC())) {

				return false;
			}

			LayoutPageTemplateEntry layoutPageTemplateEntry =
				_layoutPageTemplateEntryLocalService.
					fetchLayoutPageTemplateEntryByPlid(_targetLayout.getPlid());

			if (layoutPageTemplateEntry == null) {
				layoutPageTemplateEntry =
					_layoutPageTemplateEntryLocalService.
						fetchLayoutPageTemplateEntryByPlid(
							_targetLayout.getClassPK());
			}

			if ((layoutPageTemplateEntry != null) &&
				(layoutPageTemplateEntry.getType() ==
					LayoutPageTemplateEntryTypeConstants.MASTER_LAYOUT)) {

				return true;
			}

			return false;
		}

		private final boolean _copySegmentsExperience;
		private final Layout _sourceLayout;
		private final long[] _sourceSegmentsExperiencesIds;
		private final Layout _targetLayout;
		private final long[] _targetSegmentsExperiencesIds;
		private final User _user;

	}

}