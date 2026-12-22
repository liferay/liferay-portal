jest.mock('../queries/fetchConnector', () => ({
	fetchConnector: jest.fn(),
}));

jest.mock('../queries/fetchDataSource', () => ({
	fetchDataSource: jest.fn(),
}));

jest.mock('../queries/fetchDataSourceEntities', () => ({
	fetchDataSourceEntities: jest.fn(),
}));

jest.mock('../queries/fetchDataSourceFieldCatalog', () => ({
	fetchDataSourceFieldCatalog: jest.fn(),
}));

jest.mock('../queries/fetchDataSourceInputs', () => ({
	fetchDataSourceInputs: jest.fn(),
}));

jest.mock('../mutations/updateDataSourceEntities', () => ({
	updateDataSourceEntities: jest.fn(),
}));

jest.mock('../mutations/updateDataSourceFieldSelection', () => ({
	updateDataSourceFieldSelection: jest.fn(),
}));

import ConnectorEditPage from '../ConnectorEditPage';
import React from 'react';
import {DATA_SOURCE_ENTITIES, FIELD_CATALOG} from '../__fixtures__/syncedData';
import {
	DYNAMICS,
	DYNAMICS_DATA_SOURCE,
	DYNAMICS_DATA_SOURCE_INPUTS,
} from '../__fixtures__/connectors';
import {fetchConnector} from '../queries/fetchConnector';
import {fetchDataSourceEntities} from '../queries/fetchDataSourceEntities';
import {fetchDataSourceFieldCatalog} from '../queries/fetchDataSourceFieldCatalog';
import {fetchDataSourceInputs} from '../queries/fetchDataSourceInputs';
import {fireEvent, render, screen, waitFor, within} from 'test/render';
import {mockCurrentUser, WorkspacePage} from 'test/mock-page-context';
import {updateDataSourceEntities} from '../mutations/updateDataSourceEntities';
import {updateDataSourceFieldSelection} from '../mutations/updateDataSourceFieldSelection';
import {UserRoleNames} from 'shared/util/constants';

const withEnabledEntities = (enabledEntityTypes: string[]) =>
	DATA_SOURCE_ENTITIES.map((dataSourceEntity) => ({
		...dataSourceEntity,
		enabled: enabledEntityTypes.includes(dataSourceEntity.entityType),
	}));

const openModal = async () => {
	const editButton = await screen.findByRole('button', {
		name: /^edit synced data$/i,
	});

	await waitFor(() => expect(editButton).toBeEnabled());

	fireEvent.click(editButton);

	const modal = within(await screen.findByRole('dialog'));

	await modal.findByRole('textbox', {name: /search/i});

	return modal;
};

describe('ConnectorEditPage synced data', () => {
	beforeEach(() => {
		(fetchConnector as jest.Mock).mockResolvedValue({
			...DYNAMICS,
			entities: [
				{entityType: 'ACCOUNT', label: 'Accounts'},
				{entityType: 'CONTACT', label: 'Contacts'},
			],
		});
		(fetchDataSourceEntities as jest.Mock).mockResolvedValue(
			withEnabledEntities(['ACCOUNT'])
		);
		(fetchDataSourceFieldCatalog as jest.Mock).mockResolvedValue(
			FIELD_CATALOG
		);
		(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
			DYNAMICS_DATA_SOURCE_INPUTS
		);
		(updateDataSourceEntities as jest.Mock).mockResolvedValue(undefined);
		(updateDataSourceFieldSelection as jest.Mock).mockResolvedValue(
			undefined
		);
	});

	afterEach(() => {
		jest.clearAllMocks();
		mockCurrentUser();
	});

	it('the user starts from the data they already sync', async () => {
		render(
			<ConnectorEditPage
				dataSource={DYNAMICS_DATA_SOURCE}
				groupId="23"
			/>,
			{wrapper: WorkspacePage}
		);

		const modal = await openModal();

		expect(modal.getByText('3 Items Selected')).toBeInTheDocument();
		expect(
			modal.getByRole('checkbox', {name: 'Accounts'})
		).toBePartiallyChecked();
		expect(
			modal.getByRole('checkbox', {name: 'Contacts'})
		).not.toBeChecked();
	});

	it('the user swaps the data they sync', async () => {
		render(
			<ConnectorEditPage
				dataSource={DYNAMICS_DATA_SOURCE}
				groupId="23"
			/>,
			{wrapper: WorkspacePage}
		);

		const modal = await openModal();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Accounts'}));
		fireEvent.click(modal.getByRole('checkbox', {name: 'Contacts'}));

		(fetchDataSourceEntities as jest.Mock).mockResolvedValue(
			withEnabledEntities(['CONTACT'])
		);

		fireEvent.click(modal.getByRole('button', {name: /^select$/i}));

		await waitFor(() =>
			expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
		);
		expect(updateDataSourceEntities).toHaveBeenCalledWith({
			entities: [
				{enabled: true, entityType: 'CONTACT'},
				{enabled: false, entityType: 'ACCOUNT'},
			],
			groupId: '23',
			id: DYNAMICS_DATA_SOURCE.id,
		});
		expect(updateDataSourceFieldSelection).toHaveBeenCalledWith({
			fieldSelection: {CONTACT: ['Email', 'FirstName', 'LastName']},
			groupId: '23',
			id: DYNAMICS_DATA_SOURCE.id,
		});

		await screen.findByText('Contacts');

		const entities = screen
			.getAllByRole('listitem')
			.map(({textContent}) => textContent);

		expect(entities).toContain('AccountsNot Synced');
		expect(entities).toContain('ContactsSyncing');
	});

	it('the user saves only the entities of a connector without field selection', async () => {
		(fetchConnector as jest.Mock).mockResolvedValue({
			...DYNAMICS,
			entities: [
				{entityType: 'ACCOUNT', label: 'Accounts'},
				{entityType: 'CONTACT', label: 'Contacts'},
			],
			fieldSelectionEnabled: false,
		});

		render(
			<ConnectorEditPage
				dataSource={DYNAMICS_DATA_SOURCE}
				groupId="23"
			/>,
			{wrapper: WorkspacePage}
		);

		const modal = await openModal();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Contacts'}));
		fireEvent.click(modal.getByRole('button', {name: /^select$/i}));

		await waitFor(() =>
			expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
		);
		expect(updateDataSourceEntities).toHaveBeenCalledWith({
			entities: [
				{enabled: true, entityType: 'ACCOUNT'},
				{enabled: true, entityType: 'CONTACT'},
			],
			groupId: '23',
			id: DYNAMICS_DATA_SOURCE.id,
		});
		expect(updateDataSourceFieldSelection).not.toHaveBeenCalled();
	});

	it('the user keeps their changes when saving fails', async () => {
		(updateDataSourceFieldSelection as jest.Mock).mockRejectedValue(
			new Error('Internal Server Error')
		);

		render(
			<ConnectorEditPage
				dataSource={DYNAMICS_DATA_SOURCE}
				groupId="23"
			/>,
			{wrapper: WorkspacePage}
		);

		const modal = await openModal();

		fireEvent.click(modal.getByRole('checkbox', {name: 'Contacts'}));
		fireEvent.click(modal.getByRole('button', {name: /^select$/i}));

		expect(
			await modal.findByText(
				/there was an error processing your request\./i
			)
		).toBeInTheDocument();
		expect(
			modal.getByRole('checkbox', {name: 'Contacts'})
		).toBePartiallyChecked();
	});

	it('a member who is not an admin cannot change the data they sync', async () => {
		mockCurrentUser({roleName: UserRoleNames.Member});

		render(
			<ConnectorEditPage
				dataSource={DYNAMICS_DATA_SOURCE}
				groupId="23"
			/>,
			{wrapper: WorkspacePage}
		);

		expect(await screen.findByText('Accounts')).toBeInTheDocument();
		expect(
			screen.queryByRole('button', {name: /^edit synced data$/i})
		).not.toBeInTheDocument();
	});
});
