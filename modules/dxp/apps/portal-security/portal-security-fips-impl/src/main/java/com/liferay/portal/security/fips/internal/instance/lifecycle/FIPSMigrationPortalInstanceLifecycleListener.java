/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.fips.internal.instance.lifecycle;

import com.liferay.expando.kernel.model.ExpandoBridge;
import com.liferay.expando.kernel.model.ExpandoColumnConstants;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.instance.lifecycle.BasePortalInstanceLifecycleListener;
import com.liferay.portal.instance.lifecycle.EveryNodeEveryStartup;
import com.liferay.portal.instance.lifecycle.PortalInstanceLifecycleListener;
import com.liferay.portal.kernel.dao.orm.ActionableDynamicQuery;
import com.liferay.portal.kernel.dao.orm.Property;
import com.liferay.portal.kernel.dao.orm.PropertyFactoryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.RememberMeToken;
import com.liferay.portal.kernel.model.Ticket;
import com.liferay.portal.kernel.model.TicketConstants;
import com.liferay.portal.kernel.security.fips.FIPSApplicationStateMachineUtil;
import com.liferay.portal.kernel.security.fips.FIPSAuditEvent;
import com.liferay.portal.kernel.security.fips.FIPSAuditUtil;
import com.liferay.portal.kernel.service.PasswordTrackerLocalService;
import com.liferay.portal.kernel.service.RememberMeTokenLocalService;
import com.liferay.portal.kernel.service.TicketLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.security.fips.internal.security.pwd.PlaintextPasswordHasher;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Manuele Castro
 */
@Component(enabled = false, service = PortalInstanceLifecycleListener.class)
public class FIPSMigrationPortalInstanceLifecycleListener
	extends BasePortalInstanceLifecycleListener
	implements EveryNodeEveryStartup {

	@Override
	public void portalInstanceRegistered(Company company) throws Exception {
		try {
			_checkPlaintextPasswords(company.getCompanyId());

			_deleteSignInTokens(company);
		}
		catch (Throwable throwable) {
			FIPSApplicationStateMachineUtil.error("Migration", throwable);
		}
	}

	private void _checkPlaintextPasswords(long companyId)
		throws PortalException {

		PlaintextPasswordHasher plaintextPasswordHasher =
			new PlaintextPasswordHasher(
				_passwordTrackerLocalService, _userLocalService);

		long plaintextPasswordsCount =
			plaintextPasswordHasher.getPlaintextPasswordsCount(companyId);

		if (plaintextPasswordsCount > 0) {
			throw new PortalException(
				StringBundler.concat(
					"Company ", companyId, " has ", plaintextPasswordsCount,
					" plaintext passwords remaining. Run ",
					"\"fips:hashPlaintextPasswords\" with FIPS mode ",
					"disabled."));
		}
	}

	private long _deleteRememberMeTokens(long companyId)
		throws PortalException {

		ActionableDynamicQuery actionableDynamicQuery =
			_rememberMeTokenLocalService.getActionableDynamicQuery();

		actionableDynamicQuery.setCompanyId(companyId);
		actionableDynamicQuery.setPerformActionMethod(
			(RememberMeToken rememberMeToken) ->
				_rememberMeTokenLocalService.deleteRememberMeToken(
					rememberMeToken));

		long rememberMeTokensCount = actionableDynamicQuery.performCount();

		actionableDynamicQuery.performActions();

		return rememberMeTokensCount;
	}

	private void _deleteSignInTokens(Company company) throws PortalException {
		ExpandoBridge expandoBridge = company.getExpandoBridge();

		if (expandoBridge.hasAttribute(_EXPANDO_COLUMN_NAME)) {
			return;
		}

		FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
			"sign-in-tokens-deleted", FIPSAuditEvent.Severity.INFO);

		fipsAuditEvent.put("company-id", company.getCompanyId());
		fipsAuditEvent.put(
			"deleted-remember-me-tokens-count",
			_deleteRememberMeTokens(company.getCompanyId()));
		fipsAuditEvent.put(
			"deleted-tickets-count", _deleteTickets(company.getCompanyId()));

		expandoBridge.addAttribute(
			_EXPANDO_COLUMN_NAME, ExpandoColumnConstants.BOOLEAN, false, false);

		FIPSAuditUtil.write(fipsAuditEvent);
	}

	private long _deleteTickets(long companyId) throws PortalException {
		ActionableDynamicQuery actionableDynamicQuery =
			_ticketLocalService.getActionableDynamicQuery();

		actionableDynamicQuery.setAddCriteriaMethod(
			dynamicQuery -> {
				Property typeProperty = PropertyFactoryUtil.forName("type");

				dynamicQuery.add(
					typeProperty.in(
						new int[] {
							TicketConstants.TYPE_IMPERSONATE,
							TicketConstants.TYPE_ON_DEMAND_ADMIN_LOGIN,
							TicketConstants.TYPE_ON_DEMAND_USER_LOGIN,
							TicketConstants.TYPE_PASSWORD
						}));
			});
		actionableDynamicQuery.setCompanyId(companyId);
		actionableDynamicQuery.setPerformActionMethod(
			(Ticket ticket) -> _ticketLocalService.deleteTicket(ticket));

		long ticketsCount = actionableDynamicQuery.performCount();

		actionableDynamicQuery.performActions();

		return ticketsCount;
	}

	private static final String _EXPANDO_COLUMN_NAME =
		"fipsSignInTokensDeleted";

	@Reference
	private PasswordTrackerLocalService _passwordTrackerLocalService;

	@Reference
	private RememberMeTokenLocalService _rememberMeTokenLocalService;

	@Reference
	private TicketLocalService _ticketLocalService;

	@Reference
	private UserLocalService _userLocalService;

}