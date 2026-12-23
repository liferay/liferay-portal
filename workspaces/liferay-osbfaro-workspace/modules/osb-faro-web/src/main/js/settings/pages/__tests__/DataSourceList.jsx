jest.mock('settings/data-sources/connectors/queries/fetchConnectors', () => ({
	fetchConnectors: jest.fn(() => Promise.resolve([])),
}));

jest.mock('shared/api/connector', () => ({
	...jest.requireActual('shared/api/connector'),
	fetchEnabledProviderTypes: jest.fn(() => Promise.resolve([])),
}));

import * as API from 'shared/api';
import * as data from 'test/data';
import DataSourceList, {
	AddDataSourceNav,
	ConfiguredEntitiesRenderer,
	DataSourceName,
	disableRow,
	StatusRenderer
} from '../DataSourceList';
import mockStore, {mockStoreData} from 'test/mock-store';
import React from 'react';
import {DataSourceStates, DataSourceTypes} from 'shared/util/constants';
import {fetchConnectors} from 'settings/data-sources/connectors/queries/fetchConnectors';
import {fetchEnabledProviderTypes} from 'shared/api/connector';
import {fireEvent, render, screen} from '@testing-library/react';
import {Provider} from 'react-redux';
import {TimeZone} from 'shared/util/records';
import {WorkspacePage} from 'test/mock-page-context';

describe('DataSourceList exports', () => {
	describe('disableRow', () => {
		it('returns true when the data source is being deleted', () => {
			expect(
				disableRow({state: DataSourceStates.InProgressDeleting})
			).toBe(true);
		});

		it('returns false for any other state', () => {
			expect(disableRow({state: DataSourceStates.Ready})).toBe(false);
			expect(disableRow({state: DataSourceStates.CredentialsValid})).toBe(
				false
			);
			expect(disableRow({state: DataSourceStates.Disconnected})).toBe(
				false
			);
		});
	});

	describe('AddDataSourceNav', () => {
		it('renders a button that navigates directly when only one data source option is available', () => {
			const onClick = jest.fn();

			const {container, getByText} = render(
				<AddDataSourceNav items={[{label: 'Liferay DXP', onClick}]} />
			);

			expect(getByText(/^add data source$/i)).toBeInTheDocument();

			fireEvent.click(container.querySelector('button'));

			expect(onClick).toHaveBeenCalledTimes(1);
		});

		it('renders a dropdown that does not navigate directly when more than one data source option is available', () => {
			const firstOnClick = jest.fn();
			const secondOnClick = jest.fn();

			const {container, getByText} = render(
				<AddDataSourceNav
					items={[
						{label: 'Liferay DXP', onClick: firstOnClick},
						{label: 'Salesforce', onClick: secondOnClick}
					]}
				/>
			);

			expect(getByText(/^add data source$/i)).toBeInTheDocument();

			fireEvent.click(container.querySelector('button'));

			expect(firstOnClick).not.toHaveBeenCalled();
			expect(secondOnClick).not.toHaveBeenCalled();
		});
	});

	describe('StatusRenderer', () => {
		it('renders Not Configured when the data source has no state', () => {
			const {getByText} = render(<StatusRenderer data={{state: null}} />);

			expect(getByText(/Not Configured/)).toBeInTheDocument();
		});

		describe('3rd-party connector framework', () => {
			it.each([
				['Demandbase', DataSourceTypes.Demandbase],
				['Hubspot', DataSourceTypes.Hubspot]
			])(
				'renders Active for a %s connector with status ACTIVE',
				(_, providerType) => {
					const {getByText} = render(
						<StatusRenderer
							data={{
								providerType,
								state: DataSourceStates.CredentialsValid,
								status: 'ACTIVE'
							}}
						/>
					);

					expect(getByText(/Active/)).toBeInTheDocument();
				}
			);

			it.each([
				['Demandbase', DataSourceTypes.Demandbase],
				['Hubspot', DataSourceTypes.Hubspot]
			])(
				'renders Inactive for a %s connector with status INACTIVE',
				(_, providerType) => {
					const {getByText} = render(
						<StatusRenderer
							data={{
								providerType,
								state: DataSourceStates.CredentialsValid,
								status: 'INACTIVE'
							}}
						/>
					);

					expect(getByText(/Inactive/)).toBeInTheDocument();
				}
			);

			it.each([
				['Demandbase', DataSourceTypes.Demandbase],
				['Hubspot', DataSourceTypes.Hubspot]
			])(
				'renders Disconnected for a manually disconnected %s connector (state=DISCONNECTED takes precedence over status=INACTIVE)',
				(_, providerType) => {
					const {getByText, queryByText} = render(
						<StatusRenderer
							data={{
								providerType,
								state: DataSourceStates.Disconnected,
								status: 'INACTIVE'
							}}
						/>
					);

					expect(getByText(/Disconnected/)).toBeInTheDocument();
					expect(queryByText(/^Inactive$/)).toBeNull();
				}
			);
		});

		describe('legacy data sources', () => {
			it('falls back to the legacy display object for Liferay DXP data sources', () => {
				const {getByText} = render(
					<StatusRenderer
						data={{
							providerType: DataSourceTypes.Liferay,
							state: DataSourceStates.Disconnected
						}}
					/>
				);

				expect(getByText(/Disconnected/)).toBeInTheDocument();
			});

			it('falls back to the legacy display object for Salesforce data sources', () => {
				const {getByText} = render(
					<StatusRenderer
						data={{
							providerType: DataSourceTypes.Salesforce,
							state: DataSourceStates.CredentialsInvalid
						}}
					/>
				);

				expect(getByText(/Invalid Credentials/)).toBeInTheDocument();
			});

			it('falls back to the legacy display object when the providerType is unknown', () => {
				const {getByText} = render(
					<StatusRenderer
						data={{
							providerType: 'NOT_A_REGISTERED_CONNECTOR',
							state: DataSourceStates.Ready
						}}
					/>
				);

				expect(getByText(/Active/)).toBeInTheDocument();
			});
		});
	});

	describe('ConfiguredEntitiesRenderer', () => {
		it('renders the number of configured entities', () => {
			const {container} = render(
				<ConfiguredEntitiesRenderer
					data={{
						contactsSelected: true,
						providerType: DataSourceTypes.Liferay,
						sitesSelected: true,
						state: DataSourceStates.Ready
					}}
				/>
			);

			expect(container.textContent).toBe('2');
		});

		it('renders an empty cell when there is no count', () => {
			const {container} = render(
				<ConfiguredEntitiesRenderer
					data={{
						providerType: DataSourceTypes.Csv,
						state: DataSourceStates.Ready
					}}
				/>
			);

			expect(container.textContent).toBe('');
		});
	});

	describe('DataSourceName', () => {
		it('renders a link to the data source when not being deleted', () => {
			const {container, getByText} = render(
				<DataSourceName
					data={{
						id: 'ds-1',
						name: 'My Data Source',
						state: DataSourceStates.Ready
					}}
					hrefFormatter={({id}) => `/ds/${id}`}
				/>
			);

			const link = container.querySelector('a');

			expect(link).not.toBeNull();
			expect(link.getAttribute('href')).toBe('/ds/ds-1');
			expect(getByText('My Data Source')).toBeInTheDocument();
		});

		it('renders the name as plain text (no link) while the data source is being deleted', () => {
			const {container, getByText} = render(
				<DataSourceName
					data={{
						id: 'ds-1',
						name: 'Deleting Data Source',
						state: DataSourceStates.InProgressDeleting
					}}
					hrefFormatter={() => '/should-not-be-used'}
				/>
			);

			expect(container.querySelector('a')).toBeNull();
			expect(getByText('Deleting Data Source')).toBeInTheDocument();
		});
	});
});

const List = () => (
	<Provider store={mockStore(mockStoreData)}>
		<WorkspacePage friendlyURL="/data-sources" ldpEnabled>
			<DataSourceList />
		</WorkspacePage>
	</Provider>
);

describe('DataSourceList', () => {
	it('renders the renamed columns and the Type of a CSV data source', async () => {
		API.dataSource.search.mockImplementation(({states = []}) =>
			Promise.resolve(
				states.length
					? {items: [], total: 0}
					: {items: [data.mockCSVDataSource(1)], total: 1}
			)
		);

		render(
			<Provider store={mockStore()}>
				<WorkspacePage friendlyURL='/data-sources'>
					<DataSourceList />
				</WorkspacePage>
			</Provider>
		);

		const headers = await screen.findAllByRole('columnheader');

		[
			/^name$/i,
			/^source$/i,
			/^type$/i,
			/^connection status$/i,
			/^configured entities$/i,
			/^date added$/i
		].forEach((header, index) => {
			expect(headers[index]).toHaveTextContent(header);
		});

		expect(screen.getByText(/^\.csv$/i)).toBeInTheDocument();
		expect(screen.getByText(/^csv$/i)).toBeInTheDocument();
	});

	it('uses Liferay Portal in the Source column and Liferay DXP in the Add Data Source menu', async () => {
		API.dataSource.search.mockImplementation(({states = []}) =>
			Promise.resolve(
				states.length
					? {items: [], total: 0}
					: {items: [data.mockLiferayDataSource(1)], total: 1}
			)
		);

		render(
			<Provider store={mockStore()}>
				<WorkspacePage friendlyURL='/data-sources' ldpEnabled>
					<DataSourceList />
				</WorkspacePage>
			</Provider>
		);

		expect(await screen.findByText(/^liferay portal$/i)).toBeInTheDocument();

		fireEvent.click(screen.getByText(/^add data source$/i));

		expect(screen.getByText(/^liferay dxp$/i)).toBeInTheDocument();
		expect(screen.getAllByText(/^liferay portal$/i)).toHaveLength(1);
	});

	it('renders the date added in the workspace time zone', async () => {
		API.dataSource.search.mockImplementation(({states = []}) =>
			Promise.resolve(
				states.length
					? {items: [], total: 0}
					: {
							items: [
								data.mockCSVDataSource(1, {
									createDate: Date.UTC(2026, 5, 10, 1, 30)
								})
							],
							total: 1
						}
			)
		);

		render(
			<Provider
				store={mockStore(
					mockStoreData.setIn(
						['projects', '23', 'data', 'timeZone'],
						new TimeZone({timeZoneId: 'America/Recife'})
					)
				)}
			>
				<WorkspacePage friendlyURL='/data-sources'>
					<DataSourceList />
				</WorkspacePage>
			</Provider>
		);

		expect(await screen.findByText('Jun 9, 2026')).toBeInTheDocument();
	});

	it('lists backend connectors by name, except those with their own form', async () => {
		API.dataSource.search.mockResolvedValue({
			items: [data.mockCSVDataSource(1)],
			total: 1,
		});

		fetchConnectors.mockResolvedValue([
			{
				authSchemes: [],
				fieldSelectionEnabled: true,
				name: 'Salesforce',
				providerType: DataSourceTypes.Salesforce,
			},
			{
				authSchemes: [],
				fieldSelectionEnabled: true,
				name: 'Zoho CRM',
				providerType: 'ZOHO_CRM',
			},
		]);

		render(
			<Provider store={mockStore(mockStoreData)}>
				<WorkspacePage friendlyURL="/data-sources" ldpEnabled>
					<DataSourceList />
				</WorkspacePage>
			</Provider>
		);

		fireEvent.click(
			await screen.findByRole('button', {name: /add data source/i})
		);

		expect(
			await screen.findByRole('menuitem', {name: 'Zoho CRM'})
		).toBeInTheDocument();
		expect(
			screen.getAllByRole('menuitem', {name: /^salesforce$/i})
		).toHaveLength(1);
	});

	describe('Imported Accounts in the Add Data Source menu', () => {
		beforeEach(() => {
			API.dataSource.search.mockResolvedValue({
				items: [data.mockCSVDataSource(1)],
				total: 1,
			});

			fetchConnectors.mockResolvedValue([]);
		});

		afterEach(() => {
			fetchEnabledProviderTypes.mockReset();
			fetchEnabledProviderTypes.mockResolvedValue([]);
		});

		const openMenu = async () => {
			render(<List />);

			fireEvent.click(
				await screen.findByRole('button', {name: /add data source/i})
			);

			await screen.findByRole('menuitem', {name: /^salesforce$/i});
		};

		it('offers it when the workspace can create its provider type', async () => {
			fetchEnabledProviderTypes.mockResolvedValue([
				DataSourceTypes.ImportedAccounts,
			]);

			await openMenu();

			expect(
				await screen.findByRole('menuitem', {name: /^imported accounts$/i})
			).toBeInTheDocument();
			expect(fetchEnabledProviderTypes).toHaveBeenCalledWith(
				expect.objectContaining({groupId: '23'})
			);
		});

		it.each([
			[
				'the workspace cannot create its provider type',
				() => Promise.resolve([DataSourceTypes.Salesforce]),
			],
			[
				'the provider types cannot be fetched',
				() => Promise.reject(new Error('Request failed')),
			],
		])(
			'offers only the default data sources when %s',
			async (_, fetchProviderTypes) => {
				fetchEnabledProviderTypes.mockImplementation(fetchProviderTypes);

				await openMenu();

				expect(
					screen
						.getAllByRole('menuitem')
						.map(({textContent}) => textContent)
						.sort()
				).toEqual([
					'Demandbase',
					'HubSpot',
					'Liferay DXP',
					'Marketo Campaign',
					'Marketo Event Stream',
					'Salesforce',
				]);
			}
		);
	});

	it('lists Marketo from the backend connectors, so new connections use the connector flow', async () => {
		API.dataSource.search.mockResolvedValue({
			items: [data.mockCSVDataSource(1)],
			total: 1,
		});

		fetchConnectors.mockResolvedValue([
			{
				authSchemes: [],
				fieldSelectionEnabled: true,
				name: 'Marketo',
				providerType: DataSourceTypes.MarketoCampaign,
			},
		]);

		render(
			<Provider store={mockStore(mockStoreData)}>
				<WorkspacePage friendlyURL="/data-sources" ldpEnabled>
					<DataSourceList />
				</WorkspacePage>
			</Provider>
		);

		fireEvent.click(
			await screen.findByRole('button', {name: /add data source/i})
		);

		expect(
			await screen.findByRole('menuitem', {name: 'Marketo'})
		).toBeInTheDocument();
		expect(
			screen.queryByRole('menuitem', {name: 'Marketo Campaign'})
		).not.toBeInTheDocument();
	});
});
