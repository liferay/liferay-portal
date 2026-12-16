jest.mock('../mutations', () => ({
	createDataSource: jest.fn(() => Promise.resolve({id: '42'})),
}));

jest.mock('../queries', () => ({
	fetchConnector: jest.fn(),
}));

import ConnectorCreatePage from '../ConnectorCreatePage';
import React from 'react';
import URLConstants from 'shared/util/url-constants';
import {createDataSource} from '../mutations';
import {DYNAMICS, ORACLE} from '../__fixtures__/connectors';
import {fetchConnector, GetConnectorDetailResponse} from '../queries';
import {fireEvent, render, screen, waitFor} from 'test/render';
import {mockPageConfig, WorkspacePage} from 'test/mock-page-context';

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

	describe('while the user fills in the form', () => {
		it('the user sees the fields to fill in, with their password hidden', async () => {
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

		it('the user is not asked to choose when there is only one sign-in method', async () => {
			await renderCreatePage(ORACLE);

			expect(screen.queryByRole('combobox')).not.toBeInTheDocument();
		});

		it('the user can switch sign-in method and sees its fields', async () => {
			await renderCreatePage(DYNAMICS);

			expect(screen.getByRole('combobox')).toHaveTextContent('OAuth');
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
			await renderCreatePage(DYNAMICS);

			expect(screen.getByRole('combobox')).toHaveAccessibleDescription(
				/^select how to authenticate with this connector\.$/i
			);
		});

		it('the user cannot save before they are connected', async () => {
			await renderCreatePage(ORACLE);

			fillInOracle();

			expect(
				screen.getByRole('button', {name: /^save$/i})
			).toBeDisabled();
		});

		it('the user can go back to the data sources list', async () => {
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

		it('the user can open the data sources documentation', async () => {
			await renderCreatePage(ORACLE);

			expect(
				screen.getByRole('link', {
					name: /learn more about data sources\./i,
				})
			).toHaveAttribute('href', URLConstants.DataSourceConnection);
		});
	});

	describe('when the user connects', () => {
		it('the user is told to fill in the required fields', async () => {
			await renderCreatePage(ORACLE);

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			expect(
				await screen.findByText(
					/please fill the required fields before continuing\./i
				)
			).toBeInTheDocument();
			expect(createDataSource).not.toHaveBeenCalled();
		});

		it('the user is told the connection was established', async () => {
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

		it('the user is told when connecting fails and keeps what they entered', async () => {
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

		it('the user still sees the error while they try again', async () => {
			(createDataSource as jest.Mock)
				.mockRejectedValueOnce(new Error('Internal Server Error'))
				.mockReturnValueOnce(new Promise(() => {}));

			await renderCreatePage(ORACLE);

			fillInOracle();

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
			await renderCreatePage(ORACLE);

			fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

			expect(
				await screen.findByText(/the host url field is required\./i)
			).toBeInTheDocument();
			expect(createDataSource).not.toHaveBeenCalled();
		});

		it('the user connects with the sign-in details they entered', async () => {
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
