<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<%
FDSSampleDisplayContext fdsSampleDisplayContext = (FDSSampleDisplayContext)request.getAttribute(FDSSampleWebKeys.FDS_SAMPLE_DISPLAY_CONTEXT);
%>

<frontend-data-set:headless-display
	additionalProps="<%= fdsSampleDisplayContext.getFDSVisualizationModeCETAdditionalProps() %>"
	apiURL="<%= fdsSampleDisplayContext.getAPIURL() %>"
	emptyState="<%= fdsSampleDisplayContext.getEmptyState() %>"
	id="<%= FDSSampleFDSNames.FDS_VISUALIZATION_MODE_CET %>"
	itemsPerPage="<%= 10 %>"
	propsTransformer="{FDSVisualizationModeCETPropsTransformer} from frontend-data-set-sample-web"
	selectedItemsKey="id"
	selectionType="multiple"
	showSelectAll="<%= true %>"
	style="fluid"
/>