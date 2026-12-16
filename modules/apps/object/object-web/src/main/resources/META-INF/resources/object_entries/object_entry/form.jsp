<%--
/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<%
ObjectEntryDisplayContext objectEntryDisplayContext = (ObjectEntryDisplayContext)request.getAttribute(WebKeys.PORTLET_DISPLAY_CONTEXT);

String backURL = objectEntryDisplayContext.getBackURL();
boolean defaultObjectLayout = objectEntryDisplayContext.getObjectLayoutTab() == null;
ObjectDefinition objectDefinition = objectEntryDisplayContext.getObjectDefinition1();
ObjectEntry objectEntry = objectEntryDisplayContext.getObjectEntry();
String portletNamespace = portletDisplay.getNamespace();

if (ParamUtil.getBoolean(request, "showHeader", true)) {
	portletDisplay.setShowBackIcon(true);
	portletDisplay.setURLBack(backURL);
}
%>

<portlet:actionURL name="/object_entries/edit_object_entry" var="editObjectEntryURL" />

<liferay-frontend:edit-form
	action="<%= editObjectEntryURL %>"
	name="fm"
>
	<liferay-frontend:edit-form-body>
		<aui:input name="<%= Constants.CMD %>" type="hidden" value="<%= (objectEntry == null) ? Constants.ADD : Constants.UPDATE %>" />
		<aui:input name="externalReferenceCode" type="hidden" value='<%= (objectEntry == null) ? "" : objectEntry.getExternalReferenceCode() %>' />
		<aui:input name="objectDefinitionId" type="hidden" value="<%= objectDefinition.getObjectDefinitionId() %>" />
		<aui:input name="ddmFormValues" type="hidden" value="" />

		<clay:sheet-section>
			<clay:row>
				<clay:col
					md="12"
				>
					<%= objectEntryDisplayContext.renderDDMForm(pageContext) %>
				</clay:col>
			</clay:row>

			<%@ include file="/object_entries/object_entry/categorization.jspf" %>

			<c:if test="<%= objectDefinition.isEnableObjectEntrySchedule() && defaultObjectLayout %>">
				<div>
					<react:component
						module="{ScheduleContainer} from object-web"
						props='<%=
							HashMapBuilder.<String, Object>put(
								"portletNamespace", portletNamespace
							).put(
								"scheduleProperties", objectEntryDisplayContext.getScheduleProperties()
							).put(
								"submitRef", portletNamespace + "submitObjectEntry"
							).build()
						%>'
					/>
				</div>
			</c:if>

			<%
			ObjectLayoutBox seoObjectLayoutBox = objectEntryDisplayContext.getObjectLayoutBox(ObjectLayoutBoxConstants.TYPE_SEO);
			%>

			<c:if test="<%= objectDefinition.isEnableFriendlyURLCustomization() && ((seoObjectLayoutBox != null) || defaultObjectLayout) %>">
				<div class="mt-4">
					<clay:panel-group>
						<clay:panel
							collapsable="<%= (seoObjectLayoutBox == null) ? true : seoObjectLayoutBox.isCollapsable() %>"
							displayTitle='<%= LanguageUtil.get(request, "seo") %>'
							displayType="default"
							expanded="<%= true %>"
						>
							<div class="panel-body">
								<div class="ddm-row">
									<div class="ddm-field-container">
										<liferay-friendly-url:input
											className="<%= objectDefinition.getClassName() %>"
											classPK="<%= (objectEntry == null) ? 0 : objectEntry.getObjectEntryId() %>"
											disabled="<%= objectEntryDisplayContext.isReadOnly() %>"
											helpMessage='<%= LanguageUtil.get(request, "the-friendly-url-is-automatically-generated-based-on-the-entry-title-field") %>'
											inputAddon="<%= objectEntryDisplayContext.getURLSeparator() %>"
											name="friendlyURL"
										/>
									</div>
								</div>
							</div>
						</clay:panel>
					</clay:panel-group>
				</div>
			</c:if>
		</clay:sheet-section>
	</liferay-frontend:edit-form-body>

	<c:if test="<%= !objectEntryDisplayContext.isReadOnly() %>">
		<c:choose>
			<c:when test="<%= objectDefinition.isEnableObjectEntrySchedule() && defaultObjectLayout %>">
				<div>
					<react:component
						module="{ObjectEntryFooter} from object-web"
						props='<%=
							HashMapBuilder.<String, Object>put(
								"backURL", backURL
							).put(
								"portletNamespace", portletNamespace
							).put(
								"submitRef", portletNamespace + "submitObjectEntry"
							).build()
						%>'
					/>
				</div>
			</c:when>
			<c:otherwise>
				<liferay-frontend:edit-form-footer>
					<liferay-frontend:edit-form-buttons
						redirect="<%= backURL %>"
						submitOnClick='<%= "event.preventDefault(); " + portletNamespace + "submitObjectEntry();" %>'
					/>
				</liferay-frontend:edit-form-footer>
			</c:otherwise>
		</c:choose>
	</c:if>
</liferay-frontend:edit-form>

<c:if test="<%= !objectEntryDisplayContext.isReadOnly() %>">
	<aui:script sandbox="<%= true %>">
		const hasObjectLayout =
			<%= objectEntryDisplayContext.getObjectLayoutTab() != null %>;

		function <portlet:namespace />getExternalReferenceCode() {
			return String(
				'<%= (objectEntry == null) ? "" : HtmlUtil.escapeJS(objectEntry.getExternalReferenceCode()) %>'
			);
		}

		function <portlet:namespace />getInputValues(element, selector) {
			return Array.from(element.querySelectorAll(selector)).map(
				(item) => item.value
			);
		}

		const metadataObjectFieldNames =
			<%= ObjectFieldUtil.getMetadataObjectFieldNamesJSONArray() %>;

		const scheduleObjectFieldNames = [
			'displayDate',
			'expirationDate',
			'reviewDate',
		];

		function convertDateToUTC(value) {
			if (!value) {
				return null;
			}

			const date = new Date(value);

			return (
				String(date.getFullYear()) +
				'-' +
				String(date.getMonth() + 1).padStart(2, '0') +
				'-' +
				String(date.getDate()).padStart(2, '0') +
				'T' +
				String(date.getHours()).padStart(2, '0') +
				':' +
				String(date.getMinutes()).padStart(2, '0') +
				'Z'
			);
		}

		function <portlet:namespace />getValues(fields) {
			return fields.reduce((obj, field) => {
				if (scheduleObjectFieldNames.includes(field.fieldName)) {
					if (field.value) {
						return Object.assign(obj, {
							[field.fieldName]: convertDateToUTC(field.value),
						});
					}

					return obj;
				}

				if (
					metadataObjectFieldNames.includes(field.fieldName) ||
					field.type === 'fieldset'
				) {
					return obj;
				}

				let value = field.value;
				if (
					field.type === 'select' &&
					!field.multiple &&
					!field.localizedObjectField
				) {
					value = {key: value.length ? field.value[0] : ''};
				}

				let fieldName = field.fieldName;

				if (value && field.localizable) {
					fieldName += '_i18n';

					if (typeof value == 'string') {
						value = JSON.parse(value);
					}
				}

				return Object.assign(obj, {[fieldName]: value});
			}, {});
		}

		function hasEmptyString(object) {
			return Object.values(object).some((value) => value === '');
		}

		function isPastDate(date) {
			if (!date) {
				return false;
			}

			const inputDateTime = new Date(date.replace(/Z$/, ''));

			const languageId = Liferay.ThemeDisplay.getBCP47LanguageId();

			const timeZone = Liferay.ThemeDisplay.getTimeZone();

			const timeZoneDateTime = new Date(
				new Date().toLocaleString(languageId, {timeZone})
			);

			return timeZoneDateTime >= inputDateTime;
		}

		Liferay.provide(window, '<portlet:namespace />submitObjectEntry', () => {
			const form = document.getElementById('<portlet:namespace />fm');

			const DDMFormInstance = Liferay.component(
				'<portlet:namespace />editObjectEntry'
			);

			const current = DDMFormInstance.reactComponentRef.current;

			let loadingElement = form.querySelector('.loading-animation');

			if (!loadingElement) {
				loadingElement = document.createElement('span');

				loadingElement.className =
					'loading-animation loading-animation-secondary loading-animation-sm';

				loadingElement.ariaHidden = 'true';

				form.insertAdjacentElement('afterbegin', loadingElement);
			}

			current
				.validate()
				.then((result) => {
					const validForm = result[1];

					if (validForm) {
						const fields = current.getFields();
						let shouldSubmitForm = true;

						fields.forEach((field) => {
							if (
								field.displayStyle === 'singleline' &&
								field.type === 'text' &&
								field.value.length > 280
							) {
								shouldSubmitForm = false;

								loadingElement.remove();

								Liferay.Util.openToast({
									message: Liferay.Util.sub(
										'<liferay-ui:message key="the-entry-value-exceeds-the-maximum-length-of-x-characters-for-object-field-x" />',
										'280',
										'"' + field.fieldName + '"'
									),
									type: 'danger',
								});

								return false;
							}
						});

						let scheduleContainerInputValue;

						const scheduleContainerInput = document.getElementById(
							'<portlet:namespace />scheduleContainer'
						);

						if (scheduleContainerInput) {
							scheduleContainerInputValue = JSON.parse(
								scheduleContainerInput.value
							);

							if (
								hasEmptyString(scheduleContainerInputValue) ||
								isPastDate(scheduleContainerInputValue.expirationDate)
							) {
								shouldSubmitForm = false;

								loadingElement.remove();

								return false;
							}
						}

						if (shouldSubmitForm) {
							let values = <portlet:namespace />getValues(fields);
							const categoriesContent = document.getElementById(
								'<portlet:namespace />categorization'
							);
							const externalReferenceCode =
								<portlet:namespace />getExternalReferenceCode();

							if (categoriesContent) {
								values = Object.assign(
									values,
									{
										['keywords']:
											<portlet:namespace />getInputValues(
												categoriesContent,
												'input[name^="<portlet:namespace />assetTagNames"]'
											),
									},
									{
										['taxonomyCategoryIds']:
											<portlet:namespace />getInputValues(
												categoriesContent,
												'input[name^="<portlet:namespace />assetCategoryIds"]'
											),
									}
								);
							}

							const autoRelatedValue = {
								['relationshipField']:
									'<%= HtmlUtil.escapeJS(objectEntryDisplayContext.getObjectRelationshipERCObjectFieldName()) %>',
								['parentObjectEntryERC']:
									'<%= HtmlUtil.escapeJS(objectEntryDisplayContext.getParentObjectEntryERC()) %>',
							};

							if (autoRelatedValue['relationshipField'] !== 'null') {
								values = Object.assign(values, {
									[autoRelatedValue['relationshipField']]:
										autoRelatedValue['parentObjectEntryERC'],
								});
							}

							const friendlyURLInputs = form.querySelectorAll(
								'[data-field-name="friendlyURL"]'
							);

							if (friendlyURLInputs.length > 0) {
								const friendlyURLValues = {};

								friendlyURLInputs.forEach((input) => {
									friendlyURLValues[input.dataset.languageid] =
										input.value;
								});

								values = Object.assign(values, {
									['friendlyUrlPath']: '',
									['friendlyUrlPath_i18n']: friendlyURLValues,
								});
							}

							if (scheduleContainerInputValue) {
								values = {
									...values,
									...scheduleContainerInputValue,
								};
							}

							const method =
								'<%= objectEntryDisplayContext.getMethod() %>';

							if (method === 'PATCH') {
								values = Object.assign(values, {
									['status']: {
										code: <%= WorkflowConstants.STATUS_APPROVED %>,
									},
								});
							}

							return Liferay.Util.fetch(
								'<%= HtmlUtil.escapeJS(objectEntryDisplayContext.getAPIURL()) %>',
								{
									body: JSON.stringify(values),
									headers: new Headers({
										'Accept': 'application/json',
										'Accept-Language':
											'<%= LanguageUtil.getBCP47LanguageId(request) %>',
										'Content-Type': 'application/json',
									}),
									method: method,
								}
							)
								.then((response) => {
									Liferay.fire(
										'<portlet:namespace />submitButtonClicked'
									);

									if (response.status === 401) {
										window.location.reload();
									}
									else if (response.ok) {
										Liferay.Util.openToast({
											message:
												'<%=
													HtmlUtil.escapeJS(LanguageUtil.get(
														LocaleUtil.fromLanguageId(LanguageUtil.getBCP47LanguageId(request)), "your-request-completed-successfully")) %>',
											type: 'success',
										});

										response
											.json()
											.catch(() => null)
											.then((payload) => {
												if (
													payload &&
													payload.externalReferenceCode
												) {
													const portletURL =
														Liferay.Util.PortletURL.createPortletURL(
															'<%= HtmlUtil.escapeJS(String.valueOf(currentURLObj)) %>',
															{
																externalReferenceCode:
																	payload.externalReferenceCode,
															}
														);

													Liferay.Util.navigate(
														portletURL.toString()
													);
												}
												else {
													Liferay.Util.navigate(
														'<%= HtmlUtil.escapeJS(String.valueOf(currentURLObj)) %>'
													);
												}
											});
									}
									else {
										return response.json().catch(() => {
											throw new Error(
												'<liferay-ui:message key="an-unexpected-error-occurred" />'
											);
										});
									}
								})
								.then((response) => {
									if (response && response.detail) {
										let errorMessageArray;

										try {
											errorMessageArray = JSON.parse(
												response.detail
											);
										}
										catch (error) {
											errorMessageArray = null;
										}

										if (!Array.isArray(errorMessageArray)) {
											throw new Error(
												response.title ||
													'<liferay-ui:message key="an-unexpected-error-occurred" />'
											);
										}

										const alertClassName =
											'<portlet:namespace />alert';

										const alertElements =
											document.getElementsByClassName(
												alertClassName
											);

										for (let i = 0; i < alertElements.length; i++) {
											alertElements[i].remove();
										}

										for (const error of errorMessageArray) {
											const existingAlert =
												form.querySelector('.alert');

											if (existingAlert) {
												existingAlert.remove();
											}

											const alertElement =
												document.createElement('div');

											alertElement.className =
												'alert alert-danger ' + alertClassName;
											alertElement.setAttribute('role', 'alert');
											alertElement.style.bottom = '20px';
											alertElement.style.margin = '2rem auto 0';
											alertElement.style.width = '800px';

											alertElement.insertAdjacentHTML(
												'afterbegin',
												"<span class='alert-indicator'><svg class='lexicon-icon lexicon-icon-times-circle-full' focusable='false' role='presentation'><use xlink:href='/o/admin-theme/images/clay/icons.svg#times-circle-full'/></svg> <strong class='lead'>Error:</strong></span>"
											);

											alertElement.insertAdjacentText(
												'beforeend',
												error.errorMessage
											);

											const closeButton =
												document.createElement('button');
											closeButton.classList.add('close');
											closeButton.setAttribute(
												'aria-label',
												'Close'
											);
											closeButton.setAttribute('type', 'button');
											closeButton.style.fontSize = '32px';
											closeButton.style.fontWeight = '300';
											closeButton.innerHTML = '&times;';
											closeButton.onclick = () => {
												alertElement.remove();
											};

											alertElement.appendChild(closeButton);

											form.insertAdjacentElement(
												'afterbegin',
												alertElement
											);
										}
										scroll(0, 0);
									}
									else if (response && response.title) {
										Liferay.Util.openToast({
											message: response.title,
											type: 'danger',
										});
									}

									loadingElement.remove();
								});
						}
					}
					else {
						current.updateLocalesDropdownToDefaultLanguage();

						loadingElement.remove();
					}
				})
				.catch((error) => {
					Liferay.Util.openToast({
						message: error.message,
						type: 'danger',
					});

					loadingElement.remove();
				});
		});
	</aui:script>
</c:if>