<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<%
EditRedirectEntryDisplayContext editRedirectEntryDisplayContext = (EditRedirectEntryDisplayContext)request.getAttribute(EditRedirectEntryDisplayContext.class.getName());

portletDisplay.setShowBackIcon(true);
portletDisplay.setURLBack(editRedirectEntryDisplayContext.getRedirect());

renderResponse.setTitle((editRedirectEntryDisplayContext.getRedirectEntryId() == 0) ? LanguageUtil.get(request, "new-pattern") : LanguageUtil.get(request, "edit-pattern"));
%>

<portlet:actionURL name="/redirect/edit_pattern_redirect_entry" var="editPatternRedirectEntryURL" />

<liferay-frontend:edit-form
	action="<%= editPatternRedirectEntryURL %>"
	method="post"
	name="fm"
	onSubmit="event.preventDefault();"
>
	<aui:input name="redirect" type="hidden" value="<%= editRedirectEntryDisplayContext.getRedirect() %>" />

	<c:if test="<%= editRedirectEntryDisplayContext.getRedirectEntryId() != 0 %>">
		<aui:input name="redirectEntryId" type="hidden" value="<%= editRedirectEntryDisplayContext.getRedirectEntryId() %>" />
	</c:if>

	<liferay-frontend:edit-form-body>
		<liferay-ui:error exception="<%= DuplicateRedirectEntrySourceURLException.class %>" focusField="sourceURL" message="a-pattern-with-the-same-regular-expression-and-user-agent-already-exists" />

		<liferay-ui:error exception="<%= RedirectEntryDestinationURLException.MustNotExceedMaximumLength.class %>" focusField="destinationURL">
			<liferay-ui:message arguments='<%= ModelHintsUtil.getMaxLength(RedirectEntry.class.getName(), "destinationURL") %>' key="please-enter-no-more-than-x-characters" translateArguments="<%= false %>" />
		</liferay-ui:error>

		<liferay-ui:error exception="<%= RedirectEntryExpirationDateException.class %>" focusField="expirationDate" message="expiration-date-must-be-a-future-date" />
		<liferay-ui:error exception="<%= RedirectEntrySourceURLException.MustBeValidPattern.class %>" focusField="sourceURL" message="please-enter-a-valid-regular-expression" />

		<liferay-ui:error exception="<%= RedirectEntrySourceURLException.MustNotExceedMaximumLength.class %>" focusField="sourceURL">
			<liferay-ui:message arguments='<%= ModelHintsUtil.getMaxLength(RedirectEntry.class.getName(), "sourceURL") %>' key="please-enter-no-more-than-x-characters" translateArguments="<%= false %>" />
		</liferay-ui:error>

		<liferay-ui:error exception="<%= RequiredRedirectEntryDestinationURLException.class %>" focusField="destinationURL" message="the-destination-url-must-be-specified" />
		<liferay-ui:error exception="<%= RequiredRedirectEntrySourceURLException.class %>" focusField="sourceURL" message="the-pattern-must-be-specified" />

		<aui:input helpMessage="pattern-help-message" label="pattern-field-label" name="sourceURL" required="<%= true %>" type="text" value="<%= editRedirectEntryDisplayContext.getSourceURL() %>" />

		<aui:input label="destination-url" name="destinationURL" required="<%= true %>" type="text" value="<%= editRedirectEntryDisplayContext.getDestinationURL() %>">
			<aui:validator name="urlAllowRelative" />
		</aui:input>

		<aui:select helpMessage="the-redirect-type-affects-how-search-engines-and-users-browsers-cache-treat-it" label="type" name="permanent">
			<aui:option selected="<%= editRedirectEntryDisplayContext.isRedirectEntryPermanent() %>" value="<%= true %>">
				<liferay-ui:message arguments="<%= HttpServletResponse.SC_MOVED_PERMANENTLY %>" key="permanent-x" />
			</aui:option>

			<aui:option selected="<%= editRedirectEntryDisplayContext.isRedirectEntryTemporary() %>" value="<%= false %>">
				<liferay-ui:message arguments="<%= HttpServletResponse.SC_FOUND %>" key="temporary-x" />
			</aui:option>
		</aui:select>

		<aui:select label="user-agent" name="userAgent" value="<%= editRedirectEntryDisplayContext.getUserAgent() %>">
			<aui:option label="all" value="<%= RedirectEntryConstants.USER_AGENT_ALL %>" />
			<aui:option label="bot" value="<%= RedirectEntryConstants.USER_AGENT_BOT %>" />
			<aui:option label="human" value="<%= RedirectEntryConstants.USER_AGENT_HUMAN %>" />
		</aui:select>

		<aui:input helpMessage="the-redirect-will-be-active-until-the-chosen-date.-leave-it-empty-to-avoid-expiration" name="expirationDate" type="date" value="<%= editRedirectEntryDisplayContext.getExpirationDateInputValue() %>" />
	</liferay-frontend:edit-form-body>

	<liferay-frontend:edit-form-footer>
		<liferay-frontend:edit-form-buttons
			redirect="<%= editRedirectEntryDisplayContext.getRedirect() %>"
			submitLabel="<%= editRedirectEntryDisplayContext.getSubmitButtonLabel() %>"
		/>
	</liferay-frontend:edit-form-footer>
</liferay-frontend:edit-form>

<liferay-frontend:component
	context='<%=
		HashMapBuilder.<String, Object>put(
			"redirectEntryPermanent", editRedirectEntryDisplayContext.isRedirectEntryPermanent()
		).put(
			"redirectEntrySourceURL", editRedirectEntryDisplayContext.getSourceURL()
		).put(
			"submitButtonLabel", editRedirectEntryDisplayContext.getSubmitButtonLabel()
		).build()
	%>'
	module="{editPatternRedirectEntry} from redirect-web"
/>