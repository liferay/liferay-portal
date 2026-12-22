jest.mock('../queries/fetchConnector', () => ({
	fetchConnector: jest.fn(),
}));

jest.mock('../queries/fetchConnectorInputOptions', () => ({
	fetchConnectorInputOptions: jest.fn(),
}));

jest.mock('../queries/fetchDataSource', () => ({
	fetchDataSource: jest.fn(),
}));

jest.mock('../queries/fetchDataSourceEntities', () => ({
	fetchDataSourceEntities: jest.fn(() => Promise.resolve([])),
}));

jest.mock('../queries/fetchDataSourceFieldCatalog', () => ({
	fetchDataSourceFieldCatalog: jest.fn(() => Promise.resolve({})),
}));

jest.mock('../queries/fetchDataSourceInputs', () => ({
	fetchDataSourceInputs: jest.fn(),
}));

jest.mock('../mutations/reconnectDataSource', () => ({
	reconnectDataSource: jest.fn(() => Promise.resolve()),
}));

jest.mock('../mutations/testDataSourceConnection', () => ({
	testDataSourceConnection: jest.fn(() => Promise.resolve({success: true})),
}));

jest.mock('../mutations/updateDataSource', () => ({
	updateDataSource: jest.fn(() => Promise.resolve()),
}));

jest.mock('shared/api/data-source', () => ({
	disconnect: jest.fn(() => Promise.resolve()),
}));

import * as API from 'shared/api';
import ConnectorEditPage from '../ConnectorEditPage';
import React from 'react';
import {
	DYNAMICS,
	DYNAMICS_DATA_SOURCE,
	DYNAMICS_DATA_SOURCE_ENTITIES,
	DYNAMICS_DATA_SOURCE_INPUTS,
	EXPIRED_ORACLE_DATA_SOURCE,
	G2,
	G2_DATA_SOURCE,
	G2_DATA_SOURCE_INPUTS,
	G2_PRODUCT_IDS_OPTIONS,
	ORACLE,
	ORACLE_DATA_SOURCE,
	ORACLE_DATA_SOURCE_INPUTS,
} from '../__fixtures__/connectors';
import {fetchConnector} from '../queries/fetchConnector';
import {fetchConnectorInputOptions} from '../queries/fetchConnectorInputOptions';
import {fetchDataSource} from '../queries/fetchDataSource';
import {fetchDataSourceEntities} from '../queries/fetchDataSourceEntities';
import {fetchDataSourceInputs} from '../queries/fetchDataSourceInputs';
import {reconnectDataSource} from '../mutations/reconnectDataSource';
import {testDataSourceConnection} from '../mutations/testDataSourceConnection';
import {updateDataSource} from '../mutations/updateDataSource';
import {DataSource} from 'shared/util/records';
import {UserRoleNames} from 'shared/util/constants';
import {disconnect} from 'shared/api/data-source';
import {fireEvent, render, screen, waitFor, within} from 'test/render';
import {mockCurrentUser, WorkspacePage} from 'test/mock-page-context';

const disconnectDataSource = async () => {
	(fetchDataSource as jest.Mock).mockResolvedValueOnce({
		...DYNAMICS_DATA_SOURCE.toJS(),
		state: 'DISCONNECTED',
		status: 'INACTIVE',
	});

	fireEvent.click(await screen.findByRole('button', {name: /^disconnect$/i}));
	fireEvent.click(
		await within(await screen.findByRole('dialog')).findByRole('button', {
			name: /^disconnect$/i,
		})
	);

	expect(
		await screen.findByText(/data is no longer being received/i)
	).toBeInTheDocument();
	await waitFor(() =>
		expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
	);
};

describe('ConnectorEditPage', () => {
	afterEach(() => {
		jest.clearAllMocks();
		mockCurrentUser();
	});

	it('the user still sees the page when the connection fails to load', async () => {
		(fetchConnector as jest.Mock).mockRejectedValueOnce(
			new Error('Internal Server Error')
		);
		(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
			ORACLE_DATA_SOURCE_INPUTS
		);

		render(
			<ConnectorEditPage dataSource={ORACLE_DATA_SOURCE} groupId="23" />,
			{wrapper: WorkspacePage}
		);

		expect(
			await screen.findByText(
				/there was an error processing your request\./i
			)
		).toBeInTheDocument();
		expect(
			screen.getByRole('button', {name: /^edit$/i})
		).toBeInTheDocument();
	});

	describe('while the data source is connected', () => {
		it('the user sees their saved connection but not their password', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage
					dataSource={ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			expect(await screen.findByLabelText(/Host URL/)).toHaveValue(
				'https://example-pod.fa.us2.oraclecloud.com'
			);
			expect(screen.getByLabelText(/Password/)).toHaveValue('');
		});

		it('the user sees which data is syncing', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(DYNAMICS);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				DYNAMICS_DATA_SOURCE_INPUTS
			);
			(fetchDataSourceEntities as jest.Mock).mockResolvedValueOnce(
				DYNAMICS_DATA_SOURCE_ENTITIES
			);

			render(
				<ConnectorEditPage
					dataSource={DYNAMICS_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			await screen.findByText('Accounts');

			const entities = screen
				.getAllByRole('listitem')
				.map(({textContent}) => textContent);

			expect(entities).toContain('AccountsSyncing');
			expect(entities).toContain('OpportunitiesNot Synced');
		});

		it('the user cannot change the connection', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage
					dataSource={ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			expect(await screen.findByLabelText(/Host URL/)).toBeDisabled();
			expect(screen.getByLabelText(/Password/)).toBeDisabled();
			expect(
				screen.queryByRole('button', {name: /^(connect|save)$/i})
			).not.toBeInTheDocument();
		});

		it('the user cannot switch sign-in method', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(DYNAMICS);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				DYNAMICS_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage
					dataSource={DYNAMICS_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			const picker = await screen.findByRole('combobox');

			expect(picker).toHaveTextContent('Service principal');
			expect(picker).toBeDisabled();
		});

		it('the user sees the labels of their saved options', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(G2);
			(fetchConnectorInputOptions as jest.Mock).mockResolvedValue(
				G2_PRODUCT_IDS_OPTIONS
			);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				G2_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage dataSource={G2_DATA_SOURCE} groupId="23" />,
				{wrapper: WorkspacePage}
			);

			expect(
				await screen.findByText('Analytics Cloud')
			).toBeInTheDocument();
			expect(screen.getByText('Liferay DXP')).toBeInTheDocument();
		});

		it('the user cannot change the picked options', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(G2);
			(fetchConnectorInputOptions as jest.Mock).mockResolvedValue(
				G2_PRODUCT_IDS_OPTIONS
			);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				G2_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage dataSource={G2_DATA_SOURCE} groupId="23" />,
				{wrapper: WorkspacePage}
			);

			await screen.findByText('Analytics Cloud');

			expect(screen.getByLabelText(/^Product IDs/)).toBeDisabled();
		});

		it('the user is not offered data to sync when the source has none', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(G2);
			(fetchConnectorInputOptions as jest.Mock).mockResolvedValue(
				G2_PRODUCT_IDS_OPTIONS
			);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				G2_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage dataSource={G2_DATA_SOURCE} groupId="23" />,
				{wrapper: WorkspacePage}
			);

			await screen.findByText('Analytics Cloud');

			expect(screen.queryByText('Synced Data')).not.toBeInTheDocument();
		});
	});

	describe('after the sign-in expires', () => {
		it('a member who is not an admin cannot connect again', async () => {
			mockCurrentUser({roleName: UserRoleNames.Member});
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage
					dataSource={EXPIRED_ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			expect(await screen.findByLabelText(/Password/)).toBeDisabled();
			expect(
				screen.queryByRole('button', {name: /^connect$/i})
			).not.toBeInTheDocument();
		});

		it('the user is told their credentials are invalid', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage
					dataSource={EXPIRED_ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			expect(
				await screen.findByText(
					/the credentials are invalid or have expired/i
				)
			).toBeInTheDocument();
		});

		it('the user can pick a different sign-in method', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(DYNAMICS);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				DYNAMICS_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage
					dataSource={
						new DataSource({
							...DYNAMICS_DATA_SOURCE.toJS(),
							state: 'CREDENTIALS_INVALID',
						})
					}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			expect(await screen.findByRole('combobox')).toHaveTextContent(
				'Service principal'
			);
		});

		it('the user connects again', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);
			(fetchDataSource as jest.Mock).mockResolvedValueOnce(
				ORACLE_DATA_SOURCE.toJS()
			);

			render(
				<ConnectorEditPage
					dataSource={EXPIRED_ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			fireEvent.change(await screen.findByLabelText(/Password/), {
				target: {value: 'new-secret'},
			});
			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			await waitFor(() =>
				expect(screen.getByLabelText(/Password/)).toBeDisabled()
			);
			expect(Liferay.Util.openToast).toHaveBeenCalledWith(
				expect.objectContaining({type: 'success'})
			);
		});

		it('the user is told when the page could not be refreshed', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);
			(fetchDataSource as jest.Mock).mockRejectedValueOnce(
				new Error('Internal Server Error')
			);

			render(
				<ConnectorEditPage
					dataSource={EXPIRED_ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			fireEvent.click(
				await screen.findByRole('button', {name: /^connect$/i})
			);

			expect(
				await screen.findByText(
					/there was an error processing your request\./i
				)
			).toBeInTheDocument();
		});

		it('the user sees that the connection is being checked', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);
			(testDataSourceConnection as jest.Mock).mockReturnValueOnce(
				new Promise(() => {})
			);

			render(
				<ConnectorEditPage
					dataSource={EXPIRED_ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			fireEvent.click(
				await screen.findByRole('button', {name: /^connect$/i})
			);

			expect(
				await screen.findByRole('button', {name: /^connecting$/i})
			).toBeDisabled();
		});

		it('the user is told why the connection failed', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);
			(testDataSourceConnection as jest.Mock).mockResolvedValueOnce({
				connectionErrorCategory: 'TOOL_UNREACHABLE',
				success: false,
			});

			render(
				<ConnectorEditPage
					dataSource={EXPIRED_ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			fireEvent.click(
				await screen.findByRole('button', {name: /^connect$/i})
			);

			expect(
				await screen.findByText(/the tool could not be reached/i)
			).toBeInTheDocument();
			expect(Liferay.Util.openToast).not.toHaveBeenCalled();
		});

		it('the user is told when the connection could not be tested', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);
			(testDataSourceConnection as jest.Mock).mockRejectedValueOnce(
				new Error('Internal Server Error')
			);

			render(
				<ConnectorEditPage
					dataSource={EXPIRED_ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			fireEvent.click(
				await screen.findByRole('button', {name: /^connect$/i})
			);

			expect(
				await screen.findByText(
					/the connection could not be established/i
				)
			).toBeInTheDocument();
			expect(Liferay.Util.openToast).not.toHaveBeenCalled();
		});

		it('the user is told when they could not connect', async () => {
			(reconnectDataSource as jest.Mock).mockRejectedValueOnce(
				new Error('Internal Server Error')
			);

			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage
					dataSource={EXPIRED_ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			fireEvent.click(
				await screen.findByRole('button', {name: /^connect$/i})
			);

			expect(
				await screen.findByText(
					/there was an error processing your request\./i
				)
			).toBeInTheDocument();
			expect(Liferay.Util.openToast).not.toHaveBeenCalled();
		});
	});

	describe('after the user disconnects', () => {
		it('the user can pick a different sign-in method', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(DYNAMICS);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				DYNAMICS_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage
					dataSource={DYNAMICS_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			await disconnectDataSource();

			expect(screen.getByRole('combobox')).toHaveTextContent(
				'Service principal'
			);
		});

		it('the user sees that no data is syncing', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(DYNAMICS);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				DYNAMICS_DATA_SOURCE_INPUTS
			);
			(fetchDataSourceEntities as jest.Mock).mockResolvedValueOnce(
				DYNAMICS_DATA_SOURCE_ENTITIES
			);

			render(
				<ConnectorEditPage
					dataSource={DYNAMICS_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			expect(await screen.findByText(/^syncing$/i)).toBeInTheDocument();

			await disconnectDataSource();

			expect(screen.queryByText(/^syncing$/i)).not.toBeInTheDocument();
		});

		it('the user is told data is no longer being received', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(DYNAMICS);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				DYNAMICS_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage
					dataSource={DYNAMICS_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			await disconnectDataSource();

			expect(
				screen.getByText(/data is no longer being received/i)
			).toBeInTheDocument();
		});

		it('the user cannot disconnect again', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(DYNAMICS);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				DYNAMICS_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage
					dataSource={DYNAMICS_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			await disconnectDataSource();

			expect(
				screen.queryByRole('button', {
					name: /^disconnect$/i,
				})
			).not.toBeInTheDocument();
		});
	});

	describe("what the user's actions send to the backend", () => {
		it('the user keeps their saved password by leaving it blank', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);

			(fetchDataSource as jest.Mock).mockResolvedValueOnce(
				ORACLE_DATA_SOURCE.toJS()
			);

			render(
				<ConnectorEditPage
					dataSource={EXPIRED_ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			expect(
				await screen.findByText(
					/leave it blank to keep the stored value/i
				)
			).toBeInTheDocument();

			fireEvent.click(
				await screen.findByRole('button', {name: /^connect$/i})
			);

			await waitFor(() =>
				expect(reconnectDataSource).toHaveBeenCalledWith({
					groupId: '23',
					id: '42',
					inputs: {},
				})
			);
		});

		it('the user changes their password and nothing else', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);

			(fetchDataSource as jest.Mock).mockResolvedValueOnce(
				ORACLE_DATA_SOURCE.toJS()
			);

			render(
				<ConnectorEditPage
					dataSource={EXPIRED_ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			fireEvent.change(await screen.findByLabelText(/Password/), {
				target: {value: 'new-secret'},
			});

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			await waitFor(() =>
				expect(reconnectDataSource).toHaveBeenCalledWith({
					groupId: '23',
					id: '42',
					inputs: {Password: 'new-secret'},
				})
			);
		});

		it('the user lists the options with their saved sign-in details', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(G2);
			(fetchConnectorInputOptions as jest.Mock).mockResolvedValue(
				G2_PRODUCT_IDS_OPTIONS
			);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				G2_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage dataSource={G2_DATA_SOURCE} groupId="23" />,
				{wrapper: WorkspacePage}
			);

			await waitFor(() =>
				expect(fetchConnectorInputOptions).toHaveBeenLastCalledWith({
					dataSourceId: '42',
					groupId: '23',
					inputKey: 'ProductIds',
					inputs: {APIToken: ''},
					providerType: 'G2',
				})
			);
		});

		it('the user changes the picked options and nothing else', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(G2);
			(fetchConnectorInputOptions as jest.Mock).mockResolvedValue(
				G2_PRODUCT_IDS_OPTIONS
			);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				G2_DATA_SOURCE_INPUTS
			);

			(fetchDataSource as jest.Mock).mockResolvedValueOnce(
				G2_DATA_SOURCE.toJS()
			);

			render(
				<ConnectorEditPage
					dataSource={
						new DataSource({
							...G2_DATA_SOURCE.toJS(),
							state: 'CREDENTIALS_INVALID',
						})
					}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			fireEvent.click(await screen.findByLabelText('Remove Liferay DXP'));

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			await waitFor(() =>
				expect(reconnectDataSource).toHaveBeenCalledWith({
					groupId: '23',
					id: '42',
					inputs: {ProductIds: 'f24491ad'},
				})
			);
		});

		it('the user switches to a different sign-in method', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(DYNAMICS);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				DYNAMICS_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage
					dataSource={DYNAMICS_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			await disconnectDataSource();

			fireEvent.click(screen.getByRole('combobox'));
			fireEvent.click(await screen.findByRole('option', {name: 'OAuth'}));
			fireEvent.change(await screen.findByLabelText(/Organization URL/), {
				target: {value: 'https://org.example.com'},
			});

			(fetchDataSource as jest.Mock).mockResolvedValueOnce(
				DYNAMICS_DATA_SOURCE.toJS()
			);

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			await waitFor(() =>
				expect(reconnectDataSource).toHaveBeenCalledWith({
					authScheme: 'OAUTH',
					groupId: '23',
					id: '42',
					inputs: {OrganizationURL: 'https://org.example.com'},
				})
			);
		});

		it('the user renames the data source without losing unsaved details', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);
			(API.dataSource.search as jest.Mock).mockResolvedValueOnce({
				total: 0,
			});
			(fetchDataSource as jest.Mock).mockResolvedValueOnce({
				...EXPIRED_ORACLE_DATA_SOURCE.toJS(),
				name: 'Oracle APAC',
			});

			render(
				<ConnectorEditPage
					dataSource={EXPIRED_ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			fireEvent.change(await screen.findByLabelText(/Host URL/), {
				target: {value: 'https://new.example.com'},
			});

			fireEvent.click(screen.getByRole('button', {name: /^edit$/i}));
			fireEvent.change(screen.getByDisplayValue('Oracle EMEA'), {
				target: {value: 'Oracle APAC'},
			});
			fireEvent.click(screen.getByRole('button', {name: /^submit$/i}));

			await waitFor(() =>
				expect(updateDataSource).toHaveBeenCalledWith({
					groupId: '23',
					id: '42',
					name: 'Oracle APAC',
				})
			);
			expect(
				await screen.findByRole('button', {name: /^edit$/i})
			).toBeInTheDocument();
			expect(await screen.findAllByText('Oracle APAC')).not.toHaveLength(
				0
			);
			expect(screen.getByLabelText(/Host URL/)).toHaveValue(
				'https://new.example.com'
			);
		});

		it('the user keeps seeing the new name while the page refreshes again', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				ORACLE_DATA_SOURCE_INPUTS
			);
			(API.dataSource.search as jest.Mock).mockResolvedValueOnce({
				total: 0,
			});
			(fetchDataSource as jest.Mock)
				.mockResolvedValueOnce({
					...EXPIRED_ORACLE_DATA_SOURCE.toJS(),
					name: 'Oracle APAC',
				})
				.mockReturnValueOnce(new Promise(() => {}));

			render(
				<ConnectorEditPage
					dataSource={EXPIRED_ORACLE_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			fireEvent.click(
				await screen.findByRole('button', {name: /^edit$/i})
			);
			fireEvent.change(screen.getByDisplayValue('Oracle EMEA'), {
				target: {value: 'Oracle APAC'},
			});
			fireEvent.click(screen.getByRole('button', {name: /^submit$/i}));

			expect(await screen.findAllByText('Oracle APAC')).not.toHaveLength(
				0
			);

			fireEvent.click(
				await screen.findByRole('button', {name: /^connect$/i})
			);

			await waitFor(() =>
				expect(fetchDataSource).toHaveBeenCalledTimes(2)
			);

			expect(screen.queryByText('Oracle EMEA')).not.toBeInTheDocument();
		});

		it('the user disconnects the data source they are editing', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(DYNAMICS);
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				DYNAMICS_DATA_SOURCE_INPUTS
			);

			render(
				<ConnectorEditPage
					dataSource={DYNAMICS_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			await disconnectDataSource();

			expect(disconnect).toHaveBeenCalledWith({groupId: '23', id: '42'});
		});
	});
});
