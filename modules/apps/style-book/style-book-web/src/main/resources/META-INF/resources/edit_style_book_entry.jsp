<%--
/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<%
EditStyleBookEntryDisplayContext editStyleBookEntryDisplayContext = (EditStyleBookEntryDisplayContext)request.getAttribute(EditStyleBookEntryDisplayContext.class.getName());

request.setAttribute(ProductNavigationControlMenuWebKeys.HIDE_APPLICATIONS_MENU, Boolean.TRUE);
request.setAttribute(ProductNavigationControlMenuWebKeys.HIDE_NAVIGATION_SIDEBAR, Boolean.TRUE);
%>

<div>
	<react:component
		module="{StyleBookEditor} from style-book-web"
		props="<%= editStyleBookEntryDisplayContext.getStyleBookEditorData() %>"
	/>
</div>