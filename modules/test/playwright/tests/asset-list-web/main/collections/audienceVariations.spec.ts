/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page, expect, mergeTests} from '@playwright/test';

import {collectionsPagesTest} from '../../../../fixtures/collectionsPagesTest';
import {dataApiHelpersTest} from '../../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../../fixtures/featureFlagsTest';
import {isolatedSiteTest} from '../../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../../fixtures/loginTest';
import {DataApiHelpers} from '../../../../helpers/ApiHelpers';
import {liferayConfig} from '../../../../liferay.config';
import {CollectionsPage} from '../../../../pages/asset-list-web/CollectionsPage';
import {clickAndExpectToBeVisible} from '../../../../utils/clickAndExpectToBeVisible';
import {getRandomInt} from '../../../../utils/getRandomInt';
import getRandomString from '../../../../utils/getRandomString';
import getBasicWebContentStructureId from '../../../../utils/structured-content/getBasicWebContentStructureId';
import {waitForAlert} from '../../../../utils/waitForAlert';
import getCollectionDefinition from '../../../layout-content-page-editor-web/main/utils/getCollectionDefinition';
import getPageDefinition from '../../../layout-content-page-editor-web/main/utils/getPageDefinition';

const test = mergeTests(
	loginTest(),
	isolatedSiteTest,
	dataApiHelpersTest,
	featureFlagsTest({
		'LPD-78863': {enabled: false, system: true}, // DXP Segments
		'LPD-85746': {enabled: true}, // Audiences
		'LPD-109242': {enabled: true}, // Collections Audiences
		'LPS-178052': {enabled: true}, // Site Pages API
	}),
	collectionsPagesTest
);

test(
	'Offers the audiences in the site scope that have no variation yet',
	{tag: '@LPD-113735'},
	async ({apiHelpers, collectionsPage, page, site}) => {
		const audienceName = getRandomString() + ' Audience';
		const otherSiteAudienceName = getRandomString() + ' Audience';
		const siteAudienceName = getRandomString() + ' Audience';

		// Create an audience for every site, one scoped to the site and one
		// scoped to another site

		const otherSite = await apiHelpers.headlessAdminSite.postSite({
			name: getRandomString(),
		});

		await apiHelpers.jsonWebServicesAudiencesEntry.addAudiencesEntry({
			name: audienceName,
		});

		await apiHelpers.jsonWebServicesAudiencesEntry.addAudiencesEntry({
			groupERCs: [otherSite.externalReferenceCode],
			name: otherSiteAudienceName,
		});

		await apiHelpers.jsonWebServicesAudiencesEntry.addAudiencesEntry({
			groupERCs: [site.externalReferenceCode],
			name: siteAudienceName,
		});

		// Create a manual collection of Web Content Articles

		await collectionsPage.goto(site.friendlyUrlPath);

		await collectionsPage.addNewManualCollection(getRandomString());

		await collectionsPage.configureSourceItemType({
			itemSubtype: 'Basic Web Content',
			itemType: 'Web Content Article',
		});

		await collectionsPage.save();

		// Only the audiences in the site scope are offered

		await collectionsPage.openAudiencePicker();

		await expect(
			page.getByRole('option', {exact: true, name: audienceName})
		).toBeVisible();

		await expect(
			page.getByRole('option', {exact: true, name: siteAudienceName})
		).toBeVisible();

		await expect(
			page.getByRole('option', {exact: true, name: otherSiteAudienceName})
		).not.toBeVisible();

		// Add a variation for the audience

		await page.reload();

		await collectionsPage.addAudienceVariation(audienceName);

		await expect(
			page.locator('.sortable-list-item').filter({hasText: audienceName})
		).toBeVisible();

		await expect(
			page.getByText('No Personalized Variations Yet')
		).not.toBeVisible();

		// The audience with a variation is no longer offered

		await collectionsPage.openAudiencePicker();

		await expect(
			page.getByRole('option', {exact: true, name: siteAudienceName})
		).toBeVisible();

		await expect(
			page.getByRole('option', {exact: true, name: audienceName})
		).not.toBeVisible();
	}
);

test(
	'A manual collection display shows the variation of the highest-priority audience the visitor matches',
	{tag: '@LPD-113735'},
	async ({apiHelpers, collectionsPage, page, site}) => {
		const collectionName = getRandomString();

		// Create two audiences matched by a cookie each

		const firstAudience = await addCookieAudience(apiHelpers);
		const secondAudience = await addCookieAudience(apiHelpers);

		// Create a web content article for each variation

		const ddmStructureId = await getBasicWebContentStructureId(apiHelpers);

		const defaultWebContentTitle = getRandomString();
		const firstAudienceWebContentTitle = getRandomString();
		const secondAudienceWebContentTitle = getRandomString();

		await apiHelpers.jsonWebServicesJournal.addWebContent({
			ddmStructureId,
			groupId: site.id,
			titleMap: {en_US: defaultWebContentTitle},
		});

		await apiHelpers.jsonWebServicesJournal.addWebContent({
			ddmStructureId,
			groupId: site.id,
			titleMap: {en_US: firstAudienceWebContentTitle},
		});

		await apiHelpers.jsonWebServicesJournal.addWebContent({
			ddmStructureId,
			groupId: site.id,
			titleMap: {en_US: secondAudienceWebContentTitle},
		});

		// Create a manual collection with a variation for each audience, the
		// first audience having the highest priority

		await collectionsPage.goto(site.friendlyUrlPath);

		await collectionsPage.addNewManualCollection(collectionName);

		await collectionsPage.configureSourceItemType({
			itemSubtype: 'Basic Web Content',
			itemType: 'Web Content Article',
		});

		await collectionsPage.save();

		await collectionsPage.selectAssets([defaultWebContentTitle]);

		await collectionsPage.addAudienceVariation(
			firstAudience.audiencesEntry.name
		);

		await collectionsPage.selectAssets([firstAudienceWebContentTitle]);

		await collectionsPage.addAudienceVariation(
			secondAudience.audiencesEntry.name
		);

		await collectionsPage.selectAssets([secondAudienceWebContentTitle]);

		// Display the collection and visit it matching each set of audiences

		const layoutURL = await addCollectionDisplayPage({
			apiHelpers,
			collectionName,
			collectionsPage,
			site,
		});

		await expectCollectionDisplayVariations({
			defaultWebContentTitle,
			firstAudience,
			firstAudienceWebContentTitle,
			layoutURL,
			page,
			secondAudience,
			secondAudienceWebContentTitle,
		});
	}
);

test(
	'A dynamic collection display shows the variation of the highest-priority audience the visitor matches',
	{tag: '@LPD-113735'},
	async ({apiHelpers, collectionsPage, page, site}) => {
		const collectionName = getRandomString();

		// Create two audiences matched by a cookie each

		const firstAudience = await addCookieAudience(apiHelpers);
		const secondAudience = await addCookieAudience(apiHelpers);

		// Create a web content article for each variation

		const ddmStructureId = await getBasicWebContentStructureId(apiHelpers);

		const defaultWebContentTitle = 'Default' + getRandomInt();
		const firstAudienceWebContentTitle = 'First' + getRandomInt();
		const secondAudienceWebContentTitle = 'Second' + getRandomInt();

		await apiHelpers.jsonWebServicesJournal.addWebContent({
			ddmStructureId,
			groupId: site.id,
			titleMap: {en_US: defaultWebContentTitle},
		});

		await apiHelpers.jsonWebServicesJournal.addWebContent({
			ddmStructureId,
			groupId: site.id,
			titleMap: {en_US: firstAudienceWebContentTitle},
		});

		await apiHelpers.jsonWebServicesJournal.addWebContent({
			ddmStructureId,
			groupId: site.id,
			titleMap: {en_US: secondAudienceWebContentTitle},
		});

		// Create a dynamic collection with a variation for each audience,
		// each variation filtering its own web content by title and the first
		// audience having the highest priority

		await collectionsPage.goto(site.friendlyUrlPath);

		await collectionsPage.addNewDynamicCollection(collectionName);

		await configureTitleFilteredWebContent(
			collectionsPage,
			defaultWebContentTitle
		);

		await collectionsPage.addAudienceVariation(
			firstAudience.audiencesEntry.name
		);

		await configureTitleFilteredWebContent(
			collectionsPage,
			firstAudienceWebContentTitle
		);

		await collectionsPage.addAudienceVariation(
			secondAudience.audiencesEntry.name
		);

		await configureTitleFilteredWebContent(
			collectionsPage,
			secondAudienceWebContentTitle
		);

		// Display the collection and visit it matching each set of audiences

		const layoutURL = await addCollectionDisplayPage({
			apiHelpers,
			collectionName,
			collectionsPage,
			site,
		});

		await expectCollectionDisplayVariations({
			defaultWebContentTitle,
			firstAudience,
			firstAudienceWebContentTitle,
			layoutURL,
			page,
			secondAudience,
			secondAudienceWebContentTitle,
		});
	}
);

test(
	'Replaces the segment of a hidden dynamic collection variation with an audience',
	{tag: ['@LPD-118257', '@LPD-118974']},
	async ({apiHelpers, collectionsPage, page, site}) => {
		const audienceName = getRandomString() + ' Audience';
		const collectionName = getRandomString();
		const segmentName = getRandomString();
		const segmentTitle = 'Segment' + getRandomInt();

		// Create an audience and a segment

		await apiHelpers.jsonWebServicesAudiencesEntry.addAudiencesEntry({
			groupERCs: [site.externalReferenceCode],
			name: audienceName,
		});

		const segmentsEntry = await addSegmentsEntry({
			apiHelpers,
			name: segmentName,
			site,
		});

		// Create a dynamic collection with a segment variation that filters
		// web content by title, hidden while only audiences are enabled

		const assetListEntry =
			await apiHelpers.jsonWebServicesAssetListEntry.addDynamicAssetListEntry(
				{
					groupId: site.id,
					title: collectionName,
					typeSettings: [
						'anyAssetType=true',
						`groupIds=${site.id}`,
					].join('\n'),
				}
			);

		await apiHelpers.jsonWebServicesAssetListEntry.updateAssetListEntry({
			assetListEntryId: assetListEntry.assetListEntryId,
			groupId: site.id,
			segmentsEntryId: segmentsEntry.segmentsEntryId,
			typeSettings: [
				'anyAssetType=true',
				'filters=' +
					JSON.stringify([
						{
							operatorName: 'contains',
							propertyName: 'title',
							quantifier: 'any',
							value: segmentTitle,
						},
					]),
				`groupIds=${site.id}`,
			].join('\n'),
		});

		// Replace the segment of the variation with the audience from the
		// hidden variations modal

		await collectionsPage.goto(site.friendlyUrlPath);

		await collectionsPage.openCollection(collectionName);

		await clickAndExpectToBeVisible({
			target: page.getByRole('dialog', {
				exact: true,
				name: 'Manage Hidden Variations',
			}),
			trigger: page
				.locator('.modal')
				.filter({hasText: 'Hidden Personalized Variations'})
				.getByRole('button', {
					exact: true,
					name: 'Manage Hidden Variations',
				}),
		});

		await replaceVariationSegment({audienceName, page, segmentName});

		// The audience variation has the filter of the segment variation

		await expect(
			page.locator('.sortable-list-item').filter({hasText: audienceName})
		).toBeVisible();

		await expect(
			collectionsPage.conditionBuilder.getByRole('textbox')
		).toHaveValue(segmentTitle);

		// The segment variation is still available

		await clickAndExpectToBeVisible({
			target: page.getByRole('menuitem', {
				name: 'Manage Hidden Variations',
			}),
			trigger: page.getByRole('button', {name: 'Create Variation'}),
		});
	}
);

test(
	'Replaces the segment of a hidden manual collection variation with an audience',
	{tag: ['@LPD-118257', '@LPD-118974']},
	async ({apiHelpers, collectionsPage, page, site}) => {
		const audienceName = getRandomString() + ' Audience';
		const collectionName = getRandomString();
		const segmentName = getRandomString();
		const webContentTitle = getRandomString();

		// Create an audience, a segment, and a web content article

		await apiHelpers.jsonWebServicesAudiencesEntry.addAudiencesEntry({
			groupERCs: [site.externalReferenceCode],
			name: audienceName,
		});

		const segmentsEntry = await addSegmentsEntry({
			apiHelpers,
			name: segmentName,
			site,
		});

		const webContent =
			await apiHelpers.jsonWebServicesJournal.addWebContent({
				ddmStructureId: await getBasicWebContentStructureId(apiHelpers),
				groupId: site.id,
				titleMap: {en_US: webContentTitle},
			});

		// Create a manual collection with a segment variation, hidden while
		// only audiences are enabled

		await collectionsPage.goto(site.friendlyUrlPath);

		await collectionsPage.addNewManualCollection(collectionName);

		await collectionsPage.configureSourceItemType({
			itemSubtype: 'Basic Web Content',
			itemType: 'Web Content Article',
		});

		await collectionsPage.save();

		const assetEntry = await apiHelpers.jsonWebServicesAssetEntry.getEntry({
			className: 'com.liferay.journal.model.JournalArticle',
			classPK: String(webContent.resourcePrimKey),
		});

		const assetListEntryId = String(
			await collectionsPage.getCollectionClassPK(
				collectionName,
				site.friendlyUrlPath
			)
		);

		await apiHelpers.jsonWebServicesAssetListEntry.addAssetEntrySelection({
			assetEntryId: assetEntry.entryId,
			assetListEntryId,
			groupId: site.id,
			segmentsEntryId: segmentsEntry.segmentsEntryId,
		});

		// The hidden variations modal is shown only the first time

		const sessionClickResponsePromise = page.waitForResponse(
			(response) =>
				response.url().includes('session_click') &&
				response
					.request()
					.postData()
					?.includes(
						`hasHiddenVariationsModalBeenShown_${assetListEntryId}"`
					)
		);

		await collectionsPage.openCollection(collectionName);

		const hiddenVariationsModal = page
			.locator('.modal')
			.filter({hasText: 'Hidden Personalized Variations'});

		await expect(hiddenVariationsModal).toBeVisible();

		await sessionClickResponsePromise;

		await hiddenVariationsModal
			.getByRole('button', {exact: true, name: 'Not Now'})
			.click();

		await expect(hiddenVariationsModal).not.toBeVisible();

		await page.reload();

		await expect(
			page.getByRole('button', {name: 'Add Personalized Variation'})
		).toBeVisible();

		await expect(hiddenVariationsModal).not.toBeVisible();

		// Replace the segment of the variation with the audience from the
		// add variation dropdown

		await clickAndExpectToBeVisible({
			target: page.getByRole('menuitem', {
				name: 'Manage Hidden Variations',
			}),
			trigger: page.getByRole('button', {name: 'Create Variation'}),
		});

		await clickAndExpectToBeVisible({
			target: page.getByRole('dialog', {
				exact: true,
				name: 'Manage Hidden Variations',
			}),
			trigger: page.getByRole('menuitem', {
				name: 'Manage Hidden Variations',
			}),
		});

		await replaceVariationSegment({audienceName, page, segmentName});

		// The audience variation has the selected items of the segment
		// variation

		await expect(
			page.locator('.sortable-list-item').filter({hasText: audienceName})
		).toBeVisible();

		await expect(
			page.getByRole('cell', {name: webContentTitle}).first()
		).toBeVisible();

		// The segment variation is still available

		await clickAndExpectToBeVisible({
			target: page.getByRole('menuitem', {
				name: 'Manage Hidden Variations',
			}),
			trigger: page.getByRole('button', {name: 'Create Variation'}),
		});
	}
);

type CookieAudience = {
	audiencesEntry: {externalReferenceCode: string; name: string};
	cookieName: string;
};

async function addCollectionDisplayPage({
	apiHelpers,
	collectionName,
	collectionsPage,
	site,
}: {
	apiHelpers: DataApiHelpers;
	collectionName: string;
	collectionsPage: CollectionsPage;
	site: Site;
}) {
	const layout = await apiHelpers.headlessDelivery.createSitePage({
		pageDefinition: getPageDefinition([
			getCollectionDefinition({
				classPK: await collectionsPage.getCollectionClassPK(
					collectionName,
					site.friendlyUrlPath
				),
				id: getRandomString(),
				listStyle: 'Bulleted List (Journal)',
			}),
		]),
		siteId: site.id,
		title: getRandomString(),
	});

	return `/web${site.friendlyUrlPath}${layout.friendlyUrlPath}`;
}

async function addCookieAudience(
	apiHelpers: DataApiHelpers
): Promise<CookieAudience> {
	const cookieName = getRandomString();

	const audiencesEntry =
		await apiHelpers.jsonWebServicesAudiencesEntry.addAudiencesEntry({
			name: getRandomString() + ' Audience',
			rules: [
				{
					attribute: 'cookies',
					operator: 'includes',
					value: `${cookieName}=true`,
				},
			],
		});

	return {audiencesEntry, cookieName};
}

async function addSegmentsEntry({
	apiHelpers,
	name,
	site,
}: {
	apiHelpers: DataApiHelpers;
	name: string;
	site: Site;
}) {
	return await apiHelpers.jsonWebServicesSegmentsEntry.addSegmentsEntry({
		criteria: {
			criteria: {
				user: {
					conjunction: 'and',
					filterString: `(firstName eq 'Test')`,
					typeValue: 'model',
				},
			},
			filterString: {model: `(firstName eq 'Test')`},
		},
		groupId: site.id,
		name,
	});
}

async function configureTitleFilteredWebContent(
	collectionsPage: CollectionsPage,
	title: string
) {
	await collectionsPage.configureSourceItemType({
		itemSubtype: 'Basic Web Content',
		itemType: 'Web Content Article',
	});

	await collectionsPage.addFilterConditions([
		{
			field: 'Title',
			fieldGroup: 'Common Fields',
			operator: 'Contains',
			quantifier: 'Any of the Following',
			value: title,
		},
	]);

	await collectionsPage.save();
}

async function expectCollectionDisplayVariations({
	defaultWebContentTitle,
	firstAudience,
	firstAudienceWebContentTitle,
	layoutURL,
	page,
	secondAudience,
	secondAudienceWebContentTitle,
}: {
	defaultWebContentTitle: string;
	firstAudience: CookieAudience;
	firstAudienceWebContentTitle: string;
	layoutURL: string;
	page: Page;
	secondAudience: CookieAudience;
	secondAudienceWebContentTitle: string;
}) {

	// Accept functional cookies

	await page.context().addCookies([
		{
			name: 'CONSENT_TYPE_FUNCTIONAL',
			url: liferayConfig.environment.baseUrl,
			value: 'true',
		},
	]);

	// Matching only the second audience shows its variation once the browser
	// has detected it

	await page.context().addCookies([
		{
			name: secondAudience.cookieName,
			url: liferayConfig.environment.baseUrl,
			value: 'true',
		},
	]);

	await page.goto(layoutURL);

	await expectDetectedAudiences(page, {
		detected: [secondAudience.audiencesEntry.externalReferenceCode],
		notDetected: [firstAudience.audiencesEntry.externalReferenceCode],
	});

	await page.reload();

	await expect(page.getByText(secondAudienceWebContentTitle)).toBeVisible();

	await expect(page.getByText(defaultWebContentTitle)).not.toBeVisible();

	// Matching both audiences shows the variation with the highest priority

	await page.context().addCookies([
		{
			name: firstAudience.cookieName,
			url: liferayConfig.environment.baseUrl,
			value: 'true',
		},
	]);

	await page.goto(layoutURL);

	await expectDetectedAudiences(page, {
		detected: [
			firstAudience.audiencesEntry.externalReferenceCode,
			secondAudience.audiencesEntry.externalReferenceCode,
		],
		notDetected: [],
	});

	await page.reload();

	await expect(page.getByText(firstAudienceWebContentTitle)).toBeVisible();

	await expect(
		page.getByText(secondAudienceWebContentTitle)
	).not.toBeVisible();

	// Matching no audience shows the default variation

	await page.context().clearCookies({
		name: new RegExp(
			`^(${firstAudience.cookieName}|${secondAudience.cookieName})$`
		),
	});

	await page.goto(layoutURL);

	await expectDetectedAudiences(page, {
		detected: [],
		notDetected: [
			firstAudience.audiencesEntry.externalReferenceCode,
			secondAudience.audiencesEntry.externalReferenceCode,
		],
	});

	await page.reload();

	await expect(page.getByText(defaultWebContentTitle)).toBeVisible();

	await expect(
		page.getByText(firstAudienceWebContentTitle)
	).not.toBeVisible();
}

async function expectDetectedAudiences(
	page: Page,
	{detected, notDetected}: {detected: string[]; notDetected: string[]}
) {
	await expect(async () => {
		const cookies = await page.context().cookies();

		const audiencesCookie = cookies.find(
			(cookie) => cookie.name === 'com.liferay.frontend.js.audiences'
		);

		const audienceEntryERCs: string[] = JSON.parse(
			decodeURIComponent(audiencesCookie?.value ?? '[]')
		);

		expect(audienceEntryERCs).toEqual(expect.arrayContaining(detected));
		expect(
			audienceEntryERCs.filter((audienceEntryERC) =>
				notDetected.includes(audienceEntryERC)
			)
		).toEqual([]);
	}).toPass();
}

async function replaceVariationSegment({
	audienceName,
	page,
	segmentName,
}: {
	audienceName: string;
	page: Page;
	segmentName: string;
}) {
	const manageDeprecatedVariationsModal = page.getByRole('dialog', {
		exact: true,
		name: 'Manage Hidden Variations',
	});

	await manageDeprecatedVariationsModal
		.getByRole('combobox', {name: 'Hidden Personalized Variation'})
		.click();

	await page.getByRole('option', {exact: true, name: segmentName}).click();

	await manageDeprecatedVariationsModal
		.getByRole('combobox', {exact: true, name: 'Audience'})
		.click();

	await page.getByRole('option', {exact: true, name: audienceName}).click();

	await manageDeprecatedVariationsModal
		.getByRole('button', {
			exact: true,
			name: 'Create Personalized Variation',
		})
		.click();

	await waitForAlert(
		page,
		`The ${segmentName} variation now uses the ${audienceName} audience and is visible again.`
	);
}
