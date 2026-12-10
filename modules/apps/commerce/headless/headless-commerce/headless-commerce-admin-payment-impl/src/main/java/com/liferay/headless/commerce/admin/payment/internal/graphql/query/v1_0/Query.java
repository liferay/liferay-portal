/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.commerce.admin.payment.internal.graphql.query.v1_0;

import com.liferay.headless.commerce.admin.payment.dto.v1_0.Payment;
import com.liferay.headless.commerce.admin.payment.resource.v1_0.PaymentResource;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.vulcan.accept.language.AcceptLanguage;
import com.liferay.portal.vulcan.graphql.annotation.GraphQLField;
import com.liferay.portal.vulcan.graphql.annotation.GraphQLName;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;

import jakarta.annotation.Generated;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import jakarta.ws.rs.core.UriInfo;

import java.util.Map;
import java.util.function.BiFunction;

import org.osgi.service.component.ComponentServiceObjects;

/**
 * @author Alessio Antonio Rendina
 * @generated
 */
@Generated("")
public class Query {

	public static void setPaymentResourceComponentServiceObjects(
		ComponentServiceObjects<PaymentResource>
			paymentResourceComponentServiceObjects) {

		_paymentResourceComponentServiceObjects =
			paymentResourceComponentServiceObjects;
	}

	/**
	 * Invoke this method with the command line:
	 *
	 * curl -H 'Content-Type: text/plain; charset=utf-8' -X 'POST' 'http://localhost:8080/o/graphql' -d $'{"query": "query {payment(id: ___){actions, amount, amountFormatted, author, callbackURL, cancelURL, channelExternalReferenceCode, channelId, comment, createDate, creator, currencyCode, currencyExternalReferenceCode, currencyId, dateCreated, dateModified, errorMessages, externalReferenceCode, id, languageId, payload, paymentIntegrationKey, paymentIntegrationType, paymentStatus, paymentStatusStatus, permissions, reasonKey, reasonName, redirectURL, relatedItemExternalReferenceCode, relatedItemId, relatedItemName, relatedItemNameLabel, transactionCode, type, typeLabel}}"}' -u 'test@liferay.com:test'
	 */
	@GraphQLField(
		description = "Returns the payment identified by internal ID. Delegates to CommercePaymentEntryService.getCommercePaymentEntry and converts the result through PaymentDTOConverter, populating the formatted amount, the localized paymentStatusStatus envelope, the type label, and the HATEOAS actions map."
	)
	public Payment payment(@GraphQLName("id") Long id) throws Exception {
		return _applyComponentServiceObjects(
			_paymentResourceComponentServiceObjects,
			this::_populateResourceContext,
			paymentResource -> paymentResource.getPayment(id));
	}

	/**
	 * Invoke this method with the command line:
	 *
	 * curl -H 'Content-Type: text/plain; charset=utf-8' -X 'POST' 'http://localhost:8080/o/graphql' -d $'{"query": "query {paymentByExternalReferenceCode(externalReferenceCode: ___){actions, amount, amountFormatted, author, callbackURL, cancelURL, channelExternalReferenceCode, channelId, comment, createDate, creator, currencyCode, currencyExternalReferenceCode, currencyId, dateCreated, dateModified, errorMessages, externalReferenceCode, id, languageId, payload, paymentIntegrationKey, paymentIntegrationType, paymentStatus, paymentStatusStatus, permissions, reasonKey, reasonName, redirectURL, relatedItemExternalReferenceCode, relatedItemId, relatedItemName, relatedItemNameLabel, transactionCode, type, typeLabel}}"}' -u 'test@liferay.com:test'
	 */
	@GraphQLField(
		description = "Returns the payment identified by external reference code. Looks up the entry via CommercePaymentEntryService.fetchCommercePaymentEntryByExternalReferenceCode for the current company and converts it through PaymentDTOConverter, populating the formatted amount, the localized paymentStatusStatus envelope, the type label, and the HATEOAS actions map. Raises NoSuchPaymentEntryException (404) when no record matches the supplied code."
	)
	public Payment paymentByExternalReferenceCode(
			@GraphQLName("externalReferenceCode") String externalReferenceCode)
		throws Exception {

		return _applyComponentServiceObjects(
			_paymentResourceComponentServiceObjects,
			this::_populateResourceContext,
			paymentResource ->
				paymentResource.getPaymentByExternalReferenceCode(
					externalReferenceCode));
	}

	/**
	 * Invoke this method with the command line:
	 *
	 * curl -H 'Content-Type: text/plain; charset=utf-8' -X 'POST' 'http://localhost:8080/o/graphql' -d $'{"query": "query {paymentPermissions(paymentId: ___, roleNames: ___){items {__}, page, pageSize, totalCount}}"}' -u 'test@liferay.com:test'
	 */
	@GraphQLField(
		description = "Lists the role permissions granted on the payment identified by ID. Requires the PERMISSIONS action on the payment."
	)
	public PaymentPage paymentPermissions(
			@GraphQLName("paymentId") Long paymentId,
			@GraphQLName("roleNames") String roleNames)
		throws Exception {

		return _applyComponentServiceObjects(
			_paymentResourceComponentServiceObjects,
			this::_populateResourceContext,
			paymentResource -> new PaymentPage(
				paymentResource.getPaymentPermissionsPage(
					paymentId, roleNames)));
	}

	/**
	 * Invoke this method with the command line:
	 *
	 * curl -H 'Content-Type: text/plain; charset=utf-8' -X 'POST' 'http://localhost:8080/o/graphql' -d $'{"query": "query {payments(filter: ___, page: ___, pageSize: ___, search: ___, sorts: ___){items {__}, page, pageSize, totalCount}}"}' -u 'test@liferay.com:test'
	 */
	@GraphQLField(
		description = "Lists payments visible to the authenticated user as a permission filtered page. Searches the CommercePaymentEntry index for the current company and applies the OData filter, full text search, and sort expression. The filterable fields are dateCreated, dateModified, externalReferenceCode, paymentStatus, reasonKey, relatedItemId, and type. The sortable fields are createDate, dateCreated, dateModified, externalReferenceCode, id, paymentStatus, reasonKey, relatedItemId, and type. Search is matched against the indexed fields of the entry."
	)
	public PaymentPage payments(
			@GraphQLName("search") String search,
			@GraphQLName("filter") String filterString,
			@GraphQLName("pageSize") int pageSize,
			@GraphQLName("page") int page,
			@GraphQLName("sort") String sortsString)
		throws Exception {

		return _applyComponentServiceObjects(
			_paymentResourceComponentServiceObjects,
			this::_populateResourceContext,
			paymentResource -> new PaymentPage(
				paymentResource.getPaymentsPage(
					search,
					_filterBiFunction.apply(paymentResource, filterString),
					Pagination.of(page, pageSize),
					_sortsBiFunction.apply(paymentResource, sortsString))));
	}

	@GraphQLName("PaymentPage")
	public class PaymentPage {

		public PaymentPage(Page paymentPage) {
			actions = paymentPage.getActions();

			items = paymentPage.getItems();
			lastPage = paymentPage.getLastPage();
			page = paymentPage.getPage();
			pageSize = paymentPage.getPageSize();
			totalCount = paymentPage.getTotalCount();
		}

		@GraphQLField
		protected Map<String, Map<String, String>> actions;

		@GraphQLField
		protected java.util.Collection<Payment> items;

		@GraphQLField
		protected long lastPage;

		@GraphQLField
		protected long page;

		@GraphQLField
		protected long pageSize;

		@GraphQLField
		protected long totalCount;

	}

	private <T, R, E1 extends Throwable, E2 extends Throwable> R
			_applyComponentServiceObjects(
				ComponentServiceObjects<T> componentServiceObjects,
				UnsafeConsumer<T, E1> unsafeConsumer,
				UnsafeFunction<T, R, E2> unsafeFunction)
		throws E1, E2 {

		T resource = componentServiceObjects.getService();

		try {
			unsafeConsumer.accept(resource);

			return unsafeFunction.apply(resource);
		}
		finally {
			componentServiceObjects.ungetService(resource);
		}
	}

	private void _populateResourceContext(PaymentResource paymentResource)
		throws Exception {

		paymentResource.setContextAcceptLanguage(_acceptLanguage);
		paymentResource.setContextCompany(_company);
		paymentResource.setContextHttpServletRequest(_httpServletRequest);
		paymentResource.setContextHttpServletResponse(_httpServletResponse);
		paymentResource.setContextUriInfo(_uriInfo);
		paymentResource.setContextUser(_user);
		paymentResource.setGroupLocalService(_groupLocalService);
		paymentResource.setResourceActionLocalService(
			_resourceActionLocalService);
		paymentResource.setResourcePermissionLocalService(
			_resourcePermissionLocalService);
		paymentResource.setRoleLocalService(_roleLocalService);
	}

	private static ComponentServiceObjects<PaymentResource>
		_paymentResourceComponentServiceObjects;

	private AcceptLanguage _acceptLanguage;
	private com.liferay.portal.kernel.model.Company _company;
	private BiFunction
		<Object, String, com.liferay.portal.kernel.search.filter.Filter>
			_filterBiFunction;
	private GroupLocalService _groupLocalService;
	private HttpServletRequest _httpServletRequest;
	private HttpServletResponse _httpServletResponse;
	private ResourceActionLocalService _resourceActionLocalService;
	private ResourcePermissionLocalService _resourcePermissionLocalService;
	private RoleLocalService _roleLocalService;
	private BiFunction<Object, String, com.liferay.portal.kernel.search.Sort[]>
		_sortsBiFunction;
	private UriInfo _uriInfo;
	private com.liferay.portal.kernel.model.User _user;

}
// LIFERAY-REST-BUILDER-HASH:799222315