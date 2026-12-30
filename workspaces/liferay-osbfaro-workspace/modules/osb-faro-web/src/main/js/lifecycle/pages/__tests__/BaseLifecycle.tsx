import * as API from 'shared/api';
import BaseLifecycle from '../BaseLifecycle';
import React from 'react';
import URLConstants from 'shared/util/url-constants';
import {fireEvent, render, screen, waitFor, within} from 'test/render';
import {IOverviewMetricDefinition} from 'shared/api/overview-metrics';
import {
	IOverviewMetricValue,
	OverviewMetricSource,
} from 'lifecycle/utils/types';
import {mockCurrentUser, WorkspacePage} from 'test/mock-page-context';
import {useDataSources} from 'shared/context/dataSources';
import {useRequest} from 'shared/hooks/useRequest';
import {UserRoleNames} from 'shared/util/constants';
import {setBodyWidth} from 'test/body-width';

jest.mock('shared/hooks/useRequest', () => ({
	useRequest: jest.fn(),
}));

jest.mock('shared/context/dataSources', () => ({
	useDataSources: jest.fn(),
}));

jest.mock('shared/util/breadcrumbs', () => ({
	...jest.requireActual('shared/util/breadcrumbs'),
	getHome: jest.fn(({label}: {label?: string} = {}) => ({
		active: false,
		label: label || 'Home',
	})),
}));

jest.mock('lifecycle/components/FilterPicker', () => {
	const {useLifecycle} = jest.requireActual(
		'lifecycle/context/LifecycleContext'
	);

	const FilterPicker = ({
		entityLabel,
		filterKey,
	}: {
		entityLabel: string;
		filterKey: 'countryFilter' | 'industryFilter';
	}) => {
		const {filters, updateFilters} = useLifecycle();

		return (
			<button
				data-entity-label={entityLabel}
				data-testid={`filter-${filterKey}`}
				data-value={filters[filterKey]}
				onClick={() => updateFilters({[filterKey]: 'picked'})}
				type="button"
			/>
		);
	};

	return {__esModule: true, default: FilterPicker};
});

jest.mock('lifecycle/components/LifecycleChart', () => {
	const {useLifecycle} = jest.requireActual(
		'lifecycle/context/LifecycleContext'
	);

	const LifecycleChart = () => {
		const {filters, selectStage} = useLifecycle();

		return (
			<button
				data-stage={filters.lifecycleStageFilter ?? ''}
				data-testid="lifecycle-chart"
				onClick={() => selectStage('ENGAGED')}
				type="button"
			/>
		);
	};

	return {__esModule: true, default: LifecycleChart};
});

jest.mock('shared/components/accounts-data-set/AccountsDataSet', () => ({
	__esModule: true,
	default: () => <div data-testid="accounts-dataset" />,
}));

jest.mock('shared/components/SegmentDropdown', () => ({
	__esModule: true,
	default: ({
		initialSegmentId,
		initialSegmentName,
	}: {
		initialSegmentId?: string;
		initialSegmentName?: string;
	}) => (
		<div
			data-initial-segment-id={initialSegmentId}
			data-initial-segment-name={initialSegmentName}
			data-testid="segment-dropdown"
		/>
	),
}));

const mockedUseDataSources = useDataSources as jest.Mock;
const mockedUseRequest = useRequest as jest.Mock;

const buildAccountMetrics = (totalCount: number) =>
	['totalCount', 'newCount', 'activeCount'].map((metricType) => ({
		metricType,
		trend: {percentage: 0, trendClassification: 'NEUTRAL'},
		value: metricType === 'totalCount' ? totalCount : 0,
	}));

const mockRefetchMetrics = jest.fn();

const useRequestImpl =
	({
		lifecycle = {id: '1'},
		lifecycleError = false,
		metricsError = false,
		metricsLoading = false,
		overviewMetricValues = null,
		processedDate = 1700000000000,
		totalCount = 1,
	}: {
		lifecycle?: {
			accountLifecycleMetricDefinitions?: IOverviewMetricDefinition[];
			defaultAccountLifecycle?: boolean;
			id: string;
			name?: string;
			processedDate?: number | null;
		} | null;
		lifecycleError?: boolean;
		metricsError?: boolean;
		metricsLoading?: boolean;
		overviewMetricValues?: IOverviewMetricValue[] | null;
		processedDate?: number | null;
		totalCount?: number;
	} = {}) =>
	({
		dataSourceFn,
		skipRequest,
	}: {
		dataSourceFn?: unknown;
		skipRequest?: boolean;
	} = {}) => {
		if (skipRequest) {
			return {data: null, error: false, loading: true};
		}

		if (dataSourceFn === API.accounts.fetchMetrics) {
			return {
				data: metricsError ? null : buildAccountMetrics(totalCount),
				error: metricsError,
				loading: metricsLoading,
				refetch: mockRefetchMetrics,
			};
		}

		if (dataSourceFn === API.lifecycle.fetchOverviewMetricValues) {
			return {data: overviewMetricValues, error: false, loading: false};
		}

		if (dataSourceFn === API.lifecycle.fetchLifecycles) {
			return {
				data: [{externalReferenceCode: 'erc-8', id: '8'}],
				error: false,
				loading: false,
			};
		}

		return {
			data: lifecycle && {
				externalReferenceCode: `erc-${lifecycle.id}`,
				processedDate,
				...lifecycle,
			},
			error: lifecycleError,
			loading: false,
		};
	};

const Page = ({params}: {params: {[name: string]: string}}) => (
	<WorkspacePage channelId="123" groupId="23" params={params}>
		<BaseLifecycle />
	</WorkspacePage>
);

const renderPage = (
	params: {[name: string]: string} = {lifecycleId: 'erc-1'}
) => render(<Page params={params} />);

const originalLocation = window.location;

const navigate = Liferay.Util.navigate as jest.Mock;
const replace = jest.fn();

describe('BaseLifecycle', () => {
	beforeAll(() => {
		Object.defineProperty(window, 'location', {
			configurable: true,
			value: {...originalLocation, replace},
		});
	});

	afterAll(() => {
		Object.defineProperty(window, 'location', {
			configurable: true,
			value: originalLocation,
		});
	});

	beforeEach(() => {
		jest.clearAllMocks();

		(API as any).accounts = {fetchMetrics: jest.fn()};
		(API as any).lifecycle = {
			deleteLifecycle: jest.fn(() => Promise.resolve({})),
			fetchLifecycle: jest.fn(),
			fetchLifecycles: jest.fn(() =>
				Promise.resolve([{defaultAccountLifecycle: true, id: '1'}])
			),
			fetchLifecyclesPage: jest.fn(),
			fetchOverviewMetricValues: jest.fn(),
			setDefaultLifecycle: jest.fn(() => Promise.resolve()),
		};

		setBodyWidth(1440);

		mockCurrentUser();
		mockedUseDataSources.mockReturnValue({empty: false, loading: false});
		mockedUseRequest.mockImplementation(useRequestImpl({totalCount: 5}));
	});

	it('resets the filters and loads the current version when switching lifecycles', () => {
		const {rerender} = renderPage();

		fireEvent.click(screen.getByTestId('filter-industryFilter'));
		fireEvent.click(screen.getByTestId('filter-countryFilter'));
		fireEvent.click(screen.getByTestId('lifecycle-chart'));

		expect(screen.getByTestId('filter-industryFilter')).toHaveAttribute(
			'data-value',
			'picked'
		);
		expect(screen.getByTestId('filter-countryFilter')).toHaveAttribute(
			'data-value',
			'picked'
		);
		expect(screen.getByTestId('lifecycle-chart')).toHaveAttribute(
			'data-stage',
			'ENGAGED'
		);

		mockedUseRequest.mockImplementation(
			useRequestImpl({lifecycle: {id: '2'}, totalCount: 5})
		);

		rerender(<Page params={{lifecycleId: 'erc-2'}} />);

		expect(screen.getByTestId('filter-industryFilter')).toHaveAttribute(
			'data-value',
			''
		);
		expect(screen.getByTestId('filter-countryFilter')).toHaveAttribute(
			'data-value',
			''
		);
		expect(screen.getByTestId('lifecycle-chart')).toHaveAttribute(
			'data-stage',
			''
		);

		const requestVariables = mockedUseRequest.mock.calls.map(
			([{variables}]) => variables
		);

		expect(requestVariables).toContainEqual({
			groupId: '23',
			lifecycleId: 'erc-2',
		});
		expect(requestVariables).toContainEqual(
			expect.objectContaining({
				country: '',
				industry: '',
				lifecycleId: '2',
			})
		);
	});

	it('titles the page with the lifecycle name', () => {
		mockedUseRequest.mockImplementation(
			useRequestImpl({
				lifecycle: {id: '1', name: "Tiago's Lifecycle"},
				totalCount: 5,
			})
		);

		renderPage();

		expect(
			screen.getByRole('heading', {name: "Tiago's Lifecycle"})
		).toBeInTheDocument();
	});

	it('shows no generic title before the lifecycle name is known', () => {
		renderPage();

		expect(
			screen.queryByRole('heading', {name: /^lifecycles$/i})
		).toBeNull();
	});

	it('shows the lifecycle in the breadcrumb after the lifecycles', () => {
		mockedUseRequest.mockImplementation(
			useRequestImpl({
				lifecycle: {id: '1', name: 'Growth Hub'},
				totalCount: 5,
			})
		);

		renderPage();

		expect(
			screen.getByRole('link', {name: /^lifecycles$/i})
		).toHaveAttribute('href', '/lifecycles');
		expect(screen.getAllByText('Growth Hub').length).toBeGreaterThan(1);
	});

	describe('when the lifecycle does not exist', () => {
		beforeEach(() => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({lifecycle: null, lifecycleError: true})
			);
		});

		it('renders the dashboard not found state inside the page', () => {
			renderPage();

			expect(screen.getByText('404')).toBeInTheDocument();
			expect(
				screen.getByText(/dashboard was not found/i)
			).toBeInTheDocument();
			expect(
				screen.getByText(/lifecycle dashboard you are looking for/i)
			).toBeInTheDocument();
			expect(screen.queryByText(/^overview$/i)).toBeNull();
			expect(screen.queryByRole('heading', {level: 1})).toBeNull();
		});

		it('ends the breadcrumb at the lifecycles', () => {
			const {container} = renderPage();

			const breadcrumb = container.querySelector(
				'.breadcrumbs-root'
			) as HTMLElement;

			expect(
				breadcrumb.querySelectorAll('.breadcrumb-item')
			).toHaveLength(2);
			expect(
				breadcrumb.querySelector('.breadcrumb-item.active')
			).toHaveTextContent(/^lifecycles$/i);
		});

		it('links back to the lifecycles', () => {
			renderPage();

			expect(
				screen.getByRole('link', {name: /go to lifecycles/i})
			).toHaveAttribute('href', '/lifecycles');
		});
	});

	it('renders only a loading state, without the header, until the lifecycle arrives', () => {
		const dashboardRequest = useRequestImpl();

		mockedUseRequest.mockImplementation(
			(options: {dataSourceFn?: unknown}) =>
				options.dataSourceFn === API.lifecycle.fetchLifecycle
					? {data: undefined, error: false, loading: true}
					: dashboardRequest(options)
		);

		renderPage();

		expect(screen.queryByRole('heading', {level: 1})).toBeNull();
		expect(
			screen.queryByRole('button', {name: /switch.dashboard/i})
		).toBeNull();
		expect(screen.queryByText(/^overview$/i)).toBeNull();
	});

	it('renders neither an empty state nor content while loading', () => {
		mockedUseDataSources.mockReturnValue({empty: false, loading: true});

		renderPage();

		expect(
			screen.queryByText(/^no data sources are connected$/i)
		).toBeNull();
		expect(screen.queryByText(/^no account data available$/i)).toBeNull();
		expect(screen.queryByText(/^overview$/i)).toBeNull();
	});

	it('renders loading while account metrics are still loading', () => {
		mockedUseRequest.mockImplementation(
			useRequestImpl({metricsLoading: true})
		);

		renderPage();

		expect(screen.queryByText(/^no account data available$/i)).toBeNull();
		expect(screen.queryByText(/^overview$/i)).toBeNull();
	});

	describe('when the account metrics fail to load', () => {
		beforeEach(() => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({
					lifecycle: {id: '1', name: 'Growth Hub'},
					metricsError: true,
				})
			);
		});

		it('shows an error instead of the empty state', () => {
			renderPage();

			expect(
				screen.getByText(/an.unexpected.error.occurred/i)
			).toBeInTheDocument();
			expect(
				screen.queryByText(/^no account data available$/i)
			).toBeNull();
			expect(screen.queryByText('Growth Hub')).toBeNull();
		});

		it('reloads the account metrics', () => {
			renderPage();

			fireEvent.click(screen.getByRole('button', {name: /reload/i}));

			expect(mockRefetchMetrics).toHaveBeenCalled();
		});
	});

	it('does not show the lifecycle header while the metrics load', () => {
		mockedUseRequest.mockImplementation(
			useRequestImpl({
				lifecycle: {id: '1', name: 'Growth Hub'},
				metricsLoading: true,
			})
		);

		renderPage();

		expect(screen.queryByText('Growth Hub')).toBeNull();
		expect(
			screen.queryByRole('button', {name: /switch dashboard/i})
		).toBeNull();
		expect(screen.queryByRole('heading', {level: 1})).toBeNull();
	});

	describe('when no data sources are connected', () => {
		beforeEach(() => {
			mockedUseDataSources.mockReturnValue({empty: true, loading: false});
		});

		it('renders the "No Data Sources Are Connected" empty state', () => {
			renderPage();

			expect(
				screen.getByText(/^no data sources are connected$/i)
			).toBeInTheDocument();
			expect(
				screen.getByText(
					/^connect a data source to sync lifecycle stages\.$/i
				)
			).toBeInTheDocument();
			expect(screen.queryByText(/^overview$/i)).toBeNull();
			expect(screen.queryByTestId('filter-industryFilter')).toBeNull();
		});

		it('renders the connect action for admins', () => {
			renderPage();

			expect(
				screen.getByText(/^connect data source$/i)
			).toBeInTheDocument();
		});

		it('renders the learn-more documentation link', () => {
			renderPage();

			expect(
				screen.getByRole('link', {
					name: /learn more about data sources/i,
				})
			).toHaveAttribute('href', URLConstants.DataSourceConnection);
		});

		it('hides the connect action for non-admins', () => {
			mockCurrentUser({roleName: UserRoleNames.Member});

			renderPage();

			expect(screen.queryByText(/^connect data source$/i)).toBeNull();
			expect(
				screen.getByText(
					/^please contact your workspace administrator to add data sources\.$/i
				)
			).toBeInTheDocument();
		});
	});

	describe('when data sources have no account data', () => {
		beforeEach(() => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({
					lifecycle: {
						defaultAccountLifecycle: true,
						id: '1',
						name: 'Lifecycle Settings Demo',
					},
					totalCount: 0,
				})
			);
		});

		it('renders like the lifecycles page, without the lifecycle', () => {
			renderPage();

			expect(
				screen.getByRole('heading', {name: /^lifecycles$/i})
			).toBeInTheDocument();
			expect(screen.queryByText('Lifecycle Settings Demo')).toBeNull();
			expect(screen.queryByRole('img', {name: /default/i})).toBeNull();
			expect(screen.queryByRole('button', {name: /^menu$/i})).toBeNull();
			expect(
				screen.queryByRole('button', {name: /switch dashboard/i})
			).toBeNull();
			expect(
				screen.queryByRole('link', {name: /new lifecycle/i})
			).toBeNull();
		});

		it('renders the "No Account Data Available" empty state', () => {
			renderPage();

			expect(
				screen.getByText(/^no account data available$/i)
			).toBeInTheDocument();
			expect(
				screen.getByText(
					/^connect a data source containing account data\.$/i
				)
			).toBeInTheDocument();
			expect(screen.queryByText(/^overview$/i)).toBeNull();
			expect(screen.queryByTestId('filter-industryFilter')).toBeNull();
		});

		it('renders the contact-administrator message for non-admins', () => {
			mockCurrentUser({roleName: UserRoleNames.Member});

			renderPage();

			expect(
				screen.getByText(
					/^contact an administrator to connect a data source containing account data\.$/i
				)
			).toBeInTheDocument();
			expect(screen.queryByText(/^connect data source$/i)).toBeNull();
		});
	});

	describe('when the lifecycle is still processing', () => {
		beforeEach(() => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({processedDate: null})
			);
		});

		it('renders the "almost ready" processing state', () => {
			const {container} = renderPage();

			expect(
				screen.getByText(/^your dashboard is almost ready!$/i)
			).toBeInTheDocument();
			expect(
				screen.getByText(/metrics will appear in the dashboard/i)
			).toBeInTheDocument();
			expect(
				container.querySelectorAll('.c-empty-state-image img')
			).toHaveLength(2);
			expect(screen.queryByText(/^overview$/i)).toBeNull();
			expect(screen.queryByTestId('filter-industryFilter')).toBeNull();
		});
	});

	const openActionsMenu = () =>
		fireEvent.click(screen.getByRole('button', {name: /^menu$/i}));

	describe('the New Lifecycle button', () => {
		it('links admins to the lifecycle editor of the channel', () => {
			renderPage();

			const button = screen.getByRole('link', {name: /new lifecycle/i});

			expect(button).toHaveAttribute(
				'href',
				'/edit-lifecycle?backLifecycleId=erc-1'
			);
		});

		it('shows while the lifecycle is processing', () => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({processedDate: null})
			);

			renderPage();

			expect(
				screen.getByRole('link', {name: /new lifecycle/i})
			).toBeInTheDocument();
		});

		it('is hidden for non-admins', () => {
			mockCurrentUser({roleName: UserRoleNames.Member});

			renderPage();

			expect(
				screen.queryByRole('link', {name: /new lifecycle/i})
			).toBeNull();
		});
	});

	describe('the Edit action', () => {
		it('navigates to the edit route when clicked by an admin', () => {
			renderPage();

			openActionsMenu();

			fireEvent.click(screen.getByRole('menuitem', {name: /^edit$/i}));

			expect(navigate).toHaveBeenCalledWith(
				'/edit-lifecycle?lifecycleId=erc-1'
			);
		});

		it('is hidden for non-admins', () => {
			mockCurrentUser({roleName: UserRoleNames.Member});

			renderPage();

			openActionsMenu();

			expect(
				screen.queryByRole('menuitem', {name: /^edit$/i})
			).toBeNull();
		});
	});

	describe('the default lifecycle', () => {
		it('pins the title of the default lifecycle', () => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({
					lifecycle: {defaultAccountLifecycle: true, id: '1'},
				})
			);

			renderPage();

			expect(
				screen.getByRole('img', {name: /default/i})
			).toBeInTheDocument();
		});

		it('shows no sticker beside another lifecycle', () => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({
					lifecycle: {defaultAccountLifecycle: false, id: '1'},
				})
			);

			const {container} = renderPage();

			expect(screen.queryByRole('img', {name: /default/i})).toBeNull();
			expect(
				container.querySelector('.title-section .sticker')
			).toBeNull();
		});

		it('hides Set Default on the default lifecycle', () => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({
					lifecycle: {defaultAccountLifecycle: true, id: '1'},
				})
			);

			renderPage();

			openActionsMenu();

			expect(
				screen.queryByRole('menuitem', {name: /set.default/i})
			).toBeNull();
		});

		it('pins the title once the lifecycle is set as default', async () => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({
					lifecycle: {defaultAccountLifecycle: false, id: '1'},
				})
			);

			renderPage();

			openActionsMenu();

			fireEvent.click(
				screen.getByRole('menuitem', {name: /set.default/i})
			);

			expect(API.lifecycle.setDefaultLifecycle).toHaveBeenCalledWith({
				groupId: '23',
				lifecycleId: '1',
			});

			expect(
				await screen.findByRole('img', {name: /default/i})
			).toBeInTheDocument();
		});
	});

	describe('the Delete action', () => {
		const confirmDelete = async () =>
			fireEvent.click(
				await within(screen.getByRole('dialog')).findByRole('button', {
					name: /^delete$/i,
				})
			);

		it('shows on the default lifecycle', () => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({
					lifecycle: {defaultAccountLifecycle: true, id: '1'},
				})
			);

			renderPage();

			openActionsMenu();

			expect(
				screen.getByRole('menuitem', {name: /^delete$/i})
			).toBeInTheDocument();
		});

		it('comes last in the menu', () => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({
					lifecycle: {defaultAccountLifecycle: false, id: '1'},
				})
			);

			renderPage();

			openActionsMenu();

			const items = screen.getAllByRole('menuitem');

			expect(items[items.length - 1]).toHaveTextContent(/^delete$/i);
		});

		it('opens the default lifecycle after deleting the open one', async () => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({
					lifecycle: {
						defaultAccountLifecycle: false,
						id: '1',
						name: 'Growth Hub',
					},
				})
			);

			renderPage();

			openActionsMenu();

			fireEvent.click(screen.getByRole('menuitem', {name: /^delete$/i}));

			await confirmDelete();

			expect(API.lifecycle.deleteLifecycle).toHaveBeenCalledWith({
				groupId: '23',
				lifecycleId: '1',
			});

			await waitFor(() =>
				expect(replace).toHaveBeenCalledWith('/lifecycles')
			);
		});
	});

	describe('the Show Details action', () => {
		it('opens the details of the open lifecycle in the side panel', () => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({
					lifecycle: {id: '1', name: 'Growth Hub'},
					totalCount: 5,
				})
			);

			renderPage();

			openActionsMenu();

			fireEvent.click(
				screen.getByRole('menuitem', {name: /show.details/i})
			);

			expect(
				screen.getByRole('tab', {name: /^details$/i})
			).toBeInTheDocument();
			expect(screen.queryByRole('button', {name: /^back$/i})).toBeNull();
			expect(
				screen.getByRole('button', {name: /switch dashboard/i})
			).toHaveAttribute('aria-expanded', 'true');
		});
	});

	it('does not offer the View action on the open dashboard', () => {
		renderPage();

		openActionsMenu();

		expect(screen.queryByRole('menuitem', {name: /^view$/i})).toBeNull();
	});

	describe('the Manage Notifications action', () => {
		it('opens the manage notifications modal when clicked', async () => {
			renderPage();

			openActionsMenu();

			fireEvent.click(
				screen.getByRole('menuitem', {name: /^manage notifications$/i})
			);

			expect(
				await screen.findByText(/^manage lifecycle notifications$/i)
			).toBeInTheDocument();
		});

		it('is available for non-admins', () => {
			mockCurrentUser({roleName: UserRoleNames.Member});

			renderPage();

			openActionsMenu();

			expect(
				screen.getByRole('menuitem', {name: /^manage notifications$/i})
			).toBeInTheDocument();
		});
	});

	describe('the Switch Dashboard button', () => {
		const getSwitchButton = () =>
			screen.getByRole('button', {name: /switch dashboard/i});

		it('starts with the panel closed', () => {
			renderPage();

			expect(getSwitchButton()).toHaveAttribute('aria-expanded', 'false');
		});

		it('opens and closes the switch panel', () => {
			renderPage();

			fireEvent.click(getSwitchButton());

			expect(getSwitchButton()).toHaveAttribute('aria-expanded', 'true');
			expect(
				screen
					.getByText(/switch lifecycle dashboard/i)
					.closest('.sidebar')
			).not.toHaveAttribute('inert');

			fireEvent.click(getSwitchButton());

			expect(getSwitchButton()).toHaveAttribute('aria-expanded', 'false');
		});

		it('closes the panel from its close button', () => {
			renderPage();

			fireEvent.click(getSwitchButton());

			const panel = screen
				.getByText(/switch lifecycle dashboard/i)
				.closest('.sidebar') as HTMLElement;

			fireEvent.click(
				within(panel).getByRole('button', {name: /^close$/i})
			);

			expect(getSwitchButton()).toHaveAttribute('aria-expanded', 'false');
		});
	});

	it('lays the dashboard out at full width', () => {
		const {container} = renderPage();

		expect(screen.getByText(/^overview$/i)).toBeInTheDocument();
		expect(container.querySelector('.page-container')).toBeNull();
		expect(container.querySelector('.header-container')).toBeNull();
	});

	it('renders the lifecycle content when account data is available', () => {
		renderPage();

		expect(screen.getByText(/^overview$/i)).toBeInTheDocument();
		expect(screen.getByTestId('lifecycle-chart')).toBeInTheDocument();
		expect(screen.getByTestId('accounts-dataset')).toBeInTheDocument();
		expect(screen.getByTestId('filter-industryFilter')).toHaveAttribute(
			'data-entity-label',
			'Industries'
		);
		expect(screen.getByTestId('filter-countryFilter')).toHaveAttribute(
			'data-entity-label',
			'Countries'
		);
		expect(screen.getByTestId('segment-dropdown')).toBeInTheDocument();
		expect(
			screen.getByText(/^\S+ \d+, \d{4} – \S+ \d+, \d{4}$/)
		).toBeInTheDocument();
		expect(screen.queryByText(/^no account data available$/i)).toBeNull();
	});

	describe('when the panel is open beside the dashboard', () => {
		const mockRefetchList = jest.fn();

		const LIST_LIFECYCLES = [
			{id: '1', name: 'Growth Hub'},
			{id: '2', name: 'Partner Lifecycle'},
			{id: '3', name: 'Retention Lifecycle'},
		];

		beforeEach(() => {
			const dashboardRequest = useRequestImpl({
				lifecycle: {
					defaultAccountLifecycle: false,
					id: '1',
					name: 'Growth Hub',
				},
			});

			mockedUseRequest.mockImplementation(
				(options: {
					dataSourceFn?: unknown;
					variables?: {defaultChangeCount?: number};
				}) => {
					if (
						options.dataSourceFn !==
						API.lifecycle.fetchLifecyclesPage
					) {
						return dashboardRequest(options);
					}

					const defaultLifecycleId = options.variables
						?.defaultChangeCount
						? '1'
						: '2';

					return {
						data: {
							items: LIST_LIFECYCLES.map((lifecycle) => ({
								...lifecycle,
								defaultAccountLifecycle:
									lifecycle.id === defaultLifecycleId,
								externalReferenceCode: `erc-${lifecycle.id}`,
							})),
							lastPage: 1,
							page: 1,
							pageSize: 20,
							totalCount: LIST_LIFECYCLES.length,
						},
						error: false,
						loading: false,
						refetch: mockRefetchList,
					};
				}
			);
		});

		const getRow = (name: string) =>
			within(
				screen
					.getByText(/switch lifecycle dashboard/i)
					.closest('.sidebar') as HTMLElement
			)
				.getByRole('link', {name})
				.closest('li') as HTMLElement;

		it('reloads the list and stays open after deleting another lifecycle', async () => {
			renderPage();

			fireEvent.click(
				screen.getByRole('button', {name: /switch dashboard/i})
			);

			expect(mockRefetchList).not.toHaveBeenCalled();

			fireEvent.click(
				within(getRow('Retention Lifecycle')).getByRole('button', {
					name: /actions for/i,
				})
			);

			fireEvent.click(screen.getByRole('menuitem', {name: /^delete$/i}));

			fireEvent.click(
				await within(screen.getByRole('dialog')).findByRole('button', {
					name: /^delete$/i,
				})
			);

			await waitFor(() =>
				expect(mockRefetchList).toHaveBeenCalledTimes(1)
			);

			expect(API.lifecycle.deleteLifecycle).toHaveBeenCalledWith({
				groupId: '23',
				lifecycleId: '3',
			});
			expect(API.lifecycle.fetchLifecycles).not.toHaveBeenCalled();
			expect(
				screen.getByRole('button', {name: /switch dashboard/i})
			).toHaveAttribute('aria-expanded', 'true');
			expect(navigate).not.toHaveBeenCalled();
			expect(replace).not.toHaveBeenCalled();
		});

		it('pins the open lifecycle when the deleted default hands it over', async () => {
			const {container} = renderPage();

			fireEvent.click(
				screen.getByRole('button', {name: /switch dashboard/i})
			);

			expect(
				container.querySelector('.title-section .sticker')
			).toBeNull();

			fireEvent.click(
				within(getRow('Partner Lifecycle')).getByRole('button', {
					name: /actions for/i,
				})
			);

			fireEvent.click(screen.getByRole('menuitem', {name: /^delete$/i}));

			fireEvent.click(
				await within(screen.getByRole('dialog')).findByRole('button', {
					name: /^delete$/i,
				})
			);

			await waitFor(() =>
				expect(
					container.querySelector('.title-section .sticker')
				).not.toBeNull()
			);

			expect(API.lifecycle.fetchLifecycles).toHaveBeenCalledWith({
				channelId: '123',
				defaultAccountLifecycle: true,
				groupId: '23',
			});
			expect(
				within(getRow('Growth Hub')).getByRole('img', {
					name: /default/i,
				})
			).toBeInTheDocument();
			expect(
				screen.getByRole('button', {name: /switch dashboard/i})
			).toHaveAttribute('aria-expanded', 'true');
			expect(navigate).not.toHaveBeenCalled();
			expect(replace).not.toHaveBeenCalled();

			openActionsMenu();

			expect(
				screen.queryByRole('menuitem', {name: /set.default/i})
			).toBeNull();
		});

		it('moves the pin in the list when the header sets the default', async () => {
			renderPage();

			fireEvent.click(
				screen.getByRole('button', {name: /switch dashboard/i})
			);

			expect(
				within(getRow('Partner Lifecycle')).getByRole('img', {
					name: /default/i,
				})
			).toBeInTheDocument();

			openActionsMenu();

			fireEvent.click(
				screen.getByRole('menuitem', {name: /set.default/i})
			);

			expect(
				await within(getRow('Growth Hub')).findByRole('img', {
					name: /default/i,
				})
			).toBeInTheDocument();
			expect(
				within(getRow('Partner Lifecycle')).queryByRole('img', {
					name: /default/i,
				})
			).toBeNull();

			fireEvent.click(
				within(getRow('Growth Hub')).getByRole('button', {
					name: /actions for/i,
				})
			);

			expect(
				screen.queryByRole('menuitem', {name: /set.default/i})
			).toBeNull();
		});
	});

	it('shows the default lifecycle of the channel in place, without requesting it again', () => {
		mockedUseRequest.mockImplementation(
			useRequestImpl({
				lifecycle: {id: '8', name: 'Growth Hub'},
				totalCount: 5,
			})
		);

		renderPage({});

		expect(replace).not.toHaveBeenCalled();
		expect(
			screen.getByRole('heading', {name: 'Growth Hub'})
		).toBeInTheDocument();

		const lifecycleIds = mockedUseRequest.mock.calls
			.filter(
				([{dataSourceFn, skipRequest}]) =>
					dataSourceFn === API.lifecycle.fetchLifecycle &&
					!skipRequest
			)
			.map(([{variables}]) => variables.lifecycleId);

		expect(new Set(lifecycleIds)).toEqual(new Set(['erc-8']));
	});

	describe('overview metrics', () => {
		const OVERVIEW_METRICS: IOverviewMetricDefinition[] = [
			{
				accountLifecycleMetricSource: OverviewMetricSource.Suggested,
				accountLifecycles: [],
				description: 'All accounts in this lifecycle.',
				id: 'suggested-total-accounts',
				key: 'total-accounts',
				name: '',
			},
			{
				accountLifecycleMetricSource: OverviewMetricSource.Custom,
				accountLifecycles: [],
				description: 'Accounts with signs of churn risk.',
				id: '7',
				name: 'At Risk Accounts',
			},
			{
				accountLifecycleMetricSource: OverviewMetricSource.Custom,
				accountLifecycles: [],
				description: 'Accounts with no activity.',
				id: '8',
				name: 'Stalled Prospects',
			},
		];

		const OVERVIEW_METRIC_VALUES: IOverviewMetricValue[] = [
			{
				error: false,
				metricId: 'suggested-total-accounts',
				trend: null,
				value: 512,
			},
			{error: false, metricId: '7', trend: null, value: 37},
			{error: false, metricId: '8', trend: null, value: 4},
		];

		const getCard = (title: RegExp) =>
			screen.getByText(title).closest('.card') as HTMLElement;

		const renderWithOverviewMetrics = () => {
			mockedUseRequest.mockImplementation(
				useRequestImpl({
					lifecycle: {
						accountLifecycleMetricDefinitions: OVERVIEW_METRICS,
						id: '1',
					},
					overviewMetricValues: OVERVIEW_METRIC_VALUES,
					totalCount: 5,
				})
			);

			renderPage();
		};

		it('shows the metrics of the lifecycle with their values', () => {
			renderWithOverviewMetrics();

			expect(
				within(getCard(/total.accounts/i)).getByText('512')
			).toBeInTheDocument();
			expect(
				within(getCard(/at.risk.accounts/i)).getByText('37')
			).toBeInTheDocument();
			expect(
				within(getCard(/stalled.prospects/i)).getByText('4')
			).toBeInTheDocument();
		});

		it('shows the default metrics when the lifecycle has none', () => {
			renderPage();

			expect(screen.getByText(/total.accounts/i)).toBeInTheDocument();
			expect(screen.getByText(/new.accounts/i)).toBeInTheDocument();
			expect(screen.getByText(/stalled.accounts/i)).toBeInTheDocument();
		});

		it('opens the overview metrics editor on the card to edit', async () => {
			renderWithOverviewMetrics();

			fireEvent.click(
				within(getCard(/at.risk.accounts/i)).getByRole('button', {
					name: /actions.for.at.risk.accounts/i,
				})
			);

			fireEvent.click(
				await screen.findByRole('menuitem', {name: /edit.metric/i})
			);

			expect(navigate).toHaveBeenCalledWith(
				'/edit-lifecycle?card=2&lifecycleId=erc-1&view=overview-metrics'
			);
		});

		it('offers no Edit Metric action to users who cannot edit the lifecycle', () => {
			mockCurrentUser({roleName: UserRoleNames.Member});

			renderWithOverviewMetrics();

			expect(
				screen.queryByRole('button', {name: /actions.for/i})
			).toBeNull();
		});
	});
});
