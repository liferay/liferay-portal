<%--
/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<%
String filterBy = ParamUtil.getString(request, "filterBy", ContactsConstants.FILTER_BY_DEFAULT);

String name = ParamUtil.getString(request, "name");

boolean userPublicPage = false;

if (scopeGroup.isUser() && layout.isPublicLayout()) {
	userPublicPage = true;
}

LinkedHashMap<String, Object> params = LinkedHashMapBuilder.<String, Object>put(
	"inherit", Boolean.TRUE
).build();

if (userPublicPage) {
	params.put("socialRelation", new Long[] {scopeGroup.getClassPK()});
}
else if (filterBy.startsWith(ContactsConstants.FILTER_BY_TYPE)) {
	params.put("socialRelationType", new Long[] {themeDisplay.getUserId(), ContactsUtil.getSocialRelationType(filterBy)});
}

boolean hasUserGroup = true;

if (showOnlySiteMembers) {
	params.put("usersGroups", Long.valueOf(scopeGroup.getGroupId()));
}
else if (filterBy.startsWith(ContactsConstants.FILTER_BY_GROUP)) {
	long groupId = ContactsUtil.getGroupId(filterBy);

	hasUserGroup = GroupLocalServiceUtil.hasUserGroup(user.getUserId(), groupId);

	if (hasUserGroup) {
		params.put("usersGroups", groupId);
	}
}

List<BaseModel<?>> contacts = null;
int contactsCount = 0;

if (!hasUserGroup) {
	contacts = new ArrayList<BaseModel<?>>();
}
else if (userPublicPage) {
	List<User> users = UserLocalServiceUtil.getSocialUsers(scopeGroup.getClassPK(), SocialRelationConstants.TYPE_BI_CONNECTION, StringPool.EQUAL, 0, ContactsConstants.MAX_RESULT_COUNT, UserLastNameComparator.getInstance(true));

	contacts = new ArrayList<BaseModel<?>>(users);

	contactsCount = UserLocalServiceUtil.getSocialUsersCount(scopeGroup.getClassPK(), SocialRelationConstants.TYPE_BI_CONNECTION, StringPool.EQUAL);
}
else if (showOnlySiteMembers || !filterBy.equals(ContactsConstants.FILTER_BY_DEFAULT)) {
	List<User> users = UserLocalServiceUtil.search(company.getCompanyId(), name, WorkflowConstants.STATUS_APPROVED, params, 0, ContactsConstants.MAX_RESULT_COUNT, UserLastNameComparator.getInstance(true));

	contacts = new ArrayList<BaseModel<?>>(users);

	contactsCount = UserLocalServiceUtil.searchCount(themeDisplay.getCompanyId(), name, WorkflowConstants.STATUS_APPROVED, params);
}
else {
	contacts = EntryLocalServiceUtil.searchUsersAndContacts(themeDisplay.getCompanyId(), user.getUserId(), name, 0, ContactsConstants.MAX_RESULT_COUNT);
	contactsCount = EntryLocalServiceUtil.searchUsersAndContactsCount(themeDisplay.getCompanyId(), user.getUserId(), name);
}
%>

<div class="contacts-container container-fluid">
	<c:choose>
		<c:when test="<%= userPublicPage && (contactsCount <= 0) %>">
			<clay:row>
				<clay:col
					cssClass="contacts-center-home"
					size="12"
				>
					<h3 class="header-title">
						<liferay-ui:message arguments="<%= new Object[] {HtmlUtil.escape(scopeGroup.getDescriptiveName(locale)), String.valueOf(contactsCount)} %>" key='<%= userPublicPage ? "x-has-no-connections" : "x-has-no-contacts" %>' translateArguments="<%= false %>" />
					</h3>
				</clay:col>
			</clay:row>
		</c:when>
		<c:otherwise>
			<aui:form
				action="<%=
					PortletURLBuilder.createRenderURL(
						renderResponse
					).setWindowState(
						WindowState.NORMAL
					).buildString()
				%>"
				method="post"
				name="fm"
			>
				<aui:input name="<%= Constants.CMD %>" type="hidden" value="" />
				<aui:input name="redirect" type="hidden" value="" />
				<aui:input name="userIds" type="hidden" value="" />
				<aui:input name="type" type="hidden" value="" />

				<clay:row>
					<clay:col
						cssClass="d-flex justify-content-between toolbar"
						size="12"
					>
						<div class="filter-container">
							<clay:row>
								<clay:col
									cssClass="contact-group-filter form-inline"
								>
									<aui:input cssClass="mr-2" label="" name="checkAll" type="checkbox" />

									<c:if test="<%= !userPublicPage %>">
										<aui:select cssClass="contact-group-filter-select" inlineField="<%= true %>" label="" name="filterBy" value="<%= filterBy %>">
											<aui:option label="all" value="<%= ContactsConstants.FILTER_BY_DEFAULT %>" />

											<c:if test="<%= showOnlySiteMembers %>">
												<aui:option label="administrators" value="<%= ContactsConstants.FILTER_BY_ADMINS %>" />
											</c:if>

											<aui:option label="connections" value="<%= ContactsConstants.FILTER_BY_TYPE_BI_CONNECTION %>" />
											<aui:option label="following" value="<%= ContactsConstants.FILTER_BY_TYPE_UNI_FOLLOWER %>" />

											<c:if test="<%= !showOnlySiteMembers %>">
												<aui:option label="followers" value="<%= ContactsConstants.FILTER_BY_FOLLOWERS %>" />
												<aui:option label="my-contacts" value="<%= ContactsConstants.FILTER_BY_TYPE_MY_CONTACTS %>" />

												<%
												List<Group> groups = user.getGroups();
												%>

												<optgroup label="<liferay-ui:message key="members-of" />">

													<%
													for (Group curGroup : groups) {
													%>

														<aui:option label="<%= HtmlUtil.escape(curGroup.getDescriptiveName(locale)) %>" value="<%= ContactsConstants.FILTER_BY_GROUP + curGroup.getGroupId() %>" />

													<%
													}
													%>

												</optgroup>
											</c:if>
										</aui:select>
									</c:if>
								</clay:col>
							</clay:row>
						</div>

						<c:if test="<%= !showOnlySiteMembers && !userPublicPage %>">
							<aui:button cssClass="add-contact" id="addContact" value="add-contact" />
						</c:if>
					</clay:col>
				</clay:row>
			</aui:form>

			<clay:row
				cssClass="contacts-result-container lfr-app-column-view"
			>
				<clay:col
					cssClass="contacts-list"
					first="<%= true %>"
					width="4"
				>
					<div class="toggle-user">
						<clay:icon
							symbol="angle-left"
						/>
					</div>

					<div class="contacts-search lfr-search-column search-bar">
						<aui:input cssClass="search-input" id="name" label="" name="name" size="30" type="text" value="<%= HtmlUtil.escape(name) %>" />

						<clay:icon
							symbol="search"
						/>
					</div>

					<clay:row>
						<clay:col
							cssClass='<%= userPublicPage ? "contacts-result personal-contact-list" : "contacts-result" %>'
							size="12"
						>

							<%
							String lastNameAnchor = StringPool.SPACE;

							for (BaseModel<?> curContact : contacts) {
							%>

								<c:choose>
									<c:when test="<%= curContact instanceof User %>">

										<%
										User user2 = (User)curContact;

										String lastName = user2.getLastName();

										String curLastNameAnchor = LanguageUtil.get(request, "no-last-name");

										if (Validator.isNotNull(lastName)) {
											curLastNameAnchor = StringUtil.upperCase(lastName.substring(0, 1));
										}
										%>

										<c:if test="<%= !curLastNameAnchor.equals(lastNameAnchor) %>">

											<%
											lastNameAnchor = curLastNameAnchor;
											%>

											<div class="last-name-anchor">
												<a><liferay-ui:message key="<%= lastNameAnchor %>" /></a>
											</div>
										</c:if>

										<div class="lfr-contact">
											<div class="lfr-contact-checkbox">
												<input class="contact-ids" <%= (themeDisplay.getUserId() == user2.getUserId()) ? "disabled=\"true\"" : StringPool.BLANK %> name="contact-ids-<%= user2.getUserId() %>" type="checkbox" value="<%= user2.getUserId() %>" />
											</div>

											<liferay-portlet:renderURL var="viewUserSummaryURL" windowState="<%= LiferayWindowState.EXCLUSIVE.toString() %>">
												<portlet:param name="mvcPath" value="/contacts_center/view_resources.jsp" />
												<portlet:param name="userId" value="<%= String.valueOf(user2.getUserId()) %>" />
												<portlet:param name="portalUser" value="<%= Boolean.TRUE.toString() %>" />
											</liferay-portlet:renderURL>

											<div class="lfr-contact-grid-item" data-userId="<%= user2.getUserId() %>" data-viewSummaryURL="<%= viewUserSummaryURL %>">
												<div class="lfr-contact-thumb">
													<img alt="<%= HtmlUtil.escapeAttribute(user2.getFullName()) %>" src="<%= user2.getPortraitURL(themeDisplay) %>" />
												</div>

												<div class="lfr-contact-info">
													<div class="lfr-contact-name">
														<a>
															<c:if test="<%= Validator.isNotNull(user2.getLastName()) %>">
																<%= HtmlUtil.escape(user2.getLastName()) %>,
															</c:if>

															<%= HtmlUtil.escape(user2.getFirstName()) %>
														</a>
													</div>

													<div class="lfr-contact-extra">
														<%= HtmlUtil.escape(user2.getEmailAddress()) %>
													</div>
												</div>

												<div class="clear"><!-- --></div>
											</div>
										</div>
									</c:when>
									<c:otherwise>

										<%
										Entry entry = (Entry)curContact;

										String fullName = entry.getFullName();

										String curLastNameAnchor = LanguageUtil.get(request, "no-last-name");

										if (Validator.isNotNull(fullName)) {
											curLastNameAnchor = StringUtil.upperCase(fullName.substring(0, 1));
										}
										%>

										<c:if test="<%= !curLastNameAnchor.equals(lastNameAnchor) %>">

											<%
											lastNameAnchor = curLastNameAnchor;
											%>

											<div class="last-name-anchor">
												<a><liferay-ui:message key="<%= lastNameAnchor %>" /></a>
											</div>
										</c:if>

										<div class="lfr-contact">
											<div class="lfr-contact-checkbox">
												<input class="contact-ids" disabled="true" label="" name="contact-ids-<%= entry.getEntryId() %>" type="checkbox" value="<%= entry.getEntryId() %>" />
											</div>

											<liferay-portlet:renderURL var="viewContactSummaryURL" windowState="<%= LiferayWindowState.EXCLUSIVE.toString() %>">
												<portlet:param name="mvcPath" value="/contacts_center/view_resources.jsp" />
												<portlet:param name="redirect" value="<%= currentURL %>" />
												<portlet:param name="entryId" value="<%= String.valueOf(entry.getEntryId()) %>" />
												<portlet:param name="portalUser" value="<%= Boolean.FALSE.toString() %>" />
											</liferay-portlet:renderURL>

											<div class="lfr-contact-grid-item" data-userId="" data-viewSummaryURL="<%= viewContactSummaryURL %>">
												<div class="lfr-contact-thumb">
													<img alt="<%= HtmlUtil.escapeAttribute(fullName) %>" src="<%= themeDisplay.getPathImage() %>/user_male_portrait?img_id=0&t=" />
												</div>

												<div class="lfr-contact-info">
													<div class="lfr-contact-name">
														<a><%= HtmlUtil.escape(fullName) %></a>
													</div>

													<div class="lfr-contact-extra">
														<%= HtmlUtil.escape(entry.getEmailAddress()) %>
													</div>
												</div>

												<div class="clear"><!-- --></div>
											</div>
										</div>
									</c:otherwise>
								</c:choose>

							<%
							}
							%>

							<c:if test="<%= contactsCount > ContactsConstants.MAX_RESULT_COUNT %>">
								<div class="more-results">
									<a data-end="<%= ContactsConstants.MAX_RESULT_COUNT %>" data-lastNameAnchor="<%= lastNameAnchor %>" href="javascript:void(0);"><liferay-ui:message key="view-more" /> (<%= contactsCount - ContactsConstants.MAX_RESULT_COUNT %>)</a>
								</div>
							</c:if>
						</clay:col>
					</clay:row>
				</clay:col>

				<clay:col
					cssClass="contacts-container"
					width="8"
				>
					<div id="<portlet:namespace />userToolbarButtons"><!-- --></div>

					<div class="hide" id="<portlet:namespace />contactCenterToolbarButtons">
						<liferay-util:include page="/contacts_center/contacts_center_toolbar.jsp" servletContext="<%= application %>" />
					</div>

					<div id="<portlet:namespace />messageContainer"></div>

					<div id="<portlet:namespace />detailUserView">
						<c:choose>
							<c:when test="<%= userPublicPage %>">

								<%
								request.setAttribute(ContactsWebKeys.CONTACTS_USER, contacts.get(0));
								%>

								<liferay-util:include page="/view_user.jsp" servletContext="<%= application %>" />
							</c:when>
							<c:otherwise>
								<clay:row>
									<clay:col
										cssClass="contacts-center-home"
										width="12"
									>
										<c:choose>
											<c:when test="<%= !showOnlySiteMembers %>">
												<liferay-ui:header
													title="contacts-center"
												/>
											</c:when>
											<c:otherwise>
												<liferay-ui:header
													title="members"
												/>
											</c:otherwise>
										</c:choose>

										<%
										int allUsersCount = 0;

										if (userPublicPage || showOnlySiteMembers || !filterBy.equals(ContactsConstants.FILTER_BY_DEFAULT)) {
											allUsersCount = UserLocalServiceUtil.searchCount(themeDisplay.getCompanyId(), StringPool.BLANK, WorkflowConstants.STATUS_APPROVED, params);
										}
										else {
											allUsersCount = EntryLocalServiceUtil.searchUsersAndContactsCount(themeDisplay.getCompanyId(), themeDisplay.getUserId(), StringPool.BLANK);
										}

										params.put("socialRelationType", new Long[] {themeDisplay.getUserId(), Long.valueOf(SocialRelationConstants.TYPE_BI_CONNECTION)});

										int connectionUsersCount = UserLocalServiceUtil.searchCount(themeDisplay.getCompanyId(), null, WorkflowConstants.STATUS_APPROVED, params);

										params.put("socialRelationType", new Long[] {themeDisplay.getUserId(), Long.valueOf(SocialRelationConstants.TYPE_UNI_FOLLOWER)});

										int followingUsersCount = UserLocalServiceUtil.searchCount(themeDisplay.getCompanyId(), null, WorkflowConstants.STATUS_APPROVED, params);

										int followerUsersCount = SocialRelationLocalServiceUtil.getInverseRelationsCount(themeDisplay.getUserId(), SocialRelationConstants.TYPE_UNI_FOLLOWER);
										%>

										<clay:row>
											<clay:col
												cssClass="connections contacts-count"
												width="12"
											>
												<c:choose>
													<c:when test="<%= showOnlySiteMembers %>">
														<a href="javascript:void(0);"><liferay-ui:message arguments="<%= String.valueOf(connectionUsersCount) %>" key='<%= (connectionUsersCount == 1) ? "you-have-one-connection-in-this-site" : "you-have-x-connections-in-this-site" %>' translateArguments="<%= false %>" /></a>
													</c:when>
													<c:otherwise>
														<a href="javascript:void(0);"><liferay-ui:message arguments="<%= String.valueOf(connectionUsersCount) %>" key='<%= (connectionUsersCount == 1) ? "you-have-one-connection" : "you-have-x-connections" %>' translateArguments="<%= false %>" /></a>
													</c:otherwise>
												</c:choose>
											</clay:col>
										</clay:row>

										<clay:row>
											<clay:col
												cssClass="contacts-count followings"
												width="12"
											>
												<a href="javascript:void(0);"><liferay-ui:message arguments="<%= String.valueOf(followingUsersCount) %>" key='<%= showOnlySiteMembers ? "you-are-following-x-people-in-this-site" : "you-are-following-x-people" %>' translateArguments="<%= false %>" /></a>
											</clay:col>
										</clay:row>

										<c:if test="<%= !showOnlySiteMembers %>">
											<clay:row>
												<clay:col
													cssClass="contacts-count followers"
													size="12"
												>
													<a href="javascript:void(0);"><liferay-ui:message arguments="<%= String.valueOf(followerUsersCount) %>" key='<%= (followerUsersCount == 1) ? "you-have-one-follower" : "you-have-x-followers" %>' translateArguments="<%= false %>" /></a>
												</clay:col>
											</clay:row>

											<%
											int myContactsCount = EntryLocalServiceUtil.getEntriesCount(user.getUserId());
											%>

											<clay:row>
												<clay:col
													cssClass="contacts contacts-count"
													width="12"
												>
													<a href="javascript:void(0);"><liferay-ui:message arguments="<%= String.valueOf(myContactsCount) %>" key='<%= (myContactsCount == 1) ? "view-one-contact" : "view-my-x-contacts" %>' translateArguments="<%= false %>" /></a>
												</clay:col>
											</clay:row>
										</c:if>

										<clay:row>
											<clay:col
												cssClass="all contacts-count"
												width="12"
											>
												<a href="javascript:void(0);"><liferay-ui:message arguments="<%= String.valueOf(allUsersCount) %>" key='<%= (allUsersCount == 1) ? "view-one-user" : "view-all-x-users" %>' translateArguments="<%= false %>" /></a>
											</clay:col>
										</clay:row>

										<c:if test="<%= !showOnlySiteMembers && (connectionUsersCount <= 0) && (followingUsersCount <= 0) %>">
											<clay:row>
												<clay:col
													cssClass="contacts-center-introduction"
													width="12"
												>
													<liferay-ui:message key="contacts-center-lets-you-search-view-and-establish-social-relations-with-other-users" />
												</clay:col>
											</clay:row>
										</c:if>
									</clay:col>
								</clay:row>
							</c:otherwise>
						</c:choose>
					</div>

					<div id="<portlet:namespace />selectedUsersView"><!-- --></div>
				</clay:col>
			</clay:row>

			<aui:script use="aui-loading-mask-deprecated,datatype-number,liferay-contacts-center">
				var searchInput = A.one('.contacts-portlet #<portlet:namespace />name');

				Liferay.component('contactsCenter', () => {
					return new Liferay.ContactsCenter({
						baseActionURL:
							'<%= PortletURLFactoryUtil.create(request, portletDisplay.getId(), PortletRequest.ACTION_PHASE) %>',
						baseRenderURL:
							'<%= PortletURLFactoryUtil.create(request, portletDisplay.getId(), PortletRequest.RENDER_PHASE) %>',
						contactsResult: '.contacts-portlet .contacts-result',
						contactsResultURL:
							'<portlet:resourceURL id="getContacts"><portlet:param name="portletResource" value="<%= portletResource %>" /><portlet:param name="redirect" value="<%= currentURL %>" /></portlet:resourceURL>',
						contactsSearchInput: '#<portlet:namespace />name',
						defaultMessageError:
							'<liferay-ui:message key="an-error-occurred-while-retrieving-the-users-information" unicode="<%= true %>" />',
						defaultMessageSuccess:
							'<liferay-ui:message key="your-request-completed-successfully" unicode="<%= true %>" />',
						getSelectedContactsURL:
							'<portlet:resourceURL id="getSelectedContacts" />',
						maxResultCount: <%= ContactsConstants.MAX_RESULT_COUNT %>,
						namespace: '<portlet:namespace />',
						showIcon: '<%= showIcon %>',
					});
				});

				var contactsCenter = Liferay.component('contactsCenter');

				Liferay.once('beforeNavigate', () => {
					Liferay.destroyComponent('contactsCenter');
				});

				<c:if test="<%= !userPublicPage %>">
					var contactFilterSelect = A.one('#<portlet:namespace />filterBy');

					contactFilterSelect.on('change', (event) => {
						searchInput.set('value', '');

						contactsCenter.updateContacts(
							searchInput.get('value'),
							contactFilterSelect.get('value')
						);
					});
				</c:if>

				var contactsCenterNode = A.one('#p_p_id<portlet:namespace />');

				var toggleUser = A.one('.contacts-portlet .toggle-user');

				if (toggleUser) {
					toggleUser.on('click', (event) => {
						contactsCenterNode.toggleClass('show-user', false);
					});
				}

				var contactsResult = A.one('.contacts-portlet .contacts-result');

				contactsResult.delegate(
					'click',
					(event) => {
						contactsCenterNode.toggleClass('show-user', true);

						var contactsContainer = A.one('.contacts-portlet .contacts-container');

						contactsContainer.plug(A.LoadingMask);

						contactsContainer.loadingmask.show();

						var node = event.currentTarget;

						Liferay.Util.fetch(node.getAttribute('data-viewSummaryURL'))
							.then((response) => {
								return response.text();
							})
							.then((data) => {
								contactsCenter.renderContent(data, true);

								contactsContainer.loadingmask.hide();
							})
							.catch(() => {
								contactsContainer.loadingmask.hide();

								contactsCenter.showMessage(false);
							});
					},
					'.lfr-contact-grid-item'
				);

				contactsResult.delegate(
					'click',
					(event) => {
						var node = event.currentTarget;

						var start = A.DataType.Number.parse(node.getAttribute('data-end'));
						var end = start + <%= ContactsConstants.MAX_RESULT_COUNT %>;

						var lastNameAnchor = node.getAttribute('data-lastNameAnchor');

						var data = new URLSearchParams({
							<portlet:namespace />end: end,
							<portlet:namespace />filterBy:
								contactFilterSelect.get('value') ||
								'<%= ContactsConstants.FILTER_BY_DEFAULT %>',
							<portlet:namespace />keywords: searchInput.get('value'),
							<portlet:namespace />start: start,
						});

						Liferay.Util.fetch(
							'<portlet:resourceURL id="getContacts"><portlet:param name="portletResource" value="<%= portletResource %>" /><portlet:param name="redirect" value="<%= currentURL %>" /></portlet:resourceURL>',
							{
								body: data,
								method: 'POST',
							}
						)
							.then((response) => {
								return response.json();
							})
							.then((data) => {
								contactsCenter.showMoreResult(data, lastNameAnchor);
							});
					},
					'.more-results a'
				);

				contactsResult.delegate(
					'click',
					(event) => {
						var checkBox = event.target;

						var userId = checkBox.val();

						if (checkBox.get('checked')) {
							var data = new URLSearchParams({
								<portlet:namespace />userId: userId,
							});

							Liferay.Util.fetch(
								'<portlet:resourceURL id="getContact"><portlet:param name="portletResource" value="<%= portletResource %>" /></portlet:resourceURL>',
								{
									body: data,
									method: 'POST',
								}
							)
								.then((response) => {
									return response.json();
								})
								.then((data) => {
									if (data.success) {
										contactsCenter.addContactResult(data);
									}
								});
						}
						else {
							contactsCenter.deleteContactResult(userId);
						}
					},
					'.contact-ids'
				);

				A.one('.contacts-container').delegate(
					'click',
					function (event) {
						var instance = this;

						var node = event.currentTarget;

						var userId = instance.one('input').val();

						var data = new URLSearchParams();
						data.append(<portlet:namespace />showDetailView, true);
						data.append(<portlet:namespace />userId, userId);

						Liferay.Util.fetch(node.getAttribute('data-viewSummaryURL'), {
							body: data,
						})
							.then((response) => {
								return response.text();
							})
							.then((data) => {
								contactsCenter.renderContent(data);
							})
							.catch(() => {
								contactsCenter.showMessage(false);
							});
					},
					'.lfr-contact-grid-item'
				);

				<c:if test="<%= !userPublicPage %>">
					var contactsCenterHome = A.one('.contacts-portlet .contacts-center-home');

					<c:if test="<%= !showOnlySiteMembers %>">
						var addContact = A.one('#<portlet:namespace />addContact');

						if (addContact) {
							addContact.on('click', (event) => {
								contactsCenter.showPopup(
									'<%= LanguageUtil.get(request, "add-contact") %>',
									'<portlet:renderURL windowState="<%= LiferayWindowState.EXCLUSIVE.toString() %>"><portlet:param name="mvcPath" value="/contacts_center/edit_entry.jsp" /><portlet:param name="redirect" value="<%= currentURL %>" /></portlet:renderURL>'
								);
							});
						}

						var contacts = contactsCenterHome.one('.contacts');

						if (contacts) {
							contacts.on(
								'click',
								(event) => {
									contactFilterSelect.set(
										'value',
										'<%= ContactsConstants.FILTER_BY_TYPE_MY_CONTACTS %>'
									);

									contactsCenter.updateContacts(
										searchInput.get('value'),
										contactFilterSelect.get('value')
									);
								},
								'a'
							);
						}
					</c:if>

					var connections = contactsCenterHome.one('.connections');

					if (connections) {
						connections.on(
							'click',
							(event) => {
								contactFilterSelect.set(
									'value',
									'<%= ContactsConstants.FILTER_BY_TYPE_BI_CONNECTION %>'
								);

								contactsCenter.updateContacts(
									searchInput.get('value'),
									contactFilterSelect.get('value')
								);
							},
							'a'
						);
					}

					var following = contactsCenterHome.one('.followings');

					if (following) {
						following.on(
							'click',
							(event) => {
								contactFilterSelect.set(
									'value',
									'<%= ContactsConstants.FILTER_BY_TYPE_UNI_FOLLOWER %>'
								);

								contactsCenter.updateContacts(
									searchInput.get('value'),
									contactFilterSelect.get('value')
								);
							},
							'a'
						);
					}

					var followers = contactsCenterHome.one('.followers');

					if (followers) {
						followers.on(
							'click',
							(event) => {
								contactFilterSelect.set(
									'value',
									'<%= ContactsConstants.FILTER_BY_FOLLOWERS %>'
								);

								contactsCenter.updateContacts(
									searchInput.get('value'),
									contactFilterSelect.get('value')
								);
							},
							'a'
						);
					}

					var all = contactsCenterHome.one('.all');

					if (all) {
						all.on(
							'click',
							(event) => {
								contactFilterSelect.set(
									'value',
									'<%= ContactsConstants.FILTER_BY_DEFAULT %>'
								);

								searchInput.set('value', '');

								contactsCenter.updateContacts(
									searchInput.get('value'),
									contactFilterSelect.get('value')
								);
							},
							'a'
						);
					}
				</c:if>
			</aui:script>
		</c:otherwise>
	</c:choose>
</div>