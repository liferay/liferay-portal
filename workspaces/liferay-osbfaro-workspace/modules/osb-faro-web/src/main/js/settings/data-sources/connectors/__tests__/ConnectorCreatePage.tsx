jest.mock('../mutations', () => ({
	createDataSource: jest.fn(() => Promise.resolve({id: '42'})),
}));

jest.mock('../queries', () => ({
	fetchConnector: jest.fn(),
}));

import ConnectorCreatePage from '../ConnectorCreatePage';
import React from 'react';
import URLConstants from 'shared/util/url-constants';
import {AuthSchemeType, GetConnectorDetailResponse} from '../utils/types';
import {createDataSource} from '../mutations';
import {fetchConnector} from '../queries';
import {fireEvent, render, screen, waitFor} from 'test/render';
import {mockPageConfig, WorkspacePage} from 'test/mock-page-context';

const credentialsInput = (key: string, label: string, secret = false) => ({
	hasValue: false,
	key,
	label,
	required: true,
	secret,
});

const ORACLE: GetConnectorDetailResponse = {
	authSchemes: [
		{
			inputs: [
				credentialsInput('HostURL', 'Host URL'),
				credentialsInput('Password', 'Password', true),
			],
			key: 'BASIC',
			label: 'Basic',
			type: AuthSchemeType.Credentials,
		},
	],
	entities: [],
	fieldSelectionEnabled: false,
	name: 'Oracle Sales Cloud',
	providerType: 'ORACLE_SALES_CLOUD',
};

const DYNAMICS: GetConnectorDetailResponse = {
	authSchemes: [
		{
			inputs: [credentialsInput('TenantURL', 'Tenant URL')],
			key: 'SERVICE_PRINCIPAL',
			label: 'Service principal',
			type: AuthSchemeType.OAuthClientCredentials,
		},
		{
			inputs: [credentialsInput('OrganizationURL', 'Organization URL')],
			key: 'OAUTH',
			label: 'OAuth',
			type: AuthSchemeType.OAuthAuthorizationCode,
		},
	],
	entities: [],
	fieldSelectionEnabled: true,
	name: 'Dynamics 365',
	providerType: 'DYNAMICS_365',
};

const renderCreatePage = async (connector: GetConnectorDetailResponse) => {
	(fetchConnector as jest.Mock).mockResolvedValue(connector);

	render(
		<ConnectorCreatePage
			groupId="23"
			providerType={connector.providerType}
		/>,
		{wrapper: WorkspacePage}
	);

	expect(
		await screen.findByRole('button', {name: /^connect$/i})
	).toBeInTheDocument();
};

const fillInOracle = () => {
	fireEvent.change(screen.getByLabelText(/Host URL/), {
		target: {value: 'https://example-pod.fa.us2.oraclecloud.com'},
	});
	fireEvent.change(screen.getByLabelText(/Password/), {
		target: {value: 'secret'},
	});
};

describe('ConnectorCreatePage', () => {
	afterEach(() => jest.clearAllMocks());

	it('asks for the fields of the sign-in method and hides secrets', async () => {
		await renderCreatePage(ORACLE);

		expect(screen.getByLabelText(/Host URL/)).toHaveAttribute(
			'type',
			'text'
		);
		expect(screen.getByLabelText(/Password/)).toHaveAttribute(
			'type',
			'password'
		);
	});

	it('offers no method choice when the connector has only one', async () => {
		await renderCreatePage(ORACLE);

		expect(screen.queryByRole('combobox')).not.toBeInTheDocument();
	});

	it("starts on OAuth and shows the other method's fields when switched", async () => {
		await renderCreatePage(DYNAMICS);

		expect(screen.getByRole('combobox')).toHaveTextContent('OAuth');
		expect(screen.getByLabelText(/Organization URL/)).toBeInTheDocument();

		fireEvent.click(screen.getByRole('combobox'));
		fireEvent.click(
			await screen.findByRole('option', {name: 'Service principal'})
		);

		expect(await screen.findByLabelText(/Tenant URL/)).toBeInTheDocument();
		expect(
			screen.queryByLabelText(/Organization URL/)
		).not.toBeInTheDocument();
	});

	it('asks for the required fields instead of connecting', async () => {
		await renderCreatePage(ORACLE);

		fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

		expect(
			await screen.findByText(
				/please fill the required fields before continuing\./i
			)
		).toBeInTheDocument();
		expect(createDataSource).not.toHaveBeenCalled();
	});

	it('links back and cancel to the data sources list', async () => {
		await renderCreatePage(ORACLE);

		const {dataSourcesURL} = mockPageConfig();

		expect(screen.getByRole('link', {name: /back/i})).toHaveAttribute(
			'href',
			dataSourcesURL
		);
		expect(screen.getByRole('link', {name: /cancel/i})).toHaveAttribute(
			'href',
			dataSourcesURL
		);
	});

	it('links to the data sources documentation', async () => {
		await renderCreatePage(ORACLE);

		expect(
			screen.getByRole('link', {name: /learn more about data sources\./i})
		).toHaveAttribute('href', URLConstants.DataSourceConnection);
	});

	it('confirms when the connection is established', async () => {
		await renderCreatePage(ORACLE);

		fillInOracle();

		fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

		await waitFor(() =>
			expect(Liferay.Util.openToast).toHaveBeenCalledWith(
				expect.objectContaining({
					message: expect.stringMatching(
						/^connection established successfully\.$/i
					),
					type: 'success',
				})
			)
		);
	});

	it('keeps the form and explains when connecting fails', async () => {
		(createDataSource as jest.Mock).mockRejectedValueOnce(
			new Error('Internal Server Error')
		);

		await renderCreatePage(ORACLE);

		fillInOracle();

		fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

		expect(
			await screen.findByText(
				/there was an error processing your request\./i
			)
		).toBeInTheDocument();
		expect(screen.getByLabelText(/Host URL/)).toHaveValue(
			'https://example-pod.fa.us2.oraclecloud.com'
		);
		expect(Liferay.Util.openToast).not.toHaveBeenCalled();
	});

	describe('requests to the backend', () => {
		it('sends nothing while required fields are empty', async () => {
			await renderCreatePage(ORACLE);

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			expect(
				await screen.findByText(/the host url field is required\./i)
			).toBeInTheDocument();
			expect(createDataSource).not.toHaveBeenCalled();
		});

		it('sends the chosen method and what the user entered', async () => {
			await renderCreatePage(ORACLE);

			fillInOracle();

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			await waitFor(() =>
				expect(createDataSource).toHaveBeenCalledWith({
					authScheme: 'BASIC',
					groupId: '23',
					inputs: {
						HostURL: 'https://example-pod.fa.us2.oraclecloud.com',
						Password: 'secret',
					},
					name: 'Oracle Sales Cloud',
					providerType: 'ORACLE_SALES_CLOUD',
				})
			);
		});
	});
});
