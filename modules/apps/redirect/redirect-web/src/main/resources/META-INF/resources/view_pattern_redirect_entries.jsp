<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<%
PatternRedirectEntriesDisplayContext patternRedirectEntriesDisplayContext = (PatternRedirectEntriesDisplayContext)request.getAttribute(PatternRedirectEntriesDisplayContext.class.getName());

SearchContainer<RedirectEntry> patternRedirectEntriesSearchContainer = patternRedirectEntriesDisplayContext.getSearchContainer();
%>

<c:if test="<%= !patternRedirectEntriesDisplayContext.isStagingGroup() %>">
	<clay:management-toolbar
		managementToolbarDisplayContext="<%= patternRedirectEntriesDisplayContext.getPatternRedirectEntriesManagementToolbarDisplayContext() %>"
		propsTransformer="{RedirectManagementToolbarPropsTransformer} from redirect-web"
	/>
</c:if>

<div class="redirect-entries">
	<clay:container-fluid
		fullWidth="<%= true %>"
	>
		<c:if test="<%= patternRedirectEntriesDisplayContext.isStagingGroup() %>">
			<div class="lfr-search-container">
				<clay:alert
					displayType="info"
					message="redirections-are-unavailable-in-staged-sites"
				/>
			</div>
		</c:if>

		<c:if test="<%= patternRedirectEntriesDisplayContext.isLiveGroup() %>">
			<div class="lfr-search-container">
				<clay:alert
					displayType="warning"
					message="redirect-functionality-may-not-work-as-expected-in-the-staging-environment"
				/>
			</div>
		</c:if>

		<aui:form action="<%= patternRedirectEntriesDisplayContext.getActionURL() %>" cssClass="container-fluid" name="fm">
			<aui:input name="redirect" type="hidden" value="<%= currentURL %>" />

			<c:choose>
				<c:when test="<%= patternRedirectEntriesSearchContainer.hasResults() %>">
					<liferay-ui:search-container
						id="<%= patternRedirectEntriesDisplayContext.getSearchContainerId() %>"
						searchContainer="<%= patternRedirectEntriesSearchContainer %>"
					>
						<liferay-ui:search-container-row
							className="com.liferay.redirect.model.RedirectEntry"
							keyPropertyName="redirectEntryId"
							modelVar="redirectEntry"
						>

							<%
							row.setData(
								HashMapBuilder.<String, Object>put(
									"actions", patternRedirectEntriesDisplayContext.getAvailableActions(redirectEntry)
								).build());
							%>

							<liferay-ui:search-container-column-text
								cssClass="table-cell-expand-smallest"
								name="priority"
								value="<%= String.valueOf(redirectEntry.getPriority() + 1) %>"
							/>

							<liferay-ui:search-container-column-text
								cssClass="table-cell-expand table-cell-text-truncate-reverse"
								name="pattern-field-label"
							>

								<%
								String sourceURL = redirectEntry.getSourceURL();
								%>

								<bdi data-title="<%= HtmlUtil.escapeAttribute(sourceURL) %>">
									<%= HtmlUtil.escape(sourceURL) %>
								</bdi>
							</liferay-ui:search-container-column-text>

							<liferay-ui:search-container-column-text
								cssClass="table-cell-expand table-cell-text-truncate-reverse"
								name="destination-url"
							>

								<%
								String destinationURL = redirectEntry.getDestinationURL();
								%>

								<bdi data-title="<%= HtmlUtil.escapeAttribute(destinationURL) %>">
									<%= HtmlUtil.escape(destinationURL) %>
								</bdi>
							</liferay-ui:search-container-column-text>

							<liferay-ui:search-container-column-text
								cssClass="table-cell-expand-smallest"
								name="type"
							>
								<c:choose>
									<c:when test="<%= redirectEntry.isPermanent() %>">
										<liferay-ui:message arguments="<%= HttpServletResponse.SC_MOVED_PERMANENTLY %>" key="permanent-x" />
									</c:when>
									<c:otherwise>
										<liferay-ui:message arguments="<%= HttpServletResponse.SC_FOUND %>" key="temporary-x" />
									</c:otherwise>
								</c:choose>
							</liferay-ui:search-container-column-text>

							<liferay-ui:search-container-column-text
								cssClass="table-cell-expand-smallest"
								name="user-agent"
							>
								<liferay-ui:message key="<%= RedirectEntryConstants.getUserAgentLabel(redirectEntry.getUserAgent()) %>" />
							</liferay-ui:search-container-column-text>

							<liferay-ui:search-container-column-text
								cssClass="table-cell-expand-smallest"
								name="expiration"
							>
								<c:choose>
									<c:when test="<%= Validator.isNull(redirectEntry.getExpirationDate()) %>">
										<%= StringPool.DASH %>
									</c:when>
									<c:when test="<%= DateUtil.compareTo(redirectEntry.getExpirationDate(), DateUtil.newDate()) <= 0 %>">
										<strong><liferay-ui:message key="expired" /></strong>
									</c:when>
									<c:otherwise>
										<%= patternRedirectEntriesDisplayContext.formatExpirationDate(redirectEntry.getExpirationDate()) %>
									</c:otherwise>
								</c:choose>
							</liferay-ui:search-container-column-text>

							<liferay-ui:search-container-column-text>
								<clay:dropdown-actions
									aria-label='<%= LanguageUtil.get(request, "show-actions") %>'
									dropdownItems="<%= patternRedirectEntriesDisplayContext.getActionDropdownItems(redirectEntry) %>"
								/>
							</liferay-ui:search-container-column-text>
						</liferay-ui:search-container-row>

						<liferay-ui:search-iterator
							markupView="lexicon"
						/>
					</liferay-ui:search-container>
				</c:when>
				<c:otherwise>
					<liferay-frontend:empty-result-message
						animationType="<%= AnimationType.EMPTY %>"
						description='<%= LanguageUtil.get(request, "redirect-patterns-description") %>'
						title='<%= LanguageUtil.get(request, "no-patterns-were-found") %>'
					/>
				</c:otherwise>
			</c:choose>
		</aui:form>
	</clay:container-fluid>
</div>