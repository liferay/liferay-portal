import * as API from 'shared/api';
import Campaigns from '../index';
import mockStore from 'test/mock-store';
import React from 'react';
import {ChannelContext} from 'shared/context/channel';
import {cleanup, render, waitFor} from '@testing-library/react';
import {mockChannelContext} from 'test/mock-channel-context';
import {Provider} from 'react-redux';
import {useDataSources} from 'shared/context/dataSources';
import {WorkspacePage} from 'test/mock-page-context';
import {mockCurrentUser} from 'test/mock-page-context';
import {UserRoleNames} from 'shared/util/constants';

jest.mock('shared/context/dataSources', () => ({
	useDataSources: jest.fn(),
}));

let lastAccountDropdownProps: any;
let lastDropdownRangeKeyProps: any;

jest.mock('../../components/CampaignsDataSet', () => ({
	__esModule: true,
	default: () => <div data-testid="campaigns-data-set" />,
}));

jest.mock('../../components/OverviewSection', () => ({
	__esModule: true,
	default: () => <div data-testid="overview-section" />,
}));

// The real picker pages accounts through the API. Its own suite covers it.

jest.mock('shared/components/AccountDropdown', () => ({
	__esModule: true,
	default: (props: any) => {
		lastAccountDropdownProps = props;

		return <div data-testid="account-dropdown" />;
	},
}));

// The real dropdown queries its presets through Apollo, which these tests do
// not provide. Its own suite covers it.

jest.mock('shared/components/dropdown-range-key/DropdownRangeKey', () => ({
	DropdownRangeKey: (props: any) => {
		lastDropdownRangeKeyProps = props;

		return <div data-testid="dropdown-range-key" />;
	},
}));

const fetchCampaignMetrics = API.campaigns.fetchCampaignMetrics as jest.Mock;
const mockedUseDataSources = useDataSources as jest.Mock;

const navigate = Liferay.Util.navigate as jest.Mock;

const {location} = window;

// The page reads its query from the page context and writes it back through
// window.location, so both carry the same query string.

const renderCampaigns = (query = '') => {
	Object.defineProperty(window, 'location', {
		configurable: true,
		value: {
			href: `http://localhost/campaigns${query}`,
			origin: 'http://localhost',
		},
	});

	return render(
		<Provider store={mockStore()}>
			<ChannelContext.Provider value={mockChannelContext() as any}>
				<WorkspacePage
					channelId="123"
					friendlyURL="/campaigns"
					params={Object.fromEntries(new URLSearchParams(query))}
				>
					<Campaigns />
				</WorkspacePage>
			</ChannelContext.Provider>
		</Provider>
	);
};

afterAll(() => {
	Object.defineProperty(window, 'location', {
		configurable: true,
		value: location,
	});
});

describe('Campaigns', () => {
	beforeEach(() => {
		jest.clearAllMocks();

		lastAccountDropdownProps = undefined;
		lastDropdownRangeKeyProps = undefined;

		mockCurrentUser();
		mockedUseDataSources.mockReturnValue({empty: false, loading: false});
	});

	afterEach(cleanup);

	it('should render the page title', () => {
		const {getByRole} = renderCampaigns();

		expect(
			getByRole('heading', {name: /^campaigns$/i})
		).toBeInTheDocument();
	});

	it('should render the channel breadcrumb', () => {
		const {container} = renderCampaigns();

		expect(container.querySelector('.breadcrumb')).toBeTruthy();
	});

	it('should render the overview section above the table', () => {
		const {getByTestId} = renderCampaigns();

		const overview = getByTestId('overview-section');
		const table = getByTestId('campaigns-data-set');

		expect(overview).toBeTruthy();
		expect(
			overview.compareDocumentPosition(table) &
				Node.DOCUMENT_POSITION_FOLLOWING
		).toBeTruthy();
	});

	it('should render the campaigns table', () => {
		const {getByTestId} = renderCampaigns();

		expect(getByTestId('campaigns-data-set')).toBeInTheDocument();
	});

	it('should no longer pin the list to all time', () => {
		const {queryByText} = renderCampaigns();

		expect(queryByText(/^all time$/i)).toBeNull();
	});

	it('should render the range selector in the sub header', () => {
		const {container} = renderCampaigns();

		expect(
			container.querySelector(
				'.sub-header-root [data-testid="dropdown-range-key"]'
			)
		).toBeTruthy();
	});

	it('should default to the last 30 days', async () => {
		renderCampaigns();

		expect(lastDropdownRangeKeyProps.rangeSelectors.rangeKey).toBe('30');

		await waitFor(() =>
			expect(fetchCampaignMetrics).toHaveBeenCalledWith(
				expect.objectContaining({rangeQueryValues: {rangeKey: '30'}})
			)
		);
	});

	it('should read the range from the URL', async () => {
		renderCampaigns('?rangeKey=7');

		expect(lastDropdownRangeKeyProps.rangeSelectors.rangeKey).toBe('7');

		await waitFor(() =>
			expect(fetchCampaignMetrics).toHaveBeenCalledWith(
				expect.objectContaining({rangeQueryValues: {rangeKey: '7'}})
			)
		);
	});

	it('should ask for the metrics of a custom range by its bounds alone', async () => {
		renderCampaigns(
			'?rangeEnd=2026-10-20&rangeKey=CUSTOM&rangeStart=2026-10-01'
		);

		await waitFor(() =>
			expect(fetchCampaignMetrics).toHaveBeenCalledWith(
				expect.objectContaining({
					rangeQueryValues: {
						rangeEnd: '2026-10-20',
						rangeStart: '2026-10-01',
					},
				})
			)
		);
	});

	it('should write the selected range to the URL', () => {
		renderCampaigns();

		lastDropdownRangeKeyProps.onRangeSelectorChange({
			rangeEnd: '',
			rangeKey: '90',
			rangeStart: '',
		});

		expect(navigate).toHaveBeenCalledWith('/campaigns?rangeKey=90');
	});

	describe('account filter', () => {
		it('should render the account picker in the sub header', () => {
			const {container} = renderCampaigns();

			expect(
				container.querySelector(
					'.sub-header-root [data-testid="account-dropdown"]'
				)
			).toBeTruthy();
		});

		it('should start with no account selected', () => {
			renderCampaigns();

			expect(lastAccountDropdownProps.initialAccountId).toBeUndefined();
			expect(lastAccountDropdownProps.initialAccountName).toBeUndefined();
		});

		it('should read the account from the URL', async () => {
			renderCampaigns('?accountId=9&accountName=Acme');

			expect(lastAccountDropdownProps.initialAccountId).toBe('9');
			expect(lastAccountDropdownProps.initialAccountName).toBe('Acme');

			await waitFor(() =>
				expect(fetchCampaignMetrics).toHaveBeenCalledWith(
					expect.objectContaining({accountId: '9'})
				)
			);
		});

		it('should ask for the metrics of every account when none is selected', async () => {
			renderCampaigns();

			await waitFor(() =>
				expect(fetchCampaignMetrics).toHaveBeenCalled()
			);

			expect(fetchCampaignMetrics).toHaveBeenCalledWith(
				expect.not.objectContaining({accountId: expect.anything()})
			);
		});

		it('should write the account picked to the URL', () => {
			renderCampaigns();

			lastAccountDropdownProps.onFilterChange({id: '9', name: 'Acme'});

			expect(navigate).toHaveBeenCalledWith(
				'/campaigns?accountId=9&accountName=Acme'
			);
		});

		it('should take the account off the URL once it is cleared', () => {
			renderCampaigns('?accountId=9&accountName=Acme');

			lastAccountDropdownProps.onFilterChange(null);

			expect(navigate).toHaveBeenCalledWith('/campaigns');
		});

		it('should keep the account when the range changes', () => {
			renderCampaigns('?accountId=9&accountName=Acme');

			lastDropdownRangeKeyProps.onRangeSelectorChange({
				rangeEnd: '',
				rangeKey: '90',
				rangeStart: '',
			});

			expect(navigate).toHaveBeenCalledWith(
				'/campaigns?accountId=9&accountName=Acme&rangeKey=90'
			);
		});
	});

	describe('when no data source is connected', () => {
		beforeEach(() => {
			mockedUseDataSources.mockReturnValue({empty: true, loading: false});
		});

		it('should explain that no campaign data is available', () => {
			const {getByText} = renderCampaigns();

			expect(
				getByText(/no campaign data available/i)
			).toBeInTheDocument();
		});

		it('should replace the overview, the table and the range selector', () => {
			const {queryByTestId} = renderCampaigns();

			expect(queryByTestId('overview-section')).toBeNull();
			expect(queryByTestId('campaigns-data-set')).toBeNull();
			expect(queryByTestId('dropdown-range-key')).toBeNull();
		});

		it('should ask an admin to connect a data source', () => {
			const {getByText} = renderCampaigns();

			expect(
				getByText(/connect a data source containing campaign data/i)
			).toBeInTheDocument();
			expect(getByText(/connect data source/i)).toBeInTheDocument();
		});

		it('should point a member at an administrator instead', () => {
			mockCurrentUser({roleName: UserRoleNames.Member});

			const {getByText, queryByText} = renderCampaigns();

			expect(
				getByText(/contact an administrator to connect a data source/i)
			).toBeInTheDocument();
			expect(queryByText(/^connect data source$/i)).toBeNull();
		});

		it('should link out to the data source documentation', () => {
			const {getByText} = renderCampaigns();

			expect(
				getByText(/learn more about data sources/i)
			).toBeInTheDocument();
		});
	});

	describe('while the data sources are loading', () => {
		it('should render neither the empty state nor the table', () => {
			mockedUseDataSources.mockReturnValue({empty: false, loading: true});

			const {queryByTestId, queryByText} = renderCampaigns();

			expect(queryByText(/no campaign data available/i)).toBeNull();
			expect(queryByTestId('campaigns-data-set')).toBeNull();
		});
	});
});
