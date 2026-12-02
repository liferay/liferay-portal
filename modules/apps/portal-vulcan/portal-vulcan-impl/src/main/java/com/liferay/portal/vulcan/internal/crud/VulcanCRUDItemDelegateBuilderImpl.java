/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.vulcan.internal.crud;

import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourceActionLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.vulcan.accept.language.AcceptLanguage;
import com.liferay.portal.vulcan.crud.VulcanCRUDItemDelegate;
import com.liferay.portal.vulcan.crud.VulcanCRUDItemDelegateBuilder;
import com.liferay.portal.vulcan.fields.NestedFieldsContext;
import com.liferay.portal.vulcan.fields.NestedFieldsContextThreadLocal;
import com.liferay.portal.vulcan.internal.fields.NestedFieldsSetterUtil;
import com.liferay.portal.vulcan.jaxrs.context.ContextDataInjector;
import com.liferay.portal.vulcan.jaxrs.context.ContextDataInjectorBuilder;
import com.liferay.portal.vulcan.pagination.Pagination;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import jakarta.ws.rs.core.UriInfo;

import java.util.function.Supplier;

import org.osgi.framework.ServiceObjects;
import org.osgi.framework.ServiceReference;

/**
 * @author Carlos Correa
 */
public class VulcanCRUDItemDelegateBuilderImpl
	implements VulcanCRUDItemDelegateBuilder,
			   VulcanCRUDItemDelegateBuilder.
				   BuildStepVulcanCRUDItemDelegateBuilder,
			   VulcanCRUDItemDelegateBuilder.
				   GroupLocalServiceStepVulcanCRUDItemDelegateBuilder,
			   VulcanCRUDItemDelegateBuilder.
				   HttpServletRequestStepVulcanCRUDItemDelegateBuilder,
			   VulcanCRUDItemDelegateBuilder.
				   HttpServletResponseStepVulcanCRUDItemDelegateBuilder,
			   VulcanCRUDItemDelegateBuilder.
				   ResourceActionLocalServiceStepVulcanCRUDItemDelegateBuilder,
			   VulcanCRUDItemDelegateBuilder.
				   ResourcePermissionLocalServiceStepVulcanCRUDItemDelegateBuilder,
			   VulcanCRUDItemDelegateBuilder.
				   RoleLocalServiceStepVulcanCRUDItemDelegateBuilder,
			   VulcanCRUDItemDelegateBuilder.
				   ScopeCheckerStepVulcanCRUDItemDelegateBuilder,
			   VulcanCRUDItemDelegateBuilder.
				   UriInfoStepVulcanCRUDItemDelegateBuilder,
			   VulcanCRUDItemDelegateBuilder.
				   UserStepVulcanCRUDItemDelegateBuilder {

	@Override
	public GroupLocalServiceStepVulcanCRUDItemDelegateBuilder acceptLanguage(
		AcceptLanguage acceptLanguage) {

		_acceptLanguage = acceptLanguage;

		return this;
	}

	@Override
	public VulcanCRUDItemDelegate build() throws Exception {
		NestedFieldsContext nestedFieldsContext =
			NestedFieldsContextThreadLocal.getNestedFieldsContext();

		ContextDataInjector contextDataInjector = _getContextDataInjector(
			nestedFieldsContext);

		VulcanCRUDItemDelegate vulcanCRUDItemDelegate =
			(VulcanCRUDItemDelegate)contextDataInjector.inject(
				_vulcanCRUDItemDelegateSupplier.get());

		if (nestedFieldsContext != null) {
			return _withNestedFields(
				contextDataInjector,
				() -> {
				},
				vulcanCRUDItemDelegate);
		}

		return vulcanCRUDItemDelegate;
	}

	@Override
	public VulcanCRUDItemDelegateSafeCloseable buildWithSafeCloseable()
		throws Exception {

		VulcanCRUDItemDelegate vulcanCRUDItemDelegate =
			_serviceObjects.getService();

		if (vulcanCRUDItemDelegate == null) {
			ServiceReference<?> serviceReference =
				_serviceObjects.getServiceReference();

			throw new IllegalStateException(
				"No CRUD item delegate is available for class name " +
					serviceReference.getProperty("crud.entity.class.name"));
		}

		NestedFieldsContext nestedFieldsContext =
			NestedFieldsContextThreadLocal.getNestedFieldsContext();

		ContextDataInjector contextDataInjector = _getContextDataInjector(
			nestedFieldsContext);

		try {
			contextDataInjector.inject(vulcanCRUDItemDelegate);
		}
		catch (Exception exception) {
			_serviceObjects.ungetService(vulcanCRUDItemDelegate);

			throw exception;
		}

		if (nestedFieldsContext != null) {
			return _withNestedFields(
				contextDataInjector,
				() -> _serviceObjects.ungetService(vulcanCRUDItemDelegate),
				vulcanCRUDItemDelegate);
		}

		return new VulcanCRUDItemDelegateSafeCloseable() {

			@Override
			public void close() {
				_serviceObjects.ungetService(vulcanCRUDItemDelegate);
			}

			@Override
			public Object fetchItem(Long id) {
				return vulcanCRUDItemDelegate.fetchItem(id);
			}

			@Override
			public Object getItem(Long id) throws Exception {
				return vulcanCRUDItemDelegate.getItem(id);
			}

		};
	}

	@Override
	public HttpServletRequestStepVulcanCRUDItemDelegateBuilder
		groupLocalService(GroupLocalService groupLocalService) {

		_groupLocalService = groupLocalService;

		return this;
	}

	@Override
	public HttpServletResponseStepVulcanCRUDItemDelegateBuilder
		httpServletRequest(HttpServletRequest httpServletRequest) {

		_httpServletRequest = httpServletRequest;

		return this;
	}

	@Override
	public ResourceActionLocalServiceStepVulcanCRUDItemDelegateBuilder
		httpServletResponse(HttpServletResponse httpServletResponse) {

		_httpServletResponse = httpServletResponse;

		return this;
	}

	@Override
	public ResourcePermissionLocalServiceStepVulcanCRUDItemDelegateBuilder
		resourceActionLocalService(
			ResourceActionLocalService resourceActionLocalService) {

		_resourceActionLocalService = resourceActionLocalService;

		return this;
	}

	@Override
	public RoleLocalServiceStepVulcanCRUDItemDelegateBuilder
		resourcePermissionLocalService(
			ResourcePermissionLocalService resourcePermissionLocalService) {

		_resourcePermissionLocalService = resourcePermissionLocalService;

		return this;
	}

	@Override
	public ScopeCheckerStepVulcanCRUDItemDelegateBuilder roleLocalService(
		RoleLocalService roleLocalService) {

		_roleLocalService = roleLocalService;

		return this;
	}

	@Override
	public UriInfoStepVulcanCRUDItemDelegateBuilder scopeChecker(
		Object scopeChecker) {

		_scopeChecker = scopeChecker;

		return this;
	}

	@Override
	public UserStepVulcanCRUDItemDelegateBuilder uriInfo(UriInfo uriInfo) {
		_uriInfo = uriInfo;

		return this;
	}

	@Override
	public BuildStepVulcanCRUDItemDelegateBuilder user(User user) {
		_user = user;

		return this;
	}

	protected VulcanCRUDItemDelegateBuilderImpl(
		Company company, ContextDataInjectorBuilder contextDataInjectorBuilder,
		ServiceObjects<VulcanCRUDItemDelegate<?>> serviceObjects,
		Supplier<VulcanCRUDItemDelegate<?>> vulcanCRUDItemDelegateSupplier) {

		_company = company;
		_contextDataInjectorBuilder = contextDataInjectorBuilder;
		_serviceObjects = serviceObjects;
		_vulcanCRUDItemDelegateSupplier = vulcanCRUDItemDelegateSupplier;
	}

	private ContextDataInjector _getContextDataInjector(
		NestedFieldsContext nestedFieldsContext) {

		return _contextDataInjectorBuilder.acceptLanguage(
			_acceptLanguage
		).company(
			_company
		).fallbackContextValueFunction(
			contextClass -> {
				if (nestedFieldsContext == null) {
					return null;
				}

				if (contextClass == Pagination.class) {
					return Pagination.of(-1, -1);
				}

				return null;
			}
		).groupLocalService(
			_groupLocalService
		).httpServletRequest(
			_httpServletRequest
		).httpServletResponse(
			_httpServletResponse
		).resourceActionLocalService(
			_resourceActionLocalService
		).resourcePermissionLocalService(
			_resourcePermissionLocalService
		).roleLocalService(
			_roleLocalService
		).scopeChecker(
			_scopeChecker
		).uriInfo(
			_uriInfo
		).user(
			_user
		).build();
	}

	private VulcanCRUDItemDelegateSafeCloseable _withNestedFields(
		ContextDataInjector contextDataInjector, SafeCloseable safeCloseable,
		VulcanCRUDItemDelegate vulcanCRUDItemDelegate) {

		return new VulcanCRUDItemDelegateSafeCloseable() {

			@Override
			public void close() {
				safeCloseable.close();
			}

			@Override
			public Object fetchItem(Long id) {
				return _setNestedFields(vulcanCRUDItemDelegate.fetchItem(id));
			}

			@Override
			public Object getItem(Long id) throws Exception {
				return _setNestedFields(vulcanCRUDItemDelegate.getItem(id));
			}

			private Object _setNestedFields(Object item) {
				if (item == null) {
					return null;
				}

				try {
					NestedFieldsSetterUtil.setNestedFields(
						item, contextDataInjector);
				}
				catch (Exception exception) {
					return ReflectionUtil.throwException(exception);
				}

				return item;
			}

		};
	}

	private AcceptLanguage _acceptLanguage;
	private final Company _company;
	private final ContextDataInjectorBuilder _contextDataInjectorBuilder;
	private GroupLocalService _groupLocalService;
	private HttpServletRequest _httpServletRequest;
	private HttpServletResponse _httpServletResponse;
	private ResourceActionLocalService _resourceActionLocalService;
	private ResourcePermissionLocalService _resourcePermissionLocalService;
	private RoleLocalService _roleLocalService;
	private Object _scopeChecker;
	private final ServiceObjects<VulcanCRUDItemDelegate<?>> _serviceObjects;
	private UriInfo _uriInfo;
	private User _user;
	private final Supplier<VulcanCRUDItemDelegate<?>>
		_vulcanCRUDItemDelegateSupplier;

}