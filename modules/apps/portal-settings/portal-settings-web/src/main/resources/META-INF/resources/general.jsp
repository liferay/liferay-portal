<%--
/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<aui:input name="<%= Constants.CMD %>" type="hidden" value="<%= Constants.UPDATE %>" />

<div class="h4"><liferay-ui:message key="main-configuration" /></div>

<aui:model-context bean="<%= company %>" model="<%= Company.class %>" />

<%
CompanyInfo companyInfo = company.getCompanyInfo();
%>

<clay:row>
	<clay:col
		md="6"
	>
		<liferay-ui:error exception="<%= CompanyNameException.class %>" message="please-enter-a-valid-name" />

		<aui:input bean="<%= companyInfo %>" model="<%= CompanyInfo.class %>" name="name" />

		<liferay-ui:error exception="<%= CompanyMxException.class %>" message="please-enter-a-valid-mail-domain" />

		<aui:input disabled="<%= !PropsValues.COMPANY_MX_UPDATE || DBPartition.isCurrentCompanyRestricted() %>" label="mail-domain" name="mx" />

		<liferay-ui:error exception="<%= CompanyVirtualHostException.class %>" message="please-enter-a-valid-virtual-host" />

		<aui:input bean="<%= VirtualHostLocalServiceUtil.fetchCompanyDefaultVirtualHost(company.getCompanyId()) %>" fieldParam="virtualHostname" label="virtual-host" model="<%= VirtualHost.class %>" name="hostname" />
	</clay:col>

	<clay:col
		md="6"
	>
		<aui:input label="cdn-host-http" name='<%= "settings--" + PropsKeys.CDN_HOST_HTTP + "--" %>' type="text" value="<%= PrefsPropsUtil.getString(company.getCompanyId(), PropsKeys.CDN_HOST_HTTP, PropsValues.CDN_HOST_HTTP) %>" />

		<aui:input label="cdn-host-https" name='<%= "settings--" + PropsKeys.CDN_HOST_HTTPS + "--" %>' type="text" value="<%= PrefsPropsUtil.getString(company.getCompanyId(), PropsKeys.CDN_HOST_HTTPS, PropsValues.CDN_HOST_HTTPS) %>" />

		<aui:input label="enable-cdn-dynamic-resources" name='<%= "settings--" + PropsKeys.CDN_DYNAMIC_RESOURCES_ENABLED + "--" %>' type="checkbox" value="<%= PrefsPropsUtil.getBoolean(company.getCompanyId(), PropsKeys.CDN_DYNAMIC_RESOURCES_ENABLED, PropsValues.CDN_DYNAMIC_RESOURCES_ENABLED) %>" />
	</clay:col>
</clay:row>

<div class="h4"><liferay-ui:message key="navigation" /></div>

<clay:row>
	<clay:col
		md="6"
	>
		<liferay-ui:error exception="<%= CompanyHomeURLException.class %>" message="please-enter-a-valid-home-url" />

		<aui:input bean="<%= companyInfo %>" helpMessage="home-url-help" label="home-url" model="<%= CompanyInfo.class %>" name="homeURL" />

		<aui:input helpMessage="default-landing-page-help" label="default-landing-page" name='<%= "settings--" + PropsKeys.DEFAULT_LANDING_PAGE_PATH + "--" %>' type="text" value="<%= PrefsPropsUtil.getString(company.getCompanyId(), PropsKeys.DEFAULT_LANDING_PAGE_PATH, PropsValues.DEFAULT_LANDING_PAGE_PATH) %>" />
	</clay:col>

	<clay:col
		md="6"
	>
		<aui:input helpMessage="default-logout-page-help" label="default-logout-page" name='<%= "settings--" + PropsKeys.DEFAULT_LOGOUT_PAGE_PATH + "--" %>' type="text" value="<%= PrefsPropsUtil.getString(company.getCompanyId(), PropsKeys.DEFAULT_LOGOUT_PAGE_PATH, PropsValues.DEFAULT_LOGOUT_PAGE_PATH) %>" />
	</clay:col>
</clay:row>

<div class="h4"><liferay-ui:message key="additional-information" /></div>

<clay:row>
	<clay:col
		md="6"
	>
		<aui:input bean="<%= companyInfo %>" model="<%= CompanyInfo.class %>" name="legalName" />

		<aui:input bean="<%= companyInfo %>" model="<%= CompanyInfo.class %>" name="legalId" />

		<aui:input bean="<%= companyInfo %>" model="<%= CompanyInfo.class %>" name="legalType" />

		<aui:input bean="<%= companyInfo %>" model="<%= CompanyInfo.class %>" name="sicCode" />
	</clay:col>

	<clay:col
		md="6"
	>
		<aui:input bean="<%= companyInfo %>" model="<%= CompanyInfo.class %>" name="tickerSymbol" />

		<aui:input bean="<%= companyInfo %>" model="<%= CompanyInfo.class %>" name="industry" />

		<aui:input bean="<%= companyInfo %>" model="<%= CompanyInfo.class %>" name="type" />
	</clay:col>
</clay:row>