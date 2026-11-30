<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<clay:stripe
	displayType="warning"
>
	<liferay-ui:message key="segments-are-deprecated-and-will-be-replaced-by-audiences" />

	<c:if test='<%= FeatureFlagManagerUtil.isEnabled(themeDisplay.getCompanyId(), "LPD-109242") %>'>

		<%
		PortletURL audiencesURL = PortalUtil.getControlPanelPortletURL(request, AudiencesPortletKeys.AUDIENCES, PortletRequest.RENDER_PHASE);

		String audiencesLinkStartTag = "<a class=\"text-decoration-underline\" href=\"" + HtmlUtil.escapeHREF(audiencesURL.toString()) + "\" target=\"_blank\">";
		%>

		<liferay-ui:message arguments='<%= new String[] {audiencesLinkStartTag, "</a>"} %>' key="convert-this-segment-to-an-audience-in-the-audience-administration" translateArguments="<%= false %>" />
	</c:if>

	<liferay-learn:message
		key="deprecated-features"
		resource="frontend-js-components-web"
	/>
</clay:stripe>