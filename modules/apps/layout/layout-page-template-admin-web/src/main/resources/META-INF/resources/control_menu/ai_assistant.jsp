<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/control_menu/init.jsp" %>

<%
LayoutPageTemplatesAdminDisplayContext layoutPageTemplatesAdminDisplayContext = (LayoutPageTemplatesAdminDisplayContext)request.getAttribute(LayoutPageTemplateAdminWebKeys.LAYOUT_PAGE_TEMPLATES_ADMIN_DISPLAY_CONTEXT);
%>

<li class="control-menu-nav-item">
	<react:component
		module="{LayoutPageTemplateAIAssistantTriggerButton} from layout-page-template-admin-web"
		props="<%= layoutPageTemplatesAdminDisplayContext.getAIAssistantProps() %>"
	/>
</li>