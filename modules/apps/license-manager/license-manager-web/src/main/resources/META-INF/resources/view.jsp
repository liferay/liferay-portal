<%--
/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<clay:navigation-bar
	navigationItems='<%=
		new JSPNavigationItemList(pageContext) {
			{
				add(
					navigationItem -> {
						navigationItem.setActive(true);
						navigationItem.setLabel(LanguageUtil.get(httpServletRequest, "licenses"));
					});
			}
		}
	%>'
/>

<%
String entitlementActivationPath = (String)request.getAttribute(LicenseManagerWebKeys.ENTITLEMENT_ACTIVATION_PATH);
%>

<c:if test="<%= entitlementActivationPath != null %>">
	<clay:container-fluid
		cssClass="container-form-lg"
	>
		<clay:sheet
			size="fluid"
		>
			<iframe allowTransparency="true" class="border-0 w-100" frameborder="0" id="<portlet:namespace />iframe" scrolling="no" src="<%= themeDisplay.getPathMain() + entitlementActivationPath %>?p_l_id=<%= themeDisplay.getPlid() %>&p_p_state=pop_up"></iframe>
		</clay:sheet>
	</clay:container-fluid>

	<aui:script use="aui-autosize-iframe">
		var iframe = A.one('#<portlet:namespace />iframe');

		if (iframe) {
			iframe.plug(A.Plugin.AutosizeIframe);
		}
	</aui:script>
</c:if>