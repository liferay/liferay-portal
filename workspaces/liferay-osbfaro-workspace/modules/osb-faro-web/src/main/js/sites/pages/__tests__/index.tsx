import React from 'react';
import {
	Dashboard,
	INTERESTS_TAB_ID,
	OVERVIEW_TAB_ID,
	PAGES_TAB_ID,
	SEARCH_TERMS_TAB_ID,
} from '../index';
import {mockCurrentUser, WorkspacePage} from 'test/mock-page-context';
import {render, screen} from 'test/render';
import {Router} from 'shared/types';
import {UserRoleNames} from 'shared/util/constants';

jest.mock('shared/components/download-report/DownloadCSVReport', () => ({
	__esModule: true,
	default: ({type}: {type: string}) => (
		<div data-testid={`csv-report-${type}`} />
	),
}));

jest.mock('shared/components/download-report/DownloadPDFReport', () => ({
	__esModule: true,
	default: () => <div data-testid="pdf-report" />,
}));

jest.mock('shared/components/Loading', () => ({
	__esModule: true,
	default: () => null,
}));

jest.mock('shared/components/AccountDropdown', () => ({
	__esModule: true,
	default: ({
		initialAccountId,
		initialAccountName,
	}: {
		initialAccountId?: string;
		initialAccountName?: string;
	}) => (
		<div
			data-initial-account-id={initialAccountId}
			data-initial-account-name={initialAccountName}
			data-testid="filter-by-account"
		/>
	),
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
			data-testid="filter-by-segment"
		/>
	),
}));

jest.mock('shared/context/channel', () => ({
	__esModule: true,
	...jest.requireActual('shared/context/channel'),
	useChannelContext: () => ({selectedChannel: {name: 'test channel'}}),
}));

jest.mock('shared/context/dataSources', () => ({
	useDataSources: () => ({empty: false, error: false, loading: false}),
}));

beforeEach(() => mockCurrentUser({roleName: UserRoleNames.Member}));

describe('Dashboard', () => {
	const router: Router = {
		params: {
			channelId: '456',
			groupId: '789',
		},
		query: {},
	};

	const renderDashboard = ({
		tabId = OVERVIEW_TAB_ID,
		...pageProps
	}: {
		[name: string]: unknown;
		tabId?: string;
	} = {}) =>
		render(
			<WorkspacePage channelId="456" groupId="789" {...pageProps}>
				<Dashboard
					renderContent={() => null}
					router={router}
					tabId={tabId}
				/>
			</WorkspacePage>
		);

	it('shows the account filter for LDP workspaces', () => {
		renderDashboard({ldpEnabled: true});

		expect(screen.getByTestId('filter-by-account')).toBeInTheDocument();
	});

	it('hides the account filter for non-LDP workspaces', () => {
		renderDashboard({ldpEnabled: false});

		expect(screen.queryByTestId('filter-by-account')).toBeNull();
	});

	it('seeds the account filter from the accountId/accountName page params', () => {
		renderDashboard({
			ldpEnabled: true,
			params: {accountId: '100', accountName: 'Account 100'},
		});

		expect(screen.getByTestId('filter-by-account')).toHaveAttribute(
			'data-initial-account-id',
			'100'
		);
		expect(screen.getByTestId('filter-by-account')).toHaveAttribute(
			'data-initial-account-name',
			'Account 100'
		);
	});

	it('shows the segment filter for LDP workspaces', () => {
		renderDashboard({ldpEnabled: true});

		expect(screen.getByTestId('filter-by-segment')).toBeInTheDocument();
	});

	it('hides the segment filter for non-LDP workspaces', () => {
		renderDashboard({ldpEnabled: false});

		expect(screen.queryByTestId('filter-by-segment')).toBeNull();
	});

	it('seeds the segment filter from the segmentId/segmentName page params', () => {
		renderDashboard({
			ldpEnabled: true,
			params: {segmentId: '100', segmentName: 'Segment 100'},
		});

		expect(screen.getByTestId('filter-by-segment')).toHaveAttribute(
			'data-initial-segment-id',
			'100'
		);
		expect(screen.getByTestId('filter-by-segment')).toHaveAttribute(
			'data-initial-segment-name',
			'Segment 100'
		);
	});

	it.each([
		[OVERVIEW_TAB_ID, 'pdf-report'],
		[PAGES_TAB_ID, 'csv-report-page'],
		[SEARCH_TERMS_TAB_ID, 'csv-report-search-terms'],
	])('shows the report of the %s tab', (tabId, testId) => {
		renderDashboard({tabId});

		expect(screen.getByTestId(testId)).toBeInTheDocument();
	});

	it('shows no report on a tab without one', () => {
		renderDashboard({tabId: INTERESTS_TAB_ID});

		expect(screen.queryByTestId('pdf-report')).toBeNull();
		expect(screen.queryByTestId(/^csv-report/)).toBeNull();
	});
});
