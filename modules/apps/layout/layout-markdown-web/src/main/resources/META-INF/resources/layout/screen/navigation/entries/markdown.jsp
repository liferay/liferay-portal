<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<%
LayoutMarkdownDisplayContext layoutMarkdownDisplayContext = (LayoutMarkdownDisplayContext)request.getAttribute(LayoutMarkdownWebKeys.LAYOUT_MARKDOWN_DISPLAY_CONTEXT);
%>

<portlet:actionURL copyCurrentRenderParameters="<%= true %>" name="/layout/edit_markdown" var="editMarkdownURL" />

<h2 class="mb-4 text-7"><liferay-ui:message key="markdown" /></h2>

<liferay-frontend:edit-form
	action="<%= editMarkdownURL %>"
	cssClass="pt-0"
	method="post"
	name="fm"
	wrappedFormContent="<%= false %>"
>
	<aui:input name="redirect" type="hidden" value="<%= currentURL %>" />
	<aui:input name="backURL" type="hidden" value="<%= layoutMarkdownDisplayContext.getBackURL() %>" />
	<aui:input name="plid" type="hidden" value="<%= layoutMarkdownDisplayContext.getPlid() %>" />

	<liferay-frontend:edit-form-body>
		<clay:sheet
			cssClass="ml-0"
		>
			<clay:sheet-section>
				<h3 class="mb-4"><liferay-ui:message key="settings" /></h3>

				<div>
					<span aria-hidden="true" class="loading-animation"></span>

					<react:component
						module="{MarkdownSettings} from layout-markdown-web"
						props="<%= layoutMarkdownDisplayContext.getMarkdownSettingsProps() %>"
						servletContext="<%= application %>"
					/>
				</div>
			</clay:sheet-section>
		</clay:sheet>
	</liferay-frontend:edit-form-body>

	<liferay-frontend:edit-form-footer>
		<liferay-frontend:edit-form-buttons
			redirect="<%= layoutMarkdownDisplayContext.getBackURL() %>"
		/>
	</liferay-frontend:edit-form-footer>
</liferay-frontend:edit-form>