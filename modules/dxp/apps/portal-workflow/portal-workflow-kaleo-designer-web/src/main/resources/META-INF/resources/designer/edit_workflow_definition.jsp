<%--
/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/designer/init.jsp" %>

<%
KaleoDefinitionVersion currentKaleoDefinitionVersion = (KaleoDefinitionVersion)request.getAttribute(KaleoDesignerWebKeys.KALEO_DRAFT_DEFINITION);

portletDisplay.setShowBackIcon(true);
portletDisplay.setURLBack(kaleoDesignerDisplayContext.getBackURL(renderRequest));

boolean view = Objects.equals(request.getParameter(WorkflowWebKeys.WORKFLOW_JSP_STATE), "view");

String titleKey = "new-workflow-definition";

if (currentKaleoDefinitionVersion != null) {
	titleKey = "edit-workflow-definition";

	if (view) {
		titleKey = "view-workflow-definition";
	}
}

renderResponse.setTitle(LanguageUtil.get(request, titleKey));
%>

<react:component
	module="{DefinitionBuilder} from portal-workflow-kaleo-designer-web"
	props='<%=
		HashMapBuilder.<String, Object>put(
			"accountEntryId", ParamUtil.getLong(liferayPortletRequest, "accountEntryId")
		).put(
			"allowScriptContentToBeExecutedOrIncluded", kaleoDesignerDisplayContext.isAllowScriptContentToBeExecutedOrIncluded()
		).put(
			"definitionName", (currentKaleoDefinitionVersion == null) ? null : currentKaleoDefinitionVersion.getName()
		).put(
			"definitionVersions", (currentKaleoDefinitionVersion == null) ? null : kaleoDesignerDisplayContext.getKaleoDefinitionVersionsJSONArray(currentKaleoDefinitionVersion)
		).put(
			"displayNames", LocaleUtil.toDisplayNames(LanguageUtil.getAvailableLocales(), locale)
		).put(
			"functionActionExecutors", kaleoDesignerDisplayContext.getFunctionActionExecutorsJSONArray()
		).put(
			"groupExternalReferenceCode", kaleoDesignerDisplayContext.getGroupExternalReferenceCode(renderRequest)
		).put(
			"isView", view || kaleoDesignerDisplayContext.isReadOnly()
		).put(
			"languageIds", LocaleUtil.toLanguageIds(LanguageUtil.getAvailableLocales())
		).put(
			"mcpServersURL", kaleoDesignerDisplayContext.getMCPServersURL(renderRequest)
		).put(
			"portletNamespace", PortalUtil.getPortletNamespace(KaleoDesignerPortletKeys.KALEO_DESIGNER)
		).put(
			"scope", kaleoDesignerDisplayContext.getScope(renderRequest)
		).put(
			"scriptManagementConfigurationPortletURL", kaleoDesignerDisplayContext.getScriptManagementConfigurationPortletURL()
		).put(
			"statuses", kaleoDesignerDisplayContext.getStatusesJSONArray()
		).put(
			"timeZoneId", kaleoDesignerDisplayContext.getTimeZoneId()
		).put(
			"title", (currentKaleoDefinitionVersion == null) ? LanguageUtil.get(request, "new-workflow") : currentKaleoDefinitionVersion.getTitle(locale)
		).put(
			"translations", (currentKaleoDefinitionVersion == null) ? new HashMap<>() : currentKaleoDefinitionVersion.getTitleMap()
		).put(
			"version", (currentKaleoDefinitionVersion == null) ? "0" : currentKaleoDefinitionVersion.getVersion()
		).build()
	%>'
/>