/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth.client.persistence.service.http;

import com.liferay.oauth.client.persistence.service.OAuthClientASLocalMetadataServiceUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.security.auth.HttpPrincipal;
import com.liferay.portal.kernel.service.http.TunnelUtil;
import com.liferay.portal.kernel.util.MethodHandler;
import com.liferay.portal.kernel.util.MethodKey;

/**
 * Provides the HTTP utility for the
 * <code>OAuthClientASLocalMetadataServiceUtil</code> service
 * utility. The
 * static methods of this class calls the same methods of the service utility.
 * However, the signatures are different because it requires an additional
 * <code>HttpPrincipal</code> parameter.
 *
 * <p>
 * The benefits of using the HTTP utility is that it is fast and allows for
 * tunneling without the cost of serializing to text. The drawback is that it
 * only works with Java.
 * </p>
 *
 * <p>
 * Set the property <b>tunnel.servlet.hosts.allowed</b> in portal.properties to
 * configure security.
 * </p>
 *
 * <p>
 * The HTTP utility is only generated for remote services.
 * </p>
 *
 * @author Brian Wing Shun Chan
 * @generated
 */
public class OAuthClientASLocalMetadataServiceHttp {

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				addOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal, String metadataJSON,
					String wellKnownURISuffix)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"addOAuthClientASLocalMetadata",
				_addOAuthClientASLocalMetadataParameterTypes0);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, metadataJSON, wellKnownURISuffix);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				addOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal, String externalReferenceCode,
					String authorizationEndpoint, String issuer, String jwksURI,
					boolean localWellKnownEnabled, String registrationEndpoint,
					String[] supportedGrantTypes, String[] supportedScopes,
					String[] supportedSubjectTypes, String tokenEndpoint,
					String userInfoEndpoint)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"addOAuthClientASLocalMetadata",
				_addOAuthClientASLocalMetadataParameterTypes1);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, externalReferenceCode, authorizationEndpoint, issuer,
				jwksURI, localWellKnownEnabled, registrationEndpoint,
				supportedGrantTypes, supportedScopes, supportedSubjectTypes,
				tokenEndpoint, userInfoEndpoint);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				deleteOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal,
					long oAuthClientASLocalMetadataId)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"deleteOAuthClientASLocalMetadata",
				_deleteOAuthClientASLocalMetadataParameterTypes2);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, oAuthClientASLocalMetadataId);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				deleteOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal, long companyId,
					String localWellKnownURI)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"deleteOAuthClientASLocalMetadata",
				_deleteOAuthClientASLocalMetadataParameterTypes3);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, companyId, localWellKnownURI);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				fetchOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal,
					long oAuthClientASLocalMetadataId)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"fetchOAuthClientASLocalMetadata",
				_fetchOAuthClientASLocalMetadataParameterTypes4);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, oAuthClientASLocalMetadataId);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				fetchOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal, long companyId, String issuer)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"fetchOAuthClientASLocalMetadata",
				_fetchOAuthClientASLocalMetadataParameterTypes5);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, companyId, issuer);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				fetchOAuthClientASLocalMetadataByExternalReferenceCode(
					HttpPrincipal httpPrincipal, String externalReferenceCode,
					long companyId)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"fetchOAuthClientASLocalMetadataByExternalReferenceCode",
				_fetchOAuthClientASLocalMetadataByExternalReferenceCodeParameterTypes6);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, externalReferenceCode, companyId);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static java.util.List
		<com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata>
				getCompanyOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal, long companyId)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"getCompanyOAuthClientASLocalMetadata",
				_getCompanyOAuthClientASLocalMetadataParameterTypes7);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, companyId);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (java.util.List
				<com.liferay.oauth.client.persistence.model.
					OAuthClientASLocalMetadata>)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static java.util.List
		<com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata>
				getCompanyOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal, long companyId, int start,
					int end)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"getCompanyOAuthClientASLocalMetadata",
				_getCompanyOAuthClientASLocalMetadataParameterTypes8);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, companyId, start, end);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (java.util.List
				<com.liferay.oauth.client.persistence.model.
					OAuthClientASLocalMetadata>)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static int getCompanyOAuthClientASLocalMetadatasCount(
			HttpPrincipal httpPrincipal, long companyId)
		throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"getCompanyOAuthClientASLocalMetadatasCount",
				_getCompanyOAuthClientASLocalMetadatasCountParameterTypes9);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, companyId);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return ((Integer)returnObj).intValue();
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				getOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal, long companyId,
					boolean localWellKnownEnabled,
					com.liferay.portal.kernel.util.OrderByComparator
						<com.liferay.oauth.client.persistence.model.
							OAuthClientASLocalMetadata> orderByComparator)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"getOAuthClientASLocalMetadata",
				_getOAuthClientASLocalMetadataParameterTypes10);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, companyId, localWellKnownEnabled, orderByComparator);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				getOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal, long companyId, String issuer)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"getOAuthClientASLocalMetadata",
				_getOAuthClientASLocalMetadataParameterTypes11);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, companyId, issuer);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				getOAuthClientASLocalMetadataByExternalReferenceCode(
					HttpPrincipal httpPrincipal, String externalReferenceCode,
					long companyId)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"getOAuthClientASLocalMetadataByExternalReferenceCode",
				_getOAuthClientASLocalMetadataByExternalReferenceCodeParameterTypes12);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, externalReferenceCode, companyId);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				getOAuthClientASLocalMetadataByLocalWellKnownURI(
					HttpPrincipal httpPrincipal, long companyId,
					String localWellKnownURI)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"getOAuthClientASLocalMetadataByLocalWellKnownURI",
				_getOAuthClientASLocalMetadataByLocalWellKnownURIParameterTypes13);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, companyId, localWellKnownURI);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static java.util.List
		<com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata>
				getUserOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal, long userId)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"getUserOAuthClientASLocalMetadata",
				_getUserOAuthClientASLocalMetadataParameterTypes14);

			MethodHandler methodHandler = new MethodHandler(methodKey, userId);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (java.util.List
				<com.liferay.oauth.client.persistence.model.
					OAuthClientASLocalMetadata>)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static java.util.List
		<com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata>
				getUserOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal, long userId, int start,
					int end)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"getUserOAuthClientASLocalMetadata",
				_getUserOAuthClientASLocalMetadataParameterTypes15);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, userId, start, end);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (java.util.List
				<com.liferay.oauth.client.persistence.model.
					OAuthClientASLocalMetadata>)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				updateOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal,
					long oAuthClientASLocalMetadataId, String metadataJSON,
					String wellKnownURISuffix)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"updateOAuthClientASLocalMetadata",
				_updateOAuthClientASLocalMetadataParameterTypes16);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, oAuthClientASLocalMetadataId, metadataJSON,
				wellKnownURISuffix);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	public static
		com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata
				updateOAuthClientASLocalMetadata(
					HttpPrincipal httpPrincipal,
					long oAuthClientASLocalMetadataId,
					String authorizationEndpoint, String issuer, String jwksURI,
					boolean localWellKnownEnabled, String registrationEndpoint,
					String[] supportedGrantTypes, String[] supportedScopes,
					String[] supportedSubjectTypes, String tokenEndpoint,
					String userInfoEndpoint)
			throws com.liferay.portal.kernel.exception.PortalException {

		try {
			MethodKey methodKey = new MethodKey(
				OAuthClientASLocalMetadataServiceUtil.class,
				"updateOAuthClientASLocalMetadata",
				_updateOAuthClientASLocalMetadataParameterTypes17);

			MethodHandler methodHandler = new MethodHandler(
				methodKey, oAuthClientASLocalMetadataId, authorizationEndpoint,
				issuer, jwksURI, localWellKnownEnabled, registrationEndpoint,
				supportedGrantTypes, supportedScopes, supportedSubjectTypes,
				tokenEndpoint, userInfoEndpoint);

			Object returnObj = null;

			try {
				returnObj = TunnelUtil.invoke(httpPrincipal, methodHandler);
			}
			catch (Exception exception) {
				if (exception instanceof
						com.liferay.portal.kernel.exception.PortalException) {

					throw (com.liferay.portal.kernel.exception.PortalException)
						exception;
				}

				throw new com.liferay.portal.kernel.exception.SystemException(
					exception);
			}

			return (com.liferay.oauth.client.persistence.model.
				OAuthClientASLocalMetadata)returnObj;
		}
		catch (com.liferay.portal.kernel.exception.SystemException
					systemException) {

			_log.error(systemException, systemException);

			throw systemException;
		}
	}

	private static Log _log = LogFactoryUtil.getLog(
		OAuthClientASLocalMetadataServiceHttp.class);

	private static final Class<?>[]
		_addOAuthClientASLocalMetadataParameterTypes0 = new Class[] {
			String.class, String.class
		};
	private static final Class<?>[]
		_addOAuthClientASLocalMetadataParameterTypes1 = new Class[] {
			String.class, String.class, String.class, String.class,
			boolean.class, String.class, String[].class, String[].class,
			String[].class, String.class, String.class
		};
	private static final Class<?>[]
		_deleteOAuthClientASLocalMetadataParameterTypes2 = new Class[] {
			long.class
		};
	private static final Class<?>[]
		_deleteOAuthClientASLocalMetadataParameterTypes3 = new Class[] {
			long.class, String.class
		};
	private static final Class<?>[]
		_fetchOAuthClientASLocalMetadataParameterTypes4 = new Class[] {
			long.class
		};
	private static final Class<?>[]
		_fetchOAuthClientASLocalMetadataParameterTypes5 = new Class[] {
			long.class, String.class
		};
	private static final Class<?>[]
		_fetchOAuthClientASLocalMetadataByExternalReferenceCodeParameterTypes6 =
			new Class[] {String.class, long.class};
	private static final Class<?>[]
		_getCompanyOAuthClientASLocalMetadataParameterTypes7 = new Class[] {
			long.class
		};
	private static final Class<?>[]
		_getCompanyOAuthClientASLocalMetadataParameterTypes8 = new Class[] {
			long.class, int.class, int.class
		};
	private static final Class<?>[]
		_getCompanyOAuthClientASLocalMetadatasCountParameterTypes9 =
			new Class[] {long.class};
	private static final Class<?>[]
		_getOAuthClientASLocalMetadataParameterTypes10 = new Class[] {
			long.class, boolean.class,
			com.liferay.portal.kernel.util.OrderByComparator.class
		};
	private static final Class<?>[]
		_getOAuthClientASLocalMetadataParameterTypes11 = new Class[] {
			long.class, String.class
		};
	private static final Class<?>[]
		_getOAuthClientASLocalMetadataByExternalReferenceCodeParameterTypes12 =
			new Class[] {String.class, long.class};
	private static final Class<?>[]
		_getOAuthClientASLocalMetadataByLocalWellKnownURIParameterTypes13 =
			new Class[] {long.class, String.class};
	private static final Class<?>[]
		_getUserOAuthClientASLocalMetadataParameterTypes14 = new Class[] {
			long.class
		};
	private static final Class<?>[]
		_getUserOAuthClientASLocalMetadataParameterTypes15 = new Class[] {
			long.class, int.class, int.class
		};
	private static final Class<?>[]
		_updateOAuthClientASLocalMetadataParameterTypes16 = new Class[] {
			long.class, String.class, String.class
		};
	private static final Class<?>[]
		_updateOAuthClientASLocalMetadataParameterTypes17 = new Class[] {
			long.class, String.class, String.class, String.class, boolean.class,
			String.class, String[].class, String[].class, String[].class,
			String.class, String.class
		};

}
// LIFERAY-SERVICE-BUILDER-HASH:-378564988