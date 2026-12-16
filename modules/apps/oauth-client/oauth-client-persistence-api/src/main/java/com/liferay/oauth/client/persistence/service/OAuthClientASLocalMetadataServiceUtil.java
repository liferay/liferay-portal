/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth.client.persistence.service;

import com.liferay.oauth.client.persistence.model.OAuthClientASLocalMetadata;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.util.OrderByComparator;

import java.util.List;

/**
 * Provides the remote service utility for OAuthClientASLocalMetadata. This utility wraps
 * <code>com.liferay.oauth.client.persistence.service.impl.OAuthClientASLocalMetadataServiceImpl</code> and is an
 * access point for service operations in application layer code running on a
 * remote server. Methods of this service are expected to have security checks
 * based on the propagated JAAS credentials because this service can be
 * accessed remotely.
 *
 * @author Brian Wing Shun Chan
 * @see OAuthClientASLocalMetadataService
 * @generated
 */
public class OAuthClientASLocalMetadataServiceUtil {

	/*
	 * NOTE FOR DEVELOPERS:
	 *
	 * Never modify this class directly. Add custom service methods to <code>com.liferay.oauth.client.persistence.service.impl.OAuthClientASLocalMetadataServiceImpl</code> and rerun ServiceBuilder to regenerate this class.
	 */
	public static OAuthClientASLocalMetadata addOAuthClientASLocalMetadata(
			String metadataJSON, String wellKnownURISuffix)
		throws PortalException {

		return getService().addOAuthClientASLocalMetadata(
			metadataJSON, wellKnownURISuffix);
	}

	public static OAuthClientASLocalMetadata addOAuthClientASLocalMetadata(
			String externalReferenceCode, String authorizationEndpoint,
			String issuer, String jwksURI, boolean localWellKnownEnabled,
			String registrationEndpoint, String[] supportedGrantTypes,
			String[] supportedScopes, String[] supportedSubjectTypes,
			String tokenEndpoint, String userInfoEndpoint)
		throws PortalException {

		return getService().addOAuthClientASLocalMetadata(
			externalReferenceCode, authorizationEndpoint, issuer, jwksURI,
			localWellKnownEnabled, registrationEndpoint, supportedGrantTypes,
			supportedScopes, supportedSubjectTypes, tokenEndpoint,
			userInfoEndpoint);
	}

	public static OAuthClientASLocalMetadata deleteOAuthClientASLocalMetadata(
			long oAuthClientASLocalMetadataId)
		throws PortalException {

		return getService().deleteOAuthClientASLocalMetadata(
			oAuthClientASLocalMetadataId);
	}

	public static OAuthClientASLocalMetadata deleteOAuthClientASLocalMetadata(
			long companyId, String localWellKnownURI)
		throws PortalException {

		return getService().deleteOAuthClientASLocalMetadata(
			companyId, localWellKnownURI);
	}

	public static OAuthClientASLocalMetadata fetchOAuthClientASLocalMetadata(
			long oAuthClientASLocalMetadataId)
		throws PortalException {

		return getService().fetchOAuthClientASLocalMetadata(
			oAuthClientASLocalMetadataId);
	}

	public static OAuthClientASLocalMetadata fetchOAuthClientASLocalMetadata(
			long companyId, String issuer)
		throws PortalException {

		return getService().fetchOAuthClientASLocalMetadata(companyId, issuer);
	}

	public static OAuthClientASLocalMetadata
			fetchOAuthClientASLocalMetadataByExternalReferenceCode(
				String externalReferenceCode, long companyId)
		throws PortalException {

		return getService().
			fetchOAuthClientASLocalMetadataByExternalReferenceCode(
				externalReferenceCode, companyId);
	}

	public static List<OAuthClientASLocalMetadata>
			getCompanyOAuthClientASLocalMetadata(long companyId)
		throws PortalException {

		return getService().getCompanyOAuthClientASLocalMetadata(companyId);
	}

	public static List<OAuthClientASLocalMetadata>
			getCompanyOAuthClientASLocalMetadata(
				long companyId, int start, int end)
		throws PortalException {

		return getService().getCompanyOAuthClientASLocalMetadata(
			companyId, start, end);
	}

	public static int getCompanyOAuthClientASLocalMetadatasCount(long companyId)
		throws PortalException {

		return getService().getCompanyOAuthClientASLocalMetadatasCount(
			companyId);
	}

	public static OAuthClientASLocalMetadata getOAuthClientASLocalMetadata(
			long companyId, boolean localWellKnownEnabled,
			OrderByComparator<OAuthClientASLocalMetadata> orderByComparator)
		throws PortalException {

		return getService().getOAuthClientASLocalMetadata(
			companyId, localWellKnownEnabled, orderByComparator);
	}

	public static OAuthClientASLocalMetadata getOAuthClientASLocalMetadata(
			long companyId, String issuer)
		throws PortalException {

		return getService().getOAuthClientASLocalMetadata(companyId, issuer);
	}

	public static OAuthClientASLocalMetadata
			getOAuthClientASLocalMetadataByExternalReferenceCode(
				String externalReferenceCode, long companyId)
		throws PortalException {

		return getService().
			getOAuthClientASLocalMetadataByExternalReferenceCode(
				externalReferenceCode, companyId);
	}

	public static OAuthClientASLocalMetadata
			getOAuthClientASLocalMetadataByLocalWellKnownURI(
				long companyId, String localWellKnownURI)
		throws PortalException {

		return getService().getOAuthClientASLocalMetadataByLocalWellKnownURI(
			companyId, localWellKnownURI);
	}

	/**
	 * Returns the OSGi service identifier.
	 *
	 * @return the OSGi service identifier
	 */
	public static String getOSGiServiceIdentifier() {
		return getService().getOSGiServiceIdentifier();
	}

	public static List<OAuthClientASLocalMetadata>
			getUserOAuthClientASLocalMetadata(long userId)
		throws PortalException {

		return getService().getUserOAuthClientASLocalMetadata(userId);
	}

	public static List<OAuthClientASLocalMetadata>
			getUserOAuthClientASLocalMetadata(long userId, int start, int end)
		throws PortalException {

		return getService().getUserOAuthClientASLocalMetadata(
			userId, start, end);
	}

	public static OAuthClientASLocalMetadata updateOAuthClientASLocalMetadata(
			long oAuthClientASLocalMetadataId, String metadataJSON,
			String wellKnownURISuffix)
		throws PortalException {

		return getService().updateOAuthClientASLocalMetadata(
			oAuthClientASLocalMetadataId, metadataJSON, wellKnownURISuffix);
	}

	public static OAuthClientASLocalMetadata updateOAuthClientASLocalMetadata(
			long oAuthClientASLocalMetadataId, String authorizationEndpoint,
			String issuer, String jwksURI, boolean localWellKnownEnabled,
			String registrationEndpoint, String[] supportedGrantTypes,
			String[] supportedScopes, String[] supportedSubjectTypes,
			String tokenEndpoint, String userInfoEndpoint)
		throws PortalException {

		return getService().updateOAuthClientASLocalMetadata(
			oAuthClientASLocalMetadataId, authorizationEndpoint, issuer,
			jwksURI, localWellKnownEnabled, registrationEndpoint,
			supportedGrantTypes, supportedScopes, supportedSubjectTypes,
			tokenEndpoint, userInfoEndpoint);
	}

	public static OAuthClientASLocalMetadataService getService() {
		return _serviceSnapshot.get();
	}

	private static final Snapshot<OAuthClientASLocalMetadataService>
		_serviceSnapshot = new Snapshot<>(
			OAuthClientASLocalMetadataServiceUtil.class,
			OAuthClientASLocalMetadataService.class);

}
// LIFERAY-SERVICE-BUILDER-HASH:754317793