<%--
/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<%
long mfaTimeBasedOTPFailedAttemptsRetryTimeout = GetterUtil.getLong(request.getAttribute(MFATimeBasedOTPWebKeys.MFA_TIME_BASED_OTP_FAILED_ATTEMPTS_RETRY_TIMEOUT));
%>

<c:if test="<%= mfaTimeBasedOTPFailedAttemptsRetryTimeout > 0 %>">
	<div class="alert alert-danger">
		<liferay-ui:message arguments="<%= mfaTimeBasedOTPFailedAttemptsRetryTimeout %>" key="maximum-allowed-attempts-error" translateArguments="<%= false %>" />
	</div>
</c:if>

<h3>
	<liferay-ui:message key="please-enter-the-otp-from-the-application" />
</h3>

<aui:input autocomplete="off" label="mfa-timebased-otp" name="mfaTimeBasedOTP" showRequiredLabel="yes" />

<aui:button-row>
	<aui:button type="submit" value="submit" />
</aui:button-row>