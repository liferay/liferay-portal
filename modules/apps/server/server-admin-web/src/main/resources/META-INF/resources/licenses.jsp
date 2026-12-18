<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<%
String dynamicIncludeKey = "com.liferay.server.admin.web#/licenses.jsp";
%>

<c:choose>
	<c:when test="<%= DynamicIncludeUtil.hasDynamicInclude(dynamicIncludeKey) %>">
		<liferay-util:dynamic-include key="<%= dynamicIncludeKey %>" />
	</c:when>
	<c:otherwise>
		<clay:alert
			displayType="info"
			message="license-management-is-not-available"
		/>
	</c:otherwise>
</c:choose>