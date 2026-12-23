/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.model;

/**
 * @author Shinn Lok
 */
public interface Rels {

	public static final String ACCOUNT = "account";

	public static final String ACCOUNT_INDIVIDUALS = "account-individuals";

	public static final String ACCOUNT_LIFECYCLE = "account-lifecycle";

	public static final String ACCOUNT_LIFECYCLE_ACCOUNTS =
		"account-lifecycle-accounts";

	public static final String ACCOUNT_LIFECYCLE_METRIC =
		"account-lifecycle-metric";

	public static final String ACCOUNT_LIFECYCLE_METRICS =
		"account-lifecycle-metrics";

	public static final String ACCOUNT_LIFECYCLE_NEW_ACCOUNTS =
		"account-lifecycle-new-accounts";

	public static final String ACCOUNT_LIFECYCLE_OVERVIEW =
		"account-lifecycle-overview";

	public static final String ACCOUNT_LIFECYCLE_STAGE_RULES =
		"account-lifecycle-stage-rules";

	public static final String ACCOUNT_LIFECYCLE_STAGE_TRANSITIONS =
		"account-lifecycle-stage-transitions";

	public static final String ACCOUNT_LIFECYCLE_STAGES =
		"account-lifecycle-stages";

	public static final String ACCOUNT_LIFECYCLE_STALLED_ACCOUNTS =
		"account-lifecycle-stalled-accounts";

	public static final String ACCOUNT_LIFECYCLE_STATUS =
		"account-lifecycle-status";

	public static final String ACCOUNT_LIFECYCLES = "account-lifecycles";

	public static final String ACCOUNT_NAMES = "account-names";

	public static final String ACCOUNT_OVERVIEW = "account-overview";

	public static final String ACCOUNTS = "accounts";

	public static final String ACCOUNTS_METRICS = "accounts-metrics";

	public static final String ACTIVITIES = "activities";

	public static final String ACTIVITY = "activity";

	public static final String ACTIVITY_ASSETS = "activity-assets";

	public static final String ADMIN_DATA = "admin-data";

	public static final String ADMIN_NANITE = "admin-nanite";

	public static final String ADMIN_NANITES = "admin-nanites";

	public static final String API_USAGE_METRICS = "api-usage-metrics";

	public static final String ASSET = "asset";

	public static final String ASSET_SUMMARIES = "asset-summaries";

	public static final String ASSET_SUMMARY_CATEGORIES =
		"asset-summary-categories";

	public static final String ASSET_SUMMARY_CMP_PROJECTS =
		"asset-summary-cmp-projects";

	public static final String ASSET_SUMMARY_MIME_TYPES =
		"asset-summary-mime-types";

	public static final String ASSET_SUMMARY_TAGS = "asset-summary-tags";

	public static final String ASSET_SUMMARY_TYPES = "asset-summary-types";

	public static final String ASSET_SUMMARY_VOCABULARIES =
		"asset-summary-vocabularies";

	public static final String ASSETS = "assets";

	public static final String BIGQUERY_PRICES = "bigquery-prices";

	public static final String BLOCKED_KEYWORD = "blocked-keyword";

	public static final String BLOCKED_KEYWORDS = "blocked-keywords";

	public static final String BULK = "bulk";

	public static final String CAMPAIGN = "campaign";

	public static final String CAMPAIGN_ACCOUNTS = "campaign-accounts";

	public static final String CAMPAIGN_ACQUISITION_PROPERTIES =
		"campaign-acquisition-properties";

	public static final String CAMPAIGN_INDIVIDUALS = "campaign-individuals";

	public static final String CAMPAIGN_NAMES = "campaign-names";

	public static final String CAMPAIGNS = "campaigns";

	public static final String CAMPAIGNS_METRICS = "campaigns-metrics";

	public static final String CAMPAIGNS_TOP = "campaigns-top";

	public static final String CATALOG_FIELDS = "catalog-fields";

	public static final String CHANNEL = "channel";

	public static final String CHANNEL_CLEAR = "channel-clear";

	public static final String CHANNEL_DATA_SOURCES = "channel-data-sources";

	public static final String CHANNELS = "channels";

	public static final String CONNECTOR = "connector";

	public static final String CONNECTOR_INPUT_OPTIONS =
		"connector-input-options";

	public static final String CONNECTORS = "connectors";

	public static final String CSV_INDIVIDUALS = "csv-individuals";

	public static final String DATA_SOURCE = "data-source";

	public static final String DATA_SOURCE_AUTHORIZATION_CODE =
		"data-source-authorization-code";

	public static final String DATA_SOURCE_AUTHORIZATION_URL =
		"data-source-authorization-url";

	public static final String DATA_SOURCE_CHANNEL_CONNECTED =
		"data-sources-connected";

	public static final String DATA_SOURCE_CONNECTION_TESTS =
		"data-source-connection-tests";

	public static final String DATA_SOURCE_DISCONNECT =
		"data-source-disconnect";

	public static final String DATA_SOURCE_DISCONNECT_ALL =
		"data-source-disconnect-all";

	public static final String DATA_SOURCE_ENTITIES = "data-source-entities";

	public static final String DATA_SOURCE_ENTITY_FILTER_VALUES =
		"data-source-entity-filter-values";

	public static final String DATA_SOURCE_FIELDS = "data-source-fields";

	public static final String DATA_SOURCE_INPUTS = "data-source-inputs";

	public static final String DATA_SOURCE_MARKETO_ACTIVITIES_IMPORT_RETRY =
		"data-source-marketo-activities-import-retry";

	public static final String DATA_SOURCE_METRICS_ACCOUNTS_COUNT =
		"data-source-metrics-accounts-count";

	public static final String DATA_SOURCE_METRICS_CAMPAIGNS_COUNT =
		"data-source-metrics-campaigns-count";

	public static final String DATA_SOURCE_METRICS_EVENTS_COUNT =
		"data-source-metrics-events-count";

	public static final String DATA_SOURCE_METRICS_IMPORTED_ACCOUNTS_COUNTS =
		"data-source-metrics-imported-accounts-counts";

	public static final String DATA_SOURCE_METRICS_USERS_COUNT =
		"data-source-metrics-users-count";

	public static final String DATA_SOURCE_PROGRESS = "data-source-progress";

	public static final String DATA_SOURCE_RECONNECT = "data-source-reconnect";

	public static final String DATA_SOURCE_USAGE_METRICS =
		"data-source-usage-metrics";

	public static final String DATA_SOURCES = "data-sources";

	public static final String DATA_SOURCES_FIELDS = "data-sources-fields";

	public static final String DATA_SOURCES_PROVIDER_TYPES =
		"data-sources-provider-types";

	public static final String DEFINITIONS_INDIVIDUAL_ATTRIBUTES =
		"definitions-individual-attributes";

	public static final String DXP_ENTITIES_USERS_COUNT =
		"dxp-entities-users-count";

	public static final String FIELD = "field";

	public static final String FIELD_MAPPING = "field-mapping";

	public static final String FIELD_MAPPINGS = "field-mappings";

	public static final String FIELD_NAMES = "field-names";

	public static final String FIELDS = "fields";

	public static final String IDENTITIES_COUNT = "identities-count";

	public static final String IMPORTED_ACCOUNTS_REQUEST =
		"imported-accounts-request";

	public static final String INDIVIDUAL = "individual";

	public static final String INDIVIDUAL_INDIVIDUAL_SEGMENTS =
		"individual-individual-segments";

	public static final String INDIVIDUAL_SEGMENT = "individual-segment";

	public static final String INDIVIDUAL_SEGMENT_ACTIVATION =
		"individual-segment-activation";

	public static final String INDIVIDUAL_SEGMENT_ASSIGN_CHANNEL =
		"individual-segment-assign-channel";

	public static final String INDIVIDUAL_SEGMENT_INDIVIDUALS =
		"individual-segment-individuals";

	public static final String INDIVIDUAL_SEGMENT_MEMBERSHIP =
		"individual-segment-membership";

	public static final String INDIVIDUAL_SEGMENT_MEMBERSHIP_CHANGES =
		"individual-segment-membership-changes";

	public static final String INDIVIDUAL_SEGMENT_MEMBERSHIPS =
		"individual-segment-memberships";

	public static final String INDIVIDUAL_SEGMENTS = "individual-segments";

	public static final String INDIVIDUALS = "individuals";

	public static final String INDIVIDUALS_COUNT = "individuals-count";

	public static final String INDIVIDUALS_CREATED_BETWEEN_COUNT =
		"individuals-created-between-count";

	public static final String INDIVIDUALS_CREATED_SINCE_COUNT =
		"individuals-created-since-count";

	public static final String INDIVIDUALS_DISTRIBUTION =
		"individuals-distribution";

	public static final String INDIVIDUALS_ENRICHED_PROFILES_COUNT =
		"individuals-enriched-profiles-count";

	public static final String INTEREST_KEYWORDS = "interest-keywords";

	public static final String INTERESTS = "interests";

	public static final String ORGANIZATIONS = "organizations";

	public static final String PAGE_EXPERIENCES = "page-experiences";

	public static final String PAGE_VISITED = "page-visited";

	public static final String PAGES_VISITED = "pages-visited";

	public static final String PREVIEW_DISABLED_SEGMENTS =
		"preview-disabled-segments";

	public static final String PROJECT_USAGE_METRICS = "project-usage-metrics";

	public static final String PROJECTS_LAST_SEEN_DATE =
		"projects-last-seen-date";

	public static final String PROJECTS_METRICS = "projects-metrics";

	public static final String SEGMENT_NEW_MEMBERS_COUNT =
		"segment-new-members-count";

	public static final String SESSION_ACQUISITION_PROPERTIES =
		"session-acquisition-properties";

	public static final String SESSION_VALUES = "session-values";

	public interface Interests {

		public static final String PAGES_VISITED = "pages-visited";

	}

}