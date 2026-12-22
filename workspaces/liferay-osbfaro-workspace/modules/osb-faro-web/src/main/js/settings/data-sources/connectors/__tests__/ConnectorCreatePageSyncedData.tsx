jest.mock('../mutations/createDataSource', () => ({
	createDataSource: jest.fn(() => Promise.resolve({id: '42'})),
}));

jest.mock('../queries/fetchConnector', () => ({
	fetchConnector: jest.fn(),
}));

jest.mock('../queries/fetchDataSourceEntities', () => ({
	fetchDataSourceEntities: jest.fn(),
}));

jest.mock('../queries/fetchDataSourceEntityFilterValues', () => ({
	fetchDataSourceEntityFilterValues: jest.fn(),
}));

jest.mock('../queries/fetchDataSourceFieldCatalog', () => ({
	fetchDataSourceFieldCatalog: jest.fn(),
}));

jest.mock('../mutations/updateDataSourceEntities', () => ({
	updateDataSourceEntities: jest.fn(),
}));

jest.mock('../mutations/updateDataSourceFieldSelection', () => ({
	updateDataSourceFieldSelection: jest.fn(),
}));

jest.mock('shared/api/data-source', () => ({
	disconnect: jest.fn(() => Promise.resolve()),
}));

import ConnectorCreatePage from '../ConnectorCreatePage';
import React from 'react';
import {fireEvent, render, screen, waitFor, within} from 'test/render';
import {WorkspacePage} from 'test/mock-page-context';
import {
	DATA_SOURCE_ENTITIES,
	FIELD_CATALOG,
	makeSyncedDataField,
} from '../__fixtures__/syncedData';
import {disconnect} from 'shared/api/data-source';
import {SALESFORCE} from '../__fixtures__/connectors';
import {fetchConnector} from '../queries/fetchConnector';
import {fetchDataSourceEntities} from '../queries/fetchDataSourceEntities';
import {fetchDataSourceEntityFilterValues} from '../queries/fetchDataSourceEntityFilterValues';
import {fetchDataSourceFieldCatalog} from '../queries/fetchDataSourceFieldCatalog';
import {updateDataSourceEntities} from '../mutations/updateDataSourceEntities';
import {updateDataSourceFieldSelection} from '../mutations/updateDataSourceFieldSelection';

const connect = async () => {
	fireEvent.click(await screen.findByRole('button', {name: /^connect$/i}));
};

const openModal = async () => {
	fireEvent.click(await screen.findByRole('button', {name: /^select$/i}));

	const modal = within(await screen.findByRole('dialog'));

	await modal.findByRole('textbox', {name: /search/i});

	return modal;
};

describe('ConnectorCreatePage synced data', () => {
	beforeEach(() => {
		(fetchConnector as jest.Mock).mockResolvedValue(SALESFORCE);
		(fetchDataSourceEntities as jest.Mock).mockResolvedValue(
			DATA_SOURCE_ENTITIES
		);
		(fetchDataSourceFieldCatalog as jest.Mock).mockResolvedValue(
			FIELD_CATALOG
		);
		(updateDataSourceEntities as jest.Mock).mockResolvedValue(undefined);
		(updateDataSourceFieldSelection as jest.Mock).mockResolvedValue(
			undefined
		);
	});

	afterEach(() => jest.clearAllMocks());

	it('the user is not offered data to sync before they connect', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		expect(
			await screen.findByRole('button', {name: /^connect$/i})
		).toBeInTheDocument();
		expect(screen.queryByText('Synced Data')).not.toBeInTheDocument();
	});

	it('the user starts with nothing selected once they connect', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		expect(await screen.findByText('0 Items Selected')).toBeInTheDocument();
		expect(screen.getByRole('button', {name: /^save$/i})).toBeEnabled();
	});

	it('the user is not offered data to sync when the source has none', async () => {
		(fetchConnector as jest.Mock).mockResolvedValue({
			...SALESFORCE,
			entities: [],
		});

		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();
		await screen.findByText('Active');

		fireEvent.click(screen.getByRole('button', {name: /^save$/i}));

		await waitFor(() =>
			expect(Liferay.Util.navigate).toHaveBeenCalledWith(
				expect.any(String)
			)
		);
		expect(screen.queryByText('Synced Data')).not.toBeInTheDocument();
	});

	it('the user sees the data source is active once they connect', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		expect(await screen.findByText('Active')).toBeInTheDocument();
	});

	it('the user returns to the list after disconnecting', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		fireEvent.click(
			await screen.findByRole('button', {name: /^disconnect$/i})
		);
		fireEvent.click(
			await within(await screen.findByRole('dialog')).findByRole(
				'button',
				{name: /^disconnect$/i}
			)
		);

		await waitFor(() =>
			expect(Liferay.Util.navigate).toHaveBeenCalledWith(
				expect.any(String)
			)
		);
		expect(disconnect).toHaveBeenCalledWith({groupId: '23', id: '42'});
	});

	it('the user sees how many attributes they selected while choosing', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		const modal = await openModal();

		expect(modal.getByText('0 Items Selected')).toBeInTheDocument();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Accounts'}));

		expect(modal.getByText('3 Items Selected')).toBeInTheDocument();
	});

	it('the user sees a single selected attribute counted as one item', async () => {
		(fetchDataSourceFieldCatalog as jest.Mock).mockResolvedValue({
			...FIELD_CATALOG,
			ACCOUNT: [makeSyncedDataField({name: 'Id', required: true})],
		});

		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		const modal = await openModal();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Accounts'}));

		expect(modal.getByText('1 Item Selected')).toBeInTheDocument();

		fireEvent.click(modal.getByRole('button', {name: /^select$/i}));

		expect(await screen.findByText('1 Item Selected')).toBeInTheDocument();
	});

	it('the user sees how many attributes they selected', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		const modal = await openModal();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Accounts'}));
		fireEvent.click(modal.getByRole('checkbox', {name: 'Contacts'}));
		fireEvent.click(modal.getByRole('button', {name: /^select$/i}));

		expect(await screen.findByText('6 Items Selected')).toBeInTheDocument();
	});

	it('the user can select an entity by clicking its name', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		const modal = await openModal();

		fireEvent.click(modal.getByText('Accounts'));

		expect(modal.getByRole('checkbox', {name: 'Accounts'})).toBeChecked();
	});

	it('the user can tell when only some attributes of an entity are selected', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		const modal = await openModal();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Accounts'}));

		expect(
			modal.getByRole('checkbox', {name: 'Accounts'})
		).toBePartiallyChecked();

		fireEvent.click(modal.getByRole('button', {name: /^select$/i}));

		await waitFor(() =>
			expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
		);

		const reopenedModal = await openModal();

		expect(
			reopenedModal.getByRole('checkbox', {name: 'Accounts'})
		).toBePartiallyChecked();

		fireEvent.change(
			reopenedModal.getByRole('textbox', {name: /search/i}),
			{target: {value: 'website'}}
		);
		fireEvent.click(
			await reopenedModal.findByRole('checkbox', {name: 'Website'})
		);

		const accounts = reopenedModal.getByRole('checkbox', {
			name: 'Accounts',
		});

		expect(accounts).toBeChecked();
		expect(accounts).not.toBePartiallyChecked();
	});

	it('the user loses their changes when they cancel', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		const modal = await openModal();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Accounts'}));
		fireEvent.click(modal.getByRole('button', {name: /^cancel$/i}));

		await waitFor(() =>
			expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
		);

		expect(screen.getByText('0 Items Selected')).toBeInTheDocument();
	});

	it('the user has to select the required entity first', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		const modal = await openModal();

		expect(
			modal.getByRole('checkbox', {
				name: /campaign members.*requires campaigns/i,
			})
		).toBeDisabled();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Campaigns'}));

		expect(
			modal.getByRole('checkbox', {name: 'Campaign Members'})
		).toBeEnabled();
	});

	it('the user finds an entity by one of its attributes', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		const modal = await openModal();

		fireEvent.change(modal.getByRole('textbox', {name: /search/i}), {
			target: {value: 'phone'},
		});

		expect(
			await modal.findByRole('checkbox', {name: 'Phone'})
		).toBeInTheDocument();
		expect(
			modal.getByRole('checkbox', {name: 'Contacts'})
		).toBeInTheDocument();
		expect(
			modal.queryByRole('checkbox', {name: 'Accounts'})
		).not.toBeInTheDocument();
	});

	it('the user can clear everything they selected', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		const modal = await openModal();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Accounts'}));
		fireEvent.click(modal.getByRole('button', {name: /clear all/i}));

		expect(
			modal.getByRole('checkbox', {name: 'Accounts'})
		).not.toBeChecked();
	});

	it('the user saves the data they selected to sync', async () => {
		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		const modal = await openModal();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Accounts'}));
		fireEvent.click(modal.getByRole('button', {name: /^select$/i}));

		await screen.findByText('3 Items Selected');

		fireEvent.click(screen.getByRole('button', {name: /^save$/i}));

		await waitFor(() =>
			expect(Liferay.Util.navigate).toHaveBeenCalledWith(
				expect.any(String)
			)
		);
		expect(updateDataSourceEntities).toHaveBeenCalledWith({
			entities: [{enabled: true, entityType: 'ACCOUNT'}],
			groupId: '23',
			id: '42',
		});
		expect(updateDataSourceFieldSelection).toHaveBeenCalledWith({
			fieldSelection: {ACCOUNT: ['Id', 'Name', 'Industry']},
			groupId: '23',
			id: '42',
		});
	});

	it('the user saves only the entities of a connector without field selection', async () => {
		(fetchConnector as jest.Mock).mockResolvedValue({
			...SALESFORCE,
			fieldSelectionEnabled: false,
			name: 'Marketo Campaign',
			providerType: 'MARKETO_CAMPAIGN',
		});

		render(
			<ConnectorCreatePage
				groupId="23"
				providerType="MARKETO_CAMPAIGN"
			/>,
			{wrapper: WorkspacePage}
		);

		await connect();

		const modal = await openModal();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Accounts'}));
		fireEvent.click(modal.getByRole('button', {name: /^select$/i}));

		await screen.findByText('3 Items Selected');

		fireEvent.click(screen.getByRole('button', {name: /^save$/i}));

		await waitFor(() =>
			expect(Liferay.Util.navigate).toHaveBeenCalledWith(
				expect.any(String)
			)
		);
		expect(updateDataSourceEntities).toHaveBeenCalledWith({
			entities: [{enabled: true, entityType: 'ACCOUNT'}],
			groupId: '23',
			id: '42',
		});
		expect(updateDataSourceFieldSelection).not.toHaveBeenCalled();
	});

	it('the user saves the activity types they selected to sync', async () => {
		(fetchDataSourceEntities as jest.Mock).mockResolvedValue([
			{
				enabled: false,
				entityType: 'LEAD',
				label: 'Leads',
				requiredEntityTypes: [],
			},
			{
				enabled: false,
				entityType: 'ACTIVITY',
				filterValues: [],
				label: 'Activities',
				requiredEntityTypes: ['LEAD'],
			},
		]);
		(fetchDataSourceEntityFilterValues as jest.Mock).mockResolvedValue([
			{
				description: 'User opened an email',
				label: 'Open Email',
				value: '10',
			},
			{label: 'Click Email', value: '11'},
		]);
		(fetchDataSourceFieldCatalog as jest.Mock).mockResolvedValue({
			ACTIVITY: [makeSyncedDataField({name: 'Id', required: true})],
			LEAD: [makeSyncedDataField({name: 'Email', required: true})],
		});

		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		const modal = await openModal();

		expect(modal.queryByText('Open Email')).not.toBeInTheDocument();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Leads'}));
		fireEvent.click(modal.getByRole('checkbox', {name: 'Activities'}));

		expect(
			await modal.findByText(
				'No types are selected, so no Activities will sync.'
			)
		).toBeInTheDocument();
		expect(fetchDataSourceEntityFilterValues).toHaveBeenCalledWith({
			entityType: 'ACTIVITY',
			groupId: '23',
			id: '42',
		});
		expect(
			await modal.findByText('User opened an email')
		).toBeInTheDocument();

		fireEvent.click(
			await modal.findByRole('checkbox', {name: 'Open Email'})
		);

		expect(
			modal.queryByText(
				'No types are selected, so no Activities will sync.'
			)
		).not.toBeInTheDocument();

		fireEvent.click(modal.getByRole('button', {name: /^select$/i}));

		await waitFor(() =>
			expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
		);

		fireEvent.click(screen.getByRole('button', {name: /^save$/i}));

		await waitFor(() =>
			expect(Liferay.Util.navigate).toHaveBeenCalledWith(
				expect.any(String)
			)
		);
		expect(updateDataSourceEntities).toHaveBeenCalledWith({
			entities: [
				{enabled: true, entityType: 'LEAD'},
				{enabled: true, entityType: 'ACTIVITY', filterValues: ['10']},
			],
			groupId: '23',
			id: '42',
		});
	});

	it('the user stays on the page when saving fails', async () => {
		(updateDataSourceFieldSelection as jest.Mock).mockRejectedValue(
			new Error('Internal Server Error')
		);

		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		const modal = await openModal();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Accounts'}));
		fireEvent.click(modal.getByRole('button', {name: /^select$/i}));

		await screen.findByText('3 Items Selected');

		fireEvent.click(screen.getByRole('button', {name: /^save$/i}));

		expect(
			await screen.findByText(
				/there was an error processing your request\./i
			)
		).toBeInTheDocument();
		expect(Liferay.Util.navigate).not.toHaveBeenCalled();
	});

	it('the user is told when the data to sync cannot be loaded', async () => {
		(fetchDataSourceFieldCatalog as jest.Mock).mockRejectedValue(
			new Error('Internal Server Error')
		);

		render(<ConnectorCreatePage groupId="23" providerType="SALESFORCE" />, {
			wrapper: WorkspacePage,
		});

		await connect();

		expect(
			await screen.findByText(
				/there was an error processing your request\./i
			)
		).toBeInTheDocument();
		expect(
			screen.queryByRole('button', {name: /^select$/i})
		).not.toBeInTheDocument();
	});
});
