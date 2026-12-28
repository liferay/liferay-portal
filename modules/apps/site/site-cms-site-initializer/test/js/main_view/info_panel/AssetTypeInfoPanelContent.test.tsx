/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {SidePanel} from '@clayui/core';
import {FrontendDataSetContext} from '@liferay/frontend-data-set-web';
import {act, cleanup, render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import SpaceService from '../../../../src/main/resources/META-INF/resources/js/common/services/SpaceService';
import {Space} from '../../../../src/main/resources/META-INF/resources/js/common/types/Space';
import {FDS_EVENT_UPDATE_DISPLAY} from '../../../../src/main/resources/META-INF/resources/js/common/utils/constants';
import AssetTypeInfoPanelContent from '../../../../src/main/resources/META-INF/resources/js/main_view/info_panel/AssetTypeInfoPanelContent';
import ObjectEntryService from '../../../../src/main/resources/META-INF/resources/js/main_view/info_panel/services/ObjectEntryService';
import {executeAsyncItemAction} from '../../../../src/main/resources/META-INF/resources/js/main_view/props_transformer/utils/executeAsyncItemAction';
import {
	CONTENT_OBJECT_ENTRY,
	DOCUMENT_OBJECT_ENTRY,
	FOLDER_OBJECT_ENTRY,
} from './mocks';

jest.mock(
	'../../../../src/main/resources/META-INF/resources/js/main_view/props_transformer/utils/executeAsyncItemAction'
);

const testObjectEntryData = {
	data: {
		numberOfObjectEntries:
			FOLDER_OBJECT_ENTRY.embedded.numberOfObjectEntries,
		numberOfObjectEntryFolders:
			FOLDER_OBJECT_ENTRY.embedded.numberOfObjectEntryFolders,
	},
};

const testSpace = {
	externalReferenceCode: 'a0a0a05e-61d2-248e-4ffa-ae1df094e695',
	id: 36030,
	name: 'GSpace',
	settings: {
		logoColor: 'outline-0',
	},
} as Space;

const testAdditionalProps = {
	breadcrumbProps: {
		breadcrumbItems: [
			{
				label: testSpace.name,
			},
			{
				label: 'content',
			},
			{
				label: 'content-folder',
			},
		],
		displayType: 'outline-0',
		size: 'sm',
	},
	candidateAssetLibraries: [testSpace.id],
	cmpEnabled: true,
	fileMimeTypeIcons: {
		default: 'document-default',
		image: 'document-image',
	},
	objectDefinitionCssClasses: {
		L_CMS_BASIC_WEB_CONTENT: 'content-icon-basic-content',
		default: 'content-icon-custom-structure',
	},
	objectDefinitionIcons: {
		L_CMS_BASIC_WEB_CONTENT: 'forms',
		default: 'web-content',
	},
};

describe('CMS Asset Type Info Panel', () => {
	beforeEach(() => {
		SpaceService.getSpace = jest.fn().mockResolvedValue(testSpace);
		ObjectEntryService.getObjectEntry = jest
			.fn()
			.mockResolvedValue(testObjectEntryData);
	});

	afterEach(() => {
		jest.resetAllMocks();
		cleanup();
	});

	it('renders the tabs with the icon only and the label on hover', () => {
		render(
			<SidePanel containerRef={{current: null}}>
				<AssetTypeInfoPanelContent
					additionalProps={testAdditionalProps}
					items={[CONTENT_OBJECT_ENTRY] as any}
				/>
			</SidePanel>
		);

		const tab = screen.getByRole('tab', {name: 'comments'});

		expect(tab).toHaveAttribute('title', 'comments');

		expect(tab.querySelector('.lexicon-icon-comments')).toBeInTheDocument();

		expect(tab.querySelector('.sr-only')).toHaveTextContent('comments');
	});

	it('renders no Projects tab when CMP is disabled', () => {
		render(
			<SidePanel containerRef={{current: null}}>
				<AssetTypeInfoPanelContent
					additionalProps={{
						...testAdditionalProps,
						cmpEnabled: false,
					}}
					items={[CONTENT_OBJECT_ENTRY] as any}
				/>
			</SidePanel>
		);

		expect(screen.getByRole('tab', {name: 'versions'})).toBeInTheDocument();

		expect(
			screen.queryByRole('tab', {name: 'projects'})
		).not.toBeInTheDocument();
	});

	it('renders the component for a Web Content asset type', async () => {
		const {container} = render(
			<SidePanel containerRef={{current: null}}>
				<AssetTypeInfoPanelContent
					additionalProps={testAdditionalProps}
					items={[CONTENT_OBJECT_ENTRY] as any}
				/>
			</SidePanel>
		);

		expect(container).toBeInTheDocument();

		expect(
			screen.getByRole('heading', {
				name: CONTENT_OBJECT_ENTRY.embedded.title,
			})
		).toBeInTheDocument();

		expect(container.querySelector('use')?.getAttribute('href')).toContain(
			'forms'
		);

		expect(screen.queryByRole('img')).not.toBeInTheDocument();

		expect(screen.getAllByRole('tab')).toHaveLength(6);

		expect(screen.getByRole('tab', {name: 'details'})).toBeInTheDocument();
		expect(
			screen.getByRole('tab', {name: 'categorization'})
		).toBeInTheDocument();
		expect(
			screen.getByRole('tab', {name: 'performance'})
		).toBeInTheDocument();
		expect(screen.getByRole('tab', {name: 'versions'})).toBeInTheDocument();
		expect(screen.getByRole('tab', {name: 'comments'})).toBeInTheDocument();
		expect(screen.getByRole('tab', {name: 'projects'})).toBeInTheDocument();

		expect(screen.getByText('metadata')).toBeInTheDocument();

		expect(screen.queryByText('url')).not.toBeInTheDocument();

		expect(screen.getByText('location')).toBeInTheDocument();

		expect(screen.getByText('author')).toBeInTheDocument();

		expect(
			screen.getByText(CONTENT_OBJECT_ENTRY.embedded.creator.name)
		).toBeInTheDocument();

		expect(screen.getByText('created')).toBeInTheDocument();

		expect(screen.getByText('modified')).toBeInTheDocument();

		expect(screen.getByText('never-expire')).toBeInTheDocument();

		expect(screen.getByText('never-review')).toBeInTheDocument();

		const breadcrumb = screen.getByLabelText('Breadcrumb');

		expect(
			await within(breadcrumb).findByRole('button', {
				name: testSpace.name,
			})
		).toBeInTheDocument();

		expect(
			within(breadcrumb).getByRole('button', {name: 'content'})
		).toBeInTheDocument();
	});

	it('renders the component for an Image asset type', async () => {
		const testFileAdditionalProps = {
			...testAdditionalProps,
			breadcrumbProps: {
				...testAdditionalProps.breadcrumbProps,
				breadcrumbItems: [
					{
						label: testSpace.name,
					},
					{
						label: 'files',
					},
				],
			},
		};

		const {container} = render(
			<SidePanel containerRef={{current: null}}>
				<AssetTypeInfoPanelContent
					additionalProps={testFileAdditionalProps}
					items={[DOCUMENT_OBJECT_ENTRY] as any}
				/>
			</SidePanel>
		);

		expect(container).toBeInTheDocument();

		expect(
			screen.getByRole('heading', {
				name: DOCUMENT_OBJECT_ENTRY.embedded.title,
			})
		).toBeInTheDocument();

		expect(container.querySelector('use')?.getAttribute('href')).toContain(
			'document-image'
		);

		const documentImagePreview = screen.getByRole('img');

		expect(documentImagePreview).toBeInTheDocument();
		expect(documentImagePreview).toHaveAttribute(
			'src',
			DOCUMENT_OBJECT_ENTRY.embedded.file.thumbnailURL
		);

		expect(screen.getAllByRole('tab')).toHaveLength(6);

		expect(screen.getByRole('tab', {name: 'details'})).toBeInTheDocument();
		expect(
			screen.getByRole('tab', {name: 'categorization'})
		).toBeInTheDocument();
		expect(
			screen.getByRole('tab', {name: 'performance'})
		).toBeInTheDocument();
		expect(screen.getByRole('tab', {name: 'versions'})).toBeInTheDocument();
		expect(screen.getByRole('tab', {name: 'comments'})).toBeInTheDocument();
		expect(screen.getByRole('tab', {name: 'projects'})).toBeInTheDocument();

		expect(screen.getByText('metadata')).toBeInTheDocument();

		expect(screen.queryByText('url')).toBeInTheDocument();

		expect(screen.getByText('jpeg')).toBeInTheDocument();

		expect(screen.getByText('1.2 MB')).toBeInTheDocument();

		expect(screen.getByText('1920x1080')).toBeInTheDocument();

		expect(screen.getByText('tall')).toBeInTheDocument();

		expect(
			screen.getByPlaceholderText(
				DOCUMENT_OBJECT_ENTRY.embedded.file.link.href
			)
		).toBeInTheDocument();

		expect(screen.getByText('location')).toBeInTheDocument();

		expect(screen.getByText('author')).toBeInTheDocument();

		expect(
			screen.getByText(DOCUMENT_OBJECT_ENTRY.embedded.creator.name)
		).toBeInTheDocument();

		expect(screen.getByText('created')).toBeInTheDocument();

		expect(screen.getByText('modified')).toBeInTheDocument();

		expect(screen.getByText('never-expire')).toBeInTheDocument();

		expect(screen.getByText('never-review')).toBeInTheDocument();

		const breadcrumb = screen.getByLabelText('Breadcrumb');

		expect(
			await within(breadcrumb).findByRole('button', {
				name: testSpace.name,
			})
		).toBeInTheDocument();

		expect(
			within(breadcrumb).getByRole('button', {name: 'files'})
		).toBeInTheDocument();
	});

	it('renders the component when the section provides no breadcrumb props', async () => {
		render(
			<SidePanel containerRef={{current: null}}>
				<AssetTypeInfoPanelContent
					additionalProps={{
						...testAdditionalProps,
						breadcrumbProps: undefined,
					}}
					items={[DOCUMENT_OBJECT_ENTRY] as any}
				/>
			</SidePanel>
		);

		expect(
			screen.getByRole('heading', {
				name: DOCUMENT_OBJECT_ENTRY.embedded.title,
			})
		).toBeInTheDocument();

		expect(screen.getByText('location')).toBeInTheDocument();

		expect(
			await screen.findByText(DOCUMENT_OBJECT_ENTRY.embedded.creator.name)
		).toBeInTheDocument();
	});

	it('renders the component for a Folder asset type', async () => {
		const {container} = render(
			<SidePanel containerRef={{current: null}}>
				<AssetTypeInfoPanelContent
					additionalProps={testAdditionalProps}
					items={[FOLDER_OBJECT_ENTRY] as any}
				/>
			</SidePanel>
		);

		expect(container).toBeInTheDocument();

		expect(
			screen.getByRole('heading', {
				name: FOLDER_OBJECT_ENTRY.embedded.title,
			})
		).toBeInTheDocument();

		expect(container.querySelector('use')?.getAttribute('href')).toContain(
			'folder'
		);

		expect(screen.queryByRole('img')).not.toBeInTheDocument();

		expect(screen.getAllByRole('tab')).toHaveLength(1);

		expect(screen.getByRole('tab', {name: 'details'})).toBeInTheDocument();

		expect(screen.getByText('metadata')).toBeInTheDocument();

		expect(screen.queryByText('url')).not.toBeInTheDocument();

		const numberOfAssets =
			FOLDER_OBJECT_ENTRY.embedded.numberOfObjectEntries +
			FOLDER_OBJECT_ENTRY.embedded.numberOfObjectEntryFolders;

		const numberOfAssetsElement = screen.getByTestId('number-of-assets');

		expect(
			await within(numberOfAssetsElement).findByText(numberOfAssets)
		).toBeInTheDocument();

		expect(screen.getByText('location')).toBeInTheDocument();

		expect(screen.getByText('author')).toBeInTheDocument();

		expect(
			screen.getByText(FOLDER_OBJECT_ENTRY.embedded.creator.name)
		).toBeInTheDocument();

		expect(screen.getByText('created')).toBeInTheDocument();

		expect(screen.getByText('modified')).toBeInTheDocument();

		const breadcrumb = screen.getByLabelText('Breadcrumb');

		expect(
			await within(breadcrumb).findByRole('button', {
				name: testSpace.name,
			})
		).toBeInTheDocument();

		expect(
			within(breadcrumb).getByRole('button', {name: 'content'})
		).toBeInTheDocument();

		expect(
			within(breadcrumb).getByRole('button', {name: 'content-folder'})
		).toBeInTheDocument();
	});

	describe('folder selected before the data set loads it', () => {
		const renderPlaceholder = (searching: boolean) =>
			render(
				<FrontendDataSetContext.Provider value={{searching} as any}>
					<SidePanel containerRef={{current: null}}>
						<AssetTypeInfoPanelContent
							additionalProps={testAdditionalProps}
							items={
								[
									{embedded: {id: 1234}, placeholder: true},
								] as any
							}
						/>
					</SidePanel>
				</FrontendDataSetContext.Provider>
			);

		it('shows a loading indicator while the data set loads', () => {
			const {container} = renderPlaceholder(true);

			expect(
				container.querySelector('.loading-animation')
			).toBeInTheDocument();

			expect(screen.queryByRole('tab')).not.toBeInTheDocument();
		});

		it('shows the empty state when the data set does not load the folder', () => {
			const {container} = renderPlaceholder(false);

			expect(
				container.querySelector('.loading-animation')
			).not.toBeInTheDocument();

			expect(screen.getByText('no-assets-selected')).toBeInTheDocument();
		});
	});

	it('renders an asset without actions', () => {
		const {container} = render(
			<SidePanel containerRef={{current: null}}>
				<AssetTypeInfoPanelContent
					additionalProps={testAdditionalProps}
					items={
						[{...CONTENT_OBJECT_ENTRY, actions: undefined}] as any
					}
				/>
			</SidePanel>
		);

		expect(
			container.querySelector('.loading-animation')
		).not.toBeInTheDocument();

		expect(screen.getAllByRole('tab').length).toBeGreaterThan(0);
	});

	describe('subscription', () => {
		const renderContent = (actions: object) =>
			render(
				<SidePanel containerRef={{current: null}}>
					<AssetTypeInfoPanelContent
						additionalProps={testAdditionalProps}
						dataSetId="testDataSetId"
						items={
							[
								{
									...CONTENT_OBJECT_ENTRY,
									actions: {
										...CONTENT_OBJECT_ENTRY.actions,
										...actions,
									},
								},
							] as any
						}
					/>
				</SidePanel>
			);

		beforeEach(() => {
			Liferay.FeatureFlags['LPD-103654'] = true;
		});

		afterEach(() => {
			delete Liferay.FeatureFlags['LPD-103654'];
		});

		it('subscribes to the asset and refreshes the data set', async () => {
			const originalFire = global.Liferay.fire;

			global.Liferay.fire = jest.fn();

			try {
				renderContent({
					get: {href: '/get', method: 'GET'},
					subscribe: {href: '/subscribe', method: 'POST'},
				});

				await userEvent.click(
					screen.getByRole('button', {name: 'subscribe'})
				);

				expect(executeAsyncItemAction).toHaveBeenCalledWith(
					expect.objectContaining({
						method: 'POST',
						url: '/subscribe',
					})
				);

				const [{refreshData}] = (executeAsyncItemAction as jest.Mock)
					.mock.calls[0];

				await act(() => refreshData());

				expect(global.Liferay.fire).toHaveBeenCalledWith(
					FDS_EVENT_UPDATE_DISPLAY,
					{id: 'testDataSetId'}
				);
			}
			finally {
				global.Liferay.fire = originalFire;
			}
		});

		it('shows the new subscription state when the asset is not refreshed', async () => {
			ObjectEntryService.getObjectEntry = jest.fn().mockResolvedValue({
				data: {
					actions: {
						unsubscribe: {href: '/unsubscribe', method: 'POST'},
					},
				},
			});

			renderContent({
				get: {href: '/get', method: 'GET'},
				subscribe: {href: '/subscribe', method: 'POST'},
			});

			await userEvent.click(
				screen.getByRole('button', {name: 'subscribe'})
			);

			const [{refreshData}] = (executeAsyncItemAction as jest.Mock).mock
				.calls[0];

			await act(() => refreshData());

			expect(ObjectEntryService.getObjectEntry).toHaveBeenCalledWith(
				'/get',
				''
			);

			expect(
				screen.getByRole('button', {name: 'unsubscribe'})
			).toBeInTheDocument();
		});

		it('shows the unsubscribe button for a subscribed asset', () => {
			renderContent({
				unsubscribe: {href: '/unsubscribe', method: 'POST'},
			});

			expect(
				screen.getByRole('button', {name: 'unsubscribe'})
			).toBeInTheDocument();

			expect(
				screen.queryByRole('button', {name: 'subscribe'})
			).not.toBeInTheDocument();
		});

		it('renders no subscription button without subscription actions', () => {
			renderContent({});

			expect(
				screen.queryByRole('button', {name: /subscribe/})
			).not.toBeInTheDocument();
		});

		it('disables the unsubscribe button and explains the inherited subscription of a folder', async () => {
			const originalGet = global.Liferay.Language.get;

			global.Liferay.Language.get = jest.fn((key: string) =>
				key ===
				'this-folder-is-subscribed-through-the-x-folder-manage-the-subscription-from-there'
					? 'This folder is subscribed through the {0} folder. Manage the subscription from there.'
					: key
			);

			try {
				render(
					<SidePanel containerRef={{current: null}}>
						<AssetTypeInfoPanelContent
							additionalProps={{
								...testAdditionalProps,
								baseFolderViewURL: '/view-folder/',
							}}
							dataSetId="testDataSetId"
							items={
								[
									{
										...FOLDER_OBJECT_ENTRY,
										embedded: {
											...FOLDER_OBJECT_ENTRY.embedded,
											subscribedObjectEntryFolderBrief: {
												id: 1234,
												title: 'Parent Folder',
											},
										},
									},
								] as any
							}
						/>
					</SidePanel>
				);

				expect(
					screen.getByRole('button', {name: 'unsubscribe'})
				).toBeDisabled();

				expect(
					screen.queryByRole('button', {name: 'subscribe'})
				).not.toBeInTheDocument();

				await userEvent.click(
					screen.getByRole('button', {name: 'help'})
				);

				expect(
					await screen.findByText(
						'This folder is subscribed through the {0} folder. Manage the subscription from there.'
					)
				).toBeInTheDocument();
			}
			finally {
				global.Liferay.Language.get = originalGet;
			}
		});

		it('keeps the new subscription state of each asset in the view modal', async () => {
			const getAsset = (id: number) => ({
				...CONTENT_OBJECT_ENTRY,
				actions: {
					get: {href: `/get/${id}`, method: 'GET'},
					subscribe: {href: `/subscribe/${id}`, method: 'POST'},
				},
				embedded: {...CONTENT_OBJECT_ENTRY.embedded, id},
			});

			const firstAsset = getAsset(1);
			const secondAsset = getAsset(2);

			const renderAsset = (asset: object) => (
				<SidePanel containerRef={{current: null}}>
					<AssetTypeInfoPanelContent
						additionalProps={testAdditionalProps}
						items={[asset] as any}
					/>
				</SidePanel>
			);

			ObjectEntryService.getObjectEntry = jest.fn().mockResolvedValue({
				data: {
					actions: {
						unsubscribe: {href: '/unsubscribe', method: 'POST'},
					},
				},
			});

			const {rerender} = render(renderAsset(firstAsset));

			for (const [index, asset] of [firstAsset, secondAsset].entries()) {
				rerender(renderAsset(asset));

				await userEvent.click(
					screen.getByRole('button', {name: 'subscribe'})
				);

				const [{refreshData}] = (executeAsyncItemAction as jest.Mock)
					.mock.calls[index];

				await act(() => refreshData());
			}

			rerender(renderAsset(firstAsset));

			expect(
				screen.getByRole('button', {name: 'unsubscribe'})
			).toBeInTheDocument();
		});

		it('disables the button until the subscription finishes', async () => {
			renderContent({
				get: {href: '/get', method: 'GET'},
				subscribe: {href: '/subscribe', method: 'POST'},
			});

			const button = screen.getByRole('button', {name: 'subscribe'});

			await userEvent.click(button);

			expect(button).toBeDisabled();

			const [{refreshData}] = (executeAsyncItemAction as jest.Mock).mock
				.calls[0];

			await act(() => refreshData());

			expect(button).toBeEnabled();
		});

		it('renders no subscription button when the feature flag is disabled', () => {
			delete Liferay.FeatureFlags['LPD-103654'];

			renderContent({subscribe: {href: '/subscribe', method: 'POST'}});

			expect(
				screen.queryByRole('button', {name: 'subscribe'})
			).not.toBeInTheDocument();
		});
	});

	describe('user time zone', () => {
		const originalGetTimeZone = global.Liferay.ThemeDisplay.getTimeZone;

		beforeEach(() => {
			global.Liferay.ThemeDisplay.getTimeZone = jest
				.fn()
				.mockReturnValue('America/Los_Angeles');
		});

		afterEach(() => {
			global.Liferay.ThemeDisplay.getTimeZone = originalGetTimeZone;
		});

		it('shows the metadata dates in the user time zone', () => {
			render(
				<SidePanel containerRef={{current: null}}>
					<AssetTypeInfoPanelContent
						additionalProps={testAdditionalProps}
						items={
							[
								{
									...CONTENT_OBJECT_ENTRY,
									embedded: {
										...CONTENT_OBJECT_ENTRY.embedded,
										expirationDate: '2026-03-01T02:30:00Z',
										reviewDate: '2026-03-02T01:15:00Z',
									},
								},
							] as any
						}
					/>
				</SidePanel>
			);

			expect(
				screen.getByText('02/28/2026, 06:30 PM')
			).toBeInTheDocument();
			expect(
				screen.getByText('03/01/2026, 05:15 PM')
			).toBeInTheDocument();
		});
	});
});
