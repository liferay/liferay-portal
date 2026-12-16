/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.configuration;

import aQute.bnd.annotation.metatype.Meta;

import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;

/**
 * @author Gianmarco Brunialti Masera
 */
@ExtendedObjectClassDefinition(
	category = "cdn", featureFlagKey = "LPD-107638",
	scope = ExtendedObjectClassDefinition.Scope.COMPANY
)
@Meta.OCD(
	id = "com.liferay.cdn.configuration.CDNConfiguration",
	localization = "content/Language", name = "cdn-configuration-name"
)
public interface CDNConfiguration {

	@Meta.AD(
		description = "cdn-api-key-help", name = "api-key", required = false,
		type = Meta.Type.Password
	)
	public String apiKey();

	@Meta.AD(
		deflt = "300", description = "cdn-cache-control-max-age-help",
		min = "0", name = "cache-control-max-age", required = false
	)
	public int cacheControlMaxAge();

	@Meta.AD(
		deflt = "86400", description = "cdn-cache-control-stale-if-error-help",
		min = "0", name = "cache-control-stale-if-error", required = false
	)
	public int cacheControlStaleIfError();

	@Meta.AD(
		deflt = "86400",
		description = "cdn-cache-control-stale-while-revalidate-help",
		min = "0", name = "cache-control-stale-while-revalidate",
		required = false
	)
	public int cacheControlStaleWhileRevalidate();

	@Meta.AD(
		deflt = "2000", description = "cdn-coalesce-window-help",
		name = "coalesce-window", required = false
	)
	public long coalesceWindow();

	@Meta.AD(
		deflt = "false", description = "cdn-emit-cache-tags-help",
		name = "emit-cache-tags", required = false
	)
	public boolean emitCacheTags();

	@Meta.AD(deflt = "false", name = "enabled", required = false)
	public boolean enabled();

	@Meta.AD(
		description = "cdn-endpoint-help", name = "endpoint", required = false
	)
	public String endpoint();

	@Meta.AD(
		deflt = "lfr-", description = "cdn-namespace-help", name = "namespace",
		required = false
	)
	public String namespace();

	@Meta.AD(
		deflt = "fastly", description = "cdn-provider-key-help",
		name = "provider-key", required = false
	)
	public String providerKey();

	@Meta.AD(
		description = "cdn-service-id-help", name = "service-id",
		required = false
	)
	public String serviceId();

	@Meta.AD(
		deflt = "true", description = "cdn-soft-purge-help",
		name = "soft-purge", required = false
	)
	public boolean softPurge();

}