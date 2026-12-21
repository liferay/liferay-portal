jest.mock('../mutations/createDataSource', () => ({
	createDataSource: jest.fn(() => Promise.resolve({id: '42'})),
}));

jest.mock('../queries/fetchConnector', () => ({
	fetchConnector: jest.fn(),
}));

jest.mock('../queries/fetchConnectorInputOptions', () => ({
	fetchConnectorInputOptions: jest.fn(),
}));

import ConnectorCreatePage from '../ConnectorCreatePage';
import React from 'react';
import URLConstants from 'shared/util/url-constants';
import {createDataSource} from '../mutations/createDataSource';
import {
	DYNAMICS,
	G2,
	G2_PRODUCT_IDS_OPTIONS,
	ORACLE,
} from '../__fixtures__/connectors';
import {fetchConnector} from '../queries/fetchConnector';
import {fetchConnectorInputOptions} from '../queries/fetchConnectorInputOptions';
import {fireEvent, render, screen, waitFor} from 'test/render';
import {mockPageConfig, WorkspacePage} from 'test/mock-page-context';

const fillInG2 = async () => {
	fireEvent.change(await screen.findByLabelText(/^API Token/), {
		target: {value: 'secret'},
	});

	await waitFor(() =>
		expect(screen.getByLabelText(/^Product IDs/)).toBeEnabled()
	);
};

const fillInOracle = async () => {
	fireEvent.change(await screen.findByLabelText(/Host URL/), {
		target: {value: 'https://example-pod.fa.us2.oraclecloud.com'},
	});
	fireEvent.change(screen.getByLabelText(/Password/), {
		target: {value: 'secret'},
	});
};

const pickOption = async (label: string) => {
	fireEvent.focus(screen.getByLabelText(/^Product IDs/));
	fireEvent.click(await screen.findByRole('option', {name: label}));
	fireEvent.keyDown(screen.getByLabelText(/^Product IDs/), {
		key: 'Escape',
	});
};

const typeValue = (value: string) => {
	fireEvent.change(screen.getByLabelText(/^Product IDs/), {
		target: {value},
	});
	fireEvent.keyDown(screen.getByLabelText(/^Product IDs/), {
		key: 'Enter',
	});
};

describe('ConnectorCreatePage', () => {
	afterEach(() => jest.clearAllMocks());

	describe('while the user fills in the form', () => {
		it('the user sees the fields to fill in, with their password hidden', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={ORACLE.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			expect(await screen.findByLabelText(/Host URL/)).toHaveAttribute(
				'type',
				'text'
			);
			expect(screen.getByLabelText(/Password/)).toHaveAttribute(
				'type',
				'password'
			);
		});

		it('the user is not asked to choose when there is only one sign-in method', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={ORACLE.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			expect(
				await screen.findByLabelText(/Host URL/)
			).toBeInTheDocument();
			expect(screen.queryByRole('combobox')).not.toBeInTheDocument();
		});

		it('the user can switch sign-in method and sees its fields', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(DYNAMICS);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={DYNAMICS.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			expect(await screen.findByRole('combobox')).toHaveTextContent(
				'OAuth'
			);
			expect(
				screen.getByLabelText(/Organization URL/)
			).toBeInTheDocument();

			fireEvent.click(screen.getByRole('combobox'));
			fireEvent.click(
				await screen.findByRole('option', {name: 'Service principal'})
			);

			expect(
				await screen.findByLabelText(/Tenant URL/)
			).toBeInTheDocument();
			expect(
				screen.queryByLabelText(/Organization URL/)
			).not.toBeInTheDocument();
		});

		it('the user is told what choosing a sign-in method is for', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(DYNAMICS);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={DYNAMICS.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			expect(
				await screen.findByRole('combobox')
			).toHaveAccessibleDescription(
				/^select how to authenticate with this connector\.$/i
			);
		});

		it('the user cannot save before they are connected', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={ORACLE.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			await fillInOracle();

			expect(
				screen.getByRole('button', {name: /^save$/i})
			).toBeDisabled();
		});

		it('the user can go back to the data sources list', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={ORACLE.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			const {dataSourcesURL} = mockPageConfig();

			expect(
				await screen.findByRole('link', {name: /back/i})
			).toHaveAttribute('href', dataSourcesURL);
			expect(screen.getByRole('link', {name: /cancel/i})).toHaveAttribute(
				'href',
				dataSourcesURL
			);
		});

		it('the user can open the data sources documentation', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={ORACLE.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			expect(
				await screen.findByRole('link', {
					name: /learn more about data sources\./i,
				})
			).toHaveAttribute('href', URLConstants.DataSourceConnection);
		});

		it('the user cannot pick options before filling in the inputs they depend on', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(G2);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={G2.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			expect(await screen.findByLabelText(/^Product IDs/)).toBeDisabled();
			expect(
				screen.getByText(/^fill in api token to see the options\.$/i)
			).toBeInTheDocument();
		});

		it('the user picks several of the listed options', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(G2);
			(fetchConnectorInputOptions as jest.Mock).mockResolvedValue(
				G2_PRODUCT_IDS_OPTIONS
			);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={G2.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			await fillInG2();
			await pickOption('Liferay DXP');
			await pickOption('Analytics Cloud');

			expect(screen.getByText('Liferay DXP')).toBeInTheDocument();
			expect(screen.getByText('Analytics Cloud')).toBeInTheDocument();
		});

		it('the user enters the values when no options are listed', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(G2);
			(fetchConnectorInputOptions as jest.Mock).mockResolvedValue([]);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={G2.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			await fillInG2();

			expect(
				screen.getByText(
					/^no options are available\. enter each value and press enter\.$/i
				)
			).toBeInTheDocument();
		});

		it('the user enters the values when the options fail to load', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(G2);
			(fetchConnectorInputOptions as jest.Mock).mockRejectedValue(
				new Error('Internal Server Error')
			);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={G2.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			await fillInG2();

			expect(
				screen.getByText(/^no options are available\./i)
			).toBeInTheDocument();
		});
	});

	describe('when the user connects', () => {
		it('the user is told to fill in the required fields', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={ORACLE.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			fireEvent.click(
				await screen.findByRole('button', {name: /^connect$/i})
			);

			const alert = await screen.findByText(
				/fill in these required fields before continuing/i
			);

			expect(alert).toHaveTextContent(/host url/i);
			expect(alert).toHaveTextContent(/password/i);
			expect(createDataSource).not.toHaveBeenCalled();
		});

		it('the user is told the connection was established', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={ORACLE.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			await fillInOracle();

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			expect(
				await screen.findByText(
					/connection established successfully\. you can now select the data to sync\./i
				)
			).toBeInTheDocument();
			expect(
				screen.queryByRole('button', {name: /^connect$/i})
			).not.toBeInTheDocument();
		});

		it('the user is told when connecting fails and keeps what they entered', async () => {
			(createDataSource as jest.Mock).mockRejectedValueOnce(
				new Error('Internal Server Error')
			);

			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={ORACLE.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			await fillInOracle();

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			expect(
				await screen.findByText(
					/there was an error processing your request\./i
				)
			).toBeInTheDocument();
			expect(screen.getByLabelText(/Host URL/)).toHaveValue(
				'https://example-pod.fa.us2.oraclecloud.com'
			);
			expect(
				screen.queryByText(/connection established successfully\./i)
			).not.toBeInTheDocument();
		});

		it('the user still sees the error while they try again', async () => {
			(createDataSource as jest.Mock)
				.mockRejectedValueOnce(new Error('Internal Server Error'))
				.mockReturnValueOnce(new Promise(() => {}));

			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={ORACLE.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			await fillInOracle();

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			expect(
				await screen.findByText(
					/there was an error processing your request\./i
				)
			).toBeInTheDocument();

			fireEvent.change(screen.getByLabelText(/Password/), {
				target: {value: 'another secret'},
			});

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			await waitFor(() =>
				expect(createDataSource).toHaveBeenCalledTimes(2)
			);

			expect(
				screen.getByText(
					/there was an error processing your request\./i
				)
			).toBeInTheDocument();
		});
	});

	describe("what the user's actions send to the backend", () => {
		it('the user cannot connect with required fields empty', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={ORACLE.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			fireEvent.click(
				await screen.findByRole('button', {name: /^connect$/i})
			);

			expect(
				await screen.findByText(/the host url field is required\./i)
			).toBeInTheDocument();
			expect(createDataSource).not.toHaveBeenCalled();
		});

		it('the user connects with the sign-in details they entered', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={ORACLE.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			await fillInOracle();

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			await waitFor(() =>
				expect(createDataSource).toHaveBeenCalledWith(
					expect.objectContaining({
						authScheme: 'BASIC',
						groupId: '23',
						inputs: {
							HostURL:
								'https://example-pod.fa.us2.oraclecloud.com',
							Password: 'secret',
						},
						name: 'Oracle Sales Cloud',
						providerType: 'ORACLE_SALES_CLOUD',
					})
				)
			);
		});

		it("the user's new data source is available in all properties", async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(ORACLE);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={ORACLE.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			await fillInOracle();

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			await waitFor(() =>
				expect(createDataSource).toHaveBeenCalledWith(
					expect.objectContaining({
						channelsConfiguration: {enableAllChannels: true},
					})
				)
			);
		});
		it('the user lists the options with the inputs they depend on', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(G2);
			(fetchConnectorInputOptions as jest.Mock).mockResolvedValue(
				G2_PRODUCT_IDS_OPTIONS
			);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={G2.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			await fillInG2();

			expect(fetchConnectorInputOptions).toHaveBeenLastCalledWith({
				dataSourceId: undefined,
				groupId: '23',
				inputKey: 'ProductIds',
				inputs: {APIToken: 'secret'},
				providerType: 'G2',
			});
		});

		it('the user connects with the options they picked', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(G2);
			(fetchConnectorInputOptions as jest.Mock).mockResolvedValue(
				G2_PRODUCT_IDS_OPTIONS
			);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={G2.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			await fillInG2();
			await pickOption('Liferay DXP');
			await pickOption('Analytics Cloud');

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			await waitFor(() =>
				expect(createDataSource).toHaveBeenCalledWith(
					expect.objectContaining({
						inputs: {
							APIToken: 'secret',
							ProductIds: 'a8c2e7f1,f24491ad',
						},
					})
				)
			);
		});

		it('the user connects with the values they entered', async () => {
			(fetchConnector as jest.Mock).mockResolvedValue(G2);
			(fetchConnectorInputOptions as jest.Mock).mockResolvedValue([]);

			render(
				<ConnectorCreatePage
					groupId="23"
					providerType={G2.providerType}
				/>,
				{wrapper: WorkspacePage}
			);

			await fillInG2();

			typeValue('f24491ad');
			typeValue(' a8c2e7f1 ');

			fireEvent.keyDown(screen.getByLabelText(/^Product IDs/), {
				key: 'Escape',
			});

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			await waitFor(() =>
				expect(createDataSource).toHaveBeenCalledWith(
					expect.objectContaining({
						inputs: {
							APIToken: 'secret',
							ProductIds: 'f24491ad,a8c2e7f1',
						},
					})
				)
			);
		});
	});
});
