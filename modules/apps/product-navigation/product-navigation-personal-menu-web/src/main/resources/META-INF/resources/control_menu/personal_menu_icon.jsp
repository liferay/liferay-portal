<%--
/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<li class="control-menu-nav-item">
	<span class="user-avatar-link">
		<liferay-product-navigation:personal-menu
			user="<%= user %>"
		/>

		<%
		PersonalMenuDisplayContext personalMenuDisplayContext = new PersonalMenuDisplayContext(request);

		int notificationsCount = personalMenuDisplayContext.getNotificationsCount();
		%>

		<c:if test="<%= notificationsCount > 0 %>">

			<%
			String notificationsURL = personalMenuDisplayContext.getNotificationsURL();
			%>

			<a aria-label="<%= notificationsCount + StringPool.SPACE + LanguageUtil.get(request, "new-notification") %>" class="panel-notifications-count" href="<%= (notificationsURL != null) ? notificationsURL : null %>" title="<%= notificationsCount + StringPool.SPACE + LanguageUtil.get(request, "new-notification") %>">
				<clay:badge
					displayType="danger"
					label="<%= String.valueOf(notificationsCount) %>"
				/>
			</a>
		</c:if>
	</span>
</li>