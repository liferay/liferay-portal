/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.redirect.service.impl;

import com.google.re2j.Pattern;
import com.google.re2j.PatternSyntaxException;

import com.liferay.petra.sql.dsl.DSLFunctionFactoryUtil;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.kernel.exception.LayoutFriendlyURLException;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.ModelHintsUtil;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.search.Indexable;
import com.liferay.portal.kernel.search.IndexableType;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.permission.ModelPermissions;
import com.liferay.portal.kernel.util.DateUtil;
import com.liferay.portal.kernel.util.FriendlyURLNormalizer;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.GroupThreadLocal;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.model.impl.LayoutImpl;
import com.liferay.portal.service.impl.LayoutLocalServiceHelper;
import com.liferay.redirect.constants.RedirectEntryConstants;
import com.liferay.redirect.exception.CircularRedirectEntryException;
import com.liferay.redirect.exception.DuplicateRedirectEntrySourceURLException;
import com.liferay.redirect.exception.RedirectEntryDestinationURLException;
import com.liferay.redirect.exception.RedirectEntryExpirationDateException;
import com.liferay.redirect.exception.RedirectEntrySourceURLException;
import com.liferay.redirect.exception.RedirectEntryTypeException;
import com.liferay.redirect.exception.RedirectEntryUserAgentException;
import com.liferay.redirect.exception.RequiredRedirectEntryDestinationURLException;
import com.liferay.redirect.exception.RequiredRedirectEntrySourceURLException;
import com.liferay.redirect.model.RedirectEntry;
import com.liferay.redirect.model.RedirectEntryTable;
import com.liferay.redirect.model.RedirectNotFoundEntry;
import com.liferay.redirect.service.RedirectNotFoundEntryLocalService;
import com.liferay.redirect.service.base.RedirectEntryLocalServiceBaseImpl;
import com.liferay.redirect.service.persistence.RedirectNotFoundEntryPersistence;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Brian Wing Shun Chan
 */
@Component(
	property = "model.class.name=com.liferay.redirect.model.RedirectEntry",
	service = AopService.class
)
public class RedirectEntryLocalServiceImpl
	extends RedirectEntryLocalServiceBaseImpl {

	@Override
	public void addEntryResources(
			RedirectEntry entry, boolean addGroupPermissions,
			boolean addGuestPermissions)
		throws PortalException {

		_resourceLocalService.addResources(
			entry.getCompanyId(), entry.getGroupId(), entry.getUserId(),
			RedirectEntry.class.getName(), entry.getRedirectEntryId(), false,
			addGroupPermissions, addGuestPermissions);
	}

	@Override
	public void addEntryResources(
			RedirectEntry entry, ModelPermissions modelPermissions)
		throws PortalException {

		_resourceLocalService.addModelResources(
			entry.getCompanyId(), entry.getGroupId(), entry.getUserId(),
			RedirectEntry.class.getName(), entry.getRedirectEntryId(),
			modelPermissions);
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public RedirectEntry addRedirectEntry(
			long groupId, String destinationURL, Date expirationDate,
			boolean permanent, String sourceURL, int type, String userAgent,
			ServiceContext serviceContext)
		throws PortalException {

		if ((type == RedirectEntryConstants.TYPE_ALIAS) &&
			Validator.isNull(userAgent)) {

			userAgent = RedirectEntryConstants.USER_AGENT_ALL;
		}

		if ((type == RedirectEntryConstants.TYPE_PATTERN) &&
			(expirationDate != null) &&
			(DateUtil.compareTo(expirationDate, DateUtil.newDate()) <= 0)) {

			throw new RedirectEntryExpirationDateException(
				"Expiration date " + expirationDate + " is in the past");
		}

		sourceURL = _normalize(sourceURL, type);

		_validate(destinationURL, groupId, 0, sourceURL, type, userAgent);

		RedirectEntry redirectEntry = redirectEntryPersistence.create(
			counterLocalService.increment());

		redirectEntry.setUuid(serviceContext.getUuid());
		redirectEntry.setGroupId(groupId);
		redirectEntry.setCompanyId(serviceContext.getCompanyId());
		redirectEntry.setUserId(serviceContext.getUserId());
		redirectEntry.setDestinationURL(destinationURL);
		redirectEntry.setExpirationDate(expirationDate);
		redirectEntry.setPermanent(permanent);

		if (type == RedirectEntryConstants.TYPE_PATTERN) {
			redirectEntry.setPriority(_getNextPriority(groupId));
		}

		redirectEntry.setSourceURL(sourceURL);
		redirectEntry.setType(type);
		redirectEntry.setUserAgent(userAgent);

		redirectEntry = redirectEntryPersistence.update(redirectEntry);

		if (serviceContext.isAddGroupPermissions() ||
			serviceContext.isAddGuestPermissions()) {

			addEntryResources(
				redirectEntry, serviceContext.isAddGroupPermissions(),
				serviceContext.isAddGuestPermissions());
		}
		else {
			addEntryResources(
				redirectEntry, serviceContext.getModelPermissions());
		}

		if (type == RedirectEntryConstants.TYPE_ALIAS) {
			RedirectNotFoundEntry redirectNotFoundEntry =
				_redirectNotFoundEntryPersistence.fetchByG_U(
					groupId, sourceURL);

			if (redirectNotFoundEntry != null) {
				_redirectNotFoundEntryLocalService.deleteRedirectNotFoundEntry(
					redirectNotFoundEntry);
			}
		}

		return redirectEntry;
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public RedirectEntry addRedirectEntry(
			long groupId, String destinationURL, Date expirationDate,
			String groupBaseURL, boolean permanent, String sourceURL,
			boolean updateChainedRedirectEntries, ServiceContext serviceContext)
		throws PortalException {

		_checkDestinationURLMustNotBeEqualToSourceURL(
			destinationURL, groupBaseURL,
			_friendlyURLNormalizer.normalizeWithEncoding(sourceURL));

		RedirectEntry redirectEntry = addRedirectEntry(
			groupId, destinationURL, expirationDate, permanent, sourceURL,
			RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL, serviceContext);

		_checkChainedRedirectEntries(groupBaseURL, redirectEntry);

		if (updateChainedRedirectEntries) {
			redirectEntry = _updateChainedRedirectEntries(
				groupBaseURL, redirectEntry);
		}

		return redirectEntry;
	}

	@Override
	public void deleteRedirectEntries(long groupId) throws PortalException {
		for (RedirectEntry redirectEntry :
				redirectEntryPersistence.findByGroupId(groupId)) {

			redirectEntryLocalService.deleteRedirectEntry(redirectEntry);
		}
	}

	@Indexable(type = IndexableType.DELETE)
	@Override
	public RedirectEntry deleteRedirectEntry(long redirectEntryId)
		throws PortalException {

		RedirectEntry redirectEntry = fetchRedirectEntry(redirectEntryId);

		if (redirectEntry == null) {
			return null;
		}

		return deleteRedirectEntry(redirectEntry);
	}

	@Indexable(type = IndexableType.DELETE)
	@Override
	public RedirectEntry deleteRedirectEntry(RedirectEntry redirectEntry)
		throws PortalException {

		_resourceLocalService.deleteResource(
			redirectEntry.getCompanyId(), RedirectEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			redirectEntry.getRedirectEntryId());

		redirectEntry = super.deleteRedirectEntry(redirectEntry);

		if (!GroupThreadLocal.isDeleteInProcess() &&
			(redirectEntry.getType() == RedirectEntryConstants.TYPE_PATTERN)) {

			_updatePriorities(
				new ArrayList<>(
					redirectEntryPersistence.findByG_T(
						redirectEntry.getGroupId(),
						RedirectEntryConstants.TYPE_PATTERN)));
		}

		return redirectEntry;
	}

	@Override
	public RedirectEntry fetchRedirectEntry(long groupId, String sourceURL) {
		return redirectEntryLocalService.fetchRedirectEntry(
			groupId, sourceURL, false);
	}

	@Override
	public RedirectEntry fetchRedirectEntry(
		long groupId, String sourceURL, boolean updateLastOccurrenceDate) {

		int redirectEntriesCount = redirectEntryPersistence.countByG_T(
			groupId, RedirectEntryConstants.TYPE_ALIAS);

		if (redirectEntriesCount == 0) {
			return null;
		}

		RedirectEntry redirectEntry = redirectEntryPersistence.fetchByG_S_T_U(
			groupId, sourceURL, RedirectEntryConstants.TYPE_ALIAS,
			RedirectEntryConstants.USER_AGENT_ALL);

		if (redirectEntry != null) {
			if (_isExpired(redirectEntry)) {
				return null;
			}

			if (updateLastOccurrenceDate &&
				((redirectEntry.getLastOccurrenceDate() == null) ||
				 !_isInTheSameDay(
					 redirectEntry.getLastOccurrenceDate(),
					 DateUtil.newDate()))) {

				redirectEntry.setLastOccurrenceDate(new Date());

				redirectEntry = redirectEntryLocalService.updateRedirectEntry(
					redirectEntry);
			}
		}

		return redirectEntry;
	}

	@Override
	public List<RedirectEntry> getRedirectEntries(
		long groupId, int type, int start, int end) {

		return redirectEntryPersistence.findByG_T(groupId, type, start, end);
	}

	@Override
	public List<RedirectEntry> getRedirectEntries(
		long groupId, String destinationURL) {

		return ListUtil.filter(
			redirectEntryPersistence.findByG_D(groupId, destinationURL),
			redirectEntry ->
				(redirectEntry.getType() ==
					RedirectEntryConstants.TYPE_ALIAS) &&
				!_isExpired(redirectEntry));
	}

	@Override
	public int getRedirectEntriesCount(long groupId) {
		return redirectEntryPersistence.countByGroupId(groupId);
	}

	@Override
	public int getRedirectEntriesCount(long groupId, int type) {
		return redirectEntryPersistence.countByG_T(groupId, type);
	}

	@Override
	public RedirectEntry updatePriority(long redirectEntryId, int priority)
		throws PortalException {

		RedirectEntry redirectEntry = getRedirectEntry(redirectEntryId);

		if (redirectEntry.getType() != RedirectEntryConstants.TYPE_PATTERN) {
			throw new RedirectEntryTypeException(
				"Redirect entry " + redirectEntryId + " is not a pattern");
		}

		List<RedirectEntry> redirectEntries = new ArrayList<>(
			redirectEntryPersistence.findByG_T(
				redirectEntry.getGroupId(),
				RedirectEntryConstants.TYPE_PATTERN));

		redirectEntries.remove(redirectEntry);

		int index = Math.max(0, Math.min(priority, redirectEntries.size()));

		redirectEntries.add(index, redirectEntry);

		_updatePriorities(redirectEntries);

		return redirectEntries.get(index);
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public RedirectEntry updateRedirectEntry(
			long redirectEntryId, String destinationURL, Date expirationDate,
			boolean permanent, String sourceURL, String userAgent)
		throws PortalException {

		RedirectEntry redirectEntry = getRedirectEntry(redirectEntryId);

		if ((redirectEntry.getType() == RedirectEntryConstants.TYPE_ALIAS) &&
			Validator.isNull(userAgent)) {

			userAgent = RedirectEntryConstants.USER_AGENT_ALL;
		}

		sourceURL = _normalize(sourceURL, redirectEntry.getType());

		_validate(
			destinationURL, redirectEntry.getGroupId(), redirectEntryId,
			sourceURL, redirectEntry.getType(), userAgent);

		redirectEntry.setDestinationURL(destinationURL);
		redirectEntry.setExpirationDate(expirationDate);
		redirectEntry.setPermanent(permanent);
		redirectEntry.setSourceURL(sourceURL);
		redirectEntry.setUserAgent(userAgent);

		return redirectEntryPersistence.update(redirectEntry);
	}

	@Indexable(type = IndexableType.REINDEX)
	@Override
	public RedirectEntry updateRedirectEntry(
			long redirectEntryId, String destinationURL, Date expirationDate,
			String groupBaseURL, boolean permanent, String sourceURL,
			boolean updateChainedRedirectEntries)
		throws PortalException {

		RedirectEntry redirectEntry = getRedirectEntry(redirectEntryId);

		if (redirectEntry.getType() != RedirectEntryConstants.TYPE_ALIAS) {
			throw new RedirectEntryTypeException(
				"Redirect entry " + redirectEntryId + " is not an alias");
		}

		_checkDestinationURLMustNotBeEqualToSourceURL(
			destinationURL, groupBaseURL,
			_friendlyURLNormalizer.normalizeWithEncoding(sourceURL));

		redirectEntry = redirectEntryLocalService.updateRedirectEntry(
			redirectEntryId, destinationURL, expirationDate, permanent,
			sourceURL, RedirectEntryConstants.USER_AGENT_ALL);

		_checkChainedRedirectEntries(groupBaseURL, redirectEntry);

		if (updateChainedRedirectEntries) {
			redirectEntry = _updateChainedRedirectEntries(
				groupBaseURL, redirectEntry);
		}

		return redirectEntry;
	}

	private void _checkChainedRedirectEntries(
			String groupBaseURL, RedirectEntry redirectEntry)
		throws PortalException {

		List<RedirectEntry> chainedRedirectEntries =
			redirectEntryLocalService.getRedirectEntries(
				redirectEntry.getGroupId(),
				groupBaseURL + StringPool.SLASH + redirectEntry.getSourceURL());

		for (RedirectEntry chainedRedirectEntry : chainedRedirectEntries) {
			_checkMustNotFormALoopWithAnotherRedirectEntry(
				redirectEntry.getDestinationURL(), groupBaseURL,
				chainedRedirectEntry.getSourceURL());
		}

		RedirectEntry chainedRedirectEntry =
			redirectEntryLocalService.fetchRedirectEntry(
				redirectEntry.getGroupId(),
				StringUtil.removeSubstring(
					redirectEntry.getDestinationURL(),
					groupBaseURL + StringPool.SLASH));

		if (chainedRedirectEntry != null) {
			_checkMustNotFormALoopWithAnotherRedirectEntry(
				chainedRedirectEntry.getDestinationURL(), groupBaseURL,
				redirectEntry.getSourceURL());
		}
	}

	private void _checkDestinationURLMustNotBeEqualToSourceURL(
			String destinationURL, String groupBaseURL, String sourceURL)
		throws CircularRedirectEntryException.
			DestinationURLMustNotBeEqualToSourceURL {

		String completeSourceURL = groupBaseURL + StringPool.SLASH + sourceURL;

		if (StringUtil.equalsIgnoreCase(completeSourceURL, destinationURL)) {
			throw new CircularRedirectEntryException.
				DestinationURLMustNotBeEqualToSourceURL(
					sourceURL, destinationURL);
		}
	}

	private void _checkMustNotFormALoopWithAnotherRedirectEntry(
			String destinationURL, String groupBaseURL, String sourceURL)
		throws CircularRedirectEntryException.
			MustNotFormALoopWithAnotherRedirectEntry {

		String completeSourceURL = groupBaseURL + StringPool.SLASH + sourceURL;

		if (StringUtil.equalsIgnoreCase(completeSourceURL, destinationURL)) {
			throw new CircularRedirectEntryException.
				MustNotFormALoopWithAnotherRedirectEntry();
		}
	}

	private Instant _getDayInstant(Date date) {
		Instant instant = date.toInstant();

		return instant.truncatedTo(ChronoUnit.DAYS);
	}

	private int _getNextPriority(long groupId) {
		List<Integer> results = redirectEntryPersistence.dslQuery(
			DSLQueryFactoryUtil.select(
				DSLFunctionFactoryUtil.max(
					RedirectEntryTable.INSTANCE.priority
				).as(
					"maxPriority"
				)
			).from(
				RedirectEntryTable.INSTANCE
			).where(
				RedirectEntryTable.INSTANCE.groupId.eq(
					groupId
				).and(
					RedirectEntryTable.INSTANCE.type.eq(
						RedirectEntryConstants.TYPE_PATTERN)
				)
			));

		return GetterUtil.getInteger(results.get(0), -1) + 1;
	}

	private boolean _isExpired(RedirectEntry redirectEntry) {
		Date expirationDate = redirectEntry.getExpirationDate();

		if ((expirationDate != null) &&
			(DateUtil.compareTo(expirationDate, DateUtil.newDate()) <= 0)) {

			return true;
		}

		return false;
	}

	private boolean _isInTheSameDay(Date date1, Date date2) {
		Instant instant1 = _getDayInstant(date1);
		Instant instant2 = _getDayInstant(date2);

		return instant1.equals(instant2);
	}

	private String _normalize(String sourceURL, int type) {
		if (type == RedirectEntryConstants.TYPE_ALIAS) {
			return _friendlyURLNormalizer.normalizeWithEncoding(sourceURL);
		}

		if (Validator.isNull(sourceURL)) {
			return sourceURL;
		}

		if (sourceURL.startsWith(StringPool.CARET)) {
			sourceURL = sourceURL.substring(1);
		}

		if (sourceURL.startsWith(StringPool.SLASH)) {
			sourceURL = sourceURL.substring(1);
		}

		return StringPool.CARET + sourceURL;
	}

	private RedirectEntry _updateChainedRedirectEntries(
			String groupBaseURL, RedirectEntry redirectEntry)
		throws PortalException {

		List<RedirectEntry> chainedRedirectEntries =
			redirectEntryLocalService.getRedirectEntries(
				redirectEntry.getGroupId(),
				groupBaseURL + StringPool.SLASH + redirectEntry.getSourceURL());

		for (RedirectEntry chainedRedirectEntry : chainedRedirectEntries) {
			chainedRedirectEntry.setDestinationURL(
				redirectEntry.getDestinationURL());

			RedirectEntry updatedRedirectEntry =
				redirectEntryLocalService.updateRedirectEntry(
					chainedRedirectEntry);

			RedirectEntry destinationRedirectEntry =
				redirectEntryLocalService.fetchRedirectEntry(
					redirectEntry.getGroupId(),
					StringUtil.removeSubstring(
						updatedRedirectEntry.getDestinationURL(),
						groupBaseURL + StringPool.SLASH));

			if (destinationRedirectEntry == null) {
				continue;
			}

			_checkMustNotFormALoopWithAnotherRedirectEntry(
				updatedRedirectEntry.getDestinationURL(), groupBaseURL,
				destinationRedirectEntry.getSourceURL());
		}

		RedirectEntry chainedRedirectEntry =
			redirectEntryLocalService.fetchRedirectEntry(
				redirectEntry.getGroupId(),
				StringUtil.removeSubstring(
					redirectEntry.getDestinationURL(),
					groupBaseURL + StringPool.SLASH));

		if (chainedRedirectEntry != null) {
			redirectEntry.setDestinationURL(
				chainedRedirectEntry.getDestinationURL());

			return redirectEntryLocalService.updateRedirectEntry(redirectEntry);
		}

		return redirectEntry;
	}

	private void _updatePriorities(List<RedirectEntry> redirectEntries) {
		for (int i = 0; i < redirectEntries.size(); i++) {
			RedirectEntry redirectEntry = redirectEntries.get(i);

			if (redirectEntry.getPriority() == i) {
				continue;
			}

			redirectEntry.setPriority(i);

			redirectEntries.set(
				i, redirectEntryPersistence.update(redirectEntry));
		}
	}

	private void _validate(
			String destinationURL, long groupId, long redirectEntryId,
			String sourceURL, int type, String userAgent)
		throws PortalException {

		if (Validator.isNull(destinationURL)) {
			throw new RequiredRedirectEntryDestinationURLException();
		}

		if (Validator.isNull(sourceURL)) {
			throw new RequiredRedirectEntrySourceURLException();
		}

		if (type == RedirectEntryConstants.TYPE_ALIAS) {
			if (sourceURL.startsWith(StringPool.SLASH)) {
				throw new LayoutFriendlyURLException(
					LayoutFriendlyURLException.DOES_NOT_START_WITH_SLASH);
			}

			int exceptionType = LayoutImpl.validateFriendlyURL(
				StringPool.SLASH + sourceURL, true);

			if (exceptionType != -1) {
				throw new LayoutFriendlyURLException(exceptionType);
			}

			_layoutLocalServiceHelper.validateFriendlyURLKeyword(
				StringPool.SLASH + sourceURL);

			if (!Objects.equals(
					userAgent, RedirectEntryConstants.USER_AGENT_ALL)) {

				throw new RedirectEntryUserAgentException(
					"Invalid user agent \"" + userAgent + "\" for an alias");
			}
		}
		else if (type == RedirectEntryConstants.TYPE_PATTERN) {
			int destinationURLMaxLength = ModelHintsUtil.getMaxLength(
				RedirectEntry.class.getName(), "destinationURL");

			if (destinationURL.length() > destinationURLMaxLength) {
				throw new RedirectEntryDestinationURLException.
					MustNotExceedMaximumLength(destinationURLMaxLength);
			}

			int sourceURLMaxLength = ModelHintsUtil.getMaxLength(
				RedirectEntry.class.getName(), "sourceURL");

			if (sourceURL.length() > sourceURLMaxLength) {
				throw new RedirectEntrySourceURLException.
					MustNotExceedMaximumLength(sourceURLMaxLength);
			}

			try {
				Pattern.compile(sourceURL);
			}
			catch (PatternSyntaxException patternSyntaxException) {
				throw new RedirectEntrySourceURLException.MustBeValidPattern(
					sourceURL, patternSyntaxException);
			}

			if (!Objects.equals(
					userAgent, RedirectEntryConstants.USER_AGENT_ALL) &&
				!Objects.equals(
					userAgent, RedirectEntryConstants.USER_AGENT_BOT) &&
				!Objects.equals(
					userAgent, RedirectEntryConstants.USER_AGENT_HUMAN)) {

				throw new RedirectEntryUserAgentException(
					"Invalid user agent \"" + userAgent + "\"");
			}
		}
		else {
			throw new RedirectEntryTypeException("Invalid type " + type);
		}

		RedirectEntry redirectEntry = redirectEntryPersistence.fetchByG_S_T_U(
			groupId, sourceURL, type, userAgent);

		if ((redirectEntry != null) &&
			(redirectEntry.getRedirectEntryId() != redirectEntryId)) {

			throw new DuplicateRedirectEntrySourceURLException();
		}
	}

	@Reference
	private FriendlyURLNormalizer _friendlyURLNormalizer;

	@Reference
	private LayoutLocalServiceHelper _layoutLocalServiceHelper;

	@Reference
	private RedirectNotFoundEntryLocalService
		_redirectNotFoundEntryLocalService;

	@Reference
	private RedirectNotFoundEntryPersistence _redirectNotFoundEntryPersistence;

	@Reference
	private ResourceLocalService _resourceLocalService;

}