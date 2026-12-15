<%--
/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/unsubscribe/init.jsp" %>

<c:if test='<%= SessionMessages.contains(renderRequest, "unsubscribed") %>'>

	<%
	String subscriptionTitle = (String)SessionMessages.get(renderRequest, "subscriptionTitle");
	String unsubscribedEmailAddress = (String)SessionMessages.get(renderRequest, "unsubscribedEmailAddress");

	PortletURL manageSubscriptionsURL = PortletProviderUtil.getPortletURL(request, Subscription.class.getName(), PortletProvider.Action.MANAGE);

	if (manageSubscriptionsURL != null) {
		manageSubscriptionsURL.setWindowState(LiferayWindowState.MAXIMIZED);
	}
	%>

	<div class="successful">
		<clay:icon
			cssClass="unsubscribe-success-icon"
			symbol="check-circle"
		/>

		<h3>
			<liferay-ui:message key="unsubscribe-successful" />
		</h3>

		<p>
			<c:choose>
				<c:when test="<%= Validator.isNotNull(subscriptionTitle) %>">
					<liferay-ui:message arguments="<%= subscriptionTitle %>" key="you-have-been-removed-from-x" />
				</c:when>
				<c:otherwise>
					<liferay-ui:message key="you-are-already-unsubscribed" />
				</c:otherwise>
			</c:choose>
		</p>

		<c:if test="<%= Validator.isNotNull(unsubscribedEmailAddress) %>">
			<p>
				<liferay-ui:message arguments="<%= unsubscribedEmailAddress %>" key="we-will-not-send-you-emails-to-x-anymore" />
			</p>
		</c:if>

		<c:if test="<%= manageSubscriptionsURL != null %>">
			<p class="help">
				<div class="h4">
					<liferay-ui:message key="did-you-unsubscribe-by-accident" />
				</div>

				<a href="<%= manageSubscriptionsURL.toString() %>">
					<liferay-ui:message key="manage-your-subscriptions" />
				</a>
			</p>
		</c:if>
	</div>
</c:if>